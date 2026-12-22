package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.TradeEntity
import com.example.data.local.TradeSegment
import com.example.domain.DateUtils
import com.example.domain.DayPnlSummary
import com.example.domain.Formatters
import com.example.ui.MainUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HairlineCard
import com.example.ui.components.SegmentedPillBar
import com.example.ui.components.heatmapDayColor
import com.example.ui.theme.LocalTradeColors
import com.example.ui.theme.TabularNumberStyle
import kotlin.math.abs

@Composable
fun JournalScreen(
    state: MainUiState,
    onAddTrade: () -> Unit,
    onEditTrade: (TradeEntity) -> Unit,
    onSelectDay: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tc = LocalTradeColors.current
    var subTab by remember { mutableIntStateOf(0) } // 0 = Calendar, 1 = Ledger
    val currentYm = remember { DateUtils.currentYearMonth() }
    var calYear by remember { mutableIntStateOf(currentYm.first) }
    var calMonth by remember { mutableIntStateOf(currentYm.second) }

    var searchQuery by remember { mutableStateOf("") }
    var segmentFilter by remember { mutableStateOf("ALL") } // ALL / INTRA / CNC / FUT / OPT / WIN / LOSS / OPEN

    val monthPrefix = DateUtils.monthPrefix(calYear, calMonth)
    val monthGrid = remember(calYear, calMonth) { DateUtils.buildMonthGrid(calYear, calMonth) }
    val monthDays = state.analytics.dailyMap.values.filter { it.dateKey.startsWith(monthPrefix) }
    val monthNetPnl = monthDays.sumOf { it.netPnl }
    val monthGreenDays = monthDays.count { it.netPnl > 0.0 }
    val monthRedDays = monthDays.count { it.netPnl < 0.0 }
    val monthCharges = monthDays.sumOf { it.charges }
    val maxDayAbs = remember(monthDays) { (monthDays.maxOfOrNull { abs(it.netPnl) } ?: 1.0).coerceAtLeast(1.0) }

    val weekSummaryRows = remember(monthGrid, state.analytics.dailyMap) {
        monthGrid.chunked(7).mapIndexed { idx, week ->
            val daysWithData = week.filter { it.inCurrentMonth }.mapNotNull { state.analytics.dailyMap[it.dateKey] }
            Triple("Week ${idx + 1}", daysWithData.sumOf { it.netPnl }, daysWithData.sumOf { it.tradeCount })
        }
    }

    val filteredTrades = remember(state.trades, searchQuery, segmentFilter) {
        val q = searchQuery.trim().lowercase()
        state.trades.filter { t ->
            val matchesQ = q.isEmpty() ||
                t.symbol.lowercase().contains(q) ||
                t.strategyName.lowercase().contains(q) ||
                t.mistakesCsv.lowercase().contains(q) ||
                t.notes.lowercase().contains(q)
            val matchesSeg = when (segmentFilter) {
                "ALL" -> true
                "WIN" -> !t.isOpen && t.netPnl > 0.0
                "LOSS" -> !t.isOpen && t.netPnl < 0.0
                "OPEN" -> t.isOpen
                else -> t.segment == segmentFilter
            }
            matchesQ && matchesSeg
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SegmentedPillBar(
                options = listOf("Calendar Heatmap", "Trade Ledger (${state.trades.size})"),
                selectedIndex = subTab,
                onSelect = { subTab = it }
            )
        }

        if (subTab == 0) {
            // Period Summary Strip (Day / Week / Month)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PeriodSummaryBox("Today", state.analytics.todayNetPnl, "${state.analytics.todayTradesCount} tr", Modifier.weight(1f))
                    PeriodSummaryBox("This Week", state.analytics.weekNetPnl, "Mon–Sun", Modifier.weight(1f))
                    PeriodSummaryBox("Selected Mo", monthNetPnl, "${monthGreenDays}G • ${monthRedDays}R", Modifier.weight(1f))
                }
            }

            // Month Calendar Heatmap Card
            item {
                HairlineCard(cornerRadius = 18.dp, contentPadding = 12.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = {
                            val (y, m) = DateUtils.shiftMonth(calYear, calMonth, -1)
                            calYear = y; calMonth = m
                        }) {
                            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "Previous month")
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = DateUtils.monthYearLabel(calYear, calMonth),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Fees: ${Formatters.inrCompact(monthCharges)}  •  Tap a day to review",
                                style = MaterialTheme.typography.labelSmall,
                                color = tc.textMuted
                            )
                        }
                        IconButton(onClick = {
                            val (y, m) = DateUtils.shiftMonth(calYear, calMonth, 1)
                            calYear = y; calMonth = m
                        }) {
                            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = "Next month")
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    // Weekday Header
                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                            Text(
                                text = d,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelSmall,
                                color = tc.textSubtle
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))

                    // Week rows
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        monthGrid.chunked(7).forEach { week ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                week.forEach { cell ->
                                    val summary = state.analytics.dailyMap[cell.dateKey]
                                    val hasNote = state.dailyNotes.containsKey(cell.dateKey)
                                    val bg = when {
                                        !cell.inCurrentMonth -> Color.Transparent
                                        summary != null -> heatmapDayColor(summary.netPnl, maxDayAbs)
                                        else -> tc.heatmapZero
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(50.dp)
                                            .alpha(if (cell.inCurrentMonth) 1f else 0.35f)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(bg)
                                            .then(
                                                if (cell.isToday) {
                                                    Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(9.dp))
                                                } else Modifier
                                            )
                                            .clickable(enabled = cell.inCurrentMonth) { onSelectDay(cell.dateKey) }
                                            .padding(3.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxSize(),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = cell.dayOfMonth.toString(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                if (hasNote && cell.inCurrentMonth) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(5.dp)
                                                            .clip(CircleShape)
                                                            .background(MaterialTheme.colorScheme.primary)
                                                    )
                                                }
                                            }
                                            if (summary != null && cell.inCurrentMonth) {
                                                Text(
                                                    text = compactCalendarPnl(summary.netPnl),
                                                    style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = "${summary.tradeCount}t",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = tc.textMuted,
                                                    maxLines = 1
                                                )
                                            } else {
                                                Spacer(modifier = Modifier.height(10.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Weekly Rollup Breakdown
            item {
                HairlineCard(cornerRadius = 16.dp, contentPadding = 14.dp) {
                    Text("Weekly P&L Rollup", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.height(10.dp))
                    weekSummaryRows.forEach { (weekLabel, pnl, count) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "$weekLabel  •  $count trade${if (count == 1) "" else "s"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = tc.textMuted
                            )
                            Text(
                                Formatters.inrSigned(pnl),
                                style = MaterialTheme.typography.labelLarge.merge(TabularNumberStyle),
                                color = if (pnl > 0.0) tc.profit else if (pnl < 0.0) tc.loss else tc.textSubtle
                            )
                        }
                    }
                }
            }

            if (monthDays.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.CalendarMonth,
                        title = "No Trades This Month",
                        description = "Tap any calendar cell to add a pre-market plan or reflection note, or log a trade to light up your heatmap.",
                        primaryLabel = "Log Trade",
                        onPrimary = onAddTrade
                    )
                }
            }
        } else {
            // Search & Filter Ledger
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("journal_search_input"),
                    placeholder = { Text("Search ticker, strategy, mistake, notes...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            }
            item {
                val filters = listOf(
                    "ALL" to "All",
                    "WIN" to "Wins",
                    "LOSS" to "Losses",
                    "OPEN" to "Open",
                    TradeSegment.EQUITY_INTRADAY.name to "Intraday",
                    TradeSegment.EQUITY_DELIVERY.name to "Swing/CNC",
                    TradeSegment.OPTIONS.name to "Options",
                    TradeSegment.FUTURES.name to "Futures"
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filters) { (key, label) ->
                        FilterChip(
                            selected = segmentFilter == key,
                            onClick = { segmentFilter = key },
                            label = { Text(label) }
                        )
                    }
                }
            }
            if (filteredTrades.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.Search,
                        title = "No Matching Trades",
                        description = if (state.trades.isEmpty()) "Log your first NSE/BSE execution to start building your journal." else "Try adjusting your search query or segment filter.",
                        primaryLabel = "Log Trade",
                        onPrimary = onAddTrade
                    )
                }
            } else {
                items(filteredTrades, key = { it.id }) { trade ->
                    TradeCompactRow(trade = trade, onClick = { onEditTrade(trade) })
                }
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
private fun PeriodSummaryBox(
    label: String,
    amount: Double,
    sub: String,
    modifier: Modifier = Modifier
) {
    val tc = LocalTradeColors.current
    HairlineCard(modifier = modifier, cornerRadius = 12.dp, contentPadding = 10.dp) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = tc.textMuted, maxLines = 1)
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            Formatters.inrCompact(amount, signed = true),
            style = MaterialTheme.typography.titleMedium.merge(TabularNumberStyle),
            color = if (amount > 0.0) tc.profit else if (amount < 0.0) tc.loss else MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
        Text(sub, style = MaterialTheme.typography.labelSmall, color = tc.textSubtle, maxLines = 1)
    }
}

private fun compactCalendarPnl(amount: Double): String {
    val sign = if (amount > 0) "+" else if (amount < 0) "-" else ""
    val a = abs(amount)
    return when {
        a >= 100_000 -> "${sign}${(a / 100_000).toInt()}L"
        a >= 1_000 -> "${sign}${String.format("%.1f", a / 1_000)}k"
        else -> "${sign}${a.toInt()}"
    }
}
