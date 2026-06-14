// data/remote/ndc/NdcApi.kt
// 國家發展委員會 景氣指標查詢系統
// 景氣對策信號、領先/同時/落後指標
// 資料頁面：https://index.ndc.gov.tw
// 公開 JSON endpoint（無需 key）
package com.wade.fs.data.remote.ndc

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET

// 景氣對策信號 response
data class NdcSignalRow(
    @SerializedName("ym")     val yearMonth: String = "",   // "2026-04"
    @SerializedName("score")  val score: Int? = null,       // 綜合判斷分數
    @SerializedName("signal") val signal: String = "",      // "RED"/"GREEN"/"BLUE"/"YELLOW"/"YELLOW_BLUE"
)

data class NdcSignalResponse(
    @SerializedName("data") val data: List<NdcSignalRow> = emptyList(),
)

// 領先指標 response
data class NdcLeadingRow(
    @SerializedName("ym")    val yearMonth: String = "",
    @SerializedName("value") val value: Double? = null,
)

data class NdcLeadingResponse(
    @SerializedName("data") val data: List<NdcLeadingRow> = emptyList(),
)

interface NdcApi {
    // 景氣對策信號（燈號 + 分數）
    @GET("n/zh_tw/data/eco")
    suspend fun getBusinessCycleSignal(): NdcSignalResponse

    // 領先指標
    @GET("n/zh_tw/leading")
    suspend fun getLeadingIndicator(): NdcLeadingResponse
}
