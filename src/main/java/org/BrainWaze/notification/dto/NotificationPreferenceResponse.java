package org.BrainWaze.notification.dto;

import org.BrainWaze.notification.entity.NotificationPreference;

public record NotificationPreferenceResponse(

        boolean emailEnabled,

        boolean smsEnabled,

        boolean reminder24HoursEnabled,

        boolean reminder1HourEnabled,

        boolean tutorOffersEnabled,

        boolean reviewNotificationsEnabled,

        boolean announcementsEnabled

) {

    public static NotificationPreferenceResponse from(
            NotificationPreference preference
    ) {

        return new NotificationPreferenceResponse(
                preference.isEmailEnabled(),
                preference.isSmsEnabled(),
                preference.isReminder24HoursEnabled(),
                preference.isReminder1HourEnabled(),
                preference.isTutorOffersEnabled(),
                preference.isReviewNotificationsEnabled(),
                preference.isAnnouncementsEnabled()
        );
    }
}