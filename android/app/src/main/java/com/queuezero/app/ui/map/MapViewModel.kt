package com.queuezero.app.ui.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.queuezero.app.QueueZeroApp
import com.queuezero.app.data.AppResult
import com.queuezero.app.data.remote.LocationSummaryDto
import com.queuezero.app.data.repository.LocationRepository
import com.queuezero.app.ui.common.toUserMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MapUiState(
    val locations: List<LocationSummaryDto>? = null, // null = still loading
    val selected: LocationSummaryDto? = null,
    val errorMessage: String? = null
)

class MapViewModel(private val repository: LocationRepository) : ViewModel() {

    private val _state = MutableStateFlow(MapUiState())
    val state: StateFlow<MapUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        _state.value = MapUiState()
        viewModelScope.launch {
            _state.value = when (val result = repository.locations(categoryId = null, query = "")) {
                is AppResult.Success -> MapUiState(locations = result.value)
                is AppResult.Failure -> MapUiState(errorMessage = result.error.toUserMessage())
            }
        }
    }

    /** null closes the card, for example after a tap on an empty part of the map. */
    fun select(locationId: Long?) {
        _state.update { state ->
            state.copy(selected = state.locations?.find { it.id == locationId })
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as QueueZeroApp
                MapViewModel(app.container.locationRepository)
            }
        }
    }
}
