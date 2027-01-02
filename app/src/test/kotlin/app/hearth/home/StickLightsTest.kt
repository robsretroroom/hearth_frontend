package app.hearth.home

import android.provider.Settings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class StickLightsTest {
    @get:org.junit.Rule(order = -1) val quickClock = QuickClock()
    @get:org.junit.Rule(order = -2) val freshFrames = FreshFrames()
    private val ctx get() = org.robolectric.RuntimeEnvironment.getApplication()
    private val writes = ArrayList<String>()
    private fun get(k: String): String? = Settings.System.getString(ctx.contentResolver, k)
    private fun put(k: String, v: String?) { Settings.System.putString(ctx.contentResolver, k, v) }
    private fun sticks() = StickLights(ctx) { k, v -> writes += "$k=$v"; put(k, v); true }
    private val own = "#ff0011ff,#ff00ff22"
    private val orange = 0xFFA24D

    @Test fun nothingWithoutLights() {
        assertFalse(sticks().found()); assertFalse(sticks().follow(orange, true)); assertTrue(writes.isEmpty())
    }

    @Test fun followsAndGivesBack() {
        put(StickLights.COLOR, own); put(StickLights.ENABLED, "0,0")
        assertTrue(sticks().follow(orange, fresh = true))
        assertEquals(StickLights.pair(orange), get(StickLights.COLOR)); assertEquals("1,1", get(StickLights.ENABLED))
        // Hearth starts again, another accent: the player's own colour is still known
        writes.clear(); assertTrue(sticks().follow(orange)); assertTrue("nothing to do", writes.isEmpty())
        assertTrue(sticks().follow(0x6AA9FF))
        assertTrue(sticks().giveBack())
        assertEquals(own, get(StickLights.COLOR)); assertEquals("0,0", get(StickLights.ENABLED))
    }

    /** The sticks take Flare from Hearth's own list, as fire orange. */
    @Test fun flareOnTheSticks() {
        val flare = app.hearth.home.ui.accentColors.last().value.shr(32).toInt() and 0xFFFFFF
        assertEquals(0xFF7A1F, flare)
        put(StickLights.COLOR, own); put(StickLights.ENABLED, "1,1")
        assertTrue(sticks().follow(flare, fresh = true)); assertEquals(StickLights.pair(flare), get(StickLights.COLOR))
        val led = StickLights.led(flare); assertEquals(0xFF, led shr 16); assertTrue((led shr 8 and 0xFF) in 25..110); assertTrue((led and 0xFF) < 16)
    }

    @Test fun switchedOffStaysOff() {
        put(StickLights.COLOR, own); put(StickLights.ENABLED, "1,1")
        sticks().follow(orange, fresh = true)
        put(StickLights.ENABLED, "0,0")
        sticks().follow(0x6AA9FF)
        assertEquals("0,0", get(StickLights.ENABLED))
    }

    @Test fun changedElsewhereIsKept() {
        put(StickLights.COLOR, own); sticks().follow(orange, fresh = true)
        put(StickLights.COLOR, "#ffffffff,#ffffffff")
        assertTrue(sticks().giveBack())
        assertEquals("#ffffffff,#ffffffff", get(StickLights.COLOR))
    }

    @Test fun colourThatWasNeverSet() {
        put(StickLights.ENABLED, "1,1")
        assertTrue(sticks().follow(orange, fresh = true)); assertEquals(StickLights.pair(orange), get(StickLights.COLOR))
        assertTrue(sticks().giveBack()); assertNull(get(StickLights.COLOR))
    }

    @Test fun rightStickTuned() {
        assertEquals("#ffffffff,#ffffb3ff", StickLights.pair(0xFFFFFF, StickTune(green = -30)))
        // more than full: both get darker, the ratio stays
        assertEquals("#ffaaaaaa,#ffffaaaa", StickLights.pair(0xFFFFFF, StickTune(red = 50)))
        // a part the colour does not use may go over without a change for the left one
        assertEquals("#ffff0000,#ffff0000", StickLights.pair(0xFF0000, StickTune(blue = 50)))
        assertTrue(StickLights.COLORS.matches(StickLights.pair(orange, StickTune(-50, 50, 50))))
        // the player's own colour still comes back
        put(StickLights.COLOR, own); put(StickLights.ENABLED, "1,1")
        sticks().follow(orange, fresh = true, tune = StickTune(green = -30)); sticks().follow(0xFFFFFF, tune = StickTune(red = 10))
        assertTrue(sticks().giveBack()); assertEquals(own, get(StickLights.COLOR))
    }

    @Test fun onlyKnownValuesReachTheShell() {
        assertFalse(Root.setStickLight("adb_enabled", "1"))
        assertFalse(Root.setStickLight(StickLights.COLOR, "'; reboot; '"))
        assertFalse(Root.setStickLight(StickLights.ENABLED, null))
    }

    @Test fun lightColours() {
        assertEquals("#ff", StickLights.pair(orange).take(3))
        val c = StickLights.led(orange)
        assertEquals("red is full", 255, c shr 16)
        assertTrue("orange, not yellow", ((c shr 8) and 0xFF) in 80..100)
        assertEquals(0xFFFFFF, StickLights.led(0x808080))
    }
}
