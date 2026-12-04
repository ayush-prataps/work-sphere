package com.worksphere.workflow.dto.auth;

import com.worksphere.workflow.dto.organization.OrganizationResponse;
import com.worksphere.workflow.dto.user.UserResponse;

public record AuthResponse(
    String accessToken,
    String tokenType,
    long expiresInMs,
    UserResponse user,
    OrganizationResponse organization
) {
}
