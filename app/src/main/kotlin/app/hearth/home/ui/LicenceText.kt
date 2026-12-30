package app.hearth.home.ui

private val linkLine = Regex("""\s*([A-Z][A-Za-z ]*: )?<?https?://\S+""")
private val copyrightLine = Regex("""\bCopyright (\([cC]\)|\[)""")

/** A title is centred in the licence files with a deep indent. */
private fun isTitle(line: String) = line.length - line.trimStart().length >= 18

/** A line drawn with signs, above or under a heading. */
private fun isRule(line: String) = line.trim().let { it.length > 3 && it.all { c -> c == '-' || c == '=' } }

/** A heading in capitals right above its text. */
private fun isHeading(line: String) = line.length in 4..45 && line.any { it.isLetter() } && line == line.uppercase()

/** Lines that stay on their own, whatever is above or below them. */
private fun standsAlone(line: String) = line.isBlank() || isRule(line) || isTitle(line) || linkLine.matches(line) || copyrightLine.containsMatchIn(line)

/**
 * Splits a licence or notices file into paragraphs and joins the fixed lines of each one, so the text fills any width.
 * Titles, list entries, links and copyright lines keep their line breaks. Only line breaks and the spaces around them change, never a word.
 */
internal fun licenceParagraphs(text: String): List<String> = text.trimEnd().split("\n\n").map { block ->
    val lines = block.split("\n")
    buildString {
        lines.forEachIndexed { i, line ->
            if (i == 0) append(line.trimEnd())
            else if (standsAlone(line) || standsAlone(lines[i - 1]) || (i == 1 && isHeading(lines[0])) || line.trimStart().startsWith("- ")) append('\n').append(line.trimEnd())
            else append(' ').append(line.trim())
        }
    }
}
