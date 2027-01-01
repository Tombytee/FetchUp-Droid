package com.tombytee.fetchup

import com.tombytee.fetchup.domain.FormattingUtils
import org.junit.Assert.assertEquals
import org.junit.Test

class FormattingUtilsTest {

    @Test
    fun formatsBytesAndSpeed() {
        assertEquals("0 B", FormattingUtils.formatBytes(0))
        assertEquals("512 B", FormattingUtils.formatBytes(512))
        assertEquals("1.5 KB", FormattingUtils.formatBytes(1536))
        assertEquals("2.0 MB", FormattingUtils.formatBytes(2L * 1024 * 1024))
        assertEquals("1.50 GB", FormattingUtils.formatBytes((1.5 * 1024 * 1024 * 1024).toLong()))
        assertEquals("1.0 MB/s", FormattingUtils.formatSpeed(1024L * 1024))
        assertEquals("0 KB/s", FormattingUtils.formatSpeed(0))
    }

    @Test
    fun formatsEtaAndCounts() {
        assertEquals("45s left", FormattingUtils.formatEta(45))
        assertEquals("2m 5s left", FormattingUtils.formatEta(125))
        assertEquals("1h 1m left", FormattingUtils.formatEta(3660))
        assertEquals("", FormattingUtils.formatEta(null))
        assertEquals("950", FormattingUtils.formatCount(950))
        assertEquals("1.5K", FormattingUtils.formatCount(1500))
        assertEquals("2.3M", FormattingUtils.formatCount(2_300_000))
    }

    @Test
    fun sanitizesAndResolvesCollisionSafeNames() {
        assertEquals("app-release.apk", FormattingUtils.sanitizeFileName("path/to/app-release.apk"))
        assertEquals("my_app_v1.apk", FormattingUtils.sanitizeFileName("my app:v1.apk"))
        assertEquals(
            "FetchUp-Droid_v1.1.0_app-release.apk",
            FormattingUtils.resolveCollisionSafeName("app-release.apk", "Tombytee/FetchUp-Droid", "v1.1.0")
        )
        assertEquals(
            "Demo_v2.0_binary",
            FormattingUtils.resolveCollisionSafeName("binary", "Owner/Demo", "v2.0")
        )
    }

    @Test
    fun shortensShaHashesCleanly() {
        val hash = "f401bc1df7773967cbd9ca8f671d20ee250baab50782b001e7265ad877557695"
        assertEquals("f401bc1d…77557695", FormattingUtils.shortSha(hash))
        assertEquals("abc", FormattingUtils.shortSha("abc"))
        assertEquals("", FormattingUtils.shortSha(null))
    }
}
