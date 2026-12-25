package com.queuezero.app.data.remote

import kotlinx.serialization.Serializable

/** A saved location with its latest queue. The wait is null when it is closed. */
@Serializable
data class FavoriteDto(
    val id: Long,
    val name: String,
    val governorate: String? = null,
    val categoryName: String,
    val open: Boolean,
    val estimatedWaitMinutes: Double? = null
)
