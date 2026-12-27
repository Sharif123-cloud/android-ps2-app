package com.androidps2.app.ui.onboarding

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.androidps2.app.core.CoreImporter
import com.androidps2.app.data.Preset
import com.androidps2.app.data.SettingsRepository
import com.androidps2.app.data.apply
import com.androidps2.app.library.BiosImporter
import kotlinx.coroutines.launch

@Composable
fun OnboardingWizard(repo: SettingsRepository, onDone: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var step by remember { mutableIntStateOf(0) }

    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when (step) {
            0 -> WelcomeStep { step = 1 }
            1 -> CoreImportStep(ctx) { step = 2 }
            2 -> BiosImportStep(ctx) { step = 3 }
            3 -> FolderStep { uri ->
                scope.launch {
                    repo.setGameDir(uri.toString())
                    step = 4
                }
            }
            4 -> PresetStep { preset ->
                scope.launch {
                    val base = repo.defaultSettings()
                    repo.saveDefault(preset.apply(base))
                    repo.setOnboarded(true)
                    onDone()
                }
            }
        }
    }
}

@Composable
private fun WelcomeStep(onNext: () -> Unit) {
    Text("Welcome to ANDROID PS2 APP", style = MaterialTheme.typography.headlineSmall)
    Spacer(Modifier.height(16.dp))
    Text("You need:")
    Text("1) ARMSX2-3.1-sdk26 libemucore.so (ARMv8.0 compatible)")
    Text("2) PS2 BIOS dump (scphXXXXX.bin, ~4 MB)")
    Text("3) PS2 game files (CHD / CSO / ISO)")
    Spacer(Modifier.height(24.dp))
    Button(onClick = onNext) { Text("Get started") }
}

@Composable
private fun CoreImportStep(ctx: android.content.Context, onImported: () -> Unit) {
    val scope = rememberCoroutineScope()
    var status by remember {
        mutableStateOf(
            if (CoreImporter.isImported(ctx))
                "Bundled core already loaded: ${CoreImporter.importedPath(ctx)}"
            else
                "Tap to pick libemucore.so from ARMSX2-3.1-sdk26.apk"
        )
    }
    var busy by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            when (val r = CoreImporter.importFromUri(ctx, uri)) {
                is CoreImporter.ImportResult.Success -> {
                    status = "Imported. Attempting load..."
                    when (val lr = CoreImporter.load(ctx)) {
                        is CoreImporter.LoadResult.LoadedBundled,
                        is CoreImporter.LoadResult.LoadedExternal -> {
                            status = "Core loaded OK"
                            busy = false
                            onImported()
                            return@launch
                        }
                        is CoreImporter.LoadResult.Failed -> {
                            status = "Load failed:\n${lr.message}"
                        }
                        CoreImporter.LoadResult.NotImported -> {
                            status = "Not imported"
                        }
                    }
                }
                is CoreImporter.ImportResult.Failure -> {
                    status = "Import failed: ${r.message}"
                }
            }
            busy = false
        }
    }

    Text("Core Setup", style = MaterialTheme.typography.headlineSmall)
    Spacer(Modifier.height(8.dp))
    Text(
        "If libemucore.so was bundled via GitHub Actions, it is already loaded. " +
            "Otherwise pick libemucore.so from ARMSX2-3.1-sdk26.apk.",
        style = MaterialTheme.typography.bodySmall
    )
    Spacer(Modifier.height(16.dp))
    Text(status)
    Spacer(Modifier.height(16.dp))
    Button(
        onClick = {
            if (CoreImporter.isImported(ctx)) {
                val lr = CoreImporter.load(ctx)
                if (lr is CoreImporter.LoadResult.Failed) {
                    status = lr.message
                } else {
                    onImported()
                }
            } else {
                picker.launch(arrayOf("*/*"))
            }
        },
        enabled = !busy
    ) {
        Text(if (CoreImporter.isImported(ctx)) "Continue with Core" else "Pick libemucore.so")
    }
    if (!CoreImporter.isImported(ctx)) {
        TextButton(onClick = { picker.launch(arrayOf("*/*")) }, enabled = !busy) {
            Text("Pick .so file manually")
        }
    }
}

@Composable
private fun BiosImportStep(ctx: android.content.Context, onImported: () -> Unit) {
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf("Tap to pick your PS2 BIOS file") }
    var busy by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            val r = BiosImporter.importFromUri(ctx, uri)
            if (r.ok) {
                status = "BIOS valid: ${r.region} (md5=${r.md5})"
                busy = false
                onImported()
            } else {
                status = "Invalid BIOS: ${r.reason} (md5=${r.md5})"
                busy = false
            }
        }
    }

    Text("Import PS2 BIOS", style = MaterialTheme.typography.headlineSmall)
    Spacer(Modifier.height(8.dp))
    Text("Pick scphXXXXX.bin (~4 MB)", style = MaterialTheme.typography.bodySmall)
    Spacer(Modifier.height(16.dp))
    Text(status)
    Spacer(Modifier.height(16.dp))
    Button(onClick = { picker.launch(arrayOf("*/*")) }, enabled = !busy) {
        Text(if (busy) "Working..." else "Pick BIOS")
    }
}

@Composable
private fun FolderStep(onPicked: (Uri) -> Unit) {
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) onPicked(uri)
    }

    Text("Choose Game Folder", style = MaterialTheme.typography.headlineSmall)
    Spacer(Modifier.height(8.dp))
    Text("Pick a folder containing .chd / .cso / .iso files")
    Spacer(Modifier.height(16.dp))
    Button(onClick = { launcher.launch(null) }) { Text("Select folder") }
}

@Composable
private fun PresetStep(onChosen: (Preset) -> Unit) {
    Text("Choose Preset", style = MaterialTheme.typography.headlineSmall)
    Spacer(Modifier.height(16.dp))
    Preset.values().forEach { p ->
        Button(
            onClick = { onChosen(p) },
            modifier = Modifier.padding(4.dp).fillMaxWidth()
        ) {
            Text(p.label)
        }
    }
}
