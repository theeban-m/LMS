package com.lms.controller;

import com.lms.common.ApiResponse;
import com.lms.dto.ApprovePayrollRequest;
import com.lms.dto.PayrollRunDetailResponse;
import com.lms.dto.PayrollRunResponse;
import com.lms.dto.ProcessPayrollRequest;
import com.lms.service.PayrollService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payroll")
@Tag(name = "Payroll Management", description = "APIs for processing monthly payroll, review, approval, and history")
public class PayrollController {

    private final PayrollService payrollService;

    public PayrollController(PayrollService payrollService) {
        this.payrollService = payrollService;
    }

    @PostMapping("/process")
    @Operation(summary = "Process monthly payroll for active employees")
    public ResponseEntity<ApiResponse<PayrollRunDetailResponse>> processPayroll(
            @Valid @RequestBody ProcessPayrollRequest request) {
        PayrollRunDetailResponse response = payrollService.processPayroll(request);
        return new ResponseEntity<>(ApiResponse.success("Payroll processed successfully", response), HttpStatus.CREATED);
    }

    @GetMapping
    @Operation(summary = "Get all payroll runs history")
    public ResponseEntity<ApiResponse<List<PayrollRunResponse>>> getAllPayrollRuns() {
        List<PayrollRunResponse> runs = payrollService.getAllPayrollRuns();
        return ResponseEntity.ok(ApiResponse.success("Payroll runs retrieved successfully", runs));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get payroll run details and employee breakdowns by run ID")
    public ResponseEntity<ApiResponse<PayrollRunDetailResponse>> getPayrollRunById(@PathVariable Long id) {
        PayrollRunDetailResponse response = payrollService.getPayrollRunById(id);
        return ResponseEntity.ok(ApiResponse.success("Payroll run details retrieved successfully", response));
    }

    @PutMapping("/{id}/approve")
    @Operation(summary = "Approve payroll run and generate payslips")
    public ResponseEntity<ApiResponse<PayrollRunResponse>> approvePayroll(
            @PathVariable Long id,
            @Valid @RequestBody ApprovePayrollRequest request) {
        PayrollRunResponse response = payrollService.approvePayroll(id, request);
        return ResponseEntity.ok(ApiResponse.success("Payroll run approved successfully and payslips generated", response));
    }
}

