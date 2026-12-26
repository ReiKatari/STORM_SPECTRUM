// Generated per emulator by the STORM Rust migration generator.
// Do not put secrets or personal tokens in this file.

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
#[allow(dead_code)]
pub enum AbiKind {
    Standard,
    Saturn,
    Spectrum,
    Windos,
    StormDs,
    Libretro3ds,
}

#[derive(Debug, Clone, Copy)]
#[allow(dead_code)]
pub struct EmulatorSpec {
    pub abi_kind: AbiKind,
    pub app_name: &'static str,
    pub slug: &'static str,
    pub gh_repo: &'static str,
    pub sgw_slug: &'static str,
    pub dll_name: &'static str,
    pub companion_dlls: &'static [&'static str],
    pub symbol_prefix: &'static str,
    pub platforms: &'static [&'static str],
    pub sgw_platform_ids: &'static [u32],
    pub libretro_systems: &'static [&'static str],
    pub rom_extensions: &'static [&'static str],
    pub has_dual_screen: bool,
    pub has_touch: bool,
    pub has_lightgun: bool,
    pub has_mic: bool,
    pub has_nfc: bool,
    pub has_disc_swap: bool,
    pub has_rumble: bool,
    pub has_vmu: bool,
    pub has_keyboard: bool,
    pub has_12key: bool,
    pub has_turbo: bool,
    pub has_lid_close: bool,
    pub default_aspect: &'static str,
    pub buttons_spec_json: &'static str,
}

pub const APP_NAME: &str = "STORM SPECTRUM";
pub const SLUG: &str = "SPECTRUM";
pub const GH_REPO: &str = "STORM_SPECTRUM";
pub const SGW_SLUG: &str = "STORM_SPECTRUM";

pub const SPEC: EmulatorSpec = EmulatorSpec {
    abi_kind: AbiKind::Spectrum,
    app_name: "STORM SPECTRUM",
    slug: "SPECTRUM",
    gh_repo: "STORM_SPECTRUM",
    sgw_slug: "STORM_SPECTRUM",
    dll_name: "storm_spectrum_core.dll",
    companion_dlls: &[],
    symbol_prefix: "storm_spectrum",
    platforms: &["ZX Spectrum 48K", "ZX Spectrum 128K", "Pentagon", "Scorpion", "Amstrad CPC", "MSX"],
    sgw_platform_ids: &[267, 369, 761, 762, 763, 268, 269, 266, 730, 119],
    libretro_systems: &["Sinclair_-_ZX_Spectrum", "Sinclair_-_ZX_81", "Amstrad_-_CPC"],
    rom_extensions: &["z80", "sna", "tap", "tzx", "trd", "scl", "dsk", "cdt", "rom", "mx1", "mx2", "zip", "7z"],
    has_dual_screen: false,
    has_touch: false,
    has_lightgun: false,
    has_mic: false,
    has_nfc: false,
    has_disc_swap: true,
    has_rumble: false,
    has_vmu: false,
    has_keyboard: true,
    has_12key: false,
    has_turbo: false,
    has_lid_close: false,
    default_aspect: "4:3",
    buttons_spec_json: r#"{"short_name": "SPECTRUM", "buttons": ["UP", "DOWN", "LEFT", "RIGHT", "START", "A", "B", "X", "Y"], "has_turbo": false, "has_keypad": false, "has_dual_screen": false, "has_vmu": false}"#,
};
