package com.queuezero.app.data.remote

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Checks that the app understands the answers the backend really sends. */
class PredictionDtosTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun readsAForecastWithOpenAndClosedSlots() {
        val forecast = json.decodeFromString<ForecastDto>(
            """
            {"locationId":1,"generatedAt":"2026-12-24T22:21:36.897144017Z","hours":2,"stepMinutes":60,
             "model":{"name":"statistical-baseline","version":"v1","description":"x"},
             "dataSource":"SIMULATED","disclaimer":"Simulated data.",
             "slots":[
              {"time":"2026-12-25T07:00:00+01:00","open":false,"predictedWaitMinutes":null,
               "lowMinutes":null,"highMinutes":null,"confidence":null,"basis":"closed"},
              {"time":"2026-12-25T08:00:00+01:00","open":true,"predictedWaitMinutes":4.5,
               "lowMinutes":2.0,"highMinutes":7.0,"confidence":"HIGH","basis":"history"}]}
            """
        )
        assertNull(forecast.slots[0].predictedWaitMinutes)
        assertEquals(4.5, forecast.slots[1].predictedWaitMinutes!!, 0.0)
    }

    @Test
    fun readsAPredictionForAClosedOffice() {
        val prediction = json.decodeFromString<PredictionDto>(
            """
            {"locationId":1,"generatedAt":"2026-12-24T22:21:36Z","open":false,"currentWaitMinutes":null,
             "typicalWaitMinutes":null,"typicalLowMinutes":null,"typicalHighMinutes":null,
             "comparison":"closed","confidence":"LOW","daysUsed":0,"basis":"closed",
             "dataSource":"SIMULATED","disclaimer":"Simulated data."}
            """
        )
        assertEquals("closed", prediction.comparison)
        assertNull(prediction.typicalWaitMinutes)
    }

    @Test
    fun readsStatistics() {
        val statistics = json.decodeFromString<StatisticsDto>(
            """
            {"locationId":1,"weekday":0,"weekdayName":"Monday","daysOfData":4,
             "hourly":[{"hour":8,"typicalWaitMinutes":0.0,"days":4}],
             "peakHours":[{"startHour":12,"endHour":13,"label":"12:00-13:00","typicalWaitMinutes":42.3}],
             "bestTimes":[{"startHour":8,"endHour":9,"label":"08:00-09:00","typicalWaitMinutes":0.0}],
             "note":"n","dataSource":"SIMULATED","disclaimer":"d"}
            """
        )
        assertEquals("12:00-13:00", statistics.peakHours.single().label)
        assertEquals(0, statistics.weekday)
    }
}
