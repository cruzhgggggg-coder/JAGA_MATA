package com.jagamata.app.service

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.util.Log
import com.jagamata.app.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Pintu masuk suara Kiko (poin #6).
 *
 * Strategi:
 * 1. Klip pra-rekam dari `res/raw` via [KikoVoicePlayer] (SoundPool) — utama.
 * 2. Cadangan: engine TextToSpeech bawaan Android (pitch ±1.3, rate ±0.9).
 *
 * Hormati: toggle `voiceEnabled` di Settings, status jeda pemantauan
 * ([SettingsRepository.pauseState] / [DetectionForegroundService.pausedSinceEpochMs]),
 * volume media, dan mode senyap (audio focus duck).
 *
 * Jadwal: WARNING lewat [OverlayService.warningAlertHook] (sama dengan banner,
 * maks 1x/menit via [AlertScheduler]). Event lain dipanggil eksplisit.
 */
object KikoVoiceHelper {
    private const val TAG = "KikoVoiceHelper"
    private var tts: TextToSpeech? = null
    private var isReady = false
    private var player: KikoVoicePlayer? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    fun initialize(context: Context) {
        val appContext = context.applicationContext
        // SoundPool / TTS / audio focus — kegagalan salah satunya tidak boleh
        // melempar ke pemanggil (OverlayService.onCreate = force-close).
        runCatching {
            if (player == null) {
                player =
                    KikoVoicePlayer(appContext).also { p ->
                        p.setTtsFallback { text, force -> speakTts(appContext, text, force) }
                        p.initialize()
                    }
            } else {
                player?.initialize()
            }
        }.onFailure { Log.w(TAG, "Player init gagal: ${it.message}") }
        if (tts != null) return
        runCatching {
            tts =
                TextToSpeech(appContext) { status ->
                    if (status == TextToSpeech.SUCCESS) {
                        val localeId = Locale("id", "ID")
                        val langResult = tts?.setLanguage(localeId)
                        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                            Log.w(TAG, "Bahasa Indonesia tidak tersedia pada engine TTS, menggunakan bahasa default")
                            tts?.language = Locale.getDefault()
                        }
                        // Karakter Kiko (poin #6): tempo sedikit pelan, nada lebih tinggi.
                        tts?.setSpeechRate(0.9f)
                        tts?.setPitch(1.3f)
                        isReady = true
                        Log.i(TAG, "Kiko Voice TTS siap digunakan")
                    } else {
                        Log.e(TAG, "Gagal menginisialisasi TextToSpeech: status=$status")
                    }
                }
        }.onFailure { Log.w(TAG, "TTS init gagal: ${it.message}") }
    }

    /**
     * Putar event Kiko. Cek toggle suara + status jeda; bila klip belum ada,
     * fallback TTS. Tidak pernah throw.
     */
    fun playEvent(
        context: Context,
        event: KikoVoiceEvent,
        force: Boolean = false,
    ) {
        val appContext = context.applicationContext
        ensureInitialized(appContext)
        CoroutineScope(Dispatchers.IO).launch {
            if (!isVoiceAllowed(appContext)) return@launch
            mainHandler.post {
                runCatching {
                    player?.play(event, force = force)
                }.onFailure { Log.w(TAG, "playEvent gagal: ${it.message}") }
            }
        }
    }

    /** Putar suara peringatan WARNING sesuai penyebab (dipakai hook OverlayService). */
    fun playWarning(
        context: Context,
        reason: com.jagamata.app.detection.RiskReason?,
    ) {
        val event = KikoVoiceEvent.fromRiskReason(reason) ?: KikoVoiceEvent.TOO_CLOSE
        playEvent(context, event)
    }

    /**
     * Free-form TTS (kompatibel API lama). Prefer [playEvent] bila ada event.
     */
    fun speak(
        context: Context,
        message: String,
        force: Boolean = false,
    ) {
        val appContext = context.applicationContext
        ensureInitialized(appContext)
        CoroutineScope(Dispatchers.IO).launch {
            if (!isVoiceAllowed(appContext)) return@launch
            mainHandler.post { speakTts(appContext, message, force) }
        }
    }

    /** Peringatan jarak terlalu dekat. */
    fun speakWarningClose(context: Context) {
        playEvent(context, KikoVoiceEvent.TOO_CLOSE, force = true)
    }

    /** Peringatan ruangan terlalu redup/gelap. */
    fun speakWarningDark(context: Context) {
        playEvent(context, KikoVoiceEvent.LOW_LIGHT, force = true)
    }

    /** Peringatan istirahat 20-20-20. */
    fun speakBreak202020(context: Context) {
        playEvent(context, KikoVoiceEvent.BREAK_START, force = true)
    }

    /** Konfirmasi kembali ke posisi aman. */
    fun speakSafe(context: Context) {
        playEvent(context, KikoVoiceEvent.BACK_TO_SAFE)
    }

    /** Sapaan sesuai waktu (panggil dari Beranda bila mood #11 di-hook). */
    fun speakGreeting(context: Context) {
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        val event =
            when {
                hour in 5..10 -> KikoVoiceEvent.GREETING_MORNING
                hour in 11..14 -> KikoVoiceEvent.GREETING_NOON
                hour in 15..18 -> KikoVoiceEvent.GREETING_EVENING
                else -> KikoVoiceEvent.GREETING_NIGHT
            }
        playEvent(context, event)
    }

    /** Klip / TTS untuk streak naik (panggil dari Beranda/Rewards bila di-hook). */
    fun speakStreakReward(context: Context) {
        playEvent(context, KikoVoiceEvent.STREAK_REWARD, force = true)
    }

    fun stop() {
        player?.stop()
        tts?.stop()
    }

    /** Lepas SoundPool + TTS (panggil saat service berhenti — anti-leak). */
    fun shutdown() {
        player?.release()
        player = null
        tts?.stop()
        tts?.shutdown()
        tts = null
        isReady = false
    }

    // ------------------------------------------------------------- internals

    private fun ensureInitialized(context: Context) {
        if (player == null || tts == null) {
            initialize(context)
        }
    }

    /** Toggle suara OFF atau pemantauan dijeda → diam (tanpa throw). */
    private suspend fun isVoiceAllowed(context: Context): Boolean {
        return try {
            val settings = SettingsRepository(context)
            val enabled = settings.voiceEnabled.first()
            if (!enabled) return false
            // Jeda pemantauan (poin #3): in-memory dulu, lalu persist.
            if (DetectionForegroundService.pausedSinceEpochMs.value > 0L) return false
            val pause = settings.pauseState()
            !pause.isPaused
        } catch (e: Exception) {
            // Gagal baca settings → jangan bunyikan (fail-safe senyap).
            Log.w(TAG, "Gagal cek voice/pause: ${e.message}")
            false
        }
    }

    private fun speakTts(
        context: Context,
        message: String,
        force: Boolean,
    ) {
        if (isReady && tts != null) {
            val utteranceId = "kiko_${System.currentTimeMillis()}"
            tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        } else {
            // Engine belum siap — init sudah berjalan; jangan crash, lewati dulu.
            Log.d(TAG, "TTS belum siap, speak dilewati: force=$force")
            if (tts == null) initialize(context)
        }
    }
}
