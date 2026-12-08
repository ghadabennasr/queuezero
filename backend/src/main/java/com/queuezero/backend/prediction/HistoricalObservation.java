package com.queuezero.backend.prediction;

import java.time.LocalDate;

/**
 * Average simulated waiting time of one location during one half hour of one local day,
 * computed only from snapshots taken while the location was open.
 * weekday: Monday = 0. bucket: half hour of the day (0 = 00:00-00:30, 20 = 10:00-10:30).
 */
public record HistoricalObservation(LocalDate day, int weekday, int bucket, double avgWait) {
}
