// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using Avalonia;
using Avalonia.Controls;
using Avalonia.Controls.ApplicationLifetimes;
using Avalonia.Themes.Fluent;
using Avalonia.Threading;
using Storm.AuroraFluid.Kit.Icons;
using Storm.AuroraFluid.Kit.Platform;
using Storm.AuroraFluid.Kit.Services;
using Storm.AuroraFluid.Kit.Themes;
using StormSpectrum.Core.Localization;
using StormSpectrum.UI.Common;
using StormSpectrum.UI.Windows;

namespace StormSpectrum.UI;

public class StormSpectrumApp : Application
{
    public override void Initialize()
    {
        Styles.Add(new FluentTheme());
    }

    public override void OnFrameworkInitializationCompleted()
    {
        AuroraIconCatalog.VerifyZeroDuplicates();

        var uiState = StormSpectrumUiState.Instance;
        string savedTheme = string.IsNullOrWhiteSpace(uiState.Settings.Theme) ? AuroraThemeManager.ThemeMidnight : uiState.Settings.Theme;
        string themeKey = savedTheme.Replace("STORM ", "").Trim();

        AuroraAccentKind? parsedAccent = Enum.TryParse<AuroraAccentKind>(uiState.Settings.AccentName, true, out var acc) ? acc : null;
        AuroraTypographyPreset? parsedTypo = Enum.TryParse<AuroraTypographyPreset>(uiState.Settings.TypographyName, true, out var typ) ? typ : null;

        AuroraThemeManager.Instance.ApplyTheme(themeKey, parsedAccent, parsedTypo);
        AuroraTactileFeedbackService.Instance.Enabled = uiState.Settings.UiTactileAudioEnabled;

        if (!string.IsNullOrWhiteSpace(uiState.Settings.Language))
        {
            SpectrumLoc.CurrentLanguage = uiState.Settings.Language;
        }

        if (ApplicationLifetime is IClassicDesktopStyleApplicationLifetime desktop)
        {
            var mainWindow = new StormSpectrumMainWindow();
            desktop.MainWindow = mainWindow;

            var trayIcon = new TrayIcon { ToolTipText = $"STORM SPECTRUM {SpectrumLoc.AppVersion}" };
            string iconPath = Path.Combine(AppContext.BaseDirectory, "assets", "AppIcon.ico");
            if (File.Exists(iconPath))
            {
                try { trayIcon.Icon = new WindowIcon(iconPath); } catch { }
            }

            // Law 1: Iconless, emoji-free dark MIDNIGHT-compatible NativeMenu
            var trayMenu = new NativeMenu();
            trayMenu.Items.Add(new NativeMenuItem($"STORM SPECTRUM {SpectrumLoc.AppVersion}") { IsEnabled = false });
            var statusItem = new NativeMenuItem(SpectrumLoc.T("TrayReady")) { IsEnabled = false };
            trayMenu.Items.Add(statusItem);
            trayMenu.Items.Add(new NativeMenuItemSeparator());

            var openItem = new NativeMenuItem(SpectrumLoc.T("TrayOpenWindow"));
            openItem.Click += (_, _) => AuroraTrayManager.Instance.ShowAndActivate();
            trayMenu.Items.Add(openItem);

            var resumeItem = new NativeMenuItem(SpectrumLoc.T("TrayContinue"));
            resumeItem.Click += (_, _) =>
            {
                AuroraTrayManager.Instance.ShowAndActivate();
                if (!StormSpectrumUiState.Instance.IsEmulationActive) StormSpectrumUiState.Instance.StartEmulation();
                else if (StormSpectrumUiState.Instance.IsPaused) StormSpectrumUiState.Instance.TogglePause();
            };
            trayMenu.Items.Add(resumeItem);

            var pauseItem = new NativeMenuItem(SpectrumLoc.T("TrayPause"));
            pauseItem.Click += (_, _) =>
            {
                if (StormSpectrumUiState.Instance.IsEmulationActive && !StormSpectrumUiState.Instance.IsPaused)
                    StormSpectrumUiState.Instance.TogglePause();
            };
            trayMenu.Items.Add(pauseItem);

            var settingsItem = new NativeMenuItem(SpectrumLoc.T("TraySettings"));
            settingsItem.Click += (_, _) =>
            {
                AuroraTrayManager.Instance.ShowAndActivate();
                StormSpectrumUiState.Instance.SetNavSection(NavSectionKind.Settings);
            };
            trayMenu.Items.Add(settingsItem);

            trayMenu.Items.Add(new NativeMenuItemSeparator());
            var exitItem = new NativeMenuItem(SpectrumLoc.T("TrayExit"));
            exitItem.Click += (_, _) =>
            {
                StormSpectrumUiState.Instance.StopEmulation();
                AuroraTrayManager.Instance.RequestExit();
            };
            trayMenu.Items.Add(exitItem);
            trayIcon.Menu = trayMenu;

            void RefreshTrayMenu()
            {
                Dispatcher.UIThread.Post(() =>
                {
                    var state = StormSpectrumUiState.Instance;
                    bool active = state.IsEmulationActive;
                    bool paused = state.IsPaused;
                    statusItem.Header = active && state.SelectedRom != null
                        ? (paused ? $"{state.SelectedRom.Title} ({SpectrumLoc.T("MenuPause")})" : state.SelectedRom.Title)
                        : SpectrumLoc.T("TrayReady");
                    openItem.Header = SpectrumLoc.T("TrayOpenWindow");
                    resumeItem.Header = SpectrumLoc.T("TrayContinue");
                    resumeItem.IsEnabled = !active || paused || state.SelectedRom != null;
                    pauseItem.Header = SpectrumLoc.T("TrayPause");
                    pauseItem.IsEnabled = active && !paused;
                    settingsItem.Header = SpectrumLoc.T("TraySettings");
                    exitItem.Header = SpectrumLoc.T("TrayExit");
                });
            }

            AuroraLocalizationService.Instance.SetLanguageCode(SpectrumLoc.CurrentLanguage);
            SpectrumLoc.LanguageChanged += lang =>
            {
                AuroraLocalizationService.Instance.SetLanguageCode(lang);
                RefreshTrayMenu();
            };
            uiState.EmulationStarted += _ => RefreshTrayMenu();
            uiState.EmulationStopped += RefreshTrayMenu;
            uiState.StateChanged += RefreshTrayMenu;
            RefreshTrayMenu();

            TrayIcon.SetIcons(this, new TrayIcons { trayIcon });
            AuroraTrayManager.Instance.AttachToWindow(
                mainWindow,
                "STORM SPECTRUM",
                SpectrumLoc.AppVersion,
                trayIcon,
                onShowRequested: () =>
                {
                    StormSpectrumUiState.Instance.SetHiddenToTray(false);
                    mainWindow.Activate();
                });

            mainWindow.Closing += (_, _) =>
            {
                if (!AuroraTrayManager.Instance.IsExitRequestedFromTray)
                    StormSpectrumUiState.Instance.SetHiddenToTray(true);
                else
                {
                    StormSpectrumUiState.Instance.StopEmulation();
                    StormSpectrumUiState.Instance.Emulator.Dispose();
                }
            };
        }

        base.OnFrameworkInitializationCompleted();
    }
}
