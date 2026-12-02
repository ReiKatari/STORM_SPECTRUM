package com.stormspectrum.emulator.model

import kotlinx.serialization.Serializable
import ru.stormgames.spectrum.NativeCore

@Serializable
enum class MagicActionType {
    KEY,
    KEY_COMBO,
    JOYSTICK,
    TURBO_KEY,
    TEXT_MACRO,
    EMULATOR_ACTION,
}

@Serializable
enum class MagicWidgetShape {
    CIRCLE,
    ROUNDED_SQUARE,
    PILL,
    DIAMOND,
    HEXAGON,
}

@Serializable
enum class MagicEmulatorAction {
    PAUSE,
    QUICK_SAVE,
    QUICK_LOAD,
    REWIND,
    FAST_FORWARD,
    TOGGLE_KEYBOARD,
    TAPE_DECK,
    SCREENSHOT,
    RESET,
}

@Serializable
data class MagicButtonWidget(
    val id: String,
    val label: String,
    val iconId: String = "bolt",
    val actionType: MagicActionType = MagicActionType.KEY,
    val primaryKeyCode: Int = NativeCore.VKEY_SPACE,
    val comboKeyCodes: List<Int> = emptyList(),
    val joyMask: Int = 0,
    val macroText: String = "",
    val emuAction: MagicEmulatorAction = MagicEmulatorAction.PAUSE,
    val toggleMode: Boolean = false,
    val shape: MagicWidgetShape = MagicWidgetShape.CIRCLE,
    val colorHex: Long = 0xFF10B981,
    val opacityPercent: Int = 85,
    val sizeDp: Int = 58,
    val showLabel: Boolean = true,
    val showIcon: Boolean = true,
    val portraitX: Float = 0.50f,
    val portraitY: Float = 0.62f,
    val landscapeX: Float = 0.50f,
    val landscapeY: Float = 0.52f,
)

@Serializable
data class MagicControlProfile(
    val id: String,
    val name: String,
    val systemId: Int = NativeCore.SYS_ZX_SPECTRUM,
    val baseJoystickMode: Int = 0,
    val hideDefaultGamepad: Boolean = false,
    val widgets: List<MagicButtonWidget> = emptyList(),
    val updatedAtEpochMs: Long = 0L,
)
