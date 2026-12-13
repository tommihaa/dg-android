package fi.tommi.dg.app.session

import android.content.Context
import android.content.SharedPreferences

/**
 * Noppien painallus tekona, kaksi laitteen omaa kytkintä (`docs/ASETUKSET.md` luku 3).
 *
 * **Tommin tilaus 4.9.2026:** *"kun kaikki nopat on harmaita, niin noppia painamalla
 * toteutuu Submit move"* ja *"kun yksikään noppa ei ole harmaa, niin noppia painamalla
 * toteutuu Swap Dice"*. Kaksi kytkintä eikä yksi, koska teot ovat eri painoisia: vaihto on
 * peruttavissa saman painalluksen toistolla, lähetys päättää vuoron.
 *
 * **Ehto luetaan paikallisesta kokoamisesta** (Tommin kuittaus 4.9.2026, kaksi kysymystä).
 * Harmaus on kokoamisen ominaisuus, ja sivun omalla laudalla sitä ei ole lainkaan, joten
 * kytkimet eivät tee siellä mitään. Lähetyksen ehto on vuoron täysinäisyys eikä noppien
 * väri: pakotetussa vuorossa toinen noppa jää harmaantumatta, ja juuri silloin sivusto ei
 * salli enempää. Sääntö on yhtenä funktiona `BoardScreen.diceTapFor`issa, ei kahtena
 * ehtona piirtokohdassa.
 *
 * **Oletus on pois molemmilla**, sama peruste kuin [ForcedStepsStore]illa. Noppa ei ole
 * tähän asti ollut nappi, joten päälle kytkeminen muuttaa sen mitä laudalla oleva
 * painallus tarkoittaa.
 */
interface DiceSubmitStore {

    fun get(): Boolean

    fun save(enabled: Boolean)
}

/** Noppien painallus vaihtaa noppien järjestyksen. Sama laji kuin [DiceSubmitStore]. */
interface DiceSwapStore {

    fun get(): Boolean

    fun save(enabled: Boolean)
}

class SharedPrefsDiceSubmit(private val prefs: SharedPreferences) : DiceSubmitStore {

    constructor(context: Context) : this(
        context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE),
    )

    override fun get(): Boolean = prefs.getBoolean(KEY, false)

    override fun save(enabled: Boolean) {
        prefs.edit().putBoolean(KEY, enabled).apply()
    }

    private companion object {
        const val FILE_NAME = "dg_dice_tap"
        const val KEY = "dice_submit"
    }
}

class SharedPrefsDiceSwap(private val prefs: SharedPreferences) : DiceSwapStore {

    constructor(context: Context) : this(
        context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE),
    )

    override fun get(): Boolean = prefs.getBoolean(KEY, false)

    override fun save(enabled: Boolean) {
        prefs.edit().putBoolean(KEY, enabled).apply()
    }

    private companion object {
        const val FILE_NAME = "dg_dice_tap"
        const val KEY = "dice_swap"
    }
}

/**
 * Vastustajan noppien painallus heittää, eli sama teko kuin `Roll Dice` (testaajan toive
 * 9.10.2026, Tommin kuittaus samana päivänä). Kolmas noppakytkin samassa tiedostossa, koska
 * laji on sama: painallus laudalla tarkoittaa tekoa. Oletus pois samasta syystä kuin muilla.
 */
interface DiceRollStore {

    fun get(): Boolean

    fun save(enabled: Boolean)
}

class SharedPrefsDiceRoll(private val prefs: SharedPreferences) : DiceRollStore {

    constructor(context: Context) : this(
        context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE),
    )

    override fun get(): Boolean = prefs.getBoolean(KEY, false)

    override fun save(enabled: Boolean) {
        prefs.edit().putBoolean(KEY, enabled).apply()
    }

    private companion object {
        const val FILE_NAME = "dg_dice_tap"
        const val KEY = "dice_roll"
    }
}

/**
 * Suurempi noppa jonon ensimmäiseksi vuoron alussa (Tommin tilaus 28.11.2026, palstan säie
 * 64419: pelaaja on tottunut siihen että suurempi pelataan ensin). Sama tiedosto kuin muilla
 * noppakytkimillä, koska laji on noppien järjestys laudalla. **Oletus päällä** (Tommin valinta),
 * toisin kuin muilla: kytkin ei tee tekoa pelaajan puolesta, se vain valitsee kumman nopan
 * ensimmäinen napautus käyttää. Vaihto napautuksella tai `Swap Dice`lla toimii kuten ennen.
 * Mekanismi on `CompositionSession.higherDieFirst`.
 */
interface HigherDieFirstStore {

    fun get(): Boolean

    fun save(enabled: Boolean)
}

class SharedPrefsHigherDieFirst(private val prefs: SharedPreferences) : HigherDieFirstStore {

    constructor(context: Context) : this(
        context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE),
    )

    override fun get(): Boolean = prefs.getBoolean(KEY, true)

    override fun save(enabled: Boolean) {
        prefs.edit().putBoolean(KEY, enabled).apply()
    }

    private companion object {
        const val FILE_NAME = "dg_dice_tap"
        const val KEY = "higher_die_first"
    }
}

/**
 * `Next Game` ja `To Top` omien noppien paikalle keskikaistalle (Tommin havainto pelatessa ja
 * Fredericin huomio 17.10.2026, `docs/UI.md` › *Next Game noppien paikalle*). Noppakytkimien
 * kanssa koko vuoro kulkee keskikaistalla, ja paneelissa oleva `Next Game` oli ainoa käynti
 * reunalla. Samassa tiedostossa ja samassa ryhmässä, koska kytkin palvelee samaa rytmiä.
 * Oletus pois: 2.9.2026 päätös (napit paneeliin) on yhä oletus.
 */
interface NextOnDiceStore {

    fun get(): Boolean

    fun save(enabled: Boolean)
}

class SharedPrefsNextOnDice(private val prefs: SharedPreferences) : NextOnDiceStore {

    constructor(context: Context) : this(
        context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE),
    )

    override fun get(): Boolean = prefs.getBoolean(KEY, false)

    override fun save(enabled: Boolean) {
        prefs.edit().putBoolean(KEY, enabled).apply()
    }

    private companion object {
        const val FILE_NAME = "dg_dice_tap"
        const val KEY = "next_on_dice"
    }
}
