package fi.tommi.dg.app.ui

import org.junit.Assert.assertEquals
import org.junit.Test

/** Milloin otteluluettelo tiivistyy ([topLayout], Tommin valinta 29.12.2026). */
class TopLayoutTest {

    private fun koko(w: Int, h: Int, teksti: Float = 1f) =
        topLayout(landscape = w > h, widthDp = w, heightDp = h, fontScale = teksti)

    @Test
    fun puhelinVaakanaTiivistyyJaValitsinOnPalkissa() {
        assertEquals(TopLayout(compact = true, switchInBar = true), koko(914, 411))
    }

    @Test
    fun puhelinPystyssaPysyyEnnallaan() {
        assertEquals(PYSTY_KIINNI, koko(411, 914))
        // Jaettu näyttö voi olla matala ja silti pystyasentoinen: alaosa on silloin listan lopussa.
        assertEquals(PYSTY_VIERII, koko(411, 430))
    }

    @Test
    fun tablettiPysyyEnnallaanMolemminPain() {
        assertEquals(TopLayout(compact = false, switchInBar = false), koko(1280, 800))
        assertEquals(PYSTY_KIINNI, koko(800, 1280))
    }

    /** Kiinteä alaosa söisi ottelut suurella tekstillä, joten raja kasvaa sen mukana (30.12.2026). */
    @Test
    fun suuriTekstiIrrottaaAlaosan() {
        assertEquals(PYSTY_KIINNI, koko(411, 914, 1.5f))
        assertEquals(PYSTY_VIERII, koko(411, 914, 2f))
        assertEquals(PYSTY_VIERII, koko(360, 599))
        assertEquals(PYSTY_KIINNI, koko(360, 600))
    }

    private companion object {
        val PYSTY_KIINNI = TopLayout(compact = false, switchInBar = false, matchesFirst = true, pinnedFooter = true)
        val PYSTY_VIERII = PYSTY_KIINNI.copy(pinnedFooter = false)
    }

    @Test
    fun kapeaPuhelinPitaaValitsimenOmallaRivillaan() {
        assertEquals(TopLayout(compact = true, switchInBar = false), koko(720, 360))
    }

    @Test
    fun suuriTekstiPalauttaaValitsimenOmalleRivilleen() {
        assertEquals(TopLayout(compact = true, switchInBar = false), koko(914, 411, 1.3f))
        // Pienennetty teksti ei laske rajaa.
        assertEquals(TopLayout(compact = true, switchInBar = false), koko(780, 411, 0.85f))
    }
}
