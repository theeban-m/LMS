package com.lms.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateLeaveTypeRequest {

    @NotBlank(message = "Leave type name is required")
    @Size(max = 50, message = "Leave type name must not exceed 50 characters")
    private String name;

    private String description;

    @NotNull(message = "isPaid flag is required")
    private Boolean isPaid;

    @NotNull(message = "Max days per year is required")
    @Min(value = 0, message = "Max days per year must be 0 or greater")
    private Integer maxDaysPerYear;
}

