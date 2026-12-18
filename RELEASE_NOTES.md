# STORM SPECTRUM 1.11.9

## Русский (RU)
- **Поддержка кастомных драйверов MTK/Mali Vulkan и MaliSX2:** устранена блокировка проверки `/dev/mali0` политикой SELinux на Android 11+ (определение MaliSX2 по архитектуре GPU), добавлен резервный поиск библиотек `panvkPreferred` для архивов без `libraryName` в `meta.json`.
- **Кристально чистый звук и стабильность Android 13 / TV Box:** полностью устранены принудительные глухие low-pass фильтры звука и инверсия Oboe DRC (возвращено чистое звучание эталона 1.3.0), перенесены защита пересоздания Vulkan-семафоров, безопасный жизненный цикл пользовательских ICD-драйверов (`safe_close_vk_lib`), единственная активная видеоповерхность и троттленный ADPF, исключающие белый экран и вылеты на Android 13 и ТВ-приставках.
- **Истинно замедленная перемотка Rewind:** скорость 0.5x откалибрована до плавного покадрового замедления (~6 кадров/сек назад с учетом интервала снимков) для миллисекундного контроля, сохранены единые 3 жеста (короткое нажатие, удержание, двойной клик для кругового меню скорости) для Ускорения и Перемотки.
- **Крупные горячие клавиши и идеальные оверлеи:** горячие клавиши в горизонтальном режиме увеличены в 1.5+ раза (от 44dp) с гарантированным резервом пространства без наложения и обрезки кнопок платформ (MIC, COIN, L/R, ZL/ZR), во всех эмуляторах применена единая прямоугольная портретная панель горячих клавиш и аутентичная ровная геометрия реальных контроллеров без наклонов.
- **Полная унификация главного экрана, Настроек и Windows x64:** внедрена единая строка сортировки в стиле STORM GCW (выпадающий список с иконками A-Z, Недавние, По времени, Платформа + счетчик игр + Сетка/Список), двойные выпадающие фильтры Категорий и Платформ с иконками, единый 12-раздельный хаб Настроек, 5 канонических профилей STORM COMPILER, 4 профиля производительности, очищенные рабочие шейдеры и уникальные безели.
- **Платформенные улучшения STORM SPECTRUM:** Панель горячих клавиш обновлена цветными иконками, плавными анимациями нажатий и подсветкой по эталону STORM NES; в меню паузы подключены цветные значки StormPauseTileIcon; темой по умолчанию установлена Cyber Dark; кнопка выхода увеличена до 22dp и скрыта на телефонах и планшетах; удалена дублирующая плашка обновлений SGW, добавлены выпадающий фильтр MOD с уникальными иконками и полноширинная панель Сортировки с 4 новыми иконками, уменьшен заголовок, все метки JIT приведены к STORM COMPILER (280 правил EQ8 Ultra).

## English (EN)
- **MTK/Mali Vulkan & MaliSX2 Driver Support:** removed SELinux-fragile `/dev/mali0` gate blocking MaliSX2 detection on Android 11+ devices and added `panvkPreferred` library fallback when custom driver packages omit `libraryName` in `meta.json`.
- **Crystal-Clear Audio & Android 13 / TV Box Stability:** eliminated forced muffled audio low-pass filters and Oboe DRC issues (restoring crystal-clear 1.3.0-grade fidelity), deployed Vulkan acquire semaphore recreation, safe custom ICD lifecycle (`safe_close_vk_lib`), single active video surface allocation, and throttled ADPF to eliminate 2-3 minute white-screen exits on Android 13 TV boxes.
- **True Slow-Motion Rewind Calibration:** calibrated 0.5x rewind to smooth millisecond-accurate slow motion (~6 game frames/sec backward, capture-interval compensated) with unified 3-gesture controls (tap toggle, hold momentary, double-tap radial speed wheel) for both Fast-Forward and Rewind.
- **Larger Landscape Hotkeys & Authentic Overlays:** enlarged landscape wing hotkeys by 1.5x+ (>= 44dp) with dedicated clearance preventing MIC/COIN/shoulder overlap, unified edge-to-edge rectangular portrait hotkey bars, and authentic straight real-hardware controller geometry across all platforms.
- **Full Home, Settings & Windows x64 Unification:** unified STORM GCW-style Sort Bar (icon dropdown + game counter + Grid/List toggle), dual Category + Platform icon dropdowns, 12-section Settings hub, 5 canonical STORM COMPILER modes, 4 Performance modes, deduplicated working shaders, and unique platform bezels.
- **STORM SPECTRUM Highlights:** Upgraded in-game hotkey bar with colored icons, press animations, and active glow matching STORM NES; enabled colored StormPauseTileIcon badges in Pause Menu; set Cyber Dark as default theme; enlarged Exit icon to 22dp and gated it to Android TV; removed top SGW banner, added MOD dropdown with unique icons, full-width Sort bar with 4 new icons, compact title, unified all JIT labels to STORM COMPILER, and hardened SGW URI encoding (280-rule EQ8 Ultra).

## Español (ES)
- **STORM SPECTRUM 1.11.9:** Audio cristalino sin filtro low-pass forzado, estabilidad total en Android 13 y TV Box (semaforos Vulkan y superficie unica), rebobinado 0.5x en camara lenta real, teclas rapidas horizontales 1.5x mas grandes sin solapamiento, barra de ordenacion unificada estilo STORM GCW, 12 secciones de Ajustes y paridad completa en Windows x64. Incluye soporte mejorado para drivers Vulkan MaliSX2/PanVK en MTK/Mali sin bloqueo SELinux.

## Français (FR)
- **STORM SPECTRUM 1.11.9:** Audio cristallin sans filtre passe-bas force, stabilite Android 13 / TV Box (semaphores Vulkan et surface unique), rembobinage 0.5x au ralenti precis, raccourcis paysage agrandis 1.5x sans chevauchement, barre de tri unifiee style STORM GCW, 12 sections de Parametres et parite Windows x64 complete. Inclut le support ameliore des pilotes Vulkan MaliSX2/PanVK sur MTK/Mali sans blocage SELinux.

## Deutsch (DE)
- **STORM SPECTRUM 1.11.9:** Kristallklarer Ton ohne erzwungenen Tiefpassfilter, volle Android 13 / TV-Box-Stabilitaet (Vulkan-Semaphoren und Einzelflaeche), echtes Zeitlupen-Rewind bei 0.5x, 1.5x groessere Querformat-Hotkeys ohne Ueberlappung, einheitliche STORM GCW-Sortierleiste, 12 Einstellungsbereiche und Windows x64 Paritaet. Enthaelt verbesserte Unterstuetzung fuer MTK/Mali Vulkan- und MaliSX2/PanVK-Treiber ohne SELinux-Blockade.

## Italiano (IT)
- **STORM SPECTRUM 1.11.9:** Audio cristallino senza filtro passa-basso forzato, stabilita completa su Android 13 e TV Box (semafori Vulkan e superficie singola), riavvolgimento 0.5x al rallentatore reale, tasti rapidi orizzontali 1.5x piu grandi senza sovrapposizioni, barra ordinamento stile STORM GCW, 12 sezioni Impostazioni e parita Windows x64. Include supporto migliorato per i driver Vulkan MaliSX2/PanVK su MTK/Mali senza blocchi SELinux.

## Português (PT-BR)
- **STORM SPECTRUM 1.11.9:** Audio cristalino sem filtro passa-baixa forcado, estabilidade total no Android 13 e TV Box (semaforos Vulkan e superficie unica), retrocesso 0.5x em camera lenta real, atalhos horizontais 1.5x maiores sem sobreposicao, barra de ordenacao unificada estilo STORM GCW, 12 secoes de Configuracoes e paridade Windows x64. Inclui suporte aprimorado para drivers Vulkan MaliSX2/PanVK em MTK/Mali sem bloqueio SELinux.

## Bahasa Indonesia (ID)
- **STORM SPECTRUM 1.11.9:** Audio jernih tanpa filter low-pass paksa, stabilitas penuh Android 13 / TV Box (semafor Vulkan dan permukaan tunggal), rewind 0.5x gerak lambat presisi, tombol pintas lanskap 1.5x lebih besar tanpa tumpang tindih, bilah urut terpadu gaya STORM GCW, 12 halaman Pengaturan, dan paritas Windows x64. Menyertakan dukungan driver Vulkan MaliSX2/PanVK untuk MTK/Mali tanpa hambatan SELinux.

## 日本語 (JA)
- **STORM SPECTRUM 1.11.9:** 強制ローパスフィルタを除去したクリアな音質、Android 13 / TV Box向けVulkanセマフォ再生成・単一サーフェスによる安定化、真のスローモーション0.5x巻き戻し、重なりのない1.5倍大型横画面ホットキー、STORM GCW形式の並び替えバー、12カテゴリ統一設定およびWindows x64完全統一を実現しました。 SELinux制限を回避したMTK/Mali向けMaliSX2/PanVKカスタムドライバ検出にも対応しました。

## 한국어 (KO)
- **STORM SPECTRUM 1.11.9:** 강제 로우패스 필터를 제거한 선명한 오디오, Android 13 / TV 박스 안정화(Vulkan 세마포어 재생성 및 단일 서피스), 진정한 슬로우모션 0.5x 되감기, 겹침 없는 1.5배 대형 가로 핫키, STORM GCW 스타일 정렬 바, 12개 통합 설정 페이지 및 Windows x64 완전 통일을 적용했습니다. SELinux 차단을 우회한 MTK/Mali용 MaliSX2/PanVK 커스텀 드라이버 지원이 강화되었습니다.

## 简体中文 (ZH-Hans)
- **STORM SPECTRUM 1.11.9:** 彻底移除强制闷音低通滤波并恢复清澈音质，全面加固 Android 13 与电视盒子稳定性（Vulkan 信号量重建与单一画面层），精准校准 0.5x 慢动作倒带，横屏快捷键放大 1.5 倍以上且零重叠，统一 STORM GCW 风格排序栏、12 大设置页面及 Windows x64 完整体验。 新增绕过 SELinux 限制的 MTK/Mali Vulkan 与 MaliSX2/PanVK 驱动兼容支持。

## हिन्दी (HI)
- **STORM SPECTRUM 1.11.9:** जबरन मफल लो-पास ऑडियो हटाकर साफ ध्वनि, Android 13 और TV Box स्थिरता (Vulkan सेमाफोर और सिंगल सरफेस), सटीक स्लो-मोशन 0.5x रिवाइंड, बिना ओवरलैप 1.5x बड़े लैंडस्केप हॉटकी, STORM GCW शैली की सॉर्ट बार, 12 एकीकृत सेटिंग पेज और Windows x64 पूर्ण समानता जोड़ी गई है। SELinux बाधा के बिना MTK/Mali Vulkan और MaliSX2/PanVK कस्टम ड्राइवर सपोर्ट जोड़ा गया है।

---

# STORM SPECTRUM 1.11.3

## English
- **STORM GAMES WORLD Platform Icons**: Added authentic hardware platform icons across all 10 Sinclair and ZX-family filters in the STORM GAMES WORLD catalog on Android and Windows.
- **Direct Play from STORM GAMES WORLD**: Added an opt-in Library setting to display STORM GAMES WORLD catalog games right inside the main library and stream them on launch into a bounded LRU cache without modifying user ROM folders.
- **Safe Game Deletion**: Added long-press (Android) and right-click context menu (Windows) game deletion with confirmation dialog, exclusive companion file cleanup, and SAF permission verification.
- **Full MicroSD & USB OTG Support**: Hardened removable storage scanning and SAF folder access across Android and Windows (including inaccessible system folder skipping and preserving library entries for temporarily disconnected USB/SD drives).

## Русский
- **Иконки платформ в STORM GAMES WORLD**: добавлены фирменные иконки всех 10 платформ Sinclair и ZX-семейства на фильтрах каталога STORM GAMES WORLD на Android и Windows.
- **Запуск игр из STORM GAMES WORLD напрямую**: добавлена опциональная настройка в разделе Библиотека, позволяющая показывать игры каталога в общей библиотеке и подгружать их при запуске во временный LRU-кэш без записи в папки с играми.
- **Безопасное удаление игр**: добавлено удаление игры через долгое нажатие (Android) и контекстное меню ПКМ (Windows) с подтверждением, очисткой связанных файлов и проверкой прав SAF.
- **Полная поддержка MicroSD и USB OTG**: улучшено сканирование съёмных накопителей и SAF-доступа на Android и Windows (обход системных папок и сохранение библиотеки при временном отключении USB/SD-дисков).

## Español
- **Iconos de plataforma en STORM GAMES WORLD**: agregados iconos de hardware para las 10 plataformas Sinclair y ZX en los filtros del catalogo STORM GAMES WORLD en Android y Windows.
- **Inicio directo desde STORM GAMES WORLD**: nueva opcion en Biblioteca para mostrar juegos del catalogo en la biblioteca principal y transmitirlos a una cache LRU temporal al iniciar sin modificar tus carpetas de ROM.
- **Eliminacion segura de juegos**: eliminacion con confirmacion mediante pulsacion larga (Android) y menu contextual (Windows), con limpieza segura de archivos complementarios y validacion SAF.
- **Soporte completo para MicroSD y USB OTG**: escaneo reforzado de unidades extraibles en Android y Windows, omitiendo carpetas protegidas del sistema y conservando juegos de unidades USB/SD desconectadas temporalmente.

## Français
- **Icones de plateforme dans STORM GAMES WORLD**: ajout des icones materielles pour les 10 plateformes Sinclair et ZX dans les filtres du catalogue STORM GAMES WORLD sur Android et Windows.
- **Lancement direct depuis STORM GAMES WORLD**: nouvelle option dans Bibliotheque pour afficher les jeux du catalogue et les diffuser au lancement dans un cache LRU temporaire sans modifier vos dossiers ROM.
- **Suppression securisee des jeux**: suppression avec confirmation par appui long (Android) et menu contextuel clic droit (Windows), nettoyage sur des fichiers associes et verification des permissions SAF.
- **Prise en charge complete MicroSD et USB OTG**: analyse fiable du stockage amovible sur Android et Windows, ignorant les dossiers systeme proteges et preservant la bibliotheque lors de la deconnexion temporaire d'un disque USB/SD.

## Deutsch
- **Plattform-Icons in STORM GAMES WORLD**: Eigene Hardware-Icons fuer alle 10 Sinclair- und ZX-Plattformen in den Filtern des STORM GAMES WORLD-Katalogs unter Android und Windows hinzugefuegt.
- **Direktstart aus STORM GAMES WORLD**: Neue Bibliotheksoption zeigt Katalogspiele direkt in der Hauptbibliothek an und streamt sie beim Start in einen begrenzten LRU-Cache, ohne lokale ROM-Ordner zu veraendern.
- **Sicheres Loeschen von Spielen**: Loeschen per langem Druck (Android) und Rechtsklick-Kontextmenue (Windows) mit Bestaetigungsdialog, sicherer Bereinigung zugehoeriger Dateien und SAF-Berechtigungspruefung.
- **Volle MicroSD- & USB-OTG-Unterstuetzung**: Verbessertes Scannen von Wechseldatentraegern unter Android und Windows inklusive Ueberspringen geschuetzter Systemordner und Erhalt von Eintraegen getrennter USB/SD-Laufwerke.

## Italiano
- **Icone piattaforma in STORM GAMES WORLD**: aggiunte icone hardware dedicate per tutte le 10 piattaforme Sinclair e ZX nei filtri del catalogo STORM GAMES WORLD su Android e Windows.
- **Avvio diretto da STORM GAMES WORLD**: nuova opzione in Libreria per mostrare i giochi del catalogo nella libreria principale e scaricarli in una cache LRU temporanea all'avvio senza modificare le cartelle ROM.
- **Eliminazione sicura dei giochi**: rimozione con conferma tramite pressione prolungata (Android) e menu contestuale con tasto destro (Windows), pulizia sicura dei file associati e verifica SAF.
- **Supporto completo MicroSD e USB OTG**: scansione migliorata delle unita rimovibili su Android e Windows, saltando cartelle di sistema protette e conservando i giochi su unita USB/SD temporaneamente scollegate.

## Português (BR)
- **Icones de plataforma no STORM GAMES WORLD**: adicionados icones dedicados para todas as 10 plataformas Sinclair e familia ZX nos filtros do catalogo STORM GAMES WORLD no Android e Windows.
- **Inicio direto do STORM GAMES WORLD**: nova opcao em Biblioteca para exibir jogos do catalogo na biblioteca principal e transmitir para um cache LRU temporario ao iniciar sem alterar pastas de ROM.
- **Exclusao segura de jogos**: remocao com confirmacao por toque longo (Android) e menu de contexto com botao direito (Windows), limpeza segura de arquivos associados e verificacao SAF.
- **Suporte total a MicroSD e USB OTG**: varredura aprimorada de armazenamento removivel no Android e Windows, ignorando pastas protegidas do sistema e preservando jogos de unidades USB/SD desconectadas temporariamente.

## Bahasa Indonesia
- **Ikon Platform di STORM GAMES WORLD**: menambahkan ikon perangkat keras untuk semua 10 platform Sinclair dan keluarga ZX pada filter katalog STORM GAMES WORLD di Android dan Windows.
- **Main Langsung dari STORM GAMES WORLD**: opsi baru di Pustaka untuk menampilkan game katalog langsung di pustaka utama dan mengunduhnya ke cache LRU sementara saat dijalankan tanpa mengubah folder ROM.
- **Penghapusan Game Aman**: hapus game melalui tekan lama (Android) dan menu klik kanan (Windows) dengan dialog konfirmasi, pembersihan file pendamping aman, serta pemeriksaan izin SAF.
- **Dukungan Penuh MicroSD & USB OTG**: pemindaian penyimpanan eksternal lebih andal di Android dan Windows, melewati folder sistem terproteksi dan mempertahankan daftar game saat drive USB/SD dilepas sementara.

## 日本語
- **STORM GAMES WORLD プラットフォームアイコン**: Android と Windows の STORM GAMES WORLD カタログフィルターに全10機種の Sinclair/ZX プラットフォームアイコンを追加しました。
- **STORM GAMES WORLD からの直接起動**: ライブラリ設定にオプションを追加し、カタログのゲームをメインライブラリに表示して起動時に一時 LRU キャッシュへ読み込めるようにしました(ローカル ROM フォルダは変更しません)。
- **安全なゲーム削除**: 長押し(Android)および右クリックメニュー(Windows)から確認ダイアログ付きで削除でき、関連ファイル整理と SAF 権限チェックに対応しました。
- **MicroSD / USB OTG 完全対応**: Android と Windows でリムーバブルストレージのスキャンを強化し、システム保護フォルダのスキップと一時取り外しドライブのライブラリ保持に対応しました。

## 한국어
- **STORM GAMES WORLD 플랫폼 아이콘**: Android 및 Windows의 STORM GAMES WORLD 카탈로그 필터에 Sinclair 및 ZX 계열 10개 플랫폼 아이콘을 모두 추가했습니다.
- **STORM GAMES WORLD 바로 실행**: 라이브러리 설정 옵션을 통해 카탈로그 게임을 메인 라이브러리에 표시하고 로컬 ROM 폴더를 변경하지 않고 실행 시 임시 LRU 캐시로 스트리밍합니다.
- **안전한 게임 삭제**: 길게 누르기(Android) 및 우클릭 컨텍스트 메뉴(Windows)에서 확인 대화상자, 안전 연관 파일 정리, SAF 권한 검사를 거쳐 게임을 삭제할 수 있습니다.
- **MicroSD 및 USB OTG 완벽 지원**: Android 및 Windows에서 이동식 저장소 스캔을 강화하여 시스템 보호 폴더를 건너뛰고 임시 분리된 USB/SD 드라이브의 라이브러리를 유지합니다.

## 简体中文
- **STORM GAMES WORLD 平台图标**: 在 Android 和 Windows 的 STORM GAMES WORLD 目录筛选器中为全部 10 个 Sinclair 与 ZX 平台添加专属硬件图标。
- **从 STORM GAMES WORLD 直接启动**: 在游戏库设置中新增开关，可将目录游戏直接显示在主游戏库中，并在启动时加载到临时 LRU 缓存，不修改本地 ROM 文件夹。
- **安全删除游戏**: 支持长按(Android)与右键菜单(Windows)带确认框删除游戏，安全清理关联文件并校验 SAF 写入权限。
- **完整支持 MicroSD 与 USB OTG**: 增强 Android 与 Windows 移动存储扫描，跳过受保护系统目录并在临时拔出 USB/SD 设备时保留游戏库记录。

## हिन्दी
- **STORM GAMES WORLD प्लेटफ़ॉर्म आइकन**: Android और Windows पर STORM GAMES WORLD कैटलॉग फ़िल्टर में सभी 10 Sinclair और ZX प्लेटफ़ॉर्म के लिए समर्पित आइकन जोड़े गए।
- **STORM GAMES WORLD से सीधा लॉन्च**: लाइब्रेरी सेटिंग्स में नया विकल्प जोड़ा गया है जिससे कैटलॉग गेम मुख्य लाइब्रेरी में दिखते हैं और ROM फ़ोल्डर बदले बिना लॉन्च पर अस्थायी LRU कैश में स्ट्रीम होते हैं।
- **सुरक्षित गेम हटाना**: पुष्टि संवाद, सुरक्षित सहयोगी फ़ाइल सफाई और SAF अनुमति जांच के साथ लॉन्ग-प्रेस (Android) और राइट-क्लिक मेनू (Windows) से गेम हटाने की सुविधा।
- **पूर्ण MicroSD और USB OTG समर्थन**: Android और Windows पर रिमूवेबल स्टोरेज स्कैनिंग को मजबूत किया गया, सुरक्षित सिस्टम फ़ोल्डर को छोड़कर और अस्थायी रूप से डिस्कनेक्ट USB/SD ड्राइव की लाइब्रेरी सुरक्षित रखते हुए।
