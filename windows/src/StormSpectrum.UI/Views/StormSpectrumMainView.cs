// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using System.Reflection;
using Avalonia;
using Avalonia.Controls;
using Avalonia.Input;
using Avalonia.Layout;
using Avalonia.Media;
using Avalonia.Platform.Storage;
using Avalonia.Threading;
using Storm.AuroraFluid.Kit.Controls;
using Storm.AuroraFluid.Kit.Services;
using StormSpectrum.Core.Localization;
using StormSpectrum.Core.Native;
using StormSpectrum.UI.Common;
using StormSpectrum.UI.Views.Bento;
using StormSpectrum.UI.Views.Emulation;
using StormSpectrum.UI.Views.Inspector;
using StormSpectrum.UI.Views.Modals;
using StormSpectrum.UI.Views.Navigation;
using StormSpectrum.UI.Views.Sections;
using StormSpectrum.UI.Views.Settings;
using StormSpectrum.UI.Views.StatusBar;
using StormSpectrum.UI.Views.TitleBar;

namespace StormSpectrum.UI.Views;

public class StormSpectrumMainView : Grid
{
    private readonly Window? _hostWindow;
    private readonly CustomTitleBar? _titleBar;
    private readonly Grid _bodyHeaderGrid;
    private readonly Grid _centerGrid;
    private readonly NavRailView _navRail;
    private readonly BentoWorkspaceView _bentoWorkspace;
    private readonly SgwStoreView _catalogView;
    private readonly SkinsGalleryView _skinsView;
    private readonly AchievementsView _achievementsView;
    private readonly SettingsView _settingsView;
    private readonly RomInspectorPane _inspectorPane;
    private readonly SingleScreenSessionView _emulationView;
    private readonly StormStatusBar _statusBar;
    private readonly DropImportOverlay _dropOverlay;
    private readonly AuroraModalHost _modalHost;
    private StormUpdateModal? _activeUpdateModal;

    public StormSpectrumMainView(Window? hostWindow = null, bool includeTitleBar = true)
    {
        _hostWindow = hostWindow;
        ClipToBounds = true;
        Focusable = true;

        int rowOffset = includeTitleBar ? 1 : 0;
        int totalRows = includeTitleBar ? 4 : 3;
        RowDefinitions = includeTitleBar
            ? new RowDefinitions("Auto,Auto,*,Auto")
            : new RowDefinitions("Auto,*,Auto");

        if (includeTitleBar)
        {
            _titleBar = new CustomTitleBar(_hostWindow);
            Children.Add(_titleBar);
        }

        _bodyHeaderGrid = BuildHeader();
        Children.Add(_bodyHeaderGrid);
        Grid.SetRow(_bodyHeaderGrid, rowOffset);

        var workspaceGrid = new Grid { ColumnDefinitions = new ColumnDefinitions("Auto,*,Auto") };
        _navRail = new NavRailView();
        workspaceGrid.Children.Add(_navRail);

        _centerGrid = new Grid();
        _bentoWorkspace = new BentoWorkspaceView();
        _catalogView = new SgwStoreView { IsVisible = false };
        _skinsView = new SkinsGalleryView { IsVisible = false };
        _achievementsView = new AchievementsView { IsVisible = false };
        _settingsView = new SettingsView { IsVisible = false };
        _emulationView = new SingleScreenSessionView { IsVisible = false };

        _centerGrid.Children.Add(_bentoWorkspace);
        _centerGrid.Children.Add(_catalogView);
        _centerGrid.Children.Add(_skinsView);
        _centerGrid.Children.Add(_achievementsView);
        _centerGrid.Children.Add(_settingsView);
        _centerGrid.Children.Add(_emulationView);
        workspaceGrid.Children.Add(_centerGrid);
        Grid.SetColumn(_centerGrid, 1);

        _inspectorPane = new RomInspectorPane();
        workspaceGrid.Children.Add(_inspectorPane);
        Grid.SetColumn(_inspectorPane, 2);

        Children.Add(workspaceGrid);
        Grid.SetRow(workspaceGrid, rowOffset + 1);

        _statusBar = new StormStatusBar();
        Children.Add(_statusBar);
        Grid.SetRow(_statusBar, rowOffset + 2);

        _dropOverlay = new DropImportOverlay { IsVisible = false };
        Children.Add(_dropOverlay);
        Grid.SetRowSpan(_dropOverlay, totalRows);

        _modalHost = new AuroraModalHost();
        Children.Add(_modalHost);
        Grid.SetRowSpan(_modalHost, totalRows);

        DragDrop.SetAllowDrop(this, true);
        AddHandler(DragDrop.DragEnterEvent, (_, _) => _dropOverlay.IsVisible = true);
        AddHandler(DragDrop.DragLeaveEvent, (_, _) => _dropOverlay.IsVisible = false);
        AddHandler(DragDrop.DropEvent, OnDrop);

        var state = StormSpectrumUiState.Instance;
        state.NavSectionChanged += OnNavSectionChanged;
        state.SettingsTabRequested += tabIdx => { state.SetNavSection(NavSectionKind.Settings); _settingsView.OpenTab(tabIdx); };
        state.CatalogUpdatesRequested += () => _catalogView.OpenUpdatesTab();
        state.EmulationStarted += _ => SwitchToEmulation(true);
        state.EmulationStopped += () => SwitchToEmulation(false);
        state.FullscreenChanged += fs =>
        {
            _bodyHeaderGrid.IsVisible = !fs;
            _navRail.IsVisible = !fs && !state.IsEmulationActive;
            _statusBar.IsVisible = !fs;
        };
        state.UpdateCheckRequested += manual => _ = CheckAndShowUpdateModalAsync(manual);

        StormThemeBrushes.BindTheme(this, () => _bodyHeaderGrid.Background = StormThemeBrushes.ChromeSurface);

        _ = ScanLibraryAsync();
        if (state.Settings.AutoCheckUpdates)
        {
            DispatcherTimer.RunOnce(() => _ = CheckAndShowUpdateModalAsync(manual: false), TimeSpan.FromMilliseconds(1500));
        }
    }

    private Grid BuildHeader()
    {
        var root = new Grid { RowDefinitions = new RowDefinitions("Auto,Auto"), Margin = new Thickness(0, 0, 0, 4) };
        var menuStrip = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 4, Margin = new Thickness(14, 2, 14, 2) };
        menuStrip.Children.Add(CreateMenuButton(SpectrumLoc.T("MenuFile"), ShowFileMenu));
        menuStrip.Children.Add(CreateMenuButton(SpectrumLoc.T("MenuEmulation"), ShowEmulationMenu));
        menuStrip.Children.Add(CreateMenuButton(SpectrumLoc.T("MenuSkins"), _ => StormSpectrumUiState.Instance.SetNavSection(NavSectionKind.SkinsAndOverlays)));
        menuStrip.Children.Add(CreateMenuButton(SpectrumLoc.T("MenuSettings"), _ => StormSpectrumUiState.Instance.SetNavSection(NavSectionKind.Settings)));
        menuStrip.Children.Add(CreateMenuButton(SpectrumLoc.T("MenuHelp"), ShowHelpMenu));
        root.Children.Add(menuStrip);

        var headerBar = new Grid { Margin = new Thickness(16, 6, 16, 6), ColumnDefinitions = new ColumnDefinitions("Auto,*,Auto") };
        var brand = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 6, VerticalAlignment = VerticalAlignment.Center };
        brand.Children.Add(new TextBlock { Text = "STORM", FontSize = 18, FontWeight = FontWeight.Black, Foreground = StormThemeBrushes.Accent, VerticalAlignment = VerticalAlignment.Center });
        brand.Children.Add(new TextBlock { Text = "SPECTRUM", FontSize = 18, FontWeight = FontWeight.Black, Foreground = StormThemeBrushes.PrimaryText, VerticalAlignment = VerticalAlignment.Center });
        brand.Children.Add(new TextBlock { Text = "- " + SpectrumLoc.T("AppSubtitle"), FontSize = 11.5, Foreground = StormThemeBrushes.SecondaryText, VerticalAlignment = VerticalAlignment.Center });
        headerBar.Children.Add(brand);

        var search = new AuroraSearchBox { PlaceholderText = SpectrumLoc.T("SearchLibraryPlaceholder"), HotkeyHint = "Ctrl+K", Width = 280, VerticalAlignment = VerticalAlignment.Center };
        search.TextChanged += (_, _) => StormSpectrumUiState.Instance.SetSearchQuery(search.Text ?? string.Empty);
        headerBar.Children.Add(search);
        Grid.SetColumn(search, 2);

        root.Children.Add(headerBar);
        Grid.SetRow(headerBar, 1);
        return root;
    }

    private void OnNavSectionChanged(NavSectionKind section)
    {
        if (StormSpectrumUiState.Instance.IsEmulationActive) return;
        _bentoWorkspace.IsVisible = section is NavSectionKind.Library or NavSectionKind.Favorites or NavSectionKind.Recent;
        _catalogView.IsVisible = section == NavSectionKind.Catalog;
        _skinsView.IsVisible = section == NavSectionKind.SkinsAndOverlays;
        _achievementsView.IsVisible = section == NavSectionKind.Achievements;
        _settingsView.IsVisible = section == NavSectionKind.Settings;
        _inspectorPane.IsVisible = _bentoWorkspace.IsVisible;
    }

    private void SwitchToEmulation(bool active)
    {
        _emulationView.IsVisible = active;
        _navRail.IsVisible = !active;
        _inspectorPane.IsVisible = !active && _bentoWorkspace.IsVisible;
        if (active)
        {
            _bentoWorkspace.IsVisible = false;
            _catalogView.IsVisible = false;
            _skinsView.IsVisible = false;
            _achievementsView.IsVisible = false;
            _settingsView.IsVisible = false;
        }
        else
        {
            OnNavSectionChanged(StormSpectrumUiState.Instance.ActiveNavSection);
        }
    }

    public bool TryDismissOpenModal()
    {
        if (_activeUpdateModal != null && _modalHost.IsVisible)
        {
            _activeUpdateModal.RequestSafeClose();
            return true;
        }
        return _emulationView.HandleTunnelKeyDown(new KeyEventArgs { Key = Key.Escape });
    }

    private async Task ScanLibraryAsync()
    {
        try
        {
            await StormSpectrumUiState.Instance.Library.ScanDirectoriesAsync(StormSpectrumUiState.Instance.Settings.RomDirectories);
            if (StormSpectrumUiState.Instance.Settings.AutoCheckGameUpdates)
                await StormSpectrumUiState.Instance.RefreshCatalogAndUpdatesAsync(forceRefresh: false);
        }
        catch { }
    }

    private async Task CheckAndShowUpdateModalAsync(bool manual)
    {
        if (manual) ShowUpdateModal(StormUpdateModal.UpdateModalMode.Checking, null);
        var updater = new AuroraDualMirrorUpdater();
        var ver = Assembly.GetEntryAssembly()?.GetName().Version ?? new Version(1, 0, 0);
        var res = await updater.CheckStormSpectrumUpdateAsync(ver, StormSpectrumUiState.Instance.Settings.DefaultUpdateSource);
        Dispatcher.UIThread.Post(() =>
        {
            if (res.IsUpdateAvailable) ShowUpdateModal(StormUpdateModal.UpdateModalMode.UpdateAvailable, res);
            else if (manual) ShowUpdateModal(res.CheckSucceeded ? StormUpdateModal.UpdateModalMode.UpToDate : StormUpdateModal.UpdateModalMode.Error, res);
        });
    }

    private void ShowUpdateModal(StormUpdateModal.UpdateModalMode mode, AuroraUpdateCheckResult? res)
    {
        if (_activeUpdateModal == null)
        {
            _activeUpdateModal = new StormUpdateModal(mode, res, () => _ = CheckAndShowUpdateModalAsync(true));
            _activeUpdateModal.CloseRequested += () => { _modalHost.Dismiss(); _activeUpdateModal = null; };
            _modalHost.Show(_activeUpdateModal);
        }
        else
        {
            _activeUpdateModal.UpdateState(mode, res);
        }
    }

    private void ShowFileMenu(Button anchor)
    {
        var flyout = new MenuFlyout();
        var openItem = new MenuItem { Header = SpectrumLoc.T("MenuOpenRom") };
        openItem.Click += async (_, _) => await OpenMediaPickerAsync();
        flyout.Items.Add(openItem);

        var bootItem = new MenuItem { Header = SpectrumLoc.T("MenuBootBasic") };
        bootItem.Click += (_, _) =>
        {
            var s = StormSpectrumUiState.Instance.Settings;
            StormSpectrumUiState.Instance.BootMachineBasic(s.ActiveSystem, s.ActiveSubmodel);
        };
        flyout.Items.Add(bootItem);

        var rescanItem = new MenuItem { Header = SpectrumLoc.T("MenuRescanLibrary") };
        rescanItem.Click += (_, _) => _ = StormSpectrumUiState.Instance.Library.ScanDirectoriesAsync(StormSpectrumUiState.Instance.Settings.RomDirectories);
        flyout.Items.Add(rescanItem);

        flyout.ShowAt(anchor);
    }

    private void ShowEmulationMenu(Button anchor)
    {
        var flyout = new MenuFlyout();
        var pauseItem = new MenuItem { Header = SpectrumLoc.T("MenuPause") };
        pauseItem.Click += (_, _) => StormSpectrumUiState.Instance.TogglePause();
        flyout.Items.Add(pauseItem);
        var resetItem = new MenuItem { Header = SpectrumLoc.T("MenuReset") };
        resetItem.Click += (_, _) => StormSpectrumUiState.Instance.Emulator.Reset();
        flyout.Items.Add(resetItem);
        flyout.ShowAt(anchor);
    }

    private void ShowHelpMenu(Button anchor)
    {
        var flyout = new MenuFlyout();
        var updItem = new MenuItem { Header = SpectrumLoc.T("MenuCheckUpdates") };
        updItem.Click += (_, _) => StormSpectrumUiState.Instance.RequestUpdateCheck(manual: true);
        flyout.Items.Add(updItem);
        flyout.ShowAt(anchor);
    }

    private async Task OpenMediaPickerAsync()
    {
        var top = TopLevel.GetTopLevel(this);
        if (top?.StorageProvider == null) return;
        var files = await top.StorageProvider.OpenFilePickerAsync(new FilePickerOpenOptions
        {
            Title = "Open Spectrum / Sinclair Media",
            AllowMultiple = false,
            FileTypeFilter = [new FilePickerFileType("Spectrum Media") { Patterns = ["*.tap", "*.tzx", "*.z80", "*.sna", "*.szx", "*.nex", "*.trd", "*.scl", "*.dsk", "*.o", "*.p", "*.mdv", "*.mgt", "*.ace", "*.zip"] }]
        });
        if (files.Count > 0)
        {
            string? path = files[0].TryGetLocalPath();
            if (!string.IsNullOrWhiteSpace(path))
            {
                var rec = StormSpectrumUiState.Instance.Library.AddOrUpdateMedia(path);
                if (rec != null) StormSpectrumUiState.Instance.StartEmulation(rec);
            }
        }
    }

    private void OnDrop(object? sender, DragEventArgs e)
    {
        _dropOverlay.IsVisible = false;
        var files = e.DataTransfer.TryGetFiles();
        if (files == null) return;
        foreach (var f in files)
        {
            string? path = f.TryGetLocalPath();
            if (!string.IsNullOrWhiteSpace(path))
            {
                var rec = StormSpectrumUiState.Instance.Library.AddOrUpdateMedia(path);
                if (rec != null)
                {
                    StormSpectrumUiState.Instance.StartEmulation(rec);
                    break;
                }
            }
        }
    }

    private static Button CreateMenuButton(string text, Action<Button> onClick)
    {
        var btn = new Button
        {
            Content = text,
            FontSize = 11.5,
            Background = Brushes.Transparent,
            BorderThickness = new Thickness(0),
            Padding = new Thickness(8, 4),
            Foreground = StormThemeBrushes.PrimaryText
        };
        btn.Click += (_, _) => onClick(btn);
        return btn;
    }
}
