// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using Avalonia;
using Avalonia.Controls;
using Avalonia.Controls.Primitives;
using Avalonia.Input;
using Avalonia.Layout;
using Avalonia.Media;
using Avalonia.Platform.Storage;
using Avalonia.Threading;
using Storm.AuroraFluid.Kit.Icons;
using Storm.AuroraFluid.Kit.Services;
using Storm.AuroraFluid.Kit.Themes;
using StormSpectrum.Core.Library;
using StormSpectrum.Core.Localization;
using StormSpectrum.Core.Models;
using StormSpectrum.Core.Systems;
using StormSpectrum.UI.Common;

namespace StormSpectrum.UI.Views.Bento;

/// <summary>
/// Library workspace with unified single-row 2-Dropdown Filter Bar (Scope + Platform),
/// Sort dropdown, Grid/List view toggle, Add Folder action, Hero & Hardware cards,
/// and configurable 152..256px Cover Grid or Collector List Table.
/// </summary>
public class BentoWorkspaceView : Grid
{
    private sealed record ScopeOption(SpectrumScopeFilter Scope, string LocKey);
    private sealed record PlatformOption(SpectrumPlatformFilter Filter, string? LocKey, string? FixedName);
    private sealed record SortOption(SpectrumSortMode Sort, string LocKey);

    private static readonly ScopeOption[] ScopeOptions =
    [
        new(SpectrumScopeFilter.AllGames, "FilterScopeAll"),
        new(SpectrumScopeFilter.Favorites, "FilterScopeFavorites"),
        new(SpectrumScopeFilter.RecentlyPlayed, "FilterScopeRecent"),
        new(SpectrumScopeFilter.NeverPlayed, "FilterScopeNeverPlayed"),
        new(SpectrumScopeFilter.WithSaves, "FilterScopeWithSaves"),
        new(SpectrumScopeFilter.Translations, "FilterScopeTranslations"),
        new(SpectrumScopeFilter.RetroAchievements, "FilterScopeRetroAchievements"),
    ];

    private static readonly PlatformOption[] PlatformOptions =
    [
        new(SpectrumPlatformFilter.All, "PlatformFilterAll", null),
        new(SpectrumPlatformFilter.ZxSpectrum, null, "Sinclair ZX Spectrum"),
        new(SpectrumPlatformFilter.ZxSpectrumNext, null, "Sinclair ZX Spectrum Next"),
        new(SpectrumPlatformFilter.Zx80, null, "Sinclair ZX80"),
        new(SpectrumPlatformFilter.Zx81, null, "Sinclair ZX81"),
        new(SpectrumPlatformFilter.SinclairQl, null, "Sinclair QL"),
        new(SpectrumPlatformFilter.JupiterAce, null, "Jupiter Ace"),
        new(SpectrumPlatformFilter.SamCoupe, null, "MGT SAM Coupe"),
        new(SpectrumPlatformFilter.TimexSinclair2068, "PlatformTimex2068", null),
        new(SpectrumPlatformFilter.Pentagon, "PlatformPentagon", null),
        new(SpectrumPlatformFilter.Scorpion, "PlatformScorpion", null),
        new(SpectrumPlatformFilter.AtmTurbo, "PlatformAtmTurbo", null),
    ];

    private static readonly SortOption[] SortOptions =
    [
        new(SpectrumSortMode.Title, "SortTitle"),
        new(SpectrumSortMode.RecentlyPlayed, "SortRecent"),
        new(SpectrumSortMode.MostPlayed, "SortMostPlayed"),
        new(SpectrumSortMode.FileSize, "SortSize"),
        new(SpectrumSortMode.System, "SortSystem"),
    ];
    private static readonly string[] ScopeIconFiles = ["ic_cat_all_games.png", "ic_cat_favorites.png", "ic_cat_recent.png", "ic_cat_unplayed.png", "ic_cat_saves.png", "ic_cat_translations.png", "ic_cat_achievements.png"];
    private static readonly string[] PlatformIconFiles = ["ic_plat_all.png", "ic_plat_zx_spectrum.png", "ic_plat_zx_spectrum_next.png", "ic_plat_zx80.png", "ic_plat_zx81.png", "ic_plat_sinclair_ql.png", "ic_plat_jupiter_ace.png", "ic_plat_sam_coupe.png", "ic_plat_zx_spectrum.png", "ic_plat_pentagon.png", "ic_plat_scorpion.png", "ic_plat_atm_turbo.png"];


    private readonly Border _filterBarCard;
    private readonly ComboBox _scopeDropdown;
    private readonly ComboBox _platformDropdown;
    private readonly ComboBox _sortDropdown;
    private readonly WrapPanel _romsWrapPanel;
    private readonly ScrollViewer _cardsScrollViewer;
    private readonly CollectorTableView _collectorTable;
    private readonly BentoHeroCard _heroCard;
    private readonly BentoHardwareCard _hwCard;
    private readonly Border _viewToggleBtn;
    private readonly AuroraVectorIcon _viewToggleIcon;
    private readonly TextBlock _viewToggleLabel;
    private readonly Border _scanBtn;
    private readonly TextBlock _scanLabel;
    private readonly Border _sgwUpdatesBanner;
    private readonly TextBlock _sgwUpdatesBannerText;
    private readonly TextBlock _sgwUpdatesOpenLabel;
    private readonly Border _quickJumpRail;
    private readonly StackPanel _quickJumpStack;
    private readonly Border _quickJumpBubble;
    private readonly TextBlock _quickJumpBubbleText;
    private readonly List<(string Bucket, BentoRomCard FirstCard, Border ItemBorder, TextBlock ItemLabel)> _quickJumpItems = [];

    private bool _suppressDropdownEvents;
    private DispatcherTimer? _smoothScrollTimer;
    private double _scrollStartY;
    private double _scrollTargetY;
    private long _scrollStartTick;
    private bool _isDraggingRail;
    private int _activeRailIndex = -1;

    public BentoWorkspaceView()
    {
        Margin = new Thickness(16, 0, 16, 0);
        RowDefinitions = new RowDefinitions("Auto,Auto,*");

        // Single-row Unified 2-Dropdown Filter Bar (Scope Dropdown + Platform Dropdown + Sort + View + Add Folder)
        var filterGrid = new Grid
        {
            ColumnDefinitions = new ColumnDefinitions("Auto,Auto,*,Auto"),
            ColumnSpacing = 6,
            VerticalAlignment = VerticalAlignment.Center
        };

        var scopeGroup = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 5, VerticalAlignment = VerticalAlignment.Center };
        scopeGroup.Children.Add(new AuroraVectorIcon { Kind = AuroraIconKind.FilterFunnel, Size = 14, VerticalAlignment = VerticalAlignment.Center });
        _scopeDropdown = new ComboBox
        {
            ItemTemplate = StormDropdownIcons.ItemTemplate,
            MinWidth = 148,
            MaxWidth = 182,
            Height = 32,
            CornerRadius = new CornerRadius(8),
            VerticalAlignment = VerticalAlignment.Center
        };
        _scopeDropdown.SelectionChanged += (_, _) =>
        {
            if (_suppressDropdownEvents || _scopeDropdown.SelectedIndex < 0) return;
            int idx = Math.Clamp(_scopeDropdown.SelectedIndex, 0, ScopeOptions.Length - 1);
            AuroraTactileFeedbackService.Instance.PlayClick();
            StormSpectrumUiState.Instance.SetScopeFilter(ScopeOptions[idx].Scope);
        };
        scopeGroup.Children.Add(_scopeDropdown);
        filterGrid.Children.Add(scopeGroup);

        var platGroup = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 5, VerticalAlignment = VerticalAlignment.Center };
        platGroup.Children.Add(new AuroraVectorIcon { Kind = AuroraIconKind.PlatformChip, Size = 14, VerticalAlignment = VerticalAlignment.Center });
        _platformDropdown = new ComboBox
        {
            ItemTemplate = StormDropdownIcons.ItemTemplate,
            MinWidth = 192,
            MaxWidth = 232,
            Height = 32,
            CornerRadius = new CornerRadius(8),
            VerticalAlignment = VerticalAlignment.Center
        };
        _platformDropdown.SelectionChanged += (_, _) =>
        {
            if (_suppressDropdownEvents || _platformDropdown.SelectedIndex < 0) return;
            int idx = Math.Clamp(_platformDropdown.SelectedIndex, 0, PlatformOptions.Length - 1);
            AuroraTactileFeedbackService.Instance.PlayClick();
            StormSpectrumUiState.Instance.SetFilter(PlatformOptions[idx].Filter);
        };
        platGroup.Children.Add(_platformDropdown);
        filterGrid.Children.Add(platGroup);
        Grid.SetColumn(platGroup, 1);

        var rightStack = new StackPanel
        {
            Orientation = Orientation.Horizontal,
            Spacing = 6,
            VerticalAlignment = VerticalAlignment.Center
        };

        var sortGroup = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 4, VerticalAlignment = VerticalAlignment.Center };
        sortGroup.Children.Add(new AuroraVectorIcon { Kind = AuroraIconKind.SortOrder, Size = 14, VerticalAlignment = VerticalAlignment.Center });
        _sortDropdown = new ComboBox
        {
            MinWidth = 128,
            MaxWidth = 148,
            Height = 32,
            CornerRadius = new CornerRadius(8),
            VerticalAlignment = VerticalAlignment.Center
        };
        _sortDropdown.SelectionChanged += (_, _) =>
        {
            if (_suppressDropdownEvents || _sortDropdown.SelectedIndex < 0) return;
            int idx = Math.Clamp(_sortDropdown.SelectedIndex, 0, SortOptions.Length - 1);
            AuroraTactileFeedbackService.Instance.PlayClick();
            StormSpectrumUiState.Instance.SetSort(SortOptions[idx].Sort);
        };
        sortGroup.Children.Add(_sortDropdown);
        rightStack.Children.Add(sortGroup);

        (_viewToggleBtn, _viewToggleIcon, _viewToggleLabel) = CreateActionButton(AuroraIconKind.LibraryGrid, SpectrumLoc.T("ViewModeGrid"), () =>
        {
            var next = StormSpectrumUiState.Instance.ActiveViewMode == SpectrumViewMode.BentoCards
                ? SpectrumViewMode.CollectorTable
                : SpectrumViewMode.BentoCards;
            StormSpectrumUiState.Instance.SetViewMode(next);
        });
        (_scanBtn, _, _scanLabel) = CreateActionButton(AuroraIconKind.FolderVault, SpectrumLoc.T("BtnAddFolder"), async () => await PickAndScanFolderAsync());
        rightStack.Children.Add(_viewToggleBtn);
        rightStack.Children.Add(_scanBtn);
        filterGrid.Children.Add(rightStack);
        Grid.SetColumn(rightStack, 3);

        _filterBarCard = new Border
        {
            Margin = new Thickness(0, 6, 0, 8),
            Padding = new Thickness(10, 6),
            CornerRadius = new CornerRadius(10),
            BorderThickness = new Thickness(1),
            Child = filterGrid
        };
        Children.Add(_filterBarCard);
        Grid.SetRow(_filterBarCard, 0);

        var topBentoGrid = new Grid
        {
            Margin = new Thickness(0, 0, 0, 10),
            ColumnDefinitions = new ColumnDefinitions("*,320"),
            RowDefinitions = new RowDefinitions("Auto")
        };
        _heroCard = new BentoHeroCard();
        _hwCard = new BentoHardwareCard();
        topBentoGrid.Children.Add(_heroCard);
        topBentoGrid.Children.Add(_hwCard);
        Grid.SetColumn(_hwCard, 1);

        _sgwUpdatesBannerText = new TextBlock
        {
            FontSize = 12,
            FontWeight = FontWeight.SemiBold,
            VerticalAlignment = VerticalAlignment.Center,
            TextWrapping = TextWrapping.Wrap
        };
        _sgwUpdatesOpenLabel = new TextBlock
        {
            Text = SpectrumLoc.T("CatalogBannerOpenUpdates"),
            FontSize = 11.5,
            FontWeight = FontWeight.Bold,
            Foreground = Brushes.White,
            VerticalAlignment = VerticalAlignment.Center
        };
        var openUpdatesBtn = new Border
        {
            Padding = new Thickness(12, 5),
            CornerRadius = new CornerRadius(8),
            Background = new SolidColorBrush(Color.Parse("#10B981")),
            Cursor = new Cursor(StandardCursorType.Hand),
            Child = _sgwUpdatesOpenLabel
        };
        openUpdatesBtn.PointerPressed += (_, _) =>
        {
            AuroraTactileFeedbackService.Instance.PlayClick();
            StormSpectrumUiState.Instance.RequestCatalogUpdates();
        };
        var bannerGrid = new Grid
        {
            ColumnDefinitions = new ColumnDefinitions("Auto,*,Auto"),
            ColumnSpacing = 10
        };
        bannerGrid.Children.Add(new AuroraVectorIcon
        {
            Kind = AuroraIconKind.UpdateRocket,
            Size = 18,
            CustomColorOverride = new SolidColorBrush(Color.Parse("#10B981")),
            VerticalAlignment = VerticalAlignment.Center
        });
        bannerGrid.Children.Add(_sgwUpdatesBannerText);
        Grid.SetColumn(_sgwUpdatesBannerText, 1);
        bannerGrid.Children.Add(openUpdatesBtn);
        Grid.SetColumn(openUpdatesBtn, 2);
        _sgwUpdatesBanner = new Border
        {
            IsVisible = false,
            Margin = new Thickness(0, 0, 0, 8),
            Padding = new Thickness(12, 8),
            CornerRadius = new CornerRadius(10),
            Background = new SolidColorBrush(Color.FromArgb(28, 16, 185, 129)),
            BorderBrush = new SolidColorBrush(Color.Parse("#10B981")),
            BorderThickness = new Thickness(1),
            Child = bannerGrid
        };

        var pinnedTopStack = new StackPanel { Spacing = 4 };
        pinnedTopStack.Children.Add(_sgwUpdatesBanner);
        pinnedTopStack.Children.Add(topBentoGrid);
        Children.Add(pinnedTopStack);
        Grid.SetRow(pinnedTopStack, 1);

        _romsWrapPanel = new WrapPanel { Orientation = Orientation.Horizontal, HorizontalAlignment = HorizontalAlignment.Left };
        _cardsScrollViewer = new ScrollViewer
        {
            Padding = new Thickness(0, 0, 18, 0),
            HorizontalScrollBarVisibility = ScrollBarVisibility.Disabled,
            VerticalScrollBarVisibility = ScrollBarVisibility.Auto,
            Content = _romsWrapPanel
        };

        _collectorTable = new CollectorTableView
        {
            IsVisible = false,
            CustomRomProvider = () => StormSpectrumUiState.Instance.GetFilteredRoms()
        };

        var contentContainer = new Grid();
        contentContainer.Children.Add(_cardsScrollViewer);
        contentContainer.Children.Add(_collectorTable);

        _quickJumpStack = new StackPanel
        {
            Orientation = Orientation.Vertical,
            HorizontalAlignment = HorizontalAlignment.Center,
            VerticalAlignment = VerticalAlignment.Center
        };
        _quickJumpRail = new Border
        {
            IsVisible = false,
            Width = 24,
            Margin = new Thickness(4, 6, 0, 10),
            Padding = new Thickness(2, 6),
            CornerRadius = new CornerRadius(12),
            BorderThickness = new Thickness(1),
            HorizontalAlignment = HorizontalAlignment.Right,
            VerticalAlignment = VerticalAlignment.Center,
            Cursor = new Cursor(StandardCursorType.Hand),
            Child = _quickJumpStack
        };
        _quickJumpRail.PointerPressed += OnQuickJumpPointerPressed;
        _quickJumpRail.PointerMoved += OnQuickJumpPointerMoved;
        _quickJumpRail.PointerReleased += OnQuickJumpPointerReleased;
        _quickJumpRail.PointerCaptureLost += (_, _) => EndRailDrag();

        _quickJumpBubbleText = new TextBlock
        {
            FontSize = 16,
            FontWeight = FontWeight.Black,
            Foreground = Brushes.White,
            HorizontalAlignment = HorizontalAlignment.Center,
            VerticalAlignment = VerticalAlignment.Center,
            TextAlignment = TextAlignment.Center
        };
        _quickJumpBubble = new Border
        {
            IsVisible = false,
            IsHitTestVisible = false,
            Width = 38,
            Height = 38,
            CornerRadius = new CornerRadius(12),
            Margin = new Thickness(0, 0, 32, 0),
            HorizontalAlignment = HorizontalAlignment.Right,
            VerticalAlignment = VerticalAlignment.Center,
            Child = _quickJumpBubbleText
        };

        var workspaceBodyGrid = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto") };
        workspaceBodyGrid.Children.Add(contentContainer);
        workspaceBodyGrid.Children.Add(_quickJumpBubble);
        workspaceBodyGrid.Children.Add(_quickJumpRail);
        Grid.SetColumn(_quickJumpRail, 1);

        Children.Add(workspaceBodyGrid);
        Grid.SetRow(workspaceBodyGrid, 2);

        PropertyChanged += (_, ch) =>
        {
            if (ch.Property == BoundsProperty && Bounds.Width > 0)
            {
                bool stacked = Bounds.Width < 800;
                if (stacked)
                {
                    topBentoGrid.ColumnDefinitions = new ColumnDefinitions("*");
                    topBentoGrid.RowDefinitions = new RowDefinitions("Auto,Auto");
                    Grid.SetColumn(_hwCard, 0);
                    Grid.SetRow(_hwCard, 1);
                    _heroCard.Margin = new Thickness(0, 0, 0, 8);
                }
                else
                {
                    topBentoGrid.ColumnDefinitions = new ColumnDefinitions("*,320");
                    topBentoGrid.RowDefinitions = new RowDefinitions("Auto");
                    Grid.SetColumn(_hwCard, 1);
                    Grid.SetRow(_hwCard, 0);
                    _heroCard.Margin = new Thickness(0, 0, 8, 8);
                }
                UpdateQuickJumpLayoutDensity();
            }
        };

        StormSpectrumUiState.Instance.NavSectionChanged += _ => Dispatcher.UIThread.Post(SyncDropdownSelections);
        StormSpectrumUiState.Instance.Library.LibraryChanged += () => Dispatcher.UIThread.Post(RefreshGrid);
        StormSpectrumUiState.Instance.FilterChanged += () => Dispatcher.UIThread.Post(() => { SyncDropdownSelections(); RefreshGrid(); });
        StormSpectrumUiState.Instance.SettingsSaved += () => Dispatcher.UIThread.Post(RefreshGrid);
        StormSpectrumUiState.Instance.EmulationStopped += () => Dispatcher.UIThread.Post(RefreshGrid);
        StormSpectrumUiState.Instance.StateChanged += () => Dispatcher.UIThread.Post(RefreshGrid);
        StormSpectrumUiState.Instance.RomUpdatesChanged += () => Dispatcher.UIThread.Post(RefreshUpdateBanner);
        StormSpectrumUiState.Instance.RomSelected += UpdateSelectionVisual;
        SpectrumLoc.LanguageChanged += _ => Dispatcher.UIThread.Post(ApplyLocalization);
        StormThemeBrushes.BindTheme(this, () =>
        {
            UpdateActionButtonBrushes();
            RefreshUpdateBanner();
            RefreshGrid();
        });

        PopulateDropdowns();
        UpdateActionButtonBrushes();
        RefreshUpdateBanner();
        RefreshGrid();
    }

    private void PopulateDropdowns()
    {
        _suppressDropdownEvents = true;
        try
        {
            _scopeDropdown.ItemsSource = ScopeOptions.Select((o, i) => new DropdownOptionItem(SpectrumLoc.T(o.LocKey), ScopeIconFiles[Math.Min(i, ScopeIconFiles.Length - 1)])).ToArray();
            _platformDropdown.ItemsSource = PlatformOptions.Select((o, i) => new DropdownOptionItem(o.FixedName ?? SpectrumLoc.T(o.LocKey!), PlatformIconFiles[Math.Min(i, PlatformIconFiles.Length - 1)])).ToArray();
            _sortDropdown.ItemsSource = SortOptions.Select(o => SpectrumLoc.T(o.LocKey)).ToArray();
            SyncDropdownSelections();
        }
        finally
        {
            _suppressDropdownEvents = false;
        }
    }

    private void SyncDropdownSelections()
    {
        _suppressDropdownEvents = true;
        try
        {
            var ui = StormSpectrumUiState.Instance;
            int sIdx = Array.FindIndex(ScopeOptions, o => o.Scope == ui.ActiveScopeFilter);
            _scopeDropdown.SelectedIndex = sIdx >= 0 ? sIdx : 0;

            int pIdx = Array.FindIndex(PlatformOptions, o => o.Filter == ui.ActiveFilter);
            _platformDropdown.SelectedIndex = pIdx >= 0 ? pIdx : 0;

            int sortIdx = Array.FindIndex(SortOptions, o => o.Sort == ui.ActiveSort);
            _sortDropdown.SelectedIndex = sortIdx >= 0 ? sortIdx : 0;
        }
        finally
        {
            _suppressDropdownEvents = false;
        }
    }

    private void ApplyLocalization()
    {
        PopulateDropdowns();
        _scanLabel.Text = SpectrumLoc.T("BtnAddFolder");
        UpdateViewToggleLabel();
        RefreshUpdateBanner();
        _heroCard.ApplyLocalization();
        _hwCard.ApplyLocalization();
        _collectorTable.ApplyLocalization();
        RefreshGrid();
    }

    private void UpdateViewToggleLabel()
    {
        bool isTable = StormSpectrumUiState.Instance.ActiveViewMode == SpectrumViewMode.CollectorTable;
        _viewToggleIcon.Kind = isTable ? AuroraIconKind.ListViewRows : AuroraIconKind.LibraryGrid;
        _viewToggleLabel.Text = SpectrumLoc.T(isTable ? "ViewModeList" : "ViewModeGrid");
    }

    private static (Border Button, AuroraVectorIcon Icon, TextBlock Label) CreateActionButton(AuroraIconKind icon, string label, Action onClick)
    {
        var btn = new Border
        {
            Height = 32,
            Padding = new Thickness(9, 4),
            CornerRadius = new CornerRadius(8),
            Background = StormThemeBrushes.RowSurface,
            BorderBrush = StormThemeBrushes.SubtleBorder,
            BorderThickness = new Thickness(1),
            Cursor = new Cursor(StandardCursorType.Hand)
        };
        var stack = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 6, VerticalAlignment = VerticalAlignment.Center };
        var ico = new AuroraVectorIcon { Kind = icon, Size = 14, VerticalAlignment = VerticalAlignment.Center };
        stack.Children.Add(ico);
        var tb = new TextBlock { Text = label, FontSize = 11.5, FontWeight = FontWeight.Medium, Foreground = StormThemeBrushes.PrimaryText, VerticalAlignment = VerticalAlignment.Center };
        stack.Children.Add(tb);
        btn.Child = stack;
        btn.PointerPressed += (_, _) =>
        {
            AuroraTactileFeedbackService.Instance.PlayClick();
            onClick();
        };
        return (btn, ico, tb);
    }

    private void RefreshUpdateBanner()
    {
        int count = StormSpectrumUiState.Instance.AvailableRomUpdates.Count;
        _sgwUpdatesBanner.IsVisible = count > 0;
        if (count > 0)
        {
            _sgwUpdatesBannerText.Foreground = StormThemeBrushes.PrimaryText;
            _sgwUpdatesBannerText.Text = string.Format(
                System.Globalization.CultureInfo.InvariantCulture,
                SpectrumLoc.T("CatalogBannerUpdatesFmt"),
                count);
            _sgwUpdatesOpenLabel.Text = SpectrumLoc.T("CatalogBannerOpenUpdates");
        }
    }

    private void UpdateActionButtonBrushes()
    {
        var theme = AuroraThemeManager.Instance.CurrentTheme;
        _filterBarCard.Background = new SolidColorBrush(Color.FromArgb(theme.IsDark ? (byte)205 : (byte)235, theme.CardColor.R, theme.CardColor.G, theme.CardColor.B));
        _filterBarCard.BorderBrush = theme.BorderBrush;

        _viewToggleBtn.Background = StormThemeBrushes.CardSurface;
        _viewToggleBtn.BorderBrush = StormThemeBrushes.StrongBorder;
        _viewToggleLabel.Foreground = StormThemeBrushes.PrimaryText;
        _scanBtn.Background = StormThemeBrushes.CardSurface;
        _scanBtn.BorderBrush = StormThemeBrushes.StrongBorder;
        _scanLabel.Foreground = StormThemeBrushes.PrimaryText;
        _quickJumpRail.Background = StormThemeBrushes.CardSurface;
        _quickJumpRail.BorderBrush = StormThemeBrushes.SubtleBorder;
        _quickJumpBubble.Background = StormThemeBrushes.Accent;
        UpdateQuickJumpHighlight();
    }

    private void UpdateSelectionVisual(SpectrumRomRecord? selected)
    {
        if (!Dispatcher.UIThread.CheckAccess())
        {
            Dispatcher.UIThread.Post(() => UpdateSelectionVisual(selected));
            return;
        }
        foreach (var child in _romsWrapPanel.Children)
        {
            if (child is BentoRomCard card)
            {
                bool isSel = selected != null && string.Equals(selected.FilePath, card.Rom.FilePath, StringComparison.OrdinalIgnoreCase);
                card.UpdateSelectedState(isSel);
            }
        }
    }

    private async Task PickAndScanFolderAsync(string? suggestedPath = null)
    {
        var top = TopLevel.GetTopLevel(this);
        if (top?.StorageProvider == null)
        {
            await StormSpectrumUiState.Instance.Library.ScanDirectoriesAsync(StormSpectrumUiState.Instance.Settings.RomDirectories);
            return;
        }

        IStorageFolder? startFolder = null;
        if (!string.IsNullOrWhiteSpace(suggestedPath) && Directory.Exists(suggestedPath))
        {
            try { startFolder = await top.StorageProvider.TryGetFolderFromPathAsync(suggestedPath); } catch { }
        }

        var folders = await top.StorageProvider.OpenFolderPickerAsync(new FolderPickerOpenOptions
        {
            Title = SpectrumLoc.T("PickRomFolderTitle"),
            AllowMultiple = false,
            SuggestedStartLocation = startFolder
        });
        string? folderPath = folders.Count > 0 ? folders[0].TryGetLocalPath() : null;
        if (!string.IsNullOrWhiteSpace(folderPath) && Directory.Exists(folderPath))
        {
            if (!StormSpectrumUiState.Instance.Settings.RomDirectories.Contains(folderPath, StringComparer.OrdinalIgnoreCase))
            {
                StormSpectrumUiState.Instance.Settings.RomDirectories.Add(folderPath);
                StormSpectrumUiState.Instance.SaveSettings();
            }
            await StormSpectrumUiState.Instance.Library.ScanDirectoriesAsync(StormSpectrumUiState.Instance.Settings.RomDirectories);
            StormSpectrumUiState.Instance.NotifyStatus(SpectrumLoc.Format("FolderAddedFmt", folderPath));
        }
    }

    private void RefreshGrid()
    {
        if (!Dispatcher.UIThread.CheckAccess())
        {
            Dispatcher.UIThread.Post(RefreshGrid);
            return;
        }
        UpdateViewToggleLabel();
        bool isTable = StormSpectrumUiState.Instance.ActiveViewMode == SpectrumViewMode.CollectorTable;
        _cardsScrollViewer.IsVisible = !isTable;
        _romsWrapPanel.IsVisible = !isTable;
        _collectorTable.IsVisible = isTable;

        if (!isTable)
        {
            _romsWrapPanel.Children.Clear();
            var cards = new List<BentoRomCard>();
            int coverSize = Math.Clamp(StormSpectrumUiState.Instance.Settings.CoverCardSize, 152, 256);
            foreach (var rom in StormSpectrumUiState.Instance.GetFilteredRoms())
            {
                var card = new BentoRomCard(rom, coverSize);
                cards.Add(card);
                _romsWrapPanel.Children.Add(card);
            }
            if (cards.Count == 0)
            {
                var emptyBox = new Border
                {
                    Margin = new Thickness(0, 24, 0, 0),
                    Padding = new Thickness(24),
                    CornerRadius = new CornerRadius(14),
                    Background = StormThemeBrushes.GlassPanel,
                    BorderBrush = StormThemeBrushes.SubtleBorder,
                    BorderThickness = new Thickness(1)
                };
                var es = new StackPanel { Spacing = 10, HorizontalAlignment = HorizontalAlignment.Center };
                var addBtn = CreateActionButton(AuroraIconKind.FolderVault, SpectrumLoc.T("BtnAddFolder"), async () => await PickAndScanFolderAsync());
                es.Children.Add(addBtn.Button);
                var drvWrap = new WrapPanel { Orientation = Orientation.Horizontal, HorizontalAlignment = HorizontalAlignment.Center };
                foreach (var drv in DriveInfo.GetDrives().Where(d => d.IsReady && (d.DriveType == DriveType.Fixed || d.DriveType == DriveType.Removable)).Take(5))
                {
                    string rootPath = drv.RootDirectory.FullName;
                    var db = CreateActionButton(AuroraIconKind.ImportBox, $"{SpectrumLoc.T("EmptyQuickScanVolumes")}: {drv.Name}", async () => await PickAndScanFolderAsync(rootPath));
                    db.Button.Margin = new Thickness(4);
                    drvWrap.Children.Add(db.Button);
                }
                es.Children.Add(drvWrap);
                emptyBox.Child = es;
                _romsWrapPanel.Children.Add(emptyBox);
            }
            RebuildQuickJumpRail(cards);
        }
        else
        {
            _quickJumpRail.IsVisible = false;
            _quickJumpBubble.IsVisible = false;
            _collectorTable.RefreshRows();
        }
    }

    private void RebuildQuickJumpRail(List<BentoRomCard> cards)
    {
        _quickJumpStack.Children.Clear();
        _quickJumpItems.Clear();
        _activeRailIndex = -1;

        if (cards.Count < 2)
        {
            _quickJumpRail.IsVisible = false;
            return;
        }

        var bucketFirstCard = new Dictionary<string, BentoRomCard>(StringComparer.Ordinal);
        foreach (var card in cards)
        {
            string bucket = ResolveJumpBucket(card.Rom.GetDisplayTitle());
            if (!bucketFirstCard.ContainsKey(bucket)) bucketFirstCard[bucket] = card;
        }

        var orderedBuckets = bucketFirstCard.Keys.OrderBy(GetBucketSortRank).ToList();
        if (orderedBuckets.Count <= 1)
        {
            _quickJumpRail.IsVisible = false;
            return;
        }

        foreach (string bucket in orderedBuckets)
        {
            var tb = new TextBlock
            {
                Text = bucket,
                FontSize = 9.5,
                FontWeight = FontWeight.Bold,
                Foreground = StormThemeBrushes.SecondaryText,
                HorizontalAlignment = HorizontalAlignment.Center,
                VerticalAlignment = VerticalAlignment.Center,
                TextAlignment = TextAlignment.Center
            };
            var itemBorder = new Border
            {
                Width = 18,
                Height = 14,
                CornerRadius = new CornerRadius(5),
                Background = Brushes.Transparent,
                Child = tb
            };
            _quickJumpStack.Children.Add(itemBorder);
            _quickJumpItems.Add((bucket, bucketFirstCard[bucket], itemBorder, tb));
        }

        _quickJumpRail.IsVisible = true;
        UpdateQuickJumpLayoutDensity();
        UpdateQuickJumpHighlight();
    }

    private void UpdateQuickJumpLayoutDensity()
    {
        if (_quickJumpItems.Count == 0) return;
        double availH = Math.Max(180, Bounds.Height > 0 ? Bounds.Height - 90 : 520);
        double itemH = Math.Clamp((availH - 12) / _quickJumpItems.Count, 9.0, 15.0);
        double fontSize = itemH >= 13.0 ? 9.5 : (itemH >= 11.0 ? 8.5 : 7.5);
        foreach (var item in _quickJumpItems)
        {
            item.ItemBorder.Height = itemH;
            item.ItemLabel.FontSize = fontSize;
        }
    }

    private void OnQuickJumpPointerPressed(object? sender, PointerPressedEventArgs e)
    {
        if (_quickJumpItems.Count == 0) return;
        var pt = e.GetCurrentPoint(_quickJumpStack);
        if (!pt.Properties.IsLeftButtonPressed) return;
        _isDraggingRail = true;
        e.Pointer.Capture(_quickJumpRail);
        e.Handled = true;
        AuroraTactileFeedbackService.Instance.PlayClick();
        JumpToRailPoint(pt.Position);
    }

    private void OnQuickJumpPointerMoved(object? sender, PointerEventArgs e)
    {
        if (!_isDraggingRail || _quickJumpItems.Count == 0) return;
        JumpToRailPoint(e.GetPosition(_quickJumpStack));
    }

    private void OnQuickJumpPointerReleased(object? sender, PointerReleasedEventArgs e)
    {
        if (_isDraggingRail)
        {
            e.Pointer.Capture(null);
            EndRailDrag();
        }
    }

    private void EndRailDrag()
    {
        _isDraggingRail = false;
        _quickJumpBubble.IsVisible = false;
    }

    private void JumpToRailPoint(Point posInStack)
    {
        if (_quickJumpItems.Count == 0 || _quickJumpStack.Bounds.Height <= 0) return;
        double ratio = Math.Clamp(posInStack.Y / _quickJumpStack.Bounds.Height, 0.0, 0.9999);
        int idx = Math.Clamp((int)(ratio * _quickJumpItems.Count), 0, _quickJumpItems.Count - 1);
        var chosen = _quickJumpItems[idx];

        _activeRailIndex = idx;
        UpdateQuickJumpHighlight();

        _quickJumpBubbleText.Text = chosen.Bucket;
        _quickJumpBubble.Background = StormThemeBrushes.Accent;
        _quickJumpBubble.IsVisible = true;

        var rel = chosen.FirstCard.TranslatePoint(new Point(0, 0), _romsWrapPanel);
        if (rel.HasValue)
        {
            double maxOffset = Math.Max(0, _cardsScrollViewer.Extent.Height - _cardsScrollViewer.Viewport.Height);
            double targetY = Math.Clamp(rel.Value.Y - 8.0, 0.0, maxOffset);
            AnimateScrollToY(targetY);
        }
    }

    private void UpdateQuickJumpHighlight()
    {
        var accent = StormThemeBrushes.AccentPrimaryColor;
        var activeBg = new SolidColorBrush(Color.FromArgb(65, accent.R, accent.G, accent.B));
        for (int i = 0; i < _quickJumpItems.Count; i++)
        {
            bool active = i == _activeRailIndex;
            _quickJumpItems[i].ItemBorder.Background = active ? activeBg : Brushes.Transparent;
            _quickJumpItems[i].ItemLabel.Foreground = active ? StormThemeBrushes.Accent : StormThemeBrushes.SecondaryText;
        }
    }

    private void AnimateScrollToY(double targetY)
    {
        _scrollStartY = _cardsScrollViewer.Offset.Y;
        _scrollTargetY = targetY;
        if (Math.Abs(_scrollTargetY - _scrollStartY) < 1.5)
        {
            _cardsScrollViewer.Offset = new Vector(_cardsScrollViewer.Offset.X, _scrollTargetY);
            return;
        }

        _scrollStartTick = Environment.TickCount64;
        if (_smoothScrollTimer == null)
        {
            _smoothScrollTimer = new DispatcherTimer { Interval = TimeSpan.FromMilliseconds(16) };
            _smoothScrollTimer.Tick += (_, _) =>
            {
                double elapsedMs = Environment.TickCount64 - _scrollStartTick;
                double t = Math.Clamp(elapsedMs / 180.0, 0.0, 1.0);
                double eased = 1.0 - Math.Pow(1.0 - t, 3.0);
                _cardsScrollViewer.Offset = new Vector(_cardsScrollViewer.Offset.X, _scrollStartY + (_scrollTargetY - _scrollStartY) * eased);
                if (t >= 1.0) _smoothScrollTimer?.Stop();
            };
        }
        _smoothScrollTimer.Start();
    }

    private static string ResolveJumpBucket(string? rawTitle)
    {
        if (string.IsNullOrWhiteSpace(rawTitle)) return "#";
        foreach (char rawChar in rawTitle.TrimStart())
        {
            char ch = char.ToUpperInvariant(rawChar);
            if (ch == 'Ё') ch = 'Е';
            if (ch is >= '0' and <= '9') return ch.ToString();
            if (ch is >= 'A' and <= 'Z') return ch.ToString();
            if (ch is >= 'А' and <= 'Я') return ch.ToString();
            return "#";
        }
        return "#";
    }

    private static int GetBucketSortRank(string bucket)
    {
        if (string.IsNullOrEmpty(bucket) || bucket == "#") return 0;
        char c = bucket[0];
        if (c is >= '0' and <= '9') return 100 + (c - '0');
        if (c is >= 'A' and <= 'Z') return 200 + (c - 'A');
        if (c is >= 'А' and <= 'Я') return 300 + (c - 'А');
        return 400 + c;
    }
}
