package fi.tommi.dg.app.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fi.tommi.dg.app.R
import fi.tommi.dg.app.session.DeviceSettingsGroup

/**
 * Yksi haettava laiteasetus: nimi jolla se on ruudulla, selite ja taittuva ryhmä.
 *
 * Luettelo on käsin eikä ruudulta luettu, koska kiinni olevan ryhmän sisältöä ei ole
 * koostettu. `SettingsSearchTest` vartioi, että jokainen `settings_*_toggle` on tässä, joten
 * uusi kytkin ei jää hausta pois hiljaa.
 */
internal data class SettingEntry(
    val group: DeviceSettingsGroup,
    @StringRes val label: Int,
    @StringRes val explain: Int? = null,
)

internal val SETTING_ENTRIES: List<SettingEntry> = listOf(
    SettingEntry(DeviceSettingsGroup.THEME, R.string.settings_theme),
    SettingEntry(DeviceSettingsGroup.THEME, R.string.settings_wood_sound_toggle, R.string.settings_wood_sound_explain),
    SettingEntry(DeviceSettingsGroup.THEME, R.string.settings_sound_dice),
    SettingEntry(DeviceSettingsGroup.THEME, R.string.settings_sound_checker),
    SettingEntry(DeviceSettingsGroup.THEME, R.string.settings_sound_cube),
    SettingEntry(DeviceSettingsGroup.THEME, R.string.settings_sound_miss),
    SettingEntry(DeviceSettingsGroup.THEME, R.string.settings_sound_match),
    SettingEntry(DeviceSettingsGroup.BOARD, R.string.settings_board_style),
    SettingEntry(DeviceSettingsGroup.BOARD, R.string.settings_board_shuffle_toggle, R.string.settings_board_shuffle_explain),
    SettingEntry(DeviceSettingsGroup.BOARD, R.string.settings_checkers_by_site_toggle, R.string.settings_checkers_by_site_explain),
    SettingEntry(DeviceSettingsGroup.BOARD, R.string.settings_dice_style),
    SettingEntry(DeviceSettingsGroup.BOARD, R.string.settings_score_style),
    SettingEntry(DeviceSettingsGroup.BOARD, R.string.settings_board_extras),
    SettingEntry(DeviceSettingsGroup.BOARD, R.string.settings_fewest_toggle, R.string.settings_fewest_explain),
    SettingEntry(DeviceSettingsGroup.BOARD, R.string.settings_board_extras_toggle, R.string.settings_board_extras_explain),
    SettingEntry(DeviceSettingsGroup.BOARD, R.string.settings_roll_dice_toggle, R.string.settings_roll_dice_explain),
    SettingEntry(DeviceSettingsGroup.BOARD, R.string.settings_double_toggle, R.string.settings_double_explain),
    SettingEntry(DeviceSettingsGroup.BOARD, R.string.settings_submit_move_toggle, R.string.settings_submit_move_explain),
    SettingEntry(DeviceSettingsGroup.BOARD, R.string.settings_swap_dice_toggle, R.string.settings_swap_dice_explain),
    SettingEntry(DeviceSettingsGroup.BOARD, R.string.settings_skip_game_toggle, R.string.settings_skip_game_explain),
    SettingEntry(DeviceSettingsGroup.BOARD, R.string.settings_handedness, R.string.settings_left_handed_explain),
    SettingEntry(DeviceSettingsGroup.PLAYING, R.string.settings_forced_steps_toggle, R.string.settings_forced_steps_explain),
    SettingEntry(DeviceSettingsGroup.PLAYING, R.string.settings_greedy_bearoff_toggle, R.string.settings_greedy_bearoff_explain),
    SettingEntry(DeviceSettingsGroup.PLAYING, R.string.settings_move_arrows_toggle, R.string.settings_move_arrows_explain),
    SettingEntry(DeviceSettingsGroup.PLAYING, R.string.settings_opponent_arrows_toggle, R.string.settings_opponent_arrows_explain),
    SettingEntry(DeviceSettingsGroup.PLAYING, R.string.settings_point_press_toggle, R.string.settings_point_press_explain),
    SettingEntry(DeviceSettingsGroup.PLAYING, R.string.settings_dice_submit_toggle, R.string.settings_dice_submit_explain),
    SettingEntry(DeviceSettingsGroup.PLAYING, R.string.settings_dice_swap_toggle, R.string.settings_dice_swap_explain),
    SettingEntry(DeviceSettingsGroup.PLAYING, R.string.settings_higher_die_first_toggle, R.string.settings_higher_die_first_explain),
    SettingEntry(DeviceSettingsGroup.PLAYING, R.string.settings_dice_roll_toggle, R.string.settings_dice_roll_explain),
    SettingEntry(DeviceSettingsGroup.PLAYING, R.string.settings_next_on_dice_toggle, R.string.settings_next_on_dice_explain),
    SettingEntry(DeviceSettingsGroup.PLAYING, R.string.settings_confirm_beaver_toggle, R.string.settings_confirm_beaver_explain),
    SettingEntry(DeviceSettingsGroup.LISTS, R.string.settings_wallpaper, R.string.settings_wallpaper_explain),
    SettingEntry(DeviceSettingsGroup.LISTS, R.string.settings_rarity_toggle, R.string.settings_rarity_explain),
    SettingEntry(DeviceSettingsGroup.LISTS, R.string.settings_gestures_toggle, R.string.settings_gestures_explain),
    SettingEntry(DeviceSettingsGroup.LISTS, R.string.settings_gesture_pull),
    SettingEntry(DeviceSettingsGroup.LISTS, R.string.settings_gesture_swipe),
    SettingEntry(DeviceSettingsGroup.LISTS, R.string.settings_gesture_tap_top),
    SettingEntry(DeviceSettingsGroup.LISTS, R.string.settings_gesture_hold),
    SettingEntry(DeviceSettingsGroup.LISTS, R.string.settings_gesture_buzz),
    SettingEntry(DeviceSettingsGroup.LISTS, R.string.settings_busy_style),
    SettingEntry(DeviceSettingsGroup.LISTS, R.string.settings_busy_deco_toggle, R.string.settings_busy_deco_explain),
    SettingEntry(DeviceSettingsGroup.DEVICE, R.string.settings_portrait_lock_toggle, R.string.settings_portrait_lock_explain),
    SettingEntry(DeviceSettingsGroup.DEVICE, R.string.settings_board_rotates_toggle, R.string.settings_board_rotates_explain),
    SettingEntry(DeviceSettingsGroup.DEVICE, R.string.settings_full_screen_toggle, R.string.settings_full_screen_explain),
    SettingEntry(DeviceSettingsGroup.DEVICE, R.string.settings_app_lock_toggle, R.string.settings_app_lock_explain),
)

/** Asetus haettavana tekstinä. [group] on ryhmän nimi ruudulla. */
internal data class SettingHit(
    val target: DeviceSettingsGroup,
    val group: String,
    val label: String,
    val explain: String,
)

/**
 * Osuu kun jokainen hakusana löytyy nimestä, selitteestä tai ryhmän nimestä, sama sääntö kuin
 * Infon haussa ([searchInfo]). Nimestä osuneet ensin, koska selitteet mainitsevat toisiaan.
 */
internal fun searchSettings(query: String, entries: List<SettingHit>): List<SettingHit> {
    val words = queryWords(query)
    if (words.isEmpty()) return emptyList()
    return entries
        .filter { hit -> words.all { word -> listOf(hit.label, hit.explain, hit.group).any { it.contains(word, ignoreCase = true) } } }
        .sortedByDescending { hit -> words.count { hit.label.contains(it, ignoreCase = true) } }
}

@StringRes
internal fun groupLabel(group: DeviceSettingsGroup): Int = when (group) {
    DeviceSettingsGroup.THEME -> R.string.settings_theme
    DeviceSettingsGroup.BOARD -> R.string.settings_fold_board
    DeviceSettingsGroup.PLAYING -> R.string.settings_fold_playing
    DeviceSettingsGroup.LISTS -> R.string.settings_fold_lists
    DeviceSettingsGroup.DEVICE -> R.string.settings_fold_device
}

/**
 * Asetus johon haku vie. [jump] kasvaa joka napautuksesta, jotta saman osuman toinen napautus
 * vierittää uudestaan.
 */
internal data class SettingTarget(val group: DeviceSettingsGroup, val label: String, val jump: Int)

internal val LocalSettingTarget = compositionLocalOf<SettingTarget?> { null }

/**
 * Missä ryhmässä asetus piirretään. Nimi ei yksin riitä kohteeksi: `Dice` on sekä äänen ruutu
 * Theme-ryhmässä että noppien esitys Board-ryhmässä.
 */
internal val LocalSettingGroup = compositionLocalOf<DeviceSettingsGroup?> { null }

/** Haun kohde jos se on tämä asetus, muuten null. */
@Composable
private fun settingTarget(label: String): SettingTarget? {
    val group = LocalSettingGroup.current
    return LocalSettingTarget.current?.takeIf { it.label == label && it.group == group }
}

/** Onko tämä niminen asetus haun kohde. Kohteen nimi korostetaan, jotta se löytyy silmällä. */
@Composable
internal fun isSettingTarget(label: String): Boolean = settingTarget(label) != null

/**
 * Vierittää asetuksen näkyviin kun se on haun kohde. Kiinni ollut ryhmä koostetaan vasta
 * napautuksen jälkeen, joten pyyntö lähtee asetuksesta itsestään eikä hausta: se on silloin
 * varmasti olemassa. Kaksi ruutua odotetaan, jotta sijoittelu on valmis.
 */
internal fun Modifier.settingAnchor(label: String): Modifier = composed {
    val target = settingTarget(label) ?: return@composed this
    val requester = remember { BringIntoViewRequester() }
    LaunchedEffect(target) {
        withFrameNanos { }
        withFrameNanos { }
        requester.bringIntoView()
    }
    bringIntoViewRequester(requester)
}

@Composable
internal fun SettingsSearchField(query: String, onQueryChange: (String) -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        label = { Text(stringResource(R.string.settings_search_label)) },
        trailingIcon = if (query.isEmpty()) null else {
            { TextButton(onClick = { onQueryChange("") }) { Text(stringResource(R.string.info_search_clear)) } }
        },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
    )
}

@Composable
internal fun SettingsSearchResults(query: String, onPick: (SettingHit) -> Unit) {
    val entries = SETTING_ENTRIES.map { entry ->
        SettingHit(
            target = entry.group,
            group = stringResource(groupLabel(entry.group)),
            label = stringResource(entry.label),
            explain = entry.explain?.let { stringResource(it) }.orEmpty(),
        )
    }
    val hits = searchSettings(query, entries)
    if (hits.isEmpty()) {
        Text(
            text = stringResource(R.string.settings_search_empty, query.trim()),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(16.dp),
        )
        return
    }
    hits.forEach { hit ->
        Column(
            modifier = Modifier.fillMaxWidth().clickable { onPick(hit) }.padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Text(text = hit.label, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = hit.group,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            if (hit.explain.isNotEmpty()) {
                Text(
                    text = hit.explain,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        HorizontalDivider()
    }
}
