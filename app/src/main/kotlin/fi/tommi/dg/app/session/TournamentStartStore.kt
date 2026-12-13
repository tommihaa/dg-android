package fi.tommi.dg.app.session

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.mutableIntStateOf

/**
 * Turnausten alkamisajat turnausnumeron mukaan (Tommin toive 2.12.2026: *"olisi kiva kertoa
 * turnauksesta aloitus vuosi ja kuukausi"*).
 *
 * **Ainoa lähde on Tournament Hall** `/bg/thall`: sen `Active Tournaments` -taulukon toinen
 * sarake on `Start Date` (`docs/KOHDE.md`, mitattu 27.8.2026). Pelaajan turnauslistalla,
 * turnaussivulla ja ottelusivuilla päiväystä ei ole. Alkamisaika ei muutu, joten kerran nähty
 * luku pätee turnauksen loppuun asti, eikä hallia tarvitse hakea uudelleen sen takia.
 *
 * Aika säilytetään sivun sanoin (`2026-08-26 14:12:04`). Muoto lajittuu merkkijonona
 * aikajärjestykseen, joten Age-lajittelu vertaa tekstiä suoraan.
 *
 * [absent] ja [checkedAt] muistavat viimeisen hallihaun: mitkä omat turnaukset puuttuivat
 * sen taulukosta (eli eivät ole vielä alkaneet) ja milloin. Ilman niitä jokainen listan
 * lataus hakisi 290 kt:n hallin niin kauan kuin yksikin turnaus odottaa täyttymistä, ja
 * kuukausiturnaukseen ilmoittaudutaan viikkoja etukäteen.
 *
 * Laitteen oma tieto, ei lähde koskaan verkkoon.
 */
interface TournamentStartStore {

    /** Alkamisaika sivun sanoin, tai null kun turnausta ei ole nähty hallin taulukossa. */
    fun start(eventId: String): String?

    fun recordAll(starts: Map<String, String>)

    /** Viimeisessä hallihaussa puuttuneet turnausnumerot. */
    fun absent(): Set<String>

    /** Viimeisen hallihaun hetki, tai null kun hallia ei ole haettu tätä varten. */
    fun checkedAt(): Long?

    fun markChecked(absent: Set<String>, atEpochMillis: Long)

    companion object {
        /** Ei muista mitään. Esikatselujen ja testien oletus. */
        val NONE: TournamentStartStore = object : TournamentStartStore {
            override fun start(eventId: String): String? = null
            override fun recordAll(starts: Map<String, String>) = Unit
            override fun absent(): Set<String> = emptySet()
            override fun checkedAt(): Long? = null
            override fun markChecked(absent: Set<String>, atEpochMillis: Long) = Unit
        }
    }
}

class SharedPrefsTournamentStarts(private val prefs: SharedPreferences) : TournamentStartStore {

    constructor(context: Context) : this(
        context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE),
    )

    /** Kasvaa jokaisesta kirjauksesta, jotta Compose lukee rivit uudelleen, kuten kierrosmäärissä. */
    private val version = mutableIntStateOf(0)

    override fun start(eventId: String): String? {
        version.intValue
        return prefs.getString(START_PREFIX + eventId, null)
    }

    override fun recordAll(starts: Map<String, String>) {
        val changed = starts.filter { (id, text) ->
            text.isNotBlank() && prefs.getString(START_PREFIX + id, null) != text
        }
        if (changed.isEmpty()) return
        prefs.edit().apply { changed.forEach { (id, text) -> putString(START_PREFIX + id, text) } }.apply()
        version.intValue++
    }

    override fun absent(): Set<String> = prefs.getStringSet(ABSENT, emptySet()).orEmpty().toSet()

    override fun checkedAt(): Long? = prefs.getLong(CHECKED_AT, 0L).takeIf { it > 0L }

    override fun markChecked(absent: Set<String>, atEpochMillis: Long) {
        prefs.edit().putStringSet(ABSENT, absent.toSet()).putLong(CHECKED_AT, atEpochMillis).apply()
    }

    private companion object {
        const val FILE_NAME = "dg_tournament_starts"
        const val START_PREFIX = "start."
        const val ABSENT = "absent"
        const val CHECKED_AT = "checked_at"
    }
}
