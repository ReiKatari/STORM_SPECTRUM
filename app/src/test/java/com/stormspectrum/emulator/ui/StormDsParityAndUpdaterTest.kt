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
            "https://stormgamesworld.ru/uploads/programs/storm_spectrum/STORM_SPECTRUM_1.1.0.apk",
            StormUpdateMirrorClient.sanitizeSgwUrl("/uploads/programs/storm_spectrum/STORM_SPECTRUM_1.1.0.apk"),
        )
        assertEquals(
            "https://stormgamesworld.ru/uploads/programs/storm_spectrum/STORM_SPECTRUM_1.1.0.apk",
            StormUpdateMirrorClient.sanitizeSgwUrl("https://0.0.0.0:4000/uploads/programs/storm_spectrum/STORM_SPECTRUM_1.1.0.apk"),
        )
        assertEquals(
            "https://stormgamesworld.ru/uploads/programs/storm_spectrum/STORM_SPECTRUM_1.1.0.apk",
            StormUpdateMirrorClient.sanitizeSgwUrl("http://0.0.0.0:4000/uploads/programs/storm_spectrum/STORM_SPECTRUM_1.1.0.apk"),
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
        assertEquals("Expected 11 Android locale values directories", 11, valueDirs.size)

        valueDirs.forEach { dir ->
            val xml = File(dir, "strings.xml").readText(Charsets.UTF_8)
            forbiddenDashes.forEach { ch ->
                assertFalse("Forbidden dash U+${ch.code.toString(16)} in ${dir.name}/strings.xml", xml.contains(ch))
            }
        }

        val ruXml = File(resRoot, "values-b+ru/strings.xml").readText(Charsets.UTF_8)
        listOf(
            "Пресет качества FSR",
            "Ультра качество (3.0x)",
            "Качество (2.5x)",
            "Баланс (2.0x)",
            "Производительность (1.5x)",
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
            "Обновить сейчас",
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
            "STORM-Compiler, система и BIOS",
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
        assertEquals(10, systems.size)
        systems.forEach { sys ->
            val skins = SpectrumSkinId.forSystem(sys)
            assertTrue("Expected >= 3 skins for $sys", skins.size >= 3)
        }
        assertEquals(34, SpectrumSkinId.entries.size)
        assertEquals(10, ButtonThemeManager.STYLES.size)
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
            "Резкость FSR RCAS",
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
            "STORM-Compiler, система и BIOS",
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
}
