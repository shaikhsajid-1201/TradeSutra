package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.BucketStat
import com.example.domain.EquityPoint
import com.example.domain.Formatters
import com.example.ui.theme.LocalTradeColors
import com.example.ui.theme.TabularNumberStyle
import kotlin.math.abs
import kotlin.math.max

@Composable
fun EquityCurveCanvas(
    points: List<EquityPoint>,
    modifier: Modifier = Modifier,
    height: Dp = 180.dp,
    showBaseline: Boolean = true
) {
    val tc = LocalTradeColors.current
    val primary = MaterialTheme.colorScheme.primary
    val netPositive = (points.lastOrNull()?.cumulativePnl ?: 0.0) >= 0.0
    val lineColor = if (points.size <= 1) primary else if (netPositive) tc.profit else tc.loss
    val gridColor = tc.cardBorder.copy(alpha = 0.75f)
    val startVal = points.firstOrNull()?.equity ?: 0.0

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        if (points.isEmpty()) return@Canvas
        val padX = 12f
        val padY = 18f
        val w = size.width - padX * 2
        val h = size.height - padY * 2

        for (i in 0..3) {
            val y = padY + (h * i / 3f)
            drawLine(
                color = gridColor,
                start = Offset(padX, y),
                end = Offset(size.width - padX, y),
                strokeWidth = 1f
            )
        }

        if (points.size == 1) {
            val midY = padY + h / 2f
            drawLine(
                color = primary.copy(alpha = 0.55f),
                start = Offset(padX, midY),
                end = Offset(size.width - padX, midY),
                strokeWidth = 3f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
            )
            drawCircle(color = primary, radius = 6f, center = Offset(size.width - padX, midY))
            return@Canvas
        }

        val minEq = points.minOf { it.equity }
        val maxEq = points.maxOf { it.equity }
        val span = max(maxEq - minEq, 1.0)

        fun xAt(idx: Int): Float = padX + (w * idx / (points.size - 1).toFloat())
        fun yAt(eq: Double): Float = padY + h - (((eq - minEq) / span).toFloat() * h)

        if (showBaseline) {
            val baseY = yAt(startVal)
            drawLine(
                color = tc.textSubtle.copy(alpha = 0.55f),
                start = Offset(padX, baseY),
                end = Offset(size.width - padX, baseY),
                strokeWidth = 1.5f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
            )
        }

        val linePath = Path()
        val fillPath = Path()
        points.forEachIndexed { idx, pt ->
            val x = xAt(idx)
            val y = yAt(pt.equity)
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, padY + h)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(xAt(points.lastIndex), padY + h)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.22f), lineColor.copy(alpha = 0.0f)),
                startY = padY,
                endY = padY + h
            )
        )
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        val lastX = xAt(points.lastIndex)
        val lastY = yAt(points.last().equity)
        drawCircle(color = lineColor.copy(alpha = 0.25f), radius = 12f, center = Offset(lastX, lastY))
        drawCircle(color = lineColor, radius = 5.5f, center = Offset(lastX, lastY))
    }
}

@Composable
fun MiniSparklineCanvas(
    points: List<EquityPoint>,
    modifier: Modifier = Modifier
) {
    val tc = LocalTradeColors.current
    val netPositive = (points.lastOrNull()?.cumulativePnl ?: 0.0) >= 0.0
    val strokeColor = if (points.size < 2) tc.textSubtle else if (netPositive) tc.profit else tc.loss
    Canvas(modifier = modifier) {
        if (points.size < 2) {
            drawLine(
                color = tc.cardBorder,
                start = Offset(0f, size.height / 2f),
                end = Offset(size.width, size.height / 2f),
                strokeWidth = 2.5f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
            )
            return@Canvas
        }
        val minVal = points.minOf { it.equity }
        val maxVal = points.maxOf { it.equity }
        val span = max(maxVal - minVal, 1.0)
        val path = Path()
        val fill = Path()
        points.forEachIndexed { idx, pt ->
            val x = size.width * idx / (points.size - 1).toFloat()
            val y = size.height - (((pt.equity - minVal) / span).toFloat() * (size.height - 8f)) - 4f
            if (idx == 0) {
                path.moveTo(x, y)
                fill.moveTo(x, size.height)
                fill.lineTo(x, y)
            } else {
                path.lineTo(x, y)
                fill.lineTo(x, y)
            }
        }
        fill.lineTo(size.width, size.height)
        fill.close()
        drawPath(
            path = fill,
            brush = Brush.verticalGradient(listOf(strokeColor.copy(alpha = 0.22f), Color.Transparent))
        )
        drawPath(
            path = path,
            color = strokeColor,
            style = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun PnlBarChartCanvas(
    stats: List<BucketStat>,
    modifier: Modifier = Modifier,
    height: Dp = 152.dp
) {
    val tc = LocalTradeColors.current
    if (stats.isEmpty()) return
    val maxAbs = max(stats.maxOf { abs(it.netPnl) }, 1.0)
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
        ) {
            val midY = size.height / 2f
            drawLine(
                color = tc.cardBorder,
                start = Offset(0f, midY),
                end = Offset(size.width, midY),
                strokeWidth = 1.5f
            )
            val slotW = size.width / stats.size.toFloat()
            val barW = (slotW * 0.56f).coerceAtMost(44f)
            val halfH = (size.height / 2f) - 10f
            stats.forEachIndexed { idx, bucket ->
                val centerX = slotW * idx + slotW / 2f
                val ratio = (abs(bucket.netPnl) / maxAbs).toFloat().coerceIn(0.04f, 1f)
                val barH = ratio * halfH
                val top = if (bucket.netPnl >= 0) midY - barH else midY
                val color = if (bucket.netPnl >= 0) tc.profit else tc.loss
                drawRoundRect(
                    color = color,
                    topLeft = Offset(centerX - barW / 2f, top),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(6f, 6f)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            stats.forEach { b ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = b.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = tc.textMuted,
                        maxLines = 1
                    )
                    Text(
                        text = Formatters.inrCompact(b.netPnl, signed = true),
                        style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                        color = if (b.netPnl >= 0) tc.profit else tc.loss,
                        maxLines = 1,
                        overflow = TextOverflow.Clip
                    )
                }
            }
        }
    }
}

@Composable
fun heatmapDayColor(netPnl: Double, maxAbs: Double): Color {
    val tc = LocalTradeColors.current
    if (abs(netPnl) < 0.01) return tc.heatmapZero
    val intensity = (abs(netPnl) / max(maxAbs, 1.0)).toFloat().coerceIn(0.22f, 1f)
    return if (netPnl > 0.0) {
        tc.profit.copy(alpha = 0.16f + intensity * 0.42f)
    } else {
        tc.loss.copy(alpha = 0.16f + intensity * 0.42f)
    }
}
