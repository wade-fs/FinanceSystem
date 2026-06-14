// data/remote/twse/TwseApi.kt
package com.wade.fs.data.remote.twse

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Query

data class TwseResponse(
    @SerializedName("stat")   val stat: String = "",
    @SerializedName("date")   val date: String = "",
    @SerializedName("title")  val title: String = "",
    @SerializedName("data1")  val data1: List<List<String>>? = null,
    @SerializedName("data9")  val data9: List<List<String>>? = null,
)

interface TwseApi {
    @GET("exchangeReport/MI_INDEX")
    suspend fun getIndex(
        @Query("response") response: String = "json",
        @Query("date")     date: String,
        @Query("type")     type: String = "IND",
    ): TwseResponse
}
