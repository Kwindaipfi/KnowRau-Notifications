package org.BrainWaze.notification.event;

public class InvalidNotificationEventException
        extends RuntimeException {

    public InvalidNotificationEventException(String message) {
        super(message);
    }
}