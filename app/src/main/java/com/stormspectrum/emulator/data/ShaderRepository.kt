package com.stormspectrum.emulator.data

import android.content.Context
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.documentfile.provider.DocumentFile
import androidx.preference.PreferenceManager
import com.stormspectrum.emulator.BuildConfig
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.StormSpectrumApplication
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.zip.ZipInputStream

data class RetroArchShaderPreset(
    val id: String,
    val name: String,
    val description: String,
    val path: String,
    val isBuiltIn: Boolean = true,
    @StringRes val displayNameRes: Int = 0,
    @StringRes val descriptionRes: Int = 0,
    val category: String = "pixel",
    val featured: Boolean = false,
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

data class ShaderPassOptions(
    val filterLinear: Boolean = false,
    val scaleType: String = "viewport",
    val scale: String = "1.0",
)

object ShaderRepository {
    private data class BuiltInDef(
        val file: String,
        @StringRes val displayNameRes: Int,
        @StringRes val descRes: Int,
    )

    private val BUILT_INS = listOf(
        BuiltInDef("dot.slangp", R.string.shader_name_dot, R.string.shader_desc_dot),
        BuiltInDef("crt-scanlines.slangp", R.string.shader_name_crt, R.string.shader_desc_crt),
        BuiltInDef("crt-lottes-fast.slangp", R.string.shader_name_crt_lottes, R.string.shader_desc_crt_lottes),
        BuiltInDef("crt-geom-mini.slangp", R.string.shader_name_crt_geom, R.string.shader_desc_crt_geom),
        BuiltInDef("crt-easymode.slangp", R.string.shader_name_crt_easymode, R.string.shader_desc_crt_easymode),
        BuiltInDef("zfast-crt.slangp", R.string.shader_name_zfast_crt, R.string.shader_desc_zfast_crt),
        BuiltInDef("pixellate.slangp", R.string.shader_name_pixellate, R.string.shader_desc_pixellate),
        BuiltInDef("ntsc-composite.slangp", R.string.shader_name_ntsc_composite, R.string.shader_desc_ntsc_composite),
        BuiltInDef("lcd-grid-v2.slangp", R.string.shader_name_lcd_grid_v2, R.string.shader_desc_lcd_grid_v2),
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
            val curVer = "${BuildConfig.VERSION_CODE}_s2"
            val forceRefresh = !verFile.isFile || verFile.readText().trim() != curVer
            fun copyShaderAssetTree(assetRelDir: String, dstDir: File) {
                val entries = context.assets.list(assetRelDir) ?: emptyArray()
                for (name in entries) {
                    val childRel = "$assetRelDir/$name"
                    val childDst = File(dstDir, name)
                    val subEntries = context.assets.list(childRel)
                    if (!subEntries.isNullOrEmpty()) {
                        childDst.mkdirs()
                        copyShaderAssetTree(childRel, childDst)
                    } else if (forceRefresh || !childDst.exists() || childDst.length() == 0L) {
                        childDst.parentFile?.mkdirs()
                        context.assets.open(childRel).use { input ->
                            FileOutputStream(childDst).use { output -> input.copyTo(output) }
                        }
                    }
                }
            }
            copyShaderAssetTree("shaders", dir)
            verFile.writeText(curVer)
        }
    }

    private val BUILT_IN_STEM_ALIASES = mapOf(
        "sabr-v3" to "sabr",
        "vhs-retro" to "vhs",
        "crt-scanlines" to "crt-scanlines",
    )

    fun normalizeShaderPath(path: String): String {
        val trimmed = path.trim()
        if (trimmed.isEmpty()) return ""
        return runCatching { File(trimmed).canonicalPath }
            .getOrElse { trimmed }
            .replace('\\', '/')
    }

    internal fun canonicalBuiltInStem(fileOrPath: String): String {
        val base = File(fileOrPath.replace('\\', '/')).nameWithoutExtension
            .trim()
            .lowercase(Locale.ROOT)
        return BUILT_IN_STEM_ALIASES[base] ?: base
    }

    fun deduplicateShaderPresets(presets: List<RetroArchShaderPreset>): List<RetroArchShaderPreset> {
        val seenIds = HashSet<String>()
        val seenPaths = HashSet<String>()
        val seenBuiltInStems = HashSet<String>()
        val out = ArrayList<RetroArchShaderPreset>(presets.size)
        for (preset in presets) {
            if (preset.path.isBlank()) {
                if (seenPaths.add("")) {
                    out.add(preset)
                }
                continue
            }
            val normPath = normalizeShaderPath(preset.path).lowercase(Locale.ROOT)
            val normId = preset.id.trim().lowercase(Locale.ROOT)
            if (normId.isNotEmpty() && normId in seenIds) continue
            if (normPath in seenPaths) continue
            if (preset.isBuiltIn) {
                val stem = canonicalBuiltInStem(preset.path)
                if (stem.isNotEmpty() && !seenBuiltInStems.add(stem)) continue
            }
            if (normId.isNotEmpty()) seenIds.add(normId)
            seenPaths.add(normPath)
            out.add(preset)
        }
        return out
    }

    fun resolveSelectedShaderId(
        presets: List<RetroArchShaderPreset>,
        activeShaderPath: String,
    ): String? {
        val normActive = normalizeShaderPath(activeShaderPath)
        if (normActive.isEmpty()) {
            return presets.firstOrNull { it.path.isBlank() }?.id
        }
        return presets.firstOrNull { it.path == activeShaderPath }?.id
            ?: presets.firstOrNull { normalizeShaderPath(it.path).equals(normActive, ignoreCase = true) }?.id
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
        val builtInByFile = BUILT_INS.associateBy { it.file }
        val builtInByStem = BUILT_INS.associateBy { canonicalBuiltInStem(it.file) }
        val addedPaths = HashSet<String>()
        val addedIds = HashSet<String>()
        val addedBuiltInStems = HashSet<String>()
        runCatching {
            val catJson = context.assets.open("shaders/shaders_catalog.json").bufferedReader().use { it.readText() }
            val arr = org.json.JSONArray(catJson)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val rel = obj.optString("slangpFallback").ifBlank { obj.optString("presetPath") }
                if (rel.isBlank()) continue
                val f = File(dir, rel)
                if (!f.isFile) continue
                val normPath = normalizeShaderPath(f.absolutePath).lowercase(Locale.ROOT)
                val id = obj.optString("id").ifBlank { rel }
                val stem = canonicalBuiltInStem(rel)
                if (normPath in addedPaths || id.lowercase(Locale.ROOT) in addedIds || stem in addedBuiltInStems) continue
                val match = builtInByFile[rel] ?: builtInByFile[f.name] ?: builtInByStem[stem]
                val grp = obj.optString("group", obj.optString("category", "pixel")).ifBlank { "pixel" }
                val featured = obj.optBoolean("featured", false)
                addedPaths.add(normPath)
                addedIds.add(id.lowercase(Locale.ROOT))
                if (stem.isNotEmpty()) addedBuiltInStems.add(stem)
                result.add(
                    RetroArchShaderPreset(
                        id = id,
                        name = if (match != null) StormSpectrumApplication.appString(match.displayNameRes) else obj.optString("name", f.nameWithoutExtension),
                        description = if (match != null) StormSpectrumApplication.appString(match.descRes) else "",
                        path = f.absolutePath,
                        isBuiltIn = true,
                        displayNameRes = match?.displayNameRes ?: 0,
                        descriptionRes = match?.descRes ?: 0,
                        category = grp,
                        featured = featured,
                    )
                )
            }
        }
        for (def in BUILT_INS) {
            val f = File(dir, def.file)
            val normPath = normalizeShaderPath(f.absolutePath).lowercase(Locale.ROOT)
            val stem = canonicalBuiltInStem(def.file)
            if (f.exists() && normPath !in addedPaths && stem !in addedBuiltInStems && def.file.lowercase(Locale.ROOT) !in addedIds) {
                addedPaths.add(normPath)
                addedIds.add(def.file.lowercase(Locale.ROOT))
                addedBuiltInStems.add(stem)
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
        val customRoot = customShadersDir(context)
        val customFiles = customRoot.walkTopDown()
            .maxDepth(3)
            .filter { it.isFile && it.name.endsWith(".slangp", ignoreCase = true) }
            .sortedBy { it.relativeTo(customRoot).path.lowercase() }
        for (f in customFiles) {
            val rel = f.relativeTo(customRoot).path.replace('\\', '/')
            result.add(
                RetroArchShaderPreset(
                    id = "custom/$rel",
                    name = f.nameWithoutExtension,
                    description = StormSpectrumApplication.appString(R.string.shader_custom_desc),
                    path = f.absolutePath,
                    isBuiltIn = false,
                    displayNameRes = 0,
                    descriptionRes = R.string.shader_custom_desc,
                    category = "custom",
                )
            )
        }
        return deduplicateShaderPresets(result)
    }

    private const val PREF_FAVORITE_SHADERS = "favorite_shader_ids"

    fun getFavoriteShaderIds(context: Context): Set<String> {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        return prefs.getStringSet(PREF_FAVORITE_SHADERS, emptySet())?.toSet() ?: emptySet()
    }

    fun toggleFavoriteShader(context: Context, shaderId: String): Set<String> {
        if (shaderId.isBlank()) return getFavoriteShaderIds(context)
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        val next = (prefs.getStringSet(PREF_FAVORITE_SHADERS, emptySet()) ?: emptySet()).toMutableSet()
        if (!next.add(shaderId)) {
            next.remove(shaderId)
        }
        prefs.edit().putStringSet(PREF_FAVORITE_SHADERS, next).apply()
        return next
    }

    suspend fun importCustomShaderFolder(context: Context, treeUri: Uri): List<RetroArchShaderPreset> =
        withContext(Dispatchers.IO) {
            val docTree = DocumentFile.fromTreeUri(context, treeUri) ?: return@withContext emptyList()
            val customRoot = customShadersDir(context)
            val rawFolder = (docTree.name ?: "folder_${System.currentTimeMillis()}").trim()
            val safeFolder = rawFolder.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "custom_folder" }
            val dstRoot = File(customRoot, safeFolder).apply { mkdirs() }
            val allowedExts = setOf("slangp", "slang", "glslp", "glsl", "png", "lut", "inc", "h", "params")

            fun copyTree(dir: DocumentFile, dstDir: File, depth: Int) {
                if (depth > 3) return
                for (child in dir.listFiles()) {
                    val name = child.name ?: continue
                    val safeName = name.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                    if (child.isDirectory) {
                        val subDst = File(dstDir, safeName).apply { mkdirs() }
                        copyTree(child, subDst, depth + 1)
                    } else if (child.isFile) {
                        val ext = safeName.substringAfterLast('.', "").lowercase()
                        if (ext in allowedExts) {
                            val dstFile = File(dstDir, safeName)
                            runCatching {
                                context.contentResolver.openInputStream(child.uri)?.use { input ->
                                    FileOutputStream(dstFile).use { output -> input.copyTo(output) }
                                }
                            }
                        }
                    }
                }
            }

            copyTree(docTree, dstRoot, 0)

            val glslpFiles = dstRoot.walkTopDown()
                .filter { it.isFile && it.name.endsWith(".glslp", ignoreCase = true) }
                .sortedBy { it.name.lowercase() }
                .toList()
            for (glslpFile in glslpFiles) {
                runCatching {
                    val converted = RetroArchGlslToSlangConverter.convertGlslpToSlangp(
                        glslpText = glslpFile.readText(),
                        shaderDir = glslpFile.parentFile ?: dstRoot,
                    ) { relPath ->
                        resolveRelativeShaderText(glslpFile.parentFile ?: dstRoot, dstRoot, relPath)
                    }
                    File(glslpFile.parentFile ?: dstRoot, "${glslpFile.nameWithoutExtension}.slangp").writeText(converted)
                }
            }

            val imported = mutableListOf<RetroArchShaderPreset>()
            val existingSlangp = dstRoot.walkTopDown()
                .filter { it.isFile && it.name.endsWith(".slangp", ignoreCase = true) }
                .sortedBy { it.name.lowercase() }
                .toList()
            for (f in existingSlangp) {
                imported += buildCustomPreset(customRoot, f)
            }
            if (imported.isEmpty()) {
                val glslFiles = dstRoot.walkTopDown()
                    .filter { it.isFile && it.name.endsWith(".glsl", ignoreCase = true) }
                    .sortedBy { it.name.lowercase() }
                    .toList()
                for (g in glslFiles) {
                    runCatching {
                        val slangOut = File(g.parentFile ?: dstRoot, "${g.nameWithoutExtension}.slang")
                        slangOut.writeText(RetroArchGlslToSlangConverter.convertGlslToSlang(g.readText()))
                        imported += writeSinglePassWrapper(g.parentFile ?: dstRoot, g.nameWithoutExtension, slangOut.name, customRoot)
                    }
                }
            }
            if (imported.isEmpty()) {
                val slangFiles = dstRoot.walkTopDown()
                    .filter { it.isFile && it.name.endsWith(".slang", ignoreCase = true) }
                    .sortedBy { it.name.lowercase() }
                    .toList()
                for (s in slangFiles) {
                    imported += writeSinglePassWrapper(s.parentFile ?: dstRoot, s.nameWithoutExtension, s.name, customRoot)
                }
            }
            imported
        }

    suspend fun importCustomShader(context: Context, uri: Uri, displayName: String?): RetroArchShaderPreset? =
        withContext(Dispatchers.IO) {
            val customRoot = customShadersDir(context)
            val rawName = (displayName ?: "custom_${System.currentTimeMillis()}.slangp").trim()
            val safe = rawName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val lower = safe.lowercase()

            runCatching {
                when {
                    lower.endsWith(".zip") -> importZipPack(context, uri, customRoot, safe)
                    lower.endsWith(".glsl") -> {
                        val glslText = readUriText(context, uri) ?: return@runCatching null
                        val base = safe.substringBeforeLast('.')
                        val slangFile = File(customRoot, "$base.slang")
                        slangFile.writeText(RetroArchGlslToSlangConverter.convertGlslToSlang(glslText))
                        writeSinglePassWrapper(customRoot, base, slangFile.name)
                    }
                    lower.endsWith(".glslp") -> {
                        val glslpText = readUriText(context, uri) ?: return@runCatching null
                        val base = safe.substringBeforeLast('.')
                        val slangpText = RetroArchGlslToSlangConverter.convertGlslpToSlangp(
                            glslpText = glslpText,
                            shaderDir = customRoot,
                        ) { relPath ->
                            resolveRelativeShaderText(customRoot, shadersDir(context), relPath)
                        }
                        val dst = File(customRoot, "$base.slangp")
                        dst.writeText(slangpText)
                        buildCustomPreset(customRoot, dst)
                    }
                    lower.endsWith(".slang") -> {
                        val dst = File(customRoot, safe)
                        copyUriToFile(context, uri, dst)
                        writeSinglePassWrapper(customRoot, dst.nameWithoutExtension, dst.name)
                    }
                    else -> {
                        val fileName = if (lower.endsWith(".slangp")) safe else "$safe.slangp"
                        val dst = File(customRoot, fileName)
                        copyUriToFile(context, uri, dst)
                        buildCustomPreset(customRoot, dst)
                    }
                }
            }.getOrNull()
        }

    fun readPresetPass0Options(presetPath: String): ShaderPassOptions {
        val file = File(presetPath)
        if (!file.isFile) return ShaderPassOptions()
        val map = parseIniKeyValues(file.readText())
        val filterLinear = parseIniBoolean(map["filter_linear0"], default = false)
        val scaleType = map["scale_type0"]?.takeIf { it.isNotBlank() } ?: "viewport"
        val scale = map["scale0"] ?: map["scale_x0"] ?: "1.0"
        return ShaderPassOptions(
            filterLinear = filterLinear,
            scaleType = scaleType,
            scale = scale.ifBlank { "1.0" },
        )
    }

    fun updatePresetPass0Options(
        presetPath: String,
        filterLinear: Boolean,
        scaleType: String,
        scale: String,
        context: Context? = null,
    ): String {
        val srcFile = File(presetPath)
        if (!srcFile.isFile) return presetPath

        val parentDir = srcFile.parentFile
        val customDir = context?.let { customShadersDir(it) }
            ?: if (parentDir != null && parentDir.name == "custom") parentDir else File(parentDir ?: srcFile, "custom")
        customDir.mkdirs()

        val isAlreadyInCustom = runCatching {
            srcFile.canonicalPath.startsWith(customDir.canonicalPath + File.separator)
        }.getOrDefault(false)

        val targetFile = if (isAlreadyInCustom) {
            srcFile
        } else {
            val copyName = "${srcFile.nameWithoutExtension}_custom.slangp"
            val dst = File(customDir, copyName)
            copyReferencedPassFiles(srcFile, customDir)
            dst.writeText(srcFile.readText())
            dst
        }

        val updatedText = upsertPresetKeys(
            text = targetFile.readText(),
            updates = linkedMapOf(
                "filter_linear0" to if (filterLinear) "true" else "false",
                "scale_type0" to scaleType.ifBlank { "viewport" },
                "scale0" to scale.ifBlank { "1.0" },
            ),
        )
        targetFile.writeText(updatedText)
        return targetFile.absolutePath
    }

    private fun importZipPack(
        context: Context,
        uri: Uri,
        customRoot: File,
        safeZipName: String,
    ): RetroArchShaderPreset? {
        val packFolderName = safeZipName.substringBeforeLast('.').ifBlank { "pack_${System.currentTimeMillis()}" }
        val packDir = File(customRoot, packFolderName).apply { mkdirs() }
        val canonicalPack = packDir.canonicalFile

        context.contentResolver.openInputStream(uri)?.use { raw ->
            ZipInputStream(raw.buffered()).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        val entryName = entry.name.replace('\\', '/').trimStart('/')
                        val outFile = File(packDir, entryName).canonicalFile
                        if (outFile.path.startsWith(canonicalPack.path + File.separator)) {
                            outFile.parentFile?.mkdirs()
                            FileOutputStream(outFile).use { fos ->
                                zis.copyTo(fos)
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        } ?: return null

        // Transpile all .glslp files inside the extracted pack
        val glslpFiles = packDir.walkTopDown()
            .filter { it.isFile && it.name.endsWith(".glslp", ignoreCase = true) }
            .sortedBy { it.name.lowercase() }
            .toList()

        for (glslpFile in glslpFiles) {
            val converted = RetroArchGlslToSlangConverter.convertGlslpToSlangp(
                glslpText = glslpFile.readText(),
                shaderDir = glslpFile.parentFile ?: packDir,
            ) { relPath ->
                resolveRelativeShaderText(glslpFile.parentFile ?: packDir, packDir, relPath)
            }
            val slangpOut = File(glslpFile.parentFile ?: packDir, "${glslpFile.nameWithoutExtension}.slangp")
            slangpOut.writeText(converted)
        }

        // Prefer existing or transpiled .slangp in pack
        val primarySlangp = packDir.walkTopDown()
            .filter { it.isFile && it.name.endsWith(".slangp", ignoreCase = true) }
            .sortedWith(compareBy({ it.relativeTo(packDir).path.count { c -> c == '/' || c == '\\' } }, { it.name.lowercase() }))
            .firstOrNull()

        if (primarySlangp != null) {
            return buildCustomPreset(customRoot, primarySlangp)
        }

        // Fallback: if pack only has standalone .glsl / .slang files, transpile & wrap the first one
        val firstGlsl = packDir.walkTopDown()
            .filter { it.isFile && it.name.endsWith(".glsl", ignoreCase = true) }
            .sortedBy { it.name.lowercase() }
            .firstOrNull()
        if (firstGlsl != null) {
            val slangOut = File(firstGlsl.parentFile ?: packDir, "${firstGlsl.nameWithoutExtension}.slang")
            slangOut.writeText(RetroArchGlslToSlangConverter.convertGlslToSlang(firstGlsl.readText()))
            return writeSinglePassWrapper(firstGlsl.parentFile ?: packDir, firstGlsl.nameWithoutExtension, slangOut.name, customRoot)
        }

        val firstSlang = packDir.walkTopDown()
            .filter { it.isFile && it.name.endsWith(".slang", ignoreCase = true) }
            .sortedBy { it.name.lowercase() }
            .firstOrNull()
        if (firstSlang != null) {
            return writeSinglePassWrapper(firstSlang.parentFile ?: packDir, firstSlang.nameWithoutExtension, firstSlang.name, customRoot)
        }

        return null
    }

    private fun writeSinglePassWrapper(
        targetDir: File,
        baseName: String,
        shaderFileName: String,
        customRoot: File = targetDir,
    ): RetroArchShaderPreset {
        val wrapper = File(targetDir, "$baseName.slangp")
        wrapper.writeText(
            "shaders = \"1\"\nshader0 = \"$shaderFileName\"\nfilter_linear0 = \"false\"\nscale_type0 = \"viewport\"\nscale0 = \"1.0\"\n"
        )
        return buildCustomPreset(customRoot, wrapper)
    }

    private fun buildCustomPreset(customRoot: File, presetFile: File): RetroArchShaderPreset {
        val rel = presetFile.relativeTo(customRoot).path.replace('\\', '/')
        return RetroArchShaderPreset(
            id = "custom/$rel",
            name = presetFile.nameWithoutExtension,
            description = StormSpectrumApplication.appString(R.string.shader_custom_imported),
            path = presetFile.absolutePath,
            isBuiltIn = false,
            descriptionRes = R.string.shader_custom_imported,
            category = "custom",
        )
    }

    private fun copyUriToFile(context: Context, uri: Uri, dst: File) {
        dst.parentFile?.mkdirs()
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(dst).use { output -> input.copyTo(output) }
        } ?: error("Cannot open shader URI")
    }

    private fun readUriText(context: Context, uri: Uri): String? =
        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }

    private fun resolveRelativeShaderText(primaryDir: File, fallbackDir: File, relPath: String): String? {
        val clean = relPath.replace('\\', '/').trim()
        val parts = clean.split('/').filter { it.isNotBlank() && it != "." && it != ".." }
        val safeRel = parts.joinToString("/")
        val f1 = File(primaryDir, safeRel)
        if (f1.isFile) return f1.readText()
        val f2 = File(fallbackDir, safeRel)
        if (f2.isFile) return f2.readText()
        val baseOnly = File(primaryDir, safeRel.substringAfterLast('/'))
        if (baseOnly.isFile) return baseOnly.readText()
        return null
    }

    private fun copyReferencedPassFiles(srcPreset: File, targetDir: File) {
        val srcParent = srcPreset.parentFile ?: return
        val kv = parseIniKeyValues(srcPreset.readText())
        for ((k, v) in kv) {
            if (Regex("""^shader\d+$""").matches(k) && v.isNotBlank()) {
                val clean = v.replace('\\', '/').trimStart('/')
                val srcShader = File(srcParent, clean)
                val dstShader = File(targetDir, clean)
                if (srcShader.isFile && srcShader.canonicalPath != dstShader.canonicalPath) {
                    dstShader.parentFile?.mkdirs()
                    srcShader.copyTo(dstShader, overwrite = true)
                }
            }
        }
    }

    private fun parseIniKeyValues(text: String): Map<String, String> {
        val map = LinkedHashMap<String, String>()
        for (rawLine in text.replace("\r\n", "\n").split('\n')) {
            val line = rawLine.substringBefore('#').trim()
            val eqIdx = line.indexOf('=')
            if (eqIdx <= 0) continue
            val key = line.substring(0, eqIdx).trim()
            val rawVal = line.substring(eqIdx + 1).trim()
            val unquoted = if (rawVal.length >= 2 &&
                ((rawVal.startsWith('"') && rawVal.endsWith('"')) || (rawVal.startsWith('\'') && rawVal.endsWith('\'')))
            ) {
                rawVal.substring(1, rawVal.length - 1)
            } else {
                rawVal
            }
            map[key] = unquoted
        }
        return map
    }

    private fun parseIniBoolean(value: String?, default: Boolean): Boolean {
        return when (value?.trim()?.lowercase()) {
            "true", "1", "yes", "on" -> true
            "false", "0", "no", "off" -> false
            else -> default
        }
    }

    private fun upsertPresetKeys(text: String, updates: Map<String, String>): String {
        val remaining = LinkedHashMap(updates)
        val lines = text.replace("\r\n", "\n").split('\n').toMutableList()
        for (i in lines.indices) {
            val trimmed = lines[i].trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#")) continue
            val eqIdx = trimmed.indexOf('=')
            if (eqIdx <= 0) continue
            val key = trimmed.substring(0, eqIdx).trim()
            val newVal = remaining.remove(key)
            if (newVal != null) {
                lines[i] = "$key = \"$newVal\""
            }
        }
        for ((k, v) in remaining) {
            lines.add("$k = \"$v\"")
        }
        return lines.joinToString("\n").trimEnd() + "\n"
    }
}
