// data/local/entities/Entities.kt
package com.wade.fs.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "indicators")
data class IndicatorEntity(
    @PrimaryKey val id: String,          // e.g. "US_CPI"
    val country: String,
    val category: String,
    val name: String,
    val unit: String,
    val frequency: String,
    val current: Double?,
    val previous: Double?,
    val change: Double?,
    val trend: String,
    val updatedAt: String,
    val seriesJson: String = "[]",       // JSON array of {t,v}
    val source: String = "",
    val error: String? = null,
    val fetchedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "fundamentals")
data class FundamentalsEntity(
    @PrimaryKey val id: String,          // "{ticker}_{period}"
    val ticker: String,
    val name: String,
    val country: String,
    val period: String,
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
    val fetchedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "valuations")
data class ValuationEntity(
    @PrimaryKey val ticker: String,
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
    val fetchedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "quotes")
data class QuoteEntity(
    @PrimaryKey val ticker: String,
    val name: String,
    val country: String,
    val price: Double?,
    val change: Double?,
    val pct: Double?,
    val marketCap: Double?,
    val updatedAt: String,
    val fetchedAt: Long = System.currentTimeMillis(),
)
