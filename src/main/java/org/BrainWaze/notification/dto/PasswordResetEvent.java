package org.BrainWaze.notification.dto;

public record PasswordResetEvent(
        String email,
        String resetLink,
        int expiryMinutes
) {
}