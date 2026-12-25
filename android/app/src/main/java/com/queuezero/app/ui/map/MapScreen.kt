package com.queuezero.app.ui.map

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.queuezero.app.data.remote.LocationSummaryDto

/** Connects the screen to its ViewModel. */
@Composable
fun MapRoute(
    onBack: () -> Unit,
    onLocationClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MapViewModel = viewModel(factory = MapViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var mapFailed by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        TextButton(onClick = onBack, modifier = Modifier.padding(horizontal = 16.dp)) {
            Text("< Back")
        }
        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            val locations = state.locations
            val error = state.errorMessage
            when {
                error != null -> Column(
                    modifier = Modifier.align(Alignment.Center).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                    Button(onClick = viewModel::load, modifier = Modifier.padding(top = 12.dp)) {
                        Text("Retry")
                    }
                }

                locations == null ->
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))

                else -> OfficeMap(
                    locations = locations,
                    onSelect = viewModel::select,
                    onLoadFailed = { mapFailed = true },
                    modifier = Modifier.fillMaxSize()
                )
            }
            if (mapFailed) {
                Card(modifier = Modifier.align(Alignment.TopCenter).padding(16.dp)) {
                    Text(
                        text = "The map background couldn't load. Check the phone's internet connection.",
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
            state.selected?.let { location ->
                SelectedOffice(
                    location = location,
                    onOpen = { onLocationClick(location.id) },
                    modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
                )
            }
        }
        Text(
            text = "Tap a dot to see the office. Map: OpenFreeMap, data \u00a9 OpenStreetMap contributors.",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun SelectedOffice(
    location: LocationSummaryDto,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = location.name, style = MaterialTheme.typography.titleMedium)
            Text(
                text = listOfNotNull(location.categoryName, location.governorate).joinToString(" - "),
                style = MaterialTheme.typography.bodyMedium
            )
            Button(onClick = onOpen, modifier = Modifier.padding(top = 8.dp)) {
                Text("See waiting time")
            }
        }
    }
}
