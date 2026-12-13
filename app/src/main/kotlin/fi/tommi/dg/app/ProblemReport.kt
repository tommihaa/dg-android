package fi.tommi.dg.app

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.content.res.Configuration
import android.os.Build
import android.view.WindowManager
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import fi.tommi.dg.app.session.SettingsTransfer
import java.io.File
import java.util.Locale

/**
 * Ongelmaraportti: laitteen, näytön ja asetusten tiedot tekstinä palautetta varten (Tommin
 * tilaus 3.12.2026: *"tarvittavat asetukset, näyttökuvauksen, resoluution ja laitteen tiedot
 * saisi mahdollisimman helposti raportoitua"*). Testaajien näyttöviat riippuivat ruudun koosta,
 * ja koko piti joka kerta kysyä erikseen.
 *
 * **Reitti on sähköposti kehittäjälle** (Tommin valinta 3.12.2026 illalla, aiemmin samana
 * päivänä jakovalikko). Info-välilehden rivi *Report a problem* näyttää tekstin ja laudan kuvan
 * ensin ruudulla, ja *Email* avaa sähköpostisovelluksen valmiiksi täytettynä. Lähetys on
 * käyttäjän teko, joten sovellus ei lähetä mitään itse, eikä Play-kaupan data safety -vastaus
 * muutu (`docs/KAUPPA.md`, sama peruste kuin Share .mat -rivillä).
 *
 * **Tekstissä ei ole koskaan käyttäjänimiä eikä salasanaa.** Laudan kuvassa ([BoardSnapshot])
 * voi näkyä vastustajan nimi ja chat, ja dialogi sanoo sen. Asetukset luetaan samoista tiedostoista
 * kuin [SettingsTransfer] siirtää, eli This device -valinnoista; tunnukset ovat muualla.
 * [EXCLUDED] poistaa niistä ne joissa on nimi: Inboxin pelaajasuodatin tallentaa vastustajan
 * nimen sellaisenaan. Jos [SettingsTransfer.FILES]iin tulee uusi tiedosto jossa on nimi, se on
 * lisättävä tähän; `ProblemReportTest` vartioi nykyisen joukon.
 *
 * **Laudan asettelu on viimeksi piirretyn laudan** (Tommin valinta 3.12.2026, [LastBoardLayout]).
 * Raportti tehdään Infosta eikä laudalta, joten laudalle ei tule uutta nappia, ja tila
 * kerrotaan sellaisena kuin lauta sen viimeksi mittasi.
 */
object ProblemReport {

    /** Asetustiedostot jotka jätetään pois, koska arvo on pelaajan nimi. */
    val EXCLUDED = setOf("dg_message_filter")

    /** Laitteen ja näytön tiedot, luettuina [collect]issa. Eivät sisällä mitään tiliin liittyvää. */
    data class Device(
        val appVersion: String,
        val appCode: Long,
        val manufacturer: String,
        val model: String,
        val androidRelease: String,
        val sdk: Int,
        /** Koko näyttö pikseleinä, ei vain sovelluksen ikkuna. */
        val displayWidthPx: Int,
        val displayHeightPx: Int,
        /** Sovelluksen ikkuna dp:nä, `Configuration.screenWidthDp` ja `screenHeightDp`. */
        val windowWidthDp: Int,
        val windowHeightDp: Int,
        val smallestWidthDp: Int,
        val density: Float,
        val densityDpi: Int,
        val fontScale: Float,
        val landscape: Boolean,
        val chromebook: Boolean,
    )

    /**
     * Laudan asettelupäätökset sellaisina kuin `BoardScreen` ne laski. Nimet ovat koodin
     * muuttujien, jotta raportista pääsee suoraan oikeaan kohtaan.
     */
    data class BoardLayout(
        val boxWidthDp: Int,
        val boxHeightDp: Int,
        val boardWidthDp: Int,
        /** Laudan viereen jäävä leveys, `panelWidth` ennen mahtumisehtoa. */
        val sideRoomDp: Int,
        val portraitWindow: Boolean,
        val writing: Boolean,
        val panelBelow: Boolean,
        val fits: Boolean,
        val marginCards: Boolean,
        val compactPanel: Boolean,
        val trayFacts: Boolean,
    )

    fun build(
        device: Device,
        settings: (String) -> Map<String, *>,
        board: BoardLayout?,
    ): String = buildString {
        appendLine("--- DG Android details (no user names or password) ---")
        appendLine("App: ${device.appVersion} (${device.appCode})")
        appendLine("Device: ${device.manufacturer} ${device.model}" + if (device.chromebook) ", Chromebook" else "")
        appendLine("Android: ${device.androidRelease} (API ${device.sdk})")
        appendLine("Display: ${device.displayWidthPx} x ${device.displayHeightPx} px")
        appendLine("Window: ${device.windowWidthDp} x ${device.windowHeightDp} dp, smallest width ${device.smallestWidthDp} dp")
        appendLine("Density: ${fmt(device.density)} (${device.densityDpi} dpi), font scale ${fmt(device.fontScale)}")
        appendLine("Orientation: " + if (device.landscape) "landscape" else "portrait")
        appendLine()
        if (board == null) {
            appendLine("Last board: none shown since the app started")
        } else {
            appendLine("Last board: ${board.boxWidthDp} x ${board.boxHeightDp} dp, " + (if (board.portraitWindow) "portrait" else "landscape"))
            appendLine("Board width ${board.boardWidthDp} dp, room beside it ${board.sideRoomDp} dp")
            appendLine("Panel: " + placement(board))
            appendLine("compactPanel=${board.compactPanel}, trayFacts=${board.trayFacts}, writing=${board.writing}")
        }
        appendLine()
        appendLine("Settings (this device):")
        SettingsTransfer.FILES.filterNot { it in EXCLUDED }.forEach { file ->
            val values = settings(file).toSortedMap()
                .mapNotNull { (key, value) -> value?.let { "$key=${show(it)}" } }
            appendLine(file.removePrefix("dg_") + ": " + if (values.isEmpty()) "defaults" else values.joinToString(", "))
        }
    }.trimEnd() + "\n"

    private fun placement(board: BoardLayout): String = when {
        board.panelBelow -> "below the board"
        board.fits -> "beside the board"
        board.marginCards -> "does not fit, player cards in the margin"
        else -> "does not fit, nothing beside the board"
    }

    private fun show(value: Any): String = when (value) {
        is Set<*> -> value.map(Any?::toString).sorted().joinToString("+", "[", "]")
        is Float -> fmt(value)
        else -> value.toString()
    }

    private fun fmt(value: Float): String = String.format(Locale.ROOT, "%.3f", value).trimEnd('0').trimEnd('.')

    /** Lukee laitteen tiedot. Näyttö luetaan ikkunapalvelulta, ikkuna konfiguraatiosta. */
    fun collect(context: Context): Device {
        val info = runCatching { context.packageManager.getPackageInfo(context.packageName, 0) }.getOrNull()
        val config = context.resources.configuration
        val metrics = context.resources.displayMetrics
        val (widthPx, heightPx) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = context.getSystemService(WindowManager::class.java).maximumWindowMetrics.bounds
            bounds.width() to bounds.height()
        } else {
            metrics.widthPixels to metrics.heightPixels
        }
        return Device(
            appVersion = info?.versionName.orEmpty(),
            appCode = info?.let(PackageInfoCompat::getLongVersionCode) ?: 0L,
            manufacturer = Build.MANUFACTURER,
            model = Build.MODEL,
            androidRelease = Build.VERSION.RELEASE,
            sdk = Build.VERSION.SDK_INT,
            displayWidthPx = widthPx,
            displayHeightPx = heightPx,
            windowWidthDp = config.screenWidthDp,
            windowHeightDp = config.screenHeightDp,
            smallestWidthDp = config.smallestScreenWidthDp,
            density = metrics.density,
            densityDpi = metrics.densityDpi,
            fontScale = config.fontScale,
            landscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE,
            chromebook = context.packageManager.hasSystemFeature("org.chromium.arc") ||
                context.packageManager.hasSystemFeature("org.chromium.arc.device_management"),
        )
    }

    fun create(context: Context): String = build(
        device = collect(context),
        settings = { name -> context.getSharedPreferences(name, Context.MODE_PRIVATE).all },
        board = LastBoardLayout.value,
    )

    /**
     * Raportin vastaanottaja (Tommin tilaus 3.12.2026 illalla). Sama osoite on Play-kaupan
     * julkinen kehittäjäosoite (`docs/KAUPPA.md`), joten se ei paljasta mitään uutta.
     */
    const val ADDRESS = "no.jopas@gmail.com"

    /**
     * Viestin teksti: käyttäjän kuvaus ensin, sitten tiedot. Tyhjällä kuvauksella otsikko jää,
     * jotta sen alle voi yhä kirjoittaa sähköpostisovelluksessa.
     */
    fun body(description: String, details: String): String =
        "What happened:\n" + description.trim() + "\n\n" + details

    /** Laitteen sähköpostisovellus: paketti ja nimi valintaa varten. */
    data class MailApp(val packageName: String, val label: String)

    /**
     * Sähköpostisovellukset, eli ne jotka vastaavat `mailto:`-osoitteeseen (manifestin `queries`)
     * ja ottavat vastaan `ACTION_SEND`in liitteineen.
     *
     * **Valinta tehdään sovelluksessa eikä järjestelmän valikossa** (3.12.2026, Pixel 8a,
     * Android 17). `selector`-reitti palautti Gmailin ja Proton Mailin kanssa `-91` (intentille ei
     * vastaanottajaa) ja putosi koko jakovalikkoon. Rajattu järjestelmävalikko näytti kyllä vain
     * nämä kaksi, mutta lisäsi Gmailin yhteystietopikakuvakkeet, joiden kautta viesti olisi
     * lähtenyt väärälle vastaanottajalle, eikä niitä voi poistaa.
     */
    fun mailApps(context: Context): List<MailApp> {
        val pm = context.packageManager
        val probe = Intent(Intent.ACTION_SEND).setType("image/png")
        return pm.queryIntentActivities(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")), 0)
            .distinctBy { it.activityInfo.packageName }
            .filter { pm.queryIntentActivities(Intent(probe).setPackage(it.activityInfo.packageName), 0).isNotEmpty() }
            .map { MailApp(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
            .sortedBy { it.label.lowercase(Locale.ROOT) }
    }

    /**
     * Sovellus joka avataan kysymättä: käyttäjän oletus sähköpostille, tai ainoa. Null kun
     * valittavia on useampi. Ilman oletusta `resolveActivity` palauttaa järjestelmän valitsimen,
     * joka ei ole listalla.
     */
    fun directMailApp(context: Context, apps: List<MailApp>): String? {
        val preferred = context.packageManager
            .resolveActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")), PackageManager.MATCH_DEFAULT_ONLY)
            ?.activityInfo?.packageName?.takeIf { pkg -> apps.any { it.packageName == pkg } }
        return preferred ?: apps.singleOrNull()?.packageName
    }

    /**
     * Avaa sähköpostin valmiiksi täytettynä paketissa [packageName]; lähetys on käyttäjän teko
     * siellä. Ilman pakettia (laitteessa ei sähköpostisovellusta) reitti on jakovalikko.
     */
    fun email(context: Context, body: String, subject: String, picture: File?, packageName: String?, chooserTitle: String) {
        val uri = picture?.takeIf { it.isFile }?.let {
            FileProvider.getUriForFile(context, context.packageName + ".files", it)
        }
        fun send() = Intent(Intent.ACTION_SEND).apply {
            type = if (uri != null) "image/png" else "text/plain"
            putExtra(Intent.EXTRA_EMAIL, arrayOf(ADDRESS))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
            if (uri != null) {
                putExtra(Intent.EXTRA_STREAM, uri)
                clipData = ClipData.newRawUri("", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        try {
            context.startActivity(if (packageName != null) send().setPackage(packageName) else Intent.createChooser(send(), chooserTitle))
        } catch (_: ActivityNotFoundException) {
            context.startActivity(Intent.createChooser(send(), chooserTitle))
        }
    }
}

/**
 * Viimeksi näkyneen laudan kuva ongelmaraporttia varten (Tommin valinta 3.12.2026 illalla,
 * `docs/UI.md` › Ongelmaraportti Infossa). Yksi tiedosto välimuistissa, ja uusi lauta korvaa
 * sen. Kansio on `file_paths.xml`:n `report`-polku, joten muuta ei ole jaettavissa.
 */
object BoardSnapshot {
    fun file(context: Context): File = File(File(context.cacheDir, "report"), "last_board.png")

    /** Tallentaa kuvan. Kutsutaan taustasäikeessä; epäonnistuminen jättää vanhan kuvan. */
    fun save(context: Context, bitmap: Bitmap) {
        runCatching {
            val target = file(context)
            target.parentFile?.mkdirs()
            val temp = File(target.parentFile, "last_board.tmp")
            temp.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            temp.renameTo(target)
        }
    }
}

/**
 * Viimeksi piirretyn laudan asettelu. Tavallinen kenttä eikä Compose-tila: kirjoitus ei saa
 * käynnistää uutta koostamista, koska asettelupäätös ei saa muuttaa sitä mistä se luetaan
 * (`BoardScreen`, 10.8.2026). Elää prosessin ajan, joten uudelleenkäynnistys tyhjentää sen.
 */
object LastBoardLayout {
    @Volatile
    var value: ProblemReport.BoardLayout? = null
}
