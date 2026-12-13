package fi.tommi.dg.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Muutosloki (29.11.2026): jäsennys, haku ja vartija joka pitää lokin versionoston tahdissa.
 * Testi ajetaan `app`-moduulin hakemistosta, joten polut ovat siitä suhteellisia.
 */
class ChangelogTest {

    private val log = parseChangelog(File("src/main/assets/changes.md").readText(Charsets.UTF_8))

    /**
     * Uusin lohko on asennettava versio. Versionosto ilman lokin lohkoa kaatuu tähän, joten
     * Top Pagen versiorivi ei voi avata lokia jossa omaa versiota ei ole.
     */
    @Test
    fun uusinLohkoOnRakennettavaVersio() {
        val gradle = File("build.gradle.kts").readText()
        val code = Regex("""versionCode = (\d+)""").find(gradle)!!.groupValues[1]
        val name = Regex("""versionName = "([^"]+)"""").find(gradle)!!.groupValues[1]
        assertTrue(log.versions.first().heading, log.versions.first().heading.startsWith("$name ($code) · "))
    }

    /**
     * Versiokoodit jotka Play Console on vastaanottanut mutta joita ei julkaistu, joten niillä ei
     * ole lohkoa. Koodia ei voi käyttää uudelleen kerran ladattuna. 24: ensimmäisen 2.7-bundlen
     * muutoslokissa oli virheellinen kokoväite, ja versio julkistettiin koodilla 25
     * (`docs/JULKAISU.md` › Seuraava julkistus 2.7, 10.12.2026).
     */
    private val ohitetutKoodit = setOf(24)

    @Test
    fun jokaisellaVersiollaOnRivejaJaVersiokoodiLaskee() {
        assertTrue(log.intro.isNotEmpty())
        val codes = log.versions.map { v ->
            assertTrue(v.heading, v.items.isNotEmpty())
            Regex("""\((\d+)\)""").find(v.heading)!!.groupValues[1].toInt()
        }
        assertEquals(codes.sortedDescending(), codes)
        assertEquals((1..codes.first()).filterNot { it in ohitetutKoodit }.reversed(), codes)
    }

    /**
     * Uusimman lohkon lihavoidut nimet (`**nimi**`) ovat sovelluksen merkkijonoissa, sama
     * vartija kuin App Helpin `lihavoidutNimetOvatRuudulla`. Vanhat lohkot saavat nimetä
     * poistuneen nimen (*Fewest buttons*), koska loki on historiaa.
     */
    @Test
    fun uusimmanLohkonNimetOvatRuudulla() {
        val strings = Regex("""<string name="[^"]+">([^<]*)</string>""")
            .findAll(File("src/main/res/values/strings.xml").readText(Charsets.UTF_8))
            .map { it.groupValues[1].replace("\\'", "'") }
            .toSet()
        val names = log.versions.first().items.flatMap { item ->
            Regex("""\*\*(.+?)\*\*""").findAll(item).map { it.groupValues[1] }.toList()
        }
        assertTrue(names.isNotEmpty())
        val missing = names.filter { it !in strings && it != "Fewest buttons" }
        assertTrue("Ei merkkijonoissa: $missing", missing.isEmpty())
    }

    @Test
    fun lihavointiEiHaittaaHakua() {
        assertEquals("Turn on Tap to play now", changeItemPlain("Turn on **Tap to play** now"))
        val hits = searchChangelog("called Tap", log.versions)
        assertTrue(hits.first().heading.startsWith("2.5"))
    }

    @Test
    fun monirivinenRiviJatkuu() {
        val parsed = parseChangelog("# T\n\nIntro\nmore.\n\n## 1.1 (2) · x\n\n- one\n  two\n- three\n")
        assertEquals("Intro more.", parsed.intro)
        assertEquals(listOf("one two", "three"), parsed.versions.single().items)
    }

    @Test
    fun hakuJattaaVainOsuneetRivitJaVersiot() {
        val hits = searchChangelog("higher DIE", log.versions)
        assertTrue(hits.isNotEmpty())
        assertTrue(hits.all { v -> v.items.all { it.contains("higher", true) && it.contains("die", true) } })
        assertTrue(hits.first().heading.startsWith("2.2"))
        assertEquals(log.versions, searchChangelog("  ", log.versions))
        assertTrue(searchChangelog("zzzqqq", log.versions).isEmpty())
    }

    /** Versionumero otsikossa löytää koko version, vaikka sana ei olisi rivillä. */
    @Test
    fun versionumeroLoytaaVersion() {
        val hits = searchChangelog("1.8.1", log.versions)
        assertEquals(1, hits.size)
        assertEquals(log.versions.first { it.heading.startsWith("1.8.1") }.items, hits.single().items)
    }
}
