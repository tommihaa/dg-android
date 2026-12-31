package fi.tommi.dg.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.pointer.positionChanged
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalConfiguration
import android.content.res.Configuration
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fi.tommi.dg.app.R
import fi.tommi.dg.app.session.ProfileFoldStore
import fi.tommi.dg.app.session.ProfileFolds
import fi.tommi.dg.domain.EventEntry
import fi.tommi.dg.domain.EventPage
import fi.tommi.dg.domain.HallTournament
import fi.tommi.dg.domain.PlayerRef
import fi.tommi.dg.domain.IgnoreForm
import fi.tommi.dg.domain.InviteChoice
import fi.tommi.dg.domain.InviteForm
import fi.tommi.dg.domain.Match
import fi.tommi.dg.domain.GameViewerPage
import fi.tommi.dg.domain.MatchLogPage
import fi.tommi.dg.domain.SiteBoardSettings
import fi.tommi.dg.app.session.BoardStyle
import fi.tommi.dg.domain.PlayerTournamentRow
import fi.tommi.dg.domain.PlayerTournaments
import fi.tommi.dg.domain.MatchId
import fi.tommi.dg.domain.ProfilePage
import fi.tommi.dg.domain.ResignPage
import fi.tommi.dg.domain.SelectField
import fi.tommi.dg.domain.SiteHelpPage
import fi.tommi.dg.domain.SiteLinksPage
import fi.tommi.dg.domain.TournamentHall
import fi.tommi.dg.domain.WinLoss

/**
 * Porautumisruutu: pelaajaprofiili, turnaussivu ja pelaajan turnauslistat samassa ruudussa.
 *
 * ~~**Ruutu on lukutilassa kauttaaltaan.**~~ **Yhtä lukuun ottamatta 29.8.2026 alkaen:**
 * toisen pelaajan profiililta voi lähettää viestin sivun omalla `Quick message` -lomakkeella.
 * Kutsulomake ja `Ignore` ovat yhä ulkona rajauksena, eli ruutu ei ole muuttunut
 * lomakeruuduksi vaan sai yhden nimetyn teon (`PageViewModel.send`).
 *
 * **Kenttä ei ole näkyvissä itsestään** vaan avataan `Message`-napista, ja se on sama
 * ratkaisu kuin lautaruudun chat-kortilla (`docs/UI.md`). Peruste on kaksiosainen: profiili
 * on ensisijaisesti luettava sivu, ja peruuttamattoman teon kenttä ei kuulu ruudulle jolle
 * tullaan katsomaan ratingia. Avaaja on **reunustettu nappi rivistön yläpuolella**, ei linkki
 * sen alla: se on sivun oma teko toisin kuin naapurinsa, ja rivistön pituus on pelaajan oma
 * valinta, joten "lähellä yläreunaa" ei pitänyt paikkaansa täytetyllä profiililla.
 *
 * Muu toiminto on porautua eteenpäin: profiilista turnauslistoihin, listasta turnaukseen,
 * turnauksesta pelaajaan. Kaikki kohteet ovat sivun omia linkkejä, ja ne avataan samalla
 * reitillä ([PageRoute]) koska laji luetaan vasta vastauksesta.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PageScreen(
    state: PageUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onOpenPath: (String) -> Unit,
    modifier: Modifier = Modifier,
    /** Kirjautuneen tunnus, jonka turnauskaavio korostaa. Null kun ei tiedossa. */
    selfName: String? = null,
    /** Turnausnumero kun ruutu on turnaussivu, ks. [PageViewModel.eventId]. */
    eventId: String? = null,
    /** Omien turnausten lukema muistista, ks. [OwnTournamentCount]. Null kun ei ladattu. */
    ownTournamentCount: OwnTournamentCount? = null,
    /** Keskinäinen saldo katsojan silmin, ks. [PageViewModel.versus]. Null kunnes luettu. */
    versus: WinLoss? = null,
    // Lähetyksen osat ovat oletusarvollisia, koska viisi kuudesta sivusta ei lähetä mitään
    // eikä niiden kutsupaikkojen pidä joutua nimeämään kykyä jota niillä ei ole.
    draft: String = "",
    send: ReplyUiState = ReplyUiState.Idle,
    onDraftChange: (String) -> Unit = {},
    onSend: () -> Unit = {},
    // Kutsu ja sivuutus (3.9.2026): samat oletusarvot samasta syystä, vain profiili kantaa ne.
    action: ProfileActionUiState = ProfileActionUiState.Idle,
    onInvite: (InviteChoice) -> Unit = {},
    onIgnore: () -> Unit = {},
    onDismissAction: () -> Unit = {},
    // Luovutus (3.9.2026): vain luovutussivu kantaa lomakkeen, joten oletusarvot samoin.
    resign: ResignUiState = ResignUiState.Idle,
    onResign: (Set<MatchId>) -> Unit = {},
    onDismissResign: () -> Unit = {},
    // Vienti on samalla perusteella oletusarvollinen: vain profiili kantaa päättyneitä.
    export: ExportUiState = ExportUiState.Idle,
    onExport: (Match, ExportFormat) -> Unit = { _, _ -> },
    /** Päättyneiden päiväraja, ks. [PageViewModel.finishedDays]. Null piilottaa painikkeet. */
    finishedDays: Int? = null,
    onFinishedDays: (Int) -> Unit = {},
    /** Merkittyjen asemien määrä otteluittain, ks. [PageViewModel.markCounts]. */
    markCounts: Map<MatchId, Int> = emptyMap(),
    /**
     * Fraasinapit viestikentän alle, sama lista kuin muualla (Tommin havainto ensimmäisen
     * profiililta lähetetyn viestin jälkeen 3.9.2026: *"fraasit puuttui lähetys-näytöltä"*).
     * Ks. [PhraseRow] ja `PhraseBook`.
     */
    phrases: List<String> = emptyList(),
    onAddPhrase: (String) -> Unit = {},
    onRemovePhrase: (String) -> Unit = {},
    /** Profiilin avautuvat osiot, ks. [PageViewModel.sections]. */
    sections: Map<String, SectionUiState> = emptyMap(),
    /** Active games- ja Finished matches -otsikoiden muistettu taitto, ks. [ProfileFoldStore]. */
    profileFolds: ProfileFoldStore = ProfileFoldStore.NONE,
    onOpenSection: (String) -> Unit = {},
    // Katselulauta (8.11.2026): tyyli luetaan kutsujalta kuten lautaruudulla, ja askel
    // vaihtaa aseman samassa ruudussa ([PageViewModel.step]).
    boardStyle: BoardStyle = BoardStyle.SITE,
    siteSettings: SiteBoardSettings = SiteBoardSettings.UNKNOWN,
    checkersBySite: Boolean = false,
    onStep: (String) -> Unit = {},
    /** Kätisyys kuten pelilaudalla: vasenkätisellä katselulaudan paneeli on oikealla. */
    panelOnRight: Boolean = false,
) {
    // Vaakana katselulauta vie koko ruudun kuten pelilauta: yläpalkkia ei ole, ja paluu on
    // järjestelmän Back (Tommin pyyntö 8.11.2026, pelilaudan vaaka-asettelu).
    val viewerLandscape = (state as? PageUiState.Loaded)?.content is PageContent.GameViewer &&
        LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    Scaffold(
        modifier = modifier,
        // Läpinäkyvä, jotta ruudun tausta ja sen kuvio näkyvät läpi: ne
        // maalataan kerran `MainActivity`ssä (`Modifier.dgScreenBackground`).
        containerColor = Color.Transparent,
        topBar = {
            if (!viewerLandscape) TopAppBar(
                colors = dgTopAppBarColors(),
                title = {
                    val event = ((state as? PageUiState.Loaded)?.content as? PageContent.Event)?.page
                    Text(
                        text = title(state),
                        // Profiilin otsikko on pelaajan nimi, ja se saa rarity-värin kuten
                        // nimet muuallakin (Tommin tilaus 26.9.2026). Turnaussivun otsikko
                        // saa turnauksen värin kierrosmäärän mukaan (2.10.2026).
                        color = titlePlayer(state)?.let { playerRarityColor(it.userId, it.name) }
                            ?: event?.let { tournamentRarityColor(eventId, it.name, it.roundCount) }
                            ?: Color.Unspecified,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text(stringResource(R.string.board_back))
                    }
                },
                actions = {
                    if (state is PageUiState.Loaded) {
                        TextButton(onClick = onRefresh) {
                            Text(stringResource(R.string.top_refresh))
                        }
                    }
                },
            )
        },
    ) { insets ->
        Column(modifier = Modifier.fillMaxSize().padding(insets)) {
            when (state) {
                PageUiState.Loading -> BusyCentered()

                is PageUiState.Failed -> RetryNote(
                    text = state.reason.text(),
                    onRetry = onRefresh,
                )

                PageUiState.NotAKnownPage -> RetryNote(
                    text = stringResource(R.string.page_not_known),
                    onRetry = onRefresh,
                )

                // Uloskirjautuminen navigoi pois MainActivityssa.
                PageUiState.SessionExpired -> Unit

                is PageUiState.Loaded -> {
                    ProgressSlot(active = state.refreshing)
                    // Ele vain ladatulle sisällölle, kuten `Refresh` yläpalkissa.
                    CompositionLocalProvider(LocalListPull provides onRefresh) {
                        when (val content = state.content) {
                            is PageContent.Profile -> ProfileContent(
                                page = content.page,
                                onOpenPath = onOpenPath,
                                ownTournamentCount = ownTournamentCount,
                                versus = versus,
                                draft = draft,
                                send = send,
                                onDraftChange = onDraftChange,
                                onSend = onSend,
                                action = action,
                                onInvite = onInvite,
                                onIgnore = onIgnore,
                                onDismissAction = onDismissAction,
                                export = export,
                                onExport = onExport,
                                finishedDays = finishedDays,
                                onFinishedDays = onFinishedDays,
                                markCounts = markCounts,
                                phrases = phrases,
                                onAddPhrase = onAddPhrase,
                                onRemovePhrase = onRemovePhrase,
                                sections = sections,
                                onOpenSection = onOpenSection,
                                profileFolds = profileFolds,
                            )
                            is PageContent.Event -> EventContent(content.page, selfName, onOpenPath)
                            is PageContent.Tournaments -> TournamentsContent(content.page, onOpenPath)
                            is PageContent.SiteHelp -> SiteHelpContent(content.page)
                            is PageContent.SiteLinks -> SiteLinksContent(content.page)
                            is PageContent.MatchLog -> MatchLogContent(content.page, onOpenPath)
                            is PageContent.GameViewer -> GameViewerContent(
                                page = content.page,
                                onOpenPath = onOpenPath,
                                selfName = selfName,
                                boardStyle = boardStyle,
                                siteSettings = siteSettings,
                                checkersBySite = checkersBySite,
                                onStep = onStep,
                                panelOnRight = panelOnRight,
                            )
                            is PageContent.Hall -> HallContent(content.page, onOpenPath)
                            is PageContent.Resign -> ResignContent(
                                page = content.page,
                                resign = resign,
                                onResign = onResign,
                                onDismiss = onDismissResign,
                                onOpenPath = onOpenPath,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Pelaaja jonka nimi on otsikkona (profiili ja pelaajan turnaukset), muuten null. */
private fun titlePlayer(state: PageUiState): PlayerRef? =
    when (val content = (state as? PageUiState.Loaded)?.content) {
        is PageContent.Profile -> content.page.player
        is PageContent.Tournaments -> content.page.player
        else -> null
    }

/** Otsikko tulee sisällöstä, koska reitti ei tiedä mitä sivua se avaa. */
@Composable
private fun title(state: PageUiState): String {
    val loaded = state as? PageUiState.Loaded ?: return stringResource(R.string.page_loading_title)
    return when (val content = loaded.content) {
        is PageContent.Profile -> content.page.player.name
        is PageContent.Event -> content.page.name
        is PageContent.Tournaments -> content.page.player.name
        // Sivuston omien sivujen nimet ovat sivuston omat sanat, ei sovelluksen.
        is PageContent.SiteHelp -> stringResource(R.string.page_site_help_title)
        is PageContent.SiteLinks -> stringResource(R.string.page_site_links_title)
        // Sivun oma h3 on turnaus ja kierros, eli juuri se konteksti jota linkillä haettiin.
        is PageContent.MatchLog -> content.page.heading.ifBlank { null }
        // Sivun oma otsikko `Move 880`: asema on se mitä ruudulla selataan.
        // Ei otsikkotekstiä: siirron numero, turnaus ja kierros ovat ottelukortissa kuten
        // pelilaudalla (Tommin havainto 8.11.2026: ottelutiedot tuplana).
        is PageContent.GameViewer -> ""
        is PageContent.Hall -> stringResource(R.string.page_hall_title)
        is PageContent.Resign -> stringResource(R.string.page_resign_title)
    } ?: stringResource(R.string.page_loading_title)
}

@Composable
private fun ProfileContent(
    page: ProfilePage,
    onOpenPath: (String) -> Unit,
    ownTournamentCount: OwnTournamentCount?,
    versus: WinLoss?,
    draft: String,
    send: ReplyUiState,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
    action: ProfileActionUiState,
    onInvite: (InviteChoice) -> Unit,
    onIgnore: () -> Unit,
    onDismissAction: () -> Unit,
    export: ExportUiState,
    onExport: (Match, ExportFormat) -> Unit,
    finishedDays: Int?,
    onFinishedDays: (Int) -> Unit,
    markCounts: Map<MatchId, Int>,
    phrases: List<String>,
    onAddPhrase: (String) -> Unit,
    onRemovePhrase: (String) -> Unit,
    sections: Map<String, SectionUiState>,
    onOpenSection: (String) -> Unit,
    profileFolds: ProfileFoldStore,
) {
    // Avain on lomakeosoite eikä pelaajan nimi: osoite on se joka kertoo kenelle viesti
    // menee, ja se on myös ainoa osa joka ei voi olla kahdella pelaajalla sama.
    var composerOpen by rememberSaveable(page.messageForm?.action) { mutableStateOf(false) }
    // Kutsulomake samalla avaimella: piilokenttä `player` on se joka kertoo kenelle.
    var inviteOpen by rememberSaveable(page.inviteForm?.hidden?.get("player")) { mutableStateOf(false) }
    var confirmingIgnore by remember { mutableStateOf(false) }
    var confirmingInvite by remember { mutableStateOf<InviteChoice?>(null) }
    val actionBusy = action is ProfileActionUiState.Sending
    val openMap = rememberPlayersMapOpener(page.player.name)
    // Resurssit luetaan LazyColumnin ulkopuolella, koska sen rakennuslohko ei ole composable.
    val exportNote = exportText(export)
    val actionNote = actionText(action)
    // Lukema vain kun muistissa on juuri tämän polun lista, eli omalla profiililla
    // Tournaments-välilehden avaamisen jälkeen. Muuten otsikko on ennallaan ilman
    // selitystä: avaaminen antaa lukeman, ja selitys kertoisi sovelluksen tilasta
    // eikä pelaajasta (Tommin päätös 10.9.2026).
    //
    // Avattu osio antaa lukeman samoin (Tommin tilaus 2.11.2026: luku otsikkoon kuten
    // Loungessa). Osio haetaan yhä vasta avattaessa, joten avaamaton otsikko on ilman lukua.
    val activeTournamentsTitle = (
        sectionCount(sections, page.activeTournamentsPath)
            ?: ownTournamentCount?.takeIf { it.path == page.activeTournamentsPath }?.count
        )
        ?.let { stringResource(R.string.page_active_tournaments_counted, it) }
        ?: stringResource(R.string.page_active_tournaments)
    val tournamentWinsTitle = sectionCount(sections, page.tournamentWinsPath)
        ?.let { stringResource(R.string.page_tournament_wins_counted, it) }
        ?: stringResource(R.string.page_tournament_wins)
    val showGamesTitle = stringResource(R.string.page_show_games)
    // Otsikko kantaa keskinäisen saldon heti kun se on luettu (21.9.2026). Ilman saldoa
    // otsikko on pelkkä nimi kuten ennen, ei "0 won". Saldo luetaan samalta sivulta kuin
    // osio, joten ottelujen lukumäärä on tavallisesti tiedossa saldon kanssa.
    val versusCount = sectionCount(sections, page.versusPath)
    val versusTitle = when {
        versus != null && versusCount != null ->
            stringResource(R.string.page_versus_you_record_counted, versusCount, versus.won, versus.lost)
        versus != null -> stringResource(R.string.page_versus_you_record, versus.won, versus.lost)
        versusCount != null -> stringResource(R.string.page_versus_you_counted, versusCount)
        else -> stringResource(R.string.page_versus_you)
    }
    // Profiilin omat ottelulistat taittuvat kuten osiot (Tommin tilaus 2.11.2026). Auki
    // oletuksena, koska ne ovat sivun pääsisältö. Taitto muistetaan laitteella 12.11.2026
    // alkaen (Tommin tilaus) ja koskee kaikkia profiileja, kuten Loungen otsikot.
    var folds by remember(profileFolds) { mutableStateOf(profileFolds.get()) }
    val activeFolded = folds.activeFolded
    val finishedFolded = folds.finishedFolded
    val saveFolds: (ProfileFolds) -> Unit = { folds = it; profileFolds.save(it) }
    // Avoimet osiot polkuina; lista eikä joukko, koska lista on valmiiksi tallennettava.
    var openSections by rememberSaveable(page.player.name) { mutableStateOf(listOf<String>()) }
    val toggle: (String) -> Unit = { path ->
        if (path in openSections) {
            openSections = openSections - path
        } else {
            openSections = openSections + path
            onOpenSection(path)
        }
    }
    // Päivitys tyhjentää haetut osiot, ja auki jäänyt osio haetaan silloin uudelleen.
    LaunchedEffect(openSections, sections) {
        openSections.filter { sections[it] == null }.forEach(onOpenSection)
    }
    // Arkistoitu keskustelu tämän pelaajan kanssa (Tommin tilaus 2.11.2026). Sama reitti kuin
    // nimen pitkän painalluksen valikossa, ja linkki näkyy vain kun keskustelu on olemassa.
    val playerMenu = LocalPlayerMenu.current
    val savedMessages = page.player.name
        .takeIf { name -> playerMenu?.archived?.contains(name) == true }
        ?.let { name -> stringResource(R.string.player_menu_messages, name) to name }

    page.ignoreForm?.let { form ->
        if (confirmingIgnore) {
            IgnoreConfirmDialog(
                form = form,
                onConfirm = {
                    confirmingIgnore = false
                    onIgnore()
                },
                onDismiss = { confirmingIgnore = false },
            )
        }
    }
    page.inviteForm?.let { form ->
        confirmingInvite?.let { choice ->
            InviteConfirmDialog(
                form = form,
                player = page.player.displayName,
                choice = choice,
                onConfirm = {
                    confirmingInvite = null
                    onInvite(choice)
                },
                onDismiss = { confirmingInvite = null },
            )
        }
    }

    DgLazyColumn(modifier = Modifier.fillMaxSize()) {
        item {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                SelectionContainer {
                    Text(
                        text = listOfNotNull(
                            page.ratingText?.let { stringResource(R.string.players_rating, it) },
                            page.experienceText?.let {
                                stringResource(R.string.players_experience, it)
                            },
                        ).joinToString(", "),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
        }
        savedMessages?.let { (text, name) ->
            item { LinkRow(text) { playerMenu?.openConversation?.invoke(name) } }
        }
        // Viestilomake on vain toisen pelaajan profiililla; omalta se puuttuu sivulta
        // itseltään, joten ehto on lomakkeen olemassaolo eikä päättely siitä kenen sivu on.
        //
        // Paikka on rivistön yläpuolella eikä sen alla. Kuvaus lupasi alusta asti "lähellä
        // yläreunaa", mutta rivistön pituus on pelaajan oma valinta (Real Name, Location,
        // E-mail, Comment), joten lupaus piti vain lyhyillä profiileilla.
        // Sivun omat teot näyttävät napeilta, ja ehto luetaan lähteestä eikä sijainnista
        // (`docs/UI.md`, `Skip Game` muistutusten joukossa). Ne ovat lähetyksiä sivustolle,
        // kun taas naapuririvit ovat pelkkää porautumista, joten `LinkRow` antoi
        // peruuttamattomalle teolle saman ulkoasun kuin navigoinnille. Tommin havainto
        // laitteelta 29.8.2026: sen löytäminen vei hetken, eikä se ollut nappi.
        //
        // Kolme nappia samalla rivillä 3.9.2026 alkaen: viesti, kutsu ja sivuutus. Kaksi
        // jälkimmäistä olivat ulkona rajauksena 27.8.2026 alkaen, ja rajaus purettiin Tommin
        // tilauksesta. Sivuutuksen teksti on sivun oma, koska vain se kertoo suunnan.
        if (page.messageForm != null || page.inviteForm != null || page.ignoreForm != null) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (page.messageForm != null && !composerOpen) {
                        OutlinedButton(onClick = { composerOpen = true }, enabled = !actionBusy) {
                            Text(stringResource(R.string.page_message_open))
                        }
                    }
                    if (page.inviteForm != null && !inviteOpen) {
                        OutlinedButton(onClick = { inviteOpen = true }, enabled = !actionBusy) {
                            Text(stringResource(R.string.page_invite_open))
                        }
                    }
                    page.ignoreForm?.let { form ->
                        OutlinedButton(onClick = { confirmingIgnore = true }, enabled = !actionBusy) {
                            Text(form.label)
                        }
                    }
                }
            }
        }
        page.messageForm?.let { form ->
            if (composerOpen) {
                item {
                    MessageComposer(
                        recipient = page.player.name,
                        maxLength = form.maxLength,
                        draft = draft,
                        send = send,
                        onDraftChange = onDraftChange,
                        onSend = onSend,
                        phrases = phrases,
                        onAddPhrase = onAddPhrase,
                        onRemovePhrase = onRemovePhrase,
                    )
                }
            }
        }
        page.inviteForm?.let { form ->
            if (inviteOpen) {
                item {
                    InviteComposer(
                        form = form,
                        player = page.player.displayName,
                        enabled = !actionBusy,
                        onSend = { confirmingInvite = it },
                    )
                }
            }
        }
        // Teon lopputulos lomakkeiden alla eikä nappirivin alla (Tommin päätös 14.9.2026,
        // kaikki lomakkeet: ilmoitus napin alle). Kutsulomakkeen `Send` on lomakkeen
        // pohjalla, ja sen yllä piirretty lause olisi jäänyt lomakkeen taakse. Sivuutuksella
        // lomaketta ei ole, jolloin tämä on suoraan nappirivin alla kuten ennenkin.
        actionNote?.let { text ->
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SelectionContainer(modifier = Modifier.weight(1f)) {
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (!actionBusy) {
                        TextButton(onClick = onDismissAction) {
                            Text(stringResource(R.string.page_action_dismiss))
                        }
                    }
                }
            }
        }
        items(page.fields, contentType = { DgStripedRow }) { field ->
            SelectionContainer {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = field.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    // Kenttien sisältö on pelaajan itsensä kirjoittamaa ja voi olla mitä
                    // tahansa, myös linkkejä. Ruutu näyttää sen tekstinä eikä avaa mitään.
                    Text(text = field.text, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        // Pelaajien kartta tämän pelaajan kohdalle (Tommin valinta 9.10.2026). Kenttien alla
        // eli Commentin alla, kun pelaaja on kirjoittanut sen (Tommin tilaus 2.11.2026):
        // Comment on sivulla aina viimeinen kenttä. Linkki on aina, koska kartan nimilista
        // haetaan vasta painalluksesta: App Help lupaa ettei sovellus lue mitään avaamatonta.
        // Kartalta puuttuvasta kertoo ikkuna ennen karttaa.
        item { LinkRow(stringResource(R.string.players_map_label), openMap) }
        item { HorizontalDivider() }
        // Sisäiset linkit avautuvat paikalleen otsikkona (Tommin tilaus 2.11.2026), Loungen
        // +/−-otsikolla ja lukumäärällä kun osio on haettu. Napit
        // (Message, Invite, Ignore) pysyvät ennallaan, ja kartta on kenttien alla.
        page.activeTournamentsPath?.let { path ->
            expandableSection(
                path = path,
                title = activeTournamentsTitle,
                open = path in openSections,
                onToggle = { toggle(path) },
                state = sections[path],
                onOpenSection = onOpenSection,
                onOpenPath = onOpenPath,
                onExport = onExport,
                markCounts = markCounts,
            )
        }
        page.tournamentWinsPath?.let { path ->
            expandableSection(
                path = path,
                title = tournamentWinsTitle,
                open = path in openSections,
                onToggle = { toggle(path) },
                state = sections[path],
                onOpenSection = onOpenSection,
                onOpenPath = onOpenPath,
                onExport = onExport,
                markCounts = markCounts,
            )
        }
        // Pelilista näytetään vain kun taulukot puuttuvat, eli toisen pelaajan
        // parametrittomalla profiililla. Omalla profiililla ottelut ovat jo alla, ja
        // osio tarjoaisi saman sisällön toiseen kertaan eri järjestyksessä.
        if (page.activeMatches.isEmpty() && page.finishedMatches.isEmpty()) {
            page.gamesPath?.let { path ->
                expandableSection(
                    path = path,
                    title = showGamesTitle,
                    open = path in openSections,
                    onToggle = { toggle(path) },
                    state = sections[path],
                    onOpenSection = onOpenSection,
                    onOpenPath = onOpenPath,
                    onExport = onExport,
                    markCounts = markCounts,
                )
            }
        }
        page.versusPath?.let { path ->
            expandableSection(
                path = path,
                title = versusTitle,
                open = path in openSections,
                onToggle = { toggle(path) },
                state = sections[path],
                onOpenSection = onOpenSection,
                onOpenPath = onOpenPath,
                onExport = onExport,
                markCounts = markCounts,
            )
        }
        if (page.activeMatches.isNotEmpty()) {
            item {
                FoldHeading(
                    text = stringResource(R.string.page_active_matches, page.activeMatches.size),
                    folded = activeFolded,
                    onToggle = { saveFolds(folds.copy(activeFolded = !activeFolded)) },
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
            if (!activeFolded) {
                items(page.activeMatches, contentType = { DgStripedRow }) { match -> MatchRow(match, onOpenPath) }
            }
        }
        // Otsikko ja painikkeet näkyvät myös tyhjällä listalla, kun polussa on päiväraja:
        // muuten liian lyhyt raja jättäisi ruudun ilman tietä takaisin pidempään.
        if (page.finishedMatches.isNotEmpty() || finishedDays != null) {
            item {
                FoldHeading(
                    text = stringResource(R.string.page_finished_matches, page.finishedMatches.size),
                    folded = finishedFolded,
                    onToggle = { saveFolds(folds.copy(finishedFolded = !finishedFolded)) },
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
            finishedDays?.takeIf { !finishedFolded }?.let { days ->
                item { FinishedDaysRow(days, onFinishedDays) }
                if (page.finishedMatches.isEmpty()) {
                    item {
                        SelectionContainer {
                            Text(
                                text = if (days > 0) {
                                    stringResource(R.string.page_finished_none, days)
                                } else {
                                    stringResource(R.string.page_finished_none_all)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
            // Haun tila yhtenä rivinä otsikon alla, vain kun jotain on tekeillä tai meni
            // pieleen. Onnistuminen ei näy tässä vaan jakovalikkona.
            exportNote?.let { text ->
                item {
                    SelectionContainer {
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        )
                    }
                }
            }
            // Uusin ensin (Tommin valinta 31.10.2026). Sivu järjestää ottelunumeron mukaan
            // nousevasti, eli vanhin aloitettu ensin; numero ei kerro päättymisjärjestystä,
            // joten tämä on aloitusjärjestys käännettynä eikä päättymispäivä.
            if (!finishedFolded) {
                items(newestFirst(page.finishedMatches), contentType = { DgStripedRow }) { match ->
                    MatchRow(match, onOpenPath, onExport, marked = markCounts[match.id] ?: 0)
                }
            }
        }
        if (page.activeMatches.isEmpty() && page.finishedMatches.isEmpty() &&
            page.gamesPath == null && finishedDays == null
        ) {
            // Toisen pelaajan parametriton profiili ei kanna ottelutaulukoita (mitattu
            // 27.8.2026), mutta tavallisesti sillä on lajittelulinkki joka kantaa ne;
            // tämä varateksti näkyy vain kun sitäkään ei ole. Tyhjä sanotaan ääneen.
            item {
                SelectionContainer {
                    Text(
                        text = stringResource(R.string.page_no_matches),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        }
    }
}

/**
 * Haetun osion rivimäärä otsikkoon, tai null kun osiota ei ole vielä haettu. Profiilisivun
 * osiossa luetaan ottelut (käynnissä ja päättyneet), turnaussivun osiossa turnausrivit.
 */
internal fun sectionCount(sections: Map<String, SectionUiState>, path: String?): Int? {
    val loaded = path?.let { sections[it] } as? SectionUiState.Loaded ?: return null
    return when (val content = loaded.content) {
        is PageContent.Profile -> content.page.activeMatches.size + content.page.finishedMatches.size
        is PageContent.Tournaments -> content.page.rows.size
        else -> null
    }
}

/** Päättyneet suurimmasta ottelunumerosta pienimpään, ks. kutsupaikan kommentti. */
internal fun newestFirst(matches: List<Match>): List<Match> =
    matches.sortedByDescending { it.id.value.toLongOrNull() ?: Long.MIN_VALUE }

/**
 * Päättyneiden päiväraja painikkeina otsikon alla (Pascalin toive, Tommin valinta A
 * 31.10.2026). Sama muoto kuin Top Pagen *Sort by* -rivi: selite ja valintasirut.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FinishedDaysRow(days: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.page_finished_last),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        // Muistettu luku joka ei ole painikkeissa (vanha valinta tai sivun oma) näkyy
        // omana valittuna painikkeenaan, ettei mikään painike väitä olevansa voimassa.
        // ALL ja SITE eivät ole päivälukuja: ALL on oma painikkeensa ja SITE ei valitse mitään.
        (FinishedDays.CHOICES + days).filter { it > 0 }.distinct().sorted().forEach { choice ->
            FilterChip(
                selected = choice == days,
                onClick = { onSelect(choice) },
                label = { Text(choice.toString(), maxLines = 1) },
            )
        }
        Text(
            text = stringResource(R.string.page_finished_days),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FilterChip(
            selected = days == FinishedDays.ALL,
            onClick = { onSelect(FinishedDays.ALL) },
            label = { Text(stringResource(R.string.page_finished_all), maxLines = 1) },
        )
    }
}

/**
 * Ottelurivi profiililla. Tapahtumasta porautuu turnaussivulle ja vastustajasta profiiliin,
 * eli molemmat ovat sivun omia linkkejä; rivi itse ei avaa lautaa, koska tämä ruutu voi
 * olla myös toisen pelaajan profiili.
 */
@Composable
private fun MatchRow(
    match: Match,
    onOpenPath: (String) -> Unit,
    onExport: ((Match, ExportFormat) -> Unit)? = null,
    /** Ottelun merkityt asemat tällä laitteella, ks. [PageViewModel.markCounts]. */
    marked: Int = 0,
) {
    val shares = onExport != null && match.exportPath != null
    val review = match.reviewPath
    // Rivin napit ovat oikeassa laidassa pystysuunnassa koko rivin keskellä (Tommin valinta
    // 8.11.2026), kuten turnausrivien `Active Game`. Vastustajan rivillä ne kasvattivat sen
    // napin kosketusalueen korkuiseksi.
    //
    // **Kapealla ruudulla Share-napit tekstin alle** (Tommin valinta 8.11.2026, Pixel 8a
    // `raakasivut/kuori-8-11-rivinapit/22-pixel-finished.png`): kolme pilleriä vievät noin
    // 300 dp, ja 411 dp:n ruudulla ottelun nimi ja vastustaja katkesivat 3–4 riville. Raja
    // [STACKED_ROW_BELOW] on se leveys, jolla tekstille jää vähintään puolet rivistä.
    val text: @Composable (Modifier) -> Unit = { modifier ->
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            val profilePath = match.opponent.profilePath
            val eventPath = match.eventPath
            Text(
                text = match.eventName.ifEmpty { stringResource(R.string.page_no_event) },
                style = MaterialTheme.typography.bodyLarge,
                color = tournamentRarityColor(match.eventId, match.eventName, roundsFromText(match.round))
                    ?: Color.Unspecified,
                modifier = if (eventPath != null) {
                    Modifier.clickable { onOpenPath(eventPath) }
                } else {
                    Modifier
                },
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Pitkä painallus vastustajan nimellä avaa pelaajavalikon (`PlayerMenu.kt`).
                PlayerMenuBox(
                    name = match.opponent.name,
                    profilePath = profilePath,
                    eventPath = eventPath,
                    onClick = profilePath?.let { path -> { onOpenPath(path) } },
                    modifier = Modifier.weight(1f, fill = false),
                ) {
                Text(
                    text = textWithPlayerColor(
                        listOfNotNull(
                            match.opponent.name?.takeIf { it.isNotEmpty() },
                            match.round?.let { stringResource(R.string.page_round, it) },
                            match.matchLength?.let { stringResource(R.string.lounge_length_label, it) },
                        ).joinToString(", "),
                        match.opponent.name,
                        match.opponent.userId,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                }
            }
            // Merkityt asemat kulkevat vain `.sgf`:ssä, joten rivi kertoo niistä ennen jakoa
            // (Tommin pyyntö ja valinta A 31.10.2026). Ilman merkintöjä rivi on ennallaan.
            if (onExport != null && match.exportPath != null && marked > 0) {
                Text(
                    text = pluralStringResource(R.plurals.page_finished_marked, marked, marked),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
    val buttons: @Composable (Modifier) -> Unit = { modifier ->
        // Vain päättyneillä, koska vain niillä on sivun oma `Export`-linkki
        // (`docs/KOHDE.md`). Ehto luetaan rivistä eikä listasta, kuten muutkin rivin
        // teot. Ei omalla rivillään (Tommin pyyntö 3.9.2026), koska se kasvatti riviä.
        //
        // **Napit eivätkä linkit** (Tommin valinta 27.9.2026, *"pelkkiä linkkejä
        // paremmin toimisi share-napit"*, tekstit `Share .mat` ja `Share .sgf`). Jako on
        // teko eikä porautuminen ja nappi sanoo sen muodollaan. Matala nappi, jotta
        // rivi ei kasva kahden tekstirivin korkeutta enempää.
        //
        // Napit ovat yksi ryhmä, jotta `SpaceBetween` jakaa tilan kahden eikä kolmen
        // lapsen kesken: kolmella `.mat` jäi leveällä ruudulla tekstin ja `.sgf`:n
        // puoliväliin ja sen paikka vaihteli rivin tekstin pituuden mukaan (Tommin
        // havainto 27.9.2026). Ryhmä tasautuu oikeaan reunaan, joten napit ovat samassa
        // sarakkeessa joka rivillä.
        //
        // **`Review` samaan ryhmään** (Tommin valinta 8.11.2026, `docs/UI.md` › *Rivin
        // teot ääriviivapillereinä*): sivun oma `/bg/game/`-linkki, käynnissä olevilla
        // yksin ja päättyneillä Share-nappien perässä.
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (shares && onExport != null) {
                ShareButton(stringResource(R.string.page_export_share)) { onExport(match, ExportFormat.MAT) }
                // Toinen tiedosto samasta hausta: `.sgf`, jossa merkityt asemat kulkevat
                // mukana GNU Backgammoniin ja BGBlitziin (Tommin päätös 15.9.2026,
                // `SgfExport`). Kaksi nappia eikä valintaa, koska kumpikin on yksi napautus
                // ja vastaanottaja valitaan vasta jakovalikossa.
                ShareButton(stringResource(R.string.page_export_share_sgf)) { onExport(match, ExportFormat.SGF) }
            }
            review?.let { path ->
                RowPillButton(stringResource(R.string.top_review), { onOpenPath(path) })
            }
        }
    }
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val stacked = shares && maxWidth < STACKED_ROW_BELOW
        val padded = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
        when {
            stacked -> Column(modifier = padded) {
                text(Modifier.fillMaxWidth())
                buttons(Modifier.padding(top = 4.dp))
            }
            else -> Row(modifier = padded, verticalAlignment = Alignment.CenterVertically) {
                text(Modifier.weight(1f))
                if (shares || review != null) buttons(Modifier.padding(start = 12.dp))
            }
        }
    }
}

/** Leveys jota kapeampi päättyneen ottelun rivi siirtää napit tekstin alle, ks. [MatchRow]. */
private val STACKED_ROW_BELOW = 600.dp

/** Päättyneen ottelun jakonappi: matala, jotta rivi ei kasva, ks. [MatchRow]. */
@Composable
private fun ShareButton(label: String, onClick: () -> Unit) = RowPillButton(label, onClick)

/** Viennin tila sanoina, tai null kun mitään ei ole sanottavana. */
@Composable
internal fun exportText(export: ExportUiState): String? = when (export) {
    ExportUiState.Idle -> null
    ExportUiState.NotFinished -> stringResource(R.string.marks_share_not_finished)
    ExportUiState.NotListed -> stringResource(R.string.marks_share_not_listed)
    ExportUiState.Fetching -> stringResource(R.string.page_export_fetching)
    is ExportUiState.Ready -> null
    ExportUiState.NotAnExport -> stringResource(R.string.page_export_not_a_file)
    ExportUiState.NotConvertible -> stringResource(R.string.page_export_not_convertible)
    ExportUiState.SetupPosition -> stringResource(R.string.page_export_setup_position)
    ExportUiState.DoubleRepeat -> stringResource(R.string.page_export_double_repeat)
    is ExportUiState.Failed -> export.reason.text()
    ExportUiState.SessionExpired -> stringResource(R.string.error_auth)
}

/** Ruudukon reunapehmuste, jonka kierrospalkki ja `Find me` laskevat mukaan sarakkeen paikkaan. */
private val BRACKET_PAD_H = 16.dp
private val BRACKET_PAD_V = 8.dp

/** Kierrosotsikon arvioitu korkeus pehmusteineen, jolla `Find me` keskittää solun. */
private val BRACKET_HEADER = 24.dp

/** Pienin zoom: 512 pelaajan kaavio (18 432 dp) mahtuu silloin tabletin korkeuteen. */
private const val BRACKET_MIN_SCALE = 0.05f

/** Yhden zoomipainalluksen kerroin. Täydestä koosta pienimpään on kahdeksan painallusta. */
private const val BRACKET_ZOOM_STEP = 1.5f

/**
 * Turnaussivu: ilmoittautuneet, säännöt ja kaavio, ja kaavion alla kiinteä kierrospalkki.
 *
 * **Suunnistus kaaviossa (Tommi 8.11.2026, *"turnauskaaviosivu kaipaa jotain jotta
 * hahmottaisi paremmin missä mennään"*).** Iso kaavio vierii tuhansia dp:itä alas, ja
 * kierrosten nimet jäivät sen yläreunaan. Tommi kokeili laitteella kolmea vaihtoehtoa
 * (kiinnitetty kierrospalkki, nipistyszoomi ja hyppynapit `Find me` mukaan lukien) ja valitsi
 * yhdistelmän: palkki ja zoomi, ja palkin päähän `Find me`. Hyppynapit jäivät pois.
 *
 * **Zoomi on napit eikä nipistys (Tommin päätös 2.12.2026).** Nipistys toimi vain hitaasti
 * ja kun sormia ei liikuttanut heti: ensimmäinen sormi ehti aloittaa vierityksen ennen toista,
 * ja vieritys rajattiin edellisen kuvan mittoihin (laitemittaus 2.12.2026, siirrosta toteutui
 * 13–65 %). Korjausyrityksen jälkeen Tommi valitsi napit `−` ja `+` kaavion päälle oikeaan
 * alakulmaan, ja nipistys poistettiin. Painallus muuttaa kokoa [BRACKET_ZOOM_STEP]-kertaisesti
 * ja näkyvän kaavion keskikohta pysyy paikallaan.
 */
@Composable
private fun EventContent(page: EventPage, selfName: String?, onOpenPath: (String) -> Unit) {
    val hasBracket = page.rows > 0 && page.rounds.isNotEmpty()
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val hScroll = rememberScrollState()
    var scale by rememberSaveable { mutableStateOf(1f) }
    var viewportWidth by remember { mutableStateOf(0) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val density = androidx.compose.ui.platform.LocalDensity.current
    // Kaavion paikka luettelossa: ilmoittautuneet ja sääntökohdat ovat sen edellä.
    val bracketIndex = (if (page.registered != null) 1 else 0) + page.conditions.size
    val columnPx = with(density) { BRACKET_COLUMN.toPx() }
    val padPx = with(density) { BRACKET_PAD_H.toPx() }
    val selfCell = remember(page, selfName) { latestSelfCell(page, selfName) }

    val anchor = remember { ZoomAnchor() }

    // Ankkuripiste pysyy paikallaan: sisällön piste siirtyy suhteessa, joten vieritys
    // siirtyy saman verran. Vierityksiä ei siirretä heti, koska vieritystila rajaa siirron
    // edellisen kuvan mittoihin: lähennettäessä kaavio on jo kasvanut mutta raja ei, ja siirto
    // leikkautui (nipistyksen laitemittaus 2.12.2026). Tavoite kirjataan ja asetetaan vasta kun
    // uusi koko on mitattu: vaaka kaavion asettelussa ([ZoomAnchor.h]), pysty luettelon
    // seuraavassa mittauksessa (`requestScrollToItem`).
    val zoomBy: (Float) -> Unit = { factor ->
        val target = scale * factor
        // Kerrannaiset eivät osu täsmälleen ykköseen, joten lähes täysi koko pyöristyy siihen.
        val next = (if (target > 0.98f) 1f else target).coerceIn(BRACKET_MIN_SCALE, 1f)
        val ratio = next / scale
        if (ratio != 1f) {
            // Ankkuri on kaavion näkyvän osan keskikohta eikä ruudun. Loitonnettu kaavio on
            // ruutua kapeampi ja matalampi, ja ruudun keskikohta osui silloin tyhjään: lähennys
            // valui kohti sitä, oikealle ja alas (tabletilla 2.12.2026, kolme painallusta vei
            // kierroksille 4–7).
            val info = listState.layoutInfo
            val centreX = (anchor.visibleWidth.takeIf { it > 0 } ?: viewportWidth) / 2f
            scale = next
            val h = anchor.h ?: hScroll.value.toFloat()
            anchor.h = ((h + centreX) * ratio - centreX).coerceAtLeast(0f)
            // Pystysuunnassa piste luetaan kaavion omasta yläreunasta, ja kun kaavio ei ole
            // näkyvissä, pystyvieritys jää ennalleen.
            info.visibleItemsInfo.firstOrNull { it.index == bracketIndex }?.let { item ->
                val top = item.offset.toFloat()
                val bottom = (item.offset + item.size).toFloat()
                val centreY = (maxOf(top, 0f) + minOf(bottom, info.viewportSize.height.toFloat())) / 2f
                listState.requestItemTop(bracketIndex, centreY - (centreY - top) * ratio, info)
            }
        }
    }

    val findMe: (() -> Unit)? = selfCell?.let { (index, entry) ->
        {
            val s = scale
            val left = (padPx + index * columnPx) * s
            val targetX = left + columnPx * s / 2 - viewportWidth / 2f
            val span = page.rounds[index].span
            val rowPx = with(density) { BRACKET_ROW.toPx() }
            val headerPx = with(density) { (BRACKET_PAD_V + BRACKET_HEADER).toPx() }
            val centreY = (headerPx + rowPx * (entry.top + span / 2f)) * s
            val viewport = listState.layoutInfo.viewportSize.height
            scope.launch { hScroll.animateScrollTo(targetX.toInt().coerceAtLeast(0)) }
            scope.launch {
                listState.animateScrollToItem(bracketIndex, (centreY - viewport / 2f).toInt().coerceAtLeast(0))
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.weight(1f)) {
            DgLazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { viewportWidth = it.width },
                state = listState,
            ) {
                // Ilmoittautuneiden määrä sivun omasta rivistä, vain kun sivulla on sellainen
                // (Michael R 19.10.2026). Sääntökohtien yläpuolella, koska se on se luku jonka perään
                // kysytään ennen kuin ilmoittaudutaan.
                page.registered?.let { count ->
                    item {
                        SelectionContainer {
                            Text(
                                text = page.invited?.let { stringResource(R.string.page_registered_of_invited, count, it) }
                                    ?: pluralStringResource(R.plurals.page_registered_players, count, count),
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
                items(page.conditions, contentType = { DgStripedRow }) { condition ->
                    SelectionContainer {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = condition.heading,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(text = condition.text, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                if (!hasBracket) {
                    item {
                        SelectionContainer {
                            Text(
                                text = stringResource(R.string.page_no_brackets),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }
                } else {
                    item {
                        BracketGrid(
                            page = page,
                            selfName = selfName,
                            onOpenPath = onOpenPath,
                            hScroll = hScroll,
                            scale = { scale },
                            anchor = anchor,
                        )
                    }
                }
                item {
                    SelectionContainer {
                        Text(
                            text = stringResource(R.string.page_bracket_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            }
            if (hasBracket) {
                BracketZoomButtons(
                    scale = scale,
                    onZoomIn = { zoomBy(BRACKET_ZOOM_STEP) },
                    onZoomOut = { zoomBy(1f / BRACKET_ZOOM_STEP) },
                    modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp),
                )
            }
        }
        if (hasBracket) {
            HorizontalDivider()
            Row(verticalAlignment = Alignment.CenterVertically) {
                RoundBar(
                    page = page,
                    hScroll = hScroll,
                    columnPx = columnPx,
                    padPx = padPx,
                    scale = { scale },
                    modifier = Modifier.weight(1f),
                )
                if (findMe != null) {
                    TextButton(onClick = findMe, modifier = Modifier.padding(end = 8.dp)) {
                        Text(stringResource(R.string.page_bracket_find_me))
                    }
                }
            }
        }
    }
}

/**
 * Oman tunnuksen myöhäisin solu: se kierros johon asti oma reitti on edennyt. Null kun
 * tunnusta ei tiedetä tai sitä ei ole kaaviossa, ja silloin `Find me` puuttuu palkista.
 */
private fun latestSelfCell(page: EventPage, selfName: String?): Pair<Int, EventEntry>? {
    if (selfName == null) return null
    for (index in page.rounds.indices.reversed()) {
        val entry = page.rounds[index].entries.firstOrNull { it.label.equals(selfName, ignoreCase = true) }
        if (entry != null) return index to entry
    }
    return null
}

/**
 * Kierrosten nimet ruudun alareunassa, kukin oman sarakkeensa kohdalla. Palkki liikkuu vaakaan
 * kaavion mukana ja kutistuu zoomin mukana, joten pystyyn vieritetty kaavio kertoo yhä mikä
 * sarake on mikin kierros. Kapeaan sarakkeeseen nimi lyhenee numeroksi (`R4`) ja aivan
 * kapeaan se jää pois. Paikka luetaan vierityksestä asettelussa eikä koostossa, jotta
 * vieritys ei koosta palkkia joka kuvalle uudelleen.
 */
@Composable
private fun RoundBar(
    page: EventPage,
    hScroll: androidx.compose.foundation.ScrollState,
    columnPx: Float,
    padPx: Float,
    scale: () -> Float,
    modifier: Modifier = Modifier,
) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    val gapPx = with(density) { BRACKET_GAP.toPx() }
    val s = scale()
    val labelWidth = (BRACKET_COLUMN - BRACKET_GAP) * s
    Box(
        modifier = modifier
            .height(40.dp)
            .clipToBounds(),
    ) {
        if (labelWidth >= 20.dp) {
            page.rounds.forEachIndexed { index, round ->
                Text(
                    text = if (labelWidth >= 72.dp) round.title else shortRoundTitle(round.title),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset {
                            val start = (padPx + index * columnPx + (if (index > 0) gapPx else 0f)) * scale()
                            androidx.compose.ui.unit.IntOffset((start - hScroll.value).toInt(), 0)
                        }
                        .width(labelWidth),
                )
            }
        }
    }
}

/** `Round 4` lyhenee muotoon `R4`; muu otsikko (`Winner`) alkukirjaimeksi. */
internal fun shortRoundTitle(title: String): String {
    val number = Regex("""\d+""").find(title)?.value
    return if (number != null) "R$number" else title.take(1)
}

/**
 * Mittaa sisällön täydessä koossa ja ilmoittaa sen [scale]-kertaisena; piirto skaalataan
 * kerroksessa vasemmasta yläkulmasta. Skaala luetaan asettelussa, joten nipistys ei koosta
 * tuhatta solua uudelleen joka kuvalla.
 */
private fun Modifier.scaledContent(scale: () -> Float): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(
        constraints.copy(maxWidth = Constraints.Infinity, maxHeight = Constraints.Infinity),
    )
    val s = scale()
    layout((placeable.width * s).roundToInt(), (placeable.height * s).roundToInt()) {
        placeable.placeWithLayer(0, 0) {
            scaleX = s
            scaleY = s
            transformOrigin = TransformOrigin(0f, 0f)
        }
    }
}

/**
 * Zoomin napit kaavion päällä oikeassa alakulmassa (Tommin valinta 2.12.2026 kolmesta
 * paikasta: kierrospalkki, kelluvat napit, yläpalkki). `+` on ylempänä, koska se suurentaa.
 * Nappi himmenee rajalla: `+` täydessä koossa ja `−` pienimmässä. Nappien nimet ovat
 * ruudunlukijalle sanoina, koska merkki `−` luetaan eri tavoin eri moottoreilla.
 */
@Composable
private fun BracketZoomButtons(
    scale: Float,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val zoomIn = stringResource(R.string.page_bracket_zoom_in)
    val zoomOut = stringResource(R.string.page_bracket_zoom_out)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        androidx.compose.material3.FilledTonalIconButton(
            onClick = onZoomIn,
            enabled = scale < 1f,
            modifier = Modifier.size(48.dp).semantics { contentDescription = zoomIn },
        ) {
            Text("+", style = MaterialTheme.typography.titleLarge)
        }
        androidx.compose.material3.FilledTonalIconButton(
            onClick = onZoomOut,
            enabled = scale > BRACKET_MIN_SCALE,
            modifier = Modifier.size(48.dp).semantics { contentDescription = zoomOut },
        ) {
            Text("−", style = MaterialTheme.typography.titleLarge)
        }
    }
}

/**
 * Zoomin vaakatavoite, joka odottaa uuden koon mittausta. Tila, jotta sen kirjaus herättää
 * kaavion asettelun silloinkin kun kaavion ulkomitat eivät muutu (leveä kaavio täyttää ruudun
 * leveyden kaikilla zoomeilla).
 */
private class ZoomAnchor {
    var h by mutableStateOf<Float?>(null)

    /** Kaavion näkyvä leveys viime asettelusta: ruudun leveys, tai kaavion jos se on kapeampi. */
    var visibleWidth = 0
}

/**
 * Vierittää luettelon niin, että rivin [index] yläreuna on [top] pikseliä ruudun yläreunasta,
 * seuraavassa mittauksessa eikä heti. Positiivinen [top] tarkoittaa että rivin yläpuolella
 * näkyy aiempia rivejä; niiden korkeudet luetaan nykyisestä asettelusta [info], koska zoomi
 * ei muuta niitä. Kun yläpuolella ei ole tarpeeksi rivejä, luettelo jää alkuunsa.
 */
private fun androidx.compose.foundation.lazy.LazyListState.requestItemTop(
    index: Int,
    top: Float,
    info: androidx.compose.foundation.lazy.LazyListLayoutInfo,
) {
    if (top <= 0f) {
        requestScrollToItem(index, (-top).roundToInt())
        return
    }
    val sizes = info.visibleItemsInfo.associate { it.index to it.size }
    var remaining = top
    var at = index
    while (at > 0) {
        val size = sizes[at - 1] ?: break
        at--
        remaining -= size + info.mainAxisItemSpacing
        if (remaining <= 0f) {
            requestScrollToItem(at, (-remaining).roundToInt())
            return
        }
    }
    requestScrollToItem(at, 0)
}

/** Kaavion ruudukon yksi rivi: ensimmäisen kierroksen solun korkeus. */
private val BRACKET_ROW = 36.dp

/** Yhden kierrossarakkeen leveys liitosviivoineen. */
private val BRACKET_COLUMN = 172.dp

/** Sarakkeen reunassa oleva kaista jossa liitosviivat kulkevat solusta seuraavaan. */
private val BRACKET_GAP = 14.dp

/**
 * Cup-kaavio sivun omassa muodossa: sarakkeet ovat kierroksia ja solun paikka ja korkeus
 * tulevat sivun `ROWSPAN`eista ([EventEntry.top], [EventRound.span]). Pariutus näkyy
 * viivoista, jotka piirretään ruudukosta eikä merkinnöistä: sarakkeen solu liittyy niihin
 * edellisen sarakkeen paikkoihin joiden rivit se kattaa, olipa paikassa pelaaja tai ei.
 * Tyhjä paikka ensimmäisellä kierroksella on vapaakierros, myöhemmällä tuleva ottelu, ja
 * molemmat näkyvät tyhjänä kuten sivulla.
 *
 * Kaavio ei käänny puhelimen leveyteen, joten se vierii vaakaan; korkeus on rivien
 * määrä kertaa [BRACKET_ROW], ja 64 pelaajan kaavio vierii pystyyn luettelon mukana.
 */
@Composable
private fun BracketGrid(
    page: EventPage,
    selfName: String?,
    onOpenPath: (String) -> Unit,
    hScroll: androidx.compose.foundation.ScrollState = rememberScrollState(),
    scale: () -> Float = { 1f },
    anchor: ZoomAnchor? = null,
) {
    val lineColor = MaterialTheme.colorScheme.outline
    // Myöhempien kierrosten voittajasolu on ottelulinkki eikä kanna käyttäjänumeroa, joten
    // numero luetaan saman nimen pelaajasolusta: väri seuraa pelaajaa koko reitin.
    val userIds = remember(page) {
        page.rounds.flatMap { it.entries }
            .mapNotNull { entry -> entry.userId?.let { entry.label to it } }
            .toMap()
    }
    Row(
        modifier = Modifier
            // Zoomin vaakatavoite asetetaan tässä: vieritys on juuri mitannut sisällön
            // uudessa koossa, joten sen raja on ajan tasalla, ja sijoitus lukee uuden arvon.
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                anchor?.visibleWidth = placeable.width
                anchor?.h?.let { target ->
                    anchor.h = null
                    hScroll.dispatchRawDelta(target - hScroll.value)
                }
                layout(placeable.width, placeable.height) { placeable.place(0, 0) }
            }
            .horizontalScroll(hScroll)
            .scaledContent(scale)
            .padding(horizontal = BRACKET_PAD_H, vertical = BRACKET_PAD_V),
    ) {
        page.rounds.forEachIndexed { index, round ->
            val previousSpan = page.rounds.getOrNull(index - 1)?.span
            val isLast = index == page.rounds.lastIndex
            Column(modifier = Modifier.width(BRACKET_COLUMN)) {
                Text(
                    text = round.title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(
                        start = if (index > 0) BRACKET_GAP else 0.dp,
                        bottom = 4.dp,
                    ),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(BRACKET_ROW * page.rows)
                        .drawBehind {
                            drawBracketLines(
                                rows = page.rows,
                                span = round.span,
                                previousSpan = previousSpan,
                                isLast = isLast,
                                color = lineColor,
                            )
                        },
                ) {
                    round.entries.forEach { entry ->
                        BracketCell(
                            entry = entry,
                            // Tunnus verrataan kirjainkoosta piittaamatta: sivu näyttää
                            // nimen omassa asussaan, kirjautumislomake hyväksyy minkä vain.
                            isSelf = selfName != null && entry.label.equals(selfName, ignoreCase = true),
                            userId = entry.userId ?: userIds[entry.label],
                            onOpenPath = onOpenPath,
                            modifier = Modifier
                                .offset(y = BRACKET_ROW * entry.top)
                                .height(BRACKET_ROW * round.span)
                                .fillMaxWidth()
                                .padding(
                                    start = if (index > 0) BRACKET_GAP else 0.dp,
                                    end = if (isLast) 0.dp else BRACKET_GAP,
                                ),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Liitosviivat yhdelle sarakkeelle. Vasemmassa kaistassa pystyviiva yhdistää edellisen
 * sarakkeen paikkojen keskipisteet ja vaakaviiva vie sen tämän sarakkeen soluun; oikeassa
 * kaistassa tynkä jatkaa solun keskeltä seuraavaan sarakkeeseen. Viivat piirretään
 * jokaiselle paikalle, myös tyhjälle, koska ruudukko on sivun oma eikä sovelluksen.
 */
private fun DrawScope.drawBracketLines(
    rows: Int,
    span: Int,
    previousSpan: Int?,
    isLast: Boolean,
    color: Color,
) {
    val rowPx = BRACKET_ROW.toPx()
    val gapPx = BRACKET_GAP.toPx()
    val stroke = 1.dp.toPx()
    val cellPx = rowPx * span
    val slots = rows / span
    for (slot in 0 until slots) {
        val top = slot * cellPx
        val centre = top + cellPx / 2
        if (previousSpan != null && previousSpan in 1 until span) {
            val childPx = rowPx * previousSpan
            val firstCentre = top + childPx / 2
            val lastCentre = top + cellPx - childPx / 2
            drawLine(color, Offset(0f, firstCentre), Offset(0f, lastCentre), stroke)
            drawLine(color, Offset(0f, centre), Offset(gapPx, centre), stroke)
        }
        if (!isLast) {
            drawLine(color, Offset(size.width - gapPx, centre), Offset(size.width, centre), stroke)
        }
    }
}

/**
 * Yksi kaavion solu. Pelaajasolu avaa profiilin, ottelusolu siirtolistan; sivun oma
 * muotoilu säilyy: ratkennut ottelu lihavoituna, kesken oleva kursiivilla. Oma tunnus
 * erottuu reunuksen värillä (primary), jotta oma reitti kaaviossa löytyy yhdellä
 * silmäyksellä (Tommi 3.9.2026). Nimen teksti saa ratingin harvinaisuusvärin, kun pelaajan
 * rating on nähty (Tommi 26.9.2026, sama sääntö kuin laudan kortissa, ks. [ratingTier]);
 * siksi oma korostus siirtyi tekstistä reunukseen. Tuntematon pelaaja jää oletusväriin.
 */
@Composable
private fun BracketCell(
    entry: EventEntry,
    isSelf: Boolean,
    userId: String?,
    onOpenPath: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val target = entry.profilePath ?: entry.matchPath
    val ratingColor = userId?.let(LocalPlayerRating.current)
        ?.let { Rarity.color(ratingTier(it), dgDark()) }
    // Laatikko on korkeintaan kahden rivin korkuinen ja solun keskellä: 512 pelaajan
    // kaaviossa viidennen kierroksen solu on 16 riviä, eikä nimen laatikko saa venyä sen
    // mukana. Liitosviivat osuvat keskelle, joten keskitys pitää ne kiinni laatikossa.
    Box(modifier = modifier.padding(vertical = 2.dp), contentAlignment = Alignment.CenterStart) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = BRACKET_ROW * 2 - 4.dp)
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.extraSmall)
                .border(
                    if (isSelf) 2.dp else 1.dp,
                    if (isSelf) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    MaterialTheme.shapes.extraSmall,
                )
                .then(if (target != null) Modifier.clickable { onOpenPath(target) } else Modifier)
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                text = entry.label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (entry.decided) FontWeight.Bold else null,
                fontStyle = if (entry.inProgress) FontStyle.Italic else null,
                color = when {
                    ratingColor != null -> ratingColor
                    isSelf -> MaterialTheme.colorScheme.primary
                    entry.inProgress -> MaterialTheme.colorScheme.onSurfaceVariant
                    else -> MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Luovutussivu sivun omassa muodossa: rivit valintaruutuineen, sivun oma varmistusruutu
 * sivun omalla tekstillä ja nappi sivun omalla tekstillä. Nappi on käytössä vasta kun
 * jokin rivi on valittu ja varmistusruutu ruksattu, eli samat ehdot jotka sivu itse
 * asettaa selaimessa. Omaa dialogia ei ole: luovutus on sivustolla tavallinen
 * valikkotoiminto (`SUBSTANSSI.md` kohta 36), ja sivun ruutu on se varmistus.
 *
 * Valinta ei säily ruudun uudelleenluonnin yli, ja se on tarkoitus: luovutus on kerran
 * tehtävä teko, ja vanha valinta uudella sivulla olisi väärä lähtökohta.
 */
@Composable
private fun ResignContent(
    page: ResignPage,
    resign: ResignUiState,
    onResign: (Set<MatchId>) -> Unit,
    onDismiss: () -> Unit,
    onOpenPath: (String) -> Unit,
) {
    var selected by remember(page) { mutableStateOf(emptySet<MatchId>()) }
    var confirmed by remember(page) { mutableStateOf(false) }
    val sending = resign is ResignUiState.Sending
    val note = resignText(resign)

    DgLazyColumn(modifier = Modifier.fillMaxSize()) {
        item { PageHeading(stringResource(R.string.page_resign_heading, page.rows.size)) }
        if (page.rows.isEmpty()) {
            item {
                SelectionContainer {
                    Text(
                        text = stringResource(R.string.page_resign_empty),
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        }
        items(page.rows, contentType = { DgStripedRow }) { row ->
            val match = row.match
            val checked = match.id in selected
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !sending) {
                        selected = if (checked) selected - match.id else selected + match.id
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = checked,
                    onCheckedChange = { on -> selected = if (on) selected + match.id else selected - match.id },
                    enabled = !sending,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = match.eventName.ifEmpty { stringResource(R.string.page_no_event) },
                        style = MaterialTheme.typography.bodyLarge,
                        color = tournamentRarityColor(match.eventId, match.eventName, roundsFromText(match.round))
                            ?: Color.Unspecified,
                        modifier = Modifier.fillMaxWidth().rowTouchArea(),
                    )
                    Text(
                        text = textWithPlayerColor(
                            listOfNotNull(
                                match.opponent.name?.takeIf { it.isNotEmpty() },
                                match.round?.let { stringResource(R.string.page_round, it) },
                                match.matchLength?.let { stringResource(R.string.lounge_length_label, it) },
                            ).joinToString(", "),
                            match.opponent.name,
                            match.opponent.userId,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                match.reviewPath?.let { path ->
                    RowPillButton(
                        label = stringResource(R.string.page_resign_review),
                        onClick = { onOpenPath(path) },
                        modifier = Modifier.padding(start = 8.dp),
                        enabled = !sending,
                    )
                }
            }
            HorizontalDivider()
        }
        item {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                page.confirmField?.let {
                    Row(
                        modifier = Modifier.clickable(enabled = !sending) { confirmed = !confirmed },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = confirmed, onCheckedChange = { confirmed = it }, enabled = !sending)
                        Text(page.confirmLabel ?: stringResource(R.string.page_resign_confirm_fallback))
                    }
                }
                Button(
                    onClick = { onResign(selected) },
                    enabled = !sending && confirmed && selected.isNotEmpty() && page.confirmField != null,
                ) {
                    Text(page.submitLabel)
                }
                // Lopputulos napin alla eikä otsikon alla (Tommin päätös 14.9.2026, kaikki
                // lomakkeet). Mitattu luovutuksella `sessio-14-9-luovutus`: rasti ja nappi
                // ovat luettelon pohjalla, ja otsikon alle piirretty `Matches resigned.
                // DailyGammon says: 1 match resigned.` ei ollut ruudulla kertaakaan, koska
                // luettelo oli 29 rivin päässä siitä. Lopputuloksen kertoi vain kadonnut
                // rivi. Ohjeteksti väistyy kun lause on olemassa, koska se lupaa saman
                // asian etukäteen.
                if (note != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SelectionContainer(modifier = Modifier.weight(1f)) {
                            Text(
                                text = note,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (!sending) {
                            TextButton(onClick = onDismiss) { Text(stringResource(R.string.page_action_dismiss)) }
                        }
                    }
                } else {
                    SelectionContainer {
                        Text(
                            text = stringResource(R.string.page_resign_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun resignText(resign: ResignUiState): String? = when (resign) {
    ResignUiState.Idle -> null
    ResignUiState.Sending -> stringResource(R.string.page_action_sending)
    // Sivuston oma lause kun se on olemassa, muuten sovelluksen oma paattely kadonneista
    // riveista. Ks. [ResignUiState.Done]: todisteet ovat eri lahteista eivatka yhta vahvoja.
    is ResignUiState.Done -> resign.notice
        ?.let { stringResource(R.string.page_resign_done_notice, it) }
        ?: stringResource(R.string.page_resign_done, resign.count)
    ResignUiState.Unconfirmed -> stringResource(R.string.page_resign_unconfirmed)
    is ResignUiState.Failed -> resign.reason.text()
    ResignUiState.SessionExpired -> stringResource(R.string.error_auth)
}

@Composable
private fun TournamentsContent(page: PlayerTournaments, onOpenPath: (String) -> Unit) {
    DgLazyColumn(modifier = Modifier.fillMaxSize()) {
        if (page.rows.isEmpty()) {
            item {
                SelectionContainer {
                    Text(
                        text = stringResource(R.string.page_no_tournaments),
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        }
        items(page.rows, contentType = { DgStripedRow }) { row ->
            PlayerTournamentRowView(row, onOpenPath)
            HorizontalDivider()
        }
    }
}

/**
 * Tournament Hall porautumissivuna (3.9.2026 alkaen; oli Loungen segmentti 27.8.–3.9.).
 * Aktiiviset ensin ja päättyneet perässä, molemmat omalla otsakkeellaan.
 *
 * **Järjestys on päinvastainen kuin sivulla**, jolla päättyneet ovat ensin. Aktiiviset
 * ovat se osa jota katsotaan, ja lista on pitkä (2848 riviä mittaushetkellä), joten
 * päättyneiden yli vierittäminen olisi ollut sivun rakenteen toistoa eikä lukemista.
 */
@Composable
private fun HallContent(hall: TournamentHall, onOpenPath: (String) -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        DgLazyColumn(modifier = Modifier.fillMaxWidth().weight(1f)) {
            item { PageHeading(stringResource(R.string.hall_active_heading, hall.active.size)) }
            if (hall.active.isEmpty()) {
                item {
                    SelectionContainer {
                        Text(
                            text = stringResource(R.string.hall_empty),
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            }
            items(hall.active, contentType = { DgStripedRow }) { tournament ->
                HallRow(tournament, onOpenPath)
                HorizontalDivider()
            }
            item { PageHeading(stringResource(R.string.hall_finished_heading, hall.finished.size)) }
            items(hall.finished, contentType = { DgStripedRow }) { tournament ->
                HallRow(tournament, onOpenPath)
                HorizontalDivider()
            }
        }
        SelectionContainer {
            Text(
                text = stringResource(R.string.hall_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun HallRow(tournament: HallTournament, onOpenPath: (String) -> Unit) {
    val path = tournament.eventPath
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (path != null) Modifier.clickable { onOpenPath(path) } else Modifier)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = tournament.name.orEmpty(),
            style = MaterialTheme.typography.bodyLarge,
            color = tournamentRarityColor(tournament.eventId, tournament.name) ?: Color.Unspecified,
        )
        Text(
            text = listOfNotNull(
                tournament.dateText,
                tournament.winner?.name?.let { stringResource(R.string.hall_winner, it) },
            ).joinToString(", "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Pelaajan oman turnauslistan rivi. Jaettu Loungen Tournaments-segmentin kanssa
 * (3.9.2026), joka näyttää saman sivun samoina riveinä.
 *
 * [activeGameText] on käynnissä olevan ottelun kuvaus kun kutsuja tietää siitä enemmän kuin
 * sivu (Matches-välilehden Tournaments 15.9.2026: kierros, vastustaja ja vuoro luettelosta
 * ja ottelumuistista). Sivu itse sanoo vain että peli on, ja profiilin porautumisruudulla
 * se on koko tieto. Kuvaus on ensin ja voitot sen perään, koska kierros on Tommille
 * voittoja merkittävämpi.
 *
 * [showWins] on false kun kuvauksessa on jo kierros (Tommin tilaus 15.9.2026: *"jos näkyy
 * round-tieto, niin wins määrää ei enää tarvita"*). Kutsuja päättää, koska vain se tietää
 * mitä kuvaukseen meni.
 */
@Composable
internal fun PlayerTournamentRowView(
    row: PlayerTournamentRow,
    onOpenPath: (String) -> Unit,
    activeGameText: AnnotatedString? = null,
    showWins: Boolean = true,
    /** Linkittömän rivin odotus voittojen perään, `2 wins · waiting for 1 match`. */
    waitText: String? = null,
    /**
     * Kierrosmäärä kun kutsuja tietää sen otteluluettelosta. Muuten nimen väri luetaan
     * nähdyistä kierrosmääristä turnausnumerolla, ks. [tournamentRarityColor].
     */
    rounds: Int? = null,
) {
    val path = row.eventPath
    // **`Active Game` rivin oikeassa laidassa napiksi** (Tommin pyyntö 8.11.2026: *"samalla
    // tavalla kuin Forum/General otsikkosolun Hide"*). Sama rakenne kuin `ThreadRow`issa:
    // teksti vie leveyden ja nappi on lopussa, ja reunapehmuste kapenee napin kohdalla.
    // Nappi on kaikilla riveillä 8.11.2026 alkaen (Tommin valinta, `docs/UI.md` › *Rivin
    // teot ääriviivapillereinä*), myös Matches-välilehdellä, jossa kierros ja vastustaja
    // olivat ennen itse linkki katselulaudalle.
    val siteGame = row.activeMatchPath
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (path != null) Modifier.clickable { onOpenPath(path) } else Modifier)
            .padding(start = 16.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
    Column(
        modifier = Modifier.weight(1f).padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        // Alkamiskuukausi nimen perään Tournament Hallista (Tommin valinta 2.12.2026), kun
        // halli on kerran nähnyt turnauksen. Alkamaton turnaus jää ilman.
        val starts = LocalTournamentStarts.current
        Text(
            text = nameWithMonth(
                row.name.orEmpty(),
                row.eventId?.let(starts::start)?.let(StartMonth::fromSite),
            ),
            style = MaterialTheme.typography.bodyLarge,
            color = tournamentRarityColor(row.eventId, row.name, rounds) ?: Color.Unspecified,
            modifier = Modifier.fillMaxWidth().rowTouchArea(),
        )
        // Kuvaus on tekstiä eikä linkki: katselulaudan avaa `Active Game` -nappi (8.11.2026).
        // Muu rivi avaa yhä turnaussivun, ja kuvauksen pelaajanimi pelaajakortin.
        val parts = listOfNotNull(
            activeGameText,
            row.winsText?.takeIf { showWins }?.let { AnnotatedString(stringResource(R.string.page_wins, it)) },
            row.whenText?.let(::AnnotatedString),
        )
        Text(
            text = buildAnnotatedString {
                parts.forEachIndexed { index, part ->
                    if (index > 0) append(", ")
                    append(part)
                }
                // Odotus on voittojen tarkenne eikä rinnakkainen tieto, siksi eri erotin
                // (Tommin hyväksymä muoto 25.9.2026).
                if (waitText != null) {
                    if (parts.isNotEmpty()) append(" · ")
                    append(waitText)
                }
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    siteGame?.let { gamePath ->
        RowPillButton(
            label = stringResource(R.string.page_active_game_link),
            onClick = { onOpenPath(gamePath) },
            modifier = Modifier.padding(start = 8.dp),
        )
    }
    }
}

/**
 * Sivuston oma Help luettuna: osastot väliotsikkoina, kysymykset ja vastaukset allekkain.
 *
 * Pelkkää lukua, eikä sivun sisäisiä ristiviittauksia voi seurata: jäsennin litistää
 * linkit tekstiksi (`SiteHelpEntry.answer`). Se on manuaalille riittävä muoto, ja raja
 * on sanottu ääneen domain-mallissa.
 */
@Composable
private fun SiteHelpContent(page: SiteHelpPage) {
    DgLazyColumn(modifier = Modifier.fillMaxSize()) {
        page.sections.forEach { section ->
            item { PageHeading(section.title) }
            items(section.entries, contentType = { DgStripedRow }) { entry ->
                SelectionContainer {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = entry.question,
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(text = entry.answer, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            item { HorizontalDivider() }
        }
    }
}

/**
 * Ottelun siirtohistoria sivun omin sanoin (30.8.2026): pituusrivi, pelit väliotsikoineen
 * ja pistetilanteineen, vuorot kahtena sarakkeena kuten sivullakin. Solut ovat sivun omaa
 * tekstiä (`61: 13/7 8/7`, `Doubles => 2`), eikä ruutu lisää tulkintaa; tyhjä sarake on
 * sivun oma tyhjä (avausvuoro, tanssi). Siirtokohtaisia asemalinkkejä ei avata, koska
 * yksittäisen aseman sivu on lautasivu jota tämä ruutu ei piirrä.
 */
@Composable
private fun MatchLogContent(page: MatchLogPage, onOpenPath: (String) -> Unit) {
    DgLazyColumn(modifier = Modifier.fillMaxSize()) {
        page.matchLengthText?.let { length ->
            item {
                SelectionContainer {
                    Text(
                        text = length,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }
        }
        page.games.forEach { game ->
            item { PageHeading(game.title) }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    Spacer(modifier = Modifier.width(TURN_NUMBER_WIDTH))
                    Text(
                        text = game.scoreLeft,
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = game.scoreRight,
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            items(game.turns, contentType = { DgStripedRow }) { turn ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = turn.number,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(TURN_NUMBER_WIDTH),
                    )
                    // Puolen napautus avaa katselulaudan sen siirron jälkeiseen asemaan
                    // (8.11.2026). Osoite on solun oma linkki, ks. `MatchLogTurn.leftPath`.
                    LogSide(turn.left, turn.leftPath, onOpenPath, Modifier.weight(1f))
                    LogSide(turn.right, turn.rightPath, onOpenPath, Modifier.weight(1f))
                }
            }
            item { HorizontalDivider() }
        }
    }
}

/** Siirtolistan puoli: teksti sivun sanoin, ja linkillinen puoli avaa katselulaudan. */
@Composable
private fun LogSide(text: String, path: String?, onOpenPath: (String) -> Unit, modifier: Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        modifier = modifier
            .then(if (path != null) Modifier.clickable { onOpenPath(path) } else Modifier)
            .padding(vertical = 2.dp),
    )
}

/**
 * Katselulauta (8.11.2026, Tommin suunta A): sivun oma asema sovelluksen laudalla valitulla
 * tyylillä, ja alla sivun neljä navigointisanaa. Tekoja ei ole, koska sivulla ei ole
 * lomaketta. Reunan sana on sivulla pelkkää tekstiä, ja nappi on silloin himmeä.
 * Siirtolistaan palataan Backilla, koska lauta avataan aina siirtolistalta.
 */
@Composable
private fun GameViewerContent(
    page: GameViewerPage,
    selfName: String?,
    boardStyle: BoardStyle,
    siteSettings: SiteBoardSettings,
    checkersBySite: Boolean,
    onStep: (String) -> Unit,
    onOpenPath: (String) -> Unit,
    panelOnRight: Boolean,
) {
    // Turnaus, kierros ja siirto ovat ottelukortissa, joten erillistä otsikkoriviä ei
    // ole (Tommin havainto 8.11.2026: ottelutiedot näkyivät kahdesti).
    ViewerBoard(
        board = page.board,
        selfName = selfName,
        style = boardStyle,
        siteSettings = siteSettings,
        checkersBySite = checkersBySite,
        onOpenPage = onOpenPath,
        panelOnRight = panelOnRight,
        navigation = { ViewerNavigation(page, onStep) },
        modifier = Modifier.fillMaxSize().padding(8.dp),
    )
}

/** Sivun neljä navigointisanaa rivinä. */
@Composable
private fun ViewerNavigation(page: GameViewerPage, onStep: (String) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        ViewerStep(R.string.viewer_first, page.firstPath, onStep)
        ViewerStep(R.string.viewer_prev, page.prevPath, onStep)
        ViewerStep(R.string.viewer_next, page.nextPath, onStep)
        ViewerStep(R.string.viewer_last, page.lastPath, onStep)
    }
}

@Composable
private fun ViewerStep(label: Int, path: String?, onStep: (String) -> Unit) {
    OutlinedButton(
        onClick = { path?.let(onStep) },
        // Reunan sana on sivulla tekstiä eikä linkkiä, joten nappi on himmeä.
        enabled = path != null,
    ) {
        Text(stringResource(label))
    }
}

/** Vuoronumeron sarake, sama leveys pistetilannerivillä jotta sarakkeet ovat kohdakkain. */
private val TURN_NUMBER_WIDTH = 40.dp

/**
 * Sivuston linkkisivu: ulkoisia osoitteita, joten rivin napautus avaa laitteen selaimen
 * eikä mitään tämän sovelluksen ruutua. Osoite näkyy rivillä ennen kuin sitä avataan,
 * jotta napautus ei ole hyppy tuntemattomaan.
 */
@Composable
private fun SiteLinksContent(page: SiteLinksPage) {
    DgLazyColumn(modifier = Modifier.fillMaxSize()) {
        page.sections.forEach { section ->
            item { PageHeading(section.title) }
            items(section.links, contentType = { DgStripedRow }) { link ->
                ExternalLinkRow(title = link.title, url = link.url, note = link.note)
                HorizontalDivider()
            }
        }
    }
}

/** Rivi joka avaa osoitteen laitteen selaimessa, osoite näkyvissä ennen napautusta. */
@Composable
private fun ExternalLinkRow(title: String, url: String, note: String?) {
    val uriHandler = LocalUriHandler.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { uriHandler.openUri(url) }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        // Alleviivaus on lupaus, ja tässä se pitää: rivin napautus avaa
        // selaimen. Profiilin kentät ovat pelaajan itsensä kirjoittamia,
        // eikä niitä alleviivata eikä avata; palstan viestien linkit
        // avautuvat 21.9.2026 alkaen samalla lupauksella, ks. `docs/UI.md`.
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.primary,
            textDecoration = TextDecoration.Underline,
        )
        Text(
            text = url,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        note?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Kutsulomake sivun omilla vaihtoehdoilla: kolme valintaa, kaksi tekstikenttää ja
 * valintaruutu, kaikki `InviteForm`ista eikä koodista. Esivalinnat ovat sivun omat
 * (`backgammon`, 5, `Never`). Lähetys menee vahvistusdialogin kautta, koska kutsu on
 * peruuttamaton teko oikealle ihmiselle, samoin kuin loungen Join.
 *
 * Tekstikenttien pituus rajataan sivun `maxlength`iin täällä eikä lähetyksessä, koska
 * palvelimen vastausta pidempään kenttään ei ole mitattu (viestikentästä se on).
 */
@Composable
internal fun InviteComposer(
    form: InviteForm,
    player: String,
    enabled: Boolean,
    onSend: (InviteChoice) -> Unit,
) {
    var variant by rememberSaveable { mutableStateOf(form.variant.default?.value.orEmpty()) }
    var length by rememberSaveable { mutableStateOf(form.length.default?.value.orEmpty()) }
    var timeControl by rememberSaveable { mutableStateOf(form.timeControl.default?.value.orEmpty()) }
    var comment by rememberSaveable { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("") }
    // Esivalinta sivulta: profiilin kutsussa tyhjä, vastatarjouksessa kutsun oma arvo.
    var privateMatch by rememberSaveable { mutableStateOf(form.privateMatch?.checked == true) }

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.page_invite_confirm_title, player).trimEnd('?'),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        ChoiceMenu(stringResource(R.string.page_invite_variant), form.variant, variant, enabled) { variant = it }
        ChoiceMenu(stringResource(R.string.page_invite_length), form.length, length, enabled) { length = it }
        ChoiceMenu(stringResource(R.string.page_invite_time), form.timeControl, timeControl, enabled) { timeControl = it }
        // Kentät ja lähetysnappi yhtenä ryhmänä näppäimistön yläpuolelle
        // (`keepInViewWhileTyping`, 1.10.2026). Valikot jäävät ulos, koska ne eivät
        // nosta näppäimistöä ja ryhmän pitää mahtua vaakapuhelimen kaistaan.
        Column(
            modifier = Modifier.keepInViewWhileTyping(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            form.comment?.let { field ->
                LimitedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = stringResource(R.string.page_invite_comment),
                    maxLength = field.maxLength,
                    enabled = enabled,
                )
            }
            form.name?.let { field ->
                LimitedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = stringResource(R.string.page_invite_name),
                    maxLength = field.maxLength,
                    enabled = enabled,
                )
            }
            form.privateMatch?.let {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = privateMatch, onCheckedChange = { privateMatch = it }, enabled = enabled)
                    Text(stringResource(R.string.page_invite_private))
                }
            }
            Button(
                onClick = {
                    onSend(
                        InviteChoice(
                            variant = variant,
                            length = length,
                            timeControl = timeControl,
                            comment = comment,
                            name = name,
                            privateMatch = privateMatch,
                        )
                    )
                },
                enabled = enabled && form.variant.offers(variant) && form.length.offers(length) &&
                    form.timeControl.offers(timeControl),
            ) {
                Text(stringResource(R.string.page_invite_send))
            }
        }
    }
}

/** Yksi sivun `<select>` alasvetovalikkona. Selite ja arvo ovat sivun omat. */
@Composable
private fun ChoiceMenu(
    label: String,
    field: SelectField,
    value: String,
    enabled: Boolean,
    onChange: (String) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { open = true }, enabled = enabled) {
            Text("$label: ${field.label(value) ?: value}")
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            field.options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.label) },
                    onClick = {
                        open = false
                        onChange(option.value)
                    },
                )
            }
        }
    }
}

/** Yksirivinen kenttä jonka pituus on rajattu sivun `maxlength`iin, laskuri näkyvissä. */
@Composable
private fun LimitedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    maxLength: Int?,
    enabled: Boolean,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { text -> if (maxLength == null || text.length <= maxLength) onValueChange(text) },
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
        singleLine = true,
        label = { Text(label) },
        supportingText = maxLength?.let { { Text(stringResource(R.string.page_invite_count, value.length, it)) } },
    )
}

@Composable
internal fun InviteConfirmDialog(
    form: InviteForm,
    player: String,
    choice: InviteChoice,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    ConfirmDialog(
        title = stringResource(R.string.page_invite_confirm_title, player),
        body = stringResource(
            R.string.page_invite_confirm_body,
            player,
            form.variant.label(choice.variant) ?: choice.variant,
            form.length.label(choice.length) ?: choice.length,
            form.timeControl.label(choice.timeControl) ?: choice.timeControl,
        ),
        confirmLabel = stringResource(R.string.page_invite_confirm_ok),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

/**
 * Sivuutuksen vahvistus. Otsikko on napin oma teksti, koska vain se kertoo suunnan
 * (`Ignore nimi` tai sen vastakohta), eikä sovellus tiedä mitä sivuutus tekee: vaikutusta
 * ei ole mitattu. Sävy on sivuston oma, tavallinen nappi (`SUBSTANSSI.md` kohta 36).
 */
@Composable
private fun IgnoreConfirmDialog(
    form: IgnoreForm,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    ConfirmDialog(
        title = form.label,
        body = stringResource(R.string.page_ignore_confirm_body),
        confirmLabel = form.label,
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

/** Kutsun tai sivuutuksen lopputulos yhtenä lauseena, tai null kun mitään ei ole tehty. */
@Composable
private fun actionText(action: ProfileActionUiState): String? = when (action) {
    ProfileActionUiState.Idle -> null
    is ProfileActionUiState.Sending -> stringResource(R.string.page_action_sending)
    is ProfileActionUiState.Done -> stringResource(R.string.page_ignore_done, action.player, action.label.orEmpty())
    is ProfileActionUiState.Sent -> action.notice
        ?.let { stringResource(R.string.page_invite_sent_notice, action.player, it) }
        ?: stringResource(R.string.page_invite_sent, action.player)
    is ProfileActionUiState.Answered -> action.notice
        ?.let { stringResource(R.string.page_invite_answered_notice, action.player, it) }
        ?: stringResource(R.string.page_invite_answered, action.player)
    is ProfileActionUiState.Unconfirmed -> stringResource(R.string.page_action_unconfirmed)
    is ProfileActionUiState.Failed -> action.reason.text()
    ProfileActionUiState.SessionExpired -> stringResource(R.string.error_auth)
}

/**
 * Viestin kirjoitus ja lähetys pelaajan profiililla.
 *
 * **Tämä on keskustelun aloitus**, eli se puoli jota sivusto ei säilytä ja jota ei voi
 * hakea jälkikäteen mistään. Lähetetty viesti menee arkistoon vasta kun sivusto on
 * kuitannut sen (`PageViewModel.confirm`), joten ruutu ei väitä lähettäneensä mitään mitä
 * se ei nähnyt menevän perille.
 *
 * Kolme valintaa on peritty viestiruudulta eikä keksitty tässä, koska teko on sama teko:
 * kenttä on monirivinen vaikka sivun oma on `INPUT` (80 merkkiä ei mahdu puhelimen yhdelle
 * riville), merkkilaskuri kertoo pituuden muttei lupaa rajaa, ja lähetysnappi on pois
 * käytöstä tyhjällä kentällä.
 *
 * Fraasinapit tulivat 3.9.2026 Tommin havainnosta ensimmäisen lähetyksen jälkeen
 * (*"fraasit puuttui lähetys-näytöltä"*). Aiempi rajaus sanoi ettei profiililta lähetettävä
 * viesti ole ottelun aloitus eikä lopetus, mutta lista on 3.9.2026 alkaen muokattava eikä
 * pelkkä `hi`/`gg`, ja sama kenttä on tarkoitettu samaan tekoon: rivi on sama komponentti
 * ja sama lista kuin viestiruudussa ja laudalla ([PhraseRow], `PhraseBook`).
 */
@Composable
internal fun MessageComposer(
    recipient: String?,
    maxLength: Int?,
    draft: String,
    send: ReplyUiState,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
    phrases: List<String>,
    onAddPhrase: (String) -> Unit,
    onRemovePhrase: (String) -> Unit,
) {
    val sending = send is ReplyUiState.Sending

    // Koko lomake nousee näppäimistön yläpuolelle nappeineen (`keepInViewWhileTyping`).
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .keepInViewWhileTyping(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = draft,
            onValueChange = onDraftChange,
            modifier = Modifier.fillMaxWidth(),
            enabled = !sending,
            minLines = 3,
            maxLines = 8,
            label = {
                Text(
                    // Vastaanottaja on otsikossa eikä pelkkänä sanana `Message`: ruutu on
                    // sama kaikille pelaajille, ja lähetys menee sille jonka sivulla ollaan.
                    text = recipient?.let { stringResource(R.string.page_message_to, it) }
                        ?: stringResource(R.string.page_message_label),
                )
            },
            // Clear ja sanelu kuten viestiruudun vastauskentässä (6.12. ja 30.12.2026).
            trailingIcon = clearAndDictate(draft, enabled = !sending, onDraftChange = onDraftChange),
            supportingText = {
                Text(stringResource(R.string.messages_reply_count, draft.length))
            },
        )

        PhraseRow(
            phrases = phrases,
            draft = draft,
            enabled = !sending,
            onDraftChange = onDraftChange,
            onAddPhrase = onAddPhrase,
            onRemovePhrase = onRemovePhrase,
        )

        // Sivun oma raja kerrotaan sanoina, koska sitä ei enää noudateta: palvelin rivittää
        // eikä leikkaa (mitattu 24.8.2026, `docs/KOHDE.md`). Luku on siis tieto siitä miten
        // viesti näkyy perillä, ei este täällä. Puuttuva raja jätetään sanomatta eikä
        // esitetä rajattomuutena.
        maxLength?.let {
            Text(
                text = stringResource(R.string.page_message_wrap, it),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Button(onClick = onSend, enabled = !sending && draft.isNotBlank()) {
            Text(stringResource(R.string.page_message_send))
        }

        // Lopputulos napin alla (Tommin päätös 14.9.2026, kaikki lomakkeet).
        sendOutcome(send)?.let { text ->
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Lähetyksen lopputulos yhtenä lauseena, tai null kun mitään ei ole lähetetty.
 *
 * Tekstit ovat viestiruudun omia kolmea lukuun ottamatta: `Sent` sanoo täällä eri asian,
 * koska arkisto ei ole tämän ruudun alla vaan omalla välilehdellään.
 */
@Composable
private fun sendOutcome(send: ReplyUiState): String? = when (send) {
    ReplyUiState.Idle -> null
    ReplyUiState.Sending -> stringResource(R.string.messages_reply_sending)
    ReplyUiState.Sent -> stringResource(R.string.page_message_sent)
    ReplyUiState.Unconfirmed -> stringResource(R.string.messages_reply_unconfirmed)
    ReplyUiState.NoForm -> stringResource(R.string.match_over_reply_no_form)
    ReplyUiState.SessionExpired -> stringResource(R.string.error_auth)
    is ReplyUiState.Failed -> send.reason.text()
}

/**
 * Profiilin sisäinen linkki avautuvana osiona (Tommin tilaus 2.11.2026): otsikko avaa ja
 * sulkee, ja sisältö on sama sivu kuin linkin takana, piirrettynä paikalleen. Sivu haetaan
 * vasta ensimmäisellä avauksella ([PageViewModel.openSection]).
 */
private fun LazyListScope.expandableSection(
    path: String,
    title: String,
    open: Boolean,
    onToggle: () -> Unit,
    state: SectionUiState?,
    onOpenSection: (String) -> Unit,
    onOpenPath: (String) -> Unit,
    onExport: (Match, ExportFormat) -> Unit,
    markCounts: Map<MatchId, Int>,
) {
    item(key = "osio:$path") {
        FoldHeading(text = title, folded = !open, onToggle = onToggle, modifier = Modifier.padding(vertical = 8.dp))
    }
    if (!open) return
    when (state) {
        null, SectionUiState.Loading -> item(key = "osio:$path:haku") {
            ProgressSlot(active = true)
        }
        is SectionUiState.Failed -> item(key = "osio:$path:vika") {
            RetryNote(
                text = state.reason?.text() ?: stringResource(R.string.page_not_known),
                onRetry = { onOpenSection(path) },
            )
        }
        is SectionUiState.Loaded -> when (val content = state.content) {
            is PageContent.Profile -> {
                val page = content.page
                if (page.activeMatches.isEmpty() && page.finishedMatches.isEmpty()) {
                    item(key = "osio:$path:tyhja") { SectionEmpty(stringResource(R.string.page_no_matches)) }
                }
                items(page.activeMatches, contentType = { DgStripedRow }) { match ->
                    MatchRow(match, onOpenPath)
                }
                items(newestFirst(page.finishedMatches), contentType = { DgStripedRow }) { match ->
                    MatchRow(match, onOpenPath, onExport, marked = markCounts[match.id] ?: 0)
                }
            }
            is PageContent.Tournaments -> {
                if (content.page.rows.isEmpty()) {
                    item(key = "osio:$path:tyhja") { SectionEmpty(stringResource(R.string.page_no_tournaments)) }
                }
                items(content.page.rows, contentType = { DgStripedRow }) { row ->
                    PlayerTournamentRowView(row, onOpenPath)
                    HorizontalDivider()
                }
            }
            else -> item(key = "osio:$path:outo") {
                SectionEmpty(stringResource(R.string.page_not_known))
            }
        }
    }
}

@Composable
private fun SectionEmpty(text: String) {
    SelectionContainer {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun LinkRow(text: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.padding(horizontal = 8.dp)) {
        Text(text = text)
    }
}

@Composable
private fun PageHeading(text: String) {
    SelectionContainer {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            // Aksenttiväri erottaa osaston sen omista riveistä. Väri on rakennetta eikä
            // toimintaa: tähän ei voi napauttaa, eikä otsikkoa siksi alleviivata.
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )
    }
}

