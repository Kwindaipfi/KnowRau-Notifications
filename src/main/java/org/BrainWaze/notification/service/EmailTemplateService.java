package org.BrainWaze.notification.service;

import lombok.RequiredArgsConstructor;
import org.BrainWaze.notification.entity.Notification;
import org.BrainWaze.notification.entity.NotificationType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class EmailTemplateService {

    private final TemplateEngine templateEngine;

    @Value("${notifications.app.base-url:http://localhost:4200}")
    private String appBaseUrl;

    public String renderNotificationEmail(Notification notification) {

        Context context = new Context();

        context.setVariable("title", notification.getTitle());
        context.setVariable("message", notification.getMessage());
        context.setVariable("notificationType", notification.getType().name());

        String link = resolveLink(notification.getLink());

        context.setVariable("hasLink", StringUtils.hasText(link));
        context.setVariable("link", link);

        if (notification.getType() == NotificationType.SESSION_BOOKED) {

            String bookingReference =
                    notification.getReferenceId() != null
                            ? "#" + notification.getReferenceId()
                            : "N/A";

            context.setVariable("bookingReference", bookingReference);

            return templateEngine.process(
                    "email/booking-confirmation",
                    context
            );
        }

        return templateEngine.process(
                "email/notification",
                context
        );
    }

    private String resolveLink(String link) {

        if (!StringUtils.hasText(link)) {
            return null;
        }

        if (link.startsWith("http://") || link.startsWith("https://")) {
            return link;
        }

        return appBaseUrl.replaceAll("/$", "")
                + (link.startsWith("/") ? link : "/" + link);
    }
}