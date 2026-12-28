#ifndef STORM_SPECTRUM_CORE_H
#define STORM_SPECTRUM_CORE_H

#include <stddef.h>
#include <stdint.h>

#ifdef __cplusplus
extern "C" {
#endif

#if defined(_WIN32)
  #if defined(STORM_SPECTRUM_STATIC)
    #define STORM_SPECTRUM_API
  #elif defined(STORM_SPECTRUM_EXPORTS)
    #define STORM_SPECTRUM_API __declspec(dllexport)
  #else
    #define STORM_SPECTRUM_API __declspec(dllimport)
  #endif
#else
  #define STORM_SPECTRUM_API __attribute__((visibility("default")))
#endif

#define STORM_SPECTRUM_VERSION_STRING "1.11.21"

/* 10 Target Systems (1:1 parity with Kotlin SpectrumSystem & C# SpectrumSystem) */
enum {
    STORM_SYS_ZX_SPECTRUM      = 0,
    STORM_SYS_ZX_SPECTRUM_NEXT = 1,
    STORM_SYS_PENTAGON         = 2,
    STORM_SYS_SCORPION         = 3,
    STORM_SYS_ATM_TURBO        = 4,
    STORM_SYS_ZX80             = 5,
    STORM_SYS_ZX81             = 6,
    STORM_SYS_SINCLAIR_QL      = 7,
    STORM_SYS_SAM_COUPE        = 8,
    STORM_SYS_JUPITER_ACE      = 9,
    STORM_SYS_COUNT            = 10,
};

/* Hardware Submodels */
enum {
    STORM_MODEL_AUTO               = 0,

    /* Sinclair ZX Spectrum (10..29) */
    STORM_MODEL_SPEC_16K           = 10,
    STORM_MODEL_SPEC_48K           = 11,
    STORM_MODEL_SPEC_48K_NTSC      = 12,
    STORM_MODEL_SPEC_128K          = 13,
    STORM_MODEL_SPEC_PLUS2         = 14,
    STORM_MODEL_SPEC_PLUS2A        = 15,
    STORM_MODEL_SPEC_PLUS3         = 16,
    STORM_MODEL_SPEC_PLUS3E        = 17,
    STORM_MODEL_SPEC_SE            = 18,
    STORM_MODEL_SPEC_TC2048        = 19,
    STORM_MODEL_SPEC_TC2068        = 20,
    STORM_MODEL_SPEC_TS2068        = 21,

    /* ZX Spectrum Next (30..39) */
    STORM_MODEL_NEXT_ISSUE2        = 30,
    STORM_MODEL_NEXT_ISSUE4        = 31,

    /* Pentagon (40..49) */
    STORM_MODEL_PENTAGON_128       = 40,
    STORM_MODEL_PENTAGON_512       = 41,
    STORM_MODEL_PENTAGON_1024      = 42,

    /* Scorpion (50..59) */
    STORM_MODEL_SCORPION_ZS256     = 50,
    STORM_MODEL_SCORPION_TURBO     = 51,

    /* ATM Turbo (60..69) */
    STORM_MODEL_ATM_TURBO_1        = 60,
    STORM_MODEL_ATM_TURBO_2        = 61,
    STORM_MODEL_ATM_TURBO_2PLUS    = 62,

    /* ZX80 (70..79) */
    STORM_MODEL_ZX80_1K            = 70,
    STORM_MODEL_ZX80_16K           = 71,
    STORM_MODEL_ZX80_64K           = 72,

    /* ZX81 (80..89) */
    STORM_MODEL_ZX81_1K            = 80,
    STORM_MODEL_ZX81_16K           = 81,
    STORM_MODEL_ZX81_64K           = 82,
    STORM_MODEL_ZX81_TS1500        = 83,
    STORM_MODEL_ZX81_WRX           = 84,

    /* Sinclair QL (90..99) */
    STORM_MODEL_QL_128K            = 90,
    STORM_MODEL_QL_640K            = 91,
    STORM_MODEL_QL_4MB             = 92,

    /* MGT SAM Coupe (100..109) */
    STORM_MODEL_SAM_256K           = 100,
    STORM_MODEL_SAM_512K           = 101,

    /* Jupiter Ace (110..119) */
    STORM_MODEL_ACE_3K             = 110,
    STORM_MODEL_ACE_19K            = 111,
    STORM_MODEL_ACE_51K            = 112,
};

/* STORM COMPILER Unified 5-Profile Execution Modes */
enum {
    STORM_JIT_INTERPRETER          = 0, /* Compatibility: Cycle-exact interpreter */
    STORM_JIT_COMPATIBILITY        = 0, /* Compatibility alias */
    STORM_JIT_CACHED_BLOCK         = 1, /* Balanced: Cached basic-block + SIMD */
    STORM_JIT_BALANCED             = 1, /* Balanced alias */
    STORM_JIT_THREADED_SUPER       = 2, /* Performance: Threaded superinstructions + fast-tape */
    STORM_JIT_PERFORMANCE          = 2, /* Performance alias */
    STORM_JIT_STORM_COMPILER       = 3, /* Ultra: Full ARM64/x64 Native JIT + SIMD + cache */
    STORM_JIT_ULTRA                = 3, /* Ultra alias */
    STORM_JIT_AUTO                 = 4, /* Auto: Dynamic hardware-adaptive profile */
};

/* Joystick bitmask */
enum {
    STORM_JOY_UP     = 1u << 0,
    STORM_JOY_DOWN   = 1u << 1,
    STORM_JOY_LEFT   = 1u << 2,
    STORM_JOY_RIGHT  = 1u << 3,
    STORM_JOY_FIRE1  = 1u << 4,
    STORM_JOY_FIRE2  = 1u << 5,
    STORM_JOY_FIRE3  = 1u << 6,
};

/* Joystick emulation protocols */
enum {
    STORM_JOY_TYPE_KEMPSTON   = 0,
    STORM_JOY_TYPE_SINCLAIR_1 = 1,
    STORM_JOY_TYPE_SINCLAIR_2 = 2,
    STORM_JOY_TYPE_CURSOR     = 3,
    STORM_JOY_TYPE_FULLER     = 4,
    STORM_JOY_TYPE_MD_3BTN    = 5,
};

/* Unified Key Codes (0..127) mapped to ZX/Next/ZX80/ZX81/QL/SAM/Ace matrices */
enum {
    STORM_VKEY_NONE = 0,
    STORM_VKEY_0 = 1, STORM_VKEY_1, STORM_VKEY_2, STORM_VKEY_3, STORM_VKEY_4,
    STORM_VKEY_5, STORM_VKEY_6, STORM_VKEY_7, STORM_VKEY_8, STORM_VKEY_9,
    STORM_VKEY_A, STORM_VKEY_B, STORM_VKEY_C, STORM_VKEY_D, STORM_VKEY_E,
    STORM_VKEY_F, STORM_VKEY_G, STORM_VKEY_H, STORM_VKEY_I, STORM_VKEY_J,
    STORM_VKEY_K, STORM_VKEY_L, STORM_VKEY_M, STORM_VKEY_N, STORM_VKEY_O,
    STORM_VKEY_P, STORM_VKEY_Q, STORM_VKEY_R, STORM_VKEY_S, STORM_VKEY_T,
    STORM_VKEY_U, STORM_VKEY_V, STORM_VKEY_W, STORM_VKEY_X, STORM_VKEY_Y,
    STORM_VKEY_Z,
    STORM_VKEY_ENTER,
    STORM_VKEY_SPACE,
    STORM_VKEY_CAPS_SHIFT,
    STORM_VKEY_SYMBOL_SHIFT,
    STORM_VKEY_BACKSPACE,
    STORM_VKEY_BREAK,
    STORM_VKEY_UP,
    STORM_VKEY_DOWN,
    STORM_VKEY_LEFT,
    STORM_VKEY_RIGHT,
    STORM_VKEY_CTRL,
    STORM_VKEY_ALT,
    STORM_VKEY_TAB,
    STORM_VKEY_ESC,
    STORM_VKEY_F1, STORM_VKEY_F2, STORM_VKEY_F3, STORM_VKEY_F4, STORM_VKEY_F5,
    STORM_VKEY_COMMA, STORM_VKEY_PERIOD, STORM_VKEY_SLASH, STORM_VKEY_SEMICOLON,
    STORM_VKEY_QUOTE, STORM_VKEY_MINUS, STORM_VKEY_EQUAL,
    STORM_VKEY_LBRACKET, STORM_VKEY_RBRACKET, STORM_VKEY_BACKSLASH,
    STORM_VKEY_EDIT,
    STORM_VKEY_EXTEND,
    STORM_VKEY_GRAPH,
    STORM_VKEY_COUNT
};

/* Pixel formats */
enum {
    STORM_PIXEL_FORMAT_RGBA8888 = 0,
    STORM_PIXEL_FORMAT_BGRA8888 = 1,
};

/* Video CRT / Palette profiles */
enum {
    STORM_PALETTE_RGB_ACCURATE  = 0,
    STORM_PALETTE_PAL_COMPOSITE = 1,
    STORM_PALETTE_ULAPLUS       = 2,
    STORM_PALETTE_MONO_WHITE    = 3,
    STORM_PALETTE_MONO_GREEN    = 4,
    STORM_PALETTE_MONO_AMBER    = 5,
};

/* Video filter modes */
enum {
    STORM_VIDEO_FILTER_NEAREST        = 0,
    STORM_VIDEO_FILTER_BILINEAR       = 1,
    STORM_VIDEO_FILTER_LCD_GRID       = 2,
    STORM_VIDEO_FILTER_RGB_SUBPIXEL   = 3,
    STORM_VIDEO_FILTER_XBRZ_LITE      = 4,
    STORM_VIDEO_FILTER_CRT_SCANLINES  = 5,
    STORM_VIDEO_FILTER_SHARP_BILINEAR = 6,
    STORM_VIDEO_FILTER_FSR1           = 7,
    STORM_VIDEO_FILTER_FSR3           = 8,
};

/* Resolution upscale modes */
enum {
    STORM_UPSCALE_NONE      = 0,
    STORM_UPSCALE_XBRZ      = 1,
    STORM_UPSCALE_SCALE_EPX = 2,
    STORM_UPSCALE_MMPX      = 3,
    STORM_UPSCALE_LCD_HD    = 4,
    STORM_UPSCALE_CRT_HD    = 5,
};

/* Audio AY Stereo modes */
enum {
    STORM_AY_STEREO_ABC  = 0,
    STORM_AY_STEREO_ACB  = 1,
    STORM_AY_STEREO_MONO = 2,
};

/* Audio high-pass / interpolation modes */
enum {
    STORM_AUDIO_HIGHPASS_OFF       = 0,
    STORM_AUDIO_HIGHPASS_ACCURATE  = 1,
    STORM_AUDIO_HIGHPASS_REMOVE_DC = 2,
};

enum {
    STORM_AUDIO_INTERP_NEAREST = 0,
    STORM_AUDIO_INTERP_LINEAR  = 1,
    STORM_AUDIO_INTERP_HERMITE = 2,
};

/* Memory regions */
enum {
    STORM_MEM_MAIN_RAM   = 0,
    STORM_MEM_ROM        = 1,
    STORM_MEM_VRAM       = 2,
    STORM_MEM_EXT_RAM    = 3,
    STORM_MEM_SYSTEM_BUS = 4,
};

/* RAM Cheat Finder operators */
enum {
    STORM_SEARCH_EQ        = 0,
    STORM_SEARCH_NEQ       = 1,
    STORM_SEARCH_GT        = 2,
    STORM_SEARCH_LT        = 3,
    STORM_SEARCH_CHANGED   = 4,
    STORM_SEARCH_UNCHANGED = 5,
    STORM_SEARCH_INCREASED = 6,
    STORM_SEARCH_DECREASED = 7,
};

/* Optimization profiles */
enum {
    STORM_OPT_LITE          = 0,
    STORM_OPT_BALANCED      = 1,
    STORM_OPT_PERFORMANCE   = 2,
    STORM_OPT_HIGH_ACCURACY = 3,
};

/* Real-time detected control schemes */
enum {
    STORM_CTRL_SCHEME_UNKNOWN    = 0,
    STORM_CTRL_SCHEME_KEMPSTON   = 1,
    STORM_CTRL_SCHEME_SINCLAIR_1 = 2,
    STORM_CTRL_SCHEME_SINCLAIR_2 = 3,
    STORM_CTRL_SCHEME_CURSOR     = 4,
    STORM_CTRL_SCHEME_QAOP_SPACE = 5,
    STORM_CTRL_SCHEME_ZX_KM      = 6,
};

typedef struct StormSpectrumContext StormSpectrumContext;

typedef struct StormSpectrumMediaInfo {
    int      system;
    int      submodel;
    char     title[64];
    char     format[16];
    char     engine_name[24];
    uint32_t crc32;
    char     md5[33];
    uint32_t media_size;
    int      tape_block_count;
    int      has_disk;
} StormSpectrumMediaInfo;

typedef struct StormSpectrumConfig {
    int   system;               /* STORM_SYS_* */
    int   submodel;             /* STORM_MODEL_* */
    int   jit_mode;             /* STORM_JIT_* (default 3 = STORM Compiler) */
    int   cpu_turbo_mhz;        /* 0 = native, 7 / 14 / 28 / 56 MHz */
    int   joystick_type;        /* STORM_JOY_TYPE_* */
    int   border_mode;          /* 0 = none, 1 = normal, 2 = full overscan */
    int   palette_mode;         /* STORM_PALETTE_* */
    int   video_filter;         /* STORM_VIDEO_FILTER_* */
    int   ay_enabled;           /* 0 or 1 */
    int   ay_stereo_mode;       /* STORM_AY_STEREO_* */
    int   turbosound_enabled;   /* 0 or 1 */
    int   covox_enabled;        /* 0 or 1 */
    int   audio_highpass_mode;  /* 0..2 */
    int   audio_interp_mode;    /* 0..2 */
    float beeper_volume;        /* 0.0..2.0 */
    float ay_volume;            /* 0.0..2.0 */
    float master_volume;        /* 0.0..2.0 */
    int   dynamic_rate_control; /* 0 or 1 */
    float drc_max_skew;
    int   tape_fast_load;       /* 0 or 1 */
    int   tape_auto_play;       /* 0 or 1 */
    int   run_ahead_frames;     /* 0..2 */
    int   rewind_enabled;       /* 0 or 1 */
    int   rewind_buffer_mb;     /* default 16 */
    int   rewind_interval;      /* default 1 */
    char  bios_dir[512];        /* User BIOS override folder */
} StormSpectrumConfig;

typedef struct StormCompilerStats {
    int      mode;
    int      native_jit_active;
    uint64_t compiled_blocks;
    uint64_t native_jit_blocks;
    uint64_t cache_hits;
    uint64_t cache_misses;
    uint64_t smc_invalidations;
    uint64_t ro_rom_hits;
    uint64_t instructions_retired;
    uint32_t code_cache_used_bytes;
    uint32_t code_cache_capacity_bytes;
    float    estimated_mhz;
    int      jit_supported_by_engine;
} StormCompilerStats;

typedef struct StormTapeStatus {
    int  present;
    int  playing;
    int  recording;
    int  current_block;
    int  total_blocks;
    char current_block_name[64];
} StormTapeStatus;

/* RetroAchievements Events */
#define STORM_ERR_HARDCORE_BLOCKED (-10)

enum {
    STORM_RA_EVENT_NONE              = 0,
    STORM_RA_EVENT_ACH_TRIGGERED     = 1,
    STORM_RA_EVENT_ACH_PRIMED        = 2,
    STORM_RA_EVENT_ACH_UNPRIMED      = 3,
    STORM_RA_EVENT_ACH_MEASURED      = 4,
    STORM_RA_EVENT_LBOARD_STARTED    = 5,
    STORM_RA_EVENT_LBOARD_UPDATED    = 6,
    STORM_RA_EVENT_LBOARD_CANCELED   = 7,
    STORM_RA_EVENT_LBOARD_TRIGGERED  = 8,
    STORM_RA_EVENT_ACH_RESET         = 9,
};

typedef struct StormSpectrumRaEvent {
    int      type;
    uint32_t id;
    int32_t  value;
    int32_t  target;
    char     formatted[64];
} StormSpectrumRaEvent;

/* Lifecycle */
STORM_SPECTRUM_API const char* storm_spectrum_version(void);
STORM_SPECTRUM_API StormSpectrumContext* storm_spectrum_create(void);
STORM_SPECTRUM_API void storm_spectrum_destroy(StormSpectrumContext* ctx);
STORM_SPECTRUM_API void storm_spectrum_reset(StormSpectrumContext* ctx, int hard_reset);

/* Configuration & System Switching */
STORM_SPECTRUM_API void storm_spectrum_get_default_config(StormSpectrumConfig* out_cfg);
STORM_SPECTRUM_API int storm_spectrum_get_config(const StormSpectrumContext* ctx, StormSpectrumConfig* out_cfg);
STORM_SPECTRUM_API int storm_spectrum_set_config(StormSpectrumContext* ctx, const StormSpectrumConfig* cfg);
STORM_SPECTRUM_API int storm_spectrum_select_system(StormSpectrumContext* ctx, int system, int submodel);

/* Media Loading & Inspection */
STORM_SPECTRUM_API int storm_spectrum_load_file(StormSpectrumContext* ctx, const char* path);
STORM_SPECTRUM_API int storm_spectrum_load_buffer(StormSpectrumContext* ctx, const void* data, size_t size, const char* virtual_name);
STORM_SPECTRUM_API void storm_spectrum_unload(StormSpectrumContext* ctx);
STORM_SPECTRUM_API int storm_spectrum_inspect_file(const char* path, StormSpectrumMediaInfo* out_info);
STORM_SPECTRUM_API int storm_spectrum_inspect_buffer(const void* data, size_t size, const char* virtual_name, StormSpectrumMediaInfo* out_info);
STORM_SPECTRUM_API int storm_spectrum_get_media_info(const StormSpectrumContext* ctx, StormSpectrumMediaInfo* out_info);
STORM_SPECTRUM_API int storm_spectrum_insert_disk(StormSpectrumContext* ctx, int drive, const char* path);
STORM_SPECTRUM_API void storm_spectrum_eject_disk(StormSpectrumContext* ctx, int drive);

/* Tape Deck */
STORM_SPECTRUM_API int storm_spectrum_tape_play(StormSpectrumContext* ctx);
STORM_SPECTRUM_API int storm_spectrum_tape_stop(StormSpectrumContext* ctx);
STORM_SPECTRUM_API int storm_spectrum_tape_rewind(StormSpectrumContext* ctx);
STORM_SPECTRUM_API int storm_spectrum_tape_select_block(StormSpectrumContext* ctx, int block_index);
STORM_SPECTRUM_API int storm_spectrum_tape_get_status(const StormSpectrumContext* ctx, StormTapeStatus* out_status);

/* Execution & Input */
STORM_SPECTRUM_API void storm_spectrum_set_joystick(StormSpectrumContext* ctx, int port, uint32_t mask);
STORM_SPECTRUM_API void storm_spectrum_set_player_keys(StormSpectrumContext* ctx, int player, uint32_t mask);
STORM_SPECTRUM_API void storm_spectrum_set_key(StormSpectrumContext* ctx, int vkey, int pressed);
STORM_SPECTRUM_API void storm_spectrum_set_mouse(StormSpectrumContext* ctx, int dx, int dy, uint32_t buttons);
STORM_SPECTRUM_API void storm_spectrum_release_all_keys(StormSpectrumContext* ctx);
STORM_SPECTRUM_API void storm_spectrum_type_text(StormSpectrumContext* ctx, const char* ascii_text);
STORM_SPECTRUM_API int storm_spectrum_run_frame(StormSpectrumContext* ctx);
STORM_SPECTRUM_API void storm_spectrum_set_fast_forward(StormSpectrumContext* ctx, float mult);
STORM_SPECTRUM_API int storm_spectrum_get_detected_control_scheme(const StormSpectrumContext* ctx);

/* Video & Upscaling */
STORM_SPECTRUM_API int storm_spectrum_get_video_info(const StormSpectrumContext* ctx, int* out_w, int* out_h, float* out_fps);
STORM_SPECTRUM_API int storm_spectrum_copy_frame(StormSpectrumContext* ctx, uint32_t* dst, int dst_stride_px, int pixel_format);
STORM_SPECTRUM_API int storm_spectrum_get_raw_frame_rgba(const StormSpectrumContext* ctx, const uint32_t** out_ptr, int* out_w, int* out_h);
STORM_SPECTRUM_API void storm_spectrum_set_upscale(StormSpectrumContext* ctx, int scale_1_to_4, int upscale_mode);
STORM_SPECTRUM_API int storm_spectrum_get_upscaled_size(const StormSpectrumContext* ctx, int* out_w, int* out_h);
STORM_SPECTRUM_API int storm_spectrum_copy_upscaled_frame(StormSpectrumContext* ctx, uint32_t* dst, int dst_stride_px, int pixel_format, int* out_w, int* out_h);

/* Audio */
STORM_SPECTRUM_API int storm_spectrum_read_audio(StormSpectrumContext* ctx, int16_t* dst_interleaved, int max_frames);
STORM_SPECTRUM_API float storm_spectrum_get_audio_buffer_level(const StormSpectrumContext* ctx);
STORM_SPECTRUM_API void storm_spectrum_set_audio_buffer_level(StormSpectrumContext* ctx, float fill_ratio);
STORM_SPECTRUM_API void storm_spectrum_set_rewind_active(StormSpectrumContext* ctx, int active);
STORM_SPECTRUM_API void storm_spectrum_flush_rewind_audio(StormSpectrumContext* ctx);
STORM_SPECTRUM_API void storm_spectrum_set_audio_stereo_panorama(StormSpectrumContext* ctx, int level_0_to_12);

/* Savestates & Rewind */
STORM_SPECTRUM_API int storm_spectrum_save_state_file(StormSpectrumContext* ctx, const char* path);
STORM_SPECTRUM_API int storm_spectrum_load_state_file(StormSpectrumContext* ctx, const char* path);
STORM_SPECTRUM_API int storm_spectrum_save_state_buffer(StormSpectrumContext* ctx, void* dst, size_t capacity, size_t* out_size);
STORM_SPECTRUM_API int storm_spectrum_load_state_buffer(StormSpectrumContext* ctx, const void* src, size_t size);
STORM_SPECTRUM_API int storm_spectrum_rewind_step(StormSpectrumContext* ctx);
STORM_SPECTRUM_API int storm_spectrum_rewind_step_speed(StormSpectrumContext* ctx, float speed_mult);
STORM_SPECTRUM_API int storm_spectrum_rewind_available_frames(const StormSpectrumContext* ctx);

/* STORM-Compiler & Telemetry */
STORM_SPECTRUM_API void storm_spectrum_set_compiler_mode(StormSpectrumContext* ctx, int jit_mode);
STORM_SPECTRUM_API int storm_spectrum_resolve_jit_mode(int jit_mode);
STORM_SPECTRUM_API int storm_spectrum_get_compiler_stats(const StormSpectrumContext* ctx, StormCompilerStats* out_stats);
STORM_SPECTRUM_API void storm_spectrum_set_optimization_profile(StormSpectrumContext* ctx, int profile);

/* Soft Patching, POKEs & RAM Cheat Finder */
STORM_SPECTRUM_API int storm_spectrum_apply_patch_file(StormSpectrumContext* ctx, const char* patch_path);
STORM_SPECTRUM_API void storm_spectrum_cheats_clear(StormSpectrumContext* ctx);
STORM_SPECTRUM_API int storm_spectrum_cheat_add(StormSpectrumContext* ctx, const char* name, const char* poke_or_code, int enabled);
STORM_SPECTRUM_API size_t storm_spectrum_read_memory(const StormSpectrumContext* ctx, int region, uint32_t addr, uint8_t* dst, size_t len);
STORM_SPECTRUM_API int storm_spectrum_write_memory(StormSpectrumContext* ctx, int region, uint32_t addr, const uint8_t* src, size_t len);
STORM_SPECTRUM_API int storm_spectrum_mem_search_reset(StormSpectrumContext* ctx, int region, int value_size_bytes);
STORM_SPECTRUM_API int storm_spectrum_mem_search_filter(StormSpectrumContext* ctx, int cmp_op, uint32_t target_value);
STORM_SPECTRUM_API int storm_spectrum_mem_search_get_results(const StormSpectrumContext* ctx, uint32_t* out_addrs, uint32_t* out_vals, int max_count);

/* RetroAchievements */
STORM_SPECTRUM_API int storm_spectrum_compute_ra_hash(const char* path, int system, char* out_hash_33);
STORM_SPECTRUM_API int storm_spectrum_compute_ra_hash_buffer(const void* data, size_t size, int system, char* out_hash_33);
STORM_SPECTRUM_API int storm_spectrum_get_loaded_ra_hash(const StormSpectrumContext* ctx, char* out_hash_33);
STORM_SPECTRUM_API int storm_spectrum_set_hardcore_mode(StormSpectrumContext* ctx, int enabled);
STORM_SPECTRUM_API int storm_spectrum_get_hardcore_mode(const StormSpectrumContext* ctx);
STORM_SPECTRUM_API void storm_spectrum_ra_reset(StormSpectrumContext* ctx);
STORM_SPECTRUM_API void storm_spectrum_ra_clear_all(StormSpectrumContext* ctx);
STORM_SPECTRUM_API int storm_spectrum_ra_activate_achievement(StormSpectrumContext* ctx, uint32_t id, const char* memaddr);
STORM_SPECTRUM_API void storm_spectrum_ra_deactivate_achievement(StormSpectrumContext* ctx, uint32_t id);
STORM_SPECTRUM_API int storm_spectrum_ra_activate_leaderboard(StormSpectrumContext* ctx, uint32_t id, const char* memaddr, const char* format);
STORM_SPECTRUM_API void storm_spectrum_ra_deactivate_leaderboard(StormSpectrumContext* ctx, uint32_t id);
STORM_SPECTRUM_API int storm_spectrum_ra_activate_rich_presence(StormSpectrumContext* ctx, const char* script);
STORM_SPECTRUM_API int storm_spectrum_ra_poll_event(StormSpectrumContext* ctx, StormSpectrumRaEvent* out_event);
STORM_SPECTRUM_API int storm_spectrum_ra_get_rich_presence(StormSpectrumContext* ctx, char* out_buf, int buf_size);
STORM_SPECTRUM_API int storm_spectrum_ra_get_achievement_measured(const StormSpectrumContext* ctx, uint32_t id, uint32_t* out_val, uint32_t* out_target);
STORM_SPECTRUM_API int storm_spectrum_ra_get_achievement_state(const StormSpectrumContext* ctx, uint32_t id);
STORM_SPECTRUM_API int storm_spectrum_ra_serialize_progress(const StormSpectrumContext* ctx, uint8_t* dst, int capacity);
STORM_SPECTRUM_API int storm_spectrum_ra_deserialize_progress(StormSpectrumContext* ctx, const uint8_t* src, int size);
STORM_SPECTRUM_API int storm_spectrum_ra_build_login_request(const char* username, const char* password, const char* api_token,
                                                          char* out_url, int url_cap, char* out_post, int post_cap);
STORM_SPECTRUM_API int storm_spectrum_ra_build_start_session_request(const char* username, const char* api_token, uint32_t game_id,
                                                                  const char* game_hash, int hardcore,
                                                                  char* out_url, int url_cap, char* out_post, int post_cap);
STORM_SPECTRUM_API int storm_spectrum_ra_build_award_request(const char* username, const char* api_token, uint32_t achievement_id,
                                                          int hardcore, const char* game_hash,
                                                          char* out_url, int url_cap, char* out_post, int post_cap);
STORM_SPECTRUM_API int storm_spectrum_ra_build_lboard_request(const char* username, const char* api_token, uint32_t lboard_id,
                                                           int32_t score, const char* game_hash,
                                                           char* out_url, int url_cap, char* out_post, int post_cap);
STORM_SPECTRUM_API int storm_spectrum_ra_build_ping_request(const char* username, const char* api_token, uint32_t game_id,
                                                         const char* rich_presence, const char* game_hash, int hardcore,
                                                         char* out_url, int url_cap, char* out_post, int post_cap);

/* Archive Extraction Helper */
STORM_SPECTRUM_API void storm_spectrum_free_buffer(void* ptr);
STORM_SPECTRUM_API int storm_spectrum_apply_patch_buffer(const void* rom_data, size_t rom_size,
                                                         const void* patch_data, size_t patch_size,
                                                         uint8_t** out_patched, size_t* out_size);


/* Step B2 Unified Netplay (Local / LAN / Internet / Local-over-Internet) & SIMD */
enum {
    STORM_NETPLAY_MODE_NONE             = 0,
    STORM_NETPLAY_MODE_LOCAL            = 1,
    STORM_NETPLAY_MODE_LAN_HOST         = 2,
    STORM_NETPLAY_MODE_LAN_CLIENT       = 3,
    STORM_NETPLAY_MODE_INTERNET_HOST    = 4,
    STORM_NETPLAY_MODE_INTERNET_CLIENT  = 5,
    STORM_NETPLAY_MODE_LOCAL_NET_HOST   = 6,
    STORM_NETPLAY_MODE_LOCAL_NET_CLIENT = 7,
};

typedef struct StormNetplayStatus {
    int32_t  mode;
    int32_t  active;
    int32_t  connected;
    int32_t  player_slot;
    int32_t  player_count;
    int32_t  ping_ms;
    uint64_t tx_packets;
    uint64_t rx_packets;
    char     room_code[64];
    char     status_text[64];
} StormNetplayStatus;

typedef struct StormNetplayLanRoom {
    char     host_ip[64];
    uint16_t port;
    char     room_name[64];
    char     emulator[32];
    char     game_title[128];
    int32_t  player_count;
} StormNetplayLanRoom;

typedef int (*StormNetplayRelaySendCallback)(const char* room_code,
                                             uint32_t frame,
                                             uint16_t channel,
                                             uint8_t player_slot,
                                             uint8_t flags,
                                             const uint8_t* payload,
                                             uint16_t payload_len,
                                             void* user_data);

STORM_SPECTRUM_API int  storm_spectrum_netplay_start_local(StormSpectrumContext* ctx, const char* game_title);
STORM_SPECTRUM_API int  storm_spectrum_netplay_start_lan_host(StormSpectrumContext* ctx, const char* game_title, const char* room_name, uint16_t tcp_port);
STORM_SPECTRUM_API int  storm_spectrum_netplay_start_lan_client(StormSpectrumContext* ctx, const char* host_ip, uint16_t tcp_port);
STORM_SPECTRUM_API int  storm_spectrum_netplay_start_internet(StormSpectrumContext* ctx, int mode, const char* room_code, int player_slot,
                                        const char* game_title, StormNetplayRelaySendCallback relay_cb, void* user_data);
STORM_SPECTRUM_API int  storm_spectrum_netplay_discover_lan(StormNetplayLanRoom* out_rooms, int max_rooms, int timeout_ms);
STORM_SPECTRUM_API int  storm_spectrum_netplay_push_relay_packet(StormSpectrumContext* ctx, uint32_t frame, uint16_t channel, uint8_t player_slot,
                                           uint8_t flags, const uint8_t* payload, uint16_t payload_len);
STORM_SPECTRUM_API int  storm_spectrum_netplay_pop_relay_packet(StormSpectrumContext* ctx, uint32_t* out_frame, uint16_t* out_channel,
                                          uint8_t* out_player_slot, uint8_t* out_flags,
                                          uint8_t* out_payload, uint16_t max_payload_len, uint16_t* out_payload_len);
STORM_SPECTRUM_API int  storm_spectrum_netplay_get_status(const StormSpectrumContext* ctx, StormNetplayStatus* out_status);
STORM_SPECTRUM_API void storm_spectrum_netplay_stop(StormSpectrumContext* ctx);
STORM_SPECTRUM_API int  storm_spectrum_netplay_send_input(StormSpectrumContext* ctx, uint32_t frame, uint8_t player_slot, uint32_t pad_mask);
STORM_SPECTRUM_API int  storm_spectrum_netplay_poll_input(StormSpectrumContext* ctx, uint32_t* out_frame, uint8_t* out_player_slot, uint32_t* out_pad_mask);
STORM_SPECTRUM_API int  storm_spectrum_netplay_set_relay_info(StormSpectrumContext* ctx, int player_count, int ping_ms);

STORM_SPECTRUM_API const char* storm_spectrum_b2_detect_simd(int* out_hw_simd);
STORM_SPECTRUM_API void storm_spectrum_b2_swizzle_rgba_to_bgra(const uint32_t* src, uint32_t* dst, int count, int use_simd);
STORM_SPECTRUM_API void storm_spectrum_b2_upscale_nearest(const uint32_t* src, int sw, int sh, int scale, uint32_t* dst, int dst_stride_px, int use_simd);

#ifdef __cplusplus
}
#endif

#endif /* STORM_SPECTRUM_CORE_H */
