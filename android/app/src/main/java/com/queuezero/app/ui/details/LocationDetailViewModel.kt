package com.queuezero.app.ui.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.queuezero.app.QueueZeroApp
import com.queuezero.app.data.AppResult
import com.queuezero.app.data.remote.CurrentQueueDto
import com.queuezero.app.data.remote.ForecastDto
import com.queuezero.app.data.remote.LocationDetailDto
import com.queuezero.app.data.remote.PredictionDto
import com.queuezero.app.data.remote.QueueHistoryDto
import com.queuezero.app.data.remote.StatisticsDto
import com.queuezero.app.data.repository.AlertRepository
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
    val historyError: String? = null,
    val prediction: PredictionDto? = null,
    val forecast: ForecastDto? = null,
    val forecastError: String? = null,
    val statistics: StatisticsDto? = null,
    val selectedWeekday: Int? = null, // null = today, chosen by the server
    val statisticsError: String? = null,
    val isFavorite: Boolean? = null, // null = not known yet
    val isSavingFavorite: Boolean = false,
    val favoriteError: String? = null,
    val alert: AlertUiState = AlertUiState()
)

class LocationDetailViewModel(
    private val repository: LocationRepository,
    private val alerts: AlertRepository,
    private val locationId: Long
) : ViewModel() {

    private val _state = MutableStateFlow(LocationDetailUiState())
    val state: StateFlow<LocationDetailUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            // Keep the selected chart range and day when retrying.
            _state.value = LocationDetailUiState(
                isLoading = true,
                historyHours = _state.value.historyHours,
                selectedWeekday = _state.value.selectedWeekday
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

            // Each card shows its own progress, so one slow answer does not hold back the others.
            launch { fetchQueue() }
            launch { fetchPrediction() }
            launch { fetchForecast() }
            launch { fetchHistory() }
            launch { fetchStatistics() }
            launch { fetchFavorite() }
            launch { fetchAlert() }
            _state.update { it.copy(isLoading = false) }
        }
    }

    fun refreshQueue() {
        if (_state.value.isRefreshingQueue) return
        viewModelScope.launch { fetchQueue() }
        viewModelScope.launch { fetchPrediction() }
        viewModelScope.launch { fetchForecast() }
        viewModelScope.launch { fetchHistory() }
    }

    fun selectRange(hours: Int) {
        if (_state.value.historyHours == hours) return
        _state.update { it.copy(historyHours = hours) }
        viewModelScope.launch { fetchHistory() }
    }

    fun selectWeekday(weekday: Int) {
        _state.update { it.copy(selectedWeekday = weekday) }
        viewModelScope.launch { fetchStatistics() }
    }

    /** Saves or removes this office. The button changes only once the server has confirmed. */
    fun toggleFavorite() {
        val current = _state.value.isFavorite ?: return
        if (_state.value.isSavingFavorite) return
        _state.update { it.copy(isSavingFavorite = true, favoriteError = null) }
        viewModelScope.launch {
            val result = repository.setFavorite(locationId, !current)
            _state.update {
                when (result) {
                    is AppResult.Success ->
                        it.copy(isFavorite = !current, isSavingFavorite = false)
                    is AppResult.Failure ->
                        it.copy(isSavingFavorite = false, favoriteError = result.error.toUserMessage())
                }
            }
        }
    }

    /** Asks for an alert at this limit, or removes the alert when [minutes] is null. */
    fun setAlert(minutes: Int?) {
        val current = _state.value.alert
        if (!current.isLoaded || current.isSaving) return
        updateAlert { it.copy(isSaving = true, message = null, error = null) }
        viewModelScope.launch {
            val result = alerts.setAlert(locationId, minutes)
            updateAlert {
                when (result) {
                    is AppResult.Success -> AlertUiState(
                        isLoaded = true,
                        minutes = result.value,
                        message = if (minutes != null && result.value == null) {
                            "The wait is already $minutes min or less, so you can go now."
                        } else {
                            null
                        }
                    )
                    is AppResult.Failure ->
                        it.copy(isSaving = false, error = result.error.toUserMessage())
                }
            }
        }
    }

    private suspend fun fetchAlert() {
        val result = alerts.alertMinutes(locationId)
        if (result is AppResult.Success) {
            updateAlert { AlertUiState(isLoaded = true, minutes = result.value) }
        }
    }

    private fun updateAlert(change: (AlertUiState) -> AlertUiState) {
        _state.update { it.copy(alert = change(it.alert)) }
    }

    private suspend fun fetchFavorite() {
        val result = repository.favorites()
        if (result is AppResult.Success) {
            _state.update { state -> state.copy(isFavorite = result.value.any { it.id == locationId }) }
        }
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

    /** An extra hint under the live queue: without it, the queue is still shown. */
    private suspend fun fetchPrediction() {
        val result = repository.prediction(locationId)
        _state.update { it.copy(prediction = (result as? AppResult.Success)?.value) }
    }

    private suspend fun fetchForecast() {
        _state.update { it.copy(forecastError = null) }
        // 48 hours, so that a closed weekend still shows Monday morning.
        when (val result = repository.forecast(locationId, hours = 48, stepMinutes = 60)) {
            is AppResult.Success -> _state.update { it.copy(forecast = result.value) }
            is AppResult.Failure ->
                _state.update { it.copy(forecastError = result.error.toUserMessage()) }
        }
    }

    private suspend fun fetchStatistics() {
        val weekday = _state.value.selectedWeekday
        _state.update { it.copy(statisticsError = null) }
        val result = repository.statistics(locationId, weekday)
        // Ignore the answer if the user picked another day in the meantime.
        if (_state.value.selectedWeekday != weekday) return
        when (result) {
            is AppResult.Success -> _state.update { it.copy(statistics = result.value) }
            is AppResult.Failure ->
                _state.update { it.copy(statisticsError = result.error.toUserMessage()) }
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
                LocationDetailViewModel(
                    app.container.locationRepository,
                    app.container.alertRepository,
                    locationId
                )
            }
        }
    }
}
