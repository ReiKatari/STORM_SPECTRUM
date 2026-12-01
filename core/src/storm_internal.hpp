#ifndef STORM_INTERNAL_HPP
#define STORM_INTERNAL_HPP

#include "storm_spectrum_core.h"
#include <cstddef>
#include <cstdint>
#include <mutex>
#include <vector>

namespace storm {

// Audio DSP (High-Pass + Per-Channel Mix + Hermite Resampling + Dynamic Rate Control)
struct AudioDsp {
    float hp_prev_in_l = 0.0f;
    float hp_prev_in_r = 0.0f;
    float hp_prev_out_l = 0.0f;
    float hp_prev_out_r = 0.0f;
    float dc_acc_l = 0.0f;
    float dc_acc_r = 0.0f;

    float hist_l[4] = {0.0f, 0.0f, 0.0f, 0.0f};
    float hist_r[4] = {0.0f, 0.0f, 0.0f, 0.0f};
    float frac_pos = 0.0f;
    float buffer_fill_ratio = 0.5f;

    std::vector<int16_t> out_ring;
    size_t ring_read = 0;
    size_t ring_write = 0;
    size_t ring_count = 0;

    void reset();
    void ensure_capacity(size_t max_frames);
    void push_source_frames(const int16_t* src_interleaved, int src_frames,
                            double src_rate, const StormSpectrumConfig& cfg);
    int read_frames(int16_t* dst_interleaved, int max_frames);
};

// Rewind ring buffer (64-byte segment delta compression)
class RewindRingBuffer {
public:
    static constexpr size_t kSegmentSize = 64;
    static constexpr uint32_t kLastDeltaFlag = 1u << 31;

    struct DeltaSegment {
        uint32_t offset_and_flag = 0;
        uint64_t data[kSegmentSize / 8] = {};
    };

    void configure(bool enabled, int buffer_mb, int interval);
    void reset();
    bool should_capture_frame();
    bool will_capture_next() const { return enabled_ && (frame_divider_ + 1 >= interval_); }
    void push_state(const uint8_t* state, size_t size);
    bool pop_state(std::vector<uint8_t>& out_state);
    int available_frames() const { return frame_count_; }
    bool enabled() const { return enabled_; }
    int interval() const { return interval_; }

private:
    bool more_deltas(uint32_t idx) const;

    bool enabled_ = false;
    int interval_ = 1;
    int frame_divider_ = 0;
    size_t capacity_deltas_ = 0;
    std::vector<DeltaSegment> deltas_;
    std::vector<uint8_t> last_state_;
    std::vector<uint8_t> scratch_aligned_;
    bool has_first_ = false;
    size_t write_idx_ = 0;
    size_t delta_count_ = 0;
    int frame_count_ = 0;
};

// IPS / UPS / BPS soft-patcher + CRC32
uint32_t calc_crc32(const uint8_t* data, size_t size);
bool apply_soft_patch(const uint8_t* rom, size_t rom_size,
                      const uint8_t* patch, size_t patch_size,
                      std::vector<uint8_t>& out_rom);

// High-resolution pixel upscaler (1x..4x: xBRZ, EPX/Scale2x, MMPX, LCD HD, CRT HD)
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

} // namespace storm

#endif // STORM_INTERNAL_HPP
