package fi.tommi.dg.app.ui

import android.content.Context
import android.text.Spanned
import android.text.style.StyleSpan
import androidx.test.core.app.ApplicationProvider
import fi.tommi.dg.app.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Vastauksen kuva (29.12.2026): teksti jakautuu kuvan kohdalta eikä mitään katoa. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HelpPictureTest {

    private val resources = ApplicationProvider.getApplicationContext<Context>().resources

    @Test
    fun vastausJakautuuKuvanKappaleenLopusta() {
        val answer = resources.getText(R.string.help_a_one_device)
        val parts = answer.splitAtPicture()
        assertEquals(2, parts.size)
        assertTrue(parts[0].toString(), parts[0].endsWith("counts the pages kept."))
        assertTrue(parts[1].toString(), parts[1].startsWith("2. Press Download in the box."))
        assertEquals(answer.toString(), parts[0].toString() + "\n\n" + parts[1])
        // Lihavoinnit ja väliotsikot säilyvät molemmissa osissa.
        parts.forEach { assertTrue((it as Spanned).getSpans(0, it.length, StyleSpan::class.java).isNotEmpty()) }
    }

    @Test
    fun merkinnatonVastausEiJakaudu() {
        val answer = resources.getText(R.string.help_a_about)
        assertEquals(listOf(answer), answer.splitAtPicture())
    }

    /** Kuvalla on paikka ja paikalla kuva, joten kumpikaan ei jää yksin. */
    @Test
    fun kuvaJaMerkintaKulkevatYhdessa() {
        HELP_GROUPS.flatMap { it.items }.forEach { item ->
            val name = resources.getResourceEntryName(item.answer)
            assertEquals(name, item.picture != null, resources.getText(item.answer).splitAtPicture().size == 2)
        }
    }
}
