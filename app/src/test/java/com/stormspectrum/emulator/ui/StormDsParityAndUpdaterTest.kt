package com.stormspectrum.emulator.ui

import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.ui.emulator.overlay.ButtonThemeManager
import com.stormspectrum.emulator.ui.emulator.skin.SpectrumSkinId
import com.stormspectrum.emulator.update.StormUpdateMirrorClient
import com.stormspectrum.emulator.vulkandriver.DriverRepoCategory
import com.stormspectrum.emulator.vulkandriver.VulkanDriverRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.stormgames.spectrum.NativeCore
import java.io.File

/**
 * Verifies 1:1 STORM DS parity invariants across Vulkan driver repositories,
 * STORM GAMES WORLD mirror sanitization, 11 Android locale resources,
 * Windows SpectrumLocalization.cs, TopAppBar / NavRailView ordering, and 85% dialog scaffolds.
 */
class StormDsParityAndUpdaterTest {

    private val forbiddenDashes = listOf('\u2014', '\u2013', '\u2012', '\u2015')

    private fun resolveRepoRoot(): File {
        var cur: File? = File(".").canonicalFile
        while (cur != null) {
            if (File(cur, "app/src/main/res/values/strings.xml").isFile) {
                return cur
            }
            cur = cur.parentFile
        }
        error("Could not locate STORM SPECTRUM repository root from ${File(".").canonicalPath}")
    }

    @Test
    fun vulkanRepositoriesMatchStormDs15Catalog() {
        val repos = VulkanDriverRepository.ALL_REPOSITORIES
        assertEquals(15, repos.size)
        val ids = repos.map { it.id }.toSet()
        listOf(
            "storm_driver", "kimchi", "balemuni", "mrpurple", "weabchan",
            "whitebelyash", "crueter_8elite", "amaral", "winnative", "ak_turnip",
            "stevenmx_ci", "the412banner", "vauzi_710", "stevenmx_tools", "malisx2",
        ).forEach { expectedId ->
            assertTrue("Missing STORM DS repository $expectedId", expectedId in ids)
        }
        assertEquals(
            setOf(
                DriverRepoCategory.ALL,
                DriverRepoCategory.STORM,
                DriverRepoCategory.TURNIP,
                DriverRepoCategory.QUALCOMM_8XX,
                DriverRepoCategory.ADRENO_710,
            ),
            DriverRepoCategory.entries.toSet(),
        )
    }

    @Test
    fun stormUpdateMirrorSanitizesUrlsCorrectly() {
        assertEquals(
            "https://stormgamesworld.ru/uploads/programs/storm_spectrum/STORM_SPECTRUM_1.2.0.apk",
            StormUpdateMirrorClient.sanitizeSgwUrl("/uploads/programs/storm_spectrum/STORM_SPECTRUM_1.2.0.apk"),
        )
        assertEquals(
            "https://stormgamesworld.ru/uploads/programs/storm_spectrum/STORM_SPECTRUM_1.2.0.apk",
            StormUpdateMirrorClient.sanitizeSgwUrl("https://0.0.0.0:4000/uploads/programs/storm_spectrum/STORM_SPECTRUM_1.2.0.apk"),
        )
        assertEquals(
            "https://stormgamesworld.ru/uploads/programs/storm_spectrum/STORM_SPECTRUM_1.2.0.apk",
            StormUpdateMirrorClient.sanitizeSgwUrl("http://0.0.0.0:4000/uploads/programs/storm_spectrum/STORM_SPECTRUM_1.2.0.apk"),
        )
        assertEquals(
            "https://stormgamesworld.ru/api/programs/releases?repo=STORM_SPECTRUM",
            StormUpdateMirrorClient.sanitizeSgwUrl("https://stormgamesworld.ru/api/programs/releases?repo=STORM_SPECTRUM"),
        )
        assertEquals("", StormUpdateMirrorClient.sanitizeSgwUrl(""))
        assertEquals("", StormUpdateMirrorClient.sanitizeSgwUrl("null"))
    }

    @Test
    fun androidLocaleStringsContainCanonicalStormDsLabelsWithoutForbiddenDashes() {
        val repoRoot = resolveRepoRoot()
        val resRoot = File(repoRoot, "app/src/main/res")
        val valueDirs = resRoot.listFiles { f -> f.isDirectory && f.name.startsWith("values") }
            ?.sortedBy { it.name }
            ?: emptyList()
        assertEquals("Expected 12 Android locale values directories", 12, valueDirs.size)

        valueDirs.forEach { dir ->
            val xml = File(dir, "strings.xml").readText(Charsets.UTF_8)
            forbiddenDashes.forEach { ch ->
                assertFalse("Forbidden dash U+${ch.code.toString(16)} in ${dir.name}/strings.xml", xml.contains(ch))
            }
        }

        val ruXml = File(resRoot, "values-b+ru/strings.xml").readText(Charsets.UTF_8)
        listOf(
            "Пресет качества FSR",
            "Нативное сглаживание (100%)",
            "Супер качество (80%)",
            "Качество (67%)",
            "Баланс (59%)",
            "Производительность (50%)",
            "Ультра производительность (33%)",
            "Режим 3D-глубины",
            "Гироскопический 3D-параллакс (окно в глубину)",
            "Стереоскопический 3D-анаглиф (красный / голубой)",
            "Стереоскопический 3D горизонтальная стереопара (XR / VR)",
            "Центр драйверов Vulkan",
            "Для вашего ГПУ",
            "Системный драйвер ГПУ",
            "Очистить кэш шейдеров",
            "Что нового:",
            "Источник скачивания",
            "Обновить",
            "В фоновый режим",
        ).forEach { expected ->
            assertTrue("Missing canonical Russian STORM DS string '$expected' in values-b+ru", ruXml.contains(expected))
        }
    }

    @Test
    fun windowsLocalizationHasStormDsLabelsAndNoForbiddenDashes() {
        val repoRoot = resolveRepoRoot()
        val locFile = File(repoRoot, "windows/src/StormSpectrum.Core/Localization/SpectrumLocalization.cs")
        val locText = locFile.readText(Charsets.UTF_8)
        forbiddenDashes.forEach { ch ->
            assertFalse("Forbidden dash U+${ch.code.toString(16)} in SpectrumLocalization.cs", locText.contains(ch))
        }
        listOf(
            "Пресет качества FSR",
            "Режим 3D-глубины",
            "3D-параллакс (окно в глубину)",
            "ActionCancel",
            "UpdateOkBtn",
            "SetDepth3d",
            "STORM COMPILER, система и BIOS",
            "Видео, палитры и шейдеры",
            "Звук, AY-3-8912 и Covox",
            "Клавиатура, джойстик и управление",
            "Внутреннее разрешение",
            "Фильтр текстур и пост-обработка",
            "Резкость FSR RCAS",
            "Тема оформления",
            "Акцентный цвет темы",
            "Язык приложения",
        ).forEach { marker ->
            assertTrue("Missing '$marker' in SpectrumLocalization.cs", locText.contains(marker))
        }
    }

    @Test
    fun spectrumSystemsSkinsButtonStylesAndNativeKeysPresent() {
        val systems = SpectrumSystem.entries
        assertEquals(7, systems.size)
        systems.forEach { sys ->
            val skins = SpectrumSkinId.forSystem(sys)
            assertTrue("Expected >= 3 skins for $sys", skins.size >= 3)
        }
        assertEquals(132, SpectrumSkinId.entries.size)
        assertTrue("Expected >= 16 button styles", ButtonThemeManager.STYLES.size >= 16)
        assertEquals(10, NativeCore.SYS_COUNT)
        assertTrue(NativeCore.MODEL_SPEC_48K != 0)
        assertTrue(NativeCore.MODEL_NEXT_ISSUE4 != 0)
    }

    @Test
    fun androidTopBarFollowsStormDsOrderWithoutSystemUpdate() {
        val repoRoot = resolveRepoRoot()
        val browserFile = File(repoRoot, "app/src/main/java/com/stormspectrum/emulator/ui/library/RomBrowserScreen.kt")
        val content = browserFile.readText(Charsets.UTF_8)
        val headerStart = content.indexOf("fun WatermelonLibraryHeader(")
        assertTrue("WatermelonLibraryHeader not found in RomBrowserScreen.kt", headerStart >= 0)
        val headerEnd = content.indexOf("private fun WatermelonChip(", startIndex = headerStart)
        assertTrue("End of WatermelonLibraryHeader not found", headerEnd > headerStart)
        val headerBody = content.substring(headerStart, headerEnd)

        val sgwIdx = headerBody.indexOf("Icons.Filled.CloudDownload")
        val searchIdx = headerBody.indexOf("Icons.Filled.Search")
        val settingsIdx = headerBody.indexOf("Icons.Filled.Tune")
        assertTrue("Icons.Filled.CloudDownload missing in WatermelonLibraryHeader", sgwIdx >= 0)
        assertTrue("Icons.Filled.Search missing in WatermelonLibraryHeader", searchIdx >= 0)
        assertTrue("Icons.Filled.Tune missing in WatermelonLibraryHeader", settingsIdx >= 0)
        assertTrue("CloudDownload must precede Search and Tune in WatermelonLibraryHeader", sgwIdx < searchIdx && searchIdx < settingsIdx)
        assertFalse("SystemUpdate must not be in WatermelonLibraryHeader TopAppBar", headerBody.contains("SystemUpdate"))
    }

    @Test
    fun stormDsUiComponentsAndBottomBackBarDefaultExist() {
        val repoRoot = resolveRepoRoot()
        val components = File(repoRoot, "app/src/main/java/com/stormspectrum/emulator/ui/common/WatermelonComponents.kt")
            .readText(Charsets.UTF_8)
        val backBarStart = components.indexOf("fun StormBottomBackBar(")
        assertTrue("StormBottomBackBar not found", backBarStart >= 0)
        val backBarSig = components.substring(backBarStart, (backBarStart + 350).coerceAtMost(components.length))
        assertTrue("StormBottomBackBar must default to showDivider = false", backBarSig.contains("showDivider: Boolean = false"))

        listOf(
            "fun StormDsSwitch(",
            "fun StormDsPreferenceCard(",
            "fun StormDsSeekBarPreferenceCard(",
            "fun StormDsDialogScaffold(",
        ).forEach { sig ->
            assertTrue("Missing $sig in WatermelonComponents.kt", components.contains(sig))
        }

        val raUi = File(repoRoot, "app/src/main/java/com/stormspectrum/emulator/ui/ra/RetroAchievementsUi.kt")
            .readText(Charsets.UTF_8)
        listOf(
            "fun RetroAchievementsProfileCard(",
            "fun WatermelonAchievementCard(",
            "fun AchievementDetailOverlay(",
        ).forEach { sig ->
            assertTrue("Missing $sig in RetroAchievementsUi.kt", raUi.contains(sig))
        }
    }

    @Test
    fun windowsNavRailMatchesStormDsTabOrder() {
        val repoRoot = resolveRepoRoot()
        val navRail = File(repoRoot, "windows/src/StormSpectrum.UI/Views/Navigation/NavRailView.cs")
            .readText(Charsets.UTF_8)

        val expectedKinds = listOf(
            "NavSectionKind.Library",
            "NavSectionKind.Favorites",
            "NavSectionKind.Recent",
            "NavSectionKind.Achievements",
            "NavSectionKind.Catalog",
            "NavSectionKind.SkinsAndOverlays",
            "NavSectionKind.Settings",
        )

        val addItemIndices = expectedKinds.map { kind ->
            val pattern = Regex("""AddItem\([^,]+,\s*${Regex.escape(kind)}\b""")
            pattern.find(navRail)?.range?.first ?: -1
        }
        assertTrue("Missing NavSectionKind in NavRailView AddItem calls: $addItemIndices", addItemIndices.all { it >= 0 })
        assertEquals("NavRailView AddItem order must match STORM DS", addItemIndices.sorted(), addItemIndices)

        val dockIndices = expectedKinds.map { kind ->
            val pattern = Regex("""AddDockBtn\([^,]+,\s*${Regex.escape(kind)}\b""")
            pattern.find(navRail)?.range?.first ?: -1
        }
        assertTrue("Missing NavSectionKind in NavRailView AddDockBtn calls: $dockIndices", dockIndices.all { it >= 0 })
        assertEquals("NavRailView AddDockBtn order must match STORM DS", dockIndices.sorted(), dockIndices)
    }

    @Test
    fun stormDsDialogScaffoldsAndCanonicalNamesMatch() {
        val repoRoot = resolveRepoRoot()

        val components = File(repoRoot, "app/src/main/java/com/stormspectrum/emulator/ui/common/WatermelonComponents.kt")
            .readText(Charsets.UTF_8)
        assertTrue(components.contains(".fillMaxHeight(maxHeightFraction)"))
        assertTrue(components.contains("maxHeightFraction: Float = 0.85f"))
        assertTrue(components.contains("0.82f"))
        assertTrue(components.contains("Slider("))

        val updateDialogs = File(repoRoot, "app/src/main/java/com/stormspectrum/emulator/update/StormUpdateDialogs.kt")
            .readText(Charsets.UTF_8)
        assertTrue(updateDialogs.contains("fun UpdateDialogCardShell("))

        listOf(
            "app/src/main/java/com/stormspectrum/emulator/ui/emulator/PauseMenuOverlay.kt",
            "app/src/main/java/com/stormspectrum/emulator/ui/emulator/TapeDeckDialog.kt",
            "app/src/main/java/com/stormspectrum/emulator/ui/emulator/RamCheatFinderDialog.kt",
            "app/src/main/java/com/stormspectrum/emulator/ui/emulator/overlay/OverlayPickerDialog.kt",
            "app/src/main/java/com/stormspectrum/emulator/ui/emulator/skin/ConsoleSkinPickerDialog.kt",
            "app/src/main/java/com/stormspectrum/emulator/ui/emulator/overlay/LayoutEditorActivity.kt",
            "app/src/main/java/com/stormspectrum/emulator/ui/library/MainActivity.kt",
            "app/src/main/java/com/stormspectrum/emulator/ui/romdetails/RomDetailsActivity.kt",
            "app/src/main/java/com/stormspectrum/emulator/ui/romdetails/RomDetailsScreen.kt",
            "app/src/main/java/com/stormspectrum/emulator/ui/romdetails/RomDetailsTabsContent.kt",
            "app/src/main/java/com/stormspectrum/emulator/ui/romdetails/RomOverviewTab.kt",
            "app/src/main/java/com/stormspectrum/emulator/vulkandriver/VulkanDriverManagerSheet.kt",
            "app/src/main/java/com/stormspectrum/emulator/ui/settings/SettingsActivity.kt",
        ).forEach { rel ->
            val src = File(repoRoot, rel).readText(Charsets.UTF_8)
            assertFalse("Legacy StormModalDialog found in $rel", src.contains("StormModalDialog("))
        }

        val ruXml = File(repoRoot, "app/src/main/res/values-b+ru/strings.xml").readText(Charsets.UTF_8)
        listOf(
            "Система и BIOS",
            "Видео и графика",
            "Звуковые настройки",
            "Управление и геймпады",
            "Папки и список игр",
            "Сохранения",
            "Основные",
            "О программе и благодарности",
            "Внутреннее разрешение",
            "%dx Нативное",
            "Графический рендерер",
            "Фильтрация текстур",
            "Резкость FSR 3.1 RCAS",
            "Включить звук",
            "Громкость",
            "Задержка звука",
            "Стиль карточек игр",
            "Тема оформления",
            "Акцентный цвет темы",
            "Язык приложения",
            "Источник загрузки обновлений по умолчанию",
        ).forEach { expected ->
            assertTrue("Missing RU canonical STORM DS label '$expected'", ruXml.contains(expected))
        }

        val enXml = File(repoRoot, "app/src/main/res/values/strings.xml").readText(Charsets.UTF_8)
        listOf(
            "Internal resolution",
            "%dx Native",
            "Enable sound",
            "Appearance and themes",
            "Library card style",
            "Accent color",
        ).forEach { expected ->
            assertTrue("Missing EN canonical STORM DS label '$expected'", enXml.contains(expected))
        }

        val spectrumLoc = File(repoRoot, "windows/src/StormSpectrum.Core/Localization/SpectrumLocalization.cs")
            .readText(Charsets.UTF_8)
        listOf(
            "STORM COMPILER, система и BIOS",
            "Видео, палитры и шейдеры",
            "Звук, AY-3-8912 и Covox",
            "Клавиатура, джойстик и управление",
            "Темы, язык и обновления",
            "О программе STORM SPECTRUM",
            "Внутреннее разрешение",
            "Фильтр текстур и пост-обработка",
            "Резкость FSR RCAS",
            "Тема оформления",
            "Акцентный цвет темы",
            "Язык приложения",
        ).forEach { expected ->
            assertTrue("Missing Windows SpectrumLoc RU label '$expected'", spectrumLoc.contains(expected))
        }
    }

    @Test
    fun stormCoreAndCompilerBrandParityAndUiDeduplication120() {
        val repoRoot = resolveRepoRoot()

        // 1. WatermelonLibraryHeader must NOT contain duplicate view toggle; LibrarySectionHeader MUST retain it
        val browserSrc = File(repoRoot, "app/src/main/java/com/stormspectrum/emulator/ui/library/RomBrowserScreen.kt")
            .readText(Charsets.UTF_8)
            .replace("\r\n", "\n")
        val hdrStart = browserSrc.indexOf("fun WatermelonLibraryHeader(")
        val hdrEnd = browserSrc.indexOf("private fun WatermelonChip(", startIndex = hdrStart)
        assertTrue("WatermelonLibraryHeader bounds missing", hdrStart >= 0 && hdrEnd > hdrStart)
        val hdrBody = browserSrc.substring(hdrStart, hdrEnd)
        assertFalse("WatermelonLibraryHeader must not contain ViewList", hdrBody.contains("Icons.Filled.ViewList"))
        assertFalse("WatermelonLibraryHeader must not contain GridView", hdrBody.contains("Icons.Filled.GridView"))
        assertFalse("WatermelonLibraryHeader must not contain onToggleViewMode", hdrBody.contains("onToggleViewMode"))

        val secStart = browserSrc.indexOf("fun LibrarySectionHeader(")
        val secEnd = browserSrc.indexOf("@Composable\nprivate", startIndex = secStart)
        assertTrue("LibrarySectionHeader bounds missing", secStart >= 0 && secEnd > secStart)
        val secBody = browserSrc.substring(secStart, secEnd)
        assertTrue("LibrarySectionHeader must retain onToggleViewMode", secBody.contains("onToggleViewMode"))
        assertTrue("LibrarySectionHeader must retain Icons.Filled.ViewList", secBody.contains("Icons.Filled.ViewList"))
        assertTrue("LibrarySectionHeader must retain Icons.Filled.GridView", secBody.contains("Icons.Filled.GridView"))

        // 2. All 11 Android strings.xml and SpectrumLocalization.cs must use STORM COMPILER (0 legacy variants)
        val legacyCompilerRegex = Regex("""STORM[- ]Compiler|STORM-COMPILER""")
        val resRoot = File(repoRoot, "app/src/main/res")
        val valueDirs = resRoot.listFiles { f -> f.isDirectory && f.name.startsWith("values") } ?: emptyArray()
        assertEquals(12, valueDirs.size)
        valueDirs.forEach { dir ->
            val xml = File(dir, "strings.xml").readText(Charsets.UTF_8)
            assertTrue("${dir.name}/strings.xml must contain STORM COMPILER", xml.contains("STORM COMPILER"))
            assertFalse("Legacy STORM-Compiler found in ${dir.name}/strings.xml", legacyCompilerRegex.containsMatchIn(xml))
            assertFalse("5 Engines found in ${dir.name}/strings.xml", xml.contains("5 Engines", ignoreCase = true))
            assertFalse("FUSE Soviet Clone found in ${dir.name}/strings.xml", xml.contains("FUSE Soviet Clone", ignoreCase = true))
        }

        val spectrumLoc = File(repoRoot, "windows/src/StormSpectrum.Core/Localization/SpectrumLocalization.cs")
            .readText(Charsets.UTF_8)
        assertTrue("SpectrumLocalization.cs must contain STORM COMPILER", spectrumLoc.contains("STORM COMPILER"))
        assertFalse("Legacy STORM-Compiler found in SpectrumLocalization.cs", legacyCompilerRegex.containsMatchIn(spectrumLoc))
        assertFalse("5 Engines found in SpectrumLocalization.cs", spectrumLoc.contains("5 Engines", ignoreCase = true))
        assertFalse("FUSE Soviet Clone found in SpectrumLocalization.cs", spectrumLoc.contains("FUSE Soviet Clone", ignoreCase = true))

        // 3. All 5 core/src/engines/*.cpp adapters report "STORM CORE", and UI avoids "FUSE Soviet Clone" / "5 Engines"
        val enginesDir = File(repoRoot, "core/src/engines")
        val engineFiles = listOf(
            "engine_eo.cpp",
            "engine_fuse.cpp",
            "engine_next_atm.cpp",
            "engine_simcoupe.cpp",
            "engine_sqlux.cpp",
        )
        val engineNameRegex = Regex("""engine_name\([^)]*\)[^{]*\{[^}]*return\s+"STORM CORE";""")
        engineFiles.forEach { name ->
            val cpp = File(enginesDir, name).readText(Charsets.UTF_8)
            assertTrue("$name must return \"STORM CORE\" from engine_name()", engineNameRegex.containsMatchIn(cpp))
        }
        listOf(
            File(repoRoot, "app/src/main/java"),
            File(repoRoot, "windows/src"),
        ).forEach { srcRoot ->
            srcRoot.walkTopDown()
                .filter {
                    it.isFile && (it.extension == "kt" || it.extension == "cs") &&
                        !it.invariantSeparatorsPath.contains("/bin/") &&
                        !it.invariantSeparatorsPath.contains("/obj/")
                }
                .forEach { f ->
                    val txt = f.readText(Charsets.UTF_8)
                    assertFalse("FUSE Soviet Clone found in ${f.name}", txt.contains("FUSE Soviet Clone", ignoreCase = true))
                    assertFalse("5 Engines found in ${f.name}", txt.contains("5 Engines", ignoreCase = true))
                }
        }

        // 4. SettingsActivity.kt deduplication checks
        val settingsSrc = File(repoRoot, "app/src/main/java/com/stormspectrum/emulator/ui/settings/SettingsActivity.kt")
            .readText(Charsets.UTF_8)
        val controlsStart = settingsSrc.indexOf("SettingsPage.CONTROLS -> {")
        val controlsEnd = settingsSrc.indexOf("SettingsPage.GAMEPAD -> {", startIndex = controlsStart)
        assertTrue("SettingsPage.CONTROLS bounds missing", controlsStart >= 0 && controlsEnd > controlsStart)
        val controlsBody = settingsSrc.substring(controlsStart, controlsEnd)
        assertFalse("SettingsPage.CONTROLS must not loop SpectrumSystem.entries.forEach", controlsBody.contains("SpectrumSystem.entries.forEach"))
        assertTrue("SettingsPage.CONTROLS must contain opt_joystick_type", controlsBody.contains("R.string.opt_joystick_type"))

        val videoStart = settingsSrc.indexOf("private fun SettingsVideoPageContent(")
        val videoEnd = settingsSrc.indexOf("private fun SettingsSystemVideoDialogs(", startIndex = videoStart)
        assertTrue("SettingsVideoPageContent bounds missing", videoStart >= 0 && videoEnd > videoStart)
        val videoBody = settingsSrc.substring(videoStart, videoEnd)
        assertFalse("SettingsVideoPageContent must not duplicate skin_title", videoBody.contains("skin_title"))
    }

    @Test
    fun updateReleaseNotesSystemLocaleAndSettingsSubpagesMatchStormDs() {
        val repoRoot = resolveRepoRoot()

        // 1. Update dialog uses clean UpdateDialogCardShell without nested Surface elevation wrappers
        val updateSrc = File(repoRoot, "app/src/main/java/com/stormspectrum/emulator/update/StormUpdateDialogs.kt")
            .readText(Charsets.UTF_8)
        assertFalse("StormUpdateDialogs.kt must not use nested Surface(...) wrappers", updateSrc.contains("Surface("))

        // 2. selectLocalizedReleaseNotes picks the active system locale section cleanly from RELEASE_NOTES.md
        val fullNotes = File(repoRoot, "RELEASE_NOTES.md").readText(Charsets.UTF_8)
        val start120 = fullNotes.indexOf("# STORM SPECTRUM 1.2.0")
        val nextVer = fullNotes.indexOf("\n# STORM SPECTRUM 1.1.0", startIndex = start120.coerceAtLeast(0))
        assertTrue("Missing 1.2.0 section in RELEASE_NOTES.md", start120 >= 0 && nextVer > start120)
        val notes120 = fullNotes.substring(start120, nextVer).trim()

        val ruPicked = com.stormspectrum.emulator.update.selectLocalizedReleaseNotes(notes120, java.util.Locale.forLanguageTag("ru-RU"))
        assertTrue("Russian release notes missing RU text", ruPicked.contains("Единое ядро STORM CORE"))
        assertFalse("Russian release notes must not leak English section", ruPicked.contains("Unified STORM CORE Engine"))

        val enPicked = com.stormspectrum.emulator.update.selectLocalizedReleaseNotes(notes120, java.util.Locale.ENGLISH)
        assertTrue("English release notes missing EN text", enPicked.contains("Unified STORM CORE Engine"))
        assertFalse("English release notes must not leak Russian section", enPicked.contains("Единое ядро STORM CORE"))

        val dePicked = com.stormspectrum.emulator.update.selectLocalizedReleaseNotes(notes120, java.util.Locale.GERMAN)
        assertTrue("German release notes missing DE text", dePicked.contains("Vereinheitlichter STORM CORE"))

        // 3. RetroAchievementsSettingsContent & Settings sub-pages follow STORM DS iconSpaceReserved=false
        val raSrc = File(repoRoot, "app/src/main/java/com/stormspectrum/emulator/ui/ra/RetroAchievementsUi.kt")
            .readText(Charsets.UTF_8)
        val raSetStart = raSrc.indexOf("fun RetroAchievementsSettingsContent(")
        val raSetEnd = raSrc.indexOf("if (showLoginModal) {", startIndex = raSetStart)
        assertTrue("RetroAchievementsSettingsContent bounds missing", raSetStart >= 0 && raSetEnd > raSetStart)
        val raSetBody = raSrc.substring(raSetStart, raSetEnd)
        assertFalse(
            "RetroAchievementsSettingsContent must not add an extra RetroAchievements category header",
            raSetBody.contains("StormDsPreferenceCategory(title = \"RetroAchievements\")"),
        )
        assertFalse(
            "RetroAchievementsSettingsContent rows must not have leading Icons (STORM DS iconSpaceReserved=false)",
            Regex("""\bicon\s*=\s*Icons\.""").containsMatchIn(raSetBody),
        )

        val settingsSrc = File(repoRoot, "app/src/main/java/com/stormspectrum/emulator/ui/settings/SettingsActivity.kt")
            .readText(Charsets.UTF_8)
        val subPagesStart = settingsSrc.indexOf("SettingsPage.SYSTEM -> {")
        assertTrue("Settings sub-pages marker missing", subPagesStart > 0)
        val cardCallRegex = Regex("""StormDs(?:Switch|SeekBar)?PreferenceCard\([^)]*\)""", RegexOption.DOT_MATCHES_ALL)
        val subPageCardWithIcon = cardCallRegex.findAll(settingsSrc.substring(subPagesStart))
            .firstOrNull { Regex("""\bicon\s*=""").containsMatchIn(it.value) }
        assertTrue("Settings sub-pages must not pass icon= on cards: ${subPageCardWithIcon?.value}", subPageCardWithIcon == null)
    }

    @Test
    fun stormSpectrum140ParitySgwPauseOverlayAndHud() {
        val repoRoot = resolveRepoRoot()

        // 1. EmulatorActivity.kt must NOT contain unconditional top-right "STORM CORE | " telemetry HUD
        val emulatorSrc = File(repoRoot, "app/src/main/java/com/stormspectrum/emulator/ui/emulator/EmulatorActivity.kt")
            .readText(Charsets.UTF_8)
        assertFalse(
            "EmulatorActivity.kt must not contain unconditional 'STORM CORE | ' telemetry text",
            emulatorSrc.contains("STORM CORE | "),
        )
        assertTrue(
            "EmulatorActivity.kt must wire onScreenshotClick = { captureScreenshot() }",
            emulatorSrc.contains("onScreenshotClick = { captureScreenshot() }"),
        )

        // 2. SgwModels.kt contains all 7 exact live SGW site platform names
        val sgwModelsSrc = File(repoRoot, "app/src/main/java/com/stormspectrum/emulator/sgw/SgwModels.kt")
            .readText(Charsets.UTF_8)
        val expectedPlatforms = listOf(
            "Sinclair ZX Spectrum",
            "Sinclair ZX Spectrum Next",
            "Sinclair ZX80",
            "Sinclair ZX81",
            "Sinclair QL",
            "MGT SAM Coupe",
            "Jupiter Ace",
        )
        expectedPlatforms.forEach { name ->
            assertTrue("Missing SGW platform '$name' in SgwModels.kt", sgwModelsSrc.contains(name))
        }

        // 3. StormGamesWorldScreen.kt renders all 10 SgwPlatform.entries chips cleanly without short badge codes or ellipsis on platform chips/pills
        val sgwScreenSrc = File(repoRoot, "app/src/main/java/com/stormspectrum/emulator/ui/sgw/StormGamesWorldScreen.kt")
            .readText(Charsets.UTF_8)
        assertTrue("StormGamesWorldScreen.kt must iterate SgwPlatform.entries", sgwScreenSrc.contains("SgwPlatform.entries"))
        assertTrue("StormGamesWorldScreen.kt must use SgwFullPlatformPill", sgwScreenSrc.contains("SgwFullPlatformPill("))
        listOf("\"P128\"", "\"ZS256\"", "\"NEXT\"").forEach { badge ->
            assertFalse("Short badge code $badge must not exist in StormGamesWorldScreen.kt", sgwScreenSrc.contains(badge))
        }
        val chipStart = sgwScreenSrc.indexOf("private fun SgwFilterChip(")
        val chipEnd = sgwScreenSrc.indexOf("private fun SgwGlobalDownloadBar(", startIndex = chipStart)
        assertTrue("SgwFilterChip bounds missing", chipStart >= 0 && chipEnd > chipStart)
        assertFalse(
            "SgwFilterChip must not truncate platform names with TextOverflow.Ellipsis",
            sgwScreenSrc.substring(chipStart, chipEnd).contains("TextOverflow.Ellipsis"),
        )
        val pillStart = sgwScreenSrc.indexOf("private fun SgwFullPlatformPill(")
        assertTrue("SgwFullPlatformPill missing", pillStart >= 0)
        assertFalse(
            "SgwFullPlatformPill must not truncate platform names with TextOverflow.Ellipsis",
            sgwScreenSrc.substring(pillStart, (pillStart + 700).coerceAtMost(sgwScreenSrc.length)).contains("TextOverflow.Ellipsis"),
        )

        // 4. SgwStoreView.cs sets chip.IsVisible = true for all 10 platforms and renders full game.PlatformName on cards
        val sgwWinSrc = File(repoRoot, "windows/src/StormSpectrum.UI/Views/Sections/SgwStoreView.cs")
            .readText(Charsets.UTF_8)
        assertTrue("SgwStoreView.cs must set chip.IsVisible = true", sgwWinSrc.contains("chip.IsVisible = true"))
        assertTrue("SgwStoreView.cs must render game.PlatformName on cards", sgwWinSrc.contains("game.PlatformName"))

        // 5. Android PauseMenuOverlay.kt and Windows EmulationPauseOverlay.cs parity
        val pauseKt = File(repoRoot, "app/src/main/java/com/stormspectrum/emulator/ui/emulator/PauseMenuOverlay.kt")
            .readText(Charsets.UTF_8)
        listOf(
            "PauseMenuCustomizationStore",
            "PauseMenuCustomizerDialog",
            "UnifiedBackButton",
            "StormDsSwitch",
            "PauseOptionTile",
        ).forEach { sym ->
            assertTrue("Missing $sym in PauseMenuOverlay.kt", pauseKt.contains(sym))
        }
        val pauseCs = File(repoRoot, "windows/src/StormSpectrum.UI/Views/Emulation/EmulationPauseOverlay.cs")
            .readText(Charsets.UTF_8)
        listOf(
            "UniformGrid { Columns = 4 }",
            "UniformGrid { Columns = 2 }",
            "ResumeRequested",
            "StopRequested",
        ).forEach { sym ->
            assertTrue("Missing $sym in EmulationPauseOverlay.cs", pauseCs.contains(sym))
        }

        // 6. VirtualGamepadOverlay.kt modern 3D controls & ButtonThemeManager >= 16 styles
        val vgpSrc = File(repoRoot, "app/src/main/java/com/stormspectrum/emulator/ui/emulator/overlay/VirtualGamepadOverlay.kt")
            .readText(Charsets.UTF_8)
        listOf(
            "Modern3DDpad",
            "ModernAnalogStick",
            "ConcaveCircleButton",
            "PillButton",
            "ShoulderButton",
            "FloatingQuickActionButton",
        ).forEach { sym ->
            assertTrue("Missing $sym in VirtualGamepadOverlay.kt", vgpSrc.contains(sym))
        }
        assertTrue("ButtonThemeManager.STYLES must define at least 16 styles", ButtonThemeManager.STYLES.size >= 16)
    }

    @Test
    fun addendum3DShellOffByDefaultAndZeroOverlapScreenSettings() {
        val repoRoot = resolveRepoRoot()

        // 1. Android 3D Console Shell defaults to OFF
        val defaultCfg = com.stormspectrum.emulator.model.SpectrumCoreConfig()
        assertFalse("Android SpectrumCoreConfig().showConsoleSkin must default to false", defaultCfg.showConsoleSkin)

        // 2. Windows Enable3DConsoleShell defaults to OFF and is checked first in ShouldHideSkinForScreen
        val winSettings = File(repoRoot, "windows/src/StormSpectrum.Core/Configuration/SpectrumSettings.cs").readText(Charsets.UTF_8)
        assertTrue(
            "Windows SpectrumAppSettings must declare Enable3DConsoleShell = false",
            winSettings.contains("Enable3DConsoleShell { get; set; } = false;"),
        )
        val winRenderer = File(repoRoot, "windows/src/StormSpectrum.UI/Views/Emulation/SpectrumConsoleSkinRenderer.cs").readText(Charsets.UTF_8)
        assertTrue(
            "Windows SpectrumConsoleSkinRenderer must hide skin when !settings.Enable3DConsoleShell",
            winRenderer.contains("if (!settings.Enable3DConsoleShell) return true;"),
        )

        // 3. LayoutEditorActivity uses non-overlapping StormDsDialogScaffold + LiveMiniScreenPreviewCard and natural slider heights
        val editorSrc = File(repoRoot, "app/src/main/java/com/stormspectrum/emulator/ui/emulator/overlay/LayoutEditorActivity.kt").readText(Charsets.UTF_8)
        assertFalse("LayoutEditorActivity must not clip Slider with .height(26.dp)", editorSrc.contains(".height(26.dp)"))
        assertTrue("LayoutEditorActivity must use LiveMiniScreenPreviewCard", editorSrc.contains("LiveMiniScreenPreviewCard"))
        assertTrue("LayoutEditorActivity must support dockable toolbarAtBottom", editorSrc.contains("toolbarAtBottom"))
    }

    @Test
    fun stormSpectrum150BezelsShadersAutoControlsAndMagicStudio() {
        val repoRoot = resolveRepoRoot()

        // 1. dot.slang + dot.slangp bundled on both Android & Windows, and GLSL -> Slang transpiler converts dot.glsl cleanly
        assertTrue(File(repoRoot, "app/src/main/assets/shaders/dot.slang").isFile)
        assertTrue(File(repoRoot, "app/src/main/assets/shaders/dot.slangp").isFile)
        assertTrue(File(repoRoot, "windows/assets/shaders/dot.slang").isFile)
        assertTrue(File(repoRoot, "windows/assets/shaders/dot.slangp").isFile)

        val sampleGlsl = """
            #pragma parameter gamma "Dot Gamma" 2.4 0.0 5.0 0.05
            #if defined(VERTEX)
            attribute vec4 VertexCoord;
            attribute vec4 TexCoord;
            varying vec2 vTexCoord;
            uniform mat4 MVPMatrix;
            void main() { gl_Position = MVPMatrix * VertexCoord; vTexCoord = TexCoord.xy; }
            #elif defined(FRAGMENT)
            varying vec2 vTexCoord;
            uniform sampler2D Texture;
            uniform vec2 TextureSize;
            void main() { gl_FragColor = texture2D(Texture, vTexCoord); }
            #endif
        """.trimIndent()
        val converted = com.stormspectrum.emulator.data.RetroArchGlslToSlangConverter.convertGlslToSlang(sampleGlsl)
        assertTrue(converted.contains("#version 450"))
        assertTrue(converted.contains("#pragma stage vertex"))
        assertTrue(converted.contains("#pragma stage fragment"))
        assertTrue(converted.contains("FragColor"))

        // 2. SpectrumJoystickMode.AUTO default + SpectrumGameControlDb curated classics
        assertEquals(0, com.stormspectrum.emulator.model.SpectrumJoystickMode.AUTO.id)
        assertEquals(0, com.stormspectrum.emulator.model.SystemOverlayProfile().joystickProtocol)
        val dizzy = com.stormspectrum.emulator.data.SpectrumGameControlDb.resolveForGame(
            title = "Treasure Island Dizzy (1988)",
            system = SpectrumSystem.ZX_SPECTRUM,
            detectedCoreScheme = 0,
            userMode = com.stormspectrum.emulator.model.SpectrumJoystickMode.AUTO,
        )
        assertTrue("Dizzy scheme should be resolved", dizzy.schemeName.isNotBlank())
        val miner = com.stormspectrum.emulator.data.SpectrumGameControlDb.resolveForGame(
            title = "Manic Miner",
            system = SpectrumSystem.ZX_SPECTRUM,
            detectedCoreScheme = 0,
            userMode = com.stormspectrum.emulator.model.SpectrumJoystickMode.AUTO,
        )
        assertTrue("Manic Miner scheme should map Left/Right/Jump", miner.leftVkey != 0 || miner.useKempston)

        // 3. 72 unique Magic Button icons + 65 shells/bezels + BezelRepository
        assertEquals(72, com.stormspectrum.emulator.ui.emulator.overlay.ALL_MAGIC_ICONS.size)
        assertEquals(72, com.stormspectrum.emulator.ui.emulator.overlay.ALL_MAGIC_ICONS.map { it.id }.toSet().size)
        assertEquals(132, SpectrumSkinId.entries.size)
        assertTrue(File(repoRoot, "app/src/main/java/com/stormspectrum/emulator/data/BezelRepository.kt").isFile)

        // 4. Native C++ detected control scheme API wired + SGW places All first before SgwPlatform.entries
        val coreH = File(repoRoot, "core/include/storm_spectrum_core.h").readText(Charsets.UTF_8)
        assertTrue(coreH.contains("storm_spectrum_get_detected_control_scheme"))
        assertTrue(coreH.contains("1.7.9"))
        val sgwKt = File(repoRoot, "app/src/main/java/com/stormspectrum/emulator/ui/sgw/StormGamesWorldScreen.kt").readText(Charsets.UTF_8)
        val idxAll = sgwKt.indexOf("R.string.sgw_filter_all")
        val idxPlats = sgwKt.indexOf("SgwPlatform.entries.forEach")
        assertTrue("SGW All chip/tab must precede SgwPlatform.entries", idxAll in 0 until idxPlats)
    }

    @Test
    fun storm_spectrum_single_core_expanded_arm64_jit_and_vulkan_portability_contracts_hold() {
        val repoRoot = resolveRepoRoot()
        val gradleText = File(repoRoot, "app/build.gradle.kts").readText(Charsets.UTF_8)
        assertTrue(gradleText.contains("versionCode = 10709"))
        assertTrue(gradleText.contains("versionName = \"1.7.9\""))
        assertTrue(gradleText.contains("targets(\"storm_spectrum_core\")"))

        val jitCpp = File(repoRoot, "core/src/compiler/storm_jit_a64.cpp").readText(Charsets.UTF_8)
        assertTrue(jitCpp.contains("sysconf(_SC_PAGESIZE)"))
        assertTrue(jitCpp.contains("IrKind::Exx"))
        assertTrue(jitCpp.contains("IrKind::Z80nAddHlA"))
        assertTrue(jitCpp.contains("IrKind::JpCcNn"))
        assertTrue(jitCpp.contains("IrKind::JrCcE"))

        val vulkanCpp = File(repoRoot, "core/jni/storm_vulkan_renderer.cpp").readText(Charsets.UTF_8)
        assertTrue(vulkanCpp.contains("VK_MAKE_VERSION(1, 7, 7)"))
        assertTrue(vulkanCpp.contains("VK_KHR_portability_subset"))
        assertTrue(vulkanCpp.contains("VK_API_VERSION_1_0"))

        val modelsText = File(repoRoot, "app/src/main/java/com/stormspectrum/emulator/model/SpectrumModels.kt").readText(Charsets.UTF_8)
        assertTrue(modelsText.contains("val keepHotkeysOnGamepad: Boolean = false"))
        val emuText = File(repoRoot, "app/src/main/java/com/stormspectrum/emulator/ui/emulator/EmulatorActivity.kt").readText(Charsets.UTF_8)
        assertTrue(emuText.contains("unregisterInputDeviceListener"))
        assertTrue(emuText.contains("hideGameplayControls = hideGameplayForGamepad"))
    }

    @Test
    fun storm_spectrum_173_auto_discovery_sgw_refresh_and_unified_ui_contracts() {
        val repoRoot = resolveRepoRoot()

        // 1. All 7 platform folders and zx-spectrum path hints
        assertEquals(7, com.stormspectrum.emulator.data.RomRepository.AUTO_PLATFORM_FOLDER_NAMES.size)
        assertEquals(
            NativeCore.SYS_ZX_SPECTRUM,
            com.stormspectrum.emulator.data.RomRepository.inferSystemFromPathHint("/storage/emulated/0/GAMES/PERSONAL COMPUTERS/Sinclair ZX Spectrum"),
        )
        assertEquals(
            NativeCore.SYS_ZX_SPECTRUM,
            com.stormspectrum.emulator.data.RomRepository.inferSystemFromPathHint("/sdcard/roms/zx-spectrum"),
        )
        assertEquals(
            NativeCore.SYS_ZX_SPECTRUM_NEXT,
            com.stormspectrum.emulator.data.RomRepository.inferSystemFromPathHint("/storage/emulated/0/GAMES/PERSONAL COMPUTERS/Sinclair ZX Spectrum Next"),
        )
        assertEquals(
            NativeCore.SYS_ZX_SPECTRUM,
            com.stormspectrum.emulator.data.RomRepository.inferSystemFromPathHint("/storage/emulated/0/GAMES/PERSONAL COMPUTERS/Pentagon 128"),
        )
        assertEquals(
            NativeCore.SYS_ZX_SPECTRUM,
            com.stormspectrum.emulator.data.RomRepository.inferSystemFromPathHint("/storage/emulated/0/GAMES/PERSONAL COMPUTERS/Scorpion ZS-256"),
        )
        assertEquals(
            NativeCore.SYS_ZX_SPECTRUM,
            com.stormspectrum.emulator.data.RomRepository.inferSystemFromPathHint("/storage/emulated/0/GAMES/PERSONAL COMPUTERS/ATM Turbo"),
        )

        // 2. TopBar Multiplayer Groups button, #00E5FF accent, and 22f / 24f mark aspect
        val browserSrc = File(repoRoot, "app/src/main/java/com/stormspectrum/emulator/ui/library/RomBrowserScreen.kt").readText(Charsets.UTF_8)
        assertTrue(browserSrc.contains("Icons.Rounded.Groups"))
        assertTrue(browserSrc.contains("color = Color(0xFF00E5FF)"))
        val markSrc = File(repoRoot, "app/src/main/java/com/stormspectrum/emulator/ui/common/WatermelonMark.kt").readText(Charsets.UTF_8)
        assertTrue(markSrc.contains("22f / 24f"))

        // 3. SGW dynamic update counter & replacement fixes
        val replaceSrc = File(repoRoot, "app/src/main/java/com/stormspectrum/emulator/sgw/RomFileReplacementManager.kt").readText(Charsets.UTF_8)
        assertTrue(replaceSrc.contains("RomRepository.scanFolders(context, forceRescan = true)"))
        assertTrue(replaceSrc.contains("SgwVersionMatcher.isTranslatedCatalogEntry(entry)"))
        val mainSrc = File(repoRoot, "app/src/main/java/com/stormspectrum/emulator/ui/library/MainActivity.kt").readText(Charsets.UTF_8)
        assertTrue(mainSrc.contains("SgwCatalogRepository.recomputeUpdates("))

        // 4. Settings category & update button text
        val ruXml = File(repoRoot, "app/src/main/res/values-b+ru/strings.xml").readText(Charsets.UTF_8)
        assertTrue(ruXml.contains("Переводчик, читы и достижения"))
        assertTrue(ruXml.contains("<string name=\"update_dialog_update_now\">Обновить</string>"))
        val enXml = File(repoRoot, "app/src/main/res/values/strings.xml").readText(Charsets.UTF_8)
        assertTrue(enXml.contains("<string name=\"update_dialog_update_now\">Update</string>"))

        val audioDspCpp = File(repoRoot, "core/src/storm_audio_dsp.cpp").readText(Charsets.UTF_8)
        assertTrue(audioDspCpp.contains("apply_wsola_stretch"))
        assertTrue(audioDspCpp.contains("flush_rewind_audio"))
        assertTrue(audioDspCpp.contains("set_rewind_active"))
        val emuText = File(repoRoot, "app/src/main/java/com/stormspectrum/emulator/ui/emulator/EmulatorActivity.kt").readText(Charsets.UTF_8)
        assertTrue(emuText.contains("NativeCore.setFastForward("))
        assertTrue(emuText.contains("NativeCore.setRewindActive("))
    }
}
