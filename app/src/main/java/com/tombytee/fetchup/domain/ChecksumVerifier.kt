package com.tombytee.fetchup.domain

import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest
import java.util.Locale

object ChecksumVerifier {

    private val sha256HexRegex = Regex("^[a-fA-F0-9]{64}$")

    fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(64 * 1024)
        FileInputStream(file).use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun normalizeHash(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.trim()
            .removePrefix("sha256:")
            .removePrefix("SHA256:")
            .trim()
            .lowercase(Locale.US)
        return cleaned.takeIf { sha256HexRegex.matches(it) }
    }

    /**
     * Parses either a single-hash `.sha256` file or a multi-line `SHA256SUMS.txt` file.
     */
    fun parseChecksumText(content: String, targetFileName: String): String? {
        val targetLower = targetFileName.lowercase(Locale.US)
        val lines = content.lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() && !it.startsWith("#") }
            .toList()

        if (lines.isEmpty()) return null

        // Single bare hash
        if (lines.size == 1 && sha256HexRegex.matches(lines[0])) {
            return lines[0].lowercase(Locale.US)
        }

        // Standard sha256sum format: "<hash>  <filename>" or "<hash> *<filename>"
        var firstHashFallback: String? = null
        for (line in lines) {
            val parts = line.split(Regex("\\s+"), limit = 2)
            if (parts.isNotEmpty() && sha256HexRegex.matches(parts[0])) {
                val hash = parts[0].lowercase(Locale.US)
                if (firstHashFallback == null) firstHashFallback = hash
                if (parts.size == 2) {
                    val fileRef = parts[1].trim().removePrefix("*").substringAfterLast('/').substringAfterLast('\\')
                    if (fileRef.lowercase(Locale.US) == targetLower) {
                        return hash
                    }
                }
            }
            // OpenSSL format: "SHA256(file.apk)= <hash>"
            if (line.startsWith("SHA256(", ignoreCase = true) && line.contains(")=")) {
                val fileRef = line.substringAfter("(").substringBefore(")").substringAfterLast('/')
                val hashCandidate = line.substringAfter(")=").trim()
                if (fileRef.lowercase(Locale.US) == targetLower && sha256HexRegex.matches(hashCandidate)) {
                    return hashCandidate.lowercase(Locale.US)
                }
            }
        }

        return if (lines.size == 1) firstHashFallback else null
    }

    fun matches(actualSha256: String, expectedSha256: String): Boolean {
        val a = normalizeHash(actualSha256) ?: return false
        val e = normalizeHash(expectedSha256) ?: return false
        return MessageDigest.isEqual(a.toByteArray(Charsets.US_ASCII), e.toByteArray(Charsets.US_ASCII))
    }
}
