// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using StormSpectrum.Core.Models;
using StormSpectrum.Core.Native;

namespace StormSpectrum.Core.Subsystems;

/// <summary>
/// Live STORM COMPILER JIT telemetry reader and execution mode controller (0..3).
/// </summary>
public static unsafe class StormCompilerTelemetry
{
    public static SpectrumCompilerSnapshot ReadStats(nint ctx)
    {
        if (ctx == nint.Zero || !NativeCore.IsAvailable)
        {
            return new SpectrumCompilerSnapshot(3, false, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0f);
        }

        StormCompilerStats st = default;
        if (NativeCore.storm_spectrum_get_compiler_stats(ctx, &st) == 0)
        {
            return new SpectrumCompilerSnapshot(3, false, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0f);
        }

        return new SpectrumCompilerSnapshot(
            Mode: st.mode,
            NativeJitActive: st.native_jit_active != 0,
            CompiledBlocks: st.compiled_blocks,
            NativeJitBlocks: st.native_jit_blocks,
            CacheHits: st.cache_hits,
            CacheMisses: st.cache_misses,
            SmcInvalidations: st.smc_invalidations,
            RoRomHits: st.ro_rom_hits,
            InstructionsRetired: st.instructions_retired,
            CodeCacheUsedBytes: st.code_cache_used_bytes,
            CodeCacheCapacityBytes: st.code_cache_capacity_bytes,
            EstimatedMhz: st.estimated_mhz
        );
    }

    public static void SetMode(nint ctx, StormJitMode mode)
    {
        if (ctx != nint.Zero && NativeCore.IsAvailable)
        {
            NativeCore.storm_spectrum_set_compiler_mode(ctx, (int)mode);
        }
    }

    public static string FormatTelemetryLine(SpectrumCompilerSnapshot s)
    {
        string jitBadge = s.NativeJitActive ? "x64 STORM COMPILER" : s.ModeName;
        double usedKb = s.CodeCacheUsedBytes / 1024.0;
        double capKb = Math.Max(1.0, s.CodeCacheCapacityBytes / 1024.0);
        return $"{jitBadge} | {s.EstimatedMhz:F1} MHz | Blks {s.CompiledBlocks:N0} (Native {s.NativeJitBlocks:N0}) | Hit {s.HitRatePercent:F1}% | SMC {s.SmcInvalidations:N0} | Cache {usedKb:F0}/{capKb:F0} KB";
    }
}
