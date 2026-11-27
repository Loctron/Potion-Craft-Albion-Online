package com.example.potioncalc.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.potioncalc.domain.model.Cities
import com.example.potioncalc.domain.model.MarketServer
import com.example.potioncalc.domain.model.SellMode
import com.example.potioncalc.domain.repo.Settings
import com.example.potioncalc.domain.repo.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "settings",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

class SettingsDataStore(context: Context) : SettingsRepository {
    private val store = context.applicationContext.dataStore
    private val rrKey = stringPreferencesKey("last_rr")
    private val taxKey = stringPreferencesKey("last_tax")
    private val potionKey = stringPreferencesKey("last_potion")
    private val enchantKey = intPreferencesKey("last_enchant")
    private val serverKey = stringPreferencesKey("market_server")
    private val buyCityKey = stringPreferencesKey("market_buy_city")
    private val sellCityKey = stringPreferencesKey("market_sell_city")
    // Наборы городов (версия с мультивыбором). Старые ключи читаем для миграции выбора пользователя.
    private val buyCitiesKey = stringSetPreferencesKey("market_buy_cities")
    private val sellCitiesKey = stringSetPreferencesKey("market_sell_cities")
    private val useMarketKey = booleanPreferencesKey("market_use")
    private val sellModeKey = stringPreferencesKey("market_sell_mode")
    private val updatedKey = longPreferencesKey("market_updated_at")

    private val _corrupted = MutableStateFlow(false)
    val corrupted: StateFlow<Boolean> = _corrupted

    override val settings: Flow<Settings> = store.data
        .catch { e ->
            if (e is IOException) { _corrupted.value = true; emit(emptyPreferences()) } else throw e
        }
        .map { p ->
            Settings(
                rrText = p[rrKey] ?: "",
                taxText = p[taxKey] ?: "6.5",
                potionId = p[potionKey],
                enchant = (p[enchantKey] ?: 0).coerceIn(0, 3),
                server = MarketServer.entries.firstOrNull { it.name == p[serverKey] } ?: MarketServer.EUROPE,
                buyCities = readCities(p[buyCitiesKey], p[buyCityKey]),
                sellCities = readCities(p[sellCitiesKey], p[sellCityKey]),
                useMarket = p[useMarketKey] ?: true,
                sellMode = SellMode.entries.firstOrNull { it.name == p[sellModeKey] } ?: SellMode.AVERAGE,
                marketUpdatedAt = p[updatedKey],
            )
        }

    override suspend fun saveRr(value: String) { store.edit { it[rrKey] = value } }
    override suspend fun saveTax(value: String) { store.edit { it[taxKey] = value } }
    override suspend fun savePotion(id: String) { store.edit { it[potionKey] = id } }
    override suspend fun saveEnchant(level: Int) { store.edit { it[enchantKey] = level } }
    override suspend fun saveServer(server: MarketServer) { store.edit { it[serverKey] = server.name } }
    override suspend fun saveBuyCities(cities: Set<String>) { store.edit { it[buyCitiesKey] = Cities.normalize(cities) } }
    override suspend fun saveSellCities(cities: Set<String>) { store.edit { it[sellCitiesKey] = Cities.normalize(cities) } }

    private fun readCities(set: Set<String>?, legacy: String?): Set<String> = when {
        set != null -> Cities.normalize(set)
        legacy != null -> Cities.normalize(listOf(legacy))
        else -> setOf(Cities.DEFAULT)
    }
    override suspend fun saveUseMarket(value: Boolean) { store.edit { it[useMarketKey] = value } }
    override suspend fun saveSellMode(mode: SellMode) { store.edit { it[sellModeKey] = mode.name } }
    override suspend fun saveMarketUpdatedAt(value: Long) { store.edit { it[updatedKey] = value } }
}
