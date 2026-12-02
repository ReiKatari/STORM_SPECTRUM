// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using System.Text;
using Avalonia;
using Avalonia.Controls;
using Avalonia.Controls.ApplicationLifetimes;
using Avalonia.Threading;
using Storm.AuroraFluid.Kit.Icons;
using Storm.AuroraFluid.Kit.Platform;
using Storm.AuroraFluid.Kit.Themes;
using StormSpectrum.Core.Configuration;
using StormSpectrum.Core.Engine;
using StormSpectrum.Core.Localization;
using StormSpectrum.Core.Native;
using StormSpectrum.Core.Paths;
using StormSpectrum.UI;
using StormSpectrum.UI.Windows;

namespace StormSpectrum.Desktop;

internal static class Program
{
    [STAThread]
    public static int Main(string[] args)
    {
        if (args.Contains("--version", StringComparer.OrdinalIgnoreCase))
        {
            Console.WriteLine($"STORM SPECTRUM {SpectrumLoc.AppVersion}");
            return 0;
        }

        if (args.Contains("--smoke-test", StringComparer.OrdinalIgnoreCase))
        {
            return RunSmokeTest();
        }

        using var singleInstance = new AuroraSingleInstanceService("SPECTRUM");
        bool isPrimary = singleInstance.TryAcquireOrNotifyExisting(() =>
        {
            Dispatcher.UIThread.Post(() =>
            {
                if (Application.Current?.ApplicationLifetime is IClassicDesktopStyleApplicationLifetime desktop &&
                    desktop.MainWindow != null)
                {
                    var win = desktop.MainWindow;
                    if (!win.IsVisible) win.Show();
                    if (win.WindowState == WindowState.Minimized) win.WindowState = WindowState.Normal;
                    win.Activate();
                }
            });
        });

        if (!isPrimary) return 0;

        return BuildAvaloniaApp().StartWithClassicDesktopLifetime(args);
    }

    public static AppBuilder BuildAvaloniaApp()
    {
        var backend = StormGraphicsBackend.Vulkan;
        try
        {
            backend = SpectrumSettingsStore.Load().GraphicsBackend;
        }
        catch { }

        Win32RenderingMode[] renderModes = backend == StormGraphicsBackend.OpenGL
            ? [
                Win32RenderingMode.AngleEgl,
                Win32RenderingMode.Wgl,
                Win32RenderingMode.Vulkan,
                Win32RenderingMode.Software
            ]
            : [
                Win32RenderingMode.Vulkan,
                Win32RenderingMode.AngleEgl,
                Win32RenderingMode.Wgl,
                Win32RenderingMode.Software
            ];

        var builder = AppBuilder.Configure<StormSpectrumApp>()
            .UsePlatformDetect()
            .With(new Win32PlatformOptions
            {
                RenderingMode = renderModes,
                CompositionMode =
                [
                    Win32CompositionMode.WinUIComposition,
                    Win32CompositionMode.DirectComposition,
                    Win32CompositionMode.RedirectionSurface
                ]
            });

        return AuroraGpuBootstrap.ConfigureAuroraGpu(builder, opts =>
        {
            opts.PreferVulkan = backend == StormGraphicsBackend.Vulkan;
        });
    }

    private static int RunSmokeTest()
    {
        Console.WriteLine($"=== STORM SPECTRUM {SpectrumLoc.AppVersion} SMOKE TEST ===");

        var lifetime = new ClassicDesktopStyleApplicationLifetime();
        BuildAvaloniaApp().SetupWithLifetime(lifetime);
        AuroraIconCatalog.VerifyZeroDuplicates();
        int iconCount = Enum.GetValues<AuroraIconKind>().Length;
        int themeCount = AuroraThemeManager.Instance.GetAvailableThemes().Count;
        Console.WriteLine($"[OK] Avalonia initialized | Icons={iconCount} | Themes={themeCount}");

        var mainWin = lifetime.MainWindow as StormSpectrumMainWindow ?? new StormSpectrumMainWindow();
        bool windowCreated = !string.IsNullOrWhiteSpace(mainWin.Title);
        Console.WriteLine($"[OK] MainWindow instantiated: '{mainWin.Title}'");

        bool coreAvail = NativeCore.IsAvailable;
        string coreVer = coreAvail ? NativeCore.GetVersionString() : "MISSING";
        Console.WriteLine($"[OK] Native Core: Available={coreAvail}, Version={coreVer}");
        if (!coreAvail)
        {
            Console.Error.WriteLine("[FAIL] storm_spectrum_core.dll failed to load.");
            return 2;
        }

        using var emu = new SpectrumEmulatorSession();
        byte[] frameBuf = [];
        bool zxOk = TestSystem(emu, StormSpectrumSystem.ZxSpectrum, StormSpectrumModel.Spec128K, ref frameBuf, out int zxW, out int zxH);
        bool nextOk = TestSystem(emu, StormSpectrumSystem.ZxSpectrumNext, StormSpectrumModel.NextIssue4, ref frameBuf, out int nxW, out int nxH);
        bool zx81Ok = TestSystem(emu, StormSpectrumSystem.Zx81, StormSpectrumModel.Zx8116K, ref frameBuf, out int z81W, out int z81H);
        bool samOk = TestSystem(emu, StormSpectrumSystem.SamCoupe, StormSpectrumModel.Sam512K, ref frameBuf, out int samW, out int samH);

        Console.WriteLine($"[OK] System Frame Tests: ZX({zxW}x{zxH})={zxOk}, Next({nxW}x{nxH})={nextOk}, ZX81({z81W}x{z81H})={zx81Ok}, SAM({samW}x{samH})={samOk}");

        StormSpectrumPaths.EnsureDirectories();
        string reportPath = Path.Combine(StormSpectrumPaths.LogsDirectory, "smoke_test_report.json");
        File.WriteAllText(reportPath, $$"""
        {
          "app": "STORM SPECTRUM",
          "version": "{{SpectrumLoc.AppVersion}}",
          "nativeCoreAvailable": {{coreAvail.ToString().ToLowerInvariant()}},
          "nativeCoreVersion": "{{coreVer}}",
          "zxPassed": {{zxOk.ToString().ToLowerInvariant()}},
          "nextPassed": {{nextOk.ToString().ToLowerInvariant()}},
          "zx81Passed": {{zx81Ok.ToString().ToLowerInvariant()}},
          "samPassed": {{samOk.ToString().ToLowerInvariant()}},
          "timestampUtc": "{{DateTime.UtcNow:O}}"
        }
        """, Encoding.UTF8);

        bool allPassed = windowCreated && coreAvail && zxOk && nextOk && zx81Ok && samOk;
        mainWin.Close();
        Console.WriteLine(allPassed ? "=== ALL SMOKE TESTS PASSED (EXIT 0) ===" : "=== SMOKE TEST FAILED ===");
        return allPassed ? 0 : 1;
    }

    private static bool TestSystem(SpectrumEmulatorSession emu, StormSpectrumSystem sys, StormSpectrumModel model, ref byte[] buf, out int w, out int h)
    {
        w = 0; h = 0;
        if (!emu.LoadMediaBufferForTest([], "boot.tap", sys, model)) return false;
        for (int f = 0; f < 10; f++)
        {
            if (!emu.RunSingleFrameForTest(out w, out h)) return false;
        }
        return emu.CopyCurrentFrameBgra(ref buf, out w, out h) > 0 && w > 0 && h > 0;
    }
}
