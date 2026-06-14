// data/remote/ndc/NdcApi.kt
package com.wade.fs.data.remote.ndc

import com.google.gson.annotations.SerializedName
import com.wade.fs.data.remote.moea.GovApiResult
import retrofit2.http.GET
import retrofit2.http.Query

// 景氣對策信號 (Monitoring Indicator)
data class NdcSignalRow(
    @SerializedName("年月")      val yearMonth: String = "",   // "202604"
    @SerializedName("景氣對策信號分數") val score: String = "",
)

// 領先指標 (Leading Indicator)
data class NdcLeadingRow(
    @SerializedName("年月")      val yearMonth: String = "",
    @SerializedName("不含趨勢之領先指標") val value: String = "",
)

interface NdcApi {
    // 景氣對策信號 (Monitoring Indicators)
    // Dataset ID: 301000000A-000010-001
    @GET("api/v1/rest/datastore/301000000A-000010-001")
    suspend fun getBusinessCycleSignal(
        @Query("limit") limit: Int = 60
    ): GovApiResult<NdcSignalRow>

    // 領先指標 (Leading Indicators)
    // Dataset ID: 301000000A-000012-001
    @GET("api/v1/rest/datastore/301000000A-000012-001")
    suspend fun getLeadingIndicator(
        @Query("limit") limit: Int = 60
    ): GovApiResult<NdcLeadingRow>
}
