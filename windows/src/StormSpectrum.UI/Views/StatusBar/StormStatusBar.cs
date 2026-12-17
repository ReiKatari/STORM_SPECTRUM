// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using Avalonia;
using Avalonia.Controls;
using Avalonia.Controls.Primitives;
using Avalonia.Input;
using Avalonia.Layout;
using Avalonia.Media;
using Avalonia.Threading;
using Storm.AuroraFluid.Kit.Controls;
using Storm.AuroraFluid.Kit.Icons;
using Storm.AuroraFluid.Kit.Services;
using Storm.AuroraFluid.Kit.Themes;
using StormSpectrum.Core.Configuration;
using StormSpectrum.Core.Localization;
using StormSpectrum.Core.Models;
using StormSpectrum.Core.Native;
using StormSpectrum.UI.Common;
using StormSpectrum.UI.Views.Emulation;

namespace StormSpectrum.UI.Views.StatusBar;

/// <summary>
/// Grouped-capsule footer status bar (36px tall) matching STORM SWITCH Gold Parity:
/// - CornerRadius=8 #StatusBarGroup capsules with interactive 24x24 section buttons + 26px status pills
/// - Right-aligned color-coded telemetry pills (Speed #34D399, FPS #38BDF8, Frametime #FBBF24, RAM #C084FC)
/// - Customize gear button with telemetry visibility toggles
/// </summary>
public class StormStatusBar : Border
{
    private readonly List<Border> _groups = [];
    private readonly List<Border> _sectionBtns = [];
    private readonly List<Border> _statusPills = [];
    private readonly List<TextBlock> _pillLabels = [];

    private readonly TextBlock _countText;
    private readonly TextBlock _engineText;
    private readonly TextBlock _gpuText;
    private readonly TextBlock _filterText;
    private readonly TextBlock _audioText;
    private readonly TextBlock _statusText;
    private readonly Border _bgUpdatePill;
    private readonly TextBlock _bgUpdateText;

    private readonly Border _speedPill;
    private readonly TextBlock _speedText;
    private readonly AuroraVectorIcon _speedIcon;

    private readonly Border _fpsPill;
    private readonly TextBlock _fpsText;
    private readonly AuroraVectorIcon _fpsIcon;

    private readonly Border _frametimePill;
    private readonly TextBlock _frametimeText;
    private readonly AuroraVectorIcon _frametimeIcon;

    private readonly Border _ramPill;
    private readonly TextBlock _ramText;
    private readonly AuroraVectorIcon _ramIcon;

    private readonly Border _customizeBtn;
    private readonly AuroraVectorIcon _customizeIcon;

    private readonly DispatcherTimer _timer;
    private long _lastMetricsPostTickMs;
    private long _notificationUntilTickMs;

    public StormStatusBar()
    {
        Height = 36;
        BorderThickness = new Thickness(0, 1, 0, 0);
        Padding = new Thickness(10, 0);

        var rootGrid = new Grid
        {
            ColumnDefinitions = new ColumnDefinitions("*,Auto"),
            VerticalAlignment = VerticalAlignment.Center
        };

        var leftScroll = new ScrollViewer
        {
            HorizontalScrollBarVisibility = ScrollBarVisibility.Hidden,
            VerticalScrollBarVisibility = ScrollBarVisibility.Disabled,
            VerticalAlignment = VerticalAlignment.Center
        };

        var leftGroups = new StackPanel
        {
            Orientation = Orientation.Horizontal,
            Spacing = 6,
            VerticalAlignment = VerticalAlignment.Center
        };

        // Group 1: Library & Emulation Cores
        _countText = CreatePillText(SpectrumLoc.FormatGamesCount(0));
        _engineText = CreatePillText(FormatEnginePillText());
        var g1 = CreateCapsuleGroup(
            CreateSectionButton(AuroraIconKind.LibraryGrid, () => StormSpectrumUiState.Instance.SetNavSection(NavSectionKind.Library)),
            CreateStatusPill(_countText, () => StormSpectrumUiState.Instance.SetNavSection(NavSectionKind.Library)),
            CreateStatusPill(_engineText, () => StormSpectrumUiState.Instance.RequestOpenSettingsWindow(4)));
        leftGroups.Children.Add(g1);

        // Group 2: Graphics Renderer & Filter
        _gpuText = CreatePillText(FormatGpuPillText());
        _filterText = CreatePillText(FormatFilterPillText());
        var g2 = CreateCapsuleGroup(
            CreateSectionButton(AuroraIconKind.VulkanFlame, () => StormSpectrumUiState.Instance.RequestOpenSettingsWindow(0)),
            CreateStatusPill(_gpuText, () => StormSpectrumUiState.Instance.RequestOpenSettingsWindow(0)),
            CreateStatusPill(_filterText, () => StormSpectrumUiState.Instance.RequestOpenSettingsWindow(0)));
        leftGroups.Children.Add(g2);

        // Group 3: Audio DSP
        _audioText = CreatePillText(FormatAudioText(null));
        var g3 = CreateCapsuleGroup(
            CreateSectionButton(AuroraIconKind.AudioWaveDsp, ToggleAudioMute),
            CreateStatusPill(_audioText, () => StormSpectrumUiState.Instance.RequestOpenSettingsWindow(1)));
        leftGroups.Children.Add(g3);

        // Group 4: Status & Updates
        _statusText = CreatePillText(SpectrumLoc.T("StatusReady"));
        _bgUpdateText = new TextBlock
        {
            Text = string.Empty,
            FontSize = 10.5,
            FontWeight = FontWeight.Bold,
            Foreground = Brushes.White,
            VerticalAlignment = VerticalAlignment.Center
        };
        _bgUpdatePill = new Border
        {
            IsVisible = false,
            Height = 24,
            Padding = new Thickness(8, 0),
            CornerRadius = new CornerRadius(7),
            Background = new SolidColorBrush(Color.Parse("#0284C7")),
            Cursor = new Cursor(StandardCursorType.Hand),
            VerticalAlignment = VerticalAlignment.Center,
            Child = _bgUpdateText
        };
        _bgUpdatePill.PointerPressed += (_, _) => StormSpectrumUiState.Instance.RequestRestoreUpdateModal();
        var g4 = CreateCapsuleGroup(
            CreateSectionButton(AuroraIconKind.ShieldVerified, () => StormSpectrumUiState.Instance.RequestOpenSettingsWindow(5)),
            CreateStatusPill(_statusText, () => StormSpectrumUiState.Instance.RequestOpenSettingsWindow(6)),
            _bgUpdatePill);
        leftGroups.Children.Add(g4);

        leftScroll.Content = leftGroups;
        rootGrid.Children.Add(leftScroll);

        // Right Telemetry Capsules + Customize Gear
        var rightStack = new StackPanel
        {
            Orientation = Orientation.Horizontal,
            Spacing = 6,
            Margin = new Thickness(8, 0, 0, 0),
            VerticalAlignment = VerticalAlignment.Center
        };

        (_speedPill, _speedIcon, _speedText) = CreateTelemetryPill(AuroraIconKind.SpeedGauge, "100%");
        (_fpsPill, _fpsIcon, _fpsText) = CreateTelemetryPill(AuroraIconKind.PlayPrism, "-- FPS");
        (_frametimePill, _frametimeIcon, _frametimeText) = CreateTelemetryPill(AuroraIconKind.FrameTimeClock, "-- ms");
        (_ramPill, _ramIcon, _ramText) = CreateTelemetryPill(AuroraIconKind.MemoryRam, FormatRamText());

        rightStack.Children.Add(_speedPill);
        rightStack.Children.Add(_fpsPill);
        rightStack.Children.Add(_frametimePill);
        rightStack.Children.Add(_ramPill);

        _customizeIcon = new AuroraVectorIcon
        {
            Kind = AuroraIconKind.SettingsCore,
            Size = 14,
            HorizontalAlignment = HorizontalAlignment.Center,
            VerticalAlignment = VerticalAlignment.Center
        };
        _customizeBtn = new Border
        {
            Width = 26,
            Height = 26,
            CornerRadius = new CornerRadius(7),
            BorderThickness = new Thickness(1),
            Cursor = new Cursor(StandardCursorType.Hand),
            VerticalAlignment = VerticalAlignment.Center,
            Child = _customizeIcon
        };
        _customizeBtn.PointerPressed += (_, e) =>
        {
            e.Handled = true;
            AuroraTactileFeedbackService.Instance.PlayClick();
            ShowCustomizeFlyout();
        };
        rightStack.Children.Add(_customizeBtn);

        rootGrid.Children.Add(rightStack);
        Grid.SetColumn(rightStack, 1);
        Child = rootGrid;

        _timer = new DispatcherTimer { Interval = TimeSpan.FromMilliseconds(500) };
        _timer.Tick += (_, _) => UpdatePeriodicTelemetry();
        _timer.Start();

        StormSpectrumUiState.Instance.Library.LibraryChanged += UpdateCount;
        StormSpectrumUiState.Instance.FilterChanged += UpdateCount;
        StormSpectrumUiState.Instance.SettingsSaved += RefreshLiveIndicators;
        StormSpectrumUiState.Instance.StatusNotification += msg =>
        {
            if (!string.IsNullOrWhiteSpace(msg))
            {
                Dispatcher.UIThread.Post(() =>
                {
                    _notificationUntilTickMs = Environment.TickCount64 + 4000;
                    _statusText.Text = msg;
                    DispatcherTimer.RunOnce(() =>
                    {
                        if (Environment.TickCount64 >= _notificationUntilTickMs)
                        {
                            ResetIdleStatusText();
                        }
                    }, TimeSpan.FromSeconds(4));
                });
            }
        };

        AttachedToVisualTree += (_, _) =>
        {
            SpectrumLoc.LanguageChanged -= OnLanguageChanged;
            SpectrumLoc.LanguageChanged += OnLanguageChanged;
            SkiaLcdViewportControl.RendererInfoDetected -= OnRendererInfoDetected;
            SkiaLcdViewportControl.RendererInfoDetected += OnRendererInfoDetected;
            StormSpectrumUiState.Instance.Emulator.FrameCompleted -= OnFrameCompleted;
            StormSpectrumUiState.Instance.Emulator.FrameCompleted += OnFrameCompleted;
            StormSpectrumUiState.Instance.EmulationStarted -= OnEmulationStarted;
            StormSpectrumUiState.Instance.EmulationStarted += OnEmulationStarted;
            StormSpectrumUiState.Instance.EmulationStopped -= OnEmulationStopped;
            StormSpectrumUiState.Instance.EmulationStopped += OnEmulationStopped;
            StormSpectrumUiState.Instance.BackgroundUpdateChanged -= RefreshLiveIndicators;
            StormSpectrumUiState.Instance.BackgroundUpdateChanged += RefreshLiveIndicators;
            ApplyLocalization();
            RefreshTelemetryVisibility();
        };

        DetachedFromVisualTree += (_, _) =>
        {
            SpectrumLoc.LanguageChanged -= OnLanguageChanged;
            SkiaLcdViewportControl.RendererInfoDetected -= OnRendererInfoDetected;
            StormSpectrumUiState.Instance.Emulator.FrameCompleted -= OnFrameCompleted;
            StormSpectrumUiState.Instance.EmulationStarted -= OnEmulationStarted;
            StormSpectrumUiState.Instance.EmulationStopped -= OnEmulationStopped;
            StormSpectrumUiState.Instance.BackgroundUpdateChanged -= RefreshLiveIndicators;
        };

        StormThemeBrushes.BindTheme(this, ApplyThemeVisuals);

        UpdateCount();
        RefreshTelemetryVisibility();
    }

    private Border CreateCapsuleGroup(params Control[] items)
    {
        var row = new StackPanel
        {
            Orientation = Orientation.Horizontal,
            Spacing = 4,
            VerticalAlignment = VerticalAlignment.Center
        };
        foreach (var item in items) row.Children.Add(item);

        var grp = new Border
        {
            Height = 30,
            CornerRadius = new CornerRadius(8),
            BorderThickness = new Thickness(1),
            Padding = new Thickness(4, 1),
            VerticalAlignment = VerticalAlignment.Center,
            Child = row
        };
        _groups.Add(grp);
        return grp;
    }

    private Border CreateSectionButton(AuroraIconKind iconKind, Action onClick)
    {
        var icon = new AuroraVectorIcon
        {
            Kind = iconKind,
            Size = 15,
            HorizontalAlignment = HorizontalAlignment.Center,
            VerticalAlignment = VerticalAlignment.Center
        };
        var btn = new Border
        {
            Width = 24,
            Height = 24,
            CornerRadius = new CornerRadius(6),
            BorderThickness = new Thickness(1),
            BorderBrush = Brushes.Transparent,
            Background = Brushes.Transparent,
            Cursor = new Cursor(StandardCursorType.Hand),
            VerticalAlignment = VerticalAlignment.Center,
            Child = icon
        };
        btn.PointerEntered += (_, _) =>
        {
            var acc = StormThemeBrushes.AccentPrimaryColor;
            btn.Background = new SolidColorBrush(Color.FromArgb(40, acc.R, acc.G, acc.B));
            btn.BorderBrush = new SolidColorBrush(Color.FromArgb(130, acc.R, acc.G, acc.B));
        };
        btn.PointerExited += (_, _) =>
        {
            btn.Background = Brushes.Transparent;
            btn.BorderBrush = Brushes.Transparent;
        };
        btn.PointerPressed += (_, e) =>
        {
            e.Handled = true;
            AuroraTactileFeedbackService.Instance.PlayClick();
            onClick();
        };
        _sectionBtns.Add(btn);
        return btn;
    }

    private Border CreateStatusPill(TextBlock textBlock, Action onClick)
    {
        var pill = new Border
        {
            Height = 24,
            CornerRadius = new CornerRadius(6),
            BorderThickness = new Thickness(1),
            Padding = new Thickness(8, 0),
            Cursor = new Cursor(StandardCursorType.Hand),
            VerticalAlignment = VerticalAlignment.Center,
            Child = textBlock
        };
        pill.PointerEntered += (_, _) =>
        {
            var acc = StormThemeBrushes.AccentPrimaryColor;
            pill.BorderBrush = new SolidColorBrush(acc);
            pill.Background = new SolidColorBrush(Color.FromArgb(StormThemeBrushes.IsDark ? (byte)42 : (byte)26, acc.R, acc.G, acc.B));
        };
        pill.PointerExited += (_, _) =>
        {
            var theme = AuroraThemeManager.Instance.CurrentTheme;
            pill.BorderBrush = theme.BorderBrush;
            pill.Background = theme.HeaderBrush;
        };
        pill.PointerPressed += (_, e) =>
        {
            e.Handled = true;
            AuroraTactileFeedbackService.Instance.PlayClick();
            onClick();
        };
        _statusPills.Add(pill);
        return pill;
    }

    private TextBlock CreatePillText(string text)
    {
        var tb = new TextBlock
        {
            Text = text,
            FontSize = 10.5,
            FontWeight = FontWeight.SemiBold,
            VerticalAlignment = VerticalAlignment.Center
        };
        _pillLabels.Add(tb);
        return tb;
    }

    private static (Border Pill, AuroraVectorIcon Icon, TextBlock Text) CreateTelemetryPill(AuroraIconKind kind, string initialText)
    {
        var icon = new AuroraVectorIcon
        {
            Kind = kind,
            Size = 12,
            VerticalAlignment = VerticalAlignment.Center
        };
        var tb = new TextBlock
        {
            Text = initialText,
            FontSize = 10.5,
            FontWeight = FontWeight.Bold,
            VerticalAlignment = VerticalAlignment.Center
        };
        var sp = new StackPanel
        {
            Orientation = Orientation.Horizontal,
            Spacing = 5,
            VerticalAlignment = VerticalAlignment.Center,
            Children = { icon, tb }
        };
        var pill = new Border
        {
            Height = 26,
            CornerRadius = new CornerRadius(7),
            BorderThickness = new Thickness(1),
            Padding = new Thickness(8, 0),
            VerticalAlignment = VerticalAlignment.Center,
            Child = sp
        };
        return (pill, icon, tb);
    }

    private void ApplyThemeVisuals()
    {
        var theme = AuroraThemeManager.Instance.CurrentTheme;
        bool isLight = !theme.IsDark;

        Background = StormThemeBrushes.ChromeSurface;
        BorderBrush = theme.BorderBrush;

        var groupBg = new SolidColorBrush(Color.FromArgb(isLight ? (byte)235 : (byte)205, theme.CardColor.R, theme.CardColor.G, theme.CardColor.B));
        foreach (var grp in _groups)
        {
            grp.Background = groupBg;
            grp.BorderBrush = theme.BorderBrush;
        }
        foreach (var pill in _statusPills)
        {
            pill.Background = theme.HeaderBrush;
            pill.BorderBrush = theme.BorderBrush;
        }
        foreach (var tb in _pillLabels)
        {
            tb.Foreground = StormThemeBrushes.PrimaryText;
        }

        _customizeBtn.Background = theme.CardBrush;
        _customizeBtn.BorderBrush = theme.BorderBrush;
        _customizeIcon.CustomColorOverride = StormThemeBrushes.PrimaryText;

        ApplyTelemetryColors(isLight);
    }

    private void ApplyTelemetryColors(bool isLight)
    {
        ApplyTelemetryTone(_speedPill, _speedIcon, _speedText,
            isLight ? Color.Parse("#047857") : Color.Parse("#34D399"),
            isLight ? Color.FromArgb(24, 4, 120, 87) : Color.FromArgb(30, 52, 211, 153),
            isLight ? Color.FromArgb(96, 4, 120, 87) : Color.FromArgb(85, 52, 211, 153));

        ApplyTelemetryTone(_fpsPill, _fpsIcon, _fpsText,
            isLight ? Color.Parse("#0369A1") : Color.Parse("#38BDF8"),
            isLight ? Color.FromArgb(24, 3, 105, 161) : Color.FromArgb(30, 56, 189, 248),
            isLight ? Color.FromArgb(96, 3, 105, 161) : Color.FromArgb(85, 56, 189, 248));

        ApplyTelemetryTone(_frametimePill, _frametimeIcon, _frametimeText,
            isLight ? Color.Parse("#B45309") : Color.Parse("#FBBF24"),
            isLight ? Color.FromArgb(18, 217, 119, 6) : Color.FromArgb(30, 251, 191, 36),
            isLight ? Color.FromArgb(96, 180, 83, 9) : Color.FromArgb(85, 251, 191, 36));

        ApplyTelemetryTone(_ramPill, _ramIcon, _ramText,
            isLight ? Color.Parse("#6D28D9") : Color.Parse("#C084FC"),
            isLight ? Color.FromArgb(22, 109, 40, 217) : Color.FromArgb(30, 192, 132, 252),
            isLight ? Color.FromArgb(96, 109, 40, 217) : Color.FromArgb(85, 192, 132, 252));
    }

    private static void ApplyTelemetryTone(Border pill, AuroraVectorIcon icon, TextBlock text, Color fg, Color bg, Color bd)
    {
        var fgBrush = new SolidColorBrush(fg);
        pill.Background = new SolidColorBrush(bg);
        pill.BorderBrush = new SolidColorBrush(bd);
        icon.CustomColorOverride = fgBrush;
        text.Foreground = fgBrush;
    }

    private void ShowCustomizeFlyout()
    {
        var s = StormSpectrumUiState.Instance.Settings;
        var theme = AuroraThemeManager.Instance.CurrentTheme;

        var panel = new StackPanel { Spacing = 8, Margin = new Thickness(4), MinWidth = 230 };
        panel.Children.Add(new TextBlock
        {
            Text = SpectrumLoc.T("StatusBarCustomizeTitle"),
            FontSize = 12,
            FontWeight = FontWeight.Bold,
            Foreground = StormThemeBrushes.PrimaryText
        });

        void AddCheck(string key, bool current, Action<bool> setVal)
        {
            var chk = new AuroraNeonCheckBox { Label = SpectrumLoc.T(key), IsChecked = current };
            chk.IsCheckedChanged += (_, v) =>
            {
                setVal(v);
                StormSpectrumUiState.Instance.SaveAndApplySettings();
                RefreshTelemetryVisibility();
            };
            panel.Children.Add(chk);
        }

        AddCheck("StatusBarShowSpeed", s.StatusBarShowSpeed, v => s.StatusBarShowSpeed = v);
        AddCheck("StatusBarShowFps", s.StatusBarShowFps, v => s.StatusBarShowFps = v);
        AddCheck("StatusBarShowFrametime", s.StatusBarShowFrametime, v => s.StatusBarShowFrametime = v);
        AddCheck("StatusBarShowRam", s.StatusBarShowRam, v => s.StatusBarShowRam = v);

        var openSettingsBtn = new AuroraVolumetricButton
        {
            Height = 30,
            HorizontalAlignment = HorizontalAlignment.Stretch,
            Margin = new Thickness(0, 4, 0, 0),
            Content = new TextBlock
            {
                Text = SpectrumLoc.T("MenuSettings"),
                FontSize = 11.5,
                FontWeight = FontWeight.SemiBold,
                HorizontalAlignment = HorizontalAlignment.Center,
                VerticalAlignment = VerticalAlignment.Center
            }
        };
        var flyout = new Flyout
        {
            Content = new Border
            {
                Padding = new Thickness(10),
                CornerRadius = new CornerRadius(10),
                Background = theme.CardBrush,
                BorderBrush = theme.BorderBrush,
                BorderThickness = new Thickness(1),
                Child = panel
            }
        };
        openSettingsBtn.Click += (_, _) =>
        {
            flyout.Hide();
            StormSpectrumUiState.Instance.RequestOpenSettingsWindow();
        };
        panel.Children.Add(openSettingsBtn);
        flyout.ShowAt(_customizeBtn);
    }

    private void RefreshTelemetryVisibility()
    {
        var s = StormSpectrumUiState.Instance.Settings;
        _speedPill.IsVisible = s.StatusBarShowSpeed;
        _fpsPill.IsVisible = s.StatusBarShowFps;
        _frametimePill.IsVisible = s.StatusBarShowFrametime;
        _ramPill.IsVisible = s.StatusBarShowRam;
    }

    private static void ToggleAudioMute()
    {
        var state = StormSpectrumUiState.Instance;
        state.Settings.AudioMuted = !state.Settings.AudioMuted;
        state.SaveAndApplySettings();
    }

    private void UpdatePeriodicTelemetry()
    {
        _ramText.Text = FormatRamText();
        if (!StormSpectrumUiState.Instance.IsEmulationActive)
        {
            _speedText.Text = "100%";
            _fpsText.Text = "-- FPS";
            _frametimeText.Text = $"-- {SpectrumLoc.T("UnitMs")}";
        }
        _audioText.Text = FormatAudioText(StormSpectrumUiState.Instance.IsEmulationActive ? StormSpectrumUiState.Instance.LastMetrics : null);
    }

    private static string FormatRamText()
    {
        double mb = Math.Max(1.0, Environment.WorkingSet / (1024.0 * 1024.0));
        return SpectrumLoc.Format("StatusBarRamFmt", (int)Math.Round(mb));
    }

    private static string FormatEnginePillText()
    {
        if (StormSpectrumUiState.Instance.IsEmulationActive)
        {
            string active = StormSpectrumUiState.Instance.Emulator.ActiveEngineName;
            if (!string.IsNullOrWhiteSpace(active)) return active;
        }
        return NativeCore.IsAvailable ? "STORM CORE" : SpectrumLoc.T("BentoCoreNotLoaded");
    }

    private static string FormatFilterPillText()
    {
        var s = StormSpectrumUiState.Instance.Settings;
        return s.VideoFilter switch
        {
            StormVideoFilter.Nearest => SpectrumLoc.T("FilterNearest"),
            StormVideoFilter.Bilinear => SpectrumLoc.T("FilterBilinear"),
            StormVideoFilter.LcdGrid => SpectrumLoc.T("FilterLcdGrid"),
            StormVideoFilter.RgbSubpixel => SpectrumLoc.T("FilterRgbSubpixel"),
            StormVideoFilter.XbrzLite => SpectrumLoc.T("FilterXbrzLite"),
            StormVideoFilter.SharpBilinear => SpectrumLoc.T("FilterSharpBilinear"),
            StormVideoFilter.Fsr1 => SpectrumLoc.T("FilterFsr1"),
            StormVideoFilter.Fsr3 => SpectrumLoc.T("FilterFsr3"),
            StormVideoFilter.DotMatrix => SpectrumLoc.T("FilterDotMatrix"),
            StormVideoFilter.CrtLottes => SpectrumLoc.T("FilterCrtLottes"),
            StormVideoFilter.Pixellate => SpectrumLoc.T("FilterPixellate"),
            _ => SpectrumLoc.T("FilterCrtScanlines")
        };
    }

    private void OnRendererInfoDetected(string _)
    {
        Dispatcher.UIThread.Post(() => _gpuText.Text = FormatGpuPillText());
    }

    private void RefreshLiveIndicators()
    {
        Dispatcher.UIThread.Post(() =>
        {
            _engineText.Text = FormatEnginePillText();
            _gpuText.Text = FormatGpuPillText();
            _filterText.Text = FormatFilterPillText();
            _audioText.Text = FormatAudioText(StormSpectrumUiState.Instance.IsEmulationActive ? StormSpectrumUiState.Instance.LastMetrics : null);
            RefreshTelemetryVisibility();
            bool bgActive = StormSpectrumUiState.Instance.IsBackgroundUpdateDownloading;
            _bgUpdatePill.IsVisible = bgActive;
            if (bgActive)
            {
                _bgUpdateText.Text = SpectrumLoc.Format("UpdateBackgroundBadgeFormat", StormSpectrumUiState.Instance.BackgroundUpdatePercent);
            }
        });
    }

    private static string FormatGpuPillText()
    {
        string raw = SkiaLcdViewportControl.ActiveRendererInfo;
        if (string.IsNullOrWhiteSpace(raw) || raw.Contains("Auto", StringComparison.OrdinalIgnoreCase))
        {
            return StormSpectrumUiState.Instance.Settings.GraphicsBackend == StormGraphicsBackend.Vulkan
                ? SpectrumLoc.T("RendererVulkan")
                : SpectrumLoc.T("RendererOpenGl");
        }
        int paren = raw.IndexOf(" (");
        return paren > 0 ? raw[..paren] : raw;
    }

    private static string FormatAudioText(SpectrumFrameMetrics? metrics)
    {
        var s = StormSpectrumUiState.Instance.Settings;
        if (s.AudioMuted)
        {
            return SpectrumLoc.T("StatusAudioMuted");
        }
        string interp = s.AudioInterpMode switch
        {
            StormAudioInterpMode.Nearest => SpectrumLoc.T("AudioInterpNearest"),
            StormAudioInterpMode.Linear => SpectrumLoc.T("AudioInterpLinear"),
            _ => SpectrumLoc.T("AudioInterpHermite"),
        };
        if (metrics.HasValue && metrics.Value.FrameTimeMs > 0.05)
        {
            return $"48 {SpectrumLoc.T("UnitKhz")} {interp}";
        }
        return SpectrumLoc.T("StatusAudioDsp");
    }

    private void OnEmulationStarted(SpectrumRomRecord? _)
    {
        Dispatcher.UIThread.Post(() =>
        {
            RefreshLiveIndicators();
            ResetIdleStatusText();
        });
    }

    private void OnEmulationStopped()
    {
        Dispatcher.UIThread.Post(() =>
        {
            RefreshLiveIndicators();
            ResetIdleStatusText();
            UpdatePeriodicTelemetry();
        });
    }

    private void OnFrameCompleted(SpectrumFrameMetrics metrics)
    {
        long now = Environment.TickCount64;
        long prev = Interlocked.Read(ref _lastMetricsPostTickMs);
        if (now - prev < 240) return;
        if (Interlocked.CompareExchange(ref _lastMetricsPostTickMs, now, prev) != prev) return;

        Dispatcher.UIThread.Post(() =>
        {
            if (!StormSpectrumUiState.Instance.IsEmulationActive) return;
            double pct = metrics.TargetFps > 1.0 ? (metrics.MeasuredFps / metrics.TargetFps) * 100.0 : 100.0;
            _speedText.Text = SpectrumLoc.Format("StatusBarSpeedFmt", pct);
            _fpsText.Text = SpectrumLoc.Format("StatusBarFpsFmt", metrics.MeasuredFps);
            _frametimeText.Text = SpectrumLoc.Format("StatusBarFrametimeFmt", metrics.FrameTimeMs);
            _ramText.Text = FormatRamText();
            _audioText.Text = FormatAudioText(metrics);
            if (Environment.TickCount64 >= _notificationUntilTickMs)
            {
                _statusText.Text = metrics.ActiveEngine;
            }
        });
    }

    private void OnLanguageChanged(string _) => ApplyLocalization();

    private void ApplyLocalization()
    {
        if (!Dispatcher.UIThread.CheckAccess())
        {
            Dispatcher.UIThread.Post(ApplyLocalization);
            return;
        }
        UpdateCount();
        _engineText.Text = FormatEnginePillText();
        _gpuText.Text = FormatGpuPillText();
        _filterText.Text = FormatFilterPillText();
        _audioText.Text = FormatAudioText(StormSpectrumUiState.Instance.IsEmulationActive ? StormSpectrumUiState.Instance.LastMetrics : null);
        _ramText.Text = FormatRamText();
        if (Environment.TickCount64 >= _notificationUntilTickMs)
        {
            ResetIdleStatusText();
        }
    }

    private void ResetIdleStatusText()
    {
        if (StormSpectrumUiState.Instance.IsEmulationActive)
        {
            var m = StormSpectrumUiState.Instance.LastMetrics;
            if (!string.IsNullOrWhiteSpace(m.ActiveEngine))
            {
                _statusText.Text = m.ActiveEngine;
                return;
            }
        }
        _statusText.Text = SpectrumLoc.T("StatusReady");
    }

    private void UpdateCount()
    {
        if (!Dispatcher.UIThread.CheckAccess())
        {
            Dispatcher.UIThread.Post(UpdateCount);
            return;
        }
        int count = StormSpectrumUiState.Instance.GetFilteredRoms().Count;
        _countText.Text = SpectrumLoc.FormatGamesCount(count);
    }
}
