package fi.tommi.dg.app.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Merkin tekstin paikka: halvoilla kapeilla näytöillä laudan alla (laiteajo 30.12.2026). */
class MarkTextBesideTest {

    @Test
    fun `kapea puhelin saa tekstin laudan alle`() {
        assertFalse(markTextBeside(320, 1f))
        assertFalse(markTextBeside(360, 1f))
        assertTrue(markTextBeside(411, 1f))
        assertTrue(markTextBeside(876, 1f))
    }

    @Test
    fun `suuri teksti siirtaa rajaa mutta pieni ei`() {
        assertFalse(markTextBeside(411, 1.3f))
        assertTrue(markTextBeside(876, 2f))
        assertFalse(markTextBeside(390, 0.85f))
    }
}
