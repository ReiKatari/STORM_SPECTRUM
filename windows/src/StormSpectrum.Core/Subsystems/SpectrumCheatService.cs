// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using System.Text.Json;
using StormSpectrum.Core.Models;
using StormSpectrum.Core.Native;
using StormSpectrum.Core.Paths;

namespace StormSpectrum.Core.Subsystems;

/// <summary>
/// Manages per-game ZX Spectrum POKEs ("ADDR,VAL", "ADDR:VAL", "POKE ADDR,VAL", "$HEX:VAL")
/// and pushes them into storm_spectrum_core.dll.
/// </summary>
public sealed class SpectrumCheatService
{
    private readonly List<SpectrumCheatEntry> _cheats = [];
    private readonly object _lock = new();

    public IReadOnlyList<SpectrumCheatEntry> Cheats
    {
        get
        {
            lock (_lock) return _cheats.ToList();
        }
    }

    public void LoadCheatsForRom(string romKey)
    {
        if (string.IsNullOrWhiteSpace(romKey)) return;
        string path = StormSpectrumPaths.GetCheatsFilePath(romKey);
        lock (_lock)
        {
            _cheats.Clear();
            if (File.Exists(path))
            {
                try
                {
                    string json = File.ReadAllText(path);
                    var items = JsonSerializer.Deserialize(json, SpectrumJsonContext.Default.ListSpectrumCheatEntry);
                    if (items != null) _cheats.AddRange(items);
                }
                catch { }
            }
        }
    }

    public void SaveCheatsForRom(string romKey)
    {
        if (string.IsNullOrWhiteSpace(romKey)) return;
        try
        {
            Directory.CreateDirectory(StormSpectrumPaths.CheatsDirectory);
            string path = StormSpectrumPaths.GetCheatsFilePath(romKey);
            lock (_lock)
            {
                string json = JsonSerializer.Serialize(_cheats, SpectrumJsonContext.Default.ListSpectrumCheatEntry);
                File.WriteAllText(path, json);
            }
        }
        catch { }
    }

    public void AddCheat(SpectrumCheatEntry entry, string romKey)
    {
        lock (_lock) _cheats.Add(entry);
        SaveCheatsForRom(romKey);
    }

    public void ToggleCheat(int index, string romKey)
    {
        lock (_lock)
        {
            if (index >= 0 && index < _cheats.Count)
                _cheats[index].Enabled = !_cheats[index].Enabled;
        }
        SaveCheatsForRom(romKey);
    }

    public void RemoveCheat(int index, string romKey)
    {
        lock (_lock)
        {
            if (index >= 0 && index < _cheats.Count)
                _cheats.RemoveAt(index);
        }
        SaveCheatsForRom(romKey);
    }

    public void ApplyToNative(nint nativeCtx, bool cheatsAllowed = true)
    {
        if (nativeCtx == nint.Zero || !NativeCore.IsAvailable) return;

        NativeCore.storm_spectrum_cheats_clear(nativeCtx);
        if (!cheatsAllowed) return;

        List<SpectrumCheatEntry> snapshot;
        lock (_lock) snapshot = _cheats.Where(c => c.Enabled).ToList();

        foreach (var cheat in snapshot)
        {
            if (!string.IsNullOrWhiteSpace(cheat.Code))
            {
                string cname = string.IsNullOrWhiteSpace(cheat.Name) ? "POKE" : cheat.Name;
                foreach (var line in cheat.Code.Split(new[] { '\r', '\n' }, StringSplitOptions.RemoveEmptyEntries | StringSplitOptions.TrimEntries))
                {
                    NativeCore.storm_spectrum_cheat_add(nativeCtx, cname, line, 1);
                }
            }
        }
    }
}
