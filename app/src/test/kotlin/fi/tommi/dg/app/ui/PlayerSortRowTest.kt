package fi.tommi.dg.app.ui

import fi.tommi.dg.domain.PlayerListLink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Pelaajalistan Sort by -siruriville luettavat tiedot (29.11.2026). */
class PlayerSortRowTest {

    @Test
    fun lajittelijanSanaLuetaanSivunLinkista() {
        assertEquals("Rating", playerSortLabel(PlayerListLink("Sort By Rating", "/bg/plist?type=rate&length=100")))
        assertEquals("Experience", playerSortLabel(PlayerListLink(" Sort By Experience ", "/bg/plist?type=exp")))
    }

    @Test
    fun sivuttajaEiOleLajittelija() {
        assertNull(playerSortLabel(PlayerListLink("Next 100", "/bg/plist?type=rate&start=101&length=100")))
    }

    @Test
    fun valittuPerusteLuetaanTypeParametrista() {
        assertEquals("rate", playerSortType("/bg/plist?type=rate&start=101&length=100"))
        assertEquals("name", playerSortType("/bg/plist?length=100&type=name"))
        assertNull(playerSortType("/bg/plist"))
        assertNull(playerSortType(null))
    }

    @Test
    fun loungenLinkiltaValintaLuetaanSivuttajasta() {
        val next = PlayerListLink("Next 100", "/bg/plist?type=rate&start=101&length=100")
        assertEquals("rate", activePlayerSort("/bg/plist", listOf(next)))
        assertEquals("name", activePlayerSort("/bg/plist?type=name&length=100", listOf(next)))
        assertNull(activePlayerSort(null, emptyList()))
    }
}
