package com.lms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateDesignationRequest {

    @NotBlank(message = "Designation title is required")
    @Size(max = 100, message = "Designation title must not exceed 100 characters")
    private String title;
}

