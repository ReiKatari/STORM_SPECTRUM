// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using StormSpectrum.Core.Configuration;
using StormSpectrum.Core.Native;

namespace StormSpectrum.Core.Systems;

public sealed record SpectrumSubmodelInfo(
    StormSpectrumModel Model,
    string DisplayName,
    string CpuSpec,
    string MemorySpec
);

public sealed record SpectrumSystemMetadata(
    StormSpectrumSystem System,
    int SgwPlatformId,
    string ShortCode,
    string DisplayName,
    string SgwPlatformName,
    string EngineName,
    string DefaultPaletteHex,
    StormSpectrumModel DefaultSubmodel,
    SpectrumConsoleSkin DefaultSkin,
    string[] SupportedExtensions,
    SpectrumSubmodelInfo[] Submodels
);

/// <summary>
/// Authoritative registry of all 10 STORM SPECTRUM hardware systems, submodels,
/// LIVE MySQL SGW Platform IDs, file extensions, and default procedural 3D skins.
/// </summary>
public static class SpectrumSystems
{
    public static readonly IReadOnlyList<SpectrumSystemMetadata> All =
    [
        new(
            StormSpectrumSystem.ZxSpectrum,
            267,
            "ZX",
            "Sinclair ZX Spectrum",
            "Sinclair ZX Spectrum",
            "STORM CORE",
            "#EC4899",
            StormSpectrumModel.Spec128K,
            SpectrumConsoleSkin.ZxSpectrum48KClassic,
            [".tap", ".tzx", ".z80", ".sna", ".szx", ".dsk", ".dck", ".trd", ".scl", ".rom"],
            [
                new(StormSpectrumModel.Spec16K, "ZX Spectrum 16K", "Z80A 3.5 MHz", "16 KB RAM"),
                new(StormSpectrumModel.Spec48K, "ZX Spectrum 48K", "Z80A 3.5 MHz", "48 KB RAM"),
                new(StormSpectrumModel.Spec48KNtsc, "ZX Spectrum 48K NTSC", "Z80A 3.53 MHz", "48 KB RAM"),
                new(StormSpectrumModel.Spec128K, "ZX Spectrum 128K", "Z80A 3.54 MHz + AY-3-8912", "128 KB RAM"),
                new(StormSpectrumModel.SpecPlus2, "ZX Spectrum +2", "Z80A 3.54 MHz + Datacorder", "128 KB RAM"),
                new(StormSpectrumModel.SpecPlus2A, "ZX Spectrum +2A", "Z80A 3.54 MHz", "128 KB RAM"),
                new(StormSpectrumModel.SpecPlus3, "ZX Spectrum +3", "Z80A 3.54 MHz + 3\" FDD", "128 KB RAM"),
                new(StormSpectrumModel.SpecPlus3E, "ZX Spectrum +3e", "Z80A 3.54 MHz + +3e ROM", "128 KB RAM"),
                new(StormSpectrumModel.SpecSe, "ZX Spectrum SE", "Z80A 3.54 MHz", "256 KB RAM"),
                new(StormSpectrumModel.SpecTc2048, "Timex TC2048", "Z80A 3.5 MHz", "48 KB RAM"),
                new(StormSpectrumModel.SpecTc2068, "Timex TC2068", "Z80A 3.5 MHz", "48 KB RAM"),
                new(StormSpectrumModel.SpecTs2068, "Timex TS2068", "Z80A 3.53 MHz", "48 KB RAM"),
            ]),
        new(
            StormSpectrumSystem.ZxSpectrumNext,
            369,
            "NEXT",
            "Sinclair ZX Spectrum Next",
            "Sinclair ZX Spectrum Next",
            "STORM CORE",
            "#06B6D4",
            StormSpectrumModel.NextIssue4,
            SpectrumConsoleSkin.ZxNextIssue4,
            [".nex", ".snx", ".tap", ".tzx", ".z80", ".sna"],
            [
                new(StormSpectrumModel.NextIssue2, "ZX Spectrum Next Issue 2", "Z80N 28 MHz", "768 KB - 2 MB RAM"),
                new(StormSpectrumModel.NextIssue4, "ZX Spectrum Next Issue 4", "Z80N 28/56 MHz", "2 MB RAM + Layer 2"),
            ]),
        new(
            StormSpectrumSystem.Pentagon,
            761,
            "PENT",
            "Pentagon 128",
            "Pentagon 128",
            "STORM CORE",
            "#F59E0B",
            StormSpectrumModel.Pentagon128,
            SpectrumConsoleSkin.Pentagon128Ivory,
            [".trd", ".scl", ".fdi", ".udi", ".tap", ".tzx", ".z80", ".sna"],
            [
                new(StormSpectrumModel.Pentagon128, "Pentagon 128", "Z80A 3.5 MHz + BetaDisk", "128 KB RAM"),
                new(StormSpectrumModel.Pentagon512, "Pentagon 512", "Z80A 3.5 MHz + AY", "512 KB RAM"),
                new(StormSpectrumModel.Pentagon1024, "Pentagon 1024SL", "Z80A 7 MHz Turbo", "1024 KB RAM"),
            ]),
        new(
            StormSpectrumSystem.Scorpion,
            762,
            "SCORP",
            "Scorpion ZS-256",
            "Scorpion ZS-256",
            "STORM CORE",
            "#EF4444",
            StormSpectrumModel.ScorpionZs256,
            SpectrumConsoleSkin.ScorpionZs256Steel,
            [".trd", ".scl", ".fdi", ".udi", ".tap", ".tzx", ".z80", ".sna"],
            [
                new(StormSpectrumModel.ScorpionZs256, "Scorpion ZS-256", "Z80A 3.5 MHz + ProfROM", "256 KB RAM"),
                new(StormSpectrumModel.ScorpionTurbo, "Scorpion ZS-256 Turbo+", "Z80H 7 MHz + Covox", "256 KB RAM"),
            ]),
        new(
            StormSpectrumSystem.AtmTurbo,
            763,
            "ATM",
            "ATM Turbo",
            "ATM Turbo",
            "STORM CORE",
            "#10B981",
            StormSpectrumModel.AtmTurbo2Plus,
            SpectrumConsoleSkin.AtmTurbo2Plus,
            [".trd", ".scl", ".fdi", ".tap", ".tzx", ".z80", ".sna"],
            [
                new(StormSpectrumModel.AtmTurbo1, "ATM Turbo 1", "Z80H 7 MHz + EGA", "512 KB RAM"),
                new(StormSpectrumModel.AtmTurbo2, "ATM Turbo 2", "Z80H 7 MHz + Covox", "1024 KB RAM"),
                new(StormSpectrumModel.AtmTurbo2Plus, "ATM Turbo 2+", "Z80H 7/14 MHz", "1024 KB RAM"),
            ]),
        new(
            StormSpectrumSystem.Zx80,
            268,
            "ZX80",
            "Sinclair ZX80",
            "Sinclair ZX80",
            "STORM CORE",
            "#E2E8F0",
            StormSpectrumModel.Zx8016K,
            SpectrumConsoleSkin.Zx80ClassicWhite,
            [".o", ".80"],
            [
                new(StormSpectrumModel.Zx801K, "ZX80 1K", "Z80A 3.25 MHz", "1 KB RAM"),
                new(StormSpectrumModel.Zx8016K, "ZX80 16K", "Z80A 3.25 MHz", "16 KB RAM"),
                new(StormSpectrumModel.Zx8064K, "ZX80 64K", "Z80A 3.25 MHz", "64 KB RAM"),
            ]),
        new(
            StormSpectrumSystem.Zx81,
            269,
            "ZX81",
            "Sinclair ZX81",
            "Sinclair ZX81",
            "STORM CORE",
            "#94A3B8",
            StormSpectrumModel.Zx8116K,
            SpectrumConsoleSkin.Zx81MatteBlack,
            [".p", ".81", ".p81", ".t81", ".tzx"],
            [
                new(StormSpectrumModel.Zx811K, "ZX81 1K", "Z80A 3.25 MHz", "1 KB RAM"),
                new(StormSpectrumModel.Zx8116K, "ZX81 16K", "Z80A 3.25 MHz", "16 KB RAM"),
                new(StormSpectrumModel.Zx8164K, "ZX81 64K", "Z80A 3.25 MHz", "64 KB RAM"),
                new(StormSpectrumModel.Zx81Ts1500, "Timex Sinclair 1500", "Z80A 3.25 MHz", "16 KB RAM"),
                new(StormSpectrumModel.Zx81Wrx, "ZX81 WRX Hi-Res", "Z80A 3.25 MHz", "32 KB RAM"),
            ]),
        new(
            StormSpectrumSystem.SinclairQl,
            266,
            "QL",
            "Sinclair QL",
            "Sinclair QL",
            "STORM CORE",
            "#3B82F6",
            StormSpectrumModel.Ql640K,
            SpectrumConsoleSkin.SinclairQlBlack,
            [".mdv", ".win", ".img", ".flp"],
            [
                new(StormSpectrumModel.Ql128K, "Sinclair QL 128K", "Motorola 68008 7.5 MHz", "128 KB RAM"),
                new(StormSpectrumModel.Ql640K, "Sinclair QL 640K", "Motorola 68008 7.5 MHz", "640 KB RAM"),
                new(StormSpectrumModel.Ql4Mb, "Sinclair QL Gold 4MB", "Motorola 68008 Turbo", "4 MB RAM"),
            ]),
        new(
            StormSpectrumSystem.SamCoupe,
            730,
            "SAM",
            "MGT SAM Coupe",
            "MGT SAM Coupe",
            "STORM CORE",
            "#8B5CF6",
            StormSpectrumModel.Sam512K,
            SpectrumConsoleSkin.SamCoupe512K,
            [".mgt", ".dsk", ".sad", ".sbt"],
            [
                new(StormSpectrumModel.Sam256K, "SAM Coupe 256K", "Z80B 6 MHz + SAA1099", "256 KB RAM"),
                new(StormSpectrumModel.Sam512K, "SAM Coupe 512K", "Z80B 6 MHz + SAA1099", "512 KB RAM"),
            ]),
        new(
            StormSpectrumSystem.JupiterAce,
            119,
            "ACE",
            "Jupiter Ace",
            "Jupiter Ace",
            "STORM CORE",
            "#14B8A6",
            StormSpectrumModel.Ace19K,
            SpectrumConsoleSkin.JupiterAce3K,
            [".ace", ".tap", ".bin"],
            [
                new(StormSpectrumModel.Ace3K, "Jupiter Ace 3K", "Z80A 3.25 MHz FORTH", "3 KB RAM"),
                new(StormSpectrumModel.Ace19K, "Jupiter Ace 19K", "Z80A 3.25 MHz FORTH", "19 KB RAM"),
                new(StormSpectrumModel.Ace51K, "Jupiter Ace 51K", "Z80A 3.25 MHz FORTH", "51 KB RAM"),
            ]),
    ];

    public static readonly HashSet<string> AllSupportedMediaExtensions = new(StringComparer.OrdinalIgnoreCase)
    {
        ".tap", ".tzx", ".z80", ".sna", ".szx", ".nex", ".snx",
        ".trd", ".scl", ".fdi", ".udi", ".dsk", ".dck",
        ".o", ".80", ".p", ".81", ".p81", ".t81",
        ".mdv", ".win", ".img", ".flp",
        ".mgt", ".sad", ".sbt",
        ".pzx", ".rzx", ".ace", ".rom", ".bin", ".zip", ".7z"
    };

    public static SpectrumSystemMetadata Get(StormSpectrumSystem system) =>
        All.FirstOrDefault(s => s.System == system) ?? All[0];

    public static SpectrumSystemMetadata? GetBySgwPlatformId(int platformId) =>
        All.FirstOrDefault(s => s.SgwPlatformId == platformId);

    public static string GetShortName(StormSpectrumSystem system) => Get(system).DisplayName;

    public static string GetDisplayName(StormSpectrumSystem system) => Get(system).DisplayName;

    public static string GetLinkedGroup(StormSpectrumSystem system) => system switch
    {
        StormSpectrumSystem.ZxSpectrum or StormSpectrumSystem.Pentagon or StormSpectrumSystem.Scorpion or StormSpectrumSystem.AtmTurbo => "zx_spectrum_family",
        _ => system.ToString(),
    };

    public static bool MatchesLinkedGroup(StormSpectrumSystem a, StormSpectrumSystem b) =>
        a == b || GetLinkedGroup(a) == GetLinkedGroup(b);

    public static StormSpectrumModel GetDefaultSubmodel(StormSpectrumSystem system) => Get(system).DefaultSubmodel;
}
