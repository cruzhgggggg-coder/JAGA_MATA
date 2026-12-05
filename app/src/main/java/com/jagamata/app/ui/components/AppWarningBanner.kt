package com.jagamata.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jagamata.app.R
import com.jagamata.app.detection.RiskReason
import com.jagamata.app.service.DetectionForegroundService
import com.jagamata.app.service.OverlayService
import com.jagamata.app.ui.theme.Sunny

/**
 * Banner peringatan in-app (poin #1): dipasang sebagai slot teratas di
 * MainActivity sehingga mendorong konten ke bawah â€” tidak menutupi judul
 * halaman seperti system overlay. Tinggi auto (wrap), kuning sesuai token
 * Sunny; teks mengikuti penyebab risiko ([RiskReason]).
 */
@Composable
fun AppWarningBanner(
    state: OverlayService.RiskBannerState?,
    modifier: Modifier = Modifier,
) {
    if (state == null || !state.visible) return
    val text =
        when (state.reason) {
            RiskReason.LOW_LIGHT -> stringResource(R.string.risk_low_light)
            RiskReason.POSTURE -> stringResource(R.string.risk_posture)
            // DISTANCE dan null (zona waspada jarak tanpa penyebab lain) â†’ teks jarak.
            RiskReason.DISTANCE, null ->
                stringResource(
                    R.string.overlay_warning_text,
                    DetectionForegroundService.activeThresholds.closeEnterCm.toInt(),
                )
        }
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .background(Sunny)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            color = MaterialTheme.colorScheme.onBackground,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
        )
    }
}
