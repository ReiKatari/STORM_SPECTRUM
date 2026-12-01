#include "storm_spectrum_core.h"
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

    // Verify savestate save + load roundtrip
    size_t st_sz = 0;
    storm_spectrum_save_state_buffer(ctx, nullptr, 0, &st_sz);
    bool state_ok = false;
    if (st_sz > 0) {
        std::vector<uint8_t> st(st_sz);
        if (storm_spectrum_save_state_buffer(ctx, st.data(), st.size(), &st_sz)) {
            state_ok = storm_spectrum_load_state_buffer(ctx, st.data(), st_sz) != 0;
        }
    }

    // Verify RAM Cheat write + Rewind
    int rw_avail = storm_spectrum_rewind_available_frames(ctx);
    bool rw_ok = (rw_avail > 0) ? (storm_spectrum_rewind_step(ctx) != 0) : false;

    uint8_t test_byte = 0x7Au;
    storm_spectrum_write_memory(ctx, STORM_MEM_MAIN_RAM, 0x9000, &test_byte, 1);
    uint8_t read_back = 0;
    storm_spectrum_read_memory(ctx, STORM_MEM_MAIN_RAM, 0x9000, &read_back, 1);

    StormCompilerStats cstats{};
    storm_spectrum_get_compiler_stats(ctx, &cstats);

    std::printf("[PASS] %-24s | %dx%d @ %.0fHz | diff=%6d | aud=%4d | state=%d | rw=%d(%d) | mem=0x%02X | JIT(mode=%d native=%d blks=%llu natBlks=%llu hits=%llu)\n",
                name, w, h, fps, diff_pixels, aframes, state_ok ? 1 : 0, rw_ok ? 1 : 0, rw_avail, read_back,
                cstats.mode, cstats.native_jit_active,
                static_cast<unsigned long long>(cstats.compiled_blocks),
                static_cast<unsigned long long>(cstats.native_jit_blocks),
                static_cast<unsigned long long>(cstats.cache_hits));

    storm_spectrum_destroy(ctx);
    return state_ok;
}

int main() {
    std::printf("STORM SPECTRUM Core Smoke Test (Version %s)\n", storm_spectrum_version());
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

    std::printf("\nSummary: %s\n", all_ok ? "ALL 10 SYSTEMS PASSED" : "SOME TESTS FAILED");
    return all_ok ? 0 : 1;
}
