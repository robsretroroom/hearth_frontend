package app.hearth.home

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import app.hearth.home.ui.SettingsPages
import app.hearth.home.ui.AppRoot
import app.hearth.home.ui.firelight.*
import app.hearth.home.ui.firelight.hearth.*
import com.github.takahirom.roborazzi.captureRoboImage
import androidx.compose.ui.unit.sp
import org.junit.Rule
import org.junit.Test
import kotlinx.coroutines.launch
import kotlin.math.abs
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Draws Hearth's Firelight screens and the shared parts with the canvas's sample data, at the canvas's size (1280 by 720),
 * and saves each in build/screens, so they can be laid beside the boards of "Firelight — all four apps" and compared.
 */
@RunWith(PartRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1280dp-h720dp-land-mdpi", application = android.app.Application::class)
abstract class FirelightShotsTest {
    @get:Rule(order = -1) val quickClock = QuickClock()
    @get:org.junit.Rule(order = -2) val freshFrames = FreshFrames()
    /** An open menu is solid in every picture, or it would depend on when it was taken; the pictures of the glass bring their own still. */
    @org.junit.Before fun solidMenus() { app.hearth.home.ui.firelight.FireStill.test = app.hearth.home.ui.firelight.FireTestStill(null) }
    @org.junit.After fun menusAsTheyAre() { app.hearth.home.ui.firelight.FireStill.test = null; app.hearth.home.ui.firelight.FireAboutFit.cut = null }

    @get:Rule(order = 0)
    val register =
        object : org.junit.rules.TestWatcher() {
            override fun starting(description: org.junit.runner.Description) {
                val app = org.robolectric.RuntimeEnvironment.getApplication()
                org.robolectric.Shadows.shadowOf(app.packageManager).addActivityIfNotPresent(
                    android.content.ComponentName(app, androidx.activity.ComponentActivity::class.java),
                )
            }
        }

    @get:Rule(order = 1)
    val rule = createComposeRule()

    private fun board(name: String, mode: FireMode = FireMode.Dark, art: Boolean = false, accent: Color? = null, content: @Composable (FirePal) -> Unit) {
        val pal = if (accent != null) firePal(mode, accent) else firePal(mode)
        rule.setContent {
            HearthFireType {
                FireBackdrop(pal, art = if (art && mode != FireMode.Amoled) ({ Scenery(mode) }) else null) { content(pal) }
            }
        }
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/screens/$name.png")
    }

    /** The canvas's stand-in artwork: a big moon and two rows of hills. */
    @Composable
    private fun Scenery(mode: FireMode) {
        val light = mode == FireMode.Light
        Canvas(Modifier.fillMaxSize()) {
            val sx = size.width / 1280f
            val sy = size.height / 720f
            drawRect(if (light) Color(0xFFF1E4D6) else Color(0xFF24122A))
            drawCircle(if (light) Color(0xFFEDD3BF) else Color(0xFF4A2448), 210f * sx, Offset(1010f * sx, 190f * sy))
            drawCircle(if (light) Color(0xFFE6BFA3) else Color(0xFF7A3550), 150f * sx, Offset(1010f * sx, 190f * sy))
            fun hills(pts: List<Pair<Float, Float>>, c: Color) {
                val p = Path()
                p.moveTo(0f, pts[0].second * sy)
                pts.forEach { (x, y) -> p.lineTo(x * sx, y * sy) }
                p.lineTo(size.width, size.height); p.lineTo(0f, size.height); p.close()
                drawPath(p, c)
            }
            hills(listOf(0f to 470f, 140f to 380f, 240f to 440f, 380f to 330f, 520f to 450f, 640f to 360f, 800f to 470f, 940f to 390f, 1100f to 480f, 1280f to 400f), if (light) Color(0xFFE8D6C6) else Color(0xFF33162A))
            hills(listOf(0f to 560f, 180f to 480f, 330f to 540f, 470f to 470f, 650f to 560f, 820f to 500f, 990f to 570f, 1150f to 510f, 1280f to 550f), if (light) Color(0xFFDFC8B4) else Color(0xFF200D18))
        }
    }

    private val tiles = listOf(
        HearthTile("Recent", "12 games"), HearthTile("Favorites", "7 games"), HearthTile("Game Boy Advance", "48 games", true),
        HearthTile("SNES", "112 games", true), HearthTile("PlayStation", "36 games", true), HearthTile("Nintendo 64", "22 games", true),
        HearthTile("PSP", "No emulator yet", false), HearthTile("Switch", "9 games", true),
    )
    private val cont = HearthContinue("Continue · SNES", "Super Metroid", "Played 2 h ago · 14 h")

    @Composable
    private fun Home(pal: FirePal, focused: Int = 0) = FireHearthHome(pal, cont, tiles, focused, "16:48", 82)

    @Test fun hearthHome() = board("hearth_home", art = true) { Home(it) }
    @Test fun hearthHomeLight() = board("hearth_home_light", FireMode.Light, art = true) { Home(it) }
    @Test fun hearthHomeAmoled() = board("hearth_home_amoled", FireMode.Amoled) { Home(it) }

    // The accent colour reaches the whole look: compare with the canvas's "Accent" boards
    @Test fun accentBlue() = board("accent_blue", art = true, accent = Color(0xFF4DA3FF)) { Home(it) }
    @Test fun accentGreen() = board("accent_green", art = true, accent = Color(0xFF3DD68C)) { Home(it) }
    @Test fun accentViolet() = board("accent_violet", art = true, accent = Color(0xFFB18CFF)) { Home(it) }
    @Test fun accentBlueLight() = board("accent_blue_light", FireMode.Light, art = true, accent = Color(0xFF4DA3FF)) { Home(it) }

    @Test fun hearthGames() = board("hearth_games") { pal ->
        val tabs = listOf("Recent", "Favorites", "|", "GBA", "SNES", "PS1", "N64", "PSP", "Switch").map { if (it == "|") FireTab("", true) else FireTab(it) }
        val games = listOf("Chrono Trigger", "Donkey Kong Country 2", "EarthBound", "F-Zero", "Final Fantasy VI", "Kirby Super Star", "Mega Man X", "Secret of Mana")
            .mapIndexed { i, t -> HearthGameRow(t, i == 0 || i == 6, if (i == 2) listOf("1995", "RPG", "Ape · HAL", "Nintendo") else emptyList()) }
        FireHearthGames(pal, tabs, 4, games, 2, "Played 3 times", "Last: 2 weeks ago", "16:48", 82, cover = { Box(Modifier.fillMaxSize().background(Color(0xFF6A3A26))) })
    }

    @Test fun hearthQuick() = board("hearth_qam", art = true) { pal ->
        Home(pal, -1)
        FireHearthQuick(pal, 0, "16:48 · 82%") {
            FireSliderCard(FireIcons.sun, "Brightness", 68, pal, true)
            FireSliderCard(FireIcons.volume, "Volume", 45, pal, false)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FireToggleTile(FireIcons.wifi, "Wi-Fi", "Home", true, pal, false, Modifier.weight(1f))
                    FireToggleTile(FireIcons.bluetooth, "Bluetooth", "Controller", true, pal, false, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FireToggleTile(FireIcons.moon, "Do not disturb", "Off", false, pal, false, Modifier.weight(1f))
                    FireToggleTile(FireIcons.lock, "Rotation lock", "On", true, pal, false, Modifier.weight(1f))
                }
            }
            FireQuickRow("Hearth settings", pal, false)
        }
    }

    @Test fun settingsHearth() = board("settings_hearth") { pal ->
        FireSettingsHome(FireApp.Hearth, "Hearth", HearthSettingsCards, pal, 0, onBack = {}, headerRight = { FireIconButton(FireIcons.search, "Search", pal, false); FireStatus("16:48", 82, pal) }, barLeft = { FireButton("Search settings", pal, false, height = 42.dp) })
    }

    @Test fun setup() = board("setup") { pal ->
        FireSetupFrame(
            FireApp.Hearth, pal, HearthSetupSteps, 1, "Where are your games?", compact = false, upright = false,
            text = "Pick the folder that holds one folder per platform, for example Roms/snes. Hearth adds a platform when its folder holds games. You can change everything later.",
            content = {
                Column(verticalArrangement = Arrangement.spacedBy(FireSpec.GAP)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP)) {
                        FireOptionCard("Use …/Roms", "Found 9 platform folders, 412 games", pal, true, Modifier.weight(1f))
                        FireOptionCard("Create a Hearth folder", "Makes Hearth/Roms with every platform and bios", pal, false, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP)) {
                        FireOptionCard("Choose another folder", "Open the folder picker", pal, false, Modifier.weight(1f))
                        FireOptionCard("Skip for now", "Add platforms later in Settings", pal, false, Modifier.weight(1f))
                    }
                }
            },
            buttons = { app.hearth.home.ui.firelight.FireWideButton("Back", pal, false, key = "B"); app.hearth.home.ui.firelight.FireWideButton("Next", pal, false, main = true) },
        )
    }

    /** A phone held upright: no panel, the logo and the embers at the top, the words right above the buttons. */
    @Test @Config(qualifiers = "w412dp-h916dp-port-hdpi") fun setupNarrow() = board("setup_narrow") { pal ->
        FireSetupFrame(
            FireApp.Hearth, pal, HearthSetupSteps, 0, "Hearth", compact = true, upright = true,
            text = "Your retro games, gathered in one warm place. Hearth starts your emulators, keeps your library tidy and gets artwork. Everything stays on your device.",
            content = { },
            buttons = { app.hearth.home.ui.firelight.FireWideButton("Next", pal, true, main = true) },
        )
    }

    @Test fun splash() = board("splash_end") { pal -> FireSplashFrame("Hearth", pal, 75f) { HearthSplashLogo(pal, 75f) } }

    @Test fun tour() = board("tour", art = true) { pal ->
        Home(pal)
        FireTourVeil(pal, Rect(Offset(28f, 68f), androidx.compose.ui.geometry.Size(476f, 150f)), FireSpec.TILE_RADIUS)
        FireTourCard("Pick up where you left off", "Your last game always waits here. Press A to jump straight back in.", 1, 6, pal, Modifier.offset(540.dp, 84.dp)) {
            FireButton("Skip tour", pal, false, style = FireButtonStyle.Quiet, height = 42.dp)
            FireButton("Next", pal, true, height = 42.dp)
        }
    }

    @Test fun handover() = board("handover_hearth") { pal -> FireStarting(FireApp.Hearth, "Super Metroid", pal) }

    @Test fun partDialog() = board("part_dialog", art = true) { pal ->
        Home(pal, -1)
        FireScrim(pal) {
            FireDialogCard("Remove “SNES” from Hearth?", pal, text = "The 112 games stay in their folder. Hearth only forgets this platform; you can add it again later.") {
                FireButton("Cancel", pal, true, style = FireButtonStyle.Quiet)
                FireButton("Remove", pal, false, style = FireButtonStyle.Accent)
            }
        }
    }

    @Test fun partPicker() = board("part_picker") { pal ->
        FireScrim(pal) {
            FireDialogCard("Sort by", pal, text = "The lit ember is the current choice.", content = {
                FireRow("A to Z", pal, false, ember = true)
                FireRow("Last played", pal, true)
                FireRow("Most played", pal, false)
            }) { FireButton("Cancel", pal, false, style = FireButtonStyle.Quiet) }
        }
    }

    @Test fun partSearch() = board("part_search") { pal ->
        FireSearchScreen(FireApp.Hearth, "chro", "Type a title", "3 games", pal, headerRight = { FireStatus("16:48", 82, pal) }, keyGrid = {
            FireKeyGrid(FireKeys.PLAIN.take(4), pal, 1 to 8)
        }) {
            listOf("Chrono Trigger" to "SNES", "Chrono Cross" to "PlayStation", "Chrono Trigger DS" to "Nintendo DS").forEachIndexed { i, (t, p) ->
                FireRow(t, pal, false, Modifier.height(64.dp), sub = p, leading = { Box(Modifier.size(40.dp, 52.dp).background(listOf(Color(0xFF4B2A5A), Color(0xFF2E4A3A), Color(0xFF6A3A26))[i], androidx.compose.foundation.shape.RoundedCornerShape(10.dp))) })
            }
        }
    }

    @Test fun partStart() = board("part_start", art = true) { pal ->
        Home(pal, -1)
        Box(Modifier.fillMaxSize().background(pal.scrim.copy(alpha = 0.35f))) {
            FireMenuPanel("Menu", pal, Modifier.align(Alignment.BottomEnd).padding(top = 44.dp, bottom = 48.dp, end = 16.dp)) {
                FireRow("Theme and look", pal, true, icon = FireIcons.theme)
                FireRow("Settings", pal, false, icon = FireIcons.settings)
                FireRow("Switch to Cauldron", pal, false, icon = FireIcons.home)
                FireRow("Tour again", pal, false, icon = FireIcons.cursor)
                FireRow("Controllers", pal, false, icon = FireIcons.pad)
                FireRow("Sleep", pal, false, icon = FireIcons.moon)
            }
        }
    }

    @Test fun partLoading() = board("part_loading", art = true) { pal ->
        Home(pal)
        FireLoadingLine(pal, Modifier.offset(y = 56.dp), progress = 0.46f)
        Box(Modifier.fillMaxSize().padding(bottom = 68.dp), contentAlignment = Alignment.BottomCenter) { FireMessage("Found 12 new games", pal) }
    }

    @Test fun partEmpty() = board("part_empty") { pal ->
        FireStateScreen("No PSP games yet", "Hearth looks in the folder you chose for PSP. Pick another folder or add games to this one.", pal, mark = { FireDimMark(FireApp.Hearth, pal) }) {
            FireButton("Choose a folder", pal, true, height = 48.dp)
            FireButton("Settings", pal, false, height = 48.dp)
        }
    }

    @Test fun partError() = board("part_error") { pal ->
        FireStateScreen("This page didn’t load", "Wildfire couldn’t reach example.org. Check the Wi-Fi, then try again.", pal, mark = { FireCoal(pal) }) {
            FireButton("Try again", pal, true, height = 48.dp)
            FireButton("Back", pal, false, height = 48.dp)
            FireButton("Details", pal, false, height = 48.dp)
        }
    }

    @Test fun partLongPress() = board("part_longpress") { pal ->
        Box(Modifier.fillMaxSize()) {
            FirePopupMenu(pal, Modifier.offset(420.dp, 236.dp)) {
                FireRow("Favorite", pal, true)
                FireRow("Hide this game", pal, false)
                FireRow("Edit name and art", pal, false)
                FireRow("Choose the emulator", pal, false)
            }
        }
    }

    @Test fun partPermission() = board("part_permission", art = true) { pal ->
        Home(pal, -1)
        FireScrim(pal) {
            FireDialogCard("Let Hearth see notifications?", pal, text = "Hearth shows what’s playing and your downloads in the quick menu. Nothing leaves your device. Android asks next.") {
                FireButton("Not now", pal, false, style = FireButtonStyle.Quiet)
                FireButton("Continue", pal, true, style = FireButtonStyle.Accent)
            }
        }
    }

    @Test fun partUpdate() = board("part_update", art = true) { pal ->
        Home(pal, -1)
        FireScrim(pal) {
            FireDialogCard("Hearth 0.3.0 is ready", pal, text = "You have 0.2.1. The update downloads from GitHub.", content = {
                listOf("Firelight look in every screen", "Search with Hearth’s own keys", "Runs on Android 12 and newer").forEach {
                    Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        FireEmberDot(true, pal, size = 6.dp)
                        androidx.compose.foundation.text.BasicText(it, Modifier.padding(start = 10.dp), style = fireText(FireType.BODY, pal.text))
                    }
                }
            }) {
                FireButton("Later", pal, false, style = FireButtonStyle.Quiet)
                FireButton("Update", pal, true, style = FireButtonStyle.Accent)
            }
        }
    }

    private val swatchColors = listOf(0xFFFFB454, 0xFFFF8A3D, 0xFFF06A5A, 0xFFE05B8C, 0xFF9B7BEA, 0xFF5FA8E8, 0xFF4CC2A0, 0xFFA8C060).map { Color(it) }

    @Composable
    private fun Settings(pal: FirePal, page: Int, title: String, text: String, extra: (@Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit)? = null, rows: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
        val names = listOf("Library", "Artwork", "Emulators", "Look and sound", "Controls", "System")
        FireSettingsPage(
            FireApp.Hearth, "Hearth", names[page], fireSettingsTabs(HearthSettingsCards), fireSettingsTabIndex(page), pal,
            onBack = {},
            headerRight = { FireIconButton(FireIcons.search, "Search", pal, false); FireStatus("16:48", 82, pal) },
            barLeft = { FireButton("Search settings", pal, false, height = 42.dp) },
            about = { FireAboutPanel(title, text, pal, extra = extra) }, rows = rows,
        )
    }

    @Test fun setLook() = board("set_look") { pal ->
        Settings(pal, 3, "Accent colour", "Tints the glow of focus, the embers and the main buttons. The warm room stays the same in every colour.") {
            FireSettingGroup("Look", pal)
            FireSettingRow("Theme", pal, false, sub = "Dark, Light, AMOLED or the phone’s") { FireSettingValue("Dark", pal, false) }
            FireSettingRow("Accent colour", pal, true) { FireSwatches(swatchColors, 0, pal) }
            FireSettingRow("Background blur", pal, false, sub = "How soft the artwork behind the screens is") { FireSettingBar(0.5f, "15", pal, false) }
            FireSettingRow("Match Hearth", pal, false, sub = "Cauldron, Ember and Wildfire take Hearth’s theme") { FireSwitch(true, pal) }
            FireSettingGroup("Sound and feel", pal)
            FireSettingRow("Sounds", pal, false, sub = "Moving, selecting, going back") { FireSwitch(true, pal) }
            FireSettingRow("Vibration", pal, false) { FireSwitch(false, pal) }
            FireSettingRow("Animations", pal, false, sub = "Focus, page changes, the splash; off follows Android’s Remove animations") { FireSwitch(true, pal) }
        }
    }

    @Test fun setControls() = board("set_controls") { pal ->
        Settings(pal, 4, "Button layout", "Nintendo controllers have A on the right, Xbox controllers at the bottom. The hints at the bottom of every screen follow what you pick here.") {
            FireSettingGroup("Buttons", pal)
            FireSettingRow("Button layout", pal, true, sub = "Which face button is which") { FireSettingValue("Xbox (A at the bottom)", pal, true) }
            FireSettingRow("Confirm button", pal, false, sub = "A or B to select") { FireSettingValue("A", pal, false) }
            FireSettingRow("Hints show", pal, false, sub = "The letters printed on your controller") { FireSettingValue("Match the layout", pal, false) }
            FireSettingGroup("Controllers", pal)
            FireSettingRow("Retroid Pocket built-in", pal, false, sub = "Connected", ember = true) { FireSettingValue("Player 1", pal, false) }
            FireSettingRow("8BitDo Ultimate", pal, false, sub = "Not connected", ember = false) { FireSettingValue("Player 2", pal, false) }
            FireSettingRow("Vibration strength", pal, false) { FireSettingBar(0.6f, "60%", pal, false) }
        }
    }

    @Test fun setSystem() = board("set_system") { pal ->
        Settings(pal, 5, "Update", "The new version downloads from GitHub and installs over this one. Your games and settings stay.", extra = {
            FireButton("Update now", pal, false, style = FireButtonStyle.Accent)
        }) {
            FireSettingGroup("Updates", pal)
            FireSettingRow("Hearth 0.3.0 is ready", pal, true, sub = "You have 0.2.1", ember = true) { FireSettingValue("Update", pal, true) }
            FireSettingRow("Pre-releases", pal, false, sub = "Try new versions before everyone else") { FireSwitch(false, pal) }
            FireSettingGroup("Data", pal)
            FireSettingRow("Back up settings", pal, false, sub = "To Hearth/Backup on your storage") { FireSettingValue("Last: yesterday", pal, false) }
            FireSettingRow("Import", pal, false, sub = "From a backup file") { FireSettingValue("", pal, false) }
            FireSettingGroup("Android", pal)
            FireSettingRow("Notifications", pal, false, sub = "Not allowed: what’s playing and downloads stay hidden", ember = false) { FireSettingValue("Allow in Android settings", pal, false) }
            FireSettingRow("Licences", pal, false, sub = "Fraunces, Inter, Coil, Lemuroid and more") { FireSettingValue("", pal, false) }
        }
    }

    @Test fun setLibrary() = board("set_library") { pal ->
        Settings(pal, 0, "SNES", "Shown on the home screen with 112 games. Cauldron plays them. Hide it here to keep the games but take the tile away.") {
            FireSettingGroup("Where your games are", pal)
            FireSettingRow("Games folder", pal, false, sub = "…/Roms: one folder per platform") { FireSettingValue("Change", pal, false) }
            FireSettingGroup("Platforms", pal)
            FireSettingRow("SNES", pal, true, sub = "112 games · Cauldron", ember = true) { FireSettingValue("Show", pal, true) }
            FireSettingRow("Game Boy Advance", pal, false, sub = "48 games · Cauldron", ember = true) { FireSettingValue("Show", pal, false) }
            FireSettingRow("PSP", pal, false, sub = "14 games · no emulator yet", ember = false) { FireSettingValue("Choose one", pal, false) }
            FireSettingRow("Hidden games", pal, false, sub = "3 hidden") { FireSettingValue("", pal, false) }
        }
    }

    @Test fun licences() = board("licences") { pal ->
        val ofl = "This Font Software is licensed under the SIL Open Font License, Version 1.1. Permission is hereby granted, free of charge, to any person obtaining a copy of the Font Software, to use, study, copy, merge, embed, modify, redistribute, and sell modified and unmodified copies of the Font Software…"
        FireLicences(
            FireApp.Hearth,
            listOf(FireLicence("Fraunces", "SIL Open Font License 1.1", "Copyright 2020 The Fraunces Project Authors", ofl), FireLicence("Inter", "SIL Open Font License 1.1", "", ofl), FireLicence("Coil", "Apache License 2.0", "", ""), FireLicence("Jetpack Compose", "Apache License 2.0", "", ""), FireLicence("Lemuroid", "GPL 3.0", "", ""), FireLicence("Kotlin", "Apache License 2.0", "", "")),
            0, pal, onBack = {}, headerRight = { FireIconButton(FireIcons.search, "Search", pal, false); FireStatus("16:48", 82, pal) },
        )
    }

    @Test fun crash() = board("crash") { pal ->
        Column(Modifier.fillMaxSize()) {
            FireStateScreen("Hearth stopped", "Something went wrong. Restart to carry on: your games and settings are safe. Nothing was sent anywhere.", pal, Modifier.weight(1f), mark = { FireCoal(pal) }) {
                FireButton("Restart", pal, true, height = 48.dp)
                FireButton("Copy details", pal, false, height = 48.dp)
            }
            FireBottomBar(pal, listOf(FireHint("A", "Select"), FireHint("B", "Close")))
        }
    }

    @Test fun showcase() = board("showcase", art = true) { pal ->
        val tabs = listOf("Recent", "Favorites", "|", "GBA", "SNES", "PS1", "N64", "PSP", "Switch").map { if (it == "|") FireTab("", true) else FireTab(it) }
        val cov = listOf(0xFF4B2A5A, 0xFF2E4A3A, 0xFF6A3A26, 0xFF2C3E5E, 0xFF5E2A3C, 0xFF4A4A26, 0xFF2A5056, 0xFF5A3A6A).map { Color(it) }
        FireHearthShowcase(
            pal, tabs, 4, List(8) { "Game $it" }, 2, listOf(FireFact("Released", "1995"), FireFact("Genre", "RPG"), FireFact("Played", "6 h")), "16:48", 82,
            logoBox = { FireLogoBox("EarthBound", pal, 640.dp, 70.dp, logoAspect = 8f, logo = { androidx.compose.foundation.text.BasicText("EARTHBOUND", softWrap = false, maxLines = 1, style = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 60.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)) }) },
            coverArt = { i -> Box(Modifier.fillMaxSize().background(cov[i])) },
        )
    }

    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun home43() = board("home_43", art = true) { pal ->
        FireHearthHome(pal, cont, tiles.take(7), 0, "16:48", 82, columns = 4, side = 16.dp, tileHeight = 130.dp)
    }

    // The strip beside the camera on a phone held upright: a camera in the middle, and one in the left corner
    @Test @Config(qualifiers = "w720dp-h1280dp-port-mdpi") fun cameraMiddle() = board("camera_middle", art = true) { pal ->
        androidx.compose.foundation.layout.Column {
            Box(Modifier.fillMaxWidth()) {
                FireCameraStrip("16:48", 82, pal, camera = FireCamera(342.dp, 378.dp), height = 36.dp)
                Box(Modifier.align(Alignment.Center).size(26.dp).background(Color.Black, androidx.compose.foundation.shape.CircleShape))
            }
            // the time and battery are in the strip, so the header shows neither
            FireHearthHome(pal, cont, tiles.take(6), 0, "", null, columns = 2, side = 16.dp, tileHeight = 120.dp, hints = listOf(FireHint("A", "Open"), FireHint("Y", "Search"), FireHint("Start", "Menu")))
        }
    }

    @Test @Config(qualifiers = "w720dp-h1280dp-port-mdpi") fun cameraCorner() = board("camera_corner", art = true) { pal ->
        androidx.compose.foundation.layout.Column {
            Box(Modifier.fillMaxWidth()) {
                FireCameraStrip("16:48", 82, pal, camera = FireCamera(14.dp, 50.dp), height = 36.dp)
                Box(Modifier.align(Alignment.CenterStart).padding(start = 19.dp).size(26.dp).background(Color.Black, androidx.compose.foundation.shape.CircleShape))
            }
            // the time and battery are in the strip, so the header shows neither
            FireHearthHome(pal, cont, tiles.take(6), 0, "", null, columns = 2, side = 16.dp, tileHeight = 120.dp, hints = listOf(FireHint("A", "Open"), FireHint("Y", "Search"), FireHint("Start", "Menu")))
        }
    }

    // Held sideways with the camera at the left: header, tiles and bar move in together; the background stays whole
    @Test fun cameraSideways() = board("camera_sideways", art = true) { pal ->
        Box(Modifier.fillMaxSize()) {
            FireHearthHome(pal, cont, tiles, 0, "16:48", 82, modifier = Modifier.fireClearOfCamera(androidx.compose.foundation.layout.PaddingValues(start = 36.dp + FIRE_CAMERA_GAP)))
            Box(Modifier.align(Alignment.CenterStart).padding(start = 5.dp).size(26.dp).background(Color.Black, androidx.compose.foundation.shape.CircleShape))
        }
    }

    @Test @Config(qualifiers = "w720dp-h1280dp-port-mdpi") fun homeUpright() = board("home_upright", art = true) { pal ->
        FireHearthHome(pal, cont, tiles.take(6), 0, "16:48", 82, columns = 2, side = 16.dp, tileHeight = 120.dp, hints = listOf(FireHint("A", "Open"), FireHint("Y", "Search"), FireHint("Start", "Menu")))
    }


    private val appColors = listOf(0xFF6A3A26, 0xFF2F5A3E, 0xFF6A3048, 0xFF2E4670, 0xFF8A2E2E, 0xFF2E6A40, 0xFF2E4A7A, 0xFF3A3A6A, 0xFF5A5A2E, 0xFF3A3A3A, 0xFF5A3A7A, 0xFF2E5A5A, 0xFF4A2E6A, 0xFF6A5A2E).map { Color(it) }

    @Test fun hearthApps() = board("hearth_apps", art = true) { pal ->
        val names = listOf("Cauldron", "Wildfire", "Ember", "Discord", "YouTube", "Spotify", "Steam Link", "Moonlight", "Files", "Settings", "Camera", "Chrome", "Play Store", "Clock")
        FireHearthApps(pal, names, 0, "16:48", 82, icon = { i -> Box(Modifier.fillMaxSize().background(appColors[i])) })
    }

    private val running = listOf(HearthRunning("Cauldron", "212 MB · 2 min ago"), HearthRunning("Wildfire", "340 MB · 1 h ago"), HearthRunning("Discord", "180 MB · 3 h ago"), HearthRunning("Spotify", "120 MB · 5 h ago"))

    @Test fun hearthSwitcher() = board("hearth_switcher", art = true) { pal ->
        val pics = listOf(Color(0xFF1A1636), Color(0xFFF4EEE6), Color(0xFF36393F), Color(0xFF141414))
        FireHearthSwitcher(pal, running, 0, "4 open", picture = { i -> Box(Modifier.fillMaxSize().background(pics[i])) }, icon = { i -> Box(Modifier.fillMaxSize().background(appColors[listOf(0, 1, 3, 5)[i]])) })
    }

    private fun qam(name: String, tab: Int, content: @Composable androidx.compose.foundation.layout.ColumnScope.(FirePal) -> Unit) = board(name, art = true) { pal ->
        Home(pal, -1)
        FireHearthQuick(pal, tab, "16:48 · 82%") { content(pal) }
    }

    @Test fun qamApps() = qam("hearth_qam_apps", 1) { pal ->
        HearthQamApps(pal, "Root · 3 apps open", running.take(3), 0, icon = { i -> Box(Modifier.fillMaxSize().background(appColors[listOf(0, 1, 3)[i]])) })
    }

    @Test fun qamActivity() = qam("hearth_qam_activity", 2) { pal ->
        HearthQamActivity(pal, "Finding artwork", "SNES · SteamGridDB", "48 / 112", 48f / 112f,
            listOf(HearthLaunch("Super Metroid", "Cauldron · Standard", "OK"), HearthLaunch("Spyro 2", "Cauldron · Standard", "OK"), HearthLaunch("Zelda: BotW", "Yuzu · not installed", "Failed")), 0)
    }

    @Test fun qamNotifications() = qam("hearth_qam_notifications", 3) { pal ->
        HearthQamNotifications(pal, "Lo-fi beats to rest to" to "Spotify · Chill Hop", true,
            listOf(HearthNotice("Max", "Max · Discord", "Up for co-op tonight?", "5 min"), HearthNotice("Wildfire", "Wildfire", "Cauldron-0.4.0.apk downloaded", "12 min")), 1,
            mediaArt = { Box(Modifier.fillMaxSize().background(Color(0xFF6A3048))) })
    }


    /**
     * The real app: Hearth's own AppRoot with its own view model, on [data] as if it had been saved on the device. It opens
     * [open] (the start screen when null) and is drawn as it is, in controller mode, so the focused item shows. The 1280 by 720 picture is
     * about 837 by 471 of Hearth's own units, close to a Retroid Pocket, so everything is larger than on the boards.
     */
    @OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class, androidx.compose.ui.test.ExperimentalTestApi::class)
    private fun real(
        name: String, data: AppData?,
        /** The space a camera takes at the left and the right of a screen held sideways, in Hearth's units. */
        camera: Pair<Int, Int>? = null,
        /** Tapped by a finger one after the other, as shares of the screen's width and height. */
        taps: List<Pair<Float, Float>> = emptyList(),
        /** Pressed on the D-pad before the picture is taken. */
        keys: List<androidx.compose.ui.input.key.Key> = emptyList(),
        /** Runs before the picture is taken, with a way to let time pass. */
        then: ((AppViewModel, (Long) -> Unit) -> Unit)? = null,
        /** Checked when the picture is taken. */
        after: ((AppViewModel) -> Unit)? = null,
        /** As in the edition with the quick menu. */
        qam: Boolean = true,
        /** Every row of the settings, of both editions. */
        rows: Boolean = false,
        open: ((AppViewModel) -> Unit)? = null,
    ) {
        val context = org.robolectric.RuntimeEnvironment.getApplication()
        java.io.File(context.filesDir, "appdata.json").let { f ->
            if (data == null) f.delete() else f.writeText(kotlinx.serialization.json.Json { encodeDefaults = true }.encodeToString(AppData.serializer(), data))
        }
        // the simulated device: storage without access for Hearth (so it never scans), a 24-hour clock, 82 % battery
        org.robolectric.shadows.ShadowEnvironment.addExternalDir("storage")
        org.robolectric.Shadows.shadowOf(context.getSystemService(android.app.AppOpsManager::class.java))
            .setMode("android:manage_external_storage", android.os.Process.myUid(), context.packageName, android.app.AppOpsManager.MODE_IGNORED)
        android.provider.Settings.System.putString(context.contentResolver, android.provider.Settings.System.TIME_12_24, "24")
        @Suppress("DEPRECATION")
        context.sendStickyBroadcast(android.content.Intent(android.content.Intent.ACTION_BATTERY_CHANGED).putExtra("level", 82).putExtra("scale", 100))
        val clock = java.util.Calendar.getInstance().apply { set(2026, 0, 15, 16, 48, 0) }.timeInMillis
        Store.forget()
        val vm = AppViewModel(context)
        rule.setContent {
            val input = androidx.compose.ui.platform.LocalInputModeManager.current
            androidx.compose.runtime.LaunchedEffect(Unit) { input.requestInputMode(androidx.compose.ui.input.InputMode.Keyboard) }
            androidx.compose.runtime.CompositionLocalProvider(app.hearth.home.ui.LocalClock provides { clock },
                app.hearth.home.ui.LocalFakeCamera provides camera?.let { it.first.dp to it.second.dp },
                app.hearth.home.ui.LocalFakeQam provides qam, app.hearth.home.ui.LocalAllRows provides rows,
            ) { AppRoot(vm) }
        }
        // the app's own short waits (the splash, the first focus) run on the main looper and on the test's clock
        fun settle(ms: Long) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(ms))
            rule.mainClock.advanceTimeBy(ms)
            rule.waitForIdle()
        }
        // which emulators are installed is read on another thread: wait for it
        for (i in 1..100) { if (data == null || vm.isInstalled(sampleEmulator())) break; org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle(); Thread.sleep(50) }
        settle(1500)
        if (open != null) { rule.runOnUiThread { open(vm) }; settle(1000) }
        for (k in keys) { rule.onRoot().performKeyInput { pressKey(k) }; settle(400) }
        then?.invoke(vm) { settle(it) }
        for ((x, y) in taps) { rule.onRoot().performTouchInput { click(Offset(width * x, height * y)) }; settle(1200) }
        // pictures load on another thread
        repeat(6) { Thread.sleep(50); settle(200) }
        after?.invoke(vm)
        rule.onRoot().captureRoboImage("build/screens/$name.png")
    }

    /** A library like the canvas's: eight entries, one platform without an emulator, a game played two hours ago. */
    private fun library(settings: (Settings) -> Settings = { it }): AppData {
        val counts = listOf(
            Triple("gba", "Game Boy Advance", 48), Triple("snes", "SNES", 112), Triple("psx", "PlayStation", 36),
            Triple("n64", "Nintendo 64", 22), Triple("psp", "PSP", 14), Triple("switch", "Switch", 9),
        )
        val titles = listOf("Chrono Trigger", "Donkey Kong Country 2", "EarthBound", "F-Zero", "Final Fantasy VI", "Kirby Super Star", "Mega Man X", "Secret of Mana", "Super Metroid")
        val games = counts.associate { (id, _, n) ->
            id to List(n) { i -> GameEntry("$id-$i", id, if (id == "snes" && i < titles.size) titles[i] else "Game " + (i + 1).toString().padStart(3, '0'), "/roms/$id/$i.zip") }
        }
        val now = System.currentTimeMillis()
        val hour = 3_600_000L
        return AppData(
            settings = settings(
                Settings(
                    accent = 6, platformGrid = true, animations = false, uiSounds = false, autoCover = false, autoDetails = false, autoUpdate = false, weeklyBackup = false,
                    ratioMigrated = true, firstRunDone = true, tourDone = true, qamTourDone = true, tipArtDone = true, tipEmuDone = true,
                    controllerMode = 1, romRoot = "/roms", lastGameId = "snes-8", lastSystemId = "snes",
                ),
            ),
            systems = counts.map { (id, name, _) -> SystemCfg(id, name, "/roms/$id", listOf("zip"), if (id == "psp") "" else "sample") },
            games = games,
            meta = buildMap {
                put("snes-8", GameMeta(lastPlayed = now - 2 * hour - 60_000, plays = 14, released = "1994", genre = "Action"))
                put("snes-2", GameMeta(lastPlayed = now - 14 * 24 * hour, plays = 3, released = "1995", genre = "RPG", developer = "Ape · HAL", publisher = "Nintendo"))
                put("snes-0", GameMeta(favorite = true)); put("snes-6", GameMeta(favorite = true))
            },
            // an emulator that is always there: this app itself
            customEmulators = listOf(sampleEmulator()),
        )
    }

    /** A plain drawn picture as a file: two rows of hills and a sun, in [c]. */
    private fun picture(name: String, w: Int, h: Int, c: Long): String {
        val dir = java.io.File(org.robolectric.RuntimeEnvironment.getApplication().filesDir, "art").apply { mkdirs() }
        val b = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
        val cv = android.graphics.Canvas(b)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        fun shade(k: Float): Int { val a = c.toInt(); return android.graphics.Color.rgb(((a shr 16 and 255) * k).toInt().coerceAtMost(255), ((a shr 8 and 255) * k).toInt().coerceAtMost(255), ((a and 255) * k).toInt().coerceAtMost(255)) }
        cv.drawColor(shade(0.7f))
        paint.color = shade(1.7f); cv.drawCircle(w * 0.66f, h * 0.3f, minOf(w, h) * 0.2f, paint)
        for ((k, y) in listOf(1.1f to 0.62f, 0.45f to 0.78f)) {
            val p = android.graphics.Path().apply { moveTo(0f, h * y); for (i in 1..6) lineTo(w * i / 6f, h * (y + if (i % 2 == 0) 0.06f else -0.12f)); lineTo(w.toFloat(), h.toFloat()); lineTo(0f, h.toFloat()); close() }
            paint.color = shade(k); cv.drawPath(p, paint)
        }
        val file = java.io.File(dir, "$name.png")
        file.outputStream().use { b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        return file.path
    }

    private val hues = listOf(0xFF4B2A5A, 0xFF2E4A3A, 0xFF8A4A2C, 0xFF2C3E5E, 0xFF5E2A3C, 0xFF4A4A26, 0xFF2A5056, 0xFF5A3A6A, 0xFF7A3550)

    /** [library] with pictures: covers for the first nine SNES games, backgrounds for them too. */
    private fun artLibrary(settings: (Settings) -> Settings = { it }): AppData = library(settings).let { d ->
        d.copy(meta = d.meta + hues.indices.associate { i -> "snes-$i" to (d.meta["snes-$i"] ?: GameMeta()).copy(cover = picture("c$i", 200, 300, hues[i]), hero = picture("h$i", 640, 360, hues[i])) } +
            ("snes-2" to d.meta["snes-2"]!!.copy(cover = picture("c2", 200, 300, hues[2]), hero = picture("h2", 640, 360, hues[2]), summary = "A boy, his bat and three friends set out to stop a star that fell on a quiet town.")))
    }

    /** EarthBound with a drawn logo: two bars and a disc, with empty margins around them. */
    private fun AppData.withLogo(): AppData {
        val file = java.io.File(java.io.File(org.robolectric.RuntimeEnvironment.getApplication().filesDir, "art").apply { mkdirs() }, "logo2.png")
        val b = android.graphics.Bitmap.createBitmap(640, 400, android.graphics.Bitmap.Config.ARGB_8888)
        val cv = android.graphics.Canvas(b)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        paint.color = 0xFFFFD76A.toInt(); cv.drawRoundRect(60f, 90f, 580f, 210f, 30f, 30f, paint)
        paint.color = 0xFF8C2B1C.toInt(); cv.drawRoundRect(120f, 225f, 520f, 290f, 16f, 16f, paint); cv.drawCircle(320f, 150f, 44f, paint)
        file.outputStream().use { b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        return copy(meta = meta + ("snes-2" to meta["snes-2"]!!.copy(logo = file.path)))
    }

    private fun sampleEmulator() = EmulatorDef(id = "sample", name = "Cauldron", packages = listOf(org.robolectric.RuntimeEnvironment.getApplication().packageName))

    @Test fun realStart() = real("real_start", null)

    private val snes: (AppViewModel) -> Unit = { vm -> vm.focusMemory["snes"] = "snes-2"; vm.open(Screen.Games("snes")) }
    @Test fun realGames() = real("real_games", artLibrary(), open = snes)
    @Test fun realGamesLight() = real("real_games_light", artLibrary { it.copy(theme = ThemeMode.LIGHT) }, open = snes)
    /** SNES with 4:3 covers: some are box art close to that shape, some SteamGridDB's wide pictures, cropped from the centre. */
    private fun covers43(settings: (Settings) -> Settings) = artLibrary(settings).let { d -> d.copy(
        systems = d.systems.map { if (it.id == "snes") it.copy(artRatio = "4:3") else it },
        meta = d.meta + (0..8).associate { i -> "snes-$i" to (d.meta["snes-$i"] ?: GameMeta()).copy(cover = if (i % 2 == 0) picture("box$i", 512, 373, hues[i]) else picture("grid$i", 460, 215, hues[i])) },
    ) }
    @Test fun realGamesGrid43() = real("real_games_grid_43", covers43 { it.copy(gameGrid = true) }, open = snes)
    /** Favorites in 4:3: box art, a wide picture (both fill the shape), a square one (fitted) and a tall one (cropped). */
    private fun mixedFavorites(settings: (Settings) -> Settings) = covers43(settings).let { d -> d.copy(meta = d.meta + listOf(
        "snes-0" to picture("fav0", 512, 373, hues[0]), "snes-1" to picture("fav1", 460, 215, hues[1]), "snes-2" to picture("fav2", 512, 512, hues[2]), "snes-3" to picture("fav3", 600, 900, hues[3]),
    ).associate { (id, c) -> id to d.meta[id]!!.copy(cover = c, favorite = true) }) }
    private val favs: (AppViewModel) -> Unit = { vm -> vm.open(Screen.Games("__fav")) }
    @Test fun realFavorites43() = real("real_favorites_43", mixedFavorites { it.copy(gameGrid = true, favCoverShape = "4:3") }, open = favs)
    /** In 16:9 the wide picture fills the shape too; box art and the square one stay whole. */
    @Test fun realFavorites169() = real("real_favorites_169", mixedFavorites { it.copy(gameGrid = true, favCoverShape = "16:9") }, open = favs)
    /** The upright Showcase follows the same rules as the grid: the square cover in the middle is whole in 2:3. */
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneShowcaseFavorites() = real("real_phone_showcase_favorites", mixedFavorites { it.copy(controllerMode = 2, gameStyle = 1) }) { vm -> vm.focusMemory["__fav"] = "snes-2"; favs(vm) }
    @Test fun coverShapes() {
        org.junit.Assert.assertEquals(listOf("2:3", "3:4", "1:1", "4:3", "16:9"), COVER_SHAPES)
        org.junit.Assert.assertEquals("2:3", SystemCfg("snes", "SNES", "", emptyList(), "").artRatio)
        org.junit.Assert.assertEquals("460x215,920x430", Scrapers.SteamGridDb.sizes("4:3"))
        org.junit.Assert.assertEquals("600x900,342x482,660x930", Scrapers.SteamGridDb.sizes("3:4"))
    }
    @Test fun realGamesGrid() = real("real_games_grid", artLibrary { it.copy(gameGrid = true) }, open = snes)
    @Test fun realGamesCards() = real("real_games_cards", artLibrary { it.copy(gameCards = true) }, open = snes)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun realGames43() = real("real_games_43", artLibrary(), open = snes)
    @Test @Config(qualifiers = "w720dp-h1280dp-port-mdpi") fun realGamesUpright() = real("real_games_upright", artLibrary { it.copy(controllerMode = 2) }, open = snes)

    @Test fun realHome() = real("real_home", library())
    @Test fun realHomeLight() = real("real_home_light", library { it.copy(theme = ThemeMode.LIGHT) })
    @Test fun realHomeAmoled() = real("real_home_amoled", library { it.copy(theme = ThemeMode.AMOLED) })
    @Test fun realHomeList() = real("real_home_list", library { it.copy(platformGrid = false) })
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun realHome43() = real("real_home_43", library())
    @Test @Config(qualifiers = "w720dp-h1280dp-port-mdpi") fun realHomeUpright() = real("real_home_upright", library { it.copy(controllerMode = 2) })

    // the start page with pictures: held sideways, scrolled with the D-pad, beside a camera, on a 4:3 screen and on a phone
    private val right = androidx.compose.ui.input.key.Key.DirectionRight
    @Test fun realHomeArt() = real("real_home_art", artLibrary())
    @Test fun realHomeScrolled() = real("real_home_scrolled", artLibrary(), keys = listOf(right, right, right, right, androidx.compose.ui.input.key.Key.DirectionDown))
    @Test fun realHomeNew() = real("real_home_new", library().let { d -> d.copy(settings = d.settings.copy(lastGameId = null), meta = emptyMap()) })
    @Test @Config(qualifiers = "w1280dp-h576dp-land-mdpi") fun realHomeCamera() = real("real_home_camera", artLibrary(), camera = 50 to 0)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun realHomeArt43() = real("real_home_art_43", artLibrary())
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneHome() = real("real_phone_home", artLibrary { it.copy(controllerMode = 2) })
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneShowcase() = real("real_phone_showcase", artLibrary { it.copy(controllerMode = 2, gameStyle = 1) }, open = snes)
    // a finger: a cover at the side only comes to the middle, the one in the middle starts its game
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneShowcaseSide() {
        var v: AppViewModel? = null
        real("real_phone_showcase_side", artLibrary { it.copy(controllerMode = 2, gameStyle = 1) }, taps = listOf(0.97f to 0.35f)) { vm -> v = vm; snes(vm) }
        org.junit.Assert.assertTrue("a tap at the side must not open a game: " + v!!.current, v!!.current is Screen.Games)
        org.junit.Assert.assertNotEquals("the cover at the side comes to the middle", "snes-2", v!!.focusMemory["snes"])
    }
    /** A favourite that was also played last: the star at the top right of the cover, the chip at the bottom left. */
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneShowcaseLast() = real("real_phone_showcase_last", artLibrary { it.copy(controllerMode = 2, gameStyle = 1, lastGameId = "snes-2") }.let { d -> d.copy(meta = d.meta + ("snes-2" to d.meta["snes-2"]!!.copy(favorite = true))) }, open = snes)
    /** From a game with everything to one with nothing: the cover and the name stay where they are. */
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneShowcasePlain() = real("real_phone_showcase_plain", artLibrary { it.copy(controllerMode = 2, gameStyle = 1) }.let { d -> d.copy(meta = d.meta + ("snes-2" to GameMeta(cover = d.meta["snes-2"]!!.cover, hero = d.meta["snes-2"]!!.hero))) }, open = snes)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneShowcaseLongName() = real("real_phone_showcase_long", artLibrary { it.copy(controllerMode = 2, gameStyle = 1) }.let { d -> d.copy(meta = d.meta + ("snes-2" to d.meta["snes-2"]!!.copy(titleOverride = "The Legend of the Lantern Keepers and the Long Winter Road", summary = "A boy, his bat and three friends set out to stop a star that fell on a quiet town. On the way they meet strange people, stranger animals and a very old machine that remembers all of them."))) }, open = snes)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneShowcaseOpen() {
        val heard = mutableListOf<app.hearth.home.ui.firelight.FireSound>()
        Sounds.heard = { heard += it }
        try { real("real_phone_showcase_open", artLibrary { it.copy(controllerMode = 2, gameStyle = 1) }, taps = listOf(0.97f to 0.35f, 0.5f to 0.35f), open = snes) } finally { Sounds.heard = null }
        org.junit.Assert.assertTrue("a tap in the middle starts the game: $heard", app.hearth.home.ui.firelight.FireSound.Launch in heard)
    }
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneGamePage() = real("real_phone_game_page", artLibrary { it.copy(controllerMode = 2, gameStyle = 1) }.withLogo()) { vm -> snes(vm); vm.open(Screen.Game("snes-2")) }
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneGamePageLight() = real("real_phone_game_page_light", artLibrary { it.copy(controllerMode = 2, gameStyle = 1, theme = ThemeMode.LIGHT) }) { vm -> snes(vm); vm.open(Screen.Game("snes-2")) }
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneGamePageNoArt() = real("real_phone_game_page_no_art", artLibrary { it.copy(controllerMode = 2, gameStyle = 1) }.let { d -> d.copy(meta = d.meta + ("snes-2" to d.meta["snes-2"]!!.copy(hero = null))) }) { vm -> snes(vm); vm.open(Screen.Game("snes-2")) }
    private fun phonePage(name: String, change: (GameMeta) -> GameMeta) = real(name, artLibrary { it.copy(controllerMode = 2, gameStyle = 1) }.withLogo().let { d -> d.copy(meta = d.meta + ("snes-2" to change(d.meta["snes-2"]!!))) }) { vm -> snes(vm); vm.open(Screen.Game("snes-2")) }
    /** No details: the same cover, the group in the middle. No cover: the logo; not even that: the name. */
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneGamePagePlain() = phonePage("real_phone_game_page_plain") { it.copy(released = null, genre = null, developer = null, publisher = null, summary = null) }
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneGamePageNoCover() = phonePage("real_phone_game_page_no_cover") { it.copy(cover = null) }
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneGamePageNameOnly() = phonePage("real_phone_game_page_name") { it.copy(cover = null, logo = null, hero = null) }
    @Test @Config(qualifiers = "w720dp-h960dp-port-mdpi") fun realGamePageUpright43() = phonePage43()
    private fun phonePage43() = real("real_game_page_upright_43", artLibrary { it.copy(controllerMode = 2, gameStyle = 1) }.withLogo()) { vm -> snes(vm); vm.open(Screen.Game("snes-2")) }
    @Test @Config(qualifiers = "w720dp-h1280dp-port-mdpi") fun realGamePageUpright() = real("real_game_page_upright", artLibrary { it.copy(controllerMode = 2, gameStyle = 1) }.withLogo()) { vm -> snes(vm); vm.open(Screen.Game("snes-2")) }
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneMenu() = real("real_phone_menu", artLibrary { it.copy(controllerMode = 2) }, open = snes, then = { vm, settle ->
        app.hearth.home.InputBus.events.tryEmit(Pad.START); settle(700)
        org.junit.Assert.assertEquals(listOf("Settings", "View", "Sort by", "Look for new games", "Platform settings", "Add platform"), (vm.dialog as Dlg.Pick).options)
    })
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneCards() = real("real_phone_cards", artLibrary { it.copy(controllerMode = 2, gameCards = true) }, open = snes)
    // a camera in the display, held sideways: at the left, and turned the other way at the right
    @Test @Config(qualifiers = "w1280dp-h576dp-land-mdpi") fun realCardsCamera() = real("real_cards_camera", artLibrary { it.copy(gameCards = true) }, camera = 50 to 0, open = snes)
    @Test @Config(qualifiers = "w1280dp-h576dp-land-mdpi") fun realShowcaseCamera() = real("real_showcase_camera", artLibrary { it.copy(gameStyle = 1) }, camera = 50 to 0, open = snes)
    @Test @Config(qualifiers = "w1280dp-h576dp-land-mdpi") fun realQamCamera() = real("real_qam_camera", artLibrary(), camera = 0 to 50) { vm -> snes(vm); vm.qamTab = "quick"; vm.qam = true }
    @Test @Config(qualifiers = "w1280dp-h576dp-land-mdpi") fun realSetCamera() = real("real_set_camera", library(), camera = 50 to 0) { vm -> vm.openSettingsPage(SettingsPages.LIBRARY) }
    @Test @Config(qualifiers = "w1280dp-h576dp-land-mdpi") fun realMenuCamera() = real("real_menu_camera", library(), camera = 0 to 50) { vm -> app.hearth.home.InputBus.events.tryEmit(Pad.START) }

    // ---- Showcase and the game page
    private val show: (Settings) -> Settings = { it.copy(gameStyle = 1) }
    @Test fun realShowcase() = real("real_showcase", artLibrary(show), open = snes)
    @Test fun realShowcaseLight() = real("real_showcase_light", artLibrary { show(it).copy(theme = ThemeMode.LIGHT) }, open = snes)
    /** The wide tile of the game played last, a favourite: its marks sit as on every cover. */
    @Test fun realShowcaseLast() = real("real_showcase_last", artLibrary { show(it).copy(lastGameId = "snes-2") }.let { d -> d.copy(meta = d.meta + ("snes-2" to d.meta["snes-2"]!!.copy(favorite = true))) }, open = snes)
    @Test fun realShowcaseHome() = real("real_showcase_home", artLibrary(show))
    @Test @Config(qualifiers = "w720dp-h1280dp-port-mdpi") fun realShowcaseUpright() = real("real_showcase_upright", artLibrary { show(it).copy(controllerMode = 2) }, open = snes)
    @Test fun realGamePage() = real("real_game_page", artLibrary(show)) { vm -> snes(vm); vm.open(Screen.Game("snes-2")) }
    // the picture keeps its colours, and the words read on a very bright and a very dark one, in every theme
    private fun pageOn(name: String, theme: ThemeMode, c: Long) = real(name, artLibrary { show(it).copy(theme = theme) }.withLogo().let { d -> d.copy(meta = d.meta + ("snes-2" to d.meta["snes-2"]!!.copy(hero = picture("page$c", 640, 360, c)))) }) { vm -> snes(vm); vm.open(Screen.Game("snes-2")) }
    @Test fun realGamePageBright() = pageOn("real_game_page_bright", ThemeMode.DARK, 0xFFC8D8E8)
    @Test fun realGamePageBrightAmoled() = pageOn("real_game_page_bright_amoled", ThemeMode.AMOLED, 0xFFC8D8E8)
    @Test fun realGamePageDarkLight() = pageOn("real_game_page_dark_light", ThemeMode.LIGHT, 0xFF14161E)
    /** Everything a page can have, on a bright picture: a name of two lines, three lines of text, more than one disc. */
    private fun pageFull(name: String, theme: ThemeMode) = real(name, artLibrary { show(it).copy(theme = theme) }.let { d -> d.copy(
        games = d.games + ("snes" to d.games["snes"]!!.map { if (it.id == "snes-2") it.copy(discs = 2) else it }),
        meta = d.meta + ("snes-2" to d.meta["snes-2"]!!.copy(hero = picture("pagefull", 640, 360, 0xFFECE9DC), titleOverride = "The Legend of the Lantern Keepers and the Long Winter Road",
            summary = "A boy, his bat and three friends set out to stop a star that fell on a quiet town. On the way they meet robots, a zoo at night, a city that is not there and a machine that only wants to be left alone, and every road leads them a little further from home than the one before.")),
    ) }) { vm -> snes(vm); vm.open(Screen.Game("snes-2")) }
    @Test fun realGamePageFull() = pageFull("real_game_page_full", ThemeMode.DARK)
    @Test fun realGamePageFullLight() = pageFull("real_game_page_full_light", ThemeMode.LIGHT)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun realGamePageFull43() = pageFull("real_game_page_full_43", ThemeMode.DARK)
    // what makes a page high, each alone and together: a logo of 150, a name of two lines, four long facts, a long description
    private fun highPage(shape: String, what: String, pad: Int = 1) = real("real_high_$what$shape", artLibrary { show(it).copy(controllerMode = pad) }.let { d ->
        val all = what.startsWith("all")
        val logo = if (what == "logo" || what == "all") java.io.File(java.io.File(org.robolectric.RuntimeEnvironment.getApplication().filesDir, "art").apply { mkdirs() }, "logohigh.png").also { f ->
            val b = android.graphics.Bitmap.createBitmap(640, 480, android.graphics.Bitmap.Config.ARGB_8888); val cv = android.graphics.Canvas(b); val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
            paint.color = 0xFFFFD76A.toInt(); cv.drawRect(0f, 0f, 640f, 480f, paint); paint.color = 0xFF8C2B1C.toInt(); cv.drawRect(40f, 40f, 600f, 300f, paint); cv.drawCircle(320f, 380f, 60f, paint)
            f.outputStream().use { b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        }.path else null
        val m = d.meta["snes-2"]!!
        d.copy(meta = d.meta + ("snes-2" to m.copy(
            logo = logo, titleOverride = if (what == "name" || what == "all_name") "The Legend of the Lantern Keepers and the Long Winter Road to the Northern Sea" else null,
            released = if (what == "facts" || all) "27 August 1994" else m.released, genre = if (what == "facts" || all) "Role-playing and adventure" else m.genre,
            developer = if (what == "facts" || all) "Ape Incorporated and HAL Laboratory" else m.developer, publisher = if (what == "facts" || all) "Nintendo Research and Development" else m.publisher,
            summary = if (what == "text" || all) "A boy, his bat and three friends set out to stop a star that fell on a quiet town. On the way they meet robots, a zoo at night, a city that is not there and a machine that only wants to be left alone, and every road leads them a little further from home than the one before." else m.summary,
        )))
    }, then = { _, _ ->
        // Hearth's own units
        val den = tagged().first().layoutInfo.density.density; val root = rule.onRoot().fetchSemanticsNode().size
        fun of(tag: String) = rule.onAllNodes(androidx.compose.ui.test.hasTestTag(tag), useUnmergedTree = true).fetchSemanticsNodes().singleOrNull { it.layoutInfo.isPlaced }
        fun words(start: String) = rule.onAllNodes(androidx.compose.ui.test.hasText(start, substring = true), useUnmergedTree = true).fetchSemanticsNodes().filter { it.layoutInfo.isPlaced }
        fun whole(w: String, n: androidx.compose.ui.semantics.SemanticsNode) {
            val r = n.boundsInRoot
            org.junit.Assert.assertEquals("$w is whole: $r, ${n.size}", n.size.height.toFloat(), r.height, 1.5f); org.junit.Assert.assertTrue("$w has a height", r.height > 8 * den); org.junit.Assert.assertTrue("$w is on the screen: $r", r.top >= 0 && r.bottom <= root.height)
        }
        val played = words("Played 14 d ago").single(); whole("the last line", played)
        val out = mutableListOf<androidx.compose.ui.text.TextLayoutResult>(); played.config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult].action!!(out); org.junit.Assert.assertEquals(1, out[0].lineCount)
        val play = tagged().filter { it.layoutInfo.isPlaced && it.config[androidx.compose.ui.semantics.SemanticsProperties.TestTag].startsWith("button:48") }; org.junit.Assert.assertEquals("Play, the star and the menu", 3, play.size)
        for (b in play) { whole("a button", b); org.junit.Assert.assertEquals(48f, b.size.height / den, 1f) }
        val about = of("game-about"); val logo = of("game-logo")
        val lines = about?.let { val t = mutableListOf<androidx.compose.ui.text.TextLayoutResult>(); it.config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult].action!!(t); whole("the description", it); t[0].lineCount } ?: 0
        for (k in listOf("Release date", "Genre", "Developer", "Publisher")) whole(k, words(k).single())
        // under the header, one below the other
        val head = rule.onAllNodes(has("SNES"), useUnmergedTree = true).fetchSemanticsNodes().filter { it.layoutInfo.isPlaced }.minOf { it.boundsInRoot.bottom }
        val top = logo ?: words(if (what == "name" || what == "all_name") "The Legend" else "EarthBound").maxBy { it.boundsInRoot.height }
        whole("the title", top); org.junit.Assert.assertTrue("the title is below the header: ${top.boundsInRoot} $head", top.boundsInRoot.top >= head)
        org.junit.Assert.assertTrue(top.boundsInRoot.bottom < play.minOf { it.boundsInRoot.top }); org.junit.Assert.assertTrue((about ?: words("Publisher").single()).boundsInRoot.bottom <= played.boundsInRoot.top)
        if (logo != null) {
            val keeps = logo.size.height / den / (150f * if (app.hearth.home.ui.LastFocus.bounds != null && root.width / den < 640) 0.75f else 1f)
            org.junit.Assert.assertTrue("the logo keeps $keeps", keeps <= 1.01f)
            if (what == "all") { if (keeps < 0.99f) org.junit.Assert.assertTrue("first the description, $lines", lines <= 2); if (lines < 2) org.junit.Assert.assertTrue("then the logo, $keeps", keeps <= 0.68f) }
        }
    }) { vm -> snes(vm); vm.open(Screen.Game("snes-2")) }
    @Test fun highLogo() = highPage("", "logo")
    @Test fun highName() = highPage("", "name")
    @Test fun highFacts() = highPage("", "facts")
    @Test fun highText() = highPage("", "text")
    @Test fun highAll() = highPage("", "all")
    @Test fun highAllname() = highPage("", "all_name")
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun highLogo43() = highPage("_43", "logo")
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun highName43() = highPage("_43", "name")
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun highFacts43() = highPage("_43", "facts")
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun highText43() = highPage("_43", "text")
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun highAll43() = highPage("_43", "all")
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun highAllname43() = highPage("_43", "all_name")
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun highLogoSquare() = highPage("_square", "logo")
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun highNameSquare() = highPage("_square", "name")
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun highFactsSquare() = highPage("_square", "facts")
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun highTextSquare() = highPage("_square", "text")
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun highAllSquare() = highPage("_square", "all")
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun highAllnameSquare() = highPage("_square", "all_name")
    @Test @Config(qualifiers = "w1280dp-h576dp-land-mdpi") fun highLogoSide() = highPage("_side", "logo")
    @Test @Config(qualifiers = "w1280dp-h576dp-land-mdpi") fun highNameSide() = highPage("_side", "name")
    @Test @Config(qualifiers = "w1280dp-h576dp-land-mdpi") fun highFactsSide() = highPage("_side", "facts")
    @Test @Config(qualifiers = "w1280dp-h576dp-land-mdpi") fun highTextSide() = highPage("_side", "text")
    @Test @Config(qualifiers = "w1280dp-h576dp-land-mdpi") fun highAllSide() = highPage("_side", "all")
    @Test @Config(qualifiers = "w1280dp-h576dp-land-mdpi") fun highAllnameSide() = highPage("_side", "all_name")
    @Test @Config(qualifiers = "w640dp-h320dp-land-xhdpi") fun highLogoLow() = highPage("_low", "logo")
    @Test @Config(qualifiers = "w640dp-h320dp-land-xhdpi") fun highNameLow() = highPage("_low", "name")
    @Test @Config(qualifiers = "w640dp-h320dp-land-xhdpi") fun highFactsLow() = highPage("_low", "facts")
    @Test @Config(qualifiers = "w640dp-h320dp-land-xhdpi") fun highTextLow() = highPage("_low", "text")
    @Test @Config(qualifiers = "w640dp-h320dp-land-xhdpi") fun highAllLow() = highPage("_low", "all")
    @Test @Config(qualifiers = "w640dp-h320dp-land-xhdpi") fun highAllnameLow() = highPage("_low", "all_name")
    /** The order in which the words of a game's page give way. */
    @Test fun whatGivesWay() {
        fun fit(room: Int, logo: Int) = app.hearth.home.ui.gameFit(room, logo) { about, name -> (if (logo > 0) logo else 40 * name) + 100 + 20 * about }
        // with a logo of 150: 310 is everything
        org.junit.Assert.assertEquals(app.hearth.home.ui.GameFit(3, 1f), fit(310, 150)); org.junit.Assert.assertEquals(app.hearth.home.ui.GameFit(2, 1f), fit(309, 150)); org.junit.Assert.assertEquals(app.hearth.home.ui.GameFit(2, 1f), fit(290, 150))
        org.junit.Assert.assertEquals(2 to 149f / 150, fit(289, 150).let { it.about to it.logo }); org.junit.Assert.assertEquals(2 to 100f / 150, fit(240, 150).let { it.about to it.logo })
        org.junit.Assert.assertEquals(1 to 2f / 3, fit(239, 150).let { it.about to it.logo }); org.junit.Assert.assertEquals(1, fit(220, 150).about); org.junit.Assert.assertEquals(0 to 2f / 3, fit(219, 150).let { it.about to it.logo }); org.junit.Assert.assertEquals(0, fit(200, 150).about)
        org.junit.Assert.assertTrue("only then it gets smaller still", fit(190, 150).let { it.about == 0 && it.logo < 0.61f })
        // a written name has two lines until nothing else is left
        org.junit.Assert.assertEquals(listOf(3, 2, 1, 0), listOf(240, 220, 200, 180).map { fit(it, 0).about }); org.junit.Assert.assertEquals(app.hearth.home.ui.GameFit(0, 1f, 1), fit(179, 0))
    }
    /** A background as wide as SteamGridDB's (about 3.1:1): three quarters of it show. */
    @Test fun realGamePageBanner() = real("real_game_page_banner", artLibrary(show).let { d -> d.copy(meta = d.meta + ("snes-2" to d.meta["snes-2"]!!.copy(hero = picture("banner", 1920, 620, 0xFF6E8FB5)))) }) { vm -> snes(vm); vm.open(Screen.Game("snes-2")) }
    @Test fun glowStaysReadable() {
        fun of(c: Int, dark: Boolean) = app.hearth.home.ui.firelight.fireGlow(android.graphics.Bitmap.createBitmap(300, 100, android.graphics.Bitmap.Config.ARGB_8888).apply { eraseColor(c) }, dark).getPixel(32, 18)
        val white = of(android.graphics.Color.WHITE, true); val black = of(android.graphics.Color.BLACK, false)
        org.junit.Assert.assertTrue("white gets darker: " + Integer.toHexString(white), android.graphics.Color.red(white) in 170..185)
        org.junit.Assert.assertTrue("black gets lighter: " + Integer.toHexString(black), android.graphics.Color.red(black) in 95..110)
        org.junit.Assert.assertEquals("white stays on Light", android.graphics.Color.WHITE, of(android.graphics.Color.WHITE, false))
        val blue = of(0xFF3A5A9A.toInt(), true)
        org.junit.Assert.assertTrue("blue stays blue", android.graphics.Color.blue(blue) > android.graphics.Color.red(blue) + 90)
    }
    @Test fun realGamePageNoText() = real("real_game_page_no_text", artLibrary(show)) { vm -> snes(vm); vm.open(Screen.Game("snes-3")) }
    @Test fun realShowcaseLongName() = real("real_showcase_long_name", artLibrary(show).let { d -> d.copy(meta = d.meta + ("snes-2" to d.meta["snes-2"]!!.copy(titleOverride = "The Legend of the Lantern Keepers and the Long Winter Road to the Northern Sea"))) }, open = snes)
    @Test fun realGamePageNoArt() = real("real_game_page_no_art", library(show)) { vm -> snes(vm); vm.open(Screen.Game("snes-2")) }

    // ---- Apps, Running apps, Search, the editors
    private val someApps = listOf("Calendar", "Camera", "Cauldron", "Chrome", "Clock", "Discord", "Ember", "Files", "Gallery", "Mail", "Maps", "Music", "Settings", "Wildfire").map { AppInfo(it, "sample." + it.lowercase()) }
    @Test fun realApps() = real("real_apps", library()) { vm -> vm.apps = someApps; vm.open(Screen.Apps) }
    @Test fun realAppsLight() = real("real_apps_light", library { it.copy(theme = ThemeMode.LIGHT) }) { vm -> vm.apps = someApps; vm.open(Screen.Apps) }
    @Test fun realAppsList() = real("real_apps_list", library { it.copy(appsGrid = false) }) { vm -> vm.apps = someApps; vm.open(Screen.Apps) }
    private val someRunning = listOf(RunningApp("Cauldron", "sample.cauldron", 1, "2 min ago", "212 MB", null), RunningApp("Wildfire", "sample.wildfire", 2, "1 h ago", "340 MB", null), RunningApp("Discord", "sample.discord", 3, "3 h ago", "180 MB", null))
    @Test fun realSwitcher() = real("real_switcher", library()) { vm -> vm.running = someRunning; vm.runningState = 2; vm.open(Screen.Switcher) }
    @Test fun realSwitcherNone() = real("real_switcher_none", library()) { vm -> vm.running = emptyList(); vm.runningState = 2; vm.open(Screen.Switcher) }
    @Test fun realSwitcherNoRoot() = real("real_switcher_no_root", library()) { vm -> vm.running = emptyList(); vm.runningState = 3; vm.open(Screen.Switcher) }
    /** The last app closes while the focus is on a button that goes with it: the focus is on the back arrow, silently, and B leaves. */
    private fun lastAppCloses(name: String, apps: List<RunningApp>, downs: Int, onBar: Boolean) = real(name, library(), then = { vm, settle ->
        repeat(downs) { press(down); settle(300) }
        val before = app.hearth.home.ui.LastFocus.bounds!!
        org.junit.Assert.assertEquals("the focus is on the right button: $before", onBar, before.top > 620f)
        org.junit.Assert.assertTrue("and not in the header: $before", before.top > 80f)
        val heard = mutableListOf<app.hearth.home.ui.firelight.FireSound>()
        Thread.sleep(600)
        Sounds.heard = { heard += it }
        try { rule.runOnUiThread { vm.running = emptyList() }; settle(600) } finally { Sounds.heard = null }
        val at = app.hearth.home.ui.LastFocus.bounds!!
        org.junit.Assert.assertTrue("on the back arrow: $at", at.top < 80f && at.left < 120f)
        org.junit.Assert.assertTrue("without a sound: $heard", heard.isEmpty())
    }, after = { vm ->
        rule.runOnUiThread { vm.back() }
        org.junit.Assert.assertTrue("B leaves: " + vm.current, vm.current !is Screen.Switcher)
        rule.runOnUiThread { vm.running = emptyList(); vm.runningState = 2; vm.open(Screen.Switcher) }
        rule.waitForIdle()
    }) { vm -> vm.running = apps; vm.runningState = 2; vm.open(Screen.Switcher) }
    @Test fun closeAllGivesTheFocusAway() = lastAppCloses("real_switcher_closed_all", someRunning, 2, true)
    @Test fun lastCloseGivesTheFocusAway() = lastAppCloses("real_switcher_closed_last", someRunning.take(1), 1, false)
    @Test fun realSearch() = real("real_search", artLibrary()) { vm -> vm.open(Screen.Search); vm.query = "er" }
    @Test fun realSearchEmpty() = real("real_search_empty", library()) { vm -> vm.open(Screen.Search) }
    @Test fun realSearchNothing() = real("real_search_nothing", library()) { vm -> vm.open(Screen.Search); vm.query = "zzz" }
    /** Held upright with a controller: a finger gets Android's keyboard, when it opens the search and when it touches the field. A button gets Hearth's keys. */
    private fun typesWithAndroid(yes: Boolean) = org.junit.Assert.assertEquals("a real text field", if (yes) 1 else 0, rule.onAllNodes(androidx.compose.ui.test.hasSetTextAction()).fetchSemanticsNodes().size)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneSearchButton() = real("real_phone_search_button", artLibrary(), after = { typesWithAndroid(false) }) { vm -> vm.byTouch = false; vm.open(Screen.Search); vm.query = "er" }
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneSearchFinger() = real("real_phone_search_finger", artLibrary(), after = { typesWithAndroid(true) }) { vm -> vm.byTouch = true; vm.open(Screen.Search); vm.query = "er" }
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun phoneSearchFieldTouched() = real("real_phone_search_touched", artLibrary(), taps = listOf(0.5f to 0.056f), after = { typesWithAndroid(true) }) { vm -> vm.byTouch = false; vm.open(Screen.Search); vm.query = "er" }
    @Test fun sidewaysSearchKeepsItsKeys() = real("real_search_finger", artLibrary(), after = { typesWithAndroid(false) }) { vm -> vm.byTouch = true; vm.open(Screen.Search); vm.query = "er" }
    @Test fun realReorder() = real("real_reorder", library()) { vm -> vm.reorderMode = true }
    @Test fun realReorderHeld() = real("real_reorder_held", library(), then = { _, settle -> press(enter); settle(300) }) { vm -> vm.reorderMode = true }
    @Test fun realPlatform() = real("real_platform", library()) { vm -> vm.open(Screen.SystemEdit("snes")) }
    @Test fun realCommand() = real("real_command", library()) { vm -> vm.open(Screen.LaunchEdit("snes")) }
    /** Lists without games: only the hints of buttons that do something. */
    private fun noGames(settings: (Settings) -> Settings = { it }) = library(settings).let { d -> d.copy(games = d.games + ("snes" to emptyList()), meta = emptyMap()) }
    @Test fun realGamesPc() = real("real_games_pc", library().let { d -> d.copy(
        systems = d.systems + SystemCfg("pc", "PC", "/roms/pc", listOf("pcgame"), "sample"),
        games = d.games + ("pc" to listOf("Moss and Lantern", "Star Courier").mapIndexed { i, t -> GameEntry("pc-$i", "pc", t, "/roms/pc/$i.pcgame") }),
    ) }) { vm -> vm.open(Screen.Games("pc")) }
    @Test fun realGamesNone() = real("real_games_none", noGames(), open = snes)
    @Test fun realFavoritesNone() = real("real_favorites_none", noGames()) { vm -> vm.open(Screen.Games("__fav")) }
    @Test fun realShowcaseNone() = real("real_showcase_none", noGames(show), open = snes)
    @Test fun realShowcaseNoArt() = real("real_showcase_no_art", library(show), open = snes)
    @Test fun realEmpty() = real("real_empty", library().copy(systems = emptyList(), games = emptyMap(), meta = emptyMap()))

    // ---- the quick menu
    private fun menu(name: String, tab: String, settings: (Settings) -> Settings = { it }, more: (AppViewModel) -> Unit = {}) = real(name, artLibrary(settings)) { vm -> snes(vm); more(vm); vm.qamTab = tab; vm.qam = true }
    @Test fun realQamQuick() = menu("real_qam", "quick")
    @Test fun realQamLight() = menu("real_qam_light", "quick", { it.copy(theme = ThemeMode.LIGHT) })
    /** L1 and R1 switch the tabs, and the focus goes to the first row of the new one. */
    @Test fun quickMenuShoulders() = real("real_qam_r1", artLibrary(), open = { vm -> snes(vm); vm.qamTab = "quick"; vm.qam = true }, then = { vm, settle ->
        fun pad(p: Pad) { rule.runOnUiThread { InputBus.events.tryEmit(p) }; settle(500) }
        settle(700); pad(Pad.R1)
        org.junit.Assert.assertEquals("activity", vm.qamTab); org.junit.Assert.assertTrue("the first row", "Copy launch log" in texts(focusedNode()))
        pad(Pad.R1); org.junit.Assert.assertEquals("quick", vm.qamTab); org.junit.Assert.assertTrue("Brightness" in texts(focusedNode()))
        pad(Pad.L1); org.junit.Assert.assertEquals("activity", vm.qamTab)
    })
    @Test fun realQamActivity() = menu("real_qam_activity", "activity")
    @Test fun realQamActivityList() = menu("real_qam_activity_list", "activity", more = { vm ->
        vm.finished = listOf("Finding artwork" to "Finished at 16:40", "Looking for new games: SNES" to "Finished at 16:31")
        vm.store.update { d -> d.copy(log = listOf(LogEntry(1, "EarthBound", "Cauldron", true, "", "", "Standard"), LogEntry(2, "Super Metroid", "RetroArch", false, "", "", "Standard"))) }
    })
    /** A download on its card: with the focus all of it is dark on cream. */
    @Test fun realQamActivityDownload() = menu("real_qam_activity_download", "activity", more = { vm -> vm.busy = "Downloading Cauldron"; vm.download = AppViewModel.Download("Cauldron", "Downloading", 0.52f) })
    @Test fun activityRemoves() {
        var v: AppViewModel? = null
        real("real_qam_activity_removed", artLibrary()) { vm ->
            v = vm; snes(vm)
            vm.finished = listOf("Finding artwork" to "Finished at 16:40")
            vm.store.update { d -> d.copy(log = listOf(LogEntry(1, "EarthBound", "Cauldron", true, "", "", "Standard"), LogEntry(2, "Super Metroid", "RetroArch", false, "", "", "Standard"))) }
            vm.dismissLaunch(vm.launchKey(vm.data.value.log[0])); vm.qamTab = "activity"; vm.qam = true
        }
        org.junit.Assert.assertEquals(listOf("Super Metroid"), v!!.data.value.log.map { it.game })
        v!!.clearActivity()
        org.junit.Assert.assertTrue(v!!.data.value.log.isEmpty() && v!!.finished.isEmpty())
    }
    @Test fun realPowerOff() = real("real_power_off", library()) { vm -> vm.dialog = Dlg.Confirm("Power off the device?", "Apps you have open will close.", true, red = true, yes = "Power off") {} }
    @Test fun realQamNotifications() {
        val c = org.robolectric.RuntimeEnvironment.getApplication()
        android.provider.Settings.Secure.putString(c.contentResolver, "enabled_notification_listeners", c.packageName + "/x")
        val now = System.currentTimeMillis()
        Notifs.connected = true
        Notifs.items = listOf(
            NItem("1", "sample.discord", "Discord", "Max", "Up for co-op tonight?", now - 5 * 60_000 - 5_000, false, null, true),
            NItem("2", "sample.wildfire", "Wildfire", "Download finished", "Cauldron-0.4.0.apk", now - 12 * 60_000 - 5_000, false, null, true),
        )
        Notifs.media = MediaInfo("sample.music", "Music", "Lo-fi beats to rest to", "Chill Hop", null, false, 65_000, 180_000, 0, 1f)
        try { menu("real_qam_notifications", "notifications") } finally { Notifs.items = emptyList(); Notifs.media = null; Notifs.connected = false }
    }

    // ---- dialogs and menus
    @OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
    private fun press(k: androidx.compose.ui.input.key.Key) = rule.onRoot().performKeyInput { pressKey(k) }
    private val down = androidx.compose.ui.input.key.Key.DirectionDown
    private val enter = androidx.compose.ui.input.key.Key.Enter
    /** What A sends. */
    private val center = androidx.compose.ui.input.key.Key.DirectionCenter

    /** Closing a dialog: the focus goes straight back to the button, never by way of the first tile. */
    @Test fun dialogGivesFocusBack() = real("real_focus_after_dialog", library(), then = { vm, settle ->
        press(down); settle(300)
        val button = app.hearth.home.ui.LastFocus.current!!
        press(enter); settle(900)
        org.junit.Assert.assertTrue("Add platform opens its dialog: " + vm.dialog, vm.dialog is Dlg.AddSystem)
        rule.runOnUiThread { runCatching { button.requestFocus() } }; settle(32)
        org.junit.Assert.assertNotSame("an open dialog keeps the focus", button, app.hearth.home.ui.LastFocus.current)
        rule.runOnUiThread { vm.dialog = null }
        for (i in 0..30) {
            org.junit.Assert.assertSame("the focus is on the button at step $i", button, app.hearth.home.ui.LastFocus.current)
            settle(16)
        }
    })

    /** Back from reordering, the focus is on Reorder again, never on the first tile in between. */
    @Test fun reorderGivesFocusBack() = real("real_focus_after_reorder", library(), then = { vm, settle ->
        press(down); settle(300); press(right); settle(300)
        val at = app.hearth.home.ui.LastFocus.bounds
        press(enter); settle(600)
        org.junit.Assert.assertTrue("Reorder opens", vm.reorderMode)
        val row = app.hearth.home.ui.LastFocus.current
        rule.runOnUiThread { vm.reorderMode = false }
        val seen = mutableListOf<androidx.compose.ui.geometry.Rect?>()
        for (i in 0..30) { settle(16); if (app.hearth.home.ui.LastFocus.current !== row) seen += app.hearth.home.ui.LastFocus.bounds }
        org.junit.Assert.assertEquals("only the button had the focus", setOf(at), seen.toSet())
    })

    /** From card to card of a tour the focus stays on the card's button; what the card marks never gets it. */
    private fun tourKeeps(name: String, data: AppData, start: (AppViewModel) -> Unit, go: (AppViewModel, Int) -> Unit, steps: List<Int>) = real(name, data, then = { vm, _ ->
        rule.runOnUiThread { start(vm) }; step(1000)
        val button = app.hearth.home.ui.LastFocus.current
        for (s in steps) {
            rule.runOnUiThread { go(vm, s) }
            repeat(40) { step(16); org.junit.Assert.assertSame("card $s: the focus stays on the button", button, app.hearth.home.ui.LastFocus.current) }
        }
        rule.mainClock.autoAdvance = true
    })
    @Test fun tourKeepsTheFocus() = tourKeeps("real_tour_steps", artLibrary(), { it.startTour() }, { vm, s -> vm.tourGo(s) }, listOf(1, 2, 3, 4, 3, 2, 1))
    @Test fun qamTourKeepsTheFocus() = tourKeeps("real_tour_qam_steps", artLibrary(quick), { it.startQamTour() }, { vm, s -> vm.qamTourGo(s) }, listOf(1, 2, 3, 4, 3, 1, 0))

    /** From page to page in Settings the focus goes straight to the new page, never by way of the back arrow. */
    @Test fun settingsPagesKeepTheFocus() = real("real_settings_pages", library(), then = { vm, _ ->
        rule.runOnUiThread { vm.openSettingsPage(SettingsPages.LIBRARY) }; step(900)
        fun swap(what: String, act: () -> Unit) {
            val before = app.hearth.home.ui.LastFocus.current
            rule.runOnUiThread { act() }
            val seen = mutableListOf<Pair<Int, Any?>>()
            val where = mutableListOf<String>()
            repeat(40) { i -> step(16); val f = app.hearth.home.ui.LastFocus.current; if (seen.lastOrNull()?.second !== f) { seen += i to f; where += "$i " + app.hearth.home.ui.LastFocus.bounds } }
            val steps = seen.filter { it.second !== before }
            org.junit.Assert.assertTrue("$what: straight to one new item: $where", steps.size <= 1)
            org.junit.Assert.assertTrue("$what: not in the header: $where", app.hearth.home.ui.LastFocus.bounds!!.top > 80f)
            org.junit.Assert.assertFalse("$what: the focus is on the page", vm.focusParked)
        }
        for (i in 1..8) swap("R1 $i") { InputBus.events.tryEmit(Pad.R1) }
        for (i in 1..3) swap("L1 $i") { InputBus.events.tryEmit(Pad.L1) }
        swap("B to the cards") { vm.back() }
        org.junit.Assert.assertFalse(vm.settingsDetail)
        press(enter)
        swap("A opens a card") { }
        org.junit.Assert.assertTrue(vm.settingsDetail)
        rule.mainClock.autoAdvance = true
    })

    /** One press, one sound: what it does decides which, and the focus that jumps along is silent. */
    @Test fun onePressOneSound() = real("real_sounds", artLibrary(), then = { vm, settle ->
        val heard = mutableListOf<app.hearth.home.ui.firelight.FireSound>()
        fun sounds(what: String, vararg want: app.hearth.home.ui.firelight.FireSound, act: () -> Unit) {
            Thread.sleep(600); settle(100); heard.clear()
            act(); settle(100); Thread.sleep(60); settle(500)
            org.junit.Assert.assertEquals(what, want.toList(), heard.toList())
        }
        fun ui(act: () -> Unit) = rule.runOnUiThread { act() }
        val f = app.hearth.home.ui.firelight.FireSound.entries.associateBy { it.name }
        Sounds.heard = { heard += it }
        try {
            sounds("a move", f["Move"]!!) { press(down) }
            sounds("the Start menu", f["Select"]!!) { InputBus.events.tryEmit(Pad.START) }
            sounds("B closes it", f["Back"]!!) { ui { vm.back() } }
            ui { vm.openSettingsPage(SettingsPages.LIBRARY) }
            sounds("R1 in Settings", f["Tab"]!!) { InputBus.events.tryEmit(Pad.R1) }
            sounds("B to the cards", f["Back"]!!) { ui { vm.back() } }
            ui { vm.openSettingsPage(SettingsPages.ARTWORK) }; settle(900)
            toReadOnly(settle)
            sounds("a line that is only read") { press(enter) }
            ui { vm.openSettingsPage(SettingsPages.LOOK) }
            sounds("a slider's window", f["Select"]!!) { ui { vm.dialog = Dlg.Slider("Test", 0, 1, 0, "") { } } }
            sounds("a finger on the bar: one sound, when it lets go", f["Select"]!!) { rule.onNode(androidx.compose.ui.test.hasTestTag("slider")).performTouchInput { down(Offset(width * 0.1f, height / 2f)); moveTo(Offset(width * 0.9f, height / 2f)); moveTo(Offset(width * 0.05f, height / 2f)); up() } }
            rule.runOnUiThread { vm.dialog = null }; settle(500); rule.runOnUiThread { vm.dialog = Dlg.Slider("Test", 0, 1, 0, "") { } }; settle(500)
            sounds("a step", f["Move"]!!) { press(right) }
            sounds("its end", f["Edge"]!!) { press(right) }
            sounds("away again", f["Back"]!!) { ui { vm.back() } }
            sounds("something failed", f["Notify"]!!) { ui { vm.fail("No") } }
            sounds("the quick menu", f["Select"]!!) { ui { vm.qam = true } }
            sounds("and away", f["Back"]!!) { ui { vm.qam = false } }
            val game = vm.data.value.games.values.flatten().first { vm.data.value.meta[it.id]?.favorite != true }
            sounds("a favourite", f["Favorite"]!!) { ui { vm.toggleFavorite(game) } }
            sounds("no longer", f["Back"]!!) { ui { vm.toggleFavorite(game) } }
            // the kit has one sound for several things, but which of them wins stays as it was
            sounds("a favourite from its menu", f["Favorite"]!!) { ui { Sounds.tap(f["Select"]) { vm.toggleFavorite(game); vm.dialog = Dlg.Info("T", "t"); vm.dialog = null } } }
            sounds("a menu entry that opens the next window", f["Select"]!!) { ui { Sounds.tap(f["Select"]) { Sounds.opened(); Sounds.closed() } } }
            ui { vm.qam = true }; settle(900)
            sounds("the quick menu's own button closes it", f["Back"]!!) { ui { Sounds.tap(f["Select"]) { Sounds.down(); vm.qam = false } } }
            // A goes up, also when it closes something; down is for what cancels or removes
            sounds("Save closes its window", f["Select"]!!) { ui { Sounds.tap(f["Select"]) { Sounds.closed() } } }
            sounds("a menu entry that opens a page", f["Select"]!!) { ui { Sounds.tap(f["Select"]) { Sounds.closed(); Sounds.play(f["Select"]!!) } } }
            sounds("Cancel with A", f["Back"]!!) { ui { Sounds.tap(f["Select"]) { Sounds.play(f["Back"]!!); Sounds.closed() } } }
            ui { vm.dialog = Dlg.Confirm("T", "t", danger = true, yes = "Remove") { } }; settle(400)
            sounds("the Cancel button itself", f["Back"]!!) { press(enter) }
            sounds("a switch in a window that closes", f["Select"]!!) { ui { Sounds.tap(f["Select"]) { Sounds.switched(); Sounds.closed() } } }
            ui { vm.toast = null; vm.goHome() }; settle(900)
        } finally { Sounds.heard = null }
    })

    /** The controller has the buttons itself: it never stops on their hints. */
    @Test fun hintsAreForFingers() = real("real_hints", artLibrary(), then = { _, settle ->
        repeat(2) { press(down); settle(200) }
        val seen = mutableSetOf<androidx.compose.ui.geometry.Rect?>()
        repeat(8) { press(right); settle(200); seen += app.hearth.home.ui.LastFocus.bounds }
        org.junit.Assert.assertTrue("nothing at the bottom right can have the focus: $seen", seen.isNotEmpty() && seen.all { it != null && (it.top < 620f || it.left < 500f) })
    })

    /** A finger can tap the word beside a key too. */
    @Test fun hintWordOpensMenu() = real("real_hint_word", artLibrary(), open = snes, taps = listOf(0.945f to 0.942f), after = { vm ->
        org.junit.Assert.assertTrue("Menu opens: " + vm.dialog, (vm.dialog as? Dlg.Pick)?.menu == true)
    })

    // ---- the button of the quick menu
    private val quick: (Settings) -> Settings = { it.copy(qam = true) }
    @Test fun realQuickButton() = real("real_quick_button", artLibrary(quick), open = snes)
    @Test fun realQuickButtonLight() = real("real_quick_button_light", artLibrary { quick(it).copy(theme = ThemeMode.LIGHT) }, open = snes)
    @Test fun realQuickButtonHome() = real("real_quick_button_home", artLibrary(quick))
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneQuickButton() = real("real_phone_quick_button", artLibrary { quick(it).copy(controllerMode = 2) }, open = snes)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneQuickButtonHome() = real("real_phone_quick_button_home", artLibrary { quick(it).copy(controllerMode = 2) })
    @Test fun realQuickButtonTour() = real("real_quick_button_tour", artLibrary(quick)) { vm -> snes(vm); vm.startQamTour() }
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneQuickButtonTour() = real("real_phone_quick_button_tour", artLibrary { quick(it).copy(controllerMode = 2) }) { vm -> snes(vm); vm.startQamTour() }

    // ---- the menu moves
    /** Lets [ms] pass in small steps, so a movement can be looked at half way. */
    private fun step(ms: Long) { rule.mainClock.autoAdvance = false; repeat((ms / 16).toInt().coerceAtLeast(1)) { org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(16)); rule.mainClock.advanceTimeBy(16) } }

    /** The focus goes into the menu only when it is fully open, and back to its item only when it is fully closed. */
    @Test fun quickMenuFocusWaits() = real("real_qam_focus", artLibrary { quick(it).copy(animations = true) }, open = snes, then = { vm, _ ->
        val focus = { app.hearth.home.ui.LastFocus.current }
        val item = focus()
        rule.runOnUiThread { vm.qam = true }; step(110)
        org.junit.Assert.assertTrue("on its way in: ${vm.qamSlide.away}", vm.qamMoving && vm.qamSlide.away in 0.02f..0.98f)
        org.junit.Assert.assertSame("the focus waits", item, focus())
        step(500)
        org.junit.Assert.assertTrue("open", vm.qamFull)
        org.junit.Assert.assertNotSame("the focus is in the menu", item, focus())
        val inside = focus()
        rule.runOnUiThread { vm.qam = false }; step(110)
        org.junit.Assert.assertTrue("on its way out: ${vm.qamSlide.away}", vm.qamMoving && vm.qamSlide.away in 0.02f..0.98f)
        org.junit.Assert.assertSame("the focus is still in the menu", inside, focus())
        step(500)
        org.junit.Assert.assertFalse("closed", vm.qamUp)
        org.junit.Assert.assertSame("the focus is back", item, focus())
        rule.mainClock.autoAdvance = true
    })

    private fun pull(name: String, upright: Boolean) = real(name, artLibrary { quick(it).copy(controllerMode = if (upright) 2 else 1) }, then = { vm, settle ->
        snes(vm); settle(600)
        rule.runOnUiThread { vm.qam = true }; settle(600)
        val reach = vm.qamSlide.reach
        val node = rule.onRoot()
        fun drag(share: Float, ms: Long, up: Boolean = true) = node.performTouchInput {
            val a = if (upright) Offset(width / 2f, height - reach - 6f) else Offset(width - reach - 6f, height / 2f)
            down(a)
            val by = reach * share
            for (i in 1..20) { advanceEventTime(ms / 20); moveTo(if (upright) a.copy(y = a.y + by * i / 20) else a.copy(x = a.x + by * i / 20), delayMillis = 0) }
            if (up) { advanceEventTime(ms / 20); up() }
        }
        drag(0.22f, 900); settle(600)
        org.junit.Assert.assertTrue("a little way: it slides back open", vm.qamFull)
        drag(0.6f, 900); settle(600)
        org.junit.Assert.assertFalse("past a third: closed", vm.qamUp)
        rule.runOnUiThread { vm.qam = true }; settle(600)
        drag(0.2f, 80); settle(600)
        org.junit.Assert.assertFalse("a quick flick: closed", vm.qamUp)
        rule.runOnUiThread { vm.qam = true }; settle(600)
        // held half way, for the picture
        drag(0.4f, 900, up = false)
        org.junit.Assert.assertTrue("held: ${vm.qamSlide.away}", vm.qamSlide.held && vm.qamSlide.away in 0.3f..0.45f)
    })
    @Test fun quickMenuPull() = pull("real_qam_pull", false)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun phoneQuickMenuPull() = pull("real_phone_qam_pull", true)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneQam() = real("real_phone_qam", artLibrary { quick(it).copy(controllerMode = 2) }) { vm -> snes(vm); vm.qam = true }
    @Test fun realQuickButtonSettings() = real("real_quick_button_settings", artLibrary(quick)) { vm -> vm.openSettingsPage(SettingsPages.LOOK) }
    @Test fun realQuickButtonGame() = real("real_quick_button_game", artLibrary { quick(it).copy(gameStyle = 1) }) { vm -> snes(vm); vm.open(Screen.Game("snes-2")) }
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneQuickButtonGame() = real("real_phone_quick_button_game", artLibrary { quick(it).copy(controllerMode = 2, gameStyle = 1) }.withLogo()) { vm -> snes(vm); vm.open(Screen.Game("snes-2")) }
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneQuickButtonPlatform() = real("real_phone_quick_button_platform", artLibrary { quick(it).copy(controllerMode = 2) }) { vm -> snes(vm); vm.open(Screen.SystemEdit("snes")) }

    // ---- more platforms than the bar holds
    private fun many(settings: (Settings) -> Settings = { it }): AppData = artLibrary(settings).let { d ->
        d.copy(systems = d.systems + listOf("nes" to "NES", "gb" to "Game Boy", "dc" to "Dreamcast").map { (id, name) -> SystemCfg(id, name, "/roms/$id", listOf("zip"), "sample") })
    }
    @Test fun realTabsStart() = real("real_tabs_start", many(quick), open = snes)
    @Test fun realTabsMiddle() = real("real_tabs_middle", many(quick), open = snes, then = { vm, settle ->
        repeat(3) { InputBus.events.tryEmit(Pad.R1); settle(500) }
        org.junit.Assert.assertEquals(Screen.Games("psp"), vm.current)
    })
    @Test fun realTabsEnd() = real("real_tabs_end", many(quick)) { vm -> vm.open(Screen.Games("dc")) }
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneTabs() = real("real_phone_tabs", many { quick(it).copy(controllerMode = 2) }) { vm -> vm.open(Screen.Games("n64")) }
    @Test fun realTabsFocus() = real("real_tabs_focus", many(quick), open = snes, then = { _, settle ->
        fun at() = app.hearth.home.ui.LastFocus.bounds!!
        for (n in 1..8) { if (at().top < 80f) break; press(androidx.compose.ui.input.key.Key.DirectionUp); settle(300) }
        for (n in 1..4) { if (at().left < 780f) break; press(androidx.compose.ui.input.key.Key.DirectionLeft); settle(300) }
        org.junit.Assert.assertTrue("in the bar: ${at()}", at().top < 80f && at().left in 190f..780f)
        // to the right along the bar: every next platform comes into view, clear of the fade, before the focus leaves the bar
        val way = mutableListOf(app.hearth.home.ui.LastFocus.bounds!!)
        repeat(5) { press(right); settle(300); way += app.hearth.home.ui.LastFocus.bounds!! }
        org.junit.Assert.assertTrue("still in the bar: $way", way.all { it.right < 780f })
    })

    /** Removing the platform that is open: the first one opens, and L1 and R1 go on from there. */
    @Test fun removedPlatform() = real("real_removed_platform", many()) { vm ->
        vm.open(Screen.Games("snes")); vm.open(Screen.SystemEdit("snes"))
        vm.removeSystem("snes")
        org.junit.Assert.assertEquals(listOf(Screen.Platforms, Screen.Games("gba")), vm.stack)
        vm.stepPlatform("gba", true)
        org.junit.Assert.assertEquals(Screen.Games("psx"), vm.current)
        vm.switchPlatform("not there"); vm.stepPlatform("not there", true)
        org.junit.Assert.assertEquals(Screen.Games("gba"), vm.current)
    }

    // ---- the one Hearth folder
    private fun folders(name: String, marked: Boolean, phone: Boolean = false) {
        val base = java.io.File(org.robolectric.RuntimeEnvironment.getApplication().cacheDir, "folders").apply { deleteRecursively() }
        val a = java.io.File(base, "a"); val b = java.io.File(base, "b")
        for (i in 1..4) java.io.File(a, "Hearth/Roms/snes/g$i.sfc").apply { parentFile!!.mkdirs(); writeBytes(ByteArray(600_000)) }
        for (s in listOf("gba" to "gba", "snes" to "sfc", "nes" to "nes", "gb" to "gb")) for (i in 1..3) java.io.File(b, "Hearth/Roms/${s.first}/h$i.${s.second}").apply { parentFile!!.mkdirs(); writeBytes(ByteArray(500_000)) }
        val old = Suite.storages
        Suite.storages = { listOf(Suite.Storage("primary", "Internal storage", a), Suite.Storage("1234-5678", "SD card", b)) }
        try {
            real(name, library { it.copy(controllerMode = if (phone) 2 else 1) }, then = { vm, settle ->
                rule.runOnUiThread { vm.dialog = Dlg.TwoFolders }; settle(700)
                repeat(20) { Thread.sleep(30); settle(30) }
                if (marked) { press(right); settle(300); press(enter); settle(500) }
            })
        } finally { Suite.storages = old }
    }
    @Test fun realTwoFolders() = folders("real_two_folders", false)
    @Test fun realTwoFoldersChosen() = folders("real_two_folders_chosen", true)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneTwoFolders() = folders("real_phone_two_folders", true, true)

    // ---- the window of pictures
    private fun pictures(name: String, data: AppData = artLibrary { it.copy(controllerMode = 2) }, then: (AppViewModel, (Long) -> Unit) -> Unit = { _, _ -> }) = real(name, data, then = { vm, settle ->
        // no network here: the list of the source is a set of drawn pictures
        vm.testCandidates = { kind -> hues.take(7).mapIndexed { i, c -> CoverCandidate("file://$kind$i", if (kind == "cover") picture("k$i", 200, 300, hues[(i + 3) % 9]) else picture("w$i", 640, 360, hues[(i + 3) % 9]), "Test") } }
        rule.runOnUiThread { vm.dialog = Dlg.Cover(vm.gameById("snes-2")!!) }; settle(900)
        // the window opens on "In use"; A on the cover opens the covers
        if (!name.contains("in_use")) { press(down); settle(300); press(enter); settle(900) }
        then(vm, settle)
    })
    /** A picture from before: it stands first, with the check mark. */
    @Test fun realPictures() = pictures("real_pictures")
    @Test fun realPicturesLight() = pictures("real_pictures_light", artLibrary { it.copy(controllerMode = 2, theme = ThemeMode.LIGHT) })
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhonePictures() = pictures("real_phone_pictures")
    private fun pad(p: Pad, settle: (Long) -> Unit) { rule.runOnUiThread { InputBus.events.tryEmit(p) }; settle(500) }
    private fun onPicture(why: String) = app.hearth.home.ui.LastFocus.bounds!!.let { org.junit.Assert.assertTrue("$why: $it", it.height > 100) }
    /** L1 and R1 go round and round from anywhere in the window, and the focus is on the first picture of the new tab. */
    @Test fun artworkShoulders() = pictures("real_pictures_in_use_r1", artLibrary()) { _, settle ->
        repeat(3) { press(down) }; settle(300)
        val seen = List(5) { pad(Pad.R1, settle); onPicture("after R1"); app.hearth.home.ui.LastFocus.bounds!! }
        pad(Pad.L1, settle); org.junit.Assert.assertEquals("L1 goes back over the end", seen[3], app.hearth.home.ui.LastFocus.bounds)
        pad(Pad.R1, settle); pad(Pad.R1, settle)
        org.junit.Assert.assertEquals(seen[0], app.hearth.home.ui.LastFocus.bounds)
    }
    /** In the middle of the list both ends are soft, and the picture with the focus is clear of them. */
    @Test fun artworkListScrolled() = pictures("real_pictures_in_use_scrolled", artLibrary()) { vm, settle ->
        val list = vm.testCandidates!!
        vm.testCandidates = { k -> (0..2).flatMap { n -> list(k).map { it.copy(url = it.url + "-" + n) } } }
        pad(Pad.R1, settle); repeat(1) { press(down); settle(400) }
        onPicture("the second row")
    }
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun artworkShouldersPhone() = pictures("real_phone_pictures_in_use_r1", artLibrary()) { _, settle -> repeat(3) { pad(Pad.R1, settle) } }
    /** While the list loads the focus stays on the tab; it goes to the first picture then, unless the player has moved it. */
    @Test fun artworkWaitsForTheList() = pictures("real_pictures_in_use_loading", artLibrary()) { vm, settle ->
        val list = vm.testCandidates!!
        val gates = List(2) { kotlinx.coroutines.CompletableDeferred<Unit>() }
        vm.testCandidates = { k -> if (k == "wide") gates[0].await() else if (k == "logo") gates[1].await(); list(k) }
        pad(Pad.R1, settle); pad(Pad.R1, settle)
        org.junit.Assert.assertTrue("on the tab", app.hearth.home.ui.LastFocus.bounds!!.height < 100)
        gates[0].complete(Unit); settle(600); onPicture("the list is in")
        pad(Pad.L1, settle); pad(Pad.L1, settle); pad(Pad.L1, settle)
        press(down); settle(300); val moved = app.hearth.home.ui.LastFocus.bounds
        gates[1].complete(Unit); settle(600)
        // the window has grown, so the same entry of the sources stands higher up
        app.hearth.home.ui.LastFocus.bounds!!.let { org.junit.Assert.assertTrue("moved by the player: it stays: $moved $it", it.left == moved!!.left && it.size == moved.size) }
    }
    @Test fun realPicturesInUse() = pictures("real_pictures_in_use")
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhonePicturesInUse() = pictures("real_phone_pictures_in_use")
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun realPicturesInUse43() = pictures("real_pictures_in_use_43")
    @Test fun realAgain() = real("real_again", artLibrary()) { vm -> vm.askAgain("EarthBound") {} }
    @Test fun realAgainMine() = real("real_again_mine", artLibrary()) { vm -> vm.askAgain("EarthBound", mine = true) {} }
    /** Choosing keeps the window open, moves the check mark, and the old file is there until the window closes. */
    @Test fun choosingKeepsWindowOpen() = pictures("real_pictures_chosen") { vm, settle ->
        val g = vm.gameById("snes-2")!!
        val before = vm.data.value.meta["snes-2"]!!.cover!!
        val fresh = picture("fresh", 200, 300, hues[5])
        rule.runOnUiThread { vm.useArt(g, "cover", fresh, "file://cover2") }; settle(500)
        org.junit.Assert.assertTrue("still open", vm.dialog is Dlg.Cover)
        val m = vm.data.value.meta["snes-2"]!!
        org.junit.Assert.assertEquals(fresh, m.cover)
        org.junit.Assert.assertEquals(vm.artCode("file://cover2"), m.artFrom[java.io.File(fresh).name])
        org.junit.Assert.assertTrue("the old one can be taken back", java.io.File(before).exists())
        rule.runOnUiThread { vm.clearCover(g) }; settle(300)
        org.junit.Assert.assertTrue("still open after Remove", vm.dialog is Dlg.Cover)
        rule.runOnUiThread { vm.useArt(g, "cover", fresh) }; settle(300)
        rule.runOnUiThread { vm.dialog = null }; settle(500)
        // it goes once everything is saved
        for (i in 1..40) { if (!java.io.File(before).exists()) break; settle(200); Thread.sleep(50) }
        org.junit.Assert.assertFalse("the old one is gone with the window", java.io.File(before).exists())
        org.junit.Assert.assertTrue(java.io.File(fresh).exists())
        rule.runOnUiThread { vm.dialog = Dlg.Cover(g) }; settle(900)
    }

    @Test fun realMenu() = real("real_menu", library()) { vm -> app.hearth.home.InputBus.events.tryEmit(Pad.START) }
    @Test fun realGameMenu() = real("real_game_menu", artLibrary { it.copy(gameGrid = true) }) { vm -> snes(vm); android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ vm.dialog = Dlg.GameMenu(vm.gameById("snes-2")!!) }, 700) }
    @Test fun realPick() = real("real_pick", library()) { vm -> vm.dialog = Dlg.Pick("Sort by", app.hearth.home.ui.sortNames, 1) {} }
    @Test fun realConfirm() = real("real_confirm", library()) { vm -> vm.dialog = Dlg.Confirm("Remove SNES?", "Hearth forgets this platform, its covers and favorites. Your files are not touched.", yes = "Remove") {} }
    @Test fun realConfirmMain() = real("real_confirm_main", library()) { vm -> vm.dialog = Dlg.Confirm("Turn root access off?", "Hearth no longer lists running apps or closes them. You can allow root again here at any time.", danger = false, yes = "Turn off") {} }
    @Test fun realSetupPlatform() = real("real_setup_platform", library()) { vm -> vm.dialog = Dlg.SetupSystem("snes") }
    @Test fun realLaunchHelp() = real("real_launch_help", library()) { vm -> vm.dialog = Dlg.LaunchHelp(vm.gameById("snes-2")!!, NoStart.APP_ONLY.words, "Standard") }
    /** The longest of the words, whole in every shape. */
    private fun launchHelp(name: String, pad: Int) = real(name, library { it.copy(controllerMode = pad) }, then = { _, _ ->
        val w = NoStart.entries.maxBy { it.words.length }.words; val n = rule.onAllNodes(has(w), useUnmergedTree = true).fetchSemanticsNodes().single()
        val out = mutableListOf<androidx.compose.ui.text.TextLayoutResult>(); n.config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult].action!!(out)
        org.junit.Assert.assertTrue((0 until out[0].lineCount).none { out[0].isLineEllipsized(it) })
    }) { vm -> vm.dialog = Dlg.LaunchHelp(vm.gameById("snes-2")!!, NoStart.entries.maxBy { it.words.length }.words, "Home screen shortcut") }
    @Test fun launchHelpWide() = launchHelp("real_launch_help_long", 1)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun launchHelp43() = launchHelp("real_launch_help_43", 1)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun launchHelpSquare() = launchHelp("real_launch_help_square", 1)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun launchHelpPhone() = launchHelp("real_launch_help_phone", 2)
    @Test @Config(qualifiers = "w1280dp-h576dp-land-mdpi") fun launchHelpSide() = launchHelp("real_launch_help_side", 1)
    /** The game's file is not there: only Close, no other method. */
    @Test fun realFileGone() = real("real_file_gone", library()) { vm -> vm.dialog = Dlg.Info(NOT_STARTED, LaunchEngine.FILE_GONE, bad = true) }
    @Test fun realUpdateAnyway() = real("real_update_anyway", library()) { vm ->
        vm.openSettingsPage(SettingsPages.SYSTEM)
        vm.dialog = Dlg.Confirm("Update without a backup?", "Hearth makes a backup before every update, but the Hearth folder was not found. If it is on an SD card, check that the card is in.", danger = false, careful = true, yes = "Update anyway", no = "Not now") {}
    }

    // ---- About and the licences
    /** Down to the end of System: its last three rows are the kit's. */
    @Test fun realSetAbout() = real("real_set_about", library(), then = { _, settle -> repeat(25) { press(down); settle(60) }; settle(500) }) { vm -> vm.openSettingsPage(SettingsPages.SYSTEM) }
    @Test fun realAbout() = real("real_about", library()) { vm -> vm.installed = "0.3.0"; vm.openSettingsPage(SettingsPages.SYSTEM); vm.dialog = Dlg.About }
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneAbout() = real("real_phone_about", library { it.copy(controllerMode = 2) }) { vm -> vm.installed = "0.3.0"; vm.openSettingsPage(SettingsPages.SYSTEM); vm.dialog = Dlg.About }
    private fun button(p: Pad) { rule.runOnUiThread { app.hearth.home.InputBus.events.tryEmit(p) } }
    /** How far the licence's text is scrolled: it is the last thing drawn that scrolls, after the page behind and the list. */
    private fun scrolled() = rule.onAllNodes(androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsProperties.VerticalScrollAxisRange)).fetchSemanticsNodes()
        .map { it.config[androidx.compose.ui.semantics.SemanticsProperties.VerticalScrollAxisRange] }.last().value()
    /** Beside the list the text follows the focus, L1 and R1 scroll it, A does nothing and B goes back to the row in System. */
    @Test fun realLicences() = real("real_licences", library(), then = { vm, settle ->
        repeat(25) { press(down); settle(60) }; settle(300)
        press(enter); settle(900)
        val page = vm.dialog as Dlg.Licences
        press(down); settle(400)
        org.junit.Assert.assertTrue("Fraunces is there", rule.onAllNodes(androidx.compose.ui.test.hasText("Copyright 2020 The Fraunces Project Authors")).fetchSemanticsNodes().isNotEmpty())
        press(enter); settle(300); org.junit.Assert.assertTrue(vm.dialog === page && page.open == null)
        press(androidx.compose.ui.input.key.Key.DirectionUp); settle(300)
        button(Pad.R1); settle(600); org.junit.Assert.assertTrue("R1 scrolls", scrolled() > 100f)
        button(Pad.L1); settle(600); org.junit.Assert.assertEquals("L1 goes back", 0f, scrolled(), 1f)
        button(Pad.R1); settle(500); press(down); settle(400); org.junit.Assert.assertEquals("a new text starts at its top", 0f, scrolled(), 1f)
        val row = app.hearth.home.ui.LastFocus.current
        rule.runOnUiThread { vm.back() }; settle(600)
        org.junit.Assert.assertNull(vm.dialog); org.junit.Assert.assertTrue("still in System", vm.settingsDetail && vm.settingsPage == SettingsPages.SYSTEM); org.junit.Assert.assertNotSame(row, app.hearth.home.ui.LastFocus.current)
        press(enter); settle(900); org.junit.Assert.assertTrue("the focus was on its row", vm.dialog is Dlg.Licences)
        press(down); settle(400)
    }) { vm -> vm.openSettingsPage(SettingsPages.SYSTEM) }
    /** On a narrow screen the list first; A opens a text, the D-pad scrolls it, B goes back to its row and then to System. */
    private fun narrowLicences(name: String, touch: Boolean, text: Boolean, change: (Settings) -> Settings) = real(name, library(change), then = { vm, settle ->
        val page = vm.dialog as Dlg.Licences
        if (touch) {
            rule.onAllNodes(androidx.compose.ui.test.hasText("SIL Open Font License 1.1"), useUnmergedTree = true)[0].performTouchInput { click() }; settle(700); org.junit.Assert.assertEquals(1, page.open)
            rule.onAllNodes(androidx.compose.ui.test.hasContentDescription("Back")).fetchSemanticsNodes().first().boundsInRoot.center.let { c -> rule.onRoot().performTouchInput { click(c) } }; settle(700)
            org.junit.Assert.assertNull("back to the list", page.open); org.junit.Assert.assertSame("and only that far", page, vm.dialog)
        } else { press(down); settle(200) }
        rule.runOnUiThread { page.open = 1 }; settle(900)
        press(down); settle(500); org.junit.Assert.assertTrue("the D-pad scrolls", scrolled() > 20f)
        press(androidx.compose.ui.input.key.Key.DirectionUp); settle(500); org.junit.Assert.assertEquals(0f, scrolled(), 1f)
        button(Pad.R1); settle(600); org.junit.Assert.assertTrue("R1 scrolls", scrolled() > 100f); button(Pad.L1); settle(600); org.junit.Assert.assertEquals(0f, scrolled(), 1f)
        if (!text) { rule.runOnUiThread { vm.back() }; settle(700); org.junit.Assert.assertNull(page.open); org.junit.Assert.assertSame(page, vm.dialog); press(enter); settle(700); org.junit.Assert.assertEquals("the focus was on its row", 1, page.open); rule.runOnUiThread { vm.back() }; settle(700) }
    }) { vm -> vm.openSettingsPage(SettingsPages.SYSTEM); vm.dialog = Dlg.Licences() }
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun realLicences43() = narrowLicences("real_licences_43", false, false) { it }
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneLicence() = narrowLicences("real_phone_licence", true, true) { it.copy(controllerMode = 2) }
    /** The simulated screen is narrow, the real one is not: the kit goes by the simulated one. */
    @Test fun realLicencesSimulated() = narrowLicences("real_licences_simulated", false, false) { it.copy(simScreen = 2) }
    /** Each part NOTICE.md names is a row with its owner and a full text, and the other way round. */
    @Test fun licencesAreComplete() {
        val all = app.hearth.home.ui.licences(org.robolectric.RuntimeEnvironment.getApplication())
        org.junit.Assert.assertEquals("Hearth", all[0].name)
        val notice = org.robolectric.RuntimeEnvironment.getApplication().assets.open("licences/NOTICE.md").bufferedReader().use { it.readText() }
        val named = notice.substringAfter("THIRD-PARTY SOFTWARE").substringBefore("ISC LICENSE (LUCIDE)").replace(Regex("\\s+"), " ")
        for (l in all.drop(1)) org.junit.Assert.assertTrue(l.name, l.name.substringBefore(" (").let { n -> n in named || n.removePrefix("Bluetooth icon from ") in named })
        org.junit.Assert.assertEquals("rows and entries: Kotlin's three and OkHttp and Okio stand together there", Regex(" - ").findAll(named).count() + 3, all.size - 1)
        for (l in all) { org.junit.Assert.assertTrue(l.name + " has an owner", l.owner.isNotBlank()); org.junit.Assert.assertTrue(l.name + ": " + l.text.length, l.text.length > 700 && "could not be read" !in l.text) }
        fun text(n: String) = all.first { it.name == n }.text
        org.junit.Assert.assertTrue("OTHER DEALINGS IN THE FONT SOFTWARE" in text("Fraunces")); org.junit.Assert.assertTrue("END OF TERMS AND CONDITIONS" in text("Coil")); org.junit.Assert.assertTrue("Exhibit B" in text("Public Suffix List"))
        org.junit.Assert.assertTrue("GNU GENERAL PUBLIC LICENSE" in text("Hearth")); org.junit.Assert.assertFalse("APACHE" in text("Bluetooth icon from Lucide"))
    }
    @Test fun realSlider() = real("real_slider", library()) { vm -> vm.dialog = Dlg.Slider("Background blur", 0, 30, 12, "") {} }
    /** The page for a text: a name, a key and a long command, in the three shapes of a screen. "Paste" only stands there while there is text to paste. */
    private fun text(name: String, touch: Boolean = false, after: ((AppViewModel) -> Unit)? = null) {
        val command = "am start -n com.retroarch.aarch64/com.retroarch.browser.retroactivity.RetroActivityFuture -e ROM {file.path} -e LIBRETRO /data/data/com.retroarch.aarch64/cores/snes9x_libretro_android.so -e CONFIGFILE /storage/emulated/0/Android/data/com.retroarch.aarch64/files/retroarch.cfg --activity-clear-task"
        val what = name.substringAfterLast('_')
        real(name, library { it.copy(controllerMode = if (touch) 0 else 1) }, after = { vm -> typesWithAndroid(touch); after?.invoke(vm) }) { vm ->
            if (what != "name") copied("abc")
            vm.byTouch = touch
            vm.dialog = when (what) {
                "key" -> Dlg.Text("SteamGridDB key", "0123456789abcdef0123456789abcdef", true, TextKind.KEY) {}
                "command" -> Dlg.Text("Launch command", command, kind = TextKind.COMMAND) {}
                else -> Dlg.Text("Name of the game", "Chrono Trigger DX", note = "Empty restores \"Chrono Trigger\"") {}
            }
        }
    }
    private fun copied(t: String?) = org.robolectric.RuntimeEnvironment.getApplication().getSystemService(android.content.ClipboardManager::class.java).let { if (t == null) it.clearPrimaryClip() else it.setPrimaryClip(android.content.ClipData.newPlainText("", t)) }
    private fun shown(t: String) = rule.onAllNodes(androidx.compose.ui.test.hasText(t)).fetchSemanticsNodes().size
    @Test fun realText() = text("real_text_name") { org.junit.Assert.assertEquals("nothing to paste", 0, shown("Paste")) }
    @Test fun realTextKey() = text("real_text_key") { org.junit.Assert.assertEquals(1, shown("Paste")); org.junit.Assert.assertEquals("the key stays hidden", 0, shown("0123456789abcdef0123456789abcdef")) }
    @Test fun realTextCommand() = text("real_text_command")
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun realText43() = text("real_text_43_name")
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun realText43Key() = text("real_text_43_key")
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun realText43Command() = text("real_text_43_command")
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneText() = text("real_phone_text_name")
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneTextKey() = text("real_phone_text_key")
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneTextCommand() = text("real_phone_text_command")
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneTextFinger() = text("real_phone_text_finger_key", true)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneTextFingerCommand() = text("real_phone_text_finger_command", true)
    /** A long name shows its end and the caret, and typing goes on there. The focus never leaves the page, and goes back to where it was. */
    @Test fun textIsTyped() {
        var saved: String? = null
        real("real_text_long", library(), then = { vm, settle ->
            fun pad(p: Pad) { InputBus.events.tryEmit(p); settle(200) }
            pad(Pad.L1); press(center); settle(200); press(center); settle(200)
            org.junit.Assert.assertEquals("Shift is for one letter, and the focus starts on Q", 1, shown("The Legend of Zelda: A Link Between Worlds and the Four SwordsQq"))
            pad(Pad.X); pad(Pad.Y)
            repeat(12) { press(androidx.compose.ui.input.key.Key.DirectionRight); settle(80) }
            press(center); settle(400)
            org.junit.Assert.assertEquals("Done is at the right of the keys", "The Legend of Zelda: A Link Between Worlds and the Four SwordsQ ", saved)
            org.junit.Assert.assertNull(vm.dialog)
            saved = null
            rule.runOnUiThread { vm.dialog = Dlg.Text("Extra as key=value", "") { saved = it } }; settle(800)
            pad(Pad.Y); pad(Pad.START)
            org.junit.Assert.assertEquals("no space before the first letter, and Start is Done", "", saved)
            rule.runOnUiThread { vm.dialog = Dlg.Text("Name of the game", "The Legend of Zelda: A Link Between Worlds and the Four Swords") {} }; settle(900)
        }) { vm -> vm.dialog = Dlg.Text("Name of the game", "The Legend of Zelda: A Link Between Worlds and the Four Swords") { saved = it } }
    }
    /** L2 and R2 move the caret of a command, "Paste" goes in there, and it is gone when there is nothing to paste any more: the focus stays on the page. */
    @Test fun commandIsPastedAtTheCaret() {
        var saved: String? = null
        copied("b\nc")
        real("real_text_command_pasted", library(), then = { vm, settle ->
            fun pad(p: Pad) { InputBus.events.tryEmit(p); settle(200) }
            pad(Pad.L2); pad(Pad.L2); pad(Pad.R2)
            repeat(12) { press(androidx.compose.ui.input.key.Key.DirectionRight); settle(80) }
            repeat(3) { press(androidx.compose.ui.input.key.Key.DirectionDown); settle(80) }
            press(androidx.compose.ui.input.key.Key.DirectionRight); settle(80)
            press(center); settle(300)
            org.junit.Assert.assertEquals(1, shown("am b cx"))
            copied(null); settle(400)
            org.junit.Assert.assertEquals(0, shown("Paste"))
            press(center); settle(300)
            org.junit.Assert.assertEquals("the focus is on Q", 1, shown("am b cqx"))
            pad(Pad.START); org.junit.Assert.assertEquals("am b cqx", saved)
            rule.runOnUiThread { vm.dialog = Dlg.Text("Launch command", "", kind = TextKind.COMMAND) {} }; settle(900)
        }) { vm -> vm.dialog = Dlg.Text("Launch command", "am x", kind = TextKind.COMMAND) { saved = it } }
    }
    /** A real keyboard types into Hearth's own field, and Enter is Done. */
    @Test fun realKeyboardTypes() {
        var saved: String? = null
        real("real_text_keyboard", library(), then = { _, settle ->
            for (k in listOf(androidx.compose.ui.input.key.Key.H, androidx.compose.ui.input.key.Key.I, androidx.compose.ui.input.key.Key.Spacebar, androidx.compose.ui.input.key.Key.Backspace, androidx.compose.ui.input.key.Key.Enter)) { press(k); settle(150) }
            org.junit.Assert.assertEquals("hi", saved)
        }) { vm -> vm.dialog = Dlg.Text("Package", "") { saved = it } }
    }
    /** Held upright a touch on the field asks for Android's keyboard, with the text that is there. */
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun phoneTextTouched() = real("real_phone_text_touched", library { it.copy(controllerMode = 1) }, taps = listOf(0.5f to 0.118f), after = { typesWithAndroid(true) }) { vm -> vm.byTouch = false; vm.dialog = Dlg.Text("Name of the game", "EarthBound") {} }
    /** After a backup is restored in the setup the focus is on what comes next. */
    private fun restoredInSetup(name: String, key: Boolean, folder: Boolean, want: String, gone: String = "/gone/Roms") {
        val roms = java.io.File(org.robolectric.RuntimeEnvironment.getApplication().filesDir, "Roms").apply { mkdirs() }
        org.robolectric.shadows.ShadowEnvironment.addExternalDir("storage")
        Backup.oldDir().deleteRecursively(); Backup.oldDir().mkdirs()
        val f = java.io.File(Backup.oldDir(), "hearth-backup-20260101-120000.json")
        val d = library { it.copy(romRoot = if (folder) roms.path else gone, steamGridKey = if (key) "k" else "", autoCover = false) }
        f.writeText(kotlinx.serialization.json.Json { encodeDefaults = true }.encodeToString(AppData.serializer(), d))
        real(name, AppData(settings = Settings(animations = false, controllerMode = 1, firstRunStep = 1)), then = { vm, settle ->
            // the step's first task is done: Hearth may read the files
            org.robolectric.RuntimeEnvironment.getApplication().let { org.robolectric.Shadows.shadowOf(it.getSystemService(android.app.AppOpsManager::class.java)).setMode("android:manage_external_storage", android.os.Process.myUid(), it.packageName, android.app.AppOpsManager.MODE_ALLOWED) }
            settle(2000)
            // on the backup's card, as the player does it
            rule.onNode(androidx.compose.ui.test.hasText("Restore a backup") and androidx.compose.ui.test.hasClickAction()).performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.RequestFocus); settle(300)
            press(center); settle(700)
            org.junit.Assert.assertTrue("the question is open", vm.dialog is Dlg.Confirm)
            // the red button asks for a yes: it is the one at the right
            press(androidx.compose.ui.input.key.Key.DirectionRight); settle(100); press(center)
            for (i in 1..60) { settle(50); Thread.sleep(20); if (vm.restoredInSetup) break }
            org.junit.Assert.assertTrue("restored", vm.restoredInSetup)
            settle(1500)
            Backup.oldDir().deleteRecursively()
        }, after = { vm ->
            org.junit.Assert.assertEquals(if (folder) 2 else 1, vm.firstRunStep)
            val on = rule.onAllNodes(androidx.compose.ui.test.isFocused()).fetchSemanticsNodes()
            org.junit.Assert.assertTrue("the focus is on $want: ${on.map { it.config }}", on.any { n -> n.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsProperties.Text) { null }.orEmpty().any { it.text == want } })
        })
    }
    @Test fun restoredNextIsTheKey() = restoredInSetup("real_setup_restored", key = false, folder = true, want = "SteamGridDB key")
    @Test fun restoredNextIsNext() = restoredInSetup("real_setup_restored_key", key = true, folder = true, want = "Next")
    @Test fun restoredNextIsTheFolder() = restoredInSetup("real_setup_restored_folder", key = true, folder = false, want = "Games folder")
    /** A backup from before a folder was chosen: nothing about the step changes, and the focus goes on all the same. */
    @Test fun restoredWithoutAnyFolder() = restoredInSetup("real_setup_restored_none", key = true, folder = false, want = "Games folder", gone = "")
    /**
     * "About this setting" doesn't scroll: every text it can show has to fit, on the smallest screen that shows it. That is a phone 360 dp high held sideways, a
     * little lower than a 16:9 handheld (830 x 467 units). Every row of every page gets the focus, and what stands in the panel is measured.
     */
    private fun panel(name: String, data: AppData, pages: IntRange = 0..7, before: (AppViewModel) -> Unit = {}) {
        val bad = ArrayList<String>(); val seen = LinkedHashSet<String>()
        app.hearth.home.ui.firelight.FireAboutFit.cut = { t, x -> bad += "cut: $t: $x" }
        real(name, data, rows = true, then = { vm, settle ->
            fun look() {
                val left = rule.onRoot().fetchSemanticsNode().size.width * 0.7f
                for (n in rule.onAllNodes(androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult), useUnmergedTree = true).fetchSemanticsNodes()) {
                    val t = n.config[androidx.compose.ui.semantics.SemanticsProperties.Text].joinToString("") { it.text }
                    // the panel's own three texts stand at its left edge
                    if (n.positionInRoot.x < left || t.length < 2 || rule.onAllNodes(androidx.compose.ui.test.hasText("ABOUT THIS SETTING"), useUnmergedTree = true).fetchSemanticsNodes().none { kotlin.math.abs(it.positionInRoot.x - n.positionInRoot.x) < 2f }) continue
                    val l = ArrayList<androidx.compose.ui.text.TextLayoutResult>()
                    n.config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult].action!!.invoke(l)
                    seen += t
                    if (l.isEmpty() || l[0].didOverflowHeight || l[0].multiParagraph.height > n.size.height + 1f) bad += t.length.toString() + ": " + t
                }
            }
            for (p in pages) {
                rule.runOnUiThread { vm.settingsPage = p }; settle(500)
                var still = 0; var last: Any? = null
                for (i in 0..90) {
                    look()
                    press(down); settle(70)
                    val now = app.hearth.home.ui.LastFocus.current
                    if (now === last) { if (++still == 2) break } else still = 0
                    last = now
                }
            }
        }, after = {
            org.junit.Assert.assertTrue("only ${seen.size} texts were seen", seen.size > 60)
            java.io.File("build/about-$name.txt").writeText(seen.sortedByDescending { it.length }.joinToString("\n") { it.length.toString() + " " + it })
            org.junit.Assert.assertEquals("these do not fit", emptyList<String>(), bad.distinct())
        }) { vm -> before(vm); vm.openSettingsPage(pages.first) }
    }
    private val deep = "/storage/1234-5678/" + "A folder with a long name/".repeat(9) + "Roms"
    @Test @Config(qualifiers = "w800dp-h360dp-land-mdpi") fun aboutThisSettingFits() = panel("real_set_small", library { it.copy(suiteFolder = java.io.File(org.robolectric.RuntimeEnvironment.getApplication().filesDir, "Hearth").apply { mkdirs() }.path) })
    @Test @Config(qualifiers = "w800dp-h360dp-land-mdpi") fun aboutThisSettingFitsWithEverything() = panel(
        "real_set_small_all",
        library { it.copy(gameStyle = 1, qam = true, romRoot = deep, suiteFolder = deep, stickLights = true, rootGranted = true, autoCover = true, nintendoLayout = true, confirmLetter = "B", steamGridKey = "k", steamGridBad = true, bgImage = "/x", simScreen = 0, controllerMode = 1) }.let { d ->
            d.copy(
                systems = d.systems.map { it.copy(name = it.name + " and everything else there ever was", folder = "$deep/${it.id}") }, meta = d.meta + d.games.values.mapNotNull { it.firstOrNull() }.associate { it.id to GameMeta(hidden = true, plays = 3) },
                customEmulators = listOf(EmulatorDef(id = "custom-x", name = "An emulator of my own with a very long name indeed", packages = listOf("x"), custom = true)),
            )
        },
    ) { vm -> lightsHere(vm); vm.update = newer }

    /** The heading names the colour with the focus, else the chosen one. */
    @Test fun realSetupLookFlare() = real("real_setup_look_flare", library { it.copy(firstRunDone = false, firstRunStep = 4, accent = 2, controllerMode = 1) }, then = { _, settle ->
        fun title(t: String) = org.junit.Assert.assertEquals(t, 1, shown(t))
        title("ACCENT COLOUR · BLUE")
        repeat(2) { press(androidx.compose.ui.input.key.Key.DirectionDown); settle(300) }
        repeat(5) { press(androidx.compose.ui.input.key.Key.DirectionRight); settle(200) }
        title("ACCENT COLOUR · FLARE, WITH GREY SURFACES")
    })
    @Test fun realAddPlatform() = real("real_add_platform", library()) { vm -> vm.dialog = Dlg.AddSystem }
    @Test fun realDownloadUpdate() = real("real_download_update", library()) { vm -> vm.busy = "Downloading and verifying"; vm.download = AppViewModel.Download("Version 0.3.1 is available", "Downloading from GitHub", 0.52f) }
    @Test fun realDownloadUnknown() = real("real_download_unknown", library()) { vm -> vm.busy = "Downloading Cauldron"; vm.download = AppViewModel.Download("Cauldron", "Downloading") }
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneDownload() = real("real_phone_download", library()) { vm -> vm.busy = "Downloading Cauldron"; vm.download = AppViewModel.Download("Cauldron", "Downloading", 0.52f) }
    @Test fun realWorking() = real("real_working", library()) { vm -> vm.busy = "Finding artwork 48 of 112"; vm.stoppable = true }
    /** A message, 12 above whatever bar is there, in two lines at most. */
    private fun message(name: String, pad: Int, text: String, ok: Boolean?) = real(name, artLibrary { it.copy(controllerMode = pad) }, then = { vm, settle ->
        rule.runOnUiThread { if (ok == null) vm.tell(text, 90_000) else if (ok) vm.say(text, 90_000) else vm.fail(text, 90_000) }; settle(700)
        org.junit.Assert.assertEquals(ok, vm.toastOk)
        val n = rule.onAllNodes(has(text), useUnmergedTree = true).fetchSemanticsNodes().single(); val root = rule.onRoot().fetchSemanticsNode().size
        val out = mutableListOf<androidx.compose.ui.text.TextLayoutResult>(); n.config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult].action!!(out)
        org.junit.Assert.assertTrue("lines: " + out[0].lineCount, out[0].lineCount <= 2 && (0 until out[0].lineCount).none { out[0].isLineEllipsized(it) })
        org.junit.Assert.assertTrue("${n.boundsInRoot} of $root", n.boundsInRoot.bottom < root.height - 48 * n.layoutInfo.density.density)
    }) { vm -> snes(vm) }
    private val longOne = "The backup could not be saved. Check file access and free space"
    @Test fun realMessage() = message("real_message", 1, "Found 12 covers and 3 background pictures", true)
    @Test fun realMessageTold() = message("real_message_told", 1, "Still downloading, 52%", null)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun realMessage43() = message("real_message_43", 1, longOne, false)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun realMessageSquare() = message("real_message_square", 1, longOne, false)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneMessage() = message("real_phone_message", 2, longOne, false)
    /** No message is longer than two lines on a phone, and none shows a raw error. */
    @Test fun messagesAreShort() {
        val all = java.io.File("src/main/kotlin/app/hearth/home").walk().filter { it.extension == "kt" }.flatMap { f -> f.readLines().map { f.name + ": " + it.trim() } }.toList()
        val calls = all.filter { Regex("""\b(say|tell|fail|failed)\(""").containsMatchIn(it) }
        org.junit.Assert.assertTrue("" + calls.size, calls.size > 40)
        val long = calls.flatMap { l -> Regex("""\b(?:say|tell|fail|failed)\((?:if \([^"]*)?"([^"]*)"""").findAll(l).map { it.groupValues[1] }.filter { it.length > 72 } }
        org.junit.Assert.assertEquals("too long", emptyList<String>(), long)
        org.junit.Assert.assertEquals("raw errors", emptyList<String>(), calls.filter { Regex("""\b(say|tell|fail)\(.*(it|e|ex)\.message""").containsMatchIn(it) })
    }
    // the window for a value in the other shapes
    private fun slider(name: String, pad: Int) = real(name, library { it.copy(controllerMode = pad) }, then = { vm, settle ->
        var kept = -1; val live = mutableListOf<Int?>()
        fun open() { rule.runOnUiThread { vm.dialog = Dlg.Slider("Sound volume", 0, 100, 60, "%", step = 5, live = { live += it }) { kept = it } }; settle(700) }
        open(); press(right); settle(200); org.junit.Assert.assertEquals("it changes at once", 65, live.last()); press(enter); settle(600)
        org.junit.Assert.assertNull("A is Done", vm.dialog); org.junit.Assert.assertEquals(65, kept)
        kept = -1; open(); press(right); settle(200); press(down); settle(200); press(enter); settle(600)
        org.junit.Assert.assertNull("Cancel", vm.dialog); org.junit.Assert.assertEquals("keeps nothing", -1, kept); org.junit.Assert.assertNull("the old value is back", live.last())
        open(); press(right); settle(200); rule.onRoot().performTouchInput { click(Offset(width / 2f, height * 0.03f)) }; settle(600)
        org.junit.Assert.assertNull("a tap beside it", vm.dialog); org.junit.Assert.assertEquals(-1, kept); org.junit.Assert.assertNull(live.last())
        open()
    }) { vm -> vm.openSettingsPage(SettingsPages.LOOK) }
    @Test fun sliderWide() = slider("real_slider_volume", 1)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun slider43() = slider("real_slider_43", 1)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun sliderSquare() = slider("real_slider_square", 1)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun sliderPhone() = slider("real_slider_phone", 2)
    /** Android's "Remove animations" stops Hearth's too, and gives them back. */
    @Test fun androidStopsTheAnimations() = real("real_still", library { it.copy(animations = true) }, then = { vm, settle ->
        val cr = org.robolectric.RuntimeEnvironment.getApplication().contentResolver
        fun scale(f: Float) { android.provider.Settings.Global.putFloat(cr, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, f); rule.runOnUiThread { vm.readAnimations() }; settle(300) }
        try {
            scale(1f); org.junit.Assert.assertTrue(vm.moving())
            scale(0f); org.junit.Assert.assertFalse(vm.moving())
            rule.runOnUiThread { vm.finishFirstRun() }
            org.junit.Assert.assertFalse("no splash after the setup", vm.setupSplash)
        } finally { scale(1f) }
        org.junit.Assert.assertTrue(vm.moving())
    })
    @Test fun realStarting() = real("real_starting", library()) { vm -> vm.launching = "Super Metroid" }

    // ---- Settings
    @Test fun realSettings() = real("real_settings", library()) { vm -> vm.open(Screen.Settings) }
    @Test fun realSettingsLight() = real("real_settings_light", library { it.copy(theme = ThemeMode.LIGHT) }) { vm -> vm.open(Screen.Settings) }
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun realSettings43() = real("real_settings_43", library()) { vm -> vm.open(Screen.Settings) }
    private fun page(name: String, n: Int) = real(name, library()) { vm -> vm.openSettingsPage(n) }
    /** Down to the first line that is only there to be read. */
    private fun toReadOnly(settle: (Long) -> Unit) {
        for (i in 1..20) { if (app.hearth.home.ui.LastFocus.readOnly) break; press(down); settle(200) }
        org.junit.Assert.assertTrue("a line that is only read has the focus", app.hearth.home.ui.LastFocus.readOnly)
    }
    @Test fun realSetNote() = real("real_set_note", library(), then = { _, settle -> toReadOnly(settle) }) { vm -> vm.openSettingsPage(SettingsPages.ARTWORK) }
    @Test fun realSetIconPack() = real("real_set_icon_pack", library(), then = { _, settle -> toReadOnly(settle) }) { vm -> vm.openSettingsPage(SettingsPages.LOOK) }
    @Test fun realSetLibrary() = page("real_set_library", SettingsPages.LIBRARY)
    @Test fun realSetArtwork() = page("real_set_artwork", SettingsPages.ARTWORK)
    @Test fun realSetEmulators() = page("real_set_emulators", SettingsPages.EMULATORS)
    @Test fun realSetLook() = page("real_set_look", SettingsPages.LOOK)
    /** The switch for the lights around the sticks, only on devices that have them. */
    @Test fun realSetLights() = real("real_set_lights", library().let { it.copy(settings = it.settings.copy(rootGranted = true)) }, then = { _, settle -> repeat(8) { press(down); settle(60) }; settle(600) }) { vm ->
        android.provider.Settings.System.putString(org.robolectric.RuntimeEnvironment.getApplication().contentResolver, StickLights.ENABLED, "1,1")
        vm.syncSticks(); vm.openSettingsPage(SettingsPages.LOOK)
    }
    /** "Match the sticks": without Done nothing stays, with Done the row says so. */
    private fun sticksOn(tune: StickTune = StickTune()) = library().let { it.copy(settings = it.settings.copy(rootGranted = true, stickLights = true, stickRed = tune.red, stickGreen = tune.green, stickBlue = tune.blue)) }
    private fun lightsHere(vm: AppViewModel) {
        val cr = org.robolectric.RuntimeEnvironment.getApplication().contentResolver
        android.provider.Settings.System.putString(cr, StickLights.ENABLED, "1,1")
        vm.syncSticks(); vm.openSettingsPage(SettingsPages.LOOK)
    }
    @Test fun realSetMatchRow() = real("real_set_match_row", sticksOn(StickTune(green = -30)), then = { _, settle -> repeat(7) { press(down); settle(60) }; settle(600) }) { vm -> lightsHere(vm) }
    @Test fun realSetMatch() = real("real_set_match", sticksOn(), then = { vm, settle ->
        fun open() { rule.runOnUiThread { vm.dialog = Dlg.MatchSticks }; settle(500) }
        fun tune() = vm.data.value.settings.stickTune
        val left = androidx.compose.ui.input.key.Key.DirectionLeft
        open(); press(right); settle(200)
        rule.runOnUiThread { vm.dialog = null }; settle(500)
        org.junit.Assert.assertEquals("not saved", StickTune(), tune())
        // red up once, green down six times, then to Done: Reset, Cancel, Done
        open(); press(right); settle(100); press(down); settle(100); repeat(6) { press(left); settle(60) }
        press(down); settle(100); press(down); settle(100); repeat(2) { press(right); settle(100) }
        press(androidx.compose.ui.input.key.Key.Enter); settle(600)
        org.junit.Assert.assertEquals("saved", StickTune(red = 5, green = -30), tune())
        open(); press(down); settle(300)
    }) { vm -> lightsHere(vm) }
    /** The end of the page: the sounds, their volume, vibration. */
    @Test fun realSetSound() = real("real_set_sound", library(), then = { _, settle -> repeat(30) { press(down); settle(60) }; settle(600) }) { vm -> vm.openSettingsPage(SettingsPages.LOOK) }
    /** Its slider is heard while it moves; without Done the old volume comes back. */
    @Test fun realSetVolume() = real("real_set_volume", library(), then = { vm, settle ->
        val kit = app.hearth.home.ui.firelight.FireSounds
        fun open() { rule.runOnUiThread { vm.dialog = Dlg.Slider("Sound volume", 0, 100, vm.data.value.settings.uiVolume, "%", step = 5, live = { v -> kit.volume = (v ?: vm.data.value.settings.uiVolume) / 100f }) { v -> vm.set { x -> x.copy(uiVolume = v) } } }; settle(500) }
        org.junit.Assert.assertEquals("60 % at first", kit.DEFAULT_VOLUME, kit.volume, 0.001f)
        open(); press(right); settle(200)
        org.junit.Assert.assertEquals("heard at once", 0.65f, kit.volume, 0.001f)
        rule.runOnUiThread { vm.dialog = null }; settle(700)
        org.junit.Assert.assertEquals("not saved", 0.6f, kit.volume, 0.001f)
        rule.runOnUiThread { vm.set { x -> x.copy(uiVolume = 0) } }; settle(400)
        org.junit.Assert.assertEquals("off", 0f, kit.volume, 0.001f)
        rule.runOnUiThread { vm.set { x -> x.copy(uiVolume = 60) } }; settle(400)
        open()
    }) { vm -> vm.openSettingsPage(SettingsPages.LOOK) }
    /** The print is not what Android reports: every hint shows the letters on the buttons. */
    @Test fun realLetters() = real("real_letters", artLibrary { it.copy(nintendoLayout = true, confirmLetter = "A") }, open = snes)
    @Test fun realLettersB() = real("real_letters_b", artLibrary { it.copy(nintendoLayout = true, confirmLetter = "B") }, open = snes)
    @Test fun realWhichLetter() = real("real_which_letter", library()) { vm -> vm.openSettingsPage(SettingsPages.CONTROLS); vm.learnConfirm(android.view.KeyEvent.KEYCODE_BUTTON_B) }
    @Test fun realSetViews() = page("real_set_views", SettingsPages.VIEWS)
    @Test fun realSetControls() = page("real_set_controls", SettingsPages.CONTROLS)
    @Test fun realSetBackup() = page("real_set_backup", SettingsPages.BACKUP)
    @Test fun realSetSystem() = page("real_set_system", SettingsPages.SYSTEM)
    @Test @Config(qualifiers = "w720dp-h1280dp-port-mdpi") fun realSetUpright() = real("real_set_upright", library { it.copy(controllerMode = 2) }) { vm -> vm.openSettingsPage(SettingsPages.LOOK) }

    // ---- setup, splash, tours
    private fun setupData(n: Int, change: (Settings) -> Settings = { it }) =
        AppData(settings = change(Settings(accent = 6, animations = false, uiSounds = false, autoUpdate = false, autoCover = false, weeklyBackup = false, ratioMigrated = true, firstRunStep = n)))
    private fun setupStep(name: String, n: Int, change: (Settings) -> Settings = { it }) = real(name, setupData(n, change))
    /** Two Hearth folders: once one is chosen the card says so and the focus is on Next, without a stop on anything else. */
    @Test fun setupShowsTheChosenFolder() {
        val base = java.io.File(org.robolectric.RuntimeEnvironment.getApplication().cacheDir, "chosen").apply { deleteRecursively() }
        val a = java.io.File(base, "a"); val b = java.io.File(base, "b")
        for (r in listOf(a, b)) java.io.File(r, "Hearth/Roms/snes/one.sfc").apply { parentFile!!.mkdirs(); writeText("x") }
        val old = Suite.storages
        Suite.storages = { listOf(Suite.Storage("primary", "Internal storage", a), Suite.Storage("1234-5678", "SD card", b)) }
        try {
            val d = setupData(1) { it.copy(romRoot = a.path + "/Hearth/Roms", suiteFolder = a.path + "/Hearth", suiteAsked = true) }
            real("real_setup_chosen", d.copy(systems = library().systems.take(1)), then = { vm, settle ->
                // the focus starts on the task that is open, File access; the folders stand below it
                press(down); settle(300)
                val card = app.hearth.home.ui.LastFocus.bounds
                press(enter); settle(500)
                org.junit.Assert.assertEquals(Dlg.TwoFolders, vm.dialog)
                rule.runOnUiThread { vm.laterSuite() }; settle(500)
                org.junit.Assert.assertEquals("after Not now the focus is on the card again", card, app.hearth.home.ui.LastFocus.bounds)
                org.junit.Assert.assertFalse(vm.data.value.settings.suiteChosen)
                press(enter); settle(500)
                val seen = mutableSetOf<androidx.compose.ui.geometry.Rect?>()
                rule.runOnUiThread { vm.keepSuite(java.io.File(b, "Hearth"), listOf(java.io.File(a, "Hearth")), AppViewModel.Merge.LEAVE) }
                repeat(60) { Thread.sleep(10); settle(16); seen += app.hearth.home.ui.LastFocus.bounds }
                org.junit.Assert.assertTrue(vm.data.value.settings.suiteChosen)
                org.junit.Assert.assertTrue("the focus is on Next, below the cards: $seen", app.hearth.home.ui.LastFocus.bounds!!.top > card!!.bottom)
                org.junit.Assert.assertFalse("and did not stop on the card: $seen", card in seen)
                // a path that is the same in every run, for the picture
                rule.runOnUiThread { vm.toast = null; vm.set { it.copy(romRoot = "/storage/1234-5678/Hearth/Roms") } }; settle(300)
            })
        } finally { Suite.storages = old }
    }
    @Test fun realSetupArtBackup() = setupStep("real_setup_art_backup", 2) { it.copy(autoCover = true, steamGridKey = "k", gamesDbKey = "k", keysFromBackup = listOf("steamGridKey", "gamesDbKey")) }
    @Test fun realSetupArtTyped() = setupStep("real_setup_art_typed", 2) { it.copy(autoCover = true, steamGridKey = "k") }
    @Test fun realSetupArtRejected() = setupStep("real_setup_art_rejected", 2) { it.copy(autoCover = true, steamGridKey = "k", steamGridBad = true) }
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneSetupArt() = setupStep("real_phone_setup_art", 2) { it.copy(autoCover = true, steamGridKey = "k", keysFromBackup = listOf("steamGridKey"), controllerMode = 2) }
    @Test fun realSettingsKeys() = real("real_set_keys", library { it.copy(steamGridKey = "k") }) { vm -> vm.openSettingsPage(SettingsPages.ARTWORK) }
    @Test fun realSetupGames() = setupStep("real_setup_games", 1)
    @Test fun realSetupArt() = setupStep("real_setup_art", 2)
    @Test fun realSetupLook() = setupStep("real_setup_look", 4)
    @Test fun realSetupDone() = setupStep("real_setup_done", 5)
    @Test fun realSetupWelcomePad() = setupStep("real_setup_welcome_pad", 0) { it.copy(controllerMode = 1) }
    /** Everything at once: two Hearth folders found on a new device, and backups in them. */
    @Test fun realSetupFound() {
        val base = java.io.File(org.robolectric.RuntimeEnvironment.getApplication().cacheDir, "found").apply { deleteRecursively() }
        val a = java.io.File(base, "a")
        java.io.File(a, "Hearth/Roms/snes/one.sfc").apply { parentFile!!.mkdirs(); writeText("x") }
        java.io.File(a, "Hearth/Backups/hearth-backup-20261212-140200.json").apply { parentFile!!.mkdirs(); writeText("{}") }
        val old = Suite.storages
        Suite.storages = { listOf(Suite.Storage("primary", "Internal storage", a)) }
        try {
            real("real_setup_found", setupData(1), then = { vm, settle ->
                org.robolectric.Shadows.shadowOf(vm.getApplication<android.app.Application>().getSystemService(android.app.AppOpsManager::class.java))
                    .setMode("android:manage_external_storage", android.os.Process.myUid(), vm.getApplication<android.app.Application>().packageName, android.app.AppOpsManager.MODE_ALLOWED)
                settle(1500)
            })
        } finally { Suite.storages = old }
    }
    @Test fun realSetupExtras() = real("real_setup_extras", setupData(3), qam = false)

    // ---- the whole setup of the edition with the quick menu: on a handheld, on a low screen and on a phone held upright

    /** Back, Skip and Next are whole and on the screen, whatever has the focus. */
    private fun buttonsInView(vm: AppViewModel) {
        val step = vm.firstRunStep
        val root = rule.onRoot().fetchSemanticsNode().size
        for (t in listOf(if (step == 0) null else "Back", listOf("Next", "Skip", "Skip", "Skip", "Next", "Start Hearth")[step])) {
            if (t == null) continue
            // the hint with the same word is one of them
            val all = rule.onAllNodes(androidx.compose.ui.test.hasText(t), useUnmergedTree = true).fetchSemanticsNodes()
            org.junit.Assert.assertTrue("$t is there in step $step", all.isNotEmpty())
            for (n in all) { val b = n.boundsInRoot
            org.junit.Assert.assertTrue("$t is cut off in step $step: $b of ${n.size}, screen $root", b.height >= n.size.height - 1 && b.width >= n.size.width - 1 && b.bottom < root.height - 4) }
        }
    }
    /** Walks down through the step to the buttons and back up; everything the focus stops on is whole, and the buttons never go. */
    private fun edition(name: String, step: Int, pad: Int = 1, walk: Int = 0) = real(name, setupData(step) { it.copy(controllerMode = pad, qam = true) }, then = { vm, settle ->
        val height = rule.onRoot().fetchSemanticsNode().size.height
        buttonsInView(vm)
        fun go(k: androidx.compose.ui.input.key.Key) {
            press(k); settle(400); buttonsInView(vm)
            val b = app.hearth.home.ui.LastFocus.bounds!!
            org.junit.Assert.assertTrue("the focus is in view: $b of $height", b.top >= 0 && b.bottom <= height && b.height > 30)
        }
        repeat(8) { go(down) }
        repeat(10) { go(androidx.compose.ui.input.key.Key.DirectionUp) }
        repeat(walk) { go(down) }
    })
    @Test fun editionWelcome() = edition("real_qam_setup_1_welcome", 0)
    @Test fun editionGames() = edition("real_qam_setup_2_games", 1)
    @Test fun editionArtwork() = edition("real_qam_setup_3_artwork", 2)
    @Test fun editionExtras() = edition("real_qam_setup_4_extras", 3)
    @Test fun editionLook() = edition("real_qam_setup_5_look", 4)
    @Test fun editionDone() = edition("real_qam_setup_6_done", 5)
    @Test @Config(qualifiers = "w640dp-h320dp-land-xhdpi") fun lowWelcome() = edition("real_low_setup_1_welcome", 0)
    @Test @Config(qualifiers = "w640dp-h320dp-land-xhdpi") fun lowGames() = edition("real_low_setup_2_games", 1)
    @Test @Config(qualifiers = "w640dp-h320dp-land-xhdpi") fun lowArtwork() = edition("real_low_setup_3_artwork", 2)
    @Test @Config(qualifiers = "w640dp-h320dp-land-xhdpi") fun lowExtras() = edition("real_low_setup_4_extras", 3)
    @Test @Config(qualifiers = "w640dp-h320dp-land-xhdpi") fun lowExtrasLast() = edition("real_low_setup_4_extras_last", 3, walk = 1)
    @Test @Config(qualifiers = "w640dp-h320dp-land-xhdpi") fun lowLook() = edition("real_low_setup_5_look", 4)
    @Test @Config(qualifiers = "w640dp-h320dp-land-xhdpi") fun lowDone() = edition("real_low_setup_6_done", 5)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun phoneWelcome() = edition("real_phone_setup_1_welcome", 0, 2)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun phoneGames() = edition("real_phone_setup_2_games", 1, 2)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun phoneArtwork() = edition("real_phone_setup_3_artwork", 2, 2)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun phoneExtras() = edition("real_phone_setup_4_extras", 3, 2)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun phoneLook() = edition("real_phone_setup_5_look", 4, 2)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun phoneDone() = edition("real_phone_setup_6_done", 5, 2)

    // every step by touch, and the step with cards on every shape, by touch and with a controller
    @Test fun touchWelcome() = edition("real_touch_setup_1_welcome", 0, 2)
    @Test fun touchGames() = edition("real_touch_setup_2_games", 1, 2)
    @Test fun touchArtwork() = edition("real_touch_setup_3_artwork", 2, 2)
    @Test fun touchExtras() = edition("real_touch_setup_4_extras", 3, 2)
    @Test fun touchLook() = edition("real_touch_setup_5_look", 4, 2)
    @Test fun touchDone() = edition("real_touch_setup_6_done", 5, 2)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun cards43() = edition("real_setup_cards_43", 1, 1)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun cards43Touch() = edition("real_setup_cards_43_touch", 1, 2)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun cardsSquare() = edition("real_setup_cards_square", 1, 1)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun cardsSquareTouch() = edition("real_setup_cards_square_touch", 1, 2)
    @Test @Config(qualifiers = "w1280dp-h576dp-land-mdpi") fun cardsSideways() = edition("real_setup_cards_sideways", 1, 1)
    @Test @Config(qualifiers = "w1280dp-h576dp-land-mdpi") fun cardsSidewaysTouch() = edition("real_setup_cards_sideways_touch", 1, 2)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun cardsUpright() = edition("real_setup_cards_upright", 1, 1)

    /** The focus starts on "Confirm button"; once it is learned it goes on to Next. */
    @Test fun setupLearnsTheConfirmButton() = real("real_setup_learned", setupData(0) { it.copy(controllerMode = 1) }, then = { vm, settle ->
        val card = app.hearth.home.ui.LastFocus.bounds!!
        press(enter); settle(500)
        org.junit.Assert.assertEquals("the focus was on the card", AppViewModel.LEARN_CONFIRM_TITLE, (vm.dialog as? Dlg.Info)?.title)
        rule.runOnUiThread { vm.learnConfirm(android.view.KeyEvent.KEYCODE_BUTTON_A) }; settle(700)
        press(enter); settle(4000)
        org.junit.Assert.assertEquals("A", vm.data.value.settings.confirmLetter)
        org.junit.Assert.assertTrue("on Next", app.hearth.home.ui.LastFocus.bounds!!.top > card.bottom)
        press(enter); settle(500)
        org.junit.Assert.assertEquals(1, vm.firstRunStep)
    })
    /** "More sources" opens the others in the same place, with the focus on the first of them. */
    @Test fun realSetupMoreSources() = real("real_setup_more_sources", setupData(2), then = { _, settle ->
        val before = app.hearth.home.ui.LastFocus.bounds!!
        press(down); settle(300); val row = app.hearth.home.ui.LastFocus.bounds!!
        org.junit.Assert.assertTrue(row.top > before.top)
        press(enter); settle(500)
        org.junit.Assert.assertTrue("still among the sources", app.hearth.home.ui.LastFocus.bounds!!.let { it.top > 100f && it.width == row.width })
    })
    @Test fun realTourHome() = real("real_tour_home", library()) { vm -> vm.startTour(); vm.tourGo(1) }
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun realTourHome43() = real("real_tour_home_43", artLibrary()) { vm -> vm.startTour(); vm.tourGo(1) }
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneTour() = real("real_phone_tour", artLibrary { it.copy(controllerMode = 2) }) { vm -> vm.startTour(); vm.tourGo(1) }
    @Test fun realTourMenu() = real("real_tour_menu", library()) { vm -> vm.startTour(); vm.tourGo(2) }
    @Test fun realTourGame() = real("real_tour_game", artLibrary()) { vm -> vm.startTour(); vm.tourGo(3) }
    // on a list the hole is 2 larger than the row, else 12; also when the view was changed between two tours
    private fun holes(vm: AppViewModel, row: Boolean, key: String) = org.junit.Assert.assertEquals(row, vm.tourRows[key] == true)
    private val asList: (Settings) -> Settings = { it.copy(platformGrid = false, gameStyle = 0, gameGrid = false) }
    @Test fun realTourHomeList() = real("real_tour_home_list", artLibrary(asList), then = { vm, _ -> holes(vm, true, "platform") }) { vm -> vm.startTour(); vm.tourGo(1) }
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun realTourHomeList43() = real("real_tour_home_list_43", artLibrary(asList), then = { vm, _ -> holes(vm, true, "platform") }) { vm -> vm.startTour(); vm.tourGo(1) }
    @Test fun realTourGameList() = real("real_tour_game_list", artLibrary(asList), then = { vm, _ -> holes(vm, true, "game") }) { vm -> vm.startTour(); vm.tourGo(3) }
    private fun again(name: String, step: Int, key: String, first: (Settings) -> Settings, second: (Settings) -> Settings, row: Boolean) = real(name, artLibrary(first), then = { vm, settle ->
        holes(vm, !row, key)
        rule.runOnUiThread { vm.endTour(); vm.set(second) }; settle(800)
        rule.runOnUiThread { vm.startTour(); vm.tourGo(step) }; settle(1000); holes(vm, row, key)
    }) { vm -> vm.startTour(); vm.tourGo(step) }
    @Test fun realTourHomeAgain() = again("real_tour_home_again", 1, "platform", { it }, asList, true)
    @Test fun realTourHomeAgainTiles() = again("real_tour_home_again_tiles", 1, "platform", asList, { it.copy(platformGrid = true) }, false)
    @Test fun realTourGameAgain() = again("real_tour_game_again", 3, "game", { it.copy(gameStyle = 0, gameGrid = true) }, asList, true)
    @Test fun realTourQam() = real("real_tour_qam", artLibrary()) { vm -> snes(vm); vm.startQamTour(); vm.qamTourGo(1) }
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneTourQam() = real("real_phone_tour_qam", artLibrary { it.copy(controllerMode = 2) }) { vm -> snes(vm); vm.startQamTour(); vm.qamTourGo(1) }
    @Test @Config(qualifiers = "w1280dp-h576dp-land-mdpi") fun realTourQamCamera() = real("real_tour_qam_camera", artLibrary(), camera = 0 to 50) { vm -> snes(vm); vm.startQamTour(); vm.qamTourGo(1) }

    // ---- Hearth's own update
    private val newer = UpdateInfo("0.3.1", null, null, "", prerelease = false, newer = true,
        notes = "This is a test version. **Make a backup first** (Settings, Backup).\n\n- Skewer's games start in Skewer.\n- A new accent colour.\n- Quieter menus.\n- One more")
    @Test fun realSetUpdate() = real("real_set_update", library()) { vm -> vm.update = newer; vm.openSettingsPage(SettingsPages.SYSTEM) }
    @Test fun realSetUpdateDownload() = real("real_set_update_download", library()) { vm ->
        vm.update = newer; vm.openSettingsPage(SettingsPages.SYSTEM); vm.download = AppViewModel.Download("Version 0.3.1 is available", "Downloading from GitHub", 0.52f, own = true)
    }
    @Test fun realUpdateDialog() = real("real_update_dialog", library(), then = { vm, settle ->
        press(enter); settle(600)
        org.junit.Assert.assertEquals(Dlg.Update, vm.dialog)
    }) { vm -> vm.update = newer; vm.openSettingsPage(SettingsPages.SYSTEM) }
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneUpdateDialog() = real("real_phone_update_dialog", library { it.copy(controllerMode = 2, theme = ThemeMode.LIGHT) }) { vm -> vm.update = newer; vm.openSettingsPage(SettingsPages.SYSTEM); vm.dialog = Dlg.Update }

    @Test fun realFlareUpdateDialog() = real("real_flare_update_dialog", library { it.copy(accent = 11) }) { vm -> vm.update = newer; vm.openSettingsPage(SettingsPages.SYSTEM); vm.dialog = Dlg.Update }
    @Test fun realWhatChanged() = real("real_what_changed", library()) { vm -> vm.installed = "0.3.0-rc20"; vm.openSettingsPage(SettingsPages.SYSTEM); vm.dialog = Dlg.Changes }
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneWhatChanged() = real("real_phone_what_changed", library { it.copy(controllerMode = 2) }) { vm -> vm.installed = "0.3.0-rc20"; vm.openSettingsPage(SettingsPages.SYSTEM); vm.dialog = Dlg.Changes }

    // ---- by touch: the first tap selects, the second starts
    private fun twoTaps(name: String, x: Float, y: Float, change: (Settings) -> Settings) = real(name, artLibrary { change(it).copy(controllerMode = 2) }, then = { vm, settle ->
        val log = vm.data.value.log.size
        fun tap() { rule.onRoot().performTouchInput { click(Offset(width * x, height * y)) }; settle(700) }
        rule.runOnUiThread { vm.byTouch = true }; settle(200)
        tap(); org.junit.Assert.assertTrue("the first tap starts nothing", vm.launching == null && vm.dialog == null && vm.data.value.log.size == log)
        rule.runOnUiThread { vm.toast = null }
    }, after = { vm ->
        // the same game once more, after the picture's waits
        org.junit.Assert.assertTrue(vm.current is Screen.Games)
    }) { vm -> snes(vm) }
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneGridTapped() = twoTaps("real_phone_grid_tapped", 0.75f, 0.35f) { it.copy(gameGrid = true) }
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneListTapped() = twoTaps("real_phone_list_tapped", 0.5f, 0.35f) { it }
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun secondTapStarts() = real("real_phone_list_started", artLibrary { it.copy(controllerMode = 2) }, then = { vm, settle ->
        val log = vm.data.value.log.size
        rule.runOnUiThread { vm.byTouch = true }; settle(200)
        repeat(2) { rule.onRoot().performTouchInput { click(Offset(width * 0.5f, height * 0.35f)) }; settle(700) }
        for (i in 1..40) { if (vm.dialog != null || vm.data.value.log.size > log) break; Thread.sleep(25); settle(100) }
        org.junit.Assert.assertTrue("the second tap starts it", vm.dialog != null || vm.data.value.log.size > log)
        rule.runOnUiThread { vm.dialog = null; vm.toast = null }; settle(500)
    }) { vm -> snes(vm) }
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneTourGame() = real("real_phone_tour_game", artLibrary { it.copy(controllerMode = 2) }) { vm -> vm.startTour(); vm.tourGo(3) }
    @Test fun realSetupAgain() = real("real_setup_again", library()) { vm -> vm.openSettingsPage(SettingsPages.SYSTEM); vm.runSetupAgain() }

    // ---- the accent Flare, with grey surfaces
    private fun flare(draw: ((Settings) -> Settings) -> Unit) = draw { it.copy(accent = app.hearth.home.ui.accentNames.indexOf("Flare")) }
    private fun flareHome(name: String, theme: ThemeMode) = flare { f -> real(name, library { f(it).copy(theme = theme) }) }
    private fun flareMenu(name: String, theme: ThemeMode) = flare { f -> real(name, library { f(it).copy(theme = theme) }) { vm -> app.hearth.home.InputBus.events.tryEmit(Pad.START) } }
    private fun flareQam(name: String, theme: ThemeMode) = flare { f -> menu(name, "quick", { f(it).copy(theme = theme) }) }
    private fun flareShowcase(name: String, theme: ThemeMode) = flare { f -> real(name, artLibrary { f(show(it)).copy(theme = theme) }, open = snes) }
    private fun flareGame(name: String, theme: ThemeMode) = flare { f -> real(name, artLibrary { f(show(it)).copy(theme = theme) }) { vm -> snes(vm); vm.open(Screen.Game("snes-2")) } }
    private fun flareNoArt(name: String, theme: ThemeMode) = flare { f -> real(name, library { f(show(it)).copy(theme = theme) }) { vm -> snes(vm); vm.open(Screen.Game("snes-2")) } }
    private fun flareGrid(name: String, theme: ThemeMode) = flare { f -> real(name, library { f(it).copy(theme = theme, gameGrid = true) }, open = snes) }
    private fun flareDialog(name: String, theme: ThemeMode) = flare { f -> real(name, library { f(it).copy(theme = theme) }) { vm -> vm.dialog = Dlg.Confirm("Remove SNES?", "Hearth forgets this platform, its covers and favorites. Your files are not touched.", yes = "Remove") {} } }
    private fun flarePower(name: String, theme: ThemeMode) = flare { f -> real(name, library { f(it).copy(theme = theme) }) { vm -> vm.dialog = Dlg.Confirm("Power off the device?", "Apps you have open will close.", true, red = true, yes = "Power off") {} } }
    private fun flareLook(name: String, theme: ThemeMode) = flare { f -> real(name, library { f(it).copy(theme = theme) }) { vm -> vm.openSettingsPage(SettingsPages.LOOK) } }
    @Test fun flareHomeDark() = flareHome("flare_home_dark", ThemeMode.DARK)
    @Test fun flareHomeLight() = flareHome("flare_home_light", ThemeMode.LIGHT)
    @Test fun flareHomeAmoled() = flareHome("flare_home_amoled", ThemeMode.AMOLED)
    @Test fun flareMenuDark() = flareMenu("flare_menu_dark", ThemeMode.DARK)
    @Test fun flareMenuLight() = flareMenu("flare_menu_light", ThemeMode.LIGHT)
    @Test fun flareMenuAmoled() = flareMenu("flare_menu_amoled", ThemeMode.AMOLED)
    @Test fun flareQamDark() = flareQam("flare_qam_dark", ThemeMode.DARK)
    @Test fun flareQamLight() = flareQam("flare_qam_light", ThemeMode.LIGHT)
    @Test fun flareQamAmoled() = flareQam("flare_qam_amoled", ThemeMode.AMOLED)
    @Test fun flareShowcaseDark() = flareShowcase("flare_showcase_dark", ThemeMode.DARK)
    @Test fun flareShowcaseLight() = flareShowcase("flare_showcase_light", ThemeMode.LIGHT)
    @Test fun flareShowcaseAmoled() = flareShowcase("flare_showcase_amoled", ThemeMode.AMOLED)
    @Test fun flareGameDark() = flareGame("flare_game_page_dark", ThemeMode.DARK)
    @Test fun flareGameLight() = flareGame("flare_game_page_light", ThemeMode.LIGHT)
    @Test fun flareGameAmoled() = flareGame("flare_game_page_amoled", ThemeMode.AMOLED)
    @Test fun flareNoArtDark() = flareNoArt("flare_game_page_no_art_dark", ThemeMode.DARK)
    @Test fun flareNoArtLight() = flareNoArt("flare_game_page_no_art_light", ThemeMode.LIGHT)
    @Test fun flareNoArtAmoled() = flareNoArt("flare_game_page_no_art_amoled", ThemeMode.AMOLED)
    @Test fun flareGridDark() = flareGrid("flare_grid_no_covers_dark", ThemeMode.DARK)
    @Test fun flareGridLight() = flareGrid("flare_grid_no_covers_light", ThemeMode.LIGHT)
    @Test fun flareGridAmoled() = flareGrid("flare_grid_no_covers_amoled", ThemeMode.AMOLED)
    @Test fun flareDialogDark() = flareDialog("flare_dialog_dark", ThemeMode.DARK)
    @Test fun flareDialogLight() = flareDialog("flare_dialog_light", ThemeMode.LIGHT)
    @Test fun flareDialogAmoled() = flareDialog("flare_dialog_amoled", ThemeMode.AMOLED)
    @Test fun flarePowerDark() = flarePower("flare_power_off_dark", ThemeMode.DARK)
    @Test fun flarePowerLight() = flarePower("flare_power_off_light", ThemeMode.LIGHT)
    @Test fun flarePowerAmoled() = flarePower("flare_power_off_amoled", ThemeMode.AMOLED)
    @Test fun flareLookDark() = flareLook("flare_settings_dark", ThemeMode.DARK)
    @Test fun flareLookLight() = flareLook("flare_settings_light", ThemeMode.LIGHT)
    @Test fun flareLookAmoled() = flareLook("flare_settings_amoled", ThemeMode.AMOLED)

    // ---- the view of the games
    private fun has(t: String) = androidx.compose.ui.test.hasText(t)
    private fun tagged() = rule.onAllNodes(androidx.compose.ui.test.SemanticsMatcher("a button") { n -> n.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsProperties.TestTag) { null }?.startsWith("button:") == true }).fetchSemanticsNodes()
    private fun focusedNode() = rule.onAllNodes(androidx.compose.ui.test.isFocused()).fetchSemanticsNodes().maxByOrNull { it.layoutInfo.let { l -> generateSequence(l) { p -> p.parentInfo }.count() } }
    private fun texts(n: androidx.compose.ui.semantics.SemanticsNode?) = n?.config?.getOrElseNullable(androidx.compose.ui.semantics.SemanticsProperties.Text) { null }?.map { it.text }.orEmpty()

    /** Settings first, View second with what is on now; what is only there in some cases comes last. "View" opens its window, and a choice there counts at once and is kept. */
    @Test fun realView() = real("real_view", artLibrary { it.copy(gameStyle = 1, gameGrid = true, rootGranted = true) }, open = snes, then = { vm, settle ->
        fun menu(): Dlg.Pick { app.hearth.home.InputBus.events.tryEmit(Pad.START); settle(500); return vm.dialog as Dlg.Pick }
        val m = menu()
        org.junit.Assert.assertEquals(listOf("Settings", "View", "Sort by", "Look for new games", "Platform settings", "Add platform", "Switch apps"), m.options) // the quick menu is turned off here, so "Switch apps" stays
        org.junit.Assert.assertEquals(listOf(null, "Showcase", "A to Z", null, null, null, null), m.values)
        org.junit.Assert.assertEquals(app.hearth.home.ui.firelight.FireView.Showcase.icon, m.icons!![1])
        for ((want, name) in listOf(3 to "Cards", 1 to "List", 0 to "Grid", 2 to "Showcase")) {
            if (vm.dialog == null) menu()
            press(down); settle(200); press(center); settle(700)
            val w = (vm.dialog as Dlg.View).choice
            org.junit.Assert.assertEquals(listOf("Grid", "List", "Showcase", "Cards"), w.views.map { it.title })
            for (v in w.views) org.junit.Assert.assertEquals(v.line, 1, shown(v.line))
            org.junit.Assert.assertEquals("no buttons", 0, shown("Close") + shown("Cancel") + shown("OK"))
            val now = w.views.indexOf(w.now)
            org.junit.Assert.assertTrue("the focus starts on the current one", w.now.title in texts(focusedNode()))
            // B and a tap beside it close it and change nothing
            val s = vm.data.value.settings
            rule.runOnUiThread { vm.back() }; settle(400); org.junit.Assert.assertNull(vm.dialog)
            menu(); press(down); settle(200); press(center); settle(700)
            rule.onRoot().performTouchInput { click(androidx.compose.ui.geometry.Offset(width * 0.04f, height * 0.5f)) }; settle(400); org.junit.Assert.assertNull("a tap beside it", vm.dialog)
            org.junit.Assert.assertEquals(s, vm.data.value.settings)
            menu(); press(down); settle(200); press(center); settle(700)
            val k = if (want > now) down else androidx.compose.ui.input.key.Key.DirectionUp
            repeat(kotlin.math.abs(want - now)) { press(k); settle(150) }
            press(center); settle(1200)
            org.junit.Assert.assertNull(vm.dialog)
            org.junit.Assert.assertEquals(name, app.hearth.home.ui.gameView(vm.data.value.settings).title)
            org.junit.Assert.assertNotNull("something has the focus in $name", focusedNode())
            org.junit.Assert.assertEquals("the same game", "snes-2", vm.focusMemory["snes"])
        }
        menu(); press(down); settle(200); press(center); settle(700)
    })
    @Test fun realViewMenu() = real("real_view_menu", artLibrary { it.copy(gameStyle = 1) }, open = snes, then = { _, settle -> app.hearth.home.InputBus.events.tryEmit(Pad.START); settle(500); press(down); settle(300) })
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneView() = real("real_phone_view", artLibrary { it.copy(controllerMode = 2, gameCards = true) }, open = snes, then = { vm, settle ->
        rule.runOnUiThread { app.hearth.home.ui.openViews(vm, app.hearth.home.ui.gameViews(vm)) }; settle(700)
    })
    /** The platforms and the apps know only two views, each their own. */
    @Test fun viewOfPlatformsAndApps() = real("real_view_apps", artLibrary { it.copy(gameStyle = 1) }, then = { vm, settle ->
        fun window(): app.hearth.home.ui.ViewChoice { app.hearth.home.InputBus.events.tryEmit(Pad.START); settle(500); val m = vm.dialog as Dlg.Pick; rule.runOnUiThread { vm.dialog = null; m.onPick(1) }; settle(500); org.junit.Assert.assertEquals("no words about games", 0, shown("Covers with their names")); return (vm.dialog as Dlg.View).choice }
        fun two(w: app.hearth.home.ui.ViewChoice, at: Int) { org.junit.Assert.assertEquals(listOf("Grid", "List"), w.views.map { it.title }); org.junit.Assert.assertEquals(at, w.views.indexOf(w.now)) }
        val before = vm.data.value.settings
        val p = window(); two(p, 0); rule.runOnUiThread { p.pick(p.views[1]); vm.dialog = null; vm.open(Screen.Apps) }; settle(900)
        val a = window(); two(a, 0); rule.runOnUiThread { a.pick(a.views[1]) }; settle(300)
        org.junit.Assert.assertEquals(before.copy(platformGrid = false, appsGrid = false), vm.data.value.settings)
    })
    /** The first group of Settings, Library. "Open game page first" is there while Showcase is on. */
    @Test fun realSetView() = real("real_set_view", library { it.copy(gameStyle = 1) }, then = { vm, settle ->
        org.junit.Assert.assertEquals(1, shown("Open game page first"))
        press(center); settle(600)
        org.junit.Assert.assertEquals(listOf("Grid", "List", "Showcase", "Cards"), (vm.dialog as Dlg.View).choice.views.map { it.title })
        press(androidx.compose.ui.input.key.Key.DirectionUp); settle(200); press(center); settle(700)
        org.junit.Assert.assertEquals(0, vm.data.value.settings.gameStyle); org.junit.Assert.assertEquals(0, shown("Open game page first"))
        org.junit.Assert.assertTrue("back on its row", "View" in texts(focusedNode()))
        rule.runOnUiThread { vm.settingsPage = SettingsPages.VIEWS }; settle(600)
        for (t in listOf("Game screen style", "Games", "Open game page first")) org.junit.Assert.assertEquals(t, 0, shown(t))
        repeat(12) { press(down); settle(80) }
        for (t in listOf("Platforms", "Apps")) org.junit.Assert.assertTrue(t, shown(t) >= 1)
        for (t in listOf("Game screen style", "Games", "Open game page first")) org.junit.Assert.assertEquals(t, 0, shown(t))
        rule.runOnUiThread { vm.settingsPage = SettingsPages.LIBRARY; vm.set { it.copy(gameStyle = 1) } }; settle(700)
    }) { vm -> vm.openSettingsPage(SettingsPages.LIBRARY) }

    /** Without a controller a finger finds "Menu" in the bar of every screen, in every shape, and nowhere a button "View". */
    private fun menuByTouch(name: String) = real(name, artLibrary { it.copy(controllerMode = 2) }, then = { vm, settle ->
        fun look(where: String) {
            settle(900)
            org.junit.Assert.assertEquals("$where: no View button", 0, rule.onAllNodes(has("View").and(androidx.compose.ui.test.hasClickAction())).fetchSemanticsNodes().size)
            // the kit also measures the hints that always stay, without placing them
            val menu = rule.onAllNodes(has("Menu"), useUnmergedTree = true).fetchSemanticsNodes().filter { it.layoutInfo.isPlaced }
            org.junit.Assert.assertEquals("$where: Menu is there", 1, menu.size)
            rule.onRoot().performTouchInput { click(menu[0].boundsInRoot.center) }; settle(600)
            org.junit.Assert.assertTrue("$where: Menu opens it: " + vm.dialog, (vm.dialog as? Dlg.Pick)?.let { it.menu && it.options.take(2) == listOf("Settings", "View") } == true)
            rule.runOnUiThread { vm.dialog = null }; settle(300)
        }
        look("the platforms")
        rule.runOnUiThread { vm.open(Screen.Apps) }; look("the apps")
        rule.runOnUiThread { vm.back(); snes(vm) }
        for (v in app.hearth.home.ui.firelight.FireView.values()) { rule.runOnUiThread { app.hearth.home.ui.gameViews(vm).pick(v) }; look(v.title) }
    })
    @Test fun menuByTouchWide() = menuByTouch("real_touch_wide")
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun menuByTouch43() = menuByTouch("real_touch_43")
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun menuByTouchPhone() = menuByTouch("real_touch_phone")
    @Test @Config(qualifiers = "w800dp-h360dp-land-mdpi") fun menuByTouchPhoneSideways() = menuByTouch("real_touch_phone_side")
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun menuByTouchSquare() = menuByTouch("real_touch_square")

    // ---- windows and the setup's buttons
    /** Every kind of window opens on the smallest screen, and every button in it has its full height and can be seen. A new kind of window fails this until it is listed. */
    private fun windows(name: String) {
        val base = java.io.File(org.robolectric.RuntimeEnvironment.getApplication().cacheDir, "windows").apply { deleteRecursively() }
        for (x in listOf("a", "b")) for (p in listOf("snes" to "sfc", "gba" to "gba", "nes" to "nes")) java.io.File(base, "$x/Hearth/Roms/${p.first}/g.${p.second}").apply { parentFile!!.mkdirs(); writeBytes(ByteArray(99)) }
        val old = Suite.storages
        Suite.storages = { listOf(Suite.Storage("primary", "Internal storage", java.io.File(base, "a")), Suite.Storage("1234-5678", "SD card", java.io.File(base, "b"))) }
        val emu = Catalog.emulators.first { Installer.sources[it.id]?.let { x -> x.repo != null && x.assetPrefix == null } == true }
        val repo = Installer.sources[emu.id]!!.repo!!
        Net.testOnline = true
        Net.testAnswer = { """[{"tag_name":"v1","assets":[${(1..9).joinToString(",") { i -> """{"name":"app-$i.apk","browser_download_url":"https://github.com/$repo/releases/download/v1/app-$i.apk","size":50000000}""" }}]}]""".toByteArray() }
        val long = "A sentence that goes on for a while, so the text of the window is longer than a small screen. ".repeat(14)
        try {
            real(name, artLibrary { it.copy(rootGranted = true) }.let { it.copy(systems = it.systems + it.systems.first().copy(id = "android", name = "Android", folder = "")) }, then = { vm, settle ->
                vm.testCandidates = { k -> hues.take(7).mapIndexed { i, _ -> CoverCandidate("file://$k$i", if (k == "cover") picture("k$i", 200, 300, hues[i]) else picture("w$i", 640, 360, hues[i]), "test") } }
                vm.update = newer.copy(notes = (1..14).joinToString("\n") { "- $long".take(150) }); vm.installed = "0.3.0-rc20"
                val g = vm.gameById("snes-2")!!
                val views = app.hearth.home.ui.gameViews(vm)
                val app = vm.apps.firstOrNull() ?: AppInfo("An app", "app.one")
                val all = listOf(
                    Dlg.GameMenu(g), Dlg.GamePart(Dlg.GameMenu(g), true), Dlg.GamePart(Dlg.GameMenu(g), false), Dlg.PlatformMenu("snes"), Dlg.Keys(), Dlg.NotifAccess, Dlg.FileAccess, Dlg.Cover(g), Dlg.AppMenu(app), Dlg.Confirm("Remove SNES?", long, yes = "Remove") {}, Dlg.Emulator("snes", null), Dlg.Emulator("snes", g.id), Dlg.AddSystem, Dlg.CreateFolder, Dlg.TwoFolders,
                    Dlg.ReplaceOptions, Dlg.ReplacePlatforms(2, false), Dlg.Slider("Background blur", 0, 30, 12, "") {}, Dlg.MatchSticks, Dlg.InstallEmulator(emu.id), Dlg.SetupSystem("snes"), Dlg.SetupSystem("android"),
                    Dlg.Text("Name of the game", "Chrono") {}, Dlg.Info("What happened", long), Dlg.About, Dlg.Licences(), Dlg.Update, Dlg.Changes, Dlg.View(views), Dlg.EmuDetail(emu.id), Dlg.AddPcGame, Dlg.AddApps, Dlg.LaunchMethod(null, "snes"), Dlg.LaunchMethod(g, "snes"),
                    Dlg.Pick("Sort games by", List(20) { "Entry $it" }, 4) {}, Dlg.Tour, Dlg.QamTour, Dlg.Tip(0), Dlg.Tip(1, "snes"), Dlg.LaunchHelp(g, long, "Standard"), Dlg.Work,
                )
                val kinds = Dlg::class.java.declaredClasses.filter { Dlg::class.java.isAssignableFrom(it) }.map { it.simpleName }.toSet()
                org.junit.Assert.assertEquals("windows this test does not know", emptySet<String>(), kinds - all.map { it.javaClass.simpleName }.toSet())
                val bad = mutableListOf<String>(); var seen = 0
                for (w in all) {
                    val what = w.javaClass.simpleName
                    rule.runOnUiThread { vm.dialog = null }; settle(200)
                    // the buttons of the page behind are its own
                    val behind = tagged().map { it.id }.toSet()
                    rule.runOnUiThread { vm.dialog = w }; settle(700)
                    if (w is Dlg.InstallEmulator || w is Dlg.TwoFolders) repeat(20) { Thread.sleep(20); settle(30) }
                    if (vm.dialog != w) bad += "$what did not stay open: " + vm.dialog
                    val screen = rule.onRoot().fetchSemanticsNode().size
                    for (n in tagged()) {
                        val tag = n.config[androidx.compose.ui.semantics.SemanticsProperties.TestTag]
                        val want = tag.split(':')[1].toInt() * n.layoutInfo.density.density
                        val t = "$what: ${texts(n)} is ${n.size.height} of ${want.toInt()} high"
                        seen++
                        if (n.size.height < want - 1.5f) bad += t
                        // these fill the screen: pages with a header, no windows
                        if (w !is Dlg.Text && w !is Dlg.AddPcGame && n.id !in behind && tag.endsWith(":glass")) bad += "$what: ${texts(n)} has the glass look"
                        // one in a list may be scrolled away, the others are all to be seen
                        val inList = generateSequence(n.parent) { it.parent }.any { androidx.compose.ui.semantics.SemanticsProperties.VerticalScrollAxisRange in it.config }
                        val b = n.boundsInRoot
                        if (!inList && (b.height < want - 1.5f || b.bottom > screen.height + 1f || b.top < -1f)) bad += "$t, and can be seen from ${b.top} to ${b.bottom}"
                    }
                    // what gives way still shows a row
                    for (n in rule.onAllNodes(androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsProperties.VerticalScrollAxisRange)).fetchSemanticsNodes())
                        if (n.config[androidx.compose.ui.semantics.SemanticsProperties.VerticalScrollAxisRange].maxValue() > 0f && n.size.height < 48 * n.layoutInfo.density.density) bad += "$what: its list is only ${n.size.height} high"
                }
                org.junit.Assert.assertTrue("only $seen buttons were seen", seen > 60)
                org.junit.Assert.assertEquals("squashed", "", bad.distinct().joinToString("\n"))
                rule.runOnUiThread { vm.dialog = Dlg.LaunchMethod(null, "snes") }; settle(700)
            })
        } finally { Suite.storages = old; Net.testAnswer = null; Net.testOnline = null }
    }
    @Test @Config(qualifiers = "w800dp-h360dp-land-mdpi") fun windowsKeepTheirButtons() = windows("real_small_window")
    @Test @Config(qualifiers = "w360dp-h640dp-port-mdpi") fun windowsKeepTheirButtonsUpright() = windows("real_small_window_upright")

    /** The windows of rc30 in every shape, each with the focus where it starts. */
    private fun window(name: String, kind: String, pad: Int) {
        val emu = Catalog.emulators.first { Installer.sources[it.id]?.let { x -> x.repo != null && x.assetPrefix == null } == true }
        Net.testOnline = true
        if (kind == "NoAnswer") Net.testAnswer = { throw java.io.IOException("Unable to resolve host api.github.com") }
        try {
            real(name, library { it.copy(controllerMode = pad) }, then = { vm, settle ->
                val words = when (kind) { "Allow" -> { vm.mayInstall = { false }; vm.update = newer; rule.runOnUiThread { vm.installUpdate() }; "Continue" }; else -> "" }
                if (kind != "Allow") rule.runOnUiThread {
                    vm.dialog = when (kind) {
                        "AddApps" -> Dlg.AddApps
                        "Replace" -> Dlg.ReplacePlatforms(2, false)
                        "Emulator" -> Dlg.Emulator("snes", null)
                        "Details" -> Dlg.EmuDetail(emu.id)
                        "NoAnswer" -> Dlg.InstallEmulator(emu.id)
                        else -> Dlg.Confirm("Update without a backup?", "Hearth makes a backup before every update, but this one could not be saved. Check file access and free space.", danger = false, careful = true, yes = "Update anyway", no = "Not now") {}
                    }
                }
                settle(900)
                // the window has asked Android for its apps by now, and here there are none
                if (kind == "AddApps") {
                    for (i in 1..20) { Thread.sleep(20); settle(50) }
                    org.junit.Assert.assertEquals("nothing to add: only Close, on the button and in the hint", listOf(if (pad == 1) 2 else 1, 0, 0), listOf("Close", "Cancel", "Done").map { shown(it) })
                    rule.runOnUiThread { vm.apps = listOf("Calendar", "Camera", "Chrome", "Clock", "Discord").map { AppInfo(it, "sample." + it.lowercase()) } }; settle(600)
                }
                if (kind == "NoAnswer") { for (i in 1..60) { if (shown("Try again") > 0) break; Thread.sleep(30); settle(50) }; org.junit.Assert.assertEquals("the raw error waits behind Details", 0, shown("Unable to resolve host api.github.com")); org.junit.Assert.assertEquals(1, shown("Details")) }
                if (pad == 1) when (kind) {
                    "AddApps" -> { press(enter); settle(300); org.junit.Assert.assertEquals(1, shown("1 selected")) }
                    // the first row is "Select all"
                    "Replace" -> { press(down); settle(200); press(enter); settle(300); org.junit.Assert.assertEquals(1, shown("1 selected")) }
                    "Details" -> org.junit.Assert.assertTrue("" + texts(focusedNode()), texts(focusedNode()).any { it == "Install" || it == "Google Play" })
                    "NoBackup" -> org.junit.Assert.assertEquals(listOf("Not now"), texts(focusedNode()))
                    "Allow" -> org.junit.Assert.assertEquals(1, shown(words))
                    "Emulator" -> org.junit.Assert.assertEquals("no Close any more", 0, shown("Close"))
                }
            })
        } finally { Net.testAnswer = null; Net.testOnline = null }
    }
    @Test fun windowAddApps() = window("real_window_add_apps", "AddApps", 1)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun windowAddApps43() = window("real_window_add_apps_43", "AddApps", 1)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun windowAddAppsSquare() = window("real_window_add_apps_square", "AddApps", 1)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun windowAddAppsPhone() = window("real_window_add_apps_phone", "AddApps", 2)
    @Test fun windowReplace() = window("real_window_replace_platforms", "Replace", 1)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun windowReplace43() = window("real_window_replace_platforms_43", "Replace", 1)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun windowReplaceSquare() = window("real_window_replace_platforms_square", "Replace", 1)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun windowReplacePhone() = window("real_window_replace_platforms_phone", "Replace", 2)
    @Test fun windowEmulator() = window("real_window_emulator", "Emulator", 1)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun windowEmulator43() = window("real_window_emulator_43", "Emulator", 1)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun windowEmulatorSquare() = window("real_window_emulator_square", "Emulator", 1)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun windowEmulatorPhone() = window("real_window_emulator_phone", "Emulator", 2)
    @Test fun windowDetails() = window("real_window_emulator_details", "Details", 1)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun windowDetails43() = window("real_window_emulator_details_43", "Details", 1)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun windowDetailsSquare() = window("real_window_emulator_details_square", "Details", 1)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun windowDetailsPhone() = window("real_window_emulator_details_phone", "Details", 2)
    @Test fun windowNoAnswer() = window("real_window_install_failed", "NoAnswer", 1)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun windowNoAnswer43() = window("real_window_install_failed_43", "NoAnswer", 1)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun windowNoAnswerSquare() = window("real_window_install_failed_square", "NoAnswer", 1)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun windowNoAnswerPhone() = window("real_window_install_failed_phone", "NoAnswer", 2)
    @Test fun windowAllow() = window("real_window_allow_install", "Allow", 1)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun windowAllow43() = window("real_window_allow_install_43", "Allow", 1)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun windowAllowSquare() = window("real_window_allow_install_square", "Allow", 1)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun windowAllowPhone() = window("real_window_allow_install_phone", "Allow", 2)
    @Test fun windowNoBackup() = window("real_window_no_backup", "NoBackup", 1)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun windowNoBackup43() = window("real_window_no_backup_43", "NoBackup", 1)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun windowNoBackupSquare() = window("real_window_no_backup_square", "NoBackup", 1)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun windowNoBackupPhone() = window("real_window_no_backup_phone", "NoBackup", 2)

    /** In every step down leads from what it holds to its buttons, and up back. They stand in the same row each time, the main one at the right. */
    @Test fun setupButtons() = setupLine("real_setup_line")
    @Test @Config(qualifiers = "w800dp-h360dp-land-mdpi") fun setupButtonsSmall() = setupLine("real_setup_line_small")
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun setupButtons43() = setupLine("real_setup_line_43")
    /** The setup has no hints. A controller's first press moves nothing: only the key that goes back comes into "Back". */
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun setupButtons43ByTouch() = real("real_setup_43_touch", library { it.copy(firstRunDone = false, firstRunStep = 4, controllerMode = 2) }, then = { vm, settle ->
        val root = rule.onRoot().fetchSemanticsNode()
        fun places() = tagged().map { it.boundsInRoot }
        val touch = places(); org.junit.Assert.assertEquals(2, touch.size)
        org.junit.Assert.assertEquals("equally wide", touch[0].width, touch[1].width, 1.5f)
        val key = { shot: String -> rule.onRoot().captureRoboImage("build/tmp-$shot.png"); android.graphics.BitmapFactory.decodeFile("build/tmp-$shot.png").let { b -> touch[0].let { t -> (t.left.toInt()..t.right.toInt()).sumOf { x -> android.graphics.Color.red(b.getPixel(x.coerceIn(0, root.size.width - 1), t.center.y.toInt())) } } } }
        val without = key("touch")
        rule.runOnUiThread { vm.set { it.copy(controllerMode = 1) } }; settle(600)
        org.junit.Assert.assertEquals("no hints", emptyList<String>(), hintsShown("Select")); org.junit.Assert.assertEquals(touch, places())
        org.junit.Assert.assertTrue("the key stands in Back", key("pad") > without + 1000)
        rule.runOnUiThread { vm.set { it.copy(controllerMode = 2) } }; settle(600)
        org.junit.Assert.assertEquals(touch, places())
    })

    /**
     * A phone held upright, as narrow as they come: in every step no word is cut and the buttons stand in the last line; a controller's first press, Android's own
     * bar and an open keyboard move the line as a whole, and the focus stays on its button. The picture is the last step with its three buttons.
     */
    private fun setupNarrowPhone(name: String) = real(name, setupData(0) { it.copy(controllerMode = 2) }, then = { vm, settle ->
        val view = (rule.onRoot().fetchSemanticsNode().root as androidx.compose.ui.node.RootForTest as androidx.compose.ui.platform.ViewRootForTest).view
        fun height() = rule.onRoot().fetchSemanticsNode().size.height
        fun buttons() = tagged().filter { it.layoutInfo.isPlaced }
        fun whole(what: String) {
            for (n in rule.onAllNodes(androidx.compose.ui.test.SemanticsMatcher("a text") { androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult in it.config }, useUnmergedTree = true).fetchSemanticsNodes()) {
                // not the clock and the battery beside the camera, which are the kit's
                if (!n.layoutInfo.isPlaced || n.boundsInRoot.bottom < 40) continue
                val out = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
                n.config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult].action!!(out)
                for (t in out) org.junit.Assert.assertFalse("$what: ${texts(n)} is cut", t.multiParagraph.height - t.size.height > 4f || (0 until t.lineCount).any { t.isLineEllipsized(it) || t.getLineRight(it) - t.getLineLeft(it) > t.size.width + 1f })
            }
            val w = rule.onRoot().fetchSemanticsNode().size.width
            for (n in buttons()) org.junit.Assert.assertTrue("$what: ${texts(n)} ${n.boundsInRoot} of $w", n.boundsInRoot.left >= 0 && n.boundsInRoot.right <= w && n.boundsInRoot.width >= n.size.width - 1 && n.boundsInRoot.height >= n.size.height - 1)
        }
        fun insets(bar: Int, keys: Int) {
            val i = androidx.core.view.WindowInsetsCompat.Builder()
                .setInsets(androidx.core.view.WindowInsetsCompat.Type.navigationBars(), androidx.core.graphics.Insets.of(0, 0, 0, bar)).setVisible(androidx.core.view.WindowInsetsCompat.Type.navigationBars(), bar > 0)
                .setInsets(androidx.core.view.WindowInsetsCompat.Type.ime(), androidx.core.graphics.Insets.of(0, 0, 0, keys)).setVisible(androidx.core.view.WindowInsetsCompat.Type.ime(), keys > 0).build()
            rule.runOnUiThread { androidx.core.view.ViewCompat.dispatchApplyWindowInsets(view.parent as android.view.View, i) }; settle(600)
        }
        for (pad in listOf(2, 1)) for (st in 0..5) {
            rule.runOnUiThread { vm.set { it.copy(controllerMode = pad) }; vm.firstRunStep = st }; settle(900)
            val den = buttons()[0].layoutInfo.density.density
            org.junit.Assert.assertEquals("step $st", if (st == 0) 1 else if (st == 5) 3 else 2, buttons().size)
            whole("step $st, mode $pad")
            // one row 16 above the edge; of three buttons the middle one may stand above the other two
            val low = buttons().filter { it.boundsInRoot.bottom > height() - 17 * den }
            org.junit.Assert.assertTrue("step $st: ${low.size} in the last line", low.size == buttons().size || (st == 5 && low.size == 2))
            for (n in buttons()) org.junit.Assert.assertTrue("step $st: ${n.boundsInRoot} of ${height()}", n.boundsInRoot.bottom <= height() - 15 * den && n.boundsInRoot.height >= 56 * den - 1.5f)
            org.junit.Assert.assertEquals("step $st: as wide as the screen but 16 at each side", rule.onRoot().fetchSemanticsNode().size.width - 32 * den, low.maxOf { it.boundsInRoot.right } - low.minOf { it.boundsInRoot.left }, 2f)
        }
        // the last step: onto a button, then the bar, the keyboard, both and nothing again
        repeat(8) { press(down); settle(80) }
        val on = texts(focusedNode()); org.junit.Assert.assertTrue("on a button: $on", on.any { it in listOf("Back", "Start Hearth", "Use as home app") })
        val free = buttons().map { it.boundsInRoot }
        for ((bar, keys) in listOf(48 to 0, 0 to 260, 48 to 260, 0 to 0)) {
            insets(bar, keys); val up = maxOf(bar, keys)
            org.junit.Assert.assertEquals("bar $bar, keyboard $keys", free.map { it.translate(0f, -up.toFloat()) }, buttons().map { it.boundsInRoot })
            whole("bar $bar, keyboard $keys"); org.junit.Assert.assertEquals("the focus stays", on, texts(focusedNode()))
        }
        rule.runOnUiThread { vm.set { it.copy(controllerMode = 2) } }; settle(600); org.junit.Assert.assertEquals("without hints", free, buttons().map { it.boundsInRoot })
        rule.runOnUiThread { vm.set { it.copy(controllerMode = 1) } }; settle(600); org.junit.Assert.assertEquals("and with", on, texts(focusedNode()))
    })
    @Test @Config(qualifiers = "w360dp-h640dp-port-mdpi") fun setupPhone360() = setupNarrowPhone("real_phone360_setup_done")
    @Test @Config(qualifiers = "w411dp-h891dp-port-mdpi") fun setupPhone411() = setupNarrowPhone("real_phone411_setup_done")

    // ---- held upright on a phone with a real camera
    /** Android itself reports a camera of 52 by 60 in the top edge, in the middle: the strip is as high as it, and the header follows right below. */
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun realPhoneCutout() = real("real_phone_cutout", artLibrary { it.copy(controllerMode = 2) }, open = snes, then = { _, settle ->
        val view = (rule.onRoot().fetchSemanticsNode().root as androidx.compose.ui.node.RootForTest as androidx.compose.ui.platform.ViewRootForTest).view
        fun back() = rule.onAllNodes(androidx.compose.ui.test.SemanticsMatcher("a button of 44") { it.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsProperties.TestTag) { null }?.startsWith("button:44") == true }).fetchSemanticsNodes().minByOrNull { it.boundsInRoot.top }!!.let { it.boundsInRoot.top to it.layoutInfo.density.density }
        val (before, den) = back()
        rule.runOnUiThread {
            val hole = android.view.DisplayCutout(android.graphics.Insets.of(0, 60, 0, 0), null, android.graphics.Rect(262, 0, 314, 60), null, null)
            val root = org.robolectric.util.ReflectionHelpers.callInstanceMethod<Any>(view, "getViewRootImpl")
            val state = org.robolectric.util.ReflectionHelpers.callInstanceMethod<Any>(org.robolectric.util.ReflectionHelpers.callInstanceMethod<Any>(root, "getInsetsController"), "getState")
            org.robolectric.util.ReflectionHelpers.callInstanceMethod<Any>(state, "setDisplayCutout", org.robolectric.util.ReflectionHelpers.ClassParameter.from(android.view.DisplayCutout::class.java, hole))
            org.robolectric.util.ReflectionHelpers.setField(root, "mLastWindowInsets", null)
            androidx.core.view.ViewCompat.dispatchApplyWindowInsets(view.parent as android.view.View, androidx.core.view.WindowInsetsCompat.toWindowInsetsCompat(
                // a device names the camera's room as insets too
                android.view.WindowInsets.Builder(view.rootWindowInsets).setInsets(android.view.WindowInsets.Type.displayCutout(), android.graphics.Insets.of(0, 60, 0, 0)).setDisplayCutout(hole).build(),
            ))
        }
        settle(900)
        org.junit.Assert.assertEquals("Android reports it", 60, view.rootWindowInsets.displayCutout!!.safeInsetTop)
        org.junit.Assert.assertEquals("the strip grew from 24 to the camera's height, and nothing more", 60 - 24 * den, back().first - before, 1.5f)
    })

    // ---- the hints of a window, and how high a hint can be tapped
    private val pageWords = arrayOf("Play", "Options", "Favorite", "Platforms", "Menu", "Tab", "Page")
    /** A tap at the very top of the bar, over the middle of a hint. */
    private fun tapAbove(word: String, settle: (Long) -> Unit) {
        val root = rule.onRoot().fetchSemanticsNode(); val den = tagged().firstOrNull()?.layoutInfo?.density?.density ?: root.layoutInfo.density.density
        val at = rule.onAllNodes(has(word), useUnmergedTree = true).fetchSemanticsNodes().filter { it.layoutInfo.isPlaced && it.boundsInRoot.top > root.size.height * 0.88f }.maxByOrNull { it.boundsInRoot.left }!!.boundsInRoot
        rule.onRoot().performTouchInput { click(Offset(at.center.x, root.size.height - 54 * den)) }; settle(700)
    }
    private fun covered(vm: AppViewModel) = app.hearth.home.ui.ownBar(vm)
    private fun windowBar(name: String, change: (Settings) -> Settings = { it }) = real(name, artLibrary { change(it.copy(controllerMode = 1)) }, open = snes, then = { vm, settle ->
        org.junit.Assert.assertTrue("the page's own first", "Play" in hintsShown(*pageWords)); org.junit.Assert.assertFalse(covered(vm))
        // Close is the only button
        for (w in listOf(Dlg.Info("What happened", "A sentence."), Dlg.About)) {
            rule.runOnUiThread { vm.dialog = w }; settle(700)
            org.junit.Assert.assertTrue(covered(vm)); org.junit.Assert.assertEquals(listOf("Close"), hintsShown("Close", "Select", "Back"))
            tapAbove("Close", settle); org.junit.Assert.assertNull("A Close closes it", vm.dialog)
        }
        // the others
        for (w in listOf(Dlg.Confirm("Remove SNES?", "The games stay.", yes = "Remove") {}, Dlg.Pick("Sort games by", listOf("Name", "Last played"), 0) {}, Dlg.Slider("Background blur", 0, 30, 12, "") {})) {
            rule.runOnUiThread { vm.dialog = w }; settle(900)
            org.junit.Assert.assertTrue(covered(vm)); org.junit.Assert.assertEquals("" + w.javaClass.simpleName, if (w is Dlg.Slider) listOf("Change", "Done", "Cancel") else listOf("Select", "Back"), hintsShown("Select", "Back", "Change", "Done", "Cancel"))
            tapAbove(if (w is Dlg.Slider) "Cancel" else "Back", settle); org.junit.Assert.assertNull("B closes it", vm.dialog)
        }
        // the Start menu and the menu on X leave the bar as it is, and a page has a bar of its own
        for (w in listOf(Dlg.GameMenu(vm.gameById("snes-2")!!), Dlg.Pick("Menu", listOf("One"), -1, menu = true) {}, Dlg.Text("Name", "") {}, Dlg.Licences(), Dlg.Tour)) { rule.runOnUiThread { vm.dialog = w }; org.junit.Assert.assertFalse("" + w.javaClass.simpleName, covered(vm)); rule.runOnUiThread { vm.dialog = null }; settle(300) }
        rule.runOnUiThread { vm.dialog = Dlg.Confirm("Remove SNES?", "The games stay in their folder.", yes = "Remove") {} }; settle(900)
    })
    @Test fun windowHintsInTheBar() = windowBar("real_window_hints")
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun windowHintsInTheBar43() = windowBar("real_window_hints_43")
    @Test fun windowHintsLight() = windowBar("real_window_hints_light") { it.copy(theme = ThemeMode.LIGHT) }
    /** Over the quick menu they stand where its own were. */
    @Test fun windowHintsInTheQuickMenu() = real("real_window_hints_qam", artLibrary { it.copy(controllerMode = 1) }, then = { vm, settle ->
        rule.runOnUiThread { vm.dialog = Dlg.Confirm("Restart the device?", "Apps that are open are closed.", yes = "Reboot") {} }; settle(900)
        org.junit.Assert.assertEquals(listOf("Select", "Back"), hintsShown("Select", "Back"))
    }) { vm -> snes(vm); vm.qamTab = "quick"; vm.qam = true }
    /** Without hints, and in the setup, a window has none either. */
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun phoneWindowWithoutHints() = real("real_phone_window", artLibrary { it.copy(controllerMode = 2) }, open = snes, then = { vm, settle ->
        rule.runOnUiThread { vm.dialog = Dlg.Confirm("Remove SNES?", "The games stay in their folder.", yes = "Remove") {} }; settle(900); org.junit.Assert.assertEquals(emptyList<String>(), hintsShown("Select", "Back"))
    })
    @Test fun setupWindowWithoutHints() = real("real_setup_window", setupData(1) { it.copy(controllerMode = 1) }, then = { vm, settle ->
        rule.runOnUiThread { vm.dialog = Dlg.Confirm("Restore this backup?", "Your current platforms, favorites and settings are replaced.", yes = "Restore") {} }; settle(900); org.junit.Assert.assertFalse(covered(vm)); org.junit.Assert.assertEquals(emptyList<String>(), hintsShown("Select"))
    })
    /** A tap at the upper edge of the bar counts for each hint, for L1 and R1 one by one. */
    @Test fun hintsAreAsHighAsTheBar() = real("real_hints_tapped", artLibrary { it.copy(controllerMode = 1, gameStyle = 0) }, open = snes, then = { vm, settle ->
        val got = mutableListOf<Pad>()
        val job = with(kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined)) { this.launch { app.hearth.home.InputBus.events.collect { got += it } } }
        try {
            tapAbove("Favorite", settle); org.junit.Assert.assertEquals(listOf(Pad.Y), got.toList())
            tapAbove("Options", settle); org.junit.Assert.assertEquals(listOf(Pad.Y, Pad.X), got.toList())
            rule.runOnUiThread { vm.dialog = null }; settle(500)
            rule.runOnUiThread { vm.openSettingsPage(SettingsPages.LIBRARY) }; settle(900); got.clear()
            val root = rule.onRoot().fetchSemanticsNode().size
            for ((k, p) in listOf("L1" to Pad.L1, "R1" to Pad.R1)) {
                val b = rule.onAllNodes(has(k), useUnmergedTree = true).fetchSemanticsNodes().filter { it.layoutInfo.isPlaced && it.boundsInRoot.top > root.height * 0.88f }
                val at = b.first().boundsInRoot; val den = tagged()[0].layoutInfo.density.density
                rule.onRoot().performTouchInput { click(Offset(at.center.x, root.height - 54 * den)) }; settle(500)
                org.junit.Assert.assertEquals(k, p, got.lastOrNull())
            }
        } finally { job.cancel() }
    })

    // ---- a tap on the hint "A"
    /** What Android does when a finger touches the screen: nothing has the focus any more. */
    private fun finger(settle: (Long) -> Unit) {
        val view = (rule.onRoot().fetchSemanticsNode().root as androidx.compose.ui.node.RootForTest as androidx.compose.ui.platform.ViewRootForTest).view
        val modes = org.robolectric.util.ReflectionHelpers.callInstanceMethod<Any>(view, "getInputModeManager")
        rule.runOnUiThread { modes.javaClass.methods.first { it.name.startsWith("setInputMode") }.apply { isAccessible = true }.invoke(modes, 1) }; settle(300)
        org.junit.Assert.assertNull("by touch nothing has the focus", focusedNode())
    }
    /** It presses the item that had the focus last, on the page the hint belongs to. */
    @Test fun hintAPressesTheLastItem() = real("real_hint_a", artLibrary { it.copy(controllerMode = 1, platformGrid = false) }, then = { vm, settle ->
        press(down); settle(200)
        val on = texts(focusedNode()).first(); finger(settle); tapAbove("Open", settle)
        val at = vm.current as Screen.Games
        org.junit.Assert.assertTrue("$on: $at", at.systemId.startsWith("__") || on.startsWith(vm.systemCfg(at.systemId)!!.name))
        // a new page, and nothing on it had the focus: the item of the page before is gone
        val dlg = vm.dialog; rule.runOnUiThread { vm.goHome(); vm.openSettingsPage(SettingsPages.SYSTEM) }; settle(900)
        val page = vm.current; if (focusedNode() == null) { tapAbove("Select", settle); org.junit.Assert.assertEquals(dlg, vm.dialog); org.junit.Assert.assertEquals(page, vm.current) }
    })
    /** In a window it presses the window's button, never what lies on the page behind it. */
    @Test fun hintAInAWindow() = real("real_hint_a_window", artLibrary { it.copy(controllerMode = 1) }, open = snes, then = { vm, settle ->
        finger(settle)
        var yes = 0
        rule.runOnUiThread { vm.dialog = Dlg.Confirm("Remove SNES?", "The games stay.", yes = "Remove") { yes++ } }; settle(2500)
        val inside = focusedNode() != null
        tapAbove("Select", settle); org.junit.Assert.assertNull("nothing on the page behind started", vm.launching); org.junit.Assert.assertEquals("no yes by itself", 0, yes)
        if (!inside) org.junit.Assert.assertTrue("nothing had the focus here, so nothing happens", vm.dialog is Dlg.Confirm)
        rule.runOnUiThread { vm.dialog = null }; settle(600)
        // with a controller: the button that had it last
        rule.runOnUiThread { val v = (rule.onRoot().fetchSemanticsNode().root as androidx.compose.ui.platform.ViewRootForTest).view; val m = org.robolectric.util.ReflectionHelpers.callInstanceMethod<Any>(v, "getInputModeManager"); m.javaClass.methods.first { it.name.startsWith("setInputMode") }.apply { isAccessible = true }.invoke(m, 2) }; settle(300)
        rule.runOnUiThread { vm.dialog = Dlg.Confirm("Remove SNES?", "The games stay.", yes = "Remove") { yes++ } }; settle(900)
        press(androidx.compose.ui.input.key.Key.DirectionRight); settle(300); val word = texts(focusedNode())
        finger(settle); tapAbove("Select", settle)
        org.junit.Assert.assertNull(vm.dialog); org.junit.Assert.assertEquals("$word", if ("Cancel" in word) 0 else 1, yes)
    })
    /** Only on its own layer, and never after it is gone. */
    @Test fun theLastItemOnlyWhileItIsThere() {
        val f = app.hearth.home.ui.LastFocus; val item = Any(); val page = Any(); var n = 0
        f.remember(item, page) { n++ }
        org.junit.Assert.assertFalse("from a window", f.press(Any())); org.junit.Assert.assertTrue(f.press(page)); org.junit.Assert.assertEquals(1, n)
        f.forget(Any()); org.junit.Assert.assertTrue(f.press(page)); f.forget(item); org.junit.Assert.assertFalse("gone", f.press(page)); org.junit.Assert.assertEquals(2, n)
    }

    // ---- every action can be reached
    /** One action of the menus: where one is when one wants it, and the names its row may have. [menu]: only in the edition with the quick menu, and only while it is on. */
    private class Act(val name: String, val at: String, vararg val rows: String, val menu: Boolean = false)
    /** Every action the menus of 0.3.0-rc28 had. A row may move or get another name, but none may be missing. */
    private val everyAction = listOf(
        // the Start menu, and the tabs "This game" and "Shortcuts" of the quick menu
        Act("Settings", "home", "Settings"), Act("Settings", "platform", "Settings"), Act("View", "home", "View"), Act("View", "platform", "View"), Act("View", "apps", "View"),
        Act("Look for new games, everywhere", "home", "Look for new games", menu = true), Act("Look for new games, everywhere", "settings", "Look for new games"),
        Act("Order of platforms", "home", "Reorder"), Act("Order of platforms", "settings", "Order of platforms"),
        Act("Add platform", "home", "Add platform"), Act("Add platform", "platform", "Add platform"),
        Act("Look for new games, one platform", "platform", "Look for new games"), Act("Platform settings", "platform", "Platform settings"), Act("Platform settings", "android", "Platform settings"),
        Act("Add game", "pc", "Add game"), Act("Add apps", "android", "Add apps"),
        Act("Switch apps", "home", "Switch apps", "Running apps"), Act("Switch apps", "platform", "Switch apps", "Running apps"),
        Act("Android settings", "home", "Android settings", menu = true), Act("Reboot", "home", "Reboot", menu = true), Act("Power off", "home", "Power off", menu = true),
        // the options of a game, in a list and on its page
        *listOf("game", "page").flatMap { at -> listOf(
            Act("Play", at, "Play"), Act("Read the description", at, "Read the description", "Description"), Act("Change artwork", at, "Change artwork"), Act("Download again", at, "Download again"),
            Act("Favorite", at, "Favorite", "Add to favorites", "Remove from favorites"), Act("Change name", at, "Change name"), Act("Reset times played", at, "Reset times played"),
            Act("Launch method", at, "Launch method"), Act("Emulator", at, "Emulator"), Act("Hide this game", at, "Hide this game"),
        ) }.toTypedArray(),
        Act("Pin a launch shortcut", "shortcut", "Pin a launch shortcut"), Act("Show again", "hidden", "Show again"),
        Act("Remove from Android", "androidGame", "Remove from Android"), Act("Favorite", "androidGame", "Favorite", "Add to favorites"), Act("Download again", "androidGame", "Download again"), Act("Change name", "androidGame", "Change name"),
        Act("Open", "app", "Open"), Act("Uninstall", "app", "Uninstall"), Act("App info", "app", "App info"),
        // the other tabs of the quick menu
        *listOf("Brightness", "Volume", "Wi-Fi", "Bluetooth", "Do not disturb", "Rotation lock", "Copy launch log", "Close all", "Refresh").map { Act(it, "home", it, menu = true) }.toTypedArray(),
        Act("Theme", "home", "Theme", menu = true), Act("Keep awake", "home", "Keep awake", menu = true),
        Act("Clear all, activity", "home", "Clear all", menu = true), Act("Notification access, step 1", "home", "Allow restricted settings", menu = true), Act("Notification access, step 2", "home", "Turn on Hearth", menu = true),
        // rows of the settings
        *listOf("Sort by|Sort games by", "Show Favorites", "Show Recent", "Get missing artwork", "Get missing details", "Copy launch log", "Root access", "Games folder", "Clean up game names", "Reset times played", "SteamGridDB key", "TheGamesDB key",
            "IGDB client id", "IGDB client secret", "ScreenScraper developer id", "ScreenScraper developer password", "ScreenScraper user name", "ScreenScraper password", "Start screen", "Learn the confirm button").map { Act(it, "settings", *it.split("|").toTypedArray()) }.toTypedArray(),
    )
    /** The rows that only open more rows. */
    private val opensMore = listOf("How it plays", "Artwork and details", "Accounts and keys", "Notification access")

    /** [pad] with a controller: each row has to get the focus. Else by touch: each row has to come into view. [quick]: null is the edition without the quick menu, false is turned off. */
    private fun everythingInReach(name: String, pad: Boolean, quick: Boolean?) {
        val base = artLibrary { quick(it).copy(controllerMode = if (pad) 1 else 2, rootGranted = true, perGameEmulator = true, qam = quick == true, gamePageFirst = true) }
        val pkg = org.robolectric.RuntimeEnvironment.getApplication().packageName
        val data = base.copy(
            systems = base.systems + listOf(SystemCfg("pc", "PC", "/roms/pc", listOf("pcgame"), "sample"), SystemCfg("android", "Android", "", emptyList(), ""), SystemCfg("pinned", "Pinned", "/roms/pinned", listOf("zip"), "learned")),
            games = base.games + ("pc" to listOf(GameEntry("pc-0", "pc", "Moss and Lantern", "/roms/pc/0.pcgame"))) + ("android" to listOf(GameEntry("android-0", "android", "Star Courier", "manual:android", extra = pkg))) +
                ("pinned" to listOf(GameEntry("pinned-0", "pinned", "Neon Harbor", "/roms/pinned/0.zip"))),
            meta = base.meta + ("snes-3" to base.meta["snes-3"]!!.copy(hidden = true)),
            customEmulators = base.customEmulators + sampleEmulator().copy(id = "learned", name = "Learned", kind = app.hearth.home.LaunchKind.LEARNED),
        )
        val seen = sortedMapOf<String, MutableSet<String>>(); val trail = mutableListOf<String>()
        real(name, data, qam = quick != null, rows = quick != null, then = { vm, settle ->
            fun note(at: String, words: Collection<String>) { seen.getOrPut(at) { mutableSetOf() } += words }
            val size = rule.onRoot().fetchSemanticsNode().size
            fun inView() = rule.onAllNodes(androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsProperties.Text), useUnmergedTree = true).fetchSemanticsNodes()
                .filter { it.layoutInfo.isPlaced && it.boundsInRoot.height > 2 && it.boundsInRoot.width > 2 }
            fun words() = inView().flatMap { texts(it) }.toSet()
            /** The list on top is moved on until nothing new comes. */
            fun scrolling(at: String, more: () -> Unit) {
                more()
                val list = rule.onAllNodes(androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsProperties.VerticalScrollAxisRange)).fetchSemanticsNodes().lastOrNull() ?: return
                val by = list.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsActions.ScrollBy) { null }?.action ?: return
                repeat(30) {
                    val r = list.config[androidx.compose.ui.semantics.SemanticsProperties.VerticalScrollAxisRange]
                    if (r.value() >= r.maxValue()) return
                    rule.runOnUiThread { by(0f, size.height * 0.25f) }; settle(150); more()
                }
            }
            /** With the D-pad: up to the first row, then down to the last, and to the right of a tile. */
            fun walk(at: String, way: androidx.compose.ui.input.key.Key = down) {
                val tab = vm.qamTab
                fun here() = texts(focusedNode()) to app.hearth.home.ui.LastFocus.bounds
                org.junit.Assert.assertNotNull("$at: something has the focus", focusedNode())
                val up = androidx.compose.ui.input.key.Key.DirectionUp
                // above the first row of the quick menu stand its tabs, and it opens on the first row
                if ((!vm.qamUp || vm.dialog != null) && way == down) for (n in 0..20) { val a = here(); press(up); settle(60); if (here() == a) break }
                for (n in 0..40) {
                    if (vm.qamTab != tab) break // below the last row stand the round buttons of the tabs
                    val a = here(); note(at, a.first); if (tab == "apps" && vm.qamUp) trail += "$way ${a.first.firstOrNull()} ${a.second}"
                    val b = a.second
                    if (vm.qamUp && vm.dialog == null && vm.qamTab == "quick" && b != null && b.left < size.width * 0.75f) {
                        // two tiles stand beside each other; right of the second one the tabs begin
                        val wide = inView().filter { "Quick settings" in texts(it) }.minOf { it.boundsInRoot.left }
                        if (b.width < (size.width - wide) * 0.6f) {
                            val (there, home) = (right to androidx.compose.ui.input.key.Key.DirectionLeft).let { if (b.left < wide + b.width / 2) it else it.second to it.first }
                            press(there); settle(60); note(at, here().first); press(home); settle(60)
                        }
                    }
                    press(way); settle(60)
                    if (here() == a) break
                }
            }
            fun rowsOf(at: String) { if (pad) walk(at) else scrolling(at) { note(at, words()) } }
            /** The rows of the window that is open, and of the small windows behind its rows. */
            fun window(at: String) {
                val menu = vm.dialog
                org.junit.Assert.assertNotNull("$at: a menu is open", menu)
                rowsOf(at)
                for (m in opensMore) if (m in seen[at].orEmpty()) {
                    open(m, settle); org.junit.Assert.assertNotEquals("$at: $m opens", menu, vm.dialog); rowsOf(at)
                    rule.runOnUiThread { vm.back() }; settle(500)
                }
                rule.runOnUiThread { vm.dialog = null }; settle(500); rule.runOnUiThread { vm.dialog = null }; settle(300)
            }
            /** A finger on the lowest or the only place that shows [word], for [held] milliseconds. */
            fun touch(word: String, low: Boolean, held: Long = 0) {
                val at = inView().filter { word in texts(it) && it.boundsInRoot.bottom <= size.height && (!low || it.boundsInRoot.top > size.height * 0.8f) }.first().boundsInRoot.center
                rule.onRoot().performTouchInput { down(at); if (held > 0) advanceEventTime(held); up() }; settle(900)
            }
            fun start(at: String) { if (pad) pad(Pad.START, settle) else touch("Menu", true); window(at) }
            fun options(at: String, on: String) { if (pad) pad(Pad.X, settle) else touch(on, false, 900); window(at) }
            fun quickMenu(at: String) {
                if (quick != true) return
                rule.runOnUiThread { vm.qamTab = "quick"; vm.qam = true }; settle(900)
                val tabs = mutableListOf<String>()
                while (vm.qamTab !in tabs) { tabs += vm.qamTab; pad(Pad.R1, settle) }
                /** With R1 from the first tab. Held upright the menu opens with the focus on the tabs: A goes into the list. */
                fun openAt(tab: String) {
                    rule.runOnUiThread { vm.leaveQam() }; settle(300); rule.runOnUiThread { vm.runningState = 1; vm.qamTab = "quick"; vm.qam = true }; settle(900)
                    repeat(tabs.indexOf(tab)) { pad(Pad.R1, settle) }
                    // root is asked on another thread, and until it answers the tab of the running apps has no row
                    if (tab == "apps") for (i in 1..60) { if (vm.runningState == 3) break; Thread.sleep(50); settle(50) }
                    if (pad && texts(focusedNode()).isEmpty()) { press(enter); settle(300) }
                    org.junit.Assert.assertEquals(tab, vm.qamTab)
                }
                for (tab in tabs) {
                    openAt(tab)
                    // the two steps of the access to notifications are cards with a button: their names count where they are in view
                    if (tab == "notifications") note(at, words())
                    // the tab itself is the way to the running apps
                    note(at, words().filter { it == "Running apps" })
                    rowsOf(at)
                    // from a round button A goes to the row beside it, so the rows above are walked too
                    if (pad) { openAt(tab); walk(at, androidx.compose.ui.input.key.Key.DirectionUp) }
                    if (tab == "apps") { openAt(tab); if (pad) { rule.runOnUiThread { vm.back() }; settle(300) }; // an answer about root that comes late would empty the list again
                        repeat(15) { rule.runOnUiThread { vm.running = someRunning; vm.runningState = 2 }; settle(100); Thread.sleep(80) }; rule.runOnUiThread { vm.running = someRunning; vm.runningState = 2 }; settle(500); if (pad && texts(focusedNode()).isEmpty()) { press(enter); settle(300) }; rowsOf(at) }
                }
                rule.runOnUiThread { vm.leaveQam() }; settle(500)
            }
            fun go(vararg s: Screen) { rule.runOnUiThread { vm.dialog = null; vm.jumpToLast = false; vm.stack = listOf<Screen>(Screen.Platforms) + s }; settle(900) }

            vm.apps = listOf(AppInfo("Hearth", pkg))
            rule.runOnUiThread { vm.finished = listOf("Finding artwork" to "Finished at 16:40") }
            go(); note("home", words()); start("home"); quickMenu("home")
            vm.focusMemory["snes"] = "snes-2"
            go(Screen.Games("snes")); start("platform"); quickMenu("platform"); options("game", "EarthBound")
            // in the platform's own list the tab named after the game counted too
            go(Screen.SystemEdit("snes")); note("platform", words())
            go(Screen.Games("snes"), Screen.Game("snes-2"))
            if (pad) options("page", "EarthBound") else { rule.runOnUiThread { InputBus.events.tryEmit(Pad.X) }; settle(700); window("page") }
            go(Screen.Games("snes", true)); options("hidden", "F-Zero")
            go(Screen.Games("pc")); start("pc")
            go(Screen.Games("android")); start("android"); options("androidGame", "Star Courier")
            go(Screen.Games("pinned")); options("shortcut", "Neon Harbor")
            go(Screen.Apps); start("apps"); options("app", "Hearth")
            for (p in listOf(SettingsPages.LIBRARY, SettingsPages.ARTWORK, SettingsPages.VIEWS, SettingsPages.CONTROLS, SettingsPages.SYSTEM)) {
                rule.runOnUiThread { vm.goHome(); vm.openSettingsPage(p) }; settle(900)
                // here it is enough that the row is there
                scrolling("settings") { note("settings", words()) }
                for (m in opensMore) if (m in seen["settings"].orEmpty() && words().contains(m) || (m == "Notification access" && p == SettingsPages.SYSTEM && quick == true && m in seen["settings"].orEmpty())) {
                    rule.runOnUiThread { vm.goHome() }; settle(500); rule.runOnUiThread { vm.openSettingsPage(p) }; settle(700) // from the top again
                    scrolling("none") { if (vm.dialog == null && m in words()) { touch(m, false); if (vm.dialog != null) scrolling("settings") { note("settings", words()); if (m == "Notification access") note("home", words()) } } }
                    rule.runOnUiThread { vm.dialog = null }; settle(500)
                }
            }
            rule.runOnUiThread { vm.goHome() }; settle(700)
        })
        val missing = everyAction.filter { a -> (!a.menu || quick == true) && a.rows.none { it in seen[a.at].orEmpty() } }.map { it.name + " (" + it.at + ")" }
        org.junit.Assert.assertTrue("missing: $missing\nin the running apps: $trail\nseen: " + missing.map { it.substringAfterLast('(').dropLast(1) }.toSet().map { it + "=" + seen[it] }, missing.isEmpty())
    }
    /** Presses the row with this name: with the controller if something has the focus, else with a finger. */
    private fun open(name: String, settle: (Long) -> Unit) {
        if (focusedNode() == null) { row(name, settle); return }
        val up = androidx.compose.ui.input.key.Key.DirectionUp
        repeat(20) { press(up); settle(40) }
        for (n in 0..20) { if (name in texts(focusedNode())) break; press(down); settle(60) }
        org.junit.Assert.assertTrue("$name has the focus: " + texts(focusedNode()), name in texts(focusedNode())); press(enter); settle(700)
    }
    @Test fun reachSidewaysPadOn() = everythingInReach("real_reach_sideways_pad_on", true, true)
    @Test fun reachSidewaysPadOff() = everythingInReach("real_reach_sideways_pad_off", true, false)
    @Test fun reachSidewaysPadWithout() = everythingInReach("real_reach_sideways_pad_without", true, null)
    @Test fun reachSidewaysTouchOn() = everythingInReach("real_reach_sideways_touch_on", false, true)
    @Test fun reachSidewaysTouchOff() = everythingInReach("real_reach_sideways_touch_off", false, false)
    @Test fun reachSidewaysTouchWithout() = everythingInReach("real_reach_sideways_touch_without", false, null)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun reachUprightPadOn() = everythingInReach("real_reach_upright_pad_on", true, true)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun reachUprightPadOff() = everythingInReach("real_reach_upright_pad_off", true, false)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun reachUprightPadWithout() = everythingInReach("real_reach_upright_pad_without", true, null)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun reachUprightTouchOn() = everythingInReach("real_reach_upright_touch_on", false, true)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun reachUprightTouchOff() = everythingInReach("real_reach_upright_touch_off", false, false)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun reachUprightTouchWithout() = everythingInReach("real_reach_upright_touch_without", false, null)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun reachAt43PadOn() = everythingInReach("real_reach_at43_pad_on", true, true)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun reachAt43PadOff() = everythingInReach("real_reach_at43_pad_off", true, false)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun reachAt43PadWithout() = everythingInReach("real_reach_at43_pad_without", true, null)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun reachAt43TouchOn() = everythingInReach("real_reach_at43_touch_on", false, true)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun reachAt43TouchOff() = everythingInReach("real_reach_at43_touch_off", false, false)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun reachAt43TouchWithout() = everythingInReach("real_reach_at43_touch_without", false, null)

    // ---- the menus of 0.3.0-rc29
    private val up = androidx.compose.ui.input.key.Key.DirectionUp
    private fun onRow(name: String) = org.junit.Assert.assertTrue("$name has the focus: " + texts(focusedNode()), name in texts(focusedNode()))
    /** Down to the row with this name, as a player goes there. */
    private fun to(name: String, settle: (Long) -> Unit) {
        val way = mutableListOf<String>()
        for (n in 0..40) { val at = texts(focusedNode()); if (name in at) return; way += at.firstOrNull() + " " + app.hearth.home.ui.LastFocus.bounds; press(down); settle(80) }
        org.junit.Assert.fail("$name has the focus. The way: ${way.distinct()}, around it ${rule.onAllNodes(androidx.compose.ui.test.isFocusable()).fetchSemanticsNodes().map { (texts(it).firstOrNull() ?: "-") + " " + it.boundsInRoot }}")
    }
    private fun notifRow(name: String) = real(name, library { quick(it).copy(controllerMode = 1) }, rows = true, open = { vm -> vm.openSettingsPage(SettingsPages.SYSTEM) }, then = { vm, settle ->
        to("Notification access", settle); press(enter); settle(900)
        org.junit.Assert.assertTrue("" + vm.dialog, vm.dialog is Dlg.NotifAccess); onRow("App info"); press(down); settle(200); onRow("Open")
        press(up); settle(200); rule.runOnUiThread { vm.back() }; settle(700); onRow("Notification access"); press(enter); settle(900)
    })
    @Test fun notificationAccessRow() = notifRow("real_notif_access")
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun notificationAccessRow43() = notifRow("real_notif_access_43")
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun notificationAccessRowPhone() = notifRow("real_phone_notif_access")

    // ---- the Start menu
    private fun startMenu(settle: (Long) -> Unit, vm: AppViewModel): Dlg.Pick { rule.runOnUiThread { InputBus.events.tryEmit(Pad.START) }; settle(600); return vm.dialog as Dlg.Pick }
    private fun more(settings: (Settings) -> Settings = { it }): AppData = artLibrary(settings).let { d -> d.copy(
        systems = d.systems + listOf(SystemCfg("pc", "PC", "/roms/pc", listOf("pcgame"), "sample"), SystemCfg("android", "Android", "", emptyList(), "")),
        games = d.games + ("pc" to listOf(GameEntry("pc-0", "pc", "Moss and Lantern", "/roms/pc/0.pcgame"))) + ("android" to listOf(GameEntry("android-0", "android", "Star Courier", "manual:android", extra = org.robolectric.RuntimeEnvironment.getApplication().packageName))),
        meta = d.meta + ("snes-3" to d.meta["snes-3"]!!.copy(hidden = true)),
    ) }
    /** The order is the same everywhere, and a row that does nothing on a page is left out. [quick]: null is the edition without the quick menu, false is turned off. */
    private fun startMenus(name: String, root: Boolean, quick: Boolean?) = real(name, more { it.copy(rootGranted = root, qam = quick == true, sort = 1) }, qam = quick != null, then = { vm, settle ->
        val switch = if (root && quick != true) listOf("Switch apps") else emptyList()
        val sort = "Sort by"; val look = "Look for new games"; val set = "Platform settings"; val add = "Add platform"
        for ((at, want) in listOf(
            emptyList<Screen>() to listOf("Settings", "View", sort, look, add) + switch,
            listOf(Screen.Games("snes")) to listOf("Settings", "View", sort, look, set, add) + switch,
            listOf(Screen.Games("__recent")) to listOf("Settings", "View", look, add) + switch,
            listOf(Screen.Games("__fav")) to listOf("Settings", "View", look, add) + switch,
            listOf(Screen.Games("android")) to listOf("Settings", "View", sort, set, add) + switch + "Add apps",
            listOf(Screen.Games("pc")) to listOf("Settings", "View", sort, look, set, add) + switch + "Add game",
            listOf(Screen.Games("snes", true)) to listOf("Settings", "View", add) + switch,
            listOf(Screen.Apps) to listOf("Settings", "View", add) + switch,
        )) {
            rule.runOnUiThread { vm.jumpToLast = false; vm.stack = listOf<Screen>(Screen.Platforms) + at }; settle(700)
            val m = startMenu(settle, vm)
            org.junit.Assert.assertEquals("$at", want, m.options)
            val i = m.options.indexOf(sort)
            if (i >= 0) { org.junit.Assert.assertEquals("Last played", m.values!![i]); org.junit.Assert.assertEquals(FireIcons.sortBy, m.icons!![i]) }
            m.options.indexOf(look).let { if (it >= 0) org.junit.Assert.assertEquals(FireIcons.lookForGames, m.icons!![it]) }
            onRow("Settings"); rule.runOnUiThread { vm.dialog = null }; settle(300)
        }
        rule.runOnUiThread { vm.stack = listOf(Screen.Platforms, Screen.Games("snes")) }; settle(700); startMenu(settle, vm); goesOn(true)
    })
    @Test fun startMenuRows() = startMenus("real_start_menu", true, true)
    @Test fun startMenuRowsTurnedOff() = startMenus("real_start_menu_off", true, false)
    @Test fun startMenuRowsWithout() = startMenus("real_start_menu_without", true, null)
    @Test fun startMenuRowsNoRoot() = startMenus("real_start_menu_no_root", false, null)
    /** A menu just opened: where it [scrolls], its lower edge goes through a row, else every row is whole. */
    private fun goesOn(scrolls: Boolean) {
        val shares = rule.onAllNodes(androidx.compose.ui.test.isFocusable()).fetchSemanticsNodes().filter { pressable(it) && texts(it).firstOrNull() in menuNames }.map { it.boundsInRoot.height / it.size.height }.filter { it > 0f }
        org.junit.Assert.assertTrue("rows in view", shares.size > 1)
        val cut = shares.filter { it < 0.98f }
        if (scrolls) org.junit.Assert.assertTrue("one row is cut below its words: $shares", cut.size == 1 && cut[0] in 0.66f..0.78f) else org.junit.Assert.assertTrue("$shares", cut.isEmpty())
    }
    private val menuNames = setOf("Settings", "View", "Sort by", "Look for new games", "Platform settings", "Add platform", "Switch apps", "Play", "Favorite", "How it plays", "Artwork and details", "Description", "Reset times played", "Hide this game")
    @Test fun menuEndsInARow() {
        val h = { a: List<Int>, b: Int, c: Int -> app.hearth.home.ui.firelight.fireMenuHeight(a, b, c) }
        org.junit.Assert.assertEquals("all fit", 160, h(listOf(50, 50, 50), 2, 160)); org.junit.Assert.assertEquals("just", 154, h(listOf(50, 50, 50), 2, 154))
        org.junit.Assert.assertEquals("between two rows", 88, h(listOf(50, 50, 50), 2, 103)); org.junit.Assert.assertEquals("into the third", 140, h(listOf(50, 50, 50), 2, 140))
        org.junit.Assert.assertEquals("a higher row", 102, h(listOf(50, 70, 50), 2, 125)); org.junit.Assert.assertEquals("not measured yet", 100, h(listOf(50, 0, 50), 2, 100)); org.junit.Assert.assertEquals("very low", 20, h(listOf(50, 50), 2, 20))
    }
    /** The menu with its last row in view: where it is longer than the screen it scrolls there. */
    private fun startMenuEnd(name: String, scrolls: Boolean = true, change: (Settings) -> Settings = { it }) = real(name, more { change(it).copy(controllerMode = 1, rootGranted = true) }, open = snes, then = { vm, settle -> startMenu(settle, vm); goesOn(scrolls); to("Switch apps", settle); settle(500) })
    @Test fun startMenuEnd() = startMenuEnd("real_start_menu_end")
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun startMenuEnd43() = startMenuEnd("real_start_menu_end_43")
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun startMenuEndSquare() = startMenuEnd("real_start_menu_end_square")
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun startMenuEndPhone() = startMenuEnd("real_start_menu_end_phone", false)
    @Test @Config(qualifiers = "w1280dp-h576dp-land-mdpi") fun startMenuEndSide() = startMenuEnd("real_start_menu_end_side")
    @Test fun startMenuEndLight() = startMenuEnd("real_start_menu_end_light") { it.copy(theme = ThemeMode.LIGHT) }
    @Test fun startMenuEndAmoled() = startMenuEnd("real_start_menu_end_amoled") { it.copy(theme = ThemeMode.AMOLED) }
    /** "Sort by" opens its list, the choice counts at once and is kept, and the focus stays with its game, in every view. */
    private fun sorts(name: String, change: (Settings) -> Settings) = real(name, artLibrary { change(it).copy(controllerMode = 1) }, open = snes, then = { vm, settle ->
        startMenu(settle, vm); to("Sort by", settle); press(enter); settle(700)
        org.junit.Assert.assertEquals(listOf("A to Z", "Last played", "Most played"), (vm.dialog as Dlg.Pick).options); onRow("A to Z")
        press(down); settle(150); press(enter); settle(1200)
        org.junit.Assert.assertEquals(1, vm.data.value.settings.sort); org.junit.Assert.assertNull(vm.dialog)
        org.junit.Assert.assertEquals("the same game", "snes-2", vm.focusMemory["snes"]); org.junit.Assert.assertNotNull("something has the focus", focusedNode())
        pad(Pad.X, settle); org.junit.Assert.assertEquals("and X is for it", "snes-2", (vm.dialog as Dlg.GameMenu).game.id); rule.runOnUiThread { vm.dialog = null }; settle(400)
    })
    @Test fun sortKeepsTheGameList() = sorts("real_sort_list") { it }
    @Test fun sortKeepsTheGameGrid() = sorts("real_sort_grid") { it.copy(gameGrid = true) }
    @Test fun sortKeepsTheGameCards() = sorts("real_sort_cards") { it.copy(gameCards = true) }
    @Test fun sortKeepsTheGameShowcase() = sorts("real_sort_showcase") { it.copy(gameStyle = 1) }

    // ---- X, or holding, on a game
    /** A row, and not the title of the window with the same name. */
    private fun pressable(n: androidx.compose.ui.semantics.SemanticsNode) = n.config.contains(androidx.compose.ui.semantics.SemanticsActions.OnClick)
    private fun rows(): List<String> = listOf("Play", "Favorite", "How it plays", "Launch method", "Emulator", "Pin a launch shortcut", "Artwork and details", "Change artwork", "Download again", "Change name", "Description", "Reset times played", "Hide this game", "Show again", "Remove from Android",
        "Open", "Look for new games", "Add apps", "Get missing artwork", "Platform settings").filter { w -> rule.onAllNodes(has(w)).fetchSemanticsNodes().any { n -> pressable(n) && texts(n).firstOrNull() == w } }
        .sortedBy { w -> rule.onAllNodes(has(w)).fetchSemanticsNodes().filter { pressable(it) && texts(it).firstOrNull() == w }.maxOf { it.positionInRoot.y } }
    /** The rows in their order, each only where it applies; a small window for what is asked less often; B goes back to the row it came from. */
    private fun gameMenu(name: String, change: (Settings) -> Settings = { it }) = real(name, more { change(it).copy(perGameEmulator = true) }, open = snes, then = { vm, settle ->
        fun open(id: String) { rule.runOnUiThread { vm.dialog = Dlg.GameMenu(vm.gameById(id)!!) }; settle(700) }
        open("snes-2"); org.junit.Assert.assertEquals(listOf("Play", "Favorite", "How it plays", "Artwork and details", "Description", "Reset times played", "Hide this game"), rows()); onRow("Play")
        to("How it plays", settle); org.junit.Assert.assertTrue("the emulator: " + texts(focusedNode()), "Cauldron" in texts(focusedNode())); press(enter); settle(700)
        org.junit.Assert.assertEquals(listOf("Emulator", "Launch method"), rows()); onRow("Emulator")
        press(enter); settle(700); org.junit.Assert.assertTrue(vm.dialog is Dlg.Emulator); rule.runOnUiThread { vm.back() }; settle(700); org.junit.Assert.assertTrue("" + vm.dialog, vm.dialog is Dlg.GamePart); onRow("Emulator")
        press(enter); settle(700); press(down); settle(150); press(enter); settle(700); onRow("Emulator") // chosen, and back
        to("Launch method", settle); press(enter); settle(700); rule.runOnUiThread { vm.back() }; settle(700); onRow("Launch method")
        rule.runOnUiThread { vm.back() }; settle(700); org.junit.Assert.assertTrue(vm.dialog is Dlg.GameMenu); onRow("How it plays")
        to("Artwork and details", settle); press(enter); settle(700); org.junit.Assert.assertEquals(listOf("Change artwork", "Download again", "Change name"), rows()); onRow("Change artwork")
        press(enter); settle(900); org.junit.Assert.assertTrue(vm.dialog is Dlg.Cover); rule.runOnUiThread { vm.back() }; settle(700); onRow("Change artwork")
        to("Download again", settle); press(enter); settle(700); rule.runOnUiThread { vm.back() }; settle(700); onRow("Download again")
        to("Change name", settle); press(enter); settle(700); val t = vm.dialog as Dlg.Text; rule.runOnUiThread { vm.dialog = null; t.onOk("Earthbound Zero") }; settle(700); onRow("Change name")
        rule.runOnUiThread { vm.back() }; settle(700); onRow("Artwork and details"); org.junit.Assert.assertEquals("the new name", 1, rule.onAllNodes(has("Earthbound Zero"), useUnmergedTree = true).fetchSemanticsNodes().size.coerceAtMost(1))
        // Favorite leaves the menu open
        press(up); settle(100); press(up); settle(100); onRow("Favorite"); org.junit.Assert.assertTrue("Off" in texts(focusedNode())); press(enter); settle(400)
        onRow("Favorite"); org.junit.Assert.assertTrue("On" in texts(focusedNode())); org.junit.Assert.assertTrue(vm.dialog is Dlg.GameMenu && vm.data.value.meta["snes-2"]!!.favorite)
        rule.runOnUiThread { vm.back() }; settle(700); org.junit.Assert.assertNull("B closes it", vm.dialog)
        // without a choice of emulator only the launch method is left of "How it plays", and it stands in the menu itself
        rule.runOnUiThread { vm.set { it.copy(perGameEmulator = false) } }; open("snes-4"); org.junit.Assert.assertEquals(listOf("Play", "Favorite", "Launch method", "Artwork and details", "Hide this game"), rows()); rule.runOnUiThread { vm.dialog = null }; settle(400)
        open("snes-3"); org.junit.Assert.assertTrue("Show again" in rows() && "Hide this game" !in rows()); rule.runOnUiThread { vm.dialog = null }; settle(400)
        open("android-0"); org.junit.Assert.assertEquals(listOf("Play", "Favorite", "Artwork and details", "Remove from Android"), rows()); rule.runOnUiThread { vm.dialog = null }; settle(400)
        rule.runOnUiThread { vm.set { it.copy(perGameEmulator = true) }; vm.renameGame(vm.gameById("snes-2")!!, "") }; settle(500); pad(Pad.X, settle); settle(400)
        // it ends above the hint bar
        val h = rule.onRoot().fetchSemanticsNode().size.height; val low = rule.onAllNodes(has("Hide this game")).fetchSemanticsNodes().maxOfOrNull { it.boundsInRoot.bottom } ?: 0f
        org.junit.Assert.assertTrue("above the bar: $low of $h", low <= h - 56 * tagged()[0].layoutInfo.density.density + 1)
    })
    private fun gameMenuGoesOn(name: String, scrolls: Boolean) = real(name, more { it.copy(perGameEmulator = true, controllerMode = 1) }, open = snes, then = { _, settle -> pad(Pad.X, settle); settle(400); goesOn(scrolls) })
    @Test fun gameMenuGoesOn() = gameMenuGoesOn("real_menu_goes_on", true)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun gameMenuGoesOn43() = gameMenuGoesOn("real_menu_goes_on_43", true)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun gameMenuGoesOnPhone() = gameMenuGoesOn("real_menu_goes_on_phone", false)
    @Test fun gameMenu() = gameMenu("real_menu_game")
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun gameMenu43() = gameMenu("real_menu_game_43")
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun gameMenuSquare() = gameMenu("real_menu_game_square")
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun gameMenuPhone() = gameMenu("real_menu_game_phone")
    @Test @Config(qualifiers = "w1280dp-h576dp-land-mdpi") fun gameMenuSide() = gameMenu("real_menu_game_side")
    @Test fun gameMenuLight() = gameMenu("real_menu_game_light") { it.copy(theme = ThemeMode.LIGHT) }
    @Test fun gameMenuAmoled() = gameMenu("real_menu_game_amoled") { it.copy(theme = ThemeMode.AMOLED) }
    private fun gamePart(name: String, how: Boolean, change: (Settings) -> Settings = { it }) = real(name, more { change(it).copy(perGameEmulator = true) }, open = snes, then = { vm, settle ->
        pad(Pad.X, settle); to(if (how) "How it plays" else "Artwork and details", settle); press(enter); settle(900)
    })
    @Test fun gamePartHow() = gamePart("real_part_how", true)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun gamePartHow43() = gamePart("real_part_how_43", true)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun gamePartHowSquare() = gamePart("real_part_how_square", true)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun gamePartHowPhone() = gamePart("real_part_how_phone", true)
    @Test @Config(qualifiers = "w1280dp-h576dp-land-mdpi") fun gamePartHowSide() = gamePart("real_part_how_side", true)
    @Test fun gamePartArt() = gamePart("real_part_art", false)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun gamePartArt43() = gamePart("real_part_art_43", false)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun gamePartArtSquare() = gamePart("real_part_art_square", false)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun gamePartArtPhone() = gamePart("real_part_art_phone", false)
    @Test @Config(qualifiers = "w1280dp-h576dp-land-mdpi") fun gamePartArtSide() = gamePart("real_part_art_side", false)
    @Test fun gamePartLight() = gamePart("real_part_how_light", true) { it.copy(theme = ThemeMode.LIGHT) }
    @Test fun gamePartAmoled() = gamePart("real_part_how_amoled", true) { it.copy(theme = ThemeMode.AMOLED) }
    /** "Launch method" starts the game, so no window waits behind it. */
    @Test fun launchMethodLeavesTheMenus() = real("real_menu_launched", more { it.copy(perGameEmulator = true) }, open = snes, then = { vm, settle ->
        pad(Pad.X, settle); to("How it plays", settle); press(enter); settle(600); to("Launch method", settle); press(enter); settle(600); press(down); settle(150); press(enter); settle(100)
        org.junit.Assert.assertFalse("" + vm.dialog, vm.dialog is Dlg.Base); settle(900); rule.runOnUiThread { vm.launching = null; vm.leaveWindows() }; settle(600)
    })
    /** The game is gone from the list when its menu closes: the focus goes to the one in its place, else to the one before it, else to the tab. */
    private fun gone(name: String, change: (Settings) -> Settings) = real(name, artLibrary { change(it).copy(controllerMode = 1) }.let { d -> d.copy(meta = d.meta + listOf(0, 1, 2).associate { "snes-$it" to d.meta["snes-$it"]!!.copy(favorite = true) } + ("snes-6" to d.meta["snes-6"]!!.copy(favorite = false))) }, then = { vm, settle ->
        fun names() = vm.favorites().map { it.id }
        fun out(id: String) {
            pad(Pad.X, settle); org.junit.Assert.assertEquals(id, (vm.dialog as Dlg.GameMenu).game.id); to("Favorite", settle); press(enter); settle(300)
            org.junit.Assert.assertTrue("it stays open", vm.dialog is Dlg.GameMenu); rule.runOnUiThread { vm.back() }; settle(1000); org.junit.Assert.assertFalse(id in names())
            org.junit.Assert.assertNotNull("something has the focus", focusedNode())
        }
        fun now(): String { pad(Pad.X, settle); val g = (vm.dialog as Dlg.GameMenu).game.id; rule.runOnUiThread { vm.back() }; settle(500); return g }
        val all = names(); org.junit.Assert.assertEquals(3, all.size)
        rule.runOnUiThread { vm.focusMemory["__fav"] = all[1]; vm.jumpToLast = false; vm.open(Screen.Games("__fav")) }; settle(1200)
        out(all[1]); org.junit.Assert.assertEquals("the one in its place", all[2], now())
        out(all[2]); org.junit.Assert.assertEquals("the one before it", all[0], now())
        out(all[0]); org.junit.Assert.assertEquals("the tab", listOf("Favorites"), texts(focusedNode()))
        org.junit.Assert.assertEquals(1, shown("No favorites yet")); org.junit.Assert.assertEquals(1, shown("Press Y on a game to add it."))
    })
    @Test fun goneFromTheList() = gone("real_gone_list") { it }
    @Test fun goneFromTheGrid() = gone("real_gone_grid") { it.copy(gameGrid = true) }
    @Test fun goneFromTheCards() = gone("real_gone_cards") { it.copy(gameCards = true) }
    @Test fun goneFromShowcase() = gone("real_gone_showcase") { it.copy(gameStyle = 1) }

    // ---- X, or holding, on Home
    /** [gone]: where the bar has no room for every hint, the kit leaves out B first, then Y; X, A and Start stay. */
    private fun homeMenu(name: String, gone: List<String> = emptyList(), change: (Settings) -> Settings = { it }) = real(name, more { change(it).copy(controllerMode = 1) }, then = { vm, settle ->
        fun hints() = hintsShown("Open", "Options", "Search", "Library", "Menu")
        settle(500); onTile("Super Metroid")
        org.junit.Assert.assertEquals(listOf("Open", "Options", "Search", "Library", "Menu") - gone.toSet(), hints())
        val bar = hints(); startMenu(settle, vm); org.junit.Assert.assertEquals("the bar behind the Start menu stays as it was", bar, hints()); rule.runOnUiThread { vm.back() }; settle(500); onTile("Super Metroid")
        pad(Pad.X, settle); org.junit.Assert.assertEquals("the options of that game", "snes-8", (vm.dialog as Dlg.GameMenu).game.id); rule.runOnUiThread { vm.back() }; settle(500)
        var platform = false; var none = false
        for (n in 0..14) {
            press(if (n % 2 == 0) right else down); settle(200)
            val t = texts(focusedNode()).firstOrNull() ?: continue
            val sys = vm.data.value.systems.find { it.name == t }
            pad(Pad.X, settle)
            // the card Continue was looked at above
            if (vm.dialog is Dlg.GameMenu) { rule.runOnUiThread { vm.back() }; settle(500); continue }
            when {
                t == "Recent" || t == "Favorites" || t == "Add platform" || t == "Reorder" || t == "Apps" -> { none = true; org.junit.Assert.assertNull("$t: X does nothing", vm.dialog); org.junit.Assert.assertFalse("$t: no hint", "Options" in hints()) }
                sys != null -> {
                    platform = true; org.junit.Assert.assertEquals(sys.id, (vm.dialog as Dlg.PlatformMenu).systemId); org.junit.Assert.assertEquals(listOf("Open", if (sys.id == "android") "Add apps" else "Look for new games", "Get missing artwork", "Platform settings"), rows()); onRow("Open")
                    rule.runOnUiThread { vm.back() }; val way = mutableListOf<String>(); repeat(32) { settle(16); way += texts(focusedNode()).toString() }
                    org.junit.Assert.assertEquals("back on it, never by way of another one", listOf(t), way.map { it.trim('[', ']').substringBefore(',') }.distinct()); org.junit.Assert.assertTrue("Options" in hints())
                }
            }
        }
        org.junit.Assert.assertTrue("both were tried: $platform $none", platform && none)
        rule.runOnUiThread { vm.dialog = Dlg.PlatformMenu("android") }; settle(600); org.junit.Assert.assertEquals(listOf("Open", "Add apps", "Get missing artwork", "Platform settings"), rows())
        to("Platform settings", settle); press(enter); settle(800); org.junit.Assert.assertEquals("android", (vm.current as Screen.SystemEdit).systemId)
        rule.runOnUiThread { vm.back() }; settle(1000); for (n in 0..6) { if ((vm.dialog as? Dlg.PlatformMenu) != null) break; press(right); settle(200); pad(Pad.X, settle); if (vm.dialog is Dlg.GameMenu) { rule.runOnUiThread { vm.back() }; settle(400) } }
        settle(500)
    })
    private fun onTile(t: String) = org.junit.Assert.assertTrue("$t: " + texts(focusedNode()), texts(focusedNode()).any { t in it })
    @Test fun homeMenu() = homeMenu("real_menu_home")
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun homeMenu43() = homeMenu("real_menu_home_43", listOf("Library"))
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun homeMenuSquare() = homeMenu("real_menu_home_square", listOf("Search", "Library"))
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun homeMenuPhone() = homeMenu("real_menu_home_phone", listOf("Search", "Library"))
    @Test @Config(qualifiers = "w1280dp-h576dp-land-mdpi") fun homeMenuSide() = homeMenu("real_menu_home_side")
    @Test fun homeMenuLight() = homeMenu("real_menu_home_light") { it.copy(theme = ThemeMode.LIGHT) }
    @Test fun homeMenuAmoled() = homeMenu("real_menu_home_amoled") { it.copy(theme = ThemeMode.AMOLED) }
    @Test fun homeMenuList() = homeMenu("real_menu_home_list") { it.copy(platformGrid = false) }
    /** By touch: a held platform opens its menu, the held card Continue the options of its game, Recent nothing. */
    private fun homeHeld(name: String) = real(name, artLibrary { it.copy(controllerMode = 2) }, then = { vm, settle ->
        fun hold(t: String) { val b = rule.onAllNodes(has(t), useUnmergedTree = true).fetchSemanticsNodes().first { it.boundsInRoot.height > 2 }.boundsInRoot.center; rule.onRoot().performTouchInput { down(b); advanceEventTime(900); move(); up() }; settle(900) }
        hold("Recent"); org.junit.Assert.assertNull(vm.dialog); org.junit.Assert.assertTrue("it stays on Home", vm.current is Screen.Platforms)
        hold("Super Metroid"); org.junit.Assert.assertEquals("snes-8", (vm.dialog as Dlg.GameMenu).game.id); rule.runOnUiThread { vm.back() }; settle(500)
        hold("SNES"); org.junit.Assert.assertEquals("snes", (vm.dialog as Dlg.PlatformMenu).systemId)
    })
    @Test fun homeHeldWide() = homeHeld("real_home_held")
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun homeHeldPhone() = homeHeld("real_phone_home_held")
    /** The game of the card Continue is hidden from its options: the focus goes to the first tile that is left. */
    @Test fun continueHidden() = real("real_continue_hidden", artLibrary { it.copy(controllerMode = 1) }, then = { vm, settle ->
        pad(Pad.X, settle); to("Hide this game", settle); press(enter); settle(1200); org.junit.Assert.assertNull(vm.dialog); org.junit.Assert.assertNotNull(focusedNode()); onTile("Recent")
    })
    /** Holding a platform's tab in a list still opens its settings at once. */
    @Test fun heldTab() = real("real_tab_held", artLibrary { it.copy(controllerMode = 2) }, open = snes, then = { vm, settle ->
        val b = rule.onAllNodes(has("GBA"), useUnmergedTree = true).fetchSemanticsNodes().first().boundsInRoot.center; rule.onRoot().performTouchInput { down(b); advanceEventTime(900); move(); up() }; settle(900)
        org.junit.Assert.assertEquals("gba", (vm.current as Screen.SystemEdit).systemId)
    })
    /** Opened by a finger, a window's hint "A" never presses what lies behind it. */
    @Test fun hintAInTheNewWindows() = real("real_hint_a_menus", artLibrary { it.copy(controllerMode = 1, perGameEmulator = true) }, open = snes, then = { vm, settle ->
        val g = vm.gameById("snes-2")!!; finger(settle)
        for (w in listOf(Dlg.GameMenu(g), Dlg.GamePart(Dlg.GameMenu(g), true), Dlg.GamePart(Dlg.GameMenu(g), false), Dlg.PlatformMenu("snes"), Dlg.Keys(), Dlg.NotifAccess)) {
            rule.runOnUiThread { vm.leaveWindows() }; settle(300); finger(settle); val at = vm.current
            rule.runOnUiThread { vm.dialog = w }; settle(700); finger(settle)
            val before = vm.data.value; tapAbove(if (w.onX) "Play" else "Select", settle); if (w.onX) org.junit.Assert.assertNull("a tap on a dimmed hint only closes the menu", vm.dialog)
            org.junit.Assert.assertNull(vm.launching); org.junit.Assert.assertEquals(before.meta, vm.data.value.meta); if (w !is Dlg.PlatformMenu) org.junit.Assert.assertEquals("" + w, at, vm.current)
        }
        rule.runOnUiThread { vm.leaveWindows() }; settle(500)
    })

    // ---- the quick menu's four tabs
    private fun access(yes: Boolean) { val c = org.robolectric.RuntimeEnvironment.getApplication(); android.provider.Settings.Secure.putString(c.contentResolver, "enabled_notification_listeners", if (yes) c.packageName + "/x" else "") }
    /** A tab that can't work isn't there, and L1 and R1 skip it; when it goes away while it is open, the menu is on Quick settings and keeps the focus. */
    private fun fourTabs(name: String) = real(name, artLibrary { quick(it).copy(rootGranted = true, controllerMode = 1) }, open = { vm -> snes(vm) }, then = { vm, settle ->
        fun tabs(): List<String> { rule.runOnUiThread { vm.leaveQam() }; settle(300); rule.runOnUiThread { vm.qamTab = "quick"; vm.qam = true }; settle(1300); val l = mutableListOf<String>(); while (vm.qamTab !in l) { l += vm.qamTab; pad(Pad.R1, settle) }; return l }
        try {
            access(true); org.junit.Assert.assertEquals(listOf("quick", "apps", "activity", "notifications"), tabs())
            pad(Pad.L1, settle); org.junit.Assert.assertEquals("notifications", vm.qamTab); org.junit.Assert.assertTrue("empty, but there", inTheMenu("No notifications right now"))
            access(false); settle(2200); org.junit.Assert.assertEquals("quick", vm.qamTab); settle(300); org.junit.Assert.assertTrue("the focus stays in the menu", vm.qam && focusedNode() != null && !inTheMenu("No notifications right now"))
            org.junit.Assert.assertEquals(listOf("quick", "apps", "activity"), tabs())
            pad(Pad.R1, settle); org.junit.Assert.assertEquals("apps", vm.qamTab); rule.runOnUiThread { vm.set { it.copy(rootGranted = false) } }; settle(700)
            org.junit.Assert.assertEquals("quick", vm.qamTab); org.junit.Assert.assertNotNull(focusedNode()); org.junit.Assert.assertEquals(listOf("quick", "activity"), tabs())
            org.junit.Assert.assertFalse("without root", inTheMenu("Reboot"))
        } finally { access(false) }
    })
    private fun inTheMenu(t: String) = rule.onAllNodes(androidx.compose.ui.test.hasText(t, substring = true), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
    @Test fun quickTabs() = fourTabs("real_qam_tabs")
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun quickTabs43() = fourTabs("real_qam_tabs_43")
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun quickTabsPhone() = fourTabs("real_phone_qam_tabs")
    /** The last rows of Quick settings: Android settings, and with root Reboot and Power off with their questions. */
    private fun quickEnd(name: String, change: (Settings) -> Settings = { it }) = real(name, artLibrary { change(quick(it)).copy(rootGranted = true, controllerMode = 1) }, open = { vm -> snes(vm); vm.qamTab = "quick"; vm.qam = true }, then = { vm, settle ->
        settle(700); if (texts(focusedNode()).isEmpty()) { press(enter); settle(300) }
        to("Android settings", settle); press(down); settle(150); onRow("Reboot"); press(enter); settle(600); org.junit.Assert.assertEquals("Reboot the device?", (vm.dialog as Dlg.Confirm).title); rule.runOnUiThread { vm.back() }; settle(700)
        onRow("Reboot"); press(down); settle(150); onRow("Power off"); press(enter); settle(600); org.junit.Assert.assertTrue((vm.dialog as Dlg.Confirm).let { it.title == "Power off the device?" && it.red }); rule.runOnUiThread { vm.back() }; settle(700); onRow("Power off")
    })
    @Test fun quickEnd() = quickEnd("real_qam_end")
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun quickEnd43() = quickEnd("real_qam_end_43")
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun quickEndSquare() = quickEnd("real_qam_end_square")
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun quickEndPhone() = quickEnd("real_qam_end_phone")
    @Test @Config(qualifiers = "w1280dp-h576dp-land-mdpi") fun quickEndSide() = quickEnd("real_qam_end_side")
    @Test fun quickEndLight() = quickEnd("real_qam_end_light") { it.copy(theme = ThemeMode.LIGHT) }
    @Test fun quickEndAmoled() = quickEnd("real_qam_end_amoled") { it.copy(theme = ThemeMode.AMOLED) }

    // ---- the settings
    /** Every key is behind one row that says how many are set, and after typing one the window is back on its row. */
    private fun keysWindow(name: String) = real(name, library { it.copy(steamGridKey = "abc", gamesDbKey = "def", controllerMode = 1) }, open = { vm -> vm.openSettingsPage(SettingsPages.ARTWORK) }, then = { vm, settle ->
        to("Accounts and keys", settle); org.junit.Assert.assertTrue("" + texts(focusedNode()), "2 of 8 set" in texts(focusedNode())); press(enter); settle(700)
        onRow("SteamGridDB key"); to("IGDB client id", settle); press(enter); settle(700); val t = vm.dialog as Dlg.Text; rule.runOnUiThread { vm.dialog = null; t.onOk("id1") }; settle(800)
        org.junit.Assert.assertTrue(vm.dialog is Dlg.Keys); onRow("IGDB client id"); org.junit.Assert.assertEquals("id1", vm.data.value.settings.igdbId); org.junit.Assert.assertEquals("the others stay", "abc" to "def", vm.data.value.settings.let { it.steamGridKey to it.gamesDbKey })
        rule.runOnUiThread { vm.back() }; settle(700); onRow("Accounts and keys"); org.junit.Assert.assertTrue("3 of 8 set" in texts(focusedNode())); press(enter); settle(900)
    })
    @Test fun keysWindow() = keysWindow("real_keys")
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun keysWindow43() = keysWindow("real_keys_43")
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun keysWindowSquare() = keysWindow("real_keys_square")
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun keysWindowPhone() = keysWindow("real_keys_phone")
    @Test @Config(qualifiers = "w1280dp-h576dp-land-mdpi") fun keysWindowSide() = keysWindow("real_keys_side")
    /** The groups of Library in their order; no row is lost. */
    @Test @Config(qualifiers = "w576dp-h2600dp-port-mdpi") fun libraryOrder() = real("real_library_order", more { it.copy(controllerMode = 2) }, open = { vm -> vm.openSettingsPage(SettingsPages.LIBRARY) }, then = { _, _ ->
        val want = listOf("VIEW", "View", "FOLDERS", "Games folder", "Look for new games", "GAMES", "Sort by", "Clean up game names", "Reset times played", "HIDDEN GAMES", "PLATFORMS", "Add a platform", "Order of platforms")
        val at = want.map { w -> rule.onAllNodes(has(w), useUnmergedTree = true).fetchSemanticsNodes().first().positionInRoot.y }
        org.junit.Assert.assertEquals("$at", at.sorted(), at); org.junit.Assert.assertEquals("a hidden game's platform and its row", 2, rule.onAllNodes(has("SNES"), useUnmergedTree = true).fetchSemanticsNodes().size)
    })
    @Test fun startScreenNames() = real("real_start_screen", library(), open = { vm -> vm.openSettingsPage(SettingsPages.VIEWS) }, then = { vm, settle -> to("Start screen", settle); press(enter); settle(600); org.junit.Assert.assertEquals(listOf("Platforms", "Library"), (vm.dialog as Dlg.Pick).options) })

    // ---- words
    private fun none(name: String, at: String, touch: Boolean, title: String, text: String, change: (Settings) -> Settings = { it }) = real(name, noGames { change(it).copy(controllerMode = if (touch) 2 else 1) }.let { d -> d.copy(games = d.games.mapValues { emptyList() }) }, open = { vm -> vm.open(Screen.Games(at)) }, then = { _, _ ->
        org.junit.Assert.assertEquals(title, 1, shown(title)); org.junit.Assert.assertEquals(text, 1, shown(text)); if (!touch) org.junit.Assert.assertEquals(listOf("Platforms", "Menu"), hintsShown("Platforms", "Systems", "Menu"))
    })
    private val favNone = "No favorites yet"; private val pressY = "Press Y on a game to add it."; private val holdIt = "Hold a game, then tap Favorite."
    @Test fun noFavorites() = none("real_none_fav", "__fav", false, favNone, pressY)
    @Test fun noFavoritesPrinted() = none("real_none_fav_x", "__fav", false, favNone, "Press X on a game to add it.") { it.copy(nintendoLayout = true, confirmLetter = "B") }
    @Test fun noFavoritesShowcase() = none("real_none_fav_showcase", "__fav", false, favNone, pressY) { it.copy(gameStyle = 1) }
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun noFavoritesPhone() = none("real_phone_none_fav", "__fav", true, favNone, holdIt)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun noFavoritesPhoneShowcase() = none("real_phone_none_fav_showcase", "__fav", true, favNone, holdIt) { it.copy(gameStyle = 1) }
    @Test fun nothingPlayed() = none("real_none_recent", "__recent", false, "Nothing played yet", "Games you play show up here.")
    @Test fun nothingPlayedShowcase() = none("real_none_recent_showcase", "__recent", false, "Nothing played yet", "Games you play show up here.") { it.copy(gameStyle = 1) }
    @Test fun noGamesWords() = real("real_none_platform", noGames(), open = snes, then = { _, _ -> org.junit.Assert.assertEquals(1, shown("No games found")); org.junit.Assert.assertEquals(0, shown("Scan again")); org.junit.Assert.assertEquals(1, shown("Look for new games")); org.junit.Assert.assertTrue(inTheMenu("then press Look for new games")) })
    @Test fun searchWords() = real("real_search_none", library(), open = { vm -> vm.open(Screen.Search); vm.query = "zz" }, then = { _, _ -> org.junit.Assert.assertEquals(1, shown("Nothing found")); org.junit.Assert.assertEquals(1, shown("No game has \"zz\" in its name.")) })
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun searchWordsAndroid() = real("real_phone_search_words", library { it.copy(controllerMode = 2) }, open = { vm -> vm.byTouch = true; vm.open(Screen.Search) }, then = { _, _ -> org.junit.Assert.assertEquals(1, shown("Type above. Results show up here.")) })
    /** On a square screen the results stand below the keys, and the focus goes there downwards and by R1. */
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun searchSquare() = real("real_square_search", artLibrary { it.copy(controllerMode = 1) }, open = { vm -> vm.open(Screen.Search); vm.query = "er" }, then = { vm, settle ->
        settle(400); val q = app.hearth.home.ui.LastFocus.bounds!!; org.junit.Assert.assertEquals(listOf("q"), texts(focusedNode()))
        for (n in 0..6) { if (vm.search("er").any { it.title in texts(focusedNode()) }) break; press(down); settle(150) }
        org.junit.Assert.assertTrue("downwards: " + texts(focusedNode()), vm.search("er").first().title in texts(focusedNode())); org.junit.Assert.assertTrue(app.hearth.home.ui.LastFocus.bounds!!.top > q.bottom)
        pad(Pad.L1, settle); org.junit.Assert.assertEquals(1, texts(focusedNode()).size); pad(Pad.R1, settle); org.junit.Assert.assertTrue(vm.search("er").first().title in texts(focusedNode()))
    })
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun searchSquareEmpty() = real("real_square_search_empty", library(), open = { vm -> vm.open(Screen.Search) })

    // ---- the tours
    private val five = listOf(listOf(0), listOf(0, 1), listOf(0, 1, 2), listOf(0, 1, 2, 3), listOf(0, 1, 2, 3, 4), listOf(0, 1, 0), listOf(0, 1, 2, 1), listOf(0, 1, 2, 3, 2), listOf(0, 1, 2, 3, 4, 3), listOf(0, 1, 2, 3, 2, 1, 0))
    /** Start ends the tour on every card, forwards and after going back, and nothing else: the page behind never opens its menu. */
    private fun startOnlyEnds(name: String, start: (AppViewModel) -> Unit, go: (AppViewModel, Int) -> Unit, home: Boolean) = real(name, artLibrary { quick(it).copy(controllerMode = 1) }, then = { vm, settle ->
        val got = mutableListOf<String>()
        for (way in five) {
            rule.runOnUiThread { vm.leaveQam(); vm.dialog = null; vm.goHome(); if (!home) snes(vm) }; settle(700); rule.runOnUiThread { start(vm) }; settle(700)
            for (s in way.drop(1)) { rule.runOnUiThread { go(vm, s) }; settle(700) }
            pad(Pad.START, settle); settle(600); got += "$way " + (vm.dialog?.javaClass?.simpleName ?: if (vm.qamUp) "quick menu" else "nothing")
        }
        org.junit.Assert.assertTrue("$got", got.all { it.endsWith("nothing") })
    })
    @Test fun startOnlyEndsTheTour() = startOnlyEnds("real_tour_start", { it.startTour() }, { vm, s -> vm.tourGo(s) }, true)
    @Test fun startOnlyEndsTheQuickTour() = startOnlyEnds("real_tour_qam_start", { it.startQamTour() }, { vm, s -> vm.qamTourGo(s) }, true)
    @Test fun startOnlyEndsTheQuickTourInAList() = startOnlyEnds("real_tour_qam_start_list", { it.startQamTour() }, { vm, s -> vm.qamTourGo(s) }, false)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun startOnlyEndsTheTourPhone() = startOnlyEnds("real_phone_tour_start", { it.startTour() }, { vm, s -> vm.tourGo(s) }, true)
    /** The card "Search and menu" never covers what it points at. */
    private fun cardClear(name: String, pad: Int) = real(name, artLibrary { quick(it).copy(controllerMode = pad) }, open = { it.startTour() }, then = { vm, settle ->
        rule.runOnUiThread { vm.tourGo(2) }; settle(900)
        val card = rule.onAllNodes(androidx.compose.ui.test.hasTestTag("tour-card")).fetchSemanticsNodes().single().boundsInRoot
        val marks = (if (pad == 1) listOf("add", "hint-Y", "hint-Start") else listOf("add", "apps", "search", if (vm.tourTargets["menu"] != null) "menu" else "hint-Start")).associateWith { vm.tourTargets[it] ?: vm.tourTargets["search"] }
        for ((k, r) in marks) org.junit.Assert.assertTrue("$k at $r under the card $card", r != null && !r.overlaps(card))
        // the light around one hint never reaches the next
        val hints = vm.tourTargets.filterKeys { it.startsWith("hint-") }; val edge = 12 * unit
        for ((k, r) in hints) { val hole = app.hearth.home.ui.hintHole(Rect(r.left - edge, r.top - edge, r.right + 7 * unit + edge, r.bottom + edge), r, (hints - k).values); for ((o, x) in hints - k) org.junit.Assert.assertFalse("$k $hole and $o $x", hole.overlaps(x)) }
        org.junit.Assert.assertEquals(if (pad == 1) 1 else 0, rule.onAllNodes(androidx.compose.ui.test.hasText("After the tour, Start opens the menu", substring = true), useUnmergedTree = true).fetchSemanticsNodes().size)
    })
    @Test fun tourCardClear() = cardClear("real_tour_clear", 1)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun tourCardClear43() = cardClear("real_tour_clear_43", 1)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun tourCardClearSquare() = cardClear("real_tour_clear_square", 1)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun tourCardClearPhone() = cardClear("real_tour_clear_phone", 1)
    @Test @Config(qualifiers = "w1280dp-h576dp-land-mdpi") fun tourCardClearSide() = cardClear("real_tour_clear_side", 1)
    @Test fun tourCardClearTouch() = cardClear("real_tour_clear_touch", 2)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun tourCardClearTouch43() = cardClear("real_tour_clear_touch_43", 2)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun tourCardClearTouchSquare() = cardClear("real_tour_clear_touch_square", 2)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun tourCardClearTouchPhone() = cardClear("real_tour_clear_touch_phone", 2)
    @Test @Config(qualifiers = "w1280dp-h576dp-land-mdpi") fun tourCardClearTouchSide() = cardClear("real_tour_clear_touch_side", 2)

    /** The fourth card of the quick menu's tour: the tab Activity is open and marked. */
    private fun activityCard(name: String, pad: Int) = real(name, artLibrary { quick(it).copy(controllerMode = pad) }, open = { vm -> snes(vm); vm.startQamTour() }, then = { vm, settle ->
        rule.runOnUiThread { vm.qamTourGo(3) }; settle(900); org.junit.Assert.assertEquals("activity", vm.qamTab); 
        val card = rule.onAllNodes(androidx.compose.ui.test.hasTestTag("tour-card")).fetchSemanticsNodes().single().boundsInRoot; val tab = vm.tourTargets["qam-content"]!!
        org.junit.Assert.assertFalse("the tab $tab under the card $card", tab.overlaps(card))
        val text = "Activity shows downloads, searches and your last starts. " + if (pad == 1) "A game's own options are under X on the game." else "Hold a game for its own options."
        org.junit.Assert.assertTrue(rule.onAllNodes(has(text), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
    })
    @Test fun activityCard() = activityCard("real_tour_activity", 1)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun activityCard43() = activityCard("real_tour_activity_43", 1)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun activityCardSquare() = activityCard("real_tour_activity_square", 1)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun activityCardTouch43() = activityCard("real_tour_activity_touch_43", 2)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun activityCardPhone() = activityCard("real_tour_activity_phone", 2)

    // ---- the setup
    /** Rows of cards stand 12 apart, two cards beside each other 24, and a message stands 12 above the large buttons. */
    private fun setupSpaces(name: String, pad: Int, step: Int = 1) = real(name, setupData(step) { it.copy(controllerMode = pad) }, then = { vm, settle ->
        val den = tagged()[0].layoutInfo.density.density
        fun card(t: String) = rule.onAllNodes(androidx.compose.ui.test.hasText(t)).fetchSemanticsNodes().first { it.config.contains(androidx.compose.ui.semantics.SemanticsActions.OnClick) }.let { androidx.compose.ui.geometry.Rect(it.positionInRoot, androidx.compose.ui.geometry.Size(it.size.width.toFloat(), it.size.height.toFloat())) }
        if (step == 1) {
            val a = card("File access"); val b = card("Games folder"); val c = card("Create a Hearth folder")
            if (b.top < a.bottom) { org.junit.Assert.assertEquals("beside each other", 24f, (b.left - a.right) / den, 0.8f); org.junit.Assert.assertEquals("rows", 12f, (c.top - a.bottom) / den, 0.8f) }
            else { org.junit.Assert.assertEquals("rows", 12f, (b.top - a.bottom) / den, 0.8f); org.junit.Assert.assertEquals("rows", 12f, (c.top - b.bottom) / den, 0.8f) }
        }
        rule.runOnUiThread { vm.say("Restored", 60_000) }; settle(500)
        val pill = rule.onAllNodes(has("Restored"), useUnmergedTree = true).fetchSemanticsNodes().single().boundsInRoot
        val buttons = tagged().filter { it.config[androidx.compose.ui.semantics.SemanticsProperties.TestTag].startsWith("button:56") }.minOf { it.positionInRoot.y }
        org.junit.Assert.assertTrue("the words end above the buttons: $pill, $buttons", pill.bottom / den + 12 <= buttons / den + 0.8f)
        org.junit.Assert.assertEquals("12 above the large buttons", 12f, vm.setupMessage!!.value - (rule.onRoot().fetchSemanticsNode().size.height - buttons) / den, 0.8f)
    })
    @Test fun setupSpaces() = setupSpaces("real_setup_spaces", 1)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun setupSpaces43() = setupSpaces("real_setup_spaces_43", 1)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun setupSpacesSquare() = setupSpaces("real_setup_spaces_square", 1)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun setupSpacesPhone() = setupSpaces("real_setup_spaces_phone", 1)
    @Test @Config(qualifiers = "w1280dp-h576dp-land-mdpi") fun setupSpacesSide() = setupSpaces("real_setup_spaces_side", 1)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun setupMessageTwoRows() = setupSpaces("real_phone_setup_message", 2, 5)
    /** "Confirm button": the card's line before and after, and the window that waits for the button. */
    private fun confirmCard(name: String) = real(name, setupData(0) { it.copy(controllerMode = 1) }, then = { vm, settle ->
        onRow("Confirm button"); org.junit.Assert.assertTrue("" + texts(focusedNode()), "Press here, then press the button you use to confirm" in texts(focusedNode())); press(enter); settle(700)
        for (t in listOf("Press the button you use to confirm", "Then choose the letter on it.", "Cancel")) org.junit.Assert.assertEquals(t, 1, shown(t)); org.junit.Assert.assertEquals(0, shown("Close"))
        rule.runOnUiThread { vm.learnConfirm(android.view.KeyEvent.KEYCODE_BUTTON_B) }; settle(700); val p = vm.dialog as Dlg.Pick; org.junit.Assert.assertEquals(listOf("A", "B") to 1, p.options to p.selected); rule.runOnUiThread { vm.dialog = null; p.onPick(0) }; settle(900)
        org.junit.Assert.assertEquals(1, rule.onAllNodes(androidx.compose.ui.test.hasText("A confirms. Press to change"), useUnmergedTree = true).fetchSemanticsNodes().size)
        rule.runOnUiThread { vm.toast = null }; settle(300)
        for (n in 1..8) { if ("Confirm button" in texts(focusedNode())) break; press(androidx.compose.ui.input.key.Key.DirectionUp); settle(200) }
        onRow("Confirm button"); waitsForTheButton(vm, settle, enter)
    })
    /** In the window that waits for the confirm button nothing has the focus, the D-pad moves nothing, and a tap on Cancel leaves it without a change, with the focus back. The window stays open at the end. */
    private fun waitsForTheButton(vm: AppViewModel, settle: (Long) -> Unit, open: androidx.compose.ui.input.key.Key) {
        val was = vm.data.value.settings; val on = texts(focusedNode()); val at = app.hearth.home.ui.LastFocus.current
        fun nothing(what: String) {
            org.junit.Assert.assertEquals("$what: still open", AppViewModel.LEARN_CONFIRM_TITLE, (vm.dialog as? Dlg.Info)?.title)
            org.junit.Assert.assertEquals("$what: nothing shows the focus", "holds-focus", focusedNode()?.config?.getOrElseNullable(androidx.compose.ui.semantics.SemanticsProperties.TestTag) { null })
            org.junit.Assert.assertEquals("$what: no text in it", emptyList<String>(), texts(focusedNode())); org.junit.Assert.assertTrue("$what: the page behind keeps its place", app.hearth.home.ui.LastFocus.current === at)
        }
        press(open); settle(900); nothing("at the start")
        for (k in listOf(down, right, androidx.compose.ui.input.key.Key.DirectionUp, androidx.compose.ui.input.key.Key.DirectionLeft, enter)) { press(k); settle(200); nothing("$k") }
        // in the settings the window's own bar lies over the page's: empty, see the picture. The setup has none at all
        if (vm.current is Screen.FirstRun) org.junit.Assert.assertEquals("no hints", emptyList<String>(), hintsShown("Select", "Back", "Close", "Cancel"))
        rule.onNode(has("Cancel")).performTouchInput { click() }; settle(900)
        org.junit.Assert.assertNull("a tap on Cancel", vm.dialog); org.junit.Assert.assertEquals("without a change", was, vm.data.value.settings)
        org.junit.Assert.assertEquals("the focus is back", on, texts(focusedNode()))
        press(open); settle(900); nothing("again")
    }
    private fun confirmInSettings(name: String) = real(name, library { it.copy(controllerMode = 1) }, then = { vm, settle -> for (n in 1..8) { if ("Learn the confirm button" in texts(focusedNode())) break; press(down); settle(200) }; onRow("Learn the confirm button"); waitsForTheButton(vm, settle, enter) }) { vm -> vm.openSettingsPage(SettingsPages.CONTROLS) }
    @Test fun confirmSettings() = confirmInSettings("real_confirm_settings")
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun confirmSettings43() = confirmInSettings("real_confirm_settings_43")
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun confirmSettingsSquare() = confirmInSettings("real_confirm_settings_square")
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun confirmSettingsPhone() = confirmInSettings("real_confirm_settings_phone")

    /** No platform's name on Home and in "Order of platforms" is cut or broken inside a word, for every platform of the catalogue; the small line below it is whole too. */
    private fun names(name: String, pad: Int, reorder: Boolean = false, change: (Settings) -> Settings = { it }) {
        val base = library { change(it.copy(controllerMode = pad)) }; val all = Catalog.systems
        val data = base.copy(
            systems = all.mapIndexed { i, s -> SystemCfg(s.id, s.name, "/roms/${s.id}", listOf("zip"), if (i % 2 == 0) "" else "sample") },
            games = all.associate { s -> s.id to List(112) { i -> GameEntry("${s.id}-$i", s.id, "Game $i", "/roms/${s.id}/$i.zip") } },
        )
        real(name, data, then = { vm, settle ->
            if (reorder) { rule.runOnUiThread { vm.reorderMode = true }; settle(700) }
            val seen = mutableSetOf<String>(); val bad = mutableSetOf<String>()
            fun look() {
                for (n in rule.onAllNodes(androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult), useUnmergedTree = true).fetchSemanticsNodes()) {
                    val t = texts(n).joinToString(""); val isName = all.any { it.name == t }
                    if (!n.layoutInfo.isPlaced || !(isName || t.startsWith("No emulator") || Regex("\\d+ games?.*").matches(t))) continue
                    val out = mutableListOf<androidx.compose.ui.text.TextLayoutResult>(); n.config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult].action!!(out); val r = out.single()
                    if (isName) seen += t
                    if ((0 until r.lineCount).any { r.isLineEllipsized(it) } || (r.lineCount == 1 && r.multiParagraph.intrinsics.maxIntrinsicWidth > r.size.width + 1.5f)) bad += "$t is cut"
                    for (l in 0 until r.lineCount - 1) { val e = r.getLineEnd(l); if (!t[e - 1].isWhitespace() && !t[e].isWhitespace()) bad += "$t is broken inside a word" }
                    if (r.lineCount > 2) bad += "$t has ${r.lineCount} lines"
                }
            }
            val list = rule.onAllNodes(androidx.compose.ui.test.hasScrollToIndexAction()).let { it[it.fetchSemanticsNodes().lastIndex] }
            look()
            for (i in 0..all.size + 2) { if (runCatching { list.performScrollToIndex(i) }.isFailure) break; settle(120); look() }
            org.junit.Assert.assertEquals("every platform was looked at", emptySet<String>(), all.map { it.name }.toSet() - seen)
            org.junit.Assert.assertEquals(emptySet<String>(), bad)
            list.performScrollToIndex(all.indexOfFirst { "WonderSwan" in it.name }); settle(300)
        })
    }
    @Test fun namesWide() = names("real_names", 1)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun names43() = names("real_names_43", 1)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun namesSquare() = names("real_names_square", 1)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun namesPhone() = names("real_names_phone", 2)
    @Test @Config(qualifiers = "w1280dp-h576dp-land-mdpi") fun namesSide() = names("real_names_side", 1)
    @Test @Config(qualifiers = "w360dp-h640dp-port-mdpi") fun namesSmallPhone() = names("real_names_small_phone", 2)
    @Test fun namesListWide() = names("real_names_list", 1) { it.copy(platformGrid = false) }
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun namesList43() = names("real_names_list_43", 1) { it.copy(platformGrid = false) }
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun namesListSquare() = names("real_names_list_square", 1) { it.copy(platformGrid = false) }
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun namesListPhone() = names("real_names_list_phone", 2) { it.copy(platformGrid = false) }
    @Test fun namesOrderWide() = names("real_names_order", 1, true)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun namesOrder43() = names("real_names_order_43", 1, true)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun namesOrderSquare() = names("real_names_order_square", 1, true)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun namesOrderPhone() = names("real_names_order_phone", 2, true)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun homeSquare() = real("real_home_square", artLibrary { it.copy(controllerMode = 1) })
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun homeSquareMoved() = real("real_home_square_moved", artLibrary { it.copy(controllerMode = 1) }, keys = List(3) { right })
    @Test fun confirmCard() = confirmCard("real_confirm_card")
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun confirmCard43() = confirmCard("real_confirm_card_43")
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun confirmCardSquare() = confirmCard("real_confirm_card_square")
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun confirmCardPhone() = confirmCard("real_confirm_card_phone")
    @Test @Config(qualifiers = "w1280dp-h576dp-land-mdpi") fun confirmCardSide() = confirmCard("real_confirm_card_side")
    @Test fun confirmWindowInTheSettings() = real("real_confirm_window", library { it.copy(controllerMode = 1) }, open = { vm -> vm.openSettingsPage(SettingsPages.CONTROLS) }, then = { vm, settle -> rule.runOnUiThread { vm.askConfirmButton() }; settle(800); org.junit.Assert.assertEquals(1, shown("Cancel")) })

    // ---- the words that are the same in all seven apps
    private fun row(t: String, settle: (Long) -> Unit) { rule.onAllNodes(has(t), useUnmergedTree = true)[0].performTouchInput { click() }; settle(700) }
    @Test fun buttonHelpNamesTheMenus() = real("real_button_help", library { it.copy(controllerMode = 1, qam = true) }, then = { vm, settle ->
        fun help(): String { rule.runOnUiThread { vm.dialog = null; vm.goHome(); vm.openSettingsPage(SettingsPages.CONTROLS) }; settle(900); repeat(12) { if (shown("Button help") == 0) { press(down); settle(80) } }; row("Button help", settle); return (vm.dialog as Dlg.Info).body }
        org.junit.Assert.assertTrue(help().endsWith("Start: menu\nSelect: quick menu"))
        rule.runOnUiThread { vm.set { it.copy(qam = false) } }; settle(300); org.junit.Assert.assertTrue(help().endsWith("Start: menu"))
        rule.runOnUiThread { vm.set { it.copy(qam = true) } }; settle(300); help()
    })
    /** "Skip tour" stands once on every card but the last: as the hint while a controller is in use, by touch as a button. Never both. */
    private fun skips(name: String, pad: Boolean, start: (AppViewModel) -> Unit, go: (AppViewModel, Int) -> Unit, over: (AppViewModel) -> Boolean) = real(name, artLibrary { quick(it).copy(controllerMode = if (pad) 1 else 2) }, then = { vm, settle ->
        for (st in 0..4) {
            rule.runOnUiThread { go(vm, st) }; settle(700)
            val words = rule.onAllNodes(has("Skip tour"), useUnmergedTree = true).fetchSemanticsNodes().filter { it.boundsInRoot.width > 0 }
            org.junit.Assert.assertEquals("card $st", if (st == 4) 0 else 1, words.size)
            // a button is no taller than 44 and has its tag; the hint has the key beside it
            val button = tagged().any { "Skip tour" in texts(it) }
            org.junit.Assert.assertEquals("card $st: a button", !pad && st < 4, button)
        }
        rule.runOnUiThread { go(vm, 2) }; settle(700)
        rule.onAllNodes(has("Skip tour"), useUnmergedTree = true)[0].performTouchInput { click() }; settle(700); org.junit.Assert.assertTrue("it ends the tour", over(vm))
        rule.runOnUiThread { start(vm); go(vm, 2) }; settle(900)
    }) { vm -> snes(vm); start(vm) }
    @Test fun tourSkipWithAController() = skips("real_tour_skip", true, { it.startTour() }, { vm, s -> vm.tourGo(s) }) { it.dialog !is Dlg.Tour }
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun tourSkip43() = skips("real_tour_skip_43", true, { it.startTour() }, { vm, s -> vm.tourGo(s) }) { it.dialog !is Dlg.Tour }
    @Test fun qamTourSkipWithAController() = skips("real_tour_qam_skip", true, { it.startQamTour() }, { vm, s -> vm.qamTourGo(s) }) { it.dialog == null }
    @Test fun tourSkipByTouch() = skips("real_tour_skip_touch", false, { it.startTour() }, { vm, s -> vm.tourGo(s) }) { it.dialog !is Dlg.Tour }
    /** A tour's dark layer takes every finger: beside the card and on the lit item nothing happens behind it, and the card's own buttons work. No button of a card is glass. */
    private fun fingers(name: String, pad: Int, menu: Boolean = false) = real(name, artLibrary { quick(it).copy(controllerMode = pad) }, then = { vm, settle ->
        fun start() { rule.runOnUiThread { if (menu) vm.startQamTour() else vm.startTour() }; settle(700) }
        fun step() = if (menu) vm.qamTourStep else vm.tourStep
        fun card() = rule.onAllNodes(androidx.compose.ui.test.hasTestTag("tour-card")).fetchSemanticsNodes().single()
        fun state() = listOf(vm.current, vm.dialog, step(), vm.qam, vm.qamTab, vm.launching, vm.data.value.settings)
        start()
        val last = 4
        for (st in 0..last) {
            org.junit.Assert.assertEquals(st, step())
            val box = card().boundsInRoot; val root = rule.onRoot().fetchSemanticsNode().size; val den = card().layoutInfo.density.density
            org.junit.Assert.assertTrue("card $st is on the screen: $box", box.left >= 0 && box.top >= 0 && box.right <= root.width && box.bottom <= root.height)
            org.junit.Assert.assertTrue("card $st: glass", rule.onAllNodes(androidx.compose.ui.test.hasAnyAncestor(androidx.compose.ui.test.hasTestTag("tour-card"))).fetchSemanticsNodes().none { it.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsProperties.TestTag) { null }?.endsWith(":glass") == true })
            org.junit.Assert.assertEquals("Next on every card but the last", if (st < last) 1 else 0, shown("Next"))
            val before = state()
            val lit = vm.tourTargets.values.map { it.center } + (1..9).flatMap { x -> (1..9).map { y -> Offset(root.width * x / 10f, root.height * y / 10f) } }
            for (o in lit.filter { it.x in 1f..root.width - 1f && it.y in 1f..root.height - 1f && !box.inflate(4f).contains(it) && it.y < root.height - 60 * den }) { rule.onRoot().performTouchInput { click(o) }; settle(40) }
            settle(500); org.junit.Assert.assertEquals("card $st: a finger beside it", before, state())
            if (st < last) { rule.onNode(has("Next")).performTouchInput { click() }; settle(900) }
        }
        rule.onNode(has("Back")).performTouchInput { click() }; settle(900); org.junit.Assert.assertEquals("Back by finger", last - 1, step())
        rule.runOnUiThread { if (menu) vm.endQamTour() else vm.endTour() }; settle(500); start()
        rule.onNode(has("Next")).performTouchInput { click() }; settle(900)
    }, open = if (menu) snes else null)
    @Test fun tourTakesFingers() = fingers("real_tour_fingers", 1)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun tourTakesFingers43() = fingers("real_tour_fingers_43", 1)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun tourTakesFingersSquare() = fingers("real_tour_fingers_square", 1)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun tourTakesFingersPhone() = fingers("real_tour_fingers_phone", 2)
    @Test fun qamTourTakesFingers() = fingers("real_tour_qam_fingers", 1, true)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun qamTourTakesFingers43() = fingers("real_tour_qam_fingers_43", 1, true)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun qamTourTakesFingersPhone() = fingers("real_tour_qam_fingers_phone", 2, true)
    /** Card 2 marks the first platform and covers neither it nor the bar; card 3 of the quick menu's tour covers nothing it marks. */
    private fun cardBeside(name: String, pad: Int, menu: Boolean) = real(name, artLibrary { quick(it).copy(controllerMode = pad) }, open = { vm -> if (menu) { snes(vm); vm.startQamTour() } else vm.startTour() }, then = { vm, settle ->
        rule.runOnUiThread { if (menu) vm.qamTourGo(2) else vm.tourGo(1) }; settle(900)
        val card = rule.onAllNodes(androidx.compose.ui.test.hasTestTag("tour-card")).fetchSemanticsNodes().single().boundsInRoot
        for (k in if (menu) listOf("qam-content") else listOf("platform", "bar")) { val r = vm.tourTargets[k]; org.junit.Assert.assertTrue("$k at $r under the card $card", r != null && !r.overlaps(card)) }
    })
    @Test fun platformCard() = cardBeside("real_tour_platform", 1, false)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun platformCard43() = cardBeside("real_tour_platform_43", 1, false)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun platformCardSquare() = cardBeside("real_tour_platform_square", 1, false)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun platformCardPhone() = cardBeside("real_tour_platform_phone", 2, false)
    @Test fun quickCard() = cardBeside("real_tour_quick", 1, true)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun quickCard43() = cardBeside("real_tour_quick_43", 1, true)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun quickCardSquare() = cardBeside("real_tour_quick_square", 1, true)
    /** After the tour the focus is where it was before, also where the tour went through other pages meanwhile. */
    private fun focusAfterTour(name: String) = real(name, artLibrary { it.copy(controllerMode = 1) }, then = { vm, settle ->
        fun check(what: String) {
            val on = texts(focusedNode()); val at = app.hearth.home.ui.LastFocus.bounds
            rule.runOnUiThread { vm.startTour() }; settle(700)
            for (s in 1..4) { rule.runOnUiThread { vm.tourGo(s) }; settle(700) }
            rule.runOnUiThread { vm.endTour() }; settle(1500)
            org.junit.Assert.assertEquals(what, on, texts(focusedNode())); org.junit.Assert.assertEquals(what, at, app.hearth.home.ui.LastFocus.bounds)
        }
        check("at the start"); repeat(2) { press(if (texts(focusedNode()).any { "Metroid" in it } && name.startsWith("real_phone")) down else right); settle(300); check("the next one $it") }
    })
    @Test fun focusAfterTour() = focusAfterTour("real_tour_after")
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun focusAfterTourPhone() = focusAfterTour("real_phone_tour_after")
    /** The star and the sign "Last played" on a cover that has no name over it, in every view. */
    private fun signs(name: String, at: String, change: (Settings) -> Settings) = real(name, artLibrary { change(it).copy(controllerMode = 1, lastGameId = "snes-1") }.let { d -> d.copy(meta = d.meta + ("snes-1" to d.meta["snes-1"]!!.copy(favorite = true, lastPlayed = System.currentTimeMillis() - 60_000, plays = 2))) }, then = { _, _ ->
        org.junit.Assert.assertTrue("Last played", shownAnywhere("Last played") >= 1)
    }) { vm -> vm.focusMemory["snes"] = at; vm.open(Screen.Games("snes")) }
    private fun shownAnywhere(t: String) = rule.onAllNodes(has(t), useUnmergedTree = true).fetchSemanticsNodes().count { it.layoutInfo.isPlaced }
    @Test fun signsGrid() = signs("real_signs_grid", "snes-0") { it.copy(gameGrid = true) }
    @Test fun signsCards() = signs("real_signs_cards", "snes-1") { it.copy(gameCards = true) }
    @Test fun signsShowcase() = signs("real_signs_showcase", "snes-0") { it.copy(gameStyle = 1) }
    @Test fun signsList() = signs("real_signs_list", "snes-1") { it }
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun signsGrid43() = signs("real_signs_grid_43", "snes-0") { it.copy(gameGrid = true) }
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun signsGridPhone() = signs("real_signs_grid_phone", "snes-0") { it.copy(gameGrid = true) }
    /** The quick menu from below has its own hints at the lower edge while a controller is in use, and none by touch. */
    private fun sheet(name: String, pad: Int) = real(name, artLibrary { quick(it).copy(controllerMode = pad) }, open = { vm -> snes(vm); vm.qamTab = "quick"; vm.qam = true }, then = { _, settle ->
        settle(600); org.junit.Assert.assertEquals(if (pad == 1) listOf("Tab", "Select", "Back") else emptyList(), hintsShown("Tab", "Select", "Back"))
        if (pad == 1) { repeat(4) { press(down); settle(200) } }
    })
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun sheet43() = sheet("real_qam_sheet_43", 1)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun sheetSquare() = sheet("real_qam_sheet_square", 1)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun sheetPhonePad() = sheet("real_qam_sheet_phone_pad", 1)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun sheetPhone() = sheet("real_qam_sheet_phone", 2)
    /** Lines of dashes or equals signs are left out, and not one word or other sign changes. */
    @Test fun licencesWithoutRules() {
        val drawn = Regex("""[ \t\r]*(-{5,}|={5,})[ \t\r]*""")
        val all = app.hearth.home.ui.licences(org.robolectric.RuntimeEnvironment.getApplication()); var had = 0
        for (l in all) {
            val shown = fireLicenceParagraphs(l.text); val raw = l.text.lines(); had += raw.count { drawn.matches(it) }
            org.junit.Assert.assertTrue(l.name, shown.flatMap { it.lines() }.none { drawn.matches(it) })
            org.junit.Assert.assertEquals(l.name, raw.filterNot { drawn.matches(it) }.joinToString(" ").split(Regex("\\s+")).filter { it.isNotEmpty() }, shown.joinToString(" ").split(Regex("\\s+")).filter { it.isNotEmpty() })
        }
        org.junit.Assert.assertTrue("some files have such lines", had > 0)
    }

    // ---- the search and the bar
    private fun pad(p: Pad) = org.junit.Assert.assertTrue(app.hearth.home.InputBus.events.tryEmit(p))
    /** The words of the hints in the bar from left to right. */
    private fun hintsShown(vararg words: String): List<String> = words.mapNotNull { w ->
        val h = rule.onRoot().fetchSemanticsNode().size.height
        rule.onAllNodes(has(w), useUnmergedTree = true).fetchSemanticsNodes().filter { it.layoutInfo.isPlaced && it.boundsInRoot.top > h * 0.88f && it.boundsInRoot.width > 0 }.minByOrNull { it.boundsInRoot.left }?.let { w to it.boundsInRoot.left }
    }.sortedBy { it.second }.map { it.first }

    /** The whole search with a controller: Q first, R1 to the results, L1 back to the same key, X the options, B always out. */
    @Test fun searchByController() = real("real_search_result", artLibrary { it.copy(controllerMode = 1) }, then = { vm, settle ->
        val all = arrayOf("Shift", "Results", "Type", "Delete", "Space", "Back", "Clear", "Keys", "Play", "Open", "Options")
        org.junit.Assert.assertEquals("starts on Q", listOf("q"), texts(focusedNode()))
        org.junit.Assert.assertEquals(listOf("Shift", "Type", "Back"), hintsShown(*all))
        org.junit.Assert.assertEquals(1, shown("Search your games"))
        pad(Pad.Y); settle(200); org.junit.Assert.assertEquals("no space first", "", vm.query)
        pad(Pad.R1); settle(300); org.junit.Assert.assertEquals("nothing to go to", listOf("q"), texts(focusedNode()))
        press(androidx.compose.ui.input.key.Key.DirectionRight); settle(100); press(androidx.compose.ui.input.key.Key.DirectionRight); settle(100); press(center); settle(400)
        org.junit.Assert.assertEquals("e", vm.query)
        org.junit.Assert.assertEquals(listOf("Shift", "Results", "Type", "Delete", "Space", "Back", "Clear"), hintsShown(*all))
        pad(Pad.Y); settle(200); pad(Pad.Y); settle(200); org.junit.Assert.assertEquals("one space after a letter", "e ", vm.query)
        pad(Pad.X); settle(200); org.junit.Assert.assertEquals("e", vm.query)
        val names = vm.search("e").map { it.title }
        val head = names.takeWhile { it.startsWith("e", true) }
        org.junit.Assert.assertTrue("$names", head.isNotEmpty() && names.drop(head.size).none { it.startsWith("e", true) } && head == head.sortedBy { it.lowercase() } && names.drop(head.size).let { r -> r == r.sortedBy { it.lowercase() } })
        pad(Pad.R1); settle(600)
        org.junit.Assert.assertTrue("on the first result: " + texts(focusedNode()), names[0] in texts(focusedNode()))
        org.junit.Assert.assertEquals(listOf("Keys", "Play", "Options", "Back"), hintsShown(*all))
        pad(Pad.X); settle(500)
        org.junit.Assert.assertEquals("X opens the options and deletes nothing", names[0] to "e", (vm.dialog as Dlg.GameMenu).game.title to vm.query)
        rule.runOnUiThread { vm.back() }; settle(700)
        org.junit.Assert.assertTrue("back on the result", names[0] in texts(focusedNode()))
        pad(Pad.L1); settle(400)
        org.junit.Assert.assertEquals("back on the same key", listOf("e"), texts(focusedNode()))
        // A does what it does in the library, and the hint says so
        rule.runOnUiThread { vm.set { it.copy(gameStyle = 1, gamePageFirst = true) } }; settle(300); pad(Pad.R1); settle(600)
        org.junit.Assert.assertEquals(listOf("Keys", "Open", "Options", "Back"), hintsShown(*all))
        press(center); settle(700); org.junit.Assert.assertTrue("" + vm.current, vm.current is Screen.Game)
        rule.runOnUiThread { vm.back() }; settle(700)
        rule.runOnUiThread { vm.set { it.copy(gameStyle = 0) }; vm.query = "er" }; settle(600)
        rule.runOnUiThread { vm.back() }; settle(700); org.junit.Assert.assertFalse("B closes it at once, also with text", vm.current is Screen.Search)
        rule.runOnUiThread { vm.open(Screen.Search); vm.query = "er" }; settle(900); pad(Pad.R1); settle(600)
    }) { vm -> vm.open(Screen.Search) }
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun search43() = real("real_search_43", artLibrary { it.copy(controllerMode = 1) }) { vm -> vm.open(Screen.Search); vm.query = "er" }
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun phoneSearchEmpty() = real("real_phone_search_empty", artLibrary { it.copy(controllerMode = 2) }, then = { _, _ -> org.junit.Assert.assertEquals("no title of its own", 0, shown("Search")) }) { vm -> vm.byTouch = true; vm.open(Screen.Search) }

    /** The order of every bar, also with the letters swapped; and Search is in the header of a 4:3 screen. */
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun barOrder() = real("real_bar_swapped_43", artLibrary { it.copy(controllerMode = 1, nintendoLayout = true, confirmLetter = "A") }, open = snes, then = { _, settle ->
        val s = hintsShown("Menu", "Platforms", "Favorite", "Options", "Play")
        org.junit.Assert.assertEquals("$s", listOf("Play", "Options", "Favorite", "Platforms", "Menu").filter { it in s }, s)
        org.junit.Assert.assertTrue("Play" in s && "Menu" in s)
        settle(100)
    })
    private fun setupLine(name: String) = real(name, library { it.copy(firstRunDone = false, firstRunStep = 0, controllerMode = 1) }, then = { vm, settle ->
        val up = androidx.compose.ui.input.key.Key.DirectionUp
        val places = mutableListOf<Float>()
        fun onButton() = focusedNode()?.let { f -> tagged().any { it.id == f.id } } == true
        for (st in 0..5) {
            rule.runOnUiThread { vm.firstRunStep = st }; settle(1200)
            val h = rule.onRoot().fetchSemanticsNode().size.height
            val b = tagged()
            org.junit.Assert.assertTrue("step $st: its buttons", b.size >= if (st == 0) 1 else 2)
            val den = b[0].layoutInfo.density.density
            for (n in b) { org.junit.Assert.assertEquals("step $st: ${texts(n)} is in the last line", h - 72 * den, n.boundsInRoot.top, 2f); org.junit.Assert.assertEquals("and full", 56 * den, n.boundsInRoot.height, 2f) }
            org.junit.Assert.assertEquals("step $st: no hints", emptyList<String>(), hintsShown("Select"))
            org.junit.Assert.assertEquals("step $st", if (st == 0) 1 else if (st == 5) 3 else 2, b.size)
            org.junit.Assert.assertTrue("step $st: the main one at the right", texts(b.maxByOrNull { it.boundsInRoot.left }!!).any { it in listOf("Next", "Skip", "Start Hearth") })
            places += b.maxOf { it.boundsInRoot.right }
            // from the first thing in the step
            repeat(12) { press(up); settle(60) }
            org.junit.Assert.assertFalse("step $st: up leads into the step", onButton())
            var n = 0
            while (!onButton() && n < 14) { press(down); settle(120); n++ }
            org.junit.Assert.assertTrue("step $st: down leads to the buttons, not " + texts(focusedNode()), onButton())
            press(up); settle(200)
            org.junit.Assert.assertFalse("step $st: and up back", onButton())
        }
        org.junit.Assert.assertEquals("at the same place: $places", 1, places.map { it.toInt() }.distinct().size)
    })
    // ---- 0.3.0-rc31
    /** Every text on the screen that ends in "…", [only] those that stand under the names of settings. */
    private fun cut(): List<String> = rule.onAllNodes(androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult), useUnmergedTree = true).fetchSemanticsNodes().filter { it.layoutInfo.isPlaced && it.boundsInRoot.height > 0 }.mapNotNull { n ->
        val out = mutableListOf<androidx.compose.ui.text.TextLayoutResult>(); n.config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult].action!!(out)
        out.firstOrNull()?.takeIf { l -> (0 until l.lineCount).any { l.isLineEllipsized(it) } }?.layoutInput?.text?.text
    }
    /** The sign for running work, by the words that are read out at it. It has to be there once on every page, never twice. */
    private fun workSigns(words: String) = rule.onAllNodes(androidx.compose.ui.test.SemanticsMatcher("the sign") { n -> n.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription) { null }?.singleOrNull() == words }, useUnmergedTree = true).fetchSemanticsNodes().filter { it.layoutInfo.isPlaced }
    private fun tag(t: String) = rule.onAllNodes(androidx.compose.ui.test.hasTestTag(t), useUnmergedTree = true).fetchSemanticsNodes().single().boundsInRoot
    private val unit get() = tagged().first().layoutInfo.density.density
    /** Opens [d] and stops the clock at the first picture that shows it. */
    private fun firstPicture(vm: AppViewModel, d: Dlg, tag: String) {
        rule.mainClock.autoAdvance = false; rule.runOnUiThread { vm.dialog = d }
        for (n in 1..5) { rule.mainClock.advanceTimeByFrame(); if (rule.onAllNodes(androidx.compose.ui.test.hasTestTag(tag), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()) break }
    }
    private fun box(t: String, at: Int = 0) = rule.onAllNodes(has(t), useUnmergedTree = true).fetchSemanticsNodes().filter { it.layoutInfo.isPlaced }[at].boundsInRoot

    /** The same twelve accents on Light in every app, made darker once; what the other apps get is that colour. */
    @Test fun accentsOnLight31() {
        val want = listOf(0xB7803A, 0x57A08B, 0x4A78B7, 0x7562B7, 0xB75982, 0xB74B4B, 0xB77335, 0xAE9533, 0x76A03E, 0x3599A6, 0x8F9299, 0xB4510A)
        app.hearth.home.ui.accentColors.forEachIndexed { i, c ->
            fun near(what: String, got: Int) = listOf(16, 8, 0).forEach { s -> org.junit.Assert.assertTrue("$what ${app.hearth.home.ui.accentNames[i]} " + Integer.toHexString(got), kotlin.math.abs((got shr s and 255) - (want[i] shr s and 255)) <= 1) }
            near("kit", app.hearth.home.ui.firelight.fireAccent(FireMode.Light, c).toArgb())
            near("Hearth", app.hearth.home.ui.palette(ThemeMode.LIGHT, i, false).accent.toArgb())
            val sent = GameStart.themeVars(org.robolectric.RuntimeEnvironment.getApplication(), Settings(theme = ThemeMode.LIGHT, accent = i))
            for (k in listOf("hearth.accent", "hearth.accentBase")) near(k, android.graphics.Color.parseColor(sent[k]!!))
            org.junit.Assert.assertEquals("unchanged on Dark", c, app.hearth.home.ui.palette(ThemeMode.DARK, i, true).accent)
        }
    }

    /** No question says only "Confirm" or "OK", and the words for the player's folders are the same everywhere. */
    @Test fun wordsOfRc31() {
        val code = java.io.File("src/main/kotlin/app/hearth/home").walk().filter { it.extension == "kt" && "firelight" !in it.path }.toList()
        val lines = code.flatMap { f -> f.readLines().map { f.name + ": " + it.trim() } }.filter { !Regex("""^\S+: (//|\*|/\*)""").containsMatchIn(it) }
        fun none(what: String, r: String) = org.junit.Assert.assertEquals(what, emptyList<String>(), lines.filter { Regex(r).containsMatchIn(it) })
        none("a question", "yes(: String)? = \"(Confirm|OK)\""); none("its button", "CButton\\(\"(Confirm|OK)\""); none("its text", "\"[^\"]*Confirm opens"); none("B cancels", "\" cancels\\.\"")
        none("the player's folders", "\"[^\"]*(ROM folder|your ROMs|Scanning )"); none("artwork", "(?i)\"[^\"]*(wide capsule|get again|artwork and name|choose artwork)"); none("root", "\"([^\"]* )?([Gg]rant|[Gg]ranted)[ \".]")
        org.junit.Assert.assertTrue(lines.any { "yes = \"Remove\"" in it })
    }

    // the themes: their rows, and the preview in the panel's place
    private fun preview(name: String, downs: Int, title: String, accent: Int = 6, theme: ThemeMode = ThemeMode.DARK) = real(name, library { it.copy(accent = accent, theme = theme) }, open = { vm -> vm.openSettingsPage(SettingsPages.LOOK) }, then = { _, settle ->
        repeat(downs) { press(down); settle(80) }; settle(400)
        org.junit.Assert.assertEquals(title, if (title.startsWith("PREVIEW")) 1 else 0, rule.onAllNodes(androidx.compose.ui.test.hasText("PREVIEW", substring = true), useUnmergedTree = true).fetchSemanticsNodes().size)
        org.junit.Assert.assertEquals(title, 1, shown(title))
    })
    @Test fun previewLight31() = preview("real_theme_light", 0, "PREVIEW · LIGHT")
    @Test fun previewDark31() = preview("real_theme_dark", 1, "PREVIEW · DARK", theme = ThemeMode.LIGHT)
    @Test fun previewAmoled31() = preview("real_theme_amoled", 2, "PREVIEW · AMOLED", accent = 2)
    @Test fun previewSystem31() = preview("real_theme_system", 3, "PREVIEW · FOLLOW SYSTEM", accent = 11)
    @Test fun previewGoes31() = preview("real_theme_then_accent", 4, "ABOUT THIS SETTING")
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun noPreviewWithoutThePanel31() = real("real_theme_43", library(), open = { vm -> vm.openSettingsPage(SettingsPages.LOOK) }, then = { _, _ -> org.junit.Assert.assertEquals(0, rule.onAllNodes(androidx.compose.ui.test.hasText("PREVIEW", substring = true), useUnmergedTree = true).fetchSemanticsNodes().size) })

    // the glass of the menus over a still of the page
    private fun glass(name: String, theme: ThemeMode, x: Boolean) = real(name, artLibrary { it.copy(theme = theme, gameGrid = true, seeThrough = true) }, open = snes, then = { vm, settle ->
        val file = java.io.File("build/page-$name.png"); rule.onRoot().captureRoboImage(file)
        val page = android.graphics.BitmapFactory.decodeFile(file.path)
        app.hearth.home.ui.firelight.FireStill.test = app.hearth.home.ui.firelight.FireTestStill(page)
        rule.runOnUiThread { InputBus.events.tryEmit(if (x) Pad.X else Pad.START) }; settle(700)
        org.junit.Assert.assertTrue("" + vm.dialog, if (x) vm.dialog is Dlg.GameMenu else (vm.dialog as Dlg.Pick).menu)
    })
    @Test fun glassStart31() = glass("real_glass_start", ThemeMode.DARK, false)
    @Test fun glassStartLight31() = glass("real_glass_start_light", ThemeMode.LIGHT, false)
    @Test fun glassX31() = glass("real_glass_x", ThemeMode.DARK, true)
    @Test fun glassXLight31() = glass("real_glass_x_light", ThemeMode.LIGHT, true)

    // the menu on X: 300 wide, beside the game or in the middle, nothing of it off the screen or under the hints
    private fun menuX(name: String, pad: Int, beside: Boolean?, change: (Settings) -> Settings = { it.copy(gameGrid = true) }) = real(name, artLibrary { change(it).copy(controllerMode = pad) }, open = snes, then = { vm, settle ->
        rule.runOnUiThread { vm.dialog = Dlg.GameMenu(vm.gameById("snes-2")!!) }; settle(800)
        val root = rule.onRoot().fetchSemanticsNode(); val den = tagged().firstOrNull()?.layoutInfo?.density?.density ?: rule.onAllNodes(has("Play"), useUnmergedTree = true).fetchSemanticsNodes().first().layoutInfo.density.density
        val row = rule.onAllNodes(androidx.compose.ui.test.hasText("Play") and androidx.compose.ui.test.hasClickAction()).fetchSemanticsNodes().maxByOrNull { it.boundsInRoot.top * 0 + it.boundsInRoot.width }!!.boundsInRoot
        org.junit.Assert.assertEquals("a card of 300 with 8 inside", 284f, row.width / den, 1f)
        val item = app.hearth.home.ui.LastFocus.bounds
        val middle = kotlin.math.abs((row.left + row.right) / 2 - root.size.width / 2f) < 2 * den
        if (beside != null) org.junit.Assert.assertEquals("beside its game, else in the middle: $row $item", beside, !middle)
        org.junit.Assert.assertEquals("nothing is cut", emptyList<String>(), cut().filter { it in rows() || it == "EarthBound" })
    })
    @Test fun menuXGrid31() = menuX("real_menu_x", 1, true)
    @Test fun menuXList31() = menuX("real_menu_x_list", 1, false) { it.copy(gameGrid = false) }
    @Test fun menuXTouch31() = menuX("real_menu_x_touch", 2, null)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun menuX4331() = menuX("real_menu_x_43", 1, null)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun menuX43Light31() = menuX("real_menu_x_43_light", 1, null) { it.copy(gameGrid = true, theme = ThemeMode.LIGHT) }
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun menuXSquare31() = menuX("real_menu_x_square", 1, null)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun menuXPhone31() = menuX("real_menu_x_phone", 2, false)
    @Test @Config(qualifiers = "w1280dp-h576dp-land-mdpi") fun menuXSide31() = menuX("real_menu_x_side", 2, null)

    // the order of platforms: back, clock and battery, and every way out keeps the order
    private fun order(name: String, pad: Int) = real(name, library { it.copy(controllerMode = pad) }, open = { vm -> vm.reorderMode = true }, then = { vm, settle ->
        fun first() = vm.data.value.systems.first().id
        val root = rule.onRoot().fetchSemanticsNode().size
        org.junit.Assert.assertEquals("the title is whole", emptyList<String>(), cut().filter { it == "Order of platforms" })
        val done = tagged().single { "Done" in texts(it) }.boundsInRoot
        org.junit.Assert.assertTrue("Done stands at the right: $done", done.right > root.width * 0.93f)
        val ways = listOf<() -> Unit>({ rule.runOnUiThread { vm.back() } }, { val b = tagged().single { it.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription) { null }?.singleOrNull() == "Back" }.boundsInRoot.center; rule.onRoot().performTouchInput { click(b) } }, { val b = tagged().single { "Done" in texts(it) }.boundsInRoot.center; rule.onRoot().performTouchInput { click(b) } })
        for ((i, leave) in ways.withIndex()) {
            val was = first(); rule.runOnUiThread { vm.moveSystem(was, 1) }; settle(300); val now = first(); org.junit.Assert.assertNotEquals(was, now)
            leave(); settle(700); org.junit.Assert.assertFalse("way $i leaves", vm.reorderMode); org.junit.Assert.assertEquals("way $i keeps the order", now, first()); org.junit.Assert.assertTrue(vm.current is Screen.Platforms)
            rule.runOnUiThread { vm.reorderMode = true }; settle(700)
        }
    })
    @Test fun orderPage31() = order("real_order", 1)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun orderPage4331() = order("real_order_43", 1)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun orderPageSquare31() = order("real_order_square", 1)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun orderPagePhone31() = order("real_order_phone", 2)
    @Test @Config(qualifiers = "w1280dp-h576dp-land-mdpi") fun orderPageSide31() = order("real_order_side", 2)

    // a phone held upright: a download is a sign after the time and covers nothing
    private fun sign(name: String, part: Float?, go: (AppViewModel) -> Unit) = real(name, artLibrary { quick(it).copy(controllerMode = 2) }, open = { vm -> go(vm); vm.busy = "Downloading Cauldron"; vm.download = AppViewModel.Download("Cauldron", "Downloading", part) }, then = { vm, settle ->
        fun sign() = workSigns("Downloading" + if (part == null) "" else " 52%")
        val s = sign().single()
        org.junit.Assert.assertEquals("no card", 0, shown("Cauldron"))
        for (b in tagged()) org.junit.Assert.assertFalse("${b.boundsInRoot} ${s.boundsInRoot}", b.boundsInRoot.overlaps(s.boundsInRoot))
        rule.runOnUiThread { vm.download = null; vm.busy = null }; settle(400); org.junit.Assert.assertEquals(0, sign().size)
        rule.runOnUiThread { vm.busy = "Downloading Cauldron"; vm.download = AppViewModel.Download("Cauldron", "Downloading", part) }; settle(400)
    })
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun signHome31() = sign("real_phone_sign_home", 0.52f) {}
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun signHomeUnknown31() = sign("real_phone_sign_unknown", null) {}
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun signGames31() = sign("real_phone_sign_games", 0.52f, snes)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun signSettings31() = sign("real_phone_sign_settings", 0.52f) { it.openSettingsPage(SettingsPages.EMULATORS) }

    // a game's page on 3:2, and the last line beside or above the hints
    private fun lastLine(name: String, plays: Int, emulator: String, beside: Boolean?) = real(name, artLibrary { show(it) }.withLogo().let { d -> d.copy(
        meta = d.meta + ("snes-2" to d.meta["snes-2"]!!.copy(plays = plays)), customEmulators = listOf(sampleEmulator().copy(name = emulator)),
    ) }, open = { vm -> snes(vm); vm.open(Screen.Game("snes-2")) }, then = { _, _ ->
        val line = rule.onNodeWithTag("game-played", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val hints = listOf("Play", "Options", "Favorite", "Back").mapNotNull { w -> rule.onAllNodes(has(w), useUnmergedTree = true).fetchSemanticsNodes().filter { it.layoutInfo.isPlaced }.maxByOrNull { it.boundsInRoot.top }?.boundsInRoot }
        org.junit.Assert.assertEquals("whole", emptyList<String>(), cut().filter { it.startsWith("Played") })
        org.junit.Assert.assertTrue("the line covers no hint: $line $hints", hints.none { it.overlaps(line) })
        if (beside != null) org.junit.Assert.assertEquals("beside the hints: $line $hints", beside, line.bottom > hints.minOf { it.top })
    })
    @Test @Config(qualifiers = "w1080dp-h720dp-land-mdpi") fun page3231() = lastLine("real_game_page_32", 3, "Cauldron", true)
    @Test @Config(qualifiers = "w1080dp-h720dp-land-mdpi") fun page32Long31() = lastLine("real_game_page_32_long", 128, "Cauldron with a long name of my own", false)
    @Test fun pageLong31() = lastLine("real_game_page_long_line", 128, "Cauldron with a long name of my own", null)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun pageLong4331() = lastLine("real_game_page_long_line_43", 128, "Cauldron", false)

    // the view Cards where the screen is not tall: all about the game in view at once
    private fun cards31(name: String, pad: Int, long: Boolean = false) = real(name, artLibrary { it.copy(gameCards = true, controllerMode = pad) }.let { d -> if (!long) d else d.copy(meta = d.meta + ("snes-2" to d.meta["snes-2"]!!.copy(titleOverride = "The Legend of the Lantern Keepers and the Long Winter Road to the Northern Sea"))) }, open = { vm -> vm.focusMemory["snes"] = "snes-2"; snes(vm) }, then = { vm, _ ->
        val bar = if (pad == 2) box("Apps").top - 20 else rule.onRoot().fetchSemanticsNode().size.height - 56f
        for (w in listOf("Cauldron  ·  played 14 d ago", "1995  ·  RPG  ·  Ape · HAL")) { val b = box(w); org.junit.Assert.assertTrue("$w is whole: $b, the bar $bar", b.height > 14 && b.bottom < bar); org.junit.Assert.assertFalse(w in cut()) }
    })
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun cards43Touch31() = cards31("real_cards_43_touch", 2)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun cards4331() = cards31("real_cards_43", 1)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun cards43Long31() = cards31("real_cards_43_long", 2, true)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun cardsSquareTouch31() = cards31("real_cards_square_touch", 2)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun cardsSquare31() = cards31("real_cards_square", 1)

    // "Access": the words and Hearth's own window before Android's
    private fun access(name: String) = real(name, library { quick(it).copy(controllerMode = 1) }, rows = true, open = { vm -> vm.openSettingsPage(SettingsPages.SYSTEM) }, then = { vm, settle ->
        val started = org.robolectric.Shadows.shadowOf(org.robolectric.RuntimeEnvironment.getApplication())
        while (started.nextStartedActivity != null) Unit
        to("All files access", settle); val t = texts(focusedNode()); org.junit.Assert.assertTrue("$t", listOf("Allow in Android settings", "Not allowed", "\u203A").all { it in t })
        press(enter); settle(800); org.junit.Assert.assertEquals(Dlg.FileAccess, vm.dialog); org.junit.Assert.assertNull("Android isn't asked yet", started.nextStartedActivity); onRow("Continue")
        rule.onRoot().captureRoboImage("build/screens/${name}_why.png")
        press(enter); settle(500); org.junit.Assert.assertEquals("android.settings.MANAGE_APP_ALL_FILES_ACCESS_PERMISSION", started.nextStartedActivity?.action)
        onRow("All files access"); to("Root access", settle); org.junit.Assert.assertTrue("" + texts(focusedNode()), texts(focusedNode()).let { "Lists and closes running apps" in it && ("No root found" in it || "Not allowed" in it) })
        to("Notification access", settle); org.junit.Assert.assertTrue("" + texts(focusedNode()), "Not allowed" in texts(focusedNode()))
        press(up); settle(100); press(up); settle(300)
        // once it is allowed, the row says what it is for
        org.robolectric.Shadows.shadowOf(org.robolectric.RuntimeEnvironment.getApplication().getSystemService(android.app.AppOpsManager::class.java)).setMode("android:manage_external_storage", android.os.Process.myUid(), org.robolectric.RuntimeEnvironment.getApplication().packageName, 0)
        settle(2500); org.junit.Assert.assertTrue("" + texts(focusedNode()), texts(focusedNode()).let { "To read your games" in it && "Allowed" in it })
        if (name == "real_access") org.junit.Assert.assertEquals("the panel follows", 2, rule.onAllNodes(has("To read your games"), useUnmergedTree = true).fetchSemanticsNodes().size)
    })
    @Test fun accessRows31() = access("real_access")
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun accessRows4331() = access("real_access_43")
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun accessRowsSquare31() = access("real_access_square")
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun accessRowsPhone31() = access("real_access_phone")

    // no second line of a setting is cut beside its value, on every page and in every shape; and the pages in the other themes
    private val own = setOf("/roms", "github.com", "SNES")
    private fun pages(name: String, theme: ThemeMode, pad: Int) = real(name + "_home", library { quick(it).copy(theme = theme, controllerMode = pad, startScreen = 1, confirmLetter = "B") }, rows = true, open = { vm -> vm.open(Screen.Settings) }, then = { vm, settle ->
        val cards = listOf("library", "artwork", "emulators", "views", "backup", "look", "controls", "system")
        for ((i, c) in cards.withIndex()) {
            rule.runOnUiThread { if (i == 0) vm.settingsDetail = true; vm.settingsPage = i }; settle(700)
            rule.onRoot().captureRoboImage("build/screens/${name}_$c.png")
            org.junit.Assert.assertEquals("$c", emptyList<String>(), cut().filter { t -> own.none { it in t } && t in listOf("What Hearth opens with", "Home leads back to it", "None installed", app.hearth.home.ui.firelight.FireSettingWords.SOUNDS_SUB, app.hearth.home.ui.firelight.FireSettingWords.LAYOUT_SUB, app.hearth.home.ui.firelight.FireSettingWords.LETTER_SUB, app.hearth.home.ui.firelight.FireSettingWords.VOLUME_SUB) })
        }
        rule.runOnUiThread { vm.settingsDetail = false; vm.settingsPage = 0 }; settle(500)
    })
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun pages43Light31() = pages("set_43_light", ThemeMode.LIGHT, 1)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun pages43Amoled31() = pages("set_43_amoled", ThemeMode.AMOLED, 1)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun pagesSquareLight31() = pages("set_square_light", ThemeMode.LIGHT, 1)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun pagesSquareAmoled31() = pages("set_square_amoled", ThemeMode.AMOLED, 1)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun pagesPhoneLight31() = pages("set_phone_light", ThemeMode.LIGHT, 2)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun pagesPhoneAmoled31() = pages("set_phone_amoled", ThemeMode.AMOLED, 2)
    private fun games31(name: String, theme: ThemeMode, pad: Int) = real(name, artLibrary { it.copy(theme = theme, gameGrid = true, controllerMode = pad) }, open = snes)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun games43Light31() = games31("games_43_light", ThemeMode.LIGHT, 1)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun games43Amoled31() = games31("games_43_amoled", ThemeMode.AMOLED, 1)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun gamesSquareLight31() = games31("games_square_light", ThemeMode.LIGHT, 1)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun gamesSquareAmoled31() = games31("games_square_amoled", ThemeMode.AMOLED, 1)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun gamesPhoneLight31() = games31("games_phone_light", ThemeMode.LIGHT, 2)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun gamesPhoneAmoled31() = games31("games_phone_amoled", ThemeMode.AMOLED, 2)

    /** Every second line on every page, in 16:9 with the panel: of those with words of their own none ends in "…". */
    private fun secondLines(name: String, pad: Int) = real(name, library { quick(it).copy(controllerMode = pad, startScreen = 1, confirmLetter = "B") }, rows = true, open = { vm -> vm.openSettingsPage(SettingsPages.VIEWS) }, then = { vm, settle ->
        val mine = app.hearth.home.ui.firelight.FireSettingWords.run { listOf(SOUNDS_SUB, VOLUME_SUB, VIBRATION_SUB, ANIMATIONS_SUB, LAYOUT_SUB, LETTER_SUB, CHANGED_SUB, SETUP_SUB) } + listOf("What Hearth opens with", "Home leads back to it", "None installed", "To read your games", "Allow in Android settings", "Lists and closes running apps")
        val seen = mutableSetOf<String>()
        for (pg in listOf(SettingsPages.VIEWS, SettingsPages.LOOK, SettingsPages.CONTROLS, SettingsPages.SYSTEM)) {
            rule.runOnUiThread { vm.settingsPage = pg }; settle(600)
            repeat(26) { seen += mine.filter { m -> rule.onAllNodes(has(m), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }; org.junit.Assert.assertEquals(emptyList<String>(), cut().filter { it in mine }); press(down); settle(60) }
        }
        org.junit.Assert.assertEquals("all were there", emptyList<String>(), mine - seen - setOf("To read your games"))
    })
    @Test fun secondLinesWide31() = secondLines("real_second_lines", 1)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun secondLines4331() = secondLines("real_second_lines_43", 1)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun secondLinesSquare31() = secondLines("real_second_lines_square", 1)

    // "Looking for new games: SNES" is whole or has no platform
    private fun looking(name: String, system: String) = real(name, library(), open = { vm -> vm.busy = AppViewModel.LOOKING + ": " + system }, then = { vm, settle ->
        fun check(where: String) { org.junit.Assert.assertEquals(where, emptyList<String>(), cut().filter { AppViewModel.LOOKING in it }); org.junit.Assert.assertTrue(where, rule.onAllNodes(androidx.compose.ui.test.hasText(AppViewModel.LOOKING, substring = true), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()) }
        org.junit.Assert.assertEquals("the sign has no platform", 1, workSigns(AppViewModel.LOOKING).size)
        val before = shown(system); rule.runOnUiThread { vm.dialog = Dlg.Work }; settle(500); check("in the window"); org.junit.Assert.assertEquals("the window names the platform", before + 1, shown(system)); rule.runOnUiThread { vm.back() }; settle(500)
        rule.runOnUiThread { vm.qamTab = "activity"; vm.qam = true }; settle(900); check("in the quick menu")
        rule.runOnUiThread { vm.qam = false }; settle(900)
    })
    private val longest by lazy { Catalog.systems.maxBy { it.name.length }.name }
    @Test fun lookingWide31() = looking("real_looking", "SNES")
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun lookingPhone31() = looking("real_phone_looking", "SNES")
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun lookingPhoneLong31() = looking("real_phone_looking_long", "$longest and everything that was ever made for it")
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun lookingSquareLong31() = looking("real_looking_square_long", "$longest and everything that was ever made for it")

    /** "Skip tour" stands right beside "Back", "Next" at the far right, or alone below. */
    private fun tourRow(name: String, one: Boolean) = real(name, artLibrary { it.copy(controllerMode = 2) }, then = { vm, settle ->
        rule.runOnUiThread { vm.startTour() }; settle(700); rule.runOnUiThread { vm.tourGo(1) }; settle(900)
        fun of(w: String) = tagged().single { w in texts(it) }.boundsInRoot
        val den = tagged().first().layoutInfo.density.density; val (b, s, n) = listOf(of("Back"), of("Skip tour"), of("Next"))
        val card = rule.onNodeWithTag("tour-card").fetchSemanticsNode().boundsInRoot
        org.junit.Assert.assertEquals("beside it", b.right + 8 * den, s.left, 2f); org.junit.Assert.assertEquals(b.top, s.top, 2f)
        org.junit.Assert.assertEquals("at the far right: $n $card", card.right - 20 * den, n.right, 2f)
        if (one) org.junit.Assert.assertEquals("one line", b.top, n.top, 2f) else org.junit.Assert.assertTrue("below", n.top >= b.bottom)
    })
    @Test fun tourRowWide31() = tourRow("real_tour_row", true)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun tourRow4331() = tourRow("real_tour_row_43", true)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun tourRowPhone31() = tourRow("real_tour_row_phone", true)

    /** The chime is for news, and never comes together with the sound of a press. */
    @Test fun chimes31() = real("real_chimes", artLibrary { it.copy(firstRunDone = true) }, then = { vm, settle ->
        val S = app.hearth.home.ui.firelight.FireSound.Select; val N = app.hearth.home.ui.firelight.FireSound.Notify
        val heard = mutableListOf<app.hearth.home.ui.firelight.FireSound>()
        fun wait(what: String, ok: () -> Boolean) { for (i in 1..200) { if (ok()) return; Thread.sleep(20); settle(20) }; org.junit.Assert.fail("$what: $heard ${vm.updateAnswer} ${vm.update} ${vm.hostStopped} ${vm.hostFront}") }
        fun sounds(what: String, vararg want: app.hearth.home.ui.firelight.FireSound, done: () -> Boolean = { true }, act: () -> Unit) {
            rule.runOnUiThread { vm.toast = null; vm.leaveWindows() }; settle(300); Thread.sleep(650); heard.clear()
            rule.runOnUiThread { act() }; settle(50); wait(what, done); Thread.sleep(50); settle(200)
            org.junit.Assert.assertEquals(what, want.toList(), heard.toList())
        }
        fun press(act: () -> Unit) = Sounds.tap(S) { act() }
        val looking = app.hearth.home.ui.firelight.FireUpdateAnswer.Looking; val apk = java.io.File(org.robolectric.RuntimeEnvironment.getApplication().cacheDir, "update.apk")
        fun u(newer: Boolean) = UpdateInfo("9.9", "x", "y", "", prerelease = false, newer = newer)
        vm.mayInstall = { true }; Sounds.heard = { heard += it }
        try {
            // updates
            for ((what, answer) in listOf<Pair<String, () -> UpdateInfo>>("found" to { u(true) }, "up to date" to { u(false) }, "no connection" to { throw java.io.IOException("offline") })) {
                Updater.testCheck = { Thread.sleep(150); answer() }; vm.update = null
                sounds("Check for updates: $what", S, N, done = { vm.updateAnswer != looking && heard.size > 1 }) { press { vm.checkUpdate() } }
            }
            Updater.testCheck = { u(true) }; vm.update = null
            sounds("nobody asked: the look itself is silent", done = { vm.update != null }) { vm.checkUpdate(false) }
            sounds("found by itself: the message chimes", N) { vm.tellUpdate() }
            Updater.testDownload = { Thread.sleep(300); apk.writeText("x"); apk }
            sounds("the download starts silently, its end chimes once", S, N, done = { vm.download == null && vm.busy == null && heard.size > 1 }) { press { vm.installUpdate() } }
            vm.download = AppViewModel.Download("x", "", 0.52f, own = true)
            sounds("still downloading", S) { press { vm.pressUpdate() } }; org.junit.Assert.assertEquals("Still downloading, 52%", vm.toast)
            vm.download = null; Updater.testDownload = { Thread.sleep(150); throw java.io.IOException("offline") }
            sounds("it did not work", S, N, done = { vm.toast != null }) { press { vm.installUpdate() } }
            sounds("a question that opens by itself", N) { vm.ask(Dlg.Confirm("Update without a backup?", "Why", yes = "Update anyway") {}) }
            sounds("one that a press opens", S) { press { vm.dialog = Dlg.Confirm("Remove SNES?", "Why", yes = "Remove") {} } }
            // messages
            sounds("an ember, in place of the press", N) { press { vm.say("Done") } }; sounds("a coal", N) { press { vm.fail("No") } }
            sounds("an explanation right after a press", S) { press { vm.tell("The folders already exist") } }
            sounds("one that comes later", N) { vm.tell("No missing artwork found") }; sounds("the answer to Stop") { vm.tell("Stopped. Found 2 covers", answer = true) }
            // not on the screen, or a game over it
            vm.hostStopped = true
            sounds("another app is in front") { vm.say("Done"); vm.ask(Dlg.Info("T", "t")) }; vm.hostStopped = false
            vm.gameStarted(sampleEmulator()); vm.hostFront = false
            sounds("a game has just come over Hearth") { vm.say("Done"); vm.fail("No") }
            vm.hostFront = true; sounds("back in front", N) { vm.say("Done") }
            sounds("another window of Android's over Hearth, no game", N) { vm.hostFront = false; vm.say("Root access allowed"); vm.hostFront = true }
            rule.runOnUiThread { vm.toast = null; vm.leaveWindows() }; settle(400)
        } finally { Sounds.heard = null; Updater.testCheck = null; Updater.testDownload = null; vm.hostStopped = false; vm.hostFront = true }
    })

    /** Hearth has its own sizes and doesn't follow Android's text size: with the largest letters a page is the same, pixel by pixel. */
    @Test fun largeLetters31() {
        org.robolectric.RuntimeEnvironment.setFontScale(2f)
        try { real("real_large_letters", library(), rows = true) { vm -> vm.openSettingsPage(SettingsPages.LOOK) } } finally { org.robolectric.RuntimeEnvironment.setFontScale(1f) }
    }
    @Test fun normalLetters31() = real("real_normal_letters", library(), rows = true) { vm -> vm.openSettingsPage(SettingsPages.LOOK) }

    // both small windows of a game's menu, and the one behind "Download again": nothing is cut, and no line below a name breaks
    private fun smallWindows(name: String, pad: Int) = real(name, artLibrary { it.copy(controllerMode = pad, perGameEmulator = true, gameGrid = true) }, open = snes, then = { vm, settle ->
        val g = vm.gameById("snes-2")!!; val menu = Dlg.GameMenu(g)
        fun lines() = rule.onAllNodes(androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult), useUnmergedTree = true).fetchSemanticsNodes().filter { it.layoutInfo.isPlaced }.mapNotNull { n ->
            val out = mutableListOf<androidx.compose.ui.text.TextLayoutResult>(); n.config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult].action!!(out); out.firstOrNull()?.let { it.layoutInput.text.text to (it.lineCount > 1 || it.isLineEllipsized(0)) }
        }
        fun whole(vararg want: String) { val all = lines(); for (w in want) { val at = all.filter { it.first == w }; org.junit.Assert.assertTrue("$w is there: ${all.map { it.first }}", at.isNotEmpty()); org.junit.Assert.assertTrue("$w is in one line", at.any { !it.second }) } }
        fun show(d: Dlg, what: String) { rule.runOnUiThread { vm.leaveWindows(); vm.dialog = menu; if (d !== menu) vm.dialog = d }; settle(800); rule.onRoot().captureRoboImage("build/screens/${name}_$what.png") }
        show(Dlg.GamePart(menu, false), "art"); whole("Artwork and details", "EarthBound", "Change artwork", "Cover, background and logo", "Download again", "Replaces artwork, details or both", "Change name", "The right name finds better artwork")
        show(Dlg.GamePart(menu, true), "how"); whole("How it plays", "EarthBound", "Emulator", "Platform default", "Launch method", "If it does not start")
        rule.runOnUiThread { vm.leaveWindows(); vm.renameGame(g, "Earthbound Zero") }; settle(300); show(Dlg.GamePart(menu, false), "named"); whole("Your own name. Clear it to undo", "Earthbound Zero")
        rule.runOnUiThread { vm.leaveWindows(); vm.askAgain("EarthBound", false) {} }; settle(800); whole("Download again", "EarthBound", "Artwork", "Cover, background and logo", "Details", "Release date, genre, description and more", "Both")
    })
    @Test fun smallWindows31() = smallWindows("real_windows", 1)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun smallWindows4331() = smallWindows("real_windows_43", 1)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun smallWindowsSquare31() = smallWindows("real_windows_square", 1)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun smallWindowsPhone31() = smallWindows("real_windows_phone", 2)
    @Test @Config(qualifiers = "w1280dp-h576dp-land-mdpi") fun smallWindowsSide31() = smallWindows("real_windows_side", 2)

    // the window "Artwork for …" lies over the bar: on every tab a whole row of pictures with the edge of its focus stands clear of the soft ends, above the buttons
    private fun artWindow(name: String, pad: Int, shape: String = "2:3", long: Boolean = false) = real(name + "_logo", artLibrary { it.copy(controllerMode = pad, gameGrid = true) }.withLogo().let { d -> d.copy(
        systems = d.systems.map { it.copy(artRatio = shape) }, meta = if (!long) d.meta else d.meta + ("snes-2" to d.meta["snes-2"]!!.copy(titleOverride = "The Legend of the Lantern Keepers and the Long Winter Road to the Northern Sea")),
    ) }, open = { vm ->
        snes(vm); vm.testCandidates = { k -> List(18) { i -> CoverCandidate("file://$k$i", if (k == "cover") picture("k${i % 9}", 200, 300, hues[i % 9]) else picture("w${i % 9}", 640, 360, hues[i % 9]), "Test") } }
        vm.dialog = Dlg.Cover(vm.gameById("snes-2")!!)
    }, then = { vm, settle ->
        val den = tagged().first().layoutInfo.density.density; val root = rule.onRoot().fetchSemanticsNode().size
        fun pictures() = rule.onAllNodes(androidx.compose.ui.test.hasContentDescription("Picture", substring = true) or androidx.compose.ui.test.hasContentDescription("Cover"), useUnmergedTree = true).fetchSemanticsNodes().filter { it.layoutInfo.isPlaced }
        fun t(tab: String) = !tab.startsWith("Cover")
        fun whole(tab: String) {
            repeat(6) { Thread.sleep(40); settle(150) }
            val done = tagged().filter { "Done" in texts(it) }.maxBy { it.boundsInRoot.top }.boundsInRoot
            org.junit.Assert.assertTrue("$tab: the buttons are on the screen $done", done.bottom <= root.height)
            val seen = pictures().filter { kotlin.math.abs(it.boundsInRoot.height - it.size.height) < 1.5f && it.size.height > 40 * den }
            org.junit.Assert.assertTrue("$tab: a whole picture, " + pictures().map { it.boundsInRoot to it.size }, seen.isNotEmpty())
            val first = seen.minOf { it.boundsInRoot.top }; val row = seen.filter { it.boundsInRoot.top < first + 2 }
            org.junit.Assert.assertTrue("$tab: a whole row, ${row.size}", row.size >= if (root.height > root.width && t(tab)) 1 else 2)
            org.junit.Assert.assertTrue("$tab: with room for its focus above the buttons", row.maxOf { it.boundsInRoot.bottom } + 12 * den <= done.top)
        }
        org.junit.Assert.assertEquals("its hints are gone", emptyList<String>(), hintsShown("Select")); org.junit.Assert.assertTrue("and the page's draw nothing", pad == 2 || covered(vm))
        for (t in listOf("Cover", "Wide cover", "Background", "Logo")) {
            pad(Pad.R1, settle); whole(t)
            if (t == "Cover") {
                // further down too: the row with the focus is whole
                if (pad == 1) {
                    val one = app.hearth.home.ui.LastFocus.bounds!!; press(down); settle(400); whole("$t, further down"); val f = app.hearth.home.ui.LastFocus.bounds!!
                    org.junit.Assert.assertEquals("the focus is on a whole picture: $one $f", one.height, f.height, 3f); press(up); settle(400)
                }
                rule.onRoot().captureRoboImage("build/screens/${name}_cover.png")
            }
        }
    })
    @Test fun artWindow31() = artWindow("real_art", 1)
    @Test fun artWindowLong31() = artWindow("real_art_long", 1, long = true)
    @Test fun artWindowSquareCovers31() = artWindow("real_art_ones", 1, "1:1")
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun artWindow4331() = artWindow("real_art_43", 1)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun artWindowSquare31() = artWindow("real_art_square", 1)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun artWindowPhone31() = artWindow("real_art_phone", 2)
    @Test @Config(qualifiers = "w1280dp-h576dp-land-mdpi") fun artWindowSide31() = artWindow("real_art_side", 2)

    // ---- 0.3.0-rc32
    /** The page after a crash, drawn as MainActivity shows it: nothing of Hearth is loaded. In [theme]s, with a controller and by finger. */
    @OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
    private fun stoppedPage(shape: String) {
        val context = org.robolectric.RuntimeEnvironment.getApplication()
        android.provider.Settings.System.putString(context.contentResolver, android.provider.Settings.System.TIME_12_24, "24")
        @Suppress("DEPRECATION") context.sendStickyBroadcast(android.content.Intent(android.content.Intent.ACTION_BATTERY_CHANGED).putExtra("level", 82).putExtra("scale", 100))
        val clock = java.util.Calendar.getInstance().apply { set(2026, 0, 15, 16, 48, 0) }.timeInMillis
        val state = androidx.compose.runtime.mutableStateOf(ThemeMode.DARK to true)
        var copied = 0; var on = 0
        rule.setContent {
            val now = state.value
            val input = androidx.compose.ui.platform.LocalInputModeManager.current
            androidx.compose.runtime.LaunchedEffect(now) { input.requestInputMode(if (now.second) androidx.compose.ui.input.InputMode.Keyboard else androidx.compose.ui.input.InputMode.Touch) }
            androidx.compose.runtime.CompositionLocalProvider(app.hearth.home.ui.LocalClock provides { clock }) {
                androidx.compose.runtime.key(now) { app.hearth.home.ui.StoppedPage(Crash.Look(now.first, 0, false, ""), { copied++; true }, { on++ }, now.second) }
            }
        }
        fun settle(ms: Long) { org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(ms)); rule.mainClock.advanceTimeBy(ms); rule.waitForIdle() }
        for (theme in listOf(ThemeMode.DARK, ThemeMode.LIGHT, ThemeMode.AMOLED)) for (pad in listOf(true, false)) {
            rule.runOnUiThread { state.value = theme to pad }; settle(700)
            org.junit.Assert.assertEquals("$theme $pad: nothing is cut", emptyList<String>(), cut())
            val root = rule.onRoot().fetchSemanticsNode().size
            for (w in listOf("Hearth stopped", "Something went wrong the last time. Your games and settings are safe.")) { val b = box(w); org.junit.Assert.assertTrue("$w $b", b.top >= 0 && b.bottom <= root.height && b.left >= 0 && b.right <= root.width) }
            val (go, copy) = listOf("Continue", "Copy details").map { w -> tagged().single { w in texts(it) } }
            org.junit.Assert.assertTrue("side by side", go.boundsInRoot.right < copy.boundsInRoot.left && copy.boundsInRoot.bottom <= root.height)
            if (pad) org.junit.Assert.assertEquals("it has the focus", listOf("Continue"), texts(focusedNode()))
            rule.onRoot().captureRoboImage("build/screens/stopped_${shape}_${theme.name.lowercase()}_${if (pad) "pad" else "touch"}.png")
        }
        // by finger: the message, 12 above whatever is there, covers no button
        val c = tagged().single { "Copy details" in texts(it) }.boundsInRoot
        rule.onRoot().performTouchInput { click(c.center) }; settle(400); org.junit.Assert.assertEquals(1, copied)
        val m = box("Copied"); org.junit.Assert.assertFalse("$m $c", m.overlaps(c))
        rule.onRoot().captureRoboImage("build/screens/stopped_${shape}_copied.png")
        // it waits: nothing goes on by itself
        settle(60_000); org.junit.Assert.assertEquals(0, on)
        val g = tagged().single { "Continue" in texts(it) }.boundsInRoot.center
        rule.onRoot().performTouchInput { click(g) }; settle(300); org.junit.Assert.assertEquals(1, on)
    }
    @Test fun stoppedWide32() = stoppedPage("wide")
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun stopped4332() = stoppedPage("43")
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun stoppedSquare32() = stoppedPage("square")
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun stoppedPhone32() = stoppedPage("phone")
    @Test @Config(qualifiers = "w1280dp-h576dp-land-mdpi") fun stoppedSide32() = stoppedPage("side")

    /** The sign for running work in its one place: after the time on a phone held upright, at the left of the bar everywhere else. It comes and goes without moving the focus or anything on the page. */
    private fun work(shape: String, pad: Int) = real("real_work_${shape}_under", artLibrary { quick(it).copy(controllerMode = pad) }, then = { vm, settle ->
        val root = rule.onRoot().fetchSemanticsNode().size; val upright = root.height > root.width; val unit = unit
        // Hearth's own button: on a square screen only its icon, on every page and also without work, and "Apps" is still read out
        fun own(what: String) { if (pad != 1) return; val b = rule.onAllNodes(androidx.compose.ui.test.SemanticsMatcher("Apps") { n -> n.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription) { null }?.singleOrNull() == "Apps" }, useUnmergedTree = true).fetchSemanticsNodes().filter { it.layoutInfo.isPlaced && it.boundsInRoot.top > root.height * 0.85f }.maxBy { it.boundsInRoot.width }.boundsInRoot.width / unit
            org.junit.Assert.assertTrue("$what: $b", if (shape == "square") b < 60 else b > 80) }
        fun off() { rule.runOnUiThread { vm.busy = null; vm.download = null; vm.stoppable = false }; settle(500) }
        fun file(n: String) = "build/screens/real_work_${shape}_$n.png"
        fun look() = Triple(texts(focusedNode()), vm.tabsPlace, tagged().map { it.boundsInRoot })
        fun run(n: String, words: String, start: () -> Unit) {
            settle(500); val before = look(); val cutBefore = cut(); val page = bitmap("build/work_${shape}_$n.png")
            rule.runOnUiThread { start() }; settle(150); org.junit.Assert.assertEquals("$n: not at once", 0, workSigns(words).size); settle(500)
            val s = workSigns(words).single().boundsInRoot
            org.junit.Assert.assertEquals("$n: focus, tabs and buttons stay", before, look()); org.junit.Assert.assertEquals("$n: no title is cut", cutBefore, cut())
            org.junit.Assert.assertTrue("$n: in its place: $s", if (upright) s.bottom <= 36 * unit && s.left < root.width / 2 else s.top >= root.height - 57 * unit && s.left < root.width / 2)
            for (b in tagged()) org.junit.Assert.assertFalse("$n: ${texts(b)} ${b.boundsInRoot} $s", b.boundsInRoot.overlaps(s))
            differs(n, page, bitmap(file(n)), 
                // by touch the search has Android's cursor, which blinks right below the strip
                if (n == "search" && upright) s.inflate(8 * unit).let { Rect(it.left, it.top, it.right, 64 * unit) } else s.inflate(8 * unit))
            off(); org.junit.Assert.assertEquals(0, workSigns(words).size); org.junit.Assert.assertEquals("$n: and afterwards", before, look())
        }
        own("Home"); if (pad == 1) org.junit.Assert.assertTrue("X is there", "Options" in hintsShown("Options"))
        run("home_scan", AppViewModel.LOOKING) { vm.busy = AppViewModel.LOOKING }
        run("home", "Artwork 112 of 1112") { vm.busy = "Artwork 112 of 1112"; vm.stoppable = true }
        rule.runOnUiThread { snes(vm) }; settle(900); repeat(6) { Thread.sleep(50); settle(200) }; rule.onRoot().captureRoboImage(file("games_without")); own("a platform"); run("games", AppViewModel.LOOKING) { vm.busy = AppViewModel.LOOKING + ": SNES" }
        run("games_percent", "Artwork 48 of 112") { vm.busy = "Artwork 48 of 112"; vm.stoppable = true }
        rule.runOnUiThread { vm.openSettingsPage(SettingsPages.VIEWS) }; run("settings", "Downloading 52%") { vm.busy = "Downloading Cauldron"; vm.download = AppViewModel.Download("Cauldron", "Downloading", 0.52f) }
        rule.runOnUiThread { vm.open(Screen.Search) }; settle(700); run("search", "Artwork 48 of 112") { vm.busy = "Artwork 48 of 112" }
        rule.runOnUiThread { vm.open(Screen.Apps) }; settle(700); run("apps", "Artwork 48 of 112") { vm.busy = "Artwork 48 of 112" }
        rule.runOnUiThread { vm.goHome() }; settle(900)
        // a finger opens the window, and it is no focus stop
        rule.runOnUiThread { vm.busy = "Artwork 48 of 112"; vm.stoppable = true }; settle(700)
        val at = workSigns("Artwork 48 of 112").single().boundsInRoot.center; rule.onRoot().performTouchInput { click(at) }; settle(600)
        org.junit.Assert.assertEquals(Dlg.Work, vm.dialog); org.junit.Assert.assertEquals(1, shown("Stop"))
        org.junit.Assert.assertEquals("with a window it leaves the bar, in the strip it stays", if (upright) 1 else 0, workSigns("Artwork 48 of 112").size)
        rule.onRoot().captureRoboImage(file("window"))
        // what can't be stopped has only Close
        rule.runOnUiThread { vm.stoppable = false; vm.busy = AppViewModel.LOOKING + ": SNES" }; settle(500); org.junit.Assert.assertEquals(0, shown("Stop")); org.junit.Assert.assertTrue(shown("Close") >= 1)
        rule.onRoot().captureRoboImage(file("window_close"))
        // B closes it and stops nothing; when the work is over it goes by itself
        rule.runOnUiThread { vm.stoppable = true; vm.back() }; settle(500); org.junit.Assert.assertNull(vm.dialog); org.junit.Assert.assertNotNull(vm.busy)
        rule.runOnUiThread { vm.dialog = Dlg.Work }; settle(500); rule.runOnUiThread { vm.busy = null; vm.stoppable = false }; settle(1500); org.junit.Assert.assertNull(vm.dialog)
        // not while a game starts
        rule.runOnUiThread { vm.busy = "Artwork 48 of 112"; vm.launching = "EarthBound" }; settle(600); org.junit.Assert.assertEquals(0, workSigns("Artwork 48 of 112").size); rule.runOnUiThread { vm.launching = null }
        rule.runOnUiThread { vm.dialog = Dlg.Confirm("Remove SNES?", "Hearth forgets this platform, its covers and favorites. Your files are not touched.", yes = "Remove") {} }; settle(800)
    })
    /** A game's page with a background picture: while work runs it is the same page to the pixel, with no sign. Only a phone held upright has it, in the strip. */
    private fun workGame(shape: String, pad: Int) = real("real_work_${shape}_game", artLibrary { show(quick(it)).copy(controllerMode = pad) }.withLogo().let { d -> d.copy(meta = d.meta + ("snes-2" to d.meta["snes-2"]!!.copy(hero = picture("workgame", 640, 360, 0xFF40688C)))) },
        open = { vm -> snes(vm); vm.open(Screen.Game("snes-2")) }, then = { vm, settle ->
        val root = rule.onRoot().fetchSemanticsNode().size; val upright = root.height > root.width; val words = "Artwork 48 of 112"; val unit = unit
        settle(700); repeat(6) { Thread.sleep(50); settle(200) }; val buttons = tagged().map { it.boundsInRoot }; val page = bitmap("build/work_game_$shape.png")
        // the case itself: on a wide screen the last line stands at the height of the hints
        if (shape == "wide" || shape == "side") org.junit.Assert.assertTrue("the last line is beside the hints", tag("game-played")!!.bottom > root.height - 57 * unit)
        rule.runOnUiThread { vm.busy = words; vm.stoppable = true }; settle(900)
        val signs = workSigns(words).map { it.boundsInRoot }; org.junit.Assert.assertEquals("$shape: signs", if (upright) 1 else 0, signs.size); org.junit.Assert.assertEquals("$shape: nothing moves", buttons, tagged().map { it.boundsInRoot })
        if (upright) org.junit.Assert.assertTrue("in the strip: $signs", signs.single().bottom <= 36 * unit)
        differs("$shape: a game's page", page, bitmap("build/work_game_${shape}_on.png"), if (upright) signs.single().inflate(8 * unit) else Rect.Zero)
    })
    @Test fun workGameWide33() = workGame("wide", 1)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun workGame4333() = workGame("43", 1)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun workGameSquare33() = workGame("square", 1)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun workGamePhone33() = workGame("phone", 2)
    @Test @Config(qualifiers = "w1280dp-h576dp-land-mdpi") fun workGameSide33() = workGame("side", 2)

    /** Nothing but what lies in [at] is different in two pictures. */
    private fun differs(what: String, a: android.graphics.Bitmap, b: android.graphics.Bitmap, at: Rect) {
        val x = IntArray(a.width * a.height).also { a.getPixels(it, 0, a.width, 0, 0, a.width, a.height) }; val y = IntArray(x.size).also { b.getPixels(it, 0, a.width, 0, 0, a.width, a.height) }
        val out = x.indices.filter { i -> x[i] != y[i] && !at.contains(Offset((i % a.width).toFloat(), (i / a.width).toFloat())) }
        org.junit.Assert.assertTrue("$what: only the sign differs, not ${out.size} pixels from ${out.firstOrNull()?.let { it % a.width to it / a.width }} to ${out.lastOrNull()?.let { it % a.width to it / a.width }}, sign $at", out.isEmpty())
    }
    @Test fun workWide32() = work("wide", 1)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun work4332() = work("43", 1)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun workSquare32() = work("square", 1)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun workPhone32() = work("phone", 2)
    @Test @Config(qualifiers = "w1280dp-h576dp-land-mdpi") fun workSide32() = work("side", 2)

    /** The header while work goes on: every part stays where it is, and the open platform is whole. [late]: a 12-hour time and a full battery. */
    private fun beside(name: String, pad: Int, late: Boolean, change: (Settings) -> Settings = { it }) = real("real_beside_$name", artLibrary { change(quick(it)).copy(controllerMode = pad) }, then = { vm, settle ->
        val context = org.robolectric.RuntimeEnvironment.getApplication()
        if (late) {
            android.provider.Settings.System.putString(context.contentResolver, android.provider.Settings.System.TIME_12_24, "12")
            @Suppress("DEPRECATION") context.sendStickyBroadcast(android.content.Intent(android.content.Intent.ACTION_BATTERY_CHANGED).putExtra("level", 100).putExtra("scale", 100))
        }
        rule.runOnUiThread { snes(vm) }; settle(1200); repeat(6) { Thread.sleep(50); settle(200) }
        fun words() = rule.onAllNodes(androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsProperties.Text), useUnmergedTree = true).fetchSemanticsNodes().filter { it.layoutInfo.isPlaced && it.boundsInRoot.height > 0 && it.boundsInRoot.top < 110 }
        fun header() = words().map { texts(it).first() to it.boundsInRoot } + tagged().filter { it.boundsInRoot.top < 110 }.map { "button" to it.boundsInRoot }
        val (time, battery) = if (late) "4:48 PM" to "100%" else "16:48" to "82%"
        fun at(t: String) = words().filter { n -> texts(n).any { it.replace('\u202f', ' ') == t } }
        for (t in listOf(time, battery)) { val c = at(t).single().boundsInRoot.center; rule.onRoot().performTouchInput { click(c) }; settle(300); org.junit.Assert.assertNull("without work", vm.dialog) }
        fun whole(what: String) { val n = words().filter { "SNES" in texts(it) }.minByOrNull { it.boundsInRoot.left }!!; org.junit.Assert.assertEquals("$what: the open platform is whole: ${n.boundsInRoot}", n.size.width.toFloat(), n.boundsInRoot.width, 1f) }
        rule.onRoot().captureRoboImage("build/screens/real_beside_${name}_without.png")
        val before = header(); whole("without work"); fun stays(what: String) = org.junit.Assert.assertEquals("$what: nothing in the header moves", before, header().filter { it in before })
        for (busy in listOf("Artwork 48 of 112", "Artwork 1112 of 1112", "Importing")) {
            rule.runOnUiThread { vm.busy = busy; vm.stoppable = true }; settle(700); whole(busy); stays(busy)
            org.junit.Assert.assertEquals("$busy: once, and read out", 1, workSigns(busy).size)
            rule.runOnUiThread { vm.busy = null; vm.stoppable = false }; settle(500); org.junit.Assert.assertEquals("$busy is over", before, header())
        }
        rule.runOnUiThread { vm.busy = "Artwork 48 of 112"; vm.stoppable = true }; settle(700)
        val s = workSigns("Artwork 48 of 112").single().boundsInRoot
        // a finger on the sign, and on the time before it in the strip
        for (c in listOfNotNull(s.center, if (s.top < 60) at(time).single().boundsInRoot.center else null)) {
            rule.onRoot().performTouchInput { click(c) }; settle(500); org.junit.Assert.assertEquals("$c", Dlg.Work, vm.dialog); stays("with the window open")
            rule.runOnUiThread { vm.back() }; settle(500); org.junit.Assert.assertNotNull(vm.busy); stays("after the window")
        }
    })
    @Test fun besideWide32() = beside("wide", 1, late = false)
    @Test fun besideWideLate32() = beside("wide_late", 1, late = true)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun beside4332() = beside("43", 1, late = false)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun beside43Late32() = beside("43_late", 1, late = true)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun beside43Showcase32() = beside("43_showcase", 1, late = false) { it.copy(gameStyle = 1) }
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun beside43Plain32() = beside("43_no_menu", 1, late = false) { it.copy(qam = false) }
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun besideSquare32() = beside("square", 1, late = false)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun besideSquareLate32() = beside("square_late", 1, late = true)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun besideSquarePlain32() = beside("square_no_menu", 1, late = false) { it.copy(qam = false) }
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun besidePhone32() = beside("phone", 2, late = false)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun besidePhoneLate32() = beside("phone_late", 2, late = true)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun besidePhonePad32() = beside("phone_pad", 1, late = false)
    @Test @Config(qualifiers = "w1280dp-h576dp-land-mdpi") fun besideSide32() = beside("side", 2, late = false)

    /** L1 and R1 beside the platform tabs: there or not for the whole screen, whichever platform is open, whatever the battery says and while work goes on. [signs]: whether they have room. */
    private fun keysBeside(name: String, signs: Boolean, twelve: Boolean = false, long: Boolean = false, change: (Settings) -> Settings = { it }) = real("real_keys_${name}_last", artLibrary { change(quick(it)).copy(controllerMode = 1) }.let { d ->
        if (!long) d else d.copy(systems = d.systems.map { if (it.id == "n64" || it.id == "switch") it.copy(id = "my-" + it.id, name = "WWWWWWWWWW" + it.id) else it }, games = d.games.mapKeys { (k, _) -> if (k == "n64" || k == "switch") "my-$k" else k }.mapValues { (k, v) -> if (k.startsWith("my-")) v.map { it.copy(systemId = k) } else v })
    }, then = { vm, settle ->
        val context = org.robolectric.RuntimeEnvironment.getApplication()
        fun battery(n: Int) { @Suppress("DEPRECATION") context.sendStickyBroadcast(android.content.Intent(android.content.Intent.ACTION_BATTERY_CHANGED).putExtra("level", n).putExtra("scale", 100)) }
        if (twelve) android.provider.Settings.System.putString(context.contentResolver, android.provider.Settings.System.TIME_12_24, "12")
        rule.runOnUiThread { snes(vm) }; settle(1200)
        fun words() = rule.onAllNodes(androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsProperties.Text), useUnmergedTree = true).fetchSemanticsNodes().filter { it.layoutInfo.isPlaced && it.boundsInRoot.width > 0 && it.boundsInRoot.top < 110 }
        fun there(t: String) = words().count { t in texts(it) }
        val last = vm.cycleIds().last()
        val long1 = if (long) listOf("my-n64") else emptyList()
        for (id in listOf(vm.cycleIds().first(), "snes") + long1 + last) for (level in listOf(5, 100)) {
            battery(level); rule.runOnUiThread { vm.switchPlatform(id) }; settle(31_000); repeat(4) { Thread.sleep(50); settle(200) }
            val what = "$name, $id, $level%"
            org.junit.Assert.assertEquals(what, 1, there("$level%"))
            org.junit.Assert.assertEquals("$what: L1", if (signs) 1 else 0, there("L1")); org.junit.Assert.assertEquals("$what: R1", if (signs) 1 else 0, there("R1"))
            val label = when (id) { "__fav" -> "Favorites"; "snes" -> "SNES"; else -> if (long) "WWWWWWWWWW" else "Switch" }
            // where two have the same name, the open one is the one in view
            val n = words().filter { label in texts(it) }.maxByOrNull { it.boundsInRoot.width }!!
            org.junit.Assert.assertEquals("$what: the beginning can be read", n.positionInRoot.x, n.boundsInRoot.left, 1f)
            if (!label.startsWith("WWW")) org.junit.Assert.assertEquals("$what: whole", n.size.width.toFloat(), n.boundsInRoot.width, 1f)
            val before = words().map { texts(it) to it.boundsInRoot }
            rule.runOnUiThread { vm.busy = "Artwork 48 of 112"; vm.stoppable = true }; settle(700)
            org.junit.Assert.assertEquals("$what: work moves nothing", before, words().map { texts(it) to it.boundsInRoot }.filter { it.first != listOf("42%") }) // the sign's own number
            rule.runOnUiThread { vm.busy = null; vm.stoppable = false }; settle(500)
            // behind an open window nothing moves, and the back button keeps its place
            rule.runOnUiThread { vm.dialog = Dlg.Confirm("Remove SNES?", "Your files are not touched.", yes = "Remove") {} }; settle(500)
            org.junit.Assert.assertEquals("$what: with a window", before, words().map { texts(it) to it.boundsInRoot }.filter { it in before }); rule.runOnUiThread { vm.back() }; settle(500)
            org.junit.Assert.assertEquals("$what: after a window", before, words().map { texts(it) to it.boundsInRoot })
            val short = when (id) { "__fav" -> "first"; "snes" -> "middle"; "my-n64" -> "long"; else -> "last" }
            if (level == 100 && id != last) rule.onRoot().captureRoboImage("build/screens/real_keys_${name}_$short.png")
        }
        // the buttons work as before, with and without their signs
        val order = vm.cycleIds(); rule.runOnUiThread { vm.switchPlatform("snes") }; settle(900)
        rule.runOnUiThread { InputBus.events.tryEmit(Pad.R1) }; settle(900); org.junit.Assert.assertEquals("R1", order[order.indexOf("snes") + 1], (vm.current as Screen.Games).systemId)
        rule.runOnUiThread { InputBus.events.tryEmit(Pad.L1) }; settle(900); org.junit.Assert.assertEquals("L1", "snes", (vm.current as Screen.Games).systemId)
        rule.runOnUiThread { vm.switchPlatform(last) }; settle(900)
    })
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun keysSquare32() = keysBeside("square", false)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun keysSquareTwelve32() = keysBeside("square_12h", false, twelve = true)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun keysSquarePlain32() = keysBeside("square_no_menu", false) { it.copy(qam = false) }
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun keysSquarePlainTwelve32() = keysBeside("square_no_menu_12h", false, twelve = true) { it.copy(qam = false) }
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun keysSquareLong32() = keysBeside("square_long", false, twelve = true, long = true)
    @Test fun keysWide32() = keysBeside("wide", true, twelve = true)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun keys4332() = keysBeside("43", true, twelve = true)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun keysPhone32() = keysBeside("phone", true, twelve = true)
    @Test @Config(qualifiers = "w1280dp-h576dp-land-mdpi") fun keysSide32() = keysBeside("side", true, twelve = true)

    @Test fun workWords32() {
        fun w(b: String?, d: AppViewModel.Download? = null) = app.hearth.home.ui.work(b, d)?.let { it.words + " | " + it.title + " | " + it.detail }
        org.junit.Assert.assertNull(w(null))
        org.junit.Assert.assertEquals("Artwork 48 of 112 | Artwork | 48 of 112", w("Artwork 48 of 112"))
        org.junit.Assert.assertEquals("Artwork 3 of 112 | Artwork | Super Nintendo, 3 of 112", w("Covers Super Nintendo 3 of 112"))
        org.junit.Assert.assertEquals("Details 3 of 9 | Details | Nintendo 64, 3 of 9", w("Details Nintendo 64 3 of 9"))
        org.junit.Assert.assertEquals("Copying 3 of 340 | Copying | 3 of 340", w("Copying files 3 of 340"))
        org.junit.Assert.assertEquals("Looking for new games | Looking for new games | SNES", w("Looking for new games: SNES"))
        org.junit.Assert.assertEquals("Getting artwork and details | Getting artwork and details | Getting artwork and details for EarthBound", w("Getting artwork and details for EarthBound"))
        org.junit.Assert.assertEquals("Uninstalling | Uninstalling | Uninstalling Chrome", w("Uninstalling Chrome"))
        org.junit.Assert.assertEquals("Downloading 43% | Downloading | Cauldron", w("Downloading Cauldron", AppViewModel.Download("Cauldron", "", 0.43f)))
        org.junit.Assert.assertEquals("Downloading | Downloading | Cauldron", w("Downloading Cauldron", AppViewModel.Download("Cauldron", "")))
    }

    /** The menu on X as the Start menu: the page's bar stays, X closes it again, both end on one line, and it stands still from the first picture on. */
    private fun onX(name: String, pad: Int = 1, change: (Settings) -> Settings = { it }) = real("real_onx_${name}_game", more { change(quick(it)).copy(controllerMode = pad, perGameEmulator = true, gameGrid = true) }, open = snes, then = { vm, settle ->
        fun hints() = hintsShown(*pageWords, "Apps", "Select", "Back", "Search")
        fun send(p: Pad) { rule.runOnUiThread { InputBus.events.tryEmit(p) }; settle(600) }
        val root = rule.onRoot().fetchSemanticsNode().size; val h = root.height
        val line = h - (if (pad == 1 || root.width > h * 1.5f) 60 else 84) * unit
        val page = hints()
        if (pad == 1) {
            send(Pad.START); org.junit.Assert.assertEquals("the Start menu's line", line, tag("menu-start").bottom - 12 * unit, 1.5f); org.junit.Assert.assertEquals(page, hints())
            send(Pad.START); org.junit.Assert.assertNull("Start closes it, and the same press doesn't open it again", vm.dialog)
            send(Pad.START); org.junit.Assert.assertTrue("the next one does", (vm.dialog as Dlg.Pick).menu); send(Pad.X); org.junit.Assert.assertTrue("X isn't its button", vm.dialog is Dlg.Pick); send(Pad.START)
            send(Pad.X); org.junit.Assert.assertTrue(vm.dialog is Dlg.GameMenu); org.junit.Assert.assertEquals("the page's hints stay", page, hints())
            org.junit.Assert.assertTrue("\"X Options\" is lit", vm.menuLit && vm.tourTargets["hint-X"] != null && vm.tourTargets["key-X"] != null)
            send(Pad.START); org.junit.Assert.assertTrue("Start isn't its button", vm.dialog is Dlg.GameMenu)
            send(Pad.X); org.junit.Assert.assertNull("X closes it, and the same press doesn't open it again", vm.dialog)
            org.junit.Assert.assertEquals("the focus is back", "snes-2", vm.focusMemory["snes"])
        }
        val g = vm.gameById("snes-2")!!
        for ((n, d) in listOf("many rows" to Dlg.GameMenu(g), "few rows" to Dlg.PlatformMenu("snes"))) {
            firstPicture(vm, d, "menu-x"); val first = tag("menu-x"); rule.mainClock.autoAdvance = true; settle(800)
            org.junit.Assert.assertEquals("$n: in its place from the first picture on", first, tag("menu-x")); org.junit.Assert.assertEquals("$n: on the line", line, tag("menu-x").bottom, 1.5f); org.junit.Assert.assertTrue("$n: ${tag("menu-x")}", tag("menu-x").top >= 0)
            if (d is Dlg.PlatformMenu) rule.onRoot().captureRoboImage("build/screens/real_onx_${name}_platform.png")
            if (pad == 1) { tapAbove("Play", settle); org.junit.Assert.assertNull("a tap on a dimmed hint only closes it", vm.dialog); org.junit.Assert.assertNull(vm.launching) } else { rule.runOnUiThread { vm.back() }; settle(500) }
        }
        // the two windows behind it: on the same line with their own hints, on a phone held upright in the middle as before
        for (how in listOf(true, false)) {
            val menu = Dlg.GameMenu(g); rule.runOnUiThread { vm.dialog = menu }; settle(500); rule.runOnUiThread { vm.dialog = Dlg.GamePart(menu, how) }; settle(800); val b = tag("part")
            if (h > root.width) org.junit.Assert.assertTrue("$b", b.center.y in h * 0.4f..h * 0.6f) else org.junit.Assert.assertEquals("$how", line, b.bottom, 1.5f)
            org.junit.Assert.assertTrue("$b", b.top >= 0); if (pad == 1) { org.junit.Assert.assertEquals(listOf("Select", "Back"), hintsShown("Select", "Back")); org.junit.Assert.assertTrue(covered(vm)) }
            rule.onRoot().captureRoboImage("build/screens/real_onx_${name}_${if (how) "how" else "art"}.png"); rule.runOnUiThread { vm.leaveWindows() }; settle(500)
        }
        // on a page without the row of buttons the same line
        rule.runOnUiThread { vm.open(Screen.Game(g.id)) }; settle(900); rule.runOnUiThread { vm.dialog = Dlg.GameMenu(g) }; settle(800); org.junit.Assert.assertEquals("on a game's page", line, tag("menu-x").bottom, 1.5f)
        rule.runOnUiThread { vm.back() }; settle(500); rule.runOnUiThread { vm.back() }; settle(900)
        rule.runOnUiThread { vm.busy = "Artwork 48 of 112"; vm.stoppable = true }; settle(700)
        if (pad == 1) send(Pad.X) else { rule.runOnUiThread { vm.dialog = Dlg.GameMenu(g) }; settle(800) }
        org.junit.Assert.assertTrue("also while work goes on", vm.dialog is Dlg.GameMenu); org.junit.Assert.assertEquals("the sign stays, dimmed", 1, workSigns("Artwork 48 of 112").size)
    })
    @Test fun onXWide33() = onX("wide")
    @Test fun onXWideLight33() = onX("light") { it.copy(theme = ThemeMode.LIGHT) }
    @Test fun onXWideAmoled33() = onX("amoled") { it.copy(theme = ThemeMode.AMOLED) }
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun onX4333() = onX("43")
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun onXSquare33() = onX("square")
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun onXSquareTouch33() = onX("square_touch", 2)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun onXPhone33() = onX("phone", 2)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun onXPhonePad33() = onX("phone_pad")
    @Test @Config(qualifiers = "w1280dp-h576dp-land-mdpi") fun onXSide33() = onX("side", 2)

    /** A finger that holds on the item itself lights nothing in the bar. */
    @Test fun onXByFinger33() = real("real_onx_finger", artLibrary { it.copy(controllerMode = 1, gameGrid = true) }, open = snes, then = { vm, settle ->
        rule.runOnUiThread { vm.byTouch = true; vm.dialog = Dlg.GameMenu(vm.gameById("snes-2")!!) }; settle(800); org.junit.Assert.assertFalse(vm.menuLit)
    })

    /** The Start menu with Hearth's own rows: the first picture and the last are the same. */
    private fun startStill(shape: String) = real("real_start_still_$shape", more { quick(it).copy(controllerMode = 1, rootGranted = true) }, open = snes, then = { vm, settle ->
        // once to have the menu as it is made
        rule.runOnUiThread { InputBus.events.tryEmit(Pad.START) }; settle(600); val menu = vm.dialog as Dlg.Pick; rule.runOnUiThread { vm.back() }; settle(600)
        fun rows() = menu.options.map { o -> rule.onAllNodes(has(o), useUnmergedTree = true).fetchSemanticsNodes().filter { it.layoutInfo.isPlaced }.maxOfOrNull { it.positionInRoot.y } }
        firstPicture(vm, menu, "menu-start"); val first = tag("menu-start") to rows(); rule.mainClock.autoAdvance = true; settle(900); org.junit.Assert.assertEquals(first, tag("menu-start") to rows())
    })
    @Test fun startStillWide33() = startStill("wide")
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun startStill4333() = startStill("43")
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun startStillSquare33() = startStill("square")
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun startStillPhone33() = startStill("phone")
    @Test @Config(qualifiers = "w1280dp-h576dp-land-mdpi") fun startStillSide33() = startStill("side")

    /** Beside artwork, details, a scan and a download the buttons work. While everything is read and written back whole, or moved, they do nothing, as before. */
    @Test fun buttonsBesideWork33() = real("real_buttons_beside_work", artLibrary { it.copy(controllerMode = 1) }, open = snes, then = { vm, settle ->
        fun send(p: Pad) { rule.runOnUiThread { InputBus.events.tryEmit(p) }; settle(600) }
        fun fav() = vm.data.value.meta["snes-2"]!!.favorite
        for (busy in listOf("Artwork 48 of 112", "Covers SNES 3 of 9", "Backgrounds SNES 3 of 9", "Details SNES 3 of 9", "Replacing SNES 3 of 9", "Getting artwork for EarthBound", AppViewModel.LOOKING, AppViewModel.LOOKING + ": SNES", "Downloading Cauldron", "Downloading and verifying")) {
            rule.runOnUiThread { vm.busy = busy }; settle(400); val was = fav(); send(Pad.Y); org.junit.Assert.assertEquals("$busy: Y works", !was, fav())
            send(Pad.X); org.junit.Assert.assertTrue("$busy: X works", vm.dialog is Dlg.GameMenu); send(Pad.X); send(Pad.START); org.junit.Assert.assertTrue("$busy: Start works", vm.dialog is Dlg.Pick); send(Pad.START)
            send(Pad.R1); org.junit.Assert.assertEquals("$busy: R1 works", "psx", (vm.current as Screen.Games).systemId); send(Pad.L1); org.junit.Assert.assertEquals("$busy: L1 works", "snes", (vm.current as Screen.Games).systemId)
        }
        fun nothing(what: String) {
            val was = fav(); for (p in listOf(Pad.Y, Pad.X, Pad.START, Pad.R1, Pad.L1)) { send(p); org.junit.Assert.assertNull("$what: $p", vm.dialog); org.junit.Assert.assertEquals("$what: $p", "snes", (vm.current as Screen.Games).systemId) }
            org.junit.Assert.assertEquals("$what: no favorite is set", was, fav())
        }
        for (busy in listOf("Importing", "Looking at the folders", "Moving files 3 of 9", "Copying files 3 of 9", "Uninstalling Chrome", "Waiting for the root question", "Closing apps")) { rule.runOnUiThread { vm.busy = busy }; settle(400); nothing(busy) }
        // also when something else ends, or goes on, beside the import
        val over = kotlinx.coroutines.CompletableDeferred<Unit>()
        rule.runOnUiThread { vm.busy = null; vm.holding { (vm as androidx.lifecycle.ViewModel).viewModelScope.launch { over.await() } } }; settle(300); nothing("held, and another job has just ended")
        rule.runOnUiThread { vm.busy = "Artwork 48 of 112" }; settle(300); nothing("held, beside artwork")
        rule.runOnUiThread { vm.busy = null; over.complete(Unit) }; settle(600); send(Pad.X); org.junit.Assert.assertTrue("and then they work again", vm.dialog is Dlg.GameMenu)
    })

    /** A narrow screen used only by touch has neither strip nor bar: the sign stands in a pill at the bottom left, above the buttons or in the corner. At the end of every page that scrolls it covers nothing, and a page that can't scroll has none. */
    private fun pill(shape: String) = real("real_pill_${shape}_settings", artLibrary { quick(it).copy(controllerMode = 2, gameGrid = true) }, open = snes, then = { vm, settle ->
        val words = "Artwork 48 of 112"; val root = rule.onRoot().fetchSemanticsNode().size
        fun on() { rule.runOnUiThread { vm.busy = words; vm.stoppable = true }; settle(800) }
        fun off() { rule.runOnUiThread { vm.busy = null; vm.stoppable = false }; settle(600) }
        fun page(n: String, go: () -> Unit) {
            off(); rule.runOnUiThread { go() }; settle(1000); repeat(4) { Thread.sleep(50); settle(200) }
            // to the end of the page, by finger
            fun places() = rule.onAllNodes(androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsProperties.Text), useUnmergedTree = true).fetchSemanticsNodes().filter { it.layoutInfo.isPlaced }.map { texts(it) to it.boundsInRoot }
            var was = places(); for (i in 1..80) { rule.onRoot().performTouchInput { down(Offset(width * 0.6f, height * 0.62f)); for (k in 1..8) { advanceEventTime(8); moveTo(Offset(width * 0.6f, height * (0.62f - 0.37f * k / 8))) }; up() }; settle(900); val now = places(); if (now == was) break; was = now }
            val before = tagged().map { it.boundsInRoot }; on(); val s = workSigns(words).single().boundsInRoot
            org.junit.Assert.assertTrue("$n: at the bottom left: $s", s.left < 60 && s.top > root.height * 0.6f); org.junit.Assert.assertEquals("$n: nothing moves", before, tagged().map { it.boundsInRoot })
            val all = rule.onAllNodes(androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsProperties.Text), useUnmergedTree = true).fetchSemanticsNodes().filter { it.layoutInfo.isPlaced && it.boundsInRoot.width > 0 && it.boundsInRoot.height > 0 && texts(it) != listOf("42%") }
            org.junit.Assert.assertEquals("$n: covers no words at the end", emptyList<String>(), all.filter { it.boundsInRoot.overlaps(s) }.map { "" + texts(it) + it.boundsInRoot }); org.junit.Assert.assertEquals("$n: and no button", emptyList<Rect>(), tagged().map { it.boundsInRoot }.filter { it.overlaps(s) })
            rule.onRoot().captureRoboImage("build/screens/real_pill_${shape}_$n.png")
        }
        page("grid") { }
        val s = workSigns(words).single().boundsInRoot; org.junit.Assert.assertTrue("above the buttons: $s", s.bottom < box("Apps").top)
        rule.onRoot().performTouchInput { click(s.center) }; settle(600); org.junit.Assert.assertEquals(Dlg.Work, vm.dialog); rule.runOnUiThread { vm.back() }; settle(500)
        page("list") { vm.set { it.copy(gameGrid = false) } }
        page("cards") { vm.set { it.copy(gameCards = true) } }
        page("search") { vm.query = "a"; vm.open(Screen.Search) }; page("nothing_found") { vm.query = "zzz" }
        page("apps") { vm.goHome(); vm.open(Screen.Apps) }; page("platform") { vm.open(Screen.SystemEdit("snes")) }
        page("settings_home") { vm.goHome(); vm.open(Screen.Settings) }; page("page") { vm.openSettingsPage(SettingsPages.LIBRARY) }
        page("licences") { vm.dialog = Dlg.Licences() }; page("licence") { (vm.dialog as Dlg.Licences).open = 0 }
        // a game's page doesn't scroll, and its buttons stand in the corner
        off(); rule.runOnUiThread { vm.dialog = null; vm.goHome(); vm.open(Screen.Game("snes-2")) }; settle(1000); on(); org.junit.Assert.assertEquals("no sign on a game's page", 0, workSigns(words).size)
        rule.onRoot().captureRoboImage("build/screens/real_pill_${shape}_game.png")
        rule.runOnUiThread { vm.openSettingsPage(SettingsPages.VIEWS) }; settle(900)
    })
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun pillSquare33() = pill("square")
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun pill4333() = pill("43")

    /** The licences and one of them, in every shape: the sign stands on them too, once. */
    private fun licencesWork(shape: String, pad: Int) = real("real_work_${shape}_licence", artLibrary { quick(it).copy(controllerMode = pad) }, then = { vm, settle ->
        rule.runOnUiThread { vm.openSettingsPage(SettingsPages.SYSTEM) }; settle(700); rule.runOnUiThread { vm.dialog = Dlg.Licences(); vm.busy = "Artwork 48 of 112" }; settle(1000)
        org.junit.Assert.assertEquals(1, workSigns("Artwork 48 of 112").size); rule.onRoot().captureRoboImage("build/screens/real_work_${shape}_licences.png")
        rule.runOnUiThread { (vm.dialog as Dlg.Licences).open = 0 }; settle(700); org.junit.Assert.assertEquals(1, workSigns("Artwork 48 of 112").size)
    })
    @Test fun licencesWorkWide33() = licencesWork("wide", 1)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun licencesWork4333() = licencesWork("43", 1)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun licencesWorkSquare33() = licencesWork("square", 1)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun licencesWorkPhone33() = licencesWork("phone", 2)
    @Test @Config(qualifiers = "w1280dp-h576dp-land-mdpi") fun licencesWorkSide33() = licencesWork("side", 2)

    /** In the setup everything stays as it was: the pill with "Stop", and the card of a download. */
    @Test fun workInTheSetup32() = real("real_work_setup", setupData(1) { it.copy(controllerMode = 1) }, then = { vm, settle ->
        rule.runOnUiThread { vm.busy = "Copying files 48 of 112"; vm.stoppable = true }; settle(700)
        org.junit.Assert.assertEquals(1, shown("Stop")); org.junit.Assert.assertEquals(0, workSigns("Copying 48 of 112").size)
        rule.runOnUiThread { vm.stoppable = false; vm.busy = "Downloading Cauldron"; vm.download = AppViewModel.Download("Cauldron", "Downloading", 0.52f) }; settle(700); org.junit.Assert.assertEquals(1, shown("Cauldron"))
        rule.runOnUiThread { vm.download = null; vm.busy = "Copying files 48 of 112"; vm.stoppable = true }; settle(700)
    })

    private fun bitmap(path: String): android.graphics.Bitmap { val f = java.io.File(path); rule.onRoot().captureRoboImage(f); return android.graphics.BitmapFactory.decodeFile(f.path) }

    /** "See-through menus": each surface off and on in Dark, Light and AMOLED. What only offers a list is glass with the switch on, a question and everything with buttons never. */
    private fun through(what: String, theme: ThemeMode) = real("real_through_${what}_${theme.name.lowercase()}_on", artLibrary { quick(it).copy(theme = theme, gameGrid = true) }, open = snes, then = { vm, settle ->
        val name = "${what}_${theme.name.lowercase()}"
        val file = java.io.File("build/page-through-$name.png"); rule.onRoot().captureRoboImage(file)
        app.hearth.home.ui.firelight.FireStill.test = app.hearth.home.ui.firelight.FireTestStill(android.graphics.BitmapFactory.decodeFile(file.path))
        val menu = Dlg.GameMenu(vm.gameById("snes-2")!!)
        fun show() {
            rule.runOnUiThread {
                when (what) {
                    "start" -> InputBus.events.tryEmit(Pad.START)
                    "x" -> vm.dialog = menu
                    "part" -> { vm.dialog = menu; vm.dialog = Dlg.GamePart(menu, how = false) }
                    "view" -> app.hearth.home.ui.openViews(vm, app.hearth.home.ui.gameViews(vm))
                    "sort" -> vm.dialog = Dlg.Pick("Sort by", listOf("A to Z", "Last played", "Most played"), 0) {}
                    "method" -> vm.dialog = Dlg.LaunchMethod(vm.gameById("snes-2"), "snes")
                    "question" -> vm.dialog = Dlg.Confirm("Reset times played?", "\"EarthBound\" starts again at zero.", true, yes = "Reset") {}
                    else -> { vm.qamTab = "quick"; vm.qam = true }
                }
            }
            settle(800)
            if (what == "half") rule.onRoot().performTouchInput {
                val reach = vm.qamSlide.reach; val a = Offset(width - reach - 6f, height / 2f); down(a)
                for (i in 1..20) { advanceEventTime(45); moveTo(a.copy(x = a.x + reach * 0.4f * i / 20), delayMillis = 0) }
            }
        }
        fun hide() { if (what == "half") { rule.onRoot().performTouchInput { up() }; settle(600) }; rule.runOnUiThread { vm.leaveWindows(); if (vm.qamUp) vm.leaveQam() }; settle(600) }
        show(); val off = bitmap("build/screens/real_through_${name}_off.png"); hide()
        rule.runOnUiThread { vm.set { it.copy(seeThrough = true) } }; settle(300)
        show(); val on = bitmap("build/page-through-$name-on.png")
        val same = off.sameAs(on)
        org.junit.Assert.assertEquals("$name: glass", what != "question" && theme != ThemeMode.AMOLED, !same)
    })
    @Test fun throughStart32() = through("start", ThemeMode.DARK)
    @Test fun throughStartLight32() = through("start", ThemeMode.LIGHT)
    @Test fun throughStartAmoled32() = through("start", ThemeMode.AMOLED)
    @Test fun throughX32() = through("x", ThemeMode.DARK)
    @Test fun throughXLight32() = through("x", ThemeMode.LIGHT)
    @Test fun throughXAmoled32() = through("x", ThemeMode.AMOLED)
    @Test fun throughPart32() = through("part", ThemeMode.DARK)
    @Test fun throughPartLight32() = through("part", ThemeMode.LIGHT)
    @Test fun throughPartAmoled32() = through("part", ThemeMode.AMOLED)
    @Test fun throughView32() = through("view", ThemeMode.DARK)
    @Test fun throughViewLight32() = through("view", ThemeMode.LIGHT)
    @Test fun throughViewAmoled32() = through("view", ThemeMode.AMOLED)
    @Test fun throughSort32() = through("sort", ThemeMode.DARK)
    @Test fun throughSortLight32() = through("sort", ThemeMode.LIGHT)
    @Test fun throughSortAmoled32() = through("sort", ThemeMode.AMOLED)
    @Test fun throughMethod32() = through("method", ThemeMode.DARK)
    @Test fun throughMethodLight32() = through("method", ThemeMode.LIGHT)
    @Test fun throughMethodAmoled32() = through("method", ThemeMode.AMOLED)
    @Test fun throughQuestion32() = through("question", ThemeMode.DARK)
    @Test fun throughQuestionLight32() = through("question", ThemeMode.LIGHT)
    @Test fun throughQuestionAmoled32() = through("question", ThemeMode.AMOLED)
    @Test fun throughQuick32() = through("quick", ThemeMode.DARK)
    @Test fun throughQuickLight32() = through("quick", ThemeMode.LIGHT)
    @Test fun throughQuickAmoled32() = through("quick", ThemeMode.AMOLED)
    @Test fun throughHalf32() = through("half", ThemeMode.DARK)
    @Test fun throughHalfLight32() = through("half", ThemeMode.LIGHT)
    @Test fun throughHalfAmoled32() = through("half", ThemeMode.AMOLED)

    /** A list, a solid window from it, back to the list: one still of the page for all of them. */
    @Test @Config(shadows = [NoPixelCopy::class]) fun oneStillForAll32() = real("real_through_back", artLibrary { it.copy(gameGrid = true, seeThrough = true) }, open = snes, then = { vm, settle ->
        app.hearth.home.ui.firelight.FireStill.test = null
        val was = app.hearth.home.ui.firelight.FireStills.taken
        val menu = Dlg.GameMenu(vm.gameById("snes-2")!!)
        rule.runOnUiThread { vm.dialog = menu }; settle(600)
        rule.runOnUiThread { vm.dialog = Dlg.GamePart(menu, how = false) }; settle(600)
        rule.runOnUiThread { vm.dialog = Dlg.Cover(vm.gameById("snes-2")!!) }; settle(1500)
        rule.runOnUiThread { vm.back() }; settle(600); org.junit.Assert.assertTrue("" + vm.dialog, vm.dialog is Dlg.GamePart)
        org.junit.Assert.assertEquals("taken once", was + 1, app.hearth.home.ui.firelight.FireStills.taken)
        rule.runOnUiThread { vm.leaveWindows() }; settle(900)
        app.hearth.home.ui.firelight.FireStill.test = app.hearth.home.ui.firelight.FireTestStill(null)
    })

    /** Each window in its line of the table. */
    @Test fun glassOrSolid32() {
        val g = GameEntry("a", "snes", "A", "/a"); fun glass(d: Dlg) = app.hearth.home.ui.isGlass(d)
        val pick = Dlg.Pick("Sort by", listOf("a"), 0) {}
        for (d in listOf(pick, Dlg.LaunchMethod(g, "snes"), Dlg.GamePart(Dlg.GameMenu(g), true))) org.junit.Assert.assertTrue("$d", glass(d))
        for (d in listOf(pick.copy(solid = true), Dlg.LaunchMethod(g, "snes", solid = true), Dlg.Confirm("a", "b", yes = "Yes") {}, Dlg.Emulator("snes", null), Dlg.AddSystem, Dlg.Cover(g), Dlg.Info("a", "b"), Dlg.Keys(), Dlg.AddApps, Dlg.ReplaceOptions,
            Dlg.ReplacePlatforms(2, false), Dlg.TwoFolders, Dlg.CreateFolder, Dlg.MatchSticks, Dlg.SetupSystem("snes"), Dlg.EmuDetail("a"), Dlg.LaunchHelp(g, "a", "b"), Dlg.InstallEmulator("a"), Dlg.FileAccess, Dlg.NotifAccess, Dlg.Work, Dlg.Update, Dlg.About)) org.junit.Assert.assertFalse("$d", glass(d))
    }

    /** The lists that stay solid, opened the way the player opens them, and the two windows whose B takes something back. */
    @Test fun solidLists32() = real("real_sticks_cancel", artLibrary(), open = snes, then = { vm, settle ->
        fun solid(what: String) = org.junit.Assert.assertTrue(what, (vm.dialog as Dlg.Pick).solid)
        rule.runOnUiThread { vm.askAgain("EarthBound") {} }; solid("Download again"); rule.runOnUiThread { vm.dialog = null }; settle(300)
        rule.runOnUiThread { vm.learnConfirm(android.view.KeyEvent.KEYCODE_BUTTON_A) }; solid("Which letter"); rule.runOnUiThread { vm.dialog = null }; settle(300)
        rule.runOnUiThread { vm.dialog = Dlg.SetupSystem("snes") }; settle(700); org.junit.Assert.assertEquals("the button and the hint", 2, shown("Cancel")); org.junit.Assert.assertEquals(0, shown("Back"))
        rule.runOnUiThread { vm.dialog = Dlg.MatchSticks }; settle(700); org.junit.Assert.assertEquals(2, shown("Cancel")); org.junit.Assert.assertEquals(0, shown("Back"))
    })

    /** The dimmed layer covers the bar too, with one darkness: beside the hints the lower edge is as dark as what is right above the bar. */
    private fun dimmed(name: String, pad: Int, theme: ThemeMode, small: Boolean) = real(name, artLibrary { it.copy(controllerMode = pad, theme = theme, gameGrid = true) }, open = snes, then = { vm, settle ->
        fun shot() = bitmap("build/page-$name.png")
        val page = shot(); rule.runOnUiThread { vm.dialog = if (small) Dlg.GameMenu(vm.gameById("snes-2")!!) else Dlg.Confirm("Remove SNES?", "The games stay in their folder.", yes = "Remove") {} }; settle(800); val open = shot()
        fun light(b: android.graphics.Bitmap, x: Int, y: Int) = b.getPixel(x, y).let { android.graphics.Color.red(it) + android.graphics.Color.green(it) + android.graphics.Color.blue(it) }
        // at the very left nothing stands, in the page and in its bar
        val x = 4; val low = page.height - 4; val high = (page.height * 0.5f).toInt()
        if (theme == ThemeMode.DARK) org.junit.Assert.assertTrue("the bar is dimmed: ${light(page, x, low)} ${light(open, x, low)}", light(open, x, low) < light(page, x, low) - 2)
        val edge = (page.height - 56 * (rule.onRoot().fetchSemanticsNode().let { tagged().first().layoutInfo.density.density })).toInt()
        org.junit.Assert.assertTrue("no edge above the bar: ${light(open, x, edge - 3)} ${light(open, x, edge + 3)}", kotlin.math.abs(light(open, x, edge - 3) - light(open, x, edge + 3)) <= 6)
        // a tap beside the hints still does nothing
        if (pad == 1) { rule.onRoot().performTouchInput { click(Offset(4f, height - 4f)) }; settle(300); if (small) org.junit.Assert.assertNull("beside the menu on X a tap closes it, as beside the Start menu", vm.dialog) else org.junit.Assert.assertNotNull(vm.dialog)
            if (small) { rule.runOnUiThread { vm.dialog = Dlg.GameMenu(vm.gameById("snes-2")!!) }; settle(800) } }
        org.junit.Assert.assertTrue(high > 0)
    })
    @Test fun dimmedWide32() = dimmed("real_dimmed", 1, ThemeMode.DARK, false)
    @Test fun dimmedLight32() = dimmed("real_dimmed_light", 1, ThemeMode.LIGHT, false)
    @Test fun dimmedAmoled32() = dimmed("real_dimmed_amoled", 1, ThemeMode.AMOLED, false)
    @Test fun dimmedX32() = dimmed("real_dimmed_x", 1, ThemeMode.DARK, true)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun dimmed4332() = dimmed("real_dimmed_43", 1, ThemeMode.DARK, false)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun dimmedSquare32() = dimmed("real_dimmed_square", 1, ThemeMode.DARK, true)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun dimmedPhone32() = dimmed("real_dimmed_phone", 1, ThemeMode.DARK, false)
    @Test @Config(qualifiers = "w1280dp-h576dp-land-mdpi") fun dimmedSide32() = dimmed("real_dimmed_side", 1, ThemeMode.LIGHT, true)

    /** The names of the settings' pages are whole beside the quick menu's button, the long one in smaller letters where it has to be. */
    private fun titles(name: String, pad: Int) = real(name, artLibrary { quick(it).copy(controllerMode = pad) }, open = { vm -> vm.openSettingsPage(0) }, then = { vm, settle ->
        for (i in app.hearth.home.ui.settingsCards.indices) { rule.runOnUiThread { vm.settingsPage = i }; settle(500); val t = app.hearth.home.ui.settingsCards[i].title; org.junit.Assert.assertFalse("$t is cut", t in cut()) }
        rule.runOnUiThread { vm.settingsPage = SettingsPages.VIEWS }; settle(600)
    })
    @Test fun titlesWide32() = titles("real_title", 1)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun titles4332() = titles("real_title_43", 1)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun titlesSquare32() = titles("real_title_square", 1)
    @Test @Config(qualifiers = "w576dp-h1280dp-port-mdpi") fun titlesPhone32() = titles("real_title_phone", 2)

    /** The tile "Continue" without a picture: a name that doesn't fit is smaller, every other one stays as it is. */
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun continueSquare32() = real("real_continue_square", library(), then = { _, _ -> org.junit.Assert.assertFalse("Super Metroid" in cut()) })

    /** The first step of the setup is whole on 4:3 and square screens, with the small logo. */
    private fun firstStep(name: String, pad: Int) = real(name, setupData(0) { it.copy(controllerMode = pad, qam = true) }, then = { _, _ ->
        org.junit.Assert.assertEquals(emptyList<String>(), cut()); val root = rule.onRoot().fetchSemanticsNode().size
        for (n in rule.onAllNodes(androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsProperties.VerticalScrollAxisRange)).fetchSemanticsNodes()) org.junit.Assert.assertEquals("it scrolls", 0f, n.config[androidx.compose.ui.semantics.SemanticsProperties.VerticalScrollAxisRange].maxValue(), 0.5f)
        val t = box("Welcome to Hearth"); org.junit.Assert.assertTrue("$t", t.top > 40 && t.bottom < root.height)
    })
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun firstStep4332() = firstStep("real_first_step_43", 1)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun firstStep43Touch32() = firstStep("real_first_step_43_touch", 2)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun firstStepSquare32() = firstStep("real_first_step_square", 1)
    @Test @Config(qualifiers = "w720dp-h720dp-mdpi") fun firstStepSquareTouch32() = firstStep("real_first_step_square_touch", 2)

    /** The row "See-through menus" stands right below the theme, off at first, and can be used on AMOLED. */
    @Test fun seeThroughRow32() = real("real_look_amoled", library { it.copy(theme = ThemeMode.AMOLED) }, open = { vm -> vm.openSettingsPage(SettingsPages.LOOK) }, keys = List(4) { androidx.compose.ui.input.key.Key.DirectionDown }, then = { vm, settle ->
        org.junit.Assert.assertFalse(Settings().seeThrough); org.junit.Assert.assertTrue("" + texts(focusedNode()), FireSettingWords.SEE_THROUGH in texts(focusedNode())); org.junit.Assert.assertTrue(FireSettingWords.SEE_THROUGH_AMOLED in texts(focusedNode()))
        press(enter); settle(300); org.junit.Assert.assertTrue(vm.data.value.settings.seeThrough); press(enter); settle(300)
    })
}

/** The tests above, dealt out to four classes, so the build can run them side by side. Every test is in exactly one of them: a new one goes in by itself. */
class FirelightShotsTest1 : FirelightShotsTest()
class FirelightShotsTest2 : FirelightShotsTest()
class FirelightShotsTest3 : FirelightShotsTest()
class FirelightShotsTest4 : FirelightShotsTest()

class PartRunner(private val type: Class<*>) : RobolectricTestRunner(type) {
    override fun getChildren(): MutableList<org.junit.runners.model.FrameworkMethod> {
        val mine = type.simpleName.last().digitToInt() - 1
        return super.getChildren().filter { Math.floorMod(it.method.name.hashCode(), 4) == mine }.toMutableList()
    }
}
