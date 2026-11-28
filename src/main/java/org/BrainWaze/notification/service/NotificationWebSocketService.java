package org.BrainWaze.notification.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.BrainWaze.notification.dto.NotificationResponse;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationWebSocketService {

    private final SimpMessagingTemplate messagingTemplate;

    public void sendNotification(
            String recipientUserId,
            NotificationResponse notification
    ) {

        messagingTemplate.convertAndSendToUser(
                recipientUserId,
                "/queue/notifications",
                notification
        );

        log.debug(
                "Notification {} submitted to WebSocket broker for user {}",
                notification.id(),
                recipientUserId
        );
    }

    public void sendUnreadCount(
            String recipientUserId,
            long unreadCount
    ) {

        messagingTemplate.convertAndSendToUser(
                recipientUserId,
                "/queue/unread-count",
                unreadCount
        );

        log.debug(
                "Unread count {} submitted to WebSocket broker for user {}",
                unreadCount,
                recipientUserId
        );
    }
}