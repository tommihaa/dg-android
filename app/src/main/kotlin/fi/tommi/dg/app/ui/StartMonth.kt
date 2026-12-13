package fi.tommi.dg.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.em
import fi.tommi.dg.app.session.TournamentStartStore
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Alkamiskuukausi lyhyenä, `Dec 2025` (Tommin toive 2.12.2026). Sama englanti kuin
 * [SeenAt]illa, koska käyttöliittymä on pelkkää englantia.
 */
internal object StartMonth {
    private val FORMAT = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH)
    private val SITE_MONTH = Regex("""^(\d{4})-(\d{2})""")

    /** Tournament Hallin `Start Date` (`2026-08-26 14:12:04`) kuukaudeksi, tai null. */
    fun fromSite(text: String?): String? {
        val match = text?.trim()?.let(SITE_MONTH::find) ?: return null
        val (year, month) = match.destructured
        return runCatching { YearMonth.of(year.toInt(), month.toInt()).format(FORMAT) }.getOrNull()
    }
}

/** Turnausten alkamisajat Tournament Hallista, ks. [TournamentStartStore]. */
internal val LocalTournamentStarts = staticCompositionLocalOf { TournamentStartStore.NONE }

/**
 * Nimi ja kuukausi samalla rivillä, kuukausi himmeämpänä nimen perässä (Tommin valinta
 * 2.12.2026, vaihtoehto *B: nimen perään*). Nimen väri tulee tekstin omasta väristä, joten
 * rarity-väri säilyy, ja kuukausi saa oman värinsä ja pienemmän koon spanina.
 */
@Composable
internal fun nameWithMonth(name: String, month: String?): AnnotatedString {
    if (month == null) return AnnotatedString(name)
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    return buildAnnotatedString {
        append(name)
        append("  ")
        withStyle(SpanStyle(color = muted, fontWeight = FontWeight.Normal, fontSize = 0.8.em)) {
            append(month)
        }
    }
}
