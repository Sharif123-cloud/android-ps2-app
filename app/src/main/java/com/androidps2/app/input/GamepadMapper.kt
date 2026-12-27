package com.androidps2.app.input

import android.view.KeyEvent

data class GamepadProfile(
    val name: String,
    val vendorId: Int,
    val productId: Int,
    val mapping: Map<Int, Int>
)

object GamepadMapper {
    private val KNOWN = listOf(
        GamepadProfile(
            "DualShock 4", 0x054C, 0x09CC, mapOf(
                KeyEvent.KEYCODE_BUTTON_A to InputWriter.BTN_CROSS,
                KeyEvent.KEYCODE_BUTTON_B to InputWriter.BTN_CIRCLE,
                KeyEvent.KEYCODE_BUTTON_X to InputWriter.BTN_SQUARE,
                KeyEvent.KEYCODE_BUTTON_Y to InputWriter.BTN_TRIANGLE,
                KeyEvent.KEYCODE_BUTTON_L1 to InputWriter.BTN_L1,
                KeyEvent.KEYCODE_BUTTON_R1 to InputWriter.BTN_R1,
                KeyEvent.KEYCODE_BUTTON_L2 to InputWriter.BTN_L2,
                KeyEvent.KEYCODE_BUTTON_R2 to InputWriter.BTN_R2,
                KeyEvent.KEYCODE_BUTTON_START to InputWriter.BTN_START,
                KeyEvent.KEYCODE_BUTTON_SELECT to InputWriter.BTN_SELECT,
                KeyEvent.KEYCODE_DPAD_UP to InputWriter.BTN_UP,
                KeyEvent.KEYCODE_DPAD_DOWN to InputWriter.BTN_DOWN,
                KeyEvent.KEYCODE_DPAD_LEFT to InputWriter.BTN_LEFT,
                KeyEvent.KEYCODE_DPAD_RIGHT to InputWriter.BTN_RIGHT
            )
        ),
        GamepadProfile(
            "Xbox Wireless", 0x045E, 0x02FD, mapOf(
                KeyEvent.KEYCODE_BUTTON_A to InputWriter.BTN_CROSS,
                KeyEvent.KEYCODE_BUTTON_B to InputWriter.BTN_CIRCLE,
                KeyEvent.KEYCODE_BUTTON_X to InputWriter.BTN_SQUARE,
                KeyEvent.KEYCODE_BUTTON_Y to InputWriter.BTN_TRIANGLE,
                KeyEvent.KEYCODE_BUTTON_START to InputWriter.BTN_START,
                KeyEvent.KEYCODE_BUTTON_SELECT to InputWriter.BTN_SELECT
            )
        )
    )

    fun match(vendorId: Int, productId: Int): GamepadProfile? =
        KNOWN.firstOrNull { it.vendorId == vendorId && it.productId == productId }

    fun ps2Code(profile: GamepadProfile?, keyCode: Int): Int? =
        profile?.mapping?.get(keyCode)
}
