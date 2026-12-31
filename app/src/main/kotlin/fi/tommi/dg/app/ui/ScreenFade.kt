package fi.tommi.dg.app.ui

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable

/** Häivytyksen kesto. Lyhyempi kuin navigoinnin oletus 700 ms, koska vanha ruutu poistuu heti. */
private const val SCREEN_FADE_MILLIS = 250

/**
 * Pinnan peittävyys alussa. Täysi peitto näytti tyhjää ruutua noin 0,17 sekuntia, koska
 * laudan ensimmäinen koostaminen pysäytti häivytyksen heti alkuunsa (nauha Pixel 8a:lta
 * 30.12.2026). Puolikas näyttää uuden ruudun ensimmäisestä kehyksestä alkaen.
 */
private const val SCREEN_FADE_START = 0.5f

/**
 * Häviääkö pinta seuraavan ruudun päältä. Sovelluksen ensimmäinen ruutu ei häivy, koska
 * käynnistysruudulla on oma häivytyksensä. Pyyhkäisy välilehdeltä toiselle on jo liukuma.
 */
internal class ScreenFadeGate {
    private var started = false

    fun fades(slides: Boolean): Boolean = (started && !slides).also { started = true }
}

/**
 * Navigoinnin kohde joka ilmestyy häivytyksellä ilman välikuvia (Tommin tilaus 30.12.2026).
 *
 * Uusi ruutu piirretään heti kokonaan. Sen päältä haalistuu taustan värinen pinta. Navigoinnin
 * oma ristihäivytys muutti kahden ruudun läpikuultavuutta. Läpikuultava ruutu piirretään ensin
 * omaan koko ruudun välikuvaansa. Ne jäivät näytönohjaimen välimuistiin
 * (`docs/UI.md` › *Laudan muisti lautatyyleittäin*). Yksivärinen pinta ei tarvitse välikuvaa.
 *
 * **Häivytys kuuluu uuteen ruutuun eikä navigoinnin tilaan.** Ensimmäinen versio seurasi nykyistä
 * reittiä, joka vaihtuu ennen kuin NavHost vaihtaa sisällön: paluussa laudalta vanha lauta
 * himmeni, kirkastui ja vaihtui vasta sitten (sama nauhasarja).
 */
internal fun NavGraphBuilder.fadingComposable(
    route: String,
    gate: ScreenFadeGate,
    slides: () -> Boolean,
    arguments: List<NamedNavArgument> = emptyList(),
    content: @Composable AnimatedContentScope.(NavBackStackEntry) -> Unit,
) = composable(route = route, arguments = arguments) { entry ->
    val cover = remember { Animatable(if (gate.fades(slides())) SCREEN_FADE_START else 0f) }
    val color = MaterialTheme.colorScheme.background
    LaunchedEffect(cover) {
        if (cover.value > 0f) cover.animateTo(0f, tween(SCREEN_FADE_MILLIS))
    }
    Box(
        modifier = Modifier.fillMaxSize().drawWithContent {
            drawContent()
            val alpha = cover.value
            if (alpha > 0f) drawRect(color, alpha = alpha)
        },
        propagateMinConstraints = true,
    ) { content(entry) }
}
