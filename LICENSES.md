# Third-Party Licenses & Acknowledgments - STORM SPECTRUM

STORM SPECTRUM stands on the shoulders of the Sinclair / ZX Spectrum open-source community.
All integrated engines remain clearly attributed below and follow their respective licenses:

1. **Fuse (Free Unix Spectrum Emulator) & libspectrum**
   - Authors: Philip Kendall and contributors (https://fuse-emulator.sourceforge.net/)
   - Used for: Sinclair ZX Spectrum (16K, 48K, 48K+ NTSC, 128K, +2, +2A, +3, +3e, SE, TC2048, TC2068, TS2068), Pentagon (128K, 512K, 1024K), Scorpion ZS-256
   - License: GNU General Public License v2.0 or later (GPL-2.0-or-later)

2. **EightyOne**
   - Authors: Michael D. Wynne and libretro-81 contributors
   - Used for: Sinclair ZX80, Sinclair ZX81 (1K..64K, Timex TS1500, WRX Hi-Res), Jupiter Ace
   - License: GNU General Public License v2.0 or later (GPL-2.0-or-later)

3. **SimCoupe + SAASound + reSID**
   - Authors: Simon Owen (SimCoupe), Dave Hooper (SAASound), Dag Lem (reSID)
   - Used for: MGT SAM Coupe (256K / 512K + 1MB..4MB External, SAA 1099 stereo, SID expansion)
   - License: GPL-2.0-or-later (SimCoupe / reSID), BSD-3-Clause (SAASound)

4. **sQLux**
   - Authors: Graeme Gregory and UQLX contributors (https://github.com/SinclairQL/sQLux)
   - Used for: Sinclair QL (Motorola 68008, Minerva 1.98a1 ROM, Toolkit II, Microdrive `.mdv`)
   - License: UQLX / Zlib / BSD-3-Clause (with `sds`, `args`, `inih`)

5. **rcheevos**
   - Authors: RetroAchievements contributors (https://github.com/RetroAchievements/rcheevos)
   - License: MIT License

6. **Google Oboe, librashader, Avalonia UI, SkiaSharp, {fmt}, zlib, bzip2**
   - Licenses: Apache 2.0 (Oboe), MIT (Avalonia, SkiaSharp, fmt, rcheevos), MPL-2.0/MIT (librashader), Zlib/BSD (zlib, bzip2)

7. **System ROMs**
   - System ROM assets embedded for instant zero-setup boot include Amstrad-licensed ZX Spectrum ROMs, OpenSE BASIC, Minerva 1.98a1 (GPL-2.0), ZX80/ZX81/Jupiter Ace/SAM Coupe firmware, and Russian TR-DOS / Pentagon / Scorpion / ATM Turbo firmware images, alongside custom runtime `BIOS/` override support.

---

GNU General Public License / Multi-Component Notice
=================================================

STORM SPECTRUM
Copyright (c) 2026 STORM TEAM (https://stormgamesworld.ru / https://github.com/ReiKatari/STORM_SPECTRUM)

Original STORM SPECTRUM UI, STORM-Compiler (Z80/Z80N dynamic translator & native x64/ARM64 JIT),
procedural 3D console skin renderer, Vulkan/GLES3/Oboe runtime, and multi-system frontend:
Licensed under the GNU General Public License v2.0 or later (GPL-2.0-or-later) / Mozilla Public License 2.0 compatible.

Integrated Emulation Cores & Third-Party Components (see THIRD_PARTY_LICENSES.md):
- Fuse (Free Unix Spectrum Emulator) & libspectrum: GPL-2.0-or-later
- EightyOne (ZX80 / ZX81 / Jupiter Ace): GPL-2.0-or-later
- SimCoupe (MGT SAM Coupe): GPL-2.0-or-later
- sQLux (Sinclair QL 68008): UQLX / Zlib / MIT / BSD components
- reSID & SAASound: GPL-2.0-or-later / BSD-3-Clause
- rcheevos (RetroAchievements): MIT License
- Google Oboe: Apache License 2.0
- librashader: MIT / MPL-2.0 License
- Avalonia UI & SkiaSharp: MIT License
- fmt: MIT License
- zlib / minizip & bzip2: Zlib / bzip2 License
