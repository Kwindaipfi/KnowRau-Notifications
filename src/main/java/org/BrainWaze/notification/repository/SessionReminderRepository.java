package org.BrainWaze.notification.repository;

import jakarta.persistence.LockModeType;

import org.BrainWaze.notification.entity.SessionReminder;
import org.BrainWaze.notification.entity.enums.NotificationType;
import org.BrainWaze.notification.entity.enums.SessionReminderStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface SessionReminderRepository extends JpaRepository<SessionReminder, Long> {

    Optional<SessionReminder> findByBookingIdAndRecipientUserIdAndReminderType(Long bookingId, Long recipientUserId, NotificationType reminderType);
    List<SessionReminder> findTop50ByStatusAndScheduledAtLessThanEqualOrderByScheduledAtAsc(SessionReminderStatus status, Instant now);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT r
            FROM SessionReminder r
            WHERE r.id = :id
            """)
    Optional<SessionReminder> findByIdForUpdate(@Param("id") Long id);
}