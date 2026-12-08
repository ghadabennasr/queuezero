package com.queuezero.backend.prediction;

import java.time.OffsetDateTime;

/** basis: history, history+current, insufficient-history or closed. */
public record ForecastSlot(
        OffsetDateTime time,
        boolean open,
        Double predictedWaitMinutes,
        Double lowMinutes,
        Double highMinutes,
        String confidence,
        String basis) {
}
