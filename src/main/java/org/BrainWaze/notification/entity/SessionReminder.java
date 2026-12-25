package org.BrainWaze.notification.entity;

import jakarta.persistence.*;
import lombok.*;
import org.BrainWaze.notification.entity.enums.NotificationType;
import org.BrainWaze.notification.entity.enums.RecipientRole;
import org.BrainWaze.notification.entity.enums.SessionReminderStatus;

import java.time.Instant;

@Entity
@Table(name = "session_reminders",
        uniqueConstraints = {@UniqueConstraint(name = "uk_session_reminder_booking_recipient_type", columnNames = {"booking_id", "recipient_user_id", "reminder_type"})},
        indexes = {@Index(name = "idx_session_reminders_due", columnList = "status, scheduled_at")}
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SessionReminder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "booking_id", nullable = false)
    private Long bookingId;

    @Column(name = "recipient_user_id", nullable = false)
    private Long recipientUserId;

    @Enumerated(EnumType.STRING)
    @Column(name = "recipient_role", nullable = false, length = 20)
    private RecipientRole recipientRole;

    @Enumerated(EnumType.STRING)
    @Column(name = "reminder_type", nullable = false, length = 40)
    private NotificationType reminderType;

    @Column(name = "scheduled_at", nullable = false)
    private Instant scheduledAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private SessionReminderStatus status = SessionReminderStatus.PENDING;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "queued_at")
    private Instant queuedAt;

    @Column(name = "meeting_url", length = 1000)
    private String meetingUrl;

    @PrePersist
    protected void onCreate() {

        if (createdAt == null) {
            createdAt = Instant.now();
        }

        if (status == null) {status = SessionReminderStatus.PENDING;}
    }
}