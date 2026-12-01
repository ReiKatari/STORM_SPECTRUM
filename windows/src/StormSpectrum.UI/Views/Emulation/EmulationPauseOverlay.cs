// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using System.IO;
using System.Linq;
using Avalonia;
using Avalonia.Controls;
using Avalonia.Controls.Primitives;
using Avalonia.Input;
using Avalonia.Layout;
using Avalonia.Media;
using Avalonia.Media.Imaging;
using Avalonia.Platform.Storage;
using Avalonia.Threading;
using Storm.AuroraFluid.Kit.Controls;
using Storm.AuroraFluid.Kit.Icons;
using Storm.AuroraFluid.Kit.Services;
using Storm.AuroraFluid.Kit.Themes;
using StormSpectrum.Core.Configuration;
using StormSpectrum.Core.Localization;
using StormSpectrum.Core.Native;
using StormSpectrum.Core.Paths;
using StormSpectrum.Core.Subsystems;
using StormSpectrum.Core.Systems;
using StormSpectrum.UI.Common;

namespace StormSpectrum.UI.Views.Emulation;

/// <summary>
/// Full STORM DS In-Game Quick Pause & Live Tuning Overlay:
/// 0: Savestate Slots (10 PNG thumbnail slots)
/// 1: Tape & Disk Manager
/// 2: 3D Hardware Skins & Overlays
/// 3: Video & STORM COMPILER JIT 0..3 Telemetry
/// 4: Audio AY-3-8912 / TurboSound / Covox
/// 5: POKEs, Live RAM Cheat Finder & Patcher
/// 6: RetroAchievements Session
/// </summary>
public class EmulationPauseOverlay : Border
{
    private readonly StackPanel _bodyPanel;
    private readonly WrapPanel _tabBar;
    private readonly TextBlock _bannerGameTitle;
    private readonly TextBlock _pausedBadgeLabel;
    private readonly TextBlock _bannerTelemetry;
    private readonly TextBlock _resumeBtnLabel;
    private readonly List<(int Index, Border Card, TextBlock Label, Func<string> TextFactory)> _tabs = [];

    private int _activeTab;
    private StormMemoryRegion _ramRegion = StormMemoryRegion.MainRam;
    private int _ramValSize = 1;
    private string _ramSearchInput = "3";
    private string _ramWriteInput = "99";
    private string _ramStatusMsg = string.Empty;
    private List<(uint Addr, uint Val)> _ramHits = [];
    private string _pokeNameInput = string.Empty;
    private string _pokeCodeInput = string.Empty;

    public event Action? ResumeRequested;
    public event Action? StopRequested;
    public event Action<int>? SaveSlotRequested;
    public event Action<int>? LoadSlotRequested;
    public event Action? RewindRequested;
    public event Action? ResetRequested;

    public EmulationPauseOverlay()
    {
        Background = new SolidColorBrush(Color.FromArgb(222, 7, 10, 18));
        HorizontalAlignment = HorizontalAlignment.Stretch;
        VerticalAlignment = VerticalAlignment.Stretch;
        Padding = new Thickness(24, 16);

        var card = new AuroraGlassCard
        {
            MaxWidth = 840,
            MaxHeight = 680,
            HorizontalAlignment = HorizontalAlignment.Stretch,
            VerticalAlignment = VerticalAlignment.Center,
            Padding = new Thickness(22, 18),
            SpotlightEnabled = true
        };

        var root = new Grid { RowDefinitions = new RowDefinitions("Auto,Auto,*,Auto") };

        // Header
        var header = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto"), ColumnSpacing = 12, Margin = new Thickness(0, 0, 0, 10) };
        var titleStack = new StackPanel { Spacing = 4 };
        var titleRow = new WrapPanel { Orientation = Orientation.Horizontal, VerticalAlignment = VerticalAlignment.Center };
        _bannerGameTitle = new TextBlock
        {
            Text = "STORM SPECTRUM",
            FontSize = 17,
            FontWeight = FontWeight.Black,
            Foreground = StormThemeBrushes.PrimaryText,
            VerticalAlignment = VerticalAlignment.Center,
            Margin = new Thickness(0, 0, 10, 2)
        };
        _pausedBadgeLabel = new TextBlock
        {
            Text = SpectrumLoc.T("PauseBadge"),
            FontSize = 10,
            FontWeight = FontWeight.Black,
            Foreground = Brushes.White
        };
        var pausedBadge = new Border
        {
            CornerRadius = new CornerRadius(6),
            Background = new SolidColorBrush(Color.Parse("#EF4444")),
            Padding = new Thickness(8, 2),
            VerticalAlignment = VerticalAlignment.Center,
            Child = _pausedBadgeLabel
        };
        titleRow.Children.Add(_bannerGameTitle);
        titleRow.Children.Add(pausedBadge);
        titleStack.Children.Add(titleRow);

        _bannerTelemetry = new TextBlock
        {
            Text = SpectrumLoc.T("PauseEscResume"),
            FontSize = 11.5,
            Foreground = StormThemeBrushes.SecondaryText,
            TextWrapping = TextWrapping.Wrap
        };
        titleStack.Children.Add(_bannerTelemetry);
        header.Children.Add(titleStack);

        var resumeBtn = new AuroraVolumetricButton { IsHero = true, Height = 36, MinWidth = 140, Padding = new Thickness(16, 0) };
        _resumeBtnLabel = new TextBlock
        {
            Text = SpectrumLoc.T("PauseBtnResume"),
            FontSize = 12.5,
            FontWeight = FontWeight.Bold,
            Foreground = Brushes.White,
            HorizontalAlignment = HorizontalAlignment.Center,
            VerticalAlignment = VerticalAlignment.Center
        };
        resumeBtn.Content = _resumeBtnLabel;
        resumeBtn.Click += (_, _) => ResumeRequested?.Invoke();
        header.Children.Add(resumeBtn);
        Grid.SetColumn(resumeBtn, 1);
        root.Children.Add(header);

        // Tabs (WrapPanel - zero horizontal scrolling)
        _tabBar = new WrapPanel { Orientation = Orientation.Horizontal, Margin = new Thickness(0, 0, 0, 10) };
        AddTab(0, () => SpectrumLoc.T("PauseTabSlots"));
        AddTab(1, () => SpectrumLoc.T("PauseTabTapeDisk"));
        AddTab(2, () => SpectrumLoc.T("PauseTabSkins"));
        AddTab(3, () => SpectrumLoc.T("PauseTabVideo"));
        AddTab(4, () => SpectrumLoc.T("PauseTabAudio"));
        AddTab(5, () => SpectrumLoc.T("PauseTabRam"));
        AddTab(6, () => "RetroAchievements");
        root.Children.Add(_tabBar);
        Grid.SetRow(_tabBar, 1);

        var scroll = new ScrollViewer
        {
            Padding = new Thickness(0, 0, 10, 0),
            HorizontalScrollBarVisibility = ScrollBarVisibility.Disabled,
            VerticalScrollBarVisibility = ScrollBarVisibility.Auto
        };
        _bodyPanel = new StackPanel { Spacing = 10 };
        scroll.Content = _bodyPanel;
        root.Children.Add(scroll);
        Grid.SetRow(scroll, 2);

        // Bottom Action Bar
        var bottom = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto"), Margin = new Thickness(0, 12, 0, 0), ColumnSpacing = 8 };
        var leftBottom = new WrapPanel { Orientation = Orientation.Horizontal, VerticalAlignment = VerticalAlignment.Center };

        var rwBtn = CreateActionPill(SpectrumLoc.T("PauseBtnRewind"), Color.Parse("#38BDF8"), () =>
        {
            if (StormSpectrumUiState.Instance.Emulator.IsHardcoreMode)
            {
                StormSpectrumUiState.Instance.NotifyStatus(SpectrumLoc.T("RaHardcoreRewindBlocked"));
                return;
            }
            if (RewindRequested != null) RewindRequested.Invoke();
            else StormSpectrumUiState.Instance.Emulator.RewindStep();
        });
        leftBottom.Children.Add(rwBtn);

        var resetBtn = CreateActionPill(SpectrumLoc.T("PauseBtnReset"), Color.Parse("#F59E0B"), () =>
        {
            if (ResetRequested != null) ResetRequested.Invoke();
            else
            {
                StormSpectrumUiState.Instance.Emulator.Reset(false);
                ResumeRequested?.Invoke();
            }
        });
        leftBottom.Children.Add(resetBtn);

        var hardResetBtn = CreateActionPill(SpectrumLoc.T("PauseBtnHardReset"), Color.Parse("#D97706"), () =>
        {
            StormSpectrumUiState.Instance.Emulator.Reset(true);
            ResumeRequested?.Invoke();
        });
        leftBottom.Children.Add(hardResetBtn);

        bottom.Children.Add(leftBottom);

        var stopBtn = CreateActionPill(SpectrumLoc.T("PauseBtnStop"), Color.Parse("#EF4444"), () =>
        {
            if (StopRequested != null) StopRequested.Invoke();
            else StormSpectrumUiState.Instance.StopEmulation();
        });
        bottom.Children.Add(stopBtn);
        Grid.SetColumn(stopBtn, 1);
        root.Children.Add(bottom);
        Grid.SetRow(bottom, 3);

        card.Content = root;
        Child = card;

        SpectrumLoc.LanguageChanged += OnLanguageChanged;
        AuroraThemeManager.Instance.ThemeChanged += OnThemeChanged;
        DetachedFromVisualTree += (_, _) =>
        {
            SpectrumLoc.LanguageChanged -= OnLanguageChanged;
            AuroraThemeManager.Instance.ThemeChanged -= OnThemeChanged;
        };
    }

    private void OnThemeChanged(AuroraThemeDefinition _) => Dispatcher.UIThread.Post(RefreshOverlay);

    private void OnLanguageChanged(string _) => OnLocaleChanged();

    private void OnLocaleChanged()
    {
        Dispatcher.UIThread.Post(() =>
        {
            _pausedBadgeLabel.Text = SpectrumLoc.T("PauseBadge");
            _resumeBtnLabel.Text = SpectrumLoc.T("PauseBtnResume");
            foreach (var t in _tabs) t.Label.Text = t.TextFactory();
            RefreshOverlay();
        });
    }

    public void RefreshOverlay()
    {
        var state = StormSpectrumUiState.Instance;
        var rom = state.ActiveEmulationRom ?? state.SelectedRom;
        string sysName = SpectrumSystems.GetDisplayName(state.Emulator.ActiveSystem);
        _bannerGameTitle.Text = rom?.Title ?? sysName;

        var m = state.LastMetrics;
        string hc = state.Emulator.IsHardcoreMode ? " | HARDCORE 2x" : string.Empty;
        string engName = string.IsNullOrWhiteSpace(state.Emulator.ActiveEngineName) ||
                         !state.Emulator.ActiveEngineName.Contains("STORM", StringComparison.OrdinalIgnoreCase)
            ? "STORM CORE"
            : state.Emulator.ActiveEngineName.Trim();
        _bannerTelemetry.Text = $"{SpectrumLoc.T("PauseEscResume")} | {sysName} ({engName}) | {m.MeasuredFps:F1} FPS | {m.Compiler.EstimatedMhz:F1} MHz{hc}";

        UpdateTabVisuals();
        BuildTabContent(_activeTab);
    }

    private void AddTab(int idx, Func<string> textFactory)
    {
        var lbl = new TextBlock
        {
            Text = textFactory(),
            FontSize = 11.5,
            FontWeight = FontWeight.Bold,
            Foreground = StormThemeBrushes.SecondaryText
        };
        var tab = new Border
        {
            Margin = new Thickness(0, 0, 6, 6),
            Padding = new Thickness(12, 6),
            CornerRadius = new CornerRadius(9),
            BorderThickness = new Thickness(1),
            Cursor = new Cursor(StandardCursorType.Hand),
            Child = lbl
        };
        tab.PointerPressed += (_, e) =>
        {
            e.Handled = true;
            AuroraTactileFeedbackService.Instance.PlayClick();
            _activeTab = idx;
            UpdateTabVisuals();
            BuildTabContent(idx);
        };
        _tabs.Add((idx, tab, lbl, textFactory));
        _tabBar.Children.Add(tab);
    }

    private static Color GetActiveAccent()
        => AuroraThemeManager.ResolveAccentColors(AuroraThemeManager.Instance.CurrentTheme, AuroraThemeManager.Instance.CurrentAccentOverride).Primary;

    private void UpdateTabVisuals()
    {
        Color acc = GetActiveAccent();
        foreach (var (idx, card, lbl, _) in _tabs)
        {
            bool active = idx == _activeTab;
            card.Background = active ? new SolidColorBrush(Color.FromArgb(46, acc.R, acc.G, acc.B)) : StormThemeBrushes.RowSurface;
            card.BorderBrush = active ? new SolidColorBrush(Color.FromArgb(165, acc.R, acc.G, acc.B)) : StormThemeBrushes.SubtleBorder;
            lbl.Foreground = active ? StormThemeBrushes.PrimaryText : StormThemeBrushes.SecondaryText;
        }
    }

    private void BuildTabContent(int tab)
    {
        _bodyPanel.Children.Clear();
        var state = StormSpectrumUiState.Instance;
        var emu = state.Emulator;
        var s = state.Settings;

        switch (tab)
        {
            case 0: BuildSlotsTab(state); break;
            case 1: BuildTapeDiskTab(state); break;
            case 2: BuildSkinsTab(state); break;
            case 3: BuildVideoJitTab(state); break;
            case 4: BuildAudioTab(state); break;
            case 5: BuildRamCheatTab(state); break;
            case 6: BuildRetroAchievementsTab(state); break;
        }
    }

    // =========================================================================
    // Tab 0: 10 Savestate Slots with PNG Previews
    // =========================================================================
    private void BuildSlotsTab(StormSpectrumUiState state)
    {
        var emu = state.Emulator;
        if (emu.IsHardcoreMode)
        {
            _bodyPanel.Children.Add(CreateNoticeBanner(
                SpectrumLoc.T("PauseHardcoreLoadLocked"),
                Color.Parse("#F59E0B")));
        }

        var grid = new UniformGrid { Columns = 2 };
        for (int slot = 0; slot < 10; slot++)
        {
            int slotNum = slot;
            string statePath = StormSpectrumPaths.GetSaveStateFilePath(emu.ActiveRomKey, slotNum);
            string previewPath = StormSpectrumPaths.GetSaveStateThumbnailPath(emu.ActiveRomKey, slotNum);
            bool exists = File.Exists(statePath);

            var row = new Grid { ColumnDefinitions = new ColumnDefinitions("72,*,Auto"), ColumnSpacing = 10 };
            var thumbBorder = new Border
            {
                Width = 72,
                Height = 52,
                CornerRadius = new CornerRadius(7),
                ClipToBounds = true,
                Background = StormThemeBrushes.CardSurface,
                BorderBrush = StormThemeBrushes.SubtleBorder,
                BorderThickness = new Thickness(1)
            };
            if (File.Exists(previewPath))
            {
                try
                {
                    using var fs = File.OpenRead(previewPath);
                    thumbBorder.Child = new Image { Source = new Bitmap(fs), Stretch = Stretch.UniformToFill };
                }
                catch { }
            }
            else
            {
                thumbBorder.Child = new TextBlock
                {
                    Text = $"#{slotNum}",
                    FontSize = 13,
                    FontWeight = FontWeight.Black,
                    Foreground = StormThemeBrushes.SecondaryText,
                    HorizontalAlignment = HorizontalAlignment.Center,
                    VerticalAlignment = VerticalAlignment.Center
                };
            }
            row.Children.Add(thumbBorder);

            string infoText = exists
                ? $"{File.GetLastWriteTime(statePath):dd.MM HH:mm:ss} ({new FileInfo(statePath).Length / 1024.0:F0} KB)"
                : SpectrumLoc.T("SlotEmpty");
            var meta = new StackPanel
            {
                Spacing = 2,
                VerticalAlignment = VerticalAlignment.Center,
                Children =
                {
                    new TextBlock { Text = SpectrumLoc.Format("SlotTitleFmt", slotNum), FontSize = 12.5, FontWeight = FontWeight.Bold, Foreground = StormThemeBrushes.PrimaryText },
                    new TextBlock { Text = infoText, FontSize = 10.5, Foreground = StormThemeBrushes.SecondaryText }
                }
            };
            row.Children.Add(meta);
            Grid.SetColumn(meta, 1);

            var btns = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 6, VerticalAlignment = VerticalAlignment.Center };
            btns.Children.Add(CreateMiniBtn(SpectrumLoc.T("SlotBtnSave"), Color.Parse("#10B981"), () =>
            {
                if (SaveSlotRequested != null) SaveSlotRequested.Invoke(slotNum);
                else emu.SaveState(slotNum);
                BuildTabContent(0);
            }));
            if (exists && !emu.IsHardcoreMode)
            {
                btns.Children.Add(CreateMiniBtn(SpectrumLoc.T("SlotBtnLoad"), Color.Parse("#38BDF8"), () =>
                {
                    if (LoadSlotRequested != null) LoadSlotRequested.Invoke(slotNum);
                    else emu.LoadState(slotNum);
                    ResumeRequested?.Invoke();
                }));
            }
            row.Children.Add(btns);
            Grid.SetColumn(btns, 2);

            grid.Children.Add(new Border
            {
                Margin = new Thickness(0, 0, 8, 8),
                Padding = new Thickness(10, 8),
                CornerRadius = new CornerRadius(10),
                Background = StormThemeBrushes.RowSurface,
                BorderBrush = exists ? new SolidColorBrush(Color.FromArgb(95, 16, 185, 129)) : StormThemeBrushes.SubtleBorder,
                BorderThickness = new Thickness(1),
                Child = row
            });
        }
        _bodyPanel.Children.Add(grid);
    }

    // =========================================================================
    // Tab 1: Tape Deck & Floppy Disk Drives
    // =========================================================================
    private void BuildTapeDiskTab(StormSpectrumUiState state)
    {
        var emu = state.Emulator;
        var tape = emu.GetTapeStatus();

        string statusLine = tape.Present
            ? SpectrumLoc.Format("TapeStatusFmt", tape.CurrentBlock + 1, Math.Max(1, tape.TotalBlocks), string.IsNullOrWhiteSpace(tape.BlockName) ? "DATA" : tape.BlockName, tape.Playing ? "PLAY" : "STOP")
            : SpectrumLoc.T("TapeNoneMounted");

        _bodyPanel.Children.Add(CreateNoticeBanner(statusLine, tape.Playing ? Color.Parse("#10B981") : Color.Parse("#38BDF8")));

        var tapeWrap = new WrapPanel { Orientation = Orientation.Horizontal };
        tapeWrap.Children.Add(CreateActionPill(SpectrumLoc.T("TapePlay"), Color.Parse("#10B981"), () => { emu.TapePlay(); BuildTabContent(1); }));
        tapeWrap.Children.Add(CreateActionPill(SpectrumLoc.T("TapeStop"), Color.Parse("#EF4444"), () => { emu.TapeStop(); BuildTabContent(1); }));
        tapeWrap.Children.Add(CreateActionPill(SpectrumLoc.T("TapeRewind"), Color.Parse("#F59E0B"), () => { emu.TapeRewind(); BuildTabContent(1); }));
        if (tape.Present && tape.TotalBlocks > 1)
        {
            tapeWrap.Children.Add(CreateActionPill("< Block", Color.Parse("#38BDF8"), () =>
            {
                emu.TapeSelectBlock(Math.Max(0, tape.CurrentBlock - 1));
                BuildTabContent(1);
            }));
            tapeWrap.Children.Add(CreateActionPill("Block >", Color.Parse("#38BDF8"), () =>
            {
                emu.TapeSelectBlock(Math.Min(tape.TotalBlocks - 1, tape.CurrentBlock + 1));
                BuildTabContent(1);
            }));
        }
        _bodyPanel.Children.Add(tapeWrap);

        var diskWrap = new WrapPanel { Orientation = Orientation.Horizontal };
        diskWrap.Children.Add(CreateActionPill(SpectrumLoc.T("DiskInsertA"), Color.Parse("#8B5CF6"), () => _ = PickDiskAsync(0)));
        diskWrap.Children.Add(CreateActionPill(SpectrumLoc.T("DiskEjectA"), Color.Parse("#64748B"), () => { emu.EjectDisk(0); state.NotifyStatus("Disk A ejected"); }));
        diskWrap.Children.Add(CreateActionPill(SpectrumLoc.T("DiskInsertB"), Color.Parse("#8B5CF6"), () => _ = PickDiskAsync(1)));
        diskWrap.Children.Add(CreateActionPill(SpectrumLoc.T("DiskEjectB"), Color.Parse("#64748B"), () => { emu.EjectDisk(1); state.NotifyStatus("Disk B ejected"); }));
        _bodyPanel.Children.Add(diskWrap);

        var fastChk = new AuroraNeonCheckBox { Label = SpectrumLoc.T("SetTapeFastLoad"), IsChecked = state.Settings.TapeFastLoad };
        fastChk.IsCheckedChanged += (_, v) => { state.Settings.TapeFastLoad = v; state.SaveAndApplySettings(); };
        _bodyPanel.Children.Add(fastChk);
    }

    // =========================================================================
    // Tab 2: 3D Hardware Skins & Overlays
    // =========================================================================
    private void BuildSkinsTab(StormSpectrumUiState state)
    {
        var emu = state.Emulator;
        var s = state.Settings;
        var palettes = SpectrumConsoleSkinRenderer.GetPalettesForSystem(emu.ActiveSystem);
        var current = s.GetSkinForSystem(emu.ActiveSystem);

        var toggles = new WrapPanel { Orientation = Orientation.Horizontal };
        var vkChk = new AuroraNeonCheckBox { Label = SpectrumLoc.T("HudKeyboardBtn"), IsChecked = s.VirtualKeyboardVisible };
        vkChk.IsCheckedChanged += (_, v) => { s.VirtualKeyboardVisible = v; state.SaveAndApplySettings(); state.NotifySkinOrOverlayChanged(); };
        var tdChk = new AuroraNeonCheckBox { Label = SpectrumLoc.T("HudTapeBtn"), IsChecked = s.TapeDeckOverlayVisible };
        tdChk.IsCheckedChanged += (_, v) => { s.TapeDeckOverlayVisible = v; state.SaveAndApplySettings(); state.NotifySkinOrOverlayChanged(); };
        toggles.Children.Add(vkChk);
        toggles.Children.Add(new Border { Width = 14 });
        toggles.Children.Add(tdChk);
        _bodyPanel.Children.Add(toggles);

        var grid = new WrapPanel { Orientation = Orientation.Horizontal };
        grid.Children.Add(CreateMiniSkinCard(SpectrumLoc.T("SkinNone"), null, current == SpectrumConsoleSkin.None, () =>
        {
            s.SetSkinForSystem(emu.ActiveSystem, SpectrumConsoleSkin.None);
            state.SaveAndApplySettings();
            state.NotifySkinOrOverlayChanged();
            BuildTabContent(2);
        }));

        foreach (var pal in palettes)
        {
            var thumb = SpectrumConsoleSkinRenderer.RenderMiniThumbnail(pal, 132, 82);
            var pCopy = pal;
            grid.Children.Add(CreateMiniSkinCard(pal.DisplayName, thumb, current == pal.Skin, () =>
            {
                s.SetSkinForSystem(emu.ActiveSystem, pCopy.Skin);
                state.SaveAndApplySettings();
                state.NotifySkinOrOverlayChanged();
                BuildTabContent(2);
            }));
        }
        _bodyPanel.Children.Add(grid);
    }

    private static Border CreateMiniSkinCard(string title, WriteableBitmap? preview, bool active, Action onClick)
    {
        Color acc = GetActiveAccent();
        var b = new Border
        {
            Width = 146,
            Margin = new Thickness(0, 0, 8, 8),
            Padding = new Thickness(7),
            CornerRadius = new CornerRadius(10),
            Background = active ? new SolidColorBrush(Color.FromArgb(42, acc.R, acc.G, acc.B)) : StormThemeBrushes.RowSurface,
            BorderBrush = active ? new SolidColorBrush(acc) : StormThemeBrushes.SubtleBorder,
            BorderThickness = new Thickness(active ? 1.8 : 1),
            Cursor = new Cursor(StandardCursorType.Hand),
            Child = new StackPanel
            {
                Spacing = 5,
                Children =
                {
                    new Border
                    {
                        Height = 76,
                        CornerRadius = new CornerRadius(7),
                        ClipToBounds = true,
                        Background = new SolidColorBrush(Color.FromRgb(12, 16, 28)),
                        Child = preview != null
                            ? new Image { Source = preview, Stretch = Stretch.UniformToFill }
                            : new TextBlock { Text = "100%", FontSize = 14, FontWeight = FontWeight.Black, Foreground = StormThemeBrushes.SecondaryText, HorizontalAlignment = HorizontalAlignment.Center, VerticalAlignment = VerticalAlignment.Center }
                    },
                    new TextBlock
                    {
                        Text = title,
                        FontSize = 11,
                        FontWeight = active ? FontWeight.Bold : FontWeight.SemiBold,
                        Foreground = StormThemeBrushes.PrimaryText,
                        TextTrimming = TextTrimming.CharacterEllipsis
                    }
                }
            }
        };
        b.PointerPressed += (_, e) => { e.Handled = true; onClick(); };
        return b;
    }

    // =========================================================================
    // Tab 3: Video & STORM COMPILER JIT 0..3 Telemetry
    // =========================================================================
    private void BuildVideoJitTab(StormSpectrumUiState state)
    {
        var emu = state.Emulator;
        var s = state.Settings;

        var stats = emu.GetCompilerStats();
        _bodyPanel.Children.Add(CreateNoticeBanner(
            $"STORM COMPILER: {StormCompilerTelemetry.FormatTelemetryLine(stats)}",
            Color.Parse("#38BDF8")));

        _bodyPanel.Children.Add(CreateLabel(SpectrumLoc.T("PauseJitHeader")));
        var jitRow = new WrapPanel { Orientation = Orientation.Horizontal };
        foreach (StormJitMode jm in Enum.GetValues<StormJitMode>())
        {
            bool sel = s.JitMode == jm;
            string jmLabel = jm switch
            {
                StormJitMode.Interpreter => "Interpreter",
                StormJitMode.CachedBlock => "Cached Block",
                StormJitMode.ThreadedSuper => "Superblock",
                _ => "STORM COMPILER",
            };
            jitRow.Children.Add(CreateActionPill($"{(int)jm}: {jmLabel}", sel ? Color.Parse("#10B981") : Color.Parse("#475569"), () =>
            {
                s.JitMode = jm;
                emu.SetCompilerMode(jm);
                state.SaveAndApplySettings();
                BuildTabContent(3);
            }));
        }
        _bodyPanel.Children.Add(jitRow);

        _bodyPanel.Children.Add(CreateLabel(SpectrumLoc.T("SetBorderMode")));
        var borderRow = new WrapPanel { Orientation = Orientation.Horizontal };
        string[] borders = [SpectrumLoc.T("BorderNormal"), SpectrumLoc.T("BorderCompact"), SpectrumLoc.T("BorderNone")];
        for (int i = 0; i < 3; i++)
        {
            int idx = i;
            borderRow.Children.Add(CreateActionPill(borders[i], s.BorderMode == i ? Color.Parse("#06B6D4") : Color.Parse("#475569"), () =>
            {
                s.BorderMode = idx;
                state.SaveAndApplySettings();
                BuildTabContent(3);
            }));
        }
        _bodyPanel.Children.Add(borderRow);

        _bodyPanel.Children.Add(CreateLabel(SpectrumLoc.T("SetPaletteMode")));
        var palRow = new WrapPanel { Orientation = Orientation.Horizontal };
        foreach (StormPaletteMode pm in Enum.GetValues<StormPaletteMode>())
        {
            palRow.Children.Add(CreateActionPill(pm.ToString(), s.PaletteMode == pm ? Color.Parse("#8B5CF6") : Color.Parse("#475569"), () =>
            {
                s.PaletteMode = pm;
                state.SaveAndApplySettings();
                BuildTabContent(3);
            }));
        }
        _bodyPanel.Children.Add(palRow);

        _bodyPanel.Children.Add(CreateLabel(SpectrumLoc.T("SetVideoFilter")));
        var filterRow = new WrapPanel { Orientation = Orientation.Horizontal };
        foreach (StormVideoFilter vf in Enum.GetValues<StormVideoFilter>())
        {
            filterRow.Children.Add(CreateActionPill(vf.ToString(), s.VideoFilter == vf ? Color.Parse("#10B981") : Color.Parse("#475569"), () =>
            {
                s.VideoFilter = vf;
                state.SaveAndApplySettings();
                BuildTabContent(3);
            }));
        }
        _bodyPanel.Children.Add(filterRow);

        var fgChk = new AuroraNeonCheckBox { Label = SpectrumLoc.T("SetFrameGen"), IsChecked = s.FrameGeneration };
        fgChk.IsCheckedChanged += (_, v) => { s.FrameGeneration = v; state.SaveAndApplySettings(); };
        _bodyPanel.Children.Add(fgChk);
    }

    // =========================================================================
    // Tab 4: Audio Mixer (Beeper / AY-3-8912 / TurboSound / Covox)
    // =========================================================================
    private void BuildAudioTab(StormSpectrumUiState state)
    {
        var s = state.Settings;

        var soundChk = new AuroraNeonCheckBox { Label = SpectrumLoc.T("SetEnableSound"), IsChecked = !s.AudioMuted };
        soundChk.IsCheckedChanged += (_, v) => { s.AudioMuted = !v; state.SaveAndApplySettings(); };
        _bodyPanel.Children.Add(soundChk);

        _bodyPanel.Children.Add(BuildMiniSlider(SpectrumLoc.T("SetMasterVol"), s.MasterVolume * 100, 0, 200, v => { s.MasterVolume = (float)(v / 100.0); state.SaveAndApplySettings(); }));
        _bodyPanel.Children.Add(BuildMiniSlider(SpectrumLoc.T("SetBeeperVol"), s.BeeperVolume * 100, 0, 200, v => { s.BeeperVolume = (float)(v / 100.0); state.SaveAndApplySettings(); }));
        var ayVolSlider = BuildMiniSlider(SpectrumLoc.T("SetAyVol"), s.AyVolume * 100, 0, 200, v => { s.AyVolume = (float)(v / 100.0); state.SaveAndApplySettings(); });
        ayVolSlider.IsEnabled = s.AyEnabled;
        ayVolSlider.Opacity = s.AyEnabled ? 1.0 : 0.48;
        _bodyPanel.Children.Add(ayVolSlider);

        var stereoLabel = CreateLabel(SpectrumLoc.T("SetAyStereo"));
        var stereoRow = new WrapPanel { Orientation = Orientation.Horizontal, IsEnabled = s.AyEnabled, Opacity = s.AyEnabled ? 1.0 : 0.48 };

        var chipWrap = new WrapPanel { Orientation = Orientation.Horizontal };
        var ayChk = new AuroraNeonCheckBox { Label = "AY-3-8912 PSG", IsChecked = s.AyEnabled };
        ayChk.IsCheckedChanged += (_, v) =>
        {
            s.AyEnabled = v;
            ayVolSlider.IsEnabled = v;
            ayVolSlider.Opacity = v ? 1.0 : 0.48;
            stereoRow.IsEnabled = v;
            stereoRow.Opacity = v ? 1.0 : 0.48;
            state.SaveAndApplySettings();
        };
        var tsChk = new AuroraNeonCheckBox { Label = "TurboSound FM", IsChecked = s.TurboSoundEnabled };
        tsChk.IsCheckedChanged += (_, v) => { s.TurboSoundEnabled = v; state.SaveAndApplySettings(); };
        var covChk = new AuroraNeonCheckBox { Label = "Covox 8-bit DAC", IsChecked = s.CovoxEnabled };
        covChk.IsCheckedChanged += (_, v) => { s.CovoxEnabled = v; state.SaveAndApplySettings(); };
        chipWrap.Children.Add(ayChk);
        chipWrap.Children.Add(new Border { Width = 14 });
        chipWrap.Children.Add(tsChk);
        chipWrap.Children.Add(new Border { Width = 14 });
        chipWrap.Children.Add(covChk);
        _bodyPanel.Children.Add(chipWrap);

        _bodyPanel.Children.Add(stereoLabel);
        foreach (StormAyStereoMode sm in Enum.GetValues<StormAyStereoMode>())
        {
            stereoRow.Children.Add(CreateActionPill($"AY {sm}", s.AyStereoMode == sm ? Color.Parse("#10B981") : Color.Parse("#475569"), () =>
            {
                s.AyStereoMode = sm;
                state.SaveAndApplySettings();
                BuildTabContent(4);
            }));
        }
        _bodyPanel.Children.Add(stereoRow);
    }

    // =========================================================================
    // Tab 5: POKEs, Live RAM Cheat Finder & Patcher
    // =========================================================================
    private void BuildRamCheatTab(StormSpectrumUiState state)
    {
        var emu = state.Emulator;
        if (emu.IsHardcoreMode)
        {
            _bodyPanel.Children.Add(CreateNoticeBanner(
                SpectrumLoc.T("RaHardcoreCheatsLocked"),
                Color.Parse("#EF4444")));
            return;
        }

        // POKE Editor
        _bodyPanel.Children.Add(CreateLabel(SpectrumLoc.T("PausePokesTitle")));
        var nameBox = new TextBox { PlaceholderText = "POKE name", Text = _pokeNameInput, Width = 190 };
        nameBox.TextChanged += (_, _) => _pokeNameInput = nameBox.Text ?? string.Empty;
        var codeBox = new TextBox { PlaceholderText = "POKE 35899,0 or 35899:0", Text = _pokeCodeInput, Width = 190 };
        codeBox.TextChanged += (_, _) => _pokeCodeInput = codeBox.Text ?? string.Empty;
        var addPokeRow = new WrapPanel { Orientation = Orientation.Horizontal };
        nameBox.Margin = new Thickness(0, 0, 8, 6);
        codeBox.Margin = new Thickness(0, 0, 8, 6);
        addPokeRow.Children.Add(nameBox);
        addPokeRow.Children.Add(codeBox);
        addPokeRow.Children.Add(CreateActionPill(SpectrumLoc.T("PokeBtnAdd"), Color.Parse("#10B981"), () =>
        {
            if (!string.IsNullOrWhiteSpace(_pokeCodeInput))
            {
                state.Cheats.AddCheat(new()
                {
                    Name = string.IsNullOrWhiteSpace(_pokeNameInput) ? "POKE" : _pokeNameInput.Trim(),
                    Code = _pokeCodeInput.Trim(),
                    Enabled = true
                }, emu.ActiveRomKey);
                state.Cheats.ApplyToNative(emu.NativeContext, true);
                _pokeNameInput = string.Empty;
                _pokeCodeInput = string.Empty;
                BuildTabContent(5);
            }
        }));
        addPokeRow.Children.Add(CreateActionPill(SpectrumLoc.T("PatchBtnFile"), Color.Parse("#8B5CF6"), () => _ = ApplyPatchFileAsync()));
        _bodyPanel.Children.Add(addPokeRow);

        var cheats = state.Cheats.Cheats;
        for (int i = 0; i < cheats.Count; i++)
        {
            int idx = i;
            var ch = cheats[i];
            var row = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto"), ColumnSpacing = 8 };
            var chk = new AuroraNeonCheckBox { Label = $"{ch.Name} [{ch.Code}]", IsChecked = ch.Enabled };
            chk.IsCheckedChanged += (_, _) =>
            {
                state.Cheats.ToggleCheat(idx, emu.ActiveRomKey);
                state.Cheats.ApplyToNative(emu.NativeContext, true);
            };
            row.Children.Add(chk);
            var del = CreateMiniBtn(SpectrumLoc.T("BtnRemove"), Color.Parse("#EF4444"), () =>
            {
                state.Cheats.RemoveCheat(idx, emu.ActiveRomKey);
                state.Cheats.ApplyToNative(emu.NativeContext, true);
                BuildTabContent(5);
            });
            row.Children.Add(del);
            Grid.SetColumn(del, 1);
            _bodyPanel.Children.Add(row);
        }

        // RAM Cheat Finder
        _bodyPanel.Children.Add(CreateLabel(SpectrumLoc.T("RamFinderTitle")));
        var regRow = new WrapPanel { Orientation = Orientation.Horizontal };
        foreach (StormMemoryRegion reg in new[] { StormMemoryRegion.MainRam, StormMemoryRegion.ExtRam, StormMemoryRegion.Vram, StormMemoryRegion.SystemBus })
        {
            var rCopy = reg;
            regRow.Children.Add(CreateActionPill(reg.ToString(), _ramRegion == reg ? Color.Parse("#38BDF8") : Color.Parse("#475569"), () =>
            {
                _ramRegion = rCopy;
                ResetRamSearch(emu.NativeContext);
            }));
        }
        regRow.Children.Add(CreateActionPill("1-Byte", _ramValSize == 1 ? Color.Parse("#10B981") : Color.Parse("#475569"), () =>
        {
            _ramValSize = 1;
            ResetRamSearch(emu.NativeContext);
        }));
        regRow.Children.Add(CreateActionPill("2-Byte", _ramValSize == 2 ? Color.Parse("#10B981") : Color.Parse("#475569"), () =>
        {
            _ramValSize = 2;
            ResetRamSearch(emu.NativeContext);
        }));
        regRow.Children.Add(CreateActionPill(SpectrumLoc.T("RamBtnReset"), Color.Parse("#F59E0B"), () => ResetRamSearch(emu.NativeContext)));
        _bodyPanel.Children.Add(regRow);

        var filterRow = new WrapPanel { Orientation = Orientation.Horizontal };
        var valBox = new TextBox { PlaceholderText = "Value", Text = _ramSearchInput, Width = 96, Margin = new Thickness(0, 0, 8, 6) };
        valBox.TextChanged += (_, _) => _ramSearchInput = valBox.Text ?? string.Empty;
        var writeBox = new TextBox { PlaceholderText = "Write", Text = _ramWriteInput, Width = 96, Margin = new Thickness(0, 0, 8, 6) };
        writeBox.TextChanged += (_, _) => _ramWriteInput = writeBox.Text ?? string.Empty;
        filterRow.Children.Add(valBox);
        filterRow.Children.Add(writeBox);
        filterRow.Children.Add(CreateActionPill("==", Color.Parse("#10B981"), () => FilterRamSearch(emu.NativeContext, StormSearchCmp.Eq)));
        filterRow.Children.Add(CreateActionPill("!=", Color.Parse("#38BDF8"), () => FilterRamSearch(emu.NativeContext, StormSearchCmp.Neq)));
        filterRow.Children.Add(CreateActionPill(">", Color.Parse("#38BDF8"), () => FilterRamSearch(emu.NativeContext, StormSearchCmp.Gt)));
        filterRow.Children.Add(CreateActionPill("<", Color.Parse("#38BDF8"), () => FilterRamSearch(emu.NativeContext, StormSearchCmp.Lt)));
        filterRow.Children.Add(CreateActionPill(SpectrumLoc.T("RamCmpChanged"), Color.Parse("#8B5CF6"), () => FilterRamSearch(emu.NativeContext, StormSearchCmp.Changed)));
        filterRow.Children.Add(CreateActionPill(SpectrumLoc.T("RamCmpIncreased"), Color.Parse("#8B5CF6"), () => FilterRamSearch(emu.NativeContext, StormSearchCmp.Increased)));
        filterRow.Children.Add(CreateActionPill(SpectrumLoc.T("RamCmpDecreased"), Color.Parse("#8B5CF6"), () => FilterRamSearch(emu.NativeContext, StormSearchCmp.Decreased)));
        _bodyPanel.Children.Add(filterRow);

        if (!string.IsNullOrWhiteSpace(_ramStatusMsg))
        {
            _bodyPanel.Children.Add(new TextBlock { Text = _ramStatusMsg, FontSize = 11.5, Foreground = StormThemeBrushes.SecondaryText });
        }

        foreach (var hit in _ramHits)
        {
            string hexAddr = $"0x{hit.Addr:X4} ({hit.Addr})";
            var rCard = new Border
            {
                Padding = new Thickness(10, 6),
                CornerRadius = new CornerRadius(8),
                Background = StormThemeBrushes.RowSurface,
                BorderBrush = StormThemeBrushes.SubtleBorder,
                BorderThickness = new Thickness(1)
            };
            var g = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto"), ColumnSpacing = 8 };
            g.Children.Add(new TextBlock
            {
                Text = $"{hexAddr}  ->  {hit.Val} (0x{hit.Val:X2})",
                FontSize = 11.5,
                FontFamily = new FontFamily("Consolas, monospace"),
                Foreground = StormThemeBrushes.PrimaryText,
                VerticalAlignment = VerticalAlignment.Center
            });
            uint addr = hit.Addr;
            var wBtn = CreateMiniBtn(SpectrumLoc.T("RamBtnWrite"), Color.Parse("#10B981"), () =>
            {
                if (WriteMemorySafe(emu.NativeContext, _ramRegion, addr, _ramWriteInput, _ramValSize, out uint written))
                {
                    _ramStatusMsg = SpectrumLoc.Format("RamWroteFmt", written, hexAddr);
                    FetchRamHits(emu.NativeContext);
                    BuildTabContent(5);
                }
            });
            g.Children.Add(wBtn);
            Grid.SetColumn(wBtn, 1);
            rCard.Child = g;
            _bodyPanel.Children.Add(rCard);
        }
    }

    private void ResetRamSearch(nint ctx)
    {
        if (ctx == nint.Zero || !NativeCore.IsAvailable) return;
        int cnt = NativeCore.storm_spectrum_mem_search_reset(ctx, (int)_ramRegion, _ramValSize);
        _ramHits.Clear();
        _ramStatusMsg = SpectrumLoc.Format("RamMatchesFmt", cnt);
        BuildTabContent(5);
    }

    private unsafe void FilterRamSearch(nint ctx, StormSearchCmp cmp)
    {
        if (ctx == nint.Zero || !NativeCore.IsAvailable) return;
        uint val = uint.TryParse(_ramSearchInput.Trim(), out uint p) ? p : 0;
        int cnt = NativeCore.storm_spectrum_mem_search_filter(ctx, (int)cmp, val);
        _ramStatusMsg = SpectrumLoc.Format("RamMatchesFmt", cnt);
        FetchRamHits(ctx);
        BuildTabContent(5);
    }

    private unsafe void FetchRamHits(nint ctx)
    {
        _ramHits.Clear();
        if (ctx == nint.Zero || !NativeCore.IsAvailable) return;
        const int max = 32;
        uint* addrs = stackalloc uint[max];
        uint* vals = stackalloc uint[max];
        int n = NativeCore.storm_spectrum_mem_search_get_results(ctx, addrs, vals, max);
        for (int i = 0; i < n; i++)
            _ramHits.Add((addrs[i], vals[i]));
    }

    private static unsafe bool WriteMemorySafe(nint ctx, StormMemoryRegion region, uint addr, string input, int size, out uint value)
    {
        value = uint.TryParse(input.Trim(), out uint p) ? p : 0;
        if (ctx == nint.Zero || !NativeCore.IsAvailable) return false;
        byte[] buf = size == 2 ? [(byte)(value & 0xFF), (byte)((value >> 8) & 0xFF)] : [(byte)(value & 0xFF)];
        fixed (byte* ptr = buf)
        {
            return NativeCore.storm_spectrum_write_memory(ctx, (int)region, addr, ptr, (nuint)buf.Length) != 0;
        }
    }

    private async Task ApplyPatchFileAsync()
    {
        var top = TopLevel.GetTopLevel(this);
        if (top?.StorageProvider == null) return;
        var files = await top.StorageProvider.OpenFilePickerAsync(new FilePickerOpenOptions
        {
            Title = SpectrumLoc.T("PatchBtnFile"),
            AllowMultiple = false,
            FileTypeFilter = [new FilePickerFileType("Patches") { Patterns = ["*.ips", "*.ups", "*.bps", "*.pat"] }]
        });
        if (files.Count > 0 && files[0].TryGetLocalPath() is string path)
        {
            nint ctx = StormSpectrumUiState.Instance.Emulator.NativeContext;
            if (ctx != nint.Zero && NativeCore.IsAvailable)
            {
                int rc = NativeCore.storm_spectrum_apply_patch_file(ctx, path);
                StormSpectrumUiState.Instance.NotifyStatus(rc != 0 ? $"Patch applied: {Path.GetFileName(path)}" : "Patch failed");
            }
        }
    }

    // =========================================================================
    // Tab 6: RetroAchievements
    // =========================================================================
    private void BuildRetroAchievementsTab(StormSpectrumUiState state)
    {
        var emu = state.Emulator;
        var ra = state.RetroAchievements;
        bool hc = emu.IsHardcoreMode;

        _bodyPanel.Children.Add(CreateNoticeBanner(
            hc ? "HARDCORE MODE (2x Points) | Rewind, POKEs & State Loads locked" : "SOFTCORE MODE | Standard Achievements",
            hc ? Color.Parse("#FBBF24") : Color.Parse("#38BDF8")));

        string summary = ra.IsLoggedIn
            ? $"{ra.Username} | Hash: {(string.IsNullOrWhiteSpace(emu.LoadedRaHash) ? "-" : emu.LoadedRaHash)}"
            : SpectrumLoc.T("RaNotSignedIn");
        _bodyPanel.Children.Add(new TextBlock
        {
            Text = summary,
            FontSize = 12.5,
            FontWeight = FontWeight.SemiBold,
            Foreground = StormThemeBrushes.PrimaryText,
            TextWrapping = TextWrapping.Wrap
        });

        if (!string.IsNullOrWhiteSpace(emu.CurrentRichPresence))
        {
            _bodyPanel.Children.Add(new TextBlock
            {
                Text = emu.CurrentRichPresence,
                FontSize = 11.5,
                Foreground = new SolidColorBrush(Color.Parse("#FBBF24")),
                TextWrapping = TextWrapping.Wrap
            });
        }

        _bodyPanel.Children.Add(CreateActionPill(
            hc ? SpectrumLoc.T("RaSwitchToSoftcore") : SpectrumLoc.T("RaSwitchToHardcore"),
            hc ? Color.Parse("#38BDF8") : Color.Parse("#F59E0B"),
            () =>
            {
                state.SetHardcoreModeFromUi(!hc);
                BuildTabContent(6);
            }));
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
        if (files.Count > 0 && files[0].TryGetLocalPath() is string path)
        {
            bool ok = StormSpectrumUiState.Instance.Emulator.InsertDisk(drive, path);
            StormSpectrumUiState.Instance.NotifyStatus(ok ? $"Disk {(drive == 0 ? "A" : "B")}: {Path.GetFileName(path)}" : "Disk load error");
        }
    }

    private static TextBlock CreateLabel(string text) => new()
    {
        Text = text,
        FontSize = 11.5,
        FontWeight = FontWeight.Bold,
        Foreground = StormThemeBrushes.SecondaryText,
        Margin = new Thickness(0, 4, 0, 2)
    };

    private static Border CreateNoticeBanner(string text, Color c) => new()
    {
        Padding = new Thickness(12, 8),
        CornerRadius = new CornerRadius(10),
        Background = new SolidColorBrush(Color.FromArgb(26, c.R, c.G, c.B)),
        BorderBrush = new SolidColorBrush(Color.FromArgb(115, c.R, c.G, c.B)),
        BorderThickness = new Thickness(1),
        Child = new TextBlock { Text = text, FontSize = 11.5, FontWeight = FontWeight.SemiBold, Foreground = StormThemeBrushes.PrimaryText, TextWrapping = TextWrapping.Wrap }
    };

    private static Control BuildMiniSlider(string label, double initial, double min, double max, Action<double> onChanged)
    {
        var valText = new TextBlock { Text = $"{(int)initial}%", FontSize = 11.5, FontWeight = FontWeight.Bold, Foreground = StormThemeBrushes.PrimaryText, MinWidth = 42, TextAlignment = TextAlignment.Right };
        var sl = new AuroraVolumetricSlider { Minimum = min, Maximum = max, Value = Math.Clamp(initial, min, max), Width = 180 };
        sl.PropertyChanged += (_, e) =>
        {
            if (e.Property == RangeBase.ValueProperty)
            {
                valText.Text = $"{(int)sl.Value}%";
                onChanged(sl.Value);
            }
        };
        return new StackPanel
        {
            Orientation = Orientation.Horizontal,
            Spacing = 10,
            Children =
            {
                new TextBlock { Text = label, FontSize = 12, Foreground = StormThemeBrushes.PrimaryText, MinWidth = 140, VerticalAlignment = VerticalAlignment.Center },
                sl,
                valText
            }
        };
    }

    private static Border CreateActionPill(string text, Color c, Action onClick)
    {
        var b = new Border
        {
            Height = 30,
            Margin = new Thickness(0, 0, 6, 6),
            Padding = new Thickness(12, 0),
            CornerRadius = new CornerRadius(8),
            Background = new SolidColorBrush(Color.FromArgb(52, c.R, c.G, c.B)),
            BorderBrush = new SolidColorBrush(Color.FromArgb(150, c.R, c.G, c.B)),
            BorderThickness = new Thickness(1),
            Cursor = new Cursor(StandardCursorType.Hand),
            Child = new TextBlock
            {
                Text = text,
                FontSize = 11.5,
                FontWeight = FontWeight.Bold,
                Foreground = StormThemeBrushes.PrimaryText,
                VerticalAlignment = VerticalAlignment.Center
            }
        };
        b.PointerPressed += (_, e) =>
        {
            e.Handled = true;
            AuroraTactileFeedbackService.Instance.PlayClick();
            onClick();
        };
        return b;
    }

    private static Border CreateMiniBtn(string text, Color c, Action onClick)
    {
        var b = new Border
        {
            Padding = new Thickness(9, 4),
            CornerRadius = new CornerRadius(7),
            Background = new SolidColorBrush(Color.FromArgb(46, c.R, c.G, c.B)),
            BorderBrush = new SolidColorBrush(Color.FromArgb(145, c.R, c.G, c.B)),
            BorderThickness = new Thickness(1),
            Cursor = new Cursor(StandardCursorType.Hand),
            Child = new TextBlock { Text = text, FontSize = 10.5, FontWeight = FontWeight.Bold, Foreground = StormThemeBrushes.PrimaryText }
        };
        b.PointerPressed += (_, e) =>
        {
            e.Handled = true;
            AuroraTactileFeedbackService.Instance.PlayClick();
            onClick();
        };
        return b;
    }
}
