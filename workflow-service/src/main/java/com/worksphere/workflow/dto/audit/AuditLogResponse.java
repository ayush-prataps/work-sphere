package com.worksphere.workflow.dto.audit;

import com.worksphere.workflow.domain.entity.AuditLog;
import com.worksphere.workflow.domain.enums.AuditAction;
import java.time.Instant;
import java.util.UUID;

public record AuditLogResponse(
    UUID id,
    UUID organizationId,
    UUID actorUserId,
    AuditAction action,
    String entityType,
    UUID entityId,
    String details,
    Instant createdAt
) {
    public static AuditLogResponse from(AuditLog log) {
        return new AuditLogResponse(
            log.getId(),
            log.getOrganizationId(),
            log.getActorUserId(),
            log.getAction(),
            log.getEntityType(),
            log.getEntityId(),
            log.getDetails(),
            log.getCreatedAt()
        );
    }
}
