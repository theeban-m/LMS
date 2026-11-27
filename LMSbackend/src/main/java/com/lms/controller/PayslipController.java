package com.lms.controller;

import com.lms.common.ApiResponse;
import com.lms.dto.PayslipResponse;
import com.lms.entity.Payslip;
import com.lms.service.PayslipService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payslips")
@Tag(name = "Payslip Management", description = "APIs for employee payslip retrieval and PDF downloads")
public class PayslipController {

    private final PayslipService payslipService;

    public PayslipController(PayslipService payslipService) {
        this.payslipService = payslipService;
    }

    @GetMapping("/{employeeId}")
    @Operation(summary = "Get all payslips history for an employee")
    public ResponseEntity<ApiResponse<List<PayslipResponse>>> getEmployeePayslips(@PathVariable Long employeeId) {
        List<PayslipResponse> payslips = payslipService.getPayslipHistoryByEmployeeId(employeeId);
        return ResponseEntity.ok(ApiResponse.success("Employee payslips retrieved successfully", payslips));
    }

    @GetMapping("/detail/{id}")
    @Operation(summary = "Get single payslip details by payslip ID")
    public ResponseEntity<ApiResponse<PayslipResponse>> getPayslipById(@PathVariable Long id) {
        PayslipResponse payslip = payslipService.getPayslipById(id);
        return ResponseEntity.ok(ApiResponse.success("Payslip retrieved successfully", payslip));
    }

    @GetMapping("/{id}/download")
    @Operation(summary = "Download official payslip PDF document")
    public ResponseEntity<byte[]> downloadPayslipPdf(@PathVariable Long id) {
        Payslip payslip = payslipService.getPayslipEntityById(id);
        byte[] pdfBytes = payslipService.generatePayslipPdf(id);

        String filename = "payslip-" + payslip.getPayslipNumber() + ".pdf";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }
}

