package com.worksphere.workflow.grpc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.worksphere.proto.notification.GetNotificationsResponse;
import com.worksphere.proto.notification.NotificationGrpcServiceGrpc;
import com.worksphere.proto.notification.NotificationItem;
import com.worksphere.proto.notification.SendNotificationRequest;
import com.worksphere.proto.notification.SendNotificationResponse;
import com.worksphere.workflow.dto.notification.NotificationResponse;
import com.worksphere.workflow.exception.ExternalServiceException;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NotificationGrpcClientTest {

    @Mock
    private NotificationGrpcServiceGrpc.NotificationGrpcServiceBlockingStub blockingStub;

    private NotificationGrpcClient client;

    @BeforeEach
    void setUp() {
        client = new NotificationGrpcClient(blockingStub);
    }

    @Test
    void sendNotificationDispatchesProtobufMessage() {
        UUID orgId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID reqId = UUID.randomUUID();

        when(blockingStub.sendNotification(any())).thenReturn(SendNotificationResponse.getDefaultInstance());

        client.sendNotification(orgId, userId, reqId, "REQUEST_APPROVED", "Approved", "Your request was approved.");

        ArgumentCaptor<SendNotificationRequest> captor = ArgumentCaptor.forClass(SendNotificationRequest.class);
        verify(blockingStub).sendNotification(captor.capture());
        assertThat(captor.getValue().getOrganizationId()).isEqualTo(orgId.toString());
        assertThat(captor.getValue().getRecipientUserId()).isEqualTo(userId.toString());
        assertThat(captor.getValue().getRequestId()).isEqualTo(reqId.toString());
        assertThat(captor.getValue().getEventType()).isEqualTo("REQUEST_APPROVED");
    }

    @Test
    void sendNotificationDegradesGracefullyWhenGrpcUnavailable() {
        when(blockingStub.sendNotification(any()))
            .thenThrow(new StatusRuntimeException(Status.UNAVAILABLE));

        assertThatCode(() -> client.sendNotification(
            UUID.randomUUID(),
            UUID.randomUUID(),
            UUID.randomUUID(),
            "REQUEST_SUBMITTED",
            "Title",
            "Body"
        )).doesNotThrowAnyException();
    }

    @Test
    void getNotificationsMapsItemsAndThrowsOnGrpcFailure() {
        UUID notificationId = UUID.randomUUID();
        UUID orgId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID reqId = UUID.randomUUID();
        Instant createdAt = Instant.parse("2026-12-05T10:00:00Z");

        NotificationItem item = NotificationItem.newBuilder()
            .setNotificationId(notificationId.toString())
            .setOrganizationId(orgId.toString())
            .setRecipientUserId(userId.toString())
            .setRequestId(reqId.toString())
            .setEventType("REQUEST_APPROVED")
            .setTitle("Approved")
            .setMessage("Done")
            .setStatus("UNREAD")
            .setCreatedAt(createdAt.toString())
            .build();

        when(blockingStub.getNotifications(any()))
            .thenReturn(GetNotificationsResponse.newBuilder().addNotifications(item).build());

        List<NotificationResponse> results = client.getNotifications(orgId, userId);
        assertThat(results).hasSize(1);
        assertThat(results.get(0).id()).isEqualTo(notificationId);
        assertThat(results.get(0).status()).isEqualTo("UNREAD");

        when(blockingStub.getNotifications(any())).thenThrow(new StatusRuntimeException(Status.UNAVAILABLE));
        assertThatThrownBy(() -> client.getNotifications(orgId, userId))
            .isInstanceOf(ExternalServiceException.class);
    }
}
