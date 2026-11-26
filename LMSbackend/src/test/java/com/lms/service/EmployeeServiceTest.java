package com.lms.service;

import com.lms.dto.CreateEmployeeRequest;
import com.lms.dto.EmployeeResponse;
import com.lms.entity.Department;
import com.lms.entity.Employee;
import com.lms.entity.EmployeeStatus;
import com.lms.exception.DuplicateResourceException;
import com.lms.repository.EmployeeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private DepartmentService departmentService;

    @InjectMocks
    private EmployeeService employeeService;

    private CreateEmployeeRequest request;
    private Employee employee;

    @BeforeEach
    void setUp() {
        request = CreateEmployeeRequest.builder()
                .employeeCode("EMP001")
                .firstName("John")
                .lastName("Doe")
                .email("john.doe@company.com")
                .phone("9876543210")
                .joiningDate(LocalDate.of(2025, 1, 15))
                .departmentId(1L)
                .build();

        Department department = Department.builder()
                .id(1L)
                .name("Engineering")
                .code("ENG")
                .build();

        employee = Employee.builder()
                .id(1L)
                .employeeCode("EMP001")
                .firstName("John")
                .lastName("Doe")
                .email("john.doe@company.com")
                .phone("9876543210")
                .joiningDate(LocalDate.of(2025, 1, 15))
                .department(department)
                .status(EmployeeStatus.ACTIVE)
                .build();
    }

    @Test
    @DisplayName("Should successfully create a new employee")
    void testCreateEmployee_Success() {
        when(employeeRepository.existsByEmployeeCodeIgnoreCase("EMP001")).thenReturn(false);
        when(employeeRepository.existsByEmailIgnoreCase("john.doe@company.com")).thenReturn(false);
        when(departmentService.getDepartmentEntityById(1L)).thenReturn(employee.getDepartment());
        when(employeeRepository.save(any(Employee.class))).thenReturn(employee);

        EmployeeResponse response = employeeService.createEmployee(request);

        assertNotNull(response);
        assertEquals("EMP001", response.getEmployeeCode());
        assertEquals("John", response.getFirstName());
        assertEquals(EmployeeStatus.ACTIVE, response.getStatus());
        verify(employeeRepository, times(1)).save(any(Employee.class));
    }

    @Test
    @DisplayName("Should throw DuplicateResourceException when employee code exists")
    void testCreateEmployee_DuplicateCode() {
        when(employeeRepository.existsByEmployeeCodeIgnoreCase("EMP001")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> employeeService.createEmployee(request));
        verify(employeeRepository, never()).save(any(Employee.class));
    }

    @Test
    @DisplayName("Should successfully update employee status to INACTIVE")
    void testUpdateEmployeeStatus() {
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(employeeRepository.save(any(Employee.class))).thenReturn(employee);

        EmployeeResponse response = employeeService.updateEmployeeStatus(1L, EmployeeStatus.INACTIVE);

        assertNotNull(response);
        assertEquals(EmployeeStatus.INACTIVE, employee.getStatus());
    }
}

