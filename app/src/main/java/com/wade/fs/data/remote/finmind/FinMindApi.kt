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
    @SerializedName("date")               val date: String,
    @SerializedName("type")               val type: String,
    @SerializedName("annual_growth_rate") val annualGrowthRate: Double?,
)

// ── Manufacturing PMI ──────────────────────────────────────────────
data class PmiRow(
    @SerializedName("date") val date: String,
    @SerializedName("pmi")  val pmi: Double?,
)

// ── 損益表 ────────────────────────────────────────────────────────
data class FinancialStatementRow(
    @SerializedName("date")   val date: String,
    @SerializedName("type")   val type: String,
    @SerializedName("value")  val value: Double?,
)

// ── EPS ──────────────────────────────────────────────────────────
data class EpsRow(
    @SerializedName("date")  val date: String,
    @SerializedName("EPS")   val eps: Double?,
)

// ── P/E P/B 殖利率 ────────────────────────────────────────────────
data class PerRow(
    @SerializedName("date")           val date: String,
    @SerializedName("p_e_ratio")      val per: Double?,
    @SerializedName("p_b_ratio")      val pbr: Double?,
    @SerializedName("dividend_yield") val dividendYield: Double?,
)

// ── 三大法人 ──────────────────────────────────────────────────────
data class InstitutionalRow(
    @SerializedName("date")  val date: String,
    @SerializedName("name")  val name: String,
    @SerializedName("buy")   val buy: Long = 0,
    @SerializedName("sell")  val sell: Long = 0,
)

interface FinMindApi {
    @GET("data")
    suspend fun getMoneySupply(
        @Query("dataset")    dataset: String = "TaiwanMoneySupply",
        @Query("start_date") startDate: String,
        @Query("token")      token: String = "",
    ): FinMindResponse<MoneySupplyRow>

    @GET("data")
    suspend fun getManufacturingPmi(
        @Query("dataset")    dataset: String = "TaiwanManufacturingPMI",
        @Query("start_date") startDate: String,
        @Query("token")      token: String = "",
    ): FinMindResponse<PmiRow>

    @GET("data")
    suspend fun getFinancialStatements(
        @Query("dataset")    dataset: String = "TaiwanStockFinancialStatements",
        @Query("data_id")    stockId: String,
        @Query("start_date") startDate: String,
        @Query("token")      token: String = "",
    ): FinMindResponse<FinancialStatementRow>

    @GET("data")
    suspend fun getEps(
        @Query("dataset")    dataset: String = "TaiwanStockEPS",
        @Query("data_id")    stockId: String,
        @Query("start_date") startDate: String,
        @Query("token")      token: String = "",
    ): FinMindResponse<EpsRow>

    @GET("data")
    suspend fun getPer(
        @Query("dataset")    dataset: String = "TaiwanStockPER",
        @Query("data_id")    stockId: String,
        @Query("start_date") startDate: String,
        @Query("token")      token: String = "",
    ): FinMindResponse<PerRow>

    @GET("data")
    suspend fun getInstitutional(
        @Query("dataset")    dataset: String = "TaiwanStockInstitutionalInvestorsBuySell",
        @Query("data_id")    stockId: String,
        @Query("start_date") startDate: String,
        @Query("token")      token: String = "",
    ): FinMindResponse<InstitutionalRow>
}
