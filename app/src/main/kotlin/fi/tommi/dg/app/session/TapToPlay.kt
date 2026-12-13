package fi.tommi.dg.app.session

import android.content.Context
import android.content.SharedPreferences

/**
 * Esiasetus *Tap to play* (entinen *Fewest buttons*, nimi vaihdettu Tommin valinnalla
 * 4.12.2026) yhtenä tekona, jotta asetusruutu ja laudan ahtaan näytön ilmoitus kytkevät sen
 * saman koodin kautta (`docs/UI.md` › *Ahdas näyttö ohjaa Tap to playhin*).
 *
 * Päälle kytkettynä se muistaa nykyiset kytkimet ja kirjoittaa omansa. Pois kytkettynä se
 * palauttaa muistetut, paitsi ne joita pelaaja on sillä välin itse muuttanut ([leaveFewest]).
 * Laudan ilmoituksen *Undo* on sama pois kytkentä, joten se palauttaa pelaajan aiemmat napit.
 */
class TapToPlay(
    private val extras: BoardExtrasStore,
    private val roll: DiceRollStore,
    private val submit: DiceSubmitStore,
    private val swap: DiceSwapStore,
) {

    fun isOn(): Boolean = extras.fewest()

    /** Kytkimet sellaisina kuin ne nyt ovat säilöissä. */
    fun current(): ButtonSettings = ButtonSettings(
        extras = extras.get(),
        swapDice = extras.swapDice(),
        skipGame = extras.skipGame(),
        rollDice = extras.rollDice(),
        double = extras.double(),
        submitMove = extras.submitMove(),
        rollTap = roll.get(),
        submitTap = submit.get(),
        swapTap = swap.get(),
    )

    /**
     * Kytkee esiasetuksen ja palauttaa kytkimet joihin päädyttiin. Jos esiasetus on jo
     * pyydetyssä tilassa, mitään ei kirjoiteta.
     */
    fun set(on: Boolean): ButtonSettings {
        val now = current()
        if (on == isOn()) return now
        val next = if (on) {
            extras.saveFewestBefore(now)
            ButtonSettings.FEWEST
        } else {
            leaveFewest(now, extras.fewestBefore() ?: now)
        }
        extras.save(next.extras)
        extras.saveSwapDice(next.swapDice)
        extras.saveSkipGame(next.skipGame)
        extras.saveRollDice(next.rollDice)
        extras.saveDouble(next.double)
        extras.saveSubmitMove(next.submitMove)
        roll.save(next.rollTap)
        submit.save(next.submitTap)
        swap.save(next.swapTap)
        extras.saveFewest(on)
        return next
    }
}

/**
 * Onko laudan ahtaan näytön ilmoitus jo kuitattu tällä laitteella.
 *
 * **Oma tiedosto eikä `dg_board_extras`** (4.12.2026): asetusten siirto kopioi
 * `dg_board_extras`in kokonaan toiselle laitteelle, ja toisella laitteella on toinen näyttö.
 * Ilmoitus kuuluu sille laitteelle jonka ruutu on ahdas.
 */
interface SmallScreenHintStore {
    fun seen(): Boolean
    fun saveSeen()
}

class SharedPrefsSmallScreenHint(private val prefs: SharedPreferences) : SmallScreenHintStore {

    constructor(context: Context) : this(
        context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE),
    )

    override fun seen(): Boolean = prefs.getBoolean(KEY, false)

    override fun saveSeen() {
        prefs.edit().putBoolean(KEY, true).apply()
    }

    private companion object {
        const val FILE_NAME = "dg_small_screen_hint"
        const val KEY = "seen"
    }
}
