package com.example.potioncalc.domain.market

import com.example.potioncalc.domain.model.Cities
import com.example.potioncalc.domain.model.Ingredient
import com.example.potioncalc.domain.model.MarketHistory
import com.example.potioncalc.domain.model.MarketPrice
import com.example.potioncalc.domain.model.MarketQuote
import com.example.potioncalc.domain.model.Potion
import com.example.potioncalc.domain.model.PriceSource
import com.example.potioncalc.domain.model.RecipeLine
import com.example.potioncalc.domain.model.SellMode
import com.example.potioncalc.domain.repo.MarketRepository
import com.example.potioncalc.domain.repo.PriceRepository
import com.example.potioncalc.domain.repo.SettingsRepository
import com.example.potioncalc.domain.repo.toPrefs
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.math.BigDecimal

data class MarketPrefs(
    val useMarket: Boolean = true,
    /** Города покупки: для каждого ингредиента берётся самая низкая цена среди них. */
    val buyCities: Set<String> = setOf(Cities.DEFAULT),
    /** Города продажи: берётся самая высокая цена среди них. */
    val sellCities: Set<String> = setOf(Cities.DEFAULT),
    val sellMode: SellMode = SellMode.AVERAGE,
)

/** Индекс кэша рынка: (предмет, город) -> цены. */
class MarketIndex(prices: List<MarketPrice>, history: List<MarketHistory> = emptyList()) {
    private val byKey = prices.associateBy { it.itemId to it.city }
    private val historyByKey = history.associateBy { it.itemId to it.city }
    val isEmpty: Boolean = prices.isEmpty()

    /** Цена покупки «сразу»: минимальный ордер на продажу; из нескольких городов — самый дешёвый. */
    fun buyQuote(itemId: String, cities: Collection<String>): MarketQuote? =
        cities.mapNotNull { city ->
            val p = byKey[itemId to city] ?: return@mapNotNull null
            if (p.sellMin > 0) MarketQuote(BigDecimal.valueOf(p.sellMin), p.sellMinAt, city) else null
        }.bestBy(cheapest = true)

    /** Цена продажи: из нескольких городов — самая высокая. */
    fun sellQuote(itemId: String, cities: Collection<String>, mode: SellMode): MarketQuote? =
        if (mode == SellMode.AVERAGE) averageSellQuote(itemId, cities) else cities.mapNotNull { city ->
            val p = byKey[itemId to city] ?: return@mapNotNull null
            when (mode) {
                SellMode.AVERAGE -> null
                SellMode.LISTING -> if (p.sellMin > 0) MarketQuote(BigDecimal.valueOf(p.sellMin), p.sellMinAt, city) else null
                SellMode.INSTANT -> if (p.buyMax > 0) MarketQuote(BigDecimal.valueOf(p.buyMax), p.buyMaxAt, city) else null
            }
        }.bestBy(cheapest = false)

    /**
     * Средняя цена реальных сделок. Из нескольких городов берётся самая высокая среди «ликвидных»
     * (продаётся не меньше [MIN_DAILY_SALES] шт./день), чтобы редкая сделка не задирала цену.
     * Если ликвидных городов нет — берётся город с наибольшим числом продаж.
     */
    private fun averageSellQuote(itemId: String, cities: Collection<String>): MarketQuote? {
        val rows = cities.mapNotNull { historyByKey[itemId to it] }.filter { it.avgPrice > 0 }
        val pool = rows.filter { it.dailySales >= MIN_DAILY_SALES }
            .ifEmpty { listOfNotNull(rows.maxByOrNull { it.dailySales }) }
        return pool.map { MarketQuote(BigDecimal.valueOf(it.avgPrice), it.updatedAt, it.city) }.bestBy(cheapest = false)
    }

    /** При равной цене предпочитаем более свежие данные, затем — порядок [Cities.ALL] (детерминированно). */
    private fun List<MarketQuote>.bestBy(cheapest: Boolean): MarketQuote? {
        val byPrice = if (cheapest) compareBy<MarketQuote> { it.price } else compareByDescending<MarketQuote> { it.price }
        return sortedWith(
            byPrice.thenByDescending { it.updatedAt ?: Long.MIN_VALUE }.thenBy { Cities.ALL.indexOf(it.city ?: "") },
        ).firstOrNull()
    }
}

data class ResolvedPrice(val price: BigDecimal?, val source: PriceSource, val updatedAt: Long?, val city: String? = null)

/** Приоритет цены ингредиента: ваша цена → рынок (если включён) → цена по умолчанию. */
class PriceResolver(
    private val userPrices: Map<String, BigDecimal>,
    private val market: MarketIndex,
    val prefs: MarketPrefs,
) {
    val marketAvailable: Boolean get() = prefs.useMarket && !market.isEmpty

    fun buyQuote(ingredientId: String): MarketQuote? =
        if (prefs.useMarket) market.buyQuote(ingredientId, prefs.buyCities) else null

    fun resolve(ing: Ingredient): ResolvedPrice {
        userPrices[ing.id]?.let { return ResolvedPrice(it, PriceSource.USER, null) }
        buyQuote(ing.id)?.let { return ResolvedPrice(it.price, PriceSource.MARKET, it.updatedAt, it.city) }
        return ResolvedPrice(ing.defaultPrice, PriceSource.DEFAULT, null)
    }

    fun potionQuote(potionId: String, enchant: Int): MarketQuote? =
        if (prefs.useMarket) market.sellQuote(marketItemId(potionId, enchant), prefs.sellCities, prefs.sellMode) else null
}

data class Pricing(val resolver: PriceResolver, val prefs: MarketPrefs)

fun pricingFlow(prices: PriceRepository, market: MarketRepository, settings: SettingsRepository): Flow<Pricing> =
    combine(
        prices.userPrices,
        market.prices,
        market.history,
        settings.settings.map { it.toPrefs() }.distinctUntilChanged(),
    ) { user, m, h, prefs -> Pricing(PriceResolver(user, MarketIndex(m, h), prefs), prefs) }

fun marketItemId(potionId: String, enchant: Int) = if (enchant > 0) "$potionId@$enchant" else potionId

fun extractId(enchant: Int) = "T1_ALCHEMY_EXTRACT_LEVEL$enchant"

/** Состав партии: рецепт + экстракт для зачарования .1–.3. */
fun recipeLines(potion: Potion, enchant: Int): List<RecipeLine> =
    if (enchant > 0) potion.lines + RecipeLine(extractId(enchant), potion.enchantExtractQty) else potion.lines
