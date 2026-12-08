package org.BrainWaze.notification.event;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.BrainWaze.notification.dto.FinalMatchConfirmedEvent;
import org.BrainWaze.notification.service.SessionReminderService;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class SessionReminderEventConsumer {

    private final SessionReminderService reminderService;

    @KafkaListener(topics = "final-match-confirmed-notification", groupId = "${spring.kafka.consumer.group-id}-session-reminders",
    containerFactory = "finalMatchKafkaListenerContainerFactory")
    public void consume(FinalMatchConfirmedEvent event) {

        if (event == null) {
            throw new IllegalArgumentException("Received null booking confirmation event");
        }

        if (event.bookingId() == null || event.studentUserId() == null || event.tutorUserId() == null || event.lessonDate() == null || event.startTime() == null || event.endTime() == null) {
            throw new IllegalArgumentException("Booking confirmation event is missing required fields");
        }

        if (!event.endTime().isAfter(event.startTime())) {
            throw new IllegalArgumentException("Session end time must be after start time");
        }

        log.info("Received reminder scheduling event for booking {}", event.bookingId());
        reminderService.scheduleReminders(event);
    }
}