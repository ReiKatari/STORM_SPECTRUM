#include "storm_engine_interface.hpp"
#include "../storm_internal.hpp"
#include "SimCoupe.h"
#include "CPU.h"
#include "Drive.h"
#include "Events.h"
#include "Frame.h"
#include "Keyboard.h"
#include "Main.h"
#include "Memory.h"
#include "Options.h"
#include "SAMIO.h"
#include "Sound.h"
#include "Tape.h"
#include "UI.h"
#include "Video.h"

#include <algorithm>
#include <cstring>
#include <filesystem>
#include <fstream>
#include <string>
#include <vector>

namespace storm::simcoupe_bridge {
extern std::vector<uint32_t> g_rgba;
extern int g_width;
extern int g_height;
extern std::vector<int16_t> g_audio;
} // namespace storm::simcoupe_bridge

namespace storm {

namespace {

int map_vkey_to_sim(int vkey) {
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
        case STORM_VKEY_ENTER: return HK_RETURN;
        case STORM_VKEY_SPACE: return HK_SPACE;
        case STORM_VKEY_CAPS_SHIFT: return HK_LSHIFT;
        case STORM_VKEY_SYMBOL_SHIFT: return HK_RCTRL;
        case STORM_VKEY_BACKSPACE: return HK_BACKSPACE;
        case STORM_VKEY_UP: return HK_UP;
        case STORM_VKEY_DOWN: return HK_DOWN;
        case STORM_VKEY_LEFT: return HK_LEFT;
        case STORM_VKEY_RIGHT: return HK_RIGHT;
        case STORM_VKEY_ESC: return HK_ESC;
        case STORM_VKEY_TAB: return HK_TAB;
        case STORM_VKEY_F1: return HK_F1;
        case STORM_VKEY_F2: return HK_F2;
        case STORM_VKEY_F3: return HK_F3;
        case STORM_VKEY_F4: return HK_F4;
        case STORM_VKEY_F5: return HK_F5;
        case STORM_VKEY_COMMA: return ',';
        case STORM_VKEY_PERIOD: return '.';
        case STORM_VKEY_SLASH: return '/';
        case STORM_VKEY_SEMICOLON: return ';';
        case STORM_VKEY_QUOTE: return '"';
        case STORM_VKEY_MINUS: return '-';
        case STORM_VKEY_EQUAL: return '=';
        case STORM_VKEY_LBRACKET: return '[';
        case STORM_VKEY_RBRACKET: return ']';
        case STORM_VKEY_BACKSLASH: return '\\';
        case STORM_VKEY_CTRL: return HK_LCTRL;
        case STORM_VKEY_ALT: return HK_LALT;
        case STORM_VKEY_BREAK: return HK_ESC;
        default: return HK_NONE;
    }
}

class SimCoupeEngine final : public ISpectrumEngine {
public:
    ~SimCoupeEngine() override { cleanup_temp_tape(); }
    const char* engine_name() const override { return "STORM CORE"; }

    bool init(int system, int submodel, const StormSpectrumConfig& cfg) override {
        system_ = system;
        submodel_ = submodel;
        cfg_ = cfg;
        shutdown();
        storm::simcoupe_bridge::g_rgba.reserve(640u * 576u);
        storm::simcoupe_bridge::g_audio.reserve(4096u);

        Options::g_config = Config{};
        static char arg0[] = "storm_spectrum";
        static char arg1[] = "-mainmem";
        static char arg_256[] = "256";
        static char arg_512[] = "512";
        char* argv[] = { arg0, arg1, (submodel == STORM_MODEL_SAM_256K) ? arg_256 : arg_512 };
        if (!Main::Init(3, argv)) {
            return false;
        }
        SetOption(mainmem, submodel == STORM_MODEL_SAM_256K ? 256 : 512);
        SetOption(externalmem, 1);
        SetOption(firstrun, false);
        SetOption(dosboot, true);
        SetOption(autoload, true);
        SetOption(autoboot, true);
        SetOption(fastreset, true);
        SetOption(turbodisk, cfg.tape_fast_load != 0);
        SetOption(turbotape, cfg.tape_fast_load != 0);
        SetOption(tapetraps, cfg.tape_fast_load != 0);
        SetOption(audiosync, true);
        SetOption(profile, false);
        SetOption(status, false);
        SetOption(drivelights, 0);
        initialized_ = true;
        return true;
    }

    void shutdown() override {
        boot_f9_pending_ = false;
        boot_f9_hold_ = 0;
        cleanup_temp_tape();
        if (initialized_) {
            initialized_ = false;
            Main::Exit();
        }
    }

    void reset(bool hard_reset) override {
        if (!initialized_) return;
        boot_f9_pending_ = false;
        boot_f9_hold_ = 0;
        CPU::Reset(hard_reset);
    }

    void apply_config(const StormSpectrumConfig& cfg) override {
        cfg_ = cfg;
        SetOption(turbodisk, cfg.tape_fast_load != 0);
        SetOption(turbotape, cfg.tape_fast_load != 0);
        SetOption(tapetraps, cfg.tape_fast_load != 0);
        SetOption(audiosync, true);
        SetOption(profile, false);
        SetOption(status, false);
        SetOption(drivelights, 0);
    }

    bool load_media(const uint8_t* data, size_t size, const std::string& filename, const std::string& ext) override {
        if (!initialized_ || !data || size == 0) return false;
        boot_f9_pending_ = false;
        boot_f9_frames_ = 0;
        boot_f9_hold_ = 0;
        SetOption(dosboot, true);
        SetOption(autoload, true);
        SetOption(autoboot, true);
        SetOption(fastreset, true);
        SetOption(turbodisk, cfg_.tape_fast_load != 0);
        SetOption(turbotape, cfg_.tape_fast_load != 0);
        SetOption(tapetraps, cfg_.tape_fast_load != 0);
        SetOption(audiosync, true);
        SetOption(profile, false);
        SetOption(status, false);
        SetOption(drivelights, 0);

        if (ext == "tap" || ext == "tzx") {
            cleanup_temp_tape();
            std::string base = std::filesystem::path(filename).filename().string();
            if (base.empty()) base = "tape." + ext;
            static uint64_t s_tape_seq = 0;
            std::filesystem::path tmp = std::filesystem::path(storm::storm_resolve_writable_temp_dir(cfg_.bios_dir)) /
                       ("storm_sam_" + std::to_string(++s_tape_seq) + "_" + base);
            {
                std::ofstream ofs(tmp, std::ios::binary);
                if (!ofs) return false;
                ofs.write(reinterpret_cast<const char*>(data), static_cast<std::streamsize>(size));
                if (!ofs) return false;
            }
            temp_tape_path_ = tmp.string();
            CPU::Reset(true);
            CPU::Reset(false);
            if (!Tape::Insert(temp_tape_path_)) {
                return false;
            }
            Tape::Play();
            IO::QueueAutoBoot(AutoLoadType::Tape);
            if (cfg_.tape_fast_load != 0) {
                fast_boot_frames(180);
            }
            return true;
        }
        std::vector<uint8_t> buf(data, data + size);
        if (pFloppy1 && pFloppy1->Insert(buf)) {
            CPU::Reset(true);
            CPU::Reset(false);
            IO::QueueAutoBoot(AutoLoadType::Disk);
            if (cfg_.tape_fast_load != 0) {
                fast_boot_frames(340);
            }
            return true;
        }
        return false;
    }

    bool insert_disk(int drive, const uint8_t* data, size_t size, const std::string&) override {
        if (!initialized_ || !data || size == 0) return false;
        std::vector<uint8_t> buf(data, data + size);
        if (drive == 0 && pFloppy1) return pFloppy1->Insert(buf);
        if (drive == 1 && pFloppy2) return pFloppy2->Insert(buf);
        return false;
    }

    void eject_disk(int drive) override {
        if (!initialized_) return;
        if (drive == 0 && pFloppy1) pFloppy1->Eject();
        if (drive == 1 && pFloppy2) pFloppy2->Eject();
    }

    void set_joystick(int port, uint32_t mask, int /*joy_type*/) override {
        if (!initialized_ || (port != 0 && port != 1)) return;
        auto& prev = prev_joy_p_[port];
        auto sync = [&](uint32_t bit, int hk) {
            bool down = (mask & bit) != 0;
            if (down != prev[bit]) {
                prev[bit] = down;
                Keyboard::SetKey(hk, down, 0, hk);
            }
        };
        if (port == 1) {
            sync(STORM_JOY_LEFT, '1');
            sync(STORM_JOY_RIGHT, '2');
            sync(STORM_JOY_DOWN, '3');
            sync(STORM_JOY_UP, '4');
            sync(STORM_JOY_FIRE1, '5');
            sync(STORM_JOY_FIRE2, '0');
            Keyboard::Update();
            IO::UpdateInput();
            return;
        }
        sync(STORM_JOY_UP, HK_UP);
        sync(STORM_JOY_DOWN, HK_DOWN);
        sync(STORM_JOY_LEFT, HK_LEFT);
        sync(STORM_JOY_RIGHT, HK_RIGHT);
        sync(STORM_JOY_FIRE1, HK_SPACE);
        sync(STORM_JOY_FIRE2, HK_RETURN);
        sync(STORM_JOY_FIRE3, '0');
        Keyboard::Update();
        IO::UpdateInput();
    }

    void set_key(int vkey, bool pressed) override {
        if (!initialized_) return;
        int hk = map_vkey_to_sim(vkey);
        if (hk == HK_NONE) return;
        Keyboard::SetKey(hk, pressed, 0, hk < 128 ? hk : 0);
        Keyboard::Update();
        IO::UpdateInput();
    }

    void release_all_keys() override {
        if (initialized_) {
            Keyboard::Purge();
            Keyboard::Update();
            IO::UpdateInput();
        }
    }

    bool run_frame(std::vector<uint32_t>& out_rgba, int& out_w, int& out_h, float& out_fps,
                   std::vector<int16_t>& out_audio_interleaved, int& out_audio_sample_rate) override {
        if (!initialized_) return false;
        if (boot_f9_pending_) {
            if (boot_f9_hold_ == 0 && (IO::TestStartupScreen(false) || boot_f9_frames_ >= 145)) {
                Keyboard::SetKey(HK_KP9, true, 0, 0);
                Keyboard::Update();
                IO::UpdateInput();
                boot_f9_hold_ = 1;
            } else if (boot_f9_hold_ > 0) {
                ++boot_f9_hold_;
                if (boot_f9_hold_ >= 6) {
                    Keyboard::SetKey(HK_KP9, false, 0, 0);
                    Keyboard::Update();
                    IO::UpdateInput();
                    boot_f9_hold_ = 0;
                    boot_f9_pending_ = false;
                }
            }
            ++boot_f9_frames_;
        }

        storm::simcoupe_bridge::g_audio.clear();
        out_audio_sample_rate = SAMPLE_FREQ;

        // Step SimCoupe until one full SAM frame completes
        g_nTurbo &= ~TURBO_BOOT;
        int guard = 2000;
        while (CPU::frame_cycles < CPU_CYCLES_PER_FRAME && --guard > 0) {
            CPU::ExecuteChunk();
        }
        EventFrameEnd(CPU_CYCLES_PER_FRAME);
        IO::FrameUpdate();
        Frame::End();
        Frame::Flyback();
        CPU::frame_cycles %= CPU_CYCLES_PER_FRAME;
        ++frames_exec_;

        out_w = storm::simcoupe_bridge::g_width;
        out_h = storm::simcoupe_bridge::g_height;
        out_rgba = storm::simcoupe_bridge::g_rgba;
        out_audio_interleaved = storm::simcoupe_bridge::g_audio;
        out_fps = 50.0f;
        return !out_rgba.empty();
    }

    bool save_state(std::vector<uint8_t>& out_state) override {
        if (!initialized_) return false;
        const size_t ram_sz = static_cast<size_t>(TOTAL_PAGES) * MEM_PAGE_SIZE;
        out_state.resize(sizeof(cpu) + ram_sz);
        std::memcpy(out_state.data(), &cpu, sizeof(cpu));
        std::memcpy(out_state.data() + sizeof(cpu), pMemory, ram_sz);
        return true;
    }

    bool load_state(const uint8_t* data, size_t size) override {
        const size_t ram_sz = static_cast<size_t>(TOTAL_PAGES) * MEM_PAGE_SIZE;
        if (!initialized_ || !data || size < sizeof(cpu) + ram_sz) return false;
        std::memcpy(&cpu, data, sizeof(cpu));
        std::memcpy(pMemory, data + sizeof(cpu), ram_sz);
        return true;
    }

    size_t read_memory(int /*region*/, uint32_t addr, uint8_t* dst, size_t len) const override {
        if (!initialized_ || !dst || len == 0 || addr >= 65536u) return 0;
        size_t n = std::min<size_t>(len, 65536u - addr);
        for (size_t i = 0; i < n; ++i) {
            dst[i] = read_byte(static_cast<uint16_t>(addr + i));
        }
        return n;
    }

    bool write_memory(int /*region*/, uint32_t addr, const uint8_t* src, size_t len) override {
        if (!initialized_ || !src || len == 0 || addr >= 65536u) return false;
        for (size_t i = 0; i < len && addr + i < 65536u; ++i) {
            write_byte(static_cast<uint16_t>(addr + i), src[i]);
        }
        return true;
    }

    bool tape_play() override {
        if (!initialized_ || !Tape::IsInserted()) return false;
        Tape::Play();
        return true;
    }
    bool tape_stop() override {
        if (!initialized_) return false;
        Tape::Stop();
        return true;
    }
    bool tape_rewind() override {
        if (!initialized_ || temp_tape_path_.empty()) return false;
        return Tape::Insert(temp_tape_path_);
    }
    void tape_get_status(StormTapeStatus& out) const override {
        out = {};
        if (!initialized_) return;
        out.present = Tape::IsInserted() ? 1 : 0;
        out.playing = Tape::IsPlaying() ? 1 : 0;
    }

    void get_compiler_stats(StormCompilerStats& out) const override {
        out = {};
        // Honest telemetry (SPEC-017): SimCoupe uses cycle-exact Z80 interpreter (no STORM JIT)
        out.mode = STORM_JIT_INTERPRETER;
        out.native_jit_active = 0;
        out.jit_supported_by_engine = 0;
        out.compiled_blocks = 0;
        out.native_jit_blocks = 0;
        out.cache_hits = 0;
        out.estimated_mhz = 6.0f;
    }

private:
    void fast_boot_frames(int max_frames) {
        std::vector<uint32_t> tmp_rgba;
        std::vector<int16_t> tmp_aud;
        int w = 0, h = 0, sr = 0;
        float fps = 0.0f;
        for (int i = 0; i < max_frames; ++i) {
            run_frame(tmp_rgba, w, h, fps, tmp_aud, sr);
        }
    }

    void cleanup_temp_tape() {
        if (!temp_tape_path_.empty()) {
            if (initialized_) Tape::Eject();
            std::error_code ec;
            std::filesystem::remove(temp_tape_path_, ec);
            temp_tape_path_.clear();
        }
    }

    int system_ = STORM_SYS_SAM_COUPE;
    int submodel_ = STORM_MODEL_SAM_512K;
    StormSpectrumConfig cfg_{};
    bool initialized_ = false;
    bool prev_joy_p_[2][128]{};
    uint64_t frames_exec_ = 0;
    std::string temp_tape_path_;
    bool boot_f9_pending_ = false;
    uint64_t boot_f9_frames_ = 0;
    int boot_f9_hold_ = 0;
};

} // namespace

std::unique_ptr<ISpectrumEngine> create_simcoupe_engine() {
    return std::make_unique<SimCoupeEngine>();
}

} // namespace storm
