package com.jagamata.app.ui.onboarding

import android.Manifest
import android.app.Activity
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.jagamata.app.R
import com.jagamata.app.ui.components.JagaCard
import com.jagamata.app.ui.components.JagaSwitch
import com.jagamata.app.ui.components.PrimaryButton
import com.jagamata.app.ui.parent.ChevronTrailing
import com.jagamata.app.ui.parent.FooterCaption
import com.jagamata.app.ui.parent.JagaTopBar
import com.jagamata.app.ui.parent.MascotHeroCard
import com.jagamata.app.ui.parent.RowIcon
import com.jagamata.app.ui.parent.ScreenDecorations
import com.jagamata.app.ui.parent.SettingsRow
import com.jagamata.app.ui.theme.Coral

/**
 * Wizard izin (PRD US-01, DEV-18): kamera, overlay (SYSTEM_ALERT_WINDOW), notifikasi.
 * Ketiganya WAJIB: tombol lanjut baru muncul setelah semuanya aktif dan tidak ada jalur lewati.
 * Izin yang sudah ditolak permanen diarahkan ke Pengaturan Android.
 * Visual mengikuti desain 3135 Izin & Akses.
 */
@Composable
fun PermissionWizardScreen(
    onNext: () -> Unit,
    onBack: () -> Unit = {},
    onOpenCalibration: () -> Unit = onNext,
) {
    val context = LocalContext.current
    var missing by remember { mutableStateOf(RequiredPermissions.missing(context)) }
    // Tujuan ketukan terakhir; kosong = permintaan otomatis saat layar dibuka.
    var tapped by remember { mutableStateOf(emptySet<RequiredPermission>()) }

    // Muat ulang status izin nyata (T8/M21), mis. setelah kembali dari Pengaturan.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) missing = RequiredPermissions.missing(context)
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions(),
        ) { results ->
            missing = RequiredPermissions.missing(context)
            // B10: buka Settings untuk SEMUA izin yang masih kurang dan tidak bisa
            // diminta lagi via dialog (bukan hanya yang pertama) — satu per satu
            // agar tidak menumpuk activity Pengaturan.
            val stillMissing = RequiredPermission.entries.filter { it in tapped && it in missing }
            for (perm in stillMissing) {
                val manifestName = runtimePermissionOf(perm)
                val canAskAgain =
                    manifestName != null &&
                        results[manifestName] == false &&
                        (context as? Activity)?.let {
                            ActivityCompat.shouldShowRequestPermissionRationale(it, manifestName)
                        } == true
                if (!canAskAgain) {
                    RequiredPermissions.openSettings(context, perm)
                    break
                }
            }
        }

    fun request(targets: Set<RequiredPermission>) {
        tapped = targets
        missing = RequiredPermissions.missing(context)
        val wanted = RequiredPermission.entries.filter { it in targets && it in missing }
        val runtime = wanted.mapNotNull(::runtimePermissionOf)
        if (runtime.isNotEmpty()) {
            permissionLauncher.launch(runtime.toTypedArray())
        } else {
            wanted.firstOrNull()?.let { RequiredPermissions.openSettings(context, it) }
        }
    }

    LaunchedEffect(Unit) {
        val runtime = missing.mapNotNull(::runtimePermissionOf)
        if (runtime.isNotEmpty()) permissionLauncher.launch(runtime.toTypedArray())
    }

    // Tombol kembali sistem mengikuti aturan yang sama dengan tombol di layar.
    BackHandler(onBack = onBack)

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
            title = stringResource(R.string.s11_title),
            onBack = onBack,
        )
        Spacer(modifier = Modifier.height(16.dp))
        MascotHeroCard(text = stringResource(R.string.s11_hero))
        Spacer(modifier = Modifier.height(16.dp))
        PermissionRows(
            missing = missing,
            onRequest = { request(setOf(it)) },
            onOpenCalibration = {
                if (missing.isEmpty()) onOpenCalibration() else request(RequiredPermission.entries.toSet())
            },
        )
        FooterCaption(text = stringResource(R.string.s11_footer))
        Spacer(modifier = Modifier.height(24.dp))
        if (missing.isEmpty()) {
            PrimaryButton(
                text = stringResource(R.string.s11_next),
                onClick = onNext,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            val missingNames = missing.map { stringResource(permissionLabel(it)) }.joinToString()
            Text(
                text = stringResource(R.string.s11_missing_warning, missingNames),
                style = MaterialTheme.typography.bodySmall,
                color = Coral,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(12.dp))
            PrimaryButton(
                text = stringResource(R.string.s11_grant_all),
                onClick = { request(RequiredPermission.entries.toSet()) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(modifier = Modifier.height(32.dp))
        ScreenDecorations()
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
private fun PermissionRows(
    missing: Set<RequiredPermission>,
    onRequest: (RequiredPermission) -> Unit,
    onOpenCalibration: () -> Unit,
) {
    JagaCard(contentPadding = PaddingValues(16.dp)) {
        SettingsRow(
            icon = { RowIcon(Icons.Outlined.PhotoCamera) },
            title = stringResource(R.string.perm_camera),
            onClick = { onRequest(RequiredPermission.CAMERA) },
            trailing = {
                JagaSwitch(
                    checked = RequiredPermission.CAMERA !in missing,
                    onCheckedChange = { onRequest(RequiredPermission.CAMERA) },
                )
            },
        )
        Spacer(modifier = Modifier.height(24.dp))
        SettingsRow(
            icon = { RowIcon(Icons.Outlined.Smartphone) },
            title = stringResource(R.string.s11_row_overlay),
            value = permissionStatus(RequiredPermission.OVERLAY, missing),
            onClick = { onRequest(RequiredPermission.OVERLAY) },
            trailing = { ChevronTrailing() },
        )
        Spacer(modifier = Modifier.height(24.dp))
        SettingsRow(
            icon = { RowIcon(Icons.Outlined.Notifications) },
            title = stringResource(R.string.perm_notification),
            value = permissionStatus(RequiredPermission.NOTIFICATION, missing),
            onClick = { onRequest(RequiredPermission.NOTIFICATION) },
            trailing = { ChevronTrailing() },
        )
        Spacer(modifier = Modifier.height(24.dp))
        SettingsRow(
            icon = { RowIcon(Icons.Outlined.Straighten) },
            title = stringResource(R.string.s11_row_calib_next),
            onClick = onOpenCalibration,
            trailing = { ChevronTrailing() },
        )
    }
}

@Composable
private fun permissionStatus(
    permission: RequiredPermission,
    missing: Set<RequiredPermission>,
): String = stringResource(if (permission in missing) R.string.s11_overlay_missing else R.string.perm_granted)

private fun permissionLabel(permission: RequiredPermission): Int =
    when (permission) {
        RequiredPermission.CAMERA -> R.string.perm_camera
        RequiredPermission.NOTIFICATION -> R.string.perm_notification
        RequiredPermission.OVERLAY -> R.string.s11_row_overlay
    }

/** Nama izin runtime, atau null bila izinnya hanya bisa diaktifkan lewat Pengaturan. */
private fun runtimePermissionOf(permission: RequiredPermission): String? =
    when (permission) {
        RequiredPermission.CAMERA -> Manifest.permission.CAMERA
        RequiredPermission.NOTIFICATION ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) Manifest.permission.POST_NOTIFICATIONS else null
        RequiredPermission.OVERLAY -> null
    }
