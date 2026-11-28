package org.BrainWaze.notification.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.BrainWaze.notification.channel.EmailNotificationChannel;
import org.BrainWaze.notification.channel.SmsNotificationChannel;

import org.BrainWaze.notification.dto.NotificationResponse;

import org.BrainWaze.notification.entity.Notification;
import org.BrainWaze.notification.entity.NotificationOutbox;
import org.BrainWaze.notification.entity.NotificationPreference;

import org.BrainWaze.notification.repository.NotificationPreferenceRepository;
import org.BrainWaze.notification.repository.NotificationRepository;

import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationDeliveryService {

    private final NotificationRepository notificationRepository;

    private final NotificationPreferenceRepository preferenceRepository;

    private final NotificationWebSocketService webSocketService;

    private final EmailNotificationChannel emailChannel;

    private final SmsNotificationChannel smsChannel;

    public boolean deliver(NotificationOutbox job) {

        Notification notification = notificationRepository
                .findById(job.getNotificationId())
                .orElse(null);

        if (notification == null) {

            log.warn(
                    "Notification {} no longer exists. Skipping delivery.",
                    job.getNotificationId()
            );

            return false;
        }

        return switch (job.getChannel()) {

            case "WEBSOCKET" -> {
                deliverWebSocket(notification);
                yield true;
            }

            case "EMAIL" -> deliverEmail(
                    notification,
                    job.getRecipientAddress()
            );

            case "SMS" -> deliverSms(
                    notification,
                    job.getRecipientAddress()
            );

            default -> throw new IllegalArgumentException(
                    "Unsupported notification channel: " + job.getChannel()
            );
        };
    }

    private void deliverWebSocket(Notification notification) {

        String userId = notification.getRecipientUserId();

        NotificationResponse response =
                NotificationResponse.from(notification);

        webSocketService.sendNotification(
                userId,
                response
        );

        long unreadCount = notificationRepository
                .countByRecipientUserIdAndReadFalse(userId);

        webSocketService.sendUnreadCount(
                userId,
                unreadCount
        );

        log.info(
                "WebSocket notification {} dispatched for user {}",
                notification.getId(),
                userId
        );
    }

    private boolean deliverEmail(
            Notification notification,
            String email
    ) {

        if (!StringUtils.hasText(email)) {
            return false;
        }

        NotificationPreference preferences =
                getPreferences(notification.getRecipientUserId());

        if (!preferences.isEmailEnabled()) {
            return false;
        }

        if (!emailChannel.isEnabled()) {
            return false;
        }

        emailChannel.send(notification, email);

        log.info(
                "Email notification {} sent",
                notification.getId()
        );

        return true;
    }

    private boolean deliverSms(
            Notification notification,
            String phone
    ) {

        if (!StringUtils.hasText(phone)) {
            return false;
        }

        NotificationPreference preferences =
                getPreferences(notification.getRecipientUserId());

        if (!preferences.isSmsEnabled()) {
            return false;
        }

        if (!smsChannel.isEnabled()) {
            return false;
        }

        /*
         * Your existing SMS channel is a stub.
         *
         * Do not call smsChannel.send() and mark the
         * notification as SENT until a real provider
         * is integrated.
         */

        log.warn(
                "SMS delivery skipped for notification {}: "
                        + "no real SMS provider configured",
                notification.getId()
        );

        return false;
    }

    private NotificationPreference getPreferences(String userId) {

        return preferenceRepository.findById(userId)
                .orElseGet(() ->
                        NotificationPreference.defaultsFor(userId)
                );
    }
}