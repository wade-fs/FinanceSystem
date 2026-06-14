// domain/model/Models.kt
package com.wade.fs.domain.model

data class Indicator(
    val id: String,
    val country: String,       // TW / US / JP
    val category: String,      // Inflation / Liquidity / Rates / Growth / Labor / Trade
    val name: String,
    val unit: String,
    val frequency: String,     // daily / monthly / quarterly
    val current: Double?,
    val previous: Double?,
    val change: Double?,
    val trend: String,         // up / down / flat / unknown
    val updatedAt: String,
    val series: List<SeriesPoint> = emptyList(),
    val source: String = "",
    val error: String? = null,
)

data class SeriesPoint(
    val t: String,   // "2026-01-01"
    val v: Double,
)

data class StockQuote(
    val ticker: String,
    val name: String,
    val country: String,
    val price: Double?,
    val change: Double?,
    val pct: Double?,
    val marketCap: Double?,    // 億
    val updatedAt: String,
    val error: String? = null,
)

data class Fundamentals(
    val ticker: String,
    val name: String,
    val country: String,
    val period: String,         // "2025-Q4"
    val revenue: Double? = null,
    val grossProfit: Double? = null,
    val operatingIncome: Double? = null,
    val netIncome: Double? = null,
    val eps: Double? = null,
    val revenueYoy: Double? = null,
    val grossMargin: Double? = null,
    val opMargin: Double? = null,
    val netMargin: Double? = null,
    val cfo: Double? = null,
    val capex: Double? = null,
    val fcf: Double? = null,
    val source: String = "",
    val error: String? = null,
)

data class Valuation(
    val ticker: String,
    val name: String,
    val country: String,
    val date: String,
    val pe: Double? = null,
    val pb: Double? = null,
    val ps: Double? = null,
    val dividendYield: Double? = null,
    val roe: Double? = null,
    val roa: Double? = null,
    val debtEquity: Double? = null,
    val source: String = "",
    val error: String? = null,
)

data class CompanySnapshot(
    val ticker: String,
    val name: String,
    val country: String,
    val sector: String = "",
    val quote: StockQuote? = null,
    val fundamentals: List<Fundamentals> = emptyList(),   // 最近 8 季
    val valuation: Valuation? = null,
)

// Heatmap
data class HeatmapCell(
    val country: String,
    val indicator: String,
    val value: Double?,
    val signal: Int,    // 1=綠 0=黃 -1=紅
)

enum class Signal { POSITIVE, NEUTRAL, NEGATIVE, UNKNOWN }
fun Int.toSignal() = when (this) { 1 -> Signal.POSITIVE; -1 -> Signal.NEGATIVE; 0 -> Signal.NEUTRAL; else -> Signal.UNKNOWN }
