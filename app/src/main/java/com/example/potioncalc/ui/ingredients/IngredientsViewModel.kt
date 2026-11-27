package com.example.potioncalc.ui.ingredients

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.potioncalc.domain.market.pricingFlow
import com.example.potioncalc.domain.model.Ingredient
import com.example.potioncalc.domain.model.MarketQuote
import com.example.potioncalc.domain.market.ResolvedPrice
import com.example.potioncalc.domain.model.PriceSource
import com.example.potioncalc.domain.repo.MarketRepository
import com.example.potioncalc.domain.repo.SettingsRepository
import com.example.potioncalc.domain.repo.CatalogRepository
import com.example.potioncalc.domain.repo.PriceRepository
import com.example.potioncalc.domain.usecase.SetUserPrice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal

data class IngredientRowUi(
    val ingredient: Ingredient,
    val userPrice: BigDecimal?,
    val resolved: ResolvedPrice,
    /** Рыночная цена покупки в выбранном городе (если рынок включён и есть данные). */
    val marketQuote: MarketQuote?,
) {
    val changed: Boolean get() = userPrice != null
    val effectivePrice: BigDecimal? get() = resolved.price
    val source: PriceSource get() = resolved.source
}

data class IngredientsUiState(
    val loading: Boolean = true,
    val query: String = "",
    val tier: Int? = null,
    val onlyChanged: Boolean = false,
    val tiers: List<Int> = emptyList(),
    val rows: List<IngredientRowUi> = emptyList(),
    val anyChanged: Boolean = false,
)

class IngredientsViewModel(
    private val catalogRepo: CatalogRepository,
    private val priceRepo: PriceRepository,
    marketRepo: MarketRepository,
    settingsRepo: SettingsRepository,
) : ViewModel() {
    private val setUserPrice = SetUserPrice(catalogRepo, priceRepo)
    private val all = MutableStateFlow<List<Ingredient>?>(null)
    private val query = MutableStateFlow("")
    private val tier = MutableStateFlow<Int?>(null)
    private val onlyChanged = MutableStateFlow(false)

    init { viewModelScope.launch { all.value = catalogRepo.ingredients() } }

    val uiState: StateFlow<IngredientsUiState> = combine(all, pricingFlow(priceRepo, marketRepo, settingsRepo), query, tier, onlyChanged) { list, pr, q, t, oc ->
        if (list == null) return@combine IngredientsUiState()
        val rows = list.map { ing ->
            val rp = pr.resolver.resolve(ing)
            IngredientRowUi(ing, if (rp.source == PriceSource.USER) rp.price else null, rp, pr.resolver.buyQuote(ing.id))
        }
        val filtered = rows.filter { r ->
            (q.isBlank() || r.ingredient.name.contains(q.trim(), ignoreCase = true)) &&
                (t == null || r.ingredient.tier == t) && (!oc || r.changed)
        }.sortedWith(compareBy({ it.ingredient.tier }, { it.ingredient.name }))
        IngredientsUiState(
            loading = false, query = q, tier = t, onlyChanged = oc,
            tiers = list.map { it.tier }.distinct().sorted(), rows = filtered, anyChanged = rows.any { it.changed }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), IngredientsUiState())

    fun onQuery(q: String) { query.value = q }
    fun onTier(t: Int?) { tier.value = t }
    fun onOnlyChanged(v: Boolean) { onlyChanged.update { v } }
    fun setPrice(id: String, price: BigDecimal) { viewModelScope.launch { setUserPrice(id, price) } }
    fun resetPrice(id: String) { viewModelScope.launch { priceRepo.resetPrice(id) } }
    fun resetAll() { viewModelScope.launch { priceRepo.resetAll() } }
}
