package org.BrainWaze.notification.entity;

public enum NotificationType {

    // Matching
    REQUEST_SELECTED,
    OFFER_RECEIVED,
    OFFER_ACCEPTED,
    OFFER_DECLINED,

    // Sessions
    // Sessions
    SESSION_BOOKED,
    SESSION_RESCHEDULED,
    SESSION_CANCELLED,
    SESSION_REMINDER,
    SESSION_REMINDER_24_HOURS,
    SESSION_REMINDER_1_HOUR,
    SESSION_REMINDER_15_MINUTES,
    SESSION_COMPLETED,

    // Payments
    PAYMENT_SUCCESSFUL,
    PAYMENT_FAILED,
    PAYMENT_REFUNDED,

    // Communication
    MESSAGE_RECEIVED,

    // Reviews
    REVIEW_RECEIVED,

    // Announcements
    ANNOUNCEMENT,

    // Account
    ACCOUNT_UPDATE,
    SYSTEM
}