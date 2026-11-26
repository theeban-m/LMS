package com.lms.service;

import com.lms.dto.ApprovePayrollRequest;
import com.lms.dto.PayrollRunDetailResponse;
import com.lms.dto.PayrollRunResponse;
import com.lms.dto.ProcessPayrollRequest;
import com.lms.entity.*;
import com.lms.exception.DuplicateResourceException;
import com.lms.repository.PayrollDeductionRepository;
import com.lms.repository.PayrollDetailRepository;
import com.lms.repository.PayrollRunRepository;
import com.lms.repository.PayslipRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PayrollServiceTest {

    @Mock
    private PayrollRunRepository payrollRunRepository;
    @Mock
    private PayrollDetailRepository payrollDetailRepository;
    @Mock
    private PayrollDeductionRepository payrollDeductionRepository;
    @Mock
    private EmployeeService employeeService;
    @Mock
    private SalaryService salaryService;
    @Mock
    private LeaveService leaveService;
    @Mock
    private PayslipRepository payslipRepository;

    @InjectMocks
    private PayrollService payrollService;

    private Employee employee;
    private EmployeeSalary salary;

    @BeforeEach
    void setUp() {
        employee = Employee.builder()
                .id(1L)
                .employeeCode("EMP001")
                .firstName("Alice")
                .lastName("Smith")
                .status(EmployeeStatus.ACTIVE)
                .build();

        salary = EmployeeSalary.builder()
                .id(1L)
                .employee(employee)
                .basicSalary(new BigDecimal("30000.00"))
                .hra(new BigDecimal("10000.00"))
                .allowances(new BigDecimal("5000.00"))
                .deductions(new BigDecimal("3000.00"))
                .effectiveFrom(LocalDate.of(2026, 1, 1))
                .isActive(true)
                .build();
    }

    @Test
    @DisplayName("Should correctly calculate Gross, LOP, Total Deductions and Net Salary")
    void testProcessPayroll_WithUnpaidLeaveDeduction() {
        ProcessPayrollRequest request = ProcessPayrollRequest.builder()
                .payrollMonth(11) // November (30 days)
                .payrollYear(2026)
                .build();

        when(payrollRunRepository.existsByPayrollMonthAndPayrollYear(11, 2026)).thenReturn(false);
        when(employeeService.getActiveEmployees()).thenReturn(List.of(employee));
        when(salaryService.getActiveSalaryEntity(1L)).thenReturn(Optional.of(salary));

        // 2 days unpaid leave (Loss of Pay)
        when(leaveService.calculateUnpaidLeaveDaysInMonth(1L, 2026, 11)).thenReturn(2);

        PayrollRun mockRun = PayrollRun.builder()
                .id(100L)
                .payrollMonth(11)
                .payrollYear(2026)
                .status(PayrollStatus.PROCESSED)
                .build();
        when(payrollRunRepository.save(any(PayrollRun.class))).thenReturn(mockRun);

        when(payrollDetailRepository.save(any(PayrollDetail.class))).thenAnswer(invocation -> {
            PayrollDetail detail = invocation.getArgument(0);
            detail.setId(200L);
            return detail;
        });

        when(payrollDeductionRepository.save(any(PayrollDeduction.class))).thenAnswer(invocation -> {
            PayrollDeduction deduction = invocation.getArgument(0);
            deduction.setId(300L);
            return deduction;
        });

        PayrollRunDetailResponse response = payrollService.processPayroll(request);

        assertNotNull(response);
        assertEquals(1, response.getEmployeePayrollDetails().size());

        var detail = response.getEmployeePayrollDetails().get(0);

        // Gross = 30000 + 10000 + 5000 = 45000
        assertEquals(new BigDecimal("45000.00"), detail.getGrossSalary());

        // Daily Rate = 45000 / 30 = 1500.00
        // LOP for 2 days = 1500 * 2 = 3000.00
        assertEquals(new BigDecimal("3000.00"), detail.getUnpaidLeaveDeduction());

        // Total deductions = Standard (3000) + LOP (3000) = 6000.00
        assertEquals(new BigDecimal("6000.00"), detail.getTotalDeductions());

        // Net Salary = Gross (45000) - Total Deductions (6000) = 39000.00
        assertEquals(new BigDecimal("39000.00"), detail.getNetSalary());
    }

    @Test
    @DisplayName("Should prevent duplicate payroll processing for the same month and year")
    void testProcessPayroll_DuplicateRunPrevented() {
        ProcessPayrollRequest request = ProcessPayrollRequest.builder()
                .payrollMonth(11)
                .payrollYear(2026)
                .build();

        when(payrollRunRepository.existsByPayrollMonthAndPayrollYear(11, 2026)).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> payrollService.processPayroll(request));
        verify(payrollRunRepository, never()).save(any(PayrollRun.class));
    }

    @Test
    @DisplayName("Should approve payroll and generate payslips for all processed employees")
    void testApprovePayroll_GeneratesPayslips() {
        PayrollRun run = PayrollRun.builder()
                .id(100L)
                .payrollMonth(11)
                .payrollYear(2026)
                .status(PayrollStatus.PROCESSED)
                .build();

        PayrollDetail detail = PayrollDetail.builder()
                .id(200L)
                .payrollRun(run)
                .employee(employee)
                .build();

        when(payrollRunRepository.findById(100L)).thenReturn(Optional.of(run));
        when(payrollRunRepository.save(any(PayrollRun.class))).thenReturn(run);
        when(payrollDetailRepository.findByPayrollRunId(100L)).thenReturn(List.of(detail));
        when(payslipRepository.findByPayrollDetailId(200L)).thenReturn(Optional.empty());

        ApprovePayrollRequest request = ApprovePayrollRequest.builder()
                .approvedBy("HR_MANAGER")
                .build();

        PayrollRunResponse response = payrollService.approvePayroll(100L, request);

        assertNotNull(response);
        assertEquals(PayrollStatus.APPROVED, response.getStatus());
        assertEquals("HR_MANAGER", response.getApprovedBy());
        verify(payslipRepository, times(1)).save(any(Payslip.class));
    }
}

