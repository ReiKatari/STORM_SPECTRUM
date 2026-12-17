#include "storm_engine_interface.hpp"
#include "../storm_internal.hpp"
#include <algorithm>
#include <cctype>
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
#include "emudisk.h"
#include "ipc.h"
#include "mdv.h"
#include "qimi.h"
#include "qlkeys.h"
#include "unixstuff.h"

extern int QLdone;
extern int HasPTR;
extern int getMouseX(void);
extern int getMouseY(void);
extern void setMouseXY(int x, int y);
extern void QLButton(int bnr, int press);
extern unsigned int sdl_keyrow[8];
extern int sdl_shiftstate, sdl_controlstate, sdl_altstate;
extern int ux_boot;
extern char* ux_bname;
extern void emulatorReset(void);
extern void QLSDLWritePixels(uint32_t* pixelPtr32);
extern void audioCallback(void* userdata, Uint8* stream, int len);
extern void queueKey(short m, short code, uw16 asciiChar);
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
        static char opt_romport[] = "--romport";
        static char val_tk2[] = "TK232.rom";
        static char opt_mouse[] = "--mouse";
        static char val_qimi[] = "QIMI";
        char* argv[] = {
            arg0,
            opt_skip, val_one,
            opt_ram, const_cast<char*>(ram_kb),
            opt_snd, val_snd,
            opt_spd, val_spd,
            opt_romport, val_tk2,
            opt_mouse, val_qimi,
        };

        QLdone = 0;
        if (options_parsed_) {
            emulatorOptionsRemove();
            options_parsed_ = false;
        }
        if (emulatorOptionParse(static_cast<int>(sizeof(argv) / sizeof(argv[0])), argv) != 0) {
            return false;
        }
        options_parsed_ = true;
        emulatorInit();
        QLRunInit();
        initialized_ = true;
        return memBase != nullptr;
    }

    void shutdown() override {
        if (initialized_) {
            initialized_ = false;
            QLdone = 1;
            mdv_sync();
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
        ql_turbo_mult_ = (cfg_.cpu_turbo_mhz >= 28) ? 4
                       : (cfg_.cpu_turbo_mhz >= 14) ? 2 : 1;
    }

    bool load_media(const uint8_t* data, size_t size, const std::string& filename, const std::string& ext) override {
        if (!initialized_ || !data || size == 0) return false;
        cleanup_temp_mdv();

        std::filesystem::path tmp_dir(storm::storm_resolve_writable_temp_dir(cfg_.bios_dir));
        std::string low_ext = ext;
        for (char& c : low_ext) c = static_cast<char>(std::tolower(static_cast<unsigned char>(c)));

        for (int i = 0; i < MAXDEV; ++i) {
            std::memset(&qdevs[i], 0, sizeof(EMUDEV_t));
        }
        ux_boot = 0;

        const char* ram_kb = (submodel_ == STORM_MODEL_QL_4MB) ? "4096"
                           : (submodel_ == STORM_MODEL_QL_128K) ? "128"
                           : "640";
        std::string dev_arg;
        std::string dev_arg2;
        std::string boot_dev = "flp1";
        std::string mdv_arg;

        if (low_ext == "bas") {
            std::filesystem::path bas_dir = tmp_dir / "storm_ql_bas";
            std::error_code ec;
            std::filesystem::create_directories(bas_dir, ec);
            std::filesystem::path boot_file = bas_dir / "boot";
            std::vector<uint8_t> lf_clean;
            lf_clean.reserve(size);
            size_t start_off = (size >= 3 && data[0] == 0xEF && data[1] == 0xBB && data[2] == 0xBF) ? 3u : 0u;
            for (size_t i = start_off; i < size; ++i) {
                if (data[i] == 0x1A) break; // Strip DOS EOF
                if (data[i] != '\r') lf_clean.push_back(data[i]);
            }
            if (!lf_clean.empty() && lf_clean.back() != '\n') lf_clean.push_back('\n');
            {
                std::ofstream ofs(boot_file, std::ios::binary | std::ios::trunc);
                if (!ofs) return false;
                ofs.write(reinterpret_cast<const char*>(lf_clean.data()), static_cast<std::streamsize>(lf_clean.size()));
                if (!ofs) return false;
            }
            temp_bas_file_ = boot_file.string();
            temp_bas_dir_ = bas_dir.string();
            std::string posix_dir = temp_bas_dir_;
            for (char& ch : posix_dir) if (ch == '\\') ch = '/';
            if (!posix_dir.empty() && posix_dir.back() != '/') posix_dir.push_back('/');
            dev_arg = "FLP1," + posix_dir;
            boot_dev = "flp1";
            boot_cmd_buf_ = "LRUN flp1_boot\n";
        } else if (low_ext == "img" || low_ext == "flp" || low_ext == "win") {
            std::string base = std::filesystem::path(filename).filename().string();
            if (base.empty()) base = "ql_media." + low_ext;
            std::filesystem::path img_path = tmp_dir / ("storm_ql_" + base);
            {
                std::ofstream ofs(img_path, std::ios::binary | std::ios::trunc);
                if (!ofs) return false;
                ofs.write(reinterpret_cast<const char*>(data), static_cast<std::streamsize>(size));
                if (!ofs) return false;
            }
            temp_mdv_path_ = img_path.string();
            std::string posix_img = temp_mdv_path_;
            for (char& ch : posix_img) if (ch == '\\') ch = '/';
            if (low_ext == "win") {
                dev_arg = "WIN1," + posix_img + ",qdos-fs";
                boot_dev = "win1";
            } else {
                // Mount raw QDOS floppy image on FLP1 and alias MDV1 to the same file
                // so floppy-converted microdrive packages (e.g. Psion Abacus) find mdv1_ assets cleanly
                dev_arg = "FLP1," + posix_img + ",qdos-fs";
                dev_arg2 = "MDV1," + posix_img + ",qdos-fs";
                boot_dev = "flp1";
            }
        } else {
            std::string base = std::filesystem::path(filename).filename().string();
            if (base.empty()) base = "cartridge.mdv";
            std::filesystem::path mdv_path = tmp_dir / ("storm_ql_d0_" + base);
            {
                std::ofstream ofs(mdv_path, std::ios::binary | std::ios::trunc);
                if (!ofs) return false;
                ofs.write(reinterpret_cast<const char*>(data), static_cast<std::streamsize>(size));
                if (!ofs) return false;
            }
            temp_mdv_path_ = mdv_path.string();
            mdv_arg = temp_mdv_path_;
            boot_dev = "mdv1";
        }

        if (options_parsed_) {
            emulatorOptionsRemove();
            options_parsed_ = false;
        }
        std::vector<char*> argv;
        auto push_str = [](const char* s) { return const_cast<char*>(s); };
        argv.push_back(push_str("sqlux"));
        argv.push_back(push_str("--skip_boot"));
        argv.push_back(push_str("1"));
        argv.push_back(push_str("--ramsize"));
        argv.push_back(const_cast<char*>(ram_kb));
        argv.push_back(push_str("--sound"));
        argv.push_back(push_str("8"));
        argv.push_back(push_str("--speed"));
        argv.push_back(push_str("1.0"));
        argv.push_back(push_str("--romport"));
        argv.push_back(push_str("TK232.rom"));
        argv.push_back(push_str("--mouse"));
        argv.push_back(push_str("QIMI"));
        argv.push_back(push_str("--boot_device"));
        argv.push_back(const_cast<char*>(boot_dev.c_str()));
        if (!dev_arg.empty()) {
            argv.push_back(push_str("--device"));
            argv.push_back(const_cast<char*>(dev_arg.c_str()));
        }
        if (!dev_arg2.empty()) {
            argv.push_back(push_str("--device"));
            argv.push_back(const_cast<char*>(dev_arg2.c_str()));
        }
        if (!mdv_arg.empty()) {
            argv.push_back(push_str("--mdv1"));
            argv.push_back(const_cast<char*>(mdv_arg.c_str()));
        }
        if (emulatorOptionParse(static_cast<int>(argv.size()), argv.data()) != 0) {
            return false;
        }
        options_parsed_ = true;
        if (!mdv_arg.empty()) {
            mdv_load(0, mdv_arg.c_str());
        } else {
            mdv_unload(0);
        }
        // Avoid double-executing flp1_boot: ROM already auto-runs boot via --boot_device
        ux_boot = 0;
        emulatorReset();
        QLRunInit();
        auto_boot_f1_pending_ = false;
        auto_boot_f1_frames_ = 0;

        if (cfg_.tape_fast_load != 0) {
            const bool is_mdv = !mdv_arg.empty();
            const int max_boot_frames = is_mdv ? 2800 : (low_ext == "bas" ? 380 : 200);
            int idle_after_mdv = 0;
            bool saw_mdv_active = false;
            for (int f = 0; f < max_boot_frames; ++f) {
                int guard = 2000;
                while (--guard > 0) {
                    if (QLRunStep()) {
                        QLRunTick();
                        break;
                    }
                }
                ++frames_exec_;
                if (is_mdv) {
                    if (mdv_is_selected()) {
                        saw_mdv_active = true;
                        idle_after_mdv = 0;
                    } else if (saw_mdv_active) {
                        if (++idle_after_mdv >= 75) break;
                    } else if (f >= 260) {
                        break;
                    }
                }
            }
        }
        return true;
    }

    bool insert_disk(int drive, const uint8_t* data, size_t size, const std::string& filename) override {
        if (!initialized_ || !data || size == 0) return false;
        cleanup_temp_mdv();
        std::string base = std::filesystem::path(filename).filename().string();
        if (base.empty()) base = "cartridge.mdv";
        auto tmp = std::filesystem::path(storm::storm_resolve_writable_temp_dir(cfg_.bios_dir)) /
                   ("storm_ql_d" + std::to_string(drive) + "_" + base);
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
        if (!initialized_ || (port != 0 && port != 1)) return;
        if (port == 1) {
            const uint32_t diff = mask ^ prev_joy_p2_mask_;
            if (diff == 0) return;
            prev_joy_p2_mask_ = mask;
            if (diff & STORM_JOY_UP)    set_key(STORM_VKEY_W, (mask & STORM_JOY_UP) != 0);
            if (diff & STORM_JOY_DOWN)  set_key(STORM_VKEY_S, (mask & STORM_JOY_DOWN) != 0);
            if (diff & STORM_JOY_LEFT)  set_key(STORM_VKEY_A, (mask & STORM_JOY_LEFT) != 0);
            if (diff & STORM_JOY_RIGHT) set_key(STORM_VKEY_D, (mask & STORM_JOY_RIGHT) != 0);
            if (diff & STORM_JOY_FIRE1) set_key(STORM_VKEY_TAB, (mask & STORM_JOY_FIRE1) != 0);
            if (diff & STORM_JOY_FIRE2) set_key(STORM_VKEY_F1, (mask & STORM_JOY_FIRE2) != 0);
            if (diff & STORM_JOY_FIRE3) set_key(STORM_VKEY_F2, (mask & STORM_JOY_FIRE3) != 0);
            return;
        }
        const uint32_t diff = mask ^ prev_joy_mask_;
        if (diff == 0) return;
        prev_joy_mask_ = mask;
        if (diff & STORM_JOY_UP)    set_key(STORM_VKEY_UP, (mask & STORM_JOY_UP) != 0);
        if (diff & STORM_JOY_DOWN)  set_key(STORM_VKEY_DOWN, (mask & STORM_JOY_DOWN) != 0);
        if (diff & STORM_JOY_LEFT)  set_key(STORM_VKEY_LEFT, (mask & STORM_JOY_LEFT) != 0);
        if (diff & STORM_JOY_RIGHT) set_key(STORM_VKEY_RIGHT, (mask & STORM_JOY_RIGHT) != 0);
        if (diff & STORM_JOY_FIRE1) set_key(STORM_VKEY_SPACE, (mask & STORM_JOY_FIRE1) != 0);
        if (diff & STORM_JOY_FIRE2) set_key(STORM_VKEY_ENTER, (mask & STORM_JOY_FIRE2) != 0);
        if (diff & STORM_JOY_FIRE3) set_key(STORM_VKEY_ESC, (mask & STORM_JOY_FIRE3) != 0);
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
        if (pressed && !ipc_lle_active()) {
            short mod = static_cast<short>((sdl_altstate ? 1 : 0) |
                                           (sdl_controlstate ? 2 : 0) |
                                           (sdl_shiftstate ? 4 : 0));
            if (code & QL_CTRL) mod |= 2;
            short ascii = 0;
            if (vkey >= STORM_VKEY_0 && vkey <= STORM_VKEY_9) ascii = static_cast<short>('0' + (vkey - STORM_VKEY_0));
            else if (vkey >= STORM_VKEY_A && vkey <= STORM_VKEY_Z) ascii = static_cast<short>((sdl_shiftstate ? 'A' : 'a') + (vkey - STORM_VKEY_A));
            else if (vkey == STORM_VKEY_SPACE) ascii = ' ';
            else if (vkey == STORM_VKEY_ENTER) ascii = 10;
            else if (vkey == STORM_VKEY_ESC || vkey == STORM_VKEY_BREAK) ascii = 27;
            queueKey(mod, static_cast<short>(c), ascii);
        }
        if (ipc_lle_active()) ipc_lle_key(c, pressed ? 1 : 0);
    }

    void set_mouse_delta(int dx, int dy, uint32_t buttons) override {
        if (!initialized_) return;
        if (qimi_mapped) {
            if (dx != 0 || dy != 0) qimi_move(dx, dy);
            qimi_buttons(static_cast<int>(buttons & 3u));
        }
        if (HasPTR) {
            int max_x = (qlscreen.xres > 1) ? (qlscreen.xres - 1) : 511;
            int max_y = (qlscreen.yres > 1) ? (qlscreen.yres - 1) : 255;
            if (dx != 0 || dy != 0) {
                int nx = std::clamp(getMouseX() + dx, 1, max_x);
                int ny = std::clamp(getMouseY() + dy, 1, max_y);
                setMouseXY(nx, ny);
            }
            const uint32_t bdiff = buttons ^ prev_mouse_buttons_;
            if (bdiff & 1u) QLButton(1, (buttons & 1u) ? 1 : 0);
            if (bdiff & 2u) QLButton(2, (buttons & 2u) ? 1 : 0);
            if (bdiff & 4u) QLButton(3, (buttons & 4u) ? 1 : 0);
        }
        prev_mouse_buttons_ = buttons;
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
        int burst = ql_turbo_mult_;
        if (cfg_.tape_fast_load != 0 && mdv_is_selected()) {
            burst = std::max(burst, 12);
        }
        for (int step = 0; step < burst; ++step) {
            int guard = 2000;
            while (--guard > 0) {
                if (QLRunStep()) {
                    QLRunTick();
                    break;
                }
            }
            ++frames_exec_;
            if (step + 1 < burst && burst > ql_turbo_mult_ && !mdv_is_selected()) {
                break;
            }
        }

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
        out_state.clear();
        auto push_pod = [&](const auto& v) {
            const uint8_t* p = reinterpret_cast<const uint8_t*>(&v);
            out_state.insert(out_state.end(), p, p + sizeof(v));
        };
        const uint32_t magic = 0x4C515453u; // 'STQL'
        const uint32_t ver = 1u;
        const uint32_t mem_sz = std::min<uint32_t>(static_cast<uint32_t>(RTOP), 4u * 1024u * 1024u);
        const uintptr_t pc_diff = (reinterpret_cast<uintptr_t>(pc) >= reinterpret_cast<uintptr_t>(memBase))
            ? (reinterpret_cast<uintptr_t>(pc) - reinterpret_cast<uintptr_t>(memBase))
            : 0u;
        const uint32_t pc_off = static_cast<uint32_t>(pc_diff);

        push_pod(magic);
        push_pod(ver);
        push_pod(mem_sz);
        push_pod(pc_off);
        const uint8_t* reg_p = reinterpret_cast<const uint8_t*>(reg);
        out_state.insert(out_state.end(), reg_p, reg_p + sizeof(reg));
        push_pod(usp);
        push_pod(ssp);
        push_pod(code);
        push_pod(nInst);
        push_pod(trace);
        push_pod(supervisor);
        push_pod(xflag);
        push_pod(negative);
        push_pod(zero);
        push_pod(overflow);
        push_pod(carry);
        push_pod(iMask);
        push_pod(stopped);
        const char pend_irq = pendingInterrupt;
        const Cond ex_flag = extraFlag;
        const w8 the_int = theInt;
        push_pod(pend_irq);
        push_pod(ex_flag);
        push_pod(the_int);
        push_pod(dispScreen);
        push_pod(dispMode);
        push_pod(ql_sysvars);
        push_pod(qlscreen.xres);
        push_pod(qlscreen.yres);
        push_pod(qlscreen.linel);
        push_pod(qlscreen.qm_lo);
        push_pod(qlscreen.qm_hi);
        push_pod(qlscreen.qm_len);
        const uint8_t* m = reinterpret_cast<const uint8_t*>(memBase);
        out_state.insert(out_state.end(), m, m + mem_sz);
        return true;
    }

    bool load_state(const uint8_t* data, size_t size) override {
        if (!initialized_ || !memBase || !data || size < 128) return false;
        size_t pos = 0;
        auto pop_pod = [&](auto& v) -> bool {
            if (pos + sizeof(v) > size) return false;
            std::memcpy(&v, data + pos, sizeof(v));
            pos += sizeof(v);
            return true;
        };
        uint32_t magic = 0, ver = 0, mem_sz = 0, pc_off = 0;
        if (!pop_pod(magic) || magic != 0x4C515453u) return false;
        if (!pop_pod(ver) || ver != 1u) return false;
        if (!pop_pod(mem_sz) || !pop_pod(pc_off)) return false;
        if (mem_sz == 0 || mem_sz > static_cast<uint32_t>(RTOP) || pc_off >= mem_sz) return false;
        if (pos + sizeof(reg) > size) return false;
        std::memcpy(reg, data + pos, sizeof(reg));
        pos += sizeof(reg);
        char pend_irq = 0;
        Cond ex_flag = 0;
        w8 the_int = 0;
        if (!pop_pod(usp) || !pop_pod(ssp) || !pop_pod(code) || !pop_pod(nInst) ||
            !pop_pod(trace) || !pop_pod(supervisor) || !pop_pod(xflag) || !pop_pod(negative) ||
            !pop_pod(zero) || !pop_pod(overflow) || !pop_pod(carry) || !pop_pod(iMask) ||
            !pop_pod(stopped) || !pop_pod(pend_irq) || !pop_pod(ex_flag) || !pop_pod(the_int) ||
            !pop_pod(dispScreen) || !pop_pod(dispMode) || !pop_pod(ql_sysvars) ||
            !pop_pod(qlscreen.xres) || !pop_pod(qlscreen.yres) || !pop_pod(qlscreen.linel) ||
            !pop_pod(qlscreen.qm_lo) || !pop_pod(qlscreen.qm_hi) || !pop_pod(qlscreen.qm_len)) {
            return false;
        }
        if (pos + mem_sz > size) return false;
        std::memcpy(memBase, data + pos, mem_sz);
        pc = reinterpret_cast<uw16*>(reinterpret_cast<uint8_t*>(memBase) + pc_off);
        pendingInterrupt = pend_irq;
        extraFlag = ex_flag;
        theInt = the_int;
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
        out.mode = STORM_JIT_INTERPRETER;
        out.native_jit_active = 0;
        out.jit_supported_by_engine = 0;
        out.compiled_blocks = 0;
        out.cache_hits = 0;
        out.estimated_mhz = 7.5f * static_cast<float>(ql_turbo_mult_);
    }

private:
    void cleanup_temp_mdv() {
        std::error_code ec;
        if (!temp_mdv_path_.empty()) {
            std::filesystem::remove(temp_mdv_path_, ec);
            temp_mdv_path_.clear();
        }
        if (!temp_mdv2_path_.empty()) {
            std::filesystem::remove(temp_mdv2_path_, ec);
            temp_mdv2_path_.clear();
        }
        if (!temp_bas_file_.empty()) {
            std::filesystem::remove(temp_bas_file_, ec);
            temp_bas_file_.clear();
        }
        if (!temp_bas_dir_.empty()) {
            std::filesystem::remove(temp_bas_dir_, ec);
            temp_bas_dir_.clear();
        }
    }

    int system_ = STORM_SYS_SINCLAIR_QL;
    int submodel_ = STORM_MODEL_QL_640K;
    StormSpectrumConfig cfg_{};
    bool initialized_ = false;
    bool options_parsed_ = false;
    std::string temp_mdv_path_;
    std::string temp_mdv2_path_;
    std::string temp_bas_file_;
    std::string temp_bas_dir_;
    std::string boot_cmd_buf_;
    uint64_t frames_exec_ = 0;
    uint32_t prev_joy_mask_ = 0;
    uint32_t prev_joy_p2_mask_ = 0;
    uint32_t prev_mouse_buttons_ = 0;
    int ql_turbo_mult_ = 1;
    bool auto_boot_f1_pending_ = false;
    uint64_t auto_boot_f1_frames_ = 0;
};

} // namespace

std::unique_ptr<ISpectrumEngine> create_sqlux_engine() {
    return std::make_unique<SqluxEngine>();
}

} // namespace storm
