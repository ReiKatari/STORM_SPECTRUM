// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using Avalonia;
using Avalonia.Controls;
using Avalonia.Layout;
using Avalonia.Media;
using Avalonia.Threading;
using Storm.AuroraFluid.Kit.Controls;
using StormSpectrum.Core.Localization;
using StormSpectrum.UI.Common;

namespace StormSpectrum.UI.Views.Sections;

public sealed class PlayerStatsView : Grid
{
    private readonly StackPanel _body = new() { Spacing = 10 };
    private readonly TextBlock[] _tabLabels = new TextBlock[3];
    private int _tab;

    public PlayerStatsView()
    {
        Margin = new Thickness(16, 10);
        RowDefinitions = new RowDefinitions("Auto,*");
        var header = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 8, Margin = new Thickness(0, 0, 0, 10) };
        string[] keys = ["StatsTabOverview", "StatsTabAnalytics", "StatsTabByGame"];
        for (int i = 0; i < keys.Length; i++)
        {
            int idx = i;
            var btn = new AuroraVolumetricButton { Height = 32, Padding = new Thickness(14, 0) };
            var lbl = new TextBlock { Text = SpectrumLoc.T(keys[i]), FontSize = 12, FontWeight = FontWeight.SemiBold, Foreground = Brushes.White, VerticalAlignment = VerticalAlignment.Center };
            _tabLabels[i] = lbl;
            btn.Content = lbl;
            btn.Click += (_, _) => { _tab = idx; Refresh(); };
            header.Children.Add(btn);
        }
        Children.Add(header);
        var scroll = new ScrollViewer { Content = _body };
        Grid.SetRow(scroll, 1);
        Children.Add(scroll);

        StormSpectrumUiState.Instance.Library.LibraryChanged += () => Dispatcher.UIThread.Post(Refresh);
        SpectrumLoc.LanguageChanged += _ => Dispatcher.UIThread.Post(() =>
        {
            _tabLabels[0].Text = SpectrumLoc.T("StatsTabOverview");
            _tabLabels[1].Text = SpectrumLoc.T("StatsTabAnalytics");
            _tabLabels[2].Text = SpectrumLoc.T("StatsTabByGame");
            Refresh();
        });
        StormThemeBrushes.BindTheme(this, Refresh);
        Refresh();
    }

    public void Refresh()
    {
        _body.Children.Clear();
        var roms = StormSpectrumUiState.Instance.Library.AllRoms;
        int played = roms.Count(g => g.PlayCount > 0 || g.LastPlayedUtc != null);
        int favs = roms.Count(g => g.IsFavorite);
        int sessions = roms.Sum(g => g.PlayCount);
        if (_tab == 0)
        {
            var card = new AuroraGlassCard { Padding = new Thickness(16) };
            card.Content = new TextBlock
            {
                Text = SpectrumLoc.Format("StatsSummaryFmt", roms.Count, played, favs, sessions),
                FontSize = 13,
                Foreground = StormThemeBrushes.BodyText,
                TextWrapping = TextWrapping.Wrap
            };
            _body.Children.Add(card);
        }
        else if (_tab == 1)
        {
            foreach (var grp in roms.GroupBy(g => g.SystemDisplayName))
            {
                int cnt = grp.Count();
                int plays = grp.Sum(g => g.PlayCount);
                _body.Children.Add(new Border
                {
                    Padding = new Thickness(12, 8),
                    CornerRadius = new CornerRadius(10),
                    Background = StormThemeBrushes.RowSurface,
                    BorderBrush = StormThemeBrushes.SubtleBorder,
                    BorderThickness = new Thickness(1),
                    Child = new TextBlock
                    {
                        Text = SpectrumLoc.Format("StatsPlatformRowFmt", grp.Key, cnt, plays),
                        FontSize = 12.5,
                        Foreground = StormThemeBrushes.BodyText
                    }
                });
            }
        }
        else
        {
            foreach (var g in roms.OrderByDescending(x => x.PlayCount).ThenByDescending(x => x.LastPlayedUtc).Take(25))
            {
                _body.Children.Add(new Border
                {
                    Padding = new Thickness(12, 8),
                    CornerRadius = new CornerRadius(10),
                    Background = StormThemeBrushes.RowSurface,
                    BorderBrush = StormThemeBrushes.SubtleBorder,
                    BorderThickness = new Thickness(1),
                    Child = new TextBlock
                    {
                        Text = $"{g.GetDisplayTitle()} - {g.PlayCount}",
                        FontSize = 12,
                        Foreground = StormThemeBrushes.BodyText
                    }
                });
            }
        }
    }
}
