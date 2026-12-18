package com.jagamata.app.service

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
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

    /** True sejak [deactivate] dipanggil sampai receiver menerimanya, supaya tidak dianggap sabotase. */
    @Volatile
    private var removalAuthorized: Boolean = false

    private fun component(context: Context) = ComponentName(context, JagaDeviceAdminReceiver::class.java)

    private fun policyManager(context: Context): DevicePolicyManager? =
        context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager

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
     * @return true bila perlindungan sudah nonaktif.
     */
    suspend fun deactivate(context: Context): Boolean {
        if (!isActive(context)) return true
        removalAuthorized = true
        policyManager(context)?.removeActiveAdmin(component(context))
        withTimeoutOrNull(DEACTIVATE_TIMEOUT_MS) {
            while (isActive(context)) delay(DEACTIVATE_POLL_MS)
        }
        val removed = !isActive(context)
        // Gagal dicabut: pencabutan berikutnya dari Pengaturan tetap harus tercatat.
        if (!removed) removalAuthorized = false
        return removed
    }

    /** Izin pencabutan hanya berlaku sekali. @return true bila pencabutan ini sah (lewat PIN). */
    fun consumeAuthorization(): Boolean = removalAuthorized.also { removalAuthorized = false }

    /** Perlindungan menyala (lagi): hapus jejak sabotase dan izin pencabutan yang tersisa. */
    suspend fun onActivated(context: Context) {
        removalAuthorized = false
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
