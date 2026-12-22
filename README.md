<p align="center"><img src="logo.png" width="220" alt="STORM SPECTRUM Logo" /></p>
<h1 align="center">STORM SPECTRUM</h1>
<img src="https://img.shields.io/badge/Платформы-Android%20%7C%20Windows%20x64-0ea5e9" alt="Платформы" />
<img src="https://img.shields.io/badge/Ядро-STORM%20CORE%20(Fuse%20%7C%20EightyOne%20%7C%20SimCoupe%20%7C%20sQLux)-7c3aed" alt="Ядро" />
<img src="https://img.shields.io/badge/Android-Kotlin%20%7C%20Jetpack%20Compose%20%7C%20NDK%2028-16a34a" alt="Android" />
<img src="https://img.shields.io/badge/Desktop-.NET%2010%20%7C%20Avalonia%20UI%20%7C%20SkiaSharp-2563eb" alt="Desktop" />
<img src="https://img.shields.io/badge/Графика-Vulkan%201.1%20%7C%20OpenGL%20ES%203.2%20%7C%20librashader-ea580c" alt="Графика" />
<img src="https://img.shields.io/badge/Лицензия-GPL--2.0%2B%20%2F%20MPL--2.0-475569" alt="Лицензия" />

> Флагманский бесплатный кроссплатформенный эмулятор Sinclair ZX Spectrum, ZX Spectrum Next, Pentagon 128/512/1024, Scorpion ZS-256, ATM Turbo, ZX80, ZX81, Sinclair QL, MGT SAM Coupe и Jupiter Ace для Android и Windows x64. Объединяет единое ядро STORM CORE с W^X JIT-компилятором STORM COMPILER (x64/ARM64), 58 встроенными прошивками, 30+ 3D-корпусами, матричной клавиатурой и каталогом STORM GAMES WORLD.

**Версия:** `1.11.15` | **GitHub:** [ReiKatari/STORM_SPECTRUM](https://github.com/ReiKatari/STORM_SPECTRUM) | **Релизы:** [STORM SPECTRUM 1.11.15](https://github.com/ReiKatari/STORM_SPECTRUM/releases/tag/1.11.15) | **STORM GAMES WORLD:** [Страница проекта](https://stormgamesworld.ru/programs?repo=STORM_SPECTRUM) | **Конфиденциальность:** [PRIVACY_POLICY.md](PRIVACY_POLICY.md) | **Лицензии:** [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md)

---

## О проекте

**STORM SPECTRUM** - это 100% бесплатный эмулятор с открытым исходным кодом (`GPL-2.0+` / `MPL-2.0`, без рекламы, платных подписок и телеметрии) для всего семейства компьютеров **Sinclair** и советских/европейских ZX-совместимых машин на **Android 8.0+ (API 26+)** и **Windows 10/11 (x64)**.

Интерфейс создан в фирменной визуальной системе экосистемы **STORM** (**Watermelon** на Android и **AuroraFluid** на Windows по стандарту **STORM DS**) и полностью локализован на 12 языков. Все пользовательские файлы на Android хранятся в единой папке `/storage/emulated/0/STORM SPECTRUM/` (правило E317) с безопасной односторонней миграцией старых каталогов.

---

## Технологический стек

- **Нативное ядро**: C/C++17, STORM CORE, Fuse + libspectrum, EightyOne (`libretro-81`), SimCoupe (`SAASound`, `reSID`), sQLux (`68008`, `Minerva 1.98a1`, `TK2`)
- **Оптимизация и SIMD**: STORM COMPILER (`x64` `VirtualAlloc` и `ARM64` `mmap`/`mprotect` W^X JIT), кэш блоков L1 `O(1)`, таблица страниц `4KB`, слияние `DJNZ`/`LDIR`/`LDDR`, CPUID, AVX2, SSE2, ARM64 NEON
- **Android**: Kotlin, Jetpack Compose, Material 3, Android NDK 28, CMake, Ninja, Coil, ADPF (API >= 34)
- **Windows x64**: C#, .NET 10, Avalonia UI, SkiaSharp, MSVC Release, XInput, прямой проброс клавиатуры ZX
- **Графика и шейдеры**: Vulkan 1.1, OpenGL ES 3.2, librashader (`.slang` / `.slangp` / `.glsl` / `.glslp`), libadrenotools (ARM Mali PanVK `malisx2` / Qualcomm Adreno Turnip)
- **Звук и сохранения**: Google Oboe, WinMM, двухступенчатая стереопанорама с кэшированными коэффициентами, переиспользование буфера аудио при Run-Ahead, XOR-перемотка (Rewind)
- **Экосистема и сервисы**: RetroAchievements (`rcheevos`), Netplay (Local / TCP LAN / Relay), Libretro Thumbnails, zlib, bzip2, GitHub / STORM GAMES WORLD Updater

---

## Поддерживаемые платформы и форматы

### Поддерживаемые системы и модификации (10 систем)

| # | Система | Модели и варианты | Встроенный движок | Форматы и BIOS |
| --- | --- | --- | --- | --- |
| 1 | **Sinclair ZX Spectrum** | `16K`, `48K`, `48K+ NTSC`, `128K`, `+2`, `+2A`, `+3`, `+3e`, `SE`, `TC2048`, `TC2068`, `TS2068` | STORM CORE (`Fuse` + `libspectrum`) | `.tap`, `.tzx`, `.sna`, `.z80`, `.szx`, `.dsk`, `.zip`, `.7z` (встроенные ROM) |
| 2 | **Sinclair ZX Spectrum Next** | `Issue 2`, `Issue 4` (`Z80N 28 MHz`, `NEXTREG`, Layer 2) | STORM CORE + STORM COMPILER Z80N | `.nex`, `.sna`, `.z80`, `.tap`, `.tzx`, `.zip`, `.7z` |
| 3 | **Pentagon 128** | `128K`, `512K`, `1024K` (`TR-DOS`) | STORM CORE (`Fuse`) | `.trd`, `.scl`, `.fdi`, `.sna`, `.z80`, `.tap`, `.tzx` |
| 4 | **Scorpion ZS-256** | `ZS-256`, `ZS-256 Turbo+` (`TR-DOS` / ProfROM) | STORM CORE (`Fuse`) | `.trd`, `.scl`, `.fdi`, `.sna`, `.z80`, `.tap`, `.tzx` |
| 5 | **ATM Turbo** | `ATM Turbo 1`, `ATM Turbo 2`, `ATM Turbo 2+` | STORM CORE + STORM COMPILER ATM | `.trd`, `.scl`, `.sna`, `.z80`, `.tap`, `.tzx` |
| 6 | **Sinclair ZX80** | `1K`, `16K`, `64K` RAM Pack | STORM CORE (`EightyOne`) | `.o`, `.80`, `.zip`, `.7z` (встроенные ROM) |
| 7 | **Sinclair ZX81** | `1K`, `16K`, `64K`, `Timex TS1500`, `WRX Hi-Res` | STORM CORE (`EightyOne`) | `.p`, `.81`, `.tzx`, `.zip`, `.7z` (встроенные ROM) |
| 8 | **Sinclair QL** | `128K`, `640K`, `4MB` (`68008`, `Minerva 1.98a1` + `TK2`) | STORM CORE (`sQLux`) | `.mdv`, `.win`, `.zip`, `.7z` (встроенный Minerva) |
| 9 | **MGT SAM Coupe** | `256K`, `512K` + `1..4MB` External (`SAA 1099` + `SID`) | STORM CORE (`SimCoupe`) | `.dsk`, `.mgt`, `.sad`, `.zip`, `.7z` |
| 10 | **Jupiter Ace** | `3K`, `19K`, `51K` (`Forth` ROM) | STORM CORE (`EightyOne`) | `.ace`, `.tap`, `.zip`, `.7z` (встроенный Forth ROM) |

### Пакеты релизов

| Артефакт | Платформа | Назначение |
| --- | --- | --- |
| `STORM_SPECTRUM_1.11.15.apk` | Android 8.0+ (`arm64-v8a`, `armeabi-v7a`, `x86_64`) | Подписанная сборка с единым ядром STORM CORE, 58 встроенными прошивками, 30+ 3D-скинами, Google Oboe и librashader |
| `STORM_SPECTRUM_1.11.15_Windows.zip` | Windows 10/11 (x64) | Портативная версия с `STORM SPECTRUM.exe` и нативным ядром |
| `STORM_SPECTRUM_1.11.15_Setup.exe` | Windows 10/11 (x64) | Подписанный установщик STORM INSTALLER (Standard / Portable, 11 языков) |

---

## Ключевые возможности

- **Единое ядро STORM CORE и STORM COMPILER**: режимы `0..3` (от интерпретатора до Turbo Native JIT) с кодогенерацией `x64` и `ARM64` W^X, выравниванием по 64-байтным кэш-линиям, диспетчеризацией `CPUID`, `AVX2` / `SSE2` / `ARM64 NEON`, кэшем L1 `O(1)`, картой самомодифицирующегося кода и слиянием `DJNZ`/`LDIR`/`LDDR`.
- **Мгновенный запуск без ручной настройки BIOS**: 58 встроенных системных прошивок прямо внутри ядра с возможностью переопределения пользовательскими файлами в папке `bios/`.
- **Графика, Vulkan, шейдеры и драйверы**: Vulkan 1.1, OpenGL ES 3.2, `librashader` (`.slang` / `.slangp` / `.glsl` / `.glslp`), менеджер драйверов ARM Mali PanVK (`malisx2`) и Qualcomm Adreno Turnip (`libadrenotools` с изоляцией `.so` в `filesDir/vulkan_drivers`) и подсказки производительности ADPF (API >= 34).
- **30+ 3D-скинов, безелы и матричные клавиатуры**: 30+ процедурных 3D-корпусов, 30 студийных безелов с импортом PNG/WebP, интерактивная матричная клавиатура ZX, кассетная дека (`Tape Deck`), автовыбор протокола джойстика (база из 145+ игр: Kempston, Sinclair, Cursor, `QAOP + Space`) и автостарт лент, TR-DOS, SAM `BOOT` и Sinclair QL `F1`.
- **Быстрые сохранения (Quick Save/Load), перемотка и звук**: слоты сохранений, быстрое сохранение/загрузка (`F5` / `F8`), перемотка (Rewind), вывод аудио через Google Oboe, переиспользование буфера аудио при Run-Ahead и кэшированная двухступенчатая стереопанорама.
- **Единая папка данных `/storage/emulated/0/STORM SPECTRUM/` (E317)**: автоматическое создание 13 стандартных подпапок (`bios`, `saves`, `states`, `cheats`, `covers`, `screenshots`, `shaders`, `bezels`, `roms`, `logs`, `settings`, `drivers`, `cache`) и безопасная односторонняя миграция старых каталогов.
- **RetroAchievements, Netplay, каталог STORM GAMES WORLD и 12 языков**: достижения Softcore / Hardcore 2x (`rcheevos`), сетевой транспорт (Local Loopback / TCP LAN / Relay), 9 тем, 13 акцентов, двойное зеркало обновлений и полная локализация на 12 языков без горизонтальной прокрутки в настройках.

---

## Инструкция по использованию и горячие клавиши

### Быстрый старт (Android и Windows)

1. Запустите **STORM SPECTRUM** и добавьте папку с играми в **«Настройки -> Библиотека, обложки и бейджи -> Папки с ROM»** (на Android файлы также автоматически подхватываются из `/storage/emulated/0/STORM SPECTRUM/roms/`).
2. Для игр с клавиатурным вводом откройте интерактивную матричную клавиатуру прямо из игрового оверлея или используйте физическую клавиатуру Windows.
3. Выберите протокол джойстика (`Авто (Умная БД)`, Kempston, Sinclair, Cursor, `QAOP + Space`) в настройках игры или в меню паузы.
4. Настройте индивидуальные 3D-скины, безелы и шейдеры RetroArch отдельно для каждой из 10 платформ.

### Горячие клавиши (Windows)

- **Управление**: Стрелки / `WASD` (джойстик), `Z` / `J` / `X` / `K` / `Space` (огонь / клавиши), поддержка геймпадов **XInput** и прямой ввод клавиатуры ZX
- **`Ctrl+K`** - Быстрый поиск и запуск игры
- **`Esc`** - Открыть / закрыть меню паузы
- **`F5` / `F8`** - Быстрое сохранение / Быстрая загрузка
- **`R`** - Перемотка времени назад (Rewind)
- **`F11`** - Полноэкранный режим
- **`F12`** - Сохранить скриншот в PNG

---

## Сборка из исходного кода

### Требования

- **Android**: JDK 21, Android SDK Platform 36 (`compileSdk = 36`, `minSdk = 26`), Android NDK `28.0.13004108`, CMake `3.22.1+`, Ninja.
- **Windows x64**: Visual Studio 2022 / Insiders (MSVC), Windows SDK 10.0, CMake, Ninja, `.NET 10 SDK`.

### Команды сборки

```bash
git clone https://github.com/ReiKatari/STORM_SPECTRUM.git
cd STORM_SPECTRUM

# 1. Нативное ядро (Windows x64, низконагруженная сборка)
cmake -S core -B core/build_win -G Ninja -DCMAKE_BUILD_TYPE=Release
cmake --build core/build_win --parallel 4
./core/build_win/core_smoke_test.exe

# 2. Клиент Windows x64 (.NET 10 + Avalonia UI)
dotnet publish windows/src/StormSpectrum.Desktop/StormSpectrum.Desktop.csproj -c Release -r win-x64 --self-contained true -m:2 /nr:false

# 3. Релизная сборка Android APK (низконагруженная сборка)
./gradlew :app:assembleRelease --max-workers=2 -Dorg.gradle.priority=low
```

Готовые артефакты релиза сохраняются в папку `releases/` (`STORM_SPECTRUM_1.11.15.apk`, `STORM_SPECTRUM_1.11.15_Windows.zip`, `STORM_SPECTRUM_1.11.15_Setup.exe`).

---

## Благодарности и открытые проекты (Credits)

Проект **STORM SPECTRUM** создан благодаря ценному вкладу тестировщиков и выдающейся работе авторов открытых проектов:

- **[master1274 (4PDA)](https://4pda.to/forum/index.php?showuser=5042804)** - особая благодарность за тестирование, подробные отчёты об ошибках и предложения по улучшению интерфейса и производительности.
- **[Fuse и libspectrum](https://fuse-emulator.sourceforge.net/)** (**Philip Kendall** и участники проекта) - ядро эмуляции **Sinclair ZX Spectrum** (`16K..+3e`, `Timex`, `SE`), **Pentagon** (`128K/512K/1024K`) и **Scorpion ZS-256** (`GPL-2.0-or-later`).
- **[EightyOne](https://github.com/libretro/libretro-81)** (**Michael D. Wynne** и участники `libretro-81`) - ядро эмуляции **Sinclair ZX80**, **Sinclair ZX81** (`Timex TS1500`, `WRX Hi-Res`) и **Jupiter Ace** (`GPL-2.0-or-later`).
- **[SimCoupe](https://github.com/simonowen/simcoupe)** (**Simon Owen**), **SAASound** (**Dave Hooper**) и **reSID** (**Dag Lem**) - ядро эмуляции **MGT SAM Coupe** со стереозвуком `SAA 1099` и расширением `SID` (`GPL-2.0-or-later` / `BSD-3-Clause`).
- **[sQLux](https://github.com/SinclairQL/sQLux)** (**Graeme Gregory** и участники `UQLX`) - ядро эмуляции **Sinclair QL** (`68008`, `Minerva 1.98a1`, `Toolkit II`, `.mdv`).
- **[RetroAchievements / rcheevos](https://github.com/RetroAchievements/rcheevos)** (**Jamiras** и сообщество RetroAchievements) - официальная C-библиотека хеширования ROM, живого исполнения достижений, таблиц лидеров и проверки режима **Hardcore** (`MIT`).
- **[librashader](https://github.com/SnowflakePowered/librashader)** (**Ronny Chan / SnowflakePowered**) - кросс-API движок шейдеров RetroArch `.slangp` для OpenGL ES 3 и Vulkan (`MPL-2.0`).
- **[Google Oboe](https://github.com/google/oboe)** - библиотека низколатентного вывода аудио AAudio / OpenSL ES для Android (`Apache-2.0`).
- **[libadrenotools](https://github.com/bylaws/libadrenotools)** (**Bylaws**) - загрузчик пользовательских драйверов Vulkan для Qualcomm Adreno и ARM Mali PanVK (`BSD-2-Clause`).
- **[WatermelonDS](https://github.com/SapphireRhodonite/WatermelonDS)** (**SapphireRhodonite**) - референс визуальной дизайн-системы, структуры настроек, меню паузы, процедурных 3D-скинов и двойного зеркала обновлений.
- **[Avalonia UI](https://avaloniaui.net/)**, **[SkiaSharp](https://github.com/mono/SkiaSharp)**, **Jetpack Compose**, **Coil**, **zlib**, **bzip2** и **[Libretro Thumbnails](https://github.com/libretro-thumbnails)** - UI-фреймворки, рендеринг, архивы и база обложек игр.

---

## Лицензия, конфиденциальность и информация о бесплатности

- **Полная бесплатность:** **STORM SPECTRUM** полностью бесплатен и распространяется с открытым исходным кодом (`GPL-2.0+` / `MPL-2.0`) - без рекламы, без встроенных покупок, без подписок и без телеметрии.
- **Лицензия проекта:** [LICENSE](LICENSE).
- **Политика конфиденциальности:** [PRIVACY_POLICY.md](PRIVACY_POLICY.md) (ноль телеметрии; сохраняются только локальные файлы пользователя и токен RetroAchievements при явном входе).
- **Лицензии сторонних компонентов:** [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md) (полный перечень лицензий, версий и исходных репозиториев Fuse, EightyOne, SimCoupe, sQLux, rcheevos, librashader, Oboe, Avalonia UI, SkiaSharp и системных ROM).
- **Официальная страница:** [stormgamesworld.ru](https://stormgamesworld.ru/programs?repo=STORM_SPECTRUM).
