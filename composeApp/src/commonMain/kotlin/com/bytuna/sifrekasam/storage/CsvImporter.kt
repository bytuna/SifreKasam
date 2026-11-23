package com.bytuna.sifrekasam.storage

import com.bytuna.sifrekasam.model.EntryCategory
import com.bytuna.sifrekasam.model.VaultEntry
import java.util.UUID

/**
 * Chrome, Edge, Firefox ve Bitwarden tarafından dışa aktarılan standart CSV şifre dosyalarını ayrıştırır.
 */
object CsvImporter {

    fun parseBrowserCsv(csvText: String): List<VaultEntry> {
        val lines = parseCsvLines(csvText)
        if (lines.size < 2) return emptyList()

        val headers = lines.first().map { it.trim().lowercase() }
        val nameIdx = headers.indexOfFirst { it in listOf("name", "title", "login_title", "ad", "isim", "başlık") }
        val urlIdx = headers.indexOfFirst { it in listOf("url", "login_uri", "website", "hostname", "site") }
        val userIdx = headers.indexOfFirst { it in listOf("username", "login_username", "user", "kullanıcı adı", "kullanici adi", "e-posta") }
        val passIdx = headers.indexOfFirst { it in listOf("password", "login_password", "şifre", "sifre", "parola") }
        val noteIdx = headers.indexOfFirst { it in listOf("note", "notes", "extra", "not", "notlar") }

        if (passIdx < 0 && urlIdx < 0) return emptyList()

        val now = System.currentTimeMillis()
        val result = mutableListOf<VaultEntry>()

        for (row in lines.drop(1)) {
            if (row.all { it.isBlank() }) continue
            val rawUrl = row.getOrNull(urlIdx)?.trim().orEmpty()
            val rawName = row.getOrNull(nameIdx)?.trim().orEmpty()
            val rawUser = row.getOrNull(userIdx)?.trim().orEmpty()
            val rawPass = row.getOrNull(passIdx).orEmpty()
            val rawNote = row.getOrNull(noteIdx).orEmpty()

            val title = rawName.ifBlank {
                rawUrl.removePrefix("https://").removePrefix("http://").removePrefix("www.").substringBefore("/")
            }.ifBlank { "İçe Aktarılan Kayıt" }

            result.add(
                VaultEntry(
                    id = UUID.randomUUID().toString(),
                    category = EntryCategory.WEBSITE,
                    title = title,
                    url = rawUrl,
                    username = rawUser,
                    password = rawPass,
                    notes = rawNote,
                    createdAt = now,
                    updatedAt = now
                )
            )
        }
        return result
    }

    private fun parseCsvLines(input: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val currentField = StringBuilder()
        var inQuotes = false
        var i = 0
        val cleanInput = input.removePrefix("\uFEFF")
        val firstLine = cleanInput.lineSequence().firstOrNull().orEmpty()
        val delimiter = if (firstLine.count { it == ';' } > firstLine.count { it == ',' }) ';' else ','

        while (i < cleanInput.length) {
            val ch = cleanInput[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < cleanInput.length && cleanInput[i + 1] == '"') {
                        currentField.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == delimiter && !inQuotes -> {
                    currentRow.add(currentField.toString())
                    currentField.clear()
                }
                (ch == '\n' || ch == '\r') && !inQuotes -> {
                    if (ch == '\r' && i + 1 < cleanInput.length && cleanInput[i + 1] == '\n') {
                        i++
                    }
                    currentRow.add(currentField.toString())
                    currentField.clear()
                    if (currentRow.any { it.isNotEmpty() }) {
                        rows.add(currentRow.toList())
                    }
                    currentRow.clear()
                }
                else -> currentField.append(ch)
            }
            i++
        }
        if (currentField.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(currentField.toString())
            rows.add(currentRow.toList())
        }
        return rows
    }
}
