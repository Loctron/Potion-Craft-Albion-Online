package com.example.potioncalc.data.net

import com.example.potioncalc.domain.model.MarketServer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

@Serializable
data class MarketPriceDto(
    @SerialName("item_id") val itemId: String,
    val city: String = "",
    val quality: Int = 1,
    @SerialName("sell_price_min") val sellPriceMin: Long = 0,
    @SerialName("sell_price_min_date") val sellPriceMinDate: String? = null,
    @SerialName("buy_price_max") val buyPriceMax: Long = 0,
    @SerialName("buy_price_max_date") val buyPriceMaxDate: String? = null,
)

/** Точка дневной истории: item_count — продано штук, avg_price — средняя цена сделок за день. */
@Serializable
data class HistoryPointDto(
    @SerialName("item_count") val itemCount: Long = 0,
    @SerialName("avg_price") val avgPrice: Double = 0.0,
    val timestamp: String? = null,
)

@Serializable
data class HistoryDto(
    @SerialName("item_id") val itemId: String,
    val location: String = "",
    val quality: Int = 1,
    val data: List<HistoryPointDto> = emptyList(),
)

class RateLimitedException : IOException("HTTP 429")

/**
 * Клиент Albion Data Project: GET {host}/api/v2/stats/prices/{ids}.json?qualities=1
 * Лимиты API: 180 запросов в минуту; URL не длиннее 4096 символов, поэтому id режутся на пачки.
 * Города не фильтруем в запросе — кэшируем все и выбираем город в приложении без повторной загрузки.
 * Сжатие gzip HttpURLConnection включает и распаковывает сам.
 */
class MarketApiClient(private val json: Json = Json { ignoreUnknownKeys = true }) {

    suspend fun fetchPrices(server: MarketServer, itemIds: List<String>): List<MarketPriceDto> =
        withContext(Dispatchers.IO) {
            chunk(itemIds).flatMap { json.decodeFromString<List<MarketPriceDto>>(get(buildUrl(server, it))) }
        }

    /** История продаж по дням (time-scale=24). Ответы большие, поэтому пачки id короче, чем для цен. */
    suspend fun fetchHistory(server: MarketServer, itemIds: List<String>): List<HistoryDto> =
        withContext(Dispatchers.IO) {
            chunk(itemIds, HISTORY_MAX_IDS_LENGTH).flatMap { json.decodeFromString<List<HistoryDto>>(get(buildHistoryUrl(server, it))) }
        }

    private fun get(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 10_000
            conn.readTimeout = 60_000
            conn.setRequestProperty("User-Agent", "PotionCraft/1.1 (Android)")
            conn.setRequestProperty("Accept", "application/json")
            when (val code = conn.responseCode) {
                200 -> Unit
                429 -> throw RateLimitedException()
                else -> throw IOException("HTTP $code")
            }
            return conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        const val MAX_IDS_LENGTH = 3000
        const val HISTORY_MAX_IDS_LENGTH = 1200

        fun buildHistoryUrl(server: MarketServer, ids: List<String>) =
            "${server.host}/api/v2/stats/history/${ids.joinToString(",")}.json?time-scale=24&qualities=1"

        fun buildUrl(server: MarketServer, ids: List<String>) =
            "${server.host}/api/v2/stats/prices/${ids.joinToString(",")}.json?qualities=1"

        /** Режет список так, чтобы строка id в одной пачке не превышала [maxLen] символов. */
        fun chunk(ids: List<String>, maxLen: Int = MAX_IDS_LENGTH): List<List<String>> {
            val result = mutableListOf<List<String>>()
            var current = mutableListOf<String>()
            var len = 0
            for (id in ids.distinct()) {
                val add = id.length + 1
                if (current.isNotEmpty() && len + add > maxLen) {
                    result += current; current = mutableListOf(); len = 0
                }
                current += id; len += add
            }
            if (current.isNotEmpty()) result += current
            return result
        }
    }
}
