package com.example.domain

import com.example.data.local.Exchange
import com.example.data.local.TradeDirection
import com.example.data.local.TradeSegment
import kotlin.math.abs

enum class OptionType(val label: String) {
    CE("Call (CE)"),
    PE("Put (PE)")
}

data class OptionStrikeRiskResult(
    val contractLabel: String,
    val exchange: String,
    val totalQty: Int,
    val lotSize: Int,
    val lots: Int,
    val capitalRequiredInr: Double,
    val riskPoints: Double,
    val rewardPoints: Double?,
    val grossLossAtSl: Double,
    val grossProfitAtTarget: Double?,
    val slChargeBreakdown: ChargeBreakdown,
    val targetChargeBreakdown: ChargeBreakdown?,
    val netRiskInr: Double,
    val netRewardInr: Double?,
    val grossRiskRewardRatio: Double?,
    val netRiskRewardRatio: Double?,
    val breakevenSpot: Double?,
    val targetWarning: String? = null
)

data class RiskCalcOutcome(
    val result: OptionStrikeRiskResult? = null,
    val validationError: String? = null
)

object RiskCalculatorEngine {

    /**
     * Automatically calculates Risk, Reward, Gross & Net R:R, Breakeven Spot (when strike is entered),
     * Capital Required, and SEBI True-to-Label / Budget 2026 charges directly from Entry, Stop Loss,
     * optional Target, optional Strike Price, and auto-picked NSE/BSE lot size.
     */
    fun calculateOptionStrikeRisk(
        index: IndexSpec,
        optionType: OptionType,
        direction: TradeDirection,
        strikePrice: Double?,
        entryPremium: Double?,
        stopLossPremium: Double?,
        targetPremium: Double?,
        lots: Int,
        lotSizeOverride: Int = index.lotSize,
        brokeragePerOrder: Double = 20.0
    ): RiskCalcOutcome {
        if (entryPremium == null || entryPremium <= 0.0) {
            return RiskCalcOutcome(
                validationError = "Enter Entry ₹ premium to automatically calculate Risk, Reward, and R:R."
            )
        }
        if (stopLossPremium == null || stopLossPremium < 0.0) {
            return RiskCalcOutcome(
                validationError = "Enter Stop Loss ₹ premium (0 allowed for Option Buy full-premium risk)."
            )
        }
        if (lots <= 0 || lotSizeOverride <= 0) {
            return RiskCalcOutcome(validationError = "Lots and Lot Size must be at least 1.")
        }

        val validStop = if (direction == TradeDirection.LONG) {
            stopLossPremium < entryPremium
        } else {
            stopLossPremium > entryPremium
        }
        if (!validStop) {
            val msg = if (direction == TradeDirection.LONG) {
                "For Option Buy, Stop Loss ₹ must be lower than Entry ₹ ($entryPremium)."
            } else {
                "For Option Sell, Stop Loss ₹ must be higher than Entry ₹ ($entryPremium)."
            }
            return RiskCalcOutcome(validationError = msg)
        }

        val ex = runCatching { Exchange.valueOf(index.exchange) }.getOrDefault(Exchange.NSE)
        val totalQty = lots * lotSizeOverride
        val hasStrike = strikePrice != null && strikePrice > 0.0
        val contractLabel = if (hasStrike) {
            "${index.code} ${strikePrice!!.toInt()} ${optionType.name}"
        } else {
            "${index.code} ${optionType.name}"
        }

        val capitalRequired = entryPremium * totalQty
        val riskPoints = abs(entryPremium - stopLossPremium)
        val grossLoss = riskPoints * totalQty
        val (_, slCharges, _) = IndianChargesEngine.computeTradePnl(
            segment = TradeSegment.OPTIONS,
            direction = direction,
            entryPrice = entryPremium,
            exitPrice = stopLossPremium,
            totalQty = totalQty,
            brokeragePerOrder = brokeragePerOrder,
            exchange = ex
        )
        val netRisk = grossLoss + slCharges.totalCharges

        var targetWarning: String? = null
        val validTarget = when {
            targetPremium == null -> null
            targetPremium < 0.0 -> {
                targetWarning = "Target ₹ cannot be negative."
                null
            }
            direction == TradeDirection.LONG && targetPremium <= entryPremium -> {
                targetWarning = "For Option Buy, Target ₹ must be higher than Entry ₹."
                null
            }
            direction == TradeDirection.SHORT && targetPremium >= entryPremium -> {
                targetWarning = "For Option Sell, Target ₹ must be lower than Entry ₹."
                null
            }
            else -> targetPremium
        }

        val rewardPoints = validTarget?.let { abs(it - entryPremium) }
        val grossProfit = rewardPoints?.let { it * totalQty }
        val targetCharges = validTarget?.let { t ->
            IndianChargesEngine.computeTradePnl(
                segment = TradeSegment.OPTIONS,
                direction = direction,
                entryPrice = entryPremium,
                exitPrice = t,
                totalQty = totalQty,
                brokeragePerOrder = brokeragePerOrder,
                exchange = ex
            ).second
        }
        val netReward = if (grossProfit != null && targetCharges != null) {
            grossProfit - targetCharges.totalCharges
        } else null

        val grossRR = if (grossProfit != null && grossLoss > 0.0001) {
            grossProfit / grossLoss
        } else null
        val netRR = if (netReward != null && netRisk > 0.0001) {
            netReward / netRisk
        } else null

        val breakevenSpot = if (hasStrike) {
            when (optionType) {
                OptionType.CE -> strikePrice!! + entryPremium
                OptionType.PE -> strikePrice!! - entryPremium
            }
        } else null

        return RiskCalcOutcome(
            result = OptionStrikeRiskResult(
                contractLabel = contractLabel,
                exchange = ex.label,
                totalQty = totalQty,
                lotSize = lotSizeOverride,
                lots = lots,
                capitalRequiredInr = capitalRequired,
                riskPoints = riskPoints,
                rewardPoints = rewardPoints,
                grossLossAtSl = grossLoss,
                grossProfitAtTarget = grossProfit,
                slChargeBreakdown = slCharges,
                targetChargeBreakdown = targetCharges,
                netRiskInr = netRisk,
                netRewardInr = netReward,
                grossRiskRewardRatio = grossRR,
                netRiskRewardRatio = netRR,
                breakevenSpot = breakevenSpot,
                targetWarning = targetWarning
            )
        )
    }

    /**
     * Suggests a target premium for a desired Risk:Reward multiple (e.g., 1:2).
     */
    fun suggestTargetPremium(
        direction: TradeDirection,
        entryPremium: Double,
        stopLossPremium: Double,
        ratio: Double
    ): Double? {
        if (entryPremium <= 0.0 || stopLossPremium < 0.0 || ratio <= 0.0) return null
        val riskPts = abs(entryPremium - stopLossPremium)
        if (riskPts <= 0.0001) return null
        val target = if (direction == TradeDirection.LONG) {
            entryPremium + riskPts * ratio
        } else {
            (entryPremium - riskPts * ratio).coerceAtLeast(0.05)
        }
        return kotlin.math.round(target * 20.0) / 20.0 // round to NSE ₹0.05 tick
    }

    /**
     * Computes planned Gross Risk:Reward ratio for any trade entry/stop/target.
     */
    fun computePlannedRiskReward(
        direction: TradeDirection,
        entryPrice: Double?,
        stopLoss: Double?,
        targetPrice: Double?
    ): Double? {
        if (entryPrice == null || stopLoss == null || targetPrice == null) return null
        if (entryPrice <= 0.0 || stopLoss < 0.0 || targetPrice < 0.0) return null
        val risk = if (direction == TradeDirection.LONG) entryPrice - stopLoss else stopLoss - entryPrice
        val reward = if (direction == TradeDirection.LONG) targetPrice - entryPrice else entryPrice - targetPrice
        if (risk <= 0.0001 || reward <= 0.0001) return null
        return reward / risk
    }
}
