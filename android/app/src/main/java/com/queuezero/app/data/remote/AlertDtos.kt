package com.queuezero.app.data.remote

import kotlinx.serialization.Serializable

/** "Tell me when the wait at this office is at most maxMinutes." It disappears once it fires. */
@Serializable
data class AlertDto(val locationId: Long, val maxMinutes: Int)

@Serializable
data class AlertRequest(val maxMinutes: Int)
