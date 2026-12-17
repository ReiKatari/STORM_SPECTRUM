package com.stormspectrum.emulator

import com.stormspectrum.emulator.ui.emulator.RewindSpeedStepper
import com.stormspectrum.emulator.ui.emulator.overlay.SPEED_HOTKEY_DOUBLE_TAP_WINDOW_MS
import com.stormspectrum.emulator.vulkandriver.InstalledVulkanDriver
import com.stormspectrum.emulator.vulkandriver.VulkanDriverMetaHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class StormSpectrumTesterFixesTest {

    @Test
    fun rewindSpeedScalesByRewindIntervalAndWindowIsGenerous() {
        val stepper = RewindSpeedStepper()
        var steps = 0
        repeat(60) { steps += stepper.computeSteps(1.0f, rewindInterval = 2) }
        assertEquals(15, steps)
        assertTrue(SPEED_HOTKEY_DOUBLE_TAP_WINDOW_MS >= 420L)
    }

    @Test
    fun customVulkanDriverMetadataSurvivesRestart() {
        val tmpDir = Files.createTempDirectory("spec_vk_meta_test").toFile()
        try {
            val soFile = File(tmpDir, "libvulkan_mali.so").apply { writeBytes(ByteArray(32)) }
            File(tmpDir, "meta.json").writeText(
                """{"name":"MaliSX2 Driver","driverVersion":"2.4.1","author":"K11MCH1"}""",
                Charsets.UTF_8,
            )
            val resolved = VulkanDriverMetaHelper.findInstalledDriverByPath(soFile.absolutePath, emptyList())
            assertNotNull(resolved)
            assertTrue(resolved?.formattedDetailedLabel().orEmpty().contains("2.4.1"))
            val bare = InstalledVulkanDriver(
                id = "m1", driverDir = tmpDir.absolutePath, soPath = soFile.absolutePath,
                soFileName = soFile.name, displayName = "MaliSX2", driverVersion = null, author = null,
            )
            assertEquals("2.4.1", VulkanDriverMetaHelper.enrichDriverFromDisk(bare).driverVersion)
        } finally {
            tmpDir.deleteRecursively()
        }
    }
}
