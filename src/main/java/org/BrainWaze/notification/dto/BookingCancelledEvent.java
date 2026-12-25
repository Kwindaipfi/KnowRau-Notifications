package org.BrainWaze.notification.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record BookingCancelledEvent(
        UUID eventId,
        Long bookingId,
        String bookingReference,
        Long studentUserId,
        Long tutorUserId,
        String studentName,
        String tutorName,
        String cancelledBy,
        String cancellationReason,
        String subject,
        LocalDateTime lessonDate,
        String startTime,
        String endTime,
        BigDecimal cancellationPenalty,
        BigDecimal refundAmount,
        String refundStatus,
        LocalDateTime cancelledAt
) {}