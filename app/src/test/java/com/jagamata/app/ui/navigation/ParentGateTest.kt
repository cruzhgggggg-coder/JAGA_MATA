package com.jagamata.app.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit test gerbang rute orang tua (DEV-37). [ParentGate] murni Kotlin — tanpa Compose/Android.
 */
class ParentGateTest {
    private val gate = ParentGate()

    // ——— (a) terkunci → rute sensitif dialihkan ke KUNCI + pending tersimpan ———

    @Test
    fun `rute sensitif saat terkunci dialihkan ke KUNCI dan pending tersimpan`() {
        val target = gate.tryNavigate(Routes.SETTINGS)

        assertEquals(Routes.KUNCI, target)
        assertEquals(Routes.SETTINGS, gate.pending)
        assertFalse(gate.unlocked)
    }

    @Test
    fun `semua rute gerbang saat terkunci menuju KUNCI`() {
        for (route in ParentGate.GATED_ROUTES) {
            val fresh = ParentGate()
            assertEquals(Routes.KUNCI, fresh.tryNavigate(route))
            assertEquals(route, fresh.pending)
        }
    }

    // ——— (b) unlock dengan pending → kembali ke tujuan asli ———

    @Test
    fun `unlock dengan pending mengembalikan tujuan asli`() {
        gate.tryNavigate(Routes.DELETE_DATA)

        val resumed = gate.onUnlocked()

        assertEquals(Routes.DELETE_DATA, resumed)
        assertTrue(gate.unlocked)
        assertNull(gate.pending)
    }

    @Test
    fun `unlock tanpa pending mengembalikan null`() {
        assertNull(gate.onUnlocked())
        assertTrue(gate.unlocked)
    }

    @Test
    fun `rute sensitif setelah unlock langsung menuju tujuan`() {
        gate.onUnlocked()

        assertEquals(Routes.DASHBOARD, gate.tryNavigate(Routes.DASHBOARD))
        assertNull(gate.pending)
    }

    // ——— (c) auto-relock: latar-belakang mengunci SEGERA (spec POINT 2) ———

    @Test
    fun `latar-belakang langsung mengunci sesi`() {
        gate.onUnlocked()

        gate.onAppBackground(1_000_000L)

        assertFalse(gate.unlocked)
        assertEquals(Routes.KUNCI, gate.tryNavigate(Routes.DASHBOARD))
    }

    @Test
    fun `foreground setelah jeda lebih dari 5 menit mengunci ulang`() {
        val t0 = 1_000_000L
        gate.onUnlocked()
        gate.onAppBackground(t0)

        gate.onAppForeground(nowMs = t0 + ParentGate.DEFAULT_TIMEOUT_MS + 1)

        assertFalse(gate.unlocked)
    }

    @Test
    fun `tanpa riwayat latar-belakang tidak pernah relock`() {
        gate.onUnlocked()

        gate.onAppForeground(nowMs = ParentGate.DEFAULT_TIMEOUT_MS * 100)

        assertTrue(gate.unlocked)
    }

    // ——— (d) rute non-sensitif tidak diganggu gerbang ———
    // CATAT (POINT 2): STATISTIK & REPORT PINDAH ke gated — tidak ada di daftar ini.

    @Test
    fun `rute non-sensitif saat terkunci tetap lolos apa adanya`() {
        val nonGated =
            listOf(
                Routes.BERANDA,
                Routes.PANTAU_LIVE,
                Routes.HADIAH,
                Routes.PROFIL_ANAK,
                Routes.ISTIRAHAT,
                Routes.IZIN,
                Routes.KALIBRASI,
                Routes.KUNCI,
                Routes.OVERLAY_DITOLAK,
                Routes.ONBOARDING,
                Routes.PERINGATAN,
            )

        for (route in nonGated) {
            assertEquals(route, gate.tryNavigate(route))
        }
        assertNull(gate.pending)
    }

    // ——— POINT 2 (a): lock() eksplisit menutup sesi ———

    @Test
    fun `unlock lalu lock mengunci ulang sesi`() {
        gate.onUnlocked()

        gate.lock()

        assertFalse(gate.unlocked)
        assertEquals(Routes.KUNCI, gate.tryNavigate(Routes.DASHBOARD))
    }

    @Test
    fun `lock tidak menghapus tujuan tertunda`() {
        assertEquals(Routes.KUNCI, gate.tryNavigate(Routes.DASHBOARD))
        assertEquals(Routes.DASHBOARD, gate.pending)

        gate.lock()

        assertEquals(Routes.DASHBOARD, gate.pending)
        assertFalse(gate.unlocked)
    }

    // ——— POINT 2 (d): STATISTIK & REPORT kini gated ———

    @Test
    fun `STATISTIK dan REPORT kini digerbangkan saat terkunci`() {
        val fresh = ParentGate()

        assertEquals(Routes.KUNCI, fresh.tryNavigate(Routes.STATISTIK))
        assertEquals(Routes.STATISTIK, fresh.pending)

        assertEquals(Routes.KUNCI, fresh.tryNavigate(Routes.REPORT))
        assertEquals(Routes.REPORT, fresh.pending)
    }

    @Test
    fun `STATISTIK dan REPORT lolos gerbang setelah unlock`() {
        gate.onUnlocked()

        assertEquals(Routes.STATISTIK, gate.tryNavigate(Routes.STATISTIK))
        assertEquals(Routes.REPORT, gate.tryNavigate(Routes.REPORT))
        assertNull(gate.pending)
    }

    // ——— POINT 2 (b): relock saat pindah dari area ortu ke rute anak ———

    @Test
    fun `transisi area ortu ke rute anak memicu shouldLock`() {
        assertTrue(ParentGate.shouldLockOnDestinationChange(Routes.DASHBOARD, Routes.BERANDA))
        assertTrue(ParentGate.shouldLockOnDestinationChange(Routes.STATISTIK, Routes.PANTAU_LIVE))
        assertTrue(ParentGate.shouldLockOnDestinationChange(Routes.SETTINGS, Routes.HADIAH))
        assertTrue(ParentGate.shouldLockOnDestinationChange(Routes.REPORT, Routes.BERANDA))
        assertTrue(ParentGate.shouldLockOnDestinationChange(Routes.PRIVACY, Routes.HADIAH))
    }

    @Test
    fun `pindah antar rute ortu tidak memicu shouldLock`() {
        assertFalse(ParentGate.shouldLockOnDestinationChange(Routes.DASHBOARD, Routes.SETTINGS))
        assertFalse(ParentGate.shouldLockOnDestinationChange(Routes.SETTINGS, Routes.PRIVACY))
        assertFalse(ParentGate.shouldLockOnDestinationChange(Routes.PRIVACY, Routes.DELETE_DATA))
        assertFalse(ParentGate.shouldLockOnDestinationChange(Routes.DASHBOARD, Routes.STATISTIK))
        assertFalse(ParentGate.shouldLockOnDestinationChange(Routes.STATISTIK, Routes.REPORT))
    }

    @Test
    fun `transisi dari null atau antar rute anak tidak memicu shouldLock`() {
        assertFalse(ParentGate.shouldLockOnDestinationChange(null, Routes.BERANDA))
        assertFalse(ParentGate.shouldLockOnDestinationChange(Routes.BERANDA, Routes.PANTAU_LIVE))
        assertFalse(ParentGate.shouldLockOnDestinationChange(Routes.KUNCI, Routes.BERANDA))
    }

    @Test
    fun `unlock lalu simulasi pindah ke rute anak mengunci sesi`() {
        gate.onUnlocked()

        // Simulasi efek navigasi AppNav: DASHBOARD → BERANDA.
        if (ParentGate.shouldLockOnDestinationChange(Routes.DASHBOARD, Routes.BERANDA)) {
            gate.lock()
        }

        assertFalse(gate.unlocked)
        assertEquals(Routes.KUNCI, gate.tryNavigate(Routes.DASHBOARD))
    }

    // ——— POINT 2 (c): navigasi dalam-rute-ortu tetap terbuka ———

    @Test
    fun `unlock lalu pindah dalam area ortu tetap terbuka`() {
        gate.onUnlocked()

        // Simulasi efek navigasi AppNav: DASHBOARD → SETTINGS (tidak lock).
        if (ParentGate.shouldLockOnDestinationChange(Routes.DASHBOARD, Routes.SETTINGS)) {
            gate.lock()
        }

        assertTrue(gate.unlocked)
        assertEquals(Routes.SETTINGS, gate.tryNavigate(Routes.SETTINGS))
        assertNull(gate.pending)
    }
}
