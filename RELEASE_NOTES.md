# STORM SPECTRUM 1.10.0

## Русский (RU)
- **Единые оверлеи, 3D-анимации и 8-осевой аркадный рычаг:** обновлена анимация утапливания крестовины во всех эмуляторах, добавлен анимированный 8-осевой рычаг для аркадных платформ, горячие клавиши скрываются по умолчанию в аккуратную 2-рядную панель с быстрой заменой и переменой местами стика и крестовины.
- **Стабильный Vulkan 1.0 и поворот экрана:** устранен ложный откат Vulkan на OpenGL при повороте в ландшафтный режим и добавлены безопасные фоллбэки Vulkan 1.0 для старых устройств.
- **Ядро, производительность и исправления:** убрана угловая кнопка перезапуска (перенесена в меню паузы перед Выходом), крестовина теперь корректно работает в REDEFINE KEYS, исправлены автозапуск Jupiter Ace и загрузка Sinclair QL.

## English (EN)
- **Unified Overlays, 3D Press Animations & 8-Way Arcade Lever:** upgraded inward-depress D-Pad animations across all emulators, added an animated 8-way arcade lever for arcade systems, and unified hotkeys into a hidden-by-default 2-row drawer with 1-tap D-Pad/Stick toggle and position swap.
- **Stable Vulkan 1.0 & Landscape Rotation:** eliminated false Vulkan-to-OpenGL fallbacks during landscape rotation and added safe Vulkan 1.0 fallbacks for older devices.
- **Core, Performance & Fixes:** moved the Reset button from the corner into Pause Menu before Exit, fixed D-Pad registration in REDEFINE KEYS, and fixed Jupiter Ace auto-launch and Sinclair QL loading.

## Español (ES)
- **STORM SPECTRUM 1.10.0:** Animaciones unificadas de cruceta hundida, palanca arcade de 8 direcciones, panel desplegable de 2 filas para teclas rapidas con intercambio de cruceta y stick, correccion de Vulkan 1.0 en horizontal y mejoras de rendimiento y estabilidad.

## Français (FR)
- **STORM SPECTRUM 1.10.0:** Animations unifiees de croix directionnelle, levier arcade 8 directions, tiroir de raccourcis sur 2 lignes masque par defaut avec permutation croix/stick, correctif Vulkan 1.0 en mode paysage et optimisations de performances.

## Deutsch (DE)
- **STORM SPECTRUM 1.10.0:** Einheitliche 3D-Steuerkreuz-Animationen, animierter 8-Wege-Arcade-Hebel, standardmaessig ausgeblendete 2-zeilige Hotkey-Leiste mit D-Pad/Stick-Tausch, Vulkan-1.0-Querformat-Fix sowie Leistungs- und Stabilitaetsverbesserungen.

## Italiano (IT)
- **STORM SPECTRUM 1.10.0:** Animazioni unificate del D-Pad, leva arcade a 8 direzioni, pannello tasti rapidi su 2 righe nascosto di default con scambio D-Pad/Stick, correzione Vulkan 1.0 in orizzontale e miglioramenti di prestazioni e stabilita.

## Português (PT-BR)
- **STORM SPECTRUM 1.10.0:** Animacoes unificadas do D-Pad, alavanca arcade de 8 direcoes, painel recolhivel de atalhos em 2 linhas com troca de posicao D-Pad/Stick, correcao do Vulkan 1.0 no modo paisagem e melhorias de desempenho e estabilidade.

## Bahasa Indonesia (ID)
- **STORM SPECTRUM 1.10.0:** Animasi D-Pad terpadu, tuas arkade 8 arah, panel tombol pintas 2 baris tersembunyi secara default dengan penukaran posisi D-Pad/Stick, perbaikan Vulkan 1.0 mode lanskap, serta peningkatan performa dan stabilitas.

## 日本語 (JA)
- **STORM SPECTRUM 1.10.0:** 全エミュレータ共通の十字キー押し込みアニメーション、8方向アーケードレバー、標準非表示の2段ホットキーパネル(十字キー/スティック切替・位置入替対応)、横画面Vulkan 1.0修正、パフォーマンスと安定性の向上を実施しました。

## 한국어 (KO)
- **STORM SPECTRUM 1.10.0:** 통합 십자키 눌림 애니메이션, 8방향 아케이드 레버, 기본 숨김 2줄 단축키 패널(십자키/스틱 전환 및 위치 교환 지원), 가로 화면 Vulkan 1.0 수정 및 성능/안정성 개선을 적용했습니다.

## 简体中文 (ZH-Hans)
- **STORM SPECTRUM 1.10.0:** 统一十字键下沉按压动画与8方向街机摇杆，新增默认隐藏的双行快捷键抽屉(支持十字键与摇杆切换及位置互换)，修复横屏 Vulkan 1.0 回退问题并全面优化核心性能与稳定性。

## हिन्दी (HI)
- **STORM SPECTRUM 1.10.0:** एकीकृत D-Pad एनिमेशन, 8-दिशा आर्केड लीवर, डिफॉल्ट रूप से छिपा हुआ 2-पंक्ति हॉटकी पैनल (D-Pad/स्टिक स्विच और स्थान अदला-बदली सहित), लैंडस्केप Vulkan 1.0 सुधार तथा प्रदर्शन और स्थिरता अनुकूलन शामिल हैं।

---

# STORM SPECTRUM 1.9.0

## Русский (RU)
- **Vulkan 1.0 и поддержка драйвера MaliSX2 0.7.0:** снижено минимальное требование Vulkan с 1.1 до 1.0 для старых устройств и внедрена полная поддержка драйвера `bmdhacks/malisx2` 0.7.0 (включая GPU Mali 5-го поколения и Android 9+).
- **Гибкая настройка управления и оверлеев:** расширены настройки оверлея (иконки, цветовые акценты, стили стиков и кнопок) и исправлено срабатывание анимации левого стика при нажатии на крестовину.
- **Оптимизация и исправления платформы:** добавлена кнопка быстрого перезапуска `Reset`, исправлена кнопка `TAPE` (открывается только магнитофон без меню паузы под ним), реализованы композитные и относительные спрайты ZX Spectrum Next и улучшено управление Jupiter Ace.

## English (EN)
- **Vulkan 1.0 & MaliSX2 0.7.0 Driver Support:** lowered minimum Vulkan requirement from 1.1 to 1.0 for older devices and integrated full `bmdhacks/malisx2` 0.7.0 driver support (including 5th-gen Mali GPUs and Android 9+).
- **Flexible Controls & Overlay Customization:** expanded touch overlay customization (icons, accent colors, stick and button styles) and fixed D-Pad presses triggering left stick animation.
- **Platform Optimizations & Fixes:** added a dedicated quick `Reset` button, fixed `TAPE` opening only the tape deck without Pause Menu underneath, implemented ZX Spectrum Next composite/relative sprites, and improved Jupiter Ace controls.

## Español (ES)
- **STORM SPECTRUM 1.9.0:** Soporte completo de Vulkan 1.0 y controlador `bmdhacks/malisx2` 0.7.0, personalizacion flexible de controles y superposiciones, ademas de mejoras de rendimiento y estabilidad de plataforma.

## Français (FR)
- **STORM SPECTRUM 1.9.0:** Prise en charge de Vulkan 1.0 et du pilote `bmdhacks/malisx2` 0.7.0, personnalisation avancee des commandes tactiles, ainsi que des optimisations de performances et correctifs de plateforme.

## Deutsch (DE)
- **STORM SPECTRUM 1.9.0:** Volle Vulkan-1.0-Unterstuetzung und `bmdhacks/malisx2` 0.7.0 Treiberintegration, flexible Overlay- und Steuerungsanpassung sowie Plattform-Optimierungen und Fehlerbehebungen.

## Italiano (IT)
- **STORM SPECTRUM 1.9.0:** Supporto completo Vulkan 1.0 e driver `bmdhacks/malisx2` 0.7.0, personalizzazione avanzata dei controlli e degli overlay, insieme a miglioramenti di prestazioni e stabilita.

## Português (PT-BR)
- **STORM SPECTRUM 1.9.0:** Suporte a Vulkan 1.0 e driver `bmdhacks/malisx2` 0.7.0, personalizacao flexivel de controles e overlays, alem de otimizacoes de desempenho e correcoes de plataforma.

## Bahasa Indonesia (ID)
- **STORM SPECTRUM 1.9.0:** Dukungan penuh Vulkan 1.0 dan driver `bmdhacks/malisx2` 0.7.0, kustomisasi kontrol dan overlay yang fleksibel, serta optimasi performa dan perbaikan platform.

## 日本語 (JA)
- **STORM SPECTRUM 1.9.0:** Vulkan 1.0対応および `bmdhacks/malisx2` 0.7.0 ドライバー統合、柔軟なオーバーレイ・操作カスタマイズ、プラットフォーム最適化と不具合修正を実施しました。

## 한국어 (KO)
- **STORM SPECTRUM 1.9.0:** Vulkan 1.0 지원 및 `bmdhacks/malisx2` 0.7.0 드라이버 통합, 유연한 오버레이 및 컨트롤 사용자 지정, 플랫폼 성능 최적화와 오류 수정을 적용했습니다.

## 简体中文 (ZH-Hans)
- **STORM SPECTRUM 1.9.0:** 完整支持 Vulkan 1.0 与 `bmdhacks/malisx2` 0.7.0 驱动，新增灵活的触控覆盖层与按键定制，并进行平台性能优化与问题修复。

## हिन्दी (HI)
- **STORM SPECTRUM 1.9.0:** Vulkan 1.0 और `bmdhacks/malisx2` 0.7.0 ड्राइवर समर्थन, लचीला कंट्रोल व ओवरले कस्टमाइजेशन, तथा प्लेटफॉर्म प्रदर्शन अनुकूलन और बग सुधार शामिल किए गए हैं।

---

# STORM SPECTRUM 1.8.1

## Русский (RU)
- **Обложки игр (Android и Windows):** исправлена кодировка пробелов (`%20`) в URL `thumbnails.libretro.com`, подключен встроенный индекс `boxart_index/zx.txt` на Windows, а на Android добавлены онлайн-индекс Libretro и финальный резервный поиск обложек из STORM GAMES WORLD (`coverUrl`).
- **Автораспаковка встроенных BIOS-файлов (59 ПЗУ):** добавлено автоматическое копирование всех 59 встроенных ROM-файлов из `assets/bios/` в рабочий каталог `bios` при запуске на Android и Windows с автоподключением `BiosDir` (без перезаписи пользовательских файлов).
- **Унификация интерфейса и бейджей:** бейдж `RetroAchievements` на карточках заменен на компактный `RA`, устаревшие названия LCD-шейдера очищены на `STORM LCD`, а заголовки разделов шейдеров (`RetroArch Shaders` / `Галерея шейдеров`) приведены к единому виду.
- **Фильтры STORM GAMES WORLD:** подтвержден и закреплен приоритет фильтра `Все` / `All` первым элементом и активным по умолчанию при открытии каталога.

## English (EN)
- **Cover Art & Boxart Fixes (Android + Windows):** fixed `%20` URL encoding for `thumbnails.libretro.com` repo paths on Windows, wired the bundled `boxart_index/zx.txt` index into Windows desktop builds and lookups, and added online Libretro tree fallback plus final STORM GAMES WORLD (`coverUrl`) fallback for local ROMs on Android.
- **Embedded BIOS Auto-Extraction (59 ROMs):** added startup auto-extraction of all 59 bundled firmware ROMs from `assets/bios/` into the runtime `bios` directory on both Android and Windows, automatically wiring `BiosDir` when empty while preserving custom user overrides.
- **UI Unification & Compact RA Badge:** replaced verbose `RetroAchievements` card badges with compact `RA`, scrubbed legacy LCD shader references to `STORM LCD`, and unified shader gallery/section titles (`RetroArch Shaders` / `Shader Gallery`).
- **STORM GAMES WORLD Default Filter:** verified `All` / `Все` remains first and selected by default across Android and Windows catalogs.

## Español (ES)
- **STORM SPECTRUM 1.8.1:** Correccion de URLs `%20` en `thumbnails.libretro.com`, indice `zx.txt` integrado en Windows, respaldo online de Libretro y portadas SGW en Android, extraccion automatica de los 59 BIOS integrados al inicio, insignia compacta `RA`, etiquetas `STORM LCD` y titulos unificados de shaders.

## Français (FR)
- **STORM SPECTRUM 1.8.1:** Correction de l'encodage `%20` pour `thumbnails.libretro.com`, index `zx.txt` integre sous Windows, secours Libretro en ligne et jaquettes SGW sur Android, extraction automatique des 59 fichiers BIOS au demarrage, badge compact `RA`, mentions `STORM LCD` et titres de shaders unifies.

## Deutsch (DE)
- **STORM SPECTRUM 1.8.1:** Korrektur der `%20`-URL-Kodierung fuer `thumbnails.libretro.com`, integrierter `zx.txt`-Cover-Index unter Windows, Online-Libretro- und SGW-Cover-Fallback auf Android, automatische Extraktion aller 59 BIOS-ROMs beim Start, kompaktes `RA`-Badge, `STORM LCD`-Bereinigung und vereinheitlichte Shader-Titel.

## Italiano (IT)
- **STORM SPECTRUM 1.8.1:** Correzione della codifica `%20` per `thumbnails.libretro.com`, indice `zx.txt` integrato su Windows, fallback Libretro online e copertine SGW su Android, estrazione automatica dei 59 BIOS integrati all'avvio, badge compatto `RA`, etichette `STORM LCD` e titoli shader unificati.

## Português (PT-BR)
- **STORM SPECTRUM 1.8.1:** Correcao da codificacao `%20` para `thumbnails.libretro.com`, indice `zx.txt` embutido no Windows, fallback online do Libretro e capas SGW no Android, extracao automatica dos 59 BIOS embutidos na inicializacao, selo compacto `RA`, rotulos `STORM LCD` e titulos de shaders unificados.

## Bahasa Indonesia (ID)
- **STORM SPECTRUM 1.8.1:** Perbaikan pengodean URL `%20` untuk `thumbnails.libretro.com`, indeks `zx.txt` bawaan di Windows, fallback Libretro daring dan sampul SGW di Android, ekstraksi otomatis 59 BIOS bawaan saat mulai, lencana ringkas `RA`, label `STORM LCD`, dan penyelarasan judul shader.

## 日本語 (JA)
- **STORM SPECTRUM 1.8.1:** `thumbnails.libretro.com` の `%20` エンコード修正、Windows 版への `zx.txt` カバー索引統合、Android 版のオンライン Libretro および SGW カバーフォールバック追加、起動時の内蔵 BIOS 59 ファイル自動展開、`RA` コンパクトバッジ化、`STORM LCD` 表記統一、シェーダー見出しの統一を行いました。

## 한국어 (KO)
- **STORM SPECTRUM 1.8.1:** `thumbnails.libretro.com` `%20` URL 인코딩 수정, Windows용 내장 `zx.txt` 커버 인덱스 적용, Android 온라인 Libretro 및 SGW 커버 폴백 추가, 시작 시 내장 BIOS 59종 자동 추출, 간결한 `RA` 배지, `STORM LCD` 표기 정리 및 셰이더 제목을 통일했습니다.

## 简体中文 (ZH-Hans)
- **STORM SPECTRUM 1.8.1:** 修复 Windows 端 `thumbnails.libretro.com` 的 `%20` URL 编码并内置 `zx.txt` 封面索引，为 Android 端增加在线 Libretro 与 SGW 封面回退，启动时自动释放全部 59 个内置 BIOS ROM，精简 `RA` 徽章并统一为 `STORM LCD` 与规范着色器标题。

## हिन्दी (HI)
- **STORM SPECTRUM 1.8.1:** Windows पर `thumbnails.libretro.com` के `%20` URL एन्कोडिंग सुधार और अंतर्निर्मित `zx.txt` इंडेक्स, Android पर ऑनलाइन Libretro और SGW कवर फ़ॉलबैक, स्टार्टअप पर सभी 59 अंतर्निर्मित BIOS ROM का स्वचालित निष्कर्षण, कॉम्पैक्ट `RA` बैज, `STORM LCD` लेबल और एकीकृत शेडर शीर्षक।

---

# STORM SPECTRUM 1.8.0

## Русский (RU)
- **Кристально четкое изображение без размытия и сдвига цвета:** по умолчанию включен режим пиксельной резкости, сохранение оригинальной цветопередачи во всех шейдерах/бэкендах и 100% заполнение экрана по высоте в горизонтальной ориентации с сохранением исходных пропорций.
- **Студийные рамки и защита от конфликтов:** добавлены высокодетализированные безелы (альбомный и портретный режимы в стиле Mega Bezel / Duimon) и автоматическая взаимная блокировка конфликтующих опций (3D-скины и рамки, шейдеры и встроенные фильтры, FSR 3.1, соотношение сторон).
- **AMD FSR 3.1 (6 профилей):** добавлен полный 6-уровневый масштабатор AMD FSR 3.1 с режимом «Супер качество (80%)» по умолчанию.
- **STORM GAMES WORLD и платформы:** устранено дублирование карточек обновлений, добавлено мгновенное обновление статуса при установке, обновлении и удалении игр, возвращены полные названия платформ, связанные вкладки фильтров, а также встроенные BIOS-файлы и оптимизации STORM CORE / STORM COMPILER (AVX2/NEON + Lock-Free Triple Buffer).
- **Мультиплеер (4 режима):** полная поддержка локальной игры, локальной сети (LAN), игры через интернет по коду комнаты и режима «Локальный через интернет».

## English (EN)
- **Crisp Zero-Blur Video & Color Fidelity:** pixel-sharp default filtering, color-neutral swapchains/shaders, and full top-to-bottom height scaling in landscape while preserving original aspect ratio.
- **Studio Bezels & Setting Interlocks:** high-resolution landscape and portrait Mega Bezel / Duimon studio bezels plus automatic mutual exclusion for conflicting video/netplay options (including 3D Skin vs Bezel).
- **AMD FSR 3.1 (6 Tiers):** full 6-tier AMD FidelityFX FSR 3.1 pipeline defaulting to Super Quality (80%).
- **STORM GAMES WORLD, Platforms & Core Speed:** canonical update card deduplication, live install/update/delete status sync, full official platform names with linked tabs, embedded BIOS assets, and AVX2/NEON + lock-free Triple Buffer core optimizations.
- **4-Mode Multiplayer:** Local, LAN Discovery/TCP, Internet Room Code Relay, and Local-over-Internet tunneling.

## Español (ES)
- **STORM SPECTRUM 1.8.0:** Video nitido sin desenfoque ni alteracion de color, altura completa en horizontal con proporcion original, biseles HD en vertical y horizontal, AMD FSR 3.1 (Super Quality 80%), bloqueo automatico de ajustes conflictivos, BIOS integrados, mejoras AVX2/NEON y multijugador Local, LAN, Internet y Local por Internet.

## Français (FR)
- **STORM SPECTRUM 1.8.0:** Image nette sans flou ni derive de couleur, hauteur 100% en paysage avec ratio original, bordures HD portrait/paysage, AMD FSR 3.1 (Super Quality 80%), verrouillage mutuel des options conflictuelles, BIOS integres, optimisations AVX2/NEON et multijoueur Local, LAN, Internet et Local sur Internet.

## Deutsch (DE)
- **STORM SPECTRUM 1.8.0:** Gestochen scharfes Bild ohne Unschaerfe oder Farbverschiebung, volle Hoehe im Querformat bei Original-Seitenverhaeltnis, HD-Bezels im Hoch- und Querformat, AMD FSR 3.1 (Super Quality 80%), automatische Konfliktsperre, integrierte BIOS-Dateien, AVX2/NEON-Optimierungen und Mehrspieler (Lokal, LAN, Internet, Lokal ueber Internet).

## Italiano (IT)
- **STORM SPECTRUM 1.8.0:** Video nitido pixel-perfetto senza alterazioni di colore, schermo a tutta altezza in orizzontale con proporzioni originali, cornici HD verticali e orizzontali, AMD FSR 3.1 (Super Quality 80%), blocco automatico delle impostazioni in conflitto, BIOS integrati, ottimizzazioni AVX2/NEON e multigiocatore Locale, LAN, Internet e Locale via Internet.

## Português (PT-BR)
- **STORM SPECTRUM 1.8.0:** Imagem nitida sem desfoque ou desvio de cor, altura total na horizontal mantendo proporcao original, molduras HD em retrato e paisagem, AMD FSR 3.1 (Super Quality 80%), bloqueio mutuo de opcoes conflitantes, BIOS embutidos, otimizacoes AVX2/NEON e multiplayer Local, LAN, Internet e Local pela Internet.

## Bahasa Indonesia (ID)
- **STORM SPECTRUM 1.8.0:** Tampilan tajam tanpa blur atau pergeseran warna, tinggi layar penuh di lanskap dengan rasio asli, bezel HD potret & lanskap, AMD FSR 3.1 (Super Quality 80%), penguncian otomatis pengaturan bentrok, BIOS terintegrasi, optimasi AVX2/NEON, serta multipemain Lokal, LAN, Internet, dan Lokal via Internet.

## 日本語 (JA)
- **STORM SPECTRUM 1.8.0:** 滲み・色ずれゼロの鮮明映像、横向きフルハイト表示 (元アスペクト比維持)、縦横高精細スタジオベゼル、AMD FSR 3.1 (Super Quality 80%)、競合設定の相互ロック、BIOS内蔵、AVX2/NEON最適化、ローカル・LAN・インターネット・インターネット経由ローカルマルチプレイに対応しました。

## 한국어 (KO)
- **STORM SPECTRUM 1.8.0:** 흐림 및 색상 왜곡 없는 선명한 화질, 원본 비율 유지 가로 전체 높이, 가로/세로 고해상도 베젤, AMD FSR 3.1 (Super Quality 80%), 충돌 설정 상호 잠금, BIOS 내장, AVX2/NEON 최적화, 로컬/LAN/인터넷/인터넷 경유 로컬 멀티플레이를 지원합니다.

## 简体中文 (ZH-Hans)
- **STORM SPECTRUM 1.8.0:** 清晰无模糊、无偏色画面输出，横屏全高保持原始比例，横竖屏高分辨率边框，AMD FSR 3.1（80% 超级质量），冲突设置自动互斥锁定，内置 BIOS，AVX2/NEON 性能优化，以及本地、局域网、互联网与互联网联机隧道多人模式。

## हिन्दी (HI)
- **STORM SPECTRUM 1.8.0:** बिना धुंधलापन व रंग बदलाव के स्पष्ट वीडियो, मूल अनुपात में पूर्ण ऊंचाई लैंडस्केप, पोर्ट्रेट/लैंडस्केप HD बेज़ेल, AMD FSR 3.1 (Super Quality 80%), परस्पर विरोधी सेटिंग लॉक, एम्बेडेड BIOS, AVX2/NEON सुधार और लोकल, LAN, इंटरनेट व इंटरनेट-द्वारा-लोकल मल्टीप्लेयर।

---

# STORM SPECTRUM 1.7.9

## Русский (RU)
- **Исправление видеопотока и разрешения:** исправлено динамическое обновление кадров в JNI и подключено реальное масштабирование разрешения 2x-4x на Android с плавным скрытием оверлея.

## English (EN)
- **Live Video & Resolution Scaling Fix:** fixed continuous frame sequence updates in JNI, wired full 2x-4x resolution scaling on Android, and added smooth overlay fade.

## Español (ES)
- **STORM SPECTRUM 1.7.9:** Actualizacion de estabilidad, ocultacion suave de controles con gamepad y escalado de resolucion real.

## Français (FR)
- **STORM SPECTRUM 1.7.9:** Mise a jour de stabilite, masquage fluide de l'overlay avec manette et mise a l'echelle de resolution.

## Deutsch (DE)
- **STORM SPECTRUM 1.7.9:** Stabilitaetsupdate mit sanftem Controller-Overlay-Fade und echter Aufloesungsskalierung.

## Italiano (IT)
- **STORM SPECTRUM 1.7.9:** Aggiornamento stabilita con dissolvenza fluida dell'overlay con gamepad e scaling reale della risoluzione.

## Português (PT)
- **STORM SPECTRUM 1.7.9:** Atualizacao de estabilidade com ocultacao suave do overlay com controle e escala de resolucao real.

## Bahasa Indonesia (ID)
- **STORM SPECTRUM 1.7.9:** Pembaruan stabilitas dengan transisi sembunyi kontrol halus saat gamepad terhubung dan skala resolusi penuh.

## 日本語 (JA)
- **STORM SPECTRUM 1.7.9:** 映像描画の安定化、ゲームパッド接続時のオーバーレイ滑らかフェード、解像度スケーリング動作を改善しました。

## 한국어 (KO)
- **STORM SPECTRUM 1.7.9:** 영상 갱신 안정화, 게임패드 연결 시 오버레이 부드러운 페이드 및 해상도 스케일링 동작을 개선했습니다.

## 简体中文 (ZH)
- **STORM SPECTRUM 1.7.9:** 修复画面刷新与渲染问题，新增手柄连接平滑淡出并完善全平台分辨率缩放功能。

## हिन्दी (HI)
- **STORM SPECTRUM 1.7.9:** वीडियो रेंडरिंग स्थिरता, गेमपैड कनेक्ट होने पर स्मूद ओवरले फेड और पूर्ण रिज़ॉल्यूशन स्केलिंग में सुधार।
# STORM SPECTRUM 1.7.8

## Русский (RU)
- **Обложки SGW и полные названия платформ:** добавлен индекс Libretro Boxarts и полные названия систем (включая Pentagon 128, Scorpion ZS-256 и ATM Turbo).
- **Поворот экрана и размер кнопок:** синхронизирован Vulkan-вьюпорт при повороте и увеличены кнопки управления с масштабированием по плотности экрана.

## English (EN)
- **SGW Covers & Full Platform Names:** added bundled ZX Spectrum boxart index and full platform names including Pentagon 128, Scorpion ZS-256, and ATM Turbo.
- **Rotation & Controls:** fixed Vulkan viewport orientation sync and scaled control clamps to dp.

## Español (ES)
- **STORM SPECTRUM 1.7.8:** Actualizacion de rendimiento, portadas de STORM GAMES WORLD, rotacion de pantalla, botones comodos y nombres completos de plataformas.

## Français (FR)
- **STORM SPECTRUM 1.7.8:** Mise a jour des performances, jaquettes STORM GAMES WORLD, rotation de l'ecran, boutons tactiles agrandis et noms complets des plateformes.

## Deutsch (DE)
- **STORM SPECTRUM 1.7.8:** Leistungsverbesserungen, STORM GAMES WORLD Cover, stabiler Bildschirm-Drehungs-Viewport, groessere Tasten und vollstaendige Plattformnamen.

## Italiano (IT)
- **STORM SPECTRUM 1.7.8:** Miglioramenti delle prestazioni, copertine STORM GAMES WORLD, rotazione schermo stabile, tasti piu comodi e nomi completi delle piattaforme.

## Português (PT)
- **STORM SPECTRUM 1.7.8:** Melhorias de desempenho, capas STORM GAMES WORLD, rotacao de tela estavel, botoes maiores e nomes completos das plataformas.

## Bahasa Indonesia (ID)
- **STORM SPECTRUM 1.7.8:** Pembaruan performa, sampul STORM GAMES WORLD, rotasi layar stabil, ukuran tombol nyaman, dan nama platform lengkap.

## 日本語 (JA)
- **STORM SPECTRUM 1.7.8:** パフォーマンス改善、STORM GAMES WORLDカバー表示修正、画面回転時のビューポート安定化、ボタンサイズ最適化、プラットフォーム正式名称統一。

## 한국어 (KO)
- **STORM SPECTRUM 1.7.8:** 성능 최적화, STORM GAMES WORLD 커버 표시 수정, 화면 회전 뷰포트 안정화, 버튼 크기 개선 및 정식 플랫폼 명칭 적용.

## 简体中文 (ZH)
- **STORM SPECTRUM 1.7.8:** 性能优化、STORM GAMES WORLD封面加载修复、横竖屏旋转视口同步修复、触控按键尺寸优化以及完整平台名称统一。

## हिन्दी (HI)
- **STORM SPECTRUM 1.7.8:** प्रदर्शन सुधार, STORM GAMES WORLD कवर लोडिंग, स्क्रीन रोटेशन व्यूपोर्ट फिक्स, बड़े टच बटन और पूर्ण प्लेटफ़ॉर्म नाम।
# STORM SPECTRUM 1.7.7

## Русский (RU)
- исправлен чёрный экран ZX Spectrum Next, устранены обрезки текста и наложения кнопок, добавлены >=10 3D-скинов на каждую из 12 платформ.

## English (EN)
- fixed ZX Spectrum Next black screen, fixed text clipping and non-overlapping button placement, added >=10 3D skins per platform across 12 systems.

## Español (ES)
- Correcciones de plataformas, >=10 skins 3D por sistema, overlays sin solapamiento, perfiles STORM COMPILER unificados y botón de traducción oculto por defecto.

## Français (FR)
- Correctifs par plateforme, >=10 habillages 3D par système, overlays sans chevauchement, profils STORM COMPILER unifiés et bouton Traduire masqué par défaut.

## Deutsch (DE)
- Plattform-Korrekturen, >=10 3D-Skins pro System, überlappungsfreie Overlays, einheitliche STORM COMPILER Profile und standardmäßig ausgeblendete Übersetzen-Taste.

## Italiano (IT)
- Correzioni per piattaforma, >=10 skin 3D per sistema, overlay senza sovrapposizioni, profili STORM COMPILER unificati e tasto Traduci nascosto di default.

## Português (PT)
- Correções de plataforma, >=10 skins 3D por sistema, overlays sem sobreposição, perfis STORM COMPILER unificados e botão Traduzir oculto por padrão.

## Bahasa Indonesia (ID)
- Perbaikan platform, >=10 skin 3D per sistem, overlay tanpa tumpang tindih, profil STORM COMPILER terpadu, dan tombol Terjemahkan tersembunyi bawaan.

## 日本語 (JA)
- 各プラットフォーム修正、システム毎10種以上の3Dスキン、重なりのないオーバーレイ、統一STORM COMPILERプロファイル、翻訳ボタン標準非表示化を実装。

## 한국어 (KO)
- 플랫폼별 수정, 시스템당 10개 이상 3D 스킨, 겹침 없는 오버레이, 통합 STORM COMPILER 프로필 및 번역 버튼 기본 숨김 적용.

## 简体中文 (ZH)
- 各平台修复、每系统至少10款3D外观、无重叠按键布局、统一STORM COMPILER配置及默认隐藏翻译按钮。

## हिन्दी (HI)
- प्लेटफॉर्म सुधार, प्रति सिस्टम >=10 3D स्किन, बिना ओवरलैप ओवरले, एकीकृत STORM COMPILER प्रोफाइल और डिफ़ॉल्ट रूप से छिपा अनुवाद बटन।

---

# STORM SPECTRUM 1.7.5

## Русский (RU)
- **Плавное ускорение звука (WSOLA) при быстрой перемотке вперед (1.03x-4.0x):** встроенный стерео WSOLA time-scaler сохраняет высоту тона и полностью устраняет треск переполнения буфера при ускорении; при скорости выше 4.0x или приглушении звук плавно затухает за 128 сэмплов.
- **Чистое приглушение и сброс аудио при перемотке назад:** при удерживании или шаге перемотки назад звук плавно уходит в тишину со сбросом кольцевого буфера DSP и Oboe/WinMM без остаточных щелчков и треска.

## English (EN)
- **Smooth WSOLA Fast-Forward Audio (1.03x-4.0x):** stereo pitch-preserving WSOLA time-stretcher keeps fast-forward audio smooth without ring-buffer crackle, while speeds above 4.0x or mute fade cleanly over 128 frames.
- **Clean Rewind Mute & Buffer Flush:** holding or stepping rewind applies a smooth 128-frame anti-pop fade-out and flushes stale DSP and Oboe/WinMM audio rings.

## Español (ES)
- **Audio suave WSOLA en avance rápido (1.03x-4.0x):** el escalador temporal estéreo WSOLA conserva el tono sin chasquidos y atenúa suavemente el sonido por encima de 4.0x.
- **Silencio limpio en rebobinado:** al retroceder, el audio se atenúa en 128 fotogramas y vacía los búferes residuales.

## Français (FR)
- **Audio fluide WSOLA en avance rapide (1.03x-4.0x) :** compression temporelle stéréo préservant la hauteur sans saturation et fondu doux au-delà de 4.0x.
- **Coupure propre au rembobinage :** fondu anti-clic de 128 trames et purge immédiate des tampons audio DSP et Oboe/WinMM.

## Deutsch (DE)
- **Weiches WSOLA-Audio im Schnellvorlauf (1.03x-4.0x):** tonhöhenerhaltendes Stereo-WSOLA ohne Pufferknacken sowie sanftes Ausblenden über 4.0x.
- **Saubere Stummschaltung beim Zurückspulen:** 128-Frame-Anti-Pop-Fade und vollständiges Leeren der Audiopuffer.

## Italiano (IT)
- **Audio fluido WSOLA in avanzamento rapido (1.03x-4.0x):** time-stretching stereo che preserva l'intonazione senza crepitii e dissolvenza dolce oltre 4.0x.
- **Silenziamento pulito nel riavvolgimento:** fade-out anti-click su 128 frame e svuotamento dei buffer audio.

## Português (Brasil) (PT-BR)
- **Áudio suave WSOLA em avanço rápido (1.03x-4.0x):** compressão temporal estéreo com preservação de tom sem estalos e atenuação suave acima de 4.0x.
- **Silenciamento limpo no retrocesso:** fade anti-clique de 128 quadros e limpeza imediata dos buffers de áudio.

## Bahasa Indonesia (ID)
- **Audio WSOLA Halus saat Maju Cepat (1.03x-4.0x):** penyesuaian tempo stereo yang menjaga nada tanpa suara pecah, serta fade halus di atas 4.0x.
- **Senyap Bersih saat Putar Balik:** fade-out 128 frame anti-letupan dan pengosongan ring buffer audio.

## 日本語 (JA)
- **早送り時の滑らかなWSOLA音声 (1.03x-4.0x):** ステレオWSOLAタイムストレッチにより音程を保ったまま音割れなく再生し、4.0x超やミュート時は128フレームで滑らかにフェードアウトします。
- **巻き戻し時のクリーンなミュートとバッファ消去:** 巻き戻し時にアンチポップフェードとリングバッファのフラッシュを行い、ノイズを防止します。

## 한국어 (KO)
- **배속 재생 시 부드러운 WSOLA 오디오 (1.03x-4.0x):** 스테레오 WSOLA 타임 스트레처로 음높이를 유지하며 끊김 없이 재생하고 4.0x 초과 시 128프레임으로 부드럽게 페이드아웃합니다.
- **되감기 시 깔끔한 음소거 및 버퍼 비우기:** 안티팝 페이드와 DSP/Oboe/WinMM 링 버퍼 초기화로 잡음을 제거합니다.

## 简体中文 (ZH-Hans)
- **快进平滑 WSOLA 音频 (1.03x-4.0x):** 立体声 WSOLA 变速不变调算法消除缓冲区溢出杂音，超过 4.0x 时自动进行 128 帧平滑淡出。
- **倒带静音与缓冲区清理:** 倒带时自动执行防爆音淡出并清空音频环形缓冲区。

## हिन्दी (HI)
- **फ़ास्ट-फ़ॉरवर्ड में स्मूथ WSOLA ऑडियो (1.03x-4.0x):** स्टीरियो WSOLA टाइम-स्केलर पिच बनाए रखते हुए बिना क्रैकल के ऑडियो चलाता है और 4.0x से अधिक गति पर स्मूथ फ़ेड-आउट करता है।
- **रिवाइंड में साफ़ म्यूट और बफ़र फ़्लश:** रिवाइंड के दौरान 128-फ़्रेम एंटी-पॉप फ़ेड और ऑडियो रिंग बफ़र क्लीयर किया जाता है।
---

# STORM SPECTRUM 1.7.4

## Русский (RU)
- **100% локализация обновлений (12 языков):** окно проверки обновлений, статусы загрузки и примечания к выпуску полностью переведены на все 12 поддерживаемых языков без пропусков и англицизмов.
- **Улучшения платформы и каталога SGW:** автораспознавание 10 платформ Sinclair/Pentagon/Scorpion/ATM, мультиплеер TopBar и обновлённый счётчик SGW.

## English (EN)
- **100% Update UI & Release Notes Localization (12 Languages):** update checker dialogs, channel/mirror labels, and release notes are fully localized across all 12 supported languages.
- **Platform & SGW Store Enhancements:** 10-platform Sinclair/Pentagon/Scorpion/ATM auto-discovery, TopBar multiplayer, and live SGW catalog counters.

## Español (ES)
- **Localización completa de actualizaciones (12 idiomas):** el cuadro de diálogo de actualizaciones, las fuentes de descarga y las notas de la versión están traducidos a los 12 idiomas compatibles.
- **Estabilidad y catálogo STORM GAMES WORLD:** mejoras en la detección automática de plataformas, actualización de contadores y coherencia visual.

## Français (FR)
- **Localisation complète des mises à jour (12 langues) :** la fenêtre de mise à jour, les sources de téléchargement et les notes de version couvrent désormais les 12 langues prises en charge.
- **Améliorations système et catalogue SGW :** détection automatique des plateformes et synchronisation fiable avec STORM GAMES WORLD.

## Deutsch (DE)
- **100 % Lokalisierung des Update-Dialogs (12 Sprachen):** Update-Prüfung, Download-Quellen und Versionshinweise sind vollständig in alle 12 unterstützten Sprachen übersetzt.
- **Plattform- und SGW-Katalogverbesserungen:** optimierte automatische Plattform-Erkennung und einheitliche UI-Darstellung.

## Italiano (IT)
- **Localizzazione completa degli aggiornamenti (12 lingue):** finestra di aggiornamento, selettori sorgente e note di rilascio tradotti in tutte le 12 lingue supportate.
- **Miglioramenti piattaforma e catalogo SGW:** rilevamento automatico migliorato e contatori sincronizzati con STORM GAMES WORLD.

## Português (Brasil) (PT-BR)
- **Localização total de atualizações (12 idiomas):** diálogo de atualização, canais e notas de lançamento completamente traduzidos nos 12 idiomas suportados.
- **Melhorias de plataforma e catálogo SGW:** detecção automática aprimorada e interface unificada no padrão STORM.

## Bahasa Indonesia (ID)
- **Lokalisasi penuh jendela pembaruan (12 bahasa):** dialog pemeriksaan pembaruan, sumber unduhan, dan catatan rilis diterjemahkan penuh untuk seluruh 12 bahasa.
- **Peningkatan platform & katalog SGW:** deteksi platform otomatis yang lebih akurat serta sinkronisasi katalog STORM GAMES WORLD.

## 日本語 (JA)
- **アップデート画面とリリースノートの12言語完全対応:** アプリ内更新ダイアログ、更新通知、リリースノートを対応する全12言語へ完全に翻訳しました。
- **プラットフォーム検出とSGWストア改善:** 自動プラットフォーム検出とSTORM GAMES WORLD連携の安定性を強化しました。

## 한국어 (KO)
- **업데이트 화면 및 릴리스 노트 12개 언어 100% 현지화:** 앱 내 업데이트 대화상자, 다운로드 소스 및 버전 안내를 지원되는 12개 언어 전체로 번역했습니다.
- **플랫폼 자동 감지 및 SGW 카탈로그 개선:** 자동 인식 정확도와 STORM GAMES WORLD 동기화 일관성을 강화했습니다.

## 简体中文 (ZH-Hans)
- **更新界面与发布说明 12 种语言 100% 本地化:** 应用内更新弹窗、更新源选择及版本说明已完整翻译并覆盖全部 12 种支持语言。
- **平台识别与 SGW 商店改进:** 优化自动平台识别与 STORM GAMES WORLD 目录计数同步。

## हिन्दी (HI)
- **अपडेट विंडो और रिलीज नोट्स का 12 भाषाओं में 100% अनुवाद:** ऐप अपडेट संवाद, स्रोत चयन और संस्करण विवरण सभी 12 समर्थित भाषाओं में पूरी तरह अनूदित किए गए हैं।
- **प्लेटफ़ॉर्म पहचान और SGW सुधार:** ऑटो-डिटेक्शन और STORM GAMES WORLD कैटलॉग सिंक को और बेहतर बनाया गया है।
---

# STORM SPECTRUM 1.5.0

## Русский
- **Студийные безелы и свой импорт (`Android` и `Windows`):** добавлены 30 художественных безелов для всех 10 систем с автоматической подстройкой под горизонтальный и вертикальный экран, а также импорт собственных PNG/WebP безелов (3D-корпус по умолчанию выключен).
- **Поддержка `dot.glsl` и всех шейдеров RetroArch:** добавлены `Dot Matrix (dot.glsl)` и 7 новых CRT/LCD шейдеров, встроенный конвертер `.glsl`/`.glslp`/`.zip` и настройки фильтра/масштаба (`Pass #0`).
- **Автозагрузка игр и умное управление:** игры на всех 10 системах загружаются автоматически (ленты, TR-DOS `.trd`/`.scl`, `+3 .dsk`, SAM Coupe `BOOT`, Sinclair QL `F1`, ZX80/81/Ace), а режим `Авто (Умная БД)` автоматически подстраивает кнопки под игру (145+ игр + анализ портов `STORM CORE`).
- **Студия своих кнопок и профили как в Magic DOSBox:** 72 иконки, названия, комбинации клавиш, макросы текста, режим переключателя, сохранение и привязка профилей к каждой игре.
- **STORM GAMES WORLD 1:1 с STORM DS:** пункт «Все (N)» первым в строке платформ и точное оформление вкладок и карточек как в STORM DS.

## English
- **Studio Hardware Bezels & Custom Import (`Android` & `Windows`):** added 30 auto-adapting landscape/portrait bezels across all 10 systems plus custom PNG/WebP bezel import (while keeping the 3D shell off by default).
- **RetroArch `dot.glsl` & Full Shader Support:** bundled `Dot Matrix (dot.glsl)` + 7 new shaders, built-in `.glsl`/`.glslp`/`.zip` converter, and per-pass Filter (`Nearest`/`Linear`) and Scale controls.
- **Automatic Game Boot & Smart Auto-Controls:** instant auto-loading across all 10 systems (tapes, TR-DOS, `+3 .dsk`, SAM `BOOT`, QL `F1`, ZX80/81/Ace) paired with `Auto (Smart DB)` mapping (145+ game database + live `STORM CORE` input-port detection).
- **Magic-Style Custom Buttons Studio:** create custom overlay buttons with 72 icons, labels, key combos, text macros, toggle mode, and saved per-game profiles.
- **STORM GAMES WORLD 1:1 STORM DS Parity:** `"All (N)"` placed first in platform tabs alongside exact STORM DS card and filter styling.

## Deutsch
- **Studio-Bezel & eigener PNG/WebP-Import (`Android` & `Windows`):** 30 automatisch anpassende Hoch-/Querformat-Bezel für alle 10 Systeme sowie Import eigener Bezel (3D-Gehäuse standardmäßig aus).
- **`dot.glsl` & RetroArch-Shader-Unterstützung:** integriertes `Dot Matrix (dot.glsl)` + 7 neue Shader, `.glsl`/`.glslp`/`.zip`-Konverter sowie Filter-/Skalierungsoptionen (`Pass #0`).
- **Automatischer Spielstart & Smart-Steuerung:** automatisches Laden auf allen 10 Systemen sowie `Auto (Smart-DB)` für automatische Richtungs-, Sprung- und Feuertastenbelegung.
- **Eigenes Tasten-Studio (Magic-Stil):** 72 Symbole, Tastenkombinationen, Makros, Umschaltmodus und spielspezifische Profile.
- **STORM GAMES WORLD 1:1 STORM DS:** Punkt „Alle (N)" zuerst und identisches Design wie in STORM DS.

## Français
- **Bordures Studio et import PNG/WebP (`Android` & `Windows`) :** 30 bordures adaptatives paysage/portrait pour les 10 systèmes et import de bordures personnalisées (coque 3D désactivée par défaut).
- **Prise en charge `dot.glsl` et shaders RetroArch :** `Dot Matrix (dot.glsl)` + 7 nouveaux shaders, convertisseur `.glsl`/`.glslp`/`.zip` et options de filtre et d'échelle (`Pass #0`).
- **Chargement auto des jeux et contrôles intelligents :** démarrage automatique sur les 10 systèmes et adaptation auto des directions/sauts/tirs (145+ jeux + détecteur `STORM CORE`).
- **Studio de boutons Magic :** 72 icônes, macros texte, combinaisons et profils enregistrés par jeu.
- **STORM GAMES WORLD 1:1 avec STORM DS :** onglet « Tout (N) » en premier et mise en page identique à STORM DS.

## Español
- **Biseles Studio e importación PNG/WebP (`Android` y `Windows`):** 30 biseles adaptativos horizontal/vertical para los 10 sistemas e importación de imágenes propias (carcasa 3D desactivada por defecto).
- **Soporte `dot.glsl` y shaders de RetroArch:** `Dot Matrix (dot.glsl)` + 7 shaders nuevos, conversor `.glsl`/`.glslp`/`.zip` y ajuste de filtro y escala (`Pass #0`).
- **Carga automática y controles adaptativos:** arranque automático en los 10 sistemas y adaptación inteligente de movimiento, salto y disparo (145+ juegos + escáner `STORM CORE`).
- **Estudio de botones tipo Magic:** 72 iconos, combinaciones, macros, modo interruptor y perfiles guardados por juego.
- **STORM GAMES WORLD 1:1 con STORM DS:** «Todo (N)» primero en plataformas y diseño idéntico al de STORM DS.

## Italiano
- **Cornici Studio e importazione PNG/WebP (`Android` e `Windows`):** 30 cornici adattive orizzontale/verticale per tutti i 10 sistemi e importazione personalizzata (scocca 3D disattivata di default).
- **Supporto `dot.glsl` e shader RetroArch:** `Dot Matrix (dot.glsl)` + 7 nuovi shader, convertitore `.glsl`/`.glslp`/`.zip` e controlli filtro/scala (`Pass #0`).
- **Avvio automatico e controlli smart:** caricamento automatico su tutti i 10 sistemi e adattamento automatico dei tasti di direzione, salto e fuoco (145+ giochi + scanner `STORM CORE`).
- **Studio pulsanti stile Magic:** 72 icone, combo tasti, macro testuali e profili salvati per gioco.
- **STORM GAMES WORLD 1:1 con STORM DS:** «Tutto (N)» al primo posto e stile grafico allineato a STORM DS.

## Português (Brasil)
- **Molduras Studio e importação PNG/WebP (`Android` e `Windows`):** 30 molduras adaptáveis paisagem/retrato para todos os 10 sistemas e importação personalizada (carcaça 3D desativada por padrão).
- **Suporte `dot.glsl` e shaders RetroArch:** `Dot Matrix (dot.glsl)` + 7 novos shaders, conversor `.glsl`/`.glslp`/`.zip` e opções de filtro/escala (`Pass #0`).
- **Carregamento automático e controles inteligentes:** inicialização automática nos 10 sistemas e mapeamento automático para direção, pulo e tiro (145+ jogos + detector `STORM CORE`).
- **Estúdio de botões Magic:** 72 ícones, combinações, macros de texto e perfis salvos por jogo.
- **STORM GAMES WORLD 1:1 com STORM DS:** «Tudo (N)» primeiro na lista de plataformas e visual idêntico ao STORM DS.

## 日本語
- **スタジオベゼルとカスタム読み込み (`Android`・`Windows`):** 全10機種向けの横縦自動調整ベゼル30種とPNG/WebP画像読み込みに対応（3Dシェルは既定オフ）。
- **`dot.glsl` と RetroArch シェーダー完全対応:** `Dot Matrix (dot.glsl)` と7種の新規シェーダー、`.glsl`/`.glslp`/`.zip` 変換、フィルタ/スケール設定を追加。
- **全10機種オートロードと自動操作適応:** 全システムで自動起動し、ゲーム別DB（145作品以上）と `STORM CORE` ポート解析で十字キー・ジャンプ・攻撃を自動最適化。
- **Magic風カスタムボタンスタジオ:** 72種アイコン、キー組合せ、マクロ、トグル対応のゲーム別プロファイルを保存可能。
- **STORM GAMES WORLD の STORM DS 1:1 表示:** 「すべて (N)」を先頭に配置し、STORM DS と同一UIへ統一。

## 简体中文
- **工作室边框与自定义导入 (`Android` 与 `Windows`):** 为全部 10 款系统新增 30 款横竖屏自适应边框，支持导入 PNG/WebP 自定义边框（3D 外壳保持默认关闭）。
- **全面支持 `dot.glsl` 与 RetroArch 着色器:** 内置 `Dot Matrix (dot.glsl)` 与 7 款新着色器、`.glsl`/`.glslp`/`.zip` 转译器及过滤/缩放调节。
- **全系统自动加载与智能按键适配:** 全 10 系统游戏选择即自动引导启动，并通过 145+ 游戏库与 `STORM CORE` 端口检测自动匹配方向、跳跃与开火键。
- **Magic 风格自定义按键工作室:** 提供 72 个图标、组合键、文本宏、锁定开关及每游戏专属配置存档。
- **STORM GAMES WORLD 1:1 还原 STORM DS:** 平台首项固定显示「全部 (N)」，全面统一为 STORM DS 界面风格。

## 한국어
- **스튜디오 베젤 및 사용자 이미지 가져오기 (`Android` 및 `Windows`):** 10개 전체 시스템용 가로/세로 자동 맞춤 베젤 30종과 PNG/WebP 가져오기 지원(3D 쉘 기본값 끔 유지).
- **`dot.glsl` 및 RetroArch 셰이더 지원:** `Dot Matrix (dot.glsl)` 외 7종 셰이더, `.glsl`/`.glslp`/`.zip` 변환기, 필터/배율 옵션 추가.
- **전 시스템 자동 실행 및 스마트 자동 조작:** 모든 10개 시스템 자동 로딩과 145개 이상 게임 DB 및 `STORM CORE` 포트 감지를 통한 자동 방향/점프/공격 매핑 지원.
- **Magic 스타일 커스텀 버튼 스튜디오:** 72종 아이콘, 조합 키, 매크로, 토글 모드 및 게임별 프로필 저장 지원.
- **STORM GAMES WORLD 1:1 STORM DS 스타일:** 플랫폼 탭 맨 앞에 '전체 (N)' 배치 및 STORM DS 동일 레이아웃 적용.

## हिन्दी
- **स्टूडियो बेज़ल और कस्टम PNG/WebP आयात (`Android` व `Windows`):** सभी 10 सिस्टम के लिए ऑटो लैंडस्केप/पोर्ट्रेट बेज़ल के 30 विकल्प और कस्टम बेज़ल आयात (3D शेल डिफ़ॉल्ट बंद)।
- **`dot.glsl` व RetroArch शेडर समर्थन:** `Dot Matrix (dot.glsl)` और 7 नए शेडर, `.glsl`/`.glslp`/`.zip` कनवर्टर तथा फ़िल्टर/स्केल विकल्प।
- **ऑटो गेम बूट और स्मार्ट कंट्रोल:** सभी 10 सिस्टम पर स्वचालित गेम लोडिंग तथा 145+ गेम डेटाबेस व `STORM CORE` पोर्ट स्कैनर से स्वतः दिशा, जंप व फायर मैपिंग।
- **Magic-शैली कस्टम बटन स्टूडियो:** 72 आइकन, की कॉम्बो, टेक्स्ट मैक्रो, टॉगल मोड और प्रति-गेम सेव प्रोफ़ाइल।
- **STORM GAMES WORLD 1:1 STORM DS डिज़ाइन:** प्लेटफ़ॉर्म सूची में 'सभी (N)' सबसे पहले और STORM DS जैसा लेआउट।

---

# STORM SPECTRUM 1.4.0

## Русский
- **3D-корпус по желанию и чистые настройки экрана:** 3D-корпус консоли по умолчанию полностью выключен (включается переключателем в настройках и меню паузы), а настройки геометрии экрана открываются в отдельном окне без перекрытия кнопок и полей.
- **Паритет каталога STORM GAMES WORLD (`10` платформ):** все чипы фильтров и бейджи на карточках (`Игры`, `Переводы`, `Обновления`) на Android и Windows отображают полные канонические названия систем без сокращений (`Sinclair ZX Spectrum`, `Sinclair ZX Spectrum Next`, `Pentagon 128`, `Scorpion ZS-256`, `ATM Turbo`, `Sinclair ZX80`, `Sinclair ZX81`, `Sinclair QL`, `MGT SAM Coupe`, `Jupiter Ace`).
- **Переработанное меню паузы (`Android` и `Windows`):** карусель и 4-слотовая сетка быстрых сохранений, двухколоночная сетка действий, счётчик длительности сессии, подтверждение сброса/выхода и редактор порядка и видимости пунктов меню паузы.
- **3D сенсорный геймпад, 16+ тем и редактор раскладки:** объёмный D-Pad, аналоговый стик, вогнутые кнопки, 16+ стилей оформления (`48K Резиновые клавиши`, `128K Радиатор`, `Scorpion Сталь`, `Sinclair QL Microdrive`, `SAM Coupe Маджента`, `Сакура`), быстрый скриншот, турбо-огонь `15 Гц`, протокол `QAOP + Пробел` и редактор геометрии экрана.
- **Чистый полноэкранный режим и 100% перевод (`11` языков):** убрана навязчивая строка телеметрии `STORM CORE` поверх игры и добавлена полная локализация всех новых экранов на `11` языков.

## English
- **3D Shell Opt-In & Zero-Overlap Screen Settings:** the 3D console shell is disabled by default on both Android and Windows (toggleable in Settings and Pause Menu), and Screen Geometry settings now open in a clean scrollable dialog with zero overlapping buttons or fields.
- **STORM GAMES WORLD 10-Platform Parity (`Android` & `Windows`):** filter chips and card badges across Games, Translations, and Updates now display full canonical system names (`Sinclair ZX Spectrum`, `Sinclair ZX Spectrum Next`, `Pentagon 128`, `Scorpion ZS-256`, `ATM Turbo`, `Sinclair ZX80`, `Sinclair ZX81`, `Sinclair QL`, `MGT SAM Coupe`, `Jupiter Ace`) with zero abbreviated tags.
- **Redesigned Pause Menu (`Android` & `Windows`):** 4-slot quick save grid/carousel, 2-column action tiles, live session duration counter, soft/hard reset and exit confirmations, and a customizer dialog for reordering and toggling pause menu items.
- **3D Virtual Gamepad, 16+ Button Themes & Visual Layout Editor:** sculpted 3D D-Pad, analog stick, concave buttons, 16+ hardware styles (`48K Rubber Key`, `128K Toastrack`, `Scorpion Steel`, `Sinclair QL Microdrive`, `SAM Coupe Magenta`, `Sakura Blossom`), quick screenshot button, `15 Hz` turbo auto-pulse, `QAOP + Space` protocol, and per-orientation screen geometry editor.
- **Clean Gameplay Viewport & Full 11-Language Localization:** removed unconditional top-right `STORM CORE` debug telemetry over gameplay and translated all new UI strings across all `11` languages.

## Deutsch
- **3D-Gehäuse optional & überlappungsfreie Bildschirmeinstellungen:** das 3D-Konsolengehäuse ist standardmäßig deaktiviert (in den Einstellungen aktivierbar) und die Bildschirmgeometrie wird jetzt in einem klaren Dialog ohne überlappende Schaltflächen geöffnet.
- **STORM GAMES WORLD 10-Plattform-Parität (`Android` & `Windows`):** Filter-Chips und Karten-Badges in allen Tabs zeigen jetzt die vollständigen kanonischen Systemnamen (`Sinclair ZX Spectrum`, `Sinclair ZX Spectrum Next`, `Pentagon 128`, `Scorpion ZS-256`, `ATM Turbo`, `Sinclair ZX80`, `Sinclair ZX81`, `Sinclair QL`, `MGT SAM Coupe`, `Jupiter Ace`) ohne Abkürzungen.
- **Neues Pausenmenü (`Android` & `Windows`):** 4-Slot-Schnellspeicherraster, 2-spaltige Aktionskacheln, Sitzungsdauer-Anzeige, Soft-/Hard-Reset-Bestätigung sowie Anpassungsdialog für Reihenfolge und Sichtbarkeit der Menüpunkte.
- **3D-Touch-Gamepad, 16+ Themen & Layout-Editor:** 3D-Steuerkreuz, Analogstick, konkave Tasten, 16+ Tastenstile (`48K Gummitasten`, `128K Kühlrippen`, `Scorpion Stahl`, `Sinclair QL Microdrive`, `SAM Coupe Magenta`, `Kirschblüte`), Schnell-Screenshot-Taste, `15 Hz` Turbo-Feuer, `QAOP + Leertaste` und visueller Bildschirmgeometrie-Editor.
- **Sauberes Spielbild & 11-Sprachen-Parität:** störende `STORM CORE`-Telemetriezeile im Spiel entfernt und alle neuen Oberflächentexte vollständig in `11` Sprachen übersetzt.

## Français
- **Coque 3D optionnelle et réglages d'écran sans chevauchement :** la coque 3D est désactivée par défaut sur Android et Windows, et les paramètres d'écran s'ouvrent désormais dans une fenêtre dédiée sans aucun chevauchement de boutons ou de champs.
- **Parité STORM GAMES WORLD sur 10 plateformes (`Android` & `Windows`) :** les puces de filtre et badges affichent les noms complets des systèmes (`Sinclair ZX Spectrum`, `Sinclair ZX Spectrum Next`, `Pentagon 128`, `Scorpion ZS-256`, `ATM Turbo`, `Sinclair ZX80`, `Sinclair ZX81`, `Sinclair QL`, `MGT SAM Coupe`, `Jupiter Ace`) sans abréviation dans tous les onglets.
- **Menu pause repensé (`Android` & `Windows`) :** grille/carrousel de 4 emplacements de sauvegarde rapide, tuiles d'action à 2 colonnes, minuteur de session, confirmation de réinitialisation/sortie et éditeur d'ordre et de visibilité des options.
- **Manette tactile 3D, 16+ thèmes & éditeur de disposition :** croix directionnelle 3D, stick analogique, boutons concaves, 16+ styles matériels (`48K Touches gomme`, `128K Radiateur`, `Scorpion Acier`, `Sinclair QL Microdrive`, `SAM Coupe Magenta`, `Fleur de cerisier`), capture d'écran rapide, tir turbo `15 Hz`, `QAOP + Espace` et géométrie d'écran ajustable.
- **Affichage en jeu épuré & 11 langues complètes :** suppression de la télémétrie `STORM CORE` superposée en jeu et traduction complète des nouvelles chaînes dans les `11` langues.

## Español
- **Carcasa 3D opcional y ajustes de pantalla sin solapamientos:** la carcasa 3D está desactivada por defecto en Android y Windows, y la geometría de pantalla ahora se abre en un diálogo limpio sin botones ni campos superpuestos.
- **Paridad STORM GAMES WORLD en 10 plataformas (`Android` y `Windows`):** los filtros y etiquetas muestran los nombres completos de cada sistema (`Sinclair ZX Spectrum`, `Sinclair ZX Spectrum Next`, `Pentagon 128`, `Scorpion ZS-256`, `ATM Turbo`, `Sinclair ZX80`, `Sinclair ZX81`, `Sinclair QL`, `MGT SAM Coupe`, `Jupiter Ace`) sin abreviaturas en todas las pestañas.
- **Menú de pausa rediseñado (`Android` y `Windows`):** cuadrícula/carrusel de 4 ranuras de guardado rápido, mosaicos de acción en 2 columnas, duración de sesión, confirmación de reinicio/salida y editor de orden y visibilidad de opciones.
- **Mando táctil 3D, 16+ estilos y editor visual de diseño:** cruceta 3D, stick analógico, botones cóncavos, 16+ temas (`48K Teclas de goma`, `128K Radiador`, `Scorpion Acero`, `Sinclair QL Microdrive`, `SAM Coupe Magenta`, `Flor de cerezo`), botón rápido de captura, disparo turbo `15 Hz`, protocolo `QAOP + Espacio` y editor de geometría de pantalla.
- **Pantalla de juego limpia y 11 idiomas completos:** eliminada la telemetría fija `STORM CORE` durante la partida y añadidas todas las traducciones nuevas en los `11` idiomas.

## Italiano
- **Scocca 3D opzionale e impostazioni schermo senza sovrapposizioni:** la scocca 3D è disattivata per impostazione predefinita su Android e Windows e la geometria schermo si apre ora in una finestra dedicata senza elementi sovrapposti.
- **Parità STORM GAMES WORLD su 10 piattaforme (`Android` e `Windows`):** i filtri e i badge delle schede mostrano i nomi completi dei sistemi (`Sinclair ZX Spectrum`, `Sinclair ZX Spectrum Next`, `Pentagon 128`, `Scorpion ZS-256`, `ATM Turbo`, `Sinclair ZX80`, `Sinclair ZX81`, `Sinclair QL`, `MGT SAM Coupe`, `Jupiter Ace`) senza abbreviazioni in tutte le schede.
- **Menu pausa rinnovato (`Android` e `Windows`):** griglia/carosello a 4 slot di salvataggio rapido, riquadri azione a 2 colonne, durata della sessione, conferma di reset/uscita e personalizzatore di ordine e visibilità delle voci.
- **Gamepad touch 3D, 16+ stili ed editor di layout:** D-Pad 3D, stick analogico, pulsanti concavi, 16+ temi (`48K Tasti in gomma`, `128K Dissipatore`, `Scorpion Acciaio`, `Sinclair QL Microdrive`, `SAM Coupe Magenta`, `Fiore di ciliegio`), screenshot rapido, fuoco turbo `15 Hz`, protocollo `QAOP + Spazio` ed editor della geometria schermo.
- **Schermo di gioco pulito e 11 lingue complete:** rimossa la telemetria fissa `STORM CORE` sopra il gioco e completata la traduzione in tutte le `11` lingue.

## Português (Brasil)
- **Carcaça 3D opcional e configurações de tela sem sobreposição:** a carcaça 3D vem desativada por padrão no Android e no Windows, e a geometria de tela agora abre em um diálogo dedicado sem botões ou campos sobrepostos.
- **Paridade STORM GAMES WORLD em 10 plataformas (`Android` e `Windows`):** filtros e emblemas dos cartões exibem os nomes completos dos sistemas (`Sinclair ZX Spectrum`, `Sinclair ZX Spectrum Next`, `Pentagon 128`, `Scorpion ZS-256`, `ATM Turbo`, `Sinclair ZX80`, `Sinclair ZX81`, `Sinclair QL`, `MGT SAM Coupe`, `Jupiter Ace`) sem abreviações em todas as abas.
- **Menu de pausa redesenhado (`Android` e `Windows`):** grade/carrossel de 4 slots de salvamento rápido, blocos de ação em 2 colunas, cronômetro de sessão, confirmação de reinício/saída e personalizador de ordem e visibilidade.
- **Gamepad tátil 3D, 16+ estilos e editor visual de layout:** direcional 3D, analógico, botões côncavos, 16+ temas (`48K Teclas de borracha`, `128K Dissipador`, `Scorpion Aço`, `Sinclair QL Microdrive`, `SAM Coupe Magenta`, `Flor de cerejeira`), captura rápida de tela, disparo turbo `15 Hz`, protocolo `QAOP + Espaço` e editor de geometria da tela.
- **Tela limpa durante o jogo e 11 idiomas completos:** removida a telemetria fixa `STORM CORE` sobre o jogo e concluída a localização completa nos `11` idiomas.

## 日本語
- **3D本体シェル既定オフと重なりのない画面設定:** Android と Windows で 3D 本体シェルを既定オフ（設定・ポーズメニューから切替可能）とし、画面ジオメトリ設定はボタンやスライダーが重ならない専用ダイアログになりました。
- **STORM GAMES WORLD 10機種パリティ (`Android` / `Windows`):** ゲーム・翻訳・アップデートの全タブで、省略表記を使わずに 10 機種の正式名称 (`Sinclair ZX Spectrum`, `Sinclair ZX Spectrum Next`, `Pentagon 128`, `Scorpion ZS-256`, `ATM Turbo`, `Sinclair ZX80`, `Sinclair ZX81`, `Sinclair QL`, `MGT SAM Coupe`, `Jupiter Ace`) を表示します。
- **新デザインの一時停止メニュー (`Android` / `Windows`):** 4スロットのクイックセーブ、2列アクションタイル、セッション時間表示、リセット/終了確認、項目順と表示切り替えのカスタマイズ機能を追加しました。
- **3Dタッチゲームパッド・16種類以上のテーマ・配置エディター:** 立体3D十字キー、アナログスティック、凹型ボタン、16種類以上のテーマ (`48K ゴムキー`, `128K トーストラック`, `Scorpion スチール`, `Sinclair QL Microdrive`, `SAM Coupe マゼンタ`, `桜の花`)、クイックスクリーンショット、`15 Hz` 連射ターボ、`QAOP + スペース` 方式、画面ジオメトリ調整を搭載。
- **ゲーム画面のテレメトリ非表示と全11言語完全対応:** プレイ画面上の常時 `STORM CORE` デバッグ表示を削除し、全 `11` 言語で新UIを完全翻訳しました。

## 简体中文
- **3D 主机外壳默认关闭与无重叠屏幕设置:** Android 与 Windows 端 3D 外壳默认关闭（可在设置与暂停菜单中随时开启），屏幕几何设置改用独立清晰弹窗，按钮与滑块互不遮挡。
- **STORM GAMES WORLD 全 10 平台一致显示 (`Android` 与 `Windows`)：** 游戏、汉化与更新标签页中的筛选标签和卡片徽章现已完整展示 10 款系统名称 (`Sinclair ZX Spectrum`, `Sinclair ZX Spectrum Next`, `Pentagon 128`, `Scorpion ZS-256`, `ATM Turbo`, `Sinclair ZX80`, `Sinclair ZX81`, `Sinclair QL`, `MGT SAM Coupe`, `Jupiter Ace`)，不再使用缩写代码。
- **全新暂停菜单 (`Android` 与 `Windows`)：** 新增 4 槽位快速存档网格/轮播、双列功能磁贴、会话时长计时、软/硬重置与退出确认，以及可自定义菜单顺序和显示状态的编辑器。
- **3D 触控手柄、16+ 主题与可视化布局编辑器：** 立体 3D 十字键、模拟摇杆、凹面按键、16+ 硬件风格主题 (`48K 橡胶按键`, `128K 散热片经典款`, `Scorpion 钢铁质感`, `Sinclair QL Microdrive`, `SAM Coupe 品红`, `樱花绽放`)、快捷截图按键、`15 Hz` 连发、`QAOP + 空格键` 协议及屏幕几何位置调整。
- **纯净游戏画面与全 11 种语言完整本地化：** 移除游戏画面右上角常驻的 `STORM CORE` 调试文本，并完成全部 `11` 种语言的新增界面翻译。

## 한국어
- **3D 콘솔 쉘 기본 끔 및 겹침 없는 화면 설정:** Android 및 Windows에서 3D 쉘을 기본 비활성화(설정과 일시정지 메뉴에서 활성화 가능)하고 화면 설정을 버튼과 슬라이더가 겹치지 않는 전용 대화 상자로 개선했습니다.
- **STORM GAMES WORLD 10개 플랫폼 완벽 일치 (`Android` 및 `Windows`):** 게임, 번역, 업데이트 탭 전반의 필터 칩과 카드 배지에 축약어 없이 전체 시스템 이름 (`Sinclair ZX Spectrum`, `Sinclair ZX Spectrum Next`, `Pentagon 128`, `Scorpion ZS-256`, `ATM Turbo`, `Sinclair ZX80`, `Sinclair ZX81`, `Sinclair QL`, `MGT SAM Coupe`, `Jupiter Ace`)을 표시합니다.
- **개편된 일시 정지 메뉴 (`Android` 및 `Windows`):** 4슬롯 빠른 저장 그리드/캐러셀, 2열 액션 타일, 세션 시간 표시, 소프트/하드 리셋 및 종료 확인, 메뉴 항목 순서 및 표시 사용자 지정을 지원합니다.
- **3D 터치 게임패드, 16개 이상의 테마 및 레이아웃 편집기:** 입체 3D 방향키, 아날로그 스틱, 오목 버튼, 16개 이상의 스타일 (`48K 고무 키`, `128K 토스트랙`, `Scorpion 스틸`, `Sinclair QL Microdrive`, `SAM Coupe 마젠타`, `벚꽃`), 빠른 스크린샷 버튼, `15 Hz` 터보 연사, `QAOP + 스페이스` 프로토콜 및 화면 기하학 편집을 제공합니다.
- **깔끔한 게임 화면과 11개 언어 완전 지원:** 게임 화면 상단의 상시 `STORM CORE` 텔레메트리 문구를 제거하고 모든 신규 UI를 `11`개 언어로 번역했습니다.

## हिन्दी
- **3D शेल डिफ़ॉल्ट बंद और बिना ओवरलैप स्क्रीन सेटिंग्स:** Android और Windows पर 3D कंसोल शेल डिफ़ॉल्ट रूप से बंद है (सेटिंग्स से चालू किया जा सकता है), और स्क्रीन ज्यामिति सेटिंग्स अब बिना बटन व स्लाइडर ओवरलैप वाले साफ़ संवाद में खुलती हैं।
- **STORM GAMES WORLD 10-प्लेटफ़ॉर्म समानता (`Android` और `Windows`):** गेम्स, अनुवाद और अपडेट टैब में फ़िल्टर चिप्स और कार्ड बैज बिना संक्षिप्त कोड के सभी 10 पूर्ण सिस्टम नाम (`Sinclair ZX Spectrum`, `Sinclair ZX Spectrum Next`, `Pentagon 128`, `Scorpion ZS-256`, `ATM Turbo`, `Sinclair ZX80`, `Sinclair ZX81`, `Sinclair QL`, `MGT SAM Coupe`, `Jupiter Ace`) दिखाते हैं।
- **नया पॉज़ मेनू (`Android` और `Windows`):** 4-स्लॉट क्विक सेव ग्रिड/कैरोसेल, 2-कॉलम एक्शन टाइलें, सत्र अवधि टाइमर, सॉफ्ट/हार्ड रीसेट व निकास पुष्टि, और मेनू आइटम क्रम व दृश्यता संपादक।
- **3D टच गेमपैड, 16+ बटन थीम और लेआउट संपादक:** 3D डी-पैड, एनालॉग स्टिक, अवतल बटन, 16+ स्टाइल (`48K रबर कुंजी`, `128K टोस्टरैक`, `Scorpion स्टील`, `Sinclair QL Microdrive`, `SAM Coupe मैजेंटा`, `सकुरा ब्लॉसम`), त्वरित स्क्रीनशॉट बटन, `15 Hz` टर्बो फायर, `QAOP + स्पेस` प्रोटोकॉल और स्क्रीन ज्यामिति संपादक।
- **साफ़ गेमप्ले स्क्रीन और पूर्ण 11-भाषा अनुवाद:** गेमप्ले के ऊपर स्थायी `STORM CORE` टेलीमेट्री पंक्ति हटा दी गई और सभी नए UI टेक्स्ट `11` भाषाओं में अनुवादित किए गए।

---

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
