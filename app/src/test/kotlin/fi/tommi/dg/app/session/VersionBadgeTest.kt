package fi.tommi.dg.app.session

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Versiorivin päivitysmerkki (Tommin tilaus 10.12.2026), ks. [VersionBadge].
 *
 * Neljä tilaa joista tilaus puhuu: ensiasennus, päivitys, kuittaus versioriviltä ja Infon
 * avaus joka ei kuittaa. Viimeinen on kytkentä eikä logiikkaa, joten se tarkistetaan
 * `MainActivity`n lähteestä samaan tapaan kuin `ChangelogTest` lukee `build.gradle.kts`:n.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class VersionBadgeTest {

    private class Muisti(var arvo: Long? = null) : ChangesSeenStore {
        override fun seen(): Long? = arvo
        override fun save(code: Long) {
            arvo = code
        }
    }

    @Test
    fun ensiasennusEiNaytaMerkkiaJaKirjaaKoodinKuitatuksi() {
        val muisti = Muisti()
        assertFalse(VersionBadge(muisti, installed = 26, updated = false).unseen.value)
        assertEquals(26L, muisti.arvo)
    }

    /** Päivitys versiosta joka ei vielä tallentanut mitään: merkki näkyy silti. */
    @Test
    fun paivitysMerkinEnsimmaiseenVersioonNayttaaMerkin() {
        val muisti = Muisti()
        assertTrue(VersionBadge(muisti, installed = 26, updated = true).unseen.value)
        assertNull("kuittaamaton päivitys ei kirjaa mitään", muisti.arvo)
    }

    @Test
    fun uudempiKoodiNayttaaMerkin() {
        assertTrue(VersionBadge(Muisti(25), installed = 26, updated = true).unseen.value)
    }

    @Test
    fun samaKoodiEiNaytaMerkkia() {
        assertFalse(VersionBadge(Muisti(26), installed = 26, updated = true).unseen.value)
    }

    @Test
    fun kuittausSammuttaaMerkinJaSailyyUudelleKaynnistykselle() {
        val muisti = Muisti(25)
        val merkki = VersionBadge(muisti, installed = 26, updated = true)
        merkki.acknowledge()
        assertFalse(merkki.unseen.value)
        assertEquals(26L, muisti.arvo)
        assertFalse(VersionBadge(muisti, installed = 26, updated = true).unseen.value)
    }

    @Test
    fun ilmanKuittaustaMerkkiJaaSeuraavaanKaynnistykseen() {
        val muisti = Muisti(25)
        VersionBadge(muisti, installed = 26, updated = true)
        assertTrue(VersionBadge(muisti, installed = 26, updated = true).unseen.value)
    }

    @Test
    fun tallennettuKoodiSailyyLevylla() {
        val prefs = ApplicationProvider.getApplicationContext<Context>()
            .getSharedPreferences("testi_versiomerkki", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        assertNull(SharedPrefsChangesSeen(prefs).seen())
        SharedPrefsChangesSeen(prefs).save(26)
        assertEquals(26L, SharedPrefsChangesSeen(prefs).seen())
    }

    /**
     * Molemmat versiorivit kuittaavat ja Infon Changes ei. Testi ajetaan `app`-moduulin
     * hakemistosta, joten polku on siitä suhteellinen.
     */
    @Test
    fun vainVersiorivitKuittaavatInfoEi() {
        val lahde = File("src/main/kotlin/fi/tommi/dg/app/MainActivity.kt").readText(Charsets.UTF_8)
        val kuittaukset = Regex("""onOpenChanges = \{\s*container\.versionBadge\.acknowledge\(\)""")
            .findAll(lahde).count()
        assertEquals("Top Page ja Settings kuittaavat", 2, kuittaukset)
        assertEquals(2, Regex("""versionBadge\.acknowledge\(\)""").findAll(lahde).count())
        val info = lahde.lines().single { "InfoSection.Changes ->" in it }
        assertFalse(info, "versionBadge" in info)
    }
}
