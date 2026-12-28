package app.hearth.home

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/** Everything the app remembers lives in one JSON file in the app's private storage. */
class Store(context: Context) {
    val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val file = File(context.filesDir, "appdata.json")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    /** Written and flushed first, then renamed. */
    private val tmp = File(file.path + ".tmp")
    /** The last good copy before the current one. */
    private val last = File(file.path + ".last")
    private val writing = Any()
    private val asked = java.util.concurrent.atomic.AtomicBoolean(false)
    private var written: AppData? = null
    /** What the file could not be read from at this start, for the picture log: "" when all was well. */
    var trouble: String = ""
        private set

    val state = MutableStateFlow(load())

    /** A broken file is never taken for an empty library: the copies beside it are read, and the broken one is kept. */
    private fun load(): AppData {
        fun read(f: File): AppData? = if (f.length() == 0L) null else runCatching { json.decodeFromString<AppData>(f.readText()) }.getOrNull()
        read(file)?.let { return it }
        val there = file.exists()
        if (there) { trouble = "the library file was broken"; runCatching { file.renameTo(File(file.path + ".broken")) } }
        for (f in listOf(tmp, last)) read(f)?.let { d ->
            trouble = (if (there) "the library file was broken" else "the library file was missing") + ", the copy was used"
            return d
        }
        return AppData()
    }

    fun update(f: (AppData) -> AppData) {
        state.update(f)
        scheduleSave()
    }

    fun replace(data: AppData) {
        state.value = data
        scheduleSave()
    }

    private fun scheduleSave() {
        if (asked.getAndSet(true)) return
        scope.launch { delay(400); asked.set(false); saveNow() }
    }

    /** Writes the state of right now and says whether it is safely on the disk. One writer at a time. Not for the main thread. */
    fun saveNow(): Boolean = synchronized(writing) {
        val now = state.value
        if (now === written) return true
        runCatching {
            java.io.FileOutputStream(tmp).use { o -> o.write(json.encodeToString(now).toByteArray()); o.flush(); o.fd.sync() }
            if (file.exists()) file.renameTo(last)
            if (!tmp.renameTo(file)) throw java.io.IOException("not renamed")
            written = now
        }.isSuccess
    }

    /** JSON for backups. API keys are left out unless asked for. */
    fun exportJson(includeKeys: Boolean, data: AppData = state.value): String {
        var d = data
        if (!includeKeys) d = d.copy(settings = d.settings.copy(steamGridKey = "", gamesDbKey = "", igdbId = "", igdbSecret = "", ssUser = "", ssPass = "", ssDevId = "", ssDevPass = ""))
        return json.encodeToString(d)
    }

    fun parse(text: String): AppData = json.decodeFromString<AppData>(text)
}
