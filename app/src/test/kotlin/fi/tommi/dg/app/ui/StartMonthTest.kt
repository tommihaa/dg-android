package fi.tommi.dg.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Turnauksen alkamiskuukausi Tournament Hallin ajasta (Tommin toive 2.12.2026). */
class StartMonthTest {

    @Test
    fun hallinAikaKuukaudeksi() {
        assertEquals("Dec 2025", StartMonth.fromSite("2025-12-10 19:02:54"))
        assertEquals("Aug 2026", StartMonth.fromSite(" 2026-08-26 14:12:04"))
        assertNull(StartMonth.fromSite("Play has not yet begun"))
        assertNull(StartMonth.fromSite(null))
    }
}
