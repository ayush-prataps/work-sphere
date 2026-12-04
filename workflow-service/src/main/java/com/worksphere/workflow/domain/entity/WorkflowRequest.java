package com.worksphere.workflow.domain.entity;

import com.worksphere.workflow.domain.enums.RequestStatus;
import com.worksphere.workflow.domain.enums.RequestType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
    name = "workflow_requests",
    indexes = {
        @Index(name = "idx_requests_org_id", columnList = "organization_id"),
        @Index(name = "idx_requests_org_requester", columnList = "organization_id, requester_id"),
        @Index(name = "idx_requests_org_manager", columnList = "organization_id, assigned_manager_id")
    }
)
public class WorkflowRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;

    @Column(nullable = false, length = 160)
    private String title;

    @Column(nullable = false, length = 2000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "request_type", nullable = false, length = 30)
    private RequestType requestType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RequestStatus status = RequestStatus.PENDING;

    @Column(name = "requester_id", nullable = false)
    private UUID requesterId;

    @Column(name = "assigned_manager_id", nullable = false)
    private UUID assignedManagerId;

    @Column(name = "decided_by_id")
    private UUID decidedById;

    @Column(name = "decision_comment", length = 1000)
    private String decisionComment;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "decided_at")
    private Instant decidedAt;

    public WorkflowRequest() {
    }

    public WorkflowRequest(
        UUID organizationId,
        String title,
        String description,
        RequestType requestType,
        UUID requesterId,
        UUID assignedManagerId
    ) {
        this.organizationId = organizationId;
        this.title = title;
        this.description = description;
        this.requestType = requestType;
        this.status = RequestStatus.PENDING;
        this.requesterId = requesterId;
        this.assignedManagerId = assignedManagerId;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        if (this.createdAt == null) {
            this.createdAt = now;
        }
        this.updatedAt = now;
        if (this.status == null) {
            this.status = RequestStatus.PENDING;
        }
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getOrganizationId() {
        return organizationId;
    }

    public void setOrganizationId(UUID organizationId) {
        this.organizationId = organizationId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public RequestType getRequestType() {
        return requestType;
    }

    public void setRequestType(RequestType requestType) {
        this.requestType = requestType;
    }

    public RequestStatus getStatus() {
        return status;
    }

    public void setStatus(RequestStatus status) {
        this.status = status;
    }

    public UUID getRequesterId() {
        return requesterId;
    }

    public void setRequesterId(UUID requesterId) {
        this.requesterId = requesterId;
    }

    public UUID getAssignedManagerId() {
        return assignedManagerId;
    }

    public void setAssignedManagerId(UUID assignedManagerId) {
        this.assignedManagerId = assignedManagerId;
    }

    public UUID getDecidedById() {
        return decidedById;
    }

    public void setDecidedById(UUID decidedById) {
        this.decidedById = decidedById;
    }

    public String getDecisionComment() {
        return decisionComment;
    }

    public void setDecisionComment(String decisionComment) {
        this.decisionComment = decisionComment;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public Instant getDecidedAt() {
        return decidedAt;
    }

    public void setDecidedAt(Instant decidedAt) {
        this.decidedAt = decidedAt;
    }
}
