// data/remote/bls/BlsApi.kt
// 美國勞工統計局（BLS）公開 API — v1 無需 key（每日 25 次），v2 需 key
// 文件：https://www.bls.gov/developers/api_faqs.htm
// 美國 BEA（Bureau of Economic Analysis）GDP API — 需 key（免費申請）
// 文件：https://apps.bea.gov/API/signup/
package com.wade.fs.data.remote.bls

import com.google.gson.annotations.SerializedName
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

// ── BLS 回應格式 ────────────────────────────────────────────────
data class BlsSeriesData(
    @SerializedName("year")       val year: String = "",
    @SerializedName("period")     val period: String = "",    // "M04" = 4月
    @SerializedName("periodName") val periodName: String = "",
    @SerializedName("value")      val value: String = "",
)

data class BlsSeries(
    @SerializedName("seriesID") val seriesId: String = "",
    @SerializedName("data")     val data: List<BlsSeriesData> = emptyList(),
)

data class BlsResults(
    @SerializedName("Results") val results: BlsResultsBody? = null,
)

data class BlsResultsBody(
    @SerializedName("series") val series: List<BlsSeries> = emptyList(),
)

// BLS v1 POST body（不需要 key）
data class BlsRequest(
    @SerializedName("seriesid")  val seriesId: List<String>,
    @SerializedName("startyear") val startYear: String,
    @SerializedName("endyear")   val endYear: String,
)

// ── BLS Series ID 說明 ─────────────────────────────────────────
// CES0000000001 = 非農就業人數（Payrolls）
// LNS14000000   = 失業率（Unemployment Rate）
// CUUR0000SA0   = CPI All Items（城市）
// CUUR0000SA0L1E = Core CPI（剔除食物能源）
// PCU00000000   = PPI

object BlsSeriesId {
    const val NFP          = "CES0000000001"   // 非農就業
    const val UNEMPLOYMENT = "LNS14000000"     // 失業率
    const val CPI          = "CUUR0000SA0"     // CPI
    const val CORE_CPI     = "CUUR0000SA0L1E"  // Core CPI
    const val PPI          = "PCU00000000"     // PPI
}

interface BlsApi {
    @POST("timeseries/data/")
    suspend fun getTimeSeries(
        @Body request: BlsRequest,
    ): BlsResults
}

// ── BEA GDP API ────────────────────────────────────────────────
data class BeaData(
    @SerializedName("TimePeriod") val timePeriod: String = "",   // "2026Q1"
    @SerializedName("DataValue")  val dataValue: String = "",
    @SerializedName("UNIT_MULT")  val unitMult: String = "",
)

data class BeaResults(
    @SerializedName("Data") val data: List<BeaData> = emptyList(),
)

data class BeaResponse(
    @SerializedName("BEAAPI") val beaApi: BeaApiBody? = null,
)

data class BeaApiBody(
    @SerializedName("Results") val results: BeaResults? = null,
)

interface BeaApi {
    // 免費 key 申請：https://apps.bea.gov/API/signup/
    @GET("data")
    suspend fun getGdp(
        @Query("UserID")       userId: String,
        @Query("method")       method: String = "GetData",
        @Query("datasetname")  datasetName: String = "NIPA",
        @Query("TableName")    tableName: String = "T10101",  // GDP
        @Query("Frequency")    frequency: String = "Q",
        @Query("Year")         year: String = "X",            // X = 全部年份
        @Query("ResultFormat") resultFormat: String = "JSON",
    ): BeaResponse
}
