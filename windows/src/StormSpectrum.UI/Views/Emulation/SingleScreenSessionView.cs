// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using Avalonia;
using Avalonia.Controls;
using Avalonia.Input;
using Avalonia.Layout;
using Avalonia.Media;
using Avalonia.Media.Imaging;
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
/// Full Spectrum/Sinclair/Soviet-clone emulation stage with:
/// - SkiaLcdViewportControl (GPU SkSL shaders + zero-alloc frames)
/// - 34 procedural 3D hardware chassis skins
/// - Physical Keyboard Passthrough (A-Z, 0-9, Enter, Space, Shift->CapsShift, Ctrl/Alt->SymbolShift, Arrows, F1-F5, Backspace, punctuation)
/// - Toggleable VirtualKeyboardView & TapeDeckOverlay
/// - Console3DBootView & EmulationPauseOverlay
/// </summary>
public class SingleScreenSessionView : Grid
{
    private readonly Border _hudBar;
    private readonly TextBlock _statsText;
    private readonly TextBlock _ffText;
    private readonly Grid _stageHost;
    private readonly Image _chassisImage;
    private readonly SkiaLcdViewportControl _lcdViewport;
    private readonly TapeDeckOverlay _tapeDeckOverlay;
    private readonly VirtualKeyboardView _virtualKeyboard;
    private readonly Console3DBootView _bootSplash;
    private readonly EmulationPauseOverlay _pauseOverlay;
    private readonly DispatcherTimer _uiTimer;

    private int _lcdW;
    private int _lcdH;
    private Rect _lastViewportRect;
    private StormSpectrumSystem _lastSkinSystem = (StormSpectrumSystem)(-1);
    private string _lastSkinKey = string.Empty;
    private uint _keyboardJoyMask;
    private int _activeSlot;

    public SingleScreenSessionView()
    {
        Background = Brushes.Black;
        Focusable = true;
        RowDefinitions = new RowDefinitions("Auto,*,Auto");

        // Top HUD Bar
        _hudBar = new Border
        {
            MinHeight = 38,
            Background = new SolidColorBrush(Color.FromArgb(232, 12, 16, 28)),
            BorderBrush = new SolidColorBrush(Color.FromArgb(55, 255, 255, 255)),
            BorderThickness = new Thickness(0, 0, 0, 1),
            Padding = new Thickness(10, 4)
        };

        var hudGrid = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto"), ColumnSpacing = 10 };
        var actionsWrap = new WrapPanel { Orientation = Orientation.Horizontal, VerticalAlignment = VerticalAlignment.Center };

        actionsWrap.Children.Add(CreateHudPill(AuroraIconKind.ShaderPrism, SpectrumLoc.T("HudSkinBtn"), "#8B5CF6", CycleSystemSkin));
        actionsWrap.Children.Add(CreateHudPill(AuroraIconKind.DualScreenLayout, SpectrumLoc.T("HudKeyboardBtn"), "#06B6D4", ToggleVirtualKeyboard));
        actionsWrap.Children.Add(CreateHudPill(AuroraIconKind.PlayPrism, SpectrumLoc.T("HudTapeBtn"), "#10B981", ToggleTapeOverlay));
        actionsWrap.Children.Add(CreateHudPill(AuroraIconKind.RewindVortex, SpectrumLoc.T("HudRewindBtn"), "#38BDF8", PerformRewind));

        var (ffBtn, ffLbl) = CreateHudPillPair(AuroraIconKind.FastForwardBolt, "1x", "#F59E0B", ToggleFastForward);
        _ffText = ffLbl;
        actionsWrap.Children.Add(ffBtn);

        actionsWrap.Children.Add(CreateHudPill(AuroraIconKind.FullScreenExpand, SpectrumLoc.T("HudFullscreenBtn"), "#0EA5E9", () => StormSpectrumUiState.Instance.RequestToggleFullscreen()));
        actionsWrap.Children.Add(CreateHudPill(AuroraIconKind.SaveSlotRibbon, SpectrumLoc.T("HudSaveStateBtn"), "#10B981", () => StormSpectrumUiState.Instance.Emulator.SaveState(_activeSlot)));
        actionsWrap.Children.Add(CreateHudPill(AuroraIconKind.LoadSlotArrow, SpectrumLoc.T("HudLoadStateBtn"), "#3B82F6", () => StormSpectrumUiState.Instance.Emulator.LoadState(_activeSlot)));
        actionsWrap.Children.Add(CreateHudPill(AuroraIconKind.ScreenshotCamera, SpectrumLoc.T("HudScreenshotBtn"), "#EC4899", TakeScreenshot));
        actionsWrap.Children.Add(CreateHudPill(AuroraIconKind.PauseTwin, SpectrumLoc.T("HudPauseBtn"), "#F59E0B", TogglePauseMenu));
        actionsWrap.Children.Add(CreateHudPill(AuroraIconKind.StopOctagon, SpectrumLoc.T("HudExitBtn"), "#EF4444", () => StormSpectrumUiState.Instance.StopEmulation()));

        hudGrid.Children.Add(actionsWrap);

        _statsText = new TextBlock
        {
            Text = "50.1 FPS",
            FontSize = 11,
            FontWeight = FontWeight.SemiBold,
            Foreground = new SolidColorBrush(Color.Parse("#CBD5E1")),
            HorizontalAlignment = HorizontalAlignment.Right,
            VerticalAlignment = VerticalAlignment.Center
        };
        hudGrid.Children.Add(_statsText);
        Grid.SetColumn(_statsText, 1);
        _hudBar.Child = hudGrid;
        Children.Add(_hudBar);

        // Stage Viewport
        _stageHost = new Grid { ClipToBounds = true, Background = new SolidColorBrush(Color.Parse("#070911")) };
        _chassisImage = new Image { Stretch = Stretch.Fill, IsHitTestVisible = false };
        _lcdViewport = new SkiaLcdViewportControl
        {
            HorizontalAlignment = HorizontalAlignment.Left,
            VerticalAlignment = VerticalAlignment.Top,
            IsHitTestVisible = false
        };
        _tapeDeckOverlay = new TapeDeckOverlay { IsVisible = StormSpectrumUiState.Instance.Settings.TapeDeckOverlayVisible };

        _stageHost.Children.Add(_chassisImage);
        _stageHost.Children.Add(_lcdViewport);
        _stageHost.Children.Add(_tapeDeckOverlay);

        _stageHost.PropertyChanged += (_, ch) =>
        {
            if (ch.Property == BoundsProperty)
            {
                _lastSkinKey = string.Empty;
                LayoutViewportAndSkin();
            }
        };

        Children.Add(_stageHost);
        Grid.SetRow(_stageHost, 1);

        // Virtual Keyboard Drawer
        _virtualKeyboard = new VirtualKeyboardView { IsVisible = StormSpectrumUiState.Instance.Settings.VirtualKeyboardVisible };
        Children.Add(_virtualKeyboard);
        Grid.SetRow(_virtualKeyboard, 2);

        // Boot Splash & Pause Overlay (span full control)
        _bootSplash = new Console3DBootView();
        Children.Add(_bootSplash);
        Grid.SetRowSpan(_bootSplash, 3);

        _pauseOverlay = new EmulationPauseOverlay { IsVisible = false };
        _pauseOverlay.ResumeRequested += () => StormSpectrumUiState.Instance.SetPaused(false);
        _pauseOverlay.StopRequested += () => StormSpectrumUiState.Instance.StopEmulation();
        _pauseOverlay.SaveSlotRequested += slot => { _activeSlot = slot; StormSpectrumUiState.Instance.Emulator.SaveState(slot); };
        _pauseOverlay.LoadSlotRequested += slot => { _activeSlot = slot; StormSpectrumUiState.Instance.Emulator.LoadState(slot); StormSpectrumUiState.Instance.SetPaused(false); };
        _pauseOverlay.RewindRequested += PerformRewind;
        _pauseOverlay.ResetRequested += () => { StormSpectrumUiState.Instance.Emulator.Reset(); StormSpectrumUiState.Instance.SetPaused(false); };
        Children.Add(_pauseOverlay);
        Grid.SetRowSpan(_pauseOverlay, 3);

        _uiTimer = new DispatcherTimer { Interval = TimeSpan.FromMilliseconds(16) };
        _uiTimer.Tick += OnFrameTimerTick;

        KeyDown += OnViewportKeyDown;
        KeyUp += OnViewportKeyUp;
        LostFocus += (_, _) => ReleaseAllInput();

        var state = StormSpectrumUiState.Instance;
        state.EmulationStarted += OnEmulationStarted;
        state.EmulationStopped += OnEmulationStopped;
        state.SkinOrOverlayChanged += () => Dispatcher.UIThread.Post(() =>
        {
            _lastSkinKey = string.Empty;
            LayoutViewportAndSkin();
        });
        state.StateChanged += () => Dispatcher.UIThread.Post(SyncPauseOverlayState);
        state.FullscreenChanged += fs => _hudBar.IsVisible = !fs;
    }

    private void OnEmulationStarted(SpectrumRomRecord? _)
    {
        Dispatcher.UIThread.Post(() =>
        {
            var state = StormSpectrumUiState.Instance;
            _lcdViewport.ResetHistory();
            _lastSkinKey = string.Empty;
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
            _pauseOverlay.IsVisible = false;
            _bootSplash.Dismiss();
            _keyboardJoyMask = 0;
            _hudBar.IsVisible = true;
        });
    }

    private void SyncPauseOverlayState()
    {
        bool paused = StormSpectrumUiState.Instance.IsEmulationActive && StormSpectrumUiState.Instance.IsPaused;
        _pauseOverlay.IsVisible = paused;
        if (paused) _pauseOverlay.RefreshOverlay();
    }

    private void OnFrameTimerTick(object? sender, EventArgs e)
    {
        var state = StormSpectrumUiState.Instance;
        if (!state.IsEmulationActive || !IsVisible) return;

        var emu = state.Emulator;
        var s = state.Settings;
        _lcdViewport.UpdateFromSession(emu, s.VideoFilter, s.FsrSharpness, s.FsrQualityMode, s.FrameGeneration, s.Depth3dMode, s.Depth3dStrength);

        if (_lcdViewport.SourceWidth > 0 && _lcdViewport.SourceHeight > 0 &&
            (_lcdW != _lcdViewport.SourceWidth || _lcdH != _lcdViewport.SourceHeight || _lastSkinSystem != emu.ActiveSystem))
        {
            _lcdW = _lcdViewport.SourceWidth;
            _lcdH = _lcdViewport.SourceHeight;
            _lastSkinSystem = emu.ActiveSystem;
            LayoutViewportAndSkin();
        }

        var metrics = state.LastMetrics;
        _statsText.Text = $"{metrics.MeasuredFps:F1} FPS | {metrics.Compiler.EstimatedMhz:F1} MHz | {metrics.ActiveEngine}";
        if (_tapeDeckOverlay.IsVisible)
        {
            _tapeDeckOverlay.UpdateFromSnapshot(metrics.Tape);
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
        string skinKey = $"{(int)sys}:{(int)skin}:{(int)w}x{(int)h}:{(int)vp.X},{(int)vp.Y}:{(int)vp.Width}x{(int)vp.Height}:{s.SkinNightDimming}";
        if (skinKey != _lastSkinKey)
        {
            _lastSkinKey = skinKey;
            var pal = SpectrumConsoleSkinRenderer.GetPalette(skin);
            _chassisImage.Source = SpectrumConsoleSkinRenderer.RenderChassis((int)w, (int)h, vp, pal, s.SkinNightDimming);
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
        state.NotifySkinOrOverlayChanged();
        state.NotifyStatus($"Skin: {SpectrumConsoleSkinRenderer.GetPalette(next).DisplayName}");
    }

    private void PerformRewind()
    {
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
        _ffText.Text = next ? $"{mult:F0}x" : "1x";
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
        if (e.Key == Key.Escape)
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

        if (e.Key == Key.Escape)
        {
            TogglePauseMenu();
            e.Handled = true;
            return;
        }
        if (state.IsPaused) return;

        // Function shortcuts
        if (e.Key == Key.F6) { ToggleVirtualKeyboard(); e.Handled = true; return; }
        if (e.Key == Key.F7)
        {
            var emu = state.Emulator;
            if (emu.GetTapeStatus().Playing) emu.TapeStop(); else emu.TapePlay();
            e.Handled = true;
            return;
        }
        if (e.Key == Key.F5) { state.Emulator.SaveState(_activeSlot); e.Handled = true; return; }
        if (e.Key == Key.F8) { state.Emulator.LoadState(_activeSlot); e.Handled = true; return; }
        if (e.Key == Key.F9) { ToggleFastForward(); e.Handled = true; return; }
        if (e.Key == Key.F10) { PerformRewind(); e.Handled = true; return; }

        // Joystick direction + fire mappings (arrows + RightAlt/RightCtrl)
        uint joyBit = MapJoystickBit(e.Key);
        if (joyBit != 0)
        {
            _keyboardJoyMask |= joyBit;
            state.Emulator.SetKeyboardJoystickMask(_keyboardJoyMask);
        }

        // Physical Keyboard Passthrough to Spectrum matrix
        if (state.Settings.PhysicalKeyboardPassthrough)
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

        uint joyBit = MapJoystickBit(e.Key);
        if (joyBit != 0)
        {
            _keyboardJoyMask &= ~joyBit;
            state.Emulator.SetKeyboardJoystickMask(_keyboardJoyMask);
        }

        if (state.Settings.PhysicalKeyboardPassthrough)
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
        _keyboardJoyMask = 0;
        StormSpectrumUiState.Instance.Emulator.SetKeyboardJoystickMask(0);
        StormSpectrumUiState.Instance.Emulator.ReleaseAllKeys();
    }

    private static uint MapJoystickBit(Key key) => key switch
    {
        Key.Up => (uint)StormJoyMask.Up,
        Key.Down => (uint)StormJoyMask.Down,
        Key.Left => (uint)StormJoyMask.Left,
        Key.Right => (uint)StormJoyMask.Right,
        Key.RightAlt => (uint)StormJoyMask.Fire1,
        Key.RightCtrl => (uint)StormJoyMask.Fire2,
        _ => 0u
    };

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

    private static Border CreateHudPill(AuroraIconKind icon, string text, string hex, Action onClick)
        => CreateHudPillPair(icon, text, hex, onClick).Btn;

    private static (Border Btn, TextBlock Label) CreateHudPillPair(AuroraIconKind icon, string text, string hex, Action onClick)
    {
        Color c = Color.Parse(hex);
        var lbl = new TextBlock { Text = text, FontSize = 10.5, FontWeight = FontWeight.SemiBold, Foreground = Brushes.White, VerticalAlignment = VerticalAlignment.Center };
        var b = new Border
        {
            Height = 28,
            Margin = new Thickness(0, 0, 5, 0),
            Padding = new Thickness(9, 0),
            CornerRadius = new CornerRadius(7),
            Background = new SolidColorBrush(Color.FromArgb(50, c.R, c.G, c.B)),
            BorderBrush = new SolidColorBrush(Color.FromArgb(145, c.R, c.G, c.B)),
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
        b.PointerPressed += (_, e) =>
        {
            e.Handled = true;
            AuroraTactileFeedbackService.Instance.PlayClick();
            onClick();
        };
        return (b, lbl);
    }
}
