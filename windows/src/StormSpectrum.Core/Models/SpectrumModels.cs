// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using System.Text.Json.Serialization;
using StormSpectrum.Core.Configuration;
using StormSpectrum.Core.Native;
using StormSpectrum.Core.Subsystems;
using StormSpectrum.Core.Systems;

namespace StormSpectrum.Core.Models;

public sealed class SpectrumRomRecord
{
    public string FilePath { get; set; } = string.Empty;
    public string FileName { get; set; } = string.Empty;
    public string Title { get; set; } = string.Empty;
    public StormSpectrumSystem System { get; set; } = StormSpectrumSystem.ZxSpectrum;
    public StormSpectrumModel Submodel { get; set; } = StormSpectrumModel.Spec128K;
    public string Format { get; set; } = string.Empty;
    public string EngineName { get; set; } = "STORM CORE";
    public uint Crc32 { get; set; }
    public string Md5 { get; set; } = string.Empty;
    public string RaHash { get; set; } = string.Empty;
    public long FileSizeBytes { get; set; }
    public int TapeBlockCount { get; set; }
    public bool HasDisk { get; set; }
    public bool IsFavorite { get; set; }
    public int PlayCount { get; set; }
    public DateTime? LastPlayedUtc { get; set; }
    public string CoverLocalPath { get; set; } = string.Empty;
    public string Region { get; set; } = "World";

    // Transient STORM GAMES WORLD Direct Play cloud metadata (never serialized to local cache)
    [JsonIgnore] public bool IsCloudSgw { get; set; }
    [JsonIgnore] public int SgwGameId { get; set; }
    [JsonIgnore] public int SgwReleaseId { get; set; }
    [JsonIgnore] public string SgwDownloadUrl { get; set; } = string.Empty;
    [JsonIgnore] public List<string> SgwFallbackUrls { get; set; } = [];
    [JsonIgnore] public string SgwCoverUrl { get; set; } = string.Empty;
    [JsonIgnore] public bool SgwIsStormTeam { get; set; }
    [JsonIgnore] public string SgwTranslator { get; set; } = string.Empty;
    [JsonIgnore] public string SgwVersion { get; set; } = string.Empty;
    [JsonIgnore] public bool SgwHasTranslation { get; set; }
    [JsonIgnore] public string StreamedLocalPath { get; set; } = string.Empty;

    [JsonIgnore]
    public string SystemShortName => SpectrumSystems.GetShortName(System);

    [JsonIgnore]
    public string SystemDisplayName => SpectrumSystems.GetDisplayName(System);

    [JsonIgnore]
    public string CrcHex => Crc32.ToString("X8");

    [JsonIgnore]
    public string SizeFormatted => FileSizeBytes switch
    {
        < 1024 => $"{FileSizeBytes} B",
        < 1024 * 1024 => $"{FileSizeBytes / 1024.0:F1} KB",
        _ => $"{FileSizeBytes / (1024.0 * 1024.0):F2} MB"
    };

    public string GetDisplayTitle()
    {
        if (!string.IsNullOrWhiteSpace(Title))
        {
            string clean = Path.GetFileNameWithoutExtension(Title);
            if (!string.IsNullOrWhiteSpace(clean)) return clean;
            return Title;
        }
        return Path.GetFileNameWithoutExtension(FileName);
    }

    public string GetPerGameConfigKey()
        => !string.IsNullOrWhiteSpace(FileName) ? FileName : Title;
}

public sealed class SpectrumCheatEntry
{
    public string Name { get; set; } = string.Empty;
    public string Code { get; set; } = string.Empty;
    public bool Enabled { get; set; } = true;
}

public sealed class RetroAchievementsQueueItem
{
    public string Kind { get; set; } = "award";
    public uint TargetId { get; set; }
    public int Score { get; set; }
    public string GameHash { get; set; } = string.Empty;
    public bool Hardcore { get; set; }
    public DateTime CreatedUtc { get; set; } = DateTime.UtcNow;
}

public readonly record struct SpectrumFrameMetrics(
    int Width,
    int Height,
    float TargetFps,
    double MeasuredFps,
    double FrameTimeMs,
    int RewindAvailableFrames,
    string ActiveEngine,
    StormSpectrumSystem ActiveSystem,
    SpectrumCompilerSnapshot Compiler,
    SpectrumTapeSnapshot Tape
);

public readonly record struct SpectrumCompilerSnapshot(
    int Mode,
    bool NativeJitActive,
    ulong CompiledBlocks,
    ulong NativeJitBlocks,
    ulong CacheHits,
    ulong CacheMisses,
    ulong SmcInvalidations,
    ulong RoRomHits,
    ulong InstructionsRetired,
    uint CodeCacheUsedBytes,
    uint CodeCacheCapacityBytes,
    float EstimatedMhz
)
{
    public double HitRatePercent => (CacheHits + CacheMisses) > 0
        ? (CacheHits * 100.0) / (CacheHits + CacheMisses)
        : 0.0;

    public string ModeName => Mode switch
    {
        0 => "Interpreter (Cycle-Exact)",
        1 => "Cached Block Interpreter",
        2 => "STORM TURBO",
        _ => "STORM COMPILER",
    };
}

public readonly record struct SpectrumTapeSnapshot(
    bool Present,
    bool Playing,
    bool Recording,
    int CurrentBlock,
    int TotalBlocks,
    string BlockName
);

[JsonSourceGenerationOptions(WriteIndented = true)]
[JsonSerializable(typeof(SpectrumAppSettings))]
[JsonSerializable(typeof(PerGameRomConfig))]
[JsonSerializable(typeof(Dictionary<string, PerGameRomConfig>))]
[JsonSerializable(typeof(List<SpectrumRomRecord>))]
[JsonSerializable(typeof(List<SpectrumCheatEntry>))]
[JsonSerializable(typeof(List<RetroAchievementsQueueItem>))]
[JsonSerializable(typeof(CustomMacroButton))]
[JsonSerializable(typeof(List<CustomMacroButton>))]
[JsonSerializable(typeof(SavedControlProfile))]
[JsonSerializable(typeof(List<SavedControlProfile>))]
[JsonSerializable(typeof(Dictionary<int, string>))]
[JsonSerializable(typeof(SgwCatalogCacheFile))]
[JsonSerializable(typeof(Dictionary<string, SgwInstalledMeta>))]
internal partial class SpectrumJsonContext : JsonSerializerContext
{
}
