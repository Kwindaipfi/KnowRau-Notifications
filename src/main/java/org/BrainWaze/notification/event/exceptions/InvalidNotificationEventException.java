package org.BrainWaze.notification.event.exceptions;

public class InvalidNotificationEventException
        extends RuntimeException {

    public InvalidNotificationEventException(String message) {
        super(message);
    }
}