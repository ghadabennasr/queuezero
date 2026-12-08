package com.queuezero.backend.prediction;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

/** Pure statistics on past observations: no database, no Spring. */
public final class HistoricalStatistics {

    /** Fewer comparable days than this means "not enough history". */
    static final int MIN_DAYS = 2;
    static final int HIGH_CONFIDENCE_DAYS = 4;

    /** Typical value and spread of comparable past days. Range = middle half of those days. */
    public record Estimate(double median, double low, double high, int days, boolean widened) {
    }

    public record HourStat(int hour, double typicalWait, int days) {
    }

    private HistoricalStatistics() {
    }

    /**
     * Estimate for a target weekday and half hour from earlier days only.
     * If that exact half hour has too few days, the neighbouring half hours are added (widened).
     */
    public static Optional<Estimate> estimate(List<HistoricalObservation> history, LocalDate targetDate,
                                              int weekday, int bucket) {
        Optional<Estimate> exact = estimateFromBuckets(history, targetDate, weekday, bucket, bucket, false);
        if (exact.isPresent()) {
            return exact;
        }
        return estimateFromBuckets(history, targetDate, weekday, bucket - 1, bucket + 1, true);
    }

    private static Optional<Estimate> estimateFromBuckets(List<HistoricalObservation> history,
                                                          LocalDate targetDate, int weekday,
                                                          int fromBucket, int toBucket, boolean widened) {
        List<Double> perDay = dailyAverages(history, o -> o.weekday() == weekday
                && o.day().isBefore(targetDate)
                && o.bucket() >= fromBucket
                && o.bucket() <= toBucket);
        if (perDay.size() < MIN_DAYS) {
            return Optional.empty();
        }
        double[] sorted = sortedArray(perDay);
        return Optional.of(new Estimate(
                percentile(sorted, 0.5), percentile(sorted, 0.25), percentile(sorted, 0.75),
                sorted.length, widened));
    }

    public static Confidence confidence(Estimate estimate) {
        if (estimate.widened() || estimate.days() < MIN_DAYS) {
            return Confidence.LOW;
        }
        double spread = estimate.high() - estimate.low();
        boolean tight = spread <= Math.max(4.0, 0.75 * estimate.median());
        if (estimate.days() >= HIGH_CONFIDENCE_DAYS && tight) {
            return Confidence.HIGH;
        }
        return Confidence.MEDIUM;
    }

    /** Typical waiting time for each hour of the given weekday (hours with enough days only). */
    public static List<HourStat> hourly(List<HistoricalObservation> history, LocalDate beforeDate, int weekday) {
        List<HourStat> result = new ArrayList<>();
        for (int hour = 0; hour < 24; hour++) {
            final int h = hour;
            List<Double> perDay = dailyAverages(history, o -> o.weekday() == weekday
                    && o.day().isBefore(beforeDate)
                    && o.bucket() / 2 == h);
            if (perDay.size() >= MIN_DAYS) {
                double[] sorted = sortedArray(perDay);
                result.add(new HourStat(hour, percentile(sorted, 0.5), sorted.length));
            }
        }
        return result;
    }

    public static int distinctDays(List<HistoricalObservation> history, LocalDate beforeDate, int weekday) {
        Set<LocalDate> days = new HashSet<>();
        for (HistoricalObservation o : history) {
            if (o.weekday() == weekday && o.day().isBefore(beforeDate)) {
                days.add(o.day());
            }
        }
        return days.size();
    }

    /** One value per day: the mean of that day's matching observations. */
    private static List<Double> dailyAverages(List<HistoricalObservation> history,
                                              Predicate<HistoricalObservation> filter) {
        Map<LocalDate, double[]> sums = new HashMap<>();
        for (HistoricalObservation o : history) {
            if (!filter.test(o)) {
                continue;
            }
            double[] acc = sums.computeIfAbsent(o.day(), d -> new double[2]);
            acc[0] += o.avgWait();
            acc[1] += 1;
        }
        List<Double> result = new ArrayList<>();
        for (double[] acc : sums.values()) {
            result.add(acc[0] / acc[1]);
        }
        return result;
    }

    private static double[] sortedArray(List<Double> values) {
        double[] array = new double[values.size()];
        for (int i = 0; i < array.length; i++) {
            array[i] = values.get(i);
        }
        java.util.Arrays.sort(array);
        return array;
    }

    /** Percentile with linear interpolation between neighbours. sorted must not be empty. */
    static double percentile(double[] sorted, double p) {
        if (sorted.length == 1) {
            return sorted[0];
        }
        double position = p * (sorted.length - 1);
        int lower = (int) Math.floor(position);
        int upper = (int) Math.ceil(position);
        double fraction = position - lower;
        return sorted[lower] + (sorted[upper] - sorted[lower]) * fraction;
    }
}
