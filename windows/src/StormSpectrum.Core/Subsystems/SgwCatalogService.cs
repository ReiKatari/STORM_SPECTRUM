// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using System.Globalization;
using System.IO.Compression;
using System.Net;
using System.Net.Http.Headers;
using System.Net.Sockets;
using System.Text;
using System.Text.Json;
using System.Text.Json.Serialization;
using System.Text.RegularExpressions;
using StormSpectrum.Core.Configuration;
using StormSpectrum.Core.Library;
using StormSpectrum.Core.Localization;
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

public enum SgwEntryStatus
{
    NotInstalled = 0,
    Installed = 1,
    UpdateAvailable = 2,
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
    public string InternalBuild { get; set; } = string.Empty;
    public long FileSizeBytes { get; set; }
    public string SizeText { get; set; } = string.Empty;
    public bool FileExists { get; set; } = true;
    public List<string> TextLangs { get; set; } = [];
    public List<string> Regions { get; set; } = [];
    public string CodeName { get; set; } = string.Empty;
    public string SerialId { get; set; } = string.Empty;
    public string CoverUrl { get; set; } = string.Empty;
    public string Description { get; set; } = string.Empty;
    public string Changelog { get; set; } = string.Empty;
    public string Fixes { get; set; } = string.Empty;
    public bool HasRetroAchievements { get; set; }
    public int Downloads { get; set; }
    public double AverageRating { get; set; }
    public string Md5 { get; set; } = string.Empty;
    public string Crc { get; set; } = string.Empty;
    public bool IsInMainCatalog { get; set; }
    public bool IsTranslationRelease { get; set; }
    public bool HasTranslation { get; set; }
    public bool HasMods { get; set; }
    public bool IsStormTeam { get; set; }
    public int TranslationReleaseId { get; set; }
    public string TranslationAuthor { get; set; } = string.Empty;
    public string TranslatorTeam { get; set; } = string.Empty;
    public string TranslationVersion { get; set; } = string.Empty;
    public string TranslationType { get; set; } = string.Empty;
    public int? TranslationProgress { get; set; }
    public string TranslationNotes { get; set; } = string.Empty;
    public string TranslationFileName { get; set; } = string.Empty;
    public string TranslationFileUrl { get; set; } = string.Empty;
    public string DownloadUrl { get; set; } = string.Empty;
    public List<string> FallbackDownloadUrls { get; set; } = [];
    public string BaseHost { get; set; } = SgwCatalogService.PrimaryHost;
    public bool IsRussianTranslation { get; set; }
    public string CreatedAt { get; set; } = string.Empty;

    [JsonIgnore]
    public string CleanVersion => SgwCatalogService.StripVersionPrefix(Version);

    [JsonIgnore]
    public string CleanTranslationVersion => SgwCatalogService.StripVersionPrefix(TranslationVersion);

    [JsonIgnore]
    public string EffectiveTranslator => !string.IsNullOrWhiteSpace(TranslatorTeam) ? TranslatorTeam : TranslationAuthor;

    [JsonIgnore]
    public string DisplayTranslationType => SgwCatalogService.FormatTranslationType(TranslationType);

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

public sealed record SgwRomUpdateCandidate(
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
    public List<string> Regions { get; set; } = [];
    public bool IsTranslated { get; set; }
    public bool IsStormTeam { get; set; }
    public string TranslatorTeam { get; set; } = string.Empty;
    public string InternalBuild { get; set; } = string.Empty;
    public string Md5 { get; set; } = string.Empty;
    public string Crc32 { get; set; } = string.Empty;
    public DateTime InstalledAtUtc { get; set; } = DateTime.UtcNow;

    [JsonIgnore]
    public bool IsTranslation
    {
        get => IsTranslated;
        set => IsTranslated = value;
    }

    [JsonIgnore]
    public string Crc
    {
        get => Crc32;
        set => Crc32 = value;
    }
}

public sealed record SgwDownloadProgress(long DownloadedBytes, long TotalBytes, double SpeedMbPerSec, string StatusText);

public sealed record SgwDownloadResult(
    bool Success,
    SpectrumRomRecord? NewRecord,
    string FinalFilePath,
    string? ErrorMessage = null,
    int? HttpStatusCode = null);

public sealed class SgwCatalogCacheFile
{
    public DateTime FetchedAtUtc { get; set; }
    public string BaseHost { get; set; } = SgwCatalogService.PrimaryHost;
    public List<SgwCatalogGame> Games { get; set; } = [];
}

[JsonSourceGenerationOptions(WriteIndented = true)]
[JsonSerializable(typeof(SgwCatalogCacheFile))]
[JsonSerializable(typeof(SgwCatalogGame))]
[JsonSerializable(typeof(List<SgwCatalogGame>))]
[JsonSerializable(typeof(SgwInstalledMeta))]
[JsonSerializable(typeof(Dictionary<string, SgwInstalledMeta>))]
internal partial class SgwCatalogJsonContext : JsonSerializerContext
{
}

/// <summary>
/// Fetches and caches the STORM GAMES WORLD catalog and /translations feed for ALL 10 LIVE MySQL
/// Spectrum/Sinclair/Soviet clone platform IDs (267, 369, 761, 762, 763, 268, 269, 266, 730, 119),
/// with stormgamesworld.ru primary + storm-games.world fallback + Smart DNS failover (87.255.6.63),
/// matching local media files for version/translation updates and resilient HTTP/1.1 downloads.
/// </summary>
public sealed partial class SgwCatalogService
{
    public const string PrimaryHost = "https://stormgamesworld.ru";
    public const string FallbackHost = "https://storm-games.world";
    public const string SgwHostname = "stormgamesworld.ru";
    public const string SgwAltHostname = "storm-games.world";
    public const string SgwFallbackIp = "87.255.6.63";
    public const string UserAgentHeader = "STORM-SPECTRUM/1.11.15 (Windows)";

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

    private static readonly IReadOnlyDictionary<int, (StormSpectrumSystem System, string Name)> s_platformIdLookup =
        LivePlatformMap.ToDictionary(kv => kv.Value.PlatformId, kv => (kv.Key, kv.Value.Name));

    private static readonly TimeSpan s_cacheTtl = TimeSpan.FromMinutes(15);
    private static readonly TimeSpan s_dnsTimeout = TimeSpan.FromSeconds(4);

    [GeneratedRegex(@"\s*[\(\[][^\)\]]*[\)\]]", RegexOptions.Compiled)]
    private static partial Regex BracketTagRegex();

    [GeneratedRegex(@"(?:^|[\s._\-\(\[\{+,/])(?:rus|ru|russian|rusub)\s*[._\-]?\s*(?:v|ver|rev)?\s*[._\-]?\s*(\d+(?:\.\d+){1,3}(?:[a-zA-Z]+)?)(?:$|[\s._\-\)\]\}+,/])", RegexOptions.IgnoreCase | RegexOptions.Compiled)]
    private static partial Regex TranslationRusVersionRegex();

    [GeneratedRegex(@"(?:перевод|русификатор)[^\r\n]*?(?:\(\s*(?:v|ver|rev)?\s*(\d+(?:\.\d+){1,3}(?:[a-zA-Z]+)?)\s*\)|\[\s*(?:v|ver|rev)?\s*(\d+(?:\.\d+){1,3}(?:[a-zA-Z]+)?)\s*\])", RegexOptions.IgnoreCase | RegexOptions.Compiled)]
    private static partial Regex TranslationKeywordVersionRegex();

    [GeneratedRegex(@"\(\s*(?:v|ver|rev)?\s*(\d+\.\d+(?:\.\d+)?(?:[a-zA-Z]+)?)\s*\)|\[\s*(?:v|ver|rev)?\s*(\d+\.\d+(?:\.\d+)?(?:[a-zA-Z]+)?)\s*\]", RegexOptions.IgnoreCase | RegexOptions.Compiled)]
    private static partial Regex StandaloneBracketVersionRegex();

    [GeneratedRegex(@"(?:^|[\s._\-\(\[])(?:v|ver|rev)\s*[._-]?\s*(\d+(?:\.\d+)*(?:[a-zA-Z]+)?)(?:$|[\s._\-\)\]])", RegexOptions.IgnoreCase | RegexOptions.Compiled)]
    private static partial Regex ExplicitVersionRegex();

    [GeneratedRegex(@"(?:^|[\s._\-\(\[])v?(\d+(?:\.\d+){1,3}(?:[a-zA-Z]+)?)(?:$|[\s._\-\)\]])", RegexOptions.IgnoreCase | RegexOptions.Compiled)]
    private static partial Regex VersionTagRegex();

    [GeneratedRegex(@"(?:^|[\s._\-\[\(\{+,/])(?:rus|ru|russian|rusub|перевод|русификатор|storm[\s._-]*team)(?:$|[\s._\-\]\)\}+,/])", RegexOptions.IgnoreCase | RegexOptions.Compiled)]
    private static partial Regex TranslationMarkerRegex();

    [GeneratedRegex(@"[\u0400-\u04FF]", RegexOptions.Compiled)]
    private static partial Regex CyrillicRegex();

    [GeneratedRegex(@"[^a-z0-9\u0400-\u04ff]+", RegexOptions.Compiled)]
    private static partial Regex NonAlnumRegex();

    [GeneratedRegex(@"\[(US|EU|JP|AU|WW|RU|UK|ES|FR|DE|IT)\]", RegexOptions.IgnoreCase | RegexOptions.Compiled)]
    private static partial Regex RegionTagRegex();

    [GeneratedRegex(@"\((USA|Europe|Japan|Australia|World|Russia|UK|Spain|France|Germany|Italy)\)", RegexOptions.IgnoreCase | RegexOptions.Compiled)]
    private static partial Regex CoverRegionParenRegex();

    [GeneratedRegex(@"^\s*(?:Перевод|Озвучка)\s*:\s*", RegexOptions.IgnoreCase | RegexOptions.Compiled)]
    private static partial Regex LeadingModPrefixRegex();

    [GeneratedRegex(@"\b\d{2}\.\d{2}\.\d{4}\b", RegexOptions.Compiled)]
    private static partial Regex DateDdMmYyyyRegex();

    [GeneratedRegex(@"<\s*(?:br\s*/?|/p|/div|/li)\s*>", RegexOptions.IgnoreCase | RegexOptions.Compiled)]
    private static partial Regex HtmlLineBreakRegex();

    [GeneratedRegex(@"<\s*li(?:\s[^>]*)?>", RegexOptions.IgnoreCase | RegexOptions.Compiled)]
    private static partial Regex HtmlListItemRegex();

    [GeneratedRegex(@"<[^>]+>", RegexOptions.Compiled)]
    private static partial Regex HtmlTagRegex();

    [GeneratedRegex(@"&#(\d+);", RegexOptions.Compiled)]
    private static partial Regex NumericEntityDecRegex();

    [GeneratedRegex(@"&#[xX]([0-9A-Fa-f]+);", RegexOptions.Compiled)]
    private static partial Regex NumericEntityHexRegex();

    [GeneratedRegex(@"[\u2012\u2013\u2014\u2015]", RegexOptions.Compiled)]
    private static partial Regex DashNormalizeRegex();

    [GeneratedRegex(@"\[([^\]]+)\]|\(([^)]+)\)", RegexOptions.Compiled)]
    private static partial Regex BracketGroupRegex();

    [GeneratedRegex(@"\b(ZX[\s-]?Guesser|Russian Studio|Pilgrim|Siberian|Shedevr|Chief-NET|Magic Team|Kudos|Vector|Paradox|Exclusive)\b", RegexOptions.IgnoreCase | RegexOptions.Compiled)]
    private static partial Regex ThirdPartyTeamRegex();

    private sealed record ParsedModTranslation(string? Translator, string? Version, string? RawInfo);

    private sealed record ParsedTranslationRelease(
        int Id,
        int GameId,
        string Version,
        string Author,
        string TranslationType,
        int? Progress,
        string Changelog,
        string Fixes,
        string Notes,
        string FileName,
        string FileUrl,
        long FileSizeBytes,
        string InternalBuild,
        string CreatedAt,
        int Downloads,
        bool IsCurrent);

    private sealed record StreamStepOutcome(
        bool Success,
        int StatusCode,
        string? FileName,
        string? ErrorMessage);

    private readonly HttpClient _jsonHttp;
    private readonly HttpClient _dlHttp;
    private readonly SemaphoreSlim _fetchLock = new(1, 1);
    private readonly object _metaLock = new();
    private Dictionary<string, SgwInstalledMeta>? _installedCache;

    public string? LastCatalogError { get; private set; }
    internal HttpClient DownloadHttpClient => _dlHttp;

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

        var rawMain = mainTasks.SelectMany(t => t.Result)
            .Where(g => g.GameId > 0)
            .GroupBy(g => (g.System, g.GameId))
            .Select(g => g.First())
            .ToList();

        var rawTrans = transTasks.SelectMany(t => t.Result)
            .Where(g => g.GameId > 0)
            .GroupBy(g => (g.System, g.GameId, g.TranslationReleaseId))
            .Select(g => g.First())
            .ToList();

        var merged = new Dictionary<(StormSpectrumSystem System, int GameId), SgwCatalogGame>();
        var transByGame = rawTrans
            .GroupBy(t => (t.System, t.GameId))
            .ToDictionary(g => g.Key, g => g.First());

        foreach (var main in rawMain)
        {
            if (transByGame.TryGetValue((main.System, main.GameId), out var tr))
            {
                main.HasTranslation = true;
                main.IsTranslationRelease = true;
                main.IsRussianTranslation = true;
                main.TranslationReleaseId = tr.TranslationReleaseId > 0 ? tr.TranslationReleaseId : main.TranslationReleaseId;
                main.TranslationAuthor = FirstNonEmpty(tr.TranslationAuthor, main.TranslationAuthor);
                main.TranslatorTeam = FirstNonEmpty(tr.TranslatorTeam, main.TranslatorTeam);
                main.TranslationVersion = FirstNonEmpty(tr.TranslationVersion, main.TranslationVersion);
                main.TranslationType = FirstNonEmpty(tr.TranslationType, main.TranslationType);
                main.TranslationProgress = tr.TranslationProgress ?? main.TranslationProgress;
                main.TranslationNotes = FirstNonEmpty(tr.TranslationNotes, main.TranslationNotes);
                main.TranslationFileName = FirstNonEmpty(tr.TranslationFileName, main.TranslationFileName);
                main.TranslationFileUrl = FirstNonEmpty(tr.TranslationFileUrl, main.TranslationFileUrl);
                main.Changelog = FirstNonEmpty(tr.Changelog, main.Changelog);
                main.Fixes = FirstNonEmpty(tr.Fixes, main.Fixes);
                main.InternalBuild = FirstNonEmpty(tr.InternalBuild, main.InternalBuild);
                main.IsStormTeam = tr.IsStormTeam || main.IsStormTeam;
                if (tr.FileSizeBytes > 0)
                {
                    main.FileSizeBytes = tr.FileSizeBytes;
                    main.SizeText = tr.SizeText;
                }
                if (!string.IsNullOrWhiteSpace(tr.DownloadUrl))
                {
                    if (!string.IsNullOrWhiteSpace(main.DownloadUrl) &&
                        !main.FallbackDownloadUrls.Contains(main.DownloadUrl, StringComparer.OrdinalIgnoreCase))
                    {
                        main.FallbackDownloadUrls.Insert(0, main.DownloadUrl);
                    }
                    main.DownloadUrl = tr.DownloadUrl;
                    foreach (var fu in tr.FallbackDownloadUrls)
                    {
                        if (!main.FallbackDownloadUrls.Contains(fu, StringComparer.OrdinalIgnoreCase))
                            main.FallbackDownloadUrls.Add(fu);
                    }
                }
            }
            merged[(main.System, main.GameId)] = main;
        }

        foreach (var tr in rawTrans)
        {
            if (!merged.ContainsKey((tr.System, tr.GameId)))
            {
                merged[(tr.System, tr.GameId)] = tr;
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
            using var req = CreateJsonRequest($"{host}/api/games?platformId={platformId}&limit=1000");
            using var resp = await _jsonHttp.SendAsync(req, HttpCompletionOption.ResponseHeadersRead, ct).ConfigureAwait(false);
            if (!resp.IsSuccessStatusCode) return list;

            await using var stream = await resp.Content.ReadAsStreamAsync(ct).ConfigureAwait(false);
            using var doc = await JsonDocument.ParseAsync(stream, cancellationToken: ct).ConfigureAwait(false);
            var arr = UnwrapArray(doc.RootElement, "games", "items", "data");
            if (arr.ValueKind != JsonValueKind.Array) return list;

            foreach (var item in arr.EnumerateArray())
            {
                var parsed = ParseGameObject(item, host, platformId, sys, platName, isTranslation: false);
                if (parsed != null)
                {
                    var rel = PickBestTranslationRelease(item, parsed.GameId);
                    if (rel != null) ApplyTranslationReleaseToGame(parsed, rel, host);
                    list.Add(parsed);
                }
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
            using var req = CreateJsonRequest($"{host}/api/translations?mode=games&platformId={platformId}&onlyTranslated=true&limit=1000");
            using var resp = await _jsonHttp.SendAsync(req, HttpCompletionOption.ResponseHeadersRead, ct).ConfigureAwait(false);
            if (!resp.IsSuccessStatusCode) return list;

            await using var stream = await resp.Content.ReadAsStreamAsync(ct).ConfigureAwait(false);
            using var doc = await JsonDocument.ParseAsync(stream, cancellationToken: ct).ConfigureAwait(false);
            var arr = UnwrapArray(doc.RootElement, "translatedGames", "games", "items", "data");
            if (arr.ValueKind != JsonValueKind.Array) return list;

            foreach (var item in arr.EnumerateArray())
            {
                int itemPlatId = GetInt(item, "platformId");
                StormSpectrumSystem resolvedSys = sys;
                string resolvedPlatName = platName;
                int resolvedPlatId = platformId;
                if (itemPlatId > 0)
                {
                    if (!s_platformIdLookup.TryGetValue(itemPlatId, out var found)) continue;
                    resolvedSys = found.System;
                    resolvedPlatName = found.Name;
                    resolvedPlatId = itemPlatId;
                }

                var parsed = ParseGameObject(item, host, resolvedPlatId, resolvedSys, resolvedPlatName, isTranslation: true);
                if (parsed == null) continue;

                var best = PickBestTranslationRelease(item, parsed.GameId);
                if (best != null) ApplyTranslationReleaseToGame(parsed, best, host);
                list.Add(parsed);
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

        string title = FirstNonEmpty(
            GetString(item, "title"),
            GetString(item, "correctTitle"),
            GetString(item, "correctTitle2"),
            GetString(item, "name"),
            GetString(item, "finalTitle"));
        if (string.IsNullOrWhiteSpace(title)) return null;

        string finalTitle = FirstNonEmpty(GetString(item, "finalTitle"), title);
        var regions = ExtractRegions(item, finalTitle);
        string coverUrl = NormalizeUrl(FirstNonEmpty(GetString(item, "cover"), GetString(item, "coverUrl"), GetString(item, "boxArtUrl")), host);

        string rawGameVersion = StripVersionPrefix(GetString(item, "version"));
        string version = !string.IsNullOrWhiteSpace(rawGameVersion) || !isTranslation
            ? rawGameVersion
            : FirstNonEmpty(StripVersionPrefix(GetString(item, "rusVersion")), StripVersionPrefix(GetString(item, "translationVersion")));

        long size = GetLong(item, "fileSizeBytes");
        if (size <= 0) size = GetLong(item, "fileSize");
        if (size <= 0) size = GetLong(item, "sizeBytes");

        bool hasMods = item.TryGetProperty("mods", out var modsEl) && modsEl.ValueKind == JsonValueKind.Array && modsEl.GetArrayLength() > 0;
        var modTranslation = hasMods ? ParseModsTranslationInfo(modsEl) : new ParsedModTranslation(null, null, null);

        string apiTranslator = FirstNonEmpty(GetString(item, "translatorTeam"), GetString(item, "translationAuthor"), GetString(item, "translator"), GetString(item, "team"), GetString(item, "author"));
        string translator = FirstNonEmpty(apiTranslator, modTranslation.Translator);

        string translationVersion = FirstNonEmpty(
            StripVersionPrefix(GetString(item, "translationVersion")),
            modTranslation.Version);

        var langs = GetStringList(item, "textLangs");
        bool hasModTranslation = !string.IsNullOrWhiteSpace(modTranslation.Translator) ||
                                 !string.IsNullOrWhiteSpace(modTranslation.Version) ||
                                 !string.IsNullOrWhiteSpace(modTranslation.RawInfo);
        bool hasTrans = isTranslation ||
                        GetBool(item, "hasTranslation") ||
                        !string.IsNullOrWhiteSpace(translator) ||
                        hasModTranslation ||
                        IsRussianCatalogMetadata(title, finalTitle, langs, regions);

        int releaseId = GetInt(item, "latestReleaseId");
        if (releaseId <= 0) releaseId = GetInt(item, "releaseId");

        string staticFileUrl = NormalizeUrl(FirstNonEmpty(GetString(item, "downloadUrl"), GetString(item, "fileUrl"), GetString(item, "url")), host);

        var urls = new List<string>();
        void AddUrl(string? u)
        {
            if (!string.IsNullOrWhiteSpace(u) && !urls.Contains(u, StringComparer.OrdinalIgnoreCase))
                urls.Add(u);
        }

        if (!isTranslation)
        {
            AddUrl(staticFileUrl);
            AddUrl($"{host}/api/games/{id}/download");
            AddUrl($"{host}/dl/game/{id}");
        }
        else
        {
            AddUrl(staticFileUrl);
            if (releaseId > 0) AddUrl($"{host}/dl/{releaseId}");
            AddUrl($"{host}/dl/game/{id}");
            AddUrl($"{host}/api/games/{id}/download");
        }

        string primaryDl = urls.Count > 0 ? urls[0] : $"{host}/dl/game/{id}";

        return new SgwCatalogGame
        {
            GameId = id,
            PlatformId = platformId,
            System = sys,
            PlatformName = platName,
            Title = DashNormalizeRegex().Replace(title, "-"),
            OriginalTitle = DashNormalizeRegex().Replace(FirstNonEmpty(GetString(item, "originalTitle"), GetString(item, "title")), "-"),
            FinalTitle = DashNormalizeRegex().Replace(finalTitle, "-"),
            Version = version,
            FileSizeBytes = size,
            SizeText = FirstNonEmpty(GetString(item, "sizeText"), GetString(item, "size")),
            FileExists = GetBool(item, "fileExists", true),
            TextLangs = langs,
            Regions = regions,
            CodeName = GetString(item, "codeName").ToUpperInvariant(),
            SerialId = GetString(item, "serialId").ToUpperInvariant(),
            CoverUrl = coverUrl,
            Description = StripHtmlTagsAndEntities(GetString(item, "description")),
            Changelog = StripHtmlTagsAndEntities(GetString(item, "changelog")),
            Fixes = StripHtmlTagsAndEntities(GetString(item, "fixes")),
            HasRetroAchievements = HasRaFlag(item),
            Downloads = GetInt(item, "downloads"),
            AverageRating = GetDouble(item, "averageRating"),
            Md5 = GetString(item, "md5"),
            Crc = GetString(item, "crc"),
            IsInMainCatalog = !isTranslation,
            IsTranslationRelease = isTranslation,
            HasTranslation = hasTrans,
            HasMods = hasMods,
            IsStormTeam = GetBool(item, "isStormTeam") || translator.Contains("STORM", StringComparison.OrdinalIgnoreCase),
            TranslationReleaseId = releaseId,
            TranslationAuthor = translator,
            TranslatorTeam = translator,
            TranslationVersion = translationVersion,
            TranslationType = GetString(item, "translationType"),
            TranslationProgress = ParseProgressPercent(item),
            TranslationFileUrl = staticFileUrl,
            DownloadUrl = primaryDl,
            FallbackDownloadUrls = urls.Skip(1).ToList(),
            BaseHost = host,
            IsRussianTranslation = hasTrans,
        };
    }

    private static ParsedTranslationRelease? PickBestTranslationRelease(JsonElement gameObj, int gameId)
    {
        if (!gameObj.TryGetProperty("translationReleases", out var relArr) || relArr.ValueKind != JsonValueKind.Array || relArr.GetArrayLength() == 0)
            return null;

        var candidates = new List<ParsedTranslationRelease>();
        foreach (var o in relArr.EnumerateArray())
        {
            if (GetBool(o, "isDeleted", false) || !string.IsNullOrWhiteSpace(GetString(o, "deletedAt")))
                continue;
            int id = GetInt(o, "id");
            string fileUrl = FirstNonEmpty(GetString(o, "fileUrl"), GetString(o, "url"));
            if (string.IsNullOrWhiteSpace(fileUrl) && id <= 0) continue;

            string version = StripVersionPrefix(GetString(o, "version"));
            string author = FirstNonEmpty(GetString(o, "author"), GetString(o, "translator"), GetString(o, "team"));
            string translationType = FirstNonEmpty(GetString(o, "translationType"), GetString(o, "type"));
            int? progress = ParseProgressPercent(o);
            string fileName = FirstNonEmpty(GetString(o, "fileName"), GetString(o, "filename"));

            string changelog = StripHtmlTagsAndEntities(GetString(o, "changelog"));
            string fixes = StripHtmlTagsAndEntities(GetString(o, "fixes"));
            var noteParts = new List<string>();
            if (!string.IsNullOrWhiteSpace(changelog)) noteParts.Add(changelog);
            if (!string.IsNullOrWhiteSpace(fixes) && !string.Equals(changelog, fixes, StringComparison.Ordinal))
                noteParts.Add(fixes);
            string notes = noteParts.Count > 0
                ? string.Join("\n", noteParts)
                : FirstNonEmpty(StripHtmlTagsAndEntities(GetString(o, "notes")), StripHtmlTagsAndEntities(GetString(o, "description")));

            long sizeBytes = GetLong(o, "fileSizeBytes");
            if (sizeBytes <= 0) sizeBytes = GetLong(o, "fileSize");
            if (sizeBytes <= 0) sizeBytes = GetLong(o, "sizeBytes");

            string createdAt = FirstNonEmpty(GetString(o, "updatedAt"), GetString(o, "createdAt"));
            string internalBuild = GetString(o, "internalBuild");
            int relGameId = GetInt(o, "gameId");
            if (relGameId <= 0) relGameId = gameId;

            candidates.Add(new ParsedTranslationRelease(
                Id: id,
                GameId: relGameId,
                Version: version,
                Author: author,
                TranslationType: translationType,
                Progress: progress,
                Changelog: changelog,
                Fixes: fixes,
                Notes: notes,
                FileName: fileName,
                FileUrl: fileUrl,
                FileSizeBytes: sizeBytes,
                InternalBuild: internalBuild,
                CreatedAt: createdAt,
                Downloads: GetInt(o, "downloads"),
                IsCurrent: GetBool(o, "isCurrent", false)));
        }

        if (candidates.Count == 0) return null;

        candidates.Sort((a, b) =>
        {
            int cur = b.IsCurrent.CompareTo(a.IsCurrent);
            if (cur != 0) return cur;
            if (TryCompareVersions(b.Version, a.Version, out int verCmp) && verCmp != 0) return verCmp;
            int.TryParse(a.InternalBuild, NumberStyles.Integer, CultureInfo.InvariantCulture, out int aBuild);
            int.TryParse(b.InternalBuild, NumberStyles.Integer, CultureInfo.InvariantCulture, out int bBuild);
            int buildCmp = bBuild.CompareTo(aBuild);
            if (buildCmp != 0) return buildCmp;
            return b.Id.CompareTo(a.Id);
        });

        return candidates[0];
    }

    private static void ApplyTranslationReleaseToGame(SgwCatalogGame game, ParsedTranslationRelease best, string host)
    {
        var orderedUrls = new List<string>();
        void AddUrl(string? u)
        {
            if (!string.IsNullOrWhiteSpace(u) && !orderedUrls.Contains(u, StringComparer.OrdinalIgnoreCase))
                orderedUrls.Add(u);
        }

        if (!string.IsNullOrWhiteSpace(best.FileUrl)) AddUrl(NormalizeUrl(best.FileUrl, host));
        if (best.Id > 0) AddUrl($"{host}/dl/{best.Id}");
        AddUrl($"{host}/dl/game/{game.GameId}");
        AddUrl($"{host}/api/games/{game.GameId}/download");
        AddUrl(game.DownloadUrl);
        foreach (var u in game.FallbackDownloadUrls) AddUrl(u);

        string bestVer = StripVersionPrefix(best.Version);
        string resolvedTranslator = FirstNonEmpty(best.Author, game.TranslatorTeam, game.TranslationAuthor);

        if (orderedUrls.Count > 0)
        {
            game.DownloadUrl = orderedUrls[0];
            game.FallbackDownloadUrls = orderedUrls.Skip(1).ToList();
        }
        if (best.FileSizeBytes > 0)
        {
            game.FileSizeBytes = best.FileSizeBytes;
            game.SizeText = FormatSize(best.FileSizeBytes, game.SizeText);
        }
        if (string.IsNullOrWhiteSpace(game.Version) && !string.IsNullOrWhiteSpace(bestVer))
            game.Version = bestVer;

        game.InternalBuild = FirstNonEmpty(best.InternalBuild, game.InternalBuild);
        game.HasTranslation = true;
        game.IsTranslationRelease = true;
        game.IsRussianTranslation = true;
        game.TranslationReleaseId = best.Id > 0 ? best.Id : game.TranslationReleaseId;
        game.TranslationAuthor = resolvedTranslator;
        game.TranslatorTeam = resolvedTranslator;
        game.IsStormTeam = game.IsStormTeam || resolvedTranslator.Contains("STORM", StringComparison.OrdinalIgnoreCase);
        game.TranslationVersion = FirstNonEmpty(bestVer, game.TranslationVersion);
        game.TranslationType = FirstNonEmpty(best.TranslationType, game.TranslationType);
        game.TranslationProgress = best.Progress ?? game.TranslationProgress;
        game.Changelog = FirstNonEmpty(best.Changelog, game.Changelog);
        game.Fixes = FirstNonEmpty(best.Fixes, game.Fixes);
        game.TranslationNotes = FirstNonEmpty(best.Notes, game.TranslationNotes);
        game.TranslationFileName = FirstNonEmpty(best.FileName, game.TranslationFileName);
        game.TranslationFileUrl = FirstNonEmpty(NormalizeUrl(best.FileUrl, host), game.TranslationFileUrl);
        game.CreatedAt = FirstNonEmpty(best.CreatedAt, game.CreatedAt);
        if (best.Downloads > 0 && game.Downloads <= 0) game.Downloads = best.Downloads;
        if (string.IsNullOrWhiteSpace(game.Description)) game.Description = game.TranslationNotes;
        if (!game.TextLangs.Any(l => l.Contains("ru", StringComparison.OrdinalIgnoreCase)))
            game.TextLangs.Add("ru");
    }

    public IReadOnlyDictionary<string, SgwGameUpdateInfo> MatchLocalGamesForUpdates(
        IReadOnlyList<SpectrumRomRecord> localRoms,
        IReadOnlyList<SgwCatalogGame> catalog)
        => FindUpdatesForLibrary(localRoms, catalog);

    private static string BuildRemoteTargetKey(SgwCatalogGame game)
    {
        bool isTrans = game.IsTranslationRelease || game.HasTranslation || game.IsRussianTranslation;
        string idKey = game.GameId > 0
            ? $"id:{game.GameId}"
            : $"title:{NormalizeTitle(game.Title)}";
        int relId = isTrans ? game.TranslationReleaseId : 0;
        return $"{game.System}|{idKey}|{isTrans}|{relId}";
    }

    public IReadOnlyDictionary<string, SgwGameUpdateInfo> FindUpdatesForLibrary(
        IReadOnlyList<SpectrumRomRecord> library,
        IReadOnlyList<SgwCatalogGame> catalog)
    {
        var result = new Dictionary<string, SgwGameUpdateInfo>(StringComparer.OrdinalIgnoreCase);
        if (library.Count == 0 || catalog.Count == 0) return result;

        var metaMap = LoadInstalledMeta();
        var translationEntries = catalog
            .Where(g => g.IsTranslationRelease || g.HasTranslation || g.IsRussianTranslation)
            .ToList();
        var mainEntries = catalog
            .Where(g => !g.IsTranslationRelease && !g.HasTranslation && !g.IsRussianTranslation)
            .ToList();

        var upToDateTargets = new HashSet<string>(StringComparer.OrdinalIgnoreCase);
        var pendingByTarget = new Dictionary<string, List<(SgwGameUpdateInfo Info, SgwInstalledMeta? Meta)>>(StringComparer.OrdinalIgnoreCase);

        foreach (var rom in library)
        {
            if (rom.IsCloudSgw || string.IsNullOrWhiteSpace(rom.FilePath)) continue;

            var meta = ResolveInstalledMeta(rom, metaMap);
            var localRegions = ExtractLocalRegions(rom, meta);
            string localVer = ExtractLocalVersion(rom, meta);
            bool localTranslated = HasRussianTranslationMarker(rom, meta);
            bool localStormTeam = IsRomStormTeam(rom, meta);

            if (localTranslated)
            {
                var compatibleTrans = translationEntries
                    .Where(g => TranslatorsCompatible(rom, meta, localStormTeam, g))
                    .ToList();
                SgwCatalogGame? transMatch = FindBestEditionMatch(rom, meta, localRegions, compatibleTrans, preferMetaId: meta?.IsTranslated == true);
                if (transMatch != null)
                {
                    string targetKey = BuildRemoteTargetKey(transMatch);
                    string remoteEffectiveVer = FirstNonEmpty(transMatch.CleanTranslationVersion, transMatch.CleanVersion);
                    bool exactHash = IsExactHashMatch(rom, transMatch);
                    bool metaUpToDate = IsMetaUpToDateForGame(meta, transMatch, remoteEffectiveVer);
                    bool newer = IsRemoteVersionOrBuildNewer(localVer, remoteEffectiveVer, meta, transMatch);
                    if (exactHash || metaUpToDate || !newer)
                    {
                        upToDateTargets.Add(targetKey);
                    }
                    else if (transMatch.FileExists && !string.IsNullOrWhiteSpace(transMatch.DownloadUrl))
                    {
                        string curVer = string.IsNullOrWhiteSpace(localVer) ? "1.0" : localVer;
                        var info = new SgwGameUpdateInfo(
                            LocalRom: rom,
                            RemoteGame: transMatch,
                            Kind: SgwUpdateKind.TranslationUpdate,
                            LocalVersion: curVer,
                            RemoteVersion: remoteEffectiveVer,
                            Summary: !string.IsNullOrWhiteSpace(transMatch.Changelog) ? transMatch.Changelog : $"{curVer} -> {remoteEffectiveVer}"
                        );
                        if (!pendingByTarget.TryGetValue(targetKey, out var list))
                        {
                            list = new List<(SgwGameUpdateInfo, SgwInstalledMeta?)>(2);
                            pendingByTarget[targetKey] = list;
                        }
                        list.Add((info, meta));
                    }
                }
                continue;
            }

            SgwCatalogGame? mainMatch = FindBestEditionMatch(rom, meta, localRegions, mainEntries, preferMetaId: meta != null && !meta.IsTranslated);
            if (mainMatch != null)
            {
                string targetKey = BuildRemoteTargetKey(mainMatch);
                string remoteEffectiveVer = mainMatch.CleanVersion;
                bool exactHash = IsExactHashMatch(rom, mainMatch);
                bool metaUpToDate = IsMetaUpToDateForGame(meta, mainMatch, remoteEffectiveVer);
                bool newer = IsRemoteVersionOrBuildNewer(localVer, remoteEffectiveVer, meta, mainMatch);
                if (exactHash || metaUpToDate || !newer)
                {
                    upToDateTargets.Add(targetKey);
                }
                else if (mainMatch.FileExists && !string.IsNullOrWhiteSpace(mainMatch.DownloadUrl))
                {
                    string curVer = string.IsNullOrWhiteSpace(localVer) ? "1.0" : localVer;
                    var info = new SgwGameUpdateInfo(
                        LocalRom: rom,
                        RemoteGame: mainMatch,
                        Kind: SgwUpdateKind.VersionUpdate,
                        LocalVersion: curVer,
                        RemoteVersion: remoteEffectiveVer,
                        Summary: !string.IsNullOrWhiteSpace(mainMatch.Changelog) ? mainMatch.Changelog : $"{curVer} -> {remoteEffectiveVer}"
                    );
                    if (!pendingByTarget.TryGetValue(targetKey, out var list))
                    {
                        list = new List<(SgwGameUpdateInfo, SgwInstalledMeta?)>(2);
                        pendingByTarget[targetKey] = list;
                    }
                    list.Add((info, meta));
                }
            }
        }

        foreach (var kv in pendingByTarget)
        {
            if (upToDateTargets.Contains(kv.Key) || kv.Value.Count == 0) continue;
            var chosen = kv.Value[0];
            for (int i = 1; i < kv.Value.Count; i++)
            {
                var cand = kv.Value[i];
                int chosenMetaId = chosen.Meta?.GameId == chosen.Info.RemoteGame.GameId && chosen.Info.RemoteGame.GameId > 0 ? 1 : 0;
                int candMetaId = cand.Meta?.GameId == cand.Info.RemoteGame.GameId && cand.Info.RemoteGame.GameId > 0 ? 1 : 0;
                if (candMetaId != chosenMetaId)
                {
                    if (candMetaId > chosenMetaId) chosen = cand;
                    continue;
                }
                if (TryCompareVersions(cand.Info.LocalVersion, chosen.Info.LocalVersion, out int verCmp) && verCmp > 0)
                {
                    chosen = cand;
                }
            }
            result[chosen.Info.LocalRom.FilePath] = chosen.Info;
        }

        return result;
    }

    public SgwEntryStatus EvaluateGameStatus(
        SgwCatalogGame game,
        IReadOnlyList<SpectrumRomRecord> library,
        IReadOnlyDictionary<string, SgwGameUpdateInfo> updates)
        => EvaluateGameStatus(game, library, updates.Values.ToList());

    public SgwEntryStatus EvaluateGameStatus(
        SgwCatalogGame game,
        IReadOnlyList<SpectrumRomRecord> library,
        IReadOnlyList<SgwGameUpdateInfo> updates)
    {
        foreach (var upd in updates)
        {
            if (upd.RemoteGame.System == game.System &&
                upd.RemoteGame.GameId == game.GameId &&
                upd.RemoteGame.IsTranslationRelease == game.IsTranslationRelease &&
                (game.TranslationReleaseId <= 0 || upd.RemoteGame.TranslationReleaseId <= 0 || upd.RemoteGame.TranslationReleaseId == game.TranslationReleaseId))
            {
                return SgwEntryStatus.UpdateAvailable;
            }
        }

        var metaMap = LoadInstalledMeta();
        bool gameIsTranslated = game.IsTranslationRelease || game.HasTranslation || game.IsRussianTranslation;
        string remoteVer = gameIsTranslated ? FirstNonEmpty(game.CleanTranslationVersion, game.CleanVersion) : game.CleanVersion;
        var remoteRegions = SplitRegionStrings(game.Regions);

        foreach (var rom in library)
        {
            if (!IsSystemCompatible(rom.System, game.System)) continue;

            if (IsExactHashMatch(rom, game)) return SgwEntryStatus.Installed;

            var meta = ResolveInstalledMeta(rom, metaMap);
            if (meta != null && meta.GameId > 0)
            {
                if (meta.GameId == game.GameId)
                {
                    bool sameRelease = game.TranslationReleaseId <= 0 || meta.ReleaseId <= 0 || meta.ReleaseId == game.TranslationReleaseId;
                    bool sameEdition = meta.IsTranslated == gameIsTranslated;
                    string metaVer = FirstNonEmpty(meta.TranslationVersion, meta.Version);
                    if (sameRelease && sameEdition && !IsRemoteNewer(metaVer, remoteVer))
                        return SgwEntryStatus.Installed;
                }
                continue;
            }

            bool localTranslated = HasRussianTranslationMarker(rom, null);
            if (localTranslated != gameIsTranslated) continue;
            if (localTranslated && !TranslatorsCompatible(rom, null, IsRomStormTeam(rom, null), game)) continue;
            if (!TitlesMatch(rom, game)) continue;

            var localRegions = ExtractLocalRegions(rom, null);
            if (!RegionsIntersect(localRegions, remoteRegions)) continue;

            string localVer = ExtractLocalVersion(rom, null);
            if (VersionsEqualForStatus(localVer, remoteVer))
                return SgwEntryStatus.Installed;
        }

        return SgwEntryStatus.NotInstalled;
    }

    public bool IsCatalogGameInstalled(SgwCatalogGame game, IReadOnlyList<SpectrumRomRecord> library)
    {
        if (library.Count == 0) return false;
        return EvaluateGameStatus(game, library, Array.Empty<SgwGameUpdateInfo>()) != SgwEntryStatus.NotInstalled;
    }

    public bool IsInstalledAsTranslated(string filePath, string? md5 = null)
    {
        if (string.IsNullOrWhiteSpace(filePath)) return false;
        var metaMap = LoadInstalledMeta();
        if (metaMap.TryGetValue(filePath, out var meta)) return meta.IsTranslated;
        if (!string.IsNullOrWhiteSpace(md5))
        {
            var byMd5 = metaMap.Values.FirstOrDefault(m => !string.IsNullOrWhiteSpace(m.Md5) && string.Equals(m.Md5, md5, StringComparison.OrdinalIgnoreCase));
            if (byMd5 != null) return byMd5.IsTranslated;
        }
        return false;
    }

    public static bool HasRussianTranslationMarker(SpectrumRomRecord rom, SgwInstalledMeta? meta = null)
    {
        if (meta is { IsTranslated: true } || meta is { IsStormTeam: true }) return true;
        string regNorm = NormalizeRegionTag(rom.Region);
        if (regNorm == "RU") return true;
        string name = rom.FileName ?? string.Empty;
        string title = rom.Title ?? string.Empty;
        string upper = DashNormalizeRegex().Replace(name, "-").ToUpperInvariant();
        string upperTitle = DashNormalizeRegex().Replace(title, "-").ToUpperInvariant();
        if (upper.Contains("[RUS]") || upper.Contains("[M. RUS]") || upper.Contains("(RU)") || upper.Contains("[RU]") || upper.Contains("(RUS)") ||
            upper.Contains("MOD - M. RUS") || upper.Contains("MOD - RUS") || upper.Contains("MOD-RUS") ||
            upperTitle.Contains("MOD - M. RUS") || upperTitle.Contains("MOD - RUS") || upperTitle.Contains("MOD-RUS"))
            return true;
        return TranslationMarkerRegex().IsMatch(name) || CyrillicRegex().IsMatch(name) ||
               TranslationMarkerRegex().IsMatch(title) || CyrillicRegex().IsMatch(title);
    }

    public static bool IsRomStormTeam(SpectrumRomRecord rom, SgwInstalledMeta? meta = null)
    {
        if (meta != null)
        {
            if (meta.IsStormTeam) return true;
            if (!string.IsNullOrWhiteSpace(meta.TranslatorTeam))
                return meta.TranslatorTeam.Contains("STORM", StringComparison.OrdinalIgnoreCase);
        }
        string name = rom.FileName ?? string.Empty;
        string title = rom.Title ?? string.Empty;
        return name.Contains("STORM TEAM", StringComparison.OrdinalIgnoreCase) ||
               name.Contains("STORM_TEAM", StringComparison.OrdinalIgnoreCase) ||
               title.Contains("STORM TEAM", StringComparison.OrdinalIgnoreCase);
    }

    public static string ResolveTargetDirectory(SpectrumAppSettings settings, SpectrumRomRecord? replacingRom = null)
    {
        if (replacingRom != null && !string.IsNullOrWhiteSpace(replacingRom.FilePath))
        {
            string? parent = Path.GetDirectoryName(replacingRom.FilePath);
            if (!string.IsNullOrWhiteSpace(parent)) return parent;
        }

        string? configured = settings.RomDirectories.FirstOrDefault(d => !string.IsNullOrWhiteSpace(d) && Directory.Exists(d));
        return !string.IsNullOrWhiteSpace(configured) ? configured : StormSpectrumPaths.RomsDirectory;
    }

    public Task<SgwDownloadResult> DownloadOrUpdateRomAsync(
        SgwCatalogGame game,
        SpectrumAppSettings settings,
        RomLibraryService library,
        SpectrumRomRecord? replacingRom = null,
        IProgress<SgwDownloadProgress>? progress = null,
        CancellationToken ct = default)
        => DownloadAndInstallAsync(game, ResolveTargetDirectory(settings, replacingRom), library, progress, ct, replacingRom);

    public async Task<SgwDownloadResult> DownloadAndInstallAsync(
        SgwCatalogGame game,
        string destinationFolder,
        RomLibraryService library,
        IProgress<SgwDownloadProgress>? progress = null,
        CancellationToken ct = default,
        SpectrumRomRecord? replacingRom = null)
    {
        Directory.CreateDirectory(destinationFolder);
        var urls = new List<string>();
        if (!string.IsNullOrWhiteSpace(game.DownloadUrl)) urls.Add(game.DownloadUrl);
        foreach (string u in game.FallbackDownloadUrls.Where(u => !string.IsNullOrWhiteSpace(u)))
        {
            if (!urls.Contains(u, StringComparer.OrdinalIgnoreCase)) urls.Add(u);
        }

        if ((game.IsTranslationRelease || game.HasTranslation) && game.TranslationReleaseId > 0)
            _ = PingTranslationDownloadCountAsync(game.BaseHost, game.TranslationReleaseId);

        string safeName = StormSpectrumPaths.SanitizeFileKey(game.Title);
        string tempFile = Path.Combine(destinationFolder, $"{safeName}_{game.GameId}.download");
        int? lastStatus = null;
        string? lastError = null;
        bool all404 = urls.Count > 0;

        foreach (string url in urls)
        {
            try
            {
                using var req = new HttpRequestMessage(HttpMethod.Get, url);
                req.Headers.Accept.Add(new MediaTypeWithQualityHeaderValue("*/*"));
                using var resp = await _dlHttp.SendAsync(req, HttpCompletionOption.ResponseHeadersRead, ct).ConfigureAwait(false);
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
                    lastError = $"Unexpected HTTP content-type: {mediaType}";
                    continue;
                }

                long total = resp.Content.Headers.ContentLength ?? game.FileSizeBytes;
                string? fileName = resp.Content.Headers.ContentDisposition?.FileNameStar
                    ?? resp.Content.Headers.ContentDisposition?.FileName?.Trim('"')
                    ?? Path.GetFileName(new Uri(url).AbsolutePath);
                if (string.IsNullOrWhiteSpace(fileName) || !fileName.Contains('.'))
                {
                    string ext = SpectrumSystems.Get(game.System).SupportedExtensions.FirstOrDefault() ?? ".tap";
                    fileName = !string.IsNullOrWhiteSpace(game.TranslationFileName) ? game.TranslationFileName : $"{safeName}{ext}";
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

                if (string.Equals(Path.GetExtension(finalPath), ".zip", StringComparison.OrdinalIgnoreCase) &&
                    RomLibraryService.TryExtractMediaFromZip(finalPath, out byte[] extracted, out string innerName))
                {
                    string extractedPath = Path.Combine(destinationFolder, StormSpectrumPaths.SanitizeFileKey(Path.GetFileName(innerName)));
                    await File.WriteAllBytesAsync(extractedPath, extracted, ct).ConfigureAwait(false);
                    try { File.Delete(finalPath); } catch { }
                    finalPath = extractedPath;
                }

                if (replacingRom != null &&
                    !string.IsNullOrWhiteSpace(replacingRom.FilePath) &&
                    !string.Equals(replacingRom.FilePath, finalPath, StringComparison.OrdinalIgnoreCase))
                {
                    MigrateAllRomUserData(replacingRom, finalPath);
                    try { if (File.Exists(replacingRom.FilePath)) File.Delete(replacingRom.FilePath); } catch { }
                    library.RemoveMedia(replacingRom.FilePath);
                }

                var rec = library.AddOrUpdateMedia(finalPath);
                if (rec != null && string.IsNullOrWhiteSpace(rec.CoverLocalPath) && !string.IsNullOrWhiteSpace(replacingRom?.CoverLocalPath) && File.Exists(replacingRom.CoverLocalPath))
                {
                    rec.CoverLocalPath = replacingRom.CoverLocalPath;
                }

                SaveInstalledMeta(finalPath, new SgwInstalledMeta
                {
                    FilePath = finalPath,
                    FileName = Path.GetFileName(finalPath),
                    GameId = game.GameId,
                    ReleaseId = game.TranslationReleaseId,
                    System = game.System,
                    Version = game.CleanVersion,
                    TranslationVersion = game.CleanTranslationVersion,
                    Regions = SplitRegionStrings(game.Regions),
                    IsTranslated = game.HasTranslation || game.IsTranslationRelease || game.IsRussianTranslation,
                    IsStormTeam = game.IsStormTeam,
                    TranslatorTeam = game.EffectiveTranslator,
                    InternalBuild = game.InternalBuild,
                    Md5 = game.Md5,
                    Crc32 = game.Crc,
                    InstalledAtUtc = DateTime.UtcNow,
                });

                return new SgwDownloadResult(true, rec, finalPath, null, 200);
            }
            catch (OperationCanceledException) { throw; }
            catch (Exception ex) { all404 = false; lastError = ex.Message; }
            finally
            {
                if (File.Exists(tempFile)) try { File.Delete(tempFile); } catch { }
            }
        }

        if (all404) return new SgwDownloadResult(false, null, string.Empty, SpectrumLoc.T("CatalogHttp404Error"), 404);
        return new SgwDownloadResult(false, null, string.Empty, lastError ?? "Download failed from all mirrors", lastStatus);
    }

    private static void MigrateAllRomUserData(SpectrumRomRecord oldRom, string newRomPath)
    {
        try
        {
            string oldStem = StormSpectrumPaths.SanitizeFileKey(Path.GetFileNameWithoutExtension(oldRom.FilePath));
            string newStem = StormSpectrumPaths.SanitizeFileKey(Path.GetFileNameWithoutExtension(newRomPath));
            if (string.Equals(oldStem, newStem, StringComparison.OrdinalIgnoreCase)) return;

            for (int slot = 0; slot <= 9; slot++)
            {
                string oldSt = StormSpectrumPaths.GetSaveStateFilePath(oldRom.FilePath, slot);
                string newSt = StormSpectrumPaths.GetSaveStateFilePath(newRomPath, slot);
                if (File.Exists(oldSt) && !File.Exists(newSt)) File.Copy(oldSt, newSt, overwrite: false);

                string oldPng = StormSpectrumPaths.GetSaveStateThumbnailPath(oldRom.FilePath, slot);
                string newPng = StormSpectrumPaths.GetSaveStateThumbnailPath(newRomPath, slot);
                if (File.Exists(oldPng) && !File.Exists(newPng)) File.Copy(oldPng, newPng, overwrite: false);
            }

            string oldCheats = StormSpectrumPaths.GetCheatsFilePath(oldRom.FileName);
            string newCheats = StormSpectrumPaths.GetCheatsFilePath(Path.GetFileName(newRomPath));
            if (File.Exists(oldCheats) && !File.Exists(newCheats)) File.Copy(oldCheats, newCheats, overwrite: false);
        }
        catch { }
    }

    internal async Task PingTranslationDownloadCountAsync(string host, int releaseId)
    {
        try
        {
            using var req = new HttpRequestMessage(HttpMethod.Get, $"{host}/dl/{releaseId}");
            using var resp = await _jsonHttp.SendAsync(req, HttpCompletionOption.ResponseHeadersRead).ConfigureAwait(false);
        }
        catch { }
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
                File.WriteAllText(InstalledMetaPath, JsonSerializer.Serialize(_installedCache, SgwCatalogJsonContext.Default.DictionaryStringSgwInstalledMeta));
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
                var d = JsonSerializer.Deserialize(File.ReadAllText(InstalledMetaPath), SgwCatalogJsonContext.Default.DictionaryStringSgwInstalledMeta);
                if (d != null) return new Dictionary<string, SgwInstalledMeta>(d, StringComparer.OrdinalIgnoreCase);
            }
        }
        catch { }
        return new Dictionary<string, SgwInstalledMeta>(StringComparer.OrdinalIgnoreCase);
    }

    public Task<string?> GetOrDownloadCoverPathAsync(SgwCatalogGame game, CancellationToken ct = default)
        => EnsureCatalogCoverAsync(game, ct);

    public async Task<string?> EnsureCatalogCoverAsync(SgwCatalogGame game, CancellationToken ct = default)
    {
        if (game.GameId <= 0) return null;
        try
        {
            Directory.CreateDirectory(CatalogCoversDirectory);
            var regions = SplitRegionStrings(game.Regions);
            string regKey = regions.Count > 0 ? string.Join("_", regions.Select(NormalizeRegionTag).Distinct(StringComparer.OrdinalIgnoreCase)) : "WW";
            string path = Path.Combine(CatalogCoversDirectory, $"sgw_{game.GameId}_{regKey}.img");
            if (File.Exists(path) && new FileInfo(path).Length > 256) return path;

            string legacyPath = Path.Combine(CatalogCoversDirectory, $"sgw_{game.GameId}.jpg");
            if (File.Exists(legacyPath) && new FileInfo(legacyPath).Length > 256) return legacyPath;

            if (!string.IsNullOrWhiteSpace(game.CoverUrl) && await TryDownloadCoverAsync(game.CoverUrl, path, ct).ConfigureAwait(false))
                return path;

            // Libretro Sinclair - ZX Spectrum boxart fallback (thumbnails.libretro.com + cdn.jsdelivr.net)
            string sysSlug = game.System switch
            {
                StormSpectrumSystem.Zx80 or StormSpectrumSystem.Zx81 or StormSpectrumSystem.JupiterAce => "Sinclair_-_ZX_81",
                StormSpectrumSystem.SinclairQl => "Sinclair_-_ZX_Spectrum",
                StormSpectrumSystem.SamCoupe => "Sinclair_-_ZX_Spectrum",
                _ => "Sinclair_-_ZX_Spectrum"
            };
            string thumbnailsSlug = sysSlug.Replace("_", "%20");

            var titleCandidates = new List<string>();
            var seenTitles = new HashSet<string>(StringComparer.OrdinalIgnoreCase);
            void AddCandidate(string? t)
            {
                if (string.IsNullOrWhiteSpace(t)) return;
                string clean = t.Trim().Replace('/', '_').Replace(':', '_').Replace('*', '_').Replace('?', '_').Replace('"', '_').Replace('<', '_').Replace('>', '_').Replace('|', '_');
                if (seenTitles.Add(clean)) titleCandidates.Add(clean);
            }

            foreach (string rawTitle in new[] { game.Title, game.OriginalTitle })
            {
                if (string.IsNullOrWhiteSpace(rawTitle)) continue;
                string trimmed = rawTitle.Trim();
                AddCandidate(trimmed);
                int parenIdx = trimmed.IndexOf('(');
                string baseTitle = parenIdx > 0 ? trimmed.Substring(0, parenIdx).Trim() : trimmed;
                AddCandidate(baseTitle);
                foreach (string reg in regions)
                {
                    string norm = NormalizeRegionTag(reg);
                    string libReg = norm switch
                    {
                        "EUR" => "Europe",
                        "USA" => "USA",
                        "WW" => "World",
                        "RUS" => "Russia",
                        _ => ""
                    };
                    if (!string.IsNullOrEmpty(libReg))
                        AddCandidate($"{baseTitle} ({libReg})");
                }
                AddCandidate($"{baseTitle} (Europe)");
                AddCandidate($"{baseTitle} (World)");
                AddCandidate($"{baseTitle} (USA)");
            }

            if (sysSlug == "Sinclair_-_ZX_Spectrum")
            {
                foreach (var match in RomLibraryService.FindBundledZxBoxartMatches(titleCandidates, limit: 4))
                {
                    string safeIdx = RomLibraryService.EncodeLibretroFileName(match.FileName);
                    string[] idxUrls =
                    {
                        $"https://raw.githubusercontent.com/libretro-thumbnails/{sysSlug}/master/{match.Folder}/{safeIdx}",
                        $"https://thumbnails.libretro.com/{thumbnailsSlug}/{match.Folder}/{safeIdx}",
                        $"https://cdn.jsdelivr.net/gh/libretro-thumbnails/{sysSlug}@master/{match.Folder}/{safeIdx}",
                    };
                    foreach (string url in idxUrls)
                    {
                        if (await TryDownloadCoverAsync(url, path, ct).ConfigureAwait(false))
                            return path;
                    }
                }
            }

            foreach (string folder in new[] { "Named_Boxarts", "Named_Titles" })
            {
                foreach (string cand in titleCandidates)
                {
                    string safe = Uri.EscapeDataString(cand).Replace("%28", "(").Replace("%29", ")").Replace("%2C", ",").Replace("%27", "'");
                    string[] urls =
                    {
                        $"https://raw.githubusercontent.com/libretro-thumbnails/{sysSlug}/master/{folder}/{safe}.png",
                        $"https://thumbnails.libretro.com/{thumbnailsSlug}/{folder}/{safe}.png",
                        $"https://cdn.jsdelivr.net/gh/libretro-thumbnails/{sysSlug}@master/{folder}/{safe}.png",
                    };
                    foreach (string url in urls)
                    {
                        if (await TryDownloadCoverAsync(url, path, ct).ConfigureAwait(false))
                            return path;
                    }
                }
            }
        }
        catch { }
        return null;
    }

    private async Task<bool> TryDownloadCoverAsync(string url, string destPath, CancellationToken ct)
    {
        try
        {
            byte[] bytes = await _jsonHttp.GetByteArrayAsync(url, ct).ConfigureAwait(false);
            if (bytes.Length <= 256 || bytes[0] == '<') return false;
            await File.WriteAllBytesAsync(destPath, bytes, ct).ConfigureAwait(false);
            return true;
        }
        catch
        {
            return false;
        }
    }

    private List<SgwCatalogGame>? TryReadCatalogCache(bool allowExpired)
    {
        try
        {
            if (!File.Exists(CatalogCachePath)) return null;
            var file = JsonSerializer.Deserialize(File.ReadAllText(CatalogCachePath), SgwCatalogJsonContext.Default.SgwCatalogCacheFile);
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
            File.WriteAllText(CatalogCachePath, JsonSerializer.Serialize(cache, SgwCatalogJsonContext.Default.SgwCatalogCacheFile));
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

    private static List<string> GetStringList(JsonElement el, string name)
    {
        var list = new List<string>();
        if (!el.TryGetProperty(name, out var p) || p.ValueKind != JsonValueKind.Array) return list;
        foreach (var item in p.EnumerateArray())
        {
            if (item.ValueKind == JsonValueKind.String)
            {
                string s = item.GetString() ?? string.Empty;
                if (!string.IsNullOrWhiteSpace(s)) list.Add(s.Trim());
            }
        }
        return list;
    }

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

    private static int? ParseProgressPercent(JsonElement el)
    {
        if (!el.TryGetProperty("progress", out var p) && !el.TryGetProperty("translationProgress", out p)) return null;
        if (p.ValueKind == JsonValueKind.Number && p.TryGetInt32(out int v)) return Math.Clamp(v, 0, 100);
        if (p.ValueKind == JsonValueKind.String && int.TryParse(p.GetString()?.TrimEnd('%', ' '), out int sv)) return Math.Clamp(sv, 0, 100);
        return null;
    }

    private static bool HasRaFlag(JsonElement el)
    {
        if (GetBool(el, "hasRetroAchievements") || GetBool(el, "hasRa")) return true;
        if (el.TryGetProperty("retroachievements", out var raEl))
        {
            if (raEl.ValueKind == JsonValueKind.True) return true;
            if (raEl.ValueKind == JsonValueKind.Object && (GetInt(raEl, "gameId") > 0 || GetInt(raEl, "achievementsCount") > 0)) return true;
        }
        return false;
    }

    private static string NormalizeUrl(string raw, string host)
    {
        if (string.IsNullOrWhiteSpace(raw)) return string.Empty;
        string t = raw.Trim();
        if (t.StartsWith("http://", StringComparison.OrdinalIgnoreCase) || t.StartsWith("https://", StringComparison.OrdinalIgnoreCase))
            return t;
        return t.StartsWith('/') ? $"{host}{t}" : $"{host}/{t}";
    }

    private static string FirstNonEmpty(params string?[] values)
        => values.FirstOrDefault(v => !string.IsNullOrWhiteSpace(v)) ?? string.Empty;

    public static string StripVersionPrefix(string? raw)
    {
        if (string.IsNullOrWhiteSpace(raw)) return string.Empty;
        string s = raw.Trim();
        while (s.Length > 0 && (s[0] == 'v' || s[0] == 'V'))
            s = s[1..].TrimStart();
        return s.Trim();
    }

    public static string StripHtmlTagsAndEntities(string? raw)
    {
        if (string.IsNullOrWhiteSpace(raw)) return string.Empty;
        string text = HtmlLineBreakRegex().Replace(raw, "\n");
        text = HtmlListItemRegex().Replace(text, "- ");
        text = HtmlTagRegex().Replace(text, string.Empty);
        text = text
            .Replace("&nbsp;", " ", StringComparison.OrdinalIgnoreCase)
            .Replace("&amp;", "&", StringComparison.OrdinalIgnoreCase)
            .Replace("&lt;", "<", StringComparison.OrdinalIgnoreCase)
            .Replace("&gt;", ">", StringComparison.OrdinalIgnoreCase)
            .Replace("&quot;", "\"", StringComparison.OrdinalIgnoreCase)
            .Replace("&apos;", "'", StringComparison.OrdinalIgnoreCase)
            .Replace("&#39;", "'", StringComparison.Ordinal)
            .Replace("&ndash;", "-", StringComparison.OrdinalIgnoreCase)
            .Replace("&mdash;", "-", StringComparison.OrdinalIgnoreCase);

        text = NumericEntityDecRegex().Replace(text, m =>
        {
            if (int.TryParse(m.Groups[1].Value, NumberStyles.Integer, CultureInfo.InvariantCulture, out int code) && code is >= 1 and <= 0x10FFFF)
                return code is >= 0x2012 and <= 0x2015 ? "-" : char.ConvertFromUtf32(code);
            return m.Value;
        });

        text = NumericEntityHexRegex().Replace(text, m =>
        {
            if (int.TryParse(m.Groups[1].Value, NumberStyles.HexNumber, CultureInfo.InvariantCulture, out int code) && code is >= 1 and <= 0x10FFFF)
                return code is >= 0x2012 and <= 0x2015 ? "-" : char.ConvertFromUtf32(code);
            return m.Value;
        });

        text = DashNormalizeRegex().Replace(text, "-");
        var lines = text.Split(['\r', '\n'], StringSplitOptions.RemoveEmptyEntries).Select(l => l.Trim()).Where(l => l.Length > 0);
        return string.Join("\n", lines);
    }

    public static List<string> SplitRegionStrings(IEnumerable<string>? rawRegions)
    {
        var result = new List<string>();
        if (rawRegions == null) return result;
        foreach (string item in rawRegions)
        {
            if (string.IsNullOrWhiteSpace(item)) continue;
            foreach (string part in item.Split([',', '/', '|'], StringSplitOptions.RemoveEmptyEntries | StringSplitOptions.TrimEntries))
            {
                if (!string.IsNullOrWhiteSpace(part) && !result.Contains(part, StringComparer.OrdinalIgnoreCase))
                    result.Add(part);
            }
        }
        return result;
    }

    public static string LocalizeRegion(string? region)
    {
        return NormalizeRegionTag(region) switch
        {
            "US" => "USA",
            "EU" => "EUR",
            "UK" => "EUR",
            "JP" => "JPN",
            "RU" => "RUS",
            "AU" => "AUS",
            "WW" => "WW",
            "ES" => "SPA",
            "FR" => "FRA",
            "DE" => "GER",
            "IT" => "ITA",
            "KR" => "KOR",
            "BR" => "BRA",
            "CN" => "CHN",
            "TW" => "TWN",
            _ => string.IsNullOrWhiteSpace(region) ? "WW" : region.Trim().ToUpperInvariant()
        };
    }

    private static List<string> ExtractRegions(JsonElement o, string finalTitle)
    {
        var fromJson = SplitRegionStrings(GetStringList(o, "regions"));
        if (fromJson.Count > 0) return fromJson;

        string regionsStr = GetString(o, "regions");
        if (!string.IsNullOrWhiteSpace(regionsStr))
        {
            var split = SplitRegionStrings([regionsStr]);
            if (split.Count > 0) return split;
        }
        string regionLabel = FirstNonEmpty(GetString(o, "regionLabel"), GetString(o, "region"));
        if (!string.IsNullOrWhiteSpace(regionLabel))
        {
            var split = SplitRegionStrings([regionLabel]);
            if (split.Count > 0) return split;
        }
        if (!string.IsNullOrWhiteSpace(finalTitle))
        {
            var tags = RegionTagRegex().Matches(finalTitle).Select(m => m.Groups[1].Value.ToUpperInvariant()).Distinct(StringComparer.OrdinalIgnoreCase).ToList();
            if (tags.Count > 0) return tags;
        }
        return [];
    }

    private static ParsedModTranslation ParseModsTranslationInfo(JsonElement modsArray)
    {
        if (modsArray.ValueKind != JsonValueKind.Array || modsArray.GetArrayLength() == 0)
            return new ParsedModTranslation(null, null, null);

        string? legacyStubInfo = null;
        foreach (var modObj in modsArray.EnumerateArray())
        {
            if (modObj.ValueKind != JsonValueKind.Object) continue;
            string name = GetString(modObj, "name").Trim();
            string desc = GetString(modObj, "description").Trim();
            string type = GetString(modObj, "type").Trim();
            string lang = GetString(modObj, "lang").Trim();

            bool nameRelevant = name.Contains("RUS", StringComparison.OrdinalIgnoreCase) ||
                                name.Contains("MOD", StringComparison.OrdinalIgnoreCase) ||
                                name.Contains("Перевод", StringComparison.OrdinalIgnoreCase) ||
                                name.Contains("Озвучка", StringComparison.OrdinalIgnoreCase);
            bool isLegacyRusStub = lang.Equals("RUS", StringComparison.OrdinalIgnoreCase) || lang.Equals("RU", StringComparison.OrdinalIgnoreCase);

            if (!nameRelevant && string.IsNullOrWhiteSpace(desc) && !isLegacyRusStub) continue;
            if (string.IsNullOrWhiteSpace(desc))
            {
                if (isLegacyRusStub || nameRelevant)
                {
                    string stubLabel = !string.IsNullOrWhiteSpace(name) ? name : string.Join(" ", new[] { type, lang }.Where(s => !string.IsNullOrWhiteSpace(s)));
                    if (legacyStubInfo == null && !string.IsNullOrWhiteSpace(stubLabel)) legacyStubInfo = stubLabel;
                }
                continue;
            }

            string cleaned = LeadingModPrefixRegex().Replace(desc, "").Trim();
            if (string.IsNullOrWhiteSpace(cleaned)) continue;

            string? sep = cleaned.Contains(" - ", StringComparison.Ordinal) ? " - " : (cleaned.Contains('-', StringComparison.Ordinal) ? "-" : null);
            if (sep != null)
            {
                int sepIdx = cleaned.IndexOf(sep, StringComparison.Ordinal);
                string? translator = cleaned[..sepIdx].Trim();
                if (string.IsNullOrWhiteSpace(translator)) translator = null;
                string afterSep = cleaned[(sepIdx + sep.Length)..].Trim();
                int openParenIdx = afterSep.IndexOf('(');
                string middleText = (openParenIdx >= 0 ? afterSep[..openParenIdx] : afterSep).Trim();
                string parenText = string.Empty;
                if (openParenIdx >= 0)
                {
                    string tail = afterSep[(openParenIdx + 1)..];
                    int closeIdx = tail.IndexOf(')');
                    parenText = (closeIdx >= 0 ? tail[..closeIdx] : tail).Trim();
                }

                string? version;
                if (DateDdMmYyyyRegex().IsMatch(middleText) || string.IsNullOrWhiteSpace(middleText))
                {
                    string v = StripVersionPrefix(parenText);
                    version = string.IsNullOrWhiteSpace(v) ? null : v;
                }
                else
                {
                    string v = StripVersionPrefix(middleText);
                    version = string.IsNullOrWhiteSpace(v) ? null : v;
                }
                return new ParsedModTranslation(translator, version, desc);
            }

            return new ParsedModTranslation(cleaned, null, desc);
        }

        return legacyStubInfo != null ? new ParsedModTranslation(null, null, legacyStubInfo) : new ParsedModTranslation(null, null, null);
    }

    private static bool IsRussianCatalogMetadata(string title, string origTitle, List<string> langs, List<string> regions)
    {
        if (langs.Any(l => l.Equals("ru", StringComparison.OrdinalIgnoreCase) || l.Equals("rus", StringComparison.OrdinalIgnoreCase) || l.Contains("рус", StringComparison.OrdinalIgnoreCase)))
            return true;
        if (regions.Any(r => r.Equals("RU", StringComparison.OrdinalIgnoreCase) || r.Equals("RUS", StringComparison.OrdinalIgnoreCase) || r.Equals("Russia", StringComparison.OrdinalIgnoreCase)))
            return true;
        string combined = $"{title} {origTitle}".ToUpperInvariant();
        return combined.Contains("[RUS]") || combined.Contains("[M. RUS]") || combined.Contains("(RU)");
    }

    private static bool IsSystemCompatible(StormSpectrumSystem local, StormSpectrumSystem remote)
    {
        if (local == remote) return true;
        bool localSpectrumFamily = local is StormSpectrumSystem.ZxSpectrum or StormSpectrumSystem.Pentagon or StormSpectrumSystem.Scorpion or StormSpectrumSystem.AtmTurbo;
        bool remoteSpectrumFamily = remote is StormSpectrumSystem.ZxSpectrum or StormSpectrumSystem.Pentagon or StormSpectrumSystem.Scorpion or StormSpectrumSystem.AtmTurbo;
        return localSpectrumFamily && remoteSpectrumFamily;
    }

    private static bool IsExactHashMatch(SpectrumRomRecord rom, SgwCatalogGame game)
    {
        if (!string.IsNullOrWhiteSpace(rom.Md5) && !string.IsNullOrWhiteSpace(game.Md5) &&
            string.Equals(rom.Md5.Trim(), game.Md5.Trim(), StringComparison.OrdinalIgnoreCase))
            return true;
        if (rom.Crc32 != 0 && !string.IsNullOrWhiteSpace(game.Crc))
        {
            string norm = game.Crc.Trim().TrimStart('0', 'x', 'X').PadLeft(8, '0');
            if (norm.Length == 8 && norm != "00000000" && string.Equals(rom.CrcHex, norm, StringComparison.OrdinalIgnoreCase))
                return true;
        }
        return false;
    }

    private static SgwInstalledMeta? ResolveInstalledMeta(SpectrumRomRecord rom, Dictionary<string, SgwInstalledMeta> metaMap)
    {
        if (!string.IsNullOrWhiteSpace(rom.FilePath) && metaMap.TryGetValue(rom.FilePath, out var byPath)) return byPath;
        if (!string.IsNullOrWhiteSpace(rom.Md5))
            return metaMap.Values.FirstOrDefault(m => !string.IsNullOrWhiteSpace(m.Md5) && string.Equals(m.Md5, rom.Md5, StringComparison.OrdinalIgnoreCase));
        return null;
    }

    private static List<string> ExtractLocalRegions(SpectrumRomRecord rom, SgwInstalledMeta? meta)
    {
        var regs = new List<string>();
        void Add(string r)
        {
            string norm = NormalizeRegionTag(r);
            if (!string.IsNullOrEmpty(norm) && norm != "RU" && !regs.Contains(norm, StringComparer.OrdinalIgnoreCase))
                regs.Add(norm);
        }

        if (meta?.Regions != null)
            foreach (string mr in SplitRegionStrings(meta.Regions)) Add(mr);

        foreach (Match m in BracketGroupRegex().Matches(rom.FileName ?? string.Empty))
        {
            string inner = m.Groups[1].Success ? m.Groups[1].Value : m.Groups[2].Value;
            foreach (string rawTok in inner.Split([',', '/', '|', '+', ';'], StringSplitOptions.RemoveEmptyEntries))
            {
                string norm = NormalizeRegionTag(rawTok);
                if (norm is "US" or "EU" or "UK" or "JP" or "AU" or "WW") Add(norm);
            }
        }

        string romReg = NormalizeRegionTag(rom.Region);
        if (!string.IsNullOrEmpty(romReg) && romReg != "WW" && romReg != "RU") Add(romReg);
        if (regs.Count == 0 && romReg == "WW") Add("WW");
        return regs;
    }

    private static bool RegionsIntersect(IReadOnlyList<string> localRegions, IReadOnlyList<string> remoteRegions)
    {
        var localSpecific = localRegions.Select(NormalizeRegionTag).Where(r => !string.IsNullOrEmpty(r) && r != "WW" && r != "RU").ToHashSet(StringComparer.OrdinalIgnoreCase);
        var remoteSpecific = remoteRegions.Select(NormalizeRegionTag).Where(r => !string.IsNullOrEmpty(r) && r != "WW" && r != "RU").ToHashSet(StringComparer.OrdinalIgnoreCase);
        if (localSpecific.Count > 0 && remoteSpecific.Count > 0) return localSpecific.Overlaps(remoteSpecific);
        if (localSpecific.Count > 0 && remoteSpecific.Count == 0) return false;
        return true;
    }

    public static string ExtractVersion(string? raw)
    {
        if (string.IsNullOrWhiteSpace(raw)) return string.Empty;
        string noDates = DateDdMmYyyyRegex().Replace(raw, " ");
        var rusMatch = TranslationRusVersionRegex().Match(noDates);
        if (rusMatch.Success) return CleanVersionString(rusMatch.Groups[1].Value);

        var kwMatches = TranslationKeywordVersionRegex().Matches(noDates);
        if (kwMatches.Count > 0)
        {
            var last = kwMatches[^1];
            return CleanVersionString(!string.IsNullOrEmpty(last.Groups[1].Value) ? last.Groups[1].Value : last.Groups[2].Value);
        }

        var bracketMatches = StandaloneBracketVersionRegex().Matches(noDates);
        if (bracketMatches.Count > 0)
        {
            var last = bracketMatches[^1];
            return CleanVersionString(!string.IsNullOrEmpty(last.Groups[1].Value) ? last.Groups[1].Value : last.Groups[2].Value);
        }

        var explicitMatches = ExplicitVersionRegex().Matches(noDates);
        if (explicitMatches.Count > 0) return CleanVersionString(explicitMatches[^1].Groups[1].Value);

        var fallbackMatch = VersionTagRegex().Match(noDates);
        return fallbackMatch.Success ? CleanVersionString(fallbackMatch.Groups[1].Value) : string.Empty;
    }

    private static string ExtractLocalVersion(SpectrumRomRecord rom, SgwInstalledMeta? meta)
    {
        if (meta != null)
        {
            string metaVer = FirstNonEmpty(meta.TranslationVersion, meta.Version);
            if (!string.IsNullOrWhiteSpace(metaVer)) return CleanVersionString(metaVer);
        }
        foreach (string raw in new[] { rom.FileName, rom.Title })
        {
            string extracted = ExtractVersion(raw);
            if (!string.IsNullOrEmpty(extracted)) return extracted;
        }
        return string.Empty;
    }

    public static string CleanVersionString(string? raw)
    {
        string s = StripVersionPrefix(raw);
        if (string.IsNullOrWhiteSpace(s)) return string.Empty;
        s = DateDdMmYyyyRegex().Replace(s, " ").Trim();
        int dash = s.IndexOf('-');
        if (dash > 0) s = s[..dash].Trim();
        int space = s.IndexOf(' ');
        if (space > 0) s = s[..space].Trim();
        return StripVersionPrefix(s);
    }

    private static List<(int Num, string Alpha)> ParseVersionSegments(string? raw)
    {
        string clean = CleanVersionString(raw);
        if (string.IsNullOrWhiteSpace(clean)) return [];
        var parts = new List<(int Num, string Alpha)>();
        foreach (string seg in clean.Split('.', StringSplitOptions.RemoveEmptyEntries | StringSplitOptions.TrimEntries))
        {
            int splitIdx = 0;
            while (splitIdx < seg.Length && char.IsDigit(seg[splitIdx])) splitIdx++;
            if (splitIdx == 0 || !int.TryParse(seg[..splitIdx], NumberStyles.Integer, CultureInfo.InvariantCulture, out int num)) break;
            parts.Add((num, splitIdx < seg.Length ? seg[splitIdx..].Trim() : string.Empty));
        }
        return parts;
    }

    private static bool TryCompareVersions(string? remoteRaw, string? localRaw, out int comparison)
    {
        comparison = 0;
        var rParts = ParseVersionSegments(remoteRaw);
        var lParts = ParseVersionSegments(localRaw);
        if (rParts.Count == 0 || lParts.Count == 0) return false;
        int maxLen = Math.Max(rParts.Count, lParts.Count);
        for (int i = 0; i < maxLen; i++)
        {
            var (rn, ra) = i < rParts.Count ? rParts[i] : (0, string.Empty);
            var (ln, la) = i < lParts.Count ? lParts[i] : (0, string.Empty);
            int numCmp = rn.CompareTo(ln);
            if (numCmp != 0) { comparison = numCmp; return true; }
            int alphaCmp = string.Compare(ra, la, StringComparison.OrdinalIgnoreCase);
            if (alphaCmp != 0) { comparison = alphaCmp; return true; }
        }
        return true;
    }

    private static bool IsRemoteNewer(string? localRaw, string? remoteRaw)
    {
        if (ParseVersionSegments(remoteRaw).Count == 0) return false;
        string effectiveLocal = string.IsNullOrWhiteSpace(localRaw) ? "1.0" : localRaw;
        return TryCompareVersions(remoteRaw, effectiveLocal, out int cmp) && cmp > 0;
    }

    private static bool VersionsEqualForStatus(string? localRaw, string? remoteRaw)
    {
        var rParts = ParseVersionSegments(remoteRaw);
        var lParts = ParseVersionSegments(localRaw);
        if (rParts.Count == 0 && lParts.Count == 0) return true;
        if (lParts.Count == 0) return TryCompareVersions(remoteRaw, "1.0", out int cmpDef) && cmpDef == 0;
        if (rParts.Count == 0) return false;
        return TryCompareVersions(remoteRaw, localRaw, out int cmp) && cmp == 0;
    }

    private static bool IsMetaUpToDateForGame(SgwInstalledMeta? meta, SgwCatalogGame game, string remoteEffectiveVer)
    {
        if (meta == null || meta.GameId != game.GameId || game.GameId <= 0) return false;
        bool gameIsTranslated = game.IsTranslationRelease || game.HasTranslation || game.IsRussianTranslation;
        if (meta.IsTranslated != gameIsTranslated) return false;
        bool sameReleaseId = !game.IsTranslationRelease || game.TranslationReleaseId <= 0 || meta.ReleaseId == game.TranslationReleaseId;
        string metaVer = FirstNonEmpty(meta.TranslationVersion, meta.Version);
        bool notNewer = !IsRemoteNewer(metaVer, remoteEffectiveVer);
        bool sameBuild = string.IsNullOrWhiteSpace(game.InternalBuild) || string.Equals(meta.InternalBuild, game.InternalBuild, StringComparison.OrdinalIgnoreCase);
        return sameReleaseId && notNewer && sameBuild;
    }

    private static bool IsRemoteVersionOrBuildNewer(string? localVer, string? remoteVer, SgwInstalledMeta? meta, SgwCatalogGame game)
    {
        if (IsRemoteNewer(localVer, remoteVer)) return true;
        if (meta != null && meta.GameId == game.GameId && !IsRemoteNewer(remoteVer, localVer))
        {
            if (game.TranslationReleaseId > 0 && meta.ReleaseId > 0 && game.TranslationReleaseId > meta.ReleaseId) return true;
            if (!string.IsNullOrWhiteSpace(game.InternalBuild) && !string.Equals(meta.InternalBuild, game.InternalBuild, StringComparison.OrdinalIgnoreCase)) return true;
        }
        return false;
    }

    private static bool TranslatorsCompatible(SpectrumRomRecord rom, SgwInstalledMeta? meta, bool localStormTeam, SgwCatalogGame game)
    {
        bool gameIsTranslated = game.IsTranslationRelease || game.HasTranslation || game.IsRussianTranslation;
        if (!gameIsTranslated) return false;
        if (localStormTeam) return game.IsStormTeam;

        string remoteTeam = game.EffectiveTranslator?.Trim() ?? string.Empty;
        if (meta != null && !string.IsNullOrWhiteSpace(meta.TranslatorTeam))
        {
            if (game.IsStormTeam) return false;
            return string.IsNullOrWhiteSpace(remoteTeam) || string.Equals(meta.TranslatorTeam.Trim(), remoteTeam, StringComparison.OrdinalIgnoreCase);
        }

        string nameAndTitle = $"{rom.FileName} {rom.Title}";
        Match m = ThirdPartyTeamRegex().Match(nameAndTitle);
        if (m.Success)
        {
            if (game.IsStormTeam) return false;
            return string.IsNullOrWhiteSpace(remoteTeam) || remoteTeam.Contains(m.Groups[1].Value, StringComparison.OrdinalIgnoreCase);
        }
        return true;
    }

    private static SgwCatalogGame? FindBestEditionMatch(
        SpectrumRomRecord rom,
        SgwInstalledMeta? meta,
        IReadOnlyList<string> localRegions,
        IReadOnlyList<SgwCatalogGame> candidates,
        bool preferMetaId)
    {
        if (candidates.Count == 0) return null;

        if (preferMetaId && meta != null && meta.GameId > 0)
        {
            var byId = candidates.FirstOrDefault(g => g.GameId == meta.GameId && IsSystemCompatible(rom.System, g.System));
            if (byId != null) return byId;
        }

        foreach (var g in candidates)
        {
            if (IsSystemCompatible(rom.System, g.System) && IsExactHashMatch(rom, g)) return g;
        }

        SgwCatalogGame? best = null;
        int bestScore = -1;
        foreach (var g in candidates)
        {
            if (!IsSystemCompatible(rom.System, g.System)) continue;
            if (!TitlesMatch(rom, g)) continue;
            var remoteRegions = SplitRegionStrings(g.Regions);
            if (!RegionsIntersect(localRegions, remoteRegions)) continue;

            int score = 100 + (g.IsStormTeam ? 10 : 0) + (g.FileExists ? 5 : 0);
            if (score > bestScore)
            {
                bestScore = score;
                best = g;
            }
        }
        return best;
    }

    private static bool TitlesMatch(SpectrumRomRecord rom, SgwCatalogGame game)
    {
        string a = NormalizeTitle(rom.GetDisplayTitle());
        string b = NormalizeTitle(rom.Title);
        string g1 = NormalizeTitle(game.Title);
        string g2 = NormalizeTitle(game.OriginalTitle);
        if (!string.IsNullOrEmpty(a) && (g1 == a || g2 == a)) return true;
        if (!string.IsNullOrEmpty(b) && (g1 == b || g2 == b)) return true;
        return false;
    }

    private static string NormalizeTitle(string? raw)
    {
        if (string.IsNullOrWhiteSpace(raw)) return string.Empty;
        string stripped = BracketTagRegex().Replace(raw, " ");
        stripped = ExplicitVersionRegex().Replace(stripped, " ");
        stripped = VersionTagRegex().Replace(stripped, " ");
        string norm = stripped.Normalize(NormalizationForm.FormD);
        var sb = new StringBuilder(norm.Length);
        foreach (char c in norm)
        {
            if (CharUnicodeInfo.GetUnicodeCategory(c) != UnicodeCategory.NonSpacingMark) sb.Append(c);
        }
        string s = sb.ToString()
            .Replace("'", string.Empty, StringComparison.Ordinal)
            .Replace("\u2019", string.Empty, StringComparison.Ordinal)
            .Replace("`", string.Empty, StringComparison.Ordinal)
            .ToLowerInvariant()
            .Replace("&", " and ");
        return NonAlnumRegex().Replace(s, " ").Trim();
    }

    private static string NormalizeRegionTag(string? raw)
    {
        if (string.IsNullOrWhiteSpace(raw)) return string.Empty;
        return raw.Trim().ToUpperInvariant() switch
        {
            "USA" or "US" or "U" => "US",
            "EUROPE" or "EU" or "EUR" or "E" => "EU",
            "UNITED KINGDOM" or "UK" or "GB" => "UK",
            "JAPAN" or "JP" or "JPN" or "J" => "JP",
            "AUSTRALIA" or "AU" or "AUS" => "AU",
            "WORLD" or "WW" or "WLD" or "W" => "WW",
            "RUSSIA" or "RU" or "RUS" or "R" => "RU",
            "SPAIN" or "ES" or "SPA" => "ES",
            "FRANCE" or "FR" or "FRA" => "FR",
            "GERMANY" or "DE" or "GER" => "DE",
            "ITALY" or "IT" or "ITA" => "IT",
            "KOREA" or "KR" or "KOR" => "KR",
            "BRAZIL" or "BR" or "BRA" => "BR",
            "CHINA" or "CN" or "CHN" => "CN",
            "TAIWAN" or "TW" or "TWN" => "TW",
            var other => other
        };
    }

    public static string FormatTranslationType(string? raw)
    {
        if (string.IsNullOrWhiteSpace(raw)) return string.Empty;
        string trimmed = raw.Trim();
        string norm = trimmed.ToUpperInvariant().Replace('-', '_').Replace(' ', '_');
        return norm switch
        {
            "TEXT_AND_TEXTURES" => SpectrumLoc.T("CatalogTransTypeTextAndTextures"),
            "TEXT_ONLY" or "TEXT" => SpectrumLoc.T("CatalogTransTypeTextOnly"),
            "TEXT_AND_VOICE" => SpectrumLoc.T("CatalogTransTypeTextAndVoice"),
            "FULL" or "TEXT_TEXTURES_VOICE" => SpectrumLoc.T("CatalogTransTypeFull"),
            "VOICE" or "VOICE_ONLY" => SpectrumLoc.T("CatalogTransTypeVoice"),
            "SUBTITLES" => SpectrumLoc.T("CatalogTransTypeSubtitles"),
            _ => CultureInfo.CurrentCulture.TextInfo.ToTitleCase(trimmed.Replace('_', ' ').ToLowerInvariant())
        };
    }

    public static string FormatSize(long bytes, string fallbackText)
    {
        if (!string.IsNullOrWhiteSpace(fallbackText)) return fallbackText;
        if (bytes <= 0) return "-";
        if (bytes < 1024) return $"{bytes} B";
        if (bytes < 1024 * 1024) return $"{bytes / 1024.0:F1} KB";
        return $"{bytes / (1024.0 * 1024.0):F2} MB";
    }
}
