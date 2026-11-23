package com.bytuna.sifrekasam.ui.tools

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.bytuna.sifrekasam.AppInfo
import com.bytuna.sifrekasam.model.VaultEntry
import com.bytuna.sifrekasam.platform.SavedBackupItem
import com.bytuna.sifrekasam.platform.rememberLocalBackupReader
import com.bytuna.sifrekasam.platform.rememberVaultFilePicker
import com.bytuna.sifrekasam.platform.rememberVaultFileSaver
import com.bytuna.sifrekasam.storage.SecurityAudit
import com.bytuna.sifrekasam.ui.theme.KasaColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolsScreen(
    entries: List<VaultEntry>,
    autoLockMinutes: Int,
    onAutoLockChange: (Int) -> Unit,
    isAndroidDevice: Boolean,
    biometricSupported: Boolean,
    biometricStatusHint: String,
    biometricEnabled: Boolean,
    onToggleBiometric: (Boolean, (Boolean, String) -> Unit) -> Unit,
    onChangeMasterPassword: (CharArray, CharArray) -> Boolean,
    onExportBackup: () -> ByteArray?,
    onImportBackup: (ByteArray, CharArray) -> Triple<Int, Int, Int>?,
    onImportCsv: (ByteArray) -> Pair<Int, Int>,
    onDeleteAllEntries: () -> Unit,
    onBack: () -> Unit
) {
    val audit = remember(entries) { SecurityAudit.analyze(entries) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var bioSwitchState by remember(biometricEnabled) { mutableStateOf(biometricEnabled) }
    var showDeleteAllConfirm by remember { mutableStateOf(false) }
    var expandWeakList by remember { mutableStateOf(false) }
    var expandReusedList by remember { mutableStateOf(false) }

    var currentPwd by remember { mutableStateOf("") }
    var newPwd by remember { mutableStateOf("") }
    var confirmNewPwd by remember { mutableStateOf("") }

    var pendingBackupBytes by remember { mutableStateOf<ByteArray?>(null) }
    var backupPwdInput by remember { mutableStateOf("") }
    var showInAppBackupPicker by remember { mutableStateOf(false) }
    var showInAppCsvPicker by remember { mutableStateOf(false) }
    var savedBackupsList by remember { mutableStateOf<List<SavedBackupItem>>(emptyList()) }
    var savedCsvList by remember { mutableStateOf<List<SavedBackupItem>>(emptyList()) }
    val localBackupReader = rememberLocalBackupReader()

    fun showMsg(msg: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    val saveBackupLauncher = rememberVaultFileSaver { ok, msg ->
        showMsg(msg)
    }

    val pickBackupLauncher = rememberVaultFilePicker { bytes ->
        if (bytes != null) {
            pendingBackupBytes = bytes
            backupPwdInput = ""
        }
    }

    val pickCsvLauncher = rememberVaultFilePicker { bytes ->
        if (bytes != null) {
            val (added, skipped) = onImportCsv(bytes)
            showMsg("CSV İçe Aktarım: $added kayıt eklendi, $skipped mükerrer atlandı.")
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                },
                title = { Text("Güvenlik Merkezi & Araçlar", fontWeight = FontWeight.Bold) }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. GÜVENLİK DENETİMİ
            SectionCard(title = "Güvenlik Denetimi", icon = Icons.Default.VerifiedUser) {
                val scoreColor = when {
                    audit.scorePercent >= 80 -> KasaColors.EmeraldOk
                    audit.scorePercent >= 50 -> KasaColors.GoldPrimary
                    else -> KasaColors.CrimsonAlert
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Kasa Güvenlik Puanı", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${audit.totalPasswords} şifreli kayıt analiz edildi",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "%${audit.scorePercent}",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = scoreColor
                    )
                }

                if (audit.weakEntries.isEmpty() && audit.reusedGroups.isEmpty()) {
                    Text(
                        text = "Harika! Zayıf veya birden fazla yerde tekrarlanan şifre bulunamadı.",
                        style = MaterialTheme.typography.bodySmall,
                        color = KasaColors.EmeraldOk
                    )
                } else {
                    if (audit.weakEntries.isNotEmpty()) {
                        ExpandableAuditSection(
                            title = "Zayıf Şifreler (${audit.weakEntries.size})",
                            titleColor = KasaColors.CrimsonAlert,
                            expanded = expandWeakList,
                            onToggle = { expandWeakList = !expandWeakList }
                        ) {
                            audit.weakEntries.forEach { (entry, reason) ->
                                Text(
                                    text = "• ${entry.title}: $reason",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    if (audit.reusedGroups.isNotEmpty()) {
                        ExpandableAuditSection(
                            title = "Tekrarlanan Şifre Grupları (${audit.reusedGroups.size})",
                            titleColor = KasaColors.GoldPrimary,
                            expanded = expandReusedList,
                            onToggle = { expandReusedList = !expandReusedList }
                        ) {
                            audit.reusedGroups.forEachIndexed { idx, group ->
                                Text(
                                    text = "${idx + 1}. Grup (${group.size} kayıt): ${group.joinToString(", ") { it.title }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // 2. BİYOMETRİK GİRİŞ (Android cihazlarda her zaman görünür)
            if (isAndroidDevice) {
                SectionCard(title = "Parmak İzi / Yüz Tanıma", icon = Icons.Default.Fingerprint) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Biyometrik Kilit Açma", style = MaterialTheme.typography.titleSmall)
                            Text(
                                biometricStatusHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Switch(
                            checked = bioSwitchState,
                            enabled = biometricSupported,
                            onCheckedChange = { wantEnable ->
                                onToggleBiometric(wantEnable) { ok, msg ->
                                    if (ok) {
                                        bioSwitchState = wantEnable
                                    }
                                    showMsg(msg)
                                }
                            }
                        )
                    }
                }
            }

            // 3. OTOMATİK KİLİT SÜRESİ
            SectionCard(title = "Otomatik Kilit (Hareketsizlik)", icon = Icons.Default.Timer) {
                Text(
                    text = "Belirlenen süre boyunca işlem yapılmazsa kasa otomatik kilitlenir ve RAM'deki anahtarlar temizlenir.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1 to "1 Dk", 3 to "3 Dk", 5 to "5 Dk", 0 to "Kapalı").forEach { (mins, label) ->
                        FilterChip(
                            selected = autoLockMinutes == mins,
                            onClick = { onAutoLockChange(mins) },
                            label = { Text(label) }
                        )
                    }
                }
            }

            // 3. YEDEKLEME VE TARAYICI AKTARIMI
            SectionCard(title = "Yedekleme & Tarayıcıdan Aktarım", icon = Icons.Default.SaveAlt) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val bytes = onExportBackup()
                            if (bytes != null) {
                                saveBackupLauncher("sifre-kasam-yedek.skv", bytes)
                            } else {
                                showMsg("Yedek dosyası okunamadı.")
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Yedek Al (.skv)")
                    }
                    OutlinedButton(
                        onClick = {
                            if (localBackupReader.supportsInAppList) {
                                savedBackupsList = localBackupReader.listBackups()
                                showInAppBackupPicker = true
                            } else {
                                pickBackupLauncher()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Yedekten Yükle")
                    }
                }

                OutlinedButton(
                    onClick = {
                        if (localBackupReader.supportsInAppList) {
                            savedCsvList = localBackupReader.listCsvFiles()
                            showInAppCsvPicker = true
                        } else {
                            pickCsvLauncher()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Chrome / Edge / Bitwarden CSV İçe Aktar")
                }
            }

            // 4. ANA ŞİFRE DEĞİŞTİR
            SectionCard(title = "Ana Şifreyi Değiştir", icon = Icons.Default.Key) {
                OutlinedTextField(
                    value = currentPwd,
                    onValueChange = { currentPwd = it },
                    label = { Text("Mevcut Ana Şifre") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = newPwd,
                    onValueChange = { newPwd = it },
                    label = { Text("Yeni Ana Şifre (En az 8 karakter)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = confirmNewPwd,
                    onValueChange = { confirmNewPwd = it },
                    label = { Text("Yeni Ana Şifre (Tekrar)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                Button(
                    onClick = {
                        when {
                            newPwd.length < 8 -> showMsg("Yeni ana şifre en az 8 karakter olmalıdır.")
                            newPwd != confirmNewPwd -> showMsg("Yeni şifreler eşleşmiyor.")
                            else -> {
                                val curChars = currentPwd.toCharArray()
                                val newChars = newPwd.toCharArray()
                                val ok = onChangeMasterPassword(curChars, newChars)
                                curChars.fill('\u0000')
                                newChars.fill('\u0000')
                                if (ok) {
                                    currentPwd = ""
                                    newPwd = ""
                                    confirmNewPwd = ""
                                    showMsg("Ana şifre başarıyla güncellendi!")
                                } else {
                                    showMsg("Mevcut ana şifre hatalı.")
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Ana Şifreyi Güncelle")
                }
            }

            // 5. TÜM KAYITLARI SİL
            SectionCard(title = "Kasa Temizliği", icon = Icons.Default.DeleteForever) {
                Text(
                    text = "Kasanızdaki tüm kayıtları (${entries.size} adet) tek seferde silebilirsiniz. İşlem öncesi yedek almanız önerilir.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = { showDeleteAllConfirm = true },
                    enabled = entries.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = KasaColors.CrimsonAlert),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Tüm Kayıtları Sil (${entries.size})")
                }
            }

            Text(
                text = AppInfo.FOOTER_TEXT,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
            )
        }
    }

    if (showDeleteAllConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteAllConfirm = false },
            title = { Text("Tüm Kayıtları Sil", fontWeight = FontWeight.Bold) },
            text = {
                Text("Kasanızdaki tüm kayıtlar (${entries.size} adet) silinecektir. Emin misiniz?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteAllConfirm = false
                        onDeleteAllEntries()
                        showMsg("Tüm kayıtlar silindi.")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KasaColors.CrimsonAlert)
                ) {
                    Text("Evet, Tümünü Sil")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showDeleteAllConfirm = false }) {
                    Text("Vazgeç")
                }
            }
        )
    }

    if (showInAppCsvPicker) {
        AlertDialog(
            onDismissRequest = { showInAppCsvPicker = false },
            title = { Text("CSV Dosyası Seç (.csv)", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (savedCsvList.isEmpty()) {
                        Text(
                            "İndirilenler klasöründe .csv dosyası bulunamadı. Chrome'dan dışa aktardığınız şifre dosyasını İndirilenler klasörüne kaydedin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        savedCsvList.forEach { item ->
                            OutlinedButton(
                                onClick = {
                                    val bytes = localBackupReader.readBackup(item)
                                    showInAppCsvPicker = false
                                    if (bytes != null) {
                                        val (added, skipped) = onImportCsv(bytes)
                                        showMsg("CSV İçe Aktarım: $added kayıt eklendi, $skipped mükerrer atlandı.")
                                    } else {
                                        showMsg("CSV dosyası okunamadı.")
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(item.displayName, maxLines = 2)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showInAppCsvPicker = false
                        pickCsvLauncher()
                    }
                ) {
                    Text("Başka Klasörden Seç")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showInAppCsvPicker = false }) {
                    Text("İptal")
                }
            }
        )
    }

    if (showInAppBackupPicker) {
        AlertDialog(
            onDismissRequest = { showInAppBackupPicker = false },
            title = { Text("Yedek Dosyası Seç (.skv)", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (savedBackupsList.isEmpty()) {
                        Text(
                            "İndirilenler klasöründe .skv yedek dosyası bulunamadı.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        savedBackupsList.forEach { item ->
                            OutlinedButton(
                                onClick = {
                                    val bytes = localBackupReader.readBackup(item)
                                    showInAppBackupPicker = false
                                    if (bytes != null) {
                                        pendingBackupBytes = bytes
                                        backupPwdInput = ""
                                    } else {
                                        showMsg("Yedek dosyası okunamadı.")
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(item.displayName, maxLines = 2)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showInAppBackupPicker = false
                        pickBackupLauncher()
                    }
                ) {
                    Text("Başka Klasörden Seç")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showInAppBackupPicker = false }) {
                    Text("İptal")
                }
            }
        )
    }

    if (pendingBackupBytes != null) {
        AlertDialog(
            onDismissRequest = { pendingBackupBytes = null },
            title = { Text("Yedek Dosyası Şifresi") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Seçtiğiniz .skv yedek dosyasının Ana Şifresini girin:")
                    OutlinedTextField(
                        value = backupPwdInput,
                        onValueChange = { backupPwdInput = it },
                        label = { Text("Yedek Ana Şifresi") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val bytes = pendingBackupBytes
                        val chars = backupPwdInput.toCharArray()
                        pendingBackupBytes = null
                        backupPwdInput = ""
                        val res = if (bytes != null) onImportBackup(bytes, chars) else null
                        chars.fill('\u0000')
                        if (res != null) {
                            showMsg("Yedek okundu (${res.third} kayıt): ${res.first} yeni eklendi, ${res.second} mükerrer atlandı.")
                        } else {
                            showMsg("Yedek şifresi hatalı veya dosya bozuk.")
                        }
                    }
                ) {
                    Text("Geri Yükle")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { pendingBackupBytes = null }) {
                    Text("İptal")
                }
            }
        )
    }
}

@Composable
private fun ExpandableAuditSection(
    title: String,
    titleColor: androidx.compose.ui.graphics.Color,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(titleColor.copy(alpha = 0.08f))
            .border(1.dp, titleColor.copy(alpha = 0.30f), RoundedCornerShape(12.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = titleColor
            )
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = if (expanded) "Kapat" else "Aç",
                tint = titleColor
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                content = content
            )
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            content()
        }
    }
}
