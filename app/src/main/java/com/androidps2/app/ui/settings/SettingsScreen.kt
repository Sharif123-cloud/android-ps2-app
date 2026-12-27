package com.androidps2.app.ui.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.androidps2.app.core.CoreImporter
import com.androidps2.app.data.EmulatorSettings
import com.androidps2.app.data.SettingsRepository
import com.androidps2.app.library.BiosImporter
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(repo: SettingsRepository, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var s by remember { mutableStateOf(EmulatorSettings()) }
    var coreStatus by remember { mutableStateOf("") }
    var biosStatus by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        s = repo.defaultSettings()
        coreStatus = if (CoreImporter.isImported(ctx)) {
            if (CoreImporter.load(ctx) is CoreImporter.LoadResult.LoadedBundled)
                "Bundled core active"
            else
                "Imported: ${CoreImporter.importedPath(ctx)}"
        } else "Not imported"

        biosStatus = if (BiosImporter.isImported(ctx))
            "Imported: ${BiosImporter.importedPath(ctx)}"
        else "Not imported"
    }

    fun update(n: EmulatorSettings) {
        s = n
        scope.launch { repo.saveDefault(n) }
    }

    val corePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                when (val r = CoreImporter.importFromUri(ctx, uri)) {
                    is CoreImporter.ImportResult.Success -> {
                        when (val lr = CoreImporter.load(ctx)) {
                            is CoreImporter.LoadResult.LoadedBundled ->
                                coreStatus = "Bundled core active"
                            is CoreImporter.LoadResult.LoadedExternal ->
                                coreStatus = "External core loaded"
                            is CoreImporter.LoadResult.Failed ->
                                coreStatus = "Load failed: ${lr.message}"
                            CoreImporter.LoadResult.NotImported ->
                                coreStatus = "Not imported"
                        }
                    }
                    is CoreImporter.ImportResult.Failure ->
                        coreStatus = "Import failed: ${r.message}"
                }
            }
        }
    }

    val biosPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val r = BiosImporter.importFromUri(ctx, uri)
                biosStatus = if (r.ok) "Valid: ${r.region}" else "Invalid: ${r.reason}"
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Settings") })
        }
    ) { padding ->
        Column(
            Modifier.padding(padding).padding(16.dp).verticalScroll(rememberScrollState())
        ) {
            Text("Core", style = MaterialTheme.typography.titleMedium)
            Text(coreStatus, style = MaterialTheme.typography.bodySmall)
            Button(onClick = { corePicker.launch(arrayOf("*/*")) }) {
                Text("Import libemucore.so (-sdk26)")
            }
            Spacer(Modifier.height(12.dp))

            Text("BIOS", style = MaterialTheme.typography.titleMedium)
            Text(biosStatus, style = MaterialTheme.typography.bodySmall)
            Button(onClick = { biosPicker.launch(arrayOf("*/*")) }) {
                Text("Import BIOS")
            }
            Spacer(Modifier.height(24.dp))

            Text("Renderer Settings", style = MaterialTheme.typography.titleMedium)
            RendererRow(s.renderer) { update(s.copy(renderer = it)) }
            SliderRow(
                "Resolution: ${s.internalResolution}x",
                s.internalResolution.toFloat(), 1f, 5f
            ) {
                update(s.copy(internalResolution = it.toInt()))
            }
            Toggle("VSync", s.vsync) { update(s.copy(vsync = it)) }
            Toggle("No-interlacing", s.noInterlacing) { update(s.copy(noInterlacing = it)) }
            Toggle("Texture filtering", s.textureFiltering) {
                update(s.copy(textureFiltering = it))
            }
            Toggle("Mipmapping", s.mipmapping) { update(s.copy(mipmapping = it)) }

            Spacer(Modifier.height(12.dp))
            Text("Performance", style = MaterialTheme.typography.titleMedium)
            Toggle("MTVU", s.mtvu) { update(s.copy(mtvu = it)) }
            Toggle("Fast boot", s.fastBoot) { update(s.copy(fastBoot = it)) }
            SliderRow(
                "EE cycle rate: ${s.eeCycleRate}",
                s.eeCycleRate.toFloat(), -3f, 3f
            ) {
                update(s.copy(eeCycleRate = it.toInt()))
            }
            SliderRow(
                "EE cycle skip: ${s.eeCycleSkip}",
                s.eeCycleSkip.toFloat(), 0f, 3f
            ) {
                update(s.copy(eeCycleSkip = it.toInt()))
            }
            BlendingRow(s.blendingAccuracy) { update(s.copy(blendingAccuracy = it)) }
            HwDownloadRow(s.hwDownloadMode) { update(s.copy(hwDownloadMode = it)) }

            Spacer(Modifier.height(12.dp))
            Text("Quality", style = MaterialTheme.typography.titleMedium)
            Toggle("Widescreen patches", s.widescreenPatches) {
                update(s.copy(widescreenPatches = it))
            }
            Toggle("Cheats", s.cheatsEnabled) { update(s.copy(cheatsEnabled = it)) }
            Toggle("Show FPS", s.showFps) { update(s.copy(showFps = it)) }
        }
    }
}

@Composable
private fun Toggle(label: String, v: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.padding(vertical = 4.dp).fillMaxWidth()) {
        Text(label, Modifier.weight(1f))
        Switch(checked = v, onCheckedChange = onChange)
    }
}

@Composable
private fun SliderRow(
    label: String, v: Float, min: Float, max: Float,
    onChange: (Float) -> Unit
) {
    Column(Modifier.padding(vertical = 8.dp)) {
        Text(label)
        Slider(
            value = v,
            valueRange = min..max,
            onValueChange = onChange,
            steps = (max - min).toInt() - 1
        )
    }
}

@Composable
private fun RendererRow(
    cur: EmulatorSettings.Renderer,
    onChange: (EmulatorSettings.Renderer) -> Unit
) {
    Text("Renderer: ${cur.name}")
    Row {
        EmulatorSettings.Renderer.values().forEach { r ->
            TextButton(onClick = { onChange(r) }) { Text(r.name) }
        }
    }
}

@Composable
private fun BlendingRow(
    cur: EmulatorSettings.BlendingAccuracy,
    onChange: (EmulatorSettings.BlendingAccuracy) -> Unit
) {
    Text("Blending: ${cur.name}")
    Row {
        EmulatorSettings.BlendingAccuracy.values().forEach { b ->
            TextButton(onClick = { onChange(b) }) { Text(b.name) }
        }
    }
}

@Composable
private fun HwDownloadRow(
    cur: EmulatorSettings.HwDownloadMode,
    onChange: (EmulatorSettings.HwDownloadMode) -> Unit
) {
    Text("HW download: ${cur.name}")
    Row {
        EmulatorSettings.HwDownloadMode.values().forEach { m ->
            TextButton(onClick = { onChange(m) }) { Text(m.name) }
        }
    }
}
