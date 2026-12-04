package com.worksphere.workflow.controller;

import com.worksphere.workflow.dto.user.CreateUserRequest;
import com.worksphere.workflow.dto.user.UpdateUserRoleRequest;
import com.worksphere.workflow.dto.user.UserResponse;
import com.worksphere.workflow.security.AuthenticatedUser;
import com.worksphere.workflow.service.UserAdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@Tag(name = "Users", description = "Tenant-scoped user administration")
public class UserController {

    private final UserAdminService userAdminService;

    public UserController(UserAdminService userAdminService) {
        this.userAdminService = userAdminService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create a user inside the admin's organization")
    public ResponseEntity<UserResponse> createUser(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @Valid @RequestBody CreateUserRequest request
    ) {
        UserResponse created = userAdminService.createUser(
            currentUser.getOrganizationId(),
            currentUser.getUserId(),
            request
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "List all users in the admin's organization")
    public ResponseEntity<List<UserResponse>> listUsers(
        @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ResponseEntity.ok(userAdminService.listUsers(currentUser.getOrganizationId()));
    }

    @GetMapping("/managers")
    @Operation(summary = "List managers in the caller's organization for request assignment")
    public ResponseEntity<List<UserResponse>> listManagers(
        @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ResponseEntity.ok(userAdminService.listManagers(currentUser.getOrganizationId()));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get a user within the admin's organization")
    public ResponseEntity<UserResponse> getUser(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable UUID id
    ) {
        return ResponseEntity.ok(userAdminService.getUser(currentUser.getOrganizationId(), id));
    }

    @PatchMapping("/{id}/role")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update a user's role within the admin's organization")
    public ResponseEntity<UserResponse> updateUserRole(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable UUID id,
        @Valid @RequestBody UpdateUserRoleRequest request
    ) {
        return ResponseEntity.ok(
            userAdminService.updateUserRole(
                currentUser.getOrganizationId(),
                currentUser.getUserId(),
                id,
                request
            )
        );
    }
}
