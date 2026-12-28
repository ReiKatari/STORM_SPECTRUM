#include "storm_spectrum_core.h"
#include "storm_internal.hpp"
#include "engines/storm_engine_interface.hpp"
#include "roms/storm_embedded_roms.h"

extern "C" {
#include "rc_hash.h"
#include "rc_consoles.h"
#include <unzip.h>
}

#include <algorithm>
#include <cctype>
#include <cmath>
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <deque>
#include <filesystem>
#include <fstream>
#include <mutex>
#include <string>
#include <thread>
#include <vector>

#ifdef _WIN32
#ifndef WIN32_LEAN_AND_MEAN
#define WIN32_LEAN_AND_MEAN
#endif
#include <windows.h>
#endif

namespace {

static FILE* storm_fopen_utf8(const char* path, const char* mode) {
    if (!path || !path[0] || !mode) return nullptr;
#ifdef _WIN32
    int wlen = MultiByteToWideChar(CP_UTF8, 0, path, -1, nullptr, 0);
    int mlen = MultiByteToWideChar(CP_UTF8, 0, mode, -1, nullptr, 0);
    if (wlen > 0 && mlen > 0) {
        std::wstring wpath(static_cast<size_t>(wlen), L'\0');
        std::wstring wmode(static_cast<size_t>(mlen), L'\0');
        MultiByteToWideChar(CP_UTF8, 0, path, -1, &wpath[0], wlen);
        MultiByteToWideChar(CP_UTF8, 0, mode, -1, &wmode[0], mlen);
        FILE* f = _wfopen(wpath.c_str(), wmode.c_str());
        if (f) return f;
    }
#endif
    return std::fopen(path, mode);
}

static std::string to_lower_str(const char* s) {
    if (!s) return {};
    std::string out(s);
    for (char& c : out) c = static_cast<char>(std::tolower(static_cast<unsigned char>(c)));
    return out;
}

static std::string get_ext_no_dot(const std::string& path) {
    auto slash = path.find_last_of("/\\");
    auto dot = path.rfind('.');
    if (dot == std::string::npos || (slash != std::string::npos && dot < slash)) return {};
    std::string e = path.substr(dot + 1);
    for (char& c : e) c = static_cast<char>(std::tolower(static_cast<unsigned char>(c)));
    return e;
}

static bool is_supported_media_ext(const std::string& ext) {
    static const char* const kExts[] = {
        "tap", "tzx", "pzx", "z80", "sna", "szx", "rzx", "nex", "snx", "trd", "scl", "fdi", "udi", "dsk", "dck",
        "o", "80", "p", "81", "p81", "t81", "mdv", "win", "img", "flp", "bas", "mgt", "sad", "sbt", "ace", "rom", "bin"
    };
    for (const char* k : kExts) {
        if (ext == k) return true;
    }
    return false;
}

static bool read_file_or_zip(const char* path, std::vector<uint8_t>& out, std::string& out_name) {
    if (!path || !path[0]) return false;
    std::string low = to_lower_str(path);
    std::string ext = get_ext_no_dot(low);

    if (ext == "zip") {
        unzFile zf = unzOpen(path);
        if (!zf) return false;
        bool found = false;
        for (int rc = unzGoToFirstFile(zf); rc == UNZ_OK; rc = unzGoToNextFile(zf)) {
            unz_file_info info{};
            char name[512]{};
            unzGetCurrentFileInfo(zf, &info, name, sizeof(name) - 1, nullptr, 0, nullptr, 0);
            std::string inner_ext = get_ext_no_dot(name);
            if (is_supported_media_ext(inner_ext) && info.uncompressed_size > 0 && info.uncompressed_size < 64u * 1024u * 1024u) {
                if (unzOpenCurrentFile(zf) == UNZ_OK) {
                    out.resize(static_cast<size_t>(info.uncompressed_size));
                    int rd = unzReadCurrentFile(zf, out.data(), static_cast<unsigned>(out.size()));
                    unzCloseCurrentFile(zf);
                    if (rd > 0) {
                        out.resize(static_cast<size_t>(rd));
                        out_name = name;
                        found = true;
                        break;
                    }
                }
            }
        }
        unzClose(zf);
        return found;
    }

    FILE* f = storm_fopen_utf8(path, "rb");
    if (!f) return false;
    std::fseek(f, 0, SEEK_END);
    long sz = std::ftell(f);
    if (sz <= 0) {
        std::fclose(f);
        return false;
    }
    std::fseek(f, 0, SEEK_SET);
    out.resize(static_cast<size_t>(sz));
    size_t got = std::fread(out.data(), 1, out.size(), f);
    std::fclose(f);
    out.resize(got);
    out_name = path;
    return got > 0;
}

static int detect_system_from_media(const std::string& ext, const uint8_t* data, size_t size, int configured_sys) {
    if (ext == "nex" || ext == "snx") return STORM_SYS_ZX_SPECTRUM_NEXT;
    if (ext == "o" || ext == "80") return STORM_SYS_ZX80;
    if (ext == "p" || ext == "81" || ext == "p81" || ext == "t81") return STORM_SYS_ZX81;
    if (ext == "ace") return STORM_SYS_JUPITER_ACE;
    if (ext == "mdv" || ext == "win" || ext == "img" || ext == "flp" || ext == "bas") return STORM_SYS_SINCLAIR_QL;
    if (ext == "mgt" || ext == "sad" || ext == "sbt") return STORM_SYS_SAM_COUPE;
    if (ext == "dsk" && configured_sys == STORM_SYS_SAM_COUPE) return STORM_SYS_SAM_COUPE;
    if (ext == "trd" || ext == "scl") {
        if (configured_sys == STORM_SYS_ZX_SPECTRUM || configured_sys == STORM_SYS_PENTAGON ||
            configured_sys == STORM_SYS_SCORPION || configured_sys == STORM_SYS_ATM_TURBO) {
            return configured_sys;
        }
        return STORM_SYS_ZX_SPECTRUM;
    }
    if (data && size >= 8 && (std::memcmp(data, "Next", 4) == 0 || std::memcmp(data, "NEXT", 4) == 0)) return STORM_SYS_ZX_SPECTRUM_NEXT;
    if (data && size >= 4 && std::memcmp(data, "EO81", 4) == 0) return STORM_SYS_ZX81;
    if (configured_sys >= 0 && configured_sys < STORM_SYS_COUNT) return configured_sys;
    return STORM_SYS_ZX_SPECTRUM;
}

static uint32_t resolve_ra_console(int sys) {
    switch (sys) {
        case STORM_SYS_ZX81:
        case STORM_SYS_ZX80: return RC_CONSOLE_ZX81;
        default: return RC_CONSOLE_ZX_SPECTRUM;
    }
}

struct CheatEntry {
    uint16_t addr = 0;
    uint8_t  val = 0;
    bool     enabled = true;
};

static bool parse_poke_code(const char* str, uint16_t& out_addr, uint8_t& out_val) {
    if (!str) return false;
    unsigned a = 0, v = 0;
    // Accept "ADDR,VAL", "ADDR:VAL", "POKE ADDR,VAL", or hex "AAAA:VV"
    const char* p = str;
    while (*p && !std::isdigit(static_cast<unsigned char>(*p)) && *p != '$') ++p;
    if (*p == '$') {
        if (std::sscanf(p + 1, "%x%*[:, ]%x", &a, &v) == 2 && a <= 0xFFFFu && v <= 0xFFu) {
            out_addr = static_cast<uint16_t>(a);
            out_val = static_cast<uint8_t>(v);
            return true;
        }
    } else if (std::sscanf(p, "%u%*[:, ]%u", &a, &v) == 2 && a <= 0xFFFFu && v <= 0xFFu) {
        out_addr = static_cast<uint16_t>(a);
        out_val = static_cast<uint8_t>(v);
        return true;
    }
    return false;
}

struct StormStateHeader {
    char     magic[4];
    uint32_t version;
    uint32_t payload_size;
    uint32_t payload_crc32;
};

static constexpr uint32_t kStormStateVersion = 1u;

static void build_state_envelope(const std::vector<uint8_t>& raw, std::vector<uint8_t>& out_env) {
    StormStateHeader hdr{};
    std::memcpy(hdr.magic, "STST", 4);
    hdr.version = kStormStateVersion;
    hdr.payload_size = static_cast<uint32_t>(raw.size());
    hdr.payload_crc32 = storm::calc_crc32(raw.data(), raw.size());
    out_env.resize(sizeof(StormStateHeader) + raw.size());
    std::memcpy(out_env.data(), &hdr, sizeof(StormStateHeader));
    if (!raw.empty()) {
        std::memcpy(out_env.data() + sizeof(StormStateHeader), raw.data(), raw.size());
    }
}

static bool unwrap_state_envelope(const uint8_t* src, size_t size, const uint8_t*& out_payload, size_t& out_size) {
    if (!src || size == 0) return false;
    if (size >= sizeof(StormStateHeader) && std::memcmp(src, "STST", 4) == 0) {
        StormStateHeader hdr{};
        std::memcpy(&hdr, src, sizeof(StormStateHeader));
        if (hdr.version != kStormStateVersion) return false;
        if (static_cast<size_t>(hdr.payload_size) != size - sizeof(StormStateHeader)) return false;
        const uint8_t* payload = src + sizeof(StormStateHeader);
        if (storm::calc_crc32(payload, hdr.payload_size) != hdr.payload_crc32) return false;
        out_payload = payload;
        out_size = hdr.payload_size;
        return true;
    }
    // Accept legacy/raw savestates without STST header smoothly
    out_payload = src;
    out_size = size;
    return true;
}

} // namespace

struct InputCmd {
    enum Type : uint8_t { Key = 1, Joy = 2, ReleaseAll = 3, Mouse = 4 };
    Type type = Key;
    int a = 0;
    int b = 0;
    uint32_t mask = 0;
};

struct LockFreeInputQueue {
    static constexpr uint32_t kCap = 256u;
    static constexpr uint32_t kMask = kCap - 1u;
    InputCmd slots[kCap]{};
    std::atomic<uint32_t> write_idx{0};
    std::atomic<uint32_t> read_idx{0};
    std::atomic<uint32_t> spin_prod{0};

    void push(const InputCmd& cmd) {
        // Brief spinlock only among producers (never touches ctx->mutex -> zero blocking against run_frame)
        while (spin_prod.exchange(1u, std::memory_order_acquire) != 0u) {}
        uint32_t w = write_idx.load(std::memory_order_relaxed);
        uint32_t r = read_idx.load(std::memory_order_acquire);
        if ((w - r) < kCap - 1u) {
            slots[w & kMask] = cmd;
            write_idx.store(w + 1u, std::memory_order_release);
        }
        spin_prod.store(0u, std::memory_order_release);
    }

    bool pop(InputCmd& out) {
        uint32_t r = read_idx.load(std::memory_order_relaxed);
        uint32_t w = write_idx.load(std::memory_order_acquire);
        if (r == w) return false;
        out = slots[r & kMask];
        read_idx.store(r + 1u, std::memory_order_release);
        return true;
    }

    void clear() {
        while (spin_prod.exchange(1u, std::memory_order_acquire) != 0u) {}
        uint32_t w = write_idx.load(std::memory_order_relaxed);
        read_idx.store(w, std::memory_order_release);
        spin_prod.store(0u, std::memory_order_release);
    }
};

struct TypingStep {
    int vkey = STORM_VKEY_NONE;
    int mod_vkey = STORM_VKEY_NONE; // Optional CAPS_SHIFT or SYMBOL_SHIFT modifier
};

struct StormSpectrumContext {
    mutable std::recursive_mutex mutex;
    mutable std::mutex frame_front_mutex;
    StormSpectrumConfig cfg{};
    std::unique_ptr<storm::ISpectrumEngine> engine;
    int active_system = STORM_SYS_ZX_SPECTRUM;
    int active_submodel = STORM_MODEL_SPEC_128K;

    std::vector<uint8_t> loaded_media;
    std::string loaded_filename;
    std::string loaded_ext;
    StormSpectrumMediaInfo media_info{};
    char ra_hash[33]{};

    std::vector<uint32_t> raw_frame_rgba;
    std::vector<uint32_t> front_frame_rgba;
    int raw_w = 320;
    int raw_h = 240;
    int front_w = 320;
    int front_h = 240;
    float fps = 50.0f;

    storm::VideoPostProcessor video_pp;
    storm::AudioDsp audio_dsp;
    storm::RewindRingBuffer rewind;
    storm::MemSearchSession mem_search;
    storm::StormRaState* ra_state = nullptr;

    std::vector<CheatEntry> cheats;
    std::vector<uint8_t> scratch_state;
    std::vector<uint8_t> run_ahead_state;
    std::vector<int16_t> silent_audio_scratch;
    std::vector<uint8_t> scratch_envelope;
    std::vector<int16_t> raw_audio_scratch;
    std::vector<uint32_t> upscaled_rgba;
    int upscale_scale = 1;
    int upscale_mode = STORM_UPSCALE_NONE;
    int opt_profile = STORM_OPT_BALANCED;
    float fast_forward = 1.0f;
    float rewind_accum = 0.0f;
    bool hardcore_mode = false;
    bool rom_loaded = false;

    LockFreeInputQueue input_queue{};
    std::deque<TypingStep> typing_queue;
    int typing_phase = 0;
    bool key_phys_down[256]{};
    int key_hold_frames[256]{};
    storm::StormNetplayTransport netplay{};
    uint32_t netplay_frame = 0;
    uint32_t netplay_local_mask = 0;
    uint32_t netplay_p2_local_mask = 0;
    uint32_t netplay_remote_mask = 0;
    storm::StormTripleBuffer<std::vector<uint32_t>> b2_triple_buf{};
};

namespace storm {

const uint32_t* rgb565_to_rgba32_lut() {
    static const struct LutInit {
        uint32_t table[65536];
        LutInit() {
            for (uint32_t p = 0; p < 65536u; ++p) {
                uint32_t r = ((p >> 11) & 0x1Fu) * 255u / 31u;
                uint32_t g = ((p >> 5) & 0x3Fu) * 255u / 63u;
                uint32_t b = (p & 0x1Fu) * 255u / 31u;
                table[p] = r | (g << 8) | (b << 16) | 0xFF000000u;
            }
        }
    } s_lut;
    return s_lut.table;
}

void storm_blit_rgb565_to_rgba32(const uint16_t* src, int src_stride_px,
                                 uint32_t* dst, int dst_stride_px,
                                 int width, int height) {
    if (!src || !dst || width <= 0 || height <= 0) return;
    const uint32_t* lut = rgb565_to_rgba32_lut();
    for (int y = 0; y < height; ++y) {
        const uint16_t* srow = src + static_cast<size_t>(y) * static_cast<size_t>(src_stride_px);
        uint32_t* drow = dst + static_cast<size_t>(y) * static_cast<size_t>(dst_stride_px);
        int x = 0;
        for (; x + 4 <= width; x += 4) {
            drow[x]     = lut[srow[x]];
            drow[x + 1] = lut[srow[x + 1]];
            drow[x + 2] = lut[srow[x + 2]];
            drow[x + 3] = lut[srow[x + 3]];
        }
        for (; x < width; ++x) {
            drow[x] = lut[srow[x]];
        }
    }
}

StormRaState* ra_state_from_ctx(const StormSpectrumContext* ctx) {
    return ctx ? ctx->ra_state : nullptr;
}

std::recursive_mutex& core_mutex_from_ctx(const StormSpectrumContext* ctx) {
    static std::recursive_mutex dummy;
    return ctx ? ctx->mutex : dummy;
}

bool is_hardcore_from_ctx(const StormSpectrumContext* ctx) {
    return ctx ? ctx->hardcore_mode : false;
}

uint32_t ra_peek_core_memory(const StormSpectrumContext* ctx, uint32_t address, uint8_t* buffer, uint32_t num_bytes) {
    if (!ctx || !ctx->engine || !buffer || num_bytes == 0) return 0;
    return static_cast<uint32_t>(ctx->engine->read_memory(STORM_MEM_MAIN_RAM, address, buffer, num_bytes));
}

void ra_tick_frame(StormSpectrumContext* ctx) {
    if (ctx && ctx->ra_state) {
        ra_do_frame(ctx->ra_state, ctx);
    }
}

static std::string g_loaded_media_path;

void storm_set_loaded_media_path(const std::string& path) {
    g_loaded_media_path = path;
}

std::string storm_resolve_writable_temp_dir(const char* bios_dir) {
    auto is_dir_writable = [](const std::filesystem::path& dir) -> bool {
        if (dir.empty()) return false;
        std::error_code ec;
        std::filesystem::create_directories(dir, ec);
        if (!std::filesystem::exists(dir, ec)) return false;
        auto probe = dir / ".storm_write_test.tmp";
        std::ofstream ofs(probe, std::ios::binary | std::ios::trunc);
        if (!ofs) return false;
        ofs.close();
        std::filesystem::remove(probe, ec);
        return true;
    };

    std::error_code ec;
    auto sys_tmp = std::filesystem::temp_directory_path(ec);
    if (!ec && is_dir_writable(sys_tmp)) {
        auto sub = sys_tmp / "storm_spectrum_tmp";
        if (is_dir_writable(sub)) return sub.string();
        return sys_tmp.string();
    }
    if (!g_loaded_media_path.empty()) {
        std::filesystem::path p = std::filesystem::path(g_loaded_media_path).parent_path();
        if (is_dir_writable(p)) return p.string();
    }
    if (bios_dir && bios_dir[0]) {
        std::filesystem::path p(bios_dir);
        if (is_dir_writable(p)) return p.string();
    }
    std::filesystem::path fb("/data/local/tmp");
    if (is_dir_writable(fb)) return fb.string();
    return ".";
}

static bool is_atm_submodel(int submodel) {
    return submodel == STORM_MODEL_ATM_TURBO_1 ||
           submodel == STORM_MODEL_ATM_TURBO_2 ||
           submodel == STORM_MODEL_ATM_TURBO_2PLUS;
}

static std::unique_ptr<ISpectrumEngine> create_engine_for_system(int sys, int submodel) {
    if (sys == STORM_SYS_ZX_SPECTRUM && is_atm_submodel(submodel)) {
        return create_next_atm_engine();
    }
    switch (sys) {
        case STORM_SYS_ZX_SPECTRUM_NEXT:
        case STORM_SYS_ATM_TURBO:
            return create_next_atm_engine();
        case STORM_SYS_ZX80:
        case STORM_SYS_ZX81:
        case STORM_SYS_JUPITER_ACE:
            return create_eo_engine();
        case STORM_SYS_SINCLAIR_QL:
            return create_sqlux_engine();
        case STORM_SYS_SAM_COUPE:
            return create_simcoupe_engine();
        case STORM_SYS_ZX_SPECTRUM:
        case STORM_SYS_PENTAGON:
        case STORM_SYS_SCORPION:
        default:
            return create_fuse_engine();
    }
}

static bool ensure_engine(StormSpectrumContext* ctx, int sys, int submodel) {
    if (!ctx) return false;
    storm_set_bios_dir(ctx->cfg.bios_dir);

    auto effective_sys = [&](int s, int sub) {
        if (s == STORM_SYS_ZX_SPECTRUM && is_atm_submodel(sub)) return static_cast<int>(STORM_SYS_ATM_TURBO);
        return s;
    };
    int eff_sys = effective_sys(sys, submodel);
    int cur_eff_sys = effective_sys(ctx->active_system, ctx->active_submodel);

    if (!ctx->engine || cur_eff_sys != eff_sys || ctx->active_system != sys || ctx->active_submodel != submodel) {
        if (ctx->engine) ctx->engine->shutdown();
        ctx->engine = create_engine_for_system(sys, submodel);
        if (!ctx->engine || !ctx->engine->init(eff_sys, submodel, ctx->cfg)) {
            ctx->engine.reset();
            ctx->active_system = -1;
            ctx->active_submodel = -1;
            return false;
        }
        ctx->active_system = sys;
        ctx->active_submodel = submodel;
        ctx->media_info.system = sys;
        ctx->media_info.submodel = submodel;
        std::snprintf(ctx->media_info.engine_name, sizeof(ctx->media_info.engine_name), "%s", ctx->engine->engine_name());
    }
    return true;
}

} // namespace storm

extern "C" {

STORM_SPECTRUM_API const char* storm_spectrum_version(void) {
    return STORM_SPECTRUM_VERSION_STRING;
}

STORM_SPECTRUM_API void storm_spectrum_get_default_config(StormSpectrumConfig* out_cfg) {
    if (!out_cfg) return;
    std::memset(out_cfg, 0, sizeof(*out_cfg));
    out_cfg->system = STORM_SYS_ZX_SPECTRUM;
    out_cfg->submodel = STORM_MODEL_SPEC_128K;
    out_cfg->jit_mode = STORM_JIT_AUTO;
    out_cfg->cpu_turbo_mhz = 0;
    out_cfg->joystick_type = STORM_JOY_TYPE_KEMPSTON;
    out_cfg->border_mode = 1;
    out_cfg->palette_mode = STORM_PALETTE_RGB_ACCURATE;
    out_cfg->video_filter = STORM_VIDEO_FILTER_NEAREST;
    out_cfg->ay_enabled = 1;
    out_cfg->ay_stereo_mode = STORM_AY_STEREO_ABC;
    out_cfg->turbosound_enabled = 1;
    out_cfg->covox_enabled = 1;
    out_cfg->audio_highpass_mode = STORM_AUDIO_HIGHPASS_REMOVE_DC;
    out_cfg->audio_interp_mode = STORM_AUDIO_INTERP_HERMITE;
    out_cfg->beeper_volume = 1.0f;
    out_cfg->ay_volume = 1.0f;
    out_cfg->master_volume = 1.0f;
    out_cfg->dynamic_rate_control = 1;
    out_cfg->drc_max_skew = 0.015f;
    out_cfg->tape_fast_load = 1;
    out_cfg->tape_auto_play = 1;
    out_cfg->run_ahead_frames = 0;
    out_cfg->rewind_enabled = 1;
    out_cfg->rewind_buffer_mb = 16;
    out_cfg->rewind_interval = 10;
}

STORM_SPECTRUM_API StormSpectrumContext* storm_spectrum_create(void) {
    auto* ctx = new StormSpectrumContext();
    storm_spectrum_get_default_config(&ctx->cfg);
    ctx->active_system = -1;
    ctx->active_submodel = -1;
    ctx->ra_state = storm::ra_create();
    ctx->rewind.configure(true, 16, 10);
    ctx->raw_frame_rgba.reserve(640u * 576u);
    ctx->raw_audio_scratch.reserve(4096u);
    ctx->scratch_state.reserve(256u * 1024u);
    ctx->scratch_envelope.reserve(256u * 1024u);
    ctx->upscaled_rgba.reserve(640u * 576u * 4u);
    ctx->audio_dsp.ensure_capacity(32768u);
    return ctx;
}

STORM_SPECTRUM_API void storm_spectrum_destroy(StormSpectrumContext* ctx) {
    if (!ctx) return;
    ctx->netplay.stop();
    {
        std::lock_guard<std::recursive_mutex> lock(ctx->mutex);
        if (ctx->engine) {
            ctx->engine->shutdown();
            ctx->engine.reset();
        }
        if (ctx->ra_state) {
            storm::ra_destroy(ctx->ra_state);
            ctx->ra_state = nullptr;
        }
    }
    delete ctx;
}

STORM_SPECTRUM_API void storm_spectrum_reset(StormSpectrumContext* ctx, int hard_reset) {
    if (!ctx) return;
    std::lock_guard<std::recursive_mutex> lock(ctx->mutex);
    if (ctx->engine) ctx->engine->reset(hard_reset != 0);
    ctx->rewind.reset();
    ctx->audio_dsp.reset();
    ctx->video_pp.reset();
    if (ctx->ra_state) storm_spectrum_ra_reset(ctx);
}

STORM_SPECTRUM_API int storm_spectrum_get_config(const StormSpectrumContext* ctx, StormSpectrumConfig* out_cfg) {
    if (!ctx || !out_cfg) return 0;
    std::lock_guard<std::recursive_mutex> lock(ctx->mutex);
    *out_cfg = ctx->cfg;
    return 1;
}

STORM_SPECTRUM_API int storm_spectrum_set_config(StormSpectrumContext* ctx, const StormSpectrumConfig* cfg) {
    if (!ctx || !cfg) return 0;
    std::lock_guard<std::recursive_mutex> lock(ctx->mutex);
    bool sys_changed = (cfg->system != ctx->active_system || cfg->submodel != ctx->active_submodel);
    ctx->cfg = *cfg;
    ctx->audio_dsp.set_muted(ctx->cfg.master_volume <= 0.001f);
    storm_set_bios_dir(ctx->cfg.bios_dir);
    ctx->rewind.configure(cfg->rewind_enabled != 0, cfg->rewind_buffer_mb, cfg->rewind_interval);
    if (sys_changed) {
        if (!storm::ensure_engine(ctx, cfg->system, cfg->submodel)) return 0;
        if (ctx->rom_loaded && !ctx->loaded_media.empty()) {
            ctx->engine->load_media(ctx->loaded_media.data(), ctx->loaded_media.size(), ctx->loaded_filename, ctx->loaded_ext);
        }
    } else if (ctx->engine) {
        ctx->engine->apply_config(ctx->cfg);
    }
    return 1;
}

STORM_SPECTRUM_API int storm_spectrum_select_system(StormSpectrumContext* ctx, int system, int submodel) {
    if (!ctx || system < 0 || system >= STORM_SYS_COUNT) return 0;
    std::lock_guard<std::recursive_mutex> lock(ctx->mutex);
    ctx->cfg.system = system;
    ctx->cfg.submodel = submodel;
    ctx->rom_loaded = false;
    ctx->loaded_media.clear();
    ctx->rewind.reset();
    ctx->audio_dsp.reset();
    return storm::ensure_engine(ctx, system, submodel) ? 1 : 0;
}

STORM_SPECTRUM_API int storm_spectrum_load_file(StormSpectrumContext* ctx, const char* path) {
    if (!ctx || !path) return 0;
    storm::storm_set_loaded_media_path(path);
    std::vector<uint8_t> buf;
    std::string inner_name;
    if (!read_file_or_zip(path, buf, inner_name)) return 0;
    return storm_spectrum_load_buffer(ctx, buf.data(), buf.size(), inner_name.c_str());
}

STORM_SPECTRUM_API int storm_spectrum_load_buffer(StormSpectrumContext* ctx, const void* data, size_t size, const char* virtual_name) {
    if (!ctx || !data || size == 0) return 0;
    std::lock_guard<std::recursive_mutex> lock(ctx->mutex);

    const uint8_t* bytes = static_cast<const uint8_t*>(data);
    std::string fname = virtual_name ? virtual_name : "game.tap";
    std::string ext = get_ext_no_dot(fname);
    int target_sys = detect_system_from_media(ext, bytes, size, ctx->cfg.system);
    int target_sub = ctx->cfg.submodel;
    if ((ext == "trd" || ext == "scl") &&
        target_sys == STORM_SYS_ZX_SPECTRUM &&
        !(target_sub == STORM_MODEL_PENTAGON_128 || target_sub == STORM_MODEL_PENTAGON_512 ||
          target_sub == STORM_MODEL_PENTAGON_1024 || target_sub == STORM_MODEL_SCORPION_ZS256 ||
          target_sub == STORM_MODEL_SCORPION_TURBO || storm::is_atm_submodel(target_sub))) {
        target_sub = STORM_MODEL_PENTAGON_128;
    }

    ctx->cfg.system = target_sys;
    ctx->cfg.submodel = target_sub;
    if (!storm::ensure_engine(ctx, target_sys, target_sub)) return 0;

    ctx->loaded_media.assign(bytes, bytes + size);
    ctx->loaded_filename = fname;
    ctx->loaded_ext = ext;
    ctx->rom_loaded = ctx->engine->load_media(ctx->loaded_media.data(), ctx->loaded_media.size(), fname, ext);
    if (!ctx->rom_loaded) return 0;

    ctx->rewind.reset();
    ctx->audio_dsp.reset();
    ctx->cheats.clear();
    std::memset(ctx->ra_hash, 0, sizeof(ctx->ra_hash));
    rc_hash_generate_from_buffer(ctx->ra_hash, resolve_ra_console(target_sys), bytes, size);

    std::memset(&ctx->media_info, 0, sizeof(ctx->media_info));
    ctx->media_info.system = target_sys;
    ctx->media_info.submodel = target_sub;
    std::snprintf(ctx->media_info.title, sizeof(ctx->media_info.title), "%s", fname.c_str());
    std::snprintf(ctx->media_info.format, sizeof(ctx->media_info.format), "%s", ext.c_str());
    std::snprintf(ctx->media_info.engine_name, sizeof(ctx->media_info.engine_name), "%s", ctx->engine->engine_name());
    ctx->media_info.crc32 = storm::calc_crc32(bytes, size);
    std::snprintf(ctx->media_info.md5, sizeof(ctx->media_info.md5), "%s", ctx->ra_hash);
    ctx->media_info.media_size = static_cast<uint32_t>(size);
    return 1;
}

STORM_SPECTRUM_API void storm_spectrum_unload(StormSpectrumContext* ctx) {
    if (!ctx) return;
    std::lock_guard<std::recursive_mutex> lock(ctx->mutex);
    ctx->rom_loaded = false;
    ctx->loaded_media.clear();
    ctx->rewind.reset();
    if (ctx->engine) ctx->engine->reset(true);
}

STORM_SPECTRUM_API int storm_spectrum_inspect_file(const char* path, StormSpectrumMediaInfo* out_info) {
    if (!path || !out_info) return 0;
    std::vector<uint8_t> buf;
    std::string inner;
    if (!read_file_or_zip(path, buf, inner)) return 0;
    return storm_spectrum_inspect_buffer(buf.data(), buf.size(), inner.c_str(), out_info);
}

STORM_SPECTRUM_API int storm_spectrum_inspect_buffer(const void* data, size_t size, const char* virtual_name, StormSpectrumMediaInfo* out_info) {
    if (!data || size == 0 || !out_info) return 0;
    const uint8_t* bytes = static_cast<const uint8_t*>(data);
    std::string fname = virtual_name ? virtual_name : "game.tap";
    std::string ext = get_ext_no_dot(fname);
    int sys = detect_system_from_media(ext, bytes, size, STORM_SYS_ZX_SPECTRUM);
    std::memset(out_info, 0, sizeof(*out_info));
    out_info->system = sys;
    std::snprintf(out_info->title, sizeof(out_info->title), "%s", fname.c_str());
    std::snprintf(out_info->format, sizeof(out_info->format), "%s", ext.c_str());
    std::snprintf(out_info->engine_name, sizeof(out_info->engine_name), "%s", "STORM CORE");
    out_info->crc32 = storm::calc_crc32(bytes, size);
    out_info->media_size = static_cast<uint32_t>(size);
    rc_hash_generate_from_buffer(out_info->md5, resolve_ra_console(sys), bytes, size);
    return 1;
}

STORM_SPECTRUM_API int storm_spectrum_get_media_info(const StormSpectrumContext* ctx, StormSpectrumMediaInfo* out_info) {
    if (!ctx || !out_info) return 0;
    std::lock_guard<std::recursive_mutex> lock(ctx->mutex);
    *out_info = ctx->media_info;
    return 1;
}

STORM_SPECTRUM_API int storm_spectrum_insert_disk(StormSpectrumContext* ctx, int drive, const char* path) {
    if (!ctx || !ctx->engine || !path) return 0;
    std::lock_guard<std::recursive_mutex> lock(ctx->mutex);
    std::vector<uint8_t> buf;
    std::string inner;
    if (!read_file_or_zip(path, buf, inner)) return 0;
    return ctx->engine->insert_disk(drive, buf.data(), buf.size(), inner) ? 1 : 0;
}

STORM_SPECTRUM_API void storm_spectrum_eject_disk(StormSpectrumContext* ctx, int drive) {
    if (!ctx || !ctx->engine) return;
    std::lock_guard<std::recursive_mutex> lock(ctx->mutex);
    ctx->engine->eject_disk(drive);
}

STORM_SPECTRUM_API int storm_spectrum_tape_play(StormSpectrumContext* ctx) {
    if (!ctx || !ctx->engine) return 0;
    std::lock_guard<std::recursive_mutex> lock(ctx->mutex);
    return ctx->engine->tape_play() ? 1 : 0;
}

STORM_SPECTRUM_API int storm_spectrum_tape_stop(StormSpectrumContext* ctx) {
    if (!ctx || !ctx->engine) return 0;
    std::lock_guard<std::recursive_mutex> lock(ctx->mutex);
    return ctx->engine->tape_stop() ? 1 : 0;
}

STORM_SPECTRUM_API int storm_spectrum_tape_rewind(StormSpectrumContext* ctx) {
    if (!ctx || !ctx->engine) return 0;
    std::lock_guard<std::recursive_mutex> lock(ctx->mutex);
    return ctx->engine->tape_rewind() ? 1 : 0;
}

STORM_SPECTRUM_API int storm_spectrum_tape_select_block(StormSpectrumContext* ctx, int block_index) {
    if (!ctx || !ctx->engine) return 0;
    std::lock_guard<std::recursive_mutex> lock(ctx->mutex);
    return ctx->engine->tape_select_block(block_index) ? 1 : 0;
}

STORM_SPECTRUM_API int storm_spectrum_tape_get_status(const StormSpectrumContext* ctx, StormTapeStatus* out_status) {
    if (!ctx || !ctx->engine || !out_status) return 0;
    std::lock_guard<std::recursive_mutex> lock(ctx->mutex);
    ctx->engine->tape_get_status(*out_status);
    return 1;
}

static void apply_input_cmd_locked(StormSpectrumContext* ctx, const InputCmd& cmd) {
    if (!ctx || !ctx->engine) return;
    switch (cmd.type) {
        case InputCmd::Joy:
            if (cmd.a == 0) ctx->netplay_local_mask = cmd.mask;
            else if (cmd.a == 1) ctx->netplay_p2_local_mask = cmd.mask;
            ctx->engine->set_joystick(cmd.a, cmd.mask, ctx->cfg.joystick_type);
            break;
        case InputCmd::Key: {
            int vkey = cmd.a;
            int pressed = cmd.b;
            if (vkey >= 0 && vkey < 256) {
                if (pressed != 0) {
                    ctx->key_phys_down[vkey] = true;
                    ctx->key_hold_frames[vkey] = 4;
                    ctx->engine->set_key(vkey, true);
                } else {
                    ctx->key_phys_down[vkey] = false;
                    if (ctx->key_hold_frames[vkey] <= 0) {
                        ctx->engine->set_key(vkey, false);
                    }
                }
            } else {
                ctx->engine->set_key(vkey, pressed != 0);
            }
            break;
        }
        case InputCmd::ReleaseAll:
            std::memset(ctx->key_phys_down, 0, sizeof(ctx->key_phys_down));
            std::memset(ctx->key_hold_frames, 0, sizeof(ctx->key_hold_frames));
            ctx->engine->release_all_keys();
            break;
        case InputCmd::Mouse:
            ctx->engine->set_mouse_delta(cmd.a, cmd.b, cmd.mask);
            break;
    }
}

static void drain_input_queue_locked(StormSpectrumContext* ctx) {
    InputCmd cmd{};
    while (ctx->input_queue.pop(cmd)) {
        apply_input_cmd_locked(ctx, cmd);
    }
}

STORM_SPECTRUM_API void storm_spectrum_set_joystick(StormSpectrumContext* ctx, int port, uint32_t mask) {
    if (!ctx) return;
    // Lock-free enqueue (SPEC-008): never blocks UI thread or races run_frame()
    InputCmd cmd{};
    cmd.type = InputCmd::Joy;
    cmd.a = port;
    cmd.mask = mask;
    ctx->input_queue.push(cmd);
}

STORM_SPECTRUM_API void storm_spectrum_set_player_keys(StormSpectrumContext* ctx, int player, uint32_t mask) {
    if (!ctx) return;
    storm_spectrum_set_joystick(ctx, player, mask);
}

STORM_SPECTRUM_API void storm_spectrum_set_key(StormSpectrumContext* ctx, int vkey, int pressed) {
    if (!ctx) return;
    // Lock-free enqueue (SPEC-008): safe from any thread without ctx->mutex contention
    InputCmd cmd{};
    cmd.type = InputCmd::Key;
    cmd.a = vkey;
    cmd.b = pressed ? 1 : 0;
    ctx->input_queue.push(cmd);
}

STORM_SPECTRUM_API void storm_spectrum_set_mouse(StormSpectrumContext* ctx, int dx, int dy, uint32_t buttons) {
    if (!ctx) return;
    InputCmd cmd{};
    cmd.type = InputCmd::Mouse;
    cmd.a = dx;
    cmd.b = dy;
    cmd.mask = buttons;
    ctx->input_queue.push(cmd);
}

STORM_SPECTRUM_API void storm_spectrum_release_all_keys(StormSpectrumContext* ctx) {
    if (!ctx) return;
    InputCmd cmd{};
    cmd.type = InputCmd::ReleaseAll;
    ctx->input_queue.push(cmd);
}

STORM_SPECTRUM_API void storm_spectrum_type_text(StormSpectrumContext* ctx, const char* ascii_text) {
    if (!ctx || !ascii_text) return;
    std::lock_guard<std::recursive_mutex> lock(ctx->mutex);
    const bool is_zx_matrix = (ctx->active_system == STORM_SYS_ZX_SPECTRUM ||
                               ctx->active_system == STORM_SYS_ZX_SPECTRUM_NEXT ||
                               ctx->active_system == STORM_SYS_PENTAGON ||
                               ctx->active_system == STORM_SYS_SCORPION ||
                               ctx->active_system == STORM_SYS_ATM_TURBO);
    for (const char* p = ascii_text; *p; ++p) {
        char c = *p;
        TypingStep step{};
        if (c >= '0' && c <= '9') { step.vkey = STORM_VKEY_0 + (c - '0'); }
        else if (c >= 'A' && c <= 'Z') {
            step.vkey = STORM_VKEY_A + (c - 'A');
            if (ctx->active_system == STORM_SYS_JUPITER_ACE || ctx->active_system == STORM_SYS_SINCLAIR_QL) {
                step.mod_vkey = STORM_VKEY_CAPS_SHIFT;
            }
        } else if (c >= 'a' && c <= 'z') {
            step.vkey = STORM_VKEY_A + (c - 'a');
        } else if (c == ' ') { step.vkey = STORM_VKEY_SPACE; }
        else if (c == '\n' || c == '\r') { step.vkey = STORM_VKEY_ENTER; }
        else if (is_zx_matrix) {
            // Exact ZX Spectrum SYMBOL SHIFT + base key pairs (SPEC-046)
            switch (c) {
                case '"':  step = { STORM_VKEY_P, STORM_VKEY_SYMBOL_SHIFT }; break;
                case '\'': step = { STORM_VKEY_7, STORM_VKEY_SYMBOL_SHIFT }; break;
                case ':':  step = { STORM_VKEY_Z, STORM_VKEY_SYMBOL_SHIFT }; break;
                case ';':  step = { STORM_VKEY_O, STORM_VKEY_SYMBOL_SHIFT }; break;
                case '+':  step = { STORM_VKEY_K, STORM_VKEY_SYMBOL_SHIFT }; break;
                case '-':  step = { STORM_VKEY_J, STORM_VKEY_SYMBOL_SHIFT }; break;
                case '=':  step = { STORM_VKEY_L, STORM_VKEY_SYMBOL_SHIFT }; break;
                case '(':  step = { STORM_VKEY_8, STORM_VKEY_SYMBOL_SHIFT }; break;
                case ')':  step = { STORM_VKEY_9, STORM_VKEY_SYMBOL_SHIFT }; break;
                case ',':  step = { STORM_VKEY_N, STORM_VKEY_SYMBOL_SHIFT }; break;
                case '.':  step = { STORM_VKEY_M, STORM_VKEY_SYMBOL_SHIFT }; break;
                case '/':  step = { STORM_VKEY_V, STORM_VKEY_SYMBOL_SHIFT }; break;
                case '*':  step = { STORM_VKEY_B, STORM_VKEY_SYMBOL_SHIFT }; break;
                case '_':  step = { STORM_VKEY_0, STORM_VKEY_SYMBOL_SHIFT }; break;
                case '[':  step = { STORM_VKEY_LBRACKET, STORM_VKEY_NONE }; break;
                case ']':  step = { STORM_VKEY_RBRACKET, STORM_VKEY_NONE }; break;
                case '\\': step = { STORM_VKEY_BACKSLASH, STORM_VKEY_NONE }; break;
                default: break;
            }
        } else {
            if (c == ',') step.vkey = STORM_VKEY_COMMA;
            else if (c == '.') step.vkey = STORM_VKEY_PERIOD;
            else if (c == '/') step.vkey = STORM_VKEY_SLASH;
            else if (c == ';' || c == ':') step.vkey = STORM_VKEY_SEMICOLON;
            else if (c == '"' || c == '\'') step.vkey = STORM_VKEY_QUOTE;
            else if (c == '-' || c == '_') step.vkey = STORM_VKEY_MINUS;
            else if (c == '=' || c == '+') step.vkey = STORM_VKEY_EQUAL;
            else if (c == '[' || c == '(') step.vkey = STORM_VKEY_LBRACKET;
            else if (c == ']' || c == ')') step.vkey = STORM_VKEY_RBRACKET;
            else if (c == '\\') step.vkey = STORM_VKEY_BACKSLASH;
        }
        if (step.vkey != STORM_VKEY_NONE) ctx->typing_queue.push_back(step);
    }
}

STORM_SPECTRUM_API int storm_spectrum_run_frame(StormSpectrumContext* ctx) {
    if (!ctx || !ctx->engine) return 0;
    std::lock_guard<std::recursive_mutex> lock(ctx->mutex);
    ctx->audio_dsp.set_rewind_active(false);
    drain_input_queue_locked(ctx);

    {
        const storm::StormMpStatus nst = ctx->netplay.get_status();
        if (nst.active && nst.mode != storm::STORM_MP_NONE && nst.mode != storm::STORM_MP_LOCAL) {
            const uint8_t local_slot = (nst.player_slot == 1) ? 1u : 0u;
            const uint8_t remote_slot = static_cast<uint8_t>(1u - local_slot);
            ctx->netplay.send_input_state(ctx->netplay_frame++, local_slot, ctx->netplay_local_mask);
            uint32_t rf = 0;
            uint8_t rslot = 0;
            uint32_t rmask = 0;
            while (ctx->netplay.poll_remote_input(rf, rslot, rmask)) {
                if (rslot != local_slot) {
                    ctx->netplay_remote_mask = rmask;
                }
            }
            ctx->engine->set_joystick(local_slot, ctx->netplay_local_mask, ctx->cfg.joystick_type);
            ctx->engine->set_joystick(remote_slot, ctx->netplay_remote_mask, ctx->cfg.joystick_type);
        }
    }

    if (!ctx->typing_queue.empty()) {
        const TypingStep step = ctx->typing_queue.front();
        if (ctx->typing_phase == 0) {
            if (step.mod_vkey != STORM_VKEY_NONE) ctx->engine->set_key(step.mod_vkey, true);
            ctx->engine->set_key(step.vkey, true);
            ++ctx->typing_phase;
        } else if (ctx->typing_phase < 3) {
            ++ctx->typing_phase;
        } else {
            ctx->engine->set_key(step.vkey, false);
            if (step.mod_vkey != STORM_VKEY_NONE) ctx->engine->set_key(step.mod_vkey, false);
            ctx->typing_queue.pop_front();
            ctx->typing_phase = 0;
        }
    }

    for (const auto& ch : ctx->cheats) {
        if (ch.enabled) {
            ctx->engine->write_memory(STORM_MEM_MAIN_RAM, ch.addr, &ch.val, 1);
        }
    }

    bool tape_playing_fast = false;
    if (ctx->cfg.tape_fast_load != 0) {
        StormTapeStatus tst{};
        ctx->engine->tape_get_status(tst);
        if (tst.playing != 0) tape_playing_fast = true;
    }

    bool skip_rewind = ctx->hardcore_mode || ctx->fast_forward > 1.0f || tape_playing_fast;
    if (!skip_rewind && ctx->rewind.should_capture_frame()) {
        if (ctx->engine->save_state(ctx->scratch_state)) {
            ctx->rewind.push_state(ctx->scratch_state.data(), ctx->scratch_state.size());
        }
    }

    ctx->raw_audio_scratch.clear();
    int src_rate = 44100;
    if (!ctx->engine->run_frame(ctx->raw_frame_rgba, ctx->raw_w, ctx->raw_h, ctx->fps, ctx->raw_audio_scratch, src_rate)) {
        return 0;
    }

    // Real Run-Ahead (SPEC-015): 1..2 frames latency reduction via save -> step -> restore
    const int ra_frames = std::clamp(ctx->cfg.run_ahead_frames, 0, 2);
    if (ra_frames > 0 && !ctx->hardcore_mode && ctx->fast_forward <= 1.0f && !tape_playing_fast) {
        if (ctx->engine->save_state(ctx->run_ahead_state) && !ctx->run_ahead_state.empty()) {
            ctx->silent_audio_scratch.clear();
            int dummy_rate = src_rate;
            for (int r = 0; r < ra_frames; ++r) {
                ctx->silent_audio_scratch.clear();
                ctx->engine->run_frame(ctx->raw_frame_rgba, ctx->raw_w, ctx->raw_h, ctx->fps, ctx->silent_audio_scratch, dummy_rate);
            }
            ctx->engine->load_state(ctx->run_ahead_state.data(), ctx->run_ahead_state.size());
        }
    }

    // Publish stable front framebuffer snapshot for lock-free/safe renderer reads (SPEC-008)
    {
        std::lock_guard<std::mutex> flk(ctx->frame_front_mutex);
        ctx->front_frame_rgba = ctx->raw_frame_rgba;
        ctx->front_w = ctx->raw_w;
        ctx->front_h = ctx->raw_h;
    }

    for (int k = 0; k < 256; ++k) {
        if (ctx->key_hold_frames[k] > 0) {
            --ctx->key_hold_frames[k];
            if (ctx->key_hold_frames[k] == 0 && !ctx->key_phys_down[k]) {
                ctx->engine->set_key(k, false);
            }
        }
    }

    if (!ctx->raw_audio_scratch.empty()) {
        ctx->audio_dsp.push_source_frames(ctx->raw_audio_scratch.data(), static_cast<int>(ctx->raw_audio_scratch.size() / 2),
                                          static_cast<double>(src_rate), ctx->cfg);
    }
    storm::ra_tick_frame(ctx);
    return 1;
}

STORM_SPECTRUM_API void storm_spectrum_set_fast_forward(StormSpectrumContext* ctx, float mult) {
    if (!ctx) return;
    if (!std::isfinite(mult)) mult = 1.0f;
    ctx->fast_forward = (mult <= 0.0f) ? 16.0f : std::clamp(mult, 0.25f, 16.0f);
    ctx->audio_dsp.set_fast_forward_mult(ctx->fast_forward);
}

STORM_SPECTRUM_API int storm_spectrum_get_detected_control_scheme(const StormSpectrumContext* ctx) {
    if (!ctx || !ctx->engine) return STORM_CTRL_SCHEME_UNKNOWN;
    std::lock_guard<std::recursive_mutex> lock(ctx->mutex);
    return ctx->engine->detected_control_scheme();
}

STORM_SPECTRUM_API int storm_spectrum_get_video_info(const StormSpectrumContext* ctx, int* out_w, int* out_h, float* out_fps) {
    if (!ctx) return 0;
    std::lock_guard<std::recursive_mutex> lock(ctx->mutex);
    if (out_w) *out_w = ctx->raw_w;
    if (out_h) *out_h = ctx->raw_h;
    if (out_fps) *out_fps = ctx->fps;
    return 1;
}

STORM_SPECTRUM_API int storm_spectrum_copy_frame(StormSpectrumContext* ctx, uint32_t* dst, int dst_stride_px, int pixel_format) {
    if (!ctx || !dst || ctx->raw_frame_rgba.empty()) return 0;
    std::lock_guard<std::recursive_mutex> lock(ctx->mutex);
    ctx->video_pp.process_frame(ctx->raw_frame_rgba.data(), ctx->raw_w, ctx->raw_h,
                                ctx->cfg.palette_mode, ctx->cfg.video_filter,
                                dst, dst_stride_px, pixel_format);
    return 1;
}

STORM_SPECTRUM_API int storm_spectrum_get_raw_frame_rgba(const StormSpectrumContext* ctx, const uint32_t** out_ptr, int* out_w, int* out_h) {
    if (!ctx || !out_ptr) return 0;
    std::lock_guard<std::mutex> flk(ctx->frame_front_mutex);
    if (ctx->front_frame_rgba.empty()) return 0;
    *out_ptr = ctx->front_frame_rgba.data();
    if (out_w) *out_w = ctx->front_w;
    if (out_h) *out_h = ctx->front_h;
    return 1;
}

STORM_SPECTRUM_API void storm_spectrum_set_upscale(StormSpectrumContext* ctx, int scale_1_to_4, int upscale_mode) {
    if (!ctx) return;
    std::lock_guard<std::recursive_mutex> lock(ctx->mutex);
    ctx->upscale_scale = std::clamp(scale_1_to_4, 1, 4);
    ctx->upscale_mode = upscale_mode;
}

STORM_SPECTRUM_API int storm_spectrum_get_upscaled_size(const StormSpectrumContext* ctx, int* out_w, int* out_h) {
    if (!ctx) return 0;
    std::lock_guard<std::recursive_mutex> lock(ctx->mutex);
    int s = std::clamp(ctx->upscale_scale, 1, 4);
    if (out_w) *out_w = ctx->raw_w * s;
    if (out_h) *out_h = ctx->raw_h * s;
    return 1;
}

STORM_SPECTRUM_API int storm_spectrum_copy_upscaled_frame(StormSpectrumContext* ctx, uint32_t* dst, int dst_stride_px, int pixel_format, int* out_w, int* out_h) {
    if (!ctx || !dst || ctx->raw_frame_rgba.empty()) return 0;
    std::lock_guard<std::recursive_mutex> lock(ctx->mutex);
    int uw = ctx->raw_w, uh = ctx->raw_h;
    if (ctx->upscale_scale > 1) {
        storm::upscale_rgba_frame(ctx->raw_frame_rgba.data(), ctx->raw_w, ctx->raw_h,
                                  ctx->upscale_scale, ctx->upscale_mode,
                                  ctx->upscaled_rgba, uw, uh);
        ctx->video_pp.process_frame(ctx->upscaled_rgba.data(), uw, uh,
                                    ctx->cfg.palette_mode, ctx->cfg.video_filter,
                                    dst, dst_stride_px, pixel_format);
    } else {
        ctx->video_pp.process_frame(ctx->raw_frame_rgba.data(), ctx->raw_w, ctx->raw_h,
                                    ctx->cfg.palette_mode, ctx->cfg.video_filter,
                                    dst, dst_stride_px, pixel_format);
    }
    if (out_w) *out_w = uw;
    if (out_h) *out_h = uh;
    return 1;
}

STORM_SPECTRUM_API int storm_spectrum_read_audio(StormSpectrumContext* ctx, int16_t* dst_interleaved, int max_frames) {
    if (!ctx) return 0;
    // Strictly lock-free SPSC read (SPEC-004): zero mutex lock inside Oboe real-time audio callback!
    return ctx->audio_dsp.read_frames(dst_interleaved, max_frames);
}

STORM_SPECTRUM_API float storm_spectrum_get_audio_buffer_level(const StormSpectrumContext* ctx) {
    if (!ctx) return 0.5f;
    return ctx->audio_dsp.get_buffer_fill_ratio();
}

STORM_SPECTRUM_API void storm_spectrum_set_audio_buffer_level(StormSpectrumContext* ctx, float fill_ratio) {
    if (!ctx) return;
    ctx->audio_dsp.set_buffer_fill_ratio(fill_ratio);
}

STORM_SPECTRUM_API void storm_spectrum_set_rewind_active(StormSpectrumContext* ctx, int active) {
    if (!ctx) return;
    ctx->audio_dsp.set_rewind_active(active != 0);
    if (active != 0) {
        ctx->audio_dsp.flush_rewind_audio();
    }
}

STORM_SPECTRUM_API void storm_spectrum_flush_rewind_audio(StormSpectrumContext* ctx) {
    if (!ctx) return;
    ctx->audio_dsp.flush_rewind_audio();
}

STORM_SPECTRUM_API void storm_spectrum_set_audio_stereo_panorama(StormSpectrumContext* ctx, int level_0_to_12) {
    if (!ctx) return;
    ctx->audio_dsp.set_stereo_panorama(level_0_to_12);
}

STORM_SPECTRUM_API int storm_spectrum_save_state_file(StormSpectrumContext* ctx, const char* path) {
    if (!ctx || !ctx->engine || !path) return 0;
    std::lock_guard<std::recursive_mutex> lock(ctx->mutex);
    if (!ctx->engine->save_state(ctx->scratch_state) || ctx->scratch_state.empty()) return 0;
    build_state_envelope(ctx->scratch_state, ctx->scratch_envelope);
    // Atomic savestate write via .tmp + rename (SPEC-016 / E181)
    std::string tmp_path = std::string(path) + ".tmp";
    FILE* f = storm_fopen_utf8(tmp_path.c_str(), "wb");
    if (!f) return 0;
    size_t wrote = std::fwrite(ctx->scratch_envelope.data(), 1, ctx->scratch_envelope.size(), f);
    std::fflush(f);
    std::fclose(f);
    if (wrote != ctx->scratch_envelope.size()) {
        std::error_code ec;
        std::filesystem::remove(std::filesystem::u8path(tmp_path), ec);
        return 0;
    }
    std::error_code ec;
    std::filesystem::rename(std::filesystem::u8path(tmp_path), std::filesystem::u8path(path), ec);
    if (ec) {
        // Windows fallback when destination already exists
        std::filesystem::remove(std::filesystem::u8path(path), ec);
        ec.clear();
        std::filesystem::rename(std::filesystem::u8path(tmp_path), std::filesystem::u8path(path), ec);
        if (ec) {
            std::filesystem::remove(std::filesystem::u8path(tmp_path), ec);
            return 0;
        }
    }
    return 1;
}

STORM_SPECTRUM_API int storm_spectrum_load_state_file(StormSpectrumContext* ctx, const char* path) {
    if (!ctx || !ctx->engine || !path) return 0;
    std::lock_guard<std::recursive_mutex> lock(ctx->mutex);
    if (ctx->hardcore_mode) return STORM_ERR_HARDCORE_BLOCKED;
    FILE* f = storm_fopen_utf8(path, "rb");
    if (!f) return 0;
    std::fseek(f, 0, SEEK_END);
    long sz = std::ftell(f);
    if (sz <= 0) { std::fclose(f); return 0; }
    std::fseek(f, 0, SEEK_SET);
    ctx->scratch_envelope.resize(static_cast<size_t>(sz));
    size_t got = std::fread(ctx->scratch_envelope.data(), 1, ctx->scratch_envelope.size(), f);
    std::fclose(f);
    const uint8_t* payload = nullptr;
    size_t payload_sz = 0;
    if (!unwrap_state_envelope(ctx->scratch_envelope.data(), got, payload, payload_sz)) return 0;
    if (ctx->engine->load_state(payload, payload_sz)) {
        ctx->audio_dsp.clear_ring();
        return 1;
    }
    return 0;
}

STORM_SPECTRUM_API int storm_spectrum_save_state_buffer(StormSpectrumContext* ctx, void* dst, size_t capacity, size_t* out_size) {
    if (!ctx || !ctx->engine) return 0;
    std::lock_guard<std::recursive_mutex> lock(ctx->mutex);
    if (!ctx->engine->save_state(ctx->scratch_state) || ctx->scratch_state.empty()) return 0;
    build_state_envelope(ctx->scratch_state, ctx->scratch_envelope);
    if (out_size) *out_size = ctx->scratch_envelope.size();
    if (!dst || capacity < ctx->scratch_envelope.size()) return 0;
    std::memcpy(dst, ctx->scratch_envelope.data(), ctx->scratch_envelope.size());
    return 1;
}

STORM_SPECTRUM_API int storm_spectrum_load_state_buffer(StormSpectrumContext* ctx, const void* src, size_t size) {
    if (!ctx || !ctx->engine || !src || size == 0) return 0;
    std::lock_guard<std::recursive_mutex> lock(ctx->mutex);
    if (ctx->hardcore_mode) return STORM_ERR_HARDCORE_BLOCKED;
    const uint8_t* payload = nullptr;
    size_t payload_sz = 0;
    if (!unwrap_state_envelope(static_cast<const uint8_t*>(src), size, payload, payload_sz)) return 0;
    if (ctx->engine->load_state(payload, payload_sz)) {
        ctx->audio_dsp.clear_ring();
        return 1;
    }
    return 0;
}

STORM_SPECTRUM_API int storm_spectrum_rewind_step(StormSpectrumContext* ctx) {
    if (!ctx || !ctx->engine) return 0;
    std::lock_guard<std::recursive_mutex> lock(ctx->mutex);
    if (ctx->hardcore_mode) return STORM_ERR_HARDCORE_BLOCKED;
    ctx->audio_dsp.set_rewind_active(true);
    ctx->audio_dsp.flush_rewind_audio();
    if (!ctx->rewind.pop_state(ctx->scratch_state)) return 0;
    return ctx->engine->load_state(ctx->scratch_state.data(), ctx->scratch_state.size()) ? 1 : 0;
}

STORM_SPECTRUM_API int storm_spectrum_rewind_step_speed(StormSpectrumContext* ctx, float speed_mult) {
    if (!ctx || !ctx->engine) return 0;
    std::lock_guard<std::recursive_mutex> lock(ctx->mutex);
    if (ctx->hardcore_mode) return STORM_ERR_HARDCORE_BLOCKED;
    ctx->audio_dsp.set_rewind_active(true);
    ctx->audio_dsp.flush_rewind_audio();
    if (!std::isfinite(speed_mult) || speed_mult <= 0.0f) speed_mult = 1.0f;
    const float clamped = std::clamp(speed_mult, 0.25f, 8.0f);
    ctx->rewind_accum += clamped;
    int steps = static_cast<int>(ctx->rewind_accum);
    if (steps <= 0) {
        return ctx->rewind.available_frames() > 0 ? 1 : 0;
    }
    ctx->rewind_accum -= static_cast<float>(steps);
    int loaded = 0;
    for (int i = 0; i < steps; ++i) {
        if (!ctx->rewind.pop_state(ctx->scratch_state)) break;
        if (ctx->engine->load_state(ctx->scratch_state.data(), ctx->scratch_state.size())) {
            loaded = 1;
        }
    }
    return loaded;
}

STORM_SPECTRUM_API int storm_spectrum_rewind_available_frames(const StormSpectrumContext* ctx) {
    if (!ctx) return 0;
    std::lock_guard<std::recursive_mutex> lock(ctx->mutex);
    return ctx->rewind.available_frames();
}

STORM_SPECTRUM_API int storm_spectrum_resolve_jit_mode(int jit_mode) {
    if (jit_mode == STORM_JIT_AUTO) {
#if INTPTR_MAX == INT32_MAX
        return STORM_JIT_BALANCED;
#else
        const unsigned int cores = std::thread::hardware_concurrency();
        if (cores >= 6u) return STORM_JIT_ULTRA;
        if (cores >= 4u) return STORM_JIT_PERFORMANCE;
        return STORM_JIT_BALANCED;
#endif
    }
    return std::clamp<int>(jit_mode, STORM_JIT_INTERPRETER, STORM_JIT_STORM_COMPILER);
}

STORM_SPECTRUM_API void storm_spectrum_set_compiler_mode(StormSpectrumContext* ctx, int jit_mode) {
    if (!ctx) return;
    std::lock_guard<std::recursive_mutex> lock(ctx->mutex);
    ctx->cfg.jit_mode = std::clamp<int>(jit_mode, STORM_JIT_INTERPRETER, STORM_JIT_AUTO);
    if (ctx->engine) ctx->engine->apply_config(ctx->cfg);
}

STORM_SPECTRUM_API int storm_spectrum_get_compiler_stats(const StormSpectrumContext* ctx, StormCompilerStats* out_stats) {
    if (!ctx || !ctx->engine || !out_stats) return 0;
    std::lock_guard<std::recursive_mutex> lock(ctx->mutex);
    ctx->engine->get_compiler_stats(*out_stats);
    return 1;
}

STORM_SPECTRUM_API void storm_spectrum_set_optimization_profile(StormSpectrumContext* ctx, int profile) {
    if (!ctx) return;
    std::lock_guard<std::recursive_mutex> lock(ctx->mutex);
    ctx->opt_profile = std::clamp<int>(profile, STORM_OPT_LITE, STORM_OPT_HIGH_ACCURACY);
    // Apply optimization profile meaningfully (SPEC-015)
    switch (ctx->opt_profile) {
        case STORM_OPT_LITE:
            ctx->cfg.audio_interp_mode = STORM_AUDIO_INTERP_LINEAR;
            break;
        case STORM_OPT_HIGH_ACCURACY:
            ctx->cfg.audio_interp_mode = STORM_AUDIO_INTERP_HERMITE;
            if (ctx->cfg.jit_mode == STORM_JIT_AUTO) {
                ctx->cfg.jit_mode = STORM_JIT_INTERPRETER;
            }
            break;
        case STORM_OPT_PERFORMANCE:
            ctx->cfg.audio_interp_mode = STORM_AUDIO_INTERP_LINEAR;
            if (ctx->cfg.jit_mode == STORM_JIT_AUTO) {
                ctx->cfg.jit_mode = STORM_JIT_ULTRA;
            }
            break;
        case STORM_OPT_BALANCED:
        default:
            ctx->cfg.audio_interp_mode = STORM_AUDIO_INTERP_HERMITE;
            break;
    }
    if (ctx->engine) ctx->engine->apply_config(ctx->cfg);
}

STORM_SPECTRUM_API int storm_spectrum_apply_patch_file(StormSpectrumContext* ctx, const char* patch_path) {
    if (!ctx || !patch_path || ctx->loaded_media.empty()) return 0;
    std::lock_guard<std::recursive_mutex> lock(ctx->mutex);
    std::vector<uint8_t> pbytes;
    std::string nm;
    if (!read_file_or_zip(patch_path, pbytes, nm)) return 0;
    std::vector<uint8_t> out;
    if (!storm::apply_soft_patch(ctx->loaded_media.data(), ctx->loaded_media.size(), pbytes.data(), pbytes.size(), out)) {
        return 0;
    }
    ctx->loaded_media.swap(out);
    if (ctx->engine) {
        ctx->engine->load_media(ctx->loaded_media.data(), ctx->loaded_media.size(), ctx->loaded_filename, ctx->loaded_ext);
    }
    return 1;
}

STORM_SPECTRUM_API int storm_spectrum_apply_patch_buffer(const void* rom_data, size_t rom_size,
                                                         const void* patch_data, size_t patch_size,
                                                         uint8_t** out_patched, size_t* out_size) {
    if (!rom_data || !patch_data || !out_patched || !out_size) return 0;
    std::vector<uint8_t> out;
    if (!storm::apply_soft_patch(static_cast<const uint8_t*>(rom_data), rom_size,
                                 static_cast<const uint8_t*>(patch_data), patch_size, out)) {
        return 0;
    }
    uint8_t* ptr = static_cast<uint8_t*>(std::malloc(out.size()));
    if (!ptr) return 0;
    std::memcpy(ptr, out.data(), out.size());
    *out_patched = ptr;
    *out_size = out.size();
    return 1;
}

STORM_SPECTRUM_API void storm_spectrum_free_buffer(void* ptr) {
    std::free(ptr);
}

STORM_SPECTRUM_API void storm_spectrum_cheats_clear(StormSpectrumContext* ctx) {
    if (!ctx) return;
    std::lock_guard<std::recursive_mutex> lock(ctx->mutex);
    ctx->cheats.clear();
}

STORM_SPECTRUM_API int storm_spectrum_cheat_add(StormSpectrumContext* ctx, const char* /*name*/, const char* poke_or_code, int enabled) {
    if (!ctx || !poke_or_code) return 0;
    std::lock_guard<std::recursive_mutex> lock(ctx->mutex);
    if (ctx->hardcore_mode) return STORM_ERR_HARDCORE_BLOCKED;
    std::string raw = poke_or_code;
    size_t pos = 0;
    int added = 0;
    while (pos <= raw.size()) {
        size_t eol = raw.find_first_of("\r\n", pos);
        std::string line = (eol == std::string::npos) ? raw.substr(pos) : raw.substr(pos, eol - pos);
        size_t a = line.find_first_not_of(" \t");
        size_t b = line.find_last_not_of(" \t");
        if (a != std::string::npos) {
            line = line.substr(a, b - a + 1);
            uint16_t addr = 0;
            uint8_t val = 0;
            if (parse_poke_code(line.c_str(), addr, val)) {
                ctx->cheats.push_back({ addr, val, enabled != 0 });
                ++added;
            }
        }
        if (eol == std::string::npos) break;
        pos = eol + 1;
    }
    return added > 0 ? 1 : 0;
}

STORM_SPECTRUM_API size_t storm_spectrum_read_memory(const StormSpectrumContext* ctx, int region, uint32_t addr, uint8_t* dst, size_t len) {
    if (!ctx || !ctx->engine) return 0;
    std::lock_guard<std::recursive_mutex> lock(ctx->mutex);
    return ctx->engine->read_memory(region, addr, dst, len);
}

STORM_SPECTRUM_API int storm_spectrum_write_memory(StormSpectrumContext* ctx, int region, uint32_t addr, const uint8_t* src, size_t len) {
    if (!ctx || !ctx->engine) return 0;
    std::lock_guard<std::recursive_mutex> lock(ctx->mutex);
    if (ctx->hardcore_mode) return STORM_ERR_HARDCORE_BLOCKED;
    return ctx->engine->write_memory(region, addr, src, len) ? 1 : 0;
}

STORM_SPECTRUM_API int storm_spectrum_mem_search_reset(StormSpectrumContext* ctx, int region, int value_size_bytes) {
    if (!ctx || !ctx->engine) return 0;
    std::lock_guard<std::recursive_mutex> lock(ctx->mutex);
    std::vector<uint8_t> mem(65536u, 0);
    size_t got = ctx->engine->read_memory(region, 0, mem.data(), mem.size());
    ctx->mem_search.reset(region, value_size_bytes, mem.data(), got);
    return ctx->mem_search.count();
}

STORM_SPECTRUM_API int storm_spectrum_mem_search_filter(StormSpectrumContext* ctx, int cmp_op, uint32_t target_value) {
    if (!ctx || !ctx->engine) return 0;
    std::lock_guard<std::recursive_mutex> lock(ctx->mutex);
    std::vector<uint8_t> mem(65536u, 0);
    size_t got = ctx->engine->read_memory(ctx->mem_search.region(), 0, mem.data(), mem.size());
    return ctx->mem_search.filter(cmp_op, target_value, mem.data(), got);
}

STORM_SPECTRUM_API int storm_spectrum_mem_search_get_results(const StormSpectrumContext* ctx, uint32_t* out_addrs, uint32_t* out_vals, int max_count) {
    if (!ctx || !ctx->engine) return 0;
    std::lock_guard<std::recursive_mutex> lock(ctx->mutex);
    std::vector<uint8_t> mem(65536u, 0);
    size_t got = ctx->engine->read_memory(ctx->mem_search.region(), 0, mem.data(), mem.size());
    return ctx->mem_search.get_results(out_addrs, out_vals, max_count, mem.data(), got);
}

STORM_SPECTRUM_API int storm_spectrum_compute_ra_hash(const char* path, int system, char* out_hash_33) {
    if (!path || !out_hash_33) return 0;
    std::vector<uint8_t> buf;
    std::string inner;
    if (!read_file_or_zip(path, buf, inner)) return 0;
    return storm_spectrum_compute_ra_hash_buffer(buf.data(), buf.size(), system, out_hash_33);
}

STORM_SPECTRUM_API int storm_spectrum_compute_ra_hash_buffer(const void* data, size_t size, int system, char* out_hash_33) {
    if (!data || size == 0 || !out_hash_33) return 0;
    return rc_hash_generate_from_buffer(out_hash_33, resolve_ra_console(system),
                                        static_cast<const uint8_t*>(data), size) ? 1 : 0;
}

STORM_SPECTRUM_API int storm_spectrum_get_loaded_ra_hash(const StormSpectrumContext* ctx, char* out_hash_33) {
    if (!ctx || !out_hash_33 || !ctx->ra_hash[0]) return 0;
    std::memcpy(out_hash_33, ctx->ra_hash, 33);
    return 1;
}

STORM_SPECTRUM_API int storm_spectrum_set_hardcore_mode(StormSpectrumContext* ctx, int enabled) {
    if (!ctx) return 0;
    std::lock_guard<std::recursive_mutex> lock(ctx->mutex);
    ctx->hardcore_mode = (enabled != 0);
    if (ctx->hardcore_mode) {
        ctx->cheats.clear();
        ctx->rewind.reset();
    }
    return 1;
}

STORM_SPECTRUM_API int storm_spectrum_get_hardcore_mode(const StormSpectrumContext* ctx) {
    return ctx && ctx->hardcore_mode ? 1 : 0;
}


/* ==================== Step B2 Netplay & SIMD C API ==================== */

STORM_SPECTRUM_API int storm_spectrum_netplay_start_local(StormSpectrumContext* ctx, const char* game_title) {
    if (!ctx) return -1;
    return ctx->netplay.start_local_loopback("STORM SPECTRUM", game_title ? game_title : "") ? 0 : -1;
}

STORM_SPECTRUM_API int storm_spectrum_netplay_start_lan_host(StormSpectrumContext* ctx, const char* game_title, const char* room_name, uint16_t tcp_port) {
    if (!ctx) return -1;
    const uint16_t port = (tcp_port == 0) ? 54325 : tcp_port;
    return ctx->netplay.start_lan_host("STORM SPECTRUM", game_title ? game_title : "", room_name ? room_name : "", port) ? 0 : -1;
}

STORM_SPECTRUM_API int storm_spectrum_netplay_start_lan_client(StormSpectrumContext* ctx, const char* host_ip, uint16_t tcp_port) {
    if (!ctx) return -1;
    const uint16_t port = (tcp_port == 0) ? 54325 : tcp_port;
    return ctx->netplay.start_lan_client(host_ip ? host_ip : "127.0.0.1", port) ? 0 : -1;
}

STORM_SPECTRUM_API int storm_spectrum_netplay_start_internet(StormSpectrumContext* ctx, int mode, const char* room_code, int player_slot,
                                        const char* game_title, StormNetplayRelaySendCallback relay_cb, void* user_data) {
    if (!ctx) return -1;
    storm::StormNetplayTransport::RelaySendFn fn = nullptr;
    if (relay_cb) {
        fn = [relay_cb, user_data](const std::string& code, const storm::StormMpPacket& pkt) -> bool {
            const uint8_t* ptr = pkt.payload.empty() ? nullptr : pkt.payload.data();
            const uint16_t len = static_cast<uint16_t>(std::min<size_t>(pkt.payload.size(), 60000u));
            return relay_cb(code.c_str(), pkt.frame, pkt.channel, pkt.player_slot, pkt.flags, ptr, len, user_data) != 0;
        };
    }
    return ctx->netplay.start_internet_room(mode, room_code ? room_code : "", player_slot,
                                            "STORM SPECTRUM", game_title ? game_title : "", std::move(fn)) ? 0 : -1;
}

STORM_SPECTRUM_API int storm_spectrum_netplay_discover_lan(StormNetplayLanRoom* out_rooms, int max_rooms, int timeout_ms) {
    if (!out_rooms || max_rooms <= 0) return 0;
    auto rooms = storm::StormNetplayTransport::discover_lan_rooms(timeout_ms);
    const int n = static_cast<int>(std::min<size_t>(rooms.size(), static_cast<size_t>(max_rooms)));
    for (int i = 0; i < n; ++i) {
        std::memset(&out_rooms[i], 0, sizeof(StormNetplayLanRoom));
        std::snprintf(out_rooms[i].host_ip, sizeof(out_rooms[i].host_ip), "%s", rooms[i].host_ip.c_str());
        out_rooms[i].port = rooms[i].port;
        std::snprintf(out_rooms[i].room_name, sizeof(out_rooms[i].room_name), "%s", rooms[i].room_name.c_str());
        std::snprintf(out_rooms[i].emulator, sizeof(out_rooms[i].emulator), "%s", rooms[i].emulator.c_str());
        std::snprintf(out_rooms[i].game_title, sizeof(out_rooms[i].game_title), "%s", rooms[i].game_title.c_str());
        out_rooms[i].player_count = rooms[i].player_count;
    }
    return n;
}

STORM_SPECTRUM_API int storm_spectrum_netplay_push_relay_packet(StormSpectrumContext* ctx, uint32_t frame, uint16_t channel, uint8_t player_slot,
                                           uint8_t flags, const uint8_t* payload, uint16_t payload_len) {
    if (!ctx) return -1;
    storm::StormMpPacket pkt{};
    pkt.frame = frame;
    pkt.channel = channel;
    pkt.player_slot = player_slot;
    pkt.flags = flags;
    if (payload && payload_len > 0) {
        pkt.payload.assign(payload, payload + payload_len);
    }
    ctx->netplay.push_incoming_relay_packet(pkt);
    return 0;
}

STORM_SPECTRUM_API int storm_spectrum_netplay_pop_relay_packet(StormSpectrumContext* ctx, uint32_t* out_frame, uint16_t* out_channel,
                                          uint8_t* out_player_slot, uint8_t* out_flags,
                                          uint8_t* out_payload, uint16_t max_payload_len, uint16_t* out_payload_len) {
    if (!ctx) return 0;
    storm::StormMpPacket pkt{};
    if (!ctx->netplay.pop_relay_packet(pkt)) return 0;
    if (out_frame) *out_frame = pkt.frame;
    if (out_channel) *out_channel = pkt.channel;
    if (out_player_slot) *out_player_slot = pkt.player_slot;
    if (out_flags) *out_flags = pkt.flags;
    const uint16_t copy_len = static_cast<uint16_t>(std::min<size_t>(pkt.payload.size(), max_payload_len));
    if (out_payload && copy_len > 0) {
        std::memcpy(out_payload, pkt.payload.data(), copy_len);
    }
    if (out_payload_len) *out_payload_len = copy_len;
    return 1;
}

STORM_SPECTRUM_API int storm_spectrum_netplay_get_status(const StormSpectrumContext* ctx, StormNetplayStatus* out_status) {
    if (!ctx || !out_status) return -1;
    storm::StormMpStatus st = ctx->netplay.get_status();
    std::memset(out_status, 0, sizeof(StormNetplayStatus));
    out_status->mode = st.mode;
    out_status->active = st.active ? 1 : 0;
    out_status->connected = st.connected ? 1 : 0;
    out_status->player_slot = st.player_slot;
    out_status->player_count = st.player_count;
    out_status->ping_ms = st.ping_ms;
    out_status->tx_packets = st.tx_packets;
    out_status->rx_packets = st.rx_packets;
    std::snprintf(out_status->room_code, sizeof(out_status->room_code), "%s", st.room_code.c_str());
    std::snprintf(out_status->status_text, sizeof(out_status->status_text), "%s", st.status_text.c_str());
    return 0;
}

STORM_SPECTRUM_API void storm_spectrum_netplay_stop(StormSpectrumContext* ctx) {
    if (!ctx) return;
    ctx->netplay.stop();
    ctx->netplay_frame = 0;
    ctx->netplay_remote_mask = 0;
}

STORM_SPECTRUM_API int storm_spectrum_netplay_send_input(StormSpectrumContext* ctx, uint32_t frame, uint8_t player_slot, uint32_t pad_mask) {
    if (!ctx) return -1;
    return ctx->netplay.send_input_state(frame, player_slot, pad_mask) ? 0 : -1;
}

STORM_SPECTRUM_API int storm_spectrum_netplay_poll_input(StormSpectrumContext* ctx, uint32_t* out_frame, uint8_t* out_player_slot, uint32_t* out_pad_mask) {
    if (!ctx) return 0;
    uint32_t f = 0;
    uint8_t s = 0;
    uint32_t m = 0;
    if (!ctx->netplay.poll_remote_input(f, s, m)) return 0;
    if (out_frame) *out_frame = f;
    if (out_player_slot) *out_player_slot = s;
    if (out_pad_mask) *out_pad_mask = m;
    return 1;
}

STORM_SPECTRUM_API int storm_spectrum_netplay_set_relay_info(StormSpectrumContext* ctx, int player_count, int ping_ms) {
    if (!ctx) return -1;
    ctx->netplay.set_relay_player_count(player_count, ping_ms);
    return 0;
}

STORM_SPECTRUM_API const char* storm_spectrum_b2_detect_simd(int* out_hw_simd) {
    bool hw = false;
    const char* name = storm::detect_simd_backend(&hw);
    if (out_hw_simd) *out_hw_simd = hw ? 1 : 0;
    return name;
}

STORM_SPECTRUM_API void storm_spectrum_b2_swizzle_rgba_to_bgra(const uint32_t* src, uint32_t* dst, int count, int use_simd) {
    storm::swizzle_rgba_to_bgra(src, dst, count, use_simd != 0);
}

STORM_SPECTRUM_API void storm_spectrum_b2_upscale_nearest(const uint32_t* src, int sw, int sh, int scale, uint32_t* dst, int dst_stride_px, int use_simd) {
    storm::upscale_nearest_rgba(src, sw, sh, scale, dst, dst_stride_px, use_simd != 0);
}

} // extern "C"
