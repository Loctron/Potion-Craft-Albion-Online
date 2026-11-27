package com.example.potioncalc.ui.market

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.potioncalc.R
import com.example.potioncalc.domain.model.Cities
import com.example.potioncalc.domain.model.MarketServer
import com.example.potioncalc.domain.model.SellMode
import com.example.potioncalc.ui.components.AppFilterChip
import com.example.potioncalc.ui.components.ageText
import com.example.potioncalc.ui.components.cityName
import com.example.potioncalc.ui.theme.Cream

/** Настройки рынка: сервер, города покупки и продажи, способ продажи, ручное обновление. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MarketSettingsSheet(state: MarketUiState, vm: MarketViewModel, onDismiss: () -> Unit) {
    val s = state.settings
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Cream,
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.settings_source), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.use_market), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                Switch(checked = s.useMarket, onCheckedChange = vm::setUseMarket)
            }

            Text(stringResource(R.string.server_label), style = MaterialTheme.typography.labelLarge)
            val servers = listOf(
                MarketServer.EUROPE to R.string.server_europe,
                MarketServer.AMERICAS to R.string.server_americas,
                MarketServer.ASIA to R.string.server_asia,
            )
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                servers.forEachIndexed { i, (server, label) ->
                    SegmentedButton(
                        selected = s.server == server, onClick = { vm.setServer(server) },
                        shape = SegmentedButtonDefaults.itemShape(i, servers.size),
                        modifier = Modifier.heightIn(min = 48.dp),
                        label = { Text(stringResource(label)) },
                        icon = {}
                    )
                }
            }

            Text(stringResource(R.string.buy_city_label), style = MaterialTheme.typography.labelLarge)
            CityChips(s.buyCities, onToggle = vm::toggleBuyCity, onAll = vm::selectAllBuyCities)

            Text(stringResource(R.string.sell_city_label), style = MaterialTheme.typography.labelLarge)
            CityChips(s.sellCities, onToggle = vm::toggleSellCity, onAll = vm::selectAllSellCities)

            Text(stringResource(R.string.cities_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Text(stringResource(R.string.sell_mode_label), style = MaterialTheme.typography.labelLarge)
            val modes = listOf(
                SellMode.AVERAGE to R.string.sell_mode_average,
                SellMode.LISTING to R.string.sell_mode_listing,
                SellMode.INSTANT to R.string.sell_mode_instant,
            )
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                modes.forEachIndexed { i, (mode, label) ->
                    SegmentedButton(
                        selected = s.sellMode == mode, onClick = { vm.setSellMode(mode) },
                        shape = SegmentedButtonDefaults.itemShape(i, modes.size),
                        modifier = Modifier.heightIn(min = 48.dp),
                        label = { Text(stringResource(label)) },
                        icon = {}
                    )
                }
            }
            Text(stringResource(R.string.sell_mode_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Button(onClick = { vm.refresh() }, enabled = !state.refreshing, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(if (state.refreshing) R.string.refreshing else R.string.refresh_now))
            }
            s.marketUpdatedAt?.let {
                Text(stringResource(R.string.status_updated, ageText(it)), style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** Мультивыбор городов: чип «Все города» + чип на каждый город. Последний выбранный город снять нельзя. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CityChips(selected: Set<String>, onToggle: (String) -> Unit, onAll: () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AppFilterChip(Cities.isAll(selected), onAll, stringResource(R.string.city_all))
        Cities.ALL.forEach { c -> AppFilterChip(c in selected, { onToggle(c) }, cityName(c)) }
    }
}
