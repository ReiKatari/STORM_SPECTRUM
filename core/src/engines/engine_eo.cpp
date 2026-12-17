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
        zx81_load_macro_armed_ = false;
        zx81_post_load_run_pending_ = false;
        zx81_post_load_idle_frames_ = 0;
        ace_post_load_exec_pending_ = false;
        ace_post_load_idle_frames_ = 0;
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
        // Auto-upgrade 1K ZX80/ZX81 RAM pack to 16K when media exceeds 1K so 16K games never crash on 1K submodel
        if ((system_ == STORM_SYS_ZX81 || system_ == STORM_SYS_ZX80) && cfg81_.RamPack == RAMPACKNONE && size > 1024u) {
            cfg81_.RamPack = RAMPACK16;
        }
        eo_init(&cfg81_);
        boot_macro_.clear();
        boot_ticks_ = 0;
        zx81_load_macro_armed_ = false;
        zx81_post_load_run_pending_ = false;
        zx81_post_load_idle_frames_ = 0;
        ace_post_load_exec_pending_ = false;
        ace_post_load_idle_frames_ = 0;
        TZXFile.FlashLoad = (cfg_.tape_fast_load != 0);

        if (ext == "o" || ext == "80") {
            // ZX80 raw memory image starts at 0x4000 (snapshot at end of ROM LOAD: JP 0x0283)
            std::memset(memory + 0x4000, 0, 65536u - 0x4000u);
            size_t cpy = std::min<size_t>(size, 16384u);
            std::memcpy(memory + 0x4000, data, cpy);
            z80.pc.w = 0x0283;
            z80.sp.w = 0x7FFC;
            z80.iy.w = 0x4000;
            z80.i = 0x0E;
            z80.im = 1;
            z80.iff1 = 0;
            z80.iff2 = 0;
            z80.halted = 0;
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
                fast_step_eo(24);
            }
            return true;
        }
        if (ext == "ace") {
            if (size >= 7 && std::memcmp(data, "ZXTape!", 7) == 0 && TZXFile.LoadFile(data, size, false)) {
                zx81.TZXin = 1;
                schedule_ace_load_macro(extract_ace_tape_word());
                ace_post_load_exec_pending_ = true;
                if (cfg_.tape_fast_load != 0) {
                    fast_step_eo(400);
                }
                return true;
            }
            // Genuine EightyOne RLE-compressed .ace snapshot (matches snap.c load_snap_ace)
            if (load_ace_snapshot_mem(data, size)) {
                zx81.TZXin = 0;
                launch_ace_snapshot_game();
                return true;
            }
            return false;
        }
        // .tzx / .t81 / .tap
        zx81.TZXin = 1;
        if (TZXFile.LoadFile(data, size, false)) {
            if (system_ == STORM_SYS_JUPITER_ACE) {
                // NEVER route Jupiter Ace tapes to ZX81 J"" macro!
                schedule_ace_load_macro(extract_ace_tape_word());
                ace_post_load_exec_pending_ = true;
                if (cfg_.tape_fast_load != 0) {
                    fast_step_eo(450);
                }
            } else if (system_ == STORM_SYS_ZX80) {
                schedule_zx80_load_macro();
                if (cfg_.tape_fast_load != 0) {
                    fast_step_eo(450);
                }
            } else {
                // Arm ROM-PC-readiness ZX81 LOAD "" macro instead of blind frame counter
                zx81_load_macro_armed_ = true;
                zx81_post_load_run_pending_ = true;
                zx81_post_load_idle_frames_ = 0;
                if (cfg_.tape_fast_load != 0) {
                    fast_step_eo(700);
                }
            }
            return true;
        }
        if (system_ == STORM_SYS_JUPITER_ACE) {
            return false;
        }
        zx81.TZXin = 0;
        eo_loadp(data, size);
        return true;
    }

    bool insert_disk(int, const uint8_t*, size_t, const std::string&) override { return false; }
    void eject_disk(int) override {}

    void set_joystick(int port, uint32_t mask, int joy_type) override {
        if (!initialized_ || (port != 0 && port != 1)) return;
        auto& prev = prev_joy_p_[port];
        auto sync_key = [&](uint32_t bit, WORD key) {
            bool down = (mask & bit) != 0;
            if (down != prev[bit]) {
                prev[bit] = down;
                if (down) PCKeyDown(key);
                else      PCKeyUp(key);
            }
        };
        if (port == 1) {
            sync_key(STORM_JOY_LEFT, '1');
            sync_key(STORM_JOY_RIGHT, '2');
            sync_key(STORM_JOY_DOWN, '3');
            sync_key(STORM_JOY_UP, '4');
            sync_key(STORM_JOY_FIRE1, '5');
            sync_key(STORM_JOY_FIRE2, '0');
            return;
        }
        WORD k_left = '5', k_down = '6', k_up = '7', k_right = '8';
        WORD k_f1 = '0', k_f2 = 'M', k_f3 = VK_RETURN;
        if (system_ == STORM_SYS_JUPITER_ACE) {
            k_f1 = VK_SPACE;
            k_f2 = '0';
        }
        if (joy_type == STORM_JOY_TYPE_SINCLAIR_1) {
            k_left = '6'; k_right = '7'; k_down = '8'; k_up = '9'; k_f1 = '0';
        } else if (joy_type == STORM_JOY_TYPE_SINCLAIR_2) {
            k_left = '1'; k_right = '2'; k_down = '3'; k_up = '4'; k_f1 = '5';
        } else if (joy_type == STORM_JOY_TYPE_FULLER) {
            k_left = 'O'; k_right = 'P'; k_up = 'Q'; k_down = 'A';
        }
        // Note: NEVER bind FIRE2 to VK_SPACE on ZX81 (SPACE = BREAK, causing D/xxxx crash!)
        sync_key(STORM_JOY_LEFT, k_left);
        sync_key(STORM_JOY_DOWN, k_down);
        sync_key(STORM_JOY_UP, k_up);
        sync_key(STORM_JOY_RIGHT, k_right);
        sync_key(STORM_JOY_FIRE1, k_f1);
        sync_key(STORM_JOY_FIRE2, k_f2);
        sync_key(STORM_JOY_FIRE3, k_f3);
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
    bool tape_rewind() override { if (!initialized_) return false; TZXFile.CurBlock = 0; TZXFile.Start(); return true; }
    bool tape_select_block(int idx) override {
        if (!initialized_ || !zx81.TZXin || idx < 0 || idx >= TZXFile.Blocks) return false;
        TZXFile.CurBlock = idx;
        return true;
    }
    void tape_get_status(StormTapeStatus& out) const override {
        out = {};
        out.present = zx81.TZXin ? 1 : 0;
        out.playing = (zx81.TZXin && TZXFile.Playing) ? 1 : 0;
        out.current_block = TZXFile.CurBlock;
        out.total_blocks = TZXFile.Blocks;
        if (zx81.TZXin && TZXFile.CurBlock >= 0 && TZXFile.CurBlock < TZXFile.Blocks) {
            AnsiString nm = TZXFile.GetBlockName(TZXFile.CurBlock);
            std::snprintf(out.current_block_name, sizeof(out.current_block_name), "%s", nm.c_str());
        }
    }

    void get_compiler_stats(StormCompilerStats& out) const override {
        out = {};
        out.mode = STORM_JIT_INTERPRETER;
        out.native_jit_active = 0;
        out.jit_supported_by_engine = 0;
        out.compiled_blocks = 0;
        out.cache_hits = 0;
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
            if (i > 20 && boot_macro_.empty() && !(zx81.TZXin && TZXFile.Playing) &&
                !zx81_load_macro_armed_ && !zx81_post_load_run_pending_ && !ace_post_load_exec_pending_) {
                break;
            }
        }
    }

    bool load_ace_snapshot_mem(const uint8_t* data, size_t size) {
        if (!data || size < 16) return false;
        // CRITICAL: ace_initialise() fills memory[] with myrandom(255). Zero 0x2000..0xFFFF first
        // so stack space above the RLE stream end (e.g. SP=0xBFFE when stream ends at 0x8000) is clean!
        std::memset(memory + 0x2000, 0, 65536u - 0x2000u);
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
        if (zx81.RAMTOP <= 0) zx81.RAMTOP = 65535;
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
        z80.im   = memory[rp] & 3u; rp += 4;
        z80.iff1 = memory[rp] & 1u; rp += 4;
        z80.iff2 = memory[rp] & 1u; rp += 4;
        z80.i    = memory[rp]; rp += 4;
        z80.r    = memory[rp];
        z80.r7   = static_cast<uint8_t>(z80.r & 0x80u);
        z80.halted = 0;
        if (static_cast<int>(z80.sp.w) > zx81.RAMTOP) {
            zx81.RAMTOP = static_cast<int>(z80.sp.w | 0x0FFFu);
        }
        // Many .ace snapshots (e.g. Casse Briques, Champs de Mines) have RAMTOP=0xC000, SP=0xBFFE,
        // PC=0x059B (Forth input prompt), yet their RLE stream ends at 0x8000 leaving [SP]=0x0000.
        // On a real Jupiter Ace at PC=0x059B, [SP] holds 0x04F7 (Forth QUIT loop return frame).
        if (memptr <= static_cast<int>(z80.sp.w) &&
            z80.sp.w >= 0x3C00u && z80.sp.w <= 0xFFFEu &&
            memory[z80.sp.w] == 0x00u && memory[z80.sp.w + 1u] == 0x00u &&
            z80.pc.w >= 0x0590u && z80.pc.w <= 0x05A5u) {
            memory[z80.sp.w] = 0xF7u;
            memory[z80.sp.w + 1u] = 0x04u;
        }
        acelatch = 7;
        std::memset(acecolour, 7, sizeof(acecolour));
        return true;
    }

    static std::string to_upper_ascii(const std::string& s) {
        std::string r = s;
        for (char& c : r) {
            if (c >= 'a' && c <= 'z') c = static_cast<char>(c - 'a' + 'A');
        }
        return r;
    }

    std::vector<std::string> collect_ace_user_words() const {
        std::vector<std::string> words;
        uint16_t lfa = static_cast<uint16_t>(memory[0x3C4C] | (memory[0x3C4D] << 8));
        for (int guard = 0; guard < 128 && lfa >= 0x3C50u && lfa < 0xF000u; ++guard) {
            uint8_t nl = memory[lfa] & 0x3Fu;
            if (nl == 0 || nl > 24 || lfa < static_cast<uint16_t>(4u + nl)) break;
            std::string w;
            bool ok = true;
            for (int k = 0; k < nl; ++k) {
                uint8_t ch = memory[lfa - 4u - nl + k] & 0x7Fu;
                if (ch < 0x21 || ch > 0x7E) { ok = false; break; }
                w.push_back(static_cast<char>(ch));
            }
            if (ok && !w.empty() && w != "FORTH") {
                words.push_back(w);
            }
            uint16_t next_lfa = static_cast<uint16_t>(memory[lfa - 2u] | (memory[lfa - 1u] << 8));
            if (next_lfa == 0 || next_lfa >= lfa) break;
            lfa = next_lfa;
        }
        return words;
    }

    std::string pick_ace_entry_word(const std::vector<std::string>& words) const {
        if (words.empty()) return {};
        static const char* kPreferred[] = { "JEU", "PLAY", "RUN", "START", "GAME", "GO", "MAIN", "BEGIN" };
        for (const char* pref : kPreferred) {
            for (const auto& w : words) {
                if (to_upper_ascii(w) == pref) return w;
            }
        }
        // Standard Forth convention: top (most recently defined) multi-char word is the entry point
        for (const auto& w : words) {
            if (w.size() >= 2) return w;
        }
        return words.front();
    }

    std::string extract_ace_tape_word() const {
        if (TZXFile.Blocks <= 0) return {};
        const unsigned char* blk = TZXFile.GetBlockData(0);
        if (!blk) return {};
        // Jupiter Ace tape header block: byte 0 = 0x00 (dict), bytes 1..10 = space-padded word/filename
        if (blk[0] == 0x00u) {
            std::string name;
            for (int i = 1; i <= 10; ++i) {
                char c = static_cast<char>(blk[i] & 0x7Fu);
                if (c >= 0x21 && c <= 0x7E) name.push_back(c);
                else if (c == ' ' && !name.empty()) break;
            }
            return name;
        }
        return {};
    }

    void enqueue_ace_string(uint64_t& f, const std::string& text) {
        // Jupiter Ace: unshifted letters are lowercase, VK_SHIFT + letter is uppercase (unless CAPS LOCK).
        // Check Jupiter Ace FLAGS at 0x3C28 bit 3 (0x08 = CAPS LOCK).
        const bool caps_on = (memory[0x3C28] & 0x08u) != 0;
        for (char c : text) {
            if (c == ' ') {
                enqueue_key(f, 3, VK_SPACE);
                f += 6;
            } else if (c == '\n' || c == '\r') {
                enqueue_key(f, 4, VK_RETURN);
                f += 8;
            } else if (c >= '0' && c <= '9') {
                enqueue_key(f, 3, static_cast<WORD>(c));
                f += 6;
            } else if (c >= 'A' && c <= 'Z') {
                if (caps_on) {
                    enqueue_key(f, 3, static_cast<WORD>(c));
                    f += 6;
                } else {
                    enqueue_shifted_key(f, 4, static_cast<WORD>(c));
                    f += 8;
                }
            } else if (c >= 'a' && c <= 'z') {
                WORD up = static_cast<WORD>(c - 'a' + 'A');
                if (caps_on) {
                    enqueue_shifted_key(f, 4, up);
                    f += 8;
                } else {
                    enqueue_key(f, 3, up);
                    f += 6;
                }
            }
        }
    }

    void launch_ace_snapshot_game() {
        auto dict_words = collect_ace_user_words();
        // Inspect Jupiter Ace bottom input line (row 23 at 0x26E0..0x26FF).
        // Many French/EU .ace snapshots (e.g. Casse Briques "3 jeu", Champs de Mines "9 jeu")
        // have a pre-typed launch command on row 23 with mismatched letter case ("jeu" vs "JEU")!
        int col = 1;
        bool has_cmd = false;
        while (col < 31) {
            uint8_t raw = memory[0x26E0 + col];
            if (raw == 0x97u || raw == 0x00u) break; // cursor marker
            char ch = static_cast<char>(raw & 0x7Fu);
            if (ch == ' ') { ++col; continue; }
            has_cmd = true;
            int start = col;
            std::string tok;
            while (col < 31) {
                uint8_t r2 = memory[0x26E0 + col];
                if (r2 == 0x97u || r2 == 0x00u) break;
                char c2 = static_cast<char>(r2 & 0x7Fu);
                if (c2 == ' ') break;
                tok.push_back(c2);
                ++col;
            }
            if (!tok.empty() && !dict_words.empty()) {
                bool exact = false;
                std::string matched;
                std::string tok_up = to_upper_ascii(tok);
                for (const auto& dw : dict_words) {
                    if (dw == tok) { exact = true; break; }
                    if (matched.empty() && to_upper_ascii(dw) == tok_up) matched = dw;
                }
                if (!exact && !matched.empty() && matched.size() == tok.size()) {
                    for (size_t k = 0; k < matched.size(); ++k) {
                        memory[0x26E0 + start + static_cast<int>(k)] = static_cast<uint8_t>(matched[k]);
                    }
                }
            }
        }

        if (has_cmd) {
            enqueue_key(4, 4, VK_RETURN);
            fast_step_eo(45);
        } else if (z80.pc.w >= 0x0590u && z80.pc.w <= 0x05A5u && !dict_words.empty()) {
            // Snapshot sits idle at the Forth keyboard prompt: launch its main dictionary word automatically!
            std::string entry = pick_ace_entry_word(dict_words);
            if (!entry.empty()) {
                uint64_t f = 6;
                enqueue_ace_string(f, entry + "\n");
                fast_step_eo(static_cast<int>(f + 35));
                return;
            }
            fast_step_eo(8);
        } else {
            fast_step_eo(8);
        }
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

    void schedule_zx81_load_macro_now() {
        uint64_t base = boot_ticks_ + 2;
        enqueue_key(base, 6, 'J');
        enqueue_shifted_key(base + 14, 6, 'P');
        enqueue_shifted_key(base + 28, 6, 'P');
        enqueue_key(base + 42, 6, VK_RETURN);
    }

    void schedule_ace_load_macro(const std::string& tape_word) {
        // Jupiter Ace FORTH: LOAD <name> RETURN (after boot prompt is ready around frame 30)
        // Ace ROM boots with CAPS LOCK off -> send shifted uppercase LOAD
        uint64_t f = 32;
        std::string cmd = "LOAD ";
        if (!tape_word.empty()) cmd += tape_word;
        cmd += "\n";
        for (char c : cmd) {
            if (c == ' ') {
                enqueue_key(f, 3, VK_SPACE);
                f += 6;
            } else if (c == '\n') {
                enqueue_key(f, 4, VK_RETURN);
                f += 8;
            } else if (c >= 'A' && c <= 'Z') {
                enqueue_shifted_key(f, 4, static_cast<WORD>(c));
                f += 8;
            } else if (c >= 'a' && c <= 'z') {
                enqueue_key(f, 3, static_cast<WORD>(c - 'a' + 'A'));
                f += 6;
            } else if (c >= '0' && c <= '9') {
                enqueue_key(f, 3, static_cast<WORD>(c));
                f += 6;
            }
        }
    }

    void step_boot_macro() {
        // ROM PC readiness detection for ZX81 BASIC [K] prompt (replaces blind frame-150 delay)
        if (zx81_load_macro_armed_ && boot_ticks_ >= 20) {
            const uint16_t d_file = static_cast<uint16_t>(memory[0x400C] | (memory[0x400D] << 8));
            const bool rom_ready = (z80.pc.w == 0x02BBu || z80.pc.w == 0x0F4Bu ||
                                    (z80.pc.w >= 0x0207u && z80.pc.w <= 0x02DEu &&
                                     memory[0x4000] == 0xFFu && d_file >= 0x407Du && d_file < 0x8000u));
            if (rom_ready || boot_ticks_ >= 165) {
                zx81_load_macro_armed_ = false;
                schedule_zx81_load_macro_now();
            }
        }
        while (!boot_macro_.empty() && boot_macro_.front().frame <= boot_ticks_) {
            const auto& ev = boot_macro_.front();
            if (ev.down) PCKeyDown(ev.key);
            else         PCKeyUp(ev.key);
            boot_macro_.pop_front();
        }
        if (zx81_post_load_run_pending_ && !zx81_load_macro_armed_ && boot_macro_.empty() && !(zx81.TZXin && TZXFile.Playing)) {
            if (++zx81_post_load_idle_frames_ >= 35) {
                zx81_post_load_run_pending_ = false;
                // ZX81 system variable PPC (0x4007..0x4008): high byte bit 7 set (>= 0x8000) indicates immediate command mode (0/0 prompt)
                if ((memory[0x4008] & 0x80u) != 0) {
                    enqueue_key(boot_ticks_ + 2, 5, 'R');
                    enqueue_key(boot_ticks_ + 14, 5, VK_RETURN);
                }
            }
        }
        if (ace_post_load_exec_pending_ && boot_macro_.empty() && !(zx81.TZXin && TZXFile.Playing)) {
            if (++ace_post_load_idle_frames_ >= 30) {
                ace_post_load_exec_pending_ = false;
                auto words = collect_ace_user_words();
                std::string entry = pick_ace_entry_word(words);
                if (!entry.empty()) {
                    uint64_t f = boot_ticks_ + 4;
                    enqueue_ace_string(f, entry + "\n");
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
    bool prev_joy_p_[2][128]{};
    uint64_t frames_exec_ = 0;
    std::deque<EoKeyEvent> boot_macro_;
    uint64_t boot_ticks_ = 0;
    bool zx81_load_macro_armed_ = false;
    bool zx81_post_load_run_pending_ = false;
    int zx81_post_load_idle_frames_ = 0;
    bool ace_post_load_exec_pending_ = false;
    int ace_post_load_idle_frames_ = 0;
};

} // namespace

std::unique_ptr<ISpectrumEngine> create_eo_engine() {
    return std::make_unique<EoEngine>();
}

} // namespace storm
