// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using Avalonia;
using Avalonia.Controls;
using Avalonia.Controls.Primitives;
using Avalonia.Input;
using Avalonia.Layout;
using Avalonia.Media;
using Avalonia.Threading;
using Storm.AuroraFluid.Kit.Services;
using StormSpectrum.Core.Localization;
using StormSpectrum.Core.Models;
using StormSpectrum.Core.Subsystems;
using StormSpectrum.UI.Common;

namespace StormSpectrum.UI.Views.Bento;

public class CollectorTableView : Border
{
    private const string WideColumns = "74,*,90,76,88,92,76,124";
    private const string NarrowColumns = "68,*,76,0,76,0,0,108";

    private readonly Grid _header;
    private readonly StackPanel _rowsStack;
    private readonly List<Border> _headerCells = [];
    private readonly List<TextBlock> _headerTexts = [];
    private readonly List<(SpectrumRomRecord Rom, Grid Row, List<Border> AllCells, List<TextBlock> BodyTexts, List<Control> SecondaryCols)> _rows = [];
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

        _header.Children.Add(CreateHeaderCell(SpectrumLoc.T("ColPlatform"), 0));
        _header.Children.Add(CreateHeaderCell(SpectrumLoc.T("ColGameTitle"), 1));
        _header.Children.Add(CreateHeaderCell(SpectrumLoc.T("ColRegion"), 2));
        _header.Children.Add(CreateHeaderCell(SpectrumLoc.T("ColFormat"), 3));
        _header.Children.Add(CreateHeaderCell(SpectrumLoc.T("ColSize"), 4));
        _header.Children.Add(CreateHeaderCell("CRC32", 5));
        _header.Children.Add(CreateHeaderCell(SpectrumLoc.T("ColPlays"), 6));
        _header.Children.Add(CreateHeaderCell(SpectrumLoc.T("ColLastPlayed"), 7));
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
                bool narrow = Bounds.Width < 820;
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
            var sec = StormThemeBrushes.SecondaryText;
            foreach (var cell in _headerCells) cell.BorderBrush = subtle;
            foreach (var tb in _headerTexts) tb.Foreground = sec;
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
            Padding = new Thickness(8, 0),
            VerticalAlignment = VerticalAlignment.Stretch
        };
        var tb = new TextBlock
        {
            Text = title,
            FontSize = 10,
            FontWeight = FontWeight.Bold,
            Foreground = StormThemeBrushes.SecondaryText,
            VerticalAlignment = VerticalAlignment.Center,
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
            if (i is 3 or 5 or 6) _headerCells[i].IsVisible = !_isNarrow;
        }
        foreach (var item in _rows)
        {
            item.Row.ColumnDefinitions = new ColumnDefinitions(cols);
            foreach (var c in item.SecondaryCols) c.IsVisible = !_isNarrow;
        }
    }

    public void UpdateSelectionVisual(SpectrumRomRecord? selected)
    {
        if (!Dispatcher.UIThread.CheckAccess())
        {
            Dispatcher.UIThread.Post(() => UpdateSelectionVisual(selected));
            return;
        }
        var selBrush = new SolidColorBrush(Color.FromArgb(60, 56, 189, 248));
        foreach (var item in _rows)
        {
            bool isSel = selected != null && string.Equals(selected.FilePath, item.Rom.FilePath, StringComparison.OrdinalIgnoreCase);
            item.Row.Background = isSel ? selBrush : Brushes.Transparent;
        }
    }

    public void ApplyLocalization()
    {
        if (!Dispatcher.UIThread.CheckAccess())
        {
            Dispatcher.UIThread.Post(ApplyLocalization);
            return;
        }
        if (_headerTexts.Count >= 8)
        {
            _headerTexts[0].Text = SpectrumLoc.T("ColPlatform");
            _headerTexts[1].Text = SpectrumLoc.T("ColGameTitle");
            _headerTexts[2].Text = SpectrumLoc.T("ColRegion");
            _headerTexts[3].Text = SpectrumLoc.T("ColFormat");
            _headerTexts[4].Text = SpectrumLoc.T("ColSize");
            _headerTexts[5].Text = "CRC32";
            _headerTexts[6].Text = SpectrumLoc.T("ColPlays");
            _headerTexts[7].Text = SpectrumLoc.T("ColLastPlayed");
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
        var selBrush = new SolidColorBrush(Color.FromArgb(60, 56, 189, 248));

        foreach (var rom in roms)
        {
            bool isSel = string.Equals(selected?.FilePath, rom.FilePath, StringComparison.OrdinalIgnoreCase);
            Color platColor = BentoRomCard.GetPlatformBadgeColor(rom.System);

            var row = new Grid
            {
                Height = 48,
                Background = isSel ? selBrush : Brushes.Transparent,
                Cursor = new Cursor(StandardCursorType.Hand),
                ColumnDefinitions = new ColumnDefinitions(cols)
            };

            var allCells = new List<Border>();
            var bodyTexts = new List<TextBlock>();
            var secCols = new List<Control>();

            var platCell = new Border
            {
                BorderBrush = subtle,
                BorderThickness = new Thickness(0, 0, 0, 1),
                Padding = new Thickness(6, 0),
                Child = new Border
                {
                    HorizontalAlignment = HorizontalAlignment.Center,
                    VerticalAlignment = VerticalAlignment.Center,
                    Child = BentoRomCard.CreateTagBadge(rom.SystemShortName, platColor, true)
                }
            };
            allCells.Add(platCell);
            row.Children.Add(platCell);

            row.Children.Add(CreateDataCell(rom.GetDisplayTitle(), 1, subtle, bodyText, allCells, bodyTexts, bold: true));
            row.Children.Add(CreateDataCell(SgwCatalogService.LocalizeRegion(rom.Region), 2, subtle, bodyText, allCells, bodyTexts, hexColor: "#38BDF8"));

            var fmtCell = CreateDataCell(string.IsNullOrWhiteSpace(rom.Format) ? "-" : rom.Format, 3, subtle, bodyText, allCells, bodyTexts);
            fmtCell.IsVisible = !_isNarrow;
            secCols.Add(fmtCell);
            row.Children.Add(fmtCell);

            row.Children.Add(CreateDataCell(BentoRomCard.FormatRomSize(rom.FileSizeBytes), 4, subtle, bodyText, allCells, bodyTexts));

            var crcCell = CreateDataCell(rom.CrcHex, 5, subtle, bodyText, allCells, bodyTexts, hexColor: "#A855F7");
            crcCell.IsVisible = !_isNarrow;
            secCols.Add(crcCell);
            row.Children.Add(crcCell);

            var playCell = CreateDataCell(rom.PlayCount.ToString(), 6, subtle, bodyText, allCells, bodyTexts);
            playCell.IsVisible = !_isNarrow;
            secCols.Add(playCell);
            row.Children.Add(playCell);

            row.Children.Add(CreateDataCell(rom.LastPlayedUtc.HasValue ? $"{rom.LastPlayedUtc.Value.ToLocalTime():dd.MM.yyyy HH:mm}" : "-", 7, subtle, bodyText, allCells, bodyTexts));

            row.PointerEntered += (_, _) =>
            {
                if (!string.Equals(StormSpectrumUiState.Instance.SelectedRom?.FilePath, rom.FilePath, StringComparison.OrdinalIgnoreCase))
                    row.Background = StormThemeBrushes.HoverSurface;
            };
            row.PointerExited += (_, _) =>
            {
                if (!string.Equals(StormSpectrumUiState.Instance.SelectedRom?.FilePath, rom.FilePath, StringComparison.OrdinalIgnoreCase))
                    row.Background = Brushes.Transparent;
            };
            row.PointerPressed += (_, _) =>
            {
                AuroraTactileFeedbackService.Instance.PlayClick();
                StormSpectrumUiState.Instance.SelectRom(rom);
            };
            row.DoubleTapped += (_, _) => StormSpectrumUiState.Instance.StartEmulation(rom);

            _rows.Add((rom, row, allCells, bodyTexts, secCols));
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
        string? hexColor = null)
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
            TextTrimming = TextTrimming.CharacterEllipsis
        };
        border.Child = tb;
        Grid.SetColumn(border, col);
        allCells.Add(border);
        if (hexColor == null) bodyTexts.Add(tb);
        return border;
    }
}
