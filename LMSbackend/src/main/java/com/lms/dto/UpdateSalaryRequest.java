package com.lms.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateSalaryRequest {

    @NotBlank(message = "Salary structure name is required")
    @Size(max = 100, message = "Salary structure name must not exceed 100 characters")
    private String name;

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

    private Boolean isActive;
}

