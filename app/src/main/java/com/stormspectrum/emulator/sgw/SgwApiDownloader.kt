package com.stormspectrum.emulator.sgw

import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.StormSpectrumApplication
import com.stormspectrum.emulator.data.RomRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.net.URLDecoder
import java.util.Locale
import java.util.concurrent.atomic.AtomicReference

internal suspend fun downloadWithResumeImpl(
    entry: SgwGameEntry,
    partFile: File,
    onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit,
    isCancelled: () -> Boolean,
): SgwApiClient.DownloadOutcome = withContext(Dispatchers.IO) {
    val urls = (
        listOf(entry.downloadUrl) +
            entry.fallbackDownloadUrls +
            listOfNotNull(entry.fallbackDownloadUrl)
        )
        .filter { it.isNotBlank() }
        .distinct()
    if (urls.isEmpty()) {
        return@withContext SgwApiClient.DownloadOutcome(
            success = false,
            errorMessage = StormSpectrumApplication.appString(R.string.err_url_missing),
        )
    }

    val metaFile = File(partFile.parentFile, partFile.name + ".sgwmeta")
    val expectedPartStamp = "${entry.id}:${entry.translationReleaseId ?: 0}:${entry.translationVersion.orEmpty()}:${entry.version}:${entry.fileSizeBytes}"
    val prevStamp = runCatching { if (metaFile.exists()) metaFile.readText() else null }.getOrNull()
    if (partFile.exists() && prevStamp != expectedPartStamp) {
        partFile.delete()
    }
    runCatching {
        partFile.parentFile?.mkdirs()
        metaFile.writeText(expectedPartStamp)
    }

    var lastError = StormSpectrumApplication.appString(R.string.err_download_failed)
    var lastStatus: Int? = null
    var all404 = true
    val activeCall = AtomicReference<Call?>(null)
    val completionHandle = currentCoroutineContext()[Job]?.invokeOnCompletion {
        activeCall.get()?.cancel()
    }

    try {
        for ((urlIndex, targetUrl) in urls.withIndex()) {
            if (urlIndex > 0) {
                partFile.delete()
            }
            var useRange = true
            for (attempt in 0..1) {
                if (isCancelled() || !currentCoroutineContext().isActive) {
                    activeCall.get()?.cancel()
                    return@withContext SgwApiClient.DownloadOutcome(
                        success = false,
                        errorMessage = StormSpectrumApplication.appString(R.string.err_cancelled),
                    )
                }

                var existingBytes = if (useRange && partFile.exists()) partFile.length() else 0L
                val reqBuilder = Request.Builder()
                    .url(targetUrl)
                    .header("User-Agent", SgwApiClient.USER_AGENT)
                    .header("Accept", "*/*")
                    .header("Accept-Encoding", "identity")
                if (existingBytes > 0L) {
                    reqBuilder.header("Range", "bytes=$existingBytes-")
                }

                val call = SgwApiClient.downloadClient.newCall(reqBuilder.build())
                activeCall.set(call)
                if (isCancelled() || !currentCoroutineContext().isActive) {
                    call.cancel()
                    return@withContext SgwApiClient.DownloadOutcome(
                        success = false,
                        errorMessage = StormSpectrumApplication.appString(R.string.err_cancelled),
                    )
                }

                var retryWithoutRange = false
                try {
                    call.execute().use { response ->
                        lastStatus = response.code
                        if (response.code != 404) {
                            all404 = false
                        }
                        if (response.code == 416) {
                            partFile.delete()
                            existingBytes = 0L
                            if (useRange) {
                                useRange = false
                                retryWithoutRange = true
                                return@use
                            }
                            lastError = StormSpectrumApplication.appString(R.string.err_http_fmt, 416)
                            return@use
                        }
                        if (!response.isSuccessful && response.code != 206) {
                            lastError = StormSpectrumApplication.appString(R.string.err_http_fmt, response.code)
                            return@use
                        }

                        val body = response.body ?: run {
                            lastError = StormSpectrumApplication.appString(R.string.err_empty_body)
                            return@use
                        }

                        val contentType = (response.header("Content-Type") ?: body.contentType()?.toString())
                            .orEmpty()
                            .lowercase()
                        if (contentType.contains("text/html") || contentType.contains("application/json")) {
                            partFile.delete()
                            lastError = StormSpectrumApplication.appString(R.string.err_unexpected_content_type_fmt, contentType)
                            return@use
                        }

                        val appendMode = response.code == 206 && existingBytes > 0L
                        if (!appendMode && existingBytes > 0L) {
                            partFile.delete()
                            existingBytes = 0L
                        }

                        val contentLength = body.contentLength()
                        val totalBytes = if (contentLength > 0L) existingBytes + contentLength else entry.fileSizeBytes
                        val dispName = parseFileNameFromHeaders(
                            response.header("X-Filename"),
                            response.header("Content-Disposition"),
                        ) ?: inferFilenameFromUrl(response.request.url.toString(), entry)

                        partFile.parentFile?.mkdirs()
                        body.byteStream().use { input ->
                            FileOutputStream(partFile, appendMode).use { output ->
                                val buf = ByteArray(64 * 1024)
                                var copied = existingBytes
                                onProgress(copied, totalBytes)
                                while (true) {
                                    if (isCancelled() || !currentCoroutineContext().isActive) {
                                        call.cancel()
                                        throw CancellationException(StormSpectrumApplication.appString(R.string.err_cancelled))
                                    }
                                    val read = input.read(buf)
                                    if (read < 0) break
                                    output.write(buf, 0, read)
                                    copied += read
                                    onProgress(copied, totalBytes)
                                }
                                output.flush()
                            }
                        }

                        if (partFile.length() <= 0L) {
                            lastError = StormSpectrumApplication.appString(R.string.err_empty_download)
                            return@use
                        }
                        if (entry.fileSizeBytes > 0L && partFile.length() != entry.fileSizeBytes) {
                            partFile.delete()
                            lastError = StormSpectrumApplication.appString(R.string.err_download_failed)
                            return@use
                        }
                        runCatching { metaFile.delete() }

                        return@withContext SgwApiClient.DownloadOutcome(
                            success = true,
                            file = partFile,
                            suggestedFileName = dispName,
                            httpStatusCode = response.code,
                        )
                    }
                } catch (_: CancellationException) {
                    call.cancel()
                    return@withContext SgwApiClient.DownloadOutcome(
                        success = false,
                        errorMessage = StormSpectrumApplication.appString(R.string.err_cancelled),
                    )
                } catch (t: Throwable) {
                    all404 = false
                    lastError = t.message ?: t::class.java.simpleName
                    if (isCancelled() || !currentCoroutineContext().isActive) {
                        call.cancel()
                        return@withContext SgwApiClient.DownloadOutcome(
                            success = false,
                            errorMessage = StormSpectrumApplication.appString(R.string.err_cancelled),
                        )
                    }
                } finally {
                    activeCall.compareAndSet(call, null)
                }

                if (!retryWithoutRange) {
                    break
                }
            }
        }
    } finally {
        completionHandle?.dispose()
    }

    if (all404) {
        return@withContext SgwApiClient.DownloadOutcome(
            success = false,
            httpStatusCode = 404,
            errorMessage = StormSpectrumApplication.appString(R.string.err_file_404),
        )
    }

    SgwApiClient.DownloadOutcome(
        success = false,
        httpStatusCode = lastStatus,
        errorMessage = lastError,
    )
}

private fun parseFileNameFromHeaders(xFilename: String?, contentDisposition: String?): String? {
    if (!xFilename.isNullOrBlank()) {
        val decoded = runCatching { URLDecoder.decode(xFilename.trim(), "UTF-8") }.getOrDefault(xFilename.trim())
        if (decoded.isNotBlank()) return decoded.substringAfterLast('/').substringAfterLast('\\')
    }
    if (contentDisposition.isNullOrBlank()) return null
    val utf8Match = Regex("""filename\*\s*=\s*(?:UTF-8''|utf-8'')([^;\r\n]+)""").find(contentDisposition)
    if (utf8Match != null) {
        val decoded = runCatching { URLDecoder.decode(utf8Match.groupValues[1].trim().trim('"'), "UTF-8") }.getOrNull()
        if (!decoded.isNullOrBlank()) return decoded.substringAfterLast('/').substringAfterLast('\\')
    }
    val match = Regex("""filename\*?=(?:UTF-8'')?"?([^";\r\n]+)"?""", RegexOption.IGNORE_CASE).find(contentDisposition)
    return match?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }
}

private fun inferFilenameFromUrl(url: String, entry: SgwGameEntry): String {
    val tail = url.substringBefore('?').substringAfterLast('/').trim()
    val extLower = tail.substringAfterLast('.', "").lowercase(Locale.ROOT)
    if (extLower in RomRepository.ROM_EXTENSIONS || extLower == "zip" || extLower == "7z") {
        return tail
    }
    entry.fileName?.trim()?.takeIf { it.isNotBlank() }?.let { raw ->
        val clean = raw.substringAfterLast('/').substringAfterLast('\\').trim()
        if (clean.isNotBlank()) return clean
    }
    val safeBase = entry.title.replace(Regex("""[\\/:*?"<>|]"""), "_").trim().ifBlank { "game_${entry.id}" }
    val ext = when (entry.platform) {
        SgwPlatform.ZX_SPECTRUM_NEXT -> "nex"
        SgwPlatform.ZX80 -> "o"
        SgwPlatform.ZX81 -> "p"
        SgwPlatform.SINCLAIR_QL -> "mdv"
        SgwPlatform.SAM_COUPE -> "mgt"
        SgwPlatform.JUPITER_ACE -> "ace"
        else -> "tap"
    }
    return "$safeBase.$ext"
}
