package com.queuezero.app.ui.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.queuezero.app.QueueZeroApp
import com.queuezero.app.data.AppResult
import com.queuezero.app.data.remote.CurrentQueueDto
import com.queuezero.app.data.remote.LocationDetailDto
import com.queuezero.app.data.remote.QueueHistoryDto
import com.queuezero.app.data.repository.LocationRepository
import com.queuezero.app.ui.common.toUserMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LocationDetailUiState(
    val isLoading: Boolean = true,
    val location: LocationDetailDto? = null,
    val queue: CurrentQueueDto? = null,
    val errorMessage: String? = null,
    val queueError: String? = null,
    val isRefreshingQueue: Boolean = false,
    val lastCheckedAt: Long? = null,
    val history: QueueHistoryDto? = null,
    val historyHours: Int = 24,
    val isLoadingHistory: Boolean = false,
    val historyError: String? = null
)

class LocationDetailViewModel(
    private val repository: LocationRepository,
    private val locationId: Long
) : ViewModel() {

    private val _state = MutableStateFlow(LocationDetailUiState())
    val state: StateFlow<LocationDetailUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            // Keep the selected chart range when retrying.
            _state.value = LocationDetailUiState(
                isLoading = true,
                historyHours = _state.value.historyHours
            )

            val location = repository.location(locationId)
            if (location is AppResult.Failure) {
                _state.update {
                    it.copy(isLoading = false, errorMessage = location.error.toUserMessage())
                }
                return@launch
            }
            if (location is AppResult.Success) {
                _state.update { it.copy(location = location.value) }
            }

            fetchQueue()
            fetchHistory()
            _state.update { it.copy(isLoading = false) }
        }
    }

    fun refreshQueue() {
        if (_state.value.isRefreshingQueue) return
        viewModelScope.launch {
            fetchQueue()
            fetchHistory()
        }
    }

    fun selectRange(hours: Int) {
        if (_state.value.historyHours == hours) return
        _state.update { it.copy(historyHours = hours) }
        viewModelScope.launch { fetchHistory() }
    }

    private suspend fun fetchQueue() {
        _state.update { it.copy(isRefreshingQueue = true, queueError = null) }
        when (val result = repository.currentQueue(locationId)) {
            is AppResult.Success ->
                _state.update {
                    it.copy(
                        queue = result.value,
                        isRefreshingQueue = false,
                        lastCheckedAt = System.currentTimeMillis()
                    )
                }
            is AppResult.Failure ->
                _state.update {
                    it.copy(queueError = result.error.toUserMessage(), isRefreshingQueue = false)
                }
        }
    }

    private suspend fun fetchHistory() {
        val hours = _state.value.historyHours
        _state.update { it.copy(isLoadingHistory = true, historyError = null) }
        val result = repository.queueHistory(locationId, hours, bucketFor(hours))
        // Ignore the answer if the user picked another range in the meantime.
        if (_state.value.historyHours != hours) return
        when (result) {
            is AppResult.Success ->
                _state.update { it.copy(history = result.value, isLoadingHistory = false) }
            is AppResult.Failure ->
                _state.update {
                    it.copy(historyError = result.error.toUserMessage(), isLoadingHistory = false)
                }
        }
    }

    private fun bucketFor(hours: Int): Int = when {
        hours <= 6 -> 10
        hours <= 24 -> 15
        else -> 60
    }

    companion object {
        fun factory(locationId: Long) = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as QueueZeroApp
                LocationDetailViewModel(app.container.locationRepository, locationId)
            }
        }
    }
}
