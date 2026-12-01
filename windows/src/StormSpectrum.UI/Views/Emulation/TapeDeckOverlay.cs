// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using Avalonia;
using Avalonia.Controls;
using Avalonia.Input;
using Avalonia.Layout;
using Avalonia.Media;
using Avalonia.Platform.Storage;
using StormSpectrum.Core.Models;
using StormSpectrum.UI.Common;

namespace StormSpectrum.UI.Views.Emulation;

/// <summary>
/// Compact toggleable Tape Deck & Floppy Drive HUD overlay (Play, Stop, Rewind, Block Prev/Next, Insert Disk).
/// </summary>
public sealed class TapeDeckOverlay : Border
{
    private readonly TextBlock _statusText;
    private readonly TextBlock _blockText;
    private int _currentBlock;
    private int _totalBlocks;

    public TapeDeckOverlay()
    {
        CornerRadius = new CornerRadius(12);
        Background = new SolidColorBrush(Color.FromArgb(228, 12, 16, 28));
        BorderBrush = new SolidColorBrush(Color.FromArgb(115, 6, 182, 212));
        BorderThickness = new Thickness(1.2);
        Padding = new Thickness(12, 7);
        HorizontalAlignment = HorizontalAlignment.Left;
        VerticalAlignment = VerticalAlignment.Bottom;
        Margin = new Thickness(14);

        var row = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 8, VerticalAlignment = VerticalAlignment.Center };

        var infoCol = new StackPanel { Spacing = 1, MinWidth = 150, VerticalAlignment = VerticalAlignment.Center };
        _statusText = new TextBlock { Text = "TAPE DECK: IDLE", FontSize = 10.5, FontWeight = FontWeight.Black, Foreground = new SolidColorBrush(Color.Parse("#22D3EE")) };
        _blockText = new TextBlock { Text = "No tape loaded", FontSize = 10, Foreground = new SolidColorBrush(Color.Parse("#CBD5E1")), MaxWidth = 200, TextTrimming = TextTrimming.CharacterEllipsis };
        infoCol.Children.Add(_statusText);
        infoCol.Children.Add(_blockText);
        row.Children.Add(infoCol);

        row.Children.Add(CreateBtn("PLAY", "#10B981", () => StormSpectrumUiState.Instance.Emulator.TapePlay()));
        row.Children.Add(CreateBtn("STOP", "#EF4444", () => StormSpectrumUiState.Instance.Emulator.TapeStop()));
        row.Children.Add(CreateBtn("REW", "#F59E0B", () => StormSpectrumUiState.Instance.Emulator.TapeRewind()));
        row.Children.Add(CreateBtn("<", "#6366F1", () =>
        {
            if (_totalBlocks > 0)
            {
                int prev = Math.Max(0, _currentBlock - 1);
                StormSpectrumUiState.Instance.Emulator.TapeSelectBlock(prev);
            }
        }));
        row.Children.Add(CreateBtn(">", "#6366F1", () =>
        {
            if (_totalBlocks > 0)
            {
                int next = Math.Min(_totalBlocks - 1, _currentBlock + 1);
                StormSpectrumUiState.Instance.Emulator.TapeSelectBlock(next);
            }
        }));
        row.Children.Add(CreateBtn("DISK A", "#8B5CF6", () => _ = PickDiskAsync(0)));

        Child = row;
    }

    public void UpdateFromSnapshot(SpectrumTapeSnapshot snap)
    {
        _currentBlock = snap.CurrentBlock;
        _totalBlocks = snap.TotalBlocks;
        if (!snap.Present)
        {
            _statusText.Text = "TAPE / DISK READY";
            _blockText.Text = "No tape mounted";
        }
        else
        {
            _statusText.Text = snap.Playing ? "TAPE: PLAYING" : "TAPE: STOPPED";
            _statusText.Foreground = new SolidColorBrush(Color.Parse(snap.Playing ? "#34D399" : "#22D3EE"));
            string name = string.IsNullOrWhiteSpace(snap.BlockName) ? "Block" : snap.BlockName;
            _blockText.Text = $"[{snap.CurrentBlock + 1}/{Math.Max(1, snap.TotalBlocks)}] {name}";
        }
    }

    private async Task PickDiskAsync(int drive)
    {
        var top = TopLevel.GetTopLevel(this);
        if (top?.StorageProvider == null) return;
        var files = await top.StorageProvider.OpenFilePickerAsync(new FilePickerOpenOptions
        {
            Title = $"Insert Disk Drive {(drive == 0 ? "A" : "B")}",
            AllowMultiple = false,
            FileTypeFilter =
            [
                new FilePickerFileType("Spectrum / Clone Disks")
                {
                    Patterns = ["*.trd", "*.scl", "*.fdi", "*.udi", "*.dsk", "*.mgt", "*.sad", "*.mdv", "*.img", "*.zip"]
                }
            ]
        });
        if (files.Count > 0)
        {
            string? path = files[0].TryGetLocalPath();
            if (!string.IsNullOrWhiteSpace(path))
            {
                bool ok = StormSpectrumUiState.Instance.Emulator.InsertDisk(drive, path);
                StormSpectrumUiState.Instance.NotifyStatus(ok ? $"Disk inserted: {Path.GetFileName(path)}" : "Failed to insert disk");
            }
        }
    }

    private static Border CreateBtn(string text, string hex, Action onClick)
    {
        Color c = Color.Parse(hex);
        var b = new Border
        {
            Height = 26,
            Padding = new Thickness(9, 0),
            CornerRadius = new CornerRadius(6),
            Background = new SolidColorBrush(Color.FromArgb(65, c.R, c.G, c.B)),
            BorderBrush = new SolidColorBrush(c),
            BorderThickness = new Thickness(1),
            Cursor = new Cursor(StandardCursorType.Hand),
            Child = new TextBlock { Text = text, FontSize = 10, FontWeight = FontWeight.Bold, Foreground = Brushes.White, VerticalAlignment = VerticalAlignment.Center }
        };
        b.PointerPressed += (_, e) => { e.Handled = true; onClick(); };
        return b;
    }
}
