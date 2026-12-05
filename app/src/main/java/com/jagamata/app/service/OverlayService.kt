package com.jagamata.app.service

import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView
import androidx.core.app.NotificationManagerCompat
import com.jagamata.app.JagaMataApp
import com.jagamata.app.R
import com.jagamata.app.detection.RiskLevel
import com.jagamata.app.detection.RiskReason
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.concurrent.atomic.AtomicReference

/**
 * Overlay peringatan (PRD §2.12, US-05, DEV-16).
 *
 * - BLOCKED: Layar penuh peringatan + haptic 200 ms + tombol "Tutup" + auto-dismiss 5 detik.
 *   Aturan sendiri (re-show 4 dtk, regresi K1) — TIDAK lewat [AlertScheduler].
 * - WARNING: tampil maksimal 1x per 60 dtk selama 5 dtk ([AlertScheduler]).
 *   Saat aplikasi di depan (poin #1): TIDAK memakai system overlay — state
 *   [bannerState] dikoleksi MainActivity dan ditampilkan sebagai banner in-app
 *   yang mendorong konten ke bawah. Saat di latar/layar lain: overlay atas 56dp
 *   dengan teks sesuai penyebab [RiskReason].
 * - OK: overlay ditutup, banner in-app disembunyikan, NOTIF_ID_ALERT dibatalkan.
 */
class OverlayService : android.app.Service() {
    private var windowManager: WindowManager? = null
    private var overlayView: View? = null
    private var currentLevel: RiskLevel = RiskLevel.OK
    private val mainHandler = Handler(Looper.getMainLooper())
    private var autoDismissRunnable: Runnable? = null

    /** Poin #1: banner in-app sedang dalam jendela tampil 5 detik. */
    private var inAppBannerVisible = false

    /** Runnable sembunyi banner in-app setelah [AlertScheduler.BANNER_DISPLAY_MS]. */
    private var inAppHideRunnable: Runnable? = null

    override fun onBind(intent: Intent?): android.os.IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as? WindowManager
        // Init suara tidak boleh membunuh service (Android 16: AudioFocusRequest
        // tanpa listener → IllegalStateException → force-close saat buka app).
        runCatching { KikoVoiceHelper.initialize(this) }
            .onFailure { Log.w("OverlayService", "KikoVoice init gagal: ${it.message}") }
        // Poin #6: satu WARNING = banner + suara Kiko bersamaan (hook sudah
        // digate AlertScheduler di requestLevel → maks 1x/menit).
        warningAlertHook = { ctx, reason -> KikoVoiceHelper.playWarning(ctx, reason) }
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        val level =
            runCatching {
                RiskLevel.valueOf(intent?.getStringExtra(EXTRA_LEVEL) ?: RiskLevel.OK.name)
            }.getOrDefault(RiskLevel.OK)
        val reason =
            intent?.getStringExtra(EXTRA_REASON)
                ?.let { name -> runCatching { RiskReason.valueOf(name) }.getOrNull() }
        applyLevel(level, reason)
        return START_NOT_STICKY
    }

    private fun applyLevel(
        level: RiskLevel,
        reason: RiskReason?,
    ) {
        if (level == RiskLevel.OK) {
            val prevLevel = currentLevel
            currentLevel = RiskLevel.OK
            removeOverlay()
            hideInAppBanner()
            // Poin #1: semua penyebab aman (lewat hysteresis) → notifikasi alert ikut hilang.
            runCatching { NotificationManagerCompat.from(this).cancel(NotificationHelper.NOTIF_ID_ALERT) }
            if (prevLevel == RiskLevel.BLOCKED || prevLevel == RiskLevel.WARNING) {
                // Poin #6: kembali aman → BACK_TO_SAFE (boleh tanpa banner).
                KikoVoiceHelper.speakSafe(this)
            }
            return
        }

        // Jangan re-inflate jika level yang ditampilkan sama persis
        // (in-app: selama banner 5 detik masih tampil, jangan restart jendelanya).
        if (currentLevel == level && (overlayView != null || inAppBannerVisible)) {
            return
        }

        val now = System.currentTimeMillis()
        // Cooldown hanya berlaku setelah dismiss MANUAL (tombol tutup). Auto-dismiss tidak
        // boleh mengarminginya, dan level BLOCKED tidak pernah ditekan — keselamatan anak.
        if (level != RiskLevel.BLOCKED && now < userDismissedUntilMs) {
            // Sedang dalam masa jeda setelah pengguna menekan tutup (cooldown)
            return
        }

        // Poin #7 + #6: satu "peringatan" = banner 5 dtk + suara Kiko bersamaan.
        // Hook digate oleh AlertScheduler di requestLevel (1x/menit).
        if (level == RiskLevel.WARNING) {
            warningAlertHook?.invoke(this, reason)
        }

        // Poin #1: aplikasi di depan → banner in-app Compose (mendorong konten),
        // BUKAN system overlay yang menutupi judul halaman.
        if (level == RiskLevel.WARNING && JagaMataApp.appInForeground) {
            currentLevel = level
            showInAppBanner(reason)
            return
        }

        if (!canDrawOverlays()) {
            Log.w(TAG, "Izin overlay tidak ada — fallback notifikasi")
            val isCrucial = level == RiskLevel.BLOCKED
            val (title, body) =
                when (level) {
                    RiskLevel.BLOCKED ->
                        "JagaMata: Jarak Terlalu Dekat! ✋" to "Jarak matamu terlalu dekat dengan layar. Ayo mundur sedikit ya!"
                    RiskLevel.WARNING ->
                        "JagaMata: Peringatan Kesehatan Mata 💡" to warningText(reason)
                    RiskLevel.OK -> return
                }
            NotificationHelper.throttledAlert(
                this,
                title,
                body,
                isCrucial = isCrucial,
                // Poin #7: fallback WARNING ikut interval scheduler yang sama (60 dtk).
                windowMs = if (level == RiskLevel.WARNING) AlertScheduler.ALERT_INTERVAL_MS else null,
            )
            return
        }

        currentLevel = level
        showOverlay(level, reason)
    }

    private fun canDrawOverlays(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(this)

    /** Teks banner WARNING sesuai penyebab (poin #1); DISTANCE/null → teks jarak + ambang aktif. */
    private fun warningText(reason: RiskReason?): String =
        when (reason) {
            RiskReason.LOW_LIGHT -> getString(R.string.risk_low_light)
            RiskReason.POSTURE -> getString(R.string.risk_posture)
            RiskReason.DISTANCE, null ->
                getString(
                    R.string.overlay_warning_text,
                    DetectionForegroundService.activeThresholds.closeEnterCm.toInt(),
                )
        }

    /** Banner in-app (poin #1): update state + sembunyi otomatis setelah 5 detik. */
    private fun showInAppBanner(reason: RiskReason?) {
        removeOverlay()
        _bannerState.value = RiskBannerState(reason = reason, visible = true)
        inAppBannerVisible = true
        inAppHideRunnable?.let { mainHandler.removeCallbacks(it) }
        val runnable =
            Runnable {
                inAppBannerVisible = false
                _bannerState.value = _bannerState.value?.copy(visible = false)
            }
        inAppHideRunnable = runnable
        mainHandler.postDelayed(runnable, AlertScheduler.BANNER_DISPLAY_MS)
    }

    /** Sembunyikan banner in-app segera (state OK / service hancur). */
    private fun hideInAppBanner() {
        inAppHideRunnable?.let { mainHandler.removeCallbacks(it) }
        inAppHideRunnable = null
        inAppBannerVisible = false
        _bannerState.value = null
    }

    private fun showOverlay(
        level: RiskLevel,
        reason: RiskReason?,
    ) {
        removeOverlay()

        val wm = windowManager ?: return
        val inflater = android.view.LayoutInflater.from(this)
        val type =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }

        val density = resources.displayMetrics.density

        val (view, params) =
            when (level) {
                RiskLevel.WARNING -> {
                    val v = inflater.inflate(R.layout.overlay_warning, null, false)
                    // Poin #1: teks banner dari penyebab risiko (RiskReason) +
                    // ambang jarak aktif — bukan hardcoded "30 cm" di layout.
                    val warningTitle = v.findViewById<TextView>(R.id.warning_title)
                    warningTitle?.text = warningText(reason)
                    val p =
                        WindowManager.LayoutParams(
                            WindowManager.LayoutParams.MATCH_PARENT,
                            (56 * density).toInt(),
                            type,
                            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                            PixelFormat.TRANSLUCENT,
                        ).apply { gravity = Gravity.TOP }
                    v to p
                }
                RiskLevel.BLOCKED -> {
                    val v = inflater.inflate(R.layout.overlay_alert, null, false)
                    val title = v.findViewById<TextView>(R.id.overlay_title)
                    val subtitle = v.findViewById<TextView>(R.id.overlay_subtitle)
                    val btnDismiss = v.findViewById<Button>(R.id.btn_dismiss_overlay)

                    title?.text = getString(R.string.alarm_title)
                    subtitle?.text = getString(R.string.alarm_subtitle)

                    // Tombol tutup eksplisit agar HP TIDAK PERNAH terkunci
                    val dismissAction =
                        View.OnClickListener {
                            userDismissedUntilMs = System.currentTimeMillis() + DISMISS_COOLDOWN_MS
                            onManualDismiss()
                            removeOverlay()
                        }
                    btnDismiss?.setOnClickListener(dismissAction)
                    // Tap di area kosong TIDAK menutup overlay (audit K1) — hanya tombol.

                    haptic(200)
                    KikoVoiceHelper.speakWarningClose(this)

                    val p =
                        WindowManager.LayoutParams(
                            WindowManager.LayoutParams.MATCH_PARENT,
                            WindowManager.LayoutParams.MATCH_PARENT,
                            type,
                            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                            PixelFormat.TRANSLUCENT,
                        ).apply { gravity = Gravity.CENTER }
                    v to p
                }
                RiskLevel.OK -> return
            }

        runCatching {
            wm.addView(view, params)
            overlayView = view
            onOverlayVisibilityChanged(true)

            // Auto-dismiss safety timer: maksimal 5 detik agar tidak pernah menutupi HP secara permanen
            autoDismissRunnable?.let { mainHandler.removeCallbacks(it) }
            val runnable =
                Runnable {
                    // Auto-dismiss keselamatan TIDAK memicu cooldown — hanya dismiss
                    // manual yang boleh menahan level berikutnya.
                    removeOverlay()
                }
            autoDismissRunnable = runnable
            mainHandler.postDelayed(runnable, AUTO_DISMISS_TIMEOUT_MS)
        }.onFailure { Log.e(TAG, "Gagal menampilkan overlay: ${it.message}") }
    }

    private fun removeOverlay() {
        autoDismissRunnable?.let { mainHandler.removeCallbacks(it) }
        autoDismissRunnable = null
        val view = overlayView ?: return
        runCatching { windowManager?.removeView(view) }
        overlayView = null
        onOverlayVisibilityChanged(false)
    }

    private fun haptic(durationMs: Long) {
        runCatching {
            val vibrator =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val manager = getSystemService(VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                    manager?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    getSystemService(VIBRATOR_SERVICE) as? Vibrator
                }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(
                    VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE),
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(durationMs)
            }
        }
    }

    override fun onDestroy() {
        removeOverlay()
        hideInAppBanner()
        // Cabut hook agar tidak menunjuk context service yang sudah mati.
        // Shutdown penuh (SoundPool/TTS) dilakukan DetectionForegroundService.onDestroy.
        warningAlertHook = null
        super.onDestroy()
    }

    /** State banner in-app (poin #1): `visible=false` setelah jendela 5 dtk; null saat OK. */
    data class RiskBannerState(
        val reason: RiskReason?,
        val visible: Boolean,
    )

    companion object {
        private const val TAG = "OverlayService"
        private const val EXTRA_LEVEL = "level"
        private const val EXTRA_REASON = "reason"
        private const val AUTO_DISMISS_TIMEOUT_MS = 5_000L
        private const val DISMISS_COOLDOWN_MS = 8_000L

        /**
         * Interval kirim ulang intent saat overlay sudah tidak tampil tapi level
         * sama — kini hanya berlaku untuk BLOCKED (regresi K1). WARNING digantung
         * ke [alertScheduler] (poin #7: 1x per menit).
         */
        private const val LEVEL_RESHOW_MS = 4_000L

        /** Jeda singkat setelah tombol tutup ditekan sebelum overlay boleh tampil lagi. */
        private const val DISMISS_QUIET_MS = 3_000L

        @Volatile
        private var userDismissedUntilMs = 0L

        @Volatile
        private var overlayShowing = false

        @Volatile
        private var lastLevelSendAtMs = 0L

        @Volatile
        private var dismissQuietUntilMs = 0L

        private val lastLevel = AtomicReference(RiskLevel.OK)

        /**
         * Scheduler peringatan WARNING global (poin #7) — clock elapsedRealtime.
         * Satu keputusan konsumsi per tampilan: dipakai requestLevel (overlay/
         * banner in-app) dan menjadi acuan jendela notifikasi fallback.
         */
        private val alertScheduler = AlertScheduler { android.os.SystemClock.elapsedRealtime() }

        private val _bannerState = MutableStateFlow<RiskBannerState?>(null)

        /**
         * State banner in-app (poin #1) — dikoleksi MainActivity: non-null dan
         * `visible=true` saat banner tampil, `visible=false` setelah 5 detik,
         * `null` saat state kembali OK.
         */
        val bannerState: StateFlow<RiskBannerState?> = _bannerState

        /**
         * Hook suara Kiko untuk satu "peringatan" WARNING (poin #6).
         * Diisi OverlayService.onCreate → [KikoVoiceHelper.playWarning].
         * Signature: (context, riskReason) — reason memilih event suara.
         */
        @Volatile
        var warningAlertHook: ((Context, RiskReason?) -> Unit)? = null

        /** Dipanggil DetectionForegroundService setiap perubahan state. */
        fun requestLevel(
            context: Context,
            level: RiskLevel,
            reason: RiskReason? = null,
        ) {
            val prev = lastLevel.getAndSet(level)
            val nowMs = android.os.SystemClock.elapsedRealtime()

            if (level == RiskLevel.WARNING) {
                // Poin #7: WARNING hanya tampil saat AlertScheduler mengizinkan
                // (pertama kali → tampil; re-show setelah 60 dtk). Jeda setelah
                // dismiss manual dicek dulu supaya slot scheduler tidak terbuang
                // saat applyLevel menolak karena cooldown.
                if (nowMs < dismissQuietUntilMs) return
                if (!alertScheduler.shouldShowBanner()) return
                sendIntent(context, level, reason)
                return
            }

            // BLOCKED (aturan sendiri, regresi K1) & OK: gerbang lama dipertahankan.
            if (!shouldResendIntent(prev, level, overlayShowing, nowMs, lastLevelSendAtMs, dismissQuietUntilMs)) {
                return
            }
            sendIntent(context, level, reason)
        }

        private fun sendIntent(
            context: Context,
            level: RiskLevel,
            reason: RiskReason?,
        ) {
            lastLevelSendAtMs = android.os.SystemClock.elapsedRealtime()
            val intent =
                Intent(context, OverlayService::class.java).apply {
                    putExtra(EXTRA_LEVEL, level.name)
                    if (reason != null) putExtra(EXTRA_REASON, reason.name)
                }
            runCatching { context.startService(intent) }
                .onFailure { Log.w(TAG, "OverlayService tidak bisa dijalankan: ${it.message}") }
        }

        /**
         * Keputusan pengiriman intent (murni, untuk unit test — regresi K1):
         * level berubah SELALU dikirim; level sama hanya dikirim ulang untuk
         * WARNING/BLOCKED saat overlay tidak tampil + lewat interval re-show + lewat
         * jeda setelah dismiss manual.
         *
         * Catatan poin #7: WARNING di produksi TIDAK lagi melewati fungsi ini —
         * `requestLevel` menggate-nya dengan [alertScheduler] (60 dtk). Fungsi
         * ini dipertahankan utuh untuk regresi K1 (BLOCKED).
         */
        internal fun shouldResendIntent(
            prev: RiskLevel,
            level: RiskLevel,
            overlayShowing: Boolean,
            nowMs: Long,
            lastSendAtMs: Long,
            quietUntilMs: Long,
        ): Boolean {
            if (prev != level) return true
            val reshowable = level == RiskLevel.BLOCKED || level == RiskLevel.WARNING
            return reshowable &&
                !overlayShowing &&
                nowMs - lastSendAtMs >= LEVEL_RESHOW_MS &&
                nowMs >= quietUntilMs
        }

        fun currentLevel(): RiskLevel = lastLevel.get()

        internal fun onOverlayVisibilityChanged(showing: Boolean) {
            overlayShowing = showing
        }

        internal fun onManualDismiss() {
            dismissQuietUntilMs = android.os.SystemClock.elapsedRealtime() + DISMISS_QUIET_MS
        }
    }
}
