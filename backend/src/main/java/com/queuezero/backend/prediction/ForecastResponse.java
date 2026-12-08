package com.queuezero.backend.prediction;

import java.time.OffsetDateTime;
import java.util.List;

public record ForecastResponse(
        long locationId,
        OffsetDateTime generatedAt,
        int hours,
        int stepMinutes,
        ModelInfo model,
        String dataSource,
        String disclaimer,
        List<ForecastSlot> slots) {
}
