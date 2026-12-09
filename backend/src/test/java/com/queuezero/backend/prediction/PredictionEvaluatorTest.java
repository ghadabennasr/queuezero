package com.queuezero.backend.prediction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class PredictionEvaluatorTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 8);
    private static final int BUCKET = 20; // 10:00-10:30

    private static HistoricalObservation obs(LocalDate day, double wait) {
        return new HistoricalObservation(day, day.getDayOfWeek().getValue() - 1, BUCKET, wait);
    }

    @Test
    void aPerfectlyRepeatingHistoryIsPredictedWithoutError() {
        List<HistoricalObservation> history = new ArrayList<>();
        for (int back = 1; back <= 42; back++) {
            LocalDate day = TODAY.minusDays(back);
            history.add(obs(day, 5 + day.getDayOfWeek().getValue()));
        }
        PredictionEvaluator.EvaluationResult result = PredictionEvaluator.evaluate(history, TODAY, 7);
        assertEquals(7, result.slots());
        assertEquals(0.0, result.mae(), 1e-9);
        assertEquals(0.0, result.rmse(), 1e-9);
        assertEquals(1.0, result.coverage(), 1e-9);
        assertEquals(0.0, result.baselineMae(), 1e-9);
    }

    @Test
    void theMedianOfSeveralDaysBeatsTheNaiveGuessWhenLastWeekWasUnusual() {
        LocalDate target = TODAY.minusDays(1);
        List<HistoricalObservation> history = new ArrayList<>();
        for (int back = 1; back <= 42; back++) {
            LocalDate day = TODAY.minusDays(back);
            double wait = day.equals(target.minusDays(7)) ? 40.0 : 10.0; // one unusual day
            history.add(obs(day, wait));
        }
        PredictionEvaluator.EvaluationResult result = PredictionEvaluator.evaluate(history, TODAY, 7);
        assertEquals(7, result.slots());
        assertTrue(result.mae() < result.baselineMae());
        assertEquals(1.0, result.improvementOverBaseline(), 1e-9);
    }

    @Test
    void noHistoryMeansNoMeasurement() {
        PredictionEvaluator.EvaluationResult result = PredictionEvaluator.evaluate(List.of(), TODAY, 7);
        assertEquals(0, result.slots());
        assertNull(result.mae());
    }
}
