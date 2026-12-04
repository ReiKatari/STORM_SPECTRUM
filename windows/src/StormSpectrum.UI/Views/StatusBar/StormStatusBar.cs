// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using Avalonia;
using Avalonia.Controls;
using Avalonia.Input;
using Avalonia.Layout;
using Avalonia.Media;
using Avalonia.Threading;
using Storm.AuroraFluid.Kit.Icons;
using StormSpectrum.Core.Localization;
using StormSpectrum.Core.Models;
using StormSpectrum.Core.Native;
using StormSpectrum.UI.Common;
using StormSpectrum.UI.Views.Emulation;

namespace StormSpectrum.UI.Views.StatusBar;

public class StormStatusBar : Border
{
    private readonly TextBlock _countText;
    private readonly TextBlock _gpuText;
    private readonly TextBlock _audioText;
    private readonly TextBlock _statusText;
    private readonly Border _bgUpdatePill;
    private readonly TextBlock _bgUpdateText;
    private readonly TextBlock _clockText;
    private readonly DispatcherTimer _timer;
    private long _lastMetricsPostTickMs;
    private long _notificationUntilTickMs;

    public StormStatusBar()
    {
        Height = 28;
        BorderThickness = new Thickness(0, 1, 0, 0);
        Padding = new Thickness(14, 0);

        var grid = new Grid { ColumnDefinitions = new ColumnDefinitions("Auto,*,Auto") };

        var leftStack = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 6, VerticalAlignment = VerticalAlignment.Center };
        leftStack.Children.Add(new AuroraVectorIcon { Kind = AuroraIconKind.LibraryGrid, Size = 13, VerticalAlignment = VerticalAlignment.Center });
        _countText = new TextBlock { Text = SpectrumLoc.FormatGamesCount(0), FontSize = 11, VerticalAlignment = VerticalAlignment.Center };
        leftStack.Children.Add(_countText);
        grid.Children.Add(leftStack);

        var midStack = new StackPanel
        {
            Orientation = Orientation.Horizontal,
            Spacing = 16,
            HorizontalAlignment = HorizontalAlignment.Center,
            VerticalAlignment = VerticalAlignment.Center
        };

        var gpuRow = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 4 };
        gpuRow.Children.Add(new AuroraVectorIcon { Kind = AuroraIconKind.VulkanFlame, Size = 13, VerticalAlignment = VerticalAlignment.Center });
        _gpuText = new TextBlock { Text = FormatGpuPillText(), FontSize = 10.5, VerticalAlignment = VerticalAlignment.Center };
        gpuRow.Children.Add(_gpuText);
        midStack.Children.Add(gpuRow);

        var audioRow = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 4 };
        audioRow.Children.Add(new AuroraVectorIcon { Kind = AuroraIconKind.AudioWaveDsp, Size = 13, VerticalAlignment = VerticalAlignment.Center });
        _audioText = new TextBlock { Text = FormatAudioText(null), FontSize = 10.5, VerticalAlignment = VerticalAlignment.Center };
        audioRow.Children.Add(_audioText);
        midStack.Children.Add(audioRow);

        var msgRow = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 4 };
        msgRow.Children.Add(new AuroraVectorIcon { Kind = AuroraIconKind.ShieldVerified, Size = 13, VerticalAlignment = VerticalAlignment.Center });
        _statusText = new TextBlock { Text = SpectrumLoc.T("StatusCoresReady"), FontSize = 10.5, VerticalAlignment = VerticalAlignment.Center };
        msgRow.Children.Add(_statusText);
        midStack.Children.Add(msgRow);

        grid.Children.Add(midStack);
        Grid.SetColumn(midStack, 1);

        var rightRow = new StackPanel
        {
            Orientation = Orientation.Horizontal,
            Spacing = 10,
            VerticalAlignment = VerticalAlignment.Center
        };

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
            Padding = new Thickness(8, 2),
            CornerRadius = new CornerRadius(10),
            Background = new SolidColorBrush(Color.Parse("#0284C7")),
            Cursor = new Cursor(StandardCursorType.Hand),
            Child = _bgUpdateText
        };
        _bgUpdatePill.PointerPressed += (_, _) => StormSpectrumUiState.Instance.RequestRestoreUpdateModal();
        rightRow.Children.Add(_bgUpdatePill);

        _clockText = new TextBlock
        {
            Text = $"{DateTime.Now:dd.MM.yyyy HH:mm}",
            FontSize = 11,
            VerticalAlignment = VerticalAlignment.Center
        };
        rightRow.Children.Add(_clockText);
        grid.Children.Add(rightRow);
        Grid.SetColumn(rightRow, 2);

        Child = grid;

        _timer = new DispatcherTimer { Interval = TimeSpan.FromMilliseconds(500) };
        _timer.Tick += (_, _) =>
        {
            _clockText.Text = $"{DateTime.Now:dd.MM.yyyy HH:mm}";
            _audioText.Text = FormatAudioText(StormSpectrumUiState.Instance.IsEmulationActive ? StormSpectrumUiState.Instance.LastMetrics : null);
        };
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

        StormThemeBrushes.BindTheme(this, () =>
        {
            Background = StormThemeBrushes.ChromeSurface;
            BorderBrush = StormThemeBrushes.SubtleBorder;
            _countText.Foreground = StormThemeBrushes.BodyText;
            _gpuText.Foreground = new SolidColorBrush(StormThemeBrushes.IsDark ? Color.Parse("#10B981") : Color.Parse("#047857"));
            _audioText.Foreground = StormThemeBrushes.IsDark
                ? StormThemeBrushes.Accent
                : new SolidColorBrush(Color.Parse("#0369A1"));
            _statusText.Foreground = StormThemeBrushes.IsDark
                ? StormThemeBrushes.AccentSecondary
                : StormThemeBrushes.PrimaryText;
            _clockText.Foreground = StormThemeBrushes.SecondaryText;
        });

        UpdateCount();
    }

    private void OnRendererInfoDetected(string _)
    {
        Dispatcher.UIThread.Post(() => _gpuText.Text = FormatGpuPillText());
    }

    private void RefreshLiveIndicators()
    {
        Dispatcher.UIThread.Post(() =>
        {
            _gpuText.Text = FormatGpuPillText();
            _audioText.Text = FormatAudioText(StormSpectrumUiState.Instance.IsEmulationActive ? StormSpectrumUiState.Instance.LastMetrics : null);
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
            return SpectrumLoc.T("StatusGpuAuto");
        }
        int paren = raw.IndexOf(" (");
        return paren > 0 ? raw[..paren] : raw;
    }

    private static string FormatAudioText(SpectrumFrameMetrics? metrics)
    {
        var state = StormSpectrumUiState.Instance;
        var s = state.Settings;
        if (s.AudioMuted)
        {
            return SpectrumLoc.T("StatusAudioMuted");
        }
        string interp = s.AudioInterpMode switch
        {
            StormAudioInterpMode.Nearest => "Nearest",
            StormAudioInterpMode.Linear => "Linear",
            _ => "Hermite",
        };
        if (metrics.HasValue && metrics.Value.FrameTimeMs > 0.05)
        {
            return $"48 {SpectrumLoc.T("UnitKhz")} {interp} | {metrics.Value.FrameTimeMs:0.1} {SpectrumLoc.T("UnitMs")}";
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
        });
    }

    private void OnFrameCompleted(SpectrumFrameMetrics metrics)
    {
        if (Environment.TickCount64 < _notificationUntilTickMs) return;
        long now = Environment.TickCount64;
        long prev = Interlocked.Read(ref _lastMetricsPostTickMs);
        if (now - prev < 240) return;
        if (Interlocked.CompareExchange(ref _lastMetricsPostTickMs, now, prev) != prev) return;

        Dispatcher.UIThread.Post(() =>
        {
            if (!StormSpectrumUiState.Instance.IsEmulationActive || Environment.TickCount64 < _notificationUntilTickMs) return;
            _audioText.Text = FormatAudioText(metrics);
            _statusText.Text = SpectrumLoc.Format("StatusMetricsFmt", metrics.ActiveEngine, metrics.MeasuredFps, metrics.FrameTimeMs);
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
        _gpuText.Text = FormatGpuPillText();
        _audioText.Text = FormatAudioText(StormSpectrumUiState.Instance.IsEmulationActive ? StormSpectrumUiState.Instance.LastMetrics : null);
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
                _statusText.Text = SpectrumLoc.Format("StatusMetricsFmt", m.ActiveEngine, m.MeasuredFps, m.FrameTimeMs);
                return;
            }
        }
        _statusText.Text = SpectrumLoc.T("StatusCoresReady");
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
