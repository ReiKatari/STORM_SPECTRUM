// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using Avalonia;
using Avalonia.Controls;
using Avalonia.Input;
using Avalonia.Layout;
using Avalonia.Media;
using Avalonia.Threading;
using Storm.AuroraFluid.Kit.Icons;
using Storm.AuroraFluid.Kit.Services;
using Storm.AuroraFluid.Kit.Themes;
using StormSpectrum.Core.Localization;
using StormSpectrum.Core.Models;
using StormSpectrum.UI.Common;

namespace StormSpectrum.UI.Views.TitleBar;

public class CustomTitleBar : Grid
{
    private readonly Window? _hostWindow;
    private readonly Border _corePill;
    private readonly Border _fpsPill;
    private readonly Border _themePill;
    private readonly TextBlock _titleBrand;
    private readonly TextBlock _versionLabel;
    private readonly TextBlock _coreText;
    private readonly TextBlock _fpsText;
    private readonly TextBlock _themeLabelText;
    private readonly Button _minBtn;
    private readonly Button _maxBtn;
    private readonly Button _closeBtn;
    private readonly AuroraVectorIcon _maxIcon;
    private readonly AuroraVectorIcon _closeIcon;
    private long _lastFpsPostTickMs;

    public CustomTitleBar(Window? hostWindow = null)
    {
        _hostWindow = hostWindow;
        Height = 42;
        Background = Brushes.Transparent;
        VerticalAlignment = VerticalAlignment.Top;
        ColumnDefinitions = new ColumnDefinitions("Auto,Auto,*,Auto");

        var titleStack = new StackPanel
        {
            Orientation = Orientation.Horizontal,
            VerticalAlignment = VerticalAlignment.Center,
            Margin = new Thickness(14, 0, 16, 0),
            Spacing = 6
        };
        titleStack.Children.Add(new AuroraVectorIcon { Kind = AuroraIconKind.ShaderPrism, Size = 18, VerticalAlignment = VerticalAlignment.Center });
        _titleBrand = new TextBlock { Text = "STORM SPECTRUM", FontSize = 13, FontWeight = FontWeight.Bold, Foreground = StormThemeBrushes.Accent, VerticalAlignment = VerticalAlignment.Center };
        _versionLabel = new TextBlock { Text = SpectrumLoc.AppVersion, FontSize = 11, FontWeight = FontWeight.SemiBold, Foreground = StormThemeBrushes.SecondaryText, VerticalAlignment = VerticalAlignment.Center };
        titleStack.Children.Add(_titleBrand);
        titleStack.Children.Add(_versionLabel);
        SetColumn(titleStack, 0);
        Children.Add(titleStack);

        var badgesStack = new StackPanel { Orientation = Orientation.Horizontal, VerticalAlignment = VerticalAlignment.Center, Spacing = 8 };
        _coreText = new TextBlock { Text = "STORM-Compiler x64", FontSize = 10.5, FontWeight = FontWeight.Medium, VerticalAlignment = VerticalAlignment.Center };
        _corePill = CreatePill(AuroraIconKind.SoftwareCpu, _coreText, Color.Parse("#10B981"));
        badgesStack.Children.Add(_corePill);

        _fpsText = new TextBlock { Text = SpectrumLoc.T("StatusReady"), FontSize = 11, FontWeight = FontWeight.SemiBold, VerticalAlignment = VerticalAlignment.Center };
        _fpsPill = CreatePill(AuroraIconKind.SpeedGauge, _fpsText, Color.Parse("#06B6D4"));
        badgesStack.Children.Add(_fpsPill);

        _themeLabelText = new TextBlock { Text = AuroraThemeManager.Instance.CurrentTheme.DisplayName, FontSize = 10.5, FontWeight = FontWeight.Medium, VerticalAlignment = VerticalAlignment.Center };
        _themePill = CreatePill(AuroraIconKind.ThemePalette, _themeLabelText, Color.Parse("#8B5CF6"));
        _themePill.Cursor = new Cursor(StandardCursorType.Hand);
        _themePill.PointerPressed += (_, e) => { e.Handled = true; AuroraTactileFeedbackService.Instance.PlayClick(); CycleTheme(); };
        badgesStack.Children.Add(_themePill);

        SetColumn(badgesStack, 1);
        Children.Add(badgesStack);

        var winControls = new StackPanel { Orientation = Orientation.Horizontal, VerticalAlignment = VerticalAlignment.Stretch };
        (_minBtn, _) = CreateWinBtn(AuroraIconKind.WindowMinimize, () =>
        {
            var w = _hostWindow ?? VisualRoot as Window;
            if (w != null) w.WindowState = WindowState.Minimized;
        }, false);
        (_maxBtn, _maxIcon) = CreateWinBtn(AuroraIconKind.WindowMaximize, ToggleMaximize, false);
        (_closeBtn, _closeIcon) = CreateWinBtn(AuroraIconKind.WindowClose, () => (_hostWindow ?? VisualRoot as Window)?.Close(), true);

        _closeBtn.PointerEntered += (_, _) => _closeIcon.CustomColorOverride = Brushes.White;
        _closeBtn.PointerExited += (_, _) => _closeIcon.CustomColorOverride = null;

        winControls.Children.Add(_minBtn);
        winControls.Children.Add(_maxBtn);
        winControls.Children.Add(_closeBtn);
        SetColumn(winControls, 3);
        Children.Add(winControls);

        PointerPressed += (_, e) =>
        {
            if (e.GetCurrentPoint(this).Properties.IsLeftButtonPressed)
                (_hostWindow ?? VisualRoot as Window)?.BeginMoveDrag(e);
        };
        DoubleTapped += (_, _) => ToggleMaximize();

        StormThemeBrushes.BindTheme(this, ApplyTheme);
        SpectrumLoc.LanguageChanged += _ => Dispatcher.UIThread.Post(() =>
        {
            if (!StormSpectrumUiState.Instance.IsEmulationActive)
                _fpsText.Text = SpectrumLoc.T("StatusReady");
        });
        StormSpectrumUiState.Instance.Emulator.FrameCompleted += OnFrameCompleted;
        StormSpectrumUiState.Instance.EmulationStopped += () => Dispatcher.UIThread.Post(() =>
        {
            _coreText.Text = "STORM-Compiler x64";
            _fpsText.Text = SpectrumLoc.T("StatusReady");
        });
    }

    public void UpdateMaximizeIcon(bool isMaximized)
        => _maxIcon.Kind = isMaximized ? AuroraIconKind.WindowRestore : AuroraIconKind.WindowMaximize;

    private void ToggleMaximize()
    {
        var w = _hostWindow ?? VisualRoot as Window;
        if (w == null) return;
        w.WindowState = w.WindowState == WindowState.Maximized ? WindowState.Normal : WindowState.Maximized;
    }

    private void CycleTheme()
    {
        var themes = AuroraThemeManager.Instance.GetAvailableThemes().ToList();
        int idx = themes.FindIndex(t => string.Equals(t.Id, AuroraThemeManager.Instance.CurrentTheme.Id, StringComparison.OrdinalIgnoreCase));
        var next = themes[(idx + 1) % themes.Count];
        StormSpectrumUiState.Instance.Settings.Theme = next.DisplayName;
        AuroraThemeManager.Instance.ApplyTheme(next.Id);
        StormSpectrumUiState.Instance.SaveSettings();
    }

    private void OnFrameCompleted(SpectrumFrameMetrics m)
    {
        long now = Environment.TickCount64;
        long prev = Interlocked.Read(ref _lastFpsPostTickMs);
        if (now - prev < 250) return;
        if (Interlocked.CompareExchange(ref _lastFpsPostTickMs, now, prev) != prev) return;

        Dispatcher.UIThread.Post(() =>
        {
            if (!StormSpectrumUiState.Instance.IsEmulationActive) return;
            _coreText.Text = $"{m.ActiveEngine} | {m.Compiler.EstimatedMhz:F1} MHz";
            _fpsText.Text = $"{m.MeasuredFps:F1} FPS";
        });
    }

    private void ApplyTheme()
    {
        Background = StormThemeBrushes.ChromeSurface;
        _titleBrand.Foreground = StormThemeBrushes.Accent;
        _versionLabel.Foreground = StormThemeBrushes.SecondaryText;
        _themeLabelText.Text = AuroraThemeManager.Instance.CurrentTheme.DisplayName;
    }

    private static Border CreatePill(AuroraIconKind icon, TextBlock label, Color accent)
    {
        label.Foreground = StormThemeBrushes.PrimaryText;
        return new Border
        {
            Height = 25,
            Padding = new Thickness(9, 0),
            CornerRadius = new CornerRadius(12),
            Background = new SolidColorBrush(Color.FromArgb(35, accent.R, accent.G, accent.B)),
            BorderBrush = new SolidColorBrush(Color.FromArgb(110, accent.R, accent.G, accent.B)),
            BorderThickness = new Thickness(1),
            Child = new StackPanel
            {
                Orientation = Orientation.Horizontal,
                Spacing = 5,
                VerticalAlignment = VerticalAlignment.Center,
                Children = { new AuroraVectorIcon { Kind = icon, Size = 12, VerticalAlignment = VerticalAlignment.Center }, label }
            }
        };
    }

    private static (Button Btn, AuroraVectorIcon Icon) CreateWinBtn(AuroraIconKind kind, Action onClick, bool isClose)
    {
        var icon = new AuroraVectorIcon { Kind = kind, Size = 13, HorizontalAlignment = HorizontalAlignment.Center, VerticalAlignment = VerticalAlignment.Center };
        var btn = new Button
        {
            Width = 44,
            Height = 42,
            Background = Brushes.Transparent,
            BorderThickness = new Thickness(0),
            CornerRadius = new CornerRadius(0),
            Content = icon
        };
        btn.Click += (_, _) => onClick();
        if (isClose)
        {
            btn.PointerEntered += (_, _) => btn.Background = new SolidColorBrush(Color.Parse("#DC2626"));
            btn.PointerExited += (_, _) => btn.Background = Brushes.Transparent;
        }
        return (btn, icon);
    }
}
