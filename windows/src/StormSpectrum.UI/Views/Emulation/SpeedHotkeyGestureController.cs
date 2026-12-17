// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using Avalonia;
using Avalonia.Controls;
using Avalonia.Input;
using Avalonia.Threading;
using Storm.AuroraFluid.Kit.Services;

namespace StormSpectrum.UI.Views.Emulation;

public enum SpeedHotkeyDownAction
{
    None,
    OpenRadialWheel,
}

public enum SpeedHotkeyUpAction
{
    None,
    Toggle,
    EndMomentaryOff,
    FinishRadialDrag,
}

/// <summary>
/// Unified 3-gesture state machine for Fast-Forward and Rewind HUD hotkeys:
/// - Single short tap (< 260ms) -> Toggle ON / OFF
/// - Hold (>= 260ms) -> Momentary active while held, OFF on release
/// - Fast Double-Tap (2nd down <= 280ms after 1st short tap up) -> Restores pre-tap state and opens radial wheel
/// </summary>
public sealed class SpeedHotkeyGestureController
{
    public const long HoldThresholdMs = 260;
    public const long DoubleTapWindowMs = 280;

    private long _downTimestampMs = -1;
    private long _lastShortTapUpMs = -1;

    public bool IsPointerDown { get; private set; }
    public bool HoldTriggered { get; private set; }
    public bool OpenedRadialOnThisGesture { get; private set; }
    public bool PreTapActive { get; private set; }
    public bool PreTapActiveBeforeFirstTap { get; private set; }

    public SpeedHotkeyDownAction OnPointerDown(long nowMs, bool currentlyActive)
    {
        long elapsed = _lastShortTapUpMs >= 0 ? nowMs - _lastShortTapUpMs : long.MaxValue;
        if (_lastShortTapUpMs >= 0 && elapsed >= 0 && elapsed <= DoubleTapWindowMs)
        {
            IsPointerDown = true;
            HoldTriggered = false;
            OpenedRadialOnThisGesture = true;
            _downTimestampMs = nowMs;
            _lastShortTapUpMs = -1;
            return SpeedHotkeyDownAction.OpenRadialWheel;
        }

        IsPointerDown = true;
        HoldTriggered = false;
        OpenedRadialOnThisGesture = false;
        PreTapActive = currentlyActive;
        _downTimestampMs = nowMs;
        _lastShortTapUpMs = -1;
        return SpeedHotkeyDownAction.None;
    }

    public bool OnHoldThresholdReached()
    {
        if (!IsPointerDown || OpenedRadialOnThisGesture || HoldTriggered) return false;
        HoldTriggered = true;
        _lastShortTapUpMs = -1;
        return true;
    }

    public SpeedHotkeyUpAction OnPointerUp(long nowMs)
    {
        if (!IsPointerDown) return SpeedHotkeyUpAction.None;
        IsPointerDown = false;
        if (OpenedRadialOnThisGesture)
        {
            OpenedRadialOnThisGesture = false;
            return SpeedHotkeyUpAction.FinishRadialDrag;
        }
        long heldMs = _downTimestampMs >= 0 ? nowMs - _downTimestampMs : 0;
        if (HoldTriggered || heldMs >= HoldThresholdMs)
        {
            HoldTriggered = false;
            _lastShortTapUpMs = -1;
            return SpeedHotkeyUpAction.EndMomentaryOff;
        }
        _lastShortTapUpMs = nowMs;
        PreTapActiveBeforeFirstTap = PreTapActive;
        return SpeedHotkeyUpAction.Toggle;
    }

    public SpeedHotkeyUpAction OnPointerCancel()
    {
        if (!IsPointerDown) return SpeedHotkeyUpAction.None;
        bool wasHold = HoldTriggered;
        bool wasRadial = OpenedRadialOnThisGesture;
        IsPointerDown = false;
        HoldTriggered = false;
        OpenedRadialOnThisGesture = false;
        _lastShortTapUpMs = -1;
        if (wasRadial) return SpeedHotkeyUpAction.FinishRadialDrag;
        if (wasHold) return SpeedHotkeyUpAction.EndMomentaryOff;
        return SpeedHotkeyUpAction.None;
    }

    public static void AttachToButton(
        Border button,
        Func<bool> getActive,
        Action<bool> setActive,
        Action<Point> openRadial,
        Action<Point> updateRadialDrag,
        Action finishRadialDrag)
    {
        var ctrl = new SpeedHotkeyGestureController();
        var holdTimer = new DispatcherTimer { Interval = TimeSpan.FromMilliseconds(HoldThresholdMs) };
        holdTimer.Tick += (_, _) =>
        {
            holdTimer.Stop();
            if (ctrl.OnHoldThresholdReached())
            {
                setActive(true);
            }
        };

        button.PointerPressed += (_, e) =>
        {
            e.Handled = true;
            AuroraTactileFeedbackService.Instance.PlayClick();
            holdTimer.Stop();
            var act = ctrl.OnPointerDown(Environment.TickCount64, getActive());
            if (act == SpeedHotkeyDownAction.OpenRadialWheel)
            {
                setActive(ctrl.PreTapActiveBeforeFirstTap);
                openRadial(e.GetPosition(button));
            }
            else
            {
                holdTimer.Start();
            }
        };

        button.PointerMoved += (_, e) =>
        {
            if (ctrl.IsPointerDown && ctrl.OpenedRadialOnThisGesture)
            {
                updateRadialDrag(e.GetPosition(button));
            }
        };

        button.PointerReleased += (_, e) =>
        {
            e.Handled = true;
            holdTimer.Stop();
            switch (ctrl.OnPointerUp(Environment.TickCount64))
            {
                case SpeedHotkeyUpAction.Toggle:
                    setActive(!ctrl.PreTapActive);
                    break;
                case SpeedHotkeyUpAction.EndMomentaryOff:
                    setActive(false);
                    break;
                case SpeedHotkeyUpAction.FinishRadialDrag:
                    finishRadialDrag();
                    break;
            }
        };

        button.PointerExited += (_, _) =>
        {
            if (!ctrl.IsPointerDown) return;
            holdTimer.Stop();
            if (ctrl.OnPointerCancel() == SpeedHotkeyUpAction.EndMomentaryOff)
            {
                setActive(false);
            }
        };
    }
}
