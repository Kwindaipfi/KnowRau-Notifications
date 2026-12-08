package org.BrainWaze.notification.dto;

import jakarta.validation.constraints.NotNull;

public record NotificationPreferenceRequest(

        @NotNull Boolean emailEnabled,

        @NotNull Boolean smsEnabled,

        @NotNull Boolean reminder24HoursEnabled,

        @NotNull Boolean reminder1HourEnabled,

        @NotNull Boolean tutorOffersEnabled,

        @NotNull Boolean reviewNotificationsEnabled,

        @NotNull Boolean announcementsEnabled

) {
}