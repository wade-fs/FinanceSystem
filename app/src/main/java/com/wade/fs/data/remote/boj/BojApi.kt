// data/remote/boj/BojApi.kt
// 日本銀行（BOJ）統計 API — 無需 key
// 文件：https://www.stat-search.boj.or.jp/info/api/index.html
// 格式：https://www.stat-search.boj.or.jp/ssi/mtshtml/st01_m_1.html
// API endpoint: https://www.stat-search.boj.or.jp/ssi/mtshtml/{series}.html
// 或 JSON: https://api.stat-search.boj.or.jp/ssi/odp/stat/data?statsDataId={id}
package com.wade.fs.data.remote.boj

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Query

// BOJ 統計 API 回傳格式
data class BojValue(
    @SerializedName("time")  val time: String = "",    // "2026-04"
    @SerializedName("value") val value: String = "",   // "2.3" 或 "ND"（無資料）
)

data class BojSeriesData(
    @SerializedName("seriesCode") val seriesCode: String = "",
    @SerializedName("name")       val name: String = "",
    @SerializedName("values")     val values: List<BojValue> = emptyList(),
)

data class BojResponse(
    @SerializedName("data") val data: List<BojSeriesData> = emptyList(),
)

// ── BOJ 重要 series code ────────────────────────────────────────
// BS01'MAMDMMA0101 = M2（月）
// IR01'MADR0100    = 無擔保隔夜拆款利率（政策利率 proxy）
// CG02'MADR0200    = 長期利率（10Y JGB）
// PR01'MAPR2101    = CPI 總指數（月）

object BojSeries {
    const val M2                = "BS01'MAMDMMA0101"
    const val POLICY_RATE       = "IR01'MADR0100"
    const val LONG_TERM_RATE    = "CG02'MADR0200"   // 10Y JGB
}

interface BojApi {
    // BOJ Time-Series Data Search API
    // https://api.stat-search.boj.or.jp/ssi/odp/stat/data
    @GET("ssi/odp/stat/data")
    suspend fun getSeries(
        @Query("statsDataId") statsDataId: String,
        @Query("startTime")   startTime: String = "2020-01",
        @Query("lang")        lang: String = "JP",
    ): BojResponse
}
