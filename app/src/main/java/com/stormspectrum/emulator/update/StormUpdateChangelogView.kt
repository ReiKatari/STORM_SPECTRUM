package com.stormspectrum.emulator.update

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.BuildConfig
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone


internal sealed interface ReleaseNoteBlock {
    data class Heading(val text: String, val level: Int) : ReleaseNoteBlock
    data class Bullet(val text: String) : ReleaseNoteBlock
    data class TableRow(val cells: List<String>) : ReleaseNoteBlock
    data class Paragraph(val text: String) : ReleaseNoteBlock
    data object Divider : ReleaseNoteBlock
}


internal val HTML_TAG_REGEX = Regex("</?(?:details|summary|b|i|br\\s*/?)>", RegexOption.IGNORE_CASE)

internal fun normalizeReleaseLocaleCode(raw: String): String {
    val clean = raw.trim().lowercase(Locale.ROOT).replace('_', '-')
    return when {
        clean == "in" || clean.startsWith("in-") -> "id" + clean.removePrefix("in")
        clean == "iw" || clean.startsWith("iw-") -> "he" + clean.removePrefix("iw")
        else -> clean
    }
}

internal fun matchReleaseLanguageHeading(rawHeading: String): String? {
    val trimmed = rawHeading.trim()
        .removePrefix("###").removePrefix("##").removePrefix("#")
        .trim()
        .trim('[', ']', '(', ')')
        .lowercase(Locale.ROOT)
        .replace('_', '-')
    return when {
        trimmed == "ru" || trimmed.contains("\u0440\u0443\u0441\u0441\u043a\u0438\u0439") || trimmed.contains("russian") -> "ru"
        trimmed == "en" || trimmed.contains("english") || trimmed.contains("\u0430\u043d\u0433\u043b\u0438\u0439\u0441\u043a") -> "en"
        trimmed == "de" || trimmed.contains("deutsch") || trimmed.contains("german") -> "de"
        trimmed == "es" || trimmed.contains("español") || trimmed.contains("espanol") || trimmed.contains("spanish") -> "es"
        trimmed == "fr" || trimmed.contains("français") || trimmed.contains("francais") || trimmed.contains("french") -> "fr"
        trimmed == "id" || trimmed.contains("bahasa indonesia") || trimmed.contains("indonesian") -> "id"
        trimmed == "it" || trimmed.contains("italiano") || trimmed.contains("italian") -> "it"
        trimmed == "ja" || trimmed.contains("日本語") || trimmed.contains("japanese") -> "ja"
        trimmed == "ko" || trimmed.contains("한국어") || trimmed.contains("korean") -> "ko"
        trimmed == "hi" || trimmed.contains("हिन्दी") || trimmed.contains("हिंदी") || trimmed.contains("hindi") -> "hi"
        trimmed == "pt-br" || trimmed == "pt" || trimmed.contains("português") || trimmed.contains("portugues") || trimmed.contains("portuguese") ->
            if (trimmed.contains("br")) "pt-br" else "pt"
        trimmed == "zh-hans" || trimmed == "zh-cn" || trimmed == "zh" || trimmed.contains("简体中文") || trimmed.contains("中文") || trimmed.contains("chinese") ->
            if (trimmed.contains("hans") || trimmed.contains("cn") || trimmed.contains("简体")) "zh-hans" else "zh"
        else -> null
    }
}

internal fun selectLocalizedReleaseNotes(raw: String, locale: Locale = Locale.getDefault()): String {
    val normalized = raw.replace("\r\n", "\n")
    val lines = normalized.lines()
    val commentTagRegex = Regex("""<!--\s*lang\s*:\s*([a-zA-Z_-]+)\s*-->""", RegexOption.IGNORE_CASE)
    val commentEndRegex = Regex("""<!--\s*/lang\s*-->""", RegexOption.IGNORE_CASE)
    val htmlCommentLineRegex = Regex("""^\s*<!--.*-->\s*$""")

    // Pass 1: explicit <!-- lang:XX --> ... <!-- /lang --> blocks
    val markerSections = linkedMapOf<String, MutableList<String>>()
    var activeMarker: String? = null
    for (line in lines) {
        val startMatch = commentTagRegex.find(line)
        if (startMatch != null) {
            activeMarker = normalizeReleaseLocaleCode(startMatch.groupValues[1])
            markerSections.getOrPut(activeMarker) { mutableListOf() }
            val stripped = line.replace(commentTagRegex, "").replace(commentEndRegex, "").trimEnd()
            if (stripped.isNotBlank()) markerSections[activeMarker]?.add(stripped)
            if (commentEndRegex.containsMatchIn(line)) activeMarker = null
            continue
        }
        if (commentEndRegex.containsMatchIn(line)) {
            activeMarker = null
            continue
        }
        val current = activeMarker
        if (current != null && !htmlCommentLineRegex.matches(line)) {
            markerSections[current]?.add(line)
        }
    }

    // Pass 2: Markdown heading sections (## RU / ## English / ...)
    val headingSections = linkedMapOf<String, MutableList<String>>()
    if (markerSections.size < 2) {
        var activeHeadingLang: String? = null
        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.startsWith("## ") || trimmed.startsWith("### ")) {
                val detected = matchReleaseLanguageHeading(trimmed)
                if (detected != null) {
                    activeHeadingLang = detected
                    headingSections.getOrPut(detected) { mutableListOf() }
                    continue
                }
            }
            val current = activeHeadingLang
            if (current != null && !htmlCommentLineRegex.matches(line)) {
                headingSections[current]?.add(line)
            }
        }
    }

    val chosenMap = when {
        markerSections.size >= 2 -> markerSections
        headingSections.size >= 2 -> headingSections
        else -> null
    }
    if (chosenMap == null) {
        return lines.filterNot { htmlCommentLineRegex.matches(it) }.joinToString("\n").trim()
    }

    val lang = normalizeReleaseLocaleCode(locale.language)
    val country = locale.country.lowercase(Locale.ROOT)
    val script = locale.script.lowercase(Locale.ROOT)
    val candidates = buildList {
        if (lang.isNotEmpty() && script.isNotEmpty()) add("$lang-$script")
        if (lang.isNotEmpty() && country.isNotEmpty()) add("$lang-$country")
        if (lang == "zh") {
            add("zh-hans")
            add("zh-cn")
        }
        if (lang.isNotEmpty()) add(lang)
        if (lang == "pt") add("pt-br")
        add("en")
        add("ru")
    }

    val picked = candidates.firstNotNullOfOrNull { key ->
        chosenMap[key]?.takeIf { list -> list.any { it.isNotBlank() } }
            ?: chosenMap.entries.firstOrNull { (k, list) ->
                k.substringBefore('-') == key.substringBefore('-') && list.any { it.isNotBlank() }
            }?.value
    } ?: chosenMap.values.firstOrNull { list -> list.any { it.isNotBlank() } }

    return picked
        ?.filterNot { htmlCommentLineRegex.matches(it) }
        ?.joinToString("\n")
        ?.trim()
        ?: normalized.trim()
}

internal fun parseReleaseNotes(raw: String): List<ReleaseNoteBlock> {
    val lines = raw.replace("\r\n", "\n").lines()
    val result = mutableListOf<ReleaseNoteBlock>()
    for (line in lines) {
        var trimmed = HTML_TAG_REGEX.replace(line, "").trim()
        if (trimmed.startsWith(">")) {
            trimmed = trimmed.removePrefix(">").trim()
        }
        when {
            trimmed.isEmpty() -> continue
            trimmed.startsWith("<!--") && trimmed.endsWith("-->") -> continue
            trimmed == "---" || trimmed == "***" || trimmed == "___" -> {
                result += ReleaseNoteBlock.Divider
            }
            trimmed.startsWith("### ") -> {
                result += ReleaseNoteBlock.Heading(trimmed.removePrefix("### ").trim(), 3)
            }
            trimmed.startsWith("## ") -> {
                result += ReleaseNoteBlock.Heading(trimmed.removePrefix("## ").trim(), 2)
            }
            trimmed.startsWith("# ") -> {
                result += ReleaseNoteBlock.Heading(trimmed.removePrefix("# ").trim(), 1)
            }
            trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                result += ReleaseNoteBlock.Bullet(trimmed.drop(2).trim())
            }
            trimmed.startsWith("|") && trimmed.endsWith("|") -> {
                val cells = trimmed.trim('|').split('|').map { it.trim() }
                val isAlignRow = cells.isNotEmpty() && cells.all { cell ->
                    cell.isNotEmpty() && cell.all { ch -> ch == '-' || ch == ':' || ch == ' ' }
                }
                if (!isAlignRow && cells.any { it.isNotEmpty() }) {
                    result += ReleaseNoteBlock.TableRow(cells)
                }
            }
            else -> {
                result += ReleaseNoteBlock.Paragraph(trimmed)
            }
        }
    }
    return result
}

internal fun buildInlineStyledText(
    text: String,
    baseColor: Color,
    boldColor: Color,
    codeColor: Color,
): AnnotatedString = buildAnnotatedString {
    var i = 0
    while (i < text.length) {
        when {
            text.startsWith("**", i) -> {
                val end = text.indexOf("**", i + 2)
                if (end > i + 2) {
                    withStyle(SpanStyle(color = boldColor, fontWeight = FontWeight.Bold)) {
                        append(text.substring(i + 2, end))
                    }
                    i = end + 2
                } else {
                    withStyle(SpanStyle(color = baseColor)) { append("**") }
                    i += 2
                }
            }
            text[i] == '`' -> {
                val end = text.indexOf('`', i + 1)
                if (end > i + 1) {
                    withStyle(
                        SpanStyle(
                            color = codeColor,
                            fontFamily = WatermelonMono,
                            fontWeight = FontWeight.Medium,
                        )
                    ) {
                        append(text.substring(i + 1, end))
                    }
                    i = end + 1
                } else {
                    withStyle(SpanStyle(color = baseColor)) { append('`') }
                    i += 1
                }
            }
            else -> {
                val nextBold = text.indexOf("**", i)
                val nextCode = text.indexOf('`', i)
                val nextSpecial = listOf(nextBold, nextCode).filter { it >= 0 }.minOrNull() ?: text.length
                val end = if (nextSpecial == i) i + 1 else nextSpecial
                withStyle(SpanStyle(color = baseColor)) {
                    append(text.substring(i, end))
                }
                i = end
            }
        }
    }
}

internal fun formatPublishedDate(rawIso: String): String {
    val clean = rawIso.trim()
    if (clean.isBlank()) return ""
    val patterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd",
    )
    for (pattern in patterns) {
        val parsed = runCatching {
            SimpleDateFormat(pattern, Locale.ROOT).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }.parse(clean)
        }.getOrNull()
        if (parsed != null) {
            return runCatching {
                SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(parsed)
            }.getOrDefault("")
        }
    }
    return ""
}


@Composable
fun StormAppChangelogDialog(
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    val cleanVer = remember {
        com.stormspectrum.emulator.BuildConfig.VERSION_NAME.trim().removePrefix("v").removePrefix("V")
    }
    val locale = remember { Locale.getDefault() }
    val localizedNotes = remember(cleanVer, locale) {
        val raw = StormAppChangelogCatalog.notesFor(cleanVer, locale)
        parseReleaseNotes(raw)
    }

    com.stormspectrum.emulator.ui.common.StormDsDialogScaffold(
        onDismiss = onDismiss,
        title = stringResource(R.string.changelog_dialog_title),
        subtitle = "STORM SPECTRUM $cleanVer",
        icon = Icons.Filled.SystemUpdate,
        maxWidth = 680.dp,
    ) {
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.greenDim)
                        .border(1.dp, colors.green, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = cleanVer,
                        color = colors.green,
                        fontFamily = WatermelonMono,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = stringResource(R.string.changelog_current_badge),
                    color = colors.text2,
                    fontFamily = SpaceGrotesk,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.height(2.dp))
            localizedNotes.forEach { block ->
                when (block) {
                    is ReleaseNoteBlock.Heading -> {
                        Text(
                            text = block.text,
                            color = colors.green,
                            fontFamily = SpaceGrotesk,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
                        )
                    }
                    is ReleaseNoteBlock.Bullet -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "-",
                                color = colors.green,
                                fontFamily = WatermelonMono,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = buildInlineStyledText(block.text, colors.text, colors.green, colors.green),
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    is ReleaseNoteBlock.Paragraph -> {
                        Text(
                            text = buildInlineStyledText(block.text, colors.text2, colors.green, colors.green),
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp,
                        )
                    }
                    is ReleaseNoteBlock.TableRow -> {
                        Text(
                            text = block.cells.joinToString(" | "),
                            color = colors.text2,
                            fontFamily = WatermelonMono,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                        )
                    }
                    ReleaseNoteBlock.Divider -> {
                        Spacer(Modifier.height(4.dp))
                    }
                }
            }
        }
    }
}

private object StormAppChangelogCatalog {
    fun notesFor(version: String, locale: Locale): String {
        val lang = normalizeReleaseLocaleCode(locale.toLanguageTag())
        return when (lang) {
            "ru" -> """
### \u0412\u0435\u0440\u0441\u0438\u044f $version
- \u041d\u043e\u0432\u044b\u0439 \u0435\u0434\u0438\u043d\u044b\u0439 \u0434\u0432\u0443\u0445\u0441\u0435\u043a\u0446\u0438\u043e\u043d\u043d\u044b\u0439 \u0444\u0438\u043b\u044c\u0442\u0440 \u0431\u0438\u0431\u043b\u0438\u043e\u0442\u0435\u043a\u0438 (\u043a\u0430\u0442\u0435\u0433\u043e\u0440\u0438\u044f + \u0432\u0441\u0435 10 \u043e\u0444\u0438\u0446\u0438\u0430\u043b\u044c\u043d\u044b\u0445 \u043f\u043b\u0430\u0442\u0444\u043e\u0440\u043c \u0431\u0435\u0437 \u0441\u043e\u043a\u0440\u0430\u0449\u0435\u043d\u0438\u0439).
- \u0418\u0441\u043f\u0440\u0430\u0432\u043b\u0435\u043d \u0437\u0430\u0445\u0432\u0430\u0442 D-Pad \u0438 \u043e\u0441\u0435\u0439 \u0433\u0435\u0439\u043c\u043f\u0430\u0434\u0430 \u0432 REDEFINE KEYS \u0438 \u0432 \u0438\u0433\u0440\u0435 (AXIS_HAT_X/Y, AXIS_X/Y).
- \u041e\u0431\u043d\u043e\u0432\u043b\u0435\u043d \u043a\u0430\u0442\u0430\u043b\u043e\u0433 Vulkan-\u0434\u0440\u0430\u0439\u0432\u0435\u0440\u043e\u0432 \u0434\u043e STORM DRIVER 13.0.0 \u0441 \u0442\u043e\u0447\u043d\u044b\u043c \u043e\u0442\u043e\u0431\u0440\u0430\u0436\u0435\u043d\u0438\u0435\u043c \u0430\u043a\u0442\u0438\u0432\u043d\u043e\u0433\u043e \u0441\u0438\u0441\u0442\u0435\u043c\u043d\u043e\u0433\u043e \u0438 \u043f\u043e\u043b\u044c\u0437\u043e\u0432\u0430\u0442\u0435\u043b\u044c\u0441\u043a\u043e\u0433\u043e \u0434\u0440\u0430\u0439\u0432\u0435\u0440\u0430.
- \u041e\u0431\u043d\u043e\u0432\u043b\u0435\u043d\u0438\u0435 \u043f\u0440\u0438\u043b\u043e\u0436\u0435\u043d\u0438\u044f \u043f\u0435\u0440\u0435\u0432\u0435\u0434\u0435\u043d\u043e \u043d\u0430 \u0441\u0442\u0430\u0431\u0438\u043b\u044c\u043d\u044b\u0439 \u043a\u0430\u043d\u0430\u043b \u0441 \u0434\u0432\u0443\u043c\u044f \u0437\u0435\u0440\u043a\u0430\u043b\u0430\u043c\u0438 (GitHub \u0438 STORM GAMES WORLD) \u0438 \u043f\u0440\u043e\u0432\u0435\u0440\u043a\u043e\u0439 SHA-256.
- \u041f\u043e\u043b\u043d\u0430\u044f 12-\u044f\u0437\u044b\u0447\u043d\u0430\u044f \u043b\u043e\u043a\u0430\u043b\u0438\u0437\u0430\u0446\u0438\u044f (\u0432\u043a\u043b\u044e\u0447\u0430\u044f Bahasa Indonesia), \u0441\u0442\u0430\u0442\u0438\u0441\u0442\u0438\u043a\u0430 \u0438\u0433\u0440\u043e\u043a\u0430 \u0438 \u0432\u0441\u0442\u0440\u043e\u0435\u043d\u043d\u044b\u0439 \u0432\u044b\u0431\u043e\u0440 \u043f\u0430\u043f\u043e\u043a \u0434\u043b\u044f Android TV, \u0433\u0435\u0439\u043c\u043f\u0430\u0434\u0430 \u0438 Air-Mouse.
- \u0423\u0441\u043a\u043e\u0440\u0435\u043d \u0445\u043e\u043b\u043e\u0434\u043d\u044b\u0439 \u0437\u0430\u043f\u0443\u0441\u043a \u0437\u0430 \u0441\u0447\u0435\u0442 \u0432\u044b\u043d\u043e\u0441\u0430 \u0441\u043a\u0430\u043d\u0438\u0440\u043e\u0432\u0430\u043d\u0438\u044f \u0430\u0441\u0441\u0435\u0442\u043e\u0432 \u0438 \u043a\u0435\u0448\u0430 \u043c\u0435\u0442\u0430\u0434\u0430\u043d\u043d\u044b\u0445 \u0432 \u0444\u043e\u043d\u043e\u0432\u044b\u0439 \u043f\u043e\u0442\u043e\u043a.
            """.trimIndent()
            else -> """
### Version $version
- New unified 2-dropdown library filter bar (categories + all 10 official platforms with full names).
- Fixed D-Pad and analog/hat capture in REDEFINE KEYS and gameplay (AXIS_HAT_X/Y, AXIS_X/Y).
- Upgraded Vulkan Driver Manager to STORM DRIVER 13.0.0 with accurate active custom vs system driver status.
- Stable-only dual-mirror updater (GitHub + STORM GAMES WORLD) with SHA-256 integrity verification.
- Complete 12-language localization (including Bahasa Indonesia), Player Statistics, and TV/Gamepad/Air-Mouse folder picker.
- Faster cold startup by moving asset extraction and metadata scanning to background IO threads.
            """.trimIndent()
        }
    }
}
