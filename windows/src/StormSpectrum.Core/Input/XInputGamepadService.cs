// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using System.Runtime.InteropServices;
using StormSpectrum.Core.Native;

namespace StormSpectrum.Core.Input;

public readonly record struct XInputRawState(
    bool Connected,
    ushort Buttons,
    float LeftTrigger,
    float RightTrigger,
    float Lx,
    float Ly,
    float Rx,
    float Ry
);

/// <summary>
/// NativeAOT-compatible XInput gamepad reader mapping Xbox / XInput controller 0
/// to STORM SPECTRUM joystick masks (Kempston / Sinclair / Cursor / Fuller / MD 3-Button).
/// </summary>
public sealed unsafe class XInputGamepadService
{
    private const int Deadzone = 8000;

    private const ushort XINPUT_GAMEPAD_DPAD_UP = 0x0001;
    private const ushort XINPUT_GAMEPAD_DPAD_DOWN = 0x0002;
    private const ushort XINPUT_GAMEPAD_DPAD_LEFT = 0x0004;
    private const ushort XINPUT_GAMEPAD_DPAD_RIGHT = 0x0008;
    private const ushort XINPUT_GAMEPAD_START = 0x0010;
    private const ushort XINPUT_GAMEPAD_BACK = 0x0020;
    private const ushort XINPUT_GAMEPAD_LEFT_THUMB = 0x0040;
    private const ushort XINPUT_GAMEPAD_RIGHT_THUMB = 0x0080;
    private const ushort XINPUT_GAMEPAD_LEFT_SHOULDER = 0x0100;
    private const ushort XINPUT_GAMEPAD_RIGHT_SHOULDER = 0x0200;
    private const ushort XINPUT_GAMEPAD_A = 0x1000;
    private const ushort XINPUT_GAMEPAD_B = 0x2000;
    private const ushort XINPUT_GAMEPAD_X = 0x4000;
    private const ushort XINPUT_GAMEPAD_Y = 0x8000;

    [StructLayout(LayoutKind.Sequential)]
    private struct XINPUT_GAMEPAD
    {
        public ushort wButtons;
        public byte bLeftTrigger;
        public byte bRightTrigger;
        public short sThumbLX;
        public short sThumbLY;
        public short sThumbRX;
        public short sThumbRY;
    }

    [StructLayout(LayoutKind.Sequential)]
    private struct XINPUT_STATE
    {
        public uint dwPacketNumber;
        public XINPUT_GAMEPAD Gamepad;
    }

    private readonly delegate* unmanaged[Stdcall]<uint, XINPUT_STATE*, uint> _xInputGetState;
    private readonly bool[] _connectedSlots = new bool[4];

    public bool IsSupported => _xInputGetState != null;
    public bool IsConnected { get; private set; }
    public bool IsPlayer2Connected => _connectedSlots[1];
    public bool IsPlayerConnected(uint userIndex) => userIndex < 4 && _connectedSlots[userIndex];

    public XInputGamepadService()
    {
        if (!OperatingSystem.IsWindows()) return;

        nint lib = nint.Zero;
        if (!NativeLibrary.TryLoad("xinput1_4.dll", out lib) &&
            !NativeLibrary.TryLoad("xinput9_1_0.dll", out lib) &&
            !NativeLibrary.TryLoad("xinput1_3.dll", out lib))
        {
            return;
        }

        if (NativeLibrary.TryGetExport(lib, "XInputGetState", out nint getProc))
        {
            _xInputGetState = (delegate* unmanaged[Stdcall]<uint, XINPUT_STATE*, uint>)getProc;
        }
    }

    public uint PollJoystickMask(out float thumbX, out float thumbY)
        => PollJoystickMask(out thumbX, out thumbY, out _);

    public bool PollRawState(out XInputRawState snapshot) => PollRawState(0, out snapshot);

    public bool PollRawState(uint userIndex, out XInputRawState snapshot)
    {
        if (_xInputGetState == null || userIndex >= 4)
        {
            if (userIndex == 0) IsConnected = false;
            if (userIndex < 4) _connectedSlots[userIndex] = false;
            snapshot = default;
            return false;
        }
        XINPUT_STATE state = default;
        if (_xInputGetState(userIndex, &state) != 0)
        {
            if (userIndex == 0) IsConnected = false;
            _connectedSlots[userIndex] = false;
            snapshot = default;
            return false;
        }
        if (userIndex == 0) IsConnected = true;
        _connectedSlots[userIndex] = true;
        snapshot = ToRawState(in state.Gamepad);
        return true;
    }

    private static XInputRawState ToRawState(in XINPUT_GAMEPAD gp) => new(
        Connected: true,
        Buttons: gp.wButtons,
        LeftTrigger: gp.bLeftTrigger / 255f,
        RightTrigger: gp.bRightTrigger / 255f,
        Lx: Math.Clamp(gp.sThumbLX / 32767f, -1f, 1f),
        Ly: Math.Clamp(gp.sThumbLY / 32767f, -1f, 1f),
        Rx: Math.Clamp(gp.sThumbRX / 32767f, -1f, 1f),
        Ry: Math.Clamp(gp.sThumbRY / 32767f, -1f, 1f)
    );

    public uint PollJoystickMask(out float thumbX, out float thumbY, out bool startPressed)
        => PollJoystickMask(out _, out thumbX, out thumbY, out startPressed, null);

    public uint PollJoystickMask(
        out XInputRawState rawState,
        out float thumbX,
        out float thumbY,
        out bool startPressed,
        IReadOnlySet<string>? suppressedTokens = null)
        => PollJoystickMask(0, out rawState, out thumbX, out thumbY, out startPressed, suppressedTokens);

    public uint PollJoystickMask(
        uint userIndex,
        out XInputRawState rawState,
        out float thumbX,
        out float thumbY,
        out bool startPressed,
        IReadOnlySet<string>? suppressedTokens = null,
        int deadzonePercent = 24)
    {
        thumbX = 0f;
        thumbY = 0f;
        startPressed = false;
        rawState = default;
        if (_xInputGetState == null || userIndex >= 4)
        {
            if (userIndex == 0) IsConnected = false;
            if (userIndex < 4) _connectedSlots[userIndex] = false;
            return 0;
        }

        XINPUT_STATE state = default;
        if (_xInputGetState(userIndex, &state) != 0)
        {
            if (userIndex == 0) IsConnected = false;
            _connectedSlots[userIndex] = false;
            return 0;
        }

        if (userIndex == 0) IsConnected = true;
        _connectedSlots[userIndex] = true;
        rawState = ToRawState(in state.Gamepad);
        thumbX = rawState.Lx;
        thumbY = rawState.Ly;

        bool Sup(string tok) => suppressedTokens != null && suppressedTokens.Contains(tok);
        int dz = Math.Clamp(deadzonePercent, 5, 45) * 32767 / 100;
        ushort b = state.Gamepad.wButtons;
        startPressed = (b & XINPUT_GAMEPAD_START) != 0 && !Sup("START");
        uint mask = 0;

        if (((b & XINPUT_GAMEPAD_DPAD_UP) != 0 && !Sup("DPAD_UP")) || (state.Gamepad.sThumbLY > dz && !Sup("LS_UP"))) mask |= (uint)StormJoyMask.Up;
        if (((b & XINPUT_GAMEPAD_DPAD_DOWN) != 0 && !Sup("DPAD_DOWN")) || (state.Gamepad.sThumbLY < -dz && !Sup("LS_DOWN"))) mask |= (uint)StormJoyMask.Down;
        if (((b & XINPUT_GAMEPAD_DPAD_LEFT) != 0 && !Sup("DPAD_LEFT")) || (state.Gamepad.sThumbLX < -dz && !Sup("LS_LEFT"))) mask |= (uint)StormJoyMask.Left;
        if (((b & XINPUT_GAMEPAD_DPAD_RIGHT) != 0 && !Sup("DPAD_RIGHT")) || (state.Gamepad.sThumbLX > dz && !Sup("LS_RIGHT"))) mask |= (uint)StormJoyMask.Right;

        if (((b & XINPUT_GAMEPAD_A) != 0 && !Sup("A")) || ((b & XINPUT_GAMEPAD_X) != 0 && !Sup("X")) || (state.Gamepad.bRightTrigger > 80 && !Sup("RT")))
            mask |= (uint)StormJoyMask.Fire1;
        if (((b & XINPUT_GAMEPAD_B) != 0 && !Sup("B")) || ((b & XINPUT_GAMEPAD_RIGHT_SHOULDER) != 0 && !Sup("RB")))
            mask |= (uint)StormJoyMask.Fire2;
        if (((b & XINPUT_GAMEPAD_Y) != 0 && !Sup("Y")) || ((b & XINPUT_GAMEPAD_LEFT_SHOULDER) != 0 && !Sup("LB")))
            mask |= (uint)StormJoyMask.Fire3;

        return mask;
    }

    public static readonly string[] AllTokens =
    [
        "A", "B", "X", "Y",
        "LB", "RB", "L3", "R3",
        "BACK", "START",
        "DPAD_UP", "DPAD_DOWN", "DPAD_LEFT", "DPAD_RIGHT",
        "LT", "RT",
        "LS_LEFT", "LS_RIGHT", "LS_UP", "LS_DOWN",
        "RS_LEFT", "RS_RIGHT", "RS_UP", "RS_DOWN",
    ];

    public static bool IsTokenActive(in XInputRawState state, string? token, float axisThreshold = 0.45f)
    {
        if (!state.Connected || string.IsNullOrWhiteSpace(token)) return false;
        return token.Trim().ToUpperInvariant() switch
        {
            "A" => (state.Buttons & XINPUT_GAMEPAD_A) != 0,
            "B" => (state.Buttons & XINPUT_GAMEPAD_B) != 0,
            "X" => (state.Buttons & XINPUT_GAMEPAD_X) != 0,
            "Y" => (state.Buttons & XINPUT_GAMEPAD_Y) != 0,
            "LB" => (state.Buttons & XINPUT_GAMEPAD_LEFT_SHOULDER) != 0,
            "RB" => (state.Buttons & XINPUT_GAMEPAD_RIGHT_SHOULDER) != 0,
            "L3" => (state.Buttons & XINPUT_GAMEPAD_LEFT_THUMB) != 0,
            "R3" => (state.Buttons & XINPUT_GAMEPAD_RIGHT_THUMB) != 0,
            "BACK" => (state.Buttons & XINPUT_GAMEPAD_BACK) != 0,
            "START" => (state.Buttons & XINPUT_GAMEPAD_START) != 0,
            "DPAD_UP" => (state.Buttons & XINPUT_GAMEPAD_DPAD_UP) != 0,
            "DPAD_DOWN" => (state.Buttons & XINPUT_GAMEPAD_DPAD_DOWN) != 0,
            "DPAD_LEFT" => (state.Buttons & XINPUT_GAMEPAD_DPAD_LEFT) != 0,
            "DPAD_RIGHT" => (state.Buttons & XINPUT_GAMEPAD_DPAD_RIGHT) != 0,
            "LT" => state.LeftTrigger >= axisThreshold,
            "RT" => state.RightTrigger >= axisThreshold,
            "LS_LEFT" => state.Lx <= -axisThreshold,
            "LS_RIGHT" => state.Lx >= axisThreshold,
            "LS_UP" => state.Ly >= axisThreshold,
            "LS_DOWN" => state.Ly <= -axisThreshold,
            "RS_LEFT" => state.Rx <= -axisThreshold,
            "RS_RIGHT" => state.Rx >= axisThreshold,
            "RS_UP" => state.Ry >= axisThreshold,
            "RS_DOWN" => state.Ry <= -axisThreshold,
            _ => false,
        };
    }

    public static string? DetectTriggeredToken(in XInputRawState current, in XInputRawState previous)
    {
        if (!current.Connected) return null;
        foreach (string tok in AllTokens)
        {
            bool isAxis = tok is "LT" or "RT" or "LS_LEFT" or "LS_RIGHT" or "LS_UP" or "LS_DOWN" or "RS_LEFT" or "RS_RIGHT" or "RS_UP" or "RS_DOWN";
            float pressThresh = isAxis ? 0.50f : 0.45f;
            bool nowDown = IsTokenActive(in current, tok, pressThresh);
            bool prevDown = IsTokenActive(in previous, tok, 0.30f);
            if (nowDown && !prevDown) return tok;
        }
        return null;
    }

    public static string FormatTokenLabel(string? token)
    {
        if (string.IsNullOrWhiteSpace(token)) return "-";
        return token.Trim().ToUpperInvariant() switch
        {
            "RS_RIGHT" => "RS ->",
            "RS_LEFT" => "RS <-",
            "RS_UP" => "RS Up",
            "RS_DOWN" => "RS Down",
            "LS_RIGHT" => "LS ->",
            "LS_LEFT" => "LS <-",
            "LS_UP" => "LS Up",
            "LS_DOWN" => "LS Down",
            "DPAD_UP" => "D-Pad Up",
            "DPAD_DOWN" => "D-Pad Down",
            "DPAD_LEFT" => "D-Pad <-",
            "DPAD_RIGHT" => "D-Pad ->",
            "BACK" => "Back",
            "START" => "Start",
            _ => token.Trim().ToUpperInvariant(),
        };
    }

}
