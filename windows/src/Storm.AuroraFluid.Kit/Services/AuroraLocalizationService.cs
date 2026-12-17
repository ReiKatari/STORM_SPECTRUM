// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using System;
using System.Collections.Generic;
using System.Globalization;

namespace Storm.AuroraFluid.Kit.Services;

/// <summary>
/// Predefined canonical languages supported across the STORM ecosystem.
/// </summary>
public enum AuroraLanguage
{
    Russian,     // ru
    English,     // en
    Ukrainian,   // uk
    German,      // de
    French,      // fr
    Chinese,     // zh-CN
    Korean,      // ko
    Japanese,    // ja
    Spanish,     // es
    Italian,     // it
    Portuguese,  // pt-BR
    Indonesian,  // id
    Hindi        // hi
}

/// <summary>
/// Universal multi-language localization service for STORM applications.
/// Supports all 11+ languages, OS Culture auto-detection, strict dd.MM.yyyy / HH:mm formatting,
/// and Russian/Ukrainian 3-form pluralization.
/// </summary>
public sealed class AuroraLocalizationService
{
    private static readonly Lazy<AuroraLocalizationService> s_lazyInstance = new(() => new AuroraLocalizationService());
    public static AuroraLocalizationService Instance => s_lazyInstance.Value;

    public AuroraLanguage CurrentLanguage { get; private set; }

    public event Action<AuroraLanguage>? LanguageChanged;

    private readonly Dictionary<AuroraLanguage, Dictionary<string, string>> _stringTables = new();

    private AuroraLocalizationService()
    {
        InitializeStringTables();
        CurrentLanguage = DetectSystemLanguage();
    }

    private static AuroraLanguage DetectSystemLanguage()
    {
        var twoLetter = CultureInfo.CurrentUICulture.TwoLetterISOLanguageName.ToLowerInvariant();
        return twoLetter switch
        {
            "ru" => AuroraLanguage.Russian,
            "uk" => AuroraLanguage.Ukrainian,
            "de" => AuroraLanguage.German,
            "fr" => AuroraLanguage.French,
            "zh" => AuroraLanguage.Chinese,
            "ko" => AuroraLanguage.Korean,
            "ja" => AuroraLanguage.Japanese,
            "es" => AuroraLanguage.Spanish,
            "it" => AuroraLanguage.Italian,
            "pt" => AuroraLanguage.Portuguese,
            "id" or "in" => AuroraLanguage.Indonesian,
            "hi" => AuroraLanguage.Hindi,
            _ => AuroraLanguage.English
        };
    }

    public void SetLanguage(AuroraLanguage language)
    {
        if (CurrentLanguage != language)
        {
            CurrentLanguage = language;
            LanguageChanged?.Invoke(CurrentLanguage);
        }
    }

    public void SetLanguageCode(string? isoCode)
    {
        var code = (isoCode ?? string.Empty).Trim().ToLowerInvariant().Replace('_', '-');
        if (code.Contains('-')) code = code.Split('-')[0];
        var lang = code switch
        {
            "ru" => AuroraLanguage.Russian,
            "uk" => AuroraLanguage.Ukrainian,
            "de" => AuroraLanguage.German,
            "fr" => AuroraLanguage.French,
            "zh" => AuroraLanguage.Chinese,
            "ko" => AuroraLanguage.Korean,
            "ja" => AuroraLanguage.Japanese,
            "es" => AuroraLanguage.Spanish,
            "it" => AuroraLanguage.Italian,
            "pt" => AuroraLanguage.Portuguese,
            "id" or "in" => AuroraLanguage.Indonesian,
            "hi" => AuroraLanguage.Hindi,
            _ => AuroraLanguage.English
        };
        SetLanguage(lang);
    }

    public string GetString(string key, string? defaultValue = null)
    {
        if (_stringTables.TryGetValue(CurrentLanguage, out var table) && table.TryGetValue(key, out var val))
        {
            return val;
        }

        if (CurrentLanguage != AuroraLanguage.English &&
            _stringTables.TryGetValue(AuroraLanguage.English, out var enTable) &&
            enTable.TryGetValue(key, out var enVal))
        {
            return enVal;
        }

        return defaultValue ?? key;
    }

    public static string FormatDate(DateTime date) => date.ToString("dd.MM.yyyy", CultureInfo.InvariantCulture);

    public static string FormatTime(DateTime time) => time.ToString("HH:mm", CultureInfo.InvariantCulture);

    public static string GetRussianPlural(int count, string one, string few, string many)
    {
        int n = Math.Abs(count);
        int rem100 = n % 100;
        int rem10 = n % 10;

        if (rem100 >= 11 && rem100 <= 19) return many;
        if (rem10 == 1) return one;
        if (rem10 >= 2 && rem10 <= 4) return few;
        return many;
    }

    private void InitializeStringTables()
    {
        _stringTables[AuroraLanguage.Russian] = new(StringComparer.OrdinalIgnoreCase)
        {
            ["AppTitle"] = "STORM SPECTRUM",
            ["Play"] = "Играть",
            ["Pause"] = "Пауза",
            ["Stop"] = "Остановить",
            ["Settings"] = "Настройки",
            ["Library"] = "Библиотека",
            ["Favorites"] = "Избранное",
            ["Recent"] = "Недавние игры",
            ["Search"] = "Поиск по библиотеке...",
            ["UpdateAvailable"] = "Доступно обновление",
            ["Exit"] = "Выход",
            ["TrayOpenMainWindow"] = "Открыть главное окно",
            ["TrayExit"] = "Выход",
            ["UpdaterBothMirrorsFailed"] = "Не удалось подключиться ни к GitHub Releases, ни к зеркалу STORM GAMES WORLD."
        };

        _stringTables[AuroraLanguage.English] = new(StringComparer.OrdinalIgnoreCase)
        {
            ["AppTitle"] = "STORM SPECTRUM",
            ["Play"] = "Play",
            ["Pause"] = "Pause",
            ["Stop"] = "Stop",
            ["Settings"] = "Settings",
            ["Library"] = "Library",
            ["Favorites"] = "Favorites",
            ["Recent"] = "Recent games",
            ["Search"] = "Search library...",
            ["UpdateAvailable"] = "Update available",
            ["Exit"] = "Exit",
            ["TrayOpenMainWindow"] = "Open Main Window",
            ["TrayExit"] = "Exit",
            ["UpdaterBothMirrorsFailed"] = "Failed to connect to GitHub Releases and STORM GAMES WORLD mirror."
        };

        _stringTables[AuroraLanguage.Ukrainian] = new(StringComparer.OrdinalIgnoreCase)
        {
            ["AppTitle"] = "STORM SPECTRUM",
            ["Play"] = "Грати",
            ["Pause"] = "Пауза",
            ["Stop"] = "Зупинити",
            ["Settings"] = "Налаштування",
            ["Library"] = "Бібліотека",
            ["Favorites"] = "Обране",
            ["Recent"] = "Недавні ігри",
            ["Search"] = "Пошук у бібліотеці...",
            ["UpdateAvailable"] = "Доступне оновлення",
            ["Exit"] = "Вихід",
            ["TrayOpenMainWindow"] = "Відкрити головне вікно",
            ["TrayExit"] = "Вихід",
            ["UpdaterBothMirrorsFailed"] = "Не вдалося підключитися ні до GitHub Releases, ні до дзеркала STORM GAMES WORLD."
        };

        _stringTables[AuroraLanguage.German] = new(StringComparer.OrdinalIgnoreCase)
        {
            ["AppTitle"] = "STORM SPECTRUM",
            ["Play"] = "Spielen",
            ["Pause"] = "Pause",
            ["Stop"] = "Stoppen",
            ["Settings"] = "Einstellungen",
            ["Library"] = "Bibliothek",
            ["Favorites"] = "Favoriten",
            ["Recent"] = "Zuletzt gespielt",
            ["Search"] = "Bibliothek durchsuchen...",
            ["UpdateAvailable"] = "Aktualisierung verfügbar",
            ["Exit"] = "Beenden",
            ["TrayOpenMainWindow"] = "Hauptfenster öffnen",
            ["TrayExit"] = "Beenden",
            ["UpdaterBothMirrorsFailed"] = "Verbindung zu GitHub Releases und STORM GAMES WORLD fehlgeschlagen."
        };

        _stringTables[AuroraLanguage.French] = new(StringComparer.OrdinalIgnoreCase)
        {
            ["AppTitle"] = "STORM SPECTRUM",
            ["Play"] = "Jouer",
            ["Pause"] = "Pause",
            ["Stop"] = "Arrêter",
            ["Settings"] = "Paramètres",
            ["Library"] = "Bibliothèque",
            ["Favorites"] = "Favoris",
            ["Recent"] = "Jeux récents",
            ["Search"] = "Rechercher...",
            ["UpdateAvailable"] = "Mise à jour disponible",
            ["Exit"] = "Quitter",
            ["TrayOpenMainWindow"] = "Ouvrir la fenêtre principale",
            ["TrayExit"] = "Quitter",
            ["UpdaterBothMirrorsFailed"] = "Impossible de se connecter à GitHub Releases ni au miroir STORM GAMES WORLD."
        };

        _stringTables[AuroraLanguage.Chinese] = new(StringComparer.OrdinalIgnoreCase)
        {
            ["AppTitle"] = "STORM SPECTRUM",
            ["Play"] = "运行",
            ["Pause"] = "暂停",
            ["Stop"] = "停止",
            ["Settings"] = "设置",
            ["Library"] = "游戏库",
            ["Favorites"] = "收藏夹",
            ["Recent"] = "最近运行",
            ["Search"] = "搜索游戏库...",
            ["UpdateAvailable"] = "有可用更新",
            ["Exit"] = "退出",
            ["TrayOpenMainWindow"] = "打开主窗口",
            ["TrayExit"] = "退出",
            ["UpdaterBothMirrorsFailed"] = "无法连接到 GitHub Releases 和 STORM GAMES WORLD 镜像。"
        };

        _stringTables[AuroraLanguage.Korean] = new(StringComparer.OrdinalIgnoreCase)
        {
            ["AppTitle"] = "STORM SPECTRUM",
            ["Play"] = "플레이",
            ["Pause"] = "일시정지",
            ["Stop"] = "정지",
            ["Settings"] = "설정",
            ["Library"] = "라이브러리",
            ["Favorites"] = "즐겨찾기",
            ["Recent"] = "최근 게임",
            ["Search"] = "라이브러리 검색...",
            ["UpdateAvailable"] = "업데이트 가능",
            ["Exit"] = "종료",
            ["TrayOpenMainWindow"] = "기본 창 열기",
            ["TrayExit"] = "종료",
            ["UpdaterBothMirrorsFailed"] = "GitHub Releases 및 STORM GAMES WORLD 미러에 연결할 수 없습니다."
        };

        _stringTables[AuroraLanguage.Japanese] = new(StringComparer.OrdinalIgnoreCase)
        {
            ["AppTitle"] = "STORM SPECTRUM",
            ["Play"] = "起動",
            ["Pause"] = "一時停止",
            ["Stop"] = "停止",
            ["Settings"] = "設定",
            ["Library"] = "ライブラリ",
            ["Favorites"] = "お気に入り",
            ["Recent"] = "最近プレイ",
            ["Search"] = "ライブラリを検索...",
            ["UpdateAvailable"] = "アップデート可能",
            ["Exit"] = "終了",
            ["TrayOpenMainWindow"] = "メインウィンドウを開く",
            ["TrayExit"] = "終了",
            ["UpdaterBothMirrorsFailed"] = "GitHub Releases と STORM GAMES WORLD ミラーに接続できませんでした。"
        };

        _stringTables[AuroraLanguage.Spanish] = new(StringComparer.OrdinalIgnoreCase)
        {
            ["AppTitle"] = "STORM SPECTRUM",
            ["Play"] = "Jugar",
            ["Pause"] = "Pausar",
            ["Stop"] = "Detener",
            ["Settings"] = "Configuración",
            ["Library"] = "Biblioteca",
            ["Favorites"] = "Favoritos",
            ["Recent"] = "Juegos recientes",
            ["Search"] = "Buscar...",
            ["UpdateAvailable"] = "Actualización disponible",
            ["Exit"] = "Salir",
            ["TrayOpenMainWindow"] = "Abrir ventana principal",
            ["TrayExit"] = "Salir",
            ["UpdaterBothMirrorsFailed"] = "No se pudo conectar con GitHub Releases ni con el espejo STORM GAMES WORLD."
        };

        _stringTables[AuroraLanguage.Italian] = new(StringComparer.OrdinalIgnoreCase)
        {
            ["AppTitle"] = "STORM SPECTRUM",
            ["Play"] = "Gioca",
            ["Pause"] = "Pausa",
            ["Stop"] = "Ferma",
            ["Settings"] = "Impostazioni",
            ["Library"] = "Libreria",
            ["Favorites"] = "Preferiti",
            ["Recent"] = "Giochi recenti",
            ["Search"] = "Cerca...",
            ["UpdateAvailable"] = "Aggiornamento disponibile",
            ["Exit"] = "Esci",
            ["TrayOpenMainWindow"] = "Apri finestra principale",
            ["TrayExit"] = "Esci",
            ["UpdaterBothMirrorsFailed"] = "Impossibile connettersi a GitHub Releases e al mirror STORM GAMES WORLD."
        };

        _stringTables[AuroraLanguage.Portuguese] = new(StringComparer.OrdinalIgnoreCase)
        {
            ["AppTitle"] = "STORM SPECTRUM",
            ["Play"] = "Jogar",
            ["Pause"] = "Pausar",
            ["Stop"] = "Parar",
            ["Settings"] = "Configurações",
            ["Library"] = "Biblioteca",
            ["Favorites"] = "Favoritos",
            ["Recent"] = "Jogos recentes",
            ["Search"] = "Pesquisar...",
            ["UpdateAvailable"] = "Atualização disponível",
            ["Exit"] = "Sair",
            ["TrayOpenMainWindow"] = "Abrir janela principal",
            ["TrayExit"] = "Sair",
            ["UpdaterBothMirrorsFailed"] = "Falha ao conectar ao GitHub Releases e ao espelho STORM GAMES WORLD."
        };

        _stringTables[AuroraLanguage.Indonesian] = new(StringComparer.OrdinalIgnoreCase)
        {
            ["AppTitle"] = "STORM SPECTRUM",
            ["Play"] = "Mainkan",
            ["Pause"] = "Jeda",
            ["Stop"] = "Hentikan",
            ["Settings"] = "Pengaturan",
            ["Library"] = "Pustaka",
            ["Favorites"] = "Favorit",
            ["Recent"] = "Baru dimainkan",
            ["Search"] = "Cari di pustaka...",
            ["UpdateAvailable"] = "Pembaruan tersedia",
            ["Exit"] = "Keluar",
            ["TrayOpenMainWindow"] = "Buka Jendela Utama",
            ["TrayExit"] = "Keluar",
            ["UpdaterBothMirrorsFailed"] = "Gagal terhubung ke GitHub Releases dan mirror STORM GAMES WORLD."
        };

        _stringTables[AuroraLanguage.Hindi] = new(StringComparer.OrdinalIgnoreCase)
        {
            ["AppTitle"] = "STORM SPECTRUM",
            ["Play"] = "खेलें",
            ["Pause"] = "रोकें",
            ["Stop"] = "समाप्त करें",
            ["Settings"] = "सेटिंग्स",
            ["Library"] = "लाइब्रेरी",
            ["Favorites"] = "पसंदीदा",
            ["Recent"] = "हाल के खेल",
            ["Search"] = "खोजें...",
            ["UpdateAvailable"] = "अपडेट उपलब्ध है",
            ["Exit"] = "बाहर निकलें",
            ["TrayOpenMainWindow"] = "मुख्य विंडो खोलें",
            ["TrayExit"] = "बाहर निकलें",
            ["UpdaterBothMirrorsFailed"] = "GitHub Releases और STORM GAMES WORLD मिरर से कनेक्ट नहीं हो सका।"
        };
    }
}
