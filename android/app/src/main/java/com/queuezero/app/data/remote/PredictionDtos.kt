package com.queuezero.app.data.remote

import kotlinx.serialization.Serializable

// Waiting times are null when the office is closed or there is not enough history yet.

/** The current wait next to what is usual for this weekday and time. */
@Serializable
data class PredictionDto(
    val open: Boolean,
    val currentWaitMinutes: Double? = null,
    val typicalWaitMinutes: Double? = null,
    val typicalLowMinutes: Double? = null,
    val typicalHighMinutes: Double? = null,
    val comparison: String
)

@Serializable
data class ForecastSlotDto(
    val time: String,
    val open: Boolean,
    val predictedWaitMinutes: Double? = null,
    val lowMinutes: Double? = null,
    val highMinutes: Double? = null,
    val confidence: String? = null
)

@Serializable
data class ForecastDto(
    val generatedAt: String,
    val disclaimer: String,
    val slots: List<ForecastSlotDto>
)

@Serializable
data class TimeWindowDto(
    val label: String,
    val typicalWaitMinutes: Double
)

/** Usual waits for one weekday (0 = Monday). */
@Serializable
data class StatisticsDto(
    val weekday: Int,
    val peakHours: List<TimeWindowDto>,
    val bestTimes: List<TimeWindowDto>,
    val note: String
)
