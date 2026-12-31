package fi.tommi.dg.app.ui

import fi.tommi.dg.app.PageFetcher
import fi.tommi.dg.domain.GameKey
import fi.tommi.dg.domain.MatchId
import fi.tommi.dg.net.DgResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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

/** `Share .sgf` merkittyjen asemien ruudulta (30.12.2026): ottelu etsitään omalta profiililta. */
@OptIn(ExperimentalCoroutinesApi::class)
class MarksViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val merkit = FakeMarks()
    private val pyydetyt = mutableListOf<String>()

    @Before fun aseta() = Dispatchers.setMain(dispatcher)
    @After fun palauta() = Dispatchers.resetMain()

    private fun jaa(id: String, sivut: Map<String, DgResponse>): ExportUiState {
        val malli = MarksViewModel(
            pages = PageFetcher { path -> pyydetyt += path; sivut[path] ?: DgResponse.ServerError(404) },
            marks = merkit,
            self = { "pelaaja" },
            ownProfilePath = { OMA },
            io = dispatcher,
            now = { 0L },
        )
        runTest(dispatcher) {
            malli.share(MatchId(id))
            advanceUntilIdle()
        }
        assertEquals(MatchId(id), malli.share.value?.matchId)
        return malli.share.value!!.state
    }

    @Test
    fun `paattynyt ottelu jaetaan merkkeineen rivin omista linkeista`() {
        runTest(dispatcher) { merkit.add(GameKey(MatchId("7000034"), 0, 0), 12, "hit or run?", 0L) }
        val tila = jaa("7000034", mapOf(OMA to ok(profiili(paattynyt = "7000034")), VIENTI to ok(MAT), TURNAUS to ok(TURNAUSSIVU)))
        val valmis = tila as ExportUiState.Ready
        assertEquals("dg-7000034.sgf", valmis.fileName)
        assertTrue(valmis.text, "hit or run?" in valmis.text)
        assertEquals(listOf(OMA, VIENTI, TURNAUS), pyydetyt)
    }

    @Test
    fun `keskeneraisesta sanotaan heti eika vuotta haeta`() {
        val tila = jaa("7000040", mapOf(OMA to ok(profiili(kesken = "7000040"))))
        assertEquals(ExportUiState.NotFinished, tila)
        assertEquals(listOf(OMA), pyydetyt)
    }

    @Test
    fun `vanha ottelu loytyy vuoden sivulta`() {
        val tila = jaa(
            "7000034",
            mapOf(OMA to ok(profiili()), VUOSI to ok(profiili(paattynyt = "7000034")), VIENTI to ok(MAT), TURNAUS to ok(TURNAUSSIVU)),
        )
        assertTrue(tila.toString(), tila is ExportUiState.Ready)
        assertEquals(listOf(OMA, VUOSI, VIENTI, TURNAUS), pyydetyt)
    }

    @Test
    fun `loytymaton ja kaatunut haku ovat eri asiat`() {
        assertEquals(ExportUiState.NotListed, jaa("1", mapOf(OMA to ok(profiili()), VUOSI to ok(profiili()))))
        assertEquals(ExportUiState.Failed(Failure.Server(503)), jaa("1", mapOf(OMA to DgResponse.ServerError(503))))
    }

    private fun ok(html: String) = DgResponse.Ok(html)

    private fun profiili(paattynyt: String? = null, kesken: String? = null) = buildString {
        append("<html><head><title>DailyGammon: Info on player pelaaja</title></head><body>")
        append("<table><tr><th align=right>Location</th><td>paikka</td></tr></table>")
        fun taulu(otsikko: String, id: String, vienti: Boolean) {
            append("<TABLE CELLSPACING=3><CAPTION><FONT SIZE=+1>$otsikko</font></caption>")
            append("<TR><TH align=left>#</TH><TH align=left>Event</TH><TH>Round</TH><TH align=right>Length</TH><TH>Opponent</TH></TR>")
            append("<TR><TD>1. </TD><TD><A HREF=/bg/event/900027>Sample Event</A></TD><TD>2/4</TD><TD>15</TD>")
            append("<TD><A href=/bg/user/91032>vastapelaaja32</A></TD>")
            append("<TD><A href=/bg/game/$id/1/list>Review</A></TD>")
            if (vienti) append("<TD><A href=/bg/export/$id>Export</A></TD>")
            append("</TR></TABLE>")
        }
        kesken?.let { taulu("Active games:", it, vienti = false) }
        paattynyt?.let { taulu("Finished matches:", it, vienti = true) }
        append("</body></html>")
    }

    private companion object {
        const val OMA = "/bg/user/17135?days_to_view=30&active=1&finished=1"
        const val VUOSI = "/bg/user/17135?days_to_view=365&active=1&finished=1"
        const val VIENTI = "/bg/export/7000034"
        const val TURNAUS = "/bg/event/900027"
        const val MAT = " 15 point match\n\n Game 1\n pelaaja : 0                    vastapelaaja32 : 0\n  1) 41: 24/23 13/9                  44: 24/20 24/20\n"
        const val TURNAUSSIVU = "<html><body><h2>Sample Marathon</h2><h3>Conditions of Contest</h3>" +
            "<h4>Game</h4>backgammon, 15 point matches.<table><caption>Brackets</caption><tr><th>Round 1<th>Winner" +
            "<tr><td><a href=/bg/user/17135>ekapelaaja</a><td rowspan=2>&nbsp;</table></body></html>"
    }
}
