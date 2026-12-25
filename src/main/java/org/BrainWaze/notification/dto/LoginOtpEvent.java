package org.BrainWaze.notification.dto;

public record LoginOtpEvent(
        String email,
        String otp,
        int expiryMinutes
) {
}