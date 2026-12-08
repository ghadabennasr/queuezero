package com.queuezero.backend.prediction;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Baseline model: the median of comparable past days (same weekday, same half hour).
 * Simple on purpose, so that smarter models have something honest to be compared against.
 */
@Component
public class StatisticalWaitPredictor implements WaitPredictor {

    private static final ModelInfo MODEL = new ModelInfo(
            "statistical-baseline",
            "v1",
            "Median of comparable past days (same weekday and half hour); "
                    + "the range covers the middle half of those days.");

    private final PredictionRepository repository;
    private final ZoneId zone;
    private final int historyDays;

    public StatisticalWaitPredictor(PredictionRepository repository,
                                    @Value("${queuezero.simulation.zone:Africa/Tunis}") String zoneId,
                                    @Value("${queuezero.prediction.history-days:28}") int historyDays) {
        this.repository = repository;
        this.zone = ZoneId.of(zoneId);
        this.historyDays = historyDays;
    }

    @Override
    public ModelInfo model() {
        return MODEL;
    }

    @Override
    public List<SlotPrediction> predict(long locationId, List<ZonedDateTime> targets) {
        OffsetDateTime since = OffsetDateTime.now(ZoneOffset.UTC).minusDays(historyDays);
        List<HistoricalObservation> history = repository.observations(locationId, since, zone.getId());
        List<SlotPrediction> result = new ArrayList<>();
        for (ZonedDateTime target : targets) {
            result.add(predictOne(history, target));
        }
        return result;
    }

    private SlotPrediction predictOne(List<HistoricalObservation> history, ZonedDateTime target) {
        ZonedDateTime local = target.withZoneSameInstant(zone);
        int weekday = local.getDayOfWeek().getValue() - 1;
        int bucket = (local.getHour() * 60 + local.getMinute()) / 30;
        Optional<HistoricalStatistics.Estimate> estimate =
                HistoricalStatistics.estimate(history, local.toLocalDate(), weekday, bucket);
        if (estimate.isEmpty()) {
            return SlotPrediction.unavailable(target);
        }
        HistoricalStatistics.Estimate e = estimate.get();
        return new SlotPrediction(target, true, e.median(), e.low(), e.high(),
                HistoricalStatistics.confidence(e), e.days());
    }
}
