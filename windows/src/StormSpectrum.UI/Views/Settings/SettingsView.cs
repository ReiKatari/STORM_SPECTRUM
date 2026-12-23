// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using System.Diagnostics;
using System.Globalization;
using System.IO;
using System.Linq;
using Avalonia;
using Avalonia.Controls;
using Avalonia.Controls.Primitives;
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
using StormSpectrum.Core.Configuration;
using StormSpectrum.Core.Input;
using StormSpectrum.Core.Localization;
using StormSpectrum.Core.Models;
using StormSpectrum.Core.Native;
using StormSpectrum.Core.Paths;
using StormSpectrum.Core.Subsystems;
using StormSpectrum.Core.Systems;
using StormSpectrum.UI.Common;
using StormSpectrum.UI.Views.Emulation;

namespace StormSpectrum.UI.Views.Settings;

/// <summary>
/// Full STORM DS 7-tab Settings suite for STORM SPECTRUM:
/// 0: Video & Shaders, 1: Audio & Synth, 2: Input & Keyboard, 3: 3D Skins & Overlays,
/// 4: STORM CORE, STORM COMPILER & Folders, 5: RetroAchievements, 6: Themes, Languages & Updates.
/// </summary>
public class SettingsView : UserControl
{
    private readonly List<SettingRowEntry> _allSearchableRows = [];
    private readonly List<Border> _tabButtons = [];
    private readonly StackPanel _railPanel;
    private readonly WrapPanel _compactTabBar;
    private readonly AuroraGlassCard _railHost;
    private readonly Grid _mainLayoutGrid;
    private readonly ScrollViewer _contentScroll;
    private readonly StackPanel _contentStack;
    private readonly AuroraSearchBox _searchBox;
    private readonly TextBlock _gpuProbeText;
    private readonly AuroraVolumetricButton _profilesBtn;
    private readonly TextBlock _profilesBtnText;
    private readonly AuroraVolumetricButton _autoConfigBtn;
    private readonly TextBlock _autoConfigBtnText;
    private readonly AuroraModalHost _modalHost;
    private readonly XInputGamepadService _xinputProbe = new();
    private double _measuredSidebarWidth = 256.0;

    private int _selectedTab;
    private bool _compactMode;
    private string _searchQuery = string.Empty;
    private string? _capturingBindingKey;
    private string? _capturingXInputKey;
    private XInputRawState _xinputCapturePrev;
    private DispatcherTimer? _xinputCaptureTimer;
    private TextBlock? _captureHintText;

    private TextBlock? _jitModeReadout;
    private TextBlock? _jitStatsReadout;
    private TextBlock? _xinputReadout;
    private TextBlock? _raStatusLabel;
    private TextBlock? _raProfileBanner;
    private DispatcherTimer? _liveTelemetryTimer;
    private Border? _hardcoreConfirmCard;
    private AuroraNeonCheckBox? _enable3dShellTab0Toggle;
    private AuroraNeonCheckBox? _enable3dShellTab3Toggle;
    private bool _suppressEnable3dShellToggle;
    private StormSpectrumSystem? _selectedSkinSystem;

    private sealed record SettingRowEntry(int TabIndex, string Keywords, Control RowControl);

    private sealed record TabSpec(int Index, AuroraIconKind Icon, Func<string> LabelFactory);

    private static readonly TabSpec[] Tabs =
    [
        new(0, AuroraIconKind.VulkanFlame, () => SpectrumLoc.T("SetTabVideo")),
        new(1, AuroraIconKind.AudioWaveDsp, () => SpectrumLoc.T("SetTabAudio")),
        new(2, AuroraIconKind.GamepadController, () => SpectrumLoc.T("SetTabInput")),
        new(3, AuroraIconKind.DualScreenLayout, () => SpectrumLoc.T("SetTabSkins")),
        new(4, AuroraIconKind.SettingsCore, () => SpectrumLoc.T("SetTabCompilerBios")),
        new(5, AuroraIconKind.TrophyCrown, () => "RetroAchievements"),
        new(6, AuroraIconKind.ThemePalette, () => SpectrumLoc.T("SetTabThemes")),
    ];

    public SettingsView()
    {
        var outerHost = new Grid();
        var rootGrid = new Grid { RowDefinitions = new RowDefinitions("Auto,Auto,*"), Margin = new Thickness(16, 12, 16, 10) };

        // Row 0: Title + GPU Probe Badge
        var headerBar = new Grid
        {
            ColumnDefinitions = new ColumnDefinitions("*,Auto"),
            ColumnSpacing = 12,
            Margin = new Thickness(0, 0, 0, 10)
        };

        var titleStack = new StackPanel { Spacing = 2, VerticalAlignment = VerticalAlignment.Center };
        var titleRow = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 10, VerticalAlignment = VerticalAlignment.Center };
        titleRow.Children.Add(new AuroraVectorIcon { Kind = AuroraIconKind.SettingsCore, Size = 20, VerticalAlignment = VerticalAlignment.Center });
        titleRow.Children.Add(new TextBlock
        {
            Text = SpectrumLoc.T("NavSettings"),
            FontSize = 20,
            FontWeight = FontWeight.Black,
            Foreground = StormThemeBrushes.PrimaryText,
            VerticalAlignment = VerticalAlignment.Center
        });
        titleStack.Children.Add(titleRow);
        titleStack.Children.Add(new TextBlock
        {
            Text = SpectrumLoc.T("SettingsSubtitle"),
            FontSize = 11.5,
            Foreground = StormThemeBrushes.SecondaryText
        });
        headerBar.Children.Add(titleStack);

        _gpuProbeText = new TextBlock
        {
            Text = $"{SkiaLcdViewportControl.ActiveRendererInfo} | {AuroraGpuBootstrap.DetectActivePlatformTier()}",
            FontSize = 11,
            FontWeight = FontWeight.SemiBold,
            Foreground = new SolidColorBrush(Color.Parse("#10B981")),
            VerticalAlignment = VerticalAlignment.Center
        };
        var gpuPill = new Border
        {
            Padding = new Thickness(10, 5),
            CornerRadius = new CornerRadius(10),
            Background = new SolidColorBrush(Color.FromArgb(24, 16, 185, 129)),
            BorderBrush = new SolidColorBrush(Color.FromArgb(75, 16, 185, 129)),
            BorderThickness = new Thickness(1),
            VerticalAlignment = VerticalAlignment.Center,
            Child = new StackPanel
            {
                Orientation = Orientation.Horizontal,
                Spacing = 6,
                Children =
                {
                    new SkiaRendererProbeControl(),
                    _gpuProbeText
                }
            }
        };
        headerBar.Children.Add(gpuPill);
        Grid.SetColumn(gpuPill, 1);
        rootGrid.Children.Add(headerBar);

        // Row 1: Unified Top Toolbar: [Search Box] + [Settings Profiles] + [Auto-Config]
        var topToolbar = new Grid
        {
            ColumnDefinitions = new ColumnDefinitions("*,Auto,Auto"),
            ColumnSpacing = 8,
            Margin = new Thickness(0, 0, 0, 12)
        };

        _searchBox = new AuroraSearchBox
        {
            PlaceholderText = SpectrumLoc.T("SettingsSearchWatermark"),
            HotkeyHint = string.Empty,
            Height = 34,
            HorizontalAlignment = HorizontalAlignment.Stretch,
            VerticalAlignment = VerticalAlignment.Center
        };
        _searchBox.TextChanged += (_, _) =>
        {
            _searchQuery = _searchBox.Text ?? string.Empty;
            ApplySearchFilter();
        };
        topToolbar.Children.Add(_searchBox);

        _profilesBtnText = new TextBlock
        {
            Text = SpectrumLoc.T("SettingsProfilesBtn"),
            FontSize = 12,
            FontWeight = FontWeight.SemiBold,
            VerticalAlignment = VerticalAlignment.Center
        };
        _profilesBtn = new AuroraVolumetricButton
        {
            Height = 34,
            Padding = new Thickness(12, 0),
            Content = new StackPanel
            {
                Orientation = Orientation.Horizontal,
                Spacing = 6,
                Children =
                {
                    new AuroraVectorIcon { Kind = AuroraIconKind.ProfilesLayers, Size = 15, VerticalAlignment = VerticalAlignment.Center },
                    _profilesBtnText
                }
            }
        };
        _profilesBtn.Click += (_, _) => ShowProfilesModal();
        StormTooltipHelper.SetTooltipFromParts(_profilesBtn, SpectrumLoc.T("SettingsProfilesBtn"), SpectrumLoc.T("ProfilesModalSub"));
        topToolbar.Children.Add(_profilesBtn);
        Grid.SetColumn(_profilesBtn, 1);

        _autoConfigBtnText = new TextBlock
        {
            Text = SpectrumLoc.T("SettingsAutoConfigBtn"),
            FontSize = 12,
            FontWeight = FontWeight.SemiBold,
            VerticalAlignment = VerticalAlignment.Center
        };
        _autoConfigBtn = new AuroraVolumetricButton
        {
            Height = 34,
            Padding = new Thickness(12, 0),
            Content = new StackPanel
            {
                Orientation = Orientation.Horizontal,
                Spacing = 6,
                Children =
                {
                    new AuroraVectorIcon { Kind = AuroraIconKind.AutoConfigWand, Size = 15, VerticalAlignment = VerticalAlignment.Center },
                    _autoConfigBtnText
                }
            }
        };
        _autoConfigBtn.Click += (_, _) => ShowAutoConfigModal();
        StormTooltipHelper.SetTooltip(_autoConfigBtn, SpectrumLoc.T("SettingsAutoConfigBtn"));
        topToolbar.Children.Add(_autoConfigBtn);
        Grid.SetColumn(_autoConfigBtn, 2);

        rootGrid.Children.Add(topToolbar);
        Grid.SetRow(topToolbar, 1);

        // Row 2: Main Split Layout: Auto-measured Sidebar (240..280px) + Scrollable Content
        _measuredSidebarWidth = MeasureSidebarWidth();
        _mainLayoutGrid = new Grid
        {
            ColumnDefinitions = new ColumnDefinitions($"{_measuredSidebarWidth:F0},*"),
            RowDefinitions = new RowDefinitions("Auto,*"),
            ColumnSpacing = 14
        };

        _railPanel = new StackPanel { Spacing = 4 };
        _railHost = new AuroraGlassCard
        {
            CornerRadius = new CornerRadius(14),
            Padding = new Thickness(8),
            VerticalAlignment = VerticalAlignment.Top,
            Content = _railPanel
        };
        _mainLayoutGrid.Children.Add(_railHost);
        Grid.SetRowSpan(_railHost, 2);

        _compactTabBar = new WrapPanel
        {
            Orientation = Orientation.Horizontal,
            Margin = new Thickness(0, 0, 0, 10),
            IsVisible = false
        };
        _mainLayoutGrid.Children.Add(_compactTabBar);
        Grid.SetColumn(_compactTabBar, 1);

        _contentStack = new StackPanel { Spacing = 12, Margin = new Thickness(0, 0, 8, 24) };
        _contentScroll = new ScrollViewer
        {
            VerticalScrollBarVisibility = ScrollBarVisibility.Auto,
            HorizontalScrollBarVisibility = ScrollBarVisibility.Disabled,
            Content = _contentStack
        };
        _mainLayoutGrid.Children.Add(_contentScroll);
        Grid.SetColumn(_contentScroll, 1);
        Grid.SetRow(_contentScroll, 1);

        rootGrid.Children.Add(_mainLayoutGrid);
        Grid.SetRow(_mainLayoutGrid, 2);

        _modalHost = new AuroraModalHost();
        outerHost.Children.Add(rootGrid);
        outerHost.Children.Add(_modalHost);
        Content = outerHost;

        BuildNavigationTabs();
        RebuildCurrentTabContent();

        SkiaLcdViewportControl.RendererInfoDetected += OnRendererInfoDetected;
        AuroraThemeManager.Instance.ThemeChanged += OnThemeChanged;
        SpectrumLoc.LanguageChanged += OnLanguageChanged;
        SizeChanged += (_, e) => UpdateResponsiveLayout(e.NewSize.Width);

        _liveTelemetryTimer = new DispatcherTimer { Interval = TimeSpan.FromMilliseconds(500) };
        _liveTelemetryTimer.Tick += (_, _) => UpdateLiveTelemetry();
        _liveTelemetryTimer.Start();

        AttachedToVisualTree += (_, _) => UpdateLiveTelemetry();
        DetachedFromVisualTree += (_, _) =>
        {
            _liveTelemetryTimer?.Stop();
            SkiaLcdViewportControl.RendererInfoDetected -= OnRendererInfoDetected;
            AuroraThemeManager.Instance.ThemeChanged -= OnThemeChanged;
            SpectrumLoc.LanguageChanged -= OnLanguageChanged;
        };

        KeyDown += OnSettingsKeyDown;
    }

    public void OpenTab(int tabIndex)
    {
        _selectedTab = Math.Clamp(tabIndex, 0, Tabs.Length - 1);
        _searchQuery = string.Empty;
        _searchBox.Text = string.Empty;
        UpdateTabSelectionVisuals();
        RebuildCurrentTabContent();
        _contentScroll.Offset = new Vector(0, 0);
    }

    public void FocusSearchBox()
    {
        _searchBox.Focus();
    }

    private void OnRendererInfoDetected(string info)
    {
        Dispatcher.UIThread.Post(() =>
        {
            _gpuProbeText.Text = $"{info} | {AuroraGpuBootstrap.DetectActivePlatformTier()}";
        });
    }

    private void OnThemeChanged(AuroraThemeDefinition _)
    {
        Dispatcher.UIThread.Post(() =>
        {
            UpdateTabSelectionVisuals();
            RebuildCurrentTabContent();
        });
    }

    private static Color GetActiveAccent()
        => AuroraThemeManager.ResolveAccentColors(AuroraThemeManager.Instance.CurrentTheme, AuroraThemeManager.Instance.CurrentAccentOverride).Primary;

    public void RefreshAllContent()
    {
        _measuredSidebarWidth = MeasureSidebarWidth();
        if (!_compactMode)
        {
            _mainLayoutGrid.ColumnDefinitions[0].Width = new GridLength(_measuredSidebarWidth);
        }
        _searchBox.PlaceholderText = SpectrumLoc.T("SettingsSearchWatermark");
        _profilesBtnText.Text = SpectrumLoc.T("SettingsProfilesBtn");
        _autoConfigBtnText.Text = SpectrumLoc.T("SettingsAutoConfigBtn");
        BuildNavigationTabs();
        RebuildCurrentTabContent();
    }

    private static double MeasureSidebarWidth()
    {
        var typeface = new Typeface(
            AuroraThemeManager.ResolveFontFamily(AuroraThemeManager.Instance.CurrentTypography),
            FontStyle.Normal,
            FontWeight.SemiBold);
        double maxTextW = 0;
        foreach (var tab in Tabs)
        {
            var ft = new FormattedText(
                tab.LabelFactory(),
                CultureInfo.CurrentUICulture,
                FlowDirection.LeftToRight,
                typeface,
                13.0,
                Brushes.White);
            if (ft.Width > maxTextW) maxTextW = ft.Width;
        }
        // icon (18) + spacing (10) + button padding (24) + rail host padding (16) + breathing room (16)
        return Math.Clamp(Math.Ceiling(maxTextW + 84.0), 240.0, 280.0);
    }

    private void OnLanguageChanged(string _)
    {
        Dispatcher.UIThread.Post(RefreshAllContent);
    }

    private void UpdateResponsiveLayout(double width)
    {
        bool compact = width > 0 && width < 840;
        if (compact == _compactMode) return;
        _compactMode = compact;

        if (_compactMode)
        {
            _railHost.IsVisible = false;
            _compactTabBar.IsVisible = true;
            _mainLayoutGrid.ColumnDefinitions[0].Width = new GridLength(0);
            _mainLayoutGrid.ColumnSpacing = 0;
        }
        else
        {
            _railHost.IsVisible = true;
            _compactTabBar.IsVisible = false;
            _measuredSidebarWidth = MeasureSidebarWidth();
            _mainLayoutGrid.ColumnDefinitions[0].Width = new GridLength(_measuredSidebarWidth);
            _mainLayoutGrid.ColumnSpacing = 14;
        }
        BuildNavigationTabs();
    }

    private void BuildNavigationTabs()
    {
        _railPanel.Children.Clear();
        _compactTabBar.Children.Clear();
        _tabButtons.Clear();

        foreach (var tab in Tabs)
        {
            var icon = new AuroraVectorIcon
            {
                Kind = tab.Icon,
                Size = 18,
                VerticalAlignment = VerticalAlignment.Center
            };
            var lbl = new TextBlock
            {
                Text = tab.LabelFactory(),
                FontSize = 13,
                FontWeight = FontWeight.SemiBold,
                VerticalAlignment = VerticalAlignment.Center,
                TextTrimming = _compactMode ? TextTrimming.CharacterEllipsis : TextTrimming.None
            };
            var row = new StackPanel
            {
                Orientation = Orientation.Horizontal,
                Spacing = 10,
                Children = { icon, lbl }
            };

            var btn = new Border
            {
                Padding = new Thickness(12, 9),
                CornerRadius = new CornerRadius(10),
                BorderThickness = new Thickness(1),
                Cursor = new Cursor(StandardCursorType.Hand),
                Margin = _compactMode ? new Thickness(0, 0, 6, 6) : new Thickness(0),
                Child = row,
                Tag = tab.Index
            };

            int idx = tab.Index;
            btn.PointerPressed += (_, _) => OpenTab(idx);
            StormTooltipHelper.SetTooltip(btn, tab.LabelFactory());
            _tabButtons.Add(btn);

            if (_compactMode)
                _compactTabBar.Children.Add(btn);
            else
                _railPanel.Children.Add(btn);
        }

        UpdateTabSelectionVisuals();
    }

    private void UpdateTabSelectionVisuals()
    {
        Color acc = GetActiveAccent();
        foreach (var btn in _tabButtons)
        {
            int idx = btn.Tag is int v ? v : -1;
            bool active = idx == _selectedTab && string.IsNullOrWhiteSpace(_searchQuery);
            btn.Background = active
                ? new SolidColorBrush(Color.FromArgb(46, acc.R, acc.G, acc.B))
                : Brushes.Transparent;
            btn.BorderBrush = active
                ? new SolidColorBrush(Color.FromArgb(145, acc.R, acc.G, acc.B))
                : Brushes.Transparent;
            if (btn.Child is StackPanel sp && sp.Children.Count >= 2 && sp.Children[1] is TextBlock tb)
            {
                tb.Foreground = active ? StormThemeBrushes.PrimaryText : StormThemeBrushes.SecondaryText;
                tb.FontWeight = active ? FontWeight.Bold : FontWeight.SemiBold;
            }
        }
    }

    private void RebuildCurrentTabContent()
    {
        _contentStack.Children.Clear();
        _allSearchableRows.Clear();
        _jitModeReadout = null;
        _jitStatsReadout = null;
        _xinputReadout = null;
        _raStatusLabel = null;
        _raProfileBanner = null;
        _hardcoreConfirmCard = null;
        _enable3dShellTab0Toggle = null;
        _enable3dShellTab3Toggle = null;

        if (!string.IsNullOrWhiteSpace(_searchQuery))
        {
            BuildTab0Video(true);
            BuildTab1Audio(true);
            BuildTab2Input(true);
            BuildTab3Skins(true);
            BuildTab4CompilerBios(true);
            BuildTab5RetroAchievements(true);
            BuildTab6Themes(true);
            ApplySearchFilter();
            return;
        }

        switch (_selectedTab)
        {
            case 0: BuildTab0Video(false); break;
            case 1: BuildTab1Audio(false); break;
            case 2: BuildTab2Input(false); break;
            case 3: BuildTab3Skins(false); break;
            case 4: BuildTab4CompilerBios(false); break;
            case 5: BuildTab5RetroAchievements(false); break;
            case 6: BuildTab6Themes(false); break;
        }

        UpdateLiveTelemetry();
    }

    private void ApplySearchFilter()
    {
        if (string.IsNullOrWhiteSpace(_searchQuery))
        {
            RebuildCurrentTabContent();
            UpdateTabSelectionVisuals();
            return;
        }

        if (_allSearchableRows.Count == 0 || _contentStack.Children.Count == 0)
        {
            RebuildCurrentTabContent();
        }

        string q = _searchQuery.Trim();
        int visibleCount = 0;
        foreach (var entry in _allSearchableRows)
        {
            bool hit = entry.Keywords.Contains(q, StringComparison.OrdinalIgnoreCase);
            entry.RowControl.IsVisible = hit;
            if (hit) visibleCount++;
        }

        if (visibleCount == 0)
        {
            _contentStack.Children.Add(new AuroraGlassCard
            {
                Padding = new Thickness(16),
                Content = new TextBlock
                {
                    Text = SpectrumLoc.Format("SearchNoResultsFmt", q),
                    FontSize = 13,
                    Foreground = StormThemeBrushes.SecondaryText
                }
            });
        }
    }

    // =========================================================================
    // Tab 0: Video & Shaders
    // =========================================================================
    private void BuildTab0Video(bool searchMode)
    {
        var ui = StormSpectrumUiState.Instance;
        var s = ui.Settings;

        if (!searchMode)
            AddSectionHeading(0, SpectrumLoc.T("SetSectionVideoTitle"), SpectrumLoc.T("SetSectionVideoSub"));

        // Graphics Renderer (strictly OpenGL / Vulkan, Vulkan default) + Device GPU API Info
        var rendererPanel = new StackPanel { Spacing = 6 };
        string[] rendererDescs = [SpectrumLoc.T("RendererOpenGlDesc"), SpectrumLoc.T("RendererVulkanDesc")];
        var rendererDescTxt = new TextBlock
        {
            Text = rendererDescs[Math.Clamp((int)s.GraphicsBackend, 0, 1)],
            FontSize = 11,
            Foreground = StormThemeBrushes.SecondaryText,
            TextWrapping = TextWrapping.Wrap
        };
        var gpuApiTxt = new TextBlock
        {
            Text = FormatGpuApiInfoText(s.GraphicsBackend),
            FontSize = 11,
            FontWeight = FontWeight.SemiBold,
            Foreground = new SolidColorBrush(Color.Parse("#38BDF8")),
            TextWrapping = TextWrapping.Wrap
        };
        var rendererCombo = CreateEnumCombo(
            [SpectrumLoc.T("RendererOpenGl"), SpectrumLoc.T("RendererVulkan")],
            Math.Clamp((int)s.GraphicsBackend, 0, 1),
            idx =>
            {
                s.GraphicsBackend = (StormGraphicsBackend)idx;
                rendererDescTxt.Text = rendererDescs[idx];
                gpuApiTxt.Text = FormatGpuApiInfoText(s.GraphicsBackend);
                ui.SaveAndApplySettings();
            });
        rendererPanel.Children.Add(rendererCombo);
        rendererPanel.Children.Add(rendererDescTxt);
        rendererPanel.Children.Add(gpuApiTxt);
        AddSettingRow(0, "renderer graphics api opengl vulkan gpu backend", SpectrumLoc.T("SetRenderer"), SpectrumLoc.T("SetRendererSub"), rendererPanel);

        // Resolution Scale & Upscaler
        var resCombo = CreateEnumCombo(
            [SpectrumLoc.T("ResScale1x"), SpectrumLoc.T("ResScale2x"), SpectrumLoc.T("ResScale3x"), SpectrumLoc.T("ResScale4x")],
            Math.Clamp(s.ResolutionScale - 1, 0, 3),
            idx =>
            {
                s.ResolutionScale = idx + 1;
                ui.SaveAndApplySettings();
            });
        AddSettingRow(0, "resolution scale 1x 2x 3x 4x hd 4k", SpectrumLoc.T("SetResScale"), SpectrumLoc.T("SetResScaleSub"), resCombo);

        var upscaleCombo = CreateEnumCombo(
            [SpectrumLoc.T("UpscaleNone"), SpectrumLoc.T("UpscaleXbrz"), SpectrumLoc.T("UpscaleScaleEpx"), SpectrumLoc.T("UpscaleMmpx"), SpectrumLoc.T("UpscaleLcdHd"), SpectrumLoc.T("UpscaleCrtHd")],
            (int)s.UpscaleMode,
            idx =>
            {
                s.UpscaleMode = (StormUpscaleMode)idx;
                ui.SaveAndApplySettings();
            });
        AddSettingRow(0, "upscale xbrz scaleepx mmpx lcd crt", SpectrumLoc.T("SetUpscaleMode"), SpectrumLoc.T("SetUpscaleModeSub"), upscaleCombo);

        // Border Mode (ZX Spectrum signature border)
        var borderCombo = CreateEnumCombo(
            [SpectrumLoc.T("BorderNormal"), SpectrumLoc.T("BorderCompact"), SpectrumLoc.T("BorderNone")],
            Math.Clamp(s.BorderMode, 0, 2),
            idx =>
            {
                s.BorderMode = idx;
                ui.SaveAndApplySettings();
            });
        AddSettingRow(0, "border frame zx spectrum overscan", SpectrumLoc.T("SetBorderMode"), SpectrumLoc.T("SetBorderModeSub"), borderCombo);

        // Spectrum RGB Palette Mode + Swatch strip
        var palettePanel = new StackPanel { Spacing = 8 };
        var paletteCombo = CreateEnumCombo(
            [SpectrumLoc.T("PaletteRgb"), SpectrumLoc.T("PalettePalComposite"), SpectrumLoc.T("PaletteUlaPlus"), SpectrumLoc.T("PaletteMonoWhite"), SpectrumLoc.T("PaletteMonoGreen"), SpectrumLoc.T("PaletteMonoAmber")],
            (int)s.PaletteMode,
            idx =>
            {
                s.PaletteMode = (StormPaletteMode)idx;
                ui.SaveAndApplySettings();
                RebuildCurrentTabContent();
            });
        palettePanel.Children.Add(paletteCombo);
        palettePanel.Children.Add(BuildSpectrumPalettePreview(s.PaletteMode));
        AddSettingRow(0, "palette rgb pal composite ulaplus monochrome green amber", SpectrumLoc.T("SetPaletteMode"), SpectrumLoc.T("SetPaletteModeSub"), palettePanel);

        // Video Filter & FSR Interlock
        var filterCardPanel = new StackPanel { Spacing = 8 };
        bool isLite = s.OptimizationProfile == StormOptimizationProfile.Lite;
        var profile = ui.Settings.GetOverlayProfileForSystem(ui.Emulator.IsRunning ? ui.Emulator.ActiveSystem : s.ActiveSystem);
        string activeShaderPath = !string.IsNullOrWhiteSpace(s.CustomShaderPath) ? s.CustomShaderPath : profile.RetroArchShaderPath;
        bool hasCustomShader = !string.IsNullOrWhiteSpace(activeShaderPath);

        if (isLite)
        {
            filterCardPanel.Children.Add(CreateWarningBanner(
                SpectrumLoc.T("SetLiteInterlockWarn"),
                Color.Parse("#F59E0B"),
                SpectrumLoc.T("SetSwitchBalancedBtn"),
                () =>
                {
                    s.OptimizationProfile = StormOptimizationProfile.Balanced;
                    ui.SaveAndApplySettings();
                    RebuildCurrentTabContent();
                }));
        }
        else if (hasCustomShader)
        {
            filterCardPanel.Children.Add(CreateWarningBanner(
                SpectrumLoc.Format("SetShaderInterlockFmt", Path.GetFileName(activeShaderPath)),
                Color.Parse("#38BDF8"),
                SpectrumLoc.T("SetClearShaderBtn"),
                () =>
                {
                    s.CustomShaderPath = string.Empty;
                    profile.RetroArchShaderPath = string.Empty;
                    ui.SaveAndApplySettings();
                    RebuildCurrentTabContent();
                }));
        }

        string[] filterDescs =
        [
            SpectrumLoc.T("FilterNearestDesc"),
            SpectrumLoc.T("FilterBilinearDesc"),
            SpectrumLoc.T("FilterLcdGridDesc"),
            SpectrumLoc.T("FilterRgbSubpixelDesc"),
            SpectrumLoc.T("FilterXbrzLiteDesc"),
            SpectrumLoc.T("FilterCrtScanlinesDesc"),
            SpectrumLoc.T("FilterSharpBilinearDesc"),
            SpectrumLoc.T("FilterFsr1Desc"),
            SpectrumLoc.T("FilterFsr3Desc"),
            SpectrumLoc.T("FilterDotMatrixDesc"),
            SpectrumLoc.T("FilterCrtLottesDesc"),
            SpectrumLoc.T("FilterPixellateDesc")
        ];
        var filterDescTxt = new TextBlock
        {
            Text = filterDescs[Math.Clamp((int)s.VideoFilter, 0, filterDescs.Length - 1)],
            FontSize = 11,
            Foreground = StormThemeBrushes.SecondaryText,
            TextWrapping = TextWrapping.Wrap
        };
        var filterCombo = CreateEnumCombo(
            [
                SpectrumLoc.T("FilterNearest"),
                SpectrumLoc.T("FilterBilinear"),
                SpectrumLoc.T("FilterLcdGrid"),
                SpectrumLoc.T("FilterRgbSubpixel"),
                SpectrumLoc.T("FilterXbrzLite"),
                SpectrumLoc.T("FilterCrtScanlines"),
                SpectrumLoc.T("FilterSharpBilinear"),
                SpectrumLoc.T("FilterFsr1"),
                SpectrumLoc.T("FilterFsr3"),
                SpectrumLoc.T("FilterDotMatrix"),
                SpectrumLoc.T("FilterCrtLottes"),
                SpectrumLoc.T("FilterPixellate")
            ],
            (int)s.VideoFilter,
            idx =>
            {
                s.VideoFilter = (StormVideoFilter)idx;
                filterDescTxt.Text = filterDescs[Math.Clamp(idx, 0, filterDescs.Length - 1)];
                ui.SaveAndApplySettings();
            });
        filterCombo.IsEnabled = !isLite;
        filterCardPanel.Children.Add(filterCombo);
        filterCardPanel.Children.Add(filterDescTxt);
        AddSettingRow(0, "shader filter nearest bilinear lcd crt xbrz fsr1 fsr3 dot matrix lottes pixellate", SpectrumLoc.T("SetVideoFilter"), SpectrumLoc.T("SetVideoFilterSub"), filterCardPanel);

        // Custom RetroArch Shader Gallery + Category Pills + Live Before/After Skia Preview + Apply/Cancel
        var customShaderPanel = new StackPanel { Spacing = 8 };
        var shaderAccent = StormThemeBrushes.AccentPrimaryColor;

        StormVideoFilter stagedFilter = s.VideoFilter;
        string stagedCustomShader = activeShaderPath;
        bool stagedFilterLinear = s.ShaderFilterLinear;
        int stagedScaleFactor = s.ShaderScaleFactor;
        string activeCategory = "all";
        string shaderQuery = string.Empty;

        var previewControl = new StormShaderPreviewControl
        {
            Height = 165,
            HorizontalAlignment = HorizontalAlignment.Stretch
        };
        previewControl.SetPreviewState(stagedFilter, stagedCustomShader, stagedFilterLinear, stagedScaleFactor, shaderAccent);

        var previewOverlayGrid = new Grid { Height = 165, HorizontalAlignment = HorizontalAlignment.Stretch };
        previewOverlayGrid.Children.Add(previewControl);

        static Border BuildPreviewTag(string text, HorizontalAlignment align) => new()
        {
            HorizontalAlignment = align,
            VerticalAlignment = VerticalAlignment.Top,
            Margin = new Thickness(8),
            Padding = new Thickness(7, 3),
            CornerRadius = new CornerRadius(6),
            IsHitTestVisible = false,
            Background = new SolidColorBrush(Color.FromArgb(195, 7, 10, 18)),
            BorderBrush = new SolidColorBrush(Color.FromArgb(90, 255, 255, 255)),
            BorderThickness = new Thickness(1),
            Child = new TextBlock
            {
                Text = text,
                FontSize = 10,
                FontWeight = FontWeight.Bold,
                Foreground = Brushes.White
            }
        };
        previewOverlayGrid.Children.Add(BuildPreviewTag(SpectrumLoc.T("ShaderPreviewBefore"), HorizontalAlignment.Left));
        previewOverlayGrid.Children.Add(BuildPreviewTag(SpectrumLoc.T("ShaderPreviewAfter"), HorizontalAlignment.Right));

        var previewBox = new Border
        {
            CornerRadius = new CornerRadius(12),
            ClipToBounds = true,
            BorderBrush = StormThemeBrushes.SubtleBorder,
            BorderThickness = new Thickness(1),
            Background = Brushes.Black,
            Child = previewOverlayGrid
        };

        var activeShaderLabel = new TextBlock
        {
            FontSize = 11,
            Foreground = StormThemeBrushes.SecondaryText,
            TextWrapping = TextWrapping.Wrap
        };

        var applyShaderBtn = CreateActionButton(SpectrumLoc.T("ShaderApplyBtn"), Color.Parse("#10B981"), () => { });
        var cancelShaderBtn = CreateActionButton(SpectrumLoc.T("ActionCancel"), Color.Parse("#64748B"), () => { });

        var catRow = new WrapPanel { Orientation = Orientation.Horizontal };
        var shaderSearchBox = new AuroraSearchBox
        {
            PlaceholderText = SpectrumLoc.T("ShaderSearchHint"),
            HorizontalAlignment = HorizontalAlignment.Stretch
        };
        var shaderCardsHost = new StackPanel { Spacing = 4 };
        var shaderScroll = new ScrollViewer
        {
            MaxHeight = 160,
            Content = shaderCardsHost
        };

        var discoveredPresets = RetroArchShaderService.DiscoverAllShaderPresets();
        var catalogEntries = new List<(string Id, string Category, string Title, string Desc, StormVideoFilter Filter, string CustomPath)>
        {
            ("builtin_off", "pixel", SpectrumLoc.T("ShaderNoneImported"), SpectrumLoc.T("SetVideoFilterSub"), s.VideoFilter, string.Empty),
        };
        var seenEntryIds = new HashSet<string>(StringComparer.OrdinalIgnoreCase) { "builtin_off" };
        var seenEntryPaths = new HashSet<string>(StringComparer.OrdinalIgnoreCase);

        foreach (var dp in discoveredPresets)
        {
            string normPath = RetroArchShaderService.NormalizeShaderPath(dp.Path);
            if (!seenEntryIds.Add(dp.Id) || (!string.IsNullOrEmpty(normPath) && !seenEntryPaths.Add(normPath)))
                continue;
            catalogEntries.Add((
                dp.Id,
                dp.Category,
                dp.Title,
                dp.Description,
                dp.FallbackFilter,
                dp.Path));
        }

        string ResolveSelectedEntryId(string customShaderPath)
        {
            if (string.IsNullOrWhiteSpace(customShaderPath)) return "builtin_off";
            return RetroArchShaderService.ResolveSelectedShaderId(discoveredPresets, customShaderPath) ?? "builtin_off";
        }
        string stagedEntryId = ResolveSelectedEntryId(stagedCustomShader);

        void RefreshShaderGalleryUi()
        {
            previewControl.SetPreviewState(stagedFilter, stagedCustomShader, stagedFilterLinear, stagedScaleFactor, shaderAccent);
            bool hasPending = stagedFilter != s.VideoFilter || !string.Equals(stagedCustomShader, activeShaderPath, StringComparison.OrdinalIgnoreCase);
            applyShaderBtn.IsEnabled = hasPending;
            applyShaderBtn.Opacity = hasPending ? 1.0 : 0.48;
            cancelShaderBtn.IsEnabled = hasPending;
            cancelShaderBtn.Opacity = hasPending ? 1.0 : 0.48;

            string stagedName = catalogEntries.FirstOrDefault(e => string.Equals(e.Id, stagedEntryId, StringComparison.Ordinal)).Title
                ?? (!string.IsNullOrWhiteSpace(stagedCustomShader) ? Path.GetFileName(stagedCustomShader) : SpectrumLoc.T("ShaderNoneImported"));
            activeShaderLabel.Text = $"{SpectrumLoc.T("ShaderActiveFileLabel")}: {stagedName}";

            catRow.Children.Clear();
            (string Key, string Label)[] cats =
            [
                ("all", SpectrumLoc.T("ShaderCatAll")),
                ("handheld", SpectrumLoc.T("ShaderCatHandheld")),
                ("crt", SpectrumLoc.T("ShaderCatCrt")),
                ("pixel", SpectrumLoc.T("ShaderCatPixel")),
                ("upscale", SpectrumLoc.T("ShaderCatUpscale")),
                ("analog_fx", SpectrumLoc.T("ShaderCatAnalog")),
                ("custom", SpectrumLoc.T("ShaderCatCustom")),
            ];
            foreach (var (catKey, catLabel) in cats)
            {
                bool sel = string.Equals(activeCategory, catKey, StringComparison.Ordinal);
                var pill = new Border
                {
                    Margin = new Thickness(0, 0, 6, 6),
                    Padding = new Thickness(10, 4),
                    CornerRadius = new CornerRadius(14),
                    Cursor = new Cursor(StandardCursorType.Hand),
                    Background = sel
                        ? new SolidColorBrush(Color.FromArgb(48, shaderAccent.R, shaderAccent.G, shaderAccent.B))
                        : StormThemeBrushes.RowSurface,
                    BorderBrush = sel ? new SolidColorBrush(shaderAccent) : StormThemeBrushes.SubtleBorder,
                    BorderThickness = new Thickness(1),
                    Child = new TextBlock
                    {
                        Text = catLabel,
                        FontSize = 11,
                        FontWeight = sel ? FontWeight.Bold : FontWeight.Medium,
                        Foreground = sel ? StormThemeBrushes.PrimaryText : StormThemeBrushes.SecondaryText
                    }
                };
                pill.PointerPressed += (_, _) =>
                {
                    activeCategory = catKey;
                    RefreshShaderGalleryUi();
                };
                catRow.Children.Add(pill);
            }

            shaderCardsHost.Children.Clear();
            string q = shaderQuery.Trim();
            foreach (var entry in catalogEntries)
            {
                if (activeCategory != "all" && !string.Equals(entry.Category, activeCategory, StringComparison.Ordinal))
                    continue;
                if (!string.IsNullOrEmpty(q) &&
                    !entry.Title.Contains(q, StringComparison.OrdinalIgnoreCase) &&
                    !entry.Desc.Contains(q, StringComparison.OrdinalIgnoreCase))
                    continue;

                bool selected = string.Equals(stagedEntryId, entry.Id, StringComparison.Ordinal);

                var card = new Border
                {
                    Padding = new Thickness(10, 6),
                    CornerRadius = new CornerRadius(8),
                    Cursor = new Cursor(StandardCursorType.Hand),
                    Background = selected
                        ? new SolidColorBrush(Color.FromArgb(36, shaderAccent.R, shaderAccent.G, shaderAccent.B))
                        : StormThemeBrushes.RowSurface,
                    BorderBrush = selected ? new SolidColorBrush(shaderAccent) : StormThemeBrushes.SubtleBorder,
                    BorderThickness = new Thickness(1),
                    Child = new StackPanel
                    {
                        Spacing = 2,
                        Children =
                        {
                            new TextBlock
                            {
                                Text = entry.Title,
                                FontSize = 11.5,
                                FontWeight = FontWeight.Bold,
                                Foreground = selected ? new SolidColorBrush(shaderAccent) : StormThemeBrushes.PrimaryText
                            },
                            new TextBlock
                            {
                                Text = entry.Desc,
                                FontSize = 10.5,
                                Foreground = StormThemeBrushes.SecondaryText,
                                TextTrimming = TextTrimming.CharacterEllipsis
                            }
                        }
                    }
                };
                card.PointerPressed += (_, _) =>
                {
                    stagedEntryId = entry.Id;
                    stagedCustomShader = entry.CustomPath;
                    if (!string.IsNullOrWhiteSpace(entry.CustomPath))
                    {
                        stagedFilter = entry.Filter;
                    }
                    RefreshShaderGalleryUi();
                };
                shaderCardsHost.Children.Add(card);
            }
        }

        applyShaderBtn.PointerPressed += (_, _) =>
        {
            if (!applyShaderBtn.IsEnabled) return;
            s.VideoFilter = stagedFilter;
            s.CustomShaderPath = stagedCustomShader;
            profile.RetroArchShaderPath = stagedCustomShader;
            ui.SaveAndApplySettings();
            RebuildCurrentTabContent();
        };
        cancelShaderBtn.PointerPressed += (_, _) =>
        {
            if (!cancelShaderBtn.IsEnabled) return;
            stagedFilter = s.VideoFilter;
            stagedCustomShader = activeShaderPath;
            stagedEntryId = ResolveSelectedEntryId(activeShaderPath);
            RefreshShaderGalleryUi();
        };
        shaderSearchBox.TextChanged += (_, _) =>
        {
            shaderQuery = shaderSearchBox.Text ?? string.Empty;
            RefreshShaderGalleryUi();
        };

        var shaderBtnsRow = new WrapPanel { Orientation = Orientation.Horizontal };
        var importShaderBtn = CreateActionButton(SpectrumLoc.T("ShaderImportBtn"), Color.Parse("#8B5CF6"), () => _ = PickAndImportCustomShaderAsync());
        importShaderBtn.Margin = new Thickness(0, 0, 8, 4);
        shaderBtnsRow.Children.Add(importShaderBtn);
        var importShaderFolderBtn = CreateActionButton(SpectrumLoc.T("ShaderImportFolderBtn"), Color.Parse("#0EA5E9"), () => _ = PickAndImportShaderFolderAsync());
        importShaderFolderBtn.Margin = new Thickness(0, 0, 8, 4);
        shaderBtnsRow.Children.Add(importShaderFolderBtn);
        if (hasCustomShader)
        {
            var clearShaderBtn = CreateActionButton(SpectrumLoc.T("SetClearShaderBtn"), Color.Parse("#EF4444"), () =>
            {
                s.CustomShaderPath = string.Empty;
                profile.RetroArchShaderPath = string.Empty;
                ui.SaveAndApplySettings();
                RebuildCurrentTabContent();
            });
            clearShaderBtn.Margin = new Thickness(0, 0, 8, 4);
            shaderBtnsRow.Children.Add(clearShaderBtn);
        }

        var applyRow = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 8 };
        applyRow.Children.Add(applyShaderBtn);
        applyRow.Children.Add(cancelShaderBtn);

        customShaderPanel.Children.Add(shaderBtnsRow);
        customShaderPanel.Children.Add(catRow);
        customShaderPanel.Children.Add(shaderSearchBox);
        customShaderPanel.Children.Add(shaderScroll);
        customShaderPanel.Children.Add(previewBox);
        customShaderPanel.Children.Add(activeShaderLabel);
        customShaderPanel.Children.Add(applyRow);
        RefreshShaderGalleryUi();

        var shaderOptsRow = new Grid { ColumnDefinitions = new ColumnDefinitions("*,*"), ColumnSpacing = 10 };
        var sampCombo = CreateEnumCombo(
            [SpectrumLoc.T("ShaderSampNearest"), SpectrumLoc.T("ShaderSampLinear")],
            s.ShaderFilterLinear ? 1 : 0,
            idx =>
            {
                s.ShaderFilterLinear = idx == 1;
                profile.ShaderFilterLinear = s.ShaderFilterLinear;
                if (hasCustomShader) RetroArchShaderService.UpdatePresetOptions(activeShaderPath, s.ShaderFilterLinear, s.ShaderScaleFactor);
                ui.SaveAndApplySettings();
            });
        var scaleFacCombo = CreateEnumCombo(
            [SpectrumLoc.T("ShaderScaleViewport"), "1x", "2x", "3x", "4x"],
            Math.Clamp(s.ShaderScaleFactor, 0, 4),
            idx =>
            {
                s.ShaderScaleFactor = idx;
                profile.ShaderScaleFactor = idx;
                if (hasCustomShader) RetroArchShaderService.UpdatePresetOptions(activeShaderPath, s.ShaderFilterLinear, s.ShaderScaleFactor);
                ui.SaveAndApplySettings();
            });
        shaderOptsRow.Children.Add(sampCombo);
        shaderOptsRow.Children.Add(scaleFacCombo);
        Grid.SetColumn(scaleFacCombo, 1);
        customShaderPanel.Children.Add(shaderOptsRow);
        AddSettingRow(0, "custom retroarch shader glsl glslp slang slangp dot.glsl nearest linear scale", SpectrumLoc.T("SetCustomShaderTitle"), SpectrumLoc.T("SetCustomShaderSub"), customShaderPanel);

        // FSR Quality & Sharpness
        var fsrQualPanel = new StackPanel { Spacing = 6 };
        string[] fsrQualDescs = [SpectrumLoc.T("FsrQuality0Desc"), SpectrumLoc.T("FsrQuality1Desc"), SpectrumLoc.T("FsrQuality2Desc"), SpectrumLoc.T("FsrQuality3Desc"), SpectrumLoc.T("FsrQuality4Desc"), SpectrumLoc.T("FsrQuality5Desc")];
        var fsrQualDescTxt = new TextBlock
        {
            Text = fsrQualDescs[Math.Clamp(s.FsrQualityMode, 0, 5)],
            FontSize = 11,
            Foreground = StormThemeBrushes.SecondaryText,
            TextWrapping = TextWrapping.Wrap
        };
        var fsrQual = CreateEnumCombo(
            [SpectrumLoc.T("FsrQuality0"), SpectrumLoc.T("FsrQuality1"), SpectrumLoc.T("FsrQuality2"), SpectrumLoc.T("FsrQuality3"), SpectrumLoc.T("FsrQuality4"), SpectrumLoc.T("FsrQuality5")],
            Math.Clamp(s.FsrQualityMode, 0, 5),
            idx =>
            {
                s.FsrQualityMode = idx;
                fsrQualDescTxt.Text = fsrQualDescs[Math.Clamp(idx, 0, 5)];
                ui.SaveAndApplySettings();
            });
        fsrQualPanel.Children.Add(fsrQual);
        fsrQualPanel.Children.Add(fsrQualDescTxt);
        AddSettingRow(0, "fsr quality mode sharpness", SpectrumLoc.T("SetFsrQuality"), SpectrumLoc.T("SetFsrQualitySub"), fsrQualPanel);

        AddSettingRow(0, "fsr sharpness slider", SpectrumLoc.T("SetFsrSharpness"), SpectrumLoc.T("SetFsrSharpnessSub"),
            CreateSliderWithValue(s.FsrSharpness, 0, 100, v => $"{(int)v}%", v =>
            {
                s.FsrSharpness = (int)Math.Round(v);
                ui.SaveAndApplySettings();
            }));

        // Frame Generation & 3D Depth
        AddSettingRow(0, "frame generation interpolation smooth 100fps", SpectrumLoc.T("SetFrameGen"), SpectrumLoc.T("SetFrameGenSub"),
            CreateToggle(s.FrameGeneration, val =>
            {
                s.FrameGeneration = val;
                ui.SaveAndApplySettings();
            }));

        var depthStrengthCtrl = CreateSliderWithValue(s.Depth3dStrength, 25, 100, v => $"{(int)v}%", v =>
        {
            s.Depth3dStrength = (int)Math.Round(v);
            ui.SaveAndApplySettings();
        });
        depthStrengthCtrl.IsEnabled = s.Depth3dMode != 0;
        depthStrengthCtrl.Opacity = s.Depth3dMode != 0 ? 1.0 : 0.48;

        var depthPanel = new StackPanel { Spacing = 6 };
        string[] depthDescs = [SpectrumLoc.T("Depth3dOffDesc"), SpectrumLoc.T("Depth3dParallaxDesc"), SpectrumLoc.T("Depth3dAnaglyphDesc"), SpectrumLoc.T("Depth3dSbsDesc")];
        var depthDescTxt = new TextBlock
        {
            Text = depthDescs[Math.Clamp(s.Depth3dMode, 0, 3)],
            FontSize = 11,
            Foreground = StormThemeBrushes.SecondaryText,
            TextWrapping = TextWrapping.Wrap
        };
        var depthCombo = CreateEnumCombo(
            [SpectrumLoc.T("Depth3dOff"), SpectrumLoc.T("Depth3dParallax"), SpectrumLoc.T("Depth3dAnaglyph"), SpectrumLoc.T("Depth3dSbs")],
            Math.Clamp(s.Depth3dMode, 0, 3),
            idx =>
            {
                s.Depth3dMode = idx;
                bool active = idx != 0;
                depthStrengthCtrl.IsEnabled = active;
                depthStrengthCtrl.Opacity = active ? 1.0 : 0.48;
                depthDescTxt.Text = depthDescs[Math.Clamp(idx, 0, 3)];
                ui.SaveAndApplySettings();
            });
        depthPanel.Children.Add(depthCombo);
        depthPanel.Children.Add(depthDescTxt);
        AddSettingRow(0, "3d depth parallax hologram anaglyph sbs", SpectrumLoc.T("SetDepth3d"), SpectrumLoc.T("SetDepth3dSub"), depthPanel);

        AddSettingRow(0, "3d depth strength intensity", SpectrumLoc.T("SetDepth3dStrength"), SpectrumLoc.T("SetDepth3dStrengthSub"), depthStrengthCtrl);

        var scaleCombo = CreateEnumCombo(
            [SpectrumLoc.T("ScaleFit"), SpectrumLoc.T("ScaleInteger"), SpectrumLoc.T("ScaleStretch")],
            (int)s.ScaleMode,
            idx =>
            {
                s.ScaleMode = (SpectrumScaleMode)idx;
                ui.SaveAndApplySettings();
            });
        AddSettingRow(0, "aspect ratio scale fit integer stretch", SpectrumLoc.T("SetScaleMode"), SpectrumLoc.T("SetScaleModeSub"), scaleCombo);

        AddSettingRow(0, "fps overlay counter hud", SpectrumLoc.T("SetShowFpsOverlay"), SpectrumLoc.T("SetShowFpsOverlaySub"),
            CreateToggle(ui.ShowFpsOverlay, val => ui.SetShowFpsOverlay(val)));

        AddSettingRow(0, "3d boot splash logo intro", SpectrumLoc.T("SetBootSplash"), SpectrumLoc.T("SetBootSplashSub"),
            CreateToggle(s.Show3DBootSplash, val =>
            {
                s.Show3DBootSplash = val;
                ui.SaveAndApplySettings();
            }));

        _enable3dShellTab0Toggle = CreateToggle(s.Enable3DConsoleShell, val =>
        {
            if (_suppressEnable3dShellToggle) return;
            s.Enable3DConsoleShell = val;
            SyncEnable3DShellToggles(val);
            ui.SaveSettings();
            ui.NotifySkinOrOverlayChanged();
        });
        AddSettingRow(0, "3d console shell skin bezel borderless", SpectrumLoc.T("SetEnable3DShell"), SpectrumLoc.T("SetEnable3DShellSub"), _enable3dShellTab0Toggle);

        bool isRuTv = string.Equals(SpectrumLoc.CurrentLanguage, "ru", StringComparison.OrdinalIgnoreCase);
        var tvModes = StormTvCalibrationModeHelper.AllModes;
        int tvSelIdx = Math.Max(0, Array.IndexOf(tvModes, StormTvCalibrationModeHelper.FromId(s.TvCalibrationMode)));
        var tvPanel = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 8 };
        var tvCombo = CreateEnumCombo(
            tvModes.Select(m => StormTvCalibrationModeHelper.GetDisplayName(m, isRuTv)).ToArray(),
            tvSelIdx,
            idx =>
            {
                var chosen = tvModes[Math.Clamp(idx, 0, tvModes.Length - 1)];
                s.TvCalibrationMode = StormTvCalibrationModeHelper.ToId(chosen);
                if (chosen == StormTvCalibrationMode.Off) s.TvCalibrationAsBackground = false;
                ui.SaveSettings();
            });
        var tvViewBtn = new Button { Content = SpectrumLoc.T("TvCalibOpenViewer"), Padding = new Thickness(12, 6) };
        tvViewBtn.Click += (_, _) =>
        {
            var win = new Window
            {
                Title = SpectrumLoc.T("TvCalibTitle"),
                Width = 960,
                Height = 720,
                WindowStartupLocation = WindowStartupLocation.CenterOwner,
                WindowState = WindowState.FullScreen,
            };
            win.Content = StormTvCalibrationControl.BuildFullscreenViewer(
                s.TvCalibrationMode,
                s.TvCalibrationAsBackground,
                isRuTv,
                m => { s.TvCalibrationMode = StormTvCalibrationModeHelper.ToId(m); ui.SaveSettings(); },
                (m, en) =>
                {
                    s.TvCalibrationMode = StormTvCalibrationModeHelper.ToId(m);
                    s.TvCalibrationAsBackground = en;
                    ui.SaveSettings();
                },
                () => win.Close());
            if (TopLevel.GetTopLevel(this) is Window owner) win.ShowDialog(owner);
            else win.Show();
        };
        tvPanel.Children.Add(tvCombo);
        tvPanel.Children.Add(tvViewBtn);
        AddSettingRow(0, "tv calibration test card white snow ueit tit 0249 smpte pm5544 ebu fubk indian head",
            SpectrumLoc.T("TvCalibTitle"),
            SpectrumLoc.T("TvCalibDesc"),
            tvPanel);
        AddSettingRow(0, "tv calibration background live",
            SpectrumLoc.T("TvCalibUseAsBg"),
            SpectrumLoc.T("TvCalibUseAsBgDesc"),
            CreateToggle(s.TvCalibrationAsBackground, val =>
            {
                s.TvCalibrationAsBackground = val;
                if (val && StormTvCalibrationModeHelper.FromId(s.TvCalibrationMode) == StormTvCalibrationMode.Off)
                {
                    s.TvCalibrationMode = "white_snow";
                }
                ui.SaveSettings();
            }));
    }

    private void SyncEnable3DShellToggles(bool value)
    {
        _suppressEnable3dShellToggle = true;
        try
        {
            if (_enable3dShellTab0Toggle != null && _enable3dShellTab0Toggle.IsChecked != value)
                _enable3dShellTab0Toggle.IsChecked = value;
            if (_enable3dShellTab3Toggle != null && _enable3dShellTab3Toggle.IsChecked != value)
                _enable3dShellTab3Toggle.IsChecked = value;
        }
        finally
        {
            _suppressEnable3dShellToggle = false;
        }
    }

    private static Control BuildSpectrumPalettePreview(StormPaletteMode mode)
    {
        Color[] swatches = mode switch
        {
            StormPaletteMode.MonoWhite => [Color.Parse("#0B0B0C"), Color.Parse("#2B2B2E"), Color.Parse("#55555B"), Color.Parse("#808087"), Color.Parse("#A8A8B0"), Color.Parse("#C8C8D0"), Color.Parse("#E4E4EA"), Color.Parse("#FFFFFF")],
            StormPaletteMode.MonoGreen => [Color.Parse("#041408"), Color.Parse("#0B3014"), Color.Parse("#145222"), Color.Parse("#1F7A32"), Color.Parse("#2BA644"), Color.Parse("#3ED15A"), Color.Parse("#6AE87D"), Color.Parse("#A6FFB5")],
            StormPaletteMode.MonoAmber => [Color.Parse("#160B02"), Color.Parse("#361B04"), Color.Parse("#592D08"), Color.Parse("#80430C"), Color.Parse("#AD5D10"), Color.Parse("#DB7B14"), Color.Parse("#F59E0B"), Color.Parse("#FDE68A")],
            StormPaletteMode.PalComposite => [Color.Parse("#000000"), Color.Parse("#0919BD"), Color.Parse("#C41A18"), Color.Parse("#BA1BC4"), Color.Parse("#18B924"), Color.Parse("#1ABFC4"), Color.Parse("#CEC81E"), Color.Parse("#DEDEDE")],
            _ => [Color.Parse("#000000"), Color.Parse("#0000D7"), Color.Parse("#D70000"), Color.Parse("#D700D7"), Color.Parse("#00D700"), Color.Parse("#00D7D7"), Color.Parse("#D7D700"), Color.Parse("#D7D7D7")],
        };

        var row = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 4 };
        foreach (var c in swatches)
        {
            row.Children.Add(new Border
            {
                Width = 22,
                Height = 12,
                CornerRadius = new CornerRadius(3),
                Background = new SolidColorBrush(c),
                BorderBrush = new SolidColorBrush(Color.FromArgb(60, 255, 255, 255)),
                BorderThickness = new Thickness(1)
            });
        }
        return row;
    }

    // =========================================================================
    // Tab 1: Audio & Sound Chips
    // =========================================================================
    private void BuildTab1Audio(bool searchMode)
    {
        var ui = StormSpectrumUiState.Instance;
        var s = ui.Settings;

        if (!searchMode)
            AddSectionHeading(1, SpectrumLoc.T("SetSectionAudioTitle"), SpectrumLoc.T("SetSectionAudioSub"));

        AddSettingRow(1, "enable sound mute audio output", SpectrumLoc.T("SetEnableSound"), SpectrumLoc.T("SetEnableSoundSub"),
            CreateToggle(!s.AudioMuted, val =>
            {
                s.AudioMuted = !val;
                ui.SaveAndApplySettings();
            }));

        AddSettingRow(1, "master volume gain", SpectrumLoc.T("SetMasterVol"), SpectrumLoc.T("SetMasterVolSub"),
            CreateSliderWithValue(s.MasterVolume * 100, 0, 200, v => $"{(int)v}%", v =>
            {
                s.MasterVolume = (float)(v / 100.0);
                ui.SaveAndApplySettings();
            }));

        AddSettingRow(1, "beeper ula speaker volume", SpectrumLoc.T("SetBeeperVol"), SpectrumLoc.T("SetBeeperVolSub"),
            CreateSliderWithValue(s.BeeperVolume * 100, 0, 200, v => $"{(int)v}%", v =>
            {
                s.BeeperVolume = (float)(v / 100.0);
                ui.SaveAndApplySettings();
            }));

        var ayVolControl = CreateSliderWithValue(s.AyVolume * 100, 0, 200, v => $"{(int)v}%", v =>
        {
            s.AyVolume = (float)(v / 100.0);
            ui.SaveAndApplySettings();
        });
        ayVolControl.IsEnabled = s.AyEnabled;
        ayVolControl.Opacity = s.AyEnabled ? 1.0 : 0.48;

        var stereoCombo = CreateEnumCombo(
            ["ABC Stereo", "ACB Stereo", "Mono Center"],
            (int)s.AyStereoMode,
            idx =>
            {
                s.AyStereoMode = (StormAyStereoMode)idx;
                ui.SaveAndApplySettings();
            });
        stereoCombo.IsEnabled = s.AyEnabled;
        stereoCombo.Opacity = s.AyEnabled ? 1.0 : 0.48;

        AddSettingRow(1, "ay psg chip music volume", SpectrumLoc.T("SetAyVol"), SpectrumLoc.T("SetAyVolSub"), ayVolControl);

        AddSettingRow(1, "ay-3-8912 psg sound chip", SpectrumLoc.T("SetAyEnabled"), SpectrumLoc.T("SetAyEnabledSub"),
            CreateToggle(s.AyEnabled, val =>
            {
                s.AyEnabled = val;
                ayVolControl.IsEnabled = val;
                ayVolControl.Opacity = val ? 1.0 : 0.48;
                stereoCombo.IsEnabled = val;
                stereoCombo.Opacity = val ? 1.0 : 0.48;
                ui.SaveAndApplySettings();
            }));

        AddSettingRow(1, "turbosound dual ay fm 6 channel", SpectrumLoc.T("SetTurboSound"), SpectrumLoc.T("SetTurboSoundSub"),
            CreateToggle(s.TurboSoundEnabled, val =>
            {
                s.TurboSoundEnabled = val;
                ui.SaveAndApplySettings();
            }));

        AddSettingRow(1, "covox dac 8bit sample audio", SpectrumLoc.T("SetCovox"), SpectrumLoc.T("SetCovoxSub"),
            CreateToggle(s.CovoxEnabled, val =>
            {
                s.CovoxEnabled = val;
                ui.SaveAndApplySettings();
            }));

        AddSettingRow(1, "stereo abc acb mono ay channel", SpectrumLoc.T("SetAyStereo"), SpectrumLoc.T("SetAyStereoSub"), stereoCombo);

        var hpCombo = CreateEnumCombo(
            ["None (Raw)", "Accurate DC Block", "Aggressive Warm"],
            (int)s.AudioHighpassMode,
            idx =>
            {
                s.AudioHighpassMode = (StormAudioHighpassMode)idx;
                ui.SaveAndApplySettings();
            });
        AddSettingRow(1, "highpass dc filter audio", SpectrumLoc.T("SetAudioHighpass"), SpectrumLoc.T("SetAudioHighpassSub"), hpCombo);

        var interpCombo = CreateEnumCombo(
            ["Nearest", "Linear", "Cubic Hermite"],
            (int)s.AudioInterpMode,
            idx =>
            {
                s.AudioInterpMode = (StormAudioInterpMode)idx;
                ui.SaveAndApplySettings();
            });
        AddSettingRow(1, "audio interpolation resampling hermite", SpectrumLoc.T("SetAudioInterp"), SpectrumLoc.T("SetAudioInterpSub"), interpCombo);

        AddSettingRow(1, "drc dynamic rate control sync audio", SpectrumLoc.T("SetDrc"), SpectrumLoc.T("SetDrcSub"),
            CreateToggle(s.DynamicRateControl, val =>
            {
                s.DynamicRateControl = val;
                ui.SaveAndApplySettings();
            }));

        bool isRuAud = string.Equals(SpectrumLoc.CurrentLanguage, "ru", StringComparison.OrdinalIgnoreCase);
        var panoValText = new TextBlock
        {
            Text = s.AudioStereoPanorama <= 0 ? SpectrumLoc.T("TvCalibOff") : $"{s.AudioStereoPanorama} / 12",
            FontSize = 12,
            VerticalAlignment = VerticalAlignment.Center,
            MinWidth = 78,
            Foreground = StormThemeBrushes.PrimaryText,
        };
        var panoSlider = new Slider
        {
            Minimum = 0,
            Maximum = 12,
            Value = Math.Clamp(s.AudioStereoPanorama, 0, 12),
            Width = 170,
            TickFrequency = 1,
            IsSnapToTickEnabled = true,
            VerticalAlignment = VerticalAlignment.Center,
        };
        panoSlider.PropertyChanged += (_, ev) =>
        {
            if (ev.Property == Slider.ValueProperty)
            {
                int lv = Math.Clamp((int)Math.Round(panoSlider.Value), 0, 12);
                s.AudioStereoPanorama = lv;
                panoValText.Text = lv <= 0 ? SpectrumLoc.T("TvCalibOff") : $"{lv} / 12";
                ui.SaveAndApplySettings();
            }
        };
        var panoRow = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 10, Children = { panoSlider, panoValText } };
        AddSettingRow(1, "stereo panorama width bass anchor dsp",
            SpectrumLoc.T("AudStereoPanoramaTitle"),
            SpectrumLoc.T("AudStereoPanoramaDesc"),
            panoRow);

        AddSettingRow(1, "ui tactile click sound feedback", SpectrumLoc.T("SetUiTactileAudio"), SpectrumLoc.T("SetUiTactileAudioSub"),
            CreateToggle(s.UiTactileAudioEnabled, val =>
            {
                s.UiTactileAudioEnabled = val;
                AuroraTactileFeedbackService.Instance.Enabled = val;
                ui.SaveAndApplySettings();
            }));
    }

    // =========================================================================
    // Tab 2: Controls, Joystick & Keyboard Mapping
    // =========================================================================
    private void BuildTab2Input(bool searchMode)
    {
        var ui = StormSpectrumUiState.Instance;
        var s = ui.Settings;

        if (!searchMode)
            AddSectionHeading(2, SpectrumLoc.T("SetSectionInputTitle"), SpectrumLoc.T("SetSectionInputSub"));

        var joyCombo = CreateEnumCombo(
            [
                SpectrumLoc.T("JoyModeAutoAdapt"),
                "Kempston (Port 31)",
                "Sinclair 1 (6-0)",
                "Sinclair 2 (1-5)",
                "Cursor (5-0)",
                "QAOP + Space",
                "Z/X + K/M + Enter",
                "Fuller Box",
                "MegaDrive 3-Button"
            ],
            Math.Clamp((int)s.JoystickMode, 0, 8),
            idx =>
            {
                s.JoystickMode = (StormJoystickMode)idx;
                s.JoystickType = SpectrumGameControlDb.SchemeForMode(s.JoystickMode)?.HardwareJoystick ?? StormJoystickType.Kempston;
                ui.SaveAndApplySettings();
            });
        AddSettingRow(2, "joystick auto adapt kempston sinclair cursor qaop fuller", SpectrumLoc.T("SetJoystickType"), SpectrumLoc.T("SetJoystickTypeSub"), joyCombo);

        AddSettingRow(2, "custom macro button bar overlay", SpectrumLoc.T("SetShowMacroBar"), SpectrumLoc.T("SetShowMacroBarSub"),
            CreateToggle(s.ShowCustomMacroBar, val =>
            {
                s.ShowCustomMacroBar = val;
                ui.SaveAndApplySettings();
                ui.NotifySkinOrOverlayChanged();
            }));

        AddSettingRow(2, "physical keyboard passthrough zx keys", SpectrumLoc.T("SetPhysKeyPassthrough"), SpectrumLoc.T("SetPhysKeyPassthroughSub"),
            CreateToggle(s.PhysicalKeyboardPassthrough, val =>
            {
                s.PhysicalKeyboardPassthrough = val;
                ui.SaveAndApplySettings();
            }));

        AddSettingRow(2, "show touch controls overlay disable", SpectrumLoc.T("SetShowTouchControls"), SpectrumLoc.T("SetShowTouchControlsSub"),
            CreateToggle(s.ShowTouchControls, val =>
            {
                s.ShowTouchControls = val;
                ui.SaveAndApplySettings();
                ui.NotifySkinOrOverlayChanged();
            }));

        AddSettingRow(2, "hide touch controls gamepad connected xinput", SpectrumLoc.T("SetHideTouchOnGamepad"), SpectrumLoc.T("SetHideTouchOnGamepadSub"),
            CreateToggle(s.HideTouchOnGamepad, val =>
            {
                s.HideTouchOnGamepad = val;
                ui.SaveAndApplySettings();
                ui.NotifySkinOrOverlayChanged();
            }));

        var ffModeCombo = CreateEnumCombo(
            [SpectrumLoc.T("FastForwardToggle"), SpectrumLoc.T("FastForwardHold")],
            string.Equals(s.FastForwardMode, "hold", StringComparison.OrdinalIgnoreCase) ? 1 : 0,
            idx =>
            {
                s.FastForwardMode = idx == 1 ? "hold" : "toggle";
                ui.SaveAndApplySettings();
            });
        AddSettingRow(2, "fast forward mode hold toggle", SpectrumLoc.T("SetFastForwardMode"), SpectrumLoc.T("SetFastForwardModeSub"), ffModeCombo);

        AddSettingRow(2, "fast forward speed multiplier", SpectrumLoc.T("SetFastForwardMult"), SpectrumLoc.T("SetFastForwardMultSub"),
            CreateSliderWithValue(s.FastForwardMultiplier, 1.5, 8.0, v => $"{v:F1}x", v =>
            {
                s.FastForwardMultiplier = (float)Math.Round(v, 1);
                ui.SaveAndApplySettings();
            }));

        AddSettingRow(2, "rewind speed multiplier", SpectrumLoc.T("SetRewindSpeed"), SpectrumLoc.T("SetRewindSpeedSub"),
            CreateSliderWithValue(s.RewindSpeedMultiplier, 0.5, 4.0, v => $"{v:F1}x", v =>
            {
                s.RewindSpeedMultiplier = (float)Math.Clamp(Math.Round(v, 1), 0.5, 4.0);
                ui.SaveAndApplySettings();
            }));

        AddSettingRow(0, "lock screen view position scale", SpectrumLoc.T("SetScreenViewLocked"), SpectrumLoc.T("SetScreenViewLockedSub"),
            CreateToggle(s.ScreenViewLocked, val =>
            {
                s.ScreenViewLocked = val;
                ui.SaveAndApplySettings();
            }));

        AddSettingRow(2, "virtual keyboard on-screen overlay", SpectrumLoc.T("SetVirtKeyboardDefault"), SpectrumLoc.T("SetVirtKeyboardDefaultSub"),
            CreateToggle(s.VirtualKeyboardVisible, val =>
            {
                s.VirtualKeyboardVisible = val;
                ui.SaveAndApplySettings();
            }));

        // XInput Gamepad Status (Player 1 & Player 2) + Swap + Rumble
        var xiStack = new StackPanel { Spacing = 8 };
        _xinputProbe.PollRawState(0, out _);
        _xinputProbe.PollRawState(1, out _);
        var playersGrid = new Grid { ColumnDefinitions = new ColumnDefinitions("*,*"), ColumnSpacing = 8 };
        Border BuildPlayerBadgeCard(string title, string statusText, Color accent, bool isConn) => new()
        {
            Padding = new Thickness(10, 7),
            CornerRadius = new CornerRadius(9),
            Background = new SolidColorBrush(Color.FromArgb((byte)(isConn ? 36 : 16), accent.R, accent.G, accent.B)),
            BorderBrush = new SolidColorBrush(Color.FromArgb((byte)(isConn ? 185 : 70), accent.R, accent.G, accent.B)),
            BorderThickness = new Thickness(1),
            Child = new StackPanel
            {
                Spacing = 2,
                Children =
                {
                    new TextBlock { Text = title, FontSize = 11.5, FontWeight = FontWeight.Black, Foreground = new SolidColorBrush(accent) },
                    new TextBlock { Text = statusText, FontSize = 10.5, Foreground = StormThemeBrushes.SecondaryText, TextWrapping = TextWrapping.Wrap }
                }
            }
        };
        int p1Slot = s.SwapPlayers ? 1 : 0;
        int p2Slot = s.SwapPlayers ? 0 : 1;
        bool p1Conn = _xinputProbe.IsPlayerConnected((uint)p1Slot);
        bool p2Conn = _xinputProbe.IsPlayerConnected((uint)p2Slot);
        var p1Card = BuildPlayerBadgeCard(
            SpectrumLoc.T("Player1Label"),
            p1Conn ? SpectrumLoc.T("XInputConnected") : SpectrumLoc.T("XInputWaiting"),
            Color.Parse("#00E5FF"),
            p1Conn);
        var p2Card = BuildPlayerBadgeCard(
            SpectrumLoc.T("Player2Label"),
            p2Conn ? SpectrumLoc.T("XInputP2Connected") : SpectrumLoc.T("XInputP2Waiting"),
            Color.Parse("#22C55E"),
            p2Conn);
        playersGrid.Children.Add(p1Card);
        playersGrid.Children.Add(p2Card);
        Grid.SetColumn(p2Card, 1);
        xiStack.Children.Add(playersGrid);

        _xinputReadout = new TextBlock
        {
            Text = GetXInputStatusText(),
            FontSize = 11.5,
            FontWeight = FontWeight.SemiBold,
            Foreground = StormThemeBrushes.SecondaryText
        };
        xiStack.Children.Add(_xinputReadout);

        var swapPlayersBtn = CreateActionButton(
            SpectrumLoc.T("GamepadSwapPlayers"),
            s.SwapPlayers ? Color.Parse("#22C55E") : Color.Parse("#00E5FF"),
            () =>
            {
                s.SwapPlayers = !s.SwapPlayers;
                ui.SaveAndApplySettings();
                RebuildCurrentTabContent();
            });
        var rumbleRow = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 10 };
        rumbleRow.Children.Add(swapPlayersBtn);
        rumbleRow.Children.Add(new TextBlock
        {
            Text = SpectrumLoc.T("SetXInputRumble"),
            FontSize = 12,
            Foreground = StormThemeBrushes.SecondaryText,
            VerticalAlignment = VerticalAlignment.Center
        });
        rumbleRow.Children.Add(CreateToggle(s.RumbleToXInput, val =>
        {
            s.RumbleToXInput = val;
            ui.SaveAndApplySettings();
        }));
        xiStack.Children.Add(rumbleRow);
        AddSettingRow(2, "xinput xbox gamepad controller player 1 player 2 swap rumble", SpectrumLoc.T("SetXInputCard"), SpectrumLoc.T("SetXInputCardSub"), xiStack);

        AddSettingRow(2, "gamepad stick deadzone threshold sensitivity", SpectrumLoc.T("SetGamepadDeadzone"), SpectrumLoc.T("SetGamepadDeadzoneSub"),
            CreateSliderWithValue(s.GamepadDeadzonePercent, 5, 45, v => $"{(int)Math.Round(v)}%", v =>
            {
                s.GamepadDeadzonePercent = Math.Clamp((int)Math.Round(v), 5, 45);
                ui.SaveAndApplySettings();
            }));

        // Key Bindings Grid (3D keycaps)
        var bindPanel = new StackPanel { Spacing = 8 };
        _captureHintText = new TextBlock
        {
            Text = _capturingBindingKey != null
                ? SpectrumLoc.Format("SetPressAnyKeyFmt", _capturingBindingKey)
                : SpectrumLoc.T("SetClickKeyToRebind"),
            FontSize = 11.5,
            Foreground = _capturingBindingKey != null ? new SolidColorBrush(Color.Parse("#FACC15")) : StormThemeBrushes.SecondaryText
        };
        bindPanel.Children.Add(_captureHintText);

        var wrap = new WrapPanel { Orientation = Orientation.Horizontal };
        (string Key, string Label)[] actions =
        [
            ("JoyUp", SpectrumLoc.T("BindUp")),
            ("JoyDown", SpectrumLoc.T("BindDown")),
            ("JoyLeft", SpectrumLoc.T("BindLeft")),
            ("JoyRight", SpectrumLoc.T("BindRight")),
            ("JoyFire1", SpectrumLoc.T("BindFire1")),
            ("JoyFire2", SpectrumLoc.T("BindFire2")),
            ("FastForward", SpectrumLoc.T("BindFastForward")),
            ("Rewind", SpectrumLoc.T("BindRewind")),
            ("QuickSave", SpectrumLoc.T("BindQuickSave")),
            ("QuickLoad", SpectrumLoc.T("BindQuickLoad")),
            ("ToggleKeyboard", SpectrumLoc.T("BindToggleKeyboard")),
            ("TapePlayStop", SpectrumLoc.T("BindTapePlayStop")),
            ("HoldFastForward", SpectrumLoc.T("BindHoldFastForward")),
            ("OpenMenu", SpectrumLoc.T("BindOpenMenu")),
        ];

        foreach (var (keyId, label) in actions)
        {
            string current = s.KeyBindings.TryGetValue(keyId, out string? v) ? v : "-";
            bool capturing = _capturingBindingKey == keyId;

            var capCard = new Border
            {
                Margin = new Thickness(0, 0, 8, 8),
                Padding = new Thickness(10, 7),
                CornerRadius = new CornerRadius(9),
                Background = capturing
                    ? new SolidColorBrush(Color.FromArgb(45, 250, 204, 21))
                    : StormThemeBrushes.RowSurface,
                BorderBrush = capturing
                    ? new SolidColorBrush(Color.Parse("#FACC15"))
                    : StormThemeBrushes.SubtleBorder,
                BorderThickness = new Thickness(1, 1, 1, 3),
                Cursor = new Cursor(StandardCursorType.Hand),
                Child = new StackPanel
                {
                    Orientation = Orientation.Horizontal,
                    Spacing = 8,
                    Children =
                    {
                        new TextBlock
                        {
                            Text = label,
                            FontSize = 11.5,
                            Foreground = StormThemeBrushes.SecondaryText,
                            VerticalAlignment = VerticalAlignment.Center
                        },
                        new Border
                        {
                            Padding = new Thickness(7, 2),
                            CornerRadius = new CornerRadius(6),
                            Background = StormThemeBrushes.CardSurface,
                            BorderBrush = StormThemeBrushes.SubtleBorder,
                            BorderThickness = new Thickness(1),
                            Child = new TextBlock
                            {
                                Text = capturing ? "..." : current,
                                FontSize = 11.5,
                                FontWeight = FontWeight.Bold,
                                FontFamily = new FontFamily("Consolas, monospace"),
                                Foreground = StormThemeBrushes.PrimaryText
                            }
                        }
                    }
                }
            };
            string k = keyId;
            capCard.PointerPressed += (_, _) =>
            {
                _capturingBindingKey = k;
                RebuildCurrentTabContent();
                this.Focus();
            };
            wrap.Children.Add(capCard);
        }
        bindPanel.Children.Add(wrap);

        var resetBindBtn = CreateActionButton(SpectrumLoc.T("SetResetBindings"), Color.Parse("#64748B"), () =>
        {
            var fresh = new SpectrumAppSettings();
            s.KeyBindings = new Dictionary<string, string>(fresh.KeyBindings, StringComparer.OrdinalIgnoreCase);
            _capturingBindingKey = null;
            ui.SaveAndApplySettings();
            RebuildCurrentTabContent();
        });
        bindPanel.Children.Add(resetBindBtn);

        AddSettingRow(2, "keybindings keycap mapping joystick fire fast forward rewind quicksave", SpectrumLoc.T("SetKeyBindings"), SpectrumLoc.T("SetKeyBindingsSub"), bindPanel);

        // Gamepad Hotkeys (XInput)
        var gpPanel = new StackPanel { Spacing = 8 };
        gpPanel.Children.Add(new TextBlock
        {
            Text = _capturingXInputKey != null
                ? SpectrumLoc.T("SetXinputPressWait")
                : SpectrumLoc.T("SetXinputHotkeysSub"),
            FontSize = 11.5,
            Foreground = _capturingXInputKey != null ? new SolidColorBrush(Color.Parse("#FACC15")) : StormThemeBrushes.SecondaryText,
            TextWrapping = TextWrapping.Wrap
        });

        var gpWrap = new WrapPanel { Orientation = Orientation.Horizontal };
        (string Key, string Label)[] gpActions =
        [
            ("FastForward", SpectrumLoc.T("BindFastForward")),
            ("HoldFastForward", SpectrumLoc.T("BindHoldFastForward")),
            ("Rewind", SpectrumLoc.T("BindRewind")),
            ("QuickSave", SpectrumLoc.T("BindQuickSave")),
            ("QuickLoad", SpectrumLoc.T("BindQuickLoad")),
            ("ToggleKeyboard", SpectrumLoc.T("BindToggleKeyboard")),
            ("TapePlayStop", SpectrumLoc.T("BindTapePlayStop")),
            ("OpenMenu", SpectrumLoc.T("BindOpenMenu")),
        ];
        s.XInputHotkeyBindings ??= SpectrumAppSettings.CreateDefaultXInputHotkeyBindings();
        foreach (var (gpKey, gpLabel) in gpActions)
        {
            string rawTok = s.XInputHotkeyBindings.TryGetValue(gpKey, out string? tv) ? tv : string.Empty;
            string dispTok = XInputGamepadService.FormatTokenLabel(rawTok);
            bool capturingGp = _capturingXInputKey == gpKey;

            var cardRow = new StackPanel
            {
                Orientation = Orientation.Horizontal,
                Spacing = 8,
                Children =
                {
                    new TextBlock
                    {
                        Text = gpLabel,
                        FontSize = 11.5,
                        Foreground = StormThemeBrushes.SecondaryText,
                        VerticalAlignment = VerticalAlignment.Center
                    },
                    new Border
                    {
                        Padding = new Thickness(7, 2),
                        CornerRadius = new CornerRadius(6),
                        Background = StormThemeBrushes.CardSurface,
                        BorderBrush = StormThemeBrushes.SubtleBorder,
                        BorderThickness = new Thickness(1),
                        Child = new TextBlock
                        {
                            Text = capturingGp ? "..." : dispTok,
                            FontSize = 11.5,
                            FontWeight = FontWeight.Bold,
                            FontFamily = new FontFamily("Consolas, monospace"),
                            Foreground = StormThemeBrushes.PrimaryText
                        }
                    }
                }
            };

            if (!string.IsNullOrWhiteSpace(rawTok) && !capturingGp)
            {
                var clrB = new Button
                {
                    Content = "X",
                    Width = 22,
                    Height = 22,
                    Padding = new Thickness(0),
                    FontSize = 10,
                    FontWeight = FontWeight.Bold,
                    CornerRadius = new CornerRadius(5),
                    VerticalContentAlignment = VerticalAlignment.Center,
                    HorizontalContentAlignment = HorizontalAlignment.Center
                };
                string kCopy = gpKey;
                clrB.Click += (_, ev) =>
                {
                    ev.Handled = true;
                    s.XInputHotkeyBindings[kCopy] = string.Empty;
                    ui.SaveAndApplySettings();
                    RebuildCurrentTabContent();
                };
                cardRow.Children.Add(clrB);
            }

            var gpCard = new Border
            {
                Margin = new Thickness(0, 0, 8, 8),
                Padding = new Thickness(10, 7),
                CornerRadius = new CornerRadius(9),
                Background = capturingGp
                    ? new SolidColorBrush(Color.FromArgb(45, 250, 204, 21))
                    : StormThemeBrushes.RowSurface,
                BorderBrush = capturingGp
                    ? new SolidColorBrush(Color.Parse("#FACC15"))
                    : StormThemeBrushes.SubtleBorder,
                BorderThickness = new Thickness(1, 1, 1, 3),
                Cursor = new Cursor(StandardCursorType.Hand),
                Child = cardRow
            };
            string kGp = gpKey;
            gpCard.PointerPressed += (_, _) =>
            {
                _capturingBindingKey = null;
                StartXInputCapture(kGp);
                RebuildCurrentTabContent();
                this.Focus();
            };
            gpWrap.Children.Add(gpCard);
        }
        gpPanel.Children.Add(gpWrap);

        var clearGpBtn = CreateActionButton(SpectrumLoc.T("ClearXinputHotkeys"), Color.Parse("#64748B"), () =>
        {
            StopXInputCapture();
            s.XInputHotkeyBindings = SpectrumAppSettings.CreateDefaultXInputHotkeyBindings();
            ui.SaveAndApplySettings();
            RebuildCurrentTabContent();
        });
        gpPanel.Children.Add(clearGpBtn);

        AddSettingRow(2, "xinput gamepad controller stick trigger hotkeys rewind quicksave", SpectrumLoc.T("SetXinputHotkeysTitle"), SpectrumLoc.T("SetXinputHotkeysSub"), gpPanel);

        // Saved Control Profiles
        var profPanel = new StackPanel { Spacing = 8 };
        var profInputRow = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto"), ColumnSpacing = 8 };
        var profNameBox = new TextBox { PlaceholderText = SpectrumLoc.T("CtrlProfileNameHint"), Height = 32 };
        var saveProfBtn = CreateActionButton(SpectrumLoc.T("CtrlProfileSaveCurrentBtn"), Color.Parse("#10B981"), () =>
        {
            string pName = string.IsNullOrWhiteSpace(profNameBox.Text) ? $"Profile {s.SavedControlProfiles.Count + 1}" : profNameBox.Text.Trim();
            s.SavedControlProfiles.Add(new SavedControlProfile
            {
                Name = pName,
                JoystickMode = s.JoystickMode,
                KeyBindings = new Dictionary<string, string>(s.KeyBindings, StringComparer.OrdinalIgnoreCase),
                CustomButtons = []
            });
            ui.SaveAndApplySettings();
            RebuildCurrentTabContent();
        });
        profInputRow.Children.Add(profNameBox);
        profInputRow.Children.Add(saveProfBtn);
        Grid.SetColumn(saveProfBtn, 1);
        profPanel.Children.Add(profInputRow);

        if (s.SavedControlProfiles.Count == 0)
        {
            profPanel.Children.Add(new TextBlock { Text = SpectrumLoc.T("CtrlProfilesEmpty"), FontSize = 11, Foreground = StormThemeBrushes.SecondaryText });
        }
        else
        {
            foreach (var profItem in s.SavedControlProfiles.ToList())
            {
                var pCopy = profItem;
                var row = new Border
                {
                    Padding = new Thickness(10, 6),
                    CornerRadius = new CornerRadius(8),
                    Background = StormThemeBrushes.RowSurface,
                    BorderBrush = StormThemeBrushes.SubtleBorder,
                    BorderThickness = new Thickness(1)
                };
                var rg = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto,Auto"), ColumnSpacing = 8 };
                rg.Children.Add(new TextBlock
                {
                    Text = $"{pCopy.Name} ({pCopy.JoystickMode}, {pCopy.CustomButtons.Count} btn)",
                    FontSize = 11.5,
                    FontWeight = FontWeight.SemiBold,
                    Foreground = StormThemeBrushes.PrimaryText,
                    VerticalAlignment = VerticalAlignment.Center
                });
                var applyB = CreateActionButton(SpectrumLoc.T("CtrlProfileApplyBtn"), Color.Parse("#38BDF8"), () =>
                {
                    s.JoystickMode = pCopy.JoystickMode;
                    if (pCopy.KeyBindings.Count > 0)
                        s.KeyBindings = new Dictionary<string, string>(pCopy.KeyBindings, StringComparer.OrdinalIgnoreCase);
                    ui.SaveAndApplySettings();
                    RebuildCurrentTabContent();
                });
                var delB = CreateActionButton(SpectrumLoc.T("BtnRemove"), Color.Parse("#EF4444"), () =>
                {
                    s.SavedControlProfiles.RemoveAll(x => x.Id == pCopy.Id);
                    ui.SaveAndApplySettings();
                    RebuildCurrentTabContent();
                });
                rg.Children.Add(applyB);
                Grid.SetColumn(applyB, 1);
                rg.Children.Add(delB);
                Grid.SetColumn(delB, 2);
                row.Child = rg;
                profPanel.Children.Add(row);
            }
        }
        AddSettingRow(2, "control profiles saved bindings macro preset", SpectrumLoc.T("CtrlProfilesTitle"), SpectrumLoc.T("CtrlProfilesSub"), profPanel);
    }

    private void StartXInputCapture(string actionKey)
    {
        _capturingXInputKey = actionKey;
        _xinputProbe.PollRawState(out _xinputCapturePrev);
        if (_xinputCaptureTimer == null)
        {
            _xinputCaptureTimer = new DispatcherTimer { Interval = TimeSpan.FromMilliseconds(25) };
            _xinputCaptureTimer.Tick += (_, _) =>
            {
                if (string.IsNullOrEmpty(_capturingXInputKey))
                {
                    _xinputCaptureTimer?.Stop();
                    return;
                }
                if (!_xinputProbe.PollRawState(out var cur)) return;
                string? tok = XInputGamepadService.DetectTriggeredToken(in cur, in _xinputCapturePrev);
                _xinputCapturePrev = cur;
                if (tok != null)
                {
                    var st = StormSpectrumUiState.Instance.Settings;
                    st.XInputHotkeyBindings ??= SpectrumAppSettings.CreateDefaultXInputHotkeyBindings();
                    st.XInputHotkeyBindings[_capturingXInputKey] = tok;
                    StopXInputCapture();
                    StormSpectrumUiState.Instance.SaveAndApplySettings();
                    RebuildCurrentTabContent();
                }
            };
        }
        _xinputCaptureTimer.Start();
    }

    private void StopXInputCapture()
    {
        _xinputCaptureTimer?.Stop();
        _capturingXInputKey = null;
    }

    private void OnSettingsKeyDown(object? sender, KeyEventArgs e)
    {
        if (!string.IsNullOrEmpty(_capturingXInputKey))
        {
            e.Handled = true;
            if (e.Key == Key.Escape)
            {
                StopXInputCapture();
                RebuildCurrentTabContent();
            }
            return;
        }
        if (string.IsNullOrEmpty(_capturingBindingKey)) return;
        e.Handled = true;
        if (e.Key != Key.Escape)
        {
            StormSpectrumUiState.Instance.Settings.KeyBindings[_capturingBindingKey] = e.Key.ToString();
            StormSpectrumUiState.Instance.SaveAndApplySettings();
        }
        _capturingBindingKey = null;
        RebuildCurrentTabContent();
    }

    private string GetXInputStatusText()
    {
        if (!_xinputProbe.IsSupported)
            return SpectrumLoc.T("XInputUnavailable");
        _xinputProbe.PollJoystickMask(out _, out _);
        return _xinputProbe.IsConnected
            ? SpectrumLoc.T("XInputConnected")
            : SpectrumLoc.T("XInputWaiting");
    }

    // =========================================================================
    // Tab 3: 3D Skins & Overlays
    // =========================================================================
    private void BuildTab3Skins(bool searchMode)
    {
        var ui = StormSpectrumUiState.Instance;
        var s = ui.Settings;

        if (!searchMode)
            AddSectionHeading(3, SpectrumLoc.T("SetSectionSkinsTitle"), SpectrumLoc.T("SetSectionSkinsSub"));

        _enable3dShellTab3Toggle = CreateToggle(s.Enable3DConsoleShell, val =>
        {
            if (_suppressEnable3dShellToggle) return;
            s.Enable3DConsoleShell = val;
            SyncEnable3DShellToggles(val);
            ui.SaveSettings();
            ui.NotifySkinOrOverlayChanged();
        });
        AddSettingRow(3, "3d console shell skin bezel borderless", SpectrumLoc.T("SetEnable3DShell"), SpectrumLoc.T("SetEnable3DShellSub"), _enable3dShellTab3Toggle);

        var openGalleryBtn = new AuroraVolumetricButton
        {
            IsHero = true,
            Height = 36,
            Padding = new Thickness(16, 0),
            Content = new TextBlock
            {
                Text = SpectrumLoc.T("SetOpenSkinsGallery"),
                FontSize = 12.5,
                FontWeight = FontWeight.Bold,
                Foreground = Brushes.White
            }
        };
        openGalleryBtn.Click += (_, _) => ui.NavigateTo(NavSectionKind.SkinsAndOverlays);
        AddSettingRow(3, "3d skins gallery 34 studio console", SpectrumLoc.T("SetSkinsGalleryHero"), SpectrumLoc.T("SetSkinsGalleryHeroSub"), openGalleryBtn);

        AddSettingRow(3, "night dimming brightness skin bezel", SpectrumLoc.T("SkinsNightDimming"), SpectrumLoc.T("SetNightDimSub"),
            CreateToggle(s.SkinNightDimming, val =>
            {
                s.SkinNightDimming = val;
                ui.SaveAndApplySettings();
                ui.NotifySkinOrOverlayChanged();
            }));

        AddSettingRow(3, "tape deck overlay cassette player", SpectrumLoc.T("SetTapeOverlayDefault"), SpectrumLoc.T("SetTapeOverlayDefaultSub"),
            CreateToggle(s.TapeDeckOverlayVisible, val =>
            {
                s.TapeDeckOverlayVisible = val;
                ui.SaveAndApplySettings();
            }));

        // Per-System Profile selector (10 systems) + 3D Skin dropdown for that selected system
        _selectedSkinSystem ??= s.ActiveSystem;
        var systems = SpectrumSystems.All;
        int sysSelIdx = 0;
        for (int i = 0; i < systems.Count; i++)
        {
            if (systems[i].System == _selectedSkinSystem.Value)
            {
                sysSelIdx = i;
                break;
            }
        }

        bool suppressSkinChange = false;
        var skinCombo = new ComboBox
        {
            MinWidth = 230,
            HorizontalAlignment = HorizontalAlignment.Stretch
        };

        void PopulateSkinComboForSystem(StormSpectrumSystem targetSys)
        {
            suppressSkinChange = true;
            try
            {
                var palettes = SpectrumConsoleSkinRenderer.GetPalettesForSystem(targetSys);
                SpectrumConsoleSkin currentSkin = s.GetSkinForSystem(targetSys);
                int selIdx = 0;
                for (int i = 0; i < palettes.Count; i++)
                {
                    if (palettes[i].Skin == currentSkin)
                    {
                        selIdx = i + 1;
                        break;
                    }
                }
                var options = new List<string> { SpectrumLoc.T("SkinNone") };
                options.AddRange(palettes.Select(sk => sk.DisplayName));
                options.Add(SpectrumLoc.T("SkinCatCustomBezel"));
                if (currentSkin == SpectrumConsoleSkin.CustomBezel)
                {
                    selIdx = options.Count - 1;
                }
                skinCombo.ItemsSource = options.ToArray();
                skinCombo.SelectedIndex = Math.Clamp(selIdx, 0, Math.Max(0, options.Count - 1));
            }
            finally
            {
                suppressSkinChange = false;
            }
        }

        PopulateSkinComboForSystem(_selectedSkinSystem.Value);
        skinCombo.SelectionChanged += (_, _) =>
        {
            if (suppressSkinChange || skinCombo.SelectedIndex < 0) return;
            var targetSys = _selectedSkinSystem ?? s.ActiveSystem;
            var palettes = SpectrumConsoleSkinRenderer.GetPalettesForSystem(targetSys);
            int idx = skinCombo.SelectedIndex;
            SpectrumConsoleSkin nextSkin = idx <= 0
                ? SpectrumConsoleSkin.None
                : (idx - 1 < palettes.Count ? palettes[idx - 1].Skin : SpectrumConsoleSkin.CustomBezel);
            s.SetSkinForSystem(targetSys, nextSkin);
            s.Enable3DConsoleShell = nextSkin != SpectrumConsoleSkin.None;
            SyncEnable3DShellToggles(s.Enable3DConsoleShell);
            ui.SaveSettings();
            ui.NotifySkinOrOverlayChanged();
        };

        var profileSystemCombo = new ComboBox
        {
            ItemsSource = systems.Select(x => new DropdownOptionItem(x.DisplayName, StormDropdownIcons.GetPlatformIconFile(x.System))).ToArray(),
            ItemTemplate = StormDropdownIcons.ItemTemplate,
            SelectedIndex = Math.Clamp(sysSelIdx, 0, Math.Max(0, systems.Count - 1)),
            MinWidth = 230,
            HorizontalAlignment = HorizontalAlignment.Stretch
        };
        profileSystemCombo.SelectionChanged += (_, _) =>
        {
            if (profileSystemCombo.SelectedIndex < 0) return;
            _selectedSkinSystem = systems[profileSystemCombo.SelectedIndex].System;
            PopulateSkinComboForSystem(_selectedSkinSystem.Value);
        };

        AddSettingRow(
            3,
            "system profile selector 10 platforms zx spectrum next pentagon scorpion atm zx80 zx81 ql sam coupe jupiter ace",
            SpectrumLoc.T("SetTab3ProfileSystem"),
            SpectrumLoc.T("SetTab3ProfileSystemSub"),
            profileSystemCombo);

        AddSettingRow(
            3,
            "3d skin chassis shell console",
            SpectrumLoc.T("SetTab3SelectedSkin"),
            SpectrumLoc.T("SetTab3SelectedSkinSub"),
            skinCombo);

        var bezelImportPanel = new StackPanel { Spacing = 8 };
        var bBtnRow = new WrapPanel { Orientation = Orientation.Horizontal };
        var bLandBtn = CreateActionButton(SpectrumLoc.T("BezelImportLandscapeBtn"), Color.Parse("#06B6D4"), () => _ = PickAndImportTab3BezelAsync(true));
        bLandBtn.Margin = new Thickness(0, 0, 8, 4);
        var bPortBtn = CreateActionButton(SpectrumLoc.T("BezelImportPortraitBtn"), Color.Parse("#8B5CF6"), () => _ = PickAndImportTab3BezelAsync(false));
        bPortBtn.Margin = new Thickness(0, 0, 8, 4);
        var bResetBtn = CreateActionButton(SpectrumLoc.T("BezelResetCustomBtn"), Color.Parse("#EF4444"), () =>
        {
            var targetSys = _selectedSkinSystem ?? s.ActiveSystem;
            SpectrumConsoleSkinRenderer.ClearCustomBezel(targetSys, true, s);
            SpectrumConsoleSkinRenderer.ClearCustomBezel(targetSys, false, s);
            if (s.GetSkinForSystem(targetSys) == SpectrumConsoleSkin.CustomBezel)
                s.SetSkinForSystem(targetSys, SpectrumConsoleSkinRenderer.GetStudioHardwareBezelFor(targetSys));
            ui.SaveSettings();
            ui.NotifySkinOrOverlayChanged();
            RebuildCurrentTabContent();
        });
        bBtnRow.Children.Add(bLandBtn);
        bBtnRow.Children.Add(bPortBtn);
        bBtnRow.Children.Add(bResetBtn);
        bezelImportPanel.Children.Add(bBtnRow);
        var activeSys3 = _selectedSkinSystem ?? s.ActiveSystem;
        string? lPath3 = s.GetCustomBezelPath(activeSys3, true);
        string? pPath3 = s.GetCustomBezelPath(activeSys3, false);
        bezelImportPanel.Children.Add(new TextBlock
        {
            Text = $"{SpectrumLoc.T("BezelLandscapeStatus")}: {(lPath3 != null ? Path.GetFileName(lPath3) : SpectrumLoc.T("CommonNone"))}  |  {SpectrumLoc.T("BezelPortraitStatus")}: {(pPath3 != null ? Path.GetFileName(pPath3) : SpectrumLoc.T("CommonNone"))}",
            FontSize = 11,
            Foreground = StormThemeBrushes.SecondaryText,
            TextWrapping = TextWrapping.Wrap
        });
        AddSettingRow(3, "custom bezel png webp import landscape portrait", SpectrumLoc.T("BezelCustomHeader"), SpectrumLoc.T("BezelCustomSub"), bezelImportPanel);
    }

    // =========================================================================
    // Tab 4: STORM CORE, STORM COMPILER & Library Folders
    // =========================================================================
    private void BuildTab4CompilerBios(bool searchMode)
    {
        var ui = StormSpectrumUiState.Instance;
        var s = ui.Settings;

        if (!searchMode)
            AddSectionHeading(4, SpectrumLoc.T("SetSectionCompilerTitle"), SpectrumLoc.T("SetSectionCompilerSub"));

        // Group 1: STORM CORE & STORM COMPILER
        if (!searchMode)
            AddGroupHeader(4, SpectrumLoc.T("SetGroupCoreCompiler"), SpectrumLoc.T("SetGroupCoreCompilerSub"));

        // STORM COMPILER 5-Profile Selector + Live Description & Telemetry
        var jitPanel = new StackPanel { Spacing = 6 };
        string[] jitProfiles = StormCompilerProfiles.All;
        string[] jitDescs =
        [
            SpectrumLoc.T("CompilerProfileAutoDesc"),
            SpectrumLoc.T("CompilerProfileCompatibilityDesc"),
            SpectrumLoc.T("CompilerProfileBalancedDesc"),
            SpectrumLoc.T("CompilerProfilePerformanceDesc"),
            SpectrumLoc.T("CompilerProfileUltraDesc")
        ];
        int curJitProfileIdx = Array.IndexOf(jitProfiles, StormCompilerProfiles.Normalize(s.CompilerProfile));
        if (curJitProfileIdx < 0) curJitProfileIdx = 0;
        var jitDescTxt = new TextBlock
        {
            Text = jitDescs[curJitProfileIdx],
            FontSize = 11,
            Foreground = StormThemeBrushes.SecondaryText,
            TextWrapping = TextWrapping.Wrap
        };
        var jitCombo = CreateEnumCombo(
            [
                SpectrumLoc.T("CompilerProfileAuto"),
                SpectrumLoc.T("CompilerProfileCompatibility"),
                SpectrumLoc.T("CompilerProfileBalanced"),
                SpectrumLoc.T("CompilerProfilePerformance"),
                SpectrumLoc.T("CompilerProfileUltra")
            ],
            curJitProfileIdx,
            idx =>
            {
                int safeIdx = Math.Clamp(idx, 0, jitProfiles.Length - 1);
                s.CompilerProfile = jitProfiles[safeIdx];
                s.CompilerProfileExplicit = true;
                s.JitMode = StormCompilerProfiles.ToJitMode(s.CompilerProfile);
                jitDescTxt.Text = jitDescs[safeIdx];
                ui.SaveAndApplySettings();
                UpdateLiveTelemetry();
            });
        jitPanel.Children.Add(jitCombo);
        jitPanel.Children.Add(jitDescTxt);
        _jitModeReadout = new TextBlock
        {
            Text = SpectrumLoc.Format("SetJitCurrentFmt", FormatJitModeName(StormSpectrum.Core.Configuration.StormCompilerProfiles.ToJitMode(s.CompilerProfile))),
            FontSize = 11.5,
            FontWeight = FontWeight.SemiBold,
            Foreground = new SolidColorBrush(Color.Parse("#38BDF8"))
        };
        _jitStatsReadout = new TextBlock
        {
            Text = SpectrumLoc.T("SetJitIdleReadout"),
            FontSize = 11,
            FontFamily = new FontFamily("Consolas, monospace"),
            Foreground = StormThemeBrushes.SecondaryText
        };
        jitPanel.Children.Add(_jitModeReadout);
        jitPanel.Children.Add(_jitStatsReadout);
        AddSettingRow(4, "storm core storm compiler storm turbo jit z80 z80n cpu interpreter superblock telemetry", SpectrumLoc.T("JitModeCompiler"), SpectrumLoc.T("SetJitModeSub"), jitPanel);

        // CPU Turbo MHz + Live Description
        int[] turboValues = [0, 7, 14, 28, 56];
        int turboIdx = Math.Max(0, Array.IndexOf(turboValues, s.CpuTurboMhz));
        string[] turboDescs =
        [
            SpectrumLoc.T("CpuTurboNativeDesc"),
            SpectrumLoc.T("CpuTurbo7Desc"),
            SpectrumLoc.T("CpuTurbo14Desc"),
            SpectrumLoc.T("CpuTurbo28Desc"),
            SpectrumLoc.T("CpuTurbo56Desc")
        ];
        var turboPanel = new StackPanel { Spacing = 6 };
        var turboDescTxt = new TextBlock
        {
            Text = turboDescs[Math.Clamp(turboIdx, 0, 4)],
            FontSize = 11,
            Foreground = StormThemeBrushes.SecondaryText,
            TextWrapping = TextWrapping.Wrap
        };
        var turboCombo = CreateEnumCombo(
            [
                SpectrumLoc.T("CpuTurboNative"),
                SpectrumLoc.T("CpuTurbo7"),
                SpectrumLoc.T("CpuTurbo14"),
                SpectrumLoc.T("CpuTurbo28"),
                SpectrumLoc.T("CpuTurbo56")
            ],
            turboIdx,
            idx =>
            {
                s.CpuTurboMhz = turboValues[idx];
                turboDescTxt.Text = turboDescs[Math.Clamp(idx, 0, 4)];
                ui.SaveAndApplySettings();
            });
        turboPanel.Children.Add(turboCombo);
        turboPanel.Children.Add(turboDescTxt);
        AddSettingRow(4, "cpu turbo mhz clock speed 7 14 28 56", SpectrumLoc.T("SetCpuTurbo"), SpectrumLoc.T("SetCpuTurboSub"), turboPanel);

        // Optimization Profile + Live Description
        string[] optDescs =
        [
            SpectrumLoc.T("OptLiteDesc"),
            SpectrumLoc.T("OptBalancedDesc"),
            SpectrumLoc.T("OptPerformanceDesc"),
            SpectrumLoc.T("OptAccuracyDesc")
        ];
        var optPanel = new StackPanel { Spacing = 6 };
        var optDescTxt = new TextBlock
        {
            Text = optDescs[Math.Clamp((int)s.OptimizationProfile, 0, 3)],
            FontSize = 11,
            Foreground = StormThemeBrushes.SecondaryText,
            TextWrapping = TextWrapping.Wrap
        };
        var optCombo = CreateEnumCombo(
            [
                SpectrumLoc.T("OptLite"),
                SpectrumLoc.T("OptBalanced"),
                SpectrumLoc.T("OptPerformance"),
                SpectrumLoc.T("OptAccuracy")
            ],
            (int)s.OptimizationProfile,
            idx =>
            {
                s.OptimizationProfile = (StormOptimizationProfile)idx;
                optDescTxt.Text = optDescs[Math.Clamp(idx, 0, 3)];
                ui.SaveAndApplySettings();
            });
        optPanel.Children.Add(optCombo);
        optPanel.Children.Add(optDescTxt);
        AddSettingRow(4, "optimization profile lite balanced performance accuracy", SpectrumLoc.T("SetOptProfile"), SpectrumLoc.T("SetOptProfileSub"), optPanel);

        // Rewind + Fast Forward
        AddSettingRow(4, "rewind time travel buffer", SpectrumLoc.T("SetRewindEnabled"), SpectrumLoc.T("SetRewindEnabledSub"),
            CreateToggle(s.RewindEnabled, val =>
            {
                s.RewindEnabled = val;
                ui.SaveAndApplySettings();
            }));

        // Group 2: Machine & Tape Deck
        if (!searchMode)
            AddGroupHeader(4, SpectrumLoc.T("SetGroupMachineTape"), SpectrumLoc.T("SetGroupMachineTapeSub"));

        var systemsList = SpectrumSystems.All;
        int sysIdx = 0;
        for (int i = 0; i < systemsList.Count; i++)
        {
            if (systemsList[i].System == s.ActiveSystem) { sysIdx = i; break; }
        }
        var sysCombo = new ComboBox
        {
            ItemsSource = systemsList.Select(x => new DropdownOptionItem($"{x.DisplayName} ({x.EngineName})", StormDropdownIcons.GetPlatformIconFile(x.System))).ToArray(),
            ItemTemplate = StormDropdownIcons.ItemTemplate,
            SelectedIndex = Math.Clamp(sysIdx, 0, Math.Max(0, systemsList.Count - 1)),
            MinWidth = 230,
            HorizontalAlignment = HorizontalAlignment.Stretch
        };
        sysCombo.SelectionChanged += (_, _) =>
        {
            if (sysCombo.SelectedIndex < 0) return;
            s.ActiveSystem = systemsList[sysCombo.SelectedIndex].System;
            s.ActiveSubmodel = SpectrumSystems.GetDefaultSubmodel(s.ActiveSystem);
            ui.SaveAndApplySettings();
            RebuildCurrentTabContent();
        };
        AddSettingRow(4, "system machine zx spectrum pentagon scorpion sam coupe ql jupiter ace", SpectrumLoc.T("SetActiveSystem"), SpectrumLoc.T("SetActiveSystemSub"), sysCombo);

        var submodels = SpectrumSystems.Get(s.ActiveSystem).Submodels;
        int subIdx = 0;
        for (int i = 0; i < submodels.Length; i++)
        {
            if (submodels[i].Model == s.ActiveSubmodel) { subIdx = i; break; }
        }
        if (submodels.Length > 0)
        {
            var subCombo = CreateEnumCombo(
                submodels.Select(m => m.DisplayName).ToArray(),
                subIdx,
                idx =>
                {
                    s.ActiveSubmodel = submodels[idx].Model;
                    ui.SaveAndApplySettings();
                });
            AddSettingRow(4, "submodel hardware machine revision 48k 128k plus3", SpectrumLoc.T("SetSubmodel"), SpectrumLoc.T("SetSubmodelSub"), subCombo);
        }

        // Tape Automation
        AddSettingRow(4, "tape fast load flash trap", SpectrumLoc.T("SetTapeFastLoad"), SpectrumLoc.T("SetTapeFastLoadSub"),
            CreateToggle(s.TapeFastLoad, val =>
            {
                s.TapeFastLoad = val;
                ui.SaveAndApplySettings();
            }));

        AddSettingRow(4, "tape auto play motor", SpectrumLoc.T("SetTapeAutoPlay"), SpectrumLoc.T("SetTapeAutoPlaySub"),
            CreateToggle(s.TapeAutoPlay, val =>
            {
                s.TapeAutoPlay = val;
                ui.SaveAndApplySettings();
            }));

        // Group 3: BIOS & Library
        if (!searchMode)
            AddGroupHeader(4, SpectrumLoc.T("SetGroupBiosLibrary"), SpectrumLoc.T("SetGroupBiosLibrarySub"));

        // BIOS Directory
        var biosPanel = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 8 };
        biosPanel.Children.Add(new TextBlock
        {
            Text = string.IsNullOrWhiteSpace(s.BiosDir) ? StormSpectrumPaths.BiosDirectory : s.BiosDir,
            FontSize = 11.5,
            Foreground = StormThemeBrushes.SecondaryText,
            VerticalAlignment = VerticalAlignment.Center,
            MaxWidth = 280,
            TextTrimming = TextTrimming.CharacterEllipsis
        });
        biosPanel.Children.Add(CreateActionButton(SpectrumLoc.T("BtnBrowse"), GetActiveAccent(), async () =>
        {
            var top = TopLevel.GetTopLevel(this);
            if (top?.StorageProvider == null) return;
            var picked = await top.StorageProvider.OpenFolderPickerAsync(new FolderPickerOpenOptions { AllowMultiple = false });
            if (picked.Count > 0 && picked[0].TryGetLocalPath() is string dir)
            {
                s.BiosDir = dir;
                ui.SaveAndApplySettings();
                RebuildCurrentTabContent();
            }
        }));
        AddSettingRow(4, "bios rom firmware folder directory", SpectrumLoc.T("SetBiosDir"), SpectrumLoc.T("SetBiosDirSub"), biosPanel);

        // ROM Folders + Rescan
        var romDirsPanel = new StackPanel { Spacing = 8 };
        if (s.RomDirectories.Count == 0)
        {
            romDirsPanel.Children.Add(new TextBlock
            {
                Text = SpectrumLoc.T("SetNoCustomRomDirs"),
                FontSize = 11.5,
                Foreground = StormThemeBrushes.SecondaryText
            });
        }
        else
        {
            foreach (string dir in s.RomDirectories.ToList())
            {
                var row = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto"), ColumnSpacing = 8 };
                row.Children.Add(new TextBlock
                {
                    Text = dir,
                    FontSize = 11.5,
                    Foreground = StormThemeBrushes.PrimaryText,
                    VerticalAlignment = VerticalAlignment.Center,
                    TextTrimming = TextTrimming.CharacterEllipsis
                });
                string dCopy = dir;
                var rmBtn = CreateActionButton(SpectrumLoc.T("BtnRemove"), Color.Parse("#EF4444"), () =>
                {
                    s.RomDirectories.Remove(dCopy);
                    ui.SaveAndApplySettings();
                    _ = ui.RescanLibraryAsync();
                    RebuildCurrentTabContent();
                });
                row.Children.Add(rmBtn);
                Grid.SetColumn(rmBtn, 1);
                romDirsPanel.Children.Add(row);
            }
        }

        var romBtnRow = new WrapPanel { Orientation = Orientation.Horizontal };
        var addRomBtn = CreateActionButton(SpectrumLoc.T("BtnAddRomFolder"), GetActiveAccent(), async () =>
        {
            var top = TopLevel.GetTopLevel(this);
            if (top?.StorageProvider == null) return;
            var picked = await top.StorageProvider.OpenFolderPickerAsync(new FolderPickerOpenOptions { AllowMultiple = false });
            if (picked.Count > 0 && picked[0].TryGetLocalPath() is string dir && !s.RomDirectories.Contains(dir, StringComparer.OrdinalIgnoreCase))
            {
                s.RomDirectories.Add(dir);
                ui.SaveAndApplySettings();
                await ui.RescanLibraryAsync();
                RebuildCurrentTabContent();
            }
        });
        addRomBtn.Margin = new Thickness(0, 0, 8, 6);
        var rescanBtn = CreateActionButton(SpectrumLoc.T("BtnRescanLibrary"), Color.Parse("#10B981"), () => _ = ui.RescanLibraryAsync());
        rescanBtn.Margin = new Thickness(0, 0, 8, 6);
        romBtnRow.Children.Add(addRomBtn);
        romBtnRow.Children.Add(rescanBtn);
        romDirsPanel.Children.Add(romBtnRow);
        AddSettingRow(4, "rom directories folders library scan games", SpectrumLoc.T("SetRomDirs"), SpectrumLoc.T("SetRomDirsSub"), romDirsPanel);

        // STORM GAMES WORLD Direct Play
        AddSettingRow(
            4,
            "sgw storm games world direct play cloud stream catalog",
            SpectrumLoc.T("SgwDirectPlayToggle"),
            SpectrumLoc.T("SgwDirectPlayDesc"),
            CreateToggle(s.SgwDirectPlayEnabled, val => ui.SetSgwDirectPlayEnabled(val)));

        // Boxart & Badges
        var coverToggles = new StackPanel { Spacing = 8 };
        coverToggles.Children.Add(CreateInlineCheck(SpectrumLoc.T("SetAutoFetchCovers"), s.AutoFetchCovers, v => { s.AutoFetchCovers = v; ui.SaveAndApplySettings(); }));
        coverToggles.Children.Add(CreateInlineCheck(SpectrumLoc.T("SetShowLibretroCovers"), s.ShowLibretroCovers, v => { s.ShowLibretroCovers = v; ui.SaveAndApplySettings(); }));
        coverToggles.Children.Add(CreateInlineCheck(SpectrumLoc.T("SetShowRaCovers"), s.ShowRaCovers, v => { s.ShowRaCovers = v; ui.SaveAndApplySettings(); }));
        coverToggles.Children.Add(CreateInlineCheck(SpectrumLoc.T("SetShowPlatformBadge"), s.ShowPlatformBadge, v => { s.ShowPlatformBadge = v; ui.SaveAndApplySettings(); }));
        coverToggles.Children.Add(CreateInlineCheck(SpectrumLoc.T("SetShowRegionBadge"), s.ShowRegionBadge, v => { s.ShowRegionBadge = v; ui.SaveAndApplySettings(); }));
        coverToggles.Children.Add(CreateInlineCheck(SpectrumLoc.T("SetShowHardwareBadges"), s.ShowHardwareBadges, v => { s.ShowHardwareBadges = v; ui.SaveAndApplySettings(); }));
        coverToggles.Children.Add(CreateInlineCheck(SpectrumLoc.T("SetShowRaBadge"), s.ShowRaBadge, v => { s.ShowRaBadge = v; ui.SaveAndApplySettings(); }));
        coverToggles.Children.Add(CreateActionButton(SpectrumLoc.T("BtnClearCoverCache"), Color.Parse("#64748B"), () =>
        {
            try
            {
                if (Directory.Exists(StormSpectrumPaths.CoversDirectory))
                {
                    foreach (string f in Directory.EnumerateFiles(StormSpectrumPaths.CoversDirectory))
                        File.Delete(f);
                }
                _ = ui.RescanLibraryAsync();
            }
            catch { }
        }));
        AddSettingRow(4, "covers boxart badges libretro retroachievements mod platform", SpectrumLoc.T("SetCoversBadges"), SpectrumLoc.T("SetCoversBadgesSub"), coverToggles);

        AddSettingRow(4, "cover card size width grid 152 256", SpectrumLoc.T("SetCoverSize"), SpectrumLoc.T("SetCoverSizeSub"),
            CreateSliderWithValue(s.CoverCardSize, 152, 256, v => SpectrumLoc.Format("SetCoverSizeFmt", (int)Math.Round(v)), v =>
            {
                s.CoverCardSize = Math.Clamp((int)Math.Round(v), 152, 256);
                ui.SaveAndApplySettings();
            }));
    }

    // =========================================================================
    // Tab 5: RetroAchievements
    // =========================================================================
    private void BuildTab5RetroAchievements(bool searchMode)
    {
        var ui = StormSpectrumUiState.Instance;
        var s = ui.Settings;
        var ra = ui.RetroAchievements;

        if (!searchMode)
            AddSectionHeading(5, "RetroAchievements", SpectrumLoc.T("SetSectionRaSub"));

        // Account Login & Profile Card
        var authPanel = new StackPanel { Spacing = 8 };
        _raProfileBanner = new TextBlock
        {
            Text = ra.IsLoggedIn
                ? SpectrumLoc.Format("RaSignedInBannerFmt", s.RetroAchievementsUsername, s.RetroAchievementsPoints, s.RetroAchievementsSoftcorePoints, s.RetroAchievementsRank)
                : SpectrumLoc.T("RaNotSignedIn"),
            FontSize = 12,
            FontWeight = FontWeight.SemiBold,
            Foreground = ra.IsLoggedIn ? new SolidColorBrush(Color.Parse("#FBBF24")) : StormThemeBrushes.SecondaryText,
            TextWrapping = TextWrapping.Wrap
        };
        authPanel.Children.Add(_raProfileBanner);

        var userBox = new TextBox { PlaceholderText = SpectrumLoc.T("RaUsernameWatermark"), Text = s.RetroAchievementsUsername, Width = 220 };
        var passBox = new TextBox { PlaceholderText = SpectrumLoc.T("RaPasswordOrTokenWatermark"), PasswordChar = '*', Width = 220 };
        _raStatusLabel = new TextBlock { FontSize = 11.5, Foreground = StormThemeBrushes.SecondaryText, TextWrapping = TextWrapping.Wrap };

        var btnRow = new WrapPanel { Orientation = Orientation.Horizontal };
        var loginBtn = CreateActionButton(SpectrumLoc.T("RaBtnSignIn"), Color.Parse("#F59E0B"), async () =>
        {
            _raStatusLabel.Text = SpectrumLoc.T("RaConnecting");
            var (ok, msg) = await ra.LoginAsync(userBox.Text?.Trim() ?? string.Empty, passBox.Text ?? string.Empty);
            if (ok)
            {
                s.RetroAchievementsUsername = ra.Username;
                s.RetroAchievementsToken = ra.Token;
                ui.SaveAndApplySettings();
                RebuildCurrentTabContent();
            }
            else
            {
                _raStatusLabel.Text = msg;
                _raStatusLabel.Foreground = new SolidColorBrush(Color.Parse("#EF4444"));
            }
        });
        loginBtn.Margin = new Thickness(0, 0, 8, 6);

        var testBtn = CreateActionButton(SpectrumLoc.T("RaBtnTest"), Color.Parse("#38BDF8"), async () =>
        {
            var (ok, pingMs, msg) = await ra.TestConnectionAsync();
            _raStatusLabel.Text = ok ? $"{msg} ({pingMs} ms)" : msg;
            _raStatusLabel.Foreground = new SolidColorBrush(ok ? Color.Parse("#10B981") : Color.Parse("#EF4444"));
        });
        testBtn.Margin = new Thickness(0, 0, 8, 6);

        var logoutBtn = CreateActionButton(SpectrumLoc.T("RaBtnSignOut"), Color.Parse("#EF4444"), () =>
        {
            ra.Logout();
            s.RetroAchievementsUsername = string.Empty;
            s.RetroAchievementsToken = string.Empty;
            s.RetroAchievementsPoints = 0;
            s.RetroAchievementsSoftcorePoints = 0;
            s.RetroAchievementsRank = 0;
            ui.SaveAndApplySettings();
            RebuildCurrentTabContent();
        });
        logoutBtn.Margin = new Thickness(0, 0, 8, 6);

        var inputRow = new WrapPanel { Orientation = Orientation.Horizontal };
        userBox.Margin = new Thickness(0, 0, 8, 6);
        passBox.Margin = new Thickness(0, 0, 8, 6);
        inputRow.Children.Add(userBox);
        inputRow.Children.Add(passBox);
        btnRow.Children.Add(loginBtn);
        btnRow.Children.Add(testBtn);
        if (ra.IsLoggedIn) btnRow.Children.Add(logoutBtn);

        authPanel.Children.Add(inputRow);
        authPanel.Children.Add(btnRow);
        authPanel.Children.Add(_raStatusLabel);
        AddSettingRow(5, "retroachievements login token account username password", SpectrumLoc.T("RaAccountTitle"), SpectrumLoc.T("RaAccountSub"), authPanel);

        // Hardcore Mode with in-game confirmation banner
        var hcPanel = new StackPanel { Spacing = 8 };
        var hcToggle = CreateToggle(s.RetroAchievementsHardcoreMode, val =>
        {
            if (ui.Emulator.IsRunning && val && !ui.Emulator.IsHardcoreMode)
            {
                if (_hardcoreConfirmCard != null) _hardcoreConfirmCard.IsVisible = true;
                return;
            }
            ui.SetHardcoreModeFromUi(val);
            RebuildCurrentTabContent();
        });
        hcPanel.Children.Add(hcToggle);

        _hardcoreConfirmCard = CreateWarningBanner(
            SpectrumLoc.T("RaHardcoreResetConfirm"),
            Color.Parse("#F59E0B"),
            SpectrumLoc.T("RaHardcoreResetBtn"),
            () =>
            {
                ui.SetHardcoreModeFromUi(true);
                RebuildCurrentTabContent();
            });
        _hardcoreConfirmCard.IsVisible = false;
        hcPanel.Children.Add(_hardcoreConfirmCard);

        AddSettingRow(5, "hardcore mode softcore 2x points cheats rewind disabled", SpectrumLoc.T("RaHardcoreMode"), SpectrumLoc.T("RaHardcoreModeSub"), hcPanel);

        AddSettingRow(5, "retroachievements enable", SpectrumLoc.T("RaEnableSystem"), SpectrumLoc.T("RaEnableSystemSub"),
            CreateToggle(s.RetroAchievementsEnabled, v => { s.RetroAchievementsEnabled = v; ui.SaveAndApplySettings(); }));

        AddSettingRow(5, "rich presence status", SpectrumLoc.T("RaRichPresence"), SpectrumLoc.T("RaRichPresenceSub"),
            CreateToggle(s.RetroAchievementsRichPresence, v => { s.RetroAchievementsRichPresence = v; ui.SaveAndApplySettings(); }));

        AddSettingRow(5, "unofficial achievements", SpectrumLoc.T("RaUnofficial"), SpectrumLoc.T("RaUnofficialSub"),
            CreateToggle(s.RetroAchievementsUnofficial, v => { s.RetroAchievementsUnofficial = v; ui.SaveAndApplySettings(); }));

        AddSettingRow(5, "encore mode replay", SpectrumLoc.T("RaEncore"), SpectrumLoc.T("RaEncoreSub"),
            CreateToggle(s.RetroAchievementsEncoreMode, v => { s.RetroAchievementsEncoreMode = v; ui.SaveAndApplySettings(); }));

        AddSettingRow(5, "notifications popups leaderboards challenge indicators", SpectrumLoc.T("RaPopupsAndBoards"), SpectrumLoc.T("RaPopupsAndBoardsSub"),
            new StackPanel
            {
                Spacing = 6,
                Children =
                {
                    CreateInlineCheck(SpectrumLoc.T("RaNotifications"), s.RetroAchievementsNotifications, v => { s.RetroAchievementsNotifications = v; ui.SaveAndApplySettings(); }),
                    CreateInlineCheck(SpectrumLoc.T("RaLeaderboards"), s.RetroAchievementsLeaderboards, v => { s.RetroAchievementsLeaderboards = v; ui.SaveAndApplySettings(); }),
                    CreateInlineCheck(SpectrumLoc.T("RaLbPopups"), s.RetroAchievementsShowLeaderboardPopups, v => { s.RetroAchievementsShowLeaderboardPopups = v; ui.SaveAndApplySettings(); }),
                    CreateInlineCheck(SpectrumLoc.T("RaProgressIndicators"), s.RetroAchievementsProgressIndicators, v => { s.RetroAchievementsProgressIndicators = v; ui.SaveAndApplySettings(); }),
                    CreateInlineCheck(SpectrumLoc.T("RaChallengeIndicators"), s.RetroAchievementsChallengeIndicators, v => { s.RetroAchievementsChallengeIndicators = v; ui.SaveAndApplySettings(); }),
                }
            });
    }

    // =========================================================================
    // Tab 6: Themes, 11 Languages, Dual-Mirror Updates & Close-to-Tray
    // =========================================================================
    private void BuildTab6Themes(bool searchMode)
    {
        var ui = StormSpectrumUiState.Instance;
        var s = ui.Settings;

        if (!searchMode)
            AddSectionHeading(6, SpectrumLoc.T("SetSectionThemesTitle"), SpectrumLoc.T("SetSectionThemesSub"));

        // 9 STORM DS Themes in 3-column UniformGrid
        var themeGrid = new UniformGrid { Columns = 3, Margin = new Thickness(0, 2, 0, 2) };
        foreach (var t in AuroraThemeManager.Instance.GetAvailableThemes())
        {
            bool active = string.Equals(AuroraThemeManager.Instance.CurrentTheme.Id, t.Id, StringComparison.OrdinalIgnoreCase);
            var card = new Border
            {
                Margin = new Thickness(0, 0, 8, 8),
                Padding = new Thickness(10, 8),
                CornerRadius = new CornerRadius(10),
                Background = new SolidColorBrush(t.BackgroundColor),
                BorderBrush = active
                    ? new SolidColorBrush(GetActiveAccent())
                    : new SolidColorBrush(t.BorderColor),
                BorderThickness = new Thickness(active ? 2 : 1),
                Cursor = new Cursor(StandardCursorType.Hand),
                Child = new StackPanel
                {
                    Spacing = 4,
                    Children =
                    {
                        new StackPanel
                        {
                            Orientation = Orientation.Horizontal,
                            Spacing = 6,
                            Children =
                            {
                                new Border { Width = 14, Height = 14, CornerRadius = new CornerRadius(4), Background = new SolidColorBrush(t.CardColor), BorderBrush = new SolidColorBrush(t.DefaultAccentColor), BorderThickness = new Thickness(1.5) },
                                new TextBlock { Text = t.DisplayName, FontSize = 12, FontWeight = FontWeight.Bold, Foreground = new SolidColorBrush(t.TextPrimaryColor) }
                            }
                        },
                        new TextBlock { Text = SpectrumLoc.T(t.IsDark ? "ThemeToneDark" : "ThemeToneLight"), FontSize = 9.5, FontWeight = FontWeight.SemiBold, Foreground = new SolidColorBrush(t.TextSecondaryColor) }
                    }
                }
            };
            string themeId = t.Id;
            card.PointerPressed += (_, _) =>
            {
                s.Theme = themeId;
                AuroraThemeManager.Instance.ApplyTheme(themeId);
                ui.SaveAndApplySettings();
                RebuildCurrentTabContent();
            };
            themeGrid.Children.Add(card);
        }
        AddSettingRow(6, "theme appearance dark light midnight obsidian cobalt graphite sakura emerald daylight paper classic", SpectrumLoc.T("SetThemesGrid"), SpectrumLoc.T("SetThemesGridSub"), themeGrid);

        // 13 Accent Swatches (+ Default Theme Accent)
        var accentWrap = new WrapPanel { Orientation = Orientation.Horizontal };
        foreach (var accKind in Enum.GetValues<AuroraAccentKind>())
        {
            string accName = accKind.ToString();
            bool active = string.Equals(s.AccentName, accName, StringComparison.OrdinalIgnoreCase);
            var (accPrimary, _) = AuroraThemeManager.ResolveAccentColors(AuroraThemeManager.Instance.CurrentTheme, accKind);
            var pill = new Border
            {
                Margin = new Thickness(0, 0, 8, 8),
                Padding = new Thickness(10, 6),
                CornerRadius = new CornerRadius(10),
                Background = active ? new SolidColorBrush(Color.FromArgb(40, accPrimary.R, accPrimary.G, accPrimary.B)) : StormThemeBrushes.RowSurface,
                BorderBrush = active ? new SolidColorBrush(accPrimary) : StormThemeBrushes.SubtleBorder,
                BorderThickness = new Thickness(active ? 1.8 : 1),
                Cursor = new Cursor(StandardCursorType.Hand),
                Child = new StackPanel
                {
                    Orientation = Orientation.Horizontal,
                    Spacing = 6,
                    Children =
                    {
                        new Border { Width = 12, Height = 12, CornerRadius = new CornerRadius(6), Background = new SolidColorBrush(accPrimary) },
                        new TextBlock { Text = accName, FontSize = 11.5, FontWeight = active ? FontWeight.Bold : FontWeight.Medium, Foreground = StormThemeBrushes.PrimaryText }
                    }
                }
            };
            var kindCopy = accKind;
            pill.PointerPressed += (_, _) =>
            {
                s.AccentName = accName;
                AuroraThemeManager.Instance.ApplyTheme(AuroraThemeManager.Instance.CurrentTheme.Id, accentOverride: kindCopy);
                ui.SaveAndApplySettings();
                RebuildCurrentTabContent();
            };
            accentWrap.Children.Add(pill);
        }
        AddSettingRow(6, "accent color neon cyan emerald amber crimson violet", SpectrumLoc.T("SetAccents"), SpectrumLoc.T("SetAccentsSub"), accentWrap);

        // 10 Fonts + UI Scale
        var fontPanel = new StackPanel { Spacing = 8 };
        var fonts = Enum.GetValues<AuroraTypographyPreset>();
        int fontIdx = 0;
        for (int i = 0; i < fonts.Length; i++)
        {
            if (string.Equals(fonts[i].ToString(), s.TypographyName, StringComparison.OrdinalIgnoreCase)) { fontIdx = i; break; }
        }
        fontPanel.Children.Add(CreateEnumCombo(fonts.Select(f => f.ToString()).ToArray(), fontIdx, idx =>
        {
            s.TypographyName = fonts[idx].ToString();
            AuroraThemeManager.Instance.ApplyTheme(AuroraThemeManager.Instance.CurrentTheme.Id, typography: fonts[idx]);
            ui.SaveAndApplySettings();
        }));
        double scalePct = s.UiScaleFactor <= 0.1 ? 100.0 : s.UiScaleFactor * 100.0;
        fontPanel.Children.Add(CreateSliderWithValue(scalePct, 80, 150, v => $"{(int)v}%", v =>
        {
            s.UiScaleFactor = Math.Round(v / 100.0, 2);
            ui.SaveAndApplySettings();
            ui.NotifyUiScaleChanged();
        }));
        AddSettingRow(6, "typography font family ui scale zoom", SpectrumLoc.T("SetTypographyScale"), SpectrumLoc.T("SetTypographyScaleSub"), fontPanel);

        // 11 Localized Languages in UniformGrid Columns=4
        var langGrid = new UniformGrid { Columns = 4 };
        foreach (var lang in SpectrumLoc.SupportedLanguages)
        {
            bool active = string.Equals(SpectrumLoc.CurrentLanguage, lang.Code, StringComparison.OrdinalIgnoreCase);
            Color acc = GetActiveAccent();
            var btn = new Border
            {
                Margin = new Thickness(0, 0, 8, 8),
                Padding = new Thickness(10, 8),
                CornerRadius = new CornerRadius(10),
                Background = active ? new SolidColorBrush(Color.FromArgb(40, acc.R, acc.G, acc.B)) : StormThemeBrushes.RowSurface,
                BorderBrush = active ? new SolidColorBrush(acc) : StormThemeBrushes.SubtleBorder,
                BorderThickness = new Thickness(active ? 1.8 : 1),
                Cursor = new Cursor(StandardCursorType.Hand),
                Child = new TextBlock
                {
                    Text = lang.NativeName,
                    FontSize = 12,
                    FontWeight = active ? FontWeight.Bold : FontWeight.SemiBold,
                    Foreground = active ? StormThemeBrushes.PrimaryText : StormThemeBrushes.SecondaryText,
                    TextAlignment = TextAlignment.Center,
                    HorizontalAlignment = HorizontalAlignment.Center
                }
            };
            string langCode = lang.Code;
            btn.PointerPressed += (_, _) =>
            {
                s.Language = langCode;
                SpectrumLoc.CurrentLanguage = langCode;
                ui.SaveAndApplySettings();
            };
            langGrid.Children.Add(btn);
        }
        AddSettingRow(6, "language locale translation english russian japanese spanish", SpectrumLoc.T("SetLanguages"), SpectrumLoc.T("SetLanguagesSub"), langGrid);

        // Bordered Dual-Mirror Updates + Close-to-Tray Card
        int srcIdx = s.DefaultUpdateSource?.ToLowerInvariant() switch
        {
            "storm" => 1,
            "github" => 2,
            _ => 0,
        };
        var updateStack = new StackPanel { Spacing = 10 };
        var sourceCombo = CreateEnumCombo(
            [SpectrumLoc.T("UpdSourceAsk"), "STORM GAMES WORLD", "GitHub Releases"],
            srcIdx,
            idx =>
            {
                s.DefaultUpdateSource = idx switch { 1 => "storm", 2 => "github", _ => "ask" };
                ui.SaveAndApplySettings();
            });
        updateStack.Children.Add(sourceCombo);
        updateStack.Children.Add(CreateInlineCheck(SpectrumLoc.T("SetAutoCheckAppUpdates"), s.AutoCheckUpdates, v => { s.AutoCheckUpdates = v; ui.SaveAndApplySettings(); }));
        updateStack.Children.Add(CreateInlineCheck(SpectrumLoc.T("SetAutoCheckGameUpdates"), s.AutoCheckGameUpdates, v => { s.AutoCheckGameUpdates = v; ui.SaveAndApplySettings(); }));
        updateStack.Children.Add(CreateInlineCheck(SpectrumLoc.T("SetCloseToTray"), ui.CloseToTrayEnabled, v => ui.SetCloseToTrayEnabled(v)));
        updateStack.Children.Add(CreateActionButton(SpectrumLoc.T("UpdBtnCheckNow"), GetActiveAccent(), () => ui.RequestUpdateCheck()));

        var updateCard = new Border
        {
            Padding = new Thickness(14),
            CornerRadius = new CornerRadius(12),
            Background = StormThemeBrushes.CardSurface,
            BorderBrush = StormThemeBrushes.SubtleBorder,
            BorderThickness = new Thickness(1.2),
            Child = updateStack
        };
        AddSettingRow(6, "updates mirror github storm games world close to tray minimize", SpectrumLoc.T("SetUpdatesAndTray"), SpectrumLoc.T("SetUpdatesAndTraySub"), updateCard);

        // About & Licenses
        var aboutWrap = new WrapPanel { Orientation = Orientation.Horizontal };
        var ghBtn = CreateActionButton("GitHub (ReiKatari/STORM_SPECTRUM)", Color.Parse("#38BDF8"), () =>
            OpenUrlOrFile("https://github.com/ReiKatari/STORM_SPECTRUM"));
        ghBtn.Margin = new Thickness(0, 0, 8, 6);
        var privBtn = CreateActionButton(SpectrumLoc.T("BtnPrivacyPolicy"), Color.Parse("#64748B"), () =>
            OpenRepoDoc("PRIVACY_POLICY.md", "https://github.com/ReiKatari/STORM_SPECTRUM/blob/main/PRIVACY_POLICY.md"));
        privBtn.Margin = new Thickness(0, 0, 8, 6);
        var licBtn = CreateActionButton(SpectrumLoc.T("BtnThirdPartyLicenses"), Color.Parse("#64748B"), () =>
            OpenRepoDoc("THIRD_PARTY_LICENSES.md", "https://github.com/ReiKatari/STORM_SPECTRUM/blob/main/THIRD_PARTY_LICENSES.md"));
        licBtn.Margin = new Thickness(0, 0, 8, 6);
        aboutWrap.Children.Add(ghBtn);
        aboutWrap.Children.Add(privBtn);
        aboutWrap.Children.Add(licBtn);

        var aboutStack = new StackPanel { Spacing = 8 };
        aboutStack.Children.Add(new TextBlock
        {
            Text = $"{SpectrumLoc.T("GpuApiInfoLabel")}: {FormatGpuApiInfoText(s.GraphicsBackend)}",
            FontSize = 11.5,
            FontWeight = FontWeight.SemiBold,
            Foreground = new SolidColorBrush(Color.Parse("#38BDF8")),
            TextWrapping = TextWrapping.Wrap
        });
        aboutStack.Children.Add(aboutWrap);

        AddSettingRow(6, "about version 1.11.15 github license privacy gpu vulkan opengl", $"STORM SPECTRUM {SpectrumLoc.AppVersion}", SpectrumLoc.T("SetAboutSub"), aboutStack);
    }

    private void ShowProfilesModal()
    {
        var ui = StormSpectrumUiState.Instance;
        var s = ui.Settings;
        string profilesDir = Path.Combine(StormSpectrumPaths.ConfigDirectory, "profiles");
        Directory.CreateDirectory(profilesDir);

        var card = new AuroraGlassCard { Width = 540, Padding = new Thickness(20), SpotlightEnabled = true };
        var stack = new StackPanel { Spacing = 10 };
        stack.Children.Add(new StackPanel
        {
            Orientation = Orientation.Horizontal,
            Spacing = 8,
            Children =
            {
                new AuroraVectorIcon { Kind = AuroraIconKind.ProfilesLayers, Size = 18, VerticalAlignment = VerticalAlignment.Center },
                new TextBlock { Text = SpectrumLoc.T("ProfilesModalTitle"), FontSize = 16, FontWeight = FontWeight.Black, Foreground = StormThemeBrushes.PrimaryText, VerticalAlignment = VerticalAlignment.Center }
            }
        });
        stack.Children.Add(new TextBlock { Text = SpectrumLoc.T("ProfilesModalSub"), FontSize = 11.5, Foreground = StormThemeBrushes.SecondaryText, TextWrapping = TextWrapping.Wrap });

        // Curated built-in presets
        var presetsWrap = new WrapPanel { Orientation = Orientation.Horizontal };
        void AddPresetBtn(string labelKey, Action apply)
        {
            var b = new AuroraVolumetricButton
            {
                Height = 32,
                Padding = new Thickness(12, 0),
                Margin = new Thickness(0, 0, 8, 6),
                Content = new TextBlock { Text = SpectrumLoc.T(labelKey), FontSize = 11.5, FontWeight = FontWeight.SemiBold, VerticalAlignment = VerticalAlignment.Center }
            };
            b.Click += (_, _) =>
            {
                apply();
                ui.SaveAndApplySettings(true);
                RefreshAllContent();
                _modalHost.Dismiss();
            };
            presetsWrap.Children.Add(b);
        }

        AddPresetBtn("ProfilesPresetDefault", () =>
        {
            s.GraphicsBackend = StormGraphicsBackend.Vulkan;
            s.VideoFilter = StormVideoFilter.CrtScanlines;
            s.OptimizationProfile = StormOptimizationProfile.Balanced;
            s.CompilerProfile = "auto";
            s.JitMode = StormJitMode.Auto;
            s.ResolutionScale = 1;
            s.DynamicRateControl = true;
            s.AudioInterpMode = StormAudioInterpMode.Hermite;
        });
        AddPresetBtn("ProfilesPresetPerf", () =>
        {
            s.GraphicsBackend = StormGraphicsBackend.Vulkan;
            s.VideoFilter = StormVideoFilter.SharpBilinear;
            s.OptimizationProfile = StormOptimizationProfile.Performance;
            s.CompilerProfile = "ultra";
            s.JitMode = StormJitMode.Ultra;
            s.ResolutionScale = 1;
            s.FrameGeneration = false;
        });
        AddPresetBtn("ProfilesPresetCrt", () =>
        {
            s.VideoFilter = StormVideoFilter.CrtLottes;
            s.OptimizationProfile = StormOptimizationProfile.HighAccuracy;
            s.CompilerProfile = "balanced";
            s.JitMode = StormJitMode.Balanced;
            s.ResolutionScale = 2;
            s.AyStereoMode = StormAyStereoMode.Abc;
            s.AudioInterpMode = StormAudioInterpMode.Hermite;
        });
        stack.Children.Add(presetsWrap);

        // Save new named profile
        var nameBox = new TextBox { PlaceholderText = SpectrumLoc.T("ProfilesNameHint"), HorizontalAlignment = HorizontalAlignment.Stretch };
        var saveRow = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto"), ColumnSpacing = 8 };
        saveRow.Children.Add(nameBox);
        var saveBtn = new AuroraVolumetricButton
        {
            IsHero = true,
            Height = 32,
            Padding = new Thickness(14, 0),
            Content = new TextBlock { Text = SpectrumLoc.T("ProfilesSaveBtn"), FontSize = 11.5, FontWeight = FontWeight.Bold, VerticalAlignment = VerticalAlignment.Center }
        };
        var savedList = new StackPanel { Spacing = 6 };
        void PopulateSavedProfiles()
        {
            savedList.Children.Clear();
            foreach (string file in Directory.EnumerateFiles(profilesDir, "*.json").OrderBy(f => f))
            {
                string profName = Path.GetFileNameWithoutExtension(file);
                string fileCopy = file;
                var row = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto,Auto"), ColumnSpacing = 6 };
                row.Children.Add(new TextBlock { Text = profName, FontSize = 12, FontWeight = FontWeight.SemiBold, Foreground = StormThemeBrushes.PrimaryText, VerticalAlignment = VerticalAlignment.Center });
                var applyB = new AuroraVolumetricButton
                {
                    Height = 28,
                    Padding = new Thickness(10, 0),
                    Content = new TextBlock { Text = SpectrumLoc.T("ProfilesApplyBtn"), FontSize = 11, VerticalAlignment = VerticalAlignment.Center }
                };
                applyB.Click += (_, _) =>
                {
                    try
                    {
                        var loaded = SpectrumSettingsStore.DeserializeFromJson(File.ReadAllText(fileCopy));
                        if (loaded != null)
                        {
                            var preservedDirs = s.RomDirectories.ToList();
                            string json = SpectrumSettingsStore.SerializeToJson(loaded);
                            var target = SpectrumSettingsStore.DeserializeFromJson(json);
                            if (target != null)
                            {
                                target.RomDirectories = preservedDirs;
                                ApplySettingsSnapshotTo(target, s);
                                ui.SaveAndApplySettings(true);
                                AuroraThemeManager.Instance.ApplyTheme(s.Theme);
                                SpectrumLoc.CurrentLanguage = s.Language;
                                RefreshAllContent();
                                _modalHost.Dismiss();
                            }
                        }
                    }
                    catch { }
                };
                row.Children.Add(applyB);
                Grid.SetColumn(applyB, 1);

                var delB = new AuroraVolumetricButton
                {
                    IsDestructive = true,
                    Height = 28,
                    Padding = new Thickness(10, 0),
                    Content = new TextBlock { Text = SpectrumLoc.T("ProfilesDeleteBtn"), FontSize = 11, VerticalAlignment = VerticalAlignment.Center }
                };
                delB.Click += (_, _) =>
                {
                    try { File.Delete(fileCopy); } catch { }
                    PopulateSavedProfiles();
                };
                row.Children.Add(delB);
                Grid.SetColumn(delB, 2);
                savedList.Children.Add(row);
            }
        }
        PopulateSavedProfiles();

        saveBtn.Click += (_, _) =>
        {
            string rawName = (nameBox.Text ?? string.Empty).Trim();
            if (string.IsNullOrEmpty(rawName)) rawName = $"Profile_{DateTime.Now:yyyyMMdd_HHmmss}";
            string safe = StormSpectrumPaths.SanitizeFileKey(rawName);
            File.WriteAllText(Path.Combine(profilesDir, $"{safe}.json"), SpectrumSettingsStore.SerializeToJson(s));
            nameBox.Text = string.Empty;
            PopulateSavedProfiles();
        };
        saveRow.Children.Add(saveBtn);
        Grid.SetColumn(saveBtn, 1);
        stack.Children.Add(saveRow);

        stack.Children.Add(new ScrollViewer { MaxHeight = 160, Content = savedList });

        var closeBtn = new AuroraVolumetricButton
        {
            IsDestructive = true,
            Height = 32,
            Width = 120,
            HorizontalAlignment = HorizontalAlignment.Right,
            Content = new TextBlock { Text = SpectrumLoc.T("ActionClose"), FontWeight = FontWeight.SemiBold, HorizontalAlignment = HorizontalAlignment.Center, VerticalAlignment = VerticalAlignment.Center }
        };
        closeBtn.Click += (_, _) => _modalHost.Dismiss();
        stack.Children.Add(closeBtn);
        card.Content = stack;
        _modalHost.Show(card);
    }

    private void ShowAutoConfigModal()
    {
        var ui = StormSpectrumUiState.Instance;
        var s = ui.Settings;
        var gpu = AuroraGpuBootstrap.ProbeDeviceGpuApis();
        int threads = Environment.ProcessorCount;
        string gpuSummary = gpu.VulkanSupported
            ? $"Vulkan {gpu.VulkanVersion} / OpenGL {gpu.OpenGlVersion}"
            : $"OpenGL {gpu.OpenGlVersion}";

        var card = new AuroraGlassCard { Width = 520, Padding = new Thickness(20), SpotlightEnabled = true };
        var stack = new StackPanel { Spacing = 12 };
        stack.Children.Add(new StackPanel
        {
            Orientation = Orientation.Horizontal,
            Spacing = 8,
            Children =
            {
                new AuroraVectorIcon { Kind = AuroraIconKind.AutoConfigWand, Size = 18, VerticalAlignment = VerticalAlignment.Center },
                new TextBlock { Text = SpectrumLoc.T("AutoConfigModalTitle"), FontSize = 16, FontWeight = FontWeight.Black, Foreground = StormThemeBrushes.PrimaryText, VerticalAlignment = VerticalAlignment.Center }
            }
        });
        stack.Children.Add(new TextBlock
        {
            Text = SpectrumLoc.Format("AutoConfigModalDesc", threads, gpuSummary),
            FontSize = 12.5,
            Foreground = StormThemeBrushes.BodyText,
            TextWrapping = TextWrapping.Wrap
        });

        var btnRow = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 8, HorizontalAlignment = HorizontalAlignment.Right };
        var cancelBtn = new AuroraVolumetricButton
        {
            IsDestructive = true,
            Height = 34,
            MinWidth = 110,
            Content = new TextBlock { Text = SpectrumLoc.T("ActionCancel"), FontWeight = FontWeight.SemiBold, HorizontalAlignment = HorizontalAlignment.Center, VerticalAlignment = VerticalAlignment.Center }
        };
        cancelBtn.Click += (_, _) => _modalHost.Dismiss();

        var applyBtn = new AuroraVolumetricButton
        {
            IsHero = true,
            Height = 34,
            Padding = new Thickness(16, 0),
            Content = new TextBlock { Text = SpectrumLoc.T("AutoConfigApplyBtn"), FontWeight = FontWeight.Bold, HorizontalAlignment = HorizontalAlignment.Center, VerticalAlignment = VerticalAlignment.Center }
        };
        applyBtn.Click += (_, _) =>
        {
            s.GraphicsBackend = gpu.VulkanSupported ? StormGraphicsBackend.Vulkan : StormGraphicsBackend.OpenGL;
            s.CompilerProfile = threads >= 4 ? "ultra" : "balanced";
            s.JitMode = StormCompilerProfiles.ToJitMode(s.CompilerProfile);
            s.OptimizationProfile = threads >= 6 ? StormOptimizationProfile.Balanced : StormOptimizationProfile.Performance;
            s.VideoFilter = StormVideoFilter.CrtScanlines;
            s.DynamicRateControl = true;
            s.AudioInterpMode = StormAudioInterpMode.Hermite;
            s.ResolutionScale = threads >= 8 ? 2 : 1;
            ui.SaveAndApplySettings(true);
            ui.NotifyStatus(SpectrumLoc.T("AutoConfigAppliedMsg"));
            RefreshAllContent();
            _modalHost.Dismiss();
        };
        btnRow.Children.Add(applyBtn);
        btnRow.Children.Add(cancelBtn);
        stack.Children.Add(btnRow);

        card.Content = stack;
        _modalHost.Show(card);
    }

    internal static void ApplySettingsSnapshotTo(SpectrumAppSettings src, SpectrumAppSettings dst)
    {
        dst.Theme = src.Theme;
        dst.AccentName = src.AccentName;
        dst.TypographyName = src.TypographyName;
        dst.Language = src.Language;
        dst.UiScaleFactor = src.UiScaleFactor;
        dst.CoverCardSize = src.CoverCardSize;
        dst.GraphicsBackend = src.GraphicsBackend;
        dst.ResolutionScale = src.ResolutionScale;
        dst.UpscaleMode = src.UpscaleMode;
        dst.VideoFilter = src.VideoFilter;
        dst.CustomShaderPath = src.CustomShaderPath;
        dst.ShaderFilterLinear = src.ShaderFilterLinear;
        dst.ShaderScaleFactor = src.ShaderScaleFactor;
        dst.FsrSharpness = src.FsrSharpness;
        dst.FsrQualityMode = src.FsrQualityMode;
        dst.FrameGeneration = src.FrameGeneration;
        dst.Depth3dMode = src.Depth3dMode;
        dst.Depth3dStrength = src.Depth3dStrength;
        dst.ScaleMode = src.ScaleMode;
        dst.BorderMode = src.BorderMode;
        dst.PaletteMode = src.PaletteMode;
        dst.AyEnabled = src.AyEnabled;
        dst.AyStereoMode = src.AyStereoMode;
        dst.TurboSoundEnabled = src.TurboSoundEnabled;
        dst.CovoxEnabled = src.CovoxEnabled;
        dst.AudioHighpassMode = src.AudioHighpassMode;
        dst.AudioInterpMode = src.AudioInterpMode;
        dst.BeeperVolume = src.BeeperVolume;
        dst.AyVolume = src.AyVolume;
        dst.MasterVolume = src.MasterVolume;
        dst.DynamicRateControl = src.DynamicRateControl;
        dst.DrcMaxSkew = src.DrcMaxSkew;
        dst.AudioMuted = src.AudioMuted;
        dst.ActiveSystem = src.ActiveSystem;
        dst.ActiveSubmodel = src.ActiveSubmodel;
        dst.JitMode = src.JitMode;
        dst.CompilerProfile = src.CompilerProfile;
        dst.CompilerProfileExplicit = src.CompilerProfileExplicit;
        dst.CpuTurboMhz = src.CpuTurboMhz;
        dst.OptimizationProfile = src.OptimizationProfile;
        dst.RewindEnabled = src.RewindEnabled;
        dst.RewindSpeedMultiplier = src.RewindSpeedMultiplier;
        dst.FastForwardMultiplier = src.FastForwardMultiplier;
        dst.SwapPlayers = src.SwapPlayers;
        dst.TapeFastLoad = src.TapeFastLoad;
        dst.TapeAutoPlay = src.TapeAutoPlay;
        dst.BiosDir = src.BiosDir;
        dst.AutoFetchCovers = src.AutoFetchCovers;
        dst.ShowLibretroCovers = src.ShowLibretroCovers;
        dst.ShowRaCovers = src.ShowRaCovers;
        dst.ShowPlatformBadge = src.ShowPlatformBadge;
        dst.ShowRegionBadge = src.ShowRegionBadge;
        dst.ShowHardwareBadges = src.ShowHardwareBadges;
        dst.ShowRaBadge = src.ShowRaBadge;
        dst.JoystickType = src.JoystickType;
        dst.PhysicalKeyboardPassthrough = src.PhysicalKeyboardPassthrough;
        dst.XInputHotkeyBindings = src.XInputHotkeyBindings != null
            ? new Dictionary<string, string>(src.XInputHotkeyBindings, StringComparer.OrdinalIgnoreCase)
            : SpectrumAppSettings.CreateDefaultXInputHotkeyBindings();
        dst.RumbleToXInput = src.RumbleToXInput;
        dst.Enable3DConsoleShell = src.Enable3DConsoleShell;
        dst.SkinNightDimming = src.SkinNightDimming;
        dst.VirtualKeyboardVisible = src.VirtualKeyboardVisible;
        dst.TapeDeckOverlayVisible = src.TapeDeckOverlayVisible;
        dst.UiTactileAudioEnabled = src.UiTactileAudioEnabled;
        dst.AutoCheckUpdates = src.AutoCheckUpdates;
        dst.AutoCheckGameUpdates = src.AutoCheckGameUpdates;
        dst.DefaultUpdateSource = src.DefaultUpdateSource;
        dst.Show3DBootSplash = src.Show3DBootSplash;
        dst.StatusBarShowSpeed = src.StatusBarShowSpeed;
        dst.StatusBarShowFps = src.StatusBarShowFps;
        dst.StatusBarShowFrametime = src.StatusBarShowFrametime;
        dst.StatusBarShowRam = src.StatusBarShowRam;
    }

    private async Task PickAndImportCustomShaderAsync()
    {
        var top = TopLevel.GetTopLevel(this);
        if (top?.StorageProvider == null) return;
        var files = await top.StorageProvider.OpenFilePickerAsync(new FilePickerOpenOptions
        {
            Title = SpectrumLoc.T("ShaderImportBtn"),
            AllowMultiple = false,
            FileTypeFilter = [new FilePickerFileType("RetroArch Shaders") { Patterns = ["*.glsl", "*.glslp", "*.slang", "*.slangp", "*.zip"] }]
        });
        if (files.Count == 0) return;
        string? localPath = files[0].TryGetLocalPath();
        if (string.IsNullOrWhiteSpace(localPath)) return;

        var ui = StormSpectrumUiState.Instance;
        var s = ui.Settings;
        string? imported = RetroArchShaderService.ImportShaderFile(localPath, s.ShaderFilterLinear, s.ShaderScaleFactor);
        if (!string.IsNullOrWhiteSpace(imported))
        {
            s.CustomShaderPath = imported;
            var sys = ui.Emulator.IsRunning ? ui.Emulator.ActiveSystem : s.ActiveSystem;
            s.GetOverlayProfileForSystem(sys).RetroArchShaderPath = imported;
            ui.SaveAndApplySettings();
            ui.NotifyStatus(SpectrumLoc.Format("ShaderImportedFmt", Path.GetFileName(imported)));
            RebuildCurrentTabContent();
        }
    }

    private async Task PickAndImportShaderFolderAsync()
    {
        var top = TopLevel.GetTopLevel(this);
        if (top?.StorageProvider == null) return;
        var folders = await top.StorageProvider.OpenFolderPickerAsync(new FolderPickerOpenOptions
        {
            Title = SpectrumLoc.T("ShaderImportFolderBtn"),
            AllowMultiple = false
        });
        if (folders.Count == 0) return;
        string? folderPath = folders[0].TryGetLocalPath();
        if (string.IsNullOrWhiteSpace(folderPath) || !Directory.Exists(folderPath)) return;

        var ui = StormSpectrumUiState.Instance;
        var s = ui.Settings;
        string? lastImported = null;
        int count = 0;
        foreach (string file in Directory.EnumerateFiles(folderPath, "*.*", SearchOption.AllDirectories)
                     .Where(f => f.EndsWith(".slangp", StringComparison.OrdinalIgnoreCase)
                                 || f.EndsWith(".glslp", StringComparison.OrdinalIgnoreCase)
                                 || f.EndsWith(".slang", StringComparison.OrdinalIgnoreCase)
                                 || f.EndsWith(".glsl", StringComparison.OrdinalIgnoreCase))
                     .Take(32))
        {
            string? imported = RetroArchShaderService.ImportShaderFile(file, s.ShaderFilterLinear, s.ShaderScaleFactor);
            if (!string.IsNullOrWhiteSpace(imported))
            {
                lastImported = imported;
                count++;
            }
        }
        if (count > 0 && lastImported != null)
        {
            s.CustomShaderPath = lastImported;
            var sys = ui.Emulator.IsRunning ? ui.Emulator.ActiveSystem : s.ActiveSystem;
            s.GetOverlayProfileForSystem(sys).RetroArchShaderPath = lastImported;
            ui.SaveAndApplySettings();
            ui.NotifyStatus(SpectrumLoc.Format("ShaderImportedFmt", $"{Path.GetFileName(lastImported)} ({count})"));
            RebuildCurrentTabContent();
        }
    }

    private async Task PickAndImportTab3BezelAsync(bool isLandscape)
    {
        var top = TopLevel.GetTopLevel(this);
        if (top?.StorageProvider == null) return;
        var files = await top.StorageProvider.OpenFilePickerAsync(new FilePickerOpenOptions
        {
            Title = SpectrumLoc.T(isLandscape ? "BezelImportLandscapeBtn" : "BezelImportPortraitBtn"),
            AllowMultiple = false,
            FileTypeFilter = [new FilePickerFileType("PNG / WebP Images") { Patterns = ["*.png", "*.webp", "*.jpg", "*.jpeg"] }]
        });
        if (files.Count == 0) return;
        string? localPath = files[0].TryGetLocalPath();
        if (string.IsNullOrWhiteSpace(localPath)) return;

        var ui = StormSpectrumUiState.Instance;
        var s = ui.Settings;
        var targetSys = _selectedSkinSystem ?? s.ActiveSystem;
        var (savedPath, _) = SpectrumConsoleSkinRenderer.ImportCustomBezel(targetSys, isLandscape, localPath, s);
        if (!string.IsNullOrWhiteSpace(savedPath))
        {
            SyncEnable3DShellToggles(true);
            ui.SaveSettings();
            ui.NotifySkinOrOverlayChanged();
            ui.NotifyStatus(SpectrumLoc.Format("BezelImportedCutoutFmt", Path.GetFileName(localPath)));
            RebuildCurrentTabContent();
        }
    }

    private static string FormatGpuApiInfoText(StormGraphicsBackend backend)
    {
        var api = AuroraGpuBootstrap.ProbeDeviceGpuApis();
        string active = backend == StormGraphicsBackend.Vulkan
            ? SpectrumLoc.T("RendererVulkan")
            : SpectrumLoc.T("RendererOpenGl");
        return api.VulkanSupported
            ? SpectrumLoc.Format("GpuApiInfoFormat", active, api.OpenGlVersion, api.VulkanVersion)
            : SpectrumLoc.Format("GpuApiVulkanUnsupportedFmt", active, api.OpenGlVersion);
    }

    private static void OpenRepoDoc(string fileName, string fallbackUrl)
    {
        try
        {
            string local = Path.Combine(AppContext.BaseDirectory, fileName);
            if (File.Exists(local))
            {
                Process.Start(new ProcessStartInfo(local) { UseShellExecute = true });
                return;
            }
        }
        catch { }
        OpenUrlOrFile(fallbackUrl);
    }

    private static void OpenUrlOrFile(string target)
    {
        try
        {
            Process.Start(new ProcessStartInfo(target) { UseShellExecute = true });
        }
        catch { }
    }

    private static string FormatJitModeName(StormJitMode mode) => mode switch
    {
        StormJitMode.Auto => SpectrumLoc.T("CompilerProfileAuto"),
        StormJitMode.Compatibility => SpectrumLoc.T("CompilerProfileCompatibility"),
        StormJitMode.Balanced => SpectrumLoc.T("CompilerProfileBalanced"),
        StormJitMode.Performance => SpectrumLoc.T("CompilerProfilePerformance"),
        _ => SpectrumLoc.T("CompilerProfileUltra"),
    };

    private static string LocOrFallback(string key, string fallback)
    {
        string t = SpectrumLoc.T(key);
        return string.Equals(t, key, StringComparison.Ordinal) ? fallback : t;
    }

    private void AddGroupHeader(int tabIndex, string title, string subtitle)
    {
        var acc = GetActiveAccent();
        var hdr = new Border
        {
            Margin = new Thickness(0, 6, 0, 2),
            Padding = new Thickness(12, 8),
            CornerRadius = new CornerRadius(10),
            Background = new SolidColorBrush(Color.FromArgb(22, acc.R, acc.G, acc.B)),
            BorderBrush = new SolidColorBrush(Color.FromArgb(75, acc.R, acc.G, acc.B)),
            BorderThickness = new Thickness(1),
            Child = new StackPanel
            {
                Spacing = 2,
                Children =
                {
                    new TextBlock { Text = title, FontSize = 12.5, FontWeight = FontWeight.Black, Foreground = new SolidColorBrush(acc) },
                    new TextBlock { Text = subtitle, FontSize = 11, Foreground = StormThemeBrushes.SecondaryText, TextWrapping = TextWrapping.Wrap }
                }
            }
        };
        _contentStack.Children.Add(hdr);
        _allSearchableRows.Add(new SettingRowEntry(tabIndex, title + " " + subtitle, hdr));
    }

    private void UpdateLiveTelemetry()
    {
        if (_xinputReadout != null)
            _xinputReadout.Text = GetXInputStatusText();

        if (_jitModeReadout == null || _jitStatsReadout == null) return;
        var ui = StormSpectrumUiState.Instance;
        _jitModeReadout.Text = SpectrumLoc.Format("SetJitCurrentFmt", FormatJitModeName(StormSpectrum.Core.Configuration.StormCompilerProfiles.ToJitMode(ui.Settings.CompilerProfile)));
        if (ui.Emulator.IsRunning)
        {
            var snap = ui.Emulator.GetCompilerStats();
            _jitStatsReadout.Text = StormCompilerTelemetry.FormatTelemetryLine(snap);
        }
        else
        {
            _jitStatsReadout.Text = SpectrumLoc.T("SetJitIdleReadout");
        }
    }

    // =========================================================================
    // UI Builders
    // =========================================================================
    private void AddSectionHeading(int tabIndex, string title, string subtitle)
    {
        var hdr = new StackPanel
        {
            Spacing = 2,
            Margin = new Thickness(0, 2, 0, 4),
            Children =
            {
                new TextBlock { Text = title, FontSize = 16, FontWeight = FontWeight.Black, Foreground = StormThemeBrushes.PrimaryText },
                new TextBlock { Text = subtitle, FontSize = 11.5, Foreground = StormThemeBrushes.SecondaryText, TextWrapping = TextWrapping.Wrap }
            }
        };
        _contentStack.Children.Add(hdr);
        _allSearchableRows.Add(new SettingRowEntry(tabIndex, title + " " + subtitle, hdr));
    }

    private void AddSettingRow(int tabIndex, string keywords, string title, string subtitle, Control control)
    {
        var grid = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto"), ColumnSpacing = 16 };
        var left = new StackPanel { Spacing = 3, VerticalAlignment = VerticalAlignment.Center };
        left.Children.Add(new TextBlock
        {
            Text = title,
            FontSize = 13.5,
            FontWeight = FontWeight.Bold,
            Foreground = StormThemeBrushes.PrimaryText,
            TextWrapping = TextWrapping.Wrap
        });
        if (!string.IsNullOrWhiteSpace(subtitle))
        {
            left.Children.Add(new TextBlock
            {
                Text = subtitle,
                FontSize = 11.5,
                Foreground = StormThemeBrushes.SecondaryText,
                TextWrapping = TextWrapping.Wrap
            });
        }
        grid.Children.Add(left);

        var rightHost = new ContentControl
        {
            Content = control,
            HorizontalAlignment = HorizontalAlignment.Right,
            VerticalAlignment = VerticalAlignment.Center,
            MinWidth = 220
        };
        grid.Children.Add(rightHost);
        Grid.SetColumn(rightHost, 1);

        var card = new AuroraGlassCard
        {
            CornerRadius = new CornerRadius(14),
            Padding = new Thickness(16, 12),
            Content = grid
        };
        StormTooltipHelper.SetTooltipFromParts(control, title, subtitle);
        StormTooltipHelper.SetTooltipFromParts(card, title, subtitle);
        _contentStack.Children.Add(card);
        _allSearchableRows.Add(new SettingRowEntry(tabIndex, $"{keywords} {title} {subtitle}", card));
    }

    private static ComboBox CreateEnumCombo(string[] items, int selectedIndex, Action<int> onChanged)
    {
        var cb = new ComboBox
        {
            ItemsSource = items,
            SelectedIndex = Math.Clamp(selectedIndex, 0, Math.Max(0, items.Length - 1)),
            MinWidth = 230,
            HorizontalAlignment = HorizontalAlignment.Stretch
        };
        cb.SelectionChanged += (_, _) =>
        {
            if (cb.SelectedIndex >= 0) onChanged(cb.SelectedIndex);
        };
        return cb;
    }

    private static AuroraNeonCheckBox CreateToggle(bool initial, Action<bool> onChanged)
    {
        var chk = new AuroraNeonCheckBox { IsChecked = initial };
        chk.IsCheckedChanged += (_, val) => onChanged(val);
        return chk;
    }

    private static AuroraNeonCheckBox CreateInlineCheck(string label, bool initial, Action<bool> onChanged)
    {
        var chk = new AuroraNeonCheckBox
        {
            Label = label,
            IsChecked = initial
        };
        chk.IsCheckedChanged += (_, val) => onChanged(val);
        return chk;
    }

    private static Control CreateSliderWithValue(double initial, double min, double max, Func<double, string> format, Action<double> onChanged)
    {
        var valText = new TextBlock
        {
            Text = format(initial),
            FontSize = 12,
            FontWeight = FontWeight.Bold,
            Foreground = StormThemeBrushes.PrimaryText,
            MinWidth = 48,
            TextAlignment = TextAlignment.Right,
            VerticalAlignment = VerticalAlignment.Center
        };
        var slider = new AuroraVolumetricSlider
        {
            Minimum = min,
            Maximum = max,
            Value = Math.Clamp(initial, min, max),
            Width = 180
        };
        slider.PropertyChanged += (_, e) =>
        {
            if (e.Property == RangeBase.ValueProperty)
            {
                valText.Text = format(slider.Value);
                onChanged(slider.Value);
            }
        };
        return new StackPanel
        {
            Orientation = Orientation.Horizontal,
            Spacing = 10,
            Children = { slider, valText }
        };
    }

    private static Border CreateWarningBanner(string message, Color color, string buttonText, Action onClick)
    {
        var grid = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto"), ColumnSpacing = 10 };
        grid.Children.Add(new TextBlock
        {
            Text = message,
            FontSize = 11.5,
            Foreground = StormThemeBrushes.PrimaryText,
            TextWrapping = TextWrapping.Wrap,
            VerticalAlignment = VerticalAlignment.Center
        });
        var btn = CreateActionButton(buttonText, color, onClick);
        grid.Children.Add(btn);
        Grid.SetColumn(btn, 1);
        return new Border
        {
            Padding = new Thickness(10, 8),
            CornerRadius = new CornerRadius(10),
            Background = new SolidColorBrush(Color.FromArgb(26, color.R, color.G, color.B)),
            BorderBrush = new SolidColorBrush(Color.FromArgb(115, color.R, color.G, color.B)),
            BorderThickness = new Thickness(1),
            Child = grid
        };
    }

    private static Border CreateActionButton(string text, Color color, Action onClick)
    {
        var b = new Border
        {
            Padding = new Thickness(12, 7),
            CornerRadius = new CornerRadius(9),
            Background = new SolidColorBrush(Color.FromArgb(36, color.R, color.G, color.B)),
            BorderBrush = new SolidColorBrush(Color.FromArgb(120, color.R, color.G, color.B)),
            BorderThickness = new Thickness(1),
            Cursor = new Cursor(StandardCursorType.Hand),
            Child = new TextBlock
            {
                Text = text,
                FontSize = 11.5,
                FontWeight = FontWeight.Bold,
                Foreground = StormThemeBrushes.PrimaryText
            }
        };
        b.PointerPressed += (_, _) => onClick();
        return b;
    }
}
