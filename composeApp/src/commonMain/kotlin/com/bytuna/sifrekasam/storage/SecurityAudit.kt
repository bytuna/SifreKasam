package com.bytuna.sifrekasam.storage

import com.bytuna.sifrekasam.model.VaultEntry

data class SecurityAuditReport(
    val totalPasswords: Int,
    val weakEntries: List<Pair<VaultEntry, String>>,
    val reusedGroups: List<List<VaultEntry>>,
    val scorePercent: Int
)

object SecurityAudit {
    private val commonWeak = setOf(
        "123456", "12345678", "123456789", "password", "qwerty", "111111", "abc123", "admin"
    )

    fun analyze(entries: List<VaultEntry>): SecurityAuditReport {
        val activeWithPassword = entries.filter { !it.isDeleted && it.password.isNotBlank() }
        if (activeWithPassword.isEmpty()) {
            return SecurityAuditReport(
                totalPasswords = 0,
                weakEntries = emptyList(),
                reusedGroups = emptyList(),
                scorePercent = 100
            )
        }

        val weakList = mutableListOf<Pair<VaultEntry, String>>()
        for (entry in activeWithPassword) {
            val pwd = entry.password
            val reason = when {
                pwd.lowercase() in commonWeak -> "Çok yaygın/tahmin edilebilir şifre"
                pwd.length < 8 -> "8 karakterden kısa (${pwd.length} karakter)"
                pwd.all { it.isDigit() } -> "Yalnızca rakamlardan oluşuyor"
                pwd.all { it.isLetter() } -> "Yalnızca harflerden oluşuyor (rakam/sembol yok)"
                else -> null
            }
            if (reason != null) {
                weakList.add(entry to reason)
            }
        }

        val reused = activeWithPassword
            .groupBy { it.password }
            .values
            .filter { it.size > 1 }

        val weakPenalty = weakList.size * 15
        val reusePenalty = reused.sumOf { (it.size - 1) * 12 }
        val score = (100 - weakPenalty - reusePenalty).coerceIn(10, 100)

        return SecurityAuditReport(
            totalPasswords = activeWithPassword.size,
            weakEntries = weakList,
            reusedGroups = reused,
            scorePercent = score
        )
    }
}
