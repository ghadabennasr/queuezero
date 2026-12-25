package com.queuezero.app.ui.details

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.queuezero.app.data.remote.ForecastDto

/** Expected waits for the next open hours, with the best moment to go. */
@Composable
fun ForecastCard(forecast: ForecastDto?, error: String?) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Text(text = "When to go (simulated)", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))

            val rows = forecast?.let { forecastRows(it) }.orEmpty()
            val best = bestRow(rows)
            when {
                forecast == null && error != null ->
                    Text(text = error, color = MaterialTheme.colorScheme.error)

                forecast == null ->
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))

                best == null -> Text(text = "No forecast for the next two days.")

                else -> {
                    Text(
                        text = "Best time: ${best.label}, ${waitText(best.minutes)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    val longest = rows.maxOf { it.minutes }.coerceAtLeast(1.0)
                    rows.forEach { ForecastLine(row = it, longest = longest, isBest = it == best) }
                    if (rows.any { it.uncertain }) {
                        Text(
                            text = "* Less certain: little history for this hour.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            if (forecast != null) {
                Spacer(modifier = Modifier.height(8.dp))
                if (error != null) {
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Text(text = forecast.disclaimer, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun ForecastLine(row: ForecastRow, longest: Double, isBest: Boolean) {
    val weight = if (isBest) FontWeight.Bold else FontWeight.Normal
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = row.label, fontWeight = weight, modifier = Modifier.width(88.dp))
        Box(modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((row.minutes / longest).toFloat().coerceIn(0.02f, 1f))
                    .height(12.dp)
                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(4.dp))
            )
        }
        Text(
            text = waitText(row.minutes) + if (row.uncertain) " *" else "",
            fontWeight = weight,
            modifier = Modifier.padding(start = 8.dp).width(104.dp)
        )
    }
}
