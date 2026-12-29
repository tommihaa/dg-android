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
        assertEquals(TopLayout(compact = false, switchInBar = false), koko(411, 914))
        // Jaettu näyttö voi olla matala ja silti pystyasentoinen.
        assertEquals(TopLayout(compact = false, switchInBar = false), koko(411, 430))
    }

    @Test
    fun tablettiPysyyEnnallaanMolemminPain() {
        assertEquals(TopLayout(compact = false, switchInBar = false), koko(1280, 800))
        assertEquals(TopLayout(compact = false, switchInBar = false), koko(800, 1280))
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
