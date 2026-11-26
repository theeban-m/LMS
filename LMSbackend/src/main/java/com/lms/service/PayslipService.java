package com.lms.service;

import com.lms.dto.PayslipResponse;
import com.lms.entity.PayrollDetail;
import com.lms.entity.Payslip;
import com.lms.exception.ResourceNotFoundException;
import com.lms.repository.PayslipRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class PayslipService {

    private final PayslipRepository payslipRepository;
    private final EmployeeService employeeService;
    private final PdfPayslipGenerator pdfPayslipGenerator;

    public PayslipService(PayslipRepository payslipRepository,
                          EmployeeService employeeService,
                          PdfPayslipGenerator pdfPayslipGenerator) {
        this.payslipRepository = payslipRepository;
        this.employeeService = employeeService;
        this.pdfPayslipGenerator = pdfPayslipGenerator;
    }

    @Transactional(readOnly = true)
    public List<PayslipResponse> getPayslipHistoryByEmployeeId(Long employeeId) {
        employeeService.getEmployeeEntityById(employeeId);
        List<Payslip> payslips = payslipRepository.findByEmployeeIdOrderByGeneratedAtDesc(employeeId);
        List<PayslipResponse> responses = new ArrayList<>();
        for (Payslip p : payslips) {
            responses.add(mapToResponse(p));
        }
        return responses;
    }

    @Transactional(readOnly = true)
    public PayslipResponse getPayslipById(Long id) {
        Payslip payslip = getPayslipEntityById(id);
        return mapToResponse(payslip);
    }

    @Transactional(readOnly = true)
    public byte[] generatePayslipPdf(Long id) {
        Payslip payslip = getPayslipEntityById(id);
        return pdfPayslipGenerator.generatePayslipPdf(payslip);
    }

    @Transactional(readOnly = true)
    public Payslip getPayslipEntityById(Long id) {
        return payslipRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payslip not found with id: " + id));
    }

    private PayslipResponse mapToResponse(Payslip p) {
        PayrollDetail d = p.getPayrollDetail();
        String deptName = p.getEmployee().getDepartment() != null ? p.getEmployee().getDepartment().getName() : null;
        String desigTitle = p.getEmployee().getDesignation() != null ? p.getEmployee().getDesignation().getTitle() : null;

        return PayslipResponse.builder()
                .id(p.getId())
                .payslipNumber(p.getPayslipNumber())
                .employeeId(p.getEmployee().getId())
                .employeeCode(p.getEmployee().getEmployeeCode())
                .employeeName(p.getEmployee().getFirstName() + " " + p.getEmployee().getLastName())
                .departmentName(deptName)
                .designationTitle(desigTitle)
                .payrollMonth(d.getPayrollRun().getPayrollMonth())
                .payrollYear(d.getPayrollRun().getPayrollYear())
                .basicSalary(d.getBasicSalary())
                .hra(d.getHra())
                .allowances(d.getAllowances())
                .grossSalary(d.getGrossSalary())
                .unpaidLeaveDays(d.getUnpaidLeaveDays())
                .unpaidLeaveDeduction(d.getUnpaidLeaveDeduction())
                .standardDeductions(d.getStandardDeductions())
                .totalDeductions(d.getTotalDeductions())
                .netSalary(d.getNetSalary())
                .generatedAt(p.getGeneratedAt())
                .build();
    }
}

