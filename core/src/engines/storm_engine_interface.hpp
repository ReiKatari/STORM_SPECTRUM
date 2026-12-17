#ifndef STORM_ENGINE_INTERFACE_HPP
#define STORM_ENGINE_INTERFACE_HPP

#include "storm_spectrum_core.h"
#include <cstdint>
#include <cstddef>
#include <memory>
#include <string>
#include <vector>

namespace storm {

class ISpectrumEngine {
public:
    virtual ~ISpectrumEngine() = default;

    virtual const char* engine_name() const = 0;
    virtual bool init(int system, int submodel, const StormSpectrumConfig& cfg) = 0;
    virtual void shutdown() = 0;
    virtual void reset(bool hard_reset) = 0;
    virtual void apply_config(const StormSpectrumConfig& cfg) = 0;

    virtual bool load_media(const uint8_t* data, size_t size, const std::string& filename, const std::string& ext) = 0;
    virtual bool insert_disk(int drive, const uint8_t* data, size_t size, const std::string& filename) = 0;
    virtual void eject_disk(int drive) = 0;

    virtual void set_joystick(int port, uint32_t mask, int joy_type) = 0;
    virtual void set_key(int vkey, bool pressed) = 0;
    virtual void set_mouse_delta(int /*dx*/, int /*dy*/, uint32_t /*buttons*/) {}
    virtual void release_all_keys() = 0;

    virtual bool run_frame(
        std::vector<uint32_t>& out_rgba,
        int& out_w,
        int& out_h,
        float& out_fps,
        std::vector<int16_t>& out_audio_interleaved,
        int& out_audio_sample_rate) = 0;

    virtual bool save_state(std::vector<uint8_t>& out_state) = 0;
    virtual bool load_state(const uint8_t* data, size_t size) = 0;

    virtual size_t read_memory(int region, uint32_t addr, uint8_t* dst, size_t len) const = 0;
    virtual bool write_memory(int region, uint32_t addr, const uint8_t* src, size_t len) = 0;

    virtual bool tape_play() { return false; }
    virtual bool tape_stop() { return false; }
    virtual bool tape_rewind() { return false; }
    virtual bool tape_select_block(int /*idx*/) { return false; }
    virtual void tape_get_status(StormTapeStatus& out) const { out = {}; }

    virtual void get_compiler_stats(StormCompilerStats& out) const { out = {}; }
    virtual int detected_control_scheme() const { return STORM_CTRL_SCHEME_UNKNOWN; }
};

class InputPortSchemeDetector {
public:
    static constexpr int kWindowFrames = 16;

    void reset() {
        for (auto& f : history_) f = {};
        cursor_ = 0;
        cur_ = {};
        detected_ = STORM_CTRL_SCHEME_UNKNOWN;
    }

    void record_kempston_read() {
        ++cur_.kempston;
    }

    void record_ula_read(uint8_t hi) {
        uint8_t sel = static_cast<uint8_t>(~hi & 0xFFu);
        if (sel == 0) return;
        int bits = 0;
        for (int r = 0; r < 8; ++r) {
            if (sel & (1u << r)) ++bits;
        }
        // Ignore full-matrix "any key" polls (e.g. hi=0x00 -> sel=0xFF)
        if (bits > 2) return;
        for (int r = 0; r < 8; ++r) {
            if (sel & (1u << r)) ++cur_.rows[r];
        }
    }

    void end_frame() {
        history_[cursor_] = cur_;
        cursor_ = (cursor_ + 1) % kWindowFrames;
        cur_ = {};
        detected_ = classify();
    }

    int scheme() const { return detected_; }

private:
    struct FrameSample {
        uint32_t kempston = 0;
        uint32_t rows[8]{};
    };

    int classify() const {
        uint32_t sum_kemp = 0;
        uint32_t sum_rows[8]{};
        for (const auto& f : history_) {
            sum_kemp += f.kempston;
            for (int r = 0; r < 8; ++r) sum_rows[r] += f.rows[r];
        }

        if (sum_kemp >= 4u) {
            return STORM_CTRL_SCHEME_KEMPSTON;
        }

        // Subtract baseline uniform full-keyboard ROM scan across all 8 rows
        uint32_t baseline = sum_rows[0];
        for (int r = 1; r < 8; ++r) {
            if (sum_rows[r] < baseline) baseline = sum_rows[r];
        }

        uint32_t ex[8]{};
        uint32_t total = 0;
        for (int r = 0; r < 8; ++r) {
            ex[r] = sum_rows[r] - baseline;
            total += ex[r];
        }
        if (total < 6u) {
            return STORM_CTRL_SCHEME_UNKNOWN;
        }

        // Rows: 0=CAPS..V, 1=A..G, 2=Q..T, 3=1..5, 4=6..0, 5=Y..P, 6=H..ENTER, 7=SPACE..B
        const uint32_t r3 = ex[3]; // 1..5
        const uint32_t r4 = ex[4]; // 6..0
        const uint32_t qaop = ex[1] + ex[2] + ex[5] + ex[7];
        const uint32_t zxkm = ex[0] + ex[6] + ex[7];

        if (r3 > 0 && r4 > 0 && (r3 + r4) * 2u >= total) {
            uint32_t lo = (r3 < r4) ? r3 : r4;
            uint32_t hi = (r3 > r4) ? r3 : r4;
            if (lo * 3u >= hi) {
                return STORM_CTRL_SCHEME_CURSOR;
            }
        }

        if (r4 >= 4u && r4 * 2u >= total && r3 * 3u < r4) {
            return STORM_CTRL_SCHEME_SINCLAIR_1;
        }
        if (r3 >= 4u && r3 * 2u >= total && r4 * 3u < r3) {
            return STORM_CTRL_SCHEME_SINCLAIR_2;
        }

        if (ex[1] > 0 && ex[2] > 0 && ex[5] > 0 && qaop * 3u >= total * 2u) {
            return STORM_CTRL_SCHEME_QAOP_SPACE;
        }
        if (ex[0] > 0 && (ex[6] > 0 || ex[7] > 0) &&
            (ex[1] + ex[2] == 0 || (ex[1] + ex[2]) * 3u < ex[0]) &&
            zxkm * 2u >= total) {
            return STORM_CTRL_SCHEME_ZX_KM;
        }
        return STORM_CTRL_SCHEME_UNKNOWN;
    }

    FrameSample history_[kWindowFrames]{};
    int cursor_ = 0;
    FrameSample cur_{};
    int detected_ = STORM_CTRL_SCHEME_UNKNOWN;
};

std::unique_ptr<ISpectrumEngine> create_fuse_engine();
std::unique_ptr<ISpectrumEngine> create_eo_engine();
std::unique_ptr<ISpectrumEngine> create_simcoupe_engine();
std::unique_ptr<ISpectrumEngine> create_sqlux_engine();
std::unique_ptr<ISpectrumEngine> create_next_atm_engine();

} // namespace storm

#endif /* STORM_ENGINE_INTERFACE_HPP */
