package fi.tommi.dg.app.ui

import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlin.math.atan2
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.min

/**
 * Sydänkäyrä odotuksen ilmaisimena: yhdeksäs ja kymmenes `BusyStyle` (Tommin valinta
 * 8.12.2026 näytesivulta *Sydänkäyrä ja tuulikellot*, toteutettu 10.12.2026). Kaavat ja
 * mittasuhteet ovat näytesivun, jotta laitteella näkyy se mikä valittiin.
 *
 * - [BusyHeartTrace] on ehdokas B: kärki pysyy 80 prosentissa leveydestä ja käyrä valuu
 *   vasemmalle, häntä haalistuu.
 * - [BusyHeartSnake] on ehdokas E: käärmeen pää piirtää käyrää ja ruumis on käyrän jälki,
 *   kiilan kahdella värillä ja [BusyOuroboros]in päällä.
 *
 * **Pysähtynyt kuva on kokonainen lyönti eikä suora viiva** (ASETUKSET.md, 8.12.2026), koska
 * suora viiva luetaan sydämen pysähdykseksi. Kun laitteen animaatiot ovat pois, vaihe on
 * kiinteä kuten [BusyLaurel]illa.
 */
@Composable
internal fun BusyHeartTrace(modifier: Modifier, line: Color, tip: Color) {
    val vaihe = rememberHeartPhase("heartTrace")
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.requiredSize(BUSY_HEART_W, BUSY_HEART_H)) {
            val w = size.width
            val h = size.height
            val per = w / 2f
            val mid = h * 0.6f
            val amp = h * 0.42f
            val hx = w * 0.8f
            val still = vaihe == null
            val off = vaihe ?: 0.35f
            val n = HEART_POINTS
            var prev = Offset(0f, mid - amp * ecg(frac((0f - hx) / per + off)))
            for (i in 1..n) {
                val x = hx * i / n
                val p = Offset(x, mid - amp * ecg(frac((x - hx) / per + off)))
                val f = i / n.toFloat()
                val alpha = if (still) 1f else min(1f, f * 1.6f)
                // 0,07 → 0,04 ensimmäisen laiteajon jälkeen 10.12.2026: QRS-piikki on noin puolen
                // dp:n levyinen, ja paksu viiva teki siitä pylvään.
                drawLine(line.copy(alpha = alpha), prev, p, strokeWidth = h * 0.04f, cap = StrokeCap.Round)
                prev = p
            }
            if (!still) {
                drawCircle(line.copy(alpha = 0.35f), radius = h * 0.10f, center = prev)
                drawCircle(tip, radius = h * 0.055f, center = prev)
            }
        }
    }
}

@Composable
internal fun BusyHeartSnake(modifier: Modifier, even: Color, odd: Color, outline: Color, eye: Color) {
    val vaihe = rememberHeartPhase("heartSnake")
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.requiredSize(BUSY_HEART_W, BUSY_HEART_H)) {
            val w = size.width
            val h = size.height
            val per = w / 2.2f
            val mid = h * 0.62f
            val amp = h * 0.40f
            val hx = w * 0.78f
            val len = w * 0.7f
            val off = vaihe ?: 0.42f
            val n = HEART_POINTS
            val pts = List(n + 1) { i ->
                val x = hx - len + len * i / n
                Offset(x, mid - amp * ecg(frac((x - hx) / per + off)))
            }
            for (i in 1..n) {
                val u = i / n.toFloat()
                val col = if (u < 0.5f) lerp(even, odd, u * 2f) else lerp(odd, even, (u - 0.5f) * 2f)
                // Näytesivun mittasuhteet. Paksumpi ruumis (0,035 + 0,095) kokeiltiin laitteella
                // 10.12.2026, ja se teki piikistä tumman möykyn.
                val sw = h * (0.025f + 0.075f * u)
                drawLine(col, pts[i - 1], pts[i], strokeWidth = sw, cap = StrokeCap.Round)
                if (i % 14 == 7 && u > 0.15f) drawCircle(outline, radius = sw * 0.18f, center = pts[i])
            }
            val head = pts[n]
            val back = pts[n - 2]
            val suunta = Math.toDegrees(atan2((head.y - back.y).toDouble(), (head.x - back.x).toDouble())).toFloat()
            snakeHead(head, suunta + 90f, h * 0.15f, even, outline, eye)
        }
    }
}

/** Pää kuten [BusyOuroboros]issa: kallo kolmella kaarella, tummat silmät ja vaalea kiilto. */
private fun DrawScope.snakeHead(at: Offset, degrees: Float, hs: Float, fill: Color, outline: Color, eye: Color) {
    rotate(degrees = degrees, pivot = at) {
        translate(left = at.x, top = at.y) {
            val skull = Path().apply {
                moveTo(-hs * 0.55f, -hs * 0.2f)
                quadraticTo(0f, -hs * 1.05f, hs * 0.55f, -hs * 0.2f)
                quadraticTo(hs * 0.3f, hs * 0.6f, 0f, hs * 0.75f)
                quadraticTo(-hs * 0.3f, hs * 0.6f, -hs * 0.55f, -hs * 0.2f)
                close()
            }
            drawPath(skull, fill)
            val eyes = listOf(Offset(-hs * 0.25f, -hs * 0.25f), Offset(hs * 0.25f, -hs * 0.25f))
            eyes.forEach { drawCircle(outline, radius = hs * 0.11f, center = it) }
            eyes.forEach { drawCircle(eye, radius = hs * 0.05f, center = it) }
        }
    }
}

/**
 * Lyöntien määrä alusta, tai null kun laitteen animaatiot ovat pois. Tahti on näytesivun
 * oletus 60 lyöntiä minuutissa, eli yksi lyönti sekunnissa.
 */
@Composable
private fun rememberHeartPhase(label: String): Float? {
    val context = LocalContext.current
    val liikkuu = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    }
    val q by rememberPhase(label, HEART_BEAT_MS)
    return if (liikkuu) q else null
}

/**
 * Yksi lyönti vaiheessa 0..1: P-aalto, QRS-kompleksi ja T-aalto gaussisina kumpuina, sama
 * kaava kuin näytesivulla. Huippu on 1,0 kohdassa 0,39.
 */
internal fun ecg(p: Float): Float {
    fun g(x: Float, m: Float, s: Float): Float {
        val d = (x - m) / s
        return exp(-(d * d))
    }
    return 0.12f * g(p, 0.18f, 0.035f) - 0.10f * g(p, 0.355f, 0.012f) + 1.0f * g(p, 0.39f, 0.013f) -
        0.28f * g(p, 0.425f, 0.014f) + 0.30f * g(p, 0.62f, 0.05f)
}

private fun frac(x: Float) = x - floor(x)

/** Pisteitä käyrällä; QRS on kapea, joten tiheys ratkaisee piikin terävyyden. */
private const val HEART_POINTS = 160

private const val HEART_BEAT_MS = 1000

/** Sama leveä ja matala mitta kuin ääretön-käärmeellä; näytesivun ruutu oli samaa muotoa. */
private val BUSY_HEART_W = 84.dp
private val BUSY_HEART_H = 48.dp
