// data/remote/moea/MoeaApi.kt
// 經濟部統計處 — 透過政府資料開放平台 data.gov.tw
// 工業生產指數、外銷訂單 — 每月更新，無需 key
// 進出口統計 — 財政部關務署
package com.wade.fs.data.remote.moea

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Query

// ── 政府資料開放平台通用格式 ────────────────────────────────────
data class GovApiResult<T>(
    @SerializedName("result") val result: GovApiResultBody<T>? = null,
)

data class GovApiResultBody<T>(
    @SerializedName("records") val records: List<T> = emptyList(),
    @SerializedName("total")   val total: Int = 0,
)

// 工業生產指數
data class IndustrialProductionRow(
    @SerializedName("期間")         val period: String = "",       // "2026M04"
    @SerializedName("工業生產指數") val industrialIndex: String = "",
    @SerializedName("製造業")       val manufacturing: String = "",
    @SerializedName("年增率")       val yoy: String = "",
)

// 外銷訂單
data class ExportOrderRow(
    @SerializedName("期間")     val period: String = "",
    @SerializedName("外銷訂單") val exportOrder: String = "",
    @SerializedName("年增率")   val yoy: String = "",
)

// 進出口統計（財政部關務署）
data class TradeRow(
    @SerializedName("年月")   val yearMonth: String = "",
    @SerializedName("出口")   val exports: String = "",
    @SerializedName("進口")   val imports: String = "",
    @SerializedName("出口年增率") val exportsYoy: String = "",
    @SerializedName("進口年增率") val importsYoy: String = "",
)

interface MoeaApi {
    // 工業生產指數 — 經濟部統計處
    // dataset id: https://data.gov.tw/dataset/6178
    @GET("api/v2/rest/datastore/301000000A-000003-001")
    suspend fun getIndustrialProduction(
        @Query("limit")  limit: Int = 60,
        @Query("offset") offset: Int = 0,
        @Query("sort")   sort: String = "期間 desc",
    ): GovApiResult<IndustrialProductionRow>

    // 外銷訂單 — 經濟部統計處
    // dataset id: https://data.gov.tw/dataset/6174
    @GET("api/v2/rest/datastore/301000000A-000002-001")
    suspend fun getExportOrders(
        @Query("limit")  limit: Int = 60,
        @Query("offset") offset: Int = 0,
        @Query("sort")   sort: String = "期間 desc",
    ): GovApiResult<ExportOrderRow>
}

// 財政部關務署進出口統計（獨立 base URL）
interface CustomsApi {
    @GET("api/v2/rest/datastore/B10020000-000001-001")
    suspend fun getTradeStats(
        @Query("limit")  limit: Int = 60,
        @Query("sort")   sort: String = "年月 desc",
    ): GovApiResult<TradeRow>
}
