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
using Storm.AuroraFluid.Kit.Icons;
using Storm.AuroraFluid.Kit.Services;
using StormSpectrum.Core.Library;
using StormSpectrum.Core.Localization;
using StormSpectrum.Core.Models;
using StormSpectrum.Core.Native;
using StormSpectrum.Core.Systems;
using StormSpectrum.UI.Common;

namespace StormSpectrum.UI.Views.Bento;

/// <summary>
/// Bento Workspace showing Hero Continue / Quick-Boot BASIC Banner, 10-System Quick Hardware Cards,
/// Platform Filter Chips, and Bento Cards / Collector Table of local Spectrum media.
/// </summary>
public class BentoWorkspaceView : Grid
{
    private readonly AuroraGlassCard _heroCard;
    private readonly TextBlock _heroTitle;
    private readonly TextBlock _heroSub;
    private readonly WrapPanel _systemsStrip;
    private readonly WrapPanel _filterChips;
    private readonly WrapPanel _cardsWrap;
    private readonly StackPanel _tableStack;
    private readonly ScrollViewer _scrollViewer;
    private readonly TextBlock _emptyLabel;

    public BentoWorkspaceView()
    {
        Margin = new Thickness(16, 4, 16, 12);
        RowDefinitions = new RowDefinitions("Auto,Auto,Auto,*");

        // 1. Hero Card
        _heroCard = new AuroraGlassCard { Padding = new Thickness(18, 14), Margin = new Thickness(0, 0, 0, 10), SpotlightEnabled = true };
        var heroGrid = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto"), ColumnSpacing = 14 };
        var heroInfo = new StackPanel { Spacing = 4, VerticalAlignment = VerticalAlignment.Center };
        _heroTitle = new TextBlock { Text = "STORM SPECTRUM 1.0.0", FontSize = 18, FontWeight = FontWeight.Black, Foreground = StormThemeBrushes.PrimaryText };
        _heroSub = new TextBlock { Text = "10 Sinclair & Soviet Clone Systems | 5 Engines | STORM-Compiler x64 JIT", FontSize = 12, Foreground = StormThemeBrushes.SecondaryText, TextWrapping = TextWrapping.Wrap };
        heroInfo.Children.Add(_heroTitle);
        heroInfo.Children.Add(_heroSub);
        heroGrid.Children.Add(heroInfo);

        var heroActions = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 8, VerticalAlignment = VerticalAlignment.Center };
        var launchBtn = new AuroraVolumetricButton
        {
            IsHero = true,
            Height = 36,
            Padding = new Thickness(16, 0),
            Content = new TextBlock { Text = SpectrumLoc.T("LaunchGame"), FontSize = 12, FontWeight = FontWeight.Bold, Foreground = Brushes.White, VerticalAlignment = VerticalAlignment.Center }
        };
        launchBtn.Click += (_, _) =>
        {
            var st = StormSpectrumUiState.Instance;
            if (st.SelectedRom != null) st.StartEmulation(st.SelectedRom);
            else st.BootMachineBasic(st.Settings.ActiveSystem, st.Settings.ActiveSubmodel);
        };
        heroActions.Children.Add(launchBtn);

        var basicBtn = new AuroraVolumetricButton
        {
            Height = 36,
            Padding = new Thickness(14, 0),
            Content = new TextBlock { Text = SpectrumLoc.T("BootBasicBtn"), FontSize = 12, FontWeight = FontWeight.SemiBold, Foreground = Brushes.White, VerticalAlignment = VerticalAlignment.Center }
        };
        basicBtn.Click += (_, _) =>
        {
            var st = StormSpectrumUiState.Instance;
            st.BootMachineBasic(st.Settings.ActiveSystem, st.Settings.ActiveSubmodel);
        };
        heroActions.Children.Add(basicBtn);
        heroGrid.Children.Add(heroActions);
        Grid.SetColumn(heroActions, 1);
        _heroCard.Content = heroGrid;
        Children.Add(_heroCard);

        // 2. 10-System Quick-Boot Cards
        _systemsStrip = new WrapPanel { Orientation = Orientation.Horizontal, Margin = new Thickness(0, 0, 0, 8) };
        foreach (var meta in SpectrumSystems.All)
        {
            _systemsStrip.Children.Add(CreateQuickSystemCard(meta));
        }
        Children.Add(_systemsStrip);
        Grid.SetRow(_systemsStrip, 1);

        // 3. Filter Chips + View Mode Switcher
        var filterBar = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto"), Margin = new Thickness(0, 0, 0, 8) };
        _filterChips = new WrapPanel { Orientation = Orientation.Horizontal };
        filterBar.Children.Add(_filterChips);

        var viewSwitch = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 6, VerticalAlignment = VerticalAlignment.Center };
        viewSwitch.Children.Add(CreateMiniToggle("Bento", () => StormSpectrumUiState.Instance.SetViewMode(SpectrumViewMode.BentoCards)));
        viewSwitch.Children.Add(CreateMiniToggle("Table", () => StormSpectrumUiState.Instance.SetViewMode(SpectrumViewMode.CollectorTable)));
        filterBar.Children.Add(viewSwitch);
        Grid.SetColumn(viewSwitch, 1);

        Children.Add(filterBar);
        Grid.SetRow(filterBar, 2);

        // 4. Content Host
        _cardsWrap = new WrapPanel { Orientation = Orientation.Horizontal };
        _tableStack = new StackPanel { Spacing = 4, IsVisible = false };
        _emptyLabel = new TextBlock
        {
            Text = "No local media found yet. Drop .tap/.tzx/.z80/.sna/.nex/.trd/.scl/.p/.o/.mdv/.mgt/.ace files here or download games from SGW Store!",
            FontSize = 12.5,
            Foreground = StormThemeBrushes.SecondaryText,
            TextWrapping = TextWrapping.Wrap,
            Margin = new Thickness(6, 14)
        };
        var bodyStack = new StackPanel { Spacing = 8 };
        bodyStack.Children.Add(_emptyLabel);
        bodyStack.Children.Add(_cardsWrap);
        bodyStack.Children.Add(_tableStack);

        _scrollViewer = new ScrollViewer
        {
            Padding = new Thickness(0, 0, 10, 12),
            HorizontalScrollBarVisibility = ScrollBarVisibility.Disabled,
            VerticalScrollBarVisibility = ScrollBarVisibility.Auto,
            Content = bodyStack
        };
        Children.Add(_scrollViewer);
        Grid.SetRow(_scrollViewer, 3);

        var state = StormSpectrumUiState.Instance;
        state.StateChanged += () => Dispatcher.UIThread.Post(RefreshAll);
        state.FilterChanged += () => Dispatcher.UIThread.Post(RefreshLibraryItems);
        state.RomSelected += _ => Dispatcher.UIThread.Post(RefreshHero);
        StormThemeBrushes.BindTheme(this, RefreshAll);
        RefreshAll();
    }

    private Border CreateQuickSystemCard(SpectrumSystemMetadata meta)
    {
        Color c = Color.Parse(meta.DefaultPaletteHex);
        var card = new Border
        {
            Margin = new Thickness(0, 0, 6, 6),
            Padding = new Thickness(10, 6),
            CornerRadius = new CornerRadius(9),
            Background = new SolidColorBrush(Color.FromArgb(32, c.R, c.G, c.B)),
            BorderBrush = new SolidColorBrush(Color.FromArgb(115, c.R, c.G, c.B)),
            BorderThickness = new Thickness(1),
            Cursor = new Cursor(StandardCursorType.Hand),
            Child = new StackPanel
            {
                Spacing = 1,
                Children =
                {
                    new TextBlock { Text = meta.ShortCode, FontSize = 10.5, FontWeight = FontWeight.Black, Foreground = new SolidColorBrush(c) },
                    new TextBlock { Text = meta.DisplayName.Replace("Sinclair ", "").Replace("MGT ", ""), FontSize = 10, Foreground = StormThemeBrushes.PrimaryText }
                }
            }
        };
        card.PointerPressed += (_, _) =>
        {
            AuroraTactileFeedbackService.Instance.PlayClick();
            var st = StormSpectrumUiState.Instance;
            st.Settings.ActiveSystem = meta.System;
            st.Settings.ActiveSubmodel = meta.DefaultSubmodel;
            st.SaveSettings();
            st.BootMachineBasic(meta.System, meta.DefaultSubmodel);
        };
        return card;
    }

    private void RefreshAll()
    {
        RefreshHero();
        RebuildFilterChips();
        RefreshLibraryItems();
    }

    private void RefreshHero()
    {
        var rom = StormSpectrumUiState.Instance.SelectedRom;
        if (rom != null)
        {
            _heroTitle.Text = rom.GetDisplayTitle();
            _heroSub.Text = $"{rom.SystemDisplayName} | {rom.Format} | {rom.SizeFormatted} | Engine: {rom.EngineName}";
        }
        else
        {
            var meta = SpectrumSystems.Get(StormSpectrumUiState.Instance.Settings.ActiveSystem);
            _heroTitle.Text = $"STORM SPECTRUM {SpectrumLoc.AppVersion}";
            _heroSub.Text = $"{meta.DisplayName} ({meta.EngineName}) | Click any system pill to boot BASIC/Forth or drop ROM/Tape/Disk files";
        }
    }

    private void RebuildFilterChips()
    {
        _filterChips.Children.Clear();
        var active = StormSpectrumUiState.Instance.ActiveFilter;
        AddFilterChip(SpectrumPlatformFilter.All, "All", "#8B5CF6", active == SpectrumPlatformFilter.All);
        AddFilterChip(SpectrumPlatformFilter.Favorites, "Favorites", "#F59E0B", active == SpectrumPlatformFilter.Favorites);
        foreach (var meta in SpectrumSystems.All)
        {
            var f = (SpectrumPlatformFilter)((int)meta.System + 1);
            AddFilterChip(f, meta.ShortCode, meta.DefaultPaletteHex, active == f);
        }
    }

    private void AddFilterChip(SpectrumPlatformFilter filter, string label, string hex, bool selected)
    {
        Color c = Color.Parse(hex);
        var b = new Border
        {
            Height = 27,
            Margin = new Thickness(0, 0, 5, 5),
            Padding = new Thickness(10, 0),
            CornerRadius = new CornerRadius(13),
            Background = selected ? new SolidColorBrush(Color.FromArgb(200, c.R, c.G, c.B)) : StormThemeBrushes.RowSurface,
            BorderBrush = new SolidColorBrush(selected ? c : Color.FromArgb(80, c.R, c.G, c.B)),
            BorderThickness = new Thickness(1),
            Cursor = new Cursor(StandardCursorType.Hand),
            Child = new TextBlock { Text = label, FontSize = 10.5, FontWeight = FontWeight.Bold, Foreground = selected ? Brushes.White : StormThemeBrushes.PrimaryText, VerticalAlignment = VerticalAlignment.Center }
        };
        b.PointerPressed += (_, _) =>
        {
            AuroraTactileFeedbackService.Instance.PlayClick();
            StormSpectrumUiState.Instance.SetFilter(filter);
        };
        _filterChips.Children.Add(b);
    }

    private void RefreshLibraryItems()
    {
        var state = StormSpectrumUiState.Instance;
        var roms = state.GetFilteredRoms();
        _emptyLabel.IsVisible = roms.Count == 0;
        bool isTable = state.ActiveViewMode == SpectrumViewMode.CollectorTable;
        _cardsWrap.IsVisible = !isTable;
        _tableStack.IsVisible = isTable;
        _cardsWrap.Children.Clear();
        _tableStack.Children.Clear();

        foreach (var rom in roms)
        {
            if (isTable) _tableStack.Children.Add(CreateTableRow(rom));
            else _cardsWrap.Children.Add(CreateRomCard(rom));
        }
    }

    private Control CreateRomCard(SpectrumRomRecord rom)
    {
        Color platColor = StormSpectrumUiState.GetSystemBadgeColor(rom.System);
        var card = new AuroraGlassCard
        {
            Width = 204,
            Height = 224,
            Margin = new Thickness(5),
            Padding = new Thickness(12),
            SpotlightEnabled = true,
            Cursor = new Cursor(StandardCursorType.Hand)
        };
        var stack = new StackPanel { Spacing = 8 };

        var banner = new Border
        {
            Height = 104,
            CornerRadius = new CornerRadius(10),
            Background = new LinearGradientBrush
            {
                StartPoint = new RelativePoint(0, 0, RelativeUnit.Relative),
                EndPoint = new RelativePoint(1, 1, RelativeUnit.Relative),
                GradientStops =
                {
                    new GradientStop(Color.FromArgb(145, platColor.R, platColor.G, platColor.B), 0.0),
                    new GradientStop(Color.FromArgb(190, 14, 18, 32), 1.0)
                }
            },
            BorderBrush = new SolidColorBrush(platColor),
            BorderThickness = new Thickness(1),
            Padding = new Thickness(10)
        };

        var bGrid = new Grid { RowDefinitions = new RowDefinitions("Auto,*,Auto") };
        var topRow = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto") };
        topRow.Children.Add(new Border
        {
            Padding = new Thickness(6, 2),
            CornerRadius = new CornerRadius(5),
            Background = new SolidColorBrush(platColor),
            HorizontalAlignment = HorizontalAlignment.Left,
            Child = new TextBlock { Text = rom.SystemShortName, FontSize = 9.5, FontWeight = FontWeight.Black, Foreground = Brushes.White }
        });
        var star = new AuroraVectorIcon
        {
            Kind = AuroraIconKind.StarFavorite,
            Size = 14,
            CustomColorOverride = new SolidColorBrush(rom.IsFavorite ? Color.Parse("#FACC15") : Color.Parse("#94A3B8"))
        };
        topRow.Children.Add(star);
        Grid.SetColumn(star, 1);
        bGrid.Children.Add(topRow);

        var fmtText = new TextBlock { Text = rom.Format, FontSize = 18, FontWeight = FontWeight.Black, Foreground = Brushes.White, HorizontalAlignment = HorizontalAlignment.Center, VerticalAlignment = VerticalAlignment.Center };
        bGrid.Children.Add(fmtText);
        Grid.SetRow(fmtText, 1);

        var crcText = new TextBlock { Text = $"CRC {rom.CrcHex} | {rom.SizeFormatted}", FontSize = 9.5, Foreground = new SolidColorBrush(Color.Parse("#E2E8F0")) };
        bGrid.Children.Add(crcText);
        Grid.SetRow(crcText, 2);

        banner.Child = bGrid;
        stack.Children.Add(banner);

        stack.Children.Add(new TextBlock
        {
            Text = rom.GetDisplayTitle(),
            FontSize = 12.5,
            FontWeight = FontWeight.Bold,
            Foreground = StormThemeBrushes.PrimaryText,
            MaxLines = 2,
            TextTrimming = TextTrimming.CharacterEllipsis,
            TextWrapping = TextWrapping.Wrap
        });

        stack.Children.Add(new TextBlock
        {
            Text = rom.SystemDisplayName,
            FontSize = 10.5,
            Foreground = StormThemeBrushes.SecondaryText,
            TextTrimming = TextTrimming.CharacterEllipsis
        });

        card.Content = stack;
        card.PointerPressed += (_, _) => StormSpectrumUiState.Instance.SelectRom(rom);
        card.DoubleTapped += (_, _) => StormSpectrumUiState.Instance.StartEmulation(rom);
        return card;
    }

    private static Control CreateTableRow(SpectrumRomRecord rom)
    {
        Color platColor = StormSpectrumUiState.GetSystemBadgeColor(rom.System);
        var b = new Border
        {
            Padding = new Thickness(12, 8),
            CornerRadius = new CornerRadius(9),
            Background = StormThemeBrushes.RowSurface,
            BorderBrush = StormThemeBrushes.SubtleBorder,
            BorderThickness = new Thickness(1),
            Cursor = new Cursor(StandardCursorType.Hand)
        };
        var g = new Grid { ColumnDefinitions = new ColumnDefinitions("70,*,140,80,80") };
        g.Children.Add(new TextBlock { Text = rom.SystemShortName, FontSize = 11, FontWeight = FontWeight.Black, Foreground = new SolidColorBrush(platColor), VerticalAlignment = VerticalAlignment.Center });
        var t = new TextBlock { Text = rom.GetDisplayTitle(), FontSize = 12, FontWeight = FontWeight.SemiBold, Foreground = StormThemeBrushes.PrimaryText, VerticalAlignment = VerticalAlignment.Center };
        g.Children.Add(t); Grid.SetColumn(t, 1);
        var sys = new TextBlock { Text = rom.EngineName, FontSize = 11, Foreground = StormThemeBrushes.SecondaryText, VerticalAlignment = VerticalAlignment.Center };
        g.Children.Add(sys); Grid.SetColumn(sys, 2);
        var fmt = new TextBlock { Text = rom.Format, FontSize = 11, Foreground = StormThemeBrushes.SecondaryText, VerticalAlignment = VerticalAlignment.Center };
        g.Children.Add(fmt); Grid.SetColumn(fmt, 3);
        var sz = new TextBlock { Text = rom.SizeFormatted, FontSize = 11, Foreground = StormThemeBrushes.SecondaryText, VerticalAlignment = VerticalAlignment.Center };
        g.Children.Add(sz); Grid.SetColumn(sz, 4);
        b.Child = g;
        b.PointerPressed += (_, _) => StormSpectrumUiState.Instance.SelectRom(rom);
        b.DoubleTapped += (_, _) => StormSpectrumUiState.Instance.StartEmulation(rom);
        return b;
    }

    private static Border CreateMiniToggle(string text, Action onClick)
    {
        var b = new Border
        {
            Height = 27,
            Padding = new Thickness(10, 0),
            CornerRadius = new CornerRadius(7),
            Background = StormThemeBrushes.RowSurface,
            BorderBrush = StormThemeBrushes.SubtleBorder,
            BorderThickness = new Thickness(1),
            Cursor = new Cursor(StandardCursorType.Hand),
            Child = new TextBlock { Text = text, FontSize = 10.5, FontWeight = FontWeight.SemiBold, Foreground = StormThemeBrushes.PrimaryText, VerticalAlignment = VerticalAlignment.Center }
        };
        b.PointerPressed += (_, _) => onClick();
        return b;
    }
}
