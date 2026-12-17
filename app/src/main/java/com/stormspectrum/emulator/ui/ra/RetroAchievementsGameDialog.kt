package com.stormspectrum.emulator.ui.ra

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.data.RaAchievementBadge
import com.stormspectrum.emulator.data.RaGameSession
import com.stormspectrum.emulator.ui.common.StormDsDialogScaffold
import com.stormspectrum.emulator.ui.theme.DarkWatermelonColors
import com.stormspectrum.emulator.ui.theme.Manrope
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonColors
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon


@Composable
fun GameAchievementsDialog(
    gameTitleFallback: String,
    session: RaGameSession?,
    isLoading: Boolean = false,
    raHardcoreActive: Boolean = SpectrumPrefs.isRaHardcore(),
    richPresenceText: String = "",
    primedIds: Set<Int> = emptySet(),
    measuredMap: Map<Int, RaMeasuredProgress> = emptyMap(),
    onToggleHardcoreMode: ((Boolean) -> Unit)? = null,
    onOpenLogin: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current
    val isLoggedIn = SpectrumPrefs.getRaUsername().isNotBlank() && SpectrumPrefs.getRaToken().isNotBlank()

    var detailAchievement by remember { mutableStateOf<RaAchievementBadge?>(null) }
    var closeSelectedLeaderboard by remember { mutableStateOf<(() -> Unit)?>(null) }
    val handleBack: () -> Unit = {
        when {
            detailAchievement != null -> detailAchievement = null
            closeSelectedLeaderboard != null -> closeSelectedLeaderboard?.invoke()
            else -> onDismiss()
        }
    }

    StormDsDialogScaffold(
        onDismiss = handleBack,
        title = session?.gameTitle ?: gameTitleFallback,
        subtitle = if (richPresenceText.isNotBlank()) richPresenceText else "RetroAchievements",
        icon = Icons.Filled.EmojiEvents,
        iconTint = WatermelonColors.gold,
        maxWidth = 840.dp,
        maxHeightFraction = 0.85f,
        showBottomBackButton = true,
        headerAction = if (session != null) {
            {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (onToggleHardcoreMode != null) {
                        val modeColor = if (raHardcoreActive) WatermelonColors.gold else Color(0xFF38BDF8)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(modeColor.copy(alpha = 0.16f))
                                .border(1.dp, modeColor.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                .clickable { onToggleHardcoreMode(!raHardcoreActive) }
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = stringResource(if (raHardcoreActive) R.string.ra_mode_hardcore else R.string.ra_mode_casual),
                                color = modeColor,
                                fontFamily = WatermelonMono,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp,
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(session.webUrl)))
                            }
                        },
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = stringResource(R.string.ra_open_web),
                            tint = colors.green,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        } else null,
    ) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = colors.green)
                            Spacer(Modifier.height(10.dp))
                            Text(stringResource(R.string.ra_loading), color = colors.text, fontSize = 13.sp)
                        }
                    }
                }
                !isLoggedIn -> {
                    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.ra_not_connected),
                                color = colors.text,
                                fontFamily = SpaceGrotesk,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                            )
                            Text(
                                text = stringResource(R.string.ra_enable_sub),
                                color = colors.text2,
                                fontSize = 12.5.sp,
                                textAlign = TextAlign.Center,
                            )
                            if (onOpenLogin != null) {
                                val onAccent = if (colors.green.luminance() > 0.45f) Color(0xFF0B0F14) else Color.White
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.green)
                                        .clickable { onOpenLogin() }
                                        .padding(horizontal = 18.dp, vertical = 10.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.ra_sign_in),
                                        color = onAccent,
                                        fontFamily = SpaceGrotesk,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                    )
                                }
                            }
                        }
                    }
                }
                session == null -> {
                    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.ra_not_found_title),
                                color = colors.text,
                                fontFamily = SpaceGrotesk,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                            )
                            Text(
                                text = stringResource(R.string.ra_not_found_desc),
                                color = colors.text2,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
                else -> {
                    WatermelonAchievementList(
                        session = session,
                        modifier = Modifier.fillMaxSize(),
                        raHardcoreActive = raHardcoreActive,
                        primedIds = primedIds,
                        measuredMap = measuredMap,
                        onAchievementSelected = { detailAchievement = it },
                        onOpenWeb = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(session.webUrl)))
                            }
                        },
                        onBackHandlingChanged = { closeSelectedLeaderboard = it },
                    )
                }
            }

            detailAchievement?.let { ach ->
                AchievementDetailOverlay(
                    achievement = ach,
                    measured = measuredMap[ach.id],
                    onClose = { detailAchievement = null },
                )
            }
        }
    }
}

@Composable
fun WatermelonRaCard(
    modifier: Modifier = Modifier,
    iconUrl: String?,
    iconShape: Shape = RoundedCornerShape(10.dp),
    eyebrowIcon: ImageVector = Icons.Filled.EmojiEvents,
    eyebrow: String,
    title: String,
    subtitle: String = "",
    subtitleMaxLines: Int = 1,
    accent: Color = WatermelonColors.gold,
    isCompact: Boolean = false,
) {
    val colors = DarkWatermelonColors
    if (isCompact) {
        val compactShape = RoundedCornerShape(10.dp)
        Box(
            modifier = modifier
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .widthIn(max = 320.dp)
                .shadow(8.dp, compactShape)
                .clip(compactShape)
                .background(colors.surface2)
                .border(1.dp, accent.copy(alpha = 0.35f), compactShape),
        ) {
            Row(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (iconUrl.isNullOrBlank()) {
                    Box(
                        modifier = Modifier.size(30.dp).clip(iconShape).background(accent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(eyebrowIcon, null, tint = accent, modifier = Modifier.size(17.dp))
                    }
                } else {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(iconUrl)
                            .crossfade(false)
                            .build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(30.dp).clip(iconShape),
                    )
                }

                Text(
                    text = title,
                    color = colors.text,
                    fontFamily = SpaceGrotesk,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 8.dp, end = 4.dp),
                )
            }
        }
        return
    }
    val shape = RoundedCornerShape(15.dp)
    Box(
        modifier = modifier
            .padding(12.dp)
            .widthIn(max = 400.dp)
            .shadow(10.dp, shape)
            .clip(shape)
            .background(colors.surface2)
            .border(1.dp, accent.copy(alpha = 0.35f), shape),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (iconUrl.isNullOrBlank()) {
                Box(
                    modifier = Modifier.size(48.dp).clip(iconShape).background(accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(eyebrowIcon, null, tint = accent, modifier = Modifier.size(26.dp))
                }
            } else {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(iconUrl)
                        .crossfade(false)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(48.dp).clip(iconShape),
                )
            }

            Column(Modifier.padding(start = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(eyebrowIcon, null, tint = accent, modifier = Modifier.size(12.dp))
                    Text(
                        text = eyebrow,
                        color = accent,
                        fontFamily = WatermelonMono,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        modifier = Modifier.padding(start = 5.dp),
                    )
                }
                Text(
                    text = title,
                    color = colors.text,
                    fontFamily = SpaceGrotesk,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        color = colors.text2,
                        fontFamily = Manrope,
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp,
                        maxLines = subtitleMaxLines,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

