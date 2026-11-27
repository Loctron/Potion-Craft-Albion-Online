package com.example.potioncalc.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.potioncalc.R
import com.example.potioncalc.domain.filterDecimalInput
import com.example.potioncalc.domain.parseDecimal
import com.example.potioncalc.ui.theme.Cream
import java.math.BigDecimal

/** Пергаментная карточка (#DCC9A9). */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    container: androidx.compose.ui.graphics.Color = Cream,
    border: BorderStroke? = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = container, contentColor = MaterialTheme.colorScheme.onSurface),
        border = border,
        content = content,
    )
}

@Composable
fun DecimalField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    supporting: String? = null,
    suffix: String? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(filterDecimalInput(it)) },
        label = { Text(label) },
        isError = isError,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        suffix = suffix?.let { { Text(it) } },
        supportingText = supporting?.let { { Text(it) } },
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
fun TierChips(
    selected: Int?, tiers: List<Int>, onSelect: (Int?) -> Unit,
    modifier: Modifier = Modifier, dark: Boolean = false,
) {
    Row(modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AppFilterChip(selected == null, { onSelect(null) }, stringResource(R.string.filter_all), dark = dark)
        tiers.forEach { t ->
            AppFilterChip(selected == t, { onSelect(if (selected == t) null else t) }, stringResource(R.string.tier_n, t), dark = dark)
        }
    }
}

/** Диалог правки цены ингредиента */
@Composable
fun PriceEditDialog(
    itemName: String,
    currentPrice: BigDecimal?,
    defaultPrice: BigDecimal?,
    canReset: Boolean,
    onSave: (BigDecimal) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember { mutableStateOf(currentPrice?.let { plainPrice(it) } ?: "") }
    val parsed = parseDecimal(text)?.takeIf { it.scale() <= 2 || it.stripTrailingZeros().scale() <= 2 }
    val valid = parsed != null
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(itemName, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DecimalField(
                    value = text, onValueChange = { text = it }, label = stringResource(R.string.price_label),
                    isError = text.isNotEmpty() && !valid,
                    supporting = if (text.isNotEmpty() && !valid) stringResource(R.string.price_error) else null,
                )
                if (defaultPrice != null) {
                    Text(stringResource(R.string.default_price_is, formatPrice(defaultPrice)), style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = { TextButton(onClick = { parsed?.let(onSave) }, enabled = valid) { Text(stringResource(R.string.save)) } },
        dismissButton = {
            Row {
                if (canReset) TextButton(onClick = onReset) { Text(stringResource(R.string.reset)) }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            }
        },
    )
}
