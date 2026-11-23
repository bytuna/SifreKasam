package com.bytuna.sifrekasam.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
actual fun rememberBiometricController(): BiometricController {
    return remember {
        object : BiometricController {
            override val isAndroid: Boolean = false
            override val isSupported: Boolean = false
            override val statusHint: String = "Yalnızca Android cihazlarda desteklenir."
            override fun isEnabled(): Boolean = false
            override fun disable() = Unit
            override fun enroll(dek: ByteArray, onResult: (Boolean, String) -> Unit) {
                onResult(false, "Masaüstünde desteklenmiyor.")
            }
            override fun authenticateAndUnlock(onSuccess: (ByteArray) -> Unit, onError: (String) -> Unit) = Unit
        }
    }
}
