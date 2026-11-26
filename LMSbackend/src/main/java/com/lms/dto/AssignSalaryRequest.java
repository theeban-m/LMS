package com.lms.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AssignSalaryRequest {

    @NotNull(message = "Employee ID is required")
    private Long employeeId;

    @NotNull(message = "Basic salary is required")
    @DecimalMin(value = "0.0", message = "Basic salary must be greater than or equal to 0")
    private BigDecimal basicSalary;

    @NotNull(message = "HRA is required")
    @DecimalMin(value = "0.0", message = "HRA must be greater than or equal to 0")
    private BigDecimal hra;

    @NotNull(message = "Allowances amount is required")
    @DecimalMin(value = "0.0", message = "Allowances must be greater than or equal to 0")
    private BigDecimal allowances;

    @NotNull(message = "Deductions amount is required")
    @DecimalMin(value = "0.0", message = "Deductions must be greater than or equal to 0")
    private BigDecimal deductions;

    @NotNull(message = "Effective from date is required")
    private LocalDate effectiveFrom;
}

