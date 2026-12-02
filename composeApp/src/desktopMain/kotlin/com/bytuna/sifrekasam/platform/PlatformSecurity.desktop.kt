package com.bytuna.sifrekasam.platform

import com.sun.jna.Native
import com.sun.jna.platform.win32.WinDef.HWND
import com.sun.jna.win32.StdCallLibrary
import java.awt.Desktop
import java.awt.Toolkit
import java.awt.Window
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.io.File
import java.lang.management.ManagementFactory
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.URI
import java.util.Timer
import java.util.TimerTask
import java.util.UUID

private interface User32DisplayAffinity : StdCallLibrary {
    fun SetWindowDisplayAffinity(hWnd: HWND, dwAffinity: Int): Boolean

    companion object {
        val INSTANCE: User32DisplayAffinity by lazy {
            Native.load("user32", User32DisplayAffinity::class.java)
        }
        const val WDA_EXCLUDEFROMCAPTURE = 0x00000011
    }
}

private interface Kernel32Debug : StdCallLibrary {
    fun IsDebuggerPresent(): Boolean

    companion object {
        val INSTANCE: Kernel32Debug by lazy {
            Native.load("kernel32", Kernel32Debug::class.java)
        }
    }
}

actual object PlatformSecurity {
    private var clipboardTimer: Timer? = null

    private fun appDir(): File {
        val appData = System.getenv("APPDATA") ?: System.getProperty("user.home")
        return File(appData, "SifreKasam").apply { mkdirs() }
    }

    private fun vaultFile(): File = File(appDir(), "vault.skv")

    actual fun vaultFileExists(): Boolean = vaultFile().exists()

    actual fun readVaultFile(): ByteArray? {
        val f = vaultFile()
        return if (f.exists()) f.readBytes() else null
    }

    actual fun writeVaultFile(data: ByteArray) {
        val target = vaultFile()
        val tmp = File(appDir(), "vault.skv.tmp")
        tmp.writeBytes(data)
        if (!tmp.renameTo(target)) {
            target.writeBytes(data)
            tmp.delete()
        }
    }

    actual fun copySensitiveText(label: String, text: String, autoClearSeconds: Int) {
        val clipboard = Toolkit.getDefaultToolkit().systemClipboard
        clipboard.setContents(StringSelection(text), null)

        clipboardTimer?.cancel()
        clipboardTimer = Timer(true).apply {
            schedule(object : TimerTask() {
                override fun run() {
                    try {
                        val current = clipboard.getData(DataFlavor.stringFlavor) as? String
                        if (current == text) {
                            clipboard.setContents(StringSelection(""), null)
                        }
                    } catch (_: Exception) {
                    }
                }
            }, autoClearSeconds * 1000L)
        }
    }

    actual fun isDebuggerOrTamperingDetected(): Boolean {
        val jdwp = ManagementFactory.getRuntimeMXBean().inputArguments.any {
            it.contains("jdwp", ignoreCase = true)
        }
        if (jdwp) return true
        return try {
            Kernel32Debug.INSTANCE.IsDebuggerPresent()
        } catch (_: Throwable) {
            false
        }
    }

    actual fun getOrCreateDeviceId(): String {
        val metaFile = File(appDir(), "device.id")
        if (metaFile.exists()) {
            val id = metaFile.readText().trim()
            if (id.isNotEmpty()) return id
        }
        val created = "WIN-" + UUID.randomUUID().toString().take(8).uppercase()
        metaFile.writeText(created)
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
        try {
            val normalized = if (url.startsWith("http://") || url.startsWith("https://")) {
                url
            } else {
                "https://$url"
            }
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().browse(URI(normalized))
            }
        } catch (_: Exception) {
        }
    }

    actual fun openAppOrUrl(packageNames: List<String>, fallbackUrl: String) {
        if (fallbackUrl.isNotBlank()) {
            openUrlSafely(fallbackUrl)
        }
    }

    /**
     * Windows penceresini ekran görüntüsü ve ekran kaydı yazılımlarından gizler.
     */
    fun protectWindowFromCapture(window: Window) {
        try {
            val ptr = Native.getWindowPointer(window)
            val hwnd = HWND(ptr)
            User32DisplayAffinity.INSTANCE.SetWindowDisplayAffinity(
                hwnd,
                User32DisplayAffinity.WDA_EXCLUDEFROMCAPTURE
            )
        } catch (_: Throwable) {
        }
    }
}
