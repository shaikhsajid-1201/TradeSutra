package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.Exchange
import com.example.data.local.TradeDirection
import com.example.data.local.TradeSegment
import com.example.domain.ChargeBreakdown
import com.example.domain.Formatters
import com.example.domain.IndexLotSizes
import com.example.domain.IndianChargesEngine
import com.example.domain.OptionType
import com.example.domain.RiskCalculatorEngine
import com.example.ui.MainUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.EquityCurveCanvas
import com.example.ui.components.HairlineCard
import com.example.ui.components.KpiTile
import com.example.ui.components.LinearMeter
import com.example.ui.components.PnlBarChartCanvas
import com.example.ui.components.SectionHeader
import com.example.ui.components.SegmentedPillBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalTradeColors
import com.example.ui.theme.TabularNumberStyle
import kotlin.math.abs

private val PresetRatios = listOf(1.0 to "1:1", 1.5 to "1:1.5", 2.0 to "1:2", 3.0 to "1:3")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnalyticsRiskScreen(
    state: MainUiState,
    selectedSubTab: Int,
    onSelectSubTab: (Int) -> Unit,
    onOpenExport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tc = LocalTradeColors.current
    val analytics = state.analytics
    val prefs = state.preferences

    // Strike-Price Risk & Reward Calculator State (empty inputs, auto-pick lot size!)
    var selectedExchange by remember { mutableStateOf("NSE") }
    var selectedIndex by remember { mutableStateOf(IndexLotSizes.ALL.first()) }
    var lotSizeOverride by remember(selectedIndex) { mutableStateOf(selectedIndex.lotSize.toString()) }
    var optionType by remember { mutableStateOf(OptionType.CE) }
    var direction by remember { mutableStateOf(TradeDirection.LONG) }
    var strikeText by remember { mutableStateOf("") }
    var lots by remember { mutableIntStateOf(1) }
    var entryPremText by remember { mutableStateOf("") }
    var slPremText by remember { mutableStateOf("") }
    var targetPremText by remember { mutableStateOf("") }

    val entryVal = entryPremText.toDoubleOrNull()
    val slVal = slPremText.toDoubleOrNull()
    val targetVal = targetPremText.toDoubleOrNull()

    val riskOutcome = remember(
        selectedIndex, lotSizeOverride, optionType, direction,
        strikeText, lots, entryVal, slVal, targetVal, prefs.defaultBrokeragePerOrder
    ) {
        RiskCalculatorEngine.calculateOptionStrikeRisk(
            index = selectedIndex,
            optionType = optionType,
            direction = direction,
            strikePrice = strikeText.toDoubleOrNull(),
            entryPremium = entryVal,
            stopLossPremium = slVal,
            targetPremium = targetVal,
            lots = lots,
            lotSizeOverride = lotSizeOverride.toIntOrNull()?.coerceAtLeast(1) ?: selectedIndex.lotSize,
            brokeragePerOrder = prefs.defaultBrokeragePerOrder
        )
    }

    // Charges Estimator State
    var feeExchange by remember { mutableStateOf(Exchange.NSE) }
    var feeSeg by remember { mutableStateOf(TradeSegment.OPTIONS) }
    var feeQty by remember(selectedIndex, lots, lotSizeOverride) {
        mutableStateOf(((lotSizeOverride.toIntOrNull() ?: selectedIndex.lotSize) * lots).toString())
    }
    var feeBuy by remember { mutableStateOf("") }
    var feeSell by remember { mutableStateOf("") }

    val feeResult = remember(feeExchange, feeSeg, feeQty, feeBuy, feeSell, prefs.defaultBrokeragePerOrder) {
        IndianChargesEngine.calculate(
            segment = feeSeg,
            direction = TradeDirection.LONG,
            buyPrice = feeBuy.toDoubleOrNull() ?: 0.0,
            sellPrice = feeSell.toDoubleOrNull() ?: 0.0,
            totalQty = feeQty.toIntOrNull() ?: 0,
            brokeragePerOrder = prefs.defaultBrokeragePerOrder,
            exchange = feeExchange
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SegmentedPillBar(
                options = listOf("Risk Calculator", "Analytics"),
                selectedIndex = selectedSubTab,
                onSelect = onSelectSubTab
            )
        }

        if (selectedSubTab == 0) {
            item {
                SectionHeader(
                    title = "Strike-Price Risk & Reward",
                    subtitle = "Auto-picks NSE/BSE lot sizes & SEBI True-to-Label charges"
                )
            }
            item {
                HairlineCard(cornerRadius = 18.dp, contentPadding = 14.dp) {
                    SegmentedPillBar(
                        options = listOf("NSE Indices", "BSE Indices"),
                        selectedIndex = if (selectedExchange == "NSE") 0 else 1,
                        onSelect = {
                            val ex = if (it == 0) "NSE" else "BSE"
                            selectedExchange = ex
                            selectedIndex = IndexLotSizes.byExchange(ex).first()
                        }
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IndexLotSizes.byExchange(selectedExchange).forEach { spec ->
                            FilterChip(
                                selected = selectedIndex.code == spec.code,
                                onClick = { selectedIndex = spec },
                                label = { Text("${spec.code} (${spec.lotSize})") }
                            )
                        }
                    }
                    if (selectedIndex.note.isNotBlank()) {
                        Text(
                            text = "Note: ${selectedIndex.code} lot size is ${selectedIndex.note}. You can adjust below.",
                            style = MaterialTheme.typography.labelSmall,
                            color = tc.textMuted
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        SegmentedPillBar(
                            options = listOf("CE", "PE"),
                            selectedIndex = if (optionType == OptionType.CE) 0 else 1,
                            onSelect = { optionType = if (it == 0) OptionType.CE else OptionType.PE },
                            modifier = Modifier.weight(1f)
                        )
                        SegmentedPillBar(
                            options = listOf("Buy", "Sell"),
                            selectedIndex = if (direction == TradeDirection.LONG) 0 else 1,
                            onSelect = { direction = if (it == 0) TradeDirection.LONG else TradeDirection.SHORT },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = tc.elevatedSurface,
                            border = BorderStroke(1.dp, tc.cardBorder)
                        ) {
                            IconButton(
                                onClick = {
                                    val cur = strikeText.toDoubleOrNull() ?: 0.0
                                    val next = (cur - selectedIndex.strikeStep).coerceAtLeast(0.0)
                                    strikeText = if (next > 0) next.toInt().toString() else ""
                                }
                            ) {
                                Icon(Icons.Outlined.Remove, contentDescription = "Decrease strike")
                            }
                        }
                        OutlinedTextField(
                            value = strikeText,
                            onValueChange = { strikeText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("${selectedIndex.code} Strike (optional)") },
                            placeholder = { Text("For breakeven spot") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("calc_strike_input")
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = tc.elevatedSurface,
                            border = BorderStroke(1.dp, tc.cardBorder)
                        ) {
                            IconButton(
                                onClick = {
                                    val cur = strikeText.toDoubleOrNull() ?: 0.0
                                    strikeText = (cur + selectedIndex.strikeStep).toInt().toString()
                                }
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = "Increase strike")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = lotSizeOverride,
                            onValueChange = { lotSizeOverride = it.filter(Char::isDigit) },
                            label = { Text("Lot Size (Auto)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(tc.elevatedSurface)
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                        ) {
                            IconButton(onClick = { if (lots > 1) lots-- }) {
                                Icon(Icons.Outlined.Remove, contentDescription = "Fewer lots")
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$lots", style = MaterialTheme.typography.titleMedium.merge(TabularNumberStyle))
                                Text("Lot${if (lots == 1) "" else "s"}", style = MaterialTheme.typography.labelSmall, color = tc.textMuted)
                            }
                            IconButton(onClick = { lots++ }) {
                                Icon(Icons.Outlined.Add, contentDescription = "More lots")
                            }
                        }
                    }

                    val effectiveLot = lotSizeOverride.toIntOrNull()?.coerceAtLeast(1) ?: selectedIndex.lotSize
                    Text(
                        text = "Total Quantity: ${lots * effectiveLot} units (${selectedIndex.exchange})",
                        style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = entryPremText,
                            onValueChange = { entryPremText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Entry ₹") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("calc_entry_input")
                        )
                        OutlinedTextField(
                            value = slPremText,
                            onValueChange = { slPremText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Stop Loss ₹") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("calc_sl_input")
                        )
                        OutlinedTextField(
                            value = targetPremText,
                            onValueChange = { targetPremText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Target ₹") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("calc_target_input")
                        )
                    }

                    // Quick R:R Target Auto-Fill Row (equal-width, single line)
                    if (entryVal != null && entryVal > 0 && slVal != null && slVal >= 0) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                "Auto Target R:R",
                                style = MaterialTheme.typography.labelSmall,
                                color = tc.textMuted
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PresetRatios.forEach { (ratio, label) ->
                                    OutlinedButton(
                                        onClick = {
                                            RiskCalculatorEngine.suggestTargetPremium(direction, entryVal, slVal, ratio)?.let {
                                                targetPremText = String.format("%.2f", it)
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                                        border = BorderStroke(1.dp, tc.cardBorder),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("rr_preset_${label.replace(":", "_")}")
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium.merge(TabularNumberStyle),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val strikeResult = riskOutcome.result
                    if (strikeResult == null) {
                        BoxNote(
                            text = riskOutcome.validationError
                                ?: "Enter Entry ₹ and Stop Loss ₹ to automatically calculate Risk, Reward, and R:R.",
                            isWarning = entryPremText.isNotBlank() && slPremText.isNotBlank()
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Header row: contract + qty on left, Net R:R pill pinned right
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "${strikeResult.contractLabel}  •  ${strikeResult.totalQty} qty",
                                        style = MaterialTheme.typography.titleSmall.merge(TabularNumberStyle),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Risk ${String.format("%.2f", strikeResult.riskPoints)} pts" +
                                            (strikeResult.rewardPoints?.let { "  •  Reward ${String.format("%.2f", it)} pts" } ?: ""),
                                        style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                                        color = tc.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (strikeResult.netRiskRewardRatio != null) {
                                    StatusPill(
                                        text = "Net 1:${Formatters.ratio(strikeResult.netRiskRewardRatio)}",
                                        containerColor = if (strikeResult.netRiskRewardRatio >= 1.5) tc.profitContainer else tc.warningContainer,
                                        contentColor = if (strikeResult.netRiskRewardRatio >= 1.5) tc.profit else tc.warning
                                    )
                                }
                            }

                            if (strikeResult.targetWarning != null) {
                                BoxNote(text = strikeResult.targetWarning, isWarning = true)
                            }

                            // Symmetric Gross vs After-Charges R:R comparison strip
                            if (strikeResult.grossRiskRewardRatio != null && strikeResult.netRiskRewardRatio != null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Min)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surface)
                                        .padding(vertical = 8.dp, horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "GROSS R:R",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tc.textMuted,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = "1 : ${Formatters.ratio(strikeResult.grossRiskRewardRatio)}",
                                            style = MaterialTheme.typography.titleSmall.merge(TabularNumberStyle),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .width(1.dp)
                                            .fillMaxHeight()
                                            .padding(vertical = 2.dp)
                                            .background(tc.cardBorder)
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "AFTER CHARGES",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tc.textMuted,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = "1 : ${Formatters.ratio(strikeResult.netRiskRewardRatio)}",
                                            style = MaterialTheme.typography.titleSmall.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold),
                                            color = if (strikeResult.netRiskRewardRatio >= 1.5) tc.profit else tc.warning,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            // Equal-height two-column Risk & Reward tiles with stacked Gross / Charges lines
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                RiskRewardMetricTile(
                                    title = "MAX RISK (NET)",
                                    netValue = "-${Formatters.inr(strikeResult.netRiskInr)}",
                                    netColor = tc.loss,
                                    grossLabel = "Gross",
                                    grossValue = "-${Formatters.inr(strikeResult.grossLossAtSl, true)}",
                                    feeLabel = "Charges",
                                    feeValue = Formatters.inr(strikeResult.slChargeBreakdown.totalCharges, true),
                                    modifier = Modifier.weight(1f).fillMaxHeight()
                                )
                                RiskRewardMetricTile(
                                    title = "REWARD (NET)",
                                    netValue = strikeResult.netRewardInr?.let { Formatters.inrSigned(it) } ?: "—",
                                    netColor = if (strikeResult.netRewardInr == null) {
                                        tc.textMuted
                                    } else if (strikeResult.netRewardInr >= 0.0) tc.profit else tc.loss,
                                    grossLabel = "Gross",
                                    grossValue = strikeResult.grossProfitAtTarget?.let { "+${Formatters.inr(it, true)}" } ?: "Select R:R",
                                    feeLabel = "Charges",
                                    feeValue = strikeResult.targetChargeBreakdown?.let { Formatters.inr(it.totalCharges, true) } ?: "—",
                                    modifier = Modifier.weight(1f).fillMaxHeight()
                                )
                            }

                            HorizontalDivider(color = tc.cardBorder.copy(alpha = 0.7f))

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (strikeResult.breakevenSpot != null) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Breakeven Spot", style = MaterialTheme.typography.bodySmall, color = tc.textMuted)
                                        Text(
                                            String.format("%,.2f", strikeResult.breakevenSpot),
                                            style = MaterialTheme.typography.labelLarge.merge(TabularNumberStyle),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        if (direction == TradeDirection.LONG) "Premium Required" else "Premium Collected",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tc.textMuted
                                    )
                                    Text(
                                        Formatters.inr(strikeResult.capitalRequiredInr),
                                        style = MaterialTheme.typography.labelLarge.merge(TabularNumberStyle),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            HorizontalDivider(color = tc.cardBorder.copy(alpha = 0.5f))

                            Text(
                                text = "SEBI charges (${strikeResult.exchange}): ${strikeResult.slChargeBreakdown.rateSummary}",
                                style = MaterialTheme.typography.labelSmall,
                                color = tc.textSubtle
                            )
                        }
                    }
                }
            }

            // Full Itemized SEBI True-to-Label Brokerage & Statutory Charges Estimator
            item {
                HairlineCard(cornerRadius = 16.dp, contentPadding = 14.dp) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("SEBI Brokerage & Charges", style = MaterialTheme.typography.titleSmall)
                            Text("True-to-Label • Budget 2026 STT slabs", style = MaterialTheme.typography.labelSmall, color = tc.textMuted)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Exchange.entries.forEach { ex ->
                                FilterChip(
                                    selected = feeExchange == ex,
                                    onClick = { feeExchange = ex },
                                    label = { Text(ex.label) }
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TradeSegment.entries.forEach { seg ->
                            FilterChip(selected = feeSeg == seg, onClick = { feeSeg = seg }, label = { Text(seg.shortLabel) })
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(feeQty, { feeQty = it.filter(Char::isDigit) }, label = { Text("Qty") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(feeBuy, { feeBuy = it.filter { ch -> ch.isDigit() || ch == '.' } }, label = { Text("Buy ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(feeSell, { feeSell = it.filter { ch -> ch.isDigit() || ch == '.' } }, label = { Text("Sell ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(feeResult.rateSummary, style = MaterialTheme.typography.labelSmall, color = tc.textSubtle)
                    if (feeResult.totalCharges > 0.0) {
                        Spacer(modifier = Modifier.height(10.dp))
                        ChargeBreakdownTable(feeResult)
                    }
                }
            }
        } else {
            if (analytics.totalClosedTrades == 0) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.Analytics,
                        title = "No Analytics Yet",
                        description = "Close trades in your Journal to see your equity curve, win rate, profit factor, day/hour edge, and mistake rupee costs."
                    )
                }
            } else {
                item {
                    HairlineCard(cornerRadius = 18.dp, contentPadding = 14.dp) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("Equity Curve", style = MaterialTheme.typography.titleMedium)
                                Text("${analytics.totalClosedTrades} closed trade(s)", style = MaterialTheme.typography.labelSmall, color = tc.textMuted)
                            }
                            OutlinedButton(onClick = onOpenExport, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                                Icon(Icons.Outlined.Download, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Export")
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        EquityCurveCanvas(points = analytics.equityCurve, height = 185.dp)
                    }
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            KpiTile("Net P&L", Formatters.inrSigned(analytics.netPnl), valueColor = if (analytics.netPnl >= 0) tc.profit else tc.loss, modifier = Modifier.weight(1f))
                            KpiTile("Win Rate", Formatters.pct(analytics.winRatePct), subtext = "${analytics.winCount}W / ${analytics.lossCount}L", valueColor = if (analytics.winRatePct >= 50) tc.profit else tc.loss, modifier = Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            KpiTile("Profit Factor", Formatters.ratio(analytics.profitFactor), subtext = "Exp ${Formatters.inrCompact(analytics.expectancyInr, true)}", modifier = Modifier.weight(1f))
                            KpiTile("Charges Paid", Formatters.inrCompact(analytics.totalCharges), subtext = "${Formatters.pct(analytics.chargesDragPct, decimals = 1)} drag", valueColor = tc.warning, modifier = Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            KpiTile("Avg Win", Formatters.inrCompact(analytics.avgWinInr), valueColor = tc.profit, modifier = Modifier.weight(1f))
                            KpiTile("Avg Loss", Formatters.inrCompact(analytics.avgLossInr), valueColor = tc.loss, modifier = Modifier.weight(1f))
                        }
                    }
                }
                if (analytics.dayOfWeekStats.isNotEmpty()) {
                    item {
                        HairlineCard(cornerRadius = 16.dp, contentPadding = 14.dp) {
                            Text("Day-of-Week P&L", style = MaterialTheme.typography.titleSmall)
                            Spacer(modifier = Modifier.height(10.dp))
                            PnlBarChartCanvas(stats = analytics.dayOfWeekStats)
                        }
                    }
                }
                if (analytics.mistakeCosts.isNotEmpty()) {
                    item {
                        HairlineCard(cornerRadius = 16.dp, contentPadding = 14.dp) {
                            Text("Mistake Cost Impact", style = MaterialTheme.typography.titleSmall)
                            Spacer(modifier = Modifier.height(8.dp))
                            val maxCost = analytics.mistakeCosts.maxOf { abs(it.netPnl) }.coerceAtLeast(1.0)
                            analytics.mistakeCosts.forEach { m ->
                                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${m.label} (${m.tradeCount}x)", style = MaterialTheme.typography.bodySmall)
                                        Text(Formatters.inrSigned(m.netPnl), style = MaterialTheme.typography.labelLarge.merge(TabularNumberStyle), color = if (m.netPnl >= 0) tc.profit else tc.loss)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    LinearMeter((abs(m.netPnl) / maxCost).toFloat().coerceIn(0.05f, 1f), if (m.netPnl >= 0) tc.profit else tc.loss, height = 6.dp)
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
private fun ChargeBreakdownTable(b: ChargeBreakdown) {
    val tc = LocalTradeColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(tc.elevatedSurface)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        ChargeRow("Turnover", Formatters.inr(b.turnover, true))
        ChargeRow("Brokerage", Formatters.inr(b.brokerage, true))
        ChargeRow("STT (Budget 2026)", Formatters.inr(b.stt, true))
        ChargeRow("Exchange Txn (${b.exchange.label})", Formatters.inr(b.exchangeTxn, true))
        if (b.ipft > 0.0) ChargeRow("IPFT (NSE)", Formatters.inr(b.ipft, true))
        ChargeRow("SEBI Turnover Fee (₹10/Cr)", Formatters.inr(b.sebiFee, true))
        ChargeRow("Stamp Duty (Buy side)", Formatters.inr(b.stampDuty, true))
        if (b.dpCharges > 0.0) ChargeRow("DP Charges (incl. GST)", Formatters.inr(b.dpCharges, true))
        ChargeRow("GST (18% on fees)", Formatters.inr(b.gst, true))
        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = tc.cardBorder)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Total Charges", style = MaterialTheme.typography.titleSmall)
            Text(Formatters.inr(b.totalCharges, true), style = MaterialTheme.typography.titleSmall.merge(TabularNumberStyle), color = tc.warning)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Points to Breakeven", style = MaterialTheme.typography.labelSmall, color = tc.textMuted)
            Text(String.format("%.2f pts", b.pointsToBreakeven), style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle), color = MaterialTheme.colorScheme.primary)
        }
        if (b.exchange == Exchange.BSE && b.rateSummary.contains("*")) {
            Text("*BSE Options txn rises from 0.0325% to 0.0355% on Jan 1, 2027.", style = MaterialTheme.typography.labelSmall, color = tc.textSubtle)
        }
    }
}

@Composable
private fun ChargeRow(label: String, value: String) {
    val tc = LocalTradeColors.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = tc.textMuted)
        Text(value, style = MaterialTheme.typography.labelMedium.merge(TabularNumberStyle), color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun RiskRewardMetricTile(
    title: String,
    netValue: String,
    netColor: androidx.compose.ui.graphics.Color,
    grossLabel: String,
    grossValue: String,
    feeLabel: String,
    feeValue: String,
    modifier: Modifier = Modifier
) {
    val tc = LocalTradeColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = tc.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = netValue,
            style = MaterialTheme.typography.titleMedium.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold),
            color = netColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        HorizontalDivider(color = tc.cardBorder.copy(alpha = 0.6f))
        Spacer(modifier = Modifier.height(2.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(grossLabel, style = MaterialTheme.typography.labelSmall, color = tc.textSubtle, maxLines = 1)
            Text(
                text = grossValue,
                style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(feeLabel, style = MaterialTheme.typography.labelSmall, color = tc.textSubtle, maxLines = 1)
            Text(
                text = feeValue,
                style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                color = tc.warning,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BoxNote(text: String, isWarning: Boolean = false) {
    val tc = LocalTradeColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isWarning) tc.warningContainer else tc.elevatedSurface)
            .padding(12.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = if (isWarning) tc.warning else tc.textMuted
        )
    }
}
