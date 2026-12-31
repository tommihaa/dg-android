package fi.tommi.dg.app.ui

import fi.tommi.dg.app.session.DeviceSettingsGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Haku laiteasetuksista (30.12.2026) ja vartija ettei uusi kytkin jää siitä pois. */
class SettingsSearchTest {

    private val lahde = File("src/main/kotlin/fi/tommi/dg/app/ui/SettingsSearch.kt").readText()
    private val ruutu = File("src/main/kotlin/fi/tommi/dg/app/ui/SettingsScreen.kt").readText()
    private val merkkijonot = Regex("""<string name="([^"]+)">(.*?)</string>""", RegexOption.DOT_MATCHES_ALL)
        .findAll(File("src/main/res/values/strings.xml").readText(Charsets.UTF_8))
        .associate { it.groupValues[1] to it.groupValues[2] }

    private val rivit = Regex("""SettingEntry\(DeviceSettingsGroup\.(\w+), R\.string\.(\w+)""")
        .findAll(lahde).map { it.groupValues[1] to it.groupValues[2] }.toList()

    @Test
    fun `jokainen kytkin loytyy haulla`() {
        val kytkimet = merkkijonot.keys.filter { it.startsWith("settings_") && it.endsWith("_toggle") }
        assertTrue(kytkimet.size >= 28)
        val puuttuu = kytkimet - rivit.map { it.second }.toSet()
        assertTrue("haku ei tunne: $puuttuu", puuttuu.isEmpty())
    }

    /** Ryhmä ja nimi yhdessä ovat haun kohde, joten sama pari kahdesti vierittäisi kahteen paikkaan. */
    @Test
    fun `kohde on yksikasitteinen`() {
        val parit = rivit.map { (ryhma, avain) -> ryhma to merkkijonot.getValue(avain) }
        assertEquals(parit.size, parit.toSet().size)
    }

    /** Kohteen ryhmä on se jossa asetus piirretään: väärä ryhmä avaisi väärän taiton eikä vierittäisi. */
    @Test
    fun `ryhma on sama kuin ruudulla`() {
        val osat = ruutu.split("DeviceFold(DeviceSettingsGroup.").drop(1)
            .associate { it.substringBefore(',') to it }
        assertEquals(DeviceSettingsGroup.entries.map { it.name }.toSet(), osat.keys)
        val vaarin = rivit.filter { (_, avain) -> avain.endsWith("_toggle") }
            .filter { (ryhma, avain) -> "R.string.$avain" !in osat.getValue(ryhma) }
        assertTrue("ruudulla eri ryhmässä: $vaarin", vaarin.isEmpty())
    }

    private val osumat = listOf(
        SettingHit(DeviceSettingsGroup.BOARD, "Board", "Show Swap Dice", "The button for changing the order"),
        SettingHit(DeviceSettingsGroup.PLAYING, "Playing", "Higher die first", "Your turn starts with the higher die"),
        SettingHit(DeviceSettingsGroup.THEME, "Theme", "Dice", ""),
    )

    @Test
    fun `jokaisen sanan on osuttava ja nimi on ennen selitetta`() {
        assertEquals(listOf("Show Swap Dice"), searchSettings("swap ORDER", osumat).map { it.label })
        assertEquals(listOf("Higher die first"), searchSettings("die", osumat).map { it.label })
        assertEquals(listOf("Dice"), searchSettings("theme", osumat).map { it.label })
        assertTrue(searchSettings("zzz", osumat).isEmpty())
        assertTrue(searchSettings("  ", osumat).isEmpty())
    }
}
