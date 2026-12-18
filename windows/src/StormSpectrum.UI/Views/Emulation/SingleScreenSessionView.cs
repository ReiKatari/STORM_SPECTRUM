// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using System.IO;
using Avalonia;
using Avalonia.Controls;
using Avalonia.Input;
using Avalonia.Layout;
using Avalonia.Media;
using Avalonia.Threading;
using Storm.AuroraFluid.Kit.Icons;
using Storm.AuroraFluid.Kit.Services;
using StormSpectrum.Core.Configuration;
using StormSpectrum.Core.Localization;
using StormSpectrum.Core.Models;
using StormSpectrum.Core.Native;
using StormSpectrum.Core.Paths;
using StormSpectrum.Core.Systems;
using StormSpectrum.UI.Common;

namespace StormSpectrum.UI.Views.Emulation;

/// <summary>
/// Full STORM DS Spectrum/Sinclair/Soviet-clone Emulation Stage:
/// - SkiaLcdViewportControl (GPU SkSL shaders + zero-alloc frame streaming)
/// - 34 procedural 3D hardware chassis skins (SpectrumConsoleSkinRenderer)
/// - Interactive VirtualKeyboardView & TapeDeckOverlay
/// - Customizable KeyBindings + Physical Keyboard Passthrough
/// - Console3DBootView & 7-tab EmulationPauseOverlay
/// - Corner FPS/Telemetry Pill & Fullscreen Auto-Dismiss Banner
/// </summary>
public class SingleScreenSessionView : Grid
{
    private readonly Border _hudBar;
    private readonly TextBlock _statsText;
    private readonly TextBlock _ffText;
    private readonly Border _raBadge;
    private readonly TextBlock _raBadgeText;
    private readonly Border _fpsOverlayPill;
    private readonly TextBlock _fpsOverlayText;
    private readonly Border _fullscreenHintBanner;
    private readonly TextBlock _fullscreenHintText;
    private readonly Grid _stageHost;
    private readonly Image _chassisImage;
    private readonly SkiaLcdViewportControl _lcdViewport;
    private readonly TapeDeckOverlay _tapeDeckOverlay;
    private readonly Border _customMacroBar;
    private readonly WrapPanel _customMacroWrap;
    private readonly VirtualKeyboardView _virtualKeyboard;
    private readonly Console3DBootView _bootSplash;
    private readonly EmulationPauseOverlay _pauseOverlay;
    private readonly SpeedRadialWheelOverlay _speedWheelOverlay;
    private readonly DispatcherTimer _uiTimer;
    private readonly DispatcherTimer _hintTimer;

    private Border? _rwBtn;
    private Border? _ffBtn;
    private TextBlock? _skinBtnLabel;
    private TextBlock? _kbdBtnLabel;
    private TextBlock? _tapeBtnLabel;
    private TextBlock? _rwBtnLabel;
    private TextBlock? _fsBtnLabel;
    private TextBlock? _saveBtnLabel;
    private TextBlock? _loadBtnLabel;
    private TextBlock? _shotBtnLabel;
    private TextBlock? _pauseBtnLabel;
    private TextBlock? _exitBtnLabel;

    private int _lcdW;
    private int _lcdH;
    private Rect _lastViewportRect;
    private StormSpectrumSystem _lastSkinSystem = (StormSpectrumSystem)(-1);
    private string _lastSkinKey = string.Empty;
    private uint _keyboardJoyMask;
    private readonly int _activeSlot = 0;

    public SingleScreenSessionView()
    {
        Background = Brushes.Black;
        Focusable = true;
        RowDefinitions = new RowDefinitions("Auto,*,Auto");

        // Top HUD Bar
        _hudBar = new Border
        {
            MinHeight = 40,
            Background = new SolidColorBrush(Color.FromArgb(236, 10, 14, 24)),
            BorderBrush = new SolidColorBrush(Color.FromArgb(55, 255, 255, 255)),
            BorderThickness = new Thickness(0, 0, 0, 1),
            Padding = new Thickness(12, 5)
        };

        var hudGrid = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto"), ColumnSpacing = 10 };
        var actionsWrap = new WrapPanel { Orientation = Orientation.Horizontal, VerticalAlignment = VerticalAlignment.Center };

        var (skinBtn, skinLbl) = CreateHudPillPair(AuroraIconKind.ShaderPrism, SpectrumLoc.T("HudSkinBtn"), "#8B5CF6", CycleSystemSkin);
        _skinBtnLabel = skinLbl;
        actionsWrap.Children.Add(skinBtn);

        var (kbdBtn, kbdLbl) = CreateHudPillPair(AuroraIconKind.DualScreenLayout, SpectrumLoc.T("HudKeyboardBtn"), "#06B6D4", ToggleVirtualKeyboard);
        _kbdBtnLabel = kbdLbl;
        actionsWrap.Children.Add(kbdBtn);

        var (tapeBtn, tapeLbl) = CreateHudPillPair(AuroraIconKind.PlayPrism, SpectrumLoc.T("HudTapeBtn"), "#10B981", ToggleTapeOverlay);
        _tapeBtnLabel = tapeLbl;
        actionsWrap.Children.Add(tapeBtn);

        var (rwBtn, rwLbl) = CreateHudPillPair(AuroraIconKind.RewindVortex, SpectrumLoc.T("HudRewindBtn"), "#38BDF8", null);
        _rwBtn = rwBtn;
        _rwBtnLabel = rwLbl;
        SpeedHotkeyGestureController.AttachToButton(
            rwBtn,
            getActive: () => StormSpectrumUiState.Instance.Emulator.IsRewindActive,
            setActive: active =>
            {
                var st = StormSpectrumUiState.Instance;
                if (active && st.Emulator.IsHardcoreMode)
                {
                    st.NotifyStatus(SpectrumLoc.T("RaHardcoreRewindBlocked"));
                    UpdateSpeedHudVisuals();
                    return;
                }
                st.Emulator.SetLatchedRewind(active);
                UpdateSpeedHudVisuals();
            },
            openRadial: pt =>
            {
                var st = StormSpectrumUiState.Instance;
                var anchor = rwBtn.TranslatePoint(pt, _stageHost) ?? new Point(160, 120);
                _speedWheelOverlay.Open(
                    SpectrumLoc.T("HudRewindBtn"),
                    SpeedRadialWheelOverlay.RewindPresets,
                    st.Settings.RewindSpeedMultiplier,
                    Color.Parse("#38BDF8"),
                    anchor,
                    speed =>
                    {
                        st.Settings.RewindSpeedMultiplier = speed;
                        st.Emulator.SetRewindSpeedMultiplier(speed);
                        st.SaveSettings();
                        UpdateSpeedHudVisuals();
                    });
            },
            updateRadialDrag: pt =>
            {
                var stagePt = rwBtn.TranslatePoint(pt, _stageHost);
                if (stagePt.HasValue) _speedWheelOverlay.UpdateDrag(stagePt.Value);
            },
            finishRadialDrag: () => _speedWheelOverlay.FinishDrag());
        actionsWrap.Children.Add(rwBtn);

        var (ffBtn, ffLbl) = CreateHudPillPair(AuroraIconKind.FastForwardBolt, "1x", "#F59E0B", null);
        _ffBtn = ffBtn;
        _ffText = ffLbl;
        SpeedHotkeyGestureController.AttachToButton(
            ffBtn,
            getActive: () => StormSpectrumUiState.Instance.Emulator.IsFastForward,
            setActive: active =>
            {
                var st = StormSpectrumUiState.Instance;
                float mult = st.Settings.FastForwardMultiplier;
                st.Emulator.SetFastForward(active, mult);
                UpdateSpeedHudVisuals();
            },
            openRadial: pt =>
            {
                var st = StormSpectrumUiState.Instance;
                var anchor = ffBtn.TranslatePoint(pt, _stageHost) ?? new Point(240, 120);
                _speedWheelOverlay.Open(
                    "SPEED",
                    SpeedRadialWheelOverlay.FastForwardPresets,
                    st.Settings.FastForwardMultiplier,
                    Color.Parse("#F59E0B"),
                    anchor,
                    speed =>
                    {
                        st.Settings.FastForwardMultiplier = speed;
                        st.Emulator.SetFastForward(true, speed);
                        st.SaveSettings();
                        UpdateSpeedHudVisuals();
                    });
            },
            updateRadialDrag: pt =>
            {
                var stagePt = ffBtn.TranslatePoint(pt, _stageHost);
                if (stagePt.HasValue) _speedWheelOverlay.UpdateDrag(stagePt.Value);
            },
            finishRadialDrag: () => _speedWheelOverlay.FinishDrag());
        actionsWrap.Children.Add(ffBtn);

        var (fsBtn, fsLbl) = CreateHudPillPair(AuroraIconKind.FullScreenExpand, SpectrumLoc.T("HudFullscreenBtn"), "#0EA5E9", () => StormSpectrumUiState.Instance.RequestToggleFullscreen());
        _fsBtnLabel = fsLbl;
        actionsWrap.Children.Add(fsBtn);

        var (saveBtn, saveLbl) = CreateHudPillPair(AuroraIconKind.SaveSlotRibbon, SpectrumLoc.T("HudSaveStateBtn"), "#10B981", () => StormSpectrumUiState.Instance.Emulator.SaveState(_activeSlot));
        _saveBtnLabel = saveLbl;
        actionsWrap.Children.Add(saveBtn);

        var (loadBtn, loadLbl) = CreateHudPillPair(AuroraIconKind.LoadSlotArrow, SpectrumLoc.T("HudLoadStateBtn"), "#3B82F6", () => StormSpectrumUiState.Instance.Emulator.LoadState(_activeSlot));
        _loadBtnLabel = loadLbl;
        actionsWrap.Children.Add(loadBtn);

        var (shotBtn, shotLbl) = CreateHudPillPair(AuroraIconKind.ScreenshotCamera, SpectrumLoc.T("HudScreenshotBtn"), "#EC4899", TakeScreenshot);
        _shotBtnLabel = shotLbl;
        actionsWrap.Children.Add(shotBtn);

        var (pauseBtn, pauseLbl) = CreateHudPillPair(AuroraIconKind.PauseTwin, SpectrumLoc.T("HudPauseBtn"), "#F59E0B", TogglePauseMenu);
        _pauseBtnLabel = pauseLbl;
        actionsWrap.Children.Add(pauseBtn);

        var (exitBtn, exitLbl) = CreateHudPillPair(AuroraIconKind.StopOctagon, SpectrumLoc.T("HudExitBtn"), "#EF4444", () => StormSpectrumUiState.Instance.StopEmulation());
        _exitBtnLabel = exitLbl;
        actionsWrap.Children.Add(exitBtn);

        hudGrid.Children.Add(actionsWrap);

        var rightHud = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 8, VerticalAlignment = VerticalAlignment.Center };
        _raBadgeText = new TextBlock { Text = "HC", FontSize = 10, FontWeight = FontWeight.Black, Foreground = Brushes.White };
        _raBadge = new Border
        {
            Padding = new Thickness(7, 3),
            CornerRadius = new CornerRadius(6),
            Background = new SolidColorBrush(Color.Parse("#D97706")),
            IsVisible = false,
            VerticalAlignment = VerticalAlignment.Center,
            Child = _raBadgeText
        };
        rightHud.Children.Add(_raBadge);

        _statsText = new TextBlock
        {
            Text = "50.1 FPS",
            FontSize = 11,
            FontWeight = FontWeight.SemiBold,
            Foreground = new SolidColorBrush(Color.Parse("#CBD5E1")),
            VerticalAlignment = VerticalAlignment.Center
        };
        rightHud.Children.Add(_statsText);
        hudGrid.Children.Add(rightHud);
        Grid.SetColumn(rightHud, 1);
        _hudBar.Child = hudGrid;
        Children.Add(_hudBar);

        // Emulation Stage Host
        _stageHost = new Grid { ClipToBounds = true };
        _chassisImage = new Image { Stretch = Stretch.Fill, IsHitTestVisible = false };
        _lcdViewport = new SkiaLcdViewportControl
        {
            HorizontalAlignment = HorizontalAlignment.Left,
            VerticalAlignment = VerticalAlignment.Top
        };

        _tapeDeckOverlay = new TapeDeckOverlay
        {
            HorizontalAlignment = HorizontalAlignment.Left,
            VerticalAlignment = VerticalAlignment.Bottom,
            Margin = new Thickness(16),
            IsVisible = StormSpectrumUiState.Instance.Settings.TapeDeckOverlayVisible
        };

        // Corner FPS Overlay Pill
        _fpsOverlayText = new TextBlock
        {
            Text = "50.1 FPS",
            FontSize = 11,
            FontWeight = FontWeight.Bold,
            FontFamily = new FontFamily("Consolas, monospace"),
            Foreground = new SolidColorBrush(Color.Parse("#10B981"))
        };
        _fpsOverlayPill = new Border
        {
            HorizontalAlignment = HorizontalAlignment.Right,
            VerticalAlignment = VerticalAlignment.Top,
            Margin = new Thickness(0, 12, 12, 0),
            Padding = new Thickness(10, 4),
            CornerRadius = new CornerRadius(8),
            Background = new SolidColorBrush(Color.FromArgb(190, 8, 12, 22)),
            BorderBrush = new SolidColorBrush(Color.FromArgb(120, 16, 185, 129)),
            BorderThickness = new Thickness(1),
            IsHitTestVisible = false,
            IsVisible = StormSpectrumUiState.Instance.ShowFpsOverlay,
            Child = _fpsOverlayText
        };

        // Fullscreen Auto-Dismiss Banner
        _fullscreenHintText = new TextBlock
        {
            Text = SpectrumLoc.T("FullscreenHintBanner"),
            FontSize = 12,
            FontWeight = FontWeight.SemiBold,
            Foreground = Brushes.White
        };
        _fullscreenHintBanner = new Border
        {
            HorizontalAlignment = HorizontalAlignment.Center,
            VerticalAlignment = VerticalAlignment.Top,
            Margin = new Thickness(0, 16, 0, 0),
            Padding = new Thickness(16, 8),
            CornerRadius = new CornerRadius(12),
            Background = new SolidColorBrush(Color.FromArgb(215, 12, 18, 32)),
            BorderBrush = new SolidColorBrush(Color.FromArgb(130, 56, 189, 248)),
            BorderThickness = new Thickness(1),
            IsHitTestVisible = false,
            IsVisible = false,
            Child = _fullscreenHintText
        };

        _bootSplash = new Console3DBootView();
        _speedWheelOverlay = new SpeedRadialWheelOverlay();
        _pauseOverlay = new EmulationPauseOverlay { IsVisible = false };
        _pauseOverlay.ResumeRequested += () => StormSpectrumUiState.Instance.SetPaused(false);
        _pauseOverlay.StopRequested += () => StormSpectrumUiState.Instance.StopEmulation();
        _pauseOverlay.SaveSlotRequested += slot => StormSpectrumUiState.Instance.Emulator.SaveState(slot);
        _pauseOverlay.LoadSlotRequested += slot => StormSpectrumUiState.Instance.Emulator.LoadState(slot);
        _pauseOverlay.RewindRequested += PerformRewind;
        _pauseOverlay.ResetRequested += () =>
        {
            StormSpectrumUiState.Instance.Emulator.Reset();
            StormSpectrumUiState.Instance.SetPaused(false);
        };

        _customMacroWrap = new WrapPanel { Orientation = Orientation.Horizontal, HorizontalAlignment = HorizontalAlignment.Center };
        _customMacroBar = new Border
        {
            HorizontalAlignment = HorizontalAlignment.Center,
            VerticalAlignment = VerticalAlignment.Bottom,
            Margin = new Thickness(12, 0, 12, 12),
            Padding = new Thickness(8, 5),
            CornerRadius = new CornerRadius(12),
            Background = new SolidColorBrush(Color.FromArgb(205, 10, 14, 24)),
            BorderBrush = new SolidColorBrush(Color.FromArgb(110, 56, 189, 248)),
            BorderThickness = new Thickness(1),
            IsVisible = false,
            Child = _customMacroWrap
        };

        _stageHost.Children.Add(_chassisImage);
        _stageHost.Children.Add(_lcdViewport);
        _stageHost.Children.Add(_tapeDeckOverlay);
        _stageHost.Children.Add(_customMacroBar);
        _stageHost.Children.Add(_fpsOverlayPill);
        _stageHost.Children.Add(_fullscreenHintBanner);
        _stageHost.Children.Add(_speedWheelOverlay);
        _stageHost.Children.Add(_bootSplash);
        _stageHost.Children.Add(_pauseOverlay);
        _stageHost.SizeChanged += (_, _) => LayoutViewportAndSkin();

        Children.Add(_stageHost);
        Grid.SetRow(_stageHost, 1);

        _virtualKeyboard = new VirtualKeyboardView
        {
            IsVisible = StormSpectrumUiState.Instance.Settings.VirtualKeyboardVisible
        };
        Children.Add(_virtualKeyboard);
        Grid.SetRow(_virtualKeyboard, 2);

        _uiTimer = new DispatcherTimer { Interval = TimeSpan.FromMilliseconds(16) };
        _uiTimer.Tick += OnFrameTimerTick;

        _hintTimer = new DispatcherTimer { Interval = TimeSpan.FromSeconds(3.2) };
        _hintTimer.Tick += (_, _) =>
        {
            _hintTimer.Stop();
            _fullscreenHintBanner.IsVisible = false;
        };

        KeyDown += OnViewportKeyDown;
        KeyUp += OnViewportKeyUp;
        LostFocus += (_, _) => ReleaseAllInput();

        var state = StormSpectrumUiState.Instance;
        state.EmulationStarted += OnEmulationStarted;
        state.EmulationStopped += OnEmulationStopped;
        state.SkinOrOverlayChanged += () => Dispatcher.UIThread.Post(() =>
        {
            _lastSkinKey = string.Empty;
            _virtualKeyboard.IsVisible = state.Settings.VirtualKeyboardVisible;
            _tapeDeckOverlay.IsVisible = state.Settings.TapeDeckOverlayVisible;
            RebuildCustomMacroBar();
            LayoutViewportAndSkin();
        });
        state.SettingsSaved += () => Dispatcher.UIThread.Post(() =>
        {
            _fpsOverlayPill.IsVisible = state.ShowFpsOverlay;
        });
        state.SettingsChanged += () => Dispatcher.UIThread.Post(() =>
        {
            _fpsOverlayPill.IsVisible = state.ShowFpsOverlay;
        });
        state.StateChanged += () => Dispatcher.UIThread.Post(SyncPauseOverlayState);
        state.FullscreenChanged += OnFullscreenChanged;
        state.Emulator.PauseToggleRequested += () => Dispatcher.UIThread.Post(() =>
        {
            if (StormSpectrumUiState.Instance.IsEmulationActive)
            {
                TogglePauseMenu();
            }
        });
        state.Emulator.ToggleKeyboardRequested += () => Dispatcher.UIThread.Post(() =>
        {
            if (StormSpectrumUiState.Instance.IsEmulationActive && !StormSpectrumUiState.Instance.IsPaused)
            {
                ToggleVirtualKeyboard();
            }
        });
        SpectrumLoc.LanguageChanged += _ => OnLocaleChanged();
    }

    private void OnLocaleChanged()
    {
        Dispatcher.UIThread.Post(() =>
        {
            if (_skinBtnLabel != null) _skinBtnLabel.Text = SpectrumLoc.T("HudSkinBtn");
            if (_kbdBtnLabel != null) _kbdBtnLabel.Text = SpectrumLoc.T("HudKeyboardBtn");
            if (_tapeBtnLabel != null) _tapeBtnLabel.Text = SpectrumLoc.T("HudTapeBtn");
            if (_rwBtnLabel != null) _rwBtnLabel.Text = SpectrumLoc.T("HudRewindBtn");
            if (_fsBtnLabel != null) _fsBtnLabel.Text = SpectrumLoc.T("HudFullscreenBtn");
            if (_saveBtnLabel != null) _saveBtnLabel.Text = SpectrumLoc.T("HudSaveStateBtn");
            if (_loadBtnLabel != null) _loadBtnLabel.Text = SpectrumLoc.T("HudLoadStateBtn");
            if (_shotBtnLabel != null) _shotBtnLabel.Text = SpectrumLoc.T("HudScreenshotBtn");
            if (_pauseBtnLabel != null) _pauseBtnLabel.Text = SpectrumLoc.T("HudPauseBtn");
            if (_exitBtnLabel != null) _exitBtnLabel.Text = SpectrumLoc.T("HudExitBtn");
            _fullscreenHintText.Text = SpectrumLoc.T("FullscreenHintBanner");
        });
    }

    private void OnFullscreenChanged(bool fs)
    {
        Dispatcher.UIThread.Post(() =>
        {
            _hudBar.IsVisible = !fs;
            if (fs)
            {
                _fullscreenHintBanner.IsVisible = true;
                _hintTimer.Stop();
                _hintTimer.Start();
            }
            else
            {
                _hintTimer.Stop();
                _fullscreenHintBanner.IsVisible = false;
            }
        });
    }

    private void OnEmulationStarted(SpectrumRomRecord? _)
    {
        Dispatcher.UIThread.Post(() =>
        {
            var state = StormSpectrumUiState.Instance;
            _lcdViewport.ResetHistory();
            _lastSkinKey = string.Empty;
            _ffText.Text = "1x";
            _fpsOverlayPill.IsVisible = state.ShowFpsOverlay;
            _virtualKeyboard.IsVisible = state.Settings.VirtualKeyboardVisible;
            _tapeDeckOverlay.IsVisible = state.Settings.TapeDeckOverlayVisible;

            bool raActive = state.RetroAchievements.IsEnabled && state.RetroAchievements.IsLoggedIn && !string.IsNullOrWhiteSpace(state.Emulator.LoadedRaHash);
            _raBadge.IsVisible = raActive;
            if (raActive)
            {
                _raBadgeText.Text = state.Emulator.IsHardcoreMode ? "RA HARDCORE 2x" : "RA SOFTCORE";
                _raBadge.Background = new SolidColorBrush(state.Emulator.IsHardcoreMode ? Color.Parse("#D97706") : Color.Parse("#0284C7"));
            }

            RebuildCustomMacroBar();
            LayoutViewportAndSkin();
            _uiTimer.Start();
            Focus();
            if (state.Settings.Show3DBootSplash)
            {
                _bootSplash.PlayForSystem(state.Emulator.ActiveSystem, state.Emulator.ActiveEngineName);
            }
        });
    }

    private void OnEmulationStopped()
    {
        Dispatcher.UIThread.Post(() =>
        {
            _uiTimer.Stop();
            _hintTimer.Stop();
            _speedWheelOverlay.Dismiss();
            _pauseOverlay.IsVisible = false;
            _bootSplash.Dismiss();
            _fullscreenHintBanner.IsVisible = false;
            _keyboardJoyMask = 0;
            _hudBar.IsVisible = true;
        });
    }

    private void SyncPauseOverlayState()
    {
        bool paused = StormSpectrumUiState.Instance.IsEmulationActive && StormSpectrumUiState.Instance.IsPaused;
        _pauseOverlay.IsVisible = paused;
        if (paused)
        {
            _speedWheelOverlay.Dismiss();
            UpdateSpeedHudVisuals();
            _pauseOverlay.RefreshOverlay();
        }
    }

    private void OnFrameTimerTick(object? sender, EventArgs e)
    {
        var state = StormSpectrumUiState.Instance;
        if (!state.IsEmulationActive || !IsVisible) return;

        var emu = state.Emulator;
        var s = state.Settings;
        var perGame = s.GetPerGameConfig(emu.ActiveRomKey);
        var activeFilter = perGame?.VideoFilter ?? s.VideoFilter;
        var ovProf = s.GetOverlayProfileForSystem(emu.ActiveSystem);
        string shaderPath = !string.IsNullOrWhiteSpace(s.CustomShaderPath) ? s.CustomShaderPath : ovProf.RetroArchShaderPath;
        bool filterLin = s.ShaderFilterLinear || ovProf.ShaderFilterLinear;
        int shaderScale = s.ShaderScaleFactor > 0 ? s.ShaderScaleFactor : ovProf.ShaderScaleFactor;
        _lcdViewport.UpdateFromSession(emu, activeFilter, s.FsrSharpness, s.FsrQualityMode, s.FrameGeneration, s.Depth3dMode, s.Depth3dStrength, shaderPath, filterLin, shaderScale);

        if (_lcdViewport.SourceWidth > 0 && _lcdViewport.SourceHeight > 0 &&
            (_lcdW != _lcdViewport.SourceWidth || _lcdH != _lcdViewport.SourceHeight || _lastSkinSystem != emu.ActiveSystem))
        {
            _lcdW = _lcdViewport.SourceWidth;
            _lcdH = _lcdViewport.SourceHeight;
            _lastSkinSystem = emu.ActiveSystem;
            LayoutViewportAndSkin();
        }

        var metrics = state.LastMetrics;
        string summary = $"{metrics.MeasuredFps:F1} FPS | {metrics.Compiler.EstimatedMhz:F1} MHz | {metrics.ActiveEngine}";
        _statsText.Text = summary;
        if (_fpsOverlayPill.IsVisible)
        {
            _fpsOverlayText.Text = $"{metrics.MeasuredFps:F1} FPS | STORM COMPILER {metrics.Compiler.Mode}";
        }

        if (_tapeDeckOverlay.IsVisible)
        {
            _tapeDeckOverlay.UpdateFromSnapshot(metrics.Tape);
        }
        UpdateSpeedHudVisuals();
    }

    private void UpdateSpeedHudVisuals()
    {
        var st = StormSpectrumUiState.Instance;
        var emu = st.Emulator;
        bool ffOn = emu.IsFastForward;
        bool rwOn = emu.IsRewindActive;

        _ffText.Text = ffOn ? SpeedRadialWheelOverlay.FormatSpeedLabel(st.Settings.FastForwardMultiplier) : "1x";
        if (_ffBtn != null)
        {
            Color amber = Color.Parse("#F59E0B");
            _ffBtn.Background = new SolidColorBrush(Color.FromArgb(ffOn ? (byte)115 : (byte)52, amber.R, amber.G, amber.B));
            _ffBtn.BorderBrush = new SolidColorBrush(Color.FromArgb(ffOn ? (byte)240 : (byte)148, amber.R, amber.G, amber.B));
            _ffBtn.BorderThickness = new Thickness(ffOn ? 1.5 : 1);
        }
        if (_rwBtn != null)
        {
            Color cyan = Color.Parse("#38BDF8");
            _rwBtn.Background = new SolidColorBrush(Color.FromArgb(rwOn ? (byte)115 : (byte)52, cyan.R, cyan.G, cyan.B));
            _rwBtn.BorderBrush = new SolidColorBrush(Color.FromArgb(rwOn ? (byte)240 : (byte)148, cyan.R, cyan.G, cyan.B));
            _rwBtn.BorderThickness = new Thickness(rwOn ? 1.5 : 1);
        }
    }

    private void LayoutViewportAndSkin()
    {
        double w = _stageHost.Bounds.Width;
        double h = _stageHost.Bounds.Height;
        if (w < 64 || h < 64) return;

        var state = StormSpectrumUiState.Instance;
        var sys = state.Emulator.ActiveSystem;
        var s = state.Settings;
        int nativeW = _lcdW > 0 ? _lcdW : 320;
        int nativeH = _lcdH > 0 ? _lcdH : 240;

        var vp = SpectrumConsoleSkinRenderer.ComputeScreenViewport(w, h, nativeW, nativeH, sys, s);
        if (vp != _lastViewportRect)
        {
            _lastViewportRect = vp;
            _lcdViewport.Width = Math.Max(64, vp.Width);
            _lcdViewport.Height = Math.Max(48, vp.Height);
            _lcdViewport.Margin = new Thickness(vp.X, vp.Y, 0, 0);
        }

        SpectrumConsoleSkin skin = SpectrumConsoleSkinRenderer.ShouldHideSkinForScreen(sys, s)
            ? SpectrumConsoleSkin.None
            : s.GetSkinForSystem(sys);
        bool isLand = w > h;
        string? customBezel = skin == SpectrumConsoleSkin.CustomBezel ? s.GetCustomBezelPath(sys, isLand) : null;
        string skinKey = $"{(int)sys}:{(int)skin}:{(int)w}x{(int)h}:{(int)vp.X},{(int)vp.Y}:{(int)vp.Width}x{(int)vp.Height}:{s.SkinNightDimming}:{customBezel}";
        if (skinKey != _lastSkinKey)
        {
            _lastSkinKey = skinKey;
            var pal = SpectrumConsoleSkinRenderer.GetPalette(skin, sys);
            _chassisImage.Source = SpectrumConsoleSkinRenderer.RenderChassis((int)w, (int)h, vp, pal, s.SkinNightDimming, customBezel);
        }
    }

    private void ToggleVirtualKeyboard()
    {
        _virtualKeyboard.IsVisible = !_virtualKeyboard.IsVisible;
        StormSpectrumUiState.Instance.Settings.VirtualKeyboardVisible = _virtualKeyboard.IsVisible;
        StormSpectrumUiState.Instance.SaveSettings();
    }

    private void ToggleTapeOverlay()
    {
        _tapeDeckOverlay.IsVisible = !_tapeDeckOverlay.IsVisible;
        StormSpectrumUiState.Instance.Settings.TapeDeckOverlayVisible = _tapeDeckOverlay.IsVisible;
        StormSpectrumUiState.Instance.SaveSettings();
    }

    private void CycleSystemSkin()
    {
        var state = StormSpectrumUiState.Instance;
        var sys = state.Emulator.ActiveSystem;
        var palettes = SpectrumConsoleSkinRenderer.GetPalettesForSystem(sys);
        var current = state.Settings.GetSkinForSystem(sys);
        int idx = -1;
        for (int i = 0; i < palettes.Count; i++)
        {
            if (palettes[i].Skin == current) { idx = i; break; }
        }
        SpectrumConsoleSkin next = idx < 0 ? palettes[0].Skin : (idx == palettes.Count - 1 ? SpectrumConsoleSkin.None : palettes[idx + 1].Skin);
        state.Settings.SetSkinForSystem(sys, next);
        state.Settings.Enable3DConsoleShell = next != SpectrumConsoleSkin.None;
        state.SaveSettings();
        state.NotifySkinOrOverlayChanged();
        state.NotifyStatus($"Skin: {SpectrumConsoleSkinRenderer.GetPalette(next, sys).DisplayName}");
    }

    private void PerformRewind()
    {
        if (StormSpectrumUiState.Instance.Emulator.IsHardcoreMode)
        {
            StormSpectrumUiState.Instance.NotifyStatus(SpectrumLoc.T("RaHardcoreRewindBlocked"));
            return;
        }
        if (StormSpectrumUiState.Instance.Emulator.RewindStep())
        {
            StormSpectrumUiState.Instance.NotifyStatus("Rewind -1");
        }
    }

    private void ToggleFastForward()
    {
        var emu = StormSpectrumUiState.Instance.Emulator;
        float mult = StormSpectrumUiState.Instance.Settings.FastForwardMultiplier;
        bool next = !emu.IsFastForward;
        emu.SetFastForward(next, mult);
        UpdateSpeedHudVisuals();
    }

    private void TogglePauseMenu()
    {
        if (_bootSplash.IsVisible) { _bootSplash.Dismiss(); return; }
        StormSpectrumUiState.Instance.TogglePause();
    }

    private void TakeScreenshot()
    {
        byte[] buf = [];
        if (StormSpectrumUiState.Instance.Emulator.CopyCurrentFrameBgra(ref buf, out int w, out int h) <= 0) return;
        Directory.CreateDirectory(StormSpectrumPaths.ScreenshotsDirectory);
        string file = Path.Combine(StormSpectrumPaths.ScreenshotsDirectory, $"SPECTRUM_{DateTime.Now:yyyyMMdd_HHmmss}.png");
        BitmapHelper.SaveBgraPng(buf, w, h, file);
        StormSpectrumUiState.Instance.NotifyStatus($"Screenshot saved: {Path.GetFileName(file)}");
    }

    public bool HandleTunnelKeyDown(KeyEventArgs e)
    {
        if (!StormSpectrumUiState.Instance.IsEmulationActive) return false;
        var bindings = StormSpectrumUiState.Instance.Settings.KeyBindings;
        if (e.Key == Key.Escape || MatchesBinding(bindings, "OpenMenu", Key.F1, e.Key))
        {
            TogglePauseMenu();
            return true;
        }
        return false;
    }

    private void OnViewportKeyDown(object? sender, KeyEventArgs e)
    {
        var state = StormSpectrumUiState.Instance;
        if (!state.IsEmulationActive) return;

        var preBindings = state.Settings.KeyBindings;
        if (e.Key == Key.Escape || MatchesBinding(preBindings, "OpenMenu", Key.F1, e.Key))
        {
            TogglePauseMenu();
            e.Handled = true;
            return;
        }
        if (state.IsPaused) return;

        var bindings = state.Settings.KeyBindings;
        if (MatchesBinding(bindings, "ToggleKeyboard", Key.F6, e.Key)) { ToggleVirtualKeyboard(); e.Handled = true; return; }
        if (MatchesBinding(bindings, "TapePlayStop", Key.F7, e.Key))
        {
            var emu = state.Emulator;
            if (emu.GetTapeStatus().Playing) emu.TapeStop(); else emu.TapePlay();
            e.Handled = true;
            return;
        }
        if (MatchesBinding(bindings, "QuickSave", Key.F5, e.Key)) { state.Emulator.SaveState(_activeSlot); e.Handled = true; return; }
        if (MatchesBinding(bindings, "QuickLoad", Key.F8, e.Key)) { state.Emulator.LoadState(_activeSlot); e.Handled = true; return; }
        if (MatchesBinding(bindings, "HoldFastForward", Key.LeftShift, e.Key))
        {
            if (!state.Emulator.IsFastForward) ToggleFastForward();
            e.Handled = true;
            return;
        }
        if (MatchesBinding(bindings, "FastForward", Key.F9, e.Key))
        {
            if (string.Equals(state.Settings.FastForwardMode, "hold", StringComparison.OrdinalIgnoreCase))
            {
                if (!state.Emulator.IsFastForward) ToggleFastForward();
            }
            else
            {
                ToggleFastForward();
            }
            e.Handled = true;
            return;
        }
        if (MatchesBinding(bindings, "Rewind", Key.F10, e.Key)) { state.Emulator.SetKeyboardRewindHold(true); e.Handled = true; return; }

        uint joyBit = MapJoystickBit(bindings, e.Key);
        if (joyBit != 0)
        {
            _keyboardJoyMask |= joyBit;
            state.Emulator.SetKeyboardJoystickMask(_keyboardJoyMask);
            e.Handled = true;
        }

        if (state.Settings.PhysicalKeyboardPassthrough && joyBit == 0)
        {
            StormVKey vk = MapAvaloniaKeyToSpectrumVKey(e.Key);
            if (vk != StormVKey.None)
            {
                state.Emulator.SetKey(vk, true);
                e.Handled = true;
            }
        }
    }

    private void OnViewportKeyUp(object? sender, KeyEventArgs e)
    {
        var state = StormSpectrumUiState.Instance;
        if (!state.IsEmulationActive) return;

        var upBindings = state.Settings.KeyBindings;
        if (MatchesBinding(upBindings, "Rewind", Key.F10, e.Key))
        {
            state.Emulator.SetKeyboardRewindHold(false);
            e.Handled = true;
            return;
        }
        if (MatchesBinding(upBindings, "HoldFastForward", Key.LeftShift, e.Key) ||
            (string.Equals(state.Settings.FastForwardMode, "hold", StringComparison.OrdinalIgnoreCase) &&
             MatchesBinding(upBindings, "FastForward", Key.F9, e.Key)))
        {
            if (state.Emulator.IsFastForward) ToggleFastForward();
            e.Handled = true;
            return;
        }

        uint joyBit = MapJoystickBit(state.Settings.KeyBindings, e.Key);
        if (joyBit != 0)
        {
            _keyboardJoyMask &= ~joyBit;
            state.Emulator.SetKeyboardJoystickMask(_keyboardJoyMask);
            e.Handled = true;
        }

        if (state.Settings.PhysicalKeyboardPassthrough && joyBit == 0)
        {
            StormVKey vk = MapAvaloniaKeyToSpectrumVKey(e.Key);
            if (vk != StormVKey.None)
            {
                state.Emulator.SetKey(vk, false);
                e.Handled = true;
            }
        }
    }

    private void ReleaseAllInput()
    {
        StormSpectrumUiState.Instance.Emulator.SetKeyboardRewindHold(false);
        _keyboardJoyMask = 0;
        StormSpectrumUiState.Instance.Emulator.SetKeyboardJoystickMask(0);
        StormSpectrumUiState.Instance.Emulator.ReleaseAllKeys();
    }

    private static bool MatchesBinding(IReadOnlyDictionary<string, string> bindings, string name, Key fallback, Key pressed)
    {
        if (bindings.TryGetValue(name, out string? raw) && Enum.TryParse<Key>(raw, true, out Key configured))
            return pressed == configured;
        return pressed == fallback;
    }

    private static uint MapJoystickBit(IReadOnlyDictionary<string, string> bindings, Key key)
    {
        if (MatchesBinding(bindings, "JoyUp", Key.Up, key)) return (uint)StormJoyMask.Up;
        if (MatchesBinding(bindings, "JoyDown", Key.Down, key)) return (uint)StormJoyMask.Down;
        if (MatchesBinding(bindings, "JoyLeft", Key.Left, key)) return (uint)StormJoyMask.Left;
        if (MatchesBinding(bindings, "JoyRight", Key.Right, key)) return (uint)StormJoyMask.Right;
        if (MatchesBinding(bindings, "JoyFire1", Key.RightAlt, key)) return (uint)StormJoyMask.Fire1;
        if (MatchesBinding(bindings, "JoyFire2", Key.RightCtrl, key)) return (uint)StormJoyMask.Fire2;
        return 0u;
    }

    private static StormVKey MapAvaloniaKeyToSpectrumVKey(Key key) => key switch
    {
        Key.D0 or Key.NumPad0 => StormVKey.D0,
        Key.D1 or Key.NumPad1 => StormVKey.D1,
        Key.D2 or Key.NumPad2 => StormVKey.D2,
        Key.D3 or Key.NumPad3 => StormVKey.D3,
        Key.D4 or Key.NumPad4 => StormVKey.D4,
        Key.D5 or Key.NumPad5 => StormVKey.D5,
        Key.D6 or Key.NumPad6 => StormVKey.D6,
        Key.D7 or Key.NumPad7 => StormVKey.D7,
        Key.D8 or Key.NumPad8 => StormVKey.D8,
        Key.D9 or Key.NumPad9 => StormVKey.D9,
        Key.A => StormVKey.A,
        Key.B => StormVKey.B,
        Key.C => StormVKey.C,
        Key.D => StormVKey.D,
        Key.E => StormVKey.E,
        Key.F => StormVKey.F,
        Key.G => StormVKey.G,
        Key.H => StormVKey.H,
        Key.I => StormVKey.I,
        Key.J => StormVKey.J,
        Key.K => StormVKey.K,
        Key.L => StormVKey.L,
        Key.M => StormVKey.M,
        Key.N => StormVKey.N,
        Key.O => StormVKey.O,
        Key.P => StormVKey.P,
        Key.Q => StormVKey.Q,
        Key.R => StormVKey.R,
        Key.S => StormVKey.S,
        Key.T => StormVKey.T,
        Key.U => StormVKey.U,
        Key.V => StormVKey.V,
        Key.W => StormVKey.W,
        Key.X => StormVKey.X,
        Key.Y => StormVKey.Y,
        Key.Z => StormVKey.Z,
        Key.Enter or Key.Return => StormVKey.Enter,
        Key.Space => StormVKey.Space,
        Key.LeftShift or Key.RightShift => StormVKey.CapsShift,
        Key.LeftCtrl or Key.RightCtrl or Key.LeftAlt or Key.RightAlt => StormVKey.SymbolShift,
        Key.Back => StormVKey.Backspace,
        Key.Tab => StormVKey.Tab,
        Key.Up => StormVKey.Up,
        Key.Down => StormVKey.Down,
        Key.Left => StormVKey.Left,
        Key.Right => StormVKey.Right,
        Key.F1 => StormVKey.F1,
        Key.F2 => StormVKey.F2,
        Key.F3 => StormVKey.F3,
        Key.F4 => StormVKey.F4,
        Key.F5 => StormVKey.F5,
        Key.OemComma => StormVKey.Comma,
        Key.OemPeriod => StormVKey.Period,
        Key.OemQuestion => StormVKey.Slash,
        Key.OemSemicolon => StormVKey.Semicolon,
        Key.OemQuotes => StormVKey.Quote,
        Key.OemMinus or Key.Subtract => StormVKey.Minus,
        Key.OemPlus or Key.Add => StormVKey.Equal,
        Key.OemOpenBrackets => StormVKey.LBracket,
        Key.OemCloseBrackets => StormVKey.RBracket,
        Key.OemPipe => StormVKey.Backslash,
        _ => StormVKey.None
    };

    private void RebuildCustomMacroBar()
    {
        _customMacroWrap.Children.Clear();
        var state = StormSpectrumUiState.Instance;
        var s = state.Settings;
        bool touchAllowed = s.ShowTouchControls && !(s.HideTouchOnGamepad && state.Emulator.IsGamepadConnected);
        if (!touchAllowed || !s.ShowCustomMacroBar || !state.IsEmulationActive)
        {
            _customMacroBar.IsVisible = false;
            return;
        }

        var buttons = s.ResolveEffectiveCustomButtons(state.Emulator.ActiveRomKey);
        if (buttons.Count == 0)
        {
            _customMacroBar.IsVisible = false;
            return;
        }

        foreach (var btn in buttons)
        {
            Color c;
            try { c = Color.Parse(string.IsNullOrWhiteSpace(btn.ColorHex) ? "#06B6D4" : btn.ColorHex); }
            catch { c = Color.Parse("#06B6D4"); }

            var bCopy = btn;
            var pill = new Border
            {
                Height = 28,
                Margin = new Thickness(3, 2),
                Padding = new Thickness(11, 0),
                CornerRadius = new CornerRadius(7),
                Background = new SolidColorBrush(Color.FromArgb(75, c.R, c.G, c.B)),
                BorderBrush = new SolidColorBrush(c),
                BorderThickness = new Thickness(1),
                Cursor = new Cursor(StandardCursorType.Hand),
                Child = new TextBlock
                {
                    Text = string.IsNullOrWhiteSpace(bCopy.Label) ? bCopy.PrimaryKey.ToString() : bCopy.Label,
                    FontSize = 11,
                    FontWeight = FontWeight.Bold,
                    Foreground = Brushes.White,
                    VerticalAlignment = VerticalAlignment.Center
                }
            };

            void SetActive(bool pressed)
            {
                var emu = StormSpectrumUiState.Instance.Emulator;
                if (bCopy.PrimaryKey != StormVKey.None) emu.SetKey(bCopy.PrimaryKey, pressed);
                if (bCopy.SecondaryKey != StormVKey.None) emu.SetKey(bCopy.SecondaryKey, pressed);
                if (bCopy.JoyMask != StormJoyMask.None)
                {
                    if (pressed) _keyboardJoyMask |= (uint)bCopy.JoyMask;
                    else _keyboardJoyMask &= ~(uint)bCopy.JoyMask;
                    emu.SetKeyboardJoystickMask(_keyboardJoyMask);
                }
            }

            pill.PointerPressed += (_, e) =>
            {
                e.Handled = true;
                AuroraTactileFeedbackService.Instance.PlayClick();
                SetActive(true);
            };
            pill.PointerReleased += (_, e) =>
            {
                e.Handled = true;
                SetActive(false);
            };
            pill.PointerExited += (_, _) => SetActive(false);
            _customMacroWrap.Children.Add(pill);
        }
        _customMacroBar.IsVisible = true;
    }

    private static (Border Btn, TextBlock Label) CreateHudPillPair(AuroraIconKind icon, string text, string hex, Action? onClick)
    {
        Color c = Color.Parse(hex);
        var lbl = new TextBlock { Text = text, FontSize = 10.5, FontWeight = FontWeight.SemiBold, Foreground = Brushes.White, VerticalAlignment = VerticalAlignment.Center };
        var b = new Border
        {
            Height = 28,
            Margin = new Thickness(0, 0, 5, 0),
            Padding = new Thickness(9, 0),
            CornerRadius = new CornerRadius(7),
            Background = new SolidColorBrush(Color.FromArgb(52, c.R, c.G, c.B)),
            BorderBrush = new SolidColorBrush(Color.FromArgb(148, c.R, c.G, c.B)),
            BorderThickness = new Thickness(1),
            Cursor = new Cursor(StandardCursorType.Hand),
            Child = new StackPanel
            {
                Orientation = Orientation.Horizontal,
                Spacing = 5,
                VerticalAlignment = VerticalAlignment.Center,
                Children = { new AuroraVectorIcon { Kind = icon, Size = 13, VerticalAlignment = VerticalAlignment.Center }, lbl }
            }
        };
        if (onClick != null)
        {
            b.PointerPressed += (_, e) =>
            {
                e.Handled = true;
                AuroraTactileFeedbackService.Instance.PlayClick();
                onClick();
            };
        }
        return (b, lbl);
    }
}
