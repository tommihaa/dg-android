package fi.tommi.dg.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Sanelunappi asemamerkinnässä (24.12.2026), ks. `Dictation.kt`. */
class DictationTest {

    @Test
    fun saneltuTulleeTyhjaanKenttaanSellaisenaan() {
        assertEquals("pidän ankkurin", appendDictated("", " pidän ankkurin "))
        assertEquals("pidän ankkurin", appendDictated("  ", "pidän ankkurin"))
    }

    @Test
    fun toinenPatkaJatkaaEnsimmaista() {
        val first = appendDictated("", "pidän ankkurin")
        assertEquals("pidän ankkurin koska kotialue on vahva", appendDictated(first, "koska kotialue on vahva"))
    }

    @Test
    fun valilyontiEiTuplaannu() {
        assertEquals("race 40 pips", appendDictated("race ", "40 pips"))
        assertEquals("race\n40 pips", appendDictated("race\n", "40 pips"))
    }

    @Test
    fun tyhjaTulosEiMuutaKirjoitettua() {
        assertEquals("oma teksti ", appendDictated("oma teksti ", null))
        assertEquals("oma teksti ", appendDictated("oma teksti ", "  "))
    }

    /**
     * Ilman `queries`-lohkoa Android 11 piilottaa palvelun ja nappi katoaisi hiljaa. Lupaa ei
     * pyydetä, koska tietosuojaseloste ja App Help sanovat niin.
     */
    @Test
    fun manifestiNakeePalvelunMuttaEiPyydaMikrofonia() {
        val manifest = File("src/main/AndroidManifest.xml").readText()
        val queries = manifest.substringAfter("<queries>").substringBefore("</queries>")
        assertTrue("android.speech.action.RECOGNIZE_SPEECH" in queries)
        assertFalse("RECORD_AUDIO" in manifest)
    }
}
