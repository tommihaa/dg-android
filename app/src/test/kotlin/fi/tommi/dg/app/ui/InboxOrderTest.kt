package fi.tommi.dg.app.ui

import fi.tommi.dg.domain.Message
import fi.tommi.dg.domain.MessageSource
import org.junit.Assert.assertEquals
import org.junit.Test

/** Inboxin pelaajalistan lajittelu sarakeotsikoista (4.12.2026). */
class InboxOrderTest {

    private fun viesti(nimi: String, hetki: Long) = Message(
        matchId = null,
        opponent = nimi,
        sender = nimi,
        timestampText = "",
        body = "x$hetki",
        rawHeader = "",
        source = MessageSource.QUICK_MESSAGE,
        receivedAtEpochMillis = hetki,
        replyForm = null,
    )

    // Bea uusin (yksi viesti), aino kolme viestiä, Cecil kaksi.
    private val keskustelut = linkedMapOf(
        "Bea" to listOf(viesti("Bea", 50)),
        "aino" to listOf(viesti("aino", 40), viesti("aino", 10), viesti("aino", 5)),
        "Cecil" to listOf(viesti("Cecil", 30), viesti("Cecil", 20)),
    )

    private fun jarjestys(order: InboxOrder) = sortConversations(keskustelut, order).map { it.key }

    @Test
    fun oletusOnUusinEnsin() {
        assertEquals(listOf("Bea", "aino", "Cecil"), jarjestys(InboxOrder()))
    }

    @Test
    fun nimiAakkosjarjestyksessaKirjainkoostaValittamatta() {
        assertEquals(listOf("aino", "Bea", "Cecil"), jarjestys(InboxOrder(InboxSortKey.NAME)))
        assertEquals(listOf("Cecil", "Bea", "aino"), jarjestys(InboxOrder(InboxSortKey.NAME, descending = true)))
    }

    @Test
    fun maaraSuurinEnsin() {
        assertEquals(listOf("aino", "Cecil", "Bea"), jarjestys(InboxOrder(InboxSortKey.COUNT)))
    }

    @Test
    fun napautusKaantaaTaiVaihtaa() {
        val nimi = InboxOrder().tapped(InboxSortKey.NAME)
        assertEquals(InboxOrder(InboxSortKey.NAME, descending = false), nimi)
        assertEquals(InboxOrder(InboxSortKey.NAME, descending = true), nimi.tapped(InboxSortKey.NAME))
        assertEquals(InboxOrder(InboxSortKey.COUNT, descending = true), nimi.tapped(InboxSortKey.COUNT))
    }

    @Test
    fun nimetonViimeisenaNimijarjestyksessa() {
        val kanssa = keskustelut + ("" to listOf(viesti("", 99)))
        assertEquals("", sortConversations(kanssa, InboxOrder(InboxSortKey.NAME)).last().key)
        assertEquals("", sortConversations(kanssa, InboxOrder(InboxSortKey.NAME, descending = true)).last().key)
    }
}
