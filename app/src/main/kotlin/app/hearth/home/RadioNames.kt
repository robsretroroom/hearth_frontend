package app.hearth.home

/** Reads the names of the connected network and Bluetooth devices out of the system's own text. Only used with root. */
object RadioNames {
    /** From "cmd wifi status": the line Wifi is connected to "Home". Null when there is no name in it. */
    fun wifi(text: String): String? =
        (Regex("Wifi is connected to \"(.+)\"").find(text) ?: Regex("SSID: \"(.+?)\",").find(text))
            ?.groupValues?.get(1)?.trim()?.takeIf { it.isNotEmpty() }

    /**
     * From /proc/bus/input/devices: what is connected over Bluetooth (bus 5) and sends input: controllers, keyboards, mice and the
     * buttons of headphones. One device often shows up several times (buttons, touchpad, motion sensors) under one address.
     */
    fun inputs(text: String): List<String> = text.split(Regex("\\n\\s*\\n")).mapNotNull { block ->
        if (!Regex("(?m)^I: Bus=0005\\b").containsMatchIn(block)) return@mapNotNull null
        val name = Regex("(?m)^N: Name=\"(.*)\"").find(block)?.groupValues?.get(1)?.removeSuffix("(AVRCP)")?.trim().orEmpty()
        val address = Regex("(?m)^U: Uniq=(\\S+)").find(block)?.groupValues?.get(1)?.lowercase()
        if (name.isEmpty()) null else (address ?: name) to name
    }.groupBy({ it.first }, { it.second }).values.map { names -> names.minBy { it.length } }

    /** One name, and how many more there are: "Controller +1". Null when the list is empty. */
    fun line(names: List<String>): String? {
        val all = names.map { it.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() }
        return if (all.isEmpty()) null else all.first() + if (all.size > 1) " +" + (all.size - 1) else ""
    }
}
