package com.queuezero.backend.prediction;

import java.time.ZonedDateTime;

/** A model's answer for one future time slot. "available = false" means not enough history. */
public record SlotPrediction(
        ZonedDateTime target,
        boolean available,
        double minutes,
        double low,
        double high,
        Confidence confidence,
        int daysUsed) {

    static SlotPrediction unavailable(ZonedDateTime target) {
        return new SlotPrediction(target, false, 0.0, 0.0, 0.0, Confidence.LOW, 0);
    }
}
