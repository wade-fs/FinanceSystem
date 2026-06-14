// data/remote/cbc/CbcApi.kt
package com.wade.fs.data.remote.cbc

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Query

// ── CBC 通用回應格式 (PX-API 格式) ───────────────────────────────────
data class CbcResponse(
    @SerializedName("meta") val meta: CbcMeta? = null,
    @SerializedName("data") val data: CbcData? = null
)

data class CbcMeta(
    @SerializedName("title") val title: String = "",
    @SerializedName("units") val units: String = ""
)

data class CbcData(
    @SerializedName("dataSets") val dataSets: List<List<String>> = emptyList()
)

object CbcSeriesCode {
    const val MONEY_SUPPLY_MONTHLY     = "EF15M01"   // M1A/M1B/M2 日平均月資料
    const val FX_MONTHLY               = "BP01M01"   // 台幣/各幣 月資料
    const val RATES_MONTHLY            = "EF05M01"   // 金融市場利率 月資料
    const val KEY_INDICATORS_MONTHLY   = "EF07M01"   // 包含 CPI, 外匯存底等
    const val KEY_INDICATORS_ANNUAL    = "EF07Y01"   // 包含 GDP 成長率
}

interface CbcApi {
    @GET("API/DataAPI/Get")
    suspend fun getData(
        @Query("FileName") fileName: String,
    ): CbcResponse
}
