// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using System.Diagnostics;
using Avalonia;
using Avalonia.Controls;
using Avalonia.Input;
using Avalonia.Layout;
using Avalonia.Media;
using Storm.AuroraFluid.Kit.Controls;
using Storm.AuroraFluid.Kit.Icons;
using Storm.AuroraFluid.Kit.Services;
using StormSpectrum.Core.Library;
using StormSpectrum.Core.Localization;
using StormSpectrum.Core.Models;
using StormSpectrum.Core.Native;
using StormSpectrum.Core.Subsystems;
using StormSpectrum.Core.Systems;
using StormSpectrum.UI.Common;

namespace StormSpectrum.UI.Views.Bento;

/// <summary>
/// Configurable 152..256px game cover card:
/// - CornerRadius=12 card / CornerRadius=8 cover
/// - Top & bottom dark scrims over cover artwork
/// - 4-corner non-overlapping badges (top-left platform, top-right star, bottom-left mod/update, bottom-right region/format)
/// - 2-line bold title with ZERO platform subtitle under cards.
/// </summary>
public class BentoRomCard : AuroraGlassCard
{
    private readonly SpectrumRomRecord _rom;
    private readonly Border _coverFrame;
    private readonly Image _coverImage;
    private readonly Border _fallbackArt;
    private readonly TextBlock _placeholderTitle;
    private readonly TextBlock _titleText;
    private readonly Border _starButton;
    private readonly AuroraVectorIcon _starIcon;
    private readonly Border _selectionBorder;
    private readonly Border _platPill;
    private readonly StackPanel _bottomLeftStack;
    private readonly WrapPanel _bottomRightStack;
    private readonly Border _updatePill;
    private readonly TextBlock _updatePillText;
    private bool _cloudCoverRequested;

    public SpectrumRomRecord Rom => _rom;

    public BentoRomCard(SpectrumRomRecord rom, int? coverSizeOverride = null)
    {
        _rom = rom;
        int coverSize = Math.Clamp(coverSizeOverride ?? StormSpectrumUiState.Instance.Settings.CoverCardSize, 152, 256);
        int coverHeight = (int)Math.Round(coverSize * 0.92);

        Width = coverSize + 16;
        Height = coverHeight + 58;
        Margin = new Thickness(6);
        Padding = new Thickness(0);
        CornerRadius = new CornerRadius(12);
        SpotlightEnabled = true;
        Cursor = new Cursor(StandardCursorType.Hand);

        var rootGrid = new Grid
        {
            RowDefinitions = new RowDefinitions($"{coverHeight + 8},*")
        };

        Color platColor = GetPlatformBadgeColor(rom.System);
        _coverFrame = new Border
        {
            Width = coverSize,
            Height = coverHeight,
            CornerRadius = new CornerRadius(8),
            Margin = new Thickness(8, 8, 8, 0),
            HorizontalAlignment = HorizontalAlignment.Center,
            VerticalAlignment = VerticalAlignment.Top,
            ClipToBounds = true,
            BorderBrush = new SolidColorBrush(Color.FromArgb(125, platColor.R, platColor.G, platColor.B)),
            BorderThickness = new Thickness(1)
        };

        var artLayer = new Grid();

        var placeholder = BuildProceduralBoxPlaceholder(rom, platColor, coverSize, out _placeholderTitle);
        _fallbackArt = new Border
        {
            HorizontalAlignment = HorizontalAlignment.Stretch,
            VerticalAlignment = VerticalAlignment.Stretch,
            Child = placeholder
        };
        artLayer.Children.Add(_fallbackArt);

        _coverImage = new Image
        {
            Stretch = Stretch.UniformToFill,
            HorizontalAlignment = HorizontalAlignment.Stretch,
            VerticalAlignment = VerticalAlignment.Stretch
        };
        LoadCoverIfPresent();
        artLayer.Children.Add(_coverImage);

        // Top dark scrim for top-left platform badge & top-right star legibility
        var topScrim = new Border
        {
            Height = 40,
            VerticalAlignment = VerticalAlignment.Top,
            IsHitTestVisible = false,
            Background = new LinearGradientBrush
            {
                StartPoint = new RelativePoint(0, 0, RelativeUnit.Relative),
                EndPoint = new RelativePoint(0, 1, RelativeUnit.Relative),
                GradientStops =
                {
                    new GradientStop(Color.FromArgb(165, 6, 9, 18), 0.0),
                    new GradientStop(Color.FromArgb(0, 6, 9, 18), 1.0)
                }
            }
        };
        artLayer.Children.Add(topScrim);

        // Bottom dark scrim for bottom-left & bottom-right badge legibility
        var bottomScrim = new Border
        {
            Height = 42,
            VerticalAlignment = VerticalAlignment.Bottom,
            IsHitTestVisible = false,
            Background = new LinearGradientBrush
            {
                StartPoint = new RelativePoint(0, 0, RelativeUnit.Relative),
                EndPoint = new RelativePoint(0, 1, RelativeUnit.Relative),
                GradientStops =
                {
                    new GradientStop(Color.FromArgb(0, 6, 9, 18), 0.0),
                    new GradientStop(Color.FromArgb(180, 6, 9, 18), 1.0)
                }
            }
        };
        artLayer.Children.Add(bottomScrim);

        // Corner 1 (Top-Left): Platform badge
        _platPill = CreateTagBadge(SpectrumSystems.Get(rom.System).ShortCode, platColor, isSolid: true);
        _platPill.HorizontalAlignment = HorizontalAlignment.Left;
        _platPill.VerticalAlignment = VerticalAlignment.Top;
        _platPill.Margin = new Thickness(7, 7, 0, 0);
        _platPill.IsVisible = false;
        artLayer.Children.Add(_platPill);

        // Corner 2 (Top-Right): Favorite Star button
        _starIcon = new AuroraVectorIcon
        {
            Kind = AuroraIconKind.StarFavorite,
            Size = 13,
            HorizontalAlignment = HorizontalAlignment.Center,
            VerticalAlignment = VerticalAlignment.Center
        };
        _starButton = new Border
        {
            Width = 26,
            Height = 26,
            CornerRadius = new CornerRadius(7),
            BorderThickness = new Thickness(1),
            HorizontalAlignment = HorizontalAlignment.Right,
            VerticalAlignment = VerticalAlignment.Top,
            Margin = new Thickness(0, 7, 7, 0),
            Child = _starIcon
        };
        _starButton.PointerPressed += (_, e) =>
        {
            e.Handled = true;
            StormSpectrumUiState.Instance.ToggleFavorite(_rom);
            UpdateFavoriteVisual();
        };
        artLayer.Children.Add(_starButton);

        // Corner 3 (Bottom-Left): Translation / Mod badge + SGW Update pill
        _bottomLeftStack = new StackPanel
        {
            Orientation = Orientation.Vertical,
            Spacing = 3,
            HorizontalAlignment = HorizontalAlignment.Left,
            VerticalAlignment = VerticalAlignment.Bottom,
            Margin = new Thickness(7, 0, 0, 7)
        };

        _updatePillText = new TextBlock
        {
            Text = SpectrumLoc.T("BadgeUpdatePrefix"),
            FontSize = 8.5,
            FontWeight = FontWeight.Bold,
            Foreground = Brushes.White
        };
        _updatePill = new Border
        {
            IsVisible = false,
            Background = new SolidColorBrush(Color.FromArgb(235, 16, 185, 129)),
            BorderBrush = new SolidColorBrush(Color.Parse("#10B981")),
            BorderThickness = new Thickness(1),
            CornerRadius = new CornerRadius(5),
            Padding = new Thickness(5, 1),
            HorizontalAlignment = HorizontalAlignment.Left,
            Child = _updatePillText
        };
        _bottomLeftStack.Children.Add(_updatePill);

        if (rom.IsCloudSgw)
        {
            var sgwBadge = new Border
            {
                Background = new SolidColorBrush(Color.FromArgb(230, 5, 150, 105)),
                BorderBrush = new SolidColorBrush(Color.Parse("#34D399")),
                BorderThickness = new Thickness(1),
                CornerRadius = new CornerRadius(5),
                Padding = new Thickness(5, 1),
                HorizontalAlignment = HorizontalAlignment.Left,
                Child = new TextBlock
                {
                    Text = "SGW",
                    FontSize = 8.5,
                    FontWeight = FontWeight.Bold,
                    Foreground = Brushes.White
                }
            };
            _bottomLeftStack.Children.Add(sgwBadge);
        }

        string? modTag = RomModTagExtractor.PrimaryModTag(rom);
        bool isRus = !string.IsNullOrEmpty(modTag)
            ? RomModTagExtractor.IsRussianModTag(modTag)
            : (rom.IsCloudSgw && rom.SgwHasTranslation) ||
              SgwCatalogService.HasRussianTranslationMarker(rom) ||
              StormSpectrumUiState.Instance.CatalogService.IsInstalledAsTranslated(rom.FilePath, rom.Md5);

        if (!string.IsNullOrEmpty(modTag) || isRus)
        {
            string badgeText = !string.IsNullOrEmpty(modTag) ? modTag : "RUS";
            var modBadge = new Border
            {
                Background = new SolidColorBrush(isRus ? Color.FromArgb(230, 4, 120, 87) : Color.FromArgb(230, 180, 83, 9)),
                BorderBrush = new SolidColorBrush(isRus ? Color.Parse("#34D399") : Color.Parse("#FBBF24")),
                BorderThickness = new Thickness(1),
                CornerRadius = new CornerRadius(5),
                Padding = new Thickness(5, 1),
                HorizontalAlignment = HorizontalAlignment.Left,
                Child = new TextBlock
                {
                    Text = badgeText,
                    FontSize = 8.5,
                    FontWeight = FontWeight.Bold,
                    Foreground = Brushes.White
                }
            };
            _bottomLeftStack.Children.Add(modBadge);
        }
        artLayer.Children.Add(_bottomLeftStack);

        // Corner 4 (Bottom-Right): Region / Format badge
        _bottomRightStack = new WrapPanel
        {
            Orientation = Orientation.Horizontal,
            HorizontalAlignment = HorizontalAlignment.Right,
            VerticalAlignment = VerticalAlignment.Bottom,
            Margin = new Thickness(0, 0, 7, 7)
        };
        artLayer.Children.Add(_bottomRightStack);

        _coverFrame.Child = artLayer;
        rootGrid.Children.Add(_coverFrame);

        // 2-Line Bold Title ONLY (ZERO platform subtitle under cards!)
        _titleText = new TextBlock
        {
            Text = rom.GetDisplayTitle(),
            FontSize = 12.5,
            FontWeight = FontWeight.Bold,
            Foreground = StormThemeBrushes.PrimaryText,
            TextTrimming = TextTrimming.CharacterEllipsis,
            MaxLines = 2,
            TextWrapping = TextWrapping.Wrap,
            TextAlignment = TextAlignment.Left,
            VerticalAlignment = VerticalAlignment.Center,
            Margin = new Thickness(10, 4, 10, 6)
        };
        rootGrid.Children.Add(_titleText);
        Grid.SetRow(_titleText, 1);

        _selectionBorder = new Border
        {
            CornerRadius = CornerRadius,
            BorderThickness = new Thickness(2),
            BorderBrush = Brushes.Transparent,
            IsHitTestVisible = false
        };
        rootGrid.Children.Add(_selectionBorder);
        Grid.SetRowSpan(_selectionBorder, 2);

        Content = rootGrid;
        ContextMenu = BuildRomContextMenu(_rom);

        PointerPressed += (_, _) =>
        {
            AuroraTactileFeedbackService.Instance.PlayClick();
            StormSpectrumUiState.Instance.SelectRom(_rom);
        };
        DoubleTapped += (_, _) => StormSpectrumUiState.Instance.StartEmulation(_rom);

        void OnCoverArtUpdated(SpectrumRomRecord updated)
        {
            if (string.Equals(updated.FilePath, _rom.FilePath, StringComparison.OrdinalIgnoreCase))
            {
                Avalonia.Threading.Dispatcher.UIThread.Post(LoadCoverIfPresent);
            }
        }
        void OnSettingsSaved() => Avalonia.Threading.Dispatcher.UIThread.Post(RefreshBadgesAndCover);
        void OnUpdatesChanged() => Avalonia.Threading.Dispatcher.UIThread.Post(RefreshUpdateBadge);
        void OnLanguageChanged(string _) => Avalonia.Threading.Dispatcher.UIThread.Post(RefreshUpdateBadge);

        AttachedToVisualTree += (_, _) =>
        {
            StormSpectrumUiState.Instance.Library.CoverArtUpdated -= OnCoverArtUpdated;
            StormSpectrumUiState.Instance.Library.CoverArtUpdated += OnCoverArtUpdated;
            StormSpectrumUiState.Instance.SettingsSaved -= OnSettingsSaved;
            StormSpectrumUiState.Instance.SettingsSaved += OnSettingsSaved;
            StormSpectrumUiState.Instance.RomUpdatesChanged -= OnUpdatesChanged;
            StormSpectrumUiState.Instance.RomUpdatesChanged += OnUpdatesChanged;
            SpectrumLoc.LanguageChanged -= OnLanguageChanged;
            SpectrumLoc.LanguageChanged += OnLanguageChanged;
            RefreshUpdateBadge();
        };
        DetachedFromVisualTree += (_, _) =>
        {
            StormSpectrumUiState.Instance.Library.CoverArtUpdated -= OnCoverArtUpdated;
            StormSpectrumUiState.Instance.SettingsSaved -= OnSettingsSaved;
            StormSpectrumUiState.Instance.RomUpdatesChanged -= OnUpdatesChanged;
            SpectrumLoc.LanguageChanged -= OnLanguageChanged;
        };

        StormThemeBrushes.BindTheme(this, () =>
        {
            bool dark = StormThemeBrushes.IsDark;
            _coverFrame.Background = new LinearGradientBrush
            {
                StartPoint = new RelativePoint(0, 0, RelativeUnit.Relative),
                EndPoint = new RelativePoint(1, 1, RelativeUnit.Relative),
                GradientStops =
                {
                    new GradientStop(Color.FromArgb(dark ? (byte)95 : (byte)55, platColor.R, platColor.G, platColor.B), 0.0),
                    new GradientStop(dark ? Color.FromArgb(180, 12, 16, 28) : Color.FromArgb(225, 241, 245, 249), 1.0)
                }
            };
            _coverFrame.BoxShadow = new BoxShadows(new BoxShadow
            {
                OffsetX = 2,
                OffsetY = 4,
                Blur = 10,
                Color = Color.FromArgb(dark ? (byte)130 : (byte)45, 0, 0, 0)
            });
            _placeholderTitle.Foreground = StormThemeBrushes.PrimaryText;
            _titleText.Foreground = StormThemeBrushes.PrimaryText;
            UpdateFavoriteVisual();
            UpdateSelectionVisual();
        });

        RefreshBadgesAndCover();
        RefreshUpdateBadge();
        UpdateFavoriteVisual();
        UpdateSelectionVisual();
    }

    private void RefreshUpdateBadge()
    {
        var upd = StormSpectrumUiState.Instance.GetUpdateForRom(_rom);
        bool show = upd != null && upd.Kind != SgwUpdateKind.TranslationAvailable;
        if (!show)
        {
            _updatePill.IsVisible = false;
            return;
        }
        _updatePillText.Text = $"{SpectrumLoc.T("BadgeUpdatePrefix")}{upd!.RemoteVersion}".Trim();
        ToolTip.SetTip(_updatePill, SpectrumLoc.T("CatalogUpdateTooltip"));
        _updatePill.IsVisible = true;
    }

    private void RefreshBadgesAndCover()
    {
        var s = StormSpectrumUiState.Instance.Settings;
        _platPill.IsVisible = false;
        _bottomRightStack.Children.Clear();
        if (s.ShowRegionBadge)
        {
            _bottomRightStack.Children.Add(CreateTagBadge(ShortRegionCode(_rom.Region), Color.Parse("#38BDF8"), isSolid: true));
        }
        if (s.ShowHardwareBadges && !string.IsNullOrWhiteSpace(_rom.Format))
        {
            _bottomRightStack.Children.Add(CreateTagBadge(_rom.Format.ToUpperInvariant(), Color.Parse("#8B5CF6"), isSolid: true));
        }
        _bottomRightStack.IsVisible = _bottomRightStack.Children.Count > 0;
        LoadCoverIfPresent();
    }

    private void LoadCoverIfPresent()
    {
        var s = StormSpectrumUiState.Instance.Settings;
        if (!s.ShowLibretroCovers && !s.ShowRaCovers)
        {
            _coverImage.Source = null;
            _fallbackArt.IsVisible = true;
            return;
        }
        var bmp = BitmapHelper.LoadBitmapCached(_rom.CoverLocalPath);
        _coverImage.Source = bmp;
        _fallbackArt.IsVisible = bmp == null;

        if (bmp == null && _rom.IsCloudSgw && !_cloudCoverRequested)
        {
            _cloudCoverRequested = true;
            _ = Task.Run(async () =>
            {
                try
                {
                    string? cover = await StormSpectrumUiState.Instance.CatalogService
                        .GetOrDownloadCoverPathAsync(SgwDirectPlayService.ToCatalogGame(_rom))
                        .ConfigureAwait(false);
                    if (!string.IsNullOrWhiteSpace(cover))
                    {
                        _rom.CoverLocalPath = cover;
                        StormSpectrumUiState.Instance.Library.NotifyCoverArtUpdated(_rom);
                    }
                }
                catch { }
            });
        }
    }

    public static ContextMenu BuildRomContextMenu(SpectrumRomRecord rom)
    {
        var menu = new ContextMenu();
        var items = new List<object>();

        var launchItem = new MenuItem { Header = SpectrumLoc.T("CtxLaunchGame") };
        launchItem.Click += (_, _) => StormSpectrumUiState.Instance.StartEmulation(rom);
        items.Add(launchItem);

        var favItem = new MenuItem
        {
            Header = rom.IsFavorite ? SpectrumLoc.T("CtxRemoveFavorite") : SpectrumLoc.T("CtxAddFavorite")
        };
        favItem.Click += (_, _) => StormSpectrumUiState.Instance.ToggleFavorite(rom);
        items.Add(favItem);

        var detailsItem = new MenuItem { Header = SpectrumLoc.T("CtxGameDetails") };
        detailsItem.Click += (_, _) => StormSpectrumUiState.Instance.RequestRomModal(rom, 0);
        items.Add(detailsItem);

        if (!rom.IsCloudSgw)
        {
            items.Add(new Separator());

            var openFolderItem = new MenuItem { Header = SpectrumLoc.T("CtxOpenFolder") };
            openFolderItem.Click += (_, _) =>
            {
                try
                {
                    if (!string.IsNullOrWhiteSpace(rom.FilePath) && File.Exists(rom.FilePath))
                    {
                        Process.Start(new ProcessStartInfo("explorer.exe", $"/select,\"{rom.FilePath}\"") { UseShellExecute = true });
                    }
                    else
                    {
                        string? dir = Path.GetDirectoryName(rom.FilePath);
                        if (!string.IsNullOrWhiteSpace(dir) && Directory.Exists(dir))
                        {
                            Process.Start(new ProcessStartInfo("explorer.exe", $"\"{dir}\"") { UseShellExecute = true });
                        }
                    }
                }
                catch { }
            };
            items.Add(openFolderItem);

            var deleteItem = new MenuItem { Header = SpectrumLoc.T("CtxDeleteGame") };
            deleteItem.Click += (_, _) => StormSpectrumUiState.Instance.RequestDeleteRom(rom);
            items.Add(deleteItem);
        }

        menu.ItemsSource = items;
        return menu;
    }

    private static StackPanel BuildProceduralBoxPlaceholder(SpectrumRomRecord rom, Color platColor, int coverSize, out TextBlock titleBlock)
    {
        var s = new StackPanel
        {
            HorizontalAlignment = HorizontalAlignment.Center,
            VerticalAlignment = VerticalAlignment.Center,
            Spacing = 6,
            Margin = new Thickness(12, 22, 12, 18)
        };
        s.Children.Add(new AuroraVectorIcon
        {
            Kind = AuroraIconKind.RomCartridge,
            Size = Math.Clamp(coverSize / 5, 28, 44),
            CustomColorOverride = new SolidColorBrush(platColor),
            HorizontalAlignment = HorizontalAlignment.Center
        });
        titleBlock = new TextBlock
        {
            Text = string.IsNullOrWhiteSpace(rom.Title) ? SpectrumSystems.Get(rom.System).ShortCode : rom.Title,
            FontSize = 10,
            FontWeight = FontWeight.Bold,
            Foreground = StormThemeBrushes.PrimaryText,
            TextAlignment = TextAlignment.Center,
            TextTrimming = TextTrimming.CharacterEllipsis,
            MaxLines = 2,
            TextWrapping = TextWrapping.Wrap,
            MaxWidth = Math.Max(90, coverSize - 28)
        };
        s.Children.Add(titleBlock);
        return s;
    }

    public static Color GetPlatformBadgeColor(StormSpectrumSystem sys)
        => StormSpectrumUiState.GetSystemBadgeColor(sys);

    public static void AddMediaBadges(WrapPanel host, SpectrumRomRecord rom)
    {
        if (!string.IsNullOrWhiteSpace(rom.Format))
            host.Children.Add(CreateTagBadge(rom.Format.ToUpperInvariant(), Color.Parse("#8B5CF6"), false));
        if (rom.TapeBlockCount > 0)
            host.Children.Add(CreateTagBadge($"TAPE {rom.TapeBlockCount}", Color.Parse("#06B6D4"), false));
        if (rom.HasDisk)
            host.Children.Add(CreateTagBadge("DISK", Color.Parse("#F59E0B"), false));
    }

    public static string ShortRegionCode(string? region) => (region ?? "WW").Trim().ToUpperInvariant() switch
    {
        "RUSSIA" or "RU" or "RUS" or "R" => "RUS",
        "EUROPE" or "EU" or "EUR" or "E" or "UK" or "GB" or "UNITED KINGDOM" => "EUR",
        "USA" or "US" or "U" => "USA",
        "JAPAN" or "JP" or "JPN" or "J" => "JPN",
        "KOREA" or "KR" or "KOR" => "KOR",
        "CHINA" or "CN" or "CHN" => "CHN",
        "GERMANY" or "DE" or "GER" => "GER",
        "FRANCE" or "FR" or "FRA" => "FRA",
        "ITALY" or "IT" or "ITA" => "ITA",
        "SPAIN" or "ES" or "SPA" => "SPA",
        "AUSTRALIA" or "AU" or "AUS" => "AUS",
        "TAIWAN" or "TW" or "TWN" => "TWN",
        _ => "WW"
    };

    public static Border CreateTagBadge(string text, Color color, bool isSolid)
    {
        Color textColor = isSolid || StormThemeBrushes.IsDark
            ? color
            : Color.FromRgb((byte)(color.R * 0.65), (byte)(color.G * 0.65), (byte)(color.B * 0.65));
        return new Border
        {
            Background = new SolidColorBrush(isSolid
                ? Color.FromArgb(225, color.R, color.G, color.B)
                : Color.FromArgb(StormThemeBrushes.IsDark ? (byte)35 : (byte)28, color.R, color.G, color.B)),
            BorderBrush = new SolidColorBrush(Color.FromArgb(isSolid ? (byte)255 : (byte)155, color.R, color.G, color.B)),
            BorderThickness = new Thickness(1),
            CornerRadius = new CornerRadius(5),
            Padding = new Thickness(6, 1),
            Margin = new Thickness(3, 0, 0, 0),
            Child = new TextBlock
            {
                Text = text,
                FontSize = 9,
                FontWeight = FontWeight.Bold,
                Foreground = isSolid ? Brushes.White : new SolidColorBrush(textColor)
            }
        };
    }

    public static string FormatRomSize(long bytes)
    {
        if (bytes >= 1024 * 1024) return SpectrumLoc.Format("SizeMbFmt", bytes / (1024.0 * 1024.0));
        return SpectrumLoc.Format("SizeKbFmt", Math.Max(1.0, bytes / 1024.0));
    }

    private void UpdateFavoriteVisual()
    {
        bool fav = _rom.IsFavorite;
        _starButton.Background = fav
            ? new SolidColorBrush(Color.Parse("#F59E0B"))
            : new SolidColorBrush(StormThemeBrushes.IsDark ? Color.FromArgb(145, 15, 23, 42) : Color.FromArgb(220, 255, 255, 255));
        _starButton.BorderBrush = fav
            ? new SolidColorBrush(Color.Parse("#F59E0B"))
            : StormThemeBrushes.SubtleBorder;
        _starIcon.CustomColorOverride = fav ? Brushes.White : StormThemeBrushes.PrimaryText;
    }

    public void UpdateSelectedState(bool selected)
    {
        _selectionBorder.BorderBrush = selected
            ? new SolidColorBrush(StormThemeBrushes.AccentPrimaryColor)
            : Brushes.Transparent;
    }

    private void UpdateSelectionVisual()
    {
        bool isSel = string.Equals(StormSpectrumUiState.Instance.SelectedRom?.FilePath, _rom.FilePath, StringComparison.OrdinalIgnoreCase);
        UpdateSelectedState(isSel);
    }
}
