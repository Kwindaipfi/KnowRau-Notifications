package org.BrainWaze.notification.service;

import lombok.RequiredArgsConstructor;

import org.BrainWaze.notification.dto.NotificationPreferenceRequest;
import org.BrainWaze.notification.dto.NotificationPreferenceResponse;

import org.BrainWaze.notification.entity.NotificationPreference;

import org.BrainWaze.notification.repository.NotificationPreferenceRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationPreferenceService {

    private final NotificationPreferenceRepository repository;

    @Transactional(readOnly = true)
    public NotificationPreferenceResponse getPreferences(Long userId) {

        NotificationPreference preference = repository.findById(userId)
                .orElseGet(() -> NotificationPreference.defaultsFor(userId));
        return NotificationPreferenceResponse.from(preference);
    }

    @Transactional
    public NotificationPreferenceResponse updatePreferences(Long userId, NotificationPreferenceRequest request) {

        NotificationPreference preference = repository.findById(userId)
                .orElseGet(() -> NotificationPreference.defaultsFor(userId));

        preference.setEmailEnabled(request.emailEnabled());
        preference.setSmsEnabled(request.smsEnabled());
        preference.setReminder24HoursEnabled(request.reminder24HoursEnabled());

        preference.setReminder1HourEnabled(
                request.reminder1HourEnabled()
        );

        preference.setTutorOffersEnabled(
                request.tutorOffersEnabled()
        );

        preference.setReviewNotificationsEnabled(
                request.reviewNotificationsEnabled()
        );

        preference.setAnnouncementsEnabled(
                request.announcementsEnabled()
        );

        NotificationPreference saved = repository.save(preference);

        return NotificationPreferenceResponse.from(saved);
    }
}