package org.BrainWaze.notification.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.BrainWaze.notification.channel.EmailNotificationChannel;
import org.BrainWaze.notification.channel.SmsNotificationChannel;

import org.BrainWaze.notification.dto.NotificationResponse;

import org.BrainWaze.notification.entity.Notification;
import org.BrainWaze.notification.entity.NotificationOutbox;
import org.BrainWaze.notification.entity.NotificationPreference;

import org.BrainWaze.notification.entity.NotificationType;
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

        Long userId = notification.getRecipientUserId();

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

        if (!isEmailAllowed(notification.getType(), preferences)) {

            log.info(
                    "Email delivery skipped for notification {} of type {}. User preference disabled.",
                    notification.getId(),
                    notification.getType()
            );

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
                getPreferences(Long.valueOf(notification.getRecipientUserId()));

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

    private NotificationPreference getPreferences(Long userId) {

        return preferenceRepository.findById(userId)
                .orElseGet(() ->
                        NotificationPreference.defaultsFor(userId)
                );
    }

    private boolean isEmailAllowed(
            NotificationType type,
            NotificationPreference preferences
    ) {

        // Essential transactional notifications cannot be disabled.

        switch (type) {

            case SESSION_BOOKED:
            case SESSION_CANCELLED:
            case SESSION_RESCHEDULED:

            case PAYMENT_SUCCESSFUL:
            case PAYMENT_FAILED:
            case PAYMENT_REFUNDED:

                return true;
        }

        // Optional notifications respect the user's email preference.

        if (!preferences.isEmailEnabled()) {
            return false;
        }

        return switch (type) {

            // Session reminders

            case SESSION_REMINDER_24_HOURS ->
                    preferences.isReminder24HoursEnabled();

            case SESSION_REMINDER_1_HOUR ->
                    preferences.isReminder1HourEnabled();

            // Legacy generic reminder:
            // Its interval is unknown, so allow it if either reminder
            // category remains enabled.

            case SESSION_REMINDER ->
                    preferences.isReminder24HoursEnabled()
                            || preferences.isReminder1HourEnabled();

            // Tutor offers

            case OFFER_RECEIVED,
                 OFFER_ACCEPTED,
                 OFFER_DECLINED,
                 REQUEST_SELECTED ->
                    preferences.isTutorOffersEnabled();

            // Reviews

            case REVIEW_RECEIVED ->
                    preferences.isReviewNotificationsEnabled();

            // Announcements

            case ANNOUNCEMENT ->
                    preferences.isAnnouncementsEnabled();

            // Other notification types retain existing behaviour.

            default -> true;
        };
    }
}