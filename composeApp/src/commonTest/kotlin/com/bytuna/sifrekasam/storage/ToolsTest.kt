package com.bytuna.sifrekasam.storage

import com.bytuna.sifrekasam.model.EntryCategory
import com.bytuna.sifrekasam.model.VaultEntry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ToolsTest {

    @Test
    fun `chrome csv ice aktarim dogru calismali`() {
        val csv = """
            name,url,username,password,note
            GitHub,https://github.com/login,tuna,G!zliSifre99,not1
            "Banka, Test",https://banka.com,12345,"a,b,c",
        """.trimIndent()

        val entries = CsvImporter.parseBrowserCsv(csv)
        assertEquals(2, entries.size)
        assertEquals("GitHub", entries[0].title)
        assertEquals("tuna", entries[0].username)
        assertEquals("a,b,c", entries[1].password)
    }

    @Test
    fun `guvenlik denetimi zayif ve tekrarlanan sifreleri yakalamali`() {
        val entries = listOf(
            VaultEntry("1", EntryCategory.WEBSITE, "Site A", password = "123456", createdAt = 1L, updatedAt = 1L),
            VaultEntry("2", EntryCategory.WEBSITE, "Site B", password = "AyniGuclu!Sifre99", createdAt = 1L, updatedAt = 1L),
            VaultEntry("3", EntryCategory.WEBSITE, "Site C", password = "AyniGuclu!Sifre99", createdAt = 1L, updatedAt = 1L)
        )

        val report = SecurityAudit.analyze(entries)
        assertEquals(3, report.totalPasswords)
        assertEquals(1, report.weakEntries.size)
        assertEquals(1, report.reusedGroups.size)
        assertTrue(report.scorePercent < 100)
    }
}
