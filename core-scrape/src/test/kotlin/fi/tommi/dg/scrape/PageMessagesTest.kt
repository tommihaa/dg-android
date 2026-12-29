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
            "inbox_telegram.html", "match_over_reply_says.html",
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

    @Test
    fun `chatista lahetetty on oma ottelun viesti ja vastaus sivun viestiin`() {
        val sent = checkNotNull(
            PageMessages.readSent(fixture("chat_thread_says.html"), "/bg/move/5292855/889", "gg", "tommih", 7L),
        )
        assertEquals("tommih", sent.message.sender)
        assertEquals("vastapelaaja", sent.message.opponent)
        assertEquals(MessageSource.GAME_MESSAGE, sent.message.source)
        assertEquals(7L, sent.message.receivedAtEpochMillis)
        assertEquals("/bg/move/5292855/889" to "just too good for me for sure ...", sent.replyToChat)
        assertEquals(null, sent.replyToInbox)
    }

    @Test
    fun `paattymissivulta lahetetty saa nimen sivun otsikosta`() {
        val sent = checkNotNull(
            PageMessages.readSent(fixture("match_over_says.html"), "/bg/move/7000006/1191", "ty", "tommih", 7L),
        )
        assertEquals("vastapelaaja", sent.message.opponent)
        assertEquals(MatchId("7000006"), sent.message.matchId)
    }

    @Test
    fun `jonon sivulta lahetetty on vastaus ja profiililta aloitus`() {
        val reply = checkNotNull(
            PageMessages.readSent(fixture("inbox_quick_message.html"), "/bg/sendmsg/91004", "thanks", "tommih", 7L),
        )
        assertEquals("vastapelaaja", reply.message.opponent)
        assertEquals(MessageSource.QUICK_MESSAGE, reply.message.source)
        assertEquals("vastapelaaja" to "Great match!", reply.replyToInbox)

        val start = checkNotNull(
            PageMessages.readSent(fixture("profile_page_other.html"), "/bg/sendmsg/21666", "hi", "tommih", 7L),
        )
        assertEquals("toinenpelaaja", start.message.opponent)
        assertEquals(MessageSource.QUICK_MESSAGE, start.message.source)
        assertEquals(null, start.replyToInbox)
        assertEquals(null, start.replyToChat)
    }

    @Test
    fun `paattymissivun Reply to on pikaviesti pistetaulukon pelaajalle`() {
        // Tommin selaimesta 29.12.2026: nämä kaksi sivua jäivät tuonnissa lukematta. Toisella
        // sivulla on vastustajan chat ja toisella ei, eikä kumpikaan muuta omaa viestiä.
        for (name in listOf("match_over_reply_says.html", "match_over_reply.html")) {
            val sent = checkNotNull(
                PageMessages.readSent(fixture(name), "/bg/sendmsg/91002", "ty gg", "pelaaja", 7L),
            ) { name }
            assertEquals("pelaaja", sent.message.sender)
            assertEquals("vastapelaaja", sent.message.opponent)
            assertEquals("ty gg", sent.message.body)
            assertEquals(MessageSource.QUICK_MESSAGE, sent.message.source)
            assertEquals(null, sent.message.matchId)
            assertEquals(7L, sent.message.receivedAtEpochMillis)
            assertEquals(null, sent.replyToChat)
            assertEquals(null, sent.replyToInbox)
        }
    }

    @Test
    fun `paattymissivun Reply to ei arvaa saajaa`() {
        // Tunnus jota pistetaulukossa ei ole.
        assertEquals(null, PageMessages.readSent(fixture("match_over_reply.html"), "/bg/sendmsg/910", "x", "pelaaja", 7L))
    }

    @Test
    fun `tuntematon lomake tai sivu ei tuota omaa viestia`() {
        assertEquals(null, PageMessages.readSent(fixture("profile_page_other.html"), "/bg/invite/new", "x", "tommih", 7L))
        assertEquals(null, PageMessages.readSent(fixture("forum_read.html"), "/bg/sendmsg/1", "x", "tommih", 7L))
    }
}
