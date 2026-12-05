package com.worksphere.workflow.service;

import com.worksphere.workflow.domain.entity.User;
import com.worksphere.workflow.domain.entity.WorkflowRequest;
import com.worksphere.workflow.domain.enums.AuditAction;
import com.worksphere.workflow.domain.enums.RequestStatus;
import com.worksphere.workflow.domain.enums.Role;
import com.worksphere.workflow.dto.workflow.CreateWorkflowRequest;
import com.worksphere.workflow.dto.workflow.WorkflowDecisionRequest;
import com.worksphere.workflow.dto.workflow.WorkflowRequestResponse;
import com.worksphere.workflow.exception.BadRequestException;
import com.worksphere.workflow.exception.InvalidWorkflowStateException;
import com.worksphere.workflow.exception.ResourceNotFoundException;
import com.worksphere.workflow.exception.UnauthorizedTenantAccessException;
import com.worksphere.workflow.grpc.NotificationGrpcClient;
import com.worksphere.workflow.repository.UserRepository;
import com.worksphere.workflow.repository.WorkflowRequestRepository;
import com.worksphere.workflow.security.AuthenticatedUser;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WorkflowRequestService {

    private final WorkflowRequestRepository workflowRequestRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;
    private final NotificationGrpcClient notificationGrpcClient;

    public WorkflowRequestService(
        WorkflowRequestRepository workflowRequestRepository,
        UserRepository userRepository,
        AuditLogService auditLogService,
        NotificationGrpcClient notificationGrpcClient
    ) {
        this.workflowRequestRepository = workflowRequestRepository;
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
        this.notificationGrpcClient = notificationGrpcClient;
    }

    @Transactional
    public WorkflowRequestResponse createRequest(AuthenticatedUser actor, CreateWorkflowRequest request) {
        UUID organizationId = actor.getOrganizationId();
        if (actor.getUserId().equals(request.assignedManagerId())) {
            throw new BadRequestException("Cannot assign a workflow request to yourself");
        }

        User assignedManager = userRepository.findByIdAndOrganizationId(request.assignedManagerId(), organizationId)
            .orElseThrow(() -> new ResourceNotFoundException("Assigned manager not found in your organization"));

        if (!assignedManager.isActive() || assignedManager.getRole() != Role.MANAGER) {
            throw new BadRequestException("Assigned user must be an active MANAGER in your organization");
        }

        WorkflowRequest entity = new WorkflowRequest(
            organizationId,
            request.title().trim(),
            request.description().trim(),
            request.requestType(),
            actor.getUserId(),
            assignedManager.getId()
        );
        WorkflowRequest saved = workflowRequestRepository.save(entity);

        auditLogService.record(
            organizationId,
            actor.getUserId(),
            AuditAction.REQUEST_CREATED,
            "WORKFLOW_REQUEST",
            saved.getId(),
            "Submitted %s request assigned to manager %s".formatted(saved.getRequestType(), assignedManager.getEmail())
        );

        notificationGrpcClient.sendNotification(
            organizationId,
            assignedManager.getId(),
            saved.getId(),
            "REQUEST_SUBMITTED",
            "New %s request assigned".formatted(saved.getRequestType()),
            "Request '%s' is awaiting your review.".formatted(saved.getTitle())
        );

        return WorkflowRequestResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<WorkflowRequestResponse> listRequests(AuthenticatedUser actor) {
        UUID organizationId = actor.getOrganizationId();
        List<WorkflowRequest> requests = switch (actor.getRole()) {
            case ADMIN -> workflowRequestRepository.findAllByOrganizationIdOrderByCreatedAtDesc(organizationId);
            case MANAGER -> workflowRequestRepository
                .findAllByOrganizationIdAndAssignedManagerIdOrderByCreatedAtDesc(organizationId, actor.getUserId());
            case EMPLOYEE -> workflowRequestRepository
                .findAllByOrganizationIdAndRequesterIdOrderByCreatedAtDesc(organizationId, actor.getUserId());
        };
        return requests.stream().map(WorkflowRequestResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public WorkflowRequestResponse getRequest(AuthenticatedUser actor, UUID requestId) {
        WorkflowRequest request = workflowRequestRepository
            .findByIdAndOrganizationId(requestId, actor.getOrganizationId())
            .orElseThrow(() -> new ResourceNotFoundException("Workflow request not found in your organization"));

        if (!canViewRequest(actor, request)) {
            throw new UnauthorizedTenantAccessException("You do not have permission to view this workflow request");
        }

        return WorkflowRequestResponse.from(request);
    }

    @Transactional
    public WorkflowRequestResponse decideRequest(
        AuthenticatedUser actor,
        UUID requestId,
        WorkflowDecisionRequest decisionRequest
    ) {
        if (decisionRequest.decision() != RequestStatus.APPROVED
            && decisionRequest.decision() != RequestStatus.REJECTED) {
            throw new BadRequestException("Decision must be APPROVED or REJECTED");
        }

        WorkflowRequest request = workflowRequestRepository
            .findByIdAndOrganizationId(requestId, actor.getOrganizationId())
            .orElseThrow(() -> new ResourceNotFoundException("Workflow request not found in your organization"));

        if (!request.getAssignedManagerId().equals(actor.getUserId())) {
            throw new UnauthorizedTenantAccessException("Only the assigned manager can decide this workflow request");
        }

        if (request.getStatus() != RequestStatus.PENDING) {
            throw new InvalidWorkflowStateException(
                "Workflow request has already been finalized with status " + request.getStatus()
            );
        }

        request.setStatus(decisionRequest.decision());
        request.setDecidedById(actor.getUserId());
        request.setDecisionComment(decisionRequest.comment() != null ? decisionRequest.comment().trim() : null);
        request.setDecidedAt(Instant.now());

        WorkflowRequest saved = workflowRequestRepository.save(request);

        AuditAction action = decisionRequest.decision() == RequestStatus.APPROVED
            ? AuditAction.REQUEST_APPROVED
            : AuditAction.REQUEST_REJECTED;

        auditLogService.record(
            actor.getOrganizationId(),
            actor.getUserId(),
            action,
            "WORKFLOW_REQUEST",
            saved.getId(),
            "Request marked %s".formatted(saved.getStatus())
        );

        String eventType = saved.getStatus() == RequestStatus.APPROVED ? "REQUEST_APPROVED" : "REQUEST_REJECTED";
        notificationGrpcClient.sendNotification(
            actor.getOrganizationId(),
            saved.getRequesterId(),
            saved.getId(),
            eventType,
            "Workflow request %s".formatted(saved.getStatus().name().toLowerCase()),
            "Your request '%s' was %s.".formatted(saved.getTitle(), saved.getStatus().name().toLowerCase())
        );

        return WorkflowRequestResponse.from(saved);
    }

    private boolean canViewRequest(AuthenticatedUser actor, WorkflowRequest request) {
        return switch (actor.getRole()) {
            case ADMIN -> true;
            case MANAGER -> request.getAssignedManagerId().equals(actor.getUserId())
                || request.getRequesterId().equals(actor.getUserId());
            case EMPLOYEE -> request.getRequesterId().equals(actor.getUserId());
        };
    }
}
