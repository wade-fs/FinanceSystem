// worker/Workers.kt
package com.wade.fs.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.*
import com.wade.fs.data.FundamentalsRepository
import com.wade.fs.data.MacroRepository
import com.wade.fs.data.remote.finmind.FinMindApi
import com.wade.fs.domain.usecase.GetApiKeysUseCase
import com.wade.fs.universe.TW_TWSE50
import com.wade.fs.universe.TW_NAMES
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

// ── Worker 1：總經指標（每 6 小時）──────────────────────────────
// 抓取來源：
//   台灣：CBC（M2/利率/匯率）、MOEA（工業生產/外銷訂單）、NDC（景氣燈號）
//         FinMind（M2 YoY，需 token）、FRED（CPI/失業率/出口，via FRED）
//   美國：FRED（M2/利率/GDP）、BLS（CPI/失業率/NFP，無需 key）
//   日本：BOJ（M2/利率/JGB，無需 key）、FRED（CPI/失業率）

@HiltWorker
class MacroWorker @AssistedInject constructor(
    @Assisted ctx: Context,
    @Assisted params: WorkerParameters,
    private val macroRepo: MacroRepository,
    private val finMindApi: FinMindApi,
    private val getApiKeys: GetApiKeysUseCase,
) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result {
        android.util.Log.d("MacroWorker", "doWork() started")
        return try {
            val keys = getApiKeys()

            // ── 無需 key 的資料源（台灣 + 日本）──────────────
            macroRepo.fetchCbc()       // 台灣央行：M2、M1B、重貼現率、匯率
            macroRepo.fetchMoea()      // 工業生產、外銷訂單、進出口
            macroRepo.fetchNdc()       // 景氣對策信號、領先指標
            macroRepo.fetchBoj()       // 日本央行：M2、政策利率、10Y JGB
            macroRepo.fetchTaiex()     // 台灣證交所：TAIEX 指數

            // ── 無需 key：美國 BLS（CPI / 失業率 / NFP）──────
            macroRepo.fetchBls()

            // ── 需要 FRED key：美國核心數據 ───────────────────
            if (keys.fredApiKey.isNotBlank()) {
                macroRepo.fetchFred(keys.fredApiKey)
            }

            // ── 需要 FinMind token：台灣 M2 YoY ──────────────
            if (keys.finMindToken.isNotBlank()) {
                macroRepo.fetchFinMindMacro(finMindApi, keys.finMindToken)
            }

            android.util.Log.d("MacroWorker", "doWork() finished")
            Result.success()
        } catch (e: Exception) {
            android.util.Log.e("MacroWorker", "doWork() error: ${e.message}", e)
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }

    companion object {
        const val NAME = "macro_worker"
        fun buildRequest() = PeriodicWorkRequestBuilder<MacroWorker>(6, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
            .build()
    }
}

// ── Worker 2：台股財報（每 24 小時）──────────────────────────────

@HiltWorker
class TwFundamentalsWorker @AssistedInject constructor(
    @Assisted ctx: Context,
    @Assisted params: WorkerParameters,
    private val fundRepo: FundamentalsRepository,
    private val getApiKeys: GetApiKeysUseCase,
) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result {
        return try {
            val keys = getApiKeys()
            if (keys.finMindToken.isBlank()) return Result.failure()
            TW_TWSE50.forEach { stockId ->
                val name = TW_NAMES[stockId] ?: stockId
                fundRepo.fetchTwFundamentals(stockId, name, keys.finMindToken)
                fundRepo.fetchTwValuation(stockId, name, keys.finMindToken)
            }
            Result.success()
        } catch (e: Exception) {
            if (runAttemptCount < 2) Result.retry() else Result.failure()
        }
    }

    companion object {
        const val NAME = "tw_fundamentals_worker"
        fun buildRequest() = PeriodicWorkRequestBuilder<TwFundamentalsWorker>(24, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.MINUTES)
            .build()
    }
}

// ── 統一排程入口 ──────────────────────────────────────────────────

object WorkScheduler {
    fun scheduleAll(context: Context) {
        val wm = WorkManager.getInstance(context)
        wm.enqueueUniquePeriodicWork(MacroWorker.NAME,
            ExistingPeriodicWorkPolicy.KEEP, MacroWorker.buildRequest())
        wm.enqueueUniquePeriodicWork(TwFundamentalsWorker.NAME,
            ExistingPeriodicWorkPolicy.KEEP, TwFundamentalsWorker.buildRequest())
    }

    fun runNow(context: Context) {
        val wm = WorkManager.getInstance(context)
        wm.enqueue(OneTimeWorkRequestBuilder<MacroWorker>().build())
        wm.enqueue(OneTimeWorkRequestBuilder<TwFundamentalsWorker>().build())
    }
}
