// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using System.Runtime.InteropServices;
using StormSpectrum.Core.Native;

namespace StormSpectrum.Core.Input;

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

    public bool IsSupported => _xInputGetState != null;
    public bool IsConnected { get; private set; }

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

    public uint PollJoystickMask(out float thumbX, out float thumbY, out bool startPressed)
    {
        thumbX = 0f;
        thumbY = 0f;
        startPressed = false;
        if (_xInputGetState == null)
        {
            IsConnected = false;
            return 0;
        }

        XINPUT_STATE state = default;
        if (_xInputGetState(0, &state) != 0)
        {
            IsConnected = false;
            return 0;
        }

        IsConnected = true;
        thumbX = Math.Clamp(state.Gamepad.sThumbLX / 32767f, -1f, 1f);
        thumbY = Math.Clamp(state.Gamepad.sThumbLY / 32767f, -1f, 1f);

        ushort b = state.Gamepad.wButtons;
        startPressed = (b & XINPUT_GAMEPAD_START) != 0;
        uint mask = 0;

        if ((b & XINPUT_GAMEPAD_DPAD_UP) != 0 || state.Gamepad.sThumbLY > Deadzone) mask |= (uint)StormJoyMask.Up;
        if ((b & XINPUT_GAMEPAD_DPAD_DOWN) != 0 || state.Gamepad.sThumbLY < -Deadzone) mask |= (uint)StormJoyMask.Down;
        if ((b & XINPUT_GAMEPAD_DPAD_LEFT) != 0 || state.Gamepad.sThumbLX < -Deadzone) mask |= (uint)StormJoyMask.Left;
        if ((b & XINPUT_GAMEPAD_DPAD_RIGHT) != 0 || state.Gamepad.sThumbLX > Deadzone) mask |= (uint)StormJoyMask.Right;

        if ((b & XINPUT_GAMEPAD_A) != 0 || (b & XINPUT_GAMEPAD_X) != 0 || state.Gamepad.bRightTrigger > 80)
            mask |= (uint)StormJoyMask.Fire1;
        if ((b & XINPUT_GAMEPAD_B) != 0 || (b & XINPUT_GAMEPAD_RIGHT_SHOULDER) != 0)
            mask |= (uint)StormJoyMask.Fire2;
        if ((b & XINPUT_GAMEPAD_Y) != 0 || (b & XINPUT_GAMEPAD_LEFT_SHOULDER) != 0)
            mask |= (uint)StormJoyMask.Fire3;

        return mask;
    }
}
