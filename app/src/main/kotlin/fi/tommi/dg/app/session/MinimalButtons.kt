package fi.tommi.dg.app.session

/**
 * Laudan nappien ja niitä korvaavien napautusten kytkimet yhtenä arvona, jotta esiasetus
 * *Fewest buttons* voi asettaa ja palauttaa ne kerralla (Tommin valinnat 3.12.2026,
 * `docs/UI.md` › *Vähimmät napit: esiasetus*).
 *
 * Kentät ovat samat kytkimet jotka asetusruudulla on yksittäin: näkyvyys `BoardExtrasStore`ssa
 * ja napautukset omissa säilöissään (`DiceRollStore`, `DiceSubmitStore`, `DiceSwapStore`).
 * Kuution napautuksella ei ole kytkintä, koska kuutio on aina tuplausnappi kun sivu tarjoaa
 * tuplausta.
 */
data class ButtonSettings(
    /** `Mark position`, `Reminders` ja `Cube reminder`. */
    val extras: Boolean,
    val swapDice: Boolean,
    val skipGame: Boolean,
    val rollDice: Boolean,
    /** `Double` ja sen `Verify Double`. */
    val double: Boolean,
    val submitMove: Boolean,
    /** *Roll by tapping the opponent's dice*. */
    val rollTap: Boolean,
    /** *Submit the move by tapping the dice*. */
    val submitTap: Boolean,
    /** *Swap the dice by tapping them*. */
    val swapTap: Boolean,
) {
    companion object {
        /** Mitä esiasetus kirjoittaa: napit pois ja korvaavat napautukset päälle. */
        val FEWEST = ButtonSettings(
            extras = false,
            swapDice = false,
            skipGame = false,
            rollDice = false,
            double = false,
            submitMove = false,
            rollTap = true,
            submitTap = true,
            swapTap = true,
        )
    }
}

/**
 * Esiasetuksesta poistuminen, sama periaate kuin teemalla (`leave` tiedostossa `AppTheme.kt`):
 * kenttä jonka arvo on yhä se minkä esiasetus kirjoitti palaa arvoon [before], ja kenttä jota
 * pelaaja on sillä välin itse muuttanut jää hänen valinnakseen.
 */
fun leaveFewest(now: ButtonSettings, before: ButtonSettings): ButtonSettings {
    val preset = ButtonSettings.FEWEST
    fun pick(current: Boolean, set: Boolean, old: Boolean) = if (current == set) old else current
    return ButtonSettings(
        extras = pick(now.extras, preset.extras, before.extras),
        swapDice = pick(now.swapDice, preset.swapDice, before.swapDice),
        skipGame = pick(now.skipGame, preset.skipGame, before.skipGame),
        rollDice = pick(now.rollDice, preset.rollDice, before.rollDice),
        double = pick(now.double, preset.double, before.double),
        submitMove = pick(now.submitMove, preset.submitMove, before.submitMove),
        rollTap = pick(now.rollTap, preset.rollTap, before.rollTap),
        submitTap = pick(now.submitTap, preset.submitTap, before.submitTap),
        swapTap = pick(now.swapTap, preset.swapTap, before.swapTap),
    )
}
