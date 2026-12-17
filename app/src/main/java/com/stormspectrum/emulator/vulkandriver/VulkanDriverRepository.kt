package com.stormspectrum.emulator.vulkandriver

import android.content.Context
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.StormSpectrumApplication
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

object VulkanDriverRepository {
    private const val CACHE_TTL_MS = 30L * 60L * 1000L
    private const val RELEASES_PER_PAGE = 12
    private const val MAX_CONCURRENT_REQUESTS = 4
    const val USER_AGENT = "STORM-SPECTRUM/1.11.3 (Android)"
    const val LATEST_STORM_DRIVER_VERSION = "13.0.0"
    private const val LATEST_STORM_DRIVER_DATE = "2026-12-01"
    private const val LATEST_STORM_DRIVER_SIZE_BYTES = 10453646L

    fun stormDriverMirrorsFor(tagName: String, assetName: String): List<String> {
        val cleanTag = tagName.trim().removePrefix("v").removePrefix("V").ifBlank { LATEST_STORM_DRIVER_VERSION }
        val cleanAsset = assetName.trim().ifBlank { "STORM_DRIVER_${cleanTag}.zip" }
        return listOf(
            "https://stormgamesworld.ru/uploads/programs/STORM_DRIVER/$cleanAsset",
            "https://github.com/ReiKatari/STORM_DRIVER/releases/download/$cleanTag/$cleanAsset",
            "https://media.githubusercontent.com/media/ReiKatari/STORM_GAMES_WORLD/main/Files/$cleanAsset",
            "https://github.com/ReiKatari/STORM_GAMES_WORLD/raw/main/Files/$cleanAsset",
        ).distinct()
    }

    val STORM_DRIVER_MIRRORS: List<String> = stormDriverMirrorsFor(
        LATEST_STORM_DRIVER_VERSION,
        "STORM_DRIVER_${LATEST_STORM_DRIVER_VERSION}.zip",
    )

    val ALL_REPOSITORIES: List<VulkanDriverRepoSpec> = listOf(
        VulkanDriverRepoSpec("storm_driver", "STORM DRIVER", "ReiKatari/STORM_DRIVER", DriverRepoCategory.STORM, true, true),
        VulkanDriverRepoSpec("kimchi", "KIMCHI Turnip Drivers", "K11MCH1/AdrenoToolsDrivers", DriverRepoCategory.TURNIP, true, true),
        VulkanDriverRepoSpec("balemuni", "Balemuni Turnip (Apex)", "Balemuni/Balemunis-Aurora", DriverRepoCategory.TURNIP, false, false),
        VulkanDriverRepoSpec("mrpurple", "Mr. Purple Turnip", "MrPurple666/purple-turnip", DriverRepoCategory.TURNIP, false, false),
        VulkanDriverRepoSpec("weabchan", "Weab-Chan Freedreno CI", "Weab-chan/freedreno_turnip-CI", DriverRepoCategory.TURNIP, false, false),
        VulkanDriverRepoSpec("whitebelyash", "Whitebelyash Turnip Hub", "whitebelyash/freedreno_turnip-CI", DriverRepoCategory.TURNIP, false, true),
        VulkanDriverRepoSpec("crueter_8elite", "GameHub Adreno 8xx", "crueter/GameHub-8Elite-Drivers", DriverRepoCategory.QUALCOMM_8XX, false, false),
        VulkanDriverRepoSpec("amaral", "Amaral Adreno Tools", "rickamaral94/Amaral-Adreno-Tools", DriverRepoCategory.TURNIP, true, true),
        VulkanDriverRepoSpec("winnative", "WinNative Drivers", "WinNative-Emu/Drivers", DriverRepoCategory.TURNIP, true, true),
        VulkanDriverRepoSpec("ak_turnip", "AK-Turnip (Mesa Unified)", "aydar-kamaltdinov/mesa-unified", DriverRepoCategory.TURNIP, true, true),
        VulkanDriverRepoSpec("stevenmx_ci", "StevenMX Turnip CI", "StevenMXZ/freedreno_turnip-CI", DriverRepoCategory.TURNIP, true, true),
        VulkanDriverRepoSpec("the412banner", "The412Banner Nightly Turnip", "The412Banner/Banners-Turnip", DriverRepoCategory.TURNIP, true, true),
        VulkanDriverRepoSpec("vauzi_710", "Vauzi-17 Adreno 710 / 720 / 722 Turnip", "Vauzi-17/710", DriverRepoCategory.ADRENO_710, true, true),
        VulkanDriverRepoSpec("stevenmx_tools", "StevenMXZ Adreno Tools", "StevenMXZ/Adreno-Tools-Drivers", DriverRepoCategory.TURNIP, true, true),
        VulkanDriverRepoSpec("malisx2", "malisx2 (Arm Mali PanVK)", "bmdhacks/malisx2", DriverRepoCategory.ALL, true, true),
    )

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .callTimeout(40, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private val ADRENO_710_TOKEN_REGEX = Regex("(^|[^a-z0-9])(a?710|a?720|a?722|adreno[_\\s-]*(710|720|722))([^a-z0-9]|$)")
    private val ADRENO_8XX_TOKEN_REGEX = Regex("(^|[^a-z0-9])(825|829|830|840|845|850|a830|a840|a8xx|gen8|8elite|sm8750|sm8850)([^a-z0-9]|$)")

    fun readGraphicsTelemetry(context: Context): GraphicsTelemetry =
        SpectrumVulkanDriverSupport.readGraphicsTelemetry(context)

    fun detectGpuProfile(context: Context): GpuDeviceProfile =
        SpectrumVulkanDriverSupport.detectGpuProfile(context)

    fun getRecommendedRepoIds(profile: GpuDeviceProfile): List<String> {
        if (profile.adrenoSubFamily == AdrenoSubFamily.NON_ADRENO && profile.isMalisx2Supported) {
            return listOf("malisx2")
        }
        return when (profile.adrenoSubFamily) {
            AdrenoSubFamily.ADRENO_840_PLUS -> listOf("storm_driver", "crueter_8elite", "balemuni")
            AdrenoSubFamily.ADRENO_8XX_ELITE -> listOf("storm_driver", "crueter_8elite", "balemuni", "kimchi")
            AdrenoSubFamily.ADRENO_710_720 -> listOf("storm_driver", "vauzi_710", "kimchi", "mrpurple")
            AdrenoSubFamily.ADRENO_7XX_MODERN -> listOf("storm_driver", "kimchi", "mrpurple", "ak_turnip", "weabchan", "whitebelyash")
            AdrenoSubFamily.ADRENO_6XX -> listOf("storm_driver", "kimchi", "mrpurple", "stevenmx_tools", "weabchan")
            AdrenoSubFamily.ADRENO_LEGACY_OR_UNKNOWN, AdrenoSubFamily.NON_ADRENO -> emptyList()
        }
    }

    fun isRepoSupportedOnDevice(repoId: String, profile: GpuDeviceProfile): Boolean {
        if (repoId == "malisx2") {
            return profile.isMalisx2Supported && profile.adrenoSubFamily == AdrenoSubFamily.NON_ADRENO
        }
        return when (profile.adrenoSubFamily) {
            AdrenoSubFamily.NON_ADRENO, AdrenoSubFamily.ADRENO_LEGACY_OR_UNKNOWN -> false
            AdrenoSubFamily.ADRENO_840_PLUS, AdrenoSubFamily.ADRENO_8XX_ELITE -> repoId != "vauzi_710"
            AdrenoSubFamily.ADRENO_710_720 -> repoId != "crueter_8elite"
            AdrenoSubFamily.ADRENO_7XX_MODERN, AdrenoSubFamily.ADRENO_6XX ->
                repoId != "crueter_8elite" && repoId != "vauzi_710"
        }
    }

    fun isAssetSupportedOnDevice(
        repoId: String,
        releaseTitle: String,
        tagName: String,
        assetName: String,
        profile: GpuDeviceProfile,
    ): Boolean {
        if (!isRepoSupportedOnDevice(repoId, profile)) return false
        if (repoId == "malisx2") {
            val lower = assetName.lowercase(Locale.ROOT)
            return lower.startsWith("malisx2-") && lower.endsWith(".zip") && !lower.endsWith(".sha256.zip")
        }
        if (repoId == "storm_driver") return true

        val text = "$releaseTitle $tagName $assetName".lowercase(Locale.ROOT)
        val hasUnifiedTag = text.contains("a6xx") || text.contains("a7xx") ||
            text.contains("6xx") || text.contains("7xx") ||
            text.contains("unified") || text.contains("all adreno")
        val has710OnlyTag = ADRENO_710_TOKEN_REGEX.containsMatchIn(text) &&
            !text.contains("a7xx") && !text.contains("6xx")

        return when (profile.adrenoSubFamily) {
            AdrenoSubFamily.NON_ADRENO, AdrenoSubFamily.ADRENO_LEGACY_OR_UNKNOWN -> false
            AdrenoSubFamily.ADRENO_840_PLUS -> {
                if (has710OnlyTag) return false
                if (repoId == "crueter_8elite") return !text.contains("a7xx") && !text.contains("a6xx")
                text.contains("840") || text.contains("8850") || text.contains("gen 5") ||
                    text.contains("gen5") || text.contains("a840") || text.contains("gamehub") ||
                    text.contains("adreno 8") || text.contains("adreno8") || text.contains("8 elite") ||
                    text.contains("a8xx") || text.contains("849.") || text.contains("842.")
            }
            AdrenoSubFamily.ADRENO_8XX_ELITE -> {
                if (has710OnlyTag) return false
                if (repoId == "crueter_8elite") return !text.contains("a7xx") && !text.contains("a6xx")
                ADRENO_8XX_TOKEN_REGEX.containsMatchIn(text) ||
                    text.contains("adreno 8") || text.contains("adreno8") ||
                    text.contains("8 elite") || text.contains("gamehub") ||
                    text.contains("842.8") || text.contains("849.")
            }
            AdrenoSubFamily.ADRENO_710_720 -> {
                val is8xxOnly = (ADRENO_8XX_TOKEN_REGEX.containsMatchIn(text) ||
                    text.contains("adreno 8") || text.contains("adreno8") ||
                    text.contains("8 elite") || text.contains("849.") || text.contains("842.")) && !hasUnifiedTag
                !is8xxOnly
            }
            AdrenoSubFamily.ADRENO_7XX_MODERN, AdrenoSubFamily.ADRENO_6XX -> {
                if (has710OnlyTag) return false
                val is8xxOnly = (ADRENO_8XX_TOKEN_REGEX.containsMatchIn(text) ||
                    text.contains("adreno 8") || text.contains("adreno8") ||
                    text.contains("8 elite") || text.contains("849.") || text.contains("842.")) && !hasUnifiedTag
                !is8xxOnly
            }
        }
    }

    fun isDriverCompatibleWithCurrentGpu(
        driverName: String,
        description: String? = null,
        version: String? = null,
        sourceRepo: String? = null,
        profile: GpuDeviceProfile,
    ): Boolean {
        val combined = listOfNotNull(driverName, description, version, sourceRepo).joinToString(" ").lowercase(Locale.ROOT)
        val isPanvk = combined.contains("malisx2") || combined.contains("panvk") ||
            combined.contains("panfrost") || combined.contains("panthor") || combined.contains("libvulkan_panfrost")
        val isAdrenoPkg = combined.contains("turnip") || combined.contains("freedreno") ||
            combined.contains("adreno") || combined.contains("kimchi") ||
            combined.contains("storm_driver") || combined.contains("storm driver") ||
            combined.contains("mrpurple") || combined.contains("weab") ||
            combined.contains("whitebelyash") || combined.contains("gamehub") ||
            combined.contains("crueter") || combined.contains("gen8") ||
            combined.contains("a7xx") || combined.contains("a6xx")

        if (profile.isAdrenoTurnipCapable) {
            if (isPanvk || combined.contains("mali") || combined.contains("xclipse") || combined.contains("powervr")) {
                return false
            }
            if (profile.adrenoSubFamily == AdrenoSubFamily.ADRENO_840_PLUS ||
                profile.adrenoSubFamily == AdrenoSubFamily.ADRENO_8XX_ELITE
            ) {
                if (sourceRepo in setOf("storm_driver", "crueter_8elite")) return true
                return !isDriverPotentiallyIncompatibleWithAdreno8xx(driverName, description, version, profile.adrenoSubFamily)
            }
            return true
        }
        if (isAdrenoPkg) return false
        if (profile.vendorFamily == GpuVendorFamily.ARM_MALI) {
            if (isPanvk) return profile.isMalisx2Supported
            return combined.contains("mali") || (!combined.contains("xclipse") && !combined.contains("powervr"))
        }
        return !isPanvk && !combined.contains("mali")
    }

    fun isDriverPotentiallyIncompatibleWithAdreno8xx(
        driverName: String,
        description: String? = null,
        version: String? = null,
        subFamily: AdrenoSubFamily,
    ): Boolean {
        if (subFamily != AdrenoSubFamily.ADRENO_8XX_ELITE && subFamily != AdrenoSubFamily.ADRENO_840_PLUS) {
            return false
        }
        val combined = listOfNotNull(driverName, description, version).joinToString(" ").lowercase(Locale.ROOT)
        if (subFamily == AdrenoSubFamily.ADRENO_840_PLUS) {
            val ok = combined.contains("840") || combined.contains("8850") ||
                combined.contains("gen 5") || combined.contains("gen5") ||
                combined.contains("a840") || combined.contains("storm") ||
                combined.contains("gamehub") || combined.contains("elite gen")
            return !ok
        }
        val ok = combined.contains("830") || combined.contains("829") || combined.contains("825") ||
            combined.contains("adreno 8") || combined.contains("adreno8") ||
            combined.contains("8 elite") || combined.contains("gen8") ||
            combined.contains("gamehub") || combined.contains("842.8") ||
            combined.contains("849.") || combined.contains("storm")
        return !ok
    }

    fun filterRecommendedGroups(groups: List<VulkanDriverRepoGroup>, profile: GpuDeviceProfile): List<VulkanDriverRepoGroup> {
        val recommendedIds = getRecommendedRepoIds(profile)
        return groups.mapNotNull { group ->
            if (!isRepoSupportedOnDevice(group.spec.id, profile)) return@mapNotNull null
            if (group.releases.isEmpty()) return@mapNotNull if (group.isLoading) group else null
            val filteredReleases = group.releases.mapNotNull { release ->
                val compatAssets = release.assets.filter { asset ->
                    isAssetSupportedOnDevice(group.spec.id, release.title, release.tagName, asset.name, profile)
                }
                if (compatAssets.isEmpty()) null else release.copy(assets = compatAssets)
            }
            if (filteredReleases.isEmpty() && !group.isLoading) null else group.copy(releases = filteredReleases)
        }.sortedWith(
            compareBy { group ->
                val idx = recommendedIds.indexOf(group.spec.id)
                if (idx >= 0) idx else Int.MAX_VALUE
            }
        )
    }

    private fun cacheRoot(context: Context): File =
        File(context.cacheDir, "vulkan_driver_repos").apply { mkdirs() }

    private fun cacheJsonFile(context: Context, repoId: String): File =
        File(cacheRoot(context), "$repoId.json")

    private fun cacheEtagFile(context: Context, repoId: String): File =
        File(cacheRoot(context), "$repoId.etag")

    fun getCachedAllRepositories(context: Context): List<VulkanDriverRepoGroup> {
        return ALL_REPOSITORIES.map { spec ->
            val file = cacheJsonFile(context, spec.id)
            if (file.isFile && file.length() >= 2L) {
                val parsed = runCatching {
                    parseReleasesJson(spec, file.readText(Charsets.UTF_8), isOfflineFallback = false)
                }.getOrNull()
                if (parsed != null) {
                    return@map VulkanDriverRepoGroup(
                        spec = spec,
                        releases = parsed.ifEmpty { getOfflineFallbackForRepo(spec) },
                        isLoading = false,
                        fromCache = true,
                    )
                }
            }
            VulkanDriverRepoGroup(
                spec = spec,
                releases = getOfflineFallbackForRepo(spec),
                isLoading = true,
                fromCache = false,
            )
        }
    }

    suspend fun fetchAllRepositories(context: Context, forceRefresh: Boolean = false): List<VulkanDriverRepoGroup> =
        withContext(Dispatchers.IO) {
            val semaphore = Semaphore(MAX_CONCURRENT_REQUESTS)
            coroutineScope {
                ALL_REPOSITORIES.map { spec ->
                    async {
                        semaphore.withPermit {
                            fetchSingleRepository(context, spec, forceRefresh)
                        }
                    }
                }.awaitAll()
            }
        }

    suspend fun fetchSingleRepository(
        context: Context,
        spec: VulkanDriverRepoSpec,
        forceRefresh: Boolean = false,
    ): VulkanDriverRepoGroup = withContext(Dispatchers.IO) {
        val jsonFile = cacheJsonFile(context, spec.id)
        val etagFile = cacheEtagFile(context, spec.id)
        val now = System.currentTimeMillis()

        if (!forceRefresh && jsonFile.isFile && (now - jsonFile.lastModified() < CACHE_TTL_MS)) {
            val cached = runCatching {
                parseReleasesJson(spec, jsonFile.readText(Charsets.UTF_8), isOfflineFallback = false)
            }.getOrNull()
            if (cached != null) {
                return@withContext VulkanDriverRepoGroup(
                    spec = spec,
                    releases = cached.ifEmpty { getOfflineFallbackForRepo(spec) },
                    isLoading = false,
                    fromCache = true,
                )
            }
        }

        val apiUrl = "https://api.github.com/repos/${spec.repoPath}/releases?per_page=$RELEASES_PER_PAGE"
        val requestBuilder = Request.Builder()
            .url(apiUrl)
            .header("Accept", "application/vnd.github.v3+json")
            .header("User-Agent", USER_AGENT)

        if (!forceRefresh && etagFile.isFile && jsonFile.isFile) {
            val etag = etagFile.readText(Charsets.UTF_8).trim()
            if (etag.isNotEmpty()) {
                requestBuilder.header("If-None-Match", etag)
            }
        }

        val networkAttempt = runCatching {
            client.newCall(requestBuilder.build()).execute().use { response ->
                if (response.code == 304 && jsonFile.isFile) {
                    jsonFile.setLastModified(now)
                    val cached = parseReleasesJson(spec, jsonFile.readText(Charsets.UTF_8), isOfflineFallback = false)
                    return@use VulkanDriverRepoGroup(
                        spec = spec,
                        releases = if (cached.isNotEmpty()) cached else getOfflineFallbackForRepo(spec),
                        isLoading = false,
                        fromCache = true,
                    )
                }
                if (!response.isSuccessful) {
                    throw IllegalStateException(StormSpectrumApplication.appString(R.string.err_http_fmt, response.code))
                }
                val bodyText = response.body?.string().orEmpty()
                if (bodyText.isBlank()) {
                    throw IllegalStateException(StormSpectrumApplication.appString(R.string.err_empty_body))
                }
                val parsed = parseReleasesJson(spec, bodyText, isOfflineFallback = false)
                jsonFile.writeText(bodyText, Charsets.UTF_8)
                response.header("ETag")?.takeIf { it.isNotBlank() }?.let { etag ->
                    etagFile.writeText(etag, Charsets.UTF_8)
                }
                VulkanDriverRepoGroup(
                    spec = spec,
                    releases = parsed.ifEmpty { getOfflineFallbackForRepo(spec) },
                    isLoading = false,
                    fromCache = false,
                )
            }
        }

        networkAttempt.getOrElse { err ->
            val staleCached = if (jsonFile.isFile) {
                runCatching {
                    parseReleasesJson(spec, jsonFile.readText(Charsets.UTF_8), isOfflineFallback = false)
                }.getOrNull()?.takeIf { it.isNotEmpty() }
            } else {
                null
            }
            val fallback = staleCached ?: getOfflineFallbackForRepo(spec)
            VulkanDriverRepoGroup(
                spec = spec,
                releases = fallback,
                isLoading = false,
                fromCache = staleCached != null,
                error = if (fallback.isEmpty()) err.message else null,
            )
        }
    }

    private fun parseReleasesJson(
        spec: VulkanDriverRepoSpec,
        jsonText: String,
        isOfflineFallback: Boolean,
    ): List<VulkanDriverRelease> {
        val array = JSONArray(jsonText)
        val rawList = mutableListOf<Pair<Long, VulkanDriverRelease>>()

        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            if (obj.optBoolean("draft", false)) continue

            val tagName = obj.optString("tag_name").trim()
            val releaseName = obj.optString("name").trim()
            val title = if (spec.useTagName) {
                tagName.ifEmpty { releaseName }
            } else {
                releaseName.ifEmpty { tagName }
            }.ifEmpty { spec.displayName }

            val publishedRaw = obj.optString("published_at").trim()
            val publishedEpoch = parseIsoDateEpoch(publishedRaw)
            val publishedDate = publishedRaw.take(10)
            val notes = obj.optString("body").trim()

            val assetsJson = obj.optJSONArray("assets") ?: continue
            val assets = mutableListOf<VulkanDriverAsset>()
            for (j in 0 until assetsJson.length()) {
                val assetObj = assetsJson.optJSONObject(j) ?: continue
                val assetName = assetObj.optString("name").trim()
                val downloadUrl = assetObj.optString("browser_download_url").trim()
                val sizeBytes = assetObj.optLong("size", 0L)
                if (assetName.isEmpty() || downloadUrl.isEmpty()) continue
                if (!isSupportedDriverArchiveName(assetName, spec.id)) continue

                val extraMirrors = if (spec.id == "storm_driver") {
                    stormDriverMirrorsFor(tagName, assetName)
                } else {
                    emptyList()
                }
                assets.add(VulkanDriverAsset(assetName, downloadUrl, sizeBytes, extraMirrors))
            }
            if (assets.isEmpty()) continue

            rawList.add(
                publishedEpoch to VulkanDriverRelease(
                    id = "${spec.id}:${obj.optLong("id", i.toLong())}",
                    repoId = spec.id,
                    repoDisplayName = spec.displayName,
                    title = title,
                    tagName = tagName,
                    publishedAt = publishedDate,
                    releaseNotes = notes,
                    assets = assets,
                    isFromOfflineFallback = isOfflineFallback,
                )
            )
        }

        return if (spec.sortByPublishTime) {
            rawList.sortedByDescending { it.first }.map { it.second }
        } else {
            rawList.map { it.second }
        }
    }

    private fun isSupportedDriverArchiveName(name: String, repoId: String): Boolean {
        val lower = name.lowercase(Locale.ROOT)
        if (repoId == "malisx2") {
            return lower.startsWith("malisx2-") &&
                lower.endsWith(".zip") &&
                !lower.endsWith(".sha256.zip") &&
                !lower.contains("source")
        }
        if (!lower.endsWith(".zip") && !lower.endsWith(".adpkg.zip") && !lower.endsWith(".adpkg")) {
            return false
        }
        return !lower.endsWith(".sha256.zip") && !lower.contains("source")
    }

    private fun parseIsoDateEpoch(isoDate: String): Long {
        if (isoDate.isBlank()) return 0L
        return runCatching {
            val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
            fmt.timeZone = TimeZone.getTimeZone("UTC")
            fmt.parse(isoDate)?.time ?: 0L
        }.getOrDefault(0L)
    }

    private fun getOfflineFallbackForRepo(spec: VulkanDriverRepoSpec): List<VulkanDriverRelease> {
        return when (spec.id) {
            "storm_driver" -> listOf(
                VulkanDriverRelease(
                    id = "offline:storm_driver:$LATEST_STORM_DRIVER_VERSION",
                    repoId = spec.id,
                    repoDisplayName = spec.displayName,
                    title = "STORM DRIVER $LATEST_STORM_DRIVER_VERSION",
                    tagName = LATEST_STORM_DRIVER_VERSION,
                    publishedAt = LATEST_STORM_DRIVER_DATE,
                    releaseNotes = StormSpectrumApplication.appString(R.string.vk_storm_driver_desc),
                    assets = listOf(
                        VulkanDriverAsset(
                            name = "STORM_DRIVER_${LATEST_STORM_DRIVER_VERSION}.zip",
                            downloadUrl = STORM_DRIVER_MIRRORS.first(),
                            sizeBytes = LATEST_STORM_DRIVER_SIZE_BYTES,
                            mirrorUrls = STORM_DRIVER_MIRRORS.drop(1),
                        )
                    ),
                    isFromOfflineFallback = true,
                )
            )
            "malisx2" -> listOf(
                VulkanDriverRelease(
                    id = "offline:malisx2:v0.7.0",
                    repoId = spec.id,
                    repoDisplayName = spec.displayName,
                    title = "malisx2 0.7.0 (Arm Mali PanVK)",
                    tagName = "v0.7.0",
                    publishedAt = "2026-04-06",
                    releaseNotes = "Open-source Mesa PanVK Vulkan driver for Arm Mali Bifrost v7, Valhall v9-v11, and 5th Gen v12/v13 GPUs (bmdhacks/malisx2).",
                    assets = listOf(
                        VulkanDriverAsset(
                            name = "malisx2-0.7.0-7ff78affed.zip",
                            downloadUrl = "https://github.com/bmdhacks/malisx2/releases/download/v0.7.0/malisx2-0.7.0-7ff78affed.zip",
                            sizeBytes = 4249412L,
                        )
                    ),
                    isFromOfflineFallback = true,
                )
            )
            else -> emptyList()
        }
    }
}
