// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using System.Text.Json;
using StormSpectrum.Core.Models;
using StormSpectrum.Core.Native;
using StormSpectrum.Core.Paths;
using StormSpectrum.Core.Systems;

namespace StormSpectrum.Core.Configuration;

/// <summary>
/// 34 custom procedural 3D hardware skins (+ None) spanning all 10 STORM SPECTRUM platforms.
/// </summary>
public enum SpectrumConsoleSkin
{
    None = 0,

    // Sinclair ZX Spectrum (1..12)
    ZxSpectrum16KRubber = 1,
    ZxSpectrum48KClassic = 2,
    ZxSpectrum48KPlus = 3,
    ZxSpectrum128KToastrack = 4,
    ZxSpectrumPlus2Grey = 5,
    ZxSpectrumPlus2ABlack = 6,
    ZxSpectrumPlus3Disk = 7,
    ZxSpectrumPlus3E = 8,
    ZxSpectrumSeHarlequin = 9,
    TimexTc2048 = 10,
    TimexTc2068 = 11,
    TimexTs2068 = 12,

    // ZX Spectrum Next (13..15)
    ZxNextIssue2 = 13,
    ZxNextIssue4 = 14,
    ZxNextNGoPurple = 15,

    // Pentagon (16..18)
    Pentagon128Ivory = 16,
    Pentagon512Slate = 17,
    Pentagon1024Turbo = 18,

    // Scorpion (19..20)
    ScorpionZs256Steel = 19,
    ScorpionTurboObsidian = 20,

    // ATM Turbo (21..22)
    AtmTurbo1Beige = 21,
    AtmTurbo2Plus = 22,

    // ZX80 & ZX81 (23..26)
    Zx80ClassicWhite = 23,
    Zx81MatteBlack = 24,
    TimexTs1000Charcoal = 25,
    TimexTs1500Silver = 26,

    // Sinclair QL (27..28)
    SinclairQlBlack = 27,
    SinclairQlGoldCard = 28,

    // MGT SAM Coupe (29..30)
    SamCoupe256K = 29,
    SamCoupe512K = 30,

    // Jupiter Ace (31..32)
    JupiterAce3K = 31,
    JupiterAce4000 = 32,

    // STORM Aurora Editions (33..34)
    StormAuroraSpectrum = 33,
    StormAuroraCyberNext = 34,

    // 30 Studio Hardware Bezels (35..64: 3 styles x 10 systems)
    ZxBezelHardware = 35,
    ZxBezelCrtMonitor = 36,
    ZxBezelNeonPillar = 37,
    NextBezelHardware = 38,
    NextBezelCrtMonitor = 39,
    NextBezelNeonPillar = 40,
    PentagonBezelHardware = 41,
    PentagonBezelCrtMonitor = 42,
    PentagonBezelNeonPillar = 43,
    ScorpionBezelHardware = 44,
    ScorpionBezelCrtMonitor = 45,
    ScorpionBezelNeonPillar = 46,
    AtmBezelHardware = 47,
    AtmBezelCrtMonitor = 48,
    AtmBezelNeonPillar = 49,
    Zx80BezelHardware = 50,
    Zx80BezelCrtMonitor = 51,
    Zx80BezelNeonPillar = 52,
    Zx81BezelHardware = 53,
    Zx81BezelCrtMonitor = 54,
    Zx81BezelNeonPillar = 55,
    QlBezelHardware = 56,
    QlBezelCrtMonitor = 57,
    QlBezelNeonPillar = 58,
    SamBezelHardware = 59,
    SamBezelCrtMonitor = 60,
    SamBezelNeonPillar = 61,
    AceBezelHardware = 62,
    AceBezelCrtMonitor = 63,
    AceBezelNeonPillar = 64,

    // Custom PNG/WebP Bezel
    CustomBezel = 65,

    // Expanded 3D Hardware + STORM STYLE Editions (66..140)
    ZxNextIssue1White = 66,
    ZxNextObsidianCnc = 67,
    ZxNextNeonEdition = 68,
    ZxNextDeveloperAmber = 69,
    ZxNextCrystalTeal = 70,
    ZxNextStealthCarbon = 71,
    ZxNextStormStyle = 72,
    Pentagon48Emerald = 73,
    PentagonProfiCobalt = 74,
    PentagonLeningradGrey = 75,
    PentagonAmberCrt = 76,
    PentagonTranslucentIce = 77,
    PentagonObsidianPro = 78,
    PentagonStormStyle = 79,
    ScorpionNeon = 80,
    ScorpionMoaBlue = 81,
    ScorpionGmxGraphite = 82,
    ScorpionProfRed = 83,
    ScorpionSilver256 = 84,
    ScorpionAmberTurbo = 85,
    ScorpionSmokeClear = 86,
    ScorpionStormStyle = 87,
    AtmCyberpunk = 88,
    AtmTurbo450Slate = 89,
    AtmTurbo710Emerald = 90,
    AtmTurboGoldDac = 91,
    AtmTurboCovoxAmber = 92,
    AtmTurboCobaltEga = 93,
    AtmTurboSmokeClear = 94,
    AtmStormStyle = 95,
    Zx80ClearIce = 96,
    Zx80StudioBlue = 97,
    Zx80ClassicGrey = 98,
    Zx80GoldPromo = 99,
    Zx80SmokeFrost = 100,
    Zx80AtomicTeal = 101,
    Zx80CrimsonSpec = 102,
    Zx80CarbonPro = 103,
    Zx80StormStyle = 104,
    Zx81Rampack16K = 105,
    Zx81AtomicAmber = 106,
    Zx81SmokeClear = 107,
    Zx81CobaltMod = 108,
    Zx81CrimsonKey = 109,
    Zx81Emerald16K = 110,
    Zx81StormStyle = 111,
    QlObsidianPro = 112,
    QlCstThor = 113,
    QlSandyQboard = 114,
    QlSilverCorporate = 115,
    QlTrumpCardBlue = 116,
    QlAuroraGreen = 117,
    QlMiracleTitanium = 118,
    QlStormStyle = 119,
    SamNeon = 120,
    SamEliteGold = 121,
    SamTranslucentPurple = 122,
    SamWhiteEdition = 123,
    SamAtomHarddisk = 124,
    SamTrinityTeal = 125,
    SamCrimsonTrack = 126,
    SamStormStyle = 127,
    AceGoldEdition = 128,
    AceBlackRubber = 129,
    AceClearAcrylic = 130,
    AceForthCobalt = 131,
    AceAmberTerminal = 132,
    AceTitaniumSlate = 133,
    AceEmerald16K = 134,
    AceStormStyle = 135,

}

public enum OverlayBezelStyle
{
    None = 0,
    MinimalFrame = 1,
    ClassicBezel = 2,
    GlassDeck = 3,
    RetroPlastic = 4,
    StormNeonDeck = 5,
    CyberGrid = 6,
    CrtMonitor = 7,
}

public enum OverlayButtonStyle
{
    SpectrumRubber = 0,
    SpectrumRainbow = 1,
    NextCyan = 2,
    SovietIvory = 3,
    SinclairBlack = 4,
    SamViolet = 5,
    StormNeon = 6,
    MatteDark = 7,
    CrystalGlass = 8,
    Cyberpunk = 9,
    AmberPhosphor = 10,
}

public enum SpectrumScaleMode
{
    AspectFit = 0,
    IntegerPixelPerfect = 1,
    StretchFill = 2,
}

public enum StormGraphicsBackend
{
    OpenGL = 0,
    Vulkan = 1,
}

public sealed class CustomMacroButton
{
    public string Id { get; set; } = Guid.NewGuid().ToString("N")[..8];
    public string Label { get; set; } = "BTN";
    public StormVKey PrimaryKey { get; set; } = StormVKey.Space;
    public StormVKey SecondaryKey { get; set; } = StormVKey.None;
    public StormJoyMask JoyMask { get; set; } = StormJoyMask.None;
    public string ColorHex { get; set; } = "#06B6D4";
}

public sealed class SavedControlProfile
{
    public string Id { get; set; } = Guid.NewGuid().ToString("N")[..8];
    public string Name { get; set; } = "Profile";
    public StormJoystickMode JoystickMode { get; set; } = StormJoystickMode.AutoAdapt;
    public Dictionary<string, string> KeyBindings { get; set; } = new();
    public List<CustomMacroButton> CustomButtons { get; set; } = [];
}

public sealed class PerGameRomConfig
{
    public StormSpectrumModel? Submodel { get; set; }
    public StormJitMode? JitMode { get; set; }
    public string? CompilerProfile { get; set; }
    public int? CpuTurboMhz { get; set; }
    public StormJoystickType? JoystickType { get; set; }
    public StormJoystickMode? JoystickMode { get; set; }
    public string? ControlProfileId { get; set; }
    public List<CustomMacroButton>? CustomButtons { get; set; }
    public StormVideoFilter? VideoFilter { get; set; }
    public SpectrumScaleMode? ScaleMode { get; set; }
    public int? BorderMode { get; set; }
    public StormPaletteMode? PaletteMode { get; set; }
    public bool? AyEnabled { get; set; }
    public StormAyStereoMode? AyStereoMode { get; set; }
    public bool? TapeFastLoad { get; set; }
    public float? FastForwardMultiplier { get; set; }
    public bool? RewindEnabled { get; set; }
}

public sealed class ScreenRectSettings
{
    public bool UseCustom { get; set; } = false;
    // 0 = Inside 3D Skin, 1 = Max Aspect Fit, 2 = Fullscreen 100% Stretch, 3 = Integer Pixel-Perfect, 4 = Free Custom
    public int ScreenPreset { get; set; } = 0;
    public bool HideSkinInFullscreen { get; set; } = true;
    public float CenterX { get; set; } = 0.50f;
    public float CenterY { get; set; } = 0.45f;
    public float WidthFraction { get; set; } = 0.86f;
    public float HeightFraction { get; set; } = 0.80f;
    public int RotationDeg { get; set; } = 0;
}

public sealed class SystemOverlayProfile
{
    public OverlayBezelStyle OverlayLayout { get; set; } = OverlayBezelStyle.GlassDeck;
    public OverlayButtonStyle ButtonStyle { get; set; } = OverlayButtonStyle.StormNeon;
    public StormVideoFilter LcdFilter { get; set; } = StormVideoFilter.CrtScanlines;
    public string RetroArchShaderPath { get; set; } = string.Empty;
    public bool ShaderFilterLinear { get; set; } = false;
    public int ShaderScaleFactor { get; set; } = 0;
    public float Opacity { get; set; } = 0.90f;
    public float Scale { get; set; } = 1.0f;
    public bool ShowControlsDeck { get; set; } = false;
    public bool ShowVirtualKeyboard { get; set; } = false;
    public bool ShowTapeDeckOverlay { get; set; } = true;
    public ScreenRectSettings ScreenRect { get; set; } = new();
}

public sealed class SpectrumAppSettings
{
    // Appearance & Window (Law 2 >= 1280x800, MIDNIGHT default)
    public string Theme { get; set; } = "MIDNIGHT";
    public string AccentName { get; set; } = "DefaultThemeAccent";
    public string TypographyName { get; set; } = "Inter";
    public string Language { get; set; } = "ru";
    public double UiScaleFactor { get; set; } = 0.0;
    public int CoverCardSize { get; set; } = 184;
    public double WindowWidth { get; set; } = 1440;
    public double WindowHeight { get; set; } = 860;
    public bool WindowMaximized { get; set; } = false;
    public bool UiTactileAudioEnabled { get; set; } = true;
    public bool AutoCheckUpdates { get; set; } = true;
    public bool StatusBarShowSpeed { get; set; } = true;
    public bool StatusBarShowFps { get; set; } = true;
    public bool StatusBarShowFrametime { get; set; } = true;
    public bool StatusBarShowRam { get; set; } = true;
    public string DefaultUpdateSource { get; set; } = "storm";
    public bool AutoCheckGameUpdates { get; set; } = true;
    public string SkippedUpdateVersion { get; set; } = string.Empty;
    public bool Show3DBootSplash { get; set; } = true;
    public bool AutoFetchCovers { get; set; } = false;

    // Badges & Covers
    public bool ShowLibretroCovers { get; set; } = true;
    public bool ShowRaCovers { get; set; } = false;
    public bool ShowPlatformBadge { get; set; } = true;
    public bool ShowRegionBadge { get; set; } = true;
    public bool ShowHardwareBadges { get; set; } = true;
    public bool ShowRaBadge { get; set; } = true;

    // Hardware & STORM-Compiler Settings
    public StormSpectrumSystem ActiveSystem { get; set; } = StormSpectrumSystem.ZxSpectrum;
    public StormSpectrumModel ActiveSubmodel { get; set; } = StormSpectrumModel.Spec128K;
    public StormJitMode JitMode { get; set; } = StormJitMode.Auto;
    public string CompilerProfile { get; set; } = "auto";
    public bool CompilerProfileExplicit { get; set; }
    public int CpuTurboMhz { get; set; } = 0; // 0 = Native, 7, 14, 28, 56
    public StormOptimizationProfile OptimizationProfile { get; set; } = StormOptimizationProfile.Balanced;
    public int RunAheadFrames { get; set; } = 0;
    public bool RewindEnabled { get; set; } = true;
    public int RewindBufferMb { get; set; } = 16;
    public int RewindInterval { get; set; } = 1;
    public float RewindSpeedMultiplier { get; set; } = 1.0f;
    public float FastForwardMultiplier { get; set; } = 3.0f;
    public bool SwapPlayers { get; set; } = false;
    public string BiosDir { get; set; } = string.Empty;

    // Tape & Disk
    public bool TapeFastLoad { get; set; } = true;
    public bool TapeAutoPlay { get; set; } = true;

    // Input & Joystick
    public StormJoystickType JoystickType { get; set; } = StormJoystickType.Kempston;
    public StormJoystickMode JoystickMode { get; set; } = StormJoystickMode.AutoAdapt;
    public bool ShowCustomMacroBar { get; set; } = true;
    public List<SavedControlProfile> SavedControlProfiles { get; set; } = [];
    public bool PhysicalKeyboardPassthrough { get; set; } = true;
    public bool VirtualKeyboardVisible { get; set; } = false;
    public bool TapeDeckOverlayVisible { get; set; } = true;
    public bool RumbleToXInput { get; set; } = true;
    public int GamepadDeadzonePercent { get; set; } = 24;
    public bool ShowTouchControls { get; set; } = true;
    public bool HideTouchOnGamepad { get; set; } = true;
    public string FastForwardMode { get; set; } = "toggle";
    public bool ScreenViewLocked { get; set; } = false;

    // Video & Shaders
    public StormGraphicsBackend GraphicsBackend { get; set; } = StormGraphicsBackend.Vulkan;
    public int BorderMode { get; set; } = 1; // 0=None, 1=Normal, 2=Full
    public StormPaletteMode PaletteMode { get; set; } = StormPaletteMode.RgbAccurate;
    public StormVideoFilter VideoFilter { get; set; } = StormVideoFilter.CrtScanlines;
    public string CustomShaderPath { get; set; } = string.Empty;
    public bool ShaderFilterLinear { get; set; } = false;
    public int ShaderScaleFactor { get; set; } = 0;
    public int FsrSharpness { get; set; } = 65;
    public int FsrQualityMode { get; set; } = 1;
    public bool FrameGeneration { get; set; } = false;
    public int Depth3dMode { get; set; } = 0;
    public int Depth3dStrength { get; set; } = 50;
    public SpectrumScaleMode ScaleMode { get; set; } = SpectrumScaleMode.AspectFit;
    public int ResolutionScale { get; set; } = 1;
    public StormUpscaleMode UpscaleMode { get; set; } = StormUpscaleMode.None;

    // Audio & Sound Chips
    public bool AyEnabled { get; set; } = true;
    public StormAyStereoMode AyStereoMode { get; set; } = StormAyStereoMode.Abc;
    public bool TurboSoundEnabled { get; set; } = true;
    public bool CovoxEnabled { get; set; } = true;
    public StormAudioHighpassMode AudioHighpassMode { get; set; } = StormAudioHighpassMode.RemoveDc;
    public StormAudioInterpMode AudioInterpMode { get; set; } = StormAudioInterpMode.Hermite;
    public float BeeperVolume { get; set; } = 1.0f;
    public float AyVolume { get; set; } = 1.0f;
    public float MasterVolume { get; set; } = 1.0f;
    public bool DynamicRateControl { get; set; } = true;
    public float DrcMaxSkew { get; set; } = 0.015f;
    public bool AudioMuted { get; set; } = false;
    public int AudioStereoPanorama { get; set; } = 0;
    public string TvCalibrationMode { get; set; } = "off";
    public bool TvCalibrationAsBackground { get; set; } = false;

    // Per-System 3D Skins (10 systems)
    public Dictionary<int, SpectrumConsoleSkin> SystemSkins { get; set; } = new()
    {
        [(int)StormSpectrumSystem.ZxSpectrum] = SpectrumConsoleSkin.ZxSpectrum48KClassic,
        [(int)StormSpectrumSystem.ZxSpectrumNext] = SpectrumConsoleSkin.ZxNextIssue4,
        [(int)StormSpectrumSystem.Pentagon] = SpectrumConsoleSkin.Pentagon128Ivory,
        [(int)StormSpectrumSystem.Scorpion] = SpectrumConsoleSkin.ScorpionZs256Steel,
        [(int)StormSpectrumSystem.AtmTurbo] = SpectrumConsoleSkin.AtmTurbo2Plus,
        [(int)StormSpectrumSystem.Zx80] = SpectrumConsoleSkin.Zx80ClassicWhite,
        [(int)StormSpectrumSystem.Zx81] = SpectrumConsoleSkin.Zx81MatteBlack,
        [(int)StormSpectrumSystem.SinclairQl] = SpectrumConsoleSkin.SinclairQlBlack,
        [(int)StormSpectrumSystem.SamCoupe] = SpectrumConsoleSkin.SamCoupe512K,
        [(int)StormSpectrumSystem.JupiterAce] = SpectrumConsoleSkin.JupiterAce3K,
    };
    public bool Enable3DConsoleShell { get; set; } = false;
    public bool SkinNightDimming { get; set; } = false;
    public Dictionary<int, string> CustomLandscapeBezelPaths { get; set; } = new();
    public Dictionary<int, string> CustomPortraitBezelPaths { get; set; } = new();
    public Dictionary<int, SystemOverlayProfile> SystemOverlays { get; set; } = new();

    public static readonly string[] HotkeyActionKeys =
    [
        "FastForward",
        "HoldFastForward",
        "Rewind",
        "QuickSave",
        "QuickLoad",
        "ToggleKeyboard",
        "TapePlayStop",
        "OpenMenu",
    ];

    public static Dictionary<string, string> CreateDefaultXInputHotkeyBindings() => new(StringComparer.OrdinalIgnoreCase)
    {
        ["FastForward"] = string.Empty,
        ["HoldFastForward"] = string.Empty,
        ["Rewind"] = string.Empty,
        ["QuickSave"] = string.Empty,
        ["QuickLoad"] = string.Empty,
        ["ToggleKeyboard"] = string.Empty,
        ["TapePlayStop"] = string.Empty,
        ["OpenMenu"] = string.Empty,
    };

    // XInput Gamepad Hotkey Bindings (Token names: A/B/X/Y/LB/RB/L3/R3/BACK/START/LT/RT/DPAD_*/LS_*/RS_*)
    public Dictionary<string, string> XInputHotkeyBindings { get; set; } = CreateDefaultXInputHotkeyBindings();

    // Joystick / Quick Action Key Bindings
    public Dictionary<string, string> KeyBindings { get; set; } = new()
    {
        ["JoyUp"] = "Up",
        ["JoyDown"] = "Down",
        ["JoyLeft"] = "Left",
        ["JoyRight"] = "Right",
        ["JoyFire1"] = "RightAlt",
        ["JoyFire2"] = "RightCtrl",
        ["FastForward"] = "F9",
        ["Rewind"] = "F10",
        ["QuickSave"] = "F5",
        ["QuickLoad"] = "F8",
        ["ToggleKeyboard"] = "F6",
        ["TapePlayStop"] = "F7",
        ["HoldFastForward"] = "LeftShift",
        ["OpenMenu"] = "F1",
    };

    // RetroAchievements
    public string RetroAchievementsUsername { get; set; } = string.Empty;
    public string RetroAchievementsToken { get; set; } = string.Empty;
    public bool RetroAchievementsHardcoreMode { get; set; } = false;
    public bool RetroAchievementsEnabled { get; set; } = true;
    public bool RetroAchievementsRichPresence { get; set; } = true;
    public bool RetroAchievementsEncoreMode { get; set; } = false;
    public bool RetroAchievementsUnofficial { get; set; } = false;
    public bool RetroAchievementsNotifications { get; set; } = true;
    public bool RetroAchievementsLeaderboards { get; set; } = true;
    public bool RetroAchievementsShowLeaderboardPopups { get; set; } = true;
    public bool RetroAchievementsProgressIndicators { get; set; } = true;
    public bool RetroAchievementsChallengeIndicators { get; set; } = true;
    public int RetroAchievementsPoints { get; set; } = 0;
    public int RetroAchievementsSoftcorePoints { get; set; } = 0;
    public int RetroAchievementsRank { get; set; } = 0;

    // Library
    public bool SgwDirectPlayEnabled { get; set; } = false;
    public List<string> RomDirectories { get; set; } = [];
    public List<string> FavoriteRoms { get; set; } = [];
    public List<string> RecentRoms { get; set; } = [];
    public Dictionary<string, PerGameRomConfig> PerGameConfigs { get; set; } = new(StringComparer.OrdinalIgnoreCase);

    public PerGameRomConfig? GetPerGameConfig(string? romKey)
    {
        if (string.IsNullOrWhiteSpace(romKey)) return null;
        return PerGameConfigs.TryGetValue(romKey, out var cfg) ? cfg : null;
    }

    public void SetPerGameConfig(string? romKey, PerGameRomConfig? cfg)
    {
        if (string.IsNullOrWhiteSpace(romKey)) return;
        if (cfg == null)
        {
            PerGameConfigs.Remove(romKey);
            return;
        }
        PerGameConfigs[romKey] = cfg;
    }

    public SpectrumConsoleSkin GetSkinForSystem(StormSpectrumSystem system)
    {
        if (SystemSkins.TryGetValue((int)system, out var skin))
        {
            return skin;
        }
        return SpectrumSystems.Get(system).DefaultSkin;
    }

    public void SetSkinForSystem(StormSpectrumSystem system, SpectrumConsoleSkin skin)
    {
        SystemSkins[(int)system] = skin;
    }

    public string? GetCustomBezelPath(StormSpectrumSystem system, bool isLandscape)
    {
        var map = isLandscape ? CustomLandscapeBezelPaths : CustomPortraitBezelPaths;
        if (map.TryGetValue((int)system, out string? path) && !string.IsNullOrWhiteSpace(path) && File.Exists(path))
            return path;
        return null;
    }

    public void SetCustomBezelPath(StormSpectrumSystem system, bool isLandscape, string? path)
    {
        var map = isLandscape ? CustomLandscapeBezelPaths : CustomPortraitBezelPaths;
        if (string.IsNullOrWhiteSpace(path)) map.Remove((int)system);
        else map[(int)system] = path;
    }

    public bool HasAnyCustomBezel(StormSpectrumSystem system)
        => GetCustomBezelPath(system, true) != null || GetCustomBezelPath(system, false) != null;

    public SavedControlProfile? FindControlProfile(string? id)
        => string.IsNullOrWhiteSpace(id)
            ? null
            : SavedControlProfiles.FirstOrDefault(p => string.Equals(p.Id, id, StringComparison.OrdinalIgnoreCase));

    public StormJoystickMode ResolveEffectiveJoystickMode(string? romKey)
    {
        var pg = GetPerGameConfig(romKey);
        if (pg?.JoystickMode != null) return pg.JoystickMode.Value;
        var prof = FindControlProfile(pg?.ControlProfileId);
        if (prof != null) return prof.JoystickMode;
        return JoystickMode;
    }

    public IReadOnlyList<CustomMacroButton> ResolveEffectiveCustomButtons(string? romKey)
    {
        var pg = GetPerGameConfig(romKey);
        if (pg?.CustomButtons != null && pg.CustomButtons.Count > 0) return pg.CustomButtons;
        var prof = FindControlProfile(pg?.ControlProfileId);
        if (prof != null && prof.CustomButtons.Count > 0) return prof.CustomButtons;
        return [];
    }

    public SystemOverlayProfile GetOverlayProfileForSystem(StormSpectrumSystem system)
    {
        int key = (int)system;
        if (!SystemOverlays.TryGetValue(key, out var prof))
        {
            prof = new SystemOverlayProfile
            {
                OverlayLayout = OverlayBezelStyle.GlassDeck,
                ButtonStyle = system switch
                {
                    StormSpectrumSystem.ZxSpectrumNext => OverlayButtonStyle.NextCyan,
                    StormSpectrumSystem.Pentagon or StormSpectrumSystem.Scorpion or StormSpectrumSystem.AtmTurbo => OverlayButtonStyle.SovietIvory,
                    StormSpectrumSystem.SamCoupe => OverlayButtonStyle.SamViolet,
                    StormSpectrumSystem.Zx80 or StormSpectrumSystem.Zx81 or StormSpectrumSystem.SinclairQl => OverlayButtonStyle.SinclairBlack,
                    _ => OverlayButtonStyle.SpectrumRainbow
                },
                LcdFilter = VideoFilter,
                ShowTapeDeckOverlay = true,
            };
            SystemOverlays[key] = prof;
        }
        prof.ScreenRect ??= new ScreenRectSettings();
        return prof;
    }
}

public static class SpectrumSettingsStore
{
    private static readonly object s_ioLock = new();

    public static SpectrumAppSettings Load()
    {
        lock (s_ioLock)
        {
            try
            {
                StormSpectrumPaths.EnsureDirectories();
                string path = StormSpectrumPaths.SettingsFilePath;
                if (File.Exists(path))
                {
                    string json = File.ReadAllText(path);
                    var loaded = JsonSerializer.Deserialize(json, SpectrumJsonContext.Default.SpectrumAppSettings);
                    if (loaded != null)
                    {
                        loaded.SystemSkins ??= new();
                        loaded.SystemOverlays ??= new();
                        loaded.CustomLandscapeBezelPaths ??= new();
                        loaded.CustomPortraitBezelPaths ??= new();
                        loaded.SavedControlProfiles ??= [];
                        loaded.KeyBindings ??= new();
                        loaded.XInputHotkeyBindings = loaded.XInputHotkeyBindings != null
                            ? new Dictionary<string, string>(loaded.XInputHotkeyBindings, StringComparer.OrdinalIgnoreCase)
                            : SpectrumAppSettings.CreateDefaultXInputHotkeyBindings();
                        foreach (string hk in SpectrumAppSettings.HotkeyActionKeys)
                        {
                            loaded.XInputHotkeyBindings.TryAdd(hk, string.Empty);
                        }
                        loaded.RomDirectories ??= [];
                        loaded.FavoriteRoms ??= [];
                        loaded.RecentRoms ??= [];
                        loaded.PerGameConfigs = loaded.PerGameConfigs != null
                            ? new Dictionary<string, PerGameRomConfig>(loaded.PerGameConfigs, StringComparer.OrdinalIgnoreCase)
                            : new(StringComparer.OrdinalIgnoreCase);
                        if (string.IsNullOrWhiteSpace(loaded.BiosDir))
                        {
                            loaded.BiosDir = StormSpectrumPaths.BiosDirectory;
                        }
                        if (!loaded.CompilerProfileExplicit && string.Equals(loaded.CompilerProfile, "auto", StringComparison.OrdinalIgnoreCase))
                        {
                            // Migrate legacy explicit JitMode selection cleanly if it wasn't default Auto.
                            if (loaded.JitMode == StormJitMode.Compatibility ||
                                loaded.JitMode == StormJitMode.Balanced ||
                                loaded.JitMode == StormJitMode.Performance)
                            {
                                loaded.CompilerProfile = StormCompilerProfiles.FromJitMode(loaded.JitMode);
                                loaded.CompilerProfileExplicit = true;
                            }
                        }
                        loaded.CompilerProfile = StormCompilerProfiles.Normalize(loaded.CompilerProfile);
                        loaded.JitMode = StormCompilerProfiles.ToJitMode(loaded.CompilerProfile);
                        loaded.CoverCardSize = Math.Clamp(loaded.CoverCardSize <= 0 ? 184 : loaded.CoverCardSize, 152, 256);
                        return loaded;
                    }
                }
            }
            catch (Exception ex)
            {
                Console.Error.WriteLine($"[SpectrumSettingsStore] Load fallback to defaults: {ex.Message}");
            }

            var defaults = new SpectrumAppSettings
            {
                BiosDir = StormSpectrumPaths.BiosDirectory
            };
            Save(defaults);
            return defaults;
        }
    }

    public static string SerializeToJson(SpectrumAppSettings settings)
        => JsonSerializer.Serialize(settings, SpectrumJsonContext.Default.SpectrumAppSettings);

    public static SpectrumAppSettings? DeserializeFromJson(string json)
        => JsonSerializer.Deserialize(json, SpectrumJsonContext.Default.SpectrumAppSettings);

    public static void Save(SpectrumAppSettings settings)
    {
        lock (s_ioLock)
        {
            try
            {
                StormSpectrumPaths.EnsureDirectories();
                string path = StormSpectrumPaths.SettingsFilePath;
                string tmp = path + ".tmp";
                string json = JsonSerializer.Serialize(settings, SpectrumJsonContext.Default.SpectrumAppSettings);
                File.WriteAllText(tmp, json);
                File.Move(tmp, path, overwrite: true);
            }
            catch (Exception ex)
            {
                Console.Error.WriteLine($"[SpectrumSettingsStore] Save error: {ex.Message}");
            }
        }
    }
}

public static class StormCompilerProfiles
{
    public static readonly string[] All = ["auto", "compatibility", "balanced", "performance", "ultra"];

    public static string Normalize(string? raw) => raw?.Trim().ToLowerInvariant() switch
    {
        "auto" => "auto",
        "compatibility" => "compatibility",
        "balanced" => "balanced",
        "performance" => "performance",
        "ultra" => "ultra",
        _ => "auto"
    };

    public static StormJitMode ToJitMode(string? profile) => Normalize(profile) switch
    {
        "compatibility" => StormJitMode.Compatibility,
        "balanced" => StormJitMode.Balanced,
        "performance" => StormJitMode.Performance,
        "ultra" => StormJitMode.Ultra,
        _ => StormJitMode.Auto
    };

    public static string FromJitMode(StormJitMode mode) => mode switch
    {
        StormJitMode.Compatibility => "compatibility",
        StormJitMode.Balanced => "balanced",
        StormJitMode.Performance => "performance",
        StormJitMode.Ultra => "ultra",
        _ => "auto"
    };
}
