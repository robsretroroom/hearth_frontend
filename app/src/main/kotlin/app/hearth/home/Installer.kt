package app.hearth.home

import android.content.Context
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.io.File
import java.io.IOException

/** Where an emulator can be got from. [repo] is its official GitHub repository, [play] its Google Play package. */
data class EmuSource(val repo: String? = null, val play: String? = null, /** Only assets whose file name starts with this are offered: a repository can hold APKs of an older name too. */ val assetPrefix: String? = null)

data class ReleaseAsset(val name: String, val url: String, val size: Long)
data class EmuRelease(val repo: String, val tag: String, val pageUrl: String, val assets: List<ReleaseAsset>)

/**
 * Installs emulators. Only the official GitHub repositories listed here are used, over HTTPS, and only APK files that are
 * assets of a release of that repository. Everything else opens the emulator's Google Play entry, or says it must be installed by hand.
 */
object Installer {
    // Repositories were checked against each project's own pages: Azahar's and Flycast's READMEs point to these releases, and Eden's
    // releases live in the eden-emulator/Releases repository. Emulators without an entry here are not installed by Hearth.
    val sources: Map<String, EmuSource> = mapOf(
        "azahar" to EmuSource(repo = "azahar-emu/azahar", play = "org.azahar_emu.azahar"),
        "eden" to EmuSource(repo = "eden-emulator/Releases"),
        // Added after checking each project's own pages and release listings (Dec 2026). Package names for Google Play are left out where unconfirmed.
        "azaharplus" to EmuSource(repo = "AzaharPlus/AzaharPlus"),
        "azaharrf" to EmuSource(repo = "rfandango/azahar-rf"),
        "armsx2" to EmuSource(repo = "ARMSX2/ARMSX2"),
        "winlator" to EmuSource(repo = "brunodev85/winlator"),
        "gamenative" to EmuSource(repo = "utkarshdalal/GameNative"),
        "peanuts" to EmuSource(repo = "igawa6/peanuts-native"),
        "skewer" to EmuSource(repo = "robsretroroom/skewer_native", assetPrefix = "Skewer"),
        // Cauldron's repository (it used to be called Flint). Older Flint-*.apk files may still be among its releases, so the asset name is checked
        "cauldron" to EmuSource(repo = "robsretroroom/cauldron_emulator", assetPrefix = "Cauldron"),
        "flint" to EmuSource(repo = "robsretroroom/cauldron_emulator", assetPrefix = "Flint"),
        "droiddeck" to EmuSource(repo = "Droid-Deck/DroidDeck"),
        "flycast" to EmuSource(repo = "flyinghead/flycast", play = "com.flycast.emulator"),
        "retroarch" to EmuSource(play = "com.retroarch.aarch64"),
        "melonds" to EmuSource(play = "me.magnum.melonds"),
        "ppsspp" to EmuSource(play = "org.ppsspp.ppsspp"),
        "duckstation" to EmuSource(play = "com.github.stenzek.duckstation"),
        "lemuroid" to EmuSource(play = "com.swordfish.lemuroid"),
        "redream" to EmuSource(play = "io.recompiled.redream"),
    )

    /** The family's own apps: GitHub lists the test versions of one day in any order, so the highest version is taken, not the first in the list. */
    private val own = setOf("robsretroroom/cauldron_emulator", "robsretroroom/skewer_native")

    /** The APK assets of the newest release that has any. Throws [IOException] when there is none or the repository is not an allowed one. */
    fun release(repo: String, assetPrefix: String? = null): EmuRelease {
        if (sources.values.none { it.repo == repo }) throw IOException("Not an allowed repository")
        val arr = Scrapers.parse(Net.get("https://api.github.com/repos/$repo/releases?per_page=" + if (repo in own) 30 else 8)).jsonArray
        val prefix = "https://github.com/$repo/releases/download/"
        val found = ArrayList<EmuRelease>()
        for (r in arr) {
            val o = r.jsonObject
            if (o["draft"]?.jsonPrimitive?.booleanOrNull == true) continue
            val assets = o["assets"]?.jsonArray.orEmpty().mapNotNull { a ->
                val ao = a.jsonObject
                val name = ao["name"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val url = ao["browser_download_url"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                if (!name.endsWith(".apk", true) || !url.startsWith(prefix)) return@mapNotNull null
                if (assetPrefix != null && !name.startsWith(assetPrefix, true)) return@mapNotNull null
                ReleaseAsset(name, url, ao["size"]?.jsonPrimitive?.longOrNull ?: 0L)
            }
            if (assets.isEmpty()) continue
            val tag = o["tag_name"]?.jsonPrimitive?.contentOrNull ?: "?"
            val page = o["html_url"]?.jsonPrimitive?.contentOrNull ?: "https://github.com/$repo/releases"
            found += EmuRelease(repo, tag, page, assets)
            if (repo !in own) break
        }
        (if (repo in own) Updater.highest(found) { it.tag } else null)?.let { return it }
        return found.firstOrNull() ?: throw IOException("No APK found in the latest releases of $repo")
    }

    /** Downloads one asset to the cache folder and checks that it is the emulator it should be. Returns the file. */
    fun download(ctx: Context, rel: EmuRelease, asset: ReleaseAsset, emu: EmulatorDef, progress: (Float?) -> Unit = {}): File {
        if (!asset.url.startsWith("https://github.com/${rel.repo}/releases/download/")) throw IOException("Not a release file of ${rel.repo}")
        val dest = File(ctx.cacheDir, "emulator.apk")
        Net.download(asset.url, dest, progress = progress)
        val pkg = ctx.packageManager.getPackageArchiveInfo(dest.path, 0)?.packageName
        if (pkg == null) { dest.delete(); throw IOException("The download is not a valid app") }
        if (emu.packages.isNotEmpty() && emu.packages.none { pkg.startsWith(it) }) {
            dest.delete()
            throw IOException("The file is the app $pkg, not " + emu.name + ". It was not installed.")
        }
        return dest
    }
}
