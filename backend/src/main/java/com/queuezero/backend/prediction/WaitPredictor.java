package com.queuezero.backend.prediction;

import java.util.List;

/**
 * Anything that can predict waiting times. The statistical baseline implements it today;
 * a machine-learning model can implement it later without changing the API.
 */
public interface WaitPredictor {

    ModelInfo model();

    List<SlotPrediction> predict(long locationId, List<java.time.ZonedDateTime> targets);
}
