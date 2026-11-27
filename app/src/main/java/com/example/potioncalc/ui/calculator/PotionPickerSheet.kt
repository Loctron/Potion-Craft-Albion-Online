package com.example.potioncalc.ui.calculator

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.potioncalc.R
import com.example.potioncalc.domain.model.Potion
import com.example.potioncalc.ui.components.ItemIcon
import com.example.potioncalc.ui.components.SearchField
import com.example.potioncalc.ui.components.TierChips
import com.example.potioncalc.ui.theme.Cream

/** Выбор зелья с поиском и фильтрами по тиру (T3–T8) и типу. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PotionPickerSheet(
    potions: List<Potion>,
    selectedId: String?,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by rememberSaveable { mutableStateOf("") }
    var tier by rememberSaveable { mutableStateOf<Int?>(null) }
    var kind by rememberSaveable { mutableIntStateOf(0) }   // 0 — все, 1 — артефактные, 2 — неартефактные

    val filtered = potions.filter { p ->
        (query.isBlank() || p.name.contains(query.trim(), ignoreCase = true)) &&
            (tier == null || p.tier == tier) &&
            (kind == 0 || (kind == 1 && p.isArtifact) || (kind == 2 && !p.isArtifact))
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = Cream) {
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.choose_potion), style = MaterialTheme.typography.titleLarge)
            SearchField(query, { query = it })
            TierChips(tier, (3..8).toList(), { tier = it })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(kind == 0, { kind = 0 }, label = { Text(stringResource(R.string.filter_all)) })
                FilterChip(kind == 1, { kind = if (kind == 1) 0 else 1 }, label = { Text(stringResource(R.string.filter_artifact)) })
                FilterChip(kind == 2, { kind = if (kind == 2) 0 else 2 }, label = { Text(stringResource(R.string.filter_regular)) })
            }
            if (filtered.isEmpty()) {
                Text(stringResource(R.string.empty_search), modifier = Modifier.padding(vertical = 24.dp))
            }
            LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false)) {
                items(filtered, key = { it.id }) { p ->
                    val type = stringResource(if (p.isArtifact) R.string.type_artifact else R.string.type_regular)
                    ListItem(
                        headlineContent = { Text(p.name, style = MaterialTheme.typography.titleMedium) },
                        supportingContent = {
                            Text(
                                stringResource(R.string.tier_n, p.tier) + " · " + type + " · " +
                                    stringResource(R.string.potion_summary, p.outputQty),
                            )
                        },
                        leadingContent = { ItemIcon(p.id) },
                        trailingContent = {
                            if (p.id == selectedId) Icon(Icons.Default.Check, contentDescription = null)
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.clickable { onSelect(p.id) },
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
