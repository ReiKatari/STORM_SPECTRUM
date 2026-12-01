#pragma once

#include <fcntl.h>
#include <string>

#ifdef _WIN32
#include <direct.h>
#include <io.h>
#ifndef PATH_SEPARATOR
#define PATH_SEPARATOR '\\'
#endif
#ifndef strcasecmp
#define strcasecmp _strcmpi
#endif
#ifndef strncasecmp
#define strncasecmp _strnicmp
#endif
#ifndef mkdir
#define mkdir(p, m) _mkdir(p)
#endif
#ifndef lstat
#define lstat stat
#endif
#ifndef ioctl
#define ioctl(f, c, x) -1
#endif
#ifndef readlink
#define readlink(p, b, n) -1
#endif
#else
#include <dirent.h>
#include <unistd.h>
#include <sys/ioctl.h>
#ifndef PATH_SEPARATOR
#define PATH_SEPARATOR '/'
#endif
#endif

class OSD {
public:
    static bool Init();
    static void Exit();

    static std::string MakeFilePath(PathType type, const std::string& filename = "");
    static bool IsHidden(const std::string& path);
    static std::string GetClipboardText();
    static void SetClipboardText(const std::string& str);
    static void DebugTrace(const std::string& str);
};
