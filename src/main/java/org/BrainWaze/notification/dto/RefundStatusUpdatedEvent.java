package org.BrainWaze.notification.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record RefundStatusUpdatedEvent(
        UUID eventId,
        UUID refundId,
        UUID paymentId,
        Long bookingId,
        Long studentUserId,
        BigDecimal amount,
        String currency,
        String status,
        OffsetDateTime occurredAt
) {}