package com.example.domain

data class IndexSpec(
    val code: String,
    val displayName: String,
    val exchange: String,
    val lotSize: Int,
    val strikeStep: Int,
    val note: String = ""
)

object IndexLotSizes {
    val ALL: List<IndexSpec> = listOf(
        // NSE Indices (SEBI-aligned 2026 lot sizes)
        IndexSpec("NIFTY", "NIFTY 50", "NSE", lotSize = 65, strikeStep = 50),
        IndexSpec("BANKNIFTY", "BANKNIFTY", "NSE", lotSize = 30, strikeStep = 100),
        IndexSpec("FINNIFTY", "FINNIFTY", "NSE", lotSize = 60, strikeStep = 50),
        IndexSpec("MIDCPNIFTY", "MIDCPNIFTY", "NSE", lotSize = 120, strikeStep = 25),
        IndexSpec("NIFTYNXT50", "NIFTY NEXT 50", "NSE", lotSize = 25, strikeStep = 100),
        // BSE Indices
        IndexSpec("SENSEX", "SENSEX", "BSE", lotSize = 20, strikeStep = 100, note = "25 from Jan 2027 expiry"),
        IndexSpec("BANKEX", "BANKEX", "BSE", lotSize = 30, strikeStep = 100),
        IndexSpec("SENSEX50", "SENSEX 50", "BSE", lotSize = 75, strikeStep = 50)
    )

    fun byExchange(exchange: String): List<IndexSpec> = ALL.filter { it.exchange == exchange }

    fun findBySymbol(symbol: String): IndexSpec? {
        val upper = symbol.uppercase()
        return ALL.firstOrNull { upper.startsWith(it.code) }
    }
}
