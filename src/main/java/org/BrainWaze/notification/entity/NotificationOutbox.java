package org.BrainWaze.notification.entity;

import jakarta.persistence.*;
import lombok.*;
import org.BrainWaze.notification.entity.enums.NotificationOutboxStatus;

import java.time.Instant;

@Entity
@Table(
        name = "notification_outbox",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_notification_outbox_channel",
                        columnNames = {
                                "notification_id",
                                "channel"
                        }
                )
        },
        indexes = {
                @Index(
                        name = "idx_notification_outbox_status",
                        columnList = "status,next_attempt_at"
                )
        }
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationOutbox {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "notification_id", nullable = false)
    private Long notificationId;

    @Column(nullable = false, length = 20)
    private String channel;

    @Column(name = "recipient_address", length = 255)
    private String recipientAddress;

    @Builder.Default
    @Column(nullable = false, length = 20)
    private String status = NotificationOutboxStatus.PENDING.name();

    @Builder.Default
    @Column(nullable = false)
    private int attempts = 0;

    @Column(name = "next_attempt_at", nullable = false)
    private Instant nextAttemptAt;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    @Column(name = "lock_token", length = 36)
    private String lockToken;

    @Column(name = "last_error", length = 1000)
    private String lastError;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "processed_at")
    private Instant processedAt;

    @PrePersist
    public void prePersist() {

        Instant now = Instant.now();

        if (createdAt == null) {
            createdAt = now;
        }

        if (nextAttemptAt == null) {
            nextAttemptAt = now;
        }
    }
}