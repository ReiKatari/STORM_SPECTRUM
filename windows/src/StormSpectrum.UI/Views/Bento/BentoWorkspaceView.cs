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
using StormSpectrum.Core.Library;
using StormSpectrum.Core.Localization;
using StormSpectrum.Core.Models;
using StormSpectrum.Core.Native;
using StormSpectrum.Core.Systems;
using StormSpectrum.UI.Common;

namespace StormSpectrum.UI.Views.Bento;

public class BentoWorkspaceView : Grid
{
    private readonly WrapPanel _chipsPanel;
    private readonly WrapPanel _sortChipsPanel;
    private readonly WrapPanel _modChipsPanel;
    private readonly WrapPanel _romsWrapPanel;
    private readonly ScrollViewer _cardsScrollViewer;
    private readonly CollectorTableView _collectorTable;
    private readonly BentoHeroCard _heroCard;
    private readonly BentoHardwareCard _hwCard;
    private readonly Border _viewToggleBtn;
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
    private readonly List<(SpectrumPlatformFilter Filter, StormSpectrumSystem? Sys, Color Accent, Border Chip, TextBlock Label)> _chips = [];
    private readonly List<(SpectrumSortMode Sort, string LocKey, string Fallback, Border Chip, TextBlock Label)> _sortChips = [];
    private readonly List<(string ModFilter, Border Chip, TextBlock Label)> _modChips = [];
    private SpectrumPlatformFilter _activeWorkspaceFilter = SpectrumPlatformFilter.All;
    private string _lastModChipsKey = string.Empty;
    private DispatcherTimer? _smoothScrollTimer;
    private double _scrollStartY;
    private double _scrollTargetY;
    private long _scrollStartTick;
    private bool _isDraggingRail;
    private int _activeRailIndex = -1;

    public BentoWorkspaceView()
    {
        Margin = new Thickness(16, 0, 16, 0);
        RowDefinitions = new RowDefinitions("Auto,Auto,Auto,Auto,*");

        var controlsBar = new Grid
        {
            Margin = new Thickness(0, 8, 0, 4),
            ColumnDefinitions = new ColumnDefinitions("*,Auto")
        };

        _chipsPanel = new WrapPanel { Orientation = Orientation.Horizontal, VerticalAlignment = VerticalAlignment.Center };
        AddChip(SpectrumPlatformFilter.All, null, "🎮", SpectrumLoc.T("FilterAll"), Color.Parse("#38BDF8"));
        foreach (var meta in SpectrumSystems.All)
        {
            var pf = MapSystemToFilter(meta.System);
            AddChip(pf, meta.System, GetSystemEmoji(meta.System), GetSystemChipName(meta), Color.Parse(meta.DefaultPaletteHex));
        }
        AddChip(SpectrumPlatformFilter.Favorites, null, "⭐", SpectrumLoc.T("FilterFavorites"), Color.Parse("#EF4444"));
        controlsBar.Children.Add(_chipsPanel);

        var rightStack = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 8, VerticalAlignment = VerticalAlignment.Center };
        (_viewToggleBtn, _viewToggleLabel) = CreateActionButton(AuroraIconKind.LibraryGrid, SpectrumLoc.T("ViewToggleLabel"), () =>
        {
            var next = StormSpectrumUiState.Instance.ActiveViewMode == SpectrumViewMode.BentoCards
                ? SpectrumViewMode.CollectorTable
                : SpectrumViewMode.BentoCards;
            StormSpectrumUiState.Instance.SetViewMode(next);
        });
        (_scanBtn, _scanLabel) = CreateActionButton(AuroraIconKind.FolderVault, SpectrumLoc.T("BtnAddFolder"), async () => await PickAndScanFolderAsync());
        rightStack.Children.Add(_viewToggleBtn);
        rightStack.Children.Add(_scanBtn);
        controlsBar.Children.Add(rightStack);
        Grid.SetColumn(rightStack, 1);

        Children.Add(controlsBar);
        Grid.SetRow(controlsBar, 0);

        _sortChipsPanel = new WrapPanel
        {
            Orientation = Orientation.Horizontal,
            VerticalAlignment = VerticalAlignment.Center,
            Margin = new Thickness(0, 0, 0, 4)
        };
        AddSortChip(SpectrumSortMode.Title, "🔤", "SortTitle", "Title");
        AddSortChip(SpectrumSortMode.RecentlyPlayed, "🕒", "SortRecent", "Recent");
        AddSortChip(SpectrumSortMode.MostPlayed, "🔥", "SortMostPlayed", "Most Played");
        AddSortChip(SpectrumSortMode.FileSize, "💾", "SortSize", "Size");
        AddSortChip(SpectrumSortMode.System, "🖥️", "SortSystem", "System");
        Children.Add(_sortChipsPanel);
        Grid.SetRow(_sortChipsPanel, 1);

        _modChipsPanel = new WrapPanel
        {
            Orientation = Orientation.Horizontal,
            VerticalAlignment = VerticalAlignment.Center,
            Margin = new Thickness(0, 0, 0, 4),
            IsVisible = false
        };
        Children.Add(_modChipsPanel);
        Grid.SetRow(_modChipsPanel, 2);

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
        Grid.SetRow(pinnedTopStack, 3);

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
        Grid.SetRow(workspaceBodyGrid, 4);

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

        StormSpectrumUiState.Instance.NavSectionChanged += sec =>
        {
            if (sec == NavSectionKind.Favorites) _activeWorkspaceFilter = SpectrumPlatformFilter.Favorites;
            else if (_activeWorkspaceFilter == SpectrumPlatformFilter.Favorites && sec is NavSectionKind.Library or NavSectionKind.Recent)
                _activeWorkspaceFilter = SpectrumPlatformFilter.All;
        };
        StormSpectrumUiState.Instance.Library.LibraryChanged += () => Dispatcher.UIThread.Post(RefreshGrid);
        StormSpectrumUiState.Instance.FilterChanged += RefreshGrid;
        StormSpectrumUiState.Instance.SettingsSaved += RefreshGrid;
        StormSpectrumUiState.Instance.EmulationStopped += RefreshGrid;
        StormSpectrumUiState.Instance.StateChanged += RefreshGrid;
        StormSpectrumUiState.Instance.RomUpdatesChanged += () => Dispatcher.UIThread.Post(RefreshUpdateBanner);
        StormSpectrumUiState.Instance.RomSelected += UpdateSelectionVisual;
        SpectrumLoc.LanguageChanged += _ => Dispatcher.UIThread.Post(ApplyLocalization);
        StormThemeBrushes.BindTheme(this, () =>
        {
            UpdateChipStyles();
            UpdateActionButtonBrushes();
            RefreshUpdateBanner();
            RefreshGrid();
        });

        UpdateChipStyles();
        UpdateActionButtonBrushes();
        RefreshUpdateBanner();
        RefreshGrid();
    }

    private static SpectrumPlatformFilter MapSystemToFilter(StormSpectrumSystem sys) => sys switch
    {
        StormSpectrumSystem.ZxSpectrum => SpectrumPlatformFilter.ZxSpectrum,
        StormSpectrumSystem.ZxSpectrumNext => SpectrumPlatformFilter.ZxSpectrumNext,
        StormSpectrumSystem.Pentagon => SpectrumPlatformFilter.Pentagon,
        StormSpectrumSystem.Scorpion => SpectrumPlatformFilter.Scorpion,
        StormSpectrumSystem.AtmTurbo => SpectrumPlatformFilter.AtmTurbo,
        StormSpectrumSystem.Zx80 => SpectrumPlatformFilter.Zx80,
        StormSpectrumSystem.Zx81 => SpectrumPlatformFilter.Zx81,
        StormSpectrumSystem.SinclairQl => SpectrumPlatformFilter.SinclairQl,
        StormSpectrumSystem.SamCoupe => SpectrumPlatformFilter.SamCoupe,
        StormSpectrumSystem.JupiterAce => SpectrumPlatformFilter.JupiterAce,
        _ => SpectrumPlatformFilter.All
    };

    private static string LocOrFallback(string key, string fallback)
    {
        string t = SpectrumLoc.T(key);
        return string.Equals(t, key, StringComparison.Ordinal) ? fallback : t;
    }

    private static string GetSystemEmoji(StormSpectrumSystem sys) => sys switch
    {
        StormSpectrumSystem.ZxSpectrum => "🌈",
        StormSpectrumSystem.ZxSpectrumNext => "⚡",
        StormSpectrumSystem.Pentagon => "🛡️",
        StormSpectrumSystem.Scorpion => "🦂",
        StormSpectrumSystem.AtmTurbo => "🚀",
        StormSpectrumSystem.Zx80 => "⬜",
        StormSpectrumSystem.Zx81 => "⬛",
        StormSpectrumSystem.SinclairQl => "💼",
        StormSpectrumSystem.SamCoupe => "🎨",
        StormSpectrumSystem.JupiterAce => "🪐",
        _ => "🕹️"
    };

    private static string GetSystemChipName(SpectrumSystemMetadata meta) => meta.System switch
    {
        StormSpectrumSystem.ZxSpectrum => "ZX Spectrum",
        StormSpectrumSystem.ZxSpectrumNext => "ZX Spectrum Next",
        StormSpectrumSystem.Zx80 => "ZX80",
        StormSpectrumSystem.Zx81 => "ZX81",
        StormSpectrumSystem.SamCoupe => "SAM Coupe",
        _ => meta.DisplayName
    };

    private void ApplyLocalization()
    {
        foreach (var item in _chips)
        {
            item.Label.Text = item.Filter switch
            {
                SpectrumPlatformFilter.All => SpectrumLoc.T("FilterAll"),
                SpectrumPlatformFilter.Favorites => SpectrumLoc.T("FilterFavorites"),
                _ => item.Label.Text
            };
        }
        foreach (var item in _sortChips)
        {
            item.Label.Text = LocOrFallback(item.LocKey, item.Fallback);
        }
        _scanLabel.Text = SpectrumLoc.T("BtnAddFolder");
        _viewToggleLabel.Text = SpectrumLoc.T("ViewToggleLabel");
        RefreshUpdateBanner();
        _heroCard.ApplyLocalization();
        _hwCard.ApplyLocalization();
        _collectorTable.ApplyLocalization();
        RefreshGrid();
    }

    private void AddChip(SpectrumPlatformFilter filter, StormSpectrumSystem? sys, string emoji, string label, Color accent)
    {
        var chip = new Border
        {
            Height = 32,
            Padding = new Thickness(10, 4),
            Margin = new Thickness(0, 0, 8, 6),
            CornerRadius = new CornerRadius(16),
            BorderThickness = new Thickness(1),
            Cursor = new Cursor(StandardCursorType.Hand)
        };
        var stack = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 6, VerticalAlignment = VerticalAlignment.Center };
        stack.Children.Add(new TextBlock { Text = emoji, FontSize = 12.5, VerticalAlignment = VerticalAlignment.Center });
        var tb = new TextBlock { Text = label, FontSize = 11.5, FontWeight = FontWeight.Medium, VerticalAlignment = VerticalAlignment.Center };
        stack.Children.Add(tb);
        chip.Child = stack;

        chip.PointerPressed += (_, _) =>
        {
            AuroraTactileFeedbackService.Instance.PlayClick();
            _activeWorkspaceFilter = filter;
            StormSpectrumUiState.Instance.SetFilter(filter);
            UpdateChipStyles();
        };

        _chipsPanel.Children.Add(chip);
        _chips.Add((filter, sys, accent, chip, tb));
    }

    private void AddSortChip(SpectrumSortMode sortMode, string emoji, string locKey, string fallback)
    {
        var chip = new Border
        {
            Height = 28,
            Padding = new Thickness(10, 3),
            Margin = new Thickness(0, 0, 8, 4),
            CornerRadius = new CornerRadius(14),
            BorderThickness = new Thickness(1),
            Cursor = new Cursor(StandardCursorType.Hand)
        };
        var stack = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 5, VerticalAlignment = VerticalAlignment.Center };
        stack.Children.Add(new TextBlock { Text = emoji, FontSize = 11.5, VerticalAlignment = VerticalAlignment.Center });
        var tb = new TextBlock
        {
            Text = LocOrFallback(locKey, fallback),
            FontSize = 11,
            FontWeight = FontWeight.SemiBold,
            VerticalAlignment = VerticalAlignment.Center
        };
        stack.Children.Add(tb);
        chip.Child = stack;

        chip.PointerPressed += (_, _) =>
        {
            AuroraTactileFeedbackService.Instance.PlayClick();
            StormSpectrumUiState.Instance.SetSort(sortMode);
            UpdateChipStyles();
        };

        _sortChipsPanel.Children.Add(chip);
        _sortChips.Add((sortMode, locKey, fallback, chip, tb));
    }

    private void UpdateChipStyles()
    {
        string? activeMod = StormSpectrumUiState.Instance.ActiveModFilter;
        if (StormSpectrumUiState.Instance.ActiveFilter == SpectrumPlatformFilter.Favorites && _activeWorkspaceFilter != SpectrumPlatformFilter.Favorites)
        {
            _activeWorkspaceFilter = SpectrumPlatformFilter.Favorites;
        }
        bool isDark = StormThemeBrushes.IsDark;
        var allRoms = StormSpectrumUiState.Instance.Library.AllRoms;
        var activeSort = StormSpectrumUiState.Instance.ActiveSort;
        var themeAccent = StormThemeBrushes.AccentPrimaryColor;

        foreach (var item in _chips)
        {
            if (item.Sys.HasValue)
            {
                item.Chip.IsVisible = item.Sys.Value == StormSpectrumSystem.ZxSpectrum ||
                                     allRoms.Any(r => r.System == item.Sys.Value);
            }
            bool sel = item.Filter == _activeWorkspaceFilter && (item.Filter != SpectrumPlatformFilter.All || string.IsNullOrEmpty(activeMod));
            item.Chip.Background = sel
                ? new SolidColorBrush(Color.FromArgb(isDark ? (byte)80 : (byte)42, item.Accent.R, item.Accent.G, item.Accent.B))
                : StormThemeBrushes.CardSurface;
            item.Chip.BorderBrush = sel ? new SolidColorBrush(item.Accent) : StormThemeBrushes.SubtleBorder;
            item.Label.Foreground = sel ? StormThemeBrushes.PrimaryText : StormThemeBrushes.BodyText;
        }

        foreach (var item in _sortChips)
        {
            bool sel = item.Sort == activeSort;
            item.Chip.Background = sel
                ? new SolidColorBrush(Color.FromArgb(isDark ? (byte)75 : (byte)38, themeAccent.R, themeAccent.G, themeAccent.B))
                : StormThemeBrushes.CardSurface;
            item.Chip.BorderBrush = sel ? new SolidColorBrush(themeAccent) : StormThemeBrushes.SubtleBorder;
            item.Label.Foreground = sel ? StormThemeBrushes.PrimaryText : StormThemeBrushes.SecondaryText;
        }

        foreach (var item in _modChips)
        {
            bool sel = string.Equals(item.ModFilter, activeMod, StringComparison.OrdinalIgnoreCase);
            bool isRus = item.ModFilter == RomModTagExtractor.AnyModSentinel || RomModTagExtractor.IsRussianModTag(item.ModFilter);
            Color modAccent = isRus ? Color.Parse("#10B981") : Color.Parse("#F59E0B");
            item.Label.Foreground = sel ? StormThemeBrushes.PrimaryText : StormThemeBrushes.BodyText;
            item.Chip.Background = sel
                ? new SolidColorBrush(Color.FromArgb(isDark ? (byte)80 : (byte)42, modAccent.R, modAccent.G, modAccent.B))
                : StormThemeBrushes.CardSurface;
            item.Chip.BorderBrush = sel
                ? new SolidColorBrush(modAccent)
                : new SolidColorBrush(Color.FromArgb(100, modAccent.R, modAccent.G, modAccent.B));
        }
    }

    private void RebuildModChipsIfNeeded()
    {
        var (totalModCount, options) = StormSpectrumUiState.Instance.GetAvailableModOptions();
        string key = $"{SpectrumLoc.CurrentLanguage}|{totalModCount}|{string.Join(",", options.Select(o => $"{o.Tag}:{o.Count}"))}";
        if (key == _lastModChipsKey) return;
        _lastModChipsKey = key;

        _modChipsPanel.Children.Clear();
        _modChips.Clear();

        if (options.Count == 0)
        {
            _modChipsPanel.IsVisible = false;
            return;
        }

        _modChipsPanel.IsVisible = true;
        AddModChip(RomModTagExtractor.AnyModSentinel, $"🧩 {SpectrumLoc.T("ModFilterAll")} ({totalModCount})");
        foreach (var (tag, count) in options)
        {
            string emoji = RomModTagExtractor.IsRussianModTag(tag) ? "🇷🇺" : "🛠️";
            AddModChip(tag, $"{emoji} {tag} ({count})");
        }
    }

    private void AddModChip(string modFilter, string label)
    {
        var chip = new Border
        {
            Height = 28,
            Padding = new Thickness(10, 3),
            Margin = new Thickness(0, 0, 8, 4),
            CornerRadius = new CornerRadius(14),
            Background = StormThemeBrushes.RowSurface,
            BorderBrush = StormThemeBrushes.SubtleBorder,
            BorderThickness = new Thickness(1),
            Cursor = new Cursor(StandardCursorType.Hand)
        };
        var tb = new TextBlock
        {
            Text = label,
            FontSize = 11,
            FontWeight = FontWeight.SemiBold,
            Foreground = StormThemeBrushes.BodyText,
            VerticalAlignment = VerticalAlignment.Center
        };
        chip.Child = tb;

        chip.PointerPressed += (_, _) =>
        {
            AuroraTactileFeedbackService.Instance.PlayClick();
            StormSpectrumUiState.Instance.SetModFilter(modFilter);
            UpdateChipStyles();
        };

        _modChipsPanel.Children.Add(chip);
        _modChips.Add((modFilter, chip, tb));
    }

    private static (Border Button, TextBlock Label) CreateActionButton(AuroraIconKind icon, string label, Action onClick)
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
        var stack = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 6, VerticalAlignment = VerticalAlignment.Center };
        stack.Children.Add(new AuroraVectorIcon { Kind = icon, Size = 14, VerticalAlignment = VerticalAlignment.Center });
        var tb = new TextBlock { Text = label, FontSize = 11.5, FontWeight = FontWeight.Medium, Foreground = StormThemeBrushes.PrimaryText, VerticalAlignment = VerticalAlignment.Center };
        stack.Children.Add(tb);
        btn.Child = stack;
        btn.PointerPressed += (_, _) =>
        {
            AuroraTactileFeedbackService.Instance.PlayClick();
            onClick();
        };
        return (btn, tb);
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

    private async Task PickAndScanFolderAsync()
    {
        var top = TopLevel.GetTopLevel(this);
        if (top?.StorageProvider == null)
        {
            await StormSpectrumUiState.Instance.Library.ScanDirectoriesAsync(StormSpectrumUiState.Instance.Settings.RomDirectories);
            return;
        }

        var folders = await top.StorageProvider.OpenFolderPickerAsync(new FolderPickerOpenOptions
        {
            Title = SpectrumLoc.T("PickRomFolderTitle"),
            AllowMultiple = false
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
        RebuildModChipsIfNeeded();
        UpdateChipStyles();
        bool isTable = StormSpectrumUiState.Instance.ActiveViewMode == SpectrumViewMode.CollectorTable;
        _viewToggleLabel.Text = SpectrumLoc.T("ViewToggleLabel");
        _cardsScrollViewer.IsVisible = !isTable;
        _romsWrapPanel.IsVisible = !isTable;
        _collectorTable.IsVisible = isTable;

        if (!isTable)
        {
            _romsWrapPanel.Children.Clear();
            var cards = new List<BentoRomCard>();
            foreach (var rom in StormSpectrumUiState.Instance.GetFilteredRoms())
            {
                var card = new BentoRomCard(rom);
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
                var (_, _) = (0, 0);
                var addBtn = CreateActionButton(AuroraIconKind.FolderVault, SpectrumLoc.T("BtnAddFolder"), async () => await PickAndScanFolderAsync());
                es.Children.Add(addBtn.Button);
                var drvWrap = new WrapPanel { Orientation = Orientation.Horizontal, HorizontalAlignment = HorizontalAlignment.Center };
                foreach (var drv in DriveInfo.GetDrives().Where(d => d.IsReady && (d.DriveType == DriveType.Fixed || d.DriveType == DriveType.Removable)).Take(5))
                {
                    string rootPath = drv.RootDirectory.FullName;
                    var db = CreateActionButton(AuroraIconKind.ImportBox, $"{SpectrumLoc.T("EmptyQuickScanVolumes")}: {drv.Name}", async () =>
                    {
                        var settings = StormSpectrumUiState.Instance.Settings;
                        if (!settings.RomDirectories.Contains(rootPath, StringComparer.OrdinalIgnoreCase))
                        {
                            settings.RomDirectories.Add(rootPath);
                            StormSpectrumUiState.Instance.SaveSettings();
                        }
                        await StormSpectrumUiState.Instance.Library.ScanDirectoriesAsync(settings.RomDirectories);
                    });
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
