package fi.tommi.dg.app.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import fi.tommi.dg.app.R

/**
 * Sanelu tekstikenttään laitteen omalla puheentunnistuksella (Tommin tilaus 24.12.2026).
 *
 * **Kuuntelu on laitteen palvelun eikä sovelluksen.** `ACTION_RECOGNIZE_SPEECH` avaa palvelun
 * oman ikkunan ja palauttaa pelkän tekstin, joten sovellus ei tarvitse `RECORD_AUDIO`-lupaa
 * eikä käsittele ääntä. `SpeechRecognizer` toimisi ilman ikkunaa mutta vaatisi luvan.
 *
 * **Kieltä ei aseteta**, joten tunnistus käyttää palvelun omaa kieliasetusta. Sovelluksen kieli
 * ei kelpaa oletukseksi, koska käyttöliittymä on aina englantia ja kommentin kieli on pelaajan.
 */
private fun dictationIntent(): Intent =
    Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)

/**
 * Saneltu pätkä luonnoksen perään. Tunnistus päättyy puhetaukoon, joten pitkä perustelu syntyy
 * monesta pätkästä, eikä mikään niistä saa korvata jo kirjoitettua. Tyhjä tulos ei muuta mitään.
 */
internal fun appendDictated(draft: String, spoken: String?): String {
    val addition = spoken?.trim().orEmpty()
    return when {
        addition.isEmpty() -> draft
        draft.isBlank() -> addition
        draft.last().isWhitespace() -> draft + addition
        else -> "$draft $addition"
    }
}

/**
 * Sanelun käynnistys. Arvo on `null`, kun laitteessa ei ole puheentunnistusta. Kutsuja jättää napin
 * silloin piirtämättä. Näkyvyys vaatii manifestin `queries`-lohkon (Android 11).
 *
 * [onSpoken] saa tunnistetun tekstin. Peruttu tai tyhjä sanelu ei kutsu sitä.
 */
@Composable
internal fun rememberDictation(onSpoken: (String) -> Unit): (() -> Unit)? {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.takeIf { it.isNotBlank() }
                ?.let(onSpoken)
        }
    }
    val available = remember(context) {
        dictationIntent().resolveActivity(context.packageManager) != null
    }
    if (!available) return null
    return {
        try {
            launcher.launch(dictationIntent())
        } catch (_: ActivityNotFoundException) {
            // Palvelu poistettiin ruudun ollessa auki. Kenttä toimii yhä näppäimistöllä.
        }
    }
}

/**
 * Kirjoituskentän `trailingIcon`: `Clear` ylhäällä ja mikrofoni sen alla (Tommin valinta mockupista
 * 30.12.2026). Arvo on `null`, kun kumpaakaan ei piirretä.
 *
 * **Clearin paikka varataan tyhjänäkin**, jotta mikrofoni ei hyppää alaspäin ensimmäisestä
 * sanasta. Tasaus on oikealle samasta syystä: keskitettynä leveämpi `Clear` siirsi mikrofonia 5 dp
 * vasemmalle (mitattu Pixel 8a:lla). Ilman puheentunnistusta varausta ei ole, ja `Clear` on yksin kuten ennen.
 *
 * [clearable] on `false` kentissä joissa `Clear`ia ei ole: foorumin kommentti ja ongelmaraportti.
 * [enabled] on `false` lähetyksen ajan. Silloin kenttää ei voi muokata puhumallakaan.
 */
@Composable
internal fun clearAndDictate(
    draft: String,
    enabled: Boolean = true,
    clearable: Boolean = true,
    onDraftChange: (String) -> Unit,
): (@Composable () -> Unit)? {
    val start = rememberDictation { spoken -> onDraftChange(appendDictated(draft, spoken)) }
    if (!enabled) return null
    val clear: (@Composable () -> Unit)? = if (clearable && draft.isNotEmpty()) {
        {
            TextButton(onClick = { onDraftChange("") }) {
                Text(stringResource(R.string.messages_reply_clear))
            }
        }
    } else {
        null
    }
    if (start == null) return clear
    return {
        Column(horizontalAlignment = Alignment.End) {
            if (clear != null) clear() else if (clearable) Spacer(Modifier.height(CLEAR_HEIGHT))
            DictateButton(start, MaterialTheme.colorScheme.primary)
        }
    }
}

/** `TextButton`in kosketuskorkeus, eli tila jonka `Clear` vie mikrofonin yläpuolelta. */
private val CLEAR_HEIGHT = 48.dp

/** Mikrofoni tekstikentän reunaan. Kutsuja antaa värin, koska laudan paneelilla on oma palettinsa. */
@Composable
internal fun DictateButton(onClick: () -> Unit, tint: Color) {
    IconButton(onClick = onClick) {
        Icon(
            painter = painterResource(R.drawable.ic_mic),
            contentDescription = stringResource(R.string.board_dictate),
            tint = tint,
        )
    }
}
