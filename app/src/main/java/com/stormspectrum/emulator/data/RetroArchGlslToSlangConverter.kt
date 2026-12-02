package com.stormspectrum.emulator.data

import java.io.File

/**
 * Transpiles classic RetroArch GLSL shaders (.glsl) and multi-pass presets (.glslp)
 * into Vulkan/SPIR-V Slang (#version 450) compatible with librashader.
 */
object RetroArchGlslToSlangConverter {

    private data class ParamDef(
        val name: String,
        val pragmaLine: String,
    )

    private data class VaryingDef(
        val type: String,
        val name: String,
        val arraySuffix: String = "",
    )

    private data class StageParseState(
        val stage: StageKind,
        val isParameterUniformBlock: Boolean = false,
        val isFallbackElseSkip: Boolean = false,
        val isGlEsPrecisionSkip: Boolean = false,
    )

    private enum class StageKind {
        SHARED,
        VERTEX,
        FRAGMENT,
    }

    private val BUILTIN_SKIP_UNIFORMS = setOf(
        "MVPMatrix",
        "Texture",
        "Source",
        "TextureSize",
        "InputSize",
        "OrigTextureSize",
        "OrigInputSize",
        "OutputSize",
        "FrameCount",
        "FrameDirection",
        "OrigTexture",
        "Original",
    )

    private val COMPAT_MACRO_NAMES = setOf(
        "COMPAT_PRECISION",
        "COMPAT_ATTRIBUTE",
        "COMPAT_VARYING",
        "COMPAT_TEXTURE",
        "COMPAT_POS",
        "COMPAT_HLSL",
        "FRAGCOLOR",
        "OUT",
        "TEX0",
        "COL0",
    )

    private val PRAGMA_PARAM_REGEX = Regex(
        """^\s*#pragma\s+parameter\s+([A-Za-z_][A-Za-z0-9_]*)\s+.*$"""
    )
    private val ATTR_REGEX = Regex(
        """^\s*(?:COMPAT_ATTRIBUTE|attribute)\s+(?:highp|mediump|lowp)?\s*([A-Za-z_][A-Za-z0-9_]*)\s+([A-Za-z_][A-Za-z0-9_]*)\s*;.*$"""
    )
    private val VARYING_REGEX = Regex(
        """^\s*(?:COMPAT_VARYING|varying)\s+(?:highp|mediump|lowp)?\s*([A-Za-z_][A-Za-z0-9_]*)\s+([A-Za-z_][A-Za-z0-9_]*)(\s*\[[^\]]+\])?\s*;.*$"""
    )
    private val UNIFORM_REGEX = Regex(
        """^\s*uniform\s+(?:highp|mediump|lowp)?\s*([A-Za-z_][A-Za-z0-9_]*)\s+([A-Za-z_][A-Za-z0-9_]*)\s*;.*$"""
    )

    fun convertGlslToSlang(glslSource: String): String {
        val normalized = glslSource
            .removePrefix("\uFEFF")
            .replace("\r\n", "\n")
            .replace("\r", "\n")

        val params = LinkedHashMap<String, ParamDef>()
        val extraUniforms = LinkedHashMap<String, String>() // name -> glsl type
        val varyings = LinkedHashMap<String, VaryingDef>()
        val extraSamplers = LinkedHashMap<String, String>() // originalName -> slangName
        val attributes = LinkedHashMap<String, String>() // name -> type

        val sharedLines = ArrayList<String>()
        val vertexLines = ArrayList<String>()
        val fragmentLines = ArrayList<String>()

        val stack = ArrayDeque<StageParseState>()
        var skippingDefineContinuation = false

        for (rawLine in normalized.split('\n')) {
            val trimmed = rawLine.trim()

            if (skippingDefineContinuation) {
                skippingDefineContinuation = trimmed.endsWith("\\")
                continue
            }

            // Drop #version lines (we emit #version 450)
            if (trimmed.startsWith("#version")) {
                continue
            }

            // Collect #pragma parameter lines
            val paramMatch = PRAGMA_PARAM_REGEX.matchEntire(rawLine)
            if (paramMatch != null) {
                val pName = paramMatch.groupValues[1]
                if (!params.containsKey(pName)) {
                    params[pName] = ParamDef(pName, trimmed)
                }
                continue
            }

            // Handle preprocessor conditionals
            if (trimmed.startsWith("#if ") || trimmed.startsWith("#ifdef ") || trimmed.startsWith("#ifndef ")) {
                val curStage = stack.lastOrNull()?.stage ?: StageKind.SHARED
                val isVertexCond = trimmed.contains("defined(VERTEX)") || Regex("""^#ifdef\s+VERTEX\b""").containsMatchIn(trimmed)
                val isFragmentCond = trimmed.contains("defined(FRAGMENT)") || Regex("""^#ifdef\s+FRAGMENT\b""").containsMatchIn(trimmed)
                val isParamUniform = trimmed.contains("PARAMETER_UNIFORM")
                val isGlEs = trimmed.contains("GL_ES") && !trimmed.contains("!defined(GL_ES)")

                val nextState = when {
                    isVertexCond -> StageParseState(StageKind.VERTEX)
                    isFragmentCond -> StageParseState(StageKind.FRAGMENT)
                    isParamUniform -> StageParseState(curStage, isParameterUniformBlock = true)
                    isGlEs -> StageParseState(curStage, isGlEsPrecisionSkip = true)
                    else -> StageParseState(curStage)
                }
                stack.addLast(nextState)

                if (isVertexCond || isFragmentCond || isParamUniform || isGlEs) {
                    continue
                }
            } else if (trimmed.startsWith("#elif ")) {
                val top = stack.lastOrNull()
                if (top != null) {
                    val isFragmentCond = trimmed.contains("defined(FRAGMENT)")
                    val isVertexCond = trimmed.contains("defined(VERTEX)")
                    if (isFragmentCond || isVertexCond) {
                        stack.removeLast()
                        stack.addLast(StageParseState(if (isFragmentCond) StageKind.FRAGMENT else StageKind.VERTEX))
                        continue
                    }
                }
            } else if (trimmed.startsWith("#else")) {
                val top = stack.lastOrNull()
                if (top != null) {
                    if (top.isParameterUniformBlock) {
                        stack.removeLast()
                        stack.addLast(top.copy(isParameterUniformBlock = false, isFallbackElseSkip = true))
                        continue
                    }
                    if (top.isGlEsPrecisionSkip) {
                        stack.removeLast()
                        stack.addLast(top.copy(isGlEsPrecisionSkip = false))
                        continue
                    }
                }
            } else if (trimmed.startsWith("#endif")) {
                val top = stack.removeLastOrNull()
                if (top != null && (top.stage != (stack.lastOrNull()?.stage ?: StageKind.SHARED) ||
                        top.isParameterUniformBlock || top.isFallbackElseSkip || top.isGlEsPrecisionSkip)
                ) {
                    continue
                }
                if (top != null && top.stage != StageKind.SHARED) {
                    continue
                }
            }

            val topState = stack.lastOrNull()
            if (topState?.isFallbackElseSkip == true || topState?.isGlEsPrecisionSkip == true) {
                continue
            }

            // Strip RetroArch GLSL compatibility boilerplate macros
            if (trimmed.startsWith("#define ")) {
                val defName = trimmed.removePrefix("#define").trim().takeWhile { it.isLetterOrDigit() || it == '_' }
                if (defName in COMPAT_MACRO_NAMES) {
                    skippingDefineContinuation = trimmed.endsWith("\\")
                    continue
                }
            }
            if (trimmed.startsWith("precision ") && trimmed.endsWith(";")) {
                continue
            }

            // Extract attributes
            val attrMatch = ATTR_REGEX.matchEntire(rawLine)
            if (attrMatch != null) {
                attributes[attrMatch.groupValues[2]] = attrMatch.groupValues[1]
                continue
            }

            // Extract varyings
            val varMatch = VARYING_REGEX.matchEntire(rawLine)
            if (varMatch != null) {
                val vType = varMatch.groupValues[1]
                val vName = varMatch.groupValues[2]
                val vArr = varMatch.groupValues[3].trim()
                if (!varyings.containsKey(vName)) {
                    varyings[vName] = VaryingDef(vType, vName, vArr)
                }
                continue
            }

            // Extract uniforms
            val uniMatch = UNIFORM_REGEX.matchEntire(rawLine)
            if (uniMatch != null) {
                val uType = uniMatch.groupValues[1]
                val uName = uniMatch.groupValues[2]
                when {
                    uType == "sampler2D" -> {
                        if (uName == "Texture" || uName == "Source") {
                            // Mapped to binding = 2 Source
                        } else if (uName == "OrigTexture" || uName == "Original") {
                            extraSamplers[uName] = "Original"
                        } else {
                            extraSamplers[uName] = uName
                        }
                    }
                    params.containsKey(uName) || uName in BUILTIN_SKIP_UNIFORMS -> Unit
                    else -> extraUniforms[uName] = uType
                }
                continue
            }

            // Drop standalone `out vec4 FragColor;` if present in GLSL 130+ files
            if (Regex("""^\s*(?:layout\s*\([^)]*\)\s*)?out\s+vec4\s+(?:FragColor|FRAGCOLOR)\s*;.*$""").matches(rawLine)) {
                continue
            }

            val stage = topState?.stage ?: StageKind.SHARED
            when (stage) {
                StageKind.SHARED -> sharedLines.add(rawLine)
                StageKind.VERTEX -> vertexLines.add(rawLine)
                StageKind.FRAGMENT -> fragmentLines.add(rawLine)
            }
        }

        // Check if TexCoord needs vec4 (e.g. .z / .w accessed or assigned directly to vec4)
        val fullBodyText = (sharedLines + vertexLines + fragmentLines).joinToString("\n")
        val texCoordNeedsVec4 = Regex("""\bTexCoord\.(z|w|[xyzw]{3,4})\b""").containsMatchIn(fullBodyText) ||
            (attributes["TexCoord"] == "vec4" && Regex("""=\s*TexCoord\s*;""").containsMatchIn(fullBodyText))
        val texCoordType = if (texCoordNeedsVec4) "vec4" else "vec2"
        val hasColorAttr = attributes.containsKey("COLOR") || Regex("""\bCOLOR\b""").containsMatchIn(vertexLines.joinToString("\n"))

        val paramNames = params.keys
        val extraUniformNames = extraUniforms.keys

        fun rewriteBody(lines: List<String>): String {
            return lines.joinToString("\n") { line ->
                rewriteGlslLine(
                    line = line,
                    paramNames = paramNames,
                    extraUniformNames = extraUniformNames,
                    extraSamplers = extraSamplers,
                )
            }.trim()
        }

        val rewrittenShared = rewriteBody(sharedLines)
        var rewrittenVertex = rewriteBody(vertexLines)
        var rewrittenFragment = rewriteBody(fragmentLines)

        // Fallback if a simple GLSL shader did not wrap stages properly
        if (rewrittenVertex.isBlank()) {
            rewrittenVertex = buildString {
                appendLine("void main() {")
                appendLine("    gl_Position = global.MVP * Position;")
                if (varyings.containsKey("vTexCoord")) {
                    appendLine("    vTexCoord = TexCoord.xy;")
                }
                append("}")
            }
        }

        val sb = StringBuilder()
        sb.appendLine("#version 450")
        sb.appendLine()
        for (p in params.values) {
            sb.appendLine(p.pragmaLine)
        }
        if (params.isNotEmpty()) sb.appendLine()

        sb.appendLine("layout(std140, set = 0, binding = 0) uniform UBO {")
        sb.appendLine("    mat4 MVP;")
        sb.appendLine("    vec4 SourceSize;")
        sb.appendLine("    vec4 OriginalSize;")
        sb.appendLine("    vec4 OutputSize;")
        sb.appendLine("    uint FrameCount;")
        for (p in params.values) {
            sb.appendLine("    float ${p.name};")
        }
        for ((uName, uType) in extraUniforms) {
            sb.appendLine("    $uType $uName;")
        }
        sb.appendLine("} global;")
        sb.appendLine()

        sb.appendLine("layout(push_constant) uniform Push {")
        sb.appendLine("    vec4 SourceSize;")
        sb.appendLine("    vec4 OriginalSize;")
        sb.appendLine("    vec4 OutputSize;")
        sb.appendLine("    uint FrameCount;")
        sb.appendLine("} params;")
        sb.appendLine()

        if (rewrittenShared.isNotBlank()) {
            sb.appendLine(rewrittenShared)
            sb.appendLine()
        }

        // Vertex stage
        sb.appendLine("#pragma stage vertex")
        sb.appendLine("layout(location = 0) in vec4 Position;")
        sb.appendLine("layout(location = 1) in $texCoordType TexCoord;")
        if (hasColorAttr) {
            sb.appendLine("layout(location = 2) in vec4 COLOR;")
        }
        var locIdx = 0
        for (v in varyings.values) {
            sb.appendLine("layout(location = $locIdx) out ${v.type} ${v.name}${v.arraySuffix};")
            locIdx++
        }
        sb.appendLine()
        sb.appendLine(rewrittenVertex)
        sb.appendLine()

        // Fragment stage
        sb.appendLine("#pragma stage fragment")
        locIdx = 0
        for (v in varyings.values) {
            sb.appendLine("layout(location = $locIdx) in ${v.type} ${v.name}${v.arraySuffix};")
            locIdx++
        }
        sb.appendLine("layout(location = 0) out vec4 FragColor;")
        sb.appendLine("layout(set = 0, binding = 2) uniform sampler2D Source;")
        var bindIdx = 3
        for (sName in extraSamplers.values.distinct()) {
            sb.appendLine("layout(set = 0, binding = $bindIdx) uniform sampler2D $sName;")
            bindIdx++
        }
        sb.appendLine()
        sb.appendLine(rewrittenFragment)
        sb.appendLine()

        return sb.toString()
    }

    private fun rewriteGlslLine(
        line: String,
        paramNames: Set<String>,
        extraUniformNames: Set<String>,
        extraSamplers: Map<String, String>,
    ): String {
        val trimmed = line.trim()
        if (trimmed.startsWith("//") || trimmed.startsWith("#pragma")) {
            return line
        }
        var out = line
        out = out.replace(Regex("""\bCOMPAT_PRECISION\b\s*"""), "")
        out = out.replace(Regex("""\bCOMPAT_TEXTURE\s*\("""), "texture(")
        out = out.replace(Regex("""\btexture2D\s*\("""), "texture(")
        out = out.replace(Regex("""\bCOMPAT_POS\b"""), "gl_Position")
        out = out.replace(Regex("""\bFRAGCOLOR\b"""), "FragColor")
        out = out.replace(Regex("""\bgl_FragColor\b"""), "FragColor")
        out = out.replace(Regex("""\bMVPMatrix\b"""), "global.MVP")
        out = out.replace(Regex("""\bTexture\b"""), "Source")
        out = out.replace(Regex("""\b(?:TextureSize|InputSize)\b"""), "params.SourceSize.xy")
        out = out.replace(Regex("""\b(?:OrigTextureSize|OrigInputSize)\b"""), "params.OriginalSize.xy")
        out = out.replace(Regex("""\bOutputSize\b"""), "params.OutputSize.xy")
        out = out.replace(Regex("""\bFrameCount\b"""), "int(params.FrameCount)")
        out = out.replace(Regex("""\bFrameDirection\b"""), "1")
        out = out.replace(Regex("""\bVertexCoord\b"""), "Position")

        for ((origSampler, slangSampler) in extraSamplers) {
            if (origSampler != slangSampler) {
                out = out.replace(Regex("""\b${Regex.escape(origSampler)}\b"""), slangSampler)
            }
        }
        for (p in paramNames) {
            out = out.replace(Regex("""(?<!global\.)\b${Regex.escape(p)}\b"""), "global.$p")
        }
        for (u in extraUniformNames) {
            out = out.replace(Regex("""(?<!global\.)\b${Regex.escape(u)}\b"""), "global.$u")
        }
        return out
    }

    /**
     * Converts a RetroArch .glslp multi-pass preset into a .slangp preset,
     * transpiling each referenced .glsl pass file into a .slang file inside [shaderDir].
     */
    fun convertGlslpToSlangp(
        glslpText: String,
        shaderDir: File,
        readShaderFile: (String) -> String?,
    ): String {
        shaderDir.mkdirs()
        val canonicalRoot = shaderDir.canonicalFile
        val shaderPassRegex = Regex("""^(\s*shader(\d+)\s*=\s*)(["']?)([^"'\r\n#]+)\3(.*)$""")
        val outLines = ArrayList<String>()

        for (rawLine in glslpText.replace("\r\n", "\n").replace("\r", "\n").split('\n')) {
            val match = shaderPassRegex.matchEntire(rawLine)
            if (match != null) {
                val prefix = match.groupValues[1]
                val quote = match.groupValues[3].ifEmpty { "\"" }
                val rawRef = match.groupValues[4].trim().replace('\\', '/')
                val suffix = match.groupValues[5]

                if (rawRef.endsWith(".glsl", ignoreCase = true)) {
                    val glslText = readShaderFile(rawRef)
                    if (glslText != null) {
                        val slangText = convertGlslToSlang(glslText)
                        val safeRel = sanitizeRelativePath(rawRef).replace(Regex("(?i)\\.glsl$"), ".slang")
                        val targetFile = File(shaderDir, safeRel).canonicalFile
                        if (targetFile.path.startsWith(canonicalRoot.path + File.separator) || targetFile == canonicalRoot) {
                            targetFile.parentFile?.mkdirs()
                            targetFile.writeText(slangText)
                            outLines.add("$prefix$quote$safeRel$quote$suffix")
                            continue
                        }
                    }
                }
            }
            outLines.add(rawLine)
        }
        return outLines.joinToString("\n")
    }

    private fun sanitizeRelativePath(path: String): String {
        val parts = path.replace('\\', '/').split('/').filter { it.isNotBlank() && it != "." && it != ".." }
        return if (parts.isEmpty()) "pass_${System.currentTimeMillis()}.slang" else parts.joinToString("/")
    }
}
