// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using Avalonia;
using Avalonia.Controls;
using Avalonia.Input;
using Avalonia.Layout;
using Avalonia.Media;
using Avalonia.Platform.Storage;
using Avalonia.Threading;
using Storm.AuroraFluid.Kit.Controls;
using Storm.AuroraFluid.Kit.Icons;
using Storm.AuroraFluid.Kit.Platform;
using Storm.AuroraFluid.Kit.Services;
using Storm.AuroraFluid.Kit.Themes;
using StormSpectrum.Core.Library;
using StormSpectrum.Core.Localization;
using StormSpectrum.Core.Models;
using StormSpectrum.Core.Native;
using StormSpectrum.Core.Subsystems;
using StormSpectrum.Core.Systems;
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
using StormSpectrum.UI.Windows;

namespace StormSpectrum.UI.Views;

public class StormSpectrumMainView : Grid
{
    private readonly Window? _hostWindow;
    private readonly CustomTitleBar? _titleBar;
    private readonly Grid _bodyHeaderGrid;
    private readonly Grid _centerGrid;
    private readonly NavRailView _navRail;
    private readonly NavDockView _navDock;
    private readonly BentoWorkspaceView _bentoWorkspace;
    private readonly SgwStoreView _catalogView;
    private readonly SkinsGalleryView _skinsView;
    private readonly AchievementsView _achievementsView;
    private readonly NetplayView _netplayView;
    private readonly PlayerStatsView _statsView;
    private SettingsWindow? _settingsWindow;
    private readonly RomInspectorPane _inspectorPane;
    private readonly SingleScreenSessionView _emulationView;
    private readonly StormStatusBar _statusBar;
    private readonly DropImportOverlay _dropOverlay;
    private readonly AuroraModalHost _modalHost;

    private AuroraSearchBox? _searchBox;
    private Button? _fileMenuBtn;
    private Button? _emuMenuBtn;
    private Button? _toolsMenuBtn;
    private Button? _skinsMenuBtn;
    private Button? _configMenuBtn;
    private Button? _helpMenuBtn;
    private TextBlock? _stormTitleText;
    private TextBlock? _spectrumTitleText;
    private TextBlock? _subTitleText;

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

        var tvBgLayer = new StormTvCalibrationControl { IsVisible = false };
        tvBgLayer.ApplyState(StormSpectrumUiState.Instance.Settings.TvCalibrationMode, StormSpectrumUiState.Instance.Settings.TvCalibrationAsBackground, StormThemeBrushes.IsDark);
        Children.Add(tvBgLayer);
        Grid.SetRowSpan(tvBgLayer, totalRows);
        void RefreshTvBg() => Dispatcher.UIThread.Post(() => tvBgLayer.ApplyState(StormSpectrumUiState.Instance.Settings.TvCalibrationMode, StormSpectrumUiState.Instance.Settings.TvCalibrationAsBackground, StormThemeBrushes.IsDark));
        StormSpectrumUiState.Instance.SettingsSaved += RefreshTvBg;
        StormThemeBrushes.BindTheme(this, RefreshTvBg);

        if (includeTitleBar)
        {
            _titleBar = new CustomTitleBar(_hostWindow);
            Children.Add(_titleBar);
            Grid.SetRow(_titleBar, 0);
        }

        _bodyHeaderGrid = BuildTopCommandAndHeader();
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
        _netplayView = new NetplayView { IsVisible = false };
        _statsView = new PlayerStatsView { IsVisible = false };
        _emulationView = new SingleScreenSessionView { IsVisible = false };

        _centerGrid.Children.Add(_bentoWorkspace);
        _centerGrid.Children.Add(_catalogView);
        _centerGrid.Children.Add(_skinsView);
        _centerGrid.Children.Add(_achievementsView);
        _centerGrid.Children.Add(_netplayView);
        _centerGrid.Children.Add(_statsView);
        _centerGrid.Children.Add(_emulationView);
        workspaceGrid.Children.Add(_centerGrid);
        Grid.SetColumn(_centerGrid, 1);

        _inspectorPane = new RomInspectorPane((rom, tab) => ShowRomModal(rom, tab));
        workspaceGrid.Children.Add(_inspectorPane);
        Grid.SetColumn(_inspectorPane, 2);

        Children.Add(workspaceGrid);
        Grid.SetRow(workspaceGrid, rowOffset + 1);

        _navDock = new NavDockView { IsVisible = false };
        Children.Add(_navDock);
        Grid.SetRow(_navDock, rowOffset + 1);

        _statusBar = new StormStatusBar();
        Children.Add(_statusBar);
        Grid.SetRow(_statusBar, rowOffset + 2);

        _dropOverlay = new DropImportOverlay { IsVisible = false };
        Children.Add(_dropOverlay);
        Grid.SetRowSpan(_dropOverlay, totalRows);

        _modalHost = new AuroraModalHost();
        _modalHost.Closed += (_, _) =>
        {
            if (_emulationView.IsVisible && StormSpectrumUiState.Instance.IsEmulationActive)
            {
                _emulationView.Focus();
            }
        };
        Children.Add(_modalHost);
        Grid.SetRowSpan(_modalHost, totalRows);

        DragDrop.SetAllowDrop(this, true);
        AddHandler(DragDrop.DragEnterEvent, (_, _) => _dropOverlay.IsVisible = true);
        AddHandler(DragDrop.DragLeaveEvent, (_, _) => _dropOverlay.IsVisible = false);
        AddHandler(DragDrop.DropEvent, OnDrop);

        KeyDown += OnRootKeyDown;
        StormSpectrumUiState.Instance.NavSectionChanged += OnNavSectionChanged;
        StormSpectrumUiState.Instance.OpenSettingsWindowRequested += () => OpenSettingsWindow(null);
        StormSpectrumUiState.Instance.SettingsTabRequested += tabIdx => OpenSettingsWindow(tabIdx);
        StormSpectrumUiState.Instance.CatalogUpdatesRequested += () => _catalogView.OpenUpdatesTab();
        StormSpectrumUiState.Instance.EmulationStarted += _ => SwitchToEmulation(true);
        StormSpectrumUiState.Instance.EmulationStopped += () => SwitchToEmulation(false);
        StormSpectrumUiState.Instance.FullscreenChanged += OnFullscreenChanged;
        StormSpectrumUiState.Instance.UpdateCheckRequested += manual => _ = CheckAndShowUpdateModalAsync(manual);
        StormSpectrumUiState.Instance.RestoreUpdateModalRequested += () =>
        {
            var res = StormSpectrumUiState.Instance.BackgroundUpdateResult;
            if (res == null) return;
            var modal = new StormUpdateModal(StormUpdateModal.UpdateModalMode.UpdateAvailable, res, onRetry: () => _ = CheckAndShowUpdateModalAsync(true));
            modal.CloseRequested += () => _modalHost.Dismiss();
            _modalHost.Show(modal);
        };
        StormSpectrumUiState.Instance.RomModalRequested += ShowRomModal;
        StormSpectrumUiState.Instance.CoverViewerRequested += ShowCoverViewer;
        StormSpectrumUiState.Instance.DeleteRomRequested += ShowDeleteConfirmModal;
        StormSpectrumUiState.Instance.CloudStreamLaunchRequested += rom => _ = ShowCloudStreamLaunchModalAsync(rom);
        SpectrumLoc.LanguageChanged += _ => Dispatcher.UIThread.Post(ApplyHeaderTextsAndTheme);
        StormThemeBrushes.BindTheme(this, ApplyHeaderTextsAndTheme);

        _ = ScanLibraryAndCheckGameUpdatesAsync();

        if (StormSpectrumUiState.Instance.Settings.AutoCheckUpdates)
        {
            DispatcherTimer.RunOnce(() => _ = CheckAndShowUpdateModalAsync(manual: false), TimeSpan.FromMilliseconds(1400));
        }
    }

    private async Task ScanLibraryAndCheckGameUpdatesAsync()
    {
        try
        {
            await StormSpectrumUiState.Instance.Library.ScanDirectoriesAsync(StormSpectrumUiState.Instance.Settings.RomDirectories);
            if (StormSpectrumUiState.Instance.Settings.AutoCheckGameUpdates ||
                StormSpectrumUiState.Instance.Settings.SgwDirectPlayEnabled)
            {
                await StormSpectrumUiState.Instance.RefreshCatalogAndUpdatesAsync(forceRefresh: false);
            }
        }
        catch
        {
        }
    }

    private Grid BuildTopCommandAndHeader()
    {
        var root = new Grid
        {
            RowDefinitions = new RowDefinitions("Auto,Auto"),
            Margin = new Thickness(0, 0, 0, 4)
        };

        var menuStrip = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 4, Margin = new Thickness(14, 2, 14, 2) };
        _fileMenuBtn = CreateMenuButton(SpectrumLoc.T("MenuFile"), ShowFileMenu);
        _emuMenuBtn = CreateMenuButton(SpectrumLoc.T("MenuEmulation"), ShowEmulationMenu);
        _toolsMenuBtn = CreateMenuButton(SpectrumLoc.T("MenuTools"), ShowToolsMenu);
        _skinsMenuBtn = CreateMenuButton(SpectrumLoc.T("MenuSkins"), _ => StormSpectrumUiState.Instance.SetNavSection(NavSectionKind.SkinsAndOverlays));
        _configMenuBtn = CreateMenuButton(SpectrumLoc.T("MenuSettings"), _ => StormSpectrumUiState.Instance.SetNavSection(NavSectionKind.Settings));
        _helpMenuBtn = CreateMenuButton(SpectrumLoc.T("MenuHelp"), ShowHelpMenu);

        menuStrip.Children.Add(_fileMenuBtn);
        menuStrip.Children.Add(_emuMenuBtn);
        menuStrip.Children.Add(_toolsMenuBtn);
        menuStrip.Children.Add(_skinsMenuBtn);
        menuStrip.Children.Add(_configMenuBtn);
        menuStrip.Children.Add(_helpMenuBtn);
        root.Children.Add(menuStrip);

        var headerBar = new Grid
        {
            Margin = new Thickness(16, 6, 16, 6),
            ColumnDefinitions = new ColumnDefinitions("Auto,*,Auto")
        };
        var brandStack = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 8, VerticalAlignment = VerticalAlignment.Center };
        _stormTitleText = new TextBlock { Text = "STORM", FontSize = 18, FontWeight = FontWeight.Black, Foreground = StormThemeBrushes.Accent, VerticalAlignment = VerticalAlignment.Center };
        _spectrumTitleText = new TextBlock { Text = "SPECTRUM", FontSize = 18, FontWeight = FontWeight.Black, Foreground = StormThemeBrushes.PrimaryText, VerticalAlignment = VerticalAlignment.Center };
        _subTitleText = new TextBlock { Text = "- " + SpectrumLoc.T("AppSubtitle"), FontSize = 12, Foreground = StormThemeBrushes.SecondaryText, VerticalAlignment = VerticalAlignment.Center, Margin = new Thickness(4, 0, 0, 0) };
        brandStack.Children.Add(_stormTitleText);
        brandStack.Children.Add(_spectrumTitleText);
        brandStack.Children.Add(_subTitleText);
        headerBar.Children.Add(brandStack);

        _searchBox = new AuroraSearchBox
        {
            PlaceholderText = SpectrumLoc.T("SearchLibraryPlaceholder"),
            HotkeyHint = "Ctrl+K",
            MinWidth = 200,
            MaxWidth = 320,
            HorizontalAlignment = HorizontalAlignment.Right,
            VerticalAlignment = VerticalAlignment.Center
        };
        _searchBox.TextChanged += (_, _) => StormSpectrumUiState.Instance.SetSearchQuery(_searchBox.Text ?? string.Empty);
        headerBar.Children.Add(_searchBox);
        Grid.SetColumn(_searchBox, 2);

        headerBar.PropertyChanged += (_, ch) =>
        {
            if (ch.Property == BoundsProperty && headerBar.Bounds.Width > 0)
            {
                double hw = headerBar.Bounds.Width;
                _subTitleText.IsVisible = hw >= 880;
                if (_searchBox != null)
                {
                    _searchBox.Width = hw >= 980 ? 320 : Math.Max(200, hw * 0.34);
                }
            }
        };

        root.Children.Add(headerBar);
        Grid.SetRow(headerBar, 1);
        return root;
    }

    private void ApplyHeaderTextsAndTheme()
    {
        _bodyHeaderGrid.Background = StormThemeBrushes.ChromeSurface;
        if (_stormTitleText != null) _stormTitleText.Foreground = StormThemeBrushes.Accent;
        if (_spectrumTitleText != null) _spectrumTitleText.Foreground = StormThemeBrushes.PrimaryText;
        if (_subTitleText != null)
        {
            _subTitleText.Foreground = StormThemeBrushes.SecondaryText;
            _subTitleText.Text = "- " + SpectrumLoc.T("AppSubtitle");
        }
        if (_searchBox != null)
        {
            _searchBox.PlaceholderText = SpectrumLoc.T("SearchLibraryPlaceholder");
        }
        SetMenuText(_fileMenuBtn, SpectrumLoc.T("MenuFile"));
        SetMenuText(_emuMenuBtn, SpectrumLoc.T("MenuEmulation"));
        SetMenuText(_toolsMenuBtn, SpectrumLoc.T("MenuTools"));
        SetMenuText(_skinsMenuBtn, SpectrumLoc.T("MenuSkins"));
        SetMenuText(_configMenuBtn, SpectrumLoc.T("MenuSettings"));
        SetMenuText(_helpMenuBtn, SpectrumLoc.T("MenuHelp"));
    }

    private static void SetMenuText(Button? btn, string text)
    {
        if (btn == null) return;
        btn.Resources["ButtonBackgroundPointerOver"] = StormThemeBrushes.HoverSurface;
        btn.Resources["ButtonBackgroundPressed"] = StormThemeBrushes.RowSurface;
        if (btn.Content is TextBlock tb)
        {
            tb.Text = text;
            tb.Foreground = StormThemeBrushes.BodyText;
        }
    }

    private static Button CreateMenuButton(string text, Action<Button> onClick)
    {
        var btn = new Button
        {
            Padding = new Thickness(8, 4),
            Background = Brushes.Transparent,
            BorderThickness = new Thickness(0),
            CornerRadius = new CornerRadius(6),
            Cursor = new Cursor(StandardCursorType.Hand),
            Content = new TextBlock { Text = text, FontSize = 11.5, FontWeight = FontWeight.Medium, Foreground = StormThemeBrushes.BodyText }
        };
        btn.Resources["ButtonBackground"] = Brushes.Transparent;
        btn.Resources["ButtonBackgroundPointerOver"] = StormThemeBrushes.HoverSurface;
        btn.Resources["ButtonBackgroundPressed"] = StormThemeBrushes.RowSurface;
        btn.PointerEntered += (_, _) => btn.Background = StormThemeBrushes.HoverSurface;
        btn.PointerExited += (_, _) => btn.Background = Brushes.Transparent;
        btn.Click += (_, _) =>
        {
            AuroraTactileFeedbackService.Instance.PlayClick();
            onClick(btn);
        };
        return btn;
    }

    private static MenuItem CreateMenuItem(string header, Action action, bool enabled = true)
    {
        var item = new MenuItem { Header = header, IsEnabled = enabled };
        item.Click += (_, _) =>
        {
            AuroraTactileFeedbackService.Instance.PlayClick();
            action();
        };
        return item;
    }

    private void ShowFileMenu(Button anchor)
    {
        var flyout = new MenuFlyout();
        flyout.Items.Add(CreateMenuItem(SpectrumLoc.T("MenuOpenRom"), () => _ = PickAndOpenRomAsync()));
        flyout.Items.Add(CreateMenuItem(SpectrumLoc.T("MenuBootBasic"), () =>
            StormSpectrumUiState.Instance.BootMachineBasic(
                StormSpectrumUiState.Instance.Settings.ActiveSystem,
                StormSpectrumUiState.Instance.Settings.ActiveSubmodel)));
        flyout.Items.Add(CreateMenuItem(SpectrumLoc.T("MenuScanFolder"), () => _ = PickAndScanFolderAsync()));
        flyout.Items.Add(CreateMenuItem(SpectrumLoc.T("MenuRescanLibrary"), () => _ = StormSpectrumUiState.Instance.Library.ScanDirectoriesAsync(StormSpectrumUiState.Instance.Settings.RomDirectories)));
        flyout.Items.Add(new Separator());
        flyout.Items.Add(CreateMenuItem(SpectrumLoc.T("MenuExit"), () => AuroraTrayManager.Instance.RequestExit()));
        flyout.ShowAt(anchor, true);
    }

    private void ShowEmulationMenu(Button anchor)
    {
        bool active = StormSpectrumUiState.Instance.IsEmulationActive;
        bool paused = StormSpectrumUiState.Instance.IsPaused;
        var flyout = new MenuFlyout();
        flyout.Items.Add(CreateMenuItem(active ? (paused ? SpectrumLoc.T("MenuResume") : SpectrumLoc.T("MenuPause")) : SpectrumLoc.T("LaunchGame"), () =>
        {
            if (active) StormSpectrumUiState.Instance.TogglePause();
            else StormSpectrumUiState.Instance.StartEmulation();
        }));
        flyout.Items.Add(new Separator());
        flyout.Items.Add(CreateMenuItem(SpectrumLoc.T("MenuReset"), () => StormSpectrumUiState.Instance.Emulator.Reset(), active));
        flyout.Items.Add(CreateMenuItem(SpectrumLoc.T("MenuQuickSave"), () => StormSpectrumUiState.Instance.Emulator.SaveState(0), active));
        flyout.Items.Add(CreateMenuItem(SpectrumLoc.T("MenuQuickLoad"), () =>
        {
            if (StormSpectrumUiState.Instance.RetroAchievements.IsFeatureAllowedInCurrentMode("loadstate"))
            {
                StormSpectrumUiState.Instance.Emulator.LoadState(0);
            }
        }, active));
        flyout.ShowAt(anchor, true);
    }

    private void ShowToolsMenu(Button anchor)
    {
        var flyout = new MenuFlyout();
        flyout.Items.Add(CreateMenuItem(SpectrumLoc.T("NavAchievements"), () => StormSpectrumUiState.Instance.SetNavSection(NavSectionKind.Achievements)));
        flyout.Items.Add(CreateMenuItem(SpectrumLoc.T("NavCatalog"), () => StormSpectrumUiState.Instance.SetNavSection(NavSectionKind.Catalog)));
        flyout.Items.Add(CreateMenuItem(SpectrumLoc.T("MenuSkins"), () => StormSpectrumUiState.Instance.SetNavSection(NavSectionKind.SkinsAndOverlays)));
        flyout.Items.Add(new Separator());
        flyout.Items.Add(CreateMenuItem(SpectrumLoc.T("MenuCommandPalette"), ShowCommandPalette));
        flyout.ShowAt(anchor, true);
    }

    private void ShowHelpMenu(Button anchor)
    {
        var flyout = new MenuFlyout();
        flyout.Items.Add(CreateMenuItem(SpectrumLoc.T("MenuCheckUpdates"), () => StormSpectrumUiState.Instance.RequestUpdateCheck(true)));
        flyout.Items.Add(CreateMenuItem(SpectrumLoc.T("MenuAbout"), ShowAboutModal));
        flyout.ShowAt(anchor, true);
    }

    private void ShowAboutModal()
    {
        var card = new AuroraGlassCard { Width = 540, Padding = new Thickness(22), SpotlightEnabled = true };
        var sp = new StackPanel { Spacing = 10 };

        var headerRow = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 12, VerticalAlignment = VerticalAlignment.Center };
        headerRow.Children.Add(new Border
        {
            Width = 42,
            Height = 42,
            CornerRadius = new CornerRadius(11),
            Background = StormThemeBrushes.BadgeFill(StormThemeBrushes.AccentPrimaryColor),
            BorderBrush = StormThemeBrushes.BadgeBorder(StormThemeBrushes.AccentPrimaryColor),
            BorderThickness = new Thickness(1),
            Child = new AuroraVectorIcon { Kind = AuroraIconKind.LibraryGrid, Size = 22, HorizontalAlignment = HorizontalAlignment.Center, VerticalAlignment = VerticalAlignment.Center }
        });
        var titleCol = new StackPanel { Spacing = 2, VerticalAlignment = VerticalAlignment.Center };
        titleCol.Children.Add(new TextBlock { Text = $"STORM SPECTRUM {SpectrumLoc.AppVersion}", FontSize = 18, FontWeight = FontWeight.Black, Foreground = StormThemeBrushes.Accent });
        titleCol.Children.Add(new TextBlock { Text = SpectrumLoc.T("AppSubtitle"), FontSize = 12, Foreground = StormThemeBrushes.PrimaryText, TextWrapping = TextWrapping.Wrap });
        headerRow.Children.Add(titleCol);
        sp.Children.Add(headerRow);

        sp.Children.Add(new TextBlock { Text = SpectrumLoc.Format("MainCoresVersionFmt", NativeCore.GetVersionString()), FontSize = 11.5, Foreground = StormThemeBrushes.SecondaryText, TextWrapping = TextWrapping.Wrap });
        sp.Children.Add(new TextBlock { Text = $"{SpectrumLoc.T("StatusGpuDeviceLabel")}: {SkiaLcdViewportControl.ActiveRendererInfo}", FontSize = 11.5, Foreground = StormThemeBrushes.SecondaryText, TextWrapping = TextWrapping.Wrap });
        sp.Children.Add(new TextBlock { Text = SpectrumLoc.T("AboutOpenSourceDesc"), FontSize = 11.5, Foreground = StormThemeBrushes.BodyText, TextWrapping = TextWrapping.Wrap });

        sp.Children.Add(new TextBlock
        {
            Text = SpectrumLoc.T("AboutCreditsTitle"),
            FontSize = 13,
            FontWeight = FontWeight.Bold,
            Foreground = StormThemeBrushes.Accent,
            Margin = new Thickness(0, 4, 0, 0)
        });
        var creditsScroll = new ScrollViewer
        {
            MaxHeight = 160,
            Content = new TextBlock
            {
                Text = SpectrumLoc.T("AboutCreditsBody"),
                FontSize = 11,
                LineHeight = 16,
                Foreground = StormThemeBrushes.SecondaryText,
                TextWrapping = TextWrapping.Wrap
            }
        };
        sp.Children.Add(creditsScroll);

        var linkRow = new WrapPanel { Orientation = Orientation.Horizontal };
        void AddLink(string title, string url)
        {
            var lb = new AuroraVolumetricButton { Height = 28, Padding = new Thickness(10, 0), Margin = new Thickness(0, 0, 8, 4) };
            lb.Content = new TextBlock { Text = title, FontSize = 11, FontWeight = FontWeight.SemiBold, Foreground = StormThemeBrushes.Accent, VerticalAlignment = VerticalAlignment.Center };
            lb.Click += (_, _) => { try { System.Diagnostics.Process.Start(new System.Diagnostics.ProcessStartInfo(url) { UseShellExecute = true }); } catch { } };
            linkRow.Children.Add(lb);
        }
        AddLink(SpectrumLoc.T("PrivacyPolicyLink"), "https://github.com/ReiKatari/STORM_SPECTRUM/blob/main/PRIVACY_POLICY.md");
        AddLink(SpectrumLoc.T("ThirdPartyLicensesLink"), "https://github.com/ReiKatari/STORM_SPECTRUM/blob/main/THIRD_PARTY_LICENSES.md");
        sp.Children.Add(linkRow);

        var closeBtn = new AuroraVolumetricButton { IsHero = true, Height = 34, Width = 140, HorizontalAlignment = HorizontalAlignment.Right };
        closeBtn.Content = new TextBlock { Text = SpectrumLoc.T("ActionClose"), FontWeight = FontWeight.Bold, HorizontalAlignment = HorizontalAlignment.Center, VerticalAlignment = VerticalAlignment.Center };
        closeBtn.Click += (_, _) => _modalHost.Dismiss();
        sp.Children.Add(closeBtn);
        card.Content = sp;
        _modalHost.Show(card);
    }

    private void OpenSettingsWindow(int? tabIndex)
    {
        if (_settingsWindow == null)
        {
            var owner = _hostWindow ?? TopLevel.GetTopLevel(this) as Window;
            _settingsWindow = new SettingsWindow(tabIndex ?? 0);
            _settingsWindow.Closed += (_, _) => _settingsWindow = null;
            if (owner != null)
            {
                _settingsWindow.Show(owner);
            }
            else
            {
                _settingsWindow.Show();
            }
        }
        else
        {
            if (tabIndex.HasValue)
            {
                _settingsWindow.OpenTab(tabIndex.Value);
            }
            if (_settingsWindow.WindowState == WindowState.Minimized)
            {
                _settingsWindow.WindowState = WindowState.Normal;
            }
            _settingsWindow.Activate();
        }
    }

    private async Task PickAndOpenRomAsync()
    {
        var top = TopLevel.GetTopLevel(this);
        if (top?.StorageProvider == null) return;
        var patterns = SpectrumSystems.AllSupportedMediaExtensions.Select(ext => "*" + ext).ToList();
        var files = await top.StorageProvider.OpenFilePickerAsync(new FilePickerOpenOptions
        {
            Title = SpectrumLoc.T("MenuOpenRom"),
            AllowMultiple = false,
            FileTypeFilter =
            [
                new FilePickerFileType(SpectrumLoc.T("DialogRomFilterName")) { Patterns = patterns },
                FilePickerFileTypes.All
            ]
        });
        string? path = files.Count > 0 ? files[0].TryGetLocalPath() : null;
        if (!string.IsNullOrWhiteSpace(path) && File.Exists(path))
        {
            StormSpectrumUiState.Instance.StartRomFromPath(path);
        }
    }

    private async Task PickAndScanFolderAsync()
    {
        var top = TopLevel.GetTopLevel(this);
        if (top?.StorageProvider == null) return;
        var folders = await top.StorageProvider.OpenFolderPickerAsync(new FolderPickerOpenOptions { Title = SpectrumLoc.T("MenuScanFolder"), AllowMultiple = false });
        string? folder = folders.Count > 0 ? folders[0].TryGetLocalPath() : null;
        if (!string.IsNullOrWhiteSpace(folder) && Directory.Exists(folder))
        {
            if (!StormSpectrumUiState.Instance.Settings.RomDirectories.Contains(folder, StringComparer.OrdinalIgnoreCase))
            {
                StormSpectrumUiState.Instance.Settings.RomDirectories.Add(folder);
                StormSpectrumUiState.Instance.SaveSettings();
            }
            await StormSpectrumUiState.Instance.Library.ScanDirectoriesAsync(StormSpectrumUiState.Instance.Settings.RomDirectories);
        }
    }

    private async Task CheckAndShowUpdateModalAsync(bool manual)
    {
        StormUpdateModal? modal = null;
        if (manual)
        {
            modal = new StormUpdateModal(StormUpdateModal.UpdateModalMode.Checking, onRetry: () => _ = CheckAndShowUpdateModalAsync(true));
            modal.CloseRequested += () => _modalHost.Dismiss();
            _modalHost.Show(modal);
        }

        try
        {
            var curVer = AuroraDualMirrorUpdater.TryParseSemanticVersion(SpectrumLoc.AppVersion, out var parsed) ? parsed : new Version(1, 11, 0);
            var updater = new AuroraDualMirrorUpdater();
            var res = await updater.CheckStormSpectrumUpdateAsync(curVer, StormSpectrumUiState.Instance.Settings.DefaultUpdateSource);

            await Dispatcher.UIThread.InvokeAsync(() =>
            {
                if (res.IsUpdateAvailable)
                {
                    string cleanNew = res.LatestVersion.ToString().TrimStart('v', 'V');
                    if (!manual && string.Equals(StormSpectrumUiState.Instance.Settings.SkippedUpdateVersion, cleanNew, StringComparison.OrdinalIgnoreCase))
                    {
                        return;
                    }
                    if (modal == null)
                    {
                        modal = new StormUpdateModal(StormUpdateModal.UpdateModalMode.UpdateAvailable, res, onRetry: () => _ = CheckAndShowUpdateModalAsync(true));
                        modal.CloseRequested += () => _modalHost.Dismiss();
                        _modalHost.Show(modal);
                    }
                    else
                    {
                        modal.UpdateState(StormUpdateModal.UpdateModalMode.UpdateAvailable, res);
                    }
                }
                else if (manual && modal != null)
                {
                    modal.UpdateState(res.CheckSucceeded ? StormUpdateModal.UpdateModalMode.UpToDate : StormUpdateModal.UpdateModalMode.Error, res);
                }
            });
        }
        catch (Exception ex)
        {
            if (manual && modal != null)
            {
                var curVer = new Version(1, 11, 0);
                await Dispatcher.UIThread.InvokeAsync(() =>
                {
                    modal.UpdateState(StormUpdateModal.UpdateModalMode.Error, new AuroraUpdateCheckResult(false, curVer, curVer, string.Empty, string.Empty, null, "None", CheckSucceeded: false, ErrorMessage: ex.Message));
                });
            }
        }
    }

    private void ShowCommandPalette()
    {
        var palette = new CommandPaletteModal();
        palette.CloseRequested += () => _modalHost.Dismiss();
        _modalHost.Show(palette);
    }

    private void ShowRomModal(SpectrumRomRecord rom, int tabIdx)
    {
        var modal = new RomDetailsModal(rom, tabIdx);
        modal.CloseRequested += () => _modalHost.Dismiss();
        _modalHost.Show(modal);
    }

    private void ShowCoverViewer(SpectrumRomRecord rom)
    {
        var viewer = new CoverViewerModal(rom);
        viewer.CloseRequested += () => _modalHost.Dismiss();
        _modalHost.Show(viewer);
    }

    private void ShowDeleteConfirmModal(SpectrumRomRecord rom)
    {
        if (rom.IsCloudSgw) return;

        var card = new AuroraGlassCard
        {
            Width = 440,
            Padding = new Thickness(22),
            CornerRadius = new CornerRadius(14),
            HorizontalAlignment = HorizontalAlignment.Center,
            VerticalAlignment = VerticalAlignment.Center,
            SpotlightEnabled = true
        };

        var stack = new StackPanel { Spacing = 14 };
        var headerRow = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 10, VerticalAlignment = VerticalAlignment.Center };
        headerRow.Children.Add(new AuroraVectorIcon
        {
            Kind = AuroraIconKind.TrashClean,
            Size = 20,
            CustomColorOverride = new SolidColorBrush(Color.Parse("#EF4444")),
            VerticalAlignment = VerticalAlignment.Center
        });
        headerRow.Children.Add(new TextBlock
        {
            Text = SpectrumLoc.T("DeleteGameConfirmTitle"),
            FontSize = 15,
            FontWeight = FontWeight.Bold,
            Foreground = StormThemeBrushes.PrimaryText,
            VerticalAlignment = VerticalAlignment.Center
        });
        stack.Children.Add(headerRow);

        stack.Children.Add(new TextBlock
        {
            Text = SpectrumLoc.Format("DeleteGameConfirmMsgFmt", rom.GetDisplayTitle(), rom.FilePath),
            FontSize = 12,
            Foreground = StormThemeBrushes.BodyText,
            TextWrapping = TextWrapping.Wrap
        });

        var btnRow = new StackPanel
        {
            Orientation = Orientation.Horizontal,
            Spacing = 10,
            HorizontalAlignment = HorizontalAlignment.Right,
            Margin = new Thickness(0, 6, 0, 0)
        };

        var cancelBtn = new AuroraVolumetricButton
        {
            Height = 34,
            Padding = new Thickness(16, 0),
            Content = new TextBlock
            {
                Text = SpectrumLoc.T("ActionCancel"),
                FontSize = 12,
                FontWeight = FontWeight.SemiBold,
                Foreground = StormThemeBrushes.PrimaryText,
                VerticalAlignment = VerticalAlignment.Center
            }
        };
        cancelBtn.Click += (_, _) => _modalHost.Dismiss();
        btnRow.Children.Add(cancelBtn);

        var deleteBtn = new AuroraVolumetricButton
        {
            Height = 34,
            Padding = new Thickness(16, 0),
            Background = new SolidColorBrush(Color.Parse("#DC2626")),
            BorderBrush = new SolidColorBrush(Color.Parse("#EF4444")),
            Content = new TextBlock
            {
                Text = SpectrumLoc.T("ActionDelete"),
                FontSize = 12,
                FontWeight = FontWeight.Bold,
                Foreground = Brushes.White,
                VerticalAlignment = VerticalAlignment.Center
            }
        };
        deleteBtn.Click += (_, _) =>
        {
            _modalHost.Dismiss();
            StormSpectrumUiState.Instance.DeleteRomFromDisk(rom);
        };
        btnRow.Children.Add(deleteBtn);

        stack.Children.Add(btnRow);
        card.Content = stack;
        _modalHost.Show(card);
    }

    private async Task ShowCloudStreamLaunchModalAsync(SpectrumRomRecord rom)
    {
        using var cts = new CancellationTokenSource();
        var statusText = new TextBlock
        {
            Text = SpectrumLoc.T("SgwStreamPreparing"),
            FontSize = 12,
            Foreground = StormThemeBrushes.SecondaryText,
            TextWrapping = TextWrapping.Wrap
        };
        var progressBar = new ProgressBar
        {
            Minimum = 0,
            Maximum = 100,
            Value = 0,
            IsIndeterminate = true,
            Height = 8,
            Foreground = StormThemeBrushes.Accent
        };
        var detailText = new TextBlock
        {
            Text = string.Empty,
            FontSize = 11,
            Foreground = StormThemeBrushes.SecondaryText
        };

        var card = new AuroraGlassCard
        {
            Width = 440,
            Padding = new Thickness(22),
            CornerRadius = new CornerRadius(14),
            HorizontalAlignment = HorizontalAlignment.Center,
            VerticalAlignment = VerticalAlignment.Center,
            SpotlightEnabled = true
        };

        var stack = new StackPanel { Spacing = 12 };
        var headerRow = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 10, VerticalAlignment = VerticalAlignment.Center };
        headerRow.Children.Add(new AuroraVectorIcon
        {
            Kind = AuroraIconKind.WifiGlobe,
            Size = 20,
            CustomColorOverride = StormThemeBrushes.Accent,
            VerticalAlignment = VerticalAlignment.Center
        });
        headerRow.Children.Add(new TextBlock
        {
            Text = SpectrumLoc.T("SgwStreamLaunchingTitle"),
            FontSize = 14.5,
            FontWeight = FontWeight.Bold,
            Foreground = StormThemeBrushes.PrimaryText,
            VerticalAlignment = VerticalAlignment.Center
        });
        stack.Children.Add(headerRow);

        stack.Children.Add(new TextBlock
        {
            Text = rom.GetDisplayTitle(),
            FontSize = 13,
            FontWeight = FontWeight.SemiBold,
            Foreground = StormThemeBrushes.Accent,
            TextWrapping = TextWrapping.Wrap
        });
        stack.Children.Add(statusText);
        stack.Children.Add(progressBar);
        stack.Children.Add(detailText);

        var cancelBtn = new AuroraVolumetricButton
        {
            Height = 32,
            Padding = new Thickness(16, 0),
            HorizontalAlignment = HorizontalAlignment.Right,
            Content = new TextBlock
            {
                Text = SpectrumLoc.T("ActionCancel"),
                FontSize = 12,
                FontWeight = FontWeight.SemiBold,
                Foreground = StormThemeBrushes.PrimaryText,
                VerticalAlignment = VerticalAlignment.Center
            }
        };
        cancelBtn.Click += (_, _) =>
        {
            try { cts.Cancel(); } catch { }
            _modalHost.Dismiss();
        };
        stack.Children.Add(cancelBtn);
        card.Content = stack;
        _modalHost.Show(card);

        var progress = new Progress<SgwDownloadProgress>(p =>
        {
            Dispatcher.UIThread.Post(() =>
            {
                statusText.Text = string.IsNullOrWhiteSpace(p.StatusText) ? SpectrumLoc.T("SgwStreamDownloading") : p.StatusText;
                if (p.TotalBytes > 0)
                {
                    progressBar.IsIndeterminate = false;
                    double pct = Math.Clamp((p.DownloadedBytes * 100.0) / p.TotalBytes, 0.0, 100.0);
                    progressBar.Value = pct;
                    detailText.Text = $"{pct:0}%  |  {BentoRomCard.FormatRomSize(p.DownloadedBytes)} / {BentoRomCard.FormatRomSize(p.TotalBytes)}";
                }
                else
                {
                    progressBar.IsIndeterminate = true;
                    detailText.Text = BentoRomCard.FormatRomSize(p.DownloadedBytes);
                }
            });
        });

        try
        {
            var res = await SgwDirectPlayService.StreamAndPrepareRomAsync(
                rom,
                StormSpectrumUiState.Instance.CatalogService,
                progress,
                cts.Token);

            _modalHost.Dismiss();
            if (res.Success && !string.IsNullOrWhiteSpace(res.FinalFilePath))
            {
                rom.StreamedLocalPath = res.FinalFilePath;
                StormSpectrumUiState.Instance.StartEmulation(rom);
            }
            else if (!cts.IsCancellationRequested)
            {
                StormSpectrumUiState.Instance.NotifyStatus(res.ErrorMessage ?? "Stream failed");
            }
        }
        catch (OperationCanceledException)
        {
            _modalHost.Dismiss();
        }
        catch (Exception ex)
        {
            _modalHost.Dismiss();
            StormSpectrumUiState.Instance.NotifyStatus(ex.Message);
        }
    }

    private void OnNavSectionChanged(NavSectionKind section)
    {
        if (StormSpectrumUiState.Instance.IsEmulationActive) return;
        _bentoWorkspace.IsVisible = section is NavSectionKind.Library or NavSectionKind.Favorites or NavSectionKind.Recent;
        _catalogView.IsVisible = section == NavSectionKind.Catalog;
        _skinsView.IsVisible = section == NavSectionKind.SkinsAndOverlays;
        _achievementsView.IsVisible = section == NavSectionKind.Achievements;
        _netplayView.IsVisible = section == NavSectionKind.Netplay;
        _statsView.IsVisible = section == NavSectionKind.PlayerStats;
        if (_statsView.IsVisible) _statsView.RefreshData();
        if (_catalogView.IsVisible) _ = _catalogView.EnsureLoadedAsync();
        if (_skinsView.IsVisible) _skinsView.RefreshBody();
        if (_achievementsView.IsVisible) _achievementsView.RefreshData();
        UpdateResponsiveChrome();
    }

    private void SwitchToEmulation(bool active)
    {
        var sec = StormSpectrumUiState.Instance.ActiveNavSection;
        _emulationView.IsVisible = active;
        _bodyHeaderGrid.IsVisible = !active;
        _bentoWorkspace.IsVisible = !active && sec is NavSectionKind.Library or NavSectionKind.Favorites or NavSectionKind.Recent;
        _catalogView.IsVisible = !active && sec == NavSectionKind.Catalog;
        _skinsView.IsVisible = !active && sec == NavSectionKind.SkinsAndOverlays;
        _achievementsView.IsVisible = !active && sec == NavSectionKind.Achievements;
        _netplayView.IsVisible = !active && sec == NavSectionKind.Netplay;
        _statsView.IsVisible = !active && sec == NavSectionKind.PlayerStats;
        UpdateResponsiveChrome();
        if (active) _emulationView.Focus();
    }

    private void OnFullscreenChanged(bool isFullscreen)
    {
        if (_titleBar != null) _titleBar.IsVisible = !isFullscreen;
        _statusBar.IsVisible = !isFullscreen;
        if (!isFullscreen)
        {
            _bodyHeaderGrid.IsVisible = !StormSpectrumUiState.Instance.IsEmulationActive;
            UpdateResponsiveChrome();
        }
    }

    private void UpdateResponsiveChrome()
    {
        double w = Bounds.Width;
        if (w <= 0) return;
        bool emulating = StormSpectrumUiState.Instance.IsEmulationActive;
        bool isDesktop = w >= 840;
        _navRail.IsVisible = !emulating && isDesktop;
        _navDock.IsVisible = !emulating && !isDesktop;
        bool isLibrarySection = StormSpectrumUiState.Instance.ActiveNavSection is NavSectionKind.Library or NavSectionKind.Favorites or NavSectionKind.Recent;
        _inspectorPane.IsVisible = !emulating && isDesktop && isLibrarySection && w >= 1120;
        _centerGrid.Margin = _navDock.IsVisible ? new Thickness(0, 0, 0, 76) : new Thickness(0);
    }

    public bool TryDismissOpenModal()
    {
        if (!_modalHost.IsOpen) return false;
        if (_modalHost.Content is StormUpdateModal upd) upd.RequestSafeClose();
        else _modalHost.Dismiss();
        return true;
    }

    protected override void OnPropertyChanged(AvaloniaPropertyChangedEventArgs change)
    {
        base.OnPropertyChanged(change);
        if (change.Property == BoundsProperty) UpdateResponsiveChrome();
    }

    private void OnRootKeyDown(object? sender, KeyEventArgs e)
    {
        if (e.Key == Key.K && (e.KeyModifiers & KeyModifiers.Control) != 0)
        {
            ShowCommandPalette();
            e.Handled = true;
            return;
        }
        if (e.Key == Key.F && (e.KeyModifiers & KeyModifiers.Control) != 0)
        {
            _searchBox?.Focus();
            e.Handled = true;
            return;
        }
        if (e.Key == Key.Escape && TryDismissOpenModal())
        {
            e.Handled = true;
        }
    }

    private void OnDrop(object? sender, DragEventArgs e)
    {
        _dropOverlay.IsVisible = false;
        var files = e.DataTransfer?.TryGetFiles();
        if (files == null) return;

        foreach (var item in files)
        {
            string? path = item.TryGetLocalPath();
            if (string.IsNullOrWhiteSpace(path)) continue;
            if (Directory.Exists(path))
            {
                if (!StormSpectrumUiState.Instance.Settings.RomDirectories.Contains(path, StringComparer.OrdinalIgnoreCase))
                {
                    StormSpectrumUiState.Instance.Settings.RomDirectories.Add(path);
                    StormSpectrumUiState.Instance.SaveSettings();
                }
                _ = StormSpectrumUiState.Instance.Library.ScanDirectoriesAsync([path]);
                AuroraTactileFeedbackService.Instance.PlayAchievementChime();
            }
            else if (File.Exists(path) && RomLibraryService.IsSupportedMediaExtension(path))
            {
                StormSpectrumUiState.Instance.StartRomFromPath(path);
                AuroraTactileFeedbackService.Instance.PlayLaunchChord();
                break;
            }
        }
    }
}
