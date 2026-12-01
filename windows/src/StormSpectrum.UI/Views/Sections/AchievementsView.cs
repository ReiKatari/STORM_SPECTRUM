// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using Avalonia;
using Avalonia.Controls;
using Avalonia.Layout;
using Avalonia.Media;
using Avalonia.Threading;
using Storm.AuroraFluid.Kit.Controls;
using Storm.AuroraFluid.Kit.Icons;
using StormSpectrum.Core.Localization;
using StormSpectrum.UI.Common;

namespace StormSpectrum.UI.Views.Sections;

public class AchievementsView : Grid
{
    private readonly TextBlock _statusText;
    private readonly TextBlock _profileText;
    private readonly StackPanel _achList;

    public AchievementsView()
    {
        Margin = new Thickness(16, 8, 16, 12);
        RowDefinitions = new RowDefinitions("Auto,*");

        var header = new AuroraGlassCard { Padding = new Thickness(16), Margin = new Thickness(0, 0, 0, 10), SpotlightEnabled = true };
        var hStack = new StackPanel { Spacing = 8 };
        var topRow = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 10 };
        topRow.Children.Add(new AuroraVectorIcon { Kind = AuroraIconKind.TrophyCrown, Size = 24 });
        topRow.Children.Add(new TextBlock { Text = SpectrumLoc.T("RaCenterTitle"), FontSize = 16, FontWeight = FontWeight.Black, Foreground = StormThemeBrushes.PrimaryText, VerticalAlignment = VerticalAlignment.Center });
        hStack.Children.Add(topRow);

        _profileText = new TextBlock { FontSize = 12.5, Foreground = StormThemeBrushes.PrimaryText };
        _statusText = new TextBlock { FontSize = 11.5, Foreground = StormThemeBrushes.SecondaryText };
        hStack.Children.Add(_profileText);
        hStack.Children.Add(_statusText);

        var actions = new WrapPanel { Orientation = Orientation.Horizontal };
        var testBtn = new AuroraVolumetricButton
        {
            IsHero = true,
            Height = 32,
            Margin = new Thickness(0, 0, 8, 0),
            Padding = new Thickness(12, 0),
            Content = new TextBlock { Text = "Test Connection", FontSize = 11.5, FontWeight = FontWeight.Bold, Foreground = Brushes.White, VerticalAlignment = VerticalAlignment.Center }
        };
        testBtn.Click += async (_, _) =>
        {
            var res = await StormSpectrumUiState.Instance.RetroAchievements.TestConnectionAsync();
            Dispatcher.UIThread.Post(() => _statusText.Text = res.Details);
        };
        actions.Children.Add(testBtn);

        var acctBtn = new AuroraVolumetricButton
        {
            Height = 32,
            Padding = new Thickness(12, 0),
            Content = new TextBlock { Text = "Account Settings", FontSize = 11.5, Foreground = Brushes.White, VerticalAlignment = VerticalAlignment.Center }
        };
        acctBtn.Click += (_, _) => StormSpectrumUiState.Instance.RequestSettingsTab(6);
        actions.Children.Add(acctBtn);
        hStack.Children.Add(actions);

        header.Content = hStack;
        Children.Add(header);

        _achList = new StackPanel { Spacing = 8 };
        var scroll = new ScrollViewer { Padding = new Thickness(0, 0, 10, 0), Content = _achList };
        Children.Add(scroll);
        Grid.SetRow(scroll, 1);

        StormSpectrumUiState.Instance.Emulator.RaSessionActivated += (_, _) => Dispatcher.UIThread.Post(Refresh);
        StormThemeBrushes.BindTheme(this, Refresh);
        Refresh();
    }

    private void Refresh()
    {
        var ra = StormSpectrumUiState.Instance.RetroAchievements;
        _profileText.Text = ra.IsLoggedIn
            ? $"{ra.Username} | Hardcore: {ra.Points} pts | Softcore: {ra.SoftcorePoints} pts | Offline Queue: {ra.PendingOfflineCount}"
            : "Not signed in to RetroAchievements.org";

        _achList.Children.Clear();
        var session = ra.ActiveSession;
        if (session == null)
        {
            _achList.Children.Add(new TextBlock { Text = "Launch a supported ZX Spectrum or ZX81 title to load live achievements.", FontSize = 12, Foreground = StormThemeBrushes.SecondaryText });
            return;
        }

        foreach (var ach in session.Achievements)
        {
            bool unlocked = ach.Unlocked || ach.UnlockedHardcore;
            _achList.Children.Add(new Border
            {
                Padding = new Thickness(12, 8),
                CornerRadius = new CornerRadius(10),
                Background = StormThemeBrushes.RowSurface,
                BorderBrush = unlocked ? new SolidColorBrush(Color.Parse("#F59E0B")) : StormThemeBrushes.SubtleBorder,
                BorderThickness = new Thickness(1),
                Child = new StackPanel
                {
                    Spacing = 2,
                    Children =
                    {
                        new TextBlock { Text = $"{ach.Title} ({ach.Points} pts){(unlocked ? " [UNLOCKED]" : "")}", FontSize = 12.5, FontWeight = FontWeight.Bold, Foreground = StormThemeBrushes.PrimaryText },
                        new TextBlock { Text = ach.Description, FontSize = 11.5, Foreground = StormThemeBrushes.SecondaryText, TextWrapping = TextWrapping.Wrap }
                    }
                }
            });
        }
    }
}
