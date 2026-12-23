// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using Avalonia;
using Avalonia.Controls;
using Avalonia.Input;
using Avalonia.Layout;
using Avalonia.Media;
using Avalonia.Threading;
using Storm.AuroraFluid.Kit.Controls;
using Storm.AuroraFluid.Kit.Icons;
using Storm.AuroraFluid.Kit.Services;
using StormSpectrum.Core.Configuration;
using StormSpectrum.Core.Localization;
using StormSpectrum.Core.Models;
using StormSpectrum.Core.Native;
using StormSpectrum.Core.Paths;
using StormSpectrum.Core.Subsystems;
using StormSpectrum.Core.Systems;
using StormSpectrum.UI.Common;
using StormSpectrum.UI.Views.Bento;

namespace StormSpectrum.UI.Views.Modals;

public class RomDetailsModal : AuroraGlassCard
{
    private readonly SpectrumRomRecord _rom;
    private readonly WrapPanel _tabBar;
    private readonly ContentControl _tabContent;
    private readonly TextBlock _headerTitle;
    private readonly List<TextBlock> _tabLabels = [];
    private RaGameSessionInfo? _raModalSession;
    private int _selectedTab;

    public event Action? CloseRequested;

    public RomDetailsModal(SpectrumRomRecord rom, int initialTab = 0)
    {
        _rom = rom;
        _selectedTab = initialTab;
        MaxWidth = 660;
        MaxHeight = 560;
        Margin = new Thickness(24, 18);
        HorizontalAlignment = HorizontalAlignment.Stretch;
        VerticalAlignment = VerticalAlignment.Center;
        Padding = new Thickness(20);
        SpotlightEnabled = true;

        var mainGrid = new Grid { RowDefinitions = new RowDefinitions("Auto,Auto,*") };

        var header = new Grid { ColumnDefinitions = new ColumnDefinitions("Auto,*,Auto"), ColumnSpacing = 8, Margin = new Thickness(0, 0, 0, 10) };
        header.Children.Add(new AuroraVectorIcon { Kind = AuroraIconKind.RomCartridge, Size = 20, VerticalAlignment = VerticalAlignment.Center });
        _headerTitle = new TextBlock
        {
            Text = $"{_rom.GetDisplayTitle()} ({_rom.SystemShortName})",
            FontSize = 14,
            FontWeight = FontWeight.Bold,
            Foreground = StormThemeBrushes.Accent,
            VerticalAlignment = VerticalAlignment.Center,
            TextTrimming = TextTrimming.CharacterEllipsis
        };
        header.Children.Add(_headerTitle);
        Grid.SetColumn(_headerTitle, 1);

        var closeBtn = new Button
        {
            Width = 30,
            Height = 30,
            Background = Brushes.Transparent,
            BorderThickness = new Thickness(0),
            Cursor = new Cursor(StandardCursorType.Hand),
            Content = new AuroraVectorIcon { Kind = AuroraIconKind.WindowClose, Size = 13 }
        };
        closeBtn.Click += (_, _) => CloseRequested?.Invoke();
        StormTooltipHelper.SetTooltip(closeBtn, SpectrumLoc.T("ActionClose"));
        header.Children.Add(closeBtn);
        Grid.SetColumn(closeBtn, 2);
        mainGrid.Children.Add(header);

        _tabBar = new WrapPanel { Orientation = Orientation.Horizontal, Margin = new Thickness(0, 0, 0, 12) };
        AddTabHeader(0, AuroraIconKind.InfoCrystal, SpectrumLoc.T("RomDetailsTabInfo"));
        AddTabHeader(1, AuroraIconKind.CheatMatrix, SpectrumLoc.T("InspectorBtnCheats"));
        AddTabHeader(2, AuroraIconKind.TrophyCrown, SpectrumLoc.T("RomDetailsTabAchievements"));
        AddTabHeader(3, AuroraIconKind.SaveSlotRibbon, SpectrumLoc.T("RomDetailsTabSaves"));
        AddTabHeader(4, AuroraIconKind.SettingsCore, SpectrumLoc.T("RomDetailsTabConfig"));
        mainGrid.Children.Add(_tabBar);
        Grid.SetRow(_tabBar, 1);

        _tabContent = new ContentControl();
        mainGrid.Children.Add(_tabContent);
        Grid.SetRow(_tabContent, 2);

        Content = mainGrid;

        SpectrumLoc.LanguageChanged += _ => Dispatcher.UIThread.Post(() =>
        {
            if (_tabLabels.Count >= 5)
            {
                _tabLabels[0].Text = SpectrumLoc.T("RomDetailsTabInfo");
                _tabLabels[1].Text = SpectrumLoc.T("InspectorBtnCheats");
                _tabLabels[2].Text = SpectrumLoc.T("RomDetailsTabAchievements");
                _tabLabels[3].Text = SpectrumLoc.T("RomDetailsTabSaves");
                _tabLabels[4].Text = SpectrumLoc.T("RomDetailsTabConfig");
            }
            LoadTab(_selectedTab);
        });

        StormThemeBrushes.BindTheme(this, () =>
        {
            _headerTitle.Foreground = StormThemeBrushes.Accent;
            LoadTab(_selectedTab);
        });
        LoadTab(_selectedTab);
    }

    private void AddTabHeader(int idx, AuroraIconKind icon, string title)
    {
        var btn = new Border
        {
            Height = 32,
            Margin = new Thickness(0, 0, 6, 4),
            Padding = new Thickness(10, 4),
            CornerRadius = new CornerRadius(8),
            BorderThickness = new Thickness(1),
            Cursor = new Cursor(StandardCursorType.Hand)
        };
        var s = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 6, VerticalAlignment = VerticalAlignment.Center };
        s.Children.Add(new AuroraVectorIcon { Kind = icon, Size = 14, VerticalAlignment = VerticalAlignment.Center });
        var lbl = new TextBlock { Text = title, FontSize = 11.5, FontWeight = FontWeight.Medium, VerticalAlignment = VerticalAlignment.Center };
        _tabLabels.Add(lbl);
        s.Children.Add(lbl);
        btn.Child = s;
        btn.PointerPressed += (_, _) =>
        {
            AuroraTactileFeedbackService.Instance.PlayClick();
            LoadTab(idx);
        };
        StormTooltipHelper.SetTooltip(btn, title);
        _tabBar.Children.Add(btn);
    }

    private void LoadTab(int index)
    {
        _selectedTab = index;
        var accent = StormThemeBrushes.AccentPrimaryColor;

        for (int i = 0; i < _tabBar.Children.Count; i++)
        {
            if (_tabBar.Children[i] is Border b)
            {
                bool sel = i == index;
                b.Background = sel ? StormThemeBrushes.HoverSurface : Brushes.Transparent;
                b.BorderBrush = sel ? new SolidColorBrush(accent) : StormThemeBrushes.SubtleBorder;
                if (b.Child is StackPanel sp && sp.Children.Count > 1 && sp.Children[1] is TextBlock tb)
                {
                    tb.Foreground = sel ? StormThemeBrushes.PrimaryText : StormThemeBrushes.BodyText;
                }
            }
        }

        var scroll = new ScrollViewer { Padding = new Thickness(0, 0, 8, 0) };
        var stack = new StackPanel { Spacing = 8 };
        switch (index)
        {
            case 0: BuildInfoTab(stack); break;
            case 1: BuildCheatsTab(stack); break;
            case 2: BuildAchievementsTab(stack); break;
            case 3: BuildSavesTab(stack); break;
            case 4: BuildConfigTab(stack); break;
        }
        scroll.Content = stack;
        _tabContent.Content = scroll;
    }

    private void BuildInfoTab(StackPanel stack)
    {
        string sourceName = !string.IsNullOrWhiteSpace(_rom.FileName) ? _rom.FileName : _rom.FilePath;
        string ext = Path.GetExtension(sourceName).ToUpperInvariant();
        if (string.IsNullOrWhiteSpace(ext)) ext = "-";

        stack.Children.Add(CreateMetaRow(SpectrumLoc.T("RomFieldTitle"), _rom.GetDisplayTitle()));
        stack.Children.Add(CreateMetaRow(SpectrumLoc.T("RomFieldFile"), _rom.FilePath));
        stack.Children.Add(CreateMetaRow(SpectrumLoc.T("RomFieldExtension"), ext));
        stack.Children.Add(CreateMetaRow(SpectrumLoc.T("RomFieldPlatform"), _rom.SystemDisplayName));
        stack.Children.Add(CreateMetaRow(SpectrumLoc.T("InspectorActiveCore"), _rom.EngineName));
        stack.Children.Add(CreateMetaRow(SpectrumLoc.T("RomFieldRegion"), SgwCatalogService.LocalizeRegion(_rom.Region)));
        stack.Children.Add(CreateMetaRow(SpectrumLoc.T("RomFieldSize"), $"{BentoRomCard.FormatRomSize(_rom.FileSizeBytes)} ({_rom.FileSizeBytes} {SpectrumLoc.T("UnitBytes")})"));
        stack.Children.Add(CreateMetaRow("CRC32:", _rom.IsCloudSgw && _rom.Crc32 == 0 ? "-" : _rom.CrcHex));
        stack.Children.Add(CreateMetaRow("MD5:", string.IsNullOrWhiteSpace(_rom.Md5) ? "-" : _rom.Md5));

        string raHash = !string.IsNullOrWhiteSpace(_rom.RaHash)
            ? _rom.RaHash
            : (_rom.IsCloudSgw ? _rom.Md5 : StormSpectrumUiState.Instance.RetroAchievements.ComputeMediaHash(_rom.FilePath, _rom.System));
        if (string.IsNullOrWhiteSpace(raHash)) raHash = _rom.Md5;
        _rom.RaHash = raHash;
        stack.Children.Add(CreateMetaRow(SpectrumLoc.T("RomFieldRaHash"), string.IsNullOrWhiteSpace(raHash) ? "-" : raHash));

        var badges = new WrapPanel { Orientation = Orientation.Horizontal, Margin = new Thickness(0, 6, 0, 0) };
        if (_rom.IsCloudSgw)
            badges.Children.Add(BentoRomCard.CreateTagBadge("SGW", Color.Parse("#10B981"), true));
        badges.Children.Add(BentoRomCard.CreateTagBadge(_rom.SystemShortName, BentoRomCard.GetPlatformBadgeColor(_rom.System), true));
        BentoRomCard.AddMediaBadges(badges, _rom);
        if (badges.Children.Count > 0) stack.Children.Add(badges);

        if (_rom.IsCloudSgw)
        {
            stack.Children.Add(new Border
            {
                Margin = new Thickness(0, 8, 0, 0),
                Padding = new Thickness(12, 8),
                CornerRadius = new CornerRadius(10),
                Background = new SolidColorBrush(Color.FromArgb(26, 16, 185, 129)),
                BorderBrush = new SolidColorBrush(Color.Parse("#10B981")),
                BorderThickness = new Thickness(1),
                Child = new TextBlock
                {
                    Text = SpectrumLoc.T("SgwCloudReadOnlyNote"),
                    FontSize = 11,
                    Foreground = StormThemeBrushes.BodyText,
                    TextWrapping = TextWrapping.Wrap
                }
            });
        }

        var sgwUpdate = StormSpectrumUiState.Instance.GetUpdateForRom(_rom);
        if (sgwUpdate != null)
        {
            var updCard = new Border
            {
                Margin = new Thickness(0, 8, 0, 0),
                Padding = new Thickness(12, 10),
                CornerRadius = new CornerRadius(10),
                Background = new SolidColorBrush(Color.FromArgb(30, 16, 185, 129)),
                BorderBrush = new SolidColorBrush(Color.Parse("#10B981")),
                BorderThickness = new Thickness(1)
            };
            var updStack = new StackPanel { Spacing = 6 };
            updStack.Children.Add(new TextBlock
            {
                Text = $"{sgwUpdate.RemoteGame.Title} ({sgwUpdate.LocalVersion} -> {sgwUpdate.RemoteVersion})",
                FontSize = 12,
                FontWeight = FontWeight.Bold,
                Foreground = StormThemeBrushes.PrimaryText,
                TextWrapping = TextWrapping.Wrap
            });
            updStack.Children.Add(new TextBlock
            {
                Text = SpectrumLoc.T("SgwSaveMigrationNote"),
                FontSize = 11,
                Foreground = StormThemeBrushes.SecondaryText,
                TextWrapping = TextWrapping.Wrap
            });
            var updBtnLabel = new TextBlock
            {
                Text = SpectrumLoc.T("BtnUpdateFromSgw"),
                FontSize = 12,
                FontWeight = FontWeight.Bold,
                Foreground = Brushes.White,
                HorizontalAlignment = HorizontalAlignment.Center,
                VerticalAlignment = VerticalAlignment.Center
            };
            var updBtn = new AuroraVolumetricButton
            {
                IsHero = true,
                Height = 36,
                HorizontalAlignment = HorizontalAlignment.Stretch,
                Content = updBtnLabel
            };
            updBtn.Click += async (_, _) =>
            {
                updBtn.IsEnabled = false;
                var progress = new Progress<SgwDownloadProgress>(p =>
                {
                    Dispatcher.UIThread.Post(() =>
                    {
                        if (p.TotalBytes > 1)
                            updBtnLabel.Text = $"{(int)Math.Clamp((double)p.DownloadedBytes * 100.0 / p.TotalBytes, 0.0, 100.0)}%";
                        else if (!string.IsNullOrWhiteSpace(p.StatusText))
                            updBtnLabel.Text = p.StatusText;
                    });
                });
                var res = await StormSpectrumUiState.Instance.DownloadCatalogGameAsync(sgwUpdate.RemoteGame, _rom, progress);
                Dispatcher.UIThread.Post(() =>
                {
                    if (res.Success) CloseRequested?.Invoke();
                    else
                    {
                        updBtn.IsEnabled = true;
                        updBtnLabel.Text = SpectrumLoc.T("BtnUpdateFromSgw");
                        if (!string.IsNullOrWhiteSpace(res.ErrorMessage)) StormSpectrumUiState.Instance.NotifyStatus(res.ErrorMessage);
                    }
                });
            };
            updStack.Children.Add(updBtn);
            updCard.Child = updStack;
            stack.Children.Add(updCard);
        }
    }

    private void BuildCheatsTab(StackPanel stack)
    {
        bool cheatsBlocked = StormSpectrumUiState.Instance.IsEmulationActive && StormSpectrumUiState.Instance.Emulator.IsHardcoreMode;
        if (cheatsBlocked)
        {
            stack.Children.Add(new Border
            {
                Padding = new Thickness(10, 7),
                CornerRadius = new CornerRadius(8),
                Background = new SolidColorBrush(Color.FromArgb(40, 250, 204, 21)),
                BorderBrush = new SolidColorBrush(Color.Parse("#FACC15")),
                BorderThickness = new Thickness(1),
                Child = new TextBlock
                {
                    Text = SpectrumLoc.T("CheatsHardcoreLocked"),
                    FontSize = 11.5,
                    FontWeight = FontWeight.SemiBold,
                    Foreground = StormThemeBrushes.PrimaryText,
                    TextWrapping = TextWrapping.Wrap
                }
            });
        }

        string romKey = !string.IsNullOrWhiteSpace(_rom.FileName) ? _rom.FileName : _rom.CrcHex;
        var cheats = StormSpectrumUiState.Instance.Cheats;
        cheats.LoadCheatsForRom(romKey);

        var listPanel = new StackPanel { Spacing = 6, IsEnabled = !cheatsBlocked };
        void RebuildList()
        {
            listPanel.Children.Clear();
            var list = cheats.Cheats;
            if (list.Count == 0)
            {
                listPanel.Children.Add(new TextBlock { Text = SpectrumLoc.T("CheatsNoneAdded"), FontSize = 11.5, Foreground = StormThemeBrushes.SecondaryText });
                return;
            }

            for (int i = 0; i < list.Count; i++)
            {
                int idx = i;
                var item = list[idx];
                var row = new Border
                {
                    Padding = new Thickness(10, 6),
                    CornerRadius = new CornerRadius(8),
                    Background = StormThemeBrushes.RowSurface,
                    BorderBrush = StormThemeBrushes.SubtleBorder,
                    BorderThickness = new Thickness(1)
                };
                var rg = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto") };
                var cb = new AuroraNeonCheckBox { Label = $"{item.Name} ({item.Code})", IsChecked = item.Enabled };
                cb.IsCheckedChanged += (_, _) =>
                {
                    cheats.ToggleCheat(idx, romKey);
                    StormSpectrumUiState.Instance.ApplyLiveCheats();
                };
                rg.Children.Add(cb);

                var del = new Button { Width = 28, Height = 28, Background = Brushes.Transparent, BorderThickness = new Thickness(0), Cursor = new Cursor(StandardCursorType.Hand), Content = new AuroraVectorIcon { Kind = AuroraIconKind.TrashClean, Size = 13 } };
                del.Click += (_, _) =>
                {
                    cheats.RemoveCheat(idx, romKey);
                    StormSpectrumUiState.Instance.ApplyLiveCheats();
                    RebuildList();
                };
                rg.Children.Add(del);
                Grid.SetColumn(del, 1);

                row.Child = rg;
                listPanel.Children.Add(row);
            }
        }
        RebuildList();
        stack.Children.Add(listPanel);

        var nameBox = new TextBox { PlaceholderText = SpectrumLoc.T("CheatNamePlaceholder"), Height = 32, IsEnabled = !cheatsBlocked };
        var codeBox = new TextBox { PlaceholderText = SpectrumLoc.T("CheatCodePlaceholder"), MinHeight = 64, MaxHeight = 156, AcceptsReturn = true, TextWrapping = TextWrapping.Wrap, IsEnabled = !cheatsBlocked };
        var statusMsg = new TextBlock { FontSize = 11, Foreground = StormThemeBrushes.AccentSecondary, TextWrapping = TextWrapping.Wrap };
        var addToCodeBtn = new AuroraVolumetricButton { Height = 32, MinWidth = 150, Padding = new Thickness(12, 0), IsEnabled = !cheatsBlocked };
        addToCodeBtn.Content = new TextBlock { Text = SpectrumLoc.T("CheatAddToCode"), FontSize = 11.5, FontWeight = FontWeight.SemiBold, Foreground = StormThemeBrushes.PrimaryText, HorizontalAlignment = HorizontalAlignment.Center, VerticalAlignment = VerticalAlignment.Center };
        addToCodeBtn.Click += (_, _) =>
        {
            string cur = codeBox.Text ?? string.Empty;
            if (cur.Length > 0 && !cur.EndsWith("\n")) cur += "\n";
            codeBox.Text = cur;
            codeBox.CaretIndex = cur.Length;
            codeBox.Focus();
        };
        var addBtn = new AuroraVolumetricButton { Height = 32, Width = 180, HorizontalAlignment = HorizontalAlignment.Left, IsEnabled = !cheatsBlocked };
        addBtn.Content = new TextBlock { Text = SpectrumLoc.T("BtnAddCheatCode"), FontSize = 11.5, FontWeight = FontWeight.SemiBold, Foreground = StormThemeBrushes.PrimaryText, HorizontalAlignment = HorizontalAlignment.Center, VerticalAlignment = VerticalAlignment.Center };
        addBtn.Click += (_, _) =>
        {
            string n = (nameBox.Text ?? string.Empty).Trim();
            string c = (codeBox.Text ?? string.Empty).Trim();
            if (string.IsNullOrWhiteSpace(n) || string.IsNullOrWhiteSpace(c))
            {
                statusMsg.Text = SpectrumLoc.T("CheatValidationEmpty");
                return;
            }
            cheats.AddCheat(new SpectrumCheatEntry { Name = n, Code = c, Enabled = true }, romKey);
            StormSpectrumUiState.Instance.ApplyLiveCheats();
            nameBox.Text = string.Empty;
            codeBox.Text = string.Empty;
            statusMsg.Text = string.Empty;
            RebuildList();
        };
        stack.Children.Add(nameBox);
        stack.Children.Add(codeBox);
        var btnRow = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 8 };
        btnRow.Children.Add(addToCodeBtn);
        btnRow.Children.Add(addBtn);
        stack.Children.Add(btnRow);
        stack.Children.Add(statusMsg);
    }

    private void BuildAchievementsTab(StackPanel stack)
    {
        var ra = StormSpectrumUiState.Instance.RetroAchievements;
        string raHash = !string.IsNullOrWhiteSpace(_rom.RaHash)
            ? _rom.RaHash
            : (_rom.IsCloudSgw ? _rom.Md5 : ra.ComputeMediaHash(_rom.FilePath, _rom.System));
        if (string.IsNullOrWhiteSpace(raHash)) raHash = _rom.Md5;
        _rom.RaHash = raHash;

        stack.Children.Add(CreateMetaRow(SpectrumLoc.T("RomDetailsRaAccountRow"), ra.IsLoggedIn ? ra.Username : SpectrumLoc.T("RaUiNotConnected")));
        stack.Children.Add(CreateMetaRow(SpectrumLoc.T("RomFieldRaHash"), string.IsNullOrWhiteSpace(raHash) ? "-" : raHash));
        stack.Children.Add(CreateMetaRow(SpectrumLoc.T("RomDetailsRaModeRow"), ra.IsHardcoreMode ? SpectrumLoc.T("RaBadgeHardcore") : SpectrumLoc.T("RaBadgeCasual")));
        stack.Children.Add(CreateMetaRow(SpectrumLoc.T("RomDetailsRaRichPresenceRow"), ra.IsRichPresenceEnabled ? SpectrumLoc.T("CommonEnabled") : SpectrumLoc.T("CommonDisabled")));

        var statusLabel = new TextBlock { FontSize = 11.5, Foreground = StormThemeBrushes.SecondaryText, TextWrapping = TextWrapping.Wrap };
        var btnRow = new WrapPanel { Orientation = Orientation.Horizontal, Margin = new Thickness(0, 4, 0, 2) };

        var loadBtn = new AuroraVolumetricButton { Height = 32, Padding = new Thickness(12, 0), Margin = new Thickness(0, 0, 8, 4) };
        loadBtn.Content = new TextBlock { Text = SpectrumLoc.T("RomDetailsRaLoadBtn"), FontSize = 11.5, FontWeight = FontWeight.SemiBold, Foreground = StormThemeBrushes.PrimaryText, VerticalAlignment = VerticalAlignment.Center };
        loadBtn.Click += async (_, _) =>
        {
            if (!ra.IsLoggedIn)
            {
                statusLabel.Text = SpectrumLoc.T("RaUiSignInFirst");
                return;
            }
            if (string.IsNullOrWhiteSpace(raHash))
            {
                statusLabel.Text = SpectrumLoc.Format("RaUiNoSetHashFmt", _rom.GetDisplayTitle(), "-");
                return;
            }
            loadBtn.IsEnabled = false;
            var fetched = await ra.FetchGameSessionAsync(raHash);
            Dispatcher.UIThread.Post(() =>
            {
                loadBtn.IsEnabled = true;
                if (fetched != null)
                {
                    _raModalSession = fetched;
                    LoadTab(2);
                }
                else
                {
                    statusLabel.Text = SpectrumLoc.Format("RaUiNoSetHashFmt", _rom.GetDisplayTitle(), raHash);
                }
            });
        };
        btnRow.Children.Add(loadBtn);

        var openHubBtn = new AuroraVolumetricButton { Height = 32, Padding = new Thickness(12, 0), Margin = new Thickness(0, 0, 0, 4) };
        openHubBtn.Content = new TextBlock { Text = SpectrumLoc.T("RomDetailsRaOpenHubBtn"), FontSize = 11.5, FontWeight = FontWeight.SemiBold, Foreground = StormThemeBrushes.Accent, VerticalAlignment = VerticalAlignment.Center };
        openHubBtn.Click += (_, _) =>
        {
            CloseRequested?.Invoke();
            StormSpectrumUiState.Instance.SetNavSection(NavSectionKind.Achievements);
        };
        btnRow.Children.Add(openHubBtn);
        stack.Children.Add(btnRow);
        stack.Children.Add(statusLabel);

        var session = (_raModalSession != null && string.Equals(_raModalSession.GameHash, raHash, StringComparison.OrdinalIgnoreCase))
            ? _raModalSession
            : (ra.ActiveSession != null && string.Equals(ra.ActiveSession.GameHash, raHash, StringComparison.OrdinalIgnoreCase)
                ? ra.ActiveSession
                : null);

        if (session == null)
        {
            stack.Children.Add(new TextBlock
            {
                Text = SpectrumLoc.T("RomDetailsRaNoSessionHint"),
                FontSize = 11.5,
                Foreground = StormThemeBrushes.SecondaryText,
                TextWrapping = TextWrapping.Wrap
            });
            return;
        }

        stack.Children.Add(new TextBlock
        {
            Text = $"{session.GameTitle}  |  {SpectrumLoc.Format("RomDetailsRaSummaryFmt", session.UnlockedCount, session.TotalCount, session.EarnedPoints, session.TotalPoints)}",
            FontSize = 12,
            FontWeight = FontWeight.Bold,
            Foreground = StormThemeBrushes.Accent,
            TextWrapping = TextWrapping.Wrap
        });

        int softUnlocked = session.Achievements.Count(a => a.Unlocked || a.UnlockedHardcore);
        int softPoints = session.Achievements.Where(a => a.Unlocked || a.UnlockedHardcore).Sum(a => a.Points);
        int hardUnlocked = session.Achievements.Count(a => a.UnlockedHardcore);
        int hardPoints2x = session.Achievements.Where(a => a.UnlockedHardcore).Sum(a => a.Points) * 2;
        int totalPoints2x = session.TotalPoints * 2;

        var metricsGrid = new Grid
        {
            ColumnDefinitions = new ColumnDefinitions("*,*"),
            ColumnSpacing = 10,
            Margin = new Thickness(0, 2, 0, 2)
        };
        metricsGrid.Children.Add(CreateDualMetricCard(
            SpectrumLoc.T("RaMetricSoftcore"),
            $"{softUnlocked}/{session.TotalCount} | {softPoints}/{session.TotalPoints} {SpectrumLoc.T("UnitPts")}",
            Color.Parse("#38BDF8")));
        var hardCard = CreateDualMetricCard(
            SpectrumLoc.T("RaMetricHardcore2x"),
            $"{hardUnlocked}/{session.TotalCount} | {hardPoints2x}/{totalPoints2x} {SpectrumLoc.T("UnitPts")}",
            Color.Parse("#FBBF24"));
        Grid.SetColumn(hardCard, 1);
        metricsGrid.Children.Add(hardCard);
        stack.Children.Add(metricsGrid);

        stack.Children.Add(new ProgressBar
        {
            Minimum = 0,
            Maximum = Math.Max(1, session.TotalCount),
            Value = session.UnlockedCount,
            Height = 7,
            CornerRadius = new CornerRadius(4)
        });

        Color amber = StormThemeBrushes.IsDark ? Color.Parse("#FACC15") : Color.Parse("#B45309");
        foreach (var ach in session.Achievements)
        {
            bool earned = ach.Unlocked || ach.UnlockedHardcore;
            Color badgeColor = ach.UnlockedHardcore ? amber : (ach.Unlocked ? Color.Parse("#10B981") : Color.Parse("#38BDF8"));
            var row = new Border
            {
                Padding = new Thickness(10, 7),
                CornerRadius = new CornerRadius(8),
                Background = StormThemeBrushes.RowSurface,
                BorderBrush = new SolidColorBrush(Color.FromArgb(earned ? (byte)190 : (byte)70, badgeColor.R, badgeColor.G, badgeColor.B)),
                BorderThickness = new Thickness(1)
            };
            var g = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto"), ColumnSpacing = 10 };
            var col = new StackPanel { Spacing = 2 };
            col.Children.Add(new TextBlock { Text = ach.Title, FontSize = 11.5, FontWeight = FontWeight.Bold, Foreground = StormThemeBrushes.PrimaryText, TextWrapping = TextWrapping.Wrap });
            col.Children.Add(new TextBlock { Text = ach.Description, FontSize = 10.5, Foreground = StormThemeBrushes.SecondaryText, TextWrapping = TextWrapping.Wrap });
            g.Children.Add(col);

            var right = new StackPanel { Spacing = 2, HorizontalAlignment = HorizontalAlignment.Right, VerticalAlignment = VerticalAlignment.Center };
            right.Children.Add(new TextBlock { Text = $"{ach.Points} {SpectrumLoc.T("UnitPts")}", FontSize = 11, FontWeight = FontWeight.Bold, Foreground = new SolidColorBrush(amber), HorizontalAlignment = HorizontalAlignment.Right });
            right.Children.Add(new TextBlock { Text = ach.UnlockedHardcore ? SpectrumLoc.T("RaBadgeHardcore") : (ach.Unlocked ? SpectrumLoc.T("RaBadgeCasual") : SpectrumLoc.T("RaBadgeLocked")), FontSize = 9, FontWeight = FontWeight.Bold, Foreground = new SolidColorBrush(badgeColor), HorizontalAlignment = HorizontalAlignment.Right });
            g.Children.Add(right);
            Grid.SetColumn(right, 1);

            row.Child = g;
            stack.Children.Add(row);
        }
    }

    private void BuildSavesTab(StackPanel stack)
    {
        string key = _rom.IsCloudSgw
            ? _rom.FileName
            : (!string.IsNullOrWhiteSpace(_rom.FilePath) ? _rom.FilePath : _rom.FileName);
        stack.Children.Add(CreateMetaRow(SpectrumLoc.T("RomFieldStatesDir"), StormSpectrumPaths.StatesDirectory));

        for (int i = 0; i < 10; i++)
        {
            int slot = i;
            string slotPath = StormSpectrumPaths.GetSaveStateFilePath(key, slot);
            string thumbPath = StormSpectrumPaths.GetSaveStateThumbnailPath(key, slot);
            bool exists = File.Exists(slotPath);
            var row = new Border
            {
                Padding = new Thickness(10, 6),
                CornerRadius = new CornerRadius(8),
                Background = StormThemeBrushes.RowSurface,
                BorderBrush = StormThemeBrushes.SubtleBorder,
                BorderThickness = new Thickness(1)
            };
            var g = new Grid { ColumnDefinitions = new ColumnDefinitions("Auto,78,*,Auto"), ColumnSpacing = 10 };

            var thumbBox = new Border
            {
                Width = 64,
                Height = 42,
                CornerRadius = new CornerRadius(6),
                Background = StormThemeBrushes.CardSurface,
                BorderBrush = StormThemeBrushes.SubtleBorder,
                BorderThickness = new Thickness(1),
                ClipToBounds = true,
                Child = new Image
                {
                    Stretch = Stretch.Uniform,
                    Source = File.Exists(thumbPath) ? BitmapHelper.LoadBitmapCached(thumbPath) : null
                }
            };
            g.Children.Add(thumbBox);

            var slotLbl = new TextBlock { Text = SpectrumLoc.Format("SlotNumberFmt", slot + 1), FontSize = 11.5, FontWeight = FontWeight.Bold, Foreground = StormThemeBrushes.PrimaryText, VerticalAlignment = VerticalAlignment.Center };
            g.Children.Add(slotLbl);
            Grid.SetColumn(slotLbl, 1);

            var dt = new TextBlock
            {
                Text = exists ? $"{new FileInfo(slotPath).Length / 1024.0:0.1} {SpectrumLoc.T("UnitKb")} | {File.GetLastWriteTime(slotPath):dd.MM.yyyy HH:mm}" : SpectrumLoc.T("SlotEmptyLabel"),
                FontSize = 11,
                Foreground = StormThemeBrushes.SecondaryText,
                VerticalAlignment = VerticalAlignment.Center,
                TextTrimming = TextTrimming.CharacterEllipsis
            };
            g.Children.Add(dt);
            Grid.SetColumn(dt, 2);

            if (exists)
            {
                var delBtn = new Button { Width = 28, Height = 28, Background = Brushes.Transparent, BorderThickness = new Thickness(0), Cursor = new Cursor(StandardCursorType.Hand), Content = new AuroraVectorIcon { Kind = AuroraIconKind.TrashClean, Size = 13 } };
                delBtn.Click += (_, _) =>
                {
                    try { File.Delete(slotPath); } catch { }
                    try { if (File.Exists(thumbPath)) File.Delete(thumbPath); } catch { }
                    LoadTab(3);
                };
                g.Children.Add(delBtn);
                Grid.SetColumn(delBtn, 3);
            }
            row.Child = g;
            stack.Children.Add(row);
        }
    }

    private static Border CreateDualMetricCard(string label, string value, Color accent)
    {
        var sp = new StackPanel { Spacing = 2 };
        sp.Children.Add(new TextBlock
        {
            Text = label,
            FontSize = 10,
            FontWeight = FontWeight.Bold,
            Foreground = new SolidColorBrush(accent)
        });
        sp.Children.Add(new TextBlock
        {
            Text = value,
            FontSize = 11.5,
            FontWeight = FontWeight.Bold,
            Foreground = StormThemeBrushes.PrimaryText,
            TextTrimming = TextTrimming.CharacterEllipsis
        });
        return new Border
        {
            Padding = new Thickness(10, 7),
            CornerRadius = new CornerRadius(8),
            Background = StormThemeBrushes.BadgeFill(accent),
            BorderBrush = StormThemeBrushes.BadgeBorder(accent),
            BorderThickness = new Thickness(1),
            Child = sp
        };
    }

    private static Grid CreateMetaRow(string label, string val)
    {
        var g = new Grid { ColumnDefinitions = new ColumnDefinitions("190,*"), Margin = new Thickness(0, 2) };
        g.Children.Add(new TextBlock { Text = label, FontSize = 11, Foreground = StormThemeBrushes.SecondaryText });
        var vt = new TextBlock { Text = val, FontSize = 11, FontWeight = FontWeight.SemiBold, Foreground = StormThemeBrushes.PrimaryText, TextTrimming = TextTrimming.CharacterEllipsis };
        g.Children.Add(vt);
        Grid.SetColumn(vt, 1);
        StormTooltipHelper.SetTooltipFromParts(g, label, val);
        return g;
    }

    private void BuildConfigTab(StackPanel stack)
    {
        var ui = StormSpectrumUiState.Instance;
        var s = ui.Settings;
        string romKey = !string.IsNullOrWhiteSpace(_rom.FileName) ? _rom.FileName : _rom.Title;
        var existing = s.GetPerGameConfig(romKey);
        var working = existing == null
            ? new PerGameRomConfig()
            : new PerGameRomConfig
            {
                Submodel = existing.Submodel,
                JitMode = existing.JitMode,
                CompilerProfile = existing.CompilerProfile,
                CpuTurboMhz = existing.CpuTurboMhz,
                JoystickType = existing.JoystickType,
                JoystickMode = existing.JoystickMode,
                ControlProfileId = existing.ControlProfileId,
                CustomButtons = existing.CustomButtons != null ? [.. existing.CustomButtons] : null,
                VideoFilter = existing.VideoFilter,
                ScaleMode = existing.ScaleMode,
                BorderMode = existing.BorderMode,
                PaletteMode = existing.PaletteMode,
                AyEnabled = existing.AyEnabled,
                AyStereoMode = existing.AyStereoMode,
                TapeFastLoad = existing.TapeFastLoad,
                FastForwardMultiplier = existing.FastForwardMultiplier,
                RewindEnabled = existing.RewindEnabled
            };

        stack.Children.Add(new TextBlock
        {
            Text = SpectrumLoc.T("RomConfigHeader"),
            FontSize = 13,
            FontWeight = FontWeight.Bold,
            Foreground = StormThemeBrushes.PrimaryText
        });
        stack.Children.Add(new TextBlock
        {
            Text = SpectrumLoc.T("RomConfigSub"),
            FontSize = 11,
            Foreground = StormThemeBrushes.SecondaryText,
            TextWrapping = TextWrapping.Wrap,
            Margin = new Thickness(0, 0, 0, 6)
        });

        string globalLbl = SpectrumLoc.T("RomConfigUseGlobal");

        ComboBox AddComboRow(string label, string[] items, int selectedIdx, Action<int> onPick, TextBlock? liveDesc = null, string? tooltip = null)
        {
            var rowStack = new StackPanel { Spacing = 3, Margin = new Thickness(0, 2) };
            var g = new Grid { ColumnDefinitions = new ColumnDefinitions("190,*"), ColumnSpacing = 8 };
            g.Children.Add(new TextBlock
            {
                Text = label,
                FontSize = 11.5,
                Foreground = StormThemeBrushes.SecondaryText,
                VerticalAlignment = VerticalAlignment.Center
            });
            var cb = new ComboBox
            {
                ItemsSource = items,
                SelectedIndex = Math.Clamp(selectedIdx, 0, Math.Max(0, items.Length - 1)),
                HorizontalAlignment = HorizontalAlignment.Stretch,
                FontSize = 11.5
            };
            cb.SelectionChanged += (_, _) =>
            {
                if (cb.SelectedIndex >= 0) onPick(cb.SelectedIndex);
            };
            StormTooltipHelper.SetTooltipFromParts(cb, label, tooltip);
            StormTooltipHelper.SetTooltipFromParts(g, label, tooltip);
            g.Children.Add(cb);
            Grid.SetColumn(cb, 1);
            rowStack.Children.Add(g);
            if (liveDesc != null)
            {
                liveDesc.Margin = new Thickness(198, 0, 0, 2);
                rowStack.Children.Add(liveDesc);
            }
            stack.Children.Add(rowStack);
            return cb;
        }

        // Submodel
        var submodels = SpectrumSystems.Get(_rom.System).Submodels;
        if (submodels.Length > 0)
        {
            var subItems = new[] { globalLbl }.Concat(submodels.Select(m => m.DisplayName)).ToArray();
            int subIdx = working.Submodel.HasValue
                ? Array.FindIndex(submodels, m => m.Model == working.Submodel.Value) + 1
                : 0;
            AddComboRow(SpectrumLoc.T("SetSubmodel"), subItems, Math.Max(0, subIdx), idx =>
            {
                working.Submodel = idx == 0 ? null : submodels[idx - 1].Model;
            }, tooltip: SpectrumLoc.T("SetSubmodelSub"));
        }

        // STORM COMPILER 5-Profile Override with live description
        string[] jitProfiles = ["auto", "compatibility", "balanced", "performance", "ultra"];
        string[] jitNames =
        [
            globalLbl,
            SpectrumLoc.T("CompilerProfileAuto"),
            SpectrumLoc.T("CompilerProfileCompatibility"),
            SpectrumLoc.T("CompilerProfileBalanced"),
            SpectrumLoc.T("CompilerProfilePerformance"),
            SpectrumLoc.T("CompilerProfileUltra")
        ];
        string[] jitDescs =
        [
            string.Empty,
            SpectrumLoc.T("CompilerProfileAutoDesc"),
            SpectrumLoc.T("CompilerProfileCompatibilityDesc"),
            SpectrumLoc.T("CompilerProfileBalancedDesc"),
            SpectrumLoc.T("CompilerProfilePerformanceDesc"),
            SpectrumLoc.T("CompilerProfileUltraDesc")
        ];
        var jitDescLbl = new TextBlock { FontSize = 10.5, Foreground = StormThemeBrushes.SecondaryText, TextWrapping = TextWrapping.Wrap };
        string? curPerProfile = !string.IsNullOrWhiteSpace(working.CompilerProfile)
            ? StormSpectrum.Core.Configuration.StormCompilerProfiles.Normalize(working.CompilerProfile)
            : (working.JitMode.HasValue ? StormSpectrum.Core.Configuration.StormCompilerProfiles.FromJitMode(working.JitMode.Value) : null);
        int jitIdx = curPerProfile != null ? Math.Max(0, Array.IndexOf(jitProfiles, curPerProfile) + 1) : 0;
        jitDescLbl.Text = jitDescs[Math.Clamp(jitIdx, 0, jitDescs.Length - 1)];
        jitDescLbl.IsVisible = !string.IsNullOrEmpty(jitDescLbl.Text);
        AddComboRow(SpectrumLoc.T("JitModeCompiler"), jitNames, jitIdx, idx =>
        {
            if (idx <= 0)
            {
                working.CompilerProfile = null;
                working.JitMode = null;
            }
            else
            {
                string prof = jitProfiles[Math.Clamp(idx - 1, 0, jitProfiles.Length - 1)];
                working.CompilerProfile = prof;
                working.JitMode = StormSpectrum.Core.Configuration.StormCompilerProfiles.ToJitMode(prof);
            }
            jitDescLbl.Text = jitDescs[Math.Clamp(idx, 0, jitDescs.Length - 1)];
            jitDescLbl.IsVisible = !string.IsNullOrEmpty(jitDescLbl.Text);
        }, jitDescLbl, SpectrumLoc.T("SetJitModeSub"));

        // CPU Turbo MHz with live description
        int[] turboVals = [0, 7, 14, 28, 56];
        string[] turboNames =
        [
            globalLbl,
            SpectrumLoc.T("CpuTurboNative"),
            SpectrumLoc.T("CpuTurbo7"),
            SpectrumLoc.T("CpuTurbo14"),
            SpectrumLoc.T("CpuTurbo28"),
            SpectrumLoc.T("CpuTurbo56")
        ];
        string[] turboDescs =
        [
            string.Empty,
            SpectrumLoc.T("CpuTurboNativeDesc"),
            SpectrumLoc.T("CpuTurbo7Desc"),
            SpectrumLoc.T("CpuTurbo14Desc"),
            SpectrumLoc.T("CpuTurbo28Desc"),
            SpectrumLoc.T("CpuTurbo56Desc")
        ];
        var turboDescLbl = new TextBlock { FontSize = 10.5, Foreground = StormThemeBrushes.SecondaryText, TextWrapping = TextWrapping.Wrap };
        int turboIdx = working.CpuTurboMhz.HasValue ? Math.Max(0, Array.IndexOf(turboVals, working.CpuTurboMhz.Value)) + 1 : 0;
        turboDescLbl.Text = turboDescs[Math.Clamp(turboIdx, 0, turboDescs.Length - 1)];
        turboDescLbl.IsVisible = !string.IsNullOrEmpty(turboDescLbl.Text);
        AddComboRow(SpectrumLoc.T("SetCpuTurbo"), turboNames, turboIdx, idx =>
        {
            working.CpuTurboMhz = idx == 0 ? null : turboVals[idx - 1];
            turboDescLbl.Text = turboDescs[Math.Clamp(idx, 0, turboDescs.Length - 1)];
            turboDescLbl.IsVisible = !string.IsNullOrEmpty(turboDescLbl.Text);
        }, turboDescLbl, SpectrumLoc.T("SetCpuTurboSub"));

        // Smart Auto-Controls & Joystick Mode
        string[] joyModeNames =
        [
            globalLbl,
            SpectrumLoc.T("JoyModeAutoAdapt"),
            "Kempston",
            "Sinclair 1 (6-0)",
            "Sinclair 2 (1-5)",
            "Cursor (5-0)",
            "QAOP + Space",
            "Z/X + K/M + Enter",
            "Fuller Box",
            "Mega Drive 3-Btn"
        ];
        int joyModeIdx = working.JoystickMode.HasValue ? (int)working.JoystickMode.Value + 1 : 0;
        var resolvedPreview = SpectrumGameControlDb.ResolveForGame(_rom.GetDisplayTitle(), _rom.System, 0, working.JoystickMode ?? s.JoystickMode);
        var schemePreviewLbl = new TextBlock
        {
            Text = $"{SpectrumLoc.T("CtrlActiveSchemeLabel")}: {resolvedPreview.SchemeName}",
            FontSize = 10.5,
            Foreground = new SolidColorBrush(Color.Parse("#10B981")),
            TextWrapping = TextWrapping.Wrap
        };
        AddComboRow(SpectrumLoc.T("SetJoystickType"), joyModeNames, joyModeIdx, idx =>
        {
            working.JoystickMode = idx == 0 ? null : (StormJoystickMode)(idx - 1);
            var eff = working.JoystickMode ?? s.JoystickMode;
            working.JoystickType = SpectrumGameControlDb.SchemeForMode(eff)?.HardwareJoystick;
            var nextPrev = SpectrumGameControlDb.ResolveForGame(_rom.GetDisplayTitle(), _rom.System, 0, eff);
            schemePreviewLbl.Text = $"{SpectrumLoc.T("CtrlActiveSchemeLabel")}: {nextPrev.SchemeName}";
        }, schemePreviewLbl, SpectrumLoc.T("SetJoystickTypeSub"));

        // Saved Control Profile selector
        var profNames = new[] { globalLbl }.Concat(s.SavedControlProfiles.Select(p => p.Name)).ToArray();
        int profIdx = !string.IsNullOrWhiteSpace(working.ControlProfileId)
            ? s.SavedControlProfiles.FindIndex(p => string.Equals(p.Id, working.ControlProfileId, StringComparison.OrdinalIgnoreCase)) + 1
            : 0;
        AddComboRow(SpectrumLoc.T("CtrlProfilesTitle"), profNames, Math.Max(0, profIdx), idx =>
        {
            working.ControlProfileId = idx == 0 || idx - 1 >= s.SavedControlProfiles.Count ? null : s.SavedControlProfiles[idx - 1].Id;
        }, tooltip: SpectrumLoc.T("CtrlProfilesSub"));

        // Video Filter with live description
        string[] filterNames =
        [
            globalLbl,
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
        ];
        string[] filterDescs =
        [
            string.Empty,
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
        var filterDescLbl = new TextBlock { FontSize = 10.5, Foreground = StormThemeBrushes.SecondaryText, TextWrapping = TextWrapping.Wrap };
        int filterIdx = working.VideoFilter.HasValue ? (int)working.VideoFilter.Value + 1 : 0;
        filterDescLbl.Text = filterDescs[Math.Clamp(filterIdx, 0, filterDescs.Length - 1)];
        filterDescLbl.IsVisible = !string.IsNullOrEmpty(filterDescLbl.Text);
        AddComboRow(SpectrumLoc.T("SetVideoFilter"), filterNames, filterIdx, idx =>
        {
            working.VideoFilter = idx == 0 ? null : (StormVideoFilter)(idx - 1);
            filterDescLbl.Text = filterDescs[Math.Clamp(idx, 0, filterDescs.Length - 1)];
            filterDescLbl.IsVisible = !string.IsNullOrEmpty(filterDescLbl.Text);
        }, filterDescLbl, SpectrumLoc.T("SetVideoFilterSub"));

        // Aspect Ratio / Scale Mode
        string[] scaleNames = [globalLbl, SpectrumLoc.T("ScaleFit"), SpectrumLoc.T("ScaleInteger"), SpectrumLoc.T("ScaleStretch")];
        int scaleIdx = working.ScaleMode.HasValue ? (int)working.ScaleMode.Value + 1 : 0;
        AddComboRow(SpectrumLoc.T("SetScaleMode"), scaleNames, scaleIdx, idx =>
        {
            working.ScaleMode = idx == 0 ? null : (SpectrumScaleMode)(idx - 1);
        }, tooltip: SpectrumLoc.T("SetScaleModeSub"));

        // Border Mode
        string[] borderNames = [globalLbl, SpectrumLoc.T("BorderNormal"), SpectrumLoc.T("BorderCompact"), SpectrumLoc.T("BorderNone")];
        int borderIdx = working.BorderMode.HasValue ? working.BorderMode.Value + 1 : 0;
        AddComboRow(SpectrumLoc.T("SetBorderMode"), borderNames, borderIdx, idx =>
        {
            working.BorderMode = idx == 0 ? null : idx - 1;
        }, tooltip: SpectrumLoc.T("SetBorderModeSub"));

        // Palette Mode
        string[] palNames =
        [
            globalLbl,
            SpectrumLoc.T("PaletteRgb"),
            SpectrumLoc.T("PalettePalComposite"),
            SpectrumLoc.T("PaletteUlaPlus"),
            SpectrumLoc.T("PaletteMonoWhite"),
            SpectrumLoc.T("PaletteMonoGreen"),
            SpectrumLoc.T("PaletteMonoAmber")
        ];
        int palIdx = working.PaletteMode.HasValue ? (int)working.PaletteMode.Value + 1 : 0;
        AddComboRow(SpectrumLoc.T("SetPaletteMode"), palNames, palIdx, idx =>
        {
            working.PaletteMode = idx == 0 ? null : (StormPaletteMode)(idx - 1);
        }, tooltip: SpectrumLoc.T("SetPaletteModeSub"));

        // AY Sound
        string[] boolOpts = [globalLbl, SpectrumLoc.T("CommonEnabled"), SpectrumLoc.T("CommonDisabled")];
        int ayIdx = working.AyEnabled.HasValue ? (working.AyEnabled.Value ? 1 : 2) : 0;
        AddComboRow(SpectrumLoc.T("SetAyEnabled"), boolOpts, ayIdx, idx =>
        {
            working.AyEnabled = idx == 0 ? null : (idx == 1);
        }, tooltip: SpectrumLoc.T("SetAyEnabledSub"));

        // AY Stereo
        string[] stereoOpts = [globalLbl, "ABC", "ACB", "Mono"];
        int stereoIdx = working.AyStereoMode.HasValue ? (int)working.AyStereoMode.Value + 1 : 0;
        AddComboRow(SpectrumLoc.T("SetAyStereo"), stereoOpts, stereoIdx, idx =>
        {
            working.AyStereoMode = idx == 0 ? null : (StormAyStereoMode)(idx - 1);
        }, tooltip: SpectrumLoc.T("SetAyStereoSub"));

        // Fast Tape Load
        int tapeIdx = working.TapeFastLoad.HasValue ? (working.TapeFastLoad.Value ? 1 : 2) : 0;
        AddComboRow(SpectrumLoc.T("SetTapeFastLoad"), boolOpts, tapeIdx, idx =>
        {
            working.TapeFastLoad = idx == 0 ? null : (idx == 1);
        }, tooltip: SpectrumLoc.T("SetTapeFastLoadSub"));

        // Fast Forward Speed Override
        float[] ffMultVals = [1.5f, 2.0f, 3.0f, 4.0f, 6.0f, 8.0f];
        string[] ffMultNames = [globalLbl, "1.5x", "2.0x", "3.0x", "4.0x", "6.0x", "8.0x"];
        int ffIdx = working.FastForwardMultiplier.HasValue
            ? Array.FindIndex(ffMultVals, v => Math.Abs(v - working.FastForwardMultiplier.Value) < 0.05f) + 1
            : 0;
        AddComboRow(SpectrumLoc.T("SetFastForwardMult"), ffMultNames, Math.Max(0, ffIdx), idx =>
        {
            working.FastForwardMultiplier = idx == 0 ? null : ffMultVals[idx - 1];
        }, tooltip: SpectrumLoc.T("SetFastForwardMultSub"));

        // Time Rewind Override
        int rewindIdx = working.RewindEnabled.HasValue ? (working.RewindEnabled.Value ? 1 : 2) : 0;
        AddComboRow(SpectrumLoc.T("SetRewindEnabled"), boolOpts, rewindIdx, idx =>
        {
            working.RewindEnabled = idx == 0 ? null : (idx == 1);
        }, tooltip: SpectrumLoc.T("SetRewindEnabledSub"));

        // Custom Per-Game Macro Buttons Editor
        var macroBox = new Border
        {
            Margin = new Thickness(0, 6, 0, 0),
            Padding = new Thickness(10, 8),
            CornerRadius = new CornerRadius(8),
            Background = StormThemeBrushes.RowSurface,
            BorderBrush = StormThemeBrushes.SubtleBorder,
            BorderThickness = new Thickness(1)
        };
        var macroStack = new StackPanel { Spacing = 6 };
        macroStack.Children.Add(new TextBlock { Text = SpectrumLoc.T("CtrlMacroButtonsTitle"), FontSize = 11.5, FontWeight = FontWeight.Bold, Foreground = StormThemeBrushes.PrimaryText });
        var macroListPanel = new StackPanel { Spacing = 4 };
        void RebuildMacroList()
        {
            macroListPanel.Children.Clear();
            var list = working.CustomButtons ?? [];
            if (list.Count == 0)
            {
                macroListPanel.Children.Add(new TextBlock { Text = SpectrumLoc.T("CtrlMacroEmpty"), FontSize = 10.5, Foreground = StormThemeBrushes.SecondaryText });
                return;
            }
            for (int mi = 0; mi < list.Count; mi++)
            {
                int idx = mi;
                var b = list[mi];
                var r = new Grid { ColumnDefinitions = new ColumnDefinitions("*,Auto"), ColumnSpacing = 8 };
                r.Children.Add(new TextBlock
                {
                    Text = $"{b.Label}  [{b.PrimaryKey}{(b.SecondaryKey != StormVKey.None ? " + " + b.SecondaryKey : string.Empty)}]",
                    FontSize = 11,
                    Foreground = StormThemeBrushes.PrimaryText,
                    VerticalAlignment = VerticalAlignment.Center
                });
                var delBtn = new Button { Content = SpectrumLoc.T("BtnRemove"), Height = 24, FontSize = 10, Padding = new Thickness(8, 0) };
                delBtn.Click += (_, _) => { list.RemoveAt(idx); RebuildMacroList(); };
                r.Children.Add(delBtn);
                Grid.SetColumn(delBtn, 1);
                macroListPanel.Children.Add(r);
            }
        }
        RebuildMacroList();
        macroStack.Children.Add(macroListPanel);

        StormVKey[] mKeys = [StormVKey.Space, StormVKey.Enter, StormVKey.D1, StormVKey.D2, StormVKey.D0, StormVKey.Q, StormVKey.A, StormVKey.O, StormVKey.P, StormVKey.M, StormVKey.S, StormVKey.J, StormVKey.CapsShift, StormVKey.SymbolShift, StormVKey.Break];
        var mKey2Opts = new[] { StormVKey.None }.Concat(mKeys).ToArray();
        var mLbl = new TextBox { PlaceholderText = SpectrumLoc.T("CtrlMacroLabelHint"), Width = 110, Height = 28, FontSize = 11 };
        var mK1 = new ComboBox { ItemsSource = mKeys.Select(k => k.ToString()).ToArray(), SelectedIndex = 0, Width = 96, Height = 28, FontSize = 11 };
        var mK2 = new ComboBox { ItemsSource = mKey2Opts.Select(k => k == StormVKey.None ? "+None" : "+" + k).ToArray(), SelectedIndex = 0, Width = 92, Height = 28, FontSize = 11 };
        var mAdd = new Button { Content = SpectrumLoc.T("CtrlMacroAddBtn"), Height = 28, FontSize = 11, Padding = new Thickness(10, 0) };
        mAdd.Click += (_, _) =>
        {
            working.CustomButtons ??= [];
            var pk = mKeys[Math.Clamp(mK1.SelectedIndex, 0, mKeys.Length - 1)];
            var sk = mKey2Opts[Math.Clamp(mK2.SelectedIndex, 0, mKey2Opts.Length - 1)];
            string txt = string.IsNullOrWhiteSpace(mLbl.Text) ? pk.ToString() : mLbl.Text.Trim();
            working.CustomButtons.Add(new CustomMacroButton { Label = txt, PrimaryKey = pk, SecondaryKey = sk });
            mLbl.Text = string.Empty;
            RebuildMacroList();
        };
        var mAddRow = new WrapPanel { Orientation = Orientation.Horizontal };
        mLbl.Margin = new Thickness(0, 0, 6, 4);
        mK1.Margin = new Thickness(0, 0, 6, 4);
        mK2.Margin = new Thickness(0, 0, 6, 4);
        mAddRow.Children.Add(mLbl);
        mAddRow.Children.Add(mK1);
        mAddRow.Children.Add(mK2);
        mAddRow.Children.Add(mAdd);
        macroStack.Children.Add(mAddRow);
        macroBox.Child = macroStack;
        stack.Children.Add(macroBox);

        // Save + Reset buttons
        var btnRow = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 10, Margin = new Thickness(0, 12, 0, 4) };
        var saveBtn = new AuroraVolumetricButton
        {
            IsHero = true,
            Height = 34,
            Padding = new Thickness(16, 4),
            Content = new TextBlock { Text = SpectrumLoc.T("RomConfigSaveBtn"), FontSize = 12, FontWeight = FontWeight.Bold, Foreground = Brushes.White }
        };
        saveBtn.Click += (_, _) =>
        {
            bool hasAny = working.Submodel.HasValue || working.JitMode.HasValue || working.CpuTurboMhz.HasValue ||
                          working.JoystickType.HasValue || working.JoystickMode.HasValue || !string.IsNullOrWhiteSpace(working.ControlProfileId) ||
                          (working.CustomButtons != null && working.CustomButtons.Count > 0) ||
                          working.VideoFilter.HasValue || working.ScaleMode.HasValue || working.BorderMode.HasValue ||
                          working.PaletteMode.HasValue || working.AyEnabled.HasValue || working.AyStereoMode.HasValue ||
                          working.TapeFastLoad.HasValue || working.FastForwardMultiplier.HasValue || working.RewindEnabled.HasValue;
            s.SetPerGameConfig(romKey, hasAny ? working : null);
            ui.SaveAndApplySettings();
            ui.NotifyStatus(SpectrumLoc.T("RomConfigSavedMsg"));
        };
        StormTooltipHelper.SetTooltip(saveBtn, SpectrumLoc.T("RomConfigSub"));
        var resetBtn = new AuroraVolumetricButton
        {
            Height = 34,
            Padding = new Thickness(14, 4),
            Content = new TextBlock { Text = SpectrumLoc.T("RomConfigResetBtn"), FontSize = 12, FontWeight = FontWeight.SemiBold, Foreground = StormThemeBrushes.PrimaryText }
        };
        resetBtn.Click += (_, _) =>
        {
            s.SetPerGameConfig(romKey, null);
            ui.SaveAndApplySettings();
            ui.NotifyStatus(SpectrumLoc.T("RomConfigResetMsg"));
            LoadTab(4);
        };
        StormTooltipHelper.SetTooltip(resetBtn, SpectrumLoc.T("RomConfigResetMsg"));
        btnRow.Children.Add(saveBtn);
        btnRow.Children.Add(resetBtn);
        stack.Children.Add(btnRow);
    }
}
