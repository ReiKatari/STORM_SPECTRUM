// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using Avalonia;
using Avalonia.Controls;
using Avalonia.Input;
using Avalonia.Layout;
using Avalonia.Media;
using StormSpectrum.Core.Localization;
using StormSpectrum.Core.Native;
using StormSpectrum.UI.Common;

namespace StormSpectrum.UI.Views.Emulation;

/// <summary>
/// Toggleable on-screen ZX Spectrum 40-key rubber/Next/QL/ZX81/Ace keyboard + Kempston joystick pad
/// + quick BASIC keyword macros (LOAD "", RUN, LIST).
/// </summary>
public sealed class VirtualKeyboardView : Border
{
    private bool _capsShiftSticky;
    private bool _symbolShiftSticky;
    private Border? _capsBtn;
    private Border? _symBtn;
    private readonly TextBlock _modeBadge;

    public VirtualKeyboardView()
    {
        Background = new SolidColorBrush(Color.FromArgb(236, 13, 15, 26));
        BorderBrush = new SolidColorBrush(Color.FromArgb(120, 139, 92, 246));
        BorderThickness = new Thickness(0, 1, 0, 0);
        Padding = new Thickness(12, 8);

        var root = new StackPanel { Spacing = 6, HorizontalAlignment = HorizontalAlignment.Center };

        // Top quick-macro + shift status bar
        var topRow = new WrapPanel { Orientation = Orientation.Horizontal, HorizontalAlignment = HorizontalAlignment.Center };
        _modeBadge = new TextBlock
        {
            Text = SpectrumLoc.T("VkbTitle"),
            FontSize = 10.5,
            FontWeight = FontWeight.Black,
            Foreground = new SolidColorBrush(Color.Parse("#A78BFA")),
            VerticalAlignment = VerticalAlignment.Center,
            Margin = new Thickness(0, 0, 10, 0)
        };
        topRow.Children.Add(_modeBadge);

        topRow.Children.Add(CreateMacroButton("LOAD \"\"", () => StormSpectrumUiState.Instance.Emulator.TypeText("J\"\"\n"), "#10B981"));
        topRow.Children.Add(CreateMacroButton("RUN", () => StormSpectrumUiState.Instance.Emulator.TypeText("R\n"), "#06B6D4"));
        topRow.Children.Add(CreateMacroButton("LIST", () => StormSpectrumUiState.Instance.Emulator.TypeText("K\n"), "#3B82F6"));
        topRow.Children.Add(CreateMacroButton("BREAK", () => PulseKey(StormVKey.Break), "#EF4444"));
        topRow.Children.Add(CreateMacroButton("EDIT", () => PulseKey(StormVKey.Edit), "#F59E0B"));
        topRow.Children.Add(CreateMacroButton("EXTEND", () => PulseKey(StormVKey.Extend), "#EC4899"));
        root.Children.Add(topRow);

        // 4 Classic ZX Spectrum Rows + Arrow/Joystick Strip
        var row1 = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 4, HorizontalAlignment = HorizontalAlignment.Center };
        foreach (var (lbl, sub, vk) in new[]
        {
            ("1", "!", StormVKey.D1), ("2", "@", StormVKey.D2), ("3", "#", StormVKey.D3), ("4", "$", StormVKey.D4),
            ("5", "%", StormVKey.D5), ("6", "&", StormVKey.D6), ("7", "'", StormVKey.D7), ("8", "(", StormVKey.D8),
            ("9", ")", StormVKey.D9), ("0", "_", StormVKey.D0), ("DEL", "BS", StormVKey.Backspace)
        })
        {
            row1.Children.Add(CreateKeyCap(lbl, sub, vk, width: vk == StormVKey.Backspace ? 52 : 46));
        }
        root.Children.Add(row1);

        var row2 = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 4, HorizontalAlignment = HorizontalAlignment.Center };
        foreach (var (lbl, sub, vk) in new[]
        {
            ("Q", "PLOT", StormVKey.Q), ("W", "DRAW", StormVKey.W), ("E", "REM", StormVKey.E), ("R", "RUN", StormVKey.R),
            ("T", "RAND", StormVKey.T), ("Y", "RET", StormVKey.Y), ("U", "IF", StormVKey.U), ("I", "INP", StormVKey.I),
            ("O", "POKE", StormVKey.O), ("P", "PRINT", StormVKey.P)
        })
        {
            row2.Children.Add(CreateKeyCap(lbl, sub, vk));
        }
        root.Children.Add(row2);

        var row3 = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 4, HorizontalAlignment = HorizontalAlignment.Center };
        foreach (var (lbl, sub, vk) in new[]
        {
            ("A", "NEW", StormVKey.A), ("S", "SAVE", StormVKey.S), ("D", "DIM", StormVKey.D), ("F", "FOR", StormVKey.F),
            ("G", "GOTO", StormVKey.G), ("H", "GOSUB", StormVKey.H), ("J", "LOAD", StormVKey.J), ("K", "LIST", StormVKey.K),
            ("L", "LET", StormVKey.L), ("ENTER", "RET", StormVKey.Enter)
        })
        {
            row3.Children.Add(CreateKeyCap(lbl, sub, vk, width: vk == StormVKey.Enter ? 66 : 46, accent: vk == StormVKey.Enter ? "#10B981" : null));
        }
        root.Children.Add(row3);

        var row4 = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 4, HorizontalAlignment = HorizontalAlignment.Center };
        _capsBtn = CreateShiftToggle("CAPS", "SHIFT", () =>
        {
            _capsShiftSticky = !_capsShiftSticky;
            StormSpectrumUiState.Instance.Emulator.SetKey(StormVKey.CapsShift, _capsShiftSticky);
            UpdateShiftVisuals();
        }, 64);
        row4.Children.Add(_capsBtn);

        foreach (var (lbl, sub, vk) in new[]
        {
            ("Z", "COPY", StormVKey.Z), ("X", "CLEAR", StormVKey.X), ("C", "CONT", StormVKey.C), ("V", "CLS", StormVKey.V),
            ("B", "BORD", StormVKey.B), ("N", "NEXT", StormVKey.N), ("M", "PAUSE", StormVKey.M)
        })
        {
            row4.Children.Add(CreateKeyCap(lbl, sub, vk));
        }

        _symBtn = CreateShiftToggle("SYM", "SHIFT", () =>
        {
            _symbolShiftSticky = !_symbolShiftSticky;
            StormSpectrumUiState.Instance.Emulator.SetKey(StormVKey.SymbolShift, _symbolShiftSticky);
            UpdateShiftVisuals();
        }, 56);
        row4.Children.Add(_symBtn);
        row4.Children.Add(CreateKeyCap("SPACE", "BREAK", StormVKey.Space, width: 96));

        // D-Pad + Fire
        row4.Children.Add(CreateJoyButton("LEFT", StormJoyMask.Left));
        row4.Children.Add(CreateJoyButton("UP", StormJoyMask.Up));
        row4.Children.Add(CreateJoyButton("DOWN", StormJoyMask.Down));
        row4.Children.Add(CreateJoyButton("RIGHT", StormJoyMask.Right));
        row4.Children.Add(CreateJoyButton("FIRE", StormJoyMask.Fire1, "#EF4444"));
        root.Children.Add(row4);

        Child = root;
    }

    private void UpdateShiftVisuals()
    {
        if (_capsBtn != null)
        {
            _capsBtn.Background = new SolidColorBrush(_capsShiftSticky ? Color.Parse("#06B6D4") : Color.Parse("#1E2438"));
        }
        if (_symBtn != null)
        {
            _symBtn.Background = new SolidColorBrush(_symbolShiftSticky ? Color.Parse("#EC4899") : Color.Parse("#1E2438"));
        }
    }

    private Border CreateKeyCap(string label, string sub, StormVKey vkey, double width = 46, string? accent = null)
    {
        Color bg = accent != null ? Color.Parse(accent) : Color.Parse("#1B2032");
        var border = new Border
        {
            Width = width,
            Height = 36,
            CornerRadius = new CornerRadius(7),
            Background = new SolidColorBrush(Color.FromArgb(230, bg.R, bg.G, bg.B)),
            BorderBrush = new SolidColorBrush(Color.FromArgb(90, 255, 255, 255)),
            BorderThickness = new Thickness(1),
            Cursor = new Cursor(StandardCursorType.Hand),
            Child = new StackPanel
            {
                HorizontalAlignment = HorizontalAlignment.Center,
                VerticalAlignment = VerticalAlignment.Center,
                Spacing = 0,
                Children =
                {
                    new TextBlock { Text = label, FontSize = 11, FontWeight = FontWeight.Bold, Foreground = Brushes.White, HorizontalAlignment = HorizontalAlignment.Center },
                    new TextBlock { Text = sub, FontSize = 7.5, Foreground = new SolidColorBrush(Color.Parse("#94A3B8")), HorizontalAlignment = HorizontalAlignment.Center }
                }
            }
        };

        border.PointerPressed += (_, e) =>
        {
            e.Handled = true;
            border.Background = new SolidColorBrush(Color.Parse("#8B5CF6"));
            StormSpectrumUiState.Instance.Emulator.SetKey(vkey, true);
        };
        void Release()
        {
            border.Background = new SolidColorBrush(Color.FromArgb(230, bg.R, bg.G, bg.B));
            StormSpectrumUiState.Instance.Emulator.SetKey(vkey, false);
            if (_capsShiftSticky)
            {
                _capsShiftSticky = false;
                StormSpectrumUiState.Instance.Emulator.SetKey(StormVKey.CapsShift, false);
            }
            if (_symbolShiftSticky)
            {
                _symbolShiftSticky = false;
                StormSpectrumUiState.Instance.Emulator.SetKey(StormVKey.SymbolShift, false);
            }
            UpdateShiftVisuals();
        }
        border.PointerReleased += (_, e) => { e.Handled = true; Release(); };
        border.PointerCaptureLost += (_, _) => Release();
        return border;
    }

    private static Border CreateShiftToggle(string label, string sub, Action onClick, double width)
    {
        var border = new Border
        {
            Width = width,
            Height = 36,
            CornerRadius = new CornerRadius(7),
            Background = new SolidColorBrush(Color.Parse("#1E2438")),
            BorderBrush = new SolidColorBrush(Color.FromArgb(110, 255, 255, 255)),
            BorderThickness = new Thickness(1),
            Cursor = new Cursor(StandardCursorType.Hand),
            Child = new StackPanel
            {
                HorizontalAlignment = HorizontalAlignment.Center,
                VerticalAlignment = VerticalAlignment.Center,
                Children =
                {
                    new TextBlock { Text = label, FontSize = 10.5, FontWeight = FontWeight.Black, Foreground = Brushes.White, HorizontalAlignment = HorizontalAlignment.Center },
                    new TextBlock { Text = sub, FontSize = 7.5, Foreground = new SolidColorBrush(Color.Parse("#CBD5E1")), HorizontalAlignment = HorizontalAlignment.Center }
                }
            }
        };
        border.PointerPressed += (_, e) => { e.Handled = true; onClick(); };
        return border;
    }

    private static Border CreateJoyButton(string label, StormJoyMask mask, string hex = "#2563EB")
    {
        Color c = Color.Parse(hex);
        var border = new Border
        {
            MinWidth = 42,
            Height = 36,
            Padding = new Thickness(7, 0),
            CornerRadius = new CornerRadius(7),
            Background = new SolidColorBrush(Color.FromArgb(190, c.R, c.G, c.B)),
            BorderBrush = new SolidColorBrush(Color.FromArgb(140, 255, 255, 255)),
            BorderThickness = new Thickness(1),
            Cursor = new Cursor(StandardCursorType.Hand),
            Child = new TextBlock { Text = label, FontSize = 9.5, FontWeight = FontWeight.Black, Foreground = Brushes.White, HorizontalAlignment = HorizontalAlignment.Center, VerticalAlignment = VerticalAlignment.Center }
        };
        border.PointerPressed += (_, e) => { e.Handled = true; StormSpectrumUiState.Instance.Emulator.SetOverlayJoystickMask((uint)mask); };
        border.PointerReleased += (_, e) => { e.Handled = true; StormSpectrumUiState.Instance.Emulator.SetOverlayJoystickMask(0); };
        border.PointerCaptureLost += (_, _) => StormSpectrumUiState.Instance.Emulator.SetOverlayJoystickMask(0);
        return border;
    }

    private static Border CreateMacroButton(string text, Action onClick, string hex)
    {
        Color c = Color.Parse(hex);
        var b = new Border
        {
            Height = 24,
            Margin = new Thickness(3, 0),
            Padding = new Thickness(9, 0),
            CornerRadius = new CornerRadius(6),
            Background = new SolidColorBrush(Color.FromArgb(65, c.R, c.G, c.B)),
            BorderBrush = new SolidColorBrush(c),
            BorderThickness = new Thickness(1),
            Cursor = new Cursor(StandardCursorType.Hand),
            Child = new TextBlock { Text = text, FontSize = 10, FontWeight = FontWeight.Bold, Foreground = Brushes.White, VerticalAlignment = VerticalAlignment.Center }
        };
        b.PointerPressed += (_, e) => { e.Handled = true; onClick(); };
        return b;
    }

    private static void PulseKey(StormVKey vk)
    {
        var emu = StormSpectrumUiState.Instance.Emulator;
        emu.SetKey(vk, true);
        Task.Delay(90).ContinueWith(_ => emu.SetKey(vk, false));
    }
}
