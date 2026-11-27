package com.example.potioncalc.ui.ranking

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.potioncalc.R
import com.example.potioncalc.domain.market.marketItemId
import com.example.potioncalc.ui.components.AppCard
import com.example.potioncalc.ui.components.AppFilterChip
import com.example.potioncalc.ui.components.ItemIcon
import com.example.potioncalc.ui.components.Tag
import com.example.potioncalc.ui.components.TierBadge
import com.example.potioncalc.ui.components.TierChips
import com.example.potioncalc.ui.components.ageText
import com.example.potioncalc.ui.components.cityName
import com.example.potioncalc.ui.components.formatPercent
import com.example.potioncalc.ui.components.formatSigned
import com.example.potioncalc.ui.components.formatSilver
import com.example.potioncalc.ui.components.isStale
import com.example.potioncalc.ui.theme.Cream
import com.example.potioncalc.ui.theme.Green
import com.example.potioncalc.ui.theme.LineDark
import com.example.potioncalc.ui.theme.Red
import java.math.BigDecimal

/** Рейтинг зелий по прибыли крафта на текущих рыночных ценах. Нажатие открывает зелье в калькуляторе. */
@Composable
fun RankingScreen(vm: RankingViewModel, onOpen: (potionId: String, enchant: Int) -> Unit, modifier: Modifier = Modifier) {
    val state by vm.uiState.collectAsStateWithLifecycle()

    if (state.loading) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Red) }
        return
    }

    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 640.dp).fillMaxSize()) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    (0..3).forEach { e ->
                        AppFilterChip(state.enchant == e, { vm.onEnchant(e) }, stringResource(R.string.enchant_level, e), dark = true)
                    }
                    Spacer(Modifier.width(8.dp))
                    AppFilterChip(state.sort == RankSort.BATCH, { vm.onSort(RankSort.BATCH) }, stringResource(R.string.rank_sort_batch), dark = true)
                    AppFilterChip(state.sort == RankSort.UNIT, { vm.onSort(RankSort.UNIT) }, stringResource(R.string.rank_sort_unit), dark = true)
                    AppFilterChip(state.sort == RankSort.MARGIN, { vm.onSort(RankSort.MARGIN) }, stringResource(R.string.rank_sort_margin), dark = true)
                }
                TierChips(state.tier, (3..8).toList(), vm::onTier, dark = true)
                HorizontalDivider(color = LineDark)
            }
            when {
                state.needRr -> Notice(stringResource(R.string.rank_need_rr))
                !state.marketAvailable -> Notice(stringResource(R.string.rank_no_market))
                else -> LazyColumn(
                    Modifier.weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(state.rows, key = { it.potion.id }) { row -> RankCard(row, onClick = { onOpen(row.potion.id, row.enchant) }) }
                    if (state.noDataCount > 0) {
                        item {
                            Text(
                                stringResource(R.string.rank_missing, state.noDataCount),
                                style = MaterialTheme.typography.bodyMedium, color = Cream.copy(alpha = 0.7f),
                                modifier = Modifier.padding(vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Notice(text: String) {
    Text(text, Modifier.padding(24.dp), style = MaterialTheme.typography.bodyLarge, color = Cream)
}

@Composable
private fun RankCard(row: RankRow, onClick: () -> Unit) {
    val loss = row.profitBatch.signum() < 0
    val color = if (loss) Red else Green
    val openCd = stringResource(R.string.rank_open_cd, row.potion.name)
    AppCard {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 80.dp).clickable(onClickLabel = openCd, onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ItemIcon(marketItemId(row.potion.id, row.enchant), size = 52.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(row.potion.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TierBadge(row.potion.tier)
                    if (row.enchant > 0) Tag(stringResource(R.string.enchant_level, row.enchant), Red)
                    Text(stringResource(R.string.rank_batch, row.potion.outputQty), style = MaterialTheme.typography.bodySmall)
                }
                Text(
                    stringResource(R.string.rank_costs, money(row.unitCost), money(row.salePrice)),
                    style = MaterialTheme.typography.bodySmall,
                )
                val saleCity = row.saleCity?.let { cityName(it) }
                val saleAge = row.saleUpdatedAt?.let { ageText(it) }
                val meta = when {
                    saleCity != null && saleAge != null -> stringResource(R.string.rank_sale_meta, saleCity, saleAge)
                    else -> saleCity ?: saleAge
                }
                if (meta != null) {
                    Text(
                        meta, style = MaterialTheme.typography.labelSmall,
                        color = if (isStale(row.saleUpdatedAt)) Red else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(stringResource(R.string.money_value, formatSigned(row.profitBatch)), style = MaterialTheme.typography.titleMedium, color = color)
                Text(stringResource(R.string.line_price, formatSigned(row.profitUnit)), style = MaterialTheme.typography.bodySmall, color = color)
                row.margin?.let { m ->
                    Text(
                        stringResource(R.string.percent_value, (if (m.signum() > 0) "+" else if (m.signum() < 0) "−" else "") + formatPercent(m.abs())),
                        style = MaterialTheme.typography.labelMedium, color = color,
                    )
                }
            }
        }
    }
}

@Composable
private fun money(v: BigDecimal) = formatSilver(v)
