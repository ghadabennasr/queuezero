package com.queuezero.app.data.remote

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.Path

interface AlertApi {

    @GET("api/alerts")
    suspend fun alerts(): List<AlertDto>

    @PUT("api/alerts/{locationId}")
    suspend fun setAlert(@Path("locationId") locationId: Long, @Body request: AlertRequest)

    @DELETE("api/alerts/{locationId}")
    suspend fun removeAlert(@Path("locationId") locationId: Long)

    @GET("api/notifications/unread")
    suspend fun unreadNotifications(): List<NotificationDto>

    @PUT("api/notifications/{id}/read")
    suspend fun markNotificationRead(@Path("id") id: Long)
}
