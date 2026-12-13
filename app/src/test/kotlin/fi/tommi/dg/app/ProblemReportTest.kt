package fi.tommi.dg.app

import fi.tommi.dg.app.session.SettingsTransfer
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Ongelmaraportin muodostus (Tommin tilaus 3.12.2026). Kaksi asiaa: tunnukset ja nimet eivät
 * päädy tekstiin, ja jokainen luvattu kenttä on paikallaan.
 */
class ProblemReportTest {

    private val device = ProblemReport.Device(
        appVersion = "2.3",
        appCode = 19,
        manufacturer = "Google",
        model = "Pixel 8a",
        androidRelease = "16",
        sdk = 36,
        displayWidthPx = 1080,
        displayHeightPx = 2400,
        windowWidthDp = 411,
        windowHeightDp = 914,
        smallestWidthDp = 411,
        density = 2.625f,
        densityDpi = 420,
        fontScale = 1.15f,
        landscape = false,
        chromebook = false,
    )

    private val board = ProblemReport.BoardLayout(
        boxWidthDp = 640, boxHeightDp = 360, boardWidthDp = 520, sideRoomDp = 112,
        portraitWindow = false, writing = false, panelBelow = false, fits = false,
        marginCards = true, compactPanel = true, trayFacts = false,
    )

    /** Kaikki laitteen asetustiedostot, myös ne joita raportti ei saa lukea. */
    private val prefs: Map<String, Map<String, Any>> = mapOf(
        "dg_board_style" to mapOf("style" to "CLASSIC"),
        "dg_full_screen" to mapOf("on" to true),
        "dg_gestures" to mapOf("off" to setOf("TAB_SWIPE", "PULL_TO_REFRESH")),
        "dg_message_filter" to mapOf("opponent" to "SecretOpponent"),
        "dg_credentials" to mapOf("login" to "SecretLogin", "password" to "SecretPassword"),
        "dg_player_ratings" to mapOf("SecretRated" to "1612"),
    )

    private fun report(board: ProblemReport.BoardLayout? = this.board) =
        ProblemReport.build(device, { prefs[it].orEmpty() }, board)

    @Test
    fun tunnuksetJaNimetPuuttuvat() {
        val text = report()
        for (secret in listOf("SecretOpponent", "SecretLogin", "SecretPassword", "SecretRated", "message_filter", "credentials")) {
            assertFalse("raportissa on $secret", secret in text)
        }
    }

    @Test
    fun poisjatettavaTiedostoOnSiirrettavienJoukossa() {
        // Vanhentunut poikkeus ei suojaisi mitään: jos tiedosto nimetään uudelleen, tämä kaatuu
        // ja uusi nimi lisätään poikkeukseen.
        assertTrue(SettingsTransfer.FILES.containsAll(ProblemReport.EXCLUDED))
    }

    @Test
    fun laitteenJaNaytonKentatOvatPaikallaan() {
        val text = report()
        for (expected in listOf(
            "App: 2.3 (19)",
            "Device: Google Pixel 8a",
            "Android: 16 (API 36)",
            "Display: 1080 x 2400 px",
            "Window: 411 x 914 dp, smallest width 411 dp",
            "Density: 2.625 (420 dpi), font scale 1.15",
            "Orientation: portrait",
        )) {
            assertTrue("puuttuu: $expected\n$text", expected in text)
        }
    }

    @Test
    fun laudanAsetteluKerrotaan() {
        val text = report()
        assertTrue(text, "Last board: 640 x 360 dp, landscape" in text)
        assertTrue(text, "Board width 520 dp, room beside it 112 dp" in text)
        assertTrue(text, "Panel: does not fit, player cards in the margin" in text)
        assertTrue(text, "compactPanel=true" in text)
        assertTrue(report(board = null).contains("Last board: none shown"))
        assertTrue(report(board.copy(panelBelow = true, portraitWindow = true)).contains("Panel: below the board"))
        assertTrue(report(board.copy(fits = true, marginCards = false)).contains("Panel: beside the board"))
    }

    @Test
    fun kuvausOnViestinAlussaJaTiedotSenPerassa() {
        val details = report()
        val body = ProblemReport.body("  The panel covers my checkers  ", details)
        assertTrue(body, body.startsWith("What happened:\nThe panel covers my checkers\n\n--- DG Android details"))
        assertTrue(body.endsWith(details))
        // Tyhjä kuvaus jättää otsikon, jotta sen alle voi kirjoittaa sähköpostisovelluksessa.
        assertTrue(ProblemReport.body("", details).startsWith("What happened:\n\n\n---"))
        assertFalse("tiedoissa ei ole enää omaa otsikkoa", "What happened" in details)
    }

    @Test
    fun vastaanottajaOnKehittajanOsoite() {
        assertTrue(ProblemReport.ADDRESS == "no.jopas@gmail.com")
    }

    @Test
    fun asetuksetOvatMukanaTyyppeineen() {
        val text = report()
        assertTrue(text, "board_style: style=CLASSIC" in text)
        assertTrue(text, "full_screen: on=true" in text)
        assertTrue(text, "gestures: off=[PULL_TO_REFRESH+TAB_SWIPE]" in text)
        // Tiedosto jossa ei ole mitään kerrotaan oletuksiksi, jotta puuttuminen ei näytä viralta.
        assertTrue(text, "dice_style: defaults" in text)
        val listed = SettingsTransfer.FILES.filterNot { it in ProblemReport.EXCLUDED }
        for (file in listed) assertTrue("puuttuu $file", "\n${file.removePrefix("dg_")}: " in text)
    }
}
