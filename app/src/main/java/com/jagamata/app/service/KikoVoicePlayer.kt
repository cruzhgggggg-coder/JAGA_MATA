package com.jagamata.app.service

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.SoundPool
import android.os.Build
import android.util.Log
import kotlin.random.Random

/**
 * Pemutar klip pra-rekam Kiko (poin #6) — SoundPool + fallback TTS bawaan.
 *
 * - Memuat `res/raw/kiko_<event>_<n>` bila ada; jika tidak ada / gagal load,
 *   jatuh ke [TtsFallback] tanpa crash.
 * - Variasi dipilih acak tanpa mengulang indeks yang sama dua kali berturut
 *   ([KikoVoiceEvent.nextClipIndex]).
 * - Audio focus: USAGE_ASSISTANCE_SONIFICATION + GAIN_TRANSIENT_MAY_DUCK (API≥26).
 * - Pemanggil wajib memeriksa toggle suara + status jeda (lihat [KikoVoiceHelper]).
 *
 * Lifecycle: [initialize] saat service mulai, [release] saat berhenti.
 */
class KikoVoicePlayer(
    private val context: Context,
) {
    /** Abstraksi TTS agar logika player bisa diuji tanpa engine Android. */
    fun interface TtsFallback {
        fun speak(
            text: String,
            force: Boolean,
        )
    }

    private val appContext: Context = context.applicationContext
    private var soundPool: SoundPool? = null
    private val soundIds = mutableMapOf<String, Int>() // resource name → soundId
    private val lastIndices = mutableMapOf<KikoVoiceEvent, Int>()
    private var loaded = false
    private var released = false
    private var tts: TtsFallback? = null
    private val random: Random = Random.Default

    private var audioManager: AudioManager? = null
    private var focusRequest: AudioFocusRequest? = null
    private var lastSpokenAtMs: Long = 0L

    fun setTtsFallback(fallback: TtsFallback?) {
        tts = fallback
    }

    /** Muat semua klip yang tersedia (async load SoundPool). Idempoten. */
    fun initialize() {
        if (released || loaded) return
        val attrs =
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        soundPool =
            SoundPool.Builder()
                .setMaxStreams(2)
                .setAudioAttributes(attrs)
                .build()
        audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // Android 16 (SDK 36): AudioFocusRequest.build() melempar IllegalStateException
            // bila DELAY_OK / pause-on-duck dipasang tanpa OnAudioFocusChangeListener.
            // Klip Kiko pendek → delayed focus tidak diperlukan; listener no-op
            // tetap dipasang agar GAIN_TRANSIENT_MAY_DUCK valid di semua OEM.
            focusRequest =
                try {
                    AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                        .setAudioAttributes(attrs)
                        .setOnAudioFocusChangeListener { /* no-op: klip pendek, tidak perlu reaksi */ }
                        .build()
                } catch (t: Throwable) {
                    Log.w(TAG, "AudioFocusRequest gagal dibuat: ${t.message}")
                    null
                }
        }
        preloadClips()
        loaded = true
    }

    private fun preloadClips() {
        val pool = soundPool ?: return
        for (event in KikoVoiceEvent.values()) {
            var n = 1
            while (n <= MAX_VARIATIONS) {
                val name = KikoVoiceEvent.resourceName(event, n)
                val resId = resolveRawResId(name)
                if (resId == 0) break
                val soundId = pool.load(appContext, resId, 1)
                if (soundId != 0) {
                    soundIds[name] = soundId
                }
                n++
            }
        }
        Log.i(TAG, "KikoVoicePlayer load ${soundIds.size} klip pra-rekam")
    }

    private fun resolveRawResId(name: String): Int = appContext.resources.getIdentifier(name, "raw", appContext.packageName)

    /**
     * Putar event. [force] = lewati throttle internal (mis. BREAK_START).
     * Tidak throw — bila klip tidak ada, gunakan TTS cadangan.
     */
    fun play(
        event: KikoVoiceEvent,
        force: Boolean = false,
    ): Boolean {
        if (released) return false
        if (!loaded) initialize()
        if (!force && !shouldSpeak()) return false
        acquireFocus()
        return tryPlayClip(event) || tryTts(event, force)
    }

    private fun shouldSpeak(): Boolean {
        val now = android.os.SystemClock.elapsedRealtime()
        if (lastSpokenAtMs != 0L && now - lastSpokenAtMs < MIN_INTERVAL_MS) return false
        lastSpokenAtMs = now
        return true
    }

    private fun tryPlayClip(event: KikoVoiceEvent): Boolean {
        val pool = soundPool ?: return false
        val available =
            (1..MAX_VARIATIONS)
                .map { n -> KikoVoiceEvent.resourceName(event, n) }
                .filter { soundIds.containsKey(it) }
        if (available.isEmpty()) return false

        val lastIndex = lastIndices[event] ?: -1
        val count = available.size
        val idx = KikoVoiceEvent.nextClipIndex(lastIndex, count, random)
        lastIndices[event] = idx
        val name = available[idx]
        val soundId = soundIds[name] ?: return false
        return try {
            val stream = pool.play(soundId, 1f, 1f, 1, 0, 1f)
            stream != 0
        } catch (e: Exception) {
            Log.w(TAG, "Gagal play klip $name: ${e.message}")
            false
        }
    }

    private fun tryTts(
        event: KikoVoiceEvent,
        force: Boolean,
    ): Boolean {
        val fallback = tts ?: return false
        return try {
            fallback.speak(KikoVoiceEvent.fallbackSpeakText(event), force)
            true
        } catch (e: Exception) {
            Log.w(TAG, "TTS fallback gagal: ${e.message}")
            false
        }
    }

    private fun acquireFocus() {
        val am = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = focusRequest ?: return
            am.requestAudioFocus(req)
        } else {
            @Suppress("DEPRECATION")
            am.requestAudioFocus(
                null,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK,
            )
        }
    }

    private fun abandonFocus() {
        val am = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { am.abandonAudioFocusRequest(it) }
        } else {
            @Suppress("DEPRECATION")
            am.abandonAudioFocus(null)
        }
    }

    fun stop() {
        soundPool?.autoPause()
        abandonFocus()
    }

    /** Lepas SoundPool & focus — panggil saat service berhenti (anti-leak). */
    fun release() {
        if (released) return
        released = true
        soundPool?.release()
        soundPool = null
        soundIds.clear()
        lastIndices.clear()
        abandonFocus()
        loaded = false
    }

    /** Jumlah klip yang berhasil dimuat (diagnostic). */
    fun loadedClipCount(): Int = soundIds.size

    companion object {
        private const val TAG = "KikoVoicePlayer"
        private const val MAX_VARIATIONS = 3
        private const val MIN_INTERVAL_MS = 1_000L

        /** Nama resource (unit test tanpa Android). */
        fun resourceName(
            event: KikoVoiceEvent,
            variation1Based: Int,
        ): String = KikoVoiceEvent.resourceName(event, variation1Based)

        /** Mode pemutaran dari resource id (murni, unit test). */
        fun playbackMode(resourceId: Int): PlaybackMode = KikoVoiceEvent.playbackMode(resourceId)

        /**
         * Indeks variasi tanpa repeat dua kali berturut (murni, unit test).
         * Alias [KikoVoiceEvent.nextClipIndex].
         */
        fun nextClipIndex(
            lastIndex: Int,
            count: Int,
            random: Random = Random.Default,
        ): Int = KikoVoiceEvent.nextClipIndex(lastIndex, count, random)
    }
}
