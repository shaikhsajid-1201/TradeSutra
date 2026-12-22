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
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.ExportRange
import com.example.domain.ReportExportEngine
import com.example.ui.MainUiState
import com.example.ui.components.HairlineCard
import com.example.ui.theme.LocalTradeColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExportReportSheet(
    state: MainUiState,
    onExport: (Boolean, ExportRange) -> Unit,
    onDismiss: () -> Unit
) {
    val tc = LocalTradeColors.current
    var range by remember { mutableStateOf(ExportRange.THIS_MONTH) }
    val matchingCount = remember(state.trades, range) {
        ReportExportEngine.filterTradesByRange(state.trades, range).size
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Export Report", style = MaterialTheme.typography.headlineSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExportRange.entries.forEach { r ->
                    FilterChip(selected = range == r, onClick = { range = r }, label = { Text(r.label) })
                }
            }
            HairlineCard(cornerRadius = 12.dp, contentPadding = 12.dp) {
                Text("$matchingCount trade(s) in ${range.label}.", style = MaterialTheme.typography.bodyMedium)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { onExport(true, range); onDismiss() },
                    modifier = Modifier.weight(1f).height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("PDF Report")
                }
                OutlinedButton(
                    onClick = { onExport(false, range); onDismiss() },
                    border = BorderStroke(1.dp, tc.cardBorder),
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Icon(Icons.Outlined.Description, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("CSV Ledger")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    state: MainUiState,
    onSaveAccount: (Double, Double, Int, Double) -> Unit,
    onReplayIntro: () -> Unit,
    onClearAll: () -> Unit,
    onOpenExport: () -> Unit,
    onDismiss: () -> Unit
) {
    val tc = LocalTradeColors.current
    val prefs = state.preferences
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var capital by remember { mutableStateOf(if (prefs.startingCapitalInr > 0) prefs.startingCapitalInr.toLong().toString() else "") }
    var dailyLoss by remember { mutableStateOf(if (prefs.dailyLossLimitInr > 0) prefs.dailyLossLimitInr.toLong().toString() else "") }
    var maxTrades by remember { mutableStateOf(if (prefs.maxTradesPerDay > 0) prefs.maxTradesPerDay.toString() else "") }
    var brokerage by remember { mutableStateOf(prefs.defaultBrokeragePerOrder.toInt().toString()) }
    var showWipeConfirm by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Settings", style = MaterialTheme.typography.headlineSmall)

            Text("Optional Account & Daily Limits (INR)", style = MaterialTheme.typography.labelLarge, color = tc.textMuted)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(capital, { capital = it.filter { ch -> ch.isDigit() || ch == '.' } }, label = { Text("Capital ₹") }, placeholder = { Text("0") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(dailyLoss, { dailyLoss = it.filter { ch -> ch.isDigit() || ch == '.' } }, label = { Text("Daily Loss Cap ₹") }, placeholder = { Text("Off") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(maxTrades, { maxTrades = it.filter(Char::isDigit) }, label = { Text("Max Trades/Day") }, placeholder = { Text("Off") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(brokerage, { brokerage = it.filter { ch -> ch.isDigit() || ch == '.' } }, label = { Text("Brokerage/Order ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
            }
            Button(
                onClick = {
                    onSaveAccount(
                        capital.toDoubleOrNull() ?: 0.0,
                        dailyLoss.toDoubleOrNull() ?: 0.0,
                        maxTrades.toIntOrNull() ?: 0,
                        brokerage.toDoubleOrNull() ?: 20.0
                    )
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) { Text("Save Settings") }

            HairlineCard(cornerRadius = 14.dp, contentPadding = 12.dp) {
                OutlinedButton(
                    onClick = { onDismiss(); onOpenExport() },
                    border = BorderStroke(1.dp, tc.cardBorder),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) { Text("Export CSV / PDF Report") }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { onReplayIntro(); onDismiss() },
                        border = BorderStroke(1.dp, tc.cardBorder),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("View Intro") }
                    OutlinedButton(
                        onClick = { showWipeConfirm = true },
                        border = BorderStroke(1.dp, tc.loss.copy(alpha = 0.5f)),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Clear Data", color = tc.loss) }
                }
            }
        }
    }

    if (showWipeConfirm) {
        AlertDialog(
            onDismissRequest = { showWipeConfirm = false },
            title = { Text("Clear All Data?") },
            text = { Text("This deletes all trades, strategies, bookmarks, challenges, and notes saved on this device and resets capital to ₹0.") },
            confirmButton = {
                TextButton(onClick = { showWipeConfirm = false; onClearAll(); onDismiss() }) {
                    Text("Clear All", color = tc.loss)
                }
            },
            dismissButton = {
                TextButton(onClick = { showWipeConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
