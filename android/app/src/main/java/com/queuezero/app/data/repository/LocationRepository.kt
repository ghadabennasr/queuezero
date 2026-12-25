package com.queuezero.app.data.repository

import com.queuezero.app.data.AppResult
import com.queuezero.app.data.remote.CategoryDto
import com.queuezero.app.data.remote.CurrentQueueDto
import com.queuezero.app.data.remote.FavoriteDto
import com.queuezero.app.data.remote.ForecastDto
import com.queuezero.app.data.remote.LocationApi
import com.queuezero.app.data.remote.LocationDetailDto
import com.queuezero.app.data.remote.LocationSummaryDto
import com.queuezero.app.data.remote.PredictionDto
import com.queuezero.app.data.remote.QueueHistoryDto
import com.queuezero.app.data.remote.StatisticsDto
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

    suspend fun prediction(id: Long): AppResult<PredictionDto> =
        safeApiCall(json) { api.prediction(id) }

    suspend fun forecast(id: Long, hours: Int, stepMinutes: Int): AppResult<ForecastDto> =
        safeApiCall(json) { api.forecast(id, hours, stepMinutes) }

    suspend fun statistics(id: Long, weekday: Int?): AppResult<StatisticsDto> =
        safeApiCall(json) { api.statistics(id, weekday) }

    suspend fun favorites(): AppResult<List<FavoriteDto>> =
        safeApiCall(json) { api.favorites() }

    suspend fun setFavorite(id: Long, favorite: Boolean): AppResult<Unit> =
        safeApiCall(json) { if (favorite) api.addFavorite(id) else api.removeFavorite(id) }
}
