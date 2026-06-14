// data/Repository.kt
package com.wade.fs.data

import android.util.Log
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.wade.fs.data.local.dao.*
import com.wade.fs.data.local.entities.*
import com.wade.fs.data.remote.bls.BlsApi
import com.wade.fs.data.remote.bls.BlsRequest
import com.wade.fs.data.remote.bls.BlsSeriesId
import com.wade.fs.data.remote.boj.BojApi
import com.wade.fs.data.remote.boj.BojSeries
import com.wade.fs.data.remote.cbc.CbcApi
import com.wade.fs.data.remote.cbc.CbcSeriesCode
import com.wade.fs.data.remote.finmind.FinMindApi
import com.wade.fs.data.remote.fred.FredApi
import com.wade.fs.data.remote.moea.CustomsApi
import com.wade.fs.data.remote.moea.MoeaApi
import com.wade.fs.data.remote.ndc.NdcApi
import com.wade.fs.data.remote.twse.TwseApi
import com.wade.fs.domain.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "Repository"
private val gson = Gson()
private val seriesType = object : TypeToken<List<SeriesPoint>>() {}.type

// FRED Series
data class FredSeriesDef(
    val seriesId: String, val name: String,
    val country: String, val category: String,
    val unit: String, val frequency: String,
    val units: String? = null,
)

val FRED_SERIES = mapOf(
    "US_M2"           to FredSeriesDef("M2SL",            "美國 M2",       "US","Liquidity","十億USD","monthly"),
    "US_M1B"          to FredSeriesDef("M1SL",            "美國 M1",       "US","Liquidity","十億USD","monthly"),
    "US_FED_RATE"     to FredSeriesDef("FEDFUNDS",        "Fed 利率",      "US","Rates",    "%",      "monthly"),
    "US_10Y"          to FredSeriesDef("DGS10",           "美債 10Y",      "US","Rates",    "%",      "daily"),
    "US_2Y"           to FredSeriesDef("DGS2",            "美債 2Y",       "US","Rates",    "%",      "daily"),
    "US_10Y2Y"        to FredSeriesDef("T10Y2Y",          "10Y-2Y 利差",   "US","Rates",    "%",      "daily"),
    "US_GDP_YOY"      to FredSeriesDef("A191RL1Q225SBEA", "美國 GDP YoY",  "US","Growth",   "%",      "quarterly"),
    "US_PCE"          to FredSeriesDef("PCEPI",           "美國 PCE",      "US","Inflation","index",  "monthly", "pc1"),
    "US_PPI"          to FredSeriesDef("PPIACO",          "美國 PPI",      "US","Inflation","index",  "monthly", "pc1"),
    
    // 日本數據
    "JP_M2"           to FredSeriesDef("MYAGM2JPM189S",   "日本 M2 YoY",   "JP","Liquidity","%",      "monthly", "pc1"),
    "JP_M1B"          to FredSeriesDef("JPNMANMM101GYSAM", "日本 M1 YoY",   "JP","Liquidity","%",      "monthly"),
    "JP_POLICY_RATE"  to FredSeriesDef("INTDSRJPM193N",   "日本基準利率",   "JP","Rates",    "%",      "monthly"),
    "JP_10Y"          to FredSeriesDef("IRSTCB01JPM156N", "日本 10Y JGB",  "JP","Rates",    "%",      "monthly"),
    "JP_CPI"          to FredSeriesDef("CPALTT01JPM659N", "日本 CPI YoY",  "JP","Inflation","%",      "monthly"),
    "JP_CORE_CPI"     to FredSeriesDef("JPNCPIALLMINMEI", "日本核心 CPI",   "JP","Inflation","%",      "monthly", "pc1"),
    "JP_PPI"          to FredSeriesDef("JPNPPDMMINMEI",   "日本 PPI YoY",  "JP","Inflation","%",      "monthly", "pc1"),
    "JP_UNEMPLOYMENT" to FredSeriesDef("LRUNTTTTJPM156N", "日本失業率",     "JP","Labor",    "%",      "monthly"),
    "JP_NIKKEI"       to FredSeriesDef("NIKKEI225",       "日經 225 指數",  "JP","Market",   "pts",    "daily"),
)

// ── Helper ───────────────────────────────────────────────────────
private suspend fun upsertIndicator(
    dao: IndicatorDao, key: String, country: String, category: String,
    name: String, unit: String, frequency: String,
    series: List<SeriesPoint>, source: String,
) {
    if (series.isEmpty()) return
    val cur  = series.last().v
    val prev = if (series.size > 1) series[series.size - 2].v else cur
    val chg  = cur - prev
    dao.upsert(IndicatorEntity(
        id = key, country = country, category = category, name = name,
        unit = unit, frequency = frequency,
        current = cur, previous = prev, change = chg,
        trend = if (chg > 0) "up" else if (chg < 0) "down" else "flat",
        updatedAt = series.last().t,
        seriesJson = gson.toJson(series),
        source = source,
        fetchedAt = System.currentTimeMillis(),
    ))
}

// ─────────────────────────────────────────────────────────────────
// MacroRepository
// ─────────────────────────────────────────────────────────────────
@Singleton
class MacroRepository @Inject constructor(
    private val fredApi:    FredApi,
    private val cbcApi:     CbcApi,
    private val ndcApi:     NdcApi,
    private val moeaApi:    MoeaApi,
    private val customsApi: CustomsApi,
    private val finMindApi: FinMindApi,
    private val blsApi:     BlsApi,
    private val bojApi:     BojApi,
    private val twseApi:    TwseApi,
    private val indicatorDao: IndicatorDao,
) {
    fun getIndicatorsByCountry(country: String): Flow<List<Indicator>> =
        indicatorDao.getByCountry(country).map { it.map { e -> e.toDomain() } }

    fun getAllIndicators(): Flow<List<Indicator>> =
        indicatorDao.getAll().map { it.map { e -> e.toDomain() } }

    // ── 1. FRED（核心數據）────────────────────────────────────
    suspend fun fetchFred(apiKey: String) {
        val start = LocalDate.now().minusYears(5).format(DateTimeFormatter.ISO_DATE)
        FRED_SERIES.forEach { (key, def) ->
            try {
                val resp = fredApi.getObservations(seriesId = def.seriesId, apiKey = apiKey, start = start, units = def.units)
                val clean = resp.observations
                    .filter { it.value != "." && it.value.isNotBlank() }
                    .map { SeriesPoint(it.date, it.value.toDouble()) }
                upsertIndicator(indicatorDao, key, def.country, def.category, def.name, def.unit, def.frequency, clean, "fred")
                Log.d(TAG, "FRED $key OK")
            } catch (e: Exception) { Log.e(TAG, "FRED $key: ${e.message}") }
        }
    }

    // ── 2. BLS（美國 CPI / 失業率 / NFP）── 無需 key ──────────
    suspend fun fetchBls() {
        val year = LocalDate.now().year.toString()
        val startYear = (LocalDate.now().year - 5).toString()
        val seriesMap = mapOf(
            BlsSeriesId.UNEMPLOYMENT to Triple("US_UNEMPLOYMENT", "美國失業率",   "%"),
            BlsSeriesId.CPI          to Triple("US_CPI",          "美國 CPI",     "index"),
            BlsSeriesId.CORE_CPI     to Triple("US_CORE_CPI",     "Core CPI",    "index"),
            BlsSeriesId.NFP          to Triple("US_NFP",          "非農就業",     "千人"),
        )
        try {
            val resp = blsApi.getTimeSeries(BlsRequest(seriesMap.keys.toList(), startYear, year))
            resp.results?.series?.forEach { series ->
                val (key, name, unit) = seriesMap[series.seriesId] ?: return@forEach
                val pts = series.data
                    .filter { it.period.startsWith("M") && it.period != "M13" }
                    .mapNotNull { row ->
                        val month = row.period.removePrefix("M").toIntOrNull() ?: return@mapNotNull null
                        val t = "${row.year}-%02d-01".format(month)
                        val v = row.value.toDoubleOrNull() ?: return@mapNotNull null
                        SeriesPoint(t, v)
                    }
                    .sortedBy { it.t }
                upsertIndicator(indicatorDao, key, "US", "Inflation", name, unit, "monthly", pts, "bls.gov")
                Log.d(TAG, "BLS $key OK (${pts.size} pts)")
            }
        } catch (e: Exception) { Log.e(TAG, "BLS error: ${e.message}") }
    }

    // ── 3. CBC 台灣中央銀行 ─────────────────────────────────────────
    suspend fun fetchCbc() {
        // 3a. M2 / M1B (YoY)
        try {
            val resp = cbcApi.getData("EF01M01")
            val m2Pts = mutableListOf<SeriesPoint>()
            val m1bPts = mutableListOf<SeriesPoint>()
            resp.data?.dataSets?.forEach { row ->
                val t = row.getOrNull(0)?.replace("M", "-")?.let { "$it-01" } ?: return@forEach
                // 索引實測: 14: M1B YoY, 18: M2 YoY
                row.getOrNull(14)?.toDoubleOrNull()?.let { m1bPts.add(SeriesPoint(t, it)) }
                row.getOrNull(18)?.toDoubleOrNull()?.let { m2Pts.add(SeriesPoint(t, it)) }
            }
            upsertIndicator(indicatorDao, "TW_M2",  "TW","Liquidity","台灣 M2 YoY", "%","monthly", m2Pts.sortedBy{it.t},  "cbc.gov.tw")
            upsertIndicator(indicatorDao, "TW_M1B", "TW","Liquidity","台灣 M1B YoY","%","monthly", m1bPts.sortedBy{it.t}, "cbc.gov.tw")
            Log.d(TAG, "CBC M2/M1B OK")
        } catch (e: Exception) { Log.e(TAG, "CBC M2: ${e.message}") }

        // 3b. 匯率 (BP01M01)
        try {
            val fxResp = cbcApi.getData(CbcSeriesCode.FX_MONTHLY)
            val fxPts = fxResp.data?.dataSets?.mapNotNull { row ->
                val t = row.getOrNull(0)?.replace("M", "-")?.let { "$it-01" } ?: return@mapNotNull null
                val v = row.getOrNull(1)?.toDoubleOrNull() ?: return@mapNotNull null
                SeriesPoint(t, v)
            }?.sortedBy { it.t } ?: emptyList()
            upsertIndicator(indicatorDao, "TW_USD_TWD","TW","FX","美元/台幣","TWD","monthly", fxPts, "cbc.gov.tw")
            Log.d(TAG, "CBC FX OK")
        } catch (e: Exception) { Log.e(TAG, "CBC FX: ${e.message}") }

        // 3c. 重要經濟指標 (CPI YoY)
        try {
            val resp = cbcApi.getData(CbcSeriesCode.KEY_INDICATORS_MONTHLY)
            val cpiPts = mutableListOf<SeriesPoint>()
            resp.data?.dataSets?.forEach { row ->
                val t = row.getOrNull(0)?.replace("M", "-")?.let { "$it-01" } ?: return@forEach
                // 索引實測: 6: CPI YoY
                row.getOrNull(6)?.toDoubleOrNull()?.let { cpiPts.add(SeriesPoint(t, it)) }
            }
            upsertIndicator(indicatorDao, "TW_CPI", "TW", "Inflation", "台灣 CPI YoY", "%", "monthly", cpiPts.sortedBy{it.t}, "cbc.gov.tw")
            Log.d(TAG, "CBC CPI OK")
        } catch (e: Exception) { Log.e(TAG, "CBC Macro: ${e.message}") }

        // 3d. 利率 (EF05M01 - 以拆款利率暫代或尋找精確項)
        try {
            val rateResp = cbcApi.getData(CbcSeriesCode.RATES_MONTHLY)
            val ratePts = rateResp.data?.dataSets?.mapNotNull { row ->
                val t = row.getOrNull(0)?.replace("M", "-")?.let { "$it-01" } ?: return@mapNotNull null
                val v = row.getOrNull(10)?.toDoubleOrNull() ?: return@mapNotNull null
                SeriesPoint(t, v)
            }?.sortedBy { it.t } ?: emptyList()
            upsertIndicator(indicatorDao, "TW_POLICY_RATE","TW","Rates","台灣利率","%","monthly", ratePts, "cbc.gov.tw")
            Log.d(TAG, "CBC Rate OK")
        } catch (e: Exception) { Log.e(TAG, "CBC Rate: ${e.message}") }

        // 3e. GDP (年度指標)
        try {
            val resp = cbcApi.getData(CbcSeriesCode.KEY_INDICATORS_ANNUAL)
            val gdpPts = resp.data?.dataSets?.mapNotNull { row ->
                val t = row.getOrNull(0)?.let { "$it-01-01" } ?: return@mapNotNull null
                val v = row.getOrNull(6)?.toDoubleOrNull() ?: return@mapNotNull null
                SeriesPoint(t, v)
            }?.sortedBy { it.t } ?: emptyList()
            upsertIndicator(indicatorDao, "TW_GDP_YOY", "TW", "Growth", "台灣 GDP 成長率", "%", "annual", gdpPts, "cbc.gov.tw")
            Log.d(TAG, "CBC GDP OK")
        } catch (e: Exception) { Log.e(TAG, "CBC GDP: ${e.message}") }
    }

    // ── 4. 經濟部 / 政府開放平台 (暫時停用，改用 CBC) ──────────────────
    suspend fun fetchMoea() {}
    suspend fun fetchNdc() {}

    // ── 6. FinMind 台灣 PMI & 核心指標 ─────────────────────
    suspend fun fetchFinMindMacro(finMindApi: FinMindApi, token: String) {
        val start = LocalDate.now().minusYears(5).format(DateTimeFormatter.ISO_DATE)
        val apiToken = token.ifBlank { null }
        
        // Taiwan PMI (Dataset: TaiwanBusinessIndicator)
        try {
            val resp = finMindApi.getEconomicIndicator(dataset = "TaiwanBusinessIndicator", dataId = "PMI", startDate = start, token = apiToken)
            if (resp.status == 200) {
                val pts = resp.data.mapNotNull { r -> r.value?.let { SeriesPoint(r.date, it) } }.sortedBy { it.t }
                if (pts.isNotEmpty()) upsertIndicator(indicatorDao, "TW_PMI", "TW", "Growth", "台灣製造業 PMI", "pts", "monthly", pts, "finmind")
                Log.d(TAG, "FinMind PMI OK")
            }
        } catch (e: Exception) { Log.e(TAG, "FinMind PMI: ${e.message}") }

        // Taiwan Core CPI
        try {
            val resp = finMindApi.getEconomicIndicator(dataset = "TaiwanConsumerPriceIndex", dataId = "CoreCPI", startDate = start, token = apiToken)
            if (resp.status == 200) {
                val pts = resp.data.mapNotNull { r -> r.value?.let { SeriesPoint(r.date, it) } }.sortedBy { it.t }
                if (pts.isNotEmpty()) upsertIndicator(indicatorDao, "TW_CORE_CPI", "TW", "Inflation", "台灣核心 CPI", "%", "monthly", pts, "finmind")
                Log.d(TAG, "FinMind Core CPI OK")
            }
        } catch (e: Exception) { Log.e(TAG, "FinMind Core CPI: ${e.message}") }

        // Taiwan PPI
        try {
            val resp = finMindApi.getEconomicIndicator(dataset = "TaiwanProducerPriceIndex", dataId = "PPI", startDate = start, token = apiToken)
            if (resp.status == 200) {
                val pts = resp.data.mapNotNull { r -> r.value?.let { SeriesPoint(r.date, it) } }.sortedBy { it.t }
                if (pts.isNotEmpty()) upsertIndicator(indicatorDao, "TW_PPI", "TW", "Inflation", "台灣 PPI", "%", "monthly", pts, "finmind")
                Log.d(TAG, "FinMind PPI OK")
            }
        } catch (e: Exception) { Log.e(TAG, "FinMind PPI: ${e.message}") }
    }

    suspend fun fetchBoj() {}

    // ── 8. TWSE 台灣證交所 ──────────────────────────────────────────
    suspend fun fetchTaiex() {
        for (i in 0 until 5) {
            val date = LocalDate.now().minusDays(i.toLong()).format(DateTimeFormatter.ofPattern("yyyyMMdd"))
            try {
                val resp = twseApi.getIndex(date = date)
                if (resp.stat == "OK") {
                    val rows = if (resp.data9 != null) resp.data9 else resp.data1
                    rows?.forEach { row ->
                        if (row.size >= 2 && row[0].contains("發行量加權股價指數")) {
                            val price = row[1].replace(",", "").toDoubleOrNull() ?: return@forEach
                            val dateStr = "${date.substring(0, 4)}-${date.substring(4, 6)}-${date.substring(6, 8)}"
                            upsertIndicator(indicatorDao, "TW_TAIEX", "TW", "Market", "TAIEX 加權指數", "pts", "daily", listOf(SeriesPoint(dateStr, price)), "twse.com.tw")
                            Log.d(TAG, "TAIEX OK: $price")
                            return
                        }
                    }
                }
            } catch (e: Exception) { Log.e(TAG, "TWSE TAIEX: ${e.message}") }
        }
    }

    private suspend fun fetchMarketValuation() {}
}

// ─────────────────────────────────────────────────────────────────
// FundamentalsRepository
// ─────────────────────────────────────────────────────────────────
@Singleton
class FundamentalsRepository @Inject constructor(
    private val finMindApi:     FinMindApi,
    private val fundamentalsDao: FundamentalsDao,
    private val valuationDao:    ValuationDao,
    private val quoteDao:        QuoteDao,
) {
    fun getFundamentals(ticker: String): Flow<List<Fundamentals>> =
        fundamentalsDao.getByTicker(ticker).map { it.map { e -> e.toDomain() } }

    fun getValuationsByCountry(country: String): Flow<List<Valuation>> =
        valuationDao.getByCountry(country).map { it.map { e -> e.toDomain() } }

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
                    source = "finmind",
                )
            }
            fundamentalsDao.upsertAll(entities)
        } catch (e: Exception) { Log.e(TAG, "TW fundamentals $stockId: ${e.message}") }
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
        } catch (e: Exception) { Log.e(TAG, "TW valuation $stockId: ${e.message}") }
    }
}

// ── Entity → Domain ─────────────────────────────────────────────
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
