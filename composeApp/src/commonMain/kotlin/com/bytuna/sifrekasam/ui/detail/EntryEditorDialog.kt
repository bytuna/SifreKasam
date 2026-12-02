package com.bytuna.sifrekasam.ui.detail

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.bytuna.sifrekasam.crypto.PasswordGenerator
import com.bytuna.sifrekasam.model.EntryCategory
import com.bytuna.sifrekasam.model.VaultEntry
import com.bytuna.sifrekasam.platform.PlatformSecurity
import com.bytuna.sifrekasam.ui.components.BrandIconCatalog
import com.bytuna.sifrekasam.ui.theme.KasaColors

@Composable
fun EntryEditorDialog(
    initialEntry: VaultEntry?,
    existingEntries: List<VaultEntry> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (VaultEntry) -> Unit,
    onDelete: ((String) -> Unit)?
) {
    var category by remember { mutableStateOf(initialEntry?.category ?: EntryCategory.WEBSITE) }
    var title by remember { mutableStateOf(initialEntry?.title ?: "") }
    var url by remember { mutableStateOf(initialEntry?.url ?: "") }
    var username by remember { mutableStateOf(initialEntry?.username ?: "") }
    var email by remember { mutableStateOf(initialEntry?.email ?: "") }
    var password by remember { mutableStateOf(initialEntry?.password ?: "") }
    var bankName by remember { mutableStateOf(initialEntry?.bankName ?: "") }
    var iban by remember {
        mutableStateOf(normalizeTurkishIban(initialEntry?.iban ?: ""))
    }
    var customerNo by remember { mutableStateOf(initialEntry?.customerNo ?: "") }
    var cardNumber by remember { mutableStateOf(initialEntry?.cardNumber?.filter { it.isDigit() }?.take(16) ?: "") }
    var expiryDate by remember { mutableStateOf(initialEntry?.expiryDate?.filter { it.isDigit() }?.take(4) ?: "") }
    var cvv by remember { mutableStateOf(initialEntry?.cvv?.filter { it.isDigit() }?.take(3) ?: "") }
    var pin by remember { mutableStateOf(initialEntry?.pin?.filter { it.isDigit() }?.take(4) ?: "") }
    var notes by remember { mutableStateOf(initialEntry?.notes ?: "") }
    var isFavorite by remember { mutableStateOf(initialEntry?.isFavorite ?: false) }
    var showSecret by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var duplicateCandidate by remember { mutableStateOf<VaultEntry?>(null) }
    var matchedExistingTitle by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .heightIn(max = 680.dp)
                .imePadding(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (initialEntry == null) "Yeni Kayıt" else "Kaydı Düzenle",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Row {
                        val previewEntry = remember(category, title, bankName, url) {
                            VaultEntry(
                                id = initialEntry?.id ?: "",
                                category = category,
                                title = title,
                                bankName = bankName,
                                url = url,
                                createdAt = 0L,
                                updatedAt = 0L
                            )
                        }
                        val matchedBrand = remember(previewEntry) { BrandIconCatalog.resolve(previewEntry) }
                        if (url.isNotBlank() || matchedBrand != null) {
                            IconButton(
                                onClick = {
                                    PlatformSecurity.openAppOrUrl(
                                        packageNames = matchedBrand?.androidPackages ?: emptyList(),
                                        fallbackUrl = url.ifBlank { matchedBrand?.fallbackUrl.orEmpty() }
                                    )
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.OpenInNew,
                                    contentDescription = "Uygulamayı veya Siteyi Aç",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        IconButton(onClick = { isFavorite = !isFavorite }) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = "Favori",
                                tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Kapat")
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    EntryCategory.entries.forEach { cat ->
                        val chipLabel = if (cat == EntryCategory.SOCIAL) {
                            cat.displayName
                        } else {
                            cat.displayName.substringBefore(" ")
                        }
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = {
                                Text(
                                    text = chipLabel,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Başlık * (Örn: Ziraat Bankası, GitHub)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    when (category) {
                        EntryCategory.WEBSITE -> {
                            OutlinedTextField(
                                value = url,
                                onValueChange = { url = it },
                                label = { Text("Web Site URL / Link") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )
                            OutlinedTextField(
                                value = username,
                                onValueChange = { username = it },
                                label = { Text("Kullanıcı Adı / E-posta") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )
                            SecretPasswordField(
                                value = password,
                                onValueChange = { password = it },
                                label = "Şifre",
                                showSecret = showSecret,
                                onToggleSecret = { showSecret = !showSecret },
                                onGenerate = { password = PasswordGenerator.generate() }
                            )
                        }

                        EntryCategory.SOCIAL -> {
                            OutlinedTextField(
                                value = username,
                                onValueChange = { username = it },
                                label = { Text("Kullanıcı Adı (Örn: @kullaniciadi)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )
                            OutlinedTextField(
                                value = email,
                                onValueChange = { email = it },
                                label = { Text("E-posta Adresi") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )
                            SecretPasswordField(
                                value = password,
                                onValueChange = { password = it },
                                label = "Şifre",
                                showSecret = showSecret,
                                onToggleSecret = { showSecret = !showSecret },
                                onGenerate = { password = PasswordGenerator.generate() }
                            )
                            OutlinedTextField(
                                value = url,
                                onValueChange = { url = it },
                                label = { Text("Profil / Giriş Linki (İsteğe Bağlı)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }

                        EntryCategory.BANK -> {
                            OutlinedTextField(
                                value = bankName,
                                onValueChange = { bankName = it },
                                label = { Text("Banka Adı") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )
                            OutlinedTextField(
                                value = iban,
                                onValueChange = { input ->
                                    iban = normalizeTurkishIban(input)
                                },
                                label = { Text("IBAN (TR + 24 Rakam)") },
                                singleLine = true,
                                visualTransformation = IbanVisualTransformation,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                supportingText = { Text("${(iban.length - 2).coerceAtLeast(0)}/24 rakam") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )
                            OutlinedTextField(
                                value = customerNo,
                                onValueChange = { customerNo = it },
                                label = { Text("Müşteri No / TC") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )
                            SecretPasswordField(
                                value = password,
                                onValueChange = { password = it },
                                label = "İnternet / Mobil Şifre",
                                showSecret = showSecret,
                                onToggleSecret = { showSecret = !showSecret },
                                onGenerate = { password = PasswordGenerator.generate(length = 12, useSymbols = false) }
                            )
                        }

                        EntryCategory.CARD -> {
                            OutlinedTextField(
                                value = bankName,
                                onValueChange = { bankName = it },
                                label = { Text("Banka / Kart Adı") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )
                            OutlinedTextField(
                                value = cardNumber,
                                onValueChange = { input ->
                                    cardNumber = input.filter { it.isDigit() }.take(16)
                                },
                                label = { Text("Kart Numarası (16 Hane)") },
                                singleLine = true,
                                visualTransformation = CardNumberVisualTransformation,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                supportingText = { Text("${cardNumber.length}/16") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = expiryDate,
                                    onValueChange = { input ->
                                        val digits = input.filter { it.isDigit() }.take(4)
                                        // Ay kısmı (ilk 2 hane) 01-12 aralığını aşmasın
                                        expiryDate = if (digits.length >= 2) {
                                            val month = digits.substring(0, 2).toIntOrNull() ?: 0
                                            if (month > 12) "12" + digits.drop(2) else digits
                                        } else if (digits.length == 1 && digits[0] > '1') {
                                            "0$digits"
                                        } else {
                                            digits
                                        }
                                    },
                                    label = { Text("SKT (AA/YY)") },
                                    singleLine = true,
                                    visualTransformation = ExpiryDateVisualTransformation,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    supportingText = { Text("${expiryDate.length}/4") },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                OutlinedTextField(
                                    value = cvv,
                                    onValueChange = { input ->
                                        cvv = input.filter { it.isDigit() }.take(3)
                                    },
                                    label = { Text("CVV (3 Hane)") },
                                    singleLine = true,
                                    visualTransformation = if (showSecret) VisualTransformation.None else PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    supportingText = { Text("${cvv.length}/3") },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                            }
                            SecretPasswordField(
                                value = pin,
                                onValueChange = { input ->
                                    pin = input.filter { it.isDigit() }.take(4)
                                },
                                label = "Kart PIN (4 Hane)",
                                showSecret = showSecret,
                                onToggleSecret = { showSecret = !showSecret },
                                onGenerate = null,
                                keyboardType = KeyboardType.Number
                            )
                        }

                        EntryCategory.NOTE -> Unit
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notlar / 2FA Kurtarma Kodları") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (initialEntry != null && onDelete != null) {
                        TextButton(
                            onClick = { showDeleteConfirm = true },
                            colors = ButtonDefaults.textButtonColors(contentColor = KasaColors.CrimsonAlert)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Sil")
                        }
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onDismiss) {
                            Text("İptal")
                        }
                        Button(
                            enabled = title.isNotBlank(),
                            onClick = {
                                val now = System.currentTimeMillis()
                                val formattedExpiry = if (expiryDate.length == 4) {
                                    "${expiryDate.substring(0, 2)}/${expiryDate.substring(2, 4)}"
                                } else {
                                    expiryDate
                                }
                                val entry = (initialEntry ?: VaultEntry(
                                    id = "",
                                    category = category,
                                    title = title.trim(),
                                    createdAt = now,
                                    updatedAt = now
                                )).copy(
                                    category = category,
                                    title = title.trim(),
                                    url = url.trim(),
                                    username = username.trim(),
                                    email = email.trim(),
                                    password = password,
                                    bankName = bankName.trim(),
                                    iban = if (iban == "TR") "" else iban.trim(),
                                    customerNo = customerNo.trim(),
                                    cardNumber = cardNumber.trim(),
                                    expiryDate = formattedExpiry,
                                    cvv = cvv.trim(),
                                    pin = pin.trim(),
                                    notes = notes,
                                    isFavorite = isFavorite
                                )
                                val newSigs = entry.duplicateSignatures()
                                val match = existingEntries.firstOrNull { other ->
                                    !other.isDeleted &&
                                        other.id != entry.id &&
                                        other.duplicateSignatures().any { it in newSigs }
                                }
                                if (match != null) {
                                    matchedExistingTitle = match.title
                                    duplicateCandidate = entry
                                } else {
                                    onSave(entry)
                                }
                            }
                        ) {
                            Text("Kaydet")
                        }
                    }
                }
            }
        }
    }

    if (duplicateCandidate != null) {
        AlertDialog(
            onDismissRequest = { duplicateCandidate = null },
            title = { Text("Mükerrer Kayıt Uyarısı", fontWeight = FontWeight.Bold) },
            text = {
                Text("\"${matchedExistingTitle ?: ""}\" ile aynı bilgilere (başlık, URL, IBAN veya kart no) sahip bir kayıt kasanızda zaten bulunuyor. Yine de kaydetmek istiyor musunuz?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        val toSave = duplicateCandidate
                        duplicateCandidate = null
                        if (toSave != null) onSave(toSave)
                    }
                ) {
                    Text("Evet, Kaydet")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { duplicateCandidate = null }) {
                    Text("İptal")
                }
            }
        )
    }

    if (showDeleteConfirm && initialEntry != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Kaydı Sil", fontWeight = FontWeight.Bold) },
            text = {
                Text("\"${initialEntry.title}\" kaydını silmek istediğinize emin misiniz? Bu işlem geri alınamaz.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(initialEntry.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KasaColors.CrimsonAlert)
                ) {
                    Text("Evet, Sil")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showDeleteConfirm = false }) {
                    Text("Vazgeç")
                }
            }
        )
    }
}

@Composable
private fun SecretPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    showSecret: Boolean,
    onToggleSecret: () -> Unit,
    onGenerate: (() -> Unit)?,
    keyboardType: KeyboardType = KeyboardType.Password
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        visualTransformation = if (showSecret) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            Row {
                if (onGenerate != null) {
                    IconButton(onClick = onGenerate) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Güçlü Şifre Üret",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                IconButton(onClick = onToggleSecret) {
                    Icon(
                        imageVector = if (showSecret) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = "Göster/Gizle"
                    )
                }
            }
        },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp)
    )
}

private fun normalizeTurkishIban(raw: String): String {
    val clean = raw.filter { it.isLetterOrDigit() }.uppercase()
    val body = when {
        clean.startsWith("TR") -> clean.drop(2)
        clean.startsWith("T") && clean.length == 1 -> ""
        else -> clean
    }
    val digits = body.filter { it.isDigit() }.take(24)
    return "TR$digits"
}

private object IbanVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val trimmed = text.text.take(26)
        val out = buildString {
            for (i in trimmed.indices) {
                append(trimmed[i])
                if ((i + 1) % 4 == 0 && i != trimmed.lastIndex) append(' ')
            }
        }
        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val clamped = offset.coerceIn(0, trimmed.length)
                return clamped + (clamped - 1).coerceAtLeast(0) / 4
            }

            override fun transformedToOriginal(offset: Int): Int {
                val clamped = offset.coerceIn(0, out.length)
                return (clamped - clamped / 5).coerceIn(0, trimmed.length)
            }
        }
        return TransformedText(AnnotatedString(out), offsetMapping)
    }
}

private object CardNumberVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val trimmed = text.text.take(16)
        val out = buildString {
            for (i in trimmed.indices) {
                append(trimmed[i])
                if ((i + 1) % 4 == 0 && i != trimmed.lastIndex) append(' ')
            }
        }
        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val clamped = offset.coerceIn(0, trimmed.length)
                return clamped + (clamped - 1).coerceAtLeast(0) / 4
            }

            override fun transformedToOriginal(offset: Int): Int {
                val clamped = offset.coerceIn(0, out.length)
                return (clamped - clamped / 5).coerceIn(0, trimmed.length)
            }
        }
        return TransformedText(AnnotatedString(out), offsetMapping)
    }
}

private object ExpiryDateVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val trimmed = text.text.take(4)
        val out = buildString {
            for (i in trimmed.indices) {
                append(trimmed[i])
                if (i == 1 && trimmed.length > 2) append('/')
            }
        }
        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val clamped = offset.coerceIn(0, trimmed.length)
                return if (clamped <= 2) clamped else (clamped + 1).coerceAtMost(out.length)
            }

            override fun transformedToOriginal(offset: Int): Int {
                val clamped = offset.coerceIn(0, out.length)
                return if (clamped <= 2) clamped else (clamped - 1).coerceIn(0, trimmed.length)
            }
        }
        return TransformedText(AnnotatedString(out), offsetMapping)
    }
}
