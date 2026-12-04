package com.worksphere.workflow.controller;

import com.worksphere.workflow.dto.auth.AuthResponse;
import com.worksphere.workflow.dto.auth.LoginRequest;
import com.worksphere.workflow.dto.auth.RegisterOrganizationRequest;
import com.worksphere.workflow.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "Organization onboarding and JWT login")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register-organization")
    @Operation(summary = "Register a new organization and initial admin user")
    public ResponseEntity<AuthResponse> registerOrganization(
        @Valid @RequestBody RegisterOrganizationRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.registerOrganization(request));
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate user and issue a JWT access token")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }
}
