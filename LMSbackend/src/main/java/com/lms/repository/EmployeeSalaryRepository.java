package com.lms.repository;

import com.lms.entity.EmployeeSalary;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EmployeeSalaryRepository extends JpaRepository<EmployeeSalary, Long> {
    List<EmployeeSalary> findByIsActiveTrueOrderByIdAsc();
    List<EmployeeSalary> findAllByOrderByIdAsc();
}

