package com.example.domain

import com.example.data.local.Exchange
import com.example.data.local.TradeDirection
import com.example.data.local.TradeSegment
import kotlin.math.min

data class ChargeBreakdown(
    val exchange: Exchange,
    val turnover: Double,
    val brokerage: Double,
    val stt: Double,
    val exchangeTxn: Double,
    val ipft: Double,
    val sebiFee: Double,
    val stampDuty: Double,
    val dpCharges: Double,
    val gst: Double,
    val totalCharges: Double,
    val pointsToBreakeven: Double,
    val rateSummary: String
)

object IndianChargesEngine {
    /**
     * Deterministic Indian NSE/BSE statutory charge model per:
     * - SEBI "True to Label" circular (effective Oct 1, 2024; flat exchange rates, no slab rebates)
     * - Union Budget 2026 STT revision (effective Apr 1, 2026)
     *
     * Rates:
     * - Brokerage (discount-broker default, configurable):
     *   Delivery ₹0; Intraday/Futures min(₹brokeragePerOrder, 0.03%) per side; Options flat ₹brokeragePerOrder per order
     * - STT:
     *   Delivery 0.1% buy+sell; Intraday 0.025% sell; Futures 0.05% sell; Options 0.15% sell premium
     * - Exchange Txn (True-to-Label):
     *   NSE: Cash 0.00297%, Futures 0.00173%, Options 0.03503%
     *   BSE: Cash 0.00375%, Futures 0.0%, Options 0.0325% (0.0355% from Jan 1, 2027)
     * - IPFT (NSE only):
     *   Cash 0.0001%, Futures 0.0001%, Options 0.0005%
     * - SEBI Turnover Fee: ₹10 per crore (0.0001%) on turnover
     * - Stamp Duty (buy side only):
     *   Delivery 0.015%; Intraday 0.003%; Futures 0.002%; Options 0.003%
     * - DP Charges (Equity Delivery sell only): ₹13.00 + 18% GST = ₹15.34 flat per scrip
     * - GST: 18% on (Brokerage + Exchange Txn + IPFT + SEBI Fee) — STT & Stamp Duty are GST-exempt
     */
    fun calculate(
        segment: TradeSegment,
        direction: TradeDirection,
        buyPrice: Double,
        sellPrice: Double,
        totalQty: Int,
        brokeragePerOrder: Double = 20.0,
        exchange: Exchange = Exchange.NSE
    ): ChargeBreakdown {
        val qty = totalQty.coerceAtLeast(0).toDouble()
        val safeBuy = buyPrice.coerceAtLeast(0.0)
        val safeSell = sellPrice.coerceAtLeast(0.0)
        val buyValue = safeBuy * qty
        val sellValue = safeSell * qty
        val turnover = buyValue + sellValue
        val summary = rateSummary(segment, exchange)
        if (qty <= 0.0 || turnover <= 0.0) {
            return ChargeBreakdown(
                exchange = exchange,
                turnover = 0.0,
                brokerage = 0.0,
                stt = 0.0,
                exchangeTxn = 0.0,
                ipft = 0.0,
                sebiFee = 0.0,
                stampDuty = 0.0,
                dpCharges = 0.0,
                gst = 0.0,
                totalCharges = 0.0,
                pointsToBreakeven = 0.0,
                rateSummary = summary
            )
        }

        val brokerage = when (segment) {
            TradeSegment.EQUITY_DELIVERY -> 0.0
            TradeSegment.EQUITY_INTRADAY,
            TradeSegment.FUTURES -> {
                val buyBrok = if (buyValue > 0.0) min(brokeragePerOrder, buyValue * 0.0003) else 0.0
                val sellBrok = if (sellValue > 0.0) min(brokeragePerOrder, sellValue * 0.0003) else 0.0
                buyBrok + sellBrok
            }
            TradeSegment.OPTIONS -> {
                val orders = (if (buyValue > 0.0) 1 else 0) + (if (sellValue > 0.0) 1 else 0)
                brokeragePerOrder * orders
            }
        }

        val stt = when (segment) {
            TradeSegment.EQUITY_DELIVERY -> turnover * 0.001
            TradeSegment.EQUITY_INTRADAY -> sellValue * 0.00025
            TradeSegment.FUTURES -> sellValue * 0.0005
            TradeSegment.OPTIONS -> sellValue * 0.0015
        }

        val exchangeRate = when (exchange) {
            Exchange.NSE -> when (segment) {
                TradeSegment.EQUITY_DELIVERY,
                TradeSegment.EQUITY_INTRADAY -> 0.0000297
                TradeSegment.FUTURES -> 0.0000173
                TradeSegment.OPTIONS -> 0.0003503
            }
            Exchange.BSE -> when (segment) {
                TradeSegment.EQUITY_DELIVERY,
                TradeSegment.EQUITY_INTRADAY -> 0.0000375
                TradeSegment.FUTURES -> 0.0
                TradeSegment.OPTIONS -> 0.000325
            }
        }
        val exchangeTxn = turnover * exchangeRate

        val ipftRate = when (exchange) {
            Exchange.NSE -> when (segment) {
                TradeSegment.EQUITY_DELIVERY,
                TradeSegment.EQUITY_INTRADAY -> 0.000001
                TradeSegment.FUTURES -> 0.000001
                TradeSegment.OPTIONS -> 0.000005
            }
            Exchange.BSE -> 0.0
        }
        val ipft = turnover * ipftRate

        val sebiFee = turnover * 0.000001

        val stampRate = when (segment) {
            TradeSegment.EQUITY_DELIVERY -> 0.00015
            TradeSegment.EQUITY_INTRADAY -> 0.00003
            TradeSegment.FUTURES -> 0.00002
            TradeSegment.OPTIONS -> 0.00003
        }
        val stampDuty = buyValue * stampRate

        // Standard Demat DP charge on delivery sell leg (₹13 base + 18% GST = ₹15.34)
        val dpCharges = if (segment == TradeSegment.EQUITY_DELIVERY && sellValue > 0.0) 15.34 else 0.0

        // GST applies only to Brokerage, Exchange Txn, IPFT & SEBI fee (DP GST already included in ₹15.34)
        val gst = (brokerage + exchangeTxn + ipft + sebiFee) * 0.18
        val total = brokerage + stt + exchangeTxn + ipft + sebiFee + stampDuty + dpCharges + gst
        val breakeven = total / qty

        return ChargeBreakdown(
            exchange = exchange,
            turnover = turnover,
            brokerage = brokerage,
            stt = stt,
            exchangeTxn = exchangeTxn,
            ipft = ipft,
            sebiFee = sebiFee,
            stampDuty = stampDuty,
            dpCharges = dpCharges,
            gst = gst,
            totalCharges = total,
            pointsToBreakeven = breakeven,
            rateSummary = summary
        )
    }

    fun rateSummary(segment: TradeSegment, exchange: Exchange): String = when (segment) {
        TradeSegment.EQUITY_DELIVERY -> "${exchange.label} Cash CNC • STT 0.1% B+S • Exch ${if (exchange == Exchange.NSE) "0.00297%" else "0.00375%"} • DP ₹15.34 sell"
        TradeSegment.EQUITY_INTRADAY -> "${exchange.label} Intraday • STT 0.025% S • Exch ${if (exchange == Exchange.NSE) "0.00297%" else "0.00375%"} • Stamp 0.003% B"
        TradeSegment.FUTURES -> "${exchange.label} Futures • STT 0.05% S • Exch ${if (exchange == Exchange.NSE) "0.00173%" else "0%"} • Stamp 0.002% B"
        TradeSegment.OPTIONS -> "${exchange.label} Options • STT 0.15% S • Exch ${if (exchange == Exchange.NSE) "0.03503%" else "0.0325%*" } • Stamp 0.003% B"
    }

    fun computeTradePnl(
        segment: TradeSegment,
        direction: TradeDirection,
        entryPrice: Double,
        exitPrice: Double,
        totalQty: Int,
        brokeragePerOrder: Double,
        exchange: Exchange = Exchange.NSE
    ): Triple<Double, ChargeBreakdown, Double> {
        val gross = if (direction == TradeDirection.LONG) {
            (exitPrice - entryPrice) * totalQty
        } else {
            (entryPrice - exitPrice) * totalQty
        }
        val buySide = if (direction == TradeDirection.LONG) entryPrice else exitPrice
        val sellSide = if (direction == TradeDirection.LONG) exitPrice else entryPrice
        val breakdown = calculate(segment, direction, buySide, sellSide, totalQty, brokeragePerOrder, exchange)
        return Triple(gross, breakdown, gross - breakdown.totalCharges)
    }

    fun computeRMultiple(
        direction: TradeDirection,
        entryPrice: Double,
        exitPrice: Double,
        stopLoss: Double?
    ): Double {
        if (stopLoss == null || stopLoss <= 0.0) return 0.0
        val riskPerUnit = if (direction == TradeDirection.LONG) entryPrice - stopLoss else stopLoss - entryPrice
        if (riskPerUnit <= 0.0001) return 0.0
        val move = if (direction == TradeDirection.LONG) exitPrice - entryPrice else entryPrice - exitPrice
        return move / riskPerUnit
    }
}
