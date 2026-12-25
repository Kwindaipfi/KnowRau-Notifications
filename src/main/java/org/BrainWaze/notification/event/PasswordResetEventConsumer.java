package org.BrainWaze.notification.event;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.BrainWaze.notification.channel.EmailNotificationChannel;
import org.BrainWaze.notification.dto.PasswordResetEvent;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class PasswordResetEventConsumer {

    private final EmailNotificationChannel emailNotificationChannel;

    @KafkaListener(topics = "password-reset-requested", groupId = "knowrau-notification-password-reset", containerFactory = "passwordResetKafkaListenerContainerFactory")
    public void consume(PasswordResetEvent event) {

        if (event == null
                || event.email() == null
                || event.email().isBlank()
                || event.resetLink() == null
                || event.resetLink().isBlank()
                || event.expiryMinutes() <= 0) {

            throw new IllegalArgumentException("Invalid password reset event");
        }

        emailNotificationChannel.sendPasswordResetEmail(
                event.email(),
                event.resetLink(),
                event.expiryMinutes()
        );

        log.info("Password reset email processed successfully.");
    }
}