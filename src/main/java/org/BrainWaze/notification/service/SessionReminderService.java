package org.BrainWaze.notification.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.BrainWaze.notification.dto.CreateNotificationRequest;
import org.BrainWaze.notification.dto.FinalMatchConfirmedEvent;
import org.BrainWaze.notification.entity.*;
import org.BrainWaze.notification.entity.enums.NotificationType;
import org.BrainWaze.notification.entity.enums.RecipientRole;
import org.BrainWaze.notification.entity.enums.SessionReminderStatus;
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
    private final UserEmailResolver userEmailResolver;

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

        String meetingUrl = event.meetingUrl();

        scheduleForParticipant(event.bookingId(), event.studentUserId(), RecipientRole.STUDENT, sessionStartInstant, meetingUrl, now);
        scheduleForParticipant(event.bookingId(), event.tutorUserId(), RecipientRole.TUTOR, sessionStartInstant, meetingUrl, now);

        scheduleReminder(event.bookingId(), event.studentUserId(), RecipientRole.STUDENT, NotificationType.SESSION_REMINDER, sessionStartInstant, meetingUrl, now);

        log.info("Session reminders scheduled for booking {}", event.bookingId());
    }

    private void scheduleForParticipant(Long bookingId, Long userId, RecipientRole role, Instant sessionStart, String meetingUrl, Instant now) {
        scheduleReminder(bookingId, userId, role, NotificationType.SESSION_REMINDER_24_HOURS, sessionStart.minusSeconds(86400), meetingUrl, now);
        scheduleReminder(bookingId, userId, role, NotificationType.SESSION_REMINDER_1_HOUR, sessionStart.minusSeconds(3600), meetingUrl, now);
        scheduleReminder(bookingId, userId, role, NotificationType.SESSION_REMINDER_15_MINUTES, sessionStart.minusSeconds(900), meetingUrl, now);
    }

    private void scheduleReminder(Long bookingId, Long userId, RecipientRole role, NotificationType type, Instant scheduledAt, String meetingUrl, Instant now) {
        if (!scheduledAt.isAfter(now)) {
            log.info("Skipping overdue reminder {} for booking {}", type, bookingId);
            return;
        }

        var existing = reminderRepository.findByBookingIdAndRecipientUserIdAndReminderType(bookingId, userId, type);

        if (existing.isPresent()) {
            SessionReminder reminder = existing.get();

            if (reminder.getStatus() == SessionReminderStatus.CANCELLED || reminder.getStatus() == SessionReminderStatus.PENDING) {
                reminder.setScheduledAt(scheduledAt);
                reminder.setMeetingUrl(meetingUrl);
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
                .meetingUrl(meetingUrl)
                .status(SessionReminderStatus.PENDING)
                .build();

        reminderRepository.save(reminder);
        log.info("Scheduled {} for user {} at {}", type, userId, scheduledAt);
    }

    @Transactional
    public void processReminder(Long reminderId) {
        SessionReminder reminder = reminderRepository.findByIdForUpdate(reminderId).orElse(null);

        if (reminder == null || reminder.getStatus() != SessionReminderStatus.PENDING) {
            return;
        }

        Instant now = Instant.now();

        if (reminder.getScheduledAt().isAfter(now)) {
            return;
        }

        String title;
        String message;

        switch (reminder.getReminderType()) {
            case SESSION_REMINDER_24_HOURS -> {
                title = "Your lesson starts tomorrow";
                message = "Your BrainWaze tutoring session starts in 24 hours. Make sure you are prepared.";
            }
            case SESSION_REMINDER_1_HOUR -> {
                title = "Your lesson starts in 1 hour";
                message = "Your BrainWaze lesson starts in one hour. Get ready and make sure you are available.";
            }
            case SESSION_REMINDER_15_MINUTES -> {
                title = "Your lesson starts in 15 minutes";
                message = "Your BrainWaze lesson starts in 15 minutes. Please get ready to join your session.";
            }
            case SESSION_REMINDER -> {
                title = "Your tutoring session is starting now!";
                message = "Your BrainWaze lesson is starting now. Click below to enter your virtual classroom.";
            }
            default -> {
                log.warn("Unsupported reminder type {} for reminder {}", reminder.getReminderType(), reminderId);
                return;
            }
        }

        String link;

        if (reminder.getReminderType() == NotificationType.SESSION_REMINDER && reminder.getRecipientRole() == RecipientRole.STUDENT) {
            if (reminder.getMeetingUrl() == null || reminder.getMeetingUrl().isBlank()) {
                log.error("Meeting URL missing for session-start reminder {} and booking {}", reminderId, reminder.getBookingId());
                link = "/student/lessons";
            } else {
                link = reminder.getMeetingUrl();
            }
        } else {
            link = reminder.getRecipientRole() == RecipientRole.STUDENT ? "/student/lessons" : "/tutor/bookings";
        }

        String recipientEmail = userEmailResolver.resolveEmail(reminder.getRecipientUserId());

        CreateNotificationRequest request = new CreateNotificationRequest(
                reminder.getRecipientUserId(),
                reminder.getRecipientRole(),
                reminder.getReminderType(),
                title,
                message,
                recipientEmail,
                null,
                reminder.getBookingId().toString(),
                "BOOKING",
                link
        );

        notificationService.create(request);

        reminder.setStatus(SessionReminderStatus.QUEUED);
        reminder.setQueuedAt(now);
        reminderRepository.save(reminder);

        log.info("Reminder {} queued for user {} with email {} and booking {}", reminder.getReminderType(), reminder.getRecipientUserId(), recipientEmail, reminder.getBookingId());
    }

    @Transactional(readOnly = true)
    public List<Long> getDueReminderIds() {
        return reminderRepository.findTop50ByStatusAndScheduledAtLessThanEqualOrderByScheduledAtAsc(SessionReminderStatus.PENDING, Instant.now())
                .stream()
                .map(SessionReminder::getId)
                .toList();
    }
}