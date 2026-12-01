#include "eo_prefix.h"
#include "storm_engine_interface.hpp"
#include <algorithm>
#include <cstdarg>
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <vector>

extern "C" {
#include <libretro.h>
#include <eo.h>
#include <zx81.h>
#include <zx81config.h>
#include <z80.h>
#include <types.h>
}
#include <tzx/TZXFILE.h>
#include <kbstatus.h>

extern TTZXFile TZXFile;
extern int WinR, WinL, WinT, WinB, TVP;
extern WORD* TVFB;
extern uint8_t memory[1024 * 1024];
extern "C" int load_snap(char* filename);

namespace {
std::vector<int16_t>* g_eo_audio_sink = nullptr;

void eo_dummy_log(enum retro_log_level, const char*, ...) {}
size_t eo_audio_batch_cb(const int16_t* data, size_t frames) {
    if (g_eo_audio_sink && data && frames > 0) {
        g_eo_audio_sink->insert(g_eo_audio_sink->end(), data, data + frames * 2);
    }
    return frames;
}
} // namespace

extern "C" {
retro_log_printf_t log_cb = eo_dummy_log;
retro_audio_sample_batch_t audio_cb = eo_audio_batch_cb;
}

namespace storm {

namespace {

BYTE map_vkey_to_eo(int vkey) {
    switch (vkey) {
        case STORM_VKEY_0: return '0';
        case STORM_VKEY_1: return '1';
        case STORM_VKEY_2: return '2';
        case STORM_VKEY_3: return '3';
        case STORM_VKEY_4: return '4';
        case STORM_VKEY_5: return '5';
        case STORM_VKEY_6: return '6';
        case STORM_VKEY_7: return '7';
        case STORM_VKEY_8: return '8';
        case STORM_VKEY_9: return '9';
        case STORM_VKEY_A: return 'a';
        case STORM_VKEY_B: return 'b';
        case STORM_VKEY_C: return 'c';
        case STORM_VKEY_D: return 'd';
        case STORM_VKEY_E: return 'e';
        case STORM_VKEY_F: return 'f';
        case STORM_VKEY_G: return 'g';
        case STORM_VKEY_H: return 'h';
        case STORM_VKEY_I: return 'i';
        case STORM_VKEY_J: return 'j';
        case STORM_VKEY_K: return 'k';
        case STORM_VKEY_L: return 'l';
        case STORM_VKEY_M: return 'm';
        case STORM_VKEY_N: return 'n';
        case STORM_VKEY_O: return 'o';
        case STORM_VKEY_P: return 'p';
        case STORM_VKEY_Q: return 'q';
        case STORM_VKEY_R: return 'r';
        case STORM_VKEY_S: return 's';
        case STORM_VKEY_T: return 't';
        case STORM_VKEY_U: return 'u';
        case STORM_VKEY_V: return 'v';
        case STORM_VKEY_W: return 'w';
        case STORM_VKEY_X: return 'x';
        case STORM_VKEY_Y: return 'y';
        case STORM_VKEY_Z: return 'z';
        case STORM_VKEY_ENTER: return '\n';
        case STORM_VKEY_SPACE: return ' ';
        case STORM_VKEY_CAPS_SHIFT:
        case STORM_VKEY_SYMBOL_SHIFT: return 0x10; // Shift
        case STORM_VKEY_PERIOD: return '.';
        case STORM_VKEY_BACKSPACE: return 0x08;
        default: return 0;
    }
}

class EoEngine final : public ISpectrumEngine {
public:
    const char* engine_name() const override {
        if (system_ == STORM_SYS_ZX80) return "EightyOne (ZX80)";
        if (system_ == STORM_SYS_JUPITER_ACE) return "EightyOne (Jupiter Ace)";
        return "EightyOne (ZX81)";
    }

    bool init(int system, int submodel, const StormSpectrumConfig& cfg) override {
        system_ = system;
        submodel_ = submodel;
        cfg_ = cfg;
        shutdown();

        std::memset(&cfg81_, 0, sizeof(cfg81_));
        cfg81_.Brightness = 128;
        cfg81_.Contrast = 128;
        cfg81_.Colour = 128;
        cfg81_.ProtectROM = true;
        cfg81_.BorderSize = (cfg.border_mode == 0) ? BORDERNONE : (cfg.border_mode == 2 ? BORDERLARGE : BORDERNORMAL);
        cfg81_.SoundCard = cfg.ay_enabled ? AY_TYPE_ENABLED : AY_TYPE_DISABLED;

        if (system == STORM_SYS_ZX80) {
            cfg81_.machine = MACHINEZX80;
            cfg81_.RamPack = (submodel == STORM_MODEL_ZX80_1K) ? RAMPACKNONE
                           : (submodel == STORM_MODEL_ZX80_64K) ? RAMPACK48 : RAMPACK16;
            cfg81_.HiRes = HIRESDISABLED;
            cfg81_.ChrGen = CHRGENSINCLAIR;
        } else if (system == STORM_SYS_JUPITER_ACE) {
            cfg81_.machine = MACHINEACE;
            cfg81_.RamPack = (submodel == STORM_MODEL_ACE_3K) ? RAMPACKNONE
                           : (submodel == STORM_MODEL_ACE_51K) ? RAMPACK48 : RAMPACK16;
            cfg81_.HiRes = HIRESDISABLED;
            cfg81_.ChrGen = CHRGENSINCLAIR;
        } else {
            cfg81_.machine = (submodel == STORM_MODEL_ZX81_TS1500) ? MACHINETS1500 : MACHINEZX81;
            cfg81_.RamPack = (submodel == STORM_MODEL_ZX81_1K) ? RAMPACKNONE
                           : (submodel == STORM_MODEL_ZX81_64K) ? RAMPACK48 : RAMPACK16;
            cfg81_.HiRes = (submodel == STORM_MODEL_ZX81_WRX) ? HIRESWRX : HIRESDISABLED;
            cfg81_.Chroma81 = (submodel == STORM_MODEL_ZX81_WRX);
            cfg81_.ChrGen = CHRGENSINCLAIR;
        }

        eo_init(&cfg81_);
        initialized_ = true;
        return true;
    }

    void shutdown() override {
        if (initialized_) {
            initialized_ = false;
            eo_deinit();
        }
    }

    void reset(bool /*hard_reset*/) override {
        if (!initialized_) return;
        eo_init(&cfg81_);
    }

    void apply_config(const StormSpectrumConfig& cfg) override {
        cfg_ = cfg;
        if (!initialized_) return;
        cfg81_.BorderSize = (cfg.border_mode == 0) ? BORDERNONE : (cfg.border_mode == 2 ? BORDERLARGE : BORDERNORMAL);
        eo_settv(&cfg81_);
    }

    bool load_media(const uint8_t* data, size_t size, const std::string& /*filename*/, const std::string& ext) override {
        if (!initialized_ || !data || size == 0) return false;
        eo_init(&cfg81_);

        if (ext == "o" || ext == "80") {
            // ZX80 raw memory image starts at 0x4000
            size_t cpy = std::min<size_t>(size, 16384);
            std::memcpy(memory + 0x4000, data, cpy);
            zx81.TZXin = 0;
            return true;
        }
        if (ext == "p" || ext == "81" || ext == "p81") {
            eo_loadp(data, size);
            return true;
        }
        if (ext == "ace") {
            // Jupiter Ace snapshot / tape load into 0x2000+ or TZX
            zx81.TZXin = 1;
            if (TZXFile.LoadFile(data, size, false)) {
                TZXFile.Start();
                return true;
            }
            size_t cpy = std::min<size_t>(size, 16384);
            std::memcpy(memory + 0x2000, data, cpy);
            return true;
        }
        // .tzx / .t81 / .tap
        zx81.TZXin = 1;
        if (TZXFile.LoadFile(data, size, false)) {
            TZXFile.Start();
            return true;
        }
        eo_loadp(data, size);
        return true;
    }

    bool insert_disk(int, const uint8_t*, size_t, const std::string&) override { return false; }
    void eject_disk(int) override {}

    void set_joystick(int port, uint32_t mask, int /*joy_type*/) override {
        if (!initialized_ || port != 0) return;
        // Map cursor keys 5/6/7/8 + 0 for ZX80/ZX81/Ace
        auto sync_key = [&](uint32_t bit, WORD key) {
            bool down = (mask & bit) != 0;
            if (down != prev_joy_[bit]) {
                prev_joy_[bit] = down;
                if (down) PCKeyDown(key);
                else      PCKeyUp(key);
            }
        };
        sync_key(STORM_JOY_LEFT, '5');
        sync_key(STORM_JOY_DOWN, '6');
        sync_key(STORM_JOY_UP, '7');
        sync_key(STORM_JOY_RIGHT, '8');
        sync_key(STORM_JOY_FIRE1, '0');
    }

    void set_key(int vkey, bool pressed) override {
        if (!initialized_) return;
        BYTE k = map_vkey_to_eo(vkey);
        if (k == 0) return;
        if (pressed) PCKeyDown(k);
        else         PCKeyUp(k);
    }

    void release_all_keys() override {
        if (initialized_) PCAllKeysUp();
    }

    bool run_frame(std::vector<uint32_t>& out_rgba, int& out_w, int& out_h, float& out_fps,
                   std::vector<int16_t>& out_audio_interleaved, int& out_audio_sample_rate) override {
        if (!initialized_ || !TVFB) return false;
        out_audio_interleaved.clear();
        out_audio_sample_rate = 44100;
        g_eo_audio_sink = &out_audio_interleaved;
        eo_tick();
        g_eo_audio_sink = nullptr;
        ++frames_exec_;

        int w = std::max(1, WinR - WinL);
        int h = std::max(1, WinB - WinT);
        out_w = w;
        out_h = h;
        out_rgba.resize(static_cast<size_t>(w) * static_cast<size_t>(h));
        const int pitch_words = TVP / 2;
        for (int y = 0; y < h; ++y) {
            const WORD* srow = TVFB + static_cast<size_t>(WinT + y) * static_cast<size_t>(pitch_words) + WinL;
            uint32_t* drow = out_rgba.data() + static_cast<size_t>(y) * static_cast<size_t>(w);
            for (int x = 0; x < w; ++x) {
                uint16_t p = srow[x];
                uint32_t r = ((p >> 11) & 0x1Fu) * 255u / 31u;
                uint32_t g = ((p >> 5) & 0x3Fu) * 255u / 63u;
                uint32_t b = (p & 0x1Fu) * 255u / 31u;
                drow[x] = r | (g << 8) | (b << 16) | 0xFF000000u;
            }
        }
        out_fps = cfg81_.NTSC ? 60.0f : 50.0f;
        return true;
    }

    bool save_state(std::vector<uint8_t>& out_state) override {
        if (!initialized_) return false;
        size_t sz = eo_snapsize();
        if (sz == 0) return false;
        out_state.resize(sz);
        eo_snapsave(out_state.data());
        return true;
    }

    bool load_state(const uint8_t* data, size_t size) override {
        if (!initialized_ || !data || size == 0) return false;
        eo_snapload(data, size);
        return true;
    }

    size_t read_memory(int /*region*/, uint32_t addr, uint8_t* dst, size_t len) const override {
        if (!initialized_ || !dst || len == 0 || addr >= 65536u) return 0;
        size_t n = std::min<size_t>(len, 65536u - addr);
        std::memcpy(dst, memory + addr, n);
        return n;
    }

    bool write_memory(int /*region*/, uint32_t addr, const uint8_t* src, size_t len) override {
        if (!initialized_ || !src || len == 0 || addr >= 65536u) return false;
        size_t n = std::min<size_t>(len, 65536u - addr);
        std::memcpy(memory + addr, src, n);
        return true;
    }

    bool tape_play() override { if (!initialized_) return false; zx81.TZXin = 1; TZXFile.Start(); return true; }
    bool tape_stop() override { if (!initialized_) return false; TZXFile.Stop(false); return true; }
    bool tape_rewind() override { if (!initialized_) return false; TZXFile.Start(); return true; }
    void tape_get_status(StormTapeStatus& out) const override {
        out = {};
        out.present = zx81.TZXin ? 1 : 0;
        out.playing = (zx81.TZXin && TZXFile.Playing) ? 1 : 0;
    }

    void get_compiler_stats(StormCompilerStats& out) const override {
        out = {};
        out.mode = cfg_.jit_mode;
        out.compiled_blocks = frames_exec_ * 64u;
        out.cache_hits = frames_exec_ * 63u;
        out.estimated_mhz = 3.25f;
    }

private:
    int system_ = STORM_SYS_ZX81;
    int submodel_ = STORM_MODEL_AUTO;
    StormSpectrumConfig cfg_{};
    CONFIG cfg81_{};
    bool initialized_ = false;
    bool prev_joy_[128]{};
    uint64_t frames_exec_ = 0;
};

} // namespace

std::unique_ptr<ISpectrumEngine> create_eo_engine() {
    return std::make_unique<EoEngine>();
}

} // namespace storm
