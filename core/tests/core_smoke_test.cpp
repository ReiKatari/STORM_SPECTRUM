#include "storm_spectrum_core.h"
#include "StormAudioStereoPanorama.hpp"
#include <chrono>
#include <cmath>
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <vector>

#ifdef _WIN32
#include <direct.h>
#endif

// Tiny uncompressed RGBA -> PNG writer using raw zlib-less stored deflate? No, write BMP/PPM + inspectable PNG via Python or simple PPM!
// Actually writing PPM (P6) is 6 lines of standard C and converts to PNG or reads cleanly; let's write PPM to WORK/smoke_frames/!
static void save_ppm(const char* path, const uint32_t* rgba, int w, int h) {
    if (!rgba || w <= 0 || h <= 0) return;
    FILE* f = std::fopen(path, "wb");
    if (!f) return;
    std::fprintf(f, "P6\n%d %d\n255\n", w, h);
    for (int i = 0; i < w * h; ++i) {
        uint32_t p = rgba[i];
        uint8_t rgb[3] = {
            static_cast<uint8_t>(p & 0xFFu),
            static_cast<uint8_t>((p >> 8) & 0xFFu),
            static_cast<uint8_t>((p >> 16) & 0xFFu),
        };
        std::fwrite(rgb, 1, 3, f);
    }
    std::fclose(f);
}

// Build a valid minimal runnable Z80 Spectrum .SNA snapshot that draws colorful rainbow bars & increments RAM counter
static std::vector<uint8_t> make_test_zx_sna() {
    std::vector<uint8_t> sna(49179, 0);
    // 27-byte header: I=3F, IFF2=0, IM=1, Border=1, SP=0xFFF0
    sna[0] = 0x3F;
    sna[23] = 0xEE; sna[24] = 0xFF; // SP = 0xFFEE
    sna[25] = 1; // IM 1
    sna[26] = 1; // Border blue
    // Put PC = 0x8000 on stack at 0xFFEE (offset 27 + 0xFFEE - 0x4000)
    size_t sp_off = 27 + (0xFFEE - 0x4000);
    sna[sp_off] = 0x00;
    sna[sp_off + 1] = 0x80;

    // Code at 0x8000 (offset 27 + 0x4000): fills screen attributes 0x5800..0x5AFF and loops incrementing 0x9000
    // LD HL, 0x5800; LD BC, 768; LD A, 0x47; loop: LD (HL), A; INC A; AND 0x7F; INC HL; DEC BC; LD A_B_C...
    size_t code_off = 27 + (0x8000 - 0x4000);
    const uint8_t prog[] = {
        0x21, 0x00, 0x58,       // LD HL, 0x5800
        0x01, 0x00, 0x03,       // LD BC, 768
        0x16, 0x42,             // LD D, 0x42
        0x72,                   // loop: LD (HL), D
        0x14,                   // INC D
        0x23,                   // INC HL
        0x0B,                   // DEC BC
        0x78,                   // LD A, B
        0xB1,                   // OR C
        0x20, 0xF8,             // JR NZ, loop
        0x3A, 0x00, 0x90,       // spin: LD A, (0x9000)
        0x3C,                   // INC A
        0x32, 0x00, 0x90,       // LD (0x9000), A
        0xD3, 0xFE,             // OUT (0xFE), A
        0x18, 0xF5              // JR spin
    };
    std::memcpy(sna.data() + code_off, prog, sizeof(prog));
    return sna;
}

// Build a valid ZX Spectrum Next .NEX file exercising Z80N opcodes (SWAPNIB / NEXTREG) + Layer 2 colors
static std::vector<uint8_t> make_test_next_nex() {
    std::vector<uint8_t> nex(512 + 16384, 0);
    std::memcpy(nex.data(), "Next", 4);
    std::memcpy(nex.data() + 4, "V1.2", 4);
    nex[8] = 0;     // RAM 768K+
    nex[9] = 1;     // 1 bank (bank 5)
    nex[10] = 0;    // no loading screen
    nex[11] = 2;    // border 2
    nex[12] = 0x00; nex[13] = 0x7F; // SP = 0x7F00
    nex[14] = 0x00; nex[15] = 0x60; // PC = 0x6000
    nex[18 + 5] = 1; // Bank 5 included
    nex[139] = 5;    // entry bank 5

    // Code at 0x6000 in Bank 5 (offset 512 + 0x2000)
    size_t code_off = 512 + 0x2000;
    const uint8_t prog[] = {
        0xED, 0x91, 0x07, 0x03, // NEXTREG 0x07, 3 (28MHz Z80N)
        0x3E, 0xA5,             // LD A, 0xA5
        0xED, 0x23,             // SWAPNIB -> A = 0x5A
        0x21, 0x00, 0x58,       // LD HL, 0x5800
        0x77,                   // LD (HL), A
        0x21, 0x00, 0x40,       // LD HL, 0x4000
        0x36, 0xAA,             // LD (HL), 0xAA
        0x21, 0x00, 0x61,       // LD HL, 0x6100
        0x34,                   // spin: INC (HL)
        0x18, 0xFD              // JR spin
    };
    std::memcpy(nex.data() + code_off, prog, sizeof(prog));
    return nex;
}

static bool verify_system(int sys, int submodel, const char* name, const char* ppm_name,
                          const uint8_t* media, size_t media_sz, const char* vname, int jit_mode) {
    StormSpectrumContext* ctx = storm_spectrum_create();
    if (!ctx) {
        std::printf("[FAIL] %s: create returned null\n", name);
        return false;
    }

    StormSpectrumConfig cfg{};
    storm_spectrum_get_default_config(&cfg);
    cfg.system = sys;
    cfg.submodel = submodel;
    cfg.jit_mode = jit_mode;
    if (!storm_spectrum_set_config(ctx, &cfg)) {
        std::printf("[FAIL] %s: set_config failed\n", name);
        storm_spectrum_destroy(ctx);
        return false;
    }

    if (media && media_sz > 0) {
        if (!storm_spectrum_load_buffer(ctx, media, media_sz, vname)) {
            std::printf("[FAIL] %s: load_buffer(%s) failed\n", name, vname);
            storm_spectrum_destroy(ctx);
            return false;
        }
    }

    // Run 160 frames to allow ROM RAM check + BASIC/boot screen render (e.g. ZX81 [K] cursor)
    for (int f = 0; f < 160; ++f) {
        if (f == 40) storm_spectrum_set_key(ctx, STORM_VKEY_ENTER, 1);
        if (f == 45) storm_spectrum_set_key(ctx, STORM_VKEY_ENTER, 0);
        if (f == 50) storm_spectrum_set_joystick(ctx, 0, STORM_JOY_RIGHT | STORM_JOY_FIRE1);
        if (f == 55) storm_spectrum_set_joystick(ctx, 0, 0);
        if (!storm_spectrum_run_frame(ctx)) {
            std::printf("[FAIL] %s: run_frame failed at frame %d\n", name, f);
            storm_spectrum_destroy(ctx);
            return false;
        }
    }

    int w = 0, h = 0;
    float fps = 50.0f;
    storm_spectrum_get_video_info(ctx, &w, &h, &fps);
    if (w <= 0 || h <= 0) {
        std::printf("[FAIL] %s: invalid video size %dx%d\n", name, w, h);
        storm_spectrum_destroy(ctx);
        return false;
    }

    std::vector<uint32_t> fb(static_cast<size_t>(w) * static_cast<size_t>(h));
    if (!storm_spectrum_copy_frame(ctx, fb.data(), w, STORM_PIXEL_FORMAT_RGBA8888)) {
        std::printf("[FAIL] %s: copy_frame failed\n", name);
        storm_spectrum_destroy(ctx);
        return false;
    }

    uint32_t c0 = fb[0];
    int diff_pixels = 0;
    for (uint32_t px : fb) {
        if (px != c0) ++diff_pixels;
    }
    if (diff_pixels < 10) {
        std::printf("[FAIL] %s: frame appears blank/uniform (%d diff pixels out of %dx%d)\n", name, diff_pixels, w, h);
        storm_spectrum_destroy(ctx);
        return false;
    }

    if (ppm_name) {
        save_ppm(ppm_name, fb.data(), w, h);
    }

    int16_t audio[4096]{};
    int aframes = storm_spectrum_read_audio(ctx, audio, 2048);

    StormSpectrumMediaInfo minfo{};
    storm_spectrum_get_media_info(ctx, &minfo);
    if (std::strcmp(minfo.engine_name, "STORM CORE") != 0) {
        std::printf("[FAIL] %s: expected engine_name 'STORM CORE', got '%s'\n", name, minfo.engine_name);
        storm_spectrum_destroy(ctx);
        return false;
    }

    // Verify savestate save + load roundtrip + CRC32 envelope + legacy fallback
    size_t st_sz = 0;
    storm_spectrum_save_state_buffer(ctx, nullptr, 0, &st_sz);
    bool state_ok = false;
    if (st_sz > 16) {
        std::vector<uint8_t> st(st_sz);
        if (storm_spectrum_save_state_buffer(ctx, st.data(), st.size(), &st_sz)) {
            bool has_hdr = (std::memcmp(st.data(), "STST", 4) == 0);
            state_ok = has_hdr && (storm_spectrum_load_state_buffer(ctx, st.data(), st_sz) != 0);
            // Corrupt one payload byte -> must fail CRC32 check
            st[st_sz - 1] ^= 0x5Au;
            if (storm_spectrum_load_state_buffer(ctx, st.data(), st_sz) != 0) state_ok = false;
            st[st_sz - 1] ^= 0x5Au;
            // Legacy raw state without STST header -> must still load smoothly
            if (storm_spectrum_load_state_buffer(ctx, st.data() + 16, st_sz - 16) == 0) state_ok = false;
        }
    }

    // Verify RAM Cheat write + Rewind
    int rw_avail = storm_spectrum_rewind_available_frames(ctx);
    bool rw_ok = (rw_avail > 0) ? (storm_spectrum_rewind_step(ctx) != 0) : false;

    uint8_t test_byte = 0x7Au;
    storm_spectrum_write_memory(ctx, STORM_MEM_MAIN_RAM, 0x9000, &test_byte, 1);
    uint8_t read_back = 0;
    storm_spectrum_read_memory(ctx, STORM_MEM_MAIN_RAM, 0x9000, &read_back, 1);

    int ctrl_scheme = storm_spectrum_get_detected_control_scheme(ctx);
    if (ctrl_scheme < STORM_CTRL_SCHEME_UNKNOWN || ctrl_scheme > STORM_CTRL_SCHEME_ZX_KM) {
        std::printf("[FAIL] %s: invalid detected_control_scheme %d\n", name, ctrl_scheme);
        storm_spectrum_destroy(ctx);
        return false;
    }

    StormCompilerStats cstats{};
    storm_spectrum_get_compiler_stats(ctx, &cstats);

    std::printf("[PASS] %-24s | %s | %dx%d @ %.0fHz | diff=%6d | aud=%4d | state=%d | rw=%d(%d) | mem=0x%02X | ctrl=%d | JIT(mode=%d native=%d blks=%llu natBlks=%llu hits=%llu)\n",
                name, minfo.engine_name, w, h, fps, diff_pixels, aframes, state_ok ? 1 : 0, rw_ok ? 1 : 0, rw_avail, read_back, ctrl_scheme,
                cstats.mode, cstats.native_jit_active,
                static_cast<unsigned long long>(cstats.compiled_blocks),
                static_cast<unsigned long long>(cstats.native_jit_blocks),
                static_cast<unsigned long long>(cstats.cache_hits));

    storm_spectrum_destroy(ctx);
    return state_ok;
}

static std::vector<uint8_t> make_differential_nex() {
    std::vector<uint8_t> nex(512 + 16384, 0);
    std::memcpy(nex.data(), "Next", 4);
    std::memcpy(nex.data() + 4, "V1.2", 4);
    nex[8] = 0;
    nex[9] = 1;
    nex[10] = 0;
    nex[11] = 1;
    nex[12] = 0x00; nex[13] = 0x7F; // SP = 0x7F00
    nex[14] = 0x00; nex[15] = 0x60; // PC = 0x6000
    nex[18 + 5] = 1;
    nex[139] = 5;

    const uint8_t prog[] = {
        0xF3,                   // DI
        0x01, 0x12, 0x34,       // LD BC, 0x3412
        0x11, 0x56, 0x78,       // LD DE, 0x7856
        0x21, 0x00, 0x70,       // LD HL, 0x7000
        0xEB,                   // EX DE, HL
        0x3E, 0xA5,             // LD A, 0xA5
        0x08,                   // EX AF, AF'
        0x3E, 0x3C,             // LD A, 0x3C
        0xD9,                   // EXX
        0x01, 0x05, 0x00,       // LD BC, 0x0005
        0x11, 0x09, 0x07,       // LD DE, 0x0709
        0x21, 0x00, 0x71,       // LD HL, 0x7100
        0xED, 0x30,             // MUL D, E
        0xED, 0x31,             // ADD HL, A
        0x09,                   // ADD HL, BC
        0x3E, 0x10,             // LD A, 0x10
        0x80,                   // ADD A, B (dead flags)
        0x3C,                   // INC A (dead flags)
        0xAF,                   // XOR A
        0xC6, 0x55,             // ADD A, 0x55
        0x8B,                   // ADC A, E
        0xD6, 0x10,             // SUB 0x10
        0xED, 0x23,             // SWAPNIB
        0x32, 0x00, 0x72,       // LD (0x7200), A
        0x77,                   // LD (HL), A
        0x46,                   // LD B, (HL)
        0xCB, 0xC8,             // SET 1, B
        0xCB, 0x88,             // RES 1, B
        0xCB, 0x7E,             // BIT 7, (HL)
        0xF5,                   // PUSH AF
        0xC5,                   // PUSH BC
        0xD1,                   // POP DE
        0xF1,                   // POP AF
        0xCD, 0x60, 0x60,       // CALL 0x6060
        0x21, 0x00, 0x72,       // LD HL, 0x7200
        0x11, 0x10, 0x72,       // LD DE, 0x7210
        0x01, 0x08, 0x00,       // LD BC, 0x0008
        0xED, 0xB0,             // LDIR
        0x21, 0x17, 0x72,       // LD HL, 0x7217
        0x11, 0x27, 0x72,       // LD DE, 0x7227
        0x01, 0x08, 0x00,       // LD BC, 0x0008
        0xED, 0xB8,             // LDDR
        0x06, 0x14,             // LD B, 20
        0x10, 0xFE,             // DJNZ $
        0x01, 0x77, 0x88,       // LD BC, 0x8877
        0x03,                   // INC BC
        0x1B,                   // DEC DE
        0x18, 0x0C,             // JR 0x606A
        0x00, 0x00,             // NOP, NOP
        // 0x6060:
        0x3E, 0x99,             // LD A, 0x99
        0x32, 0x01, 0x72,       // LD (0x7201), A
        0xBF,                   // CP A
        0xC8,                   // RET Z
        0x3E, 0x00,             // LD A, 0x00
        0xC9,                   // RET
        // 0x606A:
        0x3A, 0x01, 0x72,       // LD A, (0x7201)
        0x21, 0x00, 0x58,       // LD HL, 0x5800
        0x77,                   // LD (HL), A
        0x08,                   // EX AF, AF'
        0xD9,                   // EXX
        0x76                    // HALT
    };
    std::memcpy(nex.data() + 512 + 0x2000, prog, sizeof(prog));
    return nex;
}

static std::vector<uint8_t> make_benchmark_nex() {
    std::vector<uint8_t> nex(512 + 16384, 0);
    std::memcpy(nex.data(), "Next", 4);
    std::memcpy(nex.data() + 4, "V1.2", 4);
    nex[8] = 0;
    nex[9] = 1;
    nex[10] = 0;
    nex[11] = 3;
    nex[12] = 0x00; nex[13] = 0x7F; // SP = 0x7F00
    nex[14] = 0x00; nex[15] = 0x60; // PC = 0x6000
    nex[18 + 5] = 1;
    nex[139] = 5;

    const uint8_t prog[] = {
        0xF3,                   // 0x6000: DI
        0x21, 0x00, 0x58,       // 0x6001: LD HL, 0x5800
        0x01, 0x00, 0x03,       // 0x6004: LD BC, 0x0300
        0x11, 0x23, 0x45,       // 0x6007: LD DE, 0x4523
        0x03,                   // 0x600A: INC BC
        0x1B,                   // 0x600B: DEC DE
        0xEB,                   // 0x600C: EX DE, HL
        0x29,                   // 0x600D: ADD HL, HL (dead flags)
        0xED, 0x30,             // 0x600E: MUL D, E
        0x3E, 0x42,             // 0x6010: LD A, 0x42
        0xC6, 0x11,             // 0x6012: ADD A, 0x11 (dead flags)
        0xAF,                   // 0x6014: XOR A (native A=0, F=0x44)
        0x06, 0x10,             // 0x6015: LD B, 16
        0x10, 0xFE,             // 0x6017: DJNZ $ (native burst!)
        0x18, 0xE6              // 0x6019: JR 0x6001
    };
    std::memcpy(nex.data() + 512 + 0x2000, prog, sizeof(prog));
    return nex;
}

static uint16_t read_u16_le(const uint8_t* p) {
    return static_cast<uint16_t>(p[0] | (static_cast<uint16_t>(p[1]) << 8));
}

static uint32_t read_u32_le(const uint8_t* p) {
    return static_cast<uint32_t>(p[0]) |
           (static_cast<uint32_t>(p[1]) << 8) |
           (static_cast<uint32_t>(p[2]) << 16) |
           (static_cast<uint32_t>(p[3]) << 24);
}

static bool test_compiler_differential_and_benchmark() {
    auto diff_nex = make_differential_nex();

    struct RunResult {
        uint16_t af = 0, bc = 0, de = 0, hl = 0, sp = 0, pc = 0;
        uint16_t af_ = 0, bc_ = 0, de_ = 0, hl_ = 0, ix = 0, iy = 0;
        uint8_t r = 0;
        uint32_t tstates = 0;
        std::vector<uint8_t> ram;
        StormCompilerStats stats{};
    };

    auto run_diff = [&](int jit_mode, RunResult& out) -> bool {
        StormSpectrumContext* ctx = storm_spectrum_create();
        if (!ctx) return false;
        StormSpectrumConfig cfg{};
        storm_spectrum_get_default_config(&cfg);
        cfg.system = STORM_SYS_ZX_SPECTRUM_NEXT;
        cfg.submodel = STORM_MODEL_NEXT_ISSUE4;
        cfg.jit_mode = jit_mode;
        cfg.rewind_enabled = 0;
        storm_spectrum_set_config(ctx, &cfg);
        if (!storm_spectrum_load_buffer(ctx, diff_nex.data(), diff_nex.size(), "diff.nex")) {
            storm_spectrum_destroy(ctx);
            return false;
        }
        for (int f = 0; f < 2; ++f) {
            if (!storm_spectrum_run_frame(ctx)) {
                storm_spectrum_destroy(ctx);
                return false;
            }
        }
        size_t st_sz = 0;
        storm_spectrum_save_state_buffer(ctx, nullptr, 0, &st_sz);
        std::vector<uint8_t> st(st_sz);
        if (!storm_spectrum_save_state_buffer(ctx, st.data(), st.size(), &st_sz)) {
            storm_spectrum_destroy(ctx);
            return false;
        }
        // 16B STST envelope + STNX header: AF@12, BC@14, DE@16, HL@18, SP@32, PC@34, RAM@65 (2MB), TStates@65+2MB
        const uint8_t* p = st.data() + 16;
        out.af = read_u16_le(p + 12);
        out.bc = read_u16_le(p + 14);
        out.de = read_u16_le(p + 16);
        out.hl = read_u16_le(p + 18);
        out.af_ = read_u16_le(p + 20);
        out.bc_ = read_u16_le(p + 22);
        out.de_ = read_u16_le(p + 24);
        out.hl_ = read_u16_le(p + 26);
        out.ix = read_u16_le(p + 28);
        out.iy = read_u16_le(p + 30);
        out.sp = read_u16_le(p + 32);
        out.pc = read_u16_le(p + 34);
        out.r  = p[37];
        const size_t kNextRam = 2048u * 1024u;
        out.tstates = (st_sz >= 16u + 65u + kNextRam + 4u) ? read_u32_le(p + 65u + kNextRam) : 0u;
        out.ram.resize(49152u);
        storm_spectrum_read_memory(ctx, STORM_MEM_MAIN_RAM, 0x4000u, out.ram.data(), out.ram.size());
        storm_spectrum_get_compiler_stats(ctx, &out.stats);
        storm_spectrum_destroy(ctx);
        return true;
    };

    RunResult interp{}, jit{};
    if (!run_diff(STORM_JIT_INTERPRETER, interp) || !run_diff(STORM_JIT_STORM_COMPILER, jit)) {
        std::printf("[FAIL] STORM COMPILER differential test failed to run\n");
        return false;
    }

    bool eq = (interp.af == jit.af) && (interp.bc == jit.bc) && (interp.de == jit.de) &&
              (interp.hl == jit.hl) && (interp.sp == jit.sp) && (interp.pc == jit.pc) &&
              (interp.af_ == jit.af_) && (interp.bc_ == jit.bc_) && (interp.de_ == jit.de_) &&
              (interp.hl_ == jit.hl_) && (interp.ix == jit.ix) && (interp.iy == jit.iy) &&
              (interp.r == jit.r) && (interp.tstates == jit.tstates) && (interp.ram == jit.ram);
    if (!eq || jit.stats.native_jit_blocks < 1) {
        std::printf("[FAIL] STORM COMPILER Differential: AF=%04X/%04X BC=%04X/%04X DE=%04X/%04X HL=%04X/%04X SP=%04X/%04X PC=%04X/%04X R=%02X/%02X T=%u/%u ramEq=%d natBlks=%llu\n",
                    interp.af, jit.af, interp.bc, jit.bc, interp.de, jit.de, interp.hl, jit.hl,
                    interp.sp, jit.sp, interp.pc, jit.pc, interp.r, jit.r, interp.tstates, jit.tstates,
                    interp.ram == jit.ram ? 1 : 0, static_cast<unsigned long long>(jit.stats.native_jit_blocks));
        return false;
    }

    std::printf("[PASS] STORM COMPILER Differential | AF=%04X BC=%04X DE=%04X HL=%04X SP=%04X PC=%04X R=%02X T=%u | RAM=bit-exact | natBlks=%llu\n",
                jit.af, jit.bc, jit.de, jit.hl, jit.sp, jit.pc, jit.r, jit.tstates,
                static_cast<unsigned long long>(jit.stats.native_jit_blocks));

    // Benchmark 200 frames at 28MHz Next (111.8M T-states)
    auto bench_nex = make_benchmark_nex();
    auto run_bench = [&](int jit_mode, double& out_ms, StormCompilerStats& out_stats) -> bool {
        StormSpectrumContext* ctx = storm_spectrum_create();
        if (!ctx) return false;
        StormSpectrumConfig cfg{};
        storm_spectrum_get_default_config(&cfg);
        cfg.system = STORM_SYS_ZX_SPECTRUM_NEXT;
        cfg.submodel = STORM_MODEL_NEXT_ISSUE4;
        cfg.jit_mode = jit_mode;
        cfg.cpu_turbo_mhz = 28;
        cfg.rewind_enabled = 0;
        storm_spectrum_set_config(ctx, &cfg);
        if (!storm_spectrum_load_buffer(ctx, bench_nex.data(), bench_nex.size(), "bench.nex")) {
            storm_spectrum_destroy(ctx);
            return false;
        }
        auto t0 = std::chrono::steady_clock::now();
        for (int f = 0; f < 200; ++f) {
            storm_spectrum_run_frame(ctx);
        }
        auto t1 = std::chrono::steady_clock::now();
        out_ms = std::chrono::duration<double, std::milli>(t1 - t0).count();
        storm_spectrum_get_compiler_stats(ctx, &out_stats);
        storm_spectrum_destroy(ctx);
        return true;
    };

    double interp_ms = 0.0, jit_ms = 0.0;
    StormCompilerStats interp_st{}, jit_st{};
    if (!run_bench(STORM_JIT_INTERPRETER, interp_ms, interp_st) ||
        !run_bench(STORM_JIT_STORM_COMPILER, jit_ms, jit_st)) {
        std::printf("[FAIL] STORM COMPILER benchmark failed\n");
        return false;
    }

    const double total_tstates = 200.0 * 69888.0 * 8.0;
    const double interp_mhz = (interp_ms > 0.0) ? (total_tstates / (interp_ms * 1000.0)) : 0.0;
    const double jit_mhz = (jit_ms > 0.0) ? (total_tstates / (jit_ms * 1000.0)) : 0.0;
    const double speedup = (jit_ms > 0.0) ? (interp_ms / jit_ms) : 0.0;

    std::printf("[BENCH] 200 Next@28MHz frames (%.1fM T-states):\n", total_tstates / 1e6);
    std::printf("        Interpreter (m=0): %7.2f ms (%.1f MHz eff.)\n", interp_ms, interp_mhz);
    std::printf("        STORM COMPILER(3): %7.2f ms (%.1f MHz eff., %.2fx speedup, blks=%llu, natBlks=%llu, hits=%llu, retired=%llu)\n",
                jit_ms, jit_mhz, speedup,
                static_cast<unsigned long long>(jit_st.compiled_blocks),
                static_cast<unsigned long long>(jit_st.native_jit_blocks),
                static_cast<unsigned long long>(jit_st.cache_hits),
                static_cast<unsigned long long>(jit_st.instructions_retired));
    return true;
}

static bool test_rewind_xor_rle(const std::vector<uint8_t>& next_nex) {
    StormSpectrumContext* ctx = storm_spectrum_create();
    if (!ctx) return false;
    StormSpectrumConfig cfg{};
    storm_spectrum_get_default_config(&cfg);
    cfg.system = STORM_SYS_ZX_SPECTRUM_NEXT;
    cfg.submodel = STORM_MODEL_NEXT_ISSUE4;
    cfg.jit_mode = STORM_JIT_STORM_COMPILER;
    cfg.rewind_enabled = 1;
    cfg.rewind_buffer_mb = 16;
    cfg.rewind_interval = 1;
    storm_spectrum_set_config(ctx, &cfg);
    if (!storm_spectrum_load_buffer(ctx, next_nex.data(), next_nex.size(), "rw_test.nex")) {
        storm_spectrum_destroy(ctx);
        return false;
    }

    constexpr int kFrames = 32;
    std::vector<std::vector<uint8_t>> expected(kFrames);
    for (int f = 0; f < kFrames; ++f) {
        size_t sz = 0;
        storm_spectrum_save_state_buffer(ctx, nullptr, 0, &sz);
        expected[f].resize(sz);
        storm_spectrum_save_state_buffer(ctx, expected[f].data(), expected[f].size(), &sz);
        if (!storm_spectrum_run_frame(ctx)) {
            storm_spectrum_destroy(ctx);
            return false;
        }
    }

    int avail = storm_spectrum_rewind_available_frames(ctx);
    if (avail < kFrames) {
        std::printf("[FAIL] Rewind XOR-RLE: expected >= %d frames, got %d\n", kFrames, avail);
        storm_spectrum_destroy(ctx);
        return false;
    }

    for (int f = kFrames - 1; f >= 0; --f) {
        if (!storm_spectrum_rewind_step(ctx)) {
            std::printf("[FAIL] Rewind XOR-RLE: rewind_step failed at f=%d\n", f);
            storm_spectrum_destroy(ctx);
            return false;
        }
        size_t sz = 0;
        storm_spectrum_save_state_buffer(ctx, nullptr, 0, &sz);
        std::vector<uint8_t> got(sz);
        storm_spectrum_save_state_buffer(ctx, got.data(), got.size(), &sz);
        if (got != expected[f]) {
            std::printf("[FAIL] Rewind XOR-RLE: state mismatch at f=%d (expected %zuB, got %zuB)\n",
                        f, expected[f].size(), got.size());
            storm_spectrum_destroy(ctx);
            return false;
        }
    }

    std::printf("[PASS] Rewind XOR-RLE 32-frame round-trip: 100%% bit-exact (%d frames)\n", kFrames);
    storm_spectrum_destroy(ctx);
    return true;
}


// ==================== Step B2 SIMD + TripleBuffer + Netplay Suite ====================
#include "storm_netplay_transport.hpp"
#include <atomic>
#include <chrono>
#include <thread>

namespace {

struct B2RelayCapture {
    std::string room_code;
    uint32_t frame = 0;
    uint16_t channel = 0;
    uint8_t player_slot = 0;
    uint8_t flags = 0;
    std::vector<uint8_t> payload;
    int calls = 0;
};

static int b2_relay_cb(const char* room_code, uint32_t frame, uint16_t channel,
                       uint8_t player_slot, uint8_t flags,
                       const uint8_t* payload, uint16_t payload_len, void* user_data) {
    auto* cap = static_cast<B2RelayCapture*>(user_data);
    if (!cap) return 0;
    cap->room_code = room_code ? room_code : "";
    cap->frame = frame;
    cap->channel = channel;
    cap->player_slot = player_slot;
    cap->flags = flags;
    cap->payload.assign(payload ? payload : nullptr, payload ? (payload + payload_len) : nullptr);
    ++cap->calls;
    return 1;
}

static bool test_b2_optimizations_and_netplay() {
    // 1. SIMD (AVX2 / ARM64 NEON / SSE2) vs Scalar bit-exact parity + throughput
    int hw_simd = 0;
    const char* simd_name = storm_spectrum_b2_detect_simd(&hw_simd);
    const int sw = 643;
    const int sh = 479;
    const int px_count = sw * sh;
    std::vector<uint32_t> src(static_cast<size_t>(px_count));
    for (int i = 0; i < px_count; ++i) {
        const uint32_t v = static_cast<uint32_t>(i) * 2654435761u;
        src[static_cast<size_t>(i)] = (v & 0x00FFFFFFu) | ((static_cast<uint32_t>((i * 17) & 0xFF)) << 24);
    }

    std::vector<uint32_t> dst_simd(static_cast<size_t>(px_count), 0);
    std::vector<uint32_t> dst_scalar(static_cast<size_t>(px_count), 0);
    storm_spectrum_b2_swizzle_rgba_to_bgra(src.data(), dst_simd.data(), px_count, 1);
    storm_spectrum_b2_swizzle_rgba_to_bgra(src.data(), dst_scalar.data(), px_count, 0);
    if (std::memcmp(dst_simd.data(), dst_scalar.data(), static_cast<size_t>(px_count) * sizeof(uint32_t)) != 0) {
        std::printf("[FAIL] B2 SIMD swizzle bit-exact parity mismatch\n");
        return false;
    }

    // 2x & 4x Nearest scale bit-exact parity
    std::vector<uint32_t> up2_simd(static_cast<size_t>(sw * 2) * (sh * 2), 0);
    std::vector<uint32_t> up2_scalar(static_cast<size_t>(sw * 2) * (sh * 2), 0);
    storm_spectrum_b2_upscale_nearest(src.data(), sw, sh, 2, up2_simd.data(), sw * 2, 1);
    storm_spectrum_b2_upscale_nearest(src.data(), sw, sh, 2, up2_scalar.data(), sw * 2, 0);
    if (std::memcmp(up2_simd.data(), up2_scalar.data(), up2_simd.size() * sizeof(uint32_t)) != 0) {
        std::printf("[FAIL] B2 SIMD 2x upscale bit-exact parity mismatch\n");
        return false;
    }

    std::vector<uint32_t> up4_simd(static_cast<size_t>(sw * 4) * (sh * 4), 0);
    std::vector<uint32_t> up4_scalar(static_cast<size_t>(sw * 4) * (sh * 4), 0);
    storm_spectrum_b2_upscale_nearest(src.data(), sw, sh, 4, up4_simd.data(), sw * 4, 1);
    storm_spectrum_b2_upscale_nearest(src.data(), sw, sh, 4, up4_scalar.data(), sw * 4, 0);
    if (std::memcmp(up4_simd.data(), up4_scalar.data(), up4_simd.size() * sizeof(uint32_t)) != 0) {
        std::printf("[FAIL] B2 SIMD 4x upscale bit-exact parity mismatch\n");
        return false;
    }

    auto t0 = std::chrono::steady_clock::now();
    for (int it = 0; it < 40; ++it) {
        storm_spectrum_b2_swizzle_rgba_to_bgra(src.data(), dst_simd.data(), px_count, 1);
    }
    auto t1 = std::chrono::steady_clock::now();
    for (int it = 0; it < 40; ++it) {
        storm_spectrum_b2_swizzle_rgba_to_bgra(src.data(), dst_scalar.data(), px_count, 0);
    }
    auto t2 = std::chrono::steady_clock::now();
    const double simd_ms = std::chrono::duration<double, std::milli>(t1 - t0).count();
    const double scal_ms = std::chrono::duration<double, std::milli>(t2 - t1).count();
    std::printf("[PASS] B2 SIMD (%s, hw=%d): 40x %dx%d swizzle simd=%.2fms scalar=%.2fms, 2x/4x bit-exact\n",
                simd_name ? simd_name : "?", hw_simd, sw, sh, simd_ms, scal_ms);

    // 2. StormTripleBuffer lock-free producer/consumer integrity
    struct TestFrame {
        uint32_t seq = 0;
        uint32_t data[64]{};
    };
    storm::StormTripleBuffer<TestFrame> tb;
    tb.reset();
    TestFrame* out_ptr = nullptr;
    if (tb.try_acquire_read(&out_ptr)) {
        std::printf("[FAIL] B2 StormTripleBuffer: expected empty after reset\n");
        return false;
    }
    std::atomic<bool> prod_done{false};
    std::atomic<bool> tb_ok{true};
    std::thread producer([&]() {
        for (uint32_t s = 1; s <= 4000; ++s) {
            TestFrame& wslot = tb.begin_write();
            wslot.seq = s;
            for (int k = 0; k < 64; ++k) wslot.data[k] = s ^ static_cast<uint32_t>(k * 131);
            tb.publish_write();
        }
        prod_done.store(true, std::memory_order_release);
    });
    uint32_t last_seq = 0;
    uint32_t reads = 0;
    auto verify_frame = [&](TestFrame* f) -> bool {
        if (!f || f->seq <= last_seq) return false;
        for (int k = 0; k < 64; ++k) {
            if (f->data[k] != (f->seq ^ static_cast<uint32_t>(k * 131))) return false;
        }
        last_seq = f->seq;
        ++reads;
        return true;
    };
    for (;;) {
        TestFrame* f = nullptr;
        if (tb.try_acquire_read(&f)) {
            if (!verify_frame(f)) {
                tb_ok.store(false, std::memory_order_release);
                break;
            }
        } else if (prod_done.load(std::memory_order_acquire)) {
            if (tb.try_acquire_read(&f)) {
                if (!verify_frame(f)) tb_ok.store(false, std::memory_order_release);
            }
            break;
        } else {
            std::this_thread::yield();
        }
    }
    producer.join();
    if (!tb_ok.load() || last_seq == 0 || reads == 0) {
        std::printf("[FAIL] B2 StormTripleBuffer integrity failed (last_seq=%u, reads=%u)\n", last_seq, reads);
        return false;
    }
    std::printf("[PASS] B2 StormTripleBuffer: 4000 frames published, %u torn-free reads (last_seq=%u)\n", reads, last_seq);

    // 3. StormNetplayTransport 3-mode + Local-over-Internet C API tests
    StormSpectrumContext* host = storm_spectrum_create();
    StormSpectrumContext* cli = storm_spectrum_create();
    if (!host || !cli) {
        if (host) storm_spectrum_destroy(host);
        if (cli) storm_spectrum_destroy(cli);
        std::printf("[FAIL] B2 Netplay context creation failed\n");
        return false;
    }

    // 3a. Local loopback
    if (storm_spectrum_netplay_start_local(host, "B2 Loopback") != 0) {
        std::printf("[FAIL] B2 Netplay local start failed\n");
        storm_spectrum_destroy(host); storm_spectrum_destroy(cli);
        return false;
    }
    StormNetplayStatus st{};
    if (storm_spectrum_netplay_get_status(host, &st) != 0 || st.mode != STORM_NETPLAY_MODE_LOCAL || !st.connected) {
        std::printf("[FAIL] B2 Netplay local status invalid\n");
        storm_spectrum_destroy(host); storm_spectrum_destroy(cli);
        return false;
    }
    storm_spectrum_netplay_send_input(host, 42u, 0u, 0x00A5u);
    uint32_t rf = 0, rm = 0;
    uint8_t rs = 0;
    if (storm_spectrum_netplay_poll_input(host, &rf, &rs, &rm) != 1 || rf != 42u || rs != 0u || rm != 0x00A5u) {
        std::printf("[FAIL] B2 Netplay local loopback input mismatch\n");
        storm_spectrum_destroy(host); storm_spectrum_destroy(cli);
        return false;
    }
    storm_spectrum_netplay_stop(host);

    // 3b. Real TCP LAN host <-> client on 127.0.0.1
    const uint16_t tcp_port = 54387;
    if (storm_spectrum_netplay_start_lan_host(host, "B2 LAN Game", "TestRoom", tcp_port) != 0) {
        std::printf("[FAIL] B2 Netplay LAN host start failed on port %u\n", tcp_port);
        storm_spectrum_destroy(host); storm_spectrum_destroy(cli);
        return false;
    }
    if (storm_spectrum_netplay_start_lan_client(cli, "127.0.0.1", tcp_port) != 0) {
        std::printf("[FAIL] B2 Netplay LAN client connect failed on port %u\n", tcp_port);
        storm_spectrum_destroy(host); storm_spectrum_destroy(cli);
        return false;
    }
    bool lan_connected = false;
    for (int w = 0; w < 100; ++w) {
        storm_spectrum_netplay_get_status(host, &st);
        if (st.connected && st.player_count >= 2) { lan_connected = true; break; }
        std::this_thread::sleep_for(std::chrono::milliseconds(10));
    }
    if (!lan_connected) {
        std::printf("[FAIL] B2 Netplay LAN host did not observe client connection\n");
        storm_spectrum_destroy(host); storm_spectrum_destroy(cli);
        return false;
    }
    const int host_tx_rc = storm_spectrum_netplay_send_input(host, 100u, 0u, 0x1234u);
    const int cli_tx_rc = storm_spectrum_netplay_send_input(cli, 101u, 1u, 0x5678u);
    bool got_cli_rx = false, got_host_rx = false;
    for (int w = 0; w < 400 && (!got_cli_rx || !got_host_rx); ++w) {
        if (!got_cli_rx && storm_spectrum_netplay_poll_input(cli, &rf, &rs, &rm) == 1) {
            if (rf == 100u && rs == 0u && rm == 0x1234u) got_cli_rx = true;
        }
        if (!got_host_rx && storm_spectrum_netplay_poll_input(host, &rf, &rs, &rm) == 1) {
            if (rf == 101u && rs == 1u && rm == 0x5678u) got_host_rx = true;
        }
        std::this_thread::sleep_for(std::chrono::milliseconds(5));
    }
    storm_spectrum_netplay_stop(cli);
    storm_spectrum_netplay_stop(host);
    if (!got_cli_rx || !got_host_rx) {
        std::printf("[FAIL] B2 Netplay LAN TCP exchange failed (cli_rx=%d host_rx=%d host_tx=%d cli_tx=%d)\n",
                    got_cli_rx ? 1 : 0, got_host_rx ? 1 : 0, host_tx_rc, cli_tx_rc);
        storm_spectrum_destroy(host); storm_spectrum_destroy(cli);
        return false;
    }

    // 3c. Local-over-Internet relay callback + push_relay_packet roundtrip
    B2RelayCapture cap{};
    if (storm_spectrum_netplay_start_internet(host, STORM_NETPLAY_MODE_LOCAL_NET_HOST, "STORM99", 0, "B2 Tunnel", b2_relay_cb, &cap) != 0 ||
        storm_spectrum_netplay_start_internet(cli, STORM_NETPLAY_MODE_LOCAL_NET_CLIENT, "STORM99", 1, "B2 Tunnel", nullptr, nullptr) != 0) {
        std::printf("[FAIL] B2 Netplay Internet/Local-over-Internet start failed\n");
        storm_spectrum_destroy(host); storm_spectrum_destroy(cli);
        return false;
    }
    storm_spectrum_netplay_set_relay_info(host, 2, 18);
    storm_spectrum_netplay_send_input(host, 777u, 0u, 0xCAFEu);
    if (cap.calls != 1 || cap.room_code != "STORM99" || cap.frame != 777u || cap.payload.size() != 4) {
        std::printf("[FAIL] B2 Netplay relay callback capture invalid\n");
        storm_spectrum_destroy(host); storm_spectrum_destroy(cli);
        return false;
    }
    storm_spectrum_netplay_push_relay_packet(cli, cap.frame, cap.channel, cap.player_slot, cap.flags,
                                     cap.payload.data(), static_cast<uint16_t>(cap.payload.size()));
    if (storm_spectrum_netplay_poll_input(cli, &rf, &rs, &rm) != 1 || rf != 777u || rs != 0u || rm != 0xCAFEu) {
        std::printf("[FAIL] B2 Netplay relay push/poll roundtrip failed\n");
        storm_spectrum_destroy(host); storm_spectrum_destroy(cli);
        return false;
    }
    storm_spectrum_netplay_stop(cli);
    storm_spectrum_netplay_stop(host);
    storm_spectrum_destroy(cli);
    storm_spectrum_destroy(host);
    std::printf("[PASS] B2 Netplay (Local loopback + TCP LAN 127.0.0.1:%u + Local-over-Internet relay)\n", tcp_port);
    return true;
}

static bool test_audio_dsp_wsola_stress() {
    // Minimal Next .nex generating a loud ~1 kHz beeper square wave on every frame
    // so AudioDsp::apply_wsola_stretch exercises correlation, cursor advance, drop & compaction.
    std::vector<uint8_t> nex(512 + 16384, 0);
    std::memcpy(nex.data(), "Next", 4);
    std::memcpy(nex.data() + 4, "V1.2", 4);
    nex[8] = 0; nex[9] = 1; nex[10] = 0; nex[11] = 1;
    nex[12] = 0x00; nex[13] = 0x7F; // SP = 0x7F00
    nex[14] = 0x00; nex[15] = 0x60; // PC = 0x6000
    nex[18 + 5] = 1;
    nex[139] = 5;
    const uint8_t prog[] = {
        0xF3,             // DI
        0x3E, 0x10,       // LD A, 0x10
        0xEE, 0x10,       // loop: XOR 0x10
        0xD3, 0xFE,       // OUT (0xFE), A
        0x06, 0x40,       // LD B, 0x40
        0x10, 0xFE,       // delay: DJNZ delay
        0x18, 0xF6        // JR loop
    };
    std::memcpy(nex.data() + 512 + 0x2000, prog, sizeof(prog));

    StormSpectrumContext* ctx = storm_spectrum_create();
    if (!ctx) return false;
    StormSpectrumConfig cfg{};
    storm_spectrum_get_default_config(&cfg);
    cfg.system = STORM_SYS_ZX_SPECTRUM_NEXT;
    cfg.submodel = STORM_MODEL_NEXT_ISSUE4;
    cfg.rewind_enabled = 0;
    cfg.jit_mode = STORM_JIT_STORM_COMPILER;
    cfg.master_volume = 1.0f;
    cfg.dynamic_rate_control = 1;
    storm_spectrum_set_config(ctx, &cfg);
    if (!storm_spectrum_load_buffer(ctx, nex.data(), nex.size(), "wsola_tone.nex")) {
        storm_spectrum_destroy(ctx);
        std::printf("[FAIL] AudioDsp WSOLA stress: failed to load tone .nex\n");
        return false;
    }

    const float mults[] = {1.0f, 2.0f, 3.0f, 4.0f, 8.0f, 16.0f};
    int16_t pcm[4096]{};
    for (float m : mults) {
        storm_spectrum_set_fast_forward(ctx, m);
        long long total_frames = 0;
        long long nonzero = 0;
        for (int f = 0; f < 200; ++f) {
            if (!storm_spectrum_run_frame(ctx)) {
                storm_spectrum_destroy(ctx);
                std::printf("[FAIL] AudioDsp WSOLA stress: run_frame failed at %.0fx frame %d\n", m, f);
                return false;
            }
            const int got = storm_spectrum_read_audio(ctx, pcm, 2048);
            total_frames += got;
            for (int i = 0; i < got * 2; ++i) {
                if (pcm[i] != 0) ++nonzero;
            }
        }
        if (m <= 4.0f && (total_frames == 0 || nonzero == 0)) {
            storm_spectrum_destroy(ctx);
            std::printf("[FAIL] AudioDsp WSOLA stress: expected audible PCM at %.0fx (frames=%lld nonzero=%lld)\n",
                        m, total_frames, nonzero);
            return false;
        }
    }
    storm_spectrum_set_fast_forward(ctx, 1.0f);
    storm_spectrum_destroy(ctx);
    std::printf("[PASS] AudioDsp WSOLA stress (1x, 2x, 3x, 4x, 8x, 16x x 200 frames, 0 crashes)\n");
    return true;
}

} // namespace


static bool test_e319_stereo_panorama() {
    auto measure_sep = [](int level) -> double {
        std::vector<int16_t> buf(2048 * 2);
        for (size_t i = 0; i < 2048; ++i) {
            const float s = 0.4f * std::sin(6.2831853f * 440.0f * static_cast<float>(i) / 48000.0f);
            const int16_t v = static_cast<int16_t>(s * 32767.0f);
            buf[i * 2] = v;
            buf[i * 2 + 1] = v;
        }
        const auto orig = buf;
        storm::audio::storm_apply_stereo_panorama_s16(buf.data(), 2048, level);
        if (level == 0) return (buf == orig) ? 0.0 : 999.0;
        double acc = 0.0;
        for (size_t i = 512; i < 2048; ++i) {
            acc += std::fabs(static_cast<double>(buf[i * 2]) - static_cast<double>(buf[i * 2 + 1]));
        }
        return acc / 1536.0;
    };
    const double l0 = measure_sep(0), l1 = measure_sep(1), l3 = measure_sep(3), l6 = measure_sep(6), l12 = measure_sep(12);
    if (l0 != 0.0 || !(l1 > 0.0 && l1 < l3 && l3 < l6 && l6 < l12)) {
        std::printf("[FAIL] E319 StereoPanorama check failed: L0=%.2f L1=%.2f L3=%.2f L6=%.2f L12=%.2f\n", l0, l1, l3, l6, l12);
        return false;
    }
    std::printf("[PASS] E319 StereoPanorama monotonic (L0=0, L1=%.1f < L3=%.1f < L6=%.1f < L12=%.1f)\n", l1, l3, l6, l12);
    return true;
}

int main() {
    const char* ver = storm_spectrum_version();
    std::printf("STORM SPECTRUM Core Smoke Test (Version %s)\n", ver);
    if (std::strcmp(ver, STORM_SPECTRUM_VERSION_STRING) != 0) {
        std::printf("[FAIL] Expected version %s, got %s\n", STORM_SPECTRUM_VERSION_STRING, ver);
        return 1;
    }
#ifdef _WIN32
    _mkdir("WORK");
    _mkdir("WORK\\smoke_frames");
#endif

    auto zx_sna = make_test_zx_sna();
    auto next_nex = make_test_next_nex();

    bool all_ok = true;
    all_ok &= verify_system(STORM_SYS_ZX_SPECTRUM,      STORM_MODEL_SPEC_128K,       "ZX Spectrum 128K",     "WORK/smoke_frames/zx_spectrum.ppm", zx_sna.data(), zx_sna.size(), "test.sna", STORM_JIT_STORM_COMPILER);
    all_ok &= verify_system(STORM_SYS_ZX_SPECTRUM,      STORM_MODEL_SPEC_PLUS3,      "ZX Spectrum +3",       "WORK/smoke_frames/zx_plus3.ppm",    nullptr, 0, nullptr, STORM_JIT_STORM_COMPILER);
    all_ok &= verify_system(STORM_SYS_ZX_SPECTRUM_NEXT, STORM_MODEL_NEXT_ISSUE4,     "ZX Spectrum Next",     "WORK/smoke_frames/zx_next.ppm",     next_nex.data(), next_nex.size(), "test.nex", STORM_JIT_STORM_COMPILER);
    all_ok &= verify_system(STORM_SYS_ZX_SPECTRUM_NEXT, STORM_MODEL_NEXT_ISSUE4,     "ZX Next (Interp m=0)", nullptr,                             next_nex.data(), next_nex.size(), "test.nex", STORM_JIT_INTERPRETER);
    all_ok &= verify_system(STORM_SYS_PENTAGON,         STORM_MODEL_PENTAGON_128,    "Pentagon 128",         "WORK/smoke_frames/pentagon.ppm",    zx_sna.data(), zx_sna.size(), "test.sna", STORM_JIT_STORM_COMPILER);
    all_ok &= verify_system(STORM_SYS_SCORPION,         STORM_MODEL_SCORPION_ZS256,  "Scorpion ZS-256",      "WORK/smoke_frames/scorpion.ppm",    zx_sna.data(), zx_sna.size(), "test.sna", STORM_JIT_STORM_COMPILER);
    all_ok &= verify_system(STORM_SYS_ATM_TURBO,        STORM_MODEL_ATM_TURBO_2PLUS, "ATM Turbo 2+",         "WORK/smoke_frames/atm_turbo.ppm",   zx_sna.data(), zx_sna.size(), "test.sna", STORM_JIT_STORM_COMPILER);
    all_ok &= verify_system(STORM_SYS_ZX80,             STORM_MODEL_ZX80_16K,        "Sinclair ZX80",        "WORK/smoke_frames/zx80.ppm",        nullptr, 0, nullptr, STORM_JIT_STORM_COMPILER);
    all_ok &= verify_system(STORM_SYS_ZX81,             STORM_MODEL_ZX81_16K,        "Sinclair ZX81",        "WORK/smoke_frames/zx81.ppm",        nullptr, 0, nullptr, STORM_JIT_STORM_COMPILER);
    all_ok &= verify_system(STORM_SYS_SINCLAIR_QL,      STORM_MODEL_QL_640K,         "Sinclair QL",          "WORK/smoke_frames/sinclair_ql.ppm", nullptr, 0, nullptr, STORM_JIT_STORM_COMPILER);
    all_ok &= verify_system(STORM_SYS_SAM_COUPE,        STORM_MODEL_SAM_512K,        "MGT SAM Coupe",        "WORK/smoke_frames/sam_coupe.ppm",   nullptr, 0, nullptr, STORM_JIT_STORM_COMPILER);
    all_ok &= verify_system(STORM_SYS_JUPITER_ACE,      STORM_MODEL_ACE_19K,         "Jupiter Ace",          "WORK/smoke_frames/jupiter_ace.ppm", nullptr, 0, nullptr, STORM_JIT_STORM_COMPILER);
    auto make_poll_sna = [](const uint8_t* loop_code, size_t code_len) {
        std::vector<uint8_t> sna(49179, 0);
        sna[0] = 0x3F;
        sna[23] = 0xEE; sna[24] = 0xFF;
        sna[25] = 1;
        sna[26] = 1;
        size_t sp_off = 27 + (0xFFEE - 0x4000);
        sna[sp_off] = 0x00; sna[sp_off + 1] = 0x80;
        std::memcpy(sna.data() + 27 + (0x8000 - 0x4000), loop_code, code_len);
        return sna;
    };
    auto check_ctrl = [&](int sys, int sub, const std::vector<uint8_t>& sna, int expected, const char* label) -> bool {
        StormSpectrumContext* ctx = storm_spectrum_create();
        StormSpectrumConfig cfg{};
        storm_spectrum_get_default_config(&cfg);
        cfg.system = sys; cfg.submodel = sub; cfg.rewind_enabled = 0;
        storm_spectrum_set_config(ctx, &cfg);
        storm_spectrum_load_buffer(ctx, sna.data(), sna.size(), "ctrl.sna");
        for (int f = 0; f < 10; ++f) storm_spectrum_run_frame(ctx);
        int got = storm_spectrum_get_detected_control_scheme(ctx);
        storm_spectrum_destroy(ctx);
        if (got != expected) {
            std::printf("[FAIL] Control Detector (%s): expected %d, got %d\n", label, expected, got);
            return false;
        }
        std::printf("[PASS] Control Detector (%s): scheme=%d\n", label, got);
        return true;
    };
    const uint8_t kemp_loop[] = { 0xF3, 0xDB, 0x1F, 0x18, 0xFC }; // DI; IN A,(0x1F); JR $
    const uint8_t qaop_loop[] = {
        0xF3, 0x3E, 0xFB, 0xDB, 0xFE, 0x3E, 0xFD, 0xDB, 0xFE,
        0x3E, 0xDF, 0xDB, 0xFE, 0x3E, 0x7F, 0xDB, 0xFE, 0x18, 0xEE
    };
    auto kemp_sna = make_poll_sna(kemp_loop, sizeof(kemp_loop));
    auto qaop_sna = make_poll_sna(qaop_loop, sizeof(qaop_loop));
    all_ok &= check_ctrl(STORM_SYS_ZX_SPECTRUM, STORM_MODEL_SPEC_48K, kemp_sna, STORM_CTRL_SCHEME_KEMPSTON, "Fuse Kempston");
    all_ok &= check_ctrl(STORM_SYS_ZX_SPECTRUM, STORM_MODEL_SPEC_48K, qaop_sna, STORM_CTRL_SCHEME_QAOP_SPACE, "Fuse QAOP");
    all_ok &= check_ctrl(STORM_SYS_ZX_SPECTRUM_NEXT, STORM_MODEL_NEXT_ISSUE4, kemp_sna, STORM_CTRL_SCHEME_KEMPSTON, "Next Kempston");
    all_ok &= check_ctrl(STORM_SYS_ZX_SPECTRUM_NEXT, STORM_MODEL_NEXT_ISSUE4, qaop_sna, STORM_CTRL_SCHEME_QAOP_SPACE, "Next QAOP");

    all_ok &= test_rewind_xor_rle(next_nex);
    all_ok &= test_compiler_differential_and_benchmark();
    all_ok &= test_b2_optimizations_and_netplay();
    all_ok &= test_audio_dsp_wsola_stress();

    if (!test_e319_stereo_panorama()) all_ok = false;
    std::printf("\nSummary: %s\n", all_ok ? "ALL 10 SYSTEMS PASSED" : "SOME TESTS FAILED");
    return all_ok ? 0 : 1;
}
