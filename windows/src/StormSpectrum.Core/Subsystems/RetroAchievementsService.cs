// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using System.Text;
using System.Text.Json;
using StormSpectrum.Core.Models;
using StormSpectrum.Core.Native;
using StormSpectrum.Core.Paths;

namespace StormSpectrum.Core.Subsystems;

public sealed record RaAchievementInfo(
    int Id,
    string Title,
    string Description,
    int Points,
    string BadgeUrl,
    string Type,
    bool Unlocked,
    bool UnlockedHardcore,
    string MemAddr = "",
    int Flags = 3
);

public sealed record RaLeaderboardInfo(
    int Id,
    string Title,
    string Description,
    string Format,
    string Mem = "",
    bool LowerIsBetter = false,
    bool Hidden = false
);

public sealed record RaGameSessionInfo(
    int GameId,
    string GameTitle,
    string GameIconUrl,
    string BoxArtUrl,
    IReadOnlyList<RaAchievementInfo> Achievements,
    IReadOnlyList<RaLeaderboardInfo> Leaderboards,
    string RichPresencePatch = "",
    string GameHash = ""
)
{
    public int TotalCount => Achievements.Count;
    public int UnlockedCount => Achievements.Count(a => a.Unlocked || a.UnlockedHardcore);
    public int EarnedPoints => Achievements.Where(a => a.Unlocked || a.UnlockedHardcore).Sum(a => a.Points);
    public int TotalPoints => Achievements.Sum(a => a.Points);
    public int CompletionPercent => TotalCount > 0 ? (UnlockedCount * 100) / TotalCount : 0;
}

/// <summary>
/// RetroAchievements runtime service backed by storm_spectrum_core.dll rcheevos integration.
/// </summary>
public sealed class RetroAchievementsService
{
    private const string RaDoRequestUrl = "https://retroachievements.org/dorequest.php";

    private readonly HttpClient _httpClient;
    private readonly List<RetroAchievementsQueueItem> _offlineQueue = [];
    private readonly object _lock = new();
    private static volatile string s_activeEngineSegment = "fuse/1.6.0";

    public string Username { get; set; } = string.Empty;
    public string Token { get; set; } = string.Empty;
    public bool IsHardcoreMode { get; set; }
    public bool IsRichPresenceEnabled { get; set; } = true;
    public int Points { get; set; }
    public int SoftcorePoints { get; set; }
    public int Rank { get; set; }
    public string AvatarUrl { get; set; } = string.Empty;
    public string Motto { get; set; } = string.Empty;

    public bool IsLoggedIn => !string.IsNullOrWhiteSpace(Username) && !string.IsNullOrWhiteSpace(Token);
    public string ActiveGameHash { get; private set; } = string.Empty;
    public RaGameSessionInfo? ActiveSession { get; private set; }
    public string LastStatusMessage { get; private set; } = string.Empty;
    public bool IsEnabled { get; set; } = true;
    public bool IsEncoreMode { get; set; }
    public bool IsUnofficialEnabled { get; set; }
    public bool NotificationsEnabled { get; set; } = true;
    public bool LeaderboardsEnabled { get; set; } = true;
    public bool ShowLeaderboardPopups { get; set; } = true;
    public int PendingOfflineCount { get { lock (_lock) return _offlineQueue.Count; } }

    public RetroAchievementsService(HttpClient? httpClient = null)
    {
        _httpClient = httpClient ?? new HttpClient { Timeout = TimeSpan.FromSeconds(15) };
        RefreshDefaultUserAgent();
        LoadOfflineQueue();
    }

    public void SetActiveEngine(string? engineName)
    {
        string seg = string.IsNullOrWhiteSpace(engineName) ? "fuse/1.6.0" :
            engineName.Contains("81", StringComparison.OrdinalIgnoreCase) ? "eightyone/1.0.0" :
            engineName.Contains("ZEsar", StringComparison.OrdinalIgnoreCase) ? "zesarux/11.0" :
            "fuse/1.6.0";
        if (!string.Equals(s_activeEngineSegment, seg, StringComparison.Ordinal))
        {
            s_activeEngineSegment = seg;
            RefreshDefaultUserAgent();
        }
    }

    public static string BuildUserAgent()
    {
        var osVer = Environment.OSVersion.Version;
        return $"STORM-SPECTRUM/1.1.0 (Windows {osVer.Major}.{osVer.Minor}) {s_activeEngineSegment}";
    }

    private void RefreshDefaultUserAgent()
    {
        try
        {
            _httpClient.DefaultRequestHeaders.UserAgent.Clear();
            _httpClient.DefaultRequestHeaders.UserAgent.ParseAdd(BuildUserAgent());
        }
        catch { }
    }

    private async Task<HttpResponseMessage> SendRaRequestAsync(string url, string postBody, CancellationToken ct)
    {
        bool usePost = !string.IsNullOrEmpty(postBody);
        using var req = new HttpRequestMessage(usePost ? HttpMethod.Post : HttpMethod.Get, url);
        req.Headers.UserAgent.Clear();
        req.Headers.UserAgent.ParseAdd(BuildUserAgent());
        if (usePost)
        {
            req.Content = new StringContent(postBody, Encoding.UTF8, "application/x-www-form-urlencoded");
        }
        return await _httpClient.SendAsync(req, ct).ConfigureAwait(false);
    }

    public void Logout()
    {
        Username = string.Empty;
        Token = string.Empty;
        Points = 0;
        SoftcorePoints = 0;
        Rank = 0;
        AvatarUrl = string.Empty;
        Motto = string.Empty;
        ActiveSession = null;
        LastStatusMessage = "Logged out";
    }

    public bool IsFeatureAllowedInCurrentMode(string featureName)
    {
        if (!IsHardcoreMode) return true;
        return featureName.ToLowerInvariant() switch
        {
            "loadstate" or "savestate_load" or "quickload" or "quickresume" => false,
            "rewind" => false,
            "cheat" or "cheats" or "poke" => false,
            "ramfinder" or "memwrite" or "write_memory" => false,
            "slowdown" or "frameadvance" or "stepframe" => false,
            "softpatch" or "patch" => false,
            _ => true,
        };
    }

    public unsafe string ComputeMediaHash(string filePath, StormSpectrumSystem system)
    {
        if (string.IsNullOrWhiteSpace(filePath) || !File.Exists(filePath) || !NativeCore.IsAvailable)
            return string.Empty;

        byte* buf = stackalloc byte[33];
        if (NativeCore.storm_spectrum_compute_ra_hash(filePath, (int)system, buf) != 0)
        {
            int len = 0;
            while (len < 32 && buf[len] != 0) len++;
            string hash = len > 0 ? Encoding.ASCII.GetString(buf, len) : string.Empty;
            ActiveGameHash = hash;
            return hash;
        }
        return string.Empty;
    }

    public async Task<(bool Success, string Message)> LoginAsync(string username, string password, CancellationToken ct = default)
    {
        if (string.IsNullOrWhiteSpace(username) || string.IsNullOrWhiteSpace(password))
            return (false, "Username and password required");

        string user = username.Trim();
        try
        {
            if (!NativeCore.BuildLoginRequest(user, password, string.Empty, out string url, out string postBody))
            {
                url = RaDoRequestUrl;
                postBody = $"r=login2&u={Uri.EscapeDataString(user)}&p={Uri.EscapeDataString(password)}";
            }

            using var resp = await SendRaRequestAsync(url, postBody, ct).ConfigureAwait(false);
            string body = await resp.Content.ReadAsStringAsync(ct).ConfigureAwait(false);
            using var doc = JsonDocument.Parse(body);
            var root = doc.RootElement;
            if (root.TryGetProperty("Success", out var okProp) && okProp.GetBoolean())
            {
                Username = root.TryGetProperty("User", out var uProp) ? (uProp.GetString() ?? user) : user;
                Token = root.TryGetProperty("Token", out var tProp) ? (tProp.GetString() ?? string.Empty) : string.Empty;
                Points = ReadInt(root, "Score");
                SoftcorePoints = ReadInt(root, "SoftcoreScore");
                Rank = ReadInt(root, "Rank");
                Motto = root.TryGetProperty("Motto", out var mProp) ? (mProp.GetString() ?? string.Empty) : string.Empty;
                AvatarUrl = $"https://media.retroachievements.org/UserPic/{Uri.EscapeDataString(Username)}.png";
                LastStatusMessage = $"Connected: {Username} ({Points} pts)";
                _ = FlushOfflineQueueAsync(ct);
                return (true, LastStatusMessage);
            }

            string err = root.TryGetProperty("Error", out var eProp) ? (eProp.GetString() ?? "Login failed") : "Invalid credentials";
            LastStatusMessage = err;
            return (false, err);
        }
        catch (Exception ex)
        {
            LastStatusMessage = ex.Message;
            return (false, LastStatusMessage);
        }
    }

    public async Task<(bool Ok, int LatencyMs, string Details)> TestConnectionAsync(CancellationToken ct = default)
    {
        var sw = System.Diagnostics.Stopwatch.StartNew();
        try
        {
            if (IsLoggedIn)
            {
                if (!NativeCore.BuildLoginRequest(Username, string.Empty, Token, out string url, out string postBody))
                {
                    url = RaDoRequestUrl;
                    postBody = $"r=login2&u={Uri.EscapeDataString(Username)}&t={Uri.EscapeDataString(Token)}";
                }
                using var resp = await SendRaRequestAsync(url, postBody, ct).ConfigureAwait(false);
                sw.Stop();
                string body = await resp.Content.ReadAsStringAsync(ct).ConfigureAwait(false);
                using var doc = JsonDocument.Parse(body);
                bool ok = doc.RootElement.TryGetProperty("Success", out var p) && p.GetBoolean();
                if (ok)
                {
                    Points = ReadInt(doc.RootElement, "Score");
                    SoftcorePoints = ReadInt(doc.RootElement, "SoftcoreScore");
                    Rank = ReadInt(doc.RootElement, "Rank");
                    return (true, (int)sw.ElapsedMilliseconds, $"{Username} ({Points} pts, {sw.ElapsedMilliseconds} ms)");
                }
                return (false, (int)sw.ElapsedMilliseconds, $"Token rejected ({sw.ElapsedMilliseconds} ms)");
            }

            using var pingResp = await SendRaRequestAsync($"{RaDoRequestUrl}?r=gameid&m=00000000000000000000000000000000", string.Empty, ct).ConfigureAwait(false);
            sw.Stop();
            return (pingResp.IsSuccessStatusCode, (int)sw.ElapsedMilliseconds,
                pingResp.IsSuccessStatusCode ? $"RetroAchievements OK ({sw.ElapsedMilliseconds} ms)" : $"HTTP {(int)pingResp.StatusCode}");
        }
        catch (Exception ex)
        {
            sw.Stop();
            return (false, (int)sw.ElapsedMilliseconds, ex.Message);
        }
    }

    public async Task<bool> RefreshProfileAsync(CancellationToken ct = default)
    {
        if (!IsLoggedIn) return false;
        try
        {
            if (!NativeCore.BuildLoginRequest(Username, string.Empty, Token, out string url, out string postBody))
            {
                url = RaDoRequestUrl;
                postBody = $"r=login2&u={Uri.EscapeDataString(Username)}&t={Uri.EscapeDataString(Token)}";
            }
            using var resp = await SendRaRequestAsync(url, postBody, ct).ConfigureAwait(false);
            string body = await resp.Content.ReadAsStringAsync(ct).ConfigureAwait(false);
            using var doc = JsonDocument.Parse(body);
            var root = doc.RootElement;
            if (root.TryGetProperty("Success", out var okProp) && okProp.GetBoolean())
            {
                Points = ReadInt(root, "Score");
                SoftcorePoints = ReadInt(root, "SoftcoreScore");
                Rank = ReadInt(root, "Rank");
                Motto = root.TryGetProperty("Motto", out var mProp) ? (mProp.GetString() ?? string.Empty) : string.Empty;
                AvatarUrl = $"https://media.retroachievements.org/UserPic/{Uri.EscapeDataString(Username)}.png";
                return true;
            }
        }
        catch { }
        return false;
    }

    public async Task<RaGameSessionInfo?> FetchGameSessionAsync(string raHash, CancellationToken ct = default)
    {
        ActiveGameHash = raHash ?? string.Empty;
        if (!IsLoggedIn || string.IsNullOrWhiteSpace(ActiveGameHash)) return null;

        try
        {
            string idPost = $"r=gameid&m={Uri.EscapeDataString(ActiveGameHash)}";
            using var idResp = await SendRaRequestAsync(RaDoRequestUrl, idPost, ct).ConfigureAwait(false);
            string idJson = await idResp.Content.ReadAsStringAsync(ct).ConfigureAwait(false);
            using var idDoc = JsonDocument.Parse(idJson);
            int gameId = ReadInt(idDoc.RootElement, "GameID");
            if (gameId <= 0) return null;

            string patchPost = $"r=patch&u={Uri.EscapeDataString(Username)}&t={Uri.EscapeDataString(Token)}&g={gameId}";
            using var pResp = await SendRaRequestAsync(RaDoRequestUrl, patchPost, ct).ConfigureAwait(false);
            string pJson = await pResp.Content.ReadAsStringAsync(ct).ConfigureAwait(false);
            using var pDoc = JsonDocument.Parse(pJson);
            if (!pDoc.RootElement.TryGetProperty("PatchData", out var patchData)) return null;

            string title = patchData.TryGetProperty("Title", out var tEl) ? (tEl.GetString() ?? $"Game #{gameId}") : $"Game #{gameId}";
            string iconName = patchData.TryGetProperty("ImageIcon", out var iEl) ? (iEl.GetString() ?? string.Empty) : string.Empty;
            string gameIconUrl = string.IsNullOrWhiteSpace(iconName) ? string.Empty : $"https://media.retroachievements.org{iconName}";
            string boxArtName = patchData.TryGetProperty("ImageBoxArt", out var baEl) ? (baEl.GetString() ?? string.Empty) : string.Empty;
            string boxArtUrl = string.IsNullOrWhiteSpace(boxArtName) ? gameIconUrl : $"https://media.retroachievements.org{boxArtName}";
            string richPresencePatch = patchData.TryGetProperty("RichPresencePatch", out var rpEl) ? (rpEl.GetString() ?? string.Empty) : string.Empty;

            var casualUnlocks = await FetchUnlocksSetAsync(gameId, false, ct).ConfigureAwait(false);
            var hardUnlocks = await FetchUnlocksSetAsync(gameId, true, ct).ConfigureAwait(false);

            var list = new List<RaAchievementInfo>();
            if (patchData.TryGetProperty("Achievements", out var arr) && arr.ValueKind == JsonValueKind.Array)
            {
                foreach (var a in arr.EnumerateArray())
                {
                    int id = ReadInt(a, "ID");
                    string aTitle = a.TryGetProperty("Title", out var at) ? (at.GetString() ?? string.Empty) : string.Empty;
                    string desc = a.TryGetProperty("Description", out var ad) ? (ad.GetString() ?? string.Empty) : string.Empty;
                    int pts = ReadInt(a, "Points");
                    string badge = a.TryGetProperty("BadgeName", out var ab) ? (ab.GetString() ?? string.Empty) : string.Empty;
                    string type = a.TryGetProperty("Type", out var atyp) ? (atyp.GetString() ?? string.Empty) : string.Empty;
                    string memAddr = a.TryGetProperty("MemAddr", out var amem) ? (amem.GetString() ?? string.Empty) : string.Empty;
                    int flags = a.TryGetProperty("Flags", out _) ? ReadInt(a, "Flags") : 3;
                    bool isCasual = casualUnlocks.Contains(id);
                    bool isHard = hardUnlocks.Contains(id);
                    string badgeUrl = string.IsNullOrWhiteSpace(badge)
                        ? string.Empty
                        : $"https://media.retroachievements.org/Badge/{badge}{(isCasual || isHard ? "" : "_lock")}.png";
                    list.Add(new RaAchievementInfo(id, aTitle, desc, pts, badgeUrl, type, isCasual, isHard, memAddr, flags));
                }
            }

            var lbs = new List<RaLeaderboardInfo>();
            if (patchData.TryGetProperty("Leaderboards", out var lbArr) && lbArr.ValueKind == JsonValueKind.Array)
            {
                foreach (var lb in lbArr.EnumerateArray())
                {
                    bool lowerIsBetter = lb.TryGetProperty("LowerIsBetter", out var libEl) &&
                                         (libEl.ValueKind == JsonValueKind.True || (libEl.ValueKind == JsonValueKind.Number && libEl.GetInt32() != 0));
                    bool hidden = lb.TryGetProperty("Hidden", out var hidEl) &&
                                  (hidEl.ValueKind == JsonValueKind.True || (hidEl.ValueKind == JsonValueKind.Number && hidEl.GetInt32() != 0));
                    lbs.Add(new RaLeaderboardInfo(
                        ReadInt(lb, "ID"),
                        lb.TryGetProperty("Title", out var lbt) ? (lbt.GetString() ?? string.Empty) : string.Empty,
                        lb.TryGetProperty("Description", out var lbd) ? (lbd.GetString() ?? string.Empty) : string.Empty,
                        lb.TryGetProperty("Format", out var lbf) ? (lbf.GetString() ?? "VALUE") : "VALUE",
                        lb.TryGetProperty("Mem", out var lbm) ? (lbm.GetString() ?? string.Empty) : string.Empty,
                        lowerIsBetter,
                        hidden));
                }
            }

            var session = new RaGameSessionInfo(gameId, title, gameIconUrl, boxArtUrl, list, lbs, richPresencePatch, ActiveGameHash);
            ActiveSession = session;
            return session;
        }
        catch
        {
            return null;
        }
    }

    private async Task<HashSet<int>> FetchUnlocksSetAsync(int gameId, bool hardcore, CancellationToken ct)
    {
        var set = new HashSet<int>();
        try
        {
            string post = $"r=unlocks&u={Uri.EscapeDataString(Username)}&t={Uri.EscapeDataString(Token)}&g={gameId}&h={(hardcore ? 1 : 0)}";
            using var resp = await SendRaRequestAsync(RaDoRequestUrl, post, ct).ConfigureAwait(false);
            string body = await resp.Content.ReadAsStringAsync(ct).ConfigureAwait(false);
            using var doc = JsonDocument.Parse(body);
            if (doc.RootElement.TryGetProperty("UserUnlocks", out var arr) && arr.ValueKind == JsonValueKind.Array)
            {
                foreach (var el in arr.EnumerateArray())
                {
                    if (el.TryGetInt32(out int id)) set.Add(id);
                }
            }
        }
        catch { }
        return set;
    }

    public async Task<bool> StartSessionAsync(int gameId, string gameHash, bool hardcore, CancellationToken ct = default)
    {
        if (!IsLoggedIn || gameId <= 0) return false;
        try
        {
            if (!NativeCore.BuildStartSessionRequest(Username, Token, (uint)gameId, gameHash ?? string.Empty, hardcore, out string url, out string postBody))
            {
                url = RaDoRequestUrl;
                postBody = $"r=startsession&u={Uri.EscapeDataString(Username)}&t={Uri.EscapeDataString(Token)}&g={gameId}&h={(hardcore ? 1 : 0)}&m={Uri.EscapeDataString(gameHash ?? string.Empty)}";
            }
            using var resp = await SendRaRequestAsync(url, postBody, ct).ConfigureAwait(false);
            if (resp.IsSuccessStatusCode)
            {
                string body = await resp.Content.ReadAsStringAsync(ct).ConfigureAwait(false);
                if (IsRaJsonSuccess(body, out _))
                {
                    _ = FlushOfflineQueueAsync(ct);
                    return true;
                }
            }
        }
        catch { }
        return false;
    }

    public async Task<bool> SendPingAsync(int gameId, string gameHash, string richPresence, bool hardcore, CancellationToken ct = default)
    {
        if (!IsLoggedIn || gameId <= 0) return false;
        try
        {
            if (!NativeCore.BuildPingRequest(Username, Token, (uint)gameId, richPresence ?? string.Empty, gameHash ?? string.Empty, hardcore, out string url, out string postBody))
            {
                url = RaDoRequestUrl;
                postBody = $"r=ping&u={Uri.EscapeDataString(Username)}&t={Uri.EscapeDataString(Token)}&g={gameId}&m={Uri.EscapeDataString(richPresence ?? string.Empty)}&h={(hardcore ? 1 : 0)}&x={Uri.EscapeDataString(gameHash ?? string.Empty)}";
            }
            using var resp = await SendRaRequestAsync(url, postBody, ct).ConfigureAwait(false);
            if (resp.IsSuccessStatusCode)
            {
                string body = await resp.Content.ReadAsStringAsync(ct).ConfigureAwait(false);
                if (IsRaJsonSuccess(body, out _))
                {
                    if (PendingOfflineCount > 0) _ = FlushOfflineQueueAsync(ct);
                    return true;
                }
            }
        }
        catch { }
        return false;
    }

    public async Task<bool> AwardAchievementAsync(int achievementId, bool hardcore, string gameHash, CancellationToken ct = default)
    {
        if (!IsLoggedIn) return false;
        MarkLocalAchievementUnlocked(achievementId, hardcore);

        try
        {
            if (NativeCore.BuildAwardRequest(Username, Token, (uint)achievementId, hardcore, gameHash ?? ActiveGameHash, out string url, out string postBody))
            {
                using var response = await SendRaRequestAsync(url, postBody, ct).ConfigureAwait(false);
                if (response.IsSuccessStatusCode)
                {
                    string respBody = await response.Content.ReadAsStringAsync(ct).ConfigureAwait(false);
                    if (IsRaJsonSuccess(respBody, out bool alreadyUnlocked) || alreadyUnlocked)
                    {
                        try
                        {
                            using var doc = JsonDocument.Parse(respBody);
                            if (doc.RootElement.TryGetProperty("Score", out _)) Points = ReadInt(doc.RootElement, "Score");
                            if (doc.RootElement.TryGetProperty("SoftcoreScore", out _)) SoftcorePoints = ReadInt(doc.RootElement, "SoftcoreScore");
                        }
                        catch { }
                        return true;
                    }
                }
            }
        }
        catch { }

        EnqueueOfflineItem(new RetroAchievementsQueueItem
        {
            Kind = "award",
            TargetId = (uint)achievementId,
            Hardcore = hardcore,
            GameHash = string.IsNullOrWhiteSpace(gameHash) ? ActiveGameHash : gameHash,
            CreatedUtc = DateTime.UtcNow
        });
        return false;
    }

    public async Task<bool> SubmitLeaderboardAsync(int lboardId, int score, string gameHash, bool hardcore, CancellationToken ct = default)
    {
        if (!IsLoggedIn || !hardcore || lboardId <= 0) return false;
        try
        {
            if (NativeCore.BuildLboardRequest(Username, Token, (uint)lboardId, score, gameHash ?? ActiveGameHash, out string url, out string postBody))
            {
                using var response = await SendRaRequestAsync(url, postBody, ct).ConfigureAwait(false);
                if (response.IsSuccessStatusCode)
                {
                    string respBody = await response.Content.ReadAsStringAsync(ct).ConfigureAwait(false);
                    if (IsRaJsonSuccess(respBody, out _)) return true;
                }
            }
        }
        catch { }

        EnqueueOfflineItem(new RetroAchievementsQueueItem
        {
            Kind = "leaderboard",
            TargetId = (uint)lboardId,
            Score = score,
            Hardcore = true,
            GameHash = string.IsNullOrWhiteSpace(gameHash) ? ActiveGameHash : gameHash,
            CreatedUtc = DateTime.UtcNow
        });
        return false;
    }

    private void MarkLocalAchievementUnlocked(int achievementId, bool hardcore)
    {
        var session = ActiveSession;
        if (session == null) return;
        var updated = session.Achievements.Select(a =>
        {
            if (a.Id != achievementId) return a;
            return a with { Unlocked = a.Unlocked || !hardcore, UnlockedHardcore = a.UnlockedHardcore || hardcore };
        }).ToList();
        ActiveSession = session with { Achievements = updated };
    }

    private void EnqueueOfflineItem(RetroAchievementsQueueItem item)
    {
        lock (_lock) _offlineQueue.Add(item);
        SaveOfflineQueue();
    }

    public async Task<int> FlushOfflineQueueAsync(CancellationToken ct = default)
    {
        if (!IsLoggedIn) return 0;
        List<RetroAchievementsQueueItem> toProcess;
        lock (_lock)
        {
            if (_offlineQueue.Count == 0) return 0;
            toProcess = _offlineQueue.ToList();
        }

        int submitted = 0;
        var remaining = new List<RetroAchievementsQueueItem>();
        foreach (var item in toProcess)
        {
            if (ct.IsCancellationRequested) { remaining.Add(item); continue; }
            try
            {
                bool built = string.Equals(item.Kind, "leaderboard", StringComparison.OrdinalIgnoreCase)
                    ? NativeCore.BuildLboardRequest(Username, Token, item.TargetId, item.Score, item.GameHash, out string url, out string postBody)
                    : NativeCore.BuildAwardRequest(Username, Token, item.TargetId, item.Hardcore, item.GameHash, out url, out postBody);

                if (built)
                {
                    using var response = await SendRaRequestAsync(url, postBody, ct).ConfigureAwait(false);
                    if (response.IsSuccessStatusCode)
                    {
                        string respBody = await response.Content.ReadAsStringAsync(ct).ConfigureAwait(false);
                        if (IsRaJsonSuccess(respBody, out bool alreadyUnlocked) || alreadyUnlocked)
                        {
                            submitted++;
                            continue;
                        }
                    }
                }
            }
            catch { }
            remaining.Add(item);
        }

        lock (_lock)
        {
            _offlineQueue.Clear();
            _offlineQueue.AddRange(remaining);
        }
        SaveOfflineQueue();
        return submitted;
    }

    private static bool IsRaJsonSuccess(string body, out bool alreadyUnlocked)
    {
        alreadyUnlocked = false;
        if (string.IsNullOrWhiteSpace(body)) return false;
        try
        {
            using var doc = JsonDocument.Parse(body);
            var root = doc.RootElement;
            if (root.TryGetProperty("Success", out var sProp) &&
                (sProp.ValueKind == JsonValueKind.True || (sProp.ValueKind == JsonValueKind.Number && sProp.TryGetInt32(out int sv) && sv != 0)))
                return true;
            if (root.TryGetProperty("Error", out var eProp) && eProp.ValueKind == JsonValueKind.String)
            {
                if ((eProp.GetString() ?? string.Empty).Contains("already unlocked", StringComparison.OrdinalIgnoreCase))
                    alreadyUnlocked = true;
            }
        }
        catch { }
        return false;
    }

    private static int ReadInt(JsonElement root, string name)
    {
        if (!root.TryGetProperty(name, out var el)) return 0;
        if (el.ValueKind == JsonValueKind.Number && el.TryGetInt32(out int v)) return v;
        if (el.ValueKind == JsonValueKind.String && int.TryParse(el.GetString(), out int sv)) return sv;
        return 0;
    }

    private void LoadOfflineQueue()
    {
        string path = StormSpectrumPaths.RetroAchievementsQueuePath;
        if (!File.Exists(path)) return;
        try
        {
            string json = File.ReadAllText(path);
            var items = JsonSerializer.Deserialize(json, SpectrumJsonContext.Default.ListRetroAchievementsQueueItem);
            if (items != null)
            {
                lock (_lock) { _offlineQueue.Clear(); _offlineQueue.AddRange(items); }
            }
        }
        catch { }
    }

    private void SaveOfflineQueue()
    {
        try
        {
            string path = StormSpectrumPaths.RetroAchievementsQueuePath;
            Directory.CreateDirectory(Path.GetDirectoryName(path)!);
            List<RetroAchievementsQueueItem> snapshot;
            lock (_lock) snapshot = _offlineQueue.ToList();
            File.WriteAllText(path, JsonSerializer.Serialize(snapshot, SpectrumJsonContext.Default.ListRetroAchievementsQueueItem));
        }
        catch { }
    }
}
