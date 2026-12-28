package com.stormspectrum.emulator.ui.emulator

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.data.RaGameSession
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.ui.common.stormHorizontalSafePadding
import com.stormspectrum.emulator.ui.common.stormTopSystemBarPadding
import com.stormspectrum.emulator.ui.common.stormBottomSystemBarPadding
import com.stormspectrum.emulator.ui.ra.RaActiveLeaderboardData
import com.stormspectrum.emulator.ui.ra.RaChallengeOverlayStrip
import com.stormspectrum.emulator.ui.ra.RaLeaderboardTrackerPill
import com.stormspectrum.emulator.ui.ra.RaStartupSessionBanner
import com.stormspectrum.emulator.ui.ra.RaUnlockToastCard
import com.stormspectrum.emulator.ui.ra.RaUnlockToastData
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import java.util.Locale

/**
 * Floating HUD banners, optional corner FPS counter (OFF by default!), RetroAchievements
 * startup/unlock banners, and Top-Center transient toast pill (strictly Alignment.TopCenter +
 * stormTopSystemBarPadding(), NEVER bottom-center and completely independent of DockBar!).
 */
@Composable
internal fun BoxScope.EmulatorFpsAndBanners(
    showFpsCounter: Boolean,
    fpsPosition: Int,
    currentFps: Int,
    frameTimeMs: Float,
    isPaused: Boolean,
    toastMessage: String?,
    raSession: RaGameSession?,
    showStartupRaBanner: Boolean,
    raUnlockToast: RaUnlockToastData?,
    raPrimedIds: Set<Int>,
    raActiveLb: RaActiveLeaderboardData?,
) {
    // 1. Optional corner FPS counter (OFF by default; never inside DockBar)
    if (showFpsCounter) {
        val align = when (fpsPosition) {
            1 -> Alignment.TopEnd
            2 -> Alignment.BottomStart
            3 -> Alignment.BottomEnd
            else -> Alignment.TopStart
        }
        val fpsCol = when {
            currentFps >= 46 -> Color(0xFF4ADE80)
            currentFps >= 30 -> Color(0xFFFACC15)
            else -> Color(0xFFF87171)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier
                .align(align)
                .let { if (fpsPosition in 2..3) it.stormBottomSystemBarPadding() else it.stormTopSystemBarPadding() }
                .stormHorizontalSafePadding()
                .padding(10.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xCC080C16))
                .border(0.8.dp, fpsCol.copy(alpha = 0.52f), RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(fpsCol),
            )
            Text(
                text = String.format(Locale.US, "%d FPS  %.1fms", currentFps, frameTimeMs),
                color = Color.White,
                fontFamily = WatermelonMono,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }

    // 2. RetroAchievements startup & unlock banners (strictly TopCenter + stormTopSystemBarPadding)
    raSession?.let { sess ->
        AnimatedVisibility(
            visible = showStartupRaBanner,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .stormTopSystemBarPadding()
                .stormHorizontalSafePadding()
                .padding(top = 14.dp),
        ) {
            RaStartupSessionBanner(sess, SpectrumPrefs.isRaHardcore())
        }
    }

    raUnlockToast?.let { toast ->
        RaUnlockToastCard(
            toast = toast,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .stormTopSystemBarPadding()
                .stormHorizontalSafePadding()
                .padding(top = 14.dp),
        )
    }

    raSession?.let { sess ->
        val primedList = sess.achievements.filter { raPrimedIds.contains(it.id) }
        if (primedList.isNotEmpty() && !isPaused) {
            RaChallengeOverlayStrip(
                primed = primedList,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .stormHorizontalSafePadding()
                    .padding(start = 12.dp, bottom = 14.dp),
            )
        }
    }

    raActiveLb?.let { lbData ->
        if (!isPaused) {
            RaLeaderboardTrackerPill(
                lb = lbData,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .stormHorizontalSafePadding()
                    .padding(end = 12.dp, bottom = 14.dp),
            )
        }
    }

    // 3. Top-Center transient toast pill (Save/Load/FF/Speed/Left-Handed/Screenshot feedback)
    AnimatedVisibility(
        visible = !toastMessage.isNullOrBlank(),
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .stormBottomSystemBarPadding()
            .stormHorizontalSafePadding()
            .padding(bottom = 22.dp, start = 16.dp, end = 16.dp),
    ) {
        if (!toastMessage.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(Color(0xEB1D5FD6), Color(0xEB2563EB))))
                    .border(1.5.dp, Color(0xCC60A5FA), RoundedCornerShape(14.dp))
                    .padding(horizontal = 18.dp, vertical = 9.dp),
            ) {
                Text(
                    text = toastMessage,
                    color = Color.White,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
