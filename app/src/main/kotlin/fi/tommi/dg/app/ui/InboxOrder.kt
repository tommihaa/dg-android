package fi.tommi.dg.app.ui

import fi.tommi.dg.domain.Message

/**
 * Inboxin pelaajalistan sarakkeet joiden mukaan lista järjestyy (Tommin tilaus 4.12.2026:
 * napautus sarakeotsikkoon With whom, Count tai When last).
 *
 * [descendingFirst] on ensimmäisen napautuksen suunta: nimet A:sta alkaen, määrä ja aika
 * suurin ja uusin ensin, koska niitä listasta useimmin etsitään.
 */
enum class InboxSortKey(val descendingFirst: Boolean) {
    NAME(descendingFirst = false),
    COUNT(descendingFirst = true),
    LAST(descendingFirst = true),
}

/** Valittu sarake ja suunta. Oletus on uusin keskustelu ensin, kuten ennen 2.5:tä. */
data class InboxOrder(
    val key: InboxSortKey = InboxSortKey.LAST,
    val descending: Boolean = key.descendingFirst,
)

/** Napautus samaan otsikkoon kääntää suunnan, toiseen otsikkoon alkaa sen omasta suunnasta. */
fun InboxOrder.tapped(key: InboxSortKey): InboxOrder =
    if (key == this.key) copy(descending = !descending) else InboxOrder(key)

/**
 * Keskustelut [order]in mukaan. Tasapelissä uusin keskustelu ensin, jotta saman nimen tai
 * määrän rivit pysyvät samassa järjestyksessä kuin oletuslistassa. Nimetön keskustelu
 * (lähettäjätön viesti) on nimijärjestyksessä aina viimeisenä, koska sen rivin teksti on
 * viestin laji eikä nimi.
 */
fun sortConversations(
    conversations: Map<String, List<Message>>,
    order: InboxOrder,
): List<Map.Entry<String, List<Message>>> {
    val newest = compareByDescending<Map.Entry<String, List<Message>>> { e ->
        e.value.maxOf(Message::receivedAtEpochMillis)
    }
    val primary: Comparator<Map.Entry<String, List<Message>>> = when (order.key) {
        InboxSortKey.NAME -> {
            val byName = compareBy<Map.Entry<String, List<Message>>, String>(String.CASE_INSENSITIVE_ORDER) { it.key }
            compareBy<Map.Entry<String, List<Message>>> { it.key.isBlank() }
                .then(if (order.descending) byName.reversed() else byName)
        }
        InboxSortKey.COUNT -> {
            val byCount = compareBy<Map.Entry<String, List<Message>>> { it.value.size }
            if (order.descending) byCount.reversed() else byCount
        }
        InboxSortKey.LAST -> return conversations.entries.sortedWith(if (order.descending) newest else newest.reversed())
    }
    return conversations.entries.sortedWith(primary.then(newest))
}
