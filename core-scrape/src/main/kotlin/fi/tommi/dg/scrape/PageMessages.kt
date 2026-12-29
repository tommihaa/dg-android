package fi.tommi.dg.scrape

import fi.tommi.dg.domain.BoardState
import fi.tommi.dg.domain.MatchId
import fi.tommi.dg.domain.Message
import fi.tommi.dg.domain.MessageSource
import fi.tommi.dg.domain.outgoingMessage

/**
 * Viestin kantava sivu viestiksi.
 *
 * **Yksi koonti kahdelle lukijalle** (13.12.2026). Lauta (`BoardViewModel`) lukee sivun
 * jonka sovellus haki, ja tuonti lukee sivun jonka selain näytti
 * (`docs/AVOIMET.md` › Selaimessa luetut viestit arkistoon). Kummassakin sama sivu on
 * tuotettava samaksi viestiksi, joten säännöt asuvat tässä eivätkä kummassakaan lukijassa.
 * Jäsentimet ([ChatParser], [InboxParser], [BoardParser], [MatchOverParser]) ovat ennallaan;
 * tämä vain kokoaa niiden tuloksen viestiksi.
 */
object PageMessages {

    /** Sivun tuottama viesti, tai syy miksi sivu ei tuottanut sellaista. */
    sealed interface Result {
        /**
         * Ottelun chat-viesti. [pageKey] tunnistaa sivun kerran luetuksi
         * (`ArchivedChatStore`), koska saapumishetki on osa viestin tunnistetta ja saman
         * sivun toinen luku antaisi muuten toisen rivin.
         */
        data class Chat(val message: Message, val pageKey: String) : Result

        /** Jonon pikaviesti tai tuntemattoman lajin viesti. */
        data class Inbox(val message: Message) : Result

        /** Sivuston ilmoitus: luettu, mutta ei arkistoon (Tommin päätös 16.8.2026). */
        data class Announcement(val message: Message) : Result

        /** Sivulla ei ollut viestiä. */
        data object None : Result
    }

    /**
     * Ottelun chat-viesti, tai null kun sivulla ei ole saapunutta viestiä.
     *
     * Saapuva viesti on aina vastustajan: oma teksti ei tule takaisin sivulta vaan kirjataan
     * lähetettäessä. Chat-lohkossa ei ole aikaleimaa, samoin kuin pikaviestissä.
     *
     * @param opponent Vastustaja laudan pelaajapaneeleista ([opponentName]), tai null kun
     *   sivulla ei ole lautaa. Silloin nimi tulee sivun omasta otsikosta.
     */
    fun chatMessage(
        screen: ChatScreen,
        matchId: MatchId?,
        opponent: String?,
        receivedAtEpochMillis: Long,
    ): Message? {
        val text = screen.incoming ?: return null
        val name = opponent ?: screen.opponentName
        return Message(
            matchId = matchId,
            // Arkiston avain on henkilö eikä ottelu: päättynyt ottelu putoaa sivustolta ja
            // tunnisteesta jää orpo numero (`Message.opponent`).
            opponent = name,
            sender = name.orEmpty(),
            timestampText = "",
            body = text,
            // Sivun oma otsikkorivi sellaisenaan, kolmessa eri muodossa
            // (`Chat:`, `<nimi> says:`, `You may chat with <nimi> here:`).
            rawHeader = screen.headerText.orEmpty(),
            source = MessageSource.GAME_MESSAGE,
            receivedAtEpochMillis = receivedAtEpochMillis,
        )
    }

    /**
     * Sivun avain kerran luetulle chat-viestille. Sivun oma lomakeosoite kantaa siirron
     * numeron, joten sama teksti ottelun eri vaiheessa on eri viesti. Lomakkeettomalla
     * sivulla avain on ottelu, koska ottelulla on yksi päättymissivu.
     */
    fun chatPageKey(screen: ChatScreen, matchId: MatchId?): String =
        screen.form?.action ?: "match:${matchId?.value}"

    /**
     * Vastustaja laudan pelaajapaneeleista, eli se paneeli joka ei ole käyttäjä itse.
     *
     * Null kolmessa tapauksessa, eikä yhtäkään niistä arvata: paneeleja ei ollut, oma nimi ei
     * ole tiedossa, tai ehto jättää muun kuin tasan yhden nimen. Nimetön viesti on arkistossa
     * huonompi kuin nimetty, mutta väärälle henkilölle kirjattu on huonompi kuin kumpikaan.
     */
    fun opponentName(board: BoardState, self: String?): String? {
        val me = self?.trim().orEmpty()
        if (me.isEmpty()) return null
        return board.players
            .map { it.player.displayName.trim() }
            .filter { it.isNotEmpty() && !it.equals(me, ignoreCase = true) }
            .distinct()
            .singleOrNull()
    }

    /**
     * Mikä tahansa talteen otettu sivu viestiksi, samassa järjestyksessä kuin lauta lukee
     * haetun sivun: lauta, päättymissivu, kutsu, jonon viesti.
     *
     * Kutsu luetaan ennen jonon viestiä, koska `InboxParser` hyväksyisi sen tuntemattomana
     * viestinä (mitattu 14.9.2026). Sama koskee mitä tahansa otsikollista sivua, ja siksi
     * tyhjä runko ei ole viesti. Tuntematon laji arkistoidaan kuten jonon haussa: sääntö
     * ei tunnistanut sitä, joten sen pudottaminen olisi arvaus peruuttamattomasta teosta.
     */
    fun read(html: String, self: String?, receivedAtEpochMillis: Long): Result {
        if (DgPages.isBoardPage(html)) {
            val board = BoardParser.parse(html) ?: return Result.None
            val screen = ChatParser.parse(html) ?: return Result.None
            val message = chatMessage(screen, board.matchId, opponentName(board, self), receivedAtEpochMillis)
                ?: return Result.None
            return Result.Chat(message, chatPageKey(screen, board.matchId))
        }
        MatchOverParser.parse(html)?.let { page ->
            val screen = ChatParser.parse(html) ?: return Result.None
            val message = chatMessage(screen, page.matchId, null, receivedAtEpochMillis)
                ?: return Result.None
            return Result.Chat(message, chatPageKey(screen, page.matchId))
        }
        if (InvitationParser.parse(html) != null) return Result.None
        val item = InboxParser.parse(html) ?: return Result.None
        // Runko on portti, koska `InboxParser` hyväksyy minkä tahansa `<h3>`-sivun.
        // Kartoitettu 13.12.2026 fixtureista: foorumi, tapahtuma, asetukset ja ohje
        // jäsentyivät tuntemattomaksi viestiksi tyhjällä rungolla.
        if (item.body.isBlank()) return Result.None
        val message = item.toMessage(receivedAtEpochMillis)
        return if (message.source == MessageSource.ANNOUNCEMENT) {
            Result.Announcement(message)
        } else {
            Result.Inbox(message)
        }
    }

    /**
     * Selaimesta lähetetty oma viesti (13.12.2026, tiedostomuodon versio 2).
     *
     * @param replyToChat Sivun avain ja saapuneen chat-viestin teksti, jos sivulla oli viesti
     *   johon tämä vastasi. Niistä tuoja laskee `ArchivedChatStore`n avaimen. Tuoja hakee sillä arkistoidun rivin tunnisteen, koska
     *   saapuneen viestin tunniste riippuu hetkestä jolloin selain näytti sivun ensimmäisen
     *   kerran, eikä tämä sivu tiedä sitä.
     * @param replyToInbox Jonon viestisivun lähettäjä ja viesti, kun lähetys oli vastaus siihen.
     *   Tuoja etsii niillä saman viestin aiemman talteenoton. Sisältö eikä koko sivu, koska
     *   selaimen sarjallistama sivu voi erota rivinvaihdon verran kahden talteenoton välillä
     *   (mitattu 13.12.2026 testisivulla).
     */
    data class Sent(
        val message: Message,
        val replyToChat: Pair<String, String>? = null,
        val replyToInbox: Pair<String?, String>? = null,
    )

    /**
     * Lähetetty teksti sivulta jolta lomake lähti, tai null kun sivu ei kerro kenelle viesti
     * meni.
     *
     * Neljä sivua, samat säännöt kuin sovelluksen omilla lähetysreiteillä
     * ([outgoingMessage]):
     * - **Chat** (`/bg/move/`, lauta tai päättymissivu): ottelun viesti, vastaus sivun
     *   saapuneeseen viestiin jos sellainen oli.
     * - **Jonon viestisivu** (`/bg/sendmsg/`): saman lajin viesti kuin se johon vastattiin.
     * - **Profiili** (`/bg/sendmsg/`): pikaviesti, aloitus eikä vastaus.
     * - **Päättymissivun `Reply to`** (`/bg/sendmsg/`): pikaviesti ilman ottelua ja ilman
     *   vastattavaa, kuten sovelluksen oma `Reply to`. Lisätty 29.12.2026, kun Tommin
     *   tiedostosta jäi kaksi viestiä lukematta (`docs/AVOIMET.md`).
     *
     * Otsikkoa ei ole, koska sovelluksen kirjaama otsikko on kuittaussivun lause, ja selain on
     * jo poistunut sivulta ennen kuittausta. Tyhjä on siis tieto eikä puute.
     */
    fun readSent(html: String, action: String, text: String, self: String?, sentAtEpochMillis: Long): Sent? {
        if (action.contains("/bg/move/")) {
            val (screen, matchId, boardOpponent) = if (DgPages.isBoardPage(html)) {
                val board = BoardParser.parse(html) ?: return null
                Triple(ChatParser.parse(html) ?: return null, board.matchId, opponentName(board, self))
            } else {
                val page = MatchOverParser.parse(html) ?: return null
                Triple(ChatParser.parse(html) ?: return null, page.matchId, null)
            }
            val opponent = boardOpponent ?: screen.opponentName
            return Sent(
                message = outgoingMessage(
                    matchId = matchId,
                    opponent = opponent,
                    self = self,
                    body = text,
                    rawHeader = "",
                    source = MessageSource.GAME_MESSAGE,
                    sentAtEpochMillis = sentAtEpochMillis,
                ),
                replyToChat = screen.incoming?.let { incoming -> chatPageKey(screen, matchId) to incoming },
            )
        }
        if (!action.contains("/bg/sendmsg/")) return null
        InboxParser.parse(html)?.takeIf { it.body.isNotBlank() && it.sender != null }?.let { item ->
            return Sent(
                message = outgoingMessage(
                    matchId = null,
                    opponent = item.sender?.name,
                    self = self,
                    body = text,
                    rawHeader = "",
                    source = item.source,
                    sentAtEpochMillis = sentAtEpochMillis,
                ),
                replyToInbox = item.sender?.name to item.body,
            )
        }
        val profile = ProfileParser.parse(html)
        val recipient = if (profile != null) {
            profile.player.name
        } else {
            matchOverRecipient(html, action) ?: return null
        }
        return Sent(
            message = outgoingMessage(
                matchId = null,
                opponent = recipient,
                self = self,
                body = text,
                rawHeader = "",
                source = MessageSource.QUICK_MESSAGE,
                sentAtEpochMillis = sentAtEpochMillis,
            ),
        )
    }

    private val SENDMSG_ID = Regex("""/bg/sendmsg/(\d+)""")

    /**
     * Päättymissivun pikaviestin saaja: se pistetaulukon pelaaja, jonka tunnus on lomakkeen
     * osoitteessa. Null kun tunnusta ei ole taulukossa, koska väärälle henkilölle kirjattu
     * viesti on huonompi kuin puuttuva, ja tuonti kertoo lukematta jääneet.
     */
    private fun matchOverRecipient(html: String, action: String): String? {
        val id = SENDMSG_ID.find(action)?.groupValues?.get(1) ?: return null
        return MatchOverParser.parse(html)?.scores
            ?.firstOrNull { it.player.userId == id }
            ?.player?.name
    }
}
