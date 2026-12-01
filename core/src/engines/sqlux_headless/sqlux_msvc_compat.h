#ifndef STORM_SQLUX_MSVC_COMPAT_H
#define STORM_SQLUX_MSVC_COMPAT_H
#ifdef _MSC_VER
#include <direct.h>
#include <errno.h>
#include <fcntl.h>
#include <io.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/stat.h>

#ifndef strcasecmp
#define strcasecmp _stricmp
#endif
#ifndef strncasecmp
#define strncasecmp _strnicmp
#endif
#ifndef S_ISDIR
#define S_ISDIR(m) (((m) & _S_IFMT) == _S_IFDIR)
#endif
#ifndef S_ISREG
#define S_ISREG(m) (((m) & _S_IFMT) == _S_IFREG)
#endif
#ifndef S_IFBLK
#define S_IFBLK 0060000
#endif

#ifndef __cplusplus
#ifndef ftruncate
#define ftruncate(fd, len) _chsize((fd), (long)(len))
#endif
#ifndef fsync
#define fsync(fd) _commit((fd))
#endif
#ifndef popen
#define popen _popen
#endif
#ifndef pclose
#define pclose _pclose
#endif
#ifndef random
static __inline long storm_sqlux_random(void) {
    return (long)rand();
}
#define random storm_sqlux_random
#endif
static __inline int storm_sqlux_mkstemp(char* tmpl) {
    if (!tmpl) {
        errno = EINVAL;
        return -1;
    }
    if (_mktemp_s(tmpl, strlen(tmpl) + 1) != 0) {
        return -1;
    }
    return _open(tmpl, _O_RDWR | _O_CREAT | _O_EXCL | _O_BINARY, _S_IREAD | _S_IWRITE);
}
#ifndef mkstemp
#define mkstemp storm_sqlux_mkstemp
#endif
#endif /* !__cplusplus */
#endif /* _MSC_VER */
#endif
