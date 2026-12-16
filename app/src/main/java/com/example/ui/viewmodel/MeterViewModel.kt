package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.TripEntity
import com.example.data.model.FareRoundingMode
import com.example.data.model.MeterState
import com.example.data.model.NightModeOption
import com.example.data.model.TariffConfig
import com.example.data.preferences.AppSettings
import com.example.data.preferences.SettingsRepository
import com.example.data.repository.TripRepository
import com.example.localization.AppLanguage
import com.example.meter.MeterEngine
import com.example.ui.util.HistoryDateFilter
import com.example.ui.util.IncomeSummary
import com.example.ui.util.TripAnalytics
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MeterViewModel(
    private val meterEngine: MeterEngine,
    private val settingsRepository: SettingsRepository,
    private val tripRepository: TripRepository
) : ViewModel() {

    val meterState: StateFlow<MeterState> = meterEngine.state

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = AppSettings()
        )

    private val _historyFilter = MutableStateFlow(HistoryDateFilter.ALL)
    val historyFilter: StateFlow<HistoryDateFilter> = _historyFilter.asStateFlow()

    private val _customDateMillis = MutableStateFlow<Long?>(null)
    val customDateMillis: StateFlow<Long?> = _customDateMillis.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val allTrips: StateFlow<List<TripEntity>> = tripRepository.allTrips
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val filteredTrips: StateFlow<List<TripEntity>> = combine(
        allTrips,
        _historyFilter,
        _customDateMillis,
        _searchQuery
    ) { trips, filter, customDate, query ->
        TripAnalytics.filterTrips(
            allTrips = trips,
            dateFilter = filter,
            customDateMillis = customDate,
            searchQuery = query
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    val incomeSummary: StateFlow<IncomeSummary> = combine(allTrips, filteredTrips) { all, filtered ->
        TripAnalytics.computeIncomeSummary(allTrips = all, filteredTrips = filtered)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = IncomeSummary()
    )

    fun startTrip() = meterEngine.startTrip()

    fun pauseTrip() = meterEngine.pauseTrip()

    fun resumeTrip() = meterEngine.resumeTrip()

    fun finishTrip() = meterEngine.finishTrip()

    fun resetMeter() = meterEngine.resetMeter()

    fun startWaitingTimer() = meterEngine.startWaitingTimer()

    fun stopWaitingTimer() = meterEngine.stopWaitingTimer()

    fun setAutoWaitingMode() = meterEngine.setAutoWaitingMode()

    fun setTripAdditionalCharges(amountLkr: Double) = meterEngine.setTripAdditionalCharges(amountLkr)

    fun refreshLocationTracking() = meterEngine.refreshLocationTracking()

    fun dismissRestoredBanner() = meterEngine.dismissRestoredBanner()

    fun setHistoryFilter(filter: HistoryDateFilter) {
        _historyFilter.value = filter
        if (filter != HistoryDateFilter.CUSTOM_DATE) {
            _customDateMillis.value = null
        }
    }

    fun setCustomDateFilter(dateMillis: Long) {
        _customDateMillis.value = dateMillis
        _historyFilter.value = HistoryDateFilter.CUSTOM_DATE
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleLanguage() {
        val current = settings.value.language
        val next = if (current == AppLanguage.ENGLISH) AppLanguage.SINHALA else AppLanguage.ENGLISH
        setLanguage(next)
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            settingsRepository.setLanguage(language)
        }
    }

    fun updateTariff(tariff: TariffConfig) {
        viewModelScope.launch {
            settingsRepository.updateTariff(tariff)
        }
    }

    fun applyDemoEconomyPreset() {
        updateTariff(
            TariffConfig(
                initialDistanceKm = 1.0,
                dayInitialFareLkr = 80.0,
                dayPerKmRateLkr = 75.0,
                dayWaitingRatePerMinLkr = 4.0,
                dayMinimumFareLkr = 80.0,
                nightInitialFareLkr = 100.0,
                nightPerKmRateLkr = 90.0,
                nightWaitingRatePerMinLkr = 5.0,
                nightMinimumFareLkr = 100.0,
                defaultAdditionalChargesLkr = 0.0,
                waitingSpeedThresholdKmh = 3.0,
                nightModeOption = NightModeOption.AUTO,
                roundingMode = FareRoundingMode.NEAREST_1_LKR
            )
        )
    }

    fun applyDemoStandardPreset() {
        updateTariff(TariffConfig())
    }

    fun applyDemoPremiumPreset() {
        updateTariff(
            TariffConfig(
                initialDistanceKm = 1.0,
                dayInitialFareLkr = 120.0,
                dayPerKmRateLkr = 110.0,
                dayWaitingRatePerMinLkr = 6.0,
                dayMinimumFareLkr = 120.0,
                nightInitialFareLkr = 150.0,
                nightPerKmRateLkr = 130.0,
                nightWaitingRatePerMinLkr = 8.0,
                nightMinimumFareLkr = 150.0,
                defaultAdditionalChargesLkr = 0.0,
                waitingSpeedThresholdKmh = 3.0,
                nightModeOption = NightModeOption.AUTO,
                roundingMode = FareRoundingMode.NEAREST_5_LKR
            )
        )
    }

    fun setSoundAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setSoundAlertsEnabled(enabled)
        }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setKeepScreenOn(enabled)
        }
    }

    fun resetDemoTariffs() {
        viewModelScope.launch {
            settingsRepository.resetDemoTariffs()
        }
    }

    fun deleteTrip(tripId: Long) {
        viewModelScope.launch {
            tripRepository.deleteTrip(tripId)
        }
    }

    fun clearAllTrips() {
        viewModelScope.launch {
            tripRepository.clearAll()
        }
    }

    class Factory(
        private val meterEngine: MeterEngine,
        private val settingsRepository: SettingsRepository,
        private val tripRepository: TripRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MeterViewModel(meterEngine, settingsRepository, tripRepository) as T
        }
    }
}
