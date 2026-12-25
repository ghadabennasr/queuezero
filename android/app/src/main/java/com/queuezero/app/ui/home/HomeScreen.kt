package com.queuezero.app.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.queuezero.app.data.remote.FavoriteDto
import com.queuezero.app.ui.details.waitText

/** Connects the screen to its ViewModel and loads the profile every time it appears. */
@Composable
fun HomeRoute(
    onExplore: () -> Unit,
    onLocationClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory)
) {
    LaunchedEffect(Unit) { viewModel.load() }
    val state by viewModel.state.collectAsStateWithLifecycle()
    HomeScreen(
        state = state,
        onRetry = viewModel::load,
        onLogout = viewModel::logout,
        onExplore = onExplore,
        onLocationClick = onLocationClick,
        modifier = modifier
    )
}

@Composable
fun HomeScreen(
    state: HomeUiState,
    onRetry: () -> Unit,
    onLogout: () -> Unit,
    onExplore: () -> Unit,
    onLocationClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when (state) {
            HomeUiState.Loading -> CircularProgressIndicator()

            is HomeUiState.Error -> {
                Text(
                    text = state.message,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = onRetry) { Text("Retry") }
                TextButton(onClick = onLogout) { Text("Log out") }
            }

            is HomeUiState.Ready -> {
                Text(
                    text = "Welcome, ${state.user.fullName}!",
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = state.user.email, style = MaterialTheme.typography.bodyLarge)
                Text(text = "Role: ${state.user.role}", style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(24.dp))
                Button(onClick = onExplore) { Text("Explore locations") }
                Spacer(modifier = Modifier.height(24.dp))
                Favorites(
                    favorites = state.favorites,
                    error = state.favoritesError,
                    onLocationClick = onLocationClick
                )
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "Waiting times are estimates based on simulated data.",
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(24.dp))
                OutlinedButton(onClick = onLogout) { Text("Log out") }
            }
        }
    }
}

@Composable
private fun Favorites(
    favorites: List<FavoriteDto>?,
    error: String?,
    onLocationClick: (Long) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = "Your favorites", style = MaterialTheme.typography.titleMedium)
        if (error != null) {
            Text(text = error, color = MaterialTheme.colorScheme.error)
        }
        when {
            favorites == null -> if (error == null) Text(text = "Loading...")
            favorites.isEmpty() ->
                Text(text = "Open an office and tap \"Add to favorites\" to see its wait here.")
            else -> favorites.forEach { favorite ->
                FavoriteCard(favorite = favorite, onClick = { onLocationClick(favorite.id) })
            }
        }
    }
}

@Composable
private fun FavoriteCard(favorite: FavoriteDto, onClick: () -> Unit) {
    val wait = favorite.estimatedWaitMinutes
    Card(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = favorite.name, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = listOfNotNull(favorite.categoryName, favorite.governorate).joinToString(" - "),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Text(
                text = if (favorite.open && wait != null) waitText(wait) else "closed",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 12.dp)
            )
        }
    }
}
