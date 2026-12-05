package com.worksphere.notification.repository;

import com.worksphere.notification.domain.Notification;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    List<Notification> findAllByOrganizationIdAndRecipientUserIdOrderByCreatedAtDesc(
        UUID organizationId,
        UUID recipientUserId
    );
}
