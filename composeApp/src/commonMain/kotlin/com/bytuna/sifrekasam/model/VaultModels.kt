package com.bytuna.sifrekasam.model

import kotlinx.serialization.Serializable

@Serializable
enum class EntryCategory(val displayName: String) {
    WEBSITE("Web & Link"),
    SOCIAL("Sosyal Medya"),
    BANK("Banka Hesabı"),
    CARD("Kart & PIN"),
    NOTE("Gizli Not")
}

@Serializable
data class VaultEntry(
    val id: String,
    val category: EntryCategory,
    val title: String,
    val url: String = "",
    val username: String = "",
    val email: String = "",
    val password: String = "",
    val bankName: String = "",
    val iban: String = "",
    val customerNo: String = "",
    val cardNumber: String = "",
    val expiryDate: String = "",
    val cvv: String = "",
    val pin: String = "",
    val notes: String = "",
    val tags: List<String> = emptyList(),
    val isFavorite: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
    val isDeleted: Boolean = false
) {
    /**
     * Mükerrer (duplicate) tespiti için olası tüm mantıksal parmak izlerini üretir.
     * Domain, kullanıcı adı, IBAN, kart numarası veya aynı kategori+başlık eşleşmelerini yakalar.
     */
    fun duplicateSignatures(): Set<String> {
        val sigs = mutableSetOf<String>()
        val normTitle = title.trim().lowercase()
        if (normTitle.isNotEmpty()) {
            sigs.add("TITLE|${category.name}|$normTitle")
        }

        when (category) {
            EntryCategory.WEBSITE -> {
                val rawHost = url.trim().lowercase()
                    .removePrefix("https://")
                    .removePrefix("http://")
                    .removePrefix("www.")
                    .substringBefore("/")
                    .substringBefore("?")
                    .trim()
                val normUser = username.trim().lowercase()
                if (rawHost.isNotEmpty() && normUser.isNotEmpty()) {
                    sigs.add("WEB|$rawHost|$normUser")
                } else if (rawHost.isNotEmpty()) {
                    sigs.add("WEB_HOST|$rawHost")
                }
            }
            EntryCategory.SOCIAL -> {
                val normUser = username.trim().lowercase()
                val normEmail = email.trim().lowercase()
                if (normTitle.isNotEmpty() && normUser.isNotEmpty()) {
                    sigs.add("SOCIAL_USER|$normTitle|$normUser")
                }
                if (normTitle.isNotEmpty() && normEmail.isNotEmpty()) {
                    sigs.add("SOCIAL_MAIL|$normTitle|$normEmail")
                }
            }
            EntryCategory.BANK -> {
                val normIban = iban.replace("\\s+".toRegex(), "").uppercase()
                val normCust = customerNo.trim()
                val normBank = bankName.trim().lowercase()
                if (normIban.length > 2) {
                    sigs.add("IBAN|$normIban")
                }
                if (normBank.isNotEmpty() && normCust.isNotEmpty()) {
                    sigs.add("BANK|$normBank|$normCust")
                }
            }
            EntryCategory.CARD -> {
                val normCard = cardNumber.replace("\\s+|-".toRegex(), "")
                if (normCard.length >= 8) {
                    sigs.add("CARD|$normCard")
                }
            }
            EntryCategory.NOTE -> Unit
        }
        return sigs
    }
}

@Serializable
data class VaultData(
    val entries: List<VaultEntry> = emptyList(),
    val deviceId: String = "",
    val lastSyncedAt: Long = 0L
)
