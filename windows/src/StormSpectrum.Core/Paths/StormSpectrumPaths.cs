// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

namespace StormSpectrum.Core.Paths;

/// <summary>
/// Resolves user data directories for STORM SPECTRUM (%LOCALAPPDATA%\STORM SPECTRUM or portable mode),
/// and discovers ROM directories including Documents\STORM SPECTRUM.
/// </summary>
public static class StormSpectrumPaths
{
    private const string AppFolderName = "STORM SPECTRUM";
    private const string PortableMarkerFileName = "portable.txt";

    private static readonly Lazy<string> s_rootDirectory = new(ResolveRootDirectory);

    public static string RootDirectory => s_rootDirectory.Value;
    public static string SettingsFilePath => Path.Combine(RootDirectory, "settings.json");

    public static string RomsDirectory => Path.Combine(RootDirectory, "roms");
    public static string SavesDirectory => Path.Combine(RootDirectory, "saves");
    public static string StatesDirectory => Path.Combine(RootDirectory, "states");
    public static string BiosDirectory => Path.Combine(RootDirectory, "bios");
    public static string PatchesDirectory => Path.Combine(RootDirectory, "patches");
    public static string CheatsDirectory => Path.Combine(RootDirectory, "cheats");
    public static string ConfigDirectory => Path.Combine(RootDirectory, "config");
    public static string CacheDirectory => Path.Combine(RootDirectory, "cache");
    public static string CoversDirectory => Path.Combine(CacheDirectory, "covers");
    public static string ScreenshotsDirectory => Path.Combine(RootDirectory, "screenshots");
    public static string LogsDirectory => Path.Combine(RootDirectory, "logs");
    public static string ShadersDirectory => Path.Combine(RootDirectory, "shaders");
    public static string CustomShadersDirectory => Path.Combine(ShadersDirectory, "custom");
    public static string CustomBezelsDirectory => Path.Combine(RootDirectory, "custom_bezels");

    public static string RetroAchievementsQueuePath => Path.Combine(ConfigDirectory, "ra_offline_queue.json");
    public static string LibraryCachePath => Path.Combine(CacheDirectory, "rom_library.json");

    public static string DocumentsRomsDirectory => Path.Combine(
        Environment.GetFolderPath(Environment.SpecialFolder.MyDocuments),
        AppFolderName,
        "ROMs");

    public static void EnsureDirectories()
    {
        try
        {
            Directory.CreateDirectory(RootDirectory);
            Directory.CreateDirectory(RomsDirectory);
            Directory.CreateDirectory(SavesDirectory);
            Directory.CreateDirectory(StatesDirectory);
            Directory.CreateDirectory(BiosDirectory);
            Directory.CreateDirectory(PatchesDirectory);
            Directory.CreateDirectory(CheatsDirectory);
            Directory.CreateDirectory(ConfigDirectory);
            Directory.CreateDirectory(CacheDirectory);
            Directory.CreateDirectory(CoversDirectory);
            Directory.CreateDirectory(ScreenshotsDirectory);
            Directory.CreateDirectory(LogsDirectory);
            Directory.CreateDirectory(ShadersDirectory);
            Directory.CreateDirectory(CustomShadersDirectory);
            Directory.CreateDirectory(CustomBezelsDirectory);
            EnsureBundledBiosExtracted(BiosDirectory);
        }
        catch (Exception ex)
        {
            Console.Error.WriteLine($"[StormSpectrumPaths] Warning: Failed to create directories: {ex.Message}");
        }
    }

    /// <summary>
    /// Copies all bundled open-source BIOS/firmware ROMs from assets/bios into the runtime BIOS directory
    /// without overwriting user-supplied custom overrides.
    /// </summary>
    public static void EnsureBundledBiosExtracted(string? targetBiosDir = null)
    {
        try
        {
            string dstRoot = string.IsNullOrWhiteSpace(targetBiosDir) ? BiosDirectory : targetBiosDir;
            Directory.CreateDirectory(dstRoot);

            string? srcRoot = new[]
            {
                Path.Combine(AppContext.BaseDirectory, "assets", "bios"),
                Path.Combine(AppContext.BaseDirectory, "bios"),
            }.FirstOrDefault(Directory.Exists);

            if (string.IsNullOrEmpty(srcRoot)) return;

            foreach (string srcFile in Directory.EnumerateFiles(srcRoot, "*.*", SearchOption.AllDirectories))
            {
                string rel = Path.GetRelativePath(srcRoot, srcFile);
                string dstFile = Path.Combine(dstRoot, rel);
                if (string.Equals(Path.GetFullPath(srcFile), Path.GetFullPath(dstFile), StringComparison.OrdinalIgnoreCase))
                    continue;

                string? dstDir = Path.GetDirectoryName(dstFile);
                if (!string.IsNullOrEmpty(dstDir)) Directory.CreateDirectory(dstDir);

                if (!File.Exists(dstFile) || new FileInfo(dstFile).Length == 0)
                {
                    File.Copy(srcFile, dstFile, overwrite: true);
                }
            }
        }
        catch (Exception ex)
        {
            Console.Error.WriteLine($"[StormSpectrumPaths] Warning: Failed to extract bundled BIOS ROMs: {ex.Message}");
        }
    }

    public static string GetSaveStateFilePath(string romPathOrKey, int slotIndex)
    {
        string safe = SanitizeFileKey(Path.GetFileNameWithoutExtension(romPathOrKey));
        return Path.Combine(StatesDirectory, $"{safe}.st{slotIndex}");
    }

    public static string GetSaveStateThumbnailPath(string romPathOrKey, int slotIndex)
    {
        string safe = SanitizeFileKey(Path.GetFileNameWithoutExtension(romPathOrKey));
        return Path.Combine(StatesDirectory, $"{safe}.st{slotIndex}.png");
    }

    public static string GetCheatsFilePath(string romKey)
    {
        string safe = SanitizeFileKey(romKey);
        return Path.Combine(CheatsDirectory, $"{safe}.json");
    }

    public static string SanitizeFileKey(string raw)
    {
        if (string.IsNullOrWhiteSpace(raw)) return "STORM_SPECTRUM_MEDIA";
        char[] invalid = Path.GetInvalidFileNameChars();
        var chars = raw.Trim().ToCharArray();
        for (int i = 0; i < chars.Length; i++)
        {
            if (Array.IndexOf(invalid, chars[i]) >= 0) chars[i] = '_';
        }
        return new string(chars);
    }

    public static IReadOnlyList<string> DiscoverRomDirectories()
    {
        var discovered = new List<string> { RomsDirectory };

        if (OperatingSystem.IsWindows())
        {
            string userProfile = Environment.GetFolderPath(Environment.SpecialFolder.UserProfile);
            string documents = Environment.GetFolderPath(Environment.SpecialFolder.MyDocuments);
            string downloads = Path.Combine(userProfile, "Downloads");

            string[] candidates =
            [
                Path.Combine(documents, AppFolderName),
                Path.Combine(documents, AppFolderName, "ROMs"),
                Path.Combine(downloads, "ZX Spectrum"),
                Path.Combine(downloads, "Spectrum"),
                Path.Combine(downloads, "ZX81"),
                Path.Combine(downloads, "Sinclair QL"),
                Path.Combine(downloads, "SAM Coupe"),
                Path.Combine(documents, "ROMs", "ZX Spectrum"),
                Path.Combine(documents, "ROMs", "Spectrum"),
                Path.Combine(userProfile, "Emulation", "roms", "zxspectrum"),
                @"D:\ROMs\ZX Spectrum",
                @"E:\ROMs\ZX Spectrum",
                @"F:\ROMs\ZX Spectrum"
            ];

            foreach (string candidate in candidates)
            {
                if (Directory.Exists(candidate) && !discovered.Contains(candidate, StringComparer.OrdinalIgnoreCase))
                {
                    discovered.Add(candidate);
                }
            }
        }

        return discovered;
    }

    private static string ResolveRootDirectory()
    {
        string baseDirectory = AppContext.BaseDirectory;
        string dotPortableMarker = Path.Combine(baseDirectory, ".portable");
        if (File.Exists(dotPortableMarker))
        {
            return Path.Combine(baseDirectory, "data");
        }

        string portableMarker = Path.Combine(baseDirectory, PortableMarkerFileName);
        if (File.Exists(portableMarker))
        {
            return baseDirectory;
        }

        if (OperatingSystem.IsWindows())
        {
            string localAppData = Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData);
            return Path.Combine(localAppData, AppFolderName);
        }

        string home = Environment.GetFolderPath(Environment.SpecialFolder.UserProfile);
        return Path.Combine(home, ".local", "share", AppFolderName);
    }
}
