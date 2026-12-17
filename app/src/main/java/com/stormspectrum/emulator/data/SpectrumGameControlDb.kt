package com.stormspectrum.emulator.data

import com.stormspectrum.emulator.model.SpectrumJoystickMode
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.model.SystemOverlayProfile
import ru.stormgames.spectrum.NativeCore

data class ResolvedControlScheme(
    val schemeName: String,
    val useKempston: Boolean,
    val leftVkey: Int = 0,
    val rightVkey: Int = 0,
    val upVkey: Int = 0,
    val downVkey: Int = 0,
    val fire1Vkey: Int = 0,
    val fire2Vkey: Int = 0,
    val jumpVkey: Int = 0,
    val startVkey: Int = NativeCore.VKEY_ENTER,
)

private data class GameControlEntry(
    val pattern: String,
    val scheme: ResolvedControlScheme,
)

object SpectrumGameControlDb {
    const val CORE_SCHEME_NONE = 0
    const val CORE_SCHEME_KEMPSTON = 1
    const val CORE_SCHEME_SINCLAIR_1 = 2
    const val CORE_SCHEME_SINCLAIR_2 = 3
    const val CORE_SCHEME_CURSOR = 4
    const val CORE_SCHEME_QAOP_SPACE = 5
    const val CORE_SCHEME_ZX_KM = 6

    private val BRACKET_OR_EXT_REGEX = Regex("""\s*[\(\[\{].*?""")
    private val NON_ALNUM_REGEX = Regex("""[^a-z0-9]+""")

    private fun kempstonScheme(
        name: String = "Kempston",
        fire2Vkey: Int = NativeCore.VKEY_SPACE,
        jumpVkey: Int = 0,
        startVkey: Int = NativeCore.VKEY_ENTER,
    ) = ResolvedControlScheme(
        schemeName = name,
        useKempston = true,
        fire2Vkey = fire2Vkey,
        jumpVkey = jumpVkey,
        startVkey = startVkey,
    )

    private fun qaopScheme(
        name: String = "QAOP + Space",
        fire1Vkey: Int = NativeCore.VKEY_SPACE,
        fire2Vkey: Int = NativeCore.VKEY_M,
        jumpVkey: Int = NativeCore.VKEY_Q,
        startVkey: Int = NativeCore.VKEY_ENTER,
    ) = ResolvedControlScheme(
        schemeName = name,
        useKempston = false,
        leftVkey = NativeCore.VKEY_O,
        rightVkey = NativeCore.VKEY_P,
        upVkey = NativeCore.VKEY_Q,
        downVkey = NativeCore.VKEY_A,
        fire1Vkey = fire1Vkey,
        fire2Vkey = fire2Vkey,
        jumpVkey = jumpVkey,
        startVkey = startVkey,
    )

    private fun qazxmScheme(
        name: String = "Q/A/Z/X + M",
        fire1Vkey: Int = NativeCore.VKEY_M,
        fire2Vkey: Int = NativeCore.VKEY_SPACE,
        jumpVkey: Int = NativeCore.VKEY_Q,
        startVkey: Int = NativeCore.VKEY_ENTER,
    ) = ResolvedControlScheme(
        schemeName = name,
        useKempston = false,
        leftVkey = NativeCore.VKEY_Z,
        rightVkey = NativeCore.VKEY_X,
        upVkey = NativeCore.VKEY_Q,
        downVkey = NativeCore.VKEY_A,
        fire1Vkey = fire1Vkey,
        fire2Vkey = fire2Vkey,
        jumpVkey = jumpVkey,
        startVkey = startVkey,
    )

    private fun zxKmScheme(
        name: String = "Z/X + K/M + Enter",
        fire1Vkey: Int = NativeCore.VKEY_SPACE,
        fire2Vkey: Int = NativeCore.VKEY_ENTER,
        jumpVkey: Int = NativeCore.VKEY_K,
        startVkey: Int = NativeCore.VKEY_ENTER,
    ) = ResolvedControlScheme(
        schemeName = name,
        useKempston = false,
        leftVkey = NativeCore.VKEY_Z,
        rightVkey = NativeCore.VKEY_X,
        upVkey = NativeCore.VKEY_K,
        downVkey = NativeCore.VKEY_M,
        fire1Vkey = fire1Vkey,
        fire2Vkey = fire2Vkey,
        jumpVkey = jumpVkey,
        startVkey = startVkey,
    )

    private fun sinclair1Scheme(
        name: String = "Sinclair 1 (67890)",
        fire2Vkey: Int = NativeCore.VKEY_SPACE,
        startVkey: Int = NativeCore.VKEY_ENTER,
    ) = ResolvedControlScheme(
        schemeName = name,
        useKempston = false,
        leftVkey = NativeCore.VKEY_6,
        rightVkey = NativeCore.VKEY_7,
        downVkey = NativeCore.VKEY_8,
        upVkey = NativeCore.VKEY_9,
        fire1Vkey = NativeCore.VKEY_0,
        fire2Vkey = fire2Vkey,
        jumpVkey = NativeCore.VKEY_9,
        startVkey = startVkey,
    )

    private fun sinclair2Scheme(
        name: String = "Sinclair 2 (12345)",
        fire2Vkey: Int = NativeCore.VKEY_SPACE,
        startVkey: Int = NativeCore.VKEY_ENTER,
    ) = ResolvedControlScheme(
        schemeName = name,
        useKempston = false,
        leftVkey = NativeCore.VKEY_1,
        rightVkey = NativeCore.VKEY_2,
        downVkey = NativeCore.VKEY_3,
        upVkey = NativeCore.VKEY_4,
        fire1Vkey = NativeCore.VKEY_5,
        fire2Vkey = fire2Vkey,
        jumpVkey = NativeCore.VKEY_4,
        startVkey = startVkey,
    )

    private fun cursorScheme(
        name: String = "Cursor (56780)",
        fire1Vkey: Int = NativeCore.VKEY_0,
        fire2Vkey: Int = NativeCore.VKEY_SPACE,
        jumpVkey: Int = NativeCore.VKEY_7,
        startVkey: Int = NativeCore.VKEY_ENTER,
    ) = ResolvedControlScheme(
        schemeName = name,
        useKempston = false,
        leftVkey = NativeCore.VKEY_5,
        downVkey = NativeCore.VKEY_6,
        upVkey = NativeCore.VKEY_7,
        rightVkey = NativeCore.VKEY_8,
        fire1Vkey = fire1Vkey,
        fire2Vkey = fire2Vkey,
        jumpVkey = jumpVkey,
        startVkey = startVkey,
    )

    private fun qlArrowsScheme(
        name: String = "QL Arrows + Space",
    ) = ResolvedControlScheme(
        schemeName = name,
        useKempston = false,
        leftVkey = NativeCore.VKEY_LEFT,
        rightVkey = NativeCore.VKEY_RIGHT,
        upVkey = NativeCore.VKEY_UP,
        downVkey = NativeCore.VKEY_DOWN,
        fire1Vkey = NativeCore.VKEY_SPACE,
        fire2Vkey = NativeCore.VKEY_ENTER,
        jumpVkey = NativeCore.VKEY_UP,
        startVkey = NativeCore.VKEY_ENTER,
    )

    private fun samCoupeScheme(
        name: String = "SAM Joystick + Space",
    ) = ResolvedControlScheme(
        schemeName = name,
        useKempston = true,
        leftVkey = NativeCore.VKEY_LEFT,
        rightVkey = NativeCore.VKEY_RIGHT,
        upVkey = NativeCore.VKEY_UP,
        downVkey = NativeCore.VKEY_DOWN,
        fire1Vkey = NativeCore.VKEY_SPACE,
        fire2Vkey = NativeCore.VKEY_ENTER,
        jumpVkey = NativeCore.VKEY_UP,
        startVkey = NativeCore.VKEY_ENTER,
    )

    // 140+ curated iconic titles across ZX Spectrum, Next, Pentagon, Scorpion, ATM, ZX80/81, QL, SAM Coupe & Jupiter Ace
    private val GAME_ENTRIES: List<GameControlEntry> = listOf(
        // Dizzy & Oliver Twins Series (Kempston + Enter/Space inventory)
        GameControlEntry("treasure island dizzy", kempstonScheme("Dizzy (Kempston + Jump)", fire2Vkey = NativeCore.VKEY_ENTER, jumpVkey = NativeCore.VKEY_SPACE)),
        GameControlEntry("fantasy world dizzy", kempstonScheme("Dizzy (Kempston + Jump)", fire2Vkey = NativeCore.VKEY_ENTER, jumpVkey = NativeCore.VKEY_SPACE)),
        GameControlEntry("magicland dizzy", kempstonScheme("Dizzy (Kempston + Jump)", fire2Vkey = NativeCore.VKEY_ENTER, jumpVkey = NativeCore.VKEY_SPACE)),
        GameControlEntry("spellbound dizzy", kempstonScheme("Dizzy (Kempston + Jump)", fire2Vkey = NativeCore.VKEY_ENTER, jumpVkey = NativeCore.VKEY_SPACE)),
        GameControlEntry("prince of the yolkfolk", kempstonScheme("Dizzy (Kempston + Jump)", fire2Vkey = NativeCore.VKEY_ENTER, jumpVkey = NativeCore.VKEY_SPACE)),
        GameControlEntry("bubble dizzy", kempstonScheme("Dizzy (Kempston)")),
        GameControlEntry("crystal kingdom dizzy", kempstonScheme("Dizzy (Kempston)")),
        GameControlEntry("dizzy x", kempstonScheme("Dizzy RU (Kempston)")),
        GameControlEntry("dizzy y", kempstonScheme("Dizzy RU (Kempston)")),
        GameControlEntry("fast food", kempstonScheme("Fast Food (Kempston)")),
        GameControlEntry("kwik snax", kempstonScheme("Kwik Snax (Kempston)")),
        GameControlEntry("dizzy", kempstonScheme("Dizzy (Kempston + Jump)", fire2Vkey = NativeCore.VKEY_ENTER, jumpVkey = NativeCore.VKEY_SPACE)),

        // Matthew Smith & Platform Classics
        GameControlEntry("manic miner", qaopScheme("Manic Miner (O/P + Space)", fire1Vkey = NativeCore.VKEY_SPACE, fire2Vkey = NativeCore.VKEY_M, jumpVkey = NativeCore.VKEY_SPACE).copy(leftVkey = NativeCore.VKEY_O, rightVkey = NativeCore.VKEY_P)),
        GameControlEntry("jet set willy ii", kempstonScheme("JSW II (Kempston + Space)", fire2Vkey = NativeCore.VKEY_SPACE, jumpVkey = NativeCore.VKEY_SPACE)),
        GameControlEntry("jet set willy", kempstonScheme("JSW (Kempston + Space)", fire2Vkey = NativeCore.VKEY_SPACE, jumpVkey = NativeCore.VKEY_SPACE)),
        GameControlEntry("chuckie egg", kempstonScheme("Chuckie Egg (Kempston)", fire2Vkey = NativeCore.VKEY_SPACE, startVkey = NativeCore.VKEY_S)),
        GameControlEntry("monty on the run", kempstonScheme("Monty (Kempston)", fire2Vkey = NativeCore.VKEY_SPACE)),
        GameControlEntry("wanted monty mole", kempstonScheme("Monty Mole (Kempston)", fire2Vkey = NativeCore.VKEY_SPACE)),
        GameControlEntry("auf wiedersehen monty", kempstonScheme("Monty (Kempston)", fire2Vkey = NativeCore.VKEY_SPACE)),
        GameControlEntry("nebulus", kempstonScheme("Nebulus (Kempston)")),
        GameControlEntry("starquake", kempstonScheme("Starquake (Kempston + Drop)", fire2Vkey = NativeCore.VKEY_SPACE)),
        GameControlEntry("trap door", qaopScheme("Trap Door (QAOP + Space)")),
        GameControlEntry("through the trap door", qaopScheme("Trap Door (QAOP + Space)")),
        GameControlEntry("pyjamarama", kempstonScheme("Wally (Kempston)")),
        GameControlEntry("herberts dummy run", kempstonScheme("Wally (Kempston)")),
        GameControlEntry("everyones a wally", kempstonScheme("Wally (Kempston)")),
        GameControlEntry("skool daze", qaopScheme("Skool Daze (QAOP + F/J)", fire1Vkey = NativeCore.VKEY_F, fire2Vkey = NativeCore.VKEY_S, jumpVkey = NativeCore.VKEY_J)),
        GameControlEntry("back to skool", qaopScheme("Back to Skool (QAOP + F/J)", fire1Vkey = NativeCore.VKEY_F, fire2Vkey = NativeCore.VKEY_S, jumpVkey = NativeCore.VKEY_J)),
        GameControlEntry("horace goes skiing", cursorScheme("Horace (Cursor / QAOP)")),
        GameControlEntry("hungry horace", cursorScheme("Horace (Cursor 5678)")),

        // Ultimate Play the Game & Jon Ritman Isometric
        GameControlEntry("knight lore", kempstonScheme("Ultimate (Kempston)")),
        GameControlEntry("atic atac", kempstonScheme("Atic Atac (Kempston)")),
        GameControlEntry("jetpac", kempstonScheme("Jetpac (Kempston)")),
        GameControlEntry("lunar jetman", kempstonScheme("Lunar Jetman (Kempston + Bomb)", fire2Vkey = NativeCore.VKEY_SPACE)),
        GameControlEntry("sabre wulf", kempstonScheme("Sabre Wulf (Kempston)")),
        GameControlEntry("underwurlde", kempstonScheme("Underwurlde (Kempston)")),
        GameControlEntry("alien 8", kempstonScheme("Alien 8 (Kempston)")),
        GameControlEntry("pentagram", kempstonScheme("Pentagram (Kempston)")),
        GameControlEntry("nightshade", kempstonScheme("Nightshade (Kempston)")),
        GameControlEntry("gunfright", kempstonScheme("Gunfright (Kempston)")),
        GameControlEntry("head over heels", kempstonScheme("Head Over Heels (Kempston + Swap)", fire2Vkey = NativeCore.VKEY_SPACE, jumpVkey = NativeCore.VKEY_S)),
        GameControlEntry("batman", kempstonScheme("Batman (Kempston + Pick)", fire2Vkey = NativeCore.VKEY_SPACE)),
        GameControlEntry("match day ii", kempstonScheme("Match Day II (Kempston)")),
        GameControlEntry("match day", kempstonScheme("Match Day (Kempston)")),

        // Action, Stealth & Beat-em-ups
        GameControlEntry("saboteur ii", kempstonScheme("Saboteur II (Kempston)")),
        GameControlEntry("saboteur", kempstonScheme("Saboteur (Kempston)")),
        GameControlEntry("target renegade", kempstonScheme("Target Renegade (Kempston + Punch)", fire2Vkey = NativeCore.VKEY_M, jumpVkey = NativeCore.VKEY_SPACE)),
        GameControlEntry("renegade iii", kempstonScheme("Renegade III (Kempston)")),
        GameControlEntry("renegade", kempstonScheme("Renegade (Kempston + Back Kick)", fire2Vkey = NativeCore.VKEY_SPACE)),
        GameControlEntry("barbarian ii", kempstonScheme("Barbarian II (Kempston)")),
        GameControlEntry("barbarian", kempstonScheme("Barbarian (Kempston)")),
        GameControlEntry("bruce lee", kempstonScheme("Bruce Lee (Kempston)")),
        GameControlEntry("double dragon", kempstonScheme("Double Dragon (Kempston + Jump)", fire2Vkey = NativeCore.VKEY_SPACE, jumpVkey = NativeCore.VKEY_SPACE)),
        GameControlEntry("golden axe", kempstonScheme("Golden Axe (Kempston + Magic)", fire2Vkey = NativeCore.VKEY_SPACE)),
        GameControlEntry("altered beast", kempstonScheme("Altered Beast (Kempston)")),
        GameControlEntry("shinobi", kempstonScheme("Shinobi (Kempston + Magic)", fire2Vkey = NativeCore.VKEY_SPACE)),
        GameControlEntry("robocop", kempstonScheme("RoboCop (Kempston)")),
        GameControlEntry("dan dare", kempstonScheme("Dan Dare (Kempston)")),
        GameControlEntry("dan dare ii", kempstonScheme("Dan Dare II (Kempston)")),
        GameControlEntry("green beret", kempstonScheme("Green Beret (Kempston + Special)", fire2Vkey = NativeCore.VKEY_SPACE)),
        GameControlEntry("commando", kempstonScheme("Commando (Kempston + Grenade)", fire2Vkey = NativeCore.VKEY_SPACE)),
        GameControlEntry("ikari warriors", kempstonScheme("Ikari Warriors (Kempston + Grenade)", fire2Vkey = NativeCore.VKEY_SPACE)),
        GameControlEntry("international karate", kempstonScheme("IK+ (Kempston)")),
        GameControlEntry("the way of the exploding fist", kempstonScheme("Exploding Fist (Kempston)")),
        GameControlEntry("myth", kempstonScheme("Myth (Kempston)")),
        GameControlEntry("turrican", kempstonScheme("Turrican (Kempston + Smart)", fire2Vkey = NativeCore.VKEY_SPACE)),
        GameControlEntry("prince of persia", kempstonScheme("Prince of Persia (Kempston + Step)", fire2Vkey = NativeCore.VKEY_SPACE)),

        // Shooters & Arcade Ports
        GameControlEntry("exolon", kempstonScheme("Exolon (Kempston + Grenade)", fire2Vkey = NativeCore.VKEY_SPACE)),
        GameControlEntry("cybernoid ii", kempstonScheme("Cybernoid II (Kempston + Weapon)", fire2Vkey = NativeCore.VKEY_SPACE)),
        GameControlEntry("cybernoid", kempstonScheme("Cybernoid (Kempston + Weapon)", fire2Vkey = NativeCore.VKEY_SPACE)),
        GameControlEntry("r type", kempstonScheme("R-Type (Kempston)")),
        GameControlEntry("uridium", kempstonScheme("Uridium (Kempston)")),
        GameControlEntry("wizball", kempstonScheme("Wizball (Kempston)")),
        GameControlEntry("zynaps", kempstonScheme("Zynaps (Kempston)")),
        GameControlEntry("operation wolf", kempstonScheme("Operation Wolf (Kempston + Grenade)", fire2Vkey = NativeCore.VKEY_SPACE)),
        GameControlEntry("1943", kempstonScheme("1943 (Kempston + Loop)", fire2Vkey = NativeCore.VKEY_SPACE)),
        GameControlEntry("1942", kempstonScheme("1942 (Kempston + Loop)", fire2Vkey = NativeCore.VKEY_SPACE)),
        GameControlEntry("after burner", kempstonScheme("After Burner (Kempston + Missile)", fire2Vkey = NativeCore.VKEY_SPACE)),
        GameControlEntry("bomb jack", kempstonScheme("Bomb Jack (Kempston)")),
        GameControlEntry("bubble bobble", kempstonScheme("Bubble Bobble (Kempston + Jump)", jumpVkey = NativeCore.VKEY_UP)),
        GameControlEntry("rainbow islands", kempstonScheme("Rainbow Islands (Kempston + Jump)", jumpVkey = NativeCore.VKEY_UP)),
        GameControlEntry("new zealand story", kempstonScheme("NewZealand Story (Kempston + Jump)", jumpVkey = NativeCore.VKEY_UP)),
        GameControlEntry("newzealand story", kempstonScheme("NewZealand Story (Kempston + Jump)", jumpVkey = NativeCore.VKEY_UP)),
        GameControlEntry("pac mania", kempstonScheme("Pac-Mania (Kempston + Jump)", fire2Vkey = NativeCore.VKEY_SPACE)),
        GameControlEntry("arkanoid", kempstonScheme("Arkanoid (Kempston)")),
        GameControlEntry("batty", kempstonScheme("Batty (Kempston)")),
        GameControlEntry("ghosts n goblins", kempstonScheme("Ghosts 'n Goblins (Kempston)")),
        GameControlEntry("ghostbusters", kempstonScheme("Ghostbusters (Kempston)")),
        GameControlEntry("gauntlet", kempstonScheme("Gauntlet (Kempston + Magic)", fire2Vkey = NativeCore.VKEY_SPACE)),
        GameControlEntry("paperboy", kempstonScheme("Paperboy (Kempston)")),
        GameControlEntry("boulder dash", kempstonScheme("Boulder Dash (Kempston)")),
        GameControlEntry("bomberman", kempstonScheme("Bomberman (Kempston)")),
        GameControlEntry("eric and the floaters", kempstonScheme("Bomberman (Kempston)")),
        GameControlEntry("spy hunter", kempstonScheme("Spy Hunter (Kempston + Weapon)", fire2Vkey = NativeCore.VKEY_SPACE)),

        // Racing & Simulation
        GameControlEntry("chase hq", kempstonScheme("Chase H.Q. (Kempston + Turbo)", fire2Vkey = NativeCore.VKEY_SPACE)),
        GameControlEntry("out run", kempstonScheme("Out Run (Kempston + Gear)", fire2Vkey = NativeCore.VKEY_SPACE)),
        GameControlEntry("stunt car racer", kempstonScheme("Stunt Car (Kempston)")),
        GameControlEntry("elite", qazxmScheme("Elite (S/X + ,/. + A)", fire1Vkey = NativeCore.VKEY_A, fire2Vkey = NativeCore.VKEY_M).copy(leftVkey = NativeCore.VKEY_COMMA, rightVkey = NativeCore.VKEY_PERIOD, upVkey = NativeCore.VKEY_S, downVkey = NativeCore.VKEY_X)),
        GameControlEntry("f 16 combat pilot", kempstonScheme("F-16 (Kempston + Gear)", fire2Vkey = NativeCore.VKEY_G)),
        GameControlEntry("carrier command", kempstonScheme("Carrier Command (Kempston)")),

        // Strategy, RPG & Adventures
        GameControlEntry("nether earth", qaopScheme("Nether Earth (QAOP + Space)")),
        GameControlEntry("chaos", qaopScheme("Chaos (QAOP + Space/0)", fire1Vkey = NativeCore.VKEY_0, fire2Vkey = NativeCore.VKEY_SPACE)),
        GameControlEntry("lords of midnight", cursorScheme("Lords of Midnight (Cursor + Enter)", fire1Vkey = NativeCore.VKEY_SPACE, fire2Vkey = NativeCore.VKEY_ENTER)),
        GameControlEntry("doomdarks revenge", cursorScheme("Doomdark's Revenge (Cursor + Enter)", fire1Vkey = NativeCore.VKEY_SPACE, fire2Vkey = NativeCore.VKEY_ENTER)),
        GameControlEntry("rebelstar", qaopScheme("Rebelstar (QAOP + Space)")),
        GameControlEntry("laser squad", qaopScheme("Laser Squad (QAOP + Space)")),
        GameControlEntry("lemmings", kempstonScheme("Lemmings (Kempston + Nuke)", fire2Vkey = NativeCore.VKEY_SPACE)),
        GameControlEntry("simcity", kempstonScheme("SimCity (Kempston + Enter)", fire2Vkey = NativeCore.VKEY_ENTER)),
        GameControlEntry("populous", kempstonScheme("Populous (Kempston + Space)", fire2Vkey = NativeCore.VKEY_SPACE)),
        GameControlEntry("valhalla", qaopScheme("Valhalla (Text + QAOP)", fire1Vkey = NativeCore.VKEY_ENTER, fire2Vkey = NativeCore.VKEY_SPACE)),
        GameControlEntry("hobbit", cursorScheme("The Hobbit (Text + Enter)", fire1Vkey = NativeCore.VKEY_ENTER, fire2Vkey = NativeCore.VKEY_SPACE)),
        GameControlEntry("ant attack", cursorScheme("Ant Attack (Cursor 5678 + Space)", fire1Vkey = NativeCore.VKEY_0, fire2Vkey = NativeCore.VKEY_SPACE, jumpVkey = NativeCore.VKEY_SPACE)),

        // Classic Russian / Pentagon / Scorpion / ATM Hits
        GameControlEntry("black raven", kempstonScheme("Black Raven (Kempston)")),
        GameControlEntry("chernyy voron", kempstonScheme("Black Raven (Kempston)")),
        GameControlEntry("ufo 2", kempstonScheme("UFO 2 (Kempston)")),
        GameControlEntry("ufo", kempstonScheme("UFO (Kempston)")),
        GameControlEntry("12 secret books", kempstonScheme("12 Secret Books (Kempston)")),
        GameControlEntry("last hero", kempstonScheme("Last Hero (Kempston)")),
        GameControlEntry("copper feet", kempstonScheme("Copper Feet (Kempston)")),
        GameControlEntry("mirror", kempstonScheme("Mirror (Kempston)")),
        GameControlEntry("mortal kombat", kempstonScheme("Mortal Kombat (Kempston)")),

        // ZX Spectrum Next
        GameControlEntry("nextoids", kempstonScheme("Nextoids (Next Kempston)")),
        GameControlEntry("warhawk", kempstonScheme("Warhawk (Next Kempston)")),
        GameControlEntry("baggers in space", kempstonScheme("Baggers (Next Kempston)")),
        GameControlEntry("tyrian", kempstonScheme("Tyrian (Next Kempston)")),

        // ZX80 / ZX81
        GameControlEntry("3d monster maze", cursorScheme("3D Monster Maze (5678)", fire1Vkey = NativeCore.VKEY_0, fire2Vkey = NativeCore.VKEY_SPACE)),
        GameControlEntry("mazogs", cursorScheme("Mazogs (5678)", fire1Vkey = NativeCore.VKEY_0, fire2Vkey = NativeCore.VKEY_SPACE)),
        GameControlEntry("zx galaxians", cursorScheme("ZX Galaxians (5/8 + Space)", fire1Vkey = NativeCore.VKEY_SPACE)),
        GameControlEntry("1k chess", cursorScheme("1K Chess (Cursor + Enter)", fire1Vkey = NativeCore.VKEY_ENTER)),
        GameControlEntry("night gunner", cursorScheme("Night Gunner (5678 + 0)")),
        GameControlEntry("frogger", cursorScheme("Frogger (5678 / QAOP)")),

        // Sinclair QL
        GameControlEntry("psion chess", qlArrowsScheme("QL Psion Chess (Arrows + Enter)")),
        GameControlEntry("horace goes skiing ql", qlArrowsScheme("QL Horace (Arrows + Space)")),
        GameControlEntry("night nurse", qlArrowsScheme("QL Night Nurse (Arrows + Space)")),
        GameControlEntry("caverns", qlArrowsScheme("QL Caverns (Arrows + Space)")),
        GameControlEntry("q bert", qlArrowsScheme("QL Q*bert (Arrows)")),

        // SAM Coupe
        GameControlEntry("sphera", samCoupeScheme("SAM Sphera (SAM + Space)")),
        GameControlEntry("defender of the crown", samCoupeScheme("SAM Defender (SAM + Space)")),
        GameControlEntry("dyzonium", samCoupeScheme("SAM Dyzonium (SAM + Space)")),
        GameControlEntry("hexagonia", samCoupeScheme("SAM Hexagonia (SAM + Space)")),

        // Jupiter Ace
        GameControlEntry("ace invaders", cursorScheme("Ace Invaders (5/8 + Space)", fire1Vkey = NativeCore.VKEY_SPACE)),
        GameControlEntry("asteroids", cursorScheme("Asteroids (5678 + Space)", fire1Vkey = NativeCore.VKEY_SPACE)),
        GameControlEntry("quick draw", cursorScheme("Quick-Draw (5678 + 0)")),
        GameControlEntry("minefield", cursorScheme("Minefield (5678 + Space)", fire1Vkey = NativeCore.VKEY_SPACE)),
    ).sortedByDescending { it.pattern.length }

    val curatedEntryCount: Int get() = GAME_ENTRIES.size

    fun normalizeTitle(rawTitle: String): String {
        val noExt = rawTitle.substringBeforeLast('.', rawTitle)
        val noTags = BRACKET_OR_EXT_REGEX.replace(noExt, " ")
        return NON_ALNUM_REGEX.replace(noTags.lowercase(), " ").trim()
    }

    fun customScheme(profile: SystemOverlayProfile): ResolvedControlScheme = ResolvedControlScheme(
        schemeName = "Redefine Keys",
        useKempston = false,
        leftVkey = profile.customLeftVkey,
        rightVkey = profile.customRightVkey,
        upVkey = profile.customUpVkey,
        downVkey = profile.customDownVkey,
        fire1Vkey = profile.customFire1Vkey,
        fire2Vkey = profile.customFire2Vkey,
        jumpVkey = profile.customJumpVkey,
        startVkey = NativeCore.VKEY_ENTER,
    )

    fun schemeForMode(mode: SpectrumJoystickMode): ResolvedControlScheme? = when (mode) {
        SpectrumJoystickMode.AUTO -> null
        SpectrumJoystickMode.KEMPSTON -> kempstonScheme("Kempston")
        SpectrumJoystickMode.SINCLAIR_1 -> sinclair1Scheme()
        SpectrumJoystickMode.SINCLAIR_2 -> sinclair2Scheme()
        SpectrumJoystickMode.CURSOR -> cursorScheme()
        SpectrumJoystickMode.QAOP_SPACE -> qaopScheme()
        SpectrumJoystickMode.ZX_KM_ENTER -> zxKmScheme()
        SpectrumJoystickMode.FULLER -> kempstonScheme("Fuller Joystick")
        SpectrumJoystickMode.CUSTOM_KEYS -> qaopScheme("Redefine Keys")
    }

    private fun schemeFromCorePortScanner(detectedCoreScheme: Int): ResolvedControlScheme? = when (detectedCoreScheme) {
        CORE_SCHEME_KEMPSTON -> kempstonScheme("Core Scan: Kempston")
        CORE_SCHEME_SINCLAIR_1 -> sinclair1Scheme("Core Scan: Sinclair 1")
        CORE_SCHEME_SINCLAIR_2 -> sinclair2Scheme("Core Scan: Sinclair 2")
        CORE_SCHEME_CURSOR -> cursorScheme("Core Scan: Cursor")
        CORE_SCHEME_QAOP_SPACE -> qaopScheme("Core Scan: QAOP + Space")
        CORE_SCHEME_ZX_KM -> zxKmScheme("Core Scan: ZX / KM")
        else -> null
    }

    private fun defaultForSystem(system: SpectrumSystem): ResolvedControlScheme = when (system) {
        SpectrumSystem.ZX80,
        SpectrumSystem.ZX81,
        SpectrumSystem.JUPITER_ACE -> cursorScheme("${system.label} Cursor (56780)")
        SpectrumSystem.SINCLAIR_QL -> qlArrowsScheme("QL Arrows + Space")
        SpectrumSystem.SAM_COUPE -> samCoupeScheme("SAM Joystick + Space")
        SpectrumSystem.ZX_SPECTRUM,
        SpectrumSystem.ZX_SPECTRUM_NEXT -> kempstonScheme(
            name = "${system.label} Kempston Auto",
            fire2Vkey = NativeCore.VKEY_SPACE,
            jumpVkey = NativeCore.VKEY_UP,
            startVkey = NativeCore.VKEY_ENTER,
        )
    }

    fun resolveForGame(
        title: String,
        system: SpectrumSystem,
        detectedCoreScheme: Int,
        userMode: SpectrumJoystickMode,
    ): ResolvedControlScheme {
        val explicit = schemeForMode(userMode)
        if (explicit != null) return explicit

        val norm = normalizeTitle(title)
        if (norm.isNotBlank()) {
            val exact = GAME_ENTRIES.firstOrNull { it.pattern == norm }
            if (exact != null) return exact.scheme

            val paddedNorm = " $norm "
            val wordMatch = GAME_ENTRIES.firstOrNull { entry ->
                paddedNorm.contains(" ${entry.pattern} ")
            }
            if (wordMatch != null) return wordMatch.scheme

            val subMatch = GAME_ENTRIES.firstOrNull { entry ->
                norm.contains(entry.pattern)
            }
            if (subMatch != null) return subMatch.scheme
        }

        val scanned = schemeFromCorePortScanner(detectedCoreScheme)
        if (scanned != null) return scanned

        return defaultForSystem(system)
    }
}
