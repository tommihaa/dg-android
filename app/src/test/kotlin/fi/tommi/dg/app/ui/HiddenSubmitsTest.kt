package fi.tommi.dg.app.ui

import fi.tommi.dg.domain.BoardForm
import fi.tommi.dg.domain.CompositionSession
import fi.tommi.dg.domain.FormMethod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * `Roll Dice`, `Double` ja `Submit Move` piiloon vain kun niiden napautus on laudalla olemassa
 * (Tommin valinnat 3.12.2026, `docs/UI.md` › *Vähimmät napit: esiasetus*), ks. [hiddenSubmits].
 */
class HiddenSubmitsTest {

    private val rollAndDouble = listOf("Roll Dice", "Double")

    private fun hidden(
        submits: List<String>?,
        shown: Boolean = false,
        rollTap: Boolean = true,
        opponentDice: Boolean = true,
        cube: Boolean = true,
        submitTap: Boolean = true,
    ) = hiddenSubmits(
        submits = submits,
        rollDiceShown = shown,
        doubleShown = shown,
        submitMoveShown = shown,
        rollTap = rollTap,
        opponentDiceShown = opponentDice,
        cubeShown = cube,
        submitTap = submitTap,
    )

    @Test
    fun `kytkimet paalla mitaan ei piiloteta`() {
        assertEquals(emptySet<String>(), hidden(rollAndDouble, shown = true))
    }

    @Test
    fun `korvaavat reitit olemassa roll ja double piiloon`() {
        assertEquals(setOf("Roll Dice", "Double"), hidden(rollAndDouble))
    }

    @Test
    fun `roll dice jaa kun napautus on pois`() {
        assertEquals(setOf("Double"), hidden(rollAndDouble, rollTap = false))
    }

    @Test
    fun `roll dice jaa kun vastustajan noppia ei ole`() {
        // Sivu heti oman tuplauksen hyväksymisen jälkeen: `Roll Dice` ilman vastustajan heittoa
        // (mitattu 3.12.2026, neljä sivua raakasivuista).
        assertEquals(setOf("Double"), hidden(rollAndDouble, opponentDice = false))
    }

    @Test
    fun `double jaa kun kuutiota ei ole laudalla`() {
        assertEquals(setOf("Roll Dice"), hidden(rollAndDouble, cube = false))
    }

    @Test
    fun `submit move piiloon vain kun noppien painallus lahettaa`() {
        val submit = listOf(CompositionSession.SUBMIT_MOVE)
        assertEquals(submit.toSet(), hidden(submit))
        assertEquals(emptySet<String>(), hidden(submit, submitTap = false))
    }

    @Test
    fun `kuutiovastaukset eivat piiloudu koskaan`() {
        val answers = listOf("Accept", "Decline", "Beaver!", "Accept Beaver")
        assertEquals(emptySet<String>(), hidden(answers))
    }

    @Test
    fun `ilman lomaketta tyhja`() {
        assertEquals(emptySet<String>(), hidden(null))
    }

    @Test
    fun `dialogi kantaa ruudun vain piilotetulle doublelle`() {
        assertTrue(cubeVerifyInDialog("Double", setOf("Double")))
        assertFalse(cubeVerifyInDialog("Double", emptySet()))
        assertFalse(cubeVerifyInDialog("Accept", setOf("Double")))
    }

    @Test
    fun `piirrettava lomake jattaa piilotetut ja doublen ruudun pois`() {
        val form = BoardForm(
            action = "/bg/move/7000011/1",
            method = FormMethod.GET,
            pendingMove = null,
            submits = rollAndDouble,
            verify = "Double",
        )
        assertSame(form, shownForm(form, emptySet()))
        val onlyRoll = shownForm(form, setOf("Double"))
        assertEquals(listOf("Roll Dice"), onlyRoll.submits)
        assertNull(onlyRoll.verify)
        val onlyDouble = shownForm(form, setOf("Roll Dice"))
        assertEquals(listOf("Double"), onlyDouble.submits)
        assertEquals("Double", onlyDouble.verify)
    }
}
