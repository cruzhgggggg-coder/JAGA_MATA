package com.jagamata.app.detection

/**
 * Penyebab risiko pada level WARNING (poin #1) — dipakai untuk memilih teks
 * banner yang sesuai kondisi nyata (bukan selalu teks jarak).
 */
enum class RiskReason {
    DISTANCE,
    LOW_LIGHT,
    POSTURE,
    ;

    companion object {
        /** Urutan prioritas tampil: DISTANCE > POSTURE > LOW_LIGHT. */
        val PRIORITY: List<RiskReason> = listOf(DISTANCE, POSTURE, LOW_LIGHT)
    }
}

/**
 * Hitung semua penyebab risiko aktif dari satu sampel terhadap [th]:
 * - jarak < [Thresholds.closeEnterCm] → [RiskReason.DISTANCE]
 * - lux < [Thresholds.lux] → [RiskReason.LOW_LIGHT]
 * - pitch > [Thresholds.pitchDeg] → [RiskReason.POSTURE]
 *
 * `null` pada salah satu nilai = fitur tidak terdeteksi → penyebab terkait
 * TIDAK dianggap aktif (US-03: null bukan 0).
 */
fun riskReasons(
    distanceCm: Float?,
    lux: Float?,
    pitchDeg: Float?,
    th: Thresholds,
): Set<RiskReason> {
    val reasons = LinkedHashSet<RiskReason>()
    if (distanceCm != null && distanceCm < th.closeEnterCm) reasons += RiskReason.DISTANCE
    if (lux != null && lux < th.lux) reasons += RiskReason.LOW_LIGHT
    if (pitchDeg != null && pitchDeg > th.pitchDeg) reasons += RiskReason.POSTURE
    return reasons
}

/**
 * Penyebab dengan prioritas tertinggi ([RiskReason.PRIORITY]: DISTANCE >
 * POSTURE > LOW_LIGHT), atau `null` bila tidak ada penyebab aktif —
 * dipakai OverlayService/MainActivity untuk memilih teks banner.
 */
fun primaryReason(
    distanceCm: Float?,
    lux: Float?,
    pitchDeg: Float?,
    th: Thresholds,
): RiskReason? = RiskReason.PRIORITY.firstOrNull { it in riskReasons(distanceCm, lux, pitchDeg, th) }
