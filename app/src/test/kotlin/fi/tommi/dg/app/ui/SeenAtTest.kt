package fi.tommi.dg.app.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

/** Hetken muoto ja keskiyö (Tommin tilaus 30.12.2026: tältä päivältä ei päivämäärää). */
class SeenAtTest {

    private fun hetki(teksti: String) = LocalDateTime.parse(teksti).toInstant(ZoneOffset.UTC).toEpochMilli()

    private fun muoto(hetki: String, tanaan: String) =
        SeenAt.format(hetki(hetki), LocalDate.parse(tanaan), ZoneOffset.UTC)

    @Test
    fun `tama paiva on pelkka kellonaika`() {
        assertEquals("22:15", muoto("2026-12-30T22:15:00", "2026-12-30"))
        assertEquals("00:00", muoto("2026-12-30T00:00:00", "2026-12-30"))
    }

    @Test
    fun `eilinen saa paivan vaikka siita olisi minuutti`() {
        assertEquals("30 Dec 23:59", muoto("2026-12-30T23:59:00", "2026-12-31"))
    }

    @Test
    fun `edellinen vuosi nakyy vuotena`() {
        assertEquals("31 Dec 2026 23:59", muoto("2026-12-31T23:59:00", "2027-01-01"))
    }

    @Test
    fun `odotus paattyy keskiyohon eika koskaan nollaan`() {
        assertEquals(60_000L, millisToMidnight(hetki("2026-12-30T23:59:00"), ZoneOffset.UTC))
        assertEquals(1_000L, millisToMidnight(hetki("2026-12-30T23:59:59") + 999, ZoneOffset.UTC))
        // Kesäaikaan siirryttäessä vuorokausi on 23 tuntia.
        val helsinki = ZoneId.of("Europe/Helsinki")
        val aamuyo = LocalDate.of(2026, 3, 29).atStartOfDay(helsinki).toInstant().toEpochMilli()
        assertEquals(23 * 60 * 60 * 1000L, millisToMidnight(aamuyo, helsinki))
    }
}
