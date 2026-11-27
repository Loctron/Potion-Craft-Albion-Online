package com.example.potioncalc.ui.calculator

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.potioncalc.domain.calc.calculate
import com.example.potioncalc.domain.filterDecimalInput
import com.example.potioncalc.domain.market.Pricing
import com.example.potioncalc.domain.market.pricingFlow
import com.example.potioncalc.domain.market.recipeLines
import com.example.potioncalc.domain.model.CalcInput
import com.example.potioncalc.domain.model.CalcResult
import com.example.potioncalc.domain.model.Ingredient
import com.example.potioncalc.domain.model.MarketQuote
import com.example.potioncalc.domain.model.Potion
import com.example.potioncalc.domain.model.PriceSource
import com.example.potioncalc.domain.model.PricedLine
import com.example.potioncalc.domain.parseDecimal
import com.example.potioncalc.domain.repo.CatalogRepository
import com.example.potioncalc.domain.repo.MarketRepository
import com.example.potioncalc.domain.repo.PriceRepository
import com.example.potioncalc.domain.repo.SettingsRepository
import com.example.potioncalc.domain.usecase.SetUserPrice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal

data class LineUi(
    val itemId: String,
    val name: String,
    val qty: Int,
    val unitPrice: BigDecimal?,
    val sum: BigDecimal?,
    val defaultPrice: BigDecimal?,
    val isArtifact: Boolean,
    val changed: Boolean,
    val source: PriceSource = PriceSource.DEFAULT,
    val updatedAt: Long? = null,
    /** Город, где найдена лучшая рыночная цена (для источника MARKET). */
    val city: String? = null,
)

data class CalculatorUiState(
    val loading: Boolean = true,
    val potions: List<Potion> = emptyList(),
    val selected: Potion? = null,
    val enchant: Int = 0,
    val rrText: String = "",
    val taxText: String = "",
    val saleText: String = "",
    val rrError: Boolean = false,
    val taxError: Boolean = false,
    val saleError: Boolean = false,
    val lines: List<LineUi> = emptyList(),
    val missingPrice: Boolean = false,
    val result: CalcResult? = null,
    val outputQty: Int = 0,
    /** Рыночная цена продажи выбранного зелья (с учётом зачарования, города и способа продажи). */
    val marketSale: MarketQuote? = null,
    /** true — поле цены пусто и расчёт идёт по рыночной цене. */
    val saleFromMarket: Boolean = false,
)

private data class Inputs(
    val rrText: String = "",
    val taxText: String = "6.5",
    val potionId: String? = null,
    val enchant: Int = 0,
)

private data class Catalog(val potions: List<Potion>, val ingredients: Map<String, Ingredient>)

private const val DEFAULT_POTION = "T4_POTION_HEAL"
private const val KEY_SALE = "sale_price"
private val MAX_PERCENT = BigDecimal(99)

class CalculatorViewModel(
    private val catalogRepo: CatalogRepository,
    private val priceRepo: PriceRepository,
    marketRepo: MarketRepository,
    private val settingsRepo: SettingsRepository,
    private val handle: SavedStateHandle,
) : ViewModel() {

    private val setUserPrice = SetUserPrice(catalogRepo, priceRepo)
    private val inputs = MutableStateFlow(Inputs())
    private val catalog = MutableStateFlow<Catalog?>(null)
    private val saleText = handle.getStateFlow(KEY_SALE, "")
    private val pricing = pricingFlow(priceRepo, marketRepo, settingsRepo)

    init {
        viewModelScope.launch {
            val potions = catalogRepo.potions()
            val ingredients = catalogRepo.ingredients().associateBy { it.id }
            val s = settingsRepo.settings.first()
            inputs.value = Inputs(
                rrText = s.rrText, taxText = s.taxText, enchant = s.enchant,
                potionId = s.potionId?.takeIf { id -> potions.any { it.id == id } }
                    ?: potions.firstOrNull { it.id == DEFAULT_POTION }?.id ?: potions.firstOrNull()?.id,
            )
            catalog.value = Catalog(potions, ingredients)
        }
    }

    val uiState: StateFlow<CalculatorUiState> = combine(inputs, saleText, catalog, pricing) { inp, sale, cat, pr ->
        if (cat == null) CalculatorUiState(loading = true) else buildState(inp, sale, cat, pr)
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CalculatorUiState())

    private fun buildState(inp: Inputs, sale: String, cat: Catalog, pr: Pricing): CalculatorUiState {
        val potion = cat.potions.firstOrNull { it.id == inp.potionId }
        val rr = parseDecimal(inp.rrText)?.takeIf { it <= MAX_PERCENT }
        val tax = parseDecimal(inp.taxText)?.takeIf { it <= MAX_PERCENT }
        val saleBlank = sale.isBlank()
        val typedSale = parseDecimal(sale)?.takeIf { it.signum() > 0 }
        val saleError = !saleBlank && typedSale == null

        val marketSale = potion?.let { pr.resolver.potionQuote(it.id, inp.enchant) }
        // Пустое поле → рыночная цена (если есть); введённая вручную цена всегда приоритетнее.
        val salePrice = when {
            saleError -> null
            saleBlank -> marketSale?.price
            else -> typedSale
        }

        val base = CalculatorUiState(
            loading = false, potions = cat.potions, selected = potion, enchant = inp.enchant,
            rrText = inp.rrText, taxText = inp.taxText, saleText = sale,
            rrError = rr == null, taxError = tax == null, saleError = saleError,
            outputQty = potion?.outputQty ?: 0,
            marketSale = marketSale, saleFromMarket = saleBlank && marketSale != null,
        )
        if (potion == null) return base

        val lines = recipeLines(potion, inp.enchant).mapNotNull { l ->
            val ing = cat.ingredients[l.itemId] ?: return@mapNotNull null
            val rp = pr.resolver.resolve(ing)
            LineUi(
                itemId = l.itemId, name = ing.name, qty = l.qty, unitPrice = rp.price,
                sum = rp.price?.multiply(BigDecimal(l.qty)), defaultPrice = ing.defaultPrice,
                isArtifact = ing.isArtifact, changed = rp.source == PriceSource.USER,
                source = rp.source, updatedAt = rp.updatedAt, city = rp.city,
            )
        }
        val missing = lines.any { it.unitPrice == null }
        val state = base.copy(lines = lines, missingPrice = missing)
        if (rr == null || tax == null || missing) return state   // расчёт не выполняется

        val result = calculate(
            CalcInput(
                lines = lines.map { PricedLine(it.itemId, it.qty, it.unitPrice, it.isArtifact) },
                outputQty = potion.outputQty, returnRatePercent = rr,
                salePrice = salePrice, taxPercent = tax,
            )
        )
        return state.copy(result = result)
    }

    fun onPotion(id: String) {
        inputs.update { it.copy(potionId = id) }
        viewModelScope.launch { settingsRepo.savePotion(id) }
    }

    fun onEnchant(level: Int) {
        inputs.update { it.copy(enchant = level) }
        viewModelScope.launch { settingsRepo.saveEnchant(level) }
    }

    fun onRr(text: String) {
        val t = filterDecimalInput(text)
        inputs.update { it.copy(rrText = t) }
        viewModelScope.launch { settingsRepo.saveRr(t) }
    }

    fun onTax(text: String) {
        val t = filterDecimalInput(text)
        inputs.update { it.copy(taxText = t) }
        viewModelScope.launch { settingsRepo.saveTax(t) }
    }

    fun onSale(text: String) { handle[KEY_SALE] = filterDecimalInput(text) }

    fun setPrice(itemId: String, price: BigDecimal) { viewModelScope.launch { setUserPrice(itemId, price) } }
    fun resetPrice(itemId: String) { viewModelScope.launch { priceRepo.resetPrice(itemId) } }
}
