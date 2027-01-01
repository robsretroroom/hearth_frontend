package app.hearth.home

data class SystemDef(
    val id: String,
    val name: String,
    /** Folder names to look for under the ROM root (ES-DE style names first). */
    val folders: List<String>,
    val exts: List<String>,
    val emulator: String,
    val ratio: String,
    /** RetroArch core file for this system. */
    val core: String? = null,
)

object Catalog {
    private val disc = listOf("cue", "chd", "iso", "m3u", "pbp", "bin", "img", "ccd", "zip")

    val systems: List<SystemDef> = listOf(
        SystemDef("nes", "Nintendo (NES)", listOf("nes", "famicom"), listOf("nes", "fds", "unf", "zip", "7z"), "retroarch", "2:3", "fceumm_libretro_android.so"),
        SystemDef("snes", "Super Nintendo", listOf("snes", "sfc", "superfamicom"), listOf("sfc", "smc", "fig", "swc", "zip", "7z"), "retroarch", "3:4", "snes9x_libretro_android.so"),
        SystemDef("n64", "Nintendo 64", listOf("n64"), listOf("n64", "z64", "v64", "zip", "7z"), "retroarch", "3:4", "mupen64plus_next_gles3_libretro_android.so"),
        SystemDef("gb", "Game Boy", listOf("gb"), listOf("gb", "zip", "7z"), "retroarch", "1:1", "gambatte_libretro_android.so"),
        SystemDef("gbc", "Game Boy Color", listOf("gbc"), listOf("gbc", "zip", "7z"), "retroarch", "1:1", "gambatte_libretro_android.so"),
        SystemDef("gba", "Game Boy Advance", listOf("gba"), listOf("gba", "zip", "7z"), "retroarch", "1:1", "mgba_libretro_android.so"),
        SystemDef("nds", "Nintendo DS", listOf("nds"), listOf("nds", "zip", "7z"), "melonds", "1:1", "melonds_libretro_android.so"),
        SystemDef("n3ds", "Nintendo 3DS", listOf("n3ds", "3ds"), listOf("3ds", "cia", "cxi", "3dsx", "app"), "azahar", "1:1"),
        SystemDef("switch", "Nintendo Switch", listOf("switch"), listOf("nsp", "xci", "nro", "nca", "nup", "nutshell"), "peanuts", "3:4"),
        SystemDef("gc", "GameCube", listOf("gc", "gamecube"), listOf("iso", "gcm", "gcz", "rvz", "ciso", "wbfs"), "dolphin", "3:4"),
        SystemDef("wii", "Wii", listOf("wii"), listOf("iso", "wbfs", "rvz", "gcz", "wad", "ciso"), "dolphin", "3:4"),
        SystemDef("psx", "PlayStation", listOf("psx", "ps1"), disc, "retroarch", "1:1", "pcsx_rearmed_libretro_android.so"),
        SystemDef("ps2", "PlayStation 2", listOf("ps2"), listOf("iso", "chd", "cso", "bin", "gz", "mdf"), "nethersx2", "3:4"),
        SystemDef("psp", "PlayStation Portable", listOf("psp"), listOf("iso", "cso", "pbp", "chd"), "ppsspp", "16:9", "ppsspp_libretro_android.so"),
        SystemDef("md", "Mega Drive", listOf("megadrive", "genesis", "md"), listOf("md", "smd", "gen", "bin", "zip", "7z"), "retroarch", "3:4", "genesis_plus_gx_libretro_android.so"),
        SystemDef("sms", "Master System", listOf("mastersystem", "sms"), listOf("sms", "zip", "7z"), "retroarch", "3:4", "genesis_plus_gx_libretro_android.so"),
        SystemDef("gg", "Game Gear", listOf("gamegear", "gg"), listOf("gg", "zip", "7z"), "retroarch", "3:4", "genesis_plus_gx_libretro_android.so"),
        SystemDef("saturn", "Sega Saturn", listOf("saturn"), disc, "retroarch", "1:1", "mednafen_saturn_libretro_android.so"),
        SystemDef("dc", "Dreamcast", listOf("dreamcast", "dc"), listOf("cdi", "gdi", "chd", "cue", "m3u", "iso"), "flycast", "1:1", "flycast_libretro_android.so"),
        SystemDef("pce", "PC Engine", listOf("pcengine", "tg16"), listOf("pce", "cue", "chd", "zip"), "retroarch", "3:4", "mednafen_pce_fast_libretro_android.so"),
        SystemDef("arcade", "Arcade", listOf("arcade", "mame", "fbneo"), listOf("zip", "7z"), "retroarch", "2:3", "fbneo_libretro_android.so"),
        SystemDef("a2600", "Atari 2600", listOf("atari2600"), listOf("a26", "bin", "zip"), "retroarch", "3:4", "stella_libretro_android.so"),
        SystemDef("lynx", "Atari Lynx", listOf("atarilynx", "lynx"), listOf("lnx", "zip"), "retroarch", "3:4", "handy_libretro_android.so"),
        SystemDef("ngp", "Neo Geo Pocket", listOf("ngp", "ngpc"), listOf("ngp", "ngc", "zip"), "retroarch", "3:4", "mednafen_ngp_libretro_android.so"),
        SystemDef("ws", "WonderSwan", listOf("wonderswan", "ws"), listOf("ws", "wsc", "zip"), "retroarch", "3:4", "mednafen_wswan_libretro_android.so"),
        SystemDef("pc", "PC", listOf("pc", "windows"), listOf("steam", "epic", "gog", "amazon", "custom", "pcgame"), "gamenative", "16:9"),
        // apps you pick from the installed ones: no folder, no emulator
        SystemDef("android", "Android", listOf("android"), emptyList(), "android", "2:3"),
    )

    private val makers = mapOf(
        "nes" to "Nintendo", "snes" to "Nintendo", "n64" to "Nintendo", "gb" to "Nintendo", "gbc" to "Nintendo", "gba" to "Nintendo", "nds" to "Nintendo",
        "n3ds" to "Nintendo", "switch" to "Nintendo", "gc" to "Nintendo", "wii" to "Nintendo",
        "psx" to "Sony", "ps2" to "Sony", "psp" to "Sony",
        "md" to "Sega", "sms" to "Sega", "gg" to "Sega", "saturn" to "Sega", "dc" to "Sega",
        "pce" to "NEC", "a2600" to "Atari", "lynx" to "Atari", "ngp" to "SNK", "ws" to "Bandai",
    )

    /** The company behind a platform, for grouping the "Add a platform" list. Android, PC and arcade have no single maker. */
    fun maker(def: SystemDef): String = makers[def.id] ?: "Other"

    fun system(id: String?): SystemDef? = systems.find { it.id == id }

    /**
     * The heading an emulator is listed under in Settings, Emulators: the maker of its platforms, "PC", "Several makers"
     * for emulators of many systems, or "Your own" for one the player added.
     */
    fun emulatorGroup(e: EmulatorDef): String {
        if (e.custom && e.systems.isEmpty()) return "Your own"
        if (e.id == "retroarch") return "Several makers" // runs almost everything; its definition only names the systems that need extra steps
        if (e.systems.isNotEmpty() && e.systems.all { it == "pc" }) return "PC"
        val found = e.systems.map { s -> system(s)?.let { maker(it) } ?: "Other" }.toSet()
        return when {
            found.size == 1 -> found.first()
            found.size > 1 -> "Several makers"
            else -> "Other"
        }
    }

    /** The order of those headings: the big three first, then the other makers, then the groups that are not one maker. */
    fun emulatorGroupOrder(group: String): Pair<Int, String> = when (group) {
        "Nintendo" -> 0 to ""
        "Sony" -> 1 to ""
        "Sega" -> 2 to ""
        "PC" -> 4 to ""
        "Several makers" -> 5 to ""
        "Your own" -> 6 to ""
        "Other" -> 7 to ""
        else -> 3 to group
    }

    private val shortNames = mapOf(
        "nes" to "NES", "snes" to "SNES", "n64" to "N64", "gb" to "GB", "gbc" to "GBC", "gba" to "GBA", "nds" to "NDS", "n3ds" to "3DS",
        "switch" to "Switch", "gc" to "GC", "wii" to "Wii", "psx" to "PSX", "ps2" to "PS2", "psp" to "PSP", "md" to "MD", "sms" to "SMS",
        "gg" to "GG", "saturn" to "Saturn", "dc" to "DC", "pce" to "PCE", "arcade" to "Arcade", "a2600" to "2600", "lynx" to "Lynx",
        "ngp" to "NGP", "ws" to "WS", "pc" to "PC", "android" to "Android",
    )

    /** A short tab label such as SNES or GBA. */
    fun shortName(s: SystemCfg): String = shortNames[s.catalogId ?: s.id] ?: s.name.take(10)

    private fun x(k: String, v: String, t: String = "s") = Extra(k, v, t)

    /** One plain sentence for each built-in emulator, shown when it is opened in Settings. */
    val descriptions: Map<String, String> = mapOf(
        "retroarch" to "One app that plays many classic systems through add-on cores, from the NES to the PlayStation.",
        "melonds" to "Nintendo DS emulator with save states and touch-screen layouts.",
        "azahar" to "Nintendo 3DS emulator, the actively developed successor of Citra.",
        "azaharplus" to "A fork of Azahar with extra features and tweaks.",
        "azaharrf" to "An experimental personal fork of Azahar. Expect rough edges.",
        "eden" to "Nintendo Switch emulator for Android, in the style of Yuzu.",
        "peanuts" to "Switch emulator for Android that runs the games natively on the phone.",
        "skewer" to "Hearth's own app for Switch games. It is made from Peanuts Native and carries Hearth's Starting screen over without a break.",
        "dolphin" to "GameCube and Wii emulator with high-resolution rendering.",
        "ppsspp" to "PlayStation Portable emulator that upscales games to your screen.",
        "nethersx2" to "PlayStation 2 emulator, a continuation of AetherSX2.",
        "flycast" to "Sega Dreamcast and Naomi arcade emulator.",
        "duckstation" to "PlayStation 1 emulator with accurate timing and upscaling.",
        "gamenative" to "Runs your Steam PC games on Android. Hearth lists the games you export from it.",
        "droiddeck" to "Runs PC games on Android through a compatibility layer.",
        "winlator" to "Runs Windows PC games on Android through Wine.",
        "armsx2" to "PlayStation 2 emulator for ARM phones.",
        "citron" to "Nintendo Switch emulator for Android. It is not on GitHub or Google Play, so it has to be installed by hand.",
        "redream" to "Sega Dreamcast emulator for Android.",
        "cauldron" to "Hearth's own emulator for classic systems, from NES to Dreamcast and Saturn. It starts games straight from Hearth and carries Hearth's Starting screen over without a break.",
        "flint" to "The old name of Cauldron (an older install). Install Cauldron instead: it replaces Flint.",
        "lemuroid" to "Easy all-in-one emulator for many classic systems, with a simple library of its own.",
    )

    val emulators: List<EmulatorDef> by lazy {
        val raSystems = systems.filter { it.core != null }.map { it.id }
        listOf(
            EmulatorDef(
                id = "retroarch", name = "RetroArch",
                packages = listOf("com.retroarch.aarch64", "com.retroarch"),
                spec = LaunchSpec(
                    activity = "com.retroarch.browser.retroactivity.RetroActivityFuture",
                    extras = listOf(
                        x("ROM", "{file.path}"),
                        x("LIBRETRO", "/data/data/{pkg}/cores/{core}"),
                        x("CONFIGFILE", "/storage/emulated/0/Android/data/{pkg}/files/retroarch.cfg"),
                    ),
                    flags = listOf("CLEAR_TOP"),
                ),
                systems = raSystems, verified = true,
                note = "Command form taken from the Pegasus documentation. Install RetroArch from retroarch.com or F-Droid, not the Play Store.",
            ),
            EmulatorDef(
                id = "melonds", name = "melonDS", packages = listOf("me.magnum.melonds"), labels = listOf("melonDS"),
                spec = LaunchSpec(activity = "me.magnum.melonds.ui.emulator.EmulatorActivity", action = "me.magnum.melonds.LAUNCH_ROM", extras = listOf(x("uri", "{file.uri}"))),
                systems = listOf("nds"), note = "Unverified. Falls back to RetroArch core if you prefer.",
            ),
            EmulatorDef(
                id = "azahar", name = "Azahar", packages = listOf("org.azahar_emu.azahar"), labels = listOf("Azahar"),
                spec = LaunchSpec(action = "android.intent.action.VIEW", data = "{file.uri}"),
                systems = listOf("n3ds"), note = "Unverified. The handler activity is looked up at launch time.",
            ),
            EmulatorDef(
                id = "azaharplus", name = "Azahar Plus", labels = listOf("Azahar Plus", "AzaharPlus"),
                spec = LaunchSpec(action = "android.intent.action.VIEW", data = "{file.uri}"),
                systems = listOf("n3ds"), note = "Fork of Azahar. Found by app name. Unverified.",
            ),
            EmulatorDef(
                id = "azaharrf", name = "Azahar RF", labels = listOf("Azahar RF"),
                spec = LaunchSpec(action = "android.intent.action.VIEW", data = "{file.uri}"),
                systems = listOf("n3ds"), note = "Experimental fork. Found by app name. Unverified.",
            ),
            EmulatorDef(
                id = "eden", name = "Eden", packages = listOf("dev.eden.eden_emu"), labels = listOf("Eden"),
                spec = LaunchSpec(action = "android.nfc.action.TECH_DISCOVERED", data = "{file.uri}"),
                systems = listOf("switch"), note = "Yuzu-style forks use this action. The handler activity is looked up at launch time. Unverified.",
            ),
            EmulatorDef(
                id = "peanuts", name = "Peanuts Native", packages = listOf("dev.nxnative.android.peanuts"), labels = listOf("Peanuts Native", "Peanuts"),
                spec = LaunchSpec(activity = "dev.nxnative.android.peanuts.Launch", extras = listOf(x("game", "{file.path}"))),
                systems = listOf("switch"),
                note = "Starts the game through Peanuts' Launch entry with the game file in the \"game\" extra, the way other frontends do. If it only opens the app, try the other launch methods in the game menu.",
            ),
            EmulatorDef(
                id = "skewer", name = "Skewer", packages = listOf("app.hearth.skewer"), labels = listOf("Skewer"),
                spec = LaunchSpec(
                    activity = "app.hearth.skewer.Launch",
                    // the same words, look and loudness as for Cauldron; an older Skewer only reads "game" and starts as before
                    extras = listOf(
                        x("game", "{file.path}"), x("title", "{game.title}"), x("hearthMode", "{hearth.mode}"),
                        x("hearthAccentBase", "{hearth.accentBase}"), x("hearthVolume", "{hearth.volume}"),
                    ),
                ),
                systems = listOf("switch"),
                note = "Starts the game through Skewer's Launch entry. A game Skewer has not built yet opens in Skewer first.",
            ),
            EmulatorDef(
                id = "dolphin", name = "Dolphin", packages = listOf("org.dolphinemu.dolphinemu"), labels = listOf("Dolphin Emulator"),
                spec = LaunchSpec(activity = "org.dolphinemu.dolphinemu.ui.main.MainActivity", extras = listOf(x("AutoStartFile", "{file.path}"))),
                systems = listOf("gc", "wii"), note = "Unverified.",
            ),
            EmulatorDef(
                id = "ppsspp", name = "PPSSPP", packages = listOf("org.ppsspp.ppsspp", "org.ppsspp.ppssppgold"), labels = listOf("PPSSPP"),
                spec = LaunchSpec(activity = ".PpssppActivity", action = "android.intent.action.VIEW", data = "{file.uri}"),
                systems = listOf("psp"), note = "Unverified.",
            ),
            EmulatorDef(
                id = "nethersx2", name = "NetherSX2", packages = listOf("xyz.aethersx2.android"), labels = listOf("NetherSX2", "AetherSX2"),
                spec = LaunchSpec(activity = "xyz.aethersx2.android.EmulationActivity", extras = listOf(x("bootPath", "{file.path}"))),
                systems = listOf("ps2"), note = "Unverified.",
            ),
            EmulatorDef(
                id = "flycast", name = "Flycast", packages = listOf("com.flycast.emulator"), labels = listOf("Flycast"),
                spec = LaunchSpec(activity = "com.flycast.emulator.MainActivity", action = "android.intent.action.VIEW", data = "{file.uri}"),
                systems = listOf("dc"), note = "Unverified.",
            ),
            EmulatorDef(
                id = "duckstation", name = "DuckStation", packages = listOf("com.github.stenzek.duckstation"), labels = listOf("DuckStation"),
                spec = LaunchSpec(activity = "com.github.stenzek.duckstation.EmulationActivity", extras = listOf(x("bootPath", "{file.path}"))),
                systems = listOf("psx"), note = "The Play Store build removed frontend support. Use a build from GitHub. Unverified.",
            ),
            EmulatorDef(
                id = "gamenative", name = "GameNative", packages = listOf("app.gamenative"), labels = listOf("GameNative"),
                spec = LaunchSpec(
                    action = "app.gamenative.LAUNCH_GAME",
                    extras = listOf(x("app_id", "{game.id}", "a"), x("game_source", "{game.source}")),
                ),
                systems = listOf("pc"), note = "Games come from GameNative's frontend export folder (set it as this platform's folder). The action and game_source extra come from GameNative's source; the app_id extra name is unverified.",
            ),
            EmulatorDef(
                id = "droiddeck", name = "DroidDeck", labels = listOf("DroidDeck"),
                kind = LaunchKind.SHORTCUT, systems = listOf("pc"),
                note = "Only documents home screen shortcuts, so Hearth starts those. Hearth must be the home app.",
            ),
            EmulatorDef(
                id = "winlator", name = "Winlator", packages = listOf("com.winlator"), labels = listOf("Winlator"),
                kind = LaunchKind.SHORTCUT, systems = listOf("pc"),
                note = "Uses shortcuts. Hearth must be the home app.",
            ),
            EmulatorDef(
                id = "armsx2", name = "ARMSX2", labels = listOf("ARMSX2", "ARMSX2 Refresh"),
                kind = LaunchKind.OPEN_ONLY, systems = listOf("ps2"),
                note = "PS2 emulator. Found by app name because the package name is not confirmed. No documented way to start a game from outside, so Hearth opens the app. Unverified.",
            ),
            EmulatorDef(
                id = "citron", name = "Citron", packages = listOf("org.citron.citron_emu"), labels = listOf("Citron"),
                spec = LaunchSpec(action = "android.nfc.action.TECH_DISCOVERED", data = "{file.uri}"),
                systems = listOf("switch"), note = "Yuzu-style launch like Eden. The handler activity is looked up at launch time. Unverified.",
            ),
            EmulatorDef(
                id = "redream", name = "Redream", packages = listOf("io.recompiled.redream"), labels = listOf("redream"),
                kind = LaunchKind.OPEN_ONLY, systems = listOf("dc"),
                note = "Frontends report that a game cannot be started from outside on recent Android, so Hearth opens Redream's own game list.",
            ),
            EmulatorDef(
                id = "cauldron", name = "Cauldron",
                // the Firelight alpha starts the Cauldron Firelight alpha when it is there, else the normal Cauldron
                packages = if (BuildConfig.FIRELIGHT) listOf("app.hearth.cauldron.firelight", "app.hearth.cauldron") else listOf("app.hearth.cauldron"),
                labels = listOf("Cauldron"),
                spec = LaunchSpec(
                    activity = "com.swordfish.lemuroid.app.shared.game.ExternalGameLauncherActivity",
                    // the colours are Hearth's current ones: Cauldron paints its Starting screen with them, whatever its own theme is
                    action = "app.hearth.cauldron.PLAY",
                    extras = listOf(
                        x("path", "{file.path}"), x("hearthBg", "{hearth.bg}"), x("hearthText", "{hearth.text}"), x("hearthSub", "{hearth.sub}"),
                        x("hearthAccent", "{hearth.accent}"), x("hearthDark", "{hearth.dark}"),
                        // since 0.3.0: the name as Hearth shows it, the whole look, and how loud (0: Hearth's sounds are off)
                        x("title", "{game.title}"), x("hearthMode", "{hearth.mode}"), x("hearthAccentBase", "{hearth.accentBase}"), x("hearthVolume", "{hearth.volume}"),
                    ),
                ),
                systems = listOf("nes", "snes", "n64", "gb", "gbc", "gba", "nds", "psx", "psp", "md", "sms", "gg", "saturn", "dc", "pce", "a2600", "lynx", "ngp", "ws", "arcade"),
                note = "Hearth's own emulator (the new name of Flint). Starts the game straight away and carries Hearth's Starting screen over. Cauldron must have scanned the same games folder first (Hearth/Roms), so open Cauldron once and let it scan.",
            ),
            EmulatorDef(
                id = "flint", name = "Flint (old name)", packages = listOf("app.hearth.flint"), labels = listOf("Flint"),
                spec = LaunchSpec(
                    activity = "com.swordfish.lemuroid.app.shared.game.ExternalGameLauncherActivity",
                    action = "app.hearth.flint.PLAY", extras = listOf(x("path", "{file.path}")),
                ),
                systems = listOf("nes", "snes", "n64", "gb", "gbc", "gba", "nds", "psx", "psp", "md", "sms", "gg", "saturn", "dc", "pce", "a2600", "lynx", "ngp", "ws", "arcade"),
                note = "The old name of Cauldron. Kept for an older install. Flint must have scanned the same games folder first (Hearth/roms), so open Flint once and let it scan.",
            ),
            EmulatorDef(
                id = "lemuroid", name = "Lemuroid", packages = listOf("com.swordfish.lemuroid"), labels = listOf("Lemuroid"),
                kind = LaunchKind.OPEN_ONLY,
                systems = listOf("nes", "snes", "n64", "gb", "gbc", "gba", "nds", "psx", "psp", "md", "sms", "gg", "pce", "a2600", "lynx", "ngp", "ws", "arcade"),
                note = "Libretro frontend for many systems. Hearth opens the app; pick the game there. Unverified.",
            ),
        )
    }

    /**
     * The ways Hearth can try to start a game with this emulator. The first one is the standard.
     * The player picks another one per platform or per game when the standard does not work.
     */
    fun variants(e: EmulatorDef?): List<LaunchVariant> {
        if (e == null) return listOf(LaunchVariant("default", "Standard", LaunchKind.DIRECT, null))
        val out = ArrayList<LaunchVariant>()
        out.add(LaunchVariant("default", "Standard", e.kind, e.spec, "How this emulator is normally started"))
        if (e.id == "peanuts") {
            out.add(LaunchVariant("peanuts-alias", "Second entry point", LaunchKind.DIRECT,
                LaunchSpec(activity = "dev.peanuts.launch.LaunchActivity", extras = listOf(x("game", "{file.path}"))),
                "The build-stable entry from Peanuts' notes. Not seen on a device yet"))
            out.add(LaunchVariant("peanuts-uri", "Game as content link", LaunchKind.DIRECT,
                LaunchSpec(activity = "dev.nxnative.android.peanuts.Launch", extras = listOf(x("game", "{file.uri}"))),
                "Sends a content link instead of the file path"))
            out.add(LaunchVariant("peanuts-view", "Open with the file", LaunchKind.DIRECT,
                LaunchSpec(action = "android.intent.action.VIEW", data = "{file.uri}"),
                "Plain open-with, Android picks the screen"))
        } else if (e.id == "skewer") {
            // Skewer reads a path in "game", never a content link
            out.add(LaunchVariant("skewer-alias", "Second entry point", LaunchKind.DIRECT,
                e.spec?.copy(activity = "dev.peanuts.launch.LaunchActivity"),
                "The entry Skewer shares with Peanuts Native"))
            out.add(LaunchVariant("skewer-view", "Open with the file", LaunchKind.DIRECT,
                LaunchSpec(action = "android.intent.action.VIEW", data = "{file.uri}"),
                "Plain open-with, Android picks the screen"))
        } else if (e.kind == LaunchKind.DIRECT) {
            val sp = e.spec
            if (sp == null || sp.action != "android.intent.action.VIEW")
                out.add(LaunchVariant("view", "Open with the file", LaunchKind.DIRECT,
                    LaunchSpec(action = "android.intent.action.VIEW", data = "{file.uri}"), "Plain open-with, Android picks the screen"))
            if (sp != null && sp.extras.any { it.value.contains("{file.path}") })
                out.add(LaunchVariant("uri-extras", "File as content link", LaunchKind.DIRECT,
                    sp.copy(extras = sp.extras.map { if (it.value.contains("{file.path}") && it.key != "LIBRETRO") it.copy(value = it.value.replace("{file.path}", "{file.uri}")) else it }),
                    "Same as standard, but the file is sent as a content link"))
        }
        if (e.kind != LaunchKind.SHORTCUT && e.kind != LaunchKind.LEARNED)
            out.add(LaunchVariant("shortcut", "Home screen shortcut", LaunchKind.SHORTCUT, null, "Needs Hearth as home app. Uses a shortcut the emulator offers or one you pinned"))
        if (e.kind != LaunchKind.OPEN_ONLY)
            out.add(LaunchVariant("open", "Just open the app", LaunchKind.OPEN_ONLY, null, "Starts the emulator, you pick the game there"))
        return out.distinctBy { it.id }
    }

    fun all(d: AppData): List<EmulatorDef> {
        val m = LinkedHashMap<String, EmulatorDef>()
        emulators.forEach { m[it.id] = it }
        d.onlineProfiles.forEach { m[it.id] = it }
        d.customEmulators.forEach { m[it.id] = it }
        return m.values.toList()
    }

    fun coreName(core: String?): String =
        core?.removeSuffix("_libretro_android.so")?.replace('_', ' ')?.replaceFirstChar { it.uppercase() } ?: ""
}
