package com.lms.service;

import com.lms.dto.ApplyLeaveRequest;
import com.lms.dto.LeaveRequestResponse;
import com.lms.dto.RejectLeaveRequest;
import com.lms.entity.Employee;
import com.lms.entity.LeaveBalance;
import com.lms.entity.LeaveRequest;
import com.lms.entity.LeaveRequestStatus;
import com.lms.entity.LeaveType;
import com.lms.exception.BadRequestException;
import com.lms.repository.LeaveBalanceRepository;
import com.lms.repository.LeaveRequestRepository;
import com.lms.repository.LeaveTypeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LeaveServiceTest {

    @Mock
    private LeaveTypeRepository leaveTypeRepository;
    @Mock
    private LeaveRequestRepository leaveRequestRepository;
    @Mock
    private LeaveBalanceRepository leaveBalanceRepository;
    @Mock
    private EmployeeService employeeService;

    @InjectMocks
    private LeaveService leaveService;

    private Employee employee;
    private LeaveType paidLeaveType;
    private LeaveType unpaidLeaveType;
    private LeaveBalance balance;

    @BeforeEach
    void setUp() {
        employee = Employee.builder()
                .id(1L)
                .employeeCode("EMP001")
                .firstName("John")
                .lastName("Doe")
                .build();

        paidLeaveType = LeaveType.builder()
                .id(1L)
                .name("CASUAL")
                .isPaid(true)
                .maxDaysPerYear(12)
                .build();

        unpaidLeaveType = LeaveType.builder()
                .id(2L)
                .name("UNPAID")
                .isPaid(false)
                .maxDaysPerYear(0)
                .build();

        balance = LeaveBalance.builder()
                .id(1L)
                .employee(employee)
                .leaveType(paidLeaveType)
                .year(2026)
                .totalDays(12)
                .usedDays(2)
                .balanceDays(10)
                .build();
    }

    @Test
    @DisplayName("Should successfully apply for paid leave when balance is sufficient")
    void testApplyLeave_Success() {
        ApplyLeaveRequest request = ApplyLeaveRequest.builder()
                .employeeId(1L)
                .leaveTypeId(1L)
                .startDate(LocalDate.of(2026, 11, 10))
                .endDate(LocalDate.of(2026, 11, 12)) // 3 days
                .reason("Personal work")
                .build();

        when(employeeService.getEmployeeEntityById(1L)).thenReturn(employee);
        when(leaveTypeRepository.findById(1L)).thenReturn(Optional.of(paidLeaveType));
        when(leaveBalanceRepository.findByEmployeeIdAndLeaveTypeIdAndYear(1L, 1L, 2026))
                .thenReturn(Optional.of(balance));

        LeaveRequest savedRequest = LeaveRequest.builder()
                .id(100L)
                .employee(employee)
                .leaveType(paidLeaveType)
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .totalDays(3)
                .status(LeaveRequestStatus.PENDING)
                .build();
        when(leaveRequestRepository.save(any(LeaveRequest.class))).thenReturn(savedRequest);

        LeaveRequestResponse response = leaveService.applyLeave(request);

        assertNotNull(response);
        assertEquals(3, response.getTotalDays());
        assertEquals(LeaveRequestStatus.PENDING, response.getStatus());
        verify(leaveRequestRepository, times(1)).save(any(LeaveRequest.class));
    }

    @Test
    @DisplayName("Should throw BadRequestException when leave balance is insufficient")
    void testApplyLeave_InsufficientBalance() {
        ApplyLeaveRequest request = ApplyLeaveRequest.builder()
                .employeeId(1L)
                .leaveTypeId(1L)
                .startDate(LocalDate.of(2026, 11, 1))
                .endDate(LocalDate.of(2026, 11, 20)) // 20 days, balance is 10
                .reason("Vacation")
                .build();

        when(employeeService.getEmployeeEntityById(1L)).thenReturn(employee);
        when(leaveTypeRepository.findById(1L)).thenReturn(Optional.of(paidLeaveType));
        when(leaveBalanceRepository.findByEmployeeIdAndLeaveTypeIdAndYear(1L, 1L, 2026))
                .thenReturn(Optional.of(balance));

        assertThrows(BadRequestException.class, () -> leaveService.applyLeave(request));
        verify(leaveRequestRepository, never()).save(any(LeaveRequest.class));
    }

    @Test
    @DisplayName("Should approve leave request and deduct balance for paid leave")
    void testApproveLeave_DeductsBalance() {
        LeaveRequest leaveRequest = LeaveRequest.builder()
                .id(50L)
                .employee(employee)
                .leaveType(paidLeaveType)
                .startDate(LocalDate.of(2026, 11, 10))
                .endDate(LocalDate.of(2026, 11, 12))
                .totalDays(3)
                .status(LeaveRequestStatus.PENDING)
                .build();

        when(leaveRequestRepository.findById(50L)).thenReturn(Optional.of(leaveRequest));
        when(leaveBalanceRepository.findByEmployeeIdAndLeaveTypeIdAndYear(1L, 1L, 2026))
                .thenReturn(Optional.of(balance));
        when(leaveRequestRepository.save(any(LeaveRequest.class))).thenReturn(leaveRequest);

        LeaveRequestResponse response = leaveService.approveLeave(50L);

        assertNotNull(response);
        assertEquals(LeaveRequestStatus.APPROVED, leaveRequest.getStatus());
        assertEquals(5, balance.getUsedDays());     // 2 + 3
        assertEquals(7, balance.getBalanceDays());  // 10 - 3
        verify(leaveBalanceRepository, times(1)).save(balance);
    }

    @Test
    @DisplayName("Should calculate total unpaid leave days in a month accurately")
    void testCalculateUnpaidLeaveDaysInMonth() {
        LeaveRequest req1 = LeaveRequest.builder()
                .id(1L)
                .employee(employee)
                .leaveType(unpaidLeaveType)
                .startDate(LocalDate.of(2026, 11, 5))
                .endDate(LocalDate.of(2026, 11, 7)) // 3 days
                .status(LeaveRequestStatus.APPROVED)
                .build();

        LeaveRequest req2 = LeaveRequest.builder()
                .id(2L)
                .employee(employee)
                .leaveType(unpaidLeaveType)
                .startDate(LocalDate.of(2026, 11, 28))
                .endDate(LocalDate.of(2026, 12, 2)) // 3 days in Nov (28, 29, 30)
                .status(LeaveRequestStatus.APPROVED)
                .build();

        when(leaveRequestRepository.findApprovedLeavesInPeriod(eq(1L), eq(LeaveRequestStatus.APPROVED), any(), any()))
                .thenReturn(List.of(req1, req2));

        int unpaidDays = leaveService.calculateUnpaidLeaveDaysInMonth(1L, 2026, 11);

        assertEquals(6, unpaidDays); // 3 days from req1 + 3 days in Nov from req2
    }
}

