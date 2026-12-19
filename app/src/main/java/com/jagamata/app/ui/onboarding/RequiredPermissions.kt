package com.jagamata.app.ui.onboarding

import android.Manifest
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.jagamata.app.ui.navigation.Routes

/** Izin yang semuanya wajib aktif sebelum aplikasi bisa dipakai. */
enum class RequiredPermission { CAMERA, NOTIFICATION, OVERLAY }

/** Pemeriksa izin wajib + pembuka halaman Pengaturan Android yang sesuai. */
object RequiredPermissions {
    /**
     * Rute yang tetap boleh tampil tanpa izin lengkap (setup awal, PIN, dan alat debug).
     * B4: [Routes.KALIBRASI] ikut exempt — izin yang dicabut di tengah kalibrasi tidak
     * boleh melempar pengguna ke wizard dan membuang progres kalibrasi.
     */
    private val EXEMPT_ROUTES =
        setOf(
            Routes.SPLASH,
            Routes.ONBOARDING,
            Routes.IZIN,
            Routes.KUNCI,
            Routes.KALIBRASI,
            Routes.OVERLAY_DITOLAK,
            Routes.DEBUG_GALLERY,
        )

    /** Izin wajib yang belum aktif saat ini; kosong = lengkap. */
    fun missing(context: Context): Set<RequiredPermission> =
        buildSet {
            val hasCamera =
                ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
            if (!hasCamera) add(RequiredPermission.CAMERA)
            // Mencakup izin runtime Android 13+ dan notifikasi yang dimatikan lewat Pengaturan.
            if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) add(RequiredPermission.NOTIFICATION)
            if (overlaySupported(context) && !Settings.canDrawOverlays(context)) add(RequiredPermission.OVERLAY)
        }

    /** True bila pengguna di [route] harus dialihkan ke wizard izin. */
    fun mustShowWizard(
        route: String,
        missing: Set<RequiredPermission>,
    ): Boolean = missing.isNotEmpty() && route !in EXEMPT_ROUTES

    /** Android Go (10+) tidak menyediakan izin overlay; mewajibkannya akan mengunci pengguna selamanya. */
    private fun overlaySupported(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return true
        val manager = context.getSystemService(ActivityManager::class.java)
        return manager?.isLowRamDevice != true
    }

    /** Buka halaman Pengaturan tempat [permission] bisa diaktifkan manual. */
    fun openSettings(
        context: Context,
        permission: RequiredPermission,
    ) {
        val packageUri = Uri.parse("package:${context.packageName}")
        val appDetails = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri)
        val intent =
            when {
                permission == RequiredPermission.OVERLAY ->
                    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, packageUri)
                permission == RequiredPermission.NOTIFICATION && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O ->
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                else -> appDetails
            }
        // Sebagian ROM tidak punya halaman khusus; jatuhkan ke detail aplikasi.
        runCatching { context.startActivity(intent) }
            .onFailure { runCatching { context.startActivity(appDetails) } }
    }
}
