package com.worksphere.workflow.grpc;

import com.worksphere.proto.notification.GetNotificationsRequest;
import com.worksphere.proto.notification.GetNotificationsResponse;
import com.worksphere.proto.notification.NotificationGrpcServiceGrpc;
import com.worksphere.proto.notification.SendNotificationRequest;
import com.worksphere.workflow.dto.notification.NotificationResponse;
import com.worksphere.workflow.exception.ExternalServiceException;
import io.grpc.StatusRuntimeException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class NotificationGrpcClient {

    private static final Logger log = LoggerFactory.getLogger(NotificationGrpcClient.class);

    @GrpcClient("notification-service")
    private NotificationGrpcServiceGrpc.NotificationGrpcServiceBlockingStub notificationStub;

    @Autowired
    public NotificationGrpcClient() {
    }

    public NotificationGrpcClient(
        NotificationGrpcServiceGrpc.NotificationGrpcServiceBlockingStub notificationStub
    ) {
        this.notificationStub = notificationStub;
    }

    public void sendNotification(
        UUID organizationId,
        UUID recipientUserId,
        UUID requestId,
        String eventType,
        String title,
        String message
    ) {
        SendNotificationRequest request = SendNotificationRequest.newBuilder()
            .setOrganizationId(organizationId.toString())
            .setRecipientUserId(recipientUserId.toString())
            .setRequestId(requestId.toString())
            .setEventType(eventType)
            .setTitle(title)
            .setMessage(message)
            .build();

        try {
            notificationStub.sendNotification(request);
        } catch (StatusRuntimeException ex) {
            log.warn(
                "Failed to dispatch gRPC notification for request {} ({}): {}",
                requestId,
                eventType,
                ex.getStatus()
            );
        }
    }

    public List<NotificationResponse> getNotifications(UUID organizationId, UUID recipientUserId) {
        GetNotificationsRequest request = GetNotificationsRequest.newBuilder()
            .setOrganizationId(organizationId.toString())
            .setRecipientUserId(recipientUserId.toString())
            .build();

        try {
            GetNotificationsResponse response = notificationStub.getNotifications(request);
            return response.getNotificationsList().stream()
                .map(item -> new NotificationResponse(
                    UUID.fromString(item.getNotificationId()),
                    UUID.fromString(item.getOrganizationId()),
                    UUID.fromString(item.getRecipientUserId()),
                    UUID.fromString(item.getRequestId()),
                    item.getEventType(),
                    item.getTitle(),
                    item.getMessage(),
                    item.getStatus(),
                    Instant.parse(item.getCreatedAt())
                ))
                .toList();
        } catch (StatusRuntimeException ex) {
            throw new ExternalServiceException("Notification service is currently unavailable", ex);
        }
    }
}
