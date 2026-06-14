// data/remote/boj/BojApi.kt
// 日本銀行（BOJ）統計 API — 2026 新版
// Base URL: https://www.stat-search.boj.or.jp/
package com.wade.fs.data.remote.boj

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Query

// BOJ 2026 JSON 格式
data class BojValue(
    @SerializedName("date")  val date: String = "",    // "202604"
    @SerializedName("value") val value: String = "",   // "2.3"
)

data class BojResponse(
    @SerializedName("format") val format: String = "",
    @SerializedName("data")   val data: List<BojValue> = emptyList(),
)

// ── BOJ 重要 series code ────────────────────────────────────────
// DB: FM08 (FX), PR01 (Prices), BS01 (Money Supply), IR01 (Interest Rates)
// M2: db=BS01, code=MAMDMMA0101
// Policy Rate: db=IR01, code=MADR0100
// 10Y JGB: db=CG02, code=MADR0200

object BojSeries {
    const val M2_DB             = "BS01"
    const val M2_CODE           = "MAMDMMA0101"
    const val RATE_DB           = "IR01"
    const val RATE_CODE         = "MADR0100"
    const val JGB_DB            = "CG02"
    const val JGB_CODE          = "MADR0200"
}

interface BojApi {
    // https://www.stat-search.boj.or.jp/api/v1/getDataCode
    @GET("api/v1/getDataCode")
    suspend fun getSeries(
        @Query("db")        db: String,
        @Query("code")      code: String,
        @Query("format")    format: String = "json",
        @Query("lang")      lang: String = "en",
        @Query("startDate") startDate: String = "202001", // YYYYMM format
    ): BojResponse
}
