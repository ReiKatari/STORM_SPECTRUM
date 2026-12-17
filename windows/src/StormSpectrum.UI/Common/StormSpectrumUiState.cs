// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using System.Globalization;
using Avalonia.Media;
using Storm.AuroraFluid.Kit.Platform;
using Storm.AuroraFluid.Kit.Services;
using StormSpectrum.Core.Configuration;
using StormSpectrum.Core.Engine;
using StormSpectrum.Core.Library;
using StormSpectrum.Core.Localization;
using StormSpectrum.Core.Models;
using StormSpectrum.Core.Native;
using StormSpectrum.Core.Paths;
using StormSpectrum.Core.Subsystems;
using StormSpectrum.Core.Systems;

namespace StormSpectrum.UI.Common;

public enum NavSectionKind
{
    Library = 0,
    Favorites = 1,
    Recent = 2,
    SkinsAndOverlays = 3,
    Achievements = 4,
    Settings = 5,
    Catalog = 6,
    Netplay = 7,
    PlayerStats = 8,
}

public enum SpectrumViewMode
{
    BentoCards = 0,
    CollectorTable = 1,
}

public sealed class StormSpectrumUiState
{
    private static readonly Lazy<StormSpectrumUiState> s_instance = new(() => new StormSpectrumUiState());
    public static StormSpectrumUiState Instance => s_instance.Value;

    public SpectrumAppSettings Settings { get; }
    public RomLibraryService Library { get; }
    public SpectrumEmulatorSession Emulator { get; }
    public SpectrumCheatService Cheats { get; }
    public RetroAchievementsService RetroAchievements { get; }
    public SgwCatalogService CatalogService { get; }

    public IReadOnlyList<SgwCatalogGame> CatalogGames { get; private set; } = [];
    public IReadOnlyDictionary<string, SgwGameUpdateInfo> AvailableRomUpdates { get; private set; } =
        new Dictionary<string, SgwGameUpdateInfo>(StringComparer.OrdinalIgnoreCase);

    public NavSectionKind ActiveNavSection { get; private set; } = NavSectionKind.Library;
    public SpectrumScopeFilter ActiveScopeFilter { get; private set; } = SpectrumScopeFilter.AllGames;
    public SpectrumPlatformFilter ActiveFilter { get; private set; } = SpectrumPlatformFilter.All;
    public string? ActiveModFilter { get; private set; }
    public SpectrumSortMode ActiveSort { get; private set; } = SpectrumSortMode.Title;
    public SpectrumViewMode ActiveViewMode { get; private set; } = SpectrumViewMode.BentoCards;
    public string SearchQuery { get; private set; } = string.Empty;

    private readonly object _metricsLock = new();
    private SpectrumFrameMetrics _lastMetrics;

    public SpectrumRomRecord? SelectedRom { get; private set; }
    public SpectrumRomRecord? ActiveEmulationRom { get; private set; }
    public bool IsEmulationActive { get; private set; }
    public bool IsPaused { get; private set; }
    public bool IsHiddenToTray { get; private set; }
    public bool IsFullscreen { get; private set; }

    // UI-only preferences persisted AOT-safely outside unowned SpectrumSettings.cs
    public bool CloseToTrayEnabled { get; private set; } = true;
    public bool ShowFpsOverlay { get; private set; } = false;

    // Background self-update tracking (matching STORM DS MoveToBackground)
    private CancellationTokenSource? _bgUpdateCts;
    public bool IsBackgroundUpdateDownloading { get; private set; }
    public int BackgroundUpdatePercent { get; private set; }
    public string BackgroundUpdateStatusText { get; private set; } = string.Empty;
    public AuroraUpdateCheckResult? BackgroundUpdateResult { get; private set; }
    public CancellationTokenSource? ActiveBackgroundUpdateCts => _bgUpdateCts;

    private static string UiPrefsPath => Path.Combine(StormSpectrumPaths.ConfigDirectory, "ui_prefs.ini");

    public SpectrumFrameMetrics LastMetrics
    {
        get { lock (_metricsLock) return _lastMetrics; }
        set { lock (_metricsLock) _lastMetrics = value; }
    }

    public event Action? StateChanged;
    public event Action<SpectrumRomRecord?>? RomSelected;
    public event Action<SpectrumRomRecord?>? EmulationStarted;
    public event Action? EmulationStopped;
    public event Action<NavSectionKind>? NavSectionChanged;
    public event Action? FilterChanged;
    public event Action? OpenSettingsWindowRequested;
    public event Action? SkinOrOverlayChanged;
    public event Action? UiScaleChanged;
    public event Action? FullscreenToggled;
    public event Action<bool>? FullscreenChanged;
    public event Action<bool>? UpdateCheckRequested;
    public event Action<SpectrumRomRecord, int>? RomModalRequested;
    public event Action<SpectrumRomRecord>? CoverViewerRequested;
    public event Action<SpectrumRomRecord>? DeleteRomRequested;
    public event Action<SpectrumRomRecord>? CloudStreamLaunchRequested;
    public event Action<bool>? HiddenToTrayChanged;
    public event Action? SettingsSaved;
    public event Action? SettingsChanged;
    public event Action<string>? StatusNotification;
    public event Action? RomUpdatesChanged;
    public event Action<int>? SettingsTabRequested;
    public event Action? CatalogUpdatesRequested;
    public event Action? BackgroundUpdateChanged;
    public event Action? RestoreUpdateModalRequested;

    public void BeginBackgroundUpdate(AuroraUpdateCheckResult result, CancellationTokenSource cts)
    {
        _bgUpdateCts = cts;
        BackgroundUpdateResult = result;
        IsBackgroundUpdateDownloading = true;
        BackgroundUpdatePercent = 0;
        BackgroundUpdateStatusText = string.Empty;
        BackgroundUpdateChanged?.Invoke();
    }

    public void ReportBackgroundUpdateProgress(int percent, string statusText)
    {
        BackgroundUpdatePercent = Math.Clamp(percent, 0, 100);
        BackgroundUpdateStatusText = statusText ?? string.Empty;
        BackgroundUpdateChanged?.Invoke();
    }

    public void EndBackgroundUpdate()
    {
        IsBackgroundUpdateDownloading = false;
        _bgUpdateCts = null;
        BackgroundUpdateChanged?.Invoke();
    }

    public void CancelBackgroundUpdate()
    {
        try { _bgUpdateCts?.Cancel(); } catch { }
        IsBackgroundUpdateDownloading = false;
        _bgUpdateCts = null;
        BackgroundUpdateChanged?.Invoke();
    }

    public void RequestRestoreUpdateModal() => RestoreUpdateModalRequested?.Invoke();

    private StormSpectrumUiState()
    {
        Settings = SpectrumSettingsStore.Load();
        LoadUiPrefs();
        AuroraTrayManager.Instance.CloseToTrayEnabled = CloseToTrayEnabled;

        Library = new RomLibraryService();
        Emulator = new SpectrumEmulatorSession();
        Cheats = new SpectrumCheatService();
        RetroAchievements = new RetroAchievementsService();
        CatalogService = new SgwCatalogService();

        Library.SyncFavoritesAndRecents(Settings);
        SyncServicesFromSettings();

        Library.LibraryChanged += () =>
        {
            Library.SyncFavoritesAndRecents(Settings);
            if (Settings.ShowLibretroCovers || Settings.ShowRaCovers)
            {
                _ = Library.PreloadAllMissingCoversAsync();
            }
            void NotifyOnUi()
            {
                if (SelectedRom == null && Library.AllRoms.Count > 0)
                {
                    SelectRom(Library.AllRoms[0]);
                }
                RecomputeLibraryUpdates();
                StateChanged?.Invoke();
            }
            if (Avalonia.Threading.Dispatcher.UIThread.CheckAccess()) NotifyOnUi();
            else Avalonia.Threading.Dispatcher.UIThread.Post(NotifyOnUi);
        };

        Emulator.FrameCompleted += metrics => LastMetrics = metrics;
        Emulator.StatusMessage += NotifyStatus;
    }

    private void LoadUiPrefs()
    {
        try
        {
            if (!File.Exists(UiPrefsPath)) return;
            foreach (string rawLine in File.ReadAllLines(UiPrefsPath))
            {
                int eq = rawLine.IndexOf('=');
                if (eq <= 0) continue;
                string key = rawLine[..eq].Trim();
                string val = rawLine[(eq + 1)..].Trim();
                if (string.Equals(key, "CloseToTrayEnabled", StringComparison.OrdinalIgnoreCase) && bool.TryParse(val, out bool ctt))
                    CloseToTrayEnabled = ctt;
                else if (string.Equals(key, "ShowFpsOverlay", StringComparison.OrdinalIgnoreCase) && bool.TryParse(val, out bool fps))
                    ShowFpsOverlay = fps;
            }
        }
        catch { }
    }

    private void SaveUiPrefs()
    {
        try
        {
            Directory.CreateDirectory(StormSpectrumPaths.ConfigDirectory);
            File.WriteAllText(UiPrefsPath, $"CloseToTrayEnabled={CloseToTrayEnabled}\nShowFpsOverlay={ShowFpsOverlay}\n");
        }
        catch { }
    }

    public void SetCloseToTrayEnabled(bool enabled)
    {
        CloseToTrayEnabled = enabled;
        AuroraTrayManager.Instance.CloseToTrayEnabled = enabled;
        SaveUiPrefs();
        StateChanged?.Invoke();
    }

    public void SetShowFpsOverlay(bool enabled)
    {
        ShowFpsOverlay = enabled;
        SaveUiPrefs();
        SettingsChanged?.Invoke();
        StateChanged?.Invoke();
    }

    public void SyncServicesFromSettings()
    {
        Library.ConfigureCoverSources(Settings.ShowLibretroCovers, Settings.ShowRaCovers, Settings.RetroAchievementsUsername, Settings.RetroAchievementsToken);
        RetroAchievements.Username = Settings.RetroAchievementsUsername;
        RetroAchievements.Token = Settings.RetroAchievementsToken;
        RetroAchievements.IsHardcoreMode = Settings.RetroAchievementsHardcoreMode;
        RetroAchievements.IsRichPresenceEnabled = Settings.RetroAchievementsRichPresence;
        RetroAchievements.Points = Settings.RetroAchievementsPoints;
        RetroAchievements.SoftcorePoints = Settings.RetroAchievementsSoftcorePoints;
        RetroAchievements.Rank = Settings.RetroAchievementsRank;
        RetroAchievements.IsEnabled = Settings.RetroAchievementsEnabled;
        RetroAchievements.IsEncoreMode = Settings.RetroAchievementsEncoreMode;
        RetroAchievements.IsUnofficialEnabled = Settings.RetroAchievementsUnofficial;
        RetroAchievements.NotificationsEnabled = Settings.RetroAchievementsNotifications;
        RetroAchievements.LeaderboardsEnabled = Settings.RetroAchievementsLeaderboards;
        RetroAchievements.ShowLeaderboardPopups = Settings.RetroAchievementsShowLeaderboardPopups;
    }

    public void SetHardcoreModeFromUi(bool enabled)
    {
        Settings.RetroAchievementsHardcoreMode = enabled;
        if (enabled)
        {
            Settings.RetroAchievementsRichPresence = true;
            Settings.RetroAchievementsLeaderboards = true;
            Settings.RetroAchievementsUnofficial = false;
        }
        SyncServicesFromSettings();
        SpectrumSettingsStore.Save(Settings);
        if (IsEmulationActive && Emulator.NativeContext != nint.Zero)
        {
            NativeCore.storm_spectrum_set_hardcore_mode(Emulator.NativeContext, enabled ? 1 : 0);
            Emulator.ApplySettings(Settings, RetroAchievements.IsHardcoreMode);
            ApplyLiveCheats();
        }
        SettingsSaved?.Invoke();
        SettingsChanged?.Invoke();
        StateChanged?.Invoke();
    }

    public void SaveAndApplySettings(bool notify = false) => SaveSettings(notify);

    public void NavigateTo(NavSectionKind section) => SetNavSection(section);

    public Task RescanLibraryAsync() => Library.ScanDirectoriesAsync(Settings.RomDirectories);

    public void SaveSettings(bool notify = false)
    {
        SpectrumSettingsStore.Save(Settings);
        SyncServicesFromSettings();
        if (IsEmulationActive)
        {
            Emulator.ApplySettings(Settings, RetroAchievements.IsHardcoreMode);
        }
        SettingsSaved?.Invoke();
        SettingsChanged?.Invoke();
        SkinOrOverlayChanged?.Invoke();
        if (notify) NotifyStatus(SpectrumLoc.T("SettingsSavedMsg"));
    }

    public void NotifyStatus(string message) => StatusNotification?.Invoke(message ?? string.Empty);

    public void SelectRom(SpectrumRomRecord? rom)
    {
        SelectedRom = rom;
        if (Avalonia.Threading.Dispatcher.UIThread.CheckAccess()) RomSelected?.Invoke(rom);
        else Avalonia.Threading.Dispatcher.UIThread.Post(() => RomSelected?.Invoke(rom));
        if (rom != null && (Settings.ShowLibretroCovers || Settings.ShowRaCovers) && string.IsNullOrWhiteSpace(rom.CoverLocalPath))
        {
            if (rom.IsCloudSgw)
            {
                _ = Task.Run(async () =>
                {
                    try
                    {
                        string? cover = await CatalogService.GetOrDownloadCoverPathAsync(SgwDirectPlayService.ToCatalogGame(rom)).ConfigureAwait(false);
                        if (!string.IsNullOrWhiteSpace(cover))
                        {
                            rom.CoverLocalPath = cover;
                            Library.NotifyCoverArtUpdated(rom);
                        }
                    }
                    catch { }
                });
            }
            else
            {
                _ = Library.EnsureCoverArtAsync(rom);
            }
        }
    }

    public void RequestDeleteRom(SpectrumRomRecord rom)
    {
        if (rom == null || rom.IsCloudSgw) return;
        if (Avalonia.Threading.Dispatcher.UIThread.CheckAccess()) DeleteRomRequested?.Invoke(rom);
        else Avalonia.Threading.Dispatcher.UIThread.Post(() => DeleteRomRequested?.Invoke(rom));
    }

    public bool DeleteRomFromDisk(SpectrumRomRecord rom)
    {
        if (rom == null || rom.IsCloudSgw) return false;
        if (IsEmulationActive && ActiveEmulationRom != null &&
            string.Equals(ActiveEmulationRom.FilePath, rom.FilePath, StringComparison.OrdinalIgnoreCase))
        {
            StopEmulation();
        }

        var (ok, err) = Library.DeleteRomFromDisk(rom, Settings);
        if (!ok)
        {
            NotifyStatus(SpectrumLoc.Format("DeleteGameFailedFmt", rom.GetDisplayTitle(), err ?? "Error"));
            return false;
        }

        SpectrumSettingsStore.Save(Settings);
        if (SelectedRom != null && string.Equals(SelectedRom.FilePath, rom.FilePath, StringComparison.OrdinalIgnoreCase))
        {
            SelectRom(GetEffectiveLibraryRoms().FirstOrDefault());
        }
        RecomputeLibraryUpdates();
        NotifyStatus(SpectrumLoc.Format("DeleteGameSuccessFmt", rom.GetDisplayTitle()));
        FilterChanged?.Invoke();
        StateChanged?.Invoke();
        return true;
    }

    public void SetSgwDirectPlayEnabled(bool enabled)
    {
        if (Settings.SgwDirectPlayEnabled == enabled) return;
        Settings.SgwDirectPlayEnabled = enabled;
        SpectrumSettingsStore.Save(Settings);
        SettingsSaved?.Invoke();
        SettingsChanged?.Invoke();
        FilterChanged?.Invoke();
        StateChanged?.Invoke();
        if (enabled && CatalogGames.Count == 0)
        {
            _ = RefreshCatalogAndUpdatesAsync(forceRefresh: false);
        }
    }

    public IReadOnlyList<SpectrumRomRecord> GetEffectiveLibraryRoms()
    {
        var local = Library.AllRoms;
        if (!Settings.SgwDirectPlayEnabled || CatalogGames.Count == 0)
        {
            return local;
        }
        return SgwDirectPlayService.MergeCloudCatalogIntoLibrary(local, CatalogGames, CatalogService, Settings);
    }

    public void RequestSettingsTab(int tabIndex)
    {
        if (Avalonia.Threading.Dispatcher.UIThread.CheckAccess())
        {
            SettingsTabRequested?.Invoke(tabIndex);
            OpenSettingsWindowRequested?.Invoke();
        }
        else
        {
            Avalonia.Threading.Dispatcher.UIThread.Post(() =>
            {
                SettingsTabRequested?.Invoke(tabIndex);
                OpenSettingsWindowRequested?.Invoke();
            });
        }
    }

    public void RequestOpenSettingsWindow(int? tabIndex = null)
    {
        if (tabIndex.HasValue)
        {
            RequestSettingsTab(tabIndex.Value);
            return;
        }
        if (Avalonia.Threading.Dispatcher.UIThread.CheckAccess()) OpenSettingsWindowRequested?.Invoke();
        else Avalonia.Threading.Dispatcher.UIThread.Post(() => OpenSettingsWindowRequested?.Invoke());
    }

    public void SetNavSection(NavSectionKind section)
    {
        if (section == NavSectionKind.Settings)
        {
            RequestOpenSettingsWindow();
            return;
        }
        ActiveNavSection = section;
        if (section == NavSectionKind.Favorites)
        {
            ActiveScopeFilter = SpectrumScopeFilter.Favorites;
            FilterChanged?.Invoke();
        }
        else if (section == NavSectionKind.Recent)
        {
            ActiveScopeFilter = SpectrumScopeFilter.RecentlyPlayed;
            FilterChanged?.Invoke();
        }
        else if (section == NavSectionKind.Library && ActiveScopeFilter is SpectrumScopeFilter.Favorites or SpectrumScopeFilter.RecentlyPlayed)
        {
            ActiveScopeFilter = SpectrumScopeFilter.AllGames;
            FilterChanged?.Invoke();
        }
        NavSectionChanged?.Invoke(section);
        StateChanged?.Invoke();
    }

    public void SetScopeFilter(SpectrumScopeFilter scope)
    {
        ActiveScopeFilter = scope;
        FilterChanged?.Invoke();
        StateChanged?.Invoke();
    }

    public void SetFilter(SpectrumPlatformFilter filter)
    {
        ActiveFilter = filter;
        if (filter == SpectrumPlatformFilter.All) ActiveModFilter = null;
        FilterChanged?.Invoke();
        StateChanged?.Invoke();
    }

    public void SetModFilter(string? modFilter)
    {
        ActiveModFilter = string.Equals(ActiveModFilter, modFilter, StringComparison.OrdinalIgnoreCase)
            ? null
            : (string.IsNullOrWhiteSpace(modFilter) ? null : modFilter);
        FilterChanged?.Invoke();
        StateChanged?.Invoke();
    }

    public void SetSort(SpectrumSortMode sort)
    {
        ActiveSort = sort;
        FilterChanged?.Invoke();
        StateChanged?.Invoke();
    }

    public void SetViewMode(SpectrumViewMode mode)
    {
        ActiveViewMode = mode;
        StateChanged?.Invoke();
    }

    public void SetSearchQuery(string query)
    {
        SearchQuery = query ?? string.Empty;
        FilterChanged?.Invoke();
        StateChanged?.Invoke();
    }

    public void ToggleFavorite(SpectrumRomRecord rom)
    {
        Library.ToggleFavorite(rom, Settings);
        SpectrumSettingsStore.Save(Settings);
        StateChanged?.Invoke();
    }

    public (int TotalModCount, List<(string Tag, int Count)> Options) GetAvailableModOptions()
        => RomModTagExtractor.CollectAvailableModOptions(GetEffectiveLibraryRoms());

    public IReadOnlyList<SpectrumRomRecord> GetFilteredRoms()
    {
        var list = RomLibraryService.FilterAndSort(
            GetEffectiveLibraryRoms(),
            ActiveFilter,
            ActiveSort,
            SearchQuery,
            ActiveModFilter,
            ActiveScopeFilter,
            r => (r.IsCloudSgw && r.SgwHasTranslation) ||
                 SgwCatalogService.HasRussianTranslationMarker(r) ||
                 CatalogService.IsInstalledAsTranslated(r.FilePath, r.Md5));
        if (ActiveNavSection == NavSectionKind.Favorites)
        {
            return list.Where(r => r.IsFavorite).ToList();
        }
        if (ActiveNavSection == NavSectionKind.Recent)
        {
            return list.Where(r => r.PlayCount > 0 || r.LastPlayedUtc.HasValue).OrderByDescending(r => r.LastPlayedUtc).ToList();
        }
        return list;
    }

    public bool StartEmulation(SpectrumRomRecord? rom = null)
    {
        var target = rom ?? SelectedRom;
        if (target == null)
        {
            NotifyStatus(SpectrumLoc.T("UiSelectOrDropRom"));
            return false;
        }
        SelectRom(target);

        if (target.IsCloudSgw)
        {
            string? cached = !string.IsNullOrWhiteSpace(target.StreamedLocalPath) && File.Exists(target.StreamedLocalPath)
                ? target.StreamedLocalPath
                : SgwDirectPlayService.FindCachedStreamedPath(target);
            if (!string.IsNullOrWhiteSpace(cached) && File.Exists(cached))
            {
                target.StreamedLocalPath = cached;
            }
            else
            {
                if (Avalonia.Threading.Dispatcher.UIThread.CheckAccess()) CloudStreamLaunchRequested?.Invoke(target);
                else Avalonia.Threading.Dispatcher.UIThread.Post(() => CloudStreamLaunchRequested?.Invoke(target));
                return true;
            }
        }
        else if (!File.Exists(target.FilePath))
        {
            NotifyStatus($"File not found: {target.FileName}");
            return false;
        }

        if (!Emulator.LoadAndStartMedia(target, Settings, Cheats, RetroAchievements))
        {
            NotifyStatus($"Failed to load {target.FileName}");
            return false;
        }

        Library.RecordLaunch(target, Settings);
        string raHash = !string.IsNullOrWhiteSpace(Emulator.LoadedRaHash) ? Emulator.LoadedRaHash : target.RaHash;
        if (!string.IsNullOrWhiteSpace(raHash)) target.RaHash = raHash;

        if (RetroAchievements.IsEnabled && RetroAchievements.IsLoggedIn && !string.IsNullOrWhiteSpace(raHash))
        {
            _ = Task.Run(async () =>
            {
                var session = await RetroAchievements.FetchGameSessionAsync(raHash).ConfigureAwait(false);
                if (session != null && IsEmulationActive)
                {
                    NotifyStatus($"{session.GameTitle} ({session.UnlockedCount}/{session.TotalCount} RA)");
                }
            });
        }

        SpectrumSettingsStore.Save(Settings);
        ActiveEmulationRom = target;
        IsEmulationActive = true;
        IsPaused = false;
        EmulationStarted?.Invoke(target);
        StateChanged?.Invoke();
        return true;
    }

    public void StartRomFromPath(string romPath)
    {
        var rec = Library.AddOrUpdateMedia(romPath);
        if (rec != null)
        {
            StartEmulation(rec);
        }
        else
        {
            NotifyStatus($"Unsupported media: {Path.GetFileName(romPath)}");
        }
    }

    public bool BootMachineBasic(StormSpectrumSystem system, StormSpectrumModel submodel = StormSpectrumModel.Auto)
    {
        if (!Emulator.StartSystemWithoutMedia(system, submodel, Settings))
        {
            NotifyStatus($"Failed to boot {SpectrumSystems.GetDisplayName(system)}");
            return false;
        }
        ActiveEmulationRom = null;
        IsEmulationActive = true;
        IsPaused = false;
        EmulationStarted?.Invoke(null);
        StateChanged?.Invoke();
        return true;
    }

    public void StopEmulation()
    {
        if (!IsEmulationActive && !Emulator.IsRunning) return;
        Emulator.Stop();
        ActiveEmulationRom = null;
        IsEmulationActive = false;
        IsPaused = false;
        EmulationStopped?.Invoke();
        StateChanged?.Invoke();
    }

    public void TogglePause()
    {
        if (!IsEmulationActive) return;
        IsPaused = !IsPaused;
        Emulator.SetPaused(IsPaused);
        StateChanged?.Invoke();
    }

    public void SetPaused(bool paused)
    {
        if (!IsEmulationActive) return;
        IsPaused = paused;
        Emulator.SetPaused(paused);
        StateChanged?.Invoke();
    }

    public void SetHiddenToTray(bool hidden)
    {
        if (IsHiddenToTray == hidden) return;
        IsHiddenToTray = hidden;
        if (IsEmulationActive)
        {
            Emulator.SetPaused(hidden || IsPaused);
        }
        HiddenToTrayChanged?.Invoke(hidden);
        StateChanged?.Invoke();
    }

    public void ApplyLiveCheats()
    {
        if (!IsEmulationActive || Emulator.NativeContext == nint.Zero) return;
        bool allowed = !Emulator.IsHardcoreMode && RetroAchievements.IsFeatureAllowedInCurrentMode("cheats");
        Cheats.ApplyToNative(Emulator.NativeContext, allowed);
    }

    public void NotifySkinOrOverlayChanged()
    {
        SpectrumSettingsStore.Save(Settings);
        if (IsEmulationActive)
        {
            Emulator.ApplySettings(Settings, RetroAchievements.IsHardcoreMode);
        }
        SkinOrOverlayChanged?.Invoke();
        StateChanged?.Invoke();
    }

    public void RequestUiScaleRefresh() => UiScaleChanged?.Invoke();
    public void NotifyUiScaleChanged() => UiScaleChanged?.Invoke();
    public void RequestToggleFullscreen() => FullscreenToggled?.Invoke();
    public void SetFullscreen(bool fs) { IsFullscreen = fs; FullscreenChanged?.Invoke(fs); }
    public void RequestUpdateCheck(bool manual = true) => UpdateCheckRequested?.Invoke(manual);
    public void OpenCatalogUpdates() { SetNavSection(NavSectionKind.Catalog); CatalogUpdatesRequested?.Invoke(); }
    public void RequestCatalogUpdates() { SetNavSection(NavSectionKind.Catalog); CatalogUpdatesRequested?.Invoke(); }
    public void RequestRomModal(SpectrumRomRecord rom, int tabIndex = 0) => RomModalRequested?.Invoke(rom, tabIndex);
    public void RequestCoverViewer(SpectrumRomRecord rom) => CoverViewerRequested?.Invoke(rom);

    public SgwGameUpdateInfo? GetUpdateForRom(SpectrumRomRecord? rom)
    {
        if (rom == null || rom.IsCloudSgw || string.IsNullOrWhiteSpace(rom.FilePath)) return null;
        return AvailableRomUpdates.TryGetValue(rom.FilePath, out var info) ? info : null;
    }

    public void RecomputeLibraryUpdates()
    {
        if (CatalogGames.Count == 0)
        {
            AvailableRomUpdates = new Dictionary<string, SgwGameUpdateInfo>(StringComparer.OrdinalIgnoreCase);
            RomUpdatesChanged?.Invoke();
            return;
        }
        AvailableRomUpdates = CatalogService.FindUpdatesForLibrary(Library.AllRoms, CatalogGames);
        RomUpdatesChanged?.Invoke();
    }

    public async Task RefreshCatalogAndUpdatesAsync(bool forceRefresh = false, CancellationToken ct = default)
    {
        var games = await CatalogService.GetCatalogAsync(forceRefresh, ct).ConfigureAwait(false);
        CatalogGames = games;
        AvailableRomUpdates = CatalogService.FindUpdatesForLibrary(Library.AllRoms, games);
        await Avalonia.Threading.Dispatcher.UIThread.InvokeAsync(() =>
        {
            RomUpdatesChanged?.Invoke();
            if (Settings.SgwDirectPlayEnabled) FilterChanged?.Invoke();
            StateChanged?.Invoke();
        });
    }

    public async Task<SgwDownloadResult> DownloadCatalogGameAsync(
        SgwCatalogGame game,
        SpectrumRomRecord? replacingRom = null,
        IProgress<SgwDownloadProgress>? progress = null,
        CancellationToken ct = default)
    {
        if (replacingRom != null && IsEmulationActive &&
            string.Equals(Emulator.ActiveRomKey, replacingRom.FileName, StringComparison.OrdinalIgnoreCase))
        {
            await Avalonia.Threading.Dispatcher.UIThread.InvokeAsync(StopEmulation);
        }

        bool wasSelected = replacingRom != null && SelectedRom != null &&
                           string.Equals(SelectedRom.FilePath, replacingRom.FilePath, StringComparison.OrdinalIgnoreCase);

        var res = await CatalogService.DownloadOrUpdateRomAsync(game, Settings, Library, replacingRom, progress, ct).ConfigureAwait(false);
        if (res.Success)
        {
            AvailableRomUpdates = CatalogGames.Count > 0
                ? CatalogService.FindUpdatesForLibrary(Library.AllRoms, CatalogGames)
                : new Dictionary<string, SgwGameUpdateInfo>(StringComparer.OrdinalIgnoreCase);

            await Avalonia.Threading.Dispatcher.UIThread.InvokeAsync(() =>
            {
                if (wasSelected && res.NewRecord != null) SelectRom(res.NewRecord);
                RomUpdatesChanged?.Invoke();
                StateChanged?.Invoke();
                NotifyStatus(SpectrumLoc.Format("CatalogDoneMsgFmt", res.NewRecord?.GetDisplayTitle() ?? game.Title));
            });
        }
        return res;
    }

    public static Color GetSystemBadgeColor(StormSpectrumSystem system)
        => Color.Parse(SpectrumSystems.Get(system).DefaultPaletteHex);
}
