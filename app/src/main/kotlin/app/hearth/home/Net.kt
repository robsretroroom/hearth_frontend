package app.hearth.home

import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

object Net {
    /** Only for the tests, which have no network: what an address answers. */
    var testAnswer: ((String) -> ByteArray)? = null
    var testOnline: Boolean? = null

    /** The device has a network with internet. Not whether a source can be reached. */
    fun online(ctx: android.content.Context): Boolean = testOnline ?: runCatching {
        val cm = ctx.getSystemService(android.net.ConnectivityManager::class.java)
        cm.getNetworkCapabilities(cm.activeNetwork)?.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    }.getOrDefault(true)

    private fun open(url: String, headers: Map<String, String>): HttpURLConnection {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 15000
        c.readTimeout = 20000
        c.setRequestProperty("User-Agent", "Hearth/" + BuildConfig.VERSION_NAME)
        headers.forEach { (k, v) -> c.setRequestProperty(k, v) }
        return c
    }

    fun get(url: String, headers: Map<String, String> = emptyMap()): String {
        testAnswer?.let { return String(it(url)) }
        val c = open(url, headers)
        try {
            if (c.responseCode !in 200..299) throw IOException("HTTP " + c.responseCode)
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }

    /** Sends [body] with POST and returns the answer text. */
    fun post(url: String, body: String, headers: Map<String, String> = emptyMap()): String {
        val c = open(url, headers)
        try {
            c.requestMethod = "POST"
            c.doOutput = true
            c.outputStream.use { it.write(body.toByteArray()) }
            if (c.responseCode !in 200..299) throw IOException("HTTP " + c.responseCode)
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }

    /** True when the address answers a HEAD request with success. Throws when there is no answer at all: that does not say it isn't there. */
    fun exists(url: String): Boolean {
        testAnswer?.let { a -> return try { a(url); true } catch (e: IOException) { if (e.message == "HTTP 404") false else throw e } }
        val c = open(url, emptyMap())
        return try {
            c.requestMethod = "HEAD"
            c.responseCode in 200..299
        } finally {
            c.disconnect()
        }
    }

    /** Downloads to [dest] and returns the SHA-256 of what was written. [progress] hears how far it is, 0 to 1, at each new percent; null when the size is not known. */
    fun download(url: String, dest: File, headers: Map<String, String> = emptyMap(), progress: (Float?) -> Unit = {}): String {
        testAnswer?.let { dest.parentFile?.mkdirs(); dest.writeBytes(it(url)); return "" }
        val c = open(url, headers)
        try {
            if (c.responseCode !in 200..299) throw IOException("HTTP " + c.responseCode)
            val md = MessageDigest.getInstance("SHA-256")
            dest.parentFile?.mkdirs()
            val all = c.contentLengthLong
            var done = 0L
            var told = 0L
            progress(if (all > 0) 0f else null)
            c.inputStream.use { input ->
                dest.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        md.update(buf, 0, n)
                        out.write(buf, 0, n)
                        done += n
                        if (all > 0 && done * 100 / all != told) { told = done * 100 / all; progress((done.toFloat() / all).coerceAtMost(1f)) }
                    }
                }
            }
            return md.digest().joinToString("") { "%02x".format(it) }
        } finally {
            c.disconnect()
        }
    }
}
