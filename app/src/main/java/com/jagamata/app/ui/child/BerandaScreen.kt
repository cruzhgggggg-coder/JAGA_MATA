package com.jagamata.app.ui.child

import android.provider.Settings
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Dangerous
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.jagamata.app.R
import com.jagamata.app.ui.components.BottomNavBar
import com.jagamata.app.ui.components.BottomNavItem
import com.jagamata.app.ui.components.JagaCard
import com.jagamata.app.ui.components.KikoExpression
import com.jagamata.app.ui.components.KikoImage
import com.jagamata.app.ui.theme.BlueTint
import com.jagamata.app.ui.theme.BlueTintDeep
import com.jagamata.app.ui.theme.Blush
import com.jagamata.app.ui.theme.Coral
import com.jagamata.app.ui.theme.Iris
import com.jagamata.app.ui.theme.Primary
import com.jagamata.app.ui.theme.Sunny
import com.jagamata.app.ui.theme.ZoneSafe
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.random.Random

/**
 * Item tab bottom nav desain (Beranda Â· Pantau Â· Hadiah Â· Orang Tua).
 * Dipakai bersama oleh layar batch B (02, 03, 06).
 */
@Composable
fun jagaBottomNavItems(): List<BottomNavItem> =
    listOf(
        BottomNavItem(stringResource(R.string.bnav_beranda), Icons.Outlined.Home),
        BottomNavItem(stringResource(R.string.bnav_pantau), Icons.Outlined.Visibility),
        BottomNavItem(stringResource(R.string.bnav_hadiah), Icons.Outlined.CardGiftcard),
        BottomNavItem(stringResource(R.string.bnav_orang_tua), Icons.Outlined.People),
    )

/** Kilau bintang 4 sudut desain (path sparkle 11.667). */
@Composable
fun DesignSparkle(
    modifier: Modifier = Modifier,
    color: Color = Sunny,
) {
    Canvas(modifier = modifier) {
        val k = size.minDimension / 11.667f
        val path =
            Path().apply {
                moveTo(5.833f * k, 0f)
                cubicTo(6.3f * k, 3.208f * k, 8.458f * k, 5.367f * k, 11.667f * k, 5.833f * k)
                cubicTo(8.458f * k, 6.3f * k, 6.3f * k, 8.458f * k, 5.833f * k, 11.667f * k)
                cubicTo(5.367f * k, 8.458f * k, 3.208f * k, 6.3f * k, 0f, 5.833f * k)
                cubicTo(3.208f * k, 5.367f * k, 5.367f * k, 3.208f * k, 5.833f * k, 0f)
                close()
            }
        drawPath(path, color)
    }
}

/** Awan dekorasi desain (path 54Ã—32). */
@Composable
fun DesignCloud(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surface,
) {
    Canvas(modifier = modifier) {
        val k = size.width / 54f
        val path =
            Path().apply {
                moveTo(14f * k, 32f * k)
                cubicTo(6f * k, 32f * k, 0f, 27f * k, 0f, 20f * k)
                cubicTo(0f, 13.5f * k, 5f * k, 9f * k, 11f * k, 9f * k)
                cubicTo(13f * k, 3f * k, 18.5f * k, 0f, 25f * k, 0f)
                cubicTo(33f * k, 0f, 39f * k, 5.5f * k, 40f * k, 12f * k)
                cubicTo(41.5f * k, 11f * k, 43.5f * k, 10.5f * k, 45.5f * k, 10.5f * k)
                cubicTo(50.194f * k, 10.5f * k, 54f * k, 14.306f * k, 54f * k, 19f * k)
                cubicTo(54f * k, 25f * k, 49f * k, 32f * k, 42f * k, 32f * k)
                lineTo(14f * k, 32f * k)
                close()
            }
        drawPath(path, color)
    }
}

/**
 * Maskot Kiko â€” ilustrasi vektor mengikuti path SVG layar desain
 * (bbox desain 108Ã—134). `sleepy` = mata setengah tertutup + Zzz;
 * `ruler` = pegang penggaris (layar Pantau Live).
 */
@Composable
fun KikoMascot(
    modifier: Modifier = Modifier,
    sleepy: Boolean = false,
    ruler: Boolean = false,
) {
    // Warna seniman Kiko: putih (mata), krem perut, biru primary — identik di light/dark.
    val creamBelly = Color(0xFFFFF6E9)
    val inkTick = Color(0xFF12263A)
    val deepBlue = MaterialTheme.colorScheme.primary
    Canvas(modifier = modifier) {
        val k = size.width / 108f
        drawKikoBase(k, creamBelly = creamBelly)
        if (sleepy) drawKikoSleepy(k, deepBlue = deepBlue)
        if (ruler) drawKikoRuler(k, inkTick = inkTick, deepBlue = deepBlue)
    }
}

private fun DrawScope.drawKikoBase(
    k: Float,
    creamBelly: Color,
) {
    // kaki (di belakang badan)
    val footSize = Size(20.4f * k, 10.8f * k)
    drawOval(
        Sunny,
        topLeft = Offset(28.8f * k, 122.25f * k),
        size = footSize,
    )
    drawOval(
        Sunny,
        topLeft = Offset(58.8f * k, 122.25f * k),
        size = footSize,
    )
    // telinga (kiri / kanan cermin)
    drawPath(kikoEarPath(k, mirror = false), Primary)
    drawPath(kikoEarPath(k, mirror = true), Primary)
    // badan
    drawPath(kikoBodyPath(k), Primary)
    // perut krem (warna maskot — bukan surface UI)
    drawOval(
        creamBelly,
        topLeft = Offset(19.2f * k, 73.05f * k),
        size = Size(69.6f * k, 50.4f * k),
    )
    // pipi
    drawOval(
        Blush,
        topLeft = Offset(12f * k, 57.45f * k),
        size = Size(15.6f * k, 8.4f * k),
    )
    drawOval(
        Blush,
        topLeft = Offset(80.4f * k, 57.45f * k),
        size = Size(15.6f * k, 8.4f * k),
    )
    // mata + kilau
    drawCircle(Iris, radius = 11.4f * k, center = Offset(35.4f * k, 37.6f * k))
    drawCircle(Iris, radius = 11.4f * k, center = Offset(72.6f * k, 37.6f * k))
    drawCircle(Color.White, radius = 3.9f * k, center = Offset(38.1f * k, 34.3f * k))
    drawCircle(Color.White, radius = 1.8f * k, center = Offset(30f * k, 47.2f * k))
    drawCircle(Color.White, radius = 3.9f * k, center = Offset(75.3f * k, 34.3f * k))
    drawCircle(Color.White, radius = 1.8f * k, center = Offset(67.2f * k, 47.2f * k))
    // paruh
    drawPath(kikoBeakTopPath(k), Sunny)
    drawPath(kikoBeakBottomPath(k), Iris)
    drawOval(
        Coral,
        topLeft = Offset(50.4f * k, 70.65f * k),
        size = Size(7.2f * k, 3f * k),
    )
}

private fun DrawScope.drawKikoSleepy(
    k: Float,
    deepBlue: Color,
) {
    // kelopak biru menyatu dengan kepala (setengah tertutup)
    drawOval(
        Primary,
        topLeft = Offset(21.6f * k, 20.25f * k),
        size = Size(27.6f * k, 19.2f * k),
    )
    drawOval(
        Primary,
        topLeft = Offset(58.8f * k, 20.25f * k),
        size = Size(27.6f * k, 19.2f * k),
    )
    val brow = Stroke(width = 3.6f * k, cap = StrokeCap.Round)
    val browLeft =
        Path().apply {
            moveTo(25.2f * k, 22.65f * k)
            cubicTo(29.2f * k, 23.05f * k, 33.6f * k, 22.85f * k, 38.4f * k, 22.05f * k)
        }
    drawPath(browLeft, Iris, style = brow)
    val browRight =
        Path().apply {
            moveTo(69.6f * k, 22.05f * k)
            cubicTo(74.4f * k, 22.85f * k, 78.8f * k, 23.05f * k, 82.8f * k, 22.65f * k)
        }
    drawPath(browRight, Iris, style = brow)
    // "Zzz"
    val zStyle = Stroke(width = 1.5f * k, cap = StrokeCap.Round)
    val z1 =
        Path().apply {
            moveTo(94.8f * k, 1.65f * k)
            lineTo(100.2f * k, 1.65f * k)
            lineTo(94.8f * k, 7.05f * k)
            lineTo(100.2f * k, 7.05f * k)
        }
    drawPath(z1, deepBlue, style = zStyle)
    val z2 =
        Path().apply {
            moveTo(103.2f * k, 9.45f * k)
            lineTo(106.8f * k, 9.45f * k)
            lineTo(103.2f * k, 13.05f * k)
            lineTo(106.8f * k, 13.05f * k)
        }
    drawPath(z2, deepBlue, style = zStyle)
}

private fun DrawScope.drawKikoRuler(
    k: Float,
    inkTick: Color,
    deepBlue: Color,
) {
    // alis tegak
    val brow = Stroke(width = 3.6f * k, cap = StrokeCap.Round)
    val browLeft =
        Path().apply {
            moveTo(25.2f * k, 17.84f * k)
            cubicTo(30f * k, 18.64f * k, 34.8f * k, 20.44f * k, 39.6f * k, 23.24f * k)
        }
    drawPath(browLeft, Iris, style = brow)
    val browRight =
        Path().apply {
            moveTo(68.4f * k, 23.24f * k)
            cubicTo(73.2f * k, 20.44f * k, 78f * k, 18.64f * k, 82.8f * k, 17.84f * k)
        }
    drawPath(browRight, Iris, style = brow)
    // penggaris kuning miring Â±6Â° + garis ukur
    withTransform({
        translate(54f * k, 97f * k)
        rotate(6f)
    }) {
        drawRoundRect(
            color = Sunny,
            topLeft = Offset(-42f * k, -7.2f * k),
            size = Size(84f * k, 14.4f * k),
            cornerRadius = CornerRadius(7.2f * k, 7.2f * k),
        )
        for (i in 0 until 8) {
            val tx = (-29.99f + 8.4f * i) * k
            val len = (if (i % 2 == 0) 6f else 3.6f) * k
            drawLine(
                inkTick,
                Offset(tx, -5.99f * k),
                Offset(tx, -5.99f * k + len),
                strokeWidth = 1.2f * k,
                cap = StrokeCap.Round,
            )
        }
    }
    // sayap gelap memegang ujung penggaris
    withTransform({
        translate(7f * k, 88.18f * k)
        rotate(16f)
    }) {
        drawOval(
            deepBlue,
            topLeft = Offset(-9f * k, -16.8f * k),
            size = Size(18f * k, 33.6f * k),
        )
    }
    withTransform({
        translate(101f * k, 83.21f * k)
        rotate(-16f)
    }) {
        drawOval(
            deepBlue,
            topLeft = Offset(-9f * k, -16.8f * k),
            size = Size(18f * k, 33.6f * k),
        )
    }
}

private fun kikoEarPath(
    k: Float,
    mirror: Boolean,
): Path {
    fun x(v: Float): Float = (if (mirror) 108f - v else v) * k

    fun y(v: Float): Float = v * k
    return Path().apply {
        moveTo(x(20.4f), y(23.847f))
        cubicTo(x(13.2f), y(17.847f), x(10.8f), y(8.247f), x(13.2f), y(2.247f))
        cubicTo(x(14.4f), y(-0.153f), x(17.4f), y(-0.753f), x(19.8f), y(1.047f))
        cubicTo(x(25.2f), y(5.247f), x(28.8f), y(13.047f), x(30f), y(20.247f))
        lineTo(x(20.4f), y(23.847f))
        close()
    }
}

private fun kikoBodyPath(k: Float): Path =
    Path().apply {
        moveTo(54f * k, 10.647f * k)
        cubicTo(68.322f * k, 10.647f * k, 82.057f * k, 16.336f * k, 92.184f * k, 26.463f * k)
        cubicTo(102.311f * k, 36.59f * k, 108f * k, 50.325f * k, 108f * k, 64.647f * k)
        lineTo(108f * k, 80.247f * k)
        cubicTo(108f * k, 92.977f * k, 102.943f * k, 105.186f * k, 93.941f * k, 114.188f * k)
        cubicTo(84.939f * k, 123.19f * k, 72.73f * k, 128.247f * k, 60f * k, 128.247f * k)
        lineTo(48f * k, 128.247f * k)
        cubicTo(35.27f * k, 128.247f * k, 23.061f * k, 123.19f * k, 14.059f * k, 114.188f * k)
        cubicTo(5.057f * k, 105.186f * k, 0f, 92.977f * k, 0f, 80.247f * k)
        lineTo(0f, 64.647f * k)
        cubicTo(0f, 50.325f * k, 5.689f * k, 36.59f * k, 15.816f * k, 26.463f * k)
        cubicTo(25.943f * k, 16.336f * k, 39.678f * k, 10.647f * k, 54f * k, 10.647f * k)
        close()
    }

private fun kikoBeakTopPath(k: Float): Path =
    Path().apply {
        moveTo(50.4f * k, 56.25f * k)
        lineTo(57.6f * k, 56.25f * k)
        cubicTo(58.8f * k, 56.25f * k, 59.4f * k, 57.45f * k, 58.8f * k, 58.65f * k)
        lineTo(54.9f * k, 63.45f * k)
        cubicTo(54.3f * k, 64.23f * k, 53.7f * k, 64.23f * k, 53.1f * k, 63.45f * k)
        lineTo(49.2f * k, 58.65f * k)
        cubicTo(48.7f * k, 57.45f * k, 49.13f * k, 56.25f * k, 50.4f * k, 56.25f * k)
        close()
    }

private fun kikoBeakBottomPath(k: Float): Path =
    Path().apply {
        moveTo(46.2f * k, 65.85f * k)
        lineTo(61.8f * k, 65.85f * k)
        cubicTo(61.8f * k, 71.45f * k, 59.2f * k, 74.25f * k, 54f * k, 74.25f * k)
        cubicTo(48.8f * k, 74.25f * k, 46.2f * k, 71.45f * k, 46.2f * k, 65.85f * k)
        close()
    }

/** Status kartu statistik Beranda dari rata-rata jarak vs ambang. */
enum class StatStatus {
    NO_DATA,
    DANGER,
    WARNING,
    SAFE,
}

/** Jenis ikon chip status â€” dipetakan ke [ImageVector] di UI. */
enum class StatusIconType {
    CHECK,
    WARNING,
    DANGER,
    INFO,
}

/** Pemetaan murni rata-rata jarak â†’ status zona (bisa diuji tanpa Compose). */
fun statStatusFor(
    avgDistanceCm: Int,
    closeCm: Float,
    safeCm: Float,
): StatStatus =
    when {
        avgDistanceCm <= 0 -> StatStatus.NO_DATA
        avgDistanceCm < closeCm -> StatStatus.DANGER
        avgDistanceCm < safeCm -> StatStatus.WARNING
        else -> StatStatus.SAFE
    }

/** Pemetaan murni status â†’ jenis ikon (AMAN=centang, WASPADA=peringatan, BAHAYA=bahaya). */
fun statusIconTypeFor(status: StatStatus): StatusIconType =
    when (status) {
        StatStatus.NO_DATA -> StatusIconType.INFO
        StatStatus.DANGER -> StatusIconType.DANGER
        StatStatus.WARNING -> StatusIconType.WARNING
        StatStatus.SAFE -> StatusIconType.CHECK
    }

/** Petakan jenis ikon ke [ImageVector] Material (ikon dari core/extended icons). */
fun statusIconVector(type: StatusIconType): ImageVector =
    when (type) {
        StatusIconType.CHECK -> Icons.Outlined.Check
        StatusIconType.WARNING -> Icons.Outlined.Warning
        StatusIconType.DANGER -> Icons.Outlined.Dangerous
        StatusIconType.INFO -> Icons.Outlined.Info
    }

/** Chip zona dengan ikon sesuai status (desain: tinggi 22, r 11). */
@Composable
fun CheckedChip(
    text: String,
    containerColor: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Outlined.Check,
) {
    Row(
        modifier =
            modifier
                .background(containerColor, RoundedCornerShape(11.dp))
                .padding(start = 10.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(12.dp),
            tint = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

/** Kartu statistik desain (170Ã—166, r 20): ikon, label, nilai, progres, chip. */
@Composable
fun JagaStatCard(
    label: String,
    value: String,
    progress: Float,
    modifier: Modifier = Modifier,
    statusText: String = stringResource(R.string.s02_status_aman),
    statusColor: Color = ZoneSafe,
    statusIcon: ImageVector = Icons.Outlined.Check,
) {
    JagaCard(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier =
                    Modifier
                        .size(32.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f),
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.displayMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .background(MaterialTheme.colorScheme.outline, RoundedCornerShape(5.dp)),
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth(progress)
                        .height(10.dp)
                        .background(ZoneSafe, RoundedCornerShape(5.dp)),
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        CheckedChip(
            text = statusText,
            containerColor = statusColor,
            icon = statusIcon,
        )
    }
}

/**
 * 02 Beranda â€” beranda anak: sapaan, kartu maskot, kartu statistik,
 * streak, CTA "Mulai Pantau", bottom nav desain.
 */
@Composable
fun BerandaScreen(
    onStartPantau: () -> Unit = {},
    onTab: (Int) -> Unit = {},
    initialTab: Int = 0,
    onOpenDailyStats: () -> Unit = {},
    clock: com.jagamata.app.data.AppClock = com.jagamata.app.data.appClock(),
) {
    val context = LocalContext.current
    val settings = remember { com.jagamata.app.data.SettingsRepository(context) }
    val childName by settings.childName.collectAsState(initial = "Sahabat")
    val closeCm by settings.closeThresholdCm.collectAsState(initial = 30f)
    val dailyLimitMinutes by settings.dailyLimitMinutes.collectAsState(initial = 60)

    var avgDistanceCm by remember { mutableIntStateOf(0) }
    var playTimeMinutes by remember { mutableIntStateOf(0) }
    var streakDays by remember { mutableIntStateOf(0) }

    // M10: satu rumus statistik dengan jendela eksplisit (bukan getAll() sepanjang masa).
    // M9: streak = hari berturut-turut dengan siklus valid (>0 sampel) saja.
    // #9: clock injeksi â€” "hari ini" bisa digeser Time Travel / FakeClock.
    LaunchedEffect(clock) {
        // Gagal baca DB tidak boleh force-close Beranda — tampilkan 0 dulu.
        runCatching {
            val db = com.jagamata.app.data.AppDatabase.getInstance(context)
            val stats = com.jagamata.app.data.StatsRepository(db, clock)
            avgDistanceCm = stats.avgDistanceCmToday()?.toInt() ?: 0
            playTimeMinutes = stats.playTimeMinutesToday()
            streakDays = stats.consecutiveActiveDays()
        }
    }

    // M22: chip status = status nyata dari rata-rata jarak hari ini vs zona ambang aktif.
    val safeCm = closeCm + com.jagamata.app.detection.Thresholds.SAFE_ZONE_MARGIN_CM
    val zoneStatus = statStatusFor(avgDistanceCm, closeCm, safeCm)
    val statusText: String
    val statusColor: Color
    when (zoneStatus) {
        StatStatus.NO_DATA -> {
            statusText = stringResource(R.string.status_no_data)
            statusColor = MaterialTheme.colorScheme.surfaceVariant
        }
        StatStatus.DANGER -> {
            statusText = stringResource(R.string.zone_danger)
            statusColor = Coral
        }
        StatStatus.WARNING -> {
            statusText = stringResource(R.string.zone_warn)
            statusColor = Sunny
        }
        StatStatus.SAFE -> {
            statusText = stringResource(R.string.zone_safe)
            statusColor = ZoneSafe
        }
    }
    val statusIcon = statusIconVector(statusIconTypeFor(zoneStatus))

    // #11: konteks mood Kiko dari data Beranda yang sudah ada (jam, chip, streak, waktu main).
    val hour =
        remember(clock) {
            Calendar
                .getInstance(clock.zone())
                .apply { timeInMillis = clock.now() }
                .get(Calendar.HOUR_OF_DAY)
        }
    val avgStatus =
        when (zoneStatus) {
            StatStatus.SAFE -> AvgStatus.SAFE
            StatStatus.WARNING -> AvgStatus.WARNING
            StatStatus.DANGER -> AvgStatus.DANGER
            StatStatus.NO_DATA -> AvgStatus.NONE
        }
    // Mendekati batas = â‰¥80% kuota harian (default 60 menit â†’ 48).
    val playTimeNearLimit = dailyLimitMinutes > 0 && playTimeMinutes >= dailyLimitMinutes * 4 / 5
    val moodContext =
        remember(hour, avgStatus, playTimeNearLimit, streakDays) {
            MoodContext(
                hour = hour,
                avgStatus = avgStatus,
                playTimeNearLimit = playTimeNearLimit,
                streakUp = streakDays > 0,
            )
        }

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 100.dp),
        ) {
            BerandaHeader(childName = childName)
            Spacer(modifier = Modifier.height(16.dp))
            HeroCard(
                closeCm = closeCm,
                clock = clock,
                moodContext = moodContext,
                streakDays = streakDays,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Box(modifier = Modifier.clickable(onClick = onOpenDailyStats)) {
                StatCardRow(
                    avgDistanceCm = avgDistanceCm,
                    playTimeMinutes = playTimeMinutes,
                    statusText = statusText,
                    statusColor = statusColor,
                    statusIcon = statusIcon,
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Box(modifier = Modifier.clickable(onClick = onOpenDailyStats)) {
                StreakCard(streakDays = streakDays)
            }
            Spacer(modifier = Modifier.height(16.dp))
            PlayCta(text = stringResource(R.string.s02_cta), onClick = onStartPantau)
            Spacer(modifier = Modifier.weight(1f))
        }
        DesignCloud(
            modifier =
                Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = 302.dp, y = (-138).dp)
                    .size(width = 54.dp, height = 32.dp),
        )
        DesignSparkle(
            modifier =
                Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = 45.dp, y = (-143).dp)
                    .size(13.3.dp),
        )
        BottomNavBar(
            items = jagaBottomNavItems(),
            selectedIndex = initialTab,
            onSelect = onTab,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

/** Header 02: sapaan + kilau + lonceng (desain y=58..108). */
@Composable
private fun BerandaHeader(childName: String) {
    Box(
        modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
    ) {
        Column(modifier = Modifier.align(Alignment.TopStart)) {
            Text(
                text = "Halo, $childName!",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = stringResource(R.string.s02_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f),
            )
        }
        DesignSparkle(
            modifier =
                Modifier
                    .align(Alignment.TopStart)
                    .offset(x = 177.dp, y = 9.dp)
                    .size(11.7.dp),
        )
        Box(
            modifier =
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(y = 3.dp)
                    .size(44.dp)
                    .shadow(4.dp, CircleShape)
                    .background(MaterialTheme.colorScheme.surface, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Notifications,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = MaterialTheme.colorScheme.onBackground,
            )
        }
    }
}

/**
 * Pasangan mood + indeks kalimat gelembung (#11) â€” ekspresi dan kalimat
 * selalu satu pasangan (tidak bisa tertukar).
 */
private data class HeroMoodState(
    val mood: KikoMood,
    val sentenceIndex: Int,
)

/** Resolve kalimat gelembung dari mood â€” format argumen ikut jenis mood. */
@Composable
private fun kikoBubbleText(
    state: HeroMoodState,
    hour: Int,
    closeCm: Int,
    streakDays: Int,
): String {
    val ids = state.mood.sentenceResIds
    if (ids.isEmpty()) return ""
    val idx = state.sentenceIndex.coerceIn(0, ids.lastIndex)
    return when (state.mood.expression) {
        KikoExpression.SENANG ->
            stringResource(ids[KikoMood.senangIndexForHour(hour).coerceIn(0, ids.lastIndex)])
        KikoExpression.SENANG_KACAMATA -> stringResource(ids[idx], closeCm)
        KikoExpression.BANGGA ->
            if (streakDays > 0) {
                stringResource(ids[idx], streakDays)
            } else {
                // Tanpa streak: kalimat pujian generik (lewati varian "%d hari").
                stringResource(ids.first())
            }
        else -> stringResource(ids[idx])
    }
}

/** Kartu hero 02: gradasi biru + Kiko + gelembung ucapan (353Ã—154.4). */
@Composable
private fun HeroCard(
    closeCm: Float = 30f,
    clock: com.jagamata.app.data.AppClock = com.jagamata.app.data.appClock(),
    moodContext: MoodContext =
        MoodContext(
            hour = 12,
            avgStatus = AvgStatus.NONE,
            playTimeNearLimit = false,
            streakUp = false,
        ),
    streakDays: Int = 0,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val closeCmInt = closeCm.toInt()

    // #11: hormati setelan animasi sistem (ANIMATION_SCALE == 0 â†’ tanpa gerak).
    val animationScale =
        remember(context) {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }
    val motionEnabled = animationScale > 0f

    // Jam lokal untuk sapaan SENANG + konteks pick saat rotasi.
    val hour =
        remember(clock) {
            Calendar
                .getInstance(clock.zone())
                .apply { timeInMillis = clock.now() }
                .get(Calendar.HOUR_OF_DAY)
        }

    // Pasangan mood â†” kalimat; tidak pernah mengulang mood dua kali berturut-turut.
    var moodState by remember {
        val initialMood = selectKikoMood(moodContext)
        mutableStateOf(
            HeroMoodState(
                mood = initialMood,
                sentenceIndex = pickSentenceIndex(initialMood, moodContext),
            ),
        )
    }

    // Lifecycle: rotasi berhenti saat layar tidak visible (ON_PAUSE).
    var rotationActive by remember { mutableStateOf(true) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer =
            LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_PAUSE -> rotationActive = false
                    Lifecycle.Event.ON_RESUME -> rotationActive = true
                    else -> Unit
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun advanceMood() {
        val nextMood = pickMood(moodContext, moodState.mood, Random.Default)
        val nextIndex = pickSentenceIndex(nextMood, moodContext)
        moodState = HeroMoodState(mood = nextMood, sentenceIndex = nextIndex)
        // TODO(#6): putar klip suara Kiko sesuai mood â€” tunduk toggle suara + interval poin #7.
    }

    // Rotasi otomatis 6â€“8 detik selama visible; tanpa pengulangan mood berurutan.
    LaunchedEffect(rotationActive, moodContext) {
        if (!rotationActive) return@LaunchedEffect
        while (true) {
            delay(Random.nextLong(KIKO_ROTATION_MIN_MS, KIKO_ROTATION_MAX_MS + 1))
            advanceMood()
        }
    }

    // 1. Animasi halus nafas/mengapung Kiko
    val infiniteTransition = rememberInfiniteTransition(label = "kiko_float")
    val floatY by infiniteTransition.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec =
            infiniteRepeatable(
                animation = tween(1400, easing = EaseInOutSine),
                repeatMode = RepeatMode.Reverse,
            ),
        label = "float_y",
    )

    // 2. Animasi masuk pop-in saat buka layar
    val scaleAnim = remember { Animatable(0.75f) }
    LaunchedEffect(Unit) {
        scaleAnim.animateTo(
            targetValue = 1f,
            animationSpec =
                spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow,
                ),
        )
    }

    // 3. Animasi lompat riang saat Kiko disentuh anak
    val hopAnim = remember { Animatable(0f) }

    // 4. Scale/bounce kecil tiap mood berganti â€” mati bila ANIMATION_SCALE == 0.
    val moodBounce = remember { Animatable(1f) }
    LaunchedEffect(moodState.mood, motionEnabled) {
        if (motionEnabled) {
            moodBounce.snapTo(0.9f)
            moodBounce.animateTo(
                targetValue = 1f,
                animationSpec =
                    spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
            )
        } else {
            moodBounce.snapTo(1f)
        }
    }

    val crossfadeMs = if (motionEnabled) CROSSFADE_MS else 0

    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(154.4.dp)
                .background(
                    brush = Brush.verticalGradient(listOf(BlueTint, BlueTintDeep)),
                    shape = RoundedCornerShape(24.dp),
                ),
    ) {
        // Maskot Kiko: crossfade ekspresi + pop/bounce + hop sentuh
        Box(
            modifier =
                Modifier
                    .align(Alignment.TopStart)
                    .offset(x = 10.dp, y = 21.5.dp)
                    .size(width = 124.dp, height = 132.dp)
                    .graphicsLayer {
                        val s = scaleAnim.value * moodBounce.value
                        scaleX = s
                        scaleY = s
                        translationY = floatY + hopAnim.value
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        // Tekan Kiko = percepat ke mood berikutnya (interaksi lama).
                        advanceMood()
                        scope.launch {
                            if (motionEnabled) {
                                hopAnim.animateTo(-14f, tween(140, easing = EaseInOutSine))
                                hopAnim.animateTo(0f, spring(dampingRatio = Spring.DampingRatioHighBouncy))
                            }
                        }
                    },
        ) {
            Crossfade(
                targetState = moodState.mood.expression,
                animationSpec = tween(crossfadeMs),
                label = "kiko_expr_crossfade",
            ) { expression ->
                KikoImage(
                    expression = expression,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        // Gelembung ucapan â€” kalimat selalu dari mood yang sama dengan ekspresi
        Box(
            modifier =
                Modifier
                    .align(Alignment.TopStart)
                    .offset(x = 146.dp, y = 18.2.dp)
                    .size(width = 187.dp, height = 94.dp)
                    .graphicsLayer {
                        scaleX = scaleAnim.value * moodBounce.value
                        scaleY = scaleAnim.value * moodBounce.value
                    }
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        advanceMood()
                        scope.launch {
                            if (motionEnabled) {
                                hopAnim.animateTo(-10f, tween(120, easing = EaseInOutSine))
                                hopAnim.animateTo(0f, spring(dampingRatio = Spring.DampingRatioHighBouncy))
                            }
                        }
                    },
        ) {
            Crossfade(
                targetState = moodState,
                animationSpec = tween(crossfadeMs),
                label = "kiko_bubble_crossfade",
            ) { state ->
                Text(
                    text = kikoBubbleText(state, hour, closeCmInt, streakDays),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        // Ekor gelembung menunjuk ke Kiko
        val surfaceFill = MaterialTheme.colorScheme.surface
        Canvas(
            modifier =
                Modifier
                    .align(Alignment.TopStart)
                    .offset(x = 136.dp, y = 22.dp)
                    .size(width = 16.dp, height = 13.dp),
        ) {
            val path =
                Path().apply {
                    moveTo(14f, 0f)
                    cubicTo(9.4f, 6f, 4.4f, 9f, 0.4f, 10.5f)
                    cubicTo(0f, 11f, 0f, 11.5f, 0.6f, 11.8f)
                    cubicTo(4.4f, 12.5f, 9.4f, 12f, 15.4f, 9f)
                    lineTo(14f, 0f)
                    close()
                }
            drawPath(path, surfaceFill)
        }

        DesignSparkle(
            modifier =
                Modifier
                    .align(Alignment.TopStart)
                    .offset(x = 19.3.dp, y = 17.3.dp)
                    .size(11.7.dp),
            color = Color.White,
        )
        DesignSparkle(
            modifier =
                Modifier
                    .align(Alignment.TopStart)
                    .offset(x = 125.dp, y = 31.dp)
                    .size(10.dp),
            color = Color.White,
        )
        DesignSparkle(
            modifier =
                Modifier
                    .align(Alignment.TopStart)
                    .offset(x = 323.dp, y = 15.2.dp)
                    .size(11.7.dp),
            color = Color.White,
        )
    }
}

/** Baris dua kartu statistik (170ï¿½170, gap 13). */
@Composable
private fun StatCardRow(
    avgDistanceCm: Int = 0,
    playTimeMinutes: Int = 0,
    statusText: String = stringResource(R.string.s02_status_aman),
    statusColor: Color = ZoneSafe,
    statusIcon: ImageVector = Icons.Outlined.Check,
) {
    val distanceText = if (avgDistanceCm > 0) "$avgDistanceCm cm" else "0 cm"
    val distanceProgress = if (avgDistanceCm > 0) (avgDistanceCm / 60f).coerceIn(0.1f, 1f) else 0f
    val timeText = if (playTimeMinutes > 0) "$playTimeMinutes mnt" else "0 mnt"
    val timeProgress = if (playTimeMinutes > 0) (playTimeMinutes / 60f).coerceIn(0.1f, 1f) else 0f

    Row(modifier = Modifier.fillMaxWidth()) {
        JagaStatCard(
            label = stringResource(R.string.s02_stat_distance),
            value = distanceText,
            progress = distanceProgress,
            statusText = statusText,
            statusColor = statusColor,
            statusIcon = statusIcon,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(13.dp))
        JagaStatCard(
            label = stringResource(R.string.s02_stat_time),
            value = timeText,
            progress = timeProgress,
            statusText = statusText,
            statusColor = statusColor,
            statusIcon = statusIcon,
            modifier = Modifier.weight(1f),
        )
    }
}

/** Kartu streak 02 (353ï¿½90): api 5 hari + panah. */
@Composable
private fun StreakCard(streakDays: Int = 0) {
    val streakText = "$streakDays hari"
    val captionText =
        if (streakDays > 0) {
            stringResource(R.string.s02_streak_caption)
        } else {
            "Mulai hari pertamamu hari ini!"
        }

    JagaCard(
        modifier = Modifier.fillMaxWidth().heightIn(min = 90.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier =
                    Modifier
                        .size(48.dp)
                        .background(Sunny, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Whatshot,
                    contentDescription = null,
                    modifier = Modifier.size(26.dp),
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = streakText,
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = captionText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f),
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** CTA utama dengan ikon play (PrimaryButton + ikon, r 28, h 56). */
@Composable
private fun PlayCta(
    text: String,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(56.dp),
        shape = RoundedCornerShape(28.dp),
        colors =
            ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.onBackground,
                contentColor = MaterialTheme.colorScheme.surface,
            ),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}
