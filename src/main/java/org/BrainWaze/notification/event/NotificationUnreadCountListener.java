package org.BrainWaze.notification.event;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.BrainWaze.notification.dto.NotificationUnreadCountChangedEvent;
import org.BrainWaze.notification.repository.NotificationRepository;
import org.BrainWaze.notification.service.NotificationWebSocketService;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationUnreadCountListener {

    private final NotificationRepository repository;
    private final NotificationWebSocketService webSocketService;

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handleUnreadCountChanged(
            NotificationUnreadCountChangedEvent event
    ) {

        try {

            long unreadCount = repository
                    .countByRecipientUserIdAndReadFalse(
                            event.userId()
                    );

            webSocketService.sendUnreadCount(
                    event.userId(),
                    unreadCount
            );

            log.debug(
                    "Unread count updated for user {}: {}",
                    event.userId(),
                    unreadCount
            );

        } catch (Exception exception) {

            log.error(
                    "Failed to broadcast unread count for user {}",
                    event.userId(),
                    exception
            );
        }
    }
}