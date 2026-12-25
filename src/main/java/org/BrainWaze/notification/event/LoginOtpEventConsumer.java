package org.BrainWaze.notification.event;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.BrainWaze.notification.channel.EmailNotificationChannel;
import org.BrainWaze.notification.dto.LoginOtpEvent;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class LoginOtpEventConsumer {

    private final EmailNotificationChannel emailNotificationChannel;

    @KafkaListener(
            topics = "login-otp-requested",
            groupId = "knowrau-notification-login-otp",
            containerFactory = "loginOtpKafkaListenerContainerFactory"
    )
    public void consume(LoginOtpEvent event) {

        if (event == null ||
                event.email() == null ||
                event.email().isBlank() ||
                event.otp() == null ||
                !event.otp().matches("\\d{6}") ||
                event.expiryMinutes() <= 0) {

            throw new IllegalArgumentException("Invalid login OTP event");
        }

        log.info("Processing login OTP email event.");

        emailNotificationChannel.sendLoginOtpEmail(
                event.email(),
                event.otp(),
                event.expiryMinutes()
        );

        log.info("Login OTP email processed successfully.");
    }
}