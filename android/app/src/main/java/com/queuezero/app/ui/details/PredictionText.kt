package com.queuezero.app.ui.details

import com.queuezero.app.data.remote.ForecastDto
import com.queuezero.app.data.remote.PredictionDto
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/** One line of the forecast, ready to display. */
data class ForecastRow(val label: String, val minutes: Double, val uncertain: Boolean)

private const val MAX_FORECAST_ROWS = 8

/**
 * The next open hours, skipping the hours when the office is closed.
 * Times stay in the office's own time zone, like the opening hours.
 */
fun forecastRows(forecast: ForecastDto): List<ForecastRow> =
    forecast.slots
        .filter { it.open && it.predictedWaitMinutes != null }
        .take(MAX_FORECAST_ROWS)
        .map { slot ->
            val time = OffsetDateTime.parse(slot.time)
            val today: LocalDate = OffsetDateTime.parse(forecast.generatedAt)
                .withOffsetSameInstant(time.offset)
                .toLocalDate()
            val pattern = if (time.toLocalDate() == today) "HH:mm" else "EEE HH:mm"
            ForecastRow(
                label = time.format(DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH)),
                minutes = slot.predictedWaitMinutes ?: 0.0,
                uncertain = slot.confidence == "LOW"
            )
        }

private const val SMALL_DIFFERENCE_MINUTES = 2.0

/** The earliest hour that is about as short as the shortest: nobody waits hours to save a minute. */
fun bestRow(rows: List<ForecastRow>): ForecastRow? {
    val shortest = rows.minOfOrNull { it.minutes } ?: return null
    return rows.first { it.minutes <= shortest + SMALL_DIFFERENCE_MINUTES }
}

/** For example "Busier than usual", or null when there is nothing to compare with. */
fun comparisonTitle(prediction: PredictionDto): String? = when (prediction.comparison) {
    "busier_than_usual" -> "Busier than usual"
    "quieter_than_usual" -> "Quieter than usual"
    "about_usual" -> "About as busy as usual"
    else -> null
}

/** For example "Usually 5 to 12 min at this time", or null without enough history. */
fun usualRange(prediction: PredictionDto): String? {
    val low = prediction.typicalLowMinutes?.roundToInt() ?: return null
    val high = prediction.typicalHighMinutes?.roundToInt() ?: return null
    return if (low == high) "Usually about $low min at this time"
    else "Usually $low to $high min at this time"
}

fun waitText(minutes: Double): String {
    val rounded = minutes.roundToInt()
    return if (rounded == 0) "no wait" else "about $rounded min"
}
