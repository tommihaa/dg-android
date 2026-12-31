package fi.tommi.dg.app.ui

import android.content.res.Configuration
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fi.tommi.dg.app.R

/**
 * Milloin näkyvä sivu on luettu DailyGammonista (Tommin tilaus 29.12.2026: *"usein päivittyville
 * näytöille kuten Forum/Discussion as of rivin"*), Forumissa, Your turnissa ja Loungessa.
 * Pystyssä se on listan ensimmäinen rivi ([RefreshedLine]) ja vierii listan mukana.
 * **Vaakatasossa se on yläpalkissa otsikon vieressä** ([TitleWithRefreshed]), koska rivi vei
 * puhelimen matalalta ruudulta noin puolikkaan ketjurivin ja palkissa on leveä tyhjä kohta
 * (Tommin huomio ja valinta samana päivänä). Kumpikin lukee asennon samasta paikasta, joten
 * aika on ruudulla aina täsmälleen kerran.
 *
 * Hetki on onnistuneen haun eikä yrityksen: jos päivitys kaatuu ja vanha lista jää ruudulle,
 * myös vanha hetki jää. Sana on sama kuin napissa `Refresh`; `Updated` voisi Forumissa tarkoittaa
 * viimeisintä viestiä. Ajan muoto on sama kuin Tournamentsin rivillä ([SeenAt]): tänään pelkkä
 * kellonaika, vanhempi päivän kanssa.
 */
@Composable
internal fun RefreshedLine(readAtEpochMillis: Long, modifier: Modifier = Modifier) {
    SelectionContainer {
        Text(
            text = stringResource(R.string.refreshed_at, SeenAt.format(readAtEpochMillis, rememberToday())),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp),
        )
    }
}

/** Onko aika yläpalkissa eikä listassa: laite vaakatasossa. */
@Composable
internal fun refreshedInTopBar(): Boolean =
    LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

/**
 * Yläpalkin otsikko ja vaakatasossa sen vieressä hakuaika. [readAtEpochMillis] on null kun
 * ruudulla ei ole sitä listaa jota aika koskee. Otsikko saa tilan ensin. Ahtaassa palkissa
 * (Your turnin valitsin ja pitkä oma nimi) aika jakautuu kahdelle riville, jotta kellonaika
 * ei katkea.
 */
@Composable
internal fun TitleWithRefreshed(title: String, readAtEpochMillis: Long?) {
    if (readAtEpochMillis == null || !refreshedInTopBar()) {
        FittingText(title, minSize = 14.sp, modifier = Modifier.padding(end = 8.dp))
        return
    }
    Row {
        Text(title, modifier = Modifier.alignByBaseline())
        Text(
            text = stringResource(R.string.refreshed_at, SeenAt.format(readAtEpochMillis, rememberToday())),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.alignByBaseline().weight(1f, fill = false).padding(start = 16.dp),
        )
    }
}
