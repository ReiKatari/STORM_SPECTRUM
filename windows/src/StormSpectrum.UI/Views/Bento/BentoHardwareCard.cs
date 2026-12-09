// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using Avalonia;
using Avalonia.Controls;
using Avalonia.Controls.Primitives;
using Avalonia.Layout;
using Avalonia.Media;
using Avalonia.Threading;
using Storm.AuroraFluid.Kit.Controls;
using Storm.AuroraFluid.Kit.Icons;
using StormSpectrum.Core.Localization;
using StormSpectrum.Core.Native;
using StormSpectrum.Core.Subsystems;
using StormSpectrum.Core.Systems;
using StormSpectrum.UI.Common;
using StormSpectrum.UI.Views.Emulation;

namespace StormSpectrum.UI.Views.Bento;

public class BentoHardwareCard : AuroraGlassCard
{
    private readonly TextBlock _sysVal;
    private readonly TextBlock _submodelVal;
    private readonly TextBlock _jitVal;
    private readonly TextBlock _skinVal;
    private readonly TextBlock _headerTitle;
    private readonly TextBlock _verLine;
    private readonly TextBlock _skinsBtnText;
    private readonly List<TextBlock> _statLabels = [];

    public BentoHardwareCard()
    {
        Height = 175;
        Margin = new Thickness(0, 0, 0, 8);
        SpotlightEnabled = true;

        var stack = new StackPanel { Margin = new Thickness(14), Spacing = 8 };

        var headerRow = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 8, VerticalAlignment = VerticalAlignment.Center };
        headerRow.Children.Add(new AuroraVectorIcon { Kind = AuroraIconKind.ShaderPrism, Size = 18, VerticalAlignment = VerticalAlignment.Center });
        _headerTitle = new TextBlock
        {
            Text = SpectrumLoc.T("BentoHardwareHeader"),
            FontSize = 10.5,
            FontWeight = FontWeight.Bold,
            Foreground = StormThemeBrushes.Accent,
            VerticalAlignment = VerticalAlignment.Center
        };
        headerRow.Children.Add(_headerTitle);
        stack.Children.Add(headerRow);

        _verLine = new TextBlock
        {
            Text = FormatCoreHeaderLine(),
            FontSize = 12.5,
            FontWeight = FontWeight.SemiBold,
            Foreground = StormThemeBrushes.PrimaryText,
            TextTrimming = TextTrimming.CharacterEllipsis
        };
        stack.Children.Add(_verLine);

        var grid = new UniformGrid { Columns = 2, Rows = 2 };
        grid.Children.Add(CreateStat(SpectrumLoc.T("BentoSystemPrefix"), out _sysVal, "#EC4899"));
        grid.Children.Add(CreateStat(SpectrumLoc.T("BentoModelPrefix"), out _submodelVal, "#06B6D4"));
        grid.Children.Add(CreateStat(SpectrumLoc.T("BentoCompilerPrefix"), out _jitVal, "#10B981"));
        grid.Children.Add(CreateStat(SpectrumLoc.T("BentoSkinPrefix"), out _skinVal, "#8B5CF6"));
        stack.Children.Add(grid);

        var skinsBtn = new AuroraVolumetricButton { Height = 32, HorizontalAlignment = HorizontalAlignment.Stretch, Padding = new Thickness(8, 2) };
        var bStack = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 6, HorizontalAlignment = HorizontalAlignment.Center, VerticalAlignment = VerticalAlignment.Center };
        bStack.Children.Add(new AuroraVectorIcon { Kind = AuroraIconKind.ThemePalette, Size = 14, VerticalAlignment = VerticalAlignment.Center });
        _skinsBtnText = new TextBlock { Text = SpectrumLoc.T("BentoConfigureSkinsBtn"), FontSize = 11.5, FontWeight = FontWeight.SemiBold, Foreground = StormThemeBrushes.PrimaryText, VerticalAlignment = VerticalAlignment.Center };
        bStack.Children.Add(_skinsBtnText);
        skinsBtn.Content = bStack;
        skinsBtn.Click += (_, _) => StormSpectrumUiState.Instance.SetNavSection(NavSectionKind.SkinsAndOverlays);
        stack.Children.Add(skinsBtn);

        Content = stack;

        void OnLanguageChanged(string _) => ApplyLocalization();
        AttachedToVisualTree += (_, _) =>
        {
            SpectrumLoc.LanguageChanged -= OnLanguageChanged;
            SpectrumLoc.LanguageChanged += OnLanguageChanged;
            ApplyLocalization();
        };
        DetachedFromVisualTree += (_, _) => SpectrumLoc.LanguageChanged -= OnLanguageChanged;

        StormSpectrumUiState.Instance.SkinOrOverlayChanged += RefreshStats;
        StormSpectrumUiState.Instance.SettingsSaved += RefreshStats;
        StormSpectrumUiState.Instance.StateChanged += RefreshStats;
        StormThemeBrushes.BindTheme(this, () =>
        {
            _headerTitle.Foreground = StormThemeBrushes.Accent;
            _verLine.Foreground = StormThemeBrushes.PrimaryText;
            _skinsBtnText.Foreground = StormThemeBrushes.PrimaryText;
            foreach (var lbl in _statLabels) lbl.Foreground = StormThemeBrushes.SecondaryText;
            RefreshStats();
        });
        RefreshStats();
    }

    public void ApplyLocalization()
    {
        if (!Dispatcher.UIThread.CheckAccess())
        {
            Dispatcher.UIThread.Post(ApplyLocalization);
            return;
        }
        _headerTitle.Text = SpectrumLoc.T("BentoHardwareHeader");
        _verLine.Text = FormatCoreHeaderLine();
        if (_statLabels.Count >= 4)
        {
            _statLabels[0].Text = SpectrumLoc.T("BentoSystemPrefix");
            _statLabels[1].Text = SpectrumLoc.T("BentoModelPrefix");
            _statLabels[2].Text = SpectrumLoc.T("BentoCompilerPrefix");
            _statLabels[3].Text = SpectrumLoc.T("BentoSkinPrefix");
        }
        _skinsBtnText.Text = SpectrumLoc.T("BentoConfigureSkinsBtn");
        RefreshStats();
    }

    private static string FormatCoreHeaderLine()
    {
        if (!NativeCore.IsAvailable)
            return SpectrumLoc.T("BentoCoreNotLoaded");
        string ver = NativeCore.GetVersionString();
        return string.IsNullOrWhiteSpace(ver) || ver.StartsWith("1.1.", StringComparison.Ordinal)
            ? $"STORM CORE {SpectrumLoc.AppVersion}"
            : $"STORM CORE {ver}";
    }

    private void RefreshStats()
    {
        var state = StormSpectrumUiState.Instance;
        var s = state.Settings;
        var meta = SpectrumSystems.Get(s.ActiveSystem);
        var sub = meta.Submodels.FirstOrDefault(m => m.Model == s.ActiveSubmodel) ?? meta.Submodels[0];

        _sysVal.Text = meta.DisplayName;
        _submodelVal.Text = sub.DisplayName;

        if (state.IsEmulationActive && state.Emulator.NativeContext != nint.Zero)
        {
            var snap = StormCompilerTelemetry.ReadStats(state.Emulator.NativeContext);
            _jitVal.Text = snap.NativeJitActive ? $"STORM COMPILER ({snap.EstimatedMhz:0.1} MHz)" : snap.ModeName;
        }
        else
        {
            _jitVal.Text = StormSpectrum.Core.Configuration.StormCompilerProfiles.Normalize(s.CompilerProfile) switch
            {
                "compatibility" => SpectrumLoc.T("CompilerProfileCompatibility"),
                "balanced" => SpectrumLoc.T("CompilerProfileBalanced"),
                "performance" => SpectrumLoc.T("CompilerProfilePerformance"),
                "ultra" => SpectrumLoc.T("CompilerProfileUltra"),
                _ => SpectrumLoc.T("CompilerProfileAuto")
            };
        }

        var skin = s.GetSkinForSystem(s.ActiveSystem);
        var pal = SpectrumConsoleSkinRenderer.GetPalette(skin);
        _skinVal.Text = pal?.DisplayName ?? SpectrumLoc.T("SkinNoneLabel");
    }

    private Grid CreateStat(string label, out TextBlock valBlock, string hexColor)
    {
        var row = new Grid
        {
            ColumnDefinitions = new ColumnDefinitions("Auto,*"),
            ColumnSpacing = 4,
            Margin = new Thickness(0, 2, 6, 2)
        };
        var lbl = new TextBlock { Text = label, FontSize = 10.5, Foreground = StormThemeBrushes.SecondaryText, VerticalAlignment = VerticalAlignment.Center };
        _statLabels.Add(lbl);
        row.Children.Add(lbl);

        valBlock = new TextBlock
        {
            Text = "-",
            FontSize = 10.5,
            FontWeight = FontWeight.SemiBold,
            Foreground = new SolidColorBrush(Color.Parse(hexColor)),
            TextTrimming = TextTrimming.CharacterEllipsis,
            VerticalAlignment = VerticalAlignment.Center
        };
        row.Children.Add(valBlock);
        Grid.SetColumn(valBlock, 1);
        return row;
    }
}
