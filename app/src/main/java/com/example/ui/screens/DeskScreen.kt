package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.TradeEntity
import com.example.data.local.TradeSegment
import com.example.domain.DateUtils
import com.example.domain.Formatters
import com.example.ui.MainUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HairlineCard
import com.example.ui.components.KpiTile
import com.example.ui.components.LinearMeter
import com.example.ui.components.MiniSparklineCanvas
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalTradeColors
import com.example.ui.theme.TabularNumberStyle
import kotlin.math.abs

@Composable
fun DeskScreen(
    state: MainUiState,
    onLogTrade: () -> Unit,
    onEditTrade: (TradeEntity) -> Unit,
    onOpenRiskCalc: () -> Unit,
    onOpenExport: () -> Unit,
    onOpenJournal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tc = LocalTradeColors.current
    val analytics = state.analytics
    val prefs = state.preferences
    val totalEquity = prefs.startingCapitalInr + analytics.netPnl
    val hasCapital = prefs.startingCapitalInr > 0.0
    val totalReturnPct = if (hasCapital) (analytics.netPnl / prefs.startingCapitalInr) * 100.0 else 0.0
    val hasGuardrails = prefs.dailyLossLimitInr > 0.0 || prefs.maxTradesPerDay > 0

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Clean Light Equity Hero Card (starts at ₹0)
        item {
            HairlineCard(cornerRadius = 20.dp, contentPadding = 18.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (hasCapital) "ACCOUNT EQUITY" else "NET REALIZED P&L",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = tc.textMuted
                    )
                    StatusPill(
                        text = "${state.streaks.currentStreakDays}d streak",
                        containerColor = tc.warningContainer,
                        contentColor = tc.warning,
                        icon = Icons.Outlined.LocalFireDepartment
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (hasCapital) Formatters.inr(totalEquity) else Formatters.inrSigned(analytics.netPnl),
                            style = MaterialTheme.typography.displaySmall.merge(TabularNumberStyle),
                            color = if (!hasCapital && analytics.netPnl != 0.0) {
                                if (analytics.netPnl > 0) tc.profit else tc.loss
                            } else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        if (hasCapital || analytics.totalClosedTrades > 0) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (hasCapital) {
                                    Text(
                                        text = Formatters.inrSigned(analytics.netPnl),
                                        style = MaterialTheme.typography.titleMedium.merge(TabularNumberStyle),
                                        color = if (analytics.netPnl >= 0) tc.profit else tc.loss
                                    )
                                    StatusPill(
                                        text = Formatters.pct(totalReturnPct, signed = true),
                                        containerColor = if (analytics.netPnl >= 0) tc.profitContainer else tc.lossContainer,
                                        contentColor = if (analytics.netPnl >= 0) tc.profit else tc.loss
                                    )
                                } else {
                                    Text(
                                        text = "${analytics.totalClosedTrades} closed trade(s)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = tc.textMuted
                                    )
                                }
                            }
                        }
                    }
                    MiniSparklineCanvas(
                        points = analytics.equityCurve,
                        modifier = Modifier
                            .width(96.dp)
                            .height(44.dp)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniPeriodChip("Today", analytics.todayNetPnl, Modifier.weight(1f))
                    MiniPeriodChip("Week", analytics.weekNetPnl, Modifier.weight(1f))
                    MiniPeriodChip("Month", analytics.monthNetPnl, Modifier.weight(1f))
                }
            }
        }

        // Quick Actions Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    icon = Icons.Outlined.Add,
                    label = "Log Trade",
                    highlight = true,
                    onClick = onLogTrade,
                    modifier = Modifier.weight(1f).testTag("desk_log_trade_button")
                )
                QuickActionTile(
                    icon = Icons.Outlined.Calculate,
                    label = "Risk Calc",
                    onClick = onOpenRiskCalc,
                    modifier = Modifier.weight(1f).testTag("desk_risk_calc_button")
                )
                QuickActionTile(
                    icon = Icons.Outlined.Download,
                    label = "Export",
                    onClick = onOpenExport,
                    modifier = Modifier.weight(1f).testTag("desk_export_button")
                )
            }
        }

        // Guardrail bar only when user configures limits (> 0)
        if (hasGuardrails) {
            item {
                val lossUsed = (-analytics.todayNetPnl).coerceAtLeast(0.0)
                val dailyLossRatio = if (prefs.dailyLossLimitInr > 0) (lossUsed / prefs.dailyLossLimitInr).toFloat().coerceIn(0f, 1f) else 0f
                val tradeLimitRatio = if (prefs.maxTradesPerDay > 0) (analytics.todayTradesCount / prefs.maxTradesPerDay.toFloat()).coerceIn(0f, 1f) else 0f

                HairlineCard(cornerRadius = 16.dp, contentPadding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Shield,
                                contentDescription = null,
                                tint = if (dailyLossRatio >= 0.85f) tc.loss else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text("Today's Limits", style = MaterialTheme.typography.titleSmall)
                        }
                        StatusPill(
                            text = if (dailyLossRatio >= 1f) "STOP" else if (dailyLossRatio >= 0.7f) "CAUTION" else "OK",
                            containerColor = if (dailyLossRatio >= 0.85f) tc.lossContainer else if (dailyLossRatio >= 0.6f) tc.warningContainer else tc.profitContainer,
                            contentColor = if (dailyLossRatio >= 0.85f) tc.loss else if (dailyLossRatio >= 0.6f) tc.warning else tc.profit
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (prefs.dailyLossLimitInr > 0) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Daily Loss", style = MaterialTheme.typography.labelSmall, color = tc.textMuted)
                                    Text("${Formatters.inrCompact(lossUsed)} / ${Formatters.inrCompact(prefs.dailyLossLimitInr)}", style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle))
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearMeter(dailyLossRatio, if (dailyLossRatio >= 0.85f) tc.loss else if (dailyLossRatio >= 0.6f) tc.warning else tc.profit)
                            }
                        }
                        if (prefs.maxTradesPerDay > 0) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Trades", style = MaterialTheme.typography.labelSmall, color = tc.textMuted)
                                    Text("${analytics.todayTradesCount} / ${prefs.maxTradesPerDay}", style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle))
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearMeter(tradeLimitRatio, if (tradeLimitRatio >= 1f) tc.warning else MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }

        // Empty state or KPIs + Recent Trades
        if (state.trades.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.TrendingUp,
                    title = "Start With a Clean Slate",
                    description = "No sample trades or pre-filled amounts. Log your first NSE/BSE execution or open the Strike-Price Risk Calculator.",
                    primaryLabel = "Log First Trade",
                    onPrimary = onLogTrade,
                    secondaryLabel = "Open Risk Calc",
                    onSecondary = onOpenRiskCalc
                )
            }
        } else {
            if (analytics.totalClosedTrades > 0) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiTile(
                            label = "Win Rate",
                            value = Formatters.pct(analytics.winRatePct),
                            subtext = "${analytics.winCount}W • ${analytics.lossCount}L",
                            valueColor = if (analytics.winRatePct >= 50) tc.profit else tc.loss,
                            modifier = Modifier.weight(1f)
                        )
                        KpiTile(
                            label = "Profit Factor",
                            value = Formatters.ratio(analytics.profitFactor),
                            subtext = "Charges ${Formatters.inrCompact(analytics.totalCharges)}",
                            valueColor = if (analytics.profitFactor >= 1.5) tc.profit else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Recent Trades",
                    subtitle = "${state.trades.size} logged",
                    actionLabel = "Journal",
                    onAction = onOpenJournal
                )
            }
            items(state.trades.take(6), key = { it.id }) { trade ->
                TradeCompactRow(trade = trade, onClick = { onEditTrade(trade) })
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
private fun MiniPeriodChip(label: String, amount: Double, modifier: Modifier = Modifier) {
    val tc = LocalTradeColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(tc.elevatedSurface)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = tc.textMuted, maxLines = 1)
        Text(
            text = Formatters.inrCompact(amount, signed = true),
            style = MaterialTheme.typography.labelLarge.merge(TabularNumberStyle),
            color = if (amount > 0.0) tc.profit else if (amount < 0.0) tc.loss else MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlight: Boolean = false
) {
    val tc = LocalTradeColors.current
    Surface(
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (highlight) MaterialTheme.colorScheme.primary else tc.cardBorder
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (highlight) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (highlight) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
fun TradeCompactRow(
    trade: TradeEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tc = LocalTradeColors.current
    val seg = runCatching { TradeSegment.valueOf(trade.segment).shortLabel }.getOrDefault(trade.segment)
    val isLong = trade.direction == "LONG"
    val pnlColor = when {
        trade.isOpen -> tc.info
        trade.netPnl > 0.0 -> tc.profit
        trade.netPnl < 0.0 -> tc.loss
        else -> tc.textMuted
    }
    HairlineCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 12.dp,
        contentPadding = 12.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isLong) tc.profitContainer else tc.lossContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isLong) "B" else "S",
                        style = MaterialTheme.typography.titleMedium.merge(TabularNumberStyle),
                        color = if (isLong) tc.profit else tc.loss
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = trade.symbol,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(text = seg, style = MaterialTheme.typography.labelSmall, color = tc.textSubtle)
                        if (trade.screenshotPath.isNotBlank()) {
                            Icon(
                                imageVector = Icons.Outlined.Image,
                                contentDescription = "Has screenshot",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Text(
                        text = buildString {
                            append(DateUtils.shortDate(trade.dateKey))
                            if (trade.strategyName.isNotBlank()) append(" • ${trade.strategyName}")
                            if (!trade.followedPlan) append(" • Rule break")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (!trade.followedPlan) tc.warning else tc.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (trade.isOpen) "OPEN" else Formatters.inrSigned(trade.netPnl),
                    style = MaterialTheme.typography.titleSmall.merge(TabularNumberStyle),
                    color = pnlColor
                )
                Text(
                    text = if (trade.isOpen) {
                        "Qty ${trade.quantity * trade.lotSize}"
                    } else if (abs(trade.rMultiple) > 0.01) {
                        Formatters.rMult(trade.rMultiple)
                    } else {
                        "Fee ${Formatters.inr(trade.charges)}"
                    },
                    style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                    color = tc.textSubtle
                )
            }
        }
    }
}
