package com.example.potioncalc.ui.calculator

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.potioncalc.R
import com.example.potioncalc.domain.market.marketItemId
import com.example.potioncalc.domain.model.PriceSource
import com.example.potioncalc.ui.components.AppCard
import com.example.potioncalc.ui.components.DecimalField
import com.example.potioncalc.ui.components.ItemIcon
import com.example.potioncalc.ui.components.PriceEditDialog
import com.example.potioncalc.ui.components.TierBadge
import com.example.potioncalc.ui.components.ageText
import com.example.potioncalc.ui.components.cityName
import com.example.potioncalc.ui.components.formatPercent
import com.example.potioncalc.ui.components.formatPrice
import com.example.potioncalc.ui.components.formatQty
import com.example.potioncalc.ui.components.formatSigned
import com.example.potioncalc.ui.components.formatSilver
import com.example.potioncalc.ui.components.isStale
import com.example.potioncalc.ui.theme.Green
import com.example.potioncalc.ui.theme.Red
import java.math.BigDecimal

@Composable
fun CalculatorScreen(vm: CalculatorViewModel, modifier: Modifier = Modifier) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    var showPicker by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }

    if (state.loading) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Red) }
        return
    }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val wide = maxWidth >= 840.dp
        if (wide) {
            // Планшет: ввод слева, результат справа (всегда развёрнут).
            Row(Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    inputItems(state, vm, onPick = { showPicker = true }, onEdit = { editingId = it })
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) { ResultCard(state, collapsible = false) }
            }
        } else {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                LazyColumn(
                    Modifier.weight(1f).widthIn(max = 640.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) { inputItems(state, vm, onPick = { showPicker = true }, onEdit = { editingId = it }) }
                // Карточка результата закреплена внизу и по умолчанию свёрнута до главных чисел.
                ResultCard(state, Modifier.widthIn(max = 640.dp).padding(start = 16.dp, end = 16.dp, bottom = 8.dp))
            }
        }
    }

    if (showPicker) {
        PotionPickerSheet(
            potions = state.potions, selectedId = state.selected?.id,
            onSelect = { vm.onPotion(it); showPicker = false },
            onDismiss = { showPicker = false },
        )
    }

    editingId?.let { id ->
        state.lines.firstOrNull { it.itemId == id }?.let { line ->
            PriceEditDialog(
                itemName = line.name, currentPrice = line.unitPrice, defaultPrice = line.defaultPrice,
                canReset = line.changed,
                onSave = { vm.setPrice(id, it); editingId = null },
                onReset = { vm.resetPrice(id); editingId = null },
                onDismiss = { editingId = null },
            )
        }
    }
}

private fun LazyListScope.inputItems(
    state: CalculatorUiState,
    vm: CalculatorViewModel,
    onPick: () -> Unit,
    onEdit: (String) -> Unit,
) {
    item { SelectionCard(state, onPick, vm::onEnchant) }
    item { ParamsCard(state, vm) }
    item { CompositionCard(state, onEdit) }
}

@Composable
private fun SelectionCard(state: CalculatorUiState, onPick: () -> Unit, onEnchant: (Int) -> Unit) {
    AppCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.potion), style = MaterialTheme.typography.labelLarge)
            val shape = RoundedCornerShape(12.dp)
            Row(
                Modifier.fillMaxWidth().heightIn(min = 64.dp).clip(shape)
                    .border(1.dp, MaterialTheme.colorScheme.outline, shape)
                    .clickable(onClick = onPick).padding(start = 8.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val p = state.selected
                if (p != null) {
                    ItemIcon(marketItemId(p.id, state.enchant), size = 48.dp)
                    Spacer(Modifier.width(12.dp))
                }
                Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                    Text(p?.name ?: stringResource(R.string.choose_potion), style = MaterialTheme.typography.titleMedium)
                    if (p != null) {
                        val type = stringResource(if (p.isArtifact) R.string.type_artifact else R.string.type_regular)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            TierBadge(p.tier)
                            Text(type + " · " + stringResource(R.string.potion_summary, p.outputQty), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
            }
            Text(stringResource(R.string.enchantment), style = MaterialTheme.typography.labelLarge)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                (0..3).forEach { level ->
                    val cd = stringResource(R.string.enchant_cd, level)
                    SegmentedButton(
                        selected = state.enchant == level,
                        onClick = { onEnchant(level) },
                        shape = SegmentedButtonDefaults.itemShape(level, 4),
                        modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = cd },
                        label = { Text(stringResource(R.string.enchant_level, level)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ParamsCard(state: CalculatorUiState, vm: CalculatorViewModel) {
    AppCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            DecimalField(
                value = state.rrText, onValueChange = vm::onRr, label = stringResource(R.string.param_rr),
                isError = state.rrError, suffix = "%",
                supporting = stringResource(if (state.rrError) R.string.err_percent else R.string.hint_rr),
            )
            DecimalField(
                value = state.taxText, onValueChange = vm::onTax, label = stringResource(R.string.param_tax),
                isError = state.taxError, suffix = "%",
                supporting = if (state.taxError) stringResource(R.string.err_percent) else null,
            )
            val quote = state.marketSale
            val saleHint = when {
                state.saleError -> stringResource(R.string.err_sale)
                quote != null -> stringResource(
                    if (state.saleFromMarket) R.string.sale_hint_market_blank else R.string.sale_hint_market,
                    formatPrice(quote.price), quote.city?.let { cityName(it) } ?: "—",
                    quote.updatedAt?.let { ageText(it) } ?: "—",
                )
                else -> stringResource(R.string.hint_sale)
            }
            DecimalField(
                value = state.saleText, onValueChange = vm::onSale, label = stringResource(R.string.param_sale),
                isError = state.saleError, suffix = stringResource(R.string.silver_short), supporting = saleHint,
            )
        }
    }
}

@Composable
private fun CompositionCard(state: CalculatorUiState, onEdit: (String) -> Unit) {
    AppCard {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(stringResource(R.string.composition), style = MaterialTheme.typography.titleMedium)
            state.lines.forEachIndexed { index, line ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                LineRow(line, onEdit = { onEdit(line.itemId) })
            }
        }
    }
}

@Composable
private fun LineRow(line: LineUi, onEdit: () -> Unit) {
    val editCd = stringResource(R.string.edit_price_cd, line.name)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp)
            .clickable(onClickLabel = editCd, onClick = onEdit).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ItemIcon(line.itemId, size = 40.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(line.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, maxLines = 2)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.qty_x, formatQty(line.qty)), style = MaterialTheme.typography.bodyMedium)
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            if (line.unitPrice == null || line.sum == null) {
                Text(stringResource(R.string.price_not_set), color = Red, fontWeight = FontWeight.Bold)
            } else {
                Text(stringResource(R.string.money_value, formatSilver(line.sum)), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.line_price, formatPrice(line.unitPrice)), style = MaterialTheme.typography.bodySmall)
                SourceTag(line)
            }
        }
        Box(Modifier.padding(start = 4.dp).heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
        }
    }
}

/** Откуда цена: ваша / рынок (с возрастом данных; устаревшие — красным) / по умолчанию. */
@Composable
private fun SourceTag(line: LineUi) {
    val s = MaterialTheme.typography.labelSmall
    when (line.source) {
        PriceSource.USER -> Text(stringResource(R.string.price_source_user), style = s, color = Red, fontWeight = FontWeight.Bold)
        PriceSource.MARKET -> {
            val age = line.updatedAt?.let { ageText(it) } ?: "—"
            Text(
                line.city?.let { stringResource(R.string.price_source_market_city, cityName(it), age) }
                    ?: stringResource(R.string.price_source_market, age),
                style = s, fontWeight = FontWeight.Bold,
                color = if (isStale(line.updatedAt)) Red else Green,
            )
        }
        PriceSource.DEFAULT -> Text(stringResource(R.string.price_source_default), style = s, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun ResultCard(state: CalculatorUiState, modifier: Modifier = Modifier, collapsible: Boolean = true) {
    var expanded by rememberSaveable { mutableStateOf(!collapsible) }
    AppCard(modifier, border = BorderStroke(2.dp, Red)) {
        Column(Modifier.padding(16.dp).animateContentSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val r = state.result
            val pu = r?.profitPerUnit
            val pb = r?.profitPerBatch
            val canExpand = collapsible && pu != null
            Row(
                Modifier.fillMaxWidth().clickable(enabled = canExpand) { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.result), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                if (canExpand) {
                    Icon(
                        if (expanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                        contentDescription = stringResource(if (expanded) R.string.collapse_cd else R.string.expand_cd),
                    )
                }
            }
            when {
                state.rrError || state.taxError ->
                    Text(stringResource(R.string.result_blocked), color = Red, fontWeight = FontWeight.SemiBold)
                state.missingPrice ->
                    Text(stringResource(R.string.result_missing_price), color = Red, fontWeight = FontWeight.SemiBold)
                r != null && pu != null && pb != null -> {
                    val loss = pu.signum() < 0
                    val color = if (loss) Red else Green
                    // Главное: прибыль за партию и себестоимость штуки — видны всегда.
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Metric(
                            stringResource(if (loss) R.string.loss_batch else R.string.profit_batch),
                            signedMoney(pb), Modifier.weight(1f), color,
                        )
                        Metric(stringResource(R.string.unit_cost), money(r.unitCost), Modifier.weight(1f))
                    }
                    if (expanded || !collapsible) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Metric(
                                stringResource(if (loss) R.string.loss_unit else R.string.profit_unit),
                                signedMoney(pu), Modifier.weight(1f), color,
                            )
                            Metric(stringResource(R.string.batch_cost), money(r.batchCost), Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            r.marginPercent?.let {
                                Metric(stringResource(R.string.margin), stringResource(R.string.percent_value, signedPercent(it)), Modifier.weight(1f), color)
                            } ?: Box(Modifier.weight(1f))
                            r.breakEvenPrice?.let {
                                Metric(stringResource(R.string.break_even), money(it), Modifier.weight(1f))
                            } ?: Box(Modifier.weight(1f))
                        }
                        if (state.saleFromMarket) {
                            Text(
                                stringResource(R.string.result_sale_from_market),
                                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                r != null -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Metric(stringResource(R.string.batch_cost), money(r.batchCost), Modifier.weight(1f))
                    Metric(stringResource(R.string.unit_cost), money(r.unitCost), Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun money(v: BigDecimal) = stringResource(R.string.money_value, formatSilver(v))

@Composable
private fun signedMoney(v: BigDecimal) = stringResource(R.string.money_value, formatSigned(v))

private fun signedPercent(v: BigDecimal): String {
    val s = formatPercent(v.abs())
    return when { v.signum() > 0 -> "+$s"; v.signum() < 0 -> "−$s"; else -> s }
}

@Composable
private fun Metric(label: String, value: String, modifier: Modifier = Modifier, valueColor: Color = Color.Unspecified) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleLarge, color = valueColor)
    }
}
