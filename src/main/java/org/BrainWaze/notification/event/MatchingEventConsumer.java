package org.BrainWaze.notification.event;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.BrainWaze.notification.dto.FinalMatchConfirmedEvent;
import org.BrainWaze.notification.service.MatchingNotificationHandler;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class MatchingEventConsumer {

    private final MatchingNotificationHandler notificationHandler;

    @KafkaListener(
            topics = "final-match-confirmed-notification",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void consume(FinalMatchConfirmedEvent event) {

        validateEvent(event);

        log.info(
                "Processing booking notification event. Event ID: {}, Booking ID: {}",
                event.eventId(),
                event.bookingId()
        );

        notificationHandler.handleFinalMatchConfirmed(event);

        log.info(
                "Booking notification event processed successfully. Event ID: {}",
                event.eventId()
        );
    }

    private void validateEvent(FinalMatchConfirmedEvent event) {

        if (event == null) {
            throw new InvalidNotificationEventException(
                    "Received null final match confirmation event"
            );
        }

        if (event.eventId() == null || event.eventId().isBlank()) {
            throw new InvalidNotificationEventException(
                    "Missing event ID"
            );
        }

        if (event.bookingId() == null) {
            throw new InvalidNotificationEventException(
                    "Missing booking ID"
            );
        }

        if (event.studentUserId() == null
                || event.studentUserId().isBlank()) {
            throw new InvalidNotificationEventException(
                    "Missing student user ID"
            );
        }

        if (event.tutorUserId() == null
                || event.tutorUserId().isBlank()) {
            throw new InvalidNotificationEventException(
                    "Missing tutor user ID"
            );
        }

        if (event.lessonDate() == null
                || event.startTime() == null
                || event.endTime() == null) {
            throw new InvalidNotificationEventException(
                    "Missing lesson scheduling details"
            );
        }

        if (!event.endTime().isAfter(event.startTime())) {
            throw new InvalidNotificationEventException(
                    "Lesson end time must be after start time"
            );
        }
    }
}