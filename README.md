<div align="center">

<img src="logo.png" alt="STORM SPECTRUM Logo" width="220"/>

# STORM SPECTRUM

### Unified Sinclair & ZX-Family Multi-System Emulator (`Android` & `Windows x64`)

[![Version](https://img.shields.io/badge/Version-1.11.11-EC4899?style=for-the-badge)](https://github.com/ReiKatari/STORM_SPECTRUM/releases)
[![Platform](https://img.shields.io/badge/Platforms-Android%20%7C%20Windows%20x64-00E5FF?style=for-the-badge)](https://github.com/ReiKatari/STORM_SPECTRUM/releases)
[![Catalog](https://img.shields.io/badge/Catalog-STORM%20GAMES%20WORLD-8B5CF6?style=for-the-badge)](https://stormgamesworld.ru/programs?repo=STORM_SPECTRUM)
[![License](https://img.shields.io/badge/License-GPLv2%2B%20%2F%20MPL--2.0-10B981?style=for-the-badge)](LICENSE)

</div>

---

**STORM SPECTRUM** is a unified, cross-platform emulator by **STORM TEAM** bringing together the entire Sinclair and Soviet/European ZX-compatible home computer lineage inside **STORM CORE** (`storm_spectrum_core`) powered by **STORM COMPILER (`x64` & `ARM64` Native JIT)**, **30+ custom procedural 3D hardware shells**, interactive **virtual & physical matrix keyboards**, **Arm Mali PanVK + Adreno Vulkan drivers**, dual-mirror auto-updating, and full **STORM GAMES WORLD** integration.

---

## Supported Systems & Submodels (`10 Systems`)

| # | System | Models / Variants | Integrated Engine |
|---|---|---|---|
| 1 | **Sinclair ZX Spectrum** | `16K`, `48K`, `48K+ NTSC`, `128K`, `+2`, `+2A`, `+3`, `+3e`, `SE`, `TC2048`, `TC2068`, `TS2068` | **STORM CORE** (`Fuse` + `libspectrum`) |
| 2 | **Sinclair ZX Spectrum Next** | `Issue 2`, `Issue 4` (`Z80N 28 MHz`, `NEXTREG`, Layer 2) | **STORM CORE** + **STORM COMPILER Z80N** |
| 3 | **Pentagon 128** | `Pentagon 128K`, `Pentagon 512K`, `Pentagon 1024K` (`TR-DOS`) | **STORM CORE** (`Fuse`) |
| 4 | **Scorpion ZS-256** | `Scorpion ZS-256`, `ZS-256 Turbo+` (`TR-DOS` / ProfROM) | **STORM CORE** (`Fuse`) |
| 5 | **ATM Turbo** | `ATM Turbo 1`, `ATM Turbo 2`, `ATM Turbo 2+` | **STORM CORE** + **STORM COMPILER ATM** |
| 6 | **Sinclair ZX80** | `1K`, `16K`, `64K` RAM Pack | **STORM CORE** (`EightyOne`) |
| 7 | **Sinclair ZX81** | `1K`, `16K`, `64K`, `Timex TS1500`, `WRX Hi-Res` | **STORM CORE** (`EightyOne`) |
| 8 | **Sinclair QL** | `128K`, `640K`, `4MB` (`68008`, `Minerva 1.98a1` + `TK2`, `.mdv`) | **STORM CORE** (`sQLux`) |
| 9 | **MGT SAM Coupe** | `256K`, `512K` + `1..4MB` External (`SAA 1099` + `SID`) | **STORM CORE** (`SimCoupe`) |
| 10 | **Jupiter Ace** | `3K`, `19K`, `51K` (`Forth` ROM) | **STORM CORE** (`EightyOne`) |

---

## Key Features

- **Unified STORM CORE & Upgraded STORM COMPILER:** Modes `0..3` (Interpreter to Turbo Native JIT) with native `x64` (`VirtualAlloc`) and `ARM64` (`mmap`/`mprotect` W^X) code emission, `O(1)` L1 cache, flat IR arena (`2.37x` JIT speedup with 100% bit-exact parity), `4KB` fast-page lookup, `64B` SMC bitmap, immutable ROM range slots, and `DJNZ`/`LDIR`/`LDDR` superinstruction fusion.
- **Zero-Setup Instant Boot:** `58` system firmware ROMs built directly into the binary with live override support from your `BIOS/` folder.
- **Hardware-Authentic 3D Skins & Matrix Keyboards:** `30+` procedural 3D hardware shells per platform alongside a toggleable interactive matrix keyboard, `Tape Deck` control bar, and seamless Windows physical keyboard passthrough.
- **Arm Mali PanVK + Adreno Vulkan Driver Manager (`Android`):** Ported 1:1 from STORM DS with Mali (`0x13B5` / Valhall / Bifrost / `malisx2` / PanVK compatibility) and 15 community driver repositories, paired with GLES 3.2, Vulkan, and Google Oboe audio.
- **STORM GAMES WORLD Catalog & Dual-Mirror Updates:** Browse games, Russian translations, and updates across all 10 SGW platform feeds, and update seamlessly from **GitHub** (`ReiKatari/STORM_SPECTRUM`) or **STORM GAMES WORLD**.
- **Full Localization & Customization:** `11` UI languages (`en`, `ru`, `de`, `fr`, `es`, `it`, `pt-BR`, `ja`, `zh-Hans`, `ko`, `hi`), `9` themes (`MIDNIGHT` default), `13` accent colors, and `10` typography presets.

---

## Что нового в версии 1.6.0

- **Обновлённая фирменная иконка без границ**: увеличенная и более насыщенная неоновая иконка в едином стиле семейства STORM (Android Adaptive Icon, legacy/round и Windows x64).
- **Унификация UI и управления**: приведение всех окон, фильтров, настроек, RetroAchievements, мультиплеера, статистики, тем, акцентов и 12 языков к единому стандарту STORM DS.
- **Сенсорное управление, Fast-Forward и горячая кнопка меню**: отключение и автоскрытие сенсорных кнопок при подключении геймпада, режимы ускорения `Hold` и `Toggle`, горячая клавиша вызова меню.
- **Графика и ядро**: центр драйверов ARM Mali PanVK (`malisx2`) + Adreno/Turnip, FSR1/FSR3, 3D-глубина, единый набор шейдеров, ускорение **STORM CORE / STORM COMPILER** и встроенные системные ROM.

## Что нового в версии 1.5.0

- **30 студийных безелов с автоподстройкой и импортом PNG/WebP (`Android` и `Windows`):** 3 стиля безелов на каждую из 10 платформ с автопереключением ландшафт/портрет, импорт своих PNG/WebP безелов с автопоиском выреза экрана (при выключенном по умолчанию 3D-корпусе).
- **Шейдеры RetroArch (`dot.glsl` и др.) и настройки прохода:** встроенный шейдер `dot.slang` (`Dot Matrix`) и 7 классических CRT/LCD пресетов, конвертер `.glsl`/`.glslp` в `.slang`/`.slangp`, импорт `.zip`-паков и настройка фильтрации (`Nearest`/`Linear`) и масштаба.
- **Автозагрузка игр и умная адаптация управления на всех 10 системах:** автозапуск лент и TR-DOS/BetaDisk/`.dsk`/SAM `BOOT`/Sinclair QL `F1`, база из 145+ игр и сканер портов ввода в `STORM CORE` (Kempston, Sinclair, Cursor, QAOP + Space) с режимом `Авто (Умная БД)` по умолчанию.
- **Студия своих кнопок (`Magic-стиль`) и профили игр:** 72 иконки по категориям, настраиваемые форма/цвет/прозрачность, комбинации клавиш, макросы, турбо-режим, привязка профилей к играм и перетаскивание в редакторе раскладки.
- **STORM GAMES WORLD 1:1 с STORM DS:** единая строка вкладок с вкладкой «Все (N)» на первом месте, полными названиями всех 10 систем без сокращений и без перекрытий.

---

## Что нового в версии 1.4.0
- **3D-корпус по желанию и чистые настройки экрана:** 3D-корпус консоли по умолчанию полностью выключен (включается переключателем в настройках и меню паузы), а настройки геометрии экрана открываются в отдельном окне без перекрытия кнопок и полей.

- **Паритет каталога STORM GAMES WORLD по всем 10 платформам:** точные названия систем без обрезки и сокращений (`Sinclair ZX Spectrum`, `Sinclair ZX Spectrum Next`, `Pentagon 128`, `Scorpion ZS-256`, `ATM Turbo`, `Sinclair ZX80`, `Sinclair ZX81`, `Sinclair QL`, `MGT SAM Coupe`, `Jupiter Ace`) на Android и Windows во всех вкладках (`Игры`, `Переводы`, `Обновления`).
- **Обновлённое меню паузы (`Android` и `Windows`):** 4-слотовая сетка быстрых сохранений (`Slot 1-4`), 2-колоночные карточки действий, таймер сессии и настраиваемый список пунктов (`PauseMenuCustomizerDialog`) с сохранением порядка и видимости.
- **Новый 3D сенсорный геймпад, темы и редактор раскладки:** объёмный D-Pad (`Modern3DDpad`), аналоговый стик (`ModernAnalogStick`), вогнутые кнопки (`ConcaveCircleButton`), 16+ аппаратных тем кнопок (`48K Rubber Key`, `128K Toastrack`, `Scorpion Steel`, `Sinclair QL Microdrive`, `SAM Coupe Magenta`, `Sakura Blossom`), кнопка быстрого скриншота, режим турбо-огня `15 Hz`, выбор протокола (`QAOP + Space` и др.) и визуальный редактор геометрии экрана и кнопок.
- **Чистый экран игры без лишней телеметрии:** убрана постоянная верхняя строка отладочной телеметрии `STORM CORE | ` и завершена 100% локализация на 11 языках.

---

## Что нового в версии 1.2.0

- **Единое высокоскоростное ядро STORM CORE:** таблица преобразования цветов RGB565 LUT, нулевые аллокации кадрового буфера, сжатие перемотки XOR-RLE, быстрый апскейлер и быстрые сохранения с контрольной суммой CRC32.
- **Ускоренный STORM COMPILER (JIT `x64` / `ARM64`):** кэш блоков L1 со временем доступа `O(1)`, плоская арена IR-инструкций и ускорение JIT в `2.37x` при 100% побитовом паритете с интерпретатором.
- **Главный экран в стиле STORM DS:** обновлённая стартовая компоновка, чипы сортировки библиотеки, быстрое продолжение игры (`Continue`) и удаление дублирующей кнопки переключения вида из верхней панели.
- **Дедупликация настроек (Android и Windows):** устранены дублирующие пункты профилей систем и выбора скинов, сгруппированы разделы `STORM CORE и производительность`, `Модель оборудования` и `Перемотка и кассетник`, а также унифицированы бренды `STORM CORE` и `STORM COMPILER` на всех 11 языках.

---

## Что нового в версии 1.1.0

- **Дизайн 1:1 с STORM DS на Android и Windows:** единый `StormDsDialogScaffold` (высота до `85%`, затемнение `0.82f`), фиксированный нижний отступ `StormBottomBackBar(showDivider = false)`, встроенные слайдеры `StormDsSeekBarPreferenceCard`, унифицированные диалоги выбора, канонический порядок вкладок `NavRailView` (Windows) и `TopAppBar` (Android).
- **Полноценный интерфейс RetroAchievements:** диагностика входа и связи с сервером, Rich Presence, защита режима Hardcore, таблицы рекордов, офлайн-очередь синхронизации и отдельная вкладка достижений в карточке игры.
- **Улучшения каталога STORM GAMES WORLD и автообновлений:** точное сопоставление версий и переводов, теги модов/переводов и обновление с двух зеркал (`GitHub` + `STORM GAMES WORLD`) до версии `1.1.0`.
- **Полный паритет локализации на 11 языках:** синхронизированы все строки на `en`, `ru`, `de`, `fr`, `es`, `it`, `pt-BR`, `ja`, `zh-Hans`, `ko`, `hi` (включая новый перевод на хинди `हिन्दी`) на Android, Windows и в установщике `840x580`.

---

## Downloads & Build Artifacts

Grab signed releases for **Android** (`STORM_SPECTRUM_1.6.0.apk`), **Windows Portable ZIP** (`STORM_SPECTRUM_1.6.0_Windows.zip`), and the signed **Windows Installer** (`STORM_SPECTRUM_1.6.0_Setup.exe`) from:
- [GitHub Releases](https://github.com/ReiKatari/STORM_SPECTRUM/releases)
- [STORM GAMES WORLD](https://stormgamesworld.ru/programs?repo=STORM_SPECTRUM)

---

## Third-Party Credits & License

Built upon **Fuse + libspectrum**, **EightyOne**, **SimCoupe** (**SAASound** + **reSID**), **sQLux**, **rcheevos**, **Google Oboe**, **librashader**, **Avalonia UI**, and **SkiaSharp**. See [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md) and [LICENSE](LICENSE).
