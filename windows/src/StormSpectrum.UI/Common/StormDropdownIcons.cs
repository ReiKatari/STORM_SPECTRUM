// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using Avalonia;
using Avalonia.Controls;
using Avalonia.Controls.Templates;
using Avalonia.Layout;
using Avalonia.Media;
using Avalonia.Media.Imaging;
using Avalonia.Platform;
using StormSpectrum.Core.Native;
using StormSpectrum.Core.Systems;

namespace StormSpectrum.UI.Common;

public sealed record DropdownOptionItem(string Label, string IconFile)
{
    public override string ToString() => Label;
}

public static class StormDropdownIcons
{
    private static readonly Dictionary<string, Bitmap?> Cache = new(StringComparer.OrdinalIgnoreCase);

    public static string GetPlatformIconFile(StormSpectrumSystem? sys) => sys switch
    {
        null => "ic_plat_all.png",
        StormSpectrumSystem.ZxSpectrum => "ic_plat_zx_spectrum.png",
        StormSpectrumSystem.ZxSpectrumNext => "ic_plat_zx_spectrum_next.png",
        StormSpectrumSystem.Pentagon => "ic_plat_pentagon.png",
        StormSpectrumSystem.Scorpion => "ic_plat_scorpion.png",
        StormSpectrumSystem.AtmTurbo => "ic_plat_atm_turbo.png",
        StormSpectrumSystem.Zx80 => "ic_plat_zx80.png",
        StormSpectrumSystem.Zx81 => "ic_plat_zx81.png",
        StormSpectrumSystem.SinclairQl => "ic_plat_sinclair_ql.png",
        StormSpectrumSystem.SamCoupe => "ic_plat_sam_coupe.png",
        StormSpectrumSystem.JupiterAce => "ic_plat_jupiter_ace.png",
        _ => "ic_plat_all.png",
    };

    public static string GetRegionIconFile(string? regionCode)
    {
        if (string.IsNullOrWhiteSpace(regionCode)) return "ic_reg_all.png";
        return regionCode.Trim().ToUpperInvariant() switch
        {
            "ALL" => "ic_reg_all.png",
            "US" or "USA" => "ic_reg_usa.png",
            "EU" or "EUR" or "EUROPE" => "ic_reg_eur.png",
            "JP" or "JPN" or "JAPAN" => "ic_reg_jpn.png",
            "WW" or "WORLD" or "WLD" => "ic_reg_ww.png",
            "BR" or "BRA" or "BRAZIL" => "ic_reg_bra.png",
            "KR" or "KOR" or "KOREA" => "ic_reg_kor.png",
            _ => "ic_reg_ww.png",
        };
    }

    public static string GetSourceIconFile(string? sourceKey, string? teamName = null)
    {
        if (string.IsNullOrWhiteSpace(sourceKey)) return "ic_src_all.png";
        return sourceKey.Trim().ToUpperInvariant() switch
        {
            "ALL" => "ic_src_all.png",
            "STORM_TEAM" or "STORM TEAM" or "STORMTEAM" => "ic_src_storm_team.png",
            "TRANSLATIONS" or "TRANS" => "ic_cat_translations.png",
            "INSTALLED" => "ic_src_installed.png",
            _ => teamName != null && teamName.Contains("STORM", StringComparison.OrdinalIgnoreCase)
                ? "ic_src_storm_team.png"
                : "ic_src_other_team.png",
        };
    }

    public static Bitmap? Load(string iconFile)
    {
        if (string.IsNullOrWhiteSpace(iconFile)) return null;
        if (Cache.TryGetValue(iconFile, out var cached)) return cached;
        try
        {
            var uri = new Uri($"avares://StormSpectrum.UI/Assets/Icons/Dropdowns/{iconFile}");
            if (AssetLoader.Exists(uri))
            {
                using var stream = AssetLoader.Open(uri);
                var bmp = new Bitmap(stream);
                Cache[iconFile] = bmp;
                return bmp;
            }
        }
        catch { }
        Cache[iconFile] = null;
        return null;
    }

    public static readonly IDataTemplate ItemTemplate = new FuncDataTemplate<DropdownOptionItem>((item, _) =>
    {
        var row = new StackPanel
        {
            Orientation = Orientation.Horizontal,
            Spacing = 8,
            VerticalAlignment = VerticalAlignment.Center
        };
        if (item != null)
        {
            var bmp = Load(item.IconFile);
            if (bmp != null)
            {
                row.Children.Add(new Image
                {
                    Source = bmp,
                    Width = 18,
                    Height = 18,
                    Stretch = Stretch.Uniform,
                    VerticalAlignment = VerticalAlignment.Center
                });
            }
            row.Children.Add(new TextBlock
            {
                Text = item.Label,
                VerticalAlignment = VerticalAlignment.Center,
                TextTrimming = TextTrimming.CharacterEllipsis
            });
        }
        return row;
    }, supportsRecycling: false);
}
