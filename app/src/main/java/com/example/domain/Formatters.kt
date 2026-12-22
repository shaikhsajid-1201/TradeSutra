package com.example.domain

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

object Formatters {
    private val enIn = Locale("en", "IN")

    fun inr(amount: Double, showDecimals: Boolean = false): String {
        val negative = amount < -0.004
        val absVal = abs(amount)
        val formattedNumber = formatIndianNumber(absVal, showDecimals)
        return if (negative) "-₹$formattedNumber" else "₹$formattedNumber"
    }

    fun inrSigned(amount: Double, showDecimals: Boolean = false): String {
        return when {
            amount > 0.004 -> "+₹${formatIndianNumber(amount, showDecimals)}"
            amount < -0.004 -> "-₹${formatIndianNumber(abs(amount), showDecimals)}"
            else -> "₹0"
        }
    }

    fun inrCompact(amount: Double, signed: Boolean = false): String {
        val absVal = abs(amount)
        val sign = when {
            amount < -0.004 -> "-"
            signed && amount > 0.004 -> "+"
            else -> ""
        }
        return when {
            absVal >= 10_000_000.0 -> "${sign}₹${String.format(enIn, "%.2fCr", absVal / 10_000_000.0)}"
            absVal >= 100_000.0 -> "${sign}₹${String.format(enIn, "%.2fL", absVal / 100_000.0)}"
            absVal >= 1_000.0 -> "${sign}₹${String.format(enIn, "%.1fk", absVal / 1_000.0)}"
            else -> "${sign}₹${String.format(enIn, "%.0f", absVal)}"
        }
    }

    fun price(amount: Double): String {
        val symbols = DecimalFormatSymbols(enIn)
        return "₹${DecimalFormat("#,##,##0.00", symbols).format(amount)}"
    }

    fun pct(value: Double, signed: Boolean = false, decimals: Int = 1): String {
        val fmt = "%.${decimals}f%%"
        val prefix = if (signed && value > 0.004) "+" else ""
        return "$prefix${String.format(Locale.US, fmt, value)}"
    }

    fun rMult(value: Double, signed: Boolean = true): String {
        val prefix = if (signed && value > 0.004) "+" else ""
        return "$prefix${String.format(Locale.US, "%.2fR", value)}"
    }

    fun ratio(value: Double): String {
        return if (value.isInfinite() || value > 99.0) "∞" else String.format(Locale.US, "%.2f", value)
    }

    fun qty(value: Double): String {
        return if (value % 1.0 == 0.0) value.toLong().toString() else String.format(Locale.US, "%.2f", value)
    }

    private fun formatIndianNumber(absVal: Double, showDecimals: Boolean): String {
        val rounded = if (showDecimals) absVal else kotlin.math.round(absVal)
        val integerPart = rounded.toLong()
        val decPart = if (showDecimals) {
            val d = kotlin.math.round((rounded - integerPart) * 100).toInt().coerceIn(0, 99)
            String.format(Locale.US, ".%02d", d)
        } else ""
        val s = integerPart.toString()
        if (s.length <= 3) return s + decPart
        val lastThree = s.takeLast(3)
        val rest = s.dropLast(3)
        val groupedRest = rest.reversed().chunked(2).joinToString(",").reversed()
        return "$groupedRest,$lastThree$decPart"
    }

    fun openSafeUrl(context: Context, rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return false
        val normalized = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "https://$trimmed"
        }
        return runCatching {
            val uri = Uri.parse(normalized)
            if (uri.scheme != "http" && uri.scheme != "https") return false
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
