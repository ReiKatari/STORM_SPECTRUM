// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using Avalonia;
using Avalonia.Controls;
using Avalonia.Layout;
using Avalonia.Media;
using Avalonia.Threading;
using Storm.AuroraFluid.Kit.Icons;
using StormSpectrum.Core.Native;
using StormSpectrum.Core.Systems;
using StormSpectrum.UI.Common;

namespace StormSpectrum.UI.Views.Emulation;

/// <summary>
/// Animated 3D neon STORM SPECTRUM boot splash overlay for all 10 hardware systems and STORM CORE.
/// </summary>
public class Console3DBootView : Border
{
    private readonly TextBlock _platformText;
    private readonly TextBlock _subText;
    private readonly Border _glowCard;
    private readonly ProgressBar _bar;
    private DispatcherTimer? _timer;
    private double _progress;

    public Console3DBootView()
    {
        Background = new SolidColorBrush(Color.FromArgb(245, 7, 9, 18));
        HorizontalAlignment = HorizontalAlignment.Stretch;
        VerticalAlignment = VerticalAlignment.Stretch;
        IsVisible = false;

        _glowCard = new Border
        {
            Width = 460,
            Padding = new Thickness(28, 24),
            CornerRadius = new CornerRadius(20),
            Background = new SolidColorBrush(Color.FromArgb(228, 14, 18, 34)),
            BorderThickness = new Thickness(1.8),
            HorizontalAlignment = HorizontalAlignment.Center,
            VerticalAlignment = VerticalAlignment.Center
        };

        var stack = new StackPanel { Spacing = 12, HorizontalAlignment = HorizontalAlignment.Center };
        stack.Children.Add(new AuroraVectorIcon
        {
            Kind = AuroraIconKind.ShaderPrism,
            Size = 52,
            HorizontalAlignment = HorizontalAlignment.Center
        });

        // Iconic ZX Spectrum 4-stripe rainbow accent bar
        var rainbowRow = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 4, HorizontalAlignment = HorizontalAlignment.Center };
        foreach (string hex in new[] { "#EF4444", "#FACC15", "#22C55E", "#06B6D4" })
        {
            rainbowRow.Children.Add(new Border { Width = 32, Height = 4, CornerRadius = new CornerRadius(2), Background = new SolidColorBrush(Color.Parse(hex)) });
        }
        stack.Children.Add(rainbowRow);

        stack.Children.Add(new TextBlock
        {
            Text = "STORM SPECTRUM",
            FontSize = 25,
            FontWeight = FontWeight.Black,
            Foreground = Brushes.White,
            HorizontalAlignment = HorizontalAlignment.Center
        });

        _platformText = new TextBlock
        {
            Text = "SINCLAIR ZX SPECTRUM 128K",
            FontSize = 14,
            FontWeight = FontWeight.Bold,
            HorizontalAlignment = HorizontalAlignment.Center
        };
        stack.Children.Add(_platformText);

        _bar = new ProgressBar
        {
            Width = 300,
            Height = 6,
            Minimum = 0,
            Maximum = 100,
            Value = 0
        };
        stack.Children.Add(_bar);

        _subText = new TextBlock
        {
            Text = "STORM COMPILER x64 JIT Ready - Click to skip",
            FontSize = 11.5,
            Foreground = new SolidColorBrush(Color.Parse("#94A3B8")),
            HorizontalAlignment = HorizontalAlignment.Center
        };
        stack.Children.Add(_subText);

        _glowCard.Child = stack;
        Child = _glowCard;

        PointerPressed += (_, _) => Dismiss();
    }

    public void PlayForSystem(StormSpectrumSystem system, string engineName)
    {
        Color c = StormSpectrumUiState.GetSystemBadgeColor(system);
        _glowCard.BorderBrush = new SolidColorBrush(c);
        _glowCard.BoxShadow = new BoxShadows(new BoxShadow { OffsetX = 0, OffsetY = 0, Blur = 36, Color = Color.FromArgb(140, c.R, c.G, c.B) });
        _platformText.Foreground = new SolidColorBrush(c);
        _platformText.Text = SpectrumSystems.GetDisplayName(system).ToUpperInvariant();
        string displayEngine = string.IsNullOrWhiteSpace(engineName) || !engineName.Contains("STORM", StringComparison.OrdinalIgnoreCase)
            ? "STORM CORE"
            : engineName.Trim();
        _subText.Text = $"{displayEngine} | STORM COMPILER Ready (Click to skip)";
        _bar.Foreground = new SolidColorBrush(c);

        _progress = 0;
        _bar.Value = 0;
        IsVisible = true;

        _timer?.Stop();
        _timer = new DispatcherTimer { Interval = TimeSpan.FromMilliseconds(20) };
        _timer.Tick += (_, _) =>
        {
            _progress += 5.0;
            _bar.Value = Math.Min(100, _progress);
            if (_progress >= 100) Dismiss();
        };
        _timer.Start();
    }

    public void Dismiss()
    {
        _timer?.Stop();
        IsVisible = false;
    }
}
