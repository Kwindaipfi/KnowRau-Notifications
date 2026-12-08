package org.BrainWaze.notification.service;

import lombok.RequiredArgsConstructor;
import org.BrainWaze.notification.dto.CreateNotificationRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NotificationIdempotencyLock {

    private final JdbcTemplate jdbcTemplate;

    public void lock(CreateNotificationRequest request) {

        String key = String.join(
                "|",
                String.valueOf(request.recipientUserId()),
                request.type().name(),
                request.referenceType(),
                request.referenceId()
        );

        jdbcTemplate.queryForObject(
                "SELECT pg_advisory_xact_lock(hashtextextended(?, 0))",
                (rs, rowNum) -> rs.getObject(1),
                key
        );
    }
}