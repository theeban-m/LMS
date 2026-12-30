package com.lms.controller;

import com.lms.common.ApiResponse;
import com.lms.dto.CreateOrganizationRequest;
import com.lms.dto.OrganizationResponse;
import com.lms.service.OrganizationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/organizations")
@Tag(name = "Organization Management", description = "APIs for creating and viewing organizations")
public class OrganizationController {

    private final OrganizationService organizationService;

    public OrganizationController(OrganizationService organizationService) {
        this.organizationService = organizationService;
    }

    @PostMapping
    @Operation(summary = "Create organization for the signed-in user")
    public ResponseEntity<ApiResponse<OrganizationResponse>> createOrganization(
            @Valid @RequestBody CreateOrganizationRequest request,
            @AuthenticationPrincipal OAuth2User principal) {
        String email = principal != null && principal.getAttribute("email") != null
                ? principal.getAttribute("email")
                : "superadmin@workpulse.local";
        OrganizationResponse created = organizationService.createOrganization(request, email);
        return new ResponseEntity<>(ApiResponse.success("Organization created successfully", created), HttpStatus.CREATED);
    }

    @GetMapping
    @Operation(summary = "Get all organizations")
    public ResponseEntity<ApiResponse<List<OrganizationResponse>>> getAllOrganizations() {
        List<OrganizationResponse> orgs = organizationService.getAllOrganizations();
        return ResponseEntity.ok(ApiResponse.success("Organizations retrieved successfully", orgs));
    }
}
