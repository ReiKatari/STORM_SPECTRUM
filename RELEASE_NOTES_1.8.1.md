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
