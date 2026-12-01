#pragma once
#include "SAMIO.h"

class MidiDevice : public IoDevice {
public:
    MidiDevice() = default;
    ~MidiDevice() override = default;
    uint8_t In(uint16_t) override { return 0xFF; }
    void Out(uint16_t, uint8_t) override {}
    bool SetDevice(const std::string&) { return false; }
};

extern std::unique_ptr<MidiDevice> pMidi;
