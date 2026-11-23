package com.bytuna.sifrekasam.crypto

import kotlinx.serialization.Serializable
import org.bouncycastle.crypto.digests.SHA256Digest
import org.bouncycastle.crypto.generators.Argon2BytesGenerator
import org.bouncycastle.crypto.generators.HKDFBytesGenerator
import org.bouncycastle.crypto.params.Argon2Parameters
import org.bouncycastle.crypto.params.HKDFParameters
import org.bouncycastle.crypto.params.X25519PrivateKeyParameters
import org.bouncycastle.crypto.params.X25519PublicKeyParameters
import java.nio.ByteBuffer
import java.nio.CharBuffer
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

@Serializable
data class EncryptedPayload(
    val ivBase64: String,
    val cipherTextBase64: String
)

@Serializable
data class VaultContainer(
    val version: Int = CURRENT_VERSION,
    val saltBase64: String,
    val argon2MemoryKb: Int = DEFAULT_MEMORY_KB,
    val argon2Iterations: Int = DEFAULT_ITERATIONS,
    val argon2Parallelism: Int = DEFAULT_PARALLELISM,
    val wrappedDek: EncryptedPayload,
    val encryptedData: EncryptedPayload
) {
    companion object {
        const val CURRENT_VERSION = 1
        const val DEFAULT_MEMORY_KB = 65536 // 64 MB
        const val DEFAULT_ITERATIONS = 3
        const val DEFAULT_PARALLELISM = 2
    }
}

data class X25519KeyPair(
    val privateKey: ByteArray,
    val publicKey: ByteArray
) {
    fun wipe() {
        privateKey.fill(0)
    }
}

object CryptoEngine {
    private val secureRandom = SecureRandom()
    private const val AES_KEY_SIZE_BYTES = 32
    private const val GCM_IV_SIZE_BYTES = 12
    private const val GCM_TAG_SIZE_BITS = 128

    fun generateRandomBytes(size: Int): ByteArray {
        val bytes = ByteArray(size)
        secureRandom.nextBytes(bytes)
        return bytes
    }

    /**
     * Ana şifreden Argon2id kullanarak 256-bit KEK (Key Encryption Key) türetir.
     * İşlem bitiminde şifre byte dizisi RAM'den sıfırlanır.
     */
    fun deriveKek(
        password: CharArray,
        salt: ByteArray,
        memoryKb: Int = VaultContainer.DEFAULT_MEMORY_KB,
        iterations: Int = VaultContainer.DEFAULT_ITERATIONS,
        parallelism: Int = VaultContainer.DEFAULT_PARALLELISM
    ): ByteArray {
        val passwordBytes = charArrayToUtf8Bytes(password)
        return try {
            val builder = Argon2Parameters.Builder(Argon2Parameters.ARGON2_id)
                .withVersion(Argon2Parameters.ARGON2_VERSION_13)
                .withIterations(iterations)
                .withMemoryAsKB(memoryKb)
                .withParallelism(parallelism)
                .withSalt(salt)

            val generator = Argon2BytesGenerator()
            generator.init(builder.build())
            val kek = ByteArray(AES_KEY_SIZE_BYTES)
            generator.generateBytes(passwordBytes, kek)
            kek
        } finally {
            passwordBytes.fill(0)
        }
    }

    fun encryptAesGcm(
        key: ByteArray,
        plaintext: ByteArray,
        aad: ByteArray? = null
    ): EncryptedPayload {
        require(key.size == AES_KEY_SIZE_BYTES) { "AES-256 için 32 byte anahtar gerekir." }
        val iv = generateRandomBytes(GCM_IV_SIZE_BYTES)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val spec = GCMParameterSpec(GCM_TAG_SIZE_BITS, iv)
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), spec)
        if (aad != null) {
            cipher.updateAAD(aad)
        }
        val cipherText = cipher.doFinal(plaintext)
        return EncryptedPayload(
            ivBase64 = Base64.getEncoder().encodeToString(iv),
            cipherTextBase64 = Base64.getEncoder().encodeToString(cipherText)
        )
    }

    fun decryptAesGcm(
        key: ByteArray,
        payload: EncryptedPayload,
        aad: ByteArray? = null
    ): ByteArray {
        require(key.size == AES_KEY_SIZE_BYTES) { "AES-256 için 32 byte anahtar gerekir." }
        val iv = Base64.getDecoder().decode(payload.ivBase64)
        val cipherText = Base64.getDecoder().decode(payload.cipherTextBase64)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val spec = GCMParameterSpec(GCM_TAG_SIZE_BITS, iv)
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), spec)
        if (aad != null) {
            cipher.updateAAD(aad)
        }
        return cipher.doFinal(cipherText)
    }

    /**
     * Yeni bir Zero-Knowledge kasa konteyneri oluşturur.
     * Ana şifre hiçbir yerde saklanmaz; yalnızca rastgele DEK'i sarmalamak için kullanılır.
     */
    fun createVaultContainer(
        masterPassword: CharArray,
        plaintextJson: ByteArray
    ): Pair<VaultContainer, ByteArray> {
        val salt = generateRandomBytes(16)
        val dek = generateRandomBytes(AES_KEY_SIZE_BYTES)
        val kek = deriveKek(masterPassword, salt)
        return try {
            val headerAad = "SIFREKASAM-V1".encodeToByteArray()
            val wrappedDek = encryptAesGcm(kek, dek, headerAad)
            val encryptedData = encryptAesGcm(dek, plaintextJson, headerAad)
            val container = VaultContainer(
                version = VaultContainer.CURRENT_VERSION,
                saltBase64 = Base64.getEncoder().encodeToString(salt),
                wrappedDek = wrappedDek,
                encryptedData = encryptedData
            )
            container to dek
        } finally {
            kek.fill(0)
        }
    }

    /**
     * Kasa kilidini açar. Yanlış şifre durumunda AEAD doğrulaması başarısız olur ve exception fırlatır.
     */
    fun unlockVaultContainer(
        masterPassword: CharArray,
        container: VaultContainer
    ): Pair<ByteArray, ByteArray> {
        val salt = Base64.getDecoder().decode(container.saltBase64)
        val kek = deriveKek(
            password = masterPassword,
            salt = salt,
            memoryKb = container.argon2MemoryKb,
            iterations = container.argon2Iterations,
            parallelism = container.argon2Parallelism
        )
        return try {
            val headerAad = "SIFREKASAM-V${container.version}".encodeToByteArray()
            val dek = decryptAesGcm(kek, container.wrappedDek, headerAad)
            val plaintextJson = decryptAesGcm(dek, container.encryptedData, headerAad)
            dek to plaintextJson
        } finally {
            kek.fill(0)
        }
    }

    /**
     * Açık kasa (DEK mevcutken) yeni veriyi yeniden şifreler.
     */
    fun reEncryptData(dek: ByteArray, container: VaultContainer, newPlaintextJson: ByteArray): VaultContainer {
        val headerAad = "SIFREKASAM-V${container.version}".encodeToByteArray()
        val encryptedData = encryptAesGcm(dek, newPlaintextJson, headerAad)
        return container.copy(encryptedData = encryptedData)
    }

    /**
     * Ana şifreyi değiştirir (DEK aynı kalır, yeni salt ve yeni KEK ile yeniden sarmalanır).
     */
    fun changeMasterPassword(
        dek: ByteArray,
        newMasterPassword: CharArray,
        currentPlaintextJson: ByteArray
    ): VaultContainer {
        val newSalt = generateRandomBytes(16)
        val newKek = deriveKek(newMasterPassword, newSalt)
        return try {
            val headerAad = "SIFREKASAM-V${VaultContainer.CURRENT_VERSION}".encodeToByteArray()
            val wrappedDek = encryptAesGcm(newKek, dek, headerAad)
            val encryptedData = encryptAesGcm(dek, currentPlaintextJson, headerAad)
            VaultContainer(
                version = VaultContainer.CURRENT_VERSION,
                saltBase64 = Base64.getEncoder().encodeToString(newSalt),
                wrappedDek = wrappedDek,
                encryptedData = encryptedData
            )
        } finally {
            newKek.fill(0)
        }
    }

    /**
     * Senkronizasyon tüneli için tek kullanımlık X25519 anahtar çifti üretir.
     */
    fun generateX25519KeyPair(): X25519KeyPair {
        val priv = X25519PrivateKeyParameters(secureRandom)
        val pub = priv.generatePublicKey()
        return X25519KeyPair(priv.encoded, pub.encoded)
    }

    /**
     * X25519 + HKDF-SHA256 ile iki cihaz arasında ortak 256-bit oturum anahtarı türetir.
     */
    fun deriveSyncSessionKey(
        myPrivateKeyBytes: ByteArray,
        peerPublicKeyBytes: ByteArray,
        sessionSalt: ByteArray
    ): ByteArray {
        val priv = X25519PrivateKeyParameters(myPrivateKeyBytes, 0)
        val pub = X25519PublicKeyParameters(peerPublicKeyBytes, 0)
        val sharedSecret = ByteArray(32)
        priv.generateSecret(pub, sharedSecret, 0)

        return try {
            val hkdf = HKDFBytesGenerator(SHA256Digest())
            hkdf.init(HKDFParameters(sharedSecret, sessionSalt, "SIFREKASAM-SYNC-V1".encodeToByteArray()))
            val sessionKey = ByteArray(AES_KEY_SIZE_BYTES)
            hkdf.generateBytes(sessionKey, 0, AES_KEY_SIZE_BYTES)
            sessionKey
        } finally {
            sharedSecret.fill(0)
        }
    }

    private fun charArrayToUtf8Bytes(chars: CharArray): ByteArray {
        val charBuffer = CharBuffer.wrap(chars)
        val byteBuffer = Charsets.UTF_8.encode(charBuffer)
        val bytes = ByteArray(byteBuffer.remaining())
        byteBuffer.get(bytes)
        if (byteBuffer.hasArray()) {
            byteBuffer.array().fill(0)
        }
        return bytes
    }
}
