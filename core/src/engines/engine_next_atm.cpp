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
    uint32_t b = (c & 3u) * 255u / 3u;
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
    uint32_t tone_cnt[3]{};
    uint8_t tone_out[3]{};
    uint32_t noise_cnt = 0;
    uint32_t noise_lfsr = 1;
    uint32_t env_cnt = 0;
    uint8_t env_step = 0;
    uint8_t env_hold = 0;
    uint8_t env_dir = 0;

    void reset() {
        std::memset(regs, 0, sizeof(regs));
        sel = 0;
        std::memset(tone_cnt, 0, sizeof(tone_cnt));
        std::memset(tone_out, 0, sizeof(tone_out));
        noise_cnt = 0;
        noise_lfsr = 1;
        env_cnt = 0;
        env_step = 0;
        env_hold = 0;
        env_dir = 0;
    }

    void write_reg(uint8_t val) {
        if (sel < 16) {
            regs[sel] = val;
            if (sel == 13) {
                env_step = 0;
                env_hold = 0;
                env_dir = (val & 0x04u) ? 1u : 0u;
            }
        }
    }

    void step_sample(int stereo_mode, float& out_l, float& out_r) {
        static constexpr float kVolTable[16] = {
            0.0f, 0.0137f, 0.0205f, 0.0291f, 0.0423f, 0.0618f, 0.0847f, 0.1369f,
            0.1691f, 0.2647f, 0.3527f, 0.4499f, 0.5704f, 0.6873f, 0.8482f, 1.0f
        };
        // Step ~3.67 AY clock ticks per 48kHz sample (1.7734MHz / 16 / 48000)
        for (int ch = 0; ch < 3; ++ch) {
            uint32_t per = static_cast<uint32_t>(regs[ch * 2] | ((regs[ch * 2 + 1] & 0x0Fu) << 8));
            if (per == 0) per = 1;
            tone_cnt[ch] += 2;
            if (tone_cnt[ch] >= per) {
                tone_cnt[ch] -= per;
                tone_out[ch] ^= 1u;
            }
        }
        uint32_t nper = regs[6] & 0x1Fu;
        if (nper == 0) nper = 1;
        noise_cnt += 2;
        if (noise_cnt >= nper) {
            noise_cnt -= nper;
            uint32_t bit = ((noise_lfsr ^ (noise_lfsr >> 3)) & 1u);
            noise_lfsr = (noise_lfsr >> 1) | (bit << 16);
        }
        uint8_t nbit = static_cast<uint8_t>(noise_lfsr & 1u);

        float ch_val[3]{};
        for (int ch = 0; ch < 3; ++ch) {
            uint8_t t_dis = (regs[7] >> ch) & 1u;
            uint8_t n_dis = (regs[7] >> (ch + 3)) & 1u;
            uint8_t gate = (t_dis | tone_out[ch]) & (n_dis | nbit);
            uint8_t vol = regs[8 + ch] & 0x0Fu;
            if (regs[8 + ch] & 0x10u) vol = 12;
            ch_val[ch] = gate ? kVolTable[vol] : 0.0f;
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
            for (int i = 0; i < 256; ++i) next_palette_[i] = rgb332_to_rgba(static_cast<uint8_t>(i));
            for (int i = 0; i < 16; ++i) atm_palette_[i] = kZxPalette[i];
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
        next_reg_sel_ = 0;
        next_speed_ = (system_ == STORM_SYS_ZX_SPECTRUM_NEXT) ? 2 : 0; // 14MHz default on Next
        ulaplus_ctrl_ = 0;
        ulaplus_reg_ = 0;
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
        if (ext == "sna") return load_sna(data, size);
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
        if (port != 0) return;
        joy_type_ = joy_type;
        uint8_t k = 0;
        if (mask & STORM_JOY_RIGHT) k |= 0x01;
        if (mask & STORM_JOY_LEFT)  k |= 0x02;
        if (mask & STORM_JOY_DOWN)  k |= 0x04;
        if (mask & STORM_JOY_UP)    k |= 0x08;
        if (mask & STORM_JOY_FIRE1) k |= 0x10;
        if (mask & STORM_JOY_FIRE2) k |= 0x20;
        joy_kempston_ = k;
        joy_mask_ = mask;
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
            mult = (next_speed_ == 3) ? 8 : (next_speed_ == 2) ? 4 : (next_speed_ == 1) ? 2 : 1;
        }
        const uint32_t frame_t = 69888u * mult;
        const int audio_samples = 960; // 48000 / 50
        out_audio_sample_rate = 48000;
        out_audio_interleaved.resize(static_cast<size_t>(audio_samples) * 2u);

        step_auto_boot();

        uint32_t executed = 0;

        for (int s = 0; s < audio_samples; ++s) {
            uint32_t target_t = static_cast<uint32_t>(
                (static_cast<uint64_t>(s + 1) * frame_t) / static_cast<uint64_t>(audio_samples));
            if (executed < target_t) {
                executed += compiler_.run_cycles(cpu_, target_t - executed);
            }

            // Fast-load tape ROM trap inside LD-BYTES / LD-EDGE (0x0556..0x0604)
            if (cfg_.tape_fast_load && tape_playing_ && cpu_.PageIsRom[0] &&
                cpu_.PC >= 0x0556 && cpu_.PC <= 0x0604) {
                if (handle_tape_trap()) {
                    continue;
                }
            }

            float l = beeper_bit_ ? 0.35f : -0.10f;
            float r = l;
            if (cfg_.covox_enabled) {
                float cv = (static_cast<float>(covox_val_) - 128.0f) * (0.4f / 128.0f);
                l += cv; r += cv;
            }
            if (cfg_.ay_enabled) {
                int n_ay = (system_ == STORM_SYS_ZX_SPECTRUM_NEXT && cfg_.turbosound_enabled) ? 3 : (cfg_.turbosound_enabled ? 2 : 1);
                for (int c = 0; c < n_ay; ++c) {
                    float al = 0.0f, ar = 0.0f;
                    ay_[c].step_sample(cfg_.ay_stereo_mode, al, ar);
                    l += al * (cfg_.ay_volume > 0 ? cfg_.ay_volume : 1.0f) * 0.45f;
                    r += ar * (cfg_.ay_volume > 0 ? cfg_.ay_volume : 1.0f) * 0.45f;
                }
            }
            out_audio_interleaved[static_cast<size_t>(s) * 2u] = static_cast<int16_t>(std::clamp(l * 24000.0f, -32767.0f, 32767.0f));
            out_audio_interleaved[static_cast<size_t>(s) * 2u + 1u] = static_cast<int16_t>(std::clamp(r * 24000.0f, -32767.0f, 32767.0f));
        }

        if (executed < frame_t) {
            compiler_.run_cycles(cpu_, frame_t - executed);
        }
        compiler_.trigger_irq(cpu_, 0xFFu);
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
            for (int slot = 0; slot < 8; ++slot) {
                uint8_t page = next_mmu_[slot];
                const uint8_t* ptr = nullptr;
                uint8_t is_rom = 0;
                uint32_t bank_id = page;
                if (page == 0xFF) {
                    uint8_t rom_sel = ((port_1ffd_ >> 1) & 2u) | ((port_7ffd_ >> 4) & 1u);
                    uint32_t rom_off = static_cast<uint32_t>(rom_sel & 3u) * 16384u + static_cast<uint32_t>(slot & 1u) * 8192u;
                    ptr = rom_.data() + (rom_off % kRomSize);
                    is_rom = 1;
                    bank_id = 0x1000u + (rom_off >> 12);
                } else {
                    size_t off = (static_cast<size_t>(page) * 8192u) % kRamSize;
                    ptr = ram_.data() + off;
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
        return static_cast<NextAtmEngine*>(ctx)->next_regs_[reg];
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
        if (lo == 0x1Fu || lo == 0xDFu) return joy_kempston_;
        if (port == 0xFFFDu) return ay_[active_ay_].regs[ay_[active_ay_].sel & 0x0Fu];
        if (port == 0x253Bu) return next_regs_[next_reg_sel_];
        if (port == 0x123Bu) return layer2_port_;
        return 0xFFu;
    }

    void port_out(uint16_t port, uint8_t val) {
        uint8_t lo = static_cast<uint8_t>(port & 0xFFu);
        if ((lo & 1u) == 0u) {
            border_ = val & 7u;
            beeper_bit_ = (val >> 4) & 1u;
            return;
        }
        if (port == 0x7FFDu || ((port & 0x8002u) == 0u)) {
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
        if (port == 0x243Bu) { next_reg_sel_ = val; return; }
        if (port == 0x253Bu) { write_nextreg(next_reg_sel_, val); return; }
        if (port == 0x123Bu) { layer2_port_ = val; return; }
        if (port == 0xBF3Bu) { ulaplus_ctrl_ = val; return; }
        if (port == 0xFF3Bu) { ulaplus_reg_ = val; return; }
        if ((lo == 0x77u) && system_ == STORM_SYS_ATM_TURBO) { port_77_ = val; return; }
    }

    void write_nextreg(uint8_t reg, uint8_t val) {
        next_regs_[reg] = val;
        if (reg == 0x07u) {
            next_speed_ = val & 3u;
        } else if (reg == 0x12u) {
            layer2_bank_ = val;
        } else if (reg >= 0x50u && reg <= 0x57u) {
            next_mmu_[reg - 0x50u] = val;
            update_memory_map();
        }
    }

    bool load_nex(const uint8_t* data, size_t size) {
        if (size < 512 || std::memcmp(data, "Next", 4) != 0) return false;
        uint8_t num_banks = data[9];
        uint8_t loading_scr = data[10];
        border_ = data[11] & 7u;
        cpu_.SP = static_cast<uint16_t>(data[12] | (data[13] << 8));
        cpu_.PC = static_cast<uint16_t>(data[14] | (data[15] << 8));

        static constexpr uint8_t kBankOrder[8] = {5, 2, 0, 1, 3, 4, 6, 7};
        size_t pos = 512;
        if (loading_scr & 0x01u) { // Layer 2 loading screen (49152 bytes)
            size_t l2_off = static_cast<size_t>(layer2_bank_) * 16384u;
            size_t cpy = std::min<size_t>(49152u, size > pos ? size - pos : 0);
            if (l2_off + cpy <= ram_.size()) std::memcpy(ram_.data() + l2_off, data + pos, cpy);
            pos += 49152u;
        }
        if (loading_scr & 0x02u) { pos += 6912u; } // ULA loading screen
        if (loading_scr & 0x04u) { pos += 12288u; } // LoRes
        if (loading_scr & 0x08u) { pos += 16384u; } // HiRes
        if (loading_scr & 0x10u) { pos += 16384u; } // HiCol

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
        layer2_port_ = (loading_scr & 0x01u) ? 0x02u : 0x00u;
        update_memory_map();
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
            } else if (id == 0x14 && pos + 10 <= size) {
                uint32_t blen = static_cast<uint32_t>(data[pos + 7] | (data[pos + 8] << 8) | (data[pos + 9] << 16));
                pos += 10 + blen;
            } else if (id == 0x20 && pos + 2 <= size) { pos += 2; }
            else if (id == 0x30 && pos < size) { uint8_t l = data[pos++]; pos += 1 + l; }
            else if (id == 0x32 && pos + 2 <= size) { uint16_t l = static_cast<uint16_t>(data[pos] | (data[pos + 1] << 8)); pos += 2 + l; }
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
        if (vkey_down_[STORM_VKEY_LEFT])  { set_bit(0, 0); set_bit(3, 4); }
        if (vkey_down_[STORM_VKEY_DOWN])  { set_bit(0, 0); set_bit(4, 4); }
        if (vkey_down_[STORM_VKEY_UP])    { set_bit(0, 0); set_bit(4, 3); }
        if (vkey_down_[STORM_VKEY_RIGHT]) { set_bit(0, 0); set_bit(4, 2); }
    }

    void render_video(std::vector<uint32_t>& out_rgba, int& out_w, int& out_h) {
        // ATM Turbo EGA 320x200 or Text 640x200 modes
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

        // Standard Spectrum / Next ULA (+ optional Layer 2 overlay) with border
        const int bx = (cfg_.border_mode == 0) ? 0 : (cfg_.border_mode == 2 ? 48 : 32);
        const int by = (cfg_.border_mode == 0) ? 0 : (cfg_.border_mode == 2 ? 48 : 24);
        out_w = 256 + bx * 2;
        out_h = 192 + by * 2;
        out_rgba.assign(static_cast<size_t>(out_w) * static_cast<size_t>(out_h), kZxPalette[border_ & 7u]);

        const uint8_t screen_bank = (port_7ffd_ & 0x08u) ? 7u : 5u;
        const uint8_t* vram = ram_.data() + static_cast<size_t>(screen_bank) * 16384u;
        bool flash_inv = ((frame_counter_ / 16u) & 1u) != 0;

        for (int y = 0; y < 192; ++y) {
            uint32_t pix_off = static_cast<uint32_t>(((y & 0xC0) << 5) | ((y & 0x07) << 8) | ((y & 0x38) << 2));
            uint32_t attr_off = static_cast<uint32_t>(6144 + (y >> 3) * 32);
            uint32_t* dst = out_rgba.data() + static_cast<size_t>(y + by) * static_cast<size_t>(out_w) + bx;
            for (int col = 0; col < 32; ++col) {
                uint8_t bmp = vram[pix_off + col];
                uint8_t attr = vram[attr_off + col];
                uint8_t bright = (attr & 0x40u) ? 8u : 0u;
                uint8_t ink = (attr & 0x07u) | bright;
                uint8_t paper = ((attr >> 3) & 0x07u) | bright;
                if ((attr & 0x80u) && flash_inv) std::swap(ink, paper);
                for (int bit = 0; bit < 8; ++bit) {
                    dst[col * 8 + bit] = kZxPalette[((bmp >> (7 - bit)) & 1u) ? ink : paper];
                }
            }
        }

        // Next Layer 2 256x192 256-color overlay when enabled
        if (system_ == STORM_SYS_ZX_SPECTRUM_NEXT && (layer2_port_ & 0x02u)) {
            const uint8_t* l2 = ram_.data() + (static_cast<size_t>(layer2_bank_) * 16384u) % kRamSize;
            uint8_t transp = next_regs_[0x14u];
            for (int y = 0; y < 192; ++y) {
                uint32_t* dst = out_rgba.data() + static_cast<size_t>(y + by) * static_cast<size_t>(out_w) + bx;
                for (int x = 0; x < 256; ++x) {
                    uint8_t c = l2[y * 256 + x];
                    if (c != transp) dst[x] = next_palette_[c];
                }
            }
        }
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
    uint32_t atm_palette_[16]{};
    uint8_t sprite_mem_[16384]{};
    uint8_t sprite_attr_[128 * 5]{};

    uint8_t port_7ffd_ = 0;
    uint8_t port_1ffd_ = 0;
    uint8_t port_fdfd_ = 0;
    uint8_t port_77_ = 0;
    uint8_t border_ = 7;
    uint8_t beeper_bit_ = 0;
    uint8_t covox_val_ = 128;
    uint8_t layer2_port_ = 0;
    uint8_t layer2_bank_ = 8;
    uint8_t next_reg_sel_ = 0;
    uint8_t next_speed_ = 2;
    uint8_t ulaplus_ctrl_ = 0;
    uint8_t ulaplus_reg_ = 0;

    AyChip ay_[3]{};
    uint8_t active_ay_ = 0;

    uint8_t vkey_down_[STORM_VKEY_COUNT]{};
    uint8_t key_rows_[8]{};
    uint8_t joy_kempston_ = 0;
    uint32_t joy_mask_ = 0;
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
