package com.example.domain

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.local.TradeEntity
import com.example.data.local.TradeSegment
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

enum class ExportRange(val label: String) {
    THIS_WEEK("This Week"),
    THIS_MONTH("This Month"),
    QUARTER("Quarter"),
    FINANCIAL_YEAR("FY (Apr-Mar)"),
    ALL_TIME("All Time")
}

object ReportExportEngine {

    fun filterTradesByRange(trades: List<TradeEntity>, range: ExportRange): List<TradeEntity> {
        val today = DateUtils.todayKey()
        val startKey = when (range) {
            ExportRange.THIS_WEEK -> DateUtils.currentWeekStartKey()
            ExportRange.THIS_MONTH -> "${today.take(7)}-01"
            ExportRange.QUARTER -> DateUtils.quarterStartKey()
            ExportRange.FINANCIAL_YEAR -> DateUtils.financialYearStartKey()
            ExportRange.ALL_TIME -> "0000-01-01"
        }
        return trades.filter { it.dateKey >= startKey }.sortedByDescending { it.entryTimestamp }
    }

    fun writeCsv(output: OutputStream, trades: List<TradeEntity>) {
        val sb = StringBuilder()
        sb.appendLine("Date,Symbol,Exchange,Segment,Direction,Qty,LotSize,Entry,Exit,StopLoss,Target,GrossPnL_INR,Charges_INR,NetPnL_INR,R_Multiple,Strategy,Emotion,FollowedPlan,Mistakes,Notes")
        for (t in trades) {
            val segLabel = runCatching { TradeSegment.valueOf(t.segment).label }.getOrDefault(t.segment)
            sb.appendLine(
                listOf(
                    t.dateKey,
                    csvEscape(t.symbol),
                    t.exchange,
                    csvEscape(segLabel),
                    t.direction,
                    t.quantity.toString(),
                    t.lotSize.toString(),
                    t.entryPrice.toString(),
                    t.exitPrice?.toString() ?: "OPEN",
                    t.stopLoss?.toString() ?: "",
                    t.targetPrice?.toString() ?: "",
                    String.format("%.2f", t.grossPnl),
                    String.format("%.2f", t.charges),
                    String.format("%.2f", t.netPnl),
                    String.format("%.2f", t.rMultiple),
                    csvEscape(t.strategyName),
                    csvEscape(t.emotion),
                    if (t.followedPlan) "YES" else "NO",
                    csvEscape(t.mistakesCsv),
                    csvEscape(t.notes)
                ).joinToString(",")
            )
        }
        output.write(sb.toString().toByteArray(Charsets.UTF_8))
        output.flush()
    }

    fun writePdf(
        output: OutputStream,
        range: ExportRange,
        trades: List<TradeEntity>,
        startingCapital: Double
    ) {
        val analytics = AnalyticsEngine.compute(trades, startingCapital)
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val c: Canvas = page.canvas

        val bgPaint = Paint().apply { color = Color.parseColor("#FFFFFF") }
        val cardPaint = Paint().apply { color = Color.parseColor("#F4F6F9"); isAntiAlias = true }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#D8E0EA")
            style = Paint.Style.STROKE
            strokeWidth = 1f
            isAntiAlias = true
        }
        val titlePaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val subPaint = Paint().apply {
            color = Color.parseColor("#475569")
            textSize = 10.5f
            isAntiAlias = true
        }
        val accentPaint = Paint().apply {
            color = Color.parseColor("#0891B2")
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val labelPaint = Paint().apply {
            color = Color.parseColor("#64748B")
            textSize = 9.5f
            isAntiAlias = true
        }
        val valPaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 13f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 8.5f
            typeface = Typeface.MONOSPACE
            isAntiAlias = true
        }

        c.drawRect(0f, 0f, 595f, 842f, bgPaint)
        c.drawText("TRADESUTRA", 36f, 44f, accentPaint)
        c.drawText("Performance Report", 36f, 70f, titlePaint)
        c.drawText("Range: ${range.label}  •  Generated: ${DateUtils.todayKey()}  •  NSE/BSE (INR)", 36f, 88f, subPaint)

        val kpis = listOf(
            Triple("Net P&L (After Charges)", Formatters.inrSigned(analytics.netPnl), if (analytics.netPnl >= 0) "#059669" else "#E11D48"),
            Triple("Win Rate", Formatters.pct(analytics.winRatePct), "#0891B2"),
            Triple("Profit Factor", Formatters.ratio(analytics.profitFactor), "#0F172A"),
            Triple("Charges & STT Paid", Formatters.inr(analytics.totalCharges), "#D97706"),
            Triple("Max Drawdown", Formatters.inr(analytics.maxDrawdownInr), "#E11D48"),
            Triple("Rule Adherence", Formatters.pct(analytics.ruleAdherencePct), "#059669")
        )
        val cardW = 166f
        val cardH = 56f
        kpis.forEachIndexed { idx, (label, value, hex) ->
            val col = idx % 3
            val row = idx / 3
            val left = 36f + col * (cardW + 12f)
            val top = 112f + row * (cardH + 10f)
            c.drawRoundRect(left, top, left + cardW, top + cardH, 8f, 8f, cardPaint)
            c.drawRoundRect(left, top, left + cardW, top + cardH, 8f, 8f, borderPaint)
            c.drawText(label, left + 12f, top + 20f, labelPaint)
            valPaint.color = Color.parseColor(hex)
            c.drawText(value, left + 12f, top + 42f, valPaint)
        }

        var y = 262f
        c.drawText("STRATEGY SUMMARY", 36f, y, accentPaint)
        y += 14f
        c.drawLine(36f, y, 559f, y, borderPaint)
        y += 16f
        val stratRows = analytics.strategyStats.take(5)
        if (stratRows.isEmpty()) {
            c.drawText("No closed trades in this period.", 36f, y, subPaint)
            y += 18f
        } else {
            for (s in stratRows) {
                val line = "${s.name.take(22).padEnd(23)}  ${s.tradeCount.toString().padStart(3)} trades  WR ${Formatters.pct(s.winRatePct).padStart(6)}  ${Formatters.inrSigned(s.netPnl).padStart(12)}"
                bodyPaint.color = if (s.netPnl >= 0) Color.parseColor("#059669") else Color.parseColor("#E11D48")
                c.drawText(line, 36f, y, bodyPaint)
                y += 15f
            }
        }

        y += 22f
        c.drawText("EXECUTED TRADES (RECENT 24)", 36f, y, accentPaint)
        y += 14f
        c.drawLine(36f, y, 559f, y, borderPaint)
        y += 16f
        bodyPaint.color = Color.parseColor("#64748B")
        c.drawText("DATE        SYMBOL          SIDE   QTY     ENTRY      EXIT    CHARGES      NET P&L", 36f, y, bodyPaint)
        y += 14f

        for (t in trades.take(24)) {
            if (y > 800f) break
            val exitStr = t.exitPrice?.let { String.format("%.2f", it) } ?: "OPEN"
            val line = "${t.dateKey}  ${t.symbol.take(14).padEnd(15)} ${t.direction.take(5).padEnd(6)} ${(t.quantity * t.lotSize).toString().padStart(4)}  ${String.format("%.2f", t.entryPrice).padStart(8)}  ${exitStr.padStart(8)}  ${String.format("%.0f", t.charges).padStart(7)}  ${Formatters.inrSigned(t.netPnl).padStart(11)}"
            bodyPaint.color = when {
                t.isOpen -> Color.parseColor("#4F46E5")
                t.netPnl >= 0 -> Color.parseColor("#059669")
                else -> Color.parseColor("#E11D48")
            }
            c.drawText(line, 36f, y, bodyPaint)
            y += 15f
        }

        c.drawText("Generated locally on-device by TradeSutra", 36f, 822f, labelPaint)
        doc.finishPage(page)
        doc.writeTo(output)
        doc.close()
    }

    fun exportAndShare(
        context: Context,
        isPdf: Boolean,
        range: ExportRange,
        trades: List<TradeEntity>,
        startingCapital: Double
    ): Boolean {
        return runCatching {
            val filtered = filterTradesByRange(trades, range)
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val ext = if (isPdf) "pdf" else "csv"
            val mime = if (isPdf) "application/pdf" else "text/csv"
            val file = File(dir, "TradeSutra_${range.name.lowercase()}_${DateUtils.todayKey()}.$ext")
            FileOutputStream(file).use { out ->
                if (isPdf) writePdf(out, range, filtered, startingCapital)
                else writeCsv(out, filtered)
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "TradeSutra Report (${range.label})")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(
                Intent.createChooser(shareIntent, "Share TradeSutra ${ext.uppercase()} Report").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
            true
        }.getOrDefault(false)
    }

    private fun csvEscape(value: String): String {
        val clean = value.replace("\n", " ").replace("\r", " ")
        return if (clean.contains(",") || clean.contains("\"")) {
            "\"${clean.replace("\"", "\"\"")}\""
        } else clean
    }
}
