package com.lms.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PayrollDetailResponse {

    private Long id;
    private Long payrollRunId;
    private Long employeeId;
    private String employeeCode;
    private String employeeName;
    private BigDecimal basicSalary;
    private BigDecimal hra;
    private BigDecimal allowances;
    private BigDecimal grossSalary;
    private Integer unpaidLeaveDays;
    private BigDecimal unpaidLeaveDeduction;
    private BigDecimal standardDeductions;
    private BigDecimal totalDeductions;
    private BigDecimal netSalary;
    private List<PayrollDeductionResponse> deductions;
}

