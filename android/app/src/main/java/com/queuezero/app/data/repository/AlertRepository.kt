package com.queuezero.app.data.repository

import com.queuezero.app.data.AppResult
import com.queuezero.app.data.remote.AlertApi
import com.queuezero.app.data.remote.AlertRequest
import com.queuezero.app.data.remote.NotificationDto
import com.queuezero.app.data.remote.safeApiCall
import kotlinx.serialization.json.Json

class AlertRepository(
    private val api: AlertApi,
    private val json: Json
) {

    /** The limit in minutes, or null when there is no alert for this office. */
    suspend fun alertMinutes(locationId: Long): AppResult<Int?> =
        safeApiCall(json) { api.alerts().find { it.locationId == locationId }?.maxMinutes }

    /**
     * Sets the alert, or removes it when [maxMinutes] is null. Returns the alert that is left:
     * none if the wait is already short enough, because the alert then fires at once.
     */
    suspend fun setAlert(locationId: Long, maxMinutes: Int?): AppResult<Int?> {
        val saved = safeApiCall(json) {
            if (maxMinutes == null) {
                api.removeAlert(locationId)
            } else {
                api.setAlert(locationId, AlertRequest(maxMinutes))
            }
        }
        return if (saved is AppResult.Failure) saved else alertMinutes(locationId)
    }

    suspend fun unreadNotifications(): AppResult<List<NotificationDto>> =
        safeApiCall(json) { api.unreadNotifications() }

    suspend fun markRead(notificationId: Long): AppResult<Unit> =
        safeApiCall(json) { api.markNotificationRead(notificationId) }
}
