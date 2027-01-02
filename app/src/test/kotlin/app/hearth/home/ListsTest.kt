package app.hearth.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Why a row has no fade: it runs on to the edge of the screen, and the screen itself ends it. No panel or window cuts it off. */
private const val EDGE = "runs to the edge of the screen"

/** Looks at the source: every list that scrolls ends in a soft fade, never in a hard cut. The kit has its own tests. */
class ListsTest {
    /** Lists without one: "file: the start of the line" to the reason. */
    private val without = mapOf(
        "ScreensMain.kt: LazyHorizontalGrid(" to EDGE,
        "ScreensShowcase.kt: LazyRow(Modifier.fillMaxWidth().height(rowH + 24.dp), state = ro" to EDGE,
        "ScreensShowcase.kt: androidx.compose.foundation.pager.HorizontalPager(" to EDGE,
        "Switcher.kt: LazyRow(" to EDGE,
        "HearthFire.kt: Modifier.weight(1f).horizontalScroll(rememberScrollState()).padd" to EDGE,
    )

    private val lists = Regex("""(?<!\w)(LazyColumn|LazyRow|LazyVerticalGrid|LazyHorizontalGrid|LazyVerticalStaggeredGrid|HorizontalPager|VerticalPager)\s*\(""")
    private val scrolls = Regex("""\.(verticalScroll|horizontalScroll)\(""")
    private val fade = Regex("""\.(fire(List|Edge|Side|Bar)Fade|sideFade)\(""")

    /** What stands in the brackets that open at [at]. */
    private fun call(s: String, at: Int): String { var d = 0; for (i in at until s.length) { if (s[i] == '(') d++; if (s[i] == ')' && --d == 0) return s.substring(at, i + 1) }; return s.substring(at) }

    @Test fun everyListThatScrollsFades() {
        val root = File("src/main/kotlin/app/hearth/home")
        val bare = mutableListOf<String>(); var seen = 0
        for (f in root.walk().filter { it.extension == "kt" }) {
            val s = f.readText()
            fun check(at: Int, piece: String) {
                seen++
                val line = s.substring(s.lastIndexOf('\n', at) + 1).substringBefore('\n').trim()
                if (!fade.containsMatchIn(piece) && line.startsWith("import").not()) bare += f.name + ": " + line.take(64)
            }
            for (m in lists.findAll(s)) check(m.range.first, call(s, m.range.last))
            for (m in scrolls.findAll(s)) check(m.range.first, s.substring(s.lastIndexOf('\n', m.range.first) + 1, m.range.first))
        }
        // the list in the menus is the kit's own now: one fewer here
        assertTrue("only $seen lists were found", seen >= 30)
        assertEquals("these end in a hard cut", emptyList<String>(), bare.filter { it !in without })
        assertEquals("these are not needed any more", emptyList<String>(), without.keys.filter { it !in bare })
    }
}
