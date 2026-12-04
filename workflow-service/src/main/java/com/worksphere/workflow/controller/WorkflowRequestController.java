package com.worksphere.workflow.controller;

import com.worksphere.workflow.dto.workflow.CreateWorkflowRequest;
import com.worksphere.workflow.dto.workflow.WorkflowDecisionRequest;
import com.worksphere.workflow.dto.workflow.WorkflowRequestResponse;
import com.worksphere.workflow.security.AuthenticatedUser;
import com.worksphere.workflow.service.WorkflowRequestService;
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
@RequestMapping("/api/requests")
@Tag(name = "Workflow Requests", description = "Tenant-scoped request submission and manager approval lifecycle")
public class WorkflowRequestController {

    private final WorkflowRequestService workflowRequestService;

    public WorkflowRequestController(WorkflowRequestService workflowRequestService) {
        this.workflowRequestService = workflowRequestService;
    }

    @PostMapping
    @Operation(summary = "Submit a new workflow request assigned to a manager in the same organization")
    public ResponseEntity<WorkflowRequestResponse> createRequest(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @Valid @RequestBody CreateWorkflowRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(workflowRequestService.createRequest(currentUser, request));
    }

    @GetMapping
    @Operation(summary = "List workflow requests visible to the caller's role within their organization")
    public ResponseEntity<List<WorkflowRequestResponse>> listRequests(
        @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ResponseEntity.ok(workflowRequestService.listRequests(currentUser));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a specific workflow request within the caller's organization")
    public ResponseEntity<WorkflowRequestResponse> getRequest(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable UUID id
    ) {
        return ResponseEntity.ok(workflowRequestService.getRequest(currentUser, id));
    }

    @PatchMapping("/{id}/decision")
    @PreAuthorize("hasRole('MANAGER')")
    @Operation(summary = "Approve or reject a pending workflow request assigned to the manager")
    public ResponseEntity<WorkflowRequestResponse> decideRequest(
        @AuthenticationPrincipal AuthenticatedUser currentUser,
        @PathVariable UUID id,
        @Valid @RequestBody WorkflowDecisionRequest decisionRequest
    ) {
        return ResponseEntity.ok(workflowRequestService.decideRequest(currentUser, id, decisionRequest));
    }
}
