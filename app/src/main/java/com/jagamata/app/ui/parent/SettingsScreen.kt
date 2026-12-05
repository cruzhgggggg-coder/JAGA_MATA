package com.jagamata.app.ui.parent

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jagamata.app.R
import com.jagamata.app.data.SettingsRepository
import com.jagamata.app.data.ThemeMode
import com.jagamata.app.ui.components.JagaCard
import com.jagamata.app.ui.components.JagaSwitch
import com.jagamata.app.ui.components.KikoExpression
import com.jagamata.app.ui.components.KikoImage
import com.jagamata.app.ui.theme.BlueTint
import com.jagamata.app.ui.theme.BlueTintDeep
import com.jagamata.app.ui.theme.Coral
import com.jagamata.app.ui.theme.Primary
import com.jagamata.app.ui.theme.Sunny
import com.jagamata.app.ui.viewModel.SettingsViewModel
import kotlinx.coroutines.launch

/** Top bar layar desain: tombol kembali 44 + judul H2 (18) di tengah. */
@Composable
internal fun JagaTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(top = 11.dp)
                .height(44.dp),
    ) {
        BackCircle(
            onBack = onBack,
            modifier = Modifier.align(Alignment.CenterStart),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.align(Alignment.Center),
        )
    }
}

/** Tombol kembali lingkaran putih 44Ã—44 r22 + chevron (Shadow Card). */
@Composable
internal fun BackCircle(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .size(44.dp)
                .shadow(4.dp, RoundedCornerShape(22.dp))
                .clip(RoundedCornerShape(22.dp))
                .background(MaterialTheme.colorScheme.surface)
                .clickable(onClick = onBack),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.KeyboardArrowLeft,
            contentDescription = stringResource(R.string.onboarding_back),
            tint = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.size(28.dp),
        )
    }
}

/**
 * Kartu hero desain: gradasi #D6E6FFâ†’#B7D2FF, r24, tinggi 154,
 * maskot Kiko kiri + gelembung bicara putih kanan.
 */
@Composable
internal fun MascotHeroCard(
    text: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(154.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.verticalGradient(listOf(BlueTint, BlueTintDeep))),
    ) {
        HeroSparkle(
            color = Color.White,
            side = 13.dp,
            modifier =
                Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 19.dp, top = 17.dp),
        )
        HeroSparkle(
            color = Color.White,
            side = 10.dp,
            modifier =
                Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 125.dp, top = 31.dp),
        )
        HeroSparkle(
            color = Color.White,
            side = 12.dp,
            modifier =
                Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 323.dp, top = 15.dp),
        )
        Box(
            modifier =
                Modifier
                    .align(Alignment.TopStart)
                    .offset(x = 136.dp, y = 40.dp)
                    .size(12.dp)
                    .rotate(45f)
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(3.dp)),
        )
        KikoImage(
            expression = KikoExpression.SENANG,
            modifier =
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 16.dp)
                    .width(112.dp)
                    .height(130.dp),
        )
        Box(
            modifier =
                Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 146.dp, top = 18.dp)
                    .size(187.dp, 94.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface),
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(14.dp),
            )
        }
    }
}

/** Caption footer desain: Nunito 13/600, MaterialTheme.colorScheme.onBackground 72%, rata tengah. */
@Composable
internal fun FooterCaption(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f),
        textAlign = TextAlign.Center,
        modifier =
            modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
    )
}

/** Dekorasi bawah layar: kuning kecil kiri + awan putih kanan. */
@Composable
internal fun ScreenDecorations(modifier: Modifier = Modifier) {
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(40.dp),
    ) {
        HeroSparkle(
            color = Sunny,
            side = 13.dp,
            modifier =
                Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 51.dp, top = 19.dp),
        )
        Icon(
            imageVector = Icons.Filled.Cloud,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.surface,
            modifier =
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 13.dp)
                    .size(width = 68.dp, height = 40.dp),
        )
    }
}

/** Bintang 4 sudut (dekorasi). */
@Composable
internal fun HeroSparkle(
    color: Color,
    side: Dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(side)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val k = cx * 0.26f
        val path =
            Path().apply {
                moveTo(cx, 0f)
                cubicTo(cx + k, cy - k, cx + k, cy - k, w, cy)
                cubicTo(cx + k, cy + k, cx + k, cy + k, cx, h)
                cubicTo(cx - k, cy + k, cx - k, cy + k, 0f, cy)
                cubicTo(cx - k, cy - k, cx - k, cy - k, cx, 0f)
                close()
            }
        drawPath(path = path, color = color)
    }
}

/** Toggle desain: track 52Ã—26 r13, knob putih 22dp â€” delegasi ke [JagaSwitch]. */
@Composable
internal fun DesignSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    JagaSwitch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
    )
}

/**
 * Baris kartu desain: ikon lingkaran 40 (#E1EFFF), label Nunito 16,
 * nilai 13 onBackground 72% opsional, trailing chevron/switch.
 */
@Composable
internal fun SettingsRow(
    icon: @Composable () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    value: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = {},
) {
    val clickModifier =
        if (onClick != null) {
            Modifier.clickable(onClick = onClick)
        } else {
            Modifier
        }
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = 40.dp)
                .then(clickModifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            icon()
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        if (value != null) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f),
                maxLines = 1,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        trailing()
    }
}

/** Ikon baris 20dp, tint MaterialTheme.colorScheme.onBackground (di dalam lingkaran #E1EFFF). */
@Composable
internal fun RowIcon(imageVector: androidx.compose.ui.graphics.vector.ImageVector) {
    Icon(
        imageVector = imageVector,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.size(20.dp),
    )
}

/** Chevron kanan 24dp penutup baris desain. */
@Composable
internal fun ChevronTrailing() {
    Icon(
        imageVector = Icons.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.size(24.dp),
    )
}

/**
 * Pengaturan orang tua (PRD Â§2.17, US-11).
 * Slider ambang: jarak 20â€“50 cm, cahaya 50â€“500 lux, postur 20â€“60Â°.
 * Perubahan langsung berlaku ke state machine tanpa restart service.
 * Layout mengikuti desain 2823 (kartu hero + baris desain), logika asli
 * dipertahankan pada kartu pengaturan lanjutan di bawah.
 */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenCalibration: () -> Unit = {},
    onOpenChildProfile: () -> Unit = {},
    onOpenPermissions: () -> Unit = {},
    viewModel: SettingsViewModel =
        SettingsViewModel(
            androidx.compose.ui.platform.LocalContext.current.applicationContext as android.app.Application,
        ),
) {
    var notifOn by remember { mutableStateOf(true) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showChangePinDialog by remember { mutableStateOf(false) }
    var showDistanceDialog by remember { mutableStateOf(false) }

    val closeCm by viewModel.closeThresholdCm.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val settingsRepo = remember { SettingsRepository(context) }
    val voiceOn by settingsRepo.voiceEnabled.collectAsState(initial = true)

    if (showChangePinDialog) {
        ChangePinDialog(
            onDismiss = { showChangePinDialog = false },
            onVerifyCurrent = { candidate ->
                // A11/T3: verifikasi PIN lama memakai counter & lockout persisten
                // yang sama dengan layar Kunci.
                val lock = settingsRepo.pinLockoutState()
                when {
                    lock.isLockedOut -> PinCheckOutcome.LOCKED
                    settingsRepo.verifyParentPin(candidate) -> {
                        settingsRepo.resetPinAttempts()
                        PinCheckOutcome.OK
                    }
                    else -> {
                        settingsRepo.registerFailedPinAttempt()
                        PinCheckOutcome.WRONG
                    }
                }
            },
            onSavePin = { newPin ->
                viewModel.setParentPin(newPin)
                Toast.makeText(context, "PIN Orang Tua berhasil diubah!", Toast.LENGTH_SHORT).show()
            },
        )
    }

    if (showThemeDialog) {
        ThemeModeDialog(
            current = themeMode,
            onSelect = { mode ->
                viewModel.setThemeMode(mode)
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false },
        )
    }

    if (showDistanceDialog) {
        EditDistanceDialog(
            currentCm = closeCm,
            onDismiss = { showDistanceDialog = false },
            onSave = { newCm ->
                viewModel.setCloseThresholdCm(newCm)
                Toast.makeText(context, "Jarak minimum berhasil diubah ke ${newCm.toInt()} cm!", Toast.LENGTH_SHORT).show()
            },
        )
    }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
    ) {
        JagaTopBar(
            title = stringResource(R.string.settings_title),
            onBack = onBack,
        )
        Spacer(modifier = Modifier.height(16.dp))
        MascotHeroCard(text = stringResource(R.string.s10_hero))
        Spacer(modifier = Modifier.height(16.dp))
        DesignSettingsCard(
            closeCm = closeCm,
            onOpenChangeDistance = { showDistanceDialog = true },
            notifOn = notifOn,
            onNotifChange = { notifOn = it },
            themeMode = themeMode,
            onOpenTheme = { showThemeDialog = true },
            voiceOn = voiceOn,
            onVoiceChange = { scope.launch { settingsRepo.setVoiceEnabled(it) } },
            onOpenCalibration = onOpenCalibration,
            onOpenChildProfile = onOpenChildProfile,
            onOpenPermissions = onOpenPermissions,
            onOpenChangePin = { showChangePinDialog = true },
        )
        FooterCaption(text = stringResource(R.string.s10_footer))
        Spacer(modifier = Modifier.height(24.dp))
        ScreenDecorations()
        Spacer(modifier = Modifier.height(24.dp))
        AdvancedSettingsCard(
            viewModel = viewModel,
            onOpenPrivacy = onOpenPrivacy,
        )
        Spacer(modifier = Modifier.height(60.dp))
    }
}

/** Hasil verifikasi PIN lama pada dialog Ubah PIN (A11 â€” dengan guard lockout). */
private enum class PinCheckOutcome { OK, WRONG, LOCKED }

/** PIN lemah yang ditolak saat membuat/mengganti PIN (bekas PIN default yang sudah dihapus, T1). */
private const val WEAK_PIN = "1234"

/** Dialog untuk mengubah PIN Orang Tua (4-digit). */
@Composable
private fun ChangePinDialog(
    onDismiss: () -> Unit,
    onVerifyCurrent: suspend (String) -> PinCheckOutcome,
    onSavePin: (String) -> Unit,
) {
    var currentPin by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var verifying by remember { mutableStateOf(false) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Ubah PIN Orang Tua",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Verifikasi PIN lama, lalu tentukan PIN baru 4 digit.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f),
                )
                OutlinedTextField(
                    value = currentPin,
                    onValueChange = {
                        if (it.length <= 4 && it.all { c -> c in '0'..'9' }) {
                            currentPin = it
                            errorMessage = null
                        }
                    },
                    label = { Text("PIN Lama (4 digit)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        if (it.length <= 4 && it.all { c -> c in '0'..'9' }) {
                            pin = it
                            errorMessage = null
                        }
                    },
                    label = { Text("PIN Baru (4 digit)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = {
                        if (it.length <= 4 && it.all { c -> c in '0'..'9' }) {
                            confirmPin = it
                            errorMessage = null
                        }
                    },
                    label = { Text("Konfirmasi PIN Baru") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = Coral,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        currentPin.length != 4 -> {
                            errorMessage = "PIN lama harus terdiri dari 4 digit angka."
                        }
                        pin.length != 4 -> {
                            errorMessage = "PIN baru harus terdiri dari 4 digit angka."
                        }
                        pin != confirmPin -> {
                            errorMessage = "Konfirmasi PIN tidak cocok."
                        }
                        pin == currentPin -> {
                            errorMessage = "PIN baru tidak boleh sama dengan PIN lama."
                        }
                        pin == WEAK_PIN -> {
                            errorMessage = "PIN baru tidak boleh 1234. Pilih PIN yang lebih sulit ditebak."
                        }
                        else -> {
                            verifying = true
                            scope.launch {
                                val outcome = onVerifyCurrent(currentPin)
                                verifying = false
                                when (outcome) {
                                    PinCheckOutcome.OK -> {
                                        onSavePin(pin)
                                        onDismiss()
                                    }
                                    PinCheckOutcome.WRONG -> {
                                        errorMessage = "PIN lama salah. Periksa kembali."
                                    }
                                    PinCheckOutcome.LOCKED -> {
                                        errorMessage =
                                            "Terlalu banyak percobaan. Coba lagi beberapa menit lagi."
                                    }
                                }
                            }
                        }
                    }
                },
                enabled = !verifying,
                colors = ButtonDefaults.buttonColors(containerColor = Primary),
            ) {
                Text("Simpan PIN", color = MaterialTheme.colorScheme.onPrimary)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Batal", color = MaterialTheme.colorScheme.onBackground)
            }
        },
    )
}

/** Dialog untuk mengatur Jarak Minimum Aman. */
@Composable
private fun EditDistanceDialog(
    currentCm: Float,
    onDismiss: () -> Unit,
    onSave: (Float) -> Unit,
) {
    var stagedCm by remember { mutableFloatStateOf(currentCm) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Atur Jarak Minimum Layar",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = "Batas jarak aman mata ke layar gadget. Jika lebih dekat dari batas ini, alarm & overlay akan memperingatkan anak.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    IconButton(
                        onClick = { stagedCm = (stagedCm - 5f).coerceIn(20f, 50f) },
                        modifier = Modifier.size(44.dp).background(MaterialTheme.colorScheme.surfaceVariant, CircleShape),
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = "Kurang 5 cm", tint = MaterialTheme.colorScheme.onBackground)
                    }

                    Text(
                        text = "${stagedCm.toInt()} cm",
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 24.dp),
                    )

                    IconButton(
                        onClick = { stagedCm = (stagedCm + 5f).coerceIn(20f, 50f) },
                        modifier = Modifier.size(44.dp).background(MaterialTheme.colorScheme.surfaceVariant, CircleShape),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Tambah 5 cm", tint = MaterialTheme.colorScheme.onBackground)
                    }
                }

                Slider(
                    value = stagedCm,
                    onValueChange = { stagedCm = it },
                    valueRange = 20f..50f,
                    steps = 5,
                    colors =
                        SliderDefaults.colors(
                            activeTrackColor = Primary,
                            inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                            thumbColor = MaterialTheme.colorScheme.primary,
                        ),
                    modifier = Modifier.fillMaxWidth(),
                )

                Text(
                    text = "Rekomendasi dokter spesialis mata: 30â€“40 cm untuk mencegah miopia (rabun jauh) dan ketegangan otot akomodasi mata.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                    textAlign = TextAlign.Center,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(stagedCm)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = Primary),
            ) {
                Text("Simpan Ambang", color = MaterialTheme.colorScheme.onPrimary)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Batal", color = MaterialTheme.colorScheme.onBackground)
            }
        },
    )
}

/** Kartu baris sesuai desain 2823: Notifikasi · Kalibrasi · Bahasa · Tema · Profil · Izin · PIN · Ambang Jarak. */
@Composable
private fun DesignSettingsCard(
    closeCm: Float,
    onOpenChangeDistance: () -> Unit,
    notifOn: Boolean,
    onNotifChange: (Boolean) -> Unit,
    themeMode: String,
    onOpenTheme: () -> Unit,
    voiceOn: Boolean,
    onVoiceChange: (Boolean) -> Unit,
    onOpenCalibration: () -> Unit,
    onOpenChildProfile: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenChangePin: () -> Unit,
) {
    JagaCard(contentPadding = PaddingValues(16.dp)) {
        SettingsRow(
            icon = { RowIcon(Icons.Outlined.Face) },
            title = "Profil Anak (Usia & Avatar)",
            onClick = onOpenChildProfile,
            trailing = { ChevronTrailing() },
        )
        Spacer(modifier = Modifier.height(24.dp))
        SettingsRow(
            icon = { RowIcon(Icons.Filled.Straighten) },
            title = "Jarak Minimum Layar",
            value = "${closeCm.toInt()} cm",
            onClick = onOpenChangeDistance,
            trailing = { ChevronTrailing() },
        )
        Spacer(modifier = Modifier.height(24.dp))
        SettingsRow(
            icon = { RowIcon(Icons.Outlined.Lock) },
            title = "Ubah PIN Orang Tua",
            onClick = onOpenChangePin,
            trailing = { ChevronTrailing() },
        )
        Spacer(modifier = Modifier.height(24.dp))
        SettingsRow(
            icon = { RowIcon(Icons.Outlined.PhotoCamera) },
            title = stringResource(R.string.s10_row_calibration),
            onClick = onOpenCalibration,
            trailing = { ChevronTrailing() },
        )
        Spacer(modifier = Modifier.height(24.dp))
        SettingsRow(
            icon = { RowIcon(Icons.Outlined.Lock) },
            title = "Kelola Izin & Akses Sistem",
            onClick = onOpenPermissions,
            trailing = { ChevronTrailing() },
        )
        Spacer(modifier = Modifier.height(24.dp))
        SettingsRow(
            icon = { RowIcon(Icons.Filled.VolumeUp) },
            title = "Suara Ramah Maskot Kiko",
            trailing = { DesignSwitch(checked = voiceOn, onCheckedChange = onVoiceChange) },
        )
        Spacer(modifier = Modifier.height(24.dp))
        SettingsRow(
            icon = { RowIcon(Icons.Outlined.Notifications) },
            title = stringResource(R.string.s10_row_notif),
            trailing = { DesignSwitch(checked = notifOn, onCheckedChange = onNotifChange) },
        )
        Spacer(modifier = Modifier.height(24.dp))
        SettingsRow(
            icon = { RowIcon(Icons.Outlined.Language) },
            title = stringResource(R.string.s10_row_language),
            value = stringResource(R.string.s10_lang_value),
            trailing = { ChevronTrailing() },
        )
        Spacer(modifier = Modifier.height(24.dp))
        SettingsRow(
            icon = { RowIcon(Icons.Outlined.DarkMode) },
            title = stringResource(R.string.s10_row_theme),
            value = themeModeLabel(themeMode),
            onClick = onOpenTheme,
            trailing = { ChevronTrailing() },
        )
    }
}

/** Label Bahasa Indonesia untuk penyimpanan themeMode ("system"|"light"|"dark"). */
@Composable
private fun themeModeLabel(raw: String): String =
    when (ThemeMode.fromStorage(raw)) {
        ThemeMode.SYSTEM -> stringResource(R.string.theme_option_system)
        ThemeMode.LIGHT -> stringResource(R.string.theme_option_light)
        ThemeMode.DARK -> stringResource(R.string.theme_option_dark)
    }

/** Dialog pilihan Tema: Ikuti Sistem / Terang / Gelap (poin #5). */
@Composable
private fun ThemeModeDialog(
    current: String,
    onSelect: (ThemeMode) -> Unit,
    onDismiss: () -> Unit,
) {
    val selected = ThemeMode.fromStorage(current)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.s10_row_theme),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(ThemeMode.SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK).forEach { mode ->
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(mode) }
                                .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text =
                                when (mode) {
                                    ThemeMode.SYSTEM -> stringResource(R.string.theme_option_system)
                                    ThemeMode.LIGHT -> stringResource(R.string.theme_option_light)
                                    ThemeMode.DARK -> stringResource(R.string.theme_option_dark)
                                },
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f),
                        )
                        if (mode == selected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = stringResource(R.string.theme_selected_cd),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_close))
            }
        },
    )
}

/** Pengaturan lanjutan (logika asli): 3 ambang, Mode Ringan, banner aman, Privasi. */
@Composable
private fun AdvancedSettingsCard(
    viewModel: SettingsViewModel,
    onOpenPrivacy: () -> Unit,
) {
    val closeCm by viewModel.closeThresholdCm.collectAsState()
    val lux by viewModel.luxThreshold.collectAsState()
    val pitch by viewModel.pitchThresholdDeg.collectAsState()
    val lightMode by viewModel.lightModeEnabled.collectAsState()
    val safeBanner by viewModel.safeBannerEnabled.collectAsState()

    JagaCard(contentPadding = PaddingValues(16.dp)) {
        ThresholdSlider(
            title = stringResource(R.string.settings_threshold_close),
            value = closeCm,
            range = SettingsRepository.CLOSE_CM_RANGE_MIN..SettingsRepository.CLOSE_CM_RANGE_MAX,
            valueLabel = stringResource(R.string.cm_value, closeCm),
            onChange = viewModel::setCloseThresholdCm,
        )
        ThresholdSlider(
            title = stringResource(R.string.settings_threshold_dark),
            value = lux,
            range = SettingsRepository.LUX_RANGE_MIN..SettingsRepository.LUX_RANGE_MAX,
            valueLabel = stringResource(R.string.lux_value, lux),
            onChange = viewModel::setLuxThreshold,
        )
        ThresholdSlider(
            title = stringResource(R.string.settings_threshold_posture),
            value = pitch,
            range = SettingsRepository.PITCH_RANGE_MIN..SettingsRepository.PITCH_RANGE_MAX,
            valueLabel = stringResource(R.string.degree_value, pitch),
            onChange = viewModel::setPitchThresholdDeg,
        )
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outline,
            modifier = Modifier.padding(vertical = 12.dp),
        )
        ToggleRow(
            title = stringResource(R.string.settings_light_mode),
            desc = stringResource(R.string.settings_light_mode_desc),
            checked = lightMode,
            onChange = viewModel::setLightModeEnabled,
        )
        ToggleRow(
            title = stringResource(R.string.settings_safe_banner),
            desc = "",
            checked = safeBanner,
            onChange = viewModel::setSafeBannerEnabled,
        )
        SettingsRow(
            icon = { RowIcon(Icons.Outlined.Lock) },
            title = stringResource(R.string.settings_privacy),
            onClick = onOpenPrivacy,
            trailing = { ChevronTrailing() },
        )
    }
}

@Composable
private fun ThresholdSlider(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueLabel: String,
    onChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground)
            Text(valueLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onBackground)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            modifier = Modifier.fillMaxWidth(),
            colors =
                SliderDefaults.colors(
                    activeTrackColor = Primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                    thumbColor = Primary,
                ),
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    desc: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground)
            if (desc.isNotEmpty()) {
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        DesignSwitch(checked = checked, onCheckedChange = onChange)
    }
}
