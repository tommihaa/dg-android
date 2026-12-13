package fi.tommi.dg.app.session

import android.content.Context
import android.content.SharedPreferences
import fi.tommi.dg.app.ui.TournamentListView
import fi.tommi.dg.app.ui.TournamentSortKey

/**
 * Matches › Tournaments -listan järjestys ja `active games` -suodatin laitteella
 * (Tommin tilaus 29.11.2026).
 *
 * Sama laji kuin [MatchOrderStore]: tämän laitteen oma valinta, joka ei lähde verkkoon ja
 * muistetaan käynnistysten yli. Erillinen tiedosto, jotta otteluluettelon ja turnauslistan
 * valinnat eivät sekoitu.
 */
interface TournamentListViewStore {

    fun get(): TournamentListView

    fun save(view: TournamentListView)

    companion object {
        /** Testeille ja esikatseluille: oletusnäkymä, eikä mitään tallenneta. */
        val NONE = object : TournamentListViewStore {
            override fun get() = TournamentListView()
            override fun save(view: TournamentListView) = Unit
        }
    }
}

class SharedPrefsTournamentListView(private val prefs: SharedPreferences) : TournamentListViewStore {

    constructor(context: Context) : this(
        context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE),
    )

    override fun get(): TournamentListView {
        val stored = prefs.getString(KEY_SORT, null)
        // Tuntematon nimi on sivuston järjestys eikä kaato, sama peruste kuin MatchOrderissa.
        val key = TournamentSortKey.entries.firstOrNull { it.name == stored }
        return TournamentListView(
            key = key,
            descending = key != null && prefs.getBoolean(KEY_DESCENDING, false),
            activeOnly = prefs.getBoolean(KEY_ACTIVE_ONLY, false),
        )
    }

    override fun save(view: TournamentListView) {
        prefs.edit()
            .putString(KEY_SORT, view.key?.name)
            .putBoolean(KEY_DESCENDING, view.descending)
            .putBoolean(KEY_ACTIVE_ONLY, view.activeOnly)
            .apply()
    }

    private companion object {
        const val FILE_NAME = "dg_tournament_list_view"
        const val KEY_SORT = "sort_key"
        const val KEY_DESCENDING = "descending"
        const val KEY_ACTIVE_ONLY = "active_only"
    }
}
