package com.lms.repository;

import com.lms.entity.Payslip;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PayslipRepository extends JpaRepository<Payslip, Long> {
    Optional<Payslip> findByPayslipNumber(String payslipNumber);
    Optional<Payslip> findByPayrollDetailId(Long payrollDetailId);
    List<Payslip> findByEmployeeIdOrderByGeneratedAtDesc(Long employeeId);
}

