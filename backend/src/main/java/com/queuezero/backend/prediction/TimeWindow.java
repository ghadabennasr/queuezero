package com.queuezero.backend.prediction;

public record TimeWindow(int startHour, int endHour, String label, double typicalWaitMinutes) {
}
