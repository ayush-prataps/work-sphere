package com.worksphere.workflow.service;

import com.worksphere.workflow.domain.entity.Organization;
import com.worksphere.workflow.dto.organization.OrganizationResponse;
import com.worksphere.workflow.exception.ResourceNotFoundException;
import com.worksphere.workflow.repository.OrganizationRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrganizationService {

    private final OrganizationRepository organizationRepository;

    public OrganizationService(OrganizationRepository organizationRepository) {
        this.organizationRepository = organizationRepository;
    }

    @Transactional(readOnly = true)
    public OrganizationResponse getCurrentOrganization(UUID organizationId) {
        Organization organization = organizationRepository.findById(organizationId)
            .orElseThrow(() -> new ResourceNotFoundException("Organization not found"));
        return OrganizationResponse.from(organization);
    }
}
