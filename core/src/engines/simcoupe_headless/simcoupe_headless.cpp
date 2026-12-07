#include "SimCoupe.h"
#include "OSD.h"
#include "Audio.h"
#include "UI.h"
#include "Input.h"
#include "IDEDisk.h"
#include "MIDI.h"
#include "CPU.h"
#include "Frame.h"
#include "Keyboard.h"
#include "Options.h"
#include "SAMIO.h"
#include "Video.h"

#include <algorithm>
#include <cstring>
#include <vector>

bool g_fActive = true;

namespace storm::simcoupe_bridge {
std::vector<uint32_t> g_rgba;
int g_width = 512;
int g_height = 384;
std::vector<int16_t> g_audio;
} // namespace storm::simcoupe_bridge

class HeadlessVideo final : public IVideoBase {
public:
    bool Init() override { return true; }
    Rect DisplayRect() const override { return { 0, 0, storm::simcoupe_bridge::g_width, storm::simcoupe_bridge::g_height }; }
    void ResizeWindow(int) const override {}
    void OptionsChanged() override {}
    void Update(const FrameBuffer& fb) override {
        const auto pal = IO::Palette();
        const int w = fb.Width();
        const int h = fb.Height();
        storm::simcoupe_bridge::g_width = w;
        storm::simcoupe_bridge::g_height = h;
        storm::simcoupe_bridge::g_rgba.resize(static_cast<size_t>(w) * static_cast<size_t>(h));

        for (int y = 0; y < h; ++y) {
            const uint8_t* src = fb.GetLine(y);
            uint32_t* dst = storm::simcoupe_bridge::g_rgba.data() + static_cast<size_t>(y) * static_cast<size_t>(w);
            for (int x = 0; x < w; ++x) {
                uint8_t idx = src[x];
                if (idx < pal.size()) {
                    const COLOUR& c = pal[idx];
                    dst[x] = static_cast<uint32_t>(c.red) |
                             (static_cast<uint32_t>(c.green) << 8) |
                             (static_cast<uint32_t>(c.blue) << 16) |
                             0xFF000000u;
                } else {
                    dst[x] = 0xFF000000u;
                }
            }
        }
    }
};

bool OSD::Init() { return true; }
void OSD::Exit() {}
std::string OSD::MakeFilePath(PathType type, const std::string& filename) {
    if (type == PathType::Settings) return {};
    return filename;
}
bool OSD::IsHidden(const std::string&) { return false; }
std::string OSD::GetClipboardText() { return {}; }
void OSD::SetClipboardText(const std::string&) {}
void OSD::DebugTrace(const std::string&) {}

bool Audio::Init() { return true; }
void Audio::Exit() {}
float Audio::AddData(uint8_t* pData, int len_bytes) {
    if (pData && len_bytes >= 2) {
        const int samples = len_bytes / 2;
        const int16_t* s = reinterpret_cast<const int16_t*>(pData);
        storm::simcoupe_bridge::g_audio.insert(storm::simcoupe_bridge::g_audio.end(), s, s + samples);
    }
    return 0.5f;
}

bool UI::Init(bool) { return true; }
void UI::Exit(bool) {}
std::unique_ptr<IVideoBase> UI::CreateVideo() { return std::make_unique<HeadlessVideo>(); }
bool UI::CheckEvents() { return !g_fQuit; }
bool UI::DoAction(Action, bool) { return false; }
void UI::ShowMessage(MsgType, const std::string&) {}
extern "C" bool sim_can_paste(void) { return false; }

bool Input::Init() { return Keyboard::Init(); }
void Input::Exit() {}
void Input::Update() {
    Keyboard::Update();
    IO::UpdateInput();
}
bool Input::FilterEvent(SDL_Event*) { return false; }
bool Input::IsMouseAcquired() { return false; }
void Input::AcquireMouse(bool) {}
void Input::Purge() { Keyboard::Purge(); }
int Input::MapChar(int ch, int*) { return ch; }
int Input::MapKey(int key) { return key; }
