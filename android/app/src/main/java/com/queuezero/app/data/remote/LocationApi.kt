package com.queuezero.app.data.remote

import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface LocationApi {

    @GET("api/categories")
    suspend fun categories(): List<CategoryDto>

    // A null parameter is simply left out of the URL.
    @GET("api/locations")
    suspend fun locations(
        @Query("categoryId") categoryId: Long?,
        @Query("q") query: String?
    ): List<LocationSummaryDto>

    @GET("api/locations/{id}")
    suspend fun location(@Path("id") id: Long): LocationDetailDto

    @GET("api/locations/{id}/queue/current")
    suspend fun currentQueue(@Path("id") id: Long): CurrentQueueDto

    @GET("api/locations/{id}/queue/history")
    suspend fun queueHistory(
        @Path("id") id: Long,
        @Query("hours") hours: Int,
        @Query("bucketMinutes") bucketMinutes: Int
    ): QueueHistoryDto

    @GET("api/locations/{id}/prediction")
    suspend fun prediction(@Path("id") id: Long): PredictionDto

    @GET("api/locations/{id}/prediction/forecast")
    suspend fun forecast(
        @Path("id") id: Long,
        @Query("hours") hours: Int,
        @Query("stepMinutes") stepMinutes: Int
    ): ForecastDto

    // Without a weekday, the server answers for today.
    @GET("api/locations/{id}/statistics")
    suspend fun statistics(
        @Path("id") id: Long,
        @Query("weekday") weekday: Int?
    ): StatisticsDto

    @GET("api/favorites")
    suspend fun favorites(): List<FavoriteDto>

    @PUT("api/favorites/{id}")
    suspend fun addFavorite(@Path("id") id: Long)

    @DELETE("api/favorites/{id}")
    suspend fun removeFavorite(@Path("id") id: Long)
}
