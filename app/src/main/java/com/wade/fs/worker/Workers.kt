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
        android.util.Log.i("MacroWorker", "🚀 MacroWorker 啟動...")
        return try {
            val keys = getApiKeys()

            // ── 無需 key 的資料源 ──────────────────────────
            runTask("CBC")     { macroRepo.fetchCbc() }
            runTask("TAIEX")   { macroRepo.fetchTaiex() }

            // ── 美國 BLS（CPI / 失業率 / NFP）─────────────
            runTask("BLS")     { macroRepo.fetchBls() }

            // ── FRED：美國核心數據 + 日本數據 (取代報錯的 BOJ) ──
            if (keys.fredApiKey.isNotBlank()) {
                runTask("FRED") { macroRepo.fetchFred(keys.fredApiKey) }
            } else {
                android.util.Log.w("MacroWorker", "⚠ FRED API Key 缺失，跳過數據抓取")
            }

            // ── FinMind：台灣 PMI ──────────────────────────
            if (keys.finMindToken.isNotBlank()) {
                runTask("FinMind") { macroRepo.fetchFinMindMacro(finMindApi, keys.finMindToken) }
            } else {
                android.util.Log.w("MacroWorker", "⚠ FinMind Token 缺失，跳過數據抓取")
            }

            android.util.Log.i("MacroWorker", "✅ MacroWorker 任務完成")
            Result.success()
        } catch (e: Exception) {
            android.util.Log.e("MacroWorker", "❌ MacroWorker 發生崩潰: ${e.message}", e)
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }

    private suspend fun runTask(name: String, task: suspend () -> Unit) {
        try {
            android.util.Log.d("MacroWorker", "正在執行任務: $name...")
            task()
            android.util.Log.d("MacroWorker", "任務 $name 完成")
        } catch (e: Exception) {
            android.util.Log.e("MacroWorker", "任務 $name 失敗: ${e.message}")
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
