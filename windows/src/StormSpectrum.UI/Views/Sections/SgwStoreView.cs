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
using StormSpectrum.Core.Localization;
using StormSpectrum.Core.Native;
using StormSpectrum.Core.Paths;
using StormSpectrum.Core.Subsystems;
using StormSpectrum.Core.Systems;
using StormSpectrum.UI.Common;

namespace StormSpectrum.UI.Views.Sections;

/// <summary>
/// STORM GAMES WORLD Store View covering ALL 10 LIVE MySQL SGW platform IDs:
/// 267 (ZX Spectrum), 369 (ZX Next), 761 (Pentagon 128), 762 (Scorpion ZS-256), 763 (ATM Turbo),
/// 268 (ZX80), 269 (ZX81), 266 (Sinclair QL), 730 (SAM Coupe), 119 (Jupiter Ace),
/// plus Translations and Updates tabs.
/// </summary>
public sealed class SgwStoreView : Grid
{
    private const int FilterTranslations = -1;
    private const int FilterUpdates = -2;

    private readonly TextBlock _titleText;
    private readonly TextBlock _subtitleText;
    private readonly AuroraSearchBox _searchBox;
    private readonly WrapPanel _chipsPanel;
    private readonly Border _downloadBanner;
    private readonly TextBlock _dlTitleText;
    private readonly ProgressBar _dlProgressBar;
    private readonly WrapPanel _cardsWrap;
    private readonly TextBlock _emptyLabel;
    private int _selectedFilter = (int)StormSpectrumSystem.ZxSpectrum; // 0..9 = system, -1 = Translations, -2 = Updates
    private string _searchQuery = string.Empty;
    private bool _isLoading;

    public SgwStoreView()
    {
        Margin = new Thickness(16, 0, 16, 0);
        RowDefinitions = new RowDefinitions("Auto,Auto,Auto,*");

        // Header
        var topBar = new Grid { Margin = new Thickness(0, 8, 0, 8), ColumnDefinitions = new ColumnDefinitions("*,Auto,Auto"), ColumnSpacing = 8 };
        var titleCol = new StackPanel { Spacing = 2, VerticalAlignment = VerticalAlignment.Center };
        _titleText = new TextBlock { Text = SpectrumLoc.T("CatalogTitle"), FontSize = 18, FontWeight = FontWeight.Black, Foreground = StormThemeBrushes.PrimaryText };
        _subtitleText = new TextBlock { Text = SpectrumLoc.T("CatalogSubtitle"), FontSize = 11.5, Foreground = StormThemeBrushes.SecondaryText };
        titleCol.Children.Add(_titleText);
        titleCol.Children.Add(_subtitleText);
        topBar.Children.Add(titleCol);

        _searchBox = new AuroraSearchBox { PlaceholderText = SpectrumLoc.T("CatalogSearchPlaceholder"), Width = 250, VerticalAlignment = VerticalAlignment.Center };
        _searchBox.TextChanged += (_, _) => { _searchQuery = _searchBox.Text ?? string.Empty; RebuildCards(); };
        topBar.Children.Add(_searchBox);
        Grid.SetColumn(_searchBox, 1);

        var refreshBtn = new AuroraVolumetricButton
        {
            Height = 34,
            Padding = new Thickness(14, 0),
            Content = new TextBlock { Text = SpectrumLoc.T("CatalogRefreshBtn"), FontSize = 11.5, FontWeight = FontWeight.Bold, Foreground = Brushes.White, VerticalAlignment = VerticalAlignment.Center }
        };
        refreshBtn.Click += (_, _) => _ = LoadCatalogAsync(forceRefresh: true);
        topBar.Children.Add(refreshBtn);
        Grid.SetColumn(refreshBtn, 2);
        Children.Add(topBar);

        // 10 Platform Filter Chips + Translations + Updates
        _chipsPanel = new WrapPanel { Orientation = Orientation.Horizontal, Margin = new Thickness(0, 0, 0, 8) };
        RebuildChips();
        Children.Add(_chipsPanel);
        Grid.SetRow(_chipsPanel, 1);

        // Download Banner
        _downloadBanner = new Border
        {
            IsVisible = false,
            Margin = new Thickness(0, 0, 0, 8),
            Padding = new Thickness(12, 8),
            CornerRadius = new CornerRadius(10),
            Background = StormThemeBrushes.RowSurface,
            BorderBrush = StormThemeBrushes.Accent,
            BorderThickness = new Thickness(1)
        };
        var dlStack = new StackPanel { Spacing = 5 };
        _dlTitleText = new TextBlock { FontSize = 12, FontWeight = FontWeight.Bold, Foreground = StormThemeBrushes.PrimaryText };
        _dlProgressBar = new ProgressBar { Minimum = 0, Maximum = 100, Height = 6 };
        dlStack.Children.Add(_dlTitleText);
        dlStack.Children.Add(_dlProgressBar);
        _downloadBanner.Child = dlStack;
        Children.Add(_downloadBanner);
        Grid.SetRow(_downloadBanner, 2);

        // Cards
        _cardsWrap = new WrapPanel { Orientation = Orientation.Horizontal };
        _emptyLabel = new TextBlock { Text = SpectrumLoc.T("CatalogEmptyMsg"), FontSize = 13, Foreground = StormThemeBrushes.SecondaryText, Margin = new Thickness(4, 16) };
        var body = new StackPanel { Spacing = 8 };
        body.Children.Add(_emptyLabel);
        body.Children.Add(_cardsWrap);
        var scroll = new ScrollViewer { Padding = new Thickness(0, 0, 10, 14), HorizontalScrollBarVisibility = ScrollBarVisibility.Disabled, Content = body };
        Children.Add(scroll);
        Grid.SetRow(scroll, 3);

        StormSpectrumUiState.Instance.RomUpdatesChanged += () => Dispatcher.UIThread.Post(() => { RebuildChips(); RebuildCards(); });
        StormThemeBrushes.BindTheme(this, () => { RebuildChips(); RebuildCards(); });
        _ = LoadCatalogAsync(forceRefresh: false);
    }

    public void OpenUpdatesTab()
    {
        _selectedFilter = FilterUpdates;
        RebuildChips();
        RebuildCards();
    }

    public async Task LoadCatalogAsync(bool forceRefresh)
    {
        if (_isLoading) return;
        _isLoading = true;
        try
        {
            await StormSpectrumUiState.Instance.RefreshCatalogAndUpdatesAsync(forceRefresh);
            Dispatcher.UIThread.Post(() => { RebuildChips(); RebuildCards(); });
        }
        finally
        {
            _isLoading = false;
        }
    }

    private void RebuildChips()
    {
        _chipsPanel.Children.Clear();
        foreach (var meta in SpectrumSystems.All)
        {
            int idx = (int)meta.System;
            AddChip(idx, $"{meta.ShortCode} ({meta.SgwPlatformId})", meta.DefaultPaletteHex);
        }
        AddChip(FilterTranslations, SpectrumLoc.T("CatalogFilterTranslations"), "#EC4899");
        int updCount = StormSpectrumUiState.Instance.AvailableRomUpdates.Count;
        AddChip(FilterUpdates, SpectrumLoc.Format("CatalogFilterUpdatesFmt", updCount), "#10B981");
    }

    private void AddChip(int id, string text, string hex)
    {
        bool sel = _selectedFilter == id;
        Color c = Color.Parse(hex);
        var b = new Border
        {
            Height = 28,
            Margin = new Thickness(0, 0, 5, 5),
            Padding = new Thickness(10, 0),
            CornerRadius = new CornerRadius(14),
            Background = sel ? new SolidColorBrush(Color.FromArgb(210, c.R, c.G, c.B)) : StormThemeBrushes.RowSurface,
            BorderBrush = new SolidColorBrush(sel ? c : Color.FromArgb(80, c.R, c.G, c.B)),
            BorderThickness = new Thickness(1),
            Cursor = new Cursor(StandardCursorType.Hand),
            Child = new TextBlock { Text = text, FontSize = 10.5, FontWeight = FontWeight.Bold, Foreground = sel ? Brushes.White : StormThemeBrushes.PrimaryText, VerticalAlignment = VerticalAlignment.Center }
        };
        b.PointerPressed += (_, _) =>
        {
            AuroraTactileFeedbackService.Instance.PlayClick();
            _selectedFilter = id;
            RebuildChips();
            RebuildCards();
        };
        _chipsPanel.Children.Add(b);
    }

    private void RebuildCards()
    {
        _cardsWrap.Children.Clear();
        var state = StormSpectrumUiState.Instance;
        IEnumerable<SgwCatalogGame> items = state.CatalogGames;

        if (_selectedFilter == FilterTranslations)
        {
            items = items.Where(g => g.IsTranslationRelease || g.HasTranslation);
        }
        else if (_selectedFilter == FilterUpdates)
        {
            var updIds = state.AvailableRomUpdates.Values.Select(u => u.RemoteGame.GameId).ToHashSet();
            items = items.Where(g => updIds.Contains(g.GameId));
        }
        else if (_selectedFilter >= 0)
        {
            items = items.Where(g => (int)g.System == _selectedFilter);
        }

        if (!string.IsNullOrWhiteSpace(_searchQuery))
        {
            string q = _searchQuery.Trim();
            items = items.Where(g => g.Title.Contains(q, StringComparison.OrdinalIgnoreCase) ||
                                     g.OriginalTitle.Contains(q, StringComparison.OrdinalIgnoreCase));
        }

        var list = items.Take(120).ToList();
        _emptyLabel.IsVisible = list.Count == 0;
        _emptyLabel.Text = _isLoading ? "Loading STORM GAMES WORLD catalog..." : SpectrumLoc.T("CatalogEmptyMsg");

        foreach (var game in list)
        {
            _cardsWrap.Children.Add(CreateCatalogCard(game));
        }
    }

    private Control CreateCatalogCard(SgwCatalogGame game)
    {
        Color c = StormSpectrumUiState.GetSystemBadgeColor(game.System);
        var card = new AuroraGlassCard { Width = 228, Margin = new Thickness(5), Padding = new Thickness(12), SpotlightEnabled = true };
        var stack = new StackPanel { Spacing = 6 };

        var badges = new WrapPanel { Orientation = Orientation.Horizontal };
        badges.Children.Add(new Border
        {
            Margin = new Thickness(0, 0, 5, 0),
            Padding = new Thickness(6, 2),
            CornerRadius = new CornerRadius(5),
            Background = new SolidColorBrush(c),
            Child = new TextBlock { Text = $"{SpectrumSystems.GetShortName(game.System)} #{game.PlatformId}", FontSize = 9.5, FontWeight = FontWeight.Black, Foreground = Brushes.White }
        });
        if (game.HasTranslation)
        {
            badges.Children.Add(new Border
            {
                Padding = new Thickness(6, 2),
                CornerRadius = new CornerRadius(5),
                Background = new SolidColorBrush(Color.Parse(game.IsStormTeam ? "#10B981" : "#EC4899")),
                Child = new TextBlock { Text = game.IsStormTeam ? "STORM RUS" : "RUS", FontSize = 9.5, FontWeight = FontWeight.Bold, Foreground = Brushes.White }
            });
        }
        stack.Children.Add(badges);

        stack.Children.Add(new TextBlock
        {
            Text = game.Title,
            FontSize = 12.5,
            FontWeight = FontWeight.Bold,
            Foreground = StormThemeBrushes.PrimaryText,
            MaxLines = 2,
            TextTrimming = TextTrimming.CharacterEllipsis,
            TextWrapping = TextWrapping.Wrap
        });

        stack.Children.Add(new TextBlock
        {
            Text = $"{game.PlatformName} | {game.DisplaySize}",
            FontSize = 10.5,
            Foreground = StormThemeBrushes.SecondaryText
        });

        var dlBtn = new AuroraVolumetricButton
        {
            IsHero = true,
            Height = 30,
            Content = new TextBlock { Text = SpectrumLoc.T("CatalogDownloadBtn"), FontSize = 11.5, FontWeight = FontWeight.Bold, Foreground = Brushes.White, VerticalAlignment = VerticalAlignment.Center }
        };
        dlBtn.Click += (_, _) => _ = DownloadGameAsync(game);
        stack.Children.Add(dlBtn);

        card.Content = stack;
        return card;
    }

    private async Task DownloadGameAsync(SgwCatalogGame game)
    {
        var state = StormSpectrumUiState.Instance;
        _downloadBanner.IsVisible = true;
        _dlTitleText.Text = $"Downloading {game.Title}...";
        _dlProgressBar.Value = 0;

        var progress = new Progress<SgwDownloadProgress>(p =>
        {
            Dispatcher.UIThread.Post(() =>
            {
                double pct = p.TotalBytes > 0 ? Math.Clamp(p.DownloadedBytes * 100.0 / p.TotalBytes, 0, 100) : 50;
                _dlProgressBar.Value = pct;
                _dlTitleText.Text = $"{game.Title} ({p.SpeedMbPerSec:F1} MB/s)";
            });
        });

        var res = await state.CatalogService.DownloadAndInstallAsync(game, StormSpectrumPaths.RomsDirectory, state.Library, progress);
        Dispatcher.UIThread.Post(() =>
        {
            _downloadBanner.IsVisible = false;
            if (res.Success && res.NewRecord != null)
            {
                state.SelectRom(res.NewRecord);
                state.NotifyStatus($"Installed: {res.NewRecord.GetDisplayTitle()}");
            }
            else
            {
                state.NotifyStatus(res.ErrorMessage ?? "Download failed");
            }
        });
    }
}
