package com.lms.service;

import com.lms.dto.AssignSalaryRequest;
import com.lms.dto.SalaryResponse;
import com.lms.dto.UpdateSalaryRequest;
import com.lms.entity.Employee;
import com.lms.entity.EmployeeSalary;
import com.lms.exception.ResourceNotFoundException;
import com.lms.repository.EmployeeSalaryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class SalaryService {

    private final EmployeeSalaryRepository employeeSalaryRepository;
    private final EmployeeService employeeService;

    public SalaryService(EmployeeSalaryRepository employeeSalaryRepository, EmployeeService employeeService) {
        this.employeeSalaryRepository = employeeSalaryRepository;
        this.employeeService = employeeService;
    }

    public SalaryResponse assignSalary(AssignSalaryRequest request) {
        Employee employee = employeeService.getEmployeeEntityById(request.getEmployeeId());

        // Deactivate the old active salary if the employee already has one
        Optional<EmployeeSalary> currentActiveOpt = employeeSalaryRepository.findByEmployeeIdAndIsActiveTrue(employee.getId());
        if (currentActiveOpt.isPresent()) {
            EmployeeSalary current = currentActiveOpt.get();
            current.setIsActive(false);
            if (request.getEffectiveFrom().isAfter(current.getEffectiveFrom())) {
                current.setEffectiveTo(request.getEffectiveFrom().minusDays(1));
            } else {
                current.setEffectiveTo(request.getEffectiveFrom());
            }
            employeeSalaryRepository.save(current);
        }

        EmployeeSalary newSalary = new EmployeeSalary();
        newSalary.setEmployee(employee);
        newSalary.setBasicSalary(request.getBasicSalary());
        newSalary.setHra(request.getHra());
        newSalary.setAllowances(request.getAllowances());
        newSalary.setDeductions(request.getDeductions());
        newSalary.setEffectiveFrom(request.getEffectiveFrom());
        newSalary.setIsActive(true);

        EmployeeSalary saved = employeeSalaryRepository.save(newSalary);
        return mapToResponse(saved);
    }

    public SalaryResponse updateSalary(Long id, UpdateSalaryRequest request) {
        Optional<EmployeeSalary> optionalSalary = employeeSalaryRepository.findById(id);
        if (optionalSalary.isEmpty()) {
            throw new ResourceNotFoundException("Salary structure not found with id: " + id);
        }

        EmployeeSalary salary = optionalSalary.get();
        salary.setBasicSalary(request.getBasicSalary());
        salary.setHra(request.getHra());
        salary.setAllowances(request.getAllowances());
        salary.setDeductions(request.getDeductions());
        salary.setEffectiveFrom(request.getEffectiveFrom());
        salary.setEffectiveTo(request.getEffectiveTo());

        EmployeeSalary updated = employeeSalaryRepository.save(salary);
        return mapToResponse(updated);
    }

    @Transactional(readOnly = true)
    public SalaryResponse getActiveSalaryByEmployeeId(Long employeeId) {
        employeeService.getEmployeeEntityById(employeeId);

        Optional<EmployeeSalary> optionalSalary = employeeSalaryRepository.findByEmployeeIdAndIsActiveTrue(employeeId);
        if (optionalSalary.isEmpty()) {
            throw new ResourceNotFoundException("No active salary structure found for employee id: " + employeeId);
        }

        return mapToResponse(optionalSalary.get());
    }

    @Transactional(readOnly = true)
    public List<SalaryResponse> getSalaryHistoryByEmployeeId(Long employeeId) {
        employeeService.getEmployeeEntityById(employeeId);

        List<EmployeeSalary> salaries = employeeSalaryRepository.findByEmployeeIdOrderByEffectiveFromDesc(employeeId);
        List<SalaryResponse> responses = new ArrayList<>();
        for (EmployeeSalary sal : salaries) {
            responses.add(mapToResponse(sal));
        }
        return responses;
    }

    @Transactional(readOnly = true)
    public Optional<EmployeeSalary> getActiveSalaryEntity(Long employeeId) {
        return employeeSalaryRepository.findByEmployeeIdAndIsActiveTrue(employeeId);
    }

    private SalaryResponse mapToResponse(EmployeeSalary sal) {
        BigDecimal gross = sal.getBasicSalary().add(sal.getHra()).add(sal.getAllowances());
        BigDecimal net = gross.subtract(sal.getDeductions());

        String employeeName = "";
        String employeeCode = "";
        Long empId = null;
        if (sal.getEmployee() != null) {
            empId = sal.getEmployee().getId();
            employeeName = sal.getEmployee().getFirstName() + " " + sal.getEmployee().getLastName();
            employeeCode = sal.getEmployee().getEmployeeCode();
        }

        SalaryResponse response = new SalaryResponse();
        response.setId(sal.getId());
        response.setEmployeeId(empId);
        response.setEmployeeCode(employeeCode);
        response.setEmployeeName(employeeName);
        response.setBasicSalary(sal.getBasicSalary());
        response.setHra(sal.getHra());
        response.setAllowances(sal.getAllowances());
        response.setGrossSalary(gross);
        response.setDeductions(sal.getDeductions());
        response.setNetSalary(net);
        response.setEffectiveFrom(sal.getEffectiveFrom());
        response.setEffectiveTo(sal.getEffectiveTo());
        response.setIsActive(sal.getIsActive());
        response.setCreatedAt(sal.getCreatedAt());
        return response;
    }
}
