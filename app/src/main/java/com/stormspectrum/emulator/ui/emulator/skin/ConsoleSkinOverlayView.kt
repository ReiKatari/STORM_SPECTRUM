package com.stormspectrum.emulator.ui.emulator.skin

import android.content.Context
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

        val customBezelBitmap = remember(skinId, resolvedSystem, isLandscape, refreshKey) {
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
                else -> null
            }
        }

        val effectiveSkinId = if (skinId == SpectrumSkinId.CUSTOM_BEZEL && customBezelBitmap == null) {
            SpectrumSkinId.studioHardwareBezelFor(resolvedSystem)
        } else {
            skinId
        }

        if (customBezelBitmap != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val holePath = Path().apply {
                    addRect(screenRect)
                }
                clipPath(holePath, clipOp = ClipOp.Difference) {
                    drawImage(
                        image = customBezelBitmap,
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

