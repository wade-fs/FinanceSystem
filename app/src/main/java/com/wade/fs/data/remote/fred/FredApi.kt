// data/remote/fred/FredApi.kt
package com.wade.fs.data.remote.fred

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Query

data class FredObservation(
    @SerializedName("date")  val date: String,
    @SerializedName("value") val value: String,   // "." = missing
)

data class FredResponse(
    @SerializedName("observations") val observations: List<FredObservation> = emptyList(),
)

interface FredApi {
    @GET("series/observations")
    suspend fun getObservations(
        @Query("series_id")          seriesId: String,
        @Query("api_key")            apiKey: String,
        @Query("file_type")          fileType: String = "json",
        @Query("observation_start")  start: String,
        @Query("sort_order")         sortOrder: String = "asc",
        @Query("units")              units: String? = null,
    ): FredResponse
}
