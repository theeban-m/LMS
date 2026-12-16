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
import java.util.Optional;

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
        Optional<Payslip> optionalPayslip = payslipRepository.findById(id);
        if (optionalPayslip.isEmpty()) {
            throw new ResourceNotFoundException("Payslip not found with id: " + id);
        }
        return optionalPayslip.get();
    }

    private PayslipResponse mapToResponse(Payslip p) {
        PayrollDetail d = p.getPayrollDetail();

        String deptName = null;
        if (p.getEmployee().getDepartment() != null) {
            deptName = p.getEmployee().getDepartment().getName();
        }

        String desigTitle = null;
        if (p.getEmployee().getDesignation() != null) {
            desigTitle = p.getEmployee().getDesignation().getTitle();
        }

        PayslipResponse response = new PayslipResponse();
        response.setId(p.getId());
        response.setPayslipNumber(p.getPayslipNumber());
        response.setEmployeeId(p.getEmployee().getId());
        response.setEmployeeCode(p.getEmployee().getEmployeeCode());
        response.setEmployeeName(p.getEmployee().getFirstName() + " " + p.getEmployee().getLastName());
        response.setEmail(p.getEmployee().getEmail());
        response.setPhone(p.getEmployee().getPhone());
        response.setJoiningDate(p.getEmployee().getJoiningDate());
        response.setDepartmentName(deptName);
        response.setDesignationTitle(desigTitle);
        response.setPayrollMonth(d.getPayrollRun().getPayrollMonth());
        response.setPayrollYear(d.getPayrollRun().getPayrollYear());
        response.setPayDate(
                d.getPayrollRun().getApprovedAt() != null
                        ? d.getPayrollRun().getApprovedAt().toLocalDate()
                        : p.getGeneratedAt().toLocalDate()
        );
        response.setBasicSalary(d.getBasicSalary());
        response.setHra(d.getHra());
        response.setAllowances(d.getAllowances());
        response.setGrossSalary(d.getGrossSalary());
        response.setUnpaidLeaveDays(d.getUnpaidLeaveDays());
        response.setUnpaidLeaveDeduction(d.getUnpaidLeaveDeduction());
        response.setStandardDeductions(d.getStandardDeductions());
        response.setTotalDeductions(d.getTotalDeductions());
        response.setNetSalary(d.getNetSalary());
        response.setGeneratedAt(p.getGeneratedAt());
        return response;
    }
}
