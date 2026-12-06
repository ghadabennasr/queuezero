package com.queuezero.app.data.repository

import com.queuezero.app.data.AppResult
import com.queuezero.app.data.remote.CategoryDto
import com.queuezero.app.data.remote.CurrentQueueDto
import com.queuezero.app.data.remote.LocationApi
import com.queuezero.app.data.remote.LocationDetailDto
import com.queuezero.app.data.remote.LocationSummaryDto
import com.queuezero.app.data.remote.QueueHistoryDto
import com.queuezero.app.data.remote.safeApiCall
import kotlinx.serialization.json.Json

class LocationRepository(
    private val api: LocationApi,
    private val json: Json
) {

    suspend fun categories(): AppResult<List<CategoryDto>> =
        safeApiCall(json) { api.categories() }

    suspend fun locations(categoryId: Long?, query: String): AppResult<List<LocationSummaryDto>> =
        safeApiCall(json) { api.locations(categoryId, query.trim().ifEmpty { null }) }

    suspend fun location(id: Long): AppResult<LocationDetailDto> =
        safeApiCall(json) { api.location(id) }

    suspend fun currentQueue(id: Long): AppResult<CurrentQueueDto> =
        safeApiCall(json) { api.currentQueue(id) }

    suspend fun queueHistory(id: Long, hours: Int, bucketMinutes: Int): AppResult<QueueHistoryDto> =
        safeApiCall(json) { api.queueHistory(id, hours, bucketMinutes) }
}
