package fi.tommi.dg.app.ui

import fi.tommi.dg.app.FormSender
import fi.tommi.dg.app.PageFetcher
import fi.tommi.dg.app.session.MessageFilterStore
import fi.tommi.dg.app.session.PhraseBook
import fi.tommi.dg.app.session.PhraseStore
import fi.tommi.dg.data.DELETED_KEPT_MILLIS
import fi.tommi.dg.data.DeletedMessage
import fi.tommi.dg.data.MarkBook
import fi.tommi.dg.data.ReminderBook
import fi.tommi.dg.domain.FormMethod
import fi.tommi.dg.domain.Message
import fi.tommi.dg.domain.MessageSource
import fi.tommi.dg.domain.Phrase
import fi.tommi.dg.domain.FormSubmission
import fi.tommi.dg.domain.ReplyForm
import fi.tommi.dg.net.DgResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Viestiruudun näkymämalli, ja ennen kaikkea ne neljä ehtoa jotka suojaavat peruuttamatonta
 * tekoa: haku vain pyynnöstä, osoite luettuna, yksi kerrallaan, kirjoitus ennen näyttöä.
 *
 * HTML on synteettistä samasta syystä kuin `BoardViewModelTest`issä: jäsennystarkkuutta
 * koskevat väitteet asuvat core-scrapessa aitoja palvelintavuja vasten, ja nämä testit
 * väittävät vain haarautumisesta ja siitä mitä polkuja pyydettiin.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MessagesViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    /** Kirjaa jokaisen pyydetyn polun, jotta testi voi väittää mitä EI haettu. */
    private class RecordingFetcher(var answer: (String) -> DgResponse) : PageFetcher {
        val requested = mutableListOf<String>()
        override fun fetch(path: String): DgResponse {
            requested += path
            return answer(path)
        }
    }

    /**
     * Kirjaa jokaisen lähetetyn lomakkeen, jotta testi voi väittää mitä EI lähetetty.
     *
     * Sama muoto kuin [RecordingFetcher]illa ja samasta syystä: lähetys on peruuttamaton
     * teko, joten vahvimmat väitteet koskevat sitä ettei sitä tapahtunut.
     */
    private class RecordingSender(var answer: (FormSubmission) -> DgResponse) : FormSender {
        val sent = mutableListOf<FormSubmission>()
        override fun send(submission: FormSubmission): DgResponse {
            sent += submission
            return answer(submission)
        }
    }

    private val dao = FakeArchive()

    @Before
    fun asetaDispatcher() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun palautaDispatcher() {
        Dispatchers.resetMain()
    }

    /** Otteluluettelon kertoma polku. Testi voi siirtää sen arvoa kesken ajon. */
    private val upstream = MutableStateFlow<String?>(JONO)

    /** Suodattimen säilö muistissa, jotta testi voi väittää mitä talletettiin. */
    private class FakeFilterStore(private var stored: String? = null) : MessageFilterStore {
        override fun get(): String? = stored
        override fun save(opponent: String?) {
            stored = opponent
        }
    }

    /** Fraasien säilö muistissa. Alkaa oletuksesta kuten uusi asennus. */
    private class FakePhraseStore(var stored: List<Phrase> = Phrase.fromPositions(PhraseStore.DEFAULT)) : PhraseStore {
        var saves = 0
        override fun get(): List<Phrase> = stored
        override fun save(phrases: List<Phrase>) {
            stored = phrases
            saves++
        }
    }

    private fun malli(
        fetcher: RecordingFetcher,
        queuePath: String? = JONO,
        sender: RecordingSender = RecordingSender { DgResponse.Ok(KUITTAUS) },
        filterStore: MessageFilterStore = FakeFilterStore(),
        phraseStore: PhraseStore = FakePhraseStore(),
        reminders: ReminderBook = FakeReminders(),
        marks: MarkBook = FakeMarks(),
    ) = MessagesViewModel(
        pages = fetcher,
        forms = sender,
        archive = dao,
        queuePathUpstream = upstream.also { it.value = queuePath },
        now = { HETKI },
        self = { OMA_NIMI },
        filterStore = filterStore,
        phraseBook = PhraseBook(phraseStore),
        reminders = reminders,
        marks = marks,
        io = dispatcher,
    )

    // --- Ehto 1: haku vain käyttäjän pyynnöstä ---

    @Test
    fun `ruudun avaaminen ei hae jonosta mitaan`() {
        // Vahvin väite jonka tämä luokka voi tehdä. Muut näkymämallit hakevat käynnistyessään,
        // ja juuri se olisi tässä ruudussa kohteen syöminen ilman että kukaan pyysi.
        val fetcher = RecordingFetcher { DgResponse.Ok(PIKAVIESTI) }
        val malli = malli(fetcher)

        runTest(dispatcher) { advanceUntilIdle() }

        assertTrue("Pyyntö lähti ilman että sitä pyydettiin", fetcher.requested.isEmpty())
        assertEquals(QueueUiState.Idle, malli.queue.value)
        assertEquals(0, dao.rows.value.size)
    }

    @Test
    fun `ilman linkkia ei haeta mitaan`() {
        // Osoitetta ei koota. Ilman sivun antamaa linkkiä hakua ei ole, eikä nappia näytetä.
        val fetcher = RecordingFetcher { DgResponse.Ok(PIKAVIESTI) }
        val malli = malli(fetcher, queuePath = null)

        runTest(dispatcher) {
            // Luettelon polku saapuu virtana, joten se on annettava mallille ennen kuin
            // nappia painetaan. Sama järjestys kuin oikeassa ruudussa.
            advanceUntilIdle()
            malli.fetchNext()
            advanceUntilIdle()
        }

        assertTrue(fetcher.requested.isEmpty())
        assertEquals(QueueUiState.Idle, malli.queue.value)
    }

    // --- Ehto 2: osoite luetaan sivulta ---

    @Test
    fun `myohassa saapuva polku ei jaa huomaamatta`() {
        // Mitattu vikamuoto 9.8.2026: ruutu luki polun kerran avautuessaan, joten ruudun
        // avaaminen ennen kuin luettelo oli latautunut jätti napin pois ja ruutu sanoi ettei
        // mitään odota. Hiljainen väärä nolla, eli se suunta jossa virhe luetaan vastaukseksi.
        val malli = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) }, queuePath = null)

        runTest(dispatcher) {
            advanceUntilIdle()
            assertEquals(null, malli.queuePath.value)

            upstream.value = JONO
            advanceUntilIdle()
        }

        assertEquals(JONO, malli.queuePath.value)
    }

    @Test
    fun `ilmoituksen katoaminen vie napin`() {
        // Toinen suunta samasta säännöstä. Otteluluettelo on se joka tietää onko jotain
        // odottamassa, joten ruutu seuraa sitä eikä muista omaa käsitystään.
        val malli = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) })

        runTest(dispatcher) {
            advanceUntilIdle()
            upstream.value = null
            advanceUntilIdle()
        }

        assertEquals(null, malli.queuePath.value)
    }

    @Test
    fun `haku osuu tasmalleen siihen polkuun jonka sivu antoi`() {
        val fetcher = RecordingFetcher { DgResponse.Ok(PIKAVIESTI) }
        val malli = malli(fetcher)

        runTest(dispatcher) {
            // Luettelon polku saapuu virtana, joten se on annettava mallille ennen kuin
            // nappia painetaan. Sama järjestys kuin oikeassa ruudussa.
            advanceUntilIdle()
            malli.fetchNext()
            advanceUntilIdle()
        }

        assertEquals(listOf(JONO), fetcher.requested)
    }

    @Test
    fun `seuraava haku kayttaa sivun omaa next-linkkia`() {
        val fetcher = RecordingFetcher { DgResponse.Ok(PIKAVIESTI) }
        val malli = malli(fetcher)

        runTest(dispatcher) {
            // Luettelon polku saapuu virtana, joten se on annettava mallille ennen kuin
            // nappia painetaan. Sama järjestys kuin oikeassa ruudussa.
            advanceUntilIdle()
            malli.fetchNext()
            advanceUntilIdle()
            malli.fetchNext()
            advanceUntilIdle()
        }

        // Jälkimmäinen polku on juuri haetun sivun `Next >>`, ei ensimmäisen toisto eikä
        // koottu osoite.
        assertEquals(listOf(JONO, SEURAAVA), fetcher.requested)
    }

    // --- Ehto 3: yksi kerrallaan ---

    @Test
    fun `kaksoisnapautus ei kuluta kahta kohdetta`() {
        val fetcher = RecordingFetcher { DgResponse.Ok(PIKAVIESTI) }
        val malli = malli(fetcher)

        runTest(dispatcher) {
            // Luettelon polku saapuu virtana, joten se on annettava mallille ennen kuin
            // nappia painetaan. Sama järjestys kuin oikeassa ruudussa.
            advanceUntilIdle()
            malli.fetchNext()
            malli.fetchNext()
            advanceUntilIdle()
        }

        assertEquals(listOf(JONO), fetcher.requested)
        assertEquals(1, dao.rows.value.size)
    }

    // --- Ehto 4: kirjoitus ennen näyttöä ---

    @Test
    fun `viesti on kannassa siina hetkessa kun se on tilassa`() {
        val fetcher = RecordingFetcher { DgResponse.Ok(PIKAVIESTI) }
        val malli = malli(fetcher)

        runTest(dispatcher) {
            // Luettelon polku saapuu virtana, joten se on annettava mallille ennen kuin
            // nappia painetaan. Sama järjestys kuin oikeassa ruudussa.
            advanceUntilIdle()
            malli.fetchNext()
            advanceUntilIdle()
        }

        val tila = malli.queue.value
        assertTrue("Tila ei ollut Saved: $tila", tila is QueueUiState.Saved)
        val viesti = (tila as QueueUiState.Saved).message
        assertEquals(MessageSource.QUICK_MESSAGE, viesti.source)
        assertEquals("Great match!", viesti.body)
        assertEquals(listOf(viesti.id), dao.rows.value.map { it.id })
        // Tilikohtainen arkisto (16.9.2026): haettu viesti kirjataan kirjautuneelle tilille,
        // jotta toisella tilillä kirjautunut ei näe sitä eikä vie sitä tiedostoonsa.
        assertEquals(listOf(OMA_NIMI), dao.accounts)
    }

    @Test
    fun `vienti nimeaa tilin jonka arkisto se on`() {
        val malli = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) })

        runTest(dispatcher) {
            val json = malli.exportJson(HETKI)

            assertTrue(json.contains("\"account\": \"$OMA_NIMI\""))
        }
    }

    // --- Tuonti (Tommin tilaus 16.9.2026: laajennus muistutuksiin ja fraaseihin, vain lisää) ---

    /** Selainsivujen tiedosto sellaisena kuin käyttäjäskripti sen kirjoittaa (13.12.2026). */
    private fun sivutiedosto(vararg sivut: Pair<Long, String>): String =
        sivutiedostoLahetyksin(*sivut.map { (at, html) -> Triple(at, html, null as Pair<String, String>?) }.toTypedArray())

    /** Versio 2: rivillä voi olla lähetetty teksti (lomakkeen osoite, teksti). */
    private fun sivutiedostoLahetyksin(vararg sivut: Triple<Long, String, Pair<String, String>?>): String {
        fun esc(t: String) = t.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t")
        return sivut.joinToString(",", prefix = "{\"format\":\"dailygammon.pages\",\"version\":2,\"pages\":[", postfix = "]}") { (at, html, sent) ->
            val lahetys = sent?.let { (action, text) -> ",\"sent\":{\"action\":\"${esc(action)}\",\"text\":\"${esc(text)}\"}" }.orEmpty()
            "{\"url\":\"http://dailygammon.com/bg/nextgame\",\"capturedAtEpochMillis\":$at,\"html\":\"${esc(html)}\"$lahetys}"
        }
    }

    @Test
    fun `selaimesta lahetetty oma viesti tuodaan vastaukseksi sivun viestiin`() {
        // Tommin tilaus 13.12.2026: omat viestit selaimesta talteen lähetyksen hetkellä.
        val chat = java.io.File("../core-scrape/src/test/resources/fixtures/chat_thread_says.html").readText()
        val malli = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) })
        val tiedosto = sivutiedostoLahetyksin(
            Triple(1_000L, PIKAVIESTI, null),
            Triple(1_500L, PIKAVIESTI, "/bg/sendmsg/91004" to "thanks!"),
            Triple(2_000L, chat, null),
            Triple(2_500L, chat, "/bg/move/5292855/889" to "gg"),
        )

        runTest(dispatcher) {
            malli.importJson(tiedosto)
            assertEquals(4, (malli.import.value as ImportUiState.Done).messages)
            val rivit = dao.rows.value
            val pika = rivit.single { it.body == "Great match!" }
            val chatViesti = rivit.single { it.body == "just too good for me for sure ..." }
            val vastaus = rivit.single { it.body == "thanks!" }
            val gg = rivit.single { it.body == "gg" }
            assertEquals(OMA_NIMI, vastaus.sender)
            assertEquals("vastapelaaja", vastaus.opponent)
            assertEquals(pika.id, vastaus.replyTo)
            assertEquals(chatViesti.id, gg.replyTo)
            assertEquals(2_500L, gg.receivedAtEpochMillis)

            malli.importJson(tiedosto)
            assertEquals(0, (malli.import.value as ImportUiState.Done).messages)
        }
    }

    @Test
    fun `selaimen sivut tuodaan viesteiksi ja sama chat-sivu kirjoittuu kerran`() {
        // Tommin päätös 13.12.2026: selaimessa luettu viesti tulee arkistoon tuonnilla.
        // Sama lautasivu kahdesti eri hetkellä (selain näytti sen uudelleen) on yksi viesti.
        val chat = java.io.File("../core-scrape/src/test/resources/fixtures/chat_thread_says.html").readText()
        val foorumi = java.io.File("../core-scrape/src/test/resources/fixtures/forum_read.html").readText()
        val malli = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) })
        val tiedosto = sivutiedosto(1_000L to PIKAVIESTI, 2_000L to chat, 3_000L to chat, 4_000L to foorumi)

        runTest(dispatcher) {
            malli.importJson(tiedosto)
            val tulos = malli.import.value as ImportUiState.Done
            assertEquals(2, tulos.messages)
            assertEquals(1, tulos.alreadyHere)
            // Viestitön sivu ei kirjoitu, mutta se ei ole hiljainen.
            assertEquals(1, tulos.unreadable)
            val rivit = dao.rows.value
            assertEquals(setOf("Great match!", "just too good for me for sure ..."), rivit.map { it.body }.toSet())
            assertEquals(2_000L, rivit.single { it.source == MessageSource.GAME_MESSAGE }.receivedAtEpochMillis)

            malli.importJson(tiedosto)
            val toinen = malli.import.value as ImportUiState.Done
            assertEquals(0, toinen.messages)
            assertEquals(2, dao.rows.value.size)
        }
    }

    @Test
    fun `selaimen tuottama versio 2 yhdistaa vastaukset viesteihin`() {
        // `captured_pages_browser_v2.json` on skriptin 2.0 tuottama tiedosto 13.12.2026:
        // fixture-sivut avattiin selaimessa, ja niiltä lähetettiin kaksi chat-vastausta ja
        // yksi pikaviestin vastaus oikeilla klikkauksilla. Sivu ja siltä lähetetty vastaus
        // ovat selaimen sarjallistamina samaa tekstiä, ja vastaus löytää siitä viestinsä.
        val tiedosto = java.io.File("../core-scrape/src/test/resources/fixtures/captured_pages_browser_v2.json").readText()
        val malli = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) })

        runTest(dispatcher) {
            malli.importJson(tiedosto)
            val tulos = malli.import.value as ImportUiState.Done
            assertEquals(5, tulos.messages)
            assertEquals(0, tulos.unreadable)
            val rivit = dao.rows.value
            val chatViesti = rivit.single { it.body == "just too good for me for sure ..." }
            val pika = rivit.single { it.body == "Great match!" }
            assertEquals(chatViesti.id, rivit.single { it.body == "thanks, gg" }.replyTo)
            assertEquals(chatViesti.id, rivit.single { it.body == "see you" }.replyTo)
            val vastaus = rivit.single { it.body == "thank you!" }
            assertEquals(pika.id, vastaus.replyTo)
            assertEquals(OMA_NIMI, vastaus.sender)
        }
    }

    @Test
    fun `tuntematon tiedosto ei ole arkisto eika sivutiedosto`() {
        val malli = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) })
        runTest(dispatcher) {
            malli.importJson("""{"format":"jotain.muuta"}""")
            assertEquals(ImportUiState.NotAnArchive, malli.import.value)
        }
    }

    @Test
    fun `vienti kantaa merkityt asemat ja tuonti lisaa vain puuttuvat`() {
        // Tommin valinta 20.10.2026: merkit arkistotiedostoon muistutusten rinnalle.
        val merkit = FakeMarks()
        val malli = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) }, marks = merkit)
        val peli = fi.tommi.dg.domain.GameKey(fi.tommi.dg.domain.MatchId("5302842"), 8, 7)

        runTest(dispatcher) {
            merkit.add(peli, 377, "recube?", 2_000, fi.tommi.dg.domain.CheckerPosition.START)
            val json = malli.exportJson(HETKI)
            assertTrue(json.contains("recube?"))

            malli.importJson(json)
            assertEquals(0, (malli.import.value as ImportUiState.Done).marks)
            assertEquals(1, merkit.count())

            // Toinen laite: tyhjä kirja saa merkin asemineen.
            val toinenLaite = FakeMarks()
            val toinen = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) }, marks = toinenLaite)
            toinen.importJson(json)
            assertEquals(1, (toinen.import.value as ImportUiState.Done).marks)
            val tuotu = toinenLaite.all().single()
            assertEquals(377, tuotu.moveNumber)
            assertEquals("recube?", tuotu.note)
            assertEquals(fi.tommi.dg.domain.CheckerPosition.START, tuotu.position)
        }
    }

    @Test
    fun `vienti kantaa muistutukset ja fraasit ja tuonti lisaa vain puuttuvat`() {
        val muistutukset = FakeReminders()
        val fraasit = FakePhraseStore()
        val malli = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) }, phraseStore = fraasit, reminders = muistutukset)
        val peli = fi.tommi.dg.domain.GameKey(fi.tommi.dg.domain.MatchId("5302842"), 8, 7)

        runTest(dispatcher) {
            muistutukset.add(peli, "Think about doubling", 2_000)
            malli.addPhrase("gl")
            malli.fetchNext()
            advanceUntilIdle()
            val json = malli.exportJson(HETKI)
            assertTrue(json.contains("Think about doubling"))
            assertTrue(json.contains("\"gl\""))

            // Sama tiedosto takaisin samalle laitteelle: mitään ei kirjoiteta, ja luvut
            // sanovat sen ääneen.
            malli.importJson(json)
            val sama = malli.import.value as ImportUiState.Done
            assertEquals(0, sama.messages)
            assertEquals(0, sama.reminders)
            assertEquals(0, sama.phrases)
            assertEquals(1, sama.alreadyHere)
            assertEquals(1, dao.rows.value.size)
            assertEquals(1, muistutukset.count())

            // Tiedosto jossa on uutta: vain uusi kirjoitetaan, laitteen omat pysyvät.
            val toinen = json
                .replace("Great match!", "Good roll")
                .replace("Think about doubling", "Ask about the bar point")
                .replace("\"gl\"", "\"nice\"")
            malli.importJson(toinen)
            val uusi = malli.import.value as ImportUiState.Done
            assertEquals(1, uusi.messages)
            assertEquals(1, uusi.reminders)
            assertEquals(1, uusi.phrases)
            assertEquals(0, uusi.alreadyHere)
            assertEquals(null, uusi.otherAccount)
            assertEquals(2, dao.rows.value.size)
            assertEquals(listOf(OMA_NIMI, OMA_NIMI), dao.accounts)
            assertEquals(2, muistutukset.count())
            assertEquals(listOf("hi", "gg", "ty gg u2", "gl", "nice"), malli.phrases.value)

            malli.importDismissed()
            assertEquals(ImportUiState.Idle, malli.import.value)
        }
    }

    @Test
    fun `toisen tilin tiedosto kirjataan sille tilille ja ruutu saa nimen`() {
        val malli = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) })

        runTest(dispatcher) {
            malli.fetchNext()
            advanceUntilIdle()
            val json = malli.exportJson(HETKI)
                .replace("\"account\": \"$OMA_NIMI\"", "\"account\": \"toinen\"")
                .replace("Great match!", "Good roll")

            malli.importJson(json)

            val tulos = malli.import.value as ImportUiState.Done
            assertEquals(1, tulos.messages)
            assertEquals("toinen", tulos.otherAccount)
            assertEquals(listOf(OMA_NIMI, "toinen"), dao.accounts)
        }
    }

    @Test
    fun `vanha tiedosto ilman tilia kirjataan kirjautuneelle`() {
        val malli = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) })

        runTest(dispatcher) {
            malli.fetchNext()
            advanceUntilIdle()
            val json = malli.exportJson(HETKI)
                .replace("\"account\": \"$OMA_NIMI\"", "\"account\": null")
                .replace("Great match!", "Good roll")

            malli.importJson(json)

            assertEquals(null, (malli.import.value as ImportUiState.Done).otherAccount)
            assertEquals(listOf(OMA_NIMI, OMA_NIMI), dao.accounts)
        }
    }

    @Test
    fun `muu tiedosto ei kirjoita mitaan`() {
        val malli = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) })

        runTest(dispatcher) {
            malli.importJson("{\"format\": \"jokin.muu\"}")

            assertEquals(ImportUiState.NotAnArchive, malli.import.value)
            assertTrue(dao.rows.value.isEmpty())
        }
    }

    // --- Jonossa oli jotain muuta ---

    @Test
    fun `lauta jonossa ei tallenna mitaan`() {
        // Tavallinen tilanne eikä vika: sama osoite tarjoilee myös pelilautoja. Väärin
        // tallennettuna se olisi valeviesti arkistossa, eikä kulunutta kohdetta saa takaisin
        // tarkistamaan mikä se oli.
        val fetcher = RecordingFetcher { DgResponse.Ok(lauta()) }
        val malli = malli(fetcher)

        runTest(dispatcher) {
            // Luettelon polku saapuu virtana, joten se on annettava mallille ennen kuin
            // nappia painetaan. Sama järjestys kuin oikeassa ruudussa.
            advanceUntilIdle()
            malli.fetchNext()
            advanceUntilIdle()
        }

        assertEquals(QueueUiState.NotAMessage(NotAMessageKind.Board), malli.queue.value)
        assertEquals(0, dao.rows.value.size)
    }

    @Test
    fun `lauta jonossa tarkoittaa etta viestit on luettu`() {
        // Mitattu 18.9.2026 (sessio-18-9-ilta3): viestin jälkeen kolme painallusta toi saman
        // laudan, koska lauta pysyy jonossa kunnes se on pelattu. Polku pois ja luettelon
        // ilmoitus pyyhitään kutsujan kautta, jottei ruutu kutsu painamaan uudelleen.
        val fetcher = RecordingFetcher { DgResponse.Ok(lauta()) }
        var pyyhitty = 0
        val malli = MessagesViewModel(
            pages = fetcher,
            forms = RecordingSender { DgResponse.Ok(KUITTAUS) },
            archive = dao,
            queuePathUpstream = upstream.also { it.value = JONO },
            onMessagesDrained = { pyyhitty++ },
            now = { HETKI },
            self = { OMA_NIMI },
            filterStore = FakeFilterStore(),
            phraseBook = PhraseBook(FakePhraseStore()),
            reminders = FakeReminders(),
            marks = FakeMarks(),
            io = dispatcher,
        )

        runTest(dispatcher) {
            advanceUntilIdle()
            malli.fetchNext()
            advanceUntilIdle()
        }

        assertEquals(1, pyyhitty)
        assertEquals(null, malli.queuePath.value)
    }

    @Test
    fun `tuntematon sivu ei tallenna mitaan`() {
        val fetcher = RecordingFetcher { DgResponse.Ok("<html><body><p>Ei mitään</p></body></html>") }
        val malli = malli(fetcher)

        runTest(dispatcher) {
            // Luettelon polku saapuu virtana, joten se on annettava mallille ennen kuin
            // nappia painetaan. Sama järjestys kuin oikeassa ruudussa.
            advanceUntilIdle()
            malli.fetchNext()
            advanceUntilIdle()
        }

        assertEquals(QueueUiState.NotAMessage(NotAMessageKind.Unreadable), malli.queue.value)
        assertEquals(0, dao.rows.value.size)
    }

    @Test
    fun `tyhja jono vie napin eika tallenna mitaan`() {
        // Sivusto vastaa tyhjaan jonoon otteluluettelolla (Tommin havainto 18.9.2026).
        // Ilman omaa tilaa se luettiin tuntemattomaksi sivuksi, ja nappi jai paikalleen
        // vaikka mitaan ei odottanut.
        val fetcher = RecordingFetcher { DgResponse.Ok(TOP_PAGE_TYHJA) }
        val malli = malli(fetcher)

        runTest(dispatcher) {
            advanceUntilIdle()
            malli.fetchNext()
            advanceUntilIdle()
        }

        assertEquals(QueueUiState.Empty, malli.queue.value)
        assertEquals(null, malli.queuePath.value)
        assertEquals(0, dao.rows.value.size)
    }

    @Test
    fun `tuntematon otsikko tallennetaan silti`() {
        // Vastapari edelliselle, ja tässä on koko 9.8.2026 tehdyn sopimusmuutoksen arvo:
        // sivu jäsentyi viestiksi mutta otsikkoa ei tunnistettu. Se tallennetaan lajilla
        // UNKNOWN otsikko tallessa, koska toista tilaisuutta ei tule.
        val fetcher = RecordingFetcher { DgResponse.Ok(TUNTEMATON) }
        val malli = malli(fetcher)

        runTest(dispatcher) {
            // Luettelon polku saapuu virtana, joten se on annettava mallille ennen kuin
            // nappia painetaan. Sama järjestys kuin oikeassa ruudussa.
            advanceUntilIdle()
            malli.fetchNext()
            advanceUntilIdle()
        }

        val tila = malli.queue.value
        assertTrue("Tila ei ollut Saved: $tila", tila is QueueUiState.Saved)
        val viesti = (tila as QueueUiState.Saved).message
        assertEquals(MessageSource.UNKNOWN, viesti.source)
        assertEquals("You have received something entirely new", viesti.rawHeader)
        assertEquals(1, dao.rows.value.size)
    }

    @Test
    fun `sivuston ilmoitusta ei tallenneta mutta se nakyy`() {
        // Tommin päätös 16.8.2026: tiedotteita tulee muutama päivässä, ja kuukausia
        // vanhassa arkistossa ne hukuttaisivat sen yksityisen keskustelun jonka vuoksi
        // sovellus on olemassa.
        val malli = malli(RecordingFetcher { DgResponse.Ok(TIEDOTE) })

        runTest(dispatcher) {
            // Luettelon polku saapuu virtana, joten se on annettava mallille ennen kuin
            // nappia painetaan. Sama järjestys kuin oikeassa ruudussa.
            advanceUntilIdle()
            malli.fetchNext()
            advanceUntilIdle()
        }

        val tila = malli.queue.value
        assertTrue("Tila ei ollut Announcement: ${'$'}tila", tila is QueueUiState.Announcement)
        assertEquals(MessageSource.ANNOUNCEMENT, (tila as QueueUiState.Announcement).message.source)
        // Kanta pysyi tyhjänä. Tämä on koko päätöksen mitattava puoli.
        assertEquals(0, dao.rows.value.size)
        // **Teksti kulkee silti tilan mukana**, koska haku kulutti kohteen sivustolla eikä
        // pudotettua saa takaisin. Ilman tätä ehtoa päätös olisi hiljainen hävitys.
        assertEquals(
            true,
            (tila).message.body.contains("has a winner"),
        )
        // Jono eteni, vaikka mitään ei tallennettu.
        assertEquals(SEURAAVA, malli.queuePath.value)
    }

    @Test
    fun `tallennettu viesti kantaa vastustajan nimen`() {
        // Arkiston pääsypolku on pelaaja, ja nimen on oltava viestissä itsessään: ottelun
        // tunniste orpoutuu kun sivusto pudottaa päättyneen ottelun listalta.
        val malli = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) })

        runTest(dispatcher) {
            // Luettelon polku saapuu virtana, joten se on annettava mallille ennen kuin
            // nappia painetaan. Sama järjestys kuin oikeassa ruudussa.
            advanceUntilIdle()
            malli.fetchNext()
            advanceUntilIdle()
        }

        assertEquals(listOf("vastapelaaja"), dao.rows.value.map { it.opponent })
    }

    // --- Verkko ja istunto ---

    @Test
    fun `verkkovirhe ei kuluta eika tallenna`() {
        val fetcher = RecordingFetcher { DgResponse.Offline(TEST_OFFLINE_CAUSE) }
        val malli = malli(fetcher)

        runTest(dispatcher) {
            // Luettelon polku saapuu virtana, joten se on annettava mallille ennen kuin
            // nappia painetaan. Sama järjestys kuin oikeassa ruudussa.
            advanceUntilIdle()
            malli.fetchNext()
            advanceUntilIdle()
        }

        assertEquals(QueueUiState.Failed(Failure.Offline), malli.queue.value)
        assertEquals(0, dao.rows.value.size)
        // Polku ei siirtynyt, joten uudelleenyritys osuu samaan kohteeseen.
        assertEquals(JONO, malli.queuePath.value)
    }

    @Test
    fun `katkennut istunto ei poista tunnuksia taalla`() {
        val malli = malli(RecordingFetcher { DgResponse.AuthFailed })

        runTest(dispatcher) {
            // Luettelon polku saapuu virtana, joten se on annettava mallille ennen kuin
            // nappia painetaan. Sama järjestys kuin oikeassa ruudussa.
            advanceUntilIdle()
            malli.fetchNext()
            advanceUntilIdle()
        }

        assertEquals(QueueUiState.SessionExpired, malli.queue.value)
    }

    // --- Vastauksen lahetys (22.8.2026) ---

    @Test
    fun `vastauslomake tulee sivulta ja tallentuu viestin mukana`() {
        val malli = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) })

        runTest(dispatcher) {
            advanceUntilIdle()
            malli.fetchNext()
            advanceUntilIdle()
        }

        // Lomake on viestissä itsessään (30.8.2026), koska arkiston viestiin vastataan
        // jälkikäteen. Se on myös kannassa, eli säilyy uudelleenkäynnistyksen yli.
        val tila = malli.queue.value as QueueUiState.Saved
        val lomake = requireNotNull(tila.message.replyForm)
        assertEquals("/bg/sendmsg/91004", lomake.action)
        assertEquals(80, lomake.maxLength)
        assertEquals("/bg/sendmsg/91004", dao.rows.value.single().replyForm?.action)
        // Kenttä aukeaa juuri saapuneen alle itsestään, kuten ennen klikattavuutta.
        assertEquals(tila.message.id, malli.replyTarget.value?.id)
    }

    @Test
    fun `tiedotteeseen ei voi vastata`() {
        // Ilmoituksella ei ole lähettäjää eikä vastauslomaketta, ja tila on eri.
        // Vastauskenttä ei siis voi ilmestyä, vaikka ruutu kirjoitettaisiin väärin.
        val malli = malli(RecordingFetcher { DgResponse.Ok(TIEDOTE) })

        runTest(dispatcher) {
            advanceUntilIdle()
            malli.fetchNext()
            advanceUntilIdle()
        }

        assertTrue(malli.queue.value is QueueUiState.Announcement)
    }

    @Test
    fun `ilman haettua viestia ei laheteta mitaan`() {
        // Vahvin väite tässä osiossa: lähetys on sidottu tilaan eikä nappiin. Ruutu joka
        // kutsuisi tätä väärässä hetkessä ei tee mitään.
        val lahettaja = RecordingSender { DgResponse.Ok(KUITTAUS) }
        val malli = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) }, sender = lahettaja)

        runTest(dispatcher) {
            advanceUntilIdle()
            malli.draftChanged("Moi")
            malli.sendReply()
            advanceUntilIdle()
        }

        assertTrue("Lähetys lähti ilman viestiä johon vastata", lahettaja.sent.isEmpty())
    }

    @Test
    fun `tyhjaa vastausta ei laheteta`() {
        val lahettaja = RecordingSender { DgResponse.Ok(KUITTAUS) }
        val malli = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) }, sender = lahettaja)

        runTest(dispatcher) {
            advanceUntilIdle()
            malli.fetchNext()
            advanceUntilIdle()
            malli.sendReply()
            advanceUntilIdle()
        }

        assertTrue("Tyhjä lähetys kuluttaisi teon", lahettaja.sent.isEmpty())
    }

    @Test
    fun `onnistunut vastaus menee arkistoon omana viestina`() {
        val lahettaja = RecordingSender { DgResponse.Ok(KUITTAUS) }
        val malli = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) }, sender = lahettaja)

        runTest(dispatcher) {
            advanceUntilIdle()
            malli.fetchNext()
            advanceUntilIdle()
            malli.draftChanged("Great match!")
            malli.sendReply()
            advanceUntilIdle()
        }

        assertEquals(ReplyUiState.Sent, malli.reply.value)
        assertEquals("Onnistunut lähetys tyhjentää luonnoksen", "", malli.draft.value)

        // Lomake meni sellaisenaan: osoite ja kentän nimi sivulta, ei koodista.
        val lahetetty = lahettaja.sent.single()
        assertEquals("/bg/sendmsg/91004", lahetetty.action)
        assertEquals(mapOf("text" to "Great match!"), lahetetty.fields)

        // Kaksi riviä: saapunut ja lähetetty. Sivusto ei säilytä kumpaakaan.
        assertEquals(2, dao.rows.value.size)
        val oma = dao.rows.value.last()
        assertEquals("Lähettäjä on käyttäjä itse", OMA_NIMI, oma.sender)
        assertEquals("Keskustelukumppani on sama kumpaankin suuntaan", "vastapelaaja", oma.opponent)
        assertEquals("Great match!", oma.body)
        // Otsikkorivi on kuittaussivun oma lause (Tommin päätös 22.8.2026), ei sovelluksen
        // kirjoittama. Suunta on siitä johdettavissa uudelleen.
        assertEquals("Your message has been sent to vastapelaaja", oma.rawHeader)
    }

    @Test
    fun `kaksoisnapautus lahettaa yhden viestin`() {
        val lahettaja = RecordingSender { DgResponse.Ok(KUITTAUS) }
        val malli = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) }, sender = lahettaja)

        runTest(dispatcher) {
            advanceUntilIdle()
            malli.fetchNext()
            advanceUntilIdle()
            malli.draftChanged("Moi")
            malli.sendReply()
            malli.sendReply()
            advanceUntilIdle()
        }

        assertEquals("Sama viesti lähti kahdesti", 1, lahettaja.sent.size)
    }

    @Test
    fun `tunnistamaton vastaus ei ole onnistuminen eika havita tekstia`() {
        // Palvelin vastasi 200:lla jotain muuta kuin kuittausta. Tässä ei tiedetä menikö
        // viesti perille, joten sitä ei arkistoida eikä luonnosta tyhjennetä.
        val lahettaja = RecordingSender { DgResponse.Ok("<html><body>jotain muuta</body></html>") }
        val malli = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) }, sender = lahettaja)

        runTest(dispatcher) {
            advanceUntilIdle()
            malli.fetchNext()
            advanceUntilIdle()
            malli.draftChanged("Moi")
            malli.sendReply()
            advanceUntilIdle()
        }

        assertEquals(ReplyUiState.Unconfirmed, malli.reply.value)
        assertEquals("Moi", malli.draft.value)
        assertEquals("Vain saapunut viesti on kannassa", 1, dao.rows.value.size)
    }

    @Test
    fun `katkennut istunto jattaa tekstin kenttaan`() {
        val lahettaja = RecordingSender { DgResponse.AuthFailed }
        val malli = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) }, sender = lahettaja)

        runTest(dispatcher) {
            advanceUntilIdle()
            malli.fetchNext()
            advanceUntilIdle()
            malli.draftChanged("Moi")
            malli.sendReply()
            advanceUntilIdle()
        }

        assertEquals(ReplyUiState.SessionExpired, malli.reply.value)
        assertEquals("Kirjoitettu teksti on ainoa kopio", "Moi", malli.draft.value)
    }

    @Test
    fun `luonnos sailyy kunnes jonosta otetaan seuraava kohde`() {
        val malli = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) })

        runTest(dispatcher) {
            advanceUntilIdle()
            malli.fetchNext()
            advanceUntilIdle()
            malli.draftChanged("Kesken jaanyt")
            advanceUntilIdle()
        }

        assertEquals("Kesken jaanyt", malli.draft.value)

        runTest(dispatcher) {
            malli.fetchNext()
            advanceUntilIdle()
        }

        assertEquals("Uusi kohde korvaa vanhan luonnoksen", "", malli.draft.value)
    }

    // --- Arkistosta vastaaminen klikkaamalla (30.8.2026) ---

    @Test
    fun `arkiston viestiin vastataan talletetulla lomakkeella`() {
        // Jonoa ei haeta lainkaan: viesti on arkistossa entuudestaan, ja sen lomake on
        // talletettu saapumishetkellä. Juuri tämä oli 22.8.2026 rajattu pois ja purettiin
        // Tommin pyynnöstä 30.8.2026.
        val lahettaja = RecordingSender { DgResponse.Ok(KUITTAUS) }
        val malli = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) }, sender = lahettaja)

        runTest(dispatcher) {
            advanceUntilIdle()
            malli.openReply(ARKISTON_VIESTI)
            malli.draftChanged("Thanks again")
            malli.sendReply()
            advanceUntilIdle()
        }

        val lahetetty = lahettaja.sent.single()
        assertEquals("Osoite on talletettu, ei koottu", "/bg/sendmsg/91004", lahetetty.action)
        assertEquals(mapOf("text" to "Thanks again"), lahetetty.fields)
        // Oma vastaus arkistoituu ja kantaa yhteyden klikattuun viestiin.
        val oma = dao.rows.value.last()
        assertEquals(ARKISTON_VIESTI.id, oma.replyTo)
        assertEquals(OMA_NIMI, oma.sender)
    }

    @Test
    fun `lomakkeeton viesti ei avaa vastauskenttaa`() {
        // Vanha rivi (ennen 30.8.2026) tai ilmoitus: talletettua osoitetta ei ole, eikä
        // sellaista koota. Klikkaus ei tee mitään, joten lähetyskään ei voi lähteä.
        val lahettaja = RecordingSender { DgResponse.Ok(KUITTAUS) }
        val malli = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) }, sender = lahettaja)

        runTest(dispatcher) {
            advanceUntilIdle()
            malli.openReply(ARKISTON_VIESTI.copy(replyForm = null))
            malli.draftChanged("Moi")
            malli.sendReply()
            advanceUntilIdle()
        }

        assertEquals(null, malli.replyTarget.value)
        assertTrue("Lähetys lähti ilman lomaketta", lahettaja.sent.isEmpty())
    }

    @Test
    fun `toinen klikkaus sulkee kentan eika tyhjenna luonnosta`() {
        val malli = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) })

        runTest(dispatcher) {
            advanceUntilIdle()
            malli.openReply(ARKISTON_VIESTI)
            malli.draftChanged("Kesken")
            malli.openReply(ARKISTON_VIESTI)
            advanceUntilIdle()
        }

        assertEquals(null, malli.replyTarget.value)
        // Kirjoitettu teksti on ainoa kopio, eikä kentän sulkeminen hävitä sitä.
        assertEquals("Kesken", malli.draft.value)
    }

    // --- Lainaus vastauksen mukana (30.8.2026) ---

    @Test
    fun `valittu lainaus liitetaan rivi rivilta etuliitettyna oman tekstin eteen`() {
        val lahettaja = RecordingSender { DgResponse.Ok(KUITTAUS) }
        val malli = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) }, sender = lahettaja)

        runTest(dispatcher) {
            advanceUntilIdle()
            malli.openReply(ARKISTON_VIESTI.copy(body = "rivi yksi\nrivi kaksi"))
            malli.quoteChanged(true)
            malli.draftChanged("oma vastaus")
            malli.sendReply()
            advanceUntilIdle()
        }

        // Muoto on DGText2Arean mitattu muoto: `> `-etuliite joka riville, oma teksti
        // perässä omalla rivillään. Arkistoon menee sama teksti joka lähti.
        val odotettu = "> rivi yksi\n> rivi kaksi\noma vastaus"
        assertEquals(mapOf("text" to odotettu), lahettaja.sent.single().fields)
        assertEquals(odotettu, dao.rows.value.last().body)
    }

    @Test
    fun `ilman rastia lainaus ei lahde`() {
        val lahettaja = RecordingSender { DgResponse.Ok(KUITTAUS) }
        val malli = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) }, sender = lahettaja)

        runTest(dispatcher) {
            advanceUntilIdle()
            malli.openReply(ARKISTON_VIESTI)
            malli.draftChanged("oma vastaus")
            malli.sendReply()
            advanceUntilIdle()
        }

        assertEquals(mapOf("text" to "oma vastaus"), lahettaja.sent.single().fields)
    }

    @Test
    fun `pelkka lainaus ilman omaa tekstia ei lahde`() {
        // Portti on kirjoitetussa tekstissä eikä kootussa: rasti päällä ja tyhjä kenttä
        // on yhä tyhjä lähetys, ja tyhjä lähetys on aina vahinko.
        val lahettaja = RecordingSender { DgResponse.Ok(KUITTAUS) }
        val malli = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) }, sender = lahettaja)

        runTest(dispatcher) {
            advanceUntilIdle()
            malli.openReply(ARKISTON_VIESTI)
            malli.quoteChanged(true)
            malli.sendReply()
            advanceUntilIdle()
        }

        assertTrue(lahettaja.sent.isEmpty())
    }

    // --- Pelaajasuodatin (30.8.2026) ---

    @Test
    fun `suodatinvalinta talletetaan ja luetaan sailosta`() {
        val sailo = FakeFilterStore()
        val malli = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) }, filterStore = sailo)

        malli.filterChanged("vastapelaaja")

        assertEquals("vastapelaaja", malli.filter.value)
        // Uusi malli samasta säilöstä avautuu samaan valintaan: tämä on "muista valinta".
        val toinen = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) }, filterStore = sailo)
        assertEquals("vastapelaaja", toinen.filter.value)

        toinen.filterChanged(null)
        val kolmas = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) }, filterStore = sailo)
        assertEquals(null, kolmas.filter.value)
    }

    // --- Pelaajalista ja New-merkki (24.9.2026) ---

    @Test
    fun `haettu viesti merkitsee keskustelun uudeksi ja avaus poistaa merkin`() {
        val malli = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) })

        runTest(dispatcher) {
            advanceUntilIdle()
            malli.fetchNext()
            advanceUntilIdle()
        }

        assertEquals(setOf("vastapelaaja"), malli.fresh.value)
        malli.filterChanged("vastapelaaja")
        assertEquals(emptySet<String>(), malli.fresh.value)
    }

    @Test
    fun `toisen pelaajan viesti sulkee avatun keskustelun listaksi`() {
        val sailo = FakeFilterStore()
        val malli = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) }, filterStore = sailo)
        malli.filterChanged("joku-muu")

        runTest(dispatcher) {
            advanceUntilIdle()
            malli.fetchNext()
            advanceUntilIdle()
        }

        // Uusi rivi on listalla eikä toisen keskustelun takana, ja lista muistetaan.
        assertEquals(null, malli.filter.value)
        assertEquals(null, sailo.get())
    }

    @Test
    fun `saman pelaajan viesti pitaa keskustelun auki`() {
        val malli = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) })
        malli.filterChanged("vastapelaaja")

        runTest(dispatcher) {
            advanceUntilIdle()
            malli.fetchNext()
            advanceUntilIdle()
        }

        assertEquals("vastapelaaja", malli.filter.value)
        assertEquals(emptySet<String>(), malli.fresh.value)
    }

    // --- Fraasinapit: lisäys ja poisto (3.9.2026) ---

    @Test
    fun `ristiintuonti jarjestaa kummankin laitteen fraasit samaan jarjestykseen`() {
        // Tommin vahvistus 20.10.2026: järjestys lisäyshetken mukaan vanhin ensin, ja tuonnissa
        // aikaisempi hetki voittaa. Laitteilla on yhteinen vanha fraasi eri paikassa ja kummallakin
        // oma uusi. Saman hetken fraasit menevät tekstin mukaan, joten kumpikin saa gg:n ensin.
        val pixel = FakePhraseStore(listOf(Phrase("hi", 1), Phrase("gg", 2), Phrase("gl", 5_000)))
        val tabletti = FakePhraseStore(listOf(Phrase("gg", 1), Phrase("hi", 2), Phrase("nice", 4_000)))
        val p = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) }, phraseStore = pixel)
        val t = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) }, phraseStore = tabletti)

        runTest(dispatcher) {
            t.importJson(p.exportJson(HETKI))
            assertEquals(1, (t.import.value as ImportUiState.Done).phrases)
            p.importJson(t.exportJson(HETKI))
            assertEquals(1, (p.import.value as ImportUiState.Done).phrases)
        }

        val odotettu = listOf("gg", "hi", "nice", "gl")
        assertEquals(odotettu, p.phrases.value)
        assertEquals(odotettu, t.phrases.value)
        // Omat napit siirtyivät mutta mitään ei poistettu: tabletin gg sai Pixelin aikaisemman hetken.
        assertEquals(listOf(1L, 1L, 4_000L, 5_000L), tabletti.stored.map { it.addedAtEpochMillis })
    }

    @Test
    fun `fraasi lisataan listan loppuun ja talletetaan`() {
        val sailo = FakePhraseStore()
        val malli = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) }, phraseStore = sailo)

        malli.addPhrase("good luck")

        assertEquals(listOf("hi", "gg", "ty gg u2", "good luck"), malli.phrases.value)
        // Uusi malli samasta säilöstä näkee saman listan: nappi säilyy käynnistysten yli.
        val toinen = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) }, phraseStore = sailo)
        assertEquals(listOf("hi", "gg", "ty gg u2", "good luck"), toinen.phrases.value)
    }

    @Test
    fun `fraasi talletetaan yhtena rivina pienella ilman reunavaleja`() {
        // Kenttä on monirivinen, nappi ei. Rivinvaihto ja reunavälit eivät saa päätyä nappiin,
        // koska säilö erottaa fraasit rivinvaihdolla ja nappi olisi muuten eri leveä kuin tekstinsä.
        // Pienennys on Tommin päätös 3.9.2026: näppäimistö kirjoitti `Gl`, fraasit ovat pienellä.
        val malli = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) })

        malli.addPhrase("  Well\nPlayed  ")
        malli.draftChanged("GL")
        malli.addPhrase(malli.draft.value)

        assertEquals(listOf("well played", "gl"), malli.phrases.value.takeLast(2))
        // Luonnos jää siihen muotoon jossa se kirjoitettiin: pienennys koskee vain nappia.
        assertEquals("GL", malli.draft.value)
    }

    @Test
    fun `tyhja ja jo tallennettu fraasi eivat muuta listaa`() {
        val sailo = FakePhraseStore()
        val malli = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) }, phraseStore = sailo)

        malli.addPhrase("   \n ")
        malli.addPhrase("gg")
        malli.addPhrase(" gg ")

        assertEquals(listOf("hi", "gg", "ty gg u2"), malli.phrases.value)
        assertEquals("Säilöön kirjoitettiin vaikka mikään ei muuttunut", 0, sailo.saves)
    }

    @Test
    fun `poisto vie fraasin listasta ja sailosta, ja tyhja lista pysyy tyhjana`() {
        val sailo = FakePhraseStore()
        val malli = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) }, phraseStore = sailo)

        malli.removePhrase("gg")
        assertEquals(listOf("hi", "ty gg u2"), malli.phrases.value)

        malli.removePhrase("hi")
        malli.removePhrase("ty gg u2")
        assertEquals(emptyList<String>(), malli.phrases.value)

        // Viimeisen poisto ei ole paluu oletukseen: säilössä on tyhjä lista, ja seuraava
        // malli avautuu tyhjänä.
        assertEquals(emptyList<String>(), sailo.stored)
        val toinen = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) }, phraseStore = sailo)
        assertEquals(emptyList<String>(), toinen.phrases.value)
    }

    @Test
    fun `fraasin lisays ei koske luonnokseen eika laheta mitaan`() {
        // Tallennus lukee kentän muttei tyhjennä sitä: teksti on yhä luonnos ja lähtee vain
        // Send-napista. Sama ehto kuin fraasinapilla 24.8.2026: fraasi ei koskaan lähetä.
        val lahettaja = RecordingSender { DgResponse.Ok(KUITTAUS) }
        val malli = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) }, sender = lahettaja)

        malli.draftChanged("good luck")
        malli.addPhrase(malli.draft.value)

        assertEquals("good luck", malli.draft.value)
        assertTrue(lahettaja.sent.isEmpty())
    }

    // --- Varmuuskopio lukee arkistosta eikä ruudun virrasta ---

    @Test
    fun `vienti sisaltaa arkiston vaikka ruudun virta on viela tyhja`() {
        // Mitattu vika 5.9.2026. Vuorokautinen kopio laukeaa ruudun avautuessa, eli juuri
        // silloin kun `messages` on vielä alkuarvossaan. Tiedostoon kirjoitettiin
        // `"messages": []` ja aika leimattiin tehdyksi, joten kopio esti itsensä
        // vuorokaudeksi ja ruutu sanoi arkiston olevan tallessa.
        val malli = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) })
        dao.rows.value = listOf(ARKISTON_VIESTI)

        runTest(dispatcher) {
            // Kukaan ei kerää virtaa, eli sama tilanne kuin ruudun ensimmäisellä
            // kokoonpanolla. Ilman tätä ehtoa testi ei mittaisi sitä mitä väittää.
            assertTrue("Virta ei ollut tyhjä, testi ei mittaa vikaa", malli.messages.value.isEmpty())

            val json = malli.exportJson(HETKI)

            assertTrue("Vienti kirjoitti tyhjän arkiston", json.contains("Great match!"))
        }
    }

    // --- Vastaanotettu kutsu jonon kärjessä (mitattu 14.9.2026, Tommin päätös: vaihtoehto 1) ---

    @Test
    fun `kutsu jonossa ei tallenna mitaan ja jaa jonon karkeen`() {
        // 14.9.2026: viisi painallusta, viisi riviä "Unrecognised message". Kutsu ei kulu,
        // joten se ei ole viesti eikä sitä kirjoiteta kantaan; polku jää ennalleen, koska
        // sivulla ei ole Next-linkkiä eikä jono edennyt.
        val fetcher = RecordingFetcher { DgResponse.Ok(KUTSU) }
        val malli = malli(fetcher)

        runTest(dispatcher) {
            advanceUntilIdle()
            malli.fetchNext()
            advanceUntilIdle()
            malli.fetchNext()
            advanceUntilIdle()
        }

        val tila = malli.queue.value
        assertTrue("Tila ei ollut Invitation: $tila", tila is QueueUiState.Invitation)
        val kutsu = (tila as QueueUiState.Invitation).invitation
        assertEquals("ackammon", kutsu.from.name)
        assertEquals("a private 5 point match of backgammon with no time control.", kutsu.description)
        assertEquals(0, dao.rows.value.size)
        assertEquals(JONO, malli.queuePath.value)
    }

    @Test
    fun `hyvaksynta lahtee sivun omalla lomakkeella ja tyhjentaa jonon tilan`() {
        val fetcher = RecordingFetcher { DgResponse.Ok(KUTSU) }
        val sender = RecordingSender { DgResponse.Ok(TOP_PAGE) }
        val malli = malli(fetcher, sender = sender)

        runTest(dispatcher) {
            advanceUntilIdle()
            malli.fetchNext()
            advanceUntilIdle()
            malli.acceptInvitation()
            malli.acceptInvitation()
            advanceUntilIdle()
        }

        // Yksi lähetys kaksoisnapautuksesta huolimatta, GET action=accept sivun osoitteeseen.
        assertEquals(1, sender.sent.size)
        val lahetys = sender.sent.single()
        assertEquals("/bg/invite/490747", lahetys.action)
        assertEquals(FormMethod.GET, lahetys.method)
        assertEquals(mapOf("action" to "accept"), lahetys.fields)
        // Top Page vastauksena: lause on null, tila Answered, jono takaisin Idleen.
        assertEquals(
            InvitationActionUiState.Answered(InvitationAction.ACCEPT, null),
            malli.invitationAction.value,
        )
        assertEquals(QueueUiState.Idle, malli.queue.value)
        assertEquals(0, dao.rows.value.size)
    }

    @Test
    fun `hylkays kantaa syyn ja ilman kutsua ei laheteta mitaan`() {
        val fetcher = RecordingFetcher { DgResponse.Ok(KUTSU) }
        val sender = RecordingSender { DgResponse.Ok("<html><head><title>X</title></head><body>Invitation declined.</body></html>") }
        val malli = malli(fetcher, sender = sender)

        runTest(dispatcher) {
            advanceUntilIdle()
            // Ennen hakua ei ole kutsua, joten mitään ei lähde.
            malli.declineInvitation("no thanks")
            advanceUntilIdle()
            assertEquals(0, sender.sent.size)

            malli.fetchNext()
            advanceUntilIdle()
            malli.declineInvitation("no thanks")
            advanceUntilIdle()
        }

        val lahetys = sender.sent.single()
        assertEquals(FormMethod.POST, lahetys.method)
        assertEquals(mapOf("action" to "decline", "reason" to "no thanks"), lahetys.fields)
        assertEquals(
            InvitationActionUiState.Answered(InvitationAction.DECLINE, "Invitation declined."),
            malli.invitationAction.value,
        )
    }

    @Test
    fun `verkkovirhe vastauksessa jattaa kutsun ruudulle`() {
        val fetcher = RecordingFetcher { DgResponse.Ok(KUTSU) }
        val sender = RecordingSender { DgResponse.Offline(TEST_OFFLINE_CAUSE) }
        val malli = malli(fetcher, sender = sender)

        runTest(dispatcher) {
            advanceUntilIdle()
            malli.fetchNext()
            advanceUntilIdle()
            malli.acceptInvitation()
            advanceUntilIdle()
        }

        assertTrue(malli.queue.value is QueueUiState.Invitation)
        assertTrue(malli.invitationAction.value is InvitationActionUiState.Failed)
    }

    // --- Roskakori (Tommin päätökset 6.10.2026) ---

    @Test
    fun `keskustelun poisto siirtaa roskakoriin ja undo palauttaa`() {
        val malli = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) })
        val muu = ARKISTON_VIESTI.copy(opponent = "kolmas", sender = "kolmas", body = "hi")

        runTest(dispatcher) {
            dao.archive(listOf(ARKISTON_VIESTI, muu), OMA_NIMI)
            malli.filterChanged("vastapelaaja")

            assertEquals(1, malli.deleteConversation("vastapelaaja"))

            // Avattu keskustelu sulkeutuu, ja poisto odottaa perumista.
            assertEquals(null, malli.filter.value)
            assertEquals(Deletion(listOf(ARKISTON_VIESTI.id), "vastapelaaja"), malli.undo.value)
            assertEquals(listOf(muu), dao.observeAll(OMA_NIMI).first())
            assertEquals(mapOf(ARKISTON_VIESTI.id to HETKI), dao.deletedAt.value)

            malli.undoDeletion()

            assertEquals(null, malli.undo.value)
            assertEquals(2, dao.observeAll(OMA_NIMI).first().size)
        }
    }

    @Test
    fun `viestin poisto ei kysy ja restore tuo sen takaisin`() {
        val malli = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) })

        runTest(dispatcher) {
            dao.archive(listOf(ARKISTON_VIESTI), OMA_NIMI)

            malli.deleteMessage(ARKISTON_VIESTI)

            assertEquals(Deletion(listOf(ARKISTON_VIESTI.id), null), malli.undo.value)
            assertEquals(emptyList<Message>(), dao.observeAll(OMA_NIMI).first())

            // Palkki sulkeutui ilman Undota: poisto jää roskakoriin.
            malli.undoDismissed()
            assertEquals(null, malli.undo.value)

            malli.restore(listOf(ARKISTON_VIESTI.id))
            assertEquals(listOf(ARKISTON_VIESTI), dao.observeAll(OMA_NIMI).first())
        }
    }

    @Test
    fun `poistettu ei mene vientiin`() {
        val malli = malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) })

        runTest(dispatcher) {
            dao.archive(listOf(ARKISTON_VIESTI), OMA_NIMI)
            malli.deleteMessage(ARKISTON_VIESTI)

            assertTrue(!malli.exportJson(HETKI).contains("Great match!"))
        }
    }

    @Test
    fun `inboxin avaus siivoaa yli 30 paivaa sitten poistetut`() {
        runTest(dispatcher) {
            val vanha = ARKISTON_VIESTI.copy(body = "vanha")
            val tuore = ARKISTON_VIESTI.copy(body = "tuore")
            dao.archive(listOf(vanha, tuore), OMA_NIMI)
            dao.delete(listOf(vanha.id), OMA_NIMI, at = HETKI - DELETED_KEPT_MILLIS - 1)
            dao.delete(listOf(tuore.id), OMA_NIMI, at = HETKI - DELETED_KEPT_MILLIS + 1)

            malli(RecordingFetcher { DgResponse.Ok(PIKAVIESTI) })
            advanceUntilIdle()

            assertEquals(listOf(tuore.id), dao.rows.value.map { it.id })
        }
    }

    @Test
    fun `roskakori ryhmittyy poistokerroittain`() {
        val a = ARKISTON_VIESTI
        val b = ARKISTON_VIESTI.copy(body = "toinen")
        val c = ARKISTON_VIESTI.copy(opponent = "kolmas", sender = "kolmas", body = "yksin")
        val ryhmat = trashGroups(
            listOf(
                DeletedMessage(c, 9_000),
                DeletedMessage(a, 5_000),
                DeletedMessage(b, 5_000),
            ),
        )

        assertEquals(2, ryhmat.size)
        // Yksittäinen viesti on oma rivinsä ilman keskustelun nimeä.
        assertEquals(TrashGroup(9_000, null, listOf(c)), ryhmat[0])
        assertEquals(TrashGroup(5_000, "vastapelaaja", listOf(a, b)), ryhmat[1])
    }

    private companion object {
        const val JONO = "/bg/nextgame"
        const val SEURAAVA = "/bg/nextgame?seen=2"
        const val HETKI = 1_754_700_000_000L
        const val OMA_NIMI = "tommih"

        /**
         * Arkistossa entuudestaan oleva viesti lomakkeineen, eli rivi sellaisena kuin se on
         * 30.8.2026 jälkeen talletettu. Lomake on sivulta luettu saapumishetkellä.
         */
        val ARKISTON_VIESTI = Message(
            matchId = null,
            opponent = "vastapelaaja",
            sender = "vastapelaaja",
            timestampText = "",
            body = "Great match!",
            rawHeader = "You have received the following quick message from vastapelaaja",
            source = MessageSource.QUICK_MESSAGE,
            receivedAtEpochMillis = HETKI - 100_000,
            replyForm = ReplyForm(
                action = "/bg/sendmsg/91004",
                method = FormMethod.POST,
                field = "text",
                maxLength = 80,
            ),
        )

        /**
         * Lähetyksen kuittaussivu, rakenne aidosta (proxyn tavut 22.8.2026). Otsikko on se
         * josta onnistuminen tunnistetaan, ja runko se joka menee arkistoon otsikkoriviksi.
         */
        val KUITTAUS = """
            <HTML><HEAD><TITLE>Message Sent</TITLE></HEAD>
            <BODY>Your message has been sent to <a href=/bg/user/91004>vastapelaaja</a>
            <p><a href=/bg/nextgame>Next &gt;&gt;</a>
            </BODY></HTML>
        """.trimIndent()

        /** Vastaanotettu kutsu, rakenne aidosta (`sessio-14-9-kutsu/0004`, 14.9.2026). */
        val KUTSU = """
            <HTML><HEAD><TITLE>DailyGammon Invitation</TITLE></HEAD>
            <BODY BGCOLOR=#FFFFFF>
            <H3><A HREF=/bg/user/43348>ackammon</A> invites you to play</h3>
            a <i>private</i> 5 point match of backgammon with no time control
            .
            <FORM METHOD=GET ACTION=/bg/invite/490747><INPUT type=HIDDEN name=action value=accept>
            <INPUT type=submit value="Accept Invitation"></FORM>
            <HR><FORM METHOD=POST ACTION=/bg/invite/490747><INPUT type=hidden name=action value=decline>
            Comment:<INPUT type=text size=80 maxlength=80 name=reason><BR>
            <INPUT type=submit value="Decline Invitation"></FORM>
            </BODY></HTML>
        """.trimIndent()

        val TOP_PAGE = """
            <html><head><title>DailyGammon Top Page</title></head><body>
            <h3>Signed in as <a href=/bg/user/1>tommih</a></h3><a href="/bg/user/1?days_to_view=7">Finished</a>
            </body></html>
        """.trimIndent()

        val PIKAVIESTI = """
            <html><head><title>DailyGammon Quick Message</title></head><body>
            <h3>You have received the following quick message from <a href="/bg/user/91004">vastapelaaja</a></h3>
            <pre>Great match!
            <hr><form action="/bg/sendmsg/91004" method="post"><input type="text" name="text" maxlength="80"><input type="submit" value="Send Reply"></form><hr>
            </pre><p><a href="$SEURAAVA">Next &gt;&gt;</a>
            </body></html>
        """.trimIndent()

        val TIEDOTE = """
            <html><head><title>DailyGammon</title></head><body>
            <h3>You have received the following telegram message:</h3>
            <pre>Tournament Nine Lives #2222 has a winner.
            </pre><p><a href="$SEURAAVA">Next &gt;&gt;</a>
            </body></html>
        """.trimIndent()

        val TUNTEMATON = """
            <html><body><h3>You have received something entirely new</h3>
            <pre>Sisältö tallessa</pre></body></html>
        """.trimIndent()

        /** Tyhjä otteluluettelo: `days_to_view`-linkki on se josta `DgPages.isTopPage` tunnistaa sivun. */
        val TOP_PAGE_TYHJA = """
            <html><body><h2>Your Matches</h2>
            <p>There are no matches where you can move.</p>
            <p>View <A HREF=/bg/user/90001?days_to_view=30&active=1&finished=1>active matches</A></p>
            </body></html>
        """.trimIndent()

        /** Riittävän lauta ollakseen lauta: 24 pistekuvaa, ja oma h3-otsikko kuten aidolla. */
        fun lauta(): String = buildString {
            append("<HTML><HEAD><TITLE>Match 7000002, Move 579</TITLE></HEAD><BODY>")
            append("<H3><A HREF=/bg/event/900002>Nine Lives #2222</A>, Round 4</H3><TABLE><TR>")
            repeat(24) { append("""<TD><IMG SRC=/images/2/pt_y1_up.gif ALT="y1"></TD>""") }
            append("</TR></TABLE></BODY></HTML>")
        }
    }
}
