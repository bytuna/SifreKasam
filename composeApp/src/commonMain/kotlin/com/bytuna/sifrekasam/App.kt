package com.bytuna.sifrekasam

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import com.bytuna.sifrekasam.platform.PlatformBackHandler
import com.bytuna.sifrekasam.platform.rememberBiometricController
import com.bytuna.sifrekasam.storage.VaultLockState
import com.bytuna.sifrekasam.storage.VaultManager
import com.bytuna.sifrekasam.ui.lock.LockScreen
import com.bytuna.sifrekasam.ui.sync.SyncScreen
import com.bytuna.sifrekasam.ui.theme.SifreKasamTheme
import com.bytuna.sifrekasam.ui.tools.ToolsScreen
import com.bytuna.sifrekasam.ui.vault.VaultHomeScreen
import kotlinx.coroutines.delay

@Composable
fun SifreKasamApp(vaultManager: VaultManager) {
    var isDarkTheme by remember { mutableStateOf(true) }
    var showSyncScreen by remember { mutableStateOf(false) }
    var showToolsScreen by remember { mutableStateOf(false) }
    var autoLockMinutes by remember { mutableStateOf(3) }
    var lastActivityMs by remember { mutableStateOf(System.currentTimeMillis()) }
    var biometricError by remember { mutableStateOf<String?>(null) }

    val biometric = rememberBiometricController()
    val lockState by vaultManager.state.collectAsState()

    // Hareketsizlik durumunda otomatik kilit
    LaunchedEffect(lockState, autoLockMinutes) {
        if (lockState is VaultLockState.Unlocked && autoLockMinutes > 0) {
            lastActivityMs = System.currentTimeMillis()
            while (true) {
                delay(10_000)
                val idleMs = System.currentTimeMillis() - lastActivityMs
                if (idleMs >= autoLockMinutes * 60_000L) {
                    vaultManager.lock()
                    break
                }
            }
        }
    }

    SifreKasamTheme(darkTheme = isDarkTheme) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent(PointerEventPass.Initial)
                            lastActivityMs = System.currentTimeMillis()
                        }
                    }
                }
        ) {
            when (val state = lockState) {
                VaultLockState.NeedsSetup -> {
                    showSyncScreen = false
                    showToolsScreen = false
                    LockScreen(
                        isSetupMode = true,
                        onUnlock = { false },
                        onCreateVault = { pwd -> vaultManager.createNewVault(pwd) }
                    )
                }

                VaultLockState.Locked -> {
                    showSyncScreen = false
                    showToolsScreen = false
                    LockScreen(
                        isSetupMode = false,
                        biometricEnabled = biometric.isEnabled(),
                        biometricError = biometricError,
                        onBiometricUnlock = {
                            biometricError = null
                            biometric.authenticateAndUnlock(
                                onSuccess = { dek ->
                                    val ok = vaultManager.unlockWithBiometricDek(dek)
                                    dek.fill(0)
                                    if (!ok) {
                                        biometricError = "Biyometrik anahtar kasayı açamadı. Ana Şifre ile giriş yapın."
                                    }
                                },
                                onError = { err -> biometricError = err }
                            )
                        },
                        onUnlock = { pwd ->
                            biometricError = null
                            vaultManager.unlock(pwd)
                        },
                        onCreateVault = {}
                    )
                }

                is VaultLockState.Unlocked -> {
                    PlatformBackHandler(enabled = showSyncScreen || showToolsScreen) {
                        showSyncScreen = false
                        showToolsScreen = false
                    }
                    when {
                        showSyncScreen -> {
                            SyncScreen(
                                localEntries = vaultManager.getAllRawEntries(),
                                onApplyMergedEntries = { merged ->
                                    vaultManager.applySyncedEntries(merged)
                                },
                                onBack = { showSyncScreen = false }
                            )
                        }
                        showToolsScreen -> {
                            ToolsScreen(
                                entries = state.entries,
                                autoLockMinutes = autoLockMinutes,
                                onAutoLockChange = { autoLockMinutes = it },
                                isAndroidDevice = biometric.isAndroid,
                                biometricSupported = biometric.isSupported,
                                biometricStatusHint = biometric.statusHint,
                                biometricEnabled = biometric.isEnabled(),
                                onToggleBiometric = { enable, callback ->
                                    if (enable) {
                                        val dekCopy = vaultManager.getActiveDekCopy()
                                        if (dekCopy != null) {
                                            biometric.enroll(dekCopy) { ok, msg ->
                                                dekCopy.fill(0)
                                                callback(ok, msg)
                                            }
                                        } else {
                                            callback(false, "Aktif kasa anahtarı bulunamadı.")
                                        }
                                    } else {
                                        biometric.disable()
                                        callback(true, "Biyometrik giriş kapatıldı.")
                                    }
                                },
                                onChangeMasterPassword = { cur, next ->
                                    val changed = vaultManager.changeMasterPassword(cur, next)
                                    changed
                                },
                                onExportBackup = { vaultManager.exportEncryptedBackup() },
                                onImportBackup = { bytes, pwd ->
                                    vaultManager.importEncryptedBackup(bytes, pwd)
                                },
                                onImportCsv = { bytes -> vaultManager.importCsvEntries(bytes) },
                                onDeleteAllEntries = { vaultManager.deleteAllEntries() },
                                onBack = { showToolsScreen = false }
                            )
                        }
                        else -> {
                            VaultHomeScreen(
                                entries = state.entries,
                                isDarkTheme = isDarkTheme,
                                onToggleTheme = { isDarkTheme = !isDarkTheme },
                                onLock = { vaultManager.lock() },
                                onSaveEntry = { entry -> vaultManager.addOrUpdateEntry(entry) },
                                onDeleteEntry = { id -> vaultManager.deleteEntry(id) },
                                onOpenSync = { showSyncScreen = true },
                                onOpenTools = { showToolsScreen = true }
                            )
                        }
                    }
                }
            }
        }
    }
}
