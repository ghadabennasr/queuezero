package com.queuezero.backend.prediction;

public record HourStatResponse(int hour, double typicalWaitMinutes, int days) {
}
