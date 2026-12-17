#include "storm_engine_interface.hpp"
#include "../compiler/storm_compiler.hpp"
#include "../roms/storm_embedded_roms.h"
#include <algorithm>
#include <array>
#include <cctype>
#include <cmath>
#include <cstring>
#include <deque>
#include <vector>

namespace storm {

namespace {

// Standard ZX Spectrum 16-color RGBA palette (0xAABBGGRR)
constexpr uint32_t kZxPalette[16] = {
    0xFF000000u, 0xFFD70000u, 0xFF0000D7u, 0xFFD700D7u,
    0xFF00D700u, 0xFFD7D700u, 0xFF00D7D7u, 0xFFD7D7D7u,
    0xFF000000u, 0xFFFF0000u, 0xFF0000FFu, 0xFFFF00FFu,
    0xFF00FF00u, 0xFFFFFF00u, 0xFF00FFFFu, 0xFFFFFFFFu,
};

inline uint32_t rgb332_to_rgba(uint8_t c) {
    uint32_t r = ((c >> 5) & 7u) * 255u / 7u;
    uint32_t g = ((c >> 2) & 7u) * 255u / 7u;
    uint32_t b3 = ((c & 3u) << 1) | (((c & 1u) | ((c >> 1) & 1u)) & 1u);
    uint32_t b = b3 * 255u / 7u;
    return r | (g << 8) | (b << 16) | 0xFF000000u;
}

inline uint32_t rgb333_to_rgba(uint8_t hi8, uint8_t b0) {
    uint32_t r = ((hi8 >> 5) & 7u) * 255u / 7u;
    uint32_t g = ((hi8 >> 2) & 7u) * 255u / 7u;
    uint32_t b3 = ((static_cast<uint32_t>(hi8 & 3u) << 1) | (b0 & 1u));
    uint32_t b = b3 * 255u / 7u;
    return r | (g << 8) | (b << 16) | 0xFF000000u;
}

inline uint32_t atm_pal_to_rgba(uint8_t p) {
    // ATM2 palette byte: ~grbGRB
    uint8_t v = static_cast<uint8_t>(~p);
    uint32_t r = (((v & 0x02u) ? 2u : 0u) | ((v & 0x20u) ? 1u : 0u)) * 85u;
    uint32_t g = (((v & 0x04u) ? 2u : 0u) | ((v & 0x40u) ? 1u : 0u)) * 85u;
    uint32_t b = (((v & 0x01u) ? 2u : 0u) | ((v & 0x10u) ? 1u : 0u)) * 85u;
    return r | (g << 8) | (b << 16) | 0xFF000000u;
}

struct AyChip {
    uint8_t regs[16]{};
    uint8_t sel = 0;
    uint32_t tone_cnt[3]{}; // 16.16 fixed-point AY clock accumulator
    uint8_t tone_out[3]{};
    uint32_t noise_cnt = 0; // 16.16 fixed-point
    uint32_t noise_lfsr = 1;
    uint32_t env_cnt = 0;   // 16.16 fixed-point
    uint8_t env_vol = 0;
    uint8_t env_holding = 0;
    uint8_t env_attack = 0;

    void reset() {
        std::memset(regs, 0, sizeof(regs));
        sel = 0;
        std::memset(tone_cnt, 0, sizeof(tone_cnt));
        std::memset(tone_out, 0, sizeof(tone_out));
        noise_cnt = 0;
        noise_lfsr = 1;
        env_cnt = 0;
        env_vol = 0;
        env_holding = 0;
        env_attack = 0;
    }

    void write_reg(uint8_t val) {
        if (sel < 16) {
            regs[sel] = val;
            if (sel == 13) {
                env_cnt = 0;
                env_holding = 0;
                env_attack = (val & 0x04u) ? 1u : 0u;
                env_vol = env_attack ? 0u : 15u;
            }
        }
    }

    void step_sample(int stereo_mode, float& out_l, float& out_r) {
        static constexpr float kVolTable[16] = {
            0.0f, 0.0137f, 0.0205f, 0.0291f, 0.0423f, 0.0618f, 0.0847f, 0.1369f,
            0.1691f, 0.2647f, 0.3527f, 0.4499f, 0.5704f, 0.6873f, 0.8482f, 1.0f
        };
        // Exact AY-3-8912 / YM2149 step at 1.75MHz / 16 / 48000Hz = 2.2786458 ticks/sample (16.16 fixed = 149333)
        static constexpr uint32_t kStepFp = 149333u;
        for (int ch = 0; ch < 3; ++ch) {
            uint32_t per = static_cast<uint32_t>(regs[ch * 2] | ((regs[ch * 2 + 1] & 0x0Fu) << 8));
            if (per == 0) per = 1;
            uint32_t per_fp = per << 16;
            tone_cnt[ch] += kStepFp;
            while (tone_cnt[ch] >= per_fp) {
                tone_cnt[ch] -= per_fp;
                tone_out[ch] ^= 1u;
            }
        }
        uint32_t nper = regs[6] & 0x1Fu;
        if (nper == 0) nper = 1;
        uint32_t nper_fp = nper << 17; // Noise clock runs at half tone divider rate
        noise_cnt += kStepFp;
        while (noise_cnt >= nper_fp) {
            noise_cnt -= nper_fp;
            uint32_t bit = ((noise_lfsr ^ (noise_lfsr >> 3)) & 1u);
            noise_lfsr = (noise_lfsr >> 1) | (bit << 16);
        }
        uint8_t nbit = static_cast<uint8_t>(noise_lfsr & 1u);

        // Hardware 16-step envelope generator (regs[11..13])
        uint32_t eper = static_cast<uint32_t>(regs[11] | (static_cast<uint32_t>(regs[12]) << 8));
        if (eper == 0) eper = 1;
        uint32_t eper_fp = eper << 16;
        env_cnt += kStepFp;
        while (env_cnt >= eper_fp) {
            env_cnt -= eper_fp;
            if (!env_holding) {
                uint8_t shape = regs[13] & 0x0Fu;
                bool cont = (shape & 0x08u) != 0;
                bool alt  = (shape & 0x02u) != 0;
                bool hold = (shape & 0x01u) != 0;
                if (env_attack) {
                    if (env_vol < 15u) {
                        ++env_vol;
                    } else if (!cont) {
                        env_vol = 0;
                        env_holding = 1;
                    } else if (hold) {
                        env_vol = alt ? 0u : 15u;
                        env_holding = 1;
                    } else if (alt) {
                        env_attack = 0;
                        env_vol = 15u;
                    } else {
                        env_vol = 0u;
                    }
                } else {
                    if (env_vol > 0u) {
                        --env_vol;
                    } else if (!cont) {
                        env_vol = 0;
                        env_holding = 1;
                    } else if (hold) {
                        env_vol = alt ? 15u : 0u;
                        env_holding = 1;
                    } else if (alt) {
                        env_attack = 1;
                        env_vol = 0u;
                    } else {
                        env_vol = 15u;
                    }
                }
            }
        }

        float ch_val[3]{};
        for (int ch = 0; ch < 3; ++ch) {
            uint8_t t_dis = (regs[7] >> ch) & 1u;
            uint8_t n_dis = (regs[7] >> (ch + 3)) & 1u;
            uint8_t gate = (t_dis | tone_out[ch]) & (n_dis | nbit);
            uint8_t vol = (regs[8 + ch] & 0x10u) ? env_vol : (regs[8 + ch] & 0x0Fu);
            ch_val[ch] = gate ? kVolTable[vol & 0x0Fu] : 0.0f;
        }
        if (stereo_mode == STORM_AY_STEREO_MONO) {
            float m = (ch_val[0] + ch_val[1] + ch_val[2]) * 0.45f;
            out_l += m; out_r += m;
        } else if (stereo_mode == STORM_AY_STEREO_ACB) {
            out_l += ch_val[0] * 0.8f + ch_val[2] * 0.5f + ch_val[1] * 0.25f;
            out_r += ch_val[1] * 0.8f + ch_val[2] * 0.5f + ch_val[0] * 0.25f;
        } else { // ABC
            out_l += ch_val[0] * 0.8f + ch_val[1] * 0.5f + ch_val[2] * 0.25f;
            out_r += ch_val[2] * 0.8f + ch_val[1] * 0.5f + ch_val[0] * 0.25f;
        }
    }
};

struct TapBlock {
    std::string name;
    std::vector<uint8_t> data;
};

class NextAtmEngine final : public ISpectrumEngine {
public:
    static constexpr size_t kRamSize = 2048u * 1024u; // 2MB (256 x 8KB banks)
    static constexpr size_t kRomSize = 128u * 1024u;  // 128KB ROM banks

    const char* engine_name() const override {
        return "STORM CORE";
    }

    bool init(int system, int submodel, const StormSpectrumConfig& cfg) override {
        system_ = system;
        submodel_ = submodel;
        cfg_ = cfg;
        ram_.assign(kRamSize, 0);
        rom_.assign(kRomSize, 0xFF);
        sgen_font_.assign(2048, 0);
        tap_blocks_.reserve(16);
        load_system_roms();
        reset(true);
        return true;
    }

    void shutdown() override {
        compiler_.reset();
    }

    void reset(bool hard_reset) override {
        if (hard_reset) {
            std::fill(ram_.begin(), ram_.end(), 0);
            std::memset(next_regs_, 0, sizeof(next_regs_));
            std::memset(sprite_mem_, 0, sizeof(sprite_mem_));
            std::memset(sprite_attr_, 0, sizeof(sprite_attr_));
            for (int bank = 0; bank < 8; ++bank) {
                for (int i = 0; i < 256; ++i) {
                    uint8_t c = static_cast<uint8_t>(i);
                    uint8_t b0 = ((c & 1u) | ((c >> 1) & 1u)) & 1u;
                    next_pal_raw_[bank][i] = static_cast<uint16_t>((static_cast<uint16_t>(c) << 1) | b0);
                    next_pal_[bank][i] = rgb332_to_rgba(c);
                }
            }
            for (int bank = 0; bank < 2; ++bank) {
                for (int i = 0; i < 16; ++i) {
                    next_pal_[bank][i] = kZxPalette[i];
                    next_pal_[bank][128 + i] = kZxPalette[i];
                }
            }
            for (int i = 0; i < 256; ++i) next_palette_[i] = rgb332_to_rgba(static_cast<uint8_t>(i));
            for (int i = 0; i < 16; ++i) atm_palette_[i] = kZxPalette[i];
            next_regs_[0x00] = 0x0Au;
            next_regs_[0x01] = 0x32u;
            next_regs_[0x05] = 0x00u;
            next_regs_[0x07] = (system_ == STORM_SYS_ZX_SPECTRUM_NEXT) ? 2u : 0u;
            next_regs_[0x12] = 8u;
            next_regs_[0x13] = 11u;
            next_regs_[0x14] = 0xE3u;
            next_regs_[0x15] = 0x00u;
            next_regs_[0x4B] = 0xE3u;
            next_regs_[0x4C] = 0x0Fu;
            next_regs_[0x6E] = 0x2Cu;
            next_regs_[0x6F] = 0x0Cu;
            clip_l2_[0] = 0; clip_l2_[1] = 255; clip_l2_[2] = 0; clip_l2_[3] = 191;
            clip_spr_[0] = 0; clip_spr_[1] = 255; clip_spr_[2] = 0; clip_spr_[3] = 191;
            clip_ula_[0] = 0; clip_ula_[1] = 255; clip_ula_[2] = 0; clip_ula_[3] = 191;
            clip_tm_[0] = 0; clip_tm_[1] = 159; clip_tm_[2] = 0; clip_tm_[3] = 255;
            clip_l2_written_ = clip_spr_written_ = clip_ula_written_ = clip_tm_written_ = false;
            clip_idx_l2_ = clip_idx_spr_ = clip_idx_ula_ = clip_idx_tm_ = 0;
            std::memset(copper_ram_, 0, sizeof(copper_ram_));
            copper_write_addr_ = 0;
            copper_pc_ = 0;
            copper_ctrl_ = 0;
            copper_16_latch_ = 0;
            sprite_status_ = 0;
        }
        std::memset(&cpu_, 0, sizeof(cpu_));
        cpu_.IsZ80N = (system_ == STORM_SYS_ZX_SPECTRUM_NEXT) ? 1 : 0;
        cpu_.SP = 0xFF00u;
        cpu_.PC = 0x0000u;
        cpu_.I = 0x3Fu;
        cpu_.IM = 1;
        cpu_.UserCtx = this;
        cpu_.SlowRead = &slow_read_cb;
        cpu_.SlowWrite = &slow_write_cb;
        cpu_.PortIn = &port_in_cb;
        cpu_.PortOut = &port_out_cb;
        cpu_.NextRegWrite = &nextreg_write_cb;
        cpu_.NextRegRead = &nextreg_read_cb;
        cpu_.OnSmcWrite = &smc_write_cb;

        port_7ffd_ = 0;
        port_1ffd_ = 0;
        port_fdfd_ = 0;
        port_77_ = 0x03; // ATM2 Spectrum mode by default
        border_ = 7;
        beeper_bit_ = 0;
        covox_val_ = 128;
        layer2_port_ = 0;
        layer2_bank_ = 8;
        layer2_shadow_bank_ = 11;
        layer2_bank_offset_ = 0;
        next_reg_sel_ = 0;
        next_speed_ = (system_ == STORM_SYS_ZX_SPECTRUM_NEXT) ? 2 : 0; // 14MHz default on Next
        ulaplus_ctrl_ = 0;
        ulaplus_reg_ = 0;
        pal_sel_ = 0;
        pal_idx_ = 0;
        pal_byte_phase_ = false;
        pal_first_byte_ = 0;
        sprite_slot_ = 0;
        sprite_attr_byte_ = 0;
        sprite_pat_ptr_ = 0;
        raster_line_ = 0;
        dma_state_ = {};
        std::fill(std::begin(key_rows_), std::end(key_rows_), 0x1Fu);
        joy_kempston_ = 0;
        for (auto& ay : ay_) ay.reset();
        active_ay_ = 0;

        // Default Next MMU mapping (8KB slots 0..7): ROM 0/1, Bank 5 (10/11), Bank 2 (4/5), Bank 0 (0/1)
        next_mmu_[0] = 0xFF;
        next_mmu_[1] = 0xFF;
        next_mmu_[2] = 10;
        next_mmu_[3] = 11;
        next_mmu_[4] = 4;
        next_mmu_[5] = 5;
        next_mmu_[6] = 0;
        next_mmu_[7] = 1;
        for (int i = 0; i < 8; ++i) next_regs_[0x50 + i] = next_mmu_[i];

        for (int i = 0; i < 8; ++i) atm_mmu_[i] = static_cast<uint8_t>(i);

        update_memory_map();
        compiler_.set_mode(cfg_.jit_mode);
        compiler_.reset();
        ctrl_detector_.reset();
        boot_macro_.clear();
        boot_tape_pending_ = false;
        frame_counter_ = 0;
    }

    void apply_config(const StormSpectrumConfig& cfg) override {
        int prev_jit = cfg_.jit_mode;
        cfg_ = cfg;
        if (cfg_.jit_mode != prev_jit) {
            compiler_.set_mode(cfg_.jit_mode);
        }
    }

    bool load_media(const uint8_t* data, size_t size, const std::string& filename, const std::string& ext) override {
        if (!data || size == 0) return false;
        reset(true);

        if (ext == "nex") return load_nex(data, size);
        if (ext == "sna" || ext == "snx") return load_sna(data, size);
        if (ext == "z80") return load_z80(data, size);
        if (ext == "tap") return load_tap(data, size);
        if (ext == "tzx") return load_tzx(data, size);
        if (ext == "trd" || ext == "scl") return load_trd_scl(data, size, ext);
        if (ext == "rom" || ext == "bin") {
            size_t copy_sz = std::min<size_t>(size, kRomSize);
            std::memcpy(rom_.data(), data, copy_sz);
            update_memory_map();
            return true;
        }
        // Fallback: try SNA/TAP heuristic
        if (size == 49179 || size == 131103 || size == 147487) return load_sna(data, size);
        return load_tap(data, size);
    }

    bool insert_disk(int /*drive*/, const uint8_t* data, size_t size, const std::string& filename) override {
        if (!data || size == 0) return false;
        std::string ext;
        auto dot = filename.rfind('.');
        if (dot != std::string::npos) {
            ext = filename.substr(dot + 1);
            for (auto& c : ext) c = static_cast<char>(std::tolower(static_cast<unsigned char>(c)));
        }
        return load_trd_scl(data, size, ext);
    }

    void eject_disk(int /*drive*/) override {
        disk_image_.clear();
        has_disk_ = false;
    }

    void set_joystick(int port, uint32_t mask, int joy_type) override {
        if (port < 0 || port > 1) return;
        if (port == 1) {
            joy2_mask_ = mask;
            rebuild_key_matrix();
            return;
        }
        joy_type_ = joy_type;
        uint8_t k = 0;
        if (mask & STORM_JOY_RIGHT) k |= 0x01;
        if (mask & STORM_JOY_LEFT)  k |= 0x02;
        if (mask & STORM_JOY_DOWN)  k |= 0x04;
        if (mask & STORM_JOY_UP)    k |= 0x08;
        if (mask & STORM_JOY_FIRE1) k |= 0x10;
        if (mask & STORM_JOY_FIRE2) k |= 0x20;
        if (mask & STORM_JOY_FIRE3) k |= 0x40;
        joy_kempston_ = k;
        joy_mask_ = mask;
        rebuild_key_matrix();
    }

    void set_key(int vkey, bool pressed) override {
        if (vkey <= 0 || vkey >= STORM_VKEY_COUNT) return;
        vkey_down_[vkey] = pressed ? 1 : 0;
        rebuild_key_matrix();
    }

    void release_all_keys() override {
        std::memset(vkey_down_, 0, sizeof(vkey_down_));
        std::fill(std::begin(key_rows_), std::end(key_rows_), 0x1Fu);
    }

    bool run_frame(std::vector<uint32_t>& out_rgba, int& out_w, int& out_h, float& out_fps,
                   std::vector<int16_t>& out_audio_interleaved, int& out_audio_sample_rate) override {
        uint32_t mult = 1;
        if (cfg_.cpu_turbo_mhz >= 28) mult = 8;
        else if (cfg_.cpu_turbo_mhz >= 14) mult = 4;
        else if (cfg_.cpu_turbo_mhz >= 7) mult = 2;
        else if (system_ == STORM_SYS_ZX_SPECTRUM_NEXT) {
            uint8_t spd = next_speed_ & 3u;
            mult = (spd == 3) ? 8 : (spd == 2) ? 4 : (spd == 1) ? 2 : 1;
        }
        const uint32_t frame_t = 69888u * mult;
        const int audio_samples = 960; // 48000 / 50
        const int kScanlines = 312;
        out_audio_sample_rate = 48000;
        out_audio_interleaved.resize(static_cast<size_t>(audio_samples) * 2u);

        step_auto_boot();

        uint32_t executed = 0;
        const bool check_tape = (cfg_.tape_fast_load && tape_playing_);
        const float ay_vol = (cfg_.ay_volume > 0.0f) ? cfg_.ay_volume : 1.0f;
        const int n_ay = (system_ == STORM_SYS_ZX_SPECTRUM_NEXT && cfg_.turbosound_enabled) ? 3 : (cfg_.turbosound_enabled ? 2 : 1);

        const bool line_irq_en = (system_ == STORM_SYS_ZX_SPECTRUM_NEXT) && ((next_regs_[0x22] & 0x02u) != 0);
        const uint16_t line_irq_target = static_cast<uint16_t>(((next_regs_[0x22] & 1u) << 8) | next_regs_[0x23]);
        bool line_irq_fired = false;

        for (int sl = 0; sl < kScanlines; ++sl) {
            raster_line_ = static_cast<uint16_t>(sl);
            if (system_ == STORM_SYS_ZX_SPECTRUM_NEXT && copper_ctrl_ != 0) {
                step_copper_scanline(sl);
            }
            if (line_irq_en && !line_irq_fired && raster_line_ == line_irq_target) {
                line_irq_fired = true;
                compiler_.trigger_irq(cpu_, 0xFFu);
            }
            uint32_t target_t = static_cast<uint32_t>(
                (static_cast<uint64_t>(sl + 1) * frame_t) / static_cast<uint64_t>(kScanlines));
            if (executed < target_t) {
                executed += compiler_.run_cycles(cpu_, target_t - executed);
            }
            if (check_tape && tape_playing_ && cpu_.PageIsRom[0] &&
                cpu_.PC >= 0x0556 && cpu_.PC <= 0x0604) {
                handle_tape_trap();
            }

            int s0 = (sl * audio_samples) / kScanlines;
            int s1 = ((sl + 1) * audio_samples) / kScanlines;
            for (int s = s0; s < s1; ++s) {
                float l = beeper_bit_ ? 0.35f : -0.10f;
                float r = l;
                if (cfg_.covox_enabled) {
                    float cv = (static_cast<float>(covox_val_) - 128.0f) * (0.4f / 128.0f);
                    l += cv; r += cv;
                }
                if (cfg_.ay_enabled) {
                    for (int c = 0; c < n_ay; ++c) {
                        float al = 0.0f, ar = 0.0f;
                        ay_[c].step_sample(cfg_.ay_stereo_mode, al, ar);
                        l += al * ay_vol * 0.45f;
                        r += ar * ay_vol * 0.45f;
                    }
                }
                size_t idx = static_cast<size_t>(s) * 2u;
                out_audio_interleaved[idx] = static_cast<int16_t>(std::clamp(l * 24000.0f, -32767.0f, 32767.0f));
                out_audio_interleaved[idx + 1u] = static_cast<int16_t>(std::clamp(r * 24000.0f, -32767.0f, 32767.0f));
            }
        }
        raster_line_ = 0;

        if (executed < frame_t) {
            compiler_.run_cycles(cpu_, frame_t - executed);
        }
        if (system_ != STORM_SYS_ZX_SPECTRUM_NEXT || (next_regs_[0x22] & 0x04u) == 0) {
            compiler_.trigger_irq(cpu_, 0xFFu);
        }
        ctrl_detector_.end_frame();
        ++frame_counter_;

        render_video(out_rgba, out_w, out_h);
        out_fps = 50.0f;
        return true;
    }

    bool save_state(std::vector<uint8_t>& out_state) override {
        out_state.clear();
        auto push_pod = [&](const auto& v) {
            const uint8_t* p = reinterpret_cast<const uint8_t*>(&v);
            out_state.insert(out_state.end(), p, p + sizeof(v));
        };
        const uint32_t magic = 0x53544E58u; // 'STNX'
        push_pod(magic);
        push_pod(system_);
        push_pod(submodel_);
        push_pod(cpu_.AF); push_pod(cpu_.BC); push_pod(cpu_.DE); push_pod(cpu_.HL);
        push_pod(cpu_.AF_); push_pod(cpu_.BC_); push_pod(cpu_.DE_); push_pod(cpu_.HL_);
        push_pod(cpu_.IX); push_pod(cpu_.IY); push_pod(cpu_.SP); push_pod(cpu_.PC);
        push_pod(cpu_.I); push_pod(cpu_.R); push_pod(cpu_.IFF1); push_pod(cpu_.IFF2);
        push_pod(cpu_.IM); push_pod(cpu_.Halted);
        push_pod(port_7ffd_); push_pod(port_1ffd_); push_pod(port_fdfd_); push_pod(port_77_);
        push_pod(border_); push_pod(layer2_port_); push_pod(layer2_bank_);
        out_state.insert(out_state.end(), next_mmu_, next_mmu_ + 8);
        out_state.insert(out_state.end(), atm_mmu_, atm_mmu_ + 8);
        out_state.insert(out_state.end(), ram_.begin(), ram_.end());
        push_pod(cpu_.TStates);

        // Extended Next/ATM hardware state block ('NXEX', backward-compatible suffix)
        const uint32_t ext_magic = 0x5845584Eu; // 'NXEX'
        const uint32_t ext_ver = 1u;
        push_pod(ext_magic);
        push_pod(ext_ver);
        out_state.insert(out_state.end(), next_regs_, next_regs_ + sizeof(next_regs_));
        const uint8_t* pal_p = reinterpret_cast<const uint8_t*>(next_pal_);
        out_state.insert(out_state.end(), pal_p, pal_p + sizeof(next_pal_));
        const uint8_t* palr_p = reinterpret_cast<const uint8_t*>(next_pal_raw_);
        out_state.insert(out_state.end(), palr_p, palr_p + sizeof(next_pal_raw_));
        const uint8_t* atm_p = reinterpret_cast<const uint8_t*>(atm_palette_);
        out_state.insert(out_state.end(), atm_p, atm_p + sizeof(atm_palette_));
        out_state.insert(out_state.end(), sprite_mem_, sprite_mem_ + sizeof(sprite_mem_));
        out_state.insert(out_state.end(), sprite_attr_, sprite_attr_ + sizeof(sprite_attr_));
        out_state.insert(out_state.end(), copper_ram_, copper_ram_ + sizeof(copper_ram_));
        push_pod(layer2_shadow_bank_); push_pod(layer2_bank_offset_);
        push_pod(next_reg_sel_); push_pod(next_speed_);
        push_pod(ulaplus_ctrl_); push_pod(ulaplus_reg_);
        push_pod(pal_sel_); push_pod(pal_idx_); push_pod(pal_byte_phase_); push_pod(pal_first_byte_);
        push_pod(sprite_slot_); push_pod(sprite_attr_byte_); push_pod(sprite_pat_ptr_); push_pod(sprite_status_);
        push_pod(raster_line_);
        out_state.insert(out_state.end(), clip_l2_, clip_l2_ + 4);
        out_state.insert(out_state.end(), clip_spr_, clip_spr_ + 4);
        out_state.insert(out_state.end(), clip_ula_, clip_ula_ + 4);
        out_state.insert(out_state.end(), clip_tm_, clip_tm_ + 4);
        push_pod(clip_l2_written_); push_pod(clip_spr_written_); push_pod(clip_ula_written_); push_pod(clip_tm_written_);
        push_pod(clip_idx_l2_); push_pod(clip_idx_spr_); push_pod(clip_idx_ula_); push_pod(clip_idx_tm_);
        push_pod(copper_write_addr_); push_pod(copper_pc_); push_pod(copper_ctrl_); push_pod(copper_16_latch_);
        push_pod(ay_[0]); push_pod(ay_[1]); push_pod(ay_[2]); push_pod(active_ay_);
        push_pod(beeper_bit_); push_pod(covox_val_); push_pod(frame_counter_);
        push_pod(dma_state_.wr0); push_pod(dma_state_.wr1); push_pod(dma_state_.wr2);
        push_pod(dma_state_.wr4); push_pod(dma_state_.wr5); push_pod(dma_state_.a_to_b);
        push_pod(dma_state_.port_a_addr); push_pod(dma_state_.port_b_addr);
        push_pod(dma_state_.cur_a); push_pod(dma_state_.cur_b);
        push_pod(dma_state_.block_len); push_pod(dma_state_.prescaler);
        return true;
    }

    bool load_state(const uint8_t* data, size_t size) override {
        if (!data || size < 64 + kRamSize) return false;
        size_t pos = 0;
        auto pop_pod = [&](auto& v) -> bool {
            if (pos + sizeof(v) > size) return false;
            std::memcpy(&v, data + pos, sizeof(v));
            pos += sizeof(v);
            return true;
        };
        uint32_t magic = 0;
        if (!pop_pod(magic) || magic != 0x53544E58u) return false;
        int sys = 0, sub = 0;
        pop_pod(sys); pop_pod(sub);
        pop_pod(cpu_.AF); pop_pod(cpu_.BC); pop_pod(cpu_.DE); pop_pod(cpu_.HL);
        pop_pod(cpu_.AF_); pop_pod(cpu_.BC_); pop_pod(cpu_.DE_); pop_pod(cpu_.HL_);
        pop_pod(cpu_.IX); pop_pod(cpu_.IY); pop_pod(cpu_.SP); pop_pod(cpu_.PC);
        pop_pod(cpu_.I); pop_pod(cpu_.R); pop_pod(cpu_.IFF1); pop_pod(cpu_.IFF2);
        pop_pod(cpu_.IM); pop_pod(cpu_.Halted);
        pop_pod(port_7ffd_); pop_pod(port_1ffd_); pop_pod(port_fdfd_); pop_pod(port_77_);
        pop_pod(border_); pop_pod(layer2_port_); pop_pod(layer2_bank_);
        if (pos + 16 + kRamSize > size) return false;
        std::memcpy(next_mmu_, data + pos, 8); pos += 8;
        std::memcpy(atm_mmu_, data + pos, 8); pos += 8;
        std::memcpy(ram_.data(), data + pos, kRamSize);
        pos += kRamSize;
        if (pos + sizeof(cpu_.TStates) <= size) {
            std::memcpy(&cpu_.TStates, data + pos, sizeof(cpu_.TStates));
            pos += sizeof(cpu_.TStates);
        }
        uint32_t ext_magic = 0, ext_ver = 0;
        if (pos + 8 <= size && pop_pod(ext_magic) && ext_magic == 0x5845584Eu && pop_pod(ext_ver) && ext_ver == 1u) {
            auto pop_bytes = [&](void* dst, size_t n) -> bool {
                if (pos + n > size) return false;
                std::memcpy(dst, data + pos, n);
                pos += n;
                return true;
            };
            if (pop_bytes(next_regs_, sizeof(next_regs_)) &&
                pop_bytes(next_pal_, sizeof(next_pal_)) &&
                pop_bytes(next_pal_raw_, sizeof(next_pal_raw_)) &&
                pop_bytes(atm_palette_, sizeof(atm_palette_)) &&
                pop_bytes(sprite_mem_, sizeof(sprite_mem_)) &&
                pop_bytes(sprite_attr_, sizeof(sprite_attr_)) &&
                pop_bytes(copper_ram_, sizeof(copper_ram_))) {
                std::memcpy(next_palette_, next_pal_[2], sizeof(next_palette_));
                pop_pod(layer2_shadow_bank_); pop_pod(layer2_bank_offset_);
                pop_pod(next_reg_sel_); pop_pod(next_speed_);
                pop_pod(ulaplus_ctrl_); pop_pod(ulaplus_reg_);
                pop_pod(pal_sel_); pop_pod(pal_idx_); pop_pod(pal_byte_phase_); pop_pod(pal_first_byte_);
                pop_pod(sprite_slot_); pop_pod(sprite_attr_byte_); pop_pod(sprite_pat_ptr_); pop_pod(sprite_status_);
                pop_pod(raster_line_);
                pop_bytes(clip_l2_, 4);
                pop_bytes(clip_spr_, 4);
                pop_bytes(clip_ula_, 4);
                pop_bytes(clip_tm_, 4);
                pop_pod(clip_l2_written_); pop_pod(clip_spr_written_); pop_pod(clip_ula_written_); pop_pod(clip_tm_written_);
                pop_pod(clip_idx_l2_); pop_pod(clip_idx_spr_); pop_pod(clip_idx_ula_); pop_pod(clip_idx_tm_);
                pop_pod(copper_write_addr_); pop_pod(copper_pc_); pop_pod(copper_ctrl_); pop_pod(copper_16_latch_);
                pop_pod(ay_[0]); pop_pod(ay_[1]); pop_pod(ay_[2]); pop_pod(active_ay_);
                pop_pod(beeper_bit_); pop_pod(covox_val_); pop_pod(frame_counter_);
                dma_state_.queue.clear();
                pop_pod(dma_state_.wr0); pop_pod(dma_state_.wr1); pop_pod(dma_state_.wr2);
                pop_pod(dma_state_.wr4); pop_pod(dma_state_.wr5); pop_pod(dma_state_.a_to_b);
                pop_pod(dma_state_.port_a_addr); pop_pod(dma_state_.port_b_addr);
                pop_pod(dma_state_.cur_a); pop_pod(dma_state_.cur_b);
                pop_pod(dma_state_.block_len); pop_pod(dma_state_.prescaler);
            }
        }
        update_memory_map();
        compiler_.invalidate_all();
        return true;
    }

    size_t read_memory(int region, uint32_t addr, uint8_t* dst, size_t len) const override {
        if (!dst || len == 0) return 0;
        if (region == STORM_MEM_MAIN_RAM || region == STORM_MEM_SYSTEM_BUS) {
            size_t avail = (addr < 65536u) ? std::min<size_t>(len, 65536u - addr) : 0;
            for (size_t i = 0; i < avail; ++i) {
                uint16_t a = static_cast<uint16_t>(addr + i);
                const uint8_t* pg = cpu_.ReadPages[a >> 12];
                dst[i] = pg ? pg[a & 0x0FFFu] : 0xFFu;
            }
            return avail;
        }
        if (region == STORM_MEM_EXT_RAM && addr < ram_.size()) {
            size_t n = std::min<size_t>(len, ram_.size() - addr);
            std::memcpy(dst, ram_.data() + addr, n);
            return n;
        }
        if (region == STORM_MEM_VRAM) {
            size_t bank5 = 5u * 16384u;
            size_t n = std::min<size_t>(len, addr < 16384u ? 16384u - addr : 0);
            if (n > 0) std::memcpy(dst, ram_.data() + bank5 + addr, n);
            return n;
        }
        return 0;
    }

    bool write_memory(int region, uint32_t addr, const uint8_t* src, size_t len) override {
        if (!src || len == 0) return false;
        if (region == STORM_MEM_MAIN_RAM || region == STORM_MEM_SYSTEM_BUS) {
            for (size_t i = 0; i < len && addr + i < 65536u; ++i) {
                uint16_t a = static_cast<uint16_t>(addr + i);
                uint32_t slot = a >> 12;
                if (cpu_.WritePages[slot] && !cpu_.PageIsRom[slot]) {
                    cpu_.WritePages[slot][a & 0x0FFFu] = src[i];
                }
            }
            compiler_.invalidate_range(static_cast<uint16_t>(addr), static_cast<uint16_t>(std::min<size_t>(len, 65535u)));
            return true;
        }
        return false;
    }

    bool tape_play() override {
        if (tap_blocks_.empty()) return false;
        tape_playing_ = true;
        return true;
    }
    bool tape_stop() override { tape_playing_ = false; return true; }
    bool tape_rewind() override { tap_cursor_ = 0; return true; }
    bool tape_select_block(int idx) override {
        if (idx < 0 || idx >= static_cast<int>(tap_blocks_.size())) return false;
        tap_cursor_ = idx;
        return true;
    }
    void tape_get_status(StormTapeStatus& out) const override {
        out = {};
        out.present = tap_blocks_.empty() ? 0 : 1;
        out.playing = tape_playing_ ? 1 : 0;
        out.current_block = tap_cursor_;
        out.total_blocks = static_cast<int>(tap_blocks_.size());
        if (tap_cursor_ >= 0 && tap_cursor_ < static_cast<int>(tap_blocks_.size())) {
            std::snprintf(out.current_block_name, sizeof(out.current_block_name), "%s", tap_blocks_[tap_cursor_].name.c_str());
        }
    }

    void get_compiler_stats(StormCompilerStats& out) const override {
        float mhz = (system_ == STORM_SYS_ZX_SPECTRUM_NEXT)
                  ? (next_speed_ == 3 ? 28.0f : next_speed_ == 2 ? 14.0f : next_speed_ == 1 ? 7.0f : 3.5f)
                  : (cfg_.cpu_turbo_mhz > 0 ? static_cast<float>(cfg_.cpu_turbo_mhz) : 3.5f);
        compiler_.get_stats(out, mhz);
    }

    int detected_control_scheme() const override {
        return ctrl_detector_.scheme();
    }

private:
    void load_system_roms() {
        size_t got = 0;
        if (system_ == STORM_SYS_ZX_SPECTRUM_NEXT) {
            if (!storm_load_rom_with_override("enNextZX.rom", rom_.data(), 65536, &got)) {
                storm_load_rom_with_override("128-0.rom", rom_.data(), 16384, &got);
                storm_load_rom_with_override("128-1.rom", rom_.data() + 16384, 16384, &got);
                storm_load_rom_with_override("48.rom", rom_.data() + 32768, 16384, &got);
                std::memcpy(rom_.data() + 49152, rom_.data() + 32768, 16384);
            }
        } else {
            if (!storm_load_rom_with_override("atm106.rom", rom_.data(), 65536, &got)) {
                storm_load_rom_with_override("128-0.rom", rom_.data(), 16384, &got);
                storm_load_rom_with_override("48.rom", rom_.data() + 16384, 16384, &got);
            }
            storm_load_rom_with_override("trdos.rom", rom_.data() + 65536, 16384, &got);
            storm_load_rom_with_override("sgen.rom", sgen_font_.data(), 2048, &got);
        }
    }

    void update_memory_map() {
        ++cpu_.BankGeneration;
        if (system_ == STORM_SYS_ZX_SPECTRUM_NEXT) {
            const bool l2_read = (layer2_port_ & 0x04u) != 0;
            const bool l2_write = (layer2_port_ & 0x01u) != 0;
            const uint8_t l2_seg = (layer2_port_ >> 6) & 3u;
            const int l2_slots = (l2_seg == 3) ? 6 : 2;
            const uint8_t l2_base_bank = ((layer2_port_ & 0x08u) ? layer2_shadow_bank_ : layer2_bank_) + layer2_bank_offset_;

            for (int slot = 0; slot < 8; ++slot) {
                uint8_t page = next_mmu_[slot];
                const uint8_t* ptr = nullptr;
                uint8_t is_rom = 0;
                uint32_t bank_id = page;

                if (l2_read && slot < l2_slots) {
                    uint8_t bank16 = (l2_seg == 3) ? static_cast<uint8_t>(l2_base_bank + (slot / 2))
                                                   : static_cast<uint8_t>(l2_base_bank + l2_seg);
                    size_t off = (static_cast<size_t>(bank16) * 16384u + static_cast<size_t>(slot & 1u) * 8192u) % kRamSize;
                    ptr = ram_.data() + off;
                    is_rom = l2_write ? 0 : 1;
                    bank_id = 0x2000u + (off >> 12);
                } else if (page == 0xFF) {
                    uint8_t rom_sel = ((port_1ffd_ >> 1) & 2u) | ((port_7ffd_ >> 4) & 1u);
                    uint32_t rom_off = static_cast<uint32_t>(rom_sel & 3u) * 16384u + static_cast<uint32_t>(slot & 1u) * 8192u;
                    ptr = rom_.data() + (rom_off % kRomSize);
                    is_rom = 1;
                    bank_id = 0x1000u + (rom_off >> 12);
                } else {
                    size_t off = (static_cast<size_t>(page) * 8192u) % kRamSize;
                    ptr = ram_.data() + off;
                    // If Layer 2 write-over-ROM is active on this slot, force writes through slow_write_cb
                    if (l2_write && slot < l2_slots) {
                        is_rom = 1;
                    }
                }
                for (int half = 0; half < 2; ++half) {
                    int s4k = slot * 2 + half;
                    cpu_.ReadPages[s4k] = ptr + half * 4096;
                    cpu_.WritePages[s4k] = is_rom ? nullptr : const_cast<uint8_t*>(ptr + half * 4096);
                    cpu_.PageIsRom[s4k] = is_rom;
                    cpu_.PageBankIds[s4k] = (bank_id << 1) | static_cast<uint32_t>(half);
                }
            }
            return;
        }

        // ATM Turbo 128/512/1024 mapping (4 x 16KB slots)
        uint8_t bank16_c000 = static_cast<uint8_t>((port_7ffd_ & 7u) | ((port_fdfd_ & 7u) << 3));
        uint8_t rom_sel = (port_7ffd_ & 0x10u) ? 1u : 0u;
        uint32_t slots16[4] = { 0x100u + rom_sel, 5u, 2u, bank16_c000 };
        for (int s16 = 0; s16 < 4; ++s16) {
            uint32_t id = slots16[s16];
            bool is_rom = (id >= 0x100u);
            const uint8_t* ptr = is_rom
                ? (rom_.data() + ((id & 3u) * 16384u) % kRomSize)
                : (ram_.data() + (static_cast<size_t>(id & 63u) * 16384u));
            for (int q = 0; q < 4; ++q) {
                int s4k = s16 * 4 + q;
                cpu_.ReadPages[s4k] = ptr + q * 4096;
                cpu_.WritePages[s4k] = is_rom ? nullptr : const_cast<uint8_t*>(ptr + q * 4096);
                cpu_.PageIsRom[s4k] = is_rom ? 1 : 0;
                cpu_.PageBankIds[s4k] = (id << 2) | static_cast<uint32_t>(q);
            }
        }
    }

    static uint8_t slow_read_cb(void* ctx, uint16_t addr) {
        auto* self = static_cast<NextAtmEngine*>(ctx);
        const uint8_t* p = self->cpu_.ReadPages[addr >> 12];
        return p ? p[addr & 0x0FFFu] : 0xFFu;
    }

    static void slow_write_cb(void* ctx, uint16_t addr, uint8_t val) {
        auto* self = static_cast<NextAtmEngine*>(ctx);
        if (self->system_ == STORM_SYS_ZX_SPECTRUM_NEXT && (self->layer2_port_ & 0x01u) != 0) {
            uint8_t l2_seg = (self->layer2_port_ >> 6) & 3u;
            uint16_t limit = (l2_seg == 3) ? 0xC000u : 0x4000u;
            if (addr < limit) {
                uint8_t base_bank = ((self->layer2_port_ & 0x08u) ? self->layer2_shadow_bank_ : self->layer2_bank_) + self->layer2_bank_offset_;
                uint8_t seg = (l2_seg == 3) ? static_cast<uint8_t>(addr >> 14) : l2_seg;
                size_t l2_off = (static_cast<size_t>(base_bank + seg) * 16384u + (addr & 0x3FFFu)) % kRamSize;
                self->ram_[l2_off] = val;
                if ((self->layer2_port_ & 0x04u) != 0) {
                    self->compiler_.invalidate_range(addr, 1);
                }
                return;
            }
        }
        uint32_t slot = addr >> 12;
        if (self->cpu_.WritePages[slot] && !self->cpu_.PageIsRom[slot]) {
            self->cpu_.WritePages[slot][addr & 0x0FFFu] = val;
            self->compiler_.invalidate_range(addr, 1);
        }
    }

    static void smc_write_cb(void* ctx, uint16_t addr) {
        auto* self = static_cast<NextAtmEngine*>(ctx);
        self->compiler_.invalidate_range(addr, 1);
    }

    static uint8_t port_in_cb(void* ctx, uint16_t port) {
        return static_cast<NextAtmEngine*>(ctx)->port_in(port);
    }

    static void port_out_cb(void* ctx, uint16_t port, uint8_t val) {
        static_cast<NextAtmEngine*>(ctx)->port_out(port, val);
    }

    static void nextreg_write_cb(void* ctx, uint8_t reg, uint8_t val) {
        static_cast<NextAtmEngine*>(ctx)->write_nextreg(reg, val);
    }

    static uint8_t nextreg_read_cb(void* ctx, uint8_t reg) {
        return static_cast<NextAtmEngine*>(ctx)->read_nextreg(reg);
    }

    uint8_t read_nextreg(uint8_t reg) const {
        if (reg >= 0x50u && reg <= 0x57u) return next_mmu_[reg - 0x50u];
        if (reg == 0x07u) return static_cast<uint8_t>((next_speed_ & 3u) | ((next_speed_ & 3u) << 4));
        if (reg == 0x12u) return layer2_bank_;
        if (reg == 0x13u) return layer2_shadow_bank_;
        if (reg == 0x18u) return clip_l2_[clip_idx_l2_ & 3u];
        if (reg == 0x19u) return clip_spr_[clip_idx_spr_ & 3u];
        if (reg == 0x1Au) return clip_ula_[clip_idx_ula_ & 3u];
        if (reg == 0x1Bu) return clip_tm_[clip_idx_tm_ & 3u];
        if (reg == 0x1Cu) {
            return static_cast<uint8_t>(((clip_idx_tm_ & 3u) << 6) | ((clip_idx_ula_ & 3u) << 4) |
                                        ((clip_idx_spr_ & 3u) << 2) | (clip_idx_l2_ & 3u));
        }
        if (reg == 0x1Eu) return static_cast<uint8_t>((raster_line_ >> 8) & 1u);
        if (reg == 0x1Fu) return static_cast<uint8_t>(raster_line_ & 0xFFu);
        if (reg == 0x40u) return pal_idx_;
        if (reg == 0x41u) {
            int bank = resolve_active_pal_bank();
            return static_cast<uint8_t>(next_pal_raw_[bank][pal_idx_] >> 1);
        }
        if (reg == 0x44u) {
            int bank = resolve_active_pal_bank();
            return static_cast<uint8_t>(next_pal_raw_[bank][pal_idx_] & 1u);
        }
        if (reg == 0x00u) return 0x0Au;
        if (reg == 0x01u) return 0x32u;
        return next_regs_[reg];
    }

    uint8_t port_in(uint16_t port) {
        uint8_t lo = static_cast<uint8_t>(port & 0xFFu);
        uint8_t hi = static_cast<uint8_t>(port >> 8);
        if ((lo & 1u) == 0u) { // ULA keyboard matrix
            if (lo == 0xFEu) {
                ctrl_detector_.record_ula_read(hi);
            }
            uint8_t res = 0x1Fu;
            for (int row = 0; row < 8; ++row) {
                if ((hi & (1u << row)) == 0u) res &= key_rows_[row];
            }
            uint8_t ear = 0xA0u;
            if (tape_playing_) {
                tape_ear_phase_ ^= 1u;
                ear = tape_ear_phase_ ? 0xE0u : 0xA0u;
            }
            return static_cast<uint8_t>(res | ear);
        }
        if (lo == 0x1Fu) {
            ctrl_detector_.record_kempston_read();
        }
        if (lo == 0x7Fu && joy_type_ == STORM_JOY_TYPE_FULLER) {
            uint8_t fuller = 0xFFu;
            if (joy_mask_ & STORM_JOY_UP)    fuller &= ~0x01u;
            if (joy_mask_ & STORM_JOY_DOWN)  fuller &= ~0x02u;
            if (joy_mask_ & STORM_JOY_LEFT)  fuller &= ~0x04u;
            if (joy_mask_ & STORM_JOY_RIGHT) fuller &= ~0x08u;
            if (joy_mask_ & (STORM_JOY_FIRE1 | STORM_JOY_FIRE2)) fuller &= ~0x80u;
            return fuller;
        }
        if (lo == 0x1Fu || lo == 0x37u || lo == 0xDFu) {
            return (joy_type_ == STORM_JOY_TYPE_KEMPSTON || joy_type_ == STORM_JOY_TYPE_MD_3BTN) ? joy_kempston_ : 0x00u;
        }
        if (port == 0xFFFDu) return ay_[active_ay_].regs[ay_[active_ay_].sel & 0x0Fu];
        if (port == 0x253Bu) return read_nextreg(next_reg_sel_);
        if (port == 0x123Bu) return layer2_port_;
        if (port == 0x303Bu) {
            uint8_t st = sprite_status_;
            sprite_status_ = 0;
            return st;
        }
        if (lo == 0x6Bu || lo == 0x0Bu) return 0x1Au;
        return 0xFFu;
    }

    void port_out(uint16_t port, uint8_t val) {
        uint8_t lo = static_cast<uint8_t>(port & 0xFFu);
        if ((lo & 1u) == 0u) {
            border_ = val & 7u;
            beeper_bit_ = (val >> 4) & 1u;
            return;
        }
        if (port == 0x243Bu) { next_reg_sel_ = val; return; }
        if (port == 0x253Bu) { write_nextreg(next_reg_sel_, val); return; }
        if (port == 0x123Bu) {
            if (val & 0x10u) {
                layer2_bank_offset_ = val & 0x07u;
            } else {
                layer2_port_ = val;
                if (val & 0x02u) next_regs_[0x69] |= 0x80u;
                else             next_regs_[0x69] &= 0x7Fu;
            }
            update_memory_map();
            return;
        }
        if (port == 0x303Bu) {
            sprite_slot_ = val & 0x7Fu;
            sprite_attr_byte_ = 0;
            // TBBlue hardware: bits 5..0 = 256B pattern index (0..63), bit 7 = 4-bit half-pattern N6 (+128B)
            sprite_pat_ptr_ = ((static_cast<uint16_t>(val & 0x3Fu) << 8) | ((val & 0x80u) ? 128u : 0u)) & 0x3FFFu;
            return;
        }
        if (lo == 0x57u) {
            uint16_t idx = static_cast<uint16_t>(sprite_slot_) * 5u + sprite_attr_byte_;
            if (idx < sizeof(sprite_attr_)) {
                sprite_attr_[idx] = val;
            }
            const bool is_4byte = (sprite_attr_byte_ == 3 && (val & 0x40u) == 0);
            if (is_4byte) {
                // Must clear byte 4 on 4-byte writes so stale Y8/scale/relative/4-bit flags never bleed
                sprite_attr_[static_cast<uint16_t>(sprite_slot_) * 5u + 4u] = 0;
            }
            uint8_t max_b = is_4byte ? 4 : 5;
            ++sprite_attr_byte_;
            if (sprite_attr_byte_ >= max_b) {
                sprite_attr_byte_ = 0;
                sprite_slot_ = static_cast<uint8_t>((sprite_slot_ + 1u) & 0x7Fu);
            }
            return;
        }
        if (lo == 0x5Bu) {
            sprite_mem_[sprite_pat_ptr_ & 0x3FFFu] = val;
            sprite_pat_ptr_ = (sprite_pat_ptr_ + 1u) & 0x3FFFu;
            return;
        }
        if (lo == 0x6Bu || lo == 0x0Bu) {
            handle_dma_write(val, lo == 0x6Bu);
            return;
        }
        if (port == 0x1FFDu) { port_1ffd_ = val; update_memory_map(); return; }
        if (port == 0xFDFDu) { port_fdfd_ = val; update_memory_map(); return; }
        if (port == 0xFFFDu) {
            if ((val & 0xFCu) == 0xFCu) {
                active_ay_ = (val & 3u) % 3u;
            } else {
                ay_[active_ay_].sel = val & 0x0Fu;
            }
            return;
        }
        if (port == 0xBFFDu) { ay_[active_ay_].write_reg(val); return; }
        if (lo == 0xFBu) { covox_val_ = val; return; }
        if (port == 0xBF3Bu) { ulaplus_ctrl_ = val; return; }
        if (port == 0xFF3Bu) { ulaplus_reg_ = val; return; }
        if ((lo == 0x77u) && system_ == STORM_SYS_ATM_TURBO) { port_77_ = val; return; }
        if (port == 0x7FFDu || (system_ == STORM_SYS_ZX_SPECTRUM_NEXT ? ((port & 0xC002u) == 0x4000u) : ((port & 0x8002u) == 0u))) {
            if ((port_7ffd_ & 0x20u) == 0u) {
                port_7ffd_ = val;
                if (system_ == STORM_SYS_ZX_SPECTRUM_NEXT) {
                    next_mmu_[6] = static_cast<uint8_t>((val & 7u) * 2u);
                    next_mmu_[7] = static_cast<uint8_t>((val & 7u) * 2u + 1u);
                }
                update_memory_map();
            }
            return;
        }
    }

    int resolve_active_pal_bank() const {
        uint8_t ctrl = next_regs_[0x43];
        switch ((ctrl >> 4) & 7u) {
            case 0: return 0; // ULA 0
            case 4: return 1; // ULA 1
            case 1: return 2; // Layer 2 0
            case 5: return 3; // Layer 2 1
            case 2: return 4; // Sprites 0
            case 6: return 5; // Sprites 1
            case 3: return 6; // Tilemap 0
            case 7: return 7; // Tilemap 1
            default: return 0;
        }
    }

    void step_copper_scanline(int sl) {
        if (sl == 0 && copper_ctrl_ == 3u) {
            copper_pc_ = 0;
        }
        for (int steps = 0; steps < 256; ++steps) {
            uint16_t addr = static_cast<uint16_t>((copper_pc_ & 1023u) * 2u);
            uint8_t hi = copper_ram_[addr];
            uint8_t lo = copper_ram_[addr + 1u];
            if (hi & 0x80u) {
                // WAIT vpos (bits 8..0), hpos (bits 14..9)
                uint16_t wait_v = static_cast<uint16_t>(((hi & 1u) << 8) | lo);
                if (wait_v >= 312u || sl < static_cast<int>(wait_v)) {
                    break; // Wait until target scanline (511 = HALT until frame wrap)
                }
                copper_pc_ = static_cast<uint16_t>((copper_pc_ + 1u) & 1023u);
            } else {
                // MOVE reg, val (reg == 0 is NOP)
                uint8_t reg = hi & 0x7Fu;
                copper_pc_ = static_cast<uint16_t>((copper_pc_ + 1u) & 1023u);
                if (reg != 0) {
                    write_nextreg(reg, lo);
                }
            }
        }
    }

    void write_nextreg(uint8_t reg, uint8_t val) {
        next_regs_[reg] = val;
        if (reg == 0x07u) {
            next_speed_ = val & 3u;
        } else if (reg == 0x12u) {
            layer2_bank_ = val;
            update_memory_map();
        } else if (reg == 0x13u) {
            layer2_shadow_bank_ = val;
            update_memory_map();
        } else if (reg == 0x1Cu) {
            if (val & 1u) clip_idx_l2_ = 0;
            if (val & 2u) clip_idx_spr_ = 0;
            if (val & 4u) clip_idx_ula_ = 0;
            if (val & 8u) clip_idx_tm_ = 0;
        } else if (reg == 0x18u) {
            clip_l2_[clip_idx_l2_ & 3u] = val;
            clip_idx_l2_ = (clip_idx_l2_ + 1u) & 3u;
            clip_l2_written_ = true;
        } else if (reg == 0x19u) {
            clip_spr_[clip_idx_spr_ & 3u] = val;
            clip_idx_spr_ = (clip_idx_spr_ + 1u) & 3u;
            clip_spr_written_ = true;
        } else if (reg == 0x1Au) {
            clip_ula_[clip_idx_ula_ & 3u] = val;
            clip_idx_ula_ = (clip_idx_ula_ + 1u) & 3u;
            clip_ula_written_ = true;
        } else if (reg == 0x1Bu) {
            clip_tm_[clip_idx_tm_ & 3u] = val;
            clip_idx_tm_ = (clip_idx_tm_ + 1u) & 3u;
            clip_tm_written_ = true;
        } else if (reg == 0x34u) {
            sprite_slot_ = val & 0x7Fu;
            sprite_attr_byte_ = 0;
        } else if (reg >= 0x35u && reg <= 0x39u) {
            uint8_t byte_idx = reg - 0x35u;
            uint16_t idx = static_cast<uint16_t>(sprite_slot_) * 5u + byte_idx;
            if (idx < sizeof(sprite_attr_)) {
                sprite_attr_[idx] = val;
            }
            if (byte_idx == 3 && (val & 0x40u) == 0) {
                sprite_attr_[static_cast<uint16_t>(sprite_slot_) * 5u + 4u] = 0;
            }
        } else if (reg >= 0x75u && reg <= 0x79u) {
            uint8_t byte_idx = reg - 0x75u;
            uint16_t idx = static_cast<uint16_t>(sprite_slot_) * 5u + byte_idx;
            if (idx < sizeof(sprite_attr_)) {
                sprite_attr_[idx] = val;
            }
            if (byte_idx == 3 && (val & 0x40u) == 0) {
                sprite_attr_[static_cast<uint16_t>(sprite_slot_) * 5u + 4u] = 0;
            }
            if (byte_idx == 4 || (byte_idx == 3 && (val & 0x40u) == 0)) {
                sprite_slot_ = static_cast<uint8_t>((sprite_slot_ + 1u) & 0x7Fu);
                sprite_attr_byte_ = 0;
            }
        } else if (reg == 0x40u) {
            pal_idx_ = val;
            pal_byte_phase_ = false;
        } else if (reg == 0x43u) {
            pal_sel_ = static_cast<uint8_t>(resolve_active_pal_bank());
            pal_byte_phase_ = false;
        } else if (reg == 0x41u) {
            uint8_t b0 = static_cast<uint8_t>(((val & 2u) >> 1) | (val & 1u));
            uint32_t rgba = rgb333_to_rgba(val, b0);
            next_pal_raw_[pal_sel_ & 7u][pal_idx_] = static_cast<uint16_t>((static_cast<uint16_t>(val) << 1) | (b0 & 1u));
            next_pal_[pal_sel_ & 7u][pal_idx_] = rgba;
            if (pal_sel_ == 2 || pal_sel_ == 3) next_palette_[pal_idx_] = rgba;
            if ((next_regs_[0x43] & 0x80u) == 0) {
                ++pal_idx_;
            }
            pal_byte_phase_ = false;
        } else if (reg == 0x44u) {
            if (!pal_byte_phase_) {
                pal_first_byte_ = val;
                pal_byte_phase_ = true;
            } else {
                uint32_t rgba = rgb333_to_rgba(pal_first_byte_, val & 1u);
                next_pal_raw_[pal_sel_ & 7u][pal_idx_] = static_cast<uint16_t>((static_cast<uint16_t>(pal_first_byte_) << 1) | (val & 1u));
                next_pal_[pal_sel_ & 7u][pal_idx_] = rgba;
                if (pal_sel_ == 2 || pal_sel_ == 3) next_palette_[pal_idx_] = rgba;
                if ((next_regs_[0x43] & 0x80u) == 0) {
                    ++pal_idx_;
                }
                pal_byte_phase_ = false;
            }
        } else if (reg >= 0x50u && reg <= 0x57u) {
            next_mmu_[reg - 0x50u] = val;
            update_memory_map();
        } else if (reg == 0x60u) {
            copper_ram_[copper_write_addr_ & 0x7FFu] = val;
            copper_write_addr_ = static_cast<uint16_t>((copper_write_addr_ + 1u) & 0x7FFu);
        } else if (reg == 0x61u) {
            copper_write_addr_ = static_cast<uint16_t>((copper_write_addr_ & 0x700u) | val);
        } else if (reg == 0x62u) {
            copper_write_addr_ = static_cast<uint16_t>((copper_write_addr_ & 0x0FFu) | ((static_cast<uint16_t>(val & 7u)) << 8));
            uint8_t mode = (val >> 6) & 3u;
            copper_ctrl_ = mode;
            if (mode == 1u || mode == 3u) {
                copper_pc_ = 0;
            }
        } else if (reg == 0x63u) {
            if ((copper_write_addr_ & 1u) == 0u) {
                copper_16_latch_ = val;
                copper_write_addr_ = static_cast<uint16_t>((copper_write_addr_ + 1u) & 0x7FFu);
            } else {
                uint16_t base = static_cast<uint16_t>(copper_write_addr_ & 0x7FEu);
                copper_ram_[base] = copper_16_latch_;
                copper_ram_[base + 1u] = val;
                copper_write_addr_ = static_cast<uint16_t>((copper_write_addr_ + 1u) & 0x7FFu);
            }
        } else if (reg == 0x69u) {
            if (val & 0x80u) layer2_port_ |= 0x02u;
            else             layer2_port_ &= 0xFDu;
            if (val & 0x40u) port_7ffd_ |= 0x08u;
            else             port_7ffd_ &= 0xF7u;
        } else if (reg == 0x8Eu) {
            if (val & 0x08u) {
                uint8_t bank128 = static_cast<uint8_t>((val >> 4) & 0x07u);
                port_7ffd_ = static_cast<uint8_t>((port_7ffd_ & ~0x17u) | bank128 | ((val & 1u) << 4));
                port_1ffd_ = static_cast<uint8_t>((port_1ffd_ & ~0x05u) | ((val & 0x04u) ? 0x01u : 0x00u) | ((val & 0x02u) << 1));
                if ((val & 0x04u) == 0u) {
                    next_mmu_[6] = static_cast<uint8_t>(bank128 * 2u);
                    next_mmu_[7] = static_cast<uint8_t>(bank128 * 2u + 1u);
                    next_regs_[0x56] = next_mmu_[6];
                    next_regs_[0x57] = next_mmu_[7];
                }
                update_memory_map();
            }
        }
    }

    void handle_dma_write(uint8_t val, bool zxn_mode) {
        auto& d = dma_state_;
        if (!d.queue.empty()) {
            uint8_t kind = d.queue.front();
            d.queue.pop_front();
            switch (kind) {
                case 0: d.port_a_addr = (d.port_a_addr & 0xFF00u) | val; break;
                case 1: d.port_a_addr = (d.port_a_addr & 0x00FFu) | (static_cast<uint16_t>(val) << 8); break;
                case 2: d.block_len   = (d.block_len & 0xFF00u) | val; break;
                case 3: d.block_len   = (d.block_len & 0x00FFu) | (static_cast<uint16_t>(val) << 8); break;
                case 4: break; // wr1 timing
                case 5: if (val & 0x20u) d.queue.push_front(8); break; // wr2 timing (+ optional prescaler)
                case 6: d.port_b_addr = (d.port_b_addr & 0xFF00u) | val; break;
                case 7: d.port_b_addr = (d.port_b_addr & 0x00FFu) | (static_cast<uint16_t>(val) << 8); break;
                case 8: d.prescaler = val; break;
                case 9: break; // wr3 mask/match byte
            }
            return;
        }

        if ((val & 0x80u) == 0) {
            if ((val & 0x03u) != 0) { // WR0
                d.wr0 = val;
                d.a_to_b = (val & 0x04u) != 0;
                if (val & 0x08u) d.queue.push_back(0);
                if (val & 0x10u) d.queue.push_back(1);
                if (val & 0x20u) d.queue.push_back(2);
                if (val & 0x40u) d.queue.push_back(3);
            } else if ((val & 0x07u) == 0x04u) { // WR1
                d.wr1 = val;
                if (val & 0x40u) d.queue.push_back(4);
            } else { // WR2
                d.wr2 = val;
                if (val & 0x40u) d.queue.push_back(5);
            }
            return;
        }

        if ((val & 0x83u) == 0x80u) { // WR3
            if (val & 0x08u) d.queue.push_back(9);
            if (val & 0x10u) d.queue.push_back(9);
            if (val & 0x40u) run_dma_transfer(zxn_mode);
        } else if ((val & 0x83u) == 0x81u) { // WR4
            d.wr4 = val;
            if (val & 0x04u) d.queue.push_back(6);
            if (val & 0x08u) d.queue.push_back(7);
        } else if ((val & 0x87u) == 0x82u) { // WR5
            d.wr5 = val;
        } else if ((val & 0x83u) == 0x83u) { // WR6
            if (val == 0xC3u) {
                d = ZxnDmaState{};
            } else if (val == 0xCFu || val == 0xBFu) {
                d.cur_a = d.port_a_addr;
                d.cur_b = d.port_b_addr;
            } else if (val == 0x87u) {
                d.cur_a = d.port_a_addr;
                d.cur_b = d.port_b_addr;
                run_dma_transfer(zxn_mode);
            }
        }
    }

    void run_dma_transfer(bool zxn_mode) {
        auto& d = dma_state_;
        bool a_io = (d.wr1 & 0x08u) != 0;
        bool b_io = (d.wr2 & 0x08u) != 0;
        auto step_delta = [](uint8_t wr) -> int {
            uint8_t m = (wr >> 4) & 3u;
            return (m == 0) ? -1 : (m == 1) ? 1 : 0;
        };
        int da = step_delta(d.wr1);
        int db = step_delta(d.wr2);
        size_t count = zxn_mode ? (d.block_len == 0 ? 65536u : static_cast<size_t>(d.block_len))
                                : (static_cast<size_t>(d.block_len) + 1u);
        for (size_t i = 0; i < count; ++i) {
            uint8_t byte;
            if (d.a_to_b) {
                byte = a_io ? port_in(d.cur_a) : slow_read_cb(this, d.cur_a);
                if (b_io) port_out(d.cur_b, byte);
                else      slow_write_cb(this, d.cur_b, byte);
            } else {
                byte = b_io ? port_in(d.cur_b) : slow_read_cb(this, d.cur_b);
                if (a_io) port_out(d.cur_a, byte);
                else      slow_write_cb(this, d.cur_a, byte);
            }
            d.cur_a = static_cast<uint16_t>(static_cast<int>(d.cur_a) + da);
            d.cur_b = static_cast<uint16_t>(static_cast<int>(d.cur_b) + db);
        }
    }

    bool load_nex(const uint8_t* data, size_t size) {
        if (size < 512) return false;
        const bool is_next_magic = (data[0] == 'N' || data[0] == 'n') &&
                                   (data[1] == 'E' || data[1] == 'e') &&
                                   (data[2] == 'X' || data[2] == 'x') &&
                                   (data[3] == 'T' || data[3] == 't');
        if (!is_next_magic) return false;

        uint8_t num_banks = data[9];
        uint8_t loading_scr = data[10];
        const bool is_v13_or_newer = (data[4] == 'V' || data[4] == 'v') &&
                                     ((data[5] > '1') || (data[5] == '1' && data[7] >= '3'));
        uint8_t loading_scr2 = is_v13_or_newer ? data[156] : 0u;
        border_ = data[11] & 7u;
        cpu_.SP = static_cast<uint16_t>(data[12] | (data[13] << 8));
        cpu_.PC = static_cast<uint16_t>(data[14] | (data[15] << 8));
        cpu_.IFF1 = 0;
        cpu_.IFF2 = 0;
        cpu_.IM = 1;

        static constexpr uint8_t kBankOrder[8] = {5, 2, 0, 1, 3, 4, 6, 7};
        size_t pos = 512;

        // Optional 512-byte 9-bit palette is present for Layer 2 (bit 0), LoRes (bit 2), or v1.3 L2 (loading_scr2 bit 0) when bit 7 == 0
        const bool has_pal_scr = (loading_scr & 0x05u) != 0 || (loading_scr2 & 0x01u) != 0;
        if ((loading_scr & 0x80u) == 0 && has_pal_scr && pos + 512 <= size) {
            for (int i = 0; i < 256; ++i) {
                uint8_t b0 = data[pos + i * 2];
                uint8_t b1 = data[pos + i * 2 + 1];
                uint32_t rgba = rgb333_to_rgba(b0, b1 & 1u);
                next_pal_[2][i] = rgba;
                next_palette_[i] = rgba;
            }
            pos += 512u;
        }
        if (loading_scr & 0x01u) { // Layer 2 loading screen (49152 bytes)
            size_t l2_off = static_cast<size_t>(layer2_bank_) * 16384u;
            size_t cpy = std::min<size_t>(49152u, size > pos ? size - pos : 0);
            if (l2_off + cpy <= ram_.size()) std::memcpy(ram_.data() + l2_off, data + pos, cpy);
            pos += 49152u;
        }
        if (loading_scr & 0x02u) { // ULA loading screen -> Bank 5
            size_t cpy = std::min<size_t>(6912u, size > pos ? size - pos : 0);
            if (5u * 16384u + cpy <= ram_.size()) std::memcpy(ram_.data() + 5u * 16384u, data + pos, cpy);
            pos += 6912u;
        }
        if (loading_scr & 0x04u) { // LoRes (12288 bytes) -> Bank 5
            size_t c1 = std::min<size_t>(6144u, size > pos ? size - pos : 0);
            if (5u * 16384u + c1 <= ram_.size()) std::memcpy(ram_.data() + 5u * 16384u, data + pos, c1);
            size_t c2 = std::min<size_t>(6144u, size > pos + 6144u ? size - (pos + 6144u) : 0);
            if (5u * 16384u + 0x2000u + c2 <= ram_.size()) std::memcpy(ram_.data() + 5u * 16384u + 0x2000u, data + pos + 6144u, c2);
            pos += 12288u;
        }
        if (loading_scr & 0x08u) { // Timex HiRes (6144 + 6144 bytes)
            size_t c1 = std::min<size_t>(6144u, size > pos ? size - pos : 0);
            if (5u * 16384u + c1 <= ram_.size()) std::memcpy(ram_.data() + 5u * 16384u, data + pos, c1);
            size_t c2 = std::min<size_t>(6144u, size > pos + 6144u ? size - (pos + 6144u) : 0);
            if (5u * 16384u + 0x2000u + c2 <= ram_.size()) std::memcpy(ram_.data() + 5u * 16384u + 0x2000u, data + pos + 6144u, c2);
            pos += 12288u;
        }
        if (loading_scr & 0x10u) { // Timex HiCol (6144 + 6144 bytes)
            size_t c1 = std::min<size_t>(6144u, size > pos ? size - pos : 0);
            if (5u * 16384u + c1 <= ram_.size()) std::memcpy(ram_.data() + 5u * 16384u, data + pos, c1);
            size_t c2 = std::min<size_t>(6144u, size > pos + 6144u ? size - (pos + 6144u) : 0);
            if (5u * 16384u + 0x2000u + c2 <= ram_.size()) std::memcpy(ram_.data() + 5u * 16384u + 0x2000u, data + pos + 6144u, c2);
            pos += 12288u;
        }
        if (loading_scr2 & 0x01u) { // NEX v1.3 Layer 2 320x256 / 640x256 loading screen (81920 bytes)
            size_t l2_off = static_cast<size_t>(layer2_bank_) * 16384u;
            size_t cpy = std::min<size_t>(81920u, size > pos ? size - pos : 0);
            if (l2_off + cpy <= ram_.size()) std::memcpy(ram_.data() + l2_off, data + pos, cpy);
            pos += 81920u;
        }

        int loaded = 0;
        for (int b = 0; b < 112 && loaded < num_banks && pos + 16384 <= size; ++b) {
            int bank = (b < 8) ? kBankOrder[b] : b;
            if (data[18 + bank] == 0) continue;
            size_t dst_off = static_cast<size_t>(bank) * 16384u;
            if (dst_off + 16384u <= ram_.size()) {
                std::memcpy(ram_.data() + dst_off, data + pos, 16384u);
            }
            pos += 16384u;
            ++loaded;
        }
        next_mmu_[0] = 0xFF; next_mmu_[1] = 0xFF;
        next_mmu_[2] = 10; next_mmu_[3] = 11;
        next_mmu_[4] = 4;  next_mmu_[5] = 5;
        uint8_t entry_bank = data[139];
        next_mmu_[6] = static_cast<uint8_t>(entry_bank * 2u);
        next_mmu_[7] = static_cast<uint8_t>(entry_bank * 2u + 1u);
        for (int i = 0; i < 8; ++i) next_regs_[0x50 + i] = next_mmu_[i];
        next_speed_ = 3;
        next_regs_[0x07] = 3;
        next_regs_[0x68] &= 0x7Fu;
        clip_l2_[0] = 0; clip_l2_[1] = 255; clip_l2_[2] = 0; clip_l2_[3] = 191;
        clip_l2_written_ = false;
        layer2_port_ = ((loading_scr & 0x01u) || (loading_scr2 & 0x01u)) ? 0x02u : 0x00u;
        if (layer2_port_ & 0x02u) next_regs_[0x69] |= 0x80u;
        if (loading_scr2 & 0x01u) next_regs_[0x70] = (next_regs_[0x70] & 0xCFu) | 0x10u;
        update_memory_map();
        uint16_t file_handle_addr = static_cast<uint16_t>(data[140] | (data[141] << 8));
        if (file_handle_addr >= 0x4000u) {
            slow_write_cb(this, file_handle_addr, 1u);
        }
        compiler_.invalidate_all();
        return true;
    }

    bool load_sna(const uint8_t* data, size_t size) {
        if (size < 49179) return false;
        cpu_.I = data[0];
        cpu_.HL_ = static_cast<uint16_t>(data[1] | (data[2] << 8));
        cpu_.DE_ = static_cast<uint16_t>(data[3] | (data[4] << 8));
        cpu_.BC_ = static_cast<uint16_t>(data[5] | (data[6] << 8));
        cpu_.AF_ = static_cast<uint16_t>(data[7] | (data[8] << 8));
        cpu_.HL  = static_cast<uint16_t>(data[9] | (data[10] << 8));
        cpu_.DE  = static_cast<uint16_t>(data[11] | (data[12] << 8));
        cpu_.BC  = static_cast<uint16_t>(data[13] | (data[14] << 8));
        cpu_.IY  = static_cast<uint16_t>(data[15] | (data[16] << 8));
        cpu_.IX  = static_cast<uint16_t>(data[17] | (data[18] << 8));
        cpu_.IFF1 = cpu_.IFF2 = (data[19] & 0x04u) ? 1 : 0;
        cpu_.R = data[20];
        cpu_.AF = static_cast<uint16_t>(data[21] | (data[22] << 8));
        cpu_.SP = static_cast<uint16_t>(data[23] | (data[24] << 8));
        cpu_.IM = data[25] & 3u;
        border_ = data[26] & 7u;

        // 48K RAM: bank 5 (0x4000), bank 2 (0x8000), bank 0 (0xC000)
        std::memcpy(ram_.data() + 5u * 16384u, data + 27, 16384);
        std::memcpy(ram_.data() + 2u * 16384u, data + 27 + 16384, 16384);
        std::memcpy(ram_.data() + 0u * 16384u, data + 27 + 32768, 16384);

        if (size >= 49183 + 16384) { // 128K SNA
            cpu_.PC = static_cast<uint16_t>(data[49179] | (data[49180] << 8));
            port_7ffd_ = data[49181];
            uint8_t cur_bank = port_7ffd_ & 7u;
            std::memcpy(ram_.data() + static_cast<size_t>(cur_bank) * 16384u, data + 27 + 32768, 16384);
            size_t pos = 49183;
            for (uint8_t b = 0; b < 8 && pos + 16384 <= size; ++b) {
                if (b == 5 || b == 2 || b == cur_bank) continue;
                std::memcpy(ram_.data() + static_cast<size_t>(b) * 16384u, data + pos, 16384);
                pos += 16384;
            }
            next_mmu_[6] = static_cast<uint8_t>(cur_bank * 2u);
            next_mmu_[7] = static_cast<uint8_t>(cur_bank * 2u + 1u);
        } else {
            uint8_t lo = slow_read_cb(this, cpu_.SP);
            uint8_t hi = slow_read_cb(this, static_cast<uint16_t>(cpu_.SP + 1));
            cpu_.SP += 2;
            cpu_.PC = static_cast<uint16_t>(lo | (hi << 8));
        }
        update_memory_map();
        compiler_.invalidate_all();
        return true;
    }

    bool load_z80(const uint8_t* data, size_t size) {
        if (size < 32) return false;
        cpu_.A = data[0]; cpu_.F = data[1];
        cpu_.C = data[2]; cpu_.B = data[3];
        cpu_.L = data[4]; cpu_.H = data[5];
        uint16_t pc = static_cast<uint16_t>(data[6] | (data[7] << 8));
        cpu_.SP = static_cast<uint16_t>(data[8] | (data[9] << 8));
        cpu_.I = data[10];
        cpu_.R = static_cast<uint8_t>((data[11] & 0x7Fu) | ((data[12] & 1u) << 7));
        border_ = (data[12] >> 1) & 7u;
        bool compressed = (data[12] & 0x20u) != 0;
        cpu_.E = data[13]; cpu_.D = data[14];
        cpu_.C_ = data[15]; cpu_.B_ = data[16];
        cpu_.E_ = data[17]; cpu_.D_ = data[18];
        cpu_.L_ = data[19]; cpu_.H_ = data[20];
        cpu_.A_ = data[21]; cpu_.F_ = data[22];
        cpu_.IY = static_cast<uint16_t>(data[23] | (data[24] << 8));
        cpu_.IX = static_cast<uint16_t>(data[25] | (data[26] << 8));
        cpu_.IFF1 = data[27] ? 1 : 0;
        cpu_.IFF2 = data[28] ? 1 : 0;
        cpu_.IM = data[29] & 3u;

        auto unpack = [&](const uint8_t* src, size_t slen, uint8_t* dst, size_t dlen, bool rle) {
            if (!rle) {
                std::memcpy(dst, src, std::min(slen, dlen));
                return;
            }
            size_t si = 0, di = 0;
            while (si < slen && di < dlen) {
                if (si + 3 < slen && src[si] == 0xED && src[si + 1] == 0xED) {
                    uint8_t cnt = src[si + 2];
                    uint8_t val = src[si + 3];
                    si += 4;
                    for (uint8_t k = 0; k < cnt && di < dlen; ++k) dst[di++] = val;
                } else {
                    dst[di++] = src[si++];
                }
            }
        };

        if (pc != 0) {
            cpu_.PC = pc;
            std::vector<uint8_t> tmp(49152, 0);
            unpack(data + 30, size - 30, tmp.data(), 49152, compressed);
            std::memcpy(ram_.data() + 5u * 16384u, tmp.data(), 16384);
            std::memcpy(ram_.data() + 2u * 16384u, tmp.data() + 16384, 16384);
            std::memcpy(ram_.data() + 0u * 16384u, tmp.data() + 32768, 16384);
        } else {
            uint16_t hdr2 = static_cast<uint16_t>(data[30] | (data[31] << 8));
            cpu_.PC = static_cast<uint16_t>(data[32] | (data[33] << 8));
            uint8_t hw = data[34];
            if (hdr2 >= 23 && (hw == 4 || hw == 5)) port_7ffd_ = data[35];
            size_t pos = 32 + hdr2;
            while (pos + 3 <= size) {
                uint16_t blk_len = static_cast<uint16_t>(data[pos] | (data[pos + 1] << 8));
                uint8_t pg = data[pos + 2];
                pos += 3;
                size_t raw_len = (blk_len == 0xFFFF) ? 16384u : blk_len;
                if (pos + raw_len > size) break;
                int bank = (pg >= 3 && pg <= 10) ? (pg - 3) : -1;
                if (bank >= 0) {
                    unpack(data + pos, raw_len, ram_.data() + static_cast<size_t>(bank) * 16384u, 16384u, blk_len != 0xFFFF);
                }
                pos += raw_len;
            }
        }
        update_memory_map();
        compiler_.invalidate_all();
        return true;
    }

    bool load_tap(const uint8_t* data, size_t size) {
        tap_blocks_.clear();
        size_t pos = 0;
        while (pos + 2 <= size) {
            uint16_t blen = static_cast<uint16_t>(data[pos] | (data[pos + 1] << 8));
            pos += 2;
            if (blen == 0 || pos + blen > size) break;
            TapBlock b{};
            if (data[pos] == 0x00 && blen >= 12) {
                char nm[11]{};
                std::memcpy(nm, data + pos + 2, 10);
                b.name = nm;
            } else {
                b.name = "Data (" + std::to_string(blen) + "B)";
            }
            b.data.assign(data + pos, data + pos + blen);
            tap_blocks_.push_back(std::move(b));
            pos += blen;
        }
        tap_cursor_ = 0;
        tape_playing_ = !tap_blocks_.empty();
        auto_boot_tap_if_possible();
        schedule_tape_boot_macro();
        return !tap_blocks_.empty();
    }

    bool load_tzx(const uint8_t* data, size_t size) {
        if (size < 10 || std::memcmp(data, "ZXTape!", 7) != 0) return false;
        tap_blocks_.clear();
        size_t pos = 10;
        while (pos < size) {
            uint8_t id = data[pos++];
            if (id == 0x10 && pos + 4 <= size) {
                uint16_t blen = static_cast<uint16_t>(data[pos + 2] | (data[pos + 3] << 8));
                pos += 4;
                if (pos + blen > size) break;
                TapBlock b{};
                b.name = "TZX Standard (" + std::to_string(blen) + "B)";
                b.data.assign(data + pos, data + pos + blen);
                tap_blocks_.push_back(std::move(b));
                pos += blen;
            } else if (id == 0x11 && pos + 18 <= size) {
                uint32_t blen = static_cast<uint32_t>(data[pos + 15] | (data[pos + 16] << 8) | (data[pos + 17] << 16));
                pos += 18;
                if (pos + blen > size) break;
                TapBlock b{};
                b.name = "TZX Turbo (" + std::to_string(blen) + "B)";
                b.data.assign(data + pos, data + pos + blen);
                tap_blocks_.push_back(std::move(b));
                pos += blen;
            } else if (id == 0x12 && pos + 4 <= size) { pos += 4; }
            else if (id == 0x13 && pos < size) { uint8_t n = data[pos++]; pos += static_cast<size_t>(n) * 2u; }
            else if (id == 0x14 && pos + 10 <= size) {
                uint32_t blen = static_cast<uint32_t>(data[pos + 7] | (data[pos + 8] << 8) | (data[pos + 9] << 16));
                pos += 10 + blen;
            } else if (id == 0x15 && pos + 8 <= size) {
                uint32_t blen = static_cast<uint32_t>(data[pos + 5] | (data[pos + 6] << 8) | (data[pos + 7] << 16));
                pos += 8 + blen;
            } else if ((id == 0x18 || id == 0x19) && pos + 4 <= size) {
                uint32_t blen = static_cast<uint32_t>(data[pos] | (data[pos + 1] << 8) | (data[pos + 2] << 16) | (data[pos + 3] << 24));
                pos += 4 + blen;
            } else if (id == 0x20 && pos + 2 <= size) { pos += 2; }
            else if (id == 0x21 && pos < size) { uint8_t l = data[pos++]; pos += l; }
            else if (id == 0x22 || id == 0x25 || id == 0x27) { /* 0-byte blocks */ }
            else if ((id == 0x23 || id == 0x24) && pos + 2 <= size) { pos += 2; }
            else if (id == 0x26 && pos + 2 <= size) { uint16_t n = static_cast<uint16_t>(data[pos] | (data[pos + 1] << 8)); pos += 2 + static_cast<size_t>(n) * 2u; }
            else if (id == 0x28 && pos + 2 <= size) { uint16_t l = static_cast<uint16_t>(data[pos] | (data[pos + 1] << 8)); pos += 2 + l; }
            else if (id == 0x2A && pos + 4 <= size) { pos += 4; }
            else if (id == 0x2B && pos + 5 <= size) { pos += 5; }
            else if (id == 0x30 && pos < size) { uint8_t l = data[pos++]; pos += l; }
            else if (id == 0x31 && pos + 2 <= size) { uint8_t l = data[pos + 1]; pos += 2 + l; }
            else if (id == 0x32 && pos + 2 <= size) { uint16_t l = static_cast<uint16_t>(data[pos] | (data[pos + 1] << 8)); pos += 2 + l; }
            else if (id == 0x33 && pos < size) { uint8_t n = data[pos++]; pos += static_cast<size_t>(n) * 3u; }
            else if (id == 0x35 && pos + 20 <= size) {
                uint32_t l = static_cast<uint32_t>(data[pos + 16] | (data[pos + 17] << 8) | (data[pos + 18] << 16) | (data[pos + 19] << 24));
                pos += 20 + l;
            } else if (id == 0x5A && pos + 9 <= size) { pos += 9; }
            else break;
        }
        tap_cursor_ = 0;
        tape_playing_ = !tap_blocks_.empty();
        auto_boot_tap_if_possible();
        schedule_tape_boot_macro();
        return !tap_blocks_.empty();
    }

    bool load_trd_scl(const uint8_t* data, size_t size, const std::string& ext) {
        disk_image_.assign(data, data + size);
        has_disk_ = true;
        // If SCL, extract first CODE/BASIC file into RAM cleanly if no interactive TR-DOS shell requested
        if (ext == "scl" && size >= 12 && std::memcmp(data, "SINCLAIR", 8) == 0) {
            uint8_t nfiles = data[8];
            size_t dir_end = 9 + static_cast<size_t>(nfiles) * 14u;
            size_t sec_pos = dir_end;
            for (uint8_t i = 0; i < nfiles && (9 + i * 14 + 14 <= size); ++i) {
                const uint8_t* ent = data + 9 + i * 14;
                char type = static_cast<char>(ent[8]);
                uint16_t start = static_cast<uint16_t>(ent[9] | (ent[10] << 8));
                uint16_t len = static_cast<uint16_t>(ent[11] | (ent[12] << 8));
                uint8_t secs = ent[13];
                size_t byte_len = static_cast<size_t>(secs) * 256u;
                if (type == 'C' && start >= 0x4000u && sec_pos + len <= size) {
                    for (uint16_t k = 0; k < len; ++k) {
                        slow_write_cb(this, static_cast<uint16_t>(start + k), data[sec_pos + k]);
                    }
                    if (start >= 0x5D00u && cpu_.PC == 0x0000u) {
                        cpu_.PC = start;
                    }
                }
                sec_pos += byte_len;
            }
        } else if (ext == "trd" && size >= 2048) {
            // Find bootable CODE/screen or BASIC USR entry in TR-DOS catalog
            uint16_t basic_usr = 0;
            for (int f = 0; f < 128; ++f) {
                const uint8_t* ent = data + f * 16;
                if (ent[0] == 0) break;
                if (ent[0] == 1) continue;
                uint16_t start = static_cast<uint16_t>(ent[9] | (ent[10] << 8));
                uint16_t len = static_cast<uint16_t>(ent[11] | (ent[12] << 8));
                size_t trk = ent[15], sec = ent[14];
                size_t off = (trk * 16u + sec) * 256u;
                if (ent[8] == 'C') {
                    if (start >= 0x4000u && off + len <= size) {
                        for (uint16_t k = 0; k < len; ++k) {
                            slow_write_cb(this, static_cast<uint16_t>(start + k), data[off + k]);
                        }
                        if (start >= 0x5D00u && cpu_.PC == 0x0000u) {
                            cpu_.PC = start;
                        }
                    }
                } else if (ent[8] == 'B' && basic_usr == 0 && off + len <= size) {
                    // Scan BASIC loader for RANDOMIZE USR (0xF9 0xC0) + 5-byte number (0x0E)
                    for (uint16_t k = 0; k + 7 < len; ++k) {
                        if (data[off + k] == 0xF9 && data[off + k + 1] == 0xC0) {
                            for (uint16_t j = k + 2; j + 5 < len && j < k + 12; ++j) {
                                if (data[off + j] == 0x0E && data[off + j + 1] == 0x00 && data[off + j + 2] == 0x00) {
                                    uint16_t cand = static_cast<uint16_t>(data[off + j + 3] | (data[off + j + 4] << 8));
                                    if (cand >= 0x5B00u) {
                                        basic_usr = cand;
                                        break;
                                    }
                                }
                            }
                            if (basic_usr != 0) break;
                        }
                    }
                }
            }
            if (cpu_.PC == 0x0000u && basic_usr >= 0x5B00u) {
                cpu_.PC = basic_usr;
            }
        }
        return true;
    }

    void auto_boot_tap_if_possible() {
        bool has_basic = false;
        for (const auto& blk : tap_blocks_) {
            if (blk.data.size() >= 18 && blk.data[0] == 0x00 && blk.data[1] == 0x00) {
                has_basic = true;
                break;
            }
        }
        if (has_basic) {
            // Let the Spectrum ROM load and run the BASIC loader via LOAD ""
            return;
        }
        // Header+CODE-only TAP: preload CODE blocks directly
        for (size_t i = 0; i + 1 < tap_blocks_.size(); ++i) {
            const auto& hdr = tap_blocks_[i].data;
            const auto& dat = tap_blocks_[i + 1].data;
            if (hdr.size() >= 18 && hdr[0] == 0x00 && hdr[1] == 0x03 && dat.size() >= 2 && dat[0] == 0xFF) {
                uint16_t start = static_cast<uint16_t>(hdr[14] | (hdr[15] << 8));
                size_t payload_len = dat.size() - 2;
                for (size_t k = 0; k < payload_len && start + k < 65536u; ++k) {
                    slow_write_cb(this, static_cast<uint16_t>(start + k), dat[1 + k]);
                }
                if (start > 0x5C00u && cpu_.PC == 0x0000u) {
                    cpu_.PC = start;
                }
            }
        }
    }

    void schedule_tape_boot_macro() {
        boot_macro_.clear();
        boot_tape_pending_ = false;
        if (tap_blocks_.empty() || cpu_.PC != 0x0000u) return;

        boot_tape_pending_ = true;
        // Frame 25: ENTER for 128K menu ("Tape Loader")
        boot_macro_.push_back({ 25, STORM_VKEY_ENTER, true, false });
        boot_macro_.push_back({ 28, STORM_VKEY_ENTER, false, false });
        // Frame 45+: if still at 48K BASIC prompt (tap_cursor_ == 0), inject LOAD "" + ENTER
        boot_macro_.push_back({ 45, STORM_VKEY_J, true, true });
        boot_macro_.push_back({ 48, STORM_VKEY_J, false, true });
        boot_macro_.push_back({ 51, STORM_VKEY_SYMBOL_SHIFT, true, true });
        boot_macro_.push_back({ 52, STORM_VKEY_P, true, true });
        boot_macro_.push_back({ 55, STORM_VKEY_P, false, true });
        boot_macro_.push_back({ 56, STORM_VKEY_SYMBOL_SHIFT, false, true });
        boot_macro_.push_back({ 58, STORM_VKEY_SYMBOL_SHIFT, true, true });
        boot_macro_.push_back({ 59, STORM_VKEY_P, true, true });
        boot_macro_.push_back({ 62, STORM_VKEY_P, false, true });
        boot_macro_.push_back({ 63, STORM_VKEY_SYMBOL_SHIFT, false, true });
        boot_macro_.push_back({ 65, STORM_VKEY_ENTER, true, true });
        boot_macro_.push_back({ 68, STORM_VKEY_ENTER, false, true });
    }

    void step_auto_boot() {
        if (!boot_tape_pending_) return;
        while (!boot_macro_.empty() && boot_macro_.front().frame <= frame_counter_) {
            const auto act = boot_macro_.front();
            boot_macro_.pop_front();
            if (act.only_if_unstarted && (tap_cursor_ > 0 || !tape_playing_)) {
                if (!act.down) set_key(act.vkey, false);
                continue;
            }
            set_key(act.vkey, act.down);
        }
        if (boot_macro_.empty()) {
            boot_tape_pending_ = false;
        }
    }

    bool handle_tape_trap() {
        if (tap_cursor_ < 0 || tap_cursor_ >= static_cast<int>(tap_blocks_.size())) {
            tape_playing_ = false;
            return false;
        }
        const uint8_t expected_flag = (cpu_.PC <= 0x0557u) ? cpu_.A : cpu_.A_;

        // Unwind stack back to 0x053F (pushed at 0x0561 inside LD-BYTES) if we trapped inside 0x0562..0x0604
        auto pop_word = [&]() -> uint16_t {
            uint8_t lo = slow_read_cb(this, cpu_.SP);
            uint8_t hi = slow_read_cb(this, static_cast<uint16_t>(cpu_.SP + 1));
            cpu_.SP += 2;
            return static_cast<uint16_t>(lo | (hi << 8));
        };

        if (cpu_.PC >= 0x0562u) {
            bool found_ret = false;
            uint16_t saved_sp = cpu_.SP;
            for (int depth = 0; depth < 4; ++depth) {
                uint16_t w = pop_word();
                if (w == 0x053Fu) {
                    found_ret = true;
                    break;
                }
            }
            if (!found_ret) {
                cpu_.SP = saved_sp;
                return false;
            }
        }

        const auto& blk = tap_blocks_[tap_cursor_].data;
        if (blk.size() < 2) {
            ++tap_cursor_;
            if (tap_cursor_ >= static_cast<int>(tap_blocks_.size())) tape_playing_ = false;
            cpu_.F &= static_cast<uint8_t>(~0x01u);
            cpu_.PC = (cpu_.PC >= 0x0562u) ? 0x053Fu : pop_word();
            return true;
        }

        if (blk[0] != expected_flag) {
            ++tap_cursor_;
            if (tap_cursor_ >= static_cast<int>(tap_blocks_.size())) tape_playing_ = false;
            cpu_.F &= static_cast<uint8_t>(~0x01u);
            cpu_.PC = (cpu_.PC >= 0x0562u) ? 0x053Fu : pop_word();
            return true;
        }

        uint16_t ix = cpu_.IX;
        uint16_t de = cpu_.DE;
        size_t copy_n = std::min<size_t>(de, blk.size() - 2);
        for (size_t i = 0; i < copy_n; ++i) {
            slow_write_cb(this, static_cast<uint16_t>(ix + i), blk[1 + i]);
        }
        cpu_.IX = static_cast<uint16_t>(ix + copy_n);
        cpu_.DE = static_cast<uint16_t>(de - copy_n);
        cpu_.F |= 0x01u; // Carry = success
        cpu_.PC = (cpu_.PC >= 0x0562u) ? 0x053Fu : pop_word();
        ++tap_cursor_;
        if (tap_cursor_ >= static_cast<int>(tap_blocks_.size())) tape_playing_ = false;
        return true;
    }

    void rebuild_key_matrix() {
        std::fill(std::begin(key_rows_), std::end(key_rows_), 0x1Fu);
        auto set_bit = [&](int row, int bit) { key_rows_[row] &= static_cast<uint8_t>(~(1u << bit)); };
        static constexpr struct { int vk; int row; int bit; } kMap[] = {
            {STORM_VKEY_CAPS_SHIFT, 0, 0}, {STORM_VKEY_Z, 0, 1}, {STORM_VKEY_X, 0, 2}, {STORM_VKEY_C, 0, 3}, {STORM_VKEY_V, 0, 4},
            {STORM_VKEY_A, 1, 0}, {STORM_VKEY_S, 1, 1}, {STORM_VKEY_D, 1, 2}, {STORM_VKEY_F, 1, 3}, {STORM_VKEY_G, 1, 4},
            {STORM_VKEY_Q, 2, 0}, {STORM_VKEY_W, 2, 1}, {STORM_VKEY_E, 2, 2}, {STORM_VKEY_R, 2, 3}, {STORM_VKEY_T, 2, 4},
            {STORM_VKEY_1, 3, 0}, {STORM_VKEY_2, 3, 1}, {STORM_VKEY_3, 3, 2}, {STORM_VKEY_4, 3, 3}, {STORM_VKEY_5, 3, 4},
            {STORM_VKEY_0, 4, 0}, {STORM_VKEY_9, 4, 1}, {STORM_VKEY_8, 4, 2}, {STORM_VKEY_7, 4, 3}, {STORM_VKEY_6, 4, 4},
            {STORM_VKEY_P, 5, 0}, {STORM_VKEY_O, 5, 1}, {STORM_VKEY_I, 5, 2}, {STORM_VKEY_U, 5, 3}, {STORM_VKEY_Y, 5, 4},
            {STORM_VKEY_ENTER, 6, 0}, {STORM_VKEY_L, 6, 1}, {STORM_VKEY_K, 6, 2}, {STORM_VKEY_J, 6, 3}, {STORM_VKEY_H, 6, 4},
            {STORM_VKEY_SPACE, 7, 0}, {STORM_VKEY_SYMBOL_SHIFT, 7, 1}, {STORM_VKEY_M, 7, 2}, {STORM_VKEY_N, 7, 3}, {STORM_VKEY_B, 7, 4},
        };
        for (const auto& m : kMap) {
            if (vkey_down_[m.vk]) set_bit(m.row, m.bit);
        }
        if (vkey_down_[STORM_VKEY_BACKSPACE]) { set_bit(0, 0); set_bit(4, 0); }
        if (vkey_down_[STORM_VKEY_LEFT])      { set_bit(0, 0); set_bit(3, 4); }
        if (vkey_down_[STORM_VKEY_DOWN])      { set_bit(0, 0); set_bit(4, 4); }
        if (vkey_down_[STORM_VKEY_UP])        { set_bit(0, 0); set_bit(4, 3); }
        if (vkey_down_[STORM_VKEY_RIGHT])     { set_bit(0, 0); set_bit(4, 2); }
        if (vkey_down_[STORM_VKEY_BREAK])     { set_bit(0, 0); set_bit(7, 0); }
        if (vkey_down_[STORM_VKEY_EDIT])      { set_bit(0, 0); set_bit(3, 0); }
        if (vkey_down_[STORM_VKEY_GRAPH])     { set_bit(0, 0); set_bit(4, 1); }
        if (vkey_down_[STORM_VKEY_EXTEND])    { set_bit(0, 0); set_bit(7, 1); }
        if (vkey_down_[STORM_VKEY_COMMA])     { set_bit(7, 1); set_bit(7, 3); }
        if (vkey_down_[STORM_VKEY_PERIOD])    { set_bit(7, 1); set_bit(7, 2); }
        if (vkey_down_[STORM_VKEY_SLASH])     { set_bit(7, 1); set_bit(0, 4); }
        if (vkey_down_[STORM_VKEY_SEMICOLON]) { set_bit(7, 1); set_bit(5, 1); }
        if (vkey_down_[STORM_VKEY_QUOTE])     { set_bit(7, 1); set_bit(5, 0); }
        if (vkey_down_[STORM_VKEY_MINUS])     { set_bit(7, 1); set_bit(6, 3); }
        if (vkey_down_[STORM_VKEY_EQUAL])     { set_bit(7, 1); set_bit(6, 1); }
        if (vkey_down_[STORM_VKEY_LBRACKET])  { set_bit(7, 1); set_bit(5, 4); }
        if (vkey_down_[STORM_VKEY_RBRACKET])  { set_bit(7, 1); set_bit(5, 3); }
        if (vkey_down_[STORM_VKEY_BACKSLASH]) { set_bit(7, 1); set_bit(1, 2); }
        if (joy_type_ == STORM_JOY_TYPE_SINCLAIR_1) {
            if (joy_mask_ & STORM_JOY_LEFT)  set_bit(4, 4);
            if (joy_mask_ & STORM_JOY_RIGHT) set_bit(4, 3);
            if (joy_mask_ & STORM_JOY_DOWN)  set_bit(4, 2);
            if (joy_mask_ & STORM_JOY_UP)    set_bit(4, 1);
            if (joy_mask_ & (STORM_JOY_FIRE1 | STORM_JOY_FIRE2)) set_bit(4, 0);
        } else if (joy_type_ == STORM_JOY_TYPE_SINCLAIR_2) {
            if (joy_mask_ & STORM_JOY_LEFT)  set_bit(3, 0);
            if (joy_mask_ & STORM_JOY_RIGHT) set_bit(3, 1);
            if (joy_mask_ & STORM_JOY_DOWN)  set_bit(3, 2);
            if (joy_mask_ & STORM_JOY_UP)    set_bit(3, 3);
            if (joy_mask_ & (STORM_JOY_FIRE1 | STORM_JOY_FIRE2)) set_bit(3, 4);
        } else if (joy_type_ == STORM_JOY_TYPE_CURSOR) {
            if (joy_mask_ & STORM_JOY_LEFT)  set_bit(3, 4);
            if (joy_mask_ & STORM_JOY_DOWN)  set_bit(4, 4);
            if (joy_mask_ & STORM_JOY_UP)    set_bit(4, 3);
            if (joy_mask_ & STORM_JOY_RIGHT) set_bit(4, 2);
            if (joy_mask_ & (STORM_JOY_FIRE1 | STORM_JOY_FIRE2)) set_bit(4, 0);
        }
        if (joy2_mask_ != 0) {
            if (joy_type_ == STORM_JOY_TYPE_SINCLAIR_2) {
                // P2 falls back to Sinclair 1 (6-0) when P1 uses Sinclair 2
                if (joy2_mask_ & STORM_JOY_LEFT)  set_bit(4, 4);
                if (joy2_mask_ & STORM_JOY_RIGHT) set_bit(4, 3);
                if (joy2_mask_ & STORM_JOY_DOWN)  set_bit(4, 2);
                if (joy2_mask_ & STORM_JOY_UP)    set_bit(4, 1);
                if (joy2_mask_ & (STORM_JOY_FIRE1 | STORM_JOY_FIRE2)) set_bit(4, 0);
            } else {
                // P2 drives Sinclair Port 2 (1-5: 1=Left, 2=Right, 3=Down, 4=Up, 5=Fire)
                if (joy2_mask_ & STORM_JOY_LEFT)  set_bit(3, 0);
                if (joy2_mask_ & STORM_JOY_RIGHT) set_bit(3, 1);
                if (joy2_mask_ & STORM_JOY_DOWN)  set_bit(3, 2);
                if (joy2_mask_ & STORM_JOY_UP)    set_bit(3, 3);
                if (joy2_mask_ & (STORM_JOY_FIRE1 | STORM_JOY_FIRE2)) set_bit(3, 4);
            }
        }
    }

    void render_video(std::vector<uint32_t>& out_rgba, int& out_w, int& out_h) {
        // ATM Turbo EGA 320x200 (mode 0), Hi-Res 640x200 (mode 2), and Text 80x25 (mode 6)
        uint8_t atm_mode = (system_ == STORM_SYS_ATM_TURBO) ? (port_77_ & 7u) : 3u;
        if (system_ == STORM_SYS_ATM_TURBO && atm_mode == 0) { // EGA 320x200
            out_w = 320; out_h = 200;
            out_rgba.resize(320u * 200u);
            const uint8_t* v0 = ram_.data() + 5u * 16384u;
            const uint8_t* v1 = ram_.data() + 7u * 16384u;
            for (int y = 0; y < 200; ++y) {
                for (int x = 0; x < 320; x += 2) {
                    size_t idx = static_cast<size_t>(y) * 40u + static_cast<size_t>(x / 8);
                    const uint8_t* src = ((x & 2) ? v1 : v0) + ((x & 4) ? 0x2000u : 0u);
                    uint8_t b = src[idx % 16384u];
                    out_rgba[static_cast<size_t>(y) * 320u + x] = atm_palette_[b & 0x0Fu];
                    out_rgba[static_cast<size_t>(y) * 320u + x + 1] = atm_palette_[(b >> 4) & 0x0Fu];
                }
            }
            return;
        }
        if (system_ == STORM_SYS_ATM_TURBO && atm_mode == 2) { // ATM Hi-Res 640x200 1bpp
            out_w = 640; out_h = 200;
            out_rgba.resize(640u * 200u);
            const uint8_t* v0 = ram_.data() + 5u * 16384u;
            const uint8_t* v1 = ram_.data() + 7u * 16384u;
            for (int y = 0; y < 200; ++y) {
                uint32_t* dst = out_rgba.data() + static_cast<size_t>(y) * 640u;
                for (int col = 0; col < 80; ++col) {
                    const uint8_t* plane = (col & 1) ? v1 : v0;
                    size_t off = static_cast<size_t>(y) * 40u + static_cast<size_t>(col >> 1);
                    uint8_t pix = plane[off % 8192u];
                    uint8_t attr = plane[(0x2000u + off) % 16384u];
                    uint32_t ink = atm_palette_[attr & 0x0Fu];
                    uint32_t pap = atm_palette_[(attr >> 4) & 0x0Fu];
                    for (int bit = 0; bit < 8; ++bit) {
                        dst[col * 8 + bit] = ((pix >> (7 - bit)) & 1u) ? ink : pap;
                    }
                }
            }
            return;
        }
        if (system_ == STORM_SYS_ATM_TURBO && atm_mode == 6) { // ATM Text 80x25 (640x200)
            out_w = 640; out_h = 200;
            out_rgba.resize(640u * 200u);
            const uint8_t* v0 = ram_.data() + 5u * 16384u;
            const uint8_t* v1 = ram_.data() + 7u * 16384u;
            for (int row = 0; row < 25; ++row) {
                for (int col = 0; col < 80; ++col) {
                    size_t off = static_cast<size_t>(row) * 64u + static_cast<size_t>(col >> 1);
                    uint8_t ch = ((col & 1) ? v1 : v0)[(0x1C00u + off) % 16384u];
                    uint8_t attr = ((col & 1) ? v1 : v0)[(0x2000u + off) % 16384u];
                    uint32_t ink = atm_palette_[attr & 0x0Fu];
                    uint32_t pap = atm_palette_[(attr >> 4) & 0x0Fu];
                    for (int py = 0; py < 8; ++py) {
                        uint8_t glyph = sgen_font_[(static_cast<size_t>(ch) * 8u + static_cast<size_t>(py)) % sgen_font_.size()];
                        uint32_t* dst = out_rgba.data() + static_cast<size_t>(row * 8 + py) * 640u + col * 8;
                        for (int bit = 0; bit < 8; ++bit) {
                            dst[bit] = ((glyph >> (7 - bit)) & 1u) ? ink : pap;
                        }
                    }
                }
            }
            return;
        }

        // Standard Spectrum / Next layered compositor
        const bool is_next = (system_ == STORM_SYS_ZX_SPECTRUM_NEXT);
        const bool l2_on = is_next && ((layer2_port_ & 0x02u) != 0 || (next_regs_[0x69] & 0x80u) != 0);
        const uint8_t l2_mode_top = (next_regs_[0x70] >> 4) & 3u;
        const bool tm_on = is_next && (next_regs_[0x6B] & 0x80u) != 0;
        const bool tm_80 = tm_on && ((next_regs_[0x6B] & 0x40u) != 0);
        const bool hi_width = (l2_on && l2_mode_top == 2u) || tm_80;
        const bool l2_wide = (l2_on && (l2_mode_top == 1u || l2_mode_top == 2u)) || tm_on;
        const int bx = l2_wide ? 32 : ((cfg_.border_mode == 0) ? 0 : (cfg_.border_mode == 2 ? 48 : 32));
        const int by = l2_wide ? 32 : ((cfg_.border_mode == 0) ? 0 : (cfg_.border_mode == 2 ? 48 : 24));
        const int base_w = l2_wide ? 320 : (256 + bx * 2);
        const int xscale_out = hi_width ? 2 : 1;
        out_w = base_w * xscale_out;
        out_h = l2_wide ? 256 : (192 + by * 2);
        auto put_px_scaled = [&](int dy, int dx_base, uint32_t col) {
            if (dy < 0 || dy >= out_h || dx_base < 0 || dx_base >= base_w) return;
            uint32_t* row = out_rgba.data() + static_cast<size_t>(dy) * static_cast<size_t>(out_w);
            if (xscale_out == 1) {
                row[dx_base] = col;
            } else {
                row[dx_base * 2] = col;
                row[dx_base * 2 + 1] = col;
            }
        };
        const uint32_t border_rgba = is_next ? next_pal_[(next_regs_[0x43] & 0x01u) ? 1u : 0u][128u + (border_ & 7u)] : kZxPalette[border_ & 7u];
        out_rgba.assign(static_cast<size_t>(out_w) * static_cast<size_t>(out_h), border_rgba);

        const uint8_t screen_bank = (port_7ffd_ & 0x08u) ? 7u : 5u;
        const uint8_t* vram = ram_.data() + static_cast<size_t>(screen_bank) * 16384u;
        const bool flash_inv = ((frame_counter_ / 16u) & 1u) != 0;
        const uint8_t ula_pal_bank = (next_regs_[0x43] & 0x01u) ? 1u : 0u;
        const uint8_t l2_pal_bank  = (next_regs_[0x43] & 0x02u) ? 3u : 2u;
        const uint8_t spr_pal_bank = (next_regs_[0x43] & 0x04u) ? 5u : 4u;
        const uint8_t tm_pal_bank  = (next_regs_[0x43] & 0x08u) ? 7u : 6u;
        const uint8_t l2_transp = next_regs_[0x14];
        const bool spr_on = is_next && (next_regs_[0x15] & 0x01u) != 0;
        const bool ula_disabled = is_next && (next_regs_[0x68] & 0x80u) != 0;
        const uint8_t prio = (next_regs_[0x15] >> 2) & 7u; // 0:SLU 1:LSU 2:SUL 3:LUS 4:USL 5:ULS

        auto draw_ula_only = [&]() {
            if (ula_disabled) return;
            const int ucx0 = (is_next && clip_ula_written_) ? static_cast<int>(clip_ula_[0]) : 0;
            const int ucx1 = (is_next && clip_ula_written_) ? static_cast<int>(clip_ula_[1]) : 255;
            const int ucy0 = (is_next && clip_ula_written_) ? static_cast<int>(clip_ula_[2]) : 0;
            const int ucy1 = (is_next && clip_ula_written_) ? static_cast<int>(clip_ula_[3]) : 191;
            auto rgba_to_332 = [](uint32_t c) -> uint8_t {
                return static_cast<uint8_t>((((c & 0xFFu) >> 5) << 5) | ((((c >> 8) & 0xFFu) >> 5) << 2) | (((c >> 16) & 0xFFu) >> 6));
            };
            for (int y = 0; y < 192; ++y) {
                if (y < ucy0 || y > ucy1) continue;
                uint32_t pix_off = static_cast<uint32_t>(((y & 0xC0) << 5) | ((y & 0x07) << 8) | ((y & 0x38) << 2));
                uint32_t attr_off = static_cast<uint32_t>(6144 + (y >> 3) * 32);
                for (int col = 0; col < 32; ++col) {
                    uint8_t bmp = vram[pix_off + col];
                    uint8_t attr = vram[attr_off + col];
                    uint8_t bright = (attr & 0x40u) ? 8u : 0u;
                    uint8_t ink = (attr & 0x07u) | bright;
                    uint8_t paper = ((attr >> 3) & 0x07u) | bright;
                    if ((attr & 0x80u) && flash_inv) std::swap(ink, paper);
                    uint32_t c_ink = is_next ? next_pal_[ula_pal_bank][ink] : kZxPalette[ink];
                    uint32_t c_pap = is_next ? next_pal_[ula_pal_bank][128 + paper] : kZxPalette[paper];
                    for (int bit = 0; bit < 8; ++bit) {
                        int ux = col * 8 + bit;
                        if (ux < ucx0 || ux > ucx1) continue;
                        const bool is_ink = ((bmp >> (7 - bit)) & 1u) != 0;
                        uint32_t px_col = is_ink ? c_ink : c_pap;
                        if (is_next && (l2_on || tm_on) && rgba_to_332(px_col) == l2_transp) {
                            continue;
                        }
                        put_px_scaled(y + by, bx + ux, px_col);
                    }
                }
            }
        };

        auto draw_tilemap_only = [&]() {
            if (!tm_on) return;
            const uint8_t tm_ctrl = next_regs_[0x6B];
            const bool is_80 = (tm_ctrl & 0x40u) != 0;
            const bool no_attr = (tm_ctrl & 0x20u) != 0;
            const bool text_mode = (tm_ctrl & 0x08u) != 0;
            const bool tiles_512 = (tm_ctrl & 0x02u) != 0;
            const uint8_t tm_bank_idx = (next_regs_[0x6E] & 0x80u) ? 7u : 5u;
            const uint8_t td_bank_idx = (next_regs_[0x6F] & 0x80u) ? 7u : 5u;
            const uint8_t* tm_ram = ram_.data() + static_cast<size_t>(tm_bank_idx) * 16384u;
            const uint8_t* td_ram = ram_.data() + static_cast<size_t>(td_bank_idx) * 16384u;
            const size_t tm_base = (static_cast<size_t>(next_regs_[0x6E] & 0x3Fu) * 256u) & 0x3FFFu;
            const size_t td_base = (static_cast<size_t>(next_regs_[0x6F] & 0x3Fu) * 256u) & 0x3FFFu;
            const uint8_t def_attr = next_regs_[0x6C];
            const uint8_t transp_idx = next_regs_[0x4C] & 0x0Fu;
            const int tm_cols = is_80 ? 80 : 40;
            const int tm_w = is_80 ? 640 : 320;
            const int scroll_x = (static_cast<int>(next_regs_[0x2F] & 3u) << 8) | static_cast<int>(next_regs_[0x30]);
            const int scroll_y = static_cast<int>(next_regs_[0x31]);
            const int tcx0 = clip_tm_written_ ? (static_cast<int>(clip_tm_[0]) * (is_80 ? 4 : 2)) : 0;
            const int tcx1 = clip_tm_written_ ? (static_cast<int>(clip_tm_[1]) * (is_80 ? 4 : 2) + (is_80 ? 3 : 1)) : (tm_w - 1);
            const int tcy0 = clip_tm_written_ ? static_cast<int>(clip_tm_[2]) : 0;
            const int tcy1 = clip_tm_written_ ? static_cast<int>(clip_tm_[3]) : 255;

            for (int y = 0; y < 256; ++y) {
                if (y < tcy0 || y > tcy1) continue;
                int sy = (y + scroll_y) & 255;
                int ty = sy >> 3;
                int py_in = sy & 7;
                uint32_t* dst_row = out_rgba.data() + static_cast<size_t>(y) * static_cast<size_t>(out_w);
                for (int x = 0; x < tm_w; ++x) {
                    if (x < tcx0 || x > tcx1) continue;
                    int sx = (x + scroll_x) % tm_w;
                    int tx = sx >> 3;
                    int px_in = sx & 7;
                    size_t entry_stride = no_attr ? 1u : 2u;
                    size_t map_off = (tm_base + static_cast<size_t>(ty * tm_cols + tx) * entry_stride) & 0x3FFFu;
                    uint16_t tile = tm_ram[map_off];
                    uint8_t attr = no_attr ? def_attr : tm_ram[(map_off + 1u) & 0x3FFFu];
                    if (tiles_512) {
                        tile |= static_cast<uint16_t>((attr & 1u) << 8);
                    }
                    if (text_mode) {
                        uint8_t pal_off = static_cast<uint8_t>((attr & 0xFEu) << 1);
                        uint8_t glyph = td_ram[(td_base + static_cast<size_t>(tile) * 8u + static_cast<size_t>(py_in)) & 0x3FFFu];
                        if (((glyph >> (7 - px_in)) & 1u) != 0) {
                            uint32_t c = next_pal_[tm_pal_bank][pal_off & 0xFFu];
                            if (is_80) dst_row[x] = c;
                            else put_px_scaled(y, x, c);
                        }
                    } else {
                        bool xmir = (attr & 0x08u) != 0;
                        bool ymir = (attr & 0x04u) != 0;
                        bool rot  = (attr & 0x02u) != 0;
                        int tx_p = xmir ? (7 - px_in) : px_in;
                        int ty_p = ymir ? (7 - py_in) : py_in;
                        int u = rot ? ty_p : tx_p;
                        int v = rot ? (7 - tx_p) : ty_p;
                        uint8_t b = td_ram[(td_base + static_cast<size_t>(tile) * 32u + static_cast<size_t>(v) * 4u + static_cast<size_t>(u >> 1)) & 0x3FFFu];
                        uint8_t idx4 = (u & 1) ? (b & 0x0Fu) : ((b >> 4) & 0x0Fu);
                        if (idx4 == transp_idx) continue;
                        uint8_t pal_off = attr & 0xF0u;
                        uint32_t c = next_pal_[tm_pal_bank][pal_off | idx4];
                        if (is_80) dst_row[x] = c;
                        else put_px_scaled(y, x, c);
                    }
                }
            }
        };

        auto draw_ula = [&]() {
            const bool tm_over_ula = (next_regs_[0x6B] & 0x01u) != 0;
            if (tm_over_ula) {
                draw_ula_only();
                draw_tilemap_only();
            } else {
                draw_tilemap_only();
                draw_ula_only();
            }
        };

        auto draw_l2 = [&]() {
            if (!l2_on) return;
            uint8_t l2_mode = (next_regs_[0x70] >> 4) & 3u;
            uint8_t l2_pal_off = static_cast<uint8_t>((next_regs_[0x70] & 0x0Fu) << 4);
            const uint8_t* l2 = ram_.data() + (static_cast<size_t>(layer2_bank_) * 16384u) % kRamSize;
            int sx = static_cast<int>(next_regs_[0x16]) | ((next_regs_[0x71] & 1u) << 8);
            int sy = static_cast<int>(next_regs_[0x17]);
            if (l2_mode == 2u) { // 640x256 4bpp (both nibbles rendered)
                const int cx0 = clip_l2_written_ ? static_cast<int>(clip_l2_[0]) * 4 : 0;
                const int cx1 = clip_l2_written_ ? (static_cast<int>(clip_l2_[1]) * 4 + 3) : 639;
                const int cy0 = clip_l2_written_ ? static_cast<int>(clip_l2_[2]) : 0;
                const int cy1 = clip_l2_written_ ? static_cast<int>(clip_l2_[3]) : 255;
                for (int y = 0; y < 256; ++y) {
                    if (y < cy0 || y > cy1) continue;
                    int sr_y = (y + sy) & 255;
                    uint32_t* dst = out_rgba.data() + static_cast<size_t>(y) * static_cast<size_t>(out_w);
                    for (int x = 0; x < 640; ++x) {
                        if (x < cx0 || x > cx1) continue;
                        int src_x = (x + sx * 2) % 640;
                        uint8_t packed = l2[(static_cast<size_t>(src_x >> 1) * 256u + static_cast<size_t>(sr_y)) % (80u * 1024u)];
                        uint8_t c = (src_x & 1) ? (packed & 0x0Fu) : ((packed >> 4) & 0x0Fu);
                        if (c != (l2_transp & 0x0Fu)) {
                            dst[x] = next_pal_[l2_pal_bank][(c + l2_pal_off) & 0xFFu];
                        }
                    }
                }
                return;
            }
            if (l2_mode == 1u) { // 320x256 8bpp
                const int cx0 = clip_l2_written_ ? static_cast<int>(clip_l2_[0]) * 2 : 0;
                const int cx1 = clip_l2_written_ ? (static_cast<int>(clip_l2_[1]) * 2 + 1) : 319;
                const int cy0 = clip_l2_written_ ? static_cast<int>(clip_l2_[2]) : 0;
                const int cy1 = clip_l2_written_ ? static_cast<int>(clip_l2_[3]) : 255;
                for (int y = 0; y < 256; ++y) {
                    if (y < cy0 || y > cy1) continue;
                    int sr_y = (y + sy) & 255;
                    for (int x = 0; x < 320; ++x) {
                        if (x < cx0 || x > cx1) continue;
                        int src_x = (x + sx) % 320;
                        uint8_t c = l2[(static_cast<size_t>(src_x) * 256u + static_cast<size_t>(sr_y)) % (80u * 1024u)];
                        if (c != l2_transp) {
                            put_px_scaled(y, x, next_pal_[l2_pal_bank][(c + l2_pal_off) & 0xFFu]);
                        }
                    }
                }
                return;
            }
            // 256x192 8bpp
            const int cx0 = clip_l2_written_ ? static_cast<int>(clip_l2_[0]) : 0;
            const int cx1 = clip_l2_written_ ? static_cast<int>(clip_l2_[1]) : 255;
            const int cy0 = clip_l2_written_ ? static_cast<int>(clip_l2_[2]) : 0;
            const int cy1 = clip_l2_written_ ? static_cast<int>(clip_l2_[3]) : 191;
            for (int y = 0; y < 192; ++y) {
                if (y < cy0 || y > cy1) continue;
                int src_y = (y + sy) % 192;
                for (int x = 0; x < 256; ++x) {
                    if (x < cx0 || x > cx1) continue;
                    int src_x = (x + sx) & 255;
                    uint8_t c = l2[src_y * 256 + src_x];
                    if (c != l2_transp) {
                        put_px_scaled(y + by, bx + x, next_pal_[l2_pal_bank][(c + l2_pal_off) & 0xFFu]);
                    }
                }
            }
        };

        auto draw_sprites = [&]() {
            if (!spr_on) return;
            const uint8_t spr_tr = next_regs_[0x4B];
            const bool over_border = (next_regs_[0x15] & 0x02u) != 0;
            const bool clip_over_border = (next_regs_[0x15] & 0x20u) != 0;
            const bool rev_prio = (next_regs_[0x15] & 0x40u) != 0; // 0: sprite 0 on top; 1: sprite 127 on top

            // Sprite clip window in 320x256 Next coordinate space (ULA active region is [32..287, 32..223])
            int clip_x0 = over_border ? 0 : 32;
            int clip_x1 = over_border ? 319 : 287;
            int clip_y0 = over_border ? 0 : 32;
            int clip_y1 = over_border ? 255 : 223;
            if (!over_border) {
                if (clip_spr_written_) {
                    clip_x0 = std::max(32, 32 + static_cast<int>(clip_spr_[0]));
                    clip_x1 = std::min(287, 32 + static_cast<int>(clip_spr_[1]));
                    clip_y0 = std::max(32, 32 + static_cast<int>(clip_spr_[2]));
                    clip_y1 = std::min(223, 32 + static_cast<int>(clip_spr_[3]));
                }
            } else if (clip_over_border) {
                clip_x0 = std::clamp(static_cast<int>(clip_spr_[0]) * 2, 0, 319);
                clip_x1 = std::clamp(static_cast<int>(clip_spr_[1]) * 2 + 1, 0, 319);
                clip_y0 = std::clamp(static_cast<int>(clip_spr_[2]), 0, 255);
                clip_y1 = std::clamp(static_cast<int>(clip_spr_[3]), 0, 255);
            }

            struct ResolvedSprite {
                bool vis = false;
                int x = 0; // 9-bit modular 0..511
                int y = 0; // 9-bit modular 0..511
                bool xmir = false, ymir = false, rot = false, h4 = false;
                uint8_t pal_off = 0, pat = 0, n6 = 0;
                int xscale = 1, yscale = 1;
            };
            ResolvedSprite resolved[128]{};

            // Pass 1: resolve anchors and relative children strictly in ascending index order 0..127
            int anchor_x = 0, anchor_y = 0;
            bool anchor_vis = false, anchor_unified = false, anchor_h4 = false;
            bool anchor_xmir = false, anchor_ymir = false, anchor_rot = false;
            uint8_t anchor_pal_off = 0, anchor_pat = 0, anchor_n6 = 0;
            int anchor_xscale = 1, anchor_yscale = 1;

            for (int s = 0; s < 128; ++s) {
                const uint8_t* a = &sprite_attr_[s * 5];
                const uint8_t a2 = a[2];
                const uint8_t a3 = a[3];
                const bool has_ext = (a3 & 0x40u) != 0;
                const uint8_t a4 = has_ext ? a[4] : 0u;
                const bool is_rel = has_ext && ((a4 & 0xC0u) == 0x40u);

                ResolvedSprite rs{};
                rs.vis = (a3 & 0x80u) != 0;
                rs.xmir = (a2 & 0x08u) != 0;
                rs.ymir = (a2 & 0x04u) != 0;
                rs.rot = (a2 & 0x02u) != 0;
                rs.pal_off = (a2 & 0xF0u);
                rs.pat = a3 & 0x3Fu;
                rs.xscale = 1 << ((a4 >> 3) & 3u);
                rs.yscale = 1 << ((a4 >> 1) & 3u);

                if (!is_rel) {
                    rs.x = (static_cast<int>(a[0]) | ((a2 & 1u) << 8)) & 511;
                    rs.y = (static_cast<int>(a[1]) | ((a4 & 1u) << 8)) & 511;
                    rs.h4 = has_ext && ((a4 & 0x80u) != 0);
                    rs.n6 = (has_ext && rs.h4) ? ((a4 >> 6) & 1u) : 0u;
                    anchor_x = rs.x;
                    anchor_y = rs.y;
                    anchor_vis = rs.vis;
                    anchor_unified = has_ext && ((a4 & 0x20u) != 0);
                    anchor_h4 = rs.h4;
                    anchor_xmir = rs.xmir;
                    anchor_ymir = rs.ymir;
                    anchor_rot = rs.rot;
                    anchor_pal_off = rs.pal_off;
                    anchor_pat = rs.pat;
                    anchor_n6 = rs.n6;
                    anchor_xscale = rs.xscale;
                    anchor_yscale = rs.yscale;
                } else {
                    if (!anchor_vis || !rs.vis) {
                        rs.vis = false;
                        resolved[s] = rs;
                        continue;
                    }
                    int dx_rel = static_cast<int>(static_cast<int8_t>(a[0]));
                    int dy_rel = static_cast<int>(static_cast<int8_t>(a[1]));
                    rs.h4 = anchor_h4;
                    if (a2 & 0x01u) rs.pal_off = static_cast<uint8_t>((anchor_pal_off + rs.pal_off) & 0xF0u);
                    if (rs.h4) {
                        uint8_t rel_n6 = (a4 >> 5) & 1u;
                        if (a4 & 0x01u) {
                            uint16_t psum = static_cast<uint16_t>(anchor_pat) * 2u + anchor_n6 +
                                            static_cast<uint16_t>(rs.pat) * 2u + rel_n6;
                            rs.pat = static_cast<uint8_t>((psum >> 1) & 0x3Fu);
                            rs.n6 = static_cast<uint8_t>(psum & 1u);
                        } else {
                            rs.n6 = rel_n6;
                        }
                    } else {
                        if (a4 & 0x01u) {
                            rs.pat = static_cast<uint8_t>((anchor_pat + rs.pat) & 0x3Fu);
                        }
                        rs.n6 = 0;
                    }
                    if (anchor_unified) {
                        rs.xscale = anchor_xscale;
                        rs.yscale = anchor_yscale;
                        int tx_r = dx_rel, ty_r = dy_rel;
                        if (anchor_rot) { int tmp = tx_r; tx_r = -ty_r; ty_r = tmp; }
                        if (anchor_xmir) tx_r = -tx_r;
                        if (anchor_ymir) ty_r = -ty_r;
                        rs.x = (anchor_x + tx_r * rs.xscale) & 511;
                        rs.y = (anchor_y + ty_r * rs.yscale) & 511;
                        rs.xmir = rs.xmir ^ anchor_xmir;
                        rs.ymir = rs.ymir ^ anchor_ymir;
                        rs.rot = rs.rot ^ anchor_rot;
                    } else {
                        rs.x = (anchor_x + dx_rel) & 511;
                        rs.y = (anchor_y + dy_rel) & 511;
                    }
                }
                resolved[s] = rs;
            }

            // Pass 2: render back-to-front per NextReg 0x15 bit 6, tracking collision & max-sprites-per-line
            spr_occ_buf_.assign(320u * 256u, 0u);
            uint8_t line_spr_cnt[256]{};
            for (int step = 0; step < 128; ++step) {
                int s = rev_prio ? step : (127 - step);
                const ResolvedSprite& rs = resolved[s];
                if (!rs.vis) continue;

                const int sw = 16 * rs.xscale;
                const int sh = 16 * rs.yscale;
                for (int py = 0; py < sh; ++py) {
                    const int sy_next = (rs.y + py) & 511;
                    if (sy_next < clip_y0 || sy_next > clip_y1) continue;
                    if (py % rs.yscale == 0 && ++line_spr_cnt[sy_next] > 100u) {
                        sprite_status_ |= 0x02u;
                    }
                    const int dy = sy_next - 32 + by;
                    if (dy < 0 || dy >= out_h) continue;
                    int ty = py / rs.yscale;
                    if (rs.ymir) ty = 15 - ty;
                    for (int px = 0; px < sw; ++px) {
                        const int sx_next = (rs.x + px) & 511;
                        if (sx_next < clip_x0 || sx_next > clip_x1) continue;
                        const int dx_base = sx_next - 32 + bx;
                        if (dx_base < 0 || dx_base >= base_w) continue;
                        int tx = px / rs.xscale;
                        if (rs.xmir) tx = 15 - tx;
                        // Next hardware 90-degree CW rotation after mirror: u = ty, v = 15 - tx
                        const int u = rs.rot ? ty : tx;
                        const int v = rs.rot ? (15 - tx) : ty;
                        uint32_t out_col = 0;
                        if (rs.h4) {
                            size_t p_off = (static_cast<size_t>(rs.pat) * 256u + rs.n6 * 128u +
                                            static_cast<size_t>(v) * 8u + static_cast<size_t>(u >> 1)) & 0x3FFFu;
                            uint8_t byte = sprite_mem_[p_off];
                            uint8_t col = (u & 1) ? (byte & 0x0Fu) : (byte >> 4);
                            if (col == (spr_tr & 0x0Fu)) continue;
                            out_col = next_pal_[spr_pal_bank][(rs.pal_off + col) & 0xFFu];
                        } else {
                            size_t p_off = (static_cast<size_t>(rs.pat) * 256u +
                                            static_cast<size_t>(v) * 16u + static_cast<size_t>(u)) & 0x3FFFu;
                            uint8_t col = sprite_mem_[p_off];
                            if (col == spr_tr) continue;
                            out_col = next_pal_[spr_pal_bank][(rs.pal_off + col) & 0xFFu];
                        }
                        uint8_t& occ = spr_occ_buf_[static_cast<size_t>(sy_next) * 320u + static_cast<size_t>(sx_next)];
                        if (occ) sprite_status_ |= 0x01u;
                        occ = 1u;
                        put_px_scaled(dy, dx_base, out_col);
                    }
                }
            }
        };

        // Composite back-to-front per NextReg 0x15 bits 4..2 (SLU/LSU/SUL/LUS/USL/ULS top->bottom)
        switch (prio) {
            case 0: draw_ula(); draw_l2(); draw_sprites(); break; // SLU
            case 1: draw_ula(); draw_sprites(); draw_l2(); break; // LSU
            case 2: draw_l2(); draw_ula(); draw_sprites(); break; // SUL
            case 3: draw_sprites(); draw_ula(); draw_l2(); break; // LUS
            case 4: draw_l2(); draw_sprites(); draw_ula(); break; // USL
            default: draw_sprites(); draw_l2(); draw_ula(); break; // ULS
        }
        (void)ula_pal_bank;
    }

    int system_ = STORM_SYS_ZX_SPECTRUM_NEXT;
    int submodel_ = STORM_MODEL_AUTO;
    StormSpectrumConfig cfg_{};

    compiler::Z80CpuState cpu_{};
    compiler::StormZ80Compiler compiler_{};
    std::vector<uint8_t> ram_;
    std::vector<uint8_t> rom_;
    std::vector<uint8_t> sgen_font_;
    std::vector<uint8_t> disk_image_;
    bool has_disk_ = false;

    uint8_t next_regs_[256]{};
    uint8_t next_mmu_[8]{};
    uint8_t atm_mmu_[8]{};
    uint32_t next_palette_[256]{};
    uint32_t next_pal_[8][256]{};
    uint16_t next_pal_raw_[8][256]{};
    uint32_t atm_palette_[16]{};
    uint8_t sprite_mem_[16384]{};
    uint8_t sprite_attr_[128 * 5]{};
    uint8_t copper_ram_[2048]{};
    std::vector<uint8_t> spr_occ_buf_;

    uint8_t port_7ffd_ = 0;
    uint8_t port_1ffd_ = 0;
    uint8_t port_fdfd_ = 0;
    uint8_t port_77_ = 0;
    uint8_t border_ = 7;
    uint8_t beeper_bit_ = 0;
    uint8_t covox_val_ = 128;
    uint8_t layer2_port_ = 0;
    uint8_t layer2_bank_ = 8;
    uint8_t layer2_shadow_bank_ = 11;
    uint8_t layer2_bank_offset_ = 0;
    uint8_t next_reg_sel_ = 0;
    uint8_t next_speed_ = 2;
    uint8_t ulaplus_ctrl_ = 0;
    uint8_t ulaplus_reg_ = 0;
    uint8_t pal_sel_ = 0;
    uint8_t pal_idx_ = 0;
    bool pal_byte_phase_ = false;
    uint8_t pal_first_byte_ = 0;
    uint8_t sprite_slot_ = 0;
    uint8_t sprite_attr_byte_ = 0;
    uint16_t sprite_pat_ptr_ = 0;
    uint8_t sprite_status_ = 0;
    uint16_t raster_line_ = 0;
    uint8_t clip_l2_[4]{};
    uint8_t clip_spr_[4]{};
    uint8_t clip_ula_[4]{};
    uint8_t clip_tm_[4]{};
    bool clip_l2_written_ = false;
    bool clip_spr_written_ = false;
    bool clip_ula_written_ = false;
    bool clip_tm_written_ = false;
    uint8_t clip_idx_l2_ = 0;
    uint8_t clip_idx_spr_ = 0;
    uint8_t clip_idx_ula_ = 0;
    uint8_t clip_idx_tm_ = 0;
    uint16_t copper_write_addr_ = 0;
    uint16_t copper_pc_ = 0;
    uint8_t copper_ctrl_ = 0;
    uint8_t copper_16_latch_ = 0;

    struct ZxnDmaState {
        uint8_t wr0 = 0, wr1 = 0, wr2 = 0, wr4 = 0, wr5 = 0;
        std::deque<uint8_t> queue;
        bool a_to_b = true;
        uint16_t port_a_addr = 0;
        uint16_t port_b_addr = 0;
        uint16_t cur_a = 0;
        uint16_t cur_b = 0;
        uint16_t block_len = 0;
        uint8_t prescaler = 0;
    } dma_state_{};

    AyChip ay_[3]{};
    uint8_t active_ay_ = 0;

    uint8_t vkey_down_[STORM_VKEY_COUNT]{};
    uint8_t key_rows_[8]{};
    uint8_t joy_kempston_ = 0;
    uint32_t joy_mask_ = 0;
    uint32_t joy2_mask_ = 0;
    int joy_type_ = STORM_JOY_TYPE_KEMPSTON;

    struct NextBootKey {
        uint64_t frame = 0;
        int vkey = STORM_VKEY_NONE;
        bool down = false;
        bool only_if_unstarted = false;
    };

    std::vector<TapBlock> tap_blocks_;
    int tap_cursor_ = 0;
    bool tape_playing_ = false;
    uint8_t tape_ear_phase_ = 0;
    uint64_t frame_counter_ = 0;
    InputPortSchemeDetector ctrl_detector_;
    std::deque<NextBootKey> boot_macro_;
    bool boot_tape_pending_ = false;
};

} // namespace

std::unique_ptr<ISpectrumEngine> create_next_atm_engine() {
    return std::make_unique<NextAtmEngine>();
}

} // namespace storm
