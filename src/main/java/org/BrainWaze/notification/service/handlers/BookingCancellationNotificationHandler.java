package org.BrainWaze.notification.service.handlers;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.BrainWaze.notification.dto.BookingCancelledEvent;
import org.BrainWaze.notification.dto.CreateNotificationRequest;
import org.BrainWaze.notification.entity.enums.NotificationType;
import org.BrainWaze.notification.entity.enums.RecipientRole;
import org.BrainWaze.notification.service.NotificationService;
import org.BrainWaze.notification.service.UserEmailResolver;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
@Slf4j
public class BookingCancellationNotificationHandler {

    private final NotificationService notificationService;
    private final UserEmailResolver userEmailResolver;

    public void handle(BookingCancelledEvent event) {

        validate(event);

        boolean studentCancelled = "STUDENT".equalsIgnoreCase(event.cancelledBy());

        String studentEmail = userEmailResolver.resolveEmail(event.studentUserId());
        String tutorEmail = userEmailResolver.resolveEmail(event.tutorUserId());

        String bookingReference = StringUtils.hasText(event.bookingReference())
                ? event.bookingReference()
                : event.bookingId().toString();

        String lessonDetails = buildLessonDetails(event);

        // Student notification.
        String studentTitle = studentCancelled
                ? "Your tutoring session has been cancelled"
                : "Your tutor has cancelled the session";

        String studentMessage = studentCancelled
                ? "You successfully cancelled your tutoring session with "
                + event.tutorName() + ". " + lessonDetails
                : "Your tutor, " + event.tutorName()
                + ", has cancelled your tutoring session. " + lessonDetails;

        // Tutor notification.
        String tutorTitle = studentCancelled
                ? "Your student has cancelled the session"
                : "Your tutoring session has been cancelled";

        String tutorMessage = studentCancelled
                ? "Your student, " + event.studentName()
                + ", has cancelled the tutoring session. " + lessonDetails
                : "You successfully cancelled your tutoring session with "
                + event.studentName() + ". " + lessonDetails;

        // Add refund information to the student's message only.
        if (event.refundAmount() != null && event.refundAmount().signum() > 0) {
            studentMessage += " Refund amount: ZAR "
                    + event.refundAmount().setScale(2, java.math.RoundingMode.HALF_UP)
                    + ". Refund status: " + event.refundStatus() + ".";
        }

        // Create student notification.
        CreateNotificationRequest studentRequest = new CreateNotificationRequest(
                event.studentUserId(),
                RecipientRole.STUDENT,
                NotificationType.SESSION_CANCELLED,
                studentTitle,
                studentMessage,
                studentEmail,
                null,
                bookingReference,
                "BOOKING",
                "/student/lessons"
        );

        notificationService.create(studentRequest);

        // Create tutor notification.
        CreateNotificationRequest tutorRequest = new CreateNotificationRequest(
                event.tutorUserId(),
                RecipientRole.TUTOR,
                NotificationType.SESSION_CANCELLED,
                tutorTitle,
                tutorMessage,
                tutorEmail,
                null,
                bookingReference,
                "BOOKING",
                "/tutor/bookings"
        );

        notificationService.create(tutorRequest);

        log.info("Cancellation notifications created for both parties. Booking ID: {}, Student: {}, Tutor: {}",
                event.bookingId(), event.studentUserId(), event.tutorUserId());
    }

    private String buildLessonDetails(BookingCancelledEvent event) {

        return "Booking reference: " + event.bookingReference()
                + ". Subject: " + (event.subject() != null ? event.subject() : "Tutoring session")
                + ". Lesson date: " + event.lessonDate().toLocalDate()
                + ". Time: " + event.startTime() + " - " + event.endTime()
                + ". Cancellation reason: "
                + (StringUtils.hasText(event.cancellationReason())
                ? event.cancellationReason()
                : "Not provided") + ".";
    }

    private void validate(BookingCancelledEvent event) {

        if (event == null || event.eventId() == null || event.bookingId() == null || event.studentUserId() == null || event.tutorUserId() == null || !StringUtils.hasText(event.cancelledBy())) {
            throw new IllegalArgumentException("Invalid booking cancellation event");
        }

        if (event.studentUserId().equals(event.tutorUserId())) {
            throw new IllegalArgumentException("Student and tutor user IDs cannot be identical");
        }
    }
}