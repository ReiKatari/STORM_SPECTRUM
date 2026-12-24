package com.stormspectrum.emulator.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.RectF
import android.net.Uri
import com.stormspectrum.emulator.model.SpectrumSystem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import android.util.LruCache

data class CustomBezelInfo(
    val file: File,
    val isLandscape: Boolean,
    val width: Int,
    val height: Int,
    val cutoutNormalized: RectF?,
)

object BezelRepository {
    const val CUSTOM_BEZEL_KEY = "custom_bezel_image"

    private data class CachedBezelEntry(
        val lastModified: Long,
        val bitmap: Bitmap,
        val cutout: RectF?,
    )

    private val cache = object : LruCache<String, CachedBezelEntry>(48 * 1024 * 1024) {
        override fun sizeOf(key: String, value: CachedBezelEntry): Int =
            value.bitmap.allocationByteCount.coerceAtLeast(1)
    }

    private fun bezelsRootDir(context: Context): File =
        StormUserStorage.resolveSubdir(context, "bezels")

    private fun systemDir(context: Context, system: SpectrumSystem): File =
        File(bezelsRootDir(context), system.name.lowercase()).apply { mkdirs() }

    private fun targetFile(context: Context, system: SpectrumSystem, isLandscape: Boolean): File =
        File(systemDir(context, system), if (isLandscape) "landscape.png" else "portrait.png")

    private fun cacheKey(system: SpectrumSystem, isLandscape: Boolean): String =
        "${system.name}_${if (isLandscape) "land" else "port"}"

    fun getCustomBezelFile(context: Context, system: SpectrumSystem, isLandscape: Boolean): File? {
        val f = targetFile(context, system, isLandscape)
        return if (f.isFile && f.length() > 0L) f else null
    }

    fun hasAnyCustomBezel(context: Context, system: SpectrumSystem): Boolean =
        getCustomBezelFile(context, system, true) != null || getCustomBezelFile(context, system, false) != null

    suspend fun importCustomBezel(
        context: Context,
        system: SpectrumSystem,
        isLandscape: Boolean,
        uri: Uri,
    ): CustomBezelInfo? = withContext(Dispatchers.IO) {
        runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, boundsOpts)
            }
            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return@runCatching null

            var sampleSize = 1
            val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
            while (maxDim / sampleSize > 2048) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val rawBitmap = context.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, decodeOpts)
            } ?: return@runCatching null

            val argbBitmap = if (rawBitmap.config != Bitmap.Config.ARGB_8888) {
                rawBitmap.copy(Bitmap.Config.ARGB_8888, false).also {
                    rawBitmap.recycle()
                }
            } else {
                rawBitmap
            }

            val dst = targetFile(context, system, isLandscape)
            dst.parentFile?.mkdirs()
            FileOutputStream(dst).use { fos ->
                argbBitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }

            val cutout = detectTransparentCutout(argbBitmap)
            cache.put(
                cacheKey(system, isLandscape),
                CachedBezelEntry(
                    lastModified = dst.lastModified(),
                    bitmap = argbBitmap,
                    cutout = cutout,
                ),
            )

            CustomBezelInfo(
                file = dst,
                isLandscape = isLandscape,
                width = argbBitmap.width,
                height = argbBitmap.height,
                cutoutNormalized = cutout,
            )
        }.getOrNull()
    }

    fun clearCustomBezel(context: Context, system: SpectrumSystem, isLandscape: Boolean): Boolean {
        cache.remove(cacheKey(system, isLandscape))
        val f = targetFile(context, system, isLandscape)
        return if (f.exists()) f.delete() else false
    }

    fun clearAllCustomBezels(context: Context, system: SpectrumSystem): Boolean {
        val a = clearCustomBezel(context, system, true)
        val b = clearCustomBezel(context, system, false)
        return a || b
    }

    fun loadCachedBitmapAndCutout(
        context: Context,
        system: SpectrumSystem,
        isLandscape: Boolean,
    ): Pair<Bitmap, RectF?>? {
        val file = getCustomBezelFile(context, system, isLandscape) ?: return null
        val key = cacheKey(system, isLandscape)
        val mod = file.lastModified()
        val existing = cache.get(key)
        if (existing != null && existing.lastModified == mod && !existing.bitmap.isRecycled) {
            return existing.bitmap to existing.cutout
        }
        val opts = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val bmp = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return null
        val cutout = detectTransparentCutout(bmp)
        cache.put(key, CachedBezelEntry(
            lastModified = mod,
            bitmap = bmp,
            cutout = cutout,
        ))
        return bmp to cutout
    }

    fun getCachedOrLoadCutout(
        context: Context,
        system: SpectrumSystem,
        isLandscape: Boolean,
    ): RectF? = loadCachedBitmapAndCutout(context, system, isLandscape)?.second

    fun findActiveSystemWithCustomBezel(
        context: Context,
        preferred: SpectrumSystem?,
        isLandscape: Boolean,
    ): SpectrumSystem? {
        if (preferred != null && getCustomBezelFile(context, preferred, isLandscape) != null) {
            return preferred
        }
        return SpectrumSystem.entries.firstOrNull { getCustomBezelFile(context, it, isLandscape) != null }
    }

    /**
     * Downsamples [bitmap] and locates the largest interior transparent rectangular cutout
     * (alpha < 32), returning normalized bounds [0..1] or null if no valid cutout exists.
     */
    fun detectTransparentCutout(bitmap: Bitmap): RectF? {
        if (bitmap.width < 16 || bitmap.height < 16) return null

        val maxSampleDim = 160
        val scale = maxSampleDim.toFloat() / maxOf(bitmap.width, bitmap.height).toFloat()
        val sw = (bitmap.width * scale).toInt().coerceIn(16, maxSampleDim)
        val sh = (bitmap.height * scale).toInt().coerceIn(16, maxSampleDim)

        val sampled = if (bitmap.width <= maxSampleDim && bitmap.height <= maxSampleDim) {
            bitmap
        } else {
            Bitmap.createScaledBitmap(bitmap, sw, sh, false)
        }

        val w = sampled.width
        val h = sampled.height
        val pixels = IntArray(w * h)
        sampled.getPixels(pixels, 0, w, 0, 0, w, h)
        if (sampled !== bitmap) {
            sampled.recycle()
        }

        val isTrans = BooleanArray(w * h)
        for (i in pixels.indices) {
            isTrans[i] = Color.alpha(pixels[i]) < 32
        }

        // Flood-fill transparent pixels connected to outer borders so rounded corners don't win
        val isExterior = BooleanArray(w * h)
        val queue = IntArray(w * h)
        var qHead = 0
        var qTail = 0

        fun enqueueIfTrans(idx: Int) {
            if (isTrans[idx] && !isExterior[idx]) {
                isExterior[idx] = true
                queue[qTail++] = idx
            }
        }

        for (x in 0 until w) {
            enqueueIfTrans(x)
            enqueueIfTrans((h - 1) * w + x)
        }
        for (y in 0 until h) {
            enqueueIfTrans(y * w)
            enqueueIfTrans(y * w + (w - 1))
        }

        while (qHead < qTail) {
            val cur = queue[qHead++]
            val cx = cur % w
            val cy = cur / w
            if (cx > 0) enqueueIfTrans(cur - 1)
            if (cx + 1 < w) enqueueIfTrans(cur + 1)
            if (cy > 0) enqueueIfTrans(cur - w)
            if (cy + 1 < h) enqueueIfTrans(cur + w)
        }

        val interiorRect = findLargestTransRect(w, h) { idx -> isTrans[idx] && !isExterior[idx] }
        val minArea = (w * h * 0.08f).toInt()
        if (interiorRect != null && interiorRect.area >= minArea) {
            return RectF(
                interiorRect.left.toFloat() / w.toFloat(),
                interiorRect.top.toFloat() / h.toFloat(),
                (interiorRect.right + 1).toFloat() / w.toFloat(),
                (interiorRect.bottom + 1).toFloat() / h.toFloat(),
            )
        }

        // Fallback for open-edge bezels where cutout touches an outer edge
        val fallbackRect = findLargestTransRect(w, h) { idx -> isTrans[idx] }
        if (fallbackRect != null &&
            fallbackRect.area >= (w * h * 0.12f).toInt() &&
            fallbackRect.width < (w * 0.98f).toInt() &&
            fallbackRect.height < (h * 0.98f).toInt()
        ) {
            return RectF(
                fallbackRect.left.toFloat() / w.toFloat(),
                fallbackRect.top.toFloat() / h.toFloat(),
                (fallbackRect.right + 1).toFloat() / w.toFloat(),
                (fallbackRect.bottom + 1).toFloat() / h.toFloat(),
            )
        }
        return null
    }

    private data class IntRect(val left: Int, val top: Int, val right: Int, val bottom: Int) {
        val width: Int get() = right - left + 1
        val height: Int get() = bottom - top + 1
        val area: Int get() = width * height
    }

    private inline fun findLargestTransRect(
        w: Int,
        h: Int,
        predicate: (Int) -> Boolean,
    ): IntRect? {
        val heights = IntArray(w)
        val stack = IntArray(w + 1)
        var bestArea = 0
        var best: IntRect? = null

        for (y in 0 until h) {
            val rowOff = y * w
            for (x in 0 until w) {
                heights[x] = if (predicate(rowOff + x)) heights[x] + 1 else 0
            }
            var sp = 0
            for (x in 0..w) {
                val curH = if (x < w) heights[x] else 0
                while (sp > 0 && heights[stack[sp - 1]] > curH) {
                    val topIdx = stack[--sp]
                    val rectH = heights[topIdx]
                    val left = if (sp == 0) 0 else stack[sp - 1] + 1
                    val right = x - 1
                    val rectW = right - left + 1
                    val area = rectW * rectH
                    if (area > bestArea && rectW >= 8 && rectH >= 8) {
                        bestArea = area
                        best = IntRect(left, y - rectH + 1, right, y)
                    }
                }
                stack[sp++] = x
            }
        }
        return best
    }
}
