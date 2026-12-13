package fi.tommi.dg.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CapturedPagesTest {

    @Test
    fun `sivut luetaan ja rikkinainen rivi lasketaan`() {
        val json = """
            {"format": "dailygammon.pages", "version": 1, "pages": [
              {"url": "http://dailygammon.com/bg/nextgame", "capturedAtEpochMillis": 1765600000000,
               "html": "<html><h3>x</h3>\n<pre>hei \"sinä\"</pre></html>"},
              {"url": "http://dailygammon.com/bg/move/1/2", "html": "<html></html>"}
            ]}
        """.trimIndent()
        val read = readCapturedPagesJson(json) as CapturedPagesImport.Read
        assertEquals(1, read.pages.size)
        assertEquals(1, read.unreadable)
        val page = read.pages.single()
        assertEquals(1_765_600_000_000L, page.capturedAtEpochMillis)
        assertEquals("<html><h3>x</h3>\n<pre>hei \"sinä\"</pre></html>", page.html)
    }

    @Test
    fun `arkistotiedosto ei ole sivutiedosto`() {
        assertTrue(readCapturedPagesJson("""{"format": "fi.tommi.dg.archive", "messages": []}""") is CapturedPagesImport.NotCapturedPages)
        assertTrue(readCapturedPagesJson("not json") is CapturedPagesImport.NotCapturedPages)
    }

    @Test
    fun `lahetetty teksti luetaan ja vajaa lahetys hylkaa rivin`() {
        val json = """
            {"format": "dailygammon.pages", "version": 2, "pages": [
              {"url": "u", "capturedAtEpochMillis": 5, "html": "<html></html>",
               "sent": {"action": "/bg/move/1/2", "text": "gg"}},
              {"url": "u", "capturedAtEpochMillis": 6, "html": "<html></html>",
               "sent": {"action": "/bg/move/1/2"}},
              {"url": "u", "capturedAtEpochMillis": 7, "html": "<html></html>"}
            ]}
        """.trimIndent()
        val read = readCapturedPagesJson(json) as CapturedPagesImport.Read
        assertEquals(1, read.unreadable)
        assertEquals(SentText("/bg/move/1/2", "gg"), read.pages[0].sent)
        assertEquals(null, read.pages[1].sent)
    }
}
