package com.example.domain

import com.example.data.local.TradeEntity
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

data class EquityPoint(
    val label: String,
    val dateKey: String,
    val equity: Double,
    val cumulativePnl: Double,
    val drawdown: Double
)

data class DayPnlSummary(
    val dateKey: String,
    val netPnl: Double,
    val grossPnl: Double,
    val charges: Double,
    val tradeCount: Int,
    val winCount: Int,
    val rulesFollowedPct: Double
)

data class BucketStat(
    val label: String,
    val tradeCount: Int,
    val winRatePct: Double,
    val netPnl: Double,
    val avgR: Double
)

data class StrategyPerformance(
    val strategyId: Long?,
    val name: String,
    val tradeCount: Int,
    val winRatePct: Double,
    val profitFactor: Double,
    val netPnl: Double,
    val avgR: Double
)

data class AnalyticsSummary(
    val totalClosedTrades: Int,
    val openTradesCount: Int,
    val winCount: Int,
    val lossCount: Int,
    val winRatePct: Double,
    val grossPnl: Double,
    val totalCharges: Double,
    val netPnl: Double,
    val profitFactor: Double,
    val expectancyInr: Double,
    val avgRMultiple: Double,
    val avgWinInr: Double,
    val avgLossInr: Double,
    val bestTradeInr: Double,
    val worstTradeInr: Double,
    val maxDrawdownInr: Double,
    val maxDrawdownPct: Double,
    val sharpeLike: Double,
    val ruleAdherencePct: Double,
    val chargesDragPct: Double,
    val equityCurve: List<EquityPoint>,
    val dailyMap: Map<String, DayPnlSummary>,
    val dayOfWeekStats: List<BucketStat>,
    val hourStats: List<BucketStat>,
    val strategyStats: List<StrategyPerformance>,
    val mistakeCosts: List<BucketStat>,
    val emotionStats: List<BucketStat>,
    val todayNetPnl: Double,
    val todayTradesCount: Int,
    val weekNetPnl: Double,
    val monthNetPnl: Double
)

object AnalyticsEngine {

    fun compute(trades: List<TradeEntity>, startingCapital: Double): AnalyticsSummary {
        val closed = trades.filter { !it.isOpen }.sortedBy { it.exitTimestamp ?: it.entryTimestamp }
        val openCount = trades.count { it.isOpen }
        val todayKey = DateUtils.todayKey()
        val weekStart = DateUtils.currentWeekStartKey()
        val monthPrefix = todayKey.take(7)

        val dailyMap = trades.groupBy { it.dateKey }.mapValues { (key, list) ->
            val closedDay = list.filter { !it.isOpen }
            val followed = list.count { it.followedPlan }
            DayPnlSummary(
                dateKey = key,
                netPnl = closedDay.sumOf { it.netPnl },
                grossPnl = closedDay.sumOf { it.grossPnl },
                charges = closedDay.sumOf { it.charges },
                tradeCount = list.size,
                winCount = closedDay.count { it.netPnl > 0.0 },
                rulesFollowedPct = if (list.isNotEmpty()) (followed * 100.0) / list.size else 100.0
            )
        }

        val todayNetPnl = dailyMap[todayKey]?.netPnl ?: 0.0
        val todayTradesCount = trades.count { it.dateKey == todayKey }
        val weekNetPnl = closed.filter { it.dateKey >= weekStart }.sumOf { it.netPnl }
        val monthNetPnl = closed.filter { it.dateKey.startsWith(monthPrefix) }.sumOf { it.netPnl }

        if (closed.isEmpty()) {
            return AnalyticsSummary(
                totalClosedTrades = 0,
                openTradesCount = openCount,
                winCount = 0,
                lossCount = 0,
                winRatePct = 0.0,
                grossPnl = 0.0,
                totalCharges = 0.0,
                netPnl = 0.0,
                profitFactor = 0.0,
                expectancyInr = 0.0,
                avgRMultiple = 0.0,
                avgWinInr = 0.0,
                avgLossInr = 0.0,
                bestTradeInr = 0.0,
                worstTradeInr = 0.0,
                maxDrawdownInr = 0.0,
                maxDrawdownPct = 0.0,
                sharpeLike = 0.0,
                ruleAdherencePct = 0.0,
                chargesDragPct = 0.0,
                equityCurve = listOf(EquityPoint("Start", todayKey, startingCapital, 0.0, 0.0)),
                dailyMap = dailyMap,
                dayOfWeekStats = emptyList(),
                hourStats = emptyList(),
                strategyStats = emptyList(),
                mistakeCosts = emptyList(),
                emotionStats = emptyList(),
                todayNetPnl = todayNetPnl,
                todayTradesCount = todayTradesCount,
                weekNetPnl = weekNetPnl,
                monthNetPnl = monthNetPnl
            )
        }

        val wins = closed.filter { it.netPnl > 0.0 }
        val losses = closed.filter { it.netPnl < 0.0 }
        val grossProfit = wins.sumOf { it.netPnl }
        val grossLossAbs = abs(losses.sumOf { it.netPnl })
        val totalGross = closed.sumOf { it.grossPnl }
        val totalCharges = closed.sumOf { it.charges }
        val totalNet = closed.sumOf { it.netPnl }
        val winRate = (wins.size * 100.0) / closed.size
        val profitFactor = if (grossLossAbs > 0.01) grossProfit / grossLossAbs else if (grossProfit > 0) Double.POSITIVE_INFINITY else 0.0
        val avgWin = if (wins.isNotEmpty()) grossProfit / wins.size else 0.0
        val avgLoss = if (losses.isNotEmpty()) grossLossAbs / losses.size else 0.0
        val expectancy = totalNet / closed.size
        val rTrades = closed.filter { it.rMultiple != 0.0 }
        val avgR = if (rTrades.isNotEmpty()) rTrades.sumOf { it.rMultiple } / rTrades.size else 0.0
        val followedCount = closed.count { it.followedPlan }
        val adherence = (followedCount * 100.0) / closed.size
        val chargesDrag = if (abs(totalGross) > 1.0) (totalCharges / max(abs(totalGross), totalCharges)) * 100.0 else 0.0

        var running = startingCapital
        var peak = startingCapital
        var maxDdInr = 0.0
        var maxDdPct = 0.0
        val curve = ArrayList<EquityPoint>(closed.size + 1)
        curve.add(EquityPoint("Start", closed.first().dateKey, startingCapital, 0.0, 0.0))
        for (trade in closed) {
            running += trade.netPnl
            if (running > peak) peak = running
            val dd = peak - running
            val ddPct = if (peak > 0.0) (dd / peak) * 100.0 else 0.0
            if (dd > maxDdInr) maxDdInr = dd
            if (ddPct > maxDdPct) maxDdPct = ddPct
            curve.add(
                EquityPoint(
                    label = DateUtils.shortDate(trade.dateKey),
                    dateKey = trade.dateKey,
                    equity = running,
                    cumulativePnl = running - startingCapital,
                    drawdown = dd
                )
            )
        }

        val mean = totalNet / closed.size
        val variance = closed.sumOf { (it.netPnl - mean) * (it.netPnl - mean) } / closed.size
        val stdDev = sqrt(variance)
        val sharpeLike = if (stdDev > 1.0) (mean / stdDev) * sqrt(closed.size.toDouble()) else 0.0

        val dowNames = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        val dowStats = closed.groupBy { DateUtils.dayOfWeekIndexMondayZero(it.dateKey) }
            .toSortedMap()
            .map { (idx, list) ->
                val wr = (list.count { it.netPnl > 0.0 } * 100.0) / list.size
                val rList = list.filter { it.rMultiple != 0.0 }
                BucketStat(
                    label = dowNames.getOrElse(idx) { "—" },
                    tradeCount = list.size,
                    winRatePct = wr,
                    netPnl = list.sumOf { it.netPnl },
                    avgR = if (rList.isNotEmpty()) rList.map { it.rMultiple }.average() else 0.0
                )
            }

        val hourStats = closed.groupBy { DateUtils.hourOfDay(it.entryTimestamp) }
            .toSortedMap()
            .map { (hour, list) ->
                val wr = (list.count { it.netPnl > 0.0 } * 100.0) / list.size
                val rList = list.filter { it.rMultiple != 0.0 }
                BucketStat(
                    label = String.format("%02d:00", hour),
                    tradeCount = list.size,
                    winRatePct = wr,
                    netPnl = list.sumOf { it.netPnl },
                    avgR = if (rList.isNotEmpty()) rList.map { it.rMultiple }.average() else 0.0
                )
            }

        val strategyStats = closed.groupBy { it.strategyName.ifBlank { "Untagged" } }
            .map { (name, list) ->
                val gp = list.filter { it.netPnl > 0.0 }.sumOf { it.netPnl }
                val gl = abs(list.filter { it.netPnl < 0.0 }.sumOf { it.netPnl })
                val pf = if (gl > 0.01) gp / gl else if (gp > 0) Double.POSITIVE_INFINITY else 0.0
                val rList = list.filter { it.rMultiple != 0.0 }
                StrategyPerformance(
                    strategyId = list.firstOrNull()?.strategyId,
                    name = name,
                    tradeCount = list.size,
                    winRatePct = (list.count { it.netPnl > 0.0 } * 100.0) / list.size,
                    profitFactor = pf,
                    netPnl = list.sumOf { it.netPnl },
                    avgR = if (rList.isNotEmpty()) rList.map { it.rMultiple }.average() else 0.0
                )
            }.sortedByDescending { it.netPnl }

        val mistakeBuckets = mutableMapOf<String, MutableList<TradeEntity>>()
        closed.forEach { trade ->
            trade.mistakeList.forEach { tag ->
                mistakeBuckets.getOrPut(tag) { mutableListOf() }.add(trade)
            }
        }
        val mistakeCosts = mistakeBuckets.map { (tag, list) ->
            val rList = list.filter { it.rMultiple != 0.0 }
            BucketStat(
                label = tag,
                tradeCount = list.size,
                winRatePct = (list.count { it.netPnl > 0.0 } * 100.0) / list.size,
                netPnl = list.sumOf { it.netPnl },
                avgR = if (rList.isNotEmpty()) rList.map { it.rMultiple }.average() else 0.0
            )
        }.sortedBy { it.netPnl }

        val emotionStats = closed.groupBy { it.emotion.ifBlank { "Neutral" } }
            .map { (emotion, list) ->
                val rList = list.filter { it.rMultiple != 0.0 }
                BucketStat(
                    label = emotion,
                    tradeCount = list.size,
                    winRatePct = (list.count { it.netPnl > 0.0 } * 100.0) / list.size,
                    netPnl = list.sumOf { it.netPnl },
                    avgR = if (rList.isNotEmpty()) rList.map { it.rMultiple }.average() else 0.0
                )
            }.sortedByDescending { it.netPnl }

        return AnalyticsSummary(
            totalClosedTrades = closed.size,
            openTradesCount = openCount,
            winCount = wins.size,
            lossCount = losses.size,
            winRatePct = winRate,
            grossPnl = totalGross,
            totalCharges = totalCharges,
            netPnl = totalNet,
            profitFactor = profitFactor,
            expectancyInr = expectancy,
            avgRMultiple = avgR,
            avgWinInr = avgWin,
            avgLossInr = avgLoss,
            bestTradeInr = closed.maxOf { it.netPnl },
            worstTradeInr = closed.minOf { it.netPnl },
            maxDrawdownInr = maxDdInr,
            maxDrawdownPct = maxDdPct,
            sharpeLike = sharpeLike,
            ruleAdherencePct = adherence,
            chargesDragPct = chargesDrag,
            equityCurve = curve,
            dailyMap = dailyMap,
            dayOfWeekStats = dowStats,
            hourStats = hourStats,
            strategyStats = strategyStats,
            mistakeCosts = mistakeCosts,
            emotionStats = emotionStats,
            todayNetPnl = todayNetPnl,
            todayTradesCount = todayTradesCount,
            weekNetPnl = weekNetPnl,
            monthNetPnl = monthNetPnl
        )
    }
}
