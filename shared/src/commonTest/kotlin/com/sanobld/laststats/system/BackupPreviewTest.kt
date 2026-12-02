package com.sanobld.laststats.system

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BackupPreviewTest {

    @Test
    fun notJsonGivesNull() {
        assertNull(BackupService.previewBackup("not json"))
        assertNull(BackupService.previewBackup("[1,2]"))
    }

    @Test
    fun simpleFormat() {
        val p = BackupService.previewBackup("""{"username":"noham","api_key":"abc"}""")
        assertNotNull(p)
        assertEquals("noham", p.username)
        assertTrue(p.hasApiKey)
        assertFalse(p.hasSecretKey)
        assertFalse(p.hasScrobbles)
        assertFalse(p.isListenBrainz)
    }

    @Test
    fun simpleFormatWithoutKey() {
        val p = BackupService.previewBackup("""{"username":"noham"}""")
        assertNotNull(p)
        assertFalse(p.hasApiKey)
    }

    @Test
    fun appFormatReadsKeysDateAndHistory() {
        val raw = """
            {"app":"LastStats","username":"noham","exported_at":"2026-12-01T10:00:00Z",
             "prefs":{"ls_apikey":"k","ls_secret_key":"s","ls_source":"lastfm"},
             "scrobbles":{"2026":"[]"}}
        """.trimIndent()
        val p = BackupService.previewBackup(raw)
        assertNotNull(p)
        assertEquals("noham", p.username)
        assertTrue(p.hasApiKey)
        assertTrue(p.hasSecretKey)
        assertTrue(p.hasScrobbles)
        assertFalse(p.isListenBrainz)
        assertEquals(kotlinx.datetime.Instant.parse("2026-12-01T10:00:00Z").toEpochMilliseconds(), p.exportedAt)
    }

    @Test
    fun appFormatListenBrainz() {
        val raw = """{"app":"LastStats","username":"u","prefs":{"ls_lb_token":"t","ls_source":"lb"}}"""
        val p = BackupService.previewBackup(raw)
        assertNotNull(p)
        assertTrue(p.isListenBrainz)
        assertTrue(p.hasApiKey)
        assertNull(p.exportedAt)
    }
}
