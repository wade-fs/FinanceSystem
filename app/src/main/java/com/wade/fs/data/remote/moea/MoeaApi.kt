// data/remote/moea/MoeaApi.kt
package com.wade.fs.data.remote.moea

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Query

// ── 政府資料開放平台通用格式 (opendata.gov.tw) ────────────────────────
data class GovApiResult<T>(
    @SerializedName("result") val result: String = "",
    @SerializedName("records") val records: List<T> = emptyList(),
)

// 工業生產指數
data class IndustrialProductionRow(
    @SerializedName("期間")         val period: String = "",       // "2026M04"
    @SerializedName("年增率")       val yoy: String = "",
)

// 外銷訂單
data class ExportOrderRow(
    @SerializedName("期間")     val period: String = "",
    @SerializedName("年增率")   val yoy: String = "",
)

// 進出口統計
data class TradeRow(
    @SerializedName("年月")   val yearMonth: String = "",
    @SerializedName("出口年增率") val exportsYoy: String = "",
    @SerializedName("進口年增率") val importsYoy: String = "",
)

interface MoeaApi {
    // 工業生產指數
    @GET("api/v1/rest/datastore/301000000A-000003-001")
    suspend fun getIndustrialProduction(
        @Query("limit")  limit: Int = 60,
    ): GovApiResult<IndustrialProductionRow>

    // 外銷訂單
    @GET("api/v1/rest/datastore/301000000A-000002-001")
    suspend fun getExportOrders(
        @Query("limit")  limit: Int = 60,
    ): GovApiResult<ExportOrderRow>
}

interface CustomsApi {
    // 進出口統計
    @GET("api/v1/rest/datastore/B10020000-000001-001")
    suspend fun getTradeStats(
        @Query("limit")  limit: Int = 60,
    ): GovApiResult<TradeRow>
}
