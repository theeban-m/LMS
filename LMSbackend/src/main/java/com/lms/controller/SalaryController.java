package com.lms.controller;

import com.lms.common.ApiResponse;
import com.lms.dto.AssignSalaryRequest;
import com.lms.dto.SalaryResponse;
import com.lms.dto.UpdateSalaryRequest;
import com.lms.service.SalaryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/salaries")
@Tag(name = "Salary Management", description = "APIs for salary structure assignment and revisions")
public class SalaryController {

    private final SalaryService salaryService;

    public SalaryController(SalaryService salaryService) {
        this.salaryService = salaryService;
    }

    @PostMapping
    @Operation(summary = "Assign or revise salary for an employee")
    public ResponseEntity<ApiResponse<SalaryResponse>> assignSalary(@Valid @RequestBody AssignSalaryRequest request) {
        SalaryResponse response = salaryService.assignSalary(request);
        return new ResponseEntity<>(ApiResponse.success("Salary assigned successfully", response), HttpStatus.CREATED);
    }

    @GetMapping("/{employeeId}")
    @Operation(summary = "Get active salary for an employee")
    public ResponseEntity<ApiResponse<SalaryResponse>> getActiveSalary(@PathVariable Long employeeId) {
        SalaryResponse response = salaryService.getActiveSalaryByEmployeeId(employeeId);
        return ResponseEntity.ok(ApiResponse.success("Active salary retrieved successfully", response));
    }

    @GetMapping("/{employeeId}/history")
    @Operation(summary = "Get full salary revision history for an employee")
    public ResponseEntity<ApiResponse<List<SalaryResponse>>> getSalaryHistory(@PathVariable Long employeeId) {
        List<SalaryResponse> history = salaryService.getSalaryHistoryByEmployeeId(employeeId);
        return ResponseEntity.ok(ApiResponse.success("Salary history retrieved successfully", history));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an existing salary structure record")
    public ResponseEntity<ApiResponse<SalaryResponse>> updateSalary(
            @PathVariable Long id,
            @Valid @RequestBody UpdateSalaryRequest request) {
        SalaryResponse updated = salaryService.updateSalary(id, request);
        return ResponseEntity.ok(ApiResponse.success("Salary updated successfully", updated));
    }
}

