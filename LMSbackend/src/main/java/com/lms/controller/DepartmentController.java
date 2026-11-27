package com.lms.controller;

import com.lms.common.ApiResponse;
import com.lms.dto.CreateDepartmentRequest;
import com.lms.dto.CreateDesignationRequest;
import com.lms.dto.DepartmentResponse;
import com.lms.dto.DesignationResponse;
import com.lms.service.DepartmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/departments")
@Tag(name = "Department Management", description = "APIs for managing departments and designations")
public class DepartmentController {

    private final DepartmentService departmentService;

    public DepartmentController(DepartmentService departmentService) {
        this.departmentService = departmentService;
    }

    @PostMapping
    @Operation(summary = "Create department")
    public ResponseEntity<ApiResponse<DepartmentResponse>> createDepartment(@Valid @RequestBody CreateDepartmentRequest request) {
        DepartmentResponse response = departmentService.createDepartment(request);
        return new ResponseEntity<>(ApiResponse.success("Department created successfully", response), HttpStatus.CREATED);
    }

    @GetMapping
    @Operation(summary = "Get all departments")
    public ResponseEntity<ApiResponse<List<DepartmentResponse>>> getAllDepartments() {
        List<DepartmentResponse> departments = departmentService.getAllDepartments();
        return ResponseEntity.ok(ApiResponse.success("Departments retrieved successfully", departments));
    }

    @PostMapping("/{departmentId}/designations")
    @Operation(summary = "Add designation to department")
    public ResponseEntity<ApiResponse<DesignationResponse>> addDesignation(
            @PathVariable Long departmentId,
            @Valid @RequestBody CreateDesignationRequest request) {
        DesignationResponse response = departmentService.addDesignation(departmentId, request);
        return new ResponseEntity<>(ApiResponse.success("Designation created successfully", response), HttpStatus.CREATED);
    }

    @GetMapping("/{departmentId}/designations")
    @Operation(summary = "Get designations by department")
    public ResponseEntity<ApiResponse<List<DesignationResponse>>> getDesignations(@PathVariable Long departmentId) {
        List<DesignationResponse> designations = departmentService.getDesignationsByDepartment(departmentId);
        return ResponseEntity.ok(ApiResponse.success("Designations retrieved successfully", designations));
    }
}

