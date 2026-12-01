#pragma once

#include <stdio.h>

#if defined(DEBUG)
    #define DEBUG_PRINT(fmt, ...) fprintf(stderr, "DEBUG: %d:%s(): " \
    fmt, __LINE__, __func__, ##__VA_ARGS__)
#else
    #define DEBUG_PRINT(...)
#endif
