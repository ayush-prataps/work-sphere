package com.worksphere.workflow.service;

import com.worksphere.workflow.domain.entity.AuditLog;
import com.worksphere.workflow.domain.enums.AuditAction;
import com.worksphere.workflow.dto.audit.AuditLogResponse;
import com.worksphere.workflow.repository.AuditLogRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public AuditLogService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public void record(
        UUID organizationId,
        UUID actorUserId,
        AuditAction action,
        String entityType,
        UUID entityId,
        String details
    ) {
        AuditLog entry = new AuditLog(
            organizationId,
            actorUserId,
            action,
            entityType,
            entityId,
            details
        );
        auditLogRepository.save(entry);
    }

    @Transactional(readOnly = true)
    public List<AuditLogResponse> listByOrganization(UUID organizationId) {
        return auditLogRepository.findAllByOrganizationIdOrderByCreatedAtDesc(organizationId)
            .stream()
            .map(AuditLogResponse::from)
            .toList();
    }
}
