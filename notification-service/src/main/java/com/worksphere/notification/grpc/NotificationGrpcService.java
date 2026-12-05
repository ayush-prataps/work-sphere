package com.worksphere.notification.grpc;

import com.worksphere.notification.domain.Notification;
import com.worksphere.notification.repository.NotificationRepository;
import com.worksphere.proto.notification.GetNotificationsRequest;
import com.worksphere.proto.notification.GetNotificationsResponse;
import com.worksphere.proto.notification.NotificationGrpcServiceGrpc;
import com.worksphere.proto.notification.NotificationItem;
import com.worksphere.proto.notification.SendNotificationRequest;
import com.worksphere.proto.notification.SendNotificationResponse;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import java.util.List;
import java.util.UUID;
import net.devh.boot.grpc.server.service.GrpcService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@GrpcService
public class NotificationGrpcService extends NotificationGrpcServiceGrpc.NotificationGrpcServiceImplBase {

    private static final Logger log = LoggerFactory.getLogger(NotificationGrpcService.class);

    private final NotificationRepository notificationRepository;

    public NotificationGrpcService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Override
    public void sendNotification(
        SendNotificationRequest request,
        StreamObserver<SendNotificationResponse> responseObserver
    ) {
        UUID organizationId;
        UUID recipientUserId;
        UUID requestId;
        try {
            organizationId = parseUuid(request.getOrganizationId(), "organization_id");
            recipientUserId = parseUuid(request.getRecipientUserId(), "recipient_user_id");
            requestId = parseUuid(request.getRequestId(), "request_id");
        } catch (IllegalArgumentException ex) {
            responseObserver.onError(Status.INVALID_ARGUMENT.withDescription(ex.getMessage()).asRuntimeException());
            return;
        }

        if (request.getEventType().isBlank() || request.getTitle().isBlank() || request.getMessage().isBlank()) {
            responseObserver.onError(
                Status.INVALID_ARGUMENT
                    .withDescription("event_type, title, and message are required")
                    .asRuntimeException()
            );
            return;
        }

        Notification saved = notificationRepository.save(new Notification(
            organizationId,
            recipientUserId,
            requestId,
            request.getEventType().trim(),
            request.getTitle().trim(),
            request.getMessage().trim()
        ));

        log.info(
            "Persisted notification {} for recipient {} in organization {}",
            saved.getId(),
            saved.getRecipientUserId(),
            saved.getOrganizationId()
        );

        SendNotificationResponse response = SendNotificationResponse.newBuilder()
            .setNotificationId(saved.getId().toString())
            .setStatus(saved.getStatus().name())
            .setCreatedAt(saved.getCreatedAt().toString())
            .build();

        responseObserver.onNext(response);
        responseObserver.onCompleted();
    }

    @Override
    public void getNotifications(
        GetNotificationsRequest request,
        StreamObserver<GetNotificationsResponse> responseObserver
    ) {
        UUID organizationId;
        UUID recipientUserId;
        try {
            organizationId = parseUuid(request.getOrganizationId(), "organization_id");
            recipientUserId = parseUuid(request.getRecipientUserId(), "recipient_user_id");
        } catch (IllegalArgumentException ex) {
            responseObserver.onError(Status.INVALID_ARGUMENT.withDescription(ex.getMessage()).asRuntimeException());
            return;
        }

        List<NotificationItem> items = notificationRepository
            .findAllByOrganizationIdAndRecipientUserIdOrderByCreatedAtDesc(organizationId, recipientUserId)
            .stream()
            .map(n -> NotificationItem.newBuilder()
                .setNotificationId(n.getId().toString())
                .setOrganizationId(n.getOrganizationId().toString())
                .setRecipientUserId(n.getRecipientUserId().toString())
                .setRequestId(n.getRequestId().toString())
                .setEventType(n.getEventType())
                .setTitle(n.getTitle())
                .setMessage(n.getMessage())
                .setStatus(n.getStatus().name())
                .setCreatedAt(n.getCreatedAt().toString())
                .build())
            .toList();

        GetNotificationsResponse response = GetNotificationsResponse.newBuilder()
            .addAllNotifications(items)
            .build();

        responseObserver.onNext(response);
        responseObserver.onCompleted();
    }

    private UUID parseUuid(String raw, String fieldName) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException(fieldName + " is required");
        }
        try {
            return UUID.fromString(raw.trim());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(fieldName + " must be a valid UUID");
        }
    }
}
