package com.lms.service;

import com.lms.dto.AssignSalaryRequest;
import com.lms.dto.SalaryResponse;
import com.lms.entity.Employee;
import com.lms.entity.EmployeeSalary;
import com.lms.repository.EmployeeSalaryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SalaryServiceTest {

    @Mock
    private EmployeeSalaryRepository employeeSalaryRepository;

    @Mock
    private EmployeeService employeeService;

    @InjectMocks
    private SalaryService salaryService;

    private Employee employee;
    private AssignSalaryRequest request;

    @BeforeEach
    void setUp() {
        employee = Employee.builder()
                .id(1L)
                .employeeCode("EMP001")
                .firstName("John")
                .lastName("Doe")
                .build();

        request = AssignSalaryRequest.builder()
                .employeeId(1L)
                .basicSalary(new BigDecimal("30000.00"))
                .hra(new BigDecimal("10000.00"))
                .allowances(new BigDecimal("5000.00"))
                .deductions(new BigDecimal("3000.00"))
                .effectiveFrom(LocalDate.of(2026, 1, 1))
                .build();
    }

    @Test
    @DisplayName("Should assign salary and calculate gross & net correctly")
    void testAssignSalary_Success() {
        when(employeeService.getEmployeeEntityById(1L)).thenReturn(employee);
        when(employeeSalaryRepository.findByEmployeeIdAndIsActiveTrue(1L)).thenReturn(Optional.empty());

        EmployeeSalary savedSalary = EmployeeSalary.builder()
                .id(10L)
                .employee(employee)
                .basicSalary(request.getBasicSalary())
                .hra(request.getHra())
                .allowances(request.getAllowances())
                .deductions(request.getDeductions())
                .effectiveFrom(request.getEffectiveFrom())
                .isActive(true)
                .build();

        when(employeeSalaryRepository.save(any(EmployeeSalary.class))).thenReturn(savedSalary);

        SalaryResponse response = salaryService.assignSalary(request);

        assertNotNull(response);
        assertEquals(new BigDecimal("45000.00"), response.getGrossSalary()); // 30000 + 10000 + 5000
        assertEquals(new BigDecimal("42000.00"), response.getNetSalary());   // 45000 - 3000
        assertTrue(response.getIsActive());
        verify(employeeSalaryRepository, times(1)).save(any(EmployeeSalary.class));
    }

    @Test
    @DisplayName("Should deactivate previous active salary when revising salary")
    void testAssignSalary_DeactivatesPrevious() {
        EmployeeSalary oldSalary = EmployeeSalary.builder()
                .id(5L)
                .employee(employee)
                .basicSalary(new BigDecimal("25000.00"))
                .hra(new BigDecimal("8000.00"))
                .allowances(new BigDecimal("3000.00"))
                .deductions(new BigDecimal("2000.00"))
                .effectiveFrom(LocalDate.of(2025, 1, 1))
                .isActive(true)
                .build();

        when(employeeService.getEmployeeEntityById(1L)).thenReturn(employee);
        when(employeeSalaryRepository.findByEmployeeIdAndIsActiveTrue(1L)).thenReturn(Optional.of(oldSalary));

        EmployeeSalary newSalary = EmployeeSalary.builder()
                .id(10L)
                .employee(employee)
                .basicSalary(request.getBasicSalary())
                .hra(request.getHra())
                .allowances(request.getAllowances())
                .deductions(request.getDeductions())
                .effectiveFrom(request.getEffectiveFrom())
                .isActive(true)
                .build();

        when(employeeSalaryRepository.save(any(EmployeeSalary.class))).thenReturn(newSalary);

        SalaryResponse response = salaryService.assignSalary(request);

        assertNotNull(response);
        assertFalse(oldSalary.getIsActive());
        assertEquals(LocalDate.of(2025, 12, 31), oldSalary.getEffectiveTo());
        verify(employeeSalaryRepository, times(2)).save(any(EmployeeSalary.class));
    }
}

