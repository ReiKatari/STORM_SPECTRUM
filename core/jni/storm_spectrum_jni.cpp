#ifdef ANDROID

#include <jni.h>
#include <android/native_window_jni.h>
#include "storm_spectrum_core.h"
#include "storm_postprocess.hpp"
#include <algorithm>
#include <cstdio>
#include <cstring>
#include <string>
#include <vector>

namespace storm {
bool android_audio_start(StormSpectrumContext* ctx);
bool android_audio_start_config(StormSpectrumContext* ctx, int sample_rate, int latency_ms);
void android_audio_stop();
void android_audio_pause(bool paused);
void android_audio_poll_pending_buffer();

bool gles_init(const std::string& shader_source);
void gles_resize(int w, int h);
void gles_set_rotation(int deg);
void gles_render(const uint32_t* rgba, int w, int h, int vp_x, int vp_y, int vp_w, int vp_h,
                 int display_mode, float ghosting, float cc_strength, bool is_grayscale, bool integer_scaling);
void gles_destroy();
std::string gles_get_version_string();

bool librashader_is_available();
std::string librashader_status();
void librashader_set_preset(const std::string& path);
void librashader_set_fps(float fps);

bool vk_probe_info(std::string& out_device_name, std::string& out_device_api_ver, std::string& out_instance_api_ver);
bool vk_probe_info(std::string& out_device_name, std::string& out_device_api_ver, std::string& out_instance_api_ver,
                   const std::string& custom_driver_path, const std::string& native_lib_dir, const std::string& tmp_dir);
bool vk_probe_support(std::string& device_name);
bool vk_init(ANativeWindow* window, const std::string& custom_driver_path);
bool vk_init(ANativeWindow* window, const std::string& custom_driver_path,
             const std::string& native_lib_dir, const std::string& tmp_dir);
void vk_set_cache_dir(const std::string& cache_dir);
void gles_set_cache_dir(const std::string& cache_dir);
void vk_resize(int w, int h);
bool vk_render(const uint32_t* rgba, int w, int h, int vp_x, int vp_y, int vp_w, int vp_h,
               bool linear_filter, int rotation_deg, int display_mode);
void vk_destroy();
std::string vk_device_name();
}

static jstring safe_new_string_utf(JNIEnv* env, const char* src) {
    if (!src) return env->NewStringUTF("");
    std::string clean;
    for (const unsigned char* s = reinterpret_cast<const unsigned char*>(src); *s; ++s) {
        clean.push_back((*s < 0x80u || (*s & 0xC0u) == 0x80u || (*s & 0xE0u) == 0xC0u || (*s & 0xF0u) == 0xE0u || (*s & 0xF8u) == 0xF0u)
                        ? static_cast<char>(*s) : '?');
    }
    return env->NewStringUTF(clean.c_str());
}

static std::string jstr_to_std(JNIEnv* env, jstring jstr) {
    if (!jstr) return {};
    const char* c = env->GetStringUTFChars(jstr, nullptr);
    std::string res = c ? c : "";
    if (c) env->ReleaseStringUTFChars(jstr, c);
    return res;
}

namespace storm { std::string vk_last_driver_info(); }

extern "C" {

JNIEXPORT jstring JNICALL Java_ru_stormgames_spectrum_NativeCore_version(JNIEnv* env, jclass) {
    return safe_new_string_utf(env, storm_spectrum_version());
}

JNIEXPORT jlong JNICALL Java_ru_stormgames_spectrum_NativeCore_create(JNIEnv*, jclass) {
    return reinterpret_cast<jlong>(storm_spectrum_create());
}

JNIEXPORT void JNICALL Java_ru_stormgames_spectrum_NativeCore_destroy(JNIEnv*, jclass, jlong ptr) {
    storm::android_audio_stop();
    storm_spectrum_destroy(reinterpret_cast<StormSpectrumContext*>(ptr));
}

JNIEXPORT void JNICALL Java_ru_stormgames_spectrum_NativeCore_reset(JNIEnv*, jclass, jlong ptr, jboolean hard) {
    storm_spectrum_reset(reinterpret_cast<StormSpectrumContext*>(ptr), hard ? 1 : 0);
    storm::pp_bump_frame_seq();
}

JNIEXPORT jboolean JNICALL Java_ru_stormgames_spectrum_NativeCore_selectSystem(JNIEnv*, jclass, jlong ptr, jint sys, jint submodel) {
    return storm_spectrum_select_system(reinterpret_cast<StormSpectrumContext*>(ptr), sys, submodel) != 0;
}

JNIEXPORT void JNICALL Java_ru_stormgames_spectrum_NativeCore_setConfig(
    JNIEnv* env, jclass, jlong ptr,
    jint sys, jint submodel, jint jitMode, jint turboMhz, jint joyType,
    jint borderMode, jint paletteMode, jint videoFilter,
    jint ayEnabled, jint ayStereo, jint turbosound, jint covox,
    jint hpMode, jint interpMode, jfloat beeperVol, jfloat ayVol, jfloat masterVol,
    jint drc, jint tapeFastLoad, jint runAhead, jint rewindEnabled, jstring biosDir) {

    auto* ctx = reinterpret_cast<StormSpectrumContext*>(ptr);
    StormSpectrumConfig cfg{};
    // Preserve extended fields (rewind_buffer_mb, rewind_interval, tape_auto_play, drc_max_skew) instead of clobbering (SPEC-014)
    if (!ctx || !storm_spectrum_get_config(ctx, &cfg)) {
        storm_spectrum_get_default_config(&cfg);
    }
    cfg.system = sys;
    cfg.submodel = submodel;
    cfg.jit_mode = jitMode;
    cfg.cpu_turbo_mhz = turboMhz;
    cfg.joystick_type = joyType;
    cfg.border_mode = borderMode;
    cfg.palette_mode = paletteMode;
    cfg.video_filter = videoFilter;
    cfg.ay_enabled = ayEnabled;
    cfg.ay_stereo_mode = ayStereo;
    cfg.turbosound_enabled = turbosound;
    cfg.covox_enabled = covox;
    cfg.audio_highpass_mode = hpMode;
    cfg.audio_interp_mode = interpMode;
    cfg.beeper_volume = beeperVol;
    cfg.ay_volume = ayVol;
    cfg.master_volume = masterVol;
    cfg.dynamic_rate_control = drc;
    cfg.tape_fast_load = tapeFastLoad;
    cfg.run_ahead_frames = runAhead;
    cfg.rewind_enabled = rewindEnabled;
    std::string bdir = jstr_to_std(env, biosDir);
    std::snprintf(cfg.bios_dir, sizeof(cfg.bios_dir), "%s", bdir.c_str());
    storm_spectrum_set_config(ctx, &cfg);
}

JNIEXPORT void JNICALL Java_ru_stormgames_spectrum_NativeCore_setExtendedConfig(
    JNIEnv*, jclass, jlong ptr,
    jint rewindBufferMb, jint rewindInterval, jint tapeAutoPlay, jfloat drcMaxSkew, jint optProfile) {
    auto* ctx = reinterpret_cast<StormSpectrumContext*>(ptr);
    if (!ctx) return;
    StormSpectrumConfig cfg{};
    if (!storm_spectrum_get_config(ctx, &cfg)) {
        storm_spectrum_get_default_config(&cfg);
    }
    cfg.rewind_buffer_mb = std::clamp(static_cast<int>(rewindBufferMb), 4, 64);
    cfg.rewind_interval = std::clamp(static_cast<int>(rewindInterval), 1, 60);
    cfg.tape_auto_play = tapeAutoPlay ? 1 : 0;
    cfg.drc_max_skew = std::clamp(static_cast<float>(drcMaxSkew), 0.001f, 0.08f);
    storm_spectrum_set_config(ctx, &cfg);
    storm_spectrum_set_optimization_profile(ctx, optProfile);
}

JNIEXPORT jboolean JNICALL Java_ru_stormgames_spectrum_NativeCore_loadFile(JNIEnv* env, jclass, jlong ptr, jstring path) {
    std::string p = jstr_to_std(env, path);
    bool ok = storm_spectrum_load_file(reinterpret_cast<StormSpectrumContext*>(ptr), p.c_str()) != 0;
    if (ok) storm::pp_bump_frame_seq();
    return ok ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jboolean JNICALL Java_ru_stormgames_spectrum_NativeCore_loadBuffer(JNIEnv* env, jclass, jlong ptr, jbyteArray data, jstring name) {
    if (!data) return JNI_FALSE;
    jsize len = env->GetArrayLength(data);
    std::vector<jbyte> buf(static_cast<size_t>(len));
    env->GetByteArrayRegion(data, 0, len, buf.data());
    std::string nm = jstr_to_std(env, name);
    bool ok = storm_spectrum_load_buffer(reinterpret_cast<StormSpectrumContext*>(ptr), buf.data(), static_cast<size_t>(len), nm.c_str()) != 0;
    if (ok) storm::pp_bump_frame_seq();
    return ok ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL Java_ru_stormgames_spectrum_NativeCore_unload(JNIEnv*, jclass, jlong ptr) {
    storm_spectrum_unload(reinterpret_cast<StormSpectrumContext*>(ptr));
}

JNIEXPORT jstring JNICALL Java_ru_stormgames_spectrum_NativeCore_getMediaInfo(JNIEnv* env, jclass, jlong ptr) {
    StormSpectrumMediaInfo info{};
    if (!storm_spectrum_get_media_info(reinterpret_cast<StormSpectrumContext*>(ptr), &info)) return env->NewStringUTF("");
    char buf[512];
    std::snprintf(buf, sizeof(buf), "%d\t%d\t%s\t%s\t%s\t%u\t%s\t%u",
                  info.system, info.submodel, info.title, info.format, info.engine_name,
                  info.crc32, info.md5, info.media_size);
    return safe_new_string_utf(env, buf);
}

JNIEXPORT jboolean JNICALL Java_ru_stormgames_spectrum_NativeCore_runFrame(JNIEnv*, jclass, jlong ptr) {
    storm::android_audio_poll_pending_buffer();
    auto* ctx = reinterpret_cast<StormSpectrumContext*>(ptr);
    if (storm_spectrum_run_frame(ctx) != 0) {
        float fps = 50.08f;
        storm_spectrum_get_video_info(ctx, nullptr, nullptr, &fps);
        storm::librashader_set_fps(fps);
        storm::pp_bump_frame_seq();
        return JNI_TRUE;
    }
    return JNI_FALSE;
}

JNIEXPORT void JNICALL Java_ru_stormgames_spectrum_NativeCore_setFastForward(JNIEnv*, jclass, jlong ptr, jfloat mult) {
    storm_spectrum_set_fast_forward(reinterpret_cast<StormSpectrumContext*>(ptr), mult);
}

JNIEXPORT void JNICALL Java_ru_stormgames_spectrum_NativeCore_setJoystick(JNIEnv*, jclass, jlong ptr, jint port, jint mask) {
    storm_spectrum_set_joystick(reinterpret_cast<StormSpectrumContext*>(ptr), port, static_cast<uint32_t>(mask));
}

JNIEXPORT void JNICALL Java_ru_stormgames_spectrum_NativeCore_nativeSetPlayerKeys(JNIEnv*, jclass, jlong ptr, jint player, jint mask) {
    storm_spectrum_set_player_keys(reinterpret_cast<StormSpectrumContext*>(ptr), player, static_cast<uint32_t>(mask));
}

JNIEXPORT void JNICALL Java_ru_stormgames_spectrum_NativeCore_setKey(JNIEnv*, jclass, jlong ptr, jint vkey, jboolean pressed) {
    storm_spectrum_set_key(reinterpret_cast<StormSpectrumContext*>(ptr), vkey, pressed ? 1 : 0);
}

JNIEXPORT void JNICALL Java_ru_stormgames_spectrum_NativeCore_setMouse(JNIEnv*, jclass, jlong ptr, jint dx, jint dy, jint buttons) {
    storm_spectrum_set_mouse(reinterpret_cast<StormSpectrumContext*>(ptr), dx, dy, static_cast<uint32_t>(buttons));
}

JNIEXPORT void JNICALL Java_ru_stormgames_spectrum_NativeCore_releaseAllKeys(JNIEnv*, jclass, jlong ptr) {
    storm_spectrum_release_all_keys(reinterpret_cast<StormSpectrumContext*>(ptr));
}

JNIEXPORT void JNICALL Java_ru_stormgames_spectrum_NativeCore_typeText(JNIEnv* env, jclass, jlong ptr, jstring text) {
    std::string s = jstr_to_std(env, text);
    storm_spectrum_type_text(reinterpret_cast<StormSpectrumContext*>(ptr), s.c_str());
}

JNIEXPORT jint JNICALL Java_ru_stormgames_spectrum_NativeCore_nativeGetDetectedControlScheme(JNIEnv*, jclass, jlong ptr) {
    return storm_spectrum_get_detected_control_scheme(reinterpret_cast<StormSpectrumContext*>(ptr));
}

JNIEXPORT jintArray JNICALL Java_ru_stormgames_spectrum_NativeCore_getVideoSize(JNIEnv* env, jclass, jlong ptr) {
    int w = 320, h = 240; float fps = 50.0f;
    storm_spectrum_get_video_info(reinterpret_cast<StormSpectrumContext*>(ptr), &w, &h, &fps);
    jint vals[2] = { w, h };
    jintArray arr = env->NewIntArray(2);
    if (!arr) return nullptr;
    env->SetIntArrayRegion(arr, 0, 2, vals);
    return arr;
}

JNIEXPORT jboolean JNICALL Java_ru_stormgames_spectrum_NativeCore_copyFrame(JNIEnv* env, jclass, jlong ptr, jintArray dst, jint stride) {
    if (!dst) return JNI_FALSE;
    jint* elems = env->GetIntArrayElements(dst, nullptr);
    if (!elems) return JNI_FALSE;
    int ok = storm_spectrum_copy_frame(reinterpret_cast<StormSpectrumContext*>(ptr),
                                       reinterpret_cast<uint32_t*>(elems), stride, STORM_PIXEL_FORMAT_RGBA8888);
    env->ReleaseIntArrayElements(dst, elems, 0);
    return ok != 0;
}

JNIEXPORT jboolean JNICALL Java_ru_stormgames_spectrum_NativeCore_saveState(JNIEnv* env, jclass, jlong ptr, jstring path) {
    std::string p = jstr_to_std(env, path);
    return storm_spectrum_save_state_file(reinterpret_cast<StormSpectrumContext*>(ptr), p.c_str()) != 0;
}

JNIEXPORT jint JNICALL Java_ru_stormgames_spectrum_NativeCore_loadState(JNIEnv* env, jclass, jlong ptr, jstring path) {
    std::string p = jstr_to_std(env, path);
    // Core C API returns 1 on success, 0 on error, STORM_ERR_HARDCORE_BLOCKED (-10) on hardcore.
    // Normalize JNI polarity so 0 = success, -10 = hardcore blocked, -1 = error (SPEC-003).
    int rc = storm_spectrum_load_state_file(reinterpret_cast<StormSpectrumContext*>(ptr), p.c_str());
    if (rc > 0) {
        storm::pp_bump_frame_seq();
        return 0;
    }
    if (rc == STORM_ERR_HARDCORE_BLOCKED) {
        return STORM_ERR_HARDCORE_BLOCKED;
    }
    return -1;
}

JNIEXPORT jboolean JNICALL Java_ru_stormgames_spectrum_NativeCore_rewindStep(JNIEnv*, jclass, jlong ptr) {
    if (storm_spectrum_rewind_step(reinterpret_cast<StormSpectrumContext*>(ptr)) != 0) {
        storm::pp_bump_frame_seq();
        return JNI_TRUE;
    }
    return JNI_FALSE;
}

JNIEXPORT jint JNICALL Java_ru_stormgames_spectrum_NativeCore_rewindAvailable(JNIEnv*, jclass, jlong ptr) {
    return storm_spectrum_rewind_available_frames(reinterpret_cast<StormSpectrumContext*>(ptr));
}

JNIEXPORT jboolean JNICALL Java_ru_stormgames_spectrum_NativeCore_tapePlay(JNIEnv*, jclass, jlong ptr) {
    return storm_spectrum_tape_play(reinterpret_cast<StormSpectrumContext*>(ptr)) != 0;
}

JNIEXPORT jboolean JNICALL Java_ru_stormgames_spectrum_NativeCore_tapeStop(JNIEnv*, jclass, jlong ptr) {
    return storm_spectrum_tape_stop(reinterpret_cast<StormSpectrumContext*>(ptr)) != 0;
}

JNIEXPORT jboolean JNICALL Java_ru_stormgames_spectrum_NativeCore_tapeRewind(JNIEnv*, jclass, jlong ptr) {
    return storm_spectrum_tape_rewind(reinterpret_cast<StormSpectrumContext*>(ptr)) != 0;
}

JNIEXPORT jstring JNICALL Java_ru_stormgames_spectrum_NativeCore_getCompilerStats(JNIEnv* env, jclass, jlong ptr) {
    StormCompilerStats st{};
    if (!storm_spectrum_get_compiler_stats(reinterpret_cast<StormSpectrumContext*>(ptr), &st)) return env->NewStringUTF("");
    char buf[256];
    std::snprintf(buf, sizeof(buf), "%d\t%d\t%llu\t%llu\t%llu\t%llu\t%u\t%.2f",
                  st.mode, st.native_jit_active,
                  static_cast<unsigned long long>(st.compiled_blocks),
                  static_cast<unsigned long long>(st.native_jit_blocks),
                  static_cast<unsigned long long>(st.cache_hits),
                  static_cast<unsigned long long>(st.smc_invalidations),
                  st.code_cache_used_bytes, st.estimated_mhz);
    return safe_new_string_utf(env, buf);
}

JNIEXPORT void JNICALL Java_ru_stormgames_spectrum_NativeCore_setCompilerMode(JNIEnv*, jclass, jlong ptr, jint mode) {
    storm_spectrum_set_compiler_mode(reinterpret_cast<StormSpectrumContext*>(ptr), mode);
}

JNIEXPORT void JNICALL Java_ru_stormgames_spectrum_NativeCore_cheatsClear(JNIEnv*, jclass, jlong ptr) {
    storm_spectrum_cheats_clear(reinterpret_cast<StormSpectrumContext*>(ptr));
}

JNIEXPORT jint JNICALL Java_ru_stormgames_spectrum_NativeCore_cheatAdd(JNIEnv* env, jclass, jlong ptr, jstring name, jstring code, jboolean enabled) {
    std::string nm = jstr_to_std(env, name);
    std::string cd = jstr_to_std(env, code);
    return storm_spectrum_cheat_add(reinterpret_cast<StormSpectrumContext*>(ptr), nm.c_str(), cd.c_str(), enabled ? 1 : 0);
}

JNIEXPORT jint JNICALL Java_ru_stormgames_spectrum_NativeCore_memSearchReset(JNIEnv*, jclass, jlong ptr, jint region, jint sz) {
    return storm_spectrum_mem_search_reset(reinterpret_cast<StormSpectrumContext*>(ptr), region, sz);
}

JNIEXPORT jint JNICALL Java_ru_stormgames_spectrum_NativeCore_memSearchFilter(JNIEnv*, jclass, jlong ptr, jint op, jint target) {
    return storm_spectrum_mem_search_filter(reinterpret_cast<StormSpectrumContext*>(ptr), op, static_cast<uint32_t>(target));
}

JNIEXPORT jintArray JNICALL Java_ru_stormgames_spectrum_NativeCore_memSearchResults(JNIEnv* env, jclass, jlong ptr, jint maxCount) {
    int cap = std::clamp(maxCount, 1, 256);
    std::vector<uint32_t> addrs(static_cast<size_t>(cap));
    std::vector<uint32_t> vals(static_cast<size_t>(cap));
    int n = storm_spectrum_mem_search_get_results(reinterpret_cast<StormSpectrumContext*>(ptr), addrs.data(), vals.data(), cap);
    if (n < 0) n = 0;
    jintArray out = env->NewIntArray(n * 2);
    if (!out) return nullptr;
    std::vector<jint> packed(static_cast<size_t>(n) * 2u);
    for (int i = 0; i < n; ++i) {
        packed[i * 2] = static_cast<jint>(addrs[i]);
        packed[i * 2 + 1] = static_cast<jint>(vals[i]);
    }
    if (n > 0) env->SetIntArrayRegion(out, 0, n * 2, packed.data());
    return out;
}

JNIEXPORT jboolean JNICALL Java_ru_stormgames_spectrum_NativeCore_audioStart(JNIEnv*, jclass, jlong ptr) {
    return storm::android_audio_start(reinterpret_cast<StormSpectrumContext*>(ptr));
}

JNIEXPORT jboolean JNICALL Java_ru_stormgames_spectrum_NativeCore_audioStartWithConfig(JNIEnv*, jclass, jlong ptr, jint sampleRate, jint latencyMs) {
    return storm::android_audio_start_config(
        reinterpret_cast<StormSpectrumContext*>(ptr),
        static_cast<int>(sampleRate),
        static_cast<int>(latencyMs)
    ) ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL Java_ru_stormgames_spectrum_NativeCore_setAudioStereoPanorama(JNIEnv*, jclass, jlong ptr, jint level) {
    storm_spectrum_set_audio_stereo_panorama(reinterpret_cast<StormSpectrumContext*>(ptr), static_cast<int>(level));
}

JNIEXPORT void JNICALL Java_ru_stormgames_spectrum_NativeCore_audioStop(JNIEnv*, jclass) {
    storm::android_audio_stop();
}

JNIEXPORT void JNICALL Java_ru_stormgames_spectrum_NativeCore_audioPause(JNIEnv*, jclass, jboolean paused) {
    storm::android_audio_pause(paused != 0);
}

JNIEXPORT void JNICALL Java_ru_stormgames_spectrum_NativeCore_setRewindActive(JNIEnv*, jclass, jlong ptr, jboolean active) {
    storm_spectrum_set_rewind_active(reinterpret_cast<StormSpectrumContext*>(ptr), active != 0 ? 1 : 0);
}

JNIEXPORT void JNICALL Java_ru_stormgames_spectrum_NativeCore_flushRewindAudio(JNIEnv*, jclass, jlong ptr) {
    storm_spectrum_flush_rewind_audio(reinterpret_cast<StormSpectrumContext*>(ptr));
}

JNIEXPORT jboolean JNICALL Java_ru_stormgames_spectrum_NativeCore_glesInit(JNIEnv* env, jclass, jstring shaderSrc) {
    return storm::gles_init(jstr_to_std(env, shaderSrc));
}

JNIEXPORT void JNICALL Java_ru_stormgames_spectrum_NativeCore_glesResize(JNIEnv*, jclass, jint w, jint h) {
    storm::gles_resize(w, h);
}

JNIEXPORT void JNICALL Java_ru_stormgames_spectrum_NativeCore_setUpscale(JNIEnv*, jclass, jlong ptr, jint scale, jint mode) {
    storm_spectrum_set_upscale(reinterpret_cast<StormSpectrumContext*>(ptr), scale, mode);
    storm::pp_bump_frame_seq();
}

JNIEXPORT void JNICALL Java_ru_stormgames_spectrum_NativeCore_glesRender(JNIEnv*, jclass, jlong ptr, jint vpx, jint vpy, jint vpw, jint vph, jboolean linear, jint displayMode) {
    auto* ctx = reinterpret_cast<StormSpectrumContext*>(ptr);
    if (!ctx) return;
    const bool bypass_cpu_upscale = (storm::pp_get_fsr_mode() != 0) || storm::pp_get_frame_gen() ||
                                    (displayMode == STORM_VIDEO_FILTER_FSR1) || (displayMode == STORM_VIDEO_FILTER_FSR3);
    if (!bypass_cpu_upscale) {
        int uw = 0, uh = 0;
        if (storm_spectrum_get_upscaled_size(ctx, &uw, &uh) != 0 && uw > 0 && uh > 0) {
            int rw = 0, rh = 0;
            storm_spectrum_get_video_info(ctx, &rw, &rh, nullptr);
            if (uw > rw || uh > rh) {
                static thread_local std::vector<uint32_t> up_buf;
                up_buf.resize(static_cast<size_t>(uw) * static_cast<size_t>(uh));
                int out_w = uw, out_h = uh;
                if (storm_spectrum_copy_upscaled_frame(ctx, up_buf.data(), uw, STORM_PIXEL_FORMAT_RGBA8888, &out_w, &out_h) != 0) {
                    storm::gles_render(up_buf.data(), out_w, out_h, vpx, vpy, vpw, vph, displayMode, 0.0f, 0.0f, false, !linear);
                    return;
                }
            }
        }
    }
    const uint32_t* rgba = nullptr;
    int w = 0, h = 0;
    if (storm_spectrum_get_raw_frame_rgba(ctx, &rgba, &w, &h) && rgba && w > 0 && h > 0) {
        storm::gles_render(rgba, w, h, vpx, vpy, vpw, vph, displayMode, 0.0f, 0.0f, false, !linear);
    }
}

JNIEXPORT void JNICALL Java_ru_stormgames_spectrum_NativeCore_glesDestroy(JNIEnv*, jclass) {
    storm::gles_destroy();
}

JNIEXPORT void JNICALL Java_ru_stormgames_spectrum_NativeCore_setLibrashaderPreset(JNIEnv* env, jclass, jstring path) {
    storm::librashader_set_preset(jstr_to_std(env, path));
}

JNIEXPORT jstring JNICALL Java_ru_stormgames_spectrum_NativeCore_vkProbeInfo(JNIEnv* env, jclass) {
    std::string dev, dver, iver;
    bool ok = storm::vk_probe_info(dev, dver, iver);
    std::string combined = (ok ? "1\t" : "0\t") + dev + "\t" + dver + "\t" + iver + "\t" + storm::vk_last_driver_info();
    return safe_new_string_utf(env, combined.c_str());
}

JNIEXPORT jstring JNICALL Java_ru_stormgames_spectrum_NativeCore_vkProbeInfoWithDriver(
        JNIEnv* env, jclass, jstring driverPath, jstring nativeLibDir, jstring tmpDir) {
    std::string dev, dver, iver;
    bool ok = storm::vk_probe_info(
        dev, dver, iver, jstr_to_std(env, driverPath), jstr_to_std(env, nativeLibDir), jstr_to_std(env, tmpDir));
    std::string combined = (ok ? "1\t" : "0\t") + dev + "\t" + dver + "\t" + iver + "\t" + storm::vk_last_driver_info();
    return safe_new_string_utf(env, combined.c_str());
}

JNIEXPORT jboolean JNICALL Java_ru_stormgames_spectrum_NativeCore_vkInit(JNIEnv* env, jclass, jobject surface, jstring driverPath) {
    ANativeWindow* win = surface ? ANativeWindow_fromSurface(env, surface) : nullptr;
    if (!win) return JNI_FALSE;
    bool ok = storm::vk_init(win, jstr_to_std(env, driverPath), "", "");
    ANativeWindow_release(win);
    return ok ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jboolean JNICALL Java_ru_stormgames_spectrum_NativeCore_vkInitWithCache(
        JNIEnv* env, jclass, jobject surface, jstring driverPath, jstring cacheDir, jstring nativeLibDir) {
    ANativeWindow* win = surface ? ANativeWindow_fromSurface(env, surface) : nullptr;
    if (!win) return JNI_FALSE;
    std::string cdir = jstr_to_std(env, cacheDir);
    if (!cdir.empty()) storm::vk_set_cache_dir(cdir);
    bool ok = storm::vk_init(win, jstr_to_std(env, driverPath), jstr_to_std(env, nativeLibDir), cdir);
    ANativeWindow_release(win);
    return ok ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL Java_ru_stormgames_spectrum_NativeCore_glesSetCacheDir(JNIEnv* env, jclass, jstring cacheDir) {
    storm::gles_set_cache_dir(jstr_to_std(env, cacheDir));
}

JNIEXPORT void JNICALL Java_ru_stormgames_spectrum_NativeCore_setPostProcessParams(
        JNIEnv*, jclass, jboolean fsrEnabled, jint fsrQuality, jint fsrSharpness,
        jboolean frameGenEnabled, jint depth3dMode, jint depth3dStrength) {
    auto& st = storm::post_process_state();
    st.fsr_mode.store(fsrEnabled != 0 ? 1 : 0, std::memory_order_relaxed);
    st.fsr_quality.store(std::clamp(static_cast<int>(fsrQuality), 0, 3), std::memory_order_relaxed);
    st.rcas_sharpness.store(static_cast<float>(std::clamp(fsrSharpness, 0, 100)) / 100.0f, std::memory_order_relaxed);
    st.frame_gen_enabled.store(frameGenEnabled != 0, std::memory_order_relaxed);
    st.depth_3d_mode.store(depth3dMode, std::memory_order_relaxed);
    st.depth_3d_strength.store(static_cast<float>(std::clamp(depth3dStrength, 0, 100)) / 100.0f, std::memory_order_relaxed);
}

JNIEXPORT void JNICALL Java_ru_stormgames_spectrum_NativeCore_vkResize(JNIEnv*, jclass, jint w, jint h) {
    storm::vk_resize(w, h);
}

JNIEXPORT jboolean JNICALL Java_ru_stormgames_spectrum_NativeCore_vkRender(JNIEnv*, jclass, jlong ptr, jint vpx, jint vpy, jint vpw, jint vph, jboolean linear, jint displayMode) {
    auto* ctx = reinterpret_cast<StormSpectrumContext*>(ptr);
    if (!ctx) return JNI_FALSE;
    const bool bypass_cpu_upscale = (storm::pp_get_fsr_mode() != 0) || storm::pp_get_frame_gen() ||
                                    (displayMode == STORM_VIDEO_FILTER_FSR1) || (displayMode == STORM_VIDEO_FILTER_FSR3);
    if (!bypass_cpu_upscale) {
        int uw = 0, uh = 0;
        if (storm_spectrum_get_upscaled_size(ctx, &uw, &uh) != 0 && uw > 0 && uh > 0) {
            int rw = 0, rh = 0;
            storm_spectrum_get_video_info(ctx, &rw, &rh, nullptr);
            if (uw > rw || uh > rh) {
                static thread_local std::vector<uint32_t> vk_up_buf;
                vk_up_buf.resize(static_cast<size_t>(uw) * static_cast<size_t>(uh));
                int out_w = uw, out_h = uh;
                if (storm_spectrum_copy_upscaled_frame(ctx, vk_up_buf.data(), uw, STORM_PIXEL_FORMAT_RGBA8888, &out_w, &out_h) != 0) {
                    return storm::vk_render(vk_up_buf.data(), out_w, out_h, vpx, vpy, vpw, vph, linear != 0, 0, displayMode) ? JNI_TRUE : JNI_FALSE;
                }
            }
        }
    }
    const uint32_t* rgba = nullptr;
    int w = 0, h = 0;
    if (storm_spectrum_get_raw_frame_rgba(ctx, &rgba, &w, &h) && rgba && w > 0 && h > 0) {
        return storm::vk_render(rgba, w, h, vpx, vpy, vpw, vph, linear != 0, 0, displayMode) ? JNI_TRUE : JNI_FALSE;
    }
    return JNI_TRUE;
}

JNIEXPORT void JNICALL Java_ru_stormgames_spectrum_NativeCore_vkDestroy(JNIEnv*, jclass) {
    storm::vk_destroy();
}


static std::string b2_netplay_jstr(JNIEnv* env, jstring s) {
    if (!s) return "";
    const char* c = env->GetStringUTFChars(s, nullptr);
    if (!c) return "";
    std::string out(c);
    env->ReleaseStringUTFChars(s, c);
    return out;
}

JNIEXPORT jint JNICALL
Java_ru_stormgames_spectrum_NativeCore_netplayStartLocal(JNIEnv* env, jclass, jlong handle, jstring gameTitle) {
    auto* ctx = reinterpret_cast<StormSpectrumContext*>(handle);
    std::string gt = b2_netplay_jstr(env, gameTitle);
    return static_cast<jint>(storm_spectrum_netplay_start_local(ctx, gt.c_str()));
}

JNIEXPORT jint JNICALL
Java_ru_stormgames_spectrum_NativeCore_netplayStartLanHost(JNIEnv* env, jclass, jlong handle, jstring gameTitle, jstring roomName, jint tcpPort) {
    auto* ctx = reinterpret_cast<StormSpectrumContext*>(handle);
    std::string gt = b2_netplay_jstr(env, gameTitle);
    std::string rn = b2_netplay_jstr(env, roomName);
    return static_cast<jint>(storm_spectrum_netplay_start_lan_host(ctx, gt.c_str(), rn.c_str(), static_cast<uint16_t>(tcpPort)));
}

JNIEXPORT jint JNICALL
Java_ru_stormgames_spectrum_NativeCore_netplayStartLanClient(JNIEnv* env, jclass, jlong handle, jstring hostIp, jint tcpPort) {
    auto* ctx = reinterpret_cast<StormSpectrumContext*>(handle);
    std::string ip = b2_netplay_jstr(env, hostIp);
    return static_cast<jint>(storm_spectrum_netplay_start_lan_client(ctx, ip.c_str(), static_cast<uint16_t>(tcpPort)));
}

JNIEXPORT jint JNICALL
Java_ru_stormgames_spectrum_NativeCore_netplayStartInternet(JNIEnv* env, jclass, jlong handle, jint mode, jstring roomCode, jint playerSlot, jstring gameTitle) {
    auto* ctx = reinterpret_cast<StormSpectrumContext*>(handle);
    std::string rc = b2_netplay_jstr(env, roomCode);
    std::string gt = b2_netplay_jstr(env, gameTitle);
    return static_cast<jint>(storm_spectrum_netplay_start_internet(ctx, static_cast<int>(mode), rc.c_str(),
                                                            static_cast<int>(playerSlot), gt.c_str(), nullptr, nullptr));
}

JNIEXPORT jobjectArray JNICALL
Java_ru_stormgames_spectrum_NativeCore_netplayDiscoverLan(JNIEnv* env, jclass, jint timeoutMs) {
    StormNetplayLanRoom rooms[16]{};
    int n = storm_spectrum_netplay_discover_lan(rooms, 16, static_cast<int>(timeoutMs));
    if (env->ExceptionCheck()) env->ExceptionClear();
    jclass strCls = env->FindClass("java/lang/String");
    if (!strCls || env->ExceptionCheck()) {
        if (env->ExceptionCheck()) env->ExceptionClear();
        return nullptr;
    }
    jobjectArray arr = env->NewObjectArray(n > 0 ? n : 0, strCls, nullptr);
    if (!arr || env->ExceptionCheck()) {
        if (env->ExceptionCheck()) env->ExceptionClear();
        env->DeleteLocalRef(strCls);
        return nullptr;
    }
    for (int i = 0; i < n; ++i) {
        char line[512]{};
        std::snprintf(line, sizeof(line), "%s|%u|%s|%s|%s|%d",
                      rooms[i].host_ip, static_cast<unsigned>(rooms[i].port),
                      rooms[i].room_name, rooms[i].emulator, rooms[i].game_title, rooms[i].player_count);
        jstring s = safe_new_string_utf(env, line);
        env->SetObjectArrayElement(arr, i, s);
        if (s) env->DeleteLocalRef(s);
    }
    env->DeleteLocalRef(strCls);
    return arr;
}

JNIEXPORT jint JNICALL
Java_ru_stormgames_spectrum_NativeCore_netplayPushRelayPacket(JNIEnv* env, jclass, jlong handle, jint frame, jint channel,
                               jint playerSlot, jint flags, jbyteArray payload) {
    auto* ctx = reinterpret_cast<StormSpectrumContext*>(handle);
    jbyte* ptr = nullptr;
    jsize len = 0;
    if (payload) {
        len = env->GetArrayLength(payload);
        if (len > 0) ptr = env->GetByteArrayElements(payload, nullptr);
    }
    int rc = storm_spectrum_netplay_push_relay_packet(ctx, static_cast<uint32_t>(frame), static_cast<uint16_t>(channel),
                                             static_cast<uint8_t>(playerSlot), static_cast<uint8_t>(flags),
                                             reinterpret_cast<const uint8_t*>(ptr),
                                             static_cast<uint16_t>(len > 0 ? len : 0));
    if (ptr) env->ReleaseByteArrayElements(payload, ptr, JNI_ABORT);
    return static_cast<jint>(rc);
}

JNIEXPORT jbyteArray JNICALL
Java_ru_stormgames_spectrum_NativeCore_netplayPopRelayPacket(JNIEnv* env, jclass, jlong handle) {
    auto* ctx = reinterpret_cast<StormSpectrumContext*>(handle);
    uint32_t frame = 0;
    uint16_t channel = 0;
    uint8_t slot = 0;
    uint8_t flags = 0;
    uint8_t payload[256]{};
    uint16_t payload_len = 0;
    if (!storm_spectrum_netplay_pop_relay_packet(ctx, &frame, &channel, &slot, &flags, payload, sizeof(payload), &payload_len)) {
        return nullptr;
    }
    const jsize total = static_cast<jsize>(8 + payload_len);
    jbyteArray out = env->NewByteArray(total);
    if (!out) return nullptr;
    uint8_t hdr[8]{
        static_cast<uint8_t>(frame & 0xFFu),
        static_cast<uint8_t>((frame >> 8) & 0xFFu),
        static_cast<uint8_t>((frame >> 16) & 0xFFu),
        static_cast<uint8_t>((frame >> 24) & 0xFFu),
        static_cast<uint8_t>(channel & 0xFFu),
        static_cast<uint8_t>((channel >> 8) & 0xFFu),
        slot,
        flags,
    };
    env->SetByteArrayRegion(out, 0, 8, reinterpret_cast<const jbyte*>(hdr));
    if (payload_len > 0) {
        env->SetByteArrayRegion(out, 8, static_cast<jsize>(payload_len), reinterpret_cast<const jbyte*>(payload));
    }
    return out;
}

JNIEXPORT jint JNICALL
Java_ru_stormgames_spectrum_NativeCore_netplaySetRelayInfo(JNIEnv*, jclass, jlong handle, jint playerCount, jint pingMs) {
    auto* ctx = reinterpret_cast<StormSpectrumContext*>(handle);
    return static_cast<jint>(storm_spectrum_netplay_set_relay_info(ctx, static_cast<int>(playerCount), static_cast<int>(pingMs)));
}

JNIEXPORT jstring JNICALL
Java_ru_stormgames_spectrum_NativeCore_netplayGetStatus(JNIEnv* env, jclass, jlong handle) {
    auto* ctx = reinterpret_cast<StormSpectrumContext*>(handle);
    StormNetplayStatus st{};
    if (storm_spectrum_netplay_get_status(ctx, &st) != 0) return safe_new_string_utf(env, "");
    char buf[384]{};
    std::snprintf(buf, sizeof(buf), "%d|%d|%d|%d|%d|%d|%llu|%llu|%s|%s",
                  st.mode, st.active, st.connected, st.player_slot, st.player_count, st.ping_ms,
                  static_cast<unsigned long long>(st.tx_packets),
                  static_cast<unsigned long long>(st.rx_packets),
                  st.room_code, st.status_text);
    return safe_new_string_utf(env, buf);
}

JNIEXPORT void JNICALL
Java_ru_stormgames_spectrum_NativeCore_netplayStop(JNIEnv*, jclass, jlong handle) {
    auto* ctx = reinterpret_cast<StormSpectrumContext*>(handle);
    storm_spectrum_netplay_stop(ctx);
}

} // extern "C"

#endif
