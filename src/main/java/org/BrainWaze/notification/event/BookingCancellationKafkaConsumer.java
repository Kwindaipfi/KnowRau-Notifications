package org.BrainWaze.notification.event;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.BrainWaze.notification.dto.BookingCancelledEvent;
import org.BrainWaze.notification.service.handlers.BookingCancellationNotificationHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class BookingCancellationKafkaConsumer {

    private final BookingCancellationNotificationHandler notificationHandler;

    @KafkaListener(topics = "booking.cancelled", groupId = "knowrau-notification-cancellation", containerFactory = "bookingCancellationKafkaListenerContainerFactory")
    public void consume(BookingCancelledEvent event) {

        validateEvent(event);

        log.debug("Processing booking cancellation event. Event ID: {}, Booking ID: {}, Cancelled By: {}", event.eventId(), event.bookingId(), event.cancelledBy());
        notificationHandler.handle(event);

        log.info("Booking cancellation event processed successfully. Event ID: {}", event.eventId());
    }

    private void validateEvent(BookingCancelledEvent event) {

        if (event == null) throw new IllegalArgumentException("Cancellation event is null");
        if (event.eventId() == null) throw new IllegalArgumentException("Missing event ID");
        if (event.bookingId() == null) throw new IllegalArgumentException("Missing booking ID");
        if (event.studentUserId() == null) throw new IllegalArgumentException("Missing student user ID");
        if (event.tutorUserId() == null) throw new IllegalArgumentException("Missing tutor user ID");

        if (event.cancelledBy() == null || (!event.cancelledBy().equalsIgnoreCase("STUDENT") && !event.cancelledBy().equalsIgnoreCase("TUTOR"))) {
            throw new IllegalArgumentException("Invalid cancellation actor");
        }
        if (event.lessonDate() == null || event.startTime() == null || event.endTime() == null) {
            throw new IllegalArgumentException("Missing lesson scheduling information");
        }

        if (event.cancelledAt() == null) throw new IllegalArgumentException("Missing cancellation timestamp");
    }
}