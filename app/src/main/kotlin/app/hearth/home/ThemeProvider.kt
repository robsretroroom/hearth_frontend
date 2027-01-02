package app.hearth.home

import app.hearth.home.ui.firelight.HearthFolder
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.res.Configuration
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import app.hearth.home.ui.accentColors
import app.hearth.home.ui.accentNames
import app.hearth.home.ui.palette
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.util.Locale

/** What Hearth shares with other apps: its theme, the accent colour, the button that confirms, how loud the sounds are, the shapes of the covers, and where the Hearth folder and the games are, how much pictures are blurred, and whether menus are see-through. Nothing else. */
data class SharedLook(val theme: ThemeMode, val accent: Int, val swapped: Boolean, val folder: String = "", val games: String = "", val volume: Int = 60, val shapes: String = "", val letter: String = "", val blur: Int = 12, val seeThrough: Boolean = false)

/** Keeps the shared look in a small file of its own, so [ThemeProvider] can answer without the rest of Hearth. */
object ThemeShare {
    /** The sounds' volume, 0 to 100. */
    const val COLUMN_VOLUME = "soundVolume"
    /** The covers' shapes, see [shapes]. */
    const val COLUMN_SHAPES = "coverShapes"
    /** The letter printed on the button that confirms, "A" or "B"; empty while the player was not asked. */
    const val COLUMN_LETTER = "confirmLetter"
    /** How much the pictures behind the screens are blurred, 0 to 30. */
    const val COLUMN_BLUR = "backgroundBlur"
    /** "See-through menus", 0 or 1. */
    const val COLUMN_SEE_THROUGH = "seeThrough"
    internal fun prefs(ctx: Context) = ctx.getSharedPreferences("shared-look", Context.MODE_PRIVATE)
    private fun look(d: AppData) = d.settings.let { s -> SharedLook(s.theme, s.accent, s.nintendoLayout, s.suiteFolder, s.romRoot, s.uiVolume.coerceIn(0, 100), shapes(d), s.confirmLetter, s.bgBlur.coerceIn(0, 30), s.seeThrough) }

    /** "snes=4:3,nes=2:3,favorites=2:3": each system's id with the shape of its covers, and at the end the one of Favorites and Recent. */
    fun shapes(d: AppData): String = (d.systems.map { it.id to it.artRatio } + ("favorites" to d.settings.favCoverShape)).joinToString(",") { (id, shape) -> "$id=$shape" }

    /** The address without the dark parameter: the one that changes are announced on. The debug build has its own. */
    fun uri(ctx: Context): Uri = Uri.parse("content://" + ctx.packageName + ".theme/current")

    fun announce(ctx: Context) = ctx.contentResolver.notifyChange(uri(ctx), null)

    private fun saved(ctx: Context): SharedLook? {
        val p = prefs(ctx)
        // written by a Hearth that did not share all of it yet: read the app's own data instead
        if (!p.contains("shapes") || !p.contains("blur") || !p.contains("seeThrough")) return null
        val theme = ThemeMode.entries.find { it.name == p.getString("theme", null) } ?: return null
        return SharedLook(theme, p.getInt("accent", 0), p.getBoolean("swapped", false), p.getString("folder", "").orEmpty(), p.getString("games", "").orEmpty(), p.getInt("volume", 60), p.getString("shapes", "").orEmpty(), p.getString("letter", "").orEmpty(), p.getInt("blur", 12), p.getBoolean("seeThrough", false))
    }

    /** The look right now. Right after an update Hearth may not have been opened yet: then it comes from the app's own data. */
    fun read(ctx: Context): SharedLook = saved(ctx)
        ?: look(Store.of(ctx).state.value)

    /** Follows the settings for as long as Hearth runs. A change is written first and announced after that, so nobody reads the old look. */
    suspend fun follow(ctx: Context, data: Flow<AppData>) {
        data.map { look(it) }.distinctUntilChanged().collect { now ->
            if (now == saved(ctx)) return@collect
            prefs(ctx).edit().putString("theme", now.theme.name).putInt("accent", now.accent).putBoolean("swapped", now.swapped).putString("folder", now.folder).putString("games", now.games).putInt("volume", now.volume).putString("shapes", now.shapes).putString("letter", now.letter).putInt("blur", now.blur).putBoolean("seeThrough", now.seeThrough).commit()
            announce(ctx)
        }
    }
}

/**
 * Lets Cauldron, Ember and Wildfire follow Hearth's theme ("Match Hearth"). Read-only. Android starts it when an app asks, Hearth does not have to be open.
 *
 * content://app.hearth.home.theme/current?dark=1 gives one row, format 1. dark says whether the device is in dark mode, for the "Follow system" theme.
 * folder is the Hearth folder of the suite and romRoot the folder of the games, as full paths, "" when there is none (see HearthFolder). Either can be on
 * an SD card that is out right now.
 * soundVolume is the "Sound volume" setting, 0 to 100: how loud the Firelight sounds are on top of the media volume (FireSounds.volume = soundVolume / 100).
 * coverShapes is the shape of the covers, such as "snes=4:3,nes=2:3,favorites=2:3": Hearth's system ids, and favorites for Favorites and Recent.
 * confirmLetter is the letter printed on the button that confirms, "A" or "B", "" while the player was not asked (FireLetters.from takes it with confirm).
 * backgroundBlur is the "Background blur" setting, a whole number from 0 to 30 (the kit's fireBlur takes it as it is).
 * seeThrough is the switch "See-through menus", 0 or 1.
 * All of them depend on these columns: add new ones freely, but never rename or remove one without raising the format.
 */
class ThemeProvider : ContentProvider() {
    private var night = false

    private fun isNight(c: Configuration) = (c.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    override fun onCreate(): Boolean {
        context?.let { night = isNight(it.resources.configuration) }
        return true
    }

    /** Android switched between light and dark while Hearth was running. */
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val ctx = context ?: return
        val now = isNight(newConfig)
        if (now == night) return
        night = now
        if (ThemeShare.read(ctx).theme == ThemeMode.SYSTEM) ThemeShare.announce(ctx)
    }

    override fun query(uri: Uri, projection: Array<String>?, selection: String?, selectionArgs: Array<String>?, sortOrder: String?): Cursor? {
        val ctx = context ?: return null
        if (uri.path != "/current") return null
        val dark = when (uri.getQueryParameter("dark")) { "1" -> true; "0" -> false; else -> isNight(ctx.resources.configuration) }
        val look = ThemeShare.read(ctx)
        val row = row(look, dark)
        return MatrixCursor(row.map { it.first }.toTypedArray(), 1).apply {
            addRow(row.map { it.second }.toTypedArray())
            setNotificationUri(ctx.contentResolver, ThemeShare.uri(ctx))
        }
    }

    private fun row(look: SharedLook, dark: Boolean): List<Pair<String, Any>> {
        val p = palette(look.theme, look.accent, dark)
        return listOf(
            "format" to 1,
            "mode" to look.theme.name.lowercase(Locale.ROOT),
            "isDark" to if (p.dark) 1 else 0,
            "accentName" to accentNames[look.accent.coerceIn(0, accentColors.lastIndex)],
            "bg" to hex(p.bg), "surface" to hex(p.surface), "surface2" to hex(p.surface2),
            "text" to hex(p.text), "sub" to hex(p.sub), "line" to hex(p.line),
            "accent" to hex(p.accent), "onAccent" to hex(p.onAccent), "btn" to hex(p.btn),
            // by key code: bottom = BUTTON_A confirms, right = BUTTON_B confirms
            "confirm" to if (look.swapped) "right" else "bottom",
            HearthFolder.COLUMN_FOLDER to look.folder, HearthFolder.COLUMN_GAMES to look.games,
            ThemeShare.COLUMN_VOLUME to look.volume,
            ThemeShare.COLUMN_SHAPES to look.shapes,
            ThemeShare.COLUMN_LETTER to look.letter,
            ThemeShare.COLUMN_BLUR to look.blur,
            ThemeShare.COLUMN_SEE_THROUGH to if (look.seeThrough) 1 else 0,
        )
    }

    private fun hex(c: Color) = String.format(Locale.ROOT, "#%08X", c.toArgb())

    override fun getType(uri: Uri): String? = if (uri.path == "/current") "vnd.android.cursor.item/vnd.hearth.theme" else null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<String>?): Int = 0
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?): Int = 0
}
