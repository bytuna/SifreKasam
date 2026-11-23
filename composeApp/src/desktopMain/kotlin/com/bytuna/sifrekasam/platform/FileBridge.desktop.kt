package com.bytuna.sifrekasam.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.awt.FileDialog
import java.awt.Frame
import java.io.File

@Composable
actual fun rememberVaultFileSaver(
    onResult: (Boolean, String) -> Unit
): (suggestedFileName: String, bytes: ByteArray) -> Unit {
    return { suggestedFileName, bytes ->
        val dialog = FileDialog(null as Frame?, "Yedeği Kaydet", FileDialog.SAVE).apply {
            file = suggestedFileName
            isVisible = true
        }
        val dir = dialog.directory
        val name = dialog.file
        if (dir != null && name != null) {
            try {
                File(dir, name).writeBytes(bytes)
                onResult(true, "Yedek kaydedildi: $name")
            } catch (e: Exception) {
                onResult(false, "Kaydetme hatası: ${e.message}")
            }
        }
    }
}

@Composable
actual fun rememberVaultFilePicker(
    onFilePicked: (ByteArray?) -> Unit
): () -> Unit {
    return {
        val dialog = FileDialog(null as Frame?, "Dosya Seç", FileDialog.LOAD).apply {
            isVisible = true
        }
        val dir = dialog.directory
        val name = dialog.file
        if (dir != null && name != null) {
            try {
                onFilePicked(File(dir, name).readBytes())
            } catch (_: Exception) {
                onFilePicked(null)
            }
        } else {
            onFilePicked(null)
        }
    }
}

@Composable
actual fun rememberLocalBackupReader(): LocalBackupReader {
    return remember {
        object : LocalBackupReader {
            override val supportsInAppList: Boolean = false
            override fun listBackups(): List<SavedBackupItem> = emptyList()
            override fun listCsvFiles(): List<SavedBackupItem> = emptyList()
            override fun readBackup(item: SavedBackupItem): ByteArray? = null
        }
    }
}
