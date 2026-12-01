package com.lms.controller;

import com.lms.common.ApiResponse;
import com.lms.dto.*;
import com.lms.entity.LeaveRequestStatus;
import com.lms.service.LeaveService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/leaves")
@Tag(name = "Leave Management", description = "APIs for leave types, leave requests, approval, rejection, and balances")
public class LeaveController {

    private final LeaveService leaveService;

    public LeaveController(LeaveService leaveService) {
        this.leaveService = leaveService;
    }

    @PostMapping("/types")
    @Operation(summary = "Create a new leave type")
    public ResponseEntity<ApiResponse<LeaveTypeResponse>> createLeaveType(@Valid @RequestBody CreateLeaveTypeRequest request) {
        LeaveTypeResponse response = leaveService.createLeaveType(request);
        return new ResponseEntity<>(ApiResponse.success("Leave type created successfully", response), HttpStatus.CREATED);
    }

    @GetMapping("/types")
    @Operation(summary = "Get all leave types")
    public ResponseEntity<ApiResponse<List<LeaveTypeResponse>>> getAllLeaveTypes() {
        List<LeaveTypeResponse> types = leaveService.getAllLeaveTypes();
        return ResponseEntity.ok(ApiResponse.success("Leave types retrieved successfully", types));
    }

    @PostMapping
    @Operation(summary = "Apply for leave")
    public ResponseEntity<ApiResponse<LeaveRequestResponse>> applyLeave(@Valid @RequestBody ApplyLeaveRequest request) {
        LeaveRequestResponse response = leaveService.applyLeave(request);
        return new ResponseEntity<>(ApiResponse.success("Leave request submitted successfully", response), HttpStatus.CREATED);
    }

    @GetMapping
    @Operation(summary = "Get all leave requests (optionally filtered by status)")
    public ResponseEntity<ApiResponse<List<LeaveRequestResponse>>> getAllLeaves(
            @RequestParam(required = false) LeaveRequestStatus status) {
        List<LeaveRequestResponse> leaves = leaveService.getAllLeaveRequests(status);
        return ResponseEntity.ok(ApiResponse.success("Leave requests retrieved successfully", leaves));
    }

    @GetMapping("/employee/{employeeId}")
    @Operation(summary = "Get leave requests for a specific employee")
    public ResponseEntity<ApiResponse<List<LeaveRequestResponse>>> getEmployeeLeaves(@PathVariable Long employeeId) {
        List<LeaveRequestResponse> leaves = leaveService.getEmployeeLeaveRequests(employeeId);
        return ResponseEntity.ok(ApiResponse.success("Employee leave requests retrieved successfully", leaves));
    }

    @GetMapping("/employee/{employeeId}/balances")
    @Operation(summary = "Get leave balances for a specific employee")
    public ResponseEntity<ApiResponse<List<LeaveBalanceResponse>>> getEmployeeBalances(
            @PathVariable Long employeeId,
            @RequestParam(required = false) Integer year) {
        List<LeaveBalanceResponse> balances = leaveService.getEmployeeLeaveBalances(employeeId, year);
        return ResponseEntity.ok(ApiResponse.success("Employee leave balances retrieved successfully", balances));
    }

    @PutMapping("/{id}/approve")
    @Operation(summary = "Approve leave request")
    public ResponseEntity<ApiResponse<LeaveRequestResponse>> approveLeave(@PathVariable Long id) {
        LeaveRequestResponse approved = leaveService.approveLeave(id);
        return ResponseEntity.ok(ApiResponse.success("Leave approved successfully", approved));
    }

    @PutMapping("/{id}/reject")
    @Operation(summary = "Reject leave request")
    public ResponseEntity<ApiResponse<LeaveRequestResponse>> rejectLeave(
            @PathVariable Long id,
            @Valid @RequestBody RejectLeaveRequest request) {
        LeaveRequestResponse rejected = leaveService.rejectLeave(id, request);
        return ResponseEntity.ok(ApiResponse.success("Leave rejected successfully", rejected));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a pending leave request")
    public ResponseEntity<ApiResponse<LeaveRequestResponse>> updateLeave(
            @PathVariable Long id,
            @Valid @RequestBody ApplyLeaveRequest request) {
        LeaveRequestResponse updated = leaveService.updateLeave(id, request);
        return ResponseEntity.ok(ApiResponse.success("Leave request updated successfully", updated));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete/cancel a pending leave request")
    public ResponseEntity<ApiResponse<Void>> deleteLeave(@PathVariable Long id) {
        leaveService.deleteLeave(id);
        return ResponseEntity.ok(ApiResponse.success("Leave request deleted successfully", null));
    }
}

