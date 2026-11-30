package com.lms.repository;

import com.lms.entity.PayrollDetail;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PayrollDetailRepository extends JpaRepository<PayrollDetail, Long> {
    List<PayrollDetail> findByPayrollRunId(Long payrollRunId);
    Optional<PayrollDetail> findByPayrollRunIdAndEmployeeId(Long payrollRunId, Long employeeId);
    List<PayrollDetail> findByEmployeeIdOrderByCreatedAtDesc(Long employeeId);
}

