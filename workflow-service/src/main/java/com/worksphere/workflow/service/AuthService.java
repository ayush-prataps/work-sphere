package com.worksphere.workflow.service;

import com.worksphere.workflow.domain.entity.Organization;
import com.worksphere.workflow.domain.entity.User;
import com.worksphere.workflow.domain.enums.AuditAction;
import com.worksphere.workflow.domain.enums.Role;
import com.worksphere.workflow.dto.auth.AuthResponse;
import com.worksphere.workflow.dto.auth.LoginRequest;
import com.worksphere.workflow.dto.auth.RegisterOrganizationRequest;
import com.worksphere.workflow.dto.organization.OrganizationResponse;
import com.worksphere.workflow.dto.user.UserResponse;
import com.worksphere.workflow.exception.BadRequestException;
import com.worksphere.workflow.exception.DuplicateResourceException;
import com.worksphere.workflow.exception.ResourceNotFoundException;
import com.worksphere.workflow.repository.OrganizationRepository;
import com.worksphere.workflow.repository.UserRepository;
import com.worksphere.workflow.security.JwtService;
import java.util.Locale;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final OrganizationRepository organizationRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditLogService auditLogService;

    public AuthService(
        OrganizationRepository organizationRepository,
        UserRepository userRepository,
        PasswordEncoder passwordEncoder,
        JwtService jwtService,
        AuditLogService auditLogService
    ) {
        this.organizationRepository = organizationRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public AuthResponse registerOrganization(RegisterOrganizationRequest request) {
        String orgName = request.organizationName().trim();
        String slug = resolveSlug(request.organizationSlug(), orgName);
        String email = request.adminEmail().trim().toLowerCase(Locale.ROOT);

        if (organizationRepository.existsByNameIgnoreCase(orgName)) {
            throw new DuplicateResourceException("Organization name is already registered");
        }
        if (organizationRepository.existsBySlugIgnoreCase(slug)) {
            throw new DuplicateResourceException("Organization slug is already registered");
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("Email address is already registered");
        }

        Organization organization = organizationRepository.save(new Organization(orgName, slug));
        User admin = userRepository.save(new User(
            organization.getId(),
            request.adminFullName().trim(),
            email,
            passwordEncoder.encode(request.password()),
            Role.ADMIN,
            request.department() != null ? request.department().trim() : null
        ));

        String token = jwtService.generateToken(admin);
        auditLogService.record(
            organization.getId(),
            admin.getId(),
            AuditAction.ORGANIZATION_REGISTERED,
            "ORGANIZATION",
            organization.getId(),
            "Registered organization '%s' with admin %s".formatted(organization.getName(), admin.getEmail())
        );

        return new AuthResponse(
            token,
            "Bearer",
            jwtService.getExpirationMs(),
            UserResponse.from(admin),
            OrganizationResponse.from(organization)
        );
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));

        if (!user.isActive() || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid email or password");
        }

        Organization organization = organizationRepository.findById(user.getOrganizationId())
            .orElseThrow(() -> new ResourceNotFoundException("Organization not found"));

        String token = jwtService.generateToken(user);
        return new AuthResponse(
            token,
            "Bearer",
            jwtService.getExpirationMs(),
            UserResponse.from(user),
            OrganizationResponse.from(organization)
        );
    }

    private String resolveSlug(String requestedSlug, String orgName) {
        String raw = (requestedSlug != null && !requestedSlug.isBlank()) ? requestedSlug : orgName;
        String slug = raw.trim()
            .toLowerCase(Locale.ROOT)
            .replaceAll("[^a-z0-9]+", "-")
            .replaceAll("(^-|-$)", "");
        if (slug.isEmpty()) {
            throw new BadRequestException("Organization slug must contain alphanumeric characters");
        }
        return slug;
    }
}
