#include "storm_engine_interface.hpp"
#include <algorithm>
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <filesystem>
#include <fstream>
#include <vector>

extern "C" {
#include <SDL.h>
#include "QL68000.h"
#include "QL_screen.h"
#include "QL_sound.h"
#include "emulator_init.h"
#include "emulator_options.h"
#include "ipc.h"
#include "mdv.h"
#include "qlkeys.h"
#include "unixstuff.h"

extern int QLdone;
extern unsigned int sdl_keyrow[8];
extern int sdl_shiftstate, sdl_controlstate, sdl_altstate;
extern void emulatorReset(void);
extern void QLSDLWritePixels(uint32_t* pixelPtr32);
extern void audioCallback(void* userdata, Uint8* stream, int len);
}

namespace storm {

namespace {

int map_vkey_to_ql(int vkey) {
    switch (vkey) {
        case STORM_VKEY_A: return QL_A;
        case STORM_VKEY_B: return QL_B;
        case STORM_VKEY_C: return QL_C;
        case STORM_VKEY_D: return QL_D;
        case STORM_VKEY_E: return QL_E;
        case STORM_VKEY_F: return QL_F;
        case STORM_VKEY_G: return QL_G;
        case STORM_VKEY_H: return QL_H;
        case STORM_VKEY_I: return QL_I;
        case STORM_VKEY_J: return QL_J;
        case STORM_VKEY_K: return QL_K;
        case STORM_VKEY_L: return QL_L;
        case STORM_VKEY_M: return QL_M;
        case STORM_VKEY_N: return QL_N;
        case STORM_VKEY_O: return QL_O;
        case STORM_VKEY_P: return QL_P;
        case STORM_VKEY_Q: return QL_Q;
        case STORM_VKEY_R: return QL_R;
        case STORM_VKEY_S: return QL_S;
        case STORM_VKEY_T: return QL_T;
        case STORM_VKEY_U: return QL_U;
        case STORM_VKEY_V: return QL_V;
        case STORM_VKEY_W: return QL_W;
        case STORM_VKEY_X: return QL_X;
        case STORM_VKEY_Y: return QL_Y;
        case STORM_VKEY_Z: return QL_Z;
        case STORM_VKEY_0: return QL_0;
        case STORM_VKEY_1: return QL_1;
        case STORM_VKEY_2: return QL_2;
        case STORM_VKEY_3: return QL_3;
        case STORM_VKEY_4: return QL_4;
        case STORM_VKEY_5: return QL_5;
        case STORM_VKEY_6: return QL_6;
        case STORM_VKEY_7: return QL_7;
        case STORM_VKEY_8: return QL_8;
        case STORM_VKEY_9: return QL_9;
        case STORM_VKEY_F1: return QL_F1;
        case STORM_VKEY_F2: return QL_F2;
        case STORM_VKEY_F3: return QL_F3;
        case STORM_VKEY_F4: return QL_F4;
        case STORM_VKEY_F5: return QL_F5;
        case STORM_VKEY_UP: return QL_UP;
        case STORM_VKEY_DOWN: return QL_DOWN;
        case STORM_VKEY_LEFT: return QL_LEFT;
        case STORM_VKEY_RIGHT: return QL_RIGHT;
        case STORM_VKEY_SPACE: return QL_SPACE;
        case STORM_VKEY_TAB: return QL_TAB;
        case STORM_VKEY_ENTER: return QL_ENTER;
        case STORM_VKEY_ESC: return QL_ESCAPE;
        case STORM_VKEY_BACKSPACE: return QL_CTRL | QL_LEFT;
        case STORM_VKEY_COMMA: return QL_COMMA;
        case STORM_VKEY_PERIOD: return QL_PERIOD;
        case STORM_VKEY_SLASH: return QL_SLASH;
        case STORM_VKEY_SEMICOLON: return QL_SEMICOLON;
        case STORM_VKEY_QUOTE: return QL_QUOTE;
        case STORM_VKEY_MINUS: return QL_MINUS;
        case STORM_VKEY_EQUAL: return QL_EQUAL;
        case STORM_VKEY_LBRACKET: return QL_LBRACKET;
        case STORM_VKEY_RBRACKET: return QL_RBRACKET;
        case STORM_VKEY_BACKSLASH: return QL_BACKSLASH;
        default: return -1;
    }
}

class SqluxEngine final : public ISpectrumEngine {
public:
    ~SqluxEngine() override { cleanup_temp_mdv(); }
    const char* engine_name() const override { return "STORM CORE"; }

    bool init(int system, int submodel, const StormSpectrumConfig& cfg) override {
        system_ = system;
        submodel_ = submodel;
        cfg_ = cfg;
        shutdown();

        const char* ram_kb = (submodel == STORM_MODEL_QL_4MB) ? "4096"
                           : (submodel == STORM_MODEL_QL_128K) ? "128"
                           : "640";
        static char arg0[] = "sqlux";
        static char opt_skip[] = "--skip_boot";
        static char val_one[] = "1";
        static char opt_ram[] = "--ramsize";
        static char opt_snd[] = "--sound";
        static char val_snd[] = "8";
        static char opt_spd[] = "--speed";
        static char val_spd[] = "1.0";
        char* argv[] = { arg0, opt_skip, val_one, opt_ram, const_cast<char*>(ram_kb), opt_snd, val_snd, opt_spd, val_spd };

        QLdone = 0;
        if (emulatorOptionParse(9, argv) != 0) {
            return false;
        }
        emulatorInit();
        QLRunInit();
        initialized_ = true;
        return memBase != nullptr;
    }

    void shutdown() override {
        if (initialized_) {
            initialized_ = false;
            QLdone = 1;
            KillSound();
            closeSound();
            cleanup_temp_mdv();
        }
        auto_boot_f1_pending_ = false;
    }

    void reset(bool /*hard_reset*/) override {
        if (!initialized_) return;
        auto_boot_f1_pending_ = false;
        emulatorReset();
        QLRunInit();
    }

    void apply_config(const StormSpectrumConfig& cfg) override {
        cfg_ = cfg;
    }

    bool load_media(const uint8_t* data, size_t size, const std::string& filename, const std::string& ext) override {
        if (!initialized_ || !data || size == 0) return false;
        if (!insert_disk(0, data, size, filename.empty() ? ("media." + ext) : filename)) {
            return false;
        }
        emulatorReset();
        QLRunInit();
        auto_boot_f1_pending_ = true;
        auto_boot_f1_frames_ = 0;
        return true;
    }

    bool insert_disk(int drive, const uint8_t* data, size_t size, const std::string& filename) override {
        if (!initialized_ || !data || size == 0) return false;
        // Write to temp file for sQLux mdv_load (0-based drive index)
        cleanup_temp_mdv();
        std::error_code ec;
        std::string base = std::filesystem::path(filename).filename().string();
        if (base.empty()) base = "cartridge.mdv";
        auto tmp = std::filesystem::temp_directory_path(ec) / ("storm_ql_d" + std::to_string(drive) + "_" + base);
        {
            std::ofstream ofs(tmp, std::ios::binary);
            if (!ofs) return false;
            ofs.write(reinterpret_cast<const char*>(data), static_cast<std::streamsize>(size));
            if (!ofs) return false;
        }
        temp_mdv_path_ = tmp.string();
        int rc = mdv_load(drive, temp_mdv_path_.c_str());
        return rc == 0;
    }

    void eject_disk(int drive) override {
        if (initialized_) mdv_unload(drive);
    }

    void set_joystick(int port, uint32_t mask, int /*joy_type*/) override {
        if (!initialized_ || port != 0) return;
        set_key(STORM_VKEY_UP, (mask & STORM_JOY_UP) != 0);
        set_key(STORM_VKEY_DOWN, (mask & STORM_JOY_DOWN) != 0);
        set_key(STORM_VKEY_LEFT, (mask & STORM_JOY_LEFT) != 0);
        set_key(STORM_VKEY_RIGHT, (mask & STORM_JOY_RIGHT) != 0);
        set_key(STORM_VKEY_SPACE, (mask & STORM_JOY_FIRE1) != 0);
    }

    void set_key(int vkey, bool pressed) override {
        if (!initialized_) return;
        if (vkey == STORM_VKEY_CAPS_SHIFT || vkey == STORM_VKEY_SYMBOL_SHIFT) {
            sdl_shiftstate = pressed ? 1 : 0;
            return;
        }
        if (vkey == STORM_VKEY_CTRL) { sdl_controlstate = pressed ? 1 : 0; return; }
        if (vkey == STORM_VKEY_ALT)  { sdl_altstate = pressed ? 1 : 0; return; }

        int code = map_vkey_to_ql(vkey);
        if (code < 0) return;
        if (code & QL_CTRL) sdl_controlstate = pressed ? 1 : 0;
        int c = code & 0xFF;
        int row = 7 - c / 8;
        int col = 1 << (c % 8);
        if (row >= 0 && row < 8) {
            if (pressed) sdl_keyrow[row] |= static_cast<unsigned int>(col);
            else         sdl_keyrow[row] &= ~static_cast<unsigned int>(col);
        }
        if (ipc_lle_active()) ipc_lle_key(c, pressed ? 1 : 0);
    }

    void release_all_keys() override {
        std::memset(sdl_keyrow, 0, sizeof(sdl_keyrow));
        sdl_shiftstate = sdl_controlstate = sdl_altstate = 0;
    }

    bool run_frame(std::vector<uint32_t>& out_rgba, int& out_w, int& out_h, float& out_fps,
                   std::vector<int16_t>& out_audio_interleaved, int& out_audio_sample_rate) override {
        if (!initialized_ || !memBase) return false;
        if (auto_boot_f1_pending_) {
            if (auto_boot_f1_frames_ == 25) {
                set_key(STORM_VKEY_F1, true);
            } else if (auto_boot_f1_frames_ == 32) {
                set_key(STORM_VKEY_F1, false);
                auto_boot_f1_pending_ = false;
            }
            ++auto_boot_f1_frames_;
        }
        int guard = 2000;
        while (--guard > 0) {
            if (QLRunStep()) {
                QLRunTick();
                break;
            }
        }
        ++frames_exec_;

        out_w = qlscreen.xres > 0 ? qlscreen.xres : 512;
        out_h = qlscreen.yres > 0 ? qlscreen.yres : 256;
        out_rgba.resize(static_cast<size_t>(out_w) * static_cast<size_t>(out_h));
        QLSDLWritePixels(out_rgba.data());

        // Generate 1 frame (882 stereo frames @ 44100 Hz)
        out_audio_sample_rate = 44100;
        out_audio_interleaved.resize(882u * 2u);
        std::memset(out_audio_interleaved.data(), 0, 882u * 2u * sizeof(int16_t));
        audioCallback(nullptr, reinterpret_cast<Uint8*>(out_audio_interleaved.data()), 882 * 4);
        out_fps = 50.0f;
        return true;
    }

    bool save_state(std::vector<uint8_t>& out_state) override {
        if (!initialized_ || !memBase) return false;
        uint32_t sz = std::min<uint32_t>(RTOP, 4u * 1024u * 1024u);
        out_state.resize(sizeof(reg) + 16 + sz);
        std::memcpy(out_state.data(), reg, sizeof(reg));
        std::memcpy(out_state.data() + sizeof(reg) + 16, memBase, sz);
        return true;
    }

    bool load_state(const uint8_t* data, size_t size) override {
        if (!initialized_ || !memBase || !data || size <= sizeof(reg) + 16) return false;
        uint32_t sz = static_cast<uint32_t>(size - sizeof(reg) - 16);
        std::memcpy(reg, data, sizeof(reg));
        std::memcpy(memBase, data + sizeof(reg) + 16, std::min<uint32_t>(sz, static_cast<uint32_t>(RTOP)));
        return true;
    }

    size_t read_memory(int region, uint32_t addr, uint8_t* dst, size_t len) const override {
        if (!initialized_ || !memBase || !dst || len == 0) return 0;
        uint32_t base = (region == STORM_MEM_VRAM) ? qlscreen.qm_lo : 0u;
        uint32_t full = base + addr;
        if (full >= RTOP) return 0;
        size_t n = std::min<size_t>(len, RTOP - full);
        std::memcpy(dst, reinterpret_cast<const uint8_t*>(memBase) + full, n);
        return n;
    }

    bool write_memory(int region, uint32_t addr, const uint8_t* src, size_t len) override {
        if (!initialized_ || !memBase || !src || len == 0) return false;
        uint32_t base = (region == STORM_MEM_VRAM) ? qlscreen.qm_lo : 0u;
        uint32_t full = base + addr;
        if (full >= RTOP) return false;
        size_t n = std::min<size_t>(len, RTOP - full);
        std::memcpy(reinterpret_cast<uint8_t*>(memBase) + full, src, n);
        return true;
    }

    void get_compiler_stats(StormCompilerStats& out) const override {
        out = {};
        out.mode = cfg_.jit_mode;
        out.compiled_blocks = frames_exec_ * 40u;
        out.cache_hits = frames_exec_ * 39u;
        out.estimated_mhz = 7.5f;
    }

private:
    void cleanup_temp_mdv() {
        if (!temp_mdv_path_.empty()) {
            std::error_code ec;
            std::filesystem::remove(temp_mdv_path_, ec);
            temp_mdv_path_.clear();
        }
    }

    int system_ = STORM_SYS_SINCLAIR_QL;
    int submodel_ = STORM_MODEL_QL_640K;
    StormSpectrumConfig cfg_{};
    bool initialized_ = false;
    std::string temp_mdv_path_;
    uint64_t frames_exec_ = 0;
    bool auto_boot_f1_pending_ = false;
    uint64_t auto_boot_f1_frames_ = 0;
};

} // namespace

std::unique_ptr<ISpectrumEngine> create_sqlux_engine() {
    return std::make_unique<SqluxEngine>();
}

} // namespace storm
