package com.tombytee.fetchup.domain

object VersionComparator {

    private data class ParsedVersion(
        val numericParts: List<Int>,
        val prerelease: List<String>
    )

    /**
     * Returns positive if [candidate] > [current], negative if <, 0 if equal.
     */
    fun compare(candidate: String, current: String): Int {
        val a = parse(candidate)
        val b = parse(current)

        val maxLen = maxOf(a.numericParts.size, b.numericParts.size)
        for (i in 0 until maxLen) {
            val av = a.numericParts.getOrElse(i) { 0 }
            val bv = b.numericParts.getOrElse(i) { 0 }
            if (av != bv) return av.compareTo(bv)
        }

        // Stable release > prerelease when numeric parts match
        if (a.prerelease.isEmpty() && b.prerelease.isNotEmpty()) return 1
        if (a.prerelease.isNotEmpty() && b.prerelease.isEmpty()) return -1

        val preMax = maxOf(a.prerelease.size, b.prerelease.size)
        for (i in 0 until preMax) {
            val ap = a.prerelease.getOrNull(i) ?: return -1
            val bp = b.prerelease.getOrNull(i) ?: return 1
            val aInt = ap.toIntOrNull()
            val bInt = bp.toIntOrNull()
            val cmp = when {
                aInt != null && bInt != null -> aInt.compareTo(bInt)
                aInt != null -> -1
                bInt != null -> 1
                else -> ap.compareTo(bp, ignoreCase = true)
            }
            if (cmp != 0) return cmp
        }
        return 0
    }

    fun isNewer(candidate: String, current: String): Boolean = compare(candidate, current) > 0

    fun normalize(raw: String): String =
        raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .removePrefix("release-")
            .substringBefore("+")

    private fun parse(raw: String): ParsedVersion {
        val cleaned = normalize(raw)
        val dashIndex = cleaned.indexOf('-')
        val mainPart = if (dashIndex >= 0) cleaned.substring(0, dashIndex) else cleaned
        val prePart = if (dashIndex >= 0) cleaned.substring(dashIndex + 1) else ""

        val numbers = mainPart.split('.')
            .map { segment -> segment.takeWhile { it.isDigit() } }
            .filter { it.isNotEmpty() }
            .mapNotNull { it.toIntOrNull() }
            .ifEmpty { listOf(0) }

        val prerelease = if (prePart.isBlank()) {
            emptyList()
        } else {
            prePart.split('.', '-').filter { it.isNotBlank() }
        }

        return ParsedVersion(numbers, prerelease)
    }
}
