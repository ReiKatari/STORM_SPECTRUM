#ifndef STORM_EMBEDDED_ROMS_H
#define STORM_EMBEDDED_ROMS_H

#include <stddef.h>
#include <stdint.h>

#ifdef __cplusplus
extern "C" {
#endif

const uint8_t* storm_find_embedded_rom(const char* name, size_t* out_size);
void storm_set_bios_dir(const char* dir);
const char* storm_get_bios_dir(void);
int storm_load_rom_with_override(const char* name, uint8_t* dst, size_t max_size, size_t* out_size);

#ifdef __cplusplus
}
#endif

#endif
