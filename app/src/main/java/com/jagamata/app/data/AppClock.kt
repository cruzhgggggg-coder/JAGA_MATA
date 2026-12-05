package com.jagamata.app.data

import com.jagamata.app.BuildConfig
import java.util.TimeZone

/**
 * Sumber waktu untuk tanggal/streak/rollup (poin #9).
 *
 * KEPUTUSAN zona waktu: memakai [TimeZone] (bukan `java.time.ZoneId`)
 * agar konsisten dengan [localDayEpoch] (DayKeys) dan aman di minSdk 24
 * tanpa core-library desugaring.
 *
 * [isTrusted] saat ini selalu false pada implementasi default —
 * hardening anti-manipulasi jam (TrustedTimeProvider) ada di poin #10.
 */
interface AppClock {
    /** Epoch millis "sekarang" menurut clock ini. */
    fun now(): Long

    /** Zona lokal untuk menghitung hari kalender dari [now]. */
    fun zone(): TimeZone

    /** true bila waktu berasal dari sumber tepercaya (poin #10); #9 belum memakai ini untuk memblokir streak. */
    fun isTrusted(): Boolean
}

/** Clock produksi: jam sistem HP. */
class SystemAppClock : AppClock {
    override fun now(): Long = System.currentTimeMillis()

    override fun zone(): TimeZone = TimeZone.getDefault()

    override fun isTrusted(): Boolean = false
}

/**
 * Offset Time Travel — hanya ditulis dari DebugGallery (ter-gate BuildConfig.DEBUG).
 * Tidak dipersist; proses baru kembali ke 0. [SystemAppClock] tidak membaca offset ini.
 */
object DebugTimeOffset {
    @Volatile
    var offsetMs: Long = 0L
}

/**
 * Clock uji manual: membungkus clock dasar + [DebugTimeOffset].
 * Saat offset 0 (default), perilaku identik dengan clock dasar.
 * Dipakai UI/worker hanya lewat [appClock] pada build DEBUG.
 */
class DebugClock(
    private val base: AppClock = SystemAppClock(),
) : AppClock {
    override fun now(): Long = base.now() + DebugTimeOffset.offsetMs

    override fun zone(): TimeZone = base.zone()

    override fun isTrusted(): Boolean = base.isTrusted()
}

// Instans stabil — default param Compose/ViewModel tidak boleh membuat clock baru
// tiap recomposition (LaunchedEffect(clock) akan reload tanpa henti).
private val sharedSystemClock: AppClock = SystemAppClock()
private val sharedDebugClock: AppClock = DebugClock()

/**
 * Factory clock default untuk UI / ViewModel / worker:
 * - DEBUG → [DebugClock] (mengikuti Time Travel bila offset di-set)
 * - release → [SystemAppClock] (offset debug tidak pernah dibaca)
 *
 * Mengembalikan instans stabil agar identitas clock tidak berubah tiap recomposition.
 */
fun appClock(): AppClock =
    if (BuildConfig.DEBUG) {
        sharedDebugClock
    } else {
        sharedSystemClock
    }
