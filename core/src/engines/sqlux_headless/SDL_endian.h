#ifndef STORM_SQLUX_SDL_ENDIAN_H
#define STORM_SQLUX_SDL_ENDIAN_H

#include <stdint.h>

#ifdef _MSC_VER
#include <stdlib.h>
#define SDL_Swap16(x) _byteswap_ushort(x)
#define SDL_Swap32(x) _byteswap_ulong(x)
#else
#define SDL_Swap16(x) __builtin_bswap16(x)
#define SDL_Swap32(x) __builtin_bswap32(x)
#endif

#define SDL_SwapBE16(x) SDL_Swap16(x)
#define SDL_SwapBE32(x) SDL_Swap32(x)
#define SDL_SwapLE16(x) (x)
#define SDL_SwapLE32(x) (x)

#endif
