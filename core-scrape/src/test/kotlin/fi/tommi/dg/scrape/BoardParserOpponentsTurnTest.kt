package fi.tommi.dg.scrape

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

/**
 * Vastustajan vuoro luetaan teoista (`BoardState.opponentsTurn`).
 *
 * Fixture `move_opponents_turn.html` on Marathon-ottelun sivu 18.11.2026: vastustaja on
 * heittänyt 5-2 muttei siirtänyt, ja sivu tarjoaa vain `Next Game>>`, `Review Game` ja
 * `Skip Game`. Nimet ja tunnisteet on vaihdettu.
 */
class BoardParserOpponentsTurnTest {

    private fun fixture(name: String): String =
        checkNotNull(javaClass.getResourceAsStream("/fixtures/$name")) {
            "Fixture puuttuu: $name"
        }.reader(Charsets.UTF_8).readText()

    @Test
    fun `sivu ilman tekoja on vastustajan vuoro`() {
        val board = checkNotNull(BoardParser.parse(fixture("move_opponents_turn.html")))
        assertTrue(board.opponentsTurn)
        assertEquals("vastapelaaja", board.players.first().player.name)
        // Skip Game on sivulla, joten sen puuttuminen ruudulta on asetus eikä jäsennys.
        assertNotNull(board.skipHref)
    }

    @Test
    fun `yksikään muu lautafixture ei ole vastustajan vuoro`() {
        val dir = File(checkNotNull(javaClass.getResource("/fixtures")).toURI())
        val flagged = dir.listFiles { f -> f.name.startsWith("move_") && f.name.endsWith(".html") }!!
            .sortedBy { it.name }
            .filter { it.name != "move_opponents_turn.html" }
            .filter { BoardParser.parse(it.readText(Charsets.UTF_8))?.opponentsTurn == true }
            .map { it.name }
        assertEquals(emptyList<String>(), flagged)
    }

    @Test
    fun `oma vuoro ei ole vastustajan vuoro`() {
        val board = checkNotNull(BoardParser.parse(fixture("move_board.html")))
        assertFalse(board.opponentsTurn)
    }
}
