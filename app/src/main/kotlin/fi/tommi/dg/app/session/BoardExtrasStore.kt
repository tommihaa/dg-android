package fi.tommi.dg.app.session

import android.content.Context
import android.content.SharedPreferences

/**
 * Näytetäänkö laudalla sovelluksen omat lisälinkit `Mark position`, `Reminders` ja
 * `Cube reminder` (testaajan toive 9.10.2026: *"Possible to hide them for a cleaner
 * display?"*, Tommin kuittaus samana päivänä).
 *
 * **Oletus on päällä**, koska linkit ovat sovelluksen nykyinen käytös. Pois kytkeminen
 * piilottaa vain linkit: jo kirjoitetut muistutukset näkyvät laudan alla kuten ennen, ja
 * merkit ovat otteluluettelon takana.
 *
 * **Sivun napit `Swap Dice` ja `Skip Game` omilla kytkimillään 12.11.2026 alkaen** (Tommin
 * päätös, `docs/UI.md` › *Swap Dice ja Skip Game omille kytkimilleen*). Ne olivat siihen asti
 * aina näkyvissä, koska ne ovat sivun tekoja. Sama tiedosto, jotta asetusten siirto kattaa
 * ne, ja sama oletus: päällä.
 *
 * **`Roll Dice`, `Double` ja `Submit Move` omilla kytkimillään ja esiasetus *Fewest buttons*
 * 3.12.2026 alkaen** (Tommin valinnat, `docs/UI.md` › *Vähimmät napit: esiasetus*). Esiasetus
 * muistaa kytkimet jotka olivat ennen sitä ([fewestBefore]), jotta pois kytkeminen palauttaa ne.
 */
interface BoardExtrasStore {

    fun get(): Boolean

    fun save(shown: Boolean)

    fun swapDice(): Boolean = true

    fun saveSwapDice(shown: Boolean) {}

    fun skipGame(): Boolean = true

    fun saveSkipGame(shown: Boolean) {}

    fun rollDice(): Boolean = true

    fun saveRollDice(shown: Boolean) {}

    fun double(): Boolean = true

    fun saveDouble(shown: Boolean) {}

    fun submitMove(): Boolean = true

    fun saveSubmitMove(shown: Boolean) {}

    /** Onko esiasetus *Fewest buttons* päällä. Oletus pois. */
    fun fewest(): Boolean = false

    fun saveFewest(on: Boolean) {}

    /** Kytkimet ennen esiasetusta, tai null kun niitä ei ole tallennettu. */
    fun fewestBefore(): ButtonSettings? = null

    fun saveFewestBefore(settings: ButtonSettings) {}
}

class SharedPrefsBoardExtras(private val prefs: SharedPreferences) : BoardExtrasStore {

    constructor(context: Context) : this(
        context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE),
    )

    override fun get(): Boolean = prefs.getBoolean(KEY, true)

    override fun save(shown: Boolean) {
        prefs.edit().putBoolean(KEY, shown).apply()
    }

    override fun swapDice(): Boolean = prefs.getBoolean(KEY_SWAP_DICE, true)

    override fun saveSwapDice(shown: Boolean) {
        prefs.edit().putBoolean(KEY_SWAP_DICE, shown).apply()
    }

    override fun skipGame(): Boolean = prefs.getBoolean(KEY_SKIP_GAME, true)

    override fun saveSkipGame(shown: Boolean) {
        prefs.edit().putBoolean(KEY_SKIP_GAME, shown).apply()
    }

    override fun rollDice(): Boolean = prefs.getBoolean(KEY_ROLL_DICE, true)

    override fun saveRollDice(shown: Boolean) {
        prefs.edit().putBoolean(KEY_ROLL_DICE, shown).apply()
    }

    override fun double(): Boolean = prefs.getBoolean(KEY_DOUBLE, true)

    override fun saveDouble(shown: Boolean) {
        prefs.edit().putBoolean(KEY_DOUBLE, shown).apply()
    }

    override fun submitMove(): Boolean = prefs.getBoolean(KEY_SUBMIT_MOVE, true)

    override fun saveSubmitMove(shown: Boolean) {
        prefs.edit().putBoolean(KEY_SUBMIT_MOVE, shown).apply()
    }

    override fun fewest(): Boolean = prefs.getBoolean(KEY_FEWEST, false)

    override fun saveFewest(on: Boolean) {
        prefs.edit().putBoolean(KEY_FEWEST, on).apply()
    }

    override fun fewestBefore(): ButtonSettings? {
        if (!prefs.contains(BEFORE + "extras")) return null
        fun b(name: String) = prefs.getBoolean(BEFORE + name, true)
        return ButtonSettings(
            extras = b("extras"),
            swapDice = b("swap_dice"),
            skipGame = b("skip_game"),
            rollDice = b("roll_dice"),
            double = b("double"),
            submitMove = b("submit_move"),
            // Napautusten oletus on pois, joten puuttuva arvo luetaan pois.
            rollTap = prefs.getBoolean(BEFORE + "roll_tap", false),
            submitTap = prefs.getBoolean(BEFORE + "submit_tap", false),
            swapTap = prefs.getBoolean(BEFORE + "swap_tap", false),
        )
    }

    override fun saveFewestBefore(settings: ButtonSettings) {
        prefs.edit()
            .putBoolean(BEFORE + "extras", settings.extras)
            .putBoolean(BEFORE + "swap_dice", settings.swapDice)
            .putBoolean(BEFORE + "skip_game", settings.skipGame)
            .putBoolean(BEFORE + "roll_dice", settings.rollDice)
            .putBoolean(BEFORE + "double", settings.double)
            .putBoolean(BEFORE + "submit_move", settings.submitMove)
            .putBoolean(BEFORE + "roll_tap", settings.rollTap)
            .putBoolean(BEFORE + "submit_tap", settings.submitTap)
            .putBoolean(BEFORE + "swap_tap", settings.swapTap)
            .apply()
    }

    private companion object {
        const val FILE_NAME = "dg_board_extras"
        const val KEY = "shown"
        const val KEY_SWAP_DICE = "swap_dice"
        const val KEY_SKIP_GAME = "skip_game"
        const val KEY_ROLL_DICE = "roll_dice"
        const val KEY_DOUBLE = "double"
        const val KEY_SUBMIT_MOVE = "submit_move"
        const val KEY_FEWEST = "fewest"
        const val BEFORE = "fewest_before_"
    }
}
