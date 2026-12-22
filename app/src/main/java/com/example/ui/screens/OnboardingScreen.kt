package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalTradeColors
import kotlinx.coroutines.launch

private data class IntroSlide(
    val icon: ImageVector,
    val title: String,
    val subtitle: String
)

private val Slides = listOf(
    IntroSlide(
        icon = Icons.Outlined.CalendarMonth,
        title = "Your Clean NSE/BSE\nTrading Journal",
        subtitle = "Log equity, futures, and options executions with automatic Indian statutory charges and a crisp Day, Week & Month P&L calendar."
    ),
    IntroSlide(
        icon = Icons.Outlined.Calculate,
        title = "Strike-Price Risk &\nAuto Lot Sizes",
        subtitle = "Pick NIFTY, BANKNIFTY, FINNIFTY, MIDCPNIFTY, SENSEX, or BANKEX — lot sizes auto-fill and Risk, Reward, R:R & Breakeven calculate instantly."
    ),
    IntroSlide(
        icon = Icons.Outlined.BookmarkBorder,
        title = "Simple Discipline &\nYour Own Links",
        subtitle = "Build clean journaling streaks, keep saved strategies, and bookmark your favorite chart, broker, or IPO links to open directly in their native apps."
    )
)

@Composable
fun OnboardingScreen(
    onFinish: (startingCapital: Double) -> Unit
) {
    val tc = LocalTradeColors.current
    val pagerState = rememberPagerState(pageCount = { Slides.size })
    val scope = rememberCoroutineScope()
    var capitalInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Header brand + Skip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(MaterialTheme.colorScheme.primary)
                )
                Text(
                    text = "TradeSutra",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            if (pagerState.currentPage < Slides.lastIndex) {
                TextButton(onClick = { onFinish(0.0) }) {
                    Text("Skip", color = tc.textMuted)
                }
            } else {
                Spacer(modifier = Modifier.width(48.dp))
            }
        }

        // Swipeable slides
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { index ->
            val slide = Slides[index]
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = slide.icon,
                        contentDescription = slide.title,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(44.dp)
                    )
                }
                Spacer(modifier = Modifier.height(28.dp))
                Text(
                    text = slide.title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = slide.subtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = tc.textMuted,
                    textAlign = TextAlign.Center
                )

                // Optional capital input on final slide (defaults empty -> ₹0)
                if (index == Slides.lastIndex) {
                    Spacer(modifier = Modifier.height(24.dp))
                    OutlinedTextField(
                        value = capitalInput,
                        onValueChange = { capitalInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Starting Capital ₹ (Optional — leave blank for ₹0)") },
                        placeholder = { Text("e.g. 100000") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_capital_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Starts completely empty. Everything is stored privately on your device.",
                        style = MaterialTheme.typography.labelSmall,
                        color = tc.textSubtle,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Indicator dots + CTA
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(Slides.size) { i ->
                    val active = i == pagerState.currentPage
                    Box(
                        modifier = Modifier
                            .height(7.dp)
                            .width(if (active) 24.dp else 7.dp)
                            .clip(CircleShape)
                            .background(
                                if (active) MaterialTheme.colorScheme.primary else tc.cardBorder
                            )
                    )
                }
            }

            Button(
                onClick = {
                    if (pagerState.currentPage < Slides.lastIndex) {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    } else {
                        val cap = capitalInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                        onFinish(cap)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("onboarding_cta_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text(
                    text = if (pagerState.currentPage < Slides.lastIndex) "Next" else "Get Started",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}
