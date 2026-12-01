#pragma once

#ifdef __cplusplus
#include "Actions.h"
#include "Video.h"

class UI {
public:
    static bool Init(bool fFirstInit_ = false);
    static void Exit(bool fReInit_ = false);

    static std::unique_ptr<IVideoBase> CreateVideo();
    static bool CheckEvents();

    static bool DoAction(Action action, bool pressed = true);
    static void ShowMessage(MsgType type, const std::string& str);
};

extern bool g_fActive;

extern "C" {
#endif
bool sim_can_paste(void);
#ifdef __cplusplus
}
#endif
