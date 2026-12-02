// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using System.Globalization;
using System.IO.Compression;
using System.Text;
using System.Text.RegularExpressions;
using StormSpectrum.Core.Native;
using StormSpectrum.Core.Paths;

namespace StormSpectrum.Core.Subsystems;

public sealed record RetroArchShaderOptions(
    bool FilterLinear = false,
    int ScaleFactor = 0, // 0 = Viewport, 1..4 = 1x..4x
    string PrimaryPassPath = "",
    string DisplayName = ""
);

/// <summary>
/// RetroArch shader importer and parser supporting .glsl, .glslp, .slang, .slangp, and .zip packs
/// with pass-0 Nearest/Linear and Scale (1x/2x/3x/4x/Viewport) parameters and SkSL transpilation.
/// </summary>
public static partial class RetroArchShaderService
{
    [GeneratedRegex(@"[^a-zA-Z0-9._-]+")]
    private static partial Regex SafeNameRegex();

    [GeneratedRegex(@"\s*//.*$")]
    private static partial Regex LineCommentRegex();

    public static RetroArchShaderOptions ReadOptions(string? presetOrShaderPath)
    {
        if (string.IsNullOrWhiteSpace(presetOrShaderPath) || !File.Exists(presetOrShaderPath))
            return new RetroArchShaderOptions();

        string ext = Path.GetExtension(presetOrShaderPath).ToLowerInvariant();
        string name = Path.GetFileNameWithoutExtension(presetOrShaderPath);
        if (ext is ".glsl" or ".slang")
        {
            return new RetroArchShaderOptions(false, 0, presetOrShaderPath, name);
        }

        string text = File.ReadAllText(presetOrShaderPath);
        var kv = ParseIni(text);
        bool linear = ParseBool(kv.GetValueOrDefault("filter_linear0"), false);

        int scaleFactor = 0;
        string scaleType = kv.GetValueOrDefault("scale_type0") ?? kv.GetValueOrDefault("scale_type_x0") ?? "viewport";
        if (scaleType.Equals("source", StringComparison.OrdinalIgnoreCase) ||
            scaleType.Equals("absolute", StringComparison.OrdinalIgnoreCase))
        {
            string? rawScale = kv.GetValueOrDefault("scale0") ?? kv.GetValueOrDefault("scale_x0");
            if (double.TryParse(rawScale, NumberStyles.Float, CultureInfo.InvariantCulture, out double sc))
            {
                int rounded = (int)Math.Round(sc);
                if (rounded >= 1 && rounded <= 4) scaleFactor = rounded;
            }
        }

        string passRel = kv.GetValueOrDefault("shader0") ?? string.Empty;
        string passPath = ResolveRelativePass(presetOrShaderPath, passRel);
        return new RetroArchShaderOptions(linear, scaleFactor, passPath, name);
    }

    public static string? ImportShaderFile(string sourcePath, bool filterLinear, int scaleFactor)
    {
        if (string.IsNullOrWhiteSpace(sourcePath) || !File.Exists(sourcePath)) return null;
        StormSpectrumPaths.EnsureDirectories();
        string customDir = StormSpectrumPaths.CustomShadersDirectory;
        Directory.CreateDirectory(customDir);

        string rawName = Path.GetFileName(sourcePath);
        string safeName = SafeNameRegex().Replace(rawName, "_");
        string ext = Path.GetExtension(safeName).ToLowerInvariant();
        string baseName = Path.GetFileNameWithoutExtension(safeName);

        if (ext == ".zip")
        {
            return ImportZipPack(sourcePath, customDir, baseName, filterLinear, scaleFactor);
        }

        if (ext is ".glsl" or ".slang")
        {
            string dstShader = Path.Combine(customDir, safeName);
            File.Copy(sourcePath, dstShader, overwrite: true);
            string presetPath = Path.Combine(customDir, baseName + ".slangp");
            WriteSinglePassPreset(presetPath, safeName, filterLinear, scaleFactor);
            return presetPath;
        }

        if (ext is ".glslp" or ".slangp")
        {
            string srcDir = Path.GetDirectoryName(sourcePath) ?? customDir;
            string text = File.ReadAllText(sourcePath);
            var kv = ParseIni(text);
            if (kv.TryGetValue("shader0", out string? s0) && !string.IsNullOrWhiteSpace(s0))
            {
                string resolvedPass = ResolveRelativePass(sourcePath, s0);
                if (File.Exists(resolvedPass))
                {
                    string passName = Path.GetFileName(resolvedPass);
                    File.Copy(resolvedPass, Path.Combine(customDir, passName), overwrite: true);
                    kv["shader0"] = passName;
                }
            }

            string dstPreset = Path.Combine(customDir, baseName + ext);
            string updated = UpsertPresetOptions(text, kv.GetValueOrDefault("shader0"), filterLinear, scaleFactor);
            File.WriteAllText(dstPreset, updated, Encoding.UTF8);
            return dstPreset;
        }

        return null;
    }

    public static void UpdatePresetOptions(string presetPath, bool filterLinear, int scaleFactor)
    {
        if (string.IsNullOrWhiteSpace(presetPath) || !File.Exists(presetPath)) return;
        string ext = Path.GetExtension(presetPath).ToLowerInvariant();
        if (ext is not (".glslp" or ".slangp")) return;
        string text = File.ReadAllText(presetPath);
        string updated = UpsertPresetOptions(text, null, filterLinear, scaleFactor);
        File.WriteAllText(presetPath, updated, Encoding.UTF8);
    }

    public static StormVideoFilter InferFallbackFilter(string? shaderPath)
    {
        if (string.IsNullOrWhiteSpace(shaderPath)) return StormVideoFilter.DotMatrix;
        string lower = Path.GetFileName(shaderPath).ToLowerInvariant();
        if (lower.Contains("dot")) return StormVideoFilter.DotMatrix;
        if (lower.Contains("lottes") || lower.Contains("geom") || lower.Contains("easymode") || lower.Contains("zfast"))
            return StormVideoFilter.CrtLottes;
        if (lower.Contains("crt") || lower.Contains("scan") || lower.Contains("ntsc"))
            return StormVideoFilter.CrtScanlines;
        if (lower.Contains("pixel")) return StormVideoFilter.Pixellate;
        if (lower.Contains("sharp")) return StormVideoFilter.SharpBilinear;
        if (lower.Contains("xbrz")) return StormVideoFilter.XbrzLite;
        if (lower.Contains("lcd") || lower.Contains("dmg") || lower.Contains("gba") || lower.Contains("gbc"))
            return StormVideoFilter.LcdGrid;
        if (lower.Contains("fsr3")) return StormVideoFilter.Fsr3;
        if (lower.Contains("fsr")) return StormVideoFilter.Fsr1;
        return StormVideoFilter.DotMatrix;
    }

    public static string? TryExtractDirectSksl(string? shaderOrPresetPath, out StormVideoFilter fallbackFilter)
    {
        fallbackFilter = InferFallbackFilter(shaderOrPresetPath);
        if (string.IsNullOrWhiteSpace(shaderOrPresetPath) || !File.Exists(shaderOrPresetPath))
            return null;

        var opts = ReadOptions(shaderOrPresetPath);
        string targetFile = !string.IsNullOrWhiteSpace(opts.PrimaryPassPath) && File.Exists(opts.PrimaryPassPath)
            ? opts.PrimaryPassPath
            : shaderOrPresetPath;

        fallbackFilter = InferFallbackFilter(targetFile);
        string ext = Path.GetExtension(targetFile).ToLowerInvariant();
        if (ext is not (".glsl" or ".slang" or ".sksl")) return null;

        string raw = File.ReadAllText(targetFile);
        if (raw.Contains("uniform shader uTex", StringComparison.Ordinal) && raw.Contains("half4 main(float2", StringComparison.Ordinal))
        {
            return raw;
        }
        return null;
    }

    private static string? ImportZipPack(string zipPath, string customDir, string baseName, bool filterLinear, int scaleFactor)
    {
        string packDir = Path.Combine(customDir, string.IsNullOrWhiteSpace(baseName) ? "pack" : baseName);
        Directory.CreateDirectory(packDir);
        string fullPack = Path.GetFullPath(packDir);

        using (var archive = ZipFile.OpenRead(zipPath))
        {
            foreach (var entry in archive.Entries)
            {
                if (string.IsNullOrEmpty(entry.Name)) continue;
                string destPath = Path.GetFullPath(Path.Combine(packDir, entry.FullName));
                if (!destPath.StartsWith(fullPack + Path.DirectorySeparatorChar, StringComparison.OrdinalIgnoreCase))
                    continue;
                Directory.CreateDirectory(Path.GetDirectoryName(destPath)!);
                entry.ExtractToFile(destPath, overwrite: true);
            }
        }

        string? preset = Directory.EnumerateFiles(packDir, "*.*", SearchOption.AllDirectories)
            .Where(f => f.EndsWith(".slangp", StringComparison.OrdinalIgnoreCase) || f.EndsWith(".glslp", StringComparison.OrdinalIgnoreCase))
            .OrderBy(f => f.Length)
            .FirstOrDefault();

        if (preset != null)
        {
            UpdatePresetOptions(preset, filterLinear, scaleFactor);
            return preset;
        }

        string? shader = Directory.EnumerateFiles(packDir, "*.*", SearchOption.AllDirectories)
            .Where(f => f.EndsWith(".slang", StringComparison.OrdinalIgnoreCase) || f.EndsWith(".glsl", StringComparison.OrdinalIgnoreCase))
            .OrderBy(f => f.Length)
            .FirstOrDefault();

        if (shader != null)
        {
            string wrapper = Path.Combine(Path.GetDirectoryName(shader)!, Path.GetFileNameWithoutExtension(shader) + ".slangp");
            WriteSinglePassPreset(wrapper, Path.GetFileName(shader), filterLinear, scaleFactor);
            return wrapper;
        }

        return null;
    }

    private static void WriteSinglePassPreset(string presetPath, string shaderFileName, bool filterLinear, int scaleFactor)
    {
        string scaleType = scaleFactor >= 1 && scaleFactor <= 4 ? "source" : "viewport";
        string scaleVal = scaleFactor >= 1 && scaleFactor <= 4 ? $"{scaleFactor}.0" : "1.0";
        string content = string.Join('\n',
            "shaders = \"1\"",
            $"shader0 = \"{shaderFileName}\"",
            $"filter_linear0 = \"{(filterLinear ? "true" : "false")}\"",
            $"scale_type0 = \"{scaleType}\"",
            $"scale0 = \"{scaleVal}\""
        ) + "\n";
        File.WriteAllText(presetPath, content, Encoding.UTF8);
    }

    private static string UpsertPresetOptions(string text, string? overrideShader0, bool filterLinear, int scaleFactor)
    {
        string scaleType = scaleFactor >= 1 && scaleFactor <= 4 ? "source" : "viewport";
        string scaleVal = scaleFactor >= 1 && scaleFactor <= 4 ? $"{scaleFactor}.0" : "1.0";
        var updates = new Dictionary<string, string>(StringComparer.OrdinalIgnoreCase)
        {
            ["filter_linear0"] = filterLinear ? "true" : "false",
            ["scale_type0"] = scaleType,
            ["scale0"] = scaleVal,
        };
        if (!string.IsNullOrWhiteSpace(overrideShader0))
        {
            updates["shader0"] = overrideShader0;
        }

        var lines = text.Replace("\r\n", "\n").Split('\n').ToList();
        var seen = new HashSet<string>(StringComparer.OrdinalIgnoreCase);

        for (int i = 0; i < lines.Count; i++)
        {
            string trimmed = lines[i].Trim();
            int eq = trimmed.IndexOf('=');
            if (eq <= 0 || trimmed.StartsWith('#')) continue;
            string key = trimmed[..eq].Trim();
            if (updates.TryGetValue(key, out string? newVal))
            {
                lines[i] = $"{key} = \"{newVal}\"";
                seen.Add(key);
            }
        }

        foreach (var kv in updates)
        {
            if (!seen.Contains(kv.Key))
            {
                lines.Add($"{kv.Key} = \"{kv.Value}\"");
            }
        }

        return string.Join('\n', lines).TrimEnd() + "\n";
    }

    private static string ResolveRelativePass(string presetPath, string rawPassPath)
    {
        if (string.IsNullOrWhiteSpace(rawPassPath)) return string.Empty;
        string cleaned = rawPassPath.Trim().Trim('"', '\'').Replace('/', Path.DirectorySeparatorChar);
        if (Path.IsPathRooted(cleaned) && File.Exists(cleaned)) return cleaned;
        string baseDir = Path.GetDirectoryName(presetPath) ?? StormSpectrumPaths.CustomShadersDirectory;
        string combined = Path.GetFullPath(Path.Combine(baseDir, cleaned));
        if (File.Exists(combined)) return combined;
        string builtIn = Path.Combine(AppContext.BaseDirectory, "shaders", Path.GetFileName(cleaned));
        return File.Exists(builtIn) ? builtIn : combined;
    }

    private static Dictionary<string, string> ParseIni(string text)
    {
        var map = new Dictionary<string, string>(StringComparer.OrdinalIgnoreCase);
        foreach (string rawLine in text.Replace("\r\n", "\n").Split('\n'))
        {
            string line = LineCommentRegex().Replace(rawLine, string.Empty).Trim();
            if (string.IsNullOrEmpty(line) || line.StartsWith('#')) continue;
            int eq = line.IndexOf('=');
            if (eq <= 0) continue;
            string k = line[..eq].Trim();
            string v = line[(eq + 1)..].Trim().Trim('"', '\'');
            map[k] = v;
        }
        return map;
    }

    private static bool ParseBool(string? raw, bool def)
    {
        if (string.IsNullOrWhiteSpace(raw)) return def;
        return raw.Trim().ToLowerInvariant() switch
        {
            "true" or "1" or "yes" or "on" => true,
            "false" or "0" or "no" or "off" => false,
            _ => def,
        };
    }
}
