package com.queuezero.app.data.remote

import kotlinx.serialization.Serializable

/** "Tell me when the wait at this office is at most maxMinutes." It disappears once it fires. */
@Serializable
data class AlertDto(val locationId: Long, val maxMinutes: Int)

@Serializable
data class AlertRequest(val maxMinutes: Int)

/** An alert that fired. The location is null if the office was deleted since. */
@Serializable
data class NotificationDto(
    val id: Long,
    val locationId: Long? = null,
    val title: String,
    val body: String
)
