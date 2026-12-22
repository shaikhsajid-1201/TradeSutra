package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class TradeSegment(val label: String, val shortLabel: String) {
    EQUITY_INTRADAY("Equity Intraday", "INTRA"),
    EQUITY_DELIVERY("Equity Delivery", "CNC"),
    FUTURES("Futures", "FUT"),
    OPTIONS("Options (CE/PE)", "OPT")
}

enum class TradeDirection(val label: String) {
    LONG("Long"),
    SHORT("Short")
}

enum class Exchange(val label: String) {
    NSE("NSE"),
    BSE("BSE")
}

@Entity(tableName = "trades")
data class TradeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val symbol: String,
    val exchange: String = Exchange.NSE.name,
    val segment: String = TradeSegment.EQUITY_INTRADAY.name,
    val direction: String = TradeDirection.LONG.name,
    val quantity: Int,
    val lotSize: Int = 1,
    val entryPrice: Double,
    val exitPrice: Double? = null,
    val stopLoss: Double? = null,
    val targetPrice: Double? = null,
    val entryTimestamp: Long,
    val exitTimestamp: Long? = null,
    val dateKey: String,
    val grossPnl: Double = 0.0,
    val charges: Double = 0.0,
    val netPnl: Double = 0.0,
    val rMultiple: Double = 0.0,
    val strategyId: Long? = null,
    val strategyName: String = "",
    val emotion: String = "Focused",
    val mistakesCsv: String = "",
    val followedPlan: Boolean = true,
    val setupUrl: String = "",
    val optionMeta: String = "",
    val notes: String = "",
    val screenshotPath: String = "",
    val reviewAnswersCsv: String = ""
) {
    val isOpen: Boolean get() = exitPrice == null
    val mistakeList: List<String>
        get() = mistakesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    val reviewAnswersMap: Map<String, String>
        get() = reviewAnswersCsv.split(";")
            .mapNotNull { entry ->
                val idx = entry.indexOf('=')
                if (idx <= 0) null else entry.substring(0, idx) to entry.substring(idx + 1)
            }.toMap()
}

@Entity(tableName = "strategies")
data class StrategyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val segment: String = TradeSegment.OPTIONS.name,
    val marketRegime: String = "Trending",
    val riskPerTradePct: Double = 1.0,
    val entryRules: String,
    val exitRules: String,
    val checklistLines: String = "",
    val resourceUrl: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    val checklistItems: List<String>
        get() = checklistLines.split("\n").map { it.trim() }.filter { it.isNotEmpty() }
}

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val category: String = "General",
    val description: String = "",
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "daily_notes")
data class DailyNoteEntity(
    @PrimaryKey val dateKey: String,
    val preMarketPlan: String = "",
    val endOfDayReflection: String = "",
    val rulesFollowed: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "challenges")
data class ChallengeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val targetDays: Int = 20,
    val completedDays: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
) {
    val isCompleted: Boolean get() = targetDays > 0 && completedDays >= targetDays
    val progress: Float get() = if (targetDays > 0) (completedDays / targetDays.toFloat()).coerceIn(0f, 1f) else 0f
}
