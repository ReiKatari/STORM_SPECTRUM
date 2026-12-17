package com.stormspectrum.emulator.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.model.RomEntry
import com.stormspectrum.emulator.sgw.SgwInstalledMeta
import com.stormspectrum.emulator.sgw.SgwVersionMatcher
import com.stormspectrum.emulator.ui.common.platformCoverPillColor
import com.stormspectrum.emulator.ui.theme.WatermelonColors
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import ru.stormgames.spectrum.NativeCore
import java.util.Locale
import kotlin.math.absoluteValue

fun platformBadgeColors(systemId: Int): Pair<Color, Color> = when (systemId) {
    NativeCore.SYS_ZX_SPECTRUM -> Color(0xFF0284C7) to Color.White
    NativeCore.SYS_ZX_SPECTRUM_NEXT -> Color(0xFF06B6D4) to Color.White
    NativeCore.SYS_ZX80 -> Color(0xFF475569) to Color.White
    NativeCore.SYS_ZX81 -> Color(0xFF334155) to Color.White
    NativeCore.SYS_SINCLAIR_QL -> Color(0xFF7C3AED) to Color.White
    NativeCore.SYS_SAM_COUPE -> Color(0xFFDB2777) to Color.White
    NativeCore.SYS_JUPITER_ACE -> Color(0xFF65A30D) to Color.White
    else -> Color(0xFF0284C7) to Color.White
}

fun resolveRomRegionBadge(rom: RomEntry): Pair<String, String> {
    val regions = SgwVersionMatcher.extractRegionsFromRom(null, rom.fileName, rom.displayTitle)
    val candidate = regions.firstOrNull() ?: rom.region
    return mapRegionToFlagAndCode(candidate)
}

private fun mapRegionToFlagAndCode(region: String): Pair<String, String> {
    return when (region.trim().uppercase(Locale.ROOT)) {
        "US", "USA" -> "\uD83C\uDDFA\uD83C\uDDF8" to "USA"
        "EU", "EUR", "EUROPE", "UK", "GB" -> "\uD83C\uDDEA\uD83C\uDDFA" to "EUR"
        "JP", "JPN", "JAPAN" -> "\uD83C\uDDEF\uD83C\uDDF5" to "JPN"
        "RU", "RUS", "RUSSIA" -> "\uD83C\uDDF7\uD83C\uDDFA" to "RUS"
        "AU", "AUS", "AUSTRALIA" -> "\uD83C\uDDE6\uD83C\uDDFA" to "AUS"
        "KR", "KOR", "KOREA" -> "\uD83C\uDDF0\uD83C\uDDF7" to "KOR"
        "CN", "CHN", "CHINA" -> "\uD83C\uDDE8\uD83C\uDDF3" to "CHN"
        "DE", "GER", "GERMANY" -> "\uD83C\uDDE9\uD83C\uDDEA" to "GER"
        "FR", "FRA", "FRANCE" -> "\uD83C\uDDEB\uD83C\uDDF7" to "FRA"
        "IT", "ITA", "ITALY" -> "\uD83C\uDDEE\uD83C\uDDF9" to "ITA"
        "ES", "SPA", "SPAIN" -> "\uD83C\uDDEA\uD83C\uDDF8" to "SPA"
        "WORLD", "WLD", "WW" -> "\uD83C\uDF10" to "WW"
        else -> "\uD83C\uDF10" to "WW"
    }
}

fun fallbackGradient(title: String): Brush {
    val hash = title.hashCode()
    val h1 = (hash.absoluteValue % 360).toFloat()
    val h2 = ((hash / 360).absoluteValue % 360).toFloat()
    return Brush.linearGradient(listOf(Color.hsl(h1, 0.65f, 0.44f), Color.hsl(h2, 0.58f, 0.24f)))
}

fun formatPlayTime(
    seconds: Long,
    hoursUnit: String = "h",
    minutesUnit: String = "m",
): String {
    if (seconds < 60L) return ""
    val mins = seconds / 60L
    val hours = mins / 60L
    val remMins = mins % 60L
    return if (hours > 0L) "${hours}${hoursUnit} ${remMins}${minutesUnit}" else "${remMins}${minutesUnit}"
}

fun resolveRomBaseVersionLabel(rom: RomEntry, installedMeta: SgwInstalledMeta?): String {
    val baseVer = installedMeta?.version
        ?.let(SgwVersionMatcher::stripVersionPrefix)
        ?.takeIf { it.isNotBlank() }
    if (baseVer != null) return baseVer
    return SgwVersionMatcher.extractVersion(rom.fileName)
        ?.let(SgwVersionMatcher::stripVersionPrefix)
        ?.takeIf { it.isNotBlank() }
        ?: "1.0"
}

fun resolveRomTranslationVersionLabel(installedMeta: SgwInstalledMeta?): String? {
    return installedMeta?.translationVersion
        ?.let(SgwVersionMatcher::stripVersionPrefix)
        ?.takeIf { it.isNotBlank() }
}

fun resolveRomVersionLabel(rom: RomEntry, installedMeta: SgwInstalledMeta?): String {
    val transVer = resolveRomTranslationVersionLabel(installedMeta)
    if (transVer != null) return transVer
    return resolveRomBaseVersionLabel(rom, installedMeta)
}

@Composable
fun RegionBadge(
    flag: String,
    code: String,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color.Black.copy(alpha = 0.40f))
            .padding(horizontal = 4.dp, vertical = 1.5.dp),
    ) {
        Text(
            text = flag,
            fontSize = 10.5.sp,
            lineHeight = 11.5.sp,
        )
        Spacer(Modifier.width(2.dp))
        Text(
            text = code,
            color = Color.White,
            fontFamily = WatermelonMono,
            fontSize = 8.sp,
            lineHeight = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp,
        )
    }
}

@Composable
fun PlatformBadge(
    systemId: Int,
    label: String,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 8.5.sp,
) {
    val bgColor = platformCoverPillColor(systemId)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(bgColor)
            .padding(horizontal = 5.dp, vertical = 2.dp),
    ) {
        Text(
            text = label,
            color = Color.White,
            fontFamily = WatermelonMono,
            fontSize = fontSize,
            lineHeight = fontSize * 1.15f,
            fontWeight = FontWeight.ExtraBold,
        )
    }
}

@Composable
fun RaTrophyBadge(
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 8.sp,
    iconSize: Dp = 10.dp,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xD90F172A))
            .border(0.7.dp, WatermelonColors.gold.copy(alpha = 0.8f), RoundedCornerShape(4.dp))
            .padding(horizontal = 4.dp, vertical = 1.5.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Filled.EmojiEvents,
                contentDescription = null,
                tint = WatermelonColors.gold,
                modifier = Modifier.size(iconSize),
            )
            Spacer(Modifier.width(2.dp))
            Text(
                text = "RA",
                color = WatermelonColors.gold,
                fontFamily = WatermelonMono,
                fontSize = fontSize,
                fontWeight = FontWeight.ExtraBold,
            )
        }
    }
}

@Composable
internal fun CoverMediaChip(tag: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xD90F172A))
            .border(0.7.dp, Color(0x9900E5FF), RoundedCornerShape(4.dp))
            .padding(horizontal = 4.dp, vertical = 1.dp),
    ) {
        Text(
            text = tag,
            color = Color(0xFF00E5FF),
            fontFamily = WatermelonMono,
            fontSize = 7.5.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
internal fun CoverVersionChip(
    text: String,
    accent: Color,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xD90F172A))
            .border(0.7.dp, accent.copy(alpha = 0.72f), RoundedCornerShape(4.dp))
            .padding(horizontal = 4.dp, vertical = 1.dp),
    ) {
        Text(
            text = text,
            color = accent,
            fontFamily = WatermelonMono,
            fontSize = 8.5.sp,
            lineHeight = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
fun ScanlinesOverlay(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.12f)))),
    )
}
