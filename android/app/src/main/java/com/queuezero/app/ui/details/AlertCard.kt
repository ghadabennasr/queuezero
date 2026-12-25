package com.queuezero.app.ui.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private val limits = listOf(5, 10, 20)

data class AlertUiState(
    val isLoaded: Boolean = false,
    val minutes: Int? = null, // null = no alert set
    val isSaving: Boolean = false,
    val message: String? = null,
    val error: String? = null
)

/** Hidden until we know whether an alert is already set. Tapping the chosen limit removes it. */
@Composable
fun AlertCard(
    state: AlertUiState,
    notificationsAllowed: Boolean,
    onSelect: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!state.isLoaded) return
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = "Tell me when the wait is short", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                limits.forEach { limit ->
                    val selected = state.minutes == limit
                    FilterChip(
                        selected = selected,
                        onClick = { onSelect(if (selected) null else limit) },
                        enabled = !state.isSaving,
                        label = { Text("$limit min") }
                    )
                }
            }
            Text(
                text = state.message
                    ?: state.minutes?.let { "We'll tell you once when the wait is $it min or less." }
                    ?: "Choose the longest wait you would accept.",
                style = MaterialTheme.typography.bodyMedium
            )
            if (state.minutes != null && !notificationsAllowed) {
                Text(
                    text = "Notifications are off for QueueZero. Turn them on in the phone's settings to get this alert.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            state.error?.let {
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}
