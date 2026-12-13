package fi.tommi.dg.app.session

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Esiasetus *Fewest buttons* palauttaa pois kytkettynä entiset kytkimet, paitsi ne joita
 * pelaaja on sillä välin muuttanut (Tommin valinta 3.12.2026: "esiasetus kuten Theme"),
 * ks. [leaveFewest].
 */
class FewestButtonsTest {

    /** Oletukset: napit näkyvissä ja napautukset pois. */
    private val defaults = ButtonSettings(
        extras = true,
        swapDice = true,
        skipGame = true,
        rollDice = true,
        double = true,
        submitMove = true,
        rollTap = false,
        submitTap = false,
        swapTap = false,
    )

    @Test
    fun `koskematon esiasetus palauttaa kaiken`() {
        assertEquals(defaults, leaveFewest(ButtonSettings.FEWEST, defaults))
    }

    @Test
    fun `pelaajan oma muutos jaa voimaan`() {
        // Esiasetuksen aikana pelaaja toi Skip Gamen takaisin ja otti noppavaihdon pois.
        val now = ButtonSettings.FEWEST.copy(skipGame = true, swapTap = false)
        val before = defaults.copy(skipGame = false, swapTap = true)
        val left = leaveFewest(now, before)
        assertEquals(true, left.skipGame)
        assertEquals(false, left.swapTap)
        assertEquals(defaults.copy(skipGame = true, swapTap = false), left)
    }

    @Test
    fun `ennen esiasetusta paalla ollut napautus pysyy paalla`() {
        val before = defaults.copy(submitTap = true, rollDice = false)
        assertEquals(before, leaveFewest(ButtonSettings.FEWEST, before))
    }

    @Test
    fun `esiasetus piilottaa yhdeksan kytkinta kerralla`() {
        val f = ButtonSettings.FEWEST
        assertEquals(
            listOf(false, false, false, false, false, false, true, true, true),
            listOf(f.extras, f.swapDice, f.skipGame, f.rollDice, f.double, f.submitMove, f.rollTap, f.submitTap, f.swapTap),
        )
    }
}
