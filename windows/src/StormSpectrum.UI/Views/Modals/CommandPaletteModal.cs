// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using Avalonia;
using Avalonia.Controls;
using Avalonia.Input;
using Avalonia.Layout;
using Avalonia.Media;
using Avalonia.Threading;
using Storm.AuroraFluid.Kit.Controls;
using Storm.AuroraFluid.Kit.Icons;
using Storm.AuroraFluid.Kit.Services;
using Storm.AuroraFluid.Kit.Themes;
using StormSpectrum.Core.Localization;
using StormSpectrum.Core.Systems;
using StormSpectrum.UI.Common;
using StormSpectrum.UI.Views.Bento;

namespace StormSpectrum.UI.Views.Modals;

public class CommandPaletteModal : AuroraGlassCard
{
    private readonly AuroraSearchBox _searchBox;
    private readonly StackPanel _resultsStack;
    private readonly List<(AuroraIconKind Icon, string Title, string Sub, Action Action)> _actions = [];

    public event Action? CloseRequested;

    public CommandPaletteModal()
    {
        MaxWidth = 560;
        MaxHeight = 460;
        Margin = new Thickness(24, 18);
        HorizontalAlignment = HorizontalAlignment.Stretch;
        VerticalAlignment = VerticalAlignment.Center;
        Padding = new Thickness(16);
        SpotlightEnabled = true;

        var mainGrid = new Grid { RowDefinitions = new RowDefinitions("Auto,*"), RowSpacing = 10 };
        _searchBox = new AuroraSearchBox
        {
            PlaceholderText = SpectrumLoc.T("CmdSearchHint"),
            HotkeyHint = SpectrumLoc.T("CmdEscHint"),
            Height = 40
        };
        _searchBox.TextChanged += (_, _) => FilterActions(_searchBox.Text ?? string.Empty);
        mainGrid.Children.Add(_searchBox);

        var scroll = new ScrollViewer { Padding = new Thickness(0, 0, 6, 0) };
        _resultsStack = new StackPanel { Spacing = 4 };
        scroll.Content = _resultsStack;
        mainGrid.Children.Add(scroll);
        Grid.SetRow(scroll, 1);
        Content = mainGrid;

        RegisterActions();
        SpectrumLoc.LanguageChanged += _ => Dispatcher.UIThread.Post(() =>
        {
            _searchBox.PlaceholderText = SpectrumLoc.T("CmdSearchHint");
            _searchBox.HotkeyHint = SpectrumLoc.T("CmdEscHint");
            RegisterActions();
            FilterActions(_searchBox.Text ?? string.Empty);
        });
        StormThemeBrushes.BindTheme(this, () => FilterActions(_searchBox.Text ?? string.Empty));
        FilterActions(string.Empty);
    }

    private void RegisterActions()
    {
        _actions.Clear();
        _actions.Add((AuroraIconKind.PlayPrism, SpectrumLoc.T("CmdLaunchTitle"), SpectrumLoc.T("CmdLaunchSub"), () =>
        {
            CloseRequested?.Invoke();
            StormSpectrumUiState.Instance.StartEmulation();
        }));
        _actions.Add((AuroraIconKind.SoftwareCpu, SpectrumLoc.T("MenuBootBasic"), SpectrumSystems.GetDisplayName(StormSpectrumUiState.Instance.Settings.ActiveSystem), () =>
        {
            CloseRequested?.Invoke();
            StormSpectrumUiState.Instance.BootMachineBasic(
                StormSpectrumUiState.Instance.Settings.ActiveSystem,
                StormSpectrumUiState.Instance.Settings.ActiveSubmodel);
        }));
        _actions.Add((AuroraIconKind.ImportBox, SpectrumLoc.T("NavCatalog"), SpectrumLoc.T("CatalogSubtitle"), () =>
        {
            CloseRequested?.Invoke();
            StormSpectrumUiState.Instance.SetNavSection(NavSectionKind.Catalog);
        }));
        _actions.Add((AuroraIconKind.TrophyCrown, SpectrumLoc.T("NavAchievements"), SpectrumLoc.T("RaCenterTitle"), () =>
        {
            CloseRequested?.Invoke();
            StormSpectrumUiState.Instance.SetNavSection(NavSectionKind.Achievements);
        }));
        _actions.Add((AuroraIconKind.ShaderPrism, SpectrumLoc.T("CmdSkinsTitle"), SpectrumLoc.T("CmdSkinsSub"), () =>
        {
            CloseRequested?.Invoke();
            StormSpectrumUiState.Instance.SetNavSection(NavSectionKind.SkinsAndOverlays);
        }));
        _actions.Add((AuroraIconKind.SettingsCore, SpectrumLoc.T("CmdSettingsTitle"), SpectrumLoc.T("CmdSettingsSub"), () =>
        {
            CloseRequested?.Invoke();
            StormSpectrumUiState.Instance.SetNavSection(NavSectionKind.Settings);
        }));
        _actions.Add((AuroraIconKind.FolderVault, SpectrumLoc.T("CmdRescanTitle"), SpectrumLoc.T("CmdRescanSub"), async () =>
        {
            CloseRequested?.Invoke();
            await StormSpectrumUiState.Instance.Library.ScanDirectoriesAsync(StormSpectrumUiState.Instance.Settings.RomDirectories);
        }));
        _actions.Add((AuroraIconKind.ThemePalette, SpectrumLoc.T("CmdCycleThemeTitle"), SpectrumLoc.T("CmdCycleThemeSub"), () =>
        {
            CloseRequested?.Invoke();
            CycleTheme();
        }));
        _actions.Add((AuroraIconKind.UpdateRocket, SpectrumLoc.T("CmdCheckUpdatesTitle"), SpectrumLoc.T("CmdCheckUpdatesSub"), () =>
        {
            CloseRequested?.Invoke();
            StormSpectrumUiState.Instance.RequestUpdateCheck(true);
        }));
    }

    private static void CycleTheme()
    {
        string[] themes =
        [
            AuroraThemeManager.ThemeMidnight,
            AuroraThemeManager.ThemeNight,
            AuroraThemeManager.ThemeDark,
            AuroraThemeManager.ThemeDay,
            AuroraThemeManager.ThemeFantasy,
            AuroraThemeManager.ThemeCyberpunk,
            AuroraThemeManager.ThemeWarhammer40K,
            AuroraThemeManager.ThemeElemental,
            AuroraThemeManager.ThemeMatrix,
            AuroraThemeManager.ThemeGothic,
            AuroraThemeManager.ThemeFlagship
        ];
        int idx = Array.IndexOf(themes, AuroraThemeManager.Instance.CurrentTheme.Id);
        string next = themes[(idx + 1 + themes.Length) % themes.Length];
        AuroraThemeManager.Instance.ApplyTheme(next);
        StormSpectrumUiState.Instance.Settings.Theme = next;
        StormSpectrumUiState.Instance.SaveSettings();
    }

    private void FilterActions(string q)
    {
        _resultsStack.Children.Clear();
        string clean = q.Trim().ToLowerInvariant();

        var matched = string.IsNullOrWhiteSpace(clean)
            ? _actions
            : _actions.Where(a => a.Title.ToLowerInvariant().Contains(clean) || a.Sub.ToLowerInvariant().Contains(clean)).ToList();

        foreach (var a in matched)
        {
            _resultsStack.Children.Add(CreateRow(a.Icon, a.Title, a.Sub, a.Action));
        }

        var roms = string.IsNullOrWhiteSpace(clean)
            ? StormSpectrumUiState.Instance.Library.AllRoms.Take(6)
            : StormSpectrumUiState.Instance.Library.AllRoms
                .Where(r => r.GetDisplayTitle().ToLowerInvariant().Contains(clean) ||
                            r.Format.ToLowerInvariant().Contains(clean) ||
                            r.SystemDisplayName.ToLowerInvariant().Contains(clean))
                .Take(12);

        foreach (var rom in roms)
        {
            var captured = rom;
            _resultsStack.Children.Add(CreateRow(
                AuroraIconKind.RomCartridge,
                captured.GetDisplayTitle(),
                $"{captured.SystemShortName} | {captured.Format} | {BentoRomCard.FormatRomSize(captured.FileSizeBytes)} | CRC32: {captured.CrcHex}",
                () =>
                {
                    CloseRequested?.Invoke();
                    StormSpectrumUiState.Instance.StartEmulation(captured);
                }));
        }
    }

    private static Border CreateRow(AuroraIconKind icon, string title, string sub, Action onExecute)
    {
        var row = new Border
        {
            Height = 44,
            Padding = new Thickness(10, 4),
            CornerRadius = new CornerRadius(8),
            Background = StormThemeBrushes.RowSurface,
            Cursor = new Cursor(StandardCursorType.Hand)
        };
        var g = new Grid { ColumnDefinitions = new ColumnDefinitions("Auto,*") };
        g.Children.Add(new AuroraVectorIcon { Kind = icon, Size = 18, VerticalAlignment = VerticalAlignment.Center, Margin = new Thickness(0, 0, 10, 0) });

        var s = new StackPanel { VerticalAlignment = VerticalAlignment.Center };
        s.Children.Add(new TextBlock { Text = title, FontSize = 12, FontWeight = FontWeight.Bold, Foreground = StormThemeBrushes.PrimaryText, TextTrimming = TextTrimming.CharacterEllipsis });
        s.Children.Add(new TextBlock { Text = sub, FontSize = 9.5, Foreground = StormThemeBrushes.SecondaryText, TextTrimming = TextTrimming.CharacterEllipsis });
        g.Children.Add(s);
        Grid.SetColumn(s, 1);

        row.Child = g;
        row.PointerEntered += (_, _) => row.Background = StormThemeBrushes.HoverSurface;
        row.PointerExited += (_, _) => row.Background = StormThemeBrushes.RowSurface;
        row.PointerPressed += (_, _) =>
        {
            AuroraTactileFeedbackService.Instance.PlayClick();
            onExecute();
        };
        return row;
    }
}
