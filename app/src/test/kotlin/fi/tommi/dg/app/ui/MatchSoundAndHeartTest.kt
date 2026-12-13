package fi.tommi.dg.app.ui

import fi.tommi.dg.app.R
import fi.tommi.dg.app.session.BoardShuffleStore
import fi.tommi.dg.app.session.BoardStyle
import fi.tommi.dg.app.session.MatchSound
import fi.tommi.dg.app.session.boardForMatch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * Ottelun äänen valinta ([pickMatchSound]) ja sydänkäyrän muoto ([ecg]), molemmat Tommin
 * valintoja 8.12.2026 (`docs/ASETUKSET.md`).
 */
class MatchSoundAndHeartTest {

    @Test
    fun valittuAaniSoiSellaisenaan() {
        MatchSound.entries.filter { it != MatchSound.RANDOM }.forEach { valittu ->
            assertEquals(valittu, pickMatchSound(valittu, last = MatchSound.GONG))
        }
    }

    @Test
    fun satunnainenIlmanOtteluaEiToistaEdellista() {
        val arpa = Random(7)
        var edellinen: MatchSound? = null
        val kuullut = mutableSetOf<MatchSound>()
        repeat(200) {
            val seuraava = pickMatchSound(MatchSound.RANDOM, edellinen, random = arpa)
            assertNotEquals(MatchSound.RANDOM, seuraava)
            assertNotEquals(edellinen, seuraava)
            kuullut += seuraava
            edellinen = seuraava
        }
        assertEquals(setOf(MatchSound.GONG, MatchSound.WIND_CHIME, MatchSound.SCHOOL_BELL), kuullut)
    }

    /** Sama ottelu soi aina samalla äänellä, myös kun edellinen ääni vaihtelee (10.12.2026). */
    @Test
    fun satunnainenOnOttelunOma() {
        (5_300_000..5_300_050).map { it.toString() }.forEach { ottelu ->
            val ensin = pickMatchSound(MatchSound.RANDOM, last = null, matchId = ottelu)
            MatchSound.entries.forEach { edellinen ->
                assertEquals(ensin, pickMatchSound(MatchSound.RANDOM, last = edellinen, matchId = ottelu))
            }
            assertNotEquals(MatchSound.RANDOM, ensin)
        }
    }

    /**
     * Ääni ei seuraa lautaa: oletusjoukon kolmella laudalla ja kolmella äänellä kaikki yhdeksän
     * yhdistelmää esiintyvät peräkkäisillä otteluiden numeroilla, joten yhdistelmä erottaa
     * otteluita paremmin kuin lauta yksin.
     */
    @Test
    fun laudallaJaAanellaOnYhdeksanYhdistelmaa() {
        val yhdistelmat = (5_300_000..5_300_200).map { it.toString() }.map { ottelu ->
            boardForMatch(ottelu, BoardShuffleStore.DEFAULT_POOL) to pickMatchSound(MatchSound.RANDOM, null, ottelu)
        }
        assertEquals(9, yhdistelmat.toSet().size)
        // Jakauma on tasainen: yksikään yhdistelmä ei vie yli kahta kertaa tasaosuuttaan.
        yhdistelmat.groupingBy { it }.eachCount().values.forEach { assertTrue(it < 2 * 201 / 9) }
    }

    /** Tommin valinnat 10.12.2026: hyväksytyt äänet, ja merkitsemättömät laudat jakavat ne. */
    @Test
    fun noppaJaNappulaSeuraavatLautaa() {
        val nopat = BoardStyle.entries.associateWith { boardSoundRes(WoodSound.DICE, it) }
        assertEquals(R.raw.dice_soft_tray, nopat[BoardStyle.MONTE_CARLO_VARIANT])
        assertEquals(R.raw.dice_felt_pour, nopat[BoardStyle.DECO])
        assertEquals(R.raw.dice_leather_cup, nopat[BoardStyle.OAK_LEATHER])
        listOf(BoardStyle.SITE, BoardStyle.X22, BoardStyle.MAPLE).forEach { assertEquals(R.raw.dice_backgammon_a, nopat[it]) }
        listOf(BoardStyle.WALNUT, BoardStyle.OLIVE).forEach { assertEquals(R.raw.dice_backgammon_b, nopat[it]) }
        assertEquals(R.raw.checker_felt_soft, boardSoundRes(WoodSound.CHECKER, BoardStyle.MONTE_CARLO_VARIANT))
        assertEquals(R.raw.checker_felt, boardSoundRes(WoodSound.CHECKER, BoardStyle.DECO))
        assertEquals(R.raw.checker_leather, boardSoundRes(WoodSound.CHECKER, BoardStyle.OAK_LEATHER))
        listOf(BoardStyle.SITE, BoardStyle.X22, BoardStyle.MAPLE, BoardStyle.WALNUT, BoardStyle.OLIVE)
            .forEach { assertEquals(R.raw.checker_wood, boardSoundRes(WoodSound.CHECKER, it)) }
        // Muut äänet eivät riipu laudasta.
        BoardStyle.entries.forEach { assertEquals(WoodSound.CUBE.res, boardSoundRes(WoodSound.CUBE, it)) }
    }

    @Test
    fun lyonninHuippuOnQrsKohdalla() {
        val huippu = (0..1000).map { it / 1000f }.maxBy { ecg(it) }
        assertEquals(0.39f, huippu, 0.002f)
        assertTrue(ecg(0.39f) > 0.95f)
    }

    /**
     * Pysähtynyt kuva ei saa olla suora viiva (ASETUKSET.md: suora viiva luetaan sydämen
     * pysähdykseksi). Kumpikin kiinteä vaihe (0,35 ja 0,42) näyttää kokonaisen lyönnin, koska
     * ruudulla on vähintään yksi jakso.
     */
    @Test
    fun pysahtynytKuvaNayttaaLyonnin() {
        listOf(0.35f, 0.42f).forEach { vaihe ->
            val arvot = (0..400).map { ecg(((it / 400f) + vaihe) % 1f) }
            assertTrue("vaihe $vaihe", arvot.max() - arvot.min() > 1f)
        }
    }
}
