package com.jagamata.app.service

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.SystemClock
import com.jagamata.app.R
import com.jagamata.app.data.AppDatabase
import com.jagamata.app.data.SettingsRepository
import com.jagamata.app.data.appClock
import com.jagamata.app.data.entity.ViolationLog
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Perlindungan uninstall lewat Device Admin. Selama aktif, Android menolak uninstall
 * dan force stop. Pencabutan resmi hanya lewat [deactivate] setelah PIN terverifikasi;
 * pencabutan dari Pengaturan HP tidak bisa diblokir, jadi dicatat lewat [recordTamper].
 */
object UninstallProtection {
    const val TYPE_PROTECTION_REMOVED = "PROTECTION_REMOVED"
    private const val NOTIF_ID_TAMPER = 1010
    private const val DEACTIVATE_TIMEOUT_MS = 3_000L
    private const val DEACTIVATE_POLL_MS = 50L

    /**
     * B1: izin pencabutan di-persist dengan cap waktu (SharedPreferences, sinkron untuk
     * receiver broadcast) dan grace window — tahan process death antara [deactivate]
     * dan callback [JagaDeviceAdminReceiver.onDisabled].
     */
    private const val AUTH_PREFS = "jagamata_uninstall_auth"
    private const val KEY_REMOVAL_AUTH_AT_MS = "removal_auth_at_elapsed"
    private const val AUTH_GRACE_MS = 30_000L

    private fun component(context: Context) = ComponentName(context, JagaDeviceAdminReceiver::class.java)

    private fun policyManager(context: Context): DevicePolicyManager? =
        context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager

    private fun authPrefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(AUTH_PREFS, Context.MODE_PRIVATE)

    fun isActive(context: Context): Boolean = policyManager(context)?.isAdminActive(component(context)) == true

    /** Layar persetujuan Device Admin milik Android; harus dibuka dari Activity. */
    fun activationIntent(context: Context): Intent =
        Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
            .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, component(context))
            .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, context.getString(R.string.up_admin_explanation))

    fun uninstallIntent(context: Context): Intent = Intent(Intent.ACTION_DELETE, Uri.parse("package:${context.packageName}"))

    /**
     * Cabut Device Admin. Panggil hanya setelah PIN orang tua terverifikasi.
     * Pencabutan berjalan asinkron di sistem, jadi ditunggu sampai benar-benar nonaktif.
     * @param pinVerified B9: bukti bahwa PIN sudah diverifikasi oleh UI (defense-in-depth).
     * @return true bila perlindungan sudah nonaktif.
     */
    suspend fun deactivate(
        context: Context,
        pinVerified: Boolean = false,
    ): Boolean {
        if (!pinVerified) {
            error("deactivate() hanya boleh dipanggil setelah PIN orang tua terverifikasi (B9)")
        }
        if (!isActive(context)) return true
        // B1: persist izin SEBELUM removeActiveAdmin — proses boleh mati kapan saja.
        markRemovalAuthorized(context)
        policyManager(context)?.removeActiveAdmin(component(context))
        withTimeoutOrNull(DEACTIVATE_TIMEOUT_MS) {
            while (isActive(context)) delay(DEACTIVATE_POLL_MS)
        }
        val removed = !isActive(context)
        // Gagal dicabut: pencabutan berikutnya dari Pengaturan tetap harus tercatat.
        if (!removed) clearRemovalAuthorization(context)
        return removed
    }

    /**
     * B1: izin pencabutan hanya berlaku satu kali dan kedaluwarsa dalam [AUTH_GRACE_MS].
     * Persist di SharedPreferences supaya selamat bila proses mati sebelum broadcast
     * [onDisabled] terproses; bila kedaluwarsa, pencabutan dianggap sabotase.
     * @return true bila pencabutan ini sah (lewat PIN, dalam grace window).
     */
    fun consumeAuthorization(context: Context): Boolean {
        val prefs = authPrefs(context)
        val at = prefs.getLong(KEY_REMOVAL_AUTH_AT_MS, 0L)
        // Atomic read-then-clear: SharedPreferences tidak menjamin atomic multi-key,
        // tapi remove() adalah langkah tunggal yang idempoten untuk sekali pakai.
        prefs.edit().remove(KEY_REMOVAL_AUTH_AT_MS).commit()
        if (at <= 0L) return false
        val age = SystemClock.elapsedRealtime() - at
        return age in 0L..AUTH_GRACE_MS
    }

    private fun markRemovalAuthorized(context: Context) {
        authPrefs(context)
            .edit()
            .putLong(KEY_REMOVAL_AUTH_AT_MS, SystemClock.elapsedRealtime())
            .commit()
    }

    private fun clearRemovalAuthorization(context: Context) {
        authPrefs(context).edit().remove(KEY_REMOVAL_AUTH_AT_MS).commit()
    }

    /** Perlindungan menyala (lagi): hapus jejak sabotase dan izin pencabutan yang tersisa. */
    suspend fun onActivated(context: Context) {
        clearRemovalAuthorization(context)
        SettingsRepository(context).setProtectionTamperedAt(0L)
    }

    /** Catat pencabutan tanpa PIN: status di Pengaturan, notifikasi, dan riwayat. */
    suspend fun recordTamper(context: Context) {
        val now = appClock().now()
        SettingsRepository(context).setProtectionTamperedAt(now)
        NotificationHelper.ensureChannel(context)
        NotificationHelper.postAlert(
            context,
            context.getString(R.string.up_tamper_notif_title),
            context.getString(R.string.up_tamper_notif_body),
            isCrucial = true,
            notificationId = NOTIF_ID_TAMPER,
        )
        AppDatabase.getInstance(context).violationDao().insert(
            ViolationLog(
                timestampMs = now,
                type = TYPE_PROTECTION_REMOVED,
                distanceCm = null,
                lux = null,
                pitchDeg = null,
            ),
        )
    }
}
