package com.queuezero.app.data.remote

import retrofit2.http.GET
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
}
