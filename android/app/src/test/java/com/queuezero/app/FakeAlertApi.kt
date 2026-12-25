package com.queuezero.app

import com.queuezero.app.data.remote.AlertApi
import com.queuezero.app.data.remote.AlertDto
import com.queuezero.app.data.remote.AlertRequest
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response

/** A small in-memory server for alerts, where the wait is always [currentWait] minutes. */
class FakeAlertApi : AlertApi {

    val limits = mutableMapOf<Long, Int>()
    var currentWait = 100
    var failing = false

    private fun check() {
        if (failing) throw HttpException(Response.error<Unit>(500, "".toResponseBody()))
    }

    override suspend fun alerts(): List<AlertDto> {
        check()
        return limits.map { (id, minutes) -> AlertDto(id, minutes) }
    }

    override suspend fun setAlert(locationId: Long, request: AlertRequest) {
        check()
        if (currentWait > request.maxMinutes) limits[locationId] = request.maxMinutes
    }

    override suspend fun removeAlert(locationId: Long) {
        check()
        limits -= locationId
    }
}
