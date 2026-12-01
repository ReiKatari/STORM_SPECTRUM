// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using System.IO.Compression;
using System.Net;
using System.Net.Http.Headers;
using System.Net.Sockets;
using System.Text.Json;
using System.Text.Json.Serialization;
using System.Text.RegularExpressions;
using StormSpectrum.Core.Library;
using StormSpectrum.Core.Models;
using StormSpectrum.Core.Native;
using StormSpectrum.Core.Paths;
using StormSpectrum.Core.Systems;

namespace StormSpectrum.Core.Subsystems;

public enum SgwUpdateKind
{
    VersionUpdate = 0,
    TranslationAvailable = 1,
    TranslationUpdate = 2,
}

public sealed class SgwCatalogGame
{
    public int GameId { get; set; }
    public int PlatformId { get; set; }
    public StormSpectrumSystem System { get; set; } = StormSpectrumSystem.ZxSpectrum;
    public string PlatformName { get; set; } = "Sinclair ZX Spectrum";
    public string Title { get; set; } = string.Empty;
    public string OriginalTitle { get; set; } = string.Empty;
    public string FinalTitle { get; set; } = string.Empty;
    public string Version { get; set; } = string.Empty;
    public long FileSizeBytes { get; set; }
    public string SizeText { get; set; } = string.Empty;
    public bool FileExists { get; set; } = true;
    public List<string> TextLangs { get; set; } = [];
    public List<string> Regions { get; set; } = [];
    public string CoverUrl { get; set; } = string.Empty;
    public string Description { get; set; } = string.Empty;
    public string Changelog { get; set; } = string.Empty;
    public bool HasRetroAchievements { get; set; }
    public int Downloads { get; set; }
    public double AverageRating { get; set; }
    public string Md5 { get; set; } = string.Empty;
    public string Crc { get; set; } = string.Empty;
    public bool IsInMainCatalog { get; set; }
    public bool IsTranslationRelease { get; set; }
    public bool HasTranslation { get; set; }
    public bool IsStormTeam { get; set; }
    public int TranslationReleaseId { get; set; }
    public string TranslationAuthor { get; set; } = string.Empty;
    public string TranslatorTeam { get; set; } = string.Empty;
    public string TranslationVersion { get; set; } = string.Empty;
    public string TranslationType { get; set; } = string.Empty;
    public int? TranslationProgress { get; set; }
    public string TranslationNotes { get; set; } = string.Empty;
    public string TranslationFileName { get; set; } = string.Empty;
    public string DownloadUrl { get; set; } = string.Empty;
    public List<string> FallbackDownloadUrls { get; set; } = [];
    public string BaseHost { get; set; } = SgwCatalogService.PrimaryHost;
    public bool IsRussianTranslation { get; set; }

    [JsonIgnore]
    public string CleanVersion => SgwCatalogService.StripVersionPrefix(Version);

    [JsonIgnore]
    public string CleanTranslationVersion => SgwCatalogService.StripVersionPrefix(TranslationVersion);

    [JsonIgnore]
    public string EffectiveTranslator => !string.IsNullOrWhiteSpace(TranslatorTeam) ? TranslatorTeam : TranslationAuthor;

    [JsonIgnore]
    public string DisplaySize => SgwCatalogService.FormatSize(FileSizeBytes, SizeText);
}

public sealed record SgwGameUpdateInfo(
    SpectrumRomRecord LocalRom,
    SgwCatalogGame RemoteGame,
    SgwUpdateKind Kind,
    string LocalVersion,
    string RemoteVersion,
    string Summary
);

public sealed class SgwInstalledMeta
{
    public string FilePath { get; set; } = string.Empty;
    public string FileName { get; set; } = string.Empty;
    public int GameId { get; set; }
    public int ReleaseId { get; set; }
    public StormSpectrumSystem System { get; set; } = StormSpectrumSystem.ZxSpectrum;
    public string Version { get; set; } = string.Empty;
    public string TranslationVersion { get; set; } = string.Empty;
    public bool IsTranslated { get; set; }
    public bool IsStormTeam { get; set; }
    public string TranslatorTeam { get; set; } = string.Empty;
    public string Md5 { get; set; } = string.Empty;
    public string Crc32 { get; set; } = string.Empty;
    public DateTime InstalledAtUtc { get; set; } = DateTime.UtcNow;
}

public sealed record SgwDownloadProgress(long DownloadedBytes, long TotalBytes, double SpeedMbPerSec, string StatusText);

public sealed record SgwDownloadResult(bool Success, SpectrumRomRecord? NewRecord, string FinalFilePath, string? ErrorMessage = null, int? HttpStatusCode = null);

public sealed class SgwCatalogCacheFile
{
    public DateTime FetchedAtUtc { get; set; }
    public string BaseHost { get; set; } = SgwCatalogService.PrimaryHost;
    public List<SgwCatalogGame> Games { get; set; } = [];
}

/// <summary>
/// Fetches and caches the STORM GAMES WORLD catalog and /translations feed for ALL 10 LIVE MySQL
/// Spectrum/Sinclair/Soviet clone platform IDs (267, 369, 761, 762, 763, 268, 269, 266, 730, 119),
/// with stormgamesworld.ru primary + storm-games.world fallback + Smart DNS failover (87.255.6.63).
/// </summary>
public sealed partial class SgwCatalogService
{
    public const string PrimaryHost = "https://stormgamesworld.ru";
    public const string FallbackHost = "https://storm-games.world";
    public const string SgwHostname = "stormgamesworld.ru";
    public const string SgwAltHostname = "storm-games.world";
    public const string SgwFallbackIp = "87.255.6.63";
    public const string UserAgentHeader = "STORM-SPECTRUM/1.0.0 (Windows)";

    // Exact 10 LIVE MySQL SGW platform IDs
    public static readonly IReadOnlyDictionary<StormSpectrumSystem, (int PlatformId, string Name)> LivePlatformMap =
        new Dictionary<StormSpectrumSystem, (int, string)>
        {
            [StormSpectrumSystem.ZxSpectrum] = (267, "Sinclair ZX Spectrum"),
            [StormSpectrumSystem.ZxSpectrumNext] = (369, "Sinclair ZX Spectrum Next"),
            [StormSpectrumSystem.Pentagon] = (761, "Pentagon 128"),
            [StormSpectrumSystem.Scorpion] = (762, "Scorpion ZS-256"),
            [StormSpectrumSystem.AtmTurbo] = (763, "ATM Turbo"),
            [StormSpectrumSystem.Zx80] = (268, "Sinclair ZX80"),
            [StormSpectrumSystem.Zx81] = (269, "Sinclair ZX81"),
            [StormSpectrumSystem.SinclairQl] = (266, "Sinclair QL"),
            [StormSpectrumSystem.SamCoupe] = (730, "MGT SAM Coupe"),
            [StormSpectrumSystem.JupiterAce] = (119, "Jupiter Ace"),
        };

    private static readonly TimeSpan s_cacheTtl = TimeSpan.FromMinutes(15);
    private static readonly TimeSpan s_dnsTimeout = TimeSpan.FromSeconds(4);

    [GeneratedRegex(@"[^a-z0-9\u0400-\u04ff]+", RegexOptions.Compiled)]
    private static partial Regex NonAlnumRegex();

    [GeneratedRegex(@"[\u2012\u2013\u2014\u2015]", RegexOptions.Compiled)]
    private static partial Regex DashNormalizeRegex();

    private readonly HttpClient _jsonHttp;
    private readonly HttpClient _dlHttp;
    private readonly SemaphoreSlim _fetchLock = new(1, 1);
    private readonly object _metaLock = new();
    private Dictionary<string, SgwInstalledMeta>? _installedCache;

    public string? LastCatalogError { get; private set; }

    public static string CatalogCachePath => Path.Combine(StormSpectrumPaths.CacheDirectory, "sgw_catalog.json");
    public static string InstalledMetaPath => Path.Combine(StormSpectrumPaths.RootDirectory, "sgw_installed_meta.json");
    public static string CatalogCoversDirectory => Path.Combine(StormSpectrumPaths.CacheDirectory, "sgw_covers");

    public SgwCatalogService()
    {
        _jsonHttp = CreateHttpClient(TimeSpan.FromSeconds(30), DecompressionMethods.All);
        _dlHttp = CreateHttpClient(Timeout.InfiniteTimeSpan, DecompressionMethods.None);
    }

    private static HttpClient CreateHttpClient(TimeSpan timeout, DecompressionMethods decompression)
    {
        var handler = new SocketsHttpHandler
        {
            ConnectCallback = ConnectWithSgwDnsFailoverAsync,
            ConnectTimeout = TimeSpan.FromSeconds(15),
            PooledConnectionLifetime = TimeSpan.FromMinutes(5),
            AllowAutoRedirect = true,
            MaxAutomaticRedirections = 10,
            AutomaticDecompression = decompression,
        };
        var client = new HttpClient(handler)
        {
            Timeout = timeout,
            DefaultRequestVersion = HttpVersion.Version11,
            DefaultVersionPolicy = HttpVersionPolicy.RequestVersionExact,
        };
        client.DefaultRequestHeaders.UserAgent.ParseAdd(UserAgentHeader);
        return client;
    }

    private static bool IsSgwHost(string host)
    {
        if (string.IsNullOrWhiteSpace(host)) return false;
        return host.Equals(SgwHostname, StringComparison.OrdinalIgnoreCase) ||
               host.EndsWith("." + SgwHostname, StringComparison.OrdinalIgnoreCase) ||
               host.Equals(SgwAltHostname, StringComparison.OrdinalIgnoreCase) ||
               host.EndsWith("." + SgwAltHostname, StringComparison.OrdinalIgnoreCase);
    }

    private static async ValueTask<Stream> ConnectWithSgwDnsFailoverAsync(SocketsHttpConnectionContext context, CancellationToken ct)
    {
        string host = context.DnsEndPoint.Host;
        int port = context.DnsEndPoint.Port;
        bool sgwHost = IsSgwHost(host);
        var candidates = new List<IPAddress>();

        try
        {
            using var dnsCts = CancellationTokenSource.CreateLinkedTokenSource(ct);
            dnsCts.CancelAfter(s_dnsTimeout);
            foreach (var ip in await Dns.GetHostAddressesAsync(host, dnsCts.Token).ConfigureAwait(false))
            {
                if (!IPAddress.IsLoopback(ip) && !ip.Equals(IPAddress.Any) && !ip.Equals(IPAddress.IPv6Any) && !candidates.Contains(ip))
                    candidates.Add(ip);
            }
        }
        catch (OperationCanceledException) when (ct.IsCancellationRequested) { throw; }
        catch { }

        if (sgwHost)
        {
            var fb = IPAddress.Parse(SgwFallbackIp);
            if (!candidates.Contains(fb)) candidates.Add(fb);
        }

        if (candidates.Count == 0) throw new SocketException((int)SocketError.HostNotFound);

        Exception? lastEx = null;
        foreach (var ip in candidates)
        {
            ct.ThrowIfCancellationRequested();
            var socket = new Socket(ip.AddressFamily, SocketType.Stream, ProtocolType.Tcp) { NoDelay = true };
            try
            {
                await socket.ConnectAsync(new IPEndPoint(ip, port), ct).ConfigureAwait(false);
                return new NetworkStream(socket, ownsSocket: true);
            }
            catch (OperationCanceledException) { socket.Dispose(); throw; }
            catch (Exception ex) { socket.Dispose(); lastEx = ex; }
        }
        throw lastEx ?? new SocketException((int)SocketError.ConnectionRefused);
    }

    public async Task<IReadOnlyList<SgwCatalogGame>> GetCatalogAsync(bool forceRefresh = false, CancellationToken ct = default)
    {
        await _fetchLock.WaitAsync(ct).ConfigureAwait(false);
        try
        {
            LastCatalogError = null;
            if (!forceRefresh)
            {
                var cached = TryReadCatalogCache(allowExpired: false);
                if (cached != null && cached.Count > 0) return cached;
            }

            foreach (string host in new[] { PrimaryHost, FallbackHost })
            {
                try
                {
                    var live = await FetchFromHostAsync(host, ct).ConfigureAwait(false);
                    if (live.Count > 0)
                    {
                        SaveCatalogCache(host, live);
                        return live;
                    }
                }
                catch (OperationCanceledException) { throw; }
                catch (Exception ex) { LastCatalogError ??= ex.Message; }
            }

            return TryReadCatalogCache(allowExpired: true) ?? [];
        }
        finally
        {
            _fetchLock.Release();
        }
    }

    private async Task<List<SgwCatalogGame>> FetchFromHostAsync(string host, CancellationToken ct)
    {
        var mainTasks = new List<Task<List<SgwCatalogGame>>>();
        var transTasks = new List<Task<List<SgwCatalogGame>>>();

        foreach (var (sys, info) in LivePlatformMap)
        {
            mainTasks.Add(FetchGamesForPlatformAsync(host, info.PlatformId, sys, info.Name, ct));
            transTasks.Add(FetchTranslatedGamesForPlatformAsync(host, info.PlatformId, sys, info.Name, ct));
        }

        await Task.WhenAll(mainTasks.Concat(transTasks)).ConfigureAwait(false);

        var rawMain = mainTasks.SelectMany(t => t.Result).Where(g => g.GameId > 0).GroupBy(g => (g.System, g.GameId)).Select(g => g.First()).ToList();
        var rawTrans = transTasks.SelectMany(t => t.Result).Where(g => g.GameId > 0).GroupBy(g => (g.System, g.GameId)).Select(g => g.First()).ToList();

        var merged = new Dictionary<int, SgwCatalogGame>();
        var transById = rawTrans.GroupBy(t => t.GameId).ToDictionary(g => g.Key, g => g.First());

        foreach (var main in rawMain)
        {
            if (transById.TryGetValue(main.GameId, out var tr))
            {
                main.HasTranslation = true;
                main.IsTranslationRelease = true;
                main.IsRussianTranslation = true;
                main.TranslationAuthor = tr.TranslationAuthor;
                main.TranslatorTeam = tr.TranslatorTeam;
                main.TranslationVersion = tr.TranslationVersion;
                main.TranslationType = tr.TranslationType;
                main.TranslationProgress = tr.TranslationProgress;
                main.IsStormTeam = tr.IsStormTeam || main.IsStormTeam;
                if (!string.IsNullOrWhiteSpace(tr.DownloadUrl))
                {
                    main.FallbackDownloadUrls.Insert(0, main.DownloadUrl);
                    main.DownloadUrl = tr.DownloadUrl;
                }
            }
            merged[main.GameId] = main;
        }

        foreach (var tr in rawTrans)
        {
            if (!merged.ContainsKey(tr.GameId))
            {
                merged[tr.GameId] = tr;
            }
        }

        return merged.Values
            .OrderByDescending(g => g.IsStormTeam)
            .ThenByDescending(g => g.IsTranslationRelease)
            .ThenByDescending(g => g.Downloads)
            .ThenBy(g => g.Title, StringComparer.OrdinalIgnoreCase)
            .ToList();
    }

    private async Task<List<SgwCatalogGame>> FetchGamesForPlatformAsync(string host, int platformId, StormSpectrumSystem sys, string platName, CancellationToken ct)
    {
        var list = new List<SgwCatalogGame>();
        try
        {
            using var req = CreateJsonRequest($"{host}/api/games?platformId={platformId}");
            using var resp = await _jsonHttp.SendAsync(req, HttpCompletionOption.ResponseHeadersRead, ct).ConfigureAwait(false);
            if (!resp.IsSuccessStatusCode) return list;

            await using var stream = await resp.Content.ReadAsStreamAsync(ct).ConfigureAwait(false);
            using var doc = await JsonDocument.ParseAsync(stream, cancellationToken: ct).ConfigureAwait(false);
            var arr = UnwrapArray(doc.RootElement, "games", "items", "data");
            if (arr.ValueKind != JsonValueKind.Array) return list;

            foreach (var item in arr.EnumerateArray())
            {
                var parsed = ParseGameObject(item, host, platformId, sys, platName, isTranslation: false);
                if (parsed != null) list.Add(parsed);
            }
        }
        catch (OperationCanceledException) { throw; }
        catch (Exception ex) { LastCatalogError ??= ex.Message; }
        return list;
    }

    private async Task<List<SgwCatalogGame>> FetchTranslatedGamesForPlatformAsync(string host, int platformId, StormSpectrumSystem sys, string platName, CancellationToken ct)
    {
        var list = new List<SgwCatalogGame>();
        try
        {
            using var req = CreateJsonRequest($"{host}/api/translations?mode=games&platformId={platformId}&onlyTranslated=true");
            using var resp = await _jsonHttp.SendAsync(req, HttpCompletionOption.ResponseHeadersRead, ct).ConfigureAwait(false);
            if (!resp.IsSuccessStatusCode) return list;

            await using var stream = await resp.Content.ReadAsStreamAsync(ct).ConfigureAwait(false);
            using var doc = await JsonDocument.ParseAsync(stream, cancellationToken: ct).ConfigureAwait(false);
            var arr = UnwrapArray(doc.RootElement, "games", "translatedGames", "items", "data");
            if (arr.ValueKind != JsonValueKind.Array) return list;

            foreach (var item in arr.EnumerateArray())
            {
                var parsed = ParseGameObject(item, host, platformId, sys, platName, isTranslation: true);
                if (parsed != null) list.Add(parsed);
            }
        }
        catch (OperationCanceledException) { throw; }
        catch (Exception ex) { LastCatalogError ??= ex.Message; }
        return list;
    }

    private static SgwCatalogGame? ParseGameObject(JsonElement item, string host, int platformId, StormSpectrumSystem sys, string platName, bool isTranslation)
    {
        if (!isTranslation && item.TryGetProperty("fileExists", out _) && !GetBool(item, "fileExists", true))
            return null;

        int id = GetInt(item, "id");
        if (id <= 0) id = GetInt(item, "gameId");
        if (id <= 0) return null;

        string title = GetString(item, "title");
        if (string.IsNullOrWhiteSpace(title)) title = GetString(item, "name");
        if (string.IsNullOrWhiteSpace(title)) return null;

        string coverUrl = NormalizeUrl(GetString(item, "coverUrl"), host);
        if (string.IsNullOrWhiteSpace(coverUrl)) coverUrl = NormalizeUrl(GetString(item, "cover"), host);

        string dlUrl = NormalizeUrl(GetString(item, "downloadUrl"), host);
        if (string.IsNullOrWhiteSpace(dlUrl)) dlUrl = $"{host}/dl/game/{id}";

        string translator = FirstNonEmpty(GetString(item, "translatorTeam"), GetString(item, "translationAuthor"), GetString(item, "author"));
        bool hasTrans = isTranslation || GetBool(item, "hasTranslation") || !string.IsNullOrWhiteSpace(translator);

        return new SgwCatalogGame
        {
            GameId = id,
            PlatformId = platformId,
            System = sys,
            PlatformName = platName,
            Title = DashNormalizeRegex().Replace(title, "-"),
            OriginalTitle = GetString(item, "originalTitle"),
            FinalTitle = GetString(item, "finalTitle"),
            Version = StripVersionPrefix(GetString(item, "version")),
            FileSizeBytes = GetLong(item, "fileSize"),
            SizeText = GetString(item, "sizeText"),
            CoverUrl = coverUrl,
            Description = DashNormalizeRegex().Replace(GetString(item, "description"), "-"),
            Changelog = DashNormalizeRegex().Replace(GetString(item, "changelog"), "-"),
            HasRetroAchievements = GetBool(item, "hasRetroAchievements"),
            Downloads = GetInt(item, "downloads"),
            AverageRating = GetDouble(item, "averageRating"),
            Md5 = GetString(item, "md5"),
            Crc = GetString(item, "crc"),
            IsInMainCatalog = !isTranslation,
            IsTranslationRelease = isTranslation,
            HasTranslation = hasTrans,
            IsStormTeam = GetBool(item, "isStormTeam") || translator.Contains("STORM", StringComparison.OrdinalIgnoreCase),
            TranslationAuthor = translator,
            TranslatorTeam = translator,
            TranslationVersion = StripVersionPrefix(GetString(item, "translationVersion")),
            TranslationType = GetString(item, "translationType"),
            DownloadUrl = dlUrl,
            FallbackDownloadUrls = [$"{host}/dl/game/{id}", $"{host}/api/games/{id}/download"],
            BaseHost = host,
            IsRussianTranslation = hasTrans,
        };
    }

    public IReadOnlyDictionary<string, SgwGameUpdateInfo> MatchLocalGamesForUpdates(
        IReadOnlyList<SpectrumRomRecord> localRoms,
        IReadOnlyList<SgwCatalogGame> catalog)
    {
        var result = new Dictionary<string, SgwGameUpdateInfo>(StringComparer.OrdinalIgnoreCase);
        if (localRoms.Count == 0 || catalog.Count == 0) return result;

        var byNormTitle = catalog
            .GroupBy(c => NormalizeTitleKey(c.Title))
            .ToDictionary(g => g.Key, g => g.First(), StringComparer.OrdinalIgnoreCase);

        foreach (var rom in localRoms)
        {
            string key = NormalizeTitleKey(rom.GetDisplayTitle());
            if (!byNormTitle.TryGetValue(key, out var remote)) continue;
            string remoteVer = !string.IsNullOrWhiteSpace(remote.CleanTranslationVersion) ? remote.CleanTranslationVersion : remote.CleanVersion;
            if (!string.IsNullOrWhiteSpace(remoteVer))
            {
                var meta = GetInstalledMeta(rom.FilePath);
                if (meta == null || !string.Equals(StripVersionPrefix(meta.Version), remoteVer, StringComparison.OrdinalIgnoreCase))
                {
                    result[rom.FilePath] = new SgwGameUpdateInfo(
                        rom,
                        remote,
                        remote.HasTranslation ? SgwUpdateKind.TranslationAvailable : SgwUpdateKind.VersionUpdate,
                        StripVersionPrefix(meta?.Version ?? "1.0"),
                        remoteVer,
                        $"{remote.Title} ({remoteVer})"
                    );
                }
            }
        }
        return result;
    }

    public async Task<SgwDownloadResult> DownloadAndInstallAsync(
        SgwCatalogGame game,
        string destinationFolder,
        RomLibraryService library,
        IProgress<SgwDownloadProgress>? progress = null,
        CancellationToken ct = default)
    {
        Directory.CreateDirectory(destinationFolder);
        var urls = new List<string>();
        if (!string.IsNullOrWhiteSpace(game.DownloadUrl)) urls.Add(game.DownloadUrl);
        urls.AddRange(game.FallbackDownloadUrls.Where(u => !string.IsNullOrWhiteSpace(u)));

        string safeName = StormSpectrumPaths.SanitizeFileKey(game.Title);
        string tempFile = Path.Combine(destinationFolder, $"{safeName}_{game.GameId}.download");

        foreach (string url in urls.Distinct(StringComparer.OrdinalIgnoreCase))
        {
            try
            {
                using var req = new HttpRequestMessage(HttpMethod.Get, url);
                req.Headers.Accept.Add(new MediaTypeWithQualityHeaderValue("*/*"));
                using var resp = await _dlHttp.SendAsync(req, HttpCompletionOption.ResponseHeadersRead, ct).ConfigureAwait(false);
                if (!resp.IsSuccessStatusCode) continue;

                long total = resp.Content.Headers.ContentLength ?? game.FileSizeBytes;
                string? fileName = resp.Content.Headers.ContentDisposition?.FileNameStar
                    ?? resp.Content.Headers.ContentDisposition?.FileName?.Trim('"')
                    ?? Path.GetFileName(new Uri(url).AbsolutePath);
                if (string.IsNullOrWhiteSpace(fileName) || !fileName.Contains('.'))
                {
                    string ext = SpectrumSystems.Get(game.System).SupportedExtensions.FirstOrDefault() ?? ".tap";
                    fileName = $"{safeName}{ext}";
                }

                await using (var netStream = await resp.Content.ReadAsStreamAsync(ct).ConfigureAwait(false))
                await using (var fs = File.Create(tempFile))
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
                        progress?.Report(new SgwDownloadProgress(readTotal, total, mbps, fileName));
                    }
                }

                string finalPath = Path.Combine(destinationFolder, StormSpectrumPaths.SanitizeFileKey(fileName));
                if (File.Exists(finalPath)) File.Delete(finalPath);
                File.Move(tempFile, finalPath);

                // Extract if it's a zip containing a supported Spectrum file
                if (string.Equals(Path.GetExtension(finalPath), ".zip", StringComparison.OrdinalIgnoreCase) &&
                    RomLibraryService.TryExtractMediaFromZip(finalPath, out byte[] extracted, out string innerName))
                {
                    string extractedPath = Path.Combine(destinationFolder, StormSpectrumPaths.SanitizeFileKey(Path.GetFileName(innerName)));
                    await File.WriteAllBytesAsync(extractedPath, extracted, ct).ConfigureAwait(false);
                    try { File.Delete(finalPath); } catch { }
                    finalPath = extractedPath;
                }

                var rec = library.AddOrUpdateMedia(finalPath);
                SaveInstalledMeta(finalPath, new SgwInstalledMeta
                {
                    FilePath = finalPath,
                    FileName = Path.GetFileName(finalPath),
                    GameId = game.GameId,
                    ReleaseId = game.TranslationReleaseId,
                    System = game.System,
                    Version = game.CleanVersion,
                    TranslationVersion = game.CleanTranslationVersion,
                    IsTranslated = game.HasTranslation,
                    IsStormTeam = game.IsStormTeam,
                    TranslatorTeam = game.EffectiveTranslator,
                    Md5 = game.Md5,
                    Crc32 = game.Crc,
                    InstalledAtUtc = DateTime.UtcNow,
                });
                return new SgwDownloadResult(true, rec, finalPath);
            }
            catch (OperationCanceledException) { throw; }
            catch { }
            finally
            {
                if (File.Exists(tempFile)) try { File.Delete(tempFile); } catch { }
            }
        }

        return new SgwDownloadResult(false, null, string.Empty, "Download failed from all mirrors");
    }

    public SgwInstalledMeta? GetInstalledMeta(string filePath)
    {
        lock (_metaLock)
        {
            _installedCache ??= LoadInstalledMeta();
            return _installedCache.TryGetValue(filePath, out var meta) ? meta : null;
        }
    }

    private void SaveInstalledMeta(string filePath, SgwInstalledMeta meta)
    {
        lock (_metaLock)
        {
            _installedCache ??= LoadInstalledMeta();
            _installedCache[filePath] = meta;
            try
            {
                File.WriteAllText(InstalledMetaPath, JsonSerializer.Serialize(_installedCache, SpectrumJsonContext.Default.DictionaryStringSgwInstalledMeta));
            }
            catch { }
        }
    }

    private static Dictionary<string, SgwInstalledMeta> LoadInstalledMeta()
    {
        try
        {
            if (File.Exists(InstalledMetaPath))
            {
                var d = JsonSerializer.Deserialize(File.ReadAllText(InstalledMetaPath), SpectrumJsonContext.Default.DictionaryStringSgwInstalledMeta);
                if (d != null) return new Dictionary<string, SgwInstalledMeta>(d, StringComparer.OrdinalIgnoreCase);
            }
        }
        catch { }
        return new Dictionary<string, SgwInstalledMeta>(StringComparer.OrdinalIgnoreCase);
    }

    public async Task<string?> EnsureCatalogCoverAsync(SgwCatalogGame game, CancellationToken ct = default)
    {
        if (string.IsNullOrWhiteSpace(game.CoverUrl)) return null;
        try
        {
            Directory.CreateDirectory(CatalogCoversDirectory);
            string path = Path.Combine(CatalogCoversDirectory, $"sgw_{game.GameId}.jpg");
            if (File.Exists(path) && new FileInfo(path).Length > 256) return path;

            byte[] bytes = await _jsonHttp.GetByteArrayAsync(game.CoverUrl, ct).ConfigureAwait(false);
            if (bytes.Length > 256)
            {
                await File.WriteAllBytesAsync(path, bytes, ct).ConfigureAwait(false);
                return path;
            }
        }
        catch { }
        return null;
    }

    private List<SgwCatalogGame>? TryReadCatalogCache(bool allowExpired)
    {
        try
        {
            if (!File.Exists(CatalogCachePath)) return null;
            var file = JsonSerializer.Deserialize(File.ReadAllText(CatalogCachePath), SpectrumJsonContext.Default.SgwCatalogCacheFile);
            if (file == null || file.Games.Count == 0) return null;
            if (!allowExpired && DateTime.UtcNow - file.FetchedAtUtc > s_cacheTtl) return null;
            return file.Games;
        }
        catch { return null; }
    }

    private static void SaveCatalogCache(string host, List<SgwCatalogGame> games)
    {
        try
        {
            Directory.CreateDirectory(StormSpectrumPaths.CacheDirectory);
            var cache = new SgwCatalogCacheFile { FetchedAtUtc = DateTime.UtcNow, BaseHost = host, Games = games };
            File.WriteAllText(CatalogCachePath, JsonSerializer.Serialize(cache, SpectrumJsonContext.Default.SgwCatalogCacheFile));
        }
        catch { }
    }

    private static HttpRequestMessage CreateJsonRequest(string url)
    {
        var req = new HttpRequestMessage(HttpMethod.Get, url);
        req.Headers.Accept.Add(new MediaTypeWithQualityHeaderValue("application/json"));
        return req;
    }

    private static JsonElement UnwrapArray(JsonElement root, params string[] keys)
    {
        if (root.ValueKind == JsonValueKind.Array) return root;
        if (root.ValueKind == JsonValueKind.Object)
        {
            foreach (string k in keys)
            {
                if (root.TryGetProperty(k, out var prop) && prop.ValueKind == JsonValueKind.Array) return prop;
            }
        }
        return default;
    }

    private static string GetString(JsonElement el, string name)
        => el.TryGetProperty(name, out var p) && p.ValueKind == JsonValueKind.String ? (p.GetString() ?? string.Empty) : string.Empty;

    private static int GetInt(JsonElement el, string name)
    {
        if (!el.TryGetProperty(name, out var p)) return 0;
        if (p.ValueKind == JsonValueKind.Number && p.TryGetInt32(out int v)) return v;
        if (p.ValueKind == JsonValueKind.String && int.TryParse(p.GetString(), out int sv)) return sv;
        return 0;
    }

    private static long GetLong(JsonElement el, string name)
    {
        if (!el.TryGetProperty(name, out var p)) return 0;
        if (p.ValueKind == JsonValueKind.Number && p.TryGetInt64(out long v)) return v;
        if (p.ValueKind == JsonValueKind.String && long.TryParse(p.GetString(), out long sv)) return sv;
        return 0;
    }

    private static double GetDouble(JsonElement el, string name)
    {
        if (!el.TryGetProperty(name, out var p)) return 0;
        if (p.ValueKind == JsonValueKind.Number && p.TryGetDouble(out double v)) return v;
        return 0;
    }

    private static bool GetBool(JsonElement el, string name, bool def = false)
    {
        if (!el.TryGetProperty(name, out var p)) return def;
        if (p.ValueKind == JsonValueKind.True) return true;
        if (p.ValueKind == JsonValueKind.False) return false;
        if (p.ValueKind == JsonValueKind.Number && p.TryGetInt32(out int iv)) return iv != 0;
        return def;
    }

    private static string NormalizeUrl(string raw, string host)
    {
        if (string.IsNullOrWhiteSpace(raw)) return string.Empty;
        string t = raw.Trim();
        if (t.StartsWith("http://", StringComparison.OrdinalIgnoreCase) || t.StartsWith("https://", StringComparison.OrdinalIgnoreCase))
            return t;
        return t.StartsWith('/') ? $"{host}{t}" : $"{host}/{t}";
    }

    private static string FirstNonEmpty(params string[] values)
        => values.FirstOrDefault(v => !string.IsNullOrWhiteSpace(v)) ?? string.Empty;

    private static string NormalizeTitleKey(string raw)
        => NonAlnumRegex().Replace((raw ?? string.Empty).ToLowerInvariant(), "");

    public static string StripVersionPrefix(string? raw)
        => string.IsNullOrWhiteSpace(raw) ? string.Empty : raw.Trim().TrimStart('v', 'V').Trim();

    public static string FormatSize(long bytes, string fallbackText)
    {
        if (!string.IsNullOrWhiteSpace(fallbackText)) return fallbackText;
        if (bytes <= 0) return "-";
        if (bytes < 1024) return $"{bytes} B";
        if (bytes < 1024 * 1024) return $"{bytes / 1024.0:F1} KB";
        return $"{bytes / (1024.0 * 1024.0):F2} MB";
    }
}
