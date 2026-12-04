package com.worksphere.workflow.service;

import com.worksphere.workflow.domain.entity.User;
import com.worksphere.workflow.domain.enums.AuditAction;
import com.worksphere.workflow.domain.enums.Role;
import com.worksphere.workflow.dto.user.CreateUserRequest;
import com.worksphere.workflow.dto.user.UpdateUserRoleRequest;
import com.worksphere.workflow.dto.user.UserResponse;
import com.worksphere.workflow.exception.BadRequestException;
import com.worksphere.workflow.exception.DuplicateResourceException;
import com.worksphere.workflow.exception.ResourceNotFoundException;
import com.worksphere.workflow.repository.UserRepository;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserAdminService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;

    public UserAdminService(
        UserRepository userRepository,
        PasswordEncoder passwordEncoder,
        AuditLogService auditLogService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public UserResponse createUser(UUID organizationId, UUID actorUserId, CreateUserRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("Email address is already registered");
        }

        User user = new User(
            organizationId,
            request.fullName().trim(),
            email,
            passwordEncoder.encode(request.password()),
            request.role(),
            request.department() != null ? request.department().trim() : null
        );
        User saved = userRepository.save(user);
        auditLogService.record(
            organizationId,
            actorUserId,
            AuditAction.USER_CREATED,
            "USER",
            saved.getId(),
            "Created user %s with role %s".formatted(saved.getEmail(), saved.getRole())
        );
        return UserResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<UserResponse> listUsers(UUID organizationId) {
        return userRepository.findAllByOrganizationIdOrderByCreatedAtDesc(organizationId)
            .stream()
            .map(UserResponse::from)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<UserResponse> listManagers(UUID organizationId) {
        return userRepository.findAllByOrganizationIdAndRole(organizationId, Role.MANAGER)
            .stream()
            .map(UserResponse::from)
            .toList();
    }

    @Transactional(readOnly = true)
    public UserResponse getUser(UUID organizationId, UUID userId) {
        User user = userRepository.findByIdAndOrganizationId(userId, organizationId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found in your organization"));
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse updateUserRole(
        UUID organizationId,
        UUID actorUserId,
        UUID targetUserId,
        UpdateUserRoleRequest request
    ) {
        User user = userRepository.findByIdAndOrganizationId(targetUserId, organizationId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found in your organization"));

        if (actorUserId.equals(targetUserId) && request.role() != Role.ADMIN) {
            throw new BadRequestException("Admins cannot demote their own account");
        }

        Role previousRole = user.getRole();
        user.setRole(request.role());
        User saved = userRepository.save(user);
        auditLogService.record(
            organizationId,
            actorUserId,
            AuditAction.USER_ROLE_UPDATED,
            "USER",
            saved.getId(),
            "Updated role for %s from %s to %s".formatted(saved.getEmail(), previousRole, saved.getRole())
        );
        return UserResponse.from(saved);
    }
}
