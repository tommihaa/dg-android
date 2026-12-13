package fi.tommi.dg.scrape

import fi.tommi.dg.domain.MatchId
import fi.tommi.dg.domain.MessageSource
import java.io.File
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Sivusta viestiksi -koonti (13.12.2026), jota sekä lauta että selainsivujen tuonti kutsuvat.
 * Tuonnissa sivu tulee selaimesta eikä sovelluksen omasta hausta, joten portin on
 * hylättävä mikä tahansa otsikollinen sivu jolla ei ole viestiä.
 */
class PageMessagesTest {

    private fun fixture(name: String): String =
        checkNotNull(javaClass.getResourceAsStream("/fixtures/$name")) {
            "Fixture puuttuu: $name"
        }.reader(Charsets.UTF_8).readText()

    private fun read(name: String) = PageMessages.read(fixture(name), "tommih", 42L)

    @Test
    fun `lautasivun chat on ottelun viesti saapumishetkella`() {
        val chat = read("chat_thread_says.html") as PageMessages.Result.Chat
        assertEquals("just too good for me for sure ...", chat.message.body)
        assertEquals("vastapelaaja", chat.message.opponent)
        assertEquals(MessageSource.GAME_MESSAGE, chat.message.source)
        assertEquals(42L, chat.message.receivedAtEpochMillis)
        assertEquals("/bg/move/5292855/889", chat.pageKey)
    }

    @Test
    fun `paattymissivun chat saa avaimeksi ottelun`() {
        val chat = read("match_over_says.html") as PageMessages.Result.Chat
        assertEquals("Another good win! Keep it going!", chat.message.body)
        assertEquals("vastapelaaja", chat.message.opponent)
        assertEquals(MatchId("7000006"), chat.message.matchId)
        assertEquals("match:7000006", chat.pageKey)
    }

    @Test
    fun `pikaviesti on jonon viesti ja ilmoitus erotetaan`() {
        val quick = read("inbox_quick_message.html") as PageMessages.Result.Inbox
        assertEquals(MessageSource.QUICK_MESSAGE, quick.message.source)
        assertEquals("vastapelaaja", quick.message.opponent)
        assertTrue(read("inbox_telegram.html") is PageMessages.Result.Announcement)
    }

    @Test
    fun `viestiton sivu ei tuota viestia`() {
        // Kartoitus 13.12.2026: nämä jäsentyivät ennen runkoporttia tuntemattomiksi viesteiksi.
        val pages = File("src/test/resources/fixtures").listFiles()!!.map { it.name }.filter { it.endsWith(".html") }
        val viestisivut = setOf(
            "chat_thread.html", "chat_thread_aakkoset.html", "chat_thread_long_quote.html",
            "chat_thread_says.html", "match_over_says.html", "inbox_quick_message.html",
            "inbox_telegram.html",
        )
        val vaarat = pages.filter { it !in viestisivut }
            .filter { read(it) != PageMessages.Result.None }
        assertEquals(emptyList<String>(), vaarat)
    }

    @Test
    fun `vastustaja luetaan paneeleista vain kun oma nimi erottaa sen`() {
        val board = checkNotNull(BoardParser.parse(fixture("move_board.html")))
        val names = board.players.map { it.player.displayName }
        assertEquals(null, PageMessages.opponentName(board, null))
        val other = names.first()
        val me = names.last()
        assertEquals(other, PageMessages.opponentName(board, me))
    }

    @Test
    fun `selaimen tuottama tiedosto jasentyy samoiksi viesteiksi`() {
        // `captured_pages_browser.json` on käyttäjäskriptin tuottama tiedosto 13.12.2026:
        // fixture-sivut avattiin selaimessa skriptin kanssa, ja tiedosto on selaimen
        // `outerHTML` eikä lähdetiedosto. Tämä todentaa että selaimen sarjallistama DOM
        // jäsentyy kuten sivuston lähettämä sivu.
        val file = fi.tommi.dg.domain.readCapturedPagesJson(fixture("captured_pages_browser.json"))
            as fi.tommi.dg.domain.CapturedPagesImport.Read
        assertEquals(0, file.unreadable)
        val bodies = file.pages.map { page ->
            when (val r = PageMessages.read(page.html, "tommih", page.capturedAtEpochMillis)) {
                is PageMessages.Result.Chat -> r.message.body
                is PageMessages.Result.Inbox -> r.message.body
                else -> error("${page.url}: $r")
            }
        }
        assertEquals(
            listOf(
                "just too good for me for sure ...",
                "Great match!",
                "Another good win! Keep it going!",
                "thanks for the heads up, i had no time to look at it yet",
            ),
            bodies,
        )
    }
}
