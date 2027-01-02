package app.hearth.home

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.TimeUnit

/** One app in the switcher. [shot] is the system's own picture of its last screen, when it could be read. */
data class RunningApp(val label: String, val pkg: String, val taskId: Int, val ago: String, val memory: String, val shot: Bitmap?)

/**
 * Everything that needs root. Hearth only runs commands from the fixed templates below, with a package name that was
 * checked against the installed apps and task numbers that are plain digits. Text from a profile, a backup or the
 * internet never reaches the shell.
 */
object Root {
    private val pkgRe = Regex("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+")

    /** True when a su binary exists on this device. This only looks for the file, it does not ask for root. */
    fun available(): Boolean {
        val dirs = (System.getenv("PATH") ?: "").split(':') + listOf("/system/bin", "/system/xbin", "/sbin", "/debug_ramdisk", "/product/bin", "/vendor/bin")
        return dirs.any { it.isNotBlank() && File(it, "su").exists() }
    }

    private class Out(val code: Int, val bytes: ByteArray) { val text: String get() = bytes.toString(Charsets.UTF_8) }

    private fun run(cmd: String, timeoutSec: Long, maxBytes: Int = 8_000_000): Out? = runCatching {
        val p = ProcessBuilder("su", "-c", cmd).redirectErrorStream(false).start()
        p.outputStream.close()
        p.errorStream.close()
        val buf = ByteArrayOutputStream()
        val t = Thread {
            runCatching {
                val b = ByteArray(8192)
                while (true) {
                    val n = p.inputStream.read(b)
                    if (n < 0) break
                    if (buf.size() + n > maxBytes) break
                    buf.write(b, 0, n)
                }
            }
        }
        t.start()
        if (!p.waitFor(timeoutSec, TimeUnit.SECONDS)) { p.destroyForcibly(); return@runCatching null }
        t.join(2000)
        Out(p.exitValue(), buf.toByteArray())
    }.getOrNull()

    /** Asks for root once. Magisk shows its own question. True when the shell is root. */
    fun grant(): Boolean = run("id", 45)?.let { it.code == 0 && it.text.contains("uid=0") } == true

    /** Wi-Fi and Bluetooth, fixed commands only. */
    fun setWifi(on: Boolean): Boolean = run(if (on) "svc wifi enable" else "svc wifi disable", 15)?.code == 0
    fun setBluetooth(on: Boolean): Boolean = run(if (on) "svc bluetooth enable" else "svc bluetooth disable", 15)?.code == 0
    /** The name of the connected Wi-Fi network, and the devices connected over Bluetooth that send input. Fixed commands, only read. */
    fun wifiName(): String? = run("cmd wifi status", 10)?.let { RadioNames.wifi(it.text) }
    fun bluetoothInputs(): List<String> = run("cat /proc/bus/input/devices", 10)?.let { RadioNames.inputs(it.text) }.orEmpty()
    fun setVolume(level: Int): Boolean = run("cmd media_session volume --stream 3 --set ${level.coerceIn(0, 100)}", 10)?.code == 0
    /** The stick lights' colour or their switch, see [StickLights]. Only the two known settings and values of the exact form are written; null removes the colour again. */
    fun setStickLight(key: String, value: String?): Boolean {
        val good = when (key) { StickLights.COLOR -> value == null || StickLights.COLORS.matches(value); StickLights.ENABLED -> value != null && StickLights.PAIR.matches(value); else -> false }
        if (!good) return false
        // quoted: a colour starts with #, which the shell would take for a comment
        return run(if (value == null) "settings delete system $key" else "settings put system $key '$value'", 10)?.code == 0
    }
    /** Which light settings and lights the device has, for the diagnostics. Only reads. */
    fun lightNames(): String = run("settings list system | grep -iE 'joystick|led_|light'; ls /sys/class/leds", 10)?.text.orEmpty().trim().take(1500)
    fun reboot(): Boolean = run("svc power reboot || reboot", 10)?.code == 0
    fun powerOff(): Boolean = run("svc power shutdown || reboot -p", 10)?.code == 0

    /** The valid package name, or null. Only names of installed apps are accepted by the callers. */
    fun validPackage(pkg: String): String? = pkg.takeIf { pkgRe.matches(it) && it.length < 200 }

    /** Removes an installed app without Android's own prompt. [pkg] must come from the list of installed apps. */
    fun uninstall(pkg: String): Boolean {
        val p = validPackage(pkg) ?: return false
        val out = run("pm uninstall $p", 60) ?: return false
        return out.code == 0 && out.text.contains("Success")
    }

    /** Stops an app completely. [pkg] must come from the list of installed apps. */
    fun forceStop(pkg: String): Boolean {
        val p = validPackage(pkg) ?: return false
        return run("am force-stop $p", 15)?.code == 0
    }

    /**
     * Takes the stopped app's card out of Android's recent apps. Android has no single documented command for this, so a few
     * known forms are tried one after the other. The task id is a number read from the system's own list. Not verified on every device.
     */
    fun removeTask(taskId: Int) {
        if (taskId <= 0) return
        for (cmd in listOf("cmd activity task remove $taskId", "am stack remove $taskId", "am task remove $taskId")) run(cmd, 8)
    }

    private val taskRe = Regex("Task\\{[0-9a-f]+ #(\\d+)")
    private val pkgPatterns = listOf(Regex("cmp=([\\w.]+)/"), Regex("realActivity=\\{?([\\w.]+)/"), Regex("A=\\d+:([\\w.]+)"), Regex("affinity=(?:\\d+:)?([\\w.]+)"))
    private val activeRe = Regex("lastActiveTime=(\\d+)")
    private val memRe = Regex("^\\s*([\\d,.]+)K: ([\\w.:]+) \\(pid", RegexOption.MULTILINE)

    /** Raw facts about one recent task. */
    private class Task(val id: Int, val pkg: String, val lastActive: Long)

    /** The recent tasks, newest first. Null when root is not available. */
    private fun recentTasks(): List<Task>? {
        val out = run("dumpsys activity recents", 20) ?: return null
        if (out.code != 0) return null
        val text = out.text
        val blocks = text.split(Regex("(?m)^\\s*\\* Recent #\\d+:")).drop(1)
        val seen = HashSet<String>()
        val list = ArrayList<Task>()
        for (b in blocks) {
            val head = b.take(1500)
            val id = taskRe.find(head)?.groupValues?.get(1)?.toIntOrNull() ?: continue
            val pkg = pkgPatterns.firstNotNullOfOrNull { it.find(head)?.groupValues?.get(1) } ?: continue
            if (!seen.add(pkg)) continue
            val active = activeRe.find(head)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
            list.add(Task(id, pkg, active))
        }
        return list
    }

    /** Memory use per process, in MB, from the summary of dumpsys meminfo. */
    private fun memory(): Map<String, Int> {
        val out = run("dumpsys meminfo", 25) ?: return emptyMap()
        val map = HashMap<String, Int>()
        memRe.findAll(out.text).forEach { m ->
            val kb = m.groupValues[1].replace(",", "").replace(".", "").toLongOrNull() ?: return@forEach
            val name = m.groupValues[2].substringBefore(':')
            map[name] = (map[name] ?: 0) + (kb / 1024).toInt()
        }
        return map
    }

    /** The system's own screenshot of a task, if this Android keeps one where Hearth can read it. */
    private fun snapshot(taskId: Int): Bitmap? {
        if (taskId <= 0) return null
        for (name in listOf("$taskId.jpg", "${taskId}_reduced.jpg")) {
            val out = run("cat /data/system_ce/0/snapshots/$name", 8, 4_000_000) ?: continue
            if (out.code != 0 || out.bytes.size < 500) continue
            val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
            BitmapFactory.decodeByteArray(out.bytes, 0, out.bytes.size, opts)?.let { return it }
        }
        return null
    }

    private fun agoText(lastActive: Long): String {
        if (lastActive <= 0) return ""
        val ms = android.os.SystemClock.elapsedRealtime() - lastActive
        if (ms < 0) return ""
        val m = ms / 60_000
        return when {
            m < 1 -> "just now"
            m < 60 -> "$m min ago"
            m < 60 * 24 -> (m / 60).toString() + " h ago"
            else -> (m / (60 * 24)).toString() + " d ago"
        }
    }

    /** Recent apps that are installed with a launcher icon, without Hearth. Null: root did not answer. */
    fun running(installed: Map<String, String>, own: String): List<RunningApp>? {
        val tasks = recentTasks() ?: return null
        val shown = tasks.filter { it.pkg != own && installed.containsKey(it.pkg) }.take(12)
        val mem = if (shown.isEmpty()) emptyMap() else memory()
        return shown.map { t ->
            val mb = mem[t.pkg]
            RunningApp(installed.getValue(t.pkg), t.pkg, t.id, agoText(t.lastActive), if (mb == null) "" else if (mb >= 1024) String.format("%.1f GB", mb / 1024f) else "$mb MB", snapshot(t.id))
        }
    }
}
