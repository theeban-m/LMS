package com.lms.controller;

import com.lms.common.ApiResponse;
import com.lms.dto.AuthUserResponse;
import com.lms.entity.Employee;
import com.lms.entity.Organization;
import com.lms.entity.Role;
import com.lms.repository.EmployeeRepository;
import com.lms.repository.OrganizationRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "OAuth2 current user & role resolution APIs")
public class AuthController {

    private final EmployeeRepository employeeRepository;
    private final OrganizationRepository organizationRepository;

    public AuthController(
            EmployeeRepository employeeRepository,
            OrganizationRepository organizationRepository) {
        this.employeeRepository = employeeRepository;
        this.organizationRepository = organizationRepository;
    }

    @GetMapping("/me")
    @Operation(summary = "Get current OAuth2 authenticated user, role, and organization")
    public ResponseEntity<ApiResponse<AuthUserResponse>> getCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof OAuth2User oauth2User)) {
            return ResponseEntity.ok(ApiResponse.success("Not authenticated",
                    AuthUserResponse.builder().authenticated(false).build()));
        }

        String email = oauth2User.getAttribute("email");
        String name = oauth2User.getAttribute("name");
        String picture = oauth2User.getAttribute("picture");

        Optional<Employee> employeeOpt = email != null
                ? employeeRepository.findByEmailIgnoreCase(email)
                : Optional.empty();

        if (employeeOpt.isPresent()) {
            Employee emp = employeeOpt.get();
            Organization org = emp.getOrganization();
            Role role = emp.getRole() != null ? emp.getRole() : Role.EMPLOYEE;
            return ResponseEntity.ok(ApiResponse.success("Authenticated",
                    AuthUserResponse.builder()
                            .authenticated(true)
                            .email(email)
                            .name(name != null ? name : emp.getFirstName() + " " + emp.getLastName())
                            .picture(picture)
                            .role(role)
                            .employeeId(emp.getId())
                            .employeeCode(emp.getEmployeeCode())
                            .organizationId(org != null ? org.getId() : null)
                            .organizationName(org != null ? org.getName() : null)
                            .needsOrganization(false)
                            .build()));
        }

        Optional<Organization> orgOpt = email != null
                ? organizationRepository.findFirstByOwnerEmailIgnoreCase(email)
                : Optional.empty();

        if (orgOpt.isPresent()) {
            Organization org = orgOpt.get();
            return ResponseEntity.ok(ApiResponse.success("Authenticated",
                    AuthUserResponse.builder()
                            .authenticated(true)
                            .email(email)
                            .name(name != null ? name : email)
                            .picture(picture)
                            .role(Role.SUPER_ADMIN)
                            .organizationId(org.getId())
                            .organizationName(org.getName())
                            .needsOrganization(false)
                            .build()));
        }

        return ResponseEntity.ok(ApiResponse.success("Organization setup required",
                AuthUserResponse.builder()
                        .authenticated(true)
                        .email(email)
                        .name(name != null ? name : email)
                        .picture(picture)
                        .role(Role.SUPER_ADMIN)
                        .needsOrganization(true)
                        .build()));
    }
}
