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
 */
internal data class TopLayout(val compact: Boolean, val switchInBar: Boolean)

/** Alle tämän korkuinen ikkuna on matala. Androidin oma compact height -raja, puhelin vaakana. */
private const val COMPACT_HEIGHT_DP = 480

/**
 * Leveys jolla otsikko, valitsin ja kolme nappia mahtuvat palkkiin oletuskoon tekstillä.
 * Suurempi teksti nostaa rajaa samassa suhteessa. Pixel 8a on vaakana 914 dp.
 */
private const val SWITCH_IN_BAR_WIDTH_DP = 800

internal fun topLayout(
    landscape: Boolean,
    widthDp: Int,
    heightDp: Int,
    fontScale: Float,
): TopLayout {
    val compact = landscape && heightDp < COMPACT_HEIGHT_DP
    return TopLayout(
        compact = compact,
        switchInBar = compact && widthDp >= SWITCH_IN_BAR_WIDTH_DP * fontScale.coerceAtLeast(1f),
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
