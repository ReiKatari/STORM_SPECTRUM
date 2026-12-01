#include "storm_internal.hpp"
#include <algorithm>
#include <cmath>
#include <cstring>

namespace storm {

void AudioDsp::reset() {
    hp_prev_in_l = 0.0f;
    hp_prev_in_r = 0.0f;
    hp_prev_out_l = 0.0f;
    hp_prev_out_r = 0.0f;
    dc_acc_l = 0.0f;
    dc_acc_r = 0.0f;
    std::memset(hist_l, 0, sizeof(hist_l));
    std::memset(hist_r, 0, sizeof(hist_r));
    frac_pos = 0.0f;
    buffer_fill_ratio = 0.5f;
    smoothed_fill_ratio = 0.5f;
    ring_read = 0;
    ring_write = 0;
    ring_count = 0;
}

void AudioDsp::ensure_capacity(size_t max_frames) {
    size_t needed = std::max<size_t>(max_frames, 16384) * 2u;
    if (out_ring.size() < needed) {
        out_ring.assign(needed, 0);
        ring_read = 0;
        ring_write = 0;
        ring_count = 0;
    }
    if (scratch_l.capacity() < 8192u) scratch_l.reserve(8192u);
    if (scratch_r.capacity() < 8192u) scratch_r.reserve(8192u);
}

namespace {
inline float hermite4(float x, float y0, float y1, float y2, float y3) {
    float c0 = y1;
    float c1 = 0.5f * (y2 - y0);
    float c2 = y0 - 2.5f * y1 + 2.0f * y2 - 0.5f * y3;
    float c3 = 0.5f * (y3 - y0) + 1.5f * (y1 - y2);
    return ((c3 * x + c2) * x + c1) * x + c0;
}

inline int16_t clamp_round_i16(float v) {
    float clamped = std::clamp(v, -32768.0f, 32767.0f);
    return static_cast<int16_t>(clamped >= 0.0f ? (clamped + 0.5f) : (clamped - 0.5f));
}
} // namespace

void AudioDsp::push_source_frames(const int16_t* src_interleaved, int src_frames,
                                  double src_rate, const StormSpectrumConfig& cfg) {
    if (!src_interleaved || src_frames <= 0 || src_rate <= 100.0) return;
    ensure_capacity(32768);

    const double target_rate = 48000.0;
    smoothed_fill_ratio = smoothed_fill_ratio * 0.90f + std::clamp(buffer_fill_ratio, 0.0f, 1.0f) * 0.10f;
    const float max_skew = std::clamp(cfg.drc_max_skew > 0.0f ? cfg.drc_max_skew : 0.015f, 0.001f, 0.08f);
    const float drc_err = std::clamp(0.5f - smoothed_fill_ratio, -1.0f, 1.0f);
    const double drc_enable = cfg.dynamic_rate_control ? 1.0 : 0.0;
    const double skew = 1.0 + drc_enable * static_cast<double>(drc_err * max_skew);

    const double step = src_rate / (target_rate * skew);
    const float fstep = static_cast<float>(step);
    const float gain = std::clamp(cfg.master_volume > 0.0f ? cfg.master_volume : 1.0f, 0.0f, 2.5f);

    const float hp_coeff = (cfg.audio_highpass_mode == STORM_AUDIO_HIGHPASS_ACCURATE) ? 0.996f
                         : (cfg.audio_highpass_mode == STORM_AUDIO_HIGHPASS_REMOVE_DC) ? 0.9992f
                         : 0.0f;
    const float hp_mix = (cfg.audio_highpass_mode != STORM_AUDIO_HIGHPASS_OFF) ? 1.0f : 0.0f;
    const size_t cap_frames = out_ring.size() / 2u;

    auto push_sample = [&](float fl, float fr) {
        const float ol = hp_coeff * (hp_prev_out_l + fl - hp_prev_in_l);
        const float or_ = hp_coeff * (hp_prev_out_r + fr - hp_prev_in_r);
        hp_prev_in_l = fl;
        hp_prev_in_r = fr;
        hp_prev_out_l = ol;
        hp_prev_out_r = or_;
        fl += hp_mix * (ol - fl);
        fr += hp_mix * (or_ - fr);

        if (ring_count >= cap_frames) {
            ring_read = (ring_read + 1u) % cap_frames;
            --ring_count;
        }
        out_ring[ring_write * 2u] = clamp_round_i16(fl * gain);
        out_ring[ring_write * 2u + 1u] = clamp_round_i16(fr * gain);
        ring_write = (ring_write + 1u) % cap_frames;
        ++ring_count;
    };

    if (cfg.audio_interp_mode == STORM_AUDIO_INTERP_NEAREST) {
        for (int i = 0; i < src_frames; ++i) {
            hist_l[0] = hist_l[1]; hist_l[1] = hist_l[2]; hist_l[2] = hist_l[3];
            hist_r[0] = hist_r[1]; hist_r[1] = hist_r[2]; hist_r[2] = hist_r[3];
            hist_l[3] = static_cast<float>(src_interleaved[i * 2]);
            hist_r[3] = static_cast<float>(src_interleaved[i * 2 + 1]);
            while (frac_pos < 1.0f) {
                push_sample(hist_l[2], hist_r[2]);
                frac_pos += fstep;
            }
            frac_pos -= 1.0f;
        }
    } else if (cfg.audio_interp_mode == STORM_AUDIO_INTERP_LINEAR) {
        for (int i = 0; i < src_frames; ++i) {
            hist_l[0] = hist_l[1]; hist_l[1] = hist_l[2]; hist_l[2] = hist_l[3];
            hist_r[0] = hist_r[1]; hist_r[1] = hist_r[2]; hist_r[2] = hist_r[3];
            hist_l[3] = static_cast<float>(src_interleaved[i * 2]);
            hist_r[3] = static_cast<float>(src_interleaved[i * 2 + 1]);
            while (frac_pos < 1.0f) {
                float fl = hist_l[1] + (hist_l[2] - hist_l[1]) * frac_pos;
                float fr = hist_r[1] + (hist_r[2] - hist_r[1]) * frac_pos;
                push_sample(fl, fr);
                frac_pos += fstep;
            }
            frac_pos -= 1.0f;
        }
    } else {
        for (int i = 0; i < src_frames; ++i) {
            hist_l[0] = hist_l[1]; hist_l[1] = hist_l[2]; hist_l[2] = hist_l[3];
            hist_r[0] = hist_r[1]; hist_r[1] = hist_r[2]; hist_r[2] = hist_r[3];
            hist_l[3] = static_cast<float>(src_interleaved[i * 2]);
            hist_r[3] = static_cast<float>(src_interleaved[i * 2 + 1]);
            while (frac_pos < 1.0f) {
                float fl = hermite4(frac_pos, hist_l[0], hist_l[1], hist_l[2], hist_l[3]);
                float fr = hermite4(frac_pos, hist_r[0], hist_r[1], hist_r[2], hist_r[3]);
                push_sample(fl, fr);
                frac_pos += fstep;
            }
            frac_pos -= 1.0f;
        }
    }
}

int AudioDsp::read_frames(int16_t* dst_interleaved, int max_frames) {
    if (!dst_interleaved || max_frames <= 0 || out_ring.empty()) return 0;
    size_t cap_frames = out_ring.size() / 2u;
    int n = static_cast<int>(std::min<size_t>(ring_count, static_cast<size_t>(max_frames)));
    for (int i = 0; i < n; ++i) {
        dst_interleaved[i * 2] = out_ring[ring_read * 2u];
        dst_interleaved[i * 2 + 1] = out_ring[ring_read * 2u + 1u];
        ring_read = (ring_read + 1u) % cap_frames;
    }
    ring_count -= static_cast<size_t>(n);
    return n;
}

void VideoPostProcessor::reset() {
    work_frame.clear();
}

void VideoPostProcessor::process_frame(const uint32_t* src_rgba, int w, int h,
                                       int palette_mode,
                                       int video_filter,
                                       uint32_t* dst, int dst_stride_px, int pixel_format) {
    if (!src_rgba || !dst || w <= 0 || h <= 0 || dst_stride_px < w) return;

    const bool swap_rb = (pixel_format == STORM_PIXEL_FORMAT_BGRA8888);
    const bool crt_scan = (video_filter == STORM_VIDEO_FILTER_CRT_SCANLINES);
    const bool lcd_grid = (video_filter == STORM_VIDEO_FILTER_LCD_GRID);

    for (int y = 0; y < h; ++y) {
        const uint32_t* srow = src_rgba + static_cast<size_t>(y) * static_cast<size_t>(w);
        uint32_t* drow = dst + static_cast<size_t>(y) * static_cast<size_t>(dst_stride_px);
        const float scan_mul = (crt_scan && (y & 1)) ? 0.78f : (lcd_grid && (y & 1)) ? 0.88f : 1.0f;

        for (int x = 0; x < w; ++x) {
            uint32_t p = srow[x];
            uint32_t r = p & 0xFFu;
            uint32_t g = (p >> 8) & 0xFFu;
            uint32_t b = (p >> 16) & 0xFFu;

            if (palette_mode == STORM_PALETTE_MONO_GREEN) {
                uint32_t luma = (r * 77u + g * 150u + b * 29u) >> 8;
                r = luma >> 3;
                g = luma;
                b = luma >> 2;
            } else if (palette_mode == STORM_PALETTE_MONO_AMBER) {
                uint32_t luma = (r * 77u + g * 150u + b * 29u) >> 8;
                r = luma;
                g = (luma * 184u) >> 8;
                b = luma >> 4;
            } else if (palette_mode == STORM_PALETTE_MONO_WHITE) {
                uint32_t luma = (r * 77u + g * 150u + b * 29u) >> 8;
                r = luma;
                g = luma;
                b = luma;
            } else if (palette_mode == STORM_PALETTE_PAL_COMPOSITE) {
                // Warm PAL chroma softening
                r = std::min(255u, (r * 250u + g * 8u) >> 8);
                g = std::min(255u, (g * 248u + b * 8u) >> 8);
                b = std::min(255u, (b * 244u + r * 8u) >> 8);
            }

            if (scan_mul < 0.99f) {
                r = static_cast<uint32_t>(r * scan_mul);
                g = static_cast<uint32_t>(g * scan_mul);
                b = static_cast<uint32_t>(b * scan_mul);
            }

            if (swap_rb) {
                drow[x] = b | (g << 8) | (r << 16) | 0xFF000000u;
            } else {
                drow[x] = r | (g << 8) | (b << 16) | 0xFF000000u;
            }
        }
    }
}

} // namespace storm
