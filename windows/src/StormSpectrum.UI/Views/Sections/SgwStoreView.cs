// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using System.Globalization;
using Avalonia;
using Avalonia.Controls;
using Avalonia.Controls.Primitives;
using Avalonia.Input;
using Avalonia.Layout;
using Avalonia.Media;
using Avalonia.Platform.Storage;
using Avalonia.Threading;
using Storm.AuroraFluid.Kit.Controls;
using Storm.AuroraFluid.Kit.Icons;
using Storm.AuroraFluid.Kit.Services;
using StormSpectrum.Core.Localization;
using StormSpectrum.Core.Models;
using StormSpectrum.Core.Native;
using StormSpectrum.Core.Subsystems;
using StormSpectrum.Core.Systems;
using StormSpectrum.UI.Common;
using StormSpectrum.UI.Views.Bento;

namespace StormSpectrum.UI.Views.Sections;

public sealed class SgwStoreView : Grid
{
    private enum SgwPrimaryTab
    {
        Catalog = 0,
        Translations = 1,
        Updates = 2,
    }

    private enum SgwStatusFilter
    {
        All = 0,
        StormTeam = 1,
        Translations = 2,
        Installed = 3,
    }

    private enum SgwRegionFilter
    {
        All = 0,
        Usa = 1,
        Eur = 2,
        Jpn = 3,
        Rus = 4,
        Ww = 5,
    }

    private enum SgwSortMode
    {
        Rating = 0,
        Downloads = 1,
        Newest = 2,
        TitleAsc = 3,
        TitleDesc = 4,
        SizeAsc = 5,
    }

    private readonly Border _headerIconBox;
    private readonly TextBlock _titleText;
    private readonly Border _headerUpdatesBadge;
    private readonly TextBlock _headerUpdatesBadgeText;
    private readonly TextBlock _subtitleText;
    private readonly AuroraSearchBox _searchBox;
    private readonly Border _refreshBtn;
    private readonly TextBlock _refreshLabel;
    private readonly Border _folderBtn;
    private readonly TextBlock _folderLabel;

    private readonly WrapPanel _tabsRow;
    private readonly WrapPanel _platformChipsRow;
    private readonly WrapPanel _filterChipsRow;
    private readonly Border _downloadBanner;
    private readonly TextBlock _dlTitleText;
    private readonly ProgressBar _dlProgressBar;
    private readonly TextBlock _dlStatsText;
    private readonly TextBlock _dlSpeedText;
    private readonly TextBlock _dlPercentText;
    private readonly Border _dlCancelBtn;
    private readonly TextBlock _dlCancelLabel;
    private readonly WrapPanel _cardsWrap;
    private readonly TextBlock _emptyLabel;
    private readonly ScrollViewer _scrollViewer;

    private readonly ComboBox _sortCombo;
    private readonly Border _resetFiltersBtn;
    private readonly TextBlock _resetFiltersLabel;
    private readonly TextBlock _shownCountText;
    private readonly Border _backBtn;
    private readonly TextBlock _backLabel;

    private readonly List<(SgwPrimaryTab Tab, Color Accent, Border Chip, TextBlock Label)> _tabChips = [];
    private readonly List<(StormSpectrumSystem? Sys, Color Accent, Border Chip, TextBlock Label)> _platformChips = [];
    private readonly List<(SgwStatusFilter Filter, Color Accent, Border Chip, TextBlock Label)> _statusChips = [];
    private readonly List<(SgwRegionFilter Region, Border Chip, TextBlock Label)> _regionChips = [];

    private readonly SemaphoreSlim _coverSemaphore = new(4, 4);
    private CancellationTokenSource? _coverCts;
    private SgwPrimaryTab _activeTab = SgwPrimaryTab.Catalog;
    private StormSpectrumSystem? _activeSystem;
    private SgwStatusFilter _statusFilter = SgwStatusFilter.All;
    private SgwRegionFilter _regionFilter = SgwRegionFilter.All;
    private SgwSortMode _sortMode = SgwSortMode.Rating;
    private string _searchQuery = string.Empty;
    private bool _isLoading;
    private bool _isDownloading;
    private bool _suppressSortEvent;
    private CancellationTokenSource? _downloadCts;

    public SgwStoreView()
    {
        Margin = new Thickness(16, 0, 16, 0);
        RowDefinitions = new RowDefinitions("Auto,Auto,Auto,Auto,*,Auto");

        var topBar = new Grid
        {
            Margin = new Thickness(0, 8, 0, 8),
            ColumnDefinitions = new ColumnDefinitions("*,Auto,Auto,Auto"),
            ColumnSpacing = 8
        };

        var headerLeft = new StackPanel
        {
            Orientation = Orientation.Horizontal,
            Spacing = 10,
            VerticalAlignment = VerticalAlignment.Center
        };

        _headerIconBox = new Border
        {
            Width = 38,
            Height = 38,
            CornerRadius = new CornerRadius(10),
            BorderThickness = new Thickness(1),
            VerticalAlignment = VerticalAlignment.Center,
            Child = new AuroraVectorIcon
            {
                Kind = AuroraIconKind.WifiGlobe,
                Size = 20,
                HorizontalAlignment = HorizontalAlignment.Center,
                VerticalAlignment = VerticalAlignment.Center
            }
        };
        headerLeft.Children.Add(_headerIconBox);

        var titleCol = new StackPanel { Spacing = 2, VerticalAlignment = VerticalAlignment.Center };
        var titleRow = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 8, VerticalAlignment = VerticalAlignment.Center };
        _titleText = new TextBlock
        {
            Text = SpectrumLoc.T("CatalogTitle"),
            FontSize = 18,
            FontWeight = FontWeight.Black,
            Foreground = StormThemeBrushes.PrimaryText,
            VerticalAlignment = VerticalAlignment.Center
        };
        titleRow.Children.Add(_titleText);

        _headerUpdatesBadgeText = new TextBlock
        {
            Text = "0",
            FontSize = 10.5,
            FontWeight = FontWeight.Bold,
            Foreground = Brushes.White,
            VerticalAlignment = VerticalAlignment.Center
        };
        _headerUpdatesBadge = new Border
        {
            IsVisible = false,
            Padding = new Thickness(7, 2),
            CornerRadius = new CornerRadius(10),
            Background = new SolidColorBrush(Color.Parse("#10B981")),
            VerticalAlignment = VerticalAlignment.Center,
            Cursor = new Cursor(StandardCursorType.Hand),
            Child = _headerUpdatesBadgeText
        };
        _headerUpdatesBadge.PointerPressed += (_, _) =>
        {
            AuroraTactileFeedbackService.Instance.PlayClick();
            OpenUpdatesTab();
        };
        titleRow.Children.Add(_headerUpdatesBadge);
        titleCol.Children.Add(titleRow);

        _subtitleText = new TextBlock
        {
            Text = SpectrumLoc.T("CatalogSubtitle"),
            FontSize = 11.5,
            Foreground = StormThemeBrushes.SecondaryText,
            TextTrimming = TextTrimming.CharacterEllipsis
        };
        titleCol.Children.Add(_subtitleText);
        headerLeft.Children.Add(titleCol);
        topBar.Children.Add(headerLeft);

        _searchBox = new AuroraSearchBox
        {
            PlaceholderText = SpectrumLoc.T("CatalogSearchPlaceholder"),
            Width = 250,
            VerticalAlignment = VerticalAlignment.Center
        };
        _searchBox.TextChanged += (_, _) =>
        {
            _searchQuery = _searchBox.Text ?? string.Empty;
            RebuildCards();
        };
        topBar.Children.Add(_searchBox);
        Grid.SetColumn(_searchBox, 1);

        (_folderBtn, _folderLabel) = CreateHeaderButton(AuroraIconKind.FolderVault, BuildFolderButtonText(), async () => await PickDownloadFolderAsync());
        topBar.Children.Add(_folderBtn);
        Grid.SetColumn(_folderBtn, 2);

        (_refreshBtn, _refreshLabel) = CreateHeaderButton(AuroraIconKind.ResetCycle, SpectrumLoc.T("CatalogRefreshBtn"), () => _ = LoadCatalogAsync(forceRefresh: true));
        topBar.Children.Add(_refreshBtn);
        Grid.SetColumn(_refreshBtn, 3);

        Children.Add(topBar);

        // Row 1: Primary 3 DS-aligned tabs (Catalog / Translations / Updates) + Platform filter strip
        var filterContainer = new StackPanel { Spacing = 6, Margin = new Thickness(0, 2, 0, 6) };
        _tabsRow = new WrapPanel { Orientation = Orientation.Horizontal };
        AddTabChip(SgwPrimaryTab.Catalog, AuroraIconKind.WifiGlobe, SpectrumLoc.T("CatalogTabCatalog"), Color.Parse("#38BDF8"));
        AddTabChip(SgwPrimaryTab.Translations, AuroraIconKind.AiTranslatorSpark, SpectrumLoc.T("CatalogFilterTranslations"), Color.Parse("#EC4899"));
        AddTabChip(SgwPrimaryTab.Updates, AuroraIconKind.UpdateRocket, string.Format(CultureInfo.InvariantCulture, SpectrumLoc.T("CatalogFilterUpdatesFmt"), 0), Color.Parse("#10B981"));
        filterContainer.Children.Add(_tabsRow);

        _platformChipsRow = new WrapPanel { Orientation = Orientation.Horizontal };
        AddPlatformChip(null, AuroraIconKind.FilterFunnel, SpectrumLoc.T("CatalogFilterAll"), Color.Parse("#6366F1"));
        foreach (var meta in SpectrumSystems.All)
        {
            AddPlatformChip(meta.System, AuroraIconKind.RomCartridge, meta.DisplayName, Color.Parse(meta.DefaultPaletteHex));
        }
        filterContainer.Children.Add(_platformChipsRow);

        _filterChipsRow = new WrapPanel { Orientation = Orientation.Horizontal };
        AddStatusChip(SgwStatusFilter.All, SpectrumLoc.T("CatalogFilterAll"), Color.Parse("#38BDF8"));
        AddStatusChip(SgwStatusFilter.StormTeam, SpectrumLoc.T("CatalogFilterStormTeam"), Color.Parse("#10B981"));
        AddStatusChip(SgwStatusFilter.Translations, SpectrumLoc.T("CatalogFilterTranslations"), Color.Parse("#EC4899"));
        AddStatusChip(SgwStatusFilter.Installed, SpectrumLoc.T("CatalogFilterInstalled"), Color.Parse("#22C55E"));

        _filterChipsRow.Children.Add(new Border
        {
            Width = 1,
            Height = 20,
            Margin = new Thickness(4, 0, 10, 6),
            Background = StormThemeBrushes.SubtleBorder,
            VerticalAlignment = VerticalAlignment.Center
        });

        AddRegionChip(SgwRegionFilter.All, SpectrumLoc.T("CatalogRegionAll"));
        AddRegionChip(SgwRegionFilter.Usa, "USA");
        AddRegionChip(SgwRegionFilter.Eur, "EUR");
        AddRegionChip(SgwRegionFilter.Jpn, "JPN");
        AddRegionChip(SgwRegionFilter.Rus, "RUS");
        AddRegionChip(SgwRegionFilter.Ww, "WW");
        filterContainer.Children.Add(_filterChipsRow);

        Children.Add(filterContainer);
        Grid.SetRow(filterContainer, 1);

        // Row 2: Download Progress Banner
        _downloadBanner = new Border
        {
            IsVisible = false,
            Margin = new Thickness(0, 0, 0, 8),
            Padding = new Thickness(14, 10),
            CornerRadius = new CornerRadius(12),
            BorderThickness = new Thickness(1)
        };
        var dlGrid = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto"), RowDefinitions = new RowDefinitions("Auto,Auto,Auto"), ColumnSpacing = 12, RowSpacing = 6 };
        _dlTitleText = new TextBlock { FontSize = 12.5, FontWeight = FontWeight.Bold, Foreground = StormThemeBrushes.PrimaryText, TextTrimming = TextTrimming.CharacterEllipsis };
        dlGrid.Children.Add(_dlTitleText);

        (_dlCancelBtn, _dlCancelLabel) = CreateHeaderButton(AuroraIconKind.WindowClose, SpectrumLoc.T("ActionCancel"), () => _downloadCts?.Cancel());
        _dlCancelBtn.Height = 28;
        dlGrid.Children.Add(_dlCancelBtn);
        Grid.SetColumn(_dlCancelBtn, 1);
        Grid.SetRowSpan(_dlCancelBtn, 3);

        _dlProgressBar = new ProgressBar { Minimum = 0, Maximum = 100, Value = 0, Height = 7 };
        dlGrid.Children.Add(_dlProgressBar);
        Grid.SetRow(_dlProgressBar, 1);

        var statsRow = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto,Auto"), ColumnSpacing = 10 };
        _dlStatsText = new TextBlock { FontSize = 11, Foreground = StormThemeBrushes.SecondaryText };
        _dlSpeedText = new TextBlock { FontSize = 11, Foreground = StormThemeBrushes.SecondaryText };
        _dlPercentText = new TextBlock { FontSize = 11, FontWeight = FontWeight.Bold, Foreground = StormThemeBrushes.Accent };
        statsRow.Children.Add(_dlStatsText);
        statsRow.Children.Add(_dlSpeedText);
        Grid.SetColumn(_dlSpeedText, 1);
        statsRow.Children.Add(_dlPercentText);
        Grid.SetColumn(_dlPercentText, 2);
        dlGrid.Children.Add(statsRow);
        Grid.SetRow(statsRow, 2);

        _downloadBanner.Child = dlGrid;
        Children.Add(_downloadBanner);
        Grid.SetRow(_downloadBanner, 2);

        // Row 4: Cards Scroll
        _cardsWrap = new WrapPanel { Orientation = Orientation.Horizontal, HorizontalAlignment = HorizontalAlignment.Left };
        _emptyLabel = new TextBlock
        {
            Text = SpectrumLoc.T("CatalogEmptyMsg"),
            FontSize = 13,
            Foreground = StormThemeBrushes.SecondaryText,
            Margin = new Thickness(4, 20, 4, 20),
            IsVisible = false
        };
        var bodyStack = new StackPanel { Spacing = 8 };
        bodyStack.Children.Add(_emptyLabel);
        bodyStack.Children.Add(_cardsWrap);

        _scrollViewer = new ScrollViewer
        {
            Padding = new Thickness(0, 0, 18, 12),
            HorizontalScrollBarVisibility = ScrollBarVisibility.Disabled,
            VerticalScrollBarVisibility = ScrollBarVisibility.Auto,
            Content = bodyStack
        };
        Children.Add(_scrollViewer);
        Grid.SetRow(_scrollViewer, 4);

        // Row 5: DS-aligned bottom bar (Sort 6 modes + Reset + Shown Count + Back to Library)
        var bottomBar = new Grid
        {
            Margin = new Thickness(0, 6, 0, 10),
            ColumnDefinitions = new ColumnDefinitions("Auto,Auto,*,Auto"),
            ColumnSpacing = 10
        };

        _sortCombo = new ComboBox
        {
            MinWidth = 200,
            Height = 32,
            FontSize = 12,
            VerticalAlignment = VerticalAlignment.Center
        };
        PopulateSortCombo();
        _sortCombo.SelectionChanged += (_, _) =>
        {
            if (_suppressSortEvent) return;
            if (_sortCombo.SelectedIndex >= 0 && _sortCombo.SelectedIndex <= 5)
            {
                _sortMode = (SgwSortMode)_sortCombo.SelectedIndex;
                RebuildCards();
            }
        };
        bottomBar.Children.Add(_sortCombo);

        (_resetFiltersBtn, _resetFiltersLabel) = CreateHeaderButton(AuroraIconKind.ResetCycle, SpectrumLoc.T("CatalogResetFilters"), ResetAllFilters);
        bottomBar.Children.Add(_resetFiltersBtn);
        Grid.SetColumn(_resetFiltersBtn, 1);

        _shownCountText = new TextBlock
        {
            Text = string.Format(CultureInfo.InvariantCulture, SpectrumLoc.T("CatalogShownCountFmt"), 0),
            FontSize = 12,
            FontWeight = FontWeight.SemiBold,
            Foreground = StormThemeBrushes.SecondaryText,
            VerticalAlignment = VerticalAlignment.Center,
            HorizontalAlignment = HorizontalAlignment.Right
        };
        bottomBar.Children.Add(_shownCountText);
        Grid.SetColumn(_shownCountText, 2);

        (_backBtn, _backLabel) = CreateHeaderButton(AuroraIconKind.LibraryGrid, SpectrumLoc.T("CatalogBackToLibrary"), () =>
            StormSpectrumUiState.Instance.SetNavSection(NavSectionKind.Library));
        bottomBar.Children.Add(_backBtn);
        Grid.SetColumn(_backBtn, 3);

        Children.Add(bottomBar);
        Grid.SetRow(bottomBar, 5);

        StormSpectrumUiState.Instance.RomUpdatesChanged += () => Dispatcher.UIThread.Post(() =>
        {
            UpdateChipLabelsAndStyles();
            RebuildCards();
        });
        StormSpectrumUiState.Instance.Library.LibraryChanged += () => Dispatcher.UIThread.Post(RebuildCards);
        StormSpectrumUiState.Instance.SettingsSaved += () => Dispatcher.UIThread.Post(() =>
        {
            _folderLabel.Text = BuildFolderButtonText();
        });
        SpectrumLoc.LanguageChanged += _ => Dispatcher.UIThread.Post(ApplyLocalization);
        StormThemeBrushes.BindTheme(this, ApplyThemeStyles);

        ApplyLocalization();
        ApplyThemeStyles();
    }

    public void OpenUpdatesTab()
    {
        _activeTab = SgwPrimaryTab.Updates;
        _activeSystem = null;
        UpdateChipLabelsAndStyles();
        RebuildCards();
        _ = EnsureLoadedAsync();
    }

    public async Task EnsureLoadedAsync(bool forceRefresh = false)
    {
        if (!forceRefresh && StormSpectrumUiState.Instance.CatalogGames.Count > 0)
        {
            UpdateChipLabelsAndStyles();
            RebuildCards();
            return;
        }
        await LoadCatalogAsync(forceRefresh);
    }

    private async Task LoadCatalogAsync(bool forceRefresh)
    {
        if (_isLoading) return;
        _isLoading = true;
        Dispatcher.UIThread.Post(() =>
        {
            _emptyLabel.Text = SpectrumLoc.T("CatalogLoadingMsg");
            _emptyLabel.IsVisible = StormSpectrumUiState.Instance.CatalogGames.Count == 0;
        });

        try
        {
            await StormSpectrumUiState.Instance.RefreshCatalogAndUpdatesAsync(forceRefresh);
        }
        catch (Exception ex)
        {
            Dispatcher.UIThread.Post(() => StormSpectrumUiState.Instance.NotifyStatus(ex.Message));
        }
        finally
        {
            _isLoading = false;
            Dispatcher.UIThread.Post(() =>
            {
                UpdateChipLabelsAndStyles();
                RebuildCards();
            });
        }
    }

    private void PopulateSortCombo()
    {
        _suppressSortEvent = true;
        int cur = (int)_sortMode;
        _sortCombo.ItemsSource = new[]
        {
            SpectrumLoc.T("CatalogSortRating"),
            SpectrumLoc.T("CatalogSortDownloads"),
            SpectrumLoc.T("CatalogSortNewest"),
            SpectrumLoc.T("CatalogSortAz"),
            SpectrumLoc.T("CatalogSortZa"),
            SpectrumLoc.T("CatalogSortSizeAsc"),
        };
        _sortCombo.SelectedIndex = Math.Clamp(cur, 0, 5);
        _suppressSortEvent = false;
    }

    private void ResetAllFilters()
    {
        _activeTab = SgwPrimaryTab.Catalog;
        _activeSystem = null;
        _statusFilter = SgwStatusFilter.All;
        _regionFilter = SgwRegionFilter.All;
        _sortMode = SgwSortMode.Rating;
        _searchQuery = string.Empty;
        _searchBox.Text = string.Empty;
        PopulateSortCombo();
        UpdateChipLabelsAndStyles();
        RebuildCards();
    }

    private void ApplyLocalization()
    {
        _titleText.Text = SpectrumLoc.T("CatalogTitle");
        _subtitleText.Text = SpectrumLoc.T("CatalogSubtitle");
        _searchBox.PlaceholderText = SpectrumLoc.T("CatalogSearchPlaceholder");
        _refreshLabel.Text = SpectrumLoc.T("CatalogRefreshBtn");
        _folderLabel.Text = BuildFolderButtonText();
        _dlCancelLabel.Text = SpectrumLoc.T("ActionCancel");
        _resetFiltersLabel.Text = SpectrumLoc.T("CatalogResetFilters");
        _backLabel.Text = SpectrumLoc.T("CatalogBackToLibrary");
        PopulateSortCombo();
        UpdateChipLabelsAndStyles();
        RebuildCards();
    }

    private void ApplyThemeStyles()
    {
        _headerIconBox.Background = StormThemeBrushes.RowSurface;
        _headerIconBox.BorderBrush = StormThemeBrushes.SubtleBorder;
        _titleText.Foreground = StormThemeBrushes.PrimaryText;
        _subtitleText.Foreground = StormThemeBrushes.SecondaryText;
        _emptyLabel.Foreground = StormThemeBrushes.SecondaryText;
        _refreshBtn.Background = StormThemeBrushes.RowSurface;
        _refreshBtn.BorderBrush = StormThemeBrushes.SubtleBorder;
        _refreshLabel.Foreground = StormThemeBrushes.PrimaryText;
        _folderBtn.Background = StormThemeBrushes.RowSurface;
        _folderBtn.BorderBrush = StormThemeBrushes.SubtleBorder;
        _folderLabel.Foreground = StormThemeBrushes.PrimaryText;
        _resetFiltersBtn.Background = StormThemeBrushes.RowSurface;
        _resetFiltersBtn.BorderBrush = StormThemeBrushes.SubtleBorder;
        _resetFiltersLabel.Foreground = StormThemeBrushes.PrimaryText;
        _backBtn.Background = StormThemeBrushes.RowSurface;
        _backBtn.BorderBrush = StormThemeBrushes.SubtleBorder;
        _backLabel.Foreground = StormThemeBrushes.PrimaryText;
        _shownCountText.Foreground = StormThemeBrushes.SecondaryText;
        _downloadBanner.Background = StormThemeBrushes.CardSurface;
        _downloadBanner.BorderBrush = new SolidColorBrush(StormThemeBrushes.AccentPrimaryColor);
        _dlProgressBar.Foreground = StormThemeBrushes.Accent;
        _dlTitleText.Foreground = StormThemeBrushes.PrimaryText;
        _dlStatsText.Foreground = StormThemeBrushes.SecondaryText;
        _dlSpeedText.Foreground = StormThemeBrushes.SecondaryText;
        _dlPercentText.Foreground = StormThemeBrushes.Accent;
        _dlCancelBtn.Background = StormThemeBrushes.RowSurface;
        _dlCancelBtn.BorderBrush = StormThemeBrushes.SubtleBorder;
        _dlCancelLabel.Foreground = StormThemeBrushes.PrimaryText;
        UpdateChipLabelsAndStyles();
        RebuildCards();
    }

    private string BuildFolderButtonText()
    {
        string dir = SgwCatalogService.ResolveTargetDirectory(StormSpectrumUiState.Instance.Settings);
        string leaf = Path.GetFileName(dir.TrimEnd(Path.DirectorySeparatorChar, Path.AltDirectorySeparatorChar));
        if (string.IsNullOrWhiteSpace(leaf)) leaf = dir;
        return $"{SpectrumLoc.T("CatalogFolderLabel")} {leaf}";
    }

    private async Task PickDownloadFolderAsync()
    {
        var top = TopLevel.GetTopLevel(this);
        if (top?.StorageProvider == null) return;

        var folders = await top.StorageProvider.OpenFolderPickerAsync(new FolderPickerOpenOptions
        {
            Title = SpectrumLoc.T("MenuScanFolder"),
            AllowMultiple = false
        });
        string? folder = folders.Count > 0 ? folders[0].TryGetLocalPath() : null;
        if (!string.IsNullOrWhiteSpace(folder) && Directory.Exists(folder))
        {
            var s = StormSpectrumUiState.Instance.Settings;
            s.RomDirectories.RemoveAll(d => string.Equals(d, folder, StringComparison.OrdinalIgnoreCase));
            s.RomDirectories.Insert(0, folder);
            StormSpectrumUiState.Instance.SaveSettings(notify: true);
            _folderLabel.Text = BuildFolderButtonText();
        }
    }

    private void AddTabChip(SgwPrimaryTab tab, AuroraIconKind icon, string text, Color accent)
    {
        var (chip, tb) = BuildChipControl(icon, text, () =>
        {
            _activeTab = tab;
            UpdateChipLabelsAndStyles();
            RebuildCards();
        });
        _tabsRow.Children.Add(chip);
        _tabChips.Add((tab, accent, chip, tb));
    }

    private void AddPlatformChip(StormSpectrumSystem? sys, AuroraIconKind icon, string text, Color accent)
    {
        var (chip, tb) = BuildChipControl(icon, text, () =>
        {
            _activeSystem = sys;
            UpdateChipLabelsAndStyles();
            RebuildCards();
        }, height: 28);
        _platformChipsRow.Children.Add(chip);
        _platformChips.Add((sys, accent, chip, tb));
    }

    private void AddStatusChip(SgwStatusFilter filter, string text, Color accent)
    {
        var (chip, tb) = BuildChipControl(null, text, () =>
        {
            _statusFilter = filter;
            UpdateChipLabelsAndStyles();
            RebuildCards();
        }, height: 26);
        _filterChipsRow.Children.Add(chip);
        _statusChips.Add((filter, accent, chip, tb));
    }

    private void AddRegionChip(SgwRegionFilter region, string text)
    {
        var (chip, tb) = BuildChipControl(null, text, () =>
        {
            _regionFilter = region;
            UpdateChipLabelsAndStyles();
            RebuildCards();
        }, height: 26);
        _filterChipsRow.Children.Add(chip);
        _regionChips.Add((region, chip, tb));
    }

    private static (Border Chip, TextBlock Label) BuildChipControl(AuroraIconKind? icon, string text, Action onClick, double height = 32)
    {
        var chip = new Border
        {
            Height = height,
            Padding = new Thickness(11, 3),
            Margin = new Thickness(0, 0, 7, 6),
            CornerRadius = new CornerRadius(height / 2.0),
            BorderThickness = new Thickness(1),
            Cursor = new Cursor(StandardCursorType.Hand)
        };
        var row = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 6, VerticalAlignment = VerticalAlignment.Center };
        if (icon.HasValue)
            row.Children.Add(new AuroraVectorIcon { Kind = icon.Value, Size = 13, VerticalAlignment = VerticalAlignment.Center });
        var tb = new TextBlock
        {
            Text = text,
            FontSize = 11.5,
            FontWeight = FontWeight.SemiBold,
            VerticalAlignment = VerticalAlignment.Center,
            TextTrimming = TextTrimming.None,
            TextWrapping = TextWrapping.NoWrap
        };
        row.Children.Add(tb);
        chip.Child = row;
        chip.PointerPressed += (_, _) =>
        {
            AuroraTactileFeedbackService.Instance.PlayClick();
            onClick();
        };
        return (chip, tb);
    }

    private void UpdateChipLabelsAndStyles()
    {
        var allGames = StormSpectrumUiState.Instance.CatalogGames;
        int updateCount = StormSpectrumUiState.Instance.AvailableRomUpdates.Count;
        _headerUpdatesBadge.IsVisible = updateCount > 0;
        _headerUpdatesBadgeText.Text = updateCount > 99 ? "99+" : updateCount.ToString(CultureInfo.InvariantCulture);

        int transCount = allGames.Count(g => g.IsTranslationRelease || g.HasTranslation || g.IsRussianTranslation);
        _subtitleText.Text = allGames.Count > 0
            ? $"{SpectrumLoc.T("CatalogTabCatalog")}: {allGames.Count}  |  {SpectrumLoc.T("CatalogFilterTranslations")}: {transCount}"
            : SpectrumLoc.T("CatalogSubtitle");

        foreach (var (tab, accent, chip, label) in _tabChips)
        {
            label.Text = tab switch
            {
                SgwPrimaryTab.Catalog => $"{SpectrumLoc.T("CatalogTabCatalog")} ({allGames.Count})",
                SgwPrimaryTab.Translations => $"{SpectrumLoc.T("CatalogFilterTranslations")} ({transCount})",
                _ => string.Format(CultureInfo.InvariantCulture, SpectrumLoc.T("CatalogFilterUpdatesFmt"), updateCount)
            };
            bool sel = tab == _activeTab;
            chip.Background = sel ? new SolidColorBrush(Color.FromArgb(80, accent.R, accent.G, accent.B)) : StormThemeBrushes.RowSurface;
            chip.BorderBrush = sel ? new SolidColorBrush(accent) : StormThemeBrushes.SubtleBorder;
            label.Foreground = sel ? StormThemeBrushes.PrimaryText : StormThemeBrushes.BodyText;
        }

        var tabGames = _activeTab switch
        {
            SgwPrimaryTab.Translations => allGames.Where(g => g.IsTranslationRelease || g.HasTranslation || g.IsRussianTranslation).ToList(),
            SgwPrimaryTab.Updates => StormSpectrumUiState.Instance.AvailableRomUpdates.Values.GroupBy(u => $"{u.RemoteGame.System}|{u.RemoteGame.GameId}|{u.RemoteGame.IsTranslationRelease}|{u.RemoteGame.TranslationReleaseId}").Select(g => g.First().RemoteGame).ToList(),
            _ => allGames.ToList()
        };

        // Guarantee "Все (N)" / "All (N)" is ALWAYS the very first visible chip in _platformChipsRow
        if (_platformChips.Count > 0 && _platformChipsRow.Children.Count > 0 && _platformChips[0].Sys != null)
        {
            int allIdx = _platformChips.FindIndex(x => x.Sys == null);
            if (allIdx > 0)
            {
                var allEntry = _platformChips[allIdx];
                _platformChips.RemoveAt(allIdx);
                _platformChips.Insert(0, allEntry);
                _platformChipsRow.Children.Remove(allEntry.Chip);
                _platformChipsRow.Children.Insert(0, allEntry.Chip);
            }
        }

        foreach (var (sys, accent, chip, label) in _platformChips)
        {
            chip.IsVisible = true;
            label.TextTrimming = TextTrimming.None;
            label.TextWrapping = TextWrapping.NoWrap;
            if (sys == null)
            {
                label.Text = $"{SpectrumLoc.T("CatalogFilterAll")} ({tabGames.Count})";
            }
            else
            {
                string fullName = SpectrumSystems.GetDisplayName(sys.Value);
                int sysCount = tabGames.Count(g => SpectrumSystems.MatchesLinkedGroup(g.System, sys.Value));
                label.Text = $"{fullName} ({sysCount})";
            }
            bool sel = sys == _activeSystem;
            chip.Background = sel ? new SolidColorBrush(Color.FromArgb(80, accent.R, accent.G, accent.B)) : StormThemeBrushes.RowSurface;
            chip.BorderBrush = sel ? new SolidColorBrush(accent) : StormThemeBrushes.SubtleBorder;
            label.Foreground = sel ? StormThemeBrushes.PrimaryText : StormThemeBrushes.BodyText;
        }

        foreach (var (flt, accent, chip, label) in _statusChips)
        {
            label.Text = flt switch
            {
                SgwStatusFilter.All => SpectrumLoc.T("CatalogFilterAll"),
                SgwStatusFilter.StormTeam => SpectrumLoc.T("CatalogFilterStormTeam"),
                SgwStatusFilter.Translations => SpectrumLoc.T("CatalogFilterTranslations"),
                _ => SpectrumLoc.T("CatalogFilterInstalled")
            };
            bool sel = flt == _statusFilter;
            chip.Background = sel ? new SolidColorBrush(Color.FromArgb(72, accent.R, accent.G, accent.B)) : StormThemeBrushes.RowSurface;
            chip.BorderBrush = sel ? new SolidColorBrush(accent) : StormThemeBrushes.SubtleBorder;
            label.Foreground = sel ? StormThemeBrushes.PrimaryText : StormThemeBrushes.BodyText;
        }

        Color regAccent = Color.Parse("#38BDF8");
        foreach (var (reg, chip, label) in _regionChips)
        {
            if (reg == SgwRegionFilter.All)
                label.Text = SpectrumLoc.T("CatalogRegionAll");
            bool sel = reg == _regionFilter;
            chip.Background = sel ? new SolidColorBrush(Color.FromArgb(72, regAccent.R, regAccent.G, regAccent.B)) : StormThemeBrushes.RowSurface;
            chip.BorderBrush = sel ? new SolidColorBrush(regAccent) : StormThemeBrushes.SubtleBorder;
            label.Foreground = sel ? StormThemeBrushes.PrimaryText : StormThemeBrushes.BodyText;
        }
    }

    private void RebuildCards()
    {
        _coverCts?.Cancel();
        _coverCts?.Dispose();
        _coverCts = new CancellationTokenSource();
        var coverCt = _coverCts.Token;

        _cardsWrap.Children.Clear();

        var state = StormSpectrumUiState.Instance;
        var allGames = state.CatalogGames;
        var updatesList = state.AvailableRomUpdates.Values.ToList();
        var library = state.Library.AllRoms;

        static bool MatchesUpdate(SgwGameUpdateInfo u, SgwCatalogGame g) =>
            u.RemoteGame.System == g.System &&
            u.RemoteGame.GameId == g.GameId &&
            u.RemoteGame.IsTranslationRelease == g.IsTranslationRelease &&
            (g.TranslationReleaseId <= 0 || u.RemoteGame.TranslationReleaseId <= 0 || u.RemoteGame.TranslationReleaseId == g.TranslationReleaseId);

        IEnumerable<SgwCatalogGame> filtered = _activeTab switch
        {
            SgwPrimaryTab.Translations => allGames.Where(g => g.IsTranslationRelease || g.HasTranslation || g.IsRussianTranslation),
            SgwPrimaryTab.Updates => updatesList.GroupBy(u => $"{u.RemoteGame.System}|{u.RemoteGame.GameId}|{u.RemoteGame.IsTranslationRelease}|{u.RemoteGame.TranslationReleaseId}").Select(g => g.First().RemoteGame),
            _ => allGames
        };

        if (_activeSystem.HasValue)
            filtered = filtered.Where(g => SpectrumSystems.MatchesLinkedGroup(g.System, _activeSystem.Value));

        filtered = _statusFilter switch
        {
            SgwStatusFilter.StormTeam => filtered.Where(g => g.IsStormTeam),
            SgwStatusFilter.Translations => filtered.Where(g => g.IsTranslationRelease || g.HasTranslation || g.IsRussianTranslation),
            SgwStatusFilter.Installed => filtered.Where(g => state.CatalogService.EvaluateGameStatus(g, library, updatesList) != SgwEntryStatus.NotInstalled),
            _ => filtered
        };

        if (_regionFilter != SgwRegionFilter.All)
        {
            string targetCode = _regionFilter switch
            {
                SgwRegionFilter.Usa => "USA",
                SgwRegionFilter.Eur => "EUR",
                SgwRegionFilter.Jpn => "JPN",
                SgwRegionFilter.Rus => "RUS",
                _ => "WW"
            };
            filtered = filtered.Where(g =>
            {
                var codes = SgwCatalogService.SplitRegionStrings(g.Regions).Select(SgwCatalogService.LocalizeRegion).ToList();
                return codes.Contains(targetCode, StringComparer.OrdinalIgnoreCase);
            });
        }

        if (!string.IsNullOrWhiteSpace(_searchQuery))
        {
            string q = _searchQuery.Trim();
            filtered = filtered.Where(g => MatchesQuery(g, q));
        }

        filtered = _sortMode switch
        {
            SgwSortMode.Downloads => filtered.OrderByDescending(g => g.Downloads).ThenByDescending(g => g.AverageRating),
            SgwSortMode.Newest => filtered.OrderByDescending(g => g.CreatedAt, StringComparer.Ordinal).ThenByDescending(g => g.GameId),
            SgwSortMode.TitleAsc => filtered.OrderBy(g => g.Title, StringComparer.OrdinalIgnoreCase),
            SgwSortMode.TitleDesc => filtered.OrderByDescending(g => g.Title, StringComparer.OrdinalIgnoreCase),
            SgwSortMode.SizeAsc => filtered.OrderBy(g => g.FileSizeBytes <= 0 ? long.MaxValue : g.FileSizeBytes).ThenBy(g => g.Title, StringComparer.OrdinalIgnoreCase),
            _ => filtered.OrderByDescending(g => g.AverageRating).ThenByDescending(g => g.Downloads),
        };

        var list = filtered.Take(240).ToList();
        _shownCountText.Text = string.Format(CultureInfo.InvariantCulture, SpectrumLoc.T("CatalogShownCountFmt"), list.Count);

        if (list.Count == 0)
        {
            string? err = state.CatalogService.LastCatalogError;
            _emptyLabel.Text = _isLoading
                ? SpectrumLoc.T("CatalogLoadingMsg")
                : (!string.IsNullOrWhiteSpace(err) && allGames.Count == 0 ? err : SpectrumLoc.T("CatalogEmptyMsg"));
            _emptyLabel.IsVisible = true;
            return;
        }

        _emptyLabel.IsVisible = false;

        foreach (var game in list)
        {
            var updateInfo = updatesList.FirstOrDefault(u => MatchesUpdate(u, game));
            var status = state.CatalogService.EvaluateGameStatus(game, library, updatesList);
            if (updateInfo != null && status != SgwEntryStatus.UpdateAvailable)
                status = SgwEntryStatus.UpdateAvailable;
            _cardsWrap.Children.Add(BuildCatalogCard(game, updateInfo, status, coverCt));
        }
    }

    private static bool MatchesQuery(SgwCatalogGame g, string q)
        => g.Title.Contains(q, StringComparison.OrdinalIgnoreCase) ||
           g.CodeName.Contains(q, StringComparison.OrdinalIgnoreCase) ||
           g.SerialId.Contains(q, StringComparison.OrdinalIgnoreCase) ||
           g.EffectiveTranslator.Contains(q, StringComparison.OrdinalIgnoreCase) ||
           g.OriginalTitle.Contains(q, StringComparison.OrdinalIgnoreCase) ||
           g.PlatformName.Contains(q, StringComparison.OrdinalIgnoreCase);

    private Control BuildCatalogCard(SgwCatalogGame game, SgwGameUpdateInfo? updateInfo, SgwEntryStatus status, CancellationToken coverCt)
    {
        Color platColor = BentoRomCard.GetPlatformBadgeColor(game.System);
        Color stormGreen = Color.Parse("#10B981");

        var card = new AuroraGlassCard
        {
            Width = 368,
            Margin = new Thickness(0, 0, 12, 12),
            Padding = new Thickness(14),
            SpotlightEnabled = true
        };

        var root = new StackPanel { Spacing = 10 };
        var topRow = new Grid { ColumnDefinitions = new ColumnDefinitions("72,*"), ColumnSpacing = 12 };

        var coverBox = new Border
        {
            Width = 72,
            Height = 86,
            CornerRadius = new CornerRadius(10),
            ClipToBounds = true,
            BorderThickness = new Thickness(1),
            BorderBrush = new SolidColorBrush(Color.FromArgb(140, platColor.R, platColor.G, platColor.B)),
            Background = new LinearGradientBrush
            {
                StartPoint = new RelativePoint(0, 0, RelativeUnit.Relative),
                EndPoint = new RelativePoint(1, 1, RelativeUnit.Relative),
                GradientStops =
                {
                    new GradientStop(Color.FromArgb(80, platColor.R, platColor.G, platColor.B), 0.0),
                    new GradientStop(StormThemeBrushes.IsDark ? Color.FromArgb(180, 12, 16, 28) : Color.FromArgb(225, 241, 245, 249), 1.0)
                }
            }
        };

        var coverLayer = new Grid();
        var placeholderIcon = new AuroraVectorIcon
        {
            Kind = game.HasTranslation ? AuroraIconKind.AiTranslatorSpark : AuroraIconKind.RomCartridge,
            Size = 26,
            CustomColorOverride = new SolidColorBrush(game.IsStormTeam ? stormGreen : platColor),
            HorizontalAlignment = HorizontalAlignment.Center,
            VerticalAlignment = VerticalAlignment.Center
        };
        coverLayer.Children.Add(placeholderIcon);
        var coverImg = new Image { Stretch = Stretch.UniformToFill };
        coverLayer.Children.Add(coverImg);
        coverBox.Child = coverLayer;
        topRow.Children.Add(coverBox);

        LoadCoverAsync(game, coverImg, placeholderIcon, coverCt);

        var infoCol = new StackPanel { Spacing = 5, VerticalAlignment = VerticalAlignment.Center };
        infoCol.Children.Add(new TextBlock
        {
            Text = game.Title,
            FontSize = 13.5,
            FontWeight = FontWeight.Bold,
            Foreground = StormThemeBrushes.PrimaryText,
            MaxLines = 2,
            TextWrapping = TextWrapping.Wrap,
            TextTrimming = TextTrimming.CharacterEllipsis
        });

        var splitRegions = SgwCatalogService.SplitRegionStrings(game.Regions)
            .Select(SgwCatalogService.LocalizeRegion)
            .Distinct(StringComparer.OrdinalIgnoreCase)
            .ToList();

        var badges = new WrapPanel { Orientation = Orientation.Horizontal };
        string sysFullName = SpectrumSystems.GetDisplayName(game.System);
        string fullPlatName = (!string.IsNullOrWhiteSpace(game.PlatformName) && game.PlatformName.Trim().Length >= sysFullName.Length - 2)
            ? game.PlatformName.Trim()
            : sysFullName;
        badges.Children.Add(BentoRomCard.CreateTagBadge(fullPlatName, platColor, true));
        foreach (string regCode in splitRegions.Take(2))
            badges.Children.Add(BentoRomCard.CreateTagBadge(regCode, Color.Parse("#38BDF8"), false));
        if (game.IsStormTeam)
            badges.Children.Add(BentoRomCard.CreateTagBadge("STORM TEAM", stormGreen, true));
        else if (game.HasTranslation || game.IsRussianTranslation)
            badges.Children.Add(BentoRomCard.CreateTagBadge("RUS", Color.Parse("#EC4899"), true));
        if (game.HasMods)
            badges.Children.Add(BentoRomCard.CreateTagBadge("MOD", Color.Parse("#8B5CF6"), true));
        if (game.HasRetroAchievements)
            badges.Children.Add(BentoRomCard.CreateTagBadge("RetroAchievements", Color.Parse("#F59E0B"), true));

        var covParts = new List<string>();
        string transType = game.DisplayTranslationType;
        if (!string.IsNullOrWhiteSpace(transType)) covParts.Add(transType);
        if (game.TranslationProgress.HasValue) covParts.Add($"{game.TranslationProgress.Value}%");
        string coverageText = string.Join(" ", covParts);
        if (!string.IsNullOrWhiteSpace(coverageText))
            badges.Children.Add(BentoRomCard.CreateTagBadge(coverageText, stormGreen, false));

        infoCol.Children.Add(badges);

        if (updateInfo != null)
        {
            string reasonKey = updateInfo.Kind switch
            {
                SgwUpdateKind.TranslationAvailable => "CatalogReasonRusAvailable",
                SgwUpdateKind.TranslationUpdate => "CatalogReasonTransUpdate",
                _ => game.IsTranslationRelease ? "CatalogReasonTransUpdate" : "CatalogReasonNewVersion",
            };
            infoCol.Children.Add(new TextBlock
            {
                Text = $"{SpectrumLoc.T(reasonKey)} ({updateInfo.LocalVersion} -> {updateInfo.RemoteVersion})",
                FontSize = 11,
                FontWeight = FontWeight.SemiBold,
                Foreground = new SolidColorBrush(stormGreen),
                TextWrapping = TextWrapping.Wrap
            });
        }

        topRow.Children.Add(infoCol);
        Grid.SetColumn(infoCol, 1);
        root.Children.Add(topRow);

        root.Children.Add(new Border { Height = 1, Background = StormThemeBrushes.SubtleBorder });

        var metaGrid = new Grid
        {
            ColumnDefinitions = new ColumnDefinitions("142,*"),
            ColumnSpacing = 8,
            RowSpacing = 3
        };

        void AddMetaRow(string label, string? value, IBrush? valueBrush = null)
        {
            if (string.IsNullOrWhiteSpace(value)) return;
            int r = metaGrid.RowDefinitions.Count;
            metaGrid.RowDefinitions.Add(new RowDefinition(GridLength.Auto));

            var lbl = new TextBlock
            {
                Text = label,
                FontSize = 11,
                Foreground = StormThemeBrushes.SecondaryText,
                TextTrimming = TextTrimming.CharacterEllipsis,
                VerticalAlignment = VerticalAlignment.Top
            };
            var val = new TextBlock
            {
                Text = value,
                FontSize = 11,
                FontWeight = FontWeight.SemiBold,
                Foreground = valueBrush ?? StormThemeBrushes.PrimaryText,
                TextWrapping = TextWrapping.Wrap,
                VerticalAlignment = VerticalAlignment.Top
            };
            metaGrid.Children.Add(lbl);
            Grid.SetRow(lbl, r);
            metaGrid.Children.Add(val);
            Grid.SetRow(val, r);
            Grid.SetColumn(val, 1);
        }

        AddMetaRow(SpectrumLoc.T("CatalogMetaPlatform"), fullPlatName);
        if (splitRegions.Count > 0)
            AddMetaRow(SpectrumLoc.T("CatalogMetaRegion"), string.Join(", ", splitRegions));
        AddMetaRow(SpectrumLoc.T("CatalogMetaVersion"), game.CleanVersion);

        string translatorBase = game.EffectiveTranslator;
        if (!string.IsNullOrWhiteSpace(translatorBase))
        {
            AddMetaRow(
                SpectrumLoc.T("CatalogMetaTranslator"),
                translatorBase,
                (game.IsStormTeam || game.HasTranslation) ? new SolidColorBrush(stormGreen) : null);
        }

        AddMetaRow(SpectrumLoc.T("CatalogMetaTranslationVersion"), game.CleanTranslationVersion);
        if (!string.IsNullOrWhiteSpace(coverageText))
            AddMetaRow(SpectrumLoc.T("CatalogMetaCoverage"), coverageText, new SolidColorBrush(stormGreen));
        if (game.FileSizeBytes > 0 || (!string.IsNullOrWhiteSpace(game.SizeText) && game.DisplaySize != "-"))
            AddMetaRow(SpectrumLoc.T("CatalogMetaSize"), game.DisplaySize);

        root.Children.Add(metaGrid);

        string notes = !string.IsNullOrWhiteSpace(game.TranslationNotes)
            ? game.TranslationNotes
            : string.Join("\n", new[] { game.Changelog, game.Fixes }.Where(s => !string.IsNullOrWhiteSpace(s)).Distinct());

        if (!string.IsNullOrWhiteSpace(notes) && (game.IsStormTeam || game.IsTranslationRelease))
        {
            var notesCard = new Border
            {
                CornerRadius = new CornerRadius(8),
                Padding = new Thickness(10, 7),
                Background = StormThemeBrushes.RowSurface,
                BorderBrush = StormThemeBrushes.SubtleBorder,
                BorderThickness = new Thickness(1),
                Cursor = new Cursor(StandardCursorType.Hand)
            };
            var notesStack = new StackPanel { Spacing = 6 };
            var notesHeader = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto") };
            var notesToggleLabel = new TextBlock
            {
                Text = SpectrumLoc.T("CatalogNotesShow"),
                FontSize = 11,
                FontWeight = FontWeight.SemiBold,
                Foreground = new SolidColorBrush(stormGreen),
                VerticalAlignment = VerticalAlignment.Center
            };
            var chevron = new TextBlock
            {
                Text = "+",
                FontSize = 12,
                FontWeight = FontWeight.Bold,
                Foreground = new SolidColorBrush(stormGreen),
                VerticalAlignment = VerticalAlignment.Center
            };
            notesHeader.Children.Add(notesToggleLabel);
            notesHeader.Children.Add(chevron);
            Grid.SetColumn(chevron, 1);

            var notesBody = new TextBlock
            {
                Text = notes,
                FontSize = 11,
                Foreground = StormThemeBrushes.BodyText,
                TextWrapping = TextWrapping.Wrap,
                IsVisible = false
            };

            notesStack.Children.Add(notesHeader);
            notesStack.Children.Add(notesBody);
            notesCard.Child = notesStack;

            notesCard.PointerPressed += (_, _) =>
            {
                AuroraTactileFeedbackService.Instance.PlayClick();
                bool expanded = !notesBody.IsVisible;
                notesBody.IsVisible = expanded;
                notesToggleLabel.Text = SpectrumLoc.T(expanded ? "CatalogNotesHide" : "CatalogNotesShow");
                chevron.Text = expanded ? "-" : "+";
            };
            root.Children.Add(notesCard);
        }

        bool canDownload = !_isDownloading && (game.FileExists || !string.IsNullOrWhiteSpace(game.DownloadUrl));
        Color stormRed = Color.Parse("#EF4444");

        IBrush btnBg, btnBorder, btnFg;
        string btnLabel;
        switch (status)
        {
            case SgwEntryStatus.UpdateAvailable:
                btnBg = new SolidColorBrush(stormGreen);
                btnBorder = new SolidColorBrush(stormGreen);
                btnFg = Brushes.White;
                btnLabel = SpectrumLoc.T("CatalogUpdateBtn");
                break;
            case SgwEntryStatus.Installed:
                btnBg = new SolidColorBrush(Color.FromArgb(36, stormGreen.R, stormGreen.G, stormGreen.B));
                btnBorder = new SolidColorBrush(stormGreen);
                btnFg = new SolidColorBrush(stormGreen);
                btnLabel = SpectrumLoc.T("CatalogInstalledBadge");
                break;
            default:
                btnBg = new SolidColorBrush(stormRed);
                btnBorder = new SolidColorBrush(stormRed);
                btnFg = Brushes.White;
                btnLabel = SpectrumLoc.T("CatalogDownloadBtn");
                break;
        }

        var actionBtn = new Border
        {
            Height = 36,
            HorizontalAlignment = HorizontalAlignment.Stretch,
            CornerRadius = new CornerRadius(9),
            Background = btnBg,
            BorderBrush = btnBorder,
            BorderThickness = new Thickness(1),
            Opacity = canDownload ? 1.0 : 0.5,
            Cursor = canDownload ? new Cursor(StandardCursorType.Hand) : new Cursor(StandardCursorType.Arrow),
            Child = new TextBlock
            {
                Text = btnLabel,
                FontSize = 12,
                FontWeight = FontWeight.Bold,
                Foreground = btnFg,
                HorizontalAlignment = HorizontalAlignment.Center,
                VerticalAlignment = VerticalAlignment.Center
            }
        };

        if (status == SgwEntryStatus.UpdateAvailable && updateInfo != null)
            ToolTip.SetTip(actionBtn, SpectrumLoc.T("CatalogUpdateTooltip"));

        if (canDownload)
        {
            actionBtn.PointerPressed += async (_, _) =>
            {
                AuroraTactileFeedbackService.Instance.PlayClick();
                await StartCatalogDownloadAsync(game, updateInfo?.LocalRom);
            };
        }

        root.Children.Add(actionBtn);
        card.Content = root;
        return card;
    }

    protected override void OnDetachedFromVisualTree(VisualTreeAttachmentEventArgs e)
    {
        _coverCts?.Cancel();
        _coverCts?.Dispose();
        _coverCts = null;
        _downloadCts?.Cancel();
        base.OnDetachedFromVisualTree(e);
    }

    private void LoadCoverAsync(SgwCatalogGame game, Image targetImage, Control fallback, CancellationToken ct)
    {
        if (game.GameId <= 0 || ct.IsCancellationRequested) return;
        _ = Task.Run(async () =>
        {
            bool acquired = false;
            try
            {
                await _coverSemaphore.WaitAsync(ct).ConfigureAwait(false);
                acquired = true;
                if (ct.IsCancellationRequested) return;
                string? path = await StormSpectrumUiState.Instance.CatalogService.GetOrDownloadCoverPathAsync(game, ct).ConfigureAwait(false);
                if (ct.IsCancellationRequested || string.IsNullOrWhiteSpace(path)) return;
                await Dispatcher.UIThread.InvokeAsync(() =>
                {
                    if (ct.IsCancellationRequested) return;
                    var bmp = BitmapHelper.LoadBitmapCached(path);
                    if (bmp != null)
                    {
                        targetImage.Source = bmp;
                        fallback.IsVisible = false;
                    }
                });
            }
            catch (OperationCanceledException) { }
            finally
            {
                if (acquired) _coverSemaphore.Release();
            }
        }, ct);
    }

    private async Task StartCatalogDownloadAsync(SgwCatalogGame game, SpectrumRomRecord? replacingRom)
    {
        if (_isDownloading) return;
        _isDownloading = true;
        _downloadCts = new CancellationTokenSource();

        _dlTitleText.Text = string.Format(CultureInfo.InvariantCulture, SpectrumLoc.T("CatalogDownloadingFmt"), game.Title);
        _dlProgressBar.Value = 0;
        _dlProgressBar.IsIndeterminate = game.FileSizeBytes <= 0;
        _dlStatsText.Text = game.DisplaySize;
        _dlSpeedText.Text = string.Empty;
        _dlPercentText.Text = string.Empty;
        _downloadBanner.IsVisible = true;
        RebuildCards();

        var progress = new Progress<SgwDownloadProgress>(p =>
        {
            Dispatcher.UIThread.Post(() =>
            {
                long total = p.TotalBytes > 0 ? p.TotalBytes : game.FileSizeBytes;
                if (total > 1)
                {
                    _dlProgressBar.IsIndeterminate = false;
                    double pct = Math.Clamp((double)p.DownloadedBytes * 100.0 / total, 0.0, 100.0);
                    _dlProgressBar.Value = pct;
                    _dlStatsText.Text = SpectrumLoc.Format("ProgressMbOfMbFmt", p.DownloadedBytes / (1024.0 * 1024.0), total / (1024.0 * 1024.0));
                    _dlPercentText.Text = $"{(int)pct}%";
                }
                else if (!string.IsNullOrWhiteSpace(p.StatusText))
                {
                    _dlStatsText.Text = p.StatusText;
                }
                _dlSpeedText.Text = p.SpeedMbPerSec > 0.05
                    ? string.Format(CultureInfo.InvariantCulture, SpectrumLoc.T("UpdateSpeedMbFmt"), p.SpeedMbPerSec)
                    : string.Empty;
            });
        });

        try
        {
            var res = await StormSpectrumUiState.Instance.DownloadCatalogGameAsync(game, replacingRom, progress, _downloadCts.Token);
            if (!res.Success)
            {
                string errText = res.HttpStatusCode == 404
                    ? SpectrumLoc.T("CatalogHttp404Error")
                    : (res.ErrorMessage ?? SpectrumLoc.T("CommonError"));
                StormSpectrumUiState.Instance.NotifyStatus(errText);
            }
        }
        catch (OperationCanceledException)
        {
            StormSpectrumUiState.Instance.NotifyStatus(SpectrumLoc.T("ActionCancel"));
        }
        catch (Exception ex)
        {
            StormSpectrumUiState.Instance.NotifyStatus(ex.Message);
        }
        finally
        {
            _isDownloading = false;
            _downloadBanner.IsVisible = false;
            _downloadCts?.Dispose();
            _downloadCts = null;
            UpdateChipLabelsAndStyles();
            RebuildCards();
        }
    }

    private static (Border Btn, TextBlock Label) CreateHeaderButton(AuroraIconKind icon, string label, Action onClick)
    {
        var btn = new Border
        {
            Height = 32,
            Padding = new Thickness(10, 4),
            CornerRadius = new CornerRadius(8),
            Background = StormThemeBrushes.RowSurface,
            BorderBrush = StormThemeBrushes.SubtleBorder,
            BorderThickness = new Thickness(1),
            Cursor = new Cursor(StandardCursorType.Hand)
        };
        var row = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 6, VerticalAlignment = VerticalAlignment.Center };
        row.Children.Add(new AuroraVectorIcon { Kind = icon, Size = 14, VerticalAlignment = VerticalAlignment.Center });
        var tb = new TextBlock
        {
            Text = label,
            FontSize = 11.5,
            FontWeight = FontWeight.Medium,
            Foreground = StormThemeBrushes.PrimaryText,
            VerticalAlignment = VerticalAlignment.Center
        };
        row.Children.Add(tb);
        btn.Child = row;
        btn.PointerPressed += (_, _) =>
        {
            AuroraTactileFeedbackService.Instance.PlayClick();
            onClick();
        };
        return (btn, tb);
    }
}
