package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.BookmarkEntity
import com.example.data.local.ChallengeEntity
import com.example.data.local.StrategyEntity
import com.example.data.local.TradeSegment
import com.example.domain.Formatters
import com.example.ui.MainUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HairlineCard
import com.example.ui.components.LinearMeter
import com.example.ui.components.SectionHeader
import com.example.ui.components.SegmentedPillBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalTradeColors
import com.example.ui.theme.TabularNumberStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VaultScreen(
    state: MainUiState,
    onAddStrategy: () -> Unit,
    onEditStrategy: (StrategyEntity) -> Unit,
    onAddBookmark: () -> Unit,
    onEditBookmark: (BookmarkEntity) -> Unit,
    onTogglePin: (BookmarkEntity) -> Unit,
    onAddChallenge: () -> Unit,
    onQuickAddChallenge: (String, Int) -> Unit,
    onIncrementChallenge: (ChallengeEntity) -> Unit,
    onDecrementChallenge: (ChallengeEntity) -> Unit,
    onDeleteChallenge: (ChallengeEntity) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tc = LocalTradeColors.current
    val context = LocalContext.current
    var subTab by remember { mutableIntStateOf(0) } // 0 = Challenge, 1 = Strategies, 2 = Bookmarks
    var bookmarkSearch by remember { mutableStateOf("") }

    val filteredBookmarks = remember(state.bookmarks, bookmarkSearch) {
        val q = bookmarkSearch.trim().lowercase()
        state.bookmarks.filter { b ->
            q.isEmpty() ||
                b.title.lowercase().contains(q) ||
                b.description.lowercase().contains(q) ||
                b.category.lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SegmentedPillBar(
                options = listOf("Challenge", "Strategies", "Bookmarks"),
                selectedIndex = subTab,
                onSelect = { subTab = it }
            )
        }

        when (subTab) {
            0 -> {
                // SIMPLE, CLEAN CHALLENGE SECTION
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        SimpleStreakTile("Logging", "${state.streaks.currentStreakDays}d", Icons.Outlined.LocalFireDepartment, tc.warning, Modifier.weight(1f))
                        SimpleStreakTile("Green", "${state.streaks.greenDayStreak}d", Icons.Outlined.TrendingUp, tc.profit, Modifier.weight(1f))
                        SimpleStreakTile("Plan Kept", "${state.streaks.ruleCleanStreak}d", Icons.Outlined.Shield, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                    }
                }
                item {
                    SectionHeader(
                        title = "My Challenges",
                        subtitle = "Tap + each day you complete a goal",
                        actionLabel = "+ New",
                        onAction = onAddChallenge
                    )
                }
                if (state.challenges.isEmpty()) {
                    item {
                        HairlineCard(cornerRadius = 16.dp, contentPadding = 16.dp) {
                            Text("Start a Simple Challenge", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Pick a quick habit below or create your own. Track progress with one simple tap.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tc.textMuted
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    "20-Day Journaling" to 20,
                                    "10 Clean Trades" to 10,
                                    "Zero Revenge Trades" to 15,
                                    "30-Day Discipline" to 30
                                ).forEach { (title, days) ->
                                    FilterChip(
                                        selected = false,
                                        onClick = { onQuickAddChallenge(title, days) },
                                        label = { Text("+ $title") }
                                    )
                                }
                            }
                        }
                    }
                } else {
                    items(state.challenges, key = { it.id }) { ch ->
                        HairlineCard(
                            cornerRadius = 16.dp,
                            borderColor = if (ch.isCompleted) tc.profit.copy(alpha = 0.5f) else tc.cardBorder,
                            contentPadding = 14.dp
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (ch.isCompleted) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = "Completed", tint = tc.profit, modifier = Modifier.size(20.dp))
                                    } else {
                                        Icon(Icons.Outlined.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                    }
                                    Column {
                                        Text(ch.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            "${ch.completedDays} / ${ch.targetDays} days",
                                            style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                                            color = if (ch.isCompleted) tc.profit else tc.textMuted
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { onDecrementChallenge(ch) }) {
                                        Icon(Icons.Outlined.Remove, contentDescription = "Decrease day", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { onIncrementChallenge(ch) }) {
                                        Icon(Icons.Outlined.Add, contentDescription = "Complete day", tint = tc.profit, modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(onClick = { onDeleteChallenge(ch) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete challenge", tint = tc.textSubtle, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearMeter(
                                progress = ch.progress,
                                color = if (ch.isCompleted) tc.profit else MaterialTheme.colorScheme.primary,
                                height = 7.dp
                            )
                        }
                    }
                }
            }

            1 -> {
                // Strategies
                item {
                    SectionHeader(
                        title = "Saved Strategies",
                        subtitle = "Live win-rate linked from your trades",
                        actionLabel = "+ New",
                        onAction = onAddStrategy
                    )
                }
                if (state.strategies.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.MenuBook,
                            title = "No Strategies Saved",
                            description = "Write down your entry rules, exit rules, and risk % so every setup stays consistent.",
                            primaryLabel = "Add Strategy",
                            onPrimary = onAddStrategy
                        )
                    }
                } else {
                    items(state.strategies, key = { it.id }) { strat ->
                        val perf = state.analytics.strategyStats.firstOrNull { it.strategyId == strat.id || it.name == strat.name }
                        StrategyCard(
                            strategy = strat,
                            tradeCount = perf?.tradeCount ?: 0,
                            winRatePct = perf?.winRatePct,
                            netPnl = perf?.netPnl ?: 0.0,
                            onClick = { onEditStrategy(strat) },
                            onOpenResource = { url ->
                                if (!Formatters.openSafeUrl(context, url)) onShowMessage("No app found to open link")
                            }
                        )
                    }
                }
            }

            2 -> {
                // User's Own Bookmarks (Opens directly in Native App / Browser)
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = bookmarkSearch,
                            onValueChange = { bookmarkSearch = it },
                            placeholder = { Text("Search saved links...") },
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                            trailingIcon = {
                                if (bookmarkSearch.isNotEmpty()) {
                                    IconButton(onClick = { bookmarkSearch = "" }) {
                                        Icon(Icons.Outlined.Close, contentDescription = "Clear")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = onAddBookmark,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = "Add link")
                        }
                    }
                }
                if (filteredBookmarks.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.BookmarkBorder,
                            title = "Add Your Own Links",
                            description = "Save chart setups, broker links, screeners, or IPO portals here. Tapping any link opens it directly in its native app.",
                            primaryLabel = "Add Bookmark",
                            onPrimary = onAddBookmark
                        )
                    }
                } else {
                    items(filteredBookmarks, key = { it.id }) { bm ->
                        HairlineCard(
                            onClick = {
                                if (!Formatters.openSafeUrl(context, bm.url)) {
                                    onShowMessage("No native app or browser found for this link")
                                }
                            },
                            cornerRadius = 14.dp,
                            contentPadding = 12.dp
                        ) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(bm.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (bm.category.isNotBlank()) StatusPill(bm.category, tc.elevatedSurface, tc.textMuted)
                                    }
                                    if (bm.description.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(bm.description, style = MaterialTheme.typography.bodySmall, color = tc.textMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(bm.url, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { onTogglePin(bm) }) {
                                        Icon(
                                            imageVector = if (bm.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                            contentDescription = "Pin",
                                            tint = if (bm.isPinned) tc.warning else tc.textSubtle,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(onClick = { onEditBookmark(bm) }) {
                                        Icon(Icons.Outlined.Edit, contentDescription = "Edit link", tint = tc.textSubtle, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
private fun SimpleStreakTile(
    label: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val tc = LocalTradeColors.current
    HairlineCard(modifier = modifier, cornerRadius = 14.dp, contentPadding = 12.dp) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.titleLarge.merge(TabularNumberStyle))
            Text(label, style = MaterialTheme.typography.labelSmall, color = tc.textMuted)
        }
    }
}

@Composable
private fun StrategyCard(
    strategy: StrategyEntity,
    tradeCount: Int,
    winRatePct: Double?,
    netPnl: Double,
    onClick: () -> Unit,
    onOpenResource: (String) -> Unit
) {
    val tc = LocalTradeColors.current
    val segLabel = runCatching { TradeSegment.valueOf(strategy.segment).shortLabel }.getOrDefault(strategy.segment)
    HairlineCard(onClick = onClick, cornerRadius = 16.dp, contentPadding = 14.dp) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(strategy.name, style = MaterialTheme.typography.titleMedium)
                    StatusPill(segLabel, tc.elevatedSurface, tc.textMuted)
                }
                Text("${strategy.marketRegime} • Risk ${Formatters.pct(strategy.riskPerTradePct)}", style = MaterialTheme.typography.labelSmall, color = tc.textSubtle)
            }
            if (tradeCount > 0) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(Formatters.inrSigned(netPnl), style = MaterialTheme.typography.titleSmall.merge(TabularNumberStyle), color = if (netPnl >= 0) tc.profit else tc.loss)
                    Text("$tradeCount tr • WR ${Formatters.pct(winRatePct ?: 0.0, decimals = 0)}", style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle), color = tc.textMuted)
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text("Entry: ${strategy.entryRules}", style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Spacer(modifier = Modifier.height(3.dp))
        Text("Exit: ${strategy.exitRules}", style = MaterialTheme.typography.bodySmall, color = tc.textMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (strategy.resourceUrl.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = { onOpenResource(strategy.resourceUrl) },
                border = BorderStroke(1.dp, tc.cardBorder),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text("Open Link", style = MaterialTheme.typography.labelSmall)
                Spacer(modifier = Modifier.width(3.dp))
                Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(12.dp))
            }
        }
    }
}
