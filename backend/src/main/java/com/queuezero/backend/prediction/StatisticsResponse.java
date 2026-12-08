package com.queuezero.backend.prediction;

import java.util.List;

/** Typical waiting times per hour for one weekday, with the busiest and quietest hours. */
public record StatisticsResponse(
        long locationId,
        int weekday,
        String weekdayName,
        int daysOfData,
        List<HourStatResponse> hourly,
        List<TimeWindow> peakHours,
        List<TimeWindow> bestTimes,
        String note,
        ModelInfo model,
        String dataSource,
        String disclaimer) {
}
