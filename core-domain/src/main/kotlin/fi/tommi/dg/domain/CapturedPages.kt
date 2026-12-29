package fi.tommi.dg.domain

/**
 * Selaimessa talteen otetut sivut (Tommin päätös 13.12.2026, `docs/AVOIMET.md` › Selaimessa
 * luetut viestit arkistoon, `docs/ARVOT.md` › Kenelle).
 *
 * Viesti katoaa sivustolta lukuhetkellä, joten selaimessa luetun voi ottaa talteen vain
 * selaimessa. Käyttäjäskripti (`browser/dg-message-keeper.user.js`) tallentaa viestin kantavan sivun
 * sellaisenaan, ja sovellus jäsentää sen tuonnissa samoilla jäsentimillä kuin omat hakunsa.
 * Tämä tiedosto lukee vain kehyksen: sivun HTML jää tekstiksi, eikä tämä moduuli tiedä
 * HTML:stä mitään.
 *
 * **Muodon nimi on neutraali** ([CAPTURED_PAGES_FORMAT]), koska tiedostoa voi lukea myös
 * toinen asiakas (hape42:n iOS-sovellus). Sisältö on sivuston sivuja eikä tämän sovelluksen
 * tulkintaa, joten nimi ei kanna `fi.tommi`a.
 */
const val CAPTURED_PAGES_FORMAT = "dailygammon.pages"

/**
 * Yksi talteen otettu sivu.
 *
 * @param url Osoite jonka selain näytti, sellaisenaan.
 * @param capturedAtEpochMillis Hetki jolloin selain näytti sivun. Tuonnissa tämä on viestin
 *   saapumishetki, kuten laitteen omassa haussa.
 * @param html Sivu sellaisena kuin selain sen sai.
 * @param sent Käyttäjän lähettämä teksti, jos sivu tallennettiin lähetyksen hetkellä
 *   (versio 2, 13.12.2026), muuten null. Sivu on silloin se jolta lomake lähetettiin, ja se
 *   kertoo kenelle ja mihin vastaten. Kirjataan painalluksen hetkellä, koska skripti ei näe
 *   vastausta ennen kuin selain on jo poistunut sivulta.
 */
data class CapturedPage(
    val url: String,
    val capturedAtEpochMillis: Long,
    val html: String,
    val sent: SentText? = null,
)

/**
 * Lähetetty teksti ja se lomake jolla se lähti. [action] on lomakkeen oma osoite sivulta,
 * koska samalla sivulla voi olla kaksi lomaketta: chat (`/bg/move/`) ja pikaviesti
 * (`/bg/sendmsg/`).
 */
data class SentText(val action: String, val text: String)

sealed interface CapturedPagesImport {

    /** [unreadable] on rivit joilta puuttui pakollinen kenttä. */
    data class Read(val pages: List<CapturedPage>, val unreadable: Int) : CapturedPagesImport

    /** Ei JSONia, tai `format` on muu kuin [CAPTURED_PAGES_FORMAT]. */
    data object NotCapturedPages : CapturedPagesImport
}

/**
 * Lukee tiedoston. Sama periaate kuin arkiston tuonnissa ([readArchiveJson]): rikkinäinen
 * rivi ohitetaan mutta lasketaan, koska muut sivut ovat yhä ainoa kopio viestistään.
 * Versiota ei vaadita: versio 2 (13.12.2026) lisäsi vain valinnaisen `sent`-kentän, joten
 * versio 1 luetaan samalla lukijalla. Uudempi luetaan niiltä osin kuin kentät tunnetaan.
 */
fun readCapturedPagesJson(text: String): CapturedPagesImport {
    val root = runCatching { JsonReader(text).readDocument() }.getOrNull() as? Map<*, *>
        ?: return CapturedPagesImport.NotCapturedPages
    if (root["format"] != CAPTURED_PAGES_FORMAT) return CapturedPagesImport.NotCapturedPages

    var unreadable = 0
    val pages = (root["pages"] as? List<*>).orEmpty().mapNotNull { item ->
        readPage(item as? Map<*, *>).also { if (it == null) unreadable++ }
    }
    return CapturedPagesImport.Read(pages, unreadable)
}

private fun readPage(item: Map<*, *>?): CapturedPage? {
    if (item == null) return null
    val url = item["url"] as? String ?: return null
    val at = item["capturedAtEpochMillis"] as? Long ?: return null
    val html = item["html"] as? String ?: return null
    if (html.isBlank()) return null
    // Lähetys on versiosta 2 alkaen. Vajaa lähetys hylkää rivin eikä muuta sitä saapuvaksi
    // sivuksi, koska silloin oma teksti katoaisi hiljaa.
    val sent = item["sent"]?.let { raw ->
        val map = raw as? Map<*, *> ?: return null
        val action = map["action"] as? String ?: return null
        val text = map["text"] as? String ?: return null
        if (text.isBlank()) return null
        SentText(action, text)
    }
    return CapturedPage(url = url, capturedAtEpochMillis = at, html = html, sent = sent)
}
