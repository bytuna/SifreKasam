package com.bytuna.sifrekasam.sync

import com.bytuna.sifrekasam.crypto.CryptoEngine
import com.bytuna.sifrekasam.crypto.EncryptedPayload
import com.bytuna.sifrekasam.model.VaultEntry
import com.bytuna.sifrekasam.platform.PlatformSecurity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.Base64

@Serializable
data class SyncQrHandshake(
    val ips: List<String>,
    val port: Int,
    val pubKeyBase64: String,
    val saltBase64: String
)

class LanSyncHost {
    private val json = Json { ignoreUnknownKeys = true }
    private var serverSocket: ServerSocket? = null

    data class HostSession(
        val handshake: SyncQrHandshake,
        val handshakeJson: String,
        val privateKey: ByteArray,
        val salt: ByteArray
    )

    fun startSession(): HostSession {
        close()
        val server = ServerSocket(0)
        server.soTimeout = 120_000 // 2 dakika bekleme
        serverSocket = server

        val kp = CryptoEngine.generateX25519KeyPair()
        val salt = CryptoEngine.generateRandomBytes(16)
        val handshake = SyncQrHandshake(
            ips = PlatformSecurity.getLocalIpAddresses(),
            port = server.localPort,
            pubKeyBase64 = Base64.getEncoder().encodeToString(kp.publicKey),
            saltBase64 = Base64.getEncoder().encodeToString(salt)
        )
        val hsJson = json.encodeToString(SyncQrHandshake.serializer(), handshake)
        return HostSession(handshake, hsJson, kp.privateKey, salt)
    }

    /**
     * Bağlanan istemciyle X25519 anahtar değişimi yapar,
     * yerel kayıtları şifreli gönderir ve karşı tarafın kayıtlarını şifreli alır.
     */
    suspend fun awaitAndExchange(
        session: HostSession,
        localEntries: List<VaultEntry>,
        onStatus: (String) -> Unit
    ): List<VaultEntry> = withContext(Dispatchers.IO) {
        val server = requireNotNull(serverSocket) { "Sunucu başlatılmadı." }
        onStatus("Diğer cihazın QR kodu okutması bekleniyor...")
        val client = server.accept()
        client.soTimeout = 30_000
        onStatus("Cihaz bağlandı, şifreli tünel kuruluyor...")

        client.use { sock ->
            val input = DataInputStream(sock.getInputStream())
            val output = DataOutputStream(sock.getOutputStream())

            val clientPubB64 = input.readUTF()
            val clientPub = Base64.getDecoder().decode(clientPubB64)
            val sessionKey = CryptoEngine.deriveSyncSessionKey(session.privateKey, clientPub, session.salt)
            try {
                val aad = "SIFREKASAM-LAN-SYNC".encodeToByteArray()

                // 1. Kendi kayıtlarımızı şifreleyip gönder
                val localJson = json.encodeToString(
                    ListSerializer(VaultEntry.serializer()),
                    localEntries
                ).encodeToByteArray()
                val encryptedLocal = CryptoEngine.encryptAesGcm(sessionKey, localJson, aad)
                output.writeUTF(json.encodeToString(EncryptedPayload.serializer(), encryptedLocal))
                output.flush()

                // 2. Karşı tarafın kayıtlarını al ve çöz
                val remoteEncryptedStr = input.readUTF()
                val remoteEncrypted = json.decodeFromString(EncryptedPayload.serializer(), remoteEncryptedStr)
                val remoteJsonBytes = CryptoEngine.decryptAesGcm(sessionKey, remoteEncrypted, aad)
                val remoteEntries = json.decodeFromString(
                    ListSerializer(VaultEntry.serializer()),
                    remoteJsonBytes.decodeToString()
                )
                onStatus("Veriler güvenli şekilde alındı (${remoteEntries.size} kayıt).")
                remoteEntries
            } finally {
                sessionKey.fill(0)
                session.privateKey.fill(0)
            }
        }
    }

    fun close() {
        try {
            serverSocket?.close()
        } catch (_: Exception) {
        }
        serverSocket = null
    }
}

object LanSyncClient {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun connectAndExchange(
        handshakeJson: String,
        localEntries: List<VaultEntry>,
        onStatus: (String) -> Unit
    ): List<VaultEntry> = withContext(Dispatchers.IO) {
        val hs = json.decodeFromString(SyncQrHandshake.serializer(), handshakeJson.trim())
        val myKp = CryptoEngine.generateX25519KeyPair()
        val hostPub = Base64.getDecoder().decode(hs.pubKeyBase64)
        val salt = Base64.getDecoder().decode(hs.saltBase64)

        var connectedSocket: Socket? = null
        for (ip in hs.ips) {
            try {
                onStatus("Bağlanılıyor: $ip:${hs.port}...")
                val s = Socket()
                s.connect(InetSocketAddress(ip, hs.port), 3000)
                connectedSocket = s
                break
            } catch (_: Exception) {
            }
        }

        val sock = connectedSocket ?: error("Aynı yerel ağda hedef cihaza ulaşılamadı (${hs.ips.joinToString()}).")
        sock.soTimeout = 30_000

        sock.use { s ->
            val input = DataInputStream(s.getInputStream())
            val output = DataOutputStream(s.getOutputStream())

            output.writeUTF(Base64.getEncoder().encodeToString(myKp.publicKey))
            output.flush()

            val sessionKey = CryptoEngine.deriveSyncSessionKey(myKp.privateKey, hostPub, salt)
            try {
                val aad = "SIFREKASAM-LAN-SYNC".encodeToByteArray()

                // 1. Sunucunun kayıtlarını al
                val remoteEncryptedStr = input.readUTF()
                val remoteEncrypted = json.decodeFromString(EncryptedPayload.serializer(), remoteEncryptedStr)
                val remoteBytes = CryptoEngine.decryptAesGcm(sessionKey, remoteEncrypted, aad)
                val remoteEntries = json.decodeFromString(
                    ListSerializer(VaultEntry.serializer()),
                    remoteBytes.decodeToString()
                )

                // 2. Kendi kayıtlarımızı gönder
                val localJson = json.encodeToString(
                    ListSerializer(VaultEntry.serializer()),
                    localEntries
                ).encodeToByteArray()
                val encryptedLocal = CryptoEngine.encryptAesGcm(sessionKey, localJson, aad)
                output.writeUTF(json.encodeToString(EncryptedPayload.serializer(), encryptedLocal))
                output.flush()

                onStatus("Senkronizasyon verisi alındı (${remoteEntries.size} kayıt).")
                remoteEntries
            } finally {
                sessionKey.fill(0)
                myKp.wipe()
            }
        }
    }
}
