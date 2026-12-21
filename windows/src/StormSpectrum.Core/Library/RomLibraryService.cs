// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using System.Globalization;
using System.IO.Compression;
using System.Security.Cryptography;
using System.Text;
using System.Text.Json;
using System.Text.RegularExpressions;
using StormSpectrum.Core.Configuration;
using StormSpectrum.Core.Models;
using StormSpectrum.Core.Native;
using StormSpectrum.Core.Paths;
using StormSpectrum.Core.Systems;

namespace StormSpectrum.Core.Library;

public enum SpectrumScopeFilter
{
    AllGames = 0,
    Favorites = 1,
    RecentlyPlayed = 2,
    NeverPlayed = 3,
    WithSaves = 4,
    Translations = 5,
    RetroAchievements = 6,
}

public enum SpectrumPlatformFilter
{
    All = 0,
    ZxSpectrum = 1,
    ZxSpectrumNext = 2,
    Pentagon = 3,
    Scorpion = 4,
    AtmTurbo = 5,
    Zx80 = 6,
    Zx81 = 7,
    SinclairQl = 8,
    SamCoupe = 9,
    JupiterAce = 10,
    Favorites = 11,
    TimexSinclair2068 = 12,
}

public enum SpectrumSortMode
{
    Title = 0,
    RecentlyPlayed = 1,
    MostPlayed = 2,
    FileSize = 3,
    System = 4,
}

/// <summary>
/// Scans user media folders for all 10 ZX Spectrum / Sinclair / Soviet clone formats + .zip
/// using storm_spectrum_inspect_file, tracks Favorites and Recently Played, and caches cover art.
/// </summary>
public sealed partial class RomLibraryService
{
    [GeneratedRegex(@"\[(US|USA|EU|EUR|JP|JPN|RU|RUS|WW)\]", RegexOptions.IgnoreCase)]
    private static partial Regex RegionTagRegex();

    private readonly List<SpectrumRomRecord> _roms = [];
    private readonly object _syncLock = new();
    private readonly HttpClient _httpClient = new() { Timeout = TimeSpan.FromSeconds(14) };
    private volatile bool _showLibretroCovers;
    private volatile bool _showRaCovers;
    private string _raUsername = string.Empty;
    private string _raToken = string.Empty;

    public event Action? LibraryChanged;
    public event Action<SpectrumRomRecord>? CoverArtUpdated;

    public void NotifyCoverArtUpdated(SpectrumRomRecord rom) => CoverArtUpdated?.Invoke(rom);

    public IReadOnlyList<SpectrumRomRecord> AllRoms
    {
        get
        {
            lock (_syncLock) return _roms.ToList();
        }
    }

    public RomLibraryService()
    {
        _httpClient.DefaultRequestHeaders.UserAgent.ParseAdd("STORM-SPECTRUM/1.11.11 (Windows)");
        try
        {
            var initial = SpectrumSettingsStore.Load();
            ConfigureCoverSources(initial.ShowLibretroCovers, initial.ShowRaCovers, initial.RetroAchievementsUsername, initial.RetroAchievementsToken);
        }
        catch { }
        LoadCache();
    }

    public void ConfigureCoverSources(bool showLibretroCovers, bool showRaCovers, string? raUsername = null, string? raToken = null)
    {
        _showLibretroCovers = showLibretroCovers;
        _showRaCovers = showRaCovers;
        if (raUsername != null) _raUsername = raUsername;
        if (raToken != null) _raToken = raToken;
    }

    public Task RescanAsync(IEnumerable<string>? userFolders = null, CancellationToken ct = default)
        => ScanDirectoriesAsync(userFolders, ct);

    private void LoadCache()
    {
        try
        {
            string path = StormSpectrumPaths.LibraryCachePath;
            if (!File.Exists(path)) return;
            string json = File.ReadAllText(path);
            var list = JsonSerializer.Deserialize(json, SpectrumJsonContext.Default.ListSpectrumRomRecord);
            if (list != null)
            {
                lock (_syncLock)
                {
                    _roms.Clear();
                    _roms.AddRange(list.Where(r =>
                        !string.IsNullOrWhiteSpace(r.FilePath) &&
                        !r.IsCloudSgw &&
                        !r.FilePath.StartsWith("sgw://", StringComparison.OrdinalIgnoreCase) &&
                        (File.Exists(r.FilePath) || IsVolumeUnavailable(r.FilePath))));
                }
            }
        }
        catch { }
    }

    private void SaveCache()
    {
        try
        {
            Directory.CreateDirectory(StormSpectrumPaths.CacheDirectory);
            lock (_syncLock)
            {
                var persistable = _roms.Where(r => !r.IsCloudSgw && !r.FilePath.StartsWith("sgw://", StringComparison.OrdinalIgnoreCase)).ToList();
                string json = JsonSerializer.Serialize(persistable, SpectrumJsonContext.Default.ListSpectrumRomRecord);
                File.WriteAllText(StormSpectrumPaths.LibraryCachePath, json);
            }
        }
        catch { }
    }

    public static bool IsSupportedMediaExtension(string filePath)
    {
        string ext = Path.GetExtension(filePath);
        return !string.IsNullOrWhiteSpace(ext) && SpectrumSystems.AllSupportedMediaExtensions.Contains(ext);
    }

    public async Task ScanDirectoriesAsync(IEnumerable<string>? userFolders, CancellationToken ct = default)
    {
        var dirs = new List<string>();
        foreach (var d in StormSpectrumPaths.DiscoverRomDirectories())
        {
            if (!dirs.Contains(d, StringComparer.OrdinalIgnoreCase)) dirs.Add(d);
        }
        if (userFolders != null)
        {
            foreach (var d in userFolders)
            {
                if (!string.IsNullOrWhiteSpace(d) && !dirs.Contains(d, StringComparer.OrdinalIgnoreCase))
                {
                    dirs.Add(d);
                }
            }
        }

        var discovered = new List<SpectrumRomRecord>();
        var unreachableDirs = new List<string>();
        await Task.Run(() =>
        {
            var enumOptions = new EnumerationOptions
            {
                RecurseSubdirectories = true,
                IgnoreInaccessible = true,
                AttributesToSkip = FileAttributes.System | FileAttributes.Hidden
            };

            foreach (string dir in dirs)
            {
                if (ct.IsCancellationRequested) break;
                if (!Directory.Exists(dir))
                {
                    unreachableDirs.Add(dir);
                    continue;
                }

                try
                {
                    var files = Directory.EnumerateFiles(dir, "*.*", enumOptions)
                        .Where(IsSupportedMediaExtension);

                    foreach (string file in files)
                    {
                        if (ct.IsCancellationRequested) break;
                        var rec = InspectMediaFile(file);
                        if (rec != null) discovered.Add(rec);
                    }
                }
                catch { }
            }
        }, ct).ConfigureAwait(false);

        lock (_syncLock)
        {
            var existingMap = _roms.ToDictionary(r => r.FilePath, StringComparer.OrdinalIgnoreCase);
            var discoveredPaths = new HashSet<string>(StringComparer.OrdinalIgnoreCase);
            foreach (var rec in discovered)
            {
                discoveredPaths.Add(rec.FilePath);
                if (existingMap.TryGetValue(rec.FilePath, out var prev))
                {
                    rec.IsFavorite = prev.IsFavorite;
                    rec.PlayCount = prev.PlayCount;
                    rec.LastPlayedUtc = prev.LastPlayedUtc;
                    if (string.IsNullOrWhiteSpace(rec.CoverLocalPath)) rec.CoverLocalPath = prev.CoverLocalPath;
                    if (string.IsNullOrWhiteSpace(rec.RaHash)) rec.RaHash = prev.RaHash;
                }
            }

            // Preserve cached ROMs located on temporarily disconnected USB/SD drives or unreachable configured folders
            foreach (var prev in _roms)
            {
                if (prev.IsCloudSgw || string.IsNullOrWhiteSpace(prev.FilePath)) continue;
                if (discoveredPaths.Contains(prev.FilePath)) continue;
                bool underUnreachable = unreachableDirs.Any(u => IsUnderDirectory(prev.FilePath, u));
                if (underUnreachable || IsVolumeUnavailable(prev.FilePath))
                {
                    discovered.Add(prev);
                    discoveredPaths.Add(prev.FilePath);
                }
            }

            _roms.Clear();
            _roms.AddRange(discovered);
        }

        SaveCache();
        LibraryChanged?.Invoke();
    }

    public static bool TryExtractMediaFromZip(string zipPath, out byte[] bytes, out string innerEntryName)
    {
        bytes = [];
        innerEntryName = string.Empty;
        const long maxBytes = 64L * 1024 * 1024;
        if (string.IsNullOrWhiteSpace(zipPath) || !File.Exists(zipPath)) return false;

        try
        {
            if (zipPath.EndsWith(".7z", StringComparison.OrdinalIgnoreCase))
            {
                return TryExtractMediaFrom7z(zipPath, out bytes, out innerEntryName);
            }
            using var archive = ZipFile.OpenRead(zipPath);
            ZipArchiveEntry? match = null;
            foreach (var entry in archive.Entries)
            {
                if (string.IsNullOrEmpty(entry.Name) || entry.Length <= 0 || entry.Length > maxBytes) continue;
                string ext = Path.GetExtension(entry.Name);
                if (!string.Equals(ext, ".zip", StringComparison.OrdinalIgnoreCase) &&
                    SpectrumSystems.AllSupportedMediaExtensions.Contains(ext))
                {
                    match = entry;
                    break;
                }
            }
            if (match == null) return false;
            using var stream = match.Open();
            using var ms = new MemoryStream((int)Math.Min(match.Length, maxBytes));
            stream.CopyTo(ms);
            bytes = ms.ToArray();
            innerEntryName = match.Name;
            return bytes.Length > 0;
        }
        catch
        {
            return false;
        }
    }

    private static bool TryExtractMediaFrom7z(string archivePath, out byte[] bytes, out string innerEntryName)
    {
        bytes = [];
        innerEntryName = string.Empty;
        string? sevenZip = new[]
        {
            Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ProgramFiles), "7-Zip", "7z.exe"),
            Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ProgramFilesX86), "7-Zip", "7z.exe"),
            "7z.exe"
        }.FirstOrDefault(p => p == "7z.exe" || File.Exists(p));
        if (sevenZip == null) return false;
        string tempDir = Path.Combine(Path.GetTempPath(), "STORM_SPECTRUM_7z", Guid.NewGuid().ToString("N"));
        try
        {
            Directory.CreateDirectory(tempDir);
            var psi = new System.Diagnostics.ProcessStartInfo(sevenZip, $"x -y -o\"{tempDir}\" \"{archivePath}\"")
            {
                CreateNoWindow = true,
                UseShellExecute = false
            };
            using var proc = System.Diagnostics.Process.Start(psi);
            proc?.WaitForExit(15000);
            var match = Directory.EnumerateFiles(tempDir, "*.*", SearchOption.AllDirectories)
                .FirstOrDefault(f => SpectrumSystems.AllSupportedMediaExtensions.Contains(Path.GetExtension(f)));
            if (match != null)
            {
                bytes = File.ReadAllBytes(match);
                innerEntryName = Path.GetFileName(match);
                return bytes.Length > 0;
            }
        }
        catch { }
        finally
        {
            try { if (Directory.Exists(tempDir)) Directory.Delete(tempDir, true); } catch { }
        }
        return false;
    }

    public unsafe SpectrumRomRecord? InspectMediaFile(string filePath)
    {
        if (string.IsNullOrWhiteSpace(filePath) || !File.Exists(filePath)) return null;
        try
        {
            var fi = new FileInfo(filePath);
            if (fi.Length <= 0) return null;

            var sys = DetectSystemFromPath(filePath);
            string ext = Path.GetExtension(filePath).TrimStart('.').ToLowerInvariant();
            string title = Path.GetFileNameWithoutExtension(filePath);
            string md5 = string.Empty;
            uint crc = 0;
            int tapeBlocks = 0;
            bool hasDisk = ext is "trd" or "scl" or "fdi" or "udi" or "dsk" or "mgt" or "sad" or "sbt" or "mdv" or "win" or "img" or "flp";

            if (NativeCore.IsAvailable)
            {
                StormSpectrumMediaInfo info = default;
                if (NativeCore.storm_spectrum_inspect_file(filePath, &info) != 0)
                {
                    if (info.system >= 0 && info.system < (int)StormSpectrumSystem.Count)
                        sys = (StormSpectrumSystem)info.system;
                    string nativeTitle = info.GetTitle();
                    if (!string.IsNullOrWhiteSpace(nativeTitle) &&
                        !nativeTitle.Contains('\\') &&
                        !nativeTitle.Contains('/') &&
                        !nativeTitle.Contains(':'))
                    {
                        title = nativeTitle;
                    }
                    string nativeFmt = info.GetFormat();
                    if (!string.IsNullOrWhiteSpace(nativeFmt)) ext = nativeFmt;
                    crc = info.crc32;
                    md5 = info.GetMd5();
                    tapeBlocks = info.tape_block_count;
                    if (info.has_disk != 0) hasDisk = true;
                }
            }

            if (string.IsNullOrWhiteSpace(md5) && fi.Length < 16 * 1024 * 1024)
            {
                using var fs = File.OpenRead(filePath);
                byte[] hash = MD5.HashData(fs);
                md5 = Convert.ToHexString(hash).ToLowerInvariant();
            }

            string region = DetectRegionFromName(fi.Name);
            return new SpectrumRomRecord
            {
                FilePath = filePath,
                FileName = fi.Name,
                Title = title,
                System = sys,
                Submodel = SpectrumSystems.GetDefaultSubmodel(sys),
                Format = ext.ToUpperInvariant(),
                EngineName = SpectrumSystems.Get(sys).EngineName,
                Crc32 = crc,
                Md5 = md5,
                RaHash = md5,
                FileSizeBytes = fi.Length,
                TapeBlockCount = tapeBlocks,
                HasDisk = hasDisk,
                Region = region,
            };
        }
        catch
        {
            return null;
        }
    }

    public SpectrumRomRecord? AddOrUpdateMedia(string filePath)
    {
        var rec = InspectMediaFile(filePath);
        if (rec == null) return null;
        lock (_syncLock)
        {
            int idx = _roms.FindIndex(r => string.Equals(r.FilePath, rec.FilePath, StringComparison.OrdinalIgnoreCase));
            if (idx >= 0)
            {
                rec.IsFavorite = _roms[idx].IsFavorite;
                rec.PlayCount = _roms[idx].PlayCount;
                rec.LastPlayedUtc = _roms[idx].LastPlayedUtc;
                if (string.IsNullOrWhiteSpace(rec.CoverLocalPath)) rec.CoverLocalPath = _roms[idx].CoverLocalPath;
                _roms[idx] = rec;
            }
            else
            {
                _roms.Add(rec);
            }
        }
        SaveCache();
        LibraryChanged?.Invoke();
        return rec;
    }

    public void RemoveMedia(string filePath)
    {
        lock (_syncLock)
        {
            _roms.RemoveAll(r => string.Equals(r.FilePath, filePath, StringComparison.OrdinalIgnoreCase));
        }
        SaveCache();
        LibraryChanged?.Invoke();
    }

    public static bool IsVolumeUnavailable(string? filePath)
    {
        if (string.IsNullOrWhiteSpace(filePath)) return false;
        if (filePath.StartsWith("sgw://", StringComparison.OrdinalIgnoreCase)) return false;
        try
        {
            string? root = Path.GetPathRoot(filePath);
            if (string.IsNullOrWhiteSpace(root)) return false;
            return !Directory.Exists(root);
        }
        catch
        {
            return false;
        }
    }

    private static bool IsUnderDirectory(string filePath, string dirPath)
    {
        if (string.IsNullOrWhiteSpace(filePath) || string.IsNullOrWhiteSpace(dirPath)) return false;
        try
        {
            string normFile = Path.GetFullPath(filePath);
            string normDir = Path.GetFullPath(dirPath).TrimEnd(Path.DirectorySeparatorChar, Path.AltDirectorySeparatorChar)
                             + Path.DirectorySeparatorChar;
            return normFile.StartsWith(normDir, StringComparison.OrdinalIgnoreCase);
        }
        catch
        {
            string prefix = dirPath.TrimEnd('\\', '/') + Path.DirectorySeparatorChar;
            return filePath.StartsWith(prefix, StringComparison.OrdinalIgnoreCase);
        }
    }

    public (bool Success, string? ErrorMessage) DeleteRomFromDisk(SpectrumRomRecord rom, SpectrumAppSettings settings)
    {
        if (rom.IsCloudSgw || string.IsNullOrWhiteSpace(rom.FilePath))
        {
            return (false, "Cannot delete cloud entry");
        }

        string targetPath = rom.FilePath;
        try
        {
            var companions = CollectSafeCompanionsForDeletion(targetPath);
            if (File.Exists(targetPath))
            {
                File.Delete(targetPath);
            }
            foreach (string companion in companions)
            {
                try
                {
                    if (File.Exists(companion)) File.Delete(companion);
                }
                catch { }
            }

            lock (_syncLock)
            {
                _roms.RemoveAll(r => string.Equals(r.FilePath, targetPath, StringComparison.OrdinalIgnoreCase));
            }
            settings.FavoriteRoms.RemoveAll(p => string.Equals(p, targetPath, StringComparison.OrdinalIgnoreCase));
            settings.RecentRoms.RemoveAll(p => string.Equals(p, targetPath, StringComparison.OrdinalIgnoreCase));
            SaveCache();
            LibraryChanged?.Invoke();
            return (true, null);
        }
        catch (Exception ex)
        {
            return (false, ex.Message);
        }
    }

    private static List<string> CollectSafeCompanionsForDeletion(string descriptorPath)
    {
        var result = new List<string>();
        string ext = Path.GetExtension(descriptorPath).ToLowerInvariant();
        if (ext is not (".cue" or ".m3u")) return result;
        if (!File.Exists(descriptorPath)) return result;

        string? parentDir = Path.GetDirectoryName(descriptorPath);
        if (string.IsNullOrWhiteSpace(parentDir) || !Directory.Exists(parentDir)) return result;

        var referenced = ExtractDescriptorReferences(descriptorPath, ext);
        if (referenced.Count == 0) return result;

        var siblingRefs = new HashSet<string>(StringComparer.OrdinalIgnoreCase);
        try
        {
            foreach (string sibling in Directory.EnumerateFiles(parentDir))
            {
                if (string.Equals(sibling, descriptorPath, StringComparison.OrdinalIgnoreCase)) continue;
                string sibExt = Path.GetExtension(sibling).ToLowerInvariant();
                if (sibExt is not (".cue" or ".m3u")) continue;
                foreach (string r in ExtractDescriptorReferences(sibling, sibExt))
                {
                    siblingRefs.Add(r);
                }
            }
        }
        catch { }

        foreach (string rel in referenced)
        {
            if (siblingRefs.Contains(rel)) continue;
            string full = Path.GetFullPath(Path.Combine(parentDir, rel));
            if (IsUnderDirectory(full, parentDir) && File.Exists(full))
            {
                result.Add(full);
            }
        }
        return result;
    }

    private static HashSet<string> ExtractDescriptorReferences(string path, string ext)
    {
        var refs = new HashSet<string>(StringComparer.OrdinalIgnoreCase);
        try
        {
            foreach (string raw in File.ReadLines(path))
            {
                string line = raw.Trim();
                if (string.IsNullOrWhiteSpace(line) || line.StartsWith('#')) continue;
                if (ext == ".m3u")
                {
                    refs.Add(line.Trim('"'));
                }
                else if (line.StartsWith("FILE ", StringComparison.OrdinalIgnoreCase))
                {
                    int q1 = line.IndexOf('"');
                    int q2 = q1 >= 0 ? line.IndexOf('"', q1 + 1) : -1;
                    string? name = q1 >= 0 && q2 > q1
                        ? line.Substring(q1 + 1, q2 - q1 - 1)
                        : line.Split(' ', StringSplitOptions.RemoveEmptyEntries).Skip(1).FirstOrDefault();
                    if (!string.IsNullOrWhiteSpace(name)) refs.Add(name.Trim());
                }
            }
        }
        catch { }
        return refs;
    }

    public void SyncFavoritesAndRecents(SpectrumAppSettings settings)
    {
        lock (_syncLock)
        {
            var favSet = new HashSet<string>(settings.FavoriteRoms, StringComparer.OrdinalIgnoreCase);
            foreach (var r in _roms) r.IsFavorite = favSet.Contains(r.FilePath);
        }
    }

    public void ToggleFavorite(SpectrumRomRecord rom, SpectrumAppSettings settings)
    {
        rom.IsFavorite = !rom.IsFavorite;
        if (rom.IsFavorite)
        {
            if (!settings.FavoriteRoms.Contains(rom.FilePath, StringComparer.OrdinalIgnoreCase))
                settings.FavoriteRoms.Add(rom.FilePath);
        }
        else
        {
            settings.FavoriteRoms.RemoveAll(p => string.Equals(p, rom.FilePath, StringComparison.OrdinalIgnoreCase));
        }
        SaveCache();
        LibraryChanged?.Invoke();
    }

    public void RecordLaunch(SpectrumRomRecord rom, SpectrumAppSettings settings)
    {
        rom.PlayCount++;
        rom.LastPlayedUtc = DateTime.UtcNow;
        settings.RecentRoms.RemoveAll(p => string.Equals(p, rom.FilePath, StringComparison.OrdinalIgnoreCase));
        settings.RecentRoms.Insert(0, rom.FilePath);
        if (settings.RecentRoms.Count > 50) settings.RecentRoms.RemoveRange(50, settings.RecentRoms.Count - 50);
        SaveCache();
        LibraryChanged?.Invoke();
    }

    public IReadOnlyList<SpectrumRomRecord> QueryRoms(
        SpectrumPlatformFilter filter,
        SpectrumSortMode sort,
        string? searchQuery,
        string? modFilter = null,
        SpectrumScopeFilter scopeFilter = SpectrumScopeFilter.AllGames,
        Func<SpectrumRomRecord, bool>? isTranslatedOverride = null)
    {
        List<SpectrumRomRecord> snapshot;
        lock (_syncLock) snapshot = _roms.ToList();
        return FilterAndSort(snapshot, filter, sort, searchQuery, modFilter, scopeFilter, isTranslatedOverride);
    }

    public static IReadOnlyList<SpectrumRomRecord> FilterAndSort(
        IEnumerable<SpectrumRomRecord> snapshot,
        SpectrumPlatformFilter filter,
        SpectrumSortMode sort,
        string? searchQuery,
        string? modFilter = null,
        SpectrumScopeFilter scopeFilter = SpectrumScopeFilter.AllGames,
        Func<SpectrumRomRecord, bool>? isTranslatedOverride = null)
    {
        IEnumerable<SpectrumRomRecord> q = filter switch
        {
            SpectrumPlatformFilter.ZxSpectrum => snapshot.Where(r => r.System == StormSpectrumSystem.ZxSpectrum && !IsTimexRom(r)),
            SpectrumPlatformFilter.ZxSpectrumNext => snapshot.Where(r => r.System == StormSpectrumSystem.ZxSpectrumNext),
            SpectrumPlatformFilter.Pentagon => snapshot.Where(r => r.System == StormSpectrumSystem.Pentagon),
            SpectrumPlatformFilter.Scorpion => snapshot.Where(r => r.System == StormSpectrumSystem.Scorpion),
            SpectrumPlatformFilter.AtmTurbo => snapshot.Where(r => r.System == StormSpectrumSystem.AtmTurbo),
            SpectrumPlatformFilter.Zx80 => snapshot.Where(r => r.System == StormSpectrumSystem.Zx80),
            SpectrumPlatformFilter.Zx81 => snapshot.Where(r => r.System == StormSpectrumSystem.Zx81),
            SpectrumPlatformFilter.SinclairQl => snapshot.Where(r => r.System == StormSpectrumSystem.SinclairQl),
            SpectrumPlatformFilter.SamCoupe => snapshot.Where(r => r.System == StormSpectrumSystem.SamCoupe),
            SpectrumPlatformFilter.JupiterAce => snapshot.Where(r => r.System == StormSpectrumSystem.JupiterAce),
            SpectrumPlatformFilter.TimexSinclair2068 => snapshot.Where(IsTimexRom),
            SpectrumPlatformFilter.Favorites => snapshot.Where(r => r.IsFavorite),
            _ => snapshot
        };

        if (scopeFilter != SpectrumScopeFilter.AllGames)
        {
            HashSet<string>? saveKeys = scopeFilter == SpectrumScopeFilter.WithSaves ? CollectSaveKeys() : null;
            q = scopeFilter switch
            {
                SpectrumScopeFilter.Favorites => q.Where(r => r.IsFavorite),
                SpectrumScopeFilter.RecentlyPlayed => q.Where(r => r.PlayCount > 0 || r.LastPlayedUtc.HasValue),
                SpectrumScopeFilter.NeverPlayed => q.Where(r => r.PlayCount == 0 && !r.LastPlayedUtc.HasValue),
                SpectrumScopeFilter.WithSaves => q.Where(r => HasSavedDataForRom(r, saveKeys!)),
                SpectrumScopeFilter.Translations => q.Where(r =>
                    RomModTagExtractor.ExtractModTags(r).Count > 0 ||
                    (isTranslatedOverride != null && isTranslatedOverride(r))),
                SpectrumScopeFilter.RetroAchievements => q.Where(r => !string.IsNullOrWhiteSpace(r.RaHash)),
                _ => q
            };
        }

        if (!string.IsNullOrWhiteSpace(modFilter))
        {
            q = q.Where(r => RomModTagExtractor.MatchesFilter(r, modFilter));
        }

        if (!string.IsNullOrWhiteSpace(searchQuery))
        {
            string s = searchQuery.Trim();
            q = q.Where(r =>
                r.GetDisplayTitle().Contains(s, StringComparison.OrdinalIgnoreCase) ||
                r.FileName.Contains(s, StringComparison.OrdinalIgnoreCase) ||
                r.SystemDisplayName.Contains(s, StringComparison.OrdinalIgnoreCase) ||
                r.Format.Contains(s, StringComparison.OrdinalIgnoreCase));
        }

        q = sort switch
        {
            SpectrumSortMode.RecentlyPlayed => q.OrderByDescending(r => r.LastPlayedUtc ?? DateTime.MinValue).ThenBy(r => r.GetDisplayTitle(), StringComparer.OrdinalIgnoreCase),
            SpectrumSortMode.MostPlayed => q.OrderByDescending(r => r.PlayCount).ThenBy(r => r.GetDisplayTitle(), StringComparer.OrdinalIgnoreCase),
            SpectrumSortMode.FileSize => q.OrderByDescending(r => r.FileSizeBytes).ThenBy(r => r.GetDisplayTitle(), StringComparer.OrdinalIgnoreCase),
            SpectrumSortMode.System => q.OrderBy(r => (int)r.System).ThenBy(r => r.GetDisplayTitle(), StringComparer.OrdinalIgnoreCase),
            _ => q.OrderBy(r => r.GetDisplayTitle(), StringComparer.OrdinalIgnoreCase),
        };

        return q.ToList();
    }

    private static bool IsTimexRom(SpectrumRomRecord r)
    {
        if (r.Submodel is StormSpectrumModel.SpecTc2048 or StormSpectrumModel.SpecTc2068 or StormSpectrumModel.SpecTs2068)
            return true;
        if (string.Equals(r.Format, "DCK", StringComparison.OrdinalIgnoreCase))
            return true;
        string name = r.FileName;
        return name.Contains("TS2068", StringComparison.OrdinalIgnoreCase) ||
               name.Contains("TC2068", StringComparison.OrdinalIgnoreCase) ||
               name.Contains("TC2048", StringComparison.OrdinalIgnoreCase) ||
               name.Contains("Timex", StringComparison.OrdinalIgnoreCase);
    }

    private static HashSet<string> CollectSaveKeys()
    {
        var keys = new HashSet<string>(StringComparer.OrdinalIgnoreCase);
        try
        {
            if (Directory.Exists(StormSpectrumPaths.StatesDirectory))
            {
                foreach (string f in Directory.EnumerateFiles(StormSpectrumPaths.StatesDirectory))
                {
                    if (f.EndsWith(".png", StringComparison.OrdinalIgnoreCase)) continue;
                    string stem = Path.GetFileNameWithoutExtension(f);
                    if (!string.IsNullOrWhiteSpace(stem)) keys.Add(stem);
                }
            }
            if (Directory.Exists(StormSpectrumPaths.SavesDirectory))
            {
                foreach (string f in Directory.EnumerateFiles(StormSpectrumPaths.SavesDirectory))
                {
                    string stem = Path.GetFileNameWithoutExtension(f);
                    if (!string.IsNullOrWhiteSpace(stem)) keys.Add(stem);
                }
            }
        }
        catch { }
        return keys;
    }

    private static bool HasSavedDataForRom(SpectrumRomRecord r, HashSet<string> saveKeys)
    {
        if (saveKeys.Count == 0) return false;
        if (!r.IsCloudSgw && !string.IsNullOrWhiteSpace(r.FilePath))
        {
            string safe = StormSpectrumPaths.SanitizeFileKey(Path.GetFileNameWithoutExtension(r.FilePath));
            if (saveKeys.Contains(safe)) return true;
        }
        string titleSafe = StormSpectrumPaths.SanitizeFileKey(Path.GetFileNameWithoutExtension(r.FileName));
        return saveKeys.Contains(titleSafe);
    }

    public async Task EnsureCoverArtAsync(SpectrumRomRecord rom, CancellationToken ct = default)
    {
        if (rom.IsCloudSgw) return;
        if (!_showLibretroCovers && !_showRaCovers) return;
        if (!string.IsNullOrWhiteSpace(rom.CoverLocalPath) && File.Exists(rom.CoverLocalPath)) return;

        try
        {
            Directory.CreateDirectory(StormSpectrumPaths.CoversDirectory);
            string key = !string.IsNullOrWhiteSpace(rom.Md5) ? rom.Md5 : StormSpectrumPaths.SanitizeFileKey(rom.FileName);
            string dstPath = Path.Combine(StormSpectrumPaths.CoversDirectory, $"{key}.png");
            if (File.Exists(dstPath))
            {
                rom.CoverLocalPath = dstPath;
                CoverArtUpdated?.Invoke(rom);
                return;
            }

            if (_showLibretroCovers)
            {
                string[] repos = rom.System switch
                {
                    StormSpectrumSystem.Zx80 or StormSpectrumSystem.Zx81 or StormSpectrumSystem.JupiterAce =>
                        ["Sinclair_-_ZX_81", "Sinclair_-_ZX_Spectrum"],
                    StormSpectrumSystem.SinclairQl =>
                        ["Sinclair_-_ZX_Spectrum", "Sinclair_-_ZX_Spectrum"],
                    StormSpectrumSystem.SamCoupe =>
                        ["Sinclair_-_ZX_Spectrum", "Sinclair_-_ZX_Spectrum"],
                    _ =>
                        ["Sinclair_-_ZX_Spectrum", "Sinclair_-_ZX_Spectrum"]
                };
                string baseTitle = CleanTitleForCoverProbe(rom.GetDisplayTitle());
                string rawNoExt = Path.GetFileNameWithoutExtension(rom.FileName);
                string[] titleCandidates = new[] { baseTitle, rawNoExt }
                    .Where(s => !string.IsNullOrWhiteSpace(s))
                    .Distinct(StringComparer.OrdinalIgnoreCase)
                    .ToArray();
                string[] folders = ["Named_Boxarts", "Named_Titles", "Named_Snaps"];
                foreach (string repo in repos)
                {
                    string thumbnailsRepo = repo.Replace("_", "%20");
                    if (repo == "Sinclair_-_ZX_Spectrum")
                    {
                        foreach (var match in FindBundledZxBoxartMatches(titleCandidates, limit: 4))
                        {
                            string idxEncoded = EncodeLibretroFileName(match.FileName);
                            string[] idxUrls =
                            [
                                $"https://raw.githubusercontent.com/libretro-thumbnails/{repo}/master/{match.Folder}/{idxEncoded}",
                                $"https://thumbnails.libretro.com/{thumbnailsRepo}/{match.Folder}/{idxEncoded}",
                                $"https://cdn.jsdelivr.net/gh/libretro-thumbnails/{repo}@master/{match.Folder}/{idxEncoded}"
                            ];
                            foreach (string url in idxUrls)
                            {
                                try
                                {
                                    byte[] imgBytes = await _httpClient.GetByteArrayAsync(url, ct).ConfigureAwait(false);
                                    if (IsValidCoverImageBytes(imgBytes))
                                    {
                                        await File.WriteAllBytesAsync(dstPath, imgBytes, ct).ConfigureAwait(false);
                                        rom.CoverLocalPath = dstPath;
                                        SaveCache();
                                        CoverArtUpdated?.Invoke(rom);
                                        return;
                                    }
                                }
                                catch { }
                            }
                        }
                    }

                    foreach (string folder in folders)
                    {
                        foreach (string t in titleCandidates)
                        {
                            string clean = SanitizeLibretroCoverName(t);
                            string encoded = EncodeLibretroFileName($"{clean}.png");
                            string[] urls =
                            [
                                $"https://raw.githubusercontent.com/libretro-thumbnails/{repo}/master/{folder}/{encoded}",
                                $"https://thumbnails.libretro.com/{thumbnailsRepo}/{folder}/{encoded}",
                                $"https://cdn.jsdelivr.net/gh/libretro-thumbnails/{repo}@master/{folder}/{encoded}"
                            ];
                            foreach (string url in urls)
                            {
                                try
                                {
                                    byte[] imgBytes = await _httpClient.GetByteArrayAsync(url, ct).ConfigureAwait(false);
                                    if (IsValidCoverImageBytes(imgBytes))
                                    {
                                        await File.WriteAllBytesAsync(dstPath, imgBytes, ct).ConfigureAwait(false);
                                        rom.CoverLocalPath = dstPath;
                                        SaveCache();
                                        CoverArtUpdated?.Invoke(rom);
                                        return;
                                    }
                                }
                                catch { }
                            }
                        }
                    }
                }
            }

            if (_showRaCovers && !string.IsNullOrWhiteSpace(_raUsername) && !string.IsNullOrWhiteSpace(_raToken) && !string.IsNullOrWhiteSpace(rom.RaHash))
            {
                var idResp = await _httpClient.GetStringAsync($"https://retroachievements.org/dorequest.php?r=gameid&m={Uri.EscapeDataString(rom.RaHash)}", ct).ConfigureAwait(false);
                using var doc = JsonDocument.Parse(idResp);
                if (doc.RootElement.TryGetProperty("GameID", out var gidEl) && gidEl.TryGetInt32(out int gid) && gid > 0)
                {
                    string patchJson = await _httpClient.GetStringAsync($"https://retroachievements.org/dorequest.php?r=patch&u={Uri.EscapeDataString(_raUsername)}&t={Uri.EscapeDataString(_raToken)}&g={gid}", ct).ConfigureAwait(false);
                    using var pDoc = JsonDocument.Parse(patchJson);
                    if (pDoc.RootElement.TryGetProperty("PatchData", out var pd) && pd.TryGetProperty("ImageBoxArt", out var baEl))
                    {
                        string? rel = baEl.GetString();
                        if (!string.IsNullOrWhiteSpace(rel))
                        {
                            byte[] imgBytes = await _httpClient.GetByteArrayAsync($"https://media.retroachievements.org{rel}", ct).ConfigureAwait(false);
                            if (IsValidCoverImageBytes(imgBytes))
                            {
                                await File.WriteAllBytesAsync(dstPath, imgBytes, ct).ConfigureAwait(false);
                                rom.CoverLocalPath = dstPath;
                                SaveCache();
                                CoverArtUpdated?.Invoke(rom);
                                return;
                            }
                        }
                    }
                }
            }
        }
        catch { }
    }

    public Task PreloadAllMissingCoversAsync(CancellationToken ct = default)
    {
        if (!_showLibretroCovers && !_showRaCovers) return Task.CompletedTask;
        return Task.Run(async () =>
        {
            foreach (var r in AllRoms)
            {
                if (ct.IsCancellationRequested) break;
                if (string.IsNullOrWhiteSpace(r.CoverLocalPath))
                {
                    await EnsureCoverArtAsync(r, ct).ConfigureAwait(false);
                }
            }
        }, ct);
    }

    public void ClearCoverCache()
    {
        try
        {
            if (Directory.Exists(StormSpectrumPaths.CoversDirectory))
            {
                foreach (string f in Directory.EnumerateFiles(StormSpectrumPaths.CoversDirectory))
                {
                    try { File.Delete(f); } catch { }
                }
            }
            lock (_syncLock)
            {
                foreach (var r in _roms) r.CoverLocalPath = string.Empty;
            }
            SaveCache();
            LibraryChanged?.Invoke();
        }
        catch { }
    }

    private static StormSpectrumSystem DetectSystemFromPath(string filePath)
    {
        string ext = Path.GetExtension(filePath).ToLowerInvariant();
        return ext switch
        {
            ".nex" or ".snx" => StormSpectrumSystem.ZxSpectrumNext,
            ".o" or ".80" => StormSpectrumSystem.Zx80,
            ".p" or ".81" or ".p81" or ".t81" => StormSpectrumSystem.Zx81,
            ".ace" => StormSpectrumSystem.JupiterAce,
            ".mdv" or ".win" or ".flp" or ".img" => StormSpectrumSystem.SinclairQl,
            ".mgt" or ".sad" or ".sbt" => StormSpectrumSystem.SamCoupe,
            ".trd" or ".scl" => StormSpectrumSystem.Pentagon,
            _ => StormSpectrumSystem.ZxSpectrum
        };
    }

    private sealed record BoxartIndexEntry(string Folder, string FileName, string Normalized, HashSet<string> Tokens, int RegionScore);

    private static readonly Lazy<List<BoxartIndexEntry>> s_zxBoxartIndex = new(LoadBundledZxBoxartIndex);
    private static readonly Lazy<Dictionary<string, List<BoxartIndexEntry>>> s_zxBoxartExact = new(() =>
    {
        var map = new Dictionary<string, List<BoxartIndexEntry>>(StringComparer.Ordinal);
        foreach (var entry in s_zxBoxartIndex.Value)
        {
            if (!map.TryGetValue(entry.Normalized, out var list))
            {
                list = [];
                map[entry.Normalized] = list;
            }
            list.Add(entry);
        }
        return map;
    });

    internal static string EncodeLibretroFileName(string fileName)
        => Uri.EscapeDataString(fileName).Replace("%28", "(").Replace("%29", ")").Replace("%2C", ",").Replace("%27", "'");

    internal static IReadOnlyList<(string Folder, string FileName)> FindBundledZxBoxartMatches(IEnumerable<string> titleCandidates, int limit = 4)
    {
        var entries = s_zxBoxartIndex.Value;
        if (entries.Count == 0) return [];

        var normCandidates = titleCandidates
            .Select(NormalizeCoverTitle)
            .Where(s => !string.IsNullOrWhiteSpace(s))
            .Distinct(StringComparer.Ordinal)
            .ToList();
        if (normCandidates.Count == 0) return [];

        var exactMap = s_zxBoxartExact.Value;
        var exactMatches = new List<BoxartIndexEntry>();
        var seen = new HashSet<string>(StringComparer.OrdinalIgnoreCase);
        foreach (string norm in normCandidates)
        {
            if (exactMap.TryGetValue(norm, out var bucket))
            {
                foreach (var item in bucket.OrderByDescending(e => e.RegionScore))
                {
                    if (seen.Add($"{item.Folder}/{item.FileName}"))
                        exactMatches.Add(item);
                }
            }
        }
        if (exactMatches.Count > 0)
        {
            return exactMatches.Take(limit).Select(e => (e.Folder, e.FileName)).ToList();
        }

        var queryTokenSets = normCandidates
            .Select(n => n.Split(' ', StringSplitOptions.RemoveEmptyEntries).ToHashSet(StringComparer.Ordinal))
            .Where(t => t.Count > 0)
            .ToList();
        if (queryTokenSets.Count == 0) return [];

        var scored = new List<(BoxartIndexEntry Entry, double Score)>();
        foreach (var entry in entries)
        {
            if (entry.Tokens.Count == 0) continue;
            double best = 0.0;
            foreach (var qTokens in queryTokenSets)
            {
                int inter = 0;
                foreach (string tok in qTokens)
                {
                    if (entry.Tokens.Contains(tok)) inter++;
                }
                if (inter == 0) continue;
                int union = qTokens.Count + entry.Tokens.Count - inter;
                double jaccard = (double)inter / union;
                double bonus = Math.Min(0.08, entry.RegionScore * 0.005);
                double total = jaccard + bonus;
                if (total > best) best = total;
            }
            if (best > 0.56) scored.Add((entry, best));
        }

        return scored
            .OrderByDescending(x => x.Score)
            .Select(x => (x.Entry.Folder, x.Entry.FileName))
            .Distinct()
            .Take(limit)
            .ToList();
    }

    private static List<BoxartIndexEntry> LoadBundledZxBoxartIndex()
    {
        var list = new List<BoxartIndexEntry>();
        try
        {
            string? path = new[]
            {
                Path.Combine(AppContext.BaseDirectory, "assets", "boxart_index", "zx.txt"),
                Path.Combine(AppContext.BaseDirectory, "boxart_index", "zx.txt"),
            }.FirstOrDefault(File.Exists);

            if (string.IsNullOrEmpty(path)) return list;

            foreach (string raw in File.ReadLines(path, Encoding.UTF8))
            {
                string line = raw.Trim();
                if (line.Length == 0 || !line.EndsWith(".png", StringComparison.OrdinalIgnoreCase)) continue;
                int sep = line.IndexOf('/');
                string folder = sep > 0 && sep < line.Length - 1 ? line[..sep] : "Named_Boxarts";
                string fileName = sep > 0 && sep < line.Length - 1 ? line[(sep + 1)..] : line;
                string stem = Path.GetFileNameWithoutExtension(fileName);
                string norm = NormalizeCoverTitle(stem);
                if (string.IsNullOrWhiteSpace(norm)) continue;

                int score = folder switch
                {
                    "Named_Boxarts" => 10,
                    "Named_Titles" => 6,
                    "Named_Snaps" => 3,
                    _ => 1,
                };
                if (fileName.Contains("(Europe)", StringComparison.OrdinalIgnoreCase) ||
                    fileName.Contains("(World)", StringComparison.OrdinalIgnoreCase))
                    score += 3;
                else if (fileName.Contains("(USA)", StringComparison.OrdinalIgnoreCase))
                    score += 2;

                var tokens = norm.Split(' ', StringSplitOptions.RemoveEmptyEntries).ToHashSet(StringComparer.Ordinal);
                list.Add(new BoxartIndexEntry(folder, fileName, norm, tokens, score));
            }
        }
        catch { }
        return list;
    }

    private static string NormalizeCoverTitle(string raw)
    {
        if (string.IsNullOrWhiteSpace(raw)) return string.Empty;
        string noBrackets = Regex.Replace(raw, @"\[[^\]]*\]|\([^)]*\)", " ");
        string nfd = noBrackets.Normalize(NormalizationForm.FormD);
        var sb = new StringBuilder(nfd.Length);
        foreach (char ch in nfd)
        {
            if (CharUnicodeInfo.GetUnicodeCategory(ch) == UnicodeCategory.NonSpacingMark) continue;
            char lower = char.ToLowerInvariant(ch);
            if (lower == '&') sb.Append(' ');
            else if ((lower >= 'a' && lower <= 'z') || (lower >= '0' && lower <= '9')) sb.Append(lower);
            else sb.Append(' ');
        }
        return Regex.Replace(sb.ToString(), @"\s+", " ").Trim();
    }

    private static string CleanTitleForCoverProbe(string title)
    {
        int paren = title.IndexOfAny(['(', '[']);
        string cut = paren > 0 ? title[..paren] : title;
        return cut.Replace('_', ' ').Trim();
    }

    private static string SanitizeLibretroCoverName(string title)
    {
        var sb = new System.Text.StringBuilder(title.Length);
        foreach (char c in title.Trim())
        {
            sb.Append(c is '&' or '*' or '/' or ':' or '`' or '<' or '>' or '?' or '\\' or '|' or '"' ? '_' : c);
        }
        return sb.ToString().Trim();
    }

    private static bool IsValidCoverImageBytes(byte[] bytes)
    {
        if (bytes.Length < 64) return false;
        bool isPng = bytes[0] == 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4E && bytes[3] == 0x47;
        bool isJpg = bytes[0] == 0xFF && bytes[1] == 0xD8 && bytes[2] == 0xFF;
        bool isGif = bytes[0] == 0x47 && bytes[1] == 0x49 && bytes[2] == 0x46 && bytes[3] == 0x38;
        bool isWebp = bytes.Length >= 12 && bytes[0] == 0x52 && bytes[1] == 0x49 && bytes[2] == 0x46 && bytes[3] == 0x46 &&
                      bytes[8] == 0x57 && bytes[9] == 0x45 && bytes[10] == 0x42 && bytes[11] == 0x50;
        return isPng || isJpg || isGif || isWebp;
    }

    private static string DetectRegionFromName(string fileName)
    {
        var m = RegionTagRegex().Match(fileName);
        if (m.Success)
        {
            return m.Groups[1].Value.ToUpperInvariant() switch
            {
                "US" or "USA" => "USA",
                "EU" or "EUR" or "UK" => "EUR",
                "JP" or "JPN" => "JPN",
                "RU" or "RUS" => "RUS",
                _ => "WW"
            };
        }
        if (fileName.Contains("rus", StringComparison.OrdinalIgnoreCase) || fileName.Any(c => c is >= '\u0400' and <= '\u04FF'))
            return "RUS";
        return "WW";
    }
}
