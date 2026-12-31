package fi.tommi.dg.app.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.math.ceil
import kotlin.random.Random

/**
 * Puun syy pinnan taustan päälle ja sisällön alle: vaakasuorat, hieman aaltoilevat
 * hiuslinjat (puulaudat 30.9.2026, ks. [DgBoard.Wood]).
 *
 * Kuvio lasketaan [seed]istä eikä arvota piirrossa, joten sama pinta näyttää samalta joka
 * ruudunpäivityksellä eikä syy värise. Null [color] ei piirrä mitään.
 *
 * **Syyt piirretään kerran kuvaksi** (Tommin tilaus 30.12.2026, `docs/UI.md` › *Laudan muisti
 * lautatyyleittäin*). Kaarevat viivat suoraan ruudulle vaativat näytönohjaimelta reunanpehmennyksen
 * apupinnat, jotka maksoivat 27–36 Mt, ja polut laskettiin uudestaan jokaisella piirrolla. Kuva
 * tehdään laitteella pinnan omassa koossa ja tiheydessä, joten viivat ovat yhtä teräviä kuin
 * ennen eikä sovelluksen mukana tule kuvatiedostoa. Kuva on pelkkä peittävyys, yksi tavu
 * pikseliä kohden, ja väri annetaan piirrossa.
 */
internal fun Modifier.woodGrain(color: Color?, seed: Int = 0): Modifier =
    if (color == null) this else this then WoodGrainElement(color, seed)

/**
 * Oma solmu eikä `drawWithCache`, koska jälkimmäisen välimuisti tyhjenee joka kerta kun kutsuja
 * koostetaan uudestaan. Lauta koostuu jokaisesta napautuksesta, ja kuva tehtäisiin silloin aina uusiksi.
 */
private data class WoodGrainElement(val color: Color, val seed: Int) : ModifierNodeElement<WoodGrainNode>() {
    override fun create() = WoodGrainNode(color, seed)

    override fun update(node: WoodGrainNode) = node.update(color, seed)

    override fun InspectorInfo.inspectableProperties() {
        name = "woodGrain"
        properties["color"] = color
        properties["seed"] = seed
    }
}

private class WoodGrainNode(private var color: Color, private var seed: Int) : Modifier.Node(), DrawModifierNode {

    private var picture: ImageBitmap? = null
    private var pictureSize: Size = Size.Unspecified
    private var pictureDensity: Float = 0f

    fun update(color: Color, seed: Int) {
        if (seed != this.seed) picture = null
        this.color = color
        this.seed = seed
        invalidateDraw()
    }

    override fun ContentDrawScope.draw() {
        if (size.width >= 1f && size.height >= 1f) {
            drawImage(pictureFor(this), colorFilter = ColorFilter.tint(color))
        }
        drawContent()
    }

    private fun pictureFor(scope: DrawScope): ImageBitmap {
        val ready = picture
        if (ready != null && pictureSize == scope.size && pictureDensity == scope.density) return ready
        return grainPicture(scope.size, scope, scope, seed).also {
            picture = it
            pictureSize = scope.size
            pictureDensity = scope.density
        }
    }

    override fun onDetach() {
        picture = null
    }
}

/** Syyt peittävyytenä läpinäkyvällä pohjalla. */
private fun grainPicture(size: Size, scope: DrawScope, density: Density, seed: Int): ImageBitmap {
    val picture = ImageBitmap(ceil(size.width).toInt(), ceil(size.height).toInt(), ImageBitmapConfig.Alpha8)
    CanvasDrawScope().draw(density, scope.layoutDirection, Canvas(picture), size) { grain(seed) }
    return picture
}

private fun DrawScope.grain(seed: Int) {
    val spacing = 5.dp.toPx()
    val lines = (size.height / spacing).toInt().coerceAtLeast(2)
    val stroke = Stroke(width = 0.8.dp.toPx())
    val random = Random(seed)
    repeat(lines) { i ->
        val y0 = (i + 0.2f + random.nextFloat() * 0.6f) * spacing
        val path = Path().apply { moveTo(0f, y0) }
        // Neljä kaarta leveyttä kohden, kukin oman korkeutensa verran sivuun.
        val segments = 4
        val step = size.width / segments
        var y = y0
        repeat(segments) { s ->
            val drift = (random.nextFloat() - 0.5f) * spacing * 0.8f
            val bend = (random.nextFloat() - 0.5f) * spacing * 1.2f
            val x = step * (s + 1)
            path.quadraticTo(x - step / 2, y + bend, x, y + drift)
            y += drift
        }
        drawPath(path, Color.Black, style = stroke)
    }
}
