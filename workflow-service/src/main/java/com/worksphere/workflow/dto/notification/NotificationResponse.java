package com.worksphere.workflow.dto.notification;

import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(
    UUID id,
    UUID organizationId,
    UUID recipientUserId,
    UUID requestId,
    String eventType,
    String title,
    String message,
    String status,
    Instant createdAt
) {
}
