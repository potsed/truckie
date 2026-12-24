package com.truckie1.app.trips

import java.io.File
import java.security.MessageDigest

object AddressTileIntegrity {
    const val SHA256_HEX_LENGTH: Int = 64

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { b -> "%02x".format(b) }
    }

    fun sha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val buf = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                digest.update(buf, 0, n)
            }
        }
        return digest.digest().joinToString("") { b -> "%02x".format(b) }
    }

    fun matches(bytes: ByteArray, expectedSha256: String): Boolean {
        val expected = expectedSha256.trim().lowercase()
        if (expected.length != SHA256_HEX_LENGTH) return false
        return sha256Hex(bytes) == expected
    }

    fun matches(file: File, expectedSha256: String): Boolean {
        val expected = expectedSha256.trim().lowercase()
        if (expected.isEmpty()) return true
        if (expected.length != SHA256_HEX_LENGTH) return false
        return sha256Hex(file) == expected
    }
}
