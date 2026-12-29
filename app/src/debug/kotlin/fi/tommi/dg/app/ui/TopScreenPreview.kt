package fi.tommi.dg.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import fi.tommi.dg.app.session.AppTheme
import fi.tommi.dg.domain.Match
import fi.tommi.dg.domain.MatchId
import fi.tommi.dg.domain.PlayerRef
import fi.tommi.dg.domain.TopPage

/**
 * Otteluluettelo keksityillä otteluilla, vain debug-paketissa (29.12.2026). Näkymä todennetaan
 * laitteella silloin kun pelattavia otteluita ei ole, eikä ajo hae mitään DailyGammonista eikä
 * kirjoita kantaan. Käynnistys: `docs/TESTAUS.md` › Luettelo keksityillä otteluilla.
 */
@Preview(widthDp = 914, heightDp = 411)
@Composable
fun TopScreenPreview() = SampleTopScreen(AppTheme.PLAIN, userName = "sample")

/** Pitkä oma nimi, joka vie yläpalkin tilan ajalta ja valitsimelta. */
@Preview(widthDp = 914, heightDp = 411)
@Composable
fun TopScreenLongNamePreview() = SampleTopScreen(AppTheme.PLAIN, userName = "a_long_player_name")

@Composable
private fun SampleTopScreen(theme: AppTheme, userName: String) {
    var segment by remember { mutableStateOf(MatchesSegment.YourTurn) }
    DgTheme(theme) {
        Surface {
            Column {
                DgTabRow(selected = DgTab.Matches, onSelect = {})
                TopScreen(
                    state = TopUiState.Loaded(
                        page = TopPage(
                            user = PlayerRef(userName, "1", "/bg/user/1"),
                            messageQueuePath = null,
                            matches = SAMPLE_MATCHES,
                            activeTournamentsPath = SAMPLE_TOURNAMENTS,
                        ),
                        readAtEpochMillis = 1_798_505_400_000,
                    ),
                    onSignIn = { _, _ -> },
                    onRefresh = {},
                    onOpenSettings = {},
                    onOpenMatch = {},
                    onOpenMessages = {},
                    onOpenPage = {},
                    markCount = 6,
                    onOpenChanges = {},
                    lastTournamentCount = OwnTournamentCount(path = SAMPLE_TOURNAMENTS, count = 38),
                    segment = segment,
                    onSelectSegment = { segment = it },
                    archiveEdge = ArchiveEdgeState.Reaches(
                        storedAtEpochMillis = 1_798_419_000_000,
                        fromEpochMillis = 1_788_220_800_000,
                    ),
                    modifier = Modifier.consumeWindowInsets(tabRowInsets()),
                )
            }
        }
    }
}

private const val SAMPLE_TOURNAMENTS = "/bg/sample/tournaments"

private fun sample(
    id: Int, event: String, opponent: String, grace: String, pool: String, round: String?, length: Int,
) = Match(
    id = MatchId("$id"),
    eventName = event,
    eventId = "$id",
    opponent = PlayerRef(opponent, "$id", "/bg/user/$id"),
    myTurn = true,
    round = round,
    matchLength = length,
    graceText = grace,
    timePoolText = pool,
    playPath = "/bg/move/$id/1",
    reviewPath = "/bg/game/$id/0/list",
)

private val SAMPLE_MATCHES = listOf(
    sample(1, "Sample Marathon", "opponent_one", "2 days", "118 hours", "3/5", 7),
    sample(2, "Sample League 2026 - A vs B - Division 1", "a_rather_long_opponent_name", "0", "3 hours", "-", 11),
    sample(3, "Sample Sprint", "opponent_three", "1 day", "64 hours", "1/6", 1),
    sample(4, "Sample Cup", "opponent_four", "4 days", "130 hours", "4/7", 9),
    sample(5, "Sample Ladder", "opponent_five", "3 days", "90 hours", "2/4", 5),
)
