package fi.tommi.dg.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import fi.tommi.dg.app.R
import fi.tommi.dg.domain.Message
import java.time.ZoneId

/**
 * Arkiston keskustelut pelaajittain laudan ja otteluluettelon tarpeeseen (30.12.2026).
 *
 * **Miksi tieto on ottelun vieressä.** Päätös kirjoittaako vastustajalle tehdään ottelua
 * avatessa, ja sen peruste on muistikuva siitä onko hän keskustelija (`SUBSTANSSI.md` kohdat
 * 46 ja 47). Inboxissa sama tieto on eri paikassa kuin päätös.
 *
 * Ryhmittely on Inboxin oma ([conversationKey]), joten luku on aina sama kuin sarakkeessa
 * `Count`, ja väri tulee samasta portaikosta ([inboxRankTiers]). Tyhjä avain (ilmoitus ilman
 * lähettäjää) ja oma nimi jäävät pois: kumpikaan ei ole vastustaja.
 */
class SavedMessages(
    private val conversations: Map<String, List<Message>>,
    self: String?,
    /** Avaa keskustelun ikkunaan ruudun päälle, ks. [SavedMessagesDialog]. */
    val open: (String) -> Unit,
) {
    private val tier = inboxRankTiers(conversations.values.map { it.size })
    private val hidden = self?.lowercase()

    /** Montako viestiä, tai null kun arkistossa ei ole mitään tämän nimen kanssa. */
    fun countWith(name: String?): Int? =
        name?.takeIf { it.isNotBlank() && it.lowercase() != hidden }?.let { conversations[it]?.size }

    fun tierOf(count: Int): Int = tier(count)

    fun with(name: String): List<Message> = conversations[name].orEmpty()
}

/** Null kun arkistoa ei ole luettu, esimerkiksi asetusten esikatselulaudalla. */
val LocalSavedMessages = compositionLocalOf<SavedMessages?> { null }

/** Kuplan hännän korkeus. Häntä piirretään rajojen ulkopuolelle, joten rivi ei kasva. */
private val TAIL = 4.dp

/**
 * Viestien määrä puhekuplassa pelaajan nimen tai pisteiden perässä.
 *
 * Kupla eikä pelkkä luku, koska pistetilanteen vieressä luku luettaisiin pisteiksi. Sana ei
 * mahdu sivupaneeliin silloin kun vastustajan kuutio on kortissa (`docs/UI.md` › *Viestikupla
 * pelaajakortissa ja luettelossa*). Ilman viestejä ei piirretä mitään.
 */
@Composable
internal fun SavedMessagesBubble(name: String?, dark: Boolean, plain: Color, modifier: Modifier = Modifier) {
    val saved = LocalSavedMessages.current ?: return
    val count = saved.countWith(name) ?: return
    val color = if (LocalRarityOn.current) Rarity.color(saved.tierOf(count), dark) else plain
    val label = stringResource(R.string.saved_messages_count, name.orEmpty(), count)
    Text(
        text = count.toString(),
        style = MaterialTheme.typography.labelSmall,
        color = color,
        maxLines = 1,
        modifier = modifier
            .clickable { saved.open(name.orEmpty()) }
            .semantics { contentDescription = label }
            .drawBehind {
                val stroke = Stroke(width = 1.dp.toPx())
                drawRoundRect(color = color, cornerRadius = CornerRadius(6.dp.toPx()), style = stroke)
                val left = 7.dp.toPx()
                val tail = TAIL.toPx()
                drawPath(
                    Path().apply {
                        moveTo(left, size.height)
                        lineTo(left, size.height + tail)
                        lineTo(left + tail, size.height)
                        close()
                    },
                    color,
                )
            }
            .padding(horizontal = 7.dp),
    )
}

/**
 * Tallessa olevat viestit yhden pelaajan kanssa, uusin ensin kuten Inboxissa.
 *
 * **Lukemista varten.** Vastaaminen on Inboxissa ja laudan chatissa, joilla on omat
 * lomakkeensa ja lähetyssääntönsä. Kolmas paikka samalle lähetykselle olisi kolmas totuus.
 * Ikkuna eikä siirtyminen, koska laudalta poistuminen hävittäisi kootun siirron.
 */
@Composable
internal fun SavedMessagesDialog(name: String, messages: List<Message>, onDismiss: () -> Unit) {
    val zone = ZoneId.systemDefault()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.player_menu_messages, name)) },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                itemsIndexed(messages, key = { _, message -> message.id }) { index, message ->
                    val day = inboxDay(message.receivedAtEpochMillis, zone)
                    val newDay = index == 0 || inboxDay(messages[index - 1].receivedAtEpochMillis, zone) != day
                    if (newDay) {
                        Text(
                            text = inboxDayLabel(day),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 4.dp, bottom = 4.dp),
                        )
                    }
                    // Oma viesti oikealla kuten Inboxin keskustelussa.
                    val own = message.isOwn()
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = if (own) Alignment.CenterEnd else Alignment.CenterStart,
                    ) {
                        Card(
                            modifier = Modifier.fillMaxWidth(BUBBLE_MAX_FRACTION)
                                .wrapContentWidth(if (own) Alignment.End else Alignment.Start),
                        ) {
                            SelectionContainer {
                                Text(
                                    text = message.body.trimEnd(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.board_chat_close)) }
        },
    )
}
