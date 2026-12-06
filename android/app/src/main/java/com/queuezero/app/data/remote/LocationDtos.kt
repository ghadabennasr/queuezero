package com.queuezero.app.data.remote

import kotlinx.serialization.Serializable

@Serializable
data class CategoryDto(
    val id: Long,
    val code: String,
    val name: String,
    val icon: String? = null
)

@Serializable
data class LocationSummaryDto(
    val id: Long,
    val name: String,
    val address: String? = null,
    val governorate: String? = null,
    val latitude: Double,
    val longitude: Double,
    val categoryCode: String,
    val categoryName: String
)

@Serializable
data class OpeningHoursDto(
    val weekday: Int,
    val closed: Boolean,
    val openTime: String? = null,
    val closeTime: String? = null
)

@Serializable
data class LocationDetailDto(
    val id: Long,
    val name: String,
    val address: String? = null,
    val governorate: String? = null,
    val latitude: Double,
    val longitude: Double,
    val categoryCode: String,
    val categoryName: String,
    val openingHours: List<OpeningHoursDto> = emptyList()
)

@Serializable
data class CurrentQueueDto(
    val locationId: Long,
    val capturedAt: String,
    val peopleWaiting: Int,
    val activeCounters: Int,
    val avgServiceMinutes: Double,
    val estimatedWaitMinutes: Double,
    val open: Boolean,
    val dataSource: String,
    val disclaimer: String
)
