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

internal object Skin3DRepository {
    private val STYLES = listOf(
        "classic_3d",
        "pearl_white_3d",
        "cobalt_matte_3d",
        "obsidian_3d",
        "atomic_smoke_3d",
    )

    private val skinCache = object : LruCache<String, ImageBitmap>(18 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap): Int =
            (value.width * value.height * 4).coerceAtLeast(1)
    }

    @Volatile
    private var manifestPaths: Map<String, String>? = null

    private fun getManifestPaths(context: Context): Map<String, String> {
        manifestPaths?.let { return it }
        synchronized(this) {
            manifestPaths?.let { return it }
            val parsed = runCatching {
                val raw = context.assets.open("skins3d/skins3d_manifest.json").bufferedReader().use { it.readText() }
                val root = JSONObject(raw)
                val arr = root.optJSONArray("skins") ?: return@runCatching emptyMap()
                val map = HashMap<String, String>(arr.length())
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val plat = obj.optString("platform").trim().lowercase()
                    val style = obj.optString("style").trim().lowercase()
                    val assetFile = obj.optString("assetFile").trim()
                    if (plat.isNotEmpty() && style.isNotEmpty() && assetFile.isNotEmpty()) {
                        map["${plat}__${style}"] = "skins3d/$assetFile"
                    }
                }
                map.toMap()
            }.getOrDefault(emptyMap())
            manifestPaths = parsed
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

    fun loadPortrait3DSkinBitmap(
        context: Context,
        system: SpectrumSystem,
        skinId: SpectrumSkinId,
        maxW: Int,
        maxH: Int,
    ): ImageBitmap? {
        if (skinId == SpectrumSkinId.NONE || skinId.isStudioBezel || skinId == SpectrumSkinId.CUSTOM_BEZEL) return null
        val platKey = (skinId.system ?: system).name.lowercase()
        val styleKey = resolveStyleKey(skinId)
        val cacheKey = "${platKey}_${styleKey}_${maxW.coerceAtLeast(64)}x${maxH.coerceAtLeast(64)}"
        skinCache.get(cacheKey)?.let { return it }

        val manifest = getManifestPaths(context)
        val candidates = listOfNotNull(
            manifest["${platKey}__${styleKey}"],
            "skins3d/${platKey}/${styleKey}.webp",
        ).distinct()

        for (rel in candidates) {
            val bmp = runCatching {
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
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.asImageBitmap()
                }
            }.getOrNull()
            if (bmp != null) {
                skinCache.put(cacheKey, bmp)
                return bmp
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
): ImageBitmap? {
    val candidates = skinId.studioBezelAssetCandidates(resolvedSystem, isLandscape)
    for (assetRel in candidates) {
        studioBezelBitmapCache.get(assetRel)?.let { return it }
        val decoded = runCatching {
            context.assets.open(assetRel).use { stream ->
                BitmapFactory.decodeStream(stream)?.asImageBitmap()
            }
        }.getOrNull()
        if (decoded != null) {
            studioBezelBitmapCache.put(assetRel, decoded)
            return decoded
        }
    }
    return null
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

        val customBezelBitmap by produceState<ImageBitmap?>(
            initialValue = null,
            skinId, resolvedSystem, isLandscape, refreshKey, wPx, hPx,
        ) {
            value = withContext(Dispatchers.IO) {
                when {
                    skinId == SpectrumSkinId.CUSTOM_BEZEL -> runCatching {
                        BezelRepository.loadCachedBitmapAndCutout(context, resolvedSystem, isLandscape)?.first?.asImageBitmap()
                    }.getOrNull()
                    skinId.isStudioBezel -> loadBundledStudioBezelBitmap(
                        context = context,
                        skinId = skinId,
                        resolvedSystem = resolvedSystem,
                        isLandscape = isLandscape,
                    )
                    !isLandscape -> Skin3DRepository.loadPortrait3DSkinBitmap(
                        context = context,
                        system = resolvedSystem,
                        skinId = skinId,
                        maxW = wPx,
                        maxH = hPx,
                    )
                    else -> null
                }
            }
        }

        val effectiveSkinId = if (skinId == SpectrumSkinId.CUSTOM_BEZEL && customBezelBitmap == null) {
            SpectrumSkinId.studioHardwareBezelFor(resolvedSystem)
        } else {
            skinId
        }

        val loadedSkinBmp = customBezelBitmap
        if (loadedSkinBmp != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val holePath = Path().apply {
                    addRect(screenRect)
                }
                clipPath(holePath, clipOp = ClipOp.Difference) {
                    drawImage(
                        image = loadedSkinBmp,
                        dstOffset = IntOffset.Zero,
                        dstSize = IntSize(wPx, hPx),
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

