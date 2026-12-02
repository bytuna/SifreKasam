package com.bytuna.sifrekasam.platform

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Debug
import android.os.Handler
import android.os.Looper
import android.os.PersistableBundle
import java.io.File
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.UUID

actual object PlatformSecurity {
    private var appContext: Context? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var clearRunnable: Runnable? = null

    @Volatile
    var suppressNextAutoLock: Boolean = false

    var filePickerRequester: (((ByteArray?) -> Unit) -> Unit)? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    private fun ctx(): Context =
        requireNotNull(appContext) { "PlatformSecurity.init(context) çağrılmadı." }

    private fun vaultFile(): File = File(ctx().filesDir, "vault.skv")

    actual fun vaultFileExists(): Boolean = vaultFile().exists()

    actual fun readVaultFile(): ByteArray? {
        val f = vaultFile()
        return if (f.exists()) f.readBytes() else null
    }

    actual fun writeVaultFile(data: ByteArray) {
        val target = vaultFile()
        val tmp = File(ctx().filesDir, "vault.skv.tmp")
        tmp.writeBytes(data)
        if (!tmp.renameTo(target)) {
            target.writeBytes(data)
            tmp.delete()
        }
    }

    actual fun copySensitiveText(label: String, text: String, autoClearSeconds: Int) {
        val clipboard = ctx().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText(label, text)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            clip.description.extras = PersistableBundle().apply {
                putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
            }
        }
        clipboard.setPrimaryClip(clip)

        clearRunnable?.let { mainHandler.removeCallbacks(it) }
        val runnable = Runnable {
            val current = clipboard.primaryClip?.getItemAt(0)?.text?.toString()
            if (current == text) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    clipboard.clearPrimaryClip()
                } else {
                    clipboard.setPrimaryClip(ClipData.newPlainText("", ""))
                }
            }
        }
        clearRunnable = runnable
        mainHandler.postDelayed(runnable, autoClearSeconds * 1000L)
    }

    actual fun isDebuggerOrTamperingDetected(): Boolean {
        if (Debug.isDebuggerConnected() || Debug.waitingForDebugger()) return true
        return try {
            val status = File("/proc/self/status").readText()
            val tracerLine = status.lines().firstOrNull { it.startsWith("TracerPid:") }
            val pid = tracerLine?.substringAfter(":")?.trim()?.toIntOrNull() ?: 0
            pid != 0
        } catch (_: Exception) {
            false
        }
    }

    actual fun getOrCreateDeviceId(): String {
        val prefs = ctx().getSharedPreferences("sk_meta", Context.MODE_PRIVATE)
        val existing = prefs.getString("device_id", null)
        if (!existing.isNullOrBlank()) return existing
        val created = "AND-" + UUID.randomUUID().toString().take(8).uppercase()
        prefs.edit().putString("device_id", created).apply()
        return created
    }

    actual fun getLocalIpAddresses(): List<String> {
        val result = mutableListOf<String>()
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
                val addrs = iface.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        result.add(addr.hostAddress ?: continue)
                    }
                }
            }
        } catch (_: Exception) {
        }
        return result
    }

    actual fun openUrlSafely(url: String) {
        val normalized = if (url.startsWith("http://") || url.startsWith("https://")) {
            url
        } else {
            "https://$url"
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        ctx().startActivity(intent)
    }

    actual fun openAppOrUrl(packageNames: List<String>, fallbackUrl: String) {
        val pm = ctx().packageManager
        for (pkg in packageNames) {
            val launchIntent = pm.getLaunchIntentForPackage(pkg)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                ctx().startActivity(launchIntent)
                return
            }
        }
        if (fallbackUrl.isNotBlank()) {
            openUrlSafely(fallbackUrl)
        }
    }
}
