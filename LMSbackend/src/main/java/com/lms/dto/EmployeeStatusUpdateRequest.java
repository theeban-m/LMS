package com.lms.dto;

import com.lms.entity.EmployeeStatus;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmployeeStatusUpdateRequest {

    @NotNull(message = "Employee status is required")
    private EmployeeStatus status;
}

