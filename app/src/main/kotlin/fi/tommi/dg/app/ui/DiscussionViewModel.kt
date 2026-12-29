package fi.tommi.dg.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import fi.tommi.dg.app.FormSender
import fi.tommi.dg.app.PageFetcher
import fi.tommi.dg.domain.ForumArchivePage
import fi.tommi.dg.domain.ForumBoard
import fi.tommi.dg.domain.ForumComposePage
import fi.tommi.dg.domain.ForumIndex
import fi.tommi.dg.domain.ForumMonthLink
import fi.tommi.dg.domain.ForumPreview
import fi.tommi.dg.domain.ForumThread
import fi.tommi.dg.domain.ForumThreadPage
import fi.tommi.dg.domain.postOrdinalOf
import fi.tommi.dg.net.DgResponse
import fi.tommi.dg.scrape.DgPages
import fi.tommi.dg.scrape.ForumParser
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Ketjulistan tila. Sama kaava kuin [LoungeUiState]lla, syyt siellä.
 */
sealed interface DiscussionUiState {

    /** Palstan polkua ei ole vielä luettu Top Pagen navigointipalkista. */
    data object NoPath : DiscussionUiState

    data object Loading : DiscussionUiState

    data class Loaded(
        val index: ForumIndex,
        /** Milloin [index] luettiin sivustolta; päivityksen yritys ei muuta tätä ([RefreshedLine]). */
        val readAtEpochMillis: Long,
        val refreshing: Boolean = false,
    ) : DiscussionUiState

    /** 200 OK, mutta sivu ei ole palstan indeksi. */
    data object NotAForumPage : DiscussionUiState

    data class Failed(val reason: Failure) : DiscussionUiState

    /** Istunto ei kelvannut. Tunnusten poisto kuuluu [TopViewModel]ille. */
    data object SessionExpired : DiscussionUiState, SessionExpiredState
}

/**
 * Avatun ketjun tila. Null [DiscussionViewModel.thread]issa tarkoittaa ettei ketjua ole
 * auki ja ruudulla on lista.
 */
sealed interface ThreadUiState {

    /** [origin] on listan rivi, jotta otsikko on ruudulla jo latauksen aikana. */
    data class Loading(val origin: ForumThread) : ThreadUiState

    /**
     * [startIndex] on se viesti (paikka [ForumThreadPage.posts]issa) josta lista avautuu
     * ylimpänä. Avattaessa se on sivuston oma lukukohta, kommentin jälkeen oma viesti, ja
     * kumpikin on se mihin selain sivun omasta linkistä hyppää (testaajapalaute 13.10.2026).
     */
    data class Loaded(val page: ForumThreadPage, val startIndex: Int = 0) : ThreadUiState

    /** 200 OK, mutta sivu ei ole ketju. */
    data object NotAThread : ThreadUiState

    data class Failed(val reason: Failure) : ThreadUiState
}

/**
 * Kuukausiarkiston tila. Null [DiscussionViewModel.archive]ssa tarkoittaa että ruudulla on
 * indeksi. Arkisto on oma kerroksensa eikä indeksin tila, koska indeksi jää sen alle
 * odottamaan paluuta eikä sitä haeta uudelleen.
 */
sealed interface ArchiveUiState {

    /** [monthLabel] on tunnettu vain kuukautta vaihdettaessa, ei arkistoa avattaessa. */
    data class Loading(val monthLabel: String?) : ArchiveUiState

    data class Loaded(val page: ForumArchivePage) : ArchiveUiState

    /** 200 OK, mutta sivu ei ole kuukausiarkisto. */
    data object NotAnArchive : ArchiveUiState

    data class Failed(val reason: Failure) : ArchiveUiState
}

/** Kumpi lomake on auki: uusi ketju indeksiltä vai kommentti avattuun ketjuun. */
enum class ComposeKind { NEW_THREAD, COMMENT }

/**
 * Kirjoituslomakkeen tila. Null [DiscussionViewModel.compose]ssa tarkoittaa ettei lomake
 * ole auki. Lomake on oma kerroksensa ketjun tai indeksin päällä, joten paluu ei hae
 * mitään uudelleen.
 */
sealed interface ComposeUiState {
    val kind: ComposeKind

    data class Loading(override val kind: ComposeKind) : ComposeUiState

    data class Loaded(override val kind: ComposeKind, val page: ForumComposePage) : ComposeUiState

    /** 200 OK, mutta sivu ei ole kirjoituslomake. */
    data class NotAForm(override val kind: ComposeKind) : ComposeUiState

    data class Failed(override val kind: ComposeKind, val reason: Failure) : ComposeUiState
}

/**
 * Esikatselun tila. Null [DiscussionViewModel.preview]issa tarkoittaa että ruudulla on
 * lomake. Esikatselu on lomakkeen päällä oleva kerros eikä lomakkeen tila, koska `Edit`
 * palaa samaan lomakkeeseen luonnoksineen (Tommin valinta 14.10.2026, `docs/UI.md`).
 */
sealed interface PreviewUiState {
    data object Loading : PreviewUiState

    data class Loaded(val preview: ForumPreview) : PreviewUiState

    /** 200 OK, mutta sivu ei ole esikatselu. */
    data object NotAPreview : PreviewUiState

    data class Failed(val reason: Failure) : PreviewUiState
}

/**
 * Lähetyksen tila. Sama kaava kuin luovutuksella (`ResignUiState`): vastaussivua ei ole
 * mitattu, joten onnistuminen luetaan sisällöstä eikä vastauksesta. Kommentilla todiste on
 * lähetetty teksti uudelleen haetussa ketjussa, uudella ketjulla otsikko indeksin rivillä.
 */
sealed interface PostUiState {
    data object Idle : PostUiState

    data object Sending : PostUiState

    data class Done(val kind: ComposeKind) : PostUiState

    /** Sivusto vastasi, mutta sisältöä ei löytynyt tai sivua ei voitu lukea. */
    data class Unconfirmed(val kind: ComposeKind) : PostUiState

    data class Failed(val reason: Failure) : PostUiState
}

/**
 * Ketjun piilotuksen tila. Sama kaava kuin [PostUiState]lla: vastaussivua ei ole mitattu,
 * joten onnistuminen luetaan uudelleen haetusta indeksistä. Todiste on se, ettei millään
 * rivillä ole enää piilotetun ketjun `Hide`-linkkiä; piilotettujen näkymässä rivi jää
 * listaan ilman linkkiä, tavallisessa se katoaa.
 */
sealed interface HideUiState {
    data object Idle : HideUiState

    /** [path] on piilotettavan rivin `Hide`-linkki, jotta ruutu tietää minkä rivin nappi odottaa. */
    data class Sending(val path: String) : HideUiState

    /** Sivusto vastasi, mutta rivillä on yhä Hide-linkki tai indeksiä ei voitu lukea. */
    data object Unconfirmed : HideUiState

    data class Failed(val reason: Failure) : HideUiState
}

/**
 * Keskustelupalstan näkymämalli.
 *
 * ~~**Konstruktorissa ei ole `FormSender`iä, ja se on väite:** tämä ruutu ei voi tehdä
 * sivustolla mitään.~~ Rajaus purettiin 3.9.2026 Tommin päätöksellä (`docs/UI.md`, *Forum-
 * välilehti: uusi ketju ja kommentti*): malli saa [FormSender]in, ja sen ainoat käyttökohteet
 * ovat sivun omat kirjoituslomakkeet ([post]). Haut ovat yhä pelkkää lukua. Ketjun lukeminen
 * ei kuluta mitään: New-merkit seuraavat sivuston omaa lukutilaa, joka päivittyy luvun
 * myötä, mutta itse viestit säilyvät palstalla toisin kuin jonon viestit.
 *
 * **Luonnos asuu täällä eikä ruudussa**, jotta se selviää kierrosta ja epäonnistuneesta
 * lähetyksestä: palstan viestiä ei voi korjata jälkikäteen (`SUBSTANSSI.md` kohta 59), joten
 * sen kirjoittamiseen käytetty aika on arvokasta eikä sitä hukata.
 *
 * Polku tulee virtana samasta syystä kuin [MessagesViewModel]illa ja [LoungeViewModel]illa.
 */
class DiscussionViewModel(
    private val pages: PageFetcher,
    private val forms: FormSender,
    forumPathUpstream: Flow<String?>,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    /** Haun hetki [RefreshedLine]lle; testi antaa oman kellonsa. */
    private val now: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    private val _path = MutableStateFlow<String?>(null)

    /**
     * Käyttäjän valitsema palsta, joka voittaa yläjuoksun polun. Ilman tätä Top Pagen
     * uusi lataus vaihtaisi palstan hiljaa takaisin Generaliksi kesken lukemisen, koska
     * yläjuoksu tuntee vain sen.
     */
    private var chosenPath: String? = null

    private val _state = MutableStateFlow<DiscussionUiState>(DiscussionUiState.NoPath)
    val state: StateFlow<DiscussionUiState> = _state.asStateFlow()

    private val _thread = MutableStateFlow<ThreadUiState?>(null)
    val thread: StateFlow<ThreadUiState?> = _thread.asStateFlow()

    private val _archive = MutableStateFlow<ArchiveUiState?>(null)
    val archive: StateFlow<ArchiveUiState?> = _archive.asStateFlow()

    private val _compose = MutableStateFlow<ComposeUiState?>(null)
    val compose: StateFlow<ComposeUiState?> = _compose.asStateFlow()

    private val _post = MutableStateFlow<PostUiState>(PostUiState.Idle)
    val post: StateFlow<PostUiState> = _post.asStateFlow()

    private val _preview = MutableStateFlow<PreviewUiState?>(null)
    val preview: StateFlow<PreviewUiState?> = _preview.asStateFlow()

    private val _hide = MutableStateFlow<HideUiState>(HideUiState.Idle)
    val hide: StateFlow<HideUiState> = _hide.asStateFlow()

    /** Avoinna olevan lomakkeen otsikko luonnoksena. Tyhjä kommentilla. */
    private val _draftTitle = MutableStateFlow("")
    val draftTitle: StateFlow<String> = _draftTitle.asStateFlow()

    /** Avoinna olevan lomakkeen runko luonnoksena. */
    private val _draftComment = MutableStateFlow("")
    val draftComment: StateFlow<String> = _draftComment.asStateFlow()

    /**
     * Luonnokset lomakkeen polun mukaan. Polku on avain siksi että uuden ketjun teksti ei
     * saa ilmestyä kommenttikenttään eikä yhden ketjun kommentti toiseen ketjuun; mitattu
     * laitteella 3.9.2026, kun yksi yhteinen luonnos teki juuri niin.
     */
    private val drafts = mutableMapOf<String, Pair<String, String>>()

    /** Avoinna olevan lomakkeen polku, luonnosten avain. */
    private var composePath: String? = null

    /** Avatun ketjun polku, jotta ketju voidaan hakea uudelleen kommentin jälkeen. */
    private var openThreadPath: String? = null

    /**
     * Sivun oma palstarivi. Erillään [state]sta, jotta segmenttirivi pysyy ruudulla myös
     * palstan latautuessa: latauksen ajan ei ole indeksiä josta lukea.
     */
    private val _boards = MutableStateFlow<List<ForumBoard>>(emptyList())
    val boards: StateFlow<List<ForumBoard>> = _boards.asStateFlow()

    /** Valitun palstan nimi. Ladatulla sivulla se on se palsta jolla ei ole polkua. */
    private val _selectedBoard = MutableStateFlow<String?>(null)
    val selectedBoard: StateFlow<String?> = _selectedBoard.asStateFlow()

    init {
        viewModelScope.launch {
            forumPathUpstream.collect { path ->
                if (chosenPath == null) _path.value = path
                if (path != null && _state.value is DiscussionUiState.NoPath) fetch()
            }
        }
    }

    fun refresh() = fetch()

    /**
     * Vaihtaa palstaa. Polku on sivun oma linkki, ja näkyvillä olevalla palstalla sitä ei
     * ole lainkaan, joten napautus siihen ei tee mitään.
     */
    fun selectBoard(board: ForumBoard) {
        val path = board.path ?: return
        chosenPath = path
        _path.value = path
        // Arkisto kuuluu palstaan: toisen palstan kuukausisivu jäisi ruudulle väärän
        // segmentin alle, ja sen ketjut olisivat eri palstan ketjuja.
        _archive.value = null
        // Valinta näkyy heti eikä vasta latauksen jälkeen; ladattu sivu vahvistaa sen.
        _selectedBoard.value = board.name
        fetch()
    }

    // Epäonnistunut päivitys saa korvata näkyvän sisällön virheruudulla: valinta eikä
    // vuoto, ks. perustelu `LoungeViewModel.read`.
    private fun fetch(keepOnFailure: Boolean = false) {
        val path = _path.value ?: run {
            _state.value = DiscussionUiState.NoPath
            return
        }
        _state.value = when (val current = _state.value) {
            is DiscussionUiState.Loaded -> current.copy(refreshing = true)
            else -> DiscussionUiState.Loading
        }
        val shown = _state.value as? DiscussionUiState.Loaded
        viewModelScope.launch {
            val next = withContext(io) {
                when (val response = pages.fetch(path)) {
                    is DgResponse.Ok ->
                        ForumParser.parseIndex(response.html)?.let { index ->
                            if (index.boards.isNotEmpty()) {
                                _boards.value = index.boards
                                _selectedBoard.value = index.boards.firstOrNull { it.path == null }
                                    ?.name
                                    ?: _selectedBoard.value
                            }
                            DiscussionUiState.Loaded(index, now())
                        } ?: DiscussionUiState.NotAForumPage
                    is DgResponse.Offline -> DiscussionUiState.Failed(Failure.Offline)
                    is DgResponse.ServerError ->
                        DiscussionUiState.Failed(Failure.Server(response.code))
                    DgResponse.Sleeping ->
                        DiscussionUiState.Failed(Failure.Sleeping)
                    // Tunnuksia ei poisteta täällä: CredentialsStoren omistaa TopViewModel.
                    DgResponse.AuthFailed -> DiscussionUiState.SessionExpired
                }
            }
            // Vanhentunut istunto näytetään aina, koska lista ei silloin enää päivity mistään.
            val failed = next is DiscussionUiState.Failed || next is DiscussionUiState.NotAForumPage
            _state.value = if (keepOnFailure && shown != null && failed) {
                shown.copy(refreshing = false)
            } else {
                next
            }
        }
    }

    /**
     * Vaihtaa piilotettujen ketjujen näkymää sivun omalla linkillä (`Show Hidden Threads`
     * tai `Hide Hidden Threads`). Linkki valitaan kuten palsta, jotta Top Pagen uusi lataus
     * ei vaihda näkymää takaisin kesken lukemisen.
     */
    fun toggleHidden() {
        val path = (_state.value as? DiscussionUiState.Loaded)?.index?.hiddenTogglePath ?: return
        chosenPath = path
        _path.value = path
        fetch()
    }

    /**
     * Piilottaa ketjun rivin omalla `Hide`-linkillä (Tommin tilaus 22.9.2026). Linkki on
     * sivulla tavallinen GET ilman vahvistusta, ja piilotettu ketju on yhä luettavissa
     * `Show Hidden Threads` -näkymästä, joten sovellus ei lisää vahvistusta. Unhide-linkkiä
     * sivustolla ei ole (mitattu 22.9.2026), eikä sovellus keksi sellaista.
     *
     * Vastaussivua ei ole mitattu. Jos vastaus on indeksi, se kelpaa sellaisenaan; muuten
     * näkyvä palsta haetaan uudelleen. Piilotus menee kerran eikä sitä uusita.
     */
    fun hide(thread: ForumThread) {
        val path = thread.hidePath ?: return
        if (_hide.value is HideUiState.Sending) return

        _hide.value = HideUiState.Sending(path)
        viewModelScope.launch {
            _hide.value = withContext(io) {
                when (val response = pages.fetch(path)) {
                    is DgResponse.Ok -> confirmHide(response.html, path)
                    is DgResponse.Offline -> HideUiState.Failed(Failure.Offline)
                    is DgResponse.ServerError -> HideUiState.Failed(Failure.Server(response.code))
                    DgResponse.Sleeping -> HideUiState.Failed(Failure.Sleeping)
                    DgResponse.AuthFailed -> {
                        _state.value = DiscussionUiState.SessionExpired
                        HideUiState.Idle
                    }
                }
            }
        }
    }

    private fun confirmHide(responseHtml: String, hidePath: String): HideUiState {
        val fresh = ForumParser.parseIndex(responseHtml)
            ?: _path.value?.let { path ->
                (pages.fetch(path) as? DgResponse.Ok)?.let { ForumParser.parseIndex(it.html) }
            }
            ?: return HideUiState.Unconfirmed
        _state.value = DiscussionUiState.Loaded(fresh, now())
        return if (fresh.threads.none { it.hidePath == hidePath }) HideUiState.Idle else HideUiState.Unconfirmed
    }

    /** Piilotusilmoituksen kuittaus. Kesken olevaa ei kuitata pois. */
    fun dismissHide() {
        if (_hide.value !is HideUiState.Sending) _hide.value = HideUiState.Idle
    }

    /**
     * Avaa ketjun. Polku on listan rivin oma `readPath` fragmentteineen; fragmentti ei kulje
     * verkon yli ja OkHttp pudottaa sen itse.
     *
     * **Fragmentti on silti ruudun asia**: se on sivuston muistama viimeinen luettu viesti, ja
     * selain hyppää siihen. Ilman sitä iso ketju avautui joka kerta alusta (testaajapalaute
     * 13.10.2026). Lukukohtaa ei pidetä kirjaa itse, koska sivusto pitää sen jo, myös
     * selaimessa ja muissa sovelluksissa luetusta.
     */
    fun openThread(origin: ForumThread) {
        if (_thread.value is ThreadUiState.Loading) return

        openThreadPath = origin.readPath
        _thread.value = ThreadUiState.Loading(origin)
        viewModelScope.launch {
            _thread.value = withContext(io) {
                when (val response = pages.fetch(origin.readPath)) {
                    is DgResponse.Ok ->
                        ForumParser.parseThread(response.html)
                            ?.let { page ->
                                ThreadUiState.Loaded(
                                    page = page,
                                    startIndex = page.indexOfPost(origin.lastReadOrdinal) ?: 0,
                                )
                            }
                            ?: ThreadUiState.NotAThread
                    is DgResponse.Offline -> ThreadUiState.Failed(Failure.Offline)
                    is DgResponse.ServerError -> ThreadUiState.Failed(Failure.Server(response.code))
                    DgResponse.Sleeping -> ThreadUiState.Failed(Failure.Sleeping)
                    DgResponse.AuthFailed -> {
                        _state.value = DiscussionUiState.SessionExpired
                        null
                    }
                }
            }
        }
    }

    /**
     * Sulkee ketjun ja hakee indeksin uudelleen, jos ketju ehti latautua. Sivusto poistaa
     * New-merkin luetulta ketjulta, mutta ruudulla oli yhä ennen lukua haettu lista
     * (testaajapalaute 9.10.2026). Haku ei kuluta mitään, ja epäonnistunut haku jättää
     * näkyvän listan paikalleen, koska sulkeminen ei ole päivityspyyntö.
     */
    fun closeThread() {
        val read = _thread.value is ThreadUiState.Loaded
        _thread.value = null
        openThreadPath = null
        if (read) fetch(keepOnFailure = true)
    }

    /**
     * Avaa uuden ketjun lomakkeen. Polku on indeksin oma `Add a New Thread` -linkki, ja
     * ilman sitä napautus ei tee mitään: polkua ei koota palstan tunnuksesta.
     */
    fun openNewThread() {
        val path = (_state.value as? DiscussionUiState.Loaded)?.index?.newThreadPath ?: return
        openCompose(ComposeKind.NEW_THREAD, path)
    }

    /** Avaa kommentin lomakkeen avattuun ketjuun sen omasta `Add a Comment` -linkistä. */
    fun openComment() {
        val path = (_thread.value as? ThreadUiState.Loaded)?.page?.addCommentPath ?: return
        openCompose(ComposeKind.COMMENT, path)
    }

    private fun openCompose(kind: ComposeKind, path: String) {
        if (_compose.value is ComposeUiState.Loading || _post.value is PostUiState.Sending) return

        _post.value = PostUiState.Idle
        _preview.value = null
        composePath = path
        val draft = drafts[path]
        _draftTitle.value = draft?.first.orEmpty()
        _draftComment.value = draft?.second.orEmpty()
        _compose.value = ComposeUiState.Loading(kind)
        viewModelScope.launch {
            _compose.value = withContext(io) {
                when (val response = pages.fetch(path)) {
                    is DgResponse.Ok ->
                        ForumParser.parseCompose(response.html)
                            ?.let { ComposeUiState.Loaded(kind, it) }
                            ?: ComposeUiState.NotAForm(kind)
                    is DgResponse.Offline -> ComposeUiState.Failed(kind, Failure.Offline)
                    is DgResponse.ServerError ->
                        ComposeUiState.Failed(kind, Failure.Server(response.code))
                    DgResponse.Sleeping ->
                        ComposeUiState.Failed(kind, Failure.Sleeping)
                    DgResponse.AuthFailed -> {
                        _state.value = DiscussionUiState.SessionExpired
                        null
                    }
                }
            }
        }
    }

    /**
     * Sulkee lomakkeen. Luonnos jää talteen: sulkeminen ei ole hylkäys, ja sama teksti on
     * tarjolla kun lomake avataan seuraavan kerran. Lähetystä ei suljeta kesken.
     */
    fun closeCompose() {
        if (_post.value is PostUiState.Sending) return
        _preview.value = null
        _compose.value = null
    }

    /**
     * Lähettää luonnoksen lomakkeen omalla `Preview`-napilla ja näyttää sivuston vastauksen
     * (Tommin tilaus 14.10.2026). Mitään ei julkaista: mittauksessa ketjun viestimäärä pysyi
     * samana (`ForumPreviewCaptureLiveTest`). Esikatselun aikana luonnosta ei voi muokata,
     * joten esikatselu näyttää juuri sen tekstin, joka lähtee lähetysnapista.
     */
    fun preview() {
        if (_preview.value is PreviewUiState.Loading || _post.value is PostUiState.Sending) return
        val compose = _compose.value as? ComposeUiState.Loaded ?: return
        val submission = compose.page.preview(title = _draftTitle.value, comment = _draftComment.value)
            ?: return

        _preview.value = PreviewUiState.Loading
        viewModelScope.launch {
            val result = withContext(io) {
                when (val response = forms.send(submission)) {
                    is DgResponse.Ok ->
                        ForumParser.parsePreview(response.html)
                            ?.let { PreviewUiState.Loaded(it) }
                            ?: PreviewUiState.NotAPreview
                    is DgResponse.Offline -> PreviewUiState.Failed(Failure.Offline)
                    is DgResponse.ServerError -> PreviewUiState.Failed(Failure.Server(response.code))
                    DgResponse.Sleeping -> PreviewUiState.Failed(Failure.Sleeping)
                    DgResponse.AuthFailed -> {
                        _state.value = DiscussionUiState.SessionExpired
                        null
                    }
                }
            }
            // Edit ehti palata lomakkeelle kesken haun, eikä vastausta tuoda sen päälle.
            if (_preview.value is PreviewUiState.Loading) _preview.value = result
        }
    }

    /** Esikatselun `Edit`: paluu lomakkeelle luonnoksineen. Kesken olevaa lähetystä ei jätetä. */
    fun closePreview() {
        if (_post.value is PostUiState.Sending) return
        _preview.value = null
    }

    fun setDraftTitle(value: String) {
        _draftTitle.value = value
        rememberDraft()
    }

    fun setDraftComment(value: String) {
        _draftComment.value = value
        rememberDraft()
    }

    private fun rememberDraft() {
        val path = composePath ?: return
        drafts[path] = _draftTitle.value to _draftComment.value
    }

    /**
     * Lähettää lomakkeen sivun omalla napilla. Vahvistus on ruudun asia ja edeltää tätä:
     * palstan viestiä ei voi muokata eikä poistaa (`SUBSTANSSI.md` kohta 59), ja dialogi on
     * se hetki ennen lähettämistä jonka sovellus voi tarjota.
     *
     * **Vastaussivua ei ole mitattu** (`docs/KOHDE.md`). Kommentin jälkeen ketju haetaan
     * uudelleen (vastaus kelpaa jos se on ketjusivu) ja lähetetyn tekstin ensimmäisen rivin
     * on löydyttävä sen viesteistä. Uuden ketjun jälkeen indeksi haetaan uudelleen ja
     * otsikon on löydyttävä riveiltä. Muuten tila on [PostUiState.Unconfirmed]. POST menee
     * kerran eikä sitä uusita, koska uusittu runko olisi kaksi viestiä palstalla.
     *
     * Onnistunut lähetys tyhjentää luonnoksen ja sulkee lomakkeen; muu jättää molemmat.
     */
    fun post() {
        if (_post.value is PostUiState.Sending) return
        val compose = _compose.value as? ComposeUiState.Loaded ?: return
        val title = _draftTitle.value
        val comment = _draftComment.value
        val submission = compose.page.write(title = title, comment = comment) ?: return

        _post.value = PostUiState.Sending
        viewModelScope.launch {
            _post.value = withContext(io) {
                when (val response = forms.send(submission)) {
                    is DgResponse.Ok -> when (compose.kind) {
                        ComposeKind.COMMENT -> confirmComment(response.html, comment)
                        ComposeKind.NEW_THREAD -> confirmNewThread(response.html, title.trim())
                    }
                    is DgResponse.Offline -> PostUiState.Failed(Failure.Offline)
                    is DgResponse.ServerError -> PostUiState.Failed(Failure.Server(response.code))
                    DgResponse.Sleeping -> PostUiState.Failed(Failure.Sleeping)
                    DgResponse.AuthFailed -> {
                        _state.value = DiscussionUiState.SessionExpired
                        PostUiState.Idle
                    }
                }
            }
            if (_post.value is PostUiState.Done) {
                composePath?.let(drafts::remove)
                _draftTitle.value = ""
                _draftComment.value = ""
                _preview.value = null
                _compose.value = null
            }
        }
    }

    /**
     * **Kuittaussivu mitattiin 4.9.2026** (fixture `forum_posted.html`), ja se muutti
     * todisteen lajin. Tähän asti onnistuminen luettiin siitä että lähetetty teksti löytyi
     * uudelleen haetusta ketjusta, eli sovelluksen omasta vertailusta. Nyt sivusto sanoo
     * sen itse: vastauksella on linkki `Review your message.` (`DgPages.isForumPostedPage`).
     * Linkin numero on omaa viestiä **edeltävä** viesti eikä oma (mitattu kahdesti: 4.9.2026
     * linkki `#54` ja oma viesti 55, 14.10.2026 linkki `#11` ja oma viesti 12).
     *
     * Ketju haetaan silti uudelleen, koska ruudun on näytettävä oma viesti paikallaan.
     * Ero on siinä mitä tapahtuu kun haku epäonnistuu: kuitattu lähetys on kuitattu, vaikka
     * ruutu jäisi vanhaan. Tekstivertailu jää varareitiksi sille tapaukselle jossa sivusto
     * vastaa jotain muuta kuin mitattua kuittausta.
     */
    private fun confirmComment(responseHtml: String, comment: String): PostUiState {
        val ownPath = DgPages.postedMessagePath(responseHtml)
        val kuitattu = ownPath != null
        val fresh = ForumParser.parseThread(responseHtml)
            ?: openThreadPath?.let { path ->
                (pages.fetch(path) as? DgResponse.Ok)?.let { ForumParser.parseThread(it.html) }
            }
        // Ketju avautuu omasta viestistä, joka on kuittauksen linkin nimeämää viestiä seuraava.
        // Ilman linkkiä se on viimeinen viesti, koska kommentti menee ketjun perään.
        val own = ownPath?.let(::postOrdinalOf)?.plus(1)
        if (fresh != null) {
            _thread.value = ThreadUiState.Loaded(
                page = fresh,
                startIndex = fresh.indexOfPost(own) ?: fresh.posts.lastIndex.coerceAtLeast(0),
            )
        }
        if (kuitattu) return PostUiState.Done(ComposeKind.COMMENT)
        if (fresh == null) return PostUiState.Unconfirmed(ComposeKind.COMMENT)
        // Ensimmäinen ei-tyhjä rivi riittää todisteeksi: sivu rivittää ja kappaleistaa
        // rungon omalla tavallaan, joten koko tekstin vertailu voisi kaatua muotoiluun.
        val probe = comment.lines().map { it.trim() }.firstOrNull { it.isNotEmpty() }.orEmpty()
        val found = probe.isNotEmpty() && fresh.posts.any { it.body.contains(probe) }
        return if (found) PostUiState.Done(ComposeKind.COMMENT) else PostUiState.Unconfirmed(ComposeKind.COMMENT)
    }

    private fun confirmNewThread(responseHtml: String, title: String): PostUiState {
        val fresh = ForumParser.parseIndex(responseHtml)
            ?: _path.value?.let { path ->
                (pages.fetch(path) as? DgResponse.Ok)?.let { ForumParser.parseIndex(it.html) }
            }
            ?: return PostUiState.Unconfirmed(ComposeKind.NEW_THREAD)
        _state.value = DiscussionUiState.Loaded(fresh, now())
        val found = fresh.threads.any { it.title.trim() == title }
        return if (found) PostUiState.Done(ComposeKind.NEW_THREAD) else PostUiState.Unconfirmed(ComposeKind.NEW_THREAD)
    }

    /** Lähetysilmoituksen kuittaus. Lähetystä ei kuitata pois kesken. */
    fun dismissPost() {
        if (_post.value !is PostUiState.Sending) _post.value = PostUiState.Idle
    }

    /**
     * Avaa kuukausiarkiston. Polku on sivun oma `Old Threads` -linkki, eikä sitä koota:
     * `/bg/forum2/<palsta>/month` ilman vuotta on **kuluva** kuukausi, ja sivu kertoo
     * otsikossaan mikä se on.
     */
    fun openArchive(path: String) = loadArchive(path, monthLabel = null)

    /** Vaihtaa kuukautta arkiston omasta luettelosta. */
    fun openMonth(month: ForumMonthLink) = loadArchive(month.path, monthLabel = month.label)

    private fun loadArchive(path: String, monthLabel: String?) {
        if (_archive.value is ArchiveUiState.Loading) return

        _archive.value = ArchiveUiState.Loading(monthLabel)
        viewModelScope.launch {
            _archive.value = withContext(io) {
                when (val response = pages.fetch(path)) {
                    is DgResponse.Ok ->
                        ForumParser.parseArchive(response.html)
                            ?.let { ArchiveUiState.Loaded(it) }
                            ?: ArchiveUiState.NotAnArchive
                    is DgResponse.Offline -> ArchiveUiState.Failed(Failure.Offline)
                    is DgResponse.ServerError ->
                        ArchiveUiState.Failed(Failure.Server(response.code))
                    DgResponse.Sleeping ->
                        ArchiveUiState.Failed(Failure.Sleeping)
                    DgResponse.AuthFailed -> {
                        _state.value = DiscussionUiState.SessionExpired
                        null
                    }
                }
            }
        }
    }

    fun closeArchive() {
        _archive.value = null
    }

    class Factory(
        private val pages: PageFetcher,
        private val forms: FormSender,
        private val forumPathUpstream: Flow<String?>,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            DiscussionViewModel(pages, forms, forumPathUpstream) as T
    }
}

/**
 * Viestin paikka listassa sivun omasta numerosta tai null kun numeroa ei ole tai sitä ei ole
 * sivulla. Haku eikä vähennyslasku, koska numero on sivun ankkuri eikä listan paikka.
 */
private fun ForumThreadPage.indexOfPost(ordinal: Int?): Int? =
    ordinal?.let { n -> posts.indexOfFirst { it.ordinal == n }.takeIf { it >= 0 } }
