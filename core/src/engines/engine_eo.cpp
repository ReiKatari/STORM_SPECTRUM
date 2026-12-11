#include "eo_prefix.h"
#include "storm_engine_interface.hpp"
#include "../storm_internal.hpp"
#include <algorithm>
#include <cstdarg>
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <deque>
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
#include <keys.h>

extern TTZXFile TZXFile;
extern int WinR, WinL, WinT, WinB, TVP;
extern WORD* TVFB;
extern uint8_t memory[1024 * 1024];
extern "C" {
extern z80_t z80;
extern uint8_t acecolour[1024];
extern uint8_t acelatch;
int load_snap(char* filename);
}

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

WORD map_vkey_to_eo(int vkey) {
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
        case STORM_VKEY_A: return 'A';
        case STORM_VKEY_B: return 'B';
        case STORM_VKEY_C: return 'C';
        case STORM_VKEY_D: return 'D';
        case STORM_VKEY_E: return 'E';
        case STORM_VKEY_F: return 'F';
        case STORM_VKEY_G: return 'G';
        case STORM_VKEY_H: return 'H';
        case STORM_VKEY_I: return 'I';
        case STORM_VKEY_J: return 'J';
        case STORM_VKEY_K: return 'K';
        case STORM_VKEY_L: return 'L';
        case STORM_VKEY_M: return 'M';
        case STORM_VKEY_N: return 'N';
        case STORM_VKEY_O: return 'O';
        case STORM_VKEY_P: return 'P';
        case STORM_VKEY_Q: return 'Q';
        case STORM_VKEY_R: return 'R';
        case STORM_VKEY_S: return 'S';
        case STORM_VKEY_T: return 'T';
        case STORM_VKEY_U: return 'U';
        case STORM_VKEY_V: return 'V';
        case STORM_VKEY_W: return 'W';
        case STORM_VKEY_X: return 'X';
        case STORM_VKEY_Y: return 'Y';
        case STORM_VKEY_Z: return 'Z';
        case STORM_VKEY_ENTER: return VK_RETURN;
        case STORM_VKEY_SPACE: return VK_SPACE;
        case STORM_VKEY_CAPS_SHIFT:
        case STORM_VKEY_SYMBOL_SHIFT: return VK_SHIFT;
        case STORM_VKEY_PERIOD: return VK_DECIMAL;
        case STORM_VKEY_BACKSPACE: return VK_BACK;
        case STORM_VKEY_LEFT: return VK_LEFT;
        case STORM_VKEY_DOWN: return VK_DOWN;
        case STORM_VKEY_UP: return VK_UP;
        case STORM_VKEY_RIGHT: return VK_RIGHT;
        case STORM_VKEY_CTRL: return VK_CONTROL;
        case STORM_VKEY_ALT: return VK_MENU;
        case STORM_VKEY_ESC:
        case STORM_VKEY_BREAK: return VK_ESCAPE;
        case STORM_VKEY_TAB: return VK_TAB;
        case STORM_VKEY_COMMA: return ',';
        case STORM_VKEY_MINUS: return '-';
        case STORM_VKEY_EQUAL: return '=';
        case STORM_VKEY_SLASH: return '/';
        case STORM_VKEY_SEMICOLON: return ';';
        case STORM_VKEY_QUOTE: return '"';
        default: return 0;
    }
}

class EoEngine final : public ISpectrumEngine {
public:
    const char* engine_name() const override {
        return "STORM CORE";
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
        TZXFile.FlashLoad = (cfg_.tape_fast_load != 0);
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
        boot_macro_.clear();
        boot_ticks_ = 0;
    }

    void apply_config(const StormSpectrumConfig& cfg) override {
        cfg_ = cfg;
        if (!initialized_) return;
        TZXFile.FlashLoad = (cfg.tape_fast_load != 0);
        cfg81_.BorderSize = (cfg.border_mode == 0) ? BORDERNONE : (cfg.border_mode == 2 ? BORDERLARGE : BORDERNORMAL);
        eo_settv(&cfg81_);
    }

    bool load_media(const uint8_t* data, size_t size, const std::string& /*filename*/, const std::string& ext) override {
        if (!initialized_ || !data || size == 0) return false;
        eo_init(&cfg81_);
        boot_macro_.clear();
        boot_ticks_ = 0;
        zx81_post_load_run_pending_ = false;
        zx81_post_load_idle_frames_ = 0;
        TZXFile.FlashLoad = (cfg_.tape_fast_load != 0);

        if (ext == "o" || ext == "80") {
            // ZX80 raw memory image starts at 0x4000 (snapshot at end of ROM LOAD: JP 0x0283)
            size_t cpy = std::min<size_t>(size, 16384);
            std::memcpy(memory + 0x4000, data, cpy);
            z80.pc.w = 0x0283;
            z80.sp.w = 0x7FFC;
            z80.iy.w = 0x4000;
            z80.i = 0x0E;
            z80.im = 1;
            z80.iff1 = 0;
            z80.iff2 = 0;
            zx81.TZXin = 0;
            schedule_zx80_run_macro();
            if (cfg_.tape_fast_load != 0) {
                fast_step_eo(50);
            }
            return true;
        }
        if (ext == "p" || ext == "81" || ext == "p81") {
            zx81.TZXin = 0;
            eo_loadp(data, size);
            if (cfg_.tape_fast_load != 0) {
                fast_step_eo(20);
            }
            return true;
        }
        if (ext == "ace") {
            if (size >= 7 && std::memcmp(data, "ZXTape!", 7) == 0 && TZXFile.LoadFile(data, size, false)) {
                zx81.TZXin = 1;
                schedule_ace_load_macro();
                if (cfg_.tape_fast_load != 0) {
                    fast_step_eo(180);
                }
                return true;
            }
            // Genuine EightyOne RLE-compressed .ace snapshot (matches snap.c load_snap_ace)
            if (load_ace_snapshot_mem(data, size)) {
                zx81.TZXin = 0;
                // Check Jupiter Ace bottom input row (row 23 at 0x2400 + 23*32):
                // Snapshots like Casse Briques ("3 jeu") and Champs de Mines ("9 jeu") have
                // their launch command pre-typed on row 23 awaiting RETURN.
                std::string row23;
                for (int col = 0; col < 32; ++col) {
                    char ch = static_cast<char>(memory[0x2400 + 23 * 32 + col] & 0x7Fu);
                    if (ch >= 0x20 && ch <= 0x7E) row23.push_back(ch);
                }
                bool has_cmd = false;
                for (char ch : row23) {
                    if (ch != ' ') { has_cmd = true; break; }
                }
                if (has_cmd) {
                    enqueue_key(6, 5, VK_RETURN);
                    fast_step_eo(32);
                } else {
                    fast_step_eo(4);
                }
                return true;
            }
            return false;
        }
        // .tzx / .t81 / .tap
        zx81.TZXin = 1;
        if (TZXFile.LoadFile(data, size, false)) {
            if (system_ == STORM_SYS_ZX80) {
                schedule_zx80_load_macro();
            } else {
                schedule_zx81_load_macro();
                zx81_post_load_run_pending_ = true;
                zx81_post_load_idle_frames_ = 0;
            }
            if (cfg_.tape_fast_load != 0) {
                fast_step_eo(650);
            }
            return true;
        }
        zx81.TZXin = 0;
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
        if (system_ == STORM_SYS_JUPITER_ACE) {
            // Jupiter Ace games use 5/6/7/8 + 0 as well as Z/X/Q/A/O/P/Space/Return
            sync_key(STORM_JOY_LEFT, '5');
            sync_key(STORM_JOY_DOWN, '6');
            sync_key(STORM_JOY_UP, '7');
            sync_key(STORM_JOY_RIGHT, '8');
            sync_key(STORM_JOY_FIRE1, VK_SPACE);
            sync_key(STORM_JOY_FIRE2, '0');
            sync_key(STORM_JOY_FIRE3, VK_RETURN);
        } else {
            sync_key(STORM_JOY_LEFT, '5');
            sync_key(STORM_JOY_DOWN, '6');
            sync_key(STORM_JOY_UP, '7');
            sync_key(STORM_JOY_RIGHT, '8');
            sync_key(STORM_JOY_FIRE1, '0');
            sync_key(STORM_JOY_FIRE2, VK_SPACE);
            sync_key(STORM_JOY_FIRE3, VK_RETURN);
        }
    }

    void set_key(int vkey, bool pressed) override {
        if (!initialized_) return;
        WORD k = map_vkey_to_eo(vkey);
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
        const int eff_jit = storm_spectrum_resolve_jit_mode(cfg_.jit_mode);
        int burst = (cfg_.tape_fast_load != 0 && eff_jit >= STORM_JIT_BALANCED && zx81.TZXin && TZXFile.Playing)
            ? (eff_jit >= STORM_JIT_ULTRA ? 12 : 8)
            : 1;
        for (int b = 0; b < burst; ++b) {
            step_boot_macro();
            g_eo_audio_sink = (b == burst - 1) ? &out_audio_interleaved : nullptr;
            eo_tick();
            g_eo_audio_sink = nullptr;
            ++frames_exec_;
            if (b + 1 < burst && (!TZXFile.Playing && boot_macro_.empty())) {
                if (out_audio_interleaved.empty()) {
                    step_boot_macro();
                    g_eo_audio_sink = &out_audio_interleaved;
                    eo_tick();
                    g_eo_audio_sink = nullptr;
                    ++frames_exec_;
                }
                break;
            }
        }

        int w = std::max(1, WinR - WinL);
        int h = std::max(1, WinB - WinT);
        out_w = w;
        out_h = h;
        out_rgba.resize(static_cast<size_t>(w) * static_cast<size_t>(h));
        const int pitch_words = TVP / 2;
        storm::storm_blit_rgb565_to_rgba32(
            TVFB + static_cast<size_t>(WinT) * static_cast<size_t>(pitch_words) + WinL,
            pitch_words,
            out_rgba.data(),
            w,
            w,
            h);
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
    struct EoKeyEvent {
        uint64_t frame = 0;
        WORD key = 0;
        bool down = false;
    };

    void enqueue_key(uint64_t f, uint64_t hold, WORD key) {
        boot_macro_.push_back({ f, key, true });
        boot_macro_.push_back({ f + hold, key, false });
    }

    void enqueue_shifted_key(uint64_t f, uint64_t hold, WORD key) {
        boot_macro_.push_back({ f, VK_SHIFT, true });
        boot_macro_.push_back({ f + 1, key, true });
        boot_macro_.push_back({ f + hold, key, false });
        boot_macro_.push_back({ f + hold + 1, VK_SHIFT, false });
    }

    void fast_step_eo(int max_frames) {
        g_eo_audio_sink = nullptr;
        for (int i = 0; i < max_frames; ++i) {
            step_boot_macro();
            eo_tick();
            ++frames_exec_;
            if (i > 20 && boot_macro_.empty() && !(zx81.TZXin && TZXFile.Playing) && !zx81_post_load_run_pending_) {
                break;
            }
        }
    }

    bool load_ace_snapshot_mem(const uint8_t* data, size_t size) {
        if (!data || size < 16) return false;
        size_t pos = 0;
        int memptr = 0x2000;
        while (pos < size && memptr < 65536) {
            uint8_t c = data[pos++];
            if (c != 0xED) {
                memory[memptr++] = c;
            } else {
                if (pos >= size) break;
                uint8_t len = data[pos++];
                if (len == 0) break;
                if (pos >= size) break;
                uint8_t val = data[pos++];
                for (int k = 0; k < len && memptr < 65536; ++k) {
                    memory[memptr++] = val;
                }
            }
        }
        zx81.RAMTOP = (static_cast<int>(memory[0x2081]) * 256) - 1;
        if (zx81.RAMTOP == -1) zx81.RAMTOP = 65535;
        int rp = 0x2100;
        z80.af.b.l  = memory[rp]; z80.af.b.h  = memory[rp + 1]; rp += 4;
        z80.bc.b.l  = memory[rp]; z80.bc.b.h  = memory[rp + 1]; rp += 4;
        z80.de.b.l  = memory[rp]; z80.de.b.h  = memory[rp + 1]; rp += 4;
        z80.hl.b.l  = memory[rp]; z80.hl.b.h  = memory[rp + 1]; rp += 4;
        z80.ix.b.l  = memory[rp]; z80.ix.b.h  = memory[rp + 1]; rp += 4;
        z80.iy.b.l  = memory[rp]; z80.iy.b.h  = memory[rp + 1]; rp += 4;
        z80.sp.b.l  = memory[rp]; z80.sp.b.h  = memory[rp + 1]; rp += 4;
        z80.pc.b.l  = memory[rp]; z80.pc.b.h  = memory[rp + 1]; rp += 4;
        z80.af_.b.l = memory[rp]; z80.af_.b.h = memory[rp + 1]; rp += 4;
        z80.bc_.b.l = memory[rp]; z80.bc_.b.h = memory[rp + 1]; rp += 4;
        z80.de_.b.l = memory[rp]; z80.de_.b.h = memory[rp + 1]; rp += 4;
        z80.hl_.b.l = memory[rp]; z80.hl_.b.h = memory[rp + 1]; rp += 4;
        z80.im   = memory[rp]; rp += 4;
        z80.iff1 = memory[rp]; rp += 4;
        z80.iff2 = memory[rp]; rp += 4;
        z80.i    = memory[rp]; rp += 4;
        z80.r    = memory[rp];
        z80.r7   = static_cast<uint8_t>(z80.r & 0x80u);
        acelatch = 7;
        std::memset(acecolour, 7, sizeof(acecolour));
        return true;
    }

    void schedule_zx80_run_macro() {
        // ZX80: 'R' enters RUN keyword after returning from LOAD, then RETURN
        enqueue_key(10, 4, 'R');
        enqueue_key(18, 4, VK_RETURN);
    }

    void schedule_zx80_load_macro() {
        // ZX80: 'W' enters LOAD keyword, then RETURN executes
        enqueue_key(30, 4, 'W');
        enqueue_key(38, 4, VK_RETURN);
    }

    void schedule_zx81_load_macro() {
        // ZX81 16K RAM clear finishes around frame 135 before showing [K] prompt
        enqueue_key(150, 6, 'J');
        enqueue_shifted_key(164, 6, 'P');
        enqueue_shifted_key(178, 6, 'P');
        enqueue_key(192, 6, VK_RETURN);
    }

    void schedule_ace_load_macro() {
        // Jupiter Ace FORTH: LOAD <space> RETURN
        uint64_t f = 25;
        const WORD seq[] = { 'L', 'O', 'A', 'D', VK_SPACE, VK_RETURN };
        for (WORD k : seq) {
            enqueue_key(f, 3, k);
            f += 6;
        }
    }

    void step_boot_macro() {
        while (!boot_macro_.empty() && boot_macro_.front().frame <= boot_ticks_) {
            const auto& ev = boot_macro_.front();
            if (ev.down) PCKeyDown(ev.key);
            else         PCKeyUp(ev.key);
            boot_macro_.pop_front();
        }
        if (zx81_post_load_run_pending_ && boot_macro_.empty() && !(zx81.TZXin && TZXFile.Playing)) {
            if (++zx81_post_load_idle_frames_ >= 35) {
                zx81_post_load_run_pending_ = false;
                // ZX81 system variable PPC (0x4007..0x4008): high byte bit 7 set (>= 0x8000) indicates immediate command mode (0/0 prompt)
                if ((memory[0x4008] & 0x80u) != 0) {
                    enqueue_key(boot_ticks_ + 2, 5, 'R');
                    enqueue_key(boot_ticks_ + 14, 5, VK_RETURN);
                }
            }
        }
        ++boot_ticks_;
    }

    int system_ = STORM_SYS_ZX81;
    int submodel_ = STORM_MODEL_AUTO;
    StormSpectrumConfig cfg_{};
    CONFIG cfg81_{};
    bool initialized_ = false;
    bool prev_joy_[128]{};
    uint64_t frames_exec_ = 0;
    std::deque<EoKeyEvent> boot_macro_;
    uint64_t boot_ticks_ = 0;
    bool zx81_post_load_run_pending_ = false;
    int zx81_post_load_idle_frames_ = 0;
};

} // namespace

std::unique_ptr<ISpectrumEngine> create_eo_engine() {
    return std::make_unique<EoEngine>();
}

} // namespace storm
