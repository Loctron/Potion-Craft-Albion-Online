package com.example.potioncalc.ui.seeds

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.potioncalc.R
import com.example.potioncalc.ui.components.AppCard
import com.example.potioncalc.ui.components.ItemIcon
import com.example.potioncalc.ui.components.SearchField
import com.example.potioncalc.ui.components.TierBadge
import com.example.potioncalc.ui.components.formatPrice
import com.example.potioncalc.ui.theme.Cream
import com.example.potioncalc.ui.theme.LineDark
import com.example.potioncalc.ui.theme.OnAccent
import com.example.potioncalc.ui.theme.Red

/** Справочник семян: только чтение, поиск и сортировка по тиру. */
@Composable
fun SeedsScreen(vm: SeedsViewModel, modifier: Modifier = Modifier) {
    val state by vm.uiState.collectAsStateWithLifecycle()

    if (state.loading) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Red) }
        return
    }

    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 640.dp).fillMaxSize()) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.seeds_note), style = MaterialTheme.typography.bodyMedium, color = Cream.copy(alpha = 0.8f))
                HorizontalDivider(color = LineDark)
            }
            if (state.seeds.isEmpty()) Text(stringResource(R.string.empty_search), Modifier.padding(24.dp))
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.seeds, key = { it.id }) { seed ->
                    AppCard {
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ItemIcon(seed.id, size = 48.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(seed.name, style = MaterialTheme.typography.titleSmall)
                                TierBadge(seed.tier)
                            }
                            Text(stringResource(R.string.seed_price, formatPrice(seed.price)), style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
        }
    }
}
