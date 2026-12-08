package org.BrainWaze.notification.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "notification_preferences")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationPreference {

    @Id
    @Column(name = "user_id", nullable = false, length = 255)
    private Long userId;

    // Existing channel preferences
    @Column(name = "email_enabled", nullable = false)
    private boolean emailEnabled;

    @Column(name = "sms_enabled", nullable = false)
    private boolean smsEnabled;

    // Optional email preferences

    @Column(name = "reminder_24_hours_enabled", nullable = false)
    private boolean reminder24HoursEnabled;

    @Column(name = "reminder_1_hour_enabled", nullable = false)
    private boolean reminder1HourEnabled;

    @Column(name = "tutor_offers_enabled", nullable = false)
    private boolean tutorOffersEnabled;

    @Column(name = "review_notifications_enabled", nullable = false)
    private boolean reviewNotificationsEnabled;

    @Column(name = "announcements_enabled", nullable = false)
    private boolean announcementsEnabled;

    public static NotificationPreference defaultsFor(Long userId) {

        return NotificationPreference.builder()
                .userId(userId)
                .emailEnabled(true)
                .smsEnabled(false)

                .reminder24HoursEnabled(true)
                .reminder1HourEnabled(true)
                .tutorOffersEnabled(true)
                .reviewNotificationsEnabled(true)
                .announcementsEnabled(false)

                .build();
    }
}