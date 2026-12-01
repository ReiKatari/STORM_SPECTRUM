#include "storm_internal.hpp"
#include <algorithm>
#include <cstring>

namespace storm {

namespace {

bool encode_xor_rle(const uint8_t* state, const uint8_t* kf, size_t size, std::vector<uint8_t>& out) {
    out.clear();
    size_t i = 0;
    while (i < size) {
        if (state[i] == kf[i]) {
            size_t z = 1;
            while (i + z + 8 <= size) {
                uint64_t w1 = 0, w2 = 0;
                std::memcpy(&w1, state + i + z, 8);
                std::memcpy(&w2, kf + i + z, 8);
                if (w1 != w2) break;
                z += 8;
            }
            while (i + z < size && state[i + z] == kf[i + z]) {
                ++z;
            }
            size_t rem = z;
            while (rem > 0) {
                if (rem >= 128u) {
                    size_t chunk = std::min<size_t>(rem, 128u + 65535u);
                    uint16_t ext = static_cast<uint16_t>(chunk - 128u);
                    out.push_back(0x7Fu);
                    out.push_back(static_cast<uint8_t>(ext & 0xFFu));
                    out.push_back(static_cast<uint8_t>(ext >> 8));
                    rem -= chunk;
                } else {
                    out.push_back(static_cast<uint8_t>(rem - 1u));
                    rem = 0;
                }
                if (out.size() >= size) return false;
            }
            i += z;
        } else {
            size_t lit = 1;
            while (i + lit < size && lit < 128u) {
                if (state[i + lit] == kf[i + lit]) {
                    // Break literal run if at least 3 consecutive unchanged bytes follow (or end of buffer)
                    if (i + lit + 1 == size ||
                        (i + lit + 3 <= size &&
                         state[i + lit + 1] == kf[i + lit + 1] &&
                         state[i + lit + 2] == kf[i + lit + 2])) {
                        break;
                    }
                }
                ++lit;
            }
            if (out.size() + 1u + lit >= size) return false;
            out.push_back(static_cast<uint8_t>(0x80u | (lit - 1u)));
            size_t base = out.size();
            out.resize(base + lit);
            for (size_t k = 0; k < lit; ++k) {
                out[base + k] = static_cast<uint8_t>(state[i + k] ^ kf[i + k]);
            }
            i += lit;
        }
    }
    return out.size() < size;
}

bool decode_xor_rle(const uint8_t* comp, size_t comp_size, size_t raw_size, std::vector<uint8_t>& out_state) {
    if (out_state.size() != raw_size) return false;
    size_t in_pos = 0;
    size_t out_pos = 0;
    while (in_pos < comp_size) {
        uint8_t tag = comp[in_pos++];
        if (tag < 0x7Fu) {
            size_t z = static_cast<size_t>(tag) + 1u;
            if (out_pos + z > raw_size) return false;
            out_pos += z;
        } else if (tag == 0x7Fu) {
            if (in_pos + 2u > comp_size) return false;
            uint16_t ext = static_cast<uint16_t>(comp[in_pos] | (static_cast<uint16_t>(comp[in_pos + 1u]) << 8));
            in_pos += 2u;
            size_t z = 128u + static_cast<size_t>(ext);
            if (out_pos + z > raw_size) return false;
            out_pos += z;
        } else {
            size_t lit = static_cast<size_t>(tag & 0x7Fu) + 1u;
            if (in_pos + lit > comp_size || out_pos + lit > raw_size) return false;
            for (size_t k = 0; k < lit; ++k) {
                out_state[out_pos++] ^= comp[in_pos++];
            }
        }
    }
    return out_pos == raw_size;
}

} // namespace

void RewindRingBuffer::configure(bool enabled, int buffer_mb, int interval) {
    enabled_ = enabled;
    interval_ = std::max(1, interval);
    int mb = std::clamp(buffer_mb, 1, 128);
    size_t target_bytes = static_cast<size_t>(mb) * 1024u * 1024u;
    if (target_bytes != max_bytes_) {
        max_bytes_ = target_bytes;
        ring_buf_.resize(max_bytes_);
        reset();
    }
}

void RewindRingBuffer::reset() {
    frame_divider_ = 0;
    frames_.clear();
    head_off_ = 0;
    tail_off_ = 0;
    used_bytes_ = 0;
    active_keyframe_.clear();
    active_kf_index_ = 0;
    active_kf_valid_ = false;
}

bool RewindRingBuffer::should_capture_frame() {
    if (!enabled_) return false;
    if (++frame_divider_ < interval_) return false;
    frame_divider_ = 0;
    return true;
}

void RewindRingBuffer::ring_write(uint32_t off, const uint8_t* src, uint32_t len) {
    if (len == 0 || max_bytes_ == 0) return;
    uint32_t first = static_cast<uint32_t>(std::min<size_t>(len, max_bytes_ - off));
    std::memcpy(ring_buf_.data() + off, src, first);
    if (len > first) {
        std::memcpy(ring_buf_.data(), src + first, len - first);
    }
}

void RewindRingBuffer::ring_read(uint32_t off, uint8_t* dst, uint32_t len) const {
    if (len == 0 || max_bytes_ == 0) return;
    uint32_t first = static_cast<uint32_t>(std::min<size_t>(len, max_bytes_ - off));
    std::memcpy(dst, ring_buf_.data() + off, first);
    if (len > first) {
        std::memcpy(dst + first, ring_buf_.data(), len - first);
    }
}

void RewindRingBuffer::evict_front_group() {
    if (frames_.empty() || max_bytes_ == 0) return;
    auto pop_one = [&]() {
        const FrameMeta& f = frames_.front();
        used_bytes_ -= f.payload_size;
        head_off_ = static_cast<uint32_t>((static_cast<size_t>(head_off_) + f.payload_size) % max_bytes_);
        bool was_kf = (f.is_keyframe != 0);
        frames_.erase(frames_.begin());
        if (active_kf_index_ > 0) {
            --active_kf_index_;
        } else {
            active_kf_valid_ = false;
        }
        return was_kf;
    };

    bool was_kf = pop_one();
    if (was_kf) {
        while (!frames_.empty() && !frames_.front().is_keyframe) {
            pop_one();
        }
    }
    if (frames_.empty()) {
        head_off_ = 0;
        tail_off_ = 0;
        used_bytes_ = 0;
        active_kf_valid_ = false;
    }
}

bool RewindRingBuffer::ensure_active_keyframe() {
    if (frames_.empty()) {
        active_kf_valid_ = false;
        return false;
    }
    if (active_kf_valid_ && active_kf_index_ < frames_.size() && frames_[active_kf_index_].is_keyframe) {
        return true;
    }
    for (size_t i = frames_.size(); i-- > 0;) {
        if (frames_[i].is_keyframe) {
            const FrameMeta& kf = frames_[i];
            active_keyframe_.resize(kf.raw_size);
            ring_read(kf.offset, active_keyframe_.data(), kf.payload_size);
            active_kf_index_ = i;
            active_kf_valid_ = true;
            return true;
        }
    }
    active_kf_valid_ = false;
    return false;
}

void RewindRingBuffer::push_state(const uint8_t* state, size_t size) {
    if (!enabled_ || !state || size == 0) return;
    if (max_bytes_ == 0) configure(true, 16, interval_);
    if (size > max_bytes_) return;

    bool store_as_keyframe = true;
    const uint8_t* payload_ptr = state;
    uint32_t payload_len = static_cast<uint32_t>(size);

    if (ensure_active_keyframe()) {
        size_t frames_since_kf = frames_.size() - 1u - active_kf_index_;
        if (frames_since_kf + 1u < static_cast<size_t>(kKeyframeInterval) && active_keyframe_.size() == size) {
            scratch_rle_.reserve(size);
            if (encode_xor_rle(state, active_keyframe_.data(), size, scratch_rle_)) {
                // Verify active keyframe will NOT be evicted to fit this delta
                size_t bytes_before_kf = 0;
                for (size_t i = 0; i < active_kf_index_; ++i) {
                    bytes_before_kf += frames_[i].payload_size;
                }
                if (used_bytes_ - bytes_before_kf + scratch_rle_.size() <= max_bytes_) {
                    store_as_keyframe = false;
                    payload_ptr = scratch_rle_.data();
                    payload_len = static_cast<uint32_t>(scratch_rle_.size());
                }
            }
        }
    }

    while (used_bytes_ + payload_len > max_bytes_ && !frames_.empty()) {
        evict_front_group();
    }
    if (used_bytes_ + payload_len > max_bytes_) return;

    uint32_t off = tail_off_;
    ring_write(off, payload_ptr, payload_len);
    tail_off_ = static_cast<uint32_t>((static_cast<size_t>(tail_off_) + payload_len) % max_bytes_);
    used_bytes_ += payload_len;

    FrameMeta meta{};
    meta.offset = off;
    meta.payload_size = payload_len;
    meta.raw_size = static_cast<uint32_t>(size);
    meta.is_keyframe = store_as_keyframe ? 1 : 0;
    meta.is_compressed = store_as_keyframe ? 0 : 1;
    frames_.push_back(meta);

    if (store_as_keyframe) {
        active_keyframe_.assign(state, state + size);
        active_kf_index_ = frames_.size() - 1u;
        active_kf_valid_ = true;
    }
}

bool RewindRingBuffer::pop_state(std::vector<uint8_t>& out_state) {
    if (!enabled_ || frames_.empty()) return false;

    const FrameMeta meta = frames_.back();
    if (meta.is_keyframe || !meta.is_compressed) {
        out_state.resize(meta.raw_size);
        ring_read(meta.offset, out_state.data(), meta.payload_size);
        tail_off_ = meta.offset;
        used_bytes_ -= meta.payload_size;
        frames_.pop_back();
        if (frames_.empty()) {
            head_off_ = 0;
            tail_off_ = 0;
            used_bytes_ = 0;
            active_kf_valid_ = false;
        } else if (active_kf_index_ >= frames_.size()) {
            active_kf_valid_ = false;
        }
        return true;
    }

    if (!ensure_active_keyframe() || active_keyframe_.size() != meta.raw_size) {
        return false;
    }

    scratch_rle_.resize(meta.payload_size);
    ring_read(meta.offset, scratch_rle_.data(), meta.payload_size);
    out_state.assign(active_keyframe_.begin(), active_keyframe_.end());
    if (!decode_xor_rle(scratch_rle_.data(), meta.payload_size, meta.raw_size, out_state)) {
        return false;
    }

    tail_off_ = meta.offset;
    used_bytes_ -= meta.payload_size;
    frames_.pop_back();
    return true;
}

} // namespace storm
