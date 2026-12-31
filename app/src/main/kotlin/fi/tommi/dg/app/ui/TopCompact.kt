package fi.tommi.dg.app.ui

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration

/**
 * Otteluluettelon tiivis asettelu matalalla vaakanäytöllä (Tommin tilaus ja valinta 29.12.2026:
 * *"ahtaassa vaakatilassa liian monta riviä"*). Pixel 8a:lla vaakana ruudulle ei mahtunut yhtään
 * kokonaista ottelua. Pystyasento ja tabletti pitävät väljän asettelun.
 *
 * [compact] tiivistää laitteen omat rivit yhdelle riville ja ottelun kahdelle. [switchInBar]
 * siirtää `Your turn` / `Tournaments` -valitsimen yläpalkkiin, ja se vaatii lisäksi leveyttä.
 *
 * **Pystyssä ottelut ovat ensin** ([matchesFirst], Tommin valinta 30.12.2026): laitteen omat
 * rivit ovat luettelon alla ja lajittelu on linkki `Refreshed`-rivillä. [pinnedFooter] pitää
 * laitteen rivit kiinni ruudun alareunassa. Matalassa ikkunassa ja suurella tekstillä ne ovat
 * luettelon lopussa, koska kiinteä osa söisi silloin ottelut (10.8.2026, `MatchList`).
 */
internal data class TopLayout(
    val compact: Boolean,
    val switchInBar: Boolean,
    val matchesFirst: Boolean = false,
    val pinnedFooter: Boolean = false,
)

/** Alle tämän korkuinen ikkuna on matala. Androidin oma compact height -raja, puhelin vaakana. */
private const val COMPACT_HEIGHT_DP = 480

/**
 * Leveys jolla otsikko, valitsin ja kolme nappia mahtuvat palkkiin oletuskoon tekstillä.
 * Suurempi teksti nostaa rajaa samassa suhteessa. Pixel 8a on vaakana 914 dp.
 */
private const val SWITCH_IN_BAR_WIDTH_DP = 800

/** Korkeus jolla kiinteä alaosa jättää luettelolle tilaa. Suurempi teksti nostaa rajaa. */
private const val PINNED_FOOTER_HEIGHT_DP = 600

internal fun topLayout(
    landscape: Boolean,
    widthDp: Int,
    heightDp: Int,
    fontScale: Float,
): TopLayout {
    val compact = landscape && heightDp < COMPACT_HEIGHT_DP
    val textScale = fontScale.coerceAtLeast(1f)
    return TopLayout(
        compact = compact,
        switchInBar = compact && widthDp >= SWITCH_IN_BAR_WIDTH_DP * textScale,
        matchesFirst = !landscape,
        pinnedFooter = !landscape && heightDp >= PINNED_FOOTER_HEIGHT_DP * textScale,
    )
}

@Composable
internal fun topLayout(): TopLayout = with(LocalConfiguration.current) {
    topLayout(
        landscape = orientation == Configuration.ORIENTATION_LANDSCAPE,
        widthDp = screenWidthDp,
        heightDp = screenHeightDp,
        fontScale = fontScale,
    )
}
