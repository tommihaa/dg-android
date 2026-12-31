package fi.tommi.dg.app.ui

import fi.tommi.dg.app.session.BoardStyle
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Manuaalin johdonmukaisuus (`HelpScreen.kt`, `docs/OHJE.md`). Tommin tilaus 15.9.2026: tekstin
 * on oltava luotettavaa myös kun sovellus jaetaan. Tämä ei voi todistaa että jokainen lause on
 * tosi, mutta se vartioi sen osan joka on nimettävissä: kun välilehti, lajittelunappi,
 * lautatyyli tai laiteasetuksen kytkin lisätään tai nimetään uudestaan, manuaalin on
 * mainittava se samalla nimellä, tai tämä testi kaatuu.
 *
 * Luetaan suoraan `strings.xml`:stä, koska JVM-testissä ei ole `Resources`-oliota, ja
 * manuaalin kysymykset `HelpScreen.kt`:stä, jotta kysymystä ei voi olla tekstinä ilman ruutua.
 *
 * FAQ-muoto 15.9.2026 illalla: avaimet ovat `help_q_<avain>` (kysymys) ja `help_a_<avain>`
 * (vastaus), ryhmät `help_group_*`. Maininta tarkistetaan vastauksista, ja yksi asia saa
 * asua useassa vastauksessa (esim. lajittelunapit sekä erojen ryhmässä että luettelon
 * kysymyksessä), joten tarkistus kohdistuu avainjoukkoon eikä yhteen jaksoon.
 */
class HelpConsistencyTest {

    private val strings: Map<String, String> by lazy {
        val xml = File("src/main/res/values/strings.xml").readText()
        Regex("""<string name="([a-z_0-9]+)"[^>]*>(.*?)</string>""", RegexOption.DOT_MATCHES_ALL)
            .findAll(xml)
            .associate { it.groupValues[1] to it.groupValues[2].replace("\\'", "'").replace("\\n", "\n") }
    }

    private val helpScreen: String by lazy { File("src/main/kotlin/fi/tommi/dg/app/ui/HelpScreen.kt").readText() }

    private fun answers(vararg keys: String): String =
        keys.joinToString("\n") { strings["help_a_$it"] ?: error("help_a_$it puuttuu") }

    private fun assertMentions(keys: List<String>, names: List<String>) {
        val body = answers(*keys.toTypedArray())
        val missing = names.filter { it !in body }
        assertTrue("help_a_${keys.joinToString("|")} ei mainitse: $missing", missing.isEmpty())
    }

    @Test
    fun jokaisellaKysymyksellaOnVastausJaRuutu() {
        val questions = strings.keys.filter { it.startsWith("help_q_") }
        assertTrue(questions.size >= 30)
        for (q in questions) {
            val a = "help_a_" + q.removePrefix("help_q_")
            assertTrue("$a puuttuu", a in strings)
            assertTrue("$q ei ole HelpScreenissä", "R.string.$q" in helpScreen)
            assertTrue("$a ei ole HelpScreenissä", "R.string.$a" in helpScreen)
        }
        val groups = strings.keys.filter { it.startsWith("help_group_") }
        assertTrue(groups.size >= 6)
        for (g in groups) assertTrue("$g ei ole HelpScreenissä", "R.string.$g" in helpScreen)
    }

    @Test
    fun erotSivustoonOvatOmaRyhma() {
        assertTrue("help_group_differences" in strings)
        val diffs = strings.keys.filter { it.startsWith("help_q_d_") }
        assertTrue("erojen ryhmässä on alle 8 väitettä: ${diffs.size}", diffs.size >= 8)
    }

    @Test
    fun salaamatonYhteysSanotaan() {
        // Tommin tilaus 21.9.2026: pelaajille painotetaan että viestit kulkevat selkokielisinä. Jos
        // sivusto joskus tarjoaa HTTPS:n ja selkokielen sallinta poistuu, tämä kaatuu ja vastaus
        // kirjoitetaan uusiksi, koska väite "unencrypted" ei silloin enää pidä.
        val config = File("src/main/res/xml/network_security_config.xml").readText()
        val cleartext = "cleartextTrafficPermitted=\"true\"" in config && "dailygammon.com" in config
        assertTrue("network_security_config ei enää salli selkokieltä: help_a_encryption vanheni", cleartext)
        assertMentions(listOf("encryption"), listOf("HTTPS", "unencrypted", "messages", "browser"))
    }

    @Test
    fun kahdenLaitteenYhdistaminenSanotaan() {
        // Peterille 19.9.2026 lähetetty kirje lupaa laitteiden arkistojen yhdistämisen; se tehdään
        // tiedoston kautta ja manuaalin on sanottava se (Tommin kysymys 21.9.2026).
        assertMentions(listOf("move_device"), listOf("merged", strings.getValue("messages_import_action"), strings.getValue("messages_export_action")))
    }

    @Test
    fun ahtaanNaytonKytkimetSanotaan() {
        // Tommin tilaus 12.11.2026: palstan pelaajalle luvataan App Helpiin jakso ahtaan näytön
        // kytkimistä. Nimet luetaan ruudun merkkijonoista, joten uudelleennimetty kytkin
        // kaatuu tähän eikä jää vanhalla nimellä lupaukseksi.
        assertMentions(
            listOf("small_screen"),
            listOf(
                "settings_device_section", "settings_fold_board", "settings_board_extras",
                "settings_board_extras_toggle", "settings_swap_dice_toggle", "settings_skip_game_toggle",
                "settings_fold_playing", "settings_dice_swap_toggle", "board_players_link",
            ).map { strings.getValue(it) } + listOf("Back", "Refresh"),
        )
    }

    @Test
    fun suurempiNoppaEnsinSanotaan() {
        // Tommin tilaus 28.11.2026 (palstan säie 64419): kytkin on oletuksena päällä, joten se
        // muuttaa jonoa pyytämättä. Manuaalin on sanottava se siirron ja asetusten kohdalla.
        val name = strings.getValue("settings_higher_die_first_toggle")
        assertMentions(listOf("move"), listOf(name, "Swap Dice"))
        assertMentions(listOf("settings"), listOf(name))
    }

    @Test
    fun saneluSanotaan() {
        // 24.12.2026: ääni menee laitteen puhepalvelulle, joten manuaalin on sanottava se.
        // 30.12.2026: jokaisen kentän kohdalla jossa mikrofoni on, myös viesteissä.
        for (key in listOf("d_marks", "d_reminders", "reply", "forum", "report")) {
            assertMentions(
                listOf(key),
                listOf(strings.getValue("board_dictate"), "speech recognition", "send the sound to its provider"),
            )
        }
    }

    @Test
    fun tilinLuontiSanotaan() {
        // Tommin päätös 27.9.2026: tili luodaan sivustolla, ja manuaalin on sanottava se.
        // 1.10.2026 linkki Create Account -sivulle poistettiin (Play Consolen Data safety
        // laskee ohjauksen tilin luonniksi), joten kirjautumisruutu ei saa avata /bg/create-sivua
        // eikä manuaali saa luvata sitä. Sivun nimi jää
        // site_only-vastaukseen lihavoimatta, koska ruudulla sitä ei enää ole.
        assertMentions(listOf("about"), listOf("dailygammon.com", "email"))
        assertTrue("dailygammon.com" in strings.getValue("login_no_account"))
        assertFalse(strings.getValue("help_a_about").contains("Create Account"))
        val login = File("src/main/kotlin/fi/tommi/dg/app/ui/LoginScreen.kt").readText()
        assertFalse("LoginScreen avaa /bg/create-sivun", "\"bg/create\"" in login)
    }

    @Test
    fun lihavointiOnParillinenJaKokonainen() {
        // 29.9.2026: vastausten nimet lihavoidaan <b>-merkinnällä. Pariton merkintä lihavoisi
        // loput vastauksesta, ja tyhjä tai sisäkkäinen näkyisi ruudulla väärin ilman virhettä.
        for ((key, text) in strings.filterKeys { it.startsWith("help_a_") }) {
            val tags = Regex("</?b>").findAll(text).map { it.value }.toList()
            assertTrue("$key: <b> ja </b> eivät vuorottele: $tags", tags.withIndex().all { (i, t) -> t == if (i % 2 == 0) "<b>" else "</b>" })
            assertTrue("$key: tyhjä lihavointi", "<b></b>" !in text)
        }
    }

    @Test
    fun valiotsikkoAloittaaKappaleensa() {
        // 3.10.2026: pitkien vastausten väliotsikot ovat <i>-merkinnällä, omalla rivillään
        // kappaleen alussa. Keskellä virkettä oleva <i> piirtyisi otsikkokirjaimella, ja
        // otsikko ilman tekstiä perässään ei otsikoisi mitään.
        for ((key, text) in strings.filterKeys { it.startsWith("help_a_") }) {
            for (p in text.split("\n\n")) {
                if ("<i>" in p || "</i>" in p) {
                    assertTrue("$key: väliotsikko ei aloita kappaletta omalla rivillään: $p", Regex("(?s)<i>[^<\n]+</i>\n[^\n].*").matches(p))
                    assertTrue("$key: kaksi väliotsikkoa samassa kappaleessa: $p", p.indexOf("<i>", 1) < 0)
                }
            }
        }
    }

    @Test
    fun lihavoidutNimetOvatRuudulla() {
        // Tommin kysymys 29.9.2026: portti huomasi puuttuvan maininnan mutta ei poistettua
        // toimintoa, ja samana päivänä vastaus lupasi jo poistetut Copy settings ja Paste
        // settings -napit. Poistettu nappi vie merkkijononsa mukanaan, joten jokaisen lihavoidun
        // nimen on löydyttävä jostain muusta kuin help_-merkkijonosta. Poikkeukset ovat nimiä
        // jotka tulevat sivuston sivulta tai Androidilta eivätkä ole sovelluksen omia.
        val notOurs = setOf(
            "Active Game", // sivuston linkki, sovellus ei näytä sitä (docs/KOHDE.md)
            "Background Color", // sivuston asetuslomakkeen kenttä
            "Roll Dice", // sivuston nappi, nimi luetaan sivulta
            "Verify Decline", // sivuston vahvistusruutu
            "Verify Double", // sivuston vahvistusruutu
            "Save to Drive", // Androidin jakovalikon kohde
            "Game Dashboard", // ChromeOSin ikkunavalikko, testaajan kaappauksesta 15.10.2026
            "Screen size", // sama valikko
            "Resizable", // sama valikko
        )
        val ui = strings.filterKeys { !it.startsWith("help_") }.values.joinToString("\n")
        val named = strings.filterKeys { it.startsWith("help_a_") }.values
            .flatMap { Regex("<b>(.*?)</b>").findAll(it).map { m -> m.groupValues[1] }.toList() }
            .toSet()
        val gone = named.filter { it !in ui && it !in notOurs }
        assertTrue("manuaali lihavoi nimiä joita ruudulla ei ole (poistettu tai nimetty uudelleen): $gone", gone.isEmpty())
        val stale = notOurs.filter { it !in named }
        assertTrue("poikkeuslistassa nimiä joita manuaali ei enää mainitse: $stale", stale.isEmpty())
    }

    @Test
    fun selitteidenLihavoidutNimetOvatRuudulla() {
        // Tommin tilaukset 4.12.2026: Settingsin selitteet App Helpin tyyliin, sitten seitsemän
        // muuta selitettä (Tap to play -huomautukset, viestiruutu, Marks, Players, Lounge,
        // Top Pagen kesken jäänyt lähetys). Ruudun nimet `<b>`-merkinnällä. Sama vartija kuin
        // [lihavoidutNimetOvatRuudulla]: nimen on löydyttävä merkkijonosta jota ei ole merkitty,
        // eli itse napista tai kytkimestä. Poikkeukset ovat sivuston omia nimiä, jotka sovellus
        // lukee sivulta eikä pidä merkkijonoissaan.
        val notOurs = setOf(
            "Change Password", // sivuston profiilisivu
            "Public Profile", // sama
            "Roll Dice", // sivuston nappi, nimi luetaan sivulta
            "Verify Double", // sivuston vahvistusruutu
            "To Top", // sivuston linkki (BoardScreen TO_TOP_SUBMIT)
            "Beaver!", // sivuston nappi (BoardScreen BEAVER_SUBMIT)
            "Review Game", // sivuston sivu
            "Update Preferences", // sivuston asetuslomakkeen nappi
            "Confirmation on offering doubles", // sivuston asetuslomakkeen kenttä
            "Home boards on left side", // sama
            "Previous 100", // sivuston sivutuslinkki pelaajalistassa
            "Next 100", // sama
        )
        val marked = strings.filter { (k, v) -> !k.startsWith("help_") && "<b>" in v }
        assertTrue(marked.size >= 30)
        val ui = strings.filter { (k, v) -> !k.startsWith("help_") && "<b>" !in v }.values.joinToString("\n")
        val named = marked.values
            .flatMap { Regex("<b>(.*?)</b>").findAll(it).map { m -> m.groupValues[1] }.toList() }
            .toSet()
        val gone = named.filter { it !in ui && it !in notOurs }
        assertTrue("selite lihavoi nimiä joita ruudulla ei ole: $gone", gone.isEmpty())
        val stale = notOurs.filter { it !in named }
        assertTrue("poikkeuslistassa nimiä joita selitteet eivät enää mainitse: $stale", stale.isEmpty())
        // `stringResource` pudottaa merkinnän hiljaa, joten merkitty selite luetaan namesStyledillä
        // tai, kun se muotoillaan argumentein, nimet poimitaan boldNamesOfilla.
        val screens = File("src/main/kotlin/fi/tommi/dg/app/ui").listFiles()!!
            .filter { it.name.endsWith(".kt") }
            .joinToString("\n") { it.readText() }
        val plain = marked.keys.filter {
            !Regex("""(namesStyled|boldNamesOf)\(R\.string\.$it\)""").containsMatchIn(screens)
        }
        assertTrue("merkitty selite ilman namesStyled- tai boldNamesOf-kutsua: $plain", plain.isEmpty())
    }

    @Test
    fun sivustolleJaavatNimelta() {
        // Tommin tilaus 29.9.2026: docs/KOHDE.md › Sivuston toiminnot joita sovellus ei tee on
        // manuaalissa yhtenä vastauksena. Nimet ovat sivuston omat, joten pelaaja tunnistaa ne.
        // Donations puuttuu tarkoituksella, ks. kommentti strings.xml:ssä.
        assertMentions(
            listOf("site_only"),
            listOf("Create Account", "Change Password", "Public Profile", "Mini", "Background Color"),
        )
        // Active Game tuli sovellukseen 8.11.2026 (katselulauta), joten se ei saa enää olla
        // sivustolle jäävien joukossa.
        assertTrue("help_a_site_only mainitsee Active Gamen", "Active Game" !in answers("site_only"))
        assertTrue("help_a_site_only mainitsee lahjoitukset", "Donat" !in answers("site_only"))
    }

    @Test
    fun valilehdetNimelta() {
        assertMentions(listOf("tabs"), listOf("tab_matches", "tab_lounge", "tab_discussion", "tab_messages", "tab_info").map { strings.getValue(it) })
    }

    @Test
    fun katkohistoriaNimelta() {
        // Info-rivin nimi sekä välilehtien luettelossa että kortin kohdassa (18.9.2026).
        assertMentions(listOf("tabs"), listOf(strings.getValue("info_drops_label")))
        assertMentions(listOf("unconfirmed"), listOf(strings.getValue("info_drops_label"), strings.getValue("tab_info")))
    }

    @Test
    fun lajittelunapitNimelta() {
        val cols = listOf("col_grace", "col_time_pool", "col_round", "col_length", "col_opponent").map { strings.getValue(it) }
        assertMentions(listOf("order"), cols + listOf(strings.getValue("top_sort_by")))
        assertMentions(listOf("d_sort"), cols + listOf(strings.getValue("top_sort_by")))
        // Turnauslistan lajittelu ja suodatin nimeltä (29.11.2026).
        assertMentions(
            listOf("d_tournament"),
            listOf("own_tournaments_sort_rarity", "own_tournaments_sort_name", "top_sort_by").map { strings.getValue(it) },
        )
        assertMentions(listOf("open"), listOf(strings.getValue("top_refresh")))
        // Katselulaudan napit nimeltä (8.11.2026).
        assertMentions(listOf("open"), listOf("viewer_first", "viewer_prev", "viewer_next", "viewer_last").map { strings.getValue(it) })
    }

    @Test
    fun lautatyylitNimelta() {
        val styles = strings.keys.filter { it.startsWith("settings_board_style_") }.map { strings.getValue(it) }
        // Joka tyylillä on nimensä, ja App Help nimeää ne kaikki.
        assertEquals(BoardStyle.entries.size, styles.size)
        assertMentions(listOf("look"), styles)
        assertMentions(listOf("look"), listOf(strings.getValue("settings_theme"), strings.getValue("settings_board_style"),strings.getValue("settings_dice_style"), strings.getValue("settings_score_style"), strings.getValue("settings_busy_style")))
    }

    @Test
    fun suunnanOletuksetSanotaan() {
        // Tommin päätös 10.10.2026 (`docs/UI.md` › Suunta on oletuksena vapaa): pystylukko on
        // oletuksena pois ja lauta seuraa laitetta. Ohje sanoo molemmat oletukset, ja ne
        // luetaan säilöjen lähdekoodista, jotta oletuksen vaihto kaataa tämän ennen ohjetta.
        val lock = File("src/main/kotlin/fi/tommi/dg/app/session/PortraitLockStore.kt").readText()
        val board = File("src/main/kotlin/fi/tommi/dg/app/session/BoardRotationStore.kt").readText()
        assertTrue("pystylukon oletus muuttui: help_a_settings vanheni", "getBoolean(KEY, false)" in lock)
        assertTrue("laudan suunnan oletus muuttui: help_a_settings vanheni", "getBoolean(KEY, true)" in board)
        assertMentions(
            listOf("settings"),
            listOf(
                "<b>Keep lists and messages upright</b>, which is off unless you turn it on",
                "<b>Turn the board with the device</b>, which is on unless you turn it off",
                // Laitekohtainen suositus (Tommin tilaus 10.10.2026): puhelimelle pakotukset.
                "On a phone we suggest turning on <b>Keep lists and messages upright</b>",
                "turning off <b>Turn the board with the device</b>",
                // Tabletilla ei pakotusta lainkaan (Tommin päätös 2.11.2026, `orientationFor` `largeScreen`).
                "On a tablet every screen turns with the device and nothing turns it for you",
            ),
        )
    }

    @Test
    fun kaannonOdotusSanotaan() {
        // Tommin tilaus ja valinnat 15.10.2026 (`docs/UI.md` › Odotusmerkki käännössä): kääntö
        // himmentää ruudun odotuksen ilmaisimella ja tekstillä, kunnes ruutu on kääntynyt. Kutsu ja
        // teksti luetaan lähteistä, jotta ilmaisimen poisto tai tekstin vaihto kaataa tämän ennen ohjetta.
        val main = File("src/main/kotlin/fi/tommi/dg/app/MainActivity.kt").readText()
        assertTrue("RotationWait ei ole enää ruutujen päällä: ohje vanheni", "RotationWait(" in main)
        // Oma kääntö laudalla (Tommin valinta 19.10.2026): ohje lupaa sen, joten kutsun on annettava lupa.
        assertTrue("RotationWait ei enää käännä laudalla itse: ohje vanheni", "takeOver = onBoard" in main)
        assertEquals("Turning the screen…", strings["rotation_wait"])
        assertMentions(
            listOf("settings"),
            listOf(
                "When you turn the device, the screen dims with the shape from <b>Waiting for DailyGammon</b>",
                "the words Turning the screen until the screen has turned",
                "the app turns it itself and goes on turning it with the device until you leave the board",
            ),
        )
        assertMentions(listOf("look"), listOf("in the middle of the screen while the device turns"))
    }

    @Test
    fun laiteasetustenKytkimetNimelta() {
        val toggles = strings.keys.filter { it.startsWith("settings_") && it.endsWith("_toggle") }.map { strings.getValue(it) }
        assertTrue(toggles.size >= 8)
        assertMentions(listOf("settings"), toggles)
        assertMentions(listOf("settings"), listOf(strings.getValue("settings_wallpaper"), strings.getValue("settings_board_style"), strings.getValue("settings_device_section")))
    }

    @Test
    fun ongelmaraporttiNimeltaJaRajaus() {
        // Tommin valinnat 3.12.2026: Info-rivi, Email ja kuvan rasti nimeltä, vastaanottaja
        // sanottuna, ja vastaus lupaa ettei tekstissä ole tunnuksia (`ProblemReportTest` vartioi
        // lupauksen koodissa) mutta kertoo että kuvassa voi olla vastustajan nimi.
        val label = strings.getValue("report_label")
        assertMentions(
            listOf("report"),
            listOf(
                label,
                strings.getValue("report_email"),
                strings.getValue("report_attach_picture"),
                strings.getValue("tab_info"),
                fi.tommi.dg.app.ProblemReport.ADDRESS,
                "password",
                "the chat can be in it",
                "sends nothing",
            ),
        )
        assertMentions(listOf("tabs"), listOf(label))
    }

    @Test
    fun jononNappiJaInboxinTeotNimelta() {
        assertMentions(listOf("take"), listOf(strings.getValue("messages_queue_fetch")))
        assertMentions(listOf("archive"), listOf(strings.getValue("messages_export_action"), strings.getValue("backup_set_up"), strings.getValue("backup_now")))
        assertMentions(listOf("d_archive"), listOf(strings.getValue("messages_export_action"), strings.getValue("backup_set_up")))
        // Roskakori 6.10.2026: poiston, perumisen ja palautuksen napit nimeltä.
        assertMentions(
            listOf("archive"),
            listOf(
                strings.getValue("messages_delete_action"),
                strings.getValue("messages_delete_message"),
                strings.getValue("messages_copy_text"),
                strings.getValue("messages_undo"),
                strings.getValue("messages_restore"),
            ),
        )
        // Tilikohtainen arkisto (16.9.2026): väitteen on nimettävä ne teot joita rajaus koskee.
        assertMentions(listOf("d_accounts"), listOf(strings.getValue("messages_export_action"), strings.getValue("backup_set_up"), strings.getValue("action_sign_out")))
    }

    @Test
    fun laudanViereisetNimelta() {
        assertMentions(listOf("beside"), listOf(strings.getValue("board_chat_open"), strings.getValue("board_chat_reply"), strings.getValue("board_reminder_cube")))
        assertMentions(listOf("skip"), listOf(strings.getValue("board_skip_game")))
        // Merkitty asema: linkki laudalla ja lista otteluluettelossa nimeltä (15.9.2026).
        assertMentions(listOf("d_marks"), listOf(strings.getValue("board_mark_position"), strings.getValue("board_reminders_title"), strings.getValue("tab_matches")))
        // Vientilinkit profiililla (16.9.2026): merkki kulkee `.sgf`:ssä, ja manuaalin on nimettävä molemmat linkit.
        assertMentions(listOf("d_marks"), listOf(strings.getValue("page_export_share"), strings.getValue("page_export_share_sgf")))
    }

    @Test
    fun loungenJaForuminTeotNimelta() {
        assertMentions(listOf("join"), listOf(strings.getValue("lounge_join"), strings.getValue("lounge_signup"), strings.getValue("lounge_signup_cancel")))
        assertMentions(listOf("forum"), listOf(strings.getValue("discussion_new"), strings.getValue("discussion_add_comment")))
    }

    @Test
    fun selaimenSkriptiNimetaanJaSeOnRepossa() {
        // Selaimessa luetut viestit arkistoon (Tommin päätös 13.12.2026). Manuaali nimeää
        // skriptin tiedostonimellä ja kansiolla, joten tiedoston on oltava siellä, ja sen
        // kahden napin nimet on luettava skriptistä eikä muistista.
        val one = answers("one_device")
        assertMentions(listOf("one_device"), listOf(strings.getValue("messages_import_action"), "dg-message-keeper.user.js", "folder browser"))
        // Osoite on julkinen repo eikä tämä työrepo, joka on yksityinen (julkaisu 13.12.2026
        // löysi ohjeen osoittavan yksityiseen repoon, jota kukaan muu ei voi avata).
        assertTrue("one_device osoittaa yksityiseen repoon", "tommihaa/DGAndroid" !in one)
        assertTrue("one_device ei nimeä julkista repoa", "github.com/tommihaa/dg-android" in one)
        // Tahdistustyökalu on vain työrepossa, joten julkisessa repossa tämä ohitetaan.
        File("../tyokalut/julkinen.py").takeIf { it.exists() }?.readText()?.let { julkinen ->
            assertTrue("browser/ ei ole julkisella pinnalla (tyokalut/julkinen.py)", "\"browser/\"" in julkinen)
        }
        val script = File("../browser/dg-message-keeper.user.js")
        assertTrue("browser/dg-message-keeper.user.js puuttuu", script.exists())
        val code = script.readText()
        listOf("Download", "Clear").forEach { nappi ->
            assertTrue("one_device nimeää napin $nappi", nappi in one)
            assertTrue("skriptissä ei ole nappia $nappi", "textContent = '$nappi'" in code)
        }
        // Kuva on piirretty skriptin laatikosta 29.12.2026. Jos laatikon teksti muuttuu, niin
        // kuva piirretään uudestaan (`tyokalut/ohjekuva.py`).
        assertTrue("skriptin laatikon teksti ei ole kuvan teksti", "'Pages for DG Android: '" in code)
        assertTrue("kuvan paikka puuttuu vastauksesta", "<annotation picture=\"browser_window\">" in one)
        assertTrue("kuva puuttuu ruudulta", "R.drawable.help_browser_window" in helpScreen)
    }

    /**
     * Napautuskuvan nappien nimet ovat vastauksessa ja kuvan kuvauksessa (29.12.2026). Kuvan
     * piirtäjä on vain työrepossa, joten julkisessa repossa sen osa ohitetaan.
     */
    @Test
    fun napautuskuvanNimetOvatVastauksessa() {
        val names = listOf("Roll Dice", "Double", "Swap Dice", "Submit Move")
        assertMentions(listOf("small_screen"), names)
        val description = strings.getValue("help_picture_tap_spots")
        val drawing = File("../tyokalut/ohjekuva_piirto.py").takeIf { it.exists() }?.readText()
        names.forEach { name ->
            assertTrue("kuvaus ei mainitse: $name", name in description)
            assertTrue("kuvassa ei ole: $name", drawing == null || "\"$name\"" in drawing)
        }
    }

    /**
     * Android litistää merkkijonon oikean rivinvaihdon välilyönniksi, joten kappalejako tehdään
     * merkinnällä `\n`. F.5, `about` ja `gestures` näkyivät siksi laitteella ilman jakoa
     * (Tommi 29.12.2026: *"todella tiivistä tekstiä luettaviksi asennusohjeiksi"*). [strings]
     * muuttaa merkinnän rivinvaihdoksi, joten tämä lukee tiedoston itse.
     */
    @Test
    fun ohjeenKappalejakoSailyyLaitteella() {
        val xml = File("src/main/res/values/strings.xml").readText()
        val litistyvat = Regex("""<string name="(help_[a-z_0-9]+)"[^>]*>(.*?)</string>""", RegexOption.DOT_MATCHES_ALL)
            .findAll(xml)
            .filter { "\n" in it.groupValues[2] }
            .map { it.groupValues[1] }
            .toList()
        assertTrue("Rivinvaihto katoaa laitteella, käytä merkintää \\n: $litistyvat", litistyvat.isEmpty())
    }

    @Test
    fun tuontiLuvataanJaSenSaantoSanotaan() {
        // Tuonti tuli 16.9.2026 (Tommin tilaus), ja se vain lisää eikä koskaan korvaa.
        // Manuaalin on nimettävä nappi, sanottava sääntö ja kerrottava mitä tiedosto kantaa.
        // Merkityt asemat tulivat tiedostoon 20.10.2026 (Tommin valinta), ja siihen asti
        // manuaali sanoi niiden puuttuvan; nyt sen on sanottava niiden olevan mukana.
        assertMentions(listOf("move_device", "archive"), listOf(strings.getValue("messages_import_action"), strings.getValue("messages_export_action")))
        val move = answers("move_device")
        assertTrue("move_device ei sano että laitteen oma jää ennalleen", "left as it is" in move)
        assertTrue("move_device ei sano että merkit siirtyvät", "phrases and marked positions come in" in move)
        // Pikaviestien järjestys lisäyshetken mukaan (Tommin vahvistus 20.10.2026): tuonti saa
        // siirtää omia nappeja, joten manuaalin on sanottava järjestyksen sääntö.
        assertTrue("move_device ei sano pikaviestien järjestystä", "same order on both, oldest first" in move)
        assertTrue("archive ei sano pikaviestien järjestystä", "in the order they were saved, oldest first" in answers("archive"))
        val archive = answers("archive")
        assertTrue("archive ei sano ettei tuonti korvaa", "nothing already here is changed" in archive.lowercase())
        assertTrue("archive ei luettele tiedoston sisältöä", "messages, reminders, phrases and marked positions" in archive)
    }

    /**
     * Viittaus toiseen jaksoon kantaa jakson koodin ja kysymyksen (Tommin tilaus 8.11.2026:
     * *"E.6 Rating colours sisältö pitäisi viitata C.2"*). Koodi lasketaan ruudulla
     * `HelpScreen.kt`:n järjestyksestä, joten uusi kysymys voi siirtää sitä. Tämä kaatuu, jos
     * koodin perässä oleva kysymys ei ole se jonka ruutu sille koodille numeroi.
     */
    @Test
    fun jaksoviittauksenKoodiOsuuKysymykseen() {
        val numbering = mutableMapOf<String, String>()
        var group = -1
        var item = 0
        for (line in helpScreen.lines()) {
            if ("HelpGroup(" in line && "data class" !in line) {
                group++
                item = 0
            }
            Regex("""HelpItem\(R\.string\.(help_q_\w+)""").findAll(line).forEach {
                item++
                numbering["${'A' + group}.$item"] = it.groupValues[1]
            }
        }
        assertEquals("C.2 on värien kysymys", "help_q_colours", numbering["C.2"])
        var found = 0
        for ((key, text) in strings) {
            for (m in Regex("""\b([A-H]\.\d+) ([^?.]+\?)""").findAll(text)) {
                val code = m.groupValues[1]
                val expected = numbering[code]?.let { strings[it] }
                assertEquals("$key: $code ei ole kysymys ${m.groupValues[2]}", expected, m.groupValues[2])
                found++
            }
        }
        assertTrue("viittauksia löytyi $found", found >= 4)
    }

    /**
     * Korostus linkkinä (Tommin tilaus 8.11.2026): ruudun nimi vie ruutuun vain kun kohde on
     * yksiselitteinen, ja teon nimi (nappi) jää linkittä. Jokainen jaksoviittaus osuu jaksoon.
     */
    @Test
    fun korostuksenLinkkiOsuuOikeaanKohteeseen() {
        val plain = strings.mapValues { it.value.replace(Regex("<[^>]+>"), "") }
        val links = helpNameLinks(plain)
        assertEquals(HelpLink.Tab(DgTab.Matches), links["Top Page"])
        assertEquals(HelpLink.Tab(DgTab.Info), links["Info"])
        assertEquals(HelpLink.Info(InfoSection.Drops), links["Connection drops"])
        assertEquals(HelpLink.Info(InfoSection.PlayersLinks), links["Players' links"])
        assertEquals(HelpLink.Settings, links["Settings"])
        assertEquals(HelpLink.Settings, links["This device"])
        assertEquals(HelpLink.Settings, links["Game sounds"])
        for (action in listOf("Refresh", "Log Out", "Double", "Board", "Update Preferences", "DailyGammon", "Play")) {
            assertEquals("$action ei ole ruutu", null, links[action])
        }
        val bold = strings.filterKeys { it.startsWith("help_a_") }.values
            .flatMap { Regex("<b>([^<]+)</b>").findAll(it).map { m -> m.groupValues[1] }.toList() }
            .toSet()
        assertTrue("linkkejä ${bold.count { it in links }}", bold.count { it in links } >= 40)
        val refs = strings.filterKeys { it.startsWith("help_a_") }.values
            .flatMap { SECTION_REFERENCE.findAll(it).map { m -> m.groupValues[1] }.toList() }
        assertTrue(refs.isNotEmpty())
        refs.forEach { assertTrue("$it ei ole jakso", questionFor(it) != null) }
    }
}
