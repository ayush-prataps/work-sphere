package com.worksphere.workflow.controller;

import com.worksphere.workflow.dto.notification.NotificationResponse;
import com.worksphere.workflow.grpc.NotificationGrpcClient;
import com.worksphere.workflow.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
@Tag(name = "Notifications", description = "In-app notifications retrieved from Notification Service over gRPC")
public class NotificationController {

    private final NotificationGrpcClient notificationGrpcClient;

    public NotificationController(NotificationGrpcClient notificationGrpcClient) {
        this.notificationGrpcClient = notificationGrpcClient;
    }

    @GetMapping
    @Operation(summary = "List notifications for the authenticated user within their organization")
    public ResponseEntity<List<NotificationResponse>> listMyNotifications(
        @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ResponseEntity.ok(
            notificationGrpcClient.getNotifications(
                currentUser.getOrganizationId(),
                currentUser.getUserId()
            )
        );
    }
}
