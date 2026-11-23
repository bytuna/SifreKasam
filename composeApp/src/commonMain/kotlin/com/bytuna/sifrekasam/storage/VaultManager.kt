package com.bytuna.sifrekasam.storage

import com.bytuna.sifrekasam.crypto.CryptoEngine
import com.bytuna.sifrekasam.crypto.VaultContainer
import com.bytuna.sifrekasam.model.VaultData
import com.bytuna.sifrekasam.model.VaultEntry
import com.bytuna.sifrekasam.platform.PlatformSecurity
import com.bytuna.sifrekasam.sync.SyncEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import java.util.UUID

sealed interface VaultLockState {
    data object NeedsSetup : VaultLockState
    data object Locked : VaultLockState
    data class Unlocked(
        val entries: List<VaultEntry>,
        val lastSyncedAt: Long
    ) : VaultLockState
}

class VaultManager {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private var activeDek: ByteArray? = null
    private var activeContainer: VaultContainer? = null
    private var vaultData: VaultData = VaultData()

    private val _state = MutableStateFlow<VaultLockState>(
        if (PlatformSecurity.vaultFileExists()) VaultLockState.Locked else VaultLockState.NeedsSetup
    )
    val state: StateFlow<VaultLockState> = _state.asStateFlow()

    fun refreshInitialState() {
        if (activeDek == null) {
            _state.value = if (PlatformSecurity.vaultFileExists()) {
                VaultLockState.Locked
            } else {
                VaultLockState.NeedsSetup
            }
        }
    }

    fun createNewVault(masterPassword: CharArray) {
        val deviceId = PlatformSecurity.getOrCreateDeviceId()
        val initialData = VaultData(entries = emptyList(), deviceId = deviceId)
        val rawJson = json.encodeToString(VaultData.serializer(), initialData).encodeToByteArray()

        val (container, dek) = CryptoEngine.createVaultContainer(masterPassword, rawJson)
        saveContainerToDisk(container)

        activeDek?.fill(0)
        activeDek = dek
        activeContainer = container
        vaultData = initialData
        emitUnlocked()
    }

    fun unlock(masterPassword: CharArray): Boolean {
        val rawContainer = PlatformSecurity.readVaultFile() ?: return false
        return try {
            val container = json.decodeFromString(
                VaultContainer.serializer(),
                rawContainer.decodeToString()
            )
            val (dek, plaintextBytes) = CryptoEngine.unlockVaultContainer(masterPassword, container)
            val decoded = json.decodeFromString(
                VaultData.serializer(),
                plaintextBytes.decodeToString()
            )
            plaintextBytes.fill(0)

            activeDek?.fill(0)
            activeDek = dek
            activeContainer = container
            vaultData = if (decoded.deviceId.isBlank()) {
                decoded.copy(deviceId = PlatformSecurity.getOrCreateDeviceId())
            } else {
                decoded
            }
            emitUnlocked()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun getActiveDekCopy(): ByteArray? = activeDek?.copyOf()

    fun unlockWithBiometricDek(dek: ByteArray): Boolean {
        val rawContainer = PlatformSecurity.readVaultFile() ?: return false
        return try {
            val container = json.decodeFromString(
                VaultContainer.serializer(),
                rawContainer.decodeToString()
            )
            val headerAad = "SIFREKASAM-V${container.version}".encodeToByteArray()
            val plaintextBytes = CryptoEngine.decryptAesGcm(dek, container.encryptedData, headerAad)
            val decoded = json.decodeFromString(
                VaultData.serializer(),
                plaintextBytes.decodeToString()
            )
            plaintextBytes.fill(0)

            activeDek?.fill(0)
            activeDek = dek.copyOf()
            activeContainer = container
            vaultData = if (decoded.deviceId.isBlank()) {
                decoded.copy(deviceId = PlatformSecurity.getOrCreateDeviceId())
            } else {
                decoded
            }
            emitUnlocked()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun lock() {
        activeDek?.fill(0)
        activeDek = null
        activeContainer = null
        vaultData = VaultData()
        _state.value = if (PlatformSecurity.vaultFileExists()) {
            VaultLockState.Locked
        } else {
            VaultLockState.NeedsSetup
        }
    }

    fun addOrUpdateEntry(entry: VaultEntry) {
        val dek = activeDek ?: return
        val container = activeContainer ?: return
        val now = System.currentTimeMillis()

        val normalized = if (entry.id.isBlank()) {
            entry.copy(
                id = UUID.randomUUID().toString(),
                createdAt = now,
                updatedAt = now
            )
        } else {
            entry.copy(updatedAt = now)
        }

        val currentList = vaultData.entries.toMutableList()
        val idx = currentList.indexOfFirst { it.id == normalized.id }
        if (idx >= 0) {
            currentList[idx] = normalized
        } else {
            currentList.add(0, normalized)
        }

        persistUpdatedData(dek, container, vaultData.copy(entries = currentList))
    }

    fun deleteEntry(entryId: String) {
        val dek = activeDek ?: return
        val container = activeContainer ?: return
        val now = System.currentTimeMillis()
        val updated = vaultData.entries.map {
            if (it.id == entryId) it.copy(isDeleted = true, updatedAt = now) else it
        }
        persistUpdatedData(dek, container, vaultData.copy(entries = updated))
    }

    fun deleteAllEntries() {
        val dek = activeDek ?: return
        val container = activeContainer ?: return
        val now = System.currentTimeMillis()
        val updated = vaultData.entries.map {
            if (!it.isDeleted) it.copy(isDeleted = true, updatedAt = now) else it
        }
        persistUpdatedData(dek, container, vaultData.copy(entries = updated))
    }

    fun getAllRawEntries(): List<VaultEntry> = vaultData.entries

    fun applySyncedEntries(mergedEntries: List<VaultEntry>) {
        val dek = activeDek ?: return
        val container = activeContainer ?: return
        val now = System.currentTimeMillis()
        persistUpdatedData(
            dek,
            container,
            vaultData.copy(entries = mergedEntries, lastSyncedAt = now)
        )
    }

    /**
     * Mevcut ana şifreyi doğrular ve yeni ana şifre ile kasayı yeniden mühürler.
     */
    fun changeMasterPassword(currentPassword: CharArray, newPassword: CharArray): Boolean {
        val dek = activeDek ?: return false
        val container = activeContainer ?: return false
        return try {
            val (verifiedDek, _) = CryptoEngine.unlockVaultContainer(currentPassword, container)
            val match = verifiedDek.contentEquals(dek)
            verifiedDek.fill(0)
            if (!match) return false

            val rawJson = json.encodeToString(VaultData.serializer(), vaultData).encodeToByteArray()
            val newContainer = CryptoEngine.changeMasterPassword(dek, newPassword, rawJson)
            rawJson.fill(0)
            saveContainerToDisk(newContainer)
            activeContainer = newContainer
            true
        } catch (_: Exception) {
            false
        }
    }

    fun exportEncryptedBackup(): ByteArray? {
        return PlatformSecurity.readVaultFile()
    }

    /**
     * Şifreli .skv yedeğini kendi ana şifresiyle çözer ve mevcut kasaya akıllı birleştirme ile aktarır.
     */
    fun importEncryptedBackup(backupBytes: ByteArray, backupPassword: CharArray): Triple<Int, Int, Int>? {
        val dek = activeDek ?: return null
        val container = activeContainer ?: return null
        return try {
            val backupContainer = json.decodeFromString(
                VaultContainer.serializer(),
                backupBytes.decodeToString()
            )
            val (backupDek, plaintextBytes) = CryptoEngine.unlockVaultContainer(backupPassword, backupContainer)
            backupDek.fill(0)
            val backupData = json.decodeFromString(
                VaultData.serializer(),
                plaintextBytes.decodeToString()
            )
            plaintextBytes.fill(0)

            val currentById = vaultData.entries.associateBy { it.id }.toMutableMap()
            val activeSigs = vaultData.entries
                .filter { !it.isDeleted }
                .flatMap { it.duplicateSignatures() }
                .toMutableSet()

            var restoredCount = 0
            var duplicateCount = 0
            val activeInBackup = backupData.entries.filter { !it.isDeleted }

            for (entry in activeInBackup) {
                val existing = currentById[entry.id]
                when {
                    existing == null -> {
                        val sigs = entry.duplicateSignatures()
                        if (sigs.any { it in activeSigs }) {
                            duplicateCount++
                        } else {
                            currentById[entry.id] = entry
                            activeSigs.addAll(sigs)
                            restoredCount++
                        }
                    }
                    existing.isDeleted -> {
                        // Silinmiş kayıt yedekten geri yükleniyor
                        currentById[entry.id] = entry.copy(
                            isDeleted = false,
                            updatedAt = System.currentTimeMillis()
                        )
                        activeSigs.addAll(entry.duplicateSignatures())
                        restoredCount++
                    }
                    else -> {
                        duplicateCount++
                    }
                }
            }

            persistUpdatedData(dek, container, vaultData.copy(entries = currentById.values.toList()))
            Triple(restoredCount, duplicateCount, activeInBackup.size)
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Tarayıcıdan (Chrome/Edge/Bitwarden) dışa aktarılan CSV şifrelerini içe aktarır.
     */
    fun importCsvEntries(csvBytes: ByteArray): Pair<Int, Int> {
        val dek = activeDek ?: return 0 to 0
        val container = activeContainer ?: return 0 to 0
        val parsed = CsvImporter.parseBrowserCsv(csvBytes.decodeToString())
        if (parsed.isEmpty()) return 0 to 0

        val plan = SyncEngine.computeSyncPlan(vaultData.entries, parsed)
        persistUpdatedData(dek, container, vaultData.copy(entries = plan.baseMerged))
        return plan.autoAddedCount to plan.duplicateWarnings.size
    }

    private fun persistUpdatedData(
        dek: ByteArray,
        container: VaultContainer,
        newData: VaultData
    ) {
        val rawJson = json.encodeToString(VaultData.serializer(), newData).encodeToByteArray()
        val updatedContainer = CryptoEngine.reEncryptData(dek, container, rawJson)
        rawJson.fill(0)
        saveContainerToDisk(updatedContainer)
        activeContainer = updatedContainer
        vaultData = newData
        emitUnlocked()
    }

    private fun saveContainerToDisk(container: VaultContainer) {
        val serialized = json.encodeToString(VaultContainer.serializer(), container).encodeToByteArray()
        PlatformSecurity.writeVaultFile(serialized)
    }

    private fun emitUnlocked() {
        _state.value = VaultLockState.Unlocked(
            entries = vaultData.entries.filter { !it.isDeleted }.sortedByDescending { it.isFavorite },
            lastSyncedAt = vaultData.lastSyncedAt
        )
    }
}
