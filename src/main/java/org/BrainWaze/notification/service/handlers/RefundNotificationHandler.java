package org.BrainWaze.notification.service.handlers;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.BrainWaze.notification.dto.CreateNotificationRequest;
import org.BrainWaze.notification.dto.RefundStatusUpdatedEvent;
import org.BrainWaze.notification.entity.enums.NotificationType;
import org.BrainWaze.notification.entity.enums.RecipientRole;

import org.BrainWaze.notification.service.NotificationService;
import org.BrainWaze.notification.service.UserEmailResolver;
import org.flywaydb.core.internal.util.StringUtils;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Slf4j
public class RefundNotificationHandler {

    private final NotificationService notificationService;
    private final UserEmailResolver userEmailResolver;

    public void handle(RefundStatusUpdatedEvent event) {

        validate(event);

        NotificationType notificationType;
        String title;
        String message;
        String status = event.status().trim().toUpperCase(Locale.ROOT);
        String formattedAmount = formatAmount(event.amount(), event.currency());

        switch (status) {

            case "PENDING" -> {
                notificationType = NotificationType.REFUND_INITIATED;
                title = "Your refund has been initiated";

                message = "Your refund of " + formattedAmount
                        + " has been initiated for booking #"
                        + event.bookingId()
                        + ". We will notify you when its status changes.";
            }

            case "PROCESSING" -> {
                notificationType = NotificationType.REFUND_PROCESSING;
                title = "Your refund is being processed";

                message = "Your refund of " + formattedAmount
                        + " for booking #" + event.bookingId()
                        + " is currently being processed.";
            }

            case "NEEDS_ATTENTION" -> {
                notificationType = NotificationType.REFUND_NEEDS_ATTENTION;
                title = "Your refund requires attention";

                message = "Your refund of " + formattedAmount
                        + " for booking #" + event.bookingId()
                        + " requires additional attention. "
                        + "Our team is looking into it.";
            }

            case "SUCCEEDED" -> {
                notificationType = NotificationType.PAYMENT_REFUNDED;
                title = "Your refund was successful";

                message = "Good news! Your refund of " + formattedAmount
                        + " for booking #" + event.bookingId()
                        + " has been successfully processed.";
            }

            case "FAILED" -> {
                notificationType = NotificationType.REFUND_FAILED;
                title = "Your refund could not be processed";

                message = "Unfortunately, your refund of " + formattedAmount
                        + " for booking #" + event.bookingId()
                        + " could not be processed. "
                        + "Please contact our support team for assistance.";
            }

            case "REVERSED" -> {
                notificationType = NotificationType.REFUND_REVERSED;
                title = "Your refund was reversed";

                message = "Your refund of " + formattedAmount
                        + " for booking #" + event.bookingId()
                        + " has been reversed. Please contact support.";
            }

            default -> {
                log.warn(
                        "No notification mapping for refund status: {}",
                        status
                );
                return;
            }
        }

        String email = userEmailResolver.resolveEmail(
                event.studentUserId()
        );

        CreateNotificationRequest request =
                new CreateNotificationRequest(
                        event.studentUserId(),
                        RecipientRole.STUDENT,
                        notificationType,
                        title,
                        message,
                        email,
                        null,
                        event.refundId().toString(),
                        "REFUND", "/student/lessons");

        notificationService.create(request);
        log.info("Refund notification created. Booking: {}, Refund: {}, Status: {}", event.bookingId(), event.refundId(), status);
    }

    private void validate(RefundStatusUpdatedEvent event) {
        if (event == null) throw new IllegalArgumentException("Refund event is null");

        log.info("Refund event received: eventId={}, refundId={}, paymentId={}, bookingId={}, studentUserId={}, amount={}, currency={}, status={}, occurredAt={}",
                event.eventId(), event.refundId(), event.paymentId(), event.bookingId(), event.studentUserId(), event.amount(), event.currency(), event.status(), event.occurredAt());

        if (event.eventId() == null || event.refundId() == null || event.bookingId() == null || event.studentUserId() == null || event.amount() == null || event.amount().signum() <= 0 || !StringUtils.hasText(event.status())) {
            throw new IllegalArgumentException("Refund event is missing required fields");
        }
    }

    private String formatAmount(BigDecimal amount, String currency) {
        String actualCurrency = currency != null ? currency : "ZAR";

        return actualCurrency + " " + amount.setScale(2, java.math.RoundingMode.HALF_UP);
    }
}