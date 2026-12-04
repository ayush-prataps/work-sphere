package com.worksphere.workflow.dto.user;

import com.worksphere.workflow.domain.entity.User;
import com.worksphere.workflow.domain.enums.Role;
import java.time.Instant;
import java.util.UUID;

public record UserResponse(
    UUID id,
    UUID organizationId,
    String fullName,
    String email,
    Role role,
    String department,
    boolean active,
    Instant createdAt
) {
    public static UserResponse from(User user) {
        return new UserResponse(
            user.getId(),
            user.getOrganizationId(),
            user.getFullName(),
            user.getEmail(),
            user.getRole(),
            user.getDepartment(),
            user.isActive(),
            user.getCreatedAt()
        );
    }
}
