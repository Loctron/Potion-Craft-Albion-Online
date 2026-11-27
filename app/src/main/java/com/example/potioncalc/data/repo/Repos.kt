package com.example.potioncalc.data.repo

import com.example.potioncalc.data.asset.AssetDataSource
import com.example.potioncalc.data.db.UserPriceDao
import com.example.potioncalc.data.db.UserPriceEntity
import com.example.potioncalc.domain.model.Ingredient
import com.example.potioncalc.domain.model.Potion
import com.example.potioncalc.domain.model.Seed
import com.example.potioncalc.domain.repo.CatalogRepository
import com.example.potioncalc.domain.repo.PriceRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.math.BigDecimal

class CatalogRepositoryImpl(private val assets: AssetDataSource) : CatalogRepository {
    private val mutex = Mutex()
    private var potions: List<Potion>? = null
    private var ingredients: List<Ingredient>? = null
    private var seeds: List<Seed>? = null

    override suspend fun potions(): List<Potion> = mutex.withLock {
        potions ?: withContext(Dispatchers.IO) { assets.potions() }.also { potions = it }
    }

    override suspend fun ingredients(): List<Ingredient> = mutex.withLock {
        ingredients ?: withContext(Dispatchers.IO) { assets.ingredients() }.also { ingredients = it }
    }

    override suspend fun seeds(): List<Seed> = mutex.withLock {
        seeds ?: withContext(Dispatchers.IO) { assets.seeds() }.also { seeds = it }
    }
}

class PriceRepositoryImpl(private val dao: UserPriceDao) : PriceRepository {
    private val _corrupted = MutableStateFlow(false)
    override val storageCorrupted: StateFlow<Boolean> = _corrupted

    override val userPrices: Flow<Map<String, BigDecimal>> = dao.observeAll()
        .map { rows -> rows.associate { it.itemId to BigDecimal.valueOf(it.price, 2) } }
        .catch { _corrupted.value = true; emit(emptyMap()) }   // работаем на ценах по умолчанию

    override suspend fun setPrice(itemId: String, price: BigDecimal) {
        val hundredths = price.movePointRight(2).setScale(0, java.math.RoundingMode.HALF_UP).longValueExact()
        runCatching { dao.upsert(UserPriceEntity(itemId, hundredths)) }.onFailure { _corrupted.value = true }
    }

    override suspend fun resetPrice(itemId: String) {
        runCatching { dao.delete(itemId) }.onFailure { _corrupted.value = true }
    }

    override suspend fun resetAll() {
        runCatching { dao.deleteAll() }.onFailure { _corrupted.value = true }
    }
}

class MarketRepositoryImpl(
    private val dao: com.example.potioncalc.data.db.MarketPriceDao,
    private val historyDao: com.example.potioncalc.data.db.MarketHistoryDao,
    private val api: com.example.potioncalc.data.net.MarketApiClient,
) : com.example.potioncalc.domain.repo.MarketRepository {

    override val prices: Flow<List<com.example.potioncalc.domain.model.MarketPrice>> = dao.observeAll()
        .map { rows -> rows.map { com.example.potioncalc.domain.model.MarketPrice(it.itemId, it.city, it.sellMin, it.sellMinAt, it.buyMax, it.buyMaxAt) } }
        .catch { emit(emptyList()) }

    override val history: Flow<List<com.example.potioncalc.domain.model.MarketHistory>> = historyDao.observeAll()
        .map { rows -> rows.map { com.example.potioncalc.domain.model.MarketHistory(it.itemId, it.city, it.avgPrice, it.dailySales, it.updatedAt) } }
        .catch { emit(emptyList()) }

    override suspend fun refresh(
        server: com.example.potioncalc.domain.model.MarketServer,
        itemIds: List<String>,
        historyIds: List<String>,
    ): Result<Int> = runCatching {
        val rows = api.fetchPrices(server, itemIds)
            .filter { it.city in com.example.potioncalc.domain.model.Cities.ALL }
            .sortedBy { it.quality }
            .distinctBy { it.itemId to it.city }
            .map {
                com.example.potioncalc.data.db.MarketPriceEntity(
                    itemId = it.itemId, city = it.city,
                    sellMin = it.sellPriceMin.coerceAtLeast(0),
                    sellMinAt = com.example.potioncalc.domain.market.parseApiDate(it.sellPriceMinDate),
                    buyMax = it.buyPriceMax.coerceAtLeast(0),
                    buyMaxAt = com.example.potioncalc.domain.market.parseApiDate(it.buyPriceMaxDate),
                )
            }
        if (rows.isEmpty()) throw java.io.IOException("empty response")
        dao.replaceAll(rows)

        // История — отдельным шагом: цены уже сохранены, а при ошибке истории останется прежний кэш.
        val now = System.currentTimeMillis()
        val history = api.fetchHistory(server, historyIds)
            .filter { it.location in com.example.potioncalc.domain.model.Cities.ALL && it.quality == 1 }
            .groupBy { it.itemId to it.location }
            .mapNotNull { (key, list) ->
                com.example.potioncalc.domain.market.summarizeHistory(
                    itemId = key.first, city = key.second, nowMs = now,
                    points = list.flatMap { dto ->
                        dto.data.map {
                            com.example.potioncalc.domain.market.HistoryPoint(
                                it.itemCount, it.avgPrice, com.example.potioncalc.domain.market.parseApiDate(it.timestamp),
                            )
                        }
                    },
                )
            }
            .map { com.example.potioncalc.data.db.MarketHistoryEntity(it.itemId, it.city, it.avgPrice, it.dailySales, it.updatedAt) }
        if (history.isNotEmpty()) historyDao.replaceAll(history)
        rows.size
    }
}
