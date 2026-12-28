#include "storm_internal.hpp"
#include "StormAudioStereoPanorama.hpp"
#include <algorithm>
#include <cmath>
#include <cstring>

namespace storm {

void AudioDsp::init_wsola_tables() {
    wsola_prev_tail_.assign(kWsolaOverlap * 2u, 0.0f);
    wsola_hann_in_.resize(kWsolaOverlap);
    wsola_hann_out_.resize(kWsolaOverlap);
    constexpr float kPi = 3.14159265358979323846f;
    for (size_t i = 0; i < kWsolaOverlap; ++i) {
        const float w = 0.5f * (1.0f - std::cos(kPi * static_cast<float>(i) / static_cast<float>(kWsolaOverlap)));
        wsola_hann_in_[i] = w;
        wsola_hann_out_[i] = 1.0f - w;
    }
    if (wsola_in_.capacity() < 8192u * 2u) wsola_in_.reserve(8192u * 2u);
    if (resamp_scratch_.capacity() < 4096u * 2u) resamp_scratch_.reserve(4096u * 2u);
}

void AudioDsp::reset_wsola_state() {
    wsola_in_.clear();
    wsola_head_ = 0;
    if (!wsola_prev_tail_.empty()) {
        std::fill(wsola_prev_tail_.begin(), wsola_prev_tail_.end(), 0.0f);
    }
    wsola_cursor_ = 0;
    wsola_acc_ = 0.0;
    wsola_primed_ = false;
}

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
    buffer_fill_ratio_.store(0.5f, std::memory_order_relaxed);
    smoothed_fill_ratio = 0.5f;
    rewind_active_.store(false, std::memory_order_release);
    fast_forward_mult_.store(1.0f, std::memory_order_release);
    user_muted_.store(false, std::memory_order_release);
    gain_ = 1.0f;
    last_out_l_ = 0;
    last_out_r_ = 0;
    panorama_state_.reset();
    reset_wsola_state();
    clear_ring();
}

void AudioDsp::clear_ring() {
    // Request consumer to drop queued frames cleanly without violating SPSC ownership of ring_read_
    clear_req_gen_.fetch_add(1u, std::memory_order_release);
    buffer_fill_ratio_.store(0.5f, std::memory_order_relaxed);
}

void AudioDsp::flush_rewind_audio() {
    reset_wsola_state();
    clear_ring();
}

void AudioDsp::flush_on_ff_exit() {
    reset_wsola_state();
    clear_ring();
}

void AudioDsp::set_stereo_panorama(int level_0_to_12) {
    stereo_panorama_level_.store(std::clamp(level_0_to_12, 0, 12), std::memory_order_release);
}

size_t AudioDsp::trim_ring_buffer(size_t& r, size_t w) {
    const size_t queued = w - r;
    if (queued <= kMaxBufferedFrames) {
        return 0u;
    }
    return storm::audio::storm_trim_ring_overrun(
        queued,
        48000,
        96,
        48,
        [&](size_t drop) {
            r += drop;
            ring_read_.store(r, std::memory_order_release);
        }
    );
}

void AudioDsp::set_buffer_fill_ratio(float fill_ratio) {
    if (!std::isfinite(fill_ratio)) return;
    buffer_fill_ratio_.store(std::clamp(fill_ratio, 0.0f, 1.0f), std::memory_order_relaxed);
}

float AudioDsp::get_buffer_fill_ratio() const {
    const size_t avail = available_frames();
    const size_t drc_span = std::max<size_t>(1u, static_cast<size_t>(48000.0 * 0.064));
    return std::clamp(static_cast<float>(avail) / static_cast<float>(drc_span), 0.0f, 1.0f);
}

size_t AudioDsp::available_frames() const {
    const size_t w = ring_write_.load(std::memory_order_acquire);
    const size_t r = ring_read_.load(std::memory_order_acquire);
    return w - r;
}

void AudioDsp::set_rewind_active(bool active) {
    const bool prev = rewind_active_.exchange(active, std::memory_order_acq_rel);
    if (active && !prev) {
        reset_wsola_state();
    }
}

void AudioDsp::set_fast_forward_mult(float mult) {
    if (!std::isfinite(mult)) mult = 1.0f;
    const float clamped = (mult <= 0.0f) ? 16.0f : std::clamp(mult, 0.25f, 16.0f);
    const float prev = fast_forward_mult_.exchange(clamped, std::memory_order_acq_rel);
    auto is_wsola = [](float v) { return (v <= 0.0f) || (v >= 0.25f && v <= 0.97f) || (v >= 1.03f); };
    const bool was_wsola = is_wsola(prev);
    const bool now_wsola = is_wsola(clamped);
    if (was_wsola && !now_wsola) {
        flush_on_ff_exit();
    } else if (was_wsola != now_wsola) {
        reset_wsola_state();
    }
}

void AudioDsp::set_muted(bool muted) {
    const bool prev = user_muted_.exchange(muted, std::memory_order_acq_rel);
    if (muted && !prev) {
        clear_ring();
    }
}

void AudioDsp::ensure_capacity(size_t /*max_frames*/) {
    constexpr size_t kNeeded = kRingCapacityFrames * 2u;
    if (out_ring.size() != kNeeded) {
        out_ring.assign(kNeeded, 0);
        ring_read_.store(0, std::memory_order_relaxed);
        ring_write_.store(0, std::memory_order_relaxed);
        clear_req_gen_.store(0, std::memory_order_relaxed);
        clear_ack_gen_ = 0;
    }
    if (scratch_l.capacity() < 8192u) scratch_l.reserve(8192u);
    if (scratch_r.capacity() < 8192u) scratch_r.reserve(8192u);
    if (wsola_hann_in_.size() != kWsolaOverlap) {
        init_wsola_tables();
    }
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

void AudioDsp::write_ring_sample_f32(float fl, float fr, float gain) {
    if (out_ring.size() != kRingCapacityFrames * 2u) return;
    const size_t w = ring_write_.load(std::memory_order_relaxed);
    const size_t r = ring_read_.load(std::memory_order_acquire);
    // Strict SPSC: producer never modifies ring_read_; drop newest sample only if completely full
    if ((w - r) >= kRingCapacityFrames - 1u) {
        return;
    }
    const size_t slot = w & kRingMask;
    out_ring[slot * 2u] = clamp_round_i16(fl * gain);
    out_ring[slot * 2u + 1u] = clamp_round_i16(fr * gain);
    ring_write_.store(w + 1u, std::memory_order_release);
}

void AudioDsp::apply_wsola_stretch(const float* src_48k, int frames, float tempo) {
    if (!src_48k || frames <= 0) return;
    if (wsola_hann_in_.size() != kWsolaOverlap) {
        init_wsola_tables();
    }

    wsola_in_.insert(wsola_in_.end(), src_48k, src_48k + static_cast<size_t>(frames) * 2u);

    constexpr size_t kMaxWsolaInFrames = 16384u;
    size_t total_frames = wsola_in_.size() / 2u;
    size_t in_frames = (total_frames > wsola_head_) ? (total_frames - wsola_head_) : 0u;
    if (in_frames > kMaxWsolaInFrames) {
        const size_t excess = in_frames - kMaxWsolaInFrames;
        wsola_head_ += excess;
        wsola_cursor_ = (wsola_cursor_ > excess) ? (wsola_cursor_ - excess) : 0u;
        in_frames = kMaxWsolaInFrames;
    }

    const float* prev_ptr = wsola_prev_tail_.data();
    while (in_frames >= wsola_cursor_ + kWsolaSeek + kWsolaWin) {
        size_t best_off = wsola_cursor_;
        const float* in_ptr = wsola_in_.data() + wsola_head_ * 2u;

        if (wsola_primed_) {
            double prev_energy = 0.0;
            for (size_t i = 0; i < kWsolaOverlap; i += 4) {
                const float pl = prev_ptr[i * 2u + 0];
                const float pr = prev_ptr[i * 2u + 1];
                prev_energy += static_cast<double>(pl) * pl + static_cast<double>(pr) * pr;
            }

            if (prev_energy > 1e-2) {
                const size_t max_off = (in_frames >= kWsolaWin)
                    ? std::min(wsola_cursor_ + kWsolaSeek, in_frames - kWsolaWin)
                    : 0u;
                const size_t min_off = std::min((wsola_cursor_ > kWsolaSeek) ? (wsola_cursor_ - kWsolaSeek) : 0u, max_off);

                auto eval_score = [&](size_t off, size_t stride) -> double {
                    const float* cand = in_ptr + off * 2u;
                    double dot = 0.0;
                    double cand_e = 0.0;
                    for (size_t i = 0; i < kWsolaOverlap; i += stride) {
                        const float pl = prev_ptr[i * 2u + 0];
                        const float pr = prev_ptr[i * 2u + 1];
                        const float cl = cand[i * 2u + 0];
                        const float cr = cand[i * 2u + 1];
                        dot += static_cast<double>(pl) * cl + static_cast<double>(pr) * cr;
                        cand_e += static_cast<double>(cl) * cl + static_cast<double>(cr) * cr;
                    }
                    if (dot <= 0.0 || cand_e < 1e-2) return -1e30;
                    return (dot * dot) / cand_e;
                };

                size_t coarse_best = std::clamp(wsola_cursor_, min_off, max_off);
                double best_score = -1e31;
                for (size_t off = min_off; off <= max_off; off += 4u) {
                    const double sc = eval_score(off, 4u);
                    if (sc > best_score) {
                        best_score = sc;
                        coarse_best = off;
                    }
                }

                const size_t fine_lo = (coarse_best > min_off + 3u) ? (coarse_best - 3u) : min_off;
                const size_t fine_hi = std::min(max_off, coarse_best + 3u);
                best_off = coarse_best;
                best_score = -1e31;
                for (size_t off = fine_lo; off <= fine_hi; ++off) {
                    const double sc = eval_score(off, 2u);
                    if (sc > best_score) {
                        best_score = sc;
                        best_off = off;
                    }
                }
            }
        }

        if (best_off + kWsolaWin > in_frames) {
            break;
        }

        const float* win_ptr = in_ptr + best_off * 2u;
        for (size_t i = 0; i < kWsolaOverlap; ++i) {
            const float fi = wsola_hann_in_[i];
            const float fo = wsola_hann_out_[i];
            const float ol = prev_ptr[i * 2u + 0] * fo + win_ptr[i * 2u + 0] * fi;
            const float or_ = prev_ptr[i * 2u + 1] * fo + win_ptr[i * 2u + 1] * fi;
            write_ring_sample_f32(ol, or_, 1.0f);
        }

        std::memcpy(wsola_prev_tail_.data(),
                    win_ptr + kWsolaOverlap * 2u,
                    kWsolaOverlap * 2u * sizeof(float));
        wsola_primed_ = true;

        const float eff_tempo = (tempo <= 0.0f || tempo > 8.0f) ? 8.0f : std::clamp(tempo, 0.25f, 8.0f);
        wsola_acc_ += static_cast<double>(kWsolaHopOut) * static_cast<double>(eff_tempo);
        const size_t ha = static_cast<size_t>(wsola_acc_);
        wsola_acc_ -= static_cast<double>(ha);
        wsola_cursor_ += ha;

        if (wsola_cursor_ > kWsolaSeek + 2048u) {
            const size_t drop = std::min(wsola_cursor_ - kWsolaSeek, in_frames);
            wsola_head_ += drop;
            wsola_cursor_ -= drop;
            in_frames = (wsola_in_.size() / 2u > wsola_head_) ? (wsola_in_.size() / 2u - wsola_head_) : 0u;
        }
    }

    // Amortized compaction only when prefix exceeds 8192 frames
    if (wsola_head_ >= 8192u) {
        const size_t total_f = wsola_in_.size() / 2u;
        const size_t clamped_head = std::min(wsola_head_, total_f);
        const size_t keep_floats = (total_f - clamped_head) * 2u;
        if (keep_floats > 0) {
            std::memmove(wsola_in_.data(), wsola_in_.data() + clamped_head * 2u, keep_floats * sizeof(float));
        }
        wsola_in_.resize(keep_floats);
        wsola_head_ = 0;
    }
}

void AudioDsp::push_source_frames(const int16_t* src_interleaved, int src_frames,
                                  double src_rate, const StormSpectrumConfig& cfg) {
    if (!src_interleaved || src_frames <= 0 || src_rate <= 100.0) return;
    ensure_capacity(32768);

    const float ff = fast_forward_mult_.load(std::memory_order_acquire);
    const bool rw = rewind_active_.load(std::memory_order_acquire);
    const bool muted = user_muted_.load(std::memory_order_acquire) || (cfg.master_volume <= 0.001f);
    if (rw || muted) {
        return;
    }

    const bool use_wsola = (ff <= 0.0f) || (ff >= 0.25f && ff <= 0.97f) || (ff >= 1.03f);
    const double target_rate = 48000.0;
    const float live_fill = buffer_fill_ratio_.load(std::memory_order_relaxed);
    smoothed_fill_ratio = smoothed_fill_ratio * 0.90f + std::clamp(live_fill, 0.0f, 1.0f) * 0.10f;
    const float max_skew = std::clamp(cfg.drc_max_skew > 0.0f ? cfg.drc_max_skew : 0.015f, 0.001f, 0.08f);
    const float drc_err = std::clamp(0.5f - smoothed_fill_ratio, -1.0f, 1.0f);
    const double drc_enable = (cfg.dynamic_rate_control && !use_wsola) ? 1.0 : 0.0;
    const double skew = 1.0 + drc_enable * static_cast<double>(drc_err * max_skew);

    const double step = src_rate / (target_rate * skew);
    const float fstep = static_cast<float>(step);
    const float gain = std::clamp(cfg.master_volume > 0.0f ? cfg.master_volume : 1.0f, 0.0f, 2.5f);

    const float hp_coeff = (cfg.audio_highpass_mode == STORM_AUDIO_HIGHPASS_ACCURATE) ? 0.996f
                         : (cfg.audio_highpass_mode == STORM_AUDIO_HIGHPASS_REMOVE_DC) ? 0.9992f
                         : 0.0f;
    const float hp_mix = (cfg.audio_highpass_mode != STORM_AUDIO_HIGHPASS_OFF) ? 1.0f : 0.0f;

    if (use_wsola) {
        resamp_scratch_.clear();
        resamp_scratch_.reserve(static_cast<size_t>(static_cast<double>(src_frames) / std::max(step, 0.1)) * 2u + 16u);
    }

    auto push_sample = [&](float fl, float fr) {
        const float ol = hp_coeff * (hp_prev_out_l + fl - hp_prev_in_l);
        const float or_ = hp_coeff * (hp_prev_out_r + fr - hp_prev_in_r);
        hp_prev_in_l = fl;
        hp_prev_in_r = fr;
        hp_prev_out_l = ol;
        hp_prev_out_r = or_;
        fl += hp_mix * (ol - fl);
        fr += hp_mix * (or_ - fr);

        if (use_wsola) {
            resamp_scratch_.push_back(fl * gain);
            resamp_scratch_.push_back(fr * gain);
        } else {
            write_ring_sample_f32(fl, fr, gain);
        }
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

    if (use_wsola && !resamp_scratch_.empty()) {
        apply_wsola_stretch(resamp_scratch_.data(), static_cast<int>(resamp_scratch_.size() / 2u), ff);
    }
}

int AudioDsp::read_frames(int16_t* dst_interleaved, int max_frames) {
    if (!dst_interleaved || max_frames <= 0 || out_ring.size() != kRingCapacityFrames * 2u) return 0;

    // Handle lock-free clear request strictly on the consumer thread
    size_t r = ring_read_.load(std::memory_order_relaxed);
    const size_t w = ring_write_.load(std::memory_order_acquire);
    const uint32_t req_gen = clear_req_gen_.load(std::memory_order_acquire);
    if (req_gen != clear_ack_gen_) {
        clear_ack_gen_ = req_gen;
        r = w;
        ring_read_.store(r, std::memory_order_release);
        gain_ = 0.0f;
        last_out_l_ = 0;
        last_out_r_ = 0;
    } else {
        trim_ring_buffer(r, w);
    }

    const bool rw = rewind_active_.load(std::memory_order_acquire);
    const bool um = user_muted_.load(std::memory_order_acquire);
    const float ff = fast_forward_mult_.load(std::memory_order_acquire);
    const bool want_mute = rw || um;
    const float speed_atten = (ff <= 0.0f || ff > 6.5f) ? 0.55f : (ff > 4.5f ? 0.80f : 1.0f);
    const float target_gain = want_mute ? 0.0f : speed_atten;
    constexpr float kFadeStep = 1.0f / static_cast<float>(kFadeFrames);

    const size_t avail = w - r;
    const int n = static_cast<int>(std::min<size_t>(avail, static_cast<size_t>(max_frames)));
    for (int i = 0; i < n; ++i) {
        if (gain_ < target_gain) {
            gain_ = std::min(target_gain, gain_ + kFadeStep);
        } else if (gain_ > target_gain) {
            gain_ = std::max(target_gain, gain_ - kFadeStep);
        }
        const size_t slot = (r + static_cast<size_t>(i)) & kRingMask;
        int16_t l = out_ring[slot * 2u];
        int16_t rch = out_ring[slot * 2u + 1u];
        if (gain_ < 0.9999f) {
            l = static_cast<int16_t>(static_cast<float>(l) * gain_);
            rch = static_cast<int16_t>(static_cast<float>(rch) * gain_);
        }
        dst_interleaved[i * 2] = l;
        dst_interleaved[i * 2 + 1] = rch;
    }
    const size_t next_r = r + static_cast<size_t>(n);
    ring_read_.store(next_r, std::memory_order_release);

    // Continuously feed live buffer fill ratio into DRC (SPEC-005)
    const size_t remain_after = w - next_r;
    const float fill = std::clamp(static_cast<float>(remain_after) / static_cast<float>(kDrcTargetWindowFrames), 0.0f, 1.0f);
    buffer_fill_ratio_.store(fill, std::memory_order_relaxed);

    if (n > 0) {
        const int pano_level = stereo_panorama_level_.load(std::memory_order_acquire);
        const float pano_sr = panorama_sample_rate_hz_.load(std::memory_order_relaxed);
        panorama_state_.set_sample_rate(pano_sr);
        if (pano_level > 0) {
            storm::audio::storm_apply_stereo_panorama_s16(
                dst_interleaved,
                static_cast<size_t>(n),
                pano_level,
                panorama_state_,
                pano_sr,
                true
            );
        }
        last_out_l_ = dst_interleaved[(n - 1) * 2];
        last_out_r_ = dst_interleaved[(n - 1) * 2 + 1];
    } else if (want_mute) {
        gain_ = 0.0f;
    }

    if (n < max_frames && (last_out_l_ != 0 || last_out_r_ != 0)) {
        const int remain = max_frames - n;
        const int ramp = std::min(remain, kFadeFrames);
        int16_t* tail = dst_interleaved + static_cast<size_t>(n) * 2u;
        for (int i = 0; i < ramp; ++i) {
            const float decay = static_cast<float>(ramp - 1 - i) / static_cast<float>(ramp);
            tail[i * 2 + 0] = static_cast<int16_t>(last_out_l_ * decay);
            tail[i * 2 + 1] = static_cast<int16_t>(last_out_r_ * decay);
        }
        if (remain > ramp) {
            std::memset(tail + ramp * 2, 0, static_cast<size_t>(remain - ramp) * 2u * sizeof(int16_t));
        }
        last_out_l_ = 0;
        last_out_r_ = 0;
    }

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
    if ((palette_mode == STORM_PALETTE_RGB_ACCURATE || palette_mode == STORM_PALETTE_ULAPLUS) && !crt_scan && !lcd_grid) {
        if (swap_rb) {
            if (dst_stride_px == w) {
                swizzle_rgba_to_bgra(src_rgba, dst, w * h, true);
            } else {
                for (int y = 0; y < h; ++y) {
                    swizzle_rgba_to_bgra(src_rgba + static_cast<size_t>(y) * w,
                                         dst + static_cast<size_t>(y) * dst_stride_px, w, true);
                }
            }
        } else if (dst_stride_px == w) {
            std::memcpy(dst, src_rgba, static_cast<size_t>(w) * static_cast<size_t>(h) * sizeof(uint32_t));
        } else {
            for (int y = 0; y < h; ++y) {
                std::memcpy(dst + static_cast<size_t>(y) * dst_stride_px,
                            src_rgba + static_cast<size_t>(y) * w,
                            static_cast<size_t>(w) * sizeof(uint32_t));
            }
        }
        return;
    }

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
