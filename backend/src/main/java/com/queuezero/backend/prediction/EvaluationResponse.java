package com.queuezero.backend.prediction;

public record EvaluationResponse(
        long locationId,
        int days,
        ModelInfo model,
        String baseline,
        String method,
        PredictionEvaluator.EvaluationResult metrics,
        String dataSource,
        String disclaimer) {
}
