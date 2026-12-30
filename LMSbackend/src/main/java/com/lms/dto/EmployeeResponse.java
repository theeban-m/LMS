package com.lms.dto;

import com.lms.entity.EmployeeStatus;
import com.lms.entity.Role;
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
public class EmployeeResponse {

    private Long id;
    private String employeeCode;
    private String firstName;
    private String lastName;
    private String email;
    private String phone;
    private LocalDate joiningDate;
    private Long departmentId;
    private String departmentName;
    private Long designationId;
    private String designationTitle;
    private Long organizationId;
    private String organizationName;
    private Role role;
    private EmployeeStatus status;
    private Long salaryId;
    private String salaryName;
    private BigDecimal basicSalary;
    private BigDecimal netSalary;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

