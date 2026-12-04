package com.worksphere.workflow.dto.user;

import com.worksphere.workflow.domain.enums.Role;
import jakarta.validation.constraints.NotNull;

public record UpdateUserRoleRequest(
    @NotNull(message = "Role is required")
    Role role
) {
}
