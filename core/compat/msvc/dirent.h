#ifndef STORM_MSVC_DIRENT_H
#define STORM_MSVC_DIRENT_H
#ifdef _MSC_VER
#include <windows.h>
#include <stdio.h>
#include <string.h>
#include <stdlib.h>

#define DT_UNKNOWN 0
#define DT_REG 8
#define DT_DIR 4

struct dirent {
    unsigned char d_type;
    char d_name[MAX_PATH];
};

typedef struct DIR {
    HANDLE hFind;
    WIN32_FIND_DATAA ffd;
    struct dirent ent;
    int first;
} DIR;

static __inline DIR* opendir(const char* name) {
    if (!name) return NULL;
    char pattern[MAX_PATH];
    size_t len = strlen(name);
    if (len + 3 >= MAX_PATH) return NULL;
    const char* suffix = (len > 0 && name[len - 1] != '/' && name[len - 1] != '\\') ? "\\*" : "*";
    int n = _snprintf(pattern, sizeof(pattern), "%s%s", name, suffix);
    if (n < 0 || static_cast<size_t>(n) >= sizeof(pattern)) return NULL;
    DIR* d = (DIR*)calloc(1, sizeof(DIR));
    if (!d) return NULL;
    d->hFind = FindFirstFileA(pattern, &d->ffd);
    if (d->hFind == INVALID_HANDLE_VALUE) {
        free(d);
        return NULL;
    }
    d->first = 1;
    return d;
}

static __inline struct dirent* readdir(DIR* d) {
    if (!d) return NULL;
    if (d->first) {
        d->first = 0;
    } else {
        if (!FindNextFileA(d->hFind, &d->ffd)) return NULL;
    }
    d->ent.d_type = (d->ffd.dwFileAttributes & FILE_ATTRIBUTE_DIRECTORY) ? DT_DIR : DT_REG;
    strncpy(d->ent.d_name, d->ffd.cFileName, MAX_PATH - 1);
    d->ent.d_name[MAX_PATH - 1] = '\0';
    return &d->ent;
}

static __inline int closedir(DIR* d) {
    if (!d) return -1;
    if (d->hFind != INVALID_HANDLE_VALUE) FindClose(d->hFind);
    free(d);
    return 0;
}
#endif
#endif
