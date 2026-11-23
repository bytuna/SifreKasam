package com.bytuna.sifrekasam.platform

import androidx.compose.runtime.Composable

interface BiometricController {
    val isAndroid: Boolean
    val isSupported: Boolean
    val statusHint: String
    fun isEnabled(): Boolean
    fun disable()
    fun enroll(dek: ByteArray, onResult: (Boolean, String) -> Unit)
    fun authenticateAndUnlock(onSuccess: (ByteArray) -> Unit, onError: (String) -> Unit)
}

@Composable
expect fun rememberBiometricController(): BiometricController
