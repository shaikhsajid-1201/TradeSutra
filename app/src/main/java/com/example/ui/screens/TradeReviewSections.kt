package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.ScreenshotStorage
import com.example.ui.components.HairlineCard
import com.example.ui.theme.LocalTradeColors
import kotlinx.coroutines.launch

val EmotionOptionsPositive = listOf("Focused", "Calm", "Disciplined", "Confident", "Patient", "Neutral")
val EmotionOptionsCaution = listOf(
    "FOMO", "Anxious", "Impatient", "Frustrated", "Greedy",
    "Fearful", "Overconfident", "Hesitant", "Revengeful", "Tired"
)

val MistakeOptions = listOf(
    "Chased Entry",
    "Revenge Trade",
    "Moved Stop Loss",
    "No Stop Loss",
    "Early Exit",
    "Late Entry",
    "Oversized",
    "Overtrading",
    "Averaged Down",
    "Fought Trend",
    "Ignored Rules",
    "No Setup / Plan",
    "Event Gambling",
    "Held Past Expiry",
    "Broke Daily Limit",
    "Distracted"
)

data class ReviewQuestion(val key: String, val question: String)

val TradeReviewQuestions = listOf(
    ReviewQuestion("a_plus", "Was this an A+ setup from my playbook?"),
    ReviewQuestion("planned_entry", "Did I enter at my planned trigger level?"),
    ReviewQuestion("risk_cap", "Was position size within my max risk rule?"),
    ReviewQuestion("sl_respected", "Did I respect my stop loss without widening?"),
    ReviewQuestion("take_again", "Would I take this exact trade again?")
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmotionAndMistakeSection(
    selectedEmotion: String,
    onSelectEmotion: (String) -> Unit,
    selectedMistakes: Set<String>,
    onToggleMistake: (String) -> Unit,
    reviewAnswers: Map<String, String>,
    onSetReviewAnswer: (String, String?) -> Unit
) {
    val tc = LocalTradeColors.current

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Emotion Before / During Trade", style = MaterialTheme.typography.labelLarge, color = tc.textMuted)
        Text("Mindset & Steady", style = MaterialTheme.typography.labelSmall, color = tc.profit)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            EmotionOptionsPositive.forEach { em ->
                FilterChip(
                    selected = selectedEmotion == em,
                    onClick = { onSelectEmotion(em) },
                    label = { Text(em) }
                )
            }
        }
        Text("Pressure & Impulse", style = MaterialTheme.typography.labelSmall, color = tc.warning)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            EmotionOptionsCaution.forEach { em ->
                FilterChip(
                    selected = selectedEmotion == em,
                    onClick = { onSelectEmotion(em) },
                    label = { Text(em) }
                )
            }
        }

        Spacer(modifier = Modifier.height(2.dp))
        Text("Mistakes (Optional — select all that apply)", style = MaterialTheme.typography.labelLarge, color = tc.textMuted)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MistakeOptions.forEach { tag ->
                FilterChip(
                    selected = tag in selectedMistakes,
                    onClick = { onToggleMistake(tag) },
                    label = { Text(tag) }
                )
            }
        }

        Spacer(modifier = Modifier.height(2.dp))
        HairlineCard(
            containerColor = tc.elevatedSurface,
            cornerRadius = 12.dp,
            contentPadding = 12.dp
        ) {
            Text("Quick Self-Review Questions", style = MaterialTheme.typography.titleSmall)
            Text(
                "Honest check-ins help spot repeatable habits.",
                style = MaterialTheme.typography.labelSmall,
                color = tc.textMuted
            )
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TradeReviewQuestions.forEach { q ->
                    val current = reviewAnswers[q.key]
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(q.question, style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = current == "Yes",
                                onClick = { onSetReviewAnswer(q.key, if (current == "Yes") null else "Yes") },
                                label = { Text("Yes") }
                            )
                            FilterChip(
                                selected = current == "No",
                                onClick = { onSetReviewAnswer(q.key, if (current == "No") null else "No") },
                                label = { Text("No") }
                            )
                            FilterChip(
                                selected = current == "N/A",
                                onClick = { onSetReviewAnswer(q.key, if (current == "N/A") null else "N/A") },
                                label = { Text("N/A") }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TradeScreenshotPickerSection(
    screenshotPath: String,
    onPathChanged: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tc = LocalTradeColors.current

    var isSaving by remember { mutableStateOf(false) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var showFullScreen by remember { mutableStateOf(false) }

    val pickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isSaving = true
            scope.launch {
                val saved = ScreenshotStorage.saveFromUri(context, uri)
                if (saved != null) {
                    if (screenshotPath.isNotBlank() && screenshotPath != saved) {
                        ScreenshotStorage.deleteFile(screenshotPath)
                    }
                    onPathChanged(saved)
                }
                isSaving = false
            }
        }
    }

    LaunchedEffect(screenshotPath) {
        previewBitmap = if (screenshotPath.isNotBlank()) {
            ScreenshotStorage.loadBitmapSampled(screenshotPath, maxDim = 960)
        } else null
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Trade Screenshot (Optional)", style = MaterialTheme.typography.labelLarge, color = tc.textMuted)
        if (screenshotPath.isBlank()) {
            OutlinedButton(
                onClick = {
                    pickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                enabled = !isSaving,
                border = BorderStroke(1.dp, tc.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("add_screenshot_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isSaving) "Saving Screenshot..." else "Attach Chart / Order Screenshot")
            }
        } else {
            Surface(
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, tc.cardBorder),
                color = tc.elevatedSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                            .clickable { if (previewBitmap != null) showFullScreen = true },
                        contentAlignment = Alignment.Center
                    ) {
                        val bmp = previewBitmap
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Trade screenshot preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Surface(
                                color = Color.Black.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.Fullscreen,
                                        contentDescription = "Tap to zoom",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text("View", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                }
                            }
                        } else {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                pickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Replace")
                        }
                        IconButton(
                            onClick = {
                                ScreenshotStorage.deleteFile(screenshotPath)
                                onPathChanged("")
                            },
                            modifier = Modifier.testTag("remove_screenshot_button")
                        ) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = "Remove screenshot",
                                tint = tc.loss
                            )
                        }
                    }
                }
            }
        }
    }

    if (showFullScreen && previewBitmap != null) {
        Dialog(
            onDismissRequest = { showFullScreen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.94f))
                    .clickable { showFullScreen = false }
            ) {
                Image(
                    bitmap = previewBitmap!!.asImageBitmap(),
                    contentDescription = "Full screen trade screenshot",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                )
                IconButton(
                    onClick = { showFullScreen = false },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                        .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close preview", tint = Color.White)
                }
            }
        }
    }
}
