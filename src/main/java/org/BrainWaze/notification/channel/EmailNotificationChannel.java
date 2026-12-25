package org.BrainWaze.notification.channel;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.BrainWaze.notification.config.NotificationChannelProperties;
import org.BrainWaze.notification.entity.Notification;

import org.BrainWaze.notification.service.EmailTemplateService;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
@RequiredArgsConstructor
@Slf4j
public class EmailNotificationChannel implements NotificationChannel {

    private final JavaMailSender mailSender;
    private final NotificationChannelProperties properties;
    private final EmailTemplateService emailTemplateService;

    @Override
    public String name() {
        return "email";
    }

    @Override
    public boolean isEnabled() {
        return properties.getEmail().isEnabled();
    }

    @Override
    public void send(Notification notification, String recipientAddress) {

        if (!isEnabled()) {
            throw new IllegalStateException("TAMAsi email channel is disabled");
        }

        if (!StringUtils.hasText(recipientAddress)) {
            throw new IllegalArgumentException("Recipient email address is required");
        }

        try {

            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
            helper.setFrom(properties.getEmail().getFrom(), properties.getEmail().getFromName());

            helper.setTo(recipientAddress);
            helper.setSubject(notification.getTitle());
            String htmlContent = emailTemplateService.renderNotificationEmail(notification);
            String plainText = notification.getTitle() + "\n\n" + notification.getMessage();
            helper.setText(plainText, htmlContent);
            mailSender.send(mimeMessage);

            log.info("TAMAsi email sent successfully. Notification ID: {}, Recipient: {}", notification.getId(), recipientAddress);

        } catch (MessagingException | java.io.UnsupportedEncodingException ex) {
            log.error("Failed to send TAMAsi email. Notification ID: {}", notification.getId(), ex);
            throw new RuntimeException("Failed to send email notification", ex);
        }
    }

    public void sendPasswordResetEmail(String recipientAddress, String resetLink, int expiryMinutes) {

        if (!isEnabled()) {
            throw new IllegalStateException("Email channel is disabled");
        }

        if (!StringUtils.hasText(recipientAddress)) {
            throw new IllegalArgumentException("Recipient email is required");
        }

        if (!StringUtils.hasText(resetLink)) {
            throw new IllegalArgumentException("Reset link is required");
        }

        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
            helper.setFrom(properties.getEmail().getFrom(), properties.getEmail().getFromName());
            helper.setTo(recipientAddress);
            helper.setSubject("Reset your BrainWave password");

            String html = emailTemplateService.renderPasswordResetEmail(resetLink, expiryMinutes);

            String plainText = """
                We received a request to reset your BrainWave password.
                Use the password reset link provided in this email.
                This link expires in %d minutes.
                If you did not request this, ignore this email.
                """.formatted(expiryMinutes);

            helper.setText(plainText, html);
            mailSender.send(mimeMessage);
            log.info("Password reset email sent successfully.");

        } catch (MessagingException | java.io.UnsupportedEncodingException ex) {

            log.error("Failed to send password reset email.", ex);

            throw new RuntimeException(
                    "Failed to send password reset email",
                    ex
            );
        }
    }

    public void sendPasswordResetSuccessEmail(String recipientAddress) {
        if (!isEnabled()) {
            throw new IllegalStateException("Email channel is disabled");

        }
        if (!StringUtils.hasText(recipientAddress)) {
            throw new IllegalArgumentException("Recipient email is required");

        }

        try {

            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
            helper.setFrom(properties.getEmail().getFrom(), properties.getEmail().getFromName());
            helper.setTo(recipientAddress);
            helper.setSubject("Your BrainWave password has been successfully changed");

            String html = emailTemplateService.renderPasswordResetSuccessEmail();

            String plainText = """
                    Your BrainWave password has been successfully changed.
                    You can now sign in using your new password.
                    If you did not make this change, please contact BrainWave support immediately.
                    This is an automated security notification.
                    """;
            helper.setText(plainText, html);
            mailSender.send(mimeMessage);
            log.info("Password reset confirmation email sent successfully.");

        } catch (MessagingException | java.io.UnsupportedEncodingException ex) {
            log.error("Failed to send password reset confirmation email.", ex);
            throw new RuntimeException("Failed to send password reset confirmation email", ex);

        }

    }

    public void sendLoginOtpEmail(
            String recipientAddress,
            String otp,
            int expiryMinutes) {

        if (!isEnabled()) {
            throw new IllegalStateException("Email channel is disabled");
        }

        if (!StringUtils.hasText(recipientAddress)) {
            throw new IllegalArgumentException("Recipient email is required");
        }

        if (!StringUtils.hasText(otp) || !otp.matches("\\d{6}")) {
            throw new IllegalArgumentException("Invalid OTP");
        }

        try {

            MimeMessage mimeMessage = mailSender.createMimeMessage();

            MimeMessageHelper helper =
                    new MimeMessageHelper(mimeMessage, true, "UTF-8");

            helper.setFrom(
                    properties.getEmail().getFrom(),
                    properties.getEmail().getFromName()
            );

            helper.setTo(recipientAddress);

            helper.setSubject("Your BrainWave login verification code");
            String html = emailTemplateService.renderLoginOtpEmail(otp, expiryMinutes);

            String plainText = """
                Your BrainWave login verification code is:

                %s

                This code expires in %d minutes.

                Do not share this code with anyone.
                If you did not attempt to sign in, you can ignore this email.
                """.formatted(otp, expiryMinutes);

            helper.setText(plainText, html);
            mailSender.send(mimeMessage);
            log.info("Login OTP email sent successfully.");

        } catch (MessagingException | java.io.UnsupportedEncodingException ex) {

            log.error("Failed to send login OTP email.", ex);
            throw new RuntimeException("Failed to send login OTP email", ex);
        }
    }
}