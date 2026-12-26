package app.hearth.home

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.IOException
import java.net.URLEncoder

data class CoverCandidate(val url: String, val thumb: String, val source: String)

/** Text details of a game. Any field can be missing. */
data class GameInfo(val released: String?, val genre: String?, val developer: String?, val publisher: String?, val summary: String?)

/** Wide pictures of a game: a background (hero), a logo and a landscape card. Any can be missing. */
/** [sure]: false when the source could not be asked for all of them, so one that is missing here may still exist. */
data class GameArt(val hero: String?, val logo: String?, val wide: String?, val sure: Boolean = true) {
    fun isEmpty() = hero == null && logo == null && wide == null
    /** Keeps what this one has and fills the gaps from [o]. */
    fun or(o: GameArt) = GameArt(hero ?: o.hero, logo ?: o.logo, wide ?: o.wide)
    fun of(kind: String) = when (kind) { "wide" -> wide; "logo" -> logo; else -> hero }
}

/** The source has nothing for this platform at all. That is an answer, not a failure. */
class NotForThis(message: String) : IOException(message)

interface Scraper {
    val name: String
    /** It can give backgrounds, logos or wide capsules. */
    val hasArt: Boolean get() = false
    fun needsKey(): Boolean
    /** Returns covers, most popular first. Throws [IOException] when offline or when the key is rejected. */
    fun search(title: String, ratio: String, key: String): List<CoverCandidate>
    /** Like [search], but with the whole game, for sources that match on the file name and the system. */
    fun searchFor(g: GameEntry, systemId: String?, ratio: String, key: String): List<CoverCandidate> = search(g.title, ratio, key)
    /** Hero, logo and landscape art. Sources without any return nothing. Throws [IOException] when offline or when the key is rejected. */
    fun art(g: GameEntry, systemId: String?, key: String): GameArt = GameArt(null, null, null)
    /** Several wide capsules, backgrounds or logos ([kind] "wide", "hero" or "logo") to pick from. Sources that only know one give that one. */
    fun artCandidates(g: GameEntry, systemId: String?, key: String, kind: String): List<CoverCandidate> {
        val a = art(g, systemId, key)
        val u = (when (kind) { "wide" -> a.wide; "logo" -> a.logo; else -> a.hero }) ?: return emptyList()
        return listOf(CoverCandidate(u, u, name))
    }
}

object Scrapers {
    val all: List<Scraper> = listOf(SteamGridDb, ScreenScraper, TheGamesDb, Libretro, Igdb)

    private val json = Json { ignoreUnknownKeys = true }
    fun parse(text: String) = json.parseToJsonElement(text)
    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    object SteamGridDb : Scraper {
        override val name = "SteamGridDB"
        override val hasArt = true
        override fun needsKey() = true

        /** Tries the key with a small search. False when it is refused. Throws [IOException] when SteamGridDB cannot be reached. */
        fun accepts(key: String): Boolean {
            if (key.any { it <= ' ' || it > '~' }) return false
            return try {
                Net.get("https://www.steamgriddb.com/api/v2/search/autocomplete/tetris", mapOf("Authorization" to "Bearer $key"))
                true
            } catch (e: IOException) {
                if (e.message == "HTTP 401" || e.message == "HTTP 403") false else throw e
            }
        }

        /** The sizes to ask for. There is no 4:3 one, so 4:3 takes the wide ones; they are shown cropped from the centre. */
        fun sizes(ratio: String): String = when (ratio) {
            "1:1" -> "512x512,1024x1024"
            "4:3", "16:9" -> "460x215,920x430"
            else -> "600x900,342x482,660x930"
        }

        override fun search(title: String, ratio: String, key: String): List<CoverCandidate> {
            if (key.isBlank()) throw IOException("No API key")
            val h = mapOf("Authorization" to "Bearer $key")
            val found = parse(Net.get("https://www.steamgriddb.com/api/v2/search/autocomplete/" + enc(title), h)).jsonObject
            val id = found["data"]?.jsonArray?.firstOrNull()?.jsonObject?.get("id")?.jsonPrimitive?.contentOrNull ?: return emptyList()
            val grids = parse(Net.get("https://www.steamgriddb.com/api/v2/grids/game/$id?dimensions=${sizes(ratio)}&types=static", h)).jsonObject
            val arr: JsonArray = grids["data"]?.jsonArray ?: return emptyList()
            return arr.mapNotNull { e ->
                val o: JsonObject = e.jsonObject
                val url = o["url"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val thumb = o["thumb"]?.jsonPrimitive?.contentOrNull ?: url
                val score = o["score"]?.jsonPrimitive?.doubleOrNull ?: 0.0
                Triple(score, url, thumb)
            }.sortedByDescending { it.first }.map { CoverCandidate(it.second, it.third, name) }
        }

        private fun best(arr: JsonArray?): String? = arr?.mapNotNull { e ->
            val o = e.jsonObject
            val url = o["url"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            (o["score"]?.jsonPrimitive?.doubleOrNull ?: 0.0) to url
        }?.maxByOrNull { it.first }?.second

        override fun artCandidates(g: GameEntry, systemId: String?, key: String, kind: String): List<CoverCandidate> {
            if (key.isBlank()) throw IOException("No API key")
            val h = mapOf("Authorization" to "Bearer $key")
            val found = parse(Net.get("https://www.steamgriddb.com/api/v2/search/autocomplete/" + enc(g.title), h)).jsonObject
            val id = found["data"]?.jsonArray?.firstOrNull()?.jsonObject?.get("id")?.jsonPrimitive?.contentOrNull ?: return emptyList()
            val path = when (kind) {
                "wide" -> "grids/game/$id?dimensions=460x215,920x430&types=static"
                "logo" -> "logos/game/$id?types=static"
                else -> "heroes/game/$id?types=static"
            }
            val arr: JsonArray = parse(Net.get("https://www.steamgriddb.com/api/v2/$path", h)).jsonObject["data"]?.jsonArray ?: return emptyList()
            return arr.mapNotNull { e ->
                val o: JsonObject = e.jsonObject
                val url = o["url"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                Triple(o["score"]?.jsonPrimitive?.doubleOrNull ?: 0.0, url, o["thumb"]?.jsonPrimitive?.contentOrNull ?: url)
            }.sortedByDescending { it.first }.map { CoverCandidate(it.second, it.third, name) }
        }

        override fun art(g: GameEntry, systemId: String?, key: String): GameArt {
            if (key.isBlank()) throw IOException("No API key")
            val h = mapOf("Authorization" to "Bearer $key")
            val found = parse(Net.get("https://www.steamgriddb.com/api/v2/search/autocomplete/" + enc(g.title), h)).jsonObject
            val id = found["data"]?.jsonArray?.firstOrNull()?.jsonObject?.get("id")?.jsonPrimitive?.contentOrNull ?: return GameArt(null, null, null)
            var sure = true
            fun list(path: String): JsonArray? = runCatching { parse(Net.get("https://www.steamgriddb.com/api/v2/$path", h)).jsonObject["data"]?.jsonArray }
                .onFailure { if (it.message != "HTTP 404") sure = false }.getOrNull()
            return GameArt(
                hero = best(list("heroes/game/$id?types=static")),
                logo = best(list("logos/game/$id?types=static")),
                wide = best(list("grids/game/$id?dimensions=460x215,920x430&types=static")),
            ).copy(sure = sure)
        }
    }

    /**
     * ScreenScraper (screenscraper.fr). It needs developer credentials besides a free player account.
     * The key string holds "devid|devpassword|user|password". The field names follow its API v2 documentation and are not verified on a device.
     */
    object ScreenScraper : Scraper {
        override val name = "ScreenScraper"
        override val hasArt = true
        override fun needsKey() = true

        private val ids = mapOf(
            "nes" to 3, "snes" to 4, "n64" to 14, "gb" to 9, "gbc" to 10, "gba" to 12, "nds" to 15, "n3ds" to 17, "switch" to 225,
            "gc" to 13, "wii" to 16, "psx" to 57, "ps2" to 58, "psp" to 61, "md" to 1, "sms" to 2, "gg" to 21, "saturn" to 22,
            "dc" to 23, "pce" to 31, "arcade" to 75, "a2600" to 26, "lynx" to 28, "ngp" to 82, "ws" to 45,
        )

        /** Summary, release date, genre, developer and publisher. Field names follow the API v2 documentation and are not verified on a device. */
        fun details(g: GameEntry, systemId: String?, key: String): GameInfo? {
            val p = key.split("|")
            val dev = p.getOrElse(0) { "" }
            val devPass = p.getOrElse(1) { "" }
            if (dev.isBlank() || devPass.isBlank()) throw IOException("ScreenScraper needs developer credentials")
            val sid = ids[systemId] ?: return null
            val user = p.getOrElse(2) { "" }
            val pass = p.getOrElse(3) { "" }
            val rom = java.io.File(g.path).name.ifBlank { g.title }
            var url = "https://api.screenscraper.fr/api2/jeuInfos.php?output=json&softname=Hearth&devid=" + enc(dev) + "&devpassword=" + enc(devPass) +
                "&systemeid=" + sid + "&romnom=" + enc(rom)
            if (user.isNotBlank()) url += "&ssid=" + enc(user) + "&sspassword=" + enc(pass)
            val jeu = parse(Net.get(url)).jsonObject["response"]?.jsonObject?.get("jeu")?.jsonObject ?: return null
            fun text(e: kotlinx.serialization.json.JsonElement?): String? = when (e) {
                is JsonObject -> e["text"]?.jsonPrimitive?.contentOrNull
                else -> null
            }
            fun lang(e: kotlinx.serialization.json.JsonElement?): String? {
                val a = (e as? JsonArray)?.mapNotNull { it as? JsonObject } ?: return null
                return (a.firstOrNull { it["langue"]?.jsonPrimitive?.contentOrNull == "en" } ?: a.firstOrNull())?.get("text")?.jsonPrimitive?.contentOrNull
            }
            val order = listOf("us", "wor", "eu", "jp")
            val dates = (jeu["dates"] as? JsonArray)?.mapNotNull { it as? JsonObject }.orEmpty()
                .sortedBy { m -> order.indexOf(m["region"]?.jsonPrimitive?.contentOrNull).let { if (it < 0) 99 else it } }
            val raw = dates.firstOrNull()?.get("text")?.jsonPrimitive?.contentOrNull
            val date = raw?.let { r -> runCatching { java.time.LocalDate.parse(r.take(10)).format(java.time.format.DateTimeFormatter.ofPattern("MMM d, yyyy", java.util.Locale.ENGLISH)) }.getOrDefault(r) }
            val genre = (jeu["genres"] as? JsonArray)?.mapNotNull { lang((it as? JsonObject)?.get("noms")) }?.takeIf { it.isNotEmpty() }?.joinToString(", ")
            return GameInfo(date, genre, text(jeu["developpeur"]), text(jeu["editeur"]), lang(jeu["synopsis"])?.takeIf { it.isNotBlank() })
        }

        override fun search(title: String, ratio: String, key: String): List<CoverCandidate> =
            throw IOException("ScreenScraper needs the platform, so it works through the cover picker of a game")

        override fun searchFor(g: GameEntry, systemId: String?, ratio: String, key: String): List<CoverCandidate> {
            val p = key.split("|")
            val dev = p.getOrElse(0) { "" }
            val devPass = p.getOrElse(1) { "" }
            if (dev.isBlank() || devPass.isBlank()) throw IOException("ScreenScraper needs developer credentials. Enter them in Settings, Artwork")
            val sid = ids[systemId] ?: throw NotForThis("ScreenScraper has no id for this platform in Hearth")
            val user = p.getOrElse(2) { "" }
            val pass = p.getOrElse(3) { "" }
            val rom = java.io.File(g.path).name.ifBlank { g.title }
            var url = "https://api.screenscraper.fr/api2/jeuInfos.php?output=json&softname=Hearth&devid=" + enc(dev) + "&devpassword=" + enc(devPass) +
                "&systemeid=" + sid + "&romnom=" + enc(rom)
            if (user.isNotBlank()) url += "&ssid=" + enc(user) + "&sspassword=" + enc(pass)
            val root = parse(Net.get(url)).jsonObject
            val medias = root["response"]?.jsonObject?.get("jeu")?.jsonObject?.get("medias")?.jsonArray ?: return emptyList()
            val boxes = medias.mapNotNull { it as? JsonObject }.filter { it["type"]?.jsonPrimitive?.contentOrNull == "box-2D" }
            val order = listOf("us", "wor", "eu", "jp")
            return boxes.sortedBy { m -> order.indexOf(m["region"]?.jsonPrimitive?.contentOrNull).let { if (it < 0) 99 else it } }
                .mapNotNull { m -> m["url"]?.jsonPrimitive?.contentOrNull?.let { CoverCandidate(it, it, name) } }
        }

        /** Background from the "fanart" media, logo from "wheel", landscape card from "screenmarquee". The media names follow the API documentation and are not verified on a device. */
        override fun art(g: GameEntry, systemId: String?, key: String): GameArt {
            val p = key.split("|")
            val dev = p.getOrElse(0) { "" }
            val devPass = p.getOrElse(1) { "" }
            if (dev.isBlank() || devPass.isBlank()) throw IOException("ScreenScraper needs developer credentials. Enter them in Settings, Artwork")
            val sid = ids[systemId] ?: return GameArt(null, null, null)
            val user = p.getOrElse(2) { "" }
            val pass = p.getOrElse(3) { "" }
            val rom = java.io.File(g.path).name.ifBlank { g.title }
            var url = "https://api.screenscraper.fr/api2/jeuInfos.php?output=json&softname=Hearth&devid=" + enc(dev) + "&devpassword=" + enc(devPass) +
                "&systemeid=" + sid + "&romnom=" + enc(rom)
            if (user.isNotBlank()) url += "&ssid=" + enc(user) + "&sspassword=" + enc(pass)
            val medias = parse(Net.get(url)).jsonObject["response"]?.jsonObject?.get("jeu")?.jsonObject?.get("medias")?.jsonArray ?: return GameArt(null, null, null)
            val order = listOf("us", "wor", "eu", "jp")
            fun pick(type: String): String? = medias.mapNotNull { it as? JsonObject }.filter { it["type"]?.jsonPrimitive?.contentOrNull == type }
                .sortedBy { m -> order.indexOf(m["region"]?.jsonPrimitive?.contentOrNull).let { if (it < 0) 99 else it } }
                .firstNotNullOfOrNull { it["url"]?.jsonPrimitive?.contentOrNull }
            return GameArt(hero = pick("fanart"), logo = pick("wheel"), wide = pick("screenmarquee"))
        }
    }

    /** IGDB (Twitch). The key string is "clientId:clientSecret" of a free Twitch developer application. */
    object Igdb : Scraper {
        override val name = "IGDB"
        override val hasArt = true
        override fun needsKey() = true

        private var token: String? = null
        private var tokenKey: String = ""

        private fun tokenFor(id: String, secret: String): String {
            val k = "$id:$secret"
            token?.let { if (tokenKey == k) return it }
            val r = parse(Net.post("https://id.twitch.tv/oauth2/token?client_id=" + enc(id) + "&client_secret=" + enc(secret) + "&grant_type=client_credentials", "")).jsonObject
            val t = r["access_token"]?.jsonPrimitive?.contentOrNull ?: throw IOException("IGDB did not give a token. Check the client id and secret")
            token = t
            tokenKey = k
            return t
        }

        /** Release date, genres, companies and summary of the best match. Field names follow IGDB's v4 documentation and are not verified on a device. */
        fun details(title: String, key: String): GameInfo? {
            val id = key.substringBefore(':')
            val secret = key.substringAfter(':', "")
            if (id.isBlank() || secret.isBlank()) throw IOException("No IGDB client id and secret")
            val t = tokenFor(id, secret)
            val body = "search \"" + title.replace("\\", " ").replace("\"", " ") + "\"; fields name,summary,first_release_date,genres.name,involved_companies.developer,involved_companies.publisher,involved_companies.company.name; limit 1;"
            val arr = parse(Net.post("https://api.igdb.com/v4/games", body, mapOf("Client-ID" to id, "Authorization" to "Bearer $t", "Accept" to "application/json"))).jsonArray
            val o = arr.firstOrNull()?.jsonObject ?: return null
            val date = o["first_release_date"]?.jsonPrimitive?.longOrNull?.let {
                java.time.Instant.ofEpochSecond(it).atZone(java.time.ZoneOffset.UTC).toLocalDate()
                    .format(java.time.format.DateTimeFormatter.ofPattern("MMM d, yyyy", java.util.Locale.ENGLISH))
            }
            val genre = (o["genres"] as? JsonArray)?.mapNotNull { it.jsonObject["name"]?.jsonPrimitive?.contentOrNull }?.takeIf { it.isNotEmpty() }?.joinToString(", ")
            val companies = (o["involved_companies"] as? JsonArray)?.map { it.jsonObject }.orEmpty()
            fun who(flag: String) = companies.filter { it[flag]?.jsonPrimitive?.booleanOrNull == true }
                .mapNotNull { it["company"]?.jsonObject?.get("name")?.jsonPrimitive?.contentOrNull }.takeIf { it.isNotEmpty() }?.joinToString(", ")
            return GameInfo(date, genre, who("developer"), who("publisher"), o["summary"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() })
        }

        override fun search(title: String, ratio: String, key: String): List<CoverCandidate> {
            val id = key.substringBefore(':')
            val secret = key.substringAfter(':', "")
            if (id.isBlank() || secret.isBlank()) throw IOException("No IGDB client id and secret")
            val t = tokenFor(id, secret)
            val body = "search \"" + title.replace("\\", " ").replace("\"", " ") + "\"; fields name,cover.image_id; limit 6;"
            val arr = parse(Net.post("https://api.igdb.com/v4/games", body, mapOf("Client-ID" to id, "Authorization" to "Bearer $t", "Accept" to "application/json"))).jsonArray
            return arr.mapNotNull { e ->
                val img = e.jsonObject["cover"]?.jsonObject?.get("image_id")?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                CoverCandidate("https://images.igdb.com/igdb/image/upload/t_cover_big/$img.jpg", "https://images.igdb.com/igdb/image/upload/t_cover_small/$img.jpg", name)
            }
        }

        /** A background from the game's artworks, or a screenshot when it has none. IGDB has no logos or landscape cards. */
        override fun art(g: GameEntry, systemId: String?, key: String): GameArt {
            val id = key.substringBefore(':')
            val secret = key.substringAfter(':', "")
            if (id.isBlank() || secret.isBlank()) throw IOException("No IGDB client id and secret")
            val t = tokenFor(id, secret)
            val body = "search \"" + g.title.replace("\\", " ").replace("\"", " ") + "\"; fields name,artworks.image_id,screenshots.image_id; limit 1;"
            val arr = parse(Net.post("https://api.igdb.com/v4/games", body, mapOf("Client-ID" to id, "Authorization" to "Bearer $t", "Accept" to "application/json"))).jsonArray
            val o = arr.firstOrNull()?.jsonObject ?: return GameArt(null, null, null)
            fun first(k: String) = o[k]?.jsonArray?.firstOrNull()?.jsonObject?.get("image_id")?.jsonPrimitive?.contentOrNull
            val img = first("artworks") ?: first("screenshots") ?: return GameArt(null, null, null)
            return GameArt(hero = "https://images.igdb.com/igdb/image/upload/t_1080p/$img.jpg", logo = null, wide = null)
        }
    }

    /**
     * Libretro's free thumbnail server. It needs no account or key, but it finds a cover only when the file name
     * is close to the usual dump naming, for example "Chrono Trigger (USA)". It has no PC or Switch set.
     */
    object Libretro : Scraper {
        override val name = "Libretro"
        override fun needsKey() = false

        private val folders = mapOf(
            "nes" to "Nintendo - Nintendo Entertainment System", "snes" to "Nintendo - Super Nintendo Entertainment System",
            "n64" to "Nintendo - Nintendo 64", "gb" to "Nintendo - Game Boy", "gbc" to "Nintendo - Game Boy Color",
            "gba" to "Nintendo - Game Boy Advance", "nds" to "Nintendo - Nintendo DS", "n3ds" to "Nintendo - Nintendo 3DS",
            "gc" to "Nintendo - GameCube", "wii" to "Nintendo - Wii", "psx" to "Sony - PlayStation", "ps2" to "Sony - PlayStation 2",
            "psp" to "Sony - PlayStation Portable", "md" to "Sega - Mega Drive - Genesis", "sms" to "Sega - Master System - Mark III",
            "gg" to "Sega - Game Gear", "saturn" to "Sega - Saturn", "dc" to "Sega - Dreamcast", "pce" to "NEC - PC Engine - TurboGrafx 16",
            "arcade" to "MAME", "a2600" to "Atari - 2600", "lynx" to "Atari - Lynx", "ngp" to "SNK - Neo Geo Pocket Color", "ws" to "Bandai - WonderSwan",
        )

        override fun search(title: String, ratio: String, key: String): List<CoverCandidate> =
            throw IOException("Libretro needs the platform, so it works through the cover picker of a game")

        override fun searchFor(g: GameEntry, systemId: String?, ratio: String, key: String): List<CoverCandidate> {
            val folder = folders[systemId] ?: throw NotForThis("Libretro has no cover set for this platform")
            val stem = java.io.File(g.path).nameWithoutExtension
            // the server swaps these characters for an underscore
            fun clean(s: String) = s.replace(Regex("[&*/:`<>?\\\\|]"), "_")
            val tries = LinkedHashSet<String>()
            for (n in listOf(stem, g.title)) {
                tries.add(clean(n))
                if (!n.contains("(")) listOf("(USA)", "(Europe)", "(USA, Europe)", "(Japan)", "(World)").forEach { tries.add(clean(n) + " " + it) }
            }
            val base = "https://thumbnails.libretro.com/" + enc(folder).replace("+", "%20") + "/Named_Boxarts/"
            return tries.mapNotNull { t ->
                val url = base + enc(t).replace("+", "%20") + ".png"
                if (Net.exists(url)) CoverCandidate(url, url, name) else null
            }
        }
    }

    object TheGamesDb : Scraper {
        override val name = "TheGamesDB"
        override fun needsKey() = true

        private var names: Map<String, Map<String, String>> = emptyMap()

        /** Id to name lists (genres, developers, publishers). They rarely change, so each is fetched once per run of the app. */
        private fun lookup(kind: String, key: String): Map<String, String> {
            names[kind]?.let { return it }
            val root = parse(Net.get("https://api.thegamesdb.net/v1/" + kind + "?apikey=" + enc(key))).jsonObject
            val obj = root["data"]?.jsonObject?.get(kind.lowercase())?.jsonObject ?: return emptyMap()
            val map = obj.mapValues { (_, v) -> v.jsonObject["name"]?.jsonPrimitive?.contentOrNull ?: "" }.filterValues { it.isNotBlank() }
            names = names + (kind to map)
            return map
        }

        private fun niceDate(s: String?): String? {
            if (s.isNullOrBlank()) return null
            return runCatching {
                java.time.LocalDate.parse(s.take(10)).format(java.time.format.DateTimeFormatter.ofPattern("MMM d, yyyy", java.util.Locale.ENGLISH))
            }.getOrDefault(s)
        }

        private fun ids(e: kotlinx.serialization.json.JsonElement?): List<String> =
            (e as? JsonArray)?.mapNotNull { it.jsonPrimitive.contentOrNull } ?: emptyList()

        /** Release date, genre, developer, publisher and summary of the best match. The field names follow TheGamesDB's v1 documentation and are not verified on a device. */
        fun details(title: String, key: String): GameInfo? {
            if (key.isBlank()) throw IOException("No API key")
            val root = parse(Net.get("https://api.thegamesdb.net/v1/Games/ByGameName?apikey=" + enc(key) + "&name=" + enc(title) + "&fields=overview,genres,publishers")).jsonObject
            val g = root["data"]?.jsonObject?.get("games")?.jsonArray?.firstOrNull()?.jsonObject ?: return null
            fun names(kind: String, e: kotlinx.serialization.json.JsonElement?): String? {
                val list = ids(e)
                if (list.isEmpty()) return null
                val map = runCatching { lookup(kind, key) }.getOrDefault(emptyMap())
                return list.mapNotNull { map[it] }.takeIf { it.isNotEmpty() }?.joinToString(", ")
            }
            return GameInfo(
                released = niceDate(g["release_date"]?.jsonPrimitive?.contentOrNull),
                genre = names("Genres", g["genres"]),
                developer = names("Developers", g["developers"]),
                publisher = names("Publishers", g["publishers"]),
                summary = g["overview"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() },
            )
        }
        override fun search(title: String, ratio: String, key: String): List<CoverCandidate> {
            if (key.isBlank()) throw IOException("No API key")
            val root = parse(Net.get("https://api.thegamesdb.net/v1/Games/ByGameName?apikey=" + enc(key) + "&name=" + enc(title) + "&include=boxart")).jsonObject
            val games = root["data"]?.jsonObject?.get("games")?.jsonArray ?: return emptyList()
            val include = root["include"]?.jsonObject?.get("boxart")?.jsonObject ?: return emptyList()
            val base = include["base_url"]?.jsonObject?.get("original")?.jsonPrimitive?.contentOrNull ?: return emptyList()
            val thumbBase = include["base_url"]?.jsonObject?.get("thumb")?.jsonPrimitive?.contentOrNull ?: base
            val byGame = include["data"]?.jsonObject ?: return emptyList()
            val out = ArrayList<CoverCandidate>()
            for (g in games) {
                val gid = g.jsonObject["id"]?.jsonPrimitive?.intOrNull?.toString() ?: continue
                val imgs = byGame[gid]?.jsonArray ?: continue
                for (im in imgs) {
                    val o = im.jsonObject
                    if (o["type"]?.jsonPrimitive?.contentOrNull != "boxart") continue
                    if (o["side"]?.jsonPrimitive?.contentOrNull != "front") continue
                    val fn = o["filename"]?.jsonPrimitive?.contentOrNull ?: continue
                    out.add(CoverCandidate(base + fn, thumbBase + fn, name))
                }
            }
            return out
        }
    }
}
