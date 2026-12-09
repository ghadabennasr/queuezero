package com.queuezero.backend.prediction;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Backtest of the statistical predictor: for each recent day and half hour, predict from earlier
 * days only, then compare with what was actually observed. Pure maths, no database.
 */
public final class PredictionEvaluator {

    /** All numbers are in minutes, except coverage, relativeMae and improvement (fractions). */
    public record EvaluationResult(
            int slots,
            Double mae,
            Double rmse,
            Double bias,
            Double relativeMae,
            Double coverage,
            Double meanActual,
            Double baselineMae,
            Double baselineRmse,
            Double improvementOverBaseline) {

        static EvaluationResult empty() {
            return new EvaluationResult(0, null, null, null, null, null, null, null, null, null);
        }
    }

    private PredictionEvaluator() {
    }

    /**
     * Evaluates slots of the days [today - days, today). Only slots where both the model and the
     * naive baseline (same slot one week earlier) can answer are counted, so the comparison is fair.
     */
    public static EvaluationResult evaluate(List<HistoricalObservation> history, LocalDate today, int days) {
        Map<String, Double> byDayAndBucket = new HashMap<>();
        for (HistoricalObservation o : history) {
            byDayAndBucket.put(key(o.day(), o.bucket()), o.avgWait());
        }

        LocalDate firstDay = today.minusDays(days);
        int n = 0;
        int inside = 0;
        double absSum = 0.0;
        double sqSum = 0.0;
        double errSum = 0.0;
        double actualSum = 0.0;
        double baseAbsSum = 0.0;
        double baseSqSum = 0.0;

        for (HistoricalObservation actual : history) {
            LocalDate day = actual.day();
            if (!day.isBefore(today) || day.isBefore(firstDay)) {
                continue;
            }
            Optional<HistoricalStatistics.Estimate> estimate =
                    HistoricalStatistics.estimate(history, day, actual.weekday(), actual.bucket());
            Double naive = byDayAndBucket.get(key(day.minusDays(7), actual.bucket()));
            if (estimate.isEmpty() || naive == null) {
                continue;
            }
            HistoricalStatistics.Estimate e = estimate.get();
            double error = e.median() - actual.avgWait();
            double baseError = naive - actual.avgWait();

            n++;
            absSum += Math.abs(error);
            sqSum += error * error;
            errSum += error;
            actualSum += actual.avgWait();
            baseAbsSum += Math.abs(baseError);
            baseSqSum += baseError * baseError;
            if (actual.avgWait() >= e.low() && actual.avgWait() <= e.high()) {
                inside++;
            }
        }

        if (n == 0) {
            return EvaluationResult.empty();
        }
        double mae = absSum / n;
        double baseMae = baseAbsSum / n;
        double meanActual = actualSum / n;
        Double relative = meanActual > 0.0 ? mae / meanActual : null;
        Double improvement = baseMae > 0.0 ? (baseMae - mae) / baseMae : null;
        return new EvaluationResult(
                n,
                round2(mae),
                round2(Math.sqrt(sqSum / n)),
                round2(errSum / n),
                relative == null ? null : round2(relative),
                round2((double) inside / n),
                round2(meanActual),
                round2(baseMae),
                round2(Math.sqrt(baseSqSum / n)),
                improvement == null ? null : round2(improvement));
    }

    private static String key(LocalDate day, int bucket) {
        return day + "#" + bucket;
    }

    private static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
