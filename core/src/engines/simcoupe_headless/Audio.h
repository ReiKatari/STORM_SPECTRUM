#pragma once
#include <cstdint>

class Audio {
public:
    static bool Init();
    static void Exit();
    static float AddData(uint8_t* pData, int len_bytes);
};
