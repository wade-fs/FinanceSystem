// data/remote/cbc/CbcApi.kt
// 中央銀行統計資料庫 API — 不需要 API Key
// 文件：https://cpx.cbc.gov.tw/Data/ExportToAPIInfo
// 格式：https://cpx.cbc.gov.tw/API/DataAPI/Get?FileName=<代號>
package com.wade.fs.data.remote.cbc

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Query

// ── CBC 通用回應格式 ─────────────────────────────────────────────
// CBC 回傳的 JSON 結構：
// { "Header": {...}, "DataSet": [ {"TimePeriod":"2026-05", "OBS_VALUE":"..."}, ... ] }
data class CbcDataSet(
    @SerializedName("TimePeriod") val timePeriod: String = "",
    @SerializedName("OBS_VALUE")  val obsValue: String = "",
)

data class CbcResponse(
    @SerializedName("Header")  val header: JsonObject? = null,
    @SerializedName("DataSet") val dataSet: List<CbcDataSet> = emptyList(),
)

// ── 重要代號說明 ─────────────────────────────────────────────────
// EF15M01 = 貨幣總計數（M1A、M1B、M2）日平均 月資料
// EF17M01 = 貨幣總計數 月底數
// BP01M01 = 台幣對美元匯率 月資料
// BP01D01 = 台幣對美元匯率 日資料
// EF05M01 = 金融市場（利率）月資料 → 含重貼現率
// EF71D01 = 準備率 日資料

object CbcSeriesCode {
    // 貨幣供給
    const val MONEY_SUPPLY_MONTHLY     = "EF15M01"   // M1A/M1B/M2 日平均月資料
    const val MONEY_SUPPLY_END_MONTHLY = "EF17M01"   // M1B/M2 月底數
    // 匯率
    const val FX_MONTHLY               = "BP01M01"   // 台幣/各幣 月資料
    const val FX_DAILY                 = "BP01D01"   // 台幣/各幣 日資料
    // 利率（含重貼現率）
    const val RATES_MONTHLY            = "EF05M01"   // 金融市場利率 月資料
}

interface CbcApi {
    @GET("API/DataAPI/Get")
    suspend fun getData(
        @Query("FileName") fileName: String,
    ): CbcResponse
}
