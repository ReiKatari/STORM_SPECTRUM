// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using Avalonia;
using Avalonia.Media.Imaging;
using Avalonia.Platform;
using SkiaSharp;
using StormSpectrum.Core.Configuration;
using StormSpectrum.Core.Native;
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
    string BrandTitle
);

/// <summary>
/// SkiaSharp procedural 3D hardware chassis renderer for ALL 34 custom skins (+ None)
/// across all 10 STORM SPECTRUM platforms (ZX Spectrum 16K/48K/+2/+3/Next, Pentagon, Scorpion,
/// ATM Turbo, ZX80, ZX81, Sinclair QL, SAM Coupe, Jupiter Ace).
/// </summary>
public static class SpectrumConsoleSkinRenderer
{
    public static readonly IReadOnlyList<SpectrumSkinPalette> AllPalettes =
    [
        // Sinclair ZX Spectrum (1..12)
        new(SpectrumConsoleSkin.ZxSpectrum16KRubber, "ZX Spectrum 16K (Rubber)", StormSpectrumSystem.ZxSpectrum, SKColor.Parse("#1F2026"), SKColor.Parse("#0D0E12"), SKColor.Parse("#343742"), SKColor.Parse("#111319"), SKColor.Parse("#06B6D4"), SKColor.Parse("#EC4899"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#EF4444"), SpectrumShellForm.Rubber48K, true, false, false, "SINCLAIR ZX SPECTRUM 16K"),
        new(SpectrumConsoleSkin.ZxSpectrum48KClassic, "ZX Spectrum 48K (Rainbow)", StormSpectrumSystem.ZxSpectrum, SKColor.Parse("#1A1B20"), SKColor.Parse("#0A0B0F"), SKColor.Parse("#2D303A"), SKColor.Parse("#101218"), SKColor.Parse("#EC4899"), SKColor.Parse("#22C55E"), SKColor.Parse("#FFFFFF"), SKColor.Parse("#EF4444"), SpectrumShellForm.Rubber48K, true, false, false, "SINCLAIR ZX SPECTRUM 48K"),
        new(SpectrumConsoleSkin.ZxSpectrum48KPlus, "ZX Spectrum 48K+", StormSpectrumSystem.ZxSpectrum, SKColor.Parse("#202229"), SKColor.Parse("#0E1015"), SKColor.Parse("#393D49"), SKColor.Parse("#12141C"), SKColor.Parse("#EF4444"), SKColor.Parse("#3B82F6"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#EF4444"), SpectrumShellForm.Toastrack128, true, false, false, "SINCLAIR ZX SPECTRUM +"),
        new(SpectrumConsoleSkin.ZxSpectrum128KToastrack, "ZX Spectrum 128K Toastrack", StormSpectrumSystem.ZxSpectrum, SKColor.Parse("#1D1F27"), SKColor.Parse("#0B0D12"), SKColor.Parse("#383D4A"), SKColor.Parse("#11131A"), SKColor.Parse("#E11D48"), SKColor.Parse("#06B6D4"), SKColor.Parse("#FFFFFF"), SKColor.Parse("#EF4444"), SpectrumShellForm.Toastrack128, true, false, false, "ZX SPECTRUM 128K"),
        new(SpectrumConsoleSkin.ZxSpectrumPlus2Grey, "ZX Spectrum +2 (Grey)", StormSpectrumSystem.ZxSpectrum, SKColor.Parse("#6F7480"), SKColor.Parse("#484C56"), SKColor.Parse("#363A44"), SKColor.Parse("#181A20"), SKColor.Parse("#EC4899"), SKColor.Parse("#22C55E"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#EF4444"), SpectrumShellForm.AmstradPlus2, true, false, false, "ZX SPECTRUM +2"),
        new(SpectrumConsoleSkin.ZxSpectrumPlus2ABlack, "ZX Spectrum +2A / +2B", StormSpectrumSystem.ZxSpectrum, SKColor.Parse("#212329"), SKColor.Parse("#101116"), SKColor.Parse("#363944"), SKColor.Parse("#121318"), SKColor.Parse("#EC4899"), SKColor.Parse("#FACC15"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#EF4444"), SpectrumShellForm.AmstradPlus2, true, false, false, "ZX SPECTRUM +2A"),
        new(SpectrumConsoleSkin.ZxSpectrumPlus3Disk, "ZX Spectrum +3 (3\" FDD)", StormSpectrumSystem.ZxSpectrum, SKColor.Parse("#1B1C22"), SKColor.Parse("#0C0D11"), SKColor.Parse("#323540"), SKColor.Parse("#101116"), SKColor.Parse("#EC4899"), SKColor.Parse("#3B82F6"), SKColor.Parse("#FFFFFF"), SKColor.Parse("#22C55E"), SpectrumShellForm.AmstradPlus3, true, false, false, "ZX SPECTRUM +3"),
        new(SpectrumConsoleSkin.ZxSpectrumPlus3E, "ZX Spectrum +3e Enhanced", StormSpectrumSystem.ZxSpectrum, SKColor.Parse("#242834"), SKColor.Parse("#11131B"), SKColor.Parse("#3D4457"), SKColor.Parse("#141722"), SKColor.Parse("#06B6D4"), SKColor.Parse("#FACC15"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#22C55E"), SpectrumShellForm.AmstradPlus3, true, false, false, "ZX SPECTRUM +3e"),
        new(SpectrumConsoleSkin.ZxSpectrumSeHarlequin, "ZX Spectrum SE Harlequin", StormSpectrumSystem.ZxSpectrum, SKColor.Parse("#2C1E3E"), SKColor.Parse("#140D20"), SKColor.Parse("#4C326B"), SKColor.Parse("#181026"), SKColor.Parse("#A855F7"), SKColor.Parse("#00E5FF"), SKColor.Parse("#F3E8FF"), SKColor.Parse("#A855F7"), SpectrumShellForm.Toastrack128, true, true, false, "ZX SPECTRUM SE"),
        new(SpectrumConsoleSkin.TimexTc2048, "Timex Computer TC2048", StormSpectrumSystem.ZxSpectrum, SKColor.Parse("#D0D4DC"), SKColor.Parse("#8E96A4"), SKColor.Parse("#383E4A"), SKColor.Parse("#1A1E26"), SKColor.Parse("#EF4444"), SKColor.Parse("#3B82F6"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#EF4444"), SpectrumShellForm.TimexSilver, false, false, true, "TIMEX TC2048"),
        new(SpectrumConsoleSkin.TimexTc2068, "Timex Computer TC2068", StormSpectrumSystem.ZxSpectrum, SKColor.Parse("#D6DAE2"), SKColor.Parse("#9AA2B0"), SKColor.Parse("#333945"), SKColor.Parse("#161A22"), SKColor.Parse("#10B981"), SKColor.Parse("#F59E0B"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#22C55E"), SpectrumShellForm.TimexSilver, false, false, true, "TIMEX TC2068"),
        new(SpectrumConsoleSkin.TimexTs2068, "Timex Sinclair TS2068", StormSpectrumSystem.ZxSpectrum, SKColor.Parse("#363B45"), SKColor.Parse("#1C1F26"), SKColor.Parse("#525866"), SKColor.Parse("#16181F"), SKColor.Parse("#F59E0B"), SKColor.Parse("#38BDF8"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#EF4444"), SpectrumShellForm.TimexSilver, false, false, true, "TIMEX SINCLAIR 2068"),

        // ZX Spectrum Next (13..15)
        new(SpectrumConsoleSkin.ZxNextIssue2, "ZX Spectrum Next Issue 2", StormSpectrumSystem.ZxSpectrumNext, SKColor.Parse("#161922"), SKColor.Parse("#080A0F"), SKColor.Parse("#06B6D4"), SKColor.Parse("#0D1018"), SKColor.Parse("#EC4899"), SKColor.Parse("#06B6D4"), SKColor.Parse("#E0F2FE"), SKColor.Parse("#06B6D4"), SpectrumShellForm.NextDesktop, true, false, false, "ZX SPECTRUM NEXT"),
        new(SpectrumConsoleSkin.ZxNextIssue4, "ZX Spectrum Next Issue 4", StormSpectrumSystem.ZxSpectrumNext, SKColor.Parse("#131D29"), SKColor.Parse("#070B12"), SKColor.Parse("#22D3EE"), SKColor.Parse("#0A1019"), SKColor.Parse("#22D3EE"), SKColor.Parse("#F59E0B"), SKColor.Parse("#ECFEFF"), SKColor.Parse("#22D3EE"), SpectrumShellForm.NextDesktop, true, false, true, "ZX NEXT ISSUE 4"),
        new(SpectrumConsoleSkin.ZxNextNGoPurple, "ZX Next N-GO Translucent", StormSpectrumSystem.ZxSpectrumNext, SKColor.Parse("#4C1D95"), SKColor.Parse("#230D4A"), SKColor.Parse("#A855F7"), SKColor.Parse("#140829"), SKColor.Parse("#C084FC"), SKColor.Parse("#22D3EE"), SKColor.Parse("#F3E8FF"), SKColor.Parse("#22D3EE"), SpectrumShellForm.NextDesktop, true, true, false, "ZX NEXT N-GO"),

        // Pentagon (16..18)
        new(SpectrumConsoleSkin.Pentagon128Ivory, "Pentagon 128 Classic Ivory", StormSpectrumSystem.Pentagon, SKColor.Parse("#DDD8C8"), SKColor.Parse("#ADA693"), SKColor.Parse("#555966"), SKColor.Parse("#1F222A"), SKColor.Parse("#F59E0B"), SKColor.Parse("#B91C1C"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#22C55E"), SpectrumShellForm.SovietClone, false, false, false, "PENTAGON 128K"),
        new(SpectrumConsoleSkin.Pentagon512Slate, "Pentagon 512 Industrial", StormSpectrumSystem.Pentagon, SKColor.Parse("#475569"), SKColor.Parse("#1E293B"), SKColor.Parse("#64748B"), SKColor.Parse("#0F172A"), SKColor.Parse("#38BDF8"), SKColor.Parse("#F59E0B"), SKColor.Parse("#F1F5F9"), SKColor.Parse("#38BDF8"), SpectrumShellForm.SovietClone, false, false, true, "PENTAGON 512"),
        new(SpectrumConsoleSkin.Pentagon1024Turbo, "Pentagon 1024SL Turbo", StormSpectrumSystem.Pentagon, SKColor.Parse("#1E2235"), SKColor.Parse("#0C0E18"), SKColor.Parse("#F59E0B"), SKColor.Parse("#0F121D"), SKColor.Parse("#F59E0B"), SKColor.Parse("#EF4444"), SKColor.Parse("#FEF3C7"), SKColor.Parse("#F59E0B"), SpectrumShellForm.SovietClone, false, false, false, "PENTAGON 1024SL"),

        // Scorpion (19..20)
        new(SpectrumConsoleSkin.ScorpionZs256Steel, "Scorpion ZS-256 Steel", StormSpectrumSystem.Scorpion, SKColor.Parse("#4B5563"), SKColor.Parse("#1F2937"), SKColor.Parse("#9CA3AF"), SKColor.Parse("#111827"), SKColor.Parse("#EF4444"), SKColor.Parse("#F59E0B"), SKColor.Parse("#F9FAFB"), SKColor.Parse("#EF4444"), SpectrumShellForm.SovietClone, false, false, true, "SCORPION ZS-256"),
        new(SpectrumConsoleSkin.ScorpionTurboObsidian, "Scorpion ZS-256 Turbo+", StormSpectrumSystem.Scorpion, SKColor.Parse("#20181B"), SKColor.Parse("#0C090A"), SKColor.Parse("#DC2626"), SKColor.Parse("#130E10"), SKColor.Parse("#F87171"), SKColor.Parse("#FBBF24"), SKColor.Parse("#FEF2F2"), SKColor.Parse("#EF4444"), SpectrumShellForm.SovietClone, false, false, false, "SCORPION TURBO+"),

        // ATM Turbo (21..22)
        new(SpectrumConsoleSkin.AtmTurbo1Beige, "ATM Turbo 1 Moscow Beige", StormSpectrumSystem.AtmTurbo, SKColor.Parse("#D6CEB8"), SKColor.Parse("#9E957D"), SKColor.Parse("#4E5649"), SKColor.Parse("#1B1F19"), SKColor.Parse("#10B981"), SKColor.Parse("#D97706"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#22C55E"), SpectrumShellForm.SovietClone, false, false, false, "ATM TURBO 1"),
        new(SpectrumConsoleSkin.AtmTurbo2Plus, "ATM Turbo 2+ Graphite", StormSpectrumSystem.AtmTurbo, SKColor.Parse("#232B2E"), SKColor.Parse("#101416"), SKColor.Parse("#10B981"), SKColor.Parse("#0D1214"), SKColor.Parse("#34D399"), SKColor.Parse("#06B6D4"), SKColor.Parse("#ECFDF5"), SKColor.Parse("#10B981"), SpectrumShellForm.SovietClone, false, false, true, "ATM TURBO 2+"),

        // ZX80 & ZX81 (23..26)
        new(SpectrumConsoleSkin.Zx80ClassicWhite, "Sinclair ZX80 White Wedge", StormSpectrumSystem.Zx80, SKColor.Parse("#F1F5F9"), SKColor.Parse("#CBD5E1"), SKColor.Parse("#334155"), SKColor.Parse("#1E293B"), SKColor.Parse("#0EA5E9"), SKColor.Parse("#475569"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#EF4444"), SpectrumShellForm.Zx80Wedge, false, false, false, "SINCLAIR ZX80"),
        new(SpectrumConsoleSkin.Zx81MatteBlack, "Sinclair ZX81 Matte Black", StormSpectrumSystem.Zx81, SKColor.Parse("#1E2026"), SKColor.Parse("#0C0D10"), SKColor.Parse("#475569"), SKColor.Parse("#111317"), SKColor.Parse("#EF4444"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#EF4444"), SpectrumShellForm.Zx81Membrane, false, false, false, "SINCLAIR ZX81"),
        new(SpectrumConsoleSkin.TimexTs1000Charcoal, "Timex Sinclair 1000", StormSpectrumSystem.Zx81, SKColor.Parse("#2A2D35"), SKColor.Parse("#13151A"), SKColor.Parse("#64748B"), SKColor.Parse("#16181F"), SKColor.Parse("#94A3B8"), SKColor.Parse("#EF4444"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#EF4444"), SpectrumShellForm.Zx81Membrane, false, false, false, "TIMEX SINCLAIR 1000"),
        new(SpectrumConsoleSkin.TimexTs1500Silver, "Timex Sinclair 1500 Silver", StormSpectrumSystem.Zx81, SKColor.Parse("#CBD5E1"), SKColor.Parse("#94A3B8"), SKColor.Parse("#334155"), SKColor.Parse("#181E29"), SKColor.Parse("#3B82F6"), SKColor.Parse("#1E293B"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#EF4444"), SpectrumShellForm.Zx80Wedge, false, false, true, "TIMEX SINCLAIR 1500"),

        // Sinclair QL (27..28)
        new(SpectrumConsoleSkin.SinclairQlBlack, "Sinclair QL Microdrive", StormSpectrumSystem.SinclairQl, SKColor.Parse("#1C1F26"), SKColor.Parse("#0B0C10"), SKColor.Parse("#3B82F6"), SKColor.Parse("#10131A"), SKColor.Parse("#3B82F6"), SKColor.Parse("#EF4444"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#22C55E"), SpectrumShellForm.SinclairQl, false, false, false, "SINCLAIR QL"),
        new(SpectrumConsoleSkin.SinclairQlGoldCard, "Sinclair QL Gold Card 68K", StormSpectrumSystem.SinclairQl, SKColor.Parse("#242018"), SKColor.Parse("#0F0D09"), SKColor.Parse("#D4AF37"), SKColor.Parse("#15120B"), SKColor.Parse("#F59E0B"), SKColor.Parse("#3B82F6"), SKColor.Parse("#FEF3C7"), SKColor.Parse("#F59E0B"), SpectrumShellForm.SinclairQl, false, false, true, "SINCLAIR QL GOLD"),

        // MGT SAM Coupe (29..30)
        new(SpectrumConsoleSkin.SamCoupe256K, "MGT SAM Coupe 256K", StormSpectrumSystem.SamCoupe, SKColor.Parse("#3A3D4A"), SKColor.Parse("#1E2028"), SKColor.Parse("#6366F1"), SKColor.Parse("#14161D"), SKColor.Parse("#818CF8"), SKColor.Parse("#F43F5E"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#22C55E"), SpectrumShellForm.SamCoupe, false, false, false, "MGT SAM COUPE"),
        new(SpectrumConsoleSkin.SamCoupe512K, "MGT SAM Coupe 512K Elite", StormSpectrumSystem.SamCoupe, SKColor.Parse("#2A2442"), SKColor.Parse("#130F21"), SKColor.Parse("#8B5CF6"), SKColor.Parse("#120E1E"), SKColor.Parse("#A78BFA"), SKColor.Parse("#22D3EE"), SKColor.Parse("#F3E8FF"), SKColor.Parse("#A78BFA"), SpectrumShellForm.SamCoupe, false, false, true, "SAM COUPE 512K"),

        // Jupiter Ace (31..32)
        new(SpectrumConsoleSkin.JupiterAce3K, "Jupiter Ace 3K Forth", StormSpectrumSystem.JupiterAce, SKColor.Parse("#E2E8F0"), SKColor.Parse("#B4BECB"), SKColor.Parse("#14B8A6"), SKColor.Parse("#132022"), SKColor.Parse("#14B8A6"), SKColor.Parse("#0F172A"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#14B8A6"), SpectrumShellForm.JupiterAce, false, false, false, "JUPITER ACE"),
        new(SpectrumConsoleSkin.JupiterAce4000, "Jupiter Ace 4000", StormSpectrumSystem.JupiterAce, SKColor.Parse("#C9C3B4"), SKColor.Parse("#918A79"), SKColor.Parse("#475569"), SKColor.Parse("#1C1E22"), SKColor.Parse("#0EA5E9"), SKColor.Parse("#14B8A6"), SKColor.Parse("#F8FAFC"), SKColor.Parse("#22C55E"), SpectrumShellForm.JupiterAce, false, false, false, "JUPITER ACE 4000"),

        // STORM Aurora Editions (33..34)
        new(SpectrumConsoleSkin.StormAuroraSpectrum, "STORM AURORA SPECTRUM", StormSpectrumSystem.ZxSpectrum, SKColor.Parse("#0E1526"), SKColor.Parse("#050810"), SKColor.Parse("#00E5FF"), SKColor.Parse("#070A12"), SKColor.Parse("#00E5FF"), SKColor.Parse("#EC4899"), SKColor.Parse("#E0F2FE"), SKColor.Parse("#00E5FF"), SpectrumShellForm.AuroraNeon, true, false, false, "STORM SPECTRUM AURORA"),
        new(SpectrumConsoleSkin.StormAuroraCyberNext, "STORM AURORA CYBER NEXT", StormSpectrumSystem.ZxSpectrumNext, SKColor.Parse("#150B29"), SKColor.Parse("#060312"), SKColor.Parse("#A855F7"), SKColor.Parse("#090516"), SKColor.Parse("#A855F7"), SKColor.Parse("#FACC15"), SKColor.Parse("#F3E8FF"), SKColor.Parse("#A855F7"), SpectrumShellForm.AuroraNeon, true, true, false, "STORM NEXT CYBER"),
    ];

    public static IReadOnlyList<SpectrumSkinPalette> GetPalettesForSystem(StormSpectrumSystem system)
    {
        var list = AllPalettes.Where(p => p.System == system).ToList();
        // Always include Aurora editions + None option in UI
        foreach (var p in AllPalettes.Where(p => p.Form == SpectrumShellForm.AuroraNeon))
        {
            if (!list.Contains(p)) list.Add(p);
        }
        return list;
    }

    public static SpectrumSkinPalette GetPalette(SpectrumConsoleSkin skin)
    {
        if (skin == SpectrumConsoleSkin.None)
        {
            return new(SpectrumConsoleSkin.None, "None (Borderless)", StormSpectrumSystem.ZxSpectrum,
                SKColors.Transparent, SKColors.Transparent, SKColor.Parse("#11131A"), SKColor.Parse("#11131A"),
                SKColor.Parse("#8B5CF6"), SKColor.Parse("#06B6D4"), SKColors.White, SKColor.Parse("#22C55E"),
                SpectrumShellForm.Rubber48K, false, false, false, "STORM SPECTRUM");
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
        double srcW = Math.Max(1, nativeW);
        double srcH = Math.Max(1, nativeH);
        double aspect = srcW / srcH;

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
        double padX = none ? 12 : Math.Clamp(width * 0.065, 24, 96);
        double padTop = none ? 10 : Math.Clamp(height * 0.055, 22, 54);
        double padBottom = none ? 12 : Math.Clamp(height * 0.09, 36, 78);

        double availW = Math.Max(80, width - padX * 2);
        double availH = Math.Max(64, height - padTop - padBottom);

        double drawW, drawH;
        if (settings.ScaleMode == SpectrumScaleMode.StretchFill && none)
        {
            drawW = availW;
            drawH = availH;
        }
        else if (settings.ScaleMode == SpectrumScaleMode.IntegerPixelPerfect)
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
        bool nightDimming)
    {
        int w = Math.Max(64, width);
        int h = Math.Max(64, height);
        var info = new SKImageInfo(w, h, SKColorType.Bgra8888, SKAlphaType.Premul);
        using var surface = SKSurface.Create(info);
        var canvas = surface.Canvas;
        canvas.Clear(SKColors.Transparent);

        if (pal.Skin != SpectrumConsoleSkin.None)
        {
            float pad = Math.Clamp(Math.Min(w, h) * 0.025f, 8f, 24f);
            var bodyRect = new SKRect(pad, pad, w - pad, h - pad);
            float bodyRadius = pal.Form == SpectrumShellForm.Zx80Wedge ? 14f : 22f;

            // Drop shadow
            using (var shPaint = new SKPaint
            {
                Color = new SKColor(0, 0, 0, 170),
                MaskFilter = SKMaskFilter.CreateBlur(SKBlurStyle.Normal, 12f),
                IsAntialias = true
            })
            {
                canvas.DrawRoundRect(new SKRect(bodyRect.Left + 3, bodyRect.Top + 6, bodyRect.Right + 3, bodyRect.Bottom + 8), bodyRadius, bodyRadius, shPaint);
            }

            // 3D Plastic / Metallic Body Gradient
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

            // Translucent PCB trace motif
            if (pal.IsTranslucent)
            {
                using var pcbPaint = new SKPaint
                {
                    Color = new SKColor(pal.AccentColor.Red, pal.AccentColor.Green, pal.AccentColor.Blue, 38),
                    StrokeWidth = 1.5f,
                    Style = SKPaintStyle.Stroke,
                    IsAntialias = true
                };
                for (float x = bodyRect.Left + 24; x < bodyRect.Right - 24; x += 28)
                {
                    canvas.DrawLine(x, bodyRect.Top + 14, x, bodyRect.Bottom - 14, pcbPaint);
                }
            }

            // Iconic Sinclair 4-color diagonal rainbow stripe in bottom-right corner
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

            // Outer & Inner CRT/Monitor Bezel around screenRect
            float bezelPad = Math.Clamp(Math.Min(w, h) * 0.018f, 8f, 18f);
            var bezelRect = new SKRect(
                (float)screenRect.Left - bezelPad,
                (float)screenRect.Top - bezelPad,
                (float)screenRect.Right + bezelPad,
                (float)screenRect.Bottom + bezelPad);
            using (var bezelPaint = new SKPaint { Color = pal.BezelInner, IsAntialias = true })
            {
                canvas.DrawRoundRect(bezelRect, 12f, 12f, bezelPaint);
            }
            using (var trimPaint = new SKPaint { Color = pal.BezelOuter, Style = SKPaintStyle.Stroke, StrokeWidth = 2.2f, IsAntialias = true })
            {
                canvas.DrawRoundRect(bezelRect, 12f, 12f, trimPaint);
            }

            // Top Brand Title + Power LED
            using var font = new SKFont(SKTypeface.FromFamilyName("Segoe UI", SKFontStyle.Bold), Math.Clamp(h * 0.024f, 11f, 16f));
            using var txtPaint = new SKPaint { Color = pal.TextColor, IsAntialias = true };
            canvas.DrawText(pal.BrandTitle, bodyRect.Left + 24f, bodyRect.Bottom - 14f, SKTextAlign.Left, font, txtPaint);

            // Glowing Power LED
            float ledX = bodyRect.Left + 14f;
            float ledY = bodyRect.Bottom - 18f;
            using (var ledGlow = new SKPaint { Color = new SKColor(pal.PowerLedColor.Red, pal.PowerLedColor.Green, pal.PowerLedColor.Blue, 120), MaskFilter = SKMaskFilter.CreateBlur(SKBlurStyle.Normal, 5f), IsAntialias = true })
            {
                canvas.DrawCircle(ledX, ledY, 5.5f, ledGlow);
            }
            using (var ledCore = new SKPaint { Color = pal.PowerLedColor, IsAntialias = true })
            {
                canvas.DrawCircle(ledX, ledY, 3.2f, ledCore);
            }

            // Top heatsink / speaker grille vents on Toastrack / Soviet Clones / Next
            if (pal.Form is SpectrumShellForm.Toastrack128 or SpectrumShellForm.SovietClone or SpectrumShellForm.NextDesktop)
            {
                using var ventPaint = new SKPaint { Color = new SKColor(0, 0, 0, 120), IsAntialias = true };
                for (int v = 0; v < 8; v++)
                {
                    float vx = bodyRect.Left + 26f + v * 12f;
                    canvas.DrawRoundRect(new SKRect(vx, bodyRect.Top + 7f, vx + 7f, bodyRect.Top + 12f), 2f, 2f, ventPaint);
                }
            }

            // Cut out inner screen hole cleanly
            using var clearPaint = new SKPaint { BlendMode = SKBlendMode.Clear };
            canvas.DrawRect(new SKRect((float)screenRect.Left, (float)screenRect.Top, (float)screenRect.Right, (float)screenRect.Bottom), clearPaint);

            if (nightDimming)
            {
                using var dim = new SKPaint { Color = new SKColor(0, 0, 0, 85) };
                canvas.DrawRoundRect(bodyRect, bodyRadius, bodyRadius, dim);
            }
        }

        var wb = new WriteableBitmap(new PixelSize(w, h), new Vector(96, 96), PixelFormat.Bgra8888, AlphaFormat.Premul);
        using var locked = wb.Lock();
        surface.ReadPixels(new SKImageInfo(w, h, SKColorType.Bgra8888, SKAlphaType.Premul), locked.Address, locked.RowBytes, 0, 0);
        return wb;
    }

    public static WriteableBitmap RenderMiniThumbnail(SpectrumSkinPalette pal, int width = 152, int height = 96)
    {
        var screenRect = new Rect(22, 14, width - 44, height - 34);
        return RenderChassis(width, height, screenRect, pal, nightDimming: false);
    }
}
