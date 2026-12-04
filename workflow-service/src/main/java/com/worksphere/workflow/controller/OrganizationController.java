package com.worksphere.workflow.controller;

import com.worksphere.workflow.dto.organization.OrganizationResponse;
import com.worksphere.workflow.security.AuthenticatedUser;
import com.worksphere.workflow.service.OrganizationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/organizations")
@Tag(name = "Organizations", description = "Tenant organization metadata")
public class OrganizationController {

    private final OrganizationService organizationService;

    public OrganizationController(OrganizationService organizationService) {
        this.organizationService = organizationService;
    }

    @GetMapping("/current")
    @Operation(summary = "Get the authenticated user's organization")
    public ResponseEntity<OrganizationResponse> getCurrentOrganization(
        @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ResponseEntity.ok(organizationService.getCurrentOrganization(currentUser.getOrganizationId()));
    }
}
