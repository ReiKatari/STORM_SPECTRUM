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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TextFieldDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.RaAchievementBadge
import com.stormspectrum.emulator.data.RaConnectionDiagnostics
import com.stormspectrum.emulator.data.RaGameSession
import com.stormspectrum.emulator.data.RaLeaderboard
import com.stormspectrum.emulator.data.RetroAchievementsClient
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.ui.common.StormModalDialog
import com.stormspectrum.emulator.ui.common.WatermelonCard
import com.stormspectrum.emulator.ui.common.WatermelonRowSeparator
import com.stormspectrum.emulator.ui.common.WatermelonSectionLabel
import com.stormspectrum.emulator.ui.common.WatermelonSwitch
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon
import kotlinx.coroutines.launch

data class RaMeasuredProgress(
    val value: Long,
    val target: Long,
    val formatted: String = "",
)

data class RaUnlockToastData(
    val achievement: RaAchievementBadge,
    val hardcore: Boolean,
    val key: Long = System.currentTimeMillis(),
)

data class RaActiveLeaderboardData(
    val leaderboard: RaLeaderboard,
    val valueFormatted: String,
    val startedAtMs: Long = System.currentTimeMillis(),
)

@Composable
fun RetroAchievementsAccountDialog(
    onDismiss: () -> Unit,
    onLoginChanged: () -> Unit = {},
) {
    val colors = watermelon
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var loggedIn by remember { mutableStateOf(RetroAchievementsClient.isLoggedIn()) }
    var username by remember { mutableStateOf(SpectrumPrefs.getRaUsername()) }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf("") }
    var diag by remember { mutableStateOf<RaConnectionDiagnostics?>(null) }

    var raEnabled by remember { mutableStateOf(SpectrumPrefs.isRaEnabled()) }
    var raHardcore by remember { mutableStateOf(SpectrumPrefs.isRaHardcore()) }
    var raRichPresence by remember { mutableStateOf(SpectrumPrefs.isRaRichPresence()) }
    var raNotifications by remember { mutableStateOf(SpectrumPrefs.isRaNotifications()) }
    var raUnofficial by remember { mutableStateOf(SpectrumPrefs.isRaUnofficial()) }
    var raLeaderboardPopups by remember { mutableStateOf(SpectrumPrefs.isLeaderboardPopupsEnabled()) }

    StormModalDialog(onDismissRequest = onDismiss, showBottomBackButton = true, maxWidth = 540.dp) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = colors.surface,
            elevation = 20.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, colors.line, RoundedCornerShape(20.dp)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 680.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.amber.copy(alpha = 0.16f))
                                .border(1.dp, colors.amber.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                        ) {
                            Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = colors.amber, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(stringResource(R.string.ra_account_title), color = colors.text, fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text(
                                text = if (loggedIn) SpectrumPrefs.getRaUsername() else stringResource(R.string.ra_not_connected),
                                color = if (loggedIn) colors.green else colors.text2,
                                fontFamily = WatermelonMono,
                                fontSize = 11.sp,
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.close), tint = colors.text2)
                    }
                }

                if (!loggedIn) {
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text(stringResource(R.string.ra_username)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = TextFieldDefaults.outlinedTextFieldColors(
                            textColor = colors.text,
                            focusedBorderColor = colors.green,
                            unfocusedBorderColor = colors.line,
                        ),
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(stringResource(R.string.ra_password)) },
                        singleLine = true,
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = null,
                                    tint = colors.text2,
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = TextFieldDefaults.outlinedTextFieldColors(
                            textColor = colors.text,
                            focusedBorderColor = colors.green,
                            unfocusedBorderColor = colors.line,
                        ),
                    )
                    if (errorMsg.isNotBlank()) {
                        Text(errorMsg, color = colors.red, fontSize = 11.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.green)
                                .clickable(enabled = !loading && username.isNotBlank() && password.isNotBlank()) {
                                    loading = true
                                    errorMsg = ""
                                    scope.launch {
                                        val res = RetroAchievementsClient.login(username.trim(), password)
                                        loading = false
                                        if (res.success) {
                                            loggedIn = true
                                            onLoginChanged()
                                        } else {
                                            errorMsg = res.error.ifBlank { context.getString(R.string.ra_login_failed) }
                                        }
                                    }
                                }
                                .padding(vertical = 11.dp),
                        ) {
                            if (loading) {
                                CircularProgressIndicator(color = colors.onAccent, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Text(stringResource(R.string.ra_sign_in), color = colors.onAccent, fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.surface2)
                                .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                                .clickable {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://retroachievements.org/createaccount.php")))
                                }
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = colors.text2, modifier = Modifier.size(16.dp))
                        }
                    }
                } else {
                    WatermelonCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                        ) {
                            Column {
                                Text(SpectrumPrefs.getRaUsername(), color = colors.text, fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text(
                                    text = "${SpectrumPrefs.getRaPoints()} HC / ${SpectrumPrefs.getRaSoftcorePoints()} SC",
                                    color = colors.amber,
                                    fontFamily = WatermelonMono,
                                    fontSize = 11.sp,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.red.copy(alpha = 0.14f))
                                    .border(1.dp, colors.red.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                    .clickable {
                                        SpectrumPrefs.clearRaAccount()
                                        SpectrumPrefs.clearRaPendingQueue()
                                        loggedIn = false
                                        onLoginChanged()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                            ) {
                                Text(stringResource(R.string.ra_sign_out), color = colors.red, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                WatermelonSectionLabel(stringResource(R.string.ra_options_section))
                WatermelonCard {
                    RaSwitchLine(stringResource(R.string.ra_opt_enabled), raEnabled) {
                        raEnabled = it
                        SpectrumPrefs.setRaEnabled(it)
                    }
                    WatermelonRowSeparator()
                    RaSwitchLine(stringResource(R.string.ra_opt_hardcore), raHardcore) {
                        raHardcore = it
                        SpectrumPrefs.setRaHardcore(it)
                    }
                    WatermelonRowSeparator()
                    RaSwitchLine(stringResource(R.string.ra_opt_rich_presence), raRichPresence) {
                        raRichPresence = it
                        SpectrumPrefs.setRaRichPresence(it)
                    }
                    WatermelonRowSeparator()
                    RaSwitchLine(stringResource(R.string.ra_opt_notifications), raNotifications) {
                        raNotifications = it
                        SpectrumPrefs.setRaNotifications(it)
                    }
                    WatermelonRowSeparator()
                    RaSwitchLine(stringResource(R.string.ra_opt_unofficial), raUnofficial) {
                        raUnofficial = it
                        SpectrumPrefs.setRaUnofficial(it)
                    }
                    WatermelonRowSeparator()
                    RaSwitchLine(stringResource(R.string.ra_opt_leaderboards), raLeaderboardPopups) {
                        raLeaderboardPopups = it
                        SpectrumPrefs.setLeaderboardPopupsEnabled(it)
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                        .clickable {
                            scope.launch {
                                diag = RetroAchievementsClient.testConnection()
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.NetworkCheck, contentDescription = null, tint = colors.green, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = diag?.let { "${it.message} (${it.latencyMs} ms)" } ?: stringResource(R.string.ra_test_connection),
                            color = colors.text,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    Icon(Icons.Filled.Refresh, contentDescription = null, tint = colors.text2, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
fun GameAchievementsDialog(
    session: RaGameSession?,
    romTitle: String,
    hardcore: Boolean,
    loading: Boolean,
    error: String = "",
    onRefresh: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current
    var filterTab by remember { mutableIntStateOf(0) } // 0=All, 1=Unlocked, 2=Locked, 3=Leaderboards

    StormModalDialog(onDismissRequest = onDismiss, showBottomBackButton = true, maxWidth = 560.dp) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = colors.surface,
            elevation = 20.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 680.dp)
                .border(1.dp, colors.line, RoundedCornerShape(20.dp)),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = session?.gameTitle?.ifBlank { romTitle } ?: romTitle,
                            color = colors.text,
                            fontFamily = SpaceGrotesk,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (session != null) {
                                "${session.unlockedCount}/${session.totalCount} (${session.completionPercent}%) - ${if (hardcore) "HARDCORE" else "SOFTCORE"}"
                            } else {
                                stringResource(R.string.ra_no_achievements_for_rom)
                            },
                            color = if (hardcore) colors.amber else colors.green,
                            fontFamily = WatermelonMono,
                            fontSize = 11.sp,
                        )
                    }
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, tint = colors.text2)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.close), tint = colors.text2)
                    }
                }

                if (loading) {
                    LinearProgressIndicator(color = colors.green, modifier = Modifier.fillMaxWidth())
                } else if (error.isNotBlank()) {
                    Text(error, color = colors.red, fontSize = 12.sp)
                } else if (session != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            0 to stringResource(R.string.ra_tab_all),
                            1 to stringResource(R.string.ra_tab_unlocked),
                            2 to stringResource(R.string.ra_tab_locked),
                            3 to stringResource(R.string.ra_tab_leaderboards),
                        ).forEach { (id, label) ->
                            val active = filterTab == id
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (active) colors.green else colors.surface2)
                                    .clickable { filterTab = id }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                Text(label, color = if (active) colors.onAccent else colors.text2, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    if (filterTab == 3) {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.heightIn(max = 420.dp)) {
                            items(session.leaderboards) { lb ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.surface2)
                                        .padding(10.dp),
                                ) {
                                    Icon(Icons.Filled.Leaderboard, contentDescription = null, tint = colors.amber, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(lb.title, color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                        Text(lb.description, color = colors.text2, fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                    } else {
                        val itemsList = remember(session, filterTab) {
                            when (filterTab) {
                                1 -> session.achievements.filter { it.unlocked || it.unlockedHardcore }
                                2 -> session.achievements.filter { !it.unlocked && !it.unlockedHardcore }
                                else -> session.achievements
                            }
                        }
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.heightIn(max = 420.dp)) {
                            items(itemsList, key = { it.id }) { badge ->
                                val unlocked = badge.unlocked || badge.unlockedHardcore
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (unlocked) colors.greenDim else colors.surface2)
                                        .border(1.dp, if (unlocked) colors.green.copy(alpha = 0.5f) else colors.line, RoundedCornerShape(10.dp))
                                        .padding(10.dp),
                                ) {
                                    if (badge.badgeUrl.isNotBlank()) {
                                        AsyncImage(
                                            model = ImageRequest.Builder(context).data(badge.badgeUrl).crossfade(true).build(),
                                            contentDescription = badge.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.size(38.dp).clip(RoundedCornerShape(8.dp)),
                                        )
                                        Spacer(Modifier.width(10.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(badge.title, color = colors.text, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        Text(badge.description, color = colors.text2, fontSize = 10.sp)
                                    }
                                    Text("${badge.points}p", color = colors.amber, fontFamily = WatermelonMono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RaUnlockToastCard(
    data: RaUnlockToastData,
    modifier: Modifier = Modifier,
) {
    val colors = watermelon
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .widthIn(max = 360.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xEE10131C))
            .border(1.5.dp, if (data.hardcore) colors.amber else colors.green, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
    ) {
        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = if (data.hardcore) colors.amber else colors.green, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(data.achievement.title, color = Color.White, fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
            Text(data.achievement.description, color = Color.White.copy(alpha = 0.78f), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        Text("+${data.achievement.points}", color = colors.amber, fontFamily = WatermelonMono, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}

@Composable
fun RaStartupSessionBanner(
    session: RaGameSession,
    hardcore: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = watermelon
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xE00C1018))
            .border(1.dp, if (hardcore) colors.amber else colors.green, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 7.dp),
    ) {
        Icon(Icons.Filled.Shield, contentDescription = null, tint = if (hardcore) colors.amber else colors.green, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            text = "${session.unlockedCount}/${session.totalCount} (${if (hardcore) "Hardcore" else "Softcore"})",
            color = Color.White,
            fontFamily = WatermelonMono,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
fun RaMeasuredPill(
    progress: RaMeasuredProgress,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xCC0D111A))
            .border(1.dp, Color(0xFF38BDF8), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Icon(Icons.Filled.Bolt, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(5.dp))
        Text(
            text = progress.formatted.ifBlank { "${progress.value}/${progress.target}" },
            color = Color.White,
            fontFamily = WatermelonMono,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
fun RaChallengeOverlayStrip(
    badges: List<RaAchievementBadge>,
    modifier: Modifier = Modifier,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = modifier) {
        badges.take(4).forEach { badge ->
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color(0xDD10131C))
                    .border(1.5.dp, Color(0xFFFACC15), CircleShape),
            ) {
                Icon(Icons.Filled.EmojiEvents, contentDescription = badge.title, tint = Color(0xFFFACC15), modifier = Modifier.size(15.dp))
            }
        }
    }
}

@Composable
fun RaLeaderboardTrackerPill(
    data: RaActiveLeaderboardData,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xCC0D111A))
            .border(1.dp, Color(0xFFFACC15), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Icon(Icons.Filled.Leaderboard, contentDescription = null, tint = Color(0xFFFACC15), modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(5.dp))
        Text(
            text = "${data.leaderboard.title}: ${data.valueFormatted}",
            color = Color.White,
            fontFamily = WatermelonMono,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
fun RaSwitchToHardcoreConfirmDialog(
    onConfirmResetToHardcore: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    StormModalDialog(onDismissRequest = onDismiss, showBottomBackButton = false, maxWidth = 420.dp) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.surface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, colors.amber.copy(alpha = 0.6f), RoundedCornerShape(18.dp)),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = colors.amber, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.ra_hardcore_switch_title), color = colors.text, fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
                Text(stringResource(R.string.ra_hardcore_switch_msg), color = colors.text2, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.surface2)
                            .clickable(onClick = onDismiss)
                            .padding(vertical = 10.dp),
                    ) {
                        Text(stringResource(R.string.cancel), color = colors.text2, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.amber)
                            .clickable(onClick = onConfirmResetToHardcore)
                            .padding(vertical = 10.dp),
                    ) {
                        Text(stringResource(R.string.ra_hardcore_confirm_btn), color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun RaSwitchLine(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Text(title, color = watermelon.text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        WatermelonSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
