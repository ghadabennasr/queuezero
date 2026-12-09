package com.queuezero.backend.prediction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class HistoricalStatisticsTest {

    // 2026-12-07 is a Monday, so weekday index 0.
    private static final LocalDate TARGET = LocalDate.of(2026, 12, 7);

    private static HistoricalObservation monday(LocalDate day, int bucket, double wait) {
        return new HistoricalObservation(day, 0, bucket, wait);
    }

    @Test
    void percentileInterpolatesBetweenNeighbours() {
        double[] sorted = {1, 2, 3, 4};
        assertEquals(2.5, HistoricalStatistics.percentile(sorted, 0.5), 1e-9);
        assertEquals(1.75, HistoricalStatistics.percentile(sorted, 0.25), 1e-9);
        assertEquals(7.0, HistoricalStatistics.percentile(new double[]{7}, 0.9), 1e-9);
    }

    @Test
    void estimateUsesOnlyEarlierDays() {
        List<HistoricalObservation> history = List.of(
                monday(TARGET.minusDays(7), 20, 10),
                monday(TARGET.minusDays(14), 20, 20),
                monday(TARGET, 20, 100),            // the target day itself must be ignored
                monday(TARGET.plusDays(7), 20, 999) // the future must be ignored
        );
        Optional<HistoricalStatistics.Estimate> estimate =
                HistoricalStatistics.estimate(history, TARGET, 0, 20);
        assertTrue(estimate.isPresent());
        assertEquals(15.0, estimate.get().median(), 1e-9);
        assertEquals(2, estimate.get().days());
        assertFalse(estimate.get().widened());
    }

    @Test
    void estimateNeedsAtLeastTwoDays() {
        List<HistoricalObservation> history = List.of(monday(TARGET.minusDays(7), 20, 10));
        assertTrue(HistoricalStatistics.estimate(history, TARGET, 0, 20).isEmpty());
    }

    @Test
    void otherWeekdaysDoNotCount() {
        List<HistoricalObservation> history = List.of(
                monday(TARGET.minusDays(7), 20, 10),
                new HistoricalObservation(TARGET.minusDays(6), 1, 20, 50),
                new HistoricalObservation(TARGET.minusDays(5), 2, 20, 50));
        assertTrue(HistoricalStatistics.estimate(history, TARGET, 0, 20).isEmpty());
    }

    @Test
    void estimateWidensToNeighbouringHalfHoursWhenNeeded() {
        List<HistoricalObservation> history = List.of(
                monday(TARGET.minusDays(7), 20, 10),
                monday(TARGET.minusDays(14), 21, 20));
        Optional<HistoricalStatistics.Estimate> estimate =
                HistoricalStatistics.estimate(history, TARGET, 0, 20);
        assertTrue(estimate.isPresent());
        assertTrue(estimate.get().widened());
        assertEquals(Confidence.LOW, HistoricalStatistics.confidence(estimate.get()));
    }

    @Test
    void confidenceDependsOnDaysSpreadAndWidening() {
        assertEquals(Confidence.HIGH,
                HistoricalStatistics.confidence(new HistoricalStatistics.Estimate(10, 8, 12, 4, false)));
        assertEquals(Confidence.MEDIUM,
                HistoricalStatistics.confidence(new HistoricalStatistics.Estimate(10, 8, 12, 3, false)));
        assertEquals(Confidence.MEDIUM,
                HistoricalStatistics.confidence(new HistoricalStatistics.Estimate(10, 0, 40, 4, false)));
        assertEquals(Confidence.LOW,
                HistoricalStatistics.confidence(new HistoricalStatistics.Estimate(10, 8, 12, 4, true)));
    }
}
