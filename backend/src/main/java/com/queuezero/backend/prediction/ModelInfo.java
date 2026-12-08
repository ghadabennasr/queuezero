package com.queuezero.backend.prediction;

/** Identifies the model that produced a prediction, so statistical and ML models can coexist. */
public record ModelInfo(String name, String version, String description) {
}
