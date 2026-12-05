package com.worksphere.workflow.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.worksphere.workflow.domain.entity.User;
import com.worksphere.workflow.domain.enums.RequestStatus;
import com.worksphere.workflow.domain.enums.RequestType;
import com.worksphere.workflow.domain.enums.Role;
import com.worksphere.workflow.dto.workflow.WorkflowRequestResponse;
import com.worksphere.workflow.exception.GlobalExceptionHandler;
import com.worksphere.workflow.security.JwtAuthenticationFilter;
import com.worksphere.workflow.security.JwtService;
import com.worksphere.workflow.security.SecurityConfig;
import com.worksphere.workflow.security.SecurityErrorHandler;
import com.worksphere.workflow.service.AuditLogService;
import com.worksphere.workflow.service.UserAdminService;
import com.worksphere.workflow.service.WorkflowRequestService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = {
    UserController.class,
    WorkflowRequestController.class,
    AuditLogController.class
})
@Import({
    SecurityConfig.class,
    JwtService.class,
    JwtAuthenticationFilter.class,
    SecurityErrorHandler.class,
    GlobalExceptionHandler.class
})
class WorkflowSecurityWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private UserAdminService userAdminService;

    @MockitoBean
    private WorkflowRequestService workflowRequestService;

    @MockitoBean
    private AuditLogService auditLogService;

    @Test
    void unauthenticatedRequestsReturn401Json() throws Exception {
        mockMvc.perform(get("/api/requests"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.status").value(401))
            .andExpect(jsonPath("$.message").value("Authentication required"));
    }

    @Test
    void employeeCannotAccessAdminOrManagerEndpoints() throws Exception {
        String employeeToken = tokenFor(Role.EMPLOYEE);
        UUID requestId = UUID.randomUUID();

        mockMvc.perform(get("/api/audit-logs")
                .header("Authorization", "Bearer " + employeeToken))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(post("/api/users")
                .header("Authorization", "Bearer " + employeeToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "fullName": "New User",
                      "email": "new@acme.com",
                      "password": "Password123!",
                      "role": "EMPLOYEE"
                    }
                    """))
            .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/requests/{id}/decision", requestId)
                .header("Authorization", "Bearer " + employeeToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "decision": "APPROVED",
                      "comment": "Attempt"
                    }
                    """))
            .andExpect(status().isForbidden());
    }

    @Test
    void adminReceives400WithFieldErrorsForInvalidUserPayload() throws Exception {
        String adminToken = tokenFor(Role.ADMIN);

        mockMvc.perform(post("/api/users")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "fullName": "",
                      "email": "not-an-email",
                      "password": "123",
                      "role": "EMPLOYEE"
                    }
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("Validation failed"))
            .andExpect(jsonPath("$.validationErrors.fullName").exists())
            .andExpect(jsonPath("$.validationErrors.email").exists())
            .andExpect(jsonPath("$.validationErrors.password").exists());
    }

    @Test
    void managerCanApproveAssignedRequest() throws Exception {
        String managerToken = tokenFor(Role.MANAGER);
        UUID requestId = UUID.randomUUID();
        UUID orgId = UUID.randomUUID();

        WorkflowRequestResponse response = new WorkflowRequestResponse(
            requestId,
            orgId,
            "Laptop Upgrade",
            "Need new laptop",
            RequestType.EQUIPMENT,
            RequestStatus.APPROVED,
            UUID.randomUUID(),
            UUID.randomUUID(),
            UUID.randomUUID(),
            "Approved",
            Instant.now(),
            Instant.now(),
            Instant.now()
        );
        when(workflowRequestService.decideRequest(any(), eq(requestId), any())).thenReturn(response);
        when(auditLogService.listByOrganization(any())).thenReturn(List.of());

        mockMvc.perform(patch("/api/requests/{id}/decision", requestId)
                .header("Authorization", "Bearer " + managerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "decision": "APPROVED",
                      "comment": "Approved"
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("APPROVED"))
            .andExpect(jsonPath("$.decisionComment").value("Approved"));
    }

    private String tokenFor(Role role) {
        User user = new User(
            UUID.randomUUID(),
            "Test User",
            role.name().toLowerCase() + "@acme.com",
            "hash",
            role,
            "Engineering"
        );
        user.setId(UUID.randomUUID());
        return jwtService.generateToken(user);
    }
}
