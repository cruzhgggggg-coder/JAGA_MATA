package com.jagamata.app.ui.components

/**
 * Pemetaan jarak → ekspresi Kiko untuk zona risiko jarak (banding ketat `<`,
 * konsisten dengan `DetectionStateMachine` yang memakai `distance < closeEnterCm`).
 *
 * - null (wajah tidak terdeteksi) → [KikoExpression.NETRAL]
 * - MERAH (terlalu dekat, `< thresholdCm`) → [KikoExpression.FOKUS_PENGARIS]
 * - KUNING (zona hati-hati, `< thresholdCm + 15f`) → [KikoExpression.FOKUS]
 * - HIJAU (aman) → [KikoExpression.BANGGA]
 *
 * Catat batas: `distanceCm == thresholdCm` TIDAK masuk merah (banding ketat),
 * jadi masuk kuning; `distanceCm == thresholdCm + 15f` tidak lagi `< threshold+15`,
 * jadi masuk hijau.
 */
fun kikoExpressionFor(
    distanceCm: Float?,
    thresholdCm: Float,
): KikoExpression =
    when {
        distanceCm == null -> KikoExpression.NETRAL
        distanceCm < thresholdCm -> KikoExpression.FOKUS_PENGARIS
        distanceCm < thresholdCm + 15f -> KikoExpression.FOKUS
        else -> KikoExpression.BANGGA
    }
