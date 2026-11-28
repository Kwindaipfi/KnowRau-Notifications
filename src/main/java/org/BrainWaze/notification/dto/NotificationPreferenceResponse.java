package org.BrainWaze.notification.dto;

import org.BrainWaze.notification.entity.NotificationPreference;

public record NotificationPreferenceResponse(

        boolean emailEnabled,

        boolean smsEnabled

) {

    public static NotificationPreferenceResponse from(
            NotificationPreference preference
    ) {

        return new NotificationPreferenceResponse(
                preference.isEmailEnabled(),
                preference.isSmsEnabled()
        );
    }
}