package fi.tommi.dg.app.ui

import fi.tommi.dg.app.PageFetcher
import fi.tommi.dg.data.MarkBook
import fi.tommi.dg.domain.MatMatch
import fi.tommi.dg.domain.Match
import fi.tommi.dg.domain.MatchExport
import fi.tommi.dg.domain.SgfExport
import fi.tommi.dg.domain.sgfFileName
import fi.tommi.dg.net.DgResponse
import fi.tommi.dg.scrape.EventParser
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.ZoneId

/**
 * Päättyneen ottelun tiedosto jakoa varten, yhteinen profiilille ([PageViewModel]) ja
 * merkittyjen asemien ruudulle ([MarksViewModel]). Erotettu 30.12.2026 kun toinen
 * lähtöpaikka tuli: säännöt siitä mistä `.sgf` saa syntyä ovat yhdessä paikassa.
 */
class MatchExporter(
    private val pages: PageFetcher,
    private val marks: MarkBook,
    private val self: () -> String?,
    private val now: () -> Long = System::currentTimeMillis,
) {

    /**
     * Hakee tiedoston. [path] on profiilin rivin oma `Export`-linkki eikä koottu, ja
     * [match] sama rivi, josta tulee myös turnauslinkki. Haku ei kuluta jonoa.
     */
    suspend fun export(match: Match, path: String, format: ExportFormat): ExportUiState =
        when (val response = pages.fetch(path)) {
            is DgResponse.Ok ->
                MatchExport.read(match.id, response.html)
                    ?.let { ready(it, format, match.eventPath) }
                    ?: ExportUiState.NotAnExport
            else -> exportFailed(response)
        }

    /**
     * `.mat` sellaisenaan, tai `.sgf` kirjoitettuna siitä merkkeineen. Merkit luetaan
     * kannasta tässä eikä ruudulta, koska vienti on ainoa kohta jossa ottelun merkit ja
     * ottelun tiedosto kohtaavat. Päivä on viennin päivä eikä ottelun, koska tiedosto ei
     * kerro ottelun päivää.
     *
     * Muunnelma luetaan turnaussivulta (`/bg/event/<id>`, rivin oma linkki), koska `.mat`
     * ei kerro sitä. Double repeatista ei kirjoiteta `.sgf`:ää ([ExportUiState.DoubleRepeat]).
     * Haku ei kuluta jonoa. Ilman turnauslinkkiä (ystävyysottelu) tai ilman `Game`-ehtoa
     * ottelu on tavallinen Crawford-ottelu; turnaussivun hakuvirhe on viennin virhe eikä
     * arvaus, koska tiedosto kirjoitettaisiin silloin väärällä säännöllä.
     */
    private suspend fun ready(export: MatchExport, format: ExportFormat, eventPath: String?): ExportUiState {
        if (format == ExportFormat.MAT) return ExportUiState.Ready(export, export.fileName, export.text)
        val match = MatMatch.parse(export.text) ?: return ExportUiState.NotConvertible
        if (match.startsFromSetup) return ExportUiState.SetupPosition

        if (eventPath != null) {
            when (val response = pages.fetch(eventPath)) {
                is DgResponse.Ok ->
                    if (EventParser.parse(response.html)?.doubleRepeat == true) return ExportUiState.DoubleRepeat
                else -> return exportFailed(response)
            }
        }
        val ownMarks = marks.observeAll().first().filter { it.game.matchId == export.id }
        val date = Instant.ofEpochMilli(now()).atZone(ZoneId.systemDefault()).toLocalDate().toString()
        return ExportUiState.Ready(
            export,
            sgfFileName(export.id),
            SgfExport.write(match, ownMarks, self = self(), date = date),
        )
    }
}

/** Epäonnistunut haku viennin tilaksi. */
internal fun exportFailed(response: DgResponse): ExportUiState = when (response) {
    is DgResponse.Ok -> error("Onnistunut vastaus ei ole vika")
    is DgResponse.Offline -> ExportUiState.Failed(Failure.Offline)
    is DgResponse.ServerError -> ExportUiState.Failed(Failure.Server(response.code))
    DgResponse.Sleeping -> ExportUiState.Failed(Failure.Sleeping)
    DgResponse.AuthFailed -> ExportUiState.SessionExpired
}
