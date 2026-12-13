package fi.tommi.dg.app.ui

import fi.tommi.dg.domain.PlayerTournamentRow
import org.junit.Assert.assertEquals
import org.junit.Test

/** Turnauslistan lajittelu ja `active games` -suodatin (29.11.2026). */
class TournamentListViewTest {

    private fun row(name: String?, active: Boolean, id: String = name ?: "x") = PlayerTournamentRow(
        name = name,
        eventId = id,
        eventPath = "/bg/event/$id",
        winsText = "0",
        activeMatchPath = if (active) "/bg/game/1$id/" else null,
        whenText = null,
    )

    private val a = row("Alpha", active = true, id = "1")
    private val b = row("bravo", active = false, id = "2")
    private val c = row("Charlie", active = true, id = "3")
    private val d = row(null, active = false, id = "4")
    private val rows = listOf(c, b, d, a)
    private val tiers = mapOf("1" to 0, "2" to 4, "3" to 2)
    private val tier: (PlayerTournamentRow) -> Int? = { tiers[it.eventId] }

    @Test
    fun oletusOnSivustonJarjestysJaKaikkiRivit() {
        assertEquals(rows, rows.arranged(TournamentListView(), tier))
    }

    @Test
    fun rarityAlkaaHarvinaisimmastaJaTuntematonOnViimeisena() {
        val view = TournamentListView().tapped(TournamentSortKey.RARITY)
        assertEquals(true, view.descending)
        assertEquals(listOf(b, c, a, d), rows.arranged(view, tier))
        val up = view.tapped(TournamentSortKey.RARITY)
        assertEquals(listOf(a, c, b, d), rows.arranged(up, tier))
        assertEquals(null, up.tapped(TournamentSortKey.RARITY).key)
    }

    @Test
    fun nimiAlkaaAstaPienaakkosinaJaNimetonOnViimeisena() {
        val view = TournamentListView().tapped(TournamentSortKey.NAME)
        assertEquals(false, view.descending)
        assertEquals(listOf(a, b, c, d), rows.arranged(view, tier))
        assertEquals(listOf(c, b, a, d), rows.arranged(view.tapped(TournamentSortKey.NAME), tier))
    }

    @Test
    fun ikaAlkaaUusimmastaNumeronArvonMukaanJaNumerotonOnViimeisena() {
        // Numerot eri pituisia, jotta merkkijonovertailu paljastuisi: 9 < 10 < 100.
        val old = row("Old", active = false, id = "9")
        val mid = row("Mid", active = false, id = "10")
        val young = row("Young", active = false, id = "100")
        val none = row("None", active = false, id = "x")
        val list = listOf(mid, none, old, young)
        val view = TournamentListView().tapped(TournamentSortKey.AGE)
        assertEquals(false, view.descending)
        assertEquals(listOf(young, mid, old, none), list.arranged(view, tier))
        val back = view.tapped(TournamentSortKey.AGE)
        assertEquals(listOf(old, mid, young, none), list.arranged(back, tier))
        assertEquals(null, back.tapped(TournamentSortKey.AGE).key)
    }

    @Test
    fun ikaLuetaanAlkamisajastaJaAlkamatonOnNuorin() {
        // Raakasivujen pari (tournament_hall.html 26.8.2026): pienempi numero alkoi myöhemmin.
        val later = row("111280", active = false)
        val earlier = row("111291", active = false)
        val unstarted = row("115113", active = false)
        val starts = mapOf("111280" to "2025-12-10 19:02:54", "111291" to "2025-12-05 21:14:55")
        val view = TournamentListView().tapped(TournamentSortKey.AGE)
        val list = listOf(earlier, later, unstarted)
        assertEquals(listOf(unstarted, later, earlier), list.arranged(view, tier) { starts[it.eventId] })
        assertEquals(
            listOf(earlier, later, unstarted),
            list.arranged(view.tapped(TournamentSortKey.AGE), tier) { starts[it.eventId] },
        )
    }

    @Test
    fun suodatinNayttaaVainKaynnissaOlevatJaSailyttaaJarjestyksen() {
        val view = TournamentListView().toggledActive()
        assertEquals(listOf(c, a), rows.arranged(view, tier))
        assertEquals(listOf(a, c), rows.arranged(view.tapped(TournamentSortKey.NAME), tier))
        assertEquals(rows, rows.arranged(view.toggledActive(), tier))
    }

    @Test
    fun toinenPerusteAlkaaOmastaSuunnastaanJaSuodatinSailyy() {
        val view = TournamentListView(activeOnly = true).tapped(TournamentSortKey.NAME)
            .tapped(TournamentSortKey.RARITY)
        assertEquals(TournamentListView(TournamentSortKey.RARITY, descending = true, activeOnly = true), view)
    }
}
