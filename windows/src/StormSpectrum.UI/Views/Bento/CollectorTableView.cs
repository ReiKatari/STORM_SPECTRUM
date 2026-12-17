// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using Avalonia;
using Avalonia.Controls;
using Avalonia.Controls.Primitives;
using Avalonia.Input;
using Avalonia.Layout;
using Avalonia.Media;
using Avalonia.Threading;
using Storm.AuroraFluid.Kit.Icons;
using Storm.AuroraFluid.Kit.Services;
using Storm.AuroraFluid.Kit.Themes;
using StormSpectrum.Core.Localization;
using StormSpectrum.Core.Models;
using StormSpectrum.Core.Subsystems;
using StormSpectrum.Core.Systems;
using StormSpectrum.UI.Common;

namespace StormSpectrum.UI.Views.Bento;

/// <summary>
/// List view table matching STORM SWITCH Gold Parity:
/// - Centered column headers
/// - Alternating row stripes
/// - Leading cover thumbnail
/// - Full localized column headers
/// </summary>
public class CollectorTableView : Border
{
    private const string WideColumns = "78,*,148,64,64,72,76,70,104";
    private const string NarrowColumns = "78,*,132,64,0,70,0,0,100";

    private readonly Grid _header;
    private readonly StackPanel _rowsStack;
    private readonly List<Border> _headerCells = [];
    private readonly List<TextBlock> _headerTexts = [];
    private readonly List<(SpectrumRomRecord Rom, int RowIndex, Grid Row, List<Border> AllCells, List<TextBlock> BodyTexts, List<Control> SecondaryCols)> _rows = [];
    private bool _isNarrow;

    public Func<IReadOnlyList<SpectrumRomRecord>>? CustomRomProvider { get; set; }

    public CollectorTableView()
    {
        BorderThickness = new Thickness(1);
        CornerRadius = new CornerRadius(12);
        ClipToBounds = true;

        var mainGrid = new Grid { RowDefinitions = new RowDefinitions("Auto,*") };
        _header = new Grid
        {
            Height = 36,
            Margin = new Thickness(0, 0, 8, 0),
            ColumnDefinitions = new ColumnDefinitions(WideColumns)
        };

        _header.Children.Add(CreateHeaderCell(SpectrumLoc.T("ColCover"), 0));
        _header.Children.Add(CreateHeaderCell(SpectrumLoc.T("ColGameTitle"), 1));
        _header.Children.Add(CreateHeaderCell(SpectrumLoc.T("ColPlatform"), 2));
        _header.Children.Add(CreateHeaderCell(SpectrumLoc.T("ColRegion"), 3));
        _header.Children.Add(CreateHeaderCell(SpectrumLoc.T("ColFormat"), 4));
        _header.Children.Add(CreateHeaderCell(SpectrumLoc.T("ColSize"), 5));
        _header.Children.Add(CreateHeaderCell("CRC32", 6));
        _header.Children.Add(CreateHeaderCell(SpectrumLoc.T("ColPlays"), 7));
        _header.Children.Add(CreateHeaderCell(SpectrumLoc.T("ColLastPlayed"), 8));
        mainGrid.Children.Add(_header);

        _rowsStack = new StackPanel();
        var scroll = new ScrollViewer
        {
            Content = _rowsStack,
            Padding = new Thickness(0, 0, 8, 0),
            VerticalScrollBarVisibility = ScrollBarVisibility.Auto
        };
        mainGrid.Children.Add(scroll);
        Grid.SetRow(scroll, 1);
        Child = mainGrid;

        PropertyChanged += (_, ch) =>
        {
            if (ch.Property == BoundsProperty && Bounds.Width > 0)
            {
                bool narrow = Bounds.Width < 860;
                if (narrow != _isNarrow)
                {
                    _isNarrow = narrow;
                    ApplyColumnResponsiveness();
                }
            }
        };

        void OnLanguageChanged(string _) => ApplyLocalization();
        AttachedToVisualTree += (_, _) =>
        {
            SpectrumLoc.LanguageChanged -= OnLanguageChanged;
            SpectrumLoc.LanguageChanged += OnLanguageChanged;
            ApplyLocalization();
        };
        DetachedFromVisualTree += (_, _) => SpectrumLoc.LanguageChanged -= OnLanguageChanged;

        StormSpectrumUiState.Instance.Library.LibraryChanged += () => Dispatcher.UIThread.Post(RefreshRows);
        StormSpectrumUiState.Instance.FilterChanged += RefreshRows;
        StormSpectrumUiState.Instance.SettingsSaved += RefreshRows;
        StormSpectrumUiState.Instance.EmulationStopped += RefreshRows;
        StormSpectrumUiState.Instance.StateChanged += RefreshRows;
        StormSpectrumUiState.Instance.RomSelected += UpdateSelectionVisual;
        StormThemeBrushes.BindTheme(this, () =>
        {
            Background = StormThemeBrushes.GlassPanel;
            BorderBrush = StormThemeBrushes.SubtleBorder;
            _header.Background = StormThemeBrushes.CardSurface;
            var subtle = StormThemeBrushes.SubtleBorder;
            var primary = StormThemeBrushes.PrimaryText;
            foreach (var cell in _headerCells) cell.BorderBrush = subtle;
            foreach (var tb in _headerTexts) tb.Foreground = primary;
            RefreshRows();
        });
        RefreshRows();
    }

    private Border CreateHeaderCell(string title, int col)
    {
        var border = new Border
        {
            BorderBrush = StormThemeBrushes.SubtleBorder,
            BorderThickness = new Thickness(col > 0 ? 1 : 0, 0, 0, 1),
            Padding = new Thickness(6, 0),
            VerticalAlignment = VerticalAlignment.Stretch
        };
        var tb = new TextBlock
        {
            Text = title,
            FontSize = 10.5,
            FontWeight = FontWeight.Bold,
            Foreground = StormThemeBrushes.PrimaryText,
            HorizontalAlignment = HorizontalAlignment.Center,
            VerticalAlignment = VerticalAlignment.Center,
            TextAlignment = TextAlignment.Center,
            TextTrimming = TextTrimming.CharacterEllipsis
        };
        border.Child = tb;
        Grid.SetColumn(border, col);
        _headerCells.Add(border);
        _headerTexts.Add(tb);
        return border;
    }

    private void ApplyColumnResponsiveness()
    {
        string cols = _isNarrow ? NarrowColumns : WideColumns;
        _header.ColumnDefinitions = new ColumnDefinitions(cols);
        for (int i = 0; i < _headerCells.Count; i++)
        {
            if (i is 4 or 6 or 7) _headerCells[i].IsVisible = !_isNarrow;
        }
        foreach (var item in _rows)
        {
            item.Row.ColumnDefinitions = new ColumnDefinitions(cols);
            foreach (var c in item.SecondaryCols) c.IsVisible = !_isNarrow;
        }
    }

    private static IBrush GetRowBaseBrush(int rowIndex)
    {
        if (rowIndex % 2 == 0) return Brushes.Transparent;
        var theme = AuroraThemeManager.Instance.CurrentTheme;
        return new SolidColorBrush(theme.IsDark
            ? Color.FromArgb(24, 255, 255, 255)
            : Color.FromArgb(130, 226, 232, 240));
    }

    public void UpdateSelectionVisual(SpectrumRomRecord? selected)
    {
        if (!Dispatcher.UIThread.CheckAccess())
        {
            Dispatcher.UIThread.Post(() => UpdateSelectionVisual(selected));
            return;
        }
        var acc = StormThemeBrushes.AccentPrimaryColor;
        var selBrush = new SolidColorBrush(Color.FromArgb(56, acc.R, acc.G, acc.B));
        foreach (var item in _rows)
        {
            bool isSel = selected != null && string.Equals(selected.FilePath, item.Rom.FilePath, StringComparison.OrdinalIgnoreCase);
            item.Row.Background = isSel ? selBrush : GetRowBaseBrush(item.RowIndex);
        }
    }

    public void ApplyLocalization()
    {
        if (!Dispatcher.UIThread.CheckAccess())
        {
            Dispatcher.UIThread.Post(ApplyLocalization);
            return;
        }
        if (_headerTexts.Count >= 9)
        {
            _headerTexts[0].Text = SpectrumLoc.T("ColCover");
            _headerTexts[1].Text = SpectrumLoc.T("ColGameTitle");
            _headerTexts[2].Text = SpectrumLoc.T("ColPlatform");
            _headerTexts[3].Text = SpectrumLoc.T("ColRegion");
            _headerTexts[4].Text = SpectrumLoc.T("ColFormat");
            _headerTexts[5].Text = SpectrumLoc.T("ColSize");
            _headerTexts[6].Text = "CRC32";
            _headerTexts[7].Text = SpectrumLoc.T("ColPlays");
            _headerTexts[8].Text = SpectrumLoc.T("ColLastPlayed");
        }
        RefreshRows();
    }

    public void RefreshRows()
    {
        if (!Dispatcher.UIThread.CheckAccess())
        {
            Dispatcher.UIThread.Post(RefreshRows);
            return;
        }
        _rowsStack.Children.Clear();
        _rows.Clear();
        var roms = CustomRomProvider != null ? CustomRomProvider() : StormSpectrumUiState.Instance.GetFilteredRoms();
        var selected = StormSpectrumUiState.Instance.SelectedRom;
        string cols = _isNarrow ? NarrowColumns : WideColumns;
        var subtle = StormThemeBrushes.SubtleBorder;
        var bodyText = StormThemeBrushes.BodyText;
        var acc = StormThemeBrushes.AccentPrimaryColor;
        var selBrush = new SolidColorBrush(Color.FromArgb(56, acc.R, acc.G, acc.B));

        for (int idx = 0; idx < roms.Count; idx++)
        {
            var rom = roms[idx];
            int rowIndex = idx;
            bool isSel = string.Equals(selected?.FilePath, rom.FilePath, StringComparison.OrdinalIgnoreCase);
            Color platColor = BentoRomCard.GetPlatformBadgeColor(rom.System);

            var row = new Grid
            {
                Height = 48,
                Background = isSel ? selBrush : GetRowBaseBrush(rowIndex),
                Cursor = new Cursor(StandardCursorType.Hand),
                ColumnDefinitions = new ColumnDefinitions(cols)
            };

            var allCells = new List<Border>();
            var bodyTexts = new List<TextBlock>();
            var secCols = new List<Control>();

            // Column 0: Leading Cover Thumbnail
            var thumbHost = new Border
            {
                Width = 34,
                Height = 34,
                CornerRadius = new CornerRadius(6),
                ClipToBounds = true,
                Background = new SolidColorBrush(Color.FromArgb(40, platColor.R, platColor.G, platColor.B)),
                BorderBrush = new SolidColorBrush(Color.FromArgb(120, platColor.R, platColor.G, platColor.B)),
                BorderThickness = new Thickness(1),
                HorizontalAlignment = HorizontalAlignment.Center,
                VerticalAlignment = VerticalAlignment.Center
            };
            var coverBmp = BitmapHelper.LoadBitmapCached(rom.CoverLocalPath);
            if (coverBmp != null)
            {
                thumbHost.Child = new Image { Source = coverBmp, Stretch = Stretch.UniformToFill };
            }
            else
            {
                thumbHost.Child = new AuroraVectorIcon
                {
                    Kind = AuroraIconKind.RomCartridge,
                    Size = 18,
                    CustomColorOverride = new SolidColorBrush(platColor),
                    HorizontalAlignment = HorizontalAlignment.Center,
                    VerticalAlignment = VerticalAlignment.Center
                };
            }
            var thumbCell = new Border
            {
                BorderBrush = subtle,
                BorderThickness = new Thickness(0, 0, 0, 1),
                Padding = new Thickness(4, 0),
                Child = thumbHost
            };
            Grid.SetColumn(thumbCell, 0);
            allCells.Add(thumbCell);
            row.Children.Add(thumbCell);

            // Column 1: Game Title
            string titleLabel = rom.IsCloudSgw ? $"[SGW] {rom.GetDisplayTitle()}" : rom.GetDisplayTitle();
            row.Children.Add(CreateDataCell(titleLabel, 1, subtle, bodyText, allCells, bodyTexts, bold: true, center: false));

            // Column 2: Full Platform Name
            row.Children.Add(CreateDataCell(SpectrumSystems.GetDisplayName(rom.System), 2, subtle, bodyText, allCells, bodyTexts, center: true));

            // Column 3: Region
            row.Children.Add(CreateDataCell(SgwCatalogService.LocalizeRegion(rom.Region), 3, subtle, bodyText, allCells, bodyTexts, hexColor: "#38BDF8", center: true));

            // Column 4: Format
            var fmtCell = CreateDataCell(string.IsNullOrWhiteSpace(rom.Format) ? "-" : rom.Format, 4, subtle, bodyText, allCells, bodyTexts, center: true);
            fmtCell.IsVisible = !_isNarrow;
            secCols.Add(fmtCell);
            row.Children.Add(fmtCell);

            // Column 5: Size
            row.Children.Add(CreateDataCell(BentoRomCard.FormatRomSize(rom.FileSizeBytes), 5, subtle, bodyText, allCells, bodyTexts, center: true));

            // Column 6: CRC32
            string crcDisplay = rom.IsCloudSgw && rom.Crc32 == 0 ? "-" : rom.CrcHex;
            var crcCell = CreateDataCell(crcDisplay, 6, subtle, bodyText, allCells, bodyTexts, hexColor: "#A855F7", center: true);
            crcCell.IsVisible = !_isNarrow;
            secCols.Add(crcCell);
            row.Children.Add(crcCell);

            // Column 7: Plays
            var playCell = CreateDataCell(rom.PlayCount.ToString(), 7, subtle, bodyText, allCells, bodyTexts, center: true);
            playCell.IsVisible = !_isNarrow;
            secCols.Add(playCell);
            row.Children.Add(playCell);

            // Column 8: Last Played
            row.Children.Add(CreateDataCell(rom.LastPlayedUtc.HasValue ? $"{rom.LastPlayedUtc.Value.ToLocalTime():dd.MM.yyyy HH:mm}" : "-", 8, subtle, bodyText, allCells, bodyTexts, center: true));

            row.PointerEntered += (_, _) =>
            {
                if (!string.Equals(StormSpectrumUiState.Instance.SelectedRom?.FilePath, rom.FilePath, StringComparison.OrdinalIgnoreCase))
                    row.Background = StormThemeBrushes.HoverSurface;
            };
            row.PointerExited += (_, _) =>
            {
                if (!string.Equals(StormSpectrumUiState.Instance.SelectedRom?.FilePath, rom.FilePath, StringComparison.OrdinalIgnoreCase))
                    row.Background = GetRowBaseBrush(rowIndex);
            };
            row.PointerPressed += (_, _) =>
            {
                AuroraTactileFeedbackService.Instance.PlayClick();
                StormSpectrumUiState.Instance.SelectRom(rom);
            };
            row.DoubleTapped += (_, _) => StormSpectrumUiState.Instance.StartEmulation(rom);
            row.ContextMenu = BentoRomCard.BuildRomContextMenu(rom);

            _rows.Add((rom, rowIndex, row, allCells, bodyTexts, secCols));
            _rowsStack.Children.Add(row);
        }
    }

    private static Border CreateDataCell(
        string text,
        int col,
        IBrush borderBrush,
        IBrush defaultTextBrush,
        List<Border> allCells,
        List<TextBlock> bodyTexts,
        bool bold = false,
        string? hexColor = null,
        bool center = false)
    {
        var border = new Border
        {
            BorderBrush = borderBrush,
            BorderThickness = new Thickness(col > 0 ? 1 : 0, 0, 0, 1),
            Padding = new Thickness(8, 0),
            VerticalAlignment = VerticalAlignment.Stretch
        };
        var tb = new TextBlock
        {
            Text = text,
            FontSize = 11.5,
            FontWeight = bold ? FontWeight.Bold : FontWeight.Normal,
            Foreground = hexColor != null ? new SolidColorBrush(Color.Parse(hexColor)) : defaultTextBrush,
            VerticalAlignment = VerticalAlignment.Center,
            HorizontalAlignment = center ? HorizontalAlignment.Center : HorizontalAlignment.Left,
            TextAlignment = center ? TextAlignment.Center : TextAlignment.Left,
            TextTrimming = TextTrimming.CharacterEllipsis
        };
        border.Child = tb;
        Grid.SetColumn(border, col);
        allCells.Add(border);
        bodyTexts.Add(tb);
        return border;
    }
}
