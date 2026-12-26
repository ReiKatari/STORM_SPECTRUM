package com.stormspectrum.emulator.vulkandriver

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.Process
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.StormSpectrumApplication
import ru.stormgames.spectrum.NativeCore
import java.io.File
import java.util.Locale

object SpectrumVulkanDriverSupport {
    const val VENDOR_ID_QUALCOMM = 0x5143
    const val VENDOR_ID_ARM_MALI = 0x13B5
    const val VENDOR_ID_AMD_XCLIPSE = 0x1002
    const val VENDOR_ID_POWERVR = 0x1010
    const val VENDOR_ID_HUAWEI_MALEOON = 0x19E5

    private val MALI_MODEL_REGEX = Regex("(?:mali|immortalis)?[^a-z0-9]*(t\\d{2,4}|g\\d{2,3}(?:ae)?)")

    fun readGraphicsTelemetry(context: Context): GraphicsTelemetry {
        val drvPath = runCatching { com.stormspectrum.emulator.data.SpectrumPrefs.coreConfigState.value.customVulkanDriverPath }.getOrDefault("")
        val natDir = context.applicationInfo?.nativeLibraryDir.orEmpty()
        val tmpDir = context.cacheDir?.absolutePath.orEmpty()
        val probe = runCatching {
            NativeCore.parseVkProbeInfo(NativeCore.vkProbeInfoWithDriver(drvPath, natDir, tmpDir))
        }.getOrElse {
            runCatching { NativeCore.parseVkProbeInfo(NativeCore.vkProbeInfo()) }
                .getOrDefault(ru.stormgames.spectrum.VkProbeInfo(false, "", "", ""))
        }
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val amGles = am?.deviceConfigurationInfo?.glEsVersion?.trim().orEmpty()
        val glesVer = amGles.ifBlank { "3.0" }
        return GraphicsTelemetry(
            vulkanSupported = probe.supported || probe.deviceName.isNotBlank() || probe.deviceApiVersion.isNotBlank(),
            gpuName = probe.deviceName,
            vulkanDeviceApi = probe.deviceApiVersion,
            vulkanInstanceApi = probe.instanceApiVersion,
            glesVersion = glesVer,
            driverInfo = probe.driverInfo,
        )
    }

    fun readSysfsGpuModel(): String {
        return listOf(
            "/sys/class/kgsl/kgsl-3d0/gpu_model",
            "/sys/class/kgsl/kgsl-3d0/gpu_model_name",
            "/sys/class/misc/mali0/device/gpuinfo",
            "/proc/gpuinfo",
        ).firstNotNullOfOrNull { path ->
            runCatching {
                File(path).takeIf { it.isFile }?.readText()?.takeIf { it.isNotBlank() }
            }.getOrNull()
        }.orEmpty().trim()
    }

    private fun readSocModel(): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Build.SOC_MODEL.orEmpty()
        } else {
            ""
        }
    }

    fun hasMaliKbaseKernel(): Boolean =
        File("/dev/mali0").exists() || File("/sys/class/misc/mali0").exists()

    fun detectPanfrostKernel(): Boolean = runCatching {
        if (File("/dev/panfrost").exists() || File("/dev/panthor").exists() ||
            File("/sys/module/panfrost").exists() || File("/sys/module/panthor").exists()
        ) {
            return@runCatching true
        }
        val dri = File("/sys/class/drm")
        if (!dri.isDirectory) return@runCatching false
        dri.listFiles().orEmpty().any { card ->
            val drv = File(card, "device/driver").canonicalPath.lowercase(Locale.ROOT)
            drv.contains("panfrost") || drv.contains("panthor")
        }
    }.getOrDefault(false)

    fun is64BitArmProcess(): Boolean {
        val is64 = runCatching { Process.is64Bit() }.getOrDefault(false)
        return is64 && Build.SUPPORTED_64_BIT_ABIS.orEmpty().any { it.equals("arm64-v8a", ignoreCase = true) }
    }

    private fun isKnownNonAdrenoName(nameLower: String): Boolean {
        if (nameLower.isBlank()) return false
        return nameLower.contains("mali") ||
            nameLower.contains("immortalis") ||
            nameLower.contains("xclipse") ||
            nameLower.contains("powervr") ||
            nameLower.contains("rogue") ||
            nameLower.contains("b-series") ||
            nameLower.contains("maleoon") ||
            nameLower.contains("swiftshader") ||
            nameLower.contains("llvmpipe") ||
            nameLower.contains("virgl") ||
            nameLower.contains("tegra") ||
            nameLower.contains("nvidia") ||
            nameLower.contains("radeon") ||
            nameLower.contains("intel")
    }

    fun isAdrenoDevice(vkName: String): Boolean {
        val vkLower = vkName.lowercase(Locale.ROOT)
        if (isKnownNonAdrenoName(vkLower)) return false
        if (vkLower.contains("adreno")) return true

        val sysfsModel = readSysfsGpuModel().lowercase(Locale.ROOT)
        if (isKnownNonAdrenoName(sysfsModel)) return false
        if (sysfsModel.contains("adreno")) return true

        val hardware = Build.HARDWARE.orEmpty().lowercase(Locale.ROOT)
        val soc = readSocModel().lowercase(Locale.ROOT)
        if (hardware.startsWith("mt") ||
            hardware.contains("exynos") ||
            hardware.contains("samsung") ||
            hardware.contains("kirin") ||
            hardware.contains("s5e") ||
            hardware.contains("tensor") ||
            hardware.contains("ranchu") ||
            hardware.contains("goldfish") ||
            soc.startsWith("mt") ||
            soc.contains("dimensity") ||
            soc.contains("exynos") ||
            soc.contains("tensor") ||
            soc.contains("kirin") ||
            hasMaliKbaseKernel()
        ) {
            return false
        }

        if (File("/sys/class/kgsl/kgsl-3d0").exists()) return true

        return hardware == "qcom" ||
            hardware.contains("qualcomm") ||
            soc.startsWith("sm") ||
            soc.startsWith("sdm") ||
            soc.startsWith("qcm") ||
            soc.startsWith("qcs")
    }

    fun detectAdrenoSubFamily(vkName: String): AdrenoSubFamily {
        if (!isAdrenoDevice(vkName)) return AdrenoSubFamily.NON_ADRENO

        val vkDevice = vkName.lowercase(Locale.ROOT)
        val sysfs = readSysfsGpuModel().lowercase(Locale.ROOT)
        val combinedModel = "$vkDevice $sysfs".trim()
        val soc = readSocModel().lowercase(Locale.ROOT)
        val hardware = Build.HARDWARE.orEmpty().lowercase(Locale.ROOT)
        val board = Build.BOARD.orEmpty().lowercase(Locale.ROOT)

        if (soc.contains("7635") || hardware.contains("volcano") || board.contains("volcano") || combinedModel.contains("810")) {
            return AdrenoSubFamily.ADRENO_710_720
        }

        if (soc.contains("8850") || soc.contains("8845") || soc.contains("8835") ||
            hardware.contains("canoe") || board.contains("canoe") ||
            combinedModel.contains("840") || combinedModel.contains("845") || combinedModel.contains("850") ||
            combinedModel.contains("adreno (tm) 84") || combinedModel.contains("adreno 84") ||
            combinedModel.contains("adreno (tm) 9") || combinedModel.contains("adreno 9")
        ) {
            return AdrenoSubFamily.ADRENO_840_PLUS
        }

        if (soc.contains("8750") || soc.contains("8735") ||
            combinedModel.contains("830") || combinedModel.contains("829") || combinedModel.contains("825") ||
            combinedModel.contains("adreno 8") || combinedModel.contains("adreno8") ||
            combinedModel.contains("adreno (tm) 8") || combinedModel.contains("adreno x1")
        ) {
            return AdrenoSubFamily.ADRENO_8XX_ELITE
        }

        if (combinedModel.contains("710") || combinedModel.contains("720") || combinedModel.contains("722")) {
            return AdrenoSubFamily.ADRENO_710_720
        }

        if (combinedModel.contains("750") || combinedModel.contains("740") || combinedModel.contains("735") ||
            combinedModel.contains("732") || combinedModel.contains("730") || combinedModel.contains("725") ||
            combinedModel.contains("702") || combinedModel.contains("adreno 7") ||
            combinedModel.contains("adreno7") || combinedModel.contains("adreno (tm) 7")
        ) {
            return AdrenoSubFamily.ADRENO_7XX_MODERN
        }

        if (combinedModel.contains("adreno 6") || combinedModel.contains("adreno6") ||
            combinedModel.contains("adreno (tm) 6") || Regex("\\b6[0-9]{2}\\b").containsMatchIn(combinedModel)
        ) {
            return AdrenoSubFamily.ADRENO_6XX
        }

        val modelNumber = Regex("adreno[^0-9]*([0-9]{3})").find(combinedModel)?.groupValues?.getOrNull(1)?.toIntOrNull()
        if (modelNumber != null && modelNumber < 600) {
            return AdrenoSubFamily.ADRENO_LEGACY_OR_UNKNOWN
        }

        return AdrenoSubFamily.ADRENO_7XX_MODERN
    }

    fun classifyMaliArchFamily(gpuModelText: String?): MaliArchFamily {
        val text = gpuModelText.orEmpty().trim().lowercase(Locale.ROOT)
        if (text.isBlank()) return MaliArchFamily.NON_MALI
        if (text.contains("adreno") || text.contains("xclipse") || text.contains("powervr") ||
            text.contains("rogue") || text.contains("maleoon") || text.contains("nvidia") ||
            text.contains("tegra") || text.contains("swiftshader")
        ) {
            return MaliArchFamily.NON_MALI
        }

        val tokens = MALI_MODEL_REGEX.findAll(text).mapNotNull { it.groupValues.getOrNull(1) }.toList()
        for (token in tokens) {
            when (token) {
                "g31", "g51", "g52", "g76" -> return MaliArchFamily.V7_BIFROST
                "g57", "g68", "g77", "g78", "g78ae" -> return MaliArchFamily.V9_VALHALL
                "g310", "g510", "g610", "g710" -> return MaliArchFamily.V10_VALHALL
                "g615", "g715" -> return MaliArchFamily.V11_VALHALL
                "g620", "g720" -> return MaliArchFamily.V12_FIFTH_GEN
                "g71", "g72" -> return MaliArchFamily.UNSUPPORTED_MIDGARD_OR_V6
                "g725", "g925" -> return MaliArchFamily.V13_FIFTH_GEN
            }
            if (token.startsWith("t") && token.drop(1).all { it.isDigit() }) {
                return MaliArchFamily.UNSUPPORTED_MIDGARD_OR_V6
            }
        }
        if (text.contains("mali") || text.contains("immortalis") || text.contains("0x13b5")) {
            return MaliArchFamily.UNKNOWN_MALI
        }
        return MaliArchFamily.NON_MALI
    }

    fun detectGpuProfile(context: Context): GpuDeviceProfile {
        val telemetry = readGraphicsTelemetry(context)
        val adrenoSub = detectAdrenoSubFamily(telemetry.gpuName)
        val sysfs = readSysfsGpuModel()
        val soc = readSocModel()
        val hardware = Build.HARDWARE.orEmpty()
        val combined = "${telemetry.gpuName} $sysfs $soc $hardware".lowercase(Locale.ROOT)

        val vendorFamily = when {
            adrenoSub != AdrenoSubFamily.NON_ADRENO -> GpuVendorFamily.ADRENO
            combined.contains("xclipse") || combined.contains("s5e") || combined.contains("exynos") -> GpuVendorFamily.SAMSUNG_XCLIPSE
            combined.contains("powervr") || combined.contains("rogue") || combined.contains("b-series") -> GpuVendorFamily.POWERVR
            combined.contains("mali") || combined.contains("immortalis") || combined.contains("0x13b5") ||
                hardware.lowercase(Locale.ROOT).startsWith("mt") || soc.lowercase(Locale.ROOT).startsWith("mt") ||
                combined.contains("dimensity") || hasMaliKbaseKernel() -> GpuVendorFamily.ARM_MALI
            else -> GpuVendorFamily.OTHER
        }

        val maliArch = if (vendorFamily == GpuVendorFamily.ARM_MALI) {
            val classified = classifyMaliArchFamily("${telemetry.gpuName} $sysfs $soc $hardware")
            if (classified != MaliArchFamily.NON_MALI) classified else MaliArchFamily.UNKNOWN_MALI
        } else {
            MaliArchFamily.NON_MALI
        }

        val malisx2Supported = maliArch.isSupportedByMalisx2() &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            is64BitArmProcess()

        val turnipCapable = adrenoSub != AdrenoSubFamily.NON_ADRENO &&
            adrenoSub != AdrenoSubFamily.ADRENO_LEGACY_OR_UNKNOWN

        val supportsCustom = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && is64BitArmProcess()
        val blockReason = if (!supportsCustom) {
            StormSpectrumApplication.appString(R.string.vk_req_arm64)
        } else {
            null
        }

        val bestName = telemetry.gpuName.ifBlank { sysfs }
        val desc = when {
            bestName.isNotBlank() && soc.isNotBlank() && !bestName.contains(soc, ignoreCase = true) -> "$bestName ($soc)"
            bestName.isNotBlank() -> bestName
            vendorFamily == GpuVendorFamily.ADRENO -> "Qualcomm Adreno ($soc)"
            else -> "${vendorFamily.localizedName(context)} (${soc.ifBlank { hardware }})"
        }

        val hasPanfrost = detectPanfrostKernel()
        val panvkHint = buildPanvkCompatibilityHint(vendorFamily, maliArch, malisx2Supported, hasPanfrost)
        val recommendedTitle = getRecommendedDriverDisplayTitle(adrenoSub, malisx2Supported)
        val drvInfo = buildString {
            if (telemetry.vulkanDeviceApi.isNotBlank()) {
                append(StormSpectrumApplication.appString(R.string.vk_device_api_fmt, telemetry.vulkanDeviceApi))
            }
            if (telemetry.vulkanInstanceApi.isNotBlank()) {
                if (isNotEmpty()) append(" | ")
                append(StormSpectrumApplication.appString(R.string.vk_instance_api_fmt, telemetry.vulkanInstanceApi))
            }
            if (telemetry.driverInfo.isNotBlank()) {
                if (isNotEmpty()) append(" | ")
                append(telemetry.driverInfo)
            }
        }

        return GpuDeviceProfile(
            telemetry = telemetry,
            gpuDescription = desc,
            vendorFamily = vendorFamily,
            adrenoSubFamily = adrenoSub,
            maliArchFamily = maliArch,
            isAdrenoTurnipCapable = turnipCapable,
            isMalisx2Supported = malisx2Supported,
            hasPanfrostKernel = hasPanfrost,
            driverInfo = drvInfo,
            recommendedDriverTitle = recommendedTitle,
            panvkCompatibilityHint = panvkHint,
            supportsCustomDrivers = supportsCustom,
            blockReason = blockReason,
        )
    }

    private fun buildPanvkCompatibilityHint(
        vendorFamily: GpuVendorFamily,
        maliArch: MaliArchFamily,
        malisx2Supported: Boolean,
        hasPanfrost: Boolean,
    ): String? {
        if (vendorFamily != GpuVendorFamily.ARM_MALI) return null
        return when {
            malisx2Supported -> "Arm Mali ${maliArch.displayName} - PanVK (malisx2) supported via kbase"
            hasPanfrost -> "Panfrost/Panthor DRM detected - Mesa PanVK system driver active"
            maliArch == MaliArchFamily.UNSUPPORTED_MIDGARD_OR_V6 -> "Legacy Mali Midgard/Bifrost v6 - use System Vulkan or GLES 3"
            maliArch == MaliArchFamily.UNSUPPORTED_V13_PLUS -> "Mali 5th Gen v13+ - use System Vulkan"
            else -> "Arm Mali detected (Vendor 0x13B5) - System Vulkan or compatible PanVK package"
        }
    }

    fun getRecommendedDriverDisplayTitle(
        subFamily: AdrenoSubFamily,
        malisx2Supported: Boolean = false,
    ): String? {
        if (subFamily == AdrenoSubFamily.NON_ADRENO && malisx2Supported) {
            return "malisx2 (Arm Mali PanVK)"
        }
        return when (subFamily) {
            AdrenoSubFamily.ADRENO_840_PLUS -> "STORM DRIVER 13.0.0 / GameHub 8xx"
            AdrenoSubFamily.ADRENO_8XX_ELITE -> "STORM DRIVER 13.0.0 / GameHub 8xx"
            AdrenoSubFamily.ADRENO_710_720 -> "STORM DRIVER 13.0.0 / Vauzi-17 Turnip"
            AdrenoSubFamily.ADRENO_7XX_MODERN,
            AdrenoSubFamily.ADRENO_6XX,
            -> "STORM DRIVER 13.0.0 / KIMCHI Turnip"
            AdrenoSubFamily.ADRENO_LEGACY_OR_UNKNOWN,
            AdrenoSubFamily.NON_ADRENO,
            -> null
        }
    }
}
