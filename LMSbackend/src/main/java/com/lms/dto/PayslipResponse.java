package com.lms.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PayslipResponse {

    private Long id;
    private String payslipNumber;
    private Long employeeId;
    private String employeeCode;
    private String employeeName;
    private String email;
    private String phone;
    private LocalDate joiningDate;
    private String departmentName;
    private String designationTitle;
    private Integer payrollMonth;
    private Integer payrollYear;
    private LocalDate payDate;
    private BigDecimal basicSalary;
    private BigDecimal hra;
    private BigDecimal allowances;
    private BigDecimal grossSalary;
    private Integer unpaidLeaveDays;
    private BigDecimal unpaidLeaveDeduction;
    private BigDecimal standardDeductions;
    private BigDecimal totalDeductions;
    private BigDecimal netSalary;
    private LocalDateTime generatedAt;
}

