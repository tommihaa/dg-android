package fi.tommi.dg.app.ui

import android.os.Looper
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.TextLayoutResult
import fi.tommi.dg.app.session.Gesture
import fi.tommi.dg.domain.ForumThread
import fi.tommi.dg.domain.Match
import fi.tommi.dg.domain.MatchId
import fi.tommi.dg.domain.PlayerRef
import fi.tommi.dg.domain.PlayerTournamentRow
import fi.tommi.dg.scrape.TopPageParser
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Rivin otsikko ja nimen linkki allekkain ([rowTouchArea], 31.12.2026). Testi lähettää oikeat
 * kosketustapahtumat oikealle riville. Otsikkoa napautetaan sen alareunasta nimen kohdalta,
 * koska juuri siihen nimen laajennettu kosketusalue ulottui.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RowTouchAreaTest {

    private val tapahtumat = mutableListOf<String>()

    private val ketju = ForumThread(
        title = "Backgammon and the Catholic church",
        readPath = "/bg/forum2/politics/read/64165",
        postCount = 1,
        poster = "frans",
        isNew = true,
    )

    private val ottelu = Match(
        id = MatchId("1"),
        eventName = "The Marathon #4285",
        eventId = "9",
        eventPath = "/bg/event/9",
        opponent = PlayerRef(name = "frans", userId = "42"),
        myTurn = true,
        round = "3/5",
        matchLength = 21,
        graceText = "9:34",
        timePoolText = "635:52",
        playPath = "/bg/move/1/2",
        reviewPath = null,
    )

    @Test
    fun ketjunOtsikkoAvaaKetjun() = napauta(otsikko = ketju.title, odotettu = "rivi") { Ketju() }

    @Test
    fun aloittajanNimiAvaaProfiilin() = napautaNimea { Ketju() }

    /**
     * [PlayerMenuBox] kuulee pitkän painalluksen samalla `combinedClickable`illa. Valikkoa ei
     * avata tässä, koska sen ikkuna jättää testin pääsäikeen pyörimään loputtomiin (31.12.2026).
     */
    @Test
    fun pitkaPainallusOtsikollaKuuluuRiville() {
        val nakyma = nayta { PitkaRivi() }
        kosketa(nakyma, otsikonPiste(nakyma, ketju.title), pito = 1_000)
        assertEquals(listOf("pitkä"), tapahtumat)
    }

    @Test
    fun ottelunOtsikkoAvaaLaudan() = napauta(otsikko = ottelu.eventName, odotettu = "rivi") { Ottelu(false) }

    @Test
    fun ottelunOtsikkoAvaaLaudanTiiviina() = napauta(otsikko = ottelu.eventName, odotettu = "rivi") { Ottelu(true) }

    @Test
    fun ottelunAikariviAvaaLaudan() = napauta(otsikko = "Grace 9:34", odotettu = "rivi", ylareuna = true) { Ottelu(false) }

    @Test
    fun vastustajanNimiAvaaProfiilin() = napautaNimea { Ottelu(false) }

    /**
     * Etusivun rivi jäsentimen läpi: pitkä painallus on tarjolla, vaikka vastustajan viestejä ei
     * ole arkistossa. Käsin koottu [ottelu] ei paljastanut, että jäsennin jätti polut pois.
     * Itse valikkoa ei avata, ks. [pitkaPainallusOtsikollaKuuluuRiville].
     */
    @Test
    fun etusivunRivillaOnValikkoIlmanViesteja() {
        val rivi = TopPageParser.parse(ETUSIVU)!!.matches.single()
        val nakyma = nayta { MatchRow(compact = false, match = rivi, onOpen = {}) }
        val pitkat = solmut(nakyma).count { it.config.getOrNull(SemanticsActions.OnLongClick) != null }
        assertEquals(1, pitkat)
    }

    @Test
    fun turnauksenNimiAvaaTurnauksen() = napauta(otsikko = "The Marathon #4285", odotettu = "/bg/event/9") { Turnaus() }

    @Test
    fun turnausrivinVastustajaAvaaProfiilin() = napautaNimea { Turnaus() }

    @Composable
    private fun Ketju() = ThreadRow(thread = ketju, onOpen = { tapahtumat += "rivi" })

    @Composable
    private fun PitkaRivi() = Column(
        Modifier.combinedClickable(
            onClick = { tapahtumat += "rivi" },
            onLongClick = { tapahtumat += "pitkä" },
        ),
    ) {
        Text(ketju.title, Modifier.fillMaxWidth().rowTouchArea())
        Text(nameSpan("started by frans", "frans", null, "/bg/user/42") { tapahtumat += it })
    }

    @Composable
    private fun Ottelu(tiivis: Boolean) = MatchRow(compact = tiivis, match = ottelu, onOpen = { tapahtumat += "rivi" })

    @Composable
    private fun Turnaus() = PlayerTournamentRowView(
        row = PlayerTournamentRow(
            name = "The Marathon #4285",
            eventId = "9",
            eventPath = "/bg/event/9",
            winsText = null,
            activeMatchPath = null,
            whenText = null,
        ),
        onOpenPath = { tapahtumat += it },
        activeGameText = nameSpan("vs frans", "frans", null, "/bg/user/42") { tapahtumat += it },
    )

    private fun napauta(
        otsikko: String,
        odotettu: String,
        ylareuna: Boolean = false,
        sisalto: @Composable () -> Unit,
    ) {
        val nakyma = nayta(sisalto)
        kosketa(nakyma, otsikonPiste(nakyma, otsikko, ylareuna))
        assertEquals(listOf(odotettu), tapahtumat)
    }

    private fun napautaNimea(sisalto: @Composable () -> Unit) {
        val nakyma = nayta(sisalto)
        kosketa(nakyma, nimenAlue(nakyma).center)
        assertEquals(listOf("/bg/user/42"), tapahtumat)
    }

    private lateinit var activity: ComponentActivity

    private fun nayta(sisalto: @Composable () -> Unit): View {
        activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        activity.setContent {
            CompositionLocalProvider(
                LocalPlayerMenu provides PlayerMenuActions(
                    openPath = { tapahtumat += it },
                    openConversation = {},
                    archived = setOf("frans"),
                ),
                LocalPlayerIdByName provides { "42" },
                LocalGestures provides setOf(Gesture.HOLD_PLAYER_MENU),
            ) { MaterialTheme { sisalto() } }
        }
        shadowOf(Looper.getMainLooper()).idle()
        return juuri(activity.window.decorView)!!
    }

    private fun juuri(view: View): View? = when {
        view is RootForTest -> view
        view is ViewGroup -> (0 until view.childCount).firstNotNullOfOrNull { juuri(view.getChildAt(it)) }
        else -> null
    }

    private fun solmut(view: View): List<SemanticsNode> {
        fun kaikki(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::kaikki)
        return kaikki((view as RootForTest).semanticsOwner.unmergedRootSemanticsNode)
    }

    private fun solmu(view: View, teksti: String): SemanticsNode = solmut(view).first { node ->
        node.config.getOrNull(SemanticsProperties.Text)?.any { it.text.contains(teksti) } == true
    }

    /** Nimen kirjainten suorakulmio, ilman laajennettua kosketusaluetta. */
    private fun nimenAlue(view: View): Rect {
        val node = solmu(view, "frans")
        val tulos = mutableListOf<TextLayoutResult>()
        node.config.getOrNull(SemanticsActions.GetTextLayoutResult)!!.action!!.invoke(tulos)
        val at = tulos.first().layoutInput.text.text.lastIndexOf("frans")
        val alku = tulos.first().getBoundingBox(at)
        val loppu = tulos.first().getBoundingBox(at + "frans".length - 1)
        return Rect(alku.left, alku.top, loppu.right, loppu.bottom).translate(node.boundsInRoot.topLeft)
    }

    /** Otsikon reuna nimen puolelta, kaksi pikseliä sisään, nimen kohdalta vaakasuunnassa. */
    private fun otsikonPiste(view: View, teksti: String, ylareuna: Boolean = false): Offset {
        val alue = solmu(view, teksti).boundsInRoot
        val x = nimenAlue(view).center.x.coerceIn(alue.left + 2, alue.right - 2)
        return Offset(x, if (ylareuna) alue.top + 2 else alue.bottom - 2)
    }

    private fun kosketa(view: View, piste: Offset, pito: Long = 50) {
        val alku = SystemClock.uptimeMillis()
        fun laheta(toiminto: Int, aika: Long) {
            // Työkalu on sormi, koska Compose laajentaa kosketusalueen vain sormelle.
            val sormi = MotionEvent.PointerProperties().apply { id = 0; toolType = MotionEvent.TOOL_TYPE_FINGER }
            val kohta = MotionEvent.PointerCoords().apply { x = piste.x; y = piste.y; pressure = 1f; size = 1f }
            val tapahtuma = MotionEvent.obtain(
                alku, aika, toiminto, 1, arrayOf(sormi), arrayOf(kohta),
                0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_TOUCHSCREEN, 0,
            )
            view.dispatchTouchEvent(tapahtuma)
            tapahtuma.recycle()
        }
        laheta(MotionEvent.ACTION_DOWN, alku)
        // Pitkän painalluksen raja lasketaan oikealla kellolla eikä testin pääsäikeen kellolla.
        // Raja odotetaan kahdessa osassa, joten säie päästetään välillä töihin.
        if (pito > 500) repeat(10) {
            Thread.sleep(pito / 10)
            shadowOf(Looper.getMainLooper()).idle()
        }
        shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(pito))
        laheta(MotionEvent.ACTION_UP, alku + pito)
        shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(500))
    }

    private companion object {
        val ETUSIVU = """
            <a href="/bg/user/90001?days_to_view=30">active matches</a>
            <table><caption>Matches where you can move:</caption>
            <tr><th>#</th><th>Event</th></tr>
            <tr><td>1.</td><td><a href=/bg/event/9>The Marathon #4285</a></td><td>9:34</td><td>635:52</td>
            <td>3/5</td><td>21</td><td><a href=/bg/user/42>olli</a></td>
            <td><a href=/bg/game/1/0/list>Review</a></td><td><a href=/bg/move/1/2>Play</a></td></tr>
            </table>
        """.trimIndent()
    }
}
