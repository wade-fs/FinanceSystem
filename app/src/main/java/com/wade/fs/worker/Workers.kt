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

// ── Worker 1：總經指標（每 6 小時）──────────────────────────────────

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
            android.util.Log.d("MacroWorker", "Keys fetched, FRED: ${keys.fredApiKey.take(4)}...")
            if (keys.fredApiKey.isNotBlank()) {
                macroRepo.fetchAllFred(keys.fredApiKey)
            }
            if (keys.finMindToken.isNotBlank()) {
                macroRepo.fetchTwM2(finMindApi, keys.finMindToken)
            }
            android.util.Log.d("MacroWorker", "doWork() finished successfully")
            Result.success()
        } catch (e: Exception) {
            android.util.Log.e("MacroWorker", "doWork() error: ${e.message}", e)
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }

    companion object {
        const val NAME = "macro_worker"
        fun buildRequest() = PeriodicWorkRequestBuilder<MacroWorker>(6, TimeUnit.HOURS)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
            .build()
    }
}

// ── Worker 2：台股財報（每 24 小時）──────────────────────────────────

@HiltWorker
class TwFundamentalsWorker @AssistedInject constructor(
    @Assisted ctx: Context,
    @Assisted params: WorkerParameters,
    private val fundRepo: FundamentalsRepository,
    private val getApiKeys: GetApiKeysUseCase,
) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result {
        android.util.Log.d("TwFundamentalsWorker", "doWork() started")
        return try {
            val keys = getApiKeys()
            if (keys.finMindToken.isBlank()) {
                android.util.Log.w("TwFundamentalsWorker", "FinMind Token is blank, skipping")
                return Result.failure()
            }

            TW_TWSE50.forEach { stockId ->
                val name = TW_NAMES[stockId] ?: stockId
                fundRepo.fetchTwFundamentals(stockId, name, keys.finMindToken)
                fundRepo.fetchTwValuation(stockId, name, keys.finMindToken)
            }
            android.util.Log.d("TwFundamentalsWorker", "doWork() finished successfully")
            Result.success()
        } catch (e: Exception) {
            android.util.Log.e("TwFundamentalsWorker", "doWork() error: ${e.message}", e)
            if (runAttemptCount < 2) Result.retry() else Result.failure()
        }
    }

    companion object {
        const val NAME = "tw_fundamentals_worker"
        fun buildRequest() = PeriodicWorkRequestBuilder<TwFundamentalsWorker>(24, TimeUnit.HOURS)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.MINUTES)
            .build()
    }
}

// ── Worker 排程統一入口 ────────────────────────────────────────────

object WorkScheduler {
    fun scheduleAll(context: Context) {
        android.util.Log.d("WorkScheduler", "scheduleAll() called")
        val wm = WorkManager.getInstance(context)
        wm.enqueueUniquePeriodicWork(
            MacroWorker.NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            MacroWorker.buildRequest(),
        )
        wm.enqueueUniquePeriodicWork(
            TwFundamentalsWorker.NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            TwFundamentalsWorker.buildRequest(),
        )
    }

    // 立刻觸發一次（首次安裝 / 手動刷新）
    fun runNow(context: Context) {
        android.util.Log.d("WorkScheduler", "runNow() called - Enqueuing OneTimeWorkRequest")
        val wm = WorkManager.getInstance(context)
        wm.enqueue(OneTimeWorkRequestBuilder<MacroWorker>().build())
        wm.enqueue(OneTimeWorkRequestBuilder<TwFundamentalsWorker>().build())
    }
}
