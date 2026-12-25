package com.queuezero.backend.alert;

import java.time.OffsetDateTime;

/** An alert that fired. The location is null if the office was deleted since. */
public record NotificationResponse(long id, Long locationId, String title, String body, OffsetDateTime createdAt) {
}
