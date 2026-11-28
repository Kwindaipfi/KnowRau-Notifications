package org.BrainWaze.notification.service;

import lombok.RequiredArgsConstructor;
import org.BrainWaze.notification.repository.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationUnreadCountQueryService {

    private final NotificationRepository repository;

    @Transactional(
            readOnly = true,
            propagation = Propagation.REQUIRES_NEW
    )
    public long getUnreadCount(String userId) {

        return repository.countByRecipientUserIdAndReadFalse(userId);
    }
}