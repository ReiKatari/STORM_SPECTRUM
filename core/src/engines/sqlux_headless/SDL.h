#ifndef STORM_SQLUX_SDL_H
#define STORM_SQLUX_SDL_H

#include <stdint.h>
#include <stddef.h>
#include <string.h>
#include "SDL_endian.h"
#include "SDL_timer.h"

#ifdef __cplusplus
extern "C" {
#endif

typedef int8_t   Sint8;
typedef uint8_t  Uint8;
typedef int16_t  Sint16;
typedef uint16_t Uint16;
typedef int32_t  Sint32;
typedef uint32_t Uint32;
typedef int64_t  Sint64;
typedef uint64_t Uint64;

#define SDL_INIT_AUDIO 0x00000010u
#define AUDIO_S16SYS   0x8010u
#define SDL_AUDIO_ALLOW_FREQUENCY_CHANGE 0x00000001u
#define SDL_USEREVENT  0x8000u

typedef struct SDL_Window SDL_Window;
typedef struct SDL_PixelFormat { uint32_t format; } SDL_PixelFormat;
typedef struct SDL_atomic_t { int value; } SDL_atomic_t;
static __inline int SDL_AtomicGet(SDL_atomic_t* a) { return a ? a->value : 0; }
static __inline int SDL_AtomicSet(SDL_atomic_t* a, int v) { int prev = a ? a->value : 0; if (a) a->value = v; return prev; }

typedef struct SDL_mutex { int dummy; } SDL_mutex;
typedef struct SDL_sem { int count; } SDL_sem;
typedef uint32_t SDL_AudioDeviceID;

typedef void (*SDL_AudioCallback)(void* userdata, Uint8* stream, int len);
typedef struct SDL_AudioSpec {
    int freq;
    uint16_t format;
    uint8_t channels;
    uint8_t silence;
    uint16_t samples;
    uint16_t padding;
    uint32_t size;
    SDL_AudioCallback callback;
    void* userdata;
} SDL_AudioSpec;

typedef struct SDL_UserEvent {
    uint32_t type;
    uint32_t timestamp;
    uint32_t windowID;
    int32_t code;
    void* data1;
    void* data2;
} SDL_UserEvent;

typedef union SDL_Event {
    uint32_t type;
    SDL_UserEvent user;
    uint8_t padding[56];
} SDL_Event;

#define SDL_zero(x) memset(&(x), 0, sizeof(x))

static __inline int SDL_Init(uint32_t flags) { (void)flags; return 0; }
static __inline const char* SDL_GetError(void) { return ""; }
static __inline SDL_AudioDeviceID SDL_OpenAudioDevice(const char* dev, int iscap, const SDL_AudioSpec* desired, SDL_AudioSpec* obtained, int allow) {
    (void)dev; (void)iscap; (void)allow;
    if (obtained && desired) *obtained = *desired;
    return 1u;
}
static __inline void SDL_CloseAudioDevice(SDL_AudioDeviceID dev) { (void)dev; }
static __inline void SDL_PauseAudioDevice(SDL_AudioDeviceID dev, int pause_on) { (void)dev; (void)pause_on; }
static __inline SDL_mutex* SDL_CreateMutex(void) { static SDL_mutex m; return &m; }
static __inline void SDL_DestroyMutex(SDL_mutex* m) { (void)m; }
static __inline int SDL_LockMutex(SDL_mutex* m) { (void)m; return 0; }
static __inline int SDL_UnlockMutex(SDL_mutex* m) { (void)m; return 0; }
static __inline int SDL_SemWait(SDL_sem* s) { (void)s; return 0; }
static __inline int SDL_SemTryWait(SDL_sem* s) { (void)s; return -1; }
static __inline int SDL_PushEvent(SDL_Event* ev) { (void)ev; return 1; }

#ifdef __cplusplus
}
#endif

#endif
