package com.example.potioncalc.ui.market

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.potioncalc.data.net.RateLimitedException
import com.example.potioncalc.domain.market.marketItemId
import com.example.potioncalc.domain.model.Cities
import com.example.potioncalc.domain.model.MarketServer
import com.example.potioncalc.domain.model.SellMode
import com.example.potioncalc.domain.repo.CatalogRepository
import com.example.potioncalc.domain.repo.MarketRepository
import com.example.potioncalc.domain.repo.Settings
import com.example.potioncalc.domain.repo.SettingsRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MarketUiState(val settings: Settings = Settings(), val refreshing: Boolean = false)

enum class MarketEvent { UPDATED, FAILED, RATE_LIMITED }

private const val AUTO_REFRESH_AFTER_MS = 30 * 60 * 1000L

class MarketViewModel(
    private val catalog: CatalogRepository,
    private val market: MarketRepository,
    private val settingsRepo: SettingsRepository,
) : ViewModel() {
    private val refreshing = MutableStateFlow(false)
    private val _events = MutableSharedFlow<MarketEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<MarketEvent> = _events

    val uiState: StateFlow<MarketUiState> = combine(settingsRepo.settings, refreshing) { s, r -> MarketUiState(s, r) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MarketUiState())

    init {
        // Тихое автообновление при запуске, если данные старше 30 минут.
        viewModelScope.launch {
            val s = settingsRepo.settings.first()
            val age = s.marketUpdatedAt?.let { System.currentTimeMillis() - it }
            if (s.useMarket && (age == null || age > AUTO_REFRESH_AFTER_MS)) refresh(silent = true)
        }
    }

    fun refresh(silent: Boolean = false) {
        if (refreshing.value) return
        viewModelScope.launch {
            refreshing.value = true
            val s = settingsRepo.settings.first()
            val potionIds = catalog.potions().flatMap { p -> (0..3).map { e -> marketItemId(p.id, e) } }
            val ids = catalog.ingredients().map { it.id } + potionIds
            market.refresh(s.server, ids, potionIds)
                .onSuccess {
                    settingsRepo.saveMarketUpdatedAt(System.currentTimeMillis())
                    if (!silent) _events.tryEmit(MarketEvent.UPDATED)
                }
                .onFailure { e ->
                    if (!silent) _events.tryEmit(if (e is RateLimitedException) MarketEvent.RATE_LIMITED else MarketEvent.FAILED)
                }
            refreshing.value = false
        }
    }

    fun setUseMarket(v: Boolean) { viewModelScope.launch { settingsRepo.saveUseMarket(v) } }
    /** Включает/выключает город в списке покупки. Последний выбранный город снять нельзя. */
    fun toggleBuyCity(c: String) {
        viewModelScope.launch {
            val next = settingsRepo.settings.first().buyCities.toggled(c)
            if (next.isNotEmpty()) settingsRepo.saveBuyCities(next)
        }
    }
    fun toggleSellCity(c: String) {
        viewModelScope.launch {
            val next = settingsRepo.settings.first().sellCities.toggled(c)
            if (next.isNotEmpty()) settingsRepo.saveSellCities(next)
        }
    }
    fun selectAllBuyCities() { viewModelScope.launch { settingsRepo.saveBuyCities(Cities.ALL.toSet()) } }
    fun selectAllSellCities() { viewModelScope.launch { settingsRepo.saveSellCities(Cities.ALL.toSet()) } }
    fun setSellMode(m: SellMode) { viewModelScope.launch { settingsRepo.saveSellMode(m) } }
    fun setServer(s: MarketServer) {
        viewModelScope.launch { settingsRepo.saveServer(s); refresh() }
    }
}

private fun Set<String>.toggled(city: String): Set<String> = if (city in this) this - city else this + city
