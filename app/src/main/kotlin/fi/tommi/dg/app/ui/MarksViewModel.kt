package fi.tommi.dg.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import fi.tommi.dg.app.PageFetcher
import fi.tommi.dg.data.MarkBook
import fi.tommi.dg.domain.MatchId
import fi.tommi.dg.net.DgResponse
import fi.tommi.dg.scrape.DgPages
import fi.tommi.dg.scrape.ProfileParser
import fi.tommi.dg.scrape.TopPageParser
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Mitä yhden ottelun `Share .sgf` tekee juuri nyt. Yksi kerrallaan, joten ottelu on mukana. */
data class MarkShare(val matchId: MatchId, val state: ExportUiState)

/**
 * `Share .sgf` merkittyjen asemien ruudulta (30.12.2026).
 *
 * **Osoitetta ei koota.** Merkki tuntee vain ottelun numeron, joten ottelu etsitään oman
 * profiilin taulukoista ja tiedosto haetaan sen rivin omasta `Export`-linkistä. Samalta riviltä
 * tulee turnauslinkki, jota ilman double repeat jäisi tunnistamatta ([MatchExporter]).
 *
 * Ensin haetaan profiilin oma linkki sellaisenaan (30 päivää) ja vasta tarvittaessa vuosi:
 * tavallinen tapaus on juuri päättynyt ottelu, ja vuoden sivulla on satoja rivejä. Käynnissä
 * olevat ovat kummassakin kokonaan, joten keskeneräinen ottelu selviää ensimmäisestä hausta.
 * Haut eivät kuluta jonoa.
 */
class MarksViewModel(
    private val pages: PageFetcher,
    marks: MarkBook,
    self: () -> String?,
    /** Oman profiilin polku Top Pagelta, tai null kun luetteloa ei ole luettu. */
    private val ownProfilePath: () -> String?,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    now: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    private val exporter = MatchExporter(pages, marks, self, now)

    private val _share = MutableStateFlow<MarkShare?>(null)
    val share: StateFlow<MarkShare?> = _share.asStateFlow()

    fun share(matchId: MatchId) {
        if (_share.value?.state is ExportUiState.Fetching) return
        _share.value = MarkShare(matchId, ExportUiState.Fetching)
        viewModelScope.launch {
            _share.value = MarkShare(matchId, withContext(io) { fetch(matchId) })
        }
    }

    /** Jakovalikko on avattu, joten tiedostoa ei tarjota toista kertaa ruudun piirtyessä. */
    fun shareConsumed() {
        if (_share.value?.state is ExportUiState.Ready) _share.value = null
    }

    private suspend fun fetch(matchId: MatchId): ExportUiState {
        val path = ownProfilePath() ?: when (val top = pages.fetch(DgPages.TOP_PATH)) {
            is DgResponse.Ok -> TopPageParser.parse(top.html)?.user?.profilePath ?: return ExportUiState.NotListed
            else -> return exportFailed(top)
        }
        for (wanted in listOf(path, FinishedDays.withDays(path, YEAR_DAYS)).distinct()) {
            val profile = when (val response = pages.fetch(wanted)) {
                is DgResponse.Ok -> ProfileParser.parse(response.html) ?: return ExportUiState.NotListed
                else -> return exportFailed(response)
            }
            profile.finishedMatches.firstOrNull { it.id == matchId }?.let { row ->
                val export = row.exportPath ?: return ExportUiState.NotAnExport
                return exporter.export(row, export, ExportFormat.SGF)
            }
            if (profile.activeMatches.any { it.id == matchId }) return ExportUiState.NotFinished
        }
        return ExportUiState.NotListed
    }

    class Factory(
        private val pages: PageFetcher,
        private val marks: MarkBook,
        private val self: () -> String?,
        private val ownProfilePath: () -> String?,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            MarksViewModel(pages, marks, self, ownProfilePath) as T
    }

    private companion object {
        const val YEAR_DAYS = 365
    }
}
