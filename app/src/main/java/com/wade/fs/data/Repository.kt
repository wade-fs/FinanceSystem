// data/Repository.kt
package com.wade.fs.data

import android.util.Log
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.wade.fs.data.local.dao.*
import com.wade.fs.data.local.entities.*
import com.wade.fs.data.remote.finmind.FinMindApi
import com.wade.fs.data.remote.fred.FredApi
import com.wade.fs.domain.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "Repository"
private val gson = Gson()

// ── FRED Series 定義 ─────────────────────────────────────────────
data class FredSeriesDef(
    val seriesId: String, val name: String,
    val country: String, val category: String,
    val unit: String, val frequency: String,
)

val FRED_SERIES = mapOf(
    "US_M2"          to FredSeriesDef("M2SL",            "美國 M2",       "US","Liquidity","十億USD","monthly"),
    "US_CPI"         to FredSeriesDef("CPIAUCSL",        "美國 CPI",      "US","Inflation","index",  "monthly"),
    "US_CORE_CPI"    to FredSeriesDef("CPILFESL",        "Core CPI",      "US","Inflation","index",  "monthly"),
    "US_PPI"         to FredSeriesDef("PPIACO",          "美國 PPI",      "US","Inflation","index",  "monthly"),
    "US_FED_RATE"    to FredSeriesDef("FEDFUNDS",        "Fed 利率",      "US","Rates",    "%",      "monthly"),
    "US_10Y"         to FredSeriesDef("DGS10",           "美債 10Y",      "US","Rates",    "%",      "daily"),
    "US_2Y"          to FredSeriesDef("DGS2",            "美債 2Y",       "US","Rates",    "%",      "daily"),
    "US_10Y2Y"       to FredSeriesDef("T10Y2Y",          "10Y-2Y 利差",   "US","Rates",    "%",      "daily"),
    "US_GDP_YOY"     to FredSeriesDef("A191RL1Q225SBEA", "美國 GDP YoY",  "US","Growth",   "%",      "quarterly"),
    "US_UNEMPLOYMENT" to FredSeriesDef("UNRATE",          "美國失業率",     "US","Labor",    "%",      "monthly"),
    "US_NFP"         to FredSeriesDef("PAYEMS",          "非農就業",       "US","Labor",    "千人",   "monthly"),
    "US_RETAIL"      to FredSeriesDef("RSXFS",           "零售銷售",       "US","Growth",   "百萬USD","monthly"),
    "TW_CPI"         to FredSeriesDef("TWCPIALLMINMEISMEI", "台灣 CPI YoY",  "TW","Inflation","%",      "monthly"),
    "TW_UNEMPLOYMENT" to FredSeriesDef("LRUNTTTTTWM156N", "台灣失業率",     "TW","Labor",    "%",      "monthly"),
    "TW_EXPORTS"     to FredSeriesDef("XTEXVA01TWM667S", "台灣出口 YoY",  "TW","Trade",    "%",      "monthly"),
    "JP_CPI"         to FredSeriesDef("JPNCPIALLMINMEI", "日本 CPI YoY",  "JP","Inflation","%",      "monthly"),
    "JP_UNEMPLOYMENT" to FredSeriesDef("LRUNTTTTJPM156N", "日本失業率",     "JP","Labor",    "%",      "monthly"),
    "JP_M2"          to FredSeriesDef("MYAGM2JPM189N",   "日本 M2 YoY",   "JP","Liquidity","%",      "monthly"),
    "JP_POLICY_RATE" to FredSeriesDef("IRSTCB01JPM156N", "日本政策利率",   "JP","Rates",    "%",      "monthly"),
)

@Singleton
class MacroRepository @Inject constructor(
    private val fredApi: FredApi,
    private val indicatorDao: IndicatorDao,
) {
    fun getIndicatorsByCountry(country: String): Flow<List<Indicator>> =
        indicatorDao.getByCountry(country).map { list -> list.map { it.toDomain() } }

    fun getAllIndicators(): Flow<List<Indicator>> =
        indicatorDao.getAll().map { list -> list.map { it.toDomain() } }

    suspend fun fetchAllFred(apiKey: String) {
        val start = LocalDate.now().minusYears(5).format(DateTimeFormatter.ISO_DATE)
        FRED_SERIES.forEach { (key, def) ->
            try {
                val resp = fredApi.getObservations(
                    seriesId = def.seriesId, apiKey = apiKey, start = start
                )
                val clean = resp.observations.filter { it.value != "." && it.value.isNotBlank() }
                if (clean.isEmpty()) return@forEach

                val series = clean.map { SeriesPoint(it.date, it.value.toDouble()) }
                val cur  = series.last().v
                val prev = if (series.size > 1) series[series.size - 2].v else cur
                val chg  = cur - prev

                indicatorDao.upsert(IndicatorEntity(
                    id = key, country = def.country, category = def.category,
                    name = def.name, unit = def.unit, frequency = def.frequency,
                    current = cur, previous = prev, change = chg,
                    trend = if (chg > 0) "up" else if (chg < 0) "down" else "flat",
                    updatedAt = series.last().t,
                    seriesJson = gson.toJson(series),
                    source = "fred",
                    fetchedAt = System.currentTimeMillis()
                ))
                Log.d(TAG, "FRED $key OK: $cur (Persisted to DB)")
            } catch (e: Exception) {
                Log.e(TAG, "FRED $key error: ${e.message}", e)
            }
        }
    }

    suspend fun fetchTwM2(finMindApi: FinMindApi, token: String) {
        val start = LocalDate.now().minusYears(5).format(DateTimeFormatter.ISO_DATE)
        try {
            val resp = finMindApi.getMoneySupply(startDate = start, token = token)
            if (resp.status != 200) {
                Log.e(TAG, "FinMind M2 error: ${resp.msg}")
                return
            }

            val sorted = resp.data.sortedBy { it.date }
            if (sorted.isEmpty()) return

            // M2
            sorted.lastOrNull()?.m2YoY?.let { cur ->
                val prev = if (sorted.size > 1) sorted[sorted.size - 2].m2YoY ?: cur else cur
                indicatorDao.upsert(IndicatorEntity(
                    id = "TW_M2", country = "TW", category = "Liquidity",
                    name = "台灣 M2 YoY", unit = "%", frequency = "monthly",
                    current = cur, previous = prev, change = cur - prev,
                    trend = if (cur > prev) "up" else if (cur < prev) "down" else "flat",
                    updatedAt = sorted.last().date,
                    seriesJson = gson.toJson(sorted.map { SeriesPoint(it.date, it.m2YoY ?: 0.0) }),
                    source = "finmind",
                    fetchedAt = System.currentTimeMillis()
                ))
            }
            // M1B
            sorted.lastOrNull()?.m1bYoY?.let { cur ->
                val prev = if (sorted.size > 1) sorted[sorted.size - 2].m1bYoY ?: cur else cur
                indicatorDao.upsert(IndicatorEntity(
                    id = "TW_M1B", country = "TW", category = "Liquidity",
                    name = "台灣 M1B YoY", unit = "%", frequency = "monthly",
                    current = cur, previous = prev, change = cur - prev,
                    trend = if (cur > prev) "up" else if (cur < prev) "down" else "flat",
                    updatedAt = sorted.last().date,
                    seriesJson = gson.toJson(sorted.map { SeriesPoint(it.date, it.m1bYoY ?: 0.0) }),
                    source = "finmind",
                    fetchedAt = System.currentTimeMillis()
                ))
            }
        } catch (e: Exception) {
            Log.e(TAG, "FinMind M2 error: ${e.message}")
        }
    }
}

@Singleton
class FundamentalsRepository @Inject constructor(
    private val finMindApi: FinMindApi,
    private val fundamentalsDao: FundamentalsDao,
    private val valuationDao: ValuationDao,
    private val quoteDao: QuoteDao,
) {
    fun getFundamentals(ticker: String): Flow<List<Fundamentals>> =
        fundamentalsDao.getByTicker(ticker).map { list -> list.map { it.toDomain() } }

    fun getValuationsByCountry(country: String): Flow<List<Valuation>> =
        valuationDao.getByCountry(country).map { list -> list.map { it.toDomain() } }

    fun getValuation(ticker: String): Flow<Valuation?> =
        valuationDao.getByTicker(ticker).map { it?.toDomain() }

    suspend fun fetchTwFundamentals(stockId: String, name: String, token: String) {
        val start = LocalDate.now().minusYears(3).format(DateTimeFormatter.ISO_DATE)
        try {
            val resp = finMindApi.getFinancialStatements(stockId = stockId, startDate = start, token = token)
            if (resp.status != 200) return

            val groups = resp.data.groupBy { it.date }
            val entities = groups.map { (date, rows) ->
                val map = rows.associate { it.type to it.value }
                FundamentalsEntity(
                    id = "${stockId}_$date", ticker = stockId, name = name, country = "TW",
                    period = date,
                    revenue = map["Revenue"],
                    grossProfit = map["Gross_Profit"],
                    operatingIncome = map["Operating_Income"],
                    netIncome = map["Net_Income"],
                    eps = null, // EPS separately
                    source = "finmind",
                )
            }
            fundamentalsDao.upsertAll(entities)
        } catch (e: Exception) {
            Log.e(TAG, "TW fundamentals $stockId error: ${e.message}")
        }
    }

    suspend fun fetchTwValuation(stockId: String, name: String, token: String) {
        val start = LocalDate.now().minusMonths(1).format(DateTimeFormatter.ISO_DATE)
        try {
            val resp = finMindApi.getPer(stockId = stockId, startDate = start, token = token)
            if (resp.status != 200 || resp.data.isEmpty()) return
            val latest = resp.data.last()
            valuationDao.upsert(ValuationEntity(
                ticker = stockId, name = name, country = "TW",
                date = latest.date, pe = latest.per, pb = latest.pbr,
                dividendYield = latest.dividendYield, source = "finmind",
            ))
        } catch (e: Exception) {
            Log.e(TAG, "TW valuation $stockId error: ${e.message}")
        }
    }
}

// ── Entity → Domain 轉換 ─────────────────────────────────────────
private val seriesType = object : TypeToken<List<SeriesPoint>>() {}.type

fun IndicatorEntity.toDomain() = Indicator(
    id = id, country = country, category = category, name = name,
    unit = unit, frequency = frequency, current = current, previous = previous,
    change = change, trend = trend, updatedAt = updatedAt,
    series = try { gson.fromJson(seriesJson, seriesType) } catch (_: Exception) { emptyList() },
    source = source, error = error,
)

fun FundamentalsEntity.toDomain() = Fundamentals(
    ticker = ticker, name = name, country = country, period = period,
    revenue = revenue, grossProfit = grossProfit, operatingIncome = operatingIncome,
    netIncome = netIncome, eps = eps, revenueYoy = revenueYoy,
    grossMargin = grossMargin, opMargin = opMargin, netMargin = netMargin,
    cfo = cfo, capex = capex, fcf = fcf, source = source,
)

fun ValuationEntity.toDomain() = Valuation(
    ticker = ticker, name = name, country = country, date = date,
    pe = pe, pb = pb, ps = ps, dividendYield = dividendYield,
    roe = roe, roa = roa, debtEquity = debtEquity, source = source,
)

fun QuoteEntity.toDomain() = StockQuote(
    ticker = ticker, name = name, country = country,
    price = price, change = change, pct = pct,
    marketCap = marketCap, updatedAt = updatedAt,
)
