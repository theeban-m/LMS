package com.lms.dto;

import com.lms.entity.PayrollStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PayrollRunResponse {

    private Long id;
    private Integer payrollMonth;
    private Integer payrollYear;
    private PayrollStatus status;
    private Integer totalEmployees;
    private BigDecimal totalGross;
    private BigDecimal totalDeductions;
    private BigDecimal totalNet;
    private LocalDateTime processedAt;
    private LocalDateTime approvedAt;
    private String approvedBy;
    private LocalDateTime createdAt;
}

