package java.org.BrainWaze.notification.service;

import org.BrainWaze.notification.entity.NotificationOutbox;

import org.BrainWaze.notification.service.NotificationDeliveryService;
import org.BrainWaze.notification.service.NotificationOutboxProcessor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationOutboxProcessorTest {

    @Mock
    private JdbcTemplate jdbcTemplate;

    @Mock
    private NotificationDeliveryService deliveryService;

    @InjectMocks
    private NotificationOutboxProcessor processor;

    @BeforeEach
    void setUp() {

        ReflectionTestUtils.setField(
                processor,
                "batchSize",
                1
        );

        ReflectionTestUtils.setField(
                processor,
                "maxAttempts",
                3
        );

        ReflectionTestUtils.setField(
                processor,
                "lockSeconds",
                120
        );
    }

    @Test
    void successfulDeliveryShouldMarkJobSent() {

        NotificationOutbox job = createJob(1);

        mockClaim(job);

        when(deliveryService.deliver(any()))
                .thenReturn(true);

        when(jdbcTemplate.update(
                contains("status = 'SENT'"),
                any(),
                any()
        )).thenReturn(1);

        processor.processPendingNotifications();

        verify(deliveryService).deliver(any());

        verify(jdbcTemplate).update(
                contains("status = 'SENT'"),
                eq(job.getId()),
                eq(job.getLockToken())
        );
    }

    @Test
    void failedDeliveryShouldScheduleRetry() {

        NotificationOutbox job = createJob(1);

        mockClaim(job);

        when(deliveryService.deliver(any()))
                .thenThrow(new RuntimeException("SMTP unavailable"));

        processor.processPendingNotifications();

        verify(jdbcTemplate).update(
                contains("next_attempt_at"),
                eq("PENDING"),
                anyLong(),
                contains("SMTP unavailable"),
                eq("PENDING"),
                eq(job.getId()),
                eq(job.getLockToken())
        );
    }

    @Test
    void exhaustedAttemptsShouldMarkJobDead() {

        NotificationOutbox job = createJob(3);

        mockClaim(job);

        when(deliveryService.deliver(any()))
                .thenThrow(new RuntimeException("Delivery failed"));

        processor.processPendingNotifications();

        verify(jdbcTemplate).update(
                contains("next_attempt_at"),
                eq("DEAD"),
                anyLong(),
                contains("Delivery failed"),
                eq("DEAD"),
                eq(job.getId()),
                eq(job.getLockToken())
        );
    }

    @Test
    void skippedDeliveryShouldMarkJobSkipped() {

        NotificationOutbox job = createJob(1);

        mockClaim(job);

        when(deliveryService.deliver(any()))
                .thenReturn(false);

        processor.processPendingNotifications();

        verify(jdbcTemplate).update(
                contains("status = 'SKIPPED'"),
                eq(job.getId()),
                eq(job.getLockToken())
        );
    }

    private NotificationOutbox createJob(int attempts) {

        return NotificationOutbox.builder()
                .id(100L)
                .notificationId(500L)
                .channel("EMAIL")
                .recipientAddress("student@example.com")
                .status("PROCESSING")
                .attempts(attempts)
                .lockToken("test-lock-token")
                .nextAttemptAt(Instant.now())
                .createdAt(Instant.now())
                .build();
    }

    private void mockClaim(NotificationOutbox job) {

        when(jdbcTemplate.query(
                anyString(),
                any(org.springframework.jdbc.core.RowMapper.class),
                any(Object[].class)
        )).thenAnswer(invocation -> {

            org.springframework.jdbc.core.RowMapper<NotificationOutbox> mapper =
                    invocation.getArgument(1);

            ResultSet resultSet = mock(ResultSet.class);

            when(resultSet.getLong("id"))
                    .thenReturn(job.getId());

            when(resultSet.getLong("notification_id"))
                    .thenReturn(job.getNotificationId());

            when(resultSet.getString("channel"))
                    .thenReturn(job.getChannel());

            when(resultSet.getString("recipient_address"))
                    .thenReturn(job.getRecipientAddress());

            when(resultSet.getString("status"))
                    .thenReturn(job.getStatus());

            when(resultSet.getInt("attempts"))
                    .thenReturn(job.getAttempts());

            when(resultSet.getString("lock_token"))
                    .thenReturn(job.getLockToken());

            when(resultSet.getTimestamp("next_attempt_at"))
                    .thenReturn(Timestamp.from(job.getNextAttemptAt()));

            when(resultSet.getTimestamp("created_at"))
                    .thenReturn(Timestamp.from(job.getCreatedAt()));

            return List.of(mapper.mapRow(resultSet, 0));
        });
    }
}