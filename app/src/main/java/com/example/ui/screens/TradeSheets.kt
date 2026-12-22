package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.DailyNoteEntity
import com.example.data.local.Exchange
import com.example.data.local.StrategyEntity
import com.example.data.local.TradeDirection
import com.example.data.local.TradeEntity
import com.example.data.local.TradeSegment
import com.example.domain.DateUtils
import com.example.domain.Formatters
import com.example.domain.IndexLotSizes
import com.example.domain.IndianChargesEngine
import com.example.domain.RiskCalculatorEngine
import com.example.domain.ScreenshotStorage
import com.example.ui.components.HairlineCard
import com.example.ui.components.SegmentedPillBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalTradeColors
import com.example.ui.theme.TabularNumberStyle

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TradeEditorSheet(
    existing: TradeEntity?,
    initialDateKey: String?,
    strategies: List<StrategyEntity>,
    defaultBrokerage: Double,
    onSave: (TradeEntity) -> Unit,
    onDelete: ((TradeEntity) -> Unit)?,
    onDismiss: () -> Unit
) {
    val tc = LocalTradeColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var symbol by remember { mutableStateOf(existing?.symbol ?: "") }
    var exchange by remember { mutableStateOf(existing?.exchange ?: Exchange.NSE.name) }
    var segment by remember {
        mutableStateOf(existing?.segment?.let { runCatching { TradeSegment.valueOf(it) }.getOrNull() } ?: TradeSegment.OPTIONS)
    }
    var direction by remember {
        mutableStateOf(existing?.direction?.let { runCatching { TradeDirection.valueOf(it) }.getOrNull() } ?: TradeDirection.LONG)
    }
    var qtyText by remember { mutableStateOf(existing?.quantity?.toString() ?: "1") }
    var lotSizeText by remember { mutableStateOf(existing?.lotSize?.toString() ?: "65") }
    var entryText by remember { mutableStateOf(existing?.entryPrice?.toString() ?: "") }
    var exitText by remember { mutableStateOf(existing?.exitPrice?.toString() ?: "") }
    var stopText by remember { mutableStateOf(existing?.stopLoss?.toString() ?: "") }
    var targetText by remember { mutableStateOf(existing?.targetPrice?.toString() ?: "") }
    var dateKey by remember { mutableStateOf(existing?.dateKey ?: initialDateKey ?: DateUtils.todayKey()) }
    var selectedStrategyId by remember { mutableStateOf(existing?.strategyId) }
    var selectedStrategyName by remember { mutableStateOf(existing?.strategyName ?: "") }
    var emotion by remember { mutableStateOf(existing?.emotion ?: "Focused") }
    var selectedMistakes by remember { mutableStateOf(existing?.mistakeList?.toSet() ?: emptySet()) }
    var reviewAnswers by remember { mutableStateOf(existing?.reviewAnswersMap ?: emptyMap()) }
    var screenshotPath by remember { mutableStateOf(existing?.screenshotPath ?: "") }
    var followedPlan by remember { mutableStateOf(existing?.followedPlan ?: true) }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val exEnum = runCatching { Exchange.valueOf(exchange) }.getOrDefault(Exchange.NSE)
    val qty = qtyText.toIntOrNull() ?: 0
    val lotSize = lotSizeText.toIntOrNull()?.coerceAtLeast(1) ?: 1
    val totalQty = qty * lotSize
    val entry = entryText.toDoubleOrNull()
    val exit = exitText.toDoubleOrNull()
    val stop = stopText.toDoubleOrNull()
    val target = targetText.toDoubleOrNull()

    val livePreview = remember(segment, exEnum, direction, entry, exit, totalQty, stop, defaultBrokerage) {
        if (entry != null && entry > 0 && exit != null && exit > 0 && totalQty > 0) {
            val (gross, breakdown, net) = IndianChargesEngine.computeTradePnl(
                segment, direction, entry, exit, totalQty, defaultBrokerage, exEnum
            )
            val r = IndianChargesEngine.computeRMultiple(direction, entry, exit, stop)
            Triple(gross, breakdown, net) to r
        } else null
    }

    val plannedRR = remember(direction, entry, stop, target) {
        RiskCalculatorEngine.computePlannedRiskReward(direction, entry, stop, target)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existing == null) "Log New Trade" else "Edit Trade",
                    style = MaterialTheme.typography.headlineSmall
                )
                if (existing != null && onDelete != null) {
                    IconButton(onClick = {
                        ScreenshotStorage.deleteFile(existing.screenshotPath)
                        if (screenshotPath != existing.screenshotPath) ScreenshotStorage.deleteFile(screenshotPath)
                        onDelete(existing)
                        onDismiss()
                    }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete trade", tint = tc.loss)
                    }
                }
            }

            // Symbol + Exchange (auto-picks index lot size when typing NIFTY/BANKNIFTY/SENSEX/etc.)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = symbol,
                    onValueChange = { raw ->
                        val upper = raw.uppercase()
                        symbol = upper
                        if (segment == TradeSegment.OPTIONS || segment == TradeSegment.FUTURES) {
                            IndexLotSizes.findBySymbol(upper)?.let { spec ->
                                lotSizeText = spec.lotSize.toString()
                                exchange = spec.exchange
                            }
                        }
                    },
                    label = { Text("Ticker / Strike") },
                    placeholder = { Text("e.g. NIFTY 24500 CE") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("trade_symbol_input")
                )
                FilterChip(
                    selected = exchange == Exchange.NSE.name,
                    onClick = { exchange = if (exchange == Exchange.NSE.name) Exchange.BSE.name else Exchange.NSE.name },
                    label = { Text(exchange) },
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            // Segment chips
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TradeSegment.entries.forEach { seg ->
                    FilterChip(
                        selected = segment == seg,
                        onClick = {
                            segment = seg
                            if (seg == TradeSegment.EQUITY_INTRADAY || seg == TradeSegment.EQUITY_DELIVERY) {
                                lotSizeText = "1"
                            } else {
                                val matched = IndexLotSizes.findBySymbol(symbol)
                                lotSizeText = (matched?.lotSize ?: if (exchange == "BSE") 20 else 65).toString()
                            }
                        },
                        label = { Text(seg.shortLabel) }
                    )
                }
            }

            // Quick Index Lot Auto-Pick Chips for Options / Futures
            if (segment == TradeSegment.OPTIONS || segment == TradeSegment.FUTURES) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IndexLotSizes.ALL.take(6).forEach { spec ->
                        FilterChip(
                            selected = symbol.startsWith(spec.code),
                            onClick = {
                                if (!symbol.startsWith(spec.code)) symbol = "${spec.code} "
                                exchange = spec.exchange
                                lotSizeText = spec.lotSize.toString()
                            },
                            label = { Text("${spec.code} (${spec.lotSize})") }
                        )
                    }
                }
            }

            SegmentedPillBar(
                options = listOf("Buy (Long)", "Sell (Short)"),
                selectedIndex = if (direction == TradeDirection.LONG) 0 else 1,
                onSelect = { direction = if (it == 0) TradeDirection.LONG else TradeDirection.SHORT }
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it.filter(Char::isDigit) },
                    label = { Text(if (segment == TradeSegment.OPTIONS || segment == TradeSegment.FUTURES) "Lots" else "Qty") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("trade_qty_input")
                )
                if (segment == TradeSegment.OPTIONS || segment == TradeSegment.FUTURES) {
                    OutlinedTextField(
                        value = lotSizeText,
                        onValueChange = { lotSizeText = it.filter(Char::isDigit) },
                        label = { Text("Lot Size") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = dateKey,
                    onValueChange = { dateKey = it },
                    label = { Text("Date") },
                    singleLine = true,
                    modifier = Modifier.weight(1.2f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = entryText,
                    onValueChange = { entryText = it },
                    label = { Text("Entry ₹") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("trade_entry_input")
                )
                OutlinedTextField(
                    value = exitText,
                    onValueChange = { exitText = it },
                    label = { Text("Exit ₹ (blank=Open)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("trade_exit_input")
                )
            }

            if (livePreview != null) {
                val (pnlTriple, rMult) = livePreview
                val (gross, breakdown, net) = pnlTriple
                HairlineCard(
                    containerColor = if (net >= 0) tc.profitContainer.copy(alpha = 0.55f) else tc.lossContainer.copy(alpha = 0.55f),
                    borderColor = if (net >= 0) tc.profit.copy(alpha = 0.4f) else tc.loss.copy(alpha = 0.4f),
                    cornerRadius = 12.dp,
                    contentPadding = 12.dp
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Gross: ${Formatters.inrSigned(gross, true)}", style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle), color = tc.textMuted)
                                Text("SEBI Charges (${breakdown.exchange.label}): -${Formatters.inr(breakdown.totalCharges, true)}", style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle), color = tc.warning)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    "Net ${Formatters.inrSigned(net, true)}",
                                    style = MaterialTheme.typography.titleMedium.merge(TabularNumberStyle),
                                    color = if (net >= 0) tc.profit else tc.loss
                                )
                                if (rMult != 0.0) {
                                    Text(Formatters.rMult(rMult), style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle), color = tc.textMuted)
                                }
                            }
                        }
                        Text(
                            text = buildString {
                                append("Brok ${Formatters.inr(breakdown.brokerage, true)}")
                                append(" • STT ${Formatters.inr(breakdown.stt, true)}")
                                append(" • Exch ${Formatters.inr(breakdown.exchangeTxn + breakdown.ipft, true)}")
                                append(" • Stamp ${Formatters.inr(breakdown.stampDuty, true)}")
                                if (breakdown.dpCharges > 0.0) append(" • DP ${Formatters.inr(breakdown.dpCharges, true)}")
                                append(" • GST ${Formatters.inr(breakdown.gst, true)}")
                            },
                            style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                            color = tc.textSubtle
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = stopText,
                    onValueChange = { stopText = it },
                    label = { Text("Stop Loss ₹") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it },
                    label = { Text("Target ₹") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            if (plannedRR != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Planned Risk : Reward", style = MaterialTheme.typography.labelSmall, color = tc.textMuted)
                    StatusPill(
                        text = "1 : ${Formatters.ratio(plannedRR)}",
                        containerColor = if (plannedRR >= 1.5) tc.profitContainer else tc.warningContainer,
                        contentColor = if (plannedRR >= 1.5) tc.profit else tc.warning
                    )
                }
            }

            if (strategies.isNotEmpty()) {
                Text("Strategy", style = MaterialTheme.typography.labelLarge, color = tc.textMuted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    strategies.forEach { s ->
                        FilterChip(
                            selected = selectedStrategyId == s.id,
                            onClick = {
                                if (selectedStrategyId == s.id) { selectedStrategyId = null; selectedStrategyName = "" }
                                else { selectedStrategyId = s.id; selectedStrategyName = s.name }
                            },
                            label = { Text(s.name) }
                        )
                    }
                }
            }

            EmotionAndMistakeSection(
                selectedEmotion = emotion,
                onSelectEmotion = { emotion = it },
                selectedMistakes = selectedMistakes,
                onToggleMistake = { tag ->
                    selectedMistakes = if (tag in selectedMistakes) selectedMistakes - tag else selectedMistakes + tag
                },
                reviewAnswers = reviewAnswers,
                onSetReviewAnswer = { key, value ->
                    reviewAnswers = if (value == null) reviewAnswers - key else reviewAnswers + (key to value)
                }
            )

            TradeScreenshotPickerSection(
                screenshotPath = screenshotPath,
                onPathChanged = { screenshotPath = it }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Followed My Trading Plan", style = MaterialTheme.typography.titleSmall)
                    Text("Updates your simple discipline streak", style = MaterialTheme.typography.bodySmall, color = tc.textMuted)
                }
                Switch(checked = followedPlan, onCheckedChange = { followedPlan = it })
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes / Key Takeaway") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            if (errorMessage != null) {
                Text(errorMessage!!, color = tc.loss, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    val sym = symbol.trim()
                    val en = entryText.toDoubleOrNull()
                    if (sym.isEmpty()) { errorMessage = "Enter a ticker or strike symbol."; return@Button }
                    if (qty <= 0 || en == null || en <= 0.0) { errorMessage = "Enter valid qty and entry price."; return@Button }
                    val ex = exitText.toDoubleOrNull()?.takeIf { it > 0.0 }
                    val sl = stopText.toDoubleOrNull()?.takeIf { it >= 0.0 }
                    val tgt = targetText.toDoubleOrNull()?.takeIf { it > 0.0 }

                    val (gross, charges, net, rMult) = if (ex != null) {
                        val (g, ch, n) = IndianChargesEngine.computeTradePnl(
                            segment, direction, en, ex, qty * lotSize, defaultBrokerage, exEnum
                        )
                        val r = IndianChargesEngine.computeRMultiple(direction, en, ex, sl)
                        listOf(g, ch.totalCharges, n, r)
                    } else listOf(0.0, 0.0, 0.0, 0.0)

                    val now = System.currentTimeMillis()
                    onSave(
                        TradeEntity(
                            id = existing?.id ?: 0,
                            symbol = sym,
                            exchange = exchange,
                            segment = segment.name,
                            direction = direction.name,
                            quantity = qty,
                            lotSize = lotSize,
                            entryPrice = en,
                            exitPrice = ex,
                            stopLoss = sl,
                            targetPrice = tgt,
                            entryTimestamp = existing?.entryTimestamp ?: now,
                            exitTimestamp = if (ex != null) (existing?.exitTimestamp ?: now) else null,
                            dateKey = dateKey.trim().ifBlank { DateUtils.todayKey() },
                            grossPnl = gross,
                            charges = charges,
                            netPnl = net,
                            rMultiple = rMult,
                            strategyId = selectedStrategyId,
                            strategyName = selectedStrategyName,
                            emotion = emotion,
                            mistakesCsv = selectedMistakes.joinToString(","),
                            followedPlan = followedPlan,
                            notes = notes.trim(),
                            screenshotPath = screenshotPath,
                            reviewAnswersCsv = reviewAnswers.entries.joinToString(";") { "${it.key}=${it.value}" }
                        )
                    )
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_trade_button"),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Outlined.CheckCircle, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (existing == null) "Save Trade" else "Update Trade")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayDrillDownSheet(
    dateKey: String,
    trades: List<TradeEntity>,
    existingNote: DailyNoteEntity?,
    onAddTradeForDay: (String) -> Unit,
    onEditTrade: (TradeEntity) -> Unit,
    onSaveNote: (DailyNoteEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val tc = LocalTradeColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var plan by remember(dateKey) { mutableStateOf(existingNote?.preMarketPlan ?: "") }
    var reflection by remember(dateKey) { mutableStateOf(existingNote?.endOfDayReflection ?: "") }
    var rulesFollowed by remember(dateKey) { mutableStateOf(existingNote?.rulesFollowed ?: true) }

    val closed = trades.filter { !it.isOpen }
    val dayNet = closed.sumOf { it.netPnl }
    val dayCharges = closed.sumOf { it.charges }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(DateUtils.displayDate(dateKey), style = MaterialTheme.typography.headlineSmall)
                    Text("${trades.size} trade(s) • Charges: ${Formatters.inr(dayCharges)}", style = MaterialTheme.typography.bodySmall, color = tc.textMuted)
                }
                StatusPill(
                    text = Formatters.inrSigned(dayNet),
                    containerColor = if (dayNet >= 0) tc.profitContainer else tc.lossContainer,
                    contentColor = if (dayNet >= 0) tc.profit else tc.loss
                )
            }

            if (trades.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    trades.forEach { t -> TradeCompactRow(trade = t, onClick = { onDismiss(); onEditTrade(t) }) }
                }
            }

            OutlinedButton(
                onClick = { onDismiss(); onAddTradeForDay(dateKey) },
                border = BorderStroke(1.dp, tc.cardBorder),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Log Trade for ${DateUtils.shortDate(dateKey)}")
            }

            HairlineCard(cornerRadius = 14.dp, contentPadding = 12.dp) {
                Text("Daily Note", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(plan, { plan = it }, label = { Text("Pre-Market Plan") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(reflection, { reflection = it }, label = { Text("End-of-Day Reflection") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Followed Rules Today", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = rulesFollowed, onCheckedChange = { rulesFollowed = it })
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        onSaveNote(DailyNoteEntity(dateKey = dateKey, preMarketPlan = plan.trim(), endOfDayReflection = reflection.trim(), rulesFollowed = rulesFollowed))
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) { Text("Save Note") }
            }
        }
    }
}
