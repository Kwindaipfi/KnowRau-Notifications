package org.BrainWaze.notification.service;

import lombok.RequiredArgsConstructor;

import org.BrainWaze.notification.dto.CreateNotificationRequest;
import org.BrainWaze.notification.dto.NotificationResponse;
import org.BrainWaze.notification.dto.NotificationUnreadCountChangedEvent;

import org.BrainWaze.notification.entity.Notification;
import org.BrainWaze.notification.entity.NotificationOutbox;

import org.BrainWaze.notification.repository.NotificationOutboxRepository;
import org.BrainWaze.notification.repository.NotificationRepository;

import org.springframework.context.ApplicationEventPublisher;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository repository;

    private final NotificationOutboxRepository outboxRepository;

    private final NotificationIdempotencyLock idempotencyLock;

    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public NotificationResponse create(CreateNotificationRequest request) {

        validateIdempotencyKey(request);

        // Prevent concurrent creation of the same notification.
        idempotencyLock.lock(request);

        var existing = repository
                .findByRecipientUserIdAndTypeAndReferenceTypeAndReferenceId(
                        request.recipientUserId(),
                        request.type(),
                        request.referenceType(),
                        request.referenceId()
                );

        if (existing.isPresent()) {

            Notification existingNotification = existing.get();
            // Ensure any newly available delivery channels are created.
            createOutboxJobs(existingNotification, request);
            return NotificationResponse.from(existingNotification);
        }

        Notification notification = Notification.builder()
                .recipientUserId(request.recipientUserId())
                .recipientRole(request.recipientRole())
                .type(request.type())
                .title(request.title())
                .message(request.message())
                .referenceId(request.referenceId())
                .referenceType(request.referenceType())
                .link(request.link())
                .read(false)
                .createdAt(Instant.now())
                .build();

        Notification saved = repository.saveAndFlush(notification);

        createOutboxJobs(saved, request);

        eventPublisher.publishEvent(new NotificationUnreadCountChangedEvent(saved.getRecipientUserId()));

        return NotificationResponse.from(saved);
    }

    private void validateIdempotencyKey(
            CreateNotificationRequest request
    ) {

        if (!StringUtils.hasText(request.referenceType())
                || !StringUtils.hasText(request.referenceId())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "referenceType and referenceId are required for idempotent notifications"
            );
        }
    }

    private void createOutboxJobs(
            Notification notification,
            CreateNotificationRequest request
    ) {

        createOutboxJob(
                notification.getId(),
                "WEBSOCKET",
                null
        );

        if (StringUtils.hasText(request.recipientEmail())) {

            createOutboxJob(
                    notification.getId(),
                    "EMAIL",
                    request.recipientEmail()
            );
        }

        if (StringUtils.hasText(request.recipientPhone())) {

            createOutboxJob(
                    notification.getId(),
                    "SMS",
                    request.recipientPhone()
            );
        }
    }

    private void createOutboxJob(
            Long notificationId,
            String channel,
            String recipientAddress
    ) {

        if (outboxRepository.existsByNotificationIdAndChannel(
                notificationId,
                channel
        )) {
            return;
        }

        NotificationOutbox job = NotificationOutbox.builder()
                .notificationId(notificationId)
                .channel(channel)
                .recipientAddress(recipientAddress)
                .status("PENDING")
                .attempts(0)
                .nextAttemptAt(Instant.now())
                .createdAt(Instant.now())
                .build();

        outboxRepository.save(job);
    }

    @Transactional(readOnly = true)
    public Page<NotificationResponse> list(
            Long userId,
            boolean unreadOnly,
            int page,
            int size
    ) {

        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                clampSize(size),
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        Page<Notification> notifications = unreadOnly
                ? repository.findByRecipientUserIdAndReadFalseOrderByCreatedAtDesc(
                userId,
                pageable
        )
                : repository.findByRecipientUserIdOrderByCreatedAtDesc(
                userId,
                pageable
        );

        return notifications.map(NotificationResponse::from);
    }

    @Transactional(readOnly = true)
    public long unreadCount(Long userId) {

        return repository.countByRecipientUserIdAndReadFalse(userId);
    }

    @Transactional
    public NotificationResponse markRead(
            Long userId,
            Long notificationId
    ) {

        Notification notification = getOwnedNotification(
                userId,
                notificationId
        );

        if (!notification.isRead()) {

            notification.setRead(true);
            notification.setReadAt(Instant.now());

            repository.save(notification);

            publishUnreadCountChanged(userId);
        }

        return NotificationResponse.from(notification);
    }

    @Transactional
    public int markAllRead(Long userId) {

        int updated = repository.markAllRead(
                userId,
                Instant.now()
        );

        if (updated > 0) {
            publishUnreadCountChanged(userId);
        }

        return updated;
    }

    @Transactional
    public void deleteNotification(
            Long userId,
            Long notificationId
    ) {

        Notification notification = getOwnedNotification(
                userId,
                notificationId
        );

        boolean wasUnread = !notification.isRead();

        repository.delete(notification);

        if (wasUnread) {
            publishUnreadCountChanged(userId);
        }
    }

    private void publishUnreadCountChanged(Long userId) {

        eventPublisher.publishEvent(
                new NotificationUnreadCountChangedEvent(userId)
        );
    }

    private Notification getOwnedNotification(
            Long userId,
            Long notificationId
    ) {

        Notification notification = repository.findById(notificationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Notification not found"
                ));

        if (!notification.getRecipientUserId().equals(userId)) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Notification not found"
            );
        }

        return notification;
    }

    private int clampSize(int size) {

        if (size <= 0) {
            return 20;
        }

        return Math.min(size, 100);
    }
}