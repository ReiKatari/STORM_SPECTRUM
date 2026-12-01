// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using Avalonia;
using Avalonia.Controls;
using Avalonia.Controls.Primitives;
using Avalonia.Input;
using Avalonia.Layout;
using Avalonia.Media;
using Avalonia.Threading;
using Storm.AuroraFluid.Kit.Controls;
using Storm.AuroraFluid.Kit.Services;
using StormSpectrum.Core.Configuration;
using StormSpectrum.Core.Localization;
using StormSpectrum.Core.Native;
using StormSpectrum.Core.Systems;
using StormSpectrum.UI.Common;
using StormSpectrum.UI.Views.Emulation;

namespace StormSpectrum.UI.Views.Sections;

/// <summary>
/// 3D Hardware Chassis Studio displaying all 10 systems and 34 procedural 3D hardware skins
/// with live SkiaSharp mini-renders.
/// </summary>
public class SkinsGalleryView : Grid
{
    private readonly WrapPanel _tabsRow;
    private readonly StackPanel _bodyStack;
    private StormSpectrumSystem _selectedSystem = StormSpectrumSystem.ZxSpectrum;

    public SkinsGalleryView()
    {
        Margin = new Thickness(16, 8, 16, 12);
        RowDefinitions = new RowDefinitions("Auto,*");

        var headerCard = new AuroraGlassCard { Padding = new Thickness(16, 12), Margin = new Thickness(0, 0, 0, 10), SpotlightEnabled = true };
        var hStack = new StackPanel { Spacing = 8 };
        hStack.Children.Add(new TextBlock { Text = SpectrumLoc.T("StudioTitle"), FontSize = 14.5, FontWeight = FontWeight.Bold, Foreground = StormThemeBrushes.Accent });
        hStack.Children.Add(new TextBlock { Text = SpectrumLoc.T("StudioSubtitle"), FontSize = 11.5, Foreground = StormThemeBrushes.SecondaryText, TextWrapping = TextWrapping.Wrap });

        _tabsRow = new WrapPanel { Orientation = Orientation.Horizontal };
        hStack.Children.Add(_tabsRow);
        headerCard.Content = hStack;
        Children.Add(headerCard);

        var scroll = new ScrollViewer { Padding = new Thickness(0, 0, 12, 0), HorizontalScrollBarVisibility = ScrollBarVisibility.Disabled };
        _bodyStack = new StackPanel { Spacing = 12 };
        scroll.Content = _bodyStack;
        Children.Add(scroll);
        Grid.SetRow(scroll, 1);

        StormThemeBrushes.BindTheme(this, RefreshAll);
        RefreshAll();
    }

    private void RefreshAll()
    {
        _tabsRow.Children.Clear();
        foreach (var meta in SpectrumSystems.All)
        {
            bool sel = meta.System == _selectedSystem;
            Color c = Color.Parse(meta.DefaultPaletteHex);
            var b = new Border
            {
                Margin = new Thickness(0, 0, 6, 4),
                Padding = new Thickness(10, 5),
                CornerRadius = new CornerRadius(8),
                Background = sel ? new SolidColorBrush(Color.FromArgb(200, c.R, c.G, c.B)) : StormThemeBrushes.RowSurface,
                BorderBrush = new SolidColorBrush(sel ? c : Color.FromArgb(80, c.R, c.G, c.B)),
                BorderThickness = new Thickness(1),
                Cursor = new Cursor(StandardCursorType.Hand),
                Child = new TextBlock { Text = meta.ShortCode, FontSize = 11, FontWeight = FontWeight.Bold, Foreground = sel ? Brushes.White : StormThemeBrushes.PrimaryText }
            };
            b.PointerPressed += (_, _) =>
            {
                AuroraTactileFeedbackService.Instance.PlayClick();
                _selectedSystem = meta.System;
                RefreshAll();
            };
            _tabsRow.Children.Add(b);
        }

        _bodyStack.Children.Clear();
        var s = StormSpectrumUiState.Instance.Settings;
        var currentSkin = s.GetSkinForSystem(_selectedSystem);
        var palettes = SpectrumConsoleSkinRenderer.GetPalettesForSystem(_selectedSystem);

        var skinCard = new AuroraGlassCard { Padding = new Thickness(16), SpotlightEnabled = true };
        var skinStack = new StackPanel { Spacing = 10 };
        skinStack.Children.Add(new TextBlock
        {
            Text = $"{SpectrumSystems.GetDisplayName(_selectedSystem)} - Select 3D Chassis Skin ({palettes.Count} system + Aurora skins, {SpectrumConsoleSkinRenderer.AllPalettes.Count} total)",
            FontSize = 12,
            FontWeight = FontWeight.Bold,
            Foreground = StormThemeBrushes.Accent
        });

        var wrap = new WrapPanel { Orientation = Orientation.Horizontal };
        wrap.Children.Add(CreateSkinTile(SpectrumConsoleSkinRenderer.GetPalette(SpectrumConsoleSkin.None), currentSkin == SpectrumConsoleSkin.None, () =>
        {
            s.SetSkinForSystem(_selectedSystem, SpectrumConsoleSkin.None);
            StormSpectrumUiState.Instance.NotifySkinOrOverlayChanged();
            RefreshAll();
        }));

        foreach (var pal in palettes)
        {
            bool active = pal.Skin == currentSkin;
            wrap.Children.Add(CreateSkinTile(pal, active, () =>
            {
                s.SetSkinForSystem(_selectedSystem, pal.Skin);
                StormSpectrumUiState.Instance.NotifySkinOrOverlayChanged();
                RefreshAll();
            }));
        }
        skinStack.Children.Add(wrap);

        var nightChk = new AuroraNeonCheckBox { Label = "Night Chassis Dimming (reduces outer bezel brightness)", IsChecked = s.SkinNightDimming };
        nightChk.IsCheckedChanged += (_, v) => { s.SkinNightDimming = v; StormSpectrumUiState.Instance.NotifySkinOrOverlayChanged(); };
        skinStack.Children.Add(nightChk);

        skinCard.Content = skinStack;
        _bodyStack.Children.Add(skinCard);
    }

    private static Border CreateSkinTile(SpectrumSkinPalette pal, bool active, Action onSelect)
    {
        var thumb = SpectrumConsoleSkinRenderer.RenderMiniThumbnail(pal, 152, 94);
        var tile = new Border
        {
            Width = 172,
            Margin = new Thickness(0, 0, 8, 8),
            Padding = new Thickness(8),
            CornerRadius = new CornerRadius(10),
            Background = active ? StormThemeBrushes.HoverSurface : StormThemeBrushes.RowSurface,
            BorderBrush = active ? StormThemeBrushes.Accent : StormThemeBrushes.SubtleBorder,
            BorderThickness = new Thickness(active ? 2 : 1),
            Cursor = new Cursor(StandardCursorType.Hand),
            Child = new StackPanel
            {
                Spacing = 5,
                Children =
                {
                    new Image { Source = thumb, Width = 152, Height = 94, Stretch = Stretch.Uniform },
                    new TextBlock { Text = pal.DisplayName, FontSize = 11, FontWeight = FontWeight.SemiBold, Foreground = StormThemeBrushes.PrimaryText, TextTrimming = TextTrimming.CharacterEllipsis }
                }
            }
        };
        tile.PointerPressed += (_, _) =>
        {
            AuroraTactileFeedbackService.Instance.PlayClick();
            onSelect();
        };
        return tile;
    }
}
