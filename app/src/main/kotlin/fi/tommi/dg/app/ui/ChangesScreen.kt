package fi.tommi.dg.app.ui

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import fi.tommi.dg.app.R

/**
 * Muutosloki sovelluksen sisällä hakuineen (Tommin tilaus 29.11.2026: versiotiedon
 * yhteyteen linkki muutoslokiin kuten Anti-Backgammonissa, ja *"search funktio lokiin"*).
 *
 * Lähde on `assets/changes.md`, yksi tiedosto jota sekä ruutu että julkisen repon lukija
 * lukevat. Rivit on koottu testaajaryhmän versiopostauksista, jotka Tommi hyväksyi
 * julkaisuteksteinä (`docs/TESTIKUTSUT.md`). Uusi versio lisää lohkon tiedoston alkuun
 * samassa commitissa kuin versionosto (`docs/JULKAISU.md`).
 */
data class ChangeVersion(val heading: String, val items: List<String>)

/** Muutosloki jäsennettynä: johdanto ja versiot uusin ensin. */
data class Changelog(val intro: String, val versions: List<ChangeVersion>)

/**
 * Jäsentää lokin muodon `# otsikko`, johdantokappale, `## versio` ja `- rivi`. Monirivinen
 * rivi jatkuu kunnes tulee tyhjä rivi tai uusi `- `.
 */
fun parseChangelog(text: String): Changelog {
    val intro = StringBuilder()
    val versions = mutableListOf<ChangeVersion>()
    var heading: String? = null
    val items = mutableListOf<String>()
    fun flush() {
        heading?.let { versions += ChangeVersion(it, items.toList()) }
        items.clear()
    }
    for (raw in text.lines()) {
        val line = raw.trimEnd()
        when {
            line.startsWith("## ") -> {
                flush()
                heading = line.removePrefix("## ").trim()
            }
            line.startsWith("# ") -> Unit
            line.startsWith("- ") && heading != null -> items += line.removePrefix("- ").trim()
            line.isBlank() -> Unit
            heading == null -> intro.append(if (intro.isEmpty()) "" else " ").append(line.trim())
            items.isNotEmpty() -> items[items.lastIndex] = items.last() + " " + line.trim()
        }
    }
    flush()
    return Changelog(intro.toString(), versions)
}

/**
 * Osuu kun **jokainen** hakusana löytyy rivistä tai sen version otsikosta, kirjainkoosta
 * välittämättä, sama sääntö kuin Infon haussa ([searchInfo]). Versio jää pois kokonaan
 * jos yksikään sen rivi ei osu, joten tulos kertoo myös missä versiossa asia tuli.
 */
fun searchChangelog(query: String, versions: List<ChangeVersion>): List<ChangeVersion> {
    val words = queryWords(query)
    if (words.isEmpty()) return versions
    return versions.mapNotNull { version ->
        val hits = version.items.filter { item ->
            val plain = changeItemPlain(item)
            words.all { plain.contains(it, ignoreCase = true) || version.heading.contains(it, ignoreCase = true) }
        }
        if (hits.isEmpty()) null else version.copy(items = hits)
    }
}

/**
 * Ruudun nimet lihavoidaan lokissa `**nimi**`-merkinnällä (Tommin valinta 4.12.2026: Changes
 * App Helpin tyyliin, otsikot ja nimet). Sama merkintä lihavoi nimen myös GitHubissa, joten
 * julkisen repon lukija näkee saman. Haku ja testit lukevat rivin ilman merkintöjä.
 */
fun changeItemPlain(item: String): String = item.replace("**", "")

/** Rivin `**nimi**`-kohdat [bold]-tyylillä ja merkinnät poistettuina. */
internal fun changeItemStyled(item: String, bold: SpanStyle): AnnotatedString = buildAnnotatedString {
    item.split("**").forEachIndexed { i, part ->
        if (i % 2 == 1) withStyle(bold) { append(part) } else append(part)
    }
}

internal fun readChangelog(context: Context): Changelog =
    runCatching {
        context.assets.open(CHANGES_ASSET).bufferedReader(Charsets.UTF_8).use { it.readText() }
    }.map(::parseChangelog).getOrDefault(Changelog("", emptyList()))

private const val CHANGES_ASSET = "changes.md"

/**
 * Ruutu: hakukenttä ja versiot uusin ensin. Lukulista kuten [DropsScreen]: rivistä ei
 * avaudu mitään, ja teksti on maalattavissa.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChangesScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val log = remember(context) { readChangelog(context) }
    var query by rememberSaveable { mutableStateOf("") }
    val shown = remember(query, log) { searchChangelog(query, log.versions) }
    val words = remember(query) { queryWords(query) }
    val highlight = SpanStyle(background = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = dgTopAppBarColors(),
                title = { Text(stringResource(R.string.changes_title)) },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text(stringResource(R.string.board_back))
                    }
                },
            )
        },
    ) { padding ->
        DgLazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(bottom = 16.dp),
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    singleLine = true,
                    label = { Text(stringResource(R.string.changes_search_label)) },
                    trailingIcon = if (query.isNotEmpty()) {
                        {
                            TextButton(onClick = { query = "" }) {
                                Text(stringResource(R.string.info_search_clear))
                            }
                        }
                    } else {
                        null
                    },
                )
            }
            if (query.isBlank() && log.intro.isNotEmpty()) {
                item {
                    SelectionContainer {
                        Text(
                            text = log.intro,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        )
                    }
                }
            }
            if (shown.isEmpty()) {
                item {
                    SelectionContainer {
                        Text(
                            text = stringResource(R.string.changes_search_empty, query.trim()),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
                return@DgLazyColumn
            }
            items(shown, key = { it.heading }, contentType = { DgStripedRow }) { version ->
                ChangeVersionView(version = version, words = words, highlight = highlight)
            }
        }
    }
}

@Composable
private fun ChangeVersionView(version: ChangeVersion, words: List<String>, highlight: SpanStyle) {
    SelectionContainer {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
            // Otsikko korostusvärillä kuten App Helpin jakso-otsikot ja nimet samalla tyylillä
            // kuin vastauksissa ([helpBoldStyle]), Tommin valinta 4.12.2026.
            Text(
                text = highlighted(AnnotatedString(version.heading), words, highlight),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            val bold = helpBoldStyle()
            version.items.forEach { item ->
                Text(
                    text = highlighted(AnnotatedString("•  ") + changeItemStyled(item, bold), words, highlight),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(vertical = 2.dp),
                )
            }
        }
    }
}
