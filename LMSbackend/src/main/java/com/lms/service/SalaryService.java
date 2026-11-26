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

        EmployeeSalary newSalary = EmployeeSalary.builder()
                .employee(employee)
                .basicSalary(request.getBasicSalary())
                .hra(request.getHra())
                .allowances(request.getAllowances())
                .deductions(request.getDeductions())
                .effectiveFrom(request.getEffectiveFrom())
                .isActive(true)
                .build();

        EmployeeSalary saved = employeeSalaryRepository.save(newSalary);
        return mapToResponse(saved);
    }

    public SalaryResponse updateSalary(Long id, UpdateSalaryRequest request) {
        EmployeeSalary salary = employeeSalaryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Salary structure not found with id: " + id));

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

        EmployeeSalary salary = employeeSalaryRepository.findByEmployeeIdAndIsActiveTrue(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("No active salary structure found for employee id: " + employeeId));

        return mapToResponse(salary);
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

        return SalaryResponse.builder()
                .id(sal.getId())
                .employeeId(empId)
                .employeeCode(employeeCode)
                .employeeName(employeeName)
                .basicSalary(sal.getBasicSalary())
                .hra(sal.getHra())
                .allowances(sal.getAllowances())
                .grossSalary(gross)
                .deductions(sal.getDeductions())
                .netSalary(net)
                .effectiveFrom(sal.getEffectiveFrom())
                .effectiveTo(sal.getEffectiveTo())
                .isActive(sal.getIsActive())
                .createdAt(sal.getCreatedAt())
                .build();
    }
}

