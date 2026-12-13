package fi.tommi.dg.app.session

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Viimeksi kuitattu versiokoodi: se jonka muutosloki on avattu versioriviltä.
 *
 * Null tarkoittaa ettei arvoa ole koskaan tallennettu, eli ensiasennusta tai päivitystä
 * versiosta joka ei vielä tuntenut merkkiä. Ks. [VersionBadge].
 */
interface ChangesSeenStore {
    fun seen(): Long?
    fun save(code: Long)
}

class SharedPrefsChangesSeen(private val prefs: SharedPreferences) : ChangesSeenStore {

    constructor(context: Context) : this(
        context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE),
    )

    override fun seen(): Long? = if (prefs.contains(KEY)) prefs.getLong(KEY, 0L) else null

    override fun save(code: Long) {
        prefs.edit().putLong(KEY, code).apply()
    }

    private companion object {
        const val FILE_NAME = "dg_changes_seen"
        const val KEY = "seen_version_code"
    }
}

/**
 * Versiorivin päivitysmerkki (Tommin tilaus 10.12.2026, mockup hyväksytty chatissa).
 *
 * Play päivittää sovelluksen hiljaa, joten versiorivi ei kertonut että versio oli vaihtunut,
 * ja testaajien ryhmäviesti teki sen työn. Merkki on Cube reminderin purppura kehys
 * molemmilla versioriveillä (Top Page ja Settings › This device). Se jää kunnes versiorivin
 * napautus on avannut Changesin: *"merkki jää kunnes versio-riviä on klikattu ja luettu"*.
 * Uusin lohko on Changesin ylimpänä, joten avaus lasketaan luetuksi.
 *
 * **Vain versiorivi kuittaa.** Infon Changes-rivi avaa saman ruudun mutta ei kutsu
 * [acknowledge]a, koska tilaus sitoi merkin versioriviin.
 *
 * **Ensiasennus ei näytä merkkiä.** Uudelle asentajalle kaikki on uutta, eikä mikään
 * versio ole vaihtunut hänen silmissään. Tallentamaton arvo kirjataan siksi kuitatuksi
 * nykyiseen koodiin.
 *
 * **Päivitys merkin ensimmäiseen versioon näyttää merkin**, vaikka arvoa ei ole tallennettu,
 * koska vanha versio ei tallentanut mitään. Ensiasennuksen ja päivityksen erottaa paketin
 * asennusajoista ([updated]: viimeisin päivitys on myöhemmin kuin ensiasennus). Muuten merkki
 * puuttuisi juuri siitä päivityksestä, jonka mukana testaajille kerrotaan merkistä.
 *
 * @param installed asennettu `versionCode`.
 * @param updated paketti on päivitetty ensiasennuksen jälkeen (Androidin `lastUpdateTime`
 *   on myöhempi kuin `firstInstallTime`).
 */
class VersionBadge(
    private val store: ChangesSeenStore,
    private val installed: Long,
    updated: Boolean,
) {

    private val _unseen = MutableStateFlow(
        when (val seen = store.seen()) {
            null -> if (updated) {
                true
            } else {
                store.save(installed)
                false
            }
            else -> installed > seen
        },
    )

    /** Onko asennettu versio uudempi kuin viimeksi versioriviltä avattu. */
    val unseen: StateFlow<Boolean> = _unseen.asStateFlow()

    /** Versiorivin napautus avasi Changesin. */
    fun acknowledge() {
        store.save(installed)
        _unseen.value = false
    }
}
