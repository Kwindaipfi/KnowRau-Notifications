package org.BrainWaze.notification.event;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.BrainWaze.notification.dto.RefundStatusUpdatedEvent;
import org.BrainWaze.notification.service.handlers.RefundNotificationHandler;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class RefundStatusEventConsumer {

    private final RefundNotificationHandler refundNotificationHandler;

    @KafkaListener(
            topics = "refund.status.updated",
            groupId = "knowrau-notification-refund",
            containerFactory = "refundKafkaListenerContainerFactory"
    )
    public void consume(RefundStatusUpdatedEvent event) {

        log.info(
                "Received refund event. Booking: {}, Refund: {}, Status: {}",
                event.bookingId(),
                event.refundId(),
                event.status()
        );

        refundNotificationHandler.handle(event);
    }
}