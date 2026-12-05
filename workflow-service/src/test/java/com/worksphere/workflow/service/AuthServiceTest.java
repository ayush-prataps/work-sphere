package com.worksphere.workflow.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.worksphere.workflow.domain.entity.Organization;
import com.worksphere.workflow.domain.entity.User;
import com.worksphere.workflow.domain.enums.AuditAction;
import com.worksphere.workflow.domain.enums.Role;
import com.worksphere.workflow.dto.auth.AuthResponse;
import com.worksphere.workflow.dto.auth.LoginRequest;
import com.worksphere.workflow.dto.auth.RegisterOrganizationRequest;
import com.worksphere.workflow.exception.DuplicateResourceException;
import com.worksphere.workflow.repository.OrganizationRepository;
import com.worksphere.workflow.repository.UserRepository;
import com.worksphere.workflow.security.JwtService;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private OrganizationRepository organizationRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private AuthService authService;

    @Test
    void registerOrganizationCreatesOrgAdminAndAuditLog() {
        UUID orgId = UUID.randomUUID();
        UUID adminId = UUID.randomUUID();
        RegisterOrganizationRequest request = new RegisterOrganizationRequest(
            "Acme Corp",
            null,
            "Jane Admin",
            "Jane@Acme.com",
            "Password123!",
            "Operations"
        );

        when(organizationRepository.existsByNameIgnoreCase("Acme Corp")).thenReturn(false);
        when(organizationRepository.existsBySlugIgnoreCase("acme-corp")).thenReturn(false);
        when(userRepository.existsByEmailIgnoreCase("jane@acme.com")).thenReturn(false);
        when(passwordEncoder.encode("Password123!")).thenReturn("encoded-pw");
        when(organizationRepository.save(any(Organization.class))).thenAnswer(inv -> {
            Organization org = inv.getArgument(0);
            org.setId(orgId);
            return org;
        });
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User user = inv.getArgument(0);
            user.setId(adminId);
            return user;
        });
        when(jwtService.generateToken(any(User.class))).thenReturn("jwt-token");
        when(jwtService.getExpirationMs()).thenReturn(86400000L);

        AuthResponse response = authService.registerOrganization(request);

        assertThat(response.accessToken()).isEqualTo("jwt-token");
        assertThat(response.organization().slug()).isEqualTo("acme-corp");
        assertThat(response.user().role()).isEqualTo(Role.ADMIN);
        assertThat(response.user().email()).isEqualTo("jane@acme.com");
        verify(auditLogService).record(
            eq(orgId),
            eq(adminId),
            eq(AuditAction.ORGANIZATION_REGISTERED),
            eq("ORGANIZATION"),
            eq(orgId),
            any()
        );
    }

    @Test
    void registerOrganizationRejectsDuplicateOrganizationName() {
        RegisterOrganizationRequest request = new RegisterOrganizationRequest(
            "Acme Corp",
            "acme",
            "Jane Admin",
            "jane@acme.com",
            "Password123!",
            null
        );
        when(organizationRepository.existsByNameIgnoreCase("Acme Corp")).thenReturn(true);

        assertThatThrownBy(() -> authService.registerOrganization(request))
            .isInstanceOf(DuplicateResourceException.class)
            .hasMessageContaining("Organization name");
    }

    @Test
    void loginRejectsWrongPassword() {
        User user = new User(UUID.randomUUID(), "Jane", "jane@acme.com", "encoded-pw", Role.ADMIN, "Ops");
        user.setId(UUID.randomUUID());

        when(userRepository.findByEmailIgnoreCase("jane@acme.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "encoded-pw")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest("jane@acme.com", "wrong")))
            .isInstanceOf(BadCredentialsException.class);
    }
}
