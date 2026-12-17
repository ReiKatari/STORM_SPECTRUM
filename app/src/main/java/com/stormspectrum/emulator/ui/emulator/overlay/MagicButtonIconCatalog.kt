package com.stormspectrum.emulator.ui.emulator.overlay

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Anchor
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Dangerous
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.East
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Flare
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Hexagon
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.NorthWest
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.RotateLeft
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SportsMartialArts
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.West
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.Album
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.res.stringResource
import com.stormspectrum.emulator.R

enum class MagicIconCategory(@StringRes val labelRes: Int) {
    COMBAT(R.string.magic_icon_cat_combat),
    MOVEMENT(R.string.magic_icon_cat_movement),
    ADVENTURE(R.string.magic_icon_cat_adventure),
    MEDIA_PC(R.string.magic_icon_cat_media),
    SYSTEM(R.string.magic_icon_cat_system),
    SYMBOLS(R.string.magic_icon_cat_symbols),
}

enum class MagicCustomGlyph {
    SWORD,
    BOMB,
    SKULL,
    FLOPPY,
    CASSETTE,
    CROWN,
}

data class MagicIconDef(
    val id: String,
    val category: MagicIconCategory,
    val label: String,
    val vector: ImageVector? = null,
    val customGlyph: MagicCustomGlyph? = null,
    @StringRes val labelRes: Int = 0,
) {
    @Composable
    fun localizedLabel(): String = if (labelRes != 0) stringResource(labelRes) else label
}

// 72 distinct named icons across 6 categories (12 per category)
val ALL_MAGIC_ICONS: List<MagicIconDef> = listOf(
    // COMBAT (12)
    MagicIconDef("sword", MagicIconCategory.COMBAT, "Sword", customGlyph = MagicCustomGlyph.SWORD),
    MagicIconDef("shield", MagicIconCategory.COMBAT, "Shield", vector = Icons.Filled.Shield),
    MagicIconDef("target", MagicIconCategory.COMBAT, "Target", vector = Icons.Filled.GpsFixed),
    MagicIconDef("bolt", MagicIconCategory.COMBAT, "Bolt", vector = Icons.Filled.Bolt),
    MagicIconDef("fire", MagicIconCategory.COMBAT, "Fire", vector = Icons.Filled.LocalFireDepartment),
    MagicIconDef("bomb", MagicIconCategory.COMBAT, "Bomb", customGlyph = MagicCustomGlyph.BOMB),
    MagicIconDef("blast", MagicIconCategory.COMBAT, "Blast", vector = Icons.Filled.Flare),
    MagicIconDef("crosshair", MagicIconCategory.COMBAT, "Aim", vector = Icons.Filled.MyLocation),
    MagicIconDef("martial", MagicIconCategory.COMBAT, "Kick", vector = Icons.Filled.SportsMartialArts),
    MagicIconDef("rocket", MagicIconCategory.COMBAT, "Missile", vector = Icons.Filled.RocketLaunch),
    MagicIconDef("skull", MagicIconCategory.COMBAT, "Skull", customGlyph = MagicCustomGlyph.SKULL),
    MagicIconDef("danger", MagicIconCategory.COMBAT, "Danger", vector = Icons.Filled.Dangerous),

    // MOVEMENT (12)
    MagicIconDef("jump", MagicIconCategory.MOVEMENT, "Jump", vector = Icons.Filled.ArrowUpward),
    MagicIconDef("crouch", MagicIconCategory.MOVEMENT, "Crouch", vector = Icons.Filled.ArrowDownward),
    MagicIconDef("left", MagicIconCategory.MOVEMENT, "Left", vector = Icons.Filled.West),
    MagicIconDef("right", MagicIconCategory.MOVEMENT, "Right", vector = Icons.Filled.East),
    MagicIconDef("up_left", MagicIconCategory.MOVEMENT, "Up-Left", vector = Icons.Filled.NorthWest),
    MagicIconDef("up_right", MagicIconCategory.MOVEMENT, "Up-Right", vector = Icons.Filled.NorthEast),
    MagicIconDef("run", MagicIconCategory.MOVEMENT, "Run", vector = Icons.Filled.DirectionsRun),
    MagicIconDef("walk", MagicIconCategory.MOVEMENT, "Walk", vector = Icons.Filled.DirectionsWalk),
    MagicIconDef("turn_right", MagicIconCategory.MOVEMENT, "Turn R", vector = Icons.Filled.RotateRight),
    MagicIconDef("turn_left", MagicIconCategory.MOVEMENT, "Turn L", vector = Icons.Filled.RotateLeft),
    MagicIconDef("swap", MagicIconCategory.MOVEMENT, "Swap", vector = Icons.Filled.SwapVert),
    MagicIconDef("anchor", MagicIconCategory.MOVEMENT, "Anchor", vector = Icons.Filled.Anchor),

    // ADVENTURE (12)
    MagicIconDef("look", MagicIconCategory.ADVENTURE, "Look", vector = Icons.Filled.Visibility),
    MagicIconDef("pickup", MagicIconCategory.ADVENTURE, "Take", vector = Icons.Filled.PanTool),
    MagicIconDef("talk", MagicIconCategory.ADVENTURE, "Talk", vector = Icons.Filled.Forum),
    MagicIconDef("inventory", MagicIconCategory.ADVENTURE, "Bag", vector = Icons.Filled.Backpack),
    MagicIconDef("key", MagicIconCategory.ADVENTURE, "Key", vector = Icons.Filled.VpnKey),
    MagicIconDef("door", MagicIconCategory.ADVENTURE, "Door", vector = Icons.Filled.MeetingRoom),
    MagicIconDef("spell", MagicIconCategory.ADVENTURE, "Spell", vector = Icons.Filled.AutoAwesome),
    MagicIconDef("potion", MagicIconCategory.ADVENTURE, "Potion", vector = Icons.Filled.LocalDrink),
    MagicIconDef("map", MagicIconCategory.ADVENTURE, "Map", vector = Icons.Filled.Explore),
    MagicIconDef("book", MagicIconCategory.ADVENTURE, "Book", vector = Icons.Filled.MenuBook),
    MagicIconDef("coins", MagicIconCategory.ADVENTURE, "Gold", vector = Icons.Filled.MonetizationOn),
    MagicIconDef("magic", MagicIconCategory.ADVENTURE, "Magic", vector = Icons.Filled.AutoFixHigh),

    // MEDIA_PC (12)
    MagicIconDef("disk", MagicIconCategory.MEDIA_PC, "Disk", vector = Icons.Filled.Album),
    MagicIconDef("floppy", MagicIconCategory.MEDIA_PC, "Floppy", customGlyph = MagicCustomGlyph.FLOPPY),
    MagicIconDef("tape", MagicIconCategory.MEDIA_PC, "Tape", vector = Icons.Filled.Audiotrack),
    MagicIconDef("cassette", MagicIconCategory.MEDIA_PC, "Cassette", customGlyph = MagicCustomGlyph.CASSETTE),
    MagicIconDef("keyboard", MagicIconCategory.MEDIA_PC, "Keys", vector = Icons.Filled.Keyboard),
    MagicIconDef("terminal", MagicIconCategory.MEDIA_PC, "Enter", vector = Icons.Filled.Terminal),
    MagicIconDef("gamepad", MagicIconCategory.MEDIA_PC, "Pad", vector = Icons.Filled.Gamepad),
    MagicIconDef("esports", MagicIconCategory.MEDIA_PC, "Joy", vector = Icons.Filled.SportsEsports),
    MagicIconDef("computer", MagicIconCategory.MEDIA_PC, "PC", vector = Icons.Filled.Computer),
    MagicIconDef("memory", MagicIconCategory.MEDIA_PC, "RAM", vector = Icons.Filled.Memory),
    MagicIconDef("code", MagicIconCategory.MEDIA_PC, "Code", vector = Icons.Filled.Code),
    MagicIconDef("sd_card", MagicIconCategory.MEDIA_PC, "Card", vector = Icons.Filled.SdStorage),

    // SYSTEM (12)
    MagicIconDef("pause", MagicIconCategory.SYSTEM, "Pause", vector = Icons.Filled.Pause),
    MagicIconDef("play", MagicIconCategory.SYSTEM, "Play", vector = Icons.Filled.PlayArrow),
    MagicIconDef("stop", MagicIconCategory.SYSTEM, "Stop", vector = Icons.Filled.Stop),
    MagicIconDef("save", MagicIconCategory.SYSTEM, "Save", vector = Icons.Filled.Save, labelRes = R.string.hotkey_save_short),
    MagicIconDef("load", MagicIconCategory.SYSTEM, "Load", vector = Icons.Filled.FileOpen, labelRes = R.string.hotkey_load_short),
    MagicIconDef("rewind", MagicIconCategory.SYSTEM, "", vector = Icons.Filled.FastRewind, labelRes = R.string.hotkey_rewind),
    MagicIconDef("fast_forward", MagicIconCategory.SYSTEM, "FF", vector = Icons.Filled.FastForward, labelRes = R.string.hotkey_ff_short),
    MagicIconDef("screenshot", MagicIconCategory.SYSTEM, "Snap", vector = Icons.Filled.CameraAlt, labelRes = R.string.hotkey_snap_short),
    MagicIconDef("reset", MagicIconCategory.SYSTEM, "Reset", vector = Icons.Filled.RestartAlt, labelRes = R.string.hotkey_reset),
    MagicIconDef("zoom_in", MagicIconCategory.SYSTEM, "Zoom", vector = Icons.Filled.ZoomIn),
    MagicIconDef("lock", MagicIconCategory.SYSTEM, "Lock", vector = Icons.Filled.Lock),
    MagicIconDef("unlock", MagicIconCategory.SYSTEM, "Unlock", vector = Icons.Filled.LockOpen),

    // SYMBOLS (12)
    MagicIconDef("star", MagicIconCategory.SYMBOLS, "Star", vector = Icons.Filled.Star),
    MagicIconDef("heart", MagicIconCategory.SYMBOLS, "Heart", vector = Icons.Filled.Favorite),
    MagicIconDef("crown", MagicIconCategory.SYMBOLS, "Crown", customGlyph = MagicCustomGlyph.CROWN),
    MagicIconDef("trophy", MagicIconCategory.SYMBOLS, "Trophy", vector = Icons.Filled.EmojiEvents),
    MagicIconDef("flag", MagicIconCategory.SYMBOLS, "Flag", vector = Icons.Filled.Flag),
    MagicIconDef("diamond", MagicIconCategory.SYMBOLS, "Gem", vector = Icons.Filled.Diamond),
    MagicIconDef("hexagon", MagicIconCategory.SYMBOLS, "Hex", vector = Icons.Filled.Hexagon),
    MagicIconDef("dice", MagicIconCategory.SYMBOLS, "Dice", vector = Icons.Filled.Casino),
    MagicIconDef("bulb", MagicIconCategory.SYMBOLS, "Idea", vector = Icons.Filled.Lightbulb),
    MagicIconDef("snow", MagicIconCategory.SYMBOLS, "Ice", vector = Icons.Filled.AcUnit),
    MagicIconDef("water", MagicIconCategory.SYMBOLS, "Water", vector = Icons.Filled.WaterDrop),
    MagicIconDef("warning", MagicIconCategory.SYMBOLS, "Alert", vector = Icons.Filled.Warning),
)

private val ICON_MAP: Map<String, MagicIconDef> = ALL_MAGIC_ICONS.associateBy { it.id }

fun findMagicIcon(iconId: String): MagicIconDef =
    ICON_MAP[iconId] ?: ALL_MAGIC_ICONS.first { it.id == "bolt" }

@Composable
fun MagicButtonIcon(
    iconId: String,
    tint: Color,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val def = findMagicIcon(iconId)
    val vec = def.vector
    if (vec != null) {
        Icon(
            imageVector = vec,
            contentDescription = def.localizedLabel(),
            tint = tint,
            modifier = modifier.size(size),
        )
        return
    }
    val glyph = def.customGlyph ?: MagicCustomGlyph.SWORD
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = (w * 0.09f).coerceAtLeast(1.5f)
        when (glyph) {
            MagicCustomGlyph.SWORD -> {
                val blade = Path().apply {
                    moveTo(w * 0.82f, h * 0.14f)
                    lineTo(w * 0.34f, h * 0.62f)
                    lineTo(w * 0.38f, h * 0.66f)
                    lineTo(w * 0.86f, h * 0.18f)
                    close()
                }
                drawPath(blade, color = tint)
                drawLine(tint, Offset(w * 0.24f, h * 0.52f), Offset(w * 0.48f, h * 0.76f), strokeWidth = stroke * 1.1f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.36f, h * 0.64f), Offset(w * 0.18f, h * 0.82f), strokeWidth = stroke * 1.2f, cap = StrokeCap.Round)
                drawCircle(tint, radius = w * 0.06f, center = Offset(w * 0.17f, h * 0.83f))
            }
            MagicCustomGlyph.BOMB -> {
                drawCircle(tint, radius = w * 0.28f, center = Offset(w * 0.46f, h * 0.60f))
                drawLine(tint, Offset(w * 0.60f, h * 0.38f), Offset(w * 0.74f, h * 0.24f), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.74f, h * 0.16f), Offset(w * 0.74f, h * 0.26f), strokeWidth = stroke * 0.8f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.74f, h * 0.24f), Offset(w * 0.84f, h * 0.20f), strokeWidth = stroke * 0.8f, cap = StrokeCap.Round)
            }
            MagicCustomGlyph.SKULL -> {
                drawCircle(tint, radius = w * 0.27f, center = Offset(w * 0.50f, h * 0.42f))
                drawRoundRect(tint, topLeft = Offset(w * 0.34f, h * 0.56f), size = Size(w * 0.32f, h * 0.24f), cornerRadius = CornerRadius(w * 0.06f))
                drawCircle(Color.Black.copy(alpha = 0.55f), radius = w * 0.07f, center = Offset(w * 0.39f, h * 0.43f))
                drawCircle(Color.Black.copy(alpha = 0.55f), radius = w * 0.07f, center = Offset(w * 0.61f, h * 0.43f))
            }
            MagicCustomGlyph.FLOPPY -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.16f, h * 0.16f),
                    size = Size(w * 0.68f, h * 0.68f),
                    cornerRadius = CornerRadius(w * 0.08f),
                    style = Stroke(width = stroke, join = StrokeJoin.Round),
                )
                drawRect(tint, topLeft = Offset(w * 0.30f, h * 0.18f), size = Size(w * 0.38f, h * 0.22f))
                drawRect(tint, topLeft = Offset(w * 0.28f, h * 0.54f), size = Size(w * 0.44f, h * 0.28f))
            }
            MagicCustomGlyph.CASSETTE -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.12f, h * 0.24f),
                    size = Size(w * 0.76f, h * 0.52f),
                    cornerRadius = CornerRadius(w * 0.08f),
                    style = Stroke(width = stroke, join = StrokeJoin.Round),
                )
                drawCircle(tint, radius = w * 0.085f, center = Offset(w * 0.34f, h * 0.50f), style = Stroke(width = stroke * 0.9f))
                drawCircle(tint, radius = w * 0.085f, center = Offset(w * 0.66f, h * 0.50f), style = Stroke(width = stroke * 0.9f))
                drawLine(tint, Offset(w * 0.28f, h * 0.68f), Offset(w * 0.72f, h * 0.68f), strokeWidth = stroke * 0.9f, cap = StrokeCap.Round)
            }
            MagicCustomGlyph.CROWN -> {
                val crown = Path().apply {
                    moveTo(w * 0.14f, h * 0.74f)
                    lineTo(w * 0.16f, h * 0.32f)
                    lineTo(w * 0.36f, h * 0.50f)
                    lineTo(w * 0.50f, h * 0.24f)
                    lineTo(w * 0.64f, h * 0.50f)
                    lineTo(w * 0.84f, h * 0.32f)
                    lineTo(w * 0.86f, h * 0.74f)
                    close()
                }
                drawPath(crown, color = tint)
            }
        }
    }
}
