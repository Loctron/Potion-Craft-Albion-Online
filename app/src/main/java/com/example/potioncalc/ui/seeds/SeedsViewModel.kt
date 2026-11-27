package com.example.potioncalc.ui.seeds

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.potioncalc.domain.model.Seed
import com.example.potioncalc.domain.repo.CatalogRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SeedsUiState(
    val loading: Boolean = true,
    val query: String = "",
    val ascending: Boolean = true,
    val seeds: List<Seed> = emptyList(),
)

/** Справочник: только чтение, в расчётах не участвует. */
class SeedsViewModel(private val catalogRepo: CatalogRepository) : ViewModel() {
    private val all = MutableStateFlow<List<Seed>?>(null)
    private val query = MutableStateFlow("")
    private val ascending = MutableStateFlow(true)

    init { viewModelScope.launch { all.value = catalogRepo.seeds() } }

    val uiState: StateFlow<SeedsUiState> = combine(all, query, ascending) { list, q, asc ->
        if (list == null) return@combine SeedsUiState()
        val filtered = list.filter { q.isBlank() || it.name.contains(q.trim(), ignoreCase = true) }
        val sorted = if (asc) filtered.sortedBy { it.tier } else filtered.sortedByDescending { it.tier }
        SeedsUiState(loading = false, query = q, ascending = asc, seeds = sorted)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SeedsUiState())
}
