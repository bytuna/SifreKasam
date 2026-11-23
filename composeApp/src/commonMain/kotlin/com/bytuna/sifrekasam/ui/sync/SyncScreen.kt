package com.bytuna.sifrekasam.ui.sync

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bytuna.sifrekasam.model.VaultEntry
import com.bytuna.sifrekasam.sync.*
import com.bytuna.sifrekasam.ui.theme.KasaColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SyncScreen(
    localEntries: List<VaultEntry>,
    onApplyMergedEntries: (List<VaultEntry>) -> Unit,
    onBack: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) } // 0 = QR Göster, 1 = Bağlan
    var statusText by remember { mutableStateOf("İnternetsiz yerel ağ senkronizasyonu hazır.") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var syncPlan by remember { mutableStateOf<SyncPlan?>(null) }
    var decisions by remember { mutableStateOf<Map<String, DuplicateAction>>(emptyMap()) }
    var isSyncDone by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val host = remember { LanSyncHost() }

    DisposableEffect(Unit) {
        onDispose { host.close() }
    }

    fun handleRemoteEntriesReceived(remoteEntries: List<VaultEntry>) {
        val plan = SyncEngine.computeSyncPlan(localEntries, remoteEntries)
        if (plan.duplicateWarnings.isEmpty()) {
            onApplyMergedEntries(plan.baseMerged)
            isSyncDone = true
            statusText = "Senkronizasyon tamamlandı! ${plan.autoAddedCount} yeni eklendi, ${plan.autoUpdatedCount} güncellendi."
        } else {
            syncPlan = plan
            decisions = plan.duplicateWarnings.associate {
                it.remoteEntry.id to DuplicateAction.KEEP_LOCAL
            }
            statusText = "${plan.duplicateWarnings.size} adet mükerrer kayıt tespit edildi. Kararınızı seçin."
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                },
                title = { Text("Çift Taraflı Offline Senkronizasyon", fontWeight = FontWeight.Bold) }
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
            if (isSyncDone) {
                Card(
                    modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = KasaColors.EmeraldOk,
                            modifier = Modifier.size(56.dp)
                        )
                        Text("Senkronizasyon Başarılı", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(statusText, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                            Text("Kasaya Dön")
                        }
                    }
                }
                return@Column
            }

            val currentPlan = syncPlan
            if (currentPlan != null) {
                DuplicateResolutionSection(
                    plan = currentPlan,
                    decisions = decisions,
                    onDecisionChange = { id, action ->
                        decisions = decisions.toMutableMap().apply { put(id, action) }
                    },
                    onConfirm = {
                        val finalMerged = SyncEngine.applyDuplicateDecisions(currentPlan, decisions)
                        onApplyMergedEntries(finalMerged)
                        isSyncDone = true
                        statusText = "Tüm kayıtlar (${currentPlan.autoAddedCount} yeni, ${currentPlan.duplicateWarnings.size} mükerrer kararı) uygulandı."
                    }
                )
                return@Column
            }

            TabRow(
                selectedTabIndex = selectedTab,
                modifier = Modifier.widthIn(max = 520.dp).clip(RoundedCornerShape(14.dp))
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0; errorText = null },
                    text = { Text("QR Kod Göster") },
                    icon = { Icon(Icons.Default.QrCode2, contentDescription = null) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1; host.close(); errorText = null },
                    text = { Text("Bağlan / Okut") },
                    icon = { Icon(Icons.Default.QrCodeScanner, contentDescription = null) }
                )
            }

            if (errorText != null) {
                Text(
                    text = errorText!!,
                    color = KasaColors.CrimsonAlert,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center
                )
            }

            if (selectedTab == 0) {
                var hostSession by remember { mutableStateOf<LanSyncHost.HostSession?>(null) }

                LaunchedEffect(selectedTab) {
                    errorText = null
                    try {
                        val session = host.startSession()
                        hostSession = session
                        val remoteEntries = host.awaitAndExchange(
                            session = session,
                            localEntries = localEntries,
                            onStatus = { statusText = it }
                        )
                        handleRemoteEntriesReceived(remoteEntries)
                    } catch (e: Exception) {
                        if (selectedTab == 0) {
                            errorText = "Oturum hatası: ${e.message}"
                        }
                    }
                }

                Card(
                    modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SyncDirectionBanner(
                            fromLabel = "Bu Cihaz (QR Gösteren)",
                            toLabel = "Okutan Cihaz",
                            accentColor = KasaColors.EmeraldOk,
                            detail = "QR okutulduğunda iki cihazdaki veriler şifreli yerel ağdan karşılıklı aktarılır."
                        )
                        Text(
                            text = "Diğer cihazdan bu QR kodu okutun",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        val hs = hostSession
                        if (hs != null) {
                            val qrBmp = remember(hs.handshakeJson) {
                                generateQrBitmap(hs.handshakeJson, 480)
                            }
                            if (qrBmp != null) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color.White)
                                        .padding(12.dp)
                                ) {
                                    Image(
                                        bitmap = qrBmp,
                                        contentDescription = "Senkronizasyon QR Kodu",
                                        modifier = Modifier.size(220.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Yerel IP: ${hs.handshake.ips.joinToString(", ")} : ${hs.handshake.port}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            } else {
                var showCamera by remember { mutableStateOf(false) }
                var manualCode by remember { mutableStateOf("") }
                var isConnecting by remember { mutableStateOf(false) }

                fun connectWithHandshake(hsJson: String) {
                    isConnecting = true
                    errorText = null
                    scope.launch {
                        try {
                            val remote = LanSyncClient.connectAndExchange(
                                handshakeJson = hsJson,
                                localEntries = localEntries,
                                onStatus = { statusText = it }
                            )
                            handleRemoteEntriesReceived(remote)
                        } catch (e: Exception) {
                            errorText = "Bağlantı hatası: ${e.message}"
                        } finally {
                            isConnecting = false
                        }
                    }
                }

                Card(
                    modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SyncDirectionBanner(
                            fromLabel = "Bu Cihaz (Bağlanan)",
                            toLabel = "QR Gösteren Cihaz",
                            accentColor = Color(0xFF38BDF8),
                            detail = "Bağlantı kurulduğunda her iki cihazdaki yeni kayıtlar karşılıklı aktarılır."
                        )
                        Text(
                            text = "QR Kod Okut veya Bağlantı Kodu Gir",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "İki cihaz aynı Wi-Fi ağında veya telefonun Hotspot'unda olmalıdır. İnternet gerekmez.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        if (showCamera) {
                            QrCameraScannerSection(
                                onQrScanned = { scanned ->
                                    showCamera = false
                                    connectWithHandshake(scanned)
                                },
                                onCancel = { showCamera = false }
                            )
                        } else {
                            Button(
                                onClick = { showCamera = true },
                                enabled = !isConnecting,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.QrCodeScanner, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Kamera ile QR Okut")
                            }
                        }

                        OutlinedTextField(
                            value = manualCode,
                            onValueChange = { manualCode = it },
                            label = { Text("veya QR Bağlantı JSON Kodu") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        OutlinedButton(
                            onClick = { connectWithHandshake(manualCode) },
                            enabled = !isConnecting && manualCode.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (isConnecting) "Bağlanıyor..." else "Manuel Kod ile Bağlan")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SyncDirectionBanner(
    fromLabel: String,
    toLabel: String,
    accentColor: Color,
    detail: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(accentColor.copy(alpha = 0.14f))
            .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = fromLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
            Icon(
                imageVector = Icons.Default.SwapHoriz,
                contentDescription = null,
                tint = KasaColors.GoldPrimary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = toLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = KasaColors.GoldPrimary
            )
        }
        Text(
            text = detail,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun DuplicateResolutionSection(
    plan: SyncPlan,
    decisions: Map<String, DuplicateAction>,
    onDecisionChange: (String, DuplicateAction) -> Unit,
    onConfirm: () -> Unit
) {
    Column(
        modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(KasaColors.GoldPrimary.copy(alpha = 0.14f))
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Default.Warning, contentDescription = null, tint = KasaColors.GoldPrimary)
            Text(
                text = "${plan.duplicateWarnings.size} mükerrer kayıt bulundu! Ayrıca ${plan.autoAddedCount} yeni kayıt aktarılacak.",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium
            )
        }

        plan.duplicateWarnings.forEach { warning ->
            val currentAction = decisions[warning.remoteEntry.id] ?: DuplicateAction.KEEP_LOCAL
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Mükerrer: ${warning.localEntry.title}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Bu cihaz: ${warning.localEntry.username.ifBlank { warning.localEntry.iban }}\nDiğer cihaz: ${warning.remoteEntry.username.ifBlank { warning.remoteEntry.iban }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = currentAction == DuplicateAction.KEEP_LOCAL,
                            onClick = { onDecisionChange(warning.remoteEntry.id, DuplicateAction.KEEP_LOCAL) },
                            label = { Text("Bendeki Kalsın") }
                        )
                        FilterChip(
                            selected = currentAction == DuplicateAction.REPLACE_WITH_REMOTE,
                            onClick = { onDecisionChange(warning.remoteEntry.id, DuplicateAction.REPLACE_WITH_REMOTE) },
                            label = { Text("Diğerini Al") }
                        )
                        FilterChip(
                            selected = currentAction == DuplicateAction.KEEP_BOTH,
                            onClick = { onDecisionChange(warning.remoteEntry.id, DuplicateAction.KEEP_BOTH) },
                            label = { Text("İkisini de Tut") }
                        )
                    }
                }
            }
        }

        Button(
            onClick = onConfirm,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Seçimleri Uygula ve Senkronizasyonu Bitir", fontWeight = FontWeight.SemiBold)
        }
    }
}
