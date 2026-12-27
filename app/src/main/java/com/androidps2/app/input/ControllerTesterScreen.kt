package com.androidps2.app.input

import android.view.InputDevice
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun ControllerTesterScreen() {
    val connected = remember {
        InputDevice.getDeviceIds().map { InputDevice.getDevice(it) }
    }
    Column(Modifier.padding(16.dp)) {
        Text("Connected Input Devices:")
        connected.forEach { dev ->
            if (dev != null && !dev.isVirtual) {
                Text("- ${dev.name} (vid=${dev.vendorId}, pid=${dev.productId})")
                val p = GamepadMapper.match(dev.vendorId, dev.productId)
                Text("  -> ${p?.name ?: "Unknown (no profile)"}")
            }
        }
    }
}
