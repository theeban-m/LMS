package com.lms.service;

import com.lms.dto.*;
import com.lms.entity.*;
import com.lms.exception.BadRequestException;
import com.lms.exception.DuplicateResourceException;
import com.lms.exception.ResourceNotFoundException;
import com.lms.repository.PayrollDeductionRepository;
import com.lms.repository.PayrollDetailRepository;
import com.lms.repository.PayrollRunRepository;
import com.lms.repository.PayslipRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class PayrollService {

    private final PayrollRunRepository payrollRunRepository;
    private final PayrollDetailRepository payrollDetailRepository;
    private final PayrollDeductionRepository payrollDeductionRepository;
    private final EmployeeService employeeService;
    private final SalaryService salaryService;
    private final LeaveService leaveService;
    private final PayslipRepository payslipRepository;

    public PayrollService(PayrollRunRepository payrollRunRepository,
                          PayrollDetailRepository payrollDetailRepository,
                          PayrollDeductionRepository payrollDeductionRepository,
                          EmployeeService employeeService,
                          SalaryService salaryService,
                          LeaveService leaveService,
                          PayslipRepository payslipRepository) {
        this.payrollRunRepository = payrollRunRepository;
        this.payrollDetailRepository = payrollDetailRepository;
        this.payrollDeductionRepository = payrollDeductionRepository;
        this.employeeService = employeeService;
        this.salaryService = salaryService;
        this.leaveService = leaveService;
        this.payslipRepository = payslipRepository;
    }

    public PayrollRunDetailResponse processPayroll(ProcessPayrollRequest request) {
        int month = request.getPayrollMonth();
        int year = request.getPayrollYear();

        if (payrollRunRepository.existsByPayrollMonthAndPayrollYear(month, year)) {
            throw new DuplicateResourceException("Payroll for " + month + "/" + year + " has already been processed.");
        }

        List<Employee> activeEmployees = employeeService.getActiveEmployees();
        if (activeEmployees.isEmpty()) {
            throw new BadRequestException("No active employees found to process payroll.");
        }

        PayrollRun payrollRun = PayrollRun.builder()
                .payrollMonth(month)
                .payrollYear(year)
                .status(PayrollStatus.PROCESSED)
                .totalGross(BigDecimal.ZERO)
                .totalDeductions(BigDecimal.ZERO)
                .totalNet(BigDecimal.ZERO)
                .totalEmployees(0)
                .processedAt(LocalDateTime.now())
                .build();
        PayrollRun savedRun = payrollRunRepository.save(payrollRun);

        int totalDaysInMonth = YearMonth.of(year, month).lengthOfMonth();

        BigDecimal runTotalGross = BigDecimal.ZERO;
        BigDecimal runTotalDeductions = BigDecimal.ZERO;
        BigDecimal runTotalNet = BigDecimal.ZERO;
        int processedCount = 0;

        List<PayrollDetailResponse> detailResponses = new ArrayList<>();

        for (Employee employee : activeEmployees) {
            Optional<EmployeeSalary> salaryOpt = salaryService.getActiveSalaryEntity(employee.getId());
            if (salaryOpt.isEmpty()) {
                continue;
            }

            EmployeeSalary salary = salaryOpt.get();

            BigDecimal basicSalary = salary.getBasicSalary();
            BigDecimal hra = salary.getHra();
            BigDecimal allowances = salary.getAllowances();
            BigDecimal grossSalary = basicSalary.add(hra).add(allowances);

            int unpaidLeaveDays = leaveService.calculateUnpaidLeaveDaysInMonth(employee.getId(), year, month);
            BigDecimal unpaidLeaveDeduction = BigDecimal.ZERO;
            if (unpaidLeaveDays > 0) {
                BigDecimal dailyRate = grossSalary.divide(BigDecimal.valueOf(totalDaysInMonth), 2, RoundingMode.HALF_UP);
                unpaidLeaveDeduction = dailyRate.multiply(BigDecimal.valueOf(unpaidLeaveDays));
            }

            BigDecimal standardDeductions = salary.getDeductions();
            BigDecimal totalDeductions = standardDeductions.add(unpaidLeaveDeduction);

            BigDecimal netSalary = grossSalary.subtract(totalDeductions);
            if (netSalary.compareTo(BigDecimal.ZERO) < 0) {
                netSalary = BigDecimal.ZERO;
            }

            PayrollDetail detail = PayrollDetail.builder()
                    .payrollRun(savedRun)
                    .employee(employee)
                    .basicSalary(basicSalary)
                    .hra(hra)
                    .allowances(allowances)
                    .grossSalary(grossSalary)
                    .unpaidLeaveDays(unpaidLeaveDays)
                    .unpaidLeaveDeduction(unpaidLeaveDeduction)
                    .standardDeductions(standardDeductions)
                    .totalDeductions(totalDeductions)
                    .netSalary(netSalary)
                    .build();
            PayrollDetail savedDetail = payrollDetailRepository.save(detail);

            List<PayrollDeductionResponse> deductionResponses = new ArrayList<>();
            if (standardDeductions.compareTo(BigDecimal.ZERO) > 0) {
                PayrollDeduction stdDed = PayrollDeduction.builder()
                        .payrollDetail(savedDetail)
                        .deductionName("Standard Deductions")
                        .amount(standardDeductions)
                        .build();
                PayrollDeduction savedStdDed = payrollDeductionRepository.save(stdDed);
                deductionResponses.add(PayrollDeductionResponse.builder()
                        .id(savedStdDed.getId())
                        .deductionName(savedStdDed.getDeductionName())
                        .amount(savedStdDed.getAmount())
                        .build());
            }

            if (unpaidLeaveDeduction.compareTo(BigDecimal.ZERO) > 0) {
                PayrollDeduction lopDed = PayrollDeduction.builder()
                        .payrollDetail(savedDetail)
                        .deductionName("Loss of Pay (" + unpaidLeaveDays + " unpaid days)")
                        .amount(unpaidLeaveDeduction)
                        .build();
                PayrollDeduction savedLopDed = payrollDeductionRepository.save(lopDed);
                deductionResponses.add(PayrollDeductionResponse.builder()
                        .id(savedLopDed.getId())
                        .deductionName(savedLopDed.getDeductionName())
                        .amount(savedLopDed.getAmount())
                        .build());
            }

            runTotalGross = runTotalGross.add(grossSalary);
            runTotalDeductions = runTotalDeductions.add(totalDeductions);
            runTotalNet = runTotalNet.add(netSalary);
            processedCount++;

            detailResponses.add(PayrollDetailResponse.builder()
                    .id(savedDetail.getId())
                    .payrollRunId(savedRun.getId())
                    .employeeId(employee.getId())
                    .employeeCode(employee.getEmployeeCode())
                    .employeeName(employee.getFirstName() + " " + employee.getLastName())
                    .basicSalary(basicSalary)
                    .hra(hra)
                    .allowances(allowances)
                    .grossSalary(grossSalary)
                    .unpaidLeaveDays(unpaidLeaveDays)
                    .unpaidLeaveDeduction(unpaidLeaveDeduction)
                    .standardDeductions(standardDeductions)
                    .totalDeductions(totalDeductions)
                    .netSalary(netSalary)
                    .deductions(deductionResponses)
                    .build());
        }

        if (processedCount == 0) {
            throw new BadRequestException("No active employees have salary structures assigned. Please assign salaries before running payroll.");
        }

        savedRun.setTotalGross(runTotalGross);
        savedRun.setTotalDeductions(runTotalDeductions);
        savedRun.setTotalNet(runTotalNet);
        savedRun.setTotalEmployees(processedCount);
        payrollRunRepository.save(savedRun);

        PayrollRunResponse runResponse = mapToRunResponse(savedRun);
        return PayrollRunDetailResponse.builder()
                .payrollRun(runResponse)
                .employeePayrollDetails(detailResponses)
                .build();
    }

    @Transactional(readOnly = true)
    public List<PayrollRunResponse> getAllPayrollRuns() {
        List<PayrollRun> runs = payrollRunRepository.findAll();
        List<PayrollRunResponse> responses = new ArrayList<>();
        for (PayrollRun run : runs) {
            responses.add(mapToRunResponse(run));
        }
        return responses;
    }

    @Transactional(readOnly = true)
    public PayrollRunDetailResponse getPayrollRunById(Long id) {
        PayrollRun run = payrollRunRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payroll run not found with id: " + id));

        List<PayrollDetail> details = payrollDetailRepository.findByPayrollRunId(id);
        List<PayrollDetailResponse> detailResponses = new ArrayList<>();
        for (PayrollDetail detail : details) {
            List<PayrollDeduction> deductions = payrollDeductionRepository.findByPayrollDetailId(detail.getId());
            List<PayrollDeductionResponse> dedResponses = new ArrayList<>();
            for (PayrollDeduction d : deductions) {
                dedResponses.add(PayrollDeductionResponse.builder()
                        .id(d.getId())
                        .deductionName(d.getDeductionName())
                        .amount(d.getAmount())
                        .build());
            }

            detailResponses.add(PayrollDetailResponse.builder()
                    .id(detail.getId())
                    .payrollRunId(run.getId())
                    .employeeId(detail.getEmployee().getId())
                    .employeeCode(detail.getEmployee().getEmployeeCode())
                    .employeeName(detail.getEmployee().getFirstName() + " " + detail.getEmployee().getLastName())
                    .basicSalary(detail.getBasicSalary())
                    .hra(detail.getHra())
                    .allowances(detail.getAllowances())
                    .grossSalary(detail.getGrossSalary())
                    .unpaidLeaveDays(detail.getUnpaidLeaveDays())
                    .unpaidLeaveDeduction(detail.getUnpaidLeaveDeduction())
                    .standardDeductions(detail.getStandardDeductions())
                    .totalDeductions(detail.getTotalDeductions())
                    .netSalary(detail.getNetSalary())
                    .deductions(dedResponses)
                    .build());
        }

        return PayrollRunDetailResponse.builder()
                .payrollRun(mapToRunResponse(run))
                .employeePayrollDetails(detailResponses)
                .build();
    }

    public PayrollRunResponse approvePayroll(Long id, ApprovePayrollRequest request) {
        PayrollRun run = payrollRunRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payroll run not found with id: " + id));

        if (run.getStatus() == PayrollStatus.APPROVED) {
            throw new BadRequestException("Payroll run is already approved.");
        }

        run.setStatus(PayrollStatus.APPROVED);
        run.setApprovedAt(LocalDateTime.now());
        run.setApprovedBy(request.getApprovedBy());
        PayrollRun updatedRun = payrollRunRepository.save(run);

        List<PayrollDetail> details = payrollDetailRepository.findByPayrollRunId(id);
        for (PayrollDetail detail : details) {
            if (payslipRepository.findByPayrollDetailId(detail.getId()).isEmpty()) {
                String payslipNum = "PAY-" + run.getPayrollYear() + "-" +
                        String.format("%02d", run.getPayrollMonth()) + "-" +
                        detail.getEmployee().getEmployeeCode();

                Payslip payslip = Payslip.builder()
                        .payslipNumber(payslipNum)
                        .payrollDetail(detail)
                        .employee(detail.getEmployee())
                        .generatedAt(LocalDateTime.now())
                        .build();
                payslipRepository.save(payslip);
            }
        }

        return mapToRunResponse(updatedRun);
    }

    private PayrollRunResponse mapToRunResponse(PayrollRun run) {
        return PayrollRunResponse.builder()
                .id(run.getId())
                .payrollMonth(run.getPayrollMonth())
                .payrollYear(run.getPayrollYear())
                .status(run.getStatus())
                .totalEmployees(run.getTotalEmployees())
                .totalGross(run.getTotalGross())
                .totalDeductions(run.getTotalDeductions())
                .totalNet(run.getTotalNet())
                .processedAt(run.getProcessedAt())
                .approvedAt(run.getApprovedAt())
                .approvedBy(run.getApprovedBy())
                .createdAt(run.getCreatedAt())
                .build();
    }
}

