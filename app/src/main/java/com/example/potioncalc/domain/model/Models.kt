package com.example.potioncalc.domain.model

import java.math.BigDecimal

data class Ingredient(
    val id: String,
    val name: String,
    val tier: Int,
    val isArtifact: Boolean,
    val defaultPrice: BigDecimal?,
)

data class RecipeLine(val itemId: String, val qty: Int)

data class Potion(
    val id: String,
    val name: String,
    val tier: Int,
    val isArtifact: Boolean,
    val outputQty: Int,
    val enchantExtractQty: Int,
    val lines: List<RecipeLine>,
)

data class Seed(val id: String, val name: String, val tier: Int, val price: BigDecimal)

/** Строка расчёта: ингредиент, количество, цена за единицу (null = не задана). */
data class PricedLine(
    val itemId: String,
    val qty: Int,
    val unitPrice: BigDecimal?,
    val isArtifact: Boolean,
)

data class CalcInput(
    val lines: List<PricedLine>,
    val outputQty: Int,
    val returnRatePercent: BigDecimal,
    val salePrice: BigDecimal?,
    val taxPercent: BigDecimal,
)

data class CalcResult(
    val batchCost: BigDecimal,
    val unitCost: BigDecimal,
    val profitPerUnit: BigDecimal?,
    val profitPerBatch: BigDecimal?,
    val marginPercent: BigDecimal?,
    val breakEvenPrice: BigDecimal?,
)

// ---------- Рынок (Albion Data Project) ----------

enum class MarketServer(val host: String) {
    EUROPE("https://europe.albion-online-data.com"),
    AMERICAS("https://west.albion-online-data.com"),
    ASIA("https://east.albion-online-data.com"),
}

/**
 * AVERAGE — средняя цена реальных сделок за неделю (история); LISTING — минимальный ордер на продажу
 * (текущая цена «хотелки», может быть сильно выше реальной); INSTANT — максимальный ордер на покупку.
 */
enum class SellMode { AVERAGE, LISTING, INSTANT }

enum class PriceSource { USER, MARKET, DEFAULT }

object Cities {
    /** Названия в точности как в ответе API. */
    val ALL = listOf("Caerleon", "Bridgewatch", "Fort Sterling", "Lymhurst", "Martlock", "Thetford", "Brecilien")
    const val DEFAULT = "Caerleon"

    /** Оставляет только известные города; пустой набор заменяет на [DEFAULT] (хотя бы один город всегда выбран). */
    fun normalize(cities: Collection<String>): Set<String> =
        cities.filterTo(linkedSetOf()) { it in ALL }.ifEmpty { setOf(DEFAULT) }

    fun isAll(cities: Set<String>) = cities.containsAll(ALL)
}

/** Нули в API означают «нет ордеров». Даты — миллисекунды UTC либо null. */
data class MarketPrice(
    val itemId: String,
    val city: String,
    val sellMin: Long,
    val sellMinAt: Long?,
    val buyMax: Long,
    val buyMaxAt: Long?,
)

/** [city] — город, в котором найдена эта (лучшая среди выбранных) цена. */
data class MarketQuote(val price: BigDecimal, val updatedAt: Long?, val city: String? = null)

/** Итог истории продаж за [HISTORY_DAYS] дней: средняя цена сделок и среднее число продаж в день. */
data class MarketHistory(
    val itemId: String,
    val city: String,
    val avgPrice: Long,
    val dailySales: Double,
    val updatedAt: Long?,
)
