package fi.tommi.dg.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.ZoneId

/**
 * Laitteen kuluva päivä tilana, joka vaihtuu keskiyöllä (30.12.2026).
 *
 * [SeenAt] jättää tämän päivän päivämäärän pois, joten vanhentunut päivä muuttaisi tekstin
 * merkityksen: eilisen `22:15` lukisi ruudulla kuin se olisi tältä päivältä. Päivä luetaan
 * uudelleen kahdesta syystä. Ajastin kattaa ruudun joka on auki keskiyöllä. Ruudun paluu
 * eteen kattaa laitteen joka nukkui sen yli, koska nukkuva laite ei kuluta ajastinta.
 */
@Composable
internal fun rememberToday(): LocalDate {
    var today by remember { mutableStateOf(LocalDate.now()) }
    LifecycleResumeEffect(Unit) {
        today = LocalDate.now()
        onPauseOrDispose { }
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(millisToMidnight(System.currentTimeMillis(), ZoneId.systemDefault()))
            today = LocalDate.now()
        }
    }
    return today
}

/**
 * Odotus seuraavaan keskiyöhön, vähintään sekunti. Alaraja on siltä varalta että ajastin
 * herää hiukan etuajassa: nollan odotus pyörisi silmukassa keskiyöhön asti.
 */
internal fun millisToMidnight(now: Long, zone: ZoneId): Long {
    val midnight = java.time.Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        .plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    return (midnight - now).coerceAtLeast(1_000L)
}
