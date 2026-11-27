package com.example.potioncalc.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.potioncalc.AppContainer
import com.example.potioncalc.R
import com.example.potioncalc.ui.calculator.CalculatorScreen
import com.example.potioncalc.ui.calculator.CalculatorViewModel
import com.example.potioncalc.ui.components.ageText
import com.example.potioncalc.ui.ingredients.IngredientsScreen
import com.example.potioncalc.ui.ingredients.IngredientsViewModel
import com.example.potioncalc.ui.market.MarketEvent
import com.example.potioncalc.ui.market.MarketSettingsSheet
import com.example.potioncalc.ui.market.MarketUiState
import com.example.potioncalc.ui.market.MarketViewModel
import com.example.potioncalc.domain.model.MarketServer
import com.example.potioncalc.ui.ranking.RankingScreen
import com.example.potioncalc.ui.ranking.RankingViewModel
import com.example.potioncalc.ui.seeds.SeedsScreen
import com.example.potioncalc.ui.seeds.SeedsViewModel
import com.example.potioncalc.ui.theme.Cream
import com.example.potioncalc.ui.theme.Ink
import com.example.potioncalc.ui.theme.InkSoft
import com.example.potioncalc.ui.theme.OnAccent
import com.example.potioncalc.ui.theme.Red

enum class Dest(val route: String, @StringRes val label: Int, val icon: ImageVector) {
    Calculator("calculator", R.string.nav_calculator, Icons.Filled.Calculate),
    Ranking("ranking", R.string.nav_ranking, Icons.Filled.Leaderboard),
    Ingredients("ingredients", R.string.nav_ingredients, Icons.Filled.Science),
    Seeds("seeds", R.string.nav_seeds, Icons.Filled.Eco),
}

private fun appViewModelFactory(c: AppContainer) = viewModelFactory {
    initializer { CalculatorViewModel(c.catalog, c.prices, c.market, c.settings, createSavedStateHandle()) }
    initializer { IngredientsViewModel(c.catalog, c.prices, c.market, c.settings) }
    initializer { SeedsViewModel(c.catalog) }
    initializer { RankingViewModel(c.catalog, c.prices, c.market, c.settings) }
    initializer { MarketViewModel(c.catalog, c.market, c.settings) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PotionCalcRoot(container: AppContainer) {
    // ViewModel живут на уровне Activity: состояние экранов сохраняется при переключении разделов.
    val factory = remember(container) { appViewModelFactory(container) }
    val calcVm: CalculatorViewModel = viewModel(factory = factory)
    val ingredientsVm: IngredientsViewModel = viewModel(factory = factory)
    val seedsVm: SeedsViewModel = viewModel(factory = factory)
    val rankingVm: RankingViewModel = viewModel(factory = factory)
    val marketVm: MarketViewModel = viewModel(factory = factory)

    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val current = Dest.entries.firstOrNull { it.route == backStack?.destination?.route } ?: Dest.Calculator

    val snackbar = remember { SnackbarHostState() }
    val market by marketVm.uiState.collectAsStateWithLifecycle()
    var showSettings by rememberSaveable { mutableStateOf(false) }

    val pricesCorrupted by container.prices.storageCorrupted.collectAsStateWithLifecycle(false)
    val settingsCorrupted by container.settingsCorrupted.collectAsStateWithLifecycle()
    val corruptedMsg = stringResource(R.string.storage_corrupted)
    LaunchedEffect(pricesCorrupted || settingsCorrupted) {
        if (pricesCorrupted || settingsCorrupted) snackbar.showSnackbar(corruptedMsg)
    }

    val updatedMsg = stringResource(R.string.market_updated_snack)
    val failedMsg = stringResource(R.string.market_failed)
    val rateMsg = stringResource(R.string.market_rate_limited)
    LaunchedEffect(marketVm) {
        marketVm.events.collect { e ->
            snackbar.showSnackbar(
                when (e) {
                    MarketEvent.UPDATED -> updatedMsg
                    MarketEvent.FAILED -> failedMsg
                    MarketEvent.RATE_LIMITED -> rateMsg
                }
            )
        }
    }

    Scaffold(
        containerColor = Ink,
        contentColor = Cream,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.labelMedium, color = Red)
                            Text(
                                stringResource(current.label), style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.semantics { heading() },
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { marketVm.refresh() }, enabled = !market.refreshing,
                            colors = IconButtonDefaults.iconButtonColors(contentColor = Cream, disabledContentColor = Cream.copy(alpha = 0.4f)),
                        ) { Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.refresh_cd)) }
                        IconButton(
                            onClick = { showSettings = true },
                            colors = IconButtonDefaults.iconButtonColors(contentColor = Cream),
                        ) { Icon(Icons.Filled.Tune, contentDescription = stringResource(R.string.settings_cd)) }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = InkSoft, titleContentColor = Cream),
                )
                MarketStatusStrip(market)
                HorizontalDivider(color = Red, thickness = 2.dp)
            }
        },
        bottomBar = {
            NavigationBar(containerColor = InkSoft, contentColor = Cream) {
                Dest.entries.forEach { d ->
                    NavigationBarItem(
                        selected = current == d,
                        onClick = {
                            nav.navigate(d.route) {
                                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(d.icon, contentDescription = null) },
                        label = { Text(stringResource(d.label)) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = OnAccent, selectedTextColor = Cream, indicatorColor = Red,
                            unselectedIconColor = Cream, unselectedTextColor = Cream,
                        ),
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        val content = Modifier.padding(padding).consumeWindowInsets(padding).imePadding()
        NavHost(nav, startDestination = Dest.Calculator.route, modifier = content) {
            composable(Dest.Calculator.route) { CalculatorScreen(calcVm) }
            composable(Dest.Ranking.route) {
                RankingScreen(rankingVm, onOpen = { potionId, enchant ->
                    calcVm.onPotion(potionId)
                    calcVm.onEnchant(enchant)
                    calcVm.onSale("")   // пусто → цена продажи берётся с рынка
                    nav.navigate(Dest.Calculator.route) {
                        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                })
            }
            composable(Dest.Ingredients.route) { IngredientsScreen(ingredientsVm) }
            composable(Dest.Seeds.route) { SeedsScreen(seedsVm) }
        }
    }

    if (showSettings) MarketSettingsSheet(market, marketVm, onDismiss = { showSettings = false })
}

/** Строка состояния рынка под заголовком: сервер · возраст данных. */
@Composable
private fun MarketStatusStrip(state: MarketUiState) {
    val s = state.settings
    Column(Modifier.fillMaxWidth().background(InkSoft)) {
        if (state.refreshing) {
            LinearProgressIndicator(
                Modifier.fillMaxWidth().height(2.dp),
                color = Red,
                trackColor = InkSoft
            )
        }
        val server = stringResource(
            when (s.server) {
                MarketServer.EUROPE -> R.string.server_europe
                MarketServer.AMERICAS -> R.string.server_americas
                MarketServer.ASIA -> R.string.server_asia
            }
        )
        val text = if (!s.useMarket) {
            stringResource(R.string.status_market_off)
        } else {
            val updated = s.marketUpdatedAt?.let { stringResource(R.string.status_updated, ageText(it)) }
                ?: stringResource(R.string.status_never)
            "$server • $updated"
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = Cream.copy(alpha = 0.8f),
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 6.dp),
        )
    }
}
