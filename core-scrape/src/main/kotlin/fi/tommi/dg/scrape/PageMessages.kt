package fi.tommi.dg.scrape

import fi.tommi.dg.domain.BoardState
import fi.tommi.dg.domain.MatchId
import fi.tommi.dg.domain.Message
import fi.tommi.dg.domain.MessageSource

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
}
