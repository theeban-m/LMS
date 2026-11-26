package com.lms.repository;

import com.lms.entity.EmployeeSalary;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EmployeeSalaryRepository extends JpaRepository<EmployeeSalary, Long> {
    List<EmployeeSalary> findByEmployeeIdOrderByEffectiveFromDesc(Long employeeId);
    Optional<EmployeeSalary> findByEmployeeIdAndIsActiveTrue(Long employeeId);
}

