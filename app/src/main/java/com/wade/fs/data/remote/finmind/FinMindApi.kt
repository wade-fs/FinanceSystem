// data/remote/finmind/FinMindApi.kt
package com.wade.fs.data.remote.finmind

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Query

// ── Generic response wrapper ───────────────────────────────────────
data class FinMindResponse<T>(
    @SerializedName("status") val status: Int = 0,
    @SerializedName("msg")    val msg: String = "",
    @SerializedName("data")   val data: List<T> = emptyList(),
)

// ── Money Supply ───────────────────────────────────────────────────
data class MoneySupplyRow(
    @SerializedName("date") val date: String,
    @SerializedName("stock_item") val type: String,
    @SerializedName("annual_growth_rate") val annualGrowthRate: Double?,
)

// ── Manufacturing PMI ──────────────────────────────────────────────
data class PmiRow(
    @SerializedName("date") val date: String,
    @SerializedName("pmi")  val pmi: Double?,
)

// ── 損益表 / 經濟指標通用 ──────────────────────────────────────────
data class FinancialStatementRow(
    @SerializedName("date")   val date: String = "",
    @SerializedName("type")   val type: String = "",
    @SerializedName("value")  val value: Double? = null,
)

// ── P/E P/B 殖利率 ────────────────────────────────────────────────
data class PerRow(
    @SerializedName("date")           val date: String = "",
    @SerializedName("p_e_ratio")      val per: Double? = null,
    @SerializedName("p_b_ratio")      val pbr: Double? = null,
    @SerializedName("dividend_yield") val dividendYield: Double? = null,
)

interface FinMindApi {
    @GET("data")
    suspend fun getMoneySupply(
        @Query("dataset")    dataset: String = "TaiwanMoneySupply",
        @Query("data_id")    dataId: String? = null,
        @Query("start_date") startDate: String,
        @Query("token")      token: String? = null,
    ): FinMindResponse<MoneySupplyRow>

    @GET("data")
    suspend fun getManufacturingPmi(
        @Query("dataset")    dataset: String = "TaiwanManufacturingPMI",
        @Query("data_id")    dataId: String? = null,
        @Query("start_date") startDate: String,
        @Query("token")      token: String? = null,
    ): FinMindResponse<PmiRow>

    @GET("data")
    suspend fun getFinancialStatements(
        @Query("dataset")    dataset: String = "TaiwanStockFinancialStatements",
        @Query("data_id")    stockId: String,
        @Query("start_date") startDate: String,
        @Query("token")      token: String? = null,
    ): FinMindResponse<FinancialStatementRow>

    @GET("data")
    suspend fun getPer(
        @Query("dataset")    dataset: String = "TaiwanStockPER",
        @Query("data_id")    stockId: String,
        @Query("start_date") startDate: String,
        @Query("token")      token: String? = null,
    ): FinMindResponse<PerRow>

    @GET("data")
    suspend fun getEconomicIndicator(
        @Query("dataset")    dataset: String = "TaiwanEconomicIndicator",
        @Query("data_id")    dataId: String,
        @Query("start_date") startDate: String,
        @Query("token")      token: String? = null,
    ): FinMindResponse<FinancialStatementRow>
}
