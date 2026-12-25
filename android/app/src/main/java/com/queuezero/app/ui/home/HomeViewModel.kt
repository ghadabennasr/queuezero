package com.queuezero.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.queuezero.app.QueueZeroApp
import com.queuezero.app.data.AppResult
import com.queuezero.app.data.remote.FavoriteDto
import com.queuezero.app.data.remote.UserResponse
import com.queuezero.app.data.repository.AuthRepository
import com.queuezero.app.data.repository.LocationRepository
import com.queuezero.app.ui.common.toUserMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data class Ready(
        val user: UserResponse,
        val favorites: List<FavoriteDto>? = null, // null = still loading
        val favoritesError: String? = null
    ) : HomeUiState
    data class Error(val message: String) : HomeUiState
}

class HomeViewModel(
    private val repository: AuthRepository,
    private val locations: LocationRepository
) : ViewModel() {

    private val _state = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    private var loadJob: Job? = null

    /** Also called when coming back to this screen, so the favorites and their waits stay fresh. */
    fun load() {
        val shown = _state.value as? HomeUiState.Ready
        if (shown == null) _state.value = HomeUiState.Loading
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            when (val profile = repository.me()) {
                is AppResult.Failure ->
                    _state.value = HomeUiState.Error(profile.error.toUserMessage())
                is AppResult.Success -> {
                    val ready = HomeUiState.Ready(profile.value, favorites = shown?.favorites)
                    _state.value = ready
                    _state.value = when (val favorites = locations.favorites()) {
                        is AppResult.Success -> ready.copy(favorites = favorites.value)
                        is AppResult.Failure ->
                            ready.copy(favoritesError = favorites.error.toUserMessage())
                    }
                }
            }
        }
    }

    fun logout() {
        loadJob?.cancel()
        // Reset first so the next user never briefly sees the previous user's data.
        _state.value = HomeUiState.Loading
        viewModelScope.launch { repository.logout() }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as QueueZeroApp
                HomeViewModel(app.container.authRepository, app.container.locationRepository)
            }
        }
    }
}
