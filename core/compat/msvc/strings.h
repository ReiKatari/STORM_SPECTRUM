#ifndef STORM_MSVC_STRINGS_H
#define STORM_MSVC_STRINGS_H
#include <string.h>
#ifdef _MSC_VER
#ifndef strcasecmp
#define strcasecmp _stricmp
#endif
#ifndef strncasecmp
#define strncasecmp _strnicmp
#endif
#endif
#endif
