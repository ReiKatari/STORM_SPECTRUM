#ifndef STORM_MSVC_UNISTD_H
#define STORM_MSVC_UNISTD_H
#ifdef _MSC_VER
#include <io.h>
#include <process.h>
#include <direct.h>
#include <stdio.h>
#include <strings.h>
#include <sys/stat.h>
typedef int mode_t;
#ifndef S_IFBLK
#define S_IFBLK 0060000
#endif
#ifndef R_OK
#define R_OK 4
#endif
#ifndef W_OK
#define W_OK 2
#endif
#ifndef F_OK
#define F_OK 0
#endif
#ifndef STDOUT_FILENO
#define STDOUT_FILENO 1
#endif
#ifndef STDERR_FILENO
#define STDERR_FILENO 2
#endif
#ifndef access
#define access _access
#endif
#ifndef isatty
#define isatty _isatty
#endif
#ifndef getcwd
#define getcwd _getcwd
#endif
#ifndef chdir
#define chdir _chdir
#endif
#ifndef rmdir
#define rmdir _rmdir
#endif
#ifndef unlink
#define unlink _unlink
#endif
#ifndef strdup
#define strdup _strdup
#endif
typedef int ssize_t_storm_compat;
#ifndef _SSIZE_T_DEFINED
#define _SSIZE_T_DEFINED
typedef long long ssize_t;
#endif
#ifndef usleep
#include <windows.h>
static __inline int usleep(unsigned long usec) {
    Sleep((DWORD)((usec + 999UL) / 1000UL));
    return 0;
}
#endif
#endif
#endif
