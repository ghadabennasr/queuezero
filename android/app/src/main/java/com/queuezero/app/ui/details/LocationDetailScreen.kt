package com.queuezero.app.ui.details

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.queuezero.app.QueueZeroApp
import com.queuezero.app.data.remote.CurrentQueueDto
import com.queuezero.app.data.remote.LocationDetailDto
import com.queuezero.app.data.remote.OpeningHoursDto
import com.queuezero.app.data.remote.PredictionDto
import com.queuezero.app.data.remote.QueueHistoryDto
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private val dayNames = listOf(
    "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"
)

private val rangeOptions = listOf(6 to "6 h", 24 to "24 h", 168 to "7 days")

/** Connects the screen to its ViewModel. */
@Composable
fun LocationDetailRoute(
    locationId: Long,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LocationDetailViewModel = viewModel(
        factory = LocationDetailViewModel.factory(locationId)
    )
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    val phone = (LocalContext.current.applicationContext as QueueZeroApp).container.phoneNotifications
    var allowed by remember { mutableStateOf(phone.areAllowed()) }
    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        allowed = phone.areAllowed()
    }
    // The user may have just changed it in the phone's settings.
    LifecycleResumeEffect(phone) {
        allowed = phone.areAllowed()
        onPauseOrDispose { }
    }

    LocationDetailScreen(
        state = state,
        onRetry = viewModel::load,
        onRefreshQueue = viewModel::refreshQueue,
        onSelectRange = viewModel::selectRange,
        onSelectWeekday = viewModel::selectWeekday,
        onToggleFavorite = viewModel::toggleFavorite,
        onSelectAlert = { minutes ->
            if (minutes != null && !allowed && Build.VERSION.SDK_INT >= 33) {
                askPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            viewModel.setAlert(minutes)
        },
        notificationsAllowed = allowed,
        onBack = onBack,
        modifier = modifier
    )
}

@Composable
fun LocationDetailScreen(
    state: LocationDetailUiState,
    onRetry: () -> Unit,
    onRefreshQueue: () -> Unit,
    onSelectRange: (Int) -> Unit,
    onSelectWeekday: (Int) -> Unit,
    onToggleFavorite: () -> Unit,
    onSelectAlert: (Int?) -> Unit,
    notificationsAllowed: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val location = state.location
    val error = state.errorMessage

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        TextButton(onClick = onBack) { Text("< Back") }

        when {
            error != null -> {
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = onRetry, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("Retry")
                }
            }

            state.isLoading || location == null -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator() }

            else -> {
                Header(location)
                FavoriteButton(
                    isFavorite = state.isFavorite,
                    isSaving = state.isSavingFavorite,
                    error = state.favoriteError,
                    onToggle = onToggleFavorite
                )
                Spacer(modifier = Modifier.height(16.dp))
                QueueCard(
                    queue = state.queue,
                    prediction = state.prediction,
                    error = state.queueError,
                    isRefreshing = state.isRefreshingQueue,
                    lastCheckedAt = state.lastCheckedAt,
                    onRefresh = onRefreshQueue
                )
                Spacer(modifier = Modifier.height(16.dp))
                AlertCard(
                    state = state.alert,
                    notificationsAllowed = notificationsAllowed,
                    onSelect = onSelectAlert
                )
                Spacer(modifier = Modifier.height(16.dp))
                ForecastCard(forecast = state.forecast, error = state.forecastError)
                Spacer(modifier = Modifier.height(16.dp))
                BestTimesCard(
                    statistics = state.statistics,
                    selectedWeekday = state.selectedWeekday ?: state.statistics?.weekday,
                    error = state.statisticsError,
                    onSelectWeekday = onSelectWeekday
                )
                Spacer(modifier = Modifier.height(16.dp))
                HistoryCard(
                    history = state.history,
                    selectedHours = state.historyHours,
                    isLoading = state.isLoadingHistory,
                    error = state.historyError,
                    onSelectRange = onSelectRange
                )
                Spacer(modifier = Modifier.height(16.dp))
                HoursCard(location.openingHours)
            }
        }
    }
}

@Composable
private fun Header(location: LocationDetailDto) {
    Text(text = location.name, style = MaterialTheme.typography.headlineSmall)
    val subtitle = listOfNotNull(location.categoryName, location.governorate).joinToString(" - ")
    Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.primary
    )
    location.address?.let { Text(text = it, style = MaterialTheme.typography.bodyMedium) }
}

/** Hidden until we know whether the office is already saved. */
@Composable
private fun FavoriteButton(
    isFavorite: Boolean?,
    isSaving: Boolean,
    error: String?,
    onToggle: () -> Unit
) {
    if (isFavorite == null) return
    FilterChip(
        selected = isFavorite,
        onClick = onToggle,
        enabled = !isSaving,
        label = { Text(if (isFavorite) "\u2605 Saved to favorites" else "\u2606 Add to favorites") }
    )
    if (error != null) {
        Text(
            text = error,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun QueueCard(
    queue: CurrentQueueDto?,
    prediction: PredictionDto?,
    error: String?,
    isRefreshing: Boolean,
    lastCheckedAt: Long?,
    onRefresh: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = "Live queue (simulated)", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(12.dp))

            when {
                queue == null && error != null -> Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )

                queue == null -> CircularProgressIndicator()

                !queue.open -> {
                    Text(text = "Closed right now", style = MaterialTheme.typography.headlineSmall)
                    Text(text = "There is no queue while the office is closed.")
                }

                else -> {
                    Text(
                        text = "about ${queue.estimatedWaitMinutes.roundToInt()} min",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${people(queue.peopleWaiting)} waiting, " +
                            "${queue.activeCounters} counter(s) open"
                    )
                    UsualWait(prediction)
                }
            }

            if (queue != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Data from ${formatTime(queue.capturedAt)}, " +
                        "checked at ${formatChecked(lastCheckedAt)} (phone time)",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = queue.disclaimer,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center
                )
                if (error != null) {
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Button(onClick = onRefresh, enabled = !isRefreshing) {
                Text(if (isRefreshing) "Refreshing..." else "Refresh")
            }
        }
    }
}

/** For example "Busier than usual" and "Usually 5 to 12 min at this time". */
@Composable
private fun UsualWait(prediction: PredictionDto?) {
    val title = prediction?.let { comparisonTitle(it) } ?: return
    Spacer(modifier = Modifier.height(8.dp))
    Text(text = title, fontWeight = FontWeight.Bold)
    usualRange(prediction)?.let { Text(text = it, style = MaterialTheme.typography.bodyMedium) }
}

@Composable
private fun HistoryCard(
    history: QueueHistoryDto?,
    selectedHours: Int,
    isLoading: Boolean,
    error: String?,
    onSelectRange: (Int) -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "Waiting time history (simulated)",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rangeOptions.forEach { (hours, label) ->
                    FilterChip(
                        selected = selectedHours == hours,
                        onClick = { onSelectRange(hours) },
                        label = { Text(label) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))

            val points = history?.points.orEmpty()
            when {
                error != null && history == null -> Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error
                )

                isLoading && history == null -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator() }

                points.size < 2 -> Text(text = "Not enough data for this period.")

                else -> {
                    val values = points.map { it.avgWaitMinutes.toFloat() }
                    val top = niceMax(values.max())
                    Text(
                        text = "Scale: 0 to ${top.roundToInt()} min",
                        style = MaterialTheme.typography.bodySmall
                    )
                    WaitChart(values = values, top = top)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatChartTime(points.first().time, selectedHours),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = formatChartTime(points[points.size / 2].time, selectedHours),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = formatChartTime(points.last().time, selectedHours),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    val peak = points.maxByOrNull { it.avgWaitMinutes }
                    Text(
                        text = if (peak != null && peak.avgWaitMinutes > 0.0) {
                            "Busiest: about ${peak.avgWaitMinutes.roundToInt()} min around " +
                                formatChartTime(peak.time, selectedHours)
                        } else {
                            "No waiting during this period."
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (isLoading) {
                        Text(text = "Updating...", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (error != null && history != null) {
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            history?.let {
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = it.disclaimer, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/** A simple line chart drawn by hand: grid lines plus one polyline. */
@Composable
private fun WaitChart(values: List<Float>, top: Float, modifier: Modifier = Modifier) {
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(160.dp)
    ) {
        val width = size.width
        val height = size.height
        for (i in 0..3) {
            val y = height * i / 3f
            drawLine(gridColor, Offset(0f, y), Offset(width, y), strokeWidth = 1f)
        }
        if (values.size >= 2) {
            val stepX = width / (values.size - 1)
            val path = Path()
            values.forEachIndexed { index, value ->
                val x = stepX * index
                val y = height - (value / top) * height
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, lineColor, style = Stroke(width = 4f, cap = StrokeCap.Round))
        }
    }
}

/** Rounds the chart's top value up to a "nice" number so the scale stays readable. */
private fun niceMax(max: Float): Float {
    val steps = listOf(5f, 10f, 20f, 30f, 60f, 120f, 240f, 480f)
    return steps.firstOrNull { it >= max } ?: max
}

@Composable
private fun HoursCard(hours: List<OpeningHoursDto>) {
    val today = LocalDate.now().dayOfWeek.value - 1 // Monday = 0, like the backend
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = "Opening hours", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            if (hours.isEmpty()) {
                Text(text = "No opening hours available.")
            }
            hours.sortedBy { it.weekday }.forEach { entry ->
                val isToday = entry.weekday == today
                val weight = if (isToday) FontWeight.Bold else FontWeight.Normal
                val open = entry.openTime
                val close = entry.closeTime
                val times = if (entry.closed || open == null || close == null) {
                    "Closed"
                } else {
                    "${open.take(5)} - ${close.take(5)}"
                }
                val dayLabel = dayNames.getOrElse(entry.weekday) { "Day ${entry.weekday}" } +
                    (if (isToday) " (today)" else "")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = dayLabel, fontWeight = weight)
                    Text(text = times, fontWeight = weight)
                }
            }
        }
    }
}

private fun people(count: Int): String = if (count == 1) "1 person" else "$count people"

private fun formatTime(iso: String): String = try {
    OffsetDateTime.parse(iso)
        .atZoneSameInstant(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("HH:mm"))
} catch (e: Exception) {
    iso
}

private fun formatChartTime(iso: String, hours: Int): String = try {
    val pattern = if (hours <= 24) "HH:mm" else "EEE HH:mm"
    OffsetDateTime.parse(iso)
        .atZoneSameInstant(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern(pattern))
} catch (e: Exception) {
    iso
}

private fun formatChecked(millis: Long?): String =
    if (millis == null) {
        "-"
    } else {
        java.time.Instant.ofEpochMilli(millis)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("HH:mm:ss"))
    }
