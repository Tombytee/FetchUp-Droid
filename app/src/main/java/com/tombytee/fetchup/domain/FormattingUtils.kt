package com.tombytee.fetchup.domain

import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object FormattingUtils {

    private val shortDateFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)

    fun formatBytes(bytes: Long): String {
        if (bytes < 0L) return "Unknown"
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
        val gb = mb / 1024.0
        return String.format(Locale.US, "%.2f GB", gb)
    }

    fun formatSpeed(bytesPerSec: Long): String {
        if (bytesPerSec <= 0L) return "0 KB/s"
        return "${formatBytes(bytesPerSec)}/s"
    }

    fun formatEta(seconds: Long?): String {
        if (seconds == null || seconds < 0L) return ""
        return when {
            seconds < 60L -> "${seconds}s left"
            seconds < 3600L -> "${seconds / 60}m ${seconds % 60}s left"
            else -> "${seconds / 3600}h ${(seconds % 3600) / 60}m left"
        }
    }

    fun formatCount(count: Long): String {
        return when {
            count >= 1_000_000 -> String.format(Locale.US, "%.1fM", count / 1_000_000.0)
            count >= 1_000 -> String.format(Locale.US, "%.1fK", count / 1_000.0)
            else -> count.toString()
        }
    }

    fun formatRelativeIso(isoTimestamp: String?): String {
        if (isoTimestamp.isNullOrBlank()) return "Unknown date"
        return runCatching {
            val instant = Instant.parse(isoTimestamp)
            formatRelativeMillis(instant.toEpochMilli())
        }.getOrElse { isoTimestamp.take(10) }
    }

    fun formatRelativeMillis(timestampMillis: Long): String {
        if (timestampMillis <= 0L) return "Never"
        val now = Instant.now()
        val then = Instant.ofEpochMilli(timestampMillis)
        val duration = Duration.between(then, now)
        val seconds = duration.seconds
        return when {
            seconds < 10L -> "Just now"
            seconds < 60L -> "${seconds}s ago"
            seconds < 3600L -> "${seconds / 60}m ago"
            seconds < 86_400L -> "${seconds / 3600}h ago"
            seconds < 86_400L * 30L -> "${seconds / 86_400}d ago"
            else -> shortDateFormatter.format(then.atZone(ZoneId.systemDefault()))
        }
    }

    fun sanitizeFileName(name: String): String {
        val base = name.substringAfterLast('/').substringAfterLast('\\')
        return base.replace(Regex("[^a-zA-Z0-9._\\-()+]"), "_").ifBlank { "download.bin" }
    }

    fun resolveCollisionSafeName(
        baseFileName: String,
        repoFullName: String,
        releaseTag: String
    ): String {
        val safeRepo = sanitizeFileName(repoFullName.substringAfter('/').ifBlank { repoFullName })
        val safeTag = sanitizeFileName(releaseTag)
        val dotIndex = baseFileName.lastIndexOf('.')
        return if (dotIndex > 0 && dotIndex < baseFileName.lastIndex) {
            val stem = baseFileName.substring(0, dotIndex)
            val ext = baseFileName.substring(dotIndex)
            "${safeRepo}_${safeTag}_${stem}${ext}"
        } else {
            "${safeRepo}_${safeTag}_${baseFileName}"
        }
    }

    fun shortSha(hash: String?): String {
        if (hash.isNullOrBlank()) return ""
        return if (hash.length > 16) "${hash.take(8)}…${hash.takeLast(8)}" else hash
    }
}
