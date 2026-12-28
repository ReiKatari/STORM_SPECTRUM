package com.stormspectrum.emulator.ui.emulator.skin

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.RectF
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import org.json.JSONObject
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.stormspectrum.emulator.data.BezelRepository
import com.stormspectrum.emulator.model.ScreenRectConfig
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.ui.emulator.overlay.PlayfieldLayoutSolver
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Canvas as ComposeCanvas
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.platform.LocalLayoutDirection
import com.stormspectrum.emulator.data.SpectrumPrefs
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

internal data class Skin3DBitmapAndCutout(
    val bitmap: ImageBitmap,
    val cutout: RectF?,
)

internal data class Skin3DManifestEntry(
    val portraitPath: String,
    val portraitCutout: RectF?,
    val landscapePath: String,
    val landscapeCutout: RectF?,
)

internal object Skin3DRepository {
    private val STYLES = listOf(
        "classic_3d",
        "pearl_white_3d",
        "cobalt_matte_3d",
        "obsidian_3d",
        "atomic_smoke_3d",
    )

    private val skinCache = object : LruCache<String, Skin3DBitmapAndCutout>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Skin3DBitmapAndCutout): Int =
            (value.bitmap.width * value.bitmap.height * 4).coerceAtLeast(1)
    }

    @Volatile
    private var manifestEntries: Map<String, Skin3DManifestEntry>? = null

    private fun parseCutout(arr: org.json.JSONArray?): RectF? {
        val c = arr?.optJSONObject(0) ?: return null
        val l = c.optDouble("left", -1.0).toFloat()
        val t = c.optDouble("top", -1.0).toFloat()
        val r = c.optDouble("right", -1.0).toFloat()
        val b = c.optDouble("bottom", -1.0).toFloat()
        return if (l in 0f..0.95f && t in 0f..0.95f && r > l && b > t && r <= 1f && b <= 1f) {
            RectF(l, t, r, b)
        } else {
            null
        }
    }

    private fun getManifestEntries(context: Context): Map<String, Skin3DManifestEntry> {
        manifestEntries?.let { return it }
        synchronized(this) {
            manifestEntries?.let { return it }
            val parsed = runCatching {
                val raw = context.assets.open("skins3d/skins3d_manifest.json").bufferedReader().use { it.readText() }
                val root = JSONObject(raw)
                val arr = root.optJSONArray("skins") ?: return@runCatching emptyMap()
                val map = HashMap<String, Skin3DManifestEntry>(arr.length())
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val plat = obj.optString("platform").trim().lowercase()
                    val style = obj.optString("style").trim().lowercase()
                    val portFile = obj.optString("portraitAssetFile").trim().ifEmpty { obj.optString("assetFile").trim() }
                    val landFile = obj.optString("landscapeAssetFile").trim().ifEmpty {
                        if (portFile.endsWith(".webp")) portFile.removeSuffix(".webp") + "_landscape.webp" else ""
                    }
                    if (plat.isNotEmpty() && style.isNotEmpty() && portFile.isNotEmpty()) {
                        map["${plat}__${style}"] = Skin3DManifestEntry(
                            portraitPath = "skins3d/$portFile",
                            portraitCutout = parseCutout(obj.optJSONArray("cutouts")),
                            landscapePath = if (landFile.isNotEmpty()) "skins3d/$landFile" else "",
                            landscapeCutout = parseCutout(obj.optJSONArray("landscapeCutouts")),
                        )
                    }
                }
                map.toMap()
            }.getOrDefault(emptyMap())
            manifestEntries = parsed
            return parsed
        }
    }

    fun resolveStyleKey(skinId: SpectrumSkinId): String {
        val k = skinId.key.lowercase()
        return when {
            k.contains("pearl") || k.contains("white") || k.contains("ivory") || k.contains("silver") -> "pearl_white_3d"
            k.contains("cobalt") || k.contains("blue") || k.contains("cyan") || k.contains("teal") || k.contains("emerald") || k.contains("aurora") -> "cobalt_matte_3d"
            k.contains("obsidian") || k.contains("black") || k.contains("carbon") || k.contains("charcoal") || k.contains("stealth") -> "obsidian_3d"
            k.contains("smoke") || k.contains("clear") || k.contains("ice") || k.contains("frost") || k.contains("purple") || k.contains("neon") || k.contains("cyber") -> "atomic_smoke_3d"
            k.contains("classic") || k.contains("48k") || k.contains("gold") -> "classic_3d"
            else -> {
                val list = skinId.system?.let { SpectrumSkinId.forSystem(it).filter { s -> !s.isStudioBezel && s != SpectrumSkinId.CUSTOM_BEZEL && s != SpectrumSkinId.NONE } }.orEmpty()
                val idx = list.indexOf(skinId).coerceAtLeast(0)
                STYLES[idx % STYLES.size]
            }
        }
    }

    fun load3DSkinBitmap(
        context: Context,
        system: SpectrumSystem,
        skinId: SpectrumSkinId,
        isLandscape: Boolean,
        maxW: Int,
        maxH: Int,
    ): Skin3DBitmapAndCutout? {
        if (skinId == SpectrumSkinId.NONE || skinId.isStudioBezel || skinId == SpectrumSkinId.CUSTOM_BEZEL) return null
        val platKey = (skinId.system ?: system).name.lowercase()
        val styleKey = resolveStyleKey(skinId)
        val cacheKey = "${platKey}_${styleKey}_${if (isLandscape) "land" else "port"}_${maxW.coerceAtLeast(64)}x${maxH.coerceAtLeast(64)}"
        skinCache.get(cacheKey)?.let { return it }

        val entry = getManifestEntries(context)["${platKey}__${styleKey}"]
        val candidates = if (isLandscape) {
            listOfNotNull(
                entry?.landscapePath?.takeIf { it.isNotBlank() }?.let { it to entry.landscapeCutout },
                "skins3d/${platKey}/${styleKey}_landscape.webp" to entry?.landscapeCutout,
                "skins3d/${platKey}/classic_3d_landscape.webp" to entry?.landscapeCutout,
                entry?.portraitPath?.takeIf { it.isNotBlank() }?.let { it to entry.portraitCutout },
            )
        } else {
            listOfNotNull(
                entry?.portraitPath?.takeIf { it.isNotBlank() }?.let { it to entry.portraitCutout },
                "skins3d/${platKey}/${styleKey}.webp" to entry?.portraitCutout,
                "skins3d/${platKey}/classic_3d.webp" to entry?.portraitCutout,
            )
        }.distinctBy { it.first }

        for ((rel, manifestCutout) in candidates) {
            val loaded = runCatching {
                context.assets.open(rel).use { stream ->
                    val bytes = stream.readBytes()
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                    val targetMax = maxOf(maxW, maxH).coerceIn(256, 2400)
                    var sample = 1
                    while ((bounds.outWidth / sample) > targetMax || (bounds.outHeight / sample) > targetMax) {
                        sample *= 2
                    }
                    val opts = BitmapFactory.Options().apply {
                        inSampleSize = sample
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                    }
                    val rawBmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return@use null
                    val cutout = manifestCutout ?: BezelRepository.detectTransparentCutout(rawBmp)
                    Skin3DBitmapAndCutout(rawBmp.asImageBitmap(), cutout)
                }
            }.getOrNull()
            if (loaded != null) {
                skinCache.put(cacheKey, loaded)
                return loaded
            }
        }
        return null
    }
}

private val studioBezelBitmapCache = object : LruCache<String, ImageBitmap>(18 * 1024 * 1024) {
    override fun sizeOf(key: String, value: ImageBitmap): Int =
        (value.width * value.height * 4).coerceAtLeast(1)
}

private fun loadBundledStudioBezelBitmap(
    context: Context,
    skinId: SpectrumSkinId,
    resolvedSystem: SpectrumSystem,
    isLandscape: Boolean,
): Skin3DBitmapAndCutout? {
    val candidates = skinId.studioBezelAssetCandidates(resolvedSystem, isLandscape)
    for (assetRel in candidates) {
        studioBezelBitmapCache.get(assetRel)?.let { cached ->
            return Skin3DBitmapAndCutout(cached, null)
        }
        val decoded = runCatching {
            context.assets.open(assetRel).use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        }.getOrNull()
        if (decoded != null) {
            val img = decoded.asImageBitmap()
            studioBezelBitmapCache.put(assetRel, img)
            val cutout = BezelRepository.detectTransparentCutout(decoded)
            return Skin3DBitmapAndCutout(img, cutout)
        }
    }
    return null
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.draw9SliceCutoutImage(
    image: ImageBitmap,
    cutout: RectF?,
    screenRect: Rect,
    wPx: Int,
    hPx: Int,
) {
    val iw = image.width
    val ih = image.height
    if (iw <= 0 || ih <= 0) return
    val c = cutout
    if (c == null || c.width() <= 0.05f || c.height() <= 0.05f) {
        drawImage(image = image, dstOffset = IntOffset.Zero, dstSize = IntSize(wPx, hPx))
        return
    }
    val sx1 = (c.left * iw).roundToInt().coerceIn(1, iw - 2)
    val sx2 = (c.right * iw).roundToInt().coerceIn(sx1 + 1, iw - 1)
    val sy1 = (c.top * ih).roundToInt().coerceIn(1, ih - 2)
    val sy2 = (c.bottom * ih).roundToInt().coerceIn(sy1 + 1, ih - 1)

    val dx1 = screenRect.left.roundToInt().coerceIn(0, wPx)
    val dx2 = screenRect.right.roundToInt().coerceIn(dx1, wPx)
    val dy1 = screenRect.top.roundToInt().coerceIn(0, hPx)
    val dy2 = screenRect.bottom.roundToInt().coerceIn(dy1, hPx)

    val srcXs = intArrayOf(0, sx1, sx2, iw)
    val srcYs = intArrayOf(0, sy1, sy2, ih)
    val dstXs = intArrayOf(0, dx1, dx2, wPx)
    val dstYs = intArrayOf(0, dy1, dy2, hPx)

    for (row in 0 until 3) {
        val sh = srcYs[row + 1] - srcYs[row]
        val dh = dstYs[row + 1] - dstYs[row]
        if (sh <= 0 || dh <= 0) continue
        for (col in 0 until 3) {
            if (row == 1 && col == 1) continue
            val sw = srcXs[col + 1] - srcXs[col]
            val dw = dstXs[col + 1] - dstXs[col]
            if (sw <= 0 || dw <= 0) continue
            drawImage(
                image = image,
                srcOffset = IntOffset(srcXs[col], srcYs[row]),
                srcSize = IntSize(sw, sh),
                dstOffset = IntOffset(dstXs[col], dstYs[row]),
                dstSize = IntSize(dw, dh),
            )
        }
    }
}

/**
 * Computes game viewport Rect via the unified PlayfieldLayoutSolver so 3D skins,
 * bezels, surface renderers, and virtual overlays share pixel-identical geometry (SPEC-009, SPEC-054).
 */
fun computeGameViewportRect(
    containerW: Int,
    containerH: Int,
    system: SpectrumSystem,
    skinId: SpectrumSkinId,
    aspectMode: Int,
    nativeW: Int = system.defaultWidth,
    nativeH: Int = system.defaultHeight,
    customScreen: ScreenRectConfig? = null,
    safeLeftPx: Float = 0f,
    safeTopPx: Float = 0f,
    safeRightPx: Float = 0f,
    safeBottomPx: Float = 0f,
    @Suppress("UNUSED_PARAMETER") controlsVisible: Boolean = true,
    @Suppress("UNUSED_PARAMETER") hotkeysVisible: Boolean = true,
    customBezelCutout: RectF? = null,
    densityPx: Float = 2.75f,
): Rect = PlayfieldLayoutSolver.solve(
    containerW = containerW,
    containerH = containerH,
    system = system,
    skinId = skinId,
    aspectMode = aspectMode,
    nativeW = nativeW,
    nativeH = nativeH,
    customScreen = customScreen,
    safeLeftPx = safeLeftPx,
    safeTopPx = safeTopPx,
    safeRightPx = safeRightPx,
    safeBottomPx = safeBottomPx,
    densityPx = densityPx,
    customBezelCutout = customBezelCutout,
).gameRect

@Composable
fun ConsoleSkinOverlayView(
    skinId: SpectrumSkinId,
    screenRect: Rect,
    dimmingPercent: Int,
    modifier: Modifier = Modifier,
    system: SpectrumSystem? = null,
    refreshKey: Int = 0,
) {
    if (skinId == SpectrumSkinId.NONE) return
    val context = LocalContext.current
    val dimAlpha = 1f - (dimmingPercent.coerceIn(30, 100) / 100f)
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current

    val resolvedSystem = system
        ?: skinId.system
        ?: lastCustomBezelSystem
        ?: SpectrumPrefs.skinStates.entries.firstOrNull {
            it.value.equals(BezelRepository.CUSTOM_BEZEL_KEY, ignoreCase = true)
        }?.key
        ?: SpectrumSystem.ZX_SPECTRUM

    BoxWithConstraints(modifier = modifier) {
        val wPx = with(density) { maxWidth.toPx() }.toInt().coerceAtLeast(1)
        val hPx = with(density) { maxHeight.toPx() }.toInt().coerceAtLeast(1)
        val isLandscape = wPx > hPx

        val loadedSkinAsset by produceState<Skin3DBitmapAndCutout?>(
            initialValue = null,
            skinId, resolvedSystem, isLandscape, refreshKey, wPx, hPx,
        ) {
            value = withContext(Dispatchers.IO) {
                when {
                    skinId == SpectrumSkinId.CUSTOM_BEZEL -> runCatching {
                        BezelRepository.loadCachedBitmapAndCutout(context, resolvedSystem, isLandscape)
                            ?.let { (bmp, cut) -> Skin3DBitmapAndCutout(bmp.asImageBitmap(), cut) }
                    }.getOrNull()
                    skinId.isStudioBezel -> loadBundledStudioBezelBitmap(
                        context = context,
                        skinId = skinId,
                        resolvedSystem = resolvedSystem,
                        isLandscape = isLandscape,
                    )
                    else -> Skin3DRepository.load3DSkinBitmap(
                        context = context,
                        system = resolvedSystem,
                        skinId = skinId,
                        isLandscape = isLandscape,
                        maxW = wPx,
                        maxH = hPx,
                    )
                }
            }
        }

        val effectiveSkinId = if (skinId == SpectrumSkinId.CUSTOM_BEZEL && loadedSkinAsset == null) {
            SpectrumSkinId.studioHardwareBezelFor(resolvedSystem)
        } else {
            skinId
        }

        val loadedAsset = loadedSkinAsset
        if (loadedAsset != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val holePath = Path().apply {
                    addRect(screenRect)
                }
                clipPath(holePath, clipOp = ClipOp.Difference) {
                    draw9SliceCutoutImage(
                        image = loadedAsset.bitmap,
                        cutout = loadedAsset.cutout,
                        screenRect = screenRect,
                        wPx = wPx,
                        hPx = hPx,
                    )
                    if (dimAlpha > 0.01f) {
                        drawRect(Color.Black.copy(alpha = dimAlpha * 0.72f))
                    }
                }
            }
        } else {
            val palette = remember(effectiveSkinId) { resolvePalette(effectiveSkinId) }
            val srLeft = screenRect.left.toInt()
            val srTop = screenRect.top.toInt()
            val srRight = screenRect.right.toInt()
            val srBottom = screenRect.bottom.toInt()
            val cachedBitmap by produceState<ImageBitmap?>(
                initialValue = null,
                effectiveSkinId, wPx, hPx, srLeft, srTop, srRight, srBottom,
            ) {
                delay(48L)
                val rendered = withContext(Dispatchers.Default) {
                    val bmp = ImageBitmap(wPx, hPx, ImageBitmapConfig.Argb8888)
                    val canvas = ComposeCanvas(bmp)
                    val drawScope = CanvasDrawScope()
                    drawScope.draw(
                        density = density,
                        layoutDirection = layoutDirection,
                        canvas = canvas,
                        size = Size(wPx.toFloat(), hPx.toFloat()),
                    ) {
                        if (effectiveSkinId.isStudioBezel) {
                            drawStudioBezel(effectiveSkinId, palette, screenRect)
                        } else {
                            drawHardwareShell(palette, screenRect)
                        }
                    }
                    bmp.prepareToDraw()
                    bmp
                }
                value = rendered
            }

            cachedBitmap?.let { bmp ->
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawImage(bmp)
                    if (dimAlpha > 0.01f) {
                        val hole = Path().apply {
                            addRect(Rect(0f, 0f, size.width, size.height))
                            addRect(screenRect)
                        }
                        clipPath(hole, clipOp = ClipOp.Intersect) {
                            drawRect(Color.Black.copy(alpha = dimAlpha * 0.72f))
                        }
                    }
                }
            }
        }
    }
}

