package fi.tommi.dg.app.session

import android.content.Context
import android.content.SharedPreferences
import fi.tommi.dg.app.ui.InboxOrder
import fi.tommi.dg.app.ui.InboxSortKey

/**
 * Inboxin pelaajalistan järjestys laitteella (Tommin tilaus 4.12.2026: lajittelu
 * sarakeotsikoista).
 *
 * Sama laji kuin [TournamentListViewStore]: tämän laitteen oma valinta, joka ei lähde
 * verkkoon ja muistetaan käynnistysten yli. Oma tiedosto eikä pelaajasuodattimen
 * (`dg_message_filter`), koska suodatin sisältää pelaajan nimen ja jää siksi pois
 * ongelmaraportista, kun järjestys saa olla siinä.
 */
interface InboxOrderStore {

    fun get(): InboxOrder

    fun save(order: InboxOrder)

    companion object {
        /** Testeille ja esikatseluille: oletusjärjestys, eikä mitään tallenneta. */
        val NONE = object : InboxOrderStore {
            override fun get() = InboxOrder()
            override fun save(order: InboxOrder) = Unit
        }
    }
}

class SharedPrefsInboxOrder(private val prefs: SharedPreferences) : InboxOrderStore {

    constructor(context: Context) : this(
        context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE),
    )

    override fun get(): InboxOrder {
        // Tuntematon nimi on oletus eikä kaato, sama peruste kuin turnauslistassa.
        val key = InboxSortKey.entries.firstOrNull { it.name == prefs.getString(KEY_SORT, null) }
            ?: return InboxOrder()
        return InboxOrder(key, prefs.getBoolean(KEY_DESCENDING, key.descendingFirst))
    }

    override fun save(order: InboxOrder) {
        prefs.edit()
            .putString(KEY_SORT, order.key.name)
            .putBoolean(KEY_DESCENDING, order.descending)
            .apply()
    }

    private companion object {
        const val FILE_NAME = "dg_inbox_order"
        const val KEY_SORT = "sort_key"
        const val KEY_DESCENDING = "descending"
    }
}
