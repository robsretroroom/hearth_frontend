package app.hearth.home

import kotlinx.serialization.Serializable

@Serializable
enum class ThemeMode { LIGHT, DARK, AMOLED, SYSTEM }

/** How Hearth starts a game with an emulator. */
@Serializable
enum class LaunchKind { DIRECT, SHORTCUT, LEARNED, OPEN_ONLY }

@Serializable
data class Extra(val key: String, val value: String, val type: String = "s") // s = string, z = boolean, i = int

/** An Android intent, written as data. Never run through a shell. */
@Serializable
data class LaunchSpec(
    val packageName: String = "{pkg}",
    val activity: String? = null,
    val action: String? = null,
    val data: String? = null,
    val mime: String? = null,
    val extras: List<Extra> = emptyList(),
    val flags: List<String> = emptyList(),
)

@Serializable
data class EmulatorDef(
    val id: String,
    val name: String,
    val packages: List<String> = emptyList(),
    /** Exact app names, used to find forks whose package name is not known. */
    val labels: List<String> = emptyList(),
    val kind: LaunchKind = LaunchKind.DIRECT,
    val spec: LaunchSpec? = null,
    val systems: List<String> = emptyList(),
    val verified: Boolean = false,
    val note: String = "",
    val custom: Boolean = false,
)

/** One way to start a game with an emulator. The list of variants of an emulator is built in code, only the chosen id is saved. */
data class LaunchVariant(val id: String, val label: String, val kind: LaunchKind, val spec: LaunchSpec?, val hint: String = "")

/** The shapes a platform's covers can have, and those of Favorites and Recent: from tall to wide, in this order everywhere. */
val COVER_SHAPES = listOf("2:3", "3:4", "1:1", "4:3", "16:9")

@Serializable
data class SystemCfg(
    val id: String,
    val name: String,
    val folder: String,
    val extensions: List<String>,
    val emulatorId: String,
    val customLaunch: LaunchSpec? = null,
    val artRatio: String = "2:3",
    val multiDisc: Boolean = true,
    val catalogId: String? = null,
    /** Id of the chosen launch method for the whole platform. Null: the standard one. */
    val launchVariant: String? = null,
)

@Serializable
data class GameEntry(
    val id: String,
    val systemId: String,
    val title: String,
    val path: String,
    val discs: Int = 1,
    /** Free value for virtual systems, for example a Steam app id. */
    val extra: String? = null,
    /** The package of the app that wrote this file and knows the game (Skewer's .nutshell files). */
    val madeBy: String? = null,
    /** The .nutshell files that belong to this game, when there are others than [path]: this one entry stands for all of them. See [Nutshells]. */
    val built: List<Nutshell> = emptyList(),
)

/** A small file of an app that has the game built. [time]: when it was written. */
@Serializable
data class Nutshell(val path: String, val madeBy: String? = null, val time: Long = 0)

@Serializable
data class GameMeta(
    val favorite: Boolean = false,
    val hidden: Boolean = false,
    /** When the favorite and hidden settings last changed (ms), for sharing them with Cauldron. 0: from before Hearth kept the time. */
    val favoriteAt: Long = 0,
    val hiddenAt: Long = 0,
    val emulatorId: String? = null,
    val lastPlayed: Long = 0,
    val plays: Int = 0,
    val cover: String? = null,
    /** "package|shortcutId" learned from a pinned shortcut. */
    val learned: String? = null,
    /** Details from the scraper. Any of them can be missing. */
    val released: String? = null,
    val genre: String? = null,
    val developer: String? = null,
    val publisher: String? = null,
    val summary: String? = null,
    /** A name the player typed. Shown everywhere and used for scraping. */
    val titleOverride: String? = null,
    /** Id of the chosen launch method for this game. Null: the platform's. */
    val launchVariant: String? = null,
    /** Wide pictures for the Showcase screen and the game page: background, logo, landscape card. Files in the covers folder. */
    val hero: String? = null,
    val logo: String? = null,
    val wide: String? = null,
    /** True once Hearth looked for hero, logo and landscape art, so it does not ask again and again. Resync clears it. */
    val artTried: Boolean = false,
    /** Kinds of pictures the player removed ("cover", "hero", "logo", "wide"). Hearth does not bring them back by itself. */
    val artRemoved: Set<String> = emptySet(),
    /** Where a picture came from: its file name to a short code of its web address, so the window of pictures can mark it. Never the address itself, it can hold a login. */
    val artFrom: Map<String, String> = emptyMap(),
    /** A picture the player chose or uploaded. Replacing artwork leaves these alone unless asked. */
    val userPicked: Boolean = false,
    /** Which of the pictures the player chose or uploaded: the kind, to the name of its copy beside the backups ("" until there is one). See [OwnPictures]. */
    val own: Map<String, String> = emptyMap(),
)

@Serializable
data class LogEntry(
    val time: Long,
    val game: String,
    val emulator: String,
    val ok: Boolean,
    val message: String,
    val command: String,
    val method: String = "",
)

@Serializable
data class Settings(
    val theme: ThemeMode = ThemeMode.DARK,
    val accent: Int = 0,
    /** "See-through menus": menus, lists to choose from and the quick menu are blurred glass. Off at first. */
    val seeThrough: Boolean = false,
    val bgImage: String? = null,
    /** The name of its copy beside the backups, "" until there is one. See [OwnPictures]. */
    val bgSaved: String = "",
    /** The pictures the player chose before 0.3.0-rc20 are marked as theirs. Done once, see [OwnPictures.markOld]. */
    val ownMarked: Boolean = false,
    val bgBlur: Int = 12,
    val platformGrid: Boolean = false,
    val gameGrid: Boolean = false,
    /** The swipeable card view of a platform. Wins over [gameGrid] when on. */
    val gameCards: Boolean = false,
    val appsGrid: Boolean = true,
    /** Package of the icon pack used for the apps list, "" for the icons Android gives each app. */
    val iconPack: String = "",
    /** The Quick Access Menu (Select, or the round button at the top right). Off until the player turns it on. */
    val qam: Boolean = false,
    /** Keeps the screen on while Hearth is open. Set from the Quick Access Menu. */
    val keepAwake: Boolean = false,
    /** 0 small, 1 default, 2 large. */
    val uiSize: Int = 1,
    /** 0 name, 1 last played, 2 year. */
    val sort: Int = 0,
    val cleanNames: Boolean = true,
    /** False: the button the controller reports as A confirms (standard). True: the B button confirms (A and B swapped). */
    val nintendoLayout: Boolean = false,
    /** The letter printed on the button that confirms, "A" or "B". Empty: the player was never asked. */
    val confirmLetter: String = "",
    val haptics: Boolean = true,
    val sounds: Boolean = false,
    val animations: Boolean = true,
    /** The Firelight sounds, see Sounds. */
    val uiSounds: Boolean = true,
    /** How loud they are, 0 to 100, on top of the media volume. The start value is the kit's FireSounds.DEFAULT_VOLUME. */
    val uiVolume: Int = 60,
    /** Old setting, no longer used. See [startScreen]. */
    val openAt: Int = 0,
    /** 0 platform chooser, 1 game launcher. B switches between the two. */
    val startScreen: Int = 0,
    /** 0 Classic (lists, grids, cards), 1 Showcase (hero art). */
    val gameStyle: Int = 0,
    /** Showcase only: true: A on a game opens its page. False: A starts the game. Classic always starts the game. */
    val gamePageFirst: Boolean = true,
    /** True once every platform was switched to the 2:3 cover shape (once, on the first start of this version). */
    val ratioMigrated: Boolean = false,
    val showFavorites: Boolean = true,
    val showRecent: Boolean = true,
    /** One shape for the covers of Favorites and Recent in the grid and card views. */
    val favCoverShape: String = "2:3",
    /** True once the player allowed root for Hearth. Hearth never asks for root on its own. */
    val rootGranted: Boolean = false,
    /** The lights around the thumb sticks follow the accent colour, see [StickLights]. */
    val stickLights: Boolean = false,
    /** How much the right stick's red, green and blue differ from the left one's, in percent, see [StickTune]. */
    val stickRed: Int = 0,
    val stickGreen: Int = 0,
    val stickBlue: Int = 0,
    val returnToGame: Boolean = true,
    val perGameEmulator: Boolean = true,
    /** 0 SteamGridDB, 1 ScreenScraper, 2 TheGamesDB, 3 Libretro, 4 IGDB. */
    val scraper: Int = 0,
    val autoCover: Boolean = true,
    val keepCovers: Boolean = true,
    val steamGridKey: String = "",
    val gamesDbKey: String = "",
    val igdbId: String = "",
    val igdbSecret: String = "",
    val ssUser: String = "",
    val ssPass: String = "",
    val ssDevId: String = "",
    val ssDevPass: String = "",
    /** When the preferred scraper finds nothing, the others are tried in turn. */
    val scraperFallback: Boolean = true,
    /** Fetch release date, genre and summary for new games. */
    val autoDetails: Boolean = true,
    val prerelease: Boolean = false,
    val autoUpdate: Boolean = true,
    val weeklyBackup: Boolean = true,
    val backupKeys: Boolean = false,
    val lastBackup: Long = 0,
    val firstRunDone: Boolean = false,
    /** True once the first-start tour was shown (it starts once, after the setup; Settings can replay it). */
    val tourDone: Boolean = false,
    /** The tour of the Quick Access Menu was shown. False for everyone at first, so people who already use the menu see it once too. */
    val qamTourDone: Boolean = false,
    /** In the light theme, icons that are white outlines (some icon packs) are drawn in the text colour. */
    val darkenIcons: Boolean = true,
    /** The one-time tips: no artwork yet, no emulator for a platform. */
    val tipArtDone: Boolean = false,
    val tipEmuDone: Boolean = false,
    /** Controller awareness: 0 follows what Hearth detects, 1 always on, 2 always off. It decides hints and wording, not the layout. */
    val controllerMode: Int = 0,
    /** A screen shape to try out on any device (see SimScreens): 0 is the real screen. */
    val simScreen: Int = 0,
    /** Where the setup stopped, so it carries on there after a restart (for example when Hearth becomes the home app). */
    val firstRunStep: Int = 0,
    /** What the player set by hand in the setup that is open, by the names of the settings: a backup restored in it leaves these alone. */
    val setByHand: Set<String> = emptySet(),
    /** The artwork search that a new SteamGridDB key starts is not finished yet: it carries on at the next start. */
    val artPending: Boolean = false,
    /** New games whose search for artwork got no answer (no connection, say). They are tried again, and only they. */
    val artWaiting: List<String> = emptyList(),
    val romRoot: String = "",
    /** The one Hearth folder of the suite (see Suite), as a full path. Empty until there is one. */
    val suiteFolder: String = "",
    /** The player was asked which of two Hearth folders to keep, so Hearth does not ask at every start. */
    val suiteAsked: Boolean = false,
    /** The player chose between two Hearth folders ([suiteFolder] is the one kept). False after "Not now". */
    val suiteChosen: Boolean = false,
    /** Keys that came with a backup restored during the setup, by the name of their setting: the Artwork step says so. Empty once the setup is done. */
    val keysFromBackup: List<String> = emptyList(),
    /** SteamGridDB did not accept the key that is entered. */
    val steamGridBad: Boolean = false,
    val lastGameId: String? = null,
    val lastSystemId: String? = null,
    val repo: String = "",
    /** Platforms the player removed. A rescan does not add them back. */
    val ignoredSystems: List<String> = emptyList(),
)

/** "1 game", "2 games". */
fun counted(n: Int, one: String): String = "$n $one" + if (n == 1) "" else "s"

@Serializable
data class AppData(
    val settings: Settings = Settings(),
    val systems: List<SystemCfg> = emptyList(),
    val games: Map<String, List<GameEntry>> = emptyMap(),
    val meta: Map<String, GameMeta> = emptyMap(),
    val customEmulators: List<EmulatorDef> = emptyList(),
    val onlineProfiles: List<EmulatorDef> = emptyList(),
    val log: List<LogEntry> = emptyList(),
)
