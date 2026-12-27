package com.androidps2.app.ui.game

import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.androidps2.app.CoreBridge
import com.androidps2.app.NativeBridge
import com.androidps2.app.core.CoreImporter
import com.androidps2.app.data.DeviceProfile
import com.androidps2.app.data.SettingsRepository
import com.androidps2.app.engine.AutoTuneEngine
import com.androidps2.app.input.InputWriter
import com.androidps2.app.input.TouchOverlay
import com.androidps2.app.library.BiosImporter
import com.androidps2.app.saves.MemoryCardManager
import kotlinx.coroutines.launch

@Composable
fun GameScreen(
    repo: SettingsRepository,
    serial: String,
    path: String,
    onBack: () -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var surfaceAttached by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("Preparing...") }

    LaunchedEffect(serial) {
        if (!CoreImporter.isImported(ctx)) {
            statusText = "Core not imported. Go to Settings -> Core."
            return@LaunchedEffect
        }
        if (!BiosImporter.isImported(ctx)) {
            statusText = "BIOS not imported. Go to Settings -> BIOS."
            return@LaunchedEffect
        }
        val loadRes = CoreImporter.load(ctx)
        if (loadRes is CoreImporter.LoadResult.Failed) {
            statusText = "Core load failed: ${loadRes.message}"
            return@LaunchedEffect
        }

        NativeBridge.nativeAudioStart(48000)
        InputWriter.attach()
        CoreBridge.initialize()

        val device = DeviceProfile.detect(ctx)
        val settings = repo.effectiveSettings(serial, device)
        val mc = MemoryCardManager(ctx)
        mc.ensureCard(serial)

        CoreBridge.setSettingInt("ee_cycle_rate", settings.eeCycleRate)
        CoreBridge.setSettingInt("ee_cycle_skip", settings.eeCycleSkip)
        CoreBridge.setSetting("blending_accuracy", settings.blendingAccuracy.name)
        CoreBridge.setSetting("hw_download_mode", settings.hwDownloadMode.name)
        CoreBridge.setSetting("mtvu", settings.mtvu.toString())
        CoreBridge.setSettingInt("resolution_scale", settings.internalResolution)
        CoreBridge.setSetting("renderer", settings.renderer.name)

        val tuner = AutoTuneEngine(
            getFrameTimeUs = { CoreBridge.runFrame() },
            apply = { s ->
                CoreBridge.setSettingInt("ee_cycle_rate", s.eeCycleRate)
                CoreBridge.setSetting("blending_accuracy", s.blendingAccuracy.name)
                CoreBridge.setSetting("hw_download_mode", s.hwDownloadMode.name)
                CoreBridge.setSetting("mtvu", s.mtvu.toString())
                CoreBridge.setSettingInt("ee_cycle_skip", s.eeCycleSkip)
            },
            persist = { s -> scope.launch { repo.saveGameProfile(serial, s) } }
        )
        tuner.start(settings)
        statusText = "Running (OpenGL 1x, Auto-Tune active)"
    }

    DisposableEffect(Unit) {
        onDispose {
            InputWriter.detach()
            NativeBridge.nativeAudioStop()
            CoreBridge.shutdown()
        }
    }

    Box(Modifier.fillMaxSize()) {
        AndroidView(
            factory = { c ->
                SurfaceView(c).apply {
                    holder.addCallback(object : SurfaceHolder.Callback {
                        override fun surfaceCreated(holder: SurfaceHolder) {
                            surfaceAttached = true
                        }
                        override fun surfaceChanged(
                            holder: SurfaceHolder, format: Int, width: Int, height: Int
                        ) {
                        }
                        override fun surfaceDestroyed(holder: SurfaceHolder) {
                            surfaceAttached = false
                        }
                    })
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        TouchOverlay(
            onButton = { b, p -> InputWriter.setButton(b, p) },
            onStick = { lx, ly, rx, ry -> InputWriter.setStick(lx, ly, rx, ry) }
        )

        Row(
            Modifier.fillMaxWidth().padding(8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            TextButton(onClick = onBack) { Text("Back", color = Color.White) }
            Text(statusText, color = Color.Yellow)
        }
    }
}
