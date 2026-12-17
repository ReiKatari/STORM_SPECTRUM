package com.stormspectrum.emulator.update

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.stormspectrum.emulator.BuildConfig
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.StormSpectrumApplication
import com.stormspectrum.emulator.sgw.SgwSmartDns
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

data class UpdateAsset(
    val name: String,
    val url: String,
    val sizeBytes: Long,
    val sha256: String = "",
)

data class UpdateReleaseInfo(
    val version: String,
    val title: String,
    val changelogMd: String,
    val publishedAt: String,
    val releasePageUrl: String,
    val sourceLabel: String,
    val apkAsset: UpdateAsset?,
)

data class DualMirrorUpdateBundle(
    val primary: UpdateReleaseInfo,
    val stormRelease: UpdateReleaseInfo?,
    val githubRelease: UpdateReleaseInfo?,
)

sealed class UpdateCheckResult {
    data class Available(val bundle: DualMirrorUpdateBundle) : UpdateCheckResult()
    data class UpToDate(val currentVersion: String) : UpdateCheckResult()
    data class Error(val message: String) : UpdateCheckResult()
}

sealed interface UpdateDownloadState {
    data object Idle : UpdateDownloadState
    data class Downloading(
        val bytesRead: Long,
        val totalBytes: Long,
        val speedBytesPerSec: Long,
    ) : UpdateDownloadState
    data class Ready(val apkFile: File) : UpdateDownloadState
    data class Error(val message: String) : UpdateDownloadState
}

private data class MirrorFetchOutcome(
    val succeeded: Boolean,
    val releases: List<UpdateReleaseInfo>,
    val errorMessage: String? = null,
)

object StormUpdateMirrorClient {
    private const val GITHUB_API = "https://api.github.com/repos/ReiKatari/STORM_SPECTRUM/releases"
    private const val GITHUB_RELEASES_HTML = "https://github.com/ReiKatari/STORM_SPECTRUM/releases"
    private const val SGW_API_PRIMARY = "https://stormgamesworld.ru/api/programs/releases?repo=STORM_SPECTRUM"
    private const val SGW_API_MIRROR = "https://storm-games.world/api/programs/releases?repo=STORM_SPECTRUM"

    private val USER_AGENT: String
        get() = "STORM-SPECTRUM-Updater/${BuildConfig.VERSION_NAME.trim().removePrefix("v").removePrefix("V")}"

    private val client by lazy {
        SgwSmartDns.createHttpClient()
            .newBuilder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    internal fun optCleanString(obj: JSONObject, key: String): String {
        if (!obj.has(key) || obj.isNull(key)) return ""
        val value = obj.optString(key, "").trim()
        return if (value.equals("null", ignoreCase = true)) "" else value
    }

    internal fun sanitizeSgwUrl(raw: String, hostBase: String = "https://stormgamesworld.ru"): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank() || trimmed.equals("null", ignoreCase = true)) return ""
        val fixedHost = trimmed
            .replace("https://0.0.0.0:4000", hostBase)
            .replace("http://0.0.0.0:4000", hostBase)
        return if (fixedHost.startsWith("/")) "$hostBase$fixedHost" else fixedHost
    }

    internal fun normalizeSha256(raw: String): String {
        val cleaned = raw.trim()
            .removePrefix("sha256:")
            .removePrefix("SHA256:")
            .trim()
            .lowercase()
        return if (cleaned.length == 64 && cleaned.all { it in '0'..'9' || it in 'a'..'f' }) cleaned else ""
    }

    internal fun computeFileSha256(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        val buf = ByteArray(32768)
        FileInputStream(file).use { input ->
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                md.update(buf, 0, n)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    private fun extractSha256FromChecksumText(text: String, targetFileName: String): String {
        val targetLower = targetFileName.lowercase()
        val lines = text.lines()
        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) continue
            val parts = trimmed.split(Regex("\\s+"))
            val hash = normalizeSha256(parts.firstOrNull().orEmpty())
            if (hash.isNotEmpty()) {
                val fname = parts.getOrNull(1)?.trimStart('*')?.lowercase().orEmpty()
                if (fname.isEmpty() || fname == targetLower || fname.endsWith("/$targetLower")) {
                    return hash
                }
            }
        }
        return ""
    }

    private fun fetchSha256Sidecar(url: String, targetFileName: String): String {
        if (url.isBlank()) return ""
        return runCatching {
            val req = Request.Builder().url(url).header("User-Agent", USER_AGENT).build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use ""
                val text = resp.body?.string().orEmpty()
                extractSha256FromChecksumText(text, targetFileName)
            }
        }.getOrDefault("")
    }

    suspend fun checkLatestUpdateDetailed(
        preferredSource: String = "auto",
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        coroutineScope {
            val ghTask = async { fetchGitHubReleasesOutcome() }
            val sgwTask = async { fetchSgwReleasesOutcome() }

            val ghOutcome = ghTask.await()
            val sgwOutcome = sgwTask.await()

            if (!ghOutcome.succeeded && !sgwOutcome.succeeded) {
                val err = sgwOutcome.errorMessage
                    ?: ghOutcome.errorMessage
                    ?: StormSpectrumApplication.appString(R.string.err_network_unavailable)
                return@coroutineScope UpdateCheckResult.Error(err)
            }

            val ghReleases = ghOutcome.releases.filter {
                it.apkAsset != null && compareVersions(it.version, BuildConfig.VERSION_NAME) > 0
            }
            val sgwReleases = sgwOutcome.releases.filter {
                it.apkAsset != null && compareVersions(it.version, BuildConfig.VERSION_NAME) > 0
            }

            val bestGh = ghReleases.maxWithOrNull { a, b -> compareVersions(a.version, b.version) }
            val bestSgw = sgwReleases.maxWithOrNull { a, b -> compareVersions(a.version, b.version) }
            val cleanCur = BuildConfig.VERSION_NAME.trim().removePrefix("v").removePrefix("V")
            if (bestGh == null && bestSgw == null) {
                return@coroutineScope UpdateCheckResult.UpToDate(cleanCur)
            }

            val highestVer = when {
                bestGh != null && bestSgw != null ->
                    if (compareVersions(bestSgw.version, bestGh.version) >= 0) bestSgw.version else bestGh.version
                bestSgw != null -> bestSgw.version
                bestGh != null -> bestGh.version
                else -> return@coroutineScope UpdateCheckResult.UpToDate(cleanCur)
            }

            val sgwForHighest = bestSgw?.takeIf { compareVersions(it.version, highestVer) == 0 }
            val ghForHighest = bestGh?.takeIf { compareVersions(it.version, highestVer) == 0 }

            val primary = when {
                preferredSource.equals("github", ignoreCase = true) -> ghForHighest ?: sgwForHighest
                else -> sgwForHighest ?: ghForHighest
            } ?: return@coroutineScope UpdateCheckResult.UpToDate(cleanCur)

            UpdateCheckResult.Available(
                DualMirrorUpdateBundle(
                    primary = primary,
                    stormRelease = sgwForHighest,
                    githubRelease = ghForHighest,
                )
            )
        }
    }

    suspend fun checkLatestUpdate(
        preferredSource: String = "auto",
    ): DualMirrorUpdateBundle? {
        return (checkLatestUpdateDetailed(preferredSource) as? UpdateCheckResult.Available)?.bundle
    }

    private fun fetchGitHubReleasesOutcome(): MirrorFetchOutcome {
        return runCatching {
            val req = Request.Builder().url(GITHUB_API).header("User-Agent", USER_AGENT).build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@use MirrorFetchOutcome(
                        false,
                        emptyList(),
                        "GitHub ${StormSpectrumApplication.appString(R.string.err_http_fmt, resp.code)}",
                    )
                }
                val arr = JSONArray(resp.body?.string() ?: "[]")
                val out = mutableListOf<UpdateReleaseInfo>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    if (obj.optBoolean("draft", false)) continue
                    if (obj.optBoolean("prerelease", false)) continue
                    val tag = optCleanString(obj, "tag_name").removePrefix("v").removePrefix("V")
                    if (tag.isBlank()) continue
                    val assetsArr = obj.optJSONArray("assets")
                    var apk: UpdateAsset? = null
                    var shaSidecarUrl = ""
                    if (assetsArr != null) {
                        for (j in 0 until assetsArr.length()) {
                            val a = assetsArr.optJSONObject(j) ?: continue
                            val name = optCleanString(a, "name")
                            val dl = optCleanString(a, "browser_download_url")
                            if (name.endsWith(".apk", ignoreCase = true) && dl.isNotBlank() && apk == null) {
                                val digest = normalizeSha256(
                                    optCleanString(a, "digest").ifBlank { optCleanString(a, "sha256") },
                                )
                                apk = UpdateAsset(name = name, url = dl, sizeBytes = a.optLong("size", 0L), sha256 = digest)
                            } else if ((name.endsWith(".sha256", ignoreCase = true) || name.equals("SHA256SUMS.txt", ignoreCase = true) || name.equals("SHA256SUMS", ignoreCase = true)) && dl.isNotBlank()) {
                                shaSidecarUrl = dl
                            }
                        }
                    }
                    if (apk != null && apk.sha256.isEmpty() && shaSidecarUrl.isNotBlank()) {
                        apk = apk.copy(sha256 = fetchSha256Sidecar(shaSidecarUrl, apk.name))
                    }
                    out.add(
                        UpdateReleaseInfo(
                            version = tag,
                            title = optCleanString(obj, "name").ifBlank { "STORM SPECTRUM $tag" },
                            changelogMd = optCleanString(obj, "body"),
                            publishedAt = optCleanString(obj, "published_at"),
                            releasePageUrl = optCleanString(obj, "html_url").ifBlank { GITHUB_RELEASES_HTML },
                            sourceLabel = "GitHub",
                            apkAsset = apk,
                        )
                    )
                }
                MirrorFetchOutcome(true, out)
            }
        }.getOrElse { err ->
            MirrorFetchOutcome(false, emptyList(), err.message ?: "GitHub error")
        }
    }

    private fun fetchSgwReleasesOutcome(): MirrorFetchOutcome {
        val endpoints = listOf(
            SGW_API_PRIMARY to "https://stormgamesworld.ru",
            SGW_API_MIRROR to "https://storm-games.world",
        )
        var lastError: String? = null
        for ((apiUrl, hostBase) in endpoints) {
            val res = runCatching {
                val req = Request.Builder().url(apiUrl).header("User-Agent", USER_AGENT).build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        return@use MirrorFetchOutcome(
                            false,
                            emptyList(),
                            "SGW ${StormSpectrumApplication.appString(R.string.err_http_fmt, resp.code)}",
                        )
                    }
                    val root = JSONObject(resp.body?.string() ?: "{}")
                    val repoObj = root.optJSONObject("repository") ?: root
                    val arr = repoObj.optJSONArray("releases")
                        ?: root.optJSONArray("releases")
                        ?: root.optJSONObject("release")?.let { JSONArray().put(it) }
                        ?: return@use MirrorFetchOutcome(true, emptyList())
                    val out = mutableListOf<UpdateReleaseInfo>()
                    for (i in 0 until arr.length()) {
                        val rel = arr.optJSONObject(i) ?: continue
                        if (rel.optBoolean("isPrerelease", false)) continue
                        val ver = optCleanString(rel, "version").removePrefix("v").removePrefix("V")
                        if (ver.isBlank()) continue
                        val assetsArr = rel.optJSONArray("assets")
                        var apk: UpdateAsset? = null
                        if (assetsArr != null && assetsArr.length() > 0) {
                            for (j in 0 until assetsArr.length()) {
                                val a = assetsArr.optJSONObject(j) ?: continue
                                val name = optCleanString(a, "name")
                                if (name.endsWith(".apk", ignoreCase = true)) {
                                    val rawDl = optCleanString(a, "downloadUrl")
                                        .ifBlank { optCleanString(a, "browser_download_url") }
                                    val dlUrl = sanitizeSgwUrl(rawDl, hostBase)
                                    val sha = normalizeSha256(
                                        optCleanString(a, "sha256")
                                            .ifBlank { optCleanString(a, "checksum") }
                                            .ifBlank { optCleanString(a, "digest") },
                                    )
                                    if (dlUrl.isNotBlank()) {
                                        apk = UpdateAsset(name, dlUrl, a.optLong("size", 0L), sha)
                                        break
                                    }
                                }
                            }
                        } else {
                            val fallbackName = "STORM_SPECTRUM_$ver.apk"
                            val fallbackUrl = sanitizeSgwUrl(
                                "$hostBase/api/programs/download?repo=STORM_SPECTRUM&tag=$ver&file=$fallbackName",
                                hostBase,
                            )
                            if (fallbackUrl.isNotBlank()) {
                                apk = UpdateAsset(fallbackName, fallbackUrl, 0L)
                            }
                        }
                        val published = optCleanString(rel, "publishedAt")
                            .ifBlank { optCleanString(rel, "createdAt") }
                        out.add(
                            UpdateReleaseInfo(
                                version = ver,
                                title = optCleanString(rel, "title").ifBlank { "STORM SPECTRUM $ver" },
                                changelogMd = optCleanString(rel, "notes"),
                                publishedAt = published,
                                releasePageUrl = "$hostBase/programs?repo=STORM_SPECTRUM&tag=$ver",
                                sourceLabel = "STORM GAMES WORLD",
                                apkAsset = apk,
                            )
                        )
                    }
                    MirrorFetchOutcome(true, out)
                }
            }.getOrElse { err ->
                MirrorFetchOutcome(false, emptyList(), err.message ?: "SGW error")
            }
            if (res.succeeded) return res
            lastError = res.errorMessage
        }
        return MirrorFetchOutcome(false, emptyList(), lastError ?: "SGW error")
    }

    internal fun verifyApkZipHeader(file: File): Boolean {
        if (!file.exists() || file.length() < 64L) return false
        return runCatching {
            val header = ByteArray(4)
            FileInputStream(file).use { input ->
                if (input.read(header) < 4) return false
            }
            header[0] == 0x50.toByte() &&
                header[1] == 0x4B.toByte() &&
                header[2] == 0x03.toByte() &&
                header[3] == 0x04.toByte()
        }.getOrDefault(false)
    }

    suspend fun downloadApk(
        context: Context,
        release: UpdateReleaseInfo,
        fallbackUrl: String? = null,
        fallbackSourceName: String? = null,
        onCallCreated: ((Call) -> Unit)? = null,
        onProgress: (UpdateDownloadState) -> Unit,
    ) = withContext(Dispatchers.IO) {
        val notifier = UpdateNotificationHelper(context.applicationContext)
        val asset = release.apkAsset ?: run {
            val err = StormSpectrumApplication.appString(R.string.err_apk_missing)
            notifier.showFailed(err)
            onProgress(UpdateDownloadState.Error(err))
            return@withContext
        }

        val fileName = asset.name.ifBlank { "STORM_SPECTRUM_${release.version}.apk" }
        val finalFile = File(context.cacheDir, fileName)
        val tmpFile = File(context.cacheDir, "$fileName.tmp")

        val urls = buildList {
            if (asset.url.isNotBlank()) add(asset.url)
            val fb = fallbackUrl?.trim().orEmpty()
            if (fb.isNotBlank() && none { it.equals(fb, ignoreCase = true) }) {
                add(fb)
            }
        }
        if (urls.isEmpty()) {
            val err = StormSpectrumApplication.appString(R.string.err_url_missing)
            notifier.showFailed(err)
            onProgress(UpdateDownloadState.Error(err))
            return@withContext
        }

        var lastError: String? = null
        for ((index, targetUrl) in urls.withIndex()) {
            if (tmpFile.exists()) tmpFile.delete()
            val outcome = runCatching {
                val req = Request.Builder().url(targetUrl).header("User-Agent", USER_AGENT).build()
                val call = client.newCall(req)
                onCallCreated?.invoke(call)
                call.execute().use { resp ->
                    if (!resp.isSuccessful) error(StormSpectrumApplication.appString(R.string.err_http_fmt, resp.code))
                    val body = resp.body ?: error(StormSpectrumApplication.appString(R.string.err_empty_body))
                    val total = body.contentLength().takeIf { it > 0L } ?: asset.sizeBytes
                    val buf = ByteArray(32768)
                    var readTotal = 0L
                    var lastTickMs = System.currentTimeMillis()
                    var bytesSinceTick = 0L
                    var emaSpeed = 0.0

                    onProgress(UpdateDownloadState.Downloading(0L, total, 0L))
                    notifier.showDownloading(release.version, 0L, total)

                    body.byteStream().use { input ->
                        FileOutputStream(tmpFile).use { output ->
                            while (true) {
                                val r = input.read(buf)
                                if (r <= 0) break
                                output.write(buf, 0, r)
                                readTotal += r
                                bytesSinceTick += r
                                val now = System.currentTimeMillis()
                                val elapsed = now - lastTickMs
                                if (elapsed >= 250L) {
                                    val instant = (bytesSinceTick.toDouble() * 1000.0) / elapsed.coerceAtLeast(1L).toDouble()
                                    emaSpeed = if (emaSpeed <= 1.0) instant else (emaSpeed * 0.65 + instant * 0.35)
                                    lastTickMs = now
                                    bytesSinceTick = 0L
                                    notifier.showDownloading(release.version, readTotal, total)
                                    onProgress(UpdateDownloadState.Downloading(readTotal, total, emaSpeed.toLong()))
                                }
                            }
                            output.flush()
                        }
                    }

                    if (total > 0L && readTotal < total) {
                        error(StormSpectrumApplication.appString(R.string.err_incomplete_download_fmt, readTotal, total))
                    }
                    if (!verifyApkZipHeader(tmpFile)) {
                        error(StormSpectrumApplication.appString(R.string.err_invalid_apk))
                    }
                    val expectedSha = normalizeSha256(asset.sha256)
                    if (expectedSha.isNotEmpty()) {
                        val actualSha = computeFileSha256(tmpFile)
                        if (!actualSha.equals(expectedSha, ignoreCase = true)) {
                            error(StormSpectrumApplication.appString(R.string.err_invalid_apk))
                        }
                    }

                    onProgress(UpdateDownloadState.Downloading(readTotal, total.coerceAtLeast(readTotal), emaSpeed.toLong()))
                    if (finalFile.exists()) finalFile.delete()
                    if (!tmpFile.renameTo(finalFile)) {
                        tmpFile.copyTo(finalFile, overwrite = true)
                        tmpFile.delete()
                    }
                    finalFile
                }
            }

            if (outcome.isSuccess) {
                val readyFile = outcome.getOrThrow()
                notifier.showReadyToInstall(release.version, buildInstallApkIntent(context, readyFile))
                onProgress(UpdateDownloadState.Ready(readyFile))
                return@withContext
            }

            val err = outcome.exceptionOrNull()
            if (tmpFile.exists()) tmpFile.delete()
            if (err is CancellationException) {
                notifier.cancel()
                onProgress(UpdateDownloadState.Idle)
                throw err
            }
            val srcNote = if (index > 0 && !fallbackSourceName.isNullOrBlank()) "$fallbackSourceName: " else ""
            lastError = "$srcNote${err?.message ?: StormSpectrumApplication.appString(R.string.err_download_failed)}"
        }

        val finalMsg = lastError ?: StormSpectrumApplication.appString(R.string.err_download_failed)
        notifier.showFailed(finalMsg)
        onProgress(UpdateDownloadState.Error(finalMsg))
    }

    fun buildInstallApkIntent(context: Context, apkFile: File): Intent {
        val uri = UpdateContentProvider.getUpdateFileUri(context, apkFile)
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun installApk(context: Context, apkFile: File) {
        UpdateNotificationHelper(context.applicationContext).cancel()
        context.startActivity(buildInstallApkIntent(context, apkFile))
    }

    fun installApkWithPermissionCheck(activity: Activity, apkFile: File): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !activity.packageManager.canRequestPackageInstalls()) {
            StormUpdateSession.setPendingInstallFile(apkFile)
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${activity.packageName}"),
            )
            activity.startActivity(permIntent)
            return false
        }
        StormUpdateSession.setPendingInstallFile(null)
        installApk(activity, apkFile)
        return true
    }

    fun compareVersions(a: String, b: String): Int {
        val pa = a.trim().removePrefix("v").removePrefix("V").split('.').map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
        val pb = b.trim().removePrefix("v").removePrefix("V").split('.').map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
        val max = maxOf(pa.size, pb.size)
        for (i in 0 until max) {
            val va = pa.getOrElse(i) { 0 }
            val vb = pb.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }
}

object StormUpdateSession {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow<UpdateDownloadState>(UpdateDownloadState.Idle)
    val state: StateFlow<UpdateDownloadState> = _state.asStateFlow()

    private val _isBackgrounded = MutableStateFlow(false)
    val isBackgrounded: StateFlow<Boolean> = _isBackgrounded.asStateFlow()

    private var activeJob: Job? = null
    private var activeCall: Call? = null

    @Volatile
    private var pendingInstallFile: File? = null

    fun setPendingInstallFile(file: File?) {
        pendingInstallFile = file
    }

    fun retryPendingInstallIfPermitted(activity: Activity) {
        val pending = pendingInstallFile ?: return
        if (!pending.exists()) {
            pendingInstallFile = null
            return
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || activity.packageManager.canRequestPackageInstalls()) {
            pendingInstallFile = null
            StormUpdateMirrorClient.installApk(activity, pending)
        }
    }

    fun startDownload(
        context: Context,
        bundle: DualMirrorUpdateBundle,
        selectedRelease: UpdateReleaseInfo,
    ) {
        val appCtx = context.applicationContext
        val fallbackRelease = when {
            selectedRelease.sourceLabel.equals("GitHub", ignoreCase = true) -> bundle.stormRelease
            else -> bundle.githubRelease
        }
        activeCall?.cancel()
        activeJob?.cancel()
        _isBackgrounded.value = false
        _state.value = UpdateDownloadState.Downloading(
            bytesRead = 0L,
            totalBytes = selectedRelease.apkAsset?.sizeBytes ?: 0L,
            speedBytesPerSec = 0L,
        )
        activeJob = appScope.launch {
            StormUpdateMirrorClient.downloadApk(
                context = appCtx,
                release = selectedRelease,
                fallbackUrl = fallbackRelease?.apkAsset?.url,
                fallbackSourceName = fallbackRelease?.sourceLabel,
                onCallCreated = { call -> activeCall = call },
                onProgress = { st -> _state.value = st },
            )
        }
    }

    fun moveToBackground() {
        _isBackgrounded.value = true
    }

    fun showForeground() {
        _isBackgrounded.value = false
    }

    fun cancelDownload() {
        activeCall?.cancel()
        activeCall = null
        activeJob?.cancel()
        activeJob = null
        _isBackgrounded.value = false
        _state.value = UpdateDownloadState.Idle
    }

    fun resetState() {
        if (activeJob?.isActive == true) return
        _isBackgrounded.value = false
        _state.value = UpdateDownloadState.Idle
    }
}
