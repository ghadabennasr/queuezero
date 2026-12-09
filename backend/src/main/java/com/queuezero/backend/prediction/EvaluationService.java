package com.queuezero.backend.prediction;

import com.queuezero.backend.queue.QueueRepository;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class EvaluationService {

    private static final String BASELINE = "naive-same-slot-last-week";
    private static final String METHOD = "For each half hour of the last N complete days, the model predicts "
            + "from earlier days only; the prediction is compared with the average wait that actually "
            + "happened in the simulation. The baseline simply repeats the same slot from one week earlier.";
    private static final String DISCLAIMER = "Accuracy measured on SIMULATED data only. It shows how well the "
            + "model follows the simulator, not how it would perform in a real office.";

    private final WaitPredictor predictor;
    private final PredictionRepository predictionRepository;
    private final QueueRepository queueRepository;
    private final ZoneId zone;
    private final int historyDays;

    public EvaluationService(WaitPredictor predictor,
                             PredictionRepository predictionRepository,
                             QueueRepository queueRepository,
                             @Value("${queuezero.simulation.zone:Africa/Tunis}") String zoneId,
                             @Value("${queuezero.prediction.history-days:28}") int historyDays) {
        this.predictor = predictor;
        this.predictionRepository = predictionRepository;
        this.queueRepository = queueRepository;
        this.zone = ZoneId.of(zoneId);
        this.historyDays = historyDays;
    }

    public EvaluationResponse evaluate(long locationId, int days) {
        if (days < 1 || days > 14) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "days must be between 1 and 14");
        }
        if (!queueRepository.locationExists(locationId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Location not found");
        }
        ZonedDateTime now = ZonedDateTime.now(zone);
        OffsetDateTime since = OffsetDateTime.now(ZoneOffset.UTC).minusDays(historyDays);
        List<HistoricalObservation> history =
                predictionRepository.observations(locationId, since, zone.getId());
        PredictionEvaluator.EvaluationResult metrics =
                PredictionEvaluator.evaluate(history, now.toLocalDate(), days);
        return new EvaluationResponse(locationId, days, predictor.model(), BASELINE, METHOD,
                metrics, "SIMULATED", DISCLAIMER);
    }
}
