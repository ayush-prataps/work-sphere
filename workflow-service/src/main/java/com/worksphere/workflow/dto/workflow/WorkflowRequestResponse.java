package com.worksphere.workflow.dto.workflow;

import com.worksphere.workflow.domain.entity.WorkflowRequest;
import com.worksphere.workflow.domain.enums.RequestStatus;
import com.worksphere.workflow.domain.enums.RequestType;
import java.time.Instant;
import java.util.UUID;

public record WorkflowRequestResponse(
    UUID id,
    UUID organizationId,
    String title,
    String description,
    RequestType requestType,
    RequestStatus status,
    UUID requesterId,
    UUID assignedManagerId,
    UUID decidedById,
    String decisionComment,
    Instant createdAt,
    Instant updatedAt,
    Instant decidedAt
) {
    public static WorkflowRequestResponse from(WorkflowRequest request) {
        return new WorkflowRequestResponse(
            request.getId(),
            request.getOrganizationId(),
            request.getTitle(),
            request.getDescription(),
            request.getRequestType(),
            request.getStatus(),
            request.getRequesterId(),
            request.getAssignedManagerId(),
            request.getDecidedById(),
            request.getDecisionComment(),
            request.getCreatedAt(),
            request.getUpdatedAt(),
            request.getDecidedAt()
        );
    }
}
