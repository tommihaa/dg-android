package fi.tommi.dg.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.core.content.pm.PackageInfoCompat
import fi.tommi.dg.app.R

/**
 * Asennettu versio pienenä rivinä (Tommin päätökset 9.10.2026): laiteasetusten alalaidassa ja
 * Top Pagen arkistorivin alla. Testaaja ei nähnyt mistään, oliko päivitys jo tullut, ja etsi
 * versiota asetuksista. Luku tulee paketista eikä koodista, joten se on aina asennetun version.
 *
 * Rivi on linkki muutoslokiin (Tommin tilaus 29.11.2026, kuten Anti-Backgammonin otsikon
 * versio): alleviivaus kertoo että se avautuu, ks. [ChangesScreen].
 *
 * **Päivitysmerkki** (Tommin tilaus 10.12.2026, [isNew]): Cube reminderin purppura kehys
 * rivin ympärillä, kuusi pulssia ja sitten ohut pysyvä kehys, kunnes versiorivin napautus on
 * avannut Changesin (`VersionBadge`). Muoto ja animaatioasetuksen kunnioitus tulevat
 * [reminderAttention]ista. Kehys piirretään tekstin rajojen ulkopuolelle eikä asettelun
 * osaksi, joten rivi ei siirry kun merkki tulee tai lähtee.
 */
@Composable
internal fun AppVersionLine(
    modifier: Modifier = Modifier,
    onOpenChanges: (() -> Unit)? = null,
    isNew: Boolean = false,
) {
    val context = LocalContext.current
    val info = remember(context) {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0) }.getOrNull()
    } ?: return
    val ring = reminderAttention(isNew).ring
    val frame = if (isNew) {
        Modifier.drawBehind {
            val stroke = (1f + 2f * ring) * density
            val padX = 6.dp.toPx()
            val padY = 2.dp.toPx()
            drawRoundRect(
                color = DgBoard.Palette.CubeLaser,
                topLeft = Offset(-padX, -padY),
                size = Size(size.width + 2 * padX, size.height + 2 * padY),
                cornerRadius = CornerRadius(4.dp.toPx()),
                style = Stroke(width = stroke),
            )
        }
    } else {
        Modifier
    }
    Box(modifier) {
        Text(
            text = stringResource(
                R.string.settings_version,
                info.versionName.orEmpty(),
                PackageInfoCompat.getLongVersionCode(info),
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textDecoration = if (onOpenChanges != null) TextDecoration.Underline else null,
            modifier = frame.then(if (onOpenChanges != null) Modifier.clickable(onClick = onOpenChanges) else Modifier),
        )
    }
}
