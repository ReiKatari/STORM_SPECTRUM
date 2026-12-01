// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using Avalonia;
using Avalonia.Controls;
using Avalonia.Layout;
using Avalonia.Media;
using Avalonia.Threading;
using Storm.AuroraFluid.Kit.Icons;
using StormSpectrum.Core.Localization;
using StormSpectrum.Core.Models;
using StormSpectrum.UI.Common;

namespace StormSpectrum.UI.Views.StatusBar;

public class StormStatusBar : Border
{
    private readonly TextBlock _countText;
    private readonly TextBlock _audioText;
    private readonly TextBlock _statusText;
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

        var midStack = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 16, HorizontalAlignment = HorizontalAlignment.Center, VerticalAlignment = VerticalAlignment.Center };
        var audioRow = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 4 };
        audioRow.Children.Add(new AuroraVectorIcon { Kind = AuroraIconKind.AudioWaveDsp, Size = 13, VerticalAlignment = VerticalAlignment.Center });
        _audioText = new TextBlock { Text = SpectrumLoc.T("StatusAudioDsp"), FontSize = 10.5, VerticalAlignment = VerticalAlignment.Center };
        audioRow.Children.Add(_audioText);
        midStack.Children.Add(audioRow);

        var msgRow = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 4 };
        msgRow.Children.Add(new AuroraVectorIcon { Kind = AuroraIconKind.ShieldVerified, Size = 13, VerticalAlignment = VerticalAlignment.Center });
        _statusText = new TextBlock { Text = SpectrumLoc.T("StatusCoresReady"), FontSize = 10.5, VerticalAlignment = VerticalAlignment.Center };
        msgRow.Children.Add(_statusText);
        midStack.Children.Add(msgRow);

        grid.Children.Add(midStack);
        Grid.SetColumn(midStack, 1);

        _clockText = new TextBlock { Text = $"{DateTime.Now:dd.MM.yyyy HH:mm}", FontSize = 11, VerticalAlignment = VerticalAlignment.Center };
        grid.Children.Add(_clockText);
        Grid.SetColumn(_clockText, 2);

        Child = grid;

        _timer = new DispatcherTimer { Interval = TimeSpan.FromSeconds(1) };
        _timer.Tick += (_, _) => _clockText.Text = $"{DateTime.Now:dd.MM.yyyy HH:mm}";
        _timer.Start();

        var state = StormSpectrumUiState.Instance;
        state.Library.LibraryChanged += () => Dispatcher.UIThread.Post(UpdateCount);
        state.FilterChanged += () => Dispatcher.UIThread.Post(UpdateCount);
        state.StatusNotification += msg =>
        {
            if (string.IsNullOrWhiteSpace(msg)) return;
            Dispatcher.UIThread.Post(() =>
            {
                _notificationUntilTickMs = Environment.TickCount64 + 4000;
                _statusText.Text = msg;
                DispatcherTimer.RunOnce(() =>
                {
                    if (Environment.TickCount64 >= _notificationUntilTickMs) ResetIdleStatusText();
                }, TimeSpan.FromSeconds(4));
            });
        };
        state.Emulator.FrameCompleted += OnFrameCompleted;
        state.EmulationStopped += () => Dispatcher.UIThread.Post(ResetIdleStatusText);
        SpectrumLoc.LanguageChanged += _ => Dispatcher.UIThread.Post(ApplyLocalization);

        StormThemeBrushes.BindTheme(this, () =>
        {
            Background = StormThemeBrushes.ChromeSurface;
            BorderBrush = StormThemeBrushes.SubtleBorder;
            _countText.Foreground = StormThemeBrushes.BodyText;
            _audioText.Foreground = StormThemeBrushes.IsDark ? StormThemeBrushes.Accent : new SolidColorBrush(Color.Parse("#0369A1"));
            _statusText.Foreground = StormThemeBrushes.IsDark ? StormThemeBrushes.AccentSecondary : StormThemeBrushes.PrimaryText;
            _clockText.Foreground = StormThemeBrushes.SecondaryText;
        });

        UpdateCount();
    }

    private void OnFrameCompleted(SpectrumFrameMetrics m)
    {
        if (Environment.TickCount64 < _notificationUntilTickMs) return;
        long now = Environment.TickCount64;
        long prev = Interlocked.Read(ref _lastMetricsPostTickMs);
        if (now - prev < 250) return;
        if (Interlocked.CompareExchange(ref _lastMetricsPostTickMs, now, prev) != prev) return;

        Dispatcher.UIThread.Post(() =>
        {
            if (!StormSpectrumUiState.Instance.IsEmulationActive || Environment.TickCount64 < _notificationUntilTickMs) return;
            _statusText.Text = $"{m.ActiveEngine} | {m.MeasuredFps:F1} FPS | {m.FrameTimeMs:F1} ms | JIT {m.Compiler.CompiledBlocks:N0} blks";
        });
    }

    private void ApplyLocalization()
    {
        UpdateCount();
        _audioText.Text = SpectrumLoc.T("StatusAudioDsp");
        if (Environment.TickCount64 >= _notificationUntilTickMs) ResetIdleStatusText();
    }

    private void ResetIdleStatusText()
    {
        _statusText.Text = SpectrumLoc.T("StatusCoresReady");
    }

    private void UpdateCount()
    {
        int count = StormSpectrumUiState.Instance.GetFilteredRoms().Count;
        _countText.Text = SpectrumLoc.FormatGamesCount(count);
    }
}
