package com.example.potioncalc.ui.ingredients

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.potioncalc.R
import com.example.potioncalc.ui.components.AppCard
import com.example.potioncalc.ui.components.AppFilterChip
import com.example.potioncalc.ui.components.ItemIcon
import com.example.potioncalc.ui.components.PriceEditDialog
import com.example.potioncalc.ui.components.SearchField
import com.example.potioncalc.ui.components.Tag
import com.example.potioncalc.ui.components.TierBadge
import com.example.potioncalc.ui.components.TierChips
import com.example.potioncalc.ui.components.ageText
import com.example.potioncalc.ui.components.cityName
import com.example.potioncalc.ui.components.formatPrice
import com.example.potioncalc.ui.components.isStale
import com.example.potioncalc.ui.theme.Cream
import com.example.potioncalc.ui.theme.CreamChanged
import com.example.potioncalc.ui.theme.Green
import com.example.potioncalc.ui.theme.LineDark
import com.example.potioncalc.ui.theme.Red

@Composable
fun IngredientsScreen(vm: IngredientsViewModel, modifier: Modifier = Modifier) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmReset by rememberSaveable { mutableStateOf(false) }

    if (state.loading) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Red) }
        return
    }

    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 640.dp).fillMaxSize()) {
            // Шапка фильтров на тёмном фоне: «бумажные» карточки остаются только у предметов.
            Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SearchField(state.query, vm::onQuery, dark = true)
                TierChips(state.tier, state.tiers, vm::onTier, dark = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppFilterChip(state.onlyChanged, { vm.onOnlyChanged(!state.onlyChanged) }, stringResource(R.string.only_changed), dark = true)
                    Spacer(Modifier.weight(1f))
                    TextButton(
                        onClick = { confirmReset = true }, enabled = state.anyChanged,
                        colors = ButtonDefaults.textButtonColors(contentColor = Cream, disabledContentColor = Cream.copy(alpha = 0.4f)),
                    ) { Text(stringResource(R.string.reset_all)) }
                }
                HorizontalDivider(color = LineDark)
            }
            if (state.rows.isEmpty()) Text(stringResource(R.string.empty_search), Modifier.padding(24.dp))
            LazyColumn(
                Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(state.rows, key = { it.ingredient.id }) { row ->
                    IngredientRow(row, onEdit = { editingId = row.ingredient.id }, onReset = { vm.resetPrice(row.ingredient.id) })
                }
            }
        }
    }

    editingId?.let { id ->
        state.rows.firstOrNull { it.ingredient.id == id }?.let { row ->
            PriceEditDialog(
                itemName = row.ingredient.name, currentPrice = row.effectivePrice,
                defaultPrice = row.ingredient.defaultPrice, canReset = row.changed,
                onSave = { vm.setPrice(id, it); editingId = null },
                onReset = { vm.resetPrice(id); editingId = null },
                onDismiss = { editingId = null },
            )
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text(stringResource(R.string.reset_all_title), style = MaterialTheme.typography.titleLarge) },
            text = { Text(stringResource(R.string.reset_all_text)) },
            confirmButton = { TextButton(onClick = { vm.resetAll(); confirmReset = false }) { Text(stringResource(R.string.confirm_reset)) } },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun IngredientRow(row: IngredientRowUi, onEdit: () -> Unit, onReset: () -> Unit) {
    val ing = row.ingredient
    val changed = row.changed
    val editCd = stringResource(R.string.edit_price_cd, ing.name)
    AppCard(
        container = if (changed) CreamChanged else MaterialTheme.colorScheme.surface,
        border = if (changed) BorderStroke(2.dp, Red) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 76.dp)
                .clickable(onClickLabel = editCd, onClick = onEdit).padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ItemIcon(ing.id, size = 48.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(ing.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TierBadge(ing.tier)
                    if (ing.isArtifact) Tag(stringResource(R.string.artifact_mark), Red)
                    if (changed) Tag(stringResource(R.string.changed), Red)
                }
                Text(
                    stringResource(R.string.labeled_value, stringResource(R.string.default_price), ing.defaultPrice?.let { formatPrice(it) } ?: "—"),
                    style = MaterialTheme.typography.bodySmall,
                )
                row.marketQuote?.let { q ->
                    Text(
                        stringResource(
                            R.string.market_price_line, q.city?.let { cityName(it) } ?: "—", formatPrice(q.price),
                            q.updatedAt?.let { ageText(it) } ?: "—",
                        ),
                        style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold,
                        color = if (isStale(q.updatedAt)) Red else Green,
                    )
                }
                if (changed) {
                    Text(
                        stringResource(R.string.labeled_value, stringResource(R.string.user_price), row.userPrice?.let { formatPrice(it) } ?: "—"),
                        style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold,
                    )
                }
            }
            Text(
                row.effectivePrice?.let { stringResource(R.string.money_value, formatPrice(it)) } ?: stringResource(R.string.price_not_set),
                style = MaterialTheme.typography.titleMedium,
            )
            if (changed) {
                IconButton(onClick = onReset) {
                    Icon(Icons.Default.Restore, contentDescription = stringResource(R.string.reset_price_cd, ing.name))
                }
            }
            IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, contentDescription = editCd) }
        }
    }
}
