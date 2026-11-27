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

        PayrollRun payrollRun = new PayrollRun();
        payrollRun.setPayrollMonth(month);
        payrollRun.setPayrollYear(year);
        payrollRun.setStatus(PayrollStatus.PROCESSED);
        payrollRun.setTotalGross(BigDecimal.ZERO);
        payrollRun.setTotalDeductions(BigDecimal.ZERO);
        payrollRun.setTotalNet(BigDecimal.ZERO);
        payrollRun.setTotalEmployees(0);
        payrollRun.setProcessedAt(LocalDateTime.now());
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

            // Calculate Loss of Pay (LOP) for unpaid leave days in this month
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

            PayrollDetail detail = new PayrollDetail();
            detail.setPayrollRun(savedRun);
            detail.setEmployee(employee);
            detail.setBasicSalary(basicSalary);
            detail.setHra(hra);
            detail.setAllowances(allowances);
            detail.setGrossSalary(grossSalary);
            detail.setUnpaidLeaveDays(unpaidLeaveDays);
            detail.setUnpaidLeaveDeduction(unpaidLeaveDeduction);
            detail.setStandardDeductions(standardDeductions);
            detail.setTotalDeductions(totalDeductions);
            detail.setNetSalary(netSalary);
            PayrollDetail savedDetail = payrollDetailRepository.save(detail);

            List<PayrollDeductionResponse> deductionResponses = new ArrayList<>();
            if (standardDeductions.compareTo(BigDecimal.ZERO) > 0) {
                PayrollDeduction savedStdDed = saveDeduction(savedDetail, "Standard Deductions", standardDeductions);
                deductionResponses.add(mapToDeductionResponse(savedStdDed));
            }

            if (unpaidLeaveDeduction.compareTo(BigDecimal.ZERO) > 0) {
                String lopName = "Loss of Pay (" + unpaidLeaveDays + " unpaid days)";
                PayrollDeduction savedLopDed = saveDeduction(savedDetail, lopName, unpaidLeaveDeduction);
                deductionResponses.add(mapToDeductionResponse(savedLopDed));
            }

            runTotalGross = runTotalGross.add(grossSalary);
            runTotalDeductions = runTotalDeductions.add(totalDeductions);
            runTotalNet = runTotalNet.add(netSalary);
            processedCount++;

            detailResponses.add(mapToDetailResponse(savedDetail, savedRun.getId(), deductionResponses));
        }

        if (processedCount == 0) {
            throw new BadRequestException("No active employees have salary structures assigned. Please assign salaries before running payroll.");
        }

        savedRun.setTotalGross(runTotalGross);
        savedRun.setTotalDeductions(runTotalDeductions);
        savedRun.setTotalNet(runTotalNet);
        savedRun.setTotalEmployees(processedCount);
        payrollRunRepository.save(savedRun);

        PayrollRunDetailResponse response = new PayrollRunDetailResponse();
        response.setPayrollRun(mapToRunResponse(savedRun));
        response.setEmployeePayrollDetails(detailResponses);
        return response;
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
        Optional<PayrollRun> optionalRun = payrollRunRepository.findById(id);
        if (optionalRun.isEmpty()) {
            throw new ResourceNotFoundException("Payroll run not found with id: " + id);
        }
        PayrollRun run = optionalRun.get();

        List<PayrollDetail> details = payrollDetailRepository.findByPayrollRunId(id);
        List<PayrollDetailResponse> detailResponses = new ArrayList<>();
        for (PayrollDetail detail : details) {
            List<PayrollDeduction> deductions = payrollDeductionRepository.findByPayrollDetailId(detail.getId());
            List<PayrollDeductionResponse> dedResponses = new ArrayList<>();
            for (PayrollDeduction d : deductions) {
                dedResponses.add(mapToDeductionResponse(d));
            }
            detailResponses.add(mapToDetailResponse(detail, run.getId(), dedResponses));
        }

        PayrollRunDetailResponse response = new PayrollRunDetailResponse();
        response.setPayrollRun(mapToRunResponse(run));
        response.setEmployeePayrollDetails(detailResponses);
        return response;
    }

    public PayrollRunResponse approvePayroll(Long id, ApprovePayrollRequest request) {
        Optional<PayrollRun> optionalRun = payrollRunRepository.findById(id);
        if (optionalRun.isEmpty()) {
            throw new ResourceNotFoundException("Payroll run not found with id: " + id);
        }
        PayrollRun run = optionalRun.get();

        if (run.getStatus() == PayrollStatus.APPROVED) {
            throw new BadRequestException("Payroll run is already approved.");
        }

        run.setStatus(PayrollStatus.APPROVED);
        run.setApprovedAt(LocalDateTime.now());
        run.setApprovedBy(request.getApprovedBy());
        PayrollRun updatedRun = payrollRunRepository.save(run);

        // Generate a payslip for each employee in this payroll run
        List<PayrollDetail> details = payrollDetailRepository.findByPayrollRunId(id);
        for (PayrollDetail detail : details) {
            if (payslipRepository.findByPayrollDetailId(detail.getId()).isEmpty()) {
                String payslipNum = "PAY-" + run.getPayrollYear() + "-" +
                        String.format("%02d", run.getPayrollMonth()) + "-" +
                        detail.getEmployee().getEmployeeCode();

                Payslip payslip = new Payslip();
                payslip.setPayslipNumber(payslipNum);
                payslip.setPayrollDetail(detail);
                payslip.setEmployee(detail.getEmployee());
                payslip.setGeneratedAt(LocalDateTime.now());
                payslipRepository.save(payslip);
            }
        }

        return mapToRunResponse(updatedRun);
    }

    private PayrollDeduction saveDeduction(PayrollDetail detail, String name, BigDecimal amount) {
        PayrollDeduction deduction = new PayrollDeduction();
        deduction.setPayrollDetail(detail);
        deduction.setDeductionName(name);
        deduction.setAmount(amount);
        return payrollDeductionRepository.save(deduction);
    }

    private PayrollDeductionResponse mapToDeductionResponse(PayrollDeduction deduction) {
        PayrollDeductionResponse response = new PayrollDeductionResponse();
        response.setId(deduction.getId());
        response.setDeductionName(deduction.getDeductionName());
        response.setAmount(deduction.getAmount());
        return response;
    }

    private PayrollDetailResponse mapToDetailResponse(PayrollDetail detail, Long runId, List<PayrollDeductionResponse> deductions) {
        PayrollDetailResponse response = new PayrollDetailResponse();
        response.setId(detail.getId());
        response.setPayrollRunId(runId);
        response.setEmployeeId(detail.getEmployee().getId());
        response.setEmployeeCode(detail.getEmployee().getEmployeeCode());
        response.setEmployeeName(detail.getEmployee().getFirstName() + " " + detail.getEmployee().getLastName());
        response.setBasicSalary(detail.getBasicSalary());
        response.setHra(detail.getHra());
        response.setAllowances(detail.getAllowances());
        response.setGrossSalary(detail.getGrossSalary());
        response.setUnpaidLeaveDays(detail.getUnpaidLeaveDays());
        response.setUnpaidLeaveDeduction(detail.getUnpaidLeaveDeduction());
        response.setStandardDeductions(detail.getStandardDeductions());
        response.setTotalDeductions(detail.getTotalDeductions());
        response.setNetSalary(detail.getNetSalary());
        response.setDeductions(deductions);
        return response;
    }

    private PayrollRunResponse mapToRunResponse(PayrollRun run) {
        PayrollRunResponse response = new PayrollRunResponse();
        response.setId(run.getId());
        response.setPayrollMonth(run.getPayrollMonth());
        response.setPayrollYear(run.getPayrollYear());
        response.setStatus(run.getStatus());
        response.setTotalEmployees(run.getTotalEmployees());
        response.setTotalGross(run.getTotalGross());
        response.setTotalDeductions(run.getTotalDeductions());
        response.setTotalNet(run.getTotalNet());
        response.setProcessedAt(run.getProcessedAt());
        response.setApprovedAt(run.getApprovedAt());
        response.setApprovedBy(run.getApprovedBy());
        response.setCreatedAt(run.getCreatedAt());
        return response;
    }
}
