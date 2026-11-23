package com.bytuna.sifrekasam.crypto

import java.security.SecureRandom

object PasswordGenerator {
    private val random = SecureRandom()
    private const val LOWER = "abcdefghijkmnopqrstuvwxyz" // l hariç (karışıklık önleme)
    private const val UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ"  // I, O hariç
    private const val DIGITS = "23456789"                 // 0, 1 hariç
    private const val SYMBOLS = "!@#\$%^&*()-_=+[]{}:;,.?"

    fun generate(
        length: Int = 18,
        useUpper: Boolean = true,
        useDigits: Boolean = true,
        useSymbols: Boolean = true
    ): String {
        val pools = mutableListOf(LOWER)
        if (useUpper) pools.add(UPPER)
        if (useDigits) pools.add(DIGITS)
        if (useSymbols) pools.add(SYMBOLS)

        val allChars = pools.joinToString("")
        val result = CharArray(length.coerceIn(8, 64))

        // Her seçili havuzdan en az 1 karakter garanti et
        var index = 0
        for (pool in pools) {
            if (index < result.size) {
                result[index++] = pool[random.nextInt(pool.length)]
            }
        }
        while (index < result.size) {
            result[index++] = allChars[random.nextInt(allChars.length)]
        }

        // Fisher-Yates karıştırma
        for (i in result.size - 1 downTo 1) {
            val j = random.nextInt(i + 1)
            val tmp = result[i]
            result[i] = result[j]
            result[j] = tmp
        }
        return String(result)
    }
}
