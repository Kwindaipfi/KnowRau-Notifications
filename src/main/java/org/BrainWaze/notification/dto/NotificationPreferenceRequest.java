package org.BrainWaze.notification.dto;

import jakarta.validation.constraints.NotNull;

public record NotificationPreferenceRequest(

        @NotNull(message = "Email preference is required")
        Boolean emailEnabled,

        @NotNull(message = "SMS preference is required")
        Boolean smsEnabled

) {
}