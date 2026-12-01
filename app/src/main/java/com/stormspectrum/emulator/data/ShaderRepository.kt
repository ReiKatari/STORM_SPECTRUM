package com.stormspectrum.emulator.data

import android.content.Context
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.stormspectrum.emulator.BuildConfig
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.StormSpectrumApplication
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class RetroArchShaderPreset(
    val id: String,
    val name: String,
    val description: String,
    val path: String,
    val isBuiltIn: Boolean = true,
    @StringRes val displayNameRes: Int = 0,
    @StringRes val descriptionRes: Int = 0,
) {
    val displayName: String
        get() = if (displayNameRes != 0) StormSpectrumApplication.appString(displayNameRes) else name

    fun localizedName(@Suppress("UNUSED_PARAMETER") context: Context): String =
        if (displayNameRes != 0) StormSpectrumApplication.appString(displayNameRes) else name

    @Composable
    fun localizedName(): String =
        if (displayNameRes != 0) stringResource(displayNameRes) else name

    @Composable
    fun localizedDescription(): String =
        if (descriptionRes != 0) stringResource(descriptionRes) else description
}

object ShaderRepository {
    private data class BuiltInDef(
        val file: String,
        @StringRes val displayNameRes: Int,
        @StringRes val descRes: Int,
    )

    private val BUILT_INS = listOf(
        BuiltInDef("crt-scanlines.slangp", R.string.shader_name_crt, R.string.shader_desc_crt),
        BuiltInDef("sharp-bilinear.slangp", R.string.shader_name_sharp_bilinear, R.string.shader_desc_sharp_bilinear),
        BuiltInDef("xbrz-smooth.slangp", R.string.shader_name_xbrz, R.string.shader_desc_xbrz),
        BuiltInDef("lcd3x-sharp.slangp", R.string.shader_name_lcd3x, R.string.shader_desc_lcd3x),
        BuiltInDef("vibrant-hd.slangp", R.string.shader_name_vibrant, R.string.shader_desc_vibrant),
        BuiltInDef("fsr1-easu-rcas.slangp", R.string.filter_fsr1, R.string.shader_desc_fsr1),
        BuiltInDef("fsr3-temporal-rcas.slangp", R.string.filter_fsr3, R.string.shader_desc_fsr3),
    )

    fun shadersDir(context: Context): File = File(context.filesDir, "shaders").apply { mkdirs() }
    fun customShadersDir(context: Context): File = File(shadersDir(context), "custom").apply { mkdirs() }

    fun ensureExtracted(context: Context) {
        val dir = shadersDir(context)
        runCatching {
            val verFile = File(dir, ".extracted_ver")
            val curVer = BuildConfig.VERSION_CODE.toString()
            val forceRefresh = !verFile.isFile || verFile.readText().trim() != curVer
            val assetFiles = context.assets.list("shaders") ?: emptyArray()
            for (name in assetFiles) {
                val dst = File(dir, name)
                if (forceRefresh || !dst.exists() || dst.length() == 0L) {
                    context.assets.open("shaders/$name").use { input ->
                        FileOutputStream(dst).use { output -> input.copyTo(output) }
                    }
                }
            }
            verFile.writeText(curVer)
        }
    }

    fun listPresets(context: Context): List<RetroArchShaderPreset> {
        ensureExtracted(context)
        val dir = shadersDir(context)
        val result = ArrayList<RetroArchShaderPreset>()
        result.add(
            RetroArchShaderPreset(
                id = "",
                name = StormSpectrumApplication.appString(R.string.shader_off_name),
                description = StormSpectrumApplication.appString(R.string.shader_off_desc),
                path = "",
                isBuiltIn = true,
                displayNameRes = R.string.shader_off_name,
                descriptionRes = R.string.shader_off_desc,
            )
        )
        for (def in BUILT_INS) {
            val f = File(dir, def.file)
            if (f.exists()) {
                result.add(
                    RetroArchShaderPreset(
                        id = def.file,
                        name = StormSpectrumApplication.appString(def.displayNameRes),
                        description = StormSpectrumApplication.appString(def.descRes),
                        path = f.absolutePath,
                        isBuiltIn = true,
                        displayNameRes = def.displayNameRes,
                        descriptionRes = def.descRes,
                    )
                )
            }
        }
        customShadersDir(context).listFiles()?.sortedBy { it.name.lowercase() }?.forEach { f ->
            if (f.isFile && f.name.endsWith(".slangp", ignoreCase = true)) {
                result.add(
                    RetroArchShaderPreset(
                        id = "custom/${f.name}",
                        name = f.nameWithoutExtension,
                        description = StormSpectrumApplication.appString(R.string.shader_custom_desc),
                        path = f.absolutePath,
                        isBuiltIn = false,
                        displayNameRes = 0,
                        descriptionRes = R.string.shader_custom_desc,
                    )
                )
            }
        }
        return result
    }

    suspend fun importCustomShader(context: Context, uri: Uri, displayName: String?): RetroArchShaderPreset? =
        withContext(Dispatchers.IO) {
            val safe = (displayName ?: "custom_${System.currentTimeMillis()}.slangp")
                .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val fileName = if (safe.endsWith(".slangp", ignoreCase = true) || safe.endsWith(".slang", ignoreCase = true)) {
                safe
            } else {
                "$safe.slangp"
            }
            val dst = File(customShadersDir(context), fileName)
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dst).use { output -> input.copyTo(output) }
                }
                if (dst.name.endsWith(".slang", ignoreCase = true)) {
                    val wrapper = File(customShadersDir(context), "${dst.nameWithoutExtension}.slangp")
                    wrapper.writeText(
                        "shaders = \"1\"\nshader0 = \"${dst.name}\"\nfilter_linear0 = \"false\"\nscale_type0 = \"viewport\"\n"
                    )
                    RetroArchShaderPreset(
                        id = "custom/${wrapper.name}",
                        name = dst.nameWithoutExtension,
                        description = StormSpectrumApplication.appString(R.string.shader_custom_imported),
                        path = wrapper.absolutePath,
                        isBuiltIn = false,
                        descriptionRes = R.string.shader_custom_imported,
                    )
                } else {
                    RetroArchShaderPreset(
                        id = "custom/${dst.name}",
                        name = dst.nameWithoutExtension,
                        description = StormSpectrumApplication.appString(R.string.shader_custom_imported),
                        path = dst.absolutePath,
                        isBuiltIn = false,
                        descriptionRes = R.string.shader_custom_imported,
                    )
                }
            }.getOrNull()
        }
}
