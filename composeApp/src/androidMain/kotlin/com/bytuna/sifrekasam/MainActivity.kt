package com.bytuna.sifrekasam

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.fragment.app.FragmentActivity
import com.bytuna.sifrekasam.platform.PlatformSecurity
import com.bytuna.sifrekasam.storage.VaultManager

class MainActivity : FragmentActivity() {
    companion object {
        private var sharedVaultManager: VaultManager? = null
        private const val REQ_CODE_PICK_FILE = 9001
    }

    private var pendingFileCallback: ((ByteArray?) -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Ekran görüntüsü, ekran kaydı ve son uygulamalar önizlemesini engelle
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
        PlatformSecurity.init(applicationContext)
        PlatformSecurity.filePickerRequester = { callback ->
            pendingFileCallback = callback
            PlatformSecurity.suppressNextAutoLock = true
            try {
                val getIntent = Intent(Intent.ACTION_GET_CONTENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "*/*"
                }
                @Suppress("DEPRECATION")
                startActivityForResult(Intent.createChooser(getIntent, "Dosya Seç"), REQ_CODE_PICK_FILE)
            } catch (e: Exception) {
                PlatformSecurity.suppressNextAutoLock = false
                pendingFileCallback = null
                Toast.makeText(this, "Dosya seçici açılamadı: ${e.message}", Toast.LENGTH_LONG).show()
                callback(null)
            }
        }
        val vm = sharedVaultManager ?: VaultManager().also { sharedVaultManager = it }
        vm.refreshInitialState()

        setContent {
            SifreKasamApp(vaultManager = vm)
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_CODE_PICK_FILE) {
            val callback = pendingFileCallback
            pendingFileCallback = null
            val uri = if (resultCode == Activity.RESULT_OK) data?.data else null
            if (uri == null) {
                callback?.invoke(null)
                return
            }
            try {
                val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                callback?.invoke(bytes)
            } catch (e: Exception) {
                Toast.makeText(this, "Dosya okunamadı: ${e.message}", Toast.LENGTH_LONG).show()
                callback?.invoke(null)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        PlatformSecurity.suppressNextAutoLock = false
    }

    override fun onStop() {
        super.onStop()
        // Dosya seçici gibi geçici sistem pencerelerinde kilitleme; yalnızca gerçek arka planda kilitle
        if (!isChangingConfigurations && !PlatformSecurity.suppressNextAutoLock) {
            sharedVaultManager?.lock()
        }
    }
}
