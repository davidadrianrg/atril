package com.davidadrianrg.atril.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.davidadrianrg.atril.RomMSyncApplication
import com.davidadrianrg.atril.core.i18n.tr
import com.davidadrianrg.atril.data.local.SettingsDataStore
import com.davidadrianrg.atril.data.repository.SettingsRepository
import com.davidadrianrg.atril.ui.components.FolderPickerDialog
import com.davidadrianrg.atril.ui.components.Panel
import com.davidadrianrg.atril.ui.viewmodel.ConfigViewModel
import com.davidadrianrg.atril.util.rememberAllFilesAccess
import com.davidadrianrg.atril.util.requestAllFilesAccess

/**
 * Asistente de primer arranque: RomM (o modo solo local) → permiso de
 * almacenamiento → ruta de las ROMs. Reemplaza el "primer uso = pantalla de
 * Ajustes sin ayuda" y pide de una vez lo que antes se configuraba a ciegas.
 */
@Composable
fun OnboardingScreen(onFinished: () -> Unit) {
    val context = LocalContext.current
    // LocalContext es la Activity: hay que subir al Application para el cast.
    val container = (context.applicationContext as RomMSyncApplication).container
    val viewModel: ConfigViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                ConfigViewModel(
                    container.settingsRepository,
                    container.romRepository,
                    container.saveSyncManager,
                    container.appUpdateChecker,
                    container.apkInstallHelper,
                )
            }
        },
    )
    val settings by viewModel.settings.collectAsState()
    val storageGranted = rememberAllFilesAccess()

    var step by rememberSaveable { mutableStateOf(0) }
    var serverUrl by rememberSaveable { mutableStateOf("") }
    var apiKey by rememberSaveable { mutableStateOf("") }
    var romsRoot by rememberSaveable { mutableStateOf("") }
    var retroBase by rememberSaveable { mutableStateOf("") }
    var showRomsPicker by remember { mutableStateOf(false) }
    var usingQr by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StepDots(step = step, total = 4)
            Spacer(Modifier.weight(1f))
            if (step > 0) {
                TextButton(onClick = { step -= 1 }) { Text(tr("onboarding.back")) }
            }
        }

        when (step) {
            0 -> StepWelcome(onNext = { step = 1 })
            1 -> StepRomm(
                serverUrl = serverUrl,
                apiKey = apiKey,
                configured = settings.isConfigured,
                localOnly = settings.localOnly,
                onUrlChange = {
                    serverUrl = it
                    viewModel.setServerUrl(it.trim())
                },
                onApiKey = {
                    apiKey = it
                    viewModel.setApiKey(it.trim())
                },
                onLocalOnly = {
                    viewModel.useLocalOnly()
                    step = 2
                },
                onNext = { step = 2 },
            )
            2 -> StepStorage(
                granted = storageGranted,
                romsRoot = romsRoot,
                retroBase = retroBase,
                onGrant = { requestAllFilesAccess(context) },
                onRomsChange = {
                    romsRoot = it
                    viewModel.setRomsRootPath(it.trim())
                },
                onRetroChange = {
                    retroBase = it
                    viewModel.setRetroArchBasePath(it.trim())
                },
                onPickFolder = { showRomsPicker = true },
                onNext = { step = 3 },
            )
            else -> StepDone(
                configured = settings.isConfigured,
                localOnly = settings.localOnly,
                romsRoot = settings.romsRootPath,
                granted = storageGranted,
                onGrant = { requestAllFilesAccess(context) },
                onFinish = onFinished,
            )
        }
    }

    if (showRomsPicker) {
        FolderPickerDialog(
            initialPath = romsRoot.ifBlank { SettingsDataStore.DEFAULT_ROMS_PATH },
            onDismiss = { showRomsPicker = false },
            onSelect = { path ->
                romsRoot = path
                viewModel.setRomsRootPath(path)
                showRomsPicker = false
            },
        )
    }
}

@Composable
private fun StepDots(step: Int, total: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(total) { index ->
            androidx.compose.foundation.layout.Box(
                Modifier
                    .size(8.dp)
                    .background(
                        if (index <= step) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant,
                        androidx.compose.foundation.shape.RoundedCornerShape(999.dp),
                    ),
            )
        }
    }
}

@Composable
private fun StepWelcome(onNext: () -> Unit) {
    Panel {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Icon(
                Icons.Outlined.SportsEsports,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(44.dp),
            )
            Text(tr("onboarding.welcome.title"), style = MaterialTheme.typography.headlineSmall)
            Text(tr("onboarding.welcome.body"), style = MaterialTheme.typography.bodyMedium)
            Bullets(
                listOf(
                    tr("onboarding.welcome.bullet_server"),
                    tr("onboarding.welcome.bullet_storage"),
                    tr("onboarding.welcome.bullet_adjust_later"),
                ),
            )
            Button(onClick = onNext, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                Text(tr("onboarding.next"))
            }
        }
    }
}

@Composable
private fun StepRomm(
    serverUrl: String,
    apiKey: String,
    configured: Boolean,
    localOnly: Boolean,
    onUrlChange: (String) -> Unit,
    onApiKey: (String) -> Unit,
    onLocalOnly: () -> Unit,
    onNext: () -> Unit,
) {
    Panel {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Icon(
                Icons.Outlined.CloudDownload,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp),
            )
            Text(tr("onboarding.romm.title"), style = MaterialTheme.typography.headlineSmall)
            Text(tr("onboarding.romm.body"), style = MaterialTheme.typography.bodyMedium)
            OutlinedTextField(
                value = serverUrl,
                onValueChange = onUrlChange,
                label = { Text(tr("settings.server.url")) },
                placeholder = { Text(tr("settings.server.url_placeholder")) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = apiKey,
                onValueChange = onApiKey,
                label = { Text(tr("settings.server.api_key")) },
                placeholder = { Text("rmm_…") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                tr("onboarding.romm.hint"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (configured) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(6.dp))
                    Text(tr("onboarding.romm.connected"), color = MaterialTheme.colorScheme.primary)
                }
            } else if (localOnly) {
                Text(tr("romm.disconnected_local"), color = MaterialTheme.colorScheme.secondary)
            }
            OutlinedButton(onClick = onLocalOnly, modifier = Modifier.fillMaxWidth()) {
                Text(tr("romm.local_only"))
            }
            Button(onClick = onNext, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                Text(tr("onboarding.next"))
            }
        }
    }
}

@Composable
private fun StepStorage(
    granted: Boolean,
    romsRoot: String,
    retroBase: String,
    onGrant: () -> Unit,
    onRomsChange: (String) -> Unit,
    onRetroChange: (String) -> Unit,
    onPickFolder: () -> Unit,
    onNext: () -> Unit,
) {
    Panel {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Icon(
                Icons.Outlined.Folder,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp),
            )
            Text(tr("onboarding.storage.title"), style = MaterialTheme.typography.headlineSmall)
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (granted) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(6.dp))
                    Text(tr("onboarding.storage.granted"), color = MaterialTheme.colorScheme.primary)
                } else {
                    Button(onClick = onGrant) { Text(tr("onboarding.storage.grant")) }
                }
            }
            OutlinedTextField(
                value = romsRoot,
                onValueChange = onRomsChange,
                label = { Text(tr("settings.roms.title")) },
                placeholder = { Text(SettingsDataStore.DEFAULT_ROMS_PATH) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedButton(onClick = onPickFolder, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Folder, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(tr("onboarding.storage.pick"))
            }
            OutlinedTextField(
                value = retroBase,
                onValueChange = onRetroChange,
                label = { Text(tr("onboarding.storage.retroarch")) },
                placeholder = { Text(SettingsDataStore.DEFAULT_RETROARCH_PATH) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                tr("onboarding.storage.retroarch_hint"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = onNext, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                Text(tr("onboarding.next"))
            }
        }
    }
}

@Composable
private fun StepDone(
    configured: Boolean,
    localOnly: Boolean,
    romsRoot: String,
    granted: Boolean,
    onGrant: () -> Unit,
    onFinish: () -> Unit,
) {
    Panel {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(tr("onboarding.done.title"), style = MaterialTheme.typography.headlineSmall)
            SummaryRow(
                tr("onboarding.done.mode"),
                when {
                    configured -> tr("onboarding.done.mode_romm")
                    localOnly -> tr("onboarding.done.mode_local")
                    else -> tr("onboarding.done.mode_later")
                },
            )
            SummaryRow(tr("onboarding.done.roms"), romsRoot.ifBlank { tr("onboarding.done.not_set") })
            SummaryRow(
                tr("onboarding.done.storage"),
                if (granted) tr("onboarding.storage.granted") else tr("onboarding.done.storage_missing"),
            )
            if (!granted) {
                TextButton(onClick = onGrant) { Text(tr("onboarding.storage.grant")) }
            }
            Button(
                onClick = onFinish,
                enabled = granted,
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Text(tr("onboarding.done.start"))
            }
            if (!granted) {
                Text(
                    tr("onboarding.done.storage_block"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row {
        Text(label, Modifier.width(130.dp), style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Bullets(items: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items.forEach { item ->
            Row {
                Text("•  ", color = MaterialTheme.colorScheme.primary)
                Text(item, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
