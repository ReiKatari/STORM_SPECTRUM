// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using Avalonia;
using Avalonia.Controls;
using Avalonia.Input;
using Avalonia.Layout;
using Avalonia.Media;
using Avalonia.Platform.Storage;
using Avalonia.Threading;
using Storm.AuroraFluid.Kit.Controls;
using Storm.AuroraFluid.Kit.Icons;
using Storm.AuroraFluid.Kit.Services;
using Storm.AuroraFluid.Kit.Themes;
using StormSpectrum.Core.Configuration;
using StormSpectrum.Core.Localization;
using StormSpectrum.Core.Models;
using StormSpectrum.Core.Native;
using StormSpectrum.Core.Paths;
using StormSpectrum.Core.Subsystems;
using StormSpectrum.Core.Systems;
using StormSpectrum.UI.Common;
using StormSpectrum.UI.Views.Emulation;

namespace StormSpectrum.UI.Views.Settings;

/// <summary>
/// Full 8-tab Settings View:
/// 0: STORM-Compiler (0..3) & Live JIT Telemetry, Machine/Submodel, BIOS Manager, ROM Folders
/// 1: Video, Palettes, Borders, Upscaling & Shaders
/// 2: Covers & Badges
/// 3: Audio, AY-3-8912 Stereo, TurboSound FM, Covox & DRC
/// 4: 3D Hardware Skins (34 skins across 10 systems)
/// 5: Physical Keyboard Passthrough, Virtual Keyboard, Joystick & Tape Deck
/// 6: RetroAchievements
/// 7: 9 STORM Themes, 13 Accents, 10 Fonts, 11 Languages & Dual-Mirror Updates
/// </summary>
public class SettingsView : Grid
{
    private readonly StackPanel _tabsRail;
    private readonly AuroraGlassCard _glassCard;
    private readonly ContentControl _contentPresenter;
    private readonly TextBlock _savedFeedbackText;
    private readonly List<(int Index, Border Button, TextBlock Label)> _tabButtons = [];
    private int _activeTab;
    private TextBlock? _liveTelemetryText;
    private readonly DispatcherTimer _telemetryTimer;

    public SettingsView()
    {
        Margin = new Thickness(16, 8, 16, 12);
        RowDefinitions = new RowDefinitions("Auto,*");
        ColumnDefinitions = new ColumnDefinitions("220,*");

        var topHeader = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto"), Margin = new Thickness(0, 0, 0, 10) };
        topHeader.Children.Add(new TextBlock
        {
            Text = SpectrumLoc.T("MenuSettings"),
            FontSize = 18,
            FontWeight = FontWeight.Black,
            Foreground = StormThemeBrushes.PrimaryText,
            VerticalAlignment = VerticalAlignment.Center
        });

        var topRight = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 10 };
        _savedFeedbackText = new TextBlock { FontSize = 11.5, FontWeight = FontWeight.SemiBold, Foreground = new SolidColorBrush(Color.Parse("#10B981")), VerticalAlignment = VerticalAlignment.Center, IsVisible = false };
        topRight.Children.Add(_savedFeedbackText);

        var saveBtn = new AuroraVolumetricButton
        {
            IsHero = true,
            Height = 34,
            Padding = new Thickness(14, 0),
            Content = new TextBlock { Text = SpectrumLoc.T("SaveSettingsBtn"), FontSize = 11.5, FontWeight = FontWeight.Bold, Foreground = Brushes.White, VerticalAlignment = VerticalAlignment.Center }
        };
        saveBtn.Click += (_, _) => CommitSave(showBanner: true);
        topRight.Children.Add(saveBtn);
        topHeader.Children.Add(topRight);
        Grid.SetColumn(topRight, 1);
        Children.Add(topHeader);
        Grid.SetColumnSpan(topHeader, 2);

        _tabsRail = new StackPanel { Spacing = 6, Margin = new Thickness(0, 0, 12, 0) };
        AddTab(0, AuroraIconKind.SoftwareCpu, SpectrumLoc.T("TabCompilerBios"));
        AddTab(1, AuroraIconKind.ShaderPrism, SpectrumLoc.T("TabVideo"));
        AddTab(2, AuroraIconKind.LibraryGrid, SpectrumLoc.T("TabCoversBadges"));
        AddTab(3, AuroraIconKind.AudioWaveDsp, SpectrumLoc.T("TabAudio"));
        AddTab(4, AuroraIconKind.GamepadController, SpectrumLoc.T("TabSkins"));
        AddTab(5, AuroraIconKind.TouchStylus, SpectrumLoc.T("TabInput"));
        AddTab(6, AuroraIconKind.TrophyCrown, SpectrumLoc.T("TabRA"));
        AddTab(7, AuroraIconKind.ThemePalette, SpectrumLoc.T("TabThemes"));
        Children.Add(_tabsRail);
        Grid.SetRow(_tabsRail, 1);

        _contentPresenter = new ContentControl();
        _glassCard = new AuroraGlassCard
        {
            Padding = new Thickness(18),
            SpotlightEnabled = true,
            Content = new ScrollViewer { HorizontalScrollBarVisibility = Avalonia.Controls.Primitives.ScrollBarVisibility.Disabled, Content = _contentPresenter }
        };
        Children.Add(_glassCard);
        Grid.SetRow(_glassCard, 1);
        Grid.SetColumn(_glassCard, 1);

        _telemetryTimer = new DispatcherTimer { Interval = TimeSpan.FromMilliseconds(500) };
        _telemetryTimer.Tick += (_, _) => RefreshLiveTelemetry();
        _telemetryTimer.Start();

        StormThemeBrushes.BindTheme(this, () => LoadTab(_activeTab));
        SpectrumLoc.LanguageChanged += _ => Dispatcher.UIThread.Post(() => LoadTab(_activeTab));
        LoadTab(0);
    }

    public void OpenTab(int idx)
    {
        _activeTab = Math.Clamp(idx, 0, 7);
        LoadTab(_activeTab);
    }

    private void AddTab(int idx, AuroraIconKind icon, string title)
    {
        var lbl = new TextBlock { Text = title, FontSize = 11.5, FontWeight = FontWeight.SemiBold, Foreground = StormThemeBrushes.PrimaryText, TextTrimming = TextTrimming.CharacterEllipsis, VerticalAlignment = VerticalAlignment.Center };
        var b = new Border
        {
            Padding = new Thickness(12, 9),
            CornerRadius = new CornerRadius(10),
            BorderThickness = new Thickness(1),
            Cursor = new Cursor(StandardCursorType.Hand),
            Child = new StackPanel
            {
                Orientation = Orientation.Horizontal,
                Spacing = 8,
                Children = { new AuroraVectorIcon { Kind = icon, Size = 15, VerticalAlignment = VerticalAlignment.Center }, lbl }
            }
        };
        b.PointerPressed += (_, _) =>
        {
            AuroraTactileFeedbackService.Instance.PlayClick();
            LoadTab(idx);
        };
        _tabsRail.Children.Add(b);
        _tabButtons.Add((idx, b, lbl));
    }

    private void LoadTab(int idx)
    {
        _activeTab = idx;
        foreach (var tb in _tabButtons)
        {
            bool sel = tb.Index == idx;
            tb.Button.Background = sel ? StormThemeBrushes.HoverSurface : StormThemeBrushes.RowSurface;
            tb.Button.BorderBrush = sel ? StormThemeBrushes.Accent : StormThemeBrushes.SubtleBorder;
        }

        var stack = new StackPanel { Spacing = 12 };
        var state = StormSpectrumUiState.Instance;
        var s = state.Settings;

        switch (idx)
        {
            case 0: // STORM-Compiler 0..3 & Live JIT Telemetry, Machine, BIOS, Folders
            {
                AddSectionTitle(stack, "STORM-Compiler Execution Engine (0..3) & Live JIT Telemetry");
                var jitModeNames = new[]
                {
                    "0 - Cycle-Exact Interpreter",
                    "1 - Cached Basic-Block Interpreter",
                    "2 - Threaded Superinstructions",
                    "3 - STORM-Compiler Full Native JIT (Default)"
                };
                AddComboRow(stack, "Execution Mode", jitModeNames, (int)s.JitMode, i =>
                {
                    s.JitMode = (StormJitMode)i;
                    state.Emulator.SetCompilerMode(s.JitMode);
                    CommitSave();
                });

                var turboValues = new[] { 0, 7, 14, 28, 56 };
                var turboLabels = new[] { "Native (3.5 / 7 MHz)", "7 MHz Turbo", "14 MHz Turbo", "28 MHz Z80N", "56 MHz Overdrive" };
                int turboIdx = Array.IndexOf(turboValues, s.CpuTurboMhz);
                AddComboRow(stack, "CPU Turbo Clock", turboLabels, Math.Max(0, turboIdx), i => { s.CpuTurboMhz = turboValues[i]; CommitSave(); });

                // Live JIT Telemetry Card
                var stats = state.Emulator.GetCompilerStats();
                _liveTelemetryText = new TextBlock
                {
                    Text = BuildTelemetryText(stats),
                    FontSize = 11.5,
                    FontFamily = new FontFamily("Cascadia Code, Consolas, monospace"),
                    Foreground = StormThemeBrushes.PrimaryText,
                    TextWrapping = TextWrapping.Wrap
                };
                stack.Children.Add(new Border
                {
                    Padding = new Thickness(12),
                    CornerRadius = new CornerRadius(10),
                    Background = StormThemeBrushes.RowSurface,
                    BorderBrush = StormThemeBrushes.Accent,
                    BorderThickness = new Thickness(1),
                    Child = _liveTelemetryText
                });

                AddSectionTitle(stack, "Default Machine & BIOS Directory");
                AddComboRow(stack, "Default System", SpectrumSystems.All.Select(m => m.DisplayName).ToArray(), (int)s.ActiveSystem, i =>
                {
                    s.ActiveSystem = (StormSpectrumSystem)i;
                    s.ActiveSubmodel = SpectrumSystems.GetDefaultSubmodel(s.ActiveSystem);
                    CommitSave();
                    LoadTab(0);
                });

                var activeMeta = SpectrumSystems.Get(s.ActiveSystem);
                int subIdx = Array.FindIndex(activeMeta.Submodels, m => m.Model == s.ActiveSubmodel);
                AddComboRow(stack, "Hardware Submodel", activeMeta.Submodels.Select(m => $"{m.DisplayName} ({m.CpuSpec})").ToArray(), Math.Max(0, subIdx), i =>
                {
                    s.ActiveSubmodel = activeMeta.Submodels[i].Model;
                    CommitSave();
                });

                AddSectionTitle(stack, "BIOS Directory & ROM Folders");
                var biosRow = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 8 };
                var biosTb = new TextBox { Text = s.BiosDir, Width = 380, IsReadOnly = true };
                var biosBtn = CreateBtn("Select BIOS Folder...", () => _ = PickFolderAsync(path => { s.BiosDir = path; biosTb.Text = path; CommitSave(true); }));
                biosRow.Children.Add(biosTb);
                biosRow.Children.Add(biosBtn);
                stack.Children.Add(biosRow);

                var addFolderBtn = CreateBtn("Add Media Folder to Library...", () => _ = PickFolderAsync(path =>
                {
                    if (!s.RomDirectories.Contains(path, StringComparer.OrdinalIgnoreCase)) s.RomDirectories.Add(path);
                    CommitSave(true);
                    _ = state.Library.ScanDirectoriesAsync(s.RomDirectories);
                    LoadTab(0);
                }));
                stack.Children.Add(addFolderBtn);
                foreach (string d in s.RomDirectories)
                {
                    stack.Children.Add(new TextBlock { Text = d, FontSize = 11, Foreground = StormThemeBrushes.SecondaryText });
                }

                AddToggle(stack, "Enable Rewind Buffer (16 MB)", s.RewindEnabled, v => { s.RewindEnabled = v; CommitSave(); });
                AddToggle(stack, "Show 3D Neon Boot Splash", s.Show3DBootSplash, v => { s.Show3DBootSplash = v; CommitSave(); });
                break;
            }

            case 1: // Video, Palettes & Shaders
            {
                AddSectionTitle(stack, "Video Output, CRT Palettes & Upscaling");
                AddComboRow(stack, "Border Overscan Mode", ["0 - None (Screen Only)", "1 - Normal Spectrum Border", "2 - Full Overscan"], s.BorderMode, i => { s.BorderMode = i; CommitSave(); });
                AddComboRow(stack, "Color Palette Profile", Enum.GetNames<StormPaletteMode>(), (int)s.PaletteMode, i => { s.PaletteMode = (StormPaletteMode)i; CommitSave(); });
                AddComboRow(stack, "GPU Shader Filter", Enum.GetNames<StormVideoFilter>(), (int)s.VideoFilter, i => { s.VideoFilter = (StormVideoFilter)i; CommitSave(); });
                AddComboRow(stack, "Pixel Upscaler", Enum.GetNames<StormUpscaleMode>(), (int)s.UpscaleMode, i => { s.UpscaleMode = (StormUpscaleMode)i; CommitSave(); });
                AddComboRow(stack, "Internal Scale", ["1x", "2x", "3x", "4x"], Math.Clamp(s.ResolutionScale - 1, 0, 3), i => { s.ResolutionScale = i + 1; CommitSave(); });
                AddToggle(stack, "Optical-Flow Frame Generation (100/120 FPS)", s.FrameGeneration, v => { s.FrameGeneration = v; CommitSave(); });
                break;
            }

            case 2: // Covers & Badges
            {
                AddSectionTitle(stack, "Card Badges & Cover Art");
                AddToggle(stack, "Show Platform Badge (ZX / NEXT / PENT / QL / SAM)", s.ShowPlatformBadge, v => { s.ShowPlatformBadge = v; CommitSave(); });
                AddToggle(stack, "Show Region Badge", s.ShowRegionBadge, v => { s.ShowRegionBadge = v; CommitSave(); });
                AddToggle(stack, "Show RetroAchievements Badge", s.ShowRaBadge, v => { s.ShowRaBadge = v; CommitSave(); });
                AddToggle(stack, "Fetch RetroAchievements Box Art by Media Hash", s.ShowRaCovers, v => { s.ShowRaCovers = v; CommitSave(); });
                stack.Children.Add(CreateBtn("Clear Cover Cache", () => { state.Library.ClearCoverCache(); state.NotifyStatus("Cover cache cleared"); }));
                break;
            }

            case 3: // Audio, AY-3-8912 & Covox
            {
                AddSectionTitle(stack, "Sound Chips & 48 kHz DSP");
                AddToggle(stack, "AY-3-8912 / YM2149F PSG Sound Chip", s.AyEnabled, v => { s.AyEnabled = v; CommitSave(); });
                AddComboRow(stack, "AY Stereo Channel Mixing", ["ABC (Classic)", "ACB (Spectrum +2/+3)", "Mono"], (int)s.AyStereoMode, i => { s.AyStereoMode = (StormAyStereoMode)i; CommitSave(); });
                AddToggle(stack, "TurboSound FM (Dual AY)", s.TurboSoundEnabled, v => { s.TurboSoundEnabled = v; CommitSave(); });
                AddToggle(stack, "Covox 8-bit DAC", s.CovoxEnabled, v => { s.CovoxEnabled = v; CommitSave(); });
                AddToggle(stack, "Dynamic Rate Control (Audio Sync)", s.DynamicRateControl, v => { s.DynamicRateControl = v; CommitSave(); });
                AddToggle(stack, "Mute Audio", s.AudioMuted, v => { s.AudioMuted = v; CommitSave(); });
                break;
            }

            case 4: // 3D Skins
            {
                AddSectionTitle(stack, "Per-System 3D Hardware Skins (34 Procedural Models)");
                foreach (var meta in SpectrumSystems.All)
                {
                    var sys = meta.System;
                    var palettes = SpectrumConsoleSkinRenderer.GetPalettesForSystem(sys);
                    var names = new[] { "None (Borderless)" }.Concat(palettes.Select(p => p.DisplayName)).ToArray();
                    var cur = s.GetSkinForSystem(sys);
                    int selIdx = cur == SpectrumConsoleSkin.None ? 0 : palettes.ToList().FindIndex(p => p.Skin == cur) + 1;
                    AddComboRow(stack, meta.DisplayName, names, Math.Max(0, selIdx), i =>
                    {
                        s.SetSkinForSystem(sys, i == 0 ? SpectrumConsoleSkin.None : palettes[i - 1].Skin);
                        state.NotifySkinOrOverlayChanged();
                    });
                }
                break;
            }

            case 5: // Input, Keyboard, Joystick & Tape
            {
                AddSectionTitle(stack, "Keyboard Passthrough, Virtual Keyboard, Joystick & Tape Deck");
                AddToggle(stack, "Physical Keyboard Passthrough (A-Z, 0-9, Shift->Caps, Ctrl/Alt->Symbol)", s.PhysicalKeyboardPassthrough, v => { s.PhysicalKeyboardPassthrough = v; CommitSave(); });
                AddToggle(stack, "Show On-Screen Virtual Keyboard by Default", s.VirtualKeyboardVisible, v => { s.VirtualKeyboardVisible = v; CommitSave(); });
                AddToggle(stack, "Show Tape Deck Overlay by Default", s.TapeDeckOverlayVisible, v => { s.TapeDeckOverlayVisible = v; CommitSave(); });
                AddComboRow(stack, "Joystick Interface", Enum.GetNames<StormJoystickType>(), (int)s.JoystickType, i => { s.JoystickType = (StormJoystickType)i; CommitSave(); });
                AddToggle(stack, "Tape Fast-Load Flash Trap", s.TapeFastLoad, v => { s.TapeFastLoad = v; CommitSave(); });
                AddToggle(stack, "Tape Auto-Play on Load", s.TapeAutoPlay, v => { s.TapeAutoPlay = v; CommitSave(); });
                break;
            }

            case 6: // RetroAchievements
            {
                AddSectionTitle(stack, "RetroAchievements.org Integration");
                AddToggle(stack, "Enable RetroAchievements", s.RetroAchievementsEnabled, v => { s.RetroAchievementsEnabled = v; CommitSave(); });
                AddToggle(stack, "Hardcore Mode (disables savestate load, rewind, POKEs)", s.RetroAchievementsHardcoreMode, v => { s.RetroAchievementsHardcoreMode = v; CommitSave(); });
                var userBox = new TextBox { PlaceholderText = "Username", Text = s.RetroAchievementsUsername, Width = 220 };
                var passBox = new TextBox { PlaceholderText = "Password", PasswordChar = '*', Width = 220 };
                var loginBtn = CreateBtn("Sign In", async () =>
                {
                    var res = await state.RetroAchievements.LoginAsync(userBox.Text ?? string.Empty, passBox.Text ?? string.Empty);
                    Dispatcher.UIThread.Post(() =>
                    {
                        if (res.Success)
                        {
                            s.RetroAchievementsUsername = state.RetroAchievements.Username;
                            s.RetroAchievementsToken = state.RetroAchievements.Token;
                            s.RetroAchievementsPoints = state.RetroAchievements.Points;
                            s.RetroAchievementsSoftcorePoints = state.RetroAchievements.SoftcorePoints;
                            CommitSave(true);
                        }
                        state.NotifyStatus(res.Message);
                    });
                });
                var raRow = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 8 };
                raRow.Children.Add(userBox);
                raRow.Children.Add(passBox);
                raRow.Children.Add(loginBtn);
                stack.Children.Add(raRow);
                break;
            }

            case 7: // Themes (9), Accents (13), Fonts (10), Languages (11), Dual-Mirror Updates
            {
                AddSectionTitle(stack, "Appearance: 9 Themes, 13 Accents, 10 Fonts & 11 Languages");
                var themes = AuroraThemeManager.Instance.GetAvailableThemes().ToList();
                int thIdx = themes.FindIndex(t => string.Equals(t.Id, AuroraThemeManager.Instance.CurrentTheme.Id, StringComparison.OrdinalIgnoreCase));
                AddComboRow(stack, "Theme (9)", themes.Select(t => t.DisplayName).ToArray(), Math.Max(0, thIdx), i =>
                {
                    var chosen = themes[i];
                    s.Theme = chosen.DisplayName;
                    AuroraThemeManager.Instance.ApplyTheme(chosen.Id);
                    CommitSave();
                });

                var accents = Enum.GetNames<AuroraAccentKind>();
                int acIdx = Array.IndexOf(accents, s.AccentName);
                AddComboRow(stack, "Accent Override (13 + Default)", accents, Math.Max(0, acIdx), i =>
                {
                    s.AccentName = accents[i];
                    if (Enum.TryParse<AuroraAccentKind>(s.AccentName, out var ak))
                        AuroraThemeManager.Instance.ApplyTheme(AuroraThemeManager.Instance.CurrentTheme.Id, ak);
                    CommitSave();
                });

                var fonts = Enum.GetNames<AuroraTypographyPreset>();
                int fnIdx = Array.IndexOf(fonts, s.TypographyName);
                AddComboRow(stack, "Typography Preset (10)", fonts, Math.Max(0, fnIdx), i =>
                {
                    s.TypographyName = fonts[i];
                    if (Enum.TryParse<AuroraTypographyPreset>(s.TypographyName, out var tp))
                        AuroraThemeManager.Instance.ApplyTheme(AuroraThemeManager.Instance.CurrentTheme.Id, null, tp);
                    CommitSave();
                });

                var langs = SpectrumLoc.SupportedLanguages;
                int lgIdx = langs.ToList().FindIndex(l => string.Equals(l.Code, SpectrumLoc.CurrentLanguage, StringComparison.OrdinalIgnoreCase));
                AddComboRow(stack, "Language (11)", langs.Select(l => $"{l.NativeName} ({l.Code})").ToArray(), Math.Max(0, lgIdx), i =>
                {
                    s.Language = langs[i].Code;
                    SpectrumLoc.CurrentLanguage = s.Language;
                    AuroraLocalizationService.Instance.SetLanguageCode(s.Language);
                    CommitSave(true);
                });

                AddToggle(stack, "Check for Updates Automatically on Startup", s.AutoCheckUpdates, v => { s.AutoCheckUpdates = v; CommitSave(); });
                stack.Children.Add(CreateBtn("Check for STORM SPECTRUM Updates Now", () => state.RequestUpdateCheck(manual: true)));
                break;
            }
        }

        _contentPresenter.Content = stack;
    }

    private void RefreshLiveTelemetry()
    {
        if (_activeTab != 0 || _liveTelemetryText == null || !IsVisible) return;
        var stats = StormSpectrumUiState.Instance.Emulator.GetCompilerStats();
        _liveTelemetryText.Text = BuildTelemetryText(stats);
    }

    private static string BuildTelemetryText(SpectrumCompilerSnapshot st)
    {
        double usedKb = st.CodeCacheUsedBytes / 1024.0;
        double capKb = Math.Max(1.0, st.CodeCacheCapacityBytes / 1024.0);
        return $"Mode: {st.ModeName} | Native x64 JIT: {(st.NativeJitActive ? "ACTIVE" : "Fallback")}\n" +
               $"Estimated Speed: {st.EstimatedMhz:F2} MHz | Retired Instr: {st.InstructionsRetired:N0}\n" +
               $"Blocks Compiled: {st.CompiledBlocks:N0} (Native JIT: {st.NativeJitBlocks:N0}) | Cache Hit Rate: {st.HitRatePercent:F1}%\n" +
               $"Cache Hits: {st.CacheHits:N0} | Misses: {st.CacheMisses:N0} | SMC Invalidations: {st.SmcInvalidations:N0} | RO-ROM Hits: {st.RoRomHits:N0}\n" +
               $"Code Cache Usage: {usedKb:F1} / {capKb:F0} KB";
    }

    private void CommitSave(bool showBanner = false)
    {
        StormSpectrumUiState.Instance.SaveSettings(notify: showBanner);
        if (showBanner)
        {
            _savedFeedbackText.Text = SpectrumLoc.T("SettingsSavedMsg");
            _savedFeedbackText.IsVisible = true;
            DispatcherTimer.RunOnce(() => _savedFeedbackText.IsVisible = false, TimeSpan.FromSeconds(2.5));
        }
    }

    private async Task PickFolderAsync(Action<string> onPicked)
    {
        var top = TopLevel.GetTopLevel(this);
        if (top?.StorageProvider == null) return;
        var folders = await top.StorageProvider.OpenFolderPickerAsync(new FolderPickerOpenOptions { AllowMultiple = false });
        if (folders.Count > 0)
        {
            string? path = folders[0].TryGetLocalPath();
            if (!string.IsNullOrWhiteSpace(path)) onPicked(path);
        }
    }

    private static void AddSectionTitle(StackPanel parent, string text)
    {
        parent.Children.Add(new TextBlock { Text = text, FontSize = 13, FontWeight = FontWeight.Black, Foreground = StormThemeBrushes.Accent, Margin = new Thickness(0, 4, 0, 2) });
    }

    private static void AddComboRow(StackPanel parent, string label, string[] items, int selectedIndex, Action<int> onChanged)
    {
        var row = new Grid { ColumnDefinitions = new ColumnDefinitions("260,*"), ColumnSpacing = 12 };
        row.Children.Add(new TextBlock { Text = label, FontSize = 12, Foreground = StormThemeBrushes.PrimaryText, VerticalAlignment = VerticalAlignment.Center });
        var combo = new ComboBox { ItemsSource = items, SelectedIndex = Math.Clamp(selectedIndex, 0, Math.Max(0, items.Length - 1)), HorizontalAlignment = HorizontalAlignment.Stretch };
        combo.SelectionChanged += (_, _) => { if (combo.SelectedIndex >= 0) onChanged(combo.SelectedIndex); };
        row.Children.Add(combo);
        Grid.SetColumn(combo, 1);
        parent.Children.Add(row);
    }

    private static void AddToggle(StackPanel parent, string label, bool isChecked, Action<bool> onChanged)
    {
        var chk = new AuroraNeonCheckBox { Label = label, IsChecked = isChecked };
        chk.IsCheckedChanged += (_, v) => onChanged(v);
        parent.Children.Add(chk);
    }

    private static AuroraVolumetricButton CreateBtn(string text, Action onClick)
    {
        var b = new AuroraVolumetricButton
        {
            Height = 32,
            Padding = new Thickness(12, 0),
            HorizontalAlignment = HorizontalAlignment.Left,
            Content = new TextBlock { Text = text, FontSize = 11.5, FontWeight = FontWeight.SemiBold, Foreground = Brushes.White, VerticalAlignment = VerticalAlignment.Center }
        };
        b.Click += (_, _) => onClick();
        return b;
    }
}
