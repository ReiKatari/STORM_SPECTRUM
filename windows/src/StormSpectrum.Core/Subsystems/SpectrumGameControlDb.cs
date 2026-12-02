// Copyright (c) 2026 STORM TEAM. All rights reserved.
// Licensed under the Mozilla Public License, Version 2.0 (MPL-2.0).

using System.Text.RegularExpressions;
using StormSpectrum.Core.Native;
using StormSpectrum.Core.Systems;

namespace StormSpectrum.Core.Subsystems;

public sealed record ResolvedControlScheme(
    string SchemeName,
    bool UseKempston,
    StormJoystickType HardwareJoystick = StormJoystickType.Kempston,
    StormVKey LeftVkey = StormVKey.None,
    StormVKey RightVkey = StormVKey.None,
    StormVKey UpVkey = StormVKey.None,
    StormVKey DownVkey = StormVKey.None,
    StormVKey Fire1Vkey = StormVKey.None,
    StormVKey Fire2Vkey = StormVKey.None,
    StormVKey JumpVkey = StormVKey.None,
    StormVKey StartVkey = StormVKey.Enter
);

public static partial class SpectrumGameControlDb
{
    private sealed record GameControlEntry(string Pattern, ResolvedControlScheme Scheme);

    [GeneratedRegex(@"\s*[\(\[\{].*?")]
    private static partial Regex BracketOrExtRegex();

    [GeneratedRegex(@"[^a-z0-9]+")]
    private static partial Regex NonAlnumRegex();

    private static ResolvedControlScheme KempstonScheme(
        string name = "Kempston",
        StormVKey fire2Vkey = StormVKey.Space,
        StormVKey jumpVkey = StormVKey.None,
        StormVKey startVkey = StormVKey.Enter) => new(
            SchemeName: name,
            UseKempston: true,
            HardwareJoystick: StormJoystickType.Kempston,
            Fire2Vkey: fire2Vkey,
            JumpVkey: jumpVkey,
            StartVkey: startVkey);

    private static ResolvedControlScheme QaopScheme(
        string name = "QAOP + Space",
        StormVKey fire1Vkey = StormVKey.Space,
        StormVKey fire2Vkey = StormVKey.M,
        StormVKey jumpVkey = StormVKey.Q,
        StormVKey startVkey = StormVKey.Enter) => new(
            SchemeName: name,
            UseKempston: false,
            HardwareJoystick: StormJoystickType.Kempston,
            LeftVkey: StormVKey.O,
            RightVkey: StormVKey.P,
            UpVkey: StormVKey.Q,
            DownVkey: StormVKey.A,
            Fire1Vkey: fire1Vkey,
            Fire2Vkey: fire2Vkey,
            JumpVkey: jumpVkey,
            StartVkey: startVkey);

    private static ResolvedControlScheme QazxmScheme(
        string name = "Q/A/Z/X + M",
        StormVKey fire1Vkey = StormVKey.M,
        StormVKey fire2Vkey = StormVKey.Space,
        StormVKey jumpVkey = StormVKey.Q,
        StormVKey startVkey = StormVKey.Enter) => new(
            SchemeName: name,
            UseKempston: false,
            HardwareJoystick: StormJoystickType.Kempston,
            LeftVkey: StormVKey.Z,
            RightVkey: StormVKey.X,
            UpVkey: StormVKey.Q,
            DownVkey: StormVKey.A,
            Fire1Vkey: fire1Vkey,
            Fire2Vkey: fire2Vkey,
            JumpVkey: jumpVkey,
            StartVkey: startVkey);

    private static ResolvedControlScheme ZxKmScheme(
        string name = "Z/X + K/M + Enter",
        StormVKey fire1Vkey = StormVKey.Space,
        StormVKey fire2Vkey = StormVKey.Enter,
        StormVKey jumpVkey = StormVKey.K,
        StormVKey startVkey = StormVKey.Enter) => new(
            SchemeName: name,
            UseKempston: false,
            HardwareJoystick: StormJoystickType.Kempston,
            LeftVkey: StormVKey.Z,
            RightVkey: StormVKey.X,
            UpVkey: StormVKey.K,
            DownVkey: StormVKey.M,
            Fire1Vkey: fire1Vkey,
            Fire2Vkey: fire2Vkey,
            JumpVkey: jumpVkey,
            StartVkey: startVkey);

    private static ResolvedControlScheme Sinclair1Scheme(
        string name = "Sinclair 1 (67890)",
        StormVKey fire2Vkey = StormVKey.Space,
        StormVKey startVkey = StormVKey.Enter) => new(
            SchemeName: name,
            UseKempston: false,
            HardwareJoystick: StormJoystickType.Sinclair1,
            LeftVkey: StormVKey.D6,
            RightVkey: StormVKey.D7,
            DownVkey: StormVKey.D8,
            UpVkey: StormVKey.D9,
            Fire1Vkey: StormVKey.D0,
            Fire2Vkey: fire2Vkey,
            JumpVkey: StormVKey.D9,
            StartVkey: startVkey);

    private static ResolvedControlScheme Sinclair2Scheme(
        string name = "Sinclair 2 (12345)",
        StormVKey fire2Vkey = StormVKey.Space,
        StormVKey startVkey = StormVKey.Enter) => new(
            SchemeName: name,
            UseKempston: false,
            HardwareJoystick: StormJoystickType.Sinclair2,
            LeftVkey: StormVKey.D1,
            RightVkey: StormVKey.D2,
            DownVkey: StormVKey.D3,
            UpVkey: StormVKey.D4,
            Fire1Vkey: StormVKey.D5,
            Fire2Vkey: fire2Vkey,
            JumpVkey: StormVKey.D4,
            StartVkey: startVkey);

    private static ResolvedControlScheme CursorScheme(
        string name = "Cursor (56780)",
        StormVKey fire1Vkey = StormVKey.D0,
        StormVKey fire2Vkey = StormVKey.Space,
        StormVKey jumpVkey = StormVKey.D7,
        StormVKey startVkey = StormVKey.Enter) => new(
            SchemeName: name,
            UseKempston: false,
            HardwareJoystick: StormJoystickType.Cursor,
            LeftVkey: StormVKey.D5,
            DownVkey: StormVKey.D6,
            UpVkey: StormVKey.D7,
            RightVkey: StormVKey.D8,
            Fire1Vkey: fire1Vkey,
            Fire2Vkey: fire2Vkey,
            JumpVkey: jumpVkey,
            StartVkey: startVkey);

    private static ResolvedControlScheme QlArrowsScheme(string name = "QL Arrows + Space") => new(
        SchemeName: name,
        UseKempston: false,
        HardwareJoystick: StormJoystickType.Cursor,
        LeftVkey: StormVKey.Left,
        RightVkey: StormVKey.Right,
        UpVkey: StormVKey.Up,
        DownVkey: StormVKey.Down,
        Fire1Vkey: StormVKey.Space,
        Fire2Vkey: StormVKey.Enter,
        JumpVkey: StormVKey.Up,
        StartVkey: StormVKey.Enter);

    private static ResolvedControlScheme SamCoupeScheme(string name = "SAM Joystick + Space") => new(
        SchemeName: name,
        UseKempston: true,
        HardwareJoystick: StormJoystickType.Kempston,
        LeftVkey: StormVKey.Left,
        RightVkey: StormVKey.Right,
        UpVkey: StormVKey.Up,
        DownVkey: StormVKey.Down,
        Fire1Vkey: StormVKey.Space,
        Fire2Vkey: StormVKey.Enter,
        JumpVkey: StormVKey.Up,
        StartVkey: StormVKey.Enter);

    private static readonly GameControlEntry[] GameEntries = new GameControlEntry[]
    {
        // Dizzy & Oliver Twins Series (Kempston + Enter/Space inventory)
        new("treasure island dizzy", KempstonScheme("Dizzy (Kempston + Jump)", fire2Vkey: StormVKey.Enter, jumpVkey: StormVKey.Space)),
        new("fantasy world dizzy", KempstonScheme("Dizzy (Kempston + Jump)", fire2Vkey: StormVKey.Enter, jumpVkey: StormVKey.Space)),
        new("magicland dizzy", KempstonScheme("Dizzy (Kempston + Jump)", fire2Vkey: StormVKey.Enter, jumpVkey: StormVKey.Space)),
        new("spellbound dizzy", KempstonScheme("Dizzy (Kempston + Jump)", fire2Vkey: StormVKey.Enter, jumpVkey: StormVKey.Space)),
        new("prince of the yolkfolk", KempstonScheme("Dizzy (Kempston + Jump)", fire2Vkey: StormVKey.Enter, jumpVkey: StormVKey.Space)),
        new("bubble dizzy", KempstonScheme("Dizzy (Kempston)")),
        new("crystal kingdom dizzy", KempstonScheme("Dizzy (Kempston)")),
        new("dizzy x", KempstonScheme("Dizzy RU (Kempston)")),
        new("dizzy y", KempstonScheme("Dizzy RU (Kempston)")),
        new("fast food", KempstonScheme("Fast Food (Kempston)")),
        new("kwik snax", KempstonScheme("Kwik Snax (Kempston)")),
        new("dizzy", KempstonScheme("Dizzy (Kempston + Jump)", fire2Vkey: StormVKey.Enter, jumpVkey: StormVKey.Space)),
        // Matthew Smith & Platform Classics
        new("manic miner", QaopScheme("Manic Miner (O/P + Space)", fire1Vkey: StormVKey.Space, fire2Vkey: StormVKey.M, jumpVkey: StormVKey.Space) with { LeftVkey = StormVKey.Q, RightVkey = StormVKey.W }),
        new("jet set willy ii", KempstonScheme("JSW II (Kempston + Space)", fire2Vkey: StormVKey.Space, jumpVkey: StormVKey.Space)),
        new("jet set willy", KempstonScheme("JSW (Kempston + Space)", fire2Vkey: StormVKey.Space, jumpVkey: StormVKey.Space)),
        new("chuckie egg", KempstonScheme("Chuckie Egg (Kempston)", fire2Vkey: StormVKey.Space, startVkey: StormVKey.S)),
        new("monty on the run", KempstonScheme("Monty (Kempston)", fire2Vkey: StormVKey.Space)),
        new("wanted monty mole", KempstonScheme("Monty Mole (Kempston)", fire2Vkey: StormVKey.Space)),
        new("auf wiedersehen monty", KempstonScheme("Monty (Kempston)", fire2Vkey: StormVKey.Space)),
        new("nebulus", KempstonScheme("Nebulus (Kempston)")),
        new("starquake", KempstonScheme("Starquake (Kempston + Drop)", fire2Vkey: StormVKey.Space)),
        new("trap door", QaopScheme("Trap Door (QAOP + Space)")),
        new("through the trap door", QaopScheme("Trap Door (QAOP + Space)")),
        new("pyjamarama", KempstonScheme("Wally (Kempston)")),
        new("herberts dummy run", KempstonScheme("Wally (Kempston)")),
        new("everyones a wally", KempstonScheme("Wally (Kempston)")),
        new("skool daze", QaopScheme("Skool Daze (QAOP + F/J)", fire1Vkey: StormVKey.F, fire2Vkey: StormVKey.S, jumpVkey: StormVKey.J)),
        new("back to skool", QaopScheme("Back to Skool (QAOP + F/J)", fire1Vkey: StormVKey.F, fire2Vkey: StormVKey.S, jumpVkey: StormVKey.J)),
        new("horace goes skiing", CursorScheme("Horace (Cursor / QAOP)")),
        new("hungry horace", CursorScheme("Horace (Cursor 5678)")),
        // Ultimate Play the Game & Jon Ritman Isometric
        new("knight lore", KempstonScheme("Ultimate (Kempston)")),
        new("atic atac", KempstonScheme("Atic Atac (Kempston)")),
        new("jetpac", KempstonScheme("Jetpac (Kempston)")),
        new("lunar jetman", KempstonScheme("Lunar Jetman (Kempston + Bomb)", fire2Vkey: StormVKey.Space)),
        new("sabre wulf", KempstonScheme("Sabre Wulf (Kempston)")),
        new("underwurlde", KempstonScheme("Underwurlde (Kempston)")),
        new("alien 8", KempstonScheme("Alien 8 (Kempston)")),
        new("pentagram", KempstonScheme("Pentagram (Kempston)")),
        new("nightshade", KempstonScheme("Nightshade (Kempston)")),
        new("gunfright", KempstonScheme("Gunfright (Kempston)")),
        new("head over heels", KempstonScheme("Head Over Heels (Kempston + Swap)", fire2Vkey: StormVKey.Space, jumpVkey: StormVKey.S)),
        new("batman", KempstonScheme("Batman (Kempston + Pick)", fire2Vkey: StormVKey.Space)),
        new("match day ii", KempstonScheme("Match Day II (Kempston)")),
        new("match day", KempstonScheme("Match Day (Kempston)")),
        // Action, Stealth & Beat-em-ups
        new("saboteur ii", KempstonScheme("Saboteur II (Kempston)")),
        new("saboteur", KempstonScheme("Saboteur (Kempston)")),
        new("target renegade", KempstonScheme("Target Renegade (Kempston + Punch)", fire2Vkey: StormVKey.M, jumpVkey: StormVKey.Space)),
        new("renegade iii", KempstonScheme("Renegade III (Kempston)")),
        new("renegade", KempstonScheme("Renegade (Kempston + Back Kick)", fire2Vkey: StormVKey.Space)),
        new("barbarian ii", KempstonScheme("Barbarian II (Kempston)")),
        new("barbarian", KempstonScheme("Barbarian (Kempston)")),
        new("bruce lee", KempstonScheme("Bruce Lee (Kempston)")),
        new("double dragon", KempstonScheme("Double Dragon (Kempston + Jump)", fire2Vkey: StormVKey.Space, jumpVkey: StormVKey.Space)),
        new("golden axe", KempstonScheme("Golden Axe (Kempston + Magic)", fire2Vkey: StormVKey.Space)),
        new("altered beast", KempstonScheme("Altered Beast (Kempston)")),
        new("shinobi", KempstonScheme("Shinobi (Kempston + Magic)", fire2Vkey: StormVKey.Space)),
        new("robocop", KempstonScheme("RoboCop (Kempston)")),
        new("dan dare", KempstonScheme("Dan Dare (Kempston)")),
        new("dan dare ii", KempstonScheme("Dan Dare II (Kempston)")),
        new("green beret", KempstonScheme("Green Beret (Kempston + Special)", fire2Vkey: StormVKey.Space)),
        new("commando", KempstonScheme("Commando (Kempston + Grenade)", fire2Vkey: StormVKey.Space)),
        new("ikari warriors", KempstonScheme("Ikari Warriors (Kempston + Grenade)", fire2Vkey: StormVKey.Space)),
        new("international karate", KempstonScheme("IK+ (Kempston)")),
        new("the way of the exploding fist", KempstonScheme("Exploding Fist (Kempston)")),
        new("myth", KempstonScheme("Myth (Kempston)")),
        new("turrican", KempstonScheme("Turrican (Kempston + Smart)", fire2Vkey: StormVKey.Space)),
        new("prince of persia", KempstonScheme("Prince of Persia (Kempston + Step)", fire2Vkey: StormVKey.Space)),
        // Shooters & Arcade Ports
        new("exolon", KempstonScheme("Exolon (Kempston + Grenade)", fire2Vkey: StormVKey.Space)),
        new("cybernoid ii", KempstonScheme("Cybernoid II (Kempston + Weapon)", fire2Vkey: StormVKey.Space)),
        new("cybernoid", KempstonScheme("Cybernoid (Kempston + Weapon)", fire2Vkey: StormVKey.Space)),
        new("r type", KempstonScheme("R-Type (Kempston)")),
        new("uridium", KempstonScheme("Uridium (Kempston)")),
        new("wizball", KempstonScheme("Wizball (Kempston)")),
        new("zynaps", KempstonScheme("Zynaps (Kempston)")),
        new("operation wolf", KempstonScheme("Operation Wolf (Kempston + Grenade)", fire2Vkey: StormVKey.Space)),
        new("1943", KempstonScheme("1943 (Kempston + Loop)", fire2Vkey: StormVKey.Space)),
        new("1942", KempstonScheme("1942 (Kempston + Loop)", fire2Vkey: StormVKey.Space)),
        new("after burner", KempstonScheme("After Burner (Kempston + Missile)", fire2Vkey: StormVKey.Space)),
        new("bomb jack", KempstonScheme("Bomb Jack (Kempston)")),
        new("bubble bobble", KempstonScheme("Bubble Bobble (Kempston + Jump)", jumpVkey: StormVKey.Up)),
        new("rainbow islands", KempstonScheme("Rainbow Islands (Kempston + Jump)", jumpVkey: StormVKey.Up)),
        new("new zealand story", KempstonScheme("NewZealand Story (Kempston + Jump)", jumpVkey: StormVKey.Up)),
        new("newzealand story", KempstonScheme("NewZealand Story (Kempston + Jump)", jumpVkey: StormVKey.Up)),
        new("pac mania", KempstonScheme("Pac-Mania (Kempston + Jump)", fire2Vkey: StormVKey.Space)),
        new("arkanoid", KempstonScheme("Arkanoid (Kempston)")),
        new("batty", KempstonScheme("Batty (Kempston)")),
        new("ghosts n goblins", KempstonScheme("Ghosts 'n Goblins (Kempston)")),
        new("ghostbusters", KempstonScheme("Ghostbusters (Kempston)")),
        new("gauntlet", KempstonScheme("Gauntlet (Kempston + Magic)", fire2Vkey: StormVKey.Space)),
        new("paperboy", KempstonScheme("Paperboy (Kempston)")),
        new("boulder dash", KempstonScheme("Boulder Dash (Kempston)")),
        new("bomberman", KempstonScheme("Bomberman (Kempston)")),
        new("eric and the floaters", KempstonScheme("Bomberman (Kempston)")),
        new("spy hunter", KempstonScheme("Spy Hunter (Kempston + Weapon)", fire2Vkey: StormVKey.Space)),
        // Racing & Simulation
        new("chase hq", KempstonScheme("Chase H.Q. (Kempston + Turbo)", fire2Vkey: StormVKey.Space)),
        new("out run", KempstonScheme("Out Run (Kempston + Gear)", fire2Vkey: StormVKey.Space)),
        new("stunt car racer", KempstonScheme("Stunt Car (Kempston)")),
        new("elite", QazxmScheme("Elite (S/X + ,/. + A)", fire1Vkey: StormVKey.A, fire2Vkey: StormVKey.M) with { LeftVkey = StormVKey.Comma, RightVkey = StormVKey.Period, UpVkey = StormVKey.S, DownVkey = StormVKey.X }),
        new("f 16 combat pilot", KempstonScheme("F-16 (Kempston + Gear)", fire2Vkey: StormVKey.G)),
        new("carrier command", KempstonScheme("Carrier Command (Kempston)")),
        // Strategy, RPG & Adventures
        new("nether earth", QaopScheme("Nether Earth (QAOP + Space)")),
        new("chaos", QaopScheme("Chaos (QAOP + Space/0)", fire1Vkey: StormVKey.D0, fire2Vkey: StormVKey.Space)),
        new("lords of midnight", CursorScheme("Lords of Midnight (Cursor + Enter)", fire1Vkey: StormVKey.Space, fire2Vkey: StormVKey.Enter)),
        new("doomdarks revenge", CursorScheme("Doomdark's Revenge (Cursor + Enter)", fire1Vkey: StormVKey.Space, fire2Vkey: StormVKey.Enter)),
        new("rebelstar", QaopScheme("Rebelstar (QAOP + Space)")),
        new("laser squad", QaopScheme("Laser Squad (QAOP + Space)")),
        new("lemmings", KempstonScheme("Lemmings (Kempston + Nuke)", fire2Vkey: StormVKey.Space)),
        new("simcity", KempstonScheme("SimCity (Kempston + Enter)", fire2Vkey: StormVKey.Enter)),
        new("populous", KempstonScheme("Populous (Kempston + Space)", fire2Vkey: StormVKey.Space)),
        new("valhalla", QaopScheme("Valhalla (Text + QAOP)", fire1Vkey: StormVKey.Enter, fire2Vkey: StormVKey.Space)),
        new("hobbit", CursorScheme("The Hobbit (Text + Enter)", fire1Vkey: StormVKey.Enter, fire2Vkey: StormVKey.Space)),
        new("ant attack", CursorScheme("Ant Attack (Cursor 5678 + Space)", fire1Vkey: StormVKey.D0, fire2Vkey: StormVKey.Space, jumpVkey: StormVKey.Space)),
        // Classic Russian / Pentagon / Scorpion / ATM Hits
        new("black raven", KempstonScheme("Black Raven (Kempston)")),
        new("chernyy voron", KempstonScheme("Black Raven (Kempston)")),
        new("ufo 2", KempstonScheme("UFO 2 (Kempston)")),
        new("ufo", KempstonScheme("UFO (Kempston)")),
        new("12 secret books", KempstonScheme("12 Secret Books (Kempston)")),
        new("last hero", KempstonScheme("Last Hero (Kempston)")),
        new("copper feet", KempstonScheme("Copper Feet (Kempston)")),
        new("mirror", KempstonScheme("Mirror (Kempston)")),
        new("mortal kombat", KempstonScheme("Mortal Kombat (Kempston)")),
        // ZX Spectrum Next
        new("nextoids", KempstonScheme("Nextoids (Next Kempston)")),
        new("warhawk", KempstonScheme("Warhawk (Next Kempston)")),
        new("baggers in space", KempstonScheme("Baggers (Next Kempston)")),
        new("tyrian", KempstonScheme("Tyrian (Next Kempston)")),
        // ZX80 / ZX81
        new("3d monster maze", CursorScheme("3D Monster Maze (5678)", fire1Vkey: StormVKey.D0, fire2Vkey: StormVKey.Space)),
        new("mazogs", CursorScheme("Mazogs (5678)", fire1Vkey: StormVKey.D0, fire2Vkey: StormVKey.Space)),
        new("zx galaxians", CursorScheme("ZX Galaxians (5/8 + Space)", fire1Vkey: StormVKey.Space)),
        new("1k chess", CursorScheme("1K Chess (Cursor + Enter)", fire1Vkey: StormVKey.Enter)),
        new("night gunner", CursorScheme("Night Gunner (5678 + 0)")),
        new("frogger", CursorScheme("Frogger (5678 / QAOP)")),
        // Sinclair QL
        new("psion chess", QlArrowsScheme("QL Psion Chess (Arrows + Enter)")),
        new("horace goes skiing ql", QlArrowsScheme("QL Horace (Arrows + Space)")),
        new("night nurse", QlArrowsScheme("QL Night Nurse (Arrows + Space)")),
        new("caverns", QlArrowsScheme("QL Caverns (Arrows + Space)")),
        new("q bert", QlArrowsScheme("QL Q*bert (Arrows)")),
        // SAM Coupe
        new("sphera", SamCoupeScheme("SAM Sphera (SAM + Space)")),
        new("defender of the crown", SamCoupeScheme("SAM Defender (SAM + Space)")),
        new("dyzonium", SamCoupeScheme("SAM Dyzonium (SAM + Space)")),
        new("hexagonia", SamCoupeScheme("SAM Hexagonia (SAM + Space)")),
        // Jupiter Ace
        new("ace invaders", CursorScheme("Ace Invaders (5/8 + Space)", fire1Vkey: StormVKey.Space)),
        new("asteroids", CursorScheme("Asteroids (5678 + Space)", fire1Vkey: StormVKey.Space)),
        new("quick draw", CursorScheme("Quick-Draw (5678 + 0)")),
        new("minefield", CursorScheme("Minefield (5678 + Space)", fire1Vkey: StormVKey.Space)),
    }.OrderByDescending(e => e.Pattern.Length).ToArray();

    public static int CuratedEntryCount => GameEntries.Length;

    public static string NormalizeTitle(string? rawTitle)
    {
        if (string.IsNullOrWhiteSpace(rawTitle)) return string.Empty;
        int dot = rawTitle.LastIndexOf('.');
        string noExt = dot > 0 ? rawTitle[..dot] : rawTitle;
        string noTags = BracketOrExtRegex().Replace(noExt, " ");
        return NonAlnumRegex().Replace(noTags.ToLowerInvariant(), " ").Trim();
    }

    public static ResolvedControlScheme? SchemeForMode(StormJoystickMode mode) => mode switch
    {
        StormJoystickMode.AutoAdapt => null,
        StormJoystickMode.Kempston => KempstonScheme("Kempston"),
        StormJoystickMode.Sinclair1 => Sinclair1Scheme(),
        StormJoystickMode.Sinclair2 => Sinclair2Scheme(),
        StormJoystickMode.Cursor => CursorScheme(),
        StormJoystickMode.QaopSpace => QaopScheme(),
        StormJoystickMode.ZxKmEnter => ZxKmScheme(),
        StormJoystickMode.Fuller => new ResolvedControlScheme("Fuller Box", true, StormJoystickType.Fuller, Fire2Vkey: StormVKey.Space),
        StormJoystickMode.Md3Btn => new ResolvedControlScheme("Mega Drive 3-Btn", true, StormJoystickType.Md3Btn, Fire2Vkey: StormVKey.Space),
        _ => null,
    };

    private static ResolvedControlScheme? SchemeFromCorePortScanner(StormControlScheme detected) => detected switch
    {
        StormControlScheme.Kempston => KempstonScheme("Core Scan: Kempston"),
        StormControlScheme.Sinclair1 => Sinclair1Scheme("Core Scan: Sinclair 1"),
        StormControlScheme.Sinclair2 => Sinclair2Scheme("Core Scan: Sinclair 2"),
        StormControlScheme.Cursor => CursorScheme("Core Scan: Cursor"),
        StormControlScheme.QaopSpace => QaopScheme("Core Scan: QAOP + Space"),
        StormControlScheme.ZxKm => ZxKmScheme("Core Scan: ZX / KM"),
        _ => null,
    };

    private static ResolvedControlScheme DefaultForSystem(StormSpectrumSystem system) => system switch
    {
        StormSpectrumSystem.Zx80 or StormSpectrumSystem.Zx81 or StormSpectrumSystem.JupiterAce
            => CursorScheme($"{SpectrumSystems.GetShortName(system)} Cursor (56780)"),
        StormSpectrumSystem.SinclairQl => QlArrowsScheme("QL Arrows + Space"),
        StormSpectrumSystem.SamCoupe => SamCoupeScheme("SAM Joystick + Space"),
        _ => KempstonScheme(
            name: $"{SpectrumSystems.GetShortName(system)} Kempston Auto",
            fire2Vkey: StormVKey.Space,
            jumpVkey: StormVKey.Up,
            startVkey: StormVKey.Enter),
    };

    public static ResolvedControlScheme ResolveForGame(
        string? title,
        StormSpectrumSystem system,
        int detectedCoreScheme,
        StormJoystickMode userMode)
    {
        var explicitScheme = SchemeForMode(userMode);
        if (explicitScheme != null) return explicitScheme;

        string norm = NormalizeTitle(title);
        if (!string.IsNullOrWhiteSpace(norm))
        {
            foreach (var entry in GameEntries)
            {
                if (entry.Pattern == norm) return entry.Scheme;
            }
            string padded = $" {norm} ";
            foreach (var entry in GameEntries)
            {
                if (padded.Contains($" {entry.Pattern} ", StringComparison.Ordinal)) return entry.Scheme;
            }
            foreach (var entry in GameEntries)
            {
                if (norm.Contains(entry.Pattern, StringComparison.Ordinal)) return entry.Scheme;
            }
        }

        var scanned = SchemeFromCorePortScanner((StormControlScheme)detectedCoreScheme);
        if (scanned != null) return scanned;

        return DefaultForSystem(system);
    }
}
