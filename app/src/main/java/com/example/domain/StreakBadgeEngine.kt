package com.example.domain

import com.example.data.local.TradeEntity

data class StreakSummary(
    val currentStreakDays: Int,
    val greenDayStreak: Int,
    val ruleCleanStreak: Int
)

object StreakBadgeEngine {

    fun computeStreaks(trades: List<TradeEntity>): StreakSummary {
        if (trades.isEmpty()) return StreakSummary(0, 0, 0)
        val byDay = trades.groupBy { it.dateKey }.toSortedMap(compareByDescending { it })

        var loggingStreak = 0
        var prevKey: String? = null
        for (key in byDay.keys) {
            if (prevKey == null) {
                loggingStreak = 1
                prevKey = key
            } else {
                val gap = DateUtils.daysBetween(key, prevKey)
                if (gap in 1..3) {
                    loggingStreak++
                    prevKey = key
                } else break
            }
        }

        var greenStreak = 0
        for (key in byDay.keys) {
            val closed = byDay[key].orEmpty().filter { !it.isOpen }
            if (closed.isEmpty()) continue
            if (closed.sumOf { it.netPnl } > 0.0) greenStreak++ else break
        }

        var ruleStreak = 0
        for (key in byDay.keys) {
            val list = byDay[key].orEmpty()
            if (list.all { it.followedPlan }) ruleStreak++ else break
        }

        return StreakSummary(
            currentStreakDays = loggingStreak,
            greenDayStreak = greenStreak,
            ruleCleanStreak = ruleStreak
        )
    }
}
