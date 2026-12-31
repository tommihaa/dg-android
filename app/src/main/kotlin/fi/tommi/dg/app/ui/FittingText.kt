package fi.tommi.dg.app.ui

import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit

/**
 * Yhden rivin teksti joka pienenee mahtuakseen ja katkeaa vasta sitten kolmeen pisteeseen.
 *
 * Kapein tuettu näyttö on 320 dp, ja siellä otsikko *Matches* katkesi kesken sanan toiselle
 * riville ja välilehti lyheni muotoon *Top P…* (laiteajo 30.12.2026). Halvin puhelin on
 * sovelluksen mitta (`docs/ARVOT.md`, kahdeksas arvo), joten sana mahtuu siellä kokonaan.
 */
@Composable
internal fun FittingText(
    text: String,
    minSize: TextUnit,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = LocalContentColor.current,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = style.copy(color = color),
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        autoSize = TextAutoSize.StepBased(minFontSize = minSize, maxFontSize = style.fontSize),
    )
}
