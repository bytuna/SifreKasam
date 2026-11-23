package com.bytuna.sifrekasam.ui.lock

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bytuna.sifrekasam.AppInfo
import com.bytuna.sifrekasam.platform.PlatformSecurity
import com.bytuna.sifrekasam.ui.components.KasaLogo
import com.bytuna.sifrekasam.ui.theme.KasaColors

@Composable
fun LockScreen(
    isSetupMode: Boolean,
    biometricEnabled: Boolean = false,
    biometricError: String? = null,
    onBiometricUnlock: () -> Unit = {},
    onUnlock: (CharArray) -> Boolean,
    onCreateVault: (CharArray) -> Unit
) {
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isBusy by remember { mutableStateOf(false) }
    val debuggerDetected = remember { PlatformSecurity.isDebuggerOrTamperingDetected() }

    LaunchedEffect(isSetupMode, biometricEnabled) {
        if (!isSetupMode && biometricEnabled) {
            onBiometricUnlock()
        }
    }

    fun submit() {
        errorMessage = null
        if (password.length < 8 && isSetupMode) {
            errorMessage = "Ana şifre en az 8 karakter olmalıdır."
            return
        }
        if (isSetupMode && password != confirmPassword) {
            errorMessage = "Girdiğiniz şifreler eşleşmiyor."
            return
        }
        if (password.isEmpty()) {
            errorMessage = "Lütfen ana şifrenizi girin."
            return
        }

        isBusy = true
        val chars = password.toCharArray()
        try {
            if (isSetupMode) {
                onCreateVault(chars)
                password = ""
                confirmPassword = ""
            } else {
                val ok = onUnlock(chars)
                if (!ok) {
                    errorMessage = "Ana şifre hatalı veya kasa çözülemedi."
                } else {
                    password = ""
                }
            }
        } finally {
            chars.fill('\u0000')
            isBusy = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp)),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                KasaLogo(size = 84.dp)

                Text(
                    text = if (isSetupMode) "Yeni Kasa Oluştur" else "Şifre Kasam",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = if (isSetupMode) {
                        "Zero-Knowledge koruma: Ana şifreniz hiçbir yerde saklanmaz. Unutulursa veriler kurtarılamaz."
                    } else {
                        "Verilerinizi çözmek için Ana Şifrenizi girin. İnternet bağlantısı kullanılmaz."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                if (debuggerDetected) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(KasaColors.CrimsonAlert.copy(alpha = 0.14f))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = KasaColors.CrimsonAlert)
                        Text(
                            text = "Uyarı: Debug/inceleme ortamı tespit edildi. Hassas verileri açmadan önce kontrol edin.",
                            style = MaterialTheme.typography.labelSmall,
                            color = KasaColors.CrimsonAlert
                        )
                    }
                }

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; errorMessage = null },
                    label = { Text("Ana Şifre") },
                    singleLine = true,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = if (isSetupMode) ImeAction.Next else ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { if (!isSetupMode) submit() }),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Göster/Gizle"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                if (isSetupMode) {
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it; errorMessage = null },
                        label = { Text("Ana Şifre (Tekrar)") },
                        singleLine = true,
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { submit() }),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                }

                val displayError = errorMessage ?: biometricError
                if (displayError != null) {
                    Text(
                        text = displayError,
                        color = KasaColors.CrimsonAlert,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center
                    )
                }

                Button(
                    onClick = { submit() },
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text(
                            text = if (isSetupMode) "Kasayı Oluştur ve Kilitle" else "Kasayı Aç",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (!isSetupMode && biometricEnabled) {
                    OutlinedButton(
                        onClick = onBiometricUnlock,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fingerprint,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Parmak İzi / Yüz Tanıma ile Aç")
                    }
                }

                Spacer(Modifier.height(4.dp))
                Text(
                    text = AppInfo.FOOTER_TEXT,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                )
            }
        }
    }
}
