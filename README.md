<p align="center">
  <img src="logo.png" width="220" alt="STORM SPECTRUM Logo" />
</p>

<h1 align="center">STORM SPECTRUM</h1>

<p align="center">
  <strong>Флагманский кроссплатформенный эмулятор Sinclair ZX Spectrum, ZX Spectrum Next, Pentagon 128/512/1024, Scorpion ZS-256, ATM Turbo, ZX80, ZX81, Sinclair QL, MGT SAM Coupe и Jupiter Ace для Android и Windows x64 (единое ядро STORM CORE + STORM COMPILER JIT x64/ARM64 + Vulkan 1.1 + RetroArch librashader + 30+ 3D-корпусов и студийных безелов + матричная клавиатура + интерфейс STORM DS Watermelon / AuroraFluid)</strong><br />
  Версия <code>1.11.12</code> | Платформы: <code>Android (arm64-v8a, armeabi-v7a, x86_64)</code> и <code>Windows x64</code>
</p>

<p align="center">
  <a href="https://github.com/ReiKatari/STORM_SPECTRUM">GitHub Repository</a> -
  <a href="https://github.com/ReiKatari/STORM_SPECTRUM/releases/tag/1.11.12">Релиз STORM SPECTRUM 1.11.12</a> -
  <a href="https://stormgamesworld.ru/programs?repo=STORM_SPECTRUM">Страница на STORM GAMES WORLD</a> -
  <a href="PRIVACY_POLICY.md">Политика конфиденциальности (Privacy Policy)</a> -
  <a href="THIRD_PARTY_LICENSES.md">Лицензии и компоненты (Third-Party Licenses)</a>
</p>

---

## О проекте

**STORM SPECTRUM** - это современный 100% бесплатный эмулятор с открытым исходным кодом (`GPL-2.0+` / `MPL-2.0`, без рекламы, без платных подписок и без телеметрии) для всего семейства компьютеров **Sinclair** и советских/европейских ZX-совместимых машин для **Android 8.0+ (API 26+)** и **Windows 10/11 (x64)**.

Проект выполнен в фирменном визуальном стиле экосистемы **STORM** (единая дизайн-система **Watermelon** на Android и **AuroraFluid** на Windows по стандарту **STORM DS**), объединяет 10 аппаратных платформ внутри единого оптимизированного ядра **STORM CORE** с динамическим ускорителем **STORM COMPILER** (`x64` и `ARM64` W^X JIT), **58 встроенными системными прошивками**, **30+ процедурными 3D-корпусами и студийными безелами**, **интерактивной матричной клавиатурой**, **кассетной декой**, **менеджером драйверов ARM Mali PanVK и Adreno**, **RetroAchievements** и каталогом **STORM GAMES WORLD**.

---

## Поддерживаемые системы и модификации (10 систем)

| # | Система | Модели и варианты | Встроенный движок |
| --- | --- | --- | --- |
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

## Ключевые особенности

- **Единое ядро STORM CORE и STORM COMPILER**: режимы `0..3` (от интерпретатора до Turbo Native JIT) с нативной кодогенерацией `x64` (`VirtualAlloc`) и `ARM64` (`mmap`/`mprotect` W^X), выравниванием по 64-байтным кэш-линиям, диспетчеризацией `CPUID` и SIMD-помощниками `ARM64 NEON`, кэшем блоков L1 `O(1)`, таблицей быстрых страниц `4KB`, картой самомодифицирующегося кода и слиянием суперинструкций `DJNZ`/`LDIR`/`LDDR`.
- **Мгновенный запуск без настройки**: `58` встроенных системных прошивок прямо в бинарнике с возможностью переопределения из папки `BIOS/`.
- **3D-скины, студийные безелы и матричные клавиатуры**: `30+` процедурных 3D-корпусов и `30` безелов (с автоподстройкой и импортом PNG/WebP), интерактивная матричная клавиатура, кассетная дека (`Tape Deck`), проброс физической клавиатуры Windows и студия своих кнопок (`Magic`-стиль).
- **Умная автозагрузка и профили ввода**: база из 145+ игр и сканер портов ввода (Kempston, Sinclair, Cursor, `QAOP + Space`), автостарт лент, дисков TR-DOS/BetaDisk, `.dsk`, SAM `BOOT` и Sinclair QL `F1`.
- **Графика, драйверы и звук**: **Vulkan 1.1**, **OpenGL ES 3.2**, **librashader** (`.slang` / `.slangp` / `.glsl` / `.glslp`), менеджер драйверов **ARM Mali PanVK (`malisx2`) + Qualcomm Adreno / Turnip**, вывод звука через **Google Oboe**, двухступенчатая стереопанорама с кэшированными коэффициентами фильтров и подсказки производительности **ADPF** (API >= 34).
- **STORM GAMES WORLD, RetroAchievements и 12 языков**: полный каталог всех 10 платформ, достижения Softcore/Hardcore 2x, автообновление с двух зеркал (`GitHub` + `STORM GAMES WORLD`), 9 тем, 13 акцентов и 12 языков локализации.

---

## Что нового в версии 1.11.12

- **Обновление качества блока 24 (316 правил)**: полностью убрана горизонтальная прокрутка списков и панелей настроек (переход на `FlowRow` и `WrapPanel`), ограничено переполнение строк в карточках и таблицах, добавлены тесты геометрии оверлея и паритета SIMD/скалярных ядер.
- **Ускорение ядра и звука**: добавлено выравнивание `STORM COMPILER` по 64-байтным кэш-линиям, диспетчеризация `CPUID`, функции `ARM64 NEON`, модуль **ADPF** для Android, переиспользование буфера аудио при Run-Ahead и кэширование коэффициентов стереопанорамы.
- **Унификация текстов на 12 языках**: очищены сокращения и лишние слова в русских строках интерфейса (`SpectrumLocalization.cs` и `values-b+ru`).

---

## Инструкция по использованию и горячие клавиши

### Быстрый старт (Android и Windows)
1. Запустите **STORM SPECTRUM** и добавьте папку с играми в **«Настройки -> Библиотека, обложки и бейджи -> Папки с ROM»** (или откройте отдельный файл `.tap`, `.tzx`, `.sna`, `.z80`, `.szx`, `.trd`, `.scl`, `.dsk`, `.mdv`, `.p`, `.ace`, `.zip`, `.7z`).
2. Для игр с клавиатурой раскройте интерактивную матричную клавиатуру прямо из игрового оверлея или используйте физическую клавиатуру Windows.
3. Выберите протокол джойстика (`Авто (Умная БД)`, Kempston, Sinclair, Cursor, `QAOP + Space`) в настройках игры или меню паузы.
4. Настройте индивидуальные 3D-скины, безелы и шейдеры RetroArch отдельно для каждой из 10 систем.

### Горячие клавиши (Windows)
- **Управление**: Стрелки / `WASD` (джойстик), `Z` / `J` / `X` / `K` / `Space` (огонь / клавиши), полная поддержка геймпадов **XInput** и прямой ввод физической клавиатуры ZX.
- **`Ctrl+K`** - Быстрый поиск и запуск игры
- **`Esc`** - Открыть / закрыть меню паузы
- **`F5` / `F8`** - Быстрое сохранение / Быстрая загрузка
- **`R`** - Перемотка времени назад (Rewind)
- **`F11`** - Полноэкранный режим
- **`F12`** - Сохранить скриншот в PNG

---

## Сборка из исходного кода

### Требования (Android)
- **JDK**: 21
- **Android SDK**: Platform 36 (`compileSdk = 36`, `minSdk = 26`)
- **Android NDK**: `28.0.13004108`
- **CMake**: `3.22.1+` + **Ninja**

### Требования (Windows x64)
- **Visual Studio 2022 / Insiders (MSVC)** + **CMake** + **Ninja** + **Windows SDK 10.0**
- **.NET 10 SDK** (`10.0+`)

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

Готовые артефакты релиза сохраняются в папку `releases/`:
- `releases/STORM_SPECTRUM_1.11.12.apk`
- `releases/STORM_SPECTRUM_1.11.12_Windows.zip`
- `releases/STORM_SPECTRUM_1.11.12_Setup.exe`

---

## Благодарности и открытые проекты (Credits)

Проект **STORM SPECTRUM** создан благодаря ценному вкладу тестировщиков и выдающейся работе авторов открытых проектов:

- **[master1274 (4PDA)](https://4pda.to/forum/index.php?showuser=5042804)** - особая благодарность за тестирование, подробные отчёты об ошибках и предложения по улучшению интерфейса и производительности экосистемы STORM.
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

## Лицензия, конфиденциальность и раскрытие монетизации

- **Монетизация:** STORM SPECTRUM полностью бесплатен и распространяется с открытым исходным кодом (`GPL-2.0+` / `MPL-2.0`) без платных версий, встроенных покупок, подписок, рекламы и телеметрии.
- **Политика конфиденциальности:** [PRIVACY_POLICY.md](PRIVACY_POLICY.md) (ноль телеметрии, хранение только локальных файлов и токена RA при явном входе).
- **Сторонние лицензии:** [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md) (полный перечень лицензий, версий и исходных репозиториев Fuse, EightyOne, SimCoupe, sQLux, rcheevos, librashader, Oboe, Avalonia UI, SkiaSharp и системных ROM).
