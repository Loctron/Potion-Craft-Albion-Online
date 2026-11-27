package com.example.potioncalc.domain.market

import com.example.potioncalc.domain.model.MarketHistory
import kotlin.math.roundToLong

/** Окно усреднения истории продаж, дни. */
const val HISTORY_DAYS = 7

/** Города с продажами реже этого порога (шт./день) не участвуют в выборе «лучшего города» — их цена ненадёжна. */
const val MIN_DAILY_SALES = 5.0

private const val DAY_MS = 24 * 60 * 60 * 1000L

/** Одна точка дневной истории: сколько штук продано и по какой средней цене. */
data class HistoryPoint(val count: Long, val avgPrice: Double, val atMs: Long?)

/**
 * Средняя цена реальных сделок за [days] последних дней (взвешена по количеству проданного)
 * и среднее число продаж в день. null — в окне не было сделок.
 */
fun summarizeHistory(
    itemId: String,
    city: String,
    points: List<HistoryPoint>,
    nowMs: Long,
    days: Int = HISTORY_DAYS,
): MarketHistory? {
    val from = nowMs - days * DAY_MS
    val window = points.filter { it.atMs != null && it.atMs > from && it.count > 0 && it.avgPrice > 0 }
    val total = window.sumOf { it.count }
    if (total <= 0) return null
    val avg = window.sumOf { it.avgPrice * it.count } / total
    return MarketHistory(
        itemId = itemId, city = city,
        avgPrice = avg.roundToLong(),
        dailySales = total.toDouble() / days,
        updatedAt = window.maxOf { it.atMs!! },
    )
}
