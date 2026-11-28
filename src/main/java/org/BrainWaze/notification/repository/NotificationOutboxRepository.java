package org.BrainWaze.notification.repository;

import org.BrainWaze.notification.entity.NotificationOutbox;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificationOutboxRepository
        extends JpaRepository<NotificationOutbox, Long> {

    List<NotificationOutbox> findByNotificationId(Long notificationId);

    boolean existsByNotificationIdAndChannel(
            Long notificationId,
            String channel
    );

    long countByStatus(String status);
}