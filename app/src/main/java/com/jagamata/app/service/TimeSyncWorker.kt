package com.jagamata.app.service

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.jagamata.app.data.TrustedTimeProvider
import java.util.concurrent.TimeUnit

/**
 * Sync jam tepercaya periodik (poin #10) — 1x/jam (interval ringan yang aman;
 * WorkManager minimal 15 menit). Sinkronisasi utama tetap di app start dan
 * saat ACTION_TIME_CHANGED/TIMEZONE_CHANGED; worker ini menjaga usia anchor
 * di bawah 24 jam selama perangkat sesekali online.
 *
 * Gagal/offline → Result.success() (coba lagi di jadwal berikutnya; tidak retry agresif).
 */
class TimeSyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val provider = TrustedTimeProvider.current() ?: return Result.success()
        // Pastikan anchor termuat dulu (proses bisa saja baru saja start).
        provider.ensureAnchorLoaded()
        provider.syncIfOnline()
        // Segarkan flag chip Dashboard; lock/ViolationLog tetap di checkTimeIntegrity
        // (receiver ACTION_TIME_CHANGED / app start) yang menangkap transisi pertama.
        provider.evaluateIntegrity()
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "jagamata_time_sync"

        fun schedule(context: Context) {
            val request =
                PeriodicWorkRequestBuilder<TimeSyncWorker>(1, TimeUnit.HOURS)
                    .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
