package com.example.potioncalc.domain.repo

import com.example.potioncalc.domain.market.MarketPrefs
import com.example.potioncalc.domain.model.Cities
import com.example.potioncalc.domain.model.Ingredient
import com.example.potioncalc.domain.model.MarketHistory
import com.example.potioncalc.domain.model.MarketPrice
import com.example.potioncalc.domain.model.MarketServer
import com.example.potioncalc.domain.model.Potion
import com.example.potioncalc.domain.model.Seed
import com.example.potioncalc.domain.model.SellMode
import kotlinx.coroutines.flow.Flow
import java.math.BigDecimal

/** Статические данные из assets. Загружаются один раз и кэшируются в памяти. */
interface CatalogRepository {
    suspend fun potions(): List<Potion>
    suspend fun ingredients(): List<Ingredient>
    suspend fun seeds(): List<Seed>
}

interface PriceRepository {
    /** Только изменённые цены пользователя: item_id -> цена. */
    val userPrices: Flow<Map<String, BigDecimal>>
    /** true, если локальное хранилище было повреждено. */
    val storageCorrupted: Flow<Boolean>
    suspend fun setPrice(itemId: String, price: BigDecimal)
    suspend fun resetPrice(itemId: String)
    suspend fun resetAll()
}

interface MarketRepository {
    /** Кэш последней загрузки (все города из [Cities.ALL]). */
    val prices: Flow<List<MarketPrice>>
    /** Кэш истории продаж (средняя цена сделок и объём за неделю) по зельям. */
    val history: Flow<List<MarketHistory>>
    /**
     * Загружает цены ([itemIds]) и историю продаж ([historyIds]) и заменяет кэш.
     * Возвращает число сохранённых записей цен. Цены сохраняются, даже если история не загрузилась.
     */
    suspend fun refresh(server: MarketServer, itemIds: List<String>, historyIds: List<String>): Result<Int>
}

data class Settings(
    val rrText: String = "",
    val taxText: String = "6.5",
    val potionId: String? = null,
    val enchant: Int = 0,
    val server: MarketServer = MarketServer.EUROPE,
    val buyCities: Set<String> = setOf(Cities.DEFAULT),
    val sellCities: Set<String> = setOf(Cities.DEFAULT),
    val useMarket: Boolean = true,
    val sellMode: SellMode = SellMode.AVERAGE,
    val marketUpdatedAt: Long? = null,
)

fun Settings.toPrefs() = MarketPrefs(useMarket, buyCities, sellCities, sellMode)

interface SettingsRepository {
    val settings: Flow<Settings>
    suspend fun saveRr(value: String)
    suspend fun saveTax(value: String)
    suspend fun savePotion(id: String)
    suspend fun saveEnchant(level: Int)
    suspend fun saveServer(server: MarketServer)
    suspend fun saveBuyCities(cities: Set<String>)
    suspend fun saveSellCities(cities: Set<String>)
    suspend fun saveUseMarket(value: Boolean)
    suspend fun saveSellMode(mode: SellMode)
    suspend fun saveMarketUpdatedAt(value: Long)
}
