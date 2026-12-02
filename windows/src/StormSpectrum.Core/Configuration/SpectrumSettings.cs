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

public sealed class PerGameRomConfig
{
    public StormSpectrumModel? Submodel { get; set; }
    public StormJitMode? JitMode { get; set; }
    public int? CpuTurboMhz { get; set; }
    public StormJoystickType? JoystickType { get; set; }
    public StormVideoFilter? VideoFilter { get; set; }
    public int? BorderMode { get; set; }
    public StormPaletteMode? PaletteMode { get; set; }
    public bool? AyEnabled { get; set; }
    public StormAyStereoMode? AyStereoMode { get; set; }
    public bool? TapeFastLoad { get; set; }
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
    public string Theme { get; set; } = "STORM MIDNIGHT";
    public string AccentName { get; set; } = "DefaultThemeAccent";
    public string TypographyName { get; set; } = "Inter";
    public string Language { get; set; } = "ru";
    public double UiScaleFactor { get; set; } = 0.0;
    public double WindowWidth { get; set; } = 1440;
    public double WindowHeight { get; set; } = 860;
    public bool WindowMaximized { get; set; } = false;
    public bool UiTactileAudioEnabled { get; set; } = true;
    public bool AutoCheckUpdates { get; set; } = true;
    public string DefaultUpdateSource { get; set; } = "storm";
    public bool AutoCheckGameUpdates { get; set; } = true;
    public string SkippedUpdateVersion { get; set; } = string.Empty;
    public bool Show3DBootSplash { get; set; } = true;
    public bool AutoFetchCovers { get; set; } = false;

    // Badges & Covers
    public bool ShowLibretroCovers { get; set; } = false;
    public bool ShowRaCovers { get; set; } = false;
    public bool ShowPlatformBadge { get; set; } = true;
    public bool ShowRegionBadge { get; set; } = true;
    public bool ShowHardwareBadges { get; set; } = true;
    public bool ShowRaBadge { get; set; } = true;

    // Hardware & STORM-Compiler Settings
    public StormSpectrumSystem ActiveSystem { get; set; } = StormSpectrumSystem.ZxSpectrum;
    public StormSpectrumModel ActiveSubmodel { get; set; } = StormSpectrumModel.Spec128K;
    public StormJitMode JitMode { get; set; } = StormJitMode.StormCompiler;
    public int CpuTurboMhz { get; set; } = 0; // 0 = Native, 7, 14, 28, 56
    public StormOptimizationProfile OptimizationProfile { get; set; } = StormOptimizationProfile.Balanced;
    public int RunAheadFrames { get; set; } = 0;
    public bool RewindEnabled { get; set; } = true;
    public int RewindBufferMb { get; set; } = 16;
    public int RewindInterval { get; set; } = 1;
    public float FastForwardMultiplier { get; set; } = 3.0f;
    public string BiosDir { get; set; } = string.Empty;

    // Tape & Disk
    public bool TapeFastLoad { get; set; } = true;
    public bool TapeAutoPlay { get; set; } = true;

    // Input & Joystick
    public StormJoystickType JoystickType { get; set; } = StormJoystickType.Kempston;
    public bool PhysicalKeyboardPassthrough { get; set; } = true;
    public bool VirtualKeyboardVisible { get; set; } = false;
    public bool TapeDeckOverlayVisible { get; set; } = true;
    public bool RumbleToXInput { get; set; } = true;

    // Video & Shaders
    public StormGraphicsBackend GraphicsBackend { get; set; } = StormGraphicsBackend.Vulkan;
    public int BorderMode { get; set; } = 1; // 0=None, 1=Normal, 2=Full
    public StormPaletteMode PaletteMode { get; set; } = StormPaletteMode.RgbAccurate;
    public StormVideoFilter VideoFilter { get; set; } = StormVideoFilter.CrtScanlines;
    public int FsrSharpness { get; set; } = 65;
    public int FsrQualityMode { get; set; } = 0;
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

    public Dictionary<int, SystemOverlayProfile> SystemOverlays { get; set; } = new();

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
                        loaded.KeyBindings ??= new();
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
