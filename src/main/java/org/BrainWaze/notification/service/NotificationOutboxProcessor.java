package org.BrainWaze.notification.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.BrainWaze.notification.entity.NotificationOutbox;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationOutboxProcessor {

    private final JdbcTemplate jdbcTemplate;
    private final NotificationDeliveryService deliveryService;

    @Value("${notifications.outbox.batch-size:20}")
    private int batchSize;

    @Value("${notifications.outbox.max-attempts:5}")
    private int maxAttempts;

    @Value("${notifications.outbox.lock-seconds:120}")
    private int lockSeconds;

    @Scheduled(
            fixedDelayString = "${notifications.outbox.poll-ms:2000}"
    )
    public void processPendingNotifications() {

        int limit = Math.max(batchSize, 1);

        for (int i = 0; i < limit; i++) {

            try {

                recoverExhaustedJobs();

                NotificationOutbox job = claimNextJob();

                if (job == null) {
                    break;
                }

                processJob(job);

            } catch (Exception exception) {

                log.error(
                        "Unexpected outbox processing error",
                        exception
                );

                break;
            }
        }
    }

    private void recoverExhaustedJobs() {

        int updated = jdbcTemplate.update(
                """
                UPDATE notification_outbox
                SET
                    status = 'DEAD',
                    processed_at = CURRENT_TIMESTAMP,
                    locked_until = NULL,
                    lock_token = NULL,
                    last_error = COALESCE(
                        last_error,
                        'Maximum delivery attempts exhausted'
                    )
                WHERE attempts >= ?
                  AND (
                      status = 'PENDING'
                      OR (
                          status = 'PROCESSING'
                          AND locked_until < CURRENT_TIMESTAMP
                      )
                  )
                """,
                Math.max(maxAttempts, 1)
        );

        if (updated > 0) {

            log.warn(
                    "Moved {} exhausted outbox jobs to DEAD",
                    updated
            );
        }
    }

    private NotificationOutbox claimNextJob() {

        String token = UUID.randomUUID().toString();

        String sql = """
                WITH selected AS (
                    SELECT id
                    FROM notification_outbox
                    WHERE attempts < ?
                      AND (
                          (
                              status = 'PENDING'
                              AND next_attempt_at <= CURRENT_TIMESTAMP
                          )
                          OR (
                              status = 'PROCESSING'
                              AND locked_until < CURRENT_TIMESTAMP
                          )
                      )
                    ORDER BY next_attempt_at, id
                    FOR UPDATE SKIP LOCKED
                    LIMIT 1
                )
                UPDATE notification_outbox o
                SET
                    status = 'PROCESSING',
                    attempts = attempts + 1,
                    lock_token = ?,
                    locked_until = CURRENT_TIMESTAMP
                        + (? * INTERVAL '1 second')
                FROM selected
                WHERE o.id = selected.id
                RETURNING
                    o.id,
                    o.notification_id,
                    o.channel,
                    o.recipient_address,
                    o.status,
                    o.attempts,
                    o.next_attempt_at,
                    o.locked_until,
                    o.lock_token,
                    o.last_error,
                    o.created_at,
                    o.processed_at
                """;

        List<NotificationOutbox> jobs = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> NotificationOutbox.builder()
                        .id(rs.getLong("id"))
                        .notificationId(rs.getLong("notification_id"))
                        .channel(rs.getString("channel"))
                        .recipientAddress(rs.getString("recipient_address"))
                        .status(rs.getString("status"))
                        .attempts(rs.getInt("attempts"))
                        .nextAttemptAt(
                                rs.getTimestamp("next_attempt_at").toInstant()
                        )
                        .lockedUntil(
                                toInstant(rs.getTimestamp("locked_until"))
                        )
                        .lockToken(rs.getString("lock_token"))
                        .lastError(rs.getString("last_error"))
                        .createdAt(
                                rs.getTimestamp("created_at").toInstant()
                        )
                        .processedAt(
                                toInstant(rs.getTimestamp("processed_at"))
                        )
                        .build(),
                Math.max(maxAttempts, 1),
                token,
                Math.max(lockSeconds, 1)
        );

        return jobs.isEmpty() ? null : jobs.get(0);
    }

    private void processJob(NotificationOutbox job) {

        try {

            boolean delivered = deliveryService.deliver(job);

            if (delivered) {
                markSent(job);
            } else {
                markSkipped(job);
            }

        } catch (Exception exception) {

            log.error(
                    "Delivery failed for outbox job {}",
                    job.getId(),
                    exception
            );

            scheduleRetry(job, exception);
        }
    }

    private void markSent(NotificationOutbox job) {

        int updated = jdbcTemplate.update(
                """
                UPDATE notification_outbox
                SET
                    status = 'SENT',
                    processed_at = CURRENT_TIMESTAMP,
                    locked_until = NULL,
                    lock_token = NULL,
                    last_error = NULL
                WHERE id = ?
                  AND status = 'PROCESSING'
                  AND lock_token = ?
                """,
                job.getId(),
                job.getLockToken()
        );

        if (updated == 0) {

            log.warn(
                    "Could not mark job {} SENT because ownership changed",
                    job.getId()
            );

            return;
        }

        log.info(
                "Notification outbox job {} delivered successfully",
                job.getId()
        );
    }

    private void markSkipped(NotificationOutbox job) {

        int updated = jdbcTemplate.update(
                """
                UPDATE notification_outbox
                SET
                    status = 'SKIPPED',
                    processed_at = CURRENT_TIMESTAMP,
                    locked_until = NULL,
                    lock_token = NULL,
                    last_error = 'Delivery skipped by channel configuration'
                WHERE id = ?
                  AND status = 'PROCESSING'
                  AND lock_token = ?
                """,
                job.getId(),
                job.getLockToken()
        );

        if (updated == 0) {

            log.warn(
                    "Could not mark job {} SKIPPED because ownership changed",
                    job.getId()
            );
        }
    }

    private void scheduleRetry(
            NotificationOutbox job,
            Exception exception
    ) {

        boolean exhausted =
                job.getAttempts() >= Math.max(maxAttempts, 1);

        String status = exhausted ? "DEAD" : "PENDING";

        long delaySeconds = calculateRetryDelay(
                job.getAttempts()
        );

        String error = exception.getMessage();

        if (error == null || error.isBlank()) {
            error = exception.getClass().getSimpleName();
        }

        if (error.length() > 1000) {
            error = error.substring(0, 1000);
        }

        int updated = jdbcTemplate.update(
                """
                UPDATE notification_outbox
                SET
                    status = ?,
                    next_attempt_at = CURRENT_TIMESTAMP
                        + (? * INTERVAL '1 second'),
                    locked_until = NULL,
                    lock_token = NULL,
                    last_error = ?,
                    processed_at = CASE
                        WHEN ? = 'DEAD'
                        THEN CURRENT_TIMESTAMP
                        ELSE NULL
                    END
                WHERE id = ?
                  AND status = 'PROCESSING'
                  AND lock_token = ?
                """,
                status,
                delaySeconds,
                error,
                status,
                job.getId(),
                job.getLockToken()
        );

        if (updated == 0) {

            log.warn(
                    "Could not update retry status for job {} because ownership changed",
                    job.getId()
            );

            return;
        }

        log.warn(
                "Outbox job {} moved to {} after attempt {}",
                job.getId(),
                status,
                job.getAttempts()
        );
    }

    private long calculateRetryDelay(int attempts) {

        int exponent = Math.min(
                Math.max(attempts - 1, 0),
                10
        );

        return Math.min(
                30L * (1L << exponent),
                3600L
        );
    }

    private Instant toInstant(Timestamp timestamp) {

        return timestamp == null
                ? null
                : timestamp.toInstant();
    }
}