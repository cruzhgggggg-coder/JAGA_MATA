package com.jagamata.app.service

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.jagamata.app.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Penerima status Device Admin untuk [UninstallProtection]. */
class JagaDeviceAdminReceiver : DeviceAdminReceiver() {
    override fun onEnabled(
        context: Context,
        intent: Intent,
    ) {
        runAsync { UninstallProtection.onActivated(context.applicationContext) }
    }

    /** Teks peringatan Android saat seseorang mencoba mencabut admin dari Pengaturan HP. */
    override fun onDisableRequested(
        context: Context,
        intent: Intent,
    ): CharSequence = context.getString(R.string.up_disable_warning)

    override fun onDisabled(
        context: Context,
        intent: Intent,
    ) {
        // B1: konsumsi izin persisten (grace window) — tahan process death.
        if (UninstallProtection.consumeAuthorization(context)) return
        runAsync { UninstallProtection.recordTamper(context.applicationContext) }
    }

    private fun runAsync(block: suspend () -> Unit) {
        // Null hanya bila dipanggil di luar broadcast (unit test).
        val pendingResult: PendingResult? = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                block()
            } catch (t: Throwable) {
                Log.w(TAG, "Gagal memproses status Device Admin: ${t.message}")
            } finally {
                pendingResult?.finish()
            }
        }
    }

    private companion object {
        const val TAG = "JagaDeviceAdmin"
    }
}
