package com.lms.service;

import com.lms.dto.CreateOrganizationRequest;
import com.lms.dto.OrganizationResponse;
import com.lms.entity.Organization;
import com.lms.exception.DuplicateResourceException;
import com.lms.repository.OrganizationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class OrganizationService {

    private final OrganizationRepository organizationRepository;

    public OrganizationService(OrganizationRepository organizationRepository) {
        this.organizationRepository = organizationRepository;
    }

    public OrganizationResponse createOrganization(CreateOrganizationRequest request, String ownerEmail) {
        String cleanName = request.getName().trim();
        String cleanCode = request.getCode().trim().toUpperCase();

        if (organizationRepository.existsByNameIgnoreCase(cleanName)) {
            throw new DuplicateResourceException("Organization with name '" + cleanName + "' already exists");
        }
        if (organizationRepository.existsByCodeIgnoreCase(cleanCode)) {
            throw new DuplicateResourceException("Organization with code '" + cleanCode + "' already exists");
        }

        Organization organization = Organization.builder()
                .name(cleanName)
                .code(cleanCode)
                .ownerEmail(ownerEmail.trim().toLowerCase())
                .isActive(true)
                .build();

        Organization saved = organizationRepository.save(organization);
        return mapToResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<OrganizationResponse> getAllOrganizations() {
        List<Organization> list = organizationRepository.findAll();
        List<OrganizationResponse> responses = new ArrayList<>();
        for (Organization org : list) {
            responses.add(mapToResponse(org));
        }
        return responses;
    }

    @Transactional(readOnly = true)
    public Optional<OrganizationResponse> findByOwnerEmail(String ownerEmail) {
        if (ownerEmail == null) return Optional.empty();
        return organizationRepository.findFirstByOwnerEmailIgnoreCase(ownerEmail)
                .map(this::mapToResponse);
    }

    private OrganizationResponse mapToResponse(Organization org) {
        return OrganizationResponse.builder()
                .id(org.getId())
                .name(org.getName())
                .code(org.getCode())
                .ownerEmail(org.getOwnerEmail())
                .isActive(org.getIsActive())
                .createdAt(org.getCreatedAt())
                .build();
    }
}
