package com.lms.dto;

import com.lms.entity.Role;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthUserResponse {

    private boolean authenticated;
    private String email;
    private String name;
    private String picture;
    private Role role;
    private Long employeeId;
    private String employeeCode;
    private Long organizationId;
    private String organizationName;
    private boolean needsOrganization;
}
