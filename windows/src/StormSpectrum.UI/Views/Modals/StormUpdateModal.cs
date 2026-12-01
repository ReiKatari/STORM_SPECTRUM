// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using System.Diagnostics;
using System.Reflection;
using System.Text.RegularExpressions;
using Avalonia;
using Avalonia.Controls;
using Avalonia.Input;
using Avalonia.Layout;
using Avalonia.Media;
using Avalonia.Threading;
using Storm.AuroraFluid.Kit.Controls;
using Storm.AuroraFluid.Kit.Icons;
using Storm.AuroraFluid.Kit.Services;
using Storm.AuroraFluid.Kit.Themes;
using StormSpectrum.Core.Localization;
using StormSpectrum.UI.Common;

namespace StormSpectrum.UI.Views.Modals;

/// <summary>
/// 1:1 STORM DS / STORM ecosystem dual-mirror update modal for STORM SPECTRUM 1.0.0.
/// Supports GitHub Releases + stormgamesworld.ru (and storm-games.world fallback),
/// 11-language release notes extraction, 4-chunk download progress, and SHA-256 verification.
/// </summary>
public sealed partial class StormUpdateModal : AuroraGlassCard
{
    public enum UpdateModalMode
    {
        Checking,
        UpdateAvailable,
        UpToDate,
        Error,
    }

    [GeneratedRegex(@"<!--\s*lang\s*:\s*([a-zA-Z_-]+)\s*-->", RegexOptions.IgnoreCase)]
    private static partial Regex CommentLangStartRegex();

    [GeneratedRegex(@"<!--\s*/lang\s*-->", RegexOptions.IgnoreCase)]
    private static partial Regex CommentLangEndRegex();

    private readonly StackPanel _rootStack;
    private readonly TextBlock _titleText;
    private readonly StackPanel _bodyHost;
    private readonly Action? _onRetryCallback;
    private CancellationTokenSource? _downloadCts;
    private bool _isDownloading;
    private ProgressBar? _progressBar;
    private TextBlock? _progressStatsText;
    private AuroraUpdateMirrorOption? _selectedOption;

    public event Action? CloseRequested;

    public StormUpdateModal(UpdateModalMode mode, AuroraUpdateCheckResult? result = null, Action? onRetry = null)
    {
        _onRetryCallback = onRetry;
        Width = 560;
        MaxHeight = 640;
        Padding = new Thickness(0);
        CornerRadius = new CornerRadius(18);
        SpotlightEnabled = true;

        var theme = AuroraThemeManager.Instance.CurrentTheme;
        Background = new SolidColorBrush(theme.CardColor);
        BorderBrush = new SolidColorBrush(theme.BorderColor);
        BorderThickness = new Thickness(1.2);

        _rootStack = new StackPanel { Spacing = 0 };

        var headerGrid = new Grid { Margin = new Thickness(18, 14, 18, 14), ColumnDefinitions = new ColumnDefinitions("Auto,*,Auto") };
        var iconBox = new Border
        {
            Width = 40,
            Height = 40,
            CornerRadius = new CornerRadius(12),
            Background = new SolidColorBrush(Color.FromArgb(36, theme.DefaultAccentColor.R, theme.DefaultAccentColor.G, theme.DefaultAccentColor.B)),
            BorderBrush = new SolidColorBrush(Color.FromArgb(115, theme.DefaultAccentColor.R, theme.DefaultAccentColor.G, theme.DefaultAccentColor.B)),
            BorderThickness = new Thickness(1),
            Child = new AuroraVectorIcon { Kind = AuroraIconKind.UpdateRocket, Size = 20, HorizontalAlignment = HorizontalAlignment.Center, VerticalAlignment = VerticalAlignment.Center }
        };
        headerGrid.Children.Add(iconBox);

        var titleCol = new StackPanel { Spacing = 2, Margin = new Thickness(12, 0, 12, 0), VerticalAlignment = VerticalAlignment.Center };
        _titleText = new TextBlock { Text = "STORM SPECTRUM", FontSize = 17, FontWeight = FontWeight.Bold, Foreground = theme.TextPrimaryBrush };
        titleCol.Children.Add(_titleText);
        titleCol.Children.Add(new TextBlock { Text = $"STORM SPECTRUM {GetCleanCurrentVersion()}", FontSize = 11, Foreground = theme.TextSecondaryBrush });
        headerGrid.Children.Add(titleCol);
        Grid.SetColumn(titleCol, 1);

        var closeBtn = new Border
        {
            Width = 32,
            Height = 32,
            CornerRadius = new CornerRadius(9),
            Background = new SolidColorBrush(theme.HeaderColor),
            BorderBrush = theme.BorderBrush,
            BorderThickness = new Thickness(1),
            Cursor = new Cursor(StandardCursorType.Hand),
            Child = new AuroraVectorIcon { Kind = AuroraIconKind.WindowClose, Size = 14, CustomColorOverride = theme.TextSecondaryBrush, HorizontalAlignment = HorizontalAlignment.Center, VerticalAlignment = VerticalAlignment.Center }
        };
        closeBtn.PointerPressed += (_, _) => RequestSafeClose();
        headerGrid.Children.Add(closeBtn);
        Grid.SetColumn(closeBtn, 2);

        _rootStack.Children.Add(headerGrid);
        _rootStack.Children.Add(new Border { Height = 1, HorizontalAlignment = HorizontalAlignment.Stretch, Background = theme.BorderBrush });

        _bodyHost = new StackPanel { Margin = new Thickness(18, 14, 18, 16), Spacing = 12 };
        _rootStack.Children.Add(_bodyHost);
        Content = _rootStack;

        RenderState(mode, result);
    }

    public void UpdateState(UpdateModalMode mode, AuroraUpdateCheckResult? result = null) => RenderState(mode, result);

    public void RequestSafeClose()
    {
        if (_isDownloading) { _downloadCts?.Cancel(); return; }
        CloseRequested?.Invoke();
    }

    private static string GetCleanCurrentVersion()
    {
        var ver = Assembly.GetEntryAssembly()?.GetName().Version;
        if (ver != null && (ver.Major > 0 || ver.Minor > 0 || ver.Build > 0))
            return $"{Math.Max(0, ver.Major)}.{Math.Max(0, ver.Minor)}.{Math.Max(0, ver.Build)}";
        return SpectrumLoc.AppVersion;
    }

    private void RenderState(UpdateModalMode mode, AuroraUpdateCheckResult? result)
    {
        _bodyHost.Children.Clear();
        var theme = AuroraThemeManager.Instance.CurrentTheme;

        if (mode == UpdateModalMode.Checking)
        {
            _titleText.Text = SpectrumLoc.T("UpdateCheckTitle");
            _bodyHost.Children.Add(new TextBlock { Text = "GitHub Releases + STORM GAMES WORLD...", FontSize = 12.5, Foreground = theme.TextSecondaryBrush });
            _bodyHost.Children.Add(new ProgressBar { IsIndeterminate = true, Height = 6 });
            return;
        }

        if (mode == UpdateModalMode.UpToDate)
        {
            _titleText.Text = SpectrumLoc.T("UpdateUpToDate");
            _bodyHost.Children.Add(new TextBlock
            {
                Text = $"STORM SPECTRUM {GetCleanCurrentVersion()} ({result?.SourceMirror ?? "Mirror"})",
                FontSize = 13,
                FontWeight = FontWeight.SemiBold,
                Foreground = theme.TextPrimaryBrush
            });
            _bodyHost.Children.Add(CreateCloseRow(theme));
            return;
        }

        if (mode == UpdateModalMode.Error || result == null)
        {
            _titleText.Text = "Update Check Error";
            _bodyHost.Children.Add(new TextBlock
            {
                Text = result?.ErrorMessage ?? "Failed to connect to update mirrors.",
                FontSize = 12.5,
                Foreground = theme.TextSecondaryBrush,
                TextWrapping = TextWrapping.Wrap
            });
            var row = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 8, HorizontalAlignment = HorizontalAlignment.Right };
            if (_onRetryCallback != null)
            {
                row.Children.Add(CreateActionBtn(SpectrumLoc.T("UpdateRetry"), true, () => _onRetryCallback()));
            }
            row.Children.Add(CreateActionBtn(SpectrumLoc.T("ActionClose"), false, RequestSafeClose));
            _bodyHost.Children.Add(row);
            return;
        }

        // Update Available
        _titleText.Text = $"{SpectrumLoc.T("UpdateAvailableTitle")} - {result.LatestVersion.ToString(3)}";
        _selectedOption = result.StormOption ?? result.GitHubOption ?? new AuroraUpdateMirrorOption(
            "storm", result.SourceMirror, result.LatestVersion, result.DownloadUrl, result.Changelog,
            result.ExpectedSha256, result.ReleasePageUrl, result.AssetName, result.AssetSizeBytes, result.PublishedAtUtc);

        var mirrorRow = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 8 };
        if (result.StormOption != null)
        {
            mirrorRow.Children.Add(CreateActionBtn("STORM GAMES WORLD", _selectedOption.SourceKey == "storm", () => _selectedOption = result.StormOption));
        }
        if (result.GitHubOption != null)
        {
            mirrorRow.Children.Add(CreateActionBtn("GitHub Releases", _selectedOption.SourceKey == "github", () => _selectedOption = result.GitHubOption));
        }
        _bodyHost.Children.Add(mirrorRow);

        string notes = SelectLocalizedReleaseNotes(_selectedOption.Changelog, SpectrumLoc.CurrentLanguage);
        _bodyHost.Children.Add(new ScrollViewer
        {
            MaxHeight = 260,
            Content = new TextBlock
            {
                Text = string.IsNullOrWhiteSpace(notes) ? "STORM SPECTRUM update package ready." : notes,
                FontSize = 12,
                Foreground = theme.TextSecondaryBrush,
                TextWrapping = TextWrapping.Wrap
            }
        });

        _progressBar = new ProgressBar { Minimum = 0, Maximum = 100, Height = 7, IsVisible = false };
        _progressStatsText = new TextBlock { FontSize = 11, Foreground = theme.TextSecondaryBrush, IsVisible = false };
        _bodyHost.Children.Add(_progressBar);
        _bodyHost.Children.Add(_progressStatsText);

        var actions = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 8, HorizontalAlignment = HorizontalAlignment.Right };
        actions.Children.Add(CreateActionBtn(SpectrumLoc.T("UpdateLater"), false, RequestSafeClose));
        actions.Children.Add(CreateActionBtn(SpectrumLoc.T("UpdateOpenBrowser"), false, () => OpenUrl(_selectedOption.ReleasePageUrl)));
        actions.Children.Add(CreateActionBtn(SpectrumLoc.T("UpdateDownloadInstall"), true, () => _ = StartDownloadAndInstallAsync()));
        _bodyHost.Children.Add(actions);
    }

    private async Task StartDownloadAndInstallAsync()
    {
        if (_isDownloading || _selectedOption == null) return;
        _isDownloading = true;
        _downloadCts = new CancellationTokenSource();
        if (_progressBar != null) _progressBar.IsVisible = true;
        if (_progressStatsText != null) _progressStatsText.IsVisible = true;

        try
        {
            string fileName = string.IsNullOrWhiteSpace(_selectedOption.AssetName)
                ? $"STORM_SPECTRUM_{_selectedOption.LatestVersion.ToString(3)}_Setup.exe"
                : _selectedOption.AssetName;
            string destPath = Path.Combine(Path.GetTempPath(), "STORM_SPECTRUM_Updates", fileName);
            var progress = new Progress<AuroraDownloadProgress>(p =>
            {
                Dispatcher.UIThread.Post(() =>
                {
                    double pct = p.TotalBytes > 0 ? Math.Clamp(p.DownloadedBytes * 100.0 / p.TotalBytes, 0, 100) : 0;
                    if (_progressBar != null) _progressBar.Value = pct;
                    if (_progressStatsText != null)
                        _progressStatsText.Text = $"{p.DownloadedBytes / 1048576.0:F1} / {Math.Max(1, p.TotalBytes) / 1048576.0:F1} MB ({p.SpeedMbPerSec:F1} MB/s)";
                });
            });

            var updater = new AuroraDualMirrorUpdater();
            bool ok = await updater.DownloadAndVerifyAsync(
                _selectedOption.DownloadUrl, destPath, _selectedOption.ExpectedSha256,
                progress, _downloadCts.Token, AuroraDualMirrorUpdater.DefaultGitHubRepo);

            if (ok && File.Exists(destPath) && destPath.EndsWith(".exe", StringComparison.OrdinalIgnoreCase))
            {
                Process.Start(new ProcessStartInfo(destPath) { UseShellExecute = true });
                CloseRequested?.Invoke();
            }
        }
        catch { }
        finally
        {
            _isDownloading = false;
        }
    }

    public static string SelectLocalizedReleaseNotes(string raw, string activeLang)
    {
        if (string.IsNullOrWhiteSpace(raw)) return string.Empty;
        string[] lines = raw.Replace("\r\n", "\n").Split('\n');
        var sections = new Dictionary<string, List<string>>(StringComparer.OrdinalIgnoreCase);
        string? cur = null;

        foreach (string line in lines)
        {
            var start = CommentLangStartRegex().Match(line);
            if (start.Success)
            {
                cur = start.Groups[1].Value.Trim().ToLowerInvariant();
                if (!sections.ContainsKey(cur)) sections[cur] = [];
                continue;
            }
            if (CommentLangEndRegex().IsMatch(line)) { cur = null; continue; }
            if (cur != null) sections[cur].Add(line);
        }

        string norm = activeLang.ToLowerInvariant();
        if (sections.TryGetValue(norm, out var list)) return string.Join("\n", list).Trim();
        string two = norm.Split('-')[0];
        if (sections.TryGetValue(two, out var list2)) return string.Join("\n", list2).Trim();
        if (sections.TryGetValue("en", out var en)) return string.Join("\n", en).Trim();
        return raw.Trim();
    }

    private static void OpenUrl(string? url)
    {
        if (string.IsNullOrWhiteSpace(url)) return;
        try { Process.Start(new ProcessStartInfo(url) { UseShellExecute = true }); } catch { }
    }

    private StackPanel CreateCloseRow(AuroraThemeDefinition theme)
    {
        var row = new StackPanel { Orientation = Orientation.Horizontal, HorizontalAlignment = HorizontalAlignment.Right };
        row.Children.Add(CreateActionBtn(SpectrumLoc.T("ActionClose"), true, RequestSafeClose));
        return row;
    }

    private static AuroraVolumetricButton CreateActionBtn(string text, bool hero, Action onClick)
    {
        var b = new AuroraVolumetricButton
        {
            IsHero = hero,
            Height = 34,
            Padding = new Thickness(14, 0),
            Content = new TextBlock { Text = text, FontSize = 12, FontWeight = FontWeight.SemiBold, Foreground = Brushes.White, VerticalAlignment = VerticalAlignment.Center }
        };
        b.Click += (_, _) => onClick();
        return b;
    }
}
