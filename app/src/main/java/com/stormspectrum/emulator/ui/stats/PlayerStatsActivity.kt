package com.stormspectrum.emulator.ui.stats

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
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
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.BoxArtRepository
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.ui.common.ProvideStormTvMode
import com.stormspectrum.emulator.ui.common.StormBottomBackBar
import com.stormspectrum.emulator.ui.common.StormTvInputDispatcher
import com.stormspectrum.emulator.ui.common.isSoftwareKeyboardVisible
import com.stormspectrum.emulator.ui.common.stormHorizontalSafePadding
import com.stormspectrum.emulator.ui.common.stormTopSystemBarPadding
import com.stormspectrum.emulator.ui.library.PlayerStatsBodyContent
import com.stormspectrum.emulator.ui.theme.AppOrientationManager
import com.stormspectrum.emulator.ui.theme.AppThemeManager
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.StormWatermelonTheme
import com.stormspectrum.emulator.ui.theme.watermelon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PlayerStatsActivity : AppCompatActivity() {
    private var activeFocusManager: FocusManager? = null

    private val tvInputDispatcher = StormTvInputDispatcher(
        focusManagerProvider = { activeFocusManager },
        imeVisibleProvider = { isSoftwareKeyboardVisible(window.decorView) },
        onBack = {
            finish()
            true
        },
    )

    companion object {
        fun createIntent(context: Context): Intent = Intent(context, PlayerStatsActivity::class.java)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SpectrumPrefs.init(this)
        AppThemeManager.init(this)
        if (AppOrientationManager.isLocked()) {
            AppOrientationManager.applyToActivity(this)
        }
        AppThemeManager.applyEdgeToEdgeTheme(this)
        AppThemeManager.applyImmersiveFullscreen(this)

        setContent {
            ProvideStormTvMode {
                StormWatermelonTheme {
                    val fm = LocalFocusManager.current
                    SideEffect { activeFocusManager = fm }
                    val colors = watermelon
                    val roms by SpectrumPrefs.cachedRomsFlow.collectAsState()
                    val boxArtMap = remember { mutableStateMapOf<String, String>() }

                    LaunchedEffect(roms) {
                        val loaded = withContext(Dispatchers.IO) {
                            val map = HashMap<String, String>()
                            for (rom in roms) {
                                val art = BoxArtRepository.getCachedBoxArt(this@PlayerStatsActivity, rom)
                                if (art != null) map[rom.uriString] = art.absolutePath
                            }
                            map
                        }
                        boxArtMap.clear()
                        boxArtMap.putAll(loaded)
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(colors.bg)
                            .stormTopSystemBarPadding()
                            .stormHorizontalSafePadding(),
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(colors.surface)
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.BarChart,
                                    contentDescription = null,
                                    tint = colors.green,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.menu_player_stats),
                                        color = colors.text,
                                        fontFamily = SpaceGrotesk,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = stringResource(R.string.library_count_fmt, roms.size),
                                        color = colors.text2,
                                        fontSize = 12.sp,
                                    )
                                }
                            }
                            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.line))

                            PlayerStatsBodyContent(
                                roms = roms,
                                boxArtMap = boxArtMap,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                            )

                            StormBottomBackBar(onBack = { finish() })
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        AppThemeManager.applyImmersiveFullscreen(this)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            AppThemeManager.applyImmersiveFullscreen(this)
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (isSoftwareKeyboardVisible(window.decorView)) return super.dispatchKeyEvent(event)
        return tvInputDispatcher.dispatchKeyEvent(event) { super.dispatchKeyEvent(it) }
    }

    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
        if (isSoftwareKeyboardVisible(window.decorView)) return super.dispatchGenericMotionEvent(event)
        return tvInputDispatcher.dispatchGenericMotionEvent(event) { super.dispatchGenericMotionEvent(it) }
    }
}
