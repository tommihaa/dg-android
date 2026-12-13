package fi.tommi.dg.app.session

import android.content.Context
import android.content.SharedPreferences
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Uudet näkyvyyskytkimet ja esiasetuksen muisti `dg_board_extras`-säilössä (3.12.2026).
 * Oletukset ovat nykyinen käytös: napit näkyvissä ja esiasetus pois.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BoardExtrasFewestTest {

    private lateinit var prefs: SharedPreferences

    @Before
    fun alusta() {
        prefs = ApplicationProvider.getApplicationContext<Context>()
            .getSharedPreferences("testi_lisalinkit", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
    }

    @Test
    fun `oletuksena napit nakyvissa ja esiasetus pois`() {
        val sailo = SharedPrefsBoardExtras(prefs)
        assertTrue(sailo.rollDice())
        assertTrue(sailo.double())
        assertTrue(sailo.submitMove())
        assertFalse(sailo.fewest())
        assertNull(sailo.fewestBefore())
    }

    @Test
    fun `esiasetusta edeltavat kytkimet sailyvat`() {
        val before = ButtonSettings(
            extras = true,
            swapDice = false,
            skipGame = true,
            rollDice = true,
            double = false,
            submitMove = true,
            rollTap = true,
            submitTap = false,
            swapTap = true,
        )
        SharedPrefsBoardExtras(prefs).saveFewestBefore(before)
        assertEquals(before, SharedPrefsBoardExtras(prefs).fewestBefore())
    }

    @Test
    fun `nakyvyydet tallentuvat`() {
        val sailo = SharedPrefsBoardExtras(prefs)
        sailo.saveRollDice(false)
        sailo.saveDouble(false)
        sailo.saveSubmitMove(false)
        sailo.saveFewest(true)
        val luettu = SharedPrefsBoardExtras(prefs)
        assertFalse(luettu.rollDice())
        assertFalse(luettu.double())
        assertFalse(luettu.submitMove())
        assertTrue(luettu.fewest())
    }
}
