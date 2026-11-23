package com.bytuna.sifrekasam.platform

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val KEYSTORE_ALIAS = "SifreKasamBioKey"
private const val PREFS_NAME = "sk_bio"
private const val PREF_ENC_DEK = "enc_dek"
private const val PREF_ENC_IV = "enc_iv"

@Composable
actual fun rememberBiometricController(): BiometricController {
    val context = LocalContext.current
    return remember(context) { AndroidBiometricController(context) }
}

private class AndroidBiometricController(private val context: Context) : BiometricController {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override val isAndroid: Boolean = true

    override val isSupported: Boolean
        get() {
            val bm = BiometricManager.from(context)
            val strong = bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            val weak = bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK)
            return strong == BiometricManager.BIOMETRIC_SUCCESS ||
                weak == BiometricManager.BIOMETRIC_SUCCESS
        }

    override val statusHint: String
        get() {
            val bm = BiometricManager.from(context)
            return when (bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK)) {
                BiometricManager.BIOMETRIC_SUCCESS ->
                    "Anahtarınız Android Keystore donanım çipinde biyometrik doğrulamayla korunur."
                BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED ->
                    "Cihazınızda kayıtlı parmak izi veya yüz tanıma yok. Telefon Ayarları'ndan ekleyin."
                BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE ->
                    "Bu cihazda biyometrik donanım bulunamadı."
                else ->
                    "Biyometrik doğrulama şu anda kullanılamıyor."
            }
        }

    override fun isEnabled(): Boolean {
        return isSupported &&
            prefs.contains(PREF_ENC_DEK) &&
            prefs.contains(PREF_ENC_IV)
    }

    override fun disable() {
        prefs.edit().clear().apply()
        try {
            val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            if (ks.containsAlias(KEYSTORE_ALIAS)) {
                ks.deleteEntry(KEYSTORE_ALIAS)
            }
        } catch (_: Exception) {
        }
    }

    private fun hasStrongBiometric(): Boolean {
        return BiometricManager.from(context)
            .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) ==
            BiometricManager.BIOMETRIC_SUCCESS
    }

    override fun enroll(dek: ByteArray, onResult: (Boolean, String) -> Unit) {
        val activity = context as? FragmentActivity
        if (activity == null) {
            onResult(false, "Biyometrik ekran başlatılamadı.")
            return
        }
        try {
            val useStrong = hasStrongBiometric()
            val secretKey = generateOrGetKey(recreate = true, requireUserAuth = useStrong)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
                init(Cipher.ENCRYPT_MODE, secretKey)
            }
            val authenticators = if (useStrong) {
                BiometricManager.Authenticators.BIOMETRIC_STRONG
            } else {
                BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK
            }
            val promptInfo = BiometricPrompt.PromptInfo.Builder()
                .setTitle("Biyometrik Girişi Etkinleştir")
                .setSubtitle("Parmak izi veya yüz tanıma ile doğrulayın")
                .setNegativeButtonText("İptal")
                .setAllowedAuthenticators(authenticators)
                .build()

            val prompt = BiometricPrompt(
                activity,
                ContextCompat.getMainExecutor(activity),
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        try {
                            val authedCipher = result.cryptoObject?.cipher ?: cipher
                            val encrypted = authedCipher.doFinal(dek)
                            val iv = authedCipher.iv
                            prefs.edit()
                                .putString(PREF_ENC_DEK, Base64.encodeToString(encrypted, Base64.NO_WRAP))
                                .putString(PREF_ENC_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
                                .apply()
                            onResult(true, "Parmak izi / yüz tanıma ile giriş aktif edildi.")
                        } catch (e: Exception) {
                            onResult(false, "Anahtar şifrelenemedi: ${e.message}")
                        }
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        onResult(false, errString.toString())
                    }
                }
            )
            if (useStrong) {
                prompt.authenticate(promptInfo, BiometricPrompt.CryptoObject(cipher))
            } else {
                prompt.authenticate(promptInfo)
            }
        } catch (e: Exception) {
            onResult(false, "Biyometrik kurulum hatası: ${e.message}")
        }
    }

    override fun authenticateAndUnlock(
        onSuccess: (ByteArray) -> Unit,
        onError: (String) -> Unit
    ) {
        val activity = context as? FragmentActivity
        if (activity == null) {
            onError("Aktivite bulunamadı.")
            return
        }
        val encDekStr = prefs.getString(PREF_ENC_DEK, null)
        val encIvStr = prefs.getString(PREF_ENC_IV, null)
        if (encDekStr == null || encIvStr == null) {
            onError("Biyometrik kayıt bulunamadı.")
            return
        }

        try {
            val useStrong = hasStrongBiometric()
            val secretKey = generateOrGetKey(recreate = false, requireUserAuth = useStrong)
            val iv = Base64.decode(encIvStr, Base64.NO_WRAP)
            val encDek = Base64.decode(encDekStr, Base64.NO_WRAP)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
                init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
            }
            val authenticators = if (useStrong) {
                BiometricManager.Authenticators.BIOMETRIC_STRONG
            } else {
                BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK
            }

            val promptInfo = BiometricPrompt.PromptInfo.Builder()
                .setTitle("Şifre Kasam")
                .setSubtitle("Kasayı açmak için parmak izi veya yüzünüzü okutun")
                .setNegativeButtonText("Ana Şifre Kullan")
                .setAllowedAuthenticators(authenticators)
                .build()

            val prompt = BiometricPrompt(
                activity,
                ContextCompat.getMainExecutor(activity),
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        try {
                            val authedCipher = result.cryptoObject?.cipher ?: cipher
                            val dek = authedCipher.doFinal(encDek)
                            onSuccess(dek)
                        } catch (e: Exception) {
                            onError("Kasa anahtarı çözülemedi. Lütfen Ana Şifre ile girin.")
                        }
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        if (errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                            errorCode != BiometricPrompt.ERROR_USER_CANCELED
                        ) {
                            onError(errString.toString())
                        }
                    }
                }
            )
            if (useStrong) {
                prompt.authenticate(promptInfo, BiometricPrompt.CryptoObject(cipher))
            } else {
                prompt.authenticate(promptInfo)
            }
        } catch (_: KeyPermanentlyInvalidatedException) {
            disable()
            onError("Cihaz biyometrik verileri değiştiği için güvenlik nedeniyle Ana Şifre ile giriş yapın.")
        } catch (e: Exception) {
            onError("Biyometrik doğrulama başlatılamadı: ${e.message}")
        }
    }

    private fun generateOrGetKey(recreate: Boolean, requireUserAuth: Boolean): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        if (!recreate && ks.containsAlias(KEYSTORE_ALIAS)) {
            return ks.getKey(KEYSTORE_ALIAS, null) as SecretKey
        }
        val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        val spec = KeyGenParameterSpec.Builder(
            KEYSTORE_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setUserAuthenticationRequired(requireUserAuth)
            .setInvalidatedByBiometricEnrollment(requireUserAuth)
            .build()
        keyGen.init(spec)
        return keyGen.generateKey()
    }
}
