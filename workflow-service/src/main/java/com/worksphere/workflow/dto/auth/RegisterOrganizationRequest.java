package com.worksphere.workflow.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterOrganizationRequest(
    @NotBlank(message = "Organization name is required")
    @Size(max = 120, message = "Organization name must be at most 120 characters")
    String organizationName,

    @Size(max = 120, message = "Organization slug must be at most 120 characters")
    String organizationSlug,

    @NotBlank(message = "Admin full name is required")
    @Size(max = 120, message = "Full name must be at most 120 characters")
    String adminFullName,

    @NotBlank(message = "Admin email is required")
    @Email(message = "Admin email must be valid")
    @Size(max = 180, message = "Email must be at most 180 characters")
    String adminEmail,

    @NotBlank(message = "Password is required")
    @Size(min = 8, max = 72, message = "Password must be between 8 and 72 characters")
    String password,

    @Size(max = 80, message = "Department must be at most 80 characters")
    String department
) {
}
