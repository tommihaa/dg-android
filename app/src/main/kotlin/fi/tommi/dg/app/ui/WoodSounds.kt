package fi.tommi.dg.app.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.view.accessibility.AccessibilityManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import fi.tommi.dg.app.R
import fi.tommi.dg.app.session.BoardStyle
import fi.tommi.dg.app.session.MatchSound
import fi.tommi.dg.app.session.SharedPrefsAppTheme
import fi.tommi.dg.domain.BoardState

/**
 * Kolahdus puuhun (Tommin tilaus 4.10.2026: *"äänet ovat mukana kun nopat kolahtaa puuhun"*).
 * Kolme tapahtumaa Tommin valinnan mukaan: nopan laskeutuminen, nappulan siirto ja kuution
 * tuplaus. Neljäs on ohi-napautus pisteeseen jolta ei voi siirtää (6.10.2026), ja se soi vain
 * painalluskytkimen ollessa päällä. Viides on gongi kun `Next` tuo seuraavan ottelun ruudulle
 * (10.10.2026, Tommin valinta: *"kung-fu-ottelun tunnelmaa luova gongi"*). Äänet on syntetisoitu (`tyokalut/puuaanet.py`), joten
 * lisenssiä ei ole. Poikkeus 10.12.2026 alkaen: ottelun ääneksi voi valita myös
 * vapaan äänityksen, esimerkiksi tuulikellon ([MatchSound], `tyokalut/aanitykset.md`).
 * **Nopat ja nappula ovat 10.12.2026 alkaen oikeita äänityksiä ja seuraavat lautaa**
 * ([boardSoundRes]): Freesoundin CC0-äänityksiä, otteet `tyokalut/lautaotteet.py`.
 *
 * **Ääni on poikkeus äänettömyyslinjaan** (kaanoni 4.10.2026, laajennettu 6.10.2026,
 * `docs/AVOIMET.md`) ja siksi sen rajat ovat tässä yhdessä paikassa: soi vain kun kutsuja antaa
 * luvan (kytkin `Game sounds`, oletus pois, mikä tahansa teema), laitteen äänetön tai
 * värinätila voittaa, ja TalkBackin ollessa päällä ääni vaikenee, jotta se ei peitä puhetta.
 */
enum class WoodSound(val res: Int) {
    /** Oletus; lauta valitsee oman äänensä ([boardSoundRes]). */
    DICE(R.raw.dice_backgammon_a),
    CHECKER(R.raw.checker_wood),
    CUBE(R.raw.wood_cube),
    MISS(R.raw.wood_miss),
    MATCH(R.raw.match_gong),
}

/**
 * Noppien ja nappulan ääni laudan mukaan (Tommin valinnat 10.12.2026 näytesivulta *Laudan
 * äänet*, `docs/ASETUKSET.md`). Hyviksi merkityt: variantti, Deco, Maple, nahkalauta ja Puu A.
 * Merkitsemättömät jakavat hyväksytyt: Walnut ja Olive saavat Puu A:n nopat ja Maplen nappulan,
 * X-22 ja sivustouskollinen Maplen molemmat. Muut äänet eivät riipu laudasta.
 */
internal fun boardSoundRes(sound: WoodSound, board: BoardStyle): Int = when (sound) {
    WoodSound.DICE -> when (board) {
        BoardStyle.MONTE_CARLO_VARIANT -> R.raw.dice_soft_tray
        BoardStyle.DECO -> R.raw.dice_felt_pour
        BoardStyle.OAK_LEATHER -> R.raw.dice_leather_cup
        BoardStyle.WALNUT, BoardStyle.OLIVE -> R.raw.dice_backgammon_b
        BoardStyle.SITE, BoardStyle.X22, BoardStyle.MAPLE -> R.raw.dice_backgammon_a
    }
    WoodSound.CHECKER -> when (board) {
        BoardStyle.MONTE_CARLO_VARIANT -> R.raw.checker_felt_soft
        BoardStyle.DECO -> R.raw.checker_felt
        BoardStyle.OAK_LEATHER -> R.raw.checker_leather
        else -> R.raw.checker_wood
    }
    else -> sound.res
}

/** Ottelun äänen tiedosto; [MatchSound.RANDOM] ratkaistaan soittohetkellä ([pickMatchSound]). */
internal fun matchSoundRes(sound: MatchSound): Int = when (sound) {
    MatchSound.GONG -> R.raw.match_gong
    MatchSound.WIND_CHIME -> R.raw.match_wind_chime
    MatchSound.SCHOOL_BELL -> R.raw.match_school_bell
    MatchSound.BOXING_BELL -> R.raw.match_boxing_bell
    MatchSound.SHIP_BELL -> R.raw.match_ship_bell
    MatchSound.CUCKOO_ONE -> R.raw.match_cuckoo_one
    MatchSound.CUCKOO_THREE -> R.raw.match_cuckoo_three
    MatchSound.HARP -> R.raw.match_harp
    MatchSound.RANDOM -> error("RANDOM ratkaistaan pickMatchSoundissa")
}

/**
 * Soitettava ääni valinnasta [chosen]. Puhdas funktio testejä varten.
 *
 * **Satunnainen on ottelun oma ääni** (Tommin valinta 10.12.2026): kun [matchId] on tiedossa,
 * ääni lasketaan ottelun numerosta kuten ottelukohtainen lauta (`boardForMatch`), joten sama
 * ottelu soi aina samalla äänellä ja yhdistelmästä lauta ja ääni voi tunnistaa ottelun ilman
 * nimeä. Numero sekoitetaan eri tavalla kuin laudassa, jotta ääni ei seuraa lautaa: kolmella
 * laudalla ja kahdeksalla äänellä yhdistelmiä on 24. Ilman numeroa (asetusruudun `Play`)
 * arvotaan, ei samaa kuin [last].
 */
internal fun pickMatchSound(
    chosen: MatchSound,
    last: MatchSound?,
    matchId: String? = null,
    random: kotlin.random.Random = kotlin.random.Random,
): MatchSound {
    if (chosen != MatchSound.RANDOM) return chosen
    val sounds = MatchSound.entries.filter { it != MatchSound.RANDOM }
    if (matchId == null) return sounds.filter { it != last }.random(random)
    var h = 1469598103934665603L
    for (c in "match-sound:$matchId") {
        h = (h xor c.code.toLong()) * 1099511628211L
    }
    h = h xor (h ushr 31)
    return sounds[Math.floorMod(h, sounds.size.toLong()).toInt()]
}

/** Tallennetut nimet ääniksi; tuntematon nimi ohitetaan, jotta poistettu ääni ei kaada lukua. */
fun woodSoundsNamed(names: Set<String>): Set<WoodSound> =
    WoodSound.entries.filter { it.name in names }.toSet()

/**
 * Mikä ääni soi kun lauta vaihtuu [prev]istä [next]iin, tai null. [prevSteps] ja [nextSteps]
 * ovat paikallisesti koottujen askelten määrät (`CompositionSession.steps`): oma siirto kootaan
 * sovelluksessa eikä se muuta lautaa ennen lähetystä, joten nappulan askel näkyy vain niistä
 * (laitteella 5.10.2026, Tommi: *"nyt ei kuulunut mitään"*). Peruminen on hiljainen. Puhdas funktio, jotta sääntö
 * on testattavissa ilman laitetta.
 *
 * Ensimmäinen lauta on hiljainen, koska siinä mikään ei liikkunut pelaajan silmien edessä:
 * ottelun avaus luettelosta näyttää valmiin tilanteen. Toisen ottelun lauta saman ruudun aikana
 * on `Next`in tai `Next Game`n tuoma, ja se kumahtaa gongina (10.10.2026, ennen hiljainen). Uudet nopat voittavat
 * nappulat, koska vuoron vaihtuessa molemmat voivat muuttua samalla sivulla ja yksi ääni
 * kerrallaan riittää. Kuutio ei ole tässä vaan napin painalluksessa ([WOOD_CUBE_SUBMITS]).
 */
internal fun woodSoundFor(
    prev: BoardState?,
    next: BoardState,
    prevSteps: Int = 0,
    nextSteps: Int = 0,
): WoodSound? {
    if (prev == null) return null
    if (prev.matchId != next.matchId) return WoodSound.MATCH
    // Käytetty osa (`spent`) muuttuu jokaisella askeleella, joten se ei ole uusi heitto.
    fun BoardState.roll() = dice.map { it.value to it.owner }
    fun BoardState.checkers() = Triple(points, bar, borneOff)
    return when {
        next.dice.isNotEmpty() && next.roll() != prev.roll() -> WoodSound.DICE
        next.checkers() != prev.checkers() -> WoodSound.CHECKER
        nextSteps > prevSteps -> WoodSound.CHECKER
        else -> null
    }
}

/** Soitin yhdelle ruudulle; vapautetaan kun ruutu poistuu. */
internal class WoodSoundPlayer(context: Context) {
    private val audio = context.getSystemService(AudioManager::class.java)
    private val accessibility = context.getSystemService(AccessibilityManager::class.java)
    private val pool = SoundPool.Builder()
        // Gongi soi 2,2 s, joten uuden ottelun ensimmäinen kolahdus mahtuu sen rinnalle.
        // Pisimmät ottelun äänet soivat 2,6 s.
        .setMaxStreams(3)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()
    private val ids = WoodSound.entries.associateWith { pool.load(context, it.res, 1) }

    /** Lautojen noppa- ja nappulaäänet, kukin tiedosto kerran ([boardSoundRes]). */
    private val boardIds: Map<Int, Int> = listOf(WoodSound.DICE, WoodSound.CHECKER)
        .flatMap { s -> BoardStyle.entries.map { boardSoundRes(s, it) } }
        .distinct()
        .associateWith { pool.load(context, it, 1) }

    /** Ottelun äänen vaihtoehdot; [WoodSound.MATCH] soittaa valitun näistä. */
    private val matchIds = MatchSound.entries.filter { it != MatchSound.RANDOM }
        .associateWith { pool.load(context, matchSoundRes(it), 1) }
    private val theme = SharedPrefsAppTheme(context)
    private var lastMatch: MatchSound? = null

    /** Viimeksi kuunneltu ääni ([preview]), 0 kun mitään ei ole kuunneltu. */
    private var previewStream = 0

    /**
     * Ääni luetaan asetuksesta joka soitolla, jotta asetusten muutos kuuluu heti. [match] ohittaa
     * asetuksen, kun asetusruudulla kuunnellaan muuta kuin valittua ottelun ääntä.
     */
    private fun idFor(sound: WoodSound, matchId: String?, board: BoardStyle, match: MatchSound? = null): Int? {
        if (sound == WoodSound.DICE || sound == WoodSound.CHECKER) return boardIds[boardSoundRes(sound, board)]
        if (sound != WoodSound.MATCH) return ids[sound]
        val pick = pickMatchSound(match ?: theme.matchSound(), lastMatch, matchId).also { lastMatch = it }
        return matchIds[pick]
    }

    /** [matchId] on laudan ottelu, josta satunnainen ottelun ääni lasketaan ([pickMatchSound]). */
    fun play(sound: WoodSound, matchId: String? = null, board: BoardStyle = BoardStyle.SITE) {
        // Pelin ääni kulkee mediavoimakkuudella, jota äänetön tila ei vaimenna, joten tila
        // luetaan itse: vain normaali soittoäänitila päästää kolahduksen läpi.
        if (audio?.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        if (accessibility?.isTouchExplorationEnabled == true) return
        idFor(sound, matchId, board)?.let { pool.play(it, VOLUME, VOLUME, 1, 0, 1f) }
    }

    /**
     * Asetusruudun `Play` (Tommin tilaus 2.11.2026: ääni kuunneltavaksi ennen kuin sen ottaa
     * käyttöön). Soi myös kun `Game sounds` tai äänen ruutu on pois, koska painallus on pyyntö.
     * **Äänetön tila voittaa tässäkin** (Tommin valinta samana päivänä: *"en pidä pyytämättä ja
     * yllättäen soivista äänistä"*). TalkBackin raja ei koske kuuntelua: painettu ääni ei peitä
     * puhetta yllättäen. Palauttaa epätoden kun äänetön tila esti, jotta ruutu voi kertoa syyn.
     *
     * [match] on ottelun äänen vaihtoehto jonka omalta riviltä painettiin (29.12.2026), null
     * soittaa valitun. Uusi kuuntelu katkaisee edellisen, koska ottelun äänet soivat yli kaksi
     * sekuntia ja vertailtavat äänet menisivät muuten päällekkäin.
     */
    fun preview(sound: WoodSound, board: BoardStyle = BoardStyle.SITE, match: MatchSound? = null): Boolean {
        if (audio?.ringerMode != AudioManager.RINGER_MODE_NORMAL) return false
        pool.stop(previewStream)
        previewStream = idFor(sound, null, board, match)?.let { pool.play(it, VOLUME, VOLUME, 1, 0, 1f) } ?: 0
        return true
    }

    fun release() = pool.release()

    private companion object {
        /** Kolahdus on taustaa eikä ilmoitus, joten se soi alle täyden voimakkuuden. */
        const val VOLUME = 0.7f
    }
}

/** Soitin kun [enabled], muuten null, jolloin ruutu on äänetön eikä lataa mitään. */
@Composable
internal fun rememberWoodSounds(enabled: Boolean): WoodSoundPlayer? {
    val context = LocalContext.current
    val player = remember(enabled) { if (enabled) WoodSoundPlayer(context.applicationContext) else null }
    DisposableEffect(player) { onDispose { player?.release() } }
    return player
}
