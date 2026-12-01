// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using StormSpectrum.Core.Models;
using StormSpectrum.Core.Native;

namespace StormSpectrum.Core.Subsystems;

/// <summary>
/// Manages virtual cassette tape deck playback (.tap, .tzx, .t81) and floppy disk drives (.trd, .scl, .dsk, .mgt, .mdv).
/// </summary>
public static unsafe class TapeDeckService
{
    public static SpectrumTapeSnapshot GetStatus(nint ctx)
    {
        if (ctx == nint.Zero || !NativeCore.IsAvailable)
        {
            return default;
        }

        StormTapeStatus status = default;
        if (NativeCore.storm_spectrum_tape_get_status(ctx, &status) == 0)
        {
            return default;
        }

        return new SpectrumTapeSnapshot(
            Present: status.present != 0,
            Playing: status.playing != 0,
            Recording: status.recording != 0,
            CurrentBlock: status.current_block,
            TotalBlocks: status.total_blocks,
            BlockName: status.GetBlockName()
        );
    }

    public static bool Play(nint ctx) => ctx != nint.Zero && NativeCore.IsAvailable && NativeCore.storm_spectrum_tape_play(ctx) != 0;
    public static bool Stop(nint ctx) => ctx != nint.Zero && NativeCore.IsAvailable && NativeCore.storm_spectrum_tape_stop(ctx) != 0;
    public static bool Rewind(nint ctx) => ctx != nint.Zero && NativeCore.IsAvailable && NativeCore.storm_spectrum_tape_rewind(ctx) != 0;
    public static bool SelectBlock(nint ctx, int blockIndex) => ctx != nint.Zero && NativeCore.IsAvailable && NativeCore.storm_spectrum_tape_select_block(ctx, blockIndex) != 0;

    public static bool InsertDisk(nint ctx, int drive, string path)
    {
        if (ctx == nint.Zero || string.IsNullOrWhiteSpace(path) || !File.Exists(path) || !NativeCore.IsAvailable)
            return false;
        return NativeCore.storm_spectrum_insert_disk(ctx, drive, path) != 0;
    }

    public static void EjectDisk(nint ctx, int drive)
    {
        if (ctx != nint.Zero && NativeCore.IsAvailable)
            NativeCore.storm_spectrum_eject_disk(ctx, drive);
    }
}
