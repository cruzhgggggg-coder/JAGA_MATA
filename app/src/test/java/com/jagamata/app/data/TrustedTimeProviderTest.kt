package com.jagamata.app.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.jagamata.app.data.entity.CheckSnapshot
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

/**
 * Poin #10 — TrustedTimeProvider: anchor NTP, deteksi manipulasi jam,
 * verifikasi snapshot, dan gerbang streak. Logic murni diuji lewat
 * [TrustedTimeMath] + provider dengan fakes (tanpa UDP nyata).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TrustedTimeProviderTest {
    private lateinit var db: AppDatabase
    private val wib: TimeZone = TimeZone.getTimeZone("Asia/Jakarta")
    private val store = FakeAnchorStore()

    private class FakeAnchorStore : TimeAnchorStore {
        var anchor: TimeAnchor? = null

        override suspend fun loadAnchor(): TimeAnchor? = anchor

        override suspend fun saveAnchor(anchor: TimeAnchor) {
            this.anchor = anchor
        }
    }

    @Before
    fun setUp() {
        db =
            Room.inMemoryDatabaseBuilder(
                ApplicationProvider.getApplicationContext(),
                AppDatabase::class.java,
            ).allowMainThreadQueries().build()
        TimeIntegrity.clearTampered()
        store.anchor = null
    }

    @After
    fun tearDown() {
        db.close()
        TimeIntegrity.clearTampered()
    }

    private fun provider(
        anchorStore: TimeAnchorStore = store,
        boot: () -> Int = { 1 },
        elapsed: () -> Long = { 0L },
        systemNow: () -> Long = { 0L },
        network: () -> Boolean = { true },
        sntp: () -> Long? = { null },
    ): TrustedTimeProvider =
        TrustedTimeProvider(
            anchorStore = anchorStore,
            databaseProvider = { db },
            bootCountProvider = boot,
            elapsedProvider = elapsed,
            systemNowProvider = systemNow,
            networkAvailableProvider = network,
            sntpFetch = sntp,
        )

    private fun epochOf(
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
        zone: TimeZone,
    ): Long =
        Calendar
            .getInstance(zone)
            .apply {
                clear()
                set(year, month, day, hour, minute, 0)
            }.timeInMillis

    private fun noonOf(
        dayEpoch: Long,
        zone: TimeZone = wib,
    ): Long = localDayStartMs(dayEpoch, zone) + 12 * 3_600_000L

    private suspend fun insertSnapshot(
        timestampMs: Long,
        verified: Boolean,
        sampleCount: Int = 5,
    ) {
        db.snapshotDao().insert(
            CheckSnapshot(
                timestampMs = timestampMs,
                cycleDurationMs = 60_000,
                sampleCount = sampleCount,
                noFaceCount = 0,
                minDistanceCm = 30f,
                avgDistanceCm = 40f,
                maxDistanceCm = 55f,
                avgLux = 300f,
                maxPitchDeg = 8f,
                violations = "",
                dayEpoch = localDayEpoch(timestampMs, wib),
                verifiedAtMs = if (verified) timestampMs else null,
            ),
        )
    }

    // --------------------------------------------------------------- skenario

    /** 1. Jam HP maju 2 hari: trusted tetap benar, tamper terdeteksi, streak ikut trusted. */
    @Test
    fun jamHPMaju2Hari_trustedTetapValid_tamperTerdeteksi_streakIkutJamTepercaya() =
        runTest {
            val t0 = epochOf(2026, Calendar.JUNE, 15, 12, 0, wib)
            store.anchor = TimeAnchor(utcMs = t0, elapsedMs = 10_000L, bootCount = 1, lastSyncMs = t0)

            val elapsedAfter = 10_000L + 3_600_000L // 1 jam berlalu sejak sync
            val systemFaked = t0 + 2 * DAY_MS // jam HP dimajukan 2 hari
            var elapsed = elapsedAfter
            var system = systemFaked
            val clock =
                provider(
                    boot = { 1 },
                    elapsed = { elapsed },
                    systemNow = { system },
                )
            clock.ensureAnchorLoaded()

            // Anchor valid (boot cocok, usia 1 jam < 24 jam) → trusted independen jam HP.
            assertTrue(clock.isTrusted())
            val trusted = clock.now()
            assertEquals(t0 + 3_600_000L, trusted)

            // Selisih 2 hari > 5 menit → tamper terdeteksi (isTrusted TIDAK turun).
            assertTrue(TrustedTimeMath.isTampered(systemFaked, trusted))
            assertTrue(clock.evaluateIntegrity())
            assertTrue(TimeIntegrity.tampered.value)
            assertTrue(clock.isTrusted())

            // Streak memakai jam tepercaya, bukan jam sistem:
            // data hari tepercaya D → 1; bila memakai jam sistem (D+2) → 0.
            insertSnapshot(noonOf(localDayEpoch(trusted, wib)), verified = true)
            val stats = StatsRepository(db, clock)
            assertEquals(1, stats.consecutiveActiveDays())
            assertEquals(0, stats.consecutiveActiveDays(nowMs = systemFaked))
        }

    /** 2. Offline tanpa anchor: isTrusted false; snapshot NULL verifikasi tidak dihitung ke streak. */
    @Test
    fun offlineTanpaAnchor_isTrustedFalse_snapshotNullTidakHitungStreak() =
        runTest {
            var elapsed = 1_000L
            var system = epochOf(2026, Calendar.JUNE, 15, 12, 0, wib)
            val clock =
                provider(
                    elapsed = { elapsed },
                    systemNow = { system },
                    network = { false },
                )
            clock.ensureAnchorLoaded()
            assertFalse(clock.isTrusted())

            val today = localDayEpoch(system, wib)
            insertSnapshot(noonOf(today), verified = false)
            val stats = StatsRepository(db, clock)
            // Belum terverifikasi → hari tidak dihitung.
            assertEquals(0, stats.consecutiveActiveDays())
            assertEquals(1, stats.pendingVerificationDays())

            // Kontras: baris terverifikasi pada hari yang sama dihitung.
            db.snapshotDao().deleteAll()
            insertSnapshot(noonOf(today), verified = true)
            assertEquals(1, stats.consecutiveActiveDays())
            assertEquals(0, stats.pendingVerificationDays())
        }

    /** 3. Reboot: bootCount berubah → anchor invalid → isTrusted false sampai sync ulang. */
    @Test
    fun rebootBootCountBeda_anchorInvalid_sampaiSyncUlang() =
        runTest {
            val t0 = epochOf(2026, Calendar.JUNE, 15, 12, 0, wib)
            store.anchor = TimeAnchor(utcMs = t0, elapsedMs = 10_000L, bootCount = 1, lastSyncMs = t0)

            var elapsed = 50_000L
            var system = t0 + 40_000L
            var sntpResult: Long? = null
            // perangkat reboot: bootCount sekarang 2
            val clock =
                provider(
                    boot = { 2 },
                    elapsed = { elapsed },
                    systemNow = { system },
                    sntp = { sntpResult },
                )
            clock.ensureAnchorLoaded()

            // Anchor lama (boot 1) tidak valid untuk boot 2 → gagal sampai sync.
            assertFalse(clock.isTrusted())
            assertEquals(system, clock.now())

            // Sync ulang saat online → anchor boot 2 → trusted lagi.
            val t1 = t0 + 60_000L
            sntpResult = t1
            elapsed = 60_000L
            system = t1
            assertTrue(clock.syncIfOnline())
            assertTrue(clock.isTrusted())
            assertEquals(t1, clock.now())
        }

    /** 4. Jam HP mundur: trusted tetap maju (elapsed-based); streak tidak ikut jam sistem. */
    @Test
    fun jamHPMundur_trustedTetapMaju_streakTidakIkutJamSistem() =
        runTest {
            val t0 = epochOf(2026, Calendar.JUNE, 15, 12, 0, wib)
            store.anchor = TimeAnchor(utcMs = t0, elapsedMs = 10_000L, bootCount = 1, lastSyncMs = t0)

            var elapsed = 10_000L + 7_200_000L // 2 jam setelah sync
            var system = t0 - 2 * DAY_MS // jam HP dimundurkan 2 hari
            val clock =
                provider(
                    elapsed = { elapsed },
                    systemNow = { system },
                )
            clock.ensureAnchorLoaded()

            assertTrue(clock.isTrusted())
            val trusted = clock.now()
            assertEquals(t0 + 7_200_000L, trusted)
            assertTrue(trusted > t0) // trusted maju mengikuti elapsed, bukan jam sistem
            assertTrue(TrustedTimeMath.isTampered(system, trusted))
            assertTrue(clock.evaluateIntegrity())
            assertTrue(TimeIntegrity.tampered.value)

            // Streak dihitung dari hari tepercaya (D), bukan hari sistem mundur (D-2).
            insertSnapshot(noonOf(localDayEpoch(trusted, wib)), verified = true)
            val stats = StatsRepository(db, clock)
            assertEquals(1, stats.consecutiveActiveDays())
            assertEquals(0, stats.consecutiveActiveDays(nowMs = system))
        }

    /** 5. Sync sukses + boot cocok: snapshot NULL pada rentang tepercaya terverifikasi (1 query). */
    @Test
    fun syncSuksesBootCocok_snapshotNullTerverifikasiDalamWindow() =
        runTest {
            val t1 = epochOf(2026, Calendar.JUNE, 15, 12, 0, wib) // waktu jaringan saat sync (siang)
            var elapsed = 50_000L
            var system = t1
            var sntpResult: Long? = null
            val clock =
                provider(
                    boot = { 1 },
                    elapsed = { elapsed },
                    systemNow = { system },
                    sntp = { sntpResult },
                )
            clock.ensureAnchorLoaded()
            assertFalse(clock.isTrusted()) // belum pernah sync

            // Dua baris belum terverifikasi: satu di masa lalu (sah), satu "besok" (jam dipalsukan ke depan).
            val pastTs = t1 - 3_600_000L // 1 jam sebelum sync → hari yang sama (siang-1 jam)
            val futureTs = t1 + DAY_MS
            insertSnapshot(pastTs, verified = false)
            insertSnapshot(futureTs, verified = false)

            // Sync sukses: bootCount cocok (1) → anchor valid + verifikasi retroaktif.
            sntpResult = t1
            elapsed = 50_000L
            system = t1
            assertTrue(clock.syncIfOnline())
            assertTrue(clock.isTrusted())
            assertEquals(t1, clock.now())

            val rows = db.snapshotDao().getAll().associateBy { it.timestampMs }
            val pastRow = rows[pastTs]
            val futureRow = rows[futureTs]
            assertNotNull(pastRow)
            assertNotNull(futureRow)
            // Window: timestamp <= trustedNow terisi; masa depan tetap NULL.
            assertNotNull(pastRow?.verifiedAtMs)
            assertNull(futureRow?.verifiedAtMs)
            assertTrue(TrustedTimeMath.withinVerificationWindow(pastTs, t1))
            assertFalse(TrustedTimeMath.withinVerificationWindow(futureTs, t1))

            // Hari past (sama dengan hari tepercaya) kini masuk streak.
            val stats = StatsRepository(db, clock)
            assertEquals(1, stats.consecutiveActiveDays())
            assertEquals(0, stats.pendingVerificationDays()) // baris masa depan bukan "hari menunggu" (hari > today)
        }

    // ----------------------------------------------------- unit murni (tanpa Android)

    @Test
    fun anchorValid_usiaLebih24JamGagal() {
        val anchor = TimeAnchor(utcMs = 1_000L, elapsedMs = 100L, bootCount = 3, lastSyncMs = 1_000L)
        assertTrue(TrustedTimeMath.isAnchorValid(anchor, 3, 100L + TrustedTimeMath.MAX_ANCHOR_AGE_MS))
        assertFalse(TrustedTimeMath.isAnchorValid(anchor, 3, 100L + TrustedTimeMath.MAX_ANCHOR_AGE_MS + 1))
        assertFalse(TrustedTimeMath.isAnchorValid(anchor, 3, 50L)) // elapsed menyusut → fail-safe
        assertFalse(TrustedTimeMath.isAnchorValid(null, 3, 100L))
    }

    @Test
    fun isTampered_ambang5Menit() {
        assertFalse(TrustedTimeMath.isTampered(1_000L, 1_000L + 5 * 60_000L))
        assertTrue(TrustedTimeMath.isTampered(1_000L, 1_000L + 5 * 60_000L + 1))
        assertTrue(TrustedTimeMath.isTampered(1_000L, 1_000L - 5 * 60_000L - 1))
    }

    companion object {
        private const val DAY_MS = 86_400_000L
    }
}
