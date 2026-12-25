package com.queuezero.app.ui.details

import com.queuezero.app.data.remote.ForecastDto
import com.queuezero.app.data.remote.ForecastSlotDto
import com.queuezero.app.data.remote.PredictionDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PredictionTextTest {

    private fun slot(time: String, minutes: Double?, open: Boolean = true, confidence: String = "HIGH") =
        ForecastSlotDto(time, open, minutes, minutes, minutes, confidence)

    // 23:30 UTC on Thursday is already Friday 00:30 at the office.
    private fun forecast(vararg slots: ForecastSlotDto) =
        ForecastDto("2026-12-24T23:30:00.123Z", "Simulated data.", slots.toList())

    @Test
    fun closedHoursAndHoursWithoutHistoryAreSkipped() {
        val rows = forecastRows(
            forecast(
                slot("2026-12-25T07:00:00+01:00", null, open = false),
                slot("2026-12-25T08:00:00+01:00", 3.0),
                slot("2026-12-25T09:00:00+01:00", null)
            )
        )
        assertEquals(listOf("08:00"), rows.map { it.label })
    }

    @Test
    fun anotherDayShowsItsName() {
        val rows = forecastRows(
            forecast(slot("2026-12-25T16:00:00+01:00", 3.0), slot("2026-12-26T08:00:00+01:00", 1.0))
        )
        assertEquals(listOf("16:00", "Sat 08:00"), rows.map { it.label })
    }

    @Test
    fun atMostEightHoursAreShown() {
        val slots = (8..20).map { slot("2026-12-25T%02d:00:00+01:00".format(it), 1.0) }
        assertEquals(8, forecastRows(forecast(*slots.toTypedArray())).size)
    }

    @Test
    fun lowConfidenceIsMarkedAsUncertain() {
        val rows = forecastRows(forecast(slot("2026-12-25T08:00:00+01:00", 3.0, confidence = "LOW")))
        assertTrue(rows.single().uncertain)
    }

    @Test
    fun bestRowIsTheEarliestOfTheShortestWaits() {
        val rows = listOf(
            ForecastRow("08:00", 9.0, false),
            ForecastRow("09:00", 2.4, false),
            ForecastRow("10:00", 0.9, false)
        )
        assertEquals("09:00", bestRow(rows)?.label)
        assertNull(bestRow(emptyList()))
    }

    @Test
    fun comparisonIsWrittenInPlainWords() {
        val busy = PredictionDto(true, 20.0, 8.0, 5.0, 12.0, "busier_than_usual")
        assertEquals("Busier than usual", comparisonTitle(busy))
        assertEquals("Usually 5 to 12 min at this time", usualRange(busy))

        val closed = PredictionDto(open = false, comparison = "closed")
        assertNull(comparisonTitle(closed))
        assertNull(usualRange(closed))
    }

    @Test
    fun waitsUnderHalfAMinuteReadAsNoWait() {
        assertEquals("no wait", waitText(0.4))
        assertEquals("about 5 min", waitText(4.6))
    }
}
