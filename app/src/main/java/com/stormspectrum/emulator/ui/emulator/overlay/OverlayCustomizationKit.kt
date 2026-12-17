package com.stormspectrum.emulator.ui.emulator.overlay

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Upload
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon

object OverlayCustomizationKit {

    data class ColorSwatch(val hex: String, val label: String, val color: Color)
    data class StyleOption(val key: String, @StringRes val labelRes: Int)
    data class IconChoice(val key: String, @StringRes val labelRes: Int, val fallbackLabel: String, val icon: ImageVector?)
    data class TargetButton(val key: String, @StringRes val labelRes: Int, val fallbackLabel: String = "")

    val ACCENT_SWATCHES = listOf(
        ColorSwatch("", "Auto", Color(0xFF00E5FF)),
        ColorSwatch("#00E5FF", "Cyan", Color(0xFF00E5FF)),
        ColorSwatch("#22C55E", "Emerald", Color(0xFF22C55E)),
        ColorSwatch("#3B82F6", "Cobalt", Color(0xFF3B82F6)),
        ColorSwatch("#A855F7", "Violet", Color(0xFFA855F7)),
        ColorSwatch("#FF2E93", "Neon Pink", Color(0xFFFF2E93)),
        ColorSwatch("#EF4444", "Crimson", Color(0xFFEF4444)),
        ColorSwatch("#F59E0B", "Amber", Color(0xFFF59E0B)),
        ColorSwatch("#FACC15", "Gold", Color(0xFFFACC15)),
        ColorSwatch("#F8FAFC", "Pearl", Color(0xFFF8FAFC)),
    )

    val STICK_STYLES = listOf(
        StyleOption("classic", R.string.ock_stick_classic),
        StyleOption("neon_ring", R.string.ock_stick_neon),
        StyleOption("arcade_octo", R.string.ock_stick_octo),
        StyleOption("tactile_concave", R.string.ock_stick_concave),
        StyleOption("minimal_dot", R.string.ock_stick_minimal),
    )

    val HOTKEY_STYLES = listOf(
        StyleOption("circle", R.string.ock_hk_circle),
        StyleOption("rounded_square", R.string.ock_hk_square),
        StyleOption("pill", R.string.ock_hk_pill),
        StyleOption("minimal", R.string.ock_hk_minimal),
    )

    val ICON_CHOICES = listOf(
        IconChoice("", R.string.hotkey_text, "Text", null),
        IconChoice("bolt", 0, "Bolt", Icons.Filled.Bolt),
        IconChoice("star", 0, "Star", Icons.Filled.Star),
        IconChoice("shield", 0, "Shield", Icons.Filled.Security),
        IconChoice("heart", 0, "Heart", Icons.Filled.Favorite),
        IconChoice("target", 0, "Target", Icons.Filled.GpsFixed),
        IconChoice("gamepad", R.string.ctrl_gamepad, "Gamepad", Icons.Filled.Gamepad),
        IconChoice("play", 0, "Play", Icons.Filled.PlayArrow),
        IconChoice("flash", 0, "Turbo", Icons.Filled.FlashOn),
        IconChoice("history", R.string.hotkey_rewind, "", Icons.Filled.History),
        IconChoice("ff", R.string.hotkey_fast_forward, "", Icons.Filled.FastForward),
        IconChoice("save", R.string.hotkey_save_short, "", Icons.Filled.Save),
        IconChoice("load", R.string.hotkey_load_short, "", Icons.Filled.Upload),
        IconChoice("camera", R.string.hotkey_screenshot, "", Icons.Filled.CameraAlt),
        IconChoice("menu", R.string.hotkey_menu, "", Icons.Filled.Menu),
        IconChoice("reset", R.string.hotkey_reset, "", Icons.Filled.Refresh),
        IconChoice("bookmark", 0, "Slot", Icons.Filled.Bookmark),
        IconChoice("tune", R.string.settings_title, "", Icons.Filled.Tune),
    )

    val TARGET_BUTTONS = listOf(
        TargetButton("A", 0, "A"),
        TargetButton("B", 0, "B"),
        TargetButton("X", 0, "X"),
        TargetButton("Y", 0, "Y"),
        TargetButton("REWIND", R.string.hotkey_rewind),
        TargetButton("FAST_FORWARD", R.string.hotkey_ff_short),
        TargetButton("QUICK_SAVE", R.string.hotkey_save_short),
        TargetButton("QUICK_LOAD", R.string.hotkey_load_short),
        TargetButton("SCREENSHOT", R.string.hotkey_snap_short),
        TargetButton("MENU", R.string.hotkey_menu),
    )

    fun parseColorOrNull(hex: String): Color? {
        if (hex.isBlank()) return null
        return runCatching {
            Color(android.graphics.Color.parseColor(hex.trim()))
        }.getOrNull()
    }

    fun resolveIcon(key: String?): ImageVector? {
        if (key.isNullOrBlank()) return null
        return ICON_CHOICES.firstOrNull { it.key == key }?.icon
    }

    fun resolveIconOverride(overrides: Map<String, String>, buttonKey: String, fallback: ImageVector): ImageVector {
        val raw = overrides[buttonKey] ?: overrides[buttonKey.uppercase()] ?: return fallback
        return resolveIcon(raw) ?: fallback
    }

    fun resolveDpadStyle(styleKey: String?): String = when (styleKey?.lowercase()) {
        "classic" -> "classic"
        else -> "sculpted"
    }

    fun resolveHotkeyShape(styleKey: String): Shape = when (styleKey.lowercase()) {
        "rounded_square" -> RoundedCornerShape(10.dp)
        "pill" -> RoundedCornerShape(16.dp)
        "minimal" -> CircleShape
        else -> CircleShape
    }

    fun applyAccentTint(base: SpectrumButtonStyle, customAccentHex: String): SpectrumButtonStyle {
        val custom = parseColorOrNull(customAccentHex) ?: return base
        return base.copy(
            glow = custom,
            dpadBorder = lerp(base.dpadBorder, custom, 0.55f),
            fire1Top = lerp(base.fire1Top, custom, 0.38f),
            fire1Bottom = lerp(base.fire1Bottom, custom, 0.25f),
        )
    }
}

@Composable
fun OverlayCustomizationSection(
    customAccentHex: String,
    stickStyle: String,
    hotkeyStyle: String,
    buttonIconOverrides: Map<String, String>,
    onAccentChanged: (String) -> Unit,
    onStickStyleChanged: (String) -> Unit,
    onHotkeyStyleChanged: (String) -> Unit,
    onButtonIconChanged: (buttonId: String, iconKey: String) -> Unit,
) {
    val colors = watermelon
    var selectedBtnTarget by remember { mutableStateOf("A") }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = stringResource(R.string.ock_accent_title),
            color = colors.text2,
            fontFamily = WatermelonMono,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        ) {
            OverlayCustomizationKit.ACCENT_SWATCHES.forEach { sw ->
                val selected = customAccentHex.equals(sw.hex, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (sw.hex.isBlank()) colors.surface2 else sw.color)
                        .border(if (selected) 2.5.dp else 1.dp, if (selected) Color.White else colors.line, CircleShape)
                        .clickable { onAccentChanged(sw.hex) },
                    contentAlignment = Alignment.Center,
                ) {
                    if (sw.hex.isBlank()) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.auto), tint = colors.text2, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        Text(
            text = stringResource(R.string.ock_stick_style_title),
            color = colors.text2,
            fontFamily = WatermelonMono,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max)
                .horizontalScroll(rememberScrollState()),
        ) {
            OverlayCustomizationKit.STICK_STYLES.forEach { opt ->
                val selected = stickStyle.equals(opt.key, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) colors.green else colors.surface2)
                        .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(10.dp))
                        .clickable { onStickStyleChanged(opt.key) }
                        .padding(horizontal = 11.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(opt.labelRes),
                        color = if (selected) Color(0xFF05060A) else colors.text,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        softWrap = true,
                    )
                }
            }
        }

        Text(
            text = stringResource(R.string.ock_hotkey_style_title),
            color = colors.text2,
            fontFamily = WatermelonMono,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max)
                .horizontalScroll(rememberScrollState()),
        ) {
            OverlayCustomizationKit.HOTKEY_STYLES.forEach { opt ->
                val selected = hotkeyStyle.equals(opt.key, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) colors.green else colors.surface2)
                        .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(10.dp))
                        .clickable { onHotkeyStyleChanged(opt.key) }
                        .padding(horizontal = 11.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(opt.labelRes),
                        color = if (selected) Color(0xFF05060A) else colors.text,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        softWrap = true,
                    )
                }
            }
        }

        Text(
            text = stringResource(R.string.ock_icons_title),
            color = colors.text2,
            fontFamily = WatermelonMono,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max)
                .horizontalScroll(rememberScrollState()),
        ) {
            OverlayCustomizationKit.TARGET_BUTTONS.forEach { target ->
                val btnKey = target.key
                val btnLbl = if (target.labelRes != 0) stringResource(target.labelRes) else target.fallbackLabel
                val selected = selectedBtnTarget == btnKey
                val hasCustom = !buttonIconOverrides[btnKey].isNullOrBlank()
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) colors.greenDim else colors.surface2)
                        .border(1.dp, if (selected) colors.green else if (hasCustom) colors.green.copy(alpha = 0.5f) else colors.line, RoundedCornerShape(8.dp))
                        .clickable { selectedBtnTarget = btnKey }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (hasCustom) "$btnLbl *" else btnLbl,
                        color = if (selected) colors.green else colors.text,
                        fontFamily = WatermelonMono,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        softWrap = true,
                    )
                }
            }
        }
        val activeIconKey = buttonIconOverrides[selectedBtnTarget].orEmpty()
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        ) {
            OverlayCustomizationKit.ICON_CHOICES.forEach { choice ->
                val selected = activeIconKey == choice.key
                val choiceDesc = if (choice.labelRes != 0) stringResource(choice.labelRes) else choice.fallbackLabel
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (selected) colors.green else colors.surface2)
                        .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(9.dp))
                        .clickable { onButtonIconChanged(selectedBtnTarget, choice.key) },
                    contentAlignment = Alignment.Center,
                ) {
                    if (choice.icon != null) {
                        Icon(choice.icon, contentDescription = choiceDesc, tint = if (selected) Color(0xFF05060A) else colors.text, modifier = Modifier.size(18.dp))
                    } else {
                        Text("Aa", color = if (selected) Color(0xFF05060A) else colors.text, fontFamily = WatermelonMono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
