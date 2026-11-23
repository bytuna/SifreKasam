package com.bytuna.sifrekasam.platform

import android.app.Activity
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
actual fun rememberVaultFileSaver(
    onResult: (Boolean, String) -> Unit
): (suggestedFileName: String, bytes: ByteArray) -> Unit {
    val context = LocalContext.current
    var pendingBytes by remember { mutableStateOf<ByteArray?>(null) }

    val legacyLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val data = pendingBytes
        pendingBytes = null
        if (uri != null && data != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { it.write(data) }
                onResult(true, "Yedek dosyası kaydedildi.")
            } catch (e: Exception) {
                onResult(false, "Kaydetme hatası: ${e.message}")
            }
        }
    }

    return { suggestedFileName, bytes ->
        val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.getDefault()).format(Date())
        val base = suggestedFileName.substringBeforeLast(".")
        val ext = suggestedFileName.substringAfterLast(".", "skv")
        val datedName = "${base}-${stamp}.${ext}"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, datedName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/octet-stream")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/SifreKasam")
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    resolver.openOutputStream(uri)?.use { it.write(bytes) }
                    onResult(true, "Yedek kaydedildi: İndirilenler/SifreKasam/$datedName")
                } else {
                    onResult(false, "İndirilenler klasörüne yazılamadı.")
                }
            } catch (e: Exception) {
                onResult(false, "Yedekleme hatası: ${e.message}")
            }
        } else {
            PlatformSecurity.suppressNextAutoLock = true
            pendingBytes = bytes
            legacyLauncher.launch(datedName)
        }
    }
}

@Composable
actual fun rememberVaultFilePicker(
    onFilePicked: (ByteArray?) -> Unit
): () -> Unit {
    val currentCallback by rememberUpdatedState(onFilePicked)
    return {
        val requester = PlatformSecurity.filePickerRequester
        if (requester != null) {
            requester { bytes -> currentCallback(bytes) }
        } else {
            currentCallback(null)
        }
    }
}

@Composable
actual fun rememberLocalBackupReader(): LocalBackupReader {
    val context = LocalContext.current
    return remember(context) { AndroidLocalBackupReader(context) }
}

private class AndroidLocalBackupReader(private val context: Context) : LocalBackupReader {
    override val supportsInAppList: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

    override fun listBackups(): List<SavedBackupItem> = queryDownloadsByExt("%.skv")

    override fun listCsvFiles(): List<SavedBackupItem> = queryDownloadsByExt("%.csv")

    private fun queryDownloadsByExt(pattern: String): List<SavedBackupItem> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return emptyList()
        val list = mutableListOf<SavedBackupItem>()
        try {
            val projection = arrayOf(
                MediaStore.Downloads._ID,
                MediaStore.Downloads.DISPLAY_NAME
            )
            val selection = "${MediaStore.Downloads.DISPLAY_NAME} LIKE ?"
            val args = arrayOf(pattern)
            val sortOrder = "${MediaStore.Downloads.DATE_MODIFIED} DESC"
            context.contentResolver.query(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                args,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Downloads._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Downloads.DISPLAY_NAME)
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val name = cursor.getString(nameCol) ?: "dosya"
                    list.add(SavedBackupItem(id = id.toString(), displayName = name))
                }
            }
        } catch (_: Exception) {
        }
        return list
    }

    override fun readBackup(item: SavedBackupItem): ByteArray? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        return try {
            val id = item.id.toLongOrNull() ?: return null
            val uri = ContentUris.withAppendedId(MediaStore.Downloads.EXTERNAL_CONTENT_URI, id)
            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        } catch (_: Exception) {
            null
        }
    }
}
