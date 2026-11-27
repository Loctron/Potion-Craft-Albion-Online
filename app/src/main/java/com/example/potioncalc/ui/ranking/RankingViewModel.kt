package com.example.potioncalc.ui.ranking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.potioncalc.domain.calc.calculate
import com.example.potioncalc.domain.market.Pricing
import com.example.potioncalc.domain.market.pricingFlow
import com.example.potioncalc.domain.market.recipeLines
import com.example.potioncalc.domain.model.CalcInput
import com.example.potioncalc.domain.model.Ingredient
import com.example.potioncalc.domain.model.Potion
import com.example.potioncalc.domain.model.PricedLine
import com.example.potioncalc.domain.parseDecimal
import com.example.potioncalc.domain.repo.CatalogRepository
import com.example.potioncalc.domain.repo.MarketRepository
import com.example.potioncalc.domain.repo.PriceRepository
import com.example.potioncalc.domain.repo.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.math.BigDecimal

enum class RankSort { BATCH, UNIT, MARGIN }

data class RankRow(
    val potion: Potion,
    val enchant: Int,
    val unitCost: BigDecimal,
    val salePrice: BigDecimal,
    val saleUpdatedAt: Long?,
    val saleCity: String?,
    val profitUnit: BigDecimal,
    val profitBatch: BigDecimal,
    val margin: BigDecimal?,
)

data class RankingUiState(
    val loading: Boolean = true,
    val enchant: Int = 0,
    val sort: RankSort = RankSort.BATCH,
    val tier: Int? = null,
    val rows: List<RankRow> = emptyList(),
    val noDataCount: Int = 0,
    val needRr: Boolean = false,
    val marketAvailable: Boolean = true,
    val sellCities: Set<String> = emptySet(),
)

private data class Catalog(val potions: List<Potion>, val ingredients: Map<String, Ingredient>)
private data class Controls(val enchant: Int, val sort: RankSort, val tier: Int?)
private data class Params(val rr: String, val tax: String)
private val MAX_PERCENT = BigDecimal(99)

/**
 * Рейтинг: прибыль крафта всех зелий по рыночным ценам (ингредиенты — самые дешёвые среди городов покупки,
 * зелье — самая высокая цена среди городов продажи). Возврат и налог берутся из калькулятора.
 */
class RankingViewModel(
    catalogRepo: CatalogRepository,
    priceRepo: PriceRepository,
    marketRepo: MarketRepository,
    settingsRepo: SettingsRepository,
) : ViewModel() {
    private val catalog = MutableStateFlow<Catalog?>(null)
    private val enchant = MutableStateFlow(0)
    private val sort = MutableStateFlow(RankSort.BATCH)
    private val tier = MutableStateFlow<Int?>(null)

    init {
        viewModelScope.launch {
            catalog.value = Catalog(catalogRepo.potions(), catalogRepo.ingredients().associateBy { it.id })
        }
    }

    private val controls = combine(enchant, sort, tier) { e, s, t -> Controls(e, s, t) }
    private val params = settingsRepo.settings.map { Params(it.rrText, it.taxText) }.distinctUntilChanged()

    val uiState: StateFlow<RankingUiState> = combine(
        catalog, pricingFlow(priceRepo, marketRepo, settingsRepo), params, controls,
    ) { cat, pr, p, c ->
        if (cat == null) RankingUiState() else build(cat, pr, p, c)
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RankingUiState())

    private fun build(cat: Catalog, pr: Pricing, p: Params, c: Controls): RankingUiState {
        val base = RankingUiState(
            loading = false, enchant = c.enchant, sort = c.sort, tier = c.tier,
            marketAvailable = pr.resolver.marketAvailable, sellCities = pr.prefs.sellCities,
        )
        val rr = parseDecimal(p.rr)?.takeIf { it <= MAX_PERCENT }
        val tax = parseDecimal(p.tax)?.takeIf { it <= MAX_PERCENT }
        if (rr == null || tax == null) return base.copy(needRr = true)
        if (!pr.resolver.marketAvailable) return base

        var missing = 0
        val rows = cat.potions.filter { c.tier == null || it.tier == c.tier }.mapNotNull { potion ->
            val priced = recipeLines(potion, c.enchant).map { l ->
                val ing = cat.ingredients[l.itemId]
                PricedLine(l.itemId, l.qty, ing?.let { pr.resolver.resolve(it).price }, ing?.isArtifact == true)
            }
            val sale = pr.resolver.potionQuote(potion.id, c.enchant)
            if (sale == null || priced.any { it.unitPrice == null }) { missing++; return@mapNotNull null }
            val r = calculate(CalcInput(priced, potion.outputQty, rr, sale.price, tax))
            RankRow(
                potion, c.enchant, r.unitCost, sale.price, sale.updatedAt, sale.city,
                r.profitPerUnit ?: BigDecimal.ZERO, r.profitPerBatch ?: BigDecimal.ZERO, r.marginPercent,
            )
        }
        val sorted = when (c.sort) {
            RankSort.BATCH -> rows.sortedByDescending { it.profitBatch }
            RankSort.UNIT -> rows.sortedByDescending { it.profitUnit }
            RankSort.MARGIN -> rows.sortedByDescending { it.margin ?: BigDecimal(-1_000_000) }
        }
        return base.copy(rows = sorted, noDataCount = missing)
    }

    fun onEnchant(e: Int) { enchant.value = e }
    fun onSort(s: RankSort) { sort.value = s }
    fun onTier(t: Int?) { tier.value = t }
}
