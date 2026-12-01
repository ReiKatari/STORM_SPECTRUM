// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using Avalonia;
using Avalonia.Controls;
using Avalonia.Controls.Primitives;
using Avalonia.Input;
using Avalonia.Layout;
using Avalonia.Media;
using Avalonia.Platform.Storage;
using Storm.AuroraFluid.Kit.Controls;
using Storm.AuroraFluid.Kit.Services;
using StormSpectrum.Core.Configuration;
using StormSpectrum.Core.Localization;
using StormSpectrum.Core.Native;
using StormSpectrum.Core.Paths;
using StormSpectrum.Core.Subsystems;
using StormSpectrum.Core.Systems;
using StormSpectrum.UI.Common;

namespace StormSpectrum.UI.Views.Emulation;

/// <summary>
/// In-game Quick Pause & Tuning Overlay:
/// 10 Savestates, Tape & Disk Manager, 3D Hardware Skins, Video + STORM-Compiler JIT 0..3 & Live Telemetry,
/// Audio AY-3-8912 / TurboSound / Covox, POKEs & RAM Cheat Finder, and RetroAchievements.
/// </summary>
public class EmulationPauseOverlay : Border
{
    private readonly StackPanel _bodyPanel;
    private readonly WrapPanel _tabBar;
    private readonly TextBlock _bannerGameTitle;
    private readonly TextBlock _bannerTelemetry;
    private readonly List<TextBlock> _tabLabels = [];
    private int _activeTab;
    private readonly uint _memSearchRegion = 0;

    public event Action? ResumeRequested;
    public event Action? StopRequested;
    public event Action<int>? SaveSlotRequested;
    public event Action<int>? LoadSlotRequested;
    public event Action? RewindRequested;
    public event Action? ResetRequested;

    public EmulationPauseOverlay()
    {
        Background = new SolidColorBrush(Color.FromArgb(215, 8, 10, 18));
        HorizontalAlignment = HorizontalAlignment.Stretch;
        VerticalAlignment = VerticalAlignment.Stretch;
        Padding = new Thickness(24, 16);

        var card = new AuroraGlassCard
        {
            MaxWidth = 780,
            HorizontalAlignment = HorizontalAlignment.Stretch,
            VerticalAlignment = VerticalAlignment.Center,
            Padding = new Thickness(20, 16),
            SpotlightEnabled = true
        };

        var root = new Grid { RowDefinitions = new RowDefinitions("Auto,Auto,*,Auto") };

        // Header
        var header = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto"), ColumnSpacing = 12, Margin = new Thickness(0, 0, 0, 10) };
        var titleStack = new StackPanel { Spacing = 4 };
        var titleRow = new WrapPanel { Orientation = Orientation.Horizontal, VerticalAlignment = VerticalAlignment.Center };
        _bannerGameTitle = new TextBlock { Text = "STORM SPECTRUM", FontSize = 16, FontWeight = FontWeight.Bold, Foreground = StormThemeBrushes.PrimaryText, VerticalAlignment = VerticalAlignment.Center, Margin = new Thickness(0, 0, 8, 2) };
        var pausedBadge = new Border
        {
            CornerRadius = new CornerRadius(6),
            Background = new SolidColorBrush(Color.Parse("#EF4444")),
            Padding = new Thickness(8, 2),
            VerticalAlignment = VerticalAlignment.Center,
            Child = new TextBlock { Text = SpectrumLoc.T("PauseBadge"), FontSize = 10, FontWeight = FontWeight.Black, Foreground = Brushes.White }
        };
        titleRow.Children.Add(_bannerGameTitle);
        titleRow.Children.Add(pausedBadge);
        titleStack.Children.Add(titleRow);
        _bannerTelemetry = new TextBlock { Text = SpectrumLoc.T("PauseEscResume"), FontSize = 11.5, Foreground = StormThemeBrushes.SecondaryText, TextWrapping = TextWrapping.Wrap };
        titleStack.Children.Add(_bannerTelemetry);
        header.Children.Add(titleStack);

        var resumeBtn = new AuroraVolumetricButton { IsHero = true, Height = 36, MinWidth = 136, Padding = new Thickness(14, 0) };
        resumeBtn.Content = new TextBlock { Text = SpectrumLoc.T("PauseBtnResume"), FontSize = 12.5, FontWeight = FontWeight.Bold, Foreground = Brushes.White, HorizontalAlignment = HorizontalAlignment.Center, VerticalAlignment = VerticalAlignment.Center };
        resumeBtn.Click += (_, _) => ResumeRequested?.Invoke();
        header.Children.Add(resumeBtn);
        Grid.SetColumn(resumeBtn, 1);
        root.Children.Add(header);

        // Tabs
        _tabBar = new WrapPanel { Orientation = Orientation.Horizontal, Margin = new Thickness(0, 0, 0, 10) };
        AddTab(0, SpectrumLoc.T("PauseTabSlots"));
        AddTab(1, SpectrumLoc.T("PauseTabTapeDisk"));
        AddTab(2, SpectrumLoc.T("PauseTabSkins"));
        AddTab(3, SpectrumLoc.T("PauseTabVideo"));
        AddTab(4, SpectrumLoc.T("PauseTabAudio"));
        AddTab(5, SpectrumLoc.T("PauseTabCheats"));
        AddTab(6, SpectrumLoc.T("PauseTabRA"));
        root.Children.Add(_tabBar);
        Grid.SetRow(_tabBar, 1);

        var scroll = new ScrollViewer
        {
            MaxHeight = 420,
            Padding = new Thickness(0, 0, 10, 0),
            HorizontalScrollBarVisibility = ScrollBarVisibility.Disabled,
            VerticalScrollBarVisibility = ScrollBarVisibility.Auto
        };
        _bodyPanel = new StackPanel { Spacing = 10 };
        scroll.Content = _bodyPanel;
        root.Children.Add(scroll);
        Grid.SetRow(scroll, 2);

        // Bottom Actions
        var bottomRow = new WrapPanel { Orientation = Orientation.Horizontal, Margin = new Thickness(0, 12, 0, 0), HorizontalAlignment = HorizontalAlignment.Right };
        bottomRow.Children.Add(CreatePillButton(SpectrumLoc.T("HudRewindBtn"), "#38BDF8", () => RewindRequested?.Invoke()));
        bottomRow.Children.Add(CreatePillButton(SpectrumLoc.T("MenuReset"), "#F59E0B", () => ResetRequested?.Invoke()));
        bottomRow.Children.Add(CreatePillButton(SpectrumLoc.T("HudExitBtn"), "#EF4444", () => StopRequested?.Invoke()));
        root.Children.Add(bottomRow);
        Grid.SetRow(bottomRow, 3);

        card.Content = root;
        Child = card;
    }

    public void RefreshOverlay()
    {
        var state = StormSpectrumUiState.Instance;
        var emu = state.Emulator;
        _bannerGameTitle.Text = state.SelectedRom?.GetDisplayTitle() ?? SpectrumSystems.GetDisplayName(emu.ActiveSystem);
        var stats = emu.GetCompilerStats();
        _bannerTelemetry.Text = $"{SpectrumSystems.GetDisplayName(emu.ActiveSystem)} | {emu.ActiveEngineName} | {StormCompilerTelemetry.FormatTelemetryLine(stats)}";
        BuildTabContent(_activeTab);
    }

    private void AddTab(int idx, string title)
    {
        var lbl = new TextBlock { Text = title, FontSize = 11.5, FontWeight = FontWeight.SemiBold, Foreground = Brushes.White };
        var b = new Border
        {
            Margin = new Thickness(0, 0, 6, 6),
            Padding = new Thickness(11, 6),
            CornerRadius = new CornerRadius(8),
            BorderThickness = new Thickness(1),
            Cursor = new Cursor(StandardCursorType.Hand),
            Child = lbl
        };
        b.PointerPressed += (_, _) =>
        {
            AuroraTactileFeedbackService.Instance.PlayClick();
            _activeTab = idx;
            BuildTabContent(idx);
        };
        _tabLabels.Add(lbl);
        _tabBar.Children.Add(b);
    }

    private void UpdateTabVisuals()
    {
        for (int i = 0; i < _tabBar.Children.Count; i++)
        {
            if (_tabBar.Children[i] is Border b)
            {
                bool active = i == _activeTab;
                b.Background = active ? StormThemeBrushes.Accent : StormThemeBrushes.RowSurface;
                b.BorderBrush = active ? StormThemeBrushes.Accent : StormThemeBrushes.SubtleBorder;
            }
        }
    }

    private void BuildTabContent(int tab)
    {
        UpdateTabVisuals();
        _bodyPanel.Children.Clear();
        var state = StormSpectrumUiState.Instance;
        var s = state.Settings;
        var emu = state.Emulator;

        switch (tab)
        {
            case 0: // 10 Savestate Slots
            {
                var wrap = new WrapPanel { Orientation = Orientation.Horizontal };
                for (int i = 0; i < 10; i++)
                {
                    int slot = i;
                    string path = StormSpectrumPaths.GetSaveStateFilePath(emu.ActiveRomKey, slot);
                    bool exists = File.Exists(path);
                    var tile = new Border
                    {
                        Width = 140,
                        Margin = new Thickness(0, 0, 8, 8),
                        Padding = new Thickness(10, 8),
                        CornerRadius = new CornerRadius(10),
                        Background = StormThemeBrushes.RowSurface,
                        BorderBrush = exists ? StormThemeBrushes.Accent : StormThemeBrushes.SubtleBorder,
                        BorderThickness = new Thickness(1)
                    };
                    var st = new StackPanel { Spacing = 6 };
                    st.Children.Add(new TextBlock { Text = $"Slot {slot + 1}", FontSize = 12, FontWeight = FontWeight.Bold, Foreground = StormThemeBrushes.PrimaryText });
                    st.Children.Add(new TextBlock { Text = exists ? File.GetLastWriteTime(path).ToString("dd.MM HH:mm") : "Empty", FontSize = 10, Foreground = StormThemeBrushes.SecondaryText });
                    var btns = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 6 };
                    btns.Children.Add(CreatePillButton("Save", "#10B981", () => { SaveSlotRequested?.Invoke(slot); BuildTabContent(0); }));
                    btns.Children.Add(CreatePillButton("Load", "#3B82F6", () => LoadSlotRequested?.Invoke(slot)));
                    st.Children.Add(btns);
                    tile.Child = st;
                    wrap.Children.Add(tile);
                }
                _bodyPanel.Children.Add(wrap);
                break;
            }

            case 1: // Tape & Disk
            {
                var tape = emu.GetTapeStatus();
                _bodyPanel.Children.Add(new TextBlock
                {
                    Text = tape.Present ? $"Tape Mounted | Block {tape.CurrentBlock + 1}/{Math.Max(1, tape.TotalBlocks)}: {tape.BlockName}" : "No Tape Mounted",
                    FontSize = 12.5,
                    FontWeight = FontWeight.Bold,
                    Foreground = StormThemeBrushes.PrimaryText
                });
                var tapeRow = new WrapPanel { Orientation = Orientation.Horizontal };
                tapeRow.Children.Add(CreatePillButton("Play Tape", "#10B981", () => { emu.TapePlay(); BuildTabContent(1); }));
                tapeRow.Children.Add(CreatePillButton("Stop Tape", "#EF4444", () => { emu.TapeStop(); BuildTabContent(1); }));
                tapeRow.Children.Add(CreatePillButton("Rewind Tape", "#F59E0B", () => { emu.TapeRewind(); BuildTabContent(1); }));
                tapeRow.Children.Add(CreatePillButton("Insert Disk A...", "#8B5CF6", () => _ = PickDiskAsync(0)));
                tapeRow.Children.Add(CreatePillButton("Eject Disk A", "#64748B", () => emu.EjectDisk(0)));
                _bodyPanel.Children.Add(tapeRow);
                break;
            }

            case 2: // 3D Skins
            {
                var palettes = SpectrumConsoleSkinRenderer.GetPalettesForSystem(emu.ActiveSystem);
                var wrap = new WrapPanel { Orientation = Orientation.Horizontal };
                SpectrumConsoleSkin current = s.GetSkinForSystem(emu.ActiveSystem);

                wrap.Children.Add(CreatePillButton("None (Borderless)", current == SpectrumConsoleSkin.None ? "#10B981" : "#475569", () =>
                {
                    s.SetSkinForSystem(emu.ActiveSystem, SpectrumConsoleSkin.None);
                    state.NotifySkinOrOverlayChanged();
                    BuildTabContent(2);
                }));

                foreach (var pal in palettes)
                {
                    bool active = pal.Skin == current;
                    wrap.Children.Add(CreatePillButton(pal.DisplayName, active ? "#10B981" : "#334155", () =>
                    {
                        s.SetSkinForSystem(emu.ActiveSystem, pal.Skin);
                        state.NotifySkinOrOverlayChanged();
                        BuildTabContent(2);
                    }));
                }
                _bodyPanel.Children.Add(wrap);
                break;
            }

            case 3: // Video & STORM-Compiler JIT 0..3
            {
                var stats = emu.GetCompilerStats();
                _bodyPanel.Children.Add(new TextBlock
                {
                    Text = $"STORM-Compiler Telemetry: {StormCompilerTelemetry.FormatTelemetryLine(stats)}",
                    FontSize = 11.5,
                    FontWeight = FontWeight.SemiBold,
                    Foreground = StormThemeBrushes.Accent
                });

                var jitRow = new WrapPanel { Orientation = Orientation.Horizontal };
                foreach (StormJitMode jm in Enum.GetValues<StormJitMode>())
                {
                    bool sel = s.JitMode == jm;
                    jitRow.Children.Add(CreatePillButton($"{(int)jm}: {jm}", sel ? "#10B981" : "#334155", () =>
                    {
                        s.JitMode = jm;
                        emu.SetCompilerMode(jm);
                        state.SaveSettings();
                        BuildTabContent(3);
                    }));
                }
                _bodyPanel.Children.Add(jitRow);

                var palRow = new WrapPanel { Orientation = Orientation.Horizontal };
                foreach (StormPaletteMode pm in Enum.GetValues<StormPaletteMode>())
                {
                    bool sel = s.PaletteMode == pm;
                    palRow.Children.Add(CreatePillButton(pm.ToString(), sel ? "#06B6D4" : "#334155", () =>
                    {
                        s.PaletteMode = pm;
                        state.SaveSettings();
                        BuildTabContent(3);
                    }));
                }
                _bodyPanel.Children.Add(palRow);
                break;
            }

            case 4: // Audio AY-3-8912 / TurboSound / Covox
            {
                var ayChk = new AuroraNeonCheckBox { Label = "AY-3-8912 PSG Sound Chip", IsChecked = s.AyEnabled };
                ayChk.IsCheckedChanged += (_, v) => { s.AyEnabled = v; state.SaveSettings(); };
                _bodyPanel.Children.Add(ayChk);

                var tsChk = new AuroraNeonCheckBox { Label = "TurboSound FM (Dual AY)", IsChecked = s.TurboSoundEnabled };
                tsChk.IsCheckedChanged += (_, v) => { s.TurboSoundEnabled = v; state.SaveSettings(); };
                _bodyPanel.Children.Add(tsChk);

                var covChk = new AuroraNeonCheckBox { Label = "Covox 8-bit DAC", IsChecked = s.CovoxEnabled };
                covChk.IsCheckedChanged += (_, v) => { s.CovoxEnabled = v; state.SaveSettings(); };
                _bodyPanel.Children.Add(covChk);

                var stereoRow = new WrapPanel { Orientation = Orientation.Horizontal };
                foreach (StormAyStereoMode sm in Enum.GetValues<StormAyStereoMode>())
                {
                    stereoRow.Children.Add(CreatePillButton($"AY {sm}", s.AyStereoMode == sm ? "#10B981" : "#334155", () =>
                    {
                        s.AyStereoMode = sm;
                        state.SaveSettings();
                        BuildTabContent(4);
                    }));
                }
                _bodyPanel.Children.Add(stereoRow);
                break;
            }

            case 5: // POKEs & RAM Search
            {
                var nameBox = new TextBox { PlaceholderText = "POKE name (e.g. Infinite Lives)", Width = 200 };
                var codeBox = new TextBox { PlaceholderText = "POKE 35899,0 or 35899:0", Width = 180 };
                var addBtn = CreatePillButton("Add POKE", "#10B981", () =>
                {
                    if (!string.IsNullOrWhiteSpace(codeBox.Text))
                    {
                        state.Cheats.AddCheat(new() { Name = nameBox.Text ?? "POKE", Code = codeBox.Text.Trim(), Enabled = true }, emu.ActiveRomKey);
                        state.Cheats.ApplyToNative(emu.NativeContext, !emu.IsHardcoreMode);
                        BuildTabContent(5);
                    }
                });
                var pokeRow = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 8 };
                pokeRow.Children.Add(nameBox);
                pokeRow.Children.Add(codeBox);
                pokeRow.Children.Add(addBtn);
                _bodyPanel.Children.Add(pokeRow);

                var cheats = state.Cheats.Cheats;
                for (int i = 0; i < cheats.Count; i++)
                {
                    int idx = i;
                    var ch = cheats[i];
                    var row = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 8 };
                    var chk = new AuroraNeonCheckBox { Label = $"{ch.Name} [{ch.Code}]", IsChecked = ch.Enabled };
                    chk.IsCheckedChanged += (_, _) =>
                    {
                        state.Cheats.ToggleCheat(idx, emu.ActiveRomKey);
                        state.Cheats.ApplyToNative(emu.NativeContext, !emu.IsHardcoreMode);
                    };
                    row.Children.Add(chk);
                    row.Children.Add(CreatePillButton("Delete", "#EF4444", () =>
                    {
                        state.Cheats.RemoveCheat(idx, emu.ActiveRomKey);
                        state.Cheats.ApplyToNative(emu.NativeContext, !emu.IsHardcoreMode);
                        BuildTabContent(5);
                    }));
                    _bodyPanel.Children.Add(row);
                }

                // Quick RAM Search snapshot button
                var ramRow = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 8, Margin = new Thickness(0, 8, 0, 0) };
                ramRow.Children.Add(CreatePillButton("Reset RAM Snapshot (64K)", "#3B82F6", () =>
                {
                    if (emu.NativeContext != nint.Zero)
                    {
                        int cnt = NativeCore.storm_spectrum_mem_search_reset(emu.NativeContext, (int)_memSearchRegion, 1);
                        state.NotifyStatus($"RAM snapshot: {cnt} addresses");
                    }
                }));
                _bodyPanel.Children.Add(ramRow);
                break;
            }

            case 6: // RetroAchievements
            {
                var ra = state.RetroAchievements;
                _bodyPanel.Children.Add(new TextBlock
                {
                    Text = ra.IsLoggedIn
                        ? $"Signed in as {ra.Username} | Hash: {emu.LoadedRaHash} | Hardcore: {(emu.IsHardcoreMode ? "ON" : "OFF")}"
                        : "Sign in to RetroAchievements in the Achievements tab.",
                    FontSize = 12,
                    Foreground = StormThemeBrushes.PrimaryText,
                    TextWrapping = TextWrapping.Wrap
                });
                break;
            }
        }
    }

    private async Task PickDiskAsync(int drive)
    {
        var top = TopLevel.GetTopLevel(this);
        if (top?.StorageProvider == null) return;
        var files = await top.StorageProvider.OpenFilePickerAsync(new FilePickerOpenOptions
        {
            Title = "Insert Disk",
            AllowMultiple = false,
            FileTypeFilter = [new FilePickerFileType("Disks") { Patterns = ["*.trd", "*.scl", "*.fdi", "*.udi", "*.dsk", "*.mgt", "*.sad", "*.mdv", "*.zip"] }]
        });
        if (files.Count > 0)
        {
            string? path = files[0].TryGetLocalPath();
            if (!string.IsNullOrWhiteSpace(path))
            {
                StormSpectrumUiState.Instance.Emulator.InsertDisk(drive, path);
            }
        }
    }

    private static Border CreatePillButton(string text, string hex, Action onClick)
    {
        Color c = Color.Parse(hex);
        var b = new Border
        {
            Height = 28,
            Margin = new Thickness(0, 0, 6, 6),
            Padding = new Thickness(11, 0),
            CornerRadius = new CornerRadius(7),
            Background = new SolidColorBrush(Color.FromArgb(60, c.R, c.G, c.B)),
            BorderBrush = new SolidColorBrush(c),
            BorderThickness = new Thickness(1),
            Cursor = new Cursor(StandardCursorType.Hand),
            Child = new TextBlock { Text = text, FontSize = 11, FontWeight = FontWeight.Bold, Foreground = Brushes.White, VerticalAlignment = VerticalAlignment.Center }
        };
        b.PointerPressed += (_, e) => { e.Handled = true; onClick(); };
        return b;
    }
}
