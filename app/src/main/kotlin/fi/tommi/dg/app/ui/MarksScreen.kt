package fi.tommi.dg.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fi.tommi.dg.app.R
import fi.tommi.dg.app.session.BoardStyle
import fi.tommi.dg.domain.CheckerPosition
import fi.tommi.dg.domain.MarkedPosition
import fi.tommi.dg.domain.MatchId
import fi.tommi.dg.domain.SeenMatch
import fi.tommi.dg.domain.SiteBoardSettings
import fi.tommi.dg.domain.toBoard

/**
 * Merkityt asemat ottelun jälkeistä analyysia varten, ottelun mukaan ryhmiteltyinä.
 *
 * **Tämä on lukulista eikä työkalu** (Tommin toive 15.9.2026 illalla: *"ottelun jälkeen
 * näkisi mark-positiot, joita analyysin tullessa muistaisi uudelleen pohtia"*). Rivi kertoo
 * mistä kohdasta `.mat`-tiedostoa asema löytyy analyysiohjelmassa, eli pelin pistetilanteen
 * ja siirtonumeron, sekä sanan jonka pelaaja kirjoitti.
 *
 * **`View` avaa sivuston katselulaudan merkityssä asemassa** (Tommin pyyntö 9.11.2026,
 * *"Active Game-tyylisenä linkkinä joka vie juuri siihen asemaan"*; sana Tommin valinta).
 * Tähän asti tässä luki ettei sivustolla ole aseman osoitetta. Se oli totta kirjoitettaessa
 * 15.9.2026, mutta katselulaudan asemaosoite mitattiin 8.11.2026 ([MarkedPosition.viewerPath]).
 * Nappi on ääriviivapilleri kuten turnausrivin `Active Game` (`docs/UI.md` › *Rivin teot
 * ääriviivapillereinä*).
 *
 * **Ottelu nimetään ottelumuistista** (`MatchMemory`), samoin kuin turnauslistassa: merkki
 * kantaa vain ottelun numeron, ja vastustaja sekä turnaus luetaan siitä mitä sovellus
 * viimeksi näki. Lauta kirjoittaa muistiin joka avauksella, joten merkitty ottelu on aina
 * muistissa, ellei kantaa ole palautettu toiselta laitteelta.
 *
 * **Poisto on kuittaus**, ei virhe: rivi poistetaan kun asema on pohdittu. Vahvistusta ei
 * kysytä samasta syystä kuin muistutuksilla, rivin voi kirjoittaa uudestaan.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarksScreen(
    marks: List<MarkedPosition>,
    remembered: Map<MatchId, SeenMatch>,
    onRemove: (Long) -> Unit,
    onOpenPath: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    /** `Share .sgf` ottelun otsikossa ja sen tila (30.12.2026), ks. [MarksViewModel]. */
    share: MarkShare? = null,
    onShare: (MatchId) -> Unit = {},
    /** Laudan tyyli ottelulle, sama jolla ottelua pelattiin (`BoardShuffle.kt`). */
    styleOf: (MatchId) -> BoardStyle = { BoardStyle.SITE },
    siteSettings: SiteBoardSettings = SiteBoardSettings.UNKNOWN,
) {
    // Ryhmittely ottelun numerolla, uusin merkki ensin määrää ottelun paikan ja ottelun
    // sisällä siirtonumero järjestää (sama kuin `.mat`-tiedoston lukujärjestys).
    val groups = remember(marks) {
        marks.groupBy { it.game.matchId }
            .map { (matchId, rows) -> matchId to rows.sortedWith(compareBy({ it.game.selfScore + it.game.opponentScore }, { it.moveNumber })) }
    }
    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = dgTopAppBarColors(),
                title = { Text(stringResource(R.string.marks_title)) },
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
                SelectionContainer {
                    Text(
                        text = namesStyled(R.string.marks_explain),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }
            if (groups.isEmpty()) {
                item {
                    SelectionContainer {
                        Text(
                            text = stringResource(R.string.marks_empty),
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
                return@DgLazyColumn
            }
            groups.forEach { (matchId, rows) ->
                item(key = "match-${matchId.value}") {
                    MatchHeading(
                        matchId = matchId,
                        seen = remembered[matchId],
                        shareState = share?.takeIf { it.matchId == matchId }?.state,
                        onShare = { onShare(matchId) },
                    )
                }
                items(rows, key = { it.id }, contentType = { DgStripedRow }) { mark ->
                    MarkRow(mark, styleOf(matchId), siteSettings, onRemove, onOpenPath)
                }
            }
        }
    }
}

/**
 * Ottelun otsikko: vastustaja ja turnaus muistista, tai pelkkä numero kun muistia ei ole.
 * Numero on aina mukana, koska se on `.mat`-tiedoston nimi (`dg-<id>.mat`) ja siten
 * se sana jolla tiedosto löytyy työpöydältä.
 */
@Composable
private fun MatchHeading(
    matchId: MatchId,
    seen: SeenMatch?,
    shareState: ExportUiState?,
    onShare: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 12.dp, bottom = 2.dp)) {
    // Nappi on aina, koska ruutu ei tiedä onko ottelu päättynyt: merkki tuntee vain numeron.
    // Painallus selvittää sen profiililta, ja keskeneräisestä sanotaan alla.
    Row(verticalAlignment = Alignment.CenterVertically) {
    Column(modifier = Modifier.weight(1f)) {
        val opponent = seen?.opponent?.name
        Text(
            // Nimi on linkki profiiliin (2.11.2026, `PlayerLink.kt`).
            text = if (opponent != null) {
                textWithPlayerColor(
                    stringResource(R.string.marks_match_versus, opponent, matchId.value),
                    opponent,
                    seen.opponent.userId,
                )
            } else {
                AnnotatedString(stringResource(R.string.marks_match_number, matchId.value))
            },
            style = MaterialTheme.typography.titleSmall,
        )
        val detail = listOfNotNull(
            seen?.eventName,
            seen?.round?.let { stringResource(R.string.page_round, it) },
            seen?.matchLength?.let { stringResource(R.string.lounge_length_label, it) },
        ).joinToString(", ")
        if (detail.isNotEmpty()) {
            // Turnauksen nimi rarity-värissä (2.10.2026). Ottelumuisti ei tallenna
            // turnausnumeroa, joten väri tulee muistin kierroksesta `3/5` tai Champsista.
            val eventColor = tournamentRarityColor(null, seen?.eventName, roundsFromText(seen?.round))
            Text(
                text = textWithTournamentColor(detail, seen?.eventName, eventColor),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
        // Haku näkyy napissa eikä omana rivinään: rivi työnsi luettelon alas ja takaisin
        // parin sekunnin ajaksi (laiteajo 30.12.2026, `docs/UI.md` › *Ei nytkähdyksiä*).
        val fetching = shareState != null && fetching(shareState)
        RowPillButton(
            label = stringResource(if (fetching) R.string.messages_queue_fetching else R.string.page_export_share_sgf),
            onClick = onShare,
            modifier = Modifier.padding(start = 8.dp),
            enabled = !fetching,
        )
    }
        shareState?.takeIf { !fetching(it) }?.let { exportText(it) }?.let { text ->
            SelectionContainer {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
            }
        }
    }
}

private fun fetching(state: ExportUiState): Boolean = state is ExportUiState.Fetching

/** Laudan leveys rivillä: puhelimella tekstille ja napeille jää tila sen viereen. */
private val MARK_BOARD_WIDTH = 200.dp
private val MARK_BOARD_WIDTH_LARGE = 300.dp

/** Leveys jonka rivin teksti tarvitsee laudan vieressä: *Game at 7–4, move 669* yhdellä rivillä. */
private const val MARK_TEXT_DP = 150f

/**
 * Mahtuvatko teksti ja napit laudan viereen. Lauta, väli ja rivin pehmusteet ovat 244 dp, ja
 * teksti kasvaa järjestelmän tekstikoon mukana. Laiteajo 30.12.2026: 360 dp:n näytöllä (tavallinen
 * halpa puhelin) napit menivät allekkain ja teksti kahdelle riville, 320 dp:llä neljälle.
 */
internal fun markTextBeside(screenWidthDp: Int, fontScale: Float): Boolean =
    screenWidthDp >= 244f + MARK_TEXT_DP * fontScale.coerceAtLeast(1f)

/** Korkeus leveydestä: pelilaudan kehyksen suhde Pixel 8a:n pystylaudalla (710/996). */
private const val MARK_BOARD_RATIO = 0.71f

/**
 * Merkitty asema pienenä lautana (30.12.2026, `docs/UI.md` › *Merkityt asemat lautoina ja
 * Share .sgf*). Pelin oma lauta eikä yksinkertaistus, ja kuutio puuttuu koska merkki ei
 * tallenna sitä. Kuvan napautus tekee saman kuin `View`, joten ruudunlukija ohittaa kuvan.
 */
@Composable
private fun MarkBoard(
    mark: MarkedPosition,
    position: CheckerPosition,
    style: BoardStyle,
    siteSettings: SiteBoardSettings,
    width: Dp,
    onOpen: () -> Unit,
) {
    val board = remember(mark.position) { position.toBoard(mark.game.matchId) }
    Box(modifier = Modifier.width(width).clearAndSetSemantics { }) {
        val height = width * MARK_BOARD_RATIO
        val decoLight = decoLightBoard()
        PreviewBoard(
            board = board,
            look = BoardLook.of(style, siteSettings, pageScheme = null, decoLight = decoLight),
            cube = CubeLook.of(style),
            height = height,
            showCube = false,
        )
        Box(modifier = Modifier.matchParentSize().clickable(onClick = onOpen))
    }
}

/**
 * Yksi merkki, ja sen alla viiva samaan tapaan kuin Inbox-välilehden riveillä. Viiva on
 * Tommin tilaus 17.9.2026 (*"tarvitsee markit toisistaan erottavat viivat"*): rivit ovat
 * samannäköisiä ja kahden tekstirivin korkuisia, joten ilman viivaa raja ei näy.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MarkRow(
    mark: MarkedPosition,
    style: BoardStyle,
    siteSettings: SiteBoardSettings,
    onRemove: (Long) -> Unit,
    onOpenPath: (String) -> Unit,
) {
    val removeLabel = stringResource(R.string.marks_remove)
    val position = mark.position
    val screen = LocalConfiguration.current
    val beside = position != null && markTextBeside(screen.screenWidthDp, screen.fontScale)
    // Kapealla näytöllä lauta on tekstin yllä ja leveämpi, jotta asema erottuu epätarkallakin
    // näytöllä. Leveällä se on tekstin vieressä, jotta rivi pysyy matalana.
    if (position != null && !beside) {
        Box(modifier = Modifier.padding(horizontal = 16.dp).padding(top = 4.dp)) {
            val width = (screen.screenWidthDp.dp - 32.dp).coerceAtMost(MARK_BOARD_WIDTH_LARGE)
            MarkBoard(mark, position, style, siteSettings, width, onOpen = { onOpenPath(mark.viewerPath) })
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Lauta vasemmalla ja napit tekstin alla. Vanhalla merkillä ei ole asemaa, ja sen
        // rivi on entisellään: teksti ja napit rinnakkain.
        if (position != null && beside) {
            val width = if (screen.screenWidthDp >= 600) MARK_BOARD_WIDTH_LARGE else MARK_BOARD_WIDTH
            MarkBoard(mark, position, style, siteSettings, width, onOpen = { onOpenPath(mark.viewerPath) })
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            // Pisteet sivun järjestyksessä, vastustaja ensin, sama kuin `GameKey`ssä ja
            // `.mat`-tiedoston pelin otsikossa (`opponent : 1   tommih : 5`).
            Text(
                text = stringResource(
                    R.string.marks_position,
                    mark.game.opponentScore,
                    mark.game.selfScore,
                    mark.moveNumber,
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            val note = mark.note.takeIf { it.isNotBlank() }
            Text(
                text = listOfNotNull(note, ArchiveEdge.formatDate(mark.createdAtEpochMillis)).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (beside) {
                FlowRow(
                    modifier = Modifier.padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MarkButtons(mark, removeLabel, onRemove, onOpenPath)
                }
            }
        }
        if (!beside) {
            Row(
                modifier = Modifier.padding(start = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MarkButtons(mark, removeLabel, onRemove, onOpenPath)
            }
        }
    }
    HorizontalDivider()
}

@Composable
private fun MarkButtons(
    mark: MarkedPosition,
    removeLabel: String,
    onRemove: (Long) -> Unit,
    onOpenPath: (String) -> Unit,
) {
        RowPillButton(
            label = stringResource(R.string.marks_view),
            onClick = { onOpenPath(mark.viewerPath) },
        )
        // `Remove` pillerinä raksin tilalla (Tommin pyyntö ja sana 9.11.2026). Sana on Remove
        // eikä Delete, koska Delete on sovelluksessa Inboxin roskakoripoisto jossa on Undo,
        // ja merkin poisto on suora. Ruudunlukija kuulee yhä `Remove mark`, koska rivejä on
        // monta ja pelkkä sana ei kerro mitä poistetaan.
        RowPillButton(
            label = stringResource(R.string.marks_remove_button),
            onClick = { onRemove(mark.id) },
            modifier = Modifier.semantics { contentDescription = removeLabel },
        )
}
