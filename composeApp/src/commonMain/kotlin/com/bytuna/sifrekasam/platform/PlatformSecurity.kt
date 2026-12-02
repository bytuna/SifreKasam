package com.bytuna.sifrekasam.platform

expect object PlatformSecurity {
    fun vaultFileExists(): Boolean
    fun readVaultFile(): ByteArray?
    fun writeVaultFile(data: ByteArray)
    fun copySensitiveText(label: String, text: String, autoClearSeconds: Int = 30)
    fun isDebuggerOrTamperingDetected(): Boolean
    fun getOrCreateDeviceId(): String
    fun getLocalIpAddresses(): List<String>
    fun openUrlSafely(url: String)
    fun openAppOrUrl(packageNames: List<String>, fallbackUrl: String)
}
