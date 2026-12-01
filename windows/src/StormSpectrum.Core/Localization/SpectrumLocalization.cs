// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using System.Globalization;

namespace StormSpectrum.Core.Localization;

public sealed record SpectrumLanguageInfo(string Code, string NativeName, string EnglishName);

/// <summary>
/// 11-language localization dictionary for STORM SPECTRUM 1.0.0
/// (en, ru, uk, de, es, fr, it, ja, ko, pt-BR, zh-CN).
/// Zero v-prefix on versions, zero em-dashes/en-dashes.
/// </summary>
public static class SpectrumLoc
{
    public const string AppVersion = "1.0.0";

    public static event Action<string>? LanguageChanged;

    public static readonly IReadOnlyList<SpectrumLanguageInfo> SupportedLanguages =
    [
        new("en", "English", "English"),
        new("ru", "Русский", "Russian"),
        new("uk", "Українська", "Ukrainian"),
        new("de", "Deutsch", "German"),
        new("es", "Español", "Spanish"),
        new("fr", "Français", "French"),
        new("it", "Italiano", "Italian"),
        new("ja", "日本語", "Japanese"),
        new("ko", "한국어", "Korean"),
        new("pt-BR", "Português (Brasil)", "Portuguese (Brazil)"),
        new("zh-CN", "简体中文", "Chinese (Simplified)")
    ];

    private static string s_currentLanguage = DetectInitialLanguage();

    public static string CurrentLanguage
    {
        get => s_currentLanguage;
        set
        {
            string norm = NormalizeCode(value);
            if (!string.IsNullOrEmpty(norm) && !string.Equals(s_currentLanguage, norm, StringComparison.OrdinalIgnoreCase))
            {
                s_currentLanguage = norm;
                LanguageChanged?.Invoke(norm);
            }
        }
    }

    private static string NormalizeCode(string? raw)
    {
        if (string.IsNullOrWhiteSpace(raw)) return "en";
        string c = raw.Trim().Replace('_', '-');
        foreach (var l in SupportedLanguages)
        {
            if (string.Equals(l.Code, c, StringComparison.OrdinalIgnoreCase)) return l.Code;
        }
        string two = c.Split('-')[0].ToLowerInvariant();
        return two switch
        {
            "pt" => "pt-BR",
            "zh" => "zh-CN",
            _ => SupportedLanguages.FirstOrDefault(l => l.Code.Equals(two, StringComparison.OrdinalIgnoreCase))?.Code ?? "en"
        };
    }

    private static string DetectInitialLanguage()
    {
        string name = CultureInfo.CurrentUICulture.Name;
        return NormalizeCode(name);
    }

    public static string T(string key) => Get(key);

    public static string Format(string key, params object[] args)
    {
        string fmt = T(key);
        try { return string.Format(CultureInfo.CurrentCulture, fmt, args); }
        catch { return fmt; }
    }

    public static string FormatGamesCount(int count)
    {
        int n = Math.Abs(count);
        int rem100 = n % 100;
        int rem10 = n % 10;
        return s_currentLanguage switch
        {
            "ru" => (rem100 is >= 11 and <= 19)
                ? $"{count} игр"
                : rem10 == 1 ? $"{count} игра" : (rem10 is >= 2 and <= 4 ? $"{count} игры" : $"{count} игр"),
            "uk" => (rem100 is >= 11 and <= 19)
                ? $"{count} ігор"
                : rem10 == 1 ? $"{count} гра" : (rem10 is >= 2 and <= 4 ? $"{count} гри" : $"{count} ігор"),
            "de" => count == 1 ? $"{count} Spiel" : $"{count} Spiele",
            "fr" => count == 1 ? $"{count} jeu" : $"{count} jeux",
            "es" => count == 1 ? $"{count} juego" : $"{count} juegos",
            "it" => count == 1 ? $"{count} gioco" : $"{count} giochi",
            "pt-BR" => count == 1 ? $"{count} jogo" : $"{count} jogos",
            "ja" => $"{count} 本",
            "zh-CN" => $"{count} 款游戏",
            "ko" => $"{count}개 게임",
            _ => count == 1 ? $"{count} game" : $"{count} games",
        };
    }

    public static string Get(string key, string? lang = null)
    {
        string target = lang != null ? NormalizeCode(lang) : s_currentLanguage;
        if (s_translations.TryGetValue(target, out var dict) && dict.TryGetValue(key, out var val)) return val;
        if (s_translations.TryGetValue("en", out var en) && en.TryGetValue(key, out var enVal)) return enVal;
        return key;
    }

    private static readonly Dictionary<string, Dictionary<string, string>> s_translations = new(StringComparer.OrdinalIgnoreCase)
    {
        ["en"] = new(StringComparer.OrdinalIgnoreCase)
        {
            ["AppTitle"] = "STORM SPECTRUM",
            ["AppSubtitle"] = "ZX Spectrum, Next, Pentagon, Scorpion, ATM, ZX80/81, QL, SAM Coupe & Jupiter Ace",
            ["MenuFile"] = "File",
            ["MenuEmulation"] = "Emulation",
            ["MenuSkins"] = "Hardware Skins",
            ["MenuSettings"] = "Settings",
            ["MenuHelp"] = "Help",
            ["MenuOpenRom"] = "Open Media File...",
            ["MenuBootBasic"] = "Boot Machine Without Media (BASIC / Forth)",
            ["MenuScanFolder"] = "Add Media Folder...",
            ["MenuRescanLibrary"] = "Rescan Library",
            ["MenuExit"] = "Exit",
            ["MenuResume"] = "Resume",
            ["MenuPause"] = "Pause",
            ["MenuReset"] = "Reset Machine",
            ["MenuQuickSave"] = "Quick Save",
            ["MenuQuickLoad"] = "Quick Load",
            ["MenuCheckUpdates"] = "Check for Updates...",
            ["MenuAbout"] = "About STORM SPECTRUM",
            ["NavLibrary"] = "Library",
            ["NavFavorites"] = "Favorites",
            ["NavRecent"] = "Recent",
            ["NavCatalog"] = "SGW Store",
            ["NavSkins"] = "Skins",
            ["NavAchievements"] = "Achievements",
            ["NavSettings"] = "Settings",
            ["LaunchGame"] = "Launch",
            ["BootBasicBtn"] = "Boot BASIC",
            ["ActionClose"] = "Close",
            ["ActionCancel"] = "Cancel",
            ["TrayReady"] = "Ready to launch",
            ["TrayOpenWindow"] = "Open Main Window",
            ["TrayContinue"] = "Resume Session",
            ["TrayPause"] = "Pause Emulation",
            ["TraySettings"] = "Settings",
            ["TrayExit"] = "Exit",
            ["SearchLibraryPlaceholder"] = "Search games, snapshots, tapes, disks...",
            ["SearchSettingsPlaceholder"] = "Search settings...",
            ["SaveSettingsBtn"] = "Save Settings",
            ["SettingsSavedMsg"] = "Configuration saved",
            ["StatusReady"] = "Ready",
            ["StatusAudioDsp"] = "48 kHz AY / Beeper DSP",
            ["StatusCoresReady"] = "5 Engines + STORM-Compiler Ready",
            ["HudSkinBtn"] = "Skin",
            ["HudKeyboardBtn"] = "Keyboard",
            ["HudTapeBtn"] = "Tape",
            ["HudRewindBtn"] = "Rewind",
            ["HudFastForwardFmt"] = "{0:F0}x",
            ["HudFullscreenBtn"] = "Fullscreen",
            ["HudSaveStateBtn"] = "Save",
            ["HudLoadStateBtn"] = "Load",
            ["HudScreenshotBtn"] = "Shot",
            ["HudPauseBtn"] = "Pause",
            ["HudExitBtn"] = "Stop",
            ["CatalogTitle"] = "STORM GAMES WORLD",
            ["CatalogSubtitle"] = "Official library, Russian translations and automatic game updates across 10 platforms",
            ["CatalogSearchPlaceholder"] = "Search SGW catalog...",
            ["CatalogRefreshBtn"] = "Refresh",
            ["CatalogFilterTranslations"] = "Translations",
            ["CatalogFilterUpdatesFmt"] = "Updates ({0})",
            ["CatalogEmptyMsg"] = "No games found in this category.",
            ["CatalogDownloadBtn"] = "Download",
            ["CatalogUpdateBtn"] = "Update",
            ["CatalogPlayBtn"] = "Play",
            ["PauseBadge"] = "PAUSED",
            ["PauseEscResume"] = "Press ESC to resume or adjust live machine settings",
            ["PauseBtnResume"] = "Resume",
            ["PauseTabSlots"] = "Savestates (10)",
            ["PauseTabTapeDisk"] = "Tape & Disk",
            ["PauseTabSkins"] = "3D Skins",
            ["PauseTabVideo"] = "Video & JIT",
            ["PauseTabAudio"] = "Audio & AY",
            ["PauseTabCheats"] = "POKEs & RAM",
            ["PauseTabRA"] = "RetroAchievements",
            ["TabCompilerBios"] = "STORM-Compiler, Machine & BIOS",
            ["TabVideo"] = "Video, Palettes & Shaders",
            ["TabCoversBadges"] = "Covers & Badges",
            ["TabAudio"] = "Audio, AY-3-8912 & Covox",
            ["TabSkins"] = "3D Hardware Skins (34)",
            ["TabInput"] = "Keyboard, Joystick & Tape",
            ["TabRA"] = "RetroAchievements",
            ["TabThemes"] = "Themes, Language & Updates",
            ["StudioTitle"] = "3D HARDWARE CHASSIS & OVERLAY STUDIO",
            ["StudioSubtitle"] = "Customize 34 authentic 3D Sinclair / Soviet clone chassis skins across all 10 systems",
            ["UpdateCheckTitle"] = "Checking for updates...",
            ["UpdateUpToDate"] = "You are using the latest version",
            ["UpdateAvailableTitle"] = "Update available",
            ["UpdateDownloadInstall"] = "Download and Install",
            ["UpdateOpenBrowser"] = "Open in Browser",
            ["UpdateLater"] = "Later",
            ["UpdateSkipVersion"] = "Skip Version",
            ["UpdateRetry"] = "Retry",
            ["RaCenterTitle"] = "RETROACHIEVEMENTS CENTER",
        },
        ["ru"] = new(StringComparer.OrdinalIgnoreCase)
        {
            ["AppTitle"] = "STORM SPECTRUM",
            ["AppSubtitle"] = "ZX Spectrum, Next, Pentagon, Scorpion, ATM, ZX80/81, QL, SAM Coupe и Jupiter Ace",
            ["MenuFile"] = "Файл",
            ["MenuEmulation"] = "Эмуляция",
            ["MenuSkins"] = "3D-корпусы",
            ["MenuSettings"] = "Настройки",
            ["MenuHelp"] = "Справка",
            ["MenuOpenRom"] = "Открыть образ игры...",
            ["MenuBootBasic"] = "Запустить компьютер без образа (BASIC / Forth)",
            ["MenuScanFolder"] = "Добавить папку с играми...",
            ["MenuRescanLibrary"] = "Пересканировать библиотеку",
            ["MenuExit"] = "Выход",
            ["MenuResume"] = "Продолжить",
            ["MenuPause"] = "Пауза",
            ["MenuReset"] = "Сброс компьютера",
            ["MenuQuickSave"] = "Быстрое сохранение",
            ["MenuQuickLoad"] = "Быстрая загрузка",
            ["MenuCheckUpdates"] = "Проверить обновления...",
            ["MenuAbout"] = "О программе STORM SPECTRUM",
            ["NavLibrary"] = "Библиотека",
            ["NavFavorites"] = "Избранное",
            ["NavRecent"] = "Недавние",
            ["NavCatalog"] = "Каталог SGW",
            ["NavSkins"] = "Корпусы",
            ["NavAchievements"] = "Достижения",
            ["NavSettings"] = "Настройки",
            ["LaunchGame"] = "Запустить",
            ["BootBasicBtn"] = "Запуск BASIC",
            ["ActionClose"] = "Закрыть",
            ["ActionCancel"] = "Отмена",
            ["TrayReady"] = "Готов к запуску",
            ["TrayOpenWindow"] = "Открыть главное окно",
            ["TrayContinue"] = "Продолжить сессию",
            ["TrayPause"] = "Пауза эмуляции",
            ["TraySettings"] = "Настройки",
            ["TrayExit"] = "Выход",
            ["SearchLibraryPlaceholder"] = "Поиск игр, кассет, дисков, снимков...",
            ["SearchSettingsPlaceholder"] = "Поиск настроек...",
            ["SaveSettingsBtn"] = "Сохранить настройки",
            ["SettingsSavedMsg"] = "Конфигурация сохранена",
            ["StatusReady"] = "Готов",
            ["StatusAudioDsp"] = "48 кГц AY / Beeper DSP",
            ["StatusCoresReady"] = "5 ядер и STORM-Compiler готовы",
            ["HudSkinBtn"] = "Корпус",
            ["HudKeyboardBtn"] = "Клавиатура",
            ["HudTapeBtn"] = "Магнитофон",
            ["HudRewindBtn"] = "Перемотка",
            ["HudFastForwardFmt"] = "{0:F0}x",
            ["HudFullscreenBtn"] = "Экран",
            ["HudSaveStateBtn"] = "Сохранить",
            ["HudLoadStateBtn"] = "Загрузить",
            ["HudScreenshotBtn"] = "Снимок",
            ["HudPauseBtn"] = "Пауза",
            ["HudExitBtn"] = "Стоп",
            ["CatalogTitle"] = "STORM GAMES WORLD",
            ["CatalogSubtitle"] = "Официальный каталог игр, переводы и автообновления для 10 платформ",
            ["CatalogSearchPlaceholder"] = "Поиск по каталогу SGW...",
            ["CatalogRefreshBtn"] = "Обновить",
            ["CatalogFilterTranslations"] = "Переводы",
            ["CatalogFilterUpdatesFmt"] = "Обновления ({0})",
            ["CatalogEmptyMsg"] = "В этой категории игр пока не найдено.",
            ["CatalogDownloadBtn"] = "Скачать",
            ["CatalogUpdateBtn"] = "Обновить",
            ["CatalogPlayBtn"] = "Играть",
            ["PauseBadge"] = "ПАУЗА",
            ["PauseEscResume"] = "Нажмите ESC для возврата к игре или настройки машины",
            ["PauseBtnResume"] = "Продолжить",
            ["PauseTabSlots"] = "Слоты (10)",
            ["PauseTabTapeDisk"] = "Кассета и диск",
            ["PauseTabSkins"] = "3D-корпусы",
            ["PauseTabVideo"] = "Видео и JIT",
            ["PauseTabAudio"] = "Звук и AY",
            ["PauseTabCheats"] = "POKE и память",
            ["PauseTabRA"] = "RetroAchievements",
            ["TabCompilerBios"] = "STORM-Compiler, система и BIOS",
            ["TabVideo"] = "Видео, палитры и шейдеры",
            ["TabCoversBadges"] = "Обложки и бейджи",
            ["TabAudio"] = "Звук, AY-3-8912 и Covox",
            ["TabSkins"] = "3D-корпусы систем (34)",
            ["TabInput"] = "Клавиатура, джойстик и кассета",
            ["TabRA"] = "RetroAchievements",
            ["TabThemes"] = "Темы, язык и обновления",
            ["StudioTitle"] = "СТУДИЯ 3D-КОРПУСОВ И ОВЕРЛЕЕВ",
            ["StudioSubtitle"] = "34 процедурных 3D-корпуса Sinclair и советских клонов для всех 10 платформ",
            ["UpdateCheckTitle"] = "Проверка обновлений...",
            ["UpdateUpToDate"] = "Установлена актуальная версия",
            ["UpdateAvailableTitle"] = "Доступно обновление",
            ["UpdateDownloadInstall"] = "Скачать и установить",
            ["UpdateOpenBrowser"] = "Открыть в браузере",
            ["UpdateLater"] = "Позже",
            ["UpdateSkipVersion"] = "Пропустить версию",
            ["UpdateRetry"] = "Повторить",
            ["RaCenterTitle"] = "ЦЕНТР ДОСТИЖЕНИЙ RETROACHIEVEMENTS",
        },
        ["uk"] = new(StringComparer.OrdinalIgnoreCase)
        {
            ["AppTitle"] = "STORM SPECTRUM",
            ["AppSubtitle"] = "ZX Spectrum, Next, Pentagon, Scorpion, ATM, ZX80/81, QL, SAM Coupe та Jupiter Ace",
            ["MenuFile"] = "Файл",
            ["MenuEmulation"] = "Емуляція",
            ["MenuSkins"] = "3D-корпуси",
            ["MenuSettings"] = "Налаштування",
            ["MenuHelp"] = "Довідка",
            ["MenuOpenRom"] = "Відкрити образ гри...",
            ["MenuBootBasic"] = "Запустити без образу (BASIC / Forth)",
            ["MenuScanFolder"] = "Додати папку з іграми...",
            ["MenuRescanLibrary"] = "Пересканувати бібліотеку",
            ["MenuExit"] = "Вихід",
            ["MenuResume"] = "Продовжити",
            ["MenuPause"] = "Пауза",
            ["MenuReset"] = "Скидання",
            ["MenuQuickSave"] = "Швидке збереження",
            ["MenuQuickLoad"] = "Швидке завантаження",
            ["MenuCheckUpdates"] = "Перевірити оновлення...",
            ["MenuAbout"] = "Про STORM SPECTRUM",
            ["NavLibrary"] = "Бібліотека",
            ["NavFavorites"] = "Обране",
            ["NavRecent"] = "Недавні",
            ["NavCatalog"] = "Каталог SGW",
            ["NavSkins"] = "Корпуси",
            ["NavAchievements"] = "Досягнення",
            ["NavSettings"] = "Налаштування",
            ["LaunchGame"] = "Запустити",
            ["BootBasicBtn"] = "Запуск BASIC",
            ["ActionClose"] = "Закрити",
            ["ActionCancel"] = "Скасувати",
            ["TrayReady"] = "Готовий до запуску",
            ["TrayOpenWindow"] = "Відкрити головне вікно",
            ["TrayContinue"] = "Продовжити сесію",
            ["TrayPause"] = "Пауза емуляції",
            ["TraySettings"] = "Налаштування",
            ["TrayExit"] = "Вихід",
            ["SearchLibraryPlaceholder"] = "Пошук ігор, касет, дисків...",
            ["SearchSettingsPlaceholder"] = "Пошук налаштувань...",
            ["SaveSettingsBtn"] = "Зберегти налаштування",
            ["SettingsSavedMsg"] = "Конфігурацію збережено",
            ["StatusReady"] = "Готовий",
            ["HudSkinBtn"] = "Корпус",
            ["HudKeyboardBtn"] = "Клавіатура",
            ["HudTapeBtn"] = "Касета",
            ["HudPauseBtn"] = "Пауза",
            ["HudExitBtn"] = "Стоп",
            ["CatalogFilterTranslations"] = "Переклади",
            ["CatalogFilterUpdatesFmt"] = "Оновлення ({0})",
            ["CatalogDownloadBtn"] = "Завантажити",
            ["CatalogPlayBtn"] = "Грати",
            ["PauseBadge"] = "ПАУЗА",
            ["PauseBtnResume"] = "Продовжити",
            ["UpdateCheckTitle"] = "Перевірка оновлень...",
            ["UpdateUpToDate"] = "Встановлено останню версію",
            ["UpdateAvailableTitle"] = "Доступне оновлення",
            ["UpdateDownloadInstall"] = "Завантажити та встановити",
            ["UpdateLater"] = "Пізніше",
        },
        ["de"] = new(StringComparer.OrdinalIgnoreCase)
        {
            ["MenuFile"] = "Datei",
            ["MenuEmulation"] = "Emulation",
            ["MenuSkins"] = "Gehäuse",
            ["MenuSettings"] = "Einstellungen",
            ["MenuHelp"] = "Hilfe",
            ["NavLibrary"] = "Bibliothek",
            ["NavFavorites"] = "Favoriten",
            ["NavRecent"] = "Zuletzt",
            ["NavCatalog"] = "SGW Store",
            ["NavSkins"] = "Gehäuse",
            ["NavAchievements"] = "Erfolge",
            ["NavSettings"] = "Einstellungen",
            ["LaunchGame"] = "Starten",
            ["SaveSettingsBtn"] = "Einstellungen speichern",
            ["TrayOpenWindow"] = "Hauptfenster öffnen",
            ["TrayContinue"] = "Fortsetzen",
            ["TrayPause"] = "Pause",
            ["TraySettings"] = "Einstellungen",
            ["TrayExit"] = "Beenden",
            ["HudKeyboardBtn"] = "Tastatur",
            ["HudTapeBtn"] = "Kassette",
            ["UpdateAvailableTitle"] = "Aktualisierung verfügbar",
            ["UpdateUpToDate"] = "Aktuelle Version installiert",
        },
        ["es"] = new(StringComparer.OrdinalIgnoreCase)
        {
            ["MenuFile"] = "Archivo",
            ["MenuEmulation"] = "Emulación",
            ["MenuSkins"] = "Carcasas",
            ["MenuSettings"] = "Configuración",
            ["MenuHelp"] = "Ayuda",
            ["NavLibrary"] = "Biblioteca",
            ["NavFavorites"] = "Favoritos",
            ["NavRecent"] = "Recientes",
            ["NavCatalog"] = "Tienda SGW",
            ["NavSkins"] = "Carcasas",
            ["NavAchievements"] = "Logros",
            ["NavSettings"] = "Configuración",
            ["LaunchGame"] = "Jugar",
            ["SaveSettingsBtn"] = "Guardar configuración",
            ["TrayOpenWindow"] = "Abrir ventana principal",
            ["TrayContinue"] = "Continuar",
            ["TrayPause"] = "Pausar",
            ["TraySettings"] = "Configuración",
            ["TrayExit"] = "Salir",
            ["HudKeyboardBtn"] = "Teclado",
            ["HudTapeBtn"] = "Cinta",
            ["UpdateAvailableTitle"] = "Actualización disponible",
            ["UpdateUpToDate"] = "Tienes la última versión",
        },
        ["fr"] = new(StringComparer.OrdinalIgnoreCase)
        {
            ["MenuFile"] = "Fichier",
            ["MenuEmulation"] = "Émulation",
            ["MenuSkins"] = "Coques 3D",
            ["MenuSettings"] = "Paramètres",
            ["MenuHelp"] = "Aide",
            ["NavLibrary"] = "Bibliothèque",
            ["NavFavorites"] = "Favoris",
            ["NavRecent"] = "Récents",
            ["NavCatalog"] = "Catalogue",
            ["NavSkins"] = "Coques",
            ["NavAchievements"] = "Succès",
            ["NavSettings"] = "Paramètres",
            ["LaunchGame"] = "Lancer",
            ["SaveSettingsBtn"] = "Enregistrer",
            ["TrayOpenWindow"] = "Ouvrir la fenêtre principale",
            ["TrayContinue"] = "Reprendre",
            ["TrayPause"] = "Pause",
            ["TraySettings"] = "Paramètres",
            ["TrayExit"] = "Quitter",
            ["HudKeyboardBtn"] = "Clavier",
            ["HudTapeBtn"] = "Cassette",
            ["UpdateAvailableTitle"] = "Mise à jour disponible",
            ["UpdateUpToDate"] = "Vous utilisez la dernière version",
        },
        ["it"] = new(StringComparer.OrdinalIgnoreCase)
        {
            ["MenuFile"] = "File",
            ["MenuEmulation"] = "Emulazione",
            ["MenuSkins"] = "Scocche 3D",
            ["MenuSettings"] = "Impostazioni",
            ["MenuHelp"] = "Aiuto",
            ["NavLibrary"] = "Libreria",
            ["NavFavorites"] = "Preferiti",
            ["NavRecent"] = "Recenti",
            ["NavCatalog"] = "Catalogo",
            ["NavSkins"] = "Scocche",
            ["NavAchievements"] = "Obiettivi",
            ["NavSettings"] = "Impostazioni",
            ["LaunchGame"] = "Avvia",
            ["SaveSettingsBtn"] = "Salva impostazioni",
            ["TrayOpenWindow"] = "Apri finestra principale",
            ["TrayContinue"] = "Continua",
            ["TrayPause"] = "Pausa",
            ["TraySettings"] = "Impostazioni",
            ["TrayExit"] = "Esci",
            ["HudKeyboardBtn"] = "Tastiera",
            ["HudTapeBtn"] = "Cassetta",
            ["UpdateAvailableTitle"] = "Aggiornamento disponibile",
            ["UpdateUpToDate"] = "Versione più recente installata",
        },
        ["ja"] = new(StringComparer.OrdinalIgnoreCase)
        {
            ["MenuFile"] = "ファイル",
            ["MenuEmulation"] = "エミュレーション",
            ["MenuSkins"] = "本体スキン",
            ["MenuSettings"] = "設定",
            ["MenuHelp"] = "ヘルプ",
            ["NavLibrary"] = "ライブラリ",
            ["NavFavorites"] = "お気に入り",
            ["NavRecent"] = "最近",
            ["NavCatalog"] = "SGWストア",
            ["NavSkins"] = "スキン",
            ["NavAchievements"] = "実績",
            ["NavSettings"] = "設定",
            ["LaunchGame"] = "起動",
            ["SaveSettingsBtn"] = "設定を保存",
            ["TrayOpenWindow"] = "メインウィンドウを開く",
            ["TrayContinue"] = "再開",
            ["TrayPause"] = "一時停止",
            ["TraySettings"] = "設定",
            ["TrayExit"] = "終了",
            ["HudKeyboardBtn"] = "キーボード",
            ["HudTapeBtn"] = "テープ",
            ["UpdateAvailableTitle"] = "アップデート利用可能",
            ["UpdateUpToDate"] = "最新バージョンです",
        },
        ["ko"] = new(StringComparer.OrdinalIgnoreCase)
        {
            ["MenuFile"] = "파일",
            ["MenuEmulation"] = "에뮬레이션",
            ["MenuSkins"] = "하드웨어 스킨",
            ["MenuSettings"] = "설정",
            ["MenuHelp"] = "도움말",
            ["NavLibrary"] = "라이브러리",
            ["NavFavorites"] = "즐겨찾기",
            ["NavRecent"] = "최근 항목",
            ["NavCatalog"] = "SGW 스토어",
            ["NavSkins"] = "스킨",
            ["NavAchievements"] = "업적",
            ["NavSettings"] = "설정",
            ["LaunchGame"] = "실행",
            ["SaveSettingsBtn"] = "설정 저장",
            ["TrayOpenWindow"] = "기본 창 열기",
            ["TrayContinue"] = "계속하기",
            ["TrayPause"] = "일시정지",
            ["TraySettings"] = "설정",
            ["TrayExit"] = "종료",
            ["HudKeyboardBtn"] = "키보드",
            ["HudTapeBtn"] = "테이프",
            ["UpdateAvailableTitle"] = "업데이트 사용 가능",
            ["UpdateUpToDate"] = "최신 버전입니다",
        },
        ["pt-BR"] = new(StringComparer.OrdinalIgnoreCase)
        {
            ["MenuFile"] = "Arquivo",
            ["MenuEmulation"] = "Emulação",
            ["MenuSkins"] = "Gabinetes 3D",
            ["MenuSettings"] = "Configurações",
            ["MenuHelp"] = "Ajuda",
            ["NavLibrary"] = "Biblioteca",
            ["NavFavorites"] = "Favoritos",
            ["NavRecent"] = "Recentes",
            ["NavCatalog"] = "Loja SGW",
            ["NavSkins"] = "Skins",
            ["NavAchievements"] = "Conquistas",
            ["NavSettings"] = "Configurações",
            ["LaunchGame"] = "Executar",
            ["SaveSettingsBtn"] = "Salvar configurações",
            ["TrayOpenWindow"] = "Abrir janela principal",
            ["TrayContinue"] = "Continuar",
            ["TrayPause"] = "Pausar",
            ["TraySettings"] = "Configurações",
            ["TrayExit"] = "Sair",
            ["HudKeyboardBtn"] = "Teclado",
            ["HudTapeBtn"] = "Fita",
            ["UpdateAvailableTitle"] = "Atualização disponível",
            ["UpdateUpToDate"] = "Você está na versão mais recente",
        },
        ["zh-CN"] = new(StringComparer.OrdinalIgnoreCase)
        {
            ["MenuFile"] = "文件",
            ["MenuEmulation"] = "模拟",
            ["MenuSkins"] = "3D外壳",
            ["MenuSettings"] = "设置",
            ["MenuHelp"] = "帮助",
            ["NavLibrary"] = "游戏库",
            ["NavFavorites"] = "收藏夹",
            ["NavRecent"] = "最近运行",
            ["NavCatalog"] = "SGW商店",
            ["NavSkins"] = "外观",
            ["NavAchievements"] = "成就",
            ["NavSettings"] = "设置",
            ["LaunchGame"] = "启动",
            ["SaveSettingsBtn"] = "保存设置",
            ["TrayOpenWindow"] = "打开主窗口",
            ["TrayContinue"] = "继续",
            ["TrayPause"] = "暂停",
            ["TraySettings"] = "设置",
            ["TrayExit"] = "退出",
            ["HudKeyboardBtn"] = "键盘",
            ["HudTapeBtn"] = "磁带",
            ["UpdateAvailableTitle"] = "发现新版本",
            ["UpdateUpToDate"] = "当前已是最新版本",
        }
    };
}
