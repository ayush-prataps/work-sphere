package com.worksphere.notification.grpc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.worksphere.notification.domain.Notification;
import com.worksphere.notification.repository.NotificationRepository;
import com.worksphere.proto.notification.GetNotificationsRequest;
import com.worksphere.proto.notification.GetNotificationsResponse;
import com.worksphere.proto.notification.SendNotificationRequest;
import com.worksphere.proto.notification.SendNotificationResponse;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NotificationGrpcServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private StreamObserver<SendNotificationResponse> sendObserver;

    @Mock
    private StreamObserver<GetNotificationsResponse> getObserver;

    @InjectMocks
    private NotificationGrpcService grpcService;

    @Test
    void sendNotificationPersistsRecordAndReturnsResponse() {
        UUID orgId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID reqId = UUID.randomUUID();
        UUID notifId = UUID.randomUUID();
        Instant now = Instant.now();

        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> {
            Notification n = inv.getArgument(0);
            n.setId(notifId);
            n.setCreatedAt(now);
            return n;
        });

        SendNotificationRequest request = SendNotificationRequest.newBuilder()
            .setOrganizationId(orgId.toString())
            .setRecipientUserId(userId.toString())
            .setRequestId(reqId.toString())
            .setEventType("REQUEST_APPROVED")
            .setTitle("Request approved")
            .setMessage("Your request was approved")
            .build();

        grpcService.sendNotification(request, sendObserver);

        ArgumentCaptor<SendNotificationResponse> captor = ArgumentCaptor.forClass(SendNotificationResponse.class);
        verify(sendObserver).onNext(captor.capture());
        verify(sendObserver).onCompleted();
        assertThat(captor.getValue().getNotificationId()).isEqualTo(notifId.toString());
        assertThat(captor.getValue().getStatus()).isEqualTo("UNREAD");
    }

    @Test
    void sendNotificationRejectsInvalidUuid() {
        SendNotificationRequest invalid = SendNotificationRequest.newBuilder()
            .setOrganizationId("not-a-uuid")
            .setRecipientUserId(UUID.randomUUID().toString())
            .setRequestId(UUID.randomUUID().toString())
            .setEventType("REQUEST_APPROVED")
            .setTitle("Title")
            .setMessage("Message")
            .build();

        grpcService.sendNotification(invalid, sendObserver);

        ArgumentCaptor<Throwable> errorCaptor = ArgumentCaptor.forClass(Throwable.class);
        verify(sendObserver).onError(errorCaptor.capture());
        verify(sendObserver, never()).onNext(any());
        assertThat(errorCaptor.getValue()).isInstanceOf(StatusRuntimeException.class);
        assertThat(((StatusRuntimeException) errorCaptor.getValue()).getStatus().getCode())
            .isEqualTo(Status.Code.INVALID_ARGUMENT);
    }

    @Test
    void getNotificationsReturnsOrgScopedItems() {
        UUID orgId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID reqId = UUID.randomUUID();
        UUID notifId = UUID.randomUUID();

        Notification notification = new Notification(
            orgId, userId, reqId, "REQUEST_SUBMITTED", "New Request", "Awaiting approval"
        );
        notification.setId(notifId);
        notification.setCreatedAt(Instant.parse("2026-12-05T12:00:00Z"));

        when(notificationRepository.findAllByOrganizationIdAndRecipientUserIdOrderByCreatedAtDesc(orgId, userId))
            .thenReturn(List.of(notification));

        GetNotificationsRequest request = GetNotificationsRequest.newBuilder()
            .setOrganizationId(orgId.toString())
            .setRecipientUserId(userId.toString())
            .build();

        grpcService.getNotifications(request, getObserver);

        ArgumentCaptor<GetNotificationsResponse> captor = ArgumentCaptor.forClass(GetNotificationsResponse.class);
        verify(getObserver).onNext(captor.capture());
        verify(getObserver).onCompleted();
        assertThat(captor.getValue().getNotificationsCount()).isEqualTo(1);
        assertThat(captor.getValue().getNotifications(0).getNotificationId()).isEqualTo(notifId.toString());
    }
}
