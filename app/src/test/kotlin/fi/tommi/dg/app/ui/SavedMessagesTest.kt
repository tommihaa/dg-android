package fi.tommi.dg.app.ui

import fi.tommi.dg.domain.Message
import fi.tommi.dg.domain.MessageSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Viestikupla ja Inboxin esikatselu (30.12.2026). */
class SavedMessagesTest {

    private fun viesti(vastustaja: String?, lahettaja: String, hetki: Long) = Message(
        matchId = null,
        opponent = vastustaja,
        sender = lahettaja,
        timestampText = "",
        body = "x$hetki",
        rawHeader = "",
        source = MessageSource.QUICK_MESSAGE,
        receivedAtEpochMillis = hetki,
        replyForm = null,
    )

    private val viestit = listOf(
        viesti("Bea", "Bea", 1),
        viesti("Bea", "mina", 2),
        // Ilmoitus ilman lähettäjää ja vanha rivi jolla kumppania ei ole.
        viesti(null, "", 3),
        viesti(null, "Cecil", 4),
        viesti(null, "Mina", 5),
    )
    private val tallessa = SavedMessages(viestit.groupBy { it.conversationKey() }, self = "mina", open = {})

    @Test
    fun `luku on sama kuin Inboxin ryhmittelyssa`() {
        assertEquals(2, tallessa.countWith("Bea"))
        assertEquals(1, tallessa.countWith("Cecil"))
    }

    @Test
    fun `tuntematon, tyhja ja oma nimi jaavat ilman kuplaa`() {
        assertNull(tallessa.countWith("Dora"))
        assertNull(tallessa.countWith(""))
        assertNull(tallessa.countWith(null))
        // Oma nimi kirjainkoosta riippumatta: sivu voi kirjoittaa sen toisin kuin kirjautuminen.
        assertNull(tallessa.countWith("Mina"))
        assertNull(tallessa.countWith("mina"))
    }

    @Test
    fun `esikatselu ohittaa lainauksen`() {
        assertEquals("ty gm", previewBody("> > October 26 Championship, Round 3\n>\n> gg\n\nty gm\n"))
        assertEquals("hi there", previewBody("hi there"))
        // Pelkkä lainaus näytetään, koska tyhjä rivi näyttäisi tyhjältä viestiltä.
        assertEquals("> gg", previewBody("> gg\n"))
    }
}
