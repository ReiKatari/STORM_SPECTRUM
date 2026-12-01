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
};

std::unique_ptr<ISpectrumEngine> create_fuse_engine();
std::unique_ptr<ISpectrumEngine> create_eo_engine();
std::unique_ptr<ISpectrumEngine> create_simcoupe_engine();
std::unique_ptr<ISpectrumEngine> create_sqlux_engine();
std::unique_ptr<ISpectrumEngine> create_next_atm_engine();

} // namespace storm

#endif /* STORM_ENGINE_INTERFACE_HPP */
