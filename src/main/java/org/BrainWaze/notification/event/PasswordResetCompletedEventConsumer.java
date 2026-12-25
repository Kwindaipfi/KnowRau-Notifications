package org.BrainWaze.notification.event;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.BrainWaze.notification.channel.EmailNotificationChannel;
import org.BrainWaze.notification.dto.PasswordResetCompletedEvent;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class PasswordResetCompletedEventConsumer {

    private final EmailNotificationChannel emailNotificationChannel;

    @KafkaListener(
            topics = "password-reset-completed",
            groupId = "knowrau-notification-password-reset-completed",
            containerFactory = "passwordResetCompletedKafkaListenerContainerFactory"
    )
    public void consume(PasswordResetCompletedEvent event) {

        if (event == null ||
                event.email() == null ||
                event.email().isBlank()) {

            throw new IllegalArgumentException(
                    "Invalid password reset completion event"
            );
        }

        log.info("Received password reset completion event.");

        emailNotificationChannel.sendPasswordResetSuccessEmail(
                event.email()
        );

        log.info("Password reset confirmation email processed successfully.");
    }
}