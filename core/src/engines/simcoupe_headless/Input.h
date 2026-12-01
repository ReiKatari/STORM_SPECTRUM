#pragma once

struct SDL_Event;

class Input {
public:
    static bool Init();
    static void Exit();

    static void Update();
    static bool FilterEvent(SDL_Event* pEvent_);

    static bool IsMouseAcquired();
    static void AcquireMouse(bool fAcquire_ = true);
    static void Purge();

    static int MapChar(int nChar_, int* pnMods_ = nullptr);
    static int MapKey(int nKey_);
};
