package com.example.potioncalc

import com.example.potioncalc.data.net.MarketApiClient
import com.example.potioncalc.data.net.HistoryDto
import com.example.potioncalc.data.net.MarketPriceDto
import com.example.potioncalc.domain.market.HistoryPoint
import com.example.potioncalc.domain.market.MarketIndex
import com.example.potioncalc.domain.market.MarketPrefs
import com.example.potioncalc.domain.market.PriceResolver
import com.example.potioncalc.domain.market.marketItemId
import com.example.potioncalc.domain.market.parseApiDate
import com.example.potioncalc.domain.market.recipeLines
import com.example.potioncalc.domain.market.summarizeHistory
import com.example.potioncalc.domain.model.Cities
import com.example.potioncalc.domain.model.Ingredient
import com.example.potioncalc.domain.model.MarketHistory
import com.example.potioncalc.domain.model.MarketPrice
import com.example.potioncalc.domain.model.MarketServer
import com.example.potioncalc.domain.model.Potion
import com.example.potioncalc.domain.model.PriceSource
import com.example.potioncalc.domain.model.RecipeLine
import com.example.potioncalc.domain.model.SellMode
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class MarketPricingTest {
    private fun d(s: String) = BigDecimal(s)
    private val burdock = Ingredient("T4_BURDOCK", "Лопух", 4, false, d("100"))
    private val now = 1_700_000_000_000L

    private val index = MarketIndex(
        listOf(
            MarketPrice("T4_BURDOCK", "Caerleon", 120, now, 90, now),
            MarketPrice("T4_BURDOCK", "Martlock", 0, null, 0, null),          // нет ордеров
            MarketPrice("T4_POTION_HEAL@1", "Caerleon", 800, now, 700, now),
        )
    )

    @Test fun resolverPriority_userThenMarketThenDefault() {
        val prefs = MarketPrefs(true, setOf("Caerleon"), setOf("Caerleon"), SellMode.LISTING)
        val market = PriceResolver(emptyMap(), index, prefs).resolve(burdock)
        assertEquals(PriceSource.MARKET, market.source); assertEquals(d("120"), market.price)

        val user = PriceResolver(mapOf("T4_BURDOCK" to d("150")), index, prefs).resolve(burdock)
        assertEquals(PriceSource.USER, user.source); assertEquals(d("150"), user.price)

        val noOrders = PriceResolver(emptyMap(), index, prefs.copy(buyCities = setOf("Martlock"))).resolve(burdock)
        assertEquals(PriceSource.DEFAULT, noOrders.source); assertEquals(d("100"), noOrders.price)

        val off = PriceResolver(emptyMap(), index, prefs.copy(useMarket = false)).resolve(burdock)
        assertEquals(PriceSource.DEFAULT, off.source)
    }

    @Test fun sellModes() {
        val listing = PriceResolver(emptyMap(), index, MarketPrefs(true, setOf("Caerleon"), setOf("Caerleon"), SellMode.LISTING))
        assertEquals(d("800"), listing.potionQuote("T4_POTION_HEAL", 1)!!.price)
        val instant = PriceResolver(emptyMap(), index, MarketPrefs(true, setOf("Caerleon"), setOf("Caerleon"), SellMode.INSTANT))
        assertEquals(d("700"), instant.potionQuote("T4_POTION_HEAL", 1)!!.price)
        assertNull(instant.potionQuote("T4_POTION_HEAL", 0))      // нет данных для .0
    }

    private val multi = MarketIndex(
        listOf(
            MarketPrice("T4_BURDOCK", "Caerleon", 120, now, 90, now),
            MarketPrice("T4_BURDOCK", "Lymhurst", 95, now - 1000, 60, now),
            MarketPrice("T4_BURDOCK", "Thetford", 80, null, 0, null),
            MarketPrice("T4_BURDOCK", "Martlock", 0, null, 0, null),            // нет ордеров — игнорируется
            MarketPrice("T4_POTION_HEAL", "Caerleon", 800, now, 700, now),
            MarketPrice("T4_POTION_HEAL", "Bridgewatch", 900, now, 650, now),
            MarketPrice("T4_POTION_HEAL", "Brecilien", 850, now, 760, now),
        )
    )

    @Test fun multiCityBuy_takesCheapestAndReportsCity() {
        val all = Cities.ALL.toSet()
        val q = multi.buyQuote("T4_BURDOCK", all)!!
        assertEquals(d("80"), q.price); assertEquals("Thetford", q.city)

        val two = multi.buyQuote("T4_BURDOCK", setOf("Caerleon", "Lymhurst"))!!
        assertEquals(d("95"), two.price); assertEquals("Lymhurst", two.city)

        assertEquals("Caerleon", multi.buyQuote("T4_BURDOCK", setOf("Caerleon"))!!.city)
        assertNull(multi.buyQuote("T4_BURDOCK", setOf("Martlock")))               // в выбранном городе нет ордеров
        assertNull(multi.buyQuote("T4_BURDOCK", setOf("Martlock", "Fort Sterling")))
    }

    @Test fun multiCitySell_takesHighestPerMode() {
        val all = Cities.ALL.toSet()
        val listing = multi.sellQuote("T4_POTION_HEAL", all, SellMode.LISTING)!!
        assertEquals(d("900"), listing.price); assertEquals("Bridgewatch", listing.city)
        val instant = multi.sellQuote("T4_POTION_HEAL", all, SellMode.INSTANT)!!
        assertEquals(d("760"), instant.price); assertEquals("Brecilien", instant.city)
        assertEquals(d("800"), multi.sellQuote("T4_POTION_HEAL", setOf("Caerleon"), SellMode.LISTING)!!.price)
    }

    @Test fun tieBreak_prefersFresherThenListOrder() {
        val idx = MarketIndex(
            listOf(
                MarketPrice("X", "Martlock", 100, now - 5000, 0, null),
                MarketPrice("X", "Lymhurst", 100, now, 0, null),
                MarketPrice("Y", "Thetford", 100, now, 0, null),
                MarketPrice("Y", "Bridgewatch", 100, now, 0, null),
            )
        )
        assertEquals("Lymhurst", idx.buyQuote("X", Cities.ALL.toSet())!!.city)       // свежее
        assertEquals("Bridgewatch", idx.buyQuote("Y", Cities.ALL.toSet())!!.city)    // порядок Cities.ALL
    }

    @Test fun resolverUsesBestCityAcrossSelection() {
        val prefs = MarketPrefs(true, Cities.ALL.toSet(), Cities.ALL.toSet(), SellMode.LISTING)
        val r = PriceResolver(emptyMap(), multi, prefs)
        val rp = r.resolve(burdock)
        assertEquals(PriceSource.MARKET, rp.source); assertEquals(d("80"), rp.price); assertEquals("Thetford", rp.city)
        assertEquals("Bridgewatch", r.potionQuote("T4_POTION_HEAL", 0)!!.city)
        // ваша цена по-прежнему приоритетнее любого города
        assertEquals(PriceSource.USER, PriceResolver(mapOf("T4_BURDOCK" to d("150")), multi, prefs).resolve(burdock).source)
    }

    @Test fun citiesNormalize() {
        assertEquals(setOf("Caerleon"), Cities.normalize(emptyList()))                    // пустой выбор невозможен
        assertEquals(setOf("Martlock"), Cities.normalize(listOf("Martlock", "Nowhere")))  // мусор отбрасывается
        assertTrue(Cities.isAll(Cities.ALL.toSet()))
        assertEquals(7, Cities.ALL.size)
        assertEquals(
            setOf("Thetford", "Lymhurst", "Bridgewatch", "Martlock", "Fort Sterling", "Caerleon", "Brecilien"),
            Cities.ALL.toSet(),
        )
    }

    @Test fun enchantedItemIdAndExtractLine() {
        assertEquals("T4_POTION_HEAL", marketItemId("T4_POTION_HEAL", 0))
        assertEquals("T4_POTION_HEAL@2", marketItemId("T4_POTION_HEAL", 2))
        val p = Potion("T4_POTION_HEAL", "Эликсир здоровья", 4, false, 5, 15, listOf(RecipeLine("T4_BURDOCK", 24)))
        assertEquals(1, recipeLines(p, 0).size)
        assertEquals(RecipeLine("T1_ALCHEMY_EXTRACT_LEVEL3", 15), recipeLines(p, 3).last())
    }

    @Test fun apiDates() {
        assertEquals(1_714_566_896_000L, parseApiDate("2024-05-01T12:34:56"))
        assertEquals(1_714_566_896_000L, parseApiDate("2024-05-01T12:34:56Z"))
        assertNull(parseApiDate("0001-01-01T00:00:00"))           // «нет данных»
        assertNull(parseApiDate("")); assertNull(parseApiDate(null)); assertNull(parseApiDate("мусор"))
    }

    @Test fun dtoParsesApiResponseWithSentinels() {
        val json = """[{"item_id":"T4_BURDOCK","city":"Caerleon","quality":1,"sell_price_min":120,
            "sell_price_min_date":"2024-05-01T12:34:56","sell_price_max":130,"sell_price_max_date":"0001-01-01T00:00:00",
            "buy_price_min":0,"buy_price_min_date":"0001-01-01T00:00:00","buy_price_max":90,"buy_price_max_date":"2024-05-01T10:00:00"}]"""
        val dto = Json { ignoreUnknownKeys = true }.decodeFromString<List<MarketPriceDto>>(json).single()
        assertEquals(120, dto.sellPriceMin); assertEquals(90, dto.buyPriceMax)
        assertNotNull(parseApiDate(dto.sellPriceMinDate))
    }

    @Test fun urlsAreChunkedUnderLimit() {
        val ids = (1..400).map { "T4_POTION_SOMETHING_$it@3" }
        val chunks = MarketApiClient.chunk(ids, 3000)
        assertTrue(chunks.size > 1)
        assertEquals(ids, chunks.flatten())
        chunks.forEach { assertTrue(MarketApiClient.buildUrl(MarketServer.EUROPE, it).length < 4096) }
        assertEquals(
            "https://europe.albion-online-data.com/api/v2/stats/prices/T4_BAG,T5_BAG.json?qualities=1",
            MarketApiClient.buildUrl(MarketServer.EUROPE, listOf("T4_BAG", "T5_BAG")),
        )
    }

    // ---------- История продаж (средняя цена реальных сделок) ----------

    /** Сценарий из жалобы: малое кислотное зелье, в одном городе висит завышенный ордер 12 259. */
    private val acid = "T3_POTION_ACID"
    private val acidPrices = MarketIndex(
        prices = listOf(
            MarketPrice(acid, "Bridgewatch", 12_259, now, 0, null),     // завышенный ордер
            MarketPrice(acid, "Lymhurst", 4_100, now, 0, null),
            MarketPrice(acid, "Caerleon", 1_500, now, 0, null),
        ),
        history = listOf(
            MarketHistory(acid, "Brecilien", 2_938, 10.0, now),
            MarketHistory(acid, "Bridgewatch", 6_800, 145.0, now),
            MarketHistory(acid, "Caerleon", 1_233, 1.0, now),
            MarketHistory(acid, "Fort Sterling", 3_427, 247.3, now),
            MarketHistory(acid, "Lymhurst", 3_747, 220.5, now),
            MarketHistory(acid, "Martlock", 2_851, 366.5, now),
            MarketHistory(acid, "Thetford", 3_447, 241.6, now),
        ),
    )

    @Test fun averageMode_ignoresInflatedListingOrder() {
        val all = Cities.ALL.toSet()
        // Режим «Ордер» берёт самый высокий из минимальных ордеров — именно он давал ~2× завышение.
        assertEquals(d("12259"), acidPrices.sellQuote(acid, all, SellMode.LISTING)!!.price)
        // Средняя цена сделок — реальная цена рынка.
        val avg = acidPrices.sellQuote(acid, all, SellMode.AVERAGE)!!
        assertEquals(d("6800"), avg.price); assertEquals("Bridgewatch", avg.city)
    }

    @Test fun averageMode_skipsIlliquidCities() {
        val idx = MarketIndex(
            emptyList(),
            listOf(
                MarketHistory("X", "Caerleon", 20_000, 1.0, now),      // 1 продажа в день — не показатель
                MarketHistory("X", "Lymhurst", 3_000, 50.0, now),
            ),
        )
        assertEquals(d("3000"), idx.sellQuote("X", Cities.ALL.toSet(), SellMode.AVERAGE)!!.price)
        // Если ликвидных городов нет — берём город с наибольшим числом продаж.
        val thin = MarketIndex(
            emptyList(),
            listOf(MarketHistory("Y", "Caerleon", 900, 1.0, now), MarketHistory("Y", "Martlock", 700, 3.0, now)),
        )
        assertEquals("Martlock", thin.sellQuote("Y", Cities.ALL.toSet(), SellMode.AVERAGE)!!.city)
        assertNull(thin.sellQuote("Z", Cities.ALL.toSet(), SellMode.AVERAGE))                  // нет истории
        assertNull(idx.sellQuote("X", setOf("Martlock"), SellMode.AVERAGE))                    // нет истории в городе
    }

    @Test fun summarizeHistory_weightedAverageOverWindow() {
        val day = 24 * 60 * 60 * 1000L
        val pts = listOf(
            HistoryPoint(10, 1000.0, now - 1 * day),
            HistoryPoint(30, 2000.0, now - 2 * day),
            HistoryPoint(500, 9999.0, now - 10 * day),                // старше окна — игнорируется
            HistoryPoint(0, 5000.0, now - 3 * day),                   // нет продаж — игнорируется
            HistoryPoint(5, 5000.0, null),                            // без даты — игнорируется
        )
        val h = summarizeHistory("X", "Caerleon", pts, now, days = 7)!!
        assertEquals(1_750L, h.avgPrice)                              // (10·1000 + 30·2000) / 40
        assertEquals(40.0 / 7, h.dailySales, 1e-9)
        assertEquals(now - 1 * day, h.updatedAt)
        assertNull(summarizeHistory("X", "Caerleon", emptyList(), now))
        assertNull(summarizeHistory("X", "Caerleon", listOf(HistoryPoint(5, 100.0, now - 30 * day)), now))
    }

    @Test fun historyDtoParsesAndUrl() {
        val json = """[{"location":"Caerleon","item_id":"T3_POTION_ACID","quality":1,
            "data":[{"item_count":112,"avg_price":3500,"timestamp":"2026-11-18T00:00:00"},
                    {"item_count":80,"avg_price":3499.5,"timestamp":"2026-11-19T00:00:00"}]}]"""
        val dto = Json { ignoreUnknownKeys = true }.decodeFromString<List<HistoryDto>>(json).single()
        assertEquals("Caerleon", dto.location); assertEquals(2, dto.data.size); assertEquals(112L, dto.data[0].itemCount)
        assertNotNull(parseApiDate(dto.data[0].timestamp))
        assertEquals(
            "https://europe.albion-online-data.com/api/v2/stats/history/T4_BAG,T5_BAG.json?time-scale=24&qualities=1",
            MarketApiClient.buildHistoryUrl(MarketServer.EUROPE, listOf("T4_BAG", "T5_BAG")),
        )
        val ids = (1..200).map { "T4_POTION_SOMETHING_$it@3" }
        MarketApiClient.chunk(ids, MarketApiClient.HISTORY_MAX_IDS_LENGTH).forEach {
            assertTrue(MarketApiClient.buildHistoryUrl(MarketServer.EUROPE, it).length < 4096)
        }
    }
}
