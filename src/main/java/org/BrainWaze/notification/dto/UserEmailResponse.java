package org.BrainWaze.notification.dto;

public record UserEmailResponse(
        Long userId,
        String fullName,
        String email,
        String phoneNumber,
        String profileImageUrl,
        String userType
) {
}