package com.androidps2.app.input

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

@Composable
fun TouchOverlay(
    onButton: (Int, Boolean) -> Unit,
    onStick: (Float, Float, Float, Float) -> Unit
) {
    var lx by remember { mutableFloatStateOf(0f) }
    var ly by remember { mutableFloatStateOf(0f) }
    var rx by remember { mutableFloatStateOf(0f) }
    var ry by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(lx, ly, rx, ry) {
        onStick(lx, ly, rx, ry)
    }

    Box(Modifier.fillMaxSize()) {
        AnalogStick(Modifier.align(Alignment.BottomStart).padding(16.dp)) { x, y ->
            lx = x
            ly = y
        }
        AnalogStick(Modifier.align(Alignment.BottomEnd).padding(16.dp)) { x, y ->
            rx = x
            ry = y
        }
        Column(
            Modifier.align(Alignment.CenterEnd).padding(end = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GameButton("△") { onButton(InputWriter.BTN_TRIANGLE, it) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GameButton("□") { onButton(InputWriter.BTN_SQUARE, it) }
                GameButton("○") { onButton(InputWriter.BTN_CIRCLE, it) }
            }
            GameButton("✕") { onButton(InputWriter.BTN_CROSS, it) }
        }
        Row(
            Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                GameButton("L1") { onButton(InputWriter.BTN_L1, it) }
                GameButton("L2") { onButton(InputWriter.BTN_L2, it) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                GameButton("R1") { onButton(InputWriter.BTN_R1, it) }
                GameButton("R2") { onButton(InputWriter.BTN_R2, it) }
            }
        }
        Row(
            Modifier.align(Alignment.Center).padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            GameButton("SELECT") { onButton(InputWriter.BTN_SELECT, it) }
            GameButton("START") { onButton(InputWriter.BTN_START, it) }
        }
    }
}

@Composable
private fun GameButton(label: String, onPress: (Boolean) -> Unit) {
    Box(
        Modifier
            .size(64.dp)
            .clip(CircleShape)
            .background(Color(0x88_00_00_00))
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { onPress(true) },
                    onDragEnd = { onPress(false) },
                    onDragCancel = { onPress(false) },
                    onDrag = { _, _ -> }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Color.White)
    }
}

@Composable
private fun AnalogStick(modifier: Modifier, onMove: (Float, Float) -> Unit) {
    Box(
        modifier
            .size(160.dp)
            .clip(CircleShape)
            .background(Color(0x44_FF_FF_FF))
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { pos ->
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        onMove(
                            ((pos.x - cx) / cx).coerceIn(-1f, 1f),
                            ((pos.y - cy) / cy).coerceIn(-1f, 1f)
                        )
                    },
                    onDrag = { change, _ ->
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        onMove(
                            ((change.position.x - cx) / cx).coerceIn(-1f, 1f),
                            ((change.position.y - cy) / cy).coerceIn(-1f, 1f)
                        )
                    },
                    onDragEnd = { onMove(0f, 0f) },
                    onDragCancel = { onMove(0f, 0f) }
                )
            }
    )
}
