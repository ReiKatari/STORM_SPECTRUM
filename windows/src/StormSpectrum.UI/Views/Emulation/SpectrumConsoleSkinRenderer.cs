// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using System.Collections.Concurrent;
using System.Text.Json;
using Avalonia;
using Avalonia.Media.Imaging;
using Avalonia.Platform;
using SkiaSharp;
using StormSpectrum.Core.Configuration;
using StormSpectrum.Core.Native;
using StormSpectrum.Core.Paths;
using StormSpectrum.Core.Systems;
using StormSpectrum.UI.Common;

namespace StormSpectrum.UI.Views.Emulation;

public enum SpectrumShellForm
{
    Rubber48K = 0,
    Toastrack128 = 1,
    AmstradPlus2 = 2,
    AmstradPlus3 = 3,
    TimexSilver = 4,
    NextDesktop = 5,
    SovietClone = 6,
    Zx80Wedge = 7,
    Zx81Membrane = 8,
    SinclairQl = 9,
    SamCoupe = 10,
    JupiterAce = 11,
    AuroraNeon = 12,
}

public enum StudioBezelStyle
{
    None = 0,
    HardwareBezel = 1,
    CrtMonitorBezel = 2,
    NeonPillarBezel = 3,
    CustomBezel = 4,
}

public sealed record SpectrumSkinPalette(
    SpectrumConsoleSkin Skin,
    string DisplayName,
    StormSpectrumSystem System,
    SKColor BodyTop,
    SKColor BodyBottom,
    SKColor BezelOuter,
    SKColor BezelInner,
    SKColor AccentColor,
    SKColor SecondaryTrim,
    SKColor TextColor,
    SKColor PowerLedColor,
    SpectrumShellForm Form,
    bool HasRainbowStripe,
    bool IsTranslucent,
    bool IsMetallic,
    string BrandTitle,
    StudioBezelStyle BezelStyle = StudioBezelStyle.None,
    string Subtitle = ""
)
{
    public bool IsStudioBezel => BezelStyle is StudioBezelStyle.HardwareBezel or StudioBezelStyle.CrtMonitorBezel or StudioBezelStyle.NeonPillarBezel;
}

/// <summary>
/// SkiaSharp procedural 3D hardware chassis and Studio Bezel renderer for ALL 64 built-in
/// skins &amp; bezels (34 3D shells + 30 Studio Bezels) plus custom PNG/WebP bezel import
/// with automatic transparent aperture detection across all 10 STORM SPECTRUM platforms.
/// </summary>
public static class SpectrumConsoleSkinRenderer
{
    private sealed record CachedBezelEntry(long LastWriteTicks, SKBitmap Bitmap, SKRect? Cutout);

    private sealed record BezelManifestEntry(
        string Id,
        string AssetFile,
        string PortraitAssetFile,
        float CutoutLeft,
        float CutoutTop,
        float CutoutRight,
        float CutoutBottom,
        float PortraitCutoutLeft,
        float PortraitCutoutTop,
        float PortraitCutoutRight,
        float PortraitCutoutBottom);

    private static readonly ConcurrentDictionary<string, CachedBezelEntry> s_customBezelCache = new(StringComparer.OrdinalIgnoreCase);
    private static readonly ConcurrentDictionary<string, SKBitmap?> s_studioBezelCache = new(StringComparer.OrdinalIgnoreCase);
    private static readonly Lazy<Dictionary<string, BezelManifestEntry>> s_bezelManifest = new(LoadBezelManifest);

    private static string PlatformBezelKey(StormSpectrumSystem system) => system switch
    {
        StormSpectrumSystem.ZxSpectrum => "zx_spectrum",
        StormSpectrumSystem.ZxSpectrumNext => "zx_spectrum_next",
        StormSpectrumSystem.Pentagon => "zx_spectrum",
        StormSpectrumSystem.Scorpion => "zx_spectrum",
        StormSpectrumSystem.AtmTurbo => "zx_spectrum",
        StormSpectrumSystem.Zx80 => "zx80",
        StormSpectrumSystem.Zx81 => "zx81",
        StormSpectrumSystem.SinclairQl => "sinclair_ql",
        StormSpectrumSystem.SamCoupe => "sam_coupe",
        StormSpectrumSystem.JupiterAce => "jupiter_ace",
        _ => "zx_spectrum",
    };

    private static string StudioBezelStyleKey(StudioBezelStyle style) => style switch
    {
        StudioBezelStyle.HardwareBezel => "hardware_art",
        StudioBezelStyle.CrtMonitorBezel => "super_border",
        StudioBezelStyle.NeonPillarBezel => "cyber_arcade",
        _ => string.Empty,
    };

    private static Dictionary<string, BezelManifestEntry> LoadBezelManifest()
    {
        var map = new Dictionary<string, BezelManifestEntry>(StringComparer.OrdinalIgnoreCase);
        try
        {
            string manifestPath = Path.Combine(AppContext.BaseDirectory, "assets", "bezels", "bezel_manifest.json");
            if (!File.Exists(manifestPath)) return map;
            using var stream = File.OpenRead(manifestPath);
            using var doc = JsonDocument.Parse(stream);
            if (!doc.RootElement.TryGetProperty("bezels", out var arr) || arr.ValueKind != JsonValueKind.Array)
                return map;

            static float ReadFrac(JsonElement el, string primary, string fallback, float defVal, float min, float max)
            {
                if (el.TryGetProperty(primary, out var p1) && p1.TryGetDouble(out double d1))
                    return Math.Clamp((float)d1, min, max);
                if (el.TryGetProperty(fallback, out var p2) && p2.TryGetDouble(out double d2))
                    return Math.Clamp((float)d2, min, max);
                return defVal;
            }

            foreach (var el in arr.EnumerateArray())
            {
                if (!el.TryGetProperty("id", out var idEl)) continue;
                string id = (idEl.GetString() ?? string.Empty).Trim();
                if (string.IsNullOrEmpty(id)) continue;
                string assetFile = el.TryGetProperty("assetFile", out var afEl)
                    ? (afEl.GetString() ?? $"{id}.webp").Trim()
                    : $"{id}.webp";
                string portraitFile = el.TryGetProperty("portraitAssetFile", out var pafEl)
                    ? (pafEl.GetString() ?? $"{id}_portrait.webp").Trim()
                    : $"{id}_portrait.webp";
                map[id] = new BezelManifestEntry(
                    Id: id,
                    AssetFile: assetFile,
                    PortraitAssetFile: portraitFile,
                    CutoutLeft: ReadFrac(el, "cutoutLeft", "screenLeft", 0.1719f, 0.02f, 0.45f),
                    CutoutTop: ReadFrac(el, "cutoutTop", "screenTop", 0.0622f, 0.0f, 0.35f),
                    CutoutRight: ReadFrac(el, "cutoutRight", "screenRight", 0.8281f, 0.55f, 0.98f),
                    CutoutBottom: ReadFrac(el, "cutoutBottom", "screenBottom", 0.9378f, 0.65f, 1.0f),
                    PortraitCutoutLeft: ReadFrac(el, "portraitCutoutLeft", "portraitScreenLeft", 0.0597f, 0.01f, 0.35f),
                    PortraitCutoutTop: ReadFrac(el, "portraitCutoutTop", "portraitScreenTop", 0.17f, 0.02f, 0.45f),
                    PortraitCutoutRight: ReadFrac(el, "portraitCutoutRight", "portraitScreenRight", 0.9403f, 0.65f, 0.99f),
                    PortraitCutoutBottom: ReadFrac(el, "portraitCutoutBottom", "portraitScreenBottom", 0.4675f, 0.30f, 0.85f));
            }
        }
        catch
        {
        }
        return map;
    }

    private static BezelManifestEntry? TryGetBezelManifestEntry(StormSpectrumSystem system, StudioBezelStyle style)
    {
        string styleKey = StudioBezelStyleKey(style);
        if (string.IsNullOrEmpty(styleKey)) return null;
        string platformKey = PlatformBezelKey(system);
        var manifest = s_bezelManifest.Value;
        if (manifest.TryGetValue($"{platformKey}__{styleKey}", out var platEntry)) return platEntry;
        if (manifest.TryGetValue(styleKey, out var baseEntry)) return baseEntry;
        return null;
    }

    private static SKBitmap? DecodeWebpCapped(string path, int maxTargetDim)
    {
        try
        {
            using var codec = SKCodec.Create(path);
            if (codec != null)
            {
                var info = codec.Info;
                if (info.Width <= 0 || info.Height <= 0) return null;
                int cap = Math.Clamp(maxTargetDim, 256, 2048);
                int maxSrc = Math.Max(info.Width, info.Height);
                var targetSize = maxSrc > cap
                    ? codec.GetScaledDimensions((float)cap / maxSrc)
                    : new SKSizeI(info.Width, info.Height);
                var dstInfo = new SKImageInfo(
                    Math.Max(1, targetSize.Width),
                    Math.Max(1, targetSize.Height),
                    SKColorType.Bgra8888,
                    SKAlphaType.Premul);
                return SKBitmap.Decode(codec, dstInfo);
            }
            return SKBitmap.Decode(path);
        }
        catch
        {
            return null;
        }
    }

    private static SKBitmap? LoadBundledStudioBezel(
        StormSpectrumSystem system,
        StudioBezelStyle style,
        bool isPortrait,
        int maxTargetDim,
        out BezelManifestEntry? manifestEntry)
    {
        manifestEntry = TryGetBezelManifestEntry(system, style);
        string styleKey = StudioBezelStyleKey(style);
        if (string.IsNullOrEmpty(styleKey)) return null;
        string platformKey = PlatformBezelKey(system);
        int bucket = maxTargetDim <= 384 ? 384 : (maxTargetDim <= 1024 ? 1024 : 1920);
        string cacheKey = $"{platformKey}/{styleKey}/{(isPortrait ? "port" : "land")}/{bucket}";
        var entryCopy = manifestEntry;
        return s_studioBezelCache.GetOrAdd(cacheKey, _ =>
        {
            string bezelRoot = Path.Combine(AppContext.BaseDirectory, "assets", "bezels");
            var candidates = new List<string>(10);
            void AddRel(string? rel)
            {
                if (string.IsNullOrWhiteSpace(rel)) return;
                string norm = rel.Replace('/', Path.DirectorySeparatorChar).Replace('\\', Path.DirectorySeparatorChar);
                string full = Path.Combine(bezelRoot, norm);
                if (!candidates.Contains(full, StringComparer.OrdinalIgnoreCase))
                    candidates.Add(full);
            }

            if (isPortrait)
            {
                AddRel(Path.Combine(platformKey, styleKey + "_portrait.webp"));
                AddRel(entryCopy?.PortraitAssetFile);
                AddRel(Path.Combine(platformKey, styleKey + ".webp"));
                AddRel(entryCopy?.AssetFile);
                AddRel(styleKey + "_portrait.webp");
                AddRel(styleKey + ".webp");
            }
            else
            {
                AddRel(Path.Combine(platformKey, styleKey + "_landscape.webp"));
                AddRel(Path.Combine(platformKey, styleKey + ".webp"));
                AddRel(entryCopy?.AssetFile);
                AddRel(styleKey + "_landscape.webp");
                AddRel(styleKey + ".webp");
            }

            foreach (string path in candidates)
            {
                if (!File.Exists(path)) continue;
                var bmp = DecodeWebpCapped(path, bucket);
                if (bmp != null && bmp.Width > 0 && bmp.Height > 0) return bmp;
                bmp?.Dispose();
            }
            return null;
        });
    }

    public static readonly IReadOnlyList<SpectrumSkinPalette> AllPalettes =
    [
        // Sinclair ZX Spectrum (1..12)
        new(SpectrumConsoleSkin.ZxSpectrum16KRubber, "ZX Spectrum 16K (Rubber)", StormSpectrumSystem.ZxSpectrum, SKColor.Parse("#1F2026"), SKColor.Parse("#0D0E12"), SKColor.Parse("#343742"), SKColor.Parse("#111319"), SKColor.Parse("#06B6D4"), SKColor.Parse("#EC4899"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#EF4444"), SpectrumShellForm.Rubber48K, true, false, false, "SINCLAIR ZX SPECTRUM 16K", Subtitle: "16K RUBBER"),
        new(SpectrumConsoleSkin.ZxSpectrum48KClassic, "ZX Spectrum 48K (Rainbow)", StormSpectrumSystem.ZxSpectrum, SKColor.Parse("#1A1B20"), SKColor.Parse("#0A0B0F"), SKColor.Parse("#2D303A"), SKColor.Parse("#101218"), SKColor.Parse("#EC4899"), SKColor.Parse("#22C55E"), SKColor.Parse("#FFFFFF"), SKColor.Parse("#EF4444"), SpectrumShellForm.Rubber48K, true, false, false, "SINCLAIR ZX SPECTRUM 48K", Subtitle: "48K CLASSIC"),
        new(SpectrumConsoleSkin.ZxSpectrum48KPlus, "ZX Spectrum 48K+", StormSpectrumSystem.ZxSpectrum, SKColor.Parse("#202229"), SKColor.Parse("#0E1015"), SKColor.Parse("#393D49"), SKColor.Parse("#12141C"), SKColor.Parse("#EF4444"), SKColor.Parse("#3B82F6"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#EF4444"), SpectrumShellForm.Toastrack128, true, false, false, "SINCLAIR ZX SPECTRUM +", Subtitle: "48K PLUS"),
        new(SpectrumConsoleSkin.ZxSpectrum128KToastrack, "ZX Spectrum 128K Toastrack", StormSpectrumSystem.ZxSpectrum, SKColor.Parse("#1D1F27"), SKColor.Parse("#0B0D12"), SKColor.Parse("#383D4A"), SKColor.Parse("#11131A"), SKColor.Parse("#E11D48"), SKColor.Parse("#06B6D4"), SKColor.Parse("#FFFFFF"), SKColor.Parse("#EF4444"), SpectrumShellForm.Toastrack128, true, false, false, "ZX SPECTRUM 128K", Subtitle: "TOASTRACK"),
        new(SpectrumConsoleSkin.ZxSpectrumPlus2Grey, "ZX Spectrum +2 (Grey)", StormSpectrumSystem.ZxSpectrum, SKColor.Parse("#6F7480"), SKColor.Parse("#484C56"), SKColor.Parse("#363A44"), SKColor.Parse("#181A20"), SKColor.Parse("#EC4899"), SKColor.Parse("#22C55E"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#EF4444"), SpectrumShellForm.AmstradPlus2, true, false, false, "ZX SPECTRUM +2", Subtitle: "DATACORDER"),
        new(SpectrumConsoleSkin.ZxSpectrumPlus2ABlack, "ZX Spectrum +2A / +2B", StormSpectrumSystem.ZxSpectrum, SKColor.Parse("#212329"), SKColor.Parse("#101116"), SKColor.Parse("#363944"), SKColor.Parse("#121318"), SKColor.Parse("#EC4899"), SKColor.Parse("#FACC15"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#EF4444"), SpectrumShellForm.AmstradPlus2, true, false, false, "ZX SPECTRUM +2A", Subtitle: "128K +2A"),
        new(SpectrumConsoleSkin.ZxSpectrumPlus3Disk, "ZX Spectrum +3 (3\" FDD)", StormSpectrumSystem.ZxSpectrum, SKColor.Parse("#1B1C22"), SKColor.Parse("#0C0D11"), SKColor.Parse("#323540"), SKColor.Parse("#101116"), SKColor.Parse("#EC4899"), SKColor.Parse("#3B82F6"), SKColor.Parse("#FFFFFF"), SKColor.Parse("#22C55E"), SpectrumShellForm.AmstradPlus3, true, false, false, "ZX SPECTRUM +3", Subtitle: "3\" DISK DRIVE"),
        new(SpectrumConsoleSkin.ZxSpectrumPlus3E, "ZX Spectrum +3e Enhanced", StormSpectrumSystem.ZxSpectrum, SKColor.Parse("#242834"), SKColor.Parse("#11131B"), SKColor.Parse("#3D4457"), SKColor.Parse("#141722"), SKColor.Parse("#06B6D4"), SKColor.Parse("#FACC15"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#22C55E"), SpectrumShellForm.AmstradPlus3, true, false, false, "ZX SPECTRUM +3e", Subtitle: "IDE ROM"),
        new(SpectrumConsoleSkin.ZxSpectrumSeHarlequin, "ZX Spectrum SE Harlequin", StormSpectrumSystem.ZxSpectrum, SKColor.Parse("#2C1E3E"), SKColor.Parse("#140D20"), SKColor.Parse("#4C326B"), SKColor.Parse("#181026"), SKColor.Parse("#A855F7"), SKColor.Parse("#00E5FF"), SKColor.Parse("#F3E8FF"), SKColor.Parse("#A855F7"), SpectrumShellForm.Toastrack128, true, true, false, "ZX SPECTRUM SE", Subtitle: "TRANSLUCENT"),
        new(SpectrumConsoleSkin.TimexTc2048, "Timex Computer TC2048", StormSpectrumSystem.ZxSpectrum, SKColor.Parse("#D0D4DC"), SKColor.Parse("#8E96A4"), SKColor.Parse("#383E4A"), SKColor.Parse("#1A1E26"), SKColor.Parse("#EF4444"), SKColor.Parse("#3B82F6"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#EF4444"), SpectrumShellForm.TimexSilver, false, false, true, "TIMEX TC2048", Subtitle: "PORTUGAL SILVER"),
        new(SpectrumConsoleSkin.TimexTc2068, "Timex Computer TC2068", StormSpectrumSystem.ZxSpectrum, SKColor.Parse("#D6DAE2"), SKColor.Parse("#9AA2B0"), SKColor.Parse("#333945"), SKColor.Parse("#161A22"), SKColor.Parse("#10B981"), SKColor.Parse("#F59E0B"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#22C55E"), SpectrumShellForm.TimexSilver, false, false, true, "TIMEX TC2068", Subtitle: "COLOR 64K"),
        new(SpectrumConsoleSkin.TimexTs2068, "Timex Sinclair TS2068", StormSpectrumSystem.ZxSpectrum, SKColor.Parse("#363B45"), SKColor.Parse("#1C1F26"), SKColor.Parse("#525866"), SKColor.Parse("#16181F"), SKColor.Parse("#F59E0B"), SKColor.Parse("#38BDF8"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#EF4444"), SpectrumShellForm.TimexSilver, false, false, true, "TIMEX SINCLAIR 2068", Subtitle: "AY + CARTRIDGE"),

        // ZX Spectrum Next (13..15)
        new(SpectrumConsoleSkin.ZxNextIssue2, "ZX Spectrum Next Issue 2", StormSpectrumSystem.ZxSpectrumNext, SKColor.Parse("#161922"), SKColor.Parse("#080A0F"), SKColor.Parse("#06B6D4"), SKColor.Parse("#0D1018"), SKColor.Parse("#EC4899"), SKColor.Parse("#06B6D4"), SKColor.Parse("#E0F2FE"), SKColor.Parse("#06B6D4"), SpectrumShellForm.NextDesktop, true, false, false, "ZX SPECTRUM NEXT", Subtitle: "ISSUE 2 Z80N"),
        new(SpectrumConsoleSkin.ZxNextIssue4, "ZX Spectrum Next Issue 4", StormSpectrumSystem.ZxSpectrumNext, SKColor.Parse("#131D29"), SKColor.Parse("#070B12"), SKColor.Parse("#22D3EE"), SKColor.Parse("#0A1019"), SKColor.Parse("#22D3EE"), SKColor.Parse("#F59E0B"), SKColor.Parse("#ECFEFF"), SKColor.Parse("#22D3EE"), SpectrumShellForm.NextDesktop, true, false, true, "ZX NEXT ISSUE 4", Subtitle: "Z80N 28MHz"),
        new(SpectrumConsoleSkin.ZxNextNGoPurple, "ZX Next N-GO Translucent", StormSpectrumSystem.ZxSpectrumNext, SKColor.Parse("#4C1D95"), SKColor.Parse("#230D4A"), SKColor.Parse("#A855F7"), SKColor.Parse("#140829"), SKColor.Parse("#C084FC"), SKColor.Parse("#22D3EE"), SKColor.Parse("#F3E8FF"), SKColor.Parse("#22D3EE"), SpectrumShellForm.NextDesktop, true, true, false, "ZX NEXT N-GO", Subtitle: "FPGA BOARD"),

        // Pentagon (16..18)
        new(SpectrumConsoleSkin.Pentagon128Ivory, "Pentagon 128 Classic Ivory", StormSpectrumSystem.Pentagon, SKColor.Parse("#DDD8C8"), SKColor.Parse("#ADA693"), SKColor.Parse("#555966"), SKColor.Parse("#1F222A"), SKColor.Parse("#F59E0B"), SKColor.Parse("#B91C1C"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#22C55E"), SpectrumShellForm.SovietClone, false, false, false, "PENTAGON 128K", Subtitle: "BETA DISK TR-DOS"),
        new(SpectrumConsoleSkin.Pentagon512Slate, "Pentagon 512 Industrial", StormSpectrumSystem.Pentagon, SKColor.Parse("#475569"), SKColor.Parse("#1E293B"), SKColor.Parse("#64748B"), SKColor.Parse("#0F172A"), SKColor.Parse("#38BDF8"), SKColor.Parse("#F59E0B"), SKColor.Parse("#F1F5F9"), SKColor.Parse("#38BDF8"), SpectrumShellForm.SovietClone, false, false, true, "PENTAGON 512", Subtitle: "512K AY-3-8910"),
        new(SpectrumConsoleSkin.Pentagon1024Turbo, "Pentagon 1024SL Turbo", StormSpectrumSystem.Pentagon, SKColor.Parse("#1E2235"), SKColor.Parse("#0C0E18"), SKColor.Parse("#F59E0B"), SKColor.Parse("#0F121D"), SKColor.Parse("#F59E0B"), SKColor.Parse("#EF4444"), SKColor.Parse("#FEF3C7"), SKColor.Parse("#F59E0B"), SpectrumShellForm.SovietClone, false, false, false, "PENTAGON 1024SL", Subtitle: "7MHz TURBO"),

        // Scorpion (19..20)
        new(SpectrumConsoleSkin.ScorpionZs256Steel, "Scorpion ZS-256 Steel", StormSpectrumSystem.Scorpion, SKColor.Parse("#4B5563"), SKColor.Parse("#1F2937"), SKColor.Parse("#9CA3AF"), SKColor.Parse("#111827"), SKColor.Parse("#EF4444"), SKColor.Parse("#F59E0B"), SKColor.Parse("#F9FAFB"), SKColor.Parse("#EF4444"), SpectrumShellForm.SovietClone, false, false, true, "SCORPION ZS-256", Subtitle: "PROFI ROM"),
        new(SpectrumConsoleSkin.ScorpionTurboObsidian, "Scorpion ZS-256 Turbo+", StormSpectrumSystem.Scorpion, SKColor.Parse("#20181B"), SKColor.Parse("#0C090A"), SKColor.Parse("#DC2626"), SKColor.Parse("#130E10"), SKColor.Parse("#F87171"), SKColor.Parse("#FBBF24"), SKColor.Parse("#FEF2F2"), SKColor.Parse("#EF4444"), SpectrumShellForm.SovietClone, false, false, false, "SCORPION TURBO+", Subtitle: "GMX 7MHz"),

        // ATM Turbo (21..22)
        new(SpectrumConsoleSkin.AtmTurbo1Beige, "ATM Turbo 1 Moscow Beige", StormSpectrumSystem.AtmTurbo, SKColor.Parse("#D6CEB8"), SKColor.Parse("#9E957D"), SKColor.Parse("#4E5649"), SKColor.Parse("#1B1F19"), SKColor.Parse("#10B981"), SKColor.Parse("#D97706"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#22C55E"), SpectrumShellForm.SovietClone, false, false, false, "ATM TURBO 1", Subtitle: "MOSCOW 1991"),
        new(SpectrumConsoleSkin.AtmTurbo2Plus, "ATM Turbo 2+ Graphite", StormSpectrumSystem.AtmTurbo, SKColor.Parse("#232B2E"), SKColor.Parse("#101416"), SKColor.Parse("#10B981"), SKColor.Parse("#0D1214"), SKColor.Parse("#34D399"), SKColor.Parse("#06B6D4"), SKColor.Parse("#ECFDF5"), SKColor.Parse("#10B981"), SpectrumShellForm.SovietClone, false, false, true, "ATM TURBO 2+", Subtitle: "EGA + COVOX"),

        // ZX80 & ZX81 (23..26)
        new(SpectrumConsoleSkin.Zx80ClassicWhite, "Sinclair ZX80 White Wedge", StormSpectrumSystem.Zx80, SKColor.Parse("#F1F5F9"), SKColor.Parse("#CBD5E1"), SKColor.Parse("#334155"), SKColor.Parse("#1E293B"), SKColor.Parse("#0EA5E9"), SKColor.Parse("#475569"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#EF4444"), SpectrumShellForm.Zx80Wedge, false, false, false, "SINCLAIR ZX80", Subtitle: "1980 WEDGE"),
        new(SpectrumConsoleSkin.Zx81MatteBlack, "Sinclair ZX81 Matte Black", StormSpectrumSystem.Zx81, SKColor.Parse("#1E2026"), SKColor.Parse("#0C0D10"), SKColor.Parse("#475569"), SKColor.Parse("#111317"), SKColor.Parse("#EF4444"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#EF4444"), SpectrumShellForm.Zx81Membrane, false, false, false, "SINCLAIR ZX81", Subtitle: "1981 MEMBRANE"),
        new(SpectrumConsoleSkin.TimexTs1000Charcoal, "Timex Sinclair 1000", StormSpectrumSystem.Zx81, SKColor.Parse("#2A2D35"), SKColor.Parse("#13151A"), SKColor.Parse("#64748B"), SKColor.Parse("#16181F"), SKColor.Parse("#94A3B8"), SKColor.Parse("#EF4444"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#EF4444"), SpectrumShellForm.Zx81Membrane, false, false, false, "TIMEX SINCLAIR 1000", Subtitle: "2KB USA"),
        new(SpectrumConsoleSkin.TimexTs1500Silver, "Timex Sinclair 1500 Silver", StormSpectrumSystem.Zx81, SKColor.Parse("#CBD5E1"), SKColor.Parse("#94A3B8"), SKColor.Parse("#334155"), SKColor.Parse("#181E29"), SKColor.Parse("#3B82F6"), SKColor.Parse("#1E293B"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#EF4444"), SpectrumShellForm.Zx80Wedge, false, false, true, "TIMEX SINCLAIR 1500", Subtitle: "16KB SILVER"),

        // Sinclair QL (27..28)
        new(SpectrumConsoleSkin.SinclairQlBlack, "Sinclair QL Microdrive", StormSpectrumSystem.SinclairQl, SKColor.Parse("#1C1F26"), SKColor.Parse("#0B0C10"), SKColor.Parse("#3B82F6"), SKColor.Parse("#10131A"), SKColor.Parse("#3B82F6"), SKColor.Parse("#EF4444"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#22C55E"), SpectrumShellForm.SinclairQl, false, false, false, "SINCLAIR QL", Subtitle: "68008 MICRODRIVE"),
        new(SpectrumConsoleSkin.SinclairQlGoldCard, "Sinclair QL Gold Card 68K", StormSpectrumSystem.SinclairQl, SKColor.Parse("#242018"), SKColor.Parse("#0F0D09"), SKColor.Parse("#D4AF37"), SKColor.Parse("#15120B"), SKColor.Parse("#F59E0B"), SKColor.Parse("#3B82F6"), SKColor.Parse("#FEF3C7"), SKColor.Parse("#F59E0B"), SpectrumShellForm.SinclairQl, false, false, true, "SINCLAIR QL GOLD", Subtitle: "4MB TURBO"),

        // MGT SAM Coupe (29..30)
        new(SpectrumConsoleSkin.SamCoupe256K, "MGT SAM Coupe 256K", StormSpectrumSystem.SamCoupe, SKColor.Parse("#3A3D4A"), SKColor.Parse("#1E2028"), SKColor.Parse("#6366F1"), SKColor.Parse("#14161D"), SKColor.Parse("#818CF8"), SKColor.Parse("#F43F5E"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#22C55E"), SpectrumShellForm.SamCoupe, false, false, false, "MGT SAM COUPE", Subtitle: "256K SAA1099"),
        new(SpectrumConsoleSkin.SamCoupe512K, "MGT SAM Coupe 512K Elite", StormSpectrumSystem.SamCoupe, SKColor.Parse("#2A2442"), SKColor.Parse("#130F21"), SKColor.Parse("#8B5CF6"), SKColor.Parse("#120E1E"), SKColor.Parse("#A78BFA"), SKColor.Parse("#22D3EE"), SKColor.Parse("#F3E8FF"), SKColor.Parse("#A78BFA"), SpectrumShellForm.SamCoupe, false, false, true, "SAM COUPE 512K", Subtitle: "6MHz Z80B"),

        // Jupiter Ace (31..32)
        new(SpectrumConsoleSkin.JupiterAce3K, "Jupiter Ace 3K Forth", StormSpectrumSystem.JupiterAce, SKColor.Parse("#E2E8F0"), SKColor.Parse("#B4BECB"), SKColor.Parse("#14B8A6"), SKColor.Parse("#132022"), SKColor.Parse("#14B8A6"), SKColor.Parse("#0F172A"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#14B8A6"), SpectrumShellForm.JupiterAce, false, false, false, "JUPITER ACE", Subtitle: "FORTH 3K"),
        new(SpectrumConsoleSkin.JupiterAce4000, "Jupiter Ace 4000", StormSpectrumSystem.JupiterAce, SKColor.Parse("#C9C3B4"), SKColor.Parse("#918A79"), SKColor.Parse("#475569"), SKColor.Parse("#1C1E22"), SKColor.Parse("#0EA5E9"), SKColor.Parse("#14B8A6"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#22C55E"), SpectrumShellForm.JupiterAce, false, false, false, "JUPITER ACE 4000", Subtitle: "RUGGEDIZED"),

        // STORM Aurora Editions (33..34)
        new(SpectrumConsoleSkin.StormAuroraSpectrum, "STORM AURORA SPECTRUM", StormSpectrumSystem.ZxSpectrum, SKColor.Parse("#0E1526"), SKColor.Parse("#050810"), SKColor.Parse("#00E5FF"), SKColor.Parse("#070A12"), SKColor.Parse("#00E5FF"), SKColor.Parse("#EC4899"), SKColor.Parse("#E0F2FE"), SKColor.Parse("#00E5FF"), SpectrumShellForm.AuroraNeon, true, false, false, "STORM SPECTRUM AURORA", Subtitle: "AURORA OLED"),
        new(SpectrumConsoleSkin.StormAuroraCyberNext, "STORM AURORA CYBER NEXT", StormSpectrumSystem.ZxSpectrumNext, SKColor.Parse("#150B29"), SKColor.Parse("#060312"), SKColor.Parse("#A855F7"), SKColor.Parse("#090516"), SKColor.Parse("#A855F7"), SKColor.Parse("#FACC15"), SKColor.Parse("#F3E8FF"), SKColor.Parse("#A855F7"), SpectrumShellForm.AuroraNeon, true, true, false, "STORM NEXT CYBER", Subtitle: "Z80N CYBER"),

        // Expanded 3D Hardware + STORM STYLE Editions (10+ per all 10 platforms)
        new(SpectrumConsoleSkin.ZxNextIssue1White, "ZX Spectrum Next Issue 1 White", StormSpectrumSystem.ZxSpectrumNext, SKColor.Parse("#E2E8F0"), SKColor.Parse("#B4BECB"), SKColor.Parse("#0EA5E9"), SKColor.Parse("#1A2230"), SKColor.Parse("#0284C7"), SKColor.Parse("#EC4899"), SKColor.Parse("#0F172A"), SKColor.Parse("#0284C7"), SpectrumShellForm.NextDesktop, true, false, false, "ZX NEXT ISSUE 1", Subtitle: "CLASSIC WHITE"),
        new(SpectrumConsoleSkin.ZxNextObsidianCnc, "ZX Spectrum Next Obsidian CNC", StormSpectrumSystem.ZxSpectrumNext, SKColor.Parse("#14161A"), SKColor.Parse("#050608"), SKColor.Parse("#4B5563"), SKColor.Parse("#090A0D"), SKColor.Parse("#E5E7EB"), SKColor.Parse("#6B7280"), SKColor.Parse("#F9FAFB"), SKColor.Parse("#22C55E"), SpectrumShellForm.NextDesktop, false, false, true, "ZX NEXT OBSIDIAN", Subtitle: "CNC ALUMINUM"),
        new(SpectrumConsoleSkin.ZxNextNeonEdition, "ZX Spectrum Next Neon Turbo", StormSpectrumSystem.ZxSpectrumNext, SKColor.Parse("#140D29"), SKColor.Parse("#060412"), SKColor.Parse("#A855F7"), SKColor.Parse("#090714"), SKColor.Parse("#00E5FF"), SKColor.Parse("#A855F7"), SKColor.Parse("#F3E8FF"), SKColor.Parse("#00E5FF"), SpectrumShellForm.AuroraNeon, false, false, false, "SPECTRUM NEXT NEON", Subtitle: "Z80N TURBO"),
        new(SpectrumConsoleSkin.ZxNextDeveloperAmber, "ZX Next Developer Amber", StormSpectrumSystem.ZxSpectrumNext, SKColor.Parse("#292117"), SKColor.Parse("#120D08"), SKColor.Parse("#F59E0B"), SKColor.Parse("#1A140B"), SKColor.Parse("#F59E0B"), SKColor.Parse("#FDE047"), SKColor.Parse("#FEF3C7"), SKColor.Parse("#F59E0B"), SpectrumShellForm.NextDesktop, false, false, true, "ZX NEXT DEVKIT", Subtitle: "AMBER Z80N"),
        new(SpectrumConsoleSkin.ZxNextCrystalTeal, "ZX Next Crystal Teal", StormSpectrumSystem.ZxSpectrumNext, SKColor.Parse("#134E4A"), SKColor.Parse("#072523"), SKColor.Parse("#2DD4BF"), SKColor.Parse("#0A1E1C"), SKColor.Parse("#14B8A6"), SKColor.Parse("#38BDF8"), SKColor.Parse("#CCFBF1"), SKColor.Parse("#2DD4BF"), SpectrumShellForm.NextDesktop, true, true, false, "ZX NEXT CRYSTAL", Subtitle: "FPGA TEAL"),
        new(SpectrumConsoleSkin.ZxNextStealthCarbon, "ZX Next Stealth Carbon", StormSpectrumSystem.ZxSpectrumNext, SKColor.Parse("#1C1E22"), SKColor.Parse("#090A0C"), SKColor.Parse("#525866"), SKColor.Parse("#0D0F12"), SKColor.Parse("#94A3B8"), SKColor.Parse("#EF4444"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#EF4444"), SpectrumShellForm.NextDesktop, false, false, true, "ZX NEXT STEALTH", Subtitle: "CARBON CNC"),
        new(SpectrumConsoleSkin.ZxNextStormStyle, "ZX Next - STORM STYLE", StormSpectrumSystem.ZxSpectrumNext, SKColor.Parse("#0E1528"), SKColor.Parse("#050812"), SKColor.Parse("#00E5FF"), SKColor.Parse("#070B16"), SKColor.Parse("#00E5FF"), SKColor.Parse("#A855F7"), SKColor.Parse("#E0F2FE"), SKColor.Parse("#00E5FF"), SpectrumShellForm.AuroraNeon, true, false, false, "STORM NEXT STYLE", Subtitle: "Z80N AURORA"),
        new(SpectrumConsoleSkin.Pentagon48Emerald, "Pentagon 48/128 Emerald", StormSpectrumSystem.Pentagon, SKColor.Parse("#163026"), SKColor.Parse("#091611"), SKColor.Parse("#10B981"), SKColor.Parse("#0D1D17"), SKColor.Parse("#34D399"), SKColor.Parse("#FACC15"), SKColor.Parse("#ECFDF5"), SKColor.Parse("#10B981"), SpectrumShellForm.SovietClone, false, false, false, "PENTAGON 128", Subtitle: "EMERALD BOARD"),
        new(SpectrumConsoleSkin.PentagonProfiCobalt, "Pentagon Profi Cobalt", StormSpectrumSystem.Pentagon, SKColor.Parse("#1E3A5F"), SKColor.Parse("#0D1A2B"), SKColor.Parse("#60A5FA"), SKColor.Parse("#101F33"), SKColor.Parse("#38BDF8"), SKColor.Parse("#EC4899"), SKColor.Parse("#E0F2FE"), SKColor.Parse("#38BDF8"), SpectrumShellForm.SovietClone, false, false, true, "PENTAGON PROFI", Subtitle: "COBALT CHASSIS"),
        new(SpectrumConsoleSkin.PentagonLeningradGrey, "Pentagon Leningrad Grey", StormSpectrumSystem.Pentagon, SKColor.Parse("#8C929E"), SKColor.Parse("#565B66"), SKColor.Parse("#334155"), SKColor.Parse("#1A1D24"), SKColor.Parse("#EF4444"), SKColor.Parse("#1E293B"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#EF4444"), SpectrumShellForm.SovietClone, false, false, false, "PENTAGON CLASSIC", Subtitle: "LENINGRAD REV"),
        new(SpectrumConsoleSkin.PentagonAmberCrt, "Pentagon Amber Phosphor", StormSpectrumSystem.Pentagon, SKColor.Parse("#2B2112"), SKColor.Parse("#120D06"), SKColor.Parse("#D97706"), SKColor.Parse("#1A1409"), SKColor.Parse("#F59E0B"), SKColor.Parse("#FDE047"), SKColor.Parse("#FEF3C7"), SKColor.Parse("#F59E0B"), SpectrumShellForm.SovietClone, false, false, false, "PENTAGON AMBER", Subtitle: "MONO CRT"),
        new(SpectrumConsoleSkin.PentagonTranslucentIce, "Pentagon Translucent Ice", StormSpectrumSystem.Pentagon, SKColor.Parse("#334155"), SKColor.Parse("#141B26"), SKColor.Parse("#7DD3FC"), SKColor.Parse("#0C121D"), SKColor.Parse("#38BDF8"), SKColor.Parse("#E2E8F0"), SKColor.Parse("#F0F9FF"), SKColor.Parse("#38BDF8"), SpectrumShellForm.SovietClone, false, true, false, "PENTAGON ICE", Subtitle: "TRANSLUCENT"),
        new(SpectrumConsoleSkin.PentagonObsidianPro, "Pentagon 1024 Obsidian Pro", StormSpectrumSystem.Pentagon, SKColor.Parse("#1A1D24"), SKColor.Parse("#090B0E"), SKColor.Parse("#DC2626"), SKColor.Parse("#0D0F14"), SKColor.Parse("#F59E0B"), SKColor.Parse("#DC2626"), SKColor.Parse("#FEF2F2"), SKColor.Parse("#F59E0B"), SpectrumShellForm.SovietClone, false, false, true, "PENTAGON 1024", Subtitle: "OBSIDIAN PRO"),
        new(SpectrumConsoleSkin.PentagonStormStyle, "Pentagon - STORM STYLE", StormSpectrumSystem.Pentagon, SKColor.Parse("#11162B"), SKColor.Parse("#060914"), SKColor.Parse("#00E5FF"), SKColor.Parse("#090D1A"), SKColor.Parse("#00E5FF"), SKColor.Parse("#EC4899"), SKColor.Parse("#E0F2FE"), SKColor.Parse("#00E5FF"), SpectrumShellForm.AuroraNeon, true, false, false, "STORM PENTAGON", Subtitle: "AURORA 1024"),
        new(SpectrumConsoleSkin.ScorpionNeon, "Scorpion ZS-256 Neon", StormSpectrumSystem.Scorpion, SKColor.Parse("#111326"), SKColor.Parse("#060712"), SKColor.Parse("#FB923C"), SKColor.Parse("#0A0C18"), SKColor.Parse("#00E5FF"), SKColor.Parse("#FB923C"), SKColor.Parse("#FFEDD5"), SKColor.Parse("#00E5FF"), SpectrumShellForm.AuroraNeon, false, false, false, "SCORPION NEON", Subtitle: "ZS-256"),
        new(SpectrumConsoleSkin.ScorpionMoaBlue, "Scorpion ZS-256 MOA Blue", StormSpectrumSystem.Scorpion, SKColor.Parse("#1E293B"), SKColor.Parse("#0B1120"), SKColor.Parse("#3B82F6"), SKColor.Parse("#0F172A"), SKColor.Parse("#60A5FA"), SKColor.Parse("#F59E0B"), SKColor.Parse("#EFF6FF"), SKColor.Parse("#3B82F6"), SpectrumShellForm.SovietClone, false, false, true, "SCORPION ZS-256", Subtitle: "MOA EDITION"),
        new(SpectrumConsoleSkin.ScorpionGmxGraphite, "Scorpion GMX Graphite", StormSpectrumSystem.Scorpion, SKColor.Parse("#2D3139"), SKColor.Parse("#121418"), SKColor.Parse("#94A3B8"), SKColor.Parse("#16181D"), SKColor.Parse("#F97316"), SKColor.Parse("#38BDF8"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#F97316"), SpectrumShellForm.SovietClone, false, false, true, "SCORPION GMX", Subtitle: "640x200 GRAPHITE"),
        new(SpectrumConsoleSkin.ScorpionProfRed, "Scorpion ProfROM Crimson", StormSpectrumSystem.Scorpion, SKColor.Parse("#2C1519"), SKColor.Parse("#120709"), SKColor.Parse("#EF4444"), SKColor.Parse("#190B0E"), SKColor.Parse("#F87171"), SKColor.Parse("#FBBF24"), SKColor.Parse("#FEF2F2"), SKColor.Parse("#EF4444"), SpectrumShellForm.SovietClone, false, false, false, "SCORPION PROFROM", Subtitle: "CRIMSON 256K"),
        new(SpectrumConsoleSkin.ScorpionSilver256, "Scorpion ZS-256 Silver Alloy", StormSpectrumSystem.Scorpion, SKColor.Parse("#C8CED8"), SKColor.Parse("#8E96A4"), SKColor.Parse("#475569"), SKColor.Parse("#1E2430"), SKColor.Parse("#F59E0B"), SKColor.Parse("#EF4444"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#F59E0B"), SpectrumShellForm.SovietClone, false, false, true, "SCORPION 256", Subtitle: "SILVER ALLOY"),
        new(SpectrumConsoleSkin.ScorpionAmberTurbo, "Scorpion Turbo Amber", StormSpectrumSystem.Scorpion, SKColor.Parse("#2E2212"), SKColor.Parse("#130E06"), SKColor.Parse("#F59E0B"), SKColor.Parse("#1B140A"), SKColor.Parse("#FBBF24"), SKColor.Parse("#FB923C"), SKColor.Parse("#FEF3C7"), SKColor.Parse("#F59E0B"), SpectrumShellForm.SovietClone, false, false, false, "SCORPION 7MHz", Subtitle: "AMBER TURBO"),
        new(SpectrumConsoleSkin.ScorpionSmokeClear, "Scorpion Smoke Clear", StormSpectrumSystem.Scorpion, SKColor.Parse("#373D4A"), SKColor.Parse("#171A22"), SKColor.Parse("#FB923C"), SKColor.Parse("#0E1016"), SKColor.Parse("#FB923C"), SKColor.Parse("#94A3B8"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#FB923C"), SpectrumShellForm.SovietClone, false, true, false, "SCORPION CLEAR", Subtitle: "TRANSLUCENT PCB"),
        new(SpectrumConsoleSkin.ScorpionStormStyle, "Scorpion - STORM STYLE", StormSpectrumSystem.Scorpion, SKColor.Parse("#141126"), SKColor.Parse("#070512"), SKColor.Parse("#FB923C"), SKColor.Parse("#090814"), SKColor.Parse("#00E5FF"), SKColor.Parse("#FB923C"), SKColor.Parse("#FFEDD5"), SKColor.Parse("#00E5FF"), SpectrumShellForm.AuroraNeon, true, false, false, "STORM SCORPION", Subtitle: "AURORA ZS-256"),
        new(SpectrumConsoleSkin.AtmCyberpunk, "ATM Turbo Cyberpunk", StormSpectrumSystem.AtmTurbo, SKColor.Parse("#0A1412"), SKColor.Parse("#030807"), SKColor.Parse("#00FF66"), SKColor.Parse("#070F0D"), SKColor.Parse("#00FF66"), SKColor.Parse("#FF007F"), SKColor.Parse("#DCFCE7"), SKColor.Parse("#00FF66"), SpectrumShellForm.AuroraNeon, false, false, false, "ATM CYBERPUNK", Subtitle: "Z80 TURBO"),
        new(SpectrumConsoleSkin.AtmTurbo450Slate, "ATM Turbo 4.50 Slate", StormSpectrumSystem.AtmTurbo, SKColor.Parse("#334155"), SKColor.Parse("#171F2C"), SKColor.Parse("#10B981"), SKColor.Parse("#111824"), SKColor.Parse("#34D399"), SKColor.Parse("#38BDF8"), SKColor.Parse("#ECFDF5"), SKColor.Parse("#10B981"), SpectrumShellForm.SovietClone, false, false, true, "ATM TURBO 4.50", Subtitle: "SLATE EDITION"),
        new(SpectrumConsoleSkin.AtmTurbo710Emerald, "ATM Turbo 7.10 Emerald", StormSpectrumSystem.AtmTurbo, SKColor.Parse("#14332B"), SKColor.Parse("#071612"), SKColor.Parse("#34D399"), SKColor.Parse("#0A1B16"), SKColor.Parse("#10B981"), SKColor.Parse("#2DD4BF"), SKColor.Parse("#DCFCE7"), SKColor.Parse("#34D399"), SpectrumShellForm.SovietClone, false, false, false, "ATM TURBO 7.10", Subtitle: "EMERALD 1MB"),
        new(SpectrumConsoleSkin.AtmTurboGoldDac, "ATM Turbo Gold DAC Edition", StormSpectrumSystem.AtmTurbo, SKColor.Parse("#362D18"), SKColor.Parse("#171209"), SKColor.Parse("#FACC15"), SKColor.Parse("#1C170B"), SKColor.Parse("#FACC15"), SKColor.Parse("#10B981"), SKColor.Parse("#FEF9C3"), SKColor.Parse("#FACC15"), SpectrumShellForm.SovietClone, false, false, true, "ATM TURBO DAC", Subtitle: "GOLD AUDIO"),
        new(SpectrumConsoleSkin.AtmTurboCovoxAmber, "ATM Turbo Covox Amber", StormSpectrumSystem.AtmTurbo, SKColor.Parse("#2D2315"), SKColor.Parse("#130E08"), SKColor.Parse("#F59E0B"), SKColor.Parse("#19130A"), SKColor.Parse("#F59E0B"), SKColor.Parse("#34D399"), SKColor.Parse("#FEF3C7"), SKColor.Parse("#F59E0B"), SpectrumShellForm.SovietClone, false, false, false, "ATM COVOX", Subtitle: "AMBER STEREO"),
        new(SpectrumConsoleSkin.AtmTurboCobaltEga, "ATM Turbo Cobalt EGA", StormSpectrumSystem.AtmTurbo, SKColor.Parse("#1E2D45"), SKColor.Parse("#0B121E"), SKColor.Parse("#38BDF8"), SKColor.Parse("#0F1826"), SKColor.Parse("#38BDF8"), SKColor.Parse("#10B981"), SKColor.Parse("#E0F2FE"), SKColor.Parse("#38BDF8"), SpectrumShellForm.SovietClone, false, false, true, "ATM EGA 640x200", Subtitle: "COBALT EDITION"),
        new(SpectrumConsoleSkin.AtmTurboSmokeClear, "ATM Turbo Smoke Translucent", StormSpectrumSystem.AtmTurbo, SKColor.Parse("#283735"), SKColor.Parse("#101918"), SKColor.Parse("#2DD4BF"), SKColor.Parse("#0B1211"), SKColor.Parse("#2DD4BF"), SKColor.Parse("#6EE7B7"), SKColor.Parse("#CCFBF1"), SKColor.Parse("#2DD4BF"), SpectrumShellForm.SovietClone, false, true, false, "ATM CLEAR", Subtitle: "TRANSLUCENT PCB"),
        new(SpectrumConsoleSkin.AtmStormStyle, "ATM Turbo - STORM STYLE", StormSpectrumSystem.AtmTurbo, SKColor.Parse("#0B181A"), SKColor.Parse("#040A0B"), SKColor.Parse("#00FF99"), SKColor.Parse("#061012"), SKColor.Parse("#00E5FF"), SKColor.Parse("#00FF99"), SKColor.Parse("#DCFCE7"), SKColor.Parse("#00FF99"), SpectrumShellForm.AuroraNeon, true, false, false, "STORM ATM STYLE", Subtitle: "AURORA TURBO"),
        new(SpectrumConsoleSkin.Zx80ClearIce, "Sinclair ZX80 Clear Ice", StormSpectrumSystem.Zx80, SKColor.Parse("#C8D7EA"), SKColor.Parse("#8CA4C2"), SKColor.Parse("#3B82F6"), SKColor.Parse("#162033"), SKColor.Parse("#60A5FA"), SKColor.Parse("#93C5FD"), SKColor.Parse("#F0F9FF"), SKColor.Parse("#38BDF8"), SpectrumShellForm.Zx80Wedge, false, true, false, "ZX80 CLEAR ICE", Subtitle: "TRANSLUCENT"),
        new(SpectrumConsoleSkin.Zx80StudioBlue, "Sinclair ZX80 Studio Blue", StormSpectrumSystem.Zx80, SKColor.Parse("#1E3A8A"), SKColor.Parse("#0F172A"), SKColor.Parse("#60A5FA"), SKColor.Parse("#0F1B3D"), SKColor.Parse("#38BDF8"), SKColor.Parse("#E2E8F0"), SKColor.Parse("#EFF6FF"), SKColor.Parse("#38BDF8"), SpectrumShellForm.Zx80Wedge, false, false, true, "SINCLAIR ZX80", Subtitle: "BLUE MEMBRANE"),
        new(SpectrumConsoleSkin.Zx80ClassicGrey, "Sinclair ZX80 Warm Grey", StormSpectrumSystem.Zx80, SKColor.Parse("#D6D3D1"), SKColor.Parse("#A8A29E"), SKColor.Parse("#2563EB"), SKColor.Parse("#1C1917"), SKColor.Parse("#2563EB"), SKColor.Parse("#44403C"), SKColor.Parse("#F5F5F4"), SKColor.Parse("#EF4444"), SpectrumShellForm.Zx80Wedge, false, false, false, "SINCLAIR ZX80", Subtitle: "WARM GREY"),
        new(SpectrumConsoleSkin.Zx80GoldPromo, "Sinclair ZX80 Gold Collector", StormSpectrumSystem.Zx80, SKColor.Parse("#D9B24C"), SKColor.Parse("#8A6518"), SKColor.Parse("#1E293B"), SKColor.Parse("#181307"), SKColor.Parse("#FEF08A"), SKColor.Parse("#1D4ED8"), SKColor.Parse("#FEF9C3"), SKColor.Parse("#FACC15"), SpectrumShellForm.Zx80Wedge, false, false, true, "SINCLAIR ZX80", Subtitle: "GOLD EDITION"),
        new(SpectrumConsoleSkin.Zx80SmokeFrost, "Sinclair ZX80 Smoke Frost", StormSpectrumSystem.Zx80, SKColor.Parse("#64748B"), SKColor.Parse("#334155"), SKColor.Parse("#93C5FD"), SKColor.Parse("#111827"), SKColor.Parse("#60A5FA"), SKColor.Parse("#E2E8F0"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#60A5FA"), SpectrumShellForm.Zx80Wedge, false, true, false, "ZX80 FROST", Subtitle: "SMOKE WEDGE"),
        new(SpectrumConsoleSkin.Zx80AtomicTeal, "Sinclair ZX80 Atomic Teal", StormSpectrumSystem.Zx80, SKColor.Parse("#115E59"), SKColor.Parse("#042F2E"), SKColor.Parse("#2DD4BF"), SKColor.Parse("#0A2422"), SKColor.Parse("#2DD4BF"), SKColor.Parse("#99F6E4"), SKColor.Parse("#CCFBF1"), SKColor.Parse("#2DD4BF"), SpectrumShellForm.Zx80Wedge, false, false, false, "SINCLAIR ZX80", Subtitle: "ATOMIC TEAL"),
        new(SpectrumConsoleSkin.Zx80CrimsonSpec, "Sinclair ZX80 Crimson Key", StormSpectrumSystem.Zx80, SKColor.Parse("#7F1D1D"), SKColor.Parse("#3B0D0D"), SKColor.Parse("#FCA5A5"), SKColor.Parse("#1F0909"), SKColor.Parse("#EF4444"), SKColor.Parse("#FEE2E2"), SKColor.Parse("#FEF2F2"), SKColor.Parse("#F87171"), SpectrumShellForm.Zx80Wedge, false, false, false, "SINCLAIR ZX80", Subtitle: "CRIMSON EDITION"),
        new(SpectrumConsoleSkin.Zx80CarbonPro, "Sinclair ZX80 Carbon 16K", StormSpectrumSystem.Zx80, SKColor.Parse("#1F232B"), SKColor.Parse("#0B0D11"), SKColor.Parse("#3B82F6"), SKColor.Parse("#101318"), SKColor.Parse("#60A5FA"), SKColor.Parse("#94A3B8"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#3B82F6"), SpectrumShellForm.Zx80Wedge, false, false, true, "SINCLAIR ZX80", Subtitle: "CARBON 16K"),
        new(SpectrumConsoleSkin.Zx80StormStyle, "Sinclair ZX80 - STORM STYLE", StormSpectrumSystem.Zx80, SKColor.Parse("#0F182D"), SKColor.Parse("#050914"), SKColor.Parse("#00E5FF"), SKColor.Parse("#070C18"), SKColor.Parse("#00E5FF"), SKColor.Parse("#60A5FA"), SKColor.Parse("#E0F2FE"), SKColor.Parse("#00E5FF"), SpectrumShellForm.AuroraNeon, true, false, false, "STORM ZX80 STYLE", Subtitle: "AURORA WEDGE"),
        new(SpectrumConsoleSkin.Zx81Rampack16K, "Sinclair ZX81 16K RAM Pack", StormSpectrumSystem.Zx81, SKColor.Parse("#22242B"), SKColor.Parse("#0D0F14"), SKColor.Parse("#EF4444"), SKColor.Parse("#14161B"), SKColor.Parse("#EF4444"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#EF4444"), SpectrumShellForm.Zx81Membrane, false, false, true, "ZX81 + 16K RAM", Subtitle: "MEMBRANE PRO"),
        new(SpectrumConsoleSkin.Zx81AtomicAmber, "Sinclair ZX81 Amber Phosphor", StormSpectrumSystem.Zx81, SKColor.Parse("#261E13"), SKColor.Parse("#0F0B06"), SKColor.Parse("#F59E0B"), SKColor.Parse("#16110A"), SKColor.Parse("#F59E0B"), SKColor.Parse("#FDE047"), SKColor.Parse("#FEF3C7"), SKColor.Parse("#F59E0B"), SpectrumShellForm.Zx81Membrane, false, false, false, "SINCLAIR ZX81", Subtitle: "AMBER MONITOR"),
        new(SpectrumConsoleSkin.Zx81SmokeClear, "Sinclair ZX81 Clear Smoke", StormSpectrumSystem.Zx81, SKColor.Parse("#393E4A"), SKColor.Parse("#161920"), SKColor.Parse("#94A3B8"), SKColor.Parse("#0D0F15"), SKColor.Parse("#38BDF8"), SKColor.Parse("#EF4444"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#38BDF8"), SpectrumShellForm.Zx81Membrane, false, true, false, "ZX81 CLEAR", Subtitle: "TRANSLUCENT CASE"),
        new(SpectrumConsoleSkin.Zx81CobaltMod, "Sinclair ZX81 Cobalt Chroma", StormSpectrumSystem.Zx81, SKColor.Parse("#1E293B"), SKColor.Parse("#0A1120"), SKColor.Parse("#38BDF8"), SKColor.Parse("#0E1626"), SKColor.Parse("#38BDF8"), SKColor.Parse("#818CF8"), SKColor.Parse("#E0F2FE"), SKColor.Parse("#38BDF8"), SpectrumShellForm.Zx81Membrane, false, false, true, "ZX81 CHROMA 81", Subtitle: "COBALT EDITION"),
        new(SpectrumConsoleSkin.Zx81CrimsonKey, "Sinclair ZX81 Crimson Accent", StormSpectrumSystem.Zx81, SKColor.Parse("#2A1418"), SKColor.Parse("#100709"), SKColor.Parse("#EF4444"), SKColor.Parse("#160B0D"), SKColor.Parse("#F87171"), SKColor.Parse("#FCA5A5"), SKColor.Parse("#FEF2F2"), SKColor.Parse("#EF4444"), SpectrumShellForm.Zx81Membrane, false, false, false, "SINCLAIR ZX81", Subtitle: "CRIMSON 1981"),
        new(SpectrumConsoleSkin.Zx81Emerald16K, "Sinclair ZX81 Emerald Matrix", StormSpectrumSystem.Zx81, SKColor.Parse("#112922"), SKColor.Parse("#07120F"), SKColor.Parse("#10B981"), SKColor.Parse("#0A1A15"), SKColor.Parse("#34D399"), SKColor.Parse("#2DD4BF"), SKColor.Parse("#ECFDF5"), SKColor.Parse("#10B981"), SpectrumShellForm.Zx81Membrane, false, false, false, "SINCLAIR ZX81", Subtitle: "EMERALD 16K"),
        new(SpectrumConsoleSkin.Zx81StormStyle, "Sinclair ZX81 - STORM STYLE", StormSpectrumSystem.Zx81, SKColor.Parse("#150E26"), SKColor.Parse("#060410"), SKColor.Parse("#EC4899"), SKColor.Parse("#0B0714"), SKColor.Parse("#00E5FF"), SKColor.Parse("#EC4899"), SKColor.Parse("#FDF2F8"), SKColor.Parse("#00E5FF"), SpectrumShellForm.AuroraNeon, true, false, false, "STORM ZX81 STYLE", Subtitle: "AURORA 1981"),
        new(SpectrumConsoleSkin.QlObsidianPro, "Sinclair QL 4MB Obsidian Pro", StormSpectrumSystem.SinclairQl, SKColor.Parse("#1A1528"), SKColor.Parse("#090710"), SKColor.Parse("#A855F7"), SKColor.Parse("#0F0B19"), SKColor.Parse("#A855F7"), SKColor.Parse("#38BDF8"), SKColor.Parse("#F3E8FF"), SKColor.Parse("#A855F7"), SpectrumShellForm.SinclairQl, false, false, true, "SINCLAIR QL PRO", Subtitle: "4MB OBSIDIAN"),
        new(SpectrumConsoleSkin.QlCstThor, "CST Thor QL Workstation", StormSpectrumSystem.SinclairQl, SKColor.Parse("#333945"), SKColor.Parse("#161920"), SKColor.Parse("#94A3B8"), SKColor.Parse("#11141A"), SKColor.Parse("#38BDF8"), SKColor.Parse("#E2E8F0"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#22C55E"), SpectrumShellForm.SinclairQl, false, false, true, "CST THOR QL", Subtitle: "WORKSTATION"),
        new(SpectrumConsoleSkin.QlSandyQboard, "Sandy QBoard Titanium", StormSpectrumSystem.SinclairQl, SKColor.Parse("#2D343E"), SKColor.Parse("#13171D"), SKColor.Parse("#60A5FA"), SKColor.Parse("#10141B"), SKColor.Parse("#60A5FA"), SKColor.Parse("#34D399"), SKColor.Parse("#EFF6FF"), SKColor.Parse("#34D399"), SpectrumShellForm.SinclairQl, false, false, true, "SANDY QBOARD", Subtitle: "SUPERBASIC 68K"),
        new(SpectrumConsoleSkin.QlSilverCorporate, "Sinclair QL Silver Executive", StormSpectrumSystem.SinclairQl, SKColor.Parse("#D2D7DF"), SKColor.Parse("#929AA8"), SKColor.Parse("#334155"), SKColor.Parse("#181C24"), SKColor.Parse("#DC2626"), SKColor.Parse("#1E293B"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#22C55E"), SpectrumShellForm.SinclairQl, false, false, true, "SINCLAIR QL", Subtitle: "SILVER EXEC"),
        new(SpectrumConsoleSkin.QlTrumpCardBlue, "QL Miracle Trump Card Blue", StormSpectrumSystem.SinclairQl, SKColor.Parse("#172540"), SKColor.Parse("#090F1D"), SKColor.Parse("#3B82F6"), SKColor.Parse("#0D1628"), SKColor.Parse("#60A5FA"), SKColor.Parse("#22D3EE"), SKColor.Parse("#E0F2FE"), SKColor.Parse("#22D3EE"), SpectrumShellForm.SinclairQl, false, false, false, "QL TRUMP CARD", Subtitle: "768K MICRODRIVE"),
        new(SpectrumConsoleSkin.QlAuroraGreen, "QL Aurora 256-Color Mode", StormSpectrumSystem.SinclairQl, SKColor.Parse("#102A22"), SKColor.Parse("#06130F"), SKColor.Parse("#10B981"), SKColor.Parse("#091A15"), SKColor.Parse("#34D399"), SKColor.Parse("#38BDF8"), SKColor.Parse("#ECFDF5"), SKColor.Parse("#10B981"), SpectrumShellForm.SinclairQl, false, false, true, "QL AURORA", Subtitle: "HIRES 256-COL"),
        new(SpectrumConsoleSkin.QlMiracleTitanium, "QL Miracle Q40 Titanium", StormSpectrumSystem.SinclairQl, SKColor.Parse("#3F3F46"), SKColor.Parse("#18181B"), SKColor.Parse("#A1A1AA"), SKColor.Parse("#121215"), SKColor.Parse("#F43F5E"), SKColor.Parse("#E4E4E7"), SKColor.Parse("#FAFAFA"), SKColor.Parse("#22C55E"), SpectrumShellForm.SinclairQl, false, false, true, "QL Q40 TITANIUM", Subtitle: "32-BIT TURBO"),
        new(SpectrumConsoleSkin.QlStormStyle, "Sinclair QL - STORM STYLE", StormSpectrumSystem.SinclairQl, SKColor.Parse("#0D1426"), SKColor.Parse("#040710"), SKColor.Parse("#00E5FF"), SKColor.Parse("#060A14"), SKColor.Parse("#00E5FF"), SKColor.Parse("#DC2626"), SKColor.Parse("#E0F2FE"), SKColor.Parse("#00E5FF"), SpectrumShellForm.AuroraNeon, true, false, false, "STORM QL STYLE", Subtitle: "AURORA 68008"),
        new(SpectrumConsoleSkin.SamNeon, "SAM Coupe Neon Edition", StormSpectrumSystem.SamCoupe, SKColor.Parse("#161124"), SKColor.Parse("#080510"), SKColor.Parse("#EC4899"), SKColor.Parse("#0B0814"), SKColor.Parse("#EC4899"), SKColor.Parse("#00E5FF"), SKColor.Parse("#FDF2F8"), SKColor.Parse("#EC4899"), SpectrumShellForm.AuroraNeon, true, false, false, "SAM COUPE NEON", Subtitle: "6MHz Z80B"),
        new(SpectrumConsoleSkin.SamEliteGold, "MGT SAM Elite Gold Edition", StormSpectrumSystem.SamCoupe, SKColor.Parse("#332916"), SKColor.Parse("#141008"), SKColor.Parse("#FACC15"), SKColor.Parse("#181409"), SKColor.Parse("#F59E0B"), SKColor.Parse("#8B5CF6"), SKColor.Parse("#FEF9C3"), SKColor.Parse("#F59E0B"), SpectrumShellForm.SamCoupe, true, false, true, "SAM COUPE ELITE", Subtitle: "1MB GOLD"),
        new(SpectrumConsoleSkin.SamTranslucentPurple, "SAM Coupe Translucent Violet", StormSpectrumSystem.SamCoupe, SKColor.Parse("#3B1E66"), SKColor.Parse("#190B2E"), SKColor.Parse("#A855F7"), SKColor.Parse("#110720"), SKColor.Parse("#C084FC"), SKColor.Parse("#22D3EE"), SKColor.Parse("#F3E8FF"), SKColor.Parse("#A855F7"), SpectrumShellForm.SamCoupe, true, true, false, "SAM COUPE VIOLET", Subtitle: "TRANSLUCENT"),
        new(SpectrumConsoleSkin.SamWhiteEdition, "SAM Coupe Arctic White", StormSpectrumSystem.SamCoupe, SKColor.Parse("#E5E7EB"), SKColor.Parse("#B5BCC7"), SKColor.Parse("#4F46E5"), SKColor.Parse("#181C26"), SKColor.Parse("#6366F1"), SKColor.Parse("#EC4899"), SKColor.Parse("#111827"), SKColor.Parse("#22C55E"), SpectrumShellForm.SamCoupe, true, false, false, "SAM COUPE WHITE", Subtitle: "6MHz Z80B"),
        new(SpectrumConsoleSkin.SamAtomHarddisk, "SAM Coupe Atom IDE Steel", StormSpectrumSystem.SamCoupe, SKColor.Parse("#475569"), SKColor.Parse("#1E293B"), SKColor.Parse("#38BDF8"), SKColor.Parse("#0F172A"), SKColor.Parse("#38BDF8"), SKColor.Parse("#F43F5E"), SKColor.Parse("#F1F5F9"), SKColor.Parse("#38BDF8"), SpectrumShellForm.SamCoupe, false, false, true, "SAM ATOM IDE", Subtitle: "HARD DISK ROM"),
        new(SpectrumConsoleSkin.SamTrinityTeal, "SAM Coupe Trinity SD Teal", StormSpectrumSystem.SamCoupe, SKColor.Parse("#134144"), SKColor.Parse("#071C1E"), SKColor.Parse("#2DD4BF"), SKColor.Parse("#0A1D1F"), SKColor.Parse("#2DD4BF"), SKColor.Parse("#818CF8"), SKColor.Parse("#CCFBF1"), SKColor.Parse("#2DD4BF"), SpectrumShellForm.SamCoupe, true, false, false, "SAM TRINITY SD", Subtitle: "TEAL CHASSIS"),
        new(SpectrumConsoleSkin.SamCrimsonTrack, "SAM Coupe Crimson Red", StormSpectrumSystem.SamCoupe, SKColor.Parse("#3B1520"), SKColor.Parse("#16070B"), SKColor.Parse("#F43F5E"), SKColor.Parse("#1B090F"), SKColor.Parse("#FB7185"), SKColor.Parse("#38BDF8"), SKColor.Parse("#FFF1F2"), SKColor.Parse("#F43F5E"), SpectrumShellForm.SamCoupe, true, false, false, "SAM CRIMSON", Subtitle: "SAA1099 AUDIO"),
        new(SpectrumConsoleSkin.SamStormStyle, "SAM Coupe - STORM STYLE", StormSpectrumSystem.SamCoupe, SKColor.Parse("#150E2B"), SKColor.Parse("#060312"), SKColor.Parse("#A855F7"), SKColor.Parse("#090616"), SKColor.Parse("#00E5FF"), SKColor.Parse("#A855F7"), SKColor.Parse("#F3E8FF"), SKColor.Parse("#00E5FF"), SpectrumShellForm.AuroraNeon, true, false, false, "STORM SAM STYLE", Subtitle: "AURORA 512K"),
        new(SpectrumConsoleSkin.AceGoldEdition, "Jupiter Ace Gold Edition", StormSpectrumSystem.JupiterAce, SKColor.Parse("#E5C467"), SKColor.Parse("#9C7A22"), SKColor.Parse("#1C1917"), SKColor.Parse("#110F0D"), SKColor.Parse("#FEF08A"), SKColor.Parse("#78350F"), SKColor.Parse("#FEF9C3"), SKColor.Parse("#22C55E"), SpectrumShellForm.JupiterAce, false, false, true, "JUPITER ACE GOLD", Subtitle: "FORTH EDITION"),
        new(SpectrumConsoleSkin.AceBlackRubber, "Jupiter Ace Stealth Black", StormSpectrumSystem.JupiterAce, SKColor.Parse("#1F2229"), SKColor.Parse("#0D0F13"), SKColor.Parse("#14B8A6"), SKColor.Parse("#101318"), SKColor.Parse("#2DD4BF"), SKColor.Parse("#EF4444"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#14B8A6"), SpectrumShellForm.JupiterAce, false, false, false, "JUPITER ACE", Subtitle: "STEALTH FORTH"),
        new(SpectrumConsoleSkin.AceClearAcrylic, "Jupiter Ace Clear Acrylic", StormSpectrumSystem.JupiterAce, SKColor.Parse("#CBD5E1"), SKColor.Parse("#8E9DB2"), SKColor.Parse("#14B8A6"), SKColor.Parse("#0F172A"), SKColor.Parse("#14B8A6"), SKColor.Parse("#38BDF8"), SKColor.Parse("#F0FDFA"), SKColor.Parse("#14B8A6"), SpectrumShellForm.JupiterAce, false, true, false, "JUPITER ACE", Subtitle: "CLEAR ACRYLIC"),
        new(SpectrumConsoleSkin.AceForthCobalt, "Jupiter Ace Forth Cobalt", StormSpectrumSystem.JupiterAce, SKColor.Parse("#1D3557"), SKColor.Parse("#0B1628"), SKColor.Parse("#38BDF8"), SKColor.Parse("#0E1B30"), SKColor.Parse("#38BDF8"), SKColor.Parse("#14B8A6"), SKColor.Parse("#E0F2FE"), SKColor.Parse("#38BDF8"), SpectrumShellForm.JupiterAce, false, false, true, "JUPITER ACE", Subtitle: "FORTH COBALT"),
        new(SpectrumConsoleSkin.AceAmberTerminal, "Jupiter Ace Amber CRT", StormSpectrumSystem.JupiterAce, SKColor.Parse("#2B2214"), SKColor.Parse("#120D07"), SKColor.Parse("#F59E0B"), SKColor.Parse("#181209"), SKColor.Parse("#F59E0B"), SKColor.Parse("#FDE047"), SKColor.Parse("#FEF3C7"), SKColor.Parse("#F59E0B"), SpectrumShellForm.JupiterAce, false, false, false, "JUPITER ACE", Subtitle: "AMBER TERMINAL"),
        new(SpectrumConsoleSkin.AceTitaniumSlate, "Jupiter Ace Titanium Slate", StormSpectrumSystem.JupiterAce, SKColor.Parse("#4B5563"), SKColor.Parse("#1F2937"), SKColor.Parse("#9CA3AF"), SKColor.Parse("#111827"), SKColor.Parse("#14B8A6"), SKColor.Parse("#E5E7EB"), SKColor.Parse("#F9FAFB"), SKColor.Parse("#14B8A6"), SpectrumShellForm.JupiterAce, false, false, true, "JUPITER ACE", Subtitle: "TITANIUM SLATE"),
        new(SpectrumConsoleSkin.AceEmerald16K, "Jupiter Ace 16K Emerald", StormSpectrumSystem.JupiterAce, SKColor.Parse("#12362D"), SKColor.Parse("#071713"), SKColor.Parse("#34D399"), SKColor.Parse("#0A1D18"), SKColor.Parse("#34D399"), SKColor.Parse("#14B8A6"), SKColor.Parse("#ECFDF5"), SKColor.Parse("#34D399"), SpectrumShellForm.JupiterAce, false, false, false, "JUPITER ACE 16K", Subtitle: "EMERALD EXPANSION"),
        new(SpectrumConsoleSkin.AceStormStyle, "Jupiter Ace - STORM STYLE", StormSpectrumSystem.JupiterAce, SKColor.Parse("#0B191E"), SKColor.Parse("#040A0D"), SKColor.Parse("#14B8A6"), SKColor.Parse("#071115"), SKColor.Parse("#00E5FF"), SKColor.Parse("#14B8A6"), SKColor.Parse("#CCFBF1"), SKColor.Parse("#00E5FF"), SpectrumShellForm.AuroraNeon, true, false, false, "STORM ACE STYLE", Subtitle: "AURORA FORTH"),

        // 30 Studio Bezels (35..64: 3 styles x 10 systems)
        ..BuildStudioBezelPalettes(),
    ];

    private static IEnumerable<SpectrumSkinPalette> BuildStudioBezelPalettes()
    {
        (StormSpectrumSystem Sys, SpectrumConsoleSkin Hw, SpectrumConsoleSkin Crt, SpectrumConsoleSkin Neon,
         string Name, string Sub, SKColor BodyTop, SKColor BodyBot, SKColor BezelOuter, SKColor Accent, SKColor Trim, SKColor Led, SpectrumShellForm Form, bool Rainbow)[] defs =
        [
            (StormSpectrumSystem.ZxSpectrum, SpectrumConsoleSkin.ZxBezelHardware, SpectrumConsoleSkin.ZxBezelCrtMonitor, SpectrumConsoleSkin.ZxBezelNeonPillar,
             "ZX SPECTRUM", "48K / 128K", SKColor.Parse("#1F232D"), SKColor.Parse("#0A0C12"), SKColor.Parse("#6B7280"), SKColor.Parse("#38BDF8"), SKColor.Parse("#EF4444"), SKColor.Parse("#EF4444"), SpectrumShellForm.Rubber48K, true),
            (StormSpectrumSystem.ZxSpectrumNext, SpectrumConsoleSkin.NextBezelHardware, SpectrumConsoleSkin.NextBezelCrtMonitor, SpectrumConsoleSkin.NextBezelNeonPillar,
             "ZX SPECTRUM NEXT", "Z80N 28MHz", SKColor.Parse("#151923"), SKColor.Parse("#080A0F"), SKColor.Parse("#00E5FF"), SKColor.Parse("#00E5FF"), SKColor.Parse("#EC4899"), SKColor.Parse("#00E5FF"), SpectrumShellForm.NextDesktop, true),
            (StormSpectrumSystem.Pentagon, SpectrumConsoleSkin.PentagonBezelHardware, SpectrumConsoleSkin.PentagonBezelCrtMonitor, SpectrumConsoleSkin.PentagonBezelNeonPillar,
             "PENTAGON 128K", "BETA DISK TR-DOS", SKColor.Parse("#282C36"), SKColor.Parse("#11141A"), SKColor.Parse("#64748B"), SKColor.Parse("#EF4444"), SKColor.Parse("#94A3B8"), SKColor.Parse("#EF4444"), SpectrumShellForm.SovietClone, false),
            (StormSpectrumSystem.Scorpion, SpectrumConsoleSkin.ScorpionBezelHardware, SpectrumConsoleSkin.ScorpionBezelCrtMonitor, SpectrumConsoleSkin.ScorpionBezelNeonPillar,
             "SCORPION ZS-256", "TURBO+ GMX", SKColor.Parse("#222630"), SKColor.Parse("#0E1016"), SKColor.Parse("#F59E0B"), SKColor.Parse("#F59E0B"), SKColor.Parse("#94A3B8"), SKColor.Parse("#F59E0B"), SpectrumShellForm.SovietClone, false),
            (StormSpectrumSystem.AtmTurbo, SpectrumConsoleSkin.AtmBezelHardware, SpectrumConsoleSkin.AtmBezelCrtMonitor, SpectrumConsoleSkin.AtmBezelNeonPillar,
             "ATM TURBO 2+", "EGA + COVOX", SKColor.Parse("#1D2430"), SKColor.Parse("#0B0F15"), SKColor.Parse("#10B981"), SKColor.Parse("#10B981"), SKColor.Parse("#38BDF8"), SKColor.Parse("#10B981"), SpectrumShellForm.SovietClone, false),
            (StormSpectrumSystem.Zx80, SpectrumConsoleSkin.Zx80BezelHardware, SpectrumConsoleSkin.Zx80BezelCrtMonitor, SpectrumConsoleSkin.Zx80BezelNeonPillar,
             "SINCLAIR ZX80", "1980 WEDGE", SKColor.Parse("#2B3444"), SKColor.Parse("#121722"), SKColor.Parse("#38BDF8"), SKColor.Parse("#38BDF8"), SKColor.Parse("#94A3B8"), SKColor.Parse("#EF4444"), SpectrumShellForm.Zx80Wedge, false),
            (StormSpectrumSystem.Zx81, SpectrumConsoleSkin.Zx81BezelHardware, SpectrumConsoleSkin.Zx81BezelCrtMonitor, SpectrumConsoleSkin.Zx81BezelNeonPillar,
             "SINCLAIR ZX81", "1981 MEMBRANE", SKColor.Parse("#1B1D23"), SKColor.Parse("#0A0B0E"), SKColor.Parse("#475569"), SKColor.Parse("#EF4444"), SKColor.Parse("#E2E8F0"), SKColor.Parse("#EF4444"), SpectrumShellForm.Zx81Membrane, false),
            (StormSpectrumSystem.SinclairQl, SpectrumConsoleSkin.QlBezelHardware, SpectrumConsoleSkin.QlBezelCrtMonitor, SpectrumConsoleSkin.QlBezelNeonPillar,
             "SINCLAIR QL", "68008 MICRODRIVE", SKColor.Parse("#181A1F"), SKColor.Parse("#08090C"), SKColor.Parse("#3B82F6"), SKColor.Parse("#E5E7EB"), SKColor.Parse("#DC2626"), SKColor.Parse("#22C55E"), SpectrumShellForm.SinclairQl, false),
            (StormSpectrumSystem.SamCoupe, SpectrumConsoleSkin.SamBezelHardware, SpectrumConsoleSkin.SamBezelCrtMonitor, SpectrumConsoleSkin.SamBezelNeonPillar,
             "MGT SAM COUPE", "MGT 512K", SKColor.Parse("#242833"), SKColor.Parse("#101319"), SKColor.Parse("#8B5CF6"), SKColor.Parse("#3B82F6"), SKColor.Parse("#EF4444"), SKColor.Parse("#22C55E"), SpectrumShellForm.SamCoupe, true),
            (StormSpectrumSystem.JupiterAce, SpectrumConsoleSkin.AceBezelHardware, SpectrumConsoleSkin.AceBezelCrtMonitor, SpectrumConsoleSkin.AceBezelNeonPillar,
             "JUPITER ACE", "FORTH COMPUTER", SKColor.Parse("#24282E"), SKColor.Parse("#0E1114"), SKColor.Parse("#14B8A6"), SKColor.Parse("#14B8A6"), SKColor.Parse("#EF4444"), SKColor.Parse("#14B8A6"), SpectrumShellForm.JupiterAce, false),
        ];

        foreach (var d in defs)
        {
            yield return new(d.Hw, $"{d.Name} - Studio Hardware", d.Sys, d.BodyTop, d.BodyBot, d.BezelOuter, SKColor.Parse("#10131A"), d.Accent, d.Trim, SKColors.White, d.Led, d.Form, d.Rainbow, false, true, d.Name, StudioBezelStyle.HardwareBezel, d.Sub);
            yield return new(d.Crt, $"{d.Name} - Studio CRT Monitor", d.Sys, d.BodyTop, d.BodyBot, d.BezelOuter, SKColor.Parse("#0C0E14"), d.Accent, d.Trim, SKColors.White, d.Led, d.Form, d.Rainbow, false, false, d.Name, StudioBezelStyle.CrtMonitorBezel, d.Sub);
            yield return new(d.Neon, $"{d.Name} - Studio Neon Pillar", d.Sys, SKColor.Parse("#060812"), SKColor.Parse("#05070E"), d.Accent, SKColor.Parse("#090C16"), d.Accent, d.Trim, SKColors.White, d.Led, d.Form, d.Rainbow, false, false, d.Name, StudioBezelStyle.NeonPillarBezel, d.Sub);
        }
    }

    public static IReadOnlyList<SpectrumSkinPalette> GetPalettesForSystem(StormSpectrumSystem system)
    {
        var list = AllPalettes.Where(p => p.System == system).ToList();
        foreach (var p in AllPalettes.Where(p => p.Form == SpectrumShellForm.AuroraNeon))
        {
            if (!list.Contains(p)) list.Add(p);
        }
        return list;
    }

    public static IReadOnlyList<SpectrumSkinPalette> GetStudioBezelsForSystem(StormSpectrumSystem system)
        => AllPalettes.Where(p => p.System == system && p.IsStudioBezel).ToList();

    public static IReadOnlyList<SpectrumSkinPalette> Get3DShellsForSystem(StormSpectrumSystem system)
        => GetPalettesForSystem(system).Where(p => !p.IsStudioBezel).ToList();

    public static SpectrumConsoleSkin GetStudioHardwareBezelFor(StormSpectrumSystem system) => system switch
    {
        StormSpectrumSystem.ZxSpectrum => SpectrumConsoleSkin.ZxBezelHardware,
        StormSpectrumSystem.ZxSpectrumNext => SpectrumConsoleSkin.NextBezelHardware,
        StormSpectrumSystem.Pentagon => SpectrumConsoleSkin.PentagonBezelHardware,
        StormSpectrumSystem.Scorpion => SpectrumConsoleSkin.ScorpionBezelHardware,
        StormSpectrumSystem.AtmTurbo => SpectrumConsoleSkin.AtmBezelHardware,
        StormSpectrumSystem.Zx80 => SpectrumConsoleSkin.Zx80BezelHardware,
        StormSpectrumSystem.Zx81 => SpectrumConsoleSkin.Zx81BezelHardware,
        StormSpectrumSystem.SinclairQl => SpectrumConsoleSkin.QlBezelHardware,
        StormSpectrumSystem.SamCoupe => SpectrumConsoleSkin.SamBezelHardware,
        StormSpectrumSystem.JupiterAce => SpectrumConsoleSkin.AceBezelHardware,
        _ => SpectrumConsoleSkin.ZxBezelHardware,
    };

    public static SpectrumSkinPalette GetPalette(SpectrumConsoleSkin skin, StormSpectrumSystem system = StormSpectrumSystem.ZxSpectrum)
    {
        if (skin == SpectrumConsoleSkin.None)
        {
            return new(SpectrumConsoleSkin.None, "None (Borderless)", system,
                SKColors.Transparent, SKColors.Transparent, SKColor.Parse("#11131A"), SKColor.Parse("#11131A"),
                SKColor.Parse("#8B5CF6"), SKColor.Parse("#06B6D4"), SKColors.White, SKColor.Parse("#22C55E"),
                SpectrumShellForm.Rubber48K, false, false, false, "STORM SPECTRUM");
        }
        if (skin == SpectrumConsoleSkin.CustomBezel)
        {
            var fallback = AllPalettes.FirstOrDefault(p => p.Skin == GetStudioHardwareBezelFor(system)) ?? AllPalettes[1];
            return fallback with { Skin = SpectrumConsoleSkin.CustomBezel, DisplayName = "Custom PNG/WebP Bezel", BezelStyle = StudioBezelStyle.CustomBezel };
        }
        return AllPalettes.FirstOrDefault(p => p.Skin == skin) ?? AllPalettes[1];
    }

    public static bool IsSkinNone(StormSpectrumSystem system, SpectrumAppSettings settings)
        => settings.GetSkinForSystem(system) == SpectrumConsoleSkin.None;

    public static bool ShouldHideSkinForScreen(StormSpectrumSystem system, SpectrumAppSettings settings)
    {
        if (!settings.Enable3DConsoleShell) return true;
        if (IsSkinNone(system, settings)) return true;
        var sr = settings.GetOverlayProfileForSystem(system).ScreenRect;
        if (sr == null) return false;
        if (sr.ScreenPreset == 2) return true;
        if (sr.HideSkinInFullscreen && StormSpectrumUiState.Instance.IsFullscreen) return true;
        return false;
    }

    public static (string? Path, SKRect? Cutout) ImportCustomBezel(
        StormSpectrumSystem system,
        bool isLandscape,
        string sourceFilePath,
        SpectrumAppSettings settings)
    {
        if (string.IsNullOrWhiteSpace(sourceFilePath) || !File.Exists(sourceFilePath))
            return (null, null);

        using var decoded = SKBitmap.Decode(sourceFilePath);
        if (decoded == null || decoded.Width < 16 || decoded.Height < 16)
            return (null, null);

        SKBitmap finalBmp = decoded;
        int maxDim = Math.Max(decoded.Width, decoded.Height);
        if (maxDim > 2560)
        {
            float scale = 2560f / maxDim;
            int nw = Math.Max(16, (int)Math.Round(decoded.Width * scale));
            int nh = Math.Max(16, (int)Math.Round(decoded.Height * scale));
            var resized = decoded.Resize(new SKImageInfo(nw, nh, SKColorType.Bgra8888, SKAlphaType.Premul), SKSamplingOptions.Default);
            if (resized != null) finalBmp = resized;
        }

        try
        {
            StormSpectrumPaths.EnsureDirectories();
            string fileName = $"{system.ToString().ToLowerInvariant()}_{(isLandscape ? "landscape" : "portrait")}.png";
            string dstPath = Path.Combine(StormSpectrumPaths.CustomBezelsDirectory, fileName);
            using (var img = SKImage.FromBitmap(finalBmp))
            using (var data = img.Encode(SKEncodedImageFormat.Png, 100))
            using (var fs = File.Open(dstPath, FileMode.Create, FileAccess.Write, FileShare.None))
            {
                data.SaveTo(fs);
            }

            s_customBezelCache.TryRemove(dstPath, out _);
            var cutout = DetectTransparentCutout(finalBmp);
            long ticks = File.GetLastWriteTimeUtc(dstPath).Ticks;
            var cachedCopy = finalBmp.Copy();
            if (cachedCopy != null)
            {
                s_customBezelCache[dstPath] = new CachedBezelEntry(ticks, cachedCopy, cutout);
            }

            settings.SetCustomBezelPath(system, isLandscape, dstPath);
            settings.SetSkinForSystem(system, SpectrumConsoleSkin.CustomBezel);
            settings.Enable3DConsoleShell = true;
            return (dstPath, cutout);
        }
        finally
        {
            if (!ReferenceEquals(finalBmp, decoded)) finalBmp.Dispose();
        }
    }

    public static void ClearCustomBezel(StormSpectrumSystem system, bool isLandscape, SpectrumAppSettings settings)
    {
        string? existing = settings.GetCustomBezelPath(system, isLandscape);
        if (!string.IsNullOrWhiteSpace(existing))
        {
            s_customBezelCache.TryRemove(existing, out var old);
            old?.Bitmap.Dispose();
            try { if (File.Exists(existing)) File.Delete(existing); } catch { }
        }
        settings.SetCustomBezelPath(system, isLandscape, null);
    }

    private static CachedBezelEntry? LoadCustomBezelCached(string? path)
    {
        if (string.IsNullOrWhiteSpace(path) || !File.Exists(path)) return null;
        long ticks = File.GetLastWriteTimeUtc(path).Ticks;
        if (s_customBezelCache.TryGetValue(path, out var entry) && entry.LastWriteTicks == ticks)
            return entry;

        using var decoded = SKBitmap.Decode(path);
        if (decoded == null || decoded.Width < 16 || decoded.Height < 16) return null;
        var cutout = DetectTransparentCutout(decoded);
        var copy = decoded.Copy();
        if (copy == null) return null;
        var next = new CachedBezelEntry(ticks, copy, cutout);
        s_customBezelCache[path] = next;
        return next;
    }

    /// <summary>
    /// Downsamples a custom bezel bitmap and finds the largest interior transparent aperture (alpha &lt; 32),
    /// returning normalized bounds [0..1] or null if no aperture is found.
    /// </summary>
    public static SKRect? DetectTransparentCutout(SKBitmap bitmap)
    {
        if (bitmap.Width < 16 || bitmap.Height < 16) return null;

        const int maxSampleDim = 160;
        float scale = (float)maxSampleDim / Math.Max(bitmap.Width, bitmap.Height);
        int sw = Math.Clamp((int)(bitmap.Width * scale), 16, maxSampleDim);
        int sh = Math.Clamp((int)(bitmap.Height * scale), 16, maxSampleDim);

        SKBitmap? resized = null;
        SKBitmap sampled = bitmap;
        if (bitmap.Width > maxSampleDim || bitmap.Height > maxSampleDim)
        {
            resized = bitmap.Resize(new SKImageInfo(sw, sh, SKColorType.Bgra8888, SKAlphaType.Unpremul), new SKSamplingOptions(SKFilterMode.Nearest));
            if (resized != null) sampled = resized;
        }

        try
        {
            int w = sampled.Width;
            int h = sampled.Height;
            bool[] isTrans = new bool[w * h];
            for (int y = 0; y < h; y++)
            {
                for (int x = 0; x < w; x++)
                {
                    isTrans[y * w + x] = sampled.GetPixel(x, y).Alpha < 32;
                }
            }

            // Flood-fill exterior transparent pixels touching borders so outer rounded corners don't win
            bool[] isExterior = new bool[w * h];
            int[] queue = new int[w * h];
            int qHead = 0, qTail = 0;

            void EnqueueIfTrans(int idx)
            {
                if (isTrans[idx] && !isExterior[idx])
                {
                    isExterior[idx] = true;
                    queue[qTail++] = idx;
                }
            }

            for (int x = 0; x < w; x++)
            {
                EnqueueIfTrans(x);
                EnqueueIfTrans((h - 1) * w + x);
            }
            for (int y = 0; y < h; y++)
            {
                EnqueueIfTrans(y * w);
                EnqueueIfTrans(y * w + (w - 1));
            }

            while (qHead < qTail)
            {
                int cur = queue[qHead++];
                int cx = cur % w;
                int cy = cur / w;
                if (cx > 0) EnqueueIfTrans(cur - 1);
                if (cx + 1 < w) EnqueueIfTrans(cur + 1);
                if (cy > 0) EnqueueIfTrans(cur - w);
                if (cy + 1 < h) EnqueueIfTrans(cur + w);
            }

            var interior = FindLargestTransRect(w, h, idx => isTrans[idx] && !isExterior[idx]);
            if (interior.HasValue && interior.Value.Area >= (int)(w * h * 0.08f))
            {
                var r = interior.Value;
                return new SKRect((float)r.Left / w, (float)r.Top / h, (float)(r.Right + 1) / w, (float)(r.Bottom + 1) / h);
            }

            var fallback = FindLargestTransRect(w, h, idx => isTrans[idx]);
            if (fallback.HasValue &&
                fallback.Value.Area >= (int)(w * h * 0.12f) &&
                fallback.Value.Width < (int)(w * 0.98f) &&
                fallback.Value.Height < (int)(h * 0.98f))
            {
                var r = fallback.Value;
                return new SKRect((float)r.Left / w, (float)r.Top / h, (float)(r.Right + 1) / w, (float)(r.Bottom + 1) / h);
            }

            return null;
        }
        finally
        {
            resized?.Dispose();
        }
    }

    private readonly record struct IntRect(int Left, int Top, int Right, int Bottom)
    {
        public int Width => Right - Left + 1;
        public int Height => Bottom - Top + 1;
        public int Area => Width * Height;
    }

    private static IntRect? FindLargestTransRect(int w, int h, Func<int, bool> predicate)
    {
        int[] heights = new int[w];
        int[] stack = new int[w + 1];
        int bestArea = 0;
        IntRect? best = null;

        for (int y = 0; y < h; y++)
        {
            int rowOff = y * w;
            for (int x = 0; x < w; x++)
            {
                heights[x] = predicate(rowOff + x) ? heights[x] + 1 : 0;
            }
            int sp = 0;
            for (int x = 0; x <= w; x++)
            {
                int curH = x < w ? heights[x] : 0;
                while (sp > 0 && heights[stack[sp - 1]] > curH)
                {
                    int topIdx = stack[--sp];
                    int rectH = heights[topIdx];
                    int left = sp == 0 ? 0 : stack[sp - 1] + 1;
                    int right = x - 1;
                    int rectW = right - left + 1;
                    int area = rectW * rectH;
                    if (area > bestArea && rectW >= 8 && rectH >= 8)
                    {
                        bestArea = area;
                        best = new IntRect(left, y - rectH + 1, right, y);
                    }
                }
                stack[sp++] = x;
            }
        }
        return best;
    }

    public static Rect ComputeScreenViewport(
        double width,
        double height,
        int nativeW,
        int nativeH,
        StormSpectrumSystem system,
        SpectrumAppSettings settings)
    {
        var overlay = settings.GetOverlayProfileForSystem(system);
        var custom = overlay.ScreenRect;
        string? activeRomKey = StormSpectrumUiState.Instance.IsEmulationActive
            ? StormSpectrumUiState.Instance.Emulator.ActiveRomKey
            : null;
        var scaleMode = (!string.IsNullOrWhiteSpace(activeRomKey)
            ? settings.GetPerGameConfig(activeRomKey)?.ScaleMode
            : null) ?? settings.ScaleMode;
        double srcW = Math.Max(1, nativeW);
        double srcH = Math.Max(1, nativeH);
        double aspect = srcW / srcH;
        bool isLandscape = width > height;

        if (custom != null && (custom.UseCustom || custom.ScreenPreset == 4))
        {
            double boxW = width * Math.Clamp(custom.WidthFraction, 0.20, 1.0);
            double boxH = height * Math.Clamp(custom.HeightFraction, 0.20, 1.0);
            double tw, th;
            if (scaleMode == SpectrumScaleMode.StretchFill)
            {
                tw = boxW; th = boxH;
            }
            else if (scaleMode == SpectrumScaleMode.IntegerPixelPerfect)
            {
                int k = Math.Max(1, (int)Math.Floor(Math.Min(boxW / srcW, boxH / srcH)));
                tw = Math.Min(boxW, srcW * k);
                th = Math.Min(boxH, srcH * k);
            }
            else
            {
                if (boxW / boxH > aspect) { th = boxH; tw = th * aspect; }
                else { tw = boxW; th = tw / aspect; }
            }
            double cx = width * Math.Clamp(custom.CenterX, 0.05, 0.95);
            double cy = height * Math.Clamp(custom.CenterY, 0.05, 0.95);
            double lx = Math.Clamp(cx - tw * 0.5, 0, Math.Max(0, width - tw));
            double ty = Math.Clamp(cy - th * 0.5, 0, Math.Max(0, height - th));
            return new Rect(Math.Round(lx), Math.Round(ty), Math.Round(tw), Math.Round(th));
        }

        int preset = custom?.ScreenPreset ?? 0;
        if (preset == 2) return new Rect(0, 0, Math.Round(width), Math.Round(height));

        if (preset == 1)
        {
            double mW = width / height > aspect ? height * aspect : width;
            double mH = width / height > aspect ? height : width / aspect;
            return new Rect(Math.Round((width - mW) * 0.5), Math.Round((height - mH) * 0.5), Math.Round(mW), Math.Round(mH));
        }

        if (preset == 3)
        {
            int k = Math.Max(1, (int)Math.Floor(Math.Min(width / srcW, height / srcH)));
            double pW = Math.Min(width, srcW * k);
            double pH = Math.Min(height, srcH * k);
            return new Rect(Math.Round((width - pW) * 0.5), Math.Round((height - pH) * 0.5), Math.Round(pW), Math.Round(pH));
        }

        bool none = ShouldHideSkinForScreen(system, settings);
        SpectrumConsoleSkin activeSkin = none ? SpectrumConsoleSkin.None : settings.GetSkinForSystem(system);
        var activePal = GetPalette(activeSkin, system);

        // Custom PNG/WebP Bezel with automatic transparent aperture detection
        if (!none && activeSkin == SpectrumConsoleSkin.CustomBezel)
        {
            string? customPath = settings.GetCustomBezelPath(system, isLandscape);
            var cached = LoadCustomBezelCached(customPath);
            if (cached?.Cutout is SKRect cutout)
            {
                double boxL = cutout.Left * width;
                double boxT = cutout.Top * height;
                double boxW = Math.Max(32, cutout.Width * width);
                double boxH = Math.Max(32, cutout.Height * height);
                if (scaleMode == SpectrumScaleMode.StretchFill)
                    return new Rect(Math.Round(boxL), Math.Round(boxT), Math.Round(boxW), Math.Round(boxH));

                double cw, ch;
                if (scaleMode == SpectrumScaleMode.IntegerPixelPerfect)
                {
                    int k = Math.Max(1, (int)Math.Floor(Math.Min(boxW / srcW, boxH / srcH)));
                    cw = Math.Min(boxW, srcW * k);
                    ch = Math.Min(boxH, srcH * k);
                }
                else
                {
                    if (boxW / boxH > aspect) { ch = boxH; cw = ch * aspect; }
                    else { cw = boxW; ch = cw / aspect; }
                }
                return new Rect(
                    Math.Round(boxL + (boxW - cw) * 0.5),
                    Math.Round(boxT + (boxH - ch) * 0.5),
                    Math.Round(cw),
                    Math.Round(ch));
            }
        }

        // Studio Bezels (and CustomBezel fallback): cutout from bezel_manifest.json with aspect-safe fit
        if (!none && (activePal.IsStudioBezel || activeSkin == SpectrumConsoleSkin.CustomBezel))
        {
            var mEntry = activePal.IsStudioBezel ? TryGetBezelManifestEntry(system, activePal.BezelStyle) : null;
            double boxL, boxT, boxW, boxH;
            if (mEntry != null)
            {
                float cL = isLandscape ? mEntry.CutoutLeft : mEntry.PortraitCutoutLeft;
                float cT = isLandscape ? mEntry.CutoutTop : mEntry.PortraitCutoutTop;
                float cR = isLandscape ? mEntry.CutoutRight : mEntry.PortraitCutoutRight;
                float cB = isLandscape ? mEntry.CutoutBottom : mEntry.PortraitCutoutBottom;
                boxL = cL * width;
                boxT = cT * height;
                boxW = Math.Max(48.0, (cR - cL) * width);
                boxH = Math.Max(48.0, (cB - cT) * height);
            }
            else
            {
                boxW = width * (isLandscape ? 0.6562 : 0.8806);
                boxH = height * (isLandscape ? 0.8756 : 0.2975);
                boxL = (width - boxW) * 0.5;
                boxT = isLandscape ? (height - boxH) * 0.5 : height * 0.17;
            }

            double sw, sh;
            if (scaleMode == SpectrumScaleMode.StretchFill)
            {
                sw = boxW;
                sh = boxH;
            }
            else if (scaleMode == SpectrumScaleMode.IntegerPixelPerfect)
            {
                int k = Math.Max(1, (int)Math.Floor(Math.Min(boxW / srcW, boxH / srcH)));
                sw = Math.Min(boxW, srcW * k);
                sh = Math.Min(boxH, srcH * k);
            }
            else
            {
                if (boxW / boxH > aspect) { sh = boxH; sw = sh * aspect; }
                else { sw = boxW; sh = sw / aspect; }
            }
            double sLeft = boxL + (boxW - sw) * 0.5;
            double sTop = boxT + (boxH - sh) * 0.5;
            return new Rect(Math.Round(sLeft), Math.Round(sTop), Math.Round(sw), Math.Round(sh));
        }

        double padX = none ? 12 : Math.Clamp(width * 0.065, 24, 96);
        double padTop = none ? 10 : Math.Clamp(height * 0.055, 22, 54);
        double padBottom = none ? 12 : Math.Clamp(height * 0.09, 36, 78);

        double availW = Math.Max(80, width - padX * 2);
        double availH = Math.Max(64, height - padTop - padBottom);

        double drawW, drawH;
        if (scaleMode == SpectrumScaleMode.StretchFill && none)
        {
            drawW = availW;
            drawH = availH;
        }
        else if (scaleMode == SpectrumScaleMode.IntegerPixelPerfect)
        {
            int k = Math.Max(1, (int)Math.Floor(Math.Min(availW / srcW, availH / srcH)));
            drawW = Math.Min(availW, srcW * k);
            drawH = Math.Min(availH, srcH * k);
        }
        else
        {
            if (availW / availH > aspect) { drawH = availH; drawW = drawH * aspect; }
            else { drawW = availW; drawH = drawW / aspect; }
        }

        double left = padX + (availW - drawW) * 0.5;
        double top = padTop + (availH - drawH) * 0.5;
        return new Rect(Math.Round(left), Math.Round(top), Math.Round(drawW), Math.Round(drawH));
    }

    public static WriteableBitmap RenderChassis(
        int width,
        int height,
        Rect screenRect,
        SpectrumSkinPalette pal,
        bool nightDimming,
        string? customBezelPath = null)
    {
        int w = Math.Max(64, width);
        int h = Math.Max(64, height);
        var info = new SKImageInfo(w, h, SKColorType.Bgra8888, SKAlphaType.Premul);
        using var surface = SKSurface.Create(info);
        var canvas = surface.Canvas;
        canvas.Clear(SKColors.Transparent);

        var holeRect = new SKRect((float)screenRect.Left, (float)screenRect.Top, (float)screenRect.Right, (float)screenRect.Bottom);

        if (pal.Skin == SpectrumConsoleSkin.CustomBezel)
        {
            var cached = LoadCustomBezelCached(customBezelPath);
            if (cached != null)
            {
                canvas.DrawBitmap(cached.Bitmap, new SKRect(0, 0, w, h));
                using (var clearPaint = new SKPaint { BlendMode = SKBlendMode.Clear })
                {
                    canvas.DrawRect(holeRect, clearPaint);
                }
                if (nightDimming)
                {
                    DrawNightDimOutsideHole(canvas, w, h, holeRect);
                }
                return SurfaceToBitmap(surface, w, h);
            }
            // Fallback to Studio Hardware Bezel if no custom image loaded
            pal = GetPalette(GetStudioHardwareBezelFor(pal.System), pal.System);
        }

        if (pal.Skin != SpectrumConsoleSkin.None)
        {
            if (pal.IsStudioBezel)
            {
                var studioBmp = LoadBundledStudioBezel(pal.System, pal.BezelStyle, h > w, Math.Max(w, h), out var manifestEntry);
                if (studioBmp != null)
                {
                    DrawStudioBezelFrame(canvas, studioBmp, w, h, holeRect, manifestEntry);
                }
                else
                {
                    DrawStudioBezel(canvas, w, h, holeRect, pal);
                }
                using (var clearPaint = new SKPaint { BlendMode = SKBlendMode.Clear })
                {
                    canvas.DrawRect(holeRect, clearPaint);
                }
                if (nightDimming)
                {
                    DrawNightDimOutsideHole(canvas, w, h, holeRect);
                }
            }
            else
            {
                DrawHardware3DShell(canvas, w, h, holeRect, pal, nightDimming);
            }
        }

        return SurfaceToBitmap(surface, w, h);
    }

    private static void DrawStudioBezelFrame(
        SKCanvas canvas,
        SKBitmap bmp,
        int cw,
        int ch,
        SKRect holeRect,
        BezelManifestEntry? entry)
    {
        int bw = Math.Max(4, bmp.Width);
        int bh = Math.Max(4, bmp.Height);
        bool isLandscape = cw >= ch;
        using var paint = new SKPaint { IsAntialias = true };

        if (isLandscape && bw >= bh)
        {
            using var bgFill = new SKPaint { Color = SKColor.Parse("#06080E") };
            canvas.DrawRect(0, 0, cw, ch, bgFill);

            float cutL = entry?.CutoutLeft ?? 0.1719f;
            float cutR = entry?.CutoutRight ?? 0.8281f;
            float cutT = entry?.CutoutTop ?? 0.0622f;
            float cutB = entry?.CutoutBottom ?? 0.9378f;

            int srcCutLeft = Math.Clamp((int)Math.Round(bw * cutL), 4, bw / 2 - 4);
            int srcCutRight = Math.Clamp((int)Math.Round(bw * cutR), bw / 2 + 4, bw - 4);
            int srcCutTop = Math.Clamp((int)Math.Round(bh * cutT), 0, bh / 2 - 4);
            int srcCutBot = Math.Clamp((int)Math.Round(bh * cutB), bh / 2 + 4, bh);

            float dstLeft = Math.Clamp(holeRect.Left, 0f, cw);
            float dstRight = Math.Clamp(holeRect.Right, dstLeft, cw);
            float dstTop = Math.Clamp(holeRect.Top, 0f, ch);
            float dstBot = Math.Clamp(holeRect.Bottom, dstTop, ch);

            if (dstLeft > 0f)
                canvas.DrawBitmap(bmp, new SKRect(0, 0, srcCutLeft, bh), new SKRect(0, 0, dstLeft, ch), paint);
            if (cw - dstRight > 0f)
                canvas.DrawBitmap(bmp, new SKRect(srcCutRight, 0, bw, bh), new SKRect(dstRight, 0, cw, ch), paint);
            if (dstRight > dstLeft && dstTop > 0f && srcCutTop > 0)
                canvas.DrawBitmap(bmp, new SKRect(srcCutLeft, 0, srcCutRight, srcCutTop), new SKRect(dstLeft, 0, dstRight, dstTop), paint);
            if (dstRight > dstLeft && ch - dstBot > 0f && bh - srcCutBot > 0)
                canvas.DrawBitmap(bmp, new SKRect(srcCutLeft, srcCutBot, srcCutRight, bh), new SKRect(dstLeft, dstBot, dstRight, ch), paint);
        }
        else if (!isLandscape && bh >= bw)
        {
            float cutL = entry?.PortraitCutoutLeft ?? 0.0597f;
            float cutR = entry?.PortraitCutoutRight ?? 0.9403f;
            float cutT = entry?.PortraitCutoutTop ?? 0.17f;
            float cutB = entry?.PortraitCutoutBottom ?? 0.4675f;

            int srcCutLeft = Math.Clamp((int)Math.Round(bw * cutL), 4, bw / 2 - 4);
            int srcCutRight = Math.Clamp((int)Math.Round(bw * cutR), bw / 2 + 4, bw - 4);
            int srcCutTop = Math.Clamp((int)Math.Round(bh * cutT), 4, bh / 2);
            int srcCutBot = Math.Clamp((int)Math.Round(bh * cutB), srcCutTop + 4, bh - 4);

            float dstTop = Math.Clamp(holeRect.Top, 0f, ch);
            float dstBot = Math.Clamp(holeRect.Bottom, dstTop, ch);
            float dstLeft = Math.Clamp(holeRect.Left, 0f, cw);
            float dstRight = Math.Clamp(holeRect.Right, dstLeft, cw);

            if (dstTop > 0f)
                canvas.DrawBitmap(bmp, new SKRect(0, 0, bw, srcCutTop), new SKRect(0, 0, cw, dstTop), paint);
            if (ch - dstBot > 0f)
                canvas.DrawBitmap(bmp, new SKRect(0, srcCutBot, bw, bh), new SKRect(0, dstBot, cw, ch), paint);
            if (dstBot > dstTop && dstLeft > 0f)
                canvas.DrawBitmap(bmp, new SKRect(0, srcCutTop, srcCutLeft, srcCutBot), new SKRect(0, dstTop, dstLeft, dstBot), paint);
            if (dstBot > dstTop && cw - dstRight > 0f)
                canvas.DrawBitmap(bmp, new SKRect(srcCutRight, srcCutTop, bw, srcCutBot), new SKRect(dstRight, dstTop, cw, dstBot), paint);
        }
        else
        {
            // Aspect-safe uniform cover fit fallback when orientation of asset differs from container
            float scale = Math.Max((float)cw / bw, (float)ch / bh);
            float dw = bw * scale;
            float dh = bh * scale;
            float dx = (cw - dw) * 0.5f;
            float dy = (ch - dh) * 0.5f;
            canvas.DrawBitmap(bmp, new SKRect(dx, dy, dx + dw, dy + dh), paint);
        }
    }

    private static void DrawNightDimOutsideHole(SKCanvas canvas, int w, int h, SKRect holeRect)
    {
        canvas.Save();
        using var clipPath = new SKPath();
        clipPath.AddRect(new SKRect(0, 0, w, h));
        clipPath.AddRect(holeRect);
        clipPath.FillType = SKPathFillType.EvenOdd;
        canvas.ClipPath(clipPath);
        using var dim = new SKPaint { Color = new SKColor(0, 0, 0, 88) };
        canvas.DrawRect(0, 0, w, h, dim);
        canvas.Restore();
    }

    private static WriteableBitmap SurfaceToBitmap(SKSurface surface, int w, int h)
    {
        var wb = new WriteableBitmap(new PixelSize(w, h), new Vector(96, 96), PixelFormat.Bgra8888, AlphaFormat.Premul);
        using var locked = wb.Lock();
        surface.ReadPixels(new SKImageInfo(w, h, SKColorType.Bgra8888, SKAlphaType.Premul), locked.Address, locked.RowBytes, 0, 0);
        return wb;
    }

    public static WriteableBitmap RenderMiniThumbnail(SpectrumSkinPalette pal, int width = 158, int height = 102)
    {
        var screenRect = pal.IsStudioBezel || pal.BezelStyle == StudioBezelStyle.CustomBezel
            ? new Rect(Math.Round(width * 0.1719), Math.Round(height * 0.0622), Math.Round(width * 0.6562), Math.Round(height * 0.8756))
            : new Rect(22, 14, width - 44, height - 34);
        return RenderChassis(width, height, screenRect, pal, nightDimming: false);
    }

    // =========================================================================
    // 30 Studio Bezels (Hardware Bezel, CRT Monitor Bezel, Neon Pillar Bezel)
    // =========================================================================

    private static void DrawStudioBezel(SKCanvas canvas, int w, int h, SKRect sr, SpectrumSkinPalette pal)
    {
        bool isLandscape = w > h;
        canvas.Save();
        using var outerClip = new SKPath();
        outerClip.AddRect(new SKRect(0, 0, w, h));
        outerClip.AddRoundRect(sr, 4f, 4f);
        outerClip.FillType = SKPathFillType.EvenOdd;
        canvas.ClipPath(outerClip);

        switch (pal.BezelStyle)
        {
            case StudioBezelStyle.HardwareBezel:
                DrawStudioHardwareBezel(canvas, w, h, sr, pal, isLandscape);
                break;
            case StudioBezelStyle.CrtMonitorBezel:
                DrawStudioCrtMonitorBezel(canvas, w, h, sr, pal, isLandscape);
                break;
            case StudioBezelStyle.NeonPillarBezel:
                DrawStudioNeonPillarBezel(canvas, w, h, sr, pal, isLandscape);
                break;
        }
        canvas.Restore();
    }

    private static void DrawStudioHardwareBezel(SKCanvas canvas, float w, float h, SKRect sr, SpectrumSkinPalette p, bool isLandscape)
    {
        using (var bgPaint = new SKPaint
        {
            Shader = SKShader.CreateLinearGradient(
                new SKPoint(0, 0), new SKPoint(0, h),
                [p.BodyTop, p.BodyBottom, SKColor.Parse("#06080D")],
                SKShaderTileMode.Clamp)
        })
        {
            canvas.DrawRect(0, 0, w, h, bgPaint);
        }

        // Subtle metallic horizontal brushed grain
        using (var grain = new SKPaint { Color = new SKColor(255, 255, 255, 8), StrokeWidth = 1f })
        {
            for (float y = 4f; y < h; y += 5f)
            {
                canvas.DrawLine(0, y, w, y, grain);
            }
        }

        // Crisp recessed viewport bezel frame
        using (var innerStroke = new SKPaint { Color = new SKColor(0, 0, 0, 220), Style = SKPaintStyle.Stroke, StrokeWidth = 4f, IsAntialias = true })
        {
            canvas.DrawRoundRect(new SKRect(sr.Left - 4, sr.Top - 4, sr.Right + 4, sr.Bottom + 4), 6f, 6f, innerStroke);
        }
        using (var outerStroke = new SKPaint { Color = WithAlpha(p.BezelOuter, 190), Style = SKPaintStyle.Stroke, StrokeWidth = 1.6f, IsAntialias = true })
        {
            canvas.DrawRoundRect(new SKRect(sr.Left - 5.5f, sr.Top - 5.5f, sr.Right + 5.5f, sr.Bottom + 5.5f), 7f, 7f, outerStroke);
        }

        if (isLandscape)
        {
            float leftW = sr.Left;
            float rightW = w - sr.Right;

            if (leftW > 12f)
            {
                using var rail = new SKPaint
                {
                    Shader = SKShader.CreateLinearGradient(
                        new SKPoint(0, 8), new SKPoint(0, h - 8),
                        [WithAlpha(p.AccentColor, 40), p.AccentColor, p.SecondaryTrim, WithAlpha(p.AccentColor, 40)],
                        SKShaderTileMode.Clamp),
                    StrokeWidth = 2.2f,
                    IsAntialias = true
                };
                canvas.DrawLine(sr.Left - 8f, 8f, sr.Left - 8f, h - 8f, rail);
            }
            if (rightW > 12f)
            {
                using var rail = new SKPaint
                {
                    Shader = SKShader.CreateLinearGradient(
                        new SKPoint(0, 8), new SKPoint(0, h - 8),
                        [WithAlpha(p.SecondaryTrim, 40), p.SecondaryTrim, p.AccentColor, WithAlpha(p.SecondaryTrim, 40)],
                        SKShaderTileMode.Clamp),
                    StrokeWidth = 2.2f,
                    IsAntialias = true
                };
                canvas.DrawLine(sr.Right + 8f, 8f, sr.Right + 8f, h - 8f, rail);
            }

            if (leftW >= 28f)
            {
                float lcx = (leftW - 8f) * 0.5f;
                if (leftW >= 44f && h >= 90f)
                {
                    float joySize = Math.Clamp(Math.Min(leftW * 0.68f, h * 0.24f), 20f, 74f);
                    DrawKempstonJoystickGraphic(canvas, new SKPoint(lcx, h * 0.25f), joySize, p);
                }

                float plateW = Math.Clamp(leftW * 0.62f, 16f, 44f);
                float plateH = Math.Clamp(h * 0.38f, 36f, 200f);
                float plateLeft = lcx - plateW * 0.5f;
                float plateTop = h * 0.44f;
                var plateRect = new SKRect(plateLeft, plateTop, plateLeft + plateW, plateTop + plateH);
                using (var platePaint = new SKPaint
                {
                    Shader = SKShader.CreateLinearGradient(
                        new SKPoint(plateLeft, 0), new SKPoint(plateLeft + plateW, 0),
                        [SKColor.Parse("#1F2430"), SKColor.Parse("#3A4254"), SKColor.Parse("#161A23")],
                        SKShaderTileMode.Clamp),
                    IsAntialias = true
                })
                {
                    canvas.DrawRoundRect(plateRect, 6f, 6f, platePaint);
                }
                using (var plateBorder = new SKPaint { Color = WithAlpha(p.AccentColor, 145), Style = SKPaintStyle.Stroke, StrokeWidth = 1.2f, IsAntialias = true })
                {
                    canvas.DrawRoundRect(plateRect, 6f, 6f, plateBorder);
                }

                // Power LED
                DrawLed(canvas, lcx, plateTop - 12f, p.PowerLedColor, 3.2f);

                // Vertical rotated nameplate text (-90 deg)
                canvas.Save();
                float cy = plateTop + plateH * 0.5f;
                canvas.RotateDegrees(-90f, lcx, cy);
                float fontSz = Math.Clamp(plateW * 0.42f, 7.5f, 15.5f);
                using (var font = new SKFont(SKTypeface.FromFamilyName("Segoe UI", SKFontStyle.Bold), fontSz))
                using (var txtPaint = new SKPaint { Color = SKColors.White, IsAntialias = true })
                {
                    canvas.DrawText(p.BrandTitle.ToUpperInvariant(), lcx, cy + fontSz * 0.35f, SKTextAlign.Center, font, txtPaint);
                }
                canvas.Restore();

                DrawDiagonalBrandStripes(canvas, p, 10f, h - 12f, Math.Clamp(leftW * 0.08f, 4f, 9f), Math.Clamp(h * 0.08f, 12f, 34f));
            }

            if (rightW >= 28f)
            {
                float rcx = sr.Right + 8f + (rightW - 8f) * 0.5f;
                if (rightW >= 44f && h >= 90f)
                {
                    float hwSize = Math.Clamp(Math.Min(rightW * 0.72f, h * 0.24f), 22f, 80f);
                    DrawHardwareSilhouetteGraphic(canvas, new SKPoint(rcx, h * 0.25f), hwSize, p);
                }

                float plateW = Math.Clamp(rightW * 0.60f, 16f, 42f);
                float plateH = Math.Clamp(h * 0.36f, 36f, 190f);
                float plateLeft = rcx - plateW * 0.5f;
                float plateTop = h * 0.45f;
                var plateRect = new SKRect(plateLeft, plateTop, plateLeft + plateW, plateTop + plateH);
                using (var platePaint = new SKPaint
                {
                    Shader = SKShader.CreateLinearGradient(
                        new SKPoint(plateLeft, 0), new SKPoint(plateLeft + plateW, 0),
                        [SKColor.Parse("#161A23"), SKColor.Parse("#333B4C"), SKColor.Parse("#1A1E28")],
                        SKShaderTileMode.Clamp),
                    IsAntialias = true
                })
                {
                    canvas.DrawRoundRect(plateRect, 6f, 6f, platePaint);
                }
                using (var plateBorder = new SKPaint { Color = WithAlpha(p.SecondaryTrim, 145), Style = SKPaintStyle.Stroke, StrokeWidth = 1.2f, IsAntialias = true })
                {
                    canvas.DrawRoundRect(plateRect, 6f, 6f, plateBorder);
                }

                canvas.Save();
                float cy = plateTop + plateH * 0.5f;
                canvas.RotateDegrees(90f, rcx, cy);
                float fontSz = Math.Clamp(plateW * 0.38f, 7.5f, 13.5f);
                using (var font = new SKFont(SKTypeface.FromFamilyName("Consolas", SKFontStyle.Bold), fontSz))
                using (var txtPaint = new SKPaint { Color = SKColor.Parse("#E2E8F0"), IsAntialias = true })
                {
                    string subLabel = string.IsNullOrWhiteSpace(p.Subtitle) ? "ZX SPECTRUM" : p.Subtitle.ToUpperInvariant();
                    canvas.DrawText(subLabel, rcx, cy + fontSz * 0.35f, SKTextAlign.Center, font, txtPaint);
                }
                canvas.Restore();

                DrawDiagonalBrandStripes(canvas, p, Math.Min(w - 44f, sr.Right + 14f), h - 12f, Math.Clamp(rightW * 0.08f, 4f, 9f), Math.Clamp(h * 0.08f, 12f, 34f));
            }
        }
        else
        {
            // Portrait: Top Marquee Header + Side Pinstripes + Bottom Console Control Deck Strip
            float headerH = Math.Max(18f, sr.Top - 6f);
            using (var hdrPaint = new SKPaint
            {
                Shader = SKShader.CreateLinearGradient(
                    new SKPoint(0, 0), new SKPoint(0, headerH),
                    [SKColor.Parse("#11151E"), SKColor.Parse("#232A38"), SKColor.Parse("#10131B")],
                    SKShaderTileMode.Clamp)
            })
            {
                canvas.DrawRect(0, 0, w, headerH, hdrPaint);
            }
            using (var accLine = new SKPaint { Color = p.AccentColor, StrokeWidth = 2f, IsAntialias = true })
            {
                canvas.DrawLine(10f, headerH - 1.5f, w - 10f, headerH - 1.5f, accLine);
            }

            float ledY = headerH * 0.52f;
            DrawLed(canvas, 18f, ledY, p.PowerLedColor, 3f);
            DrawDiagonalBrandStripes(canvas, p, Math.Max(w * 0.65f, w - 58f), headerH - 4f, 6f, Math.Clamp(headerH * 0.58f, 10f, 26f));

            float titleSz = Math.Clamp(headerH * 0.38f, 9.5f, 17f);
            using (var font = new SKFont(SKTypeface.FromFamilyName("Segoe UI", SKFontStyle.Bold), titleSz))
            using (var txt = new SKPaint { Color = SKColors.White, IsAntialias = true })
            {
                canvas.DrawText(p.BrandTitle.ToUpperInvariant(), 32f, ledY + titleSz * 0.35f, SKTextAlign.Left, font, txt);
            }

            if (sr.Left > 8f)
            {
                using var pl = new SKPaint { Color = WithAlpha(p.AccentColor, 180), StrokeWidth = 1.6f };
                canvas.DrawLine(sr.Left - 4f, sr.Top, sr.Left - 4f, sr.Bottom, pl);
            }
            if (w - sr.Right > 8f)
            {
                using var pr = new SKPaint { Color = WithAlpha(p.SecondaryTrim, 180), StrokeWidth = 1.6f };
                canvas.DrawLine(sr.Right + 4f, sr.Top, sr.Right + 4f, sr.Bottom, pr);
            }

            float deckTop = sr.Bottom + 6f;
            float deckH = Math.Min(56f, h - deckTop);
            if (deckH >= 20f)
            {
                using (var deckPaint = new SKPaint
                {
                    Shader = SKShader.CreateLinearGradient(
                        new SKPoint(0, deckTop), new SKPoint(0, deckTop + deckH),
                        [SKColor.Parse("#202634"), SKColor.Parse("#121620"), SKColor.Parse("#07090E")],
                        SKShaderTileMode.Clamp)
                })
                {
                    canvas.DrawRect(0, deckTop, w, deckH, deckPaint);
                }
                using (var line = new SKPaint { Color = WithAlpha(p.BezelOuter, 130), StrokeWidth = 1.4f })
                {
                    canvas.DrawLine(0, deckTop, w, deckTop, line);
                }
                float iconR = Math.Clamp(deckH * 0.30f, 6f, 14f);
                DrawKempstonJoystickGraphic(canvas, new SKPoint(sr.Left + iconR + 10f, deckTop + deckH * 0.5f), iconR * 2f, p);
                DrawHardwareSilhouetteGraphic(canvas, new SKPoint(sr.Right - iconR - 10f, deckTop + deckH * 0.5f), iconR * 2.1f, p);

                float subSz = Math.Clamp(deckH * 0.30f, 8.5f, 12.5f);
                using (var font = new SKFont(SKTypeface.FromFamilyName("Consolas", SKFontStyle.Bold), subSz))
                using (var txt = new SKPaint { Color = SKColor.Parse("#CBD5E1"), IsAntialias = true })
                {
                    string subLabel = string.IsNullOrWhiteSpace(p.Subtitle) ? "STORM SPECTRUM" : p.Subtitle.ToUpperInvariant();
                    canvas.DrawText(subLabel, w * 0.5f, deckTop + deckH * 0.58f, SKTextAlign.Center, font, txt);
                }
            }
        }
    }

    private static void DrawStudioCrtMonitorBezel(SKCanvas canvas, float w, float h, SKRect sr, SpectrumSkinPalette p, bool isLandscape)
    {
        float cx = sr.MidX;
        float cy = sr.MidY;
        using (var bg = new SKPaint
        {
            Shader = SKShader.CreateRadialGradient(
                new SKPoint(cx, cy), Math.Max(w, h) * 0.85f,
                [SKColor.Parse("#2A2F3A"), SKColor.Parse("#14171F"), SKColor.Parse("#090B0F")],
                SKShaderTileMode.Clamp)
        })
        {
            canvas.DrawRect(0, 0, w, h, bg);
        }

        float padX = isLandscape ? Math.Clamp(sr.Left * 0.25f, 8f, 22f) : 10f;
        float padY = isLandscape ? 8f : Math.Clamp(sr.Top * 0.22f, 8f, 20f);
        var monRect = new SKRect(
            Math.Max(4f, sr.Left - padX),
            Math.Max(4f, sr.Top - padY),
            Math.Min(w - 4f, sr.Right + padX),
            Math.Min(h - 4f, sr.Bottom + padY));

        using (var s1 = new SKPaint { Color = SKColor.Parse("#0B0D12"), Style = SKPaintStyle.Stroke, StrokeWidth = 4f, IsAntialias = true })
        {
            canvas.DrawRoundRect(monRect, 18f, 18f, s1);
        }
        using (var s2 = new SKPaint { Color = new SKColor(71, 85, 105, 140), Style = SKPaintStyle.Stroke, StrokeWidth = 1.5f, IsAntialias = true })
        {
            canvas.DrawRoundRect(new SKRect(monRect.Left - 2f, monRect.Top - 2f, monRect.Right + 2f, monRect.Bottom + 2f), 20f, 20f, s2);
        }
        using (var spec = new SKPaint
        {
            Shader = SKShader.CreateLinearGradient(
                new SKPoint(sr.Left, sr.Top), new SKPoint(sr.Right, sr.Bottom),
                [new SKColor(255, 255, 255, 42), SKColors.Transparent, new SKColor(255, 255, 255, 16)],
                SKShaderTileMode.Clamp),
            Style = SKPaintStyle.Stroke,
            StrokeWidth = 3.5f,
            IsAntialias = true
        })
        {
            canvas.DrawRoundRect(new SKRect(sr.Left - 4f, sr.Top - 4f, sr.Right + 4f, sr.Bottom + 4f), 8f, 8f, spec);
        }

        if (isLandscape)
        {
            float leftW = sr.Left;
            float rightW = w - sr.Right;
            if (leftW >= 30f)
            {
                DrawSpeakerLouvers(canvas, 10f, h * 0.22f, Math.Max(12f, leftW - 24f), h * 0.42f, p.AccentColor);
                DrawLed(canvas, leftW * 0.5f, h * 0.76f, p.PowerLedColor, 3.5f);
                float sz = Math.Clamp(leftW * 0.14f, 7f, 11f);
                using var font = new SKFont(SKTypeface.FromFamilyName("Consolas", SKFontStyle.Bold), sz);
                using var txt = new SKPaint { Color = SKColor.Parse("#CBD5E1"), IsAntialias = true };
                canvas.DrawText("RGB CRT", leftW * 0.5f, h * 0.85f, SKTextAlign.Center, font, txt);
            }
            if (rightW >= 30f)
            {
                DrawSpeakerLouvers(canvas, sr.Right + 14f, h * 0.22f, Math.Max(12f, rightW - 24f), h * 0.42f, p.SecondaryTrim);
                float rcx = sr.Right + rightW * 0.5f;
                float dialR = Math.Clamp(rightW * 0.14f, 6f, 14f);
                foreach (float dy in new[] { h * 0.74f, h * 0.86f })
                {
                    using var outer = new SKPaint { Color = SKColor.Parse("#0A0C10"), IsAntialias = true };
                    using var inner = new SKPaint { Color = SKColor.Parse("#334155"), IsAntialias = true };
                    using var tick = new SKPaint { Color = p.AccentColor, StrokeWidth = 2f, IsAntialias = true };
                    canvas.DrawCircle(rcx, dy, dialR + 2f, outer);
                    canvas.DrawCircle(rcx, dy, dialR, inner);
                    canvas.DrawLine(rcx, dy, rcx + dialR * 0.6f, dy - dialR * 0.5f, tick);
                }
            }
        }
        else
        {
            float headerH = Math.Max(16f, sr.Top - 4f);
            DrawLed(canvas, 20f, headerH * 0.5f, p.PowerLedColor, 2.8f);
            float sz = Math.Clamp(headerH * 0.34f, 9f, 15f);
            using (var font = new SKFont(SKTypeface.FromFamilyName("Consolas", SKFontStyle.Bold), sz))
            using (var txt = new SKPaint { Color = SKColor.Parse("#E2E8F0"), IsAntialias = true })
            {
                canvas.DrawText($"{p.BrandTitle.ToUpperInvariant()}  CRT", w * 0.5f, headerH * 0.60f, SKTextAlign.Center, font, txt);
            }

            float deckTop = sr.Bottom + 8f;
            float deckH = Math.Min(48f, h - deckTop);
            if (deckH >= 18f)
            {
                float lw = Math.Max(30f, sr.Width * 0.32f);
                DrawSpeakerLouvers(canvas, sr.Left + 8f, deckTop + 6f, lw, deckH - 12f, p.AccentColor);
                DrawSpeakerLouvers(canvas, sr.Right - lw - 8f, deckTop + 6f, lw, deckH - 12f, p.SecondaryTrim);
            }
        }
    }

    private static void DrawStudioNeonPillarBezel(SKCanvas canvas, float w, float h, SKRect sr, SpectrumSkinPalette p, bool isLandscape)
    {
        using (var bg = new SKPaint
        {
            Shader = SKShader.CreateLinearGradient(
                new SKPoint(0, 0), new SKPoint(0, h),
                [SKColor.Parse("#060812"), SKColor.Parse("#0B1122"), SKColor.Parse("#05070E")],
                SKShaderTileMode.Clamp)
        })
        {
            canvas.DrawRect(0, 0, w, h, bg);
        }

        using (var gxPaint = new SKPaint { Color = WithAlpha(p.AccentColor, 14), StrokeWidth = 1f })
        {
            for (float gx = 28f; gx < w; gx += 28f) canvas.DrawLine(gx, 0, gx, h, gxPaint);
        }
        using (var gyPaint = new SKPaint { Color = WithAlpha(p.SecondaryTrim, 12), StrokeWidth = 1f })
        {
            for (float gy = 28f; gy < h; gy += 28f) canvas.DrawLine(0, gy, w, gy, gyPaint);
        }

        using (var b1 = new SKPaint
        {
            Shader = SKShader.CreateLinearGradient(
                new SKPoint(sr.Left, sr.Top), new SKPoint(sr.Right, sr.Bottom),
                [p.AccentColor, p.SecondaryTrim, p.AccentColor],
                SKShaderTileMode.Clamp),
            Style = SKPaintStyle.Stroke,
            StrokeWidth = 2.8f,
            IsAntialias = true
        })
        {
            canvas.DrawRoundRect(new SKRect(sr.Left - 3f, sr.Top - 3f, sr.Right + 3f, sr.Bottom + 3f), 8f, 8f, b1);
        }
        using (var b2 = new SKPaint
        {
            Shader = SKShader.CreateLinearGradient(
                new SKPoint(sr.Left, sr.Top), new SKPoint(sr.Right, sr.Bottom),
                [WithAlpha(p.AccentColor, 65), WithAlpha(p.SecondaryTrim, 65)],
                SKShaderTileMode.Clamp),
            Style = SKPaintStyle.Stroke,
            StrokeWidth = 5f,
            IsAntialias = true
        })
        {
            canvas.DrawRoundRect(new SKRect(sr.Left - 8f, sr.Top - 8f, sr.Right + 8f, sr.Bottom + 8f), 12f, 12f, b2);
        }

        if (isLandscape)
        {
            float leftW = sr.Left;
            float rightW = w - sr.Right;
            if (leftW >= 20f)
            {
                using var r1 = new SKPaint { Color = p.AccentColor, StrokeWidth = 2.5f, IsAntialias = true };
                using var r2 = new SKPaint { Color = p.SecondaryTrim, StrokeWidth = 2f, IsAntialias = true };
                canvas.DrawLine(10f, 16f, 10f, h - 16f, r1);
                canvas.DrawLine(sr.Left - 12f, 16f, sr.Left - 12f, h - 16f, r2);

                float cx = leftW * 0.5f;
                float r = Math.Clamp(leftW * 0.24f, 8f, 24f);
                DrawNeonPrismEmblem(canvas, new SKPoint(cx, h * 0.22f), r, p.AccentColor, p.SecondaryTrim);

                canvas.Save();
                canvas.RotateDegrees(-90f, cx, h * 0.62f);
                float sz = Math.Clamp(leftW * 0.24f, 7.5f, 15f);
                using var font = new SKFont(SKTypeface.FromFamilyName("Segoe UI", SKFontStyle.Bold), sz);
                using var txt = new SKPaint { Color = p.AccentColor, IsAntialias = true };
                canvas.DrawText(p.BrandTitle.ToUpperInvariant(), cx, h * 0.62f + sz * 0.34f, SKTextAlign.Center, font, txt);
                canvas.Restore();
            }
            if (rightW >= 20f)
            {
                using var r1 = new SKPaint { Color = p.SecondaryTrim, StrokeWidth = 2.5f, IsAntialias = true };
                using var r2 = new SKPaint { Color = p.AccentColor, StrokeWidth = 2f, IsAntialias = true };
                canvas.DrawLine(w - 10f, 16f, w - 10f, h - 16f, r1);
                canvas.DrawLine(sr.Right + 12f, 16f, sr.Right + 12f, h - 16f, r2);

                float cx = sr.Right + rightW * 0.5f;
                float r = Math.Clamp(rightW * 0.24f, 8f, 24f);
                DrawNeonPrismEmblem(canvas, new SKPoint(cx, h * 0.22f), r, p.SecondaryTrim, p.AccentColor);

                canvas.Save();
                canvas.RotateDegrees(90f, cx, h * 0.62f);
                float sz = Math.Clamp(rightW * 0.20f, 7.5f, 13f);
                using var font = new SKFont(SKTypeface.FromFamilyName("Consolas", SKFontStyle.Bold), sz);
                using var txt = new SKPaint { Color = SKColor.Parse("#E2E8F0"), IsAntialias = true };
                string subLabel = string.IsNullOrWhiteSpace(p.Subtitle) ? "ZX SPECTRUM" : p.Subtitle.ToUpperInvariant();
                canvas.DrawText(subLabel, cx, h * 0.62f + sz * 0.34f, SKTextAlign.Center, font, txt);
                canvas.Restore();
            }
        }
        else
        {
            float headerH = Math.Max(18f, sr.Top - 6f);
            float er = Math.Clamp(headerH * 0.28f, 6f, 13f);
            DrawNeonPrismEmblem(canvas, new SKPoint(22f, headerH * 0.5f), er, p.AccentColor, p.SecondaryTrim);
            DrawNeonPrismEmblem(canvas, new SKPoint(w - 22f, headerH * 0.5f), er, p.SecondaryTrim, p.AccentColor);

            float sz = Math.Clamp(headerH * 0.36f, 9.5f, 16f);
            using (var font = new SKFont(SKTypeface.FromFamilyName("Segoe UI", SKFontStyle.Bold), sz))
            using (var txt = new SKPaint { Color = p.AccentColor, IsAntialias = true })
            {
                canvas.DrawText(p.BrandTitle.ToUpperInvariant(), w * 0.5f, headerH * 0.62f, SKTextAlign.Center, font, txt);
            }

            float barY = Math.Min(h - 8f, sr.Bottom + 14f);
            using var barPaint = new SKPaint
            {
                Shader = SKShader.CreateLinearGradient(
                    new SKPoint(12f, barY), new SKPoint(w - 12f, barY),
                    [SKColors.Transparent, p.AccentColor, p.SecondaryTrim, SKColors.Transparent],
                    SKShaderTileMode.Clamp),
                StrokeWidth = 2.5f,
                IsAntialias = true
            };
            canvas.DrawLine(12f, barY, w - 12f, barY, barPaint);
        }
    }

    private static void DrawKempstonJoystickGraphic(SKCanvas canvas, SKPoint center, float sizePx, SpectrumSkinPalette p)
    {
        float half = sizePx * 0.5f;
        canvas.Save();
        canvas.RotateDegrees(-12f, center.X, center.Y);
        var box = new SKRect(center.X - half * 0.85f, center.Y - half * 0.45f, center.X + half * 0.85f, center.Y + half * 0.85f);
        using (var bg = new SKPaint { Color = SKColor.Parse("#14171F"), IsAntialias = true })
        {
            canvas.DrawRoundRect(box, 6f, 6f, bg);
        }
        using (var br = new SKPaint { Color = WithAlpha(p.BezelOuter, 180), Style = SKPaintStyle.Stroke, StrokeWidth = 1.4f, IsAntialias = true })
        {
            canvas.DrawRoundRect(box, 6f, 6f, br);
        }
        using (var fire = new SKPaint { Color = p.SecondaryTrim, IsAntialias = true })
        {
            canvas.DrawCircle(center.X - half * 0.42f, center.Y - half * 0.15f, Math.Max(2.5f, sizePx * 0.11f), fire);
        }
        using (var shaft = new SKPaint { Color = SKColor.Parse("#94A3B8"), StrokeWidth = Math.Max(2f, sizePx * 0.09f), StrokeCap = SKStrokeCap.Round, IsAntialias = true })
        {
            canvas.DrawLine(center.X + half * 0.08f, center.Y - half * 0.12f, center.X + half * 0.08f, center.Y - half * 0.75f, shaft);
        }
        using (var ball = new SKPaint { Color = p.AccentColor, IsAntialias = true })
        {
            canvas.DrawCircle(center.X + half * 0.08f, center.Y - half * 0.78f, Math.Max(4f, sizePx * 0.20f), ball);
        }
        using (var gloss = new SKPaint { Color = new SKColor(255, 255, 255, 140), IsAntialias = true })
        {
            canvas.DrawCircle(center.X + half * 0.02f, center.Y - half * 0.84f, Math.Max(1.5f, sizePx * 0.07f), gloss);
        }
        canvas.Restore();
    }

    private static void DrawHardwareSilhouetteGraphic(SKCanvas canvas, SKPoint center, float sizePx, SpectrumSkinPalette p)
    {
        float w = sizePx;
        float h = sizePx * 0.62f;
        canvas.Save();
        canvas.RotateDegrees(12f, center.X, center.Y);
        var box = new SKRect(center.X - w * 0.5f, center.Y - h * 0.5f, center.X + w * 0.5f, center.Y + h * 0.5f);
        using (var bg = new SKPaint { Color = SKColor.Parse("#171B24"), IsAntialias = true })
        {
            canvas.DrawRoundRect(box, 5f, 5f, bg);
        }
        using (var br = new SKPaint { Color = WithAlpha(p.BezelOuter, 180), Style = SKPaintStyle.Stroke, StrokeWidth = 1.4f, IsAntialias = true })
        {
            canvas.DrawRoundRect(box, 5f, 5f, br);
        }
        if (p.Form == SpectrumShellForm.AmstradPlus2)
        {
            float r = Math.Max(2.5f, h * 0.18f);
            using var reel = new SKPaint { Color = SKColor.Parse("#94A3B8"), Style = SKPaintStyle.Stroke, StrokeWidth = 1.4f, IsAntialias = true };
            canvas.DrawCircle(center.X - w * 0.20f, center.Y - h * 0.12f, r, reel);
            canvas.DrawCircle(center.X + w * 0.20f, center.Y - h * 0.12f, r, reel);
        }
        else if (p.Form is SpectrumShellForm.AmstradPlus3 or SpectrumShellForm.SovietClone or SpectrumShellForm.SinclairQl)
        {
            using var slot = new SKPaint { Color = SKColor.Parse("#090B10"), IsAntialias = true };
            canvas.DrawRoundRect(new SKRect(box.Left + w * 0.14f, box.Top + h * 0.22f, box.Left + w * 0.86f, box.Top + h * 0.38f), 2f, 2f, slot);
            using var led = new SKPaint { Color = p.PowerLedColor, IsAntialias = true };
            canvas.DrawCircle(box.Left + w * 0.80f, box.Top + h * 0.50f, Math.Max(1.8f, h * 0.08f), led);
        }
        float keyAreaTop = box.Top + h * 0.54f;
        float keyW = w * 0.76f;
        float keyLeft = box.Left + w * 0.12f;
        using var keyPaint = new SKPaint { Color = SKColor.Parse("#64748B"), StrokeWidth = Math.Max(1.5f, h * 0.07f), IsAntialias = true };
        for (int row = 0; row <= 2; row++)
        {
            float ry = keyAreaTop + row * (h * 0.13f);
            canvas.DrawLine(keyLeft, ry, keyLeft + keyW, ry, keyPaint);
        }
        canvas.Restore();
    }

    private static void DrawDiagonalBrandStripes(SKCanvas canvas, SpectrumSkinPalette p, float xStart, float yBottom, float stripeW, float stripeH)
    {
        SKColor[] colors = p.Form switch
        {
            SpectrumShellForm.NextDesktop => [SKColor.Parse("#00E5FF"), SKColor.Parse("#EC4899"), SKColor.Parse("#FACC15"), SKColor.Parse("#22C55E")],
            SpectrumShellForm.SamCoupe => [SKColor.Parse("#3B82F6"), SKColor.Parse("#EF4444"), SKColor.Parse("#FACC15")],
            SpectrumShellForm.SovietClone => [p.AccentColor, p.SecondaryTrim, SKColor.Parse("#E2E8F0")],
            _ => [SKColor.Parse("#EF4444"), SKColor.Parse("#FACC15"), SKColor.Parse("#22C55E"), SKColor.Parse("#00E5FF")],
        };

        float yTop = yBottom - stripeH;
        for (int i = 0; i < colors.Length; i++)
        {
            float sx = xStart + i * (stripeW + 2.5f);
            using var path = new SKPath();
            path.MoveTo(sx + stripeH * 0.35f, yTop);
            path.LineTo(sx + stripeH * 0.35f + stripeW, yTop);
            path.LineTo(sx + stripeW, yBottom);
            path.LineTo(sx, yBottom);
            path.Close();
            using var sp = new SKPaint { Color = colors[i], IsAntialias = true };
            canvas.DrawPath(path, sp);
        }
    }

    private static void DrawSpeakerLouvers(SKCanvas canvas, float left, float top, float width, float height, SKColor accent)
    {
        var rect = new SKRect(left, top, left + width, top + height);
        using (var bg = new SKPaint { Color = SKColor.Parse("#0D1017"), IsAntialias = true })
        {
            canvas.DrawRoundRect(rect, 5f, 5f, bg);
        }
        using (var slot = new SKPaint { Color = SKColor.Parse("#334155"), StrokeWidth = 2.2f, StrokeCap = SKStrokeCap.Round, IsAntialias = true })
        {
            for (float y = top + 6f; y < top + height - 5f; y += 7f)
            {
                canvas.DrawLine(left + 4f, y, left + width - 4f, y, slot);
            }
        }
        using (var br = new SKPaint { Color = WithAlpha(accent, 90), Style = SKPaintStyle.Stroke, StrokeWidth = 1f, IsAntialias = true })
        {
            canvas.DrawRoundRect(rect, 5f, 5f, br);
        }
    }

    private static void DrawNeonPrismEmblem(SKCanvas canvas, SKPoint center, float radius, SKColor c1, SKColor c2)
    {
        using var diamond = new SKPath();
        diamond.MoveTo(center.X, center.Y - radius);
        diamond.LineTo(center.X + radius, center.Y);
        diamond.LineTo(center.X, center.Y + radius);
        diamond.LineTo(center.X - radius, center.Y);
        diamond.Close();

        using (var fill = new SKPaint { Color = WithAlpha(c1, 52), IsAntialias = true })
        {
            canvas.DrawPath(diamond, fill);
        }
        using (var stroke = new SKPaint { Color = c1, Style = SKPaintStyle.Stroke, StrokeWidth = 2f, IsAntialias = true })
        {
            canvas.DrawPath(diamond, stroke);
        }
        using (var core = new SKPaint { Color = c2, IsAntialias = true })
        {
            canvas.DrawCircle(center.X, center.Y, radius * 0.28f, core);
        }
    }

    private static void DrawLed(SKCanvas canvas, float x, float y, SKColor color, float coreRadius)
    {
        using (var glow = new SKPaint
        {
            Color = WithAlpha(color, 120),
            MaskFilter = SKMaskFilter.CreateBlur(SKBlurStyle.Normal, 5f),
            IsAntialias = true
        })
        {
            canvas.DrawCircle(x, y, coreRadius * 1.8f, glow);
        }
        using (var core = new SKPaint { Color = color, IsAntialias = true })
        {
            canvas.DrawCircle(x, y, coreRadius, core);
        }
    }

    private static SKColor WithAlpha(SKColor c, byte alpha) => new(c.Red, c.Green, c.Blue, alpha);

    // =========================================================================
    // Classic 34 Procedural 3D Hardware Chassis Renderer
    // =========================================================================

    private static void DrawHardware3DShell(SKCanvas canvas, int w, int h, SKRect screenRect, SpectrumSkinPalette pal, bool nightDimming)
    {
        float pad = Math.Clamp(Math.Min(w, h) * 0.025f, 8f, 24f);
        var bodyRect = new SKRect(pad, pad, w - pad, h - pad);
        float bodyRadius = pal.Form == SpectrumShellForm.Zx80Wedge ? 14f : 22f;

        using (var shPaint = new SKPaint
        {
            Color = new SKColor(0, 0, 0, 170),
            MaskFilter = SKMaskFilter.CreateBlur(SKBlurStyle.Normal, 12f),
            IsAntialias = true
        })
        {
            canvas.DrawRoundRect(new SKRect(bodyRect.Left + 3, bodyRect.Top + 6, bodyRect.Right + 3, bodyRect.Bottom + 8), bodyRadius, bodyRadius, shPaint);
        }

        using (var bodyPaint = new SKPaint
        {
            Shader = SKShader.CreateLinearGradient(
                new SKPoint(bodyRect.Left, bodyRect.Top),
                new SKPoint(bodyRect.Left, bodyRect.Bottom),
                [pal.BodyTop, pal.BodyBottom],
                SKShaderTileMode.Clamp),
            IsAntialias = true
        })
        {
            canvas.DrawRoundRect(bodyRect, bodyRadius, bodyRadius, bodyPaint);
        }

        if (pal.IsTranslucent)
        {
            using var pcbPaint = new SKPaint
            {
                Color = WithAlpha(pal.AccentColor, 38),
                StrokeWidth = 1.5f,
                Style = SKPaintStyle.Stroke,
                IsAntialias = true
            };
            for (float x = bodyRect.Left + 24; x < bodyRect.Right - 24; x += 28)
            {
                canvas.DrawLine(x, bodyRect.Top + 14, x, bodyRect.Bottom - 14, pcbPaint);
            }
        }

        if (pal.HasRainbowStripe)
        {
            SKColor[] rainbow = [SKColor.Parse("#EF4444"), SKColor.Parse("#FACC15"), SKColor.Parse("#22C55E"), SKColor.Parse("#06B6D4")];
            float stripeW = Math.Clamp(w * 0.014f, 6f, 14f);
            float baseX = bodyRect.Right - 58f;
            float baseY = bodyRect.Bottom - 4f;
            for (int i = 0; i < 4; i++)
            {
                using var path = new SKPath();
                float sx = baseX - (3 - i) * (stripeW + 2f);
                path.MoveTo(sx, baseY);
                path.LineTo(sx + stripeW, baseY);
                path.LineTo(sx + stripeW + 24f, baseY - 26f);
                path.LineTo(sx + 24f, baseY - 26f);
                path.Close();
                using var sp = new SKPaint { Color = rainbow[i], IsAntialias = true };
                canvas.DrawPath(path, sp);
            }
        }

        float bezelPad = Math.Clamp(Math.Min(w, h) * 0.018f, 8f, 18f);
        var bezelRect = new SKRect(
            screenRect.Left - bezelPad,
            screenRect.Top - bezelPad,
            screenRect.Right + bezelPad,
            screenRect.Bottom + bezelPad);
        using (var bezelPaint = new SKPaint { Color = pal.BezelInner, IsAntialias = true })
        {
            canvas.DrawRoundRect(bezelRect, 12f, 12f, bezelPaint);
        }
        using (var trimPaint = new SKPaint { Color = pal.BezelOuter, Style = SKPaintStyle.Stroke, StrokeWidth = 2.2f, IsAntialias = true })
        {
            canvas.DrawRoundRect(bezelRect, 12f, 12f, trimPaint);
        }

        using var font = new SKFont(SKTypeface.FromFamilyName("Segoe UI", SKFontStyle.Bold), Math.Clamp(h * 0.024f, 11f, 16f));
        using var txtPaint = new SKPaint { Color = pal.TextColor, IsAntialias = true };
        canvas.DrawText(pal.BrandTitle, bodyRect.Left + 24f, bodyRect.Bottom - 14f, SKTextAlign.Left, font, txtPaint);

        DrawLed(canvas, bodyRect.Left + 14f, bodyRect.Bottom - 18f, pal.PowerLedColor, 3.2f);

        if (pal.Form is SpectrumShellForm.Toastrack128 or SpectrumShellForm.SovietClone or SpectrumShellForm.NextDesktop)
        {
            using var ventPaint = new SKPaint { Color = new SKColor(0, 0, 0, 120), IsAntialias = true };
            for (int v = 0; v < 8; v++)
            {
                float vx = bodyRect.Left + 26f + v * 12f;
                canvas.DrawRoundRect(new SKRect(vx, bodyRect.Top + 7f, vx + 7f, bodyRect.Top + 12f), 2f, 2f, ventPaint);
            }
        }

        using (var clearPaint = new SKPaint { BlendMode = SKBlendMode.Clear })
        {
            canvas.DrawRect(screenRect, clearPaint);
        }

        if (nightDimming)
        {
            using var dim = new SKPaint { Color = new SKColor(0, 0, 0, 85) };
            canvas.DrawRoundRect(bodyRect, bodyRadius, bodyRadius, dim);
        }
    }
}
