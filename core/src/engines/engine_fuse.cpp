#include "storm_engine_interface.hpp"
#include "../storm_internal.hpp"
#include "../roms/storm_embedded_roms.h"
#include <algorithm>
#include <atomic>
#include <cctype>
#include <cstdarg>
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <deque>
#include <string>
#include <vector>

extern "C" {
#include <libretro.h>
#include <externs.h>
#include <fuse/fuse.h>
#include <fuse/machine.h>
#include <fuse/memory_pages.h>
#include <fuse/periph.h>
#include <fuse/peripherals/ay.h>
#include <fuse/peripherals/disk/beta.h>
#include <fuse/peripherals/joystick.h>
#include <fuse/phantom_typist.h>
#include <fuse/pokefinder/pokemem.h>
#include <fuse/settings.h>
#include <fuse/sound.h>
#include <fuse/spectrum.h>
#include <fuse/tape.h>
#include <fuse/ui/uimedia.h>
#include <fuse/utils.h>
#include <fuse/z80/z80.h>
#include <libspectrum.h>
}

// Globals required by Fuse compat/*.c and externs.h
extern "C" {

static uint16_t s_fuse_palette_rgb565[16] = {
    0x0000, 0x001A, 0xD000, 0xD01A, 0x0680, 0x069A, 0xD680, 0xD69A,
    0x0000, 0x001F, 0xF800, 0xF81F, 0x07E0, 0x07FF, 0xFFE0, 0xFFFF
};

static std::vector<int16_t>* s_audio_sink = nullptr;

static void fuse_dummy_log(enum retro_log_level /*level*/, const char* /*fmt*/, ...) {}

static size_t fuse_audio_batch_cb(const int16_t* data, size_t frames) {
    if (s_audio_sink && data && frames > 0) {
        s_audio_sink->insert(s_audio_sink->end(), data, data + frames * 2);
    }
    return frames;
}

static bool fuse_env_cb(unsigned /*cmd*/, void* /*data*/) {
    return false;
}

static int16_t fuse_input_state_cb(unsigned /*port*/, unsigned /*device*/, unsigned /*index*/, unsigned /*id*/) {
    return 0;
}

double total_time_ms = 0.0;
retro_environment_t env_cb = fuse_env_cb;
char system_dir[PATH_MAX] = "";
retro_log_printf_t log_cb = fuse_dummy_log;
retro_audio_sample_batch_t audio_cb = fuse_audio_batch_cb;
retro_input_state_t input_state_cb = fuse_input_state_cb;
uint16_t image_buffer[MAX_WIDTH * MAX_HEIGHT];
unsigned hard_width = 320;
unsigned hard_height = 288;
int show_frame = 0;
int some_audio = 0;
unsigned input_devices[MAX_PADS] = { RETRO_DEVICE_KEMPSTON_JOYSTICK, RETRO_DEVICE_NONE, RETRO_DEVICE_NONE };
int64_t keyb_send = 0;
int64_t keyb_hold_time = 0;
input_event_t keyb_event{};
int8_t keyb_shift = 0;
int select_pressed = 0;
int keyb_overlay = 0;
unsigned keyb_x = 0;
unsigned keyb_y = 0;
bool joyp_state[MAX_PADS][16]{};
bool keyb_state[RETROK_LAST]{};
void* snapshot_buffer = nullptr;
size_t snapshot_size = 0;
void* tape_data = nullptr;
size_t tape_size = 0;
char tape_wildcard[32] = "";
int joymap[16]{};
uint16_t* palette = s_fuse_palette_rgb565;

keysyms_map_t keysyms_map[] = {
    { RETROK_RETURN,    INPUT_KEY_Return      },
    { RETROK_SPACE,     INPUT_KEY_space       },
    { RETROK_BACKSPACE, INPUT_KEY_BackSpace   },
    { RETROK_0,         INPUT_KEY_0           },
    { RETROK_1,         INPUT_KEY_1           },
    { RETROK_2,         INPUT_KEY_2           },
    { RETROK_3,         INPUT_KEY_3           },
    { RETROK_4,         INPUT_KEY_4           },
    { RETROK_5,         INPUT_KEY_5           },
    { RETROK_6,         INPUT_KEY_6           },
    { RETROK_7,         INPUT_KEY_7           },
    { RETROK_8,         INPUT_KEY_8           },
    { RETROK_9,         INPUT_KEY_9           },
    { RETROK_a,         INPUT_KEY_a           },
    { RETROK_b,         INPUT_KEY_b           },
    { RETROK_c,         INPUT_KEY_c           },
    { RETROK_d,         INPUT_KEY_d           },
    { RETROK_e,         INPUT_KEY_e           },
    { RETROK_f,         INPUT_KEY_f           },
    { RETROK_g,         INPUT_KEY_g           },
    { RETROK_h,         INPUT_KEY_h           },
    { RETROK_i,         INPUT_KEY_i           },
    { RETROK_j,         INPUT_KEY_j           },
    { RETROK_k,         INPUT_KEY_k           },
    { RETROK_l,         INPUT_KEY_l           },
    { RETROK_m,         INPUT_KEY_m           },
    { RETROK_n,         INPUT_KEY_n           },
    { RETROK_o,         INPUT_KEY_o           },
    { RETROK_p,         INPUT_KEY_p           },
    { RETROK_q,         INPUT_KEY_q           },
    { RETROK_r,         INPUT_KEY_r           },
    { RETROK_s,         INPUT_KEY_s           },
    { RETROK_t,         INPUT_KEY_t           },
    { RETROK_u,         INPUT_KEY_u           },
    { RETROK_v,         INPUT_KEY_v           },
    { RETROK_w,         INPUT_KEY_w           },
    { RETROK_x,         INPUT_KEY_x           },
    { RETROK_y,         INPUT_KEY_y           },
    { RETROK_z,         INPUT_KEY_z           },
    { RETROK_LSHIFT,    INPUT_KEY_Shift_L     },
    { RETROK_RSHIFT,    INPUT_KEY_Shift_R     },
    { RETROK_LCTRL,     INPUT_KEY_Control_L   },
    { RETROK_RCTRL,     INPUT_KEY_Control_R   },
    { RETROK_LALT,      INPUT_KEY_Alt_L       },
    { RETROK_RALT,      INPUT_KEY_Alt_R       },
    { RETROK_LMETA,     INPUT_KEY_Meta_L      },
    { RETROK_RMETA,     INPUT_KEY_Meta_R      },
    { RETROK_LSUPER,    INPUT_KEY_Super_L     },
    { RETROK_RSUPER,    INPUT_KEY_Super_R     },
    { RETROK_UP,        INPUT_KEY_Up          },
    { RETROK_DOWN,      INPUT_KEY_Down        },
    { RETROK_RIGHT,     INPUT_KEY_Right       },
    { RETROK_LEFT,      INPUT_KEY_Left        },
    { 0, static_cast<input_key>(0) }
};
const char* fuse_gitstamp = "STORM CORE 1.11.0";

static const char* s_target_machine_id = "48";
static int s_border_mode = 1;
static int s_ay_stereo = 0;
static int s_fast_load = 1;

int update_variables(int force) {
    if (force) {
        if (settings_current.start_machine) {
            libspectrum_free((void*)settings_current.start_machine);
        }
        settings_current.start_machine = utils_safe_strdup(s_target_machine_id);
        hard_width = 320;
        hard_height = 288;
    }
    settings_current.auto_load = 1;
    settings_current.detect_loader = 1;
    settings_current.beta128_48boot = 0;
    settings_set_string(&settings_current.phantom_typist_mode, "Auto");
    settings_current.fastload = s_fast_load ? 1 : 0;
    settings_current.accelerate_loader = s_fast_load ? 1 : 0;
    settings_current.tape_traps = s_fast_load ? 1 : 0;
    settings_current.sound = 1;
    settings_current.sound_freq = 48000;
    settings_set_string(&settings_current.stereo_ay, s_ay_stereo == 1 ? "ACB" : s_ay_stereo == 2 ? "None" : "ABC");
    settings_current.joy_kempston = 1;
    settings_current.joystick_1_output = 2; // Kempston default
    settings_current.joystick_2_output = 4; // Sinclair 2 default for P2
    settings_current.emulation_speed = 100;
    return 0;
}

void retro_reset(void) {}
void libretro_snapshot_periph_override(void) {}

} // extern "C"

namespace storm {

namespace {

std::atomic<InputPortSchemeDetector*> s_fuse_port_detector{ nullptr };

libspectrum_byte storm_fuse_ula_spy_read(libspectrum_word port, libspectrum_byte* /*attached*/) {
    auto* det = s_fuse_port_detector.load(std::memory_order_relaxed);
    if (det && (port & 0x00FFu) == 0xFEu) {
        det->record_ula_read(static_cast<uint8_t>(port >> 8));
    }
    return 0xFFu;
}

libspectrum_byte storm_fuse_kempston_spy_read(libspectrum_word /*port*/, libspectrum_byte* /*attached*/) {
    auto* det = s_fuse_port_detector.load(std::memory_order_relaxed);
    if (det && !beta_active) {
        det->record_kempston_read();
    }
    return 0xFFu;
}

const periph_port_t s_storm_port_spy_ports[] = {
    { 0x0001, 0x0000, storm_fuse_ula_spy_read, nullptr },
    { 0x00ff, 0x001f, storm_fuse_kempston_spy_read, nullptr },
    { 0, 0, nullptr, nullptr }
};

const periph_t s_storm_port_spy_periph = {
    nullptr,
    s_storm_port_spy_ports,
    0,
    nullptr
};

void ensure_fuse_port_spy_registered() {
    if (!periph_is_active(PERIPH_TYPE_UNKNOWN)) {
        periph_register(PERIPH_TYPE_UNKNOWN, &s_storm_port_spy_periph);
        periph_set_present(PERIPH_TYPE_UNKNOWN, PERIPH_PRESENT_ALWAYS);
        periph_activate_type(PERIPH_TYPE_UNKNOWN, 1);
    }
}

struct TrdosBootInfo {
    bool has_boot = false;
    std::string target_name;
    bool target_is_code = false;
};

std::string trim_trdos_name(const uint8_t* raw8) {
    std::string s(reinterpret_cast<const char*>(raw8), 8);
    while (!s.empty() && (s.back() == ' ' || s.back() == '\0')) {
        s.pop_back();
    }
    return s;
}

TrdosBootInfo parse_trdos_catalog(const uint8_t* data, size_t size, const std::string& dot_ext) {
    TrdosBootInfo info;
    if (!data || size == 0) return info;

    std::string first_basic;
    std::string first_code;

    auto inspect_entry = [&](const uint8_t* ent) {
        if (ent[0] == 0x00 || ent[0] == 0x01) return;
        char ftype = static_cast<char>(ent[8]);
        std::string nm = trim_trdos_name(ent);
        if (nm.empty()) return;
        if (ftype == 'B') {
            if (std::memcmp(ent, "boot    ", 8) == 0) {
                info.has_boot = true;
            }
            if (first_basic.empty()) first_basic = nm;
        } else if (ftype == 'C' && first_code.empty()) {
            first_code = nm;
        }
    };

    if (dot_ext == ".scl" && size >= 12 && std::memcmp(data, "SINCLAIR", 8) == 0) {
        uint8_t nfiles = data[8];
        for (uint8_t i = 0; i < nfiles && (9u + static_cast<size_t>(i) * 14u + 14u <= size); ++i) {
            inspect_entry(data + 9u + static_cast<size_t>(i) * 14u);
        }
    } else if (dot_ext == ".trd" && size >= 256) {
        size_t cat_limit = std::min<size_t>(size, 2048u);
        for (size_t off = 0; off + 16u <= cat_limit; off += 16u) {
            if (data[off] == 0x00) break;
            inspect_entry(data + off);
        }
    }

    if (info.has_boot) {
        info.target_name = "boot";
        info.target_is_code = false;
    } else if (!first_basic.empty()) {
        info.target_name = first_basic;
        info.target_is_code = false;
    } else if (!first_code.empty()) {
        info.target_name = first_code;
        info.target_is_code = true;
    }
    return info;
}

int ascii_to_storm_vkey(char c) {
    char u = static_cast<char>(std::toupper(static_cast<unsigned char>(c)));
    if (u >= '0' && u <= '9') return STORM_VKEY_0 + (u - '0');
    if (u >= 'A' && u <= 'Z') return STORM_VKEY_A + (u - 'A');
    if (u == ' ') return STORM_VKEY_SPACE;
    if (u == '\r' || u == '\n') return STORM_VKEY_ENTER;
    return STORM_VKEY_NONE;
}

const char* resolve_fuse_machine_id(int system, int submodel) {
    if (submodel == STORM_MODEL_PENTAGON_128)  return "pentagon";
    if (submodel == STORM_MODEL_PENTAGON_512)  return "pentagon512";
    if (submodel == STORM_MODEL_PENTAGON_1024) return "pentagon1024";
    if (submodel == STORM_MODEL_SCORPION_ZS256 || submodel == STORM_MODEL_SCORPION_TURBO) return "scorpion";
    if (system == STORM_SYS_PENTAGON) {
        switch (submodel) {
            case STORM_MODEL_PENTAGON_512:  return "pentagon512";
            case STORM_MODEL_PENTAGON_1024: return "pentagon1024";
            default:                        return "pentagon";
        }
    }
    if (system == STORM_SYS_SCORPION) {
        return "scorpion";
    }
    switch (submodel) {
        case STORM_MODEL_SPEC_16K:      return "16";
        case STORM_MODEL_SPEC_48K:      return "48";
        case STORM_MODEL_SPEC_48K_NTSC: return "48_ntsc";
        case STORM_MODEL_SPEC_128K:     return "128";
        case STORM_MODEL_SPEC_PLUS2:    return "plus2";
        case STORM_MODEL_SPEC_PLUS2A:   return "plus2a";
        case STORM_MODEL_SPEC_PLUS3:    return "plus3";
        case STORM_MODEL_SPEC_PLUS3E:   return "plus3e";
        case STORM_MODEL_SPEC_SE:       return "se";
        case STORM_MODEL_SPEC_TC2048:   return "2048";
        case STORM_MODEL_SPEC_TC2068:   return "2068";
        case STORM_MODEL_SPEC_TS2068:   return "ts2068";
        default:                        return "128";
    }
}

input_key map_vkey_to_fuse(int vkey) {
    switch (vkey) {
        case STORM_VKEY_0: return INPUT_KEY_0;
        case STORM_VKEY_1: return INPUT_KEY_1;
        case STORM_VKEY_2: return INPUT_KEY_2;
        case STORM_VKEY_3: return INPUT_KEY_3;
        case STORM_VKEY_4: return INPUT_KEY_4;
        case STORM_VKEY_5: return INPUT_KEY_5;
        case STORM_VKEY_6: return INPUT_KEY_6;
        case STORM_VKEY_7: return INPUT_KEY_7;
        case STORM_VKEY_8: return INPUT_KEY_8;
        case STORM_VKEY_9: return INPUT_KEY_9;
        case STORM_VKEY_A: return INPUT_KEY_a;
        case STORM_VKEY_B: return INPUT_KEY_b;
        case STORM_VKEY_C: return INPUT_KEY_c;
        case STORM_VKEY_D: return INPUT_KEY_d;
        case STORM_VKEY_E: return INPUT_KEY_e;
        case STORM_VKEY_F: return INPUT_KEY_f;
        case STORM_VKEY_G: return INPUT_KEY_g;
        case STORM_VKEY_H: return INPUT_KEY_h;
        case STORM_VKEY_I: return INPUT_KEY_i;
        case STORM_VKEY_J: return INPUT_KEY_j;
        case STORM_VKEY_K: return INPUT_KEY_k;
        case STORM_VKEY_L: return INPUT_KEY_l;
        case STORM_VKEY_M: return INPUT_KEY_m;
        case STORM_VKEY_N: return INPUT_KEY_n;
        case STORM_VKEY_O: return INPUT_KEY_o;
        case STORM_VKEY_P: return INPUT_KEY_p;
        case STORM_VKEY_Q: return INPUT_KEY_q;
        case STORM_VKEY_R: return INPUT_KEY_r;
        case STORM_VKEY_S: return INPUT_KEY_s;
        case STORM_VKEY_T: return INPUT_KEY_t;
        case STORM_VKEY_U: return INPUT_KEY_u;
        case STORM_VKEY_V: return INPUT_KEY_v;
        case STORM_VKEY_W: return INPUT_KEY_w;
        case STORM_VKEY_X: return INPUT_KEY_x;
        case STORM_VKEY_Y: return INPUT_KEY_y;
        case STORM_VKEY_Z: return INPUT_KEY_z;
        case STORM_VKEY_ENTER: return INPUT_KEY_Return;
        case STORM_VKEY_SPACE: return INPUT_KEY_space;
        case STORM_VKEY_CAPS_SHIFT: return INPUT_KEY_Shift_L;
        case STORM_VKEY_SYMBOL_SHIFT: return INPUT_KEY_Control_R;
        case STORM_VKEY_CTRL: return INPUT_KEY_Control_L;
        case STORM_VKEY_ALT: return INPUT_KEY_Alt_L;
        case STORM_VKEY_BACKSPACE: return INPUT_KEY_BackSpace;
        case STORM_VKEY_UP: return INPUT_KEY_Up;
        case STORM_VKEY_DOWN: return INPUT_KEY_Down;
        case STORM_VKEY_LEFT: return INPUT_KEY_Left;
        case STORM_VKEY_RIGHT: return INPUT_KEY_Right;
        case STORM_VKEY_TAB: return INPUT_KEY_Tab;
        case STORM_VKEY_ESC: return INPUT_KEY_Escape;
        case STORM_VKEY_F1: return INPUT_KEY_F1;
        case STORM_VKEY_F2: return INPUT_KEY_F2;
        case STORM_VKEY_F3: return INPUT_KEY_F3;
        case STORM_VKEY_F4: return INPUT_KEY_F4;
        case STORM_VKEY_F5: return INPUT_KEY_F5;
        case STORM_VKEY_COMMA: return INPUT_KEY_comma;
        case STORM_VKEY_PERIOD: return INPUT_KEY_period;
        case STORM_VKEY_SLASH: return INPUT_KEY_slash;
        case STORM_VKEY_SEMICOLON: return INPUT_KEY_semicolon;
        case STORM_VKEY_QUOTE: return INPUT_KEY_quotedbl;
        case STORM_VKEY_MINUS: return INPUT_KEY_minus;
        case STORM_VKEY_EQUAL: return INPUT_KEY_equal;
        default: return INPUT_KEY_NONE;
    }
}

class FuseEngine final : public ISpectrumEngine {
public:
    const char* engine_name() const override {
        return "STORM CORE";
    }

    bool init(int system, int submodel, const StormSpectrumConfig& cfg) override {
        system_ = system;
        submodel_ = submodel;
        cfg_ = cfg;
        s_target_machine_id = resolve_fuse_machine_id(system, submodel);
        s_border_mode = cfg.border_mode;
        s_ay_stereo = cfg.ay_stereo_mode;
        s_fast_load = cfg.tape_fast_load;
        if (cfg.bios_dir[0]) {
            std::snprintf(system_dir, sizeof(system_dir), "%s", cfg.bios_dir);
        }

        shutdown();

        static char arg0[] = "storm_spectrum";
        char* argv[] = { arg0 };
        if (fuse_init(1, argv) != 0) {
            return false;
        }
        initialized_ = true;
        machine_select_id(s_target_machine_id);
        ensure_fuse_port_spy_registered();
        ctrl_detector_.reset();
        auto_boot_queue_.clear();
        auto_boot_ticks_ = 0;
        pending_tape_play_ = false;
        hard_width = machine_current && machine_current->timex ? 640u : 320u;
        hard_height = machine_current && machine_current->timex ? 576u : 288u;
        return true;
    }

    void shutdown() override {
        s_fuse_port_detector.store(nullptr, std::memory_order_relaxed);
        auto_boot_queue_.clear();
        pending_tape_play_ = false;
        if (tape_data) {
            std::free(tape_data);
            tape_data = nullptr;
            tape_size = 0;
            tape_wildcard[0] = 0;
        }
        if (snapshot_buffer) {
            libspectrum_free(snapshot_buffer);
            snapshot_buffer = nullptr;
            snapshot_size = 0;
        }
        if (initialized_) {
            initialized_ = false;
            fuse_end();
        }
    }

    void reset(bool hard_reset) override {
        if (!initialized_) return;
        machine_reset(hard_reset ? 1 : 0);
        ensure_fuse_port_spy_registered();
        ctrl_detector_.reset();
        auto_boot_queue_.clear();
        auto_boot_ticks_ = 0;
        pending_tape_play_ = false;
    }

    void apply_config(const StormSpectrumConfig& cfg) override {
        cfg_ = cfg;
        s_border_mode = cfg.border_mode;
        s_ay_stereo = cfg.ay_stereo_mode;
        s_fast_load = cfg.tape_fast_load;
        if (initialized_) {
            update_variables(0);
        }
    }

    bool load_media(const uint8_t* data, size_t size, const std::string& filename, const std::string& ext) override {
        if (!initialized_ || !data || size == 0) return false;
        if (tape_data) {
            std::free(tape_data);
            tape_data = nullptr;
        }
        tape_size = size;
        tape_data = std::malloc(size);
        if (!tape_data) return false;
        std::memcpy(tape_data, data, size);

        std::string dot_ext = ext.empty() ? "" : (ext[0] == '.' ? ext : "." + ext);
        if (dot_ext.empty()) {
            auto p = filename.rfind('.');
            if (p != std::string::npos) dot_ext = filename.substr(p);
        }
        if (dot_ext.empty()) dot_ext = ".tap";
        for (char& ch : dot_ext) ch = static_cast<char>(std::tolower(static_cast<unsigned char>(ch)));
        std::snprintf(tape_wildcard, sizeof(tape_wildcard), "*%s", dot_ext.c_str());

        libspectrum_id_t type = LIBSPECTRUM_ID_UNKNOWN;
        libspectrum_identify_file(&type, filename.c_str(), data, size);

        // Ensure clean machine before media load when switching snapshots/disks
        if (dot_ext == ".trd" || dot_ext == ".scl" || dot_ext == ".fdi" || dot_ext == ".udi") {
            const char* want_id = resolve_fuse_machine_id(system_, submodel_);
            if (std::strcmp(want_id, "pentagon") != 0 &&
                std::strcmp(want_id, "pentagon512") != 0 &&
                std::strcmp(want_id, "pentagon1024") != 0 &&
                std::strcmp(want_id, "scorpion") != 0) {
                machine_select_id("pentagon");
            } else {
                machine_select_id(want_id);
            }
        } else if (system_ == STORM_SYS_ZX_SPECTRUM && submodel_ == STORM_MODEL_AUTO &&
            (dot_ext == ".z80" || dot_ext == ".sna") && size > 55000) {
            machine_select_id("128");
        }
        const bool is_tape = (dot_ext == ".tap" || dot_ext == ".tzx" || dot_ext == ".pzx" ||
                              dot_ext == ".csw" || dot_ext == ".wav");
        const bool is_trdos = (dot_ext == ".trd" || dot_ext == ".scl" || dot_ext == ".fdi" || dot_ext == ".udi");
        const bool is_dsk = (dot_ext == ".dsk");

        auto_boot_queue_.clear();
        auto_boot_ticks_ = 0;
        pending_tape_play_ = false;
        ctrl_detector_.reset();

        fuse_emulation_pause();
        int autoload = 1;
        int rc = utils_open_file(tape_wildcard, autoload, &type);
        if (rc != 0) {
            fuse_emulation_unpause();
            if (tape_data) {
                std::free(tape_data);
                tape_data = nullptr;
                tape_size = 0;
                tape_wildcard[0] = 0;
            }
            return false;
        }
        settings_current.joy_kempston = (cfg_.joystick_type == STORM_JOY_TYPE_KEMPSTON || cfg_.joystick_type == STORM_JOY_TYPE_MD_3BTN) ? 1 : 0;
        settings_current.fuller = (cfg_.joystick_type == STORM_JOY_TYPE_FULLER) ? 1 : 0;
        settings_current.auto_load = 1;
        settings_current.detect_loader = 1;
        settings_current.beta128_48boot = 0;
        settings_set_string(&settings_current.phantom_typist_mode, "Auto");
        periph_update();
        ensure_fuse_port_spy_registered();

        if (is_tape) {
            pending_tape_play_ = true;
        } else if (is_trdos) {
            TrdosBootInfo tinfo = parse_trdos_catalog(data, size, dot_ext);
            if (!tinfo.has_boot && !tinfo.target_name.empty()) {
                enqueue_trdos_run(65, tinfo.target_name);
            } else if (tinfo.has_boot) {
                // If TR-DOS stays at A> prompt after autoload, press R (RUN token) + Enter
                enqueue_boot_key(65, 3, STORM_VKEY_R, false, true);
                enqueue_boot_key(72, 4, STORM_VKEY_ENTER, false, true);
            }
        } else if (is_dsk && machine_current &&
                   (machine_current->capabilities & LIBSPECTRUM_MACHINE_CAPABILITY_PLUS3_DISK)) {
            if (!phantom_typist_is_active()) {
                enqueue_boot_key(30, 6, STORM_VKEY_ENTER);
            }
        }

        display_refresh_all();
        fuse_emulation_unpause();

        if (cfg_.tape_fast_load != 0 && (is_tape || is_trdos || is_dsk)) {
            fastload_bootstrap(is_tape ? 1800 : 110);
        }
        return true;
    }

    bool insert_disk(int drive, const uint8_t* data, size_t size, const std::string& filename) override {
        if (!initialized_ || !data || size == 0) return false;
        if (tape_data) std::free(tape_data);
        tape_size = size;
        tape_data = std::malloc(size);
        if (!tape_data) return false;
        std::memcpy(tape_data, data, size);
        std::string ext = ".trd";
        auto p = filename.rfind('.');
        if (p != std::string::npos) ext = filename.substr(p);
        std::snprintf(tape_wildcard, sizeof(tape_wildcard), "*%s", ext.c_str());
        bool is_trdos_model = (system_ == STORM_SYS_PENTAGON || system_ == STORM_SYS_SCORPION ||
                               submodel_ == STORM_MODEL_PENTAGON_128 || submodel_ == STORM_MODEL_PENTAGON_512 ||
                               submodel_ == STORM_MODEL_PENTAGON_1024 || submodel_ == STORM_MODEL_SCORPION_ZS256 ||
                               submodel_ == STORM_MODEL_SCORPION_TURBO);
        int ctrl = is_trdos_model ? UI_MEDIA_CONTROLLER_BETA : UI_MEDIA_CONTROLLER_PLUS3;
        const ui_media_drive_info_t* drv = ui_media_drive_find(ctrl, drive);
        if (drv) {
            return ui_media_drive_insert(drv, tape_wildcard, 0) == 0;
        }
        return false;
    }

    void eject_disk(int drive) override {
        if (!initialized_) return;
        bool is_trdos_model = (system_ == STORM_SYS_PENTAGON || system_ == STORM_SYS_SCORPION ||
                               submodel_ == STORM_MODEL_PENTAGON_128 || submodel_ == STORM_MODEL_PENTAGON_512 ||
                               submodel_ == STORM_MODEL_PENTAGON_1024 || submodel_ == STORM_MODEL_SCORPION_ZS256 ||
                               submodel_ == STORM_MODEL_SCORPION_TURBO);
        int ctrl = is_trdos_model ? UI_MEDIA_CONTROLLER_BETA : UI_MEDIA_CONTROLLER_PLUS3;
        ui_media_drive_eject(ctrl, drive);
    }

    void set_joystick(int port, uint32_t mask, int joy_type) override {
        if (!initialized_ || port < 0 || port > 1) return;
        joy_mask_[port] = mask;
        int out_map = 2; // Kempston
        switch (joy_type) {
            case STORM_JOY_TYPE_CURSOR:     out_map = 1; break;
            case STORM_JOY_TYPE_SINCLAIR_1: out_map = (port == 0) ? 3 : 4; break;
            case STORM_JOY_TYPE_SINCLAIR_2: out_map = (port == 0) ? 4 : 3; break;
            case STORM_JOY_TYPE_FULLER:     out_map = 7; break;
            default:                        out_map = (port == 0) ? 2 : 4; break;
        }
        if (port == 0) {
            if (joy_type != last_joy_type_) {
                last_joy_type_ = joy_type;
                settings_current.joy_kempston = (joy_type == STORM_JOY_TYPE_KEMPSTON || joy_type == STORM_JOY_TYPE_MD_3BTN) ? 1 : 0;
                settings_current.fuller = (joy_type == STORM_JOY_TYPE_FULLER) ? 1 : 0;
                settings_current.joystick_1_output = out_map;
                periph_update();
            } else {
                settings_current.joystick_1_output = out_map;
            }
        } else {
            settings_current.joystick_2_output = out_map;
        }
        auto send_joy = [&](input_key btn, uint32_t bit) {
            bool down = (mask & bit) != 0;
            if (down != prev_joy_[port][bit]) {
                prev_joy_[port][bit] = down;
                input_event_t ev{};
                ev.type = down ? INPUT_EVENT_JOYSTICK_PRESS : INPUT_EVENT_JOYSTICK_RELEASE;
                ev.types.joystick.which = port;
                ev.types.joystick.button = btn;
                input_event(&ev);
            }
        };
        send_joy(INPUT_JOYSTICK_UP, STORM_JOY_UP);
        send_joy(INPUT_JOYSTICK_DOWN, STORM_JOY_DOWN);
        send_joy(INPUT_JOYSTICK_LEFT, STORM_JOY_LEFT);
        send_joy(INPUT_JOYSTICK_RIGHT, STORM_JOY_RIGHT);
        send_joy(INPUT_JOYSTICK_FIRE_1, STORM_JOY_FIRE1);
        send_joy(INPUT_JOYSTICK_FIRE_2, STORM_JOY_FIRE2);
    }

    void send_fuse_key(input_key fk, bool pressed) {
        if (fk == INPUT_KEY_NONE) return;
        input_event_t ev{};
        ev.type = pressed ? INPUT_EVENT_KEYPRESS : INPUT_EVENT_KEYRELEASE;
        ev.types.key.native_key = fk;
        ev.types.key.spectrum_key = fk;
        input_event(&ev);
    }

    void set_key(int vkey, bool pressed) override {
        if (!initialized_) return;
        if (vkey >= 0 && vkey < 256) key_held_[vkey] = pressed;
        if (pressed && phantom_typist_is_active()) {
            phantom_typist_deactivate();
        }
        switch (vkey) {
            case STORM_VKEY_BREAK:
                send_fuse_key(INPUT_KEY_Shift_L, pressed);
                send_fuse_key(INPUT_KEY_space, pressed);
                return;
            case STORM_VKEY_EDIT:
                send_fuse_key(INPUT_KEY_Shift_L, pressed);
                send_fuse_key(INPUT_KEY_1, pressed);
                return;
            case STORM_VKEY_GRAPH:
                send_fuse_key(INPUT_KEY_Shift_L, pressed);
                send_fuse_key(INPUT_KEY_9, pressed);
                return;
            case STORM_VKEY_EXTEND:
                send_fuse_key(INPUT_KEY_Shift_L, pressed);
                send_fuse_key(INPUT_KEY_Control_R, pressed);
                return;
            case STORM_VKEY_LBRACKET:
                send_fuse_key(INPUT_KEY_Control_R, pressed);
                send_fuse_key(INPUT_KEY_y, pressed);
                return;
            case STORM_VKEY_RBRACKET:
                send_fuse_key(INPUT_KEY_Control_R, pressed);
                send_fuse_key(INPUT_KEY_u, pressed);
                return;
        case STORM_VKEY_QUOTE:
                send_fuse_key(INPUT_KEY_Control_R, pressed);
                send_fuse_key(INPUT_KEY_p, pressed);
                return;
            case STORM_VKEY_BACKSLASH:
                send_fuse_key(INPUT_KEY_Control_R, pressed);
                send_fuse_key(INPUT_KEY_d, pressed);
                return;
            default:
                break;
        }
        input_key fk = map_vkey_to_fuse(vkey);
        send_fuse_key(fk, pressed);
    }

    void release_all_keys() override {
        if (!initialized_) return;
        std::memset(key_held_, 0, sizeof(key_held_));
        for (int vk = 1; vk < STORM_VKEY_COUNT; ++vk) {
            set_key(vk, false);
        }
    }

    bool run_frame(std::vector<uint32_t>& out_rgba, int& out_w, int& out_h, float& out_fps,
                   std::vector<int16_t>& out_audio_interleaved, int& out_audio_sample_rate) override {
        if (!initialized_) return false;
        out_audio_interleaved.clear();
        out_audio_sample_rate = 48000;

        bool input_active = (joy_mask_[0] != 0 || joy_mask_[1] != 0);
        if (!input_active) {
            for (int vk = 0; vk < 256; ++vk) {
                if (key_held_[vk]) { input_active = true; break; }
            }
        }
        int burst_frames = 1;
        if (!input_active && cfg_.tape_fast_load != 0 && (tape_is_playing() || phantom_typist_is_active())) {
            burst_frames = 16;
        }
        for (int bf = 0; bf < burst_frames; ++bf) {
            bool keep_audio = (bf == burst_frames - 1);
            s_audio_sink = keep_audio ? &out_audio_interleaved : nullptr;
            step_one_frame_internal();
            s_audio_sink = nullptr;
            if (bf + 1 < burst_frames && !tape_is_playing() && !phantom_typist_is_active() && auto_boot_queue_.empty()) {
                if (out_audio_interleaved.empty()) {
                    s_audio_sink = &out_audio_interleaved;
                    step_one_frame_internal();
                    s_audio_sink = nullptr;
                }
                break;
            }
        }

        // Convert Fuse's RGB565 image_buffer -> RGBA8888
        bool timex = (machine_current && machine_current->timex);
        int src_w = timex ? 640 : 320;
        int src_h = timex ? 576 : 288;
        int crop_x = 0, crop_y = 0, vis_w = src_w, vis_h = src_h;
        if (cfg_.border_mode == 0) {
            crop_x = timex ? 64 : 32;
            crop_y = timex ? 96 : 48;
            vis_w = timex ? 512 : 256;
            vis_h = timex ? 384 : 192;
        } else if (cfg_.border_mode == 1) {
            crop_x = 0;
            crop_y = timex ? 48 : 24;
            vis_w = timex ? 640 : 320;
            vis_h = timex ? 480 : 240;
        }

        out_w = vis_w;
        out_h = vis_h;
        out_rgba.resize(static_cast<size_t>(vis_w) * static_cast<size_t>(vis_h));
        storm::storm_blit_rgb565_to_rgba32(
            image_buffer + static_cast<size_t>(crop_y) * hard_width + crop_x,
            static_cast<int>(hard_width),
            out_rgba.data(),
            vis_w,
            vis_w,
            vis_h);
        out_fps = (machine_current && (machine_current->machine == LIBSPECTRUM_MACHINE_48_NTSC ||
                   machine_current->machine == LIBSPECTRUM_MACHINE_TS2068)) ? 60.0f : 50.0f;
        return true;
    }

    bool save_state(std::vector<uint8_t>& out_state) override {
        if (!initialized_) return false;
        if (snapshot_update() != 0 || !snapshot_buffer || snapshot_size == 0) return false;
        const uint8_t* p = static_cast<const uint8_t*>(snapshot_buffer);
        out_state.assign(p, p + snapshot_size);
        return true;
    }

    bool load_state(const uint8_t* data, size_t size) override {
        if (!initialized_ || !data || size == 0) return false;
        size_t exact = size;
        if (size >= 8 && std::memcmp(data, "ZXST", 4) == 0) {
            size_t off = 8;
            while (off + 8 <= size && data[off] != 0) {
                uint32_t clen = static_cast<uint32_t>(data[off + 4]) |
                                (static_cast<uint32_t>(data[off + 5]) << 8) |
                                (static_cast<uint32_t>(data[off + 6]) << 16) |
                                (static_cast<uint32_t>(data[off + 7]) << 24);
                if (off + 8 + clen > size) break;
                off += 8 + clen;
            }
            if (off > 8) exact = off;
        }
        return snapshot_read_buffer(data, exact, LIBSPECTRUM_ID_SNAPSHOT_SZX) == 0;
    }

    size_t read_memory(int region, uint32_t addr, uint8_t* dst, size_t len) const override {
        if (!initialized_ || !dst || len == 0) return 0;
        if (region == STORM_MEM_VRAM) {
            uint32_t base = 0x4000u + addr;
            size_t n = std::min<size_t>(len, addr < 6912u ? 6912u - addr : 0);
            for (size_t i = 0; i < n; ++i) dst[i] = readbyte_internal(static_cast<libspectrum_word>(base + i));
            return n;
        }
        size_t n = (addr < 65536u) ? std::min<size_t>(len, 65536u - addr) : 0;
        for (size_t i = 0; i < n; ++i) {
            dst[i] = readbyte_internal(static_cast<libspectrum_word>(addr + i));
        }
        return n;
    }

    bool write_memory(int /*region*/, uint32_t addr, const uint8_t* src, size_t len) override {
        if (!initialized_ || !src || len == 0) return false;
        for (size_t i = 0; i < len && addr + i < 65536u; ++i) {
            writebyte_internal(static_cast<libspectrum_word>(addr + i), src[i]);
        }
        return true;
    }

    bool tape_play() override {
        if (!initialized_) return false;
        if (phantom_typist_is_active()) return true;
        return tape_is_playing() ? true : (tape_do_play(0) == 0);
    }
    bool tape_stop() override { return initialized_ ? (tape_stop() == 0) : false; }
    bool tape_rewind() override { return initialized_ ? (tape_rewind() == 0) : false; }
    bool tape_select_block(int idx) override { return initialized_ ? (tape_select_block(static_cast<size_t>(idx)) == 0) : false; }
    void tape_get_status(StormTapeStatus& out) const override {
        out = {};
        if (!initialized_) return;
        out.present = tape_present();
        out.playing = tape_is_playing();
        out.recording = tape_recording;
        if (out.present) {
            int cur = tape_get_current_block();
            out.current_block = (cur >= 0) ? cur : 0;
            struct TapeIterCtx {
                int target;
                int total;
                char* dst;
                size_t dst_sz;
            } ictx{ out.current_block, 0, out.current_block_name, sizeof(out.current_block_name) };
            tape_foreach([](libspectrum_tape_block* blk, void* ud) {
                auto* c = static_cast<TapeIterCtx*>(ud);
                if (c->total == c->target && blk) {
                    tape_block_details(c->dst, c->dst_sz, blk);
                }
                ++c->total;
            }, &ictx);
            out.total_blocks = ictx.total;
        }
    }

    void get_compiler_stats(StormCompilerStats& out) const override {
        out = {};
        // Honest telemetry (SPEC-017): Fuse uses cycle-exact native Z80 interpreter (no STORM JIT)
        out.mode = STORM_JIT_INTERPRETER;
        out.native_jit_active = 0;
        out.jit_supported_by_engine = 0;
        out.compiled_blocks = 0;
        out.native_jit_blocks = 0;
        out.cache_hits = 0;
        out.estimated_mhz = (machine_current && machine_current->timings.processor_speed > 0)
            ? static_cast<float>(machine_current->timings.processor_speed) / 1000000.0f
            : 3.5f;
    }

    int detected_control_scheme() const override {
        return ctrl_detector_.scheme();
    }

private:
    void step_one_frame_internal() {
        ensure_fuse_port_spy_registered();
        step_auto_boot();

        total_time_ms += 20.0;
        show_frame = 0;
        some_audio = 0;

        s_fuse_port_detector.store(&ctrl_detector_, std::memory_order_relaxed);
        int guard = 10000;
        do {
            z80_do_opcodes();
            event_do_events();
            ++blocks_exec_;
        } while (!show_frame && !some_audio && --guard > 0);
        s_fuse_port_detector.store(nullptr, std::memory_order_relaxed);

        ctrl_detector_.end_frame();
    }

    void fastload_bootstrap(int max_frames) {
        s_audio_sink = nullptr;
        for (int i = 0; i < max_frames; ++i) {
            step_one_frame_internal();
            if (i > 45 && !tape_is_playing() && !phantom_typist_is_active() && auto_boot_queue_.empty() && !pending_tape_play_) {
                break;
            }
        }
    }

    struct BootKeyAction {
        uint64_t frame = 0;
        int vkey = STORM_VKEY_NONE;
        bool down = false;
        bool only_if_beta_active = false;
    };

    void enqueue_boot_key(uint64_t start_f, uint64_t hold_f, int vkey, bool sym_shift = false, bool only_if_beta = false) {
        if (vkey == STORM_VKEY_NONE) return;
        if (sym_shift) {
            auto_boot_queue_.push_back({ start_f, STORM_VKEY_SYMBOL_SHIFT, true, only_if_beta });
            auto_boot_queue_.push_back({ start_f + 1, vkey, true, only_if_beta });
            auto_boot_queue_.push_back({ start_f + hold_f, vkey, false, only_if_beta });
            auto_boot_queue_.push_back({ start_f + hold_f + 1, STORM_VKEY_SYMBOL_SHIFT, false, only_if_beta });
        } else {
            auto_boot_queue_.push_back({ start_f, vkey, true, only_if_beta });
            auto_boot_queue_.push_back({ start_f + hold_f, vkey, false, only_if_beta });
        }
    }

    void enqueue_trdos_run(uint64_t start_f, const std::string& filename) {
        // In TR-DOS 48K keyword mode, pressing R alone inserts the full "RUN " token
        uint64_t f = start_f;
        enqueue_boot_key(f, 3, STORM_VKEY_R, false);
        f += 6;
        enqueue_boot_key(f, 3, STORM_VKEY_P, true); // '"'
        f += 6;
        for (char ch : filename) {
            int vk = ascii_to_storm_vkey(ch);
            if (vk != STORM_VKEY_NONE) {
                enqueue_boot_key(f, 3, vk, false);
                f += 5;
            }
        }
        enqueue_boot_key(f, 3, STORM_VKEY_P, true); // '"'
        f += 6;
        enqueue_boot_key(f, 4, STORM_VKEY_ENTER, false);
    }

    void step_auto_boot() {
        while (!auto_boot_queue_.empty() && auto_boot_queue_.front().frame <= auto_boot_ticks_) {
            const auto& act = auto_boot_queue_.front();
            if (!act.only_if_beta_active || beta_active || !act.down) {
                set_key(act.vkey, act.down);
            }
            auto_boot_queue_.pop_front();
        }
        if (pending_tape_play_ && tape_present() && !tape_is_playing()) {
            if (!phantom_typist_is_active() || auto_boot_ticks_ >= 150) {
                tape_toggle_play(0);
                pending_tape_play_ = false;
            }
        } else if (pending_tape_play_ && tape_is_playing()) {
            pending_tape_play_ = false;
        }
        ++auto_boot_ticks_;
    }

    int system_ = STORM_SYS_ZX_SPECTRUM;
    int submodel_ = STORM_MODEL_AUTO;
    StormSpectrumConfig cfg_{};
    bool initialized_ = false;
    bool prev_joy_[2][128]{};
    bool key_held_[256]{};
    uint32_t joy_mask_[2]{};
    int last_joy_type_ = -1;
    uint64_t blocks_exec_ = 0;
    InputPortSchemeDetector ctrl_detector_;
    std::deque<BootKeyAction> auto_boot_queue_;
    uint64_t auto_boot_ticks_ = 0;
    bool pending_tape_play_ = false;
};

} // namespace

std::unique_ptr<ISpectrumEngine> create_fuse_engine() {
    return std::make_unique<FuseEngine>();
}

} // namespace storm
