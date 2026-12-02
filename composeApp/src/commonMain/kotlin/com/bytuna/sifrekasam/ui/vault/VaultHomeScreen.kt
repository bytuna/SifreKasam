package com.bytuna.sifrekasam.ui.vault

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bytuna.sifrekasam.AppInfo
import com.bytuna.sifrekasam.model.EntryCategory
import com.bytuna.sifrekasam.model.VaultEntry
import com.bytuna.sifrekasam.platform.PlatformBackHandler
import com.bytuna.sifrekasam.platform.PlatformSecurity
import com.bytuna.sifrekasam.ui.components.BrandAvatar
import com.bytuna.sifrekasam.ui.components.BrandIconCatalog
import com.bytuna.sifrekasam.ui.components.KasaLogo
import com.bytuna.sifrekasam.ui.detail.EntryEditorDialog
import com.bytuna.sifrekasam.ui.theme.KasaColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultHomeScreen(
    entries: List<VaultEntry>,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onLock: () -> Unit,
    onSaveEntry: (VaultEntry) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onOpenSync: () -> Unit,
    onOpenTools: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<EntryCategory?>(null) }
    var editingEntry by remember { mutableStateOf<VaultEntry?>(null) }
    var pendingDeleteEntry by remember { mutableStateOf<VaultEntry?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    PlatformBackHandler(enabled = searchQuery.isNotEmpty() || selectedCategory != null) {
        searchQuery = ""
        selectedCategory = null
    }

    val filteredEntries = remember(entries, searchQuery, selectedCategory) {
        entries.filter { entry ->
            val catMatch = selectedCategory == null || entry.category == selectedCategory
            val q = searchQuery.trim().lowercase()
            val queryMatch = q.isEmpty() ||
                entry.title.lowercase().contains(q) ||
                entry.url.lowercase().contains(q) ||
                entry.username.lowercase().contains(q) ||
                entry.email.lowercase().contains(q) ||
                entry.bankName.lowercase().contains(q) ||
                entry.iban.lowercase().contains(q)
            catMatch && queryMatch
        }
    }

    fun copyWithNotice(label: String, value: String) {
        if (value.isBlank()) return
        PlatformSecurity.copySensitiveText(label, value, autoClearSeconds = 30)
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar("$label kopyalandı (30 sn sonra panodan silinecek)")
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KasaLogo(size = 36.dp)
                        Column {
                            Text("Şifre Kasam", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${entries.size} kayıt • Offline • ${AppInfo.DEVELOPER} ${AppInfo.VERSION}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onOpenSync) {
                        Icon(Icons.Default.QrCode2, contentDescription = "Çift Taraflı Senkronizasyon")
                    }
                    IconButton(onClick = onOpenTools) {
                        Icon(Icons.Default.Settings, contentDescription = "Güvenlik Merkezi & Araçlar")
                    }
                    IconButton(onClick = onToggleTheme) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "Tema"
                        )
                    }
                    IconButton(onClick = onLock) {
                        Icon(Icons.Default.Lock, contentDescription = "Kasayı Kilitle", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Yeni Kayıt", fontWeight = FontWeight.SemiBold)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Site, banka, kullanıcı adı veya IBAN ara...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Temizle")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            )

            Spacer(Modifier.height(10.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("Tümü (${entries.size})") }
                    )
                }
                items(EntryCategory.entries) { cat ->
                    val count = entries.count { it.category == cat }
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        label = { Text("${cat.displayName} ($count)") }
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            if (filteredEntries.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            Icons.Default.EnhancedEncryption,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (entries.isEmpty()) "Kasanız henüz boş. Sağ alttan yeni kayıt ekleyin." else "Aramanızla eşleşen kayıt bulunamadı.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(filteredEntries, key = { it.id }) { entry ->
                        SwipeableVaultEntryCard(
                            entry = entry,
                            onClick = { editingEntry = entry },
                            onSwipeEdit = { editingEntry = entry },
                            onSwipeDelete = { pendingDeleteEntry = entry },
                            onCopyPrimary = {
                                val (lbl, valStr) = when (entry.category) {
                                    EntryCategory.WEBSITE -> "Kullanıcı Adı" to entry.username
                                    EntryCategory.SOCIAL -> if (entry.username.isNotBlank()) {
                                        "Kullanıcı Adı" to entry.username
                                    } else {
                                        "E-posta" to entry.email
                                    }
                                    EntryCategory.BANK -> "IBAN" to entry.iban.ifBlank { entry.customerNo }
                                    EntryCategory.CARD -> "Kart No" to entry.cardNumber
                                    EntryCategory.NOTE -> "Not" to entry.notes
                                }
                                copyWithNotice(lbl, valStr)
                            },
                            onCopySecret = {
                                val (lbl, sec) = when (entry.category) {
                                    EntryCategory.CARD -> "PIN/CVV" to entry.pin.ifBlank { entry.cvv }
                                    else -> "Şifre" to entry.password
                                }
                                copyWithNotice(lbl, sec)
                            },
                            onOpenUrl = {
                                val brand = BrandIconCatalog.resolve(entry)
                                val targetUrl = entry.url.ifBlank { brand?.fallbackUrl.orEmpty() }
                                PlatformSecurity.openAppOrUrl(
                                    packageNames = brand?.androidPackages ?: emptyList(),
                                    fallbackUrl = targetUrl
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        EntryEditorDialog(
            initialEntry = null,
            existingEntries = entries,
            onDismiss = { showCreateDialog = false },
            onSave = {
                onSaveEntry(it)
                showCreateDialog = false
            },
            onDelete = null
        )
    }

    editingEntry?.let { current ->
        EntryEditorDialog(
            initialEntry = current,
            existingEntries = entries,
            onDismiss = { editingEntry = null },
            onSave = {
                onSaveEntry(it)
                editingEntry = null
            },
            onDelete = { id ->
                onDeleteEntry(id)
                editingEntry = null
            }
        )
    }

    pendingDeleteEntry?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteEntry = null },
            title = { Text("Kaydı Sil", fontWeight = FontWeight.Bold) },
            text = {
                Text("\"${target.title}\" kaydını silmek istediğinize emin misiniz? Bu işlem geri alınamaz.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteEntry(target.id)
                        pendingDeleteEntry = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KasaColors.CrimsonAlert)
                ) {
                    Text("Evet, Sil")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { pendingDeleteEntry = null }) {
                    Text("Vazgeç")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableVaultEntryCard(
    entry: VaultEntry,
    onClick: () -> Unit,
    onSwipeEdit: () -> Unit,
    onSwipeDelete: () -> Unit,
    onCopyPrimary: () -> Unit,
    onCopySecret: () -> Unit,
    onOpenUrl: () -> Unit
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    onSwipeEdit()
                    false
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    onSwipeDelete()
                    false
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = {
            val dir = dismissState.dismissDirection
            val bgColor = when (dir) {
                SwipeToDismissBoxValue.StartToEnd -> Color(0xFF1D4ED8)
                SwipeToDismissBoxValue.EndToStart -> KasaColors.CrimsonAlert
                SwipeToDismissBoxValue.Settled -> Color.Transparent
            }
            val align = when (dir) {
                SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                else -> Alignment.CenterEnd
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(bgColor)
                    .padding(horizontal = 20.dp),
                contentAlignment = align
            ) {
                if (dir == SwipeToDismissBoxValue.StartToEnd) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "Düzenle", tint = Color.White)
                        Text("Düzenle", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                } else if (dir == SwipeToDismissBoxValue.EndToStart) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Sil", color = Color.White, fontWeight = FontWeight.SemiBold)
                        Icon(Icons.Default.Delete, contentDescription = "Sil", tint = Color.White)
                    }
                }
            }
        }
    ) {
        VaultEntryCard(
            entry = entry,
            onClick = onClick,
            onCopyPrimary = onCopyPrimary,
            onCopySecret = onCopySecret,
            onOpenUrl = onOpenUrl
        )
    }
}

@Composable
private fun VaultEntryCard(
    entry: VaultEntry,
    onClick: () -> Unit,
    onCopyPrimary: () -> Unit,
    onCopySecret: () -> Unit,
    onOpenUrl: () -> Unit
) {
    val (icon, tint) = categoryVisual(entry.category)
    val brand = BrandIconCatalog.resolve(entry)
    val canOpen = entry.url.isNotBlank() || brand != null
    val subtitle = when (entry.category) {
        EntryCategory.WEBSITE -> entry.username.ifBlank { entry.url }.ifBlank { "Web Kaydı" }
        EntryCategory.SOCIAL -> listOf(entry.username, entry.email)
            .filter { it.isNotBlank() }
            .joinToString(" • ")
            .ifBlank { entry.url }
            .ifBlank { "Sosyal Medya" }
        EntryCategory.BANK -> entry.bankName.ifBlank { entry.iban }.ifBlank { "Banka Hesabı" }
        EntryCategory.CARD -> {
            val clean = entry.cardNumber.replace("\\s+".toRegex(), "")
            if (clean.length >= 4) "•••• ${clean.takeLast(4)}  ${entry.expiryDate}" else entry.bankName
        }
        EntryCategory.NOTE -> entry.notes.lineSequence().firstOrNull()?.take(50) ?: "Gizli Not"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BrandAvatar(
            entry = entry,
            fallbackIcon = icon,
            fallbackTint = tint
        )

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (entry.isFavorite) {
                    Icon(
                        Icons.Default.Star,
                        contentDescription = null,
                        tint = KasaColors.GoldPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (canOpen) {
            IconButton(onClick = onOpenUrl) {
                Icon(Icons.Default.OpenInNew, contentDescription = "Uygulamayı veya Linki Aç", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        IconButton(onClick = onCopyPrimary) {
            Icon(Icons.Default.ContentCopy, contentDescription = "Bilgiyi Kopyala", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (entry.password.isNotBlank() || entry.pin.isNotBlank() || entry.cvv.isNotBlank()) {
            IconButton(onClick = onCopySecret) {
                Icon(Icons.Default.Key, contentDescription = "Şifreyi Kopyala", tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

private fun categoryVisual(category: EntryCategory): Pair<ImageVector, Color> = when (category) {
    EntryCategory.WEBSITE -> Icons.Default.Language to Color(0xFF38BDF8)
    EntryCategory.SOCIAL -> Icons.Default.Share to Color(0xFFF43F5E)
    EntryCategory.BANK -> Icons.Default.AccountBalance to Color(0xFF22C55E)
    EntryCategory.CARD -> Icons.Default.CreditCard to Color(0xFFE5B84B)
    EntryCategory.NOTE -> Icons.Default.Description to Color(0xFFA78BFA)
}
