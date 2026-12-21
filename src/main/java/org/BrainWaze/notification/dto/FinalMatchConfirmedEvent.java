package org.BrainWaze.notification.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;

public record FinalMatchConfirmedEvent(
        String eventId,
        Long bookingId,
        Long requestId,
        Long studentUserId,
        Long tutorUserId,
        String subject,
        LocalDate lessonDate,
        LocalTime startTime,
        LocalTime endTime,
        String bookingStatus,
        String meetingUrl,
        LocalDateTime occurredAt
) {
}