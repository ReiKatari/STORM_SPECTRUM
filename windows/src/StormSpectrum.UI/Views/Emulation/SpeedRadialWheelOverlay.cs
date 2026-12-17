// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using System.Globalization;
using Avalonia;
using Avalonia.Controls;
using Avalonia.Input;
using Avalonia.Layout;
using Avalonia.Media;
using Storm.AuroraFluid.Kit.Services;

namespace StormSpectrum.UI.Views.Emulation;

/// <summary>
/// Circular 6-sector speed radial wheel overlay for Windows HUD hotkeys:
/// - Fast Forward: 1.5x, 2x, 3x, 4x, 6x, 8x
/// - Rewind: 0.5x, 1x, 1.5x, 2x, 3x, 4x
/// </summary>
public sealed class SpeedRadialWheelOverlay : Grid
{
    public static readonly float[] FastForwardPresets = [1.5f, 2.0f, 3.0f, 4.0f, 6.0f, 8.0f];
    public static readonly float[] RewindPresets = [0.5f, 1.0f, 1.5f, 2.0f, 3.0f, 4.0f];

    private const double WheelRadius = 96.0;
    private const double HubRadius = 34.0;

    private readonly Canvas _canvas;
    private float[] _presets = FastForwardPresets;
    private float _currentSpeed = 2.0f;
    private string _title = "SPEED";
    private Color _accent = Color.Parse("#F59E0B");
    private Point _center = new(240, 180);
    private int? _hoveredSector;
    private Action<float>? _onSelectSpeed;

    public SpeedRadialWheelOverlay()
    {
        IsVisible = false;
        Background = new SolidColorBrush(Color.FromArgb(95, 4, 7, 14));
        HorizontalAlignment = HorizontalAlignment.Stretch;
        VerticalAlignment = VerticalAlignment.Stretch;

        _canvas = new Canvas
        {
            HorizontalAlignment = HorizontalAlignment.Stretch,
            VerticalAlignment = VerticalAlignment.Stretch
        };
        Children.Add(_canvas);

        PointerMoved += (_, e) =>
        {
            if (!IsVisible) return;
            UpdateHover(e.GetPosition(this));
        };
        PointerPressed += (_, e) =>
        {
            if (!IsVisible) return;
            e.Handled = true;
            int? sector = ResolveSector(e.GetPosition(this));
            if (sector.HasValue && sector.Value >= 0 && sector.Value < _presets.Length)
            {
                AuroraTactileFeedbackService.Instance.PlayClick();
                _onSelectSpeed?.Invoke(_presets[sector.Value]);
            }
            Dismiss();
        };
    }

    public void Open(
        string title,
        float[] presets,
        float currentSpeed,
        Color accent,
        Point desiredCenter,
        Action<float> onSelectSpeed)
    {
        _title = title;
        _presets = presets;
        _currentSpeed = currentSpeed;
        _accent = accent;
        _onSelectSpeed = onSelectSpeed;
        _hoveredSector = null;

        double w = Bounds.Width > 10 ? Bounds.Width : 960;
        double h = Bounds.Height > 10 ? Bounds.Height : 600;
        double margin = WheelRadius + 16.0;
        double cx = Math.Clamp(desiredCenter.X, margin, Math.Max(margin, w - margin));
        double cy = Math.Clamp(desiredCenter.Y, margin, Math.Max(margin, h - margin));
        _center = new Point(cx, cy);

        IsVisible = true;
        Redraw();
    }

    public void UpdateDrag(Point pointerInOverlay)
    {
        if (!IsVisible) return;
        UpdateHover(pointerInOverlay);
    }

    public void FinishDrag()
    {
        if (!IsVisible) return;
        if (_hoveredSector.HasValue && _hoveredSector.Value >= 0 && _hoveredSector.Value < _presets.Length)
        {
            AuroraTactileFeedbackService.Instance.PlayClick();
            _onSelectSpeed?.Invoke(_presets[_hoveredSector.Value]);
            Dismiss();
        }
    }

    public void Dismiss()
    {
        IsVisible = false;
        _hoveredSector = null;
        _canvas.Children.Clear();
    }

    private void UpdateHover(Point pt)
    {
        int? next = ResolveSector(pt);
        if (next != _hoveredSector)
        {
            _hoveredSector = next;
            Redraw();
        }
    }

    private int? ResolveSector(Point pt)
    {
        double dx = pt.X - _center.X;
        double dy = pt.Y - _center.Y;
        double dist = Math.Sqrt(dx * dx + dy * dy);
        if (dist < HubRadius || dist > WheelRadius * 1.45) return null;
        double deg = (Math.Atan2(dy, dx) * 180.0 / Math.PI + 360.0) % 360.0;
        double shifted = (deg - 240.0 + 360.0) % 360.0;
        return Math.Clamp((int)(shifted / 60.0), 0, _presets.Length - 1);
    }

    private int FindClosestPresetIndex()
    {
        int best = 0;
        float bestDiff = float.MaxValue;
        for (int i = 0; i < _presets.Length; i++)
        {
            float d = Math.Abs(_presets[i] - _currentSpeed);
            if (d < bestDiff)
            {
                bestDiff = d;
                best = i;
            }
        }
        return best;
    }

    public static string FormatSpeedLabel(float speed)
    {
        if (Math.Abs(speed - MathF.Round(speed)) < 0.05f)
            return $"{MathF.Round(speed).ToString(CultureInfo.InvariantCulture)}x";
        return $"{speed.ToString("0.0", CultureInfo.InvariantCulture)}x";
    }

    private void Redraw()
    {
        _canvas.Children.Clear();
        int activeIdx = FindClosestPresetIndex();

        var outerRing = new Border
        {
            Width = WheelRadius * 2,
            Height = WheelRadius * 2,
            CornerRadius = new CornerRadius(WheelRadius),
            Background = new SolidColorBrush(Color.FromArgb(242, 9, 14, 26)),
            BorderBrush = new SolidColorBrush(Color.FromArgb(165, _accent.R, _accent.G, _accent.B)),
            BorderThickness = new Thickness(1.6),
            IsHitTestVisible = false
        };
        Canvas.SetLeft(outerRing, _center.X - WheelRadius);
        Canvas.SetTop(outerRing, _center.Y - WheelRadius);
        _canvas.Children.Add(outerRing);

        for (int i = 0; i < _presets.Length; i++)
        {
            double midDeg = -120.0 + i * 60.0 + 30.0;
            double rad = midDeg * Math.PI / 180.0;
            double ringR = WheelRadius * 0.67;
            double lx = _center.X + ringR * Math.Cos(rad);
            double ly = _center.Y + ringR * Math.Sin(rad);
            bool hovered = _hoveredSector == i;
            bool active = activeIdx == i;

            var pill = new Border
            {
                Width = 48,
                Height = 26,
                CornerRadius = new CornerRadius(8),
                Background = hovered
                    ? new SolidColorBrush(Color.FromArgb(130, _accent.R, _accent.G, _accent.B))
                    : active
                        ? new SolidColorBrush(Color.FromArgb(65, _accent.R, _accent.G, _accent.B))
                        : Brushes.Transparent,
                BorderBrush = hovered ? new SolidColorBrush(_accent) : Brushes.Transparent,
                BorderThickness = new Thickness(hovered ? 1.2 : 0),
                IsHitTestVisible = false,
                Child = new TextBlock
                {
                    Text = FormatSpeedLabel(_presets[i]),
                    FontSize = hovered ? 12.5 : 11.5,
                    FontWeight = hovered || active ? FontWeight.Bold : FontWeight.SemiBold,
                    Foreground = hovered || active ? Brushes.White : new SolidColorBrush(Color.Parse("#CBD5E1")),
                    HorizontalAlignment = HorizontalAlignment.Center,
                    VerticalAlignment = VerticalAlignment.Center
                }
            };
            Canvas.SetLeft(pill, lx - 24);
            Canvas.SetTop(pill, ly - 13);
            _canvas.Children.Add(pill);
        }

        float shown = _hoveredSector.HasValue ? _presets[_hoveredSector.Value] : _currentSpeed;
        var hub = new Border
        {
            Width = HubRadius * 2,
            Height = HubRadius * 2,
            CornerRadius = new CornerRadius(HubRadius),
            Background = new SolidColorBrush(Color.FromArgb(250, 14, 21, 37)),
            BorderBrush = new SolidColorBrush(Color.FromArgb(200, _accent.R, _accent.G, _accent.B)),
            BorderThickness = new Thickness(1.5),
            IsHitTestVisible = false,
            Child = new StackPanel
            {
                HorizontalAlignment = HorizontalAlignment.Center,
                VerticalAlignment = VerticalAlignment.Center,
                Children =
                {
                    new TextBlock
                    {
                        Text = _title,
                        FontSize = 8.5,
                        FontWeight = FontWeight.Bold,
                        Foreground = new SolidColorBrush(_accent),
                        HorizontalAlignment = HorizontalAlignment.Center
                    },
                    new TextBlock
                    {
                        Text = FormatSpeedLabel(shown),
                        FontSize = 13,
                        FontWeight = FontWeight.Black,
                        Foreground = Brushes.White,
                        HorizontalAlignment = HorizontalAlignment.Center
                    }
                }
            }
        };
        Canvas.SetLeft(hub, _center.X - HubRadius);
        Canvas.SetTop(hub, _center.Y - HubRadius);
        _canvas.Children.Add(hub);
    }
}
