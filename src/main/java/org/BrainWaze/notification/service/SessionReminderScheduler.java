package org.BrainWaze.notification.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class SessionReminderScheduler {

    private final SessionReminderService reminderService;

    /**
     * Check for due session reminders every 10 seconds.
     */
    @Scheduled(fixedDelayString = "${notifications.reminders.poll-ms:10000}")
    public void processDueReminders() {

        List<Long> reminderIds = reminderService.getDueReminderIds();

        for (Long reminderId : reminderIds) {
            try {reminderService.processReminder(reminderId);

            } catch (Exception exception) {
                log.error("Failed to process session reminder {}", reminderId, exception);
            }
        }
    }
}