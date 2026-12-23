package com.stormspectrum.emulator.ui.romdetails

import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Icon
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.RaAchievementBadge
import com.stormspectrum.emulator.data.RaGameSession
import com.stormspectrum.emulator.data.RetroAchievementsClient
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.ui.common.StormDsSwitchPreferenceCard
import com.stormspectrum.emulator.ui.common.StormHintTrigger
import com.stormspectrum.emulator.ui.ra.AchievementDetailOverlay
import com.stormspectrum.emulator.ui.ra.WatermelonAchievementList
import com.stormspectrum.emulator.ui.theme.Manrope
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonColors
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon
import kotlinx.coroutines.launch
import org.json.JSONArray

@Composable
fun RomRetroAchievementsTab(
    isLoggedIn: Boolean,
    isLoading: Boolean,
    session: RaGameSession?,
    onOpenLogin: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = watermelon
    val context = LocalContext.current
    var selectedAchievement by remember { mutableStateOf<RaAchievementBadge?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        when {
            !isLoggedIn -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(colors.greenDim)
                            .border(1.dp, colors.green.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = colors.green, modifier = Modifier.size(32.dp))
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.ra_not_logged_in),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.ra_connect_prompt),
                        color = colors.text2,
                        fontFamily = Manrope,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(18.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.green)
                            .clickable(onClick = onOpenLogin)
                            .padding(horizontal = 24.dp, vertical = 12.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.ra_sign_in),
                            color = colors.onAccent,
                            fontFamily = SpaceGrotesk,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
            isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = colors.green)
                }
            }
            session == null || session.achievements.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(Icons.Filled.SportsEsports, contentDescription = null, tint = colors.text3, modifier = Modifier.size(44.dp))
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.rom_ra_no_set),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.surface2)
                            .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                            .clickable(onClick = onRetry)
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.refresh),
                            color = colors.text,
                            fontFamily = SpaceGrotesk,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
            else -> {
                WatermelonAchievementList(
                    session = session,
                    raHardcoreActive = SpectrumPrefs.isRaHardcore(),
                    onAchievementSelected = { selectedAchievement = it },
                    onOpenWeb = if (session.webUrl.isNotBlank()) {
                        {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(session.webUrl))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                )
                            }
                        }
                    } else null,
                )
            }
        }

        selectedAchievement?.let { badge ->
            AchievementDetailOverlay(
                achievement = badge,
                onClose = { selectedAchievement = null },
            )
        }
    }
}

@Composable
fun RomOfflineAchievementsTab(
    isRaLoggedIn: Boolean,
    hasCachedAchievements: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = watermelon
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var offlineSoftcore by remember { mutableStateOf(SpectrumPrefs.isRaOfflineSoftcore()) }
    var queueCount by remember { mutableIntStateOf(SpectrumPrefs.getRaPendingQueueCount()) }
    var queueRaw by remember { mutableStateOf(SpectrumPrefs.getRaPendingQueueJson()) }
    var syncing by remember { mutableStateOf(false) }

    val queueEntries = remember(queueRaw) {
        val arr = runCatching { JSONArray(queueRaw) }.getOrDefault(JSONArray())
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                add(
                    Triple(
                        obj.optString("kind", "achievement"),
                        obj.optInt("id", 0),
                        obj.optBoolean("hardcore", false),
                    ),
                )
            }
        }
    }
    val softcoreQueuedCount = queueEntries.count { !it.third }
    val hardcoreQueuedCount = queueEntries.count { it.third }

    val statusText = when {
        !isRaLoggedIn -> stringResource(R.string.offline_ach_status_not_logged_in)
        !hasCachedAchievements -> stringResource(R.string.offline_ach_status_no_cache)
        else -> stringResource(R.string.offline_ach_status_enabled)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(colors.surface2)
                .border(1.dp, colors.line, RoundedCornerShape(14.dp))
                .padding(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(colors.greenDim)
                        .border(1.dp, colors.green.copy(alpha = 0.45f), RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.CloudOff, contentDescription = null, tint = colors.green, modifier = Modifier.size(20.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.rom_offline_queue_title),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = statusText,
                        color = colors.text2,
                        fontFamily = Manrope,
                        fontSize = 12.sp,
                    )
                }
                StormHintTrigger(
                    title = stringResource(R.string.ra_offline_softcore),
                    message = stringResource(R.string.ra_offline_casual_sub),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OfflineQueueModeCard(
                title = stringResource(R.string.ra_mode_softcore),
                badge = stringResource(R.string.ra_softcore_badge),
                count = softcoreQueuedCount,
                accentColor = Color(0xFF38BDF8),
                borderColor = Color(0xFF0284C7),
                modifier = Modifier.weight(1f),
            )
            OfflineQueueModeCard(
                title = stringResource(R.string.ra_mode_hardcore),
                badge = stringResource(R.string.ra_mode_hardcore).uppercase(),
                count = hardcoreQueuedCount,
                accentColor = Color(0xFFFBBF24),
                borderColor = Color(0xFFD97706),
                modifier = Modifier.weight(1f),
            )
        }

        StormDsSwitchPreferenceCard(
            title = stringResource(R.string.ra_offline_softcore),
            summary = if (queueCount == 0) {
                stringResource(R.string.rom_offline_queue_empty)
            } else {
                stringResource(R.string.rom_offline_queue_count, queueCount)
            },
            checked = offlineSoftcore,
            onCheckedChange = {
                offlineSoftcore = it
                SpectrumPrefs.setRaOfflineSoftcore(it)
            },
            horizontalPadding = 0.dp,
        )

        if (queueEntries.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                queueEntries.forEachIndexed { idx, (kind, id, hc) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.surface2)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val kindLabel = if (kind.equals("leaderboard", ignoreCase = true)) {
                            stringResource(R.string.ra_kind_leaderboard)
                        } else {
                            stringResource(R.string.ra_kind_achievement)
                        }
                        Text(
                            text = "${idx + 1}. $kindLabel #$id",
                            color = colors.text,
                            fontFamily = WatermelonMono,
                            fontSize = 11.5.sp,
                        )
                        Text(
                            text = stringResource(if (hc) R.string.ra_mode_hardcore else R.string.ra_softcore_badge),
                            color = if (hc) WatermelonColors.gold else colors.green,
                            fontFamily = WatermelonMono,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        if (syncing) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xFFFF0055),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFFFF0055), Color(0xFFBE123C))))
                .clickable(enabled = !syncing) {
                    scope.launch {
                        syncing = true
                        val flushed = RetroAchievementsClient.syncPendingSubmissions()
                        queueCount = SpectrumPrefs.getRaPendingQueueCount()
                        queueRaw = SpectrumPrefs.getRaPendingQueueJson()
                        syncing = false
                        val msg = if (flushed > 0) {
                            context.getString(R.string.rom_offline_sync_done, flushed)
                        } else {
                            context.getString(R.string.rom_offline_sync_none)
                        }
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                }
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (syncing) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = if (syncing) "..." else stringResource(R.string.rom_offline_sync_now),
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp,
                    color = Color.White,
                )
            }
        }
    }
}

@Composable
private fun OfflineQueueModeCard(
    title: String,
    badge: String,
    count: Int,
    accentColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = watermelon
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surface)
            .border(1.dp, borderColor.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .padding(12.dp),
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(accentColor),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = title,
                    fontFamily = SpaceGrotesk,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = count.toString(),
                fontFamily = WatermelonMono,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = colors.text,
            )
            Text(
                text = badge,
                fontFamily = WatermelonMono,
                fontSize = 8.5.sp,
                color = colors.text3,
            )
        }
    }
}
