#ifndef STORM_SQLUX_SDL_TIMER_H
#define STORM_SQLUX_SDL_TIMER_H

#include <stdint.h>

#ifdef __cplusplus
extern "C" {
#endif

uint32_t storm_sqlux_get_ticks(void);
uint64_t storm_sqlux_perf_counter(void);
uint64_t storm_sqlux_perf_freq(void);
void     storm_sqlux_delay(uint32_t ms);

#ifndef SDL_GetTicks
#define SDL_GetTicks() storm_sqlux_get_ticks()
#define SDL_GetPerformanceCounter() storm_sqlux_perf_counter()
#define SDL_GetPerformanceFrequency() storm_sqlux_perf_freq()
#define SDL_Delay(ms) storm_sqlux_delay(ms)
#endif

#ifdef __cplusplus
}
#endif

#endif
