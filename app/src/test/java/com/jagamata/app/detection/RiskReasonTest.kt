package com.jagamata.app.detection

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pemetaan (jarak, lux, pitch) → penyebab risiko (poin #1).
 *
 * Ambang default [Thresholds.DEFAULT] = 30 cm / 150 lux / 30° — teks banner
 * harus mengikuti penyebab prioritas, BUKAN selalu teks jarak (regresi bug:
 * 41 cm + 143 lux dulu menampilkan "jaga jarak" padahal penyebabnya cahaya).
 */
class RiskReasonTest {
    private val th = Thresholds.DEFAULT

    @Test
    fun `jarak aman dan lux rendah menghasilkan LOW_LIGHT`() {
        // 41 cm = zona aman (> ambang 30), 143 lux < 150 → penyebab hanya cahaya.
        val reasons = riskReasons(distanceCm = 41f, lux = 143f, pitchDeg = 10f, th = th)
        assertEquals(setOf(RiskReason.LOW_LIGHT), reasons)
        assertEquals(
            "teks harus cahaya, bukan jarak",
            RiskReason.LOW_LIGHT,
            primaryReason(distanceCm = 41f, lux = 143f, pitchDeg = 10f, th = th),
        )
    }

    @Test
    fun `semua aman menghasilkan kosong dan primary null`() {
        // Jarak >= zona aman, lux di atas ambang, pitch di bawah ambang.
        val reasons = riskReasons(distanceCm = 60f, lux = 300f, pitchDeg = 5f, th = th)
        assertTrue(reasons.isEmpty())
        assertNull(primaryReason(distanceCm = 60f, lux = 300f, pitchDeg = 5f, th = th))
    }

    @Test
    fun `prioritas DISTANCE lebih tinggi dari POSTURE dan LOW_LIGHT`() {
        // Ketiga penyebab aktif → DISTANCE.
        assertEquals(
            setOf(RiskReason.DISTANCE, RiskReason.LOW_LIGHT, RiskReason.POSTURE),
            riskReasons(distanceCm = 25f, lux = 100f, pitchDeg = 45f, th = th),
        )
        assertEquals(
            RiskReason.DISTANCE,
            primaryReason(distanceCm = 25f, lux = 100f, pitchDeg = 45f, th = th),
        )
        // DISTANCE + LOW_LIGHT (postur aman) → DISTANCE.
        assertEquals(
            RiskReason.DISTANCE,
            primaryReason(distanceCm = 25f, lux = 100f, pitchDeg = 10f, th = th),
        )
        // POSTURE + LOW_LIGHT (jarak aman) → POSTURE.
        assertEquals(
            RiskReason.POSTURE,
            primaryReason(distanceCm = 60f, lux = 100f, pitchDeg = 45f, th = th),
        )
    }

    @Test
    fun `null distance tidak menghasilkan DISTANCE`() {
        val reasons = riskReasons(distanceCm = null, lux = 300f, pitchDeg = 5f, th = th)
        assertFalse(reasons.contains(RiskReason.DISTANCE))
        assertNull(primaryReason(distanceCm = null, lux = 300f, pitchDeg = 5f, th = th))

        // Null distance + gelap → tetap LOW_LIGHT (penyebab lain aktif).
        assertEquals(
            RiskReason.LOW_LIGHT,
            primaryReason(distanceCm = null, lux = 100f, pitchDeg = 5f, th = th),
        )
        // Null distance + postur menunduk → tetap POSTURE.
        assertEquals(
            RiskReason.POSTURE,
            primaryReason(distanceCm = null, lux = 300f, pitchDeg = 45f, th = th),
        )
    }

    @Test
    fun `batas ambang tidak dianggap aktif`() {
        // Tepat di ambang: jarak == closeEnter bukan DISTANCE, lux == ambang bukan
        // LOW_LIGHT, pitch == ambang bukan POSTURE (sama dengan syarat state machine).
        val reasons = riskReasons(distanceCm = 30f, lux = 150f, pitchDeg = 30f, th = th)
        assertTrue(reasons.isEmpty())
    }
}
