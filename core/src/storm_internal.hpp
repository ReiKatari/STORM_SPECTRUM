#ifndef STORM_INTERNAL_HPP
#define STORM_INTERNAL_HPP

#include "storm_spectrum_core.h"
#include "StormAudioStereoPanorama.hpp"
#include "storm_netplay_transport.hpp"
#include <atomic>
#include <cstddef>
#include <cstdint>
#include <mutex>
#include <string>
#include <vector>

namespace storm {

// Audio DSP (High-Pass + Per-Channel Mix + Hermite Resampling + Dynamic Rate Control + WSOLA FF + lock-free SPSC ring)
struct AudioDsp {
    static constexpr size_t kWsolaWin = 1024;
    static constexpr size_t kWsolaOverlap = 512;
    static constexpr size_t kWsolaHopOut = 512;
    static constexpr size_t kWsolaSeek = 256;
    static constexpr int kFadeFrames = 128;
    static constexpr size_t kRingCapacityFrames = 32768; // Power of 2 for lock-free SPSC ring
    static constexpr size_t kRingMask = kRingCapacityFrames - 1u;
    static constexpr size_t kMaxBufferedFrames = 4608u; // 96 ms high-watermark at 48 kHz
    static constexpr size_t kDrcTargetWindowFrames = 4096; // ~85 ms full window; 0.5 fill = ~42 ms target latency

    float hp_prev_in_l = 0.0f;
    float hp_prev_in_r = 0.0f;
    float hp_prev_out_l = 0.0f;
    float hp_prev_out_r = 0.0f;
    float dc_acc_l = 0.0f;
    float dc_acc_r = 0.0f;

    float hist_l[4] = {0.0f, 0.0f, 0.0f, 0.0f};
    float hist_r[4] = {0.0f, 0.0f, 0.0f, 0.0f};
    float frac_pos = 0.0f;
    std::atomic<float> buffer_fill_ratio_{0.5f};
    float smoothed_fill_ratio = 0.5f;

    std::atomic<bool> rewind_active_{false};
    std::atomic<float> fast_forward_mult_{1.0f};
    std::atomic<bool> user_muted_{false};
    std::atomic<int> stereo_panorama_level_{0};
    std::atomic<float> panorama_sample_rate_hz_{48000.0f};
    storm::audio::StormStereoPanoramaState panorama_state_;
    float gain_ = 1.0f;
    int16_t last_out_l_ = 0;
    int16_t last_out_r_ = 0;

    // Fixed-size pre-allocated lock-free SPSC ring buffer (never reallocated during audio playback)
    std::vector<int16_t> out_ring;
    std::vector<float> scratch_l;
    std::vector<float> scratch_r;
    alignas(64) std::atomic<size_t> ring_read_{0};
    alignas(64) std::atomic<size_t> ring_write_{0};
    std::atomic<uint32_t> clear_req_gen_{0};
    uint32_t clear_ack_gen_ = 0;

    // Stereo WSOLA time-scaler state (48 kHz interleaved stereo)
    std::vector<float> resamp_scratch_;
    std::vector<float> wsola_in_;
    std::vector<float> wsola_prev_tail_;
    std::vector<float> wsola_hann_in_;
    std::vector<float> wsola_hann_out_;
    size_t wsola_head_ = 0;
    size_t wsola_cursor_ = 0;
    double wsola_acc_ = 0.0;
    bool wsola_primed_ = false;

    void reset();
    void clear_ring();
    void flush_rewind_audio();
    void flush_on_ff_exit();
    void set_stereo_panorama(int level_0_to_12);
    size_t trim_ring_buffer(size_t& r, size_t w);
    void set_rewind_active(bool active);
    void set_fast_forward_mult(float mult);
    void set_muted(bool muted);
    void set_buffer_fill_ratio(float fill_ratio);
    float get_buffer_fill_ratio() const;
    size_t available_frames() const;
    void ensure_capacity(size_t max_frames);
    void push_source_frames(const int16_t* src_interleaved, int src_frames,
                            double src_rate, const StormSpectrumConfig& cfg);
    int read_frames(int16_t* dst_interleaved, int max_frames);

private:
    void init_wsola_tables();
    void reset_wsola_state();
    void apply_wsola_stretch(const float* src_48k, int frames, float tempo);
    void write_ring_sample_f32(float fl, float fr, float gain);
};

// Rewind ring buffer (periodic keyframes every 16 frames + XOR-RLE delta compression)
class RewindRingBuffer {
public:
    static constexpr int kKeyframeInterval = 16;

    struct FrameMeta {
        uint32_t offset = 0;
        uint32_t payload_size = 0;
        uint32_t raw_size = 0;
        uint8_t  is_keyframe = 0;
        uint8_t  is_compressed = 0;
    };

    void configure(bool enabled, int buffer_mb, int interval);
    void reset();
    bool should_capture_frame();
    bool will_capture_next() const { return enabled_ && (frame_divider_ + 1 >= interval_); }
    void push_state(const uint8_t* state, size_t size);
    bool pop_state(std::vector<uint8_t>& out_state);
    int available_frames() const { return static_cast<int>(frames_.size()); }
    bool enabled() const { return enabled_; }
    int interval() const { return interval_; }

private:
    void ring_write(uint32_t off, const uint8_t* src, uint32_t len);
    void ring_read(uint32_t off, uint8_t* dst, uint32_t len) const;
    void evict_front_group();
    bool ensure_active_keyframe();

    bool enabled_ = false;
    int interval_ = 1;
    int frame_divider_ = 0;
    size_t max_bytes_ = 0;
    std::vector<uint8_t> ring_buf_;
    std::vector<FrameMeta> frames_;
    uint32_t head_off_ = 0;
    uint32_t tail_off_ = 0;
    size_t used_bytes_ = 0;

    std::vector<uint8_t> active_keyframe_;
    size_t active_kf_index_ = 0;
    bool active_kf_valid_ = false;
    std::vector<uint8_t> scratch_xor_;
    std::vector<uint8_t> scratch_rle_;
};

// Fast 65,536-entry RGB565 -> RGBA32 LUT + 4-pixel-unrolled blitter
const uint32_t* rgb565_to_rgba32_lut();
void storm_blit_rgb565_to_rgba32(const uint16_t* src, int src_stride_px,
                                 uint32_t* dst, int dst_stride_px,
                                 int width, int height);

// IPS / UPS / BPS soft-patcher + CRC32
uint32_t calc_crc32(const uint8_t* data, size_t size);
bool apply_soft_patch(const uint8_t* rom, size_t rom_size,
                      const uint8_t* patch, size_t patch_size,
                      std::vector<uint8_t>& out_rom);

// High-resolution pixel upscaler (1x..4x: xBRZ, EPX/Scale2x, MMPX, LCD HD, CRT HD)
const char* detect_simd_backend(bool* out_hw_simd = nullptr);
void swizzle_rgba_to_bgra_scalar(const uint32_t* src, uint32_t* dst, int count);
void swizzle_rgba_to_bgra(const uint32_t* src, uint32_t* dst, int count, bool use_simd);
void upscale_nearest_rgba(const uint32_t* src, int sw, int sh, int scale, uint32_t* dst, int dst_stride_px, bool use_simd);

void upscale_rgba_frame(const uint32_t* src, int sw, int sh,
                        int scale, int mode,
                        std::vector<uint32_t>& out, int& out_w, int& out_h);

// Live RAM Cheat Finder session
class MemSearchSession {
public:
    struct Candidate {
        uint32_t offset = 0;
        uint32_t last_val = 0;
    };

    void reset(int region, int value_size, const uint8_t* mem, size_t mem_len);
    int filter(int op, uint32_t target, const uint8_t* mem, size_t mem_len);
    int get_results(uint32_t* out_addrs, uint32_t* out_vals, int max_count,
                    const uint8_t* mem, size_t mem_len) const;
    int region() const { return region_; }
    int value_size() const { return value_size_; }
    int count() const { return static_cast<int>(candidates_.size()); }
    bool initialized() const { return initialized_; }

private:
    int region_ = STORM_MEM_MAIN_RAM;
    int value_size_ = 1;
    bool initialized_ = false;
    std::vector<Candidate> candidates_;
    std::vector<uint8_t> prev_snapshot_;
};

// Video post-processor (palette conversion + CRT/TV profiles + pixel filters)
struct VideoPostProcessor {
    std::vector<uint32_t> work_frame;

    void reset();
    void process_frame(const uint32_t* src_rgba, int w, int h,
                       int palette_mode,
                       int video_filter,
                       uint32_t* dst, int dst_stride_px, int pixel_format);
};

// RetroAchievements runtime helper
struct StormRaState;
StormRaState* ra_create();
void ra_destroy(StormRaState* st);
void ra_do_frame(StormRaState* st, StormSpectrumContext* ctx);
StormRaState* ra_state_from_ctx(const StormSpectrumContext* ctx);
std::recursive_mutex& core_mutex_from_ctx(const StormSpectrumContext* ctx);
bool is_hardcore_from_ctx(const StormSpectrumContext* ctx);
uint32_t ra_peek_core_memory(const StormSpectrumContext* ctx, uint32_t address, uint8_t* buffer, uint32_t num_bytes);
void ra_tick_frame(StormSpectrumContext* ctx);

// Shared helpers for writable temp directories on Android & Windows
void storm_set_loaded_media_path(const std::string& path);
std::string storm_resolve_writable_temp_dir(const char* bios_dir);

} // namespace storm

#endif // STORM_INTERNAL_HPP
