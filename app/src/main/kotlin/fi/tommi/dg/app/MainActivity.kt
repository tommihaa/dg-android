package fi.tommi.dg.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.os.SystemClock
import android.view.View
import android.view.ViewTreeObserver
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import android.content.pm.ActivityInfo
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalConfiguration
import fi.tommi.dg.app.ui.MarksViewModel
import fi.tommi.dg.app.ui.ScreenFadeGate
import fi.tommi.dg.app.ui.fadingComposable
import kotlinx.coroutines.delay
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import fi.tommi.dg.app.session.SettingsTransfer
import fi.tommi.dg.app.session.appLockAvailable
import fi.tommi.dg.app.session.requestAppLockAuthentication
import fi.tommi.dg.app.ui.AppLockScreen
import fi.tommi.dg.app.ui.ArchiveEdgeState
import fi.tommi.dg.app.ui.ArchiveExportFilename
import fi.tommi.dg.app.ui.BackupUiState
import fi.tommi.dg.app.ui.BackupStatus
import fi.tommi.dg.app.ui.BoardRoute
import fi.tommi.dg.app.ui.PageRoute
import fi.tommi.dg.app.ui.PageScreen
import fi.tommi.dg.app.ui.PageContent
import fi.tommi.dg.app.ui.PageUiState
import fi.tommi.dg.app.ui.PageViewModel
import fi.tommi.dg.app.ui.SessionExpiredState
import fi.tommi.dg.app.ui.BoardScreen
import fi.tommi.dg.app.ui.MatchReplyUi
import fi.tommi.dg.app.ui.TapToPlayUi
import fi.tommi.dg.app.ui.BoardUiState
import fi.tommi.dg.app.ui.NotABoardKind
import fi.tommi.dg.app.ui.BoardViewModel
import fi.tommi.dg.app.ui.DISCUSSION_ROUTE
import fi.tommi.dg.app.ui.DgTab
import fi.tommi.dg.app.ui.ExportUiState
import fi.tommi.dg.app.ui.DgTabAccent
import fi.tommi.dg.app.ui.DgTabRow
import fi.tommi.dg.app.ui.DgTheme
import fi.tommi.dg.app.session.AppTheme
import fi.tommi.dg.app.session.enter
import fi.tommi.dg.app.session.leave
import fi.tommi.dg.app.session.BoardStyle
import fi.tommi.dg.app.ui.LocalBusyDeco
import fi.tommi.dg.app.ui.LocalBusyStyle
import fi.tommi.dg.app.ui.RotationWait
import fi.tommi.dg.app.ui.LocalPlayerRating
import fi.tommi.dg.app.ui.LocalPlayerRatingByName
import fi.tommi.dg.app.ui.LocalPlayerIdByName
import fi.tommi.dg.app.ui.LocalRarityOn
import fi.tommi.dg.app.ui.LocalTournamentRounds
import fi.tommi.dg.app.session.TournamentRoundsStore
import fi.tommi.dg.app.ui.DiscussionScreen
import fi.tommi.dg.app.ui.DropsScreen
import fi.tommi.dg.app.ui.PlayersLinksScreen
import fi.tommi.dg.app.ui.DiscussionUiState
import fi.tommi.dg.app.ui.DiscussionViewModel
import fi.tommi.dg.app.ui.HelpScreen
import fi.tommi.dg.app.ui.HideSystemBarsWhileVisible
import fi.tommi.dg.app.ui.INFO_ROUTE
import fi.tommi.dg.app.ui.InfoScreen
import fi.tommi.dg.app.ui.InfoSearchViewModel
import fi.tommi.dg.app.ui.InfoSection
import fi.tommi.dg.app.ui.LOUNGE_ROUTE
import fi.tommi.dg.app.ui.LoungeScreen
import fi.tommi.dg.app.ui.MatchesSegment
import fi.tommi.dg.app.ui.OwnTournamentsUiState
import fi.tommi.dg.app.ui.OwnTournamentsViewModel
import fi.tommi.dg.app.ui.LoungeUiState
import fi.tommi.dg.app.ui.LoungeViewModel
import fi.tommi.dg.app.ui.LocalDgWallpaper
import fi.tommi.dg.app.ui.LocalReportTyping
import fi.tommi.dg.app.ui.rememberDgWallpaper
import fi.tommi.dg.app.ui.dgScreenBackground
import kotlin.random.Random
import fi.tommi.dg.app.ui.tabFor
import fi.tommi.dg.app.ui.swipeBetweenTabs
import fi.tommi.dg.app.ui.swipeTarget
import fi.tommi.dg.app.ui.LocalScrollToTop
import fi.tommi.dg.app.ui.LocalGestures
import fi.tommi.dg.app.session.Gesture
import fi.tommi.dg.app.session.activeGestures
import fi.tommi.dg.app.session.gesturesNamed
import fi.tommi.dg.app.ui.LocalPlayerMenu
import fi.tommi.dg.app.ui.LocalSavedMessages
import fi.tommi.dg.app.ui.SavedMessages
import fi.tommi.dg.app.ui.SavedMessagesDialog
import fi.tommi.dg.app.ui.conversationKey
import fi.tommi.dg.app.ui.PlayerMenuActions
import fi.tommi.dg.app.ui.woodSoundsNamed
import fi.tommi.dg.app.ui.MESSAGES_ROUTE
import fi.tommi.dg.app.ui.MARKS_ROUTE
import fi.tommi.dg.app.ui.CHANGES_ROUTE
import fi.tommi.dg.app.ui.HELP_ROUTE
import fi.tommi.dg.app.ui.ChangesScreen
import fi.tommi.dg.app.ui.MarksScreen
import fi.tommi.dg.app.ui.MessagesScreen
import fi.tommi.dg.app.ui.trashGroups
import fi.tommi.dg.app.ui.InvitationActionUiState
import fi.tommi.dg.app.ui.MessagesViewModel
import fi.tommi.dg.app.ui.QueueUiState
import fi.tommi.dg.app.ui.SettingsScreen
import fi.tommi.dg.app.ui.SettingsUiState
import fi.tommi.dg.app.ui.SettingsViewModel
import fi.tommi.dg.app.ui.SETTINGS_ROUTE
import fi.tommi.dg.app.ui.HelpLink
import fi.tommi.dg.app.ui.TOP_ROUTE
import fi.tommi.dg.app.ui.TopScreen
import fi.tommi.dg.app.ui.TopUiState
import fi.tommi.dg.app.ui.tabRowInsets
import fi.tommi.dg.app.ui.TopViewModel
import fi.tommi.dg.domain.MatchId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * `FragmentActivity` eikä `ComponentActivity`: `BiometricPrompt` vaatii sen.
 */
class MainActivity : FragmentActivity() {

    /**
     * **Käynnistysruudun kuutio kääntyy loppuun (Tommin tilaus 1.10.2026).** Järjestelmä
     * poistaa käynnistysruudun heti kun ensimmäinen ruutu on piirretty, ja nopea käynnistys
     * katkaisisi tuplauksen kierron kesken. Ensimmäistä ruutua pidätetään siksi kierron
     * loppuun, ja järjestelmä poistaa ruutunsa sen jälkeen itse. Animaatio ja kesto ovat
     * teemassa (`values-v31/themes.xml`).
     *
     * **Pidätys eikä `setOnExitAnimationListener` (3.10.2026).** Kuuntelija siirtää ruudun
     * sovellukselle, ja siirrossa kuvake on `SurfaceView`, jonka sisältö tulee järjestelmän
     * prosessista ja jonka taustana on kuvakkeen musta pohja. Siirron ensimmäisessä
     * kehyksessä pinta oli toisinaan tyhjä, jolloin kuution paikalla näkyi pelkkä pohja,
     * ja se tapahtui ennen kuin kuuntelija ehti tehdä mitään. Pidätyksessä siirtoa ei ole.
     * Mittaus: `docs/UI.md` › Oikea tahko 16 ja käynnistysruudun kierto.
     *
     * Kierron alku ei ole luettavissa ilman kuuntelijaa. Kylmässä käynnistyksessä se osui
     * −40…+66 ms prosessin alusta (SM-T970, kolme ajoa), joten raja lasketaan prosessin
     * alusta marginaalin kanssa. Prosessin myöhempi aktiviteetti laskee omasta luonnistaan,
     * ja uudelleenluonti (`savedInstanceState`, esim. kierto) ei näytä ruutua eikä pidätä.
     */
    private fun keepSplashUntilCubeTurned(savedInstanceState: Bundle?) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || savedInstanceState != null) return
        val anchor = if (splashAnchoredToProcess) {
            SystemClock.uptimeMillis()
        } else {
            splashAnchoredToProcess = true
            Process.getStartUptimeMillis() + SPLASH_START_MARGIN_MS
        }
        val turned = anchor + SPLASH_TURN_MS
        val content = findViewById<View>(android.R.id.content)
        content.viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                if (SystemClock.uptimeMillis() < turned) return false
                content.viewTreeObserver.removeOnPreDrawListener(this)
                return true
            }
        })
    }

    @OptIn(ExperimentalLayoutApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        // **Palkkien ikonit kerrotaan tässä, ja 26.8.2026 alkaen ne kerrotaan yöasetuksen
        // mukaan.** Argumentiton `enableEdgeToEdge()` lukisi saman asetuksen itse, mutta
        // ero on siinä mitä tapahtuu kun asetus ja sovelluksen tausta ovat eri mieltä.
        // Ennen tummaa teemaa sovellus piirsi aina vaalean taustan, jolloin yötilan
        // valitsemat vaaleat ikonit jäivät vaalealle taustalle eli näkymättömiin (mitattu
        // Pixel 8a, 21.8.2026), ja siksi tyyli lyötiin kiinni vaaleaksi. Nyt tausta seuraa
        // yöasetusta, joten ikonien on seurattava samaa asetusta eikä vakiota.
        //
        // `light` tarkoittaa vaaleaa **taustaa** ja siis tummia ikoneita, ei vaaleita.
        // Lautaruutu on tämän poikkeus ja hoitaa oman tilansa itse, ks.
        // `DarkSystemBarIconsWhileVisible`.
        //
        // Yöasetuksen vaihto käynnistää activityn uudelleen (`uiMode` ei ole
        // `configChanges`-listalla), joten tämä luetaan uudelleen silloin kun se muuttuu.
        val night = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES
        val barStyle = if (night) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
        super.onCreate(savedInstanceState)
        keepSplashUntilCubeTurned(savedInstanceState)

        // **Näyttöloven alle saa piirtää (Tommin päätös 16.9.2026), ja luvan antaa
        // `enableEdgeToEdge` yllä.** Se asettaa API 30:stä alkaen `ALWAYS` ja API 28–29:ssä
        // `SHORT_EDGES` (luettu androidx.activity 1.9.3:n tavukoodista 4.10.2026). Tässä
        // ollut oma `SHORT_EDGES`-asetus ajettiin sen jälkeen ja vaihtoi `ALWAYS`n takaisin
        // Android 15:ssä vanhentuneeseen arvoon, josta Play varoitti. Tämä on lupa eikä
        // asettelu: lukuruudut väistävät `Scaffold`in oletuksella vain palkit, joten puhelimen
        // vaakatilassa reikä voi osua reunan tekstiin. Tommi jätti sen ennalleen 29.12.2026
        // (`docs/UI.md` › Lovi ja sivupalkki).

        val container = (application as DgApplication).container

        // Kylmän käynnistyksen suunta asetetaan tässä ennen ensimmäistä ruutua eikä vasta
        // navigoinnin efektissä, jotta kädessä vaakana oleva tabletti ei ehdi kääntyä pystyyn
        // ja takaisin. Manifesti sanoi `portrait` 9.10.2026 asti, mutta ChromeOS lukitsee
        // kiinteän suunnan sovelluksen puhelimen kokoiseen ikkunaan (kaksi testaajaa
        // Chromebookilla, `docs/UI.md` › Chromebookin ikkuna). Siksi lukko on nyt koodissa.
        val freeWindow = isChromeOs(this)
        // Tabletilla suuntaa ei pakoteta (2.11.2026, ks. [orientationFor]). Luetaan kerran:
        // pienempi mitta ei muutu laitetta kääntämällä.
        val largeScreen = resources.configuration.smallestScreenWidthDp >= LARGE_SCREEN_DP
        requestedOrientation = if (container.portraitLock.get() && !freeWindow && !largeScreen) {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }

        setContent {
            // Teema asuu tässä, koska se valitsee koko sovelluksen värit (Tommi 22.9.2026).
            var appTheme by remember { mutableStateOf(container.appTheme.get()) }
            DgTheme(appTheme) {
                Surface {
                    // Lukko on prosessin käynnistyksen kohdalla, ei jokaisen taustalta
                    // palaamisen. Laite jolla ei ole omaa suojausta (ei sormenjälkeä,
                    // kasvoja eikä PIN/kuvio/salasanaa) ei voi koskaan avata tätä lukkoa,
                    // joten sellaisella laitteella sitä ei näytetä lainkaan. Lukko on asetus
                    // 27.9.2026 alkaen (`AppLockStore`, oletus pois); asetusruudussa tehty
                    // vaihto vaikuttaa seuraavasta käynnistyksestä.
                    val lockAvailable = remember { appLockAvailable(this@MainActivity) }
                    var appLockOn by remember { mutableStateOf(container.appLock.get()) }
                    var settingsFolds by remember { mutableStateOf(container.settingsFold.get()) }
                    var locked by remember { mutableStateOf(appLockOn && lockAvailable) }

                    fun retry() {
                        requestAppLockAuthentication(
                            activity = this@MainActivity,
                            onSuccess = { locked = false },
                            onFailure = { /* Jää lukkoon; käyttäjä yrittää uudelleen napista. */ },
                        )
                    }

                    LaunchedEffect(Unit) {
                        if (locked) retry()
                    }

                    if (locked) {
                        AppLockScreen(onRetry = ::retry)
                        return@Surface
                    }

                    // Odotuksen ilmaisin on koko sovelluksen asetus 21.9.2026 alkaen (Tommin
                    // tilaus *"haluaisin että asetus yltää niihin asti"*): tila asuu tässä ja
                    // tarjotaan `LocalBusyStyle`lla kaikille ruuduille, joten tyhjän ruudun
                    // keskikaari ja laudan nappilokero lukevat saman arvon. Asetusruutu
                    // kirjoittaa tähän samaan tilaan, jolloin muutos näkyy heti palattaessa.
                    var busyStyle by remember { mutableStateOf(container.busyStyle.get()) }
                    var busyDeco by remember { mutableStateOf(container.busyStyle.deco()) }
                    // Rarity-värit ovat koko sovelluksen kytkin (Tommin tilaus 26.9.2026):
                    // pois kytkettynä rating-haut palauttavat null, joten mikään ruutu ei
                    // tarvitse omaa ehtoaan. Tilana samasta syystä kuin odotuksen ilmaisin.
                    var rarityOn by remember { mutableStateOf(container.rarity.get()) }
                    // Eleiden kytkin (Tommin tilaus 20.10.2026, `GestureStore`): jokainen ele
                    // lukee `LocalGestures`ista onko se päällä, laudan veto mukaan lukien.
                    var gesturesOn by remember { mutableStateOf(container.gestures.enabled()) }
                    var gesturesOff by remember { mutableStateOf(gesturesNamed(container.gestures.off())) }
                    CompositionLocalProvider(
                        LocalGestures provides activeGestures(gesturesOn, gesturesOff),
                        LocalBusyStyle provides busyStyle,
                        LocalBusyDeco provides busyDeco,
                        LocalRarityOn provides rarityOn,
                        LocalPlayerRating provides
                            if (rarityOn) container.playerRatings::rating else { _ -> null },
                        LocalPlayerRatingByName provides
                            if (rarityOn) container.playerRatings::ratingByName else { _ -> null },
                        LocalPlayerIdByName provides container.playerRatings::userIdByName,
                        LocalTournamentRounds provides
                            if (rarityOn) container.tournamentRounds else TournamentRoundsStore.NONE,
                        // Alkamiskuukaudet turnausriveille (2.12.2026).
                        fi.tommi.dg.app.ui.LocalTournamentStarts provides container.tournamentStarts,
                    ) {

                    // Asetusten avaushaku (`docs/ASETUKSET.md` luku 2): kerran per
                    // käynnistys, lukon jälkeen, taustalla. Lauta piirtyy sillä mitä
                    // säilössä on, ja uusi lukema vaikuttaa siitä eteenpäin; epäonnistunut
                    // haku ei kirjoita mitään. Ilman tunnuksia ei haeta, koska vastaus
                    // olisi joka tapauksessa kirjautumissivu eikä asetussivu.
                    LaunchedEffect(Unit) {
                        if (container.credentials.get() != null) {
                            withContext(Dispatchers.IO) {
                                container.siteSettingsRefresher.refresh()
                            }
                        }
                    }

                    val navController = rememberNavController()

                    // **Suunta luetaan navigoinnista eikä ruudun sivuvaikutuksesta**
                    // (24.8.2026, toinen yritys). Ensimmäinen versio oli lautaruudussa
                    // `DisposableEffect`inä, joka palautti suunnan poistuessaan. Laitteella se
                    // ei purrut: laudalta palattua aktiviteetin pyydetty suunta oli
                    // `UNSPECIFIED` eikä `PORTRAIT`, eli lukko oli poissa (mitattu
                    // `dumpsys activity activities`illa, Galaxy Tab S7+ 24.8.2026). Poistuminen
                    // osuu keskelle konfiguraatiomuutosta, koska ruutu on juuri kääntymässä.
                    //
                    // Tässä asetus tehdään sen jälkeen kun kohde on jo voimassa, ja jokainen
                    // navigointi asettaa sen uudelleen. Yksi omistaja, yksi paikka, eikä
                    // riippuvuutta siitä milloin edellinen ruutu ehtii purkautua.
                    //
                    // **Pystylukko on laiteasetus 2.9.2026 alkaen** (Tommin päätös, `docs/UI.md`),
                    // ja laudan suunnalla on oma kytkimensä. Pois kytkettynä lukuruudut seuraavat
                    // laitteen asentoa (`UNSPECIFIED`), ja se on oletus 10.10.2026 alkaen
                    // (`docs/UI.md` › Suunta on oletuksena vapaa). Asetus luetaan tilana, jotta asetusruudussa
                    // tehty vaihto vaikuttaa heti eikä vasta seuraavassa navigoinnissa.
                    val entry by navController.currentBackStackEntryAsState()
                    val onBoard = entry?.destination?.route == BoardRoute.PATTERN
                    var portraitLock by remember { mutableStateOf(container.portraitLock.get()) }
                    // Koko näyttö (Tommin tilaus 30.9.2026) piilottaa palkit tässä koko
                    // sovellukselta. Tilana samasta syystä kuin pystylukko. Lautaruutu saa
                    // tiedon, jotta sen oma piilotus ei purkautuessaan tuo palkkeja takaisin.
                    var fullScreen by remember { mutableStateOf(container.fullScreen.get()) }
                    HideSystemBarsWhileVisible(enabled = fullScreen)
                    // Laudan pystytila on oma kytkimensä 23.9.2026 alkaen (Tommin päätös,
                    // oletus seuraa laitetta 10.10.2026 alkaen). Tilana samasta syystä kuin pystylukko.
                    var boardRotates by remember { mutableStateOf(container.boardRotation.get()) }
                    // Oma kääntö laudalla, kun Androidin anturi viipyy (Tommin valinta 19.10.2026,
                    // `RotationWait`). Null antaa Androidin kääntää.
                    var sensorOrientation by remember { mutableStateOf<Int?>(null) }
                    var leftHanded by remember { mutableStateOf(container.handedness.get()) }
                    // Taustakuvien kansio tilana samasta syystä kuin pystylukko: valinta asetusruudussa
                    // näkyy heti sen omassa tyhjässä tilassa. Ks. `DgWallpaper.kt`.
                    var wallpaperFolder by remember { mutableStateOf(container.wallpaper.folder()) }

                    // Kirjoitushetki (muistutus tai merkki) kääntää laudan pystyyn, koska
                    // vaakanäppäimistö vie puolet ruudusta (Tommin päätös 19.9.2026,
                    // `docs/UI.md` › Suunta lukittiin › Poikkeus). Tila asuu täällä, koska
                    // suunta on activityn.
                    var boardWriting by remember { mutableStateOf(false) }

                    // Otteluluettelon malli on activityn tasolla eikä reitin, jotta paluu
                    // laudalta ei laukaise uutta Top Page -hakua. Lista on yhä oikeaa tietoa
                    // siitä hetkestä jolloin se haettiin, ja Refresh on käyttäjän oma valinta.
                    // Poikkeus 18.9.2026: paluu toisesta sovelluksesta luettelon ollessa auki
                    // hakee sen uudestaan (`RefreshOnForeground`), koska silloin on kulunut
                    // aikaa jonka pituutta sovellus ei tiedä.
                    val topModel: TopViewModel = viewModel(
                        factory = TopViewModel.Factory(
                            container.pages,
                            container.credentials,
                            container.matchOrder,
                            container.listedRounds,
                            // Luettelon rivit ottelumuistiin, ks. `MatchMemory`.
                            container.matchMemory,
                            container.playerRatings,
                        )
                    )

                    // Kirjautumisruutu on pystyssä pystylukosta riippumatta (Tommin päätös
                    // 1.10.2026). Vaakana näppäimistö peitti Pixel 8a:lla molemmat kentät ja
                    // Log In -napin; pystyssä se peittää vain tilittömän rivin, jota tilitön
                    // käyttäjä lukee kirjoittamatta mitään. Ehto luetaan tässä eikä
                    // ruudusta, koska suunta on activityn ja sillä on yksi omistaja.
                    val topState by topModel.state.collectAsStateWithLifecycle()
                    val signingIn = entry?.destination?.route == TOP_ROUTE &&
                        topState is TopUiState.SignedOut

                    // Puhelimella kirjoittaminen kääntää ruudun pystyyn kaikilla ruuduilla, kuten
                    // laudalla (Tommin päätös 1.10.2026). Mitattu Pixel 8a:lla vaakana:
                    // näppäimistön yläpuolelle jäi noin 130 dp, eikä foorumin kuusirivinen
                    // kenttä mahtunut sinne nappeineen millään vierityksellä. Tabletti jää
                    // vaakaan, koska siellä kenttä ja nappi mahtuvat (`keepInViewWhileTyping`).
                    //
                    // Ehto on kenttäfokus ja näkyvä näppäimistö yhdessä: kosketuksella vain
                    // tekstikenttä saa fokuksen, ja näppäimistö erottaa kirjoittamisen siitä
                    // että haun jälkeen fokus jää kenttään. Paluu vaakaan odottaa hetken, koska
                    // näppäimistö voi välähtää piiloon kierron aikana, ja ilman viivettä ruutu
                    // kääntyisi edestakaisin.
                    var fieldFocused by remember { mutableStateOf(false) }
                    var swipeStep by remember { mutableStateOf(0) }
                    var scrollToTopTick by remember { mutableStateOf(0) }
                    // Pelaajavalikon "Saved messages" -kohta (`PlayerMenu.kt`): Inboxin
                    // näkymämalli syntyy vasta Inbox-reitillä, joten rajaus odottaa tässä kunnes
                    // reitti ottaa sen vastaan.
                    var pendingConversation by remember { mutableStateOf<String?>(null) }
                    val menuAccount = container.credentials.get()?.login
                    val archivedNames by remember(menuAccount) {
                        container.messages.observeOpponents(menuAccount)
                    }.collectAsStateWithLifecycle(emptyList())
                    // Arkisto pelaajittain laudan ja luettelon viestikuplaan (30.12.2026,
                    // `SavedMessages.kt`). Sama ryhmittely kuin Inboxissa, joten luvut ovat samat.
                    val conversations by remember(menuAccount) {
                        container.messages.observeAll(menuAccount)
                            .map { all -> all.groupBy { it.conversationKey() } }
                            .flowOn(Dispatchers.Default)
                    }.collectAsStateWithLifecycle(emptyMap())
                    var shownConversation by rememberSaveable { mutableStateOf<String?>(null) }
                    val savedMessages = remember(conversations, menuAccount) {
                        SavedMessages(conversations, self = menuAccount) { shownConversation = it }
                    }
                    // Dialogin kenttä ilmoittaa itse, koska dialogi on oma ikkunansa (`LocalReportTyping`).
                    var dialogFieldFocused by remember { mutableStateOf(false) }
                    val reportTyping: (Boolean) -> Unit = remember { { dialogFieldFocused = it } }
                    val imeVisible = WindowInsets.isImeVisible
                    val phone = LocalConfiguration.current.smallestScreenWidthDp < 600
                    var phoneTyping by remember { mutableStateOf(false) }
                    LaunchedEffect(phone, onBoard, fieldFocused, dialogFieldFocused, imeVisible) {
                        // Laudan reitti kuuluu joukkoon 3.10.2026 alkaen: ottelun päättymisruutu
                        // on samalla reitillä, ja sen viestikenttä jäi vaakaan (pelisessio
                        // 3.10.2026, Pixel 8a). Lauta itse kääntyy jo omasta kirjoitustilastaan.
                        val typing = phone && (fieldFocused || dialogFieldFocused)
                        when {
                            typing && imeVisible -> phoneTyping = true
                            !typing -> phoneTyping = false
                            phoneTyping -> {
                                delay(500)
                                phoneTyping = false
                            }
                        }
                    }

                    LaunchedEffect(onBoard, boardRotates) {
                        if (!onBoard || !boardRotates) sensorOrientation = null
                    }
                    LaunchedEffect(onBoard, portraitLock, boardWriting, boardRotates, signingIn, phoneTyping, sensorOrientation) {
                        this@MainActivity.requestedOrientation = orientationFor(
                            freeWindow = freeWindow,
                            largeScreen = largeScreen,
                            onBoard = onBoard,
                            portraitLock = portraitLock,
                            writing = boardWriting || phoneTyping,
                            boardRotates = boardRotates,
                            signingIn = signingIn || phoneTyping,
                            sensorOrientation = sensorOrientation,
                        )
                    }

                    // Välilehtipalkki on NavHostin yläpuolella ja piirtyy kaikilla
                    // välilehdillä muttei laudalla: portti on sama reittipredikaatti kuin
                    // suuntalukolla yllä, joten palkki ja vaakatila eivät voi erota.
                    //
                    // popUpTo(TOP_ROUTE) pitää pinon aina korkeintaan kahtena (top ja
                    // päällä oleva välilehti tai lauta), joten järjestelmä-back miltä
                    // tahansa välilehdeltä palaa otteluluetteloon ja siitä ulos.
                    // saveState/restoreState säilyttää välilehden tilan ja näkymämallit
                    // vaihtojen yli, eli paluu välilehdelle ei hae sivua uudestaan;
                    // Refresh on käyttäjän oma valinta kuten otteluluettelossa.
                    //
                    // `swipeStep` kertoo liukumalle mistä suunnasta uusi välilehti tulee: se
                    // asetetaan vain pyyhkäisyssä ja nollataan napautuksessa, joten napautus
                    // vaihtaa välilehden entiseen tapaan häivyttäen (20.10.2026).
                    fun openTab(tab: DgTab, step: Int = 0) {
                        swipeStep = step
                        navController.navigate(tab.route) {
                            popUpTo(TOP_ROUTE) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }

                    // Porautumisruutu ei ole välilehti, ja ilman tätä palkki väitti
                    // vastakkaista: `tabFor` palauttaa nullin, jolloin `DgTabRow` korosti
                    // varakohdettaan Matchesia. Mitattu laitteella 27.8.2026 avaamalla
                    // profiili, ja korostus oli väärä myös silloin kun profiili avattiin
                    // Loungesta. Palkki on siis pois samoin kuin laudalla.
                    val onPage = entry?.destination?.route == PageRoute.PATTERN

                    // Asetusruutu on 4.9.2026 alkaen samaa lajia kuin lauta ja
                    // porautumisruutu: oma reitti välilehtien ulkopuolella, joten palkkia ei
                    // piirretä ja ruutu kuluttaa tilapalkin insetin itse.
                    val onSettings = entry?.destination?.route == SETTINGS_ROUTE
                    // Merkityt asemat samaa lajia kuin asetukset (15.9.2026). Ensimmäinen
                    // laiteajo näytti palkin ja korosti Matchesia, koska ehto puuttui.
                    // Muutosloki samaa lajia (29.11.2026), joten se luetaan samaan ehtoon.
                    val onMarks = entry?.destination?.route == MARKS_ROUTE ||
                        entry?.destination?.route == CHANGES_ROUTE ||
                        entry?.destination?.route == HELP_ROUTE

                    // Välilehden sävy kattaa palkin ja ruudun, jotta korostettu välilehti
                    // ja sen ruudun aksentit ovat samaa väriä. Lauta ja porautumisruutu
                    // saavat nullin `tabFor`ista, eli ne jäävät perusteemaan.
                    DgTabAccent(tab = tabFor(entry?.destination?.route)) {
                    // Ruudun tausta maalataan tässä yhdessä paikassa, ja ruutujen
                    // `Scaffold`it ovat läpinäkyviä (`DgScreenBackground.kt`).
                    //
                    // Taustakuvat (sisällön alle jäävä tila, `DgFill.kt`) arvotaan joka
                    // ruudun avauksessa (Tommin valinta 6.9.2026 kolmesta: käynnistys,
                    // ruudun avaus, päivä). Siemen sidotaan reittiin, joten välilehden
                    // vaihto arpoo uudet ja saman ruudun uudelleenpiirto pitää entiset.
                    // Tilaa ei tallenneta. Lauta on ulkona. Tila ratkaisee näkyykö kuva,
                    // ei arpa (Tommin päätös 7.9.2026). Kadonnut oikeus unohtaa kansion,
                    // jotta asetusruutu pyytää valitsemaan uudestaan eikä vaikene.
                    val route = entry?.destination?.route
                    val pictureSeed = remember(route) { Random.nextInt() }
                    val wallpaper = rememberDgWallpaper(
                        folder = if (onBoard) null else wallpaperFolder,
                        seed = pictureSeed,
                        onLost = {
                            container.wallpaper.forget()
                            wallpaperFolder = null
                        },
                    )
                    // Uusi olio vain kun arkiston nimet muuttuvat, jottei jokainen lukija
                    // piirry uudelleen joka kierroksella.
                    val playerMenu = remember(archivedNames) {
                        PlayerMenuActions(
                            openPath = { navController.navigate(PageRoute.of(it)) },
                            openConversation = { name ->
                                pendingConversation = name
                                openTab(DgTab.Messages)
                            },
                            archived = archivedNames.toSet(),
                        )
                    }
                    CompositionLocalProvider(
                        LocalDgWallpaper provides wallpaper,
                        LocalReportTyping provides reportTyping,
                        LocalScrollToTop provides scrollToTopTick,
                        LocalPlayerMenu provides playerMenu,
                        LocalSavedMessages provides savedMessages,
                    ) {
                    // Ikkuna on ruutujen yläpuolella eikä lautaruudussa, koska sama kupla on
                    // laudalla ja luettelossa. Keskustelu josta viimeinenkin viesti poistui
                    // sulkee ikkunan.
                    shownConversation?.let { name ->
                        val shown = savedMessages.with(name)
                        if (shown.isNotEmpty()) {
                            SavedMessagesDialog(name, shown, onDismiss = { shownConversation = null })
                        }
                    }
                    Column(
                        modifier = Modifier.fillMaxSize().dgScreenBackground(),
                    ) {
                        if (!onBoard && !onPage && !onSettings && !onMarks) {
                            DgTabRow(
                                selected = tabFor(entry?.destination?.route),
                                // Valitun välilehden uusi napautus vie listan alkuun eikä
                                // navigoi (20.10.2026, `LocalScrollToTop`).
                                onSelect = {
                                    if (it != tabFor(entry?.destination?.route)) openTab(it)
                                    else if (Gesture.TAP_TAB_TOP in activeGestures(gesturesOn, gesturesOff)) scrollToTopTick++
                                },
                            )
                        }
                        // Häivytys ilman välikuvia, ks. `fadingComposable`. Pyyhkäisyn suunta
                        // unohdetaan kun poistutaan välilehdiltä, jotta paluu sieltä häivyy.
                        val fadeGate = remember { ScreenFadeGate() }
                        val slides = { swipeStep != 0 }
                        LaunchedEffect(entry?.id) {
                            if (tabFor(entry?.destination?.route) == null) swipeStep = 0
                        }
                        val swipeFrom = tabFor(entry?.destination?.route)
                            ?.takeIf { !onBoard && !onPage && !onSettings && !onMarks }
                            ?.takeIf { Gesture.SWIPE_TABS in activeGestures(gesturesOn, gesturesOff) }

                    NavHost(
                        navController = navController,
                        startDestination = TOP_ROUTE,
                        // Tilapalkin inset kulutetaan tässä kun palkki on piirretty, ja
                        // syy on mitattu (Pixel 8a 26.8.2026): `DgTabRow` kuluttaa insetin
                        // omassa modifier-ketjussaan, mutta kulutus ei näy sisarelle, joten
                        // jokainen välilehtiruutu varasi saman 32 dp:n toistamiseen ja
                        // palkin alle jäi tyhjä kaistale. Laudalla ja porautumisruudulla
                        // ehto ei päde: niissä palkkia ei piirretä, joten ruutu tarvitsee
                        // insetin itse. Mitattu 27.8.2026: ilman tätä porautumisruudun
                        // otsikkorivi piirtyi kellon ja akun päälle.
                        //
                        // Näppäimistön väistö on tässä yhdessä paikassa kaikille ruuduille
                        // paitsi laudalle, jolla on omansa (Tommin päätös 1.10.2026: jokainen
                        // kirjoituskenttä väistää). Edge-to-edge-sovelluksessa manifestin
                        // `adjustResize` ei siirrä sisältöä yksin. Mitattu 1.10.2026: tabletilla
                        // vaakana foorumin Create New Thread jäi näppäimistön alle.
                        // `imePadding` kuluttaa myös navigointipalkin alareunan, joten ruutujen
                        // oma alareunan inset ei tuplaudu.
                        modifier = when {
                            onBoard -> Modifier.weight(1f)
                            onPage || onSettings || onMarks -> Modifier.weight(1f).imePadding()
                            else -> Modifier.weight(1f).consumeWindowInsets(tabRowInsets()).imePadding()
                        }.onFocusChanged { fieldFocused = it.hasFocus }.then(
                            // Sivuttaispyyhkäisy välilehdeltä toiselle vain kun palkki näkyy
                            // (`TabSwipe.kt`).
                            if (swipeFrom != null) {
                                Modifier.swipeBetweenTabs { step ->
                                    openTab(swipeTarget(swipeFrom, step), step)
                                }
                            } else Modifier
                        ),
                        // Pyyhkäisyn tuoma välilehti liukuu esiin sormen suunnasta. Muut
                        // siirtymät häivyttää `fadingComposable` ilman välikuvia, joten NavHost
                        // itse vaihtaa ruudun heti (30.12.2026).
                        enterTransition = {
                            if (swipeStep != 0 && tabFor(initialState.destination.route) != null &&
                                tabFor(targetState.destination.route) != null
                            ) {
                                slideInHorizontally(tween(DgTabSlideMillis)) { w -> w * swipeStep }
                            } else EnterTransition.None
                        },
                        exitTransition = {
                            if (swipeStep != 0 && tabFor(initialState.destination.route) != null &&
                                tabFor(targetState.destination.route) != null
                            ) {
                                slideOutHorizontally(tween(DgTabSlideMillis)) { w -> -w * swipeStep }
                            } else ExitTransition.None
                        },
                        // Paluu ei koskaan liu'u, vaikka edellinen vaihto olisi ollut pyyhkäisy.
                        popEnterTransition = { EnterTransition.None },
                        popExitTransition = { ExitTransition.None },
                    ) {
                        fadingComposable(TOP_ROUTE, fadeGate, slides) {
                            val state by topModel.state.collectAsStateWithLifecycle()
                            // Auki oleva segmentti on reitin tilaa eikä näkymämallin:
                            // se on valinta ruudulla, ei mitään mitä sivustolta luetaan.
                            var segment by rememberSaveable {
                                mutableStateOf(MatchesSegment.YourTurn)
                            }
                            // Omien turnausten polku Top Pagelta virtana, samasta syystä
                            // kuin loungella: kertakuva olisi väärä null aina kun ruutu
                            // avataan ennen luettelon latautumista.
                            val tournamentsPathUpstream = remember(topModel) {
                                topModel.state.map {
                                    (it as? TopUiState.Loaded)?.page?.activeTournamentsPath
                                }
                            }
                            // Oman profiilin polku samasta sivusta: Refresh hakee sen
                            // `Active games` -listan ottelumuistiin (15.9.2026).
                            val profilePathUpstream = remember(topModel) {
                                topModel.state.map {
                                    (it as? TopUiState.Loaded)?.page?.user?.profilePath
                                }
                            }
                            val tournamentsModel: OwnTournamentsViewModel = viewModel(
                                factory = OwnTournamentsViewModel.Factory(
                                    pages = container.pages,
                                    pathUpstream = tournamentsPathUpstream,
                                    countSink = container.ownTournamentCount,
                                    profilePathUpstream = profilePathUpstream,
                                    matchMemory = container.matchMemory,
                                    ratings = container.playerRatings,
                                    waitStore = container.tournamentWaits,
                                    roundsStore = container.tournamentRounds,
                                    viewStore = container.tournamentListView,
                                    startStore = container.tournamentStarts,
                                )
                            )
                            val tournamentView by tournamentsModel.listView
                                .collectAsStateWithLifecycle()
                            val tournamentWaits by tournamentsModel.waits
                                .collectAsStateWithLifecycle()
                            val ratingsRevision by tournamentsModel.ratingsRevision
                                .collectAsStateWithLifecycle()
                            val tournamentExtrasRunning by tournamentsModel.extrasRunning
                                .collectAsStateWithLifecycle()
                            val tournaments by tournamentsModel.state
                                .collectAsStateWithLifecycle()
                            // Viimeksi luettu turnausmäärä segmentin nimeen (Tommin vastaus
                            // 12.11.2026: "riittää viimeisin tieto"), ja jokainen uusi arvo
                            // laitteelle, jotta se säilyy uudelleenkäynnistyksen yli.
                            val lastTournamentCount by container.ownTournamentCount
                                .collectAsStateWithLifecycle()
                            LaunchedEffect(lastTournamentCount) {
                                lastTournamentCount?.let { withContext(Dispatchers.IO) { container.tournamentCount.save(it) } }
                            }
                            val opponentsRefresh by tournamentsModel.opponents
                                .collectAsStateWithLifecycle()
                            // Turnauslistan katkennut istunto: sama uloskirjaus kuin
                            // `SignOutOnExpiry`ssä mutta ilman ruudun sulkemista, koska lista
                            // asuu juuriruudussa (27.9.2026, ks. `OwnTournamentsUiState`).
                            LaunchedEffect(tournaments) {
                                if (tournaments == OwnTournamentsUiState.SessionExpired) {
                                    container.signOut()
                                    topModel.signOut()
                                }
                            }
                            // Järjestys on oma virtansa samasta syystä kuin näkymämallissa:
                            // se on laitteen valinta eikä sivulta saatua tilaa.
                            val order by topModel.order.collectAsStateWithLifecycle()
                            // Reunapäivä tulee arkistosta suoraan eikä näkymämallin kautta:
                            // se on paikallista tietoa eikä otteluluettelon tilaa, ja
                            // TopViewModel pysyy luokkana joka vain hakee sivun.
                            // Alkuarvo on oma tilansa eikä sama null jolla tyhjä arkisto
                            // kerrotaan. Ennen 5.9.2026 se oli sama, ja rivi väitti arkiston
                            // olevan tyhjä siihen asti että Room vastasi (kaavahaku 5.9.2026).
                            // Kirjautunut tili, luettuna uudestaan aina kun luettelon tila
                            // vaihtuu: kirjautuminen ja Sign out kulkevat molemmat sen kautta,
                            // joten tämä seuraa tiliä ilman omaa virtaa. Arkisto on
                            // tilikohtainen 16.9.2026 alkaen (`MessageArchive`).
                            val account = remember(state) { container.credentials.get()?.login }
                            // Ennen 16.9.2026 tallennetut rivit ovat omistajattomia, ja
                            // ensimmäinen kirjautunut tili ottaa ne. Idempotentti, joten
                            // toistuva ajo on halpa eikä tee mitään toisella kerralla.
                            LaunchedEffect(account) {
                                if (account != null) {
                                    withContext(Dispatchers.IO) { container.messages.claimUnowned(account) }
                                }
                            }
                            val archiveEdge by remember(account) {
                                combine(
                                    container.messages.observeOldestStoredAt(account),
                                    container.messages.observeNewestStoredAt(account),
                                    ArchiveEdgeState::from,
                                )
                            }.collectAsStateWithLifecycle(initialValue = ArchiveEdgeState.Unknown)
                            // Jono luetaan samalla tavalla ja samasta syystä: se on kannassa
                            // eikä verkossa, joten se on luettavissa myös silloin kun
                            // otteluluettelon haku epäonnistui.
                            val pending by remember { container.actions.observeAll() }
                                .collectAsStateWithLifecycle(initialValue = emptyList())
                            // Ottelumuisti samalla tavalla: kannassa eikä verkossa, ja
                            // turnauslista lukee sitä otteluille joita luettelo ei näytä.
                            val remembered by remember { container.matchMemory.observeAll() }
                                .collectAsStateWithLifecycle(initialValue = emptyMap())
                            // Merkittyjen asemien määrä otsakeriville, kannasta eikä
                            // verkosta kuten reunapäivä. Ks. `MarkBook`.
                            val markCount by remember { container.marks.observeAll().map { it.size } }
                                .collectAsStateWithLifecycle(initialValue = 0)
                            WakeOnReconnect(container.network, topModel::onNetworkAvailable)
                            RefreshOnForeground(topModel::onForeground)
                            // Versiorivin päivitysmerkki (10.12.2026), ks. `VersionBadge`.
                            val versionNew by container.versionBadge.unseen.collectAsStateWithLifecycle()
                            TopScreen(
                                state = state,
                                versionNew = versionNew,
                                order = order,
                                onSort = topModel::sortBy,
                                archiveEdge = archiveEdge,
                                onSignIn = topModel::signIn,
                                // Refresh koskee auki olevaa listaa, ei aina Top Pagea.
                                onRefresh = {
                                    when (segment) {
                                        MatchesSegment.YourTurn -> topModel.refresh()
                                        MatchesSegment.Tournaments -> tournamentsModel.refresh()
                                    }
                                },
                                segment = segment,
                                onSelectSegment = { chosen ->
                                    segment = chosen
                                    // Laiska haku: turnaussivu haetaan vasta avattaessa ja
                                    // vain kerran, kuten se haettiin loungessakin.
                                    if (chosen == MatchesSegment.Tournaments) {
                                        tournamentsModel.onOpened()
                                    }
                                },
                                tournaments = tournaments,
                                lastTournamentCount = lastTournamentCount,
                                remembered = remembered,
                                opponentsRefresh = opponentsRefresh,
                                tournamentWaits = tournamentWaits,
                                ratingsRevision = ratingsRevision,
                                tournamentExtrasRunning = tournamentExtrasRunning,
                                tournamentView = tournamentView,
                                onTournamentSort = tournamentsModel::sortBy,
                                onToggleActiveOnly = tournamentsModel::toggleActiveOnly,
                                // Ratas vie asetuksiin omalle reitilleen, ei välilehdelle:
                                // paluu palaa tähän ruutuun eikä Info-listaan (4.9.2026).
                                onOpenSettings = { navController.navigate(SETTINGS_ROUTE) },
                                // Reitti rakennetaan sivun omasta linkistä, ja ilman linkkiä
                                // sitä ei rakenneta lainkaan: rivi ei ole klikattava.
                                onOpenMatch = { match ->
                                    BoardRoute.of(match)?.let(navController::navigate)
                                },
                                pending = pending,
                                // Reitti syntyy tallennetusta polusta sellaisenaan, eli
                                // samasta linkistä jolla ruutu alun perin avattiin. Mitään ei
                                // koota kannasta.
                                onOpenPending = { navController.navigate(BoardRoute.of(it)) },
                                // Ilmoituksen nappi valitsee arkistovälilehden samalla
                                // navigoinnilla kuin palkki, jottei pinoon synny toista
                                // muotoa samasta siirtymästä.
                                onOpenPage = { navController.navigate(PageRoute.of(it)) },
                                onOpenMessages = { openTab(DgTab.Messages) },
                                markCount = markCount,
                                onOpenMarks = { navController.navigate(MARKS_ROUTE) },
                                // Vain versiorivi kuittaa merkin, Infon Changes ei (10.12.2026).
                                onOpenChanges = {
                                    container.versionBadge.acknowledge()
                                    navController.navigate(CHANGES_ROUTE)
                                },
                            )
                        }

                        // Muutosloki versioriviltä (29.11.2026): kiinteä teksti assetsista,
                        // ei verkkoa eikä näkymämallia.
                        fadingComposable(CHANGES_ROUTE, fadeGate, slides) {
                            ChangesScreen(onBack = { navController.popBackStack() })
                        }

                        // App Help laudan päältä (4.12.2026): ahtaan näytön ilmoitus avaa sen
                        // jakson auki, ja paluu vie laudalle. Ruudun nimen linkit vievät
                        // välilehdelle tai asetuksiin kuten Infon App Helpissä.
                        fadingComposable(HELP_ROUTE, fadeGate, slides) {
                            HelpScreen(
                                onBack = { navController.popBackStack() },
                                initialQuestion = R.string.help_q_small_screen,
                                onOpenLink = { link ->
                                    when (link) {
                                        is HelpLink.Tab -> openTab(link.tab)
                                        is HelpLink.Info -> openTab(DgTab.Info)
                                        HelpLink.Settings -> navController.navigate(SETTINGS_ROUTE)
                                        is HelpLink.Section -> Unit
                                    }
                                },
                            )
                        }

                        fadingComposable(MARKS_ROUTE, fadeGate, slides) {
                            // Lista luetaan kannasta suoraan ilman näkymämallia, kuten
                            // jono ja ottelumuisti otteluluettelossa: ruudulla ei ole
                            // tilaa jota pitäisi hakea tai säilyttää, vain kaksi virtaa
                            // ja yksi poisto.
                            val marks by remember { container.marks.observeAll() }
                                .collectAsStateWithLifecycle(initialValue = emptyList())
                            val remembered by remember { container.matchMemory.observeAll() }
                                .collectAsStateWithLifecycle(initialValue = emptyMap())
                            val scope = rememberCoroutineScope()
                            // `Share .sgf` tarvitsee verkkoa ja tilan, joten se on mallissa
                            // (30.12.2026). Lista itse luetaan yhä kannasta suoraan.
                            val marksModel: MarksViewModel = viewModel(
                                factory = MarksViewModel.Factory(
                                    pages = container.pages,
                                    marks = container.marks,
                                    self = { container.credentials.get()?.login },
                                    ownProfilePath = {
                                        (topModel.state.value as? TopUiState.Loaded)?.page?.user?.profilePath
                                    },
                                ),
                            )
                            val share by marksModel.share.collectAsStateWithLifecycle()
                            val context = LocalContext.current
                            val chooserTitle = stringResource(R.string.page_export_chooser)
                            LaunchedEffect(share) {
                                val ready = share?.state as? ExportUiState.Ready ?: return@LaunchedEffect
                                MatchExportShare.share(context, ready.fileName, ready.text, chooserTitle)
                                marksModel.shareConsumed()
                            }
                            MarksScreen(
                                share = share,
                                onShare = marksModel::share,
                                // Sama lauta kuin ottelua pelatessa, myös arvottuna.
                                styleOf = { id ->
                                    if (container.boardShuffle.on()) {
                                        fi.tommi.dg.app.session.boardForMatch(id.value, container.boardShuffle.pool())
                                    } else {
                                        container.boardStyle.get()
                                    }
                                },
                                siteSettings = container.siteSettings.get(),
                                marks = marks,
                                remembered = remembered,
                                onRemove = { id -> scope.launch { container.marks.remove(id) } },
                                onOpenPath = { navController.navigate(PageRoute.of(it)) },
                                onBack = { navController.popBackStack() },
                            )
                        }

                        fadingComposable(MESSAGES_ROUTE, fadeGate, slides) {
                            // Jonon polku luetaan Top Pagen omasta linkistä ja annetaan
                            // suoraan, ei reitin yli. Reitti vaatisi koodauksen ja purun, ja
                            // tämä on kuluttava osoite: väärin purettu polku ei tuottaisi
                            // virhettä vaan peruuttamattoman teon.
                            //
                            // Virtana eikä arvona: kertakuva olisi ollut null aina kun ruutu
                            // avataan ennen kuin luettelo on latautunut, ja ruutu olisi
                            // sanonut ettei mitään odota. Ks. MessagesViewModel.
                            val queuePathUpstream = remember(topModel) {
                                topModel.state.map {
                                    (it as? TopUiState.Loaded)?.page?.messageQueuePath
                                }
                            }

                            val messagesModel: MessagesViewModel = viewModel(
                                factory = MessagesViewModel.Factory(
                                    pages = container.pages,
                                    forms = container.forms,
                                    archive = container.messages,
                                    queuePathUpstream = queuePathUpstream,
                                    // Lauta jonosta pyyhkii luettelon ilmoituksen (18.9.2026).
                                    onMessagesDrained = topModel::clearMessageNotice,
                                    // Oma nimi lähetetyn viestin lähettäjäksi. Luetaan
                                    // kutsuhetkellä eikä oteta talteen, jotta uloskirjautuminen
                                    // näkyy tässäkin.
                                    self = { container.credentials.get()?.login },
                                    filterStore = container.messageFilter,
                                    phraseBook = container.phraseBook,
                                    reminders = container.reminders,
                                    marks = container.marks,
                                    chatStore = container.archivedChats,
                                )
                            )
                            val queue by messagesModel.queue.collectAsStateWithLifecycle()
                            val importState by messagesModel.import.collectAsStateWithLifecycle()
                            val phrases by messagesModel.phrases.collectAsStateWithLifecycle()
                            val messages by messagesModel.messages.collectAsStateWithLifecycle()
                            val deletedMessages by messagesModel.deleted.collectAsStateWithLifecycle()
                            val trash = remember(deletedMessages) { trashGroups(deletedMessages) }
                            val undo by messagesModel.undo.collectAsStateWithLifecycle()
                            val path by messagesModel.queuePath.collectAsStateWithLifecycle()
                            val draft by messagesModel.draft.collectAsStateWithLifecycle()
                            val reply by messagesModel.reply.collectAsStateWithLifecycle()
                            val invitationAction by messagesModel.invitationAction.collectAsStateWithLifecycle()
                            // **Kutsuun vastaaminen on teko sivustolla, joten luettelo haetaan
                            // uudelleen** (Tommin havainto 27.9.2026). Hyväksytty money game
                            // -kutsu jätti Matchesiin *Something is waiting* -ilmoituksen ja
                            // vanhan listan, kunnes Refresh korjasi ne: proxyn lokissa
                            // hyväksynnän (5.19.07) jälkeinen ainoa Top Page oli käsin painettu
                            // Refresh (5.19.21). Sama sääntö kuin laudan paluussa (`leaveBoard`,
                            // 16.9.2026), mutta haku lähtee heti vastauksesta eikä paluusta,
                            // koska viestiruudusta poistutaan välilehdellä eikä yhtä reittiä ole.
                            LaunchedEffect(invitationAction) {
                                if (invitationAction is InvitationActionUiState.Answered) {
                                    topModel.refresh(matchesKnownStale = true)
                                }
                            }
                            val fresh by messagesModel.fresh.collectAsStateWithLifecycle()
                            val filter by messagesModel.filter.collectAsStateWithLifecycle()
                            // Järjestys luetaan säilöstä kerran ja kirjoitetaan jokaisesta
                            // napautuksesta; asetusten tuonti näkyy seuraavalla avauksella.
                            var inboxOrder by remember { mutableStateOf(container.inboxOrder.get()) }
                            LaunchedEffect(pendingConversation) {
                                pendingConversation?.let {
                                    messagesModel.filterChanged(it)
                                    pendingConversation = null
                                }
                            }
                            val replyTarget by messagesModel.replyTarget.collectAsStateWithLifecycle()
                            val quote by messagesModel.quote.collectAsStateWithLifecycle()

                            // Otteluluettelon nykyiset ottelut lajimerkinnän linkkiä varten.
                            // Sama tila jota luettelo itse näyttää, ei erillistä hakua.
                            val topStateForLinks by topModel.state.collectAsStateWithLifecycle()
                            val currentMatches =
                                (topStateForLinks as? TopUiState.Loaded)?.page?.matches
                                    ?: emptyList()

                            // Sama käsittely kuin kahdessa muussa ruudussa ja samasta syystä:
                            // tunnusvaraston omistaa TopViewModel.
                            SignOutOnExpiry(queue, container, topModel, navController)

                            // Kirjoitus on tässä eikä näkymämallissa, koska se vaatii
                            // `ContentResolver`in eikä `MessagesViewModel` tunne Androidia
                            // enempää kuin muutkaan mallit. Malli antaa vain sen mitä
                            // kirjoitetaan (`exportJson`), tämä lohko päättää minne.
                            val exportContext = LocalContext.current
                            val exportScope = rememberCoroutineScope()
                            val exportLauncher = rememberLauncherForActivityResult(
                                ActivityResultContracts.CreateDocument("application/json"),
                            ) { uri ->
                                if (uri != null) {
                                    exportScope.launch {
                                        val json = messagesModel.exportJson()
                                        withContext(Dispatchers.IO) {
                                            exportContext.contentResolver.openOutputStream(uri)
                                                ?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                                        }
                                    }
                                }
                            }

                            // Tuonti (16.9.2026): peilikuva viennistä. Lukeminen on tässä
                            // samasta syystä kuin kirjoitus, ja malli saa vain tekstin
                            // (`importJson`). Tyyppisuodatin on väljä, koska tiedostonhallinta
                            // nimeää `.json`in vaihtelevasti (`application/json`, `text/plain`
                            // tai ei mitään), ja tiukka suodatin piilottaisi oman tiedoston
                            // valitsimesta ilman virhettä. Malli tunnistaa muodon itse.
                            val importLauncher = rememberLauncherForActivityResult(
                                ActivityResultContracts.OpenDocument(),
                            ) { uri ->
                                if (uri != null) {
                                    exportScope.launch {
                                        val text = withContext(Dispatchers.IO) {
                                            runCatching {
                                                exportContext.contentResolver.openInputStream(uri)
                                                    ?.use { it.readBytes().toString(Charsets.UTF_8) }
                                            }.getOrNull()
                                        }
                                        messagesModel.importJson(text ?: "")
                                    }
                                }
                            }

                            // **Näkyvä varmuuskopio** (Tommin valinta 1.9.2026,
                            // `docs/AVOIMET.md`). Sama kirjoitus kuin `Export`illa ja sama
                            // syy sille että se on täällä eikä näkymämallissa: tarvitaan
                            // `ContentResolver`, jota mikään malli ei tunne.
                            //
                            // Ero `Export`iin on kohde ja toisto: vienti kysyy paikan joka
                            // kerta, tämä kysyy sen kerran ja kirjoittaa samaan tiedostoon
                            // uudestaan. Siksi osoite otetaan pysyväksi
                            // (`takePersistableUriPermission`), ja siksi kirjoitus on `wt`
                            // eikä `w`: ilman katkaisua lyhyempi arkisto jättäisi edellisen
                            // kopion hännän tiedoston loppuun, eli rikkinäisen JSONin joka
                            // näyttää onnistuneelta.
                            var backupTarget by remember { mutableStateOf(container.backup.target()) }
                            var backupSaved by remember { mutableStateOf(container.backup.lastSaved()) }
                            var backupFailed by remember { mutableStateOf(false) }

                            val writeBackup: (String) -> Unit = { uri ->
                                exportScope.launch {
                                    val json = messagesModel.exportJson()
                                    val ok = withContext(Dispatchers.IO) {
                                        runCatching {
                                            exportContext.contentResolver
                                                .openOutputStream(Uri.parse(uri), "wt")
                                                ?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                                                ?: error("no stream")
                                        }.isSuccess
                                    }
                                    if (ok) {
                                        val now = System.currentTimeMillis()
                                        container.backup.saveTime(now)
                                        backupSaved = now
                                        backupFailed = false
                                    } else {
                                        // Osoite unohdetaan, koska sama epäonnistuminen
                                        // toistuisi joka avauksella eikä ruutu voi korjata
                                        // sitä itse. Aika jää näkyviin: se kertoo mistä
                                        // hetkestä kopio on, ja se on nyt tärkeämpi tieto
                                        // kuin ennen vikaa. Rivin teksti on
                                        // `backup_failed_saved`, ja `BackupStore.forget`
                                        // säilyttää ajan myös käynnistyksen yli.
                                        container.backup.forget()
                                        backupTarget = null
                                        backupFailed = true
                                    }
                                }
                            }

                            val backupLauncher = rememberLauncherForActivityResult(
                                ActivityResultContracts.CreateDocument("application/json"),
                            ) { uri ->
                                if (uri != null) {
                                    // Pysyvä oikeus on koko toiston ehto. Ilman tätä osoite
                                    // toimisi tämän kerran ja epäonnistuisi seuraavalla
                                    // käynnistyksellä — hiljainen vika juuri siinä
                                    // ominaisuudessa joka on olemassa hiljaisuutta vastaan.
                                    runCatching {
                                        contentResolver.takePersistableUriPermission(
                                            uri,
                                            Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                                        )
                                    }
                                    container.backup.saveTarget(uri.toString())
                                    backupTarget = uri.toString()
                                    backupSaved = null
                                    backupFailed = false
                                    writeBackup(uri.toString())
                                }
                            }

                            // Automaattinen kopio kerran vuorokaudessa, ruudun avautuessa.
                            // Sovellus ei aja mitään taustalla eikä tämä muuta sitä: ehto on
                            // `BackupStatus.isDue`, ja se laukeaa vain kun viestiruutu on
                            // auki. Rajaus on kirjattu sinne, ei tähän.
                            //
                            // Avain on `messages`, joten kopio syntyy myös silloin kun
                            // arkisto kasvaa ruudun ollessa auki — mutta vain jos vuorokausi
                            // on täynnä, joten jokainen uusi viesti ei kirjoita tiedostoa.
                            LaunchedEffect(backupTarget, messages) {
                                val target = backupTarget ?: return@LaunchedEffect
                                if (BackupStatus.isDue(backupSaved, System.currentTimeMillis())) {
                                    writeBackup(target)
                                }
                            }

                            // Selityskappale auki vain ensimmäisellä kerralla (Tommi
                            // 21.9.2026). Luetaan kerran ruudun avauksessa, jotta
                            // merkintä ei sulje kappaletta kesken saman katselun.
                            val explainSeen = remember { container.queueExplain.seen() }
                            LaunchedEffect(Unit) { container.queueExplain.markSeen() }

                            MessagesScreen(
                                messages = messages,
                                queue = queue,
                                queuePath = path,
                                onFetchNext = messagesModel::fetchNext,
                                explainSeen = explainSeen,
                                invitationAction = invitationAction,
                                onAcceptInvitation = messagesModel::acceptInvitation,
                                onDeclineInvitation = messagesModel::declineInvitation,
                                onCounterOffer = messagesModel::counterOffer,
                                onDismissInvitationAction = messagesModel::dismissInvitationAction,
                                draft = draft,
                                reply = reply,
                                onDraftChange = messagesModel::draftChanged,
                                onSendReply = messagesModel::sendReply,
                                phrases = phrases,
                                onAddPhrase = messagesModel::addPhrase,
                                onRemovePhrase = messagesModel::removePhrase,
                                quote = quote,
                                onQuoteChange = messagesModel::quoteChanged,
                                filter = filter,
                                onFilterChange = messagesModel::filterChanged,
                                order = inboxOrder,
                                onOrderChange = { order ->
                                    container.inboxOrder.save(order)
                                    inboxOrder = order
                                },
                                fresh = fresh,
                                replyTargetId = replyTarget?.id,
                                onMessageClick = messagesModel::openReply,
                                // Lajimerkinnän ottelulinkki: aktiivinen ottelu avautuu
                                // lautana otteluluettelon omasta linkistä (sama
                                // `BoardRoute.of(match)` kuin luettelon rivillä), muu
                                // ottelu siirtohistoriana. Review-polku luetaan luettelosta
                                // kun ottelu on siellä; **listalta pudonneelle ottelulle
                                // polku kootaan tunnisteesta**, ja se on nimetty poikkeus
                                // sääntöön "osoite luetaan": muoto `/bg/game/<id>/0/list`
                                // on mitattu neljästä eri lähteestä (Top Page, profiili,
                                // turnaus, pelaajan turnauslista), haku on kuluttamaton
                                // GET, ja väärä osoite tuottaa porautumisruudun
                                // "ei tunnettu sivu" -tilan eikä tekoa. Ilman kokoamista
                                // päättyneellä ottelulla ei olisi linkkiä lainkaan, ja juuri
                                // sen Tommi pyysi 30.8.2026.
                                onOpenMatch = { id ->
                                    val match = currentMatches.firstOrNull { it.id.value == id }
                                    val route = match?.let { BoardRoute.of(it) }
                                        ?: PageRoute.of(
                                            match?.reviewPath ?: "/bg/game/$id/0/list"
                                        )
                                    navController.navigate(route)
                                },
                                onExport = if (messages.isEmpty()) {
                                    null
                                } else {
                                    {
                                        exportLauncher.launch(
                                            ArchiveExportFilename.of(System.currentTimeMillis()),
                                        )
                                    }
                                },
                                onImport = { importLauncher.launch(arrayOf("*/*")) },
                                importState = importState,
                                onDismissImport = messagesModel::importDismissed,
                                backup = BackupUiState.of(
                                    target = backupTarget,
                                    lastSaved = backupSaved,
                                    failedNow = backupFailed,
                                ),
                                // Nimi on päivätön, toisin kuin viennissä: tämä on **se**
                                // ajantasainen kopio eikä yksi monista, ja päivätty nimi
                                // vanhenisi heti ensimmäisessä ylikirjoituksessa.
                                onSetUpBackup = { backupLauncher.launch("dg-archive.json") },
                                onBackupNow = { backupTarget?.let(writeBackup) },
                                onDeleteConversation = { key ->
                                    exportScope.launch { messagesModel.deleteConversation(key) }
                                },
                                onDeleteMessage = { message ->
                                    exportScope.launch { messagesModel.deleteMessage(message) }
                                },
                                trash = trash,
                                onRestore = { ids -> exportScope.launch { messagesModel.restore(ids) } },
                                undo = undo,
                                onUndo = { exportScope.launch { messagesModel.undoDeletion() } },
                                onUndoDismissed = messagesModel::undoDismissed,
                            )
                        }

                        fadingComposable(LOUNGE_ROUTE, fadeGate, slides) {
                            // Loungen polku Top Pagen navigointipalkista, virtana samasta
                            // syystä kuin jonon polku yllä: kertakuva olisi väärä nolla
                            // ennen luettelon latautumista.
                            val loungePathUpstream = remember(topModel) {
                                topModel.state.map {
                                    (it as? TopUiState.Loaded)?.page?.loungePath
                                }
                            }
                            val loungeModel: LoungeViewModel = viewModel(
                                factory = LoungeViewModel.Factory(
                                    pages = container.pages,
                                    // Kolmas ruutu joka saa tämän: kutsun hyväksyminen on
                                    // teko sivustolla. Ks. FormSender ja docs/UI.md.
                                    forms = container.forms,
                                    loungePathUpstream = loungePathUpstream,
                                    // Listojen taitto muistetaan laitteella (21.9.2026).
                                    foldStore = container.loungeFold,
                                    ratings = container.playerRatings,
                                    starts = container.tournamentStarts,
                                )
                            )
                            val state by loungeModel.state.collectAsStateWithLifecycle()
                            val folds by loungeModel.folds.collectAsStateWithLifecycle()
                            val hall by loungeModel.hall.collectAsStateWithLifecycle()
                            val hallCount by loungeModel.hallCount.collectAsStateWithLifecycle()
                            val join by loungeModel.join.collectAsStateWithLifecycle()
                            val signup by loungeModel.signup.collectAsStateWithLifecycle()
                            val players by loungeModel.players.collectAsStateWithLifecycle()
                            val search by loungeModel.search.collectAsStateWithLifecycle()

                            // Sama käsittely kuin muissa ruuduissa ja samasta syystä:
                            // tunnusvaraston omistaa TopViewModel.
                            SignOutOnExpiry(state, container, topModel, navController)

                            // Tournament Hall on loungen oma jakso 21.9.2026 illasta (Tommin
                            // tarkennus), ei enää `PageScreen` tässä reitissä: sisältö
                            // avautuu otsikon alle kuten pelaajalista. Hallin rivit
                            // (turnaussivut) menevät yhä porautumisreitille.
                            // Oma profiili kolmikon ensimmäisenä (27.9.2026), polku Top Pagelta.
                            val topState by topModel.state.collectAsStateWithLifecycle()
                            val self = (topState as? TopUiState.Loaded)?.page?.user
                            LoungeScreen(
                                state = state,
                                self = self,
                                join = join,
                                signup = signup,
                                players = players,
                                hall = hall,
                                hallCount = hallCount,
                                // Refresh koskee loungea ja auki olevia haettuja jaksoja.
                                onRefresh = loungeModel::refresh,
                                onOpenSettings = { navController.navigate(SETTINGS_ROUTE) },
                                onRefreshPlayers = loungeModel::refreshPlayers,
                                onRefreshHall = loungeModel::refreshHall,
                                onOpenPlayerListLink = loungeModel::openPlayerListLink,
                                // Porautuminen sivun omalla polulla: tarjoajan profiili,
                                // pelaajalistan rivi tai turnaussivu.
                                onOpenPage = { navController.navigate(PageRoute.of(it)) },
                                onJoin = loungeModel::join,
                                onDismissJoinResult = loungeModel::clearJoinResult,
                                // Otsikot kytkevät listat kiinni ja auki (21.9.2026).
                                folds = folds,
                                onTogglePlayers = loungeModel::togglePlayers,
                                onToggleHall = loungeModel::toggleHall,
                                onToggleInvitations = loungeModel::toggleInvitations,
                                onToggleTournaments = loungeModel::toggleTournaments,
                                // Ilmoittautuminen ja sen peruutus rivin omilla linkeillä
                                // (3.9.2026, kaanonimuutos SUBSTANSSI kohtaan 52).
                                onSignUp = loungeModel::signUp,
                                onCancelSignup = loungeModel::cancelSignup,
                                onDismissSignupResult = loungeModel::clearSignupResult,
                                // Pelaajahaku loungen omalla lomakkeella (3.9.2026). Lomake
                                // luetaan tilasta, joten kenttä on ruudulla vain kun sivu antoi sen.
                                searchAvailable = (state as? LoungeUiState.Loaded)?.page?.searchForm != null,
                                search = search,
                                onSearch = loungeModel::searchPlayers,
                                onClearSearch = loungeModel::clearSearch,
                            )
                        }

                        fadingComposable(DISCUSSION_ROUTE, fadeGate, slides) {
                            val forumPathUpstream = remember(topModel) {
                                topModel.state.map {
                                    (it as? TopUiState.Loaded)?.page?.forumPath
                                }
                            }

                            val discussionModel: DiscussionViewModel = viewModel(
                                factory = DiscussionViewModel.Factory(
                                    pages = container.pages,
                                    // Palstan kirjoituslomakkeet, Tommin päätös 3.9.2026.
                                    // Ks. FormSender ja docs/UI.md.
                                    forms = container.forms,
                                    forumPathUpstream = forumPathUpstream,
                                )
                            )
                            val state by discussionModel.state.collectAsStateWithLifecycle()
                            val thread by discussionModel.thread.collectAsStateWithLifecycle()
                            val archive by discussionModel.archive.collectAsStateWithLifecycle()
                            val compose by discussionModel.compose.collectAsStateWithLifecycle()
                            val post by discussionModel.post.collectAsStateWithLifecycle()
                            val preview by discussionModel.preview.collectAsStateWithLifecycle()
                            val hide by discussionModel.hide.collectAsStateWithLifecycle()
                            val draftTitle by discussionModel.draftTitle.collectAsStateWithLifecycle()
                            val draftComment by discussionModel.draftComment.collectAsStateWithLifecycle()
                            val boards by discussionModel.boards.collectAsStateWithLifecycle()
                            val selectedBoard by discussionModel.selectedBoard
                                .collectAsStateWithLifecycle()

                            SignOutOnExpiry(state, container, topModel, navController)

                            val topState by topModel.state.collectAsStateWithLifecycle()
                            val self = (topState as? TopUiState.Loaded)?.page?.user
                            DiscussionScreen(
                                state = state,
                                self = self,
                                thread = thread,
                                archive = archive,
                                boards = boards,
                                selectedBoard = selectedBoard,
                                onRefresh = discussionModel::refresh,
                                onOpenSettings = { navController.navigate(SETTINGS_ROUTE) },
                                onSelectBoard = discussionModel::selectBoard,
                                onOpenThread = discussionModel::openThread,
                                onCloseThread = discussionModel::closeThread,
                                onOpenArchive = discussionModel::openArchive,
                                onOpenMonth = discussionModel::openMonth,
                                onCloseArchive = discussionModel::closeArchive,
                                compose = compose,
                                post = post,
                                draftTitle = draftTitle,
                                draftComment = draftComment,
                                onDraftTitleChange = discussionModel::setDraftTitle,
                                onDraftCommentChange = discussionModel::setDraftComment,
                                onOpenNewThread = discussionModel::openNewThread,
                                onOpenComment = discussionModel::openComment,
                                // Rungon sivustonsisäinen linkki samalle porautumisreitille
                                // kuin muutkin sivun linkit (21.9.2026).
                                onOpenPage = { navController.navigate(PageRoute.of(it)) },
                                onCloseCompose = discussionModel::closeCompose,
                                onPost = discussionModel::post,
                                onDismissPost = discussionModel::dismissPost,
                                // Sivuston oma esikatselu, Tommin tilaus 14.10.2026.
                                preview = preview,
                                onPreview = discussionModel::preview,
                                onClosePreview = discussionModel::closePreview,
                                hide = hide,
                                onHide = discussionModel::hide,
                                onDismissHide = discussionModel::dismissHide,
                                onToggleHidden = discussionModel::toggleHidden,
                            )
                        }

                        /*
                         * Info-välilehti: listarivit ja niiden takana olevat ruudut samassa
                         * reitissä.
                         *
                         * **Porautuminen tapahtuu paikallaan eikä omalle reitilleen**
                         * (`docs/UI.md` 26.8.2026). Syy on välilehtipalkki: omalla
                         * reitillään `tabFor` palauttaisi nullin, palkki katoaisi ja
                         * asetusruutu näyttäisi laudalta. Sama ratkaisu kuin Discussionin
                         * ketjulla, ja `BackHandler` on siellä samasta syystä: se sulkee
                         * ensin sub-ruudun ja vasta sen jälkeen poistutaan välilehdeltä.
                         *
                         * Valinta on `rememberSaveable`issa, jotta se säilyy sekä
                         * välilehtien vaihdon (`restoreState`) että prosessin tapon yli.
                         */
                        fadingComposable(INFO_ROUTE, fadeGate, slides) {
                            var openSection by rememberSaveable {
                                mutableStateOf<InfoSection?>(null)
                            }
                            // App Helpin linkistä avattu Infon rivi palaa App Helpiin eikä
                            // Infon listaan (8.11.2026), sekä Back-napista että järjestelmältä.
                            var fromHelp by rememberSaveable { mutableStateOf(false) }
                            fun closeSection() {
                                openSection = if (fromHelp && openSection != InfoSection.Help) InfoSection.Help else null
                                fromHelp = false
                            }
                            BackHandler(enabled = openSection != null) { closeSection() }

                            when (openSection) {
                                null -> {
                                    // Haun näkymämalli elää välilehden reitillä, joten
                                    // kerran noudettu DG Help säilyy porautumisen yli.
                                    val searchModel: InfoSearchViewModel = viewModel(
                                        factory = InfoSearchViewModel.Factory(container.pages),
                                    )
                                    val siteHelp by searchModel.site.collectAsStateWithLifecycle()
                                    // Connection drops näkyy vain kun viimeisen 30 päivän aikana on
                                    // kirjattu katko (Tommin valinta 8.11.2026: viimeisin oli 30.9.).
                                    // Kirjaus jatkuu joka tapauksessa.
                                    val latestDrops by remember { container.drops.observeNewestFirst() }
                                        .collectAsStateWithLifecycle(initialValue = emptyList())
                                    val showDrops = latestDrops.firstOrNull()?.let {
                                        System.currentTimeMillis() - it.atEpochMillis <= DROPS_VISIBLE_MILLIS
                                    } ?: false
                                    InfoScreen(
                                        showDrops = showDrops,
                                        ownName = container.credentials.get()?.login,
                                        siteHelp = siteHelp,
                                        onLoadSiteHelp = searchModel::load,
                                        onOpen = { openSection = it },
                                        // Sama kolmen rivin käsittely kuin katkenneella
                                        // istunnolla (`SignOutOnExpiry`): tunnukset pois, keksi
                                        // pois ja takaisin edelliseen ruutuun. Pelkkä tunnusten
                                        // poisto jättäisi istunnon voimaan, jolloin sovellus
                                        // näyttäisi yhä dataa uloskirjautuneelle käyttäjälle.
                                        onSignOut = {
                                            container.signOut()
                                            topModel.signOut()
                                            navController.popBackStack()
                                        },
                                    )
                                }

                                // Manuaali ensin, koska se ei tarvitse mitään: ei
                                // näkymämallia, ei verkkoa eikä istuntoa. Sisältö on
                                // sovelluksen omaa tekstiä.
                                InfoSection.Help -> HelpScreen(
                                    onBack = { openSection = null },
                                    // Korostus linkkinä (8.11.2026). Info-välilehti on jo auki,
                                    // joten sen linkki palaa Infon listaan.
                                    onOpenLink = { link ->
                                        when (link) {
                                            is HelpLink.Tab ->
                                                if (link.tab == DgTab.Info) openSection = null else openTab(link.tab)
                                            is HelpLink.Info -> {
                                                fromHelp = true
                                                openSection = link.section
                                            }
                                            HelpLink.Settings -> navController.navigate(SETTINGS_ROUTE)
                                            is HelpLink.Section -> Unit
                                        }
                                    },
                                )

                                // Katkohistoria: kaksi virtaa kannasta, ei näkymämallia
                                // eikä verkkoa. Ottelumuisti nimeää ottelun kuten
                                // merkityillä asemilla.
                                InfoSection.Changes -> ChangesScreen(onBack = { closeSection() })

                                InfoSection.Drops -> {
                                    val drops by remember { container.drops.observeNewestFirst() }
                                        .collectAsStateWithLifecycle(initialValue = emptyList())
                                    val remembered by remember { container.matchMemory.observeAll() }
                                        .collectAsStateWithLifecycle(initialValue = emptyMap())
                                    DropsScreen(
                                        drops = drops,
                                        remembered = remembered,
                                        onBack = { closeSection() },
                                    )
                                }

                                // Pelaajien linkit: kiinteä lista, ei verkkoa eikä
                                // näkymämallia; rivi avaa selaimen.
                                InfoSection.PlayersLinks -> PlayersLinksScreen(
                                    onBack = { closeSection() },
                                )

                                /*
                                 * Sivuston omat sivut samalla porautumisruudulla kuin
                                 * profiilit ja turnaukset: laji luetaan vastauksesta
                                 * (`PageViewModel`), ja polku on vakio koska nämä ovat
                                 * sivuston juuren staattisia sivuja eikä sivulta
                                 * luettuja linkkejä. Ruutu pysyy välilehden sisällä;
                                 * vastauksen omat linkit (joita näillä sivuilla ei
                                 * porautumismielessä ole) menisivät porautumisreitille.
                                 */
                                InfoSection.SiteHelp, InfoSection.SiteLinks, InfoSection.Resign -> {
                                    val path = when (openSection) {
                                        InfoSection.SiteHelp -> "/help"
                                        // Top Pagen navigointipalkin oma linkki, vakiopolku.
                                        InfoSection.Resign -> "/bg/resign"
                                        else -> "/links.html"
                                    }
                                    val pageModel: PageViewModel = viewModel(
                                        // Avain on polku samasta syystä kuin
                                        // porautumisreitillä: rivin vaihto on eri malli.
                                        key = path,
                                        factory = PageViewModel.Factory(
                                            pages = container.pages,
                                            forms = container.forms,
                                            archive = container.messages,
                                            path = path,
                                            self = { container.credentials.get()?.login },
                                            marks = container.marks,
                                            ratings = container.playerRatings,
                                        ),
                                    )
                                    val state by pageModel.state.collectAsStateWithLifecycle()
                                    val resignState by pageModel.resign.collectAsStateWithLifecycle()

                                    SignOutOnExpiry(state, container, topModel, navController)

                                    PageScreen(
                                        state = state,
                                        onBack = { openSection = null },
                                        onRefresh = pageModel::refresh,
                                        selfName = pageModel.selfName,
                                        eventId = pageModel.eventId,
                                        onOpenPath = {
                                            navController.navigate(PageRoute.of(it))
                                        },
                                        resign = resignState,
                                        onResign = pageModel::resign,
                                        onDismissResign = pageModel::dismissResign,
                                    )
                                }

                            }
                        }

                        /*
                         * Asetuslomake omana reittinään (Tommin päätös 4.9.2026, `docs/UI.md`).
                         *
                         * Sisäänkäyntejä on kaksi, otteluluettelon ratas ja Infon
                         * `Settings`-rivi, ja se pakotti reitin: paikallaan porautuva ruutu
                         * olisi vienyt paluun Info-listaan myös silloin kun lähdettiin
                         * otteluluettelosta. Palkkia ei piirretä samoin kuin laudalla, ja
                         * `onBack` on siksi `popBackStack` eikä valinnan nollaus.
                         */
                        fadingComposable(SETTINGS_ROUTE, fadeGate, slides) {
                            // Näkymämalli on reitin tasolla eikä activityn: asetusruutu
                            // haetaan silloin kun se avataan, eikä se ole tilaa jota
                            // otteluluettelo tarvitsisi. Poistuminen vapauttaa sen.
                            val settingsModel: SettingsViewModel = viewModel(
                                factory = SettingsViewModel.Factory(
                                    pages = container.pages,
                                    forms = container.forms,
                                    baseline = container.settingsBaseline,
                                    siteSettings = container.siteSettings,
                                )
                            )
                            val state by settingsModel.state.collectAsStateWithLifecycle()
                            val saveResult by settingsModel.saveResult
                                .collectAsStateWithLifecycle()

                            // Sama käsittely kuin lautanäkymässä ja samasta syystä:
                            // tunnusvaraston omistaa TopViewModel, joten katkennut istunto
                            // hoidetaan yhdessä paikassa eikä kahdessa.
                            SignOutOnExpiry(state, container, topModel, navController)

                            // Tyylivalinta luetaan ja kirjoitetaan tässä eikä näkymämallissa:
                            // se on laitteen oma asetus eikä sivuston tilaa, joten se ei
                            // kuulu malliin joka kuvaa mitä sivustolla lukee.
                            var boardStyle by remember { mutableStateOf(container.boardStyle.get()) }
                            var boardShuffle by remember { mutableStateOf(container.boardShuffle.on()) }
                            var checkersBySite by remember { mutableStateOf(container.boardStyle.checkersBySite()) }
                            var shufflePool by remember { mutableStateOf(container.boardShuffle.pool()) }
                            var diceStyle by remember { mutableStateOf(container.diceStyle.get()) }
                            var scoreStyle by remember { mutableStateOf(container.scoreStyle.get()) }
                            var playForcedSteps by remember { mutableStateOf(container.forcedSteps.get()) }
                            var playGreedyBearoff by remember { mutableStateOf(container.greedyBearoff.get()) }
                            var confirmBeaver by remember {
                                mutableStateOf(container.beaverConfirm.effective(container.siteSettings.get()))
                            }
                            var diceSubmitTap by remember { mutableStateOf(container.diceSubmit.get()) }
                            var diceSwapTap by remember { mutableStateOf(container.diceSwap.get()) }
                            var higherDieFirst by remember { mutableStateOf(container.higherDieFirst.get()) }
                            var diceRollTap by remember { mutableStateOf(container.diceRoll.get()) }
                            var nextOnDice by remember { mutableStateOf(container.nextOnDice.get()) }
                            var boardExtras by remember { mutableStateOf(container.boardExtras.get()) }
                            var swapDiceShown by remember { mutableStateOf(container.boardExtras.swapDice()) }
                            var skipGameShown by remember { mutableStateOf(container.boardExtras.skipGame()) }
                            var rollDiceShown by remember { mutableStateOf(container.boardExtras.rollDice()) }
                            var doubleShown by remember { mutableStateOf(container.boardExtras.double()) }
                            var submitMoveShown by remember { mutableStateOf(container.boardExtras.submitMove()) }
                            var fewestButtons by remember { mutableStateOf(container.boardExtras.fewest()) }
                            var moveArrows by remember { mutableStateOf(container.moveArrows.get()) }
                            var opponentArrows by remember { mutableStateOf(container.moveArrows.opponent()) }
                            var pointPress by remember { mutableStateOf(container.pointPress.get()) }
                            var woodSound by remember { mutableStateOf(container.appTheme.woodSound()) }
                            var mutedSounds by remember { mutableStateOf(woodSoundsNamed(container.appTheme.mutedSounds())) }

                            // Kansiovalitsin taustakuville: sama mekanismi kuin varmuuskopion
                            // tiedostolla (pysyvä uri-oikeus), mutta kansio ja lukuoikeus.
                            // Valitsin näyttää kaikki kansion antavat tarjoajat, myös pilven
                            // jos sellainen on; suositus on laitteen oma kansio, koska pilvi
                            // hakisi kuvat verkosta joka avauksella (Tommin huoli 15.9.2026).
                            val wallpaperLauncher = rememberLauncherForActivityResult(
                                ActivityResultContracts.OpenDocumentTree(),
                            ) { uri ->
                                if (uri != null) {
                                    runCatching {
                                        contentResolver.takePersistableUriPermission(
                                            uri,
                                            Intent.FLAG_GRANT_READ_URI_PERMISSION,
                                        )
                                    }
                                    container.wallpaper.saveFolder(uri.toString())
                                    wallpaperFolder = uri.toString()
                                }
                            }

                            val versionNew by container.versionBadge.unseen.collectAsStateWithLifecycle()
                            SettingsScreen(
                                versionNew = versionNew,
                                siteBoard = container.siteSettings.get(),
                                // Tuonti kirjoittaa säilöt, ja uudelleenluonti lukee ne kaikkiin
                                // tiloihin kerralla (28.9.2026), koska tilat ovat `remember`eitä.
                                settingsTransfer = remember {
                                    SettingsTransfer { name -> applicationContext.getSharedPreferences(name, MODE_PRIVATE) }
                                },
                                onSettingsImported = { recreate() },
                                state = state,
                                saveResult = saveResult,
                                boardStyle = boardStyle,
                                onBoardStyleChange = { style ->
                                    container.boardStyle.save(style)
                                    boardStyle = style
                                },
                                checkersBySite = checkersBySite,
                                onCheckersBySiteChange = { on ->
                                    container.boardStyle.saveCheckersBySite(on)
                                    checkersBySite = on
                                },
                                boardShuffle = boardShuffle,
                                onBoardShuffleChange = { on ->
                                    container.boardShuffle.saveOn(on)
                                    boardShuffle = on
                                },
                                shufflePool = shufflePool,
                                onShufflePoolChange = { pool ->
                                    container.boardShuffle.savePool(pool)
                                    shufflePool = pool
                                },
                                diceStyle = diceStyle,
                                onDiceStyleChange = { style ->
                                    container.diceStyle.save(style)
                                    diceStyle = style
                                },
                                scoreStyle = scoreStyle,
                                onScoreStyleChange = { style ->
                                    container.scoreStyle.save(style)
                                    scoreStyle = style
                                },
                                busyStyle = busyStyle,
                                onBusyStyleChange = { style ->
                                    container.busyStyle.save(style)
                                    busyStyle = style
                                },
                                appTheme = appTheme,
                                onAppThemeChange = { theme ->
                                    // Teema kirjoittaa laudan ja ilmaisimen viimeistelyn. Ensin
                                    // poistutaan vanhasta teemasta, jolloin palaa se mitä oli
                                    // ennen sitä, ja vasta sitten tullaan uuteen. Deco ja Wood
                                    // kulkevat siis aina Plainin kautta, eikä teemasta toiseen
                                    // siirtyminen jätä edellisen teeman lautaa voimaan.
                                    if (theme != appTheme) {
                                        val (leftBoard, leftDeco) = leave(appTheme, boardStyle, busyDeco, container.appTheme.before())
                                        if (theme != AppTheme.PLAIN) container.appTheme.saveBefore(leftBoard, leftDeco)
                                        val (board, deco) = enter(theme, leftBoard, leftDeco)
                                        container.boardStyle.save(board)
                                        boardStyle = board
                                        container.busyStyle.saveDeco(deco)
                                        busyDeco = deco
                                        container.appTheme.save(theme)
                                        appTheme = theme
                                    }
                                },
                                woodSound = woodSound,
                                onWoodSoundChange = { on ->
                                    container.appTheme.saveWoodSound(on)
                                    woodSound = on
                                },
                                mutedSounds = mutedSounds,
                                onMutedSoundsChange = { muted ->
                                    container.appTheme.saveMutedSounds(muted.map { it.name }.toSet())
                                    mutedSounds = muted
                                },
                                busyDeco = busyDeco,
                                onBusyDecoChange = { on ->
                                    container.busyStyle.saveDeco(on)
                                    busyDeco = on
                                },
                                playForcedSteps = playForcedSteps,
                                onPlayForcedStepsChange = { enabled ->
                                    container.forcedSteps.save(enabled)
                                    playForcedSteps = enabled
                                },
                                playGreedyBearoff = playGreedyBearoff,
                                onPlayGreedyBearoffChange = { enabled ->
                                    container.greedyBearoff.save(enabled)
                                    playGreedyBearoff = enabled
                                },
                                moveArrows = moveArrows,
                                onMoveArrowsChange = { enabled ->
                                    container.moveArrows.save(enabled)
                                    moveArrows = enabled
                                },
                                opponentArrows = opponentArrows,
                                onOpponentArrowsChange = { enabled ->
                                    container.moveArrows.saveOpponent(enabled)
                                    opponentArrows = enabled
                                },
                                pointPress = pointPress,
                                onPointPressChange = { enabled ->
                                    container.pointPress.save(enabled)
                                    pointPress = enabled
                                },
                                confirmBeaver = confirmBeaver,
                                onConfirmBeaverChange = { enabled ->
                                    container.beaverConfirm.save(enabled)
                                    confirmBeaver = enabled
                                },
                                diceSubmitTap = diceSubmitTap,
                                onDiceSubmitTapChange = { enabled ->
                                    container.diceSubmit.save(enabled)
                                    diceSubmitTap = enabled
                                },
                                diceSwapTap = diceSwapTap,
                                onDiceSwapTapChange = { enabled ->
                                    container.diceSwap.save(enabled)
                                    diceSwapTap = enabled
                                },
                                higherDieFirst = higherDieFirst,
                                // Vain versiorivi kuittaa merkin, Infon Changes ei (10.12.2026).
                                onOpenChanges = {
                                    container.versionBadge.acknowledge()
                                    navController.navigate(CHANGES_ROUTE)
                                },
                                onHigherDieFirstChange = { enabled ->
                                    container.higherDieFirst.save(enabled)
                                    higherDieFirst = enabled
                                },
                                diceRollTap = diceRollTap,
                                onDiceRollTapChange = { enabled ->
                                    container.diceRoll.save(enabled)
                                    diceRollTap = enabled
                                },
                                nextOnDice = nextOnDice,
                                onNextOnDiceChange = { enabled ->
                                    container.nextOnDice.save(enabled)
                                    nextOnDice = enabled
                                },
                                boardExtras = boardExtras,
                                onBoardExtrasChange = { shown ->
                                    container.boardExtras.save(shown)
                                    boardExtras = shown
                                },
                                swapDiceShown = swapDiceShown,
                                onSwapDiceShownChange = { shown ->
                                    container.boardExtras.saveSwapDice(shown)
                                    swapDiceShown = shown
                                },
                                skipGameShown = skipGameShown,
                                onSkipGameShownChange = { shown ->
                                    container.boardExtras.saveSkipGame(shown)
                                    skipGameShown = shown
                                },
                                rollDiceShown = rollDiceShown,
                                onRollDiceShownChange = { shown ->
                                    container.boardExtras.saveRollDice(shown)
                                    rollDiceShown = shown
                                },
                                doubleShown = doubleShown,
                                onDoubleShownChange = { shown ->
                                    container.boardExtras.saveDouble(shown)
                                    doubleShown = shown
                                },
                                submitMoveShown = submitMoveShown,
                                onSubmitMoveShownChange = { shown ->
                                    container.boardExtras.saveSubmitMove(shown)
                                    submitMoveShown = shown
                                },
                                fewestButtons = fewestButtons,
                                onFewestButtonsChange = { on ->
                                    // Esiasetus kuten teema (Tommin valinta 3.12.2026): päälle
                                    // kytkettynä se muistaa nykyiset kytkimet ja kirjoittaa omansa,
                                    // pois kytkettynä se palauttaa muistetut, paitsi ne joita
                                    // pelaaja on sillä välin itse muuttanut ([leaveFewest]).
                                    // Sama teko kuin laudan ilmoituksella ([TapToPlay], 4.12.2026).
                                    if (on != fewestButtons) {
                                        val next = container.tapToPlay.set(on)
                                        boardExtras = next.extras
                                        swapDiceShown = next.swapDice
                                        skipGameShown = next.skipGame
                                        rollDiceShown = next.rollDice
                                        doubleShown = next.double
                                        submitMoveShown = next.submitMove
                                        diceRollTap = next.rollTap
                                        diceSubmitTap = next.submitTap
                                        diceSwapTap = next.swapTap
                                        fewestButtons = on
                                    }
                                },
                                portraitLock = portraitLock,
                                onPortraitLockChange = { enabled ->
                                    container.portraitLock.save(enabled)
                                    portraitLock = enabled
                                },
                                fullScreen = fullScreen,
                                onFullScreenChange = { enabled ->
                                    container.fullScreen.save(enabled)
                                    fullScreen = enabled
                                },
                                boardRotates = boardRotates,
                                onBoardRotatesChange = { enabled ->
                                    container.boardRotation.save(enabled)
                                    boardRotates = enabled
                                },
                                leftHanded = leftHanded,
                                onLeftHandedChange = { enabled ->
                                    container.handedness.save(enabled)
                                    leftHanded = enabled
                                },
                                wallpaperFolder = wallpaperFolder,
                                onChooseWallpaperFolder = { wallpaperLauncher.launch(null) },
                                onClearWallpaperFolder = {
                                    container.wallpaper.forget()
                                    wallpaperFolder = null
                                },
                                rarity = rarityOn,
                                onRarityChange = { enabled ->
                                    container.rarity.save(enabled)
                                    rarityOn = enabled
                                },
                                gestures = gesturesOn,
                                onGesturesChange = { on ->
                                    container.gestures.saveEnabled(on)
                                    gesturesOn = on
                                },
                                gesturesOff = gesturesOff,
                                onGesturesOffChange = { off ->
                                    container.gestures.saveOff(off.map { it.name }.toSet())
                                    gesturesOff = off
                                },
                                appLock = appLockOn,
                                appLockAvailable = lockAvailable,
                                onAppLockChange = { enabled ->
                                    container.appLock.save(enabled)
                                    appLockOn = enabled
                                },
                                folds = settingsFolds,
                                onToggleFold = { group ->
                                    val next = if (group in settingsFolds) settingsFolds - group else settingsFolds + group
                                    container.settingsFold.save(next)
                                    settingsFolds = next
                                },
                                // Luetaan piirtohetkellä eikä virtana: lähtötila
                                // kirjoitetaan kerran eikä se muutu ruudun eliniän aikana.
                                storedBaseline = settingsModel.storedBaseline,
                                onRefresh = settingsModel::refresh,
                                // Sivu haetaan vasta DailyGammon-segmentistä (22.9.2026).
                                onOpenSite = settingsModel::open,
                                onSave = settingsModel::save,
                                onDismissResult = settingsModel::clearSaveResult,
                                onBack = { navController.popBackStack() },
                            )
                        }

                        /*
                         * Porautumiset: pelaajaprofiili, turnaussivu ja pelaajan
                         * turnauslistat. Yksi reitti, koska sivun laji luetaan vasta
                         * vastauksesta (ks. `PageViewModel`).
                         *
                         * Reitti on välilehtien ulkopuolella samoin kuin lauta, joten
                         * palkkia ei piirretä ja paluu on järjestelmän ele tai otsikon
                         * oma nappi.
                         */
                        fadingComposable(
                            gate = fadeGate,
                            slides = slides,
                            route = PageRoute.PATTERN,
                            arguments = listOf(
                                navArgument(PageRoute.ARG_PATH) { type = NavType.StringType },
                            ),
                        ) { entry ->
                            // Argumentti tulee purettuna, samoin kuin lautareitillä.
                            val path = entry.arguments?.getString(PageRoute.ARG_PATH).orEmpty()

                            val pageModel: PageViewModel = viewModel(
                                // Avain on polku: sama ruutu eri polulla on eri malli,
                                // muuten profiilista profiiliin porautuminen näyttäisi
                                // edellisen sivun.
                                key = path,
                                factory = PageViewModel.Factory(
                                    pages = container.pages,
                                    forms = container.forms,
                                    archive = container.messages,
                                    path = path,
                                    // Oma nimi lähetetyn viestin lähettäjäksi, luettuna
                                    // kutsuhetkellä kuten viestiruudulla.
                                    self = { container.credentials.get()?.login },
                                    marks = container.marks,
                                    ratings = container.playerRatings,
                                    finishedDays = container.finishedDays,
                                ),
                            )
                            val state by pageModel.state.collectAsStateWithLifecycle()

                            SignOutOnExpiry(state, container, topModel, navController)

                            val draft by pageModel.draft.collectAsStateWithLifecycle()
                            val finishedDays by pageModel.finishedDays.collectAsStateWithLifecycle()
                            val markCounts by pageModel.markCounts.collectAsStateWithLifecycle()
                            val sendState by pageModel.send.collectAsStateWithLifecycle()
                            val actionState by pageModel.action.collectAsStateWithLifecycle()

                            // Haettu .mat-tiedosto menee jakovalikkoon kerran: Ready
                            // kuitataan heti kun valikko on avattu, ettei ruudun
                            // uudelleenpiirto avaa sitä toiseen kertaan.
                            val exportState by pageModel.export.collectAsStateWithLifecycle()
                            val context = LocalContext.current
                            val chooserTitle = stringResource(R.string.page_export_chooser)
                            LaunchedEffect(exportState) {
                                val ready = exportState as? ExportUiState.Ready
                                    ?: return@LaunchedEffect
                                MatchExportShare.share(context, ready.fileName, ready.text, chooserTitle)
                                pageModel.exportConsumed()
                            }

                            // Sama fraasilista kuin viestiruudussa ja laudalla (3.9.2026).
                            val phrases by container.phraseBook.phrases.collectAsStateWithLifecycle()
                            // Omien turnausten lukema muistista pelaajasivun riville
                            // (10.9.2026), ei uutta hakua.
                            val ownTournamentCount by container.ownTournamentCount
                                .collectAsStateWithLifecycle()
                            // Keskinäinen saldo profiilin versus-linkiltä (21.9.2026).
                            val versus by pageModel.versus.collectAsStateWithLifecycle()
                            // Avautuvat osiot (2.11.2026).
                            val sections by pageModel.sections.collectAsStateWithLifecycle()
                            PageScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onRefresh = pageModel::refresh,
                                selfName = pageModel.selfName,
                                eventId = pageModel.eventId,
                                ownTournamentCount = ownTournamentCount,
                                versus = versus,
                                // Sivun oma linkki sellaisenaan, samalle reitille.
                                onOpenPath = { navController.navigate(PageRoute.of(it)) },
                                draft = draft,
                                send = sendState,
                                phrases = phrases,
                                onAddPhrase = container.phraseBook::add,
                                onRemovePhrase = container.phraseBook::remove,
                                onDraftChange = pageModel::onDraftChange,
                                onSend = pageModel::send,
                                export = exportState,
                                onExport = pageModel::export,
                                finishedDays = finishedDays,
                                onFinishedDays = pageModel::showFinishedDays,
                                profileFolds = container.profileFolds,
                                markCounts = markCounts,
                                action = actionState,
                                onInvite = pageModel::invite,
                                onIgnore = pageModel::ignore,
                                onDismissAction = pageModel::dismissAction,
                                sections = sections,
                                onOpenSection = pageModel::openSection,
                                // Katselulauta (8.11.2026): sama tyyli kuin laudalla, myös
                                // ottelukohtainen arvonta, jotta sama ottelu näyttää samalta.
                                boardStyle = (((state as? PageUiState.Loaded)?.content as? PageContent.GameViewer)
                                    ?.page?.board?.matchId
                                    ?.takeIf { container.boardShuffle.on() }
                                    ?.let { fi.tommi.dg.app.session.boardForMatch(it.value, container.boardShuffle.pool()) }
                                    ?: container.boardStyle.get()),
                                siteSettings = container.siteSettings.get(),
                                checkersBySite = container.boardStyle.checkersBySite(),
                                onStep = pageModel::step,
                                panelOnRight = container.handedness.get(),
                            )
                        }

                        fadingComposable(
                            gate = fadeGate,
                            slides = slides,
                            route = BoardRoute.PATTERN,
                            arguments = listOf(
                                navArgument(BoardRoute.ARG_PATH) { type = NavType.StringType },
                                navArgument(BoardRoute.ARG_MATCH) {
                                    type = NavType.StringType
                                    nullable = true
                                    defaultValue = null
                                },
                            ),
                        ) { entry ->
                            // Argumentit tulevat purettuina, koska kirjasto purkaa reitin
                            // itse. Koodauksen häviöttömyyttä väittää DestinationsTest;
                            // tässä ei siis pureta uudelleen, koska kaksi purkua rikkoisi
                            // prosenttimerkin sisältävän arvon.
                            val playPath = entry.arguments?.getString(BoardRoute.ARG_PATH).orEmpty()
                            val matchId = entry.arguments?.getString(BoardRoute.ARG_MATCH)

                            val boardModel: BoardViewModel = viewModel(
                                factory = BoardViewModel.Factory(
                                    pages = container.pages,
                                    // Ainoa ruutu joka saa tämän. Ks. `FormSender`.
                                    forms = container.forms,
                                    // Ainoa ruutu joka kirjoittaa jonoon, samasta syystä
                                    // kuin `forms`: vain täällä tehdään tekoja.
                                    queue = container.actions,
                                    // Ainoa ruutu jolla peli on tiedossa, eli ainoa
                                    // paikka jossa muistutuksella on koti. Ei kyky
                                    // sivustolla, ks. `ReminderBook`.
                                    reminderBook = container.reminders,
                                    // Ainoa ruutu joka kirjoittaa merkkejä, samasta syystä
                                    // kuin muistutukset: vain täällä peli ja siirtonumero
                                    // ovat tiedossa. Ks. `MarkBook`.
                                    markBook = container.marks,
                                    // Toinen ruutu joka kirjoittaa arkistoon, ja syy on
                                    // sama kuin viestiruudulla: ottelun chat näkyy vain
                                    // siirron jälkeisellä sivulla eikä sivusto säilytä sitä.
                                    archive = container.messages,
                                    // Laitteen asetus luetaan laudan avautuessa, ei nyt:
                                    // funktio eikä arvo, ks. `BoardViewModel`.
                                    playForcedSteps = { container.forcedSteps.get() },
                                    playGreedyBearoff = { container.greedyBearoff.get() },
                                    higherDieFirst = { container.higherDieFirst.get() },
                                    opponentArrowsOn = { container.moveArrows.opponent() },
                                    self = { container.credentials.get()?.login },
                                    playPath = playPath,
                                    expectedMatchId = matchId?.let(::MatchId),
                                    // Luettelon kierrokset tunnisteella, ks. `ListedRounds`.
                                    listedRound = container.listedRounds::of,
                                    // Luettu lauta ottelumuistiin, ks. `MatchMemory`.
                                    matchMemory = container.matchMemory,
                                    // Katko kesken teon historiaan, ks. `DropLog`.
                                    dropLog = container.drops,
                                    // Sama chat-viesti samalta sivulta vain kerran (2.11.2026).
                                    chatStore = container.archivedChats,
                                )
                            )
                            val state by boardModel.state.collectAsStateWithLifecycle()
                            val pending by boardModel.pending.collectAsStateWithLifecycle()
                            val note by boardModel.note.collectAsStateWithLifecycle()
                            val reminders by boardModel.reminders.collectAsStateWithLifecycle()
                            val matchReplyState by boardModel.matchReply.collectAsStateWithLifecycle()
                            val matchReplyDraft by boardModel.matchReplyDraft.collectAsStateWithLifecycle()
                            val matchReplySent by boardModel.matchReplySent.collectAsStateWithLifecycle()

                            // Katkennut istunto vie takaisin listalle ja tyhjentää
                            // istunnon kokonaan. Tunnusten poisto on TopViewModelin työ,
                            // koska se omistaa tunnusvaraston.
                            SignOutOnExpiry(state, container, topModel, navController)
                            // Lautaruutu koostuu uudestaan asetusruudusta palatessa, joten
                            // kytkimen muutos kesken vuoron luetaan tässä. Ks. `higherDieFirstSetting`.
                            LaunchedEffect(Unit) {
                                boardModel.higherDieFirstSetting(container.higherDieFirst.get())
                            }
                            LaunchedEffect(state) {
                                val current = state
                                // Sivuston oma `To Top` vie Top Pagelle, ja lautanäkymä
                                // tunnistaa sen jo. Väliruutu ei kuitenkaan ole poistuminen:
                                // nappi lupaa viedä ylös, joten ruutu suljetaan ja luettelo
                                // haetaan tuoreena. Juuri päättynyt ottelu on silloin poissa
                                // listalta, mikä on koko napin tarkoitus. Haku on `/bg/top`,
                                // joka ei kuluta jonoa (`docs/KOHDE.md`), toisin kuin
                                // `/bg/nextgame`.
                                //
                                // ~~Tuore haku eikä vastauksen kierrätys: sivu on jo haettu
                                // kerran, mutta sen välittäminen näkymämallista toiseen
                                // tarkoittaisi toista reittiä samaan tilaan. Yksi kuluttamaton
                                // pyyntö on halvempi kuin toinen totuus luettelosta.~~
                                // **Purettu 4.9.2026 illalla mitatun hinnan takia**, ks. alla:
                                // toinen reitti ei syntynyt, koska luettelo lukee tavut itse.
                                if (current is BoardUiState.NotABoard &&
                                    current.kind is NotABoardKind.TopPage
                                ) {
                                    // **Odotus tapahtuu kohteessa eikä lähteessä**, ja se on
                                    // mitattu päätös (4.9.2026 illalla, nauhoitus tabletilta).
                                    // Väliversiossa paluu odotti listaa laudan reitillä, ja
                                    // odotusruutu joutui teeskentelemään otteluluetteloa:
                                    // erot löytyivät yksi kerrallaan (sisältö, suunta,
                                    // välilehtipalkki, otsikkorivi) ja päälle tuli vielä
                                    // navigoinnin ristihäivytys. Nyt paluu tehdään heti ja
                                    // luettelo näyttää oman odotustilansa omassa kehyksessään.
                                    //
                                    // **Ja odotusta ei yleensä ole lainkaan**, koska sivu on
                                    // jo laitteella: sivusto vastasi tähän pyyntöön
                                    // otteluluettelolla, ja `adopt` lukee juuri ne tavut.
                                    // Aiemmin ne heitettiin pois ja sama sivu haettiin
                                    // uudelleen, mikä oli nauhalta mitattu 1,4 sekuntia.
                                    // Toista reittiä samaan tilaan ei silti synny: tavut
                                    // kulkevat luettelon omalla lukijalla samaan tilaan kuin
                                    // sen oma haku, ja lauta vain välittää sivun jota se ei
                                    // itse osaa lukea.
                                    //
                                    // Haku jää varareitiksi sille tapaukselle jossa tavut
                                    // eivät kelpaakaan luetteloksi. Se ei ole odotettu
                                    // tilanne, koska `DgPages.isTopPage` on jo sanonut kyllä,
                                    // mutta tunnistus ja jäsennys ovat eri asioita eikä
                                    // ruudulle jätetä vanhaa listaa sen varaan.
                                    //
                                    // Suuntaan ei kosketa täällä. Sen omistaja on yllä oleva
                                    // ohjaus, joka asettaa arvon vasta kun kohde on voimassa;
                                    // vapautus kesken paluun kokeiltiin samana iltana ja
                                    // purettiin, koska se on se kilpailu josta ohjaus
                                    // varoittaa 24.8.2026 mitattuna.
                                    val adopted = topModel.adopt(current.kind.html)
                                    if (!adopted) topModel.refresh(matchesKnownStale = true)
                                    navController.popBackStack()
                                }
                            }

                            // **Teon jälkeen paluu hakee luettelon uudestaan** (Tommin päätös
                            // 16.9.2026, `docs/UI.md`). Luettelo elää activityn tasolla eikä
                            // päivity itsestään, ja 16.9. nauhalta mitattu vanhentunut
                            // `Your turn` -rivi johti lukutilan lautaan ja turhaan Skip
                            // Gameen. Katsomiskäynti ei hae, joten säännön hinta ei muutu.
                            // Sama polku molemmille paluille: järjestelmän eleelle
                            // (`BackHandler`) ja ruudun omalle napille (`onBack`), jotta
                            // tieto ei riipu siitä kummalla poistuttiin. Sivuston omalla
                            // Top Page -vastauksella poistuva `adopt`-reitti yllä ei kulje
                            // tästä, eikä se hae, koska sivu on jo laitteella.
                            val leaveBoard = {
                                if (boardModel.actedOnSite) topModel.refresh(matchesKnownStale = true)
                                navController.popBackStack()
                                Unit
                            }
                            BackHandler(onBack = leaveBoard)

                            // Paluu on 9.8.2026 alkaen järjestelmän oma ele eikä ruudun nappi
                            // (Tommin valinta), joten `navController` hoitaa sen itse.
                            // **Poikkeus 1.9.2026: lukukelvoton sivu saa näkyvän paluun**,
                            // koska ruutu piilottaa palkit eikä elettä silloin näy — ja
                            // koska laudan tilan säästäminen ei ole peruste ruudulla jolla
                            // ei ole lautaa. Ehto on `BoardScreen`in puolella, ks. `onBack`.
                            WakeOnReconnect(container.network, boardModel::onNetworkAvailable)
                            // Sama fraasilista kuin viestiruudussa (Tommin tilaus 3.9.2026).
                            // Omistaja on sovellus eikä kumpikaan näkymämalli, ks. `PhraseBook`.
                            val phrases by container.phraseBook.phrases.collectAsStateWithLifecycle()
                            // Ottelukohtainen lauta (Tommi 27.9.2026, `BoardShuffle.kt`). Ottelu
                            // pidetään muistissa lataus- ja virhetilojen yli, jotta paneeli ei
                            // välähdä tallennetun laudan väreissä ennen kuin sivu on luettu.
                            // Ottelun vaihtuessa uusi numero tulee laudan mukana, ja lauta
                            // vaihtuu samalla.
                            var shownMatch by remember { mutableStateOf<fi.tommi.dg.domain.MatchId?>(null) }
                            val currentMatch = (state as? fi.tommi.dg.app.ui.ActingSurface)?.matchId ?: shownMatch
                            SideEffect { if (currentMatch != shownMatch) shownMatch = currentMatch }
                            val shuffledStyle = if (container.boardShuffle.on() && currentMatch != null) {
                                fi.tommi.dg.app.session.boardForMatch(currentMatch.value, container.boardShuffle.pool())
                            } else {
                                container.boardStyle.get()
                            }
                            // Laudalta kytketty Tap to play (4.12.2026) muuttaa säilöjä, joista
                            // alla luetaan piirtohetkellä. Laskuri luetaan kutsussa
                            // (`TapToPlayUi.rev`), joten sen kasvu koostaa kutsun uudestaan ja
                            // napit ja napautukset vaihtuvat heti.
                            var buttonsRev by remember { mutableStateOf(0) }
                            BoardScreen(
                                state = state,
                                pending = pending,
                                note = note,
                                onRefresh = boardModel::refresh,
                                onFollow = boardModel::follow,
                                onPress = boardModel::press,
                                phrases = phrases,
                                onAddPhrase = container.phraseBook::add,
                                onRemovePhrase = container.phraseBook::remove,
                                // Luettava sivu avataan sivunlukijalla, samalla reitillä kuin
                                // muualtakin. Lautanäkymä ei osaa siirtolistaa eikä turnausta,
                                // ja lukijat niille ovat olleet olemassa jo ennen tätä.
                                onOpenPage = { navController.navigate(PageRoute.of(it)) },
                                onSendChat = boardModel::sendChat,
                                // Päättymissivun Reply to, ks. `BoardViewModel.matchReply`.
                                matchReply = MatchReplyUi(
                                    send = matchReplyState,
                                    draft = matchReplyDraft,
                                    sent = matchReplySent,
                                    selfName = boardModel.selfName,
                                    onOpen = boardModel::openMatchReply,
                                    onDraftChange = boardModel::onMatchReplyDraftChange,
                                    onSend = boardModel::sendMatchReply,
                                ),
                                onBack = leaveBoard,
                                reminders = reminders,
                                onAddReminder = boardModel::addReminder,
                                onRemoveReminder = boardModel::removeReminder,
                                onWritingChange = { boardWriting = it },
                                onMarkPosition = boardModel::markPosition,
                                // Luetaan piirtohetkellä eikä oteta talteen: tyyli vaihdetaan
                                // asetusruudussa, ja lautaruutu koostuu aina uudestaan siihen
                                // tullessa, joten tuore luku riittää ilman virtaa.
                                style = shuffledStyle,
                                checkersBySite = container.boardStyle.checkersBySite(),
                                siteSettings = container.siteSettings.get(),
                                diceStyle = container.diceStyle.get(),
                                scoreStyle = container.scoreStyle.get(),
                                // Luetaan piirtohetkellä kuten kaksi ylläolevaa: laudalle
                                // tullaan asetusruudun jälkeen, joten muutos on voimassa
                                // seuraavassa ottelussa ilman erillistä virtaa.
                                diceSubmitTap = container.diceSubmit.get(),
                                diceSwapTap = container.diceSwap.get(),
                                diceRollTap = container.diceRoll.get(),
                                nextOnDice = container.nextOnDice.get(),
                                boardExtras = container.boardExtras.get(),
                                swapDiceShown = container.boardExtras.swapDice(),
                                skipGameShown = container.boardExtras.skipGame(),
                                rollDiceShown = container.boardExtras.rollDice(),
                                doubleShown = container.boardExtras.double(),
                                submitMoveShown = container.boardExtras.submitMove(),
                                // Ahtaan näytön ilmoitus (Tommin valinnat 4.12.2026,
                                // `docs/UI.md` › *Ahdas näyttö ohjaa Tap to playhin*).
                                tapToPlay = TapToPlayUi(
                                    rev = buttonsRev,
                                    on = container.tapToPlay.isOn(),
                                    hintSeen = container.smallScreenHint.seen(),
                                    onSet = { on ->
                                        container.tapToPlay.set(on)
                                        buttonsRev++
                                    },
                                    onHintSeen = {
                                        container.smallScreenHint.saveSeen()
                                        buttonsRev++
                                    },
                                    onOpenHelp = { navController.navigate(HELP_ROUTE) },
                                ),
                                moveArrows = container.moveArrows.get(),
                                pointPress = container.pointPress.get(),
                                // Kolahdus vain Wood-teemassa, ja silloinkin oma kytkin päättää.
                                woodSound = container.appTheme.woodSound(),
                                mutedSounds = woodSoundsNamed(container.appTheme.mutedSounds()),
                                // Sama lukuhetki. Oletus seuraa sivun tuplausvahvistusta
                                // kunnes pelaaja koskee kytkimeen (27.9.2026).
                                confirmBeaver = container.beaverConfirm.effective(container.siteSettings.get()),
                                leftHanded = leftHanded,
                                fullScreen = fullScreen,
                            )
                        }
                    }
                    }
                    // Kaikkien ruutujen päällä, jotta kääntö näyttää odotuksen joka ruudussa
                    // (Tommin valinta 15.10.2026, `docs/UI.md` › Odotusmerkki käännössä).
                    RotationWait(
                        takeOver = onBoard && boardRotates && !boardWriting && !phoneTyping && !freeWindow,
                        forced = sensorOrientation,
                        onForce = { sensorOrientation = it },
                    )
                    }
                    }
                    }
                }
            }
        }
    }
}

/**
 * Kutsuu [onAvailable]a aina kun yhteys palaa, niin kauan kuin ruutu on näkyvissä.
 *
 * **Sidottu koostumukseen eikä sovellukseen**, ja se on tämän ratkaisun kantava valinta.
 * Reittinsä jättänyt ruutu ei koostu, joten se ei myöskään herää: taustalle jäänyt näkymä
 * ei hae mitään, ja pyyntöjä syntyy vain sinne mihin käyttäjä katsoo. Se vastaa
 * `docs/AVOIMET.md`:n avoimeen puoleen, ja vastaus on kapein mahdollinen.
 *
 * Haku tulee heti eikä viiveellä, koska ehto on jo tiukka: näkymämalli hakee vain jos
 * edellinen haku kaatui verkkoon. Viive suojaisi tahdilta jota tässä ei synny.
 */
/**
 * Ruudun suunta yhtenä sääntönä, jotta se on sama molemmissa kutsupaikoissa.
 *
 * Lauta on vaakaan, muut ruudut seuraavat pystylukkoa (`docs/UI.md`, Tommin päätös
 * 2.9.2026). Kirjoitushetki kääntää laudan pystyyn (19.9.2026), ja [boardRotates] antaa
 * laudan seurata laitteen asentoa (23.9.2026, oletus pois).
 *
 * Sääntö nostettiin omakseen 4.9.2026 illalla, kun paluu laudalta asetti suunnan ennen ruudun
 * vaihtoa. Se asetus purettiin samana iltana mittauksen perusteella, joten kutsupaikkoja on
 * taas yksi. Funktio jäi silti, koska se on nyt kirjoitettuna se mitä ennen luettiin
 * `when`-lohkosta kutsupaikan sisältä: **kaksi ehtoa, kolme arvoa, ja lauta ensin.**
 *
 * [signingIn] (1.10.2026) on kirjautumisruutu tai puhelimella kirjoittaminen, jotka ovat
 * pystyssä aina. Se tulee laudan jälkeen ja ennen pystylukkoa, koska lukko pois päältä ei
 * saa kääntää niitä vaakaan.
 *
 * [freeWindow] (9.10.2026) on Chromebook, jossa sovellus on ikkuna eikä näyttö. Siellä mikään
 * suuntapyyntö ei käännä laitetta vaan muuttaa ikkunan muotoa tai lukitsee sen koon, joten
 * suunta jätetään aina käyttäjälle. Se voittaa kaiken muun.
 *
 * [largeScreen] (2.11.2026) on tabletti tai auki taitettu puhelin, eli pienempi mitta
 * vähintään 600 dp. Siellä suuntaa ei pakoteta koskaan (Tommin päätös: *"ruudunkääntö häiritsee
 * tabletilla, koska se ei ole aina käsissä"*). Se on sama raja jonka Android 16 tekee itse, ja
 * 4.10.2026 hylätty vaihtoehto "pakotus rajataan puhelimiin" (`docs/UI.md`).
 */
internal fun orientationFor(
    onBoard: Boolean,
    portraitLock: Boolean,
    writing: Boolean = false,
    boardRotates: Boolean = false,
    signingIn: Boolean = false,
    freeWindow: Boolean = false,
    sensorOrientation: Int? = null,
    largeScreen: Boolean = false,
): Int = when {
    freeWindow || largeScreen -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    else -> orientationOnScreen(onBoard, portraitLock, writing, boardRotates, signingIn, sensorOrientation)
}

/** Ison näytön raja [orientationFor]in `largeScreen`ille, sama kuin Android 16:n. */
internal const val LARGE_SCREEN_DP = 600

/**
 * Chromebook, eli Android-sovellus ikkunana ChromeOS:n työpöydällä. Androidin oma tunniste
 * ARC-ympäristölle; Googlen ohje ChromeOS-sovelluksille käyttää samaa ominaisuusnimeä.
 */
internal fun isChromeOs(context: Context): Boolean =
    context.packageManager.hasSystemFeature("org.chromium.arc") ||
        context.packageManager.hasSystemFeature("org.chromium.arc.device_management")

private fun orientationOnScreen(
    onBoard: Boolean,
    portraitLock: Boolean,
    writing: Boolean = false,
    boardRotates: Boolean = false,
    signingIn: Boolean = false,
    sensorOrientation: Int? = null,
): Int = when {
    onBoard && writing -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    onBoard && boardRotates -> sensorOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    onBoard -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
    signingIn -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    portraitLock -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    else -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
}

@Composable
private fun WakeOnReconnect(network: NetworkAvailability, onAvailable: () -> Unit) {
    // Avaimena vain verkko: kuuntelija rekisteröidään kerran eikä jokaisella
    // uudelleenkoostumuksella. Kutsuttava luetaan tuoreena, jottei vanha viittaus jää
    // elämään pitkäikäiseen kuuntelijaan.
    val latest by rememberUpdatedState(onAvailable)
    LaunchedEffect(network) {
        network.availability().collect { latest() }
    }
}

/**
 * Sovellus palasi etualalle otteluluettelon ollessa auki: luettelo haetaan uudestaan
 * (Tommin tilaus 18.9.2026, DG Mobile tekee saman). Päätös siitä haetaanko on
 * [TopViewModel.onForeground]in, tämä vain kertoo hetken.
 *
 * **Ensimmäinen `ON_RESUME` ohitetaan.** Tarkkailija saa sen heti rekisteröityessään, koska
 * aktiviteetti on jo `RESUMED` kun ruutu koostuu, ja se osuisi sekä käynnistykseen (haku on
 * jo käynnissä `init`istä) että jokaiseen paluuseen laudalta tai välilehdeltä, jossa ruutu
 * koostuu uudestaan. Katsomiskäynti laudalla ei saa hakea (`docs/UI.md`), ja teon jälkeinen
 * paluu hakee jo omaa reittiään. Vasta seuraava `ON_RESUME` on paluu toisesta sovelluksesta
 * tai lukitulta näytöltä, ja siitä haetaan.
 */
@Composable
private fun RefreshOnForeground(onForeground: () -> Unit) {
    val latest by rememberUpdatedState(onForeground)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        var first = true
        val observer = LifecycleEventObserver { _, event ->
            if (event != Lifecycle.Event.ON_RESUME) return@LifecycleEventObserver
            if (first) first = false else latest()
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
}

/**
 * Katkennut istunto: tunnukset pois, keksi pois ja takaisin edelliseen ruutuun.
 *
 * **Yksi määritelmä kuuden kopion tilalle (1.9.2026, H1).** Sama kolmen rivin käsittely oli
 * kirjoitettu erikseen jokaiseen ruutuun, kukin oman hierarkiansa `SessionExpired`ille.
 * Ehto luetaan nyt merkinnästä [SessionExpiredState], joten ruutu kertoo vain **mitä tilaa**
 * seurataan eikä sitä mitä katkeaminen tarkoittaa.
 *
 * Tunnusten poisto on `TopViewModel`in työ, koska se omistaa tunnusvaraston; keksin poisto
 * on containerin, koska pelkkä tunnusten poisto jättäisi istunnon voimaan.
 */
@Composable
private fun SignOutOnExpiry(
    state: Any?,
    container: AppContainer,
    topModel: TopViewModel,
    navController: NavHostController,
) {
    LaunchedEffect(state) {
        if (state is SessionExpiredState) {
            container.signOut()
            topModel.signOut()
            navController.popBackStack()
        }
    }
}

/** Käynnistysruudun kierron kesto, sama kuin teeman `windowSplashScreenAnimationDuration`. */
private const val SPLASH_TURN_MS = 1000L

/** Kierron alun viive prosessin alusta, mitattu enintään 66 ms, ks. `keepSplashUntilCubeTurned`. */
private const val SPLASH_START_MARGIN_MS = 100L

/** Onko prosessin ensimmäinen käynnistysruutu jo laskettu prosessin alusta. */
private var splashAnchoredToProcess = false

/** Välilehden liukuman kesto pyyhkäisyssä. */
private const val DgTabSlideMillis = 300

/** Kuinka kauan Connection drops -rivi näkyy Infossa viimeisimmän katkon jälkeen. */
private const val DROPS_VISIBLE_MILLIS = 30L * 24 * 60 * 60 * 1000
