// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using System.IO;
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
/// 1:1 STORM DS Translucent Aurora Pause & Live-Tuning Overlay (ESC).
/// Features Header + Hero Resume, 4-column Slot 1..4 Quick Save Cards,
/// 2-column Action Tiles with inline sub-views (Tape/Disk, Keyboard, 34 3D Skins,
/// Video/CRT/Shaders/FSR/3D, Audio Mixer, POKE/RAM Finder, RetroAchievements, Reset),
/// and Bottom Row (Rewind + Exit to Library).
/// </summary>
public class EmulationPauseOverlay : Border
{
    private enum PauseSubView
    {
        Main = 0,
        TapeDisk = 1,
        Skins = 2,
        Video = 3,
        Audio = 4,
        RamCheats = 5,
        RetroAchievements = 6,
        Reset = 7,
    }

    private readonly StackPanel _bodyPanel;
    private readonly TextBlock _bannerGameTitle;
    private readonly TextBlock _pausedBadgeLabel;
    private readonly TextBlock _bannerTelemetry;
    private readonly TextBlock _resumeBtnLabel;
    private readonly TextBlock _rewindBtnLabel;
    private readonly TextBlock _exitBtnLabel;

    private PauseSubView _activeSubView = PauseSubView.Main;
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
        Background = new SolidColorBrush(Color.FromArgb(200, 4, 6, 12));
        HorizontalAlignment = HorizontalAlignment.Stretch;
        VerticalAlignment = VerticalAlignment.Stretch;
        Padding = new Thickness(20, 16);

        var centerCard = new AuroraGlassCard
        {
            MaxWidth = 560,
            MaxHeight = 680,
            HorizontalAlignment = HorizontalAlignment.Stretch,
            VerticalAlignment = VerticalAlignment.Center,
            Padding = new Thickness(24, 20),
            SpotlightEnabled = true
        };

        var root = new Grid { RowDefinitions = new RowDefinitions("Auto,Auto,*,Auto") };

        // Header
        var headerRow = new Grid
        {
            ColumnDefinitions = new ColumnDefinitions("*,Auto"),
            ColumnSpacing = 12
        };
        var titleStack = new StackPanel { Spacing = 3, VerticalAlignment = VerticalAlignment.Center };
        var titleRow = new WrapPanel { Orientation = Orientation.Horizontal, VerticalAlignment = VerticalAlignment.Center };

        _bannerGameTitle = new TextBlock
        {
            Text = "STORM SPECTRUM",
            FontSize = 16,
            FontWeight = FontWeight.Bold,
            Foreground = StormThemeBrushes.PrimaryText,
            VerticalAlignment = VerticalAlignment.Center,
            Margin = new Thickness(0, 0, 8, 2)
        };
        _pausedBadgeLabel = new TextBlock
        {
            Text = SpectrumLoc.T("PauseBadge"),
            FontSize = 9.5,
            FontWeight = FontWeight.Black,
            Foreground = Brushes.White
        };
        var pausedBadge = new Border
        {
            CornerRadius = new CornerRadius(5),
            Background = new SolidColorBrush(Color.Parse("#EF4444")),
            Padding = new Thickness(7, 2),
            VerticalAlignment = VerticalAlignment.Center,
            Margin = new Thickness(0, 0, 0, 2),
            Child = _pausedBadgeLabel
        };
        titleRow.Children.Add(_bannerGameTitle);
        titleRow.Children.Add(pausedBadge);
        titleStack.Children.Add(titleRow);

        _bannerTelemetry = new TextBlock
        {
            Text = SpectrumLoc.T("PauseEscResume"),
            FontSize = 11,
            Foreground = StormThemeBrushes.SecondaryText,
            TextWrapping = TextWrapping.Wrap
        };
        titleStack.Children.Add(_bannerTelemetry);
        headerRow.Children.Add(titleStack);

        var resumeBtn = new AuroraVolumetricButton
        {
            IsHero = true,
            Height = 36,
            MinWidth = 140,
            Padding = new Thickness(14, 0)
        };
        _resumeBtnLabel = new TextBlock
        {
            Text = SpectrumLoc.T("PauseBtnResume"),
            FontSize = 12,
            FontWeight = FontWeight.Bold,
            Foreground = Brushes.White,
            VerticalAlignment = VerticalAlignment.Center
        };
        resumeBtn.Content = new StackPanel
        {
            Orientation = Orientation.Horizontal,
            Spacing = 6,
            HorizontalAlignment = HorizontalAlignment.Center,
            VerticalAlignment = VerticalAlignment.Center,
            Children =
            {
                new AuroraVectorIcon { Kind = AuroraIconKind.PlayPrism, Size = 14, VerticalAlignment = VerticalAlignment.Center },
                _resumeBtnLabel
            }
        };
        resumeBtn.Click += (_, _) => ResumeRequested?.Invoke();
        headerRow.Children.Add(resumeBtn);
        Grid.SetColumn(resumeBtn, 1);
        root.Children.Add(headerRow);

        var divider = new Border
        {
            Height = 1,
            Background = StormThemeBrushes.SubtleBorder,
            Margin = new Thickness(0, 12, 0, 12)
        };
        root.Children.Add(divider);
        Grid.SetRow(divider, 1);

        var scroll = new ScrollViewer
        {
            Padding = new Thickness(0, 0, 4, 0),
            HorizontalScrollBarVisibility = ScrollBarVisibility.Disabled,
            VerticalScrollBarVisibility = ScrollBarVisibility.Auto
        };
        _bodyPanel = new StackPanel { Spacing = 10 };
        scroll.Content = _bodyPanel;
        root.Children.Add(scroll);
        Grid.SetRow(scroll, 2);

        // Bottom Row (1:1 STORM DS: Rewind on left, Exit to Library AuroraVolumetricButton on right)
        var bottomRow = new Grid
        {
            ColumnDefinitions = new ColumnDefinitions("*,Auto"),
            Margin = new Thickness(0, 12, 0, 0)
        };

        var rewindBtn = new Button
        {
            Background = Brushes.Transparent,
            BorderThickness = new Thickness(0),
            Padding = new Thickness(2, 4),
            Cursor = new Cursor(StandardCursorType.Hand),
            VerticalAlignment = VerticalAlignment.Center
        };
        _rewindBtnLabel = new TextBlock
        {
            Text = SpectrumLoc.T("PauseBtnRewind"),
            FontSize = 11.5,
            Foreground = new SolidColorBrush(Color.Parse("#94A3B8")),
            VerticalAlignment = VerticalAlignment.Center
        };
        rewindBtn.Content = new StackPanel
        {
            Orientation = Orientation.Horizontal,
            Spacing = 6,
            Children =
            {
                new AuroraVectorIcon { Kind = AuroraIconKind.RewindVortex, Size = 15, VerticalAlignment = VerticalAlignment.Center },
                _rewindBtnLabel
            }
        };
        rewindBtn.Click += (_, _) =>
        {
            var st = StormSpectrumUiState.Instance;
            if (st.Emulator.IsHardcoreMode || !st.RetroAchievements.IsFeatureAllowedInCurrentMode("rewind"))
            {
                st.NotifyStatus(SpectrumLoc.T("RaHardcoreRewindBlocked"));
                return;
            }
            if (RewindRequested != null) RewindRequested.Invoke();
            else st.Emulator.RewindStep();
        };
        bottomRow.Children.Add(rewindBtn);

        var exitBtn = new AuroraVolumetricButton
        {
            Height = 32,
            MinWidth = 160,
            Padding = new Thickness(12, 2)
        };
        _exitBtnLabel = new TextBlock
        {
            Text = SpectrumLoc.T("PauseBtnExitLibrary"),
            FontSize = 11.5,
            FontWeight = FontWeight.SemiBold,
            Foreground = new SolidColorBrush(Color.Parse("#EF4444")),
            VerticalAlignment = VerticalAlignment.Center
        };
        exitBtn.Content = new StackPanel
        {
            Orientation = Orientation.Horizontal,
            Spacing = 6,
            HorizontalAlignment = HorizontalAlignment.Center,
            VerticalAlignment = VerticalAlignment.Center,
            Children =
            {
                new AuroraVectorIcon { Kind = AuroraIconKind.StopOctagon, Size = 13, VerticalAlignment = VerticalAlignment.Center },
                _exitBtnLabel
            }
        };
        exitBtn.Click += (_, _) =>
        {
            if (StopRequested != null) StopRequested.Invoke();
            else StormSpectrumUiState.Instance.StopEmulation();
        };
        bottomRow.Children.Add(exitBtn);
        Grid.SetColumn(exitBtn, 1);

        root.Children.Add(bottomRow);
        Grid.SetRow(bottomRow, 3);

        centerCard.Content = root;
        Child = centerCard;

        SpectrumLoc.LanguageChanged += OnLanguageChanged;
        AuroraThemeManager.Instance.ThemeChanged += OnThemeChanged;
        DetachedFromVisualTree += (_, _) =>
        {
            SpectrumLoc.LanguageChanged -= OnLanguageChanged;
            AuroraThemeManager.Instance.ThemeChanged -= OnThemeChanged;
        };
    }

    private void OnThemeChanged(AuroraThemeDefinition _) => Dispatcher.UIThread.Post(RebuildCurrentView);

    private void OnLanguageChanged(string _) => OnLocaleChanged();

    private void OnLocaleChanged()
    {
        Dispatcher.UIThread.Post(() =>
        {
            _pausedBadgeLabel.Text = SpectrumLoc.T("PauseBadge");
            _resumeBtnLabel.Text = SpectrumLoc.T("PauseBtnResume");
            _rewindBtnLabel.Text = SpectrumLoc.T("PauseBtnRewind");
            _exitBtnLabel.Text = SpectrumLoc.T("PauseBtnExitLibrary");
            RefreshHeaderTelemetry();
            RebuildCurrentView();
        });
    }

    public void RefreshOverlay()
    {
        _activeSubView = PauseSubView.Main;
        RefreshHeaderTelemetry();
        RebuildCurrentView();
    }

    private void RefreshHeaderTelemetry()
    {
        var state = StormSpectrumUiState.Instance;
        var rom = state.ActiveEmulationRom ?? state.SelectedRom;
        string sysName = SpectrumSystems.GetDisplayName(state.Emulator.ActiveSystem);
        _bannerGameTitle.Text = rom?.Title ?? sysName;

        var m = state.LastMetrics;
        string hc = state.Emulator.IsHardcoreMode ? " | HARDCORE 2x" : string.Empty;
        _bannerTelemetry.Text = $"{SpectrumLoc.T("PauseEscResume")} | {sysName} | {m.MeasuredFps:F1} FPS{hc}";
    }

    private void OpenSubView(PauseSubView view)
    {
        _activeSubView = view;
        RebuildCurrentView();
    }

    private void RebuildCurrentView()
    {
        _bodyPanel.Children.Clear();
        var state = StormSpectrumUiState.Instance;

        if (_activeSubView == PauseSubView.Main)
        {
            BuildMainPauseView(state);
            return;
        }

        string title = _activeSubView switch
        {
            PauseSubView.TapeDisk => SpectrumLoc.T("PauseTabTapeDisk"),
            PauseSubView.Skins => SpectrumLoc.T("TabSkins"),
            PauseSubView.Video => SpectrumLoc.T("TabVideo"),
            PauseSubView.Audio => SpectrumLoc.T("TabAudio"),
            PauseSubView.RamCheats => SpectrumLoc.T("PauseTabCheats"),
            PauseSubView.RetroAchievements => SpectrumLoc.T("PauseTabRA"),
            PauseSubView.Reset => SpectrumLoc.T("PauseTileResetTitle"),
            _ => string.Empty
        };
        AddSubViewBackHeader(title);

        switch (_activeSubView)
        {
            case PauseSubView.TapeDisk: BuildTapeDiskSubView(state); break;
            case PauseSubView.Skins: BuildSkinsSubView(state); break;
            case PauseSubView.Video: BuildVideoSubView(state); break;
            case PauseSubView.Audio: BuildAudioSubView(state); break;
            case PauseSubView.RamCheats: BuildRamCheatSubView(state); break;
            case PauseSubView.RetroAchievements: BuildRetroAchievementsSubView(state); break;
            case PauseSubView.Reset: BuildResetSubView(state); break;
        }
    }

    private void AddSubViewBackHeader(string title)
    {
        var bar = new Grid
        {
            ColumnDefinitions = new ColumnDefinitions("Auto,*"),
            ColumnSpacing = 12,
            Margin = new Thickness(0, 0, 0, 4)
        };

        var backBtn = CreateActionPill($"<- {SpectrumLoc.T("PauseBtnBack")}", Color.Parse("#38BDF8"), () => OpenSubView(PauseSubView.Main));
        backBtn.Margin = new Thickness(0);
        bar.Children.Add(backBtn);

        var titleLbl = new TextBlock
        {
            Text = title,
            FontSize = 13.5,
            FontWeight = FontWeight.Bold,
            Foreground = StormThemeBrushes.PrimaryText,
            VerticalAlignment = VerticalAlignment.Center,
            TextTrimming = TextTrimming.CharacterEllipsis
        };
        bar.Children.Add(titleLbl);
        Grid.SetColumn(titleLbl, 1);

        _bodyPanel.Children.Add(bar);
        _bodyPanel.Children.Add(new Border { Height = 1, Background = StormThemeBrushes.SubtleBorder });
    }

    // =========================================================================
    // Main View: 4-column Slot 1..4 Cards + 2-column 8 Action Tiles
    // =========================================================================
    private void BuildMainPauseView(StormSpectrumUiState state)
    {
        var emu = state.Emulator;
        bool hardcore = emu.IsHardcoreMode || !state.RetroAchievements.IsFeatureAllowedInCurrentMode("loadstate");

        _bodyPanel.Children.Add(new TextBlock
        {
            Text = SpectrumLoc.T("InspectorQuickSlots"),
            FontSize = 10,
            FontWeight = FontWeight.Bold,
            Foreground = StormThemeBrushes.BodyText
        });

        var slotsGrid = new UniformGrid { Columns = 4 };
        for (int i = 0; i < 4; i++)
        {
            int slot = i;
            string statePath = StormSpectrumPaths.GetSaveStateFilePath(emu.ActiveRomKey, slot);
            bool exists = !string.IsNullOrWhiteSpace(emu.ActiveRomKey) && File.Exists(statePath);

            var card = new Border
            {
                Margin = new Thickness(3),
                Padding = new Thickness(6),
                Background = StormThemeBrushes.RowSurface,
                BorderBrush = exists ? new SolidColorBrush(Color.FromArgb(110, 16, 185, 129)) : StormThemeBrushes.SubtleBorder,
                BorderThickness = new Thickness(1),
                CornerRadius = new CornerRadius(8)
            };

            var sPanel = new StackPanel { Spacing = 4 };
            sPanel.Children.Add(new TextBlock
            {
                Text = SpectrumLoc.Format("SlotNumberFmt", slot + 1),
                FontSize = 11,
                FontWeight = FontWeight.Bold,
                Foreground = StormThemeBrushes.PrimaryText,
                HorizontalAlignment = HorizontalAlignment.Center
            });

            var btnRow = new Grid { ColumnDefinitions = new ColumnDefinitions("*,*"), ColumnSpacing = 4 };
            var saveBtn = CreateMiniSlotButton(SpectrumLoc.T("SlotBtnSave"), Color.Parse("#10B981"), () =>
            {
                if (SaveSlotRequested != null) SaveSlotRequested.Invoke(slot);
                else emu.SaveState(slot);
                RebuildCurrentView();
            });
            var loadBtn = CreateMiniSlotButton(SpectrumLoc.T("SlotBtnLoad"), Color.Parse("#38BDF8"), () =>
            {
                if (emu.IsHardcoreMode || !state.RetroAchievements.IsFeatureAllowedInCurrentMode("loadstate"))
                {
                    state.NotifyStatus(SpectrumLoc.T("PauseHardcoreLoadLocked"));
                    return;
                }
                if (LoadSlotRequested != null) LoadSlotRequested.Invoke(slot);
                else emu.LoadState(slot);
                ResumeRequested?.Invoke();
            });
            if (hardcore)
            {
                loadBtn.Opacity = 0.45;
            }
            btnRow.Children.Add(saveBtn);
            btnRow.Children.Add(loadBtn);
            Grid.SetColumn(loadBtn, 1);

            sPanel.Children.Add(btnRow);
            card.Child = sPanel;
            slotsGrid.Children.Add(card);
        }
        _bodyPanel.Children.Add(slotsGrid);

        // 2-column UniformGrid of 8 clean action tiles
        var tilesGrid = new UniformGrid { Columns = 2 };
        tilesGrid.Children.Add(CreateActionTile(
            AuroraIconKind.PlayPrism,
            SpectrumLoc.T("PauseTabTapeDisk"),
            SpectrumLoc.T("PauseTileTapeDiskSub"),
            () => OpenSubView(PauseSubView.TapeDisk)));

        tilesGrid.Children.Add(CreateActionTile(
            AuroraIconKind.DualScreenLayout,
            SpectrumLoc.T("BindToggleKeyboard"),
            SpectrumLoc.T("PauseTileKeyboardSub"),
            () =>
            {
                state.Settings.VirtualKeyboardVisible = !state.Settings.VirtualKeyboardVisible;
                state.SaveAndApplySettings();
                state.NotifySkinOrOverlayChanged();
                ResumeRequested?.Invoke();
            }));

        tilesGrid.Children.Add(CreateActionTile(
            AuroraIconKind.ThemePalette,
            SpectrumLoc.T("TabSkins"),
            SpectrumLoc.T("PauseTileSkinsSub"),
            () => OpenSubView(PauseSubView.Skins)));

        tilesGrid.Children.Add(CreateActionTile(
            AuroraIconKind.ShaderPrism,
            SpectrumLoc.T("TabVideo"),
            SpectrumLoc.T("PauseTileVideoSub"),
            () => OpenSubView(PauseSubView.Video)));

        tilesGrid.Children.Add(CreateActionTile(
            AuroraIconKind.AudioWaveDsp,
            SpectrumLoc.T("TabAudio"),
            SpectrumLoc.T("PauseTileAudioSub"),
            () => OpenSubView(PauseSubView.Audio)));

        tilesGrid.Children.Add(CreateActionTile(
            AuroraIconKind.CheatMatrix,
            SpectrumLoc.T("PauseTabCheats"),
            SpectrumLoc.T("PauseTileCheatsSub"),
            () => OpenSubView(PauseSubView.RamCheats)));

        tilesGrid.Children.Add(CreateActionTile(
            AuroraIconKind.TrophyCrown,
            SpectrumLoc.T("PauseTabRA"),
            SpectrumLoc.T("PauseTileRaSub"),
            () => OpenSubView(PauseSubView.RetroAchievements)));

        tilesGrid.Children.Add(CreateActionTile(
            AuroraIconKind.ResetCycle,
            SpectrumLoc.T("PauseTileResetTitle"),
            SpectrumLoc.T("PauseTileResetSub"),
            () => OpenSubView(PauseSubView.Reset)));

        _bodyPanel.Children.Add(tilesGrid);
    }

    // =========================================================================
    // Sub-view 1: Tape & Disk Deck
    // =========================================================================
    private void BuildTapeDiskSubView(StormSpectrumUiState state)
    {
        var emu = state.Emulator;
        var tape = emu.GetTapeStatus();

        string statusLine = tape.Present
            ? SpectrumLoc.Format("TapeStatusFmt", tape.CurrentBlock + 1, Math.Max(1, tape.TotalBlocks), string.IsNullOrWhiteSpace(tape.BlockName) ? "DATA" : tape.BlockName, tape.Playing ? "PLAY" : "STOP")
            : SpectrumLoc.T("TapeNoneMounted");

        _bodyPanel.Children.Add(CreateNoticeBanner(statusLine, tape.Playing ? Color.Parse("#10B981") : Color.Parse("#38BDF8")));

        var tapeWrap = new WrapPanel { Orientation = Orientation.Horizontal };
        tapeWrap.Children.Add(CreateActionPill(SpectrumLoc.T("TapePlay"), Color.Parse("#10B981"), () => { emu.TapePlay(); RebuildCurrentView(); }));
        tapeWrap.Children.Add(CreateActionPill(SpectrumLoc.T("TapeStop"), Color.Parse("#EF4444"), () => { emu.TapeStop(); RebuildCurrentView(); }));
        tapeWrap.Children.Add(CreateActionPill(SpectrumLoc.T("TapeRewind"), Color.Parse("#F59E0B"), () => { emu.TapeRewind(); RebuildCurrentView(); }));
        if (tape.Present && tape.TotalBlocks > 1)
        {
            tapeWrap.Children.Add(CreateActionPill("< Block", Color.Parse("#38BDF8"), () =>
            {
                emu.TapeSelectBlock(Math.Max(0, tape.CurrentBlock - 1));
                RebuildCurrentView();
            }));
            tapeWrap.Children.Add(CreateActionPill("Block >", Color.Parse("#38BDF8"), () =>
            {
                emu.TapeSelectBlock(Math.Min(tape.TotalBlocks - 1, tape.CurrentBlock + 1));
                RebuildCurrentView();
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

        var deckChk = new AuroraNeonCheckBox { Label = SpectrumLoc.T("StudioShowTapeDeckChk"), IsChecked = state.Settings.TapeDeckOverlayVisible };
        deckChk.IsCheckedChanged += (_, v) => { state.Settings.TapeDeckOverlayVisible = v; state.SaveAndApplySettings(); state.NotifySkinOrOverlayChanged(); };
        _bodyPanel.Children.Add(deckChk);
    }

    // =========================================================================
    // Sub-view 3: 3D Console Skins (All 34 Skins)
    // =========================================================================
    private void BuildSkinsSubView(StormSpectrumUiState state)
    {
        var emu = state.Emulator;
        var s = state.Settings;
        var current = s.GetSkinForSystem(emu.ActiveSystem);
        var sysPalettes = SpectrumConsoleSkinRenderer.GetPalettesForSystem(emu.ActiveSystem);
        var sysSet = sysPalettes.Select(p => p.Skin).ToHashSet();

        var shellChk = new AuroraNeonCheckBox { Label = SpectrumLoc.T("SetEnable3DShell"), IsChecked = s.Enable3DConsoleShell };
        shellChk.IsCheckedChanged += (_, v) =>
        {
            s.Enable3DConsoleShell = v;
            state.SaveSettings();
            state.NotifySkinOrOverlayChanged();
            RebuildCurrentView();
        };
        _bodyPanel.Children.Add(shellChk);

        var toggles = new WrapPanel { Orientation = Orientation.Horizontal };
        var dimChk = new AuroraNeonCheckBox { Label = SpectrumLoc.T("SkinsNightDimming"), IsChecked = s.SkinNightDimming };
        dimChk.IsCheckedChanged += (_, v) => { s.SkinNightDimming = v; state.SaveAndApplySettings(); state.NotifySkinOrOverlayChanged(); };
        var vkChk = new AuroraNeonCheckBox { Label = SpectrumLoc.T("HudKeyboardBtn"), IsChecked = s.VirtualKeyboardVisible };
        vkChk.IsCheckedChanged += (_, v) => { s.VirtualKeyboardVisible = v; state.SaveAndApplySettings(); state.NotifySkinOrOverlayChanged(); };
        toggles.Children.Add(dimChk);
        toggles.Children.Add(new Border { Width = 14 });
        toggles.Children.Add(vkChk);
        _bodyPanel.Children.Add(toggles);

        _bodyPanel.Children.Add(CreateLabel(SpectrumLoc.T("PauseActiveSystemSkinsHeader")));
        var sysGrid = new WrapPanel { Orientation = Orientation.Horizontal };
        sysGrid.Children.Add(CreateMiniSkinCard(SpectrumLoc.T("SkinNone"), null, !s.Enable3DConsoleShell || current == SpectrumConsoleSkin.None, () =>
        {
            s.SetSkinForSystem(emu.ActiveSystem, SpectrumConsoleSkin.None);
            s.Enable3DConsoleShell = false;
            state.SaveSettings();
            state.NotifySkinOrOverlayChanged();
            RebuildCurrentView();
        }));
        foreach (var pal in sysPalettes)
        {
            var thumb = SpectrumConsoleSkinRenderer.RenderMiniThumbnail(pal, 136, 78);
            var pCopy = pal;
            sysGrid.Children.Add(CreateMiniSkinCard(pal.DisplayName, thumb, s.Enable3DConsoleShell && current == pal.Skin, () =>
            {
                s.SetSkinForSystem(emu.ActiveSystem, pCopy.Skin);
                s.Enable3DConsoleShell = true;
                state.SaveSettings();
                state.NotifySkinOrOverlayChanged();
                RebuildCurrentView();
            }));
        }
        _bodyPanel.Children.Add(sysGrid);

        _bodyPanel.Children.Add(CreateLabel(SpectrumLoc.T("PauseAllSkinsHeader")));
        var allGrid = new WrapPanel { Orientation = Orientation.Horizontal };
        foreach (var pal in SpectrumConsoleSkinRenderer.AllPalettes)
        {
            if (sysSet.Contains(pal.Skin)) continue;
            var thumb = SpectrumConsoleSkinRenderer.RenderMiniThumbnail(pal, 136, 78);
            var pCopy = pal;
            allGrid.Children.Add(CreateMiniSkinCard(pal.DisplayName, thumb, s.Enable3DConsoleShell && current == pal.Skin, () =>
            {
                s.SetSkinForSystem(emu.ActiveSystem, pCopy.Skin);
                s.Enable3DConsoleShell = true;
                state.SaveSettings();
                state.NotifySkinOrOverlayChanged();
                RebuildCurrentView();
            }));
        }
        _bodyPanel.Children.Add(allGrid);
    }

    private static Border CreateMiniSkinCard(string title, WriteableBitmap? preview, bool active, Action onClick)
    {
        Color acc = GetActiveAccent();
        var b = new Border
        {
            Width = 152,
            Margin = new Thickness(0, 0, 8, 8),
            Padding = new Thickness(6),
            CornerRadius = new CornerRadius(9),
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
                        Height = 72,
                        CornerRadius = new CornerRadius(6),
                        ClipToBounds = true,
                        Background = new SolidColorBrush(Color.FromRgb(12, 16, 28)),
                        Child = preview != null
                            ? new Image { Source = preview, Stretch = Stretch.UniformToFill }
                            : new TextBlock { Text = "100%", FontSize = 13, FontWeight = FontWeight.Black, Foreground = StormThemeBrushes.SecondaryText, HorizontalAlignment = HorizontalAlignment.Center, VerticalAlignment = VerticalAlignment.Center }
                    },
                    new TextBlock
                    {
                        Text = title,
                        FontSize = 10.5,
                        FontWeight = active ? FontWeight.Bold : FontWeight.SemiBold,
                        Foreground = StormThemeBrushes.PrimaryText,
                        TextTrimming = TextTrimming.CharacterEllipsis
                    }
                }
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

    // =========================================================================
    // Sub-view 4: Video, Aspect, CRT, Shaders, FSR, 3D Depth & JIT
    // =========================================================================
    private void BuildVideoSubView(StormSpectrumUiState state)
    {
        var emu = state.Emulator;
        var s = state.Settings;

        var stats = emu.GetCompilerStats();
        _bodyPanel.Children.Add(CreateNoticeBanner(
            $"STORM COMPILER: {StormCompilerTelemetry.FormatTelemetryLine(stats)}",
            Color.Parse("#38BDF8")));

        _bodyPanel.Children.Add(CreateLabel(SpectrumLoc.T("SetScaleMode")));
        var scaleRow = new WrapPanel { Orientation = Orientation.Horizontal };
        (SpectrumScaleMode Mode, string Label)[] scaleOpts =
        [
            (SpectrumScaleMode.AspectFit, SpectrumLoc.T("ScaleFit")),
            (SpectrumScaleMode.IntegerPixelPerfect, SpectrumLoc.T("ScaleInteger")),
            (SpectrumScaleMode.StretchFill, SpectrumLoc.T("ScaleStretch")),
        ];
        foreach (var opt in scaleOpts)
        {
            var mCopy = opt.Mode;
            scaleRow.Children.Add(CreateActionPill(opt.Label, s.ScaleMode == mCopy ? Color.Parse("#38BDF8") : Color.Parse("#475569"), () =>
            {
                s.ScaleMode = mCopy;
                state.SaveAndApplySettings();
                state.NotifySkinOrOverlayChanged();
                RebuildCurrentView();
            }));
        }
        _bodyPanel.Children.Add(scaleRow);

        _bodyPanel.Children.Add(CreateLabel(SpectrumLoc.T("SetVideoFilter")));
        var filterRow = new WrapPanel { Orientation = Orientation.Horizontal };
        (StormVideoFilter Filter, string Label)[] filterOpts =
        [
            (StormVideoFilter.Nearest, SpectrumLoc.T("FilterNearest")),
            (StormVideoFilter.Bilinear, SpectrumLoc.T("FilterBilinear")),
            (StormVideoFilter.LcdGrid, SpectrumLoc.T("FilterLcdGrid")),
            (StormVideoFilter.RgbSubpixel, SpectrumLoc.T("FilterRgbSubpixel")),
            (StormVideoFilter.XbrzLite, SpectrumLoc.T("FilterXbrzLite")),
            (StormVideoFilter.CrtScanlines, SpectrumLoc.T("FilterCrtScanlines")),
            (StormVideoFilter.SharpBilinear, SpectrumLoc.T("FilterSharpBilinear")),
            (StormVideoFilter.Fsr1, SpectrumLoc.T("FilterFsr1")),
            (StormVideoFilter.Fsr3, SpectrumLoc.T("FilterFsr3")),
        ];
        foreach (var opt in filterOpts)
        {
            var fCopy = opt.Filter;
            filterRow.Children.Add(CreateActionPill(opt.Label, s.VideoFilter == fCopy ? Color.Parse("#10B981") : Color.Parse("#475569"), () =>
            {
                s.VideoFilter = fCopy;
                state.SaveAndApplySettings();
                RebuildCurrentView();
            }));
        }
        _bodyPanel.Children.Add(filterRow);

        _bodyPanel.Children.Add(CreateLabel(SpectrumLoc.T("SetFsrQuality")));
        var fsrQualRow = new WrapPanel { Orientation = Orientation.Horizontal };
        string[] fsrQualLabels = [SpectrumLoc.T("FsrQualUltra"), SpectrumLoc.T("FsrQualQuality"), SpectrumLoc.T("FsrQualBalanced"), SpectrumLoc.T("FsrQualPerf")];
        for (int i = 0; i < fsrQualLabels.Length; i++)
        {
            int idx = i;
            fsrQualRow.Children.Add(CreateActionPill(fsrQualLabels[i], s.FsrQualityMode == idx ? Color.Parse("#06B6D4") : Color.Parse("#475569"), () =>
            {
                s.FsrQualityMode = idx;
                state.SaveAndApplySettings();
                RebuildCurrentView();
            }));
        }
        _bodyPanel.Children.Add(fsrQualRow);

        _bodyPanel.Children.Add(BuildMiniSlider(SpectrumLoc.T("SetFsrSharpness"), s.FsrSharpness, 0, 100, v =>
        {
            s.FsrSharpness = (int)Math.Round(v);
            state.SaveAndApplySettings();
        }));

        var fgChk = new AuroraNeonCheckBox { Label = SpectrumLoc.T("SetFrameGen"), IsChecked = s.FrameGeneration };
        fgChk.IsCheckedChanged += (_, v) => { s.FrameGeneration = v; state.SaveAndApplySettings(); };
        _bodyPanel.Children.Add(fgChk);

        _bodyPanel.Children.Add(CreateLabel(SpectrumLoc.T("SetDepth3d")));
        var depthRow = new WrapPanel { Orientation = Orientation.Horizontal };
        string[] depthLabels = [SpectrumLoc.T("Depth3dOff"), SpectrumLoc.T("Depth3dParallax"), SpectrumLoc.T("Depth3dAnaglyph"), SpectrumLoc.T("Depth3dSbs")];
        for (int i = 0; i < depthLabels.Length; i++)
        {
            int idx = i;
            depthRow.Children.Add(CreateActionPill(depthLabels[i], s.Depth3dMode == idx ? Color.Parse("#8B5CF6") : Color.Parse("#475569"), () =>
            {
                s.Depth3dMode = idx;
                state.SaveAndApplySettings();
                RebuildCurrentView();
            }));
        }
        _bodyPanel.Children.Add(depthRow);

        var depthSlider = BuildMiniSlider(SpectrumLoc.T("SetDepth3dStrength"), s.Depth3dStrength, 25, 100, v =>
        {
            s.Depth3dStrength = (int)Math.Round(v);
            state.SaveAndApplySettings();
        });
        depthSlider.IsEnabled = s.Depth3dMode != 0;
        depthSlider.Opacity = s.Depth3dMode != 0 ? 1.0 : 0.48;
        _bodyPanel.Children.Add(depthSlider);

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
                RebuildCurrentView();
            }));
        }
        _bodyPanel.Children.Add(borderRow);

        _bodyPanel.Children.Add(CreateLabel(SpectrumLoc.T("SetPaletteMode")));
        var palRow = new WrapPanel { Orientation = Orientation.Horizontal };
        foreach (StormPaletteMode pm in Enum.GetValues<StormPaletteMode>())
        {
            var pmCopy = pm;
            palRow.Children.Add(CreateActionPill(pm.ToString(), s.PaletteMode == pmCopy ? Color.Parse("#8B5CF6") : Color.Parse("#475569"), () =>
            {
                s.PaletteMode = pmCopy;
                state.SaveAndApplySettings();
                RebuildCurrentView();
            }));
        }
        _bodyPanel.Children.Add(palRow);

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
            var jmCopy = jm;
            jitRow.Children.Add(CreateActionPill($"{(int)jm}: {jmLabel}", sel ? Color.Parse("#10B981") : Color.Parse("#475569"), () =>
            {
                s.JitMode = jmCopy;
                emu.SetCompilerMode(jmCopy);
                state.SaveAndApplySettings();
                RebuildCurrentView();
            }));
        }
        _bodyPanel.Children.Add(jitRow);
    }

    // =========================================================================
    // Sub-view 5: Audio Mixer (Beeper / AY-3-8912 / TurboSound / Covox)
    // =========================================================================
    private void BuildAudioSubView(StormSpectrumUiState state)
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
            var smCopy = sm;
            stereoRow.Children.Add(CreateActionPill($"AY {sm}", s.AyStereoMode == smCopy ? Color.Parse("#10B981") : Color.Parse("#475569"), () =>
            {
                s.AyStereoMode = smCopy;
                state.SaveAndApplySettings();
                RebuildCurrentView();
            }));
        }
        _bodyPanel.Children.Add(stereoRow);
    }

    // =========================================================================
    // Sub-view 6: POKEs, Live RAM Cheat Finder & Patcher
    // =========================================================================
    private void BuildRamCheatSubView(StormSpectrumUiState state)
    {
        var emu = state.Emulator;
        if (emu.IsHardcoreMode)
        {
            _bodyPanel.Children.Add(CreateNoticeBanner(
                SpectrumLoc.T("RaHardcoreCheatsLocked"),
                Color.Parse("#EF4444")));
            return;
        }

        _bodyPanel.Children.Add(CreateLabel(SpectrumLoc.T("PausePokesTitle")));
        var nameBox = new TextBox { PlaceholderText = "POKE name", Text = _pokeNameInput, Width = 180, Margin = new Thickness(0, 0, 8, 6) };
        nameBox.TextChanged += (_, _) => _pokeNameInput = nameBox.Text ?? string.Empty;
        var codeBox = new TextBox { PlaceholderText = "POKE 35899,0 or 35899:0", Text = _pokeCodeInput, Width = 180, Margin = new Thickness(0, 0, 8, 6) };
        codeBox.TextChanged += (_, _) => _pokeCodeInput = codeBox.Text ?? string.Empty;

        var addPokeRow = new WrapPanel { Orientation = Orientation.Horizontal };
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
                RebuildCurrentView();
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
                RebuildCurrentView();
            });
            row.Children.Add(del);
            Grid.SetColumn(del, 1);
            _bodyPanel.Children.Add(row);
        }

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
        var valBox = new TextBox { PlaceholderText = "Value", Text = _ramSearchInput, Width = 92, Margin = new Thickness(0, 0, 8, 6) };
        valBox.TextChanged += (_, _) => _ramSearchInput = valBox.Text ?? string.Empty;
        var writeBox = new TextBox { PlaceholderText = "Write", Text = _ramWriteInput, Width = 92, Margin = new Thickness(0, 0, 8, 6) };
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
                    RebuildCurrentView();
                }
            });
            g.Children.Add(wBtn);
            Grid.SetColumn(wBtn, 1);
            rCard.Child = g;
            _bodyPanel.Children.Add(rCard);
        }
    }

    // =========================================================================
    // Sub-view 7: RetroAchievements
    // =========================================================================
    private void BuildRetroAchievementsSubView(StormSpectrumUiState state)
    {
        var emu = state.Emulator;
        var ra = state.RetroAchievements;
        bool hc = emu.IsHardcoreMode;

        _bodyPanel.Children.Add(CreateNoticeBanner(
            hc ? SpectrumLoc.T("RaUiModeHardcoreLong") : SpectrumLoc.T("RaUiModeCasualLong"),
            hc ? Color.Parse("#FBBF24") : Color.Parse("#38BDF8")));

        string summary = ra.IsLoggedIn
            ? $"{ra.Username} | Hash: {(string.IsNullOrWhiteSpace(emu.LoadedRaHash) ? "-" : emu.LoadedRaHash)}"
            : SpectrumLoc.T("RaNotSignedIn");
        _bodyPanel.Children.Add(new TextBlock
        {
            Text = summary,
            FontSize = 12,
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
                RefreshHeaderTelemetry();
                RebuildCurrentView();
            }));
    }

    // =========================================================================
    // Sub-view 8: Soft / Hard Reset
    // =========================================================================
    private void BuildResetSubView(StormSpectrumUiState state)
    {
        var resetGrid = new UniformGrid { Columns = 2 };
        resetGrid.Children.Add(CreateActionTile(
            AuroraIconKind.ResetCycle,
            SpectrumLoc.T("PauseBtnReset"),
            SpectrumLoc.T("PauseSoftResetDesc"),
            () =>
            {
                if (ResetRequested != null) ResetRequested.Invoke();
                else
                {
                    state.Emulator.Reset(false);
                    ResumeRequested?.Invoke();
                }
            }));
        resetGrid.Children.Add(CreateActionTile(
            AuroraIconKind.WarningAmber,
            SpectrumLoc.T("PauseBtnHardReset"),
            SpectrumLoc.T("PauseHardResetDesc"),
            () =>
            {
                state.Emulator.Reset(true);
                ResumeRequested?.Invoke();
            }));
        _bodyPanel.Children.Add(resetGrid);
    }

    private void ResetRamSearch(nint ctx)
    {
        if (ctx == nint.Zero || !NativeCore.IsAvailable) return;
        int cnt = NativeCore.storm_spectrum_mem_search_reset(ctx, (int)_ramRegion, _ramValSize);
        _ramHits.Clear();
        _ramStatusMsg = SpectrumLoc.Format("RamMatchesFmt", cnt);
        RebuildCurrentView();
    }

    private unsafe void FilterRamSearch(nint ctx, StormSearchCmp cmp)
    {
        if (ctx == nint.Zero || !NativeCore.IsAvailable) return;
        uint val = uint.TryParse(_ramSearchInput.Trim(), out uint p) ? p : 0;
        int cnt = NativeCore.storm_spectrum_mem_search_filter(ctx, (int)cmp, val);
        _ramStatusMsg = SpectrumLoc.Format("RamMatchesFmt", cnt);
        FetchRamHits(ctx);
        RebuildCurrentView();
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

    private static Color GetActiveAccent()
        => AuroraThemeManager.ResolveAccentColors(AuroraThemeManager.Instance.CurrentTheme, AuroraThemeManager.Instance.CurrentAccentOverride).Primary;

    private static Button CreateMiniSlotButton(string text, Color accent, Action onClick)
    {
        var btn = new Button
        {
            Height = 24,
            Padding = new Thickness(4, 1),
            Background = new SolidColorBrush(Color.FromArgb(45, accent.R, accent.G, accent.B)),
            BorderBrush = new SolidColorBrush(Color.FromArgb(120, accent.R, accent.G, accent.B)),
            BorderThickness = new Thickness(1),
            CornerRadius = new CornerRadius(5),
            Cursor = new Cursor(StandardCursorType.Hand),
            HorizontalAlignment = HorizontalAlignment.Stretch,
            HorizontalContentAlignment = HorizontalAlignment.Center,
            VerticalContentAlignment = VerticalAlignment.Center,
            Content = new TextBlock { Text = text, FontSize = 9.5, FontWeight = FontWeight.Bold, Foreground = StormThemeBrushes.PrimaryText }
        };
        btn.Click += (_, _) =>
        {
            AuroraTactileFeedbackService.Instance.PlayClick();
            onClick();
        };
        return btn;
    }

    private static Border CreateActionTile(AuroraIconKind icon, string title, string sub, Action onClick)
    {
        var border = new Border
        {
            Margin = new Thickness(4),
            Padding = new Thickness(8, 7),
            CornerRadius = new CornerRadius(8),
            Background = StormThemeBrushes.RowSurface,
            BorderBrush = StormThemeBrushes.SubtleBorder,
            BorderThickness = new Thickness(1),
            Cursor = new Cursor(StandardCursorType.Hand)
        };

        var row = new Grid { ColumnDefinitions = new ColumnDefinitions("Auto,*") };
        row.Children.Add(new AuroraVectorIcon
        {
            Kind = icon,
            Size = 18,
            VerticalAlignment = VerticalAlignment.Center,
            Margin = new Thickness(0, 0, 8, 0)
        });

        var textStack = new StackPanel { VerticalAlignment = VerticalAlignment.Center, Spacing = 1 };
        textStack.Children.Add(new TextBlock
        {
            Text = title,
            FontSize = 11,
            FontWeight = FontWeight.Bold,
            Foreground = StormThemeBrushes.PrimaryText,
            TextTrimming = TextTrimming.CharacterEllipsis
        });
        textStack.Children.Add(new TextBlock
        {
            Text = sub,
            FontSize = 9.5,
            Foreground = StormThemeBrushes.SecondaryText,
            TextTrimming = TextTrimming.CharacterEllipsis
        });
        row.Children.Add(textStack);
        Grid.SetColumn(textStack, 1);

        border.Child = row;
        border.PointerPressed += (_, e) =>
        {
            e.Handled = true;
            AuroraTactileFeedbackService.Instance.PlayClick();
            onClick();
        };
        return border;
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
                new TextBlock { Text = label, FontSize = 11.5, Foreground = StormThemeBrushes.PrimaryText, MinWidth = 140, VerticalAlignment = VerticalAlignment.Center },
                sl,
                valText
            }
        };
    }

    private static Border CreateActionPill(string text, Color c, Action onClick)
    {
        var b = new Border
        {
            Height = 29,
            Margin = new Thickness(0, 0, 6, 6),
            Padding = new Thickness(11, 0),
            CornerRadius = new CornerRadius(8),
            Background = new SolidColorBrush(Color.FromArgb(52, c.R, c.G, c.B)),
            BorderBrush = new SolidColorBrush(Color.FromArgb(150, c.R, c.G, c.B)),
            BorderThickness = new Thickness(1),
            Cursor = new Cursor(StandardCursorType.Hand),
            Child = new TextBlock
            {
                Text = text,
                FontSize = 11,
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
