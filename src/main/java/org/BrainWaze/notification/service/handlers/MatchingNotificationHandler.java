package org.BrainWaze.notification.service.handlers;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.BrainWaze.notification.dto.CreateNotificationRequest;
import org.BrainWaze.notification.dto.FinalMatchConfirmedEvent;
import org.BrainWaze.notification.entity.enums.NotificationType;
import org.BrainWaze.notification.entity.enums.RecipientRole;

import org.BrainWaze.notification.service.NotificationService;
import org.BrainWaze.notification.service.UserEmailResolver;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class MatchingNotificationHandler {

    private final NotificationService notificationService;
    private final UserEmailResolver userEmailResolver;

    public void handleFinalMatchConfirmed(
            FinalMatchConfirmedEvent event
    ) {

        log.info(
                "Processing final-match event {} for booking {}",
                event.eventId(),
                event.bookingId()
        );

        // Resolve both recipients before creating notifications.
        String studentEmail = userEmailResolver.resolveEmail(event.studentUserId());
        String tutorEmail = userEmailResolver.resolveEmail(event.tutorUserId());

        String lessonDetails = String.format(
                "%s lesson on %s, from %s to %s.",
                event.subject(),
                event.lessonDate(),
                event.startTime(),
                event.endTime()
        );

        // Student notification
        CreateNotificationRequest studentNotification =
                new CreateNotificationRequest(
                        event.studentUserId(),
                        RecipientRole.STUDENT,
                        NotificationType.SESSION_BOOKED,
                        "Your tutor has been confirmed",
                        "Your tutor has been selected and your booking is confirmed. "
                                + lessonDetails,
                        studentEmail,
                        null,
                        event.bookingId().toString(),
                        "BOOKING",
                        "/student/lessons"
                );

        notificationService.create(studentNotification);

        // Tutor notification
        CreateNotificationRequest tutorNotification =
                new CreateNotificationRequest(
                        event.tutorUserId(),
                        RecipientRole.TUTOR,
                        NotificationType.SESSION_BOOKED,
                        "You have a confirmed lesson",
                        "A student has selected your offer. Your booking is confirmed. "
                                + lessonDetails,
                        tutorEmail,
                        null,
                        event.bookingId().toString(),
                        "BOOKING", "/tutor/bookings"
                );

        notificationService.create(tutorNotification);

        log.info(
                "Successfully created booking notifications for booking {}. "
                        + "Student and tutor email addresses resolved.",
                event.bookingId()
        );
    }
}