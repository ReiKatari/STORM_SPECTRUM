#include <chrono>
#include <cstdint>
#include <cstdlib>
#include <cstring>
#include <thread>

extern "C" {
#include <SDL.h>
#include "QL68000.h"
#include "QL_screen.h"
#include "zx8301.h"
#include "unixstuff.h"

char* release = const_cast<char*>("1.0.0");

unsigned int sdl_keyrow[8] = { 0, 0, 0, 0, 0, 0, 0, 0 };
int sdl_shiftstate = 0;
int sdl_controlstate = 0;
int sdl_altstate = 0;
int sdl_grfstate = 0;

static SDL_sem g_sem50_inst{ 0 };
SDL_atomic_t doPoll{ 0 };
SDL_sem* sem50Hz = &g_sem50_inst;
bool shaders_selected = false;
bool ql_fullscreen = false;
double ql_screen_ratio = 1.0;

uint64_t ql_snapshot_at = UINT64_MAX;
uint32_t snap_hot_lo = 0, snap_hot_hi = 0;

extern int display_mode;
extern volatile bool is_display_blank;
extern uint64_t ql_cycles;

static uint8_t* snap_buf[2] = { nullptr, nullptr };
static uint8_t* snap_mode[2] = { nullptr, nullptr };
static uint8_t* snap_blank[2] = { nullptr, nullptr };
static uint32_t snap_buf_len = 0;
static int snap_lines = 0;
static volatile int snap_front = -1;
static int snap_back = 0;
static int snap_line = 0;
static bool snap_active = false;
static uint64_t snap_base = 0;
static uint64_t snap_frame_len = 0;
static uint32_t snap_hot_off = 0;
static int snap_hot_line = -1;
static uint64_t snap_hot_t0 = 0;
static int snapshot_mode = 4;
static int curframe = 0;

static const uint32_t kQlColorsRgba[16] = {
    0xFF000000u, 0xFFFF0000u, 0xFF0000FFu, 0xFFFF00FFu,
    0xFF00FF00u, 0xFFFFFF00u, 0xFF00FFFFu, 0xFFFFFFFFu,
    0xFF3F3F3Fu, 0xFF7F0000u, 0xFF00007Fu, 0xFF7F007Fu,
    0xFF007F00u, 0xFF7F7F00u, 0xFF007F7Fu, 0xFF7F7F7Fu,
};

uint32_t storm_sqlux_get_ticks(void) {
    using namespace std::chrono;
    static const auto t0 = steady_clock::now();
    return static_cast<uint32_t>(duration_cast<milliseconds>(steady_clock::now() - t0).count());
}

uint64_t storm_sqlux_perf_counter(void) {
    using namespace std::chrono;
    return static_cast<uint64_t>(duration_cast<nanoseconds>(steady_clock::now().time_since_epoch()).count());
}

uint64_t storm_sqlux_perf_freq(void) {
    return 1000000000ULL;
}

void storm_sqlux_delay(uint32_t /*ms*/) {}

static uint64_t snap_time_for_line(int line) {
    unsigned vline = (qlscreen.yres > 0) ? static_cast<unsigned>(static_cast<uint64_t>(line) * ZX_VISIBLE_LINES / qlscreen.yres) : 0u;
    return zx8301_line_time(snap_base, snap_frame_len, vline) + 1;
}

static bool snap_ensure_buffers(void) {
    if (qlscreen.qm_len == 0 || qlscreen.yres <= 0) return false;
    if (snap_buf_len == qlscreen.qm_len) return true;
    snap_front = -1;
    for (int i = 0; i < 2; ++i) {
        std::free(snap_buf[i]); std::free(snap_mode[i]); std::free(snap_blank[i]);
        snap_buf[i] = static_cast<uint8_t*>(std::calloc(1, qlscreen.qm_len));
        snap_mode[i] = static_cast<uint8_t*>(std::calloc(1, static_cast<size_t>(qlscreen.yres)));
        snap_blank[i] = static_cast<uint8_t*>(std::calloc(1, static_cast<size_t>(qlscreen.yres)));
    }
    snap_buf_len = qlscreen.qm_len;
    snap_lines = qlscreen.yres;
    return snap_buf[0] && snap_buf[1];
}

static void snap_copy_line(int line) {
    uint32_t off = static_cast<uint32_t>(line) * qlscreen.linel;
    if (off + qlscreen.linel > snap_buf_len || line >= snap_lines || !memBase) return;
    std::memcpy(snap_buf[snap_back] + off, reinterpret_cast<uint8_t*>(memBase) + qlscreen.qm_lo + off, qlscreen.linel);
    snap_mode[snap_back][line] = static_cast<uint8_t>(display_mode);
    snap_blank[snap_back][line] = is_display_blank;
    snap_hot_line = line;
    snap_hot_t0 = snap_time_for_line(line);
    snap_hot_lo = qlscreen.qm_lo + off;
    snap_hot_hi = snap_hot_lo + qlscreen.linel;
    snap_hot_off = off;
}

static void snap_present(void) {
    snap_hot_lo = snap_hot_hi = 0;
    snap_hot_line = -1;
    snapshot_mode = display_mode;
    snap_front = snap_back;
    snap_back ^= 1;
    snap_active = false;
}

void QLSDLFrameStart(uint64_t now, uint64_t frame_len) {
    if (!snap_ensure_buffers()) {
        ql_snapshot_at = UINT64_MAX;
        return;
    }
    if (snap_active) {
        while (snap_line < qlscreen.yres) snap_copy_line(snap_line++);
        snap_present();
    }
    snap_line = 0;
    snap_active = true;
    snap_base = now;
    snap_frame_len = frame_len;
    ql_snapshot_at = snap_time_for_line(0);
}

void QLSDLSnapshotLine(void) {
    if (!snap_active) {
        ql_snapshot_at = UINT64_MAX;
        return;
    }
    while (snap_line < qlscreen.yres && snap_time_for_line(snap_line) <= ql_cycles) {
        snap_copy_line(snap_line++);
    }
    if (snap_line >= qlscreen.yres) {
        snap_present();
        ql_snapshot_at = UINT64_MAX;
    } else {
        ql_snapshot_at = snap_time_for_line(snap_line);
    }
}

void QLSDLScreenWrite(uint32_t addr, unsigned n) {
    if (snap_hot_line < 0 || !snap_buf[snap_back] || !memBase) return;
    for (unsigned i = 0; i < n; ++i) {
        uint32_t a = addr + i;
        if (a < snap_hot_lo || a >= snap_hot_hi) continue;
        uint64_t word = (a - snap_hot_lo) >> 1;
        uint64_t fetch = snap_hot_t0 + zx8301_px_cycles(snap_frame_len, static_cast<uint64_t>(zx8301_fetch_px) + 8 * word);
        if (ql_cycles < fetch && snap_hot_off + (a - snap_hot_lo) < snap_buf_len) {
            snap_buf[snap_back][snap_hot_off + (a - snap_hot_lo)] = reinterpret_cast<uint8_t*>(memBase)[a];
        }
    }
}

void QLSDLWritePixels(uint32_t* pixelPtr32) {
    if (!pixelPtr32 || !memBase) return;
    int front = snap_front;
    const uint8_t* ptr = (front >= 0 && snap_buf[front]) ? snap_buf[front]
                        : (reinterpret_cast<const uint8_t*>(memBase) + qlscreen.qm_lo);
    const uint8_t* ptr_end = ptr + (qlscreen.qm_len ? qlscreen.qm_len : 32768u);
    const uint8_t* line_mode = (front >= 0) ? snap_mode[front] : nullptr;
    const uint8_t* line_blank = (front >= 0) ? snap_blank[front] : nullptr;

    int line = 0;
    while (ptr < ptr_end && line < qlscreen.yres) {
        const uint8_t* lineEnd = ptr + qlscreen.linel;
        if (lineEnd > ptr_end) lineEnd = ptr_end;
        int mode = line_mode ? line_mode[line] : display_mode;
        bool blank = line_blank ? (line_blank[line] != 0) : false;
        uint32_t flashbg = 0;
        int flashon = 0;

        if (blank) {
            while (ptr < lineEnd) {
                ptr += 2;
                for (int i = 0; i < 8; ++i) *pixelPtr32++ = kQlColorsRgba[0];
            }
            ++line;
            continue;
        }
        while (ptr < lineEnd) {
            uint8_t t1 = *ptr++;
            uint8_t t2 = *ptr++;
            if (mode == 8) {
                for (int i = 6; i >= 0; i -= 2) {
                    uint8_t p1 = (t1 >> i) & 0x03;
                    uint8_t p2 = (t2 >> i) & 0x03;
                    int color = ((p1 & 2) << 1) + (p2 & 3);
                    int flashbit = (p1 & 1);
                    uint32_t c = kQlColorsRgba[color];
                    if ((curframe & 32) && flashon) c = flashbg;
                    *pixelPtr32++ = c;
                    *pixelPtr32++ = c;
                    if (flashbit) {
                        if (!flashon) { flashbg = c; flashon = 1; }
                        else { flashon = 0; }
                    }
                }
            } else {
                for (int i = 7; i >= 0; --i) {
                    uint8_t p1 = (t1 >> i) & 0x01;
                    uint8_t p2 = (t2 >> i) & 0x01;
                    int color = ((p1 & 1) << 2) + ((p2 & 1) << 1) + ((p1 & 1) & (p2 & 1));
                    *pixelPtr32++ = kQlColorsRgba[color];
                }
            }
        }
        ++line;
    }
    curframe = (curframe + 1) & 63;
}

// Stubs for unused sQLux subsystems (serial/pty/ip/Xscreen)
void open_pty(void) {}
void close_pty(void) {}
void QLserio_init(void) {}
void QLip_init(void) {}
int ux_read_pty(void) { return 0; }

} // extern "C"
