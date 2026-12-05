package com.jagamata.app.ui.navigation

/**
 * Mesin keputusan gerbang rute orang tua (DEV-37) — murni Kotlin, tanpa dependensi
 * Android/Compose supaya bisa diuji di JVM unit test.
 *
 * Aturannya:
 * - Rute di [GATED_ROUTES] hanya bisa dibuka saat [unlocked]; jika belum, tujuan
 *   disimpan ke [pending] dan caller diarahkan ke [Routes.KUNCI].
 * - Unlock menandai sesi terbuka dan mengembalikan tujuan tertunda (jika ada).
 * - [lock] menutup sesi (unlocked=false) tanpa menyentuh [pending].
 * - Relock saat meninggalkan area ortu ke rute anak: lihat
 *   [shouldLockOnDestinationChange] (POINT 2).
 * - [onAppBackground] mengunci sesi SEGERA (spec POINT 2 — menang aturan lama
 *   T4/DEV-37 "unlock bertahan <5 menit di background"). [onAppForeground] timeout
 *   dipertahankan agar minimal, meski praktisnya sudah tidak tercapai di produksi.
 */
class ParentGate {
    /** True setelah PIN terverifikasi; false saat terkunci. */
    var unlocked: Boolean = false

    /** Tujuan yang tertunda saat pengguna diarahkan ke [Routes.KUNCI]. */
    var pending: String? = null
        internal set

    /** Waktu terakhir aplikasi masuk latar-belakang (0 = belum pernah). */
    var lastBackgroundAtMs: Long = 0L

    /**
     * T6: true bila hasil kalibrasi sudah pernah tersimpan. Kalibrasi berikutnya
     * berarti kalibrasi-ulang yang bisa membutakan deteksi jarak — wajib PIN.
     * Kalibrasi pertama (setup, focal belum ada) tidak digerbangkan.
     */
    var hasSavedFocal: Boolean = false

    /**
     * Apakah [route] wajib melewati PIN saat sesi terkunci. Mencakup rute mode
     * ortu di [GATED_ROUTES] plus [Routes.KALIBRASI] (kalibrasi-ulang, T6).
     */
    fun requiresGate(route: String): Boolean = route in GATED_ROUTES || (route == Routes.KALIBRASI && hasSavedFocal)

    /**
     * Mengembalikan route yang benar-benar dituju: [route] saat boleh, atau
     * [Routes.KUNCI] sambil menyimpan [pending] untuk rute sensitif yang masih terkunci.
     */
    fun tryNavigate(route: String): String {
        if (!unlocked && requiresGate(route)) {
            pending = route
            return Routes.KUNCI
        }
        return route
    }

    /**
     * Dipanggil setelah PIN berhasil: menandai sesi terbuka dan mengembalikan
     * tujuan tertunda untuk dilanjutkan, atau null jika tidak ada.
     */
    fun onUnlocked(): String? {
        unlocked = true
        return pending.also { pending = null }
    }

    /**
     * POINT 2: tutup sesi orang tua (unlocked=false). [pending] DIPERTAHANKAN —
     * lock murni menutup sesi, bukan membatalkan tujuan tertunda.
     */
    fun lock() {
        unlocked = false
    }

    /**
     * Mencatat waktu aplikasi masuk latar-belakang DAN mengunci sesi segera
     * (spec POINT 2: "Relock juga langsung saat app masuk background (onStop)").
     */
    fun onAppBackground(nowMs: Long = System.currentTimeMillis()) {
        lastBackgroundAtMs = nowMs
        lock()
    }

    /**
     * Dipanggil saat aplikasi kembali ke latar-depan: mencabut unlock bila jeda
     * latar-belakang melebihi [timeoutMs]. Sesi yang belum pernah di-background
     * ([lastBackgroundAtMs] == 0) tidak pernah di-relock.
     */
    fun onAppForeground(
        nowMs: Long = System.currentTimeMillis(),
        timeoutMs: Long = DEFAULT_TIMEOUT_MS,
    ) {
        if (unlocked && lastBackgroundAtMs > 0L && nowMs - lastBackgroundAtMs > timeoutMs) {
            unlocked = false
            pending = null
        }
    }

    companion object {
        /**
         * Rute yang wajib melewati PIN orang tua. TERMASUK turunan dashboard:
         * [Routes.STATISTIK] dan [Routes.REPORT] (layar data ortu — keputusan
         * POINT 2: ikut terkunci saat sesi terkunci).
         */
        val GATED_ROUTES: Set<String> =
            setOf(Routes.SETTINGS, Routes.DELETE_DATA, Routes.DASHBOARD, Routes.STATISTIK, Routes.REPORT)

        /** Rute anak — meninggalkan area ortu menuju rute ini mengunci sesi. */
        val CHILD_ROUTES: Set<String> = setOf(Routes.BERANDA, Routes.PANTAU_LIVE, Routes.HADIAH)

        /**
         * Area orang tua: [GATED_ROUTES] plus turunannya (sub-menu dashboard/
         * settings yang bukan rute anak). Transisi dari sini ke [CHILD_ROUTES]
         * memicu [lock].
         */
        val PARENT_AREA_ROUTES: Set<String> =
            GATED_ROUTES +
                setOf(Routes.PRIVACY, Routes.PROFIL_ANAK, Routes.IZIN, Routes.KALIBRASI)

        /**
         * POINT 2: true bila transisi navigasi `from` → `to` harus mengunci sesi
         * orang tua — yaitu saat meninggalkan rute area ortu ([PARENT_AREA_ROUTES],
         * termasuk keturunan rute gerbang) menuju rute anak ([CHILD_ROUTES]).
         * Pindah antar-rute ortu (mis. DASHBOARD→SETTINGS) TIDAK mengunci.
         * Murni/deterministik supaya bisa di-unit-test tanpa Compose.
         */
        fun shouldLockOnDestinationChange(
            from: String?,
            to: String,
        ): Boolean = from != null && from in PARENT_AREA_ROUTES && to in CHILD_ROUTES

        /** Batas latar-belakang sebelum unlock dicabut (5 menit). */
        const val DEFAULT_TIMEOUT_MS: Long = 5 * 60_000L
    }
}
