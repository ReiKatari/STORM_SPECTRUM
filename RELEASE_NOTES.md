# STORM SPECTRUM 1.2.0

## Русский
- **Единое ядро STORM CORE:** таблица цветов RGB565 LUT, нулевые аллокации кадров, сжатие перемотки XOR-RLE, быстрый апскейлер и быстрые сохранения с проверкой CRC32.
- **Ускоренный STORM COMPILER (`x64` и `ARM64` JIT):** кэш блоков L1 `O(1)`, плоская арена IR-инструкций и ускорение JIT в `2.37x` со 100% побитовым паритетом с интерпретатором.
- **Главный экран STORM DS и оптимизация библиотеки:** обновлённая стартовая компоновка, фильтры и сортировка игр, быстрое продолжение и удаление дублирующей кнопки вида из верхней панели.
- **Дедупликация настроек и единая терминология (`11` языков):** убраны дубликаты профилей систем и скинов в настройках Android и Windows, а все упоминания унифицированы до `STORM CORE` и `STORM COMPILER`.

## English
- **Unified STORM CORE Engine:** RGB565 LUT color conversion, zero-allocation frame pipeline, XOR-RLE rewind compression, fast upscaler, and CRC32-verified savestates.
- **Supercharged STORM COMPILER (`x64` & `ARM64` Native JIT):** `O(1)` L1 block cache, flat IR arena, and `2.37x` JIT speedup with 100% bit-exact parity against the cycle-accurate interpreter.
- **STORM DS Home Screen & Cleaner Top Bar:** refreshed home layout, library sort chips, quick resume (`Continue`), and removal of the duplicate top-bar view toggle button.
- **Deduplicated Settings & 11-Language Brand Parity:** consolidated per-system skin/profile rows and unified all `STORM CORE` and `STORM COMPILER` strings across all 11 languages on Android and Windows.

## Deutsch
- **Vereinheitlichter STORM CORE:** RGB565-LUT-Farbkonvertierung, Frame-Pipeline ohne Allokationen, XOR-RLE-Rücklaufkomprimierung, schneller Upscaler und CRC32-Speicherstände.
- **Beschleunigter STORM COMPILER (`x64` & `ARM64` JIT):** `O(1)`-L1-Cache, flache IR-Arena und `2.37x` JIT-Geschwindigkeit bei 100% bitgenauer Parität.
- **STORM DS-Startbildschirm & bereinigte Einstellungen:** doppelter Ansichts-Button in der oberen Leiste entfernt, Systemprofile/Skins dedupliziert und `STORM CORE` / `STORM COMPILER` in 11 Sprachen vereinheitlicht.

## Français
- **Cœur unifié STORM CORE :** table RGB565 LUT, pipeline vidéo sans allocation, compression de rembobinage XOR-RLE, mise à l'échelle rapide et sauvegardes vérifiées CRC32.
- **STORM COMPILER accéléré (`x64` & `ARM64` JIT) :** cache L1 `O(1)`, arène IR plate et gain de vitesse JIT `2.37x` avec parité bit à bit à 100%.
- **Écran d'accueil STORM DS et paramètres dédupliqués :** suppression du bouton de vue en double dans la barre supérieure, regroupement des profils système et harmonisation `STORM CORE` / `STORM COMPILER` sur 11 langues.

## Español
- **Núcleo unificado STORM CORE:** tabla de color RGB565 LUT, pipeline de fotogramas sin asignaciones, compresión de rebobinado XOR-RLE, escalador rápido y guardados verificados con CRC32.
- **STORM COMPILER mejorado (`x64` y `ARM64` JIT):** caché L1 `O(1)`, arena IR plana y aceleración JIT de `2.37x` con paridad bit a bit del 100%.
- **Pantalla inicial STORM DS y ajustes sin duplicados:** eliminado el botón de vista duplicado en la barra superior, consolidados los perfiles/carcasas por sistema y unificados `STORM CORE` y `STORM COMPILER` en 11 idiomas.

## Italiano
- **Core unificato STORM CORE:** tabella colori RGB565 LUT, pipeline frame zero-alloc, compressione riavvolgimento XOR-RLE, upscaler veloce e salvataggi con verifica CRC32.
- **STORM COMPILER potenziato (`x64` e `ARM64` JIT):** cache L1 `O(1)`, arena IR piatta e accelerazione JIT `2.37x` con parità bit-a-bit al 100%.
- **Schermata home STORM DS e impostazioni deduplicate:** rimosso il pulsante vista duplicato nella barra superiore, consolidati profili/skin per sistema e uniformati `STORM CORE` e `STORM COMPILER` in 11 lingue.

## Português (Brasil)
- **Núcleo unificado STORM CORE:** tabela RGB565 LUT, pipeline de quadros sem alocações, compressão de retrocesso XOR-RLE, upscaler rápido e savestates com CRC32.
- **STORM COMPILER turbinado (`x64` e `ARM64` JIT):** cache L1 `O(1)`, arena IR plana e ganho de `2.37x` no JIT com paridade bit a bit de 100%.
- **Tela inicial STORM DS e configurações sem duplicatas:** remoção do botão de visualização duplicado na barra superior, perfis/skins por sistema unificados e padronização de `STORM CORE` e `STORM COMPILER` em 11 idiomas.

## 日本語
- **統合コア STORM CORE:** RGB565 LUT カラー変換、ゼロアロケーションフレーム処理、XOR-RLE 巻き戻し圧縮、高速アップスケーラー、CRC32 検証付きステートセーブを実装。
- **高速化 STORM COMPILER (`x64` / `ARM64` JIT):** `O(1)` L1 ブロックキャッシュとフラット IR アリーナにより、100% ビット完全一致のまま JIT 速度を `2.37x` 高速化。
- **STORM DS ホーム画面と設定の重複解消:** 上部バーの重複表示切替ボタンを削除し、機種別スキン設定を統合、全 11 言語で `STORM CORE` と `STORM COMPILER` 表記を統一しました。

## 简体中文
- **统一高效核心 STORM CORE:** 集成 RGB565 色彩查找表、零分配帧管线、XOR-RLE 倒带压缩、快速画面放大与 CRC32 校验即时存档。
- **性能跃升的 STORM COMPILER (`x64` / `ARM64` 原生 JIT):** `O(1)` L1 块缓存与扁平 IR 内存池，在 100% 逐比特精确一致下实现 `2.37x` JIT 加速。
- **STORM DS 主界面与设置去重:** 移除顶部栏重复的视图切换按钮，整合按主机区分的外观/配置项，并在全部 11 种语言中统一 `STORM CORE` 与 `STORM COMPILER` 品牌标识。

## 한국어
- **통합 코어 STORM CORE:** RGB565 LUT 색상 변환, 무할당 프레임 파이프라인, XOR-RLE 되감기 압축, 고속 업스케일러 및 CRC32 검증 세이브스테이트를 적용했습니다.
- **초고속 STORM COMPILER (`x64` / `ARM64` JIT):** `O(1)` L1 블록 캐시와 플랫 IR 아레나를 통해 100% 비트 단위 일치성을 유지하며 JIT 속도를 `2.37x` 향상했습니다.
- **STORM DS 홈 화면 및 설정 중복 제거:** 상단 바의 중복 보기 전환 버튼을 제거하고 시스템별 스킨 설정을 통합했으며, 11개 언어 전체에서 `STORM CORE` 및 `STORM COMPILER` 표기를 통일했습니다.

## हिन्दी
- **एकीकृत STORM CORE इंजन:** RGB565 LUT रंग रूपांतरण, शून्य-आवंटन फ़्रेम पाइपलाइन, XOR-RLE रिवाइंड संपीड़न, तेज़ अपस्केलर और CRC32-सत्यापित सेवस्टेट।
- **उन्नत STORM COMPILER (`x64` और `ARM64` JIT):** `O(1)` L1 ब्लॉक कैश और फ़्लैट IR एरिना के साथ 100% बिट-सटीक समानता पर `2.37x` JIT गति।
- **STORM DS होम स्क्रीन और डुप्लिकेट-मुक्त सेटिंग्स:** शीर्ष बार से डुप्लिकेट दृश्य बटन हटाया गया, प्रति-सिस्टम स्किन/प्रोफ़ाइल एकीकृत किए गए, और सभी 11 भाषाओं में `STORM CORE` तथा `STORM COMPILER` मानकीकृत किए गए।

---

# STORM SPECTRUM 1.1.0

## Русский
- **Единый интерфейс 1:1 с STORM DS (Android и Windows):** внедрены `StormDsDialogScaffold` (`85%` высоты, фон `0.82f`), чистая нижняя панель `StormBottomBackBar`, встроенные ползунки `StormDsSeekBarPreferenceCard`, обновлённое меню паузы и канонический порядок вкладок в боковой панели Windows (`NavRailView`) и заголовке Android.
- **Интеграция RetroAchievements:** экран диагностики подключения, просмотр наборов и таблиц рекордов в карточке игры, защита режима Hardcore (блокировка загрузки слотов, перемотки и POKE-читов), Rich Presence и синхронизация офлайн-очереди.
- **Исправления каталога STORM GAMES WORLD и обновлений:** улучшенное сопоставление версий и переводов, фильтрация модов/переводов и стабильное двухзеркальное обновление (`GitHub` + `STORM GAMES WORLD`) до `1.1.0`.
- **100% паритет 11 языков (`en`, `ru`, `de`, `fr`, `es`, `it`, `pt-BR`, `ja`, `zh-Hans`, `ko`, `hi`):** добавлена полная поддержка хинди (`हिन्दी`) и синхронизированы все ресурсы Android XML, Windows `SpectrumLoc` и установщика.

## English
- **1:1 STORM DS Redesign Across Android & Windows:** unified `StormDsDialogScaffold` (`85%` height, `0.82f` scrim), `StormBottomBackBar(showDivider = false)`, inline `StormDsSeekBarPreferenceCard` sliders, refreshed pause/settings/details screens, and canonical Windows `NavRailView` / Android `TopAppBar` ordering.
- **Full RetroAchievements UI:** live server diagnostics, per-game achievement & leaderboard browser, Hardcore mode guardrails (disables savestate load, rewind, POKEs & RAM finder), Rich Presence, and offline sync queue.
- **STORM GAMES WORLD & Updater Improvements:** accurate game/translation version matching, mod/translation badges, and `1.1.0` dual-mirror auto-updates (`GitHub` + `STORM GAMES WORLD`).
- **Complete 11-Language Parity (`en`, `ru`, `de`, `fr`, `es`, `it`, `pt-BR`, `ja`, `zh-Hans`, `ko`, `hi`):** full Hindi (`हिन्दी`) localization and 100% key parity across Android XML, Windows `SpectrumLoc`, and the `840x580` installer.

## Deutsch
- **1:1 STORM-DS-Design für Android & Windows:** einheitliche `StormDsDialogScaffold`-Dialoge (`85%` Höhe, `0.82f` Abdunklung), `StormBottomBackBar`, integrierte Regler sowie kanonische Tab-Reihenfolge in `NavRailView` und `TopAppBar`.
- **Vollständige RetroAchievements-Oberfläche:** Verbindungsdiagnose, Bestenlisten, Hardcore-Schutz (sperrt Laden, Rücklauf & POKEs), Rich Presence und Offline-Warteschlange.
- **SGW-Katalog & 11-Sprachen-Parität:** präzisere Versions- und Mod-Erkennung, Dual-Mirror-Updates auf `1.1.0` sowie vollständige Übersetzung in alle 11 Sprachen inklusive Hindi (`hi`).

## Français
- **Refonte 1:1 STORM DS sur Android et Windows :** fenêtres `StormDsDialogScaffold` (`85%` hauteur, voile `0.82f`), `StormBottomBackBar`, curseurs intégrés et ordre canonique des onglets `NavRailView` / `TopAppBar`.
- **Interface complète RetroAchievements :** diagnostic serveur, classements, protection Hardcore (blocage du chargement, rembobinage et POKEs), présence enrichie et synchronisation hors ligne.
- **Catalogue SGW et parité 11 langues :** correspondance de versions et badges de mods améliorés, mises à jour double miroir `1.1.0` et traduction complète en 11 langues dont l'hindi (`hi`).

## Español
- **Rediseño 1:1 STORM DS en Android y Windows:** diálogos `StormDsDialogScaffold` (`85%` altura, fondo `0.82f`), `StormBottomBackBar`, controles integrados y orden canónico en `NavRailView` y `TopAppBar`.
- **Interfaz completa de RetroAchievements:** diagnóstico de conexión, marcadores, protección Hardcore (bloquea carga, rebobinado y POKEs), Rich Presence y cola sin conexión.
- **Catálogo SGW y paridad en 11 idiomas:** mejor detección de versiones y traducciones, actualizaciones duales `1.1.0` y traducción completa en los 11 idiomas incluido hindi (`hi`).

## Italiano
- **Redesign 1:1 STORM DS su Android e Windows:** finestre `StormDsDialogScaffold` (`85%` altezza, sfondo `0.82f`), `StormBottomBackBar`, cursori integrati e ordine canonico in `NavRailView` e `TopAppBar`.
- **Interfaccia completa RetroAchievements:** diagnostica connessione, classifiche, protezione Hardcore (blocca caricamento, riavvolgimento e POKE), Rich Presence e coda offline.
- **Catalogo SGW e parità in 11 lingue:** migliore abbinamento versioni/mod, aggiornamenti doppio mirror `1.1.0` e traduzione completa in tutte le 11 lingue incluso l'hindi (`hi`).

## Português (Brasil)
- **Redesign 1:1 STORM DS no Android e Windows:** diálogos `StormDsDialogScaffold` (`85%` altura, fundo `0.82f`), `StormBottomBackBar`, controles integrados e ordem canônica em `NavRailView` e `TopAppBar`.
- **Interface completa do RetroAchievements:** diagnóstico de conexão, placares, proteção Hardcore (bloqueia carregamento, retrocesso e POKEs), Rich Presence e fila offline.
- **Catálogo SGW e paridade em 11 idiomas:** correspondência de versões e emblemas aprimorados, atualizações duplas `1.1.0` e tradução completa nos 11 idiomas incluindo hindi (`hi`).

## 日本語
- **Android と Windows における 1:1 STORM DS リデザイン:** `StormDsDialogScaffold` (高さ `85%`、背景 `0.82f`)、`StormBottomBackBar`、インラインスライダー、`NavRailView` と `TopAppBar` の統一タブ順序を導入。
- **RetroAchievements フル UI 対応:** サーバー診断、ランキング、ハードコア保護 (ステートロード・巻き戻し・POKE 制限)、リッチプレゼンス、オフライン同期キューを搭載。
- **SGW カタログ改善と 11 言語完全統一:** バージョン照合と翻訳/Mod バッジの精度向上、`1.1.0` デュアルミラー更新、ヒンディー語 (`hi`) を含む 11 言語 100% 対応。

## 简体中文
- **Android 与 Windows 1:1 复刻 STORM DS 设计:** 全面采用 `StormDsDialogScaffold` (`85%` 高度、`0.82f` 遮罩)、`StormBottomBackBar`、内联滑块以及统一的 `NavRailView` / `TopAppBar` 标签顺序。
- **完整 RetroAchievements 界面:** 服务器连通性诊断、排行榜、硬核模式保护 (禁用读档、倒带与 POKE 金手指)、丰富状态与离线队列同步。
- **SGW 目录修复与 11 语言 100% 对齐:** 优化版本与汉化/Mod 识别、`1.1.0` 双镜像更新，并新增完整印地语 (`hi`) 支持。

## 한국어
- **Android 및 Windows 1:1 STORM DS 리디자인:** `StormDsDialogScaffold` (`85%` 높이, `0.82f` 배경), `StormBottomBackBar`, 인라인 슬라이더 및 표준 `NavRailView` / `TopAppBar` 탭 순서를 적용했습니다.
- **완전한 RetroAchievements UI:** 서버 연결 진단, 리더보드, 하드코어 보호 (불러오기, 되감기, POKE 차단), 리치 프레즌스 및 오프라인 동기화 대기열을 지원합니다.
- **SGW 카탈로그 개선 및 11개 언어 100% 일치:** 버전 및 모드 매칭 개선, `1.1.0` 이중 미러 업데이트 및 힌디어 (`hi`)를 포함한 11개 언어 완벽 지원.

## हिन्दी
- **Android और Windows पर 1:1 STORM DS रीडिज़ाइन:** एकीकृत `StormDsDialogScaffold` (`85%` ऊँचाई, `0.82f` बैकड्रॉप), `StormBottomBackBar`, इनलाइन स्लाइडर और मानक `NavRailView` / `TopAppBar` क्रम लागू किया गया।
- **पूर्ण RetroAchievements UI:** सर्वर डायग्नोस्टिक्स, लीडरबोर्ड, हार्डकोर सुरक्षा (लोड, रिवाइंड और POKE प्रतिबंध), रिच प्रेज़ेंस और ऑफ़लाइन सिंक कतार।
- **SGW कैटलॉग सुधार और 11-भाषा समानता:** बेहतर संस्करण और मॉड मिलान, `1.1.0` दोहरे मिरर अपडेट और हिन्दी (`hi`) सहित सभी 11 भाषाओं में 100% अनुवाद।

---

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
