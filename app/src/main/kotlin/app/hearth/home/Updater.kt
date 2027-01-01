package app.hearth.home

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.io.IOException

@kotlinx.serialization.Serializable
data class UpdateInfo(
    val version: String,
    val apkUrl: String?,
    val shaUrl: String?,
    val pageUrl: String,
    val prerelease: Boolean,
    val newer: Boolean,
    /** The text of the release. */
    val notes: String = "",
)

/** Checks GitHub releases. A downloaded APK is only offered for install when its SHA-256 matches the published one. */
object Updater {
    /** Where this app's source code is: the repository it was built in. */
    val SOURCE: String = BuildConfig.GITHUB_REPO.takeIf { it != "OWNER/REPO" } ?: "robsretroroom/hearth_frontend"

    fun repo(settings: Settings): String = settings.repo.ifBlank { BuildConfig.GITHUB_REPO }

    private fun nums(v: String): List<Int> =
        v.trimStart('v', 'V').substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }

    fun isNewer(remote: String, current: String): Boolean {
        val a = nums(remote)
        val b = nums(current)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        // the same numbers: a test version (0.3.0-rc1) comes before the next one (rc2), and both before the finished one (0.3.0)
        fun test(v: String): Int = v.substringAfter('-', "").let { s -> if (s.isEmpty()) Int.MAX_VALUE else s.filter { it.isDigit() }.toIntOrNull() ?: 0 }
        return test(remote) > test(current)
    }

    fun isTest(version: String): Boolean = '-' in version.removeSuffix("-debug")

    /** Whether test versions are offered. [on] is the switch; until the player has used it ([set]) it stands on while [installed] is a test version. */
    fun testVersions(on: Boolean, set: Boolean, installed: String): Boolean = on || (!set && isTest(installed))

    /**
     * The release with the highest version. GitHub's own order does not help: for releases of one day it lists rc9, rc8, rc7, rc10. A release without an APK
     * for this Hearth is passed over, and so is a draft.
     */
    fun newest(releases: List<JsonObject>, tests: Boolean = true): JsonObject? = highest(releases.filter { r ->
        apkOf(r, ".apk") != null && r["draft"]?.jsonPrimitive?.booleanOrNull != true && (tests || r["prerelease"]?.jsonPrimitive?.booleanOrNull != true)
    }) { it["tag_name"]?.jsonPrimitive?.contentOrNull.orEmpty() }

    /** The one with the highest version. "latest-debug" is a build for testing and counts as none. */
    fun <T> highest(list: List<T>, tag: (T) -> String): T? =
        list.filter { Regex("v?\\d.*").matches(tag(it)) }.reduceOrNull { best, r -> if (isNewer(tag(r), tag(best))) r else best }

    // a release holds two APKs: the standard one and the "_QAM" one. Each edition updates to its own.
    private fun apkOf(rel: JsonObject, suffix: String): String? = rel["assets"]?.jsonArray.orEmpty().map { it.jsonObject }.firstOrNull {
        val n = it["name"]?.jsonPrimitive?.contentOrNull
        n != null && n.endsWith(suffix) && n.contains("_QAM") == BuildConfig.QAM
    }?.get("browser_download_url")?.jsonPrimitive?.contentOrNull

    /** By itself Hearth looks at most once a day. A clock that was set back does not stop it. */
    fun due(last: Long, now: Long): Boolean = now < last || now - last >= 24 * 3600_000L

    /** The part of CHANGELOG.md about [version], null when it has none. */
    fun changes(changelog: String, version: String): String? =
        changelog.replace("\r", "").split(Regex("(?m)^## ")).drop(1).firstOrNull { it.lineSequence().first().trim() == version }?.substringAfter('\n', "")

    fun check(settings: Settings): UpdateInfo {
        testCheck?.let { return it() }
        val repo = repo(settings)
        // the Firelight alpha is its own app: the normal releases are not updates of it
        if (BuildConfig.FIRELIGHT) return UpdateInfo(BuildConfig.VERSION_NAME, null, null, "https://github.com/$repo", prerelease = true, newer = false)
        if (repo == "OWNER/REPO" || !repo.contains('/')) throw IOException("No GitHub repository is set for updates")
        fun list() = Scrapers.parse(Net.get("https://api.github.com/repos/$repo/releases?per_page=30")).jsonArray.map { it.jsonObject }.ifEmpty { throw IOException("No releases found") }
        val rel: JsonObject = (if (settings.prerelease) newest(list()) else {
            Scrapers.parse(Net.get("https://api.github.com/repos/$repo/releases/latest")).jsonObject.takeIf { apkOf(it, ".apk") != null } ?: newest(list(), tests = false)
        // nothing there that could be installed: no update
        }) ?: return UpdateInfo(BuildConfig.VERSION_NAME, null, null, "https://github.com/$repo/releases", prerelease = false, newer = false)
        val tag = rel["tag_name"]?.jsonPrimitive?.contentOrNull ?: throw IOException("Release has no tag")
        return UpdateInfo(
            version = tag.trimStart('v', 'V'),
            apkUrl = apkOf(rel, ".apk"),
            shaUrl = apkOf(rel, ".apk.sha256"),
            pageUrl = rel["html_url"]?.jsonPrimitive?.contentOrNull ?: "https://github.com/$repo/releases",
            prerelease = rel["prerelease"]?.jsonPrimitive?.booleanOrNull ?: false,
            newer = isNewer(tag, BuildConfig.VERSION_NAME.removeSuffix("-debug")),
            notes = rel["body"]?.jsonPrimitive?.contentOrNull.orEmpty(),
        )
    }

    /** Only for the tests, which have no internet. */
    internal var testDownload: (() -> File)? = null
    /** The same for the look on GitHub. */
    internal var testCheck: (() -> UpdateInfo)? = null

    /** Downloads the APK and compares it with the published checksum. Throws when they differ or no checksum exists. */
    fun download(ctx: Context, info: UpdateInfo, progress: (Float?) -> Unit = {}): File {
        testDownload?.let { return it() }
        val apk = info.apkUrl ?: throw IOException("The release has no APK")
        val sha = info.shaUrl ?: throw IOException("The release has no .sha256 file, so the download cannot be verified")
        val expected = Regex("[0-9a-fA-F]{64}").find(Net.get(sha))?.value?.lowercase() ?: throw IOException("The checksum file is not valid")
        val dest = File(ctx.cacheDir, "update.apk")
        val actual = Net.download(apk, dest, progress = progress)
        if (actual != expected) {
            dest.delete()
            throw IOException("Checksum mismatch. The download was discarded.")
        }
        return dest
    }

    /** The downloaded APKs, Hearth's own and an emulator's. There is never more than one of each. */
    private val downloads = listOf("update.apk", "emulator.apk")

    /**
     * Removes downloaded APKs that are of no use any more: installed by now, not readable, or left lying for a day (the
     * install was cancelled; the next try downloads again anyway). A fresh one that is not installed yet stays, Android may
     * be reading it. Only these two files in Hearth's own cache; nothing else is touched.
     */
    fun cleanUp(ctx: Context, now: Long = System.currentTimeMillis()) {
        for (f in downloads.map { File(ctx.cacheDir, it) }) runCatching {
            if (!f.exists()) return@runCatching
            val apk = ctx.packageManager.getPackageArchiveInfo(f.path, 0)
            val there = apk?.let { runCatching { ctx.packageManager.getPackageInfo(it.packageName, 0).longVersionCode }.getOrNull() }
            if (done(apk?.longVersionCode, there, now - f.lastModified())) f.delete()
        }
    }

    /** [apk]: the version in the file, null when it can't be read. [installed]: the version on the device, null when it is not there. */
    fun done(apk: Long?, installed: Long?, age: Long): Boolean = apk == null || (installed != null && installed >= apk) || age > 24 * 3600_000L

    fun install(ctx: Context, apk: File) {
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", apk)
        val i = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(i)
    }
}
