package org.BrainWaze.notification.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.BrainWaze.notification.dto.CreateNotificationRequest;
import org.BrainWaze.notification.dto.FinalMatchConfirmedEvent;

import org.BrainWaze.notification.entity.*;

import org.BrainWaze.notification.repository.SessionReminderRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class SessionReminderService {

    private static final ZoneId ZONE = ZoneId.of("Africa/Johannesburg");
    private final SessionReminderRepository reminderRepository;
    private final NotificationService notificationService;


    /**
     * Schedule reminders after booking confirmation.
     */
    @Transactional
    public void scheduleReminders(FinalMatchConfirmedEvent event) {

        if (!"CONFIRMED".equalsIgnoreCase(event.bookingStatus())) {
            log.warn("Skipping reminders for booking {} because status is {}", event.bookingId(), event.bookingStatus());
            return;
        }

        LocalDateTime sessionStart = LocalDateTime.of(event.lessonDate(), event.startTime());
        Instant sessionStartInstant = sessionStart.atZone(ZONE).toInstant();
        Instant now = Instant.now();

        if (!sessionStartInstant.isAfter(now)) {
            log.warn("Skipping reminders for booking {} because session has already started", event.bookingId());
            return;
        }

        scheduleForParticipant(event.bookingId(), event.studentUserId(), RecipientRole.STUDENT, sessionStartInstant, now);

        scheduleForParticipant(
                event.bookingId(),
                event.tutorUserId(),
                RecipientRole.TUTOR,
                sessionStartInstant,
                now
        );

        log.info("Session reminders scheduled for booking {}", event.bookingId());
    }


    /**
     * Create the two reminders for one participant.
     */
    private void scheduleForParticipant(
            Long bookingId,
            Long userId,
            RecipientRole role,
            Instant sessionStart,
            Instant now
    ) {

        scheduleReminder(
                bookingId,
                userId,
                role,
                NotificationType.SESSION_REMINDER_1_HOUR,
                sessionStart.minusSeconds(3600),
                now
        );

        scheduleReminder(
                bookingId,
                userId,
                role,
                NotificationType.SESSION_REMINDER_15_MINUTES,
                sessionStart.minusSeconds(900),
                now
        );
    }


    /**
     * Persist a reminder if it does not already exist.
     */
    private void scheduleReminder(
            Long bookingId,
            Long userId, RecipientRole role, NotificationType type, Instant scheduledAt, Instant now) {

        // Do not send reminders whose scheduled time has passed.
        if (!scheduledAt.isAfter(now)) {

            log.info(
                    "Skipping overdue reminder {} for booking {}",
                    type,
                    bookingId
            );

            return;
        }

        var existing = reminderRepository
                .findByBookingIdAndRecipientUserIdAndReminderType(
                        bookingId,
                        userId,
                        type
                );

        if (existing.isPresent()) {

            SessionReminder reminder = existing.get();

            // Allow a previously cancelled reminder to be reactivated.
            if (reminder.getStatus() == SessionReminderStatus.CANCELLED) {

                reminder.setScheduledAt(scheduledAt);
                reminder.setStatus(SessionReminderStatus.PENDING);
                reminder.setQueuedAt(null);

                reminderRepository.save(reminder);
            }

            return;
        }

        SessionReminder reminder = SessionReminder.builder()
                .bookingId(bookingId)
                .recipientUserId(userId)
                .recipientRole(role)
                .reminderType(type)
                .scheduledAt(scheduledAt)
                .status(SessionReminderStatus.PENDING)
                .build();

        reminderRepository.save(reminder);

        log.info(
                "Scheduled {} for user {} at {}",
                type,
                userId,
                scheduledAt
        );
    }


    /**
     * Process one reminder.
     *
     * The database lock prevents multiple scheduler instances
     * from processing the same reminder simultaneously.
     */
    @Transactional
    public void processReminder(Long reminderId) {

        SessionReminder reminder = reminderRepository
                .findByIdForUpdate(reminderId)
                .orElse(null);

        if (reminder == null) {
            return;
        }

        if (reminder.getStatus() != SessionReminderStatus.PENDING) {
            return;
        }

        Instant now = Instant.now();

        if (reminder.getScheduledAt().isAfter(now)) {
            return;
        }

        boolean oneHour =
                reminder.getReminderType()
                        == NotificationType.SESSION_REMINDER_1_HOUR;

        String title = oneHour
                ? "Your lesson starts in 1 hour"
                : "Your lesson starts in 15 minutes";

        String message = oneHour
                ? "Your BrainWaze lesson starts in one hour. Get ready and make sure you are available."
                : "Your BrainWaze lesson starts in 15 minutes. Please get ready to join your session.";

        String link = reminder.getRecipientRole() == RecipientRole.STUDENT
                ? "/student/lessons"
                : "/tutor/bookings";

        CreateNotificationRequest request =
                new CreateNotificationRequest(
                        reminder.getRecipientUserId(),
                        reminder.getRecipientRole(),
                        reminder.getReminderType(),
                        title,
                        message,
                        null,
                        null,
                        reminder.getBookingId().toString(),
                        "BOOKING",
                        link
                );

        // Creates the notification and its existing outbox jobs.
        notificationService.create(request);

        reminder.setStatus(SessionReminderStatus.QUEUED);
        reminder.setQueuedAt(now);

        reminderRepository.save(reminder);

        log.info(
                "Reminder {} queued for user {} and booking {}",
                reminder.getReminderType(),
                reminder.getRecipientUserId(),
                reminder.getBookingId()
        );
    }


    /**
     * Retrieve reminders that are due.
     */
    @Transactional(readOnly = true)
    public List<Long> getDueReminderIds() {

        return reminderRepository
                .findTop50ByStatusAndScheduledAtLessThanEqualOrderByScheduledAtAsc(
                        SessionReminderStatus.PENDING,
                        Instant.now()
                )
                .stream()
                .map(SessionReminder::getId)
                .toList();
    }
}