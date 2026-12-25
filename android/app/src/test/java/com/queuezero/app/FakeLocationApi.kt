package com.queuezero.app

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
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response

/** A small in-memory server for ViewModel tests. */
class FakeLocationApi : LocationApi {

    val favoriteIds = mutableSetOf<Long>()
    var failing = false

    private fun check() {
        if (failing) throw HttpException(Response.error<Unit>(500, "".toResponseBody()))
    }

    override suspend fun categories() = emptyList<CategoryDto>()

    override suspend fun locations(categoryId: Long?, query: String?): List<LocationSummaryDto> {
        check()
        return listOf(1L, 2L).map {
            LocationSummaryDto(it, "Office $it", null, null, 36.8, 10.2, "POST", "Post office")
        }
    }

    override suspend fun location(id: Long) =
        LocationDetailDto(id, "Office $id", null, null, 36.8, 10.2, "POST", "Post office")

    override suspend fun currentQueue(id: Long) =
        CurrentQueueDto(id, "2026-12-25T11:05:00Z", 2, 3, 4.5, 3.0, true, "SIMULATED", "Simulated data.")

    override suspend fun queueHistory(id: Long, hours: Int, bucketMinutes: Int) =
        QueueHistoryDto(id, hours, bucketMinutes, "SIMULATED", "Simulated data.", emptyList())

    override suspend fun prediction(id: Long) = PredictionDto(open = true, comparison = "unknown")

    override suspend fun forecast(id: Long, hours: Int, stepMinutes: Int) =
        ForecastDto("2026-12-25T11:05:00Z", "Simulated data.", emptyList())

    override suspend fun statistics(id: Long, weekday: Int?) =
        StatisticsDto(weekday ?: 4, emptyList(), emptyList(), "")

    override suspend fun favorites(): List<FavoriteDto> {
        check()
        return favoriteIds.map { FavoriteDto(it, "Office $it", null, "Post office", true, 3.0) }
    }

    override suspend fun addFavorite(id: Long) {
        check()
        favoriteIds += id
    }

    override suspend fun removeFavorite(id: Long) {
        check()
        favoriteIds -= id
    }
}
