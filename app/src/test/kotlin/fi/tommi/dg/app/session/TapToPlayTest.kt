package fi.tommi.dg.app.session

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * *Tap to play* laudan ilmoituksesta ja sen *Undo* (Tommin tilaus 4.12.2026: *"undo vanhempiin
 * asetuksiin pitää olla mahdollista"*). Testi ajaa oikeat säilöt, koska lupaus koskee sitä
 * mitä laitteelle jää, ei pelkkää laskentaa ([leaveFewest] on testattu omassa testissään).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TapToPlayTest {

    private lateinit var context: Context
    private lateinit var extras: SharedPrefsBoardExtras
    private lateinit var roll: SharedPrefsDiceRoll
    private lateinit var submit: SharedPrefsDiceSubmit
    private lateinit var swap: SharedPrefsDiceSwap
    private lateinit var tap: TapToPlay

    @Before
    fun alusta() {
        context = ApplicationProvider.getApplicationContext()
        listOf("dg_board_extras", "dg_small_screen_hint").forEach {
            context.getSharedPreferences(it, Context.MODE_PRIVATE).edit().clear().commit()
        }
        extras = SharedPrefsBoardExtras(context)
        roll = SharedPrefsDiceRoll(context)
        submit = SharedPrefsDiceSubmit(context)
        swap = SharedPrefsDiceSwap(context)
        roll.save(false)
        submit.save(false)
        swap.save(false)
        tap = TapToPlay(extras, roll, submit, swap)
    }

    @Test
    fun `paalle kytkenta kirjoittaa esiasetuksen sailoihin`() {
        tap.set(true)
        assertTrue(tap.isOn())
        assertEquals(ButtonSettings.FEWEST, tap.current())
    }

    @Test
    fun `undo palauttaa pelaajan aiemmat napit`() {
        // Pelaajan oma yhdistelmä ennen ilmoitusta: Skip Game piilossa, noppien lähetys päällä.
        extras.saveSkipGame(false)
        submit.save(true)
        val ennen = tap.current()

        tap.set(true)
        tap.set(false)

        assertFalse(tap.isOn())
        assertEquals(ennen, tap.current())
    }

    @Test
    fun `undo jattaa valissa itse muutetun kytkimen pelaajalle`() {
        val ennen = tap.current()
        tap.set(true)
        // Pelaaja näyttää Doublen asetuksista ennen Undoa.
        extras.saveDouble(true)
        tap.set(false)
        assertEquals(ennen.copy(double = true), tap.current())
    }

    @Test
    fun `sama tila uudestaan ei kirjoita mitaan`() {
        val ennen = tap.current()
        tap.set(false)
        assertEquals(ennen, tap.current())
        tap.set(true)
        tap.set(true)
        tap.set(false)
        assertEquals(ennen, tap.current())
    }

    @Test
    fun `ilmoitus kuitataan kerran ja kuittaus sailyy`() {
        val vihje = SharedPrefsSmallScreenHint(context)
        assertFalse(vihje.seen())
        vihje.saveSeen()
        assertTrue(SharedPrefsSmallScreenHint(context).seen())
    }
}
