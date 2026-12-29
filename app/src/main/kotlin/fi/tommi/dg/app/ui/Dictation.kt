package fi.tommi.dg.app.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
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

/** Mikrofoni tekstikentän reunaan: merkin kommentti ja muistutus. */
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
