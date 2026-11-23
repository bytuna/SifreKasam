package com.bytuna.sifrekasam.sync

import com.bytuna.sifrekasam.model.EntryCategory
import com.bytuna.sifrekasam.model.VaultEntry
import kotlin.test.Test
import kotlin.test.assertEquals

class SyncEngineTest {

    @Test
    fun `yeni kayitlar otomatik aktarilmali ve mukerrer kayitlar uyari vermeli`() {
        val local = listOf(
            VaultEntry(
                id = "loc-1",
                category = EntryCategory.WEBSITE,
                title = "GitHub",
                url = "https://github.com",
                username = "tuna",
                password = "123",
                createdAt = 100L,
                updatedAt = 100L
            )
        )

        val remote = listOf(
            // Farklı UUID ama aynı URL + kullanıcı -> Mükerrer uyarısı vermeli!
            VaultEntry(
                id = "rem-dup",
                category = EntryCategory.WEBSITE,
                title = "GitHub İş",
                url = "https://www.github.com/",
                username = "tuna",
                password = "456",
                createdAt = 200L,
                updatedAt = 200L
            ),
            // Tamamen yeni kayıt -> Otomatik eklenmeli!
            VaultEntry(
                id = "rem-new",
                category = EntryCategory.BANK,
                title = "Ziraat",
                bankName = "Ziraat Bankası",
                iban = "TR0000000000000000",
                createdAt = 200L,
                updatedAt = 200L
            )
        )

        val plan = SyncEngine.computeSyncPlan(local, remote)

        assertEquals(1, plan.autoAddedCount)
        assertEquals(1, plan.duplicateWarnings.size)
        assertEquals("rem-dup", plan.duplicateWarnings.first().remoteEntry.id)
    }

    @Test
    fun `ayni baslik veya farkli pathli url mukerrer olarak yakalanmali`() {
        val local = listOf(
            VaultEntry(
                id = "pc-1",
                category = EntryCategory.BANK,
                title = "Garanti BBVA",
                bankName = "Garanti",
                iban = "",
                createdAt = 100L,
                updatedAt = 100L
            )
        )
        val remote = listOf(
            VaultEntry(
                id = "and-1",
                category = EntryCategory.BANK,
                title = "garanti bbva",
                bankName = "Garanti BBVA",
                iban = "TR123456789012345678901234",
                createdAt = 200L,
                updatedAt = 200L
            )
        )

        val plan = SyncEngine.computeSyncPlan(local, remote)
        assertEquals(0, plan.autoAddedCount)
        assertEquals(1, plan.duplicateWarnings.size)
    }
}
