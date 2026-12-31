package fi.tommi.dg.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import fi.tommi.dg.domain.PlayerRef
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fi.tommi.dg.app.R
import fi.tommi.dg.domain.Match
import fi.tommi.dg.domain.MatchClock
import fi.tommi.dg.domain.MatchId
import fi.tommi.dg.domain.SeenMatch
import fi.tommi.dg.domain.MatchOrder
import fi.tommi.dg.domain.MatchSortKey
import fi.tommi.dg.domain.ordered
import fi.tommi.dg.domain.PendingAction
import fi.tommi.dg.domain.TopPage

/**
 * Otteluluettelon kaksi listaa (Tommin tilaus 4.9.2026).
 *
 * **Ne eivät ole sama sivu kahdella suodattimella vaan kaksi sivua**, ja siksi ne ovat
 * segmenttejä eivätkä yksi lista. [YourTurn] on Top Page, joka näyttää vain ne otteluissa
 * joissa on vuoro. [Tournaments] on `/bg/userevent/<id>`, pelaajan omat käynnissä olevat
 * turnaukset, ja se asui 3.9.–4.9.2026 Loungessa. Siirron peruste on kysymys johon ne
 * vastaavat: omat turnaukset kertovat missä jo olen, ja lounge on se paikka johon mennään
 * mukaan.
 */
enum class MatchesSegment { YourTurn, Tournaments }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopScreen(
    state: TopUiState,
    onSignIn: (String, String) -> Unit,
    onRefresh: () -> Unit,
    /**
     * Ratas yläpalkissa: asetukset omana ruutunaan (Tommin päätös 4.9.2026, `docs/UI.md`).
     *
     * `Sign out` oli tässä palkissa `Refresh`in vieressä, ja niiden tarve on eri luokkaa:
     * Refreshiä painetaan päivittäin, uloskirjautumista tuskin koskaan. Teko siirtyi
     * Info-välilehden listariviksi, ja ratas otti sen paikan. Nappien määrä ei siis kasva,
     * eikä otsikolta vie leveyttä mikään uusi.
     */
    onOpenSettings: () -> Unit,
    onOpenMatch: (Match) -> Unit,
    // Vain WaitingNoticen tarve: välilehtipalkki hoitaa siirtymiset 26.8.2026 alkaen,
    // mutta ilmoituksen napin on yhä vietävä arkistoon.
    onOpenMessages: () -> Unit,
    /**
     * Porautuminen sivun omalla polulla. Tässä ruudussa se on oma profiili, ja se on
     * ainoa reitti niihin otteluihin joita Top Page ei näytä: sivu listaa vain ne joissa
     * on vuoro, ja odottavat sekä päättyneet ovat profiililla.
     */
    onOpenPage: (String) -> Unit,
    /**
     * Merkittyjen asemien määrä ja linkki listaan (Tommin toive 15.9.2026 illalla). Määrä
     * on kannasta kuten reunapäivä, ja linkki on otsakerivillä nimen alla, koska Tommi
     * valitsi lukupaikaksi otteluluettelon eikä `.mat`-tiedoston (`MarkedPosition`).
     */
    markCount: Int = 0,
    onOpenMarks: () -> Unit = {},
    /** Versiorivi avaa muutoslokin (29.11.2026, [ChangesScreen]). */
    onOpenChanges: (() -> Unit)? = null,
    /** Asennettu versio on uudempi kuin versioriviltä viimeksi avattu, ks. [AppVersionLine]. */
    versionNew: Boolean = false,
    /** Auki oleva segmentti ja sen vaihto, ks. [MatchesSegment]. */
    segment: MatchesSegment = MatchesSegment.YourTurn,
    onSelectSegment: (MatchesSegment) -> Unit = {},
    /** Omien turnausten tila. Oletus on tyhjä, koska ruutu ei tiedä siitä ennen kuin se annetaan. */
    tournaments: OwnTournamentsUiState = OwnTournamentsUiState.NoPath,
    /** Viimeksi luettu turnausmäärä laitteelta, ks. [fi.tommi.dg.app.session.TournamentCountStore]. */
    lastTournamentCount: OwnTournamentCount? = null,
    /**
     * Ottelumuisti kannasta, ks. [fi.tommi.dg.data.MatchMemory]. Turnauslista lukee siitä
     * vastustajan ja kierroksen otteluille joita luettelo ei näytä. Oletus tyhjä, koska
     * esikatselu ja testi eivät ole lukeneet kantaa.
     */
    remembered: Map<MatchId, SeenMatch> = emptyMap(),
    /** Refreshin profiilihaun tila, ks. [OpponentsRefreshState]. */
    opponentsRefresh: OpponentsRefreshState = OpponentsRefreshState.Idle,
    tournamentWaits: Map<String, Int> = emptyMap(),
    ratingsRevision: Int = 0,
    tournamentExtrasRunning: Boolean = false,
    /** Turnauslistan järjestys ja suodatin (29.11.2026), ks. [TournamentListView]. */
    tournamentView: TournamentListView = TournamentListView(),
    onTournamentSort: (TournamentSortKey) -> Unit = {},
    onToggleActiveOnly: () -> Unit = {},
    modifier: Modifier = Modifier,
    /**
     * Luettelon järjestys. Oletus on sivuston oma, ja se on oletus myös tässä
     * allekirjoituksessa: ruutu ei tiedä järjestyksestä mitään ennen kuin sellainen
     * annetaan.
     */
    order: MatchOrder = MatchOrder.SITE,
    onSort: (MatchSortKey) -> Unit = {},
    /**
     * Arkiston reunapäivä kolmena tilana, ks. [ArchiveEdgeState].
     *
     * Tulee näkymämallin ohi suoraan arkistosta, koska se ei ole otteluluettelon tilaa
     * eikä kulje verkon kautta: [TopViewModel] pysyy sinä luokkana joka vain hakee sivun.
     *
     * Oletus on [ArchiveEdgeState.Unknown] eikä tyhjä, koska esikatselu ja testi eivät ole
     * lukeneet kantaa. Sama peruste kuin kerääjän alkuarvolla.
     */
    archiveEdge: ArchiveEdgeState = ArchiveEdgeState.Unknown,
    /**
     * Keskeytyneet lähetykset kannasta, vanhin ensin.
     *
     * Tulee näkymämallin ohi suoraan jonosta samasta syystä kuin [archiveEdge]:
     * tämä on paikallista tietoa eikä otteluluettelon tilaa, ja [TopViewModel] pysyy sinä
     * luokkana joka vain hakee sivun.
     */
    pending: List<PendingAction> = emptyList(),
    onOpenPending: (PendingAction) -> Unit = {},
) {
    val layout = topLayout()
    // Valitsin on joko yläpalkissa (matala vaakanäyttö) tai palkin alla omana rivinään.
    val segmentSwitch: @Composable (Modifier) -> Unit = { switchModifier ->
        // Vuorojen määrä segmentin nimessä (Tommin tilaus 27.9.2026), vain tuoreesta
        // sivusta: vanhentunut luku olisi väite jota ruutu ei enää tiedä.
        val yourTurn = (state as? TopUiState.Loaded)
            ?.takeUnless { it.matchesStale }?.page?.yourTurnCount ?: 0
        // Turnausten määrä samaan tapaan (Tommin tilaus 12.11.2026). Luku tulee
        // ladatusta listasta, ja ennen segmentin avausta viimeksi luetusta, kun se on
        // tämän tilin polulta (Tommi: "riittää viimeisin tieto"). Listaa ei haeta
        // tätä varten.
        val ownPath = (state as? TopUiState.Loaded)?.page?.activeTournamentsPath
        val tournamentCount = (tournaments as? OwnTournamentsUiState.Loaded)?.page?.rows?.size
            ?: lastTournamentCount?.takeIf { ownPath != null && it.path == ownPath }?.count
            ?: 0
        SegmentRow(
            selected = segment,
            yourTurnCount = yourTurn,
            tournamentCount = tournamentCount,
            onSelect = onSelectSegment,
            modifier = switchModifier,
        )
    }
    Scaffold(
        modifier = modifier,
        // Läpinäkyvä, jotta ruudun tausta ja sen kuvio näkyvät läpi: ne
        // maalataan kerran `MainActivity`ssä (`Modifier.dgScreenBackground`).
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = dgTopAppBarColors(),
                title = {
                    // Aika koskee otteluluetteloa, joten Tournamentsissa ja tyhjennetyllä
                    // luettelolla sitä ei ole.
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Paino pitää valitsimen samassa kohdassa kun aika katoaa
                        // Tournamentsissa.
                        Box(modifier = Modifier.weight(1f)) {
                            TitleWithRefreshed(
                                title = stringResource(R.string.top_title),
                                readAtEpochMillis = (state as? TopUiState.Loaded)
                                    ?.takeIf { segment == MatchesSegment.YourTurn && !it.matchesStale }
                                    ?.readAtEpochMillis,
                            )
                        }
                        if (layout.switchInBar && state !is TopUiState.SignedOut) {
                            // Leveys on annettava, koska valitsin mitoittaa itsensä muuten
                            // pisimmän sanan eikä nimen mukaan. Se kasvaa tekstin mukana.
                            val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
                            segmentSwitch(
                                Modifier.padding(start = 4.dp, end = 12.dp).width(SWITCH_WIDTH * fontScale)
                            )
                        }
                    }
                },
                actions = {
                    if (state !is TopUiState.SignedOut) {
                        ProfileAction((state as? TopUiState.Loaded)?.page?.user, onOpenPage)
                        // Refresh koskee sitä listaa joka on auki, sama sääntö kuin
                        // loungella: kaksi eri sivua, eikä toista haeta toisen mukana.
                        TextButton(onClick = onRefresh) {
                            Text(stringResource(R.string.top_refresh))
                        }
                        // Teksti eikä ikoni (Tommin päätös 4.9.2026 nähtyään molemmat
                        // laitteella). Ratas oli tässä hetken, ja se on nyt sana samalla
                        // tavalla kuin `Refresh` vieressään: palkissa ei ole yhtään kuvaa,
                        // joten mikään ei jää arvattavaksi.
                        TextButton(onClick = onOpenSettings) {
                            Text(stringResource(R.string.top_settings))
                        }
                    }
                },
            )
        },
    ) { insets ->
        // Keskeytyneet lähetykset ovat tilan **yläpuolella** eivätkä listan sisällä, ja se on
        // ehto eikä asettelu. Sama muoto kuin lautaruudulla ja samasta syystä: teko jäi
        // lähettämättä myös silloin kun luetteloa ei saatu haettua, ja juuri silloin sen
        // näkeminen on tärkeintä. Listan sisällä rivi olisi olemassa vain onnistuneen haun
        // jälkeen, eli poissa täsmälleen siinä tilassa jota varten se lisättiin.
        //
        // Mitattu 10.8.2026: yhteydettömänä käynnistetty sovellus jää tähän ruutuun eikä
        // lautaruutuun pääse lainkaan, koska ainoa reitti sinne kulki ottelurivin kautta.
        Column(modifier = Modifier.fillMaxSize().padding(insets)) {
            // Uloskirjautuneena ei näytetä, koska rivi veisi ruutuun joka vaatii istunnon.
            // Jono ei katoa uloskirjautumisessa, joten rivi palaa kun kirjautuu takaisin.
            if (state !is TopUiState.SignedOut) {
                pending.forEach { action ->
                    PendingActionNotice(action = action, onOpen = { onOpenPending(action) })
                }
            }

            // Segmenttirivi vain kirjautuneena: uloskirjautuneena ruudulla on
            // kirjautumislomake, eikä kummallakaan listalla ole silloin mitään sanottavaa.
            if (state !is TopUiState.SignedOut && !layout.switchInBar) {
                segmentSwitch(
                    Modifier
                        .fillMaxWidth()
                        .dgReadingSurface()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            if (segment == MatchesSegment.Tournaments && state !is TopUiState.SignedOut) {
                // Vastustaja ja kierros luetaan tämän ruudun omasta luettelosta, koska
                // turnaussivu ei nimeä niitä. Null kun luetteloa ei ole, eikä sitä haeta
                // tätä varten; luettelolta puuttuva ottelu haetaan ottelumuistista.
                val listed = remember(state) {
                    (state as? TopUiState.Loaded)?.page?.matches?.associateBy { it.id }
                }
                CompositionLocalProvider(LocalListPull provides onRefresh) {
                    OwnTournamentsSection(
                        state = tournaments,
                        onRefresh = onRefresh,
                        onOpenPage = onOpenPage,
                        listed = listed,
                        remembered = remembered,
                        opponentsRefresh = opponentsRefresh,
                        waits = tournamentWaits,
                        ratingsRevision = ratingsRevision,
                        extrasRunning = tournamentExtrasRunning,
                        view = tournamentView,
                        onSort = onTournamentSort,
                        onToggleActiveOnly = onToggleActiveOnly,
                    )
                }
                return@Column
            }

            when (state) {
                is TopUiState.SignedOut -> LoginScreen(
                    state = state,
                    onSignIn = onSignIn,
                )

                TopUiState.Loading -> WaitingForPage()

                is TopUiState.Failed -> RetryNote(
                    text = state.reason.text(),
                    onRetry = onRefresh,
                )

                // Sama ruutu kuin verkkovirheellä, koska käyttäjän teko on sama: yritä
                // uudelleen. Teksti on eri, koska tilanne on eri: yhteys toimi, ja
                // vastaus oli sivu jota tämä ruutu ei osaa lukea.
                TopUiState.NotATopPage -> RetryNote(
                    text = stringResource(R.string.top_not_a_match_list),
                    onRetry = onRefresh,
                )

                // Vanhentunut sisältö ei ole oma ruutunsa vaan sama odotusruutu kuin kylmässä
                // käynnistyksessä (Tommin päätös 4.9.2026 illalla, ensimmäisen version nähtyään).
                // Ruudulla ei ole mitään mitä lukea, joten sillä ei ole mitään mitä näyttää:
                // ottelurivit, odottavien luku ja viestihuomautus tulevat juuri haettavalta
                // sivulta, ja nimi ja arkiston reunapäivä katosivat niiden mukana vaikka ne
                // tulevat laitteelta. Ks. [TopUiState.Loaded.matchesStale].
                is TopUiState.Loaded -> if (state.matchesStale) {
                    WaitingForPage()
                } else {
                    CompositionLocalProvider(LocalListPull provides onRefresh) {
                        MatchList(
                            layout = layout,
                            page = state.page,
                            readAtEpochMillis = state.readAtEpochMillis,
                            order = order,
                            onSort = onSort,
                            refreshing = state.refreshing,
                            contentPadding = PaddingValues(0.dp),
                            onOpenMatch = onOpenMatch,
                            onOpenMessages = onOpenMessages,
                            onOpenPage = onOpenPage,
                            archiveEdge = archiveEdge,
                            markCount = markCount,
                            onOpenMarks = onOpenMarks,
                            onOpenChanges = onOpenChanges,
                            versionNew = versionNew,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Oma nimi nimikylttinä kolmikon ensimmäisenä: Top Page, Lounge ja Forum (Tommin tilaus
 * 27.9.2026, vaihtoehto B mockupista). Pyöreä kehys erottaa sen `Refresh`- ja
 * `Settings`-napeista muodolla, ja teksti ja kehys ovat oman ratingin rarity-väri, joka
 * vaihtuu ratingin mukana. Ilman tunnettua ratingia tai kytkimen ollessa pois väri on
 * aksenttiväri. Ilman oman profiilin polkua kyltti on poissa eikä harmaana, samoin kuin
 * `Refresh` ilman haettavaa. Nimi on sivuston sana, joten sitä ei käännetä.
 */
@Composable
internal fun ProfileAction(self: PlayerRef?, onOpenPage: (String) -> Unit) {
    val name = self?.name ?: return
    val path = self.profilePath ?: return
    val color = playerRarityColor(self.userId, name) ?: MaterialTheme.colorScheme.primary
    OutlinedButton(
        onClick = { onOpenPage(path) },
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.5.dp, color),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
        modifier = Modifier.padding(end = 4.dp).widthIn(max = 160.dp),
    ) {
        Text(name, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Valitsimen leveys yläpalkissa: `Tournaments (38)` ja valinnan merkki mahtuvat puolikkaaseen. */
private val SWITCH_WIDTH = 340.dp

/**
 * Kaksi rinnakkaista listaa, molemmat näkyvissä yhden napautuksen päässä.
 *
 * `Your turn` (27.9.2026 asti `Your turn`, 28.9.2026 asti `Playable`, 3.10.2026 asti `Your move`) kantaa odottavien määrän sulkeissa kun se on yli
 * nollan (Tommin tilaus 27.9.2026). Määrä oli 2.9.–27.9.2026 oma rivinsä listan yläpuolella (`It is your turn in N
 * matches`), mutta segmentin nimi sanoi jo saman asian, joten rivi poistui.
 * `Tournaments` sai saman muodon 12.11.2026, ja listan otsikkorivi *Your active
 * tournaments (n)* poistui samasta syystä.
 */
@Composable
private fun SegmentRow(
    selected: MatchesSegment,
    yourTurnCount: Int,
    tournamentCount: Int,
    onSelect: (MatchesSegment) -> Unit,
    modifier: Modifier = Modifier,
) {
    SingleChoiceSegmentedButtonRow(modifier = modifier) {
        MatchesSegment.entries.forEachIndexed { index, segment ->
            SegmentedButton(
                selected = segment == selected,
                onClick = { onSelect(segment) },
                shape = SegmentedButtonDefaults.itemShape(
                    index = index,
                    count = MatchesSegment.entries.size,
                ),
            ) {
                val label = when (segment) {
                    MatchesSegment.YourTurn -> if (yourTurnCount > 0) {
                        stringResource(R.string.matches_segment_your_turn_count, yourTurnCount)
                    } else {
                        stringResource(R.string.matches_segment_your_turn)
                    }
                    MatchesSegment.Tournaments -> if (tournamentCount > 0) {
                        stringResource(R.string.matches_segment_tournaments_count, tournamentCount)
                    } else {
                        stringResource(R.string.matches_segment_tournaments)
                    }
                }
                Text(text = label, maxLines = 1)
            }
        }
    }
}

/**
 * Odotusruutu: sivua ei ole vielä luettu, eikä ruudulla siksi ole mitään sanottavaa.
 *
 * **Yksi ruutu kahteen tilanteeseen** (Tommin päätös 4.9.2026 illalla). Kylmä käynnistys ei
 * ole vielä hakenut mitään, ja lautanäkymästä palaava haku tietää alkaessaan että edellinen
 * sivu on vanhentunut. Kumpaakin yhdistää se ettei ruudulla ole tietoa jota näyttää, joten
 * sen näyttäminen on sama teko molemmissa.
 *
 * Keskeytyneet lähetykset ovat tämän **yläpuolella** eivätkä tämän piirissä: ne ovat laitteen
 * omaa tietoa siitä mitä käyttäjä yritti, eivätkä ne kerro mitään siitä sivusta jota odotetaan.
 */
@Composable
private fun WaitingForPage() {
    BusyCentered()
}

/**
 * Yksi keskeytynyt lähetys otteluluettelossa.
 *
 * **Teksti kertoo mitä ei tiedetä, ei mitä tapahtui**, sama sääntö kuin lautaruudun palkissa:
 * verkkokerros ei voi tietää ehtikö lähetys perille, koska yhteys voi katketa kummalla puolen
 * tahansa sitä hetkeä jolloin palvelin luki pyynnön.
 *
 * **Tässä ei ole uusinta- eikä hylkäysnappia**, ja se on tietoinen rajaus eikä puute. Uusinta
 * hakee lautasivun ensin ja päättää sen perusteella lähetetäänkö mitään, joten se kuuluu
 * ruutuun jossa sivu on. Kaksi paikkaa joissa saman rivin voi poistaa olisi kaksi totuutta
 * samasta teosta.
 */
@Composable
private fun PendingActionNotice(action: PendingAction, onOpen: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            SelectionContainer {
                Text(
                    text = stringResource(R.string.top_pending_title, action.submit),
                    style = MaterialTheme.typography.titleSmall,
                )
            }
            SelectionContainer {
                Text(
                    text = namesStyled(R.string.top_pending_explain),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            TextButton(onClick = onOpen, modifier = Modifier.padding(top = 8.dp)) {
                Text(stringResource(R.string.top_pending_open))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MatchList(
    layout: TopLayout,
    page: TopPage,
    readAtEpochMillis: Long,
    order: MatchOrder,
    onSort: (MatchSortKey) -> Unit,
    refreshing: Boolean,
    contentPadding: PaddingValues,
    onOpenMatch: (Match) -> Unit,
    onOpenMessages: () -> Unit,
    onOpenPage: (String) -> Unit,
    archiveEdge: ArchiveEdgeState,
    markCount: Int,
    onOpenMarks: () -> Unit,
    onOpenChanges: (() -> Unit)?,
    versionNew: Boolean = false,
) {
    // Järjestys lasketaan kerran eikä rivi kerrallaan. Sivun oma lista säilyy koskemattomana
    // (`page.matches`), joten sivuston järjestykseen palataan jättämällä lajittelu pois eikä
    // hakemalla sivu uudelleen.
    val matches = remember(page, order) { page.matches.ordered(order) }
    val compact = layout.compact

    Column(modifier = Modifier.fillMaxSize().padding(contentPadding)) {
        // Latauspalkki jää vierityksen ulkopuolelle, koska se kertoo koko ruudun tilasta eikä
        // ole sisältöä. Se on muutaman pikselin korkuinen, joten se ei ole korkeudesta pois.
        // Paikka on varattu aina (`ProgressSlot`), jotta palkki ei siirrä listaa (3.9.2026).
        ProgressSlot(active = refreshing)

        // **Kaikki muu on saman vierityksen sisällä, myös yläosa** (Tommin pyyntö 10.8.2026).
        // Aiemmin yläosa oli kiinteä ja vain ottelurivit vierittyivät, ja se rikkoutui
        // laitteella: vaakatilassa yläosa täytti koko ikkunan, jolloin listalle jäi nolla
        // korkeutta eikä yhteenkään otteluun päässyt käsiksi. Kiinteä yläosa on aina veto siitä
        // että ikkuna on sitä korkeampi, eikä sitä vetoa voi voittaa kaikilla laitteilla.
        //
        // Pystyssä laitteen omat rivit ovat luettelon alla ([DeviceFooter]), ja korkeassa
        // ikkunassa ne ovat kiinni alareunassa. Kiinnitys on mahdollinen vain koska ehto
        // mittaa korkeuden ensin ([topLayout]).
        val footer = @Composable {
            DeviceFooter(
                archiveEdge = archiveEdge,
                markCount = markCount,
                onOpenMarks = onOpenMarks,
                onOpenChanges = onOpenChanges,
                versionNew = versionNew,
            )
        }
        DgLazyColumn(modifier = Modifier.fillMaxWidth().weight(1f)) {
            item {
                Column {
                    if (layout.matchesFirst) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(modifier = Modifier.weight(1f)) { RefreshedLine(readAtEpochMillis) }
                            if (matches.isNotEmpty()) MatchSortLink(order = order, onSort = onSort)
                        }
                    } else if (!refreshedInTopBar()) RefreshedLine(readAtEpochMillis)
                    // Ennen otteluita ja ennen tyhjän listan tekstiä, koska arkisto on olemassa
                    // riippumatta siitä onko otteluita. Tyhjä lista ei saa viedä reunapäivää
                    // mukanaan.
                    val deviceLines = @Composable {
                        ArchiveEdgeLine(edge = archiveEdge)
                        AppVersionLine(modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp), onOpenChanges = onOpenChanges, isNew = versionNew)

                        // Merkityt asemat samaa lajia kuin reunapäivä: laitteen oma tieto
                        // joka on olemassa riippumatta otteluista. Linkki eikä lukema, koska
                        // lista on sen takana (15.9.2026).
                        MarksLine(count = markCount, onOpen = onOpenMarks)
                    }
                    // Tiiviinä samat kolme tietoa rinnakkain. Rivittyvä, jotta kapeassa
                    // ikkunassa tai suurella tekstillä mikään ei leikkaudu. Yläpehmuste on
                    // versiorivin purppuralle kehykselle, joka piirtyy tekstin ulkopuolelle:
                    // rivi on listan ensimmäinen, ja ilman pehmustetta kehyksen yläreuna
                    // leikkautui (laiteajo 29.12.2026).
                    when {
                        layout.matchesFirst -> Unit
                        compact -> FlowRow(modifier = Modifier.padding(top = 4.dp)) { deviceLines() }
                        else -> deviceLines()
                    }

                    // Arkiston, asetusten ja manuaalin sisäänkäynnit olivat tässä riveinä
                    // 26.8.2026 asti, koska yläpalkissa ei ollut niille tilaa. Välilehtipalkki
                    // korvasi ne: sama peruste (ei nappeja yläpalkkiin) pätee yhä, mutta
                    // toiminnot asuvat nyt omassa palkissaan jonka leveys ei kilpaile
                    // otsikon kanssa.
                    if (page.hasMessageNotice) {
                        WaitingNotice(onOpenMessages = onOpenMessages)
                    }
                }
            }

            if (matches.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.top_empty),
                        modifier = Modifier.padding(16.dp),
                    )
                }
                if (layout.matchesFirst && !layout.pinnedFooter) item { footer() }
                return@DgLazyColumn
            }

            // Lajitteluvalinta vierittyy sisällön mukana eikä jää kiinni yläreunaan. Kiinni
            // jäävä rivi olisi sama veto korkeudesta kuin kiinteä yläosa oli, pienempänä.
            item {
                Column {
                    HorizontalDivider()
                    if (!layout.matchesFirst) {
                        MatchSortRow(order = order, onSort = onSort)
                        HorizontalDivider()
                    }
                }
            }

            items(matches, key = { it.id.value }, contentType = { DgStripedRow }) { match ->
                // Klikattava vain kun sivu antoi pelilinkin. Profiilisivun otteluilla
                // playPath on null, ja klikattavalta näyttävä rivi joka ei ole on huonompi
                // kuin rivi joka ei näytä klikattavalta.
                MatchRow(
                    compact = compact,
                    match = match,
                    onOpen = match.playPath?.let { { onOpenMatch(match) } },
                    onReview = match.reviewPath?.let { path -> { onOpenPage(path) } },
                )
                HorizontalDivider()
            }
            if (layout.matchesFirst && !layout.pinnedFooter) item { footer() }
        }
        if (layout.pinnedFooter) footer()
    }
}

/**
 * Laitteen omat rivit luettelon alla pystyssä (Tommin ehdotus 30.12.2026: *"pystynäytöllä
 * ala-osa voisi olla kiinnitetty scrollaamaton osa"*): merkityt asemat ja versio samalla
 * rivillä, arkiston päivät niiden alla. Kiinteänä päivitysmerkki näkyy pitkässäkin
 * luettelossa vierittämättä. Yläpehmuste on versiorivin purppuralle kehykselle, joka
 * piirtyy tekstin ulkopuolelle.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeviceFooter(
    archiveEdge: ArchiveEdgeState,
    markCount: Int,
    onOpenMarks: () -> Unit,
    onOpenChanges: (() -> Unit)?,
    versionNew: Boolean,
) {
    Column(modifier = Modifier.fillMaxWidth().dgReadingSurface()) {
        HorizontalDivider()
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            MarksLine(count = markCount, onOpen = onOpenMarks)
            AppVersionLine(
                modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp),
                onOpenChanges = onOpenChanges,
                isNew = versionNew,
            )
        }
        ArchiveEdgeLine(edge = archiveEdge)
    }
}

/**
 * Lajittelu pystyssä: linkki `Refreshed`-rivin oikeassa reunassa ja valikko sen alla
 * (30.12.2026). Viiden painikkeen rivi vei ottelun verran korkeutta jokaisella avauksella,
 * vaikka oletus on sivuston järjestys. Valittu peruste ja suunta ovat linkissä, joten
 * poikkeava järjestys näkyy avaamatta. Napautuksen sääntö on [MatchSortRow]n: toinen
 * napautus kääntää suunnan ja kolmas palaa sivuston järjestykseen, ja valikko jää auki
 * jotta suunnan voi kääntää heti.
 */
@Composable
private fun MatchSortLink(order: MatchOrder, onSort: (MatchSortKey) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val active = MATCH_COLUMNS.firstOrNull { it.key == order.key }
    val arrow = if (order.descending) "↓" else "↑"
    Box(modifier = Modifier.padding(end = 16.dp, bottom = 8.dp)) {
        Text(
            text = active?.let { stringResource(R.string.top_sorted_by, stringResource(it.labelRes), arrow) }
                ?: stringResource(R.string.top_sort_by),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
            textDecoration = TextDecoration.Underline,
            maxLines = 1,
            modifier = Modifier.clickable { open = true },
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            MATCH_COLUMNS.forEach { column ->
                val chosen = column == active
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(column.labelRes),
                            fontWeight = if (chosen) FontWeight.Bold else null,
                        )
                    },
                    trailingIcon = if (chosen) {
                        { Text(arrow, style = MaterialTheme.typography.bodyLarge) }
                    } else null,
                    onClick = { onSort(column.key) },
                )
            }
        }
    }
}

/**
 * Arkiston reunapäivä yhtenä rivinä.
 *
 * Rivi näytetään myös tyhjänä, eli tyhjyys sanotaan ääneen sen sijaan että rivi jätettäisiin
 * pois. Puuttuva rivi ja rikkinäinen rivi näyttäisivät samalta, ja tämän rivin koko tehtävä
 * on olla se paikka josta arkiston ulottuvuuden näkee ilman arvailua.
 *
 * Vaatimaton tyyli on tarkoituksellinen. Tämä ei ole varoitus vaan mittalukema: se on
 * hyödyllinen juuri siksi että se on aina samassa paikassa myös silloin kun kaikki on hyvin.
 */
@Composable
private fun ArchiveEdgeLine(edge: ArchiveEdgeState) {
    SelectionContainer {
        Text(
            // Kolme tilaa eikä kaksi, 5.9.2026 alkaen. Lukematon kanta sanoo lukevansa eikä
            // väitä arkistosta mitään, koska ennen tätä se sanoi arkiston olevan tyhjä.
            text = when (edge) {
                ArchiveEdgeState.Unknown -> stringResource(R.string.archive_edge_loading)
                ArchiveEdgeState.Empty -> stringResource(R.string.archive_edge_empty)
                is ArchiveEdgeState.Reaches -> {
                    // Haarukka alusta loppuun (Tommin tilaus 9.10.2026). Saman päivän haarukka
                    // sanotaan yhtenä päivänä, koska "9 Oct – 9 Oct" näyttäisi viallisuudelta.
                    val from = ArchiveEdge.formatDate(edge.fromEpochMillis)
                    val to = ArchiveEdge.formatDate(edge.storedAtEpochMillis)
                    if (from == to) stringResource(R.string.archive_edge, to)
                    else stringResource(R.string.archive_range, from, to)
                }
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp),
        )
    }
}

/**
 * Merkittyjen asemien linkki. Yksikkö ja nolla koodissa eikä plurals-resurssilla, ja
 * alleviivaus koska rivi tekee jotain (`docs/UI.md`, *Alleviivaus on lupaus*). Myös
 * nollana linkki, jotta lista löytyy ennen ensimmäistä merkkiä eikä vasta sen jälkeen.
 */
@Composable
private fun MarksLine(count: Int, onOpen: () -> Unit) {
    val text = when (count) {
        0 -> stringResource(R.string.top_marks_none)
        1 -> stringResource(R.string.top_marks_one)
        else -> stringResource(R.string.top_marks_count, count)
    }
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.primary,
        textDecoration = TextDecoration.Underline,
        modifier = Modifier
            .clickable(onClick = onOpen)
            .padding(horizontal = 16.dp)
            .padding(bottom = 8.dp),
    )
}

/**
 * Ilmoitus siitä että jotain odottaa.
 *
 * Tässä ei ollut avausnappia ennen 9.8.2026, koska avaaminen kuluttaa kohteen jonosta eikä
 * viestien jäsennintä ollut olemassa: nappi ennen jäsennintä olisi hävittänyt kohteen
 * tallentumatta, eli tehnyt juuri sen mitä sovellus on tehty estämään. Väli on nyt olemassa
 * (`InboxItem.toMessage`), joten ehto on täyttynyt.
 *
 * **Nappi vie viestiruutuun eikä hae mitään.** Kuluttava teko tapahtuu vasta siellä, ja se on
 * eri asia kuin siirtyminen: nappi jonka nimi on `Open` ja joka kuluttaa kohteen olisi tässä
 * kohtaa lupaus jota ei voi perua, ja arkisto johon tulos päätyy ei olisi näkyvissä.
 */
@Composable
private fun WaitingNotice(onOpenMessages: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            SelectionContainer {
                Text(
                    text = stringResource(R.string.top_something_waiting),
                    style = MaterialTheme.typography.titleSmall,
                )
            }
            SelectionContainer {
                Text(
                    text = stringResource(R.string.top_something_waiting_explain),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            TextButton(
                onClick = onOpenMessages,
                modifier = Modifier.padding(top = 8.dp),
            ) {
                Text(stringResource(R.string.top_something_waiting_open))
            }
        }
    }
}

/**
 * Lajitteluperusteet siinä järjestyksessä kuin DailyGammon sarakkeensa antaa.
 *
 * **Painot poistuivat 4.9.2026 taulukon mukana** (Tommin havainto: *"liian vähän
 * sovellukselta ja liian paljon nostalgialta"*). Sarakeleveydet olivat mitattuja arvoja
 * (Time Pool sai lisää painoa vastustajan kustannuksella 26.8.2026, 320 dp ja fontScale
 * 1.3), mutta ne mitattiin kohdakkain seisovalle taulukolle jota ei enää ole. Nimet
 * jäivät, koska ne ovat nyt lajittelun nimiä.
 */
private data class MatchColumn(
    val labelRes: Int,
    /** Lajitteluperuste jonka tämän valinnan napautus asettaa. */
    val key: MatchSortKey,
)

private val MATCH_COLUMNS = listOf(
    MatchColumn(R.string.col_grace, MatchSortKey.GRACE),
    MatchColumn(R.string.col_time_pool, MatchSortKey.TIME_POOL),
    MatchColumn(R.string.col_round, MatchSortKey.ROUND),
    MatchColumn(R.string.col_length, MatchSortKey.LENGTH),
    MatchColumn(R.string.col_opponent, MatchSortKey.OPPONENT),
)

/**
 * Lajitteluvalinta kerran listan yläpuolella.
 *
 * **Tämä oli sarakeotsikkorivi 4.9.2026 asti**, ja sen napautus lajitteli sen sarakkeen
 * mukaan. Kun rivit lakkasivat olemasta kohdakkain, otsikkorivillä ei ollut enää mitään
 * otsikoitavaa, mutta lajittelu jäi: samat viisi perustetta ovat nyt valintoja. Suunta on
 * yhä nuoli nimen perässä eikä oma ikoninsa, samasta syystä kuin ennen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MatchSortRow(order: MatchOrder, onSort: (MatchSortKey) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.top_sort_by),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        MATCH_COLUMNS.forEach { column ->
            val active = order.key == column.key
            FilterChip(
                selected = active,
                onClick = { onSort(column.key) },
                label = {
                    Text(
                        text = stringResource(column.labelRes) + when {
                            !active -> ""
                            order.descending -> " ↓"
                            else -> " ↑"
                        },
                        maxLines = 1,
                    )
                },
            )
        }
    }
}

/**
 * Yksi ottelu listalla.
 *
 * **Rivi ei ole enää taulukon rivi** (Tommin havainto 4.9.2026). Arvot olivat kohdakkain
 * sarakeotsikoiden alla, ja se on HTML-taulukon muoto eikä sovelluksen. Nyt jokainen luku
 * kantaa oman selitteensä, jolloin rivin leveys ei enää sido lukuja toisiinsa eikä pisin
 * aika katkea kapealla ruudulla.
 *
 * Selite toistuu jokaisella rivillä, ja se on tietoinen hinta. `docs/UI.md` perusteli
 * 26.8.2026 kerran sanotun otsikon juuri sillä ettei selite toistu, ja peruste piti niin
 * kauan kuin rivit olivat kohdakkain.
 *
 * **Vuoro on pilleri eikä tekstiä muun tekstin joukossa** (sama havainto). Se oli rivin
 * oikeassa reunassa samaa kokoa kuin data, joten sen näki vasta lukemalla. Pilleri on
 * pinta ja muoto värin lisäksi, ja vastustajan vuoro saa hillityn pinnan koska se ei ole
 * toimintakehotus.
 */
@Composable
internal fun MatchRow(
    /** Ajat vastustajan rivillä eikä omallaan, ks. [TopLayout]. */
    compact: Boolean,
    match: Match,
    onOpen: (() -> Unit)?,
    /**
     * Sivuston oman `Review`-linkin avaus siirtolistan lukijaan, tai null kun rivillä ei ole
     * linkkiä. Pyyntö jebediasmielta 7.11.2026: *"I miss the possibility to review my active
     * matches"*. Polku luetaan riviltä eikä koota, ja haku on kuluttamaton GET.
     */
    onReview: (() -> Unit)? = null,
) {
    // Pitkä painallus: vastustajan profiili, turnaus ja viestit avaamatta ottelua (`PlayerMenu.kt`).
    PlayerMenuBox(
        name = match.opponent.name,
        profilePath = match.opponent.profilePath,
        eventPath = match.eventPath,
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth(),
    ) {
    // Pillerit omana sarakkeenaan oikeassa laidassa, pystysuunnassa koko rivin keskellä
    // (Tommin valinta 8.11.2026, `docs/UI.md` › *Rivin teot ääriviivapillereinä*). Otsikko-
    // rivillä ne kasvattivat otsikon korkeuden napin kosketusalueen mittaiseksi, ja otsikon
    // ja `vs`-rivin väliin jäi tyhjää.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = if (compact) 4.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
    Column(modifier = Modifier.weight(1f)) {
            // Tapahtumanimi saa jaljelle jaavan tilan ja katkeaa itse. Ilman painoa se vei
            // koko leveyden ja puristi vuorotunnuksen kirjaimen levyiseksi pylvaaksi
            // (mitattu 26.8.2026, 320 dp ja fontScale 1.3). Nimi on toistuvaa tekstia
            // (`DG 8x8 2026 - C vs F - Div 1`), tunnus ei, joten katkaisu kuuluu nimelle.
            Text(
                text = match.eventName,
                style = MaterialTheme.typography.titleMedium,
                // Turnauksen rarity-väri kierrosmäärän mukaan, `Round 3/5` → 5 (2.10.2026).
                color = tournamentRarityColor(match.eventId, match.eventName, roundsFromText(match.round))
                    ?: Color.Unspecified,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().rowTouchArea(),
            )

        // Vastustaja omalle rivilleen: han on se toinen osapuoli eika yksi luku muiden
        // joukossa, ja nimi on ainoa kentta jota ei lueta numerona.
        val versus: @Composable (Modifier) -> Unit = { versusModifier ->
            // Viestikupla nimen perässä, sama kuin laudan pelaajakortissa (30.12.2026).
            Row(modifier = versusModifier, verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = textWithPlayerColor(
                    stringResource(R.string.top_versus, match.opponent.displayName),
                    match.opponent.name,
                    match.opponent.userId,
                    match.opponent.profilePath,
                ),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false).alignByBaseline(),
            )
            SavedMessagesBubble(
                name = match.opponent.name,
                dark = dgDark(),
                plain = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp).alignByBaseline(),
            )
            }
        }
        if (!compact) versus(Modifier.padding(top = 2.dp))

        // Aikakentat naytetaan raakana. Sovellus ei muunna eika yhdista lukemia, joten se ei
        // vaita niista enempaa kuin sivu itse sanoo.
        //
        // Puuttuva arvo jatetaan pois kokonaan eika merkita viivalla: profiilisivun
        // paattyneilta otteluilta Grace ja Time Pool puuttuvat, ja tyhja selite vaittaisi
        // etta lukema on olemassa mutta tyhja.
        //
        // Lahella nollaa oleva aika erottuu, ja kaksi lukemaa erottuvat eri tavalla, koska
        // ne tarkoittavat eri asiaa (`MatchClock`, mitattu kaksivaiheinen kello). Nollaan
        // tullut Grace kertoo etta Time Pool kuluu juuri nyt, ja vahiin kaynyt Time Pool
        // kertoo etta ottelu on lahella aikatappiota. Vain jalkimmainen havittaa ottelun,
        // ja se saa siksi virhevarin.
        val values = listOfNotNull(
            match.graceText?.let {
                Triple(R.string.top_value_grace, it, if (MatchClock.graceSpent(match)) 1 else 0)
            },
            match.timePoolText?.let {
                Triple(R.string.top_value_pool, it, if (MatchClock.poolLow(match)) 2 else 0)
            },
            // Viiva on sivuston oma merkki puuttuvalle kierrokselle (liigaottelut), ja
            // selitteen kanssa se lukisi `Round -`. Puuttuva jaetaan pois kokonaan.
            match.round?.takeIf { it.isNotBlank() && it != "-" }
                ?.let { Triple(R.string.top_value_round, it, 0) },
            match.matchLength?.let { Triple(R.string.top_value_length, it.toString(), 0) },
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(top = if (compact) 2.dp else 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Tiiviinä vastustaja aloittaa saman rivin. Rivi jatkuu seuraavalle jos ajat
            // eivät mahdu, joten kellolukema ei leikkaudu pitkänkään nimen takia.
            if (compact) versus(Modifier.alignByBaseline())
            values.forEach { (labelRes, value, alarm) ->
                Text(
                    text = stringResource(labelRes, value),
                    style = MaterialTheme.typography.bodySmall,
                    // Lihavointi on toinen kanava varin rinnalla, jottei merkinta nojaa
                    // pelkkaan variin.
                    fontWeight = if (alarm > 0) FontWeight.Bold else null,
                    color = when (alarm) {
                        2 -> MaterialTheme.colorScheme.error
                        1 -> MaterialTheme.colorScheme.tertiary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    modifier = (if (compact) Modifier.alignByBaseline() else Modifier).rowTouchArea(),
                )
            }
        }
    }
    // `Review` ensin ja vuoro reunassa (Tommin valinta 8.11.2026). Oma napautusalue, joten
    // rivin muu napautus avaa yhä laudan. Vuorotunnus jätetään pois kokonaan kun sivu ei
    // kerro vuoroa: profiilisivun otteluista sitä ei tiedä kumpikaan vaihtoehto, ja odottaa
    // olisi niistä väärä juuri niissä joissa on vuoro.
    if (onReview != null || match.myTurn != null) Row(
        modifier = Modifier.padding(start = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        onReview?.let {
            RowPillButton(label = stringResource(R.string.top_review), onClick = it)
        }
        match.myTurn?.let { myTurn -> TurnPill(myTurn) }
    }
    }
    }
}

/** Vuoro pillerina. Muoto ja pinta erottavat sen datasta, ei pelkka vari. */
@Composable
private fun TurnPill(myTurn: Boolean) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (myTurn) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        modifier = Modifier.padding(start = 8.dp),
    ) {
        Text(
            text = stringResource(
                if (myTurn) R.string.top_your_turn else R.string.top_waiting
            ),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            color = if (myTurn) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}
