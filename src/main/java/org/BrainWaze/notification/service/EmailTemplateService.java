package org.BrainWaze.notification.service;

import lombok.RequiredArgsConstructor;
import org.BrainWaze.notification.entity.Notification;
import org.springframework.stereotype.Service;
import org.springframework.ui.ModelMap;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class EmailTemplateService {

    private final TemplateEngine templateEngine;

    public String renderNotificationEmail(Notification notification) {

        Context context = new Context();

        context.setVariable("title", notification.getTitle());
        context.setVariable("message", notification.getMessage());
        context.setVariable("notificationType", notification.getType().name());

        String link = notification.getLink();

        context.setVariable(
                "hasLink",
                StringUtils.hasText(link)
        );

        context.setVariable("link", link);

        return templateEngine.process(
                "email/notification",
                context
        );
    }
}