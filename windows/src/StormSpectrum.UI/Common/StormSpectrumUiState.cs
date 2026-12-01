// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using Avalonia.Media;
using StormSpectrum.Core.Configuration;
using StormSpectrum.Core.Engine;
using StormSpectrum.Core.Library;
using StormSpectrum.Core.Localization;
using StormSpectrum.Core.Models;
using StormSpectrum.Core.Native;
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
    public SpectrumPlatformFilter ActiveFilter { get; private set; } = SpectrumPlatformFilter.All;
    public string? ActiveModFilter { get; private set; }
    public SpectrumSortMode ActiveSort { get; private set; } = SpectrumSortMode.Title;
    public SpectrumViewMode ActiveViewMode { get; private set; } = SpectrumViewMode.BentoCards;
    public string SearchQuery { get; private set; } = string.Empty;

    private readonly object _metricsLock = new();
    private SpectrumFrameMetrics _lastMetrics;

    public SpectrumRomRecord? SelectedRom { get; private set; }
    public bool IsEmulationActive { get; private set; }
    public bool IsPaused { get; private set; }
    public bool IsHiddenToTray { get; private set; }
    public bool IsFullscreen { get; private set; }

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
    public event Action? SkinOrOverlayChanged;
    public event Action? UiScaleChanged;
    public event Action? FullscreenToggled;
    public event Action<bool>? FullscreenChanged;
    public event Action<bool>? UpdateCheckRequested;
    public event Action<bool>? HiddenToTrayChanged;
    public event Action? SettingsSaved;
    public event Action<string>? StatusNotification;
    public event Action? RomUpdatesChanged;
    public event Action<int>? SettingsTabRequested;
    public event Action? CatalogUpdatesRequested;

    private StormSpectrumUiState()
    {
        Settings = SpectrumSettingsStore.Load();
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
            void NotifyOnUi()
            {
                if (SelectedRom == null && Library.AllRoms.Count > 0)
                {
                    SelectRom(Library.AllRoms[0]);
                }
                StateChanged?.Invoke();
            }
            if (Avalonia.Threading.Dispatcher.UIThread.CheckAccess()) NotifyOnUi();
            else Avalonia.Threading.Dispatcher.UIThread.Post(NotifyOnUi);
        };

        Emulator.FrameCompleted += metrics => LastMetrics = metrics;
        Emulator.StatusMessage += NotifyStatus;
    }

    public void SyncServicesFromSettings()
    {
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

    public void SaveSettings(bool notify = false)
    {
        SpectrumSettingsStore.Save(Settings);
        SyncServicesFromSettings();
        if (IsEmulationActive)
        {
            Emulator.ApplySettings(Settings, RetroAchievements.IsHardcoreMode);
        }
        SettingsSaved?.Invoke();
        SkinOrOverlayChanged?.Invoke();
        if (notify) NotifyStatus(SpectrumLoc.T("SettingsSavedMsg"));
    }

    public void NotifyStatus(string message) => StatusNotification?.Invoke(message ?? string.Empty);

    public void SelectRom(SpectrumRomRecord? rom)
    {
        SelectedRom = rom;
        if (Avalonia.Threading.Dispatcher.UIThread.CheckAccess()) RomSelected?.Invoke(rom);
        else Avalonia.Threading.Dispatcher.UIThread.Post(() => RomSelected?.Invoke(rom));
    }

    public void RequestSettingsTab(int tabIndex)
    {
        if (Avalonia.Threading.Dispatcher.UIThread.CheckAccess()) SettingsTabRequested?.Invoke(tabIndex);
        else Avalonia.Threading.Dispatcher.UIThread.Post(() => SettingsTabRequested?.Invoke(tabIndex));
    }

    public void SetNavSection(NavSectionKind section)
    {
        ActiveNavSection = section;
        if (section == NavSectionKind.Favorites)
        {
            ActiveFilter = SpectrumPlatformFilter.Favorites;
            FilterChanged?.Invoke();
        }
        else if (section == NavSectionKind.Library && ActiveFilter == SpectrumPlatformFilter.Favorites)
        {
            ActiveFilter = SpectrumPlatformFilter.All;
            FilterChanged?.Invoke();
        }
        NavSectionChanged?.Invoke(section);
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
    }

    public void ToggleFavorite(SpectrumRomRecord rom)
    {
        Library.ToggleFavorite(rom, Settings);
        SpectrumSettingsStore.Save(Settings);
        StateChanged?.Invoke();
    }

    public IReadOnlyList<SpectrumRomRecord> GetFilteredRoms()
        => Library.QueryRoms(ActiveFilter, ActiveSort, SearchQuery, ActiveModFilter);

    public bool StartEmulation(SpectrumRomRecord? rom = null)
    {
        var target = rom ?? SelectedRom;
        if (target == null) return false;
        SelectRom(target);

        if (!Emulator.LoadAndStartMedia(target, Settings, Cheats, RetroAchievements))
        {
            NotifyStatus($"Failed to load {target.FileName}");
            return false;
        }

        Library.RecordLaunch(target, Settings);
        SpectrumSettingsStore.Save(Settings);
        IsEmulationActive = true;
        IsPaused = false;
        EmulationStarted?.Invoke(target);
        StateChanged?.Invoke();
        return true;
    }

    public bool BootMachineBasic(StormSpectrumSystem system, StormSpectrumModel submodel = StormSpectrumModel.Auto)
    {
        if (!Emulator.StartSystemWithoutMedia(system, submodel, Settings))
        {
            NotifyStatus($"Failed to boot {SpectrumSystems.GetDisplayName(system)}");
            return false;
        }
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

    public void NotifySkinOrOverlayChanged()
    {
        SpectrumSettingsStore.Save(Settings);
        SkinOrOverlayChanged?.Invoke();
    }

    public void RequestUiScaleRefresh() => UiScaleChanged?.Invoke();
    public void RequestToggleFullscreen() => FullscreenToggled?.Invoke();
    public void SetFullscreen(bool fs) { IsFullscreen = fs; FullscreenChanged?.Invoke(fs); }
    public void RequestUpdateCheck(bool manual) => UpdateCheckRequested?.Invoke(manual);
    public void SetHiddenToTray(bool hidden) { IsHiddenToTray = hidden; HiddenToTrayChanged?.Invoke(hidden); }
    public void OpenCatalogUpdates() { SetNavSection(NavSectionKind.Catalog); CatalogUpdatesRequested?.Invoke(); }

    public async Task RefreshCatalogAndUpdatesAsync(bool forceRefresh = false, CancellationToken ct = default)
    {
        var games = await CatalogService.GetCatalogAsync(forceRefresh, ct).ConfigureAwait(false);
        CatalogGames = games;
        AvailableRomUpdates = CatalogService.MatchLocalGamesForUpdates(Library.AllRoms, games);
        RomUpdatesChanged?.Invoke();
    }

    public static Color GetSystemBadgeColor(StormSpectrumSystem system)
        => Color.Parse(SpectrumSystems.Get(system).DefaultPaletteHex);
}
