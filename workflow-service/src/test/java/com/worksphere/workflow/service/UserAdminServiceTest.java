package com.worksphere.workflow.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.worksphere.workflow.domain.entity.User;
import com.worksphere.workflow.domain.enums.AuditAction;
import com.worksphere.workflow.domain.enums.Role;
import com.worksphere.workflow.dto.user.CreateUserRequest;
import com.worksphere.workflow.dto.user.UpdateUserRoleRequest;
import com.worksphere.workflow.dto.user.UserResponse;
import com.worksphere.workflow.exception.BadRequestException;
import com.worksphere.workflow.exception.ResourceNotFoundException;
import com.worksphere.workflow.repository.UserRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class UserAdminServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private UserAdminService userAdminService;

    @Test
    void createUserScopesToAdminOrganizationAndRecordsAuditLog() {
        UUID orgId = UUID.randomUUID();
        UUID adminId = UUID.randomUUID();
        UUID createdId = UUID.randomUUID();
        CreateUserRequest request = new CreateUserRequest(
            "Bob Employee",
            "Bob@Acme.com",
            "Secret123!",
            Role.EMPLOYEE,
            "Engineering"
        );

        when(userRepository.existsByEmailIgnoreCase("bob@acme.com")).thenReturn(false);
        when(passwordEncoder.encode("Secret123!")).thenReturn("hashed");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(createdId);
            return u;
        });

        UserResponse response = userAdminService.createUser(orgId, adminId, request);

        assertThat(response.organizationId()).isEqualTo(orgId);
        assertThat(response.email()).isEqualTo("bob@acme.com");
        assertThat(response.role()).isEqualTo(Role.EMPLOYEE);
        verify(auditLogService).record(
            eq(orgId),
            eq(adminId),
            eq(AuditAction.USER_CREATED),
            eq("USER"),
            eq(createdId),
            any()
        );
    }

    @Test
    void getUserEnforcesOrganizationIsolation() {
        UUID orgId = UUID.randomUUID();
        UUID otherOrgUserId = UUID.randomUUID();
        when(userRepository.findByIdAndOrganizationId(otherOrgUserId, orgId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userAdminService.getUser(orgId, otherOrgUserId))
            .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateUserRolePreventsAdminSelfDemotion() {
        UUID orgId = UUID.randomUUID();
        UUID adminId = UUID.randomUUID();
        User admin = new User(orgId, "Jane Admin", "jane@acme.com", "hash", Role.ADMIN, "Ops");
        admin.setId(adminId);

        when(userRepository.findByIdAndOrganizationId(adminId, orgId)).thenReturn(Optional.of(admin));

        assertThatThrownBy(() ->
            userAdminService.updateUserRole(orgId, adminId, adminId, new UpdateUserRoleRequest(Role.EMPLOYEE))
        )
            .isInstanceOf(BadRequestException.class)
            .hasMessageContaining("demote");
    }
}
