package com.jagamata.app.service

/**
 * Event suara Kiko (poin #6) — dipakai [KikoVoicePlayer] untuk memilih klip
 * pra-rekam di `res/raw` (`kiko_<event>_<n>`) atau teks cadangan TTS.
 *
 * Variasi klip per event: 2–3 baris di `tools/kiko_lines.csv`.
 */
enum class KikoVoiceEvent {
    /** Terlalu dekat layar (warning DISTANCE / overlay BLOCKED). */
    TOO_CLOSE,

    /** Kembali ke zona aman setelah warning/blocked. */
    BACK_TO_SAFE,

    /** Ruangan terlalu gelap (warning LOW_LIGHT). */
    LOW_LIGHT,

    /** Postur menunduk (warning POSTURE). */
    BAD_POSTURE,

    /** Mulai istirahat 20-20-20. */
    BREAK_START,

    /** Selesai istirahat 20-20-20. */
    BREAK_END,

    /** Streak / hadiah naik (#11). */
    STREAK_REWARD,

    /** Sapaan pagi. */
    GREETING_MORNING,

    /** Sapaan siang. */
    GREETING_NOON,

    /** Sapaan sore. */
    GREETING_EVENING,

    /** Sapaan malam. */
    GREETING_NIGHT,
    ;

    companion object {
        /**
         * Nama resource mentah untuk variasi [variation1Based] (1-based, sesuai
         * kolom `variasi` di CSV): `kiko_too_close_1`, dst.
         */
        fun resourceName(
            event: KikoVoiceEvent,
            variation1Based: Int,
        ): String {
            val slug = event.name.lowercase().replace('-', '_')
            return "kiko_${slug}_$variation1Based"
        }

        /** Mapping penyebab warning → event suara (null = tanpa suara event). */
        fun fromRiskReason(reason: com.jagamata.app.detection.RiskReason?): KikoVoiceEvent? =
            when (reason) {
                com.jagamata.app.detection.RiskReason.DISTANCE -> TOO_CLOSE
                com.jagamata.app.detection.RiskReason.LOW_LIGHT -> LOW_LIGHT
                com.jagamata.app.detection.RiskReason.POSTURE -> BAD_POSTURE
                null -> null
            }

        /**
         * Pilih indeks variasi berikutnya tanpa mengulang [lastIndex] dua kali
         * berturut-turut. [count] = jumlah variasi tersedia (>= 1).
         * Mengembalikan indeks 0-based dalam `0 until count`.
         */
        fun nextClipIndex(
            lastIndex: Int,
            count: Int,
            random: kotlin.random.Random,
        ): Int {
            require(count >= 1) { "count harus >= 1, dapat $count" }
            if (count == 1) return 0
            if (lastIndex < 0 || lastIndex >= count) return random.nextInt(count)
            // Pilih dari count-1 kandidat, lalu remap agar melewati lastIndex.
            var pick = random.nextInt(count - 1)
            if (pick >= lastIndex) pick++
            return pick
        }

        /**
         * Teks cadangan TTS (engine bawaan) bila klip pra-rekam belum ada.
         * Gaya ramah anak, selaras dengan strings.xml Kiko.
         */
        fun fallbackSpeakText(event: KikoVoiceEvent): String =
            when (event) {
                TOO_CLOSE -> "Ups! Mundur sedikit yuk, layarnya terlalu dekat dengan matamu!"
                BACK_TO_SAFE -> "Nah, pintar! Jaraknya sudah aman lagi."
                LOW_LIGHT -> "Wah, ruangannya agak redup nih! Nyalakan lampu yang terang ya!"
                BAD_POSTURE -> "Duduk tegak ya, jangan terlalu menunduk!"
                BREAK_START -> "Hebat! Sudah waktunya istirahat. Lihat benda yang jauh sebentar ya!"
                BREAK_END -> "Selesai istirahatnya! Yuk lanjut aktivitas dengan semangat."
                STREAK_REWARD -> "Wah, streak-mu bertambah lagi! Kiko bangga padamu, hebat!"
                GREETING_MORNING -> "Selamat pagi! Kiko siap jaga matamu hari ini, ya!"
                GREETING_NOON -> "Selamat siang! Jangan lupa jaga jaraknya ya."
                GREETING_EVENING -> "Selamat sore! Matamu sudah lelah seharian, istirahat sebentar ya."
                GREETING_NIGHT -> "Selamat malam! Sudah waktunya istirahat, matamu butuh tidur."
            }

        /**
         * Mode pemutaran dari hasil resolve resource: id 0 = tidak ada di res/raw
         * → pakai TTS cadangan (tanpa throw).
         */
        fun playbackMode(resourceId: Int): PlaybackMode = if (resourceId == 0) PlaybackMode.TTS_FALLBACK else PlaybackMode.CLIP
    }
}

/** Hasil resolve klip: mainkan file, atau jatuh ke TTS bawaan. */
enum class PlaybackMode {
    CLIP,
    TTS_FALLBACK,
}
