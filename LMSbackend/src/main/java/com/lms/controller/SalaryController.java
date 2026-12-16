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
@Tag(name = "Salary Management", description = "APIs for master salary structures")
public class SalaryController {

    private final SalaryService salaryService;

    public SalaryController(SalaryService salaryService) {
        this.salaryService = salaryService;
    }

    @PostMapping
    @Operation(summary = "Create a new master salary structure")
    public ResponseEntity<ApiResponse<SalaryResponse>> createSalary(@Valid @RequestBody AssignSalaryRequest request) {
        SalaryResponse response = salaryService.createSalary(request);
        return new ResponseEntity<>(ApiResponse.success("Salary structure created successfully", response), HttpStatus.CREATED);
    }

    @GetMapping
    @Operation(summary = "Get all master salary structures")
    public ResponseEntity<ApiResponse<List<SalaryResponse>>> getAllSalaries(
            @RequestParam(required = false) Boolean activeOnly) {
        List<SalaryResponse> salaries = salaryService.getAllSalaries(activeOnly);
        return ResponseEntity.ok(ApiResponse.success("Salary structures retrieved successfully", salaries));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get master salary structure by ID")
    public ResponseEntity<ApiResponse<SalaryResponse>> getSalaryById(@PathVariable Long id) {
        SalaryResponse response = salaryService.getSalaryById(id);
        return ResponseEntity.ok(ApiResponse.success("Salary structure retrieved successfully", response));
    }

    @GetMapping("/employee/{employeeId}")
    @Operation(summary = "Get salary structure mapped to an employee")
    public ResponseEntity<ApiResponse<SalaryResponse>> getSalaryByEmployeeId(@PathVariable Long employeeId) {
        SalaryResponse response = salaryService.getSalaryByEmployeeId(employeeId);
        return ResponseEntity.ok(ApiResponse.success("Employee salary retrieved successfully", response));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an existing master salary structure")
    public ResponseEntity<ApiResponse<SalaryResponse>> updateSalary(
            @PathVariable Long id,
            @Valid @RequestBody UpdateSalaryRequest request) {
        SalaryResponse updated = salaryService.updateSalary(id, request);
        return ResponseEntity.ok(ApiResponse.success("Salary structure updated successfully", updated));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a master salary structure")
    public ResponseEntity<ApiResponse<Void>> deleteSalary(@PathVariable Long id) {
        salaryService.deleteSalary(id);
        return ResponseEntity.ok(ApiResponse.success("Salary structure deleted successfully", null));
    }
}
