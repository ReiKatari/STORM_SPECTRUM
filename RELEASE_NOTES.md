# STORM SPECTRUM 1.0.0

## Русский
- **Единое ядро для 10 систем семейства Sinclair / ZX Spectrum (`storm_spectrum_core`):** объединены лучшие открытые эмуляторы (`Fuse` + `libspectrum`, `EightyOne`, `SimCoupe` + `SAASound` + `reSID`, `sQLux` 68008) и новый собственный движок `ZX Spectrum Next / ATM Turbo`. Поддержка моделей: **Sinclair ZX Spectrum** (`16K`, `48K`, `48K+ NTSC`, `128K`, `+2`, `+2A`, `+3`, `+3e`, `SE`, `TC2048`, `TC2068`, `TS2068`), **Sinclair ZX Spectrum Next** (`Issue 2`, `Issue 4`), **Pentagon 128** (`128K`, `512K`, `1024K`), **Scorpion ZS-256** (`ZS-256`, `Turbo+`), **ATM Turbo** (`1`, `2`, `2+`), **Sinclair ZX80** (`1K`, `16K`, `64K`), **Sinclair ZX81** (`1K`, `16K`, `64K`, `TS1500`, `WRX`), **Sinclair QL** (`128K`, `640K`, `4MB`), **MGT SAM Coupe** (`256K`, `512K`) и **Jupiter Ace** (`3K`, `19K`, `51K`).
- **Прокачанный STORM-Compiler (`x64` и `ARM64` Native JIT):** 4 режима работы (`0` Интерпретатор - `3` Турбо-компилятор), постраничная таблица быстрого доступа `4 КБ`, SMC-битовая карта `64 Б`, слоты неизменяемого ПЗУ, распознавание суперинструкций `DJNZ` / `LDIR` / `LDDR`, поддержка Z80N-опкодов `ZX Spectrum Next` и живая телеметрия в интерфейсе.
- **Более 30 процедурных 3D-скинов и интерактивные клавиатуры:** кастомные аппаратные корпуса для каждой системы (ZX Spectrum 48K Rubber Key, 128K Toastrack, +2, +3, Spectrum Next, Pentagon, Scorpion, ATM Turbo, ZX80, ZX81, Sinclair QL, SAM Coupe, Jupiter Ace и спецсерии), а также переключаемая экранная матричная клавиатура + полный проброс физической клавиатуры Windows и панель управления кассетником (`Tape Deck`).
- **Поддержка Arm Mali PanVK + Adreno Vulkan, окно обновлений и каталог STORM GAMES WORLD 1:1 с STORM DS:** центр драйверов Vulkan с поддержкой GPU Arm Mali (`0x13B5`, `PAN_I_WANT_A_BROKEN_VULKAN_DRIVER=1`, профили `malisx2` / PanVK) и Adreno Turnip (`15` репозиториев), двухзеркальное окно обновлений (`GitHub` + `STORM GAMES WORLD`) и каталог игр SGW по всем 10 ID платформ (`267`, `369`, `761`, `762`, `763`, `268`, `269`, `266`, `730`, `119`).
- **100% локализация на 11 языков (`ru`, `en`, `uk`, `de`, `es`, `fr`, `it`, `ja`, `ko`, `pt-BR`, `zh-CN`), 9 тем и 13 акцентов на Android, Windows и в установщике (`840x580`).**

## English
- **Unified Multi-System Core Across All 10 Sinclair / ZX Spectrum Systems (`storm_spectrum_core`):** unifies `Fuse` + `libspectrum`, `EightyOne`, `SimCoupe` + `SAASound` + `reSID`, `sQLux` 68008, and a custom Z80N/ATM engine covering **Sinclair ZX Spectrum** (`16K..+3e`, `SE`, `TC2048/2068`, `TS2068`), **Sinclair ZX Spectrum Next**, **Pentagon 128/512/1024**, **Scorpion ZS-256**, **ATM Turbo 1/2/2+**, **Sinclair ZX80**, **Sinclair ZX81**, **Sinclair QL**, **MGT SAM Coupe**, and **Jupiter Ace** with `58` embedded boot ROMs.
- **Upgraded STORM-Compiler (`x64` & `ARM64` Native JIT):** 4 modes (`0..3`), `4KB` fast-page mapping, `64B` SMC invalidation bitmap, immutable ROM range slots, `DJNZ`/`LDIR`/`LDDR` superinstruction fusion, Z80N opcode support, and live telemetry.
- **30+ Custom Procedural 3D Hardware Skins & Virtual Keyboards:** authentic hardware shells tailored to every Sinclair/clone system, interactive on-screen matrix keyboard, full Windows physical keyboard passthrough, and cassette/disk `Tape Deck` controls.
- **Arm Mali PanVK + Adreno Vulkan Driver Hub, Dual-Mirror Updater & STORM GAMES WORLD Catalog:** Vulkan hub with Arm Mali PanVK (`malisx2` / `0x13B5`) & Adreno Turnip support (`15` repos), 1:1 STORM DS update window (`GitHub` + `STORM GAMES WORLD`), and full SGW game/translation catalog across all 10 live platform IDs (`267`, `369`, `761`, `762`, `763`, `268`, `269`, `266`, `730`, `119`).
- **Full 11-Language UI (`ru`, `en`, `uk`, `de`, `es`, `fr`, `it`, `ja`, `ko`, `pt-BR`, `zh-CN`), 9 themes, 13 accents, Close-to-Tray on Windows, and signed `840x580` STORM INSTALLER.**

## Українська
- **Єдине ядро для 10 систем Sinclair / ZX Spectrum (`storm_spectrum_core`), STORM-Compiler (`x64`/`ARM64` JIT), 30+ 3D-скінів, інтерактивна клавіатура, Arm Mali PanVK + Adreno Vulkan, вікно оновлень і каталог STORM GAMES WORLD на 11 мовах.**

## Deutsch
- **Einheitlicher Multi-System-Kern für alle 10 Sinclair / ZX-Spectrum-Systeme (`storm_spectrum_core`), nativer `x64`/`ARM64`-STORM-Compiler, über 30 prozedurale 3D-Gehäuse, virtuelle Tastaturen, Arm Mali PanVK + Adreno Vulkan Driver Hub, Update-Dialog und vollständiger STORM GAMES WORLD Katalog in 11 Sprachen.**

## Español
- **Núcleo unificado para los 10 sistemas Sinclair / ZX Spectrum (`storm_spectrum_core`), STORM-Compiler nativo (`x64`/`ARM64` JIT), más de 30 carcasas 3D personalizadas, teclado virtual interactivo, soporte Arm Mali PanVK + Adreno Vulkan, ventana de actualización y catálogo STORM GAMES WORLD en 11 idiomas.**

## Français
- **Noyau unifié pour les 10 systèmes Sinclair / ZX Spectrum (`storm_spectrum_core`), STORM-Compiler natif (`x64`/`ARM64` JIT), plus de 30 coques 3D sur mesure, clavier virtuel interactif, prise en charge Arm Mali PanVK + Adreno Vulkan, fenêtre de mise à jour et catalogue STORM GAMES WORLD en 11 langues.**

## Italiano
- **Core unificato per tutti i 10 sistemi Sinclair / ZX Spectrum (`storm_spectrum_core`), compilatore STORM nativo (`x64`/`ARM64` JIT), oltre 30 scocche 3D personalizzate, tastiera virtuale interattiva, supporto Arm Mali PanVK + Adreno Vulkan, finestra aggiornamenti e catalogo STORM GAMES WORLD in 11 lingue.**

## 日本語
- **10種類のSinclair / ZX Spectrum系システムを統合した `storm_spectrum_core`、ネイティブ `x64`/`ARM64` JIT対応 `STORM-Compiler`、30種以上の3Dハードウェアスキン、仮想キーボード、Arm Mali PanVK + Adreno Vulkanドライバハブ、アップデートウィンドウ、11言語完全対応のSTORM GAMES WORLDカタログを搭載。**

## 한국어
- **10가지 Sinclair / ZX Spectrum 시스템을 통합한 `storm_spectrum_core`, 네이티브 `x64`/`ARM64` JIT `STORM-Compiler`, 30종 이상의 3D 하드웨어 스킨, 가상 키보드, Arm Mali PanVK + Adreno Vulkan 드라이버 허브, 업데이트 창 및 11개 언어 STORM GAMES WORLD 카탈로그 지원.**

## Português (Brasil)
- **Núcleo unificado para todos os 10 sistemas Sinclair / ZX Spectrum (`storm_spectrum_core`), STORM-Compiler nativo (`x64`/`ARM64` JIT), mais de 30 skins 3D personalizadas, teclado virtual interativo, suporte Arm Mali PanVK + Adreno Vulkan, janela de atualização e catálogo STORM GAMES WORLD em 11 idiomas.**

## 简体中文
- **统一支持全部 10 款 Sinclair / ZX Spectrum 系列主机的 `storm_spectrum_core` 核心、升级版 `x64`/`ARM64` 原生 JIT `STORM-Compiler`、30+ 定制 3D 硬件外观与交互式虚拟键盘、Arm Mali PanVK + Adreno Vulkan 驱动中心、更新弹窗与完整 11 语言 STORM GAMES WORLD 游戏目录。**
