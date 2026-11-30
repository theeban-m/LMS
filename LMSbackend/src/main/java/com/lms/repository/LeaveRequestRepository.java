package com.lms.repository;

import com.lms.entity.LeaveRequest;
import com.lms.entity.LeaveRequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {
    List<LeaveRequest> findByEmployeeIdOrderByCreatedAtDesc(Long employeeId);
    List<LeaveRequest> findByStatus(LeaveRequestStatus status);

    @Query("SELECT r FROM LeaveRequest r WHERE r.employee.id = :employeeId " +
           "AND r.status = :status " +
           "AND r.startDate <= :monthEnd AND r.endDate >= :monthStart")
    List<LeaveRequest> findApprovedLeavesInPeriod(@Param("employeeId") Long employeeId,
                                                @Param("status") LeaveRequestStatus status,
                                                @Param("monthStart") LocalDate monthStart,
                                                @Param("monthEnd") LocalDate monthEnd);
}

