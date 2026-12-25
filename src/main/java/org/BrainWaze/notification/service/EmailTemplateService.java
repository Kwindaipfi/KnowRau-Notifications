package org.BrainWaze.notification.service;

import lombok.RequiredArgsConstructor;
import org.BrainWaze.notification.entity.Notification;
import org.BrainWaze.notification.entity.enums.NotificationType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

@Service
@RequiredArgsConstructor
public class EmailTemplateService {

    private final TemplateEngine templateEngine;

    @Value("${app.frontend.base-url:http://localhost:4200}")
    private String appBaseUrl;

    public String renderNotificationEmail(Notification notification) {
        Context context = new Context();

        context.setVariable("title", notification.getTitle());
        context.setVariable("message", notification.getMessage());
        context.setVariable("notificationType", notification.getType());

        String link = resolveLink(notification.getLink());

        context.setVariable("hasLink", StringUtils.hasText(link));
        context.setVariable("link", link);

        String templateName = resolveTemplateName(notification.getType());

        context.setVariable(
                "bookingReference",
                StringUtils.hasText(notification.getReferenceId())
                        ? "#" + notification.getReferenceId()
                        : "N/A"
        );

        return templateEngine.process(templateName, context);
    }

    private String resolveTemplateName(NotificationType type) {
        if (type == null) {
            return "email/notification";
        }

        return switch (type) {

            // Booking confirmation
            case SESSION_BOOKED -> "email/booking-confirmation";

            // Booking cancellation
            case SESSION_CANCELLED -> "email/booking-cancelled";

            // Session reminders
            case SESSION_REMINDER_24_HOURS -> "email/session-reminder-24-hours";
            case SESSION_REMINDER_1_HOUR -> "email/session-reminder-1-hour";
            case SESSION_REMINDER_15_MINUTES -> "email/session-reminder-15-minutes";

            // Session is starting
            case SESSION_REMINDER -> "email/session-starting";

            // Refund notifications
            case PAYMENT_REFUNDED,
                 REFUND_INITIATED,
                 REFUND_PROCESSING,
                 REFUND_NEEDS_ATTENTION,
                 REFUND_FAILED,
                 REFUND_REVERSED -> "email/refund-notification";

            // Default notification template
            default -> "email/notification";
        };
    }

    private String resolveLink(String link) {
        if (!StringUtils.hasText(link)) {
            return null;
        }

        link = link.trim();

        // Preserve absolute URLs, including Daily classroom URLs.
        if (link.startsWith("http://") || link.startsWith("https://")) {
            return link;
        }

        // Convert relative frontend paths into absolute URLs.
        String baseUrl = appBaseUrl.endsWith("/")
                ? appBaseUrl.substring(0, appBaseUrl.length() - 1)
                : appBaseUrl;

        String path = link.startsWith("/")
                ? link
                : "/" + link;

        return baseUrl + path;
    }

    public String renderPasswordResetEmail(String resetLink, int expiryMinutes) {
        Context context = new Context();

        context.setVariable("link", resetLink);
        context.setVariable("expiryMinutes", expiryMinutes);

        return templateEngine.process("email/password-reset", context);
    }

    /**
     * Renders the security confirmation email sent after
     * a user's password has been successfully changed.
     */
    public String renderPasswordResetSuccessEmail() {
        Context context = new Context();
        return templateEngine.process("email/password-reset-success", context);
    }

    public String renderLoginOtpEmail(String otp, int expiryMinutes) {

        Context context = new Context();
        context.setVariable("otp", otp);
        context.setVariable("expiryMinutes", expiryMinutes);

        return templateEngine.process("email/login-otp", context);
    }
}