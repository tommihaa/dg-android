package fi.tommi.dg.app.ui

import fi.tommi.dg.domain.PlayerTournamentRow

/**
 * Matches › Tournaments -listan lajitteluperuste (Tommin tilaus 29.11.2026).
 *
 * Samaa lajia kuin otteluluettelon [fi.tommi.dg.domain.MatchSortKey], mutta perusteet ovat
 * eri: turnausrivillä ei ole aikoja eikä pituutta. `Active Game` oli ensin ehdolla
 * lajitteluperusteeksi, ja Tommi vaihtoi sen suodattimeksi ([TournamentListView.activeOnly]):
 * *"ei näytettäisi aina kaikkia turnauksia vaan pelkästään avoimet"*.
 *
 * [AGE] lisättiin 1.12.2026 (Tommin tilaus). Sivulla ei ole päiväystä, joten ikä luettiin
 * ensin turnauksen numerosta: sivusto antaa numerot luontijärjestyksessä, ja `/bg/userevent/`
 * listaa rivit jo numeron mukaan nousevasti (65/65 raakasivulla 27.8.2026). Numero kertoo
 * luontihetken eikä alkamishetkeä, koska turnaus alkaa vasta täytyttyään.
 *
 * **2.12.2026 alkaen ikä on alkamisaika** Tournament Hallista (Tommin kuittaus *"Kyllä,
 * alkamisajalla"*), ks. [fi.tommi.dg.app.session.TournamentStartStore]. Järjestys eroaa
 * numerosta: raakasivuilla #111280 alkoi 10.12.2025 ja #111291 jo 5.12.2025. Numero jää
 * saman alkamisajan sisäiseksi järjestykseksi, ja alkamaton turnaus on nuorin.
 */
enum class TournamentSortKey { RARITY, AGE, NAME }

/**
 * Turnauslistan näkymävalinta laitteella: järjestys ja suodatin.
 *
 * `key = null` on sivuston järjestys kuten [fi.tommi.dg.domain.MatchOrder]issa.
 * [activeOnly] näyttää vain rivit joilla on `Active Game` -linkki, eli joilla pelaajalla on
 * ottelu käynnissä. Oletus on kaikki rivit (Tommin valinta 29.11.2026).
 */
data class TournamentListView(
    val key: TournamentSortKey? = null,
    val descending: Boolean = false,
    val activeOnly: Boolean = false,
) {

    /**
     * Sama kolmen napautuksen kierto kuin otteluluettelossa, mutta ensimmäinen suunta on
     * perusteen oma. **Rarity alkaa harvinaisimmasta** (laskeva porras), koska kysymys on
     * missä turnauksessa on eniten pelissä; nouseva porras nostaisi harmaat kärkeen.
     * Name alkaa A:sta. **Age alkaa uusimmasta** (nouseva ikä), koska vanhin ensin on jo
     * sivuston oma järjestys eikä toisi mitään uutta ensimmäisellä napautuksella.
     */
    fun tapped(tapped: TournamentSortKey): TournamentListView {
        val first = tapped == TournamentSortKey.RARITY
        return when {
            key != tapped -> copy(key = tapped, descending = first)
            descending == first -> copy(descending = !first)
            else -> copy(key = null, descending = false)
        }
    }

    fun toggledActive(): TournamentListView = copy(activeOnly = !activeOnly)
}

/** Rivillä on käynnissä oleva ottelu. Sama ehto kuin yläriven luvussa. */
internal val PlayerTournamentRow.hasActiveGame: Boolean get() = activeMatchPath != null

/**
 * Rivit suodatettuna ja pyydetyssä järjestyksessä.
 *
 * [tier] antaa rivin rarity-portaan ([tournamentTier]), tai null kun sitä ei tiedetä.
 * Lajittelu on vakaa, joten saman portaan rivit pysyvät sivuston keskinäisessä
 * järjestyksessä. **Tuntematon on viimeisenä molempiin suuntiin**, sama peruste kuin
 * otteluluettelossa: tuntematon ei ole harvinaisin eikä yleisin.
 */
internal fun List<PlayerTournamentRow>.arranged(
    view: TournamentListView,
    tier: (PlayerTournamentRow) -> Int?,
    /** Alkamisaika sivun sanoin, ks. [TournamentAge]. */
    start: (PlayerTournamentRow) -> String? = { null },
): List<PlayerTournamentRow> {
    val shown = if (view.activeOnly) filter { it.hasActiveGame } else this
    val comparator: Comparator<PlayerTournamentRow> = when (view.key ?: return shown) {
        TournamentSortKey.RARITY -> nullsLast(view.descending) { tier(it) }
        TournamentSortKey.AGE -> nullsLast(view.descending) { row ->
            val number = row.eventId?.trim()?.toLongOrNull()
            val started = start(row)
            if (number == null && started == null) null else TournamentAge(started, number)
        }
        // Pienaakkosina samasta syystä kuin vastustajan nimi otteluluettelossa.
        TournamentSortKey.NAME -> nullsLast(view.descending) { it.name?.trim()?.lowercase()?.takeIf(String::isNotEmpty) }
    }
    return shown.sortedWith(comparator)
}

private fun <T : Comparable<T>> nullsLast(
    descending: Boolean,
    selector: (PlayerTournamentRow) -> T?,
): Comparator<PlayerTournamentRow> = Comparator { first, second ->
    val a = selector(first)
    val b = selector(second)
    when {
        a == null && b == null -> 0
        a == null -> 1
        b == null -> -1
        descending -> b.compareTo(a)
        else -> a.compareTo(b)
    }
}

/**
 * Turnauksen ikä vertailtavana: **pienempi on nuorempi**, koska Age alkaa nousevasta iästä.
 *
 * Alkamisaika ensin, myöhäisempi on nuorempi. Alkamisajaton on nuorin, koska Tournament Hall
 * listaa kaikki alkaneet turnaukset ja puuttuva on siis vielä täyttymässä. Kun aikaa ei ole
 * kenelläkään (hallia ei ole haettu), järjestys on numeron mukaan kuten 1.12.2026.
 * Saman ajan sisällä suurempi numero on nuorempi.
 */
internal data class TournamentAge(val start: String?, val number: Long?) : Comparable<TournamentAge> {
    override fun compareTo(other: TournamentAge): Int {
        val byStart = when {
            start == other.start -> 0
            start == null -> -1
            other.start == null -> 1
            else -> other.start.compareTo(start)
        }
        if (byStart != 0) return byStart
        return (other.number ?: Long.MIN_VALUE).compareTo(number ?: Long.MIN_VALUE)
    }
}
