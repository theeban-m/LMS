package com.lms.service;

import com.lms.dto.CreateEmployeeRequest;
import com.lms.dto.EmployeeResponse;
import com.lms.dto.UpdateEmployeeRequest;
import com.lms.entity.Department;
import com.lms.entity.Designation;
import com.lms.entity.Employee;
import com.lms.entity.EmployeeStatus;
import com.lms.exception.DuplicateResourceException;
import com.lms.exception.ResourceNotFoundException;
import com.lms.repository.EmployeeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final DepartmentService departmentService;

    public EmployeeService(EmployeeRepository employeeRepository, DepartmentService departmentService) {
        this.employeeRepository = employeeRepository;
        this.departmentService = departmentService;
    }

    public EmployeeResponse createEmployee(CreateEmployeeRequest request) {
        if (employeeRepository.existsByEmployeeCodeIgnoreCase(request.getEmployeeCode())) {
            throw new DuplicateResourceException("Employee with code '" + request.getEmployeeCode() + "' already exists");
        }

        if (employeeRepository.existsByEmailIgnoreCase(request.getEmail())) {
            throw new DuplicateResourceException("Employee with email '" + request.getEmail() + "' already exists");
        }

        Department department = null;
        if (request.getDepartmentId() != null) {
            department = departmentService.getDepartmentEntityById(request.getDepartmentId());
        }

        Designation designation = null;
        if (request.getDesignationId() != null) {
            designation = departmentService.getDesignationEntityById(request.getDesignationId());
        }

        Employee employee = Employee.builder()
                .employeeCode(request.getEmployeeCode().trim().toUpperCase())
                .firstName(request.getFirstName().trim())
                .lastName(request.getLastName().trim())
                .email(request.getEmail().trim().toLowerCase())
                .phone(request.getPhone())
                .joiningDate(request.getJoiningDate())
                .department(department)
                .designation(designation)
                .status(EmployeeStatus.ACTIVE)
                .build();

        Employee saved = employeeRepository.save(employee);
        return mapToResponse(saved);
    }

    public EmployeeResponse updateEmployee(Long id, UpdateEmployeeRequest request) {
        Employee employee = getEmployeeEntityById(id);

        String newEmail = request.getEmail().trim().toLowerCase();
        if (!employee.getEmail().equalsIgnoreCase(newEmail) && employeeRepository.existsByEmailIgnoreCase(newEmail)) {
            throw new DuplicateResourceException("Employee with email '" + newEmail + "' already exists");
        }

        Department department = null;
        if (request.getDepartmentId() != null) {
            department = departmentService.getDepartmentEntityById(request.getDepartmentId());
        }

        Designation designation = null;
        if (request.getDesignationId() != null) {
            designation = departmentService.getDesignationEntityById(request.getDesignationId());
        }

        employee.setFirstName(request.getFirstName().trim());
        employee.setLastName(request.getLastName().trim());
        employee.setEmail(newEmail);
        employee.setPhone(request.getPhone());
        employee.setJoiningDate(request.getJoiningDate());
        employee.setDepartment(department);
        employee.setDesignation(designation);

        Employee updated = employeeRepository.save(employee);
        return mapToResponse(updated);
    }

    @Transactional(readOnly = true)
    public EmployeeResponse getEmployeeById(Long id) {
        Employee employee = getEmployeeEntityById(id);
        return mapToResponse(employee);
    }

    @Transactional(readOnly = true)
    public List<EmployeeResponse> getAllEmployees(EmployeeStatus status) {
        List<Employee> employees;
        if (status != null) {
            employees = employeeRepository.findByStatus(status);
        } else {
            employees = employeeRepository.findAll();
        }

        List<EmployeeResponse> responses = new ArrayList<>();
        for (Employee emp : employees) {
            responses.add(mapToResponse(emp));
        }
        return responses;
    }

    public EmployeeResponse updateEmployeeStatus(Long id, EmployeeStatus newStatus) {
        Employee employee = getEmployeeEntityById(id);
        employee.setStatus(newStatus);
        Employee updated = employeeRepository.save(employee);
        return mapToResponse(updated);
    }

    @Transactional(readOnly = true)
    public Employee getEmployeeEntityById(Long id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found with id: " + id));
    }

    @Transactional(readOnly = true)
    public List<Employee> getActiveEmployees() {
        return employeeRepository.findByStatus(EmployeeStatus.ACTIVE);
    }

    private EmployeeResponse mapToResponse(Employee emp) {
        return EmployeeResponse.builder()
                .id(emp.getId())
                .employeeCode(emp.getEmployeeCode())
                .firstName(emp.getFirstName())
                .lastName(emp.getLastName())
                .email(emp.getEmail())
                .phone(emp.getPhone())
                .joiningDate(emp.getJoiningDate())
                .departmentId(emp.getDepartment() != null ? emp.getDepartment().getId() : null)
                .departmentName(emp.getDepartment() != null ? emp.getDepartment().getName() : null)
                .designationId(emp.getDesignation() != null ? emp.getDesignation().getId() : null)
                .designationTitle(emp.getDesignation() != null ? emp.getDesignation().getTitle() : null)
                .status(emp.getStatus())
                .createdAt(emp.getCreatedAt())
                .updatedAt(emp.getUpdatedAt())
                .build();
    }
}

