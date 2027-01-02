package app.hearth.home

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import app.hearth.home.ui.accentColors
import app.hearth.home.ui.accentNames
import app.hearth.home.ui.firelight.FireFlare
import app.hearth.home.ui.firelight.FireFlareLight
import app.hearth.home.ui.firelight.FireMode
import app.hearth.home.ui.firelight.firePal
import app.hearth.home.ui.firelight.isFlare
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The kit's accent Flare: found by its colour, grey around it, and nothing changes for the other accents. */
class FlareTest {
    /** The way of a colour through Hearth's theme interface and the handovers: 8 bits a channel. */
    private fun sent(c: Color) = Color(c.toArgb())
    private fun darker(c: Color) = lerp(c, Color.Black, 0.22f)

    /** The accent is saved by its position: Flare is the last one, and nothing before it moved. */
    private val others = accentColors.dropLast(1)

    @Test fun flareIsTheTwelfth() {
        assertEquals(12, accentColors.size); assertEquals(12, accentNames.size)
        assertEquals(FireFlare, accentColors[11]); assertEquals("Flare", accentNames[11]); assertEquals("Amber", accentNames[0]); assertEquals("Grey", accentNames[10])
    }

    @Test fun flareIsFound() {
        for (c in listOf(FireFlare, FireFlareLight, darker(FireFlare))) { assertTrue("$c", isFlare(c)); assertTrue("$c sent", isFlare(sent(c))) }
        for (c in others) for (x in listOf(c, darker(c), sent(c), sent(darker(c)))) assertFalse("$x", isFlare(x))
    }

    @Test fun lightIsAlwaysTheSameOrange() {
        for (c in listOf(FireFlare, FireFlareLight, darker(FireFlare), sent(darker(FireFlare)))) assertEquals(0xFFB4510A.toInt(), firePal(FireMode.Light, c).accent.toArgb())
    }

    @Test fun tintGivesGreys() {
        fun is_(mode: FireMode, from: Long, to: Long) {
            val got = firePal(mode, FireFlare).tint(Color(from)).toArgb(); val want = Color(to).toArgb()
            for (s in listOf(24, 16, 8, 0)) assertTrue("${from.toString(16)}: ${Integer.toHexString(got)}, not ${Integer.toHexString(want)}", kotlin.math.abs((got ushr s and 255) - (want ushr s and 255)) <= 1)
        }
        is_(FireMode.Dark, 0xDB1E0F09, 0xDB242424); is_(FireMode.Dark, 0x8C140804, 0x8C1C1C1C); is_(FireMode.Dark, 0xFF3A2418, 0xFF393939)
        is_(FireMode.Dark, 0xFFFFE7CF, 0xFFEAE8E4); is_(FireMode.Dark, 0xFFFFAA6E, 0xFFB6B6B6); is_(FireMode.Light, 0xFFFBF4EC, 0xFFF5F4F2)
    }

    @Test fun onlyFlareIsGrey() {
        for (m in FireMode.entries) { assertTrue(firePal(m, FireFlare).neutral); for (c in others) assertFalse(firePal(m, c).neutral); assertFalse(firePal(m).neutral) }
    }
}
