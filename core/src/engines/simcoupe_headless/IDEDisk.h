#pragma once
#include "HardDisk.h"

class DeviceHardDisk : public HardDisk {
public:
    explicit DeviceHardDisk(const std::string& disk_path) : HardDisk(disk_path) {}
    bool IsOpen() const { return false; }
    bool Open(bool /*read_only*/ = false) override { return false; }
    void Close() {}
    bool ReadSector(unsigned int, uint8_t*) override { return false; }
    bool WriteSector(unsigned int, uint8_t*) override { return false; }
};
