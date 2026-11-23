package com.bytuna.sifrekasam.platform

import androidx.compose.runtime.Composable

data class SavedBackupItem(
    val id: String,
    val displayName: String
)

@Composable
expect fun rememberVaultFileSaver(
    onResult: (Boolean, String) -> Unit
): (suggestedFileName: String, bytes: ByteArray) -> Unit

@Composable
expect fun rememberVaultFilePicker(
    onFilePicked: (ByteArray?) -> Unit
): () -> Unit

@Composable
expect fun rememberLocalBackupReader(): LocalBackupReader

interface LocalBackupReader {
    val supportsInAppList: Boolean
    fun listBackups(): List<SavedBackupItem>
    fun listCsvFiles(): List<SavedBackupItem>
    fun readBackup(item: SavedBackupItem): ByteArray?
}
