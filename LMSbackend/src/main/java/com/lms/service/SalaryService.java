package com.lms.service;

import com.lms.dto.AssignSalaryRequest;
import com.lms.dto.SalaryResponse;
import com.lms.dto.UpdateSalaryRequest;
import com.lms.entity.Employee;
import com.lms.entity.EmployeeSalary;
import com.lms.exception.BadRequestException;
import com.lms.exception.ResourceNotFoundException;
import com.lms.repository.EmployeeRepository;
import com.lms.repository.EmployeeSalaryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class SalaryService {

    private final EmployeeSalaryRepository employeeSalaryRepository;
    private final EmployeeRepository employeeRepository;

    public SalaryService(EmployeeSalaryRepository employeeSalaryRepository, EmployeeRepository employeeRepository) {
        this.employeeSalaryRepository = employeeSalaryRepository;
        this.employeeRepository = employeeRepository;
    }

    public SalaryResponse createSalary(AssignSalaryRequest request) {
        EmployeeSalary newSalary = new EmployeeSalary();
        newSalary.setName(request.getName().trim());
        newSalary.setBasicSalary(request.getBasicSalary());
        newSalary.setHra(request.getHra());
        newSalary.setAllowances(request.getAllowances());
        newSalary.setDeductions(request.getDeductions());
        newSalary.setEffectiveFrom(LocalDate.now());
        newSalary.setIsActive(request.getIsActive() != null ? request.getIsActive() : true);

        EmployeeSalary saved = employeeSalaryRepository.save(newSalary);
        return mapToResponse(saved);
    }

    public SalaryResponse updateSalary(Long id, UpdateSalaryRequest request) {
        EmployeeSalary salary = getSalaryEntityById(id);
        salary.setName(request.getName().trim());
        salary.setBasicSalary(request.getBasicSalary());
        salary.setHra(request.getHra());
        salary.setAllowances(request.getAllowances());
        salary.setDeductions(request.getDeductions());
        if (request.getIsActive() != null) {
            salary.setIsActive(request.getIsActive());
        }

        EmployeeSalary updated = employeeSalaryRepository.save(salary);
        return mapToResponse(updated);
    }

    @Transactional(readOnly = true)
    public List<SalaryResponse> getAllSalaries(Boolean activeOnly) {
        List<EmployeeSalary> salaries = Boolean.TRUE.equals(activeOnly)
                ? employeeSalaryRepository.findByIsActiveTrueOrderByIdAsc()
                : employeeSalaryRepository.findAllByOrderByIdAsc();
        List<SalaryResponse> responses = new ArrayList<>();
        for (EmployeeSalary sal : salaries) {
            responses.add(mapToResponse(sal));
        }
        return responses;
    }

    @Transactional(readOnly = true)
    public SalaryResponse getSalaryById(Long id) {
        return mapToResponse(getSalaryEntityById(id));
    }

    @Transactional(readOnly = true)
    public SalaryResponse getSalaryByEmployeeId(Long employeeId) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found with id: " + employeeId));
        if (employee.getSalary() == null) {
            throw new ResourceNotFoundException("No salary structure mapped for employee id: " + employeeId);
        }
        return mapToResponse(employee.getSalary());
    }

    public void deleteSalary(Long id) {
        EmployeeSalary salary = getSalaryEntityById(id);
        if (employeeRepository.existsBySalaryId(id)) {
            throw new BadRequestException("Cannot delete salary structure because it is assigned to one or more employees.");
        }
        employeeSalaryRepository.delete(salary);
    }

    @Transactional(readOnly = true)
    public EmployeeSalary getSalaryEntityById(Long id) {
        return employeeSalaryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Salary structure not found with id: " + id));
    }

    private SalaryResponse mapToResponse(EmployeeSalary sal) {
        BigDecimal gross = sal.getBasicSalary().add(sal.getHra()).add(sal.getAllowances());
        BigDecimal net = gross.subtract(sal.getDeductions());

        SalaryResponse response = new SalaryResponse();
        response.setId(sal.getId());
        response.setName(sal.getName() != null && !sal.getName().isBlank() ? sal.getName() : "Salary #" + sal.getId());
        response.setBasicSalary(sal.getBasicSalary());
        response.setHra(sal.getHra());
        response.setAllowances(sal.getAllowances());
        response.setGrossSalary(gross);
        response.setDeductions(sal.getDeductions());
        response.setNetSalary(net);
        response.setIsActive(sal.getIsActive());
        response.setCreatedAt(sal.getCreatedAt());
        return response;
    }
}
