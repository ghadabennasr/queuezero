package com.queuezero.backend.prediction;

import java.time.OffsetDateTime;

/**
 * "Now" view: the current wait next to what is typical for this weekday and time.
 * Nullable numbers are null when the office is closed or there is not enough history.
 * comparison: busier_than_usual, quieter_than_usual, about_usual, unknown or closed.
 */
public record PredictionResponse(
        long locationId,
        OffsetDateTime generatedAt,
        boolean open,
        Double currentWaitMinutes,
        Double typicalWaitMinutes,
        Double typicalLowMinutes,
        Double typicalHighMinutes,
        String comparison,
        String confidence,
        int daysUsed,
        String basis,
        ModelInfo model,
        String dataSource,
        String disclaimer) {
}
