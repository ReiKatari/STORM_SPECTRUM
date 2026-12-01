#ifndef STORM_MSVC_SYS_TIME_H
#define STORM_MSVC_SYS_TIME_H
#include <time.h>
#ifdef _MSC_VER
#include <winsock2.h>
#ifndef _TIMEVAL_DEFINED
#define _TIMEVAL_DEFINED
#endif
static __inline int gettimeofday(struct timeval* tp, void* tzp) {
    (void)tzp;
    FILETIME ft;
    ULARGE_INTEGER uli;
    GetSystemTimeAsFileTime(&ft);
    uli.LowPart = ft.dwLowDateTime;
    uli.HighPart = ft.dwHighDateTime;
    uint64_t t = (uli.QuadPart - 116444736000000000ULL) / 10ULL;
    tp->tv_sec = (long)(t / 1000000ULL);
    tp->tv_usec = (long)(t % 1000000ULL);
    return 0;
}
#endif
#endif
