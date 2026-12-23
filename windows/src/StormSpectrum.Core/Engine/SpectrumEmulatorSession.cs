// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using System.Diagnostics;
using StormSpectrum.Core.Audio;
using StormSpectrum.Core.Configuration;
using StormSpectrum.Core.Input;
using StormSpectrum.Core.Library;
using StormSpectrum.Core.Models;
using StormSpectrum.Core.Native;
using StormSpectrum.Core.Paths;
using StormSpectrum.Core.Subsystems;
using StormSpectrum.Core.Systems;

namespace StormSpectrum.Core.Engine;

/// <summary>
/// Thread-safe emulation session driving storm_spectrum_core.dll with Stopwatch frame pacing,
/// WinMM 48kHz stereo PCM audio output, XInput + physical/virtual keyboard input,
/// Tape Deck + Disk Drive control, STORM COMPILER 0..3 + live JIT telemetry,
/// 10 savestate slots with PNG thumbnails, rewind, and RetroAchievements runtime.
/// </summary>
public sealed class SpectrumEmulatorSession : IDisposable
{
    public const double NominalPalFps = 50.08;
    public const int SavestateSlotCount = 10;

    private readonly object _coreLock = new();
    private readonly object _frameLock = new();
    private readonly WinMmAudioOutput _audioOut = new();
    private readonly XInputGamepadService _gamepad = new();
    private readonly short[] _audioScratch = new short[4096 * 2];

    private nint _ctx;
    private Thread? _runnerThread;
    private volatile bool _stopRequested;
    private volatile bool _isPaused;
    private volatile bool _isRunning;

    private uint _keyboardJoyMask;
    private uint _overlayJoyMask;
    private float _fastForwardMult = 1.0f;
    private float _rewindSpeedMult = 1.0f;
    private volatile int _rewindInterval = 1;
    private float _rewindStepAccum;
    private bool _fastForwardActive;
    private volatile bool _keyboardRewindHold;
    private volatile bool _gamepadRewindHold;
    private volatile bool _latchedRewindActive;
    private volatile bool _swapPlayers;
    private volatile int _gamepadDeadzonePercent = 24;
    private volatile string _fastForwardMode = "toggle";
    private readonly object _hotkeyLock = new();
    private Dictionary<string, string> _xinputHotkeyBindings = new(StringComparer.OrdinalIgnoreCase);
    private readonly Dictionary<string, bool> _prevXInputHotkeyStates = new(StringComparer.OrdinalIgnoreCase);
    private bool _hcRewindNotified;

    private byte[] _frameBgra = new byte[320 * 240 * 4];
    private byte[] _prevFrameBgra = new byte[320 * 240 * 4];
    private int _frameWidth = 320;
    private int _frameHeight = 240;
    private float _targetFps = (float)NominalPalFps;
    private long _frameCounter;
    private long _frameSeq;
    private long _lastFrameTicks;
    private long _framePeriodTicks = (long)Math.Round(Stopwatch.Frequency / NominalPalFps);
    private double _measuredFps = NominalPalFps;
    private double _lastFrameMs = 19.97;
    private string _activeEngineName = "STORM CORE";
    private string _activeRomKey = string.Empty;
    private string _activeRomTitle = string.Empty;
    private StormJoystickMode _joystickMode = StormJoystickMode.AutoAdapt;
    private int _detectedCoreScheme;
    private int _controlScanTick;
    private ResolvedControlScheme _activeControlScheme = new("Kempston", true, StormJoystickType.Kempston);
    private uint _prevAutoJoyMask;
    private bool _prevGpStart;
    private StormVKey _heldAutoLeft, _heldAutoRight, _heldAutoUp, _heldAutoDown, _heldAutoFire1, _heldAutoFire2, _heldAutoJump, _heldAutoStart;

    private bool _hardcoreMode;
    private RetroAchievementsService? _raService;
    private RaGameSessionInfo? _activeRaSession;
    private string _activeGameHash = string.Empty;
    private string _currentRichPresence = string.Empty;
    private Timer? _raPingTimer;

    private SpectrumCompilerSnapshot _lastCompilerStats = new(3, false, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0f);
    private SpectrumTapeSnapshot _lastTapeStatus;

    public bool IsRunning => _isRunning;
    public bool IsGamepadConnected => _gamepad.IsConnected;
    public bool IsPlayer2GamepadConnected => _gamepad.IsPlayer2Connected;
    public int ActiveVirtualPort => 0;
    public bool IsPaused => _isPaused;
    public bool IsFastForward => _fastForwardActive;
    public bool IsRewindActive => _keyboardRewindHold || _gamepadRewindHold || _latchedRewindActive;
    public bool IsHardcoreMode => _hardcoreMode;
    public float FastForwardMultiplier => _fastForwardMult;
    public float RewindSpeedMultiplier => _rewindSpeedMult;
    public SpectrumScaleMode EffectiveScaleMode { get; private set; } = SpectrumScaleMode.AspectFit;
    public nint NativeContext => _ctx;
    public StormSpectrumSystem ActiveSystem { get; private set; } = StormSpectrumSystem.ZxSpectrum;
    public StormSpectrumModel ActiveSubmodel { get; private set; } = StormSpectrumModel.Spec128K;
    public string ActiveEngineName => _activeEngineName;
    public string ActiveRomKey => _activeRomKey;
    public string LoadedRaHash { get; private set; } = string.Empty;
    public string CurrentRichPresence => _currentRichPresence;
    public SpectrumCompilerSnapshot LastCompilerStats => _lastCompilerStats;
    public SpectrumTapeSnapshot LastTapeStatus => _lastTapeStatus;
    public ResolvedControlScheme ActiveControlScheme => _activeControlScheme;
    public int DetectedCoreScheme => _detectedCoreScheme;

    public event Action<SpectrumFrameMetrics>? FrameCompleted;
    public event Action? PauseToggleRequested;
    public event Action? ToggleKeyboardRequested;
    public event Action<ResolvedControlScheme>? ControlSchemeChanged;
    public event Action<string>? StatusMessage;
    public event Action<RaAchievementInfo, bool>? RaAchievementUnlocked;
    public event Action<string>? RaRichPresenceUpdated;
    public event Action<RaGameSessionInfo, bool>? RaSessionActivated;

    public SpectrumEmulatorSession()
    {
        StormSpectrumPaths.EnsureDirectories();
        if (NativeCore.IsAvailable)
        {
            _ctx = NativeCore.storm_spectrum_create();
        }
    }

    public unsafe void ApplySettings(SpectrumAppSettings settings, bool hardcoreActive = false, string? romKey = null)
    {
        if (_ctx == nint.Zero || !NativeCore.IsAvailable) return;

        string? effKey = !string.IsNullOrWhiteSpace(romKey) ? romKey : (_isRunning ? _activeRomKey : null);
        PerGameRomConfig? perGame = !string.IsNullOrWhiteSpace(effKey) ? settings.GetPerGameConfig(effKey) : null;

        StormSpectrumConfig cfg = default;
        NativeCore.storm_spectrum_get_default_config(&cfg);

        cfg.system = (int)(_isRunning ? ActiveSystem : settings.ActiveSystem);
        cfg.submodel = (int)(_isRunning ? ActiveSubmodel : (perGame?.Submodel ?? settings.ActiveSubmodel));
        var effCompilerMode = !string.IsNullOrWhiteSpace(perGame?.CompilerProfile)
            ? StormCompilerProfiles.ToJitMode(perGame.CompilerProfile)
            : (perGame?.JitMode ?? StormCompilerProfiles.ToJitMode(settings.CompilerProfile));
        cfg.jit_mode = Math.Clamp((int)effCompilerMode, 0, 4);
        cfg.cpu_turbo_mhz = perGame?.CpuTurboMhz ?? settings.CpuTurboMhz;
        _joystickMode = settings.ResolveEffectiveJoystickMode(effKey);
        string schemeTitle = !string.IsNullOrWhiteSpace(_activeRomTitle) ? _activeRomTitle : (effKey ?? string.Empty);
        var resolvedScheme = SpectrumGameControlDb.ResolveForGame(schemeTitle, (StormSpectrumSystem)cfg.system, _detectedCoreScheme, _joystickMode);
        _activeControlScheme = resolvedScheme;
        cfg.joystick_type = (int)(perGame?.JoystickType ?? resolvedScheme.HardwareJoystick);
        cfg.border_mode = Math.Clamp(perGame?.BorderMode ?? settings.BorderMode, 0, 2);
        cfg.palette_mode = (int)(perGame?.PaletteMode ?? settings.PaletteMode);
        cfg.video_filter = (int)(perGame?.VideoFilter ?? settings.VideoFilter);
        cfg.ay_enabled = (perGame?.AyEnabled ?? settings.AyEnabled) ? 1 : 0;
        cfg.ay_stereo_mode = (int)(perGame?.AyStereoMode ?? settings.AyStereoMode);
        cfg.turbosound_enabled = settings.TurboSoundEnabled ? 1 : 0;
        cfg.covox_enabled = settings.CovoxEnabled ? 1 : 0;
        cfg.audio_highpass_mode = (int)settings.AudioHighpassMode;
        cfg.audio_interp_mode = (int)settings.AudioInterpMode;
        cfg.beeper_volume = Math.Clamp(settings.BeeperVolume, 0f, 2f);
        cfg.ay_volume = Math.Clamp(settings.AyVolume, 0f, 2f);
        cfg.master_volume = Math.Clamp(settings.MasterVolume, 0f, 2f);
        cfg.dynamic_rate_control = settings.DynamicRateControl ? 1 : 0;
        cfg.drc_max_skew = Math.Clamp(settings.DrcMaxSkew, 0.001f, 0.05f);
        cfg.tape_fast_load = (perGame?.TapeFastLoad ?? settings.TapeFastLoad) ? 1 : 0;
        cfg.tape_auto_play = settings.TapeAutoPlay ? 1 : 0;

        bool effHardcore = hardcoreActive || _hardcoreMode;
        bool effRewindEnabled = perGame?.RewindEnabled ?? settings.RewindEnabled;
        cfg.run_ahead_frames = Math.Clamp(settings.RunAheadFrames, 0, 2);
        cfg.rewind_enabled = (effRewindEnabled && !effHardcore) ? 1 : 0;
        cfg.rewind_buffer_mb = Math.Clamp(settings.RewindBufferMb, 4, 128);
        cfg.rewind_interval = Math.Clamp(settings.RewindInterval, 1, 10);
        _rewindInterval = Math.Clamp(settings.RewindInterval <= 0 ? 1 : settings.RewindInterval, 1, 8);

        string effectiveBiosDir = !string.IsNullOrWhiteSpace(settings.BiosDir)
            ? settings.BiosDir
            : StormSpectrumPaths.BiosDirectory;
        if (string.IsNullOrWhiteSpace(settings.BiosDir))
        {
            settings.BiosDir = effectiveBiosDir;
        }
        StormSpectrumPaths.EnsureBundledBiosExtracted(effectiveBiosDir);
        if (Directory.Exists(effectiveBiosDir))
        {
            cfg.SetBiosDir(effectiveBiosDir);
        }

        lock (_coreLock)
        {
            NativeCore.storm_spectrum_set_config(_ctx, &cfg);
            NativeCore.storm_spectrum_set_optimization_profile(_ctx, (int)settings.OptimizationProfile);
            NativeCore.storm_spectrum_set_upscale(_ctx, Math.Clamp(settings.ResolutionScale, 1, 4), (int)settings.UpscaleMode);
            RefreshVideoInfoLocked();
        }

        _audioOut.IsMuted = settings.AudioMuted;
        _audioOut.StereoPanoramaLevel = Math.Clamp(settings.AudioStereoPanorama, 0, 12);
        _fastForwardMult = Math.Clamp(perGame?.FastForwardMultiplier ?? settings.FastForwardMultiplier, 1f, 8f);
        _rewindSpeedMult = Math.Clamp(settings.RewindSpeedMultiplier, 0.5f, 4.0f);
        EffectiveScaleMode = perGame?.ScaleMode ?? settings.ScaleMode;
        if (_fastForwardActive && _ctx != nint.Zero)
        {
            lock (_coreLock)
            {
                if (_ctx != nint.Zero)
                    NativeCore.storm_spectrum_set_fast_forward(_ctx, _fastForwardMult);
            }
        }
        _swapPlayers = settings.SwapPlayers;
        _gamepadDeadzonePercent = Math.Clamp(settings.GamepadDeadzonePercent, 5, 45);
        _fastForwardMode = string.Equals(settings.FastForwardMode, "hold", StringComparison.OrdinalIgnoreCase) ? "hold" : "toggle";
        lock (_hotkeyLock)
        {
            _xinputHotkeyBindings = settings.XInputHotkeyBindings != null
                ? new Dictionary<string, string>(settings.XInputHotkeyBindings, StringComparer.OrdinalIgnoreCase)
                : new Dictionary<string, string>(StringComparer.OrdinalIgnoreCase);
        }
    }

    public unsafe bool LoadAndStartMedia(
        SpectrumRomRecord rom,
        SpectrumAppSettings settings,
        SpectrumCheatService cheatService,
        RetroAchievementsService raService)
    {
        Stop();
        string launchPath = rom.IsCloudSgw && !string.IsNullOrWhiteSpace(rom.StreamedLocalPath)
            ? rom.StreamedLocalPath
            : rom.FilePath;
        if (_ctx == nint.Zero || string.IsNullOrWhiteSpace(launchPath) || !File.Exists(launchPath)) return false;

        _raService = raService;
        _hardcoreMode = raService.IsEnabled && raService.IsHardcoreMode;
        LoadedRaHash = string.Empty;

        string romKey = !string.IsNullOrWhiteSpace(rom.FileName) ? rom.FileName : rom.Title;
        _activeRomTitle = rom.GetDisplayTitle();
        _detectedCoreScheme = 0;
        _controlScanTick = 0;
        var perGame = settings.GetPerGameConfig(romKey);
        ActiveSystem = rom.System;
        var chosenSubmodel = perGame?.Submodel ?? (rom.Submodel != StormSpectrumModel.Auto ? rom.Submodel : SpectrumSystems.GetDefaultSubmodel(rom.System));
        ActiveSubmodel = chosenSubmodel != StormSpectrumModel.Auto ? chosenSubmodel : SpectrumSystems.GetDefaultSubmodel(rom.System);
        ApplySettings(settings, _hardcoreMode, romKey);

        int rc = 0;
        StormSpectrumMediaInfo info = default;
        string ext = Path.GetExtension(launchPath);
        bool isArchive = string.Equals(ext, ".zip", StringComparison.OrdinalIgnoreCase) ||
                         string.Equals(ext, ".7z", StringComparison.OrdinalIgnoreCase);

        lock (_coreLock)
        {
            NativeCore.storm_spectrum_ra_clear_all(_ctx);
            NativeCore.storm_spectrum_set_hardcore_mode(_ctx, 0);
            NativeCore.storm_spectrum_select_system(_ctx, (int)ActiveSystem, (int)ActiveSubmodel);

            if (isArchive)
            {
                if (!RomLibraryService.TryExtractMediaFromZip(launchPath, out byte[] zipBytes, out string innerName))
                    return false;
                fixed (byte* p = zipBytes)
                {
                    rc = NativeCore.storm_spectrum_load_buffer(_ctx, p, (nuint)zipBytes.Length, innerName);
                }
            }
            else
            {
                rc = NativeCore.storm_spectrum_load_file(_ctx, launchPath);
                if (rc == 0)
                {
                    byte[] raw = File.ReadAllBytes(launchPath);
                    fixed (byte* p = raw)
                    {
                        rc = NativeCore.storm_spectrum_load_buffer(_ctx, p, (nuint)raw.Length, rom.FileName);
                    }
                }
            }

            if (rc == 0) return false;

            NativeCore.storm_spectrum_set_hardcore_mode(_ctx, _hardcoreMode ? 1 : 0);
            if (NativeCore.storm_spectrum_get_media_info(_ctx, &info) != 0)
            {
                ActiveSystem = (StormSpectrumSystem)info.system;
                _activeEngineName = NormalizeEngineName(info.GetEngineName());
            }
            else
            {
                _activeEngineName = SpectrumSystems.Get(ActiveSystem).EngineName;
            }

            _raService.SetActiveEngine(_activeEngineName);
            string? loadedHash = NativeCore.GetLoadedRaHash(_ctx);
            LoadedRaHash = !string.IsNullOrWhiteSpace(loadedHash) ? loadedHash : rom.RaHash;
            _activeRomKey = !string.IsNullOrWhiteSpace(rom.FileName) ? rom.FileName : rom.Title;

            bool cheatsAllowed = !_hardcoreMode && raService.IsFeatureAllowedInCurrentMode("cheats");
            cheatService.LoadCheatsForRom(_activeRomKey);
            cheatService.ApplyToNative(_ctx, cheatsAllowed);

            RefreshVideoInfoLocked();
            _lastTapeStatus = TapeDeckService.GetStatus(_ctx);
        }

        RefreshResolvedControlScheme(notify: true);
        _frameCounter = 0;
        _isPaused = false;
        _fastForwardActive = false;
        _stopRequested = false;
        _isRunning = true;
        _audioOut.BeginHighResTimer();

        if (_raService.IsEnabled && _raService.IsLoggedIn && !string.IsNullOrWhiteSpace(LoadedRaHash))
        {
            _ = ActivateRaSessionAsync(LoadedRaHash);
        }

        _runnerThread = new Thread(EmulationLoop)
        {
            IsBackground = true,
            Name = "STORM_SPECTRUM_EmuLoop",
            Priority = ThreadPriority.AboveNormal
        };
        _runnerThread.Start();
        return true;
    }

    public bool StartSystemWithoutMedia(StormSpectrumSystem system, StormSpectrumModel submodel, SpectrumAppSettings settings)
    {
        Stop();
        if (_ctx == nint.Zero || !NativeCore.IsAvailable) return false;

        ActiveSystem = system;
        ActiveSubmodel = submodel != StormSpectrumModel.Auto ? submodel : SpectrumSystems.GetDefaultSubmodel(system);
        _activeRomTitle = string.Empty;
        _detectedCoreScheme = 0;
        _controlScanTick = 0;
        ApplySettings(settings, false);

        lock (_coreLock)
        {
            if (NativeCore.storm_spectrum_select_system(_ctx, (int)ActiveSystem, (int)ActiveSubmodel) == 0)
                return false;
            _activeEngineName = SpectrumSystems.Get(ActiveSystem).EngineName;
            _activeRomKey = $"{ActiveSystem}_BASIC";
            RefreshVideoInfoLocked();
            _lastTapeStatus = TapeDeckService.GetStatus(_ctx);
        }

        _frameCounter = 0;
        _isPaused = false;
        _fastForwardActive = false;
        _stopRequested = false;
        _isRunning = true;
        _audioOut.BeginHighResTimer();

        _runnerThread = new Thread(EmulationLoop)
        {
            IsBackground = true,
            Name = "STORM_SPECTRUM_EmuLoop",
            Priority = ThreadPriority.AboveNormal
        };
        _runnerThread.Start();
        return true;
    }

    public unsafe bool LoadMediaBufferForTest(byte[] mediaBytes, string virtualName, StormSpectrumSystem system, StormSpectrumModel submodel)
    {
        if (_ctx == nint.Zero || !NativeCore.IsAvailable) return false;
        lock (_coreLock)
        {
            StormSpectrumConfig cfg = default;
            NativeCore.storm_spectrum_get_default_config(&cfg);
            cfg.system = (int)system;
            cfg.submodel = (int)submodel;
            cfg.jit_mode = (int)StormJitMode.Auto;
            if (NativeCore.storm_spectrum_set_config(_ctx, &cfg) == 0) return false;

            if (mediaBytes.Length > 0)
            {
                fixed (byte* p = mediaBytes)
                {
                    if (NativeCore.storm_spectrum_load_buffer(_ctx, p, (nuint)mediaBytes.Length, virtualName) == 0)
                        return false;
                }
            }
            ActiveSystem = system;
            ActiveSubmodel = submodel;
            RefreshVideoInfoLocked();
            return true;
        }
    }

    public bool RunSingleFrameForTest(out int width, out int height)
    {
        width = _frameWidth;
        height = _frameHeight;
        if (_ctx == nint.Zero || !NativeCore.IsAvailable) return false;
        lock (_coreLock)
        {
            if (NativeCore.storm_spectrum_run_frame(_ctx) == 0) return false;
            RefreshVideoInfoLocked();
            CopyFrameLocked();
            width = _frameWidth;
            height = _frameHeight;
            return true;
        }
    }

    public void Stop()
    {
        _raPingTimer?.Dispose();
        _raPingTimer = null;

        _stopRequested = true;
        _isRunning = false;
        _keyboardRewindHold = false;
        _gamepadRewindHold = false;
        _prevXInputHotkeyStates.Clear();
        if (_runnerThread != null && _runnerThread.IsAlive)
        {
            _runnerThread.Join(1500);
        }
        _runnerThread = null;
        _audioOut.ResetQueue();
        _audioOut.EndHighResTimer();
        LoadedRaHash = string.Empty;
        _activeRaSession = null;

        lock (_coreLock)
        {
            ReleaseAutoControlKeysLocked();
            if (_ctx != nint.Zero && NativeCore.IsAvailable)
            {
                NativeCore.storm_spectrum_release_all_keys(_ctx);
                NativeCore.storm_spectrum_ra_clear_all(_ctx);
                NativeCore.storm_spectrum_unload(_ctx);
            }
        }
    }

    public void SetKeyboardRewindHold(bool active)
    {
        if (active)
        {
            if (_hardcoreMode)
            {
                if (!_hcRewindNotified)
                {
                    _hcRewindNotified = true;
                    StatusMessage?.Invoke("Rewind blocked in Hardcore mode");
                }
                return;
            }
            if (_fastForwardActive) SetFastForward(false, _fastForwardMult);
            if (GetRewindAvailableFrames() <= 0) return;
            if (!_keyboardRewindHold) _rewindStepAccum = 1.0f;
            _keyboardRewindHold = true;
        }
        else
        {
            _keyboardRewindHold = false;
            _latchedRewindActive = false;
            _rewindStepAccum = 0f;
            _hcRewindNotified = false;
        }
    }

    public void SetLatchedRewind(bool active)
    {
        if (active)
        {
            if (_hardcoreMode)
            {
                StatusMessage?.Invoke("Rewind blocked in Hardcore mode");
                _latchedRewindActive = false;
                return;
            }
            if (GetRewindAvailableFrames() <= 0)
            {
                _latchedRewindActive = false;
                return;
            }
            if (_fastForwardActive) SetFastForward(false, _fastForwardMult);
            _rewindStepAccum = 1.0f;
            _latchedRewindActive = true;
        }
        else
        {
            _latchedRewindActive = false;
            _keyboardRewindHold = false;
            _rewindStepAccum = 0f;
            _hcRewindNotified = false;
        }
    }

    public void SetRewindSpeedMultiplier(float multiplier)
    {
        _rewindSpeedMult = Math.Clamp(multiplier, 0.5f, 4.0f);
    }

    public void SetPaused(bool paused)
    {
        _isPaused = paused;
        if (paused)
        {
            _keyboardRewindHold = false;
            _gamepadRewindHold = false;
            _latchedRewindActive = false;
            _audioOut.ResetQueue();
            lock (_coreLock)
            {
                if (_ctx != nint.Zero && NativeCore.IsAvailable)
                    NativeCore.storm_spectrum_release_all_keys(_ctx);
            }
        }
    }

    public void Reset(bool hardReset = false)
    {
        lock (_coreLock)
        {
            if (_ctx != nint.Zero && _isRunning)
            {
                NativeCore.storm_spectrum_reset(_ctx, hardReset ? 1 : 0);
            }
        }
        StatusMessage?.Invoke("Console reset");
    }

    public void SetKey(StormVKey key, bool pressed)
    {
        if (key == StormVKey.None) return;
        lock (_coreLock)
        {
            if (_ctx != nint.Zero && NativeCore.IsAvailable)
            {
                NativeCore.storm_spectrum_set_key(_ctx, (int)key, pressed ? 1 : 0);
            }
        }
    }

    public void ReleaseAllKeys()
    {
        lock (_coreLock)
        {
            if (_ctx != nint.Zero && NativeCore.IsAvailable)
            {
                NativeCore.storm_spectrum_release_all_keys(_ctx);
            }
        }
    }

    public void TypeText(string asciiText)
    {
        if (string.IsNullOrEmpty(asciiText)) return;
        lock (_coreLock)
        {
            if (_ctx != nint.Zero && NativeCore.IsAvailable)
            {
                NativeCore.storm_spectrum_type_text(_ctx, asciiText);
            }
        }
    }

    public void SetKeyboardJoystickMask(uint mask) => _keyboardJoyMask = mask;
    public void SetOverlayJoystickMask(uint mask) => _overlayJoyMask = mask;

    public void SetCompilerMode(StormJitMode mode)
    {
        lock (_coreLock)
        {
            if (_ctx != nint.Zero && NativeCore.IsAvailable)
            {
                NativeCore.storm_spectrum_set_compiler_mode(_ctx, Math.Clamp((int)mode, 0, 4));
                _lastCompilerStats = StormCompilerTelemetry.ReadStats(_ctx);
            }
        }
    }

    public void SetFastForward(bool enabled, float multiplier = 3.0f)
    {
        if (enabled)
        {
            _latchedRewindActive = false;
            _keyboardRewindHold = false;
            _gamepadRewindHold = false;
        }
        _fastForwardActive = enabled;
        _fastForwardMult = Math.Clamp(multiplier, 1.0f, 8.0f);
        lock (_coreLock)
        {
            if (_ctx != nint.Zero)
                NativeCore.storm_spectrum_set_fast_forward(_ctx, enabled ? _fastForwardMult : 1.0f);
        }
    }

    public bool SaveState(int slot)
    {
        if (slot < 0 || slot >= SavestateSlotCount || string.IsNullOrWhiteSpace(_activeRomKey)) return false;
        Directory.CreateDirectory(StormSpectrumPaths.StatesDirectory);
        string path = StormSpectrumPaths.GetSaveStateFilePath(_activeRomKey, slot);
        lock (_coreLock)
        {
            if (_ctx == nint.Zero || !_isRunning) return false;
            bool ok = NativeCore.storm_spectrum_save_state_file(_ctx, path) != 0;
            if (ok)
            {
                CopyFrameLocked();
                StatusMessage?.Invoke($"State saved (Slot {slot + 1})");
            }
            return ok;
        }
    }

    public bool LoadState(int slot)
    {
        if (_hardcoreMode)
        {
            StatusMessage?.Invoke("Load state blocked in Hardcore mode");
            return false;
        }
        if (slot < 0 || slot >= SavestateSlotCount || string.IsNullOrWhiteSpace(_activeRomKey)) return false;
        string path = StormSpectrumPaths.GetSaveStateFilePath(_activeRomKey, slot);
        if (!File.Exists(path)) return false;
        lock (_coreLock)
        {
            if (_ctx == nint.Zero || !_isRunning) return false;
            bool ok = NativeCore.storm_spectrum_load_state_file(_ctx, path) > 0;
            if (ok)
            {
                CopyFrameLocked();
                StatusMessage?.Invoke($"State loaded (Slot {slot + 1})");
            }
            return ok;
        }
    }

    public bool RewindStep()
    {
        if (_hardcoreMode) return false;
        lock (_coreLock)
        {
            if (_ctx == nint.Zero || !_isRunning) return false;
            NativeCore.storm_spectrum_flush_rewind_audio(_ctx);
            _audioOut.ResetQueue();
            if (NativeCore.storm_spectrum_rewind_step(_ctx) > 0)
            {
                CopyFrameLocked();
                return true;
            }
            return false;
        }
    }

    public int GetRewindAvailableFrames()
    {
        lock (_coreLock)
        {
            return _ctx != nint.Zero ? NativeCore.storm_spectrum_rewind_available_frames(_ctx) : 0;
        }
    }

    public SpectrumCompilerSnapshot GetCompilerStats()
    {
        lock (_coreLock)
        {
            _lastCompilerStats = StormCompilerTelemetry.ReadStats(_ctx);
            return _lastCompilerStats;
        }
    }

    public SpectrumTapeSnapshot GetTapeStatus()
    {
        lock (_coreLock)
        {
            _lastTapeStatus = TapeDeckService.GetStatus(_ctx);
            return _lastTapeStatus;
        }
    }

    public bool TapePlay() { lock (_coreLock) return TapeDeckService.Play(_ctx); }
    public bool TapeStop() { lock (_coreLock) return TapeDeckService.Stop(_ctx); }
    public bool TapeRewind() { lock (_coreLock) return TapeDeckService.Rewind(_ctx); }
    public bool TapeSelectBlock(int idx) { lock (_coreLock) return TapeDeckService.SelectBlock(_ctx, idx); }
    public bool InsertDisk(int drive, string path) { lock (_coreLock) return TapeDeckService.InsertDisk(_ctx, drive, path); }
    public void EjectDisk(int drive) { lock (_coreLock) TapeDeckService.EjectDisk(_ctx, drive); }

    public int CopyCurrentFrameBgra(ref byte[] dst, out int width, out int height)
    {
        lock (_frameLock)
        {
            width = _frameWidth;
            height = _frameHeight;
            int need = width * height * 4;
            if (dst.Length != need) dst = new byte[need];
            Buffer.BlockCopy(_frameBgra, 0, dst, 0, Math.Min(need, _frameBgra.Length));
            return need;
        }
    }

    public bool CopyFramePairBgra(ref byte[] prevDst, ref byte[] currDst, out int width, out int height, out long seq, out float progress)
    {
        lock (_frameLock)
        {
            width = _frameWidth;
            height = _frameHeight;
            seq = _frameSeq;
            int need = width * height * 4;
            if (need <= 0 || _frameBgra.Length < need || _frameSeq <= 0)
            {
                progress = 0f;
                return false;
            }
            if (currDst.Length != need) currDst = new byte[need];
            if (prevDst.Length != need) prevDst = new byte[need];

            Buffer.BlockCopy(_frameBgra, 0, currDst, 0, need);
            Buffer.BlockCopy(_prevFrameBgra.Length >= need ? _prevFrameBgra : _frameBgra, 0, prevDst, 0, need);

            if (_isPaused || _fastForwardActive || !_isRunning) progress = 0f;
            else
            {
                long now = Stopwatch.GetTimestamp();
                progress = Math.Clamp((float)((now - _lastFrameTicks) / (double)Math.Max(1L, _framePeriodTicks)), 0f, 1f);
            }
            return true;
        }
    }

    private unsafe void EmulationLoop()
    {
        var sw = Stopwatch.StartNew();
        double nextFrameDueSec = sw.Elapsed.TotalSeconds;
        long fpsSampleStartTicks = sw.ElapsedTicks;
        int fpsSampleFrames = 0;
        int telemetryTick = 0;

        while (!_stopRequested)
        {
            Dictionary<string, string> hkSnapshot;
            lock (_hotkeyLock)
            {
                hkSnapshot = _xinputHotkeyBindings.Count > 0
                    ? new Dictionary<string, string>(_xinputHotkeyBindings, StringComparer.OrdinalIgnoreCase)
                    : new Dictionary<string, string>(StringComparer.OrdinalIgnoreCase);
            }

            if (_isPaused)
            {
                if (_gamepad.PollRawState(out var pausedRaw) &&
                    hkSnapshot.TryGetValue("OpenMenu", out string? openTok) &&
                    !string.IsNullOrWhiteSpace(openTok))
                {
                    bool nowOpen = XInputGamepadService.IsTokenActive(in pausedRaw, openTok);
                    bool wasOpen = _prevXInputHotkeyStates.TryGetValue("OpenMenu", out bool p) && p;
                    _prevXInputHotkeyStates["OpenMenu"] = nowOpen;
                    if (nowOpen && !wasOpen) PauseToggleRequested?.Invoke();
                }
                else
                {
                    _prevXInputHotkeyStates["OpenMenu"] = false;
                }
                Thread.Sleep(16);
                nextFrameDueSec = sw.Elapsed.TotalSeconds;
                continue;
            }

            double frameStartMs = sw.Elapsed.TotalMilliseconds;
            int steps = _fastForwardActive ? Math.Clamp((int)Math.Round(_fastForwardMult), 2, 8) : 1;

            HashSet<string>? suppressedTokens = null;
            foreach (string tok in hkSnapshot.Values)
            {
                if (!string.IsNullOrWhiteSpace(tok))
                {
                    suppressedTokens ??= new HashSet<string>(StringComparer.OrdinalIgnoreCase);
                    suppressedTokens.Add(tok.Trim());
                }
            }

            int dzPct = _gamepadDeadzonePercent;
            uint pad0Mask = _gamepad.PollJoystickMask(0, out XInputRawState rawGp, out _, out _, out bool gpStart0, suppressedTokens, dzPct);
            uint pad1Mask = _gamepad.PollJoystickMask(1, out _, out _, out _, out bool gpStart1, null, dzPct);
            bool swapped = _swapPlayers;
            uint gpMask = swapped ? pad1Mask : pad0Mask;
            uint gp2Mask = swapped ? pad0Mask : pad1Mask;
            bool gpStart = swapped ? gpStart1 : gpStart0;
            bool gpRewindActive = false;
            foreach (string actionKey in SpectrumAppSettings.HotkeyActionKeys)
            {
                hkSnapshot.TryGetValue(actionKey, out string? tok);
                bool nowActive = !string.IsNullOrWhiteSpace(tok) && XInputGamepadService.IsTokenActive(in rawGp, tok);
                bool wasActive = _prevXInputHotkeyStates.TryGetValue(actionKey, out bool prevAct) && prevAct;
                _prevXInputHotkeyStates[actionKey] = nowActive;

                switch (actionKey)
                {
                    case "Rewind":
                        if (nowActive) gpRewindActive = true;
                        break;
                    case "HoldFastForward":
                        if (nowActive != wasActive)
                            SetFastForward(nowActive, nowActive ? _fastForwardMult : 1.0f);
                        break;
                    case "FastForward":
                        if (string.Equals(_fastForwardMode, "hold", StringComparison.OrdinalIgnoreCase))
                        {
                            if (nowActive != wasActive)
                                SetFastForward(nowActive, nowActive ? _fastForwardMult : 1.0f);
                        }
                        else if (nowActive && !wasActive)
                        {
                            SetFastForward(!_fastForwardActive, _fastForwardMult);
                        }
                        break;
                    case "QuickSave":
                        if (nowActive && !wasActive) SaveState(0);
                        break;
                    case "QuickLoad":
                        if (nowActive && !wasActive) LoadState(0);
                        break;
                    case "ToggleKeyboard":
                        if (nowActive && !wasActive) ToggleKeyboardRequested?.Invoke();
                        break;
                    case "TapePlayStop":
                        if (nowActive && !wasActive)
                        {
                            if (GetTapeStatus().Playing) TapeStop(); else TapePlay();
                        }
                        break;
                    case "OpenMenu":
                        if (nowActive && !wasActive) PauseToggleRequested?.Invoke();
                        break;
                }
            }
            if (gpRewindActive && !_gamepadRewindHold)
            {
                _rewindStepAccum = 1.0f;
            }
            _gamepadRewindHold = gpRewindActive;

            if (_keyboardRewindHold || _gamepadRewindHold || _latchedRewindActive)
            {
                if (_hardcoreMode)
                {
                    _latchedRewindActive = false;
                    _keyboardRewindHold = false;
                    if (!_hcRewindNotified)
                    {
                        _hcRewindNotified = true;
                        StatusMessage?.Invoke("Rewind blocked in Hardcore mode");
                    }
                }
                else
                {
                    _hcRewindNotified = false;
                    if (_fastForwardActive) SetFastForward(false, _fastForwardMult);
                    float rwMult = Math.Clamp(_rewindSpeedMult, 0.5f, 4.0f);
                    _rewindStepAccum += rwMult / Math.Max(1, _rewindInterval);
                    int rwSteps = 0;
                    bool anyStepped = false;
                    bool exhausted = false;
                    while (_rewindStepAccum >= 1.0f && rwSteps < 8)
                    {
                        if (RewindStep())
                        {
                            anyStepped = true;
                        }
                        else
                        {
                            exhausted = true;
                            break;
                        }
                        _rewindStepAccum -= 1.0f;
                        rwSteps++;
                    }
                    int rwFrames = GetRewindAvailableFrames();
                    if (exhausted || (!anyStepped && rwSteps > 0) || rwFrames <= 0)
                    {
                        _latchedRewindActive = false;
                        _keyboardRewindHold = false;
                        _rewindStepAccum = 0f;
                    }
                    _frameCounter++;
                    FrameCompleted?.Invoke(new SpectrumFrameMetrics(
                        _frameWidth,
                        _frameHeight,
                        _targetFps,
                        _measuredFps,
                        sw.Elapsed.TotalMilliseconds - frameStartMs,
                        rwFrames,
                        _activeEngineName,
                        ActiveSystem,
                        _lastCompilerStats,
                        _lastTapeStatus));
                    double rwStepPeriod = 1.0 / Math.Max(25.0, _targetFps);
                    nextFrameDueSec += rwStepPeriod;
                    double rwNow = sw.Elapsed.TotalSeconds;
                    if (rwNow - nextFrameDueSec > 0.1) nextFrameDueSec = rwNow;
                    double rwRem = nextFrameDueSec - rwNow;
                    if (rwRem > 0.002) Thread.Sleep((int)((rwRem - 0.001) * 1000.0));
                    while (sw.Elapsed.TotalSeconds < nextFrameDueSec && !_stopRequested) Thread.SpinWait(20);
                    continue;
                }
            }
            else
            {
                _hcRewindNotified = false;
            }

            uint virtualJoy = _keyboardJoyMask | _overlayJoyMask;
            uint combinedJoy = virtualJoy | gpMask;
            uint combinedP2Joy = gp2Mask;

            int rwAvail = 0;
            ResolvedControlScheme? updatedScheme = null;

            lock (_coreLock)
            {
                if (_ctx == nint.Zero || _stopRequested) break;

                ApplyAutoControlInputLocked(combinedJoy, gpStart);
                NativeCore.storm_spectrum_set_joystick(_ctx, 1, combinedP2Joy);

                for (int s = 0; s < steps; s++)
                {
                    NativeCore.storm_spectrum_run_frame(_ctx);
                    PollRaEventsLocked();
                }

                if (_joystickMode == StormJoystickMode.AutoAdapt)
                {
                    _controlScanTick++;
                    if (_controlScanTick >= 30)
                    {
                        _controlScanTick = 0;
                        int detected = NativeCore.storm_spectrum_get_detected_control_scheme(_ctx);
                        if (detected != _detectedCoreScheme)
                        {
                            _detectedCoreScheme = detected;
                            var nextScheme = SpectrumGameControlDb.ResolveForGame(_activeRomTitle, ActiveSystem, detected, _joystickMode);
                            if (nextScheme != _activeControlScheme)
                            {
                                _activeControlScheme = nextScheme;
                                updatedScheme = nextScheme;
                            }
                        }
                    }
                }

                NativeCore.storm_spectrum_set_audio_buffer_level(_ctx, _audioOut.GetQueueFillRatio());
                fixed (short* aPtr = _audioScratch)
                {
                    bool submitAudio = !_fastForwardActive || steps <= 4;
                    while (true)
                    {
                        int gotFrames = NativeCore.storm_spectrum_read_audio(_ctx, aPtr, 4096);
                        if (gotFrames <= 0) break;
                        if (submitAudio) _audioOut.SubmitSamples(_audioScratch.AsSpan(0, gotFrames * 2), gotFrames);
                        if (gotFrames < 4096) break;
                    }
                }

                CopyFrameLocked();
                rwAvail = NativeCore.storm_spectrum_rewind_available_frames(_ctx);

                telemetryTick++;
                if (telemetryTick >= 15)
                {
                    telemetryTick = 0;
                    _lastCompilerStats = StormCompilerTelemetry.ReadStats(_ctx);
                    _lastTapeStatus = TapeDeckService.GetStatus(_ctx);
                }
            }

            _frameCounter++;
            fpsSampleFrames++;
            _lastFrameMs = sw.Elapsed.TotalMilliseconds - frameStartMs;

            double elapsedFpsWindow = (double)(sw.ElapsedTicks - fpsSampleStartTicks) / Stopwatch.Frequency;
            if (elapsedFpsWindow >= 0.5)
            {
                _measuredFps = fpsSampleFrames / elapsedFpsWindow;
                fpsSampleFrames = 0;
                fpsSampleStartTicks = sw.ElapsedTicks;
            }

            if (updatedScheme != null) ControlSchemeChanged?.Invoke(updatedScheme);

            FrameCompleted?.Invoke(new SpectrumFrameMetrics(
                _frameWidth,
                _frameHeight,
                _targetFps,
                _measuredFps,
                _lastFrameMs,
                rwAvail,
                _activeEngineName,
                ActiveSystem,
                _lastCompilerStats,
                _lastTapeStatus));

            double stepPeriod = 1.0 / Math.Max(25.0, _targetFps);
            nextFrameDueSec += stepPeriod;
            double now = sw.Elapsed.TotalSeconds;
            if (now - nextFrameDueSec > 0.1) nextFrameDueSec = now;
            double remaining = nextFrameDueSec - now;
            if (remaining > 0.002) Thread.Sleep((int)((remaining - 0.001) * 1000.0));
            while (sw.Elapsed.TotalSeconds < nextFrameDueSec && !_stopRequested) Thread.SpinWait(20);
        }
    }


    private void RefreshResolvedControlScheme(bool notify)
    {
        var resolved = SpectrumGameControlDb.ResolveForGame(_activeRomTitle, ActiveSystem, _detectedCoreScheme, _joystickMode);
        if (resolved != _activeControlScheme)
        {
            _activeControlScheme = resolved;
            if (notify) ControlSchemeChanged?.Invoke(resolved);
        }
        else if (notify)
        {
            ControlSchemeChanged?.Invoke(resolved);
        }
    }

    private void ApplyAutoControlInputLocked(uint combinedJoy, bool gpStart)
    {
        var scheme = _activeControlScheme;
        if (scheme.UseKempston)
        {
            NativeCore.storm_spectrum_set_joystick(_ctx, 0, combinedJoy);
            SyncAutoVKey(ref _heldAutoFire2, (combinedJoy & (uint)StormJoyMask.Fire2) != 0 ? scheme.Fire2Vkey : StormVKey.None);
            SyncAutoVKey(ref _heldAutoJump, (combinedJoy & (uint)StormJoyMask.Fire3) != 0 ? scheme.JumpVkey : StormVKey.None);
            SyncAutoVKey(ref _heldAutoStart, gpStart ? scheme.StartVkey : StormVKey.None);
            SyncAutoVKey(ref _heldAutoLeft, StormVKey.None);
            SyncAutoVKey(ref _heldAutoRight, StormVKey.None);
            SyncAutoVKey(ref _heldAutoUp, StormVKey.None);
            SyncAutoVKey(ref _heldAutoDown, StormVKey.None);
            SyncAutoVKey(ref _heldAutoFire1, StormVKey.None);
        }
        else
        {
            NativeCore.storm_spectrum_set_joystick(_ctx, 0, 0);
            SyncAutoVKey(ref _heldAutoLeft, (combinedJoy & (uint)StormJoyMask.Left) != 0 ? scheme.LeftVkey : StormVKey.None);
            SyncAutoVKey(ref _heldAutoRight, (combinedJoy & (uint)StormJoyMask.Right) != 0 ? scheme.RightVkey : StormVKey.None);
            SyncAutoVKey(ref _heldAutoUp, (combinedJoy & (uint)StormJoyMask.Up) != 0 ? scheme.UpVkey : StormVKey.None);
            SyncAutoVKey(ref _heldAutoDown, (combinedJoy & (uint)StormJoyMask.Down) != 0 ? scheme.DownVkey : StormVKey.None);
            SyncAutoVKey(ref _heldAutoFire1, (combinedJoy & (uint)StormJoyMask.Fire1) != 0 ? scheme.Fire1Vkey : StormVKey.None);
            SyncAutoVKey(ref _heldAutoFire2, (combinedJoy & (uint)StormJoyMask.Fire2) != 0 ? scheme.Fire2Vkey : StormVKey.None);
            SyncAutoVKey(ref _heldAutoJump, (combinedJoy & (uint)StormJoyMask.Fire3) != 0 ? scheme.JumpVkey : StormVKey.None);
            SyncAutoVKey(ref _heldAutoStart, gpStart ? scheme.StartVkey : StormVKey.None);
        }
        _prevAutoJoyMask = combinedJoy;
        _prevGpStart = gpStart;
    }

    private void SyncAutoVKey(ref StormVKey heldSlot, StormVKey desired)
    {
        if (heldSlot == desired) return;
        if (heldSlot != StormVKey.None)
        {
            NativeCore.storm_spectrum_set_key(_ctx, (int)heldSlot, 0);
        }
        if (desired != StormVKey.None)
        {
            NativeCore.storm_spectrum_set_key(_ctx, (int)desired, 1);
        }
        heldSlot = desired;
    }

    private void ReleaseAutoControlKeysLocked()
    {
        if (_ctx == nint.Zero || !NativeCore.IsAvailable) return;
        SyncAutoVKey(ref _heldAutoLeft, StormVKey.None);
        SyncAutoVKey(ref _heldAutoRight, StormVKey.None);
        SyncAutoVKey(ref _heldAutoUp, StormVKey.None);
        SyncAutoVKey(ref _heldAutoDown, StormVKey.None);
        SyncAutoVKey(ref _heldAutoFire1, StormVKey.None);
        SyncAutoVKey(ref _heldAutoFire2, StormVKey.None);
        SyncAutoVKey(ref _heldAutoJump, StormVKey.None);
        SyncAutoVKey(ref _heldAutoStart, StormVKey.None);
    }

    private unsafe void RefreshVideoInfoLocked()
    {
        int w = 320, h = 240;
        float fps = 50.08f;
        if (_ctx != nint.Zero && NativeCore.storm_spectrum_get_video_info(_ctx, &w, &h, &fps) != 0)
        {
            if (w > 0 && h > 0)
            {
                _frameWidth = w;
                _frameHeight = h;
            }
            if (fps > 20f && fps < 120f)
            {
                _targetFps = fps;
                _framePeriodTicks = (long)Math.Round(Stopwatch.Frequency / fps);
            }
        }
    }

    private unsafe void CopyFrameLocked()
    {
        int uw = _frameWidth, uh = _frameHeight;
        NativeCore.storm_spectrum_get_upscaled_size(_ctx, &uw, &uh);
        if (uw <= 0 || uh <= 0)
        {
            uw = _frameWidth;
            uh = _frameHeight;
        }

        int need = uw * uh * 4;
        lock (_frameLock)
        {
            if (_frameBgra.Length != need) _frameBgra = new byte[need];
            if (_prevFrameBgra.Length != need) _prevFrameBgra = new byte[need];

            Buffer.BlockCopy(_frameBgra, 0, _prevFrameBgra, 0, need);
            fixed (byte* dst = _frameBgra)
            {
                int aw = uw, ah = uh;
                NativeCore.storm_spectrum_copy_upscaled_frame(_ctx, (uint*)dst, uw, (int)StormPixelFormat.Bgra8888, &aw, &ah);
                _frameWidth = aw > 0 ? aw : uw;
                _frameHeight = ah > 0 ? ah : uh;
            }
            _frameSeq++;
            _lastFrameTicks = Stopwatch.GetTimestamp();
        }
    }

    private void PollRaEventsLocked()
    {
        if (_ctx == nint.Zero || _raService == null) return;
        while (NativeCore.PollRaEvent(_ctx, out var ev))
        {
            if (ev.type == (int)StormRaEventType.AchTriggered)
            {
                var session = _activeRaSession;
                var ach = session?.Achievements.FirstOrDefault(a => a.Id == (int)ev.id);
                if (ach != null)
                {
                    _ = _raService.AwardAchievementAsync(ach.Id, _hardcoreMode, _activeGameHash);
                    RaAchievementUnlocked?.Invoke(ach, _hardcoreMode);
                }
            }
        }
    }

    private async Task ActivateRaSessionAsync(string raHash)
    {
        if (_raService == null) return;
        try
        {
            var session = await _raService.FetchGameSessionAsync(raHash).ConfigureAwait(false);
            if (session == null || !_isRunning || _ctx == nint.Zero) return;

            _activeRaSession = session;
            _activeGameHash = raHash;
            await _raService.StartSessionAsync(session.GameId, raHash, _hardcoreMode).ConfigureAwait(false);

            lock (_coreLock)
            {
                if (_ctx != nint.Zero)
                {
                    foreach (var ach in session.Achievements)
                    {
                        if (!string.IsNullOrWhiteSpace(ach.MemAddr))
                            NativeCore.storm_spectrum_ra_activate_achievement(_ctx, (uint)ach.Id, ach.MemAddr);
                    }
                    if (!string.IsNullOrWhiteSpace(session.RichPresencePatch))
                        NativeCore.storm_spectrum_ra_activate_rich_presence(_ctx, session.RichPresencePatch);
                }
            }
            RaSessionActivated?.Invoke(session, _hardcoreMode);

            _raPingTimer?.Dispose();
            _raPingTimer = new Timer(_ =>
            {
                if (_ctx == nint.Zero || !_isRunning || _activeRaSession == null || _raService == null) return;
                string rp = string.Empty;
                lock (_coreLock) { if (_ctx != nint.Zero) rp = NativeCore.GetRichPresence(_ctx); }
                _currentRichPresence = rp;
                if (!string.IsNullOrEmpty(rp)) RaRichPresenceUpdated?.Invoke(rp);
                _ = _raService.SendPingAsync(_activeRaSession.GameId, _activeGameHash, rp, _hardcoreMode);
            }, null, TimeSpan.FromSeconds(45), TimeSpan.FromSeconds(120));
        }
        catch { }
    }

    public void Dispose()
    {
        Stop();
        _audioOut.Dispose();
        lock (_coreLock)
        {
            if (_ctx != nint.Zero)
            {
                NativeCore.storm_spectrum_destroy(_ctx);
                _ctx = nint.Zero;
            }
        }
    }

    private string NormalizeEngineName(string? raw)
    {
        if (string.IsNullOrWhiteSpace(raw)) return SpectrumSystems.Get(ActiveSystem).EngineName;
        return raw.Trim();
    }
}
