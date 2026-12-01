# Privacy Policy - STORM SPECTRUM

**Effective Date:** 2026-12-01
**Developer:** STORM TEAM
**Application:** STORM SPECTRUM (Android & Windows x64, version 1.0.0)
**Repository:** https://github.com/ReiKatari/STORM_SPECTRUM
**Website:** https://stormgamesworld.ru/programs?repo=STORM_SPECTRUM

---

## 1. Overview & Zero Telemetry Commitment

**STORM SPECTRUM** is 100% free and open-source software developed and published by **STORM TEAM**.

- **Zero Advertising:** STORM SPECTRUM contains NO advertising SDKs and displays NO ads.
- **Zero Analytics or Tracking:** STORM SPECTRUM contains NO analytics SDKs, NO usage telemetry, NO behavioral profiling, and NO crash-reporting uploads.
- **Zero Paid Tiers:** STORM SPECTRUM has NO in-app purchases, NO subscriptions, and NO paid features on either Android or Windows.

STORM TEAM does not operate any telemetry servers and does not collect, sell, rent, or share personal data.

---

## 2. Local Data Stored on Your Device & Retention Periods

All emulation and configuration data is stored exclusively on your local device:

- **Media Library & Paths:** References to user-selected tape/snapshot/disk folders, library metadata cache, and favorites/recent history.
- **Gameplay Data:** Save states, screenshots, custom `BIOS/` overrides, cheats/POKEs, custom layout presets, and user preferences (`%LOCALAPPDATA%/STORM SPECTRUM` on Windows; `SharedPreferences` and `/storage/emulated/0/STORM SPECTRUM` on Android).
- **RetroAchievements Session Credentials:** When signed in to RetroAchievements, ONLY your **username** and **API session token** are stored locally on your device. **Your plaintext password is NEVER stored on disk, in logs, or in URL query parameters.**

---

## 3. External Network Connections

All external connections are anonymous HTTPS requests strictly for user-visible features (disableable via Settings):

- **GitHub Releases (`api.github.com`, `github.com`)**: Release update checks (`ReiKatari/STORM_SPECTRUM`), downloadable Vulkan driver repos on Android (Turnip / Adreno / Arm Mali PanVK), and optional Libretro Thumbnails boxart. Zero personal identifiers.
- **STORM GAMES WORLD (`stormgamesworld.ru`, `storm-games.world`)**: Release update mirror (`repo=STORM_SPECTRUM`), Sinclair/Spectrum game catalog (`/api/games`), Russian translations (`/api/translations`), and user-initiated downloads. Zero personal identifiers or telemetry.
- **RetroAchievements (`retroachievements.org`)**: Active ONLY if you explicitly sign in with a RetroAchievements account.
