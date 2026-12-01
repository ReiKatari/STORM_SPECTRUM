// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using Avalonia;
using Avalonia.Controls;
using Avalonia.Controls.Primitives;
using Avalonia.Layout;
using Avalonia.Media;
using Avalonia.Threading;
using Storm.AuroraFluid.Kit.Controls;
using Storm.AuroraFluid.Kit.Icons;
using StormSpectrum.Core.Localization;
using StormSpectrum.Core.Models;
using StormSpectrum.Core.Systems;
using StormSpectrum.UI.Common;

namespace StormSpectrum.UI.Views.Inspector;

public class RomInspectorPane : Border
{
    private readonly StackPanel _contentStack;

    public RomInspectorPane()
    {
        Width = 286;
        BorderThickness = new Thickness(1, 0, 0, 0);
        Padding = new Thickness(14);

        var scroll = new ScrollViewer { HorizontalScrollBarVisibility = ScrollBarVisibility.Disabled };
        _contentStack = new StackPanel { Spacing = 10 };
        scroll.Content = _contentStack;
        Child = scroll;

        var state = StormSpectrumUiState.Instance;
        state.RomSelected += _ => Dispatcher.UIThread.Post(Rebuild);
        state.StateChanged += () => Dispatcher.UIThread.Post(Rebuild);
        StormThemeBrushes.BindTheme(this, () =>
        {
            Background = StormThemeBrushes.GlassPanel;
            BorderBrush = StormThemeBrushes.SubtleBorder;
            Rebuild();
        });
    }

    private void Rebuild()
    {
        _contentStack.Children.Clear();
        var state = StormSpectrumUiState.Instance;
        SpectrumRomRecord? rom = state.SelectedRom;

        if (rom == null)
        {
            var meta = SpectrumSystems.Get(state.Settings.ActiveSystem);
            _contentStack.Children.Add(new TextBlock
            {
                Text = meta.DisplayName,
                FontSize = 15,
                FontWeight = FontWeight.Bold,
                Foreground = StormThemeBrushes.PrimaryText
            });
            _contentStack.Children.Add(new TextBlock
            {
                Text = $"Engine: {meta.EngineName}\nSGW ID: {meta.SgwPlatformId}\nFormats: {string.Join(" ", meta.SupportedExtensions)}",
                FontSize = 11.5,
                Foreground = StormThemeBrushes.SecondaryText,
                TextWrapping = TextWrapping.Wrap
            });
            var bootBtn = new AuroraVolumetricButton
            {
                IsHero = true,
                Height = 36,
                Content = new TextBlock { Text = SpectrumLoc.T("BootBasicBtn"), FontSize = 12, FontWeight = FontWeight.Bold, Foreground = Brushes.White, VerticalAlignment = VerticalAlignment.Center }
            };
            bootBtn.Click += (_, _) => state.BootMachineBasic(meta.System, meta.DefaultSubmodel);
            _contentStack.Children.Add(bootBtn);
            return;
        }

        Color c = StormSpectrumUiState.GetSystemBadgeColor(rom.System);
        _contentStack.Children.Add(new Border
        {
            Padding = new Thickness(8, 3),
            CornerRadius = new CornerRadius(6),
            Background = new SolidColorBrush(c),
            HorizontalAlignment = HorizontalAlignment.Left,
            Child = new TextBlock { Text = rom.SystemDisplayName, FontSize = 10.5, FontWeight = FontWeight.Black, Foreground = Brushes.White }
        });

        _contentStack.Children.Add(new TextBlock
        {
            Text = rom.GetDisplayTitle(),
            FontSize = 15,
            FontWeight = FontWeight.Black,
            Foreground = StormThemeBrushes.PrimaryText,
            TextWrapping = TextWrapping.Wrap
        });

        var launchBtn = new AuroraVolumetricButton
        {
            IsHero = true,
            Height = 38,
            Content = new TextBlock { Text = SpectrumLoc.T("LaunchGame"), FontSize = 12.5, FontWeight = FontWeight.Bold, Foreground = Brushes.White, VerticalAlignment = VerticalAlignment.Center }
        };
        launchBtn.Click += (_, _) => state.StartEmulation(rom);
        _contentStack.Children.Add(launchBtn);

        var favBtn = new AuroraVolumetricButton
        {
            Height = 32,
            Content = new StackPanel
            {
                Orientation = Orientation.Horizontal,
                Spacing = 6,
                Children =
                {
                    new AuroraVectorIcon { Kind = AuroraIconKind.StarFavorite, Size = 14 },
                    new TextBlock { Text = rom.IsFavorite ? "Favorited" : "Add to Favorites", FontSize = 11.5, Foreground = Brushes.White, VerticalAlignment = VerticalAlignment.Center }
                }
            }
        };
        favBtn.Click += (_, _) => state.ToggleFavorite(rom);
        _contentStack.Children.Add(favBtn);

        AddMetaRow("Format", rom.Format);
        AddMetaRow("Engine", rom.EngineName);
        AddMetaRow("Size", rom.SizeFormatted);
        AddMetaRow("CRC32", rom.CrcHex);
        if (!string.IsNullOrWhiteSpace(rom.Md5)) AddMetaRow("MD5", rom.Md5);
        AddMetaRow("Plays", rom.PlayCount.ToString());
    }

    private void AddMetaRow(string label, string val)
    {
        var card = new Border
        {
            Padding = new Thickness(10, 7),
            CornerRadius = new CornerRadius(8),
            Background = StormThemeBrushes.RowSurface,
            BorderBrush = StormThemeBrushes.SubtleBorder,
            BorderThickness = new Thickness(1),
            Child = new StackPanel
            {
                Spacing = 2,
                Children =
                {
                    new TextBlock { Text = label, FontSize = 10, FontWeight = FontWeight.Bold, Foreground = StormThemeBrushes.SecondaryText },
                    new TextBlock { Text = val, FontSize = 11.5, Foreground = StormThemeBrushes.PrimaryText, TextWrapping = TextWrapping.Wrap }
                }
            }
        };
        _contentStack.Children.Add(card);
    }
}
