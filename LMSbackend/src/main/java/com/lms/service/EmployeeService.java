package com.lms.service;

import com.lms.dto.CreateEmployeeRequest;
import com.lms.dto.EmployeeResponse;
import com.lms.dto.UpdateEmployeeRequest;
import com.lms.entity.Department;
import com.lms.entity.Designation;
import com.lms.entity.Employee;
import com.lms.entity.EmployeeSalary;
import com.lms.entity.EmployeeStatus;
import com.lms.entity.Organization;
import com.lms.entity.Role;
import com.lms.exception.DuplicateResourceException;
import com.lms.exception.ResourceNotFoundException;
import com.lms.repository.EmployeeRepository;
import com.lms.repository.OrganizationRepository;
import com.lms.repository.EmployeeSalaryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final DepartmentService departmentService;
    private final OrganizationRepository organizationRepository;
    private final EmployeeSalaryRepository employeeSalaryRepository;

    public EmployeeService(
            EmployeeRepository employeeRepository,
            DepartmentService departmentService,
            OrganizationRepository organizationRepository,
            EmployeeSalaryRepository employeeSalaryRepository) {
        this.employeeRepository = employeeRepository;
        this.departmentService = departmentService;
        this.organizationRepository = organizationRepository;
        this.employeeSalaryRepository = employeeSalaryRepository;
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

        Organization organization = null;
        if (request.getOrganizationId() != null) {
            organization = organizationRepository.findById(request.getOrganizationId())
                    .orElseThrow(() -> new ResourceNotFoundException("Organization not found with id: " + request.getOrganizationId()));
        } else {
            List<Organization> orgs = organizationRepository.findAll();
            if (!orgs.isEmpty()) {
                organization = orgs.get(0);
            }
        }

        EmployeeSalary salary = null;
        if (request.getSalaryId() != null) {
            salary = employeeSalaryRepository.findById(request.getSalaryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Salary structure not found with id: " + request.getSalaryId()));
        }

        Employee employee = new Employee();
        employee.setEmployeeCode(request.getEmployeeCode().trim().toUpperCase());
        employee.setFirstName(request.getFirstName().trim());
        employee.setLastName(request.getLastName().trim());
        employee.setEmail(request.getEmail().trim().toLowerCase());
        employee.setPhone(request.getPhone());
        employee.setJoiningDate(request.getJoiningDate());
        employee.setDepartment(department);
        employee.setDesignation(designation);
        employee.setOrganization(organization);
        employee.setRole(request.getRole() != null ? request.getRole() : Role.EMPLOYEE);
        employee.setStatus(EmployeeStatus.ACTIVE);
        employee.setSalary(salary);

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

        EmployeeSalary salary = null;
        if (request.getSalaryId() != null) {
            salary = employeeSalaryRepository.findById(request.getSalaryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Salary structure not found with id: " + request.getSalaryId()));
        }

        employee.setFirstName(request.getFirstName().trim());
        employee.setLastName(request.getLastName().trim());
        employee.setEmail(newEmail);
        employee.setPhone(request.getPhone());
        employee.setJoiningDate(request.getJoiningDate());
        employee.setDepartment(department);
        employee.setDesignation(designation);
        if (request.getRole() != null) {
            employee.setRole(request.getRole());
        }
        employee.setSalary(salary);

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
        Optional<Employee> optionalEmployee = employeeRepository.findById(id);
        if (optionalEmployee.isEmpty()) {
            throw new ResourceNotFoundException("Employee not found with id: " + id);
        }
        return optionalEmployee.get();
    }

    @Transactional(readOnly = true)
    public List<Employee> getActiveEmployees() {
        return employeeRepository.findByStatus(EmployeeStatus.ACTIVE);
    }

    private EmployeeResponse mapToResponse(Employee emp) {
        EmployeeResponse response = new EmployeeResponse();
        response.setId(emp.getId());
        response.setEmployeeCode(emp.getEmployeeCode());
        response.setFirstName(emp.getFirstName());
        response.setLastName(emp.getLastName());
        response.setEmail(emp.getEmail());
        response.setPhone(emp.getPhone());
        response.setJoiningDate(emp.getJoiningDate());
        response.setRole(emp.getRole() != null ? emp.getRole() : Role.EMPLOYEE);
        response.setStatus(emp.getStatus());
        response.setCreatedAt(emp.getCreatedAt());
        response.setUpdatedAt(emp.getUpdatedAt());

        if (emp.getSalary() != null) {
            EmployeeSalary sal = emp.getSalary();
            BigDecimal gross = sal.getBasicSalary().add(sal.getHra()).add(sal.getAllowances());
            BigDecimal net = gross.subtract(sal.getDeductions());
            response.setSalaryId(sal.getId());
            response.setSalaryName(sal.getName());
            response.setBasicSalary(sal.getBasicSalary());
            response.setNetSalary(net);
        }

        if (emp.getDepartment() != null) {
            response.setDepartmentId(emp.getDepartment().getId());
            response.setDepartmentName(emp.getDepartment().getName());
        }
        if (emp.getDesignation() != null) {
            response.setDesignationId(emp.getDesignation().getId());
            response.setDesignationTitle(emp.getDesignation().getTitle());
        }
        if (emp.getOrganization() != null) {
            response.setOrganizationId(emp.getOrganization().getId());
            response.setOrganizationName(emp.getOrganization().getName());
        }
        return response;
    }
}
