package com.queuezero.backend.alert;

/** An alert that has not fired yet. */
public record AlertResponse(long locationId, int maxMinutes) {
}
