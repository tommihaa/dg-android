package fi.tommi.dg.app.ui

import fi.tommi.dg.domain.PlayerRef
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import fi.tommi.dg.app.R
import fi.tommi.dg.domain.ForumArchivePage
import fi.tommi.dg.domain.ForumBoard
import fi.tommi.dg.domain.ForumBodyLink
import fi.tommi.dg.domain.ForumComposePage
import fi.tommi.dg.domain.ForumIndex
import fi.tommi.dg.domain.ForumMonthLink
import fi.tommi.dg.domain.ForumPost
import fi.tommi.dg.domain.ForumThread

/**
 * Keskustelupalsta: ketjulista, ketjun luku ja 3.9.2026 alkaen kirjoittaminen sivun omilla
 * lomakkeilla (uusi ketju indeksin `Add a New Thread` -linkistä, kommentti ketjun
 * `Add a Comment` -linkistä). ~~Kirjoittaminen jää selaimeen, ja se sanotaan ruudulla
 * ääneen (`discussion_read_only`).~~ Rajaus purettu, ks. `docs/UI.md`.
 *
 * **Lähetystä edeltää vahvistusdialogi**, ja se on `SUBSTANSSI.md`:n kohdan 59 vaatimus:
 * palstan viestiä ei voi muokata eikä poistaa itse, joten sovellus tarjoaa sen ainoan mitä
 * voi, hetken ennen lähettämistä. Lomake on neljäs kerros ketjun ja arkiston rinnalla, ja
 * järjestelmä-back sulkee sen ensimmäisenä.
 *
 * Ketju avautuu paikalleen samaan välilehteen eikä omaksi reitikseen: ketjun polku on
 * sivulta luettu eikä kulje reitin yli (ks. `DISCUSSION_ROUTE`). Järjestelmä-back sulkee
 * ensin ketjun ja vasta sitten poistuu välilehdeltä, ja sen hoitaa [BackHandler] joka on
 * käytössä vain ketjun ollessa auki.
 *
 * **Palstat ovat segmenttirivinä listan yllä** (Tommin päätös 26.8.2026, `docs/UI.md`):
 * General ja Politics ovat rinnakkaisia ja molemmat näkyvissä yhden napautuksen päässä.
 * Rivi tulee sivun omalta palstariviltä nimineen, joten sovellus ei nimeä palstoja itse
 * eikä tiedä niitä olevan kaksi.
 *
 * **Kuukausiarkisto on kolmas kerros indeksin ja ketjun rinnalla** (Tommin havainto
 * 29.8.2026: molemmat palstat näyttivät vain uusimmat). Indeksi on sivustolla kuluvan
 * hetken lista, ja vanhempiin pääsee vain sivun omalla `Old Threads` -linkillä. Arkisto
 * avautuu indeksin päälle eikä sen tilalle, joten paluu ei hae indeksiä uudelleen.
 *
 * **Jokaisella indeksin rivillä on sivun oma Hide, ja alalaidassa Show Hidden Threads**
 * (Tommin tilaus 22.9.2026). Piilotettujen näkymä ei ole kerros vaan sama indeksi sivun
 * omasta `listhidden`-polusta: piilotetut rivit ovat mukana ilman Hide-nappia, ja alalaidan
 * nappi on `Hide Hidden Threads`. Kuukausiarkiston riveillä nappia ei ole, koska sivullakaan
 * ei ole.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscussionScreen(
    state: DiscussionUiState,
    thread: ThreadUiState?,
    archive: ArchiveUiState?,
    boards: List<ForumBoard>,
    selectedBoard: String?,
    onRefresh: () -> Unit,
    /** Asetusreitti, sama kuin otteluluettelon `Settings` (24.9.2026). */
    onOpenSettings: () -> Unit,
    /** Oma pelaaja Top Pagelta nimikylttiä varten, tai null ennen latausta. Ks. [ProfileAction]. */
    self: PlayerRef? = null,
    onSelectBoard: (ForumBoard) -> Unit,
    onOpenThread: (ForumThread) -> Unit,
    onCloseThread: () -> Unit,
    onOpenArchive: (String) -> Unit,
    onOpenMonth: (ForumMonthLink) -> Unit,
    onCloseArchive: () -> Unit,
    modifier: Modifier = Modifier,
    compose: ComposeUiState? = null,
    post: PostUiState = PostUiState.Idle,
    draftTitle: String = "",
    draftComment: String = "",
    onDraftTitleChange: (String) -> Unit = {},
    onDraftCommentChange: (String) -> Unit = {},
    onOpenNewThread: () -> Unit = {},
    onOpenComment: () -> Unit = {},
    /** Rungon sivustonsisäinen linkki (`/bg/...`) avataan porautumisena (21.9.2026). */
    onOpenPage: (String) -> Unit = {},
    onCloseCompose: () -> Unit = {},
    onPost: () -> Unit = {},
    onDismissPost: () -> Unit = {},
    /** Esikatselu lomakkeen päällä tai null kun ruudulla on lomake (14.10.2026). */
    preview: PreviewUiState? = null,
    onPreview: () -> Unit = {},
    onClosePreview: () -> Unit = {},
    hide: HideUiState = HideUiState.Idle,
    onHide: (ForumThread) -> Unit = {},
    onDismissHide: () -> Unit = {},
    onToggleHidden: () -> Unit = {},
) {
    // Ketjun lista avautuu [ThreadUiState.Loaded.startIndex]istä (testaajapalaute 13.10.2026).
    // Tila on tässä eikä ketjunäkymässä, koska kommenttilomake korvaa näkymän: paluu
    // lomakkeelta jättää lukijan siihen mihin hän jäi. Uusi lataus (toinen ketju tai sama
    // ketju kommentin jälkeen) aloittaa omasta kohdastaan.
    val loadedThread = thread as? ThreadUiState.Loaded
    val threadListState = rememberSaveable(loadedThread, saver = LazyListState.Saver) {
        LazyListState(firstVisibleItemIndex = loadedThread?.startIndex ?: 0)
    }

    // Esikatselu on lomakkeen päällä, joten back palaa siitä lomakkeelle eikä sulje lomaketta.
    val previewing = compose != null && preview != null

    // Järjestys on kerrosten järjestys: esikatselu ja lomake ensin, ketju sitten, arkisto sen
    // jälkeen ja vasta lopuksi back poistuu välilehdeltä.
    BackHandler(enabled = compose != null || thread != null || archive != null) {
        when {
            previewing -> onClosePreview()
            compose != null -> onCloseCompose()
            thread != null -> onCloseThread()
            else -> onCloseArchive()
        }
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
                    TitleWithRefreshed(
                        title = when {
                            previewing -> stringResource(R.string.discussion_preview_title)
                            compose is ComposeUiState.Loaded ->
                                compose.page.heading ?: composeTitle(compose.kind)
                            compose != null -> composeTitle(compose.kind)
                            thread is ThreadUiState.Loading -> thread.origin.title
                            thread is ThreadUiState.Loaded ->
                                thread.page.title ?: stringResource(R.string.discussion_title)
                            thread != null -> stringResource(R.string.discussion_title)
                            archive is ArchiveUiState.Loaded ->
                                archive.page.monthLabel
                                    ?: stringResource(R.string.discussion_archive)
                            archive is ArchiveUiState.Loading ->
                                archive.monthLabel ?: stringResource(R.string.discussion_archive)
                            archive != null -> stringResource(R.string.discussion_archive)
                            else -> stringResource(R.string.discussion_title)
                        },
                        // Aika koskee ketjulistaa, ei ketjua, arkistoa eikä lomaketta.
                        readAtEpochMillis = (state as? DiscussionUiState.Loaded)
                            ?.takeIf { compose == null && thread == null && archive == null }
                            ?.readAtEpochMillis,
                    )
                },
                navigationIcon = {
                    if (compose != null || thread != null || archive != null) {
                        TextButton(
                            onClick = when {
                                previewing -> onClosePreview
                                compose != null -> onCloseCompose
                                thread != null -> onCloseThread
                                else -> onCloseArchive
                            },
                            enabled = post !is PostUiState.Sending,
                        ) {
                            Text(stringResource(R.string.board_back))
                        }
                    }
                },
                actions = {
                    if (compose == null && thread == null && archive == null) {
                        ProfileAction(self, onOpenPage)
                    }
                    if (compose == null && thread == null && archive == null &&
                        state !is DiscussionUiState.NoPath
                    ) {
                        TextButton(onClick = onRefresh) {
                            Text(stringResource(R.string.top_refresh))
                        }
                    }
                    // Pari päänäkymällä kuten otteluluettelossa ja loungella (24.9.2026).
                    // Ketjussa, arkistossa ja lomakkeella palkissa on `Back`, eikä asetuksiin
                    // poistuta kesken kirjoituksen.
                    if (compose == null && thread == null && archive == null) {
                        TextButton(onClick = onOpenSettings) {
                            Text(stringResource(R.string.top_settings))
                        }
                    }
                },
            )
        },
    ) { insets ->
        Column(modifier = Modifier.fillMaxSize().padding(insets)) {
            // Lähetyksen tulos näkyy siellä missä käyttäjä on: lomakkeella kun se on auki
            // (virhe jättää lomakkeen auki tekstiineen), muuten listan tai ketjun yllä.
            if (compose == null) {
                PostNote(post = post, onDismiss = onDismissPost)
            }
            if (compose != null) {
                ComposeView(
                    compose = compose,
                    post = post,
                    draftTitle = draftTitle,
                    draftComment = draftComment,
                    onDraftTitleChange = onDraftTitleChange,
                    onDraftCommentChange = onDraftCommentChange,
                    onPost = onPost,
                    onDismissPost = onDismissPost,
                    onClose = onCloseCompose,
                    preview = preview,
                    onPreview = onPreview,
                    onClosePreview = onClosePreview,
                    onOpenPage = onOpenPage,
                )
            } else if (thread != null) {
                ThreadView(
                    thread = thread,
                    listState = threadListState,
                    onClose = onCloseThread,
                    onOpenComment = onOpenComment,
                    onOpenPage = onOpenPage,
                )
            } else if (archive != null) {
                ArchiveView(
                    archive = archive,
                    onOpenThread = onOpenThread,
                    onOpenMonth = onOpenMonth,
                    onClose = onCloseArchive,
                )
            } else {
                // Rivi on [IndexView]n ulkopuolella, jotta se pysyy paikallaan myös
                // palstan latautuessa: silloin indeksiä ei ole, mutta valinta on.
                if (boards.size > 1) {
                    BoardRow(
                        boards = boards,
                        selected = selectedBoard,
                        onSelect = onSelectBoard,
                    )
                }
                HideNote(hide = hide, onDismiss = onDismissHide)
                CompositionLocalProvider(LocalListPull provides onRefresh.takeIf { state !is DiscussionUiState.NoPath }) {
                    IndexView(
                        state = state,
                        onRefresh = onRefresh,
                        onOpenThread = onOpenThread,
                        onOpenArchive = onOpenArchive,
                        onOpenNewThread = onOpenNewThread,
                        hide = hide,
                        onHide = onHide,
                        onToggleHidden = onToggleHidden,
                    )
                }
            }
        }
    }
}

@Composable
private fun composeTitle(kind: ComposeKind): String = when (kind) {
    ComposeKind.NEW_THREAD -> stringResource(R.string.discussion_new_thread)
    ComposeKind.COMMENT -> stringResource(R.string.discussion_add_comment)
}

/**
 * Palstavalinta sivun omalla sanalla. Valittu palsta on se jolla ei ole polkua, ja sen
 * napautus ei tee mitään; [selected] on nimenä eikä indeksinä, koska rivin pituus ja
 * järjestys tulevat sivulta.
 */
@Composable
private fun BoardRow(
    boards: List<ForumBoard>,
    selected: String?,
    onSelect: (ForumBoard) -> Unit,
) {
    SingleChoiceSegmentedButtonRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        boards.forEachIndexed { index, board ->
            SegmentedButton(
                selected = board.name == selected,
                onClick = { onSelect(board) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = boards.size),
            ) {
                Text(text = board.name, maxLines = 1)
            }
        }
    }
}

@Composable
private fun IndexView(
    state: DiscussionUiState,
    onRefresh: () -> Unit,
    onOpenThread: (ForumThread) -> Unit,
    onOpenArchive: (String) -> Unit,
    onOpenNewThread: () -> Unit,
    hide: HideUiState,
    onHide: (ForumThread) -> Unit,
    onToggleHidden: () -> Unit,
) {
    when (state) {
        DiscussionUiState.NoPath -> CenteredNote(stringResource(R.string.discussion_no_path))

        DiscussionUiState.Loading -> BusyCentered()

        is DiscussionUiState.Failed -> RetryNote(
            text = state.reason.text(),
            onRetry = onRefresh,
        )

        DiscussionUiState.NotAForumPage -> RetryNote(
            text = stringResource(R.string.discussion_not_a_forum),
            onRetry = onRefresh,
        )

        // Uloskirjautuminen navigoi pois MainActivityssa.
        DiscussionUiState.SessionExpired -> Unit

        is DiscussionUiState.Loaded -> ThreadList(
            index = state.index,
            readAtEpochMillis = state.readAtEpochMillis,
            refreshing = state.refreshing,
            onOpenThread = onOpenThread,
            onOpenArchive = onOpenArchive,
            onOpenNewThread = onOpenNewThread,
            hide = hide,
            onHide = onHide,
            onToggleHidden = onToggleHidden,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThreadList(
    index: ForumIndex,
    readAtEpochMillis: Long,
    refreshing: Boolean,
    onOpenThread: (ForumThread) -> Unit,
    onOpenArchive: (String) -> Unit,
    onOpenNewThread: () -> Unit,
    hide: HideUiState,
    onHide: (ForumThread) -> Unit,
    onToggleHidden: () -> Unit,
) {
    val refreshedAbove = refreshedInTopBar()
    Column(modifier = Modifier.fillMaxSize()) {
        ProgressSlot(active = refreshing)
        DgLazyColumn(modifier = Modifier.fillMaxWidth().weight(1f)) {
            if (!refreshedAbove) item { RefreshedLine(readAtEpochMillis, Modifier.padding(top = 8.dp)) }
            if (index.threads.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.discussion_empty),
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
            items(index.threads, contentType = { DgStripedRow }) { thread ->
                ThreadRow(
                    thread = thread,
                    onOpen = { onOpenThread(thread) },
                    onHide = thread.hidePath?.let { { onHide(thread) } },
                    hideEnabled = hide !is HideUiState.Sending,
                    hiding = (hide as? HideUiState.Sending)?.path == thread.hidePath,
                )
                HorizontalDivider()
            }
            // Sivun omat linkit listan perässä (Tommin tilaus 21.9.2026): uusi ketju
            // nappina, koska se on teko joka kirjoittaa palstalle, ja Old Threads sekä
            // piilotettujen vaihto (22.9.2026) tekstilinkkeinä, koska ne vain avaavat
            // listan. Kukin vain jos sivu tarjoaa linkin. Rivi rivittyy, koska kolme
            // nappia ei mahdu puhelimen leveydelle.
            if (index.newThreadPath != null || index.archivePath != null ||
                index.hiddenTogglePath != null
            ) {
                item {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        itemVerticalAlignment = Alignment.CenterVertically,
                    ) {
                        index.newThreadPath?.let {
                            Button(onClick = onOpenNewThread) {
                                Text(stringResource(R.string.discussion_new_thread))
                            }
                        }
                        index.archivePath?.let { path ->
                            TextButton(onClick = { onOpenArchive(path) }) {
                                Text(stringResource(R.string.discussion_archive))
                            }
                        }
                        index.hiddenTogglePath?.let {
                            TextButton(onClick = onToggleHidden) {
                                Text(
                                    stringResource(
                                        if (index.showsHidden) {
                                            R.string.discussion_hide_hidden
                                        } else {
                                            R.string.discussion_show_hidden
                                        }
                                    )
                                )
                            }
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}

/**
 * Yksi ketjurivi. [onHide] on null kun rivillä ei ole sivun omaa Hide-linkkiä: piilotettu
 * rivi piilotettujen näkymässä ja kuukausiarkiston rivit.
 */
@Composable
internal fun ThreadRow(
    thread: ForumThread,
    onOpen: () -> Unit,
    onHide: (() -> Unit)? = null,
    hideEnabled: Boolean = true,
    hiding: Boolean = false,
) {
    // Pitkä painallus: aloittajan viestit arkistosta (`PlayerMenu.kt`). Aloittajalla ei ole
    // profiililinkkiä listalla, joten profiilia valikossa ei ole.
    PlayerMenuBox(
        name = thread.poster,
        profilePath = null,
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth(),
    ) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ThreadRowText(thread = thread, modifier = Modifier.weight(1f).padding(vertical = 8.dp))
        onHide?.let {
            RowPillButton(
                label = stringResource(
                    if (hiding) R.string.discussion_hiding else R.string.discussion_hide
                ),
                onClick = it,
                modifier = Modifier.padding(start = 8.dp),
                enabled = hideEnabled,
            )
        }
    }
    }
}

@Composable
private fun ThreadRowText(thread: ForumThread, modifier: Modifier) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().rowTouchArea(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (thread.isNew) {
                // Sivuston oma lukemattoman merkki, sivuston omalla sanalla.
                Text(
                    text = stringResource(R.string.discussion_new),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(end = 8.dp),
                )
            }
            Text(text = thread.title, style = MaterialTheme.typography.bodyLarge)
        }
        Text(
            // Aloittajalla ei ole käyttäjänumeroa, joten väri haetaan nimellä (26.9.2026).
            text = textWithPlayerColor(
                listOfNotNull(
                    thread.postCount?.let { stringResource(R.string.discussion_posts_count, it) },
                    thread.poster?.let { stringResource(R.string.discussion_started_by, it) },
                    // Vain kuukausisivulla; indeksissä aikasaraketta ei ole lainkaan.
                    thread.postedAtText,
                ).joinToString(", "),
                thread.poster,
                null,
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Kuukausiarkisto: kuukausivalinta ja sen kuukauden ketjut.
 *
 * Kuukaudet ovat vaakarivinä uusin ensin, koska sivun oma luettelo on siinä järjestyksessä
 * ja koska niitä on paljon: mittaus 29.8.2026 antoi 272 kuukautta, tammikuusta 2004 alkaen.
 * Rivi on siis pitkä tarkoituksella, ja lähin menneisyys on ilman vieritystä.
 */
@Composable
private fun ArchiveView(
    archive: ArchiveUiState,
    onOpenThread: (ForumThread) -> Unit,
    onOpenMonth: (ForumMonthLink) -> Unit,
    onClose: () -> Unit,
) {
    when (archive) {
        is ArchiveUiState.Loading -> BusyCentered()

        is ArchiveUiState.Failed -> RetryNote(
            text = archive.reason.text(),
            onRetry = onClose,
            retryLabel = stringResource(R.string.discussion_archive_back),
        )

        ArchiveUiState.NotAnArchive -> RetryNote(
            text = stringResource(R.string.discussion_not_an_archive),
            onRetry = onClose,
            retryLabel = stringResource(R.string.discussion_archive_back),
        )

        is ArchiveUiState.Loaded -> ArchiveContent(
            page = archive.page,
            onOpenThread = onOpenThread,
            onOpenMonth = onOpenMonth,
        )
    }
}

@Composable
private fun ArchiveContent(
    page: ForumArchivePage,
    onOpenThread: (ForumThread) -> Unit,
    onOpenMonth: (ForumMonthLink) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Kuukausirivi on listan yläpuolella eikä sen sisällä, joten lukupinta on annettava
        // sille erikseen (6.9.2026); lista saa omansa `DgLazyColumn`ista.
        if (page.months.isNotEmpty()) Column(modifier = Modifier.fillMaxWidth().dgReadingSurface()) {
            Text(
                text = stringResource(R.string.discussion_archive_months),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp, top = 8.dp),
            )
            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(page.months, contentType = { DgStripedRow }) { month ->
                    FilterChip(
                        // Valinta luetaan sivun omasta otsikosta eikä pidetä kirjaa:
                        // `/month` ilman vuotta ja `/month/2026/8` ovat sama kuukausi,
                        // eikä polkujen vertailu tunnistaisi sitä.
                        selected = page.monthLabel?.endsWith(month.label) == true,
                        onClick = { onOpenMonth(month) },
                        label = { Text(month.label, maxLines = 1) },
                    )
                }
            }
            HorizontalDivider()
        }
        DgLazyColumn(modifier = Modifier.fillMaxWidth().weight(1f)) {
            if (page.threads.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.discussion_archive_empty),
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
            items(page.threads, contentType = { DgStripedRow }) { thread ->
                ThreadRow(thread = thread, onOpen = { onOpenThread(thread) })
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun ThreadView(
    thread: ThreadUiState,
    listState: LazyListState,
    onClose: () -> Unit,
    onOpenComment: () -> Unit,
    onOpenPage: (String) -> Unit,
) {
    when (thread) {
        is ThreadUiState.Loading -> BusyCentered()

        is ThreadUiState.Failed -> RetryNote(
            text = thread.reason.text(),
            // Uudelleenyritys on paluu listalle: avaus on listan rivin teko, ja rivi
            // tietää polun jonka tämä tila on jo hukannut.
            onRetry = onClose,
            retryLabel = stringResource(R.string.discussion_thread_back),
        )

        ThreadUiState.NotAThread -> RetryNote(
            text = stringResource(R.string.discussion_not_a_thread),
            onRetry = onClose,
            retryLabel = stringResource(R.string.discussion_thread_back),
        )

        is ThreadUiState.Loaded -> DgLazyColumn(modifier = Modifier.fillMaxSize(), state = listState) {
            items(thread.page.posts, contentType = { DgStripedRow }) { post ->
                // Sivun oma väliotsake ensimmäisen uuden viestin yläpuolella, sivuston
                // punaisella kaikissa teemoissa (Tommin valinta 14.10.2026). Se on viestin
                // rivin sisällä eikä oma rivinsä, jotta lukukohdan indeksi ei siirry.
                if (post.ordinal != null && post.ordinal == thread.page.newFromOrdinal) {
                    Text(
                        text = stringResource(R.string.discussion_new_from_here),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SITE_NEW_RED,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp),
                    )
                }
                PostView(post, onOpenPage)
                HorizontalDivider()
            }
            // Sivun oma `Add a Comment` viestien perässä, kuten sivullakin, ja nappina
            // samasta syystä kuin uusi ketju (21.9.2026).
            thread.page.addCommentPath?.let {
                item {
                    Button(
                        onClick = onOpenComment,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Text(stringResource(R.string.discussion_add_comment))
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}

/**
 * Kirjoituslomake: otsikko (vain uudella ketjulla) ja teksti, nappi sivun omalla sanalla.
 * Nappi avaa vahvistusdialogin eikä lähetä suoraan, ks. ruudun kommentti.
 */
@Composable
private fun ComposeView(
    compose: ComposeUiState,
    post: PostUiState,
    draftTitle: String,
    draftComment: String,
    onDraftTitleChange: (String) -> Unit,
    onDraftCommentChange: (String) -> Unit,
    onPost: () -> Unit,
    onDismissPost: () -> Unit,
    onClose: () -> Unit,
    preview: PreviewUiState?,
    onPreview: () -> Unit,
    onClosePreview: () -> Unit,
    onOpenPage: (String) -> Unit,
) {
    when (compose) {
        is ComposeUiState.Loading -> BusyCentered()

        is ComposeUiState.Failed -> RetryNote(
            text = compose.reason.text(),
            onRetry = onClose,
            retryLabel = stringResource(R.string.board_back),
        )

        is ComposeUiState.NotAForm -> RetryNote(
            text = stringResource(R.string.discussion_not_a_form),
            onRetry = onClose,
            retryLabel = stringResource(R.string.board_back),
        )

        is ComposeUiState.Loaded -> {
            // Vahvistus on yhteinen lomakkeelle ja esikatselulle: kummankin lähetysnappi avaa
            // saman dialogin. Lähetys kulkee aina lomakkeen omalla napilla. Esikatselusivun
            // oma nappi (`Post Message`) on mittaamatta, joten sitä ei käytetä (14.10.2026).
            var confirming by rememberSaveable { mutableStateOf(false) }
            if (preview == null) {
                ComposeForm(
                    page = compose.page,
                    post = post,
                    draftTitle = draftTitle,
                    draftComment = draftComment,
                    onDraftTitleChange = onDraftTitleChange,
                    onDraftCommentChange = onDraftCommentChange,
                    onPreview = onPreview,
                    onSubmit = { confirming = true },
                    onDismissPost = onDismissPost,
                )
            } else {
                PreviewView(
                    page = compose.page,
                    preview = preview,
                    post = post,
                    onEdit = onClosePreview,
                    onSubmit = { confirming = true },
                    onDismissPost = onDismissPost,
                    onOpenPage = onOpenPage,
                )
            }
            if (confirming) {
                // Hetki ennen lähettämistä (SUBSTANSSI kohta 59): viesti jää palstalle omalla
                // nimellä eikä sitä voi muokata tai poistaa itse. Nappi on sivun oma sana.
                ConfirmDialog(
                    title = stringResource(R.string.discussion_confirm_title),
                    body = stringResource(R.string.discussion_confirm_body),
                    confirmLabel = compose.page.submitLabel,
                    onConfirm = { confirming = false; onPost() },
                    onDismiss = { confirming = false },
                    cancelLabel = stringResource(R.string.discussion_confirm_cancel),
                )
            }
        }
    }
}

@Composable
private fun ComposeForm(
    page: ForumComposePage,
    post: PostUiState,
    draftTitle: String,
    draftComment: String,
    onDraftTitleChange: (String) -> Unit,
    onDraftCommentChange: (String) -> Unit,
    onPreview: () -> Unit,
    onSubmit: () -> Unit,
    onDismissPost: () -> Unit,
) {
    val sending = post is PostUiState.Sending
    val titleTooLong = page.titleMaxLength?.let { draftTitle.trim().length > it } == true
    val titleMissing = page.isNewThread && draftTitle.isBlank()
    val canPost = !sending && draftComment.isNotBlank() && !titleMissing && !titleTooLong

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .dgReadingSurface()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (page.isNewThread) {
            OutlinedTextField(
                value = draftTitle,
                onValueChange = onDraftTitleChange,
                modifier = Modifier.fillMaxWidth(),
                enabled = !sending,
                singleLine = true,
                isError = titleTooLong,
                label = { Text(stringResource(R.string.discussion_title_label)) },
                // Raja on sivun oma MAXLENGTH, luettu lomakkeelta eikä kirjoitettu tähän.
                supportingText = page.titleMaxLength?.let { max ->
                    { Text(stringResource(R.string.discussion_title_count, draftTitle.trim().length, max)) }
                },
            )
        }
        // Kenttä ja nappi yhtenä ryhmänä, jotta nappi nousee näppäimistön yläpuolelle
        // kentän mukana (`keepInViewWhileTyping`, 1.10.2026).
        Column(
            modifier = Modifier.keepInViewWhileTyping(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = draftComment,
                onValueChange = onDraftCommentChange,
                modifier = Modifier.fillMaxWidth(),
                enabled = !sending,
                minLines = 6,
                maxLines = 14,
                label = { Text(stringResource(R.string.discussion_comment_label)) },
                // Sanelu (30.12.2026). Otsikossa sitä ei ole, koska sivun raja on 80 merkkiä.
                trailingIcon = clearAndDictate(
                    draft = draftComment,
                    enabled = !sending,
                    clearable = false,
                    onDraftChange = onDraftCommentChange,
                ),
            )
            // Sivun omat napit sivun järjestyksessä ja sanoin: `Preview` ja `Create New Thread`
            // tai `Submit Comment`. Lähetysnapin sana on sama kuin vahvistusdialogissa (Tommin
            // päätös 22.9.2026), esikatselu tuli 14.10.2026 (`docs/UI.md`).
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                page.previewLabel?.let { label ->
                    OutlinedButton(onClick = onPreview, enabled = canPost) { Text(label) }
                }
                Button(onClick = onSubmit, enabled = canPost) {
                    Text(page.submitLabel)
                }
            }
        }
        // Lopputulos napin alla eikä lomakkeen alussa (Tommin päätös 14.9.2026, kaikki
        // lomakkeet): kenttä on kuusi riviä korkea ja katse on napissa.
        PostNote(post = post, onDismiss = onDismissPost)
        Text(
            text = stringResource(R.string.discussion_post_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Esikatselu lomakkeen tilalla (Tommin valinta 14.10.2026): sivuston palauttama runko samalla
 * pinnalla ja samalla tekstityylillä kuin ketjun viesti, sen alla `Edit` ja lähetysnappi sivun
 * omalla sanalla. Lähetysnappi avaa saman vahvistuksen kuin lomakkeella.
 */
@Composable
private fun PreviewView(
    page: ForumComposePage,
    preview: PreviewUiState,
    post: PostUiState,
    onEdit: () -> Unit,
    onSubmit: () -> Unit,
    onDismissPost: () -> Unit,
    onOpenPage: (String) -> Unit,
) {
    val editLabel = stringResource(R.string.discussion_preview_edit)
    when (preview) {
        PreviewUiState.Loading -> BusyCentered()

        is PreviewUiState.Failed -> RetryNote(
            text = preview.reason.text(),
            onRetry = onEdit,
            retryLabel = editLabel,
        )

        PreviewUiState.NotAPreview -> RetryNote(
            text = stringResource(R.string.discussion_not_a_preview),
            onRetry = onEdit,
            retryLabel = editLabel,
        )

        is PreviewUiState.Loaded -> {
            val sending = post is PostUiState.Sending
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .dgReadingSurface(),
            ) {
                SelectionContainer {
                    Text(
                        text = stringResource(R.string.discussion_preview_note),
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                HorizontalDivider()
                SelectionContainer {
                    Text(
                        text = forumBodyText(preview.preview.body, preview.preview.links, onOpenPage),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                HorizontalDivider()
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(onClick = onEdit, enabled = !sending) { Text(editLabel) }
                        Button(onClick = onSubmit, enabled = !sending) { Text(page.submitLabel) }
                    }
                    PostNote(post = post, onDismiss = onDismissPost)
                    Text(
                        text = stringResource(R.string.discussion_post_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/**
 * Piilotuksen virhe tai vahvistamaton tulos kuittausnapilla. Onnistunut piilotus ei kirjoita
 * mitään, koska rivin katoaminen on jo ruudulla näkyvä todiste; odotus näkyy rivin napissa.
 */
@Composable
private fun HideNote(hide: HideUiState, onDismiss: () -> Unit) {
    val text = when (hide) {
        HideUiState.Idle, is HideUiState.Sending -> return
        HideUiState.Unconfirmed -> stringResource(R.string.discussion_hide_unconfirmed)
        is HideUiState.Failed -> hide.reason.text()
    }
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        SelectionContainer {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
        TextButton(onClick = onDismiss) { Text(stringResource(R.string.page_action_dismiss)) }
    }
    HorizontalDivider()
}

/** Lähetyksen tila tekstinä kuittausnapilla; ei mitään kun tila on Idle. */
@Composable
private fun PostNote(post: PostUiState, onDismiss: () -> Unit) {
    val text = when (post) {
        PostUiState.Idle -> return
        PostUiState.Sending -> stringResource(R.string.page_action_sending)
        is PostUiState.Done -> when (post.kind) {
            ComposeKind.NEW_THREAD -> stringResource(R.string.discussion_posted_thread)
            ComposeKind.COMMENT -> stringResource(R.string.discussion_posted_comment)
        }
        is PostUiState.Unconfirmed -> when (post.kind) {
            ComposeKind.NEW_THREAD -> stringResource(R.string.discussion_unconfirmed_thread)
            ComposeKind.COMMENT -> stringResource(R.string.discussion_unconfirmed_comment)
        }
        is PostUiState.Failed -> post.reason.text()
    }
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        SelectionContainer {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = if (post is PostUiState.Failed || post is PostUiState.Unconfirmed) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
        }
        if (post !is PostUiState.Sending) {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.page_action_dismiss)) }
        }
    }
    HorizontalDivider()
}

/**
 * Yksi viesti. Rungon linkit ovat napautettavia (Tommin päätös 21.9.2026, `docs/UI.md`):
 * ulkoinen osoite avaa laitteen selaimen kuten Infon Links-rivit, sivuston oma polku
 * porautuu sovelluksessa, ja muunlainen href jää tekstiksi koska sitä ei ole mitattu.
 * Linkki on primary-värinen ja alleviivattu, jotta napautettavuus näkyy.
 */
/** Sivuston `New From Here` -otsakkeen väri (`<FONT COLOR=#FF0000>`, `forum_read.html`). */
private val SITE_NEW_RED = Color(0xFFFF0000)

@Composable
private fun PostView(post: ForumPost, onOpenPage: (String) -> Unit) {
    val body = forumBodyText(post.body, post.links, onOpenPage)
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        // `LinkAnnotation.Url` avaa osoitteen `LocalUriHandler`in kautta, sama reitti
        // kuin Infon Links-sivulla. Runko on maalattavissa (Tommin tilaus 8.11.2026), ja
        // linkin napautus toimii valinnan sisälläkin.
        SelectionContainer {
            Text(text = body, style = MaterialTheme.typography.bodyMedium)
        }
        // Tekijä ja aika sivun omana allekirjoituksena rungon alla, kuten sivullakin.
        // Pitkä painallus allekirjoituksella avaa pelaajavalikon (`PlayerMenu.kt`), ja napautus
        // avaa kirjoittajan profiilin (Tommin tilaus 2.11.2026). Ilman polkua napautus ei tee mitään.
        val authorPath = post.author.profilePath
        PlayerMenuBox(
            name = post.author.name,
            profilePath = authorPath,
            onClick = authorPath?.let { path -> { onOpenPage(path) } },
        ) {
        Text(
            text = textWithPlayerColor(
                stringResource(
                    R.string.discussion_posted_by,
                    post.author.displayName,
                    post.postedAtText.orEmpty(),
                ),
                post.author.name,
                post.author.userId,
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        }
    }
}

/**
 * Viestin tai esikatselun runko linkkeineen. Yksi funktio, jotta esikatselu näyttää samalta
 * kuin sama teksti julkaistuna ketjussa.
 */
@Composable
private fun forumBodyText(
    text: String,
    links: List<ForumBodyLink>,
    onOpenPage: (String) -> Unit,
): AnnotatedString {
    val linkStyle = TextLinkStyles(
        style = SpanStyle(
            color = MaterialTheme.colorScheme.primary,
            textDecoration = TextDecoration.Underline,
        ),
    )
    return buildAnnotatedString {
        var cursor = 0
        links.sortedBy { it.start }.forEach { link ->
            if (link.start < cursor || link.end > text.length) return@forEach
            append(text, cursor, link.start)
            val annotation = when {
                link.href.startsWith("http://") || link.href.startsWith("https://") ->
                    LinkAnnotation.Url(link.href, linkStyle)
                link.href.startsWith("/") ->
                    LinkAnnotation.Clickable(link.href, linkStyle) { onOpenPage(link.href) }
                else -> null
            }
            if (annotation == null) {
                append(text, link.start, link.end)
            } else {
                withLink(annotation) { append(text, link.start, link.end) }
            }
            cursor = link.end
        }
        append(text, cursor, text.length)
    }
}

@Composable
private fun CenteredNote(text: String) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        SelectionContainer {
            Text(text = text, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

