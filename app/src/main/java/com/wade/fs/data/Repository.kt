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

// FRED Series（美國 + FRED 有的台灣/日本部分）
data class FredSeriesDef(
    val seriesId: String, val name: String,
    val country: String, val category: String,
    val unit: String, val frequency: String,
)

val FRED_SERIES = mapOf(
    "US_M2"           to FredSeriesDef("M2SL",            "美國 M2",       "US","Liquidity","十億USD","monthly"),
    "US_FED_RATE"     to FredSeriesDef("FEDFUNDS",        "Fed 利率",      "US","Rates",    "%",      "monthly"),
    "US_10Y"          to FredSeriesDef("DGS10",           "美債 10Y",      "US","Rates",    "%",      "daily"),
    "US_2Y"           to FredSeriesDef("DGS2",            "美債 2Y",       "US","Rates",    "%",      "daily"),
    "US_10Y2Y"        to FredSeriesDef("T10Y2Y",          "10Y-2Y 利差",   "US","Rates",    "%",      "daily"),
    "US_GDP_YOY"      to FredSeriesDef("A191RL1Q225SBEA", "美國 GDP YoY",  "US","Growth",   "%",      "quarterly"),
    "US_PCE"          to FredSeriesDef("PCEPI",           "美國 PCE",      "US","Inflation","index",  "monthly"),
    "TW_CPI"          to FredSeriesDef("TWCPIALLMINMEI", "台灣 CPI",      "TW","Inflation","index",  "monthly"),
    "TW_UNEMPLOYMENT" to FredSeriesDef("LRUNTTTTTWM156N", "台灣失業率",     "TW","Labor",    "%",      "monthly"),
    "TW_EXPORTS"      to FredSeriesDef("VALEXPTWM052N",  "台灣出口",      "TW","Trade",    "百萬USD","monthly"),
    "JP_CPI"          to FredSeriesDef("JPNCPIALLMINMEI", "日本 CPI YoY",  "JP","Inflation","%",      "monthly"),
    "JP_UNEMPLOYMENT" to FredSeriesDef("LRUNTTTTJPM156N", "日本失業率",     "JP","Labor",    "%",      "monthly"),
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

    // ── 1. FRED（美國核心數據）─────────────────────────────────
    suspend fun fetchFred(apiKey: String) {
        val start = LocalDate.now().minusYears(5).format(DateTimeFormatter.ISO_DATE)
        FRED_SERIES.forEach { (key, def) ->
            try {
                val resp = fredApi.getObservations(seriesId = def.seriesId, apiKey = apiKey, start = start)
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
            BlsSeriesId.PPI          to Triple("US_PPI",          "美國 PPI",     "index"),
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

    // ── 3. CBC 台灣中央銀行（無需 key）────────────────────────
    suspend fun fetchCbc() {
        // 3a. M2 / M1B 月資料
        try {
            val resp = cbcApi.getData(CbcSeriesCode.MONEY_SUPPLY_MONTHLY)
            // CBC DataSet 包含多個 series，欄位名稱在 Structure 裡
            // EF15M01 的 OBS_VALUE 是以 | 分隔的多個值：M1A|M1B|M2
            val m2Pts = mutableListOf<SeriesPoint>()
            val m1bPts = mutableListOf<SeriesPoint>()
            resp.dataSet.forEach { row ->
                val parts = row.obsValue.split("|")
                val t = row.timePeriod  // "2026-05"
                val date = "$t-01"
                parts.getOrNull(1)?.toDoubleOrNull()?.let { m1bPts.add(SeriesPoint(date, it)) }
                parts.getOrNull(2)?.toDoubleOrNull()?.let { m2Pts.add(SeriesPoint(date, it)) }
            }
            upsertIndicator(indicatorDao, "TW_M2",  "TW","Liquidity","台灣 M2",  "億元","monthly", m2Pts.sortedBy{it.t},  "cbc.gov.tw")
            upsertIndicator(indicatorDao, "TW_M1B", "TW","Liquidity","台灣 M1B", "億元","monthly", m1bPts.sortedBy{it.t}, "cbc.gov.tw")
            Log.d(TAG, "CBC M2 OK (${m2Pts.size} pts)")
        } catch (e: Exception) { Log.e(TAG, "CBC M2: ${e.message}") }

        // 3b. 重貼現率（政策利率）
        try {
            val resp = cbcApi.getData(CbcSeriesCode.RATES_MONTHLY)
            // EF05M01 OBS_VALUE 含多個利率，第一個為重貼現率
            val pts = resp.dataSet.mapNotNull { row ->
                val v = row.obsValue.split("|").firstOrNull()?.toDoubleOrNull() ?: return@mapNotNull null
                SeriesPoint("${row.timePeriod}-01", v)
            }.sortedBy { it.t }
            upsertIndicator(indicatorDao, "TW_POLICY_RATE","TW","Rates","台灣重貼現率","%","monthly", pts, "cbc.gov.tw")
            Log.d(TAG, "CBC Policy Rate OK")
        } catch (e: Exception) { Log.e(TAG, "CBC Rate: ${e.message}") }

        // 3c. 台幣匯率（月）
        try {
            val resp = cbcApi.getData(CbcSeriesCode.FX_MONTHLY)
            val pts = resp.dataSet.mapNotNull { row ->
                val v = row.obsValue.split("|").firstOrNull()?.toDoubleOrNull() ?: return@mapNotNull null
                SeriesPoint("${row.timePeriod}-01", v)
            }.sortedBy { it.t }
            upsertIndicator(indicatorDao, "TW_USD_TWD","TW","FX","美元/台幣","TWD","monthly", pts, "cbc.gov.tw")
            Log.d(TAG, "CBC FX OK")
        } catch (e: Exception) { Log.e(TAG, "CBC FX: ${e.message}") }
    }

    // ── 4. 經濟部 / 政府開放平台（無需 key）──────────────────
    suspend fun fetchMoea() {
        // 工業生產指數
        try {
            val resp = moeaApi.getIndustrialProduction()
            val pts = resp.result?.records?.mapNotNull { row ->
                val v = row.yoy.toDoubleOrNull() ?: return@mapNotNull null
                // period like "2026M04" → "2026-04-01"
                val t = row.period.replace("M", "-") + "-01"
                SeriesPoint(t, v)
            }?.sortedBy { it.t } ?: emptyList()
            upsertIndicator(indicatorDao, "TW_INDUSTRIAL_YOY","TW","Growth","工業生產 YoY","%","monthly", pts, "data.gov.tw")
            Log.d(TAG, "MOEA Industrial OK (${pts.size} pts)")
        } catch (e: Exception) { Log.e(TAG, "MOEA Industrial: ${e.message}") }

        // 外銷訂單
        try {
            val resp = moeaApi.getExportOrders()
            val pts = resp.result?.records?.mapNotNull { row ->
                val v = row.yoy.toDoubleOrNull() ?: return@mapNotNull null
                val t = row.period.replace("M", "-") + "-01"
                SeriesPoint(t, v)
            }?.sortedBy { it.t } ?: emptyList()
            upsertIndicator(indicatorDao, "TW_EXPORT_ORDERS_YOY","TW","Trade","外銷訂單 YoY","%","monthly", pts, "data.gov.tw")
            Log.d(TAG, "MOEA ExportOrders OK")
        } catch (e: Exception) { Log.e(TAG, "MOEA ExportOrders: ${e.message}") }

        // 進出口統計
        try {
            val resp = customsApi.getTradeStats()
            val exportPts = resp.result?.records?.mapNotNull { row ->
                val v = row.exportsYoy.toDoubleOrNull() ?: return@mapNotNull null
                SeriesPoint(row.yearMonth + "-01", v)
            }?.sortedBy { it.t } ?: emptyList()
            upsertIndicator(indicatorDao, "TW_EXPORTS_YOY","TW","Trade","台灣出口 YoY","%","monthly", exportPts, "customs.gov.tw")

            val importPts = resp.result?.records?.mapNotNull { row ->
                val v = row.importsYoy.toDoubleOrNull() ?: return@mapNotNull null
                SeriesPoint(row.yearMonth + "-01", v)
            }?.sortedBy { it.t } ?: emptyList()
            upsertIndicator(indicatorDao, "TW_IMPORTS_YOY","TW","Trade","台灣進口 YoY","%","monthly", importPts, "customs.gov.tw")
            Log.d(TAG, "Customs Trade OK")
        } catch (e: Exception) { Log.e(TAG, "Customs: ${e.message}") }
    }

    // ── 5. 國發會景氣指標（無需 key）──────────────────────────
    suspend fun fetchNdc() {
        try {
            val resp = ndcApi.getBusinessCycleSignal()
            val pts = resp.data.mapNotNull { row ->
                val v = row.score?.toDouble() ?: return@mapNotNull null
                SeriesPoint(row.yearMonth + "-01", v)
            }.sortedBy { it.t }
            upsertIndicator(indicatorDao, "TW_CYCLE_SCORE","TW","Growth","景氣對策信號分數","分","monthly", pts, "ndc.gov.tw")
            Log.d(TAG, "NDC Cycle Score OK")
        } catch (e: Exception) { Log.e(TAG, "NDC: ${e.message}") }

        try {
            val resp = ndcApi.getLeadingIndicator()
            val pts = resp.data.mapNotNull { row ->
                val v = row.value ?: return@mapNotNull null
                SeriesPoint(row.yearMonth + "-01", v)
            }.sortedBy { it.t }
            upsertIndicator(indicatorDao, "TW_LEADING","TW","Growth","景氣領先指標","index","monthly", pts, "ndc.gov.tw")
            Log.d(TAG, "NDC Leading OK")
        } catch (e: Exception) { Log.e(TAG, "NDC Leading: ${e.message}") }
    }

    // ── 6. FinMind 台灣 CPI / PMI（需 token）─────────────────
    suspend fun fetchFinMindMacro(finMindApi: FinMindApi, token: String) {
        val start = LocalDate.now().minusYears(5).format(DateTimeFormatter.ISO_DATE)
        try {
            val resp = finMindApi.getMoneySupply(startDate = start, token = token)
            if (resp.status == 200) {
                // M2 YoY
                resp.data.filter { it.type == "M2" }
                    .mapNotNull { r -> r.annualGrowthRate?.let { SeriesPoint(r.date, it) } }
                    .sortedBy { it.t }
                    .let { pts ->
                        if (pts.isNotEmpty()) upsertIndicator(indicatorDao, "TW_M2_YOY", "TW", "Liquidity", "台灣 M2 YoY", "%", "monthly", pts, "finmind")
                    }
                // M1B YoY
                resp.data.filter { it.type == "M1B" }
                    .mapNotNull { r -> r.annualGrowthRate?.let { SeriesPoint(r.date, it) } }
                    .sortedBy { it.t }
                    .let { pts ->
                        if (pts.isNotEmpty()) upsertIndicator(indicatorDao, "TW_M1B_YOY", "TW", "Liquidity", "台灣 M1B YoY", "%", "monthly", pts, "finmind")
                    }
                Log.d(TAG, "FinMind M2/M1B OK")
            }
        } catch (e: Exception) { Log.e(TAG, "FinMind M2: ${e.message}") }

        // Taiwan PMI
        try {
            val resp = finMindApi.getManufacturingPmi(startDate = start, token = token)
            if (resp.status == 200) {
                val pts = resp.data.mapNotNull { r -> r.pmi?.let { SeriesPoint(r.date, it) } }.sortedBy { it.t }
                if (pts.isNotEmpty()) upsertIndicator(indicatorDao, "TW_PMI", "TW", "Growth", "台灣製造業 PMI", "pts", "monthly", pts, "finmind")
                Log.d(TAG, "FinMind PMI OK")
            }
        } catch (e: Exception) { Log.e(TAG, "FinMind PMI: ${e.message}") }
    }

    // ── 7. BOJ 日本央行（無需 key）─────────────────────────────
    suspend fun fetchBoj() {
        val bojMap = mapOf(
            BojSeries.M2          to Triple("JP_M2",          "日本 M2",      "Liquidity"),
            BojSeries.POLICY_RATE to Triple("JP_POLICY_RATE", "日本政策利率", "Rates"),
            BojSeries.LONG_TERM_RATE to Triple("JP_10Y",      "日本 10Y JGB","Rates"),
        )
        bojMap.forEach { (seriesCode, meta) ->
            val (key, name, category) = meta
            try {
                val resp = bojApi.getSeries(statsDataId = seriesCode, startTime = "2020-01")
                val pts = resp.data.firstOrNull()?.values
                    ?.filter { it.value != "ND" && it.value.isNotBlank() }
                    ?.mapNotNull { row ->
                        val v = row.value.toDoubleOrNull() ?: return@mapNotNull null
                        SeriesPoint(row.time + "-01", v)
                    }
                    ?.sortedBy { it.t } ?: emptyList()
                upsertIndicator(indicatorDao, key, "JP", category, name, "%", "monthly", pts, "boj.or.jp")
                Log.d(TAG, "BOJ $key OK (${pts.size} pts)")
            } catch (e: Exception) { Log.e(TAG, "BOJ $key: ${e.message}") }
        }
    }

    // ── 8. TWSE 台灣證交所（TAIEX 指數）───────────────────────
    suspend fun fetchTaiex() {
        // 嘗試抓取最近 5 天的資料（避開週末）
        for (i in 0 until 5) {
            val date = LocalDate.now().minusDays(i.toLong()).format(DateTimeFormatter.ofPattern("yyyyMMdd"))
            try {
                val resp = twseApi.getIndex(date = date)
                if (resp.stat == "OK") {
                    val targetKey = if (resp.data9 != null) "data9" else "data1"
                    val rows = if (resp.data9 != null) resp.data9 else resp.data1
                    rows?.forEach { row ->
                        if (row.size >= 2 && row[0].contains("發行量加權股價指數")) {
                            val price = row[1].replace(",", "").toDoubleOrNull() ?: return@forEach
                            val dateStr = "${date.substring(0, 4)}-${date.substring(4, 6)}-${date.substring(6, 8)}"
                            upsertIndicator(indicatorDao, "TW_TAIEX", "TW", "Market", "TAIEX 加權指數", "pts", "daily", listOf(SeriesPoint(dateStr, price)), "twse.com.tw")
                            Log.d(TAG, "TAIEX OK: $price")
                            return // 抓到最新的一筆就結束
                        }
                    }
                }
            } catch (e: Exception) { Log.e(TAG, "TWSE TAIEX: ${e.message}") }
        }
    }
}

// ─────────────────────────────────────────────────────────────────
// FundamentalsRepository（不變，略去）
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
