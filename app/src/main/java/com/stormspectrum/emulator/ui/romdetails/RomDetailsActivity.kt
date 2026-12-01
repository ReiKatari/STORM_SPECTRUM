package com.stormspectrum.emulator.ui.romdetails

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TextFieldDefaults
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.BoxArtRepository
import com.stormspectrum.emulator.data.RaGameSession
import com.stormspectrum.emulator.data.RetroAchievementsClient
import com.stormspectrum.emulator.data.RomRepository
import com.stormspectrum.emulator.data.RomSaveFileManager
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.RomEntry
import com.stormspectrum.emulator.ui.common.StormModalDialog
import com.stormspectrum.emulator.ui.emulator.EmulatorActivity
import com.stormspectrum.emulator.ui.ra.RetroAchievementsAccountDialog
import com.stormspectrum.emulator.ui.theme.AppOrientationManager
import com.stormspectrum.emulator.ui.theme.AppThemeManager
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.StormWatermelonTheme
import com.stormspectrum.emulator.ui.theme.watermelon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class RomDetailsActivity : AppCompatActivity() {
    companion object {
        const val EXTRA_ROM_JSON = "extra_rom_json"
        const val EXTRA_INITIAL_TAB = "extra_initial_tab"

        fun createIntent(
            context: Context,
            rom: RomEntry,
            initialTab: RomDetailsTab = RomDetailsTab.OVERVIEW,
        ): Intent {
            val serializer = Json { encodeDefaults = true; ignoreUnknownKeys = true }
            return Intent(context, RomDetailsActivity::class.java).apply {
                putExtra(EXTRA_ROM_JSON, serializer.encodeToString(rom))
                putExtra(EXTRA_INITIAL_TAB, initialTab.name)
            }
        }
    }

    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
    private val romState = mutableStateOf<RomEntry?>(null)
    private val boxArtPathState = mutableStateOf<String?>(null)
    private val hasCustomCoverState = mutableStateOf(false)
    private val hasSaveFileState = mutableStateOf(false)
    private val raSessionState = mutableStateOf<RaGameSession?>(null)
    private val raLoadingState = mutableStateOf(false)
    private val showRenameDialogState = mutableStateOf(false)
    private val showRaAccountDialogState = mutableStateOf(false)

    private val customCoverLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        val rom = romState.value ?: return@registerForActivityResult
        if (uri != null) {
            lifecycleScope.launch {
                val f = BoxArtRepository.saveCustomCover(this@RomDetailsActivity, rom, uri)
                if (f != null) {
                    boxArtPathState.value = f.absolutePath
                    hasCustomCoverState.value = true
                }
            }
        }
    }

    private val importSaveLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val rom = romState.value ?: return@registerForActivityResult
        if (uri != null) {
            lifecycleScope.launch {
                val res = RomSaveFileManager.validateAndImportSaveFile(this@RomDetailsActivity, rom, uri)
                hasSaveFileState.value = RomSaveFileManager.hasSaveFile(this@RomDetailsActivity, rom)
                Toast.makeText(
                    this@RomDetailsActivity,
                    when (res) {
                        RomSaveFileManager.ImportResult.SUCCESS -> getString(R.string.rom_save_imported)
                        RomSaveFileManager.ImportResult.INVALID_FILE -> getString(R.string.rom_save_invalid)
                        RomSaveFileManager.ImportResult.FAILED -> getString(R.string.rom_save_import_failed)
                    },
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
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

        val rom = intent.getStringExtra(EXTRA_ROM_JSON)
            ?.let { runCatching { json.decodeFromString<RomEntry>(it) }.getOrNull() }
        if (rom == null) {
            finish()
            return
        }
        romState.value = rom
        val initialTab = intent.getStringExtra(EXTRA_INITIAL_TAB)
            ?.let { runCatching { RomDetailsTab.valueOf(it) }.getOrNull() }
            ?: RomDetailsTab.OVERVIEW

        refreshDetails(rom)

        setContent {
            StormWatermelonTheme {
                val curRom = romState.value ?: return@StormWatermelonTheme
                BackHandler { finish() }

                RomDetailsScreen(
                    rom = curRom,
                    boxArtPath = boxArtPathState.value,
                    hasCustomCover = hasCustomCoverState.value,
                    hasSaveFile = hasSaveFileState.value,
                    initialTab = initialTab,
                    raSession = raSessionState.value,
                    raLoading = raLoadingState.value,
                    raLoggedIn = RetroAchievementsClient.isLoggedIn(),
                    onPlay = { startActivity(EmulatorActivity.createIntent(this, curRom)) },
                    onToggleFavorite = {
                        val updated = curRom.copy(isFavorite = !curRom.isFavorite)
                        romState.value = updated
                        RomRepository.updateRomInCache(curRom.uriString) { updated }
                    },
                    onSelectSubmodel = { sm ->
                        val updated = curRom.copy(submodelOverride = sm)
                        romState.value = updated
                        RomRepository.updateRomInCache(curRom.uriString) { updated }
                    },
                    onPickCustomCover = { customCoverLauncher.launch("image/*") },
                    onClearCustomCover = {
                        val cf = BoxArtRepository.getCustomCoverFile(this, curRom)
                        if (cf.isFile) cf.delete()
                        SpectrumPrefs.coverCacheGenState.value++
                        hasCustomCoverState.value = false
                        refreshDetails(curRom)
                    },
                    onRenameRom = { showRenameDialogState.value = true },
                    onExportSave = { RomSaveFileManager.shareSaveFile(this, curRom) },
                    onImportSave = { importSaveLauncher.launch(arrayOf("*/*")) },
                    onDeleteSlot = { slot ->
                        RomRepository.getStateFile(this, curRom, slot).delete()
                        RomRepository.getStateThumbFile(this, curRom, slot).delete()
                    },
                    onOpenRaAccount = { showRaAccountDialogState.value = true },
                    onBack = { finish() },
                )

                if (showRenameDialogState.value) {
                    var nameDraft by remember(curRom) { mutableStateOf(curRom.formattedTitle(false)) }
                    StormModalDialog(onDismissRequest = { showRenameDialogState.value = false }, showBottomBackButton = false, maxWidth = 420.dp) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = watermelon.surface,
                            modifier = Modifier.fillMaxWidth().border(1.dp, watermelon.line, RoundedCornerShape(18.dp)),
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(stringResource(R.string.rom_rename_btn), color = watermelon.text, fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                OutlinedTextField(
                                    value = nameDraft,
                                    onValueChange = { nameDraft = it },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = TextFieldDefaults.outlinedTextFieldColors(textColor = watermelon.text, focusedBorderColor = watermelon.green, unfocusedBorderColor = watermelon.line),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(watermelon.surface2).clickable { showRenameDialogState.value = false }.padding(vertical = 10.dp),
                                    ) {
                                        Text(stringResource(R.string.cancel), color = watermelon.text2, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                    }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(watermelon.green).clickable {
                                            val updated = curRom.copy(customName = nameDraft.trim())
                                            romState.value = updated
                                            RomRepository.updateRomInCache(curRom.uriString) { updated }
                                            showRenameDialogState.value = false
                                        }.padding(vertical = 10.dp),
                                    ) {
                                        Text(stringResource(R.string.btn_save), color = watermelon.onAccent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                if (showRaAccountDialogState.value) {
                    RetroAchievementsAccountDialog(
                        onDismiss = { showRaAccountDialogState.value = false },
                        onLoginChanged = { refreshDetails(curRom) },
                    )
                }
            }
        }
    }

    private fun refreshDetails(rom: RomEntry) {
        hasCustomCoverState.value = BoxArtRepository.getCustomCoverFile(this, rom).let { it.isFile && it.length() > 0L }
        hasSaveFileState.value = RomSaveFileManager.hasSaveFile(this, rom)
        lifecycleScope.launch {
            val cover = BoxArtRepository.resolveCoverFile(this@RomDetailsActivity, rom)
            withContext(Dispatchers.Main) {
                boxArtPathState.value = cover?.absolutePath
            }
            if (RetroAchievementsClient.isLoggedIn() && rom.md5.isNotBlank()) {
                raLoadingState.value = true
                val sess = RetroAchievementsClient.lookupGameSession(rom.md5)
                withContext(Dispatchers.Main) {
                    raSessionState.value = sess
                    raLoadingState.value = false
                }
            }
        }
    }
}
