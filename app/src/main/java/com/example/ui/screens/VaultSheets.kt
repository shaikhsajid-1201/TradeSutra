package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.BookmarkEntity
import com.example.data.local.ChallengeEntity
import com.example.data.local.StrategyEntity
import com.example.data.local.TradeSegment
import com.example.ui.theme.LocalTradeColors

private val BookmarkCategories = listOf("Charts", "Broker", "IPO Links", "Screeners", "News", "Learning")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StrategyEditorSheet(
    existing: StrategyEntity?,
    onSave: (StrategyEntity) -> Unit,
    onDelete: ((StrategyEntity) -> Unit)?,
    onDismiss: () -> Unit
) {
    val tc = LocalTradeColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var segment by remember { mutableStateOf(existing?.segment ?: TradeSegment.OPTIONS.name) }
    var regime by remember { mutableStateOf(existing?.marketRegime ?: "Trending") }
    var riskPct by remember { mutableStateOf(existing?.riskPerTradePct?.toString() ?: "1.0") }
    var entryRules by remember { mutableStateOf(existing?.entryRules ?: "") }
    var exitRules by remember { mutableStateOf(existing?.exitRules ?: "") }
    var url by remember { mutableStateOf(existing?.resourceUrl ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (existing == null) "New Strategy" else "Edit Strategy", style = MaterialTheme.typography.headlineSmall)
                if (existing != null && onDelete != null) {
                    IconButton(onClick = { onDelete(existing); onDismiss() }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete strategy", tint = tc.loss)
                    }
                }
            }
            OutlinedTextField(name, { name = it }, label = { Text("Strategy Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TradeSegment.entries.forEach { s -> FilterChip(selected = segment == s.name, onClick = { segment = s.name }, label = { Text(s.shortLabel) }) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(regime, { regime = it }, label = { Text("Market Type") }, singleLine = true, modifier = Modifier.weight(1.4f))
                OutlinedTextField(riskPct, { riskPct = it }, label = { Text("Risk %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(0.8f))
            }
            OutlinedTextField(entryRules, { entryRules = it }, label = { Text("Entry Rules") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(exitRules, { exitRules = it }, label = { Text("Exit Rules") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(url, { url = it }, label = { Text("Reference Link (Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(notes, { notes = it }, label = { Text("Notes") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            if (error != null) Text(error!!, color = tc.loss, style = MaterialTheme.typography.bodySmall)
            Button(
                onClick = {
                    if (name.isBlank() || entryRules.isBlank()) {
                        error = "Enter a strategy name and entry rules."
                        return@Button
                    }
                    onSave(
                        StrategyEntity(
                            id = existing?.id ?: 0,
                            name = name.trim(),
                            segment = segment,
                            marketRegime = regime.trim().ifBlank { "Any" },
                            riskPerTradePct = riskPct.toDoubleOrNull()?.coerceAtLeast(0.1) ?: 1.0,
                            entryRules = entryRules.trim(),
                            exitRules = exitRules.trim().ifBlank { "Respect stop loss." },
                            resourceUrl = url.trim(),
                            notes = notes.trim()
                        )
                    )
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) { Text("Save Strategy") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BookmarkEditorSheet(
    existing: BookmarkEntity?,
    onSave: (BookmarkEntity) -> Unit,
    onDelete: ((BookmarkEntity) -> Unit)?,
    onDismiss: () -> Unit
) {
    val tc = LocalTradeColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var url by remember { mutableStateOf(existing?.url ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: "Charts") }
    var desc by remember { mutableStateOf(existing?.description ?: "") }
    var pinned by remember { mutableStateOf(existing?.isPinned ?: false) }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (existing == null) "Add Your Link" else "Edit Bookmark", style = MaterialTheme.typography.headlineSmall)
                if (existing != null && onDelete != null) {
                    IconButton(onClick = { onDelete(existing); onDismiss() }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete bookmark", tint = tc.loss)
                    }
                }
            }
            OutlinedTextField(title, { title = it }, label = { Text("Title") }, placeholder = { Text("e.g. TradingView, IPO Allotment") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(url, { url = it }, label = { Text("Link / URL") }, placeholder = { Text("https://...") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Text("Category", style = MaterialTheme.typography.labelLarge, color = tc.textMuted)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BookmarkCategories.forEach { cat -> FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) }) }
            }
            OutlinedTextField(desc, { desc = it }, label = { Text("Short Note (Optional)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Pin to top", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = pinned, onCheckedChange = { pinned = it })
            }
            Text("Links open directly in their native app or device browser.", style = MaterialTheme.typography.labelSmall, color = tc.textSubtle)
            if (error != null) Text(error!!, color = tc.loss, style = MaterialTheme.typography.bodySmall)
            Button(
                onClick = {
                    if (title.isBlank() || url.trim().length < 4) {
                        error = "Enter a valid title and URL."
                        return@Button
                    }
                    onSave(
                        BookmarkEntity(
                            id = existing?.id ?: 0,
                            title = title.trim(),
                            url = url.trim(),
                            category = category,
                            description = desc.trim(),
                            isPinned = pinned
                        )
                    )
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) { Text("Save Bookmark") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChallengeEditorSheet(
    onSave: (ChallengeEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val tc = LocalTradeColors.current
    var title by remember { mutableStateOf("") }
    var daysText by remember { mutableStateOf("20") }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("New Simple Challenge", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(title, { title = it }, label = { Text("Challenge Name") }, placeholder = { Text("e.g. 20 Days No Overtrading") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(daysText, { daysText = it.filter(Char::isDigit) }, label = { Text("Target Days") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
            if (error != null) Text(error!!, color = tc.loss, style = MaterialTheme.typography.bodySmall)
            Spacer(modifier = Modifier.height(2.dp))
            Button(
                onClick = {
                    val days = daysText.toIntOrNull()
                    if (title.isBlank() || days == null || days <= 0) {
                        error = "Enter a challenge name and positive target days."
                        return@Button
                    }
                    onSave(ChallengeEntity(title = title.trim(), targetDays = days, completedDays = 0))
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) { Text("Start Challenge") }
        }
    }
}
