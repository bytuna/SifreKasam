package com.bytuna.sifrekasam.crypto

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertTrue

class CryptoEngineTest {

    @Test
    fun `kasa olusturma ve dogru sifre ile acma basarili olmali`() {
        val password = "CokGucluAnaSifre!2026".toCharArray()
        val sampleJson = """{"entries":[{"id":"1","title":"Ziraat"}]}""".encodeToByteArray()

        val (container, dek) = CryptoEngine.createVaultContainer(password, sampleJson)
        val (unlockedDek, unlockedJson) = CryptoEngine.unlockVaultContainer(
            "CokGucluAnaSifre!2026".toCharArray(),
            container
        )

        assertContentEquals(dek, unlockedDek)
        assertContentEquals(sampleJson, unlockedJson)
    }

    @Test
    fun `yanlis sifre ile kasa acilmamali`() {
        val (container, _) = CryptoEngine.createVaultContainer(
            "DogruSifre123!".toCharArray(),
            "gizli-veri".encodeToByteArray()
        )

        assertFails {
            CryptoEngine.unlockVaultContainer("YanlisSifre123!".toCharArray(), container)
        }
    }

    @Test
    fun `x25519 iki cihaz ayni oturum anahtarini uretmeli`() {
        val alice = CryptoEngine.generateX25519KeyPair()
        val bob = CryptoEngine.generateX25519KeyPair()
        val salt = CryptoEngine.generateRandomBytes(16)

        val aliceKey = CryptoEngine.deriveSyncSessionKey(alice.privateKey, bob.publicKey, salt)
        val bobKey = CryptoEngine.deriveSyncSessionKey(bob.privateKey, alice.publicKey, salt)

        assertContentEquals(aliceKey, bobKey)
        assertEquals(32, aliceKey.size)
    }

    @Test
    fun `sifre uretici istenen uzunlukta ve guclu uretmeli`() {
        val pwd = PasswordGenerator.generate(length = 20, useUpper = true, useDigits = true, useSymbols = true)
        assertEquals(20, pwd.length)
        assertTrue(pwd.any { it.isUpperCase() })
        assertTrue(pwd.any { it.isDigit() })
    }
}
