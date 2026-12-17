// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using Avalonia;
using Avalonia.Controls;
using Avalonia.Controls.Primitives;
using Avalonia.Input;
using Avalonia.Layout;
using Avalonia.Media;
using Avalonia.Platform.Storage;
using Avalonia.Threading;
using Storm.AuroraFluid.Kit.Controls;
using Storm.AuroraFluid.Kit.Services;
using StormSpectrum.Core.Configuration;
using StormSpectrum.Core.Localization;
using StormSpectrum.Core.Native;
using StormSpectrum.Core.Systems;
using StormSpectrum.UI.Common;
using StormSpectrum.UI.Views.Emulation;

namespace StormSpectrum.UI.Views.Sections;

/// <summary>
/// Full STORM DS Skins &amp; Overlays Studio for all 10 STORM SPECTRUM platforms
/// and 34 procedural 3D hardware skins with live SkiaSharp mini-renders, night dimming,
/// keyboard &amp; tape deck overlay toggles, screen geometry presets, and shaders.
/// </summary>
public class SkinsGalleryView : Grid
{
    private enum SkinCategoryFilter
    {
        All = 0,
        StudioBezels = 1,
        Shells3D = 2,
        CustomBezel = 3,
    }

    private readonly ComboBox _platformCombo;
    private readonly StackPanel _bodyStack;
    private readonly TextBlock _titleText;
    private readonly TextBlock _subtitleText;
    private StormSpectrumSystem _selectedSystem = StormSpectrumSystem.ZxSpectrum;
    private SkinCategoryFilter _categoryFilter = SkinCategoryFilter.All;
    private bool _suppressPlatformEvent;

    public SkinsGalleryView()
    {
        Margin = new Thickness(16, 8, 16, 12);
        RowDefinitions = new RowDefinitions("Auto,*");

        var headerCard = new AuroraGlassCard { Padding = new Thickness(16, 12), Margin = new Thickness(0, 0, 0, 10), SpotlightEnabled = true };
        var hStack = new StackPanel { Spacing = 8 };
        _titleText = new TextBlock { Text = SpectrumLoc.T("StudioTitle"), FontSize = 14.5, FontWeight = FontWeight.Bold, Foreground = StormThemeBrushes.Accent, TextWrapping = TextWrapping.Wrap };
        _subtitleText = new TextBlock { Text = SpectrumLoc.T("StudioSubtitle"), FontSize = 11.5, Foreground = StormThemeBrushes.SecondaryText, TextWrapping = TextWrapping.Wrap };
        hStack.Children.Add(_titleText);
        hStack.Children.Add(_subtitleText);

        _platformCombo = new ComboBox
        {
            ItemTemplate = StormDropdownIcons.ItemTemplate,
            MinWidth = 240,
            MaxWidth = 340,
            Height = 34,
            CornerRadius = new CornerRadius(8),
            HorizontalAlignment = HorizontalAlignment.Left
        };
        _platformCombo.SelectionChanged += (_, _) =>
        {
            if (_suppressPlatformEvent || _platformCombo.SelectedIndex < 0) return;
            var all = SpectrumSystems.All;
            _selectedSystem = all[Math.Clamp(_platformCombo.SelectedIndex, 0, all.Count - 1)].System;
            AuroraTactileFeedbackService.Instance.PlayClick();
            RefreshBody();
        };
        hStack.Children.Add(_platformCombo);
        headerCard.Content = hStack;
        Children.Add(headerCard);

        var scroll = new ScrollViewer { Padding = new Thickness(0, 0, 12, 0), HorizontalScrollBarVisibility = ScrollBarVisibility.Disabled };
        _bodyStack = new StackPanel { Spacing = 14 };
        scroll.Content = _bodyStack;
        Children.Add(scroll);
        Grid.SetRow(scroll, 1);

        SpectrumLoc.LanguageChanged += _ => Dispatcher.UIThread.Post(() =>
        {
            _titleText.Text = SpectrumLoc.T("StudioTitle");
            _subtitleText.Text = SpectrumLoc.T("StudioSubtitle");
            RefreshBody();
        });
        StormThemeBrushes.BindTheme(this, RefreshBody);
        RefreshBody();
    }

    public void RefreshBody()
    {
        _titleText.Foreground = StormThemeBrushes.Accent;
        _subtitleText.Foreground = StormThemeBrushes.SecondaryText;

        _suppressPlatformEvent = true;
        try
        {
            var platItems = new List<DropdownOptionItem>(SpectrumSystems.All.Count);
            int selPlatIdx = 0;
            for (int i = 0; i < SpectrumSystems.All.Count; i++)
            {
                var meta = SpectrumSystems.All[i];
                int count = SpectrumConsoleSkinRenderer.GetPalettesForSystem(meta.System).Count;
                platItems.Add(new DropdownOptionItem($"{meta.DisplayName} ({count})", StormDropdownIcons.GetPlatformIconFile(meta.System)));
                if (meta.System == _selectedSystem) selPlatIdx = i;
            }
            _platformCombo.ItemsSource = platItems.ToArray();
            _platformCombo.SelectedIndex = selPlatIdx;
        }
        finally
        {
            _suppressPlatformEvent = false;
        }

        _bodyStack.Children.Clear();
        var s = StormSpectrumUiState.Instance.Settings;
        var currentSkin = s.GetSkinForSystem(_selectedSystem);
        var palettes = SpectrumConsoleSkinRenderer.GetPalettesForSystem(_selectedSystem);

        // 0. Master 3D Console Shell Toggle
        var masterCard = new AuroraGlassCard { Padding = new Thickness(16), SpotlightEnabled = true };
        var masterGrid = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto"), ColumnSpacing = 12 };
        var masterText = new StackPanel { Spacing = 2, VerticalAlignment = VerticalAlignment.Center };
        masterText.Children.Add(new TextBlock
        {
            Text = SpectrumLoc.T("SetEnable3DShell"),
            FontSize = 13,
            FontWeight = FontWeight.Bold,
            Foreground = StormThemeBrushes.PrimaryText
        });
        masterText.Children.Add(new TextBlock
        {
            Text = SpectrumLoc.T("SetEnable3DShellSub"),
            FontSize = 11.5,
            Foreground = StormThemeBrushes.SecondaryText,
            TextWrapping = TextWrapping.Wrap
        });
        masterGrid.Children.Add(masterText);
        var masterToggle = new ToggleSwitch { IsChecked = s.Enable3DConsoleShell, VerticalAlignment = VerticalAlignment.Center };
        masterToggle.IsCheckedChanged += (_, _) =>
        {
            s.Enable3DConsoleShell = masterToggle.IsChecked == true;
            StormSpectrumUiState.Instance.SaveSettings();
            StormSpectrumUiState.Instance.NotifySkinOrOverlayChanged();
            RefreshBody();
        };
        masterGrid.Children.Add(masterToggle);
        Grid.SetColumn(masterToggle, 1);
        masterCard.Content = masterGrid;
        _bodyStack.Children.Add(masterCard);

        // 1. Studio Bezels & 3D Chassis Skin Catalog (64+ built-in + Custom PNG/WebP Bezel)
        var skinCard = new AuroraGlassCard { Padding = new Thickness(16), SpotlightEnabled = true };
        var skinStack = new StackPanel { Spacing = 10 };
        skinStack.Children.Add(new TextBlock
        {
            Text = SpectrumLoc.Format("StudioPickSkinFmt", $"{SpectrumSystems.GetDisplayName(_selectedSystem)} ({palettes.Count} / {SpectrumConsoleSkinRenderer.AllPalettes.Count})"),
            FontSize = 12,
            FontWeight = FontWeight.Bold,
            Foreground = StormThemeBrushes.Accent
        });

        // Category Filter Pills: All, Studio Bezels, 3D Shells, Custom Bezel
        var catRow = new WrapPanel { Orientation = Orientation.Horizontal, Margin = new Thickness(0, 2, 0, 4) };
        (SkinCategoryFilter Cat, string Label)[] cats =
        [
            (SkinCategoryFilter.All, SpectrumLoc.T("SkinCatAll")),
            (SkinCategoryFilter.StudioBezels, SpectrumLoc.T("SkinCatStudioBezels")),
            (SkinCategoryFilter.Shells3D, SpectrumLoc.T("SkinCat3DShells")),
            (SkinCategoryFilter.CustomBezel, SpectrumLoc.T("SkinCatCustomBezel")),
        ];
        foreach (var cat in cats)
        {
            bool catSel = _categoryFilter == cat.Cat;
            var catBtn = new AuroraVolumetricButton
            {
                IsHero = catSel,
                Height = 28,
                Margin = new Thickness(0, 0, 8, 4),
                Padding = new Thickness(12, 0)
            };
            catBtn.Content = new TextBlock
            {
                Text = cat.Label,
                FontSize = 11,
                FontWeight = catSel ? FontWeight.Bold : FontWeight.SemiBold,
                Foreground = catSel ? Brushes.White : StormThemeBrushes.PrimaryText,
                VerticalAlignment = VerticalAlignment.Center
            };
            var cCopy = cat.Cat;
            catBtn.Click += (_, _) =>
            {
                _categoryFilter = cCopy;
                RefreshBody();
            };
            catRow.Children.Add(catBtn);
        }
        skinStack.Children.Add(catRow);

        var filteredPalettes = _categoryFilter switch
        {
            SkinCategoryFilter.StudioBezels => palettes.Where(p => p.IsStudioBezel).ToList(),
            SkinCategoryFilter.Shells3D => palettes.Where(p => !p.IsStudioBezel).ToList(),
            SkinCategoryFilter.CustomBezel => [],
            _ => palettes.ToList(),
        };

        var wrap = new WrapPanel { Orientation = Orientation.Horizontal };
        if (_categoryFilter == SkinCategoryFilter.All)
        {
            wrap.Children.Add(CreateSkinTile(SpectrumConsoleSkinRenderer.GetPalette(SpectrumConsoleSkin.None, _selectedSystem), !s.Enable3DConsoleShell || currentSkin == SpectrumConsoleSkin.None, () =>
            {
                s.SetSkinForSystem(_selectedSystem, SpectrumConsoleSkin.None);
                s.Enable3DConsoleShell = false;
                StormSpectrumUiState.Instance.SaveSettings();
                StormSpectrumUiState.Instance.NotifySkinOrOverlayChanged();
                RefreshBody();
            }));
        }

        foreach (var pal in filteredPalettes)
        {
            bool active = s.Enable3DConsoleShell && pal.Skin == currentSkin;
            wrap.Children.Add(CreateSkinTile(pal, active, () =>
            {
                s.SetSkinForSystem(_selectedSystem, pal.Skin);
                s.Enable3DConsoleShell = true;
                StormSpectrumUiState.Instance.SaveSettings();
                StormSpectrumUiState.Instance.NotifySkinOrOverlayChanged();
                RefreshBody();
            }));
        }

        if (_categoryFilter is SkinCategoryFilter.All or SkinCategoryFilter.CustomBezel)
        {
            var customPal = SpectrumConsoleSkinRenderer.GetPalette(SpectrumConsoleSkin.CustomBezel, _selectedSystem);
            bool customActive = s.Enable3DConsoleShell && currentSkin == SpectrumConsoleSkin.CustomBezel;
            wrap.Children.Add(CreateSkinTile(customPal, customActive, () =>
            {
                s.SetSkinForSystem(_selectedSystem, SpectrumConsoleSkin.CustomBezel);
                s.Enable3DConsoleShell = true;
                StormSpectrumUiState.Instance.SaveSettings();
                StormSpectrumUiState.Instance.NotifySkinOrOverlayChanged();
                RefreshBody();
            }));
        }
        skinStack.Children.Add(wrap);

        // Custom PNG/WebP Bezel Import & Reset (Landscape + Portrait)
        string? landPath = s.GetCustomBezelPath(_selectedSystem, true);
        string? portPath = s.GetCustomBezelPath(_selectedSystem, false);
        var bezelBox = new Border
        {
            Padding = new Thickness(12, 10),
            CornerRadius = new CornerRadius(10),
            Background = StormThemeBrushes.RowSurface,
            BorderBrush = StormThemeBrushes.SubtleBorder,
            BorderThickness = new Thickness(1)
        };
        var bezelStack = new StackPanel { Spacing = 8 };
        bezelStack.Children.Add(new TextBlock
        {
            Text = SpectrumLoc.T("BezelCustomHeader"),
            FontSize = 12,
            FontWeight = FontWeight.Bold,
            Foreground = StormThemeBrushes.PrimaryText
        });
        bezelStack.Children.Add(new TextBlock
        {
            Text = SpectrumLoc.T("BezelCustomSub"),
            FontSize = 11,
            Foreground = StormThemeBrushes.SecondaryText,
            TextWrapping = TextWrapping.Wrap
        });

        var bezelBtnRow = new WrapPanel { Orientation = Orientation.Horizontal };
        var impLandBtn = new AuroraVolumetricButton { IsHero = true, Height = 30, Margin = new Thickness(0, 0, 8, 4), Padding = new Thickness(12, 0) };
        impLandBtn.Content = new TextBlock { Text = SpectrumLoc.T("BezelImportLandscapeBtn"), FontSize = 11, FontWeight = FontWeight.Bold, Foreground = Brushes.White, VerticalAlignment = VerticalAlignment.Center };
        impLandBtn.Click += async (_, _) => await PickAndImportCustomBezelAsync(true);
        bezelBtnRow.Children.Add(impLandBtn);

        var impPortBtn = new AuroraVolumetricButton { Height = 30, Margin = new Thickness(0, 0, 8, 4), Padding = new Thickness(12, 0) };
        impPortBtn.Content = new TextBlock { Text = SpectrumLoc.T("BezelImportPortraitBtn"), FontSize = 11, FontWeight = FontWeight.SemiBold, Foreground = StormThemeBrushes.PrimaryText, VerticalAlignment = VerticalAlignment.Center };
        impPortBtn.Click += async (_, _) => await PickAndImportCustomBezelAsync(false);
        bezelBtnRow.Children.Add(impPortBtn);

        if (landPath != null || portPath != null)
        {
            var resetCustomBtn = new AuroraVolumetricButton { Height = 30, Margin = new Thickness(0, 0, 8, 4), Padding = new Thickness(12, 0) };
            resetCustomBtn.Content = new TextBlock { Text = SpectrumLoc.T("BezelResetCustomBtn"), FontSize = 11, FontWeight = FontWeight.SemiBold, Foreground = new SolidColorBrush(Color.Parse("#EF4444")), VerticalAlignment = VerticalAlignment.Center };
            resetCustomBtn.Click += (_, _) =>
            {
                SpectrumConsoleSkinRenderer.ClearCustomBezel(_selectedSystem, true, s);
                SpectrumConsoleSkinRenderer.ClearCustomBezel(_selectedSystem, false, s);
                if (s.GetSkinForSystem(_selectedSystem) == SpectrumConsoleSkin.CustomBezel)
                {
                    s.SetSkinForSystem(_selectedSystem, SpectrumConsoleSkinRenderer.GetStudioHardwareBezelFor(_selectedSystem));
                }
                StormSpectrumUiState.Instance.SaveSettings();
                StormSpectrumUiState.Instance.NotifySkinOrOverlayChanged();
                RefreshBody();
            };
            bezelBtnRow.Children.Add(resetCustomBtn);
        }
        bezelStack.Children.Add(bezelBtnRow);
        bezelStack.Children.Add(new TextBlock
        {
            Text = $"{SpectrumLoc.T("BezelLandscapeStatus")}: {(landPath != null ? Path.GetFileName(landPath) : SpectrumLoc.T("CommonNone"))}  |  {SpectrumLoc.T("BezelPortraitStatus")}: {(portPath != null ? Path.GetFileName(portPath) : SpectrumLoc.T("CommonNone"))}",
            FontSize = 10.5,
            Foreground = StormThemeBrushes.SecondaryText,
            TextWrapping = TextWrapping.Wrap
        });
        bezelBox.Child = bezelStack;
        skinStack.Children.Add(bezelBox);

        var nightChk = new AuroraNeonCheckBox { Label = SpectrumLoc.T("StudioSkinDimmingLong"), IsChecked = s.SkinNightDimming };
        nightChk.IsCheckedChanged += (_, v) =>
        {
            s.SkinNightDimming = v;
            StormSpectrumUiState.Instance.NotifySkinOrOverlayChanged();
        };
        skinStack.Children.Add(nightChk);

        skinCard.Content = skinStack;
        _bodyStack.Children.Add(skinCard);

        // 2. Per-System Overlay, Tape Deck, Keyboard & Screen Geometry Card
        var prof = s.GetOverlayProfileForSystem(_selectedSystem);
        var scr = prof.ScreenRect ?? new ScreenRectSettings();
        prof.ScreenRect = scr;

        var ovCard = new AuroraGlassCard { Padding = new Thickness(16), SpotlightEnabled = true };
        var ovStack = new StackPanel { Spacing = 8 };
        ovStack.Children.Add(new TextBlock
        {
            Text = SpectrumLoc.Format("StudioOverlayProfileFmt", SpectrumSystems.GetDisplayName(_selectedSystem)),
            FontSize = 12,
            FontWeight = FontWeight.Bold,
            Foreground = StormThemeBrushes.Accent
        });

        ovStack.Children.Add(CreateCombo(SpectrumLoc.T("StudioOverlayLayoutLabel"), Enum.GetNames<OverlayBezelStyle>(), (int)prof.OverlayLayout, idx =>
        {
            prof.OverlayLayout = (OverlayBezelStyle)idx;
            StormSpectrumUiState.Instance.NotifySkinOrOverlayChanged();
        }));

        ovStack.Children.Add(CreateCombo(SpectrumLoc.T("StudioBtnStyleLabel"), Enum.GetNames<OverlayButtonStyle>(), (int)prof.ButtonStyle, idx =>
        {
            prof.ButtonStyle = (OverlayButtonStyle)idx;
            StormSpectrumUiState.Instance.NotifySkinOrOverlayChanged();
        }));

        ovStack.Children.Add(CreateCombo(SpectrumLoc.T("SystemLcdFilterLabel"),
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
        ], (int)prof.LcdFilter, idx =>
        {
            prof.LcdFilter = (StormVideoFilter)idx;
            s.VideoFilter = prof.LcdFilter;
            StormSpectrumUiState.Instance.NotifySkinOrOverlayChanged();
        }));

        ovStack.Children.Add(CreateSlider(SpectrumLoc.T("StudioOverlayOpacityLabel"), 0.15, 1.0, prof.Opacity, "", v =>
        {
            prof.Opacity = (float)v;
            StormSpectrumUiState.Instance.NotifySkinOrOverlayChanged();
        }));

        var tapeChk = new AuroraNeonCheckBox { Label = SpectrumLoc.T("StudioShowTapeDeckChk"), IsChecked = prof.ShowTapeDeckOverlay };
        tapeChk.IsCheckedChanged += (_, v) =>
        {
            prof.ShowTapeDeckOverlay = v;
            s.TapeDeckOverlayVisible = v;
            StormSpectrumUiState.Instance.NotifySkinOrOverlayChanged();
        };
        ovStack.Children.Add(tapeChk);

        var vkbChk = new AuroraNeonCheckBox { Label = SpectrumLoc.T("StudioShowVirtualKeyboardChk"), IsChecked = prof.ShowVirtualKeyboard };
        vkbChk.IsCheckedChanged += (_, v) =>
        {
            prof.ShowVirtualKeyboard = v;
            s.VirtualKeyboardVisible = v;
            StormSpectrumUiState.Instance.NotifySkinOrOverlayChanged();
        };
        ovStack.Children.Add(vkbChk);

        var deckChk = new AuroraNeonCheckBox { Label = SpectrumLoc.T("StudioShowButtonsChk"), IsChecked = prof.ShowControlsDeck };
        deckChk.IsCheckedChanged += (_, v) =>
        {
            prof.ShowControlsDeck = v;
            StormSpectrumUiState.Instance.NotifySkinOrOverlayChanged();
        };
        ovStack.Children.Add(deckChk);

        ovCard.Content = ovStack;
        _bodyStack.Children.Add(ovCard);

        // 3. Per-System Screen Presets & Geometry
        var screenCard = new AuroraGlassCard { Padding = new Thickness(16), SpotlightEnabled = true };
        var screenStack = new StackPanel { Spacing = 8 };
        screenStack.Children.Add(new TextBlock
        {
            Text = SpectrumLoc.Format("StudioScreenShaderHdrFmt", SpectrumSystems.GetShortName(_selectedSystem)),
            FontSize = 12,
            FontWeight = FontWeight.Bold,
            Foreground = StormThemeBrushes.Accent
        });

        var presetRow = new WrapPanel { Orientation = Orientation.Horizontal, Margin = new Thickness(0, 2, 0, 4) };
        (int Id, string Label)[] screenPresets =
        [
            (0, SpectrumLoc.T("StudioPresetInsideSkin")),
            (1, SpectrumLoc.T("StudioPresetMaxAspect")),
            (2, SpectrumLoc.T("StudioPresetFullscreen")),
            (3, SpectrumLoc.T("StudioPresetPixelPerfect"))
        ];
        foreach (var pr in screenPresets)
        {
            bool activePreset = !scr.UseCustom && scr.ScreenPreset == pr.Id;
            var pBtn = new AuroraVolumetricButton { IsHero = activePreset, Height = 30, Margin = new Thickness(0, 0, 8, 6), Padding = new Thickness(12, 0) };
            pBtn.Content = new TextBlock
            {
                Text = pr.Label,
                FontSize = 11,
                FontWeight = activePreset ? FontWeight.Bold : FontWeight.SemiBold,
                Foreground = activePreset ? Brushes.White : StormThemeBrushes.PrimaryText,
                VerticalAlignment = VerticalAlignment.Center
            };
            pBtn.Click += (_, _) =>
            {
                scr.UseCustom = false;
                scr.ScreenPreset = pr.Id;
                StormSpectrumUiState.Instance.NotifySkinOrOverlayChanged();
                RefreshBody();
            };
            presetRow.Children.Add(pBtn);
        }
        screenStack.Children.Add(presetRow);

        var hideSkinFs = new AuroraNeonCheckBox { Label = SpectrumLoc.T("StudioAutoHideSkinFs"), IsChecked = scr.HideSkinInFullscreen };
        hideSkinFs.IsCheckedChanged += (_, v) => { scr.HideSkinInFullscreen = v; StormSpectrumUiState.Instance.NotifySkinOrOverlayChanged(); };
        screenStack.Children.Add(hideSkinFs);

        var customCheck = new AuroraNeonCheckBox { Label = SpectrumLoc.T("StudioCustomRectChk"), IsChecked = scr.UseCustom };
        customCheck.IsCheckedChanged += (_, v) => { scr.UseCustom = v; if (v) scr.ScreenPreset = 4; StormSpectrumUiState.Instance.NotifySkinOrOverlayChanged(); };
        screenStack.Children.Add(customCheck);

        screenStack.Children.Add(CreateSlider(SpectrumLoc.T("StudioScreenW"), 25, 100, Math.Round(scr.WidthFraction * 100), "%", v =>
        {
            scr.UseCustom = true;
            scr.WidthFraction = (float)(v / 100.0);
            StormSpectrumUiState.Instance.NotifySkinOrOverlayChanged();
        }));
        screenStack.Children.Add(CreateSlider(SpectrumLoc.T("StudioScreenH"), 20, 100, Math.Round(scr.HeightFraction * 100), "%", v =>
        {
            scr.UseCustom = true;
            scr.HeightFraction = (float)(v / 100.0);
            StormSpectrumUiState.Instance.NotifySkinOrOverlayChanged();
        }));

        var resetBtn = new AuroraVolumetricButton { Height = 32, Width = 240, HorizontalAlignment = HorizontalAlignment.Left };
        resetBtn.Content = new TextBlock { Text = SpectrumLoc.T("StudioResetGeoBtn"), FontSize = 11.5, FontWeight = FontWeight.SemiBold, Foreground = StormThemeBrushes.PrimaryText, HorizontalAlignment = HorizontalAlignment.Center, VerticalAlignment = VerticalAlignment.Center };
        resetBtn.Click += (_, _) =>
        {
            prof.ScreenRect = new ScreenRectSettings();
            StormSpectrumUiState.Instance.NotifySkinOrOverlayChanged();
            RefreshBody();
        };
        screenStack.Children.Add(resetBtn);

        screenCard.Content = screenStack;
        _bodyStack.Children.Add(screenCard);
    }

    private async Task PickAndImportCustomBezelAsync(bool isLandscape)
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

        var s = StormSpectrumUiState.Instance.Settings;
        var (savedPath, cutout) = SpectrumConsoleSkinRenderer.ImportCustomBezel(_selectedSystem, isLandscape, localPath, s);
        if (!string.IsNullOrWhiteSpace(savedPath))
        {
            StormSpectrumUiState.Instance.SaveSettings();
            StormSpectrumUiState.Instance.NotifySkinOrOverlayChanged();
            string msg = cutout.HasValue
                ? SpectrumLoc.Format("BezelImportedCutoutFmt", Path.GetFileName(localPath))
                : SpectrumLoc.Format("BezelImportedFallbackFmt", Path.GetFileName(localPath));
            StormSpectrumUiState.Instance.NotifyStatus(msg);
            RefreshBody();
        }
    }

    private static Border CreateSkinTile(SpectrumSkinPalette pal, bool active, Action onSelect)
    {
        var thumb = SpectrumConsoleSkinRenderer.RenderMiniThumbnail(pal, 158, 102);
        var tile = new Border
        {
            Width = 176,
            Margin = new Thickness(0, 0, 10, 10),
            Padding = new Thickness(8),
            CornerRadius = new CornerRadius(12),
            Background = active ? StormThemeBrushes.HoverSurface : StormThemeBrushes.RowSurface,
            BorderBrush = active ? StormThemeBrushes.Accent : StormThemeBrushes.SubtleBorder,
            BorderThickness = new Thickness(active ? 2 : 1),
            Cursor = new Cursor(StandardCursorType.Hand),
            Child = new StackPanel
            {
                Spacing = 6,
                Children =
                {
                    new Border
                    {
                        Width = 158,
                        Height = 102,
                        CornerRadius = new CornerRadius(8),
                        ClipToBounds = true,
                        Child = new Image { Source = thumb, Width = 158, Height = 102, Stretch = Stretch.UniformToFill }
                    },
                    new TextBlock
                    {
                        Text = pal.Skin == SpectrumConsoleSkin.None ? SpectrumLoc.T("SkinNoneLabel") : pal.DisplayName,
                        FontSize = 11.5,
                        FontWeight = active ? FontWeight.Bold : FontWeight.SemiBold,
                        Foreground = StormThemeBrushes.PrimaryText,
                        HorizontalAlignment = HorizontalAlignment.Center,
                        TextTrimming = TextTrimming.CharacterEllipsis
                    }
                }
            }
        };
        tile.PointerPressed += (_, _) =>
        {
            AuroraTactileFeedbackService.Instance.PlayClick();
            onSelect();
        };
        return tile;
    }

    private static Grid CreateCombo(string label, string[] options, int selectedIdx, Action<int> onChanged)
    {
        var g = new Grid { ColumnDefinitions = new ColumnDefinitions("*,220"), Margin = new Thickness(0, 2) };
        g.Children.Add(new TextBlock { Text = label, FontSize = 11.5, Foreground = StormThemeBrushes.BodyText, VerticalAlignment = VerticalAlignment.Center });
        var combo = new ComboBox { ItemsSource = options, SelectedIndex = Math.Clamp(selectedIdx, 0, Math.Max(0, options.Length - 1)), HorizontalAlignment = HorizontalAlignment.Stretch };
        combo.SelectionChanged += (_, _) => { if (combo.SelectedIndex >= 0) onChanged(combo.SelectedIndex); };
        g.Children.Add(combo);
        Grid.SetColumn(combo, 1);
        return g;
    }

    private static Grid CreateSlider(string label, double min, double max, double val, string unit, Action<double> onChanged)
    {
        var g = new Grid { RowDefinitions = new RowDefinitions("Auto,Auto"), Margin = new Thickness(0, 2) };
        var lbl = new TextBlock { Text = $"{label} {val:0.00} {unit}".Trim(), FontSize = 11, Foreground = StormThemeBrushes.BodyText };
        g.Children.Add(lbl);
        var sld = new AuroraVolumetricSlider { Minimum = min, Maximum = max, Value = Math.Clamp(val, min, max), Height = 22 };
        sld.ValueChanged += (_, v) =>
        {
            lbl.Text = $"{label} {v:0.00} {unit}".Trim();
            onChanged(v);
        };
        g.Children.Add(sld);
        Grid.SetRow(sld, 1);
        return g;
    }
}
