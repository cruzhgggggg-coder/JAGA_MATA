package com.jagamata.app.ui.parent

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.jagamata.app.R
import com.jagamata.app.data.PinPolicy
import com.jagamata.app.data.SettingsRepository
import com.jagamata.app.service.UninstallProtection
import com.jagamata.app.ui.components.JagaCard
import com.jagamata.app.ui.theme.Coral
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Aksi yang menunggu verifikasi PIN. */
private enum class ProtectedAction(val title: Int, val desc: Int) {
    DISABLE(R.string.up_pin_disable_title, R.string.up_pin_disable_desc),
    UNINSTALL(R.string.up_pin_uninstall_title, R.string.up_pin_uninstall_desc),
}

/** Kartu "Cegah Penghapusan Aplikasi": switch Device Admin + tombol uninstall, keduanya dijaga PIN. */
@Composable
internal fun UninstallProtectionCard(settingsRepo: SettingsRepository) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tamperedAt by settingsRepo.protectionTamperedAt.collectAsState(initial = 0L)
    var active by remember { mutableStateOf(UninstallProtection.isActive(context)) }
    var pendingAction by remember { mutableStateOf<ProtectedAction?>(null) }

    // Status bisa berubah di layar sistem, jadi dibaca ulang setiap kembali ke aplikasi.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) active = UninstallProtection.isActive(context)
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    pendingAction?.let { action ->
        ConfirmPinDialog(
            title = stringResource(action.title),
            desc = stringResource(action.desc),
            onVerify = { verifyPinWithLockout(settingsRepo, it) },
            onDismiss = { pendingAction = null },
            onVerified = {
                pendingAction = null
                scope.launch {
                    val removed = UninstallProtection.deactivate(context, pinVerified = true)
                    active = !removed
                    when {
                        !removed -> toast(context, R.string.up_error_still_active)
                        action == ProtectedAction.UNINSTALL -> context.startActivity(UninstallProtection.uninstallIntent(context))
                    }
                }
            },
        )
    }

    JagaCard(contentPadding = PaddingValues(16.dp)) {
        ToggleRow(
            title = stringResource(R.string.up_switch_title),
            desc = stringResource(R.string.up_switch_desc),
            checked = active,
            onChange = { enable ->
                if (enable) {
                    runCatching { context.startActivity(UninstallProtection.activationIntent(context)) }
                        .onFailure { toast(context, R.string.up_error_unsupported) }
                } else {
                    pendingAction = ProtectedAction.DISABLE
                }
            },
        )
        if (!active && tamperedAt > 0L) {
            // B7: format tanggal dari resource, Locale.forLanguageTag (bukan Locale("id")).
            val time =
                remember(tamperedAt) {
                    val pattern = context.getString(R.string.up_tampered_date_format)
                    SimpleDateFormat(pattern, Locale.forLanguageTag("id")).format(Date(tamperedAt))
                }
            Text(
                text = stringResource(R.string.up_tampered, time),
                style = MaterialTheme.typography.bodySmall,
                color = Coral,
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.up_limitation_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedButton(
            onClick = { pendingAction = ProtectedAction.UNINSTALL },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.up_uninstall), color = Coral)
        }
    }
}

private fun toast(
    context: Context,
    message: Int,
) = Toast.makeText(context, message, Toast.LENGTH_SHORT).show()

@Composable
private fun ConfirmPinDialog(
    title: String,
    desc: String,
    onVerify: suspend (String) -> PinCheckOutcome,
    onDismiss: () -> Unit,
    onVerified: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<Int?>(null) }
    var verifying by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(desc, style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        if (it.length <= PinPolicy.PIN_LENGTH && it.all { c -> c in '0'..'9' }) {
                            pin = it
                            error = null
                        }
                    },
                    label = { Text(stringResource(R.string.pin_create_field)) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                error?.let { Text(stringResource(it), style = MaterialTheme.typography.bodySmall, color = Coral) }
            }
        },
        confirmButton = {
            Button(
                enabled = pin.length == PinPolicy.PIN_LENGTH && !verifying,
                onClick = {
                    verifying = true
                    scope.launch {
                        when (onVerify(pin)) {
                            PinCheckOutcome.OK -> onVerified()
                            PinCheckOutcome.WRONG -> error = R.string.up_error_wrong_pin
                            PinCheckOutcome.LOCKED -> error = R.string.hc_settings_pin_err_locked
                        }
                        pin = ""
                        verifying = false
                    }
                },
            ) {
                Text(stringResource(R.string.up_confirm))
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
