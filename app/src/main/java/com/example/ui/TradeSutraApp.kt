package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.BookmarkEntity
import com.example.data.local.StrategyEntity
import com.example.data.local.TradeEntity
import com.example.ui.screens.AnalyticsRiskScreen
import com.example.ui.screens.BookmarkEditorSheet
import com.example.ui.screens.ChallengeEditorSheet
import com.example.ui.screens.DayDrillDownSheet
import com.example.ui.screens.DeskScreen
import com.example.ui.screens.ExportReportSheet
import com.example.ui.screens.JournalScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SettingsSheet
import com.example.ui.screens.StrategyEditorSheet
import com.example.ui.screens.TradeEditorSheet
import com.example.ui.screens.VaultScreen
import com.example.ui.theme.LocalTradeColors
import com.example.ui.theme.TradeSutraTheme

enum class AppTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DESK("Desk", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    JOURNAL("Journal", Icons.Filled.Book, Icons.Outlined.Book),
    RISK("Risk & Stats", Icons.Filled.Calculate, Icons.Outlined.Calculate),
    VAULT("Vault", Icons.Filled.Layers, Icons.Outlined.Layers)
}

@Composable
fun TradeSutraApp(viewModel: MainViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    TradeSutraTheme {
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            )
            return@TradeSutraTheme
        }

        if (!state.preferences.hasSeenOnboarding) {
            OnboardingScreen(
                onFinish = { startingCapital -> viewModel.completeOnboarding(startingCapital) }
            )
            return@TradeSutraTheme
        }

        val tc = LocalTradeColors.current
        val snackbarHostState = remember { SnackbarHostState() }

        var activeTab by remember { mutableStateOf(AppTab.DESK) }
        var riskSubTab by remember { mutableIntStateOf(0) }

        var showTradeSheet by remember { mutableStateOf(false) }
        var editingTrade by remember { mutableStateOf<TradeEntity?>(null) }
        var initialTradeDateKey by remember { mutableStateOf<String?>(null) }
        var selectedCalendarDay by remember { mutableStateOf<String?>(null) }

        var showStrategySheet by remember { mutableStateOf(false) }
        var editingStrategy by remember { mutableStateOf<StrategyEntity?>(null) }

        var showBookmarkSheet by remember { mutableStateOf(false) }
        var editingBookmark by remember { mutableStateOf<BookmarkEntity?>(null) }

        var showChallengeSheet by remember { mutableStateOf(false) }
        var showExportSheet by remember { mutableStateOf(false) }
        var showSettingsSheet by remember { mutableStateOf(false) }

        BackHandler(enabled = activeTab != AppTab.DESK) {
            activeTab = AppTab.DESK
        }

        LaunchedEffect(Unit) {
            viewModel.events.collect { ev ->
                when (ev) {
                    is UiEvent.ShowMessage -> {
                        val res = snackbarHostState.showSnackbar(
                            message = ev.message,
                            actionLabel = if (ev.undoAction != null) "UNDO" else null,
                            duration = if (ev.undoAction != null) SnackbarDuration.Long else SnackbarDuration.Short
                        )
                        if (res == SnackbarResult.ActionPerformed) ev.undoAction?.invoke()
                    }
                }
            }
        }

        fun openNewTrade(dateKey: String? = null) {
            editingTrade = null
            initialTradeDateKey = dateKey
            showTradeSheet = true
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                floatingActionButton = {
                    if (activeTab == AppTab.DESK || activeTab == AppTab.JOURNAL) {
                        FloatingActionButton(
                            onClick = { openNewTrade() },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_log_trade")
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = "Log trade")
                        }
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = activeTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { activeTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label, maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                                        unselectedIconColor = tc.textMuted,
                                        unselectedTextColor = tc.textMuted
                                    )
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Spacer(modifier = Modifier.padding(top = 12.dp))
                            AppTab.entries.forEach { tab ->
                                val selected = activeTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { activeTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) }
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Clean Light Header Bar (no dark mode toggle)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 920.dp)
                                .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                                Text(
                                    text = "TradeSutra",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "NSE/BSE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { showExportSheet = true },
                                    modifier = Modifier.testTag("header_export_button")
                                ) {
                                    Icon(Icons.Outlined.Download, contentDescription = "Export report", tint = tc.textMuted)
                                }
                                IconButton(
                                    onClick = { showSettingsSheet = true },
                                    modifier = Modifier.testTag("header_settings_button")
                                ) {
                                    Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = tc.textMuted)
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .widthIn(max = 920.dp)
                        ) {
                            when (activeTab) {
                                AppTab.DESK -> DeskScreen(
                                    state = state,
                                    onLogTrade = { openNewTrade() },
                                    onEditTrade = { editingTrade = it; showTradeSheet = true },
                                    onOpenRiskCalc = { riskSubTab = 0; activeTab = AppTab.RISK },
                                    onOpenExport = { showExportSheet = true },
                                    onOpenJournal = { activeTab = AppTab.JOURNAL }
                                )

                                AppTab.JOURNAL -> JournalScreen(
                                    state = state,
                                    onAddTrade = { openNewTrade() },
                                    onEditTrade = { editingTrade = it; showTradeSheet = true },
                                    onSelectDay = { selectedCalendarDay = it }
                                )

                                AppTab.RISK -> AnalyticsRiskScreen(
                                    state = state,
                                    selectedSubTab = riskSubTab,
                                    onSelectSubTab = { riskSubTab = it },
                                    onOpenExport = { showExportSheet = true }
                                )

                                AppTab.VAULT -> VaultScreen(
                                    state = state,
                                    onAddStrategy = { editingStrategy = null; showStrategySheet = true },
                                    onEditStrategy = { editingStrategy = it; showStrategySheet = true },
                                    onAddBookmark = { editingBookmark = null; showBookmarkSheet = true },
                                    onEditBookmark = { editingBookmark = it; showBookmarkSheet = true },
                                    onTogglePin = { viewModel.toggleBookmarkPin(it) },
                                    onAddChallenge = { showChallengeSheet = true },
                                    onQuickAddChallenge = { title, days ->
                                        viewModel.saveChallenge(
                                            com.example.data.local.ChallengeEntity(title = title, targetDays = days)
                                        )
                                    },
                                    onIncrementChallenge = { viewModel.incrementChallengeDay(it) },
                                    onDecrementChallenge = { viewModel.decrementChallengeDay(it) },
                                    onDeleteChallenge = { viewModel.deleteChallenge(it) },
                                    onShowMessage = { msg -> viewModel.showMessage(msg) }
                                )
                            }
                        }
                    }
                }
            }

            if (showTradeSheet) {
                TradeEditorSheet(
                    existing = editingTrade,
                    initialDateKey = initialTradeDateKey,
                    strategies = state.strategies,
                    defaultBrokerage = state.preferences.defaultBrokeragePerOrder,
                    onSave = { viewModel.saveTrade(it) },
                    onDelete = { viewModel.deleteTrade(it) },
                    onDismiss = { showTradeSheet = false; editingTrade = null; initialTradeDateKey = null }
                )
            }

            selectedCalendarDay?.let { dayKey ->
                DayDrillDownSheet(
                    dateKey = dayKey,
                    trades = state.trades.filter { it.dateKey == dayKey },
                    existingNote = state.dailyNotes[dayKey],
                    onAddTradeForDay = { openNewTrade(it) },
                    onEditTrade = { editingTrade = it; showTradeSheet = true },
                    onSaveNote = { viewModel.saveDailyNote(it) },
                    onDismiss = { selectedCalendarDay = null }
                )
            }

            if (showStrategySheet) {
                StrategyEditorSheet(
                    existing = editingStrategy,
                    onSave = { viewModel.saveStrategy(it) },
                    onDelete = { viewModel.deleteStrategy(it) },
                    onDismiss = { showStrategySheet = false; editingStrategy = null }
                )
            }

            if (showBookmarkSheet) {
                BookmarkEditorSheet(
                    existing = editingBookmark,
                    onSave = { viewModel.saveBookmark(it) },
                    onDelete = { viewModel.deleteBookmark(it) },
                    onDismiss = { showBookmarkSheet = false; editingBookmark = null }
                )
            }

            if (showChallengeSheet) {
                ChallengeEditorSheet(
                    onSave = { viewModel.saveChallenge(it) },
                    onDismiss = { showChallengeSheet = false }
                )
            }

            if (showExportSheet) {
                ExportReportSheet(
                    state = state,
                    onExport = { isPdf, range -> viewModel.shareExportReport(context, isPdf, range) },
                    onDismiss = { showExportSheet = false }
                )
            }

            if (showSettingsSheet) {
                SettingsSheet(
                    state = state,
                    onSaveAccount = { cap, loss, maxTr, brok ->
                        viewModel.updateAccountSettings(cap, loss, maxTr, brok)
                    },
                    onReplayIntro = { viewModel.showOnboardingAgain() },
                    onClearAll = { viewModel.clearAllData() },
                    onOpenExport = { showExportSheet = true },
                    onDismiss = { showSettingsSheet = false }
                )
            }
        }
    }
}
