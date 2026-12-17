// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using System.Globalization;
using System.Net.Http.Headers;
using System.Text;
using StormSpectrum.Core.Configuration;
using StormSpectrum.Core.Library;
using StormSpectrum.Core.Localization;
using StormSpectrum.Core.Models;
using StormSpectrum.Core.Native;
using StormSpectrum.Core.Paths;
using StormSpectrum.Core.Systems;

namespace StormSpectrum.Core.Subsystems;

/// <summary>
/// Merges unmatched STORM GAMES WORLD catalog entries into the main library as virtual cloud ROMs
/// when SgwDirectPlayEnabled is active, and streams them on-demand into cache/sgw_stream_cache
/// (max 512 MB LRU) without writing to user ROM folders.
/// </summary>
public static class SgwDirectPlayService
{
    public const long MaxStreamCacheBytes = 512L * 1024L * 1024L;

    public static string StreamCacheDirectory => Path.Combine(StormSpectrumPaths.CacheDirectory, "sgw_stream_cache");

    public static IReadOnlyList<SpectrumRomRecord> MergeCloudCatalogIntoLibrary(
        IReadOnlyList<SpectrumRomRecord> localRoms,
        IReadOnlyList<SgwCatalogGame> catalogGames,
        SgwCatalogService catalogService,
        SpectrumAppSettings settings)
    {
        if (catalogGames.Count == 0) return localRoms;

        var merged = new List<SpectrumRomRecord>(localRoms.Count + catalogGames.Count);
        merged.AddRange(localRoms);

        var localKeys = new HashSet<string>(StringComparer.OrdinalIgnoreCase);
        foreach (var r in localRoms)
        {
            string norm = NormalizeCloudDedupTitle(r.GetDisplayTitle());
            if (!string.IsNullOrEmpty(norm))
            {
                localKeys.Add($"{r.System}|{norm}");
            }
        }

        var favSet = new HashSet<string>(settings.FavoriteRoms, StringComparer.OrdinalIgnoreCase);
        var seenCloudKeys = new HashSet<string>(StringComparer.OrdinalIgnoreCase);

        foreach (var game in catalogGames)
        {
            if (game.GameId <= 0) continue;
            string virtualPath = $"sgw://{game.GameId}/{game.TranslationReleaseId}";
            if (!seenCloudKeys.Add(virtualPath)) continue;
            if (catalogService.IsCatalogGameInstalled(game, localRoms)) continue;

            string normTitle = NormalizeCloudDedupTitle(game.Title);
            if (!string.IsNullOrEmpty(normTitle) && localKeys.Contains($"{game.System}|{normTitle}"))
            {
                continue;
            }

            var sysMeta = SpectrumSystems.Get(game.System);
            string ext = sysMeta.SupportedExtensions.FirstOrDefault() ?? ".tap";
            string baseFileName = StormSpectrumPaths.SanitizeFileKey(
                !string.IsNullOrWhiteSpace(game.TranslationFileName)
                    ? game.TranslationFileName
                    : $"{game.Title}{ext}");
            string fmt = Path.GetExtension(baseFileName).TrimStart('.').ToUpperInvariant();
            if (string.IsNullOrWhiteSpace(fmt)) fmt = ext.TrimStart('.').ToUpperInvariant();

            string region = ResolveCloudRegion(game);
            string coverPath = FindExistingCatalogCover(game) ?? string.Empty;
            bool hasTrans = game.IsTranslationRelease || game.HasTranslation || game.IsRussianTranslation || game.IsStormTeam;

            var rec = new SpectrumRomRecord
            {
                FilePath = virtualPath,
                FileName = baseFileName,
                Title = game.Title,
                System = game.System,
                Submodel = SpectrumSystems.GetDefaultSubmodel(game.System),
                Format = fmt,
                EngineName = sysMeta.EngineName,
                Crc32 = 0,
                Md5 = game.Md5 ?? string.Empty,
                RaHash = game.Md5 ?? string.Empty,
                FileSizeBytes = Math.Max(0L, game.FileSizeBytes),
                HasDisk = fmt is "TRD" or "SCL" or "DSK" or "FDI" or "MGT" or "SAD" or "SBT" or "MDV" or "IMG" or "FLP",
                IsFavorite = favSet.Contains(virtualPath),
                CoverLocalPath = coverPath,
                Region = region,
                IsCloudSgw = true,
                SgwGameId = game.GameId,
                SgwReleaseId = game.TranslationReleaseId,
                SgwDownloadUrl = game.DownloadUrl,
                SgwFallbackUrls = game.FallbackDownloadUrls.ToList(),
                SgwCoverUrl = game.CoverUrl,
                SgwIsStormTeam = game.IsStormTeam,
                SgwTranslator = game.EffectiveTranslator,
                SgwVersion = !string.IsNullOrWhiteSpace(game.CleanTranslationVersion) ? game.CleanTranslationVersion : game.CleanVersion,
                SgwHasTranslation = hasTrans,
            };

            merged.Add(rec);
        }

        return merged;
    }

    public static string? FindCachedStreamedPath(SpectrumRomRecord rom)
    {
        try
        {
            if (!Directory.Exists(StreamCacheDirectory)) return null;
            string prefix = $"sgw_{rom.SgwGameId}_{rom.SgwReleaseId}_";
            foreach (string f in Directory.EnumerateFiles(StreamCacheDirectory))
            {
                string name = Path.GetFileName(f);
                if (name.StartsWith(prefix, StringComparison.OrdinalIgnoreCase) &&
                    !name.EndsWith(".part", StringComparison.OrdinalIgnoreCase) &&
                    !name.EndsWith(".tmp", StringComparison.OrdinalIgnoreCase))
                {
                    var fi = new FileInfo(f);
                    if (fi.Exists && fi.Length >= 128)
                    {
                        try { File.SetLastWriteTimeUtc(f, DateTime.UtcNow); } catch { }
                        return f;
                    }
                }
            }
        }
        catch
        {
        }
        return null;
    }

    public static SgwCatalogGame ToCatalogGame(SpectrumRomRecord rom) => new()
    {
        GameId = rom.SgwGameId,
        TranslationReleaseId = rom.SgwReleaseId,
        System = rom.System,
        PlatformName = rom.SystemDisplayName,
        Title = rom.Title,
        Version = rom.SgwVersion,
        TranslationVersion = rom.SgwVersion,
        FileSizeBytes = rom.FileSizeBytes,
        CoverUrl = rom.SgwCoverUrl,
        DownloadUrl = rom.SgwDownloadUrl,
        FallbackDownloadUrls = rom.SgwFallbackUrls.ToList(),
        TranslationFileName = rom.FileName,
        TranslationFileUrl = rom.SgwHasTranslation ? rom.SgwDownloadUrl : string.Empty,
        IsTranslationRelease = rom.SgwReleaseId > 0,
        HasTranslation = rom.SgwHasTranslation,
        IsRussianTranslation = rom.SgwHasTranslation,
        IsStormTeam = rom.SgwIsStormTeam,
        TranslatorTeam = rom.SgwTranslator,
        Regions = [rom.Region],
    };

    public static async Task<SgwDownloadResult> StreamAndPrepareRomAsync(
        SpectrumRomRecord rom,
        SgwCatalogService catalogService,
        IProgress<SgwDownloadProgress>? progress = null,
        CancellationToken ct = default)
    {
        string? existing = FindCachedStreamedPath(rom);
        if (!string.IsNullOrWhiteSpace(existing))
        {
            rom.StreamedLocalPath = existing;
            return new SgwDownloadResult(true, rom, existing, null, 200);
        }

        var game = ToCatalogGame(rom);
        var urls = new List<string>();
        if (!string.IsNullOrWhiteSpace(game.DownloadUrl)) urls.Add(game.DownloadUrl);
        foreach (string u in game.FallbackDownloadUrls.Where(u => !string.IsNullOrWhiteSpace(u)))
        {
            if (!urls.Contains(u, StringComparer.OrdinalIgnoreCase)) urls.Add(u);
        }
        if (urls.Count == 0)
        {
            return new SgwDownloadResult(false, null, string.Empty, "Missing download URL");
        }

        if ((game.IsTranslationRelease || game.HasTranslation) && game.TranslationReleaseId > 0)
        {
            _ = catalogService.PingTranslationDownloadCountAsync(game.BaseHost, game.TranslationReleaseId);
        }

        Directory.CreateDirectory(StreamCacheDirectory);
        string tempRawPath = Path.Combine(StreamCacheDirectory, $"sgw_{game.GameId}_{Guid.NewGuid():N}.part");
        int? lastStatus = null;
        string? lastError = null;
        bool all404 = urls.Count > 0;

        try
        {
            progress?.Report(new SgwDownloadProgress(0, Math.Max(1L, game.FileSizeBytes), 0.0, SpectrumLoc.T("SgwStreamPreparing")));

            foreach (string url in urls)
            {
                ct.ThrowIfCancellationRequested();
                try
                {
                    using var req = new HttpRequestMessage(HttpMethod.Get, url);
                    req.Headers.Accept.Add(new MediaTypeWithQualityHeaderValue("*/*"));
                    using var resp = await catalogService.DownloadHttpClient.SendAsync(req, HttpCompletionOption.ResponseHeadersRead, ct).ConfigureAwait(false);
                    lastStatus = (int)resp.StatusCode;
                    if (lastStatus != 404) all404 = false;
                    if (!resp.IsSuccessStatusCode)
                    {
                        lastError = $"HTTP {lastStatus}";
                        continue;
                    }

                    string mediaType = resp.Content.Headers.ContentType?.MediaType?.ToLowerInvariant() ?? string.Empty;
                    if (mediaType.Contains("text/html", StringComparison.Ordinal) || mediaType.Contains("application/json", StringComparison.Ordinal))
                    {
                        lastError = $"Unexpected content-type: {mediaType}";
                        continue;
                    }

                    long total = resp.Content.Headers.ContentLength ?? game.FileSizeBytes;
                    string? fileName = resp.Content.Headers.ContentDisposition?.FileNameStar
                        ?? resp.Content.Headers.ContentDisposition?.FileName?.Trim('"')
                        ?? Path.GetFileName(new Uri(url).AbsolutePath);
                    if (string.IsNullOrWhiteSpace(fileName) || !fileName.Contains('.'))
                    {
                        string ext = SpectrumSystems.Get(game.System).SupportedExtensions.FirstOrDefault() ?? ".tap";
                        fileName = !string.IsNullOrWhiteSpace(game.TranslationFileName)
                            ? game.TranslationFileName
                            : $"{StormSpectrumPaths.SanitizeFileKey(game.Title)}{ext}";
                    }

                    await using (var netStream = await resp.Content.ReadAsStreamAsync(ct).ConfigureAwait(false))
                    await using (var fs = File.Create(tempRawPath))
                    {
                        byte[] buf = new byte[65536];
                        long readTotal = 0;
                        var sw = System.Diagnostics.Stopwatch.StartNew();
                        while (true)
                        {
                            int n = await netStream.ReadAsync(buf, ct).ConfigureAwait(false);
                            if (n <= 0) break;
                            await fs.WriteAsync(buf.AsMemory(0, n), ct).ConfigureAwait(false);
                            readTotal += n;
                            double mbps = sw.Elapsed.TotalSeconds > 0.1 ? (readTotal / (1024.0 * 1024.0)) / sw.Elapsed.TotalSeconds : 0.0;
                            progress?.Report(new SgwDownloadProgress(readTotal, total, mbps, SpectrumLoc.T("SgwStreamDownloading")));
                        }
                    }

                    if (!File.Exists(tempRawPath) || new FileInfo(tempRawPath).Length == 0 || LooksLikeHtmlPrefix(tempRawPath))
                    {
                        lastError = "Downloaded payload is invalid";
                        if (File.Exists(tempRawPath)) { try { File.Delete(tempRawPath); } catch { } }
                        continue;
                    }

                    string safeName = StormSpectrumPaths.SanitizeFileKey(Path.GetFileName(fileName));
                    string rawExt = Path.GetExtension(safeName).ToLowerInvariant();
                    string finalPath;

                    if (rawExt is ".zip" or ".7z" &&
                        RomLibraryService.TryExtractMediaFromZip(tempRawPath, out byte[] extracted, out string innerName))
                    {
                        string safeInner = StormSpectrumPaths.SanitizeFileKey(Path.GetFileName(innerName));
                        finalPath = Path.Combine(StreamCacheDirectory, $"sgw_{rom.SgwGameId}_{rom.SgwReleaseId}_{safeInner}");
                        if (File.Exists(finalPath)) File.Delete(finalPath);
                        await File.WriteAllBytesAsync(finalPath, extracted, ct).ConfigureAwait(false);
                        try { File.Delete(tempRawPath); } catch { }
                    }
                    else
                    {
                        finalPath = Path.Combine(StreamCacheDirectory, $"sgw_{rom.SgwGameId}_{rom.SgwReleaseId}_{safeName}");
                        if (File.Exists(finalPath)) File.Delete(finalPath);
                        File.Move(tempRawPath, finalPath);
                    }

                    try { File.SetLastWriteTimeUtc(finalPath, DateTime.UtcNow); } catch { }
                    EnforceLruQuota(finalPath);
                    rom.StreamedLocalPath = finalPath;
                    return new SgwDownloadResult(true, rom, finalPath, null, 200);
                }
                catch (OperationCanceledException)
                {
                    throw;
                }
                catch (Exception ex)
                {
                    all404 = false;
                    lastError = ex.Message;
                }
                finally
                {
                    if (File.Exists(tempRawPath)) { try { File.Delete(tempRawPath); } catch { } }
                }
            }

            if (all404) return new SgwDownloadResult(false, null, string.Empty, SpectrumLoc.T("CatalogHttp404Error"), 404);
            return new SgwDownloadResult(false, null, string.Empty, lastError ?? "Download failed from all mirrors", lastStatus);
        }
        finally
        {
            if (File.Exists(tempRawPath)) { try { File.Delete(tempRawPath); } catch { } }
        }
    }

    public static void EnforceLruQuota(string? preserveFilePath = null)
    {
        try
        {
            if (!Directory.Exists(StreamCacheDirectory)) return;
            var files = Directory.EnumerateFiles(StreamCacheDirectory)
                .Select(p => new FileInfo(p))
                .Where(fi => fi.Exists)
                .OrderBy(fi => fi.LastWriteTimeUtc)
                .ToList();

            long total = files.Sum(f => f.Length);
            foreach (var fi in files)
            {
                if (total <= MaxStreamCacheBytes) break;
                if (!string.IsNullOrWhiteSpace(preserveFilePath) &&
                    string.Equals(fi.FullName, preserveFilePath, StringComparison.OrdinalIgnoreCase))
                {
                    continue;
                }
                try
                {
                    long len = fi.Length;
                    fi.Delete();
                    total -= len;
                }
                catch { }
            }
        }
        catch { }
    }

    private static bool LooksLikeHtmlPrefix(string path)
    {
        try
        {
            byte[] buf = new byte[64];
            using var fs = File.OpenRead(path);
            int n = fs.Read(buf, 0, buf.Length);
            if (n <= 0) return true;
            string head = Encoding.ASCII.GetString(buf, 0, n).TrimStart();
            return head.StartsWith("<!DOCTYPE", StringComparison.OrdinalIgnoreCase) ||
                   head.StartsWith("<html", StringComparison.OrdinalIgnoreCase);
        }
        catch
        {
            return false;
        }
    }

    private static string? FindExistingCatalogCover(SgwCatalogGame game)
    {
        try
        {
            if (game.GameId <= 0 || !Directory.Exists(SgwCatalogService.CatalogCoversDirectory)) return null;
            var regions = SgwCatalogService.SplitRegionStrings(game.Regions);
            string regKey = regions.Count > 0 ? string.Join("_", regions.Select(r => r.Trim().ToUpperInvariant()).Distinct()) : "WW";
            string p1 = Path.Combine(SgwCatalogService.CatalogCoversDirectory, $"sgw_{game.GameId}_{regKey}.img");
            if (File.Exists(p1) && new FileInfo(p1).Length > 256) return p1;
            string p2 = Path.Combine(SgwCatalogService.CatalogCoversDirectory, $"sgw_{game.GameId}.jpg");
            if (File.Exists(p2) && new FileInfo(p2).Length > 256) return p2;
        }
        catch { }
        return null;
    }

    private static string ResolveCloudRegion(SgwCatalogGame game)
    {
        var regions = SgwCatalogService.SplitRegionStrings(game.Regions);
        if (regions.Count > 0) return regions[0];
        if (game.IsRussianTranslation || game.HasTranslation || game.IsTranslationRelease) return "Russia";
        return "World";
    }

    private static string NormalizeCloudDedupTitle(string? raw)
    {
        if (string.IsNullOrWhiteSpace(raw)) return string.Empty;
        string s = raw.Trim();
        int idx = s.IndexOfAny(['(', '[']);
        if (idx > 0) s = s[..idx];
        var sb = new StringBuilder(s.Length);
        foreach (char c in s.ToLowerInvariant())
        {
            if (char.IsLetterOrDigit(c)) sb.Append(c);
        }
        return sb.ToString();
    }
}
