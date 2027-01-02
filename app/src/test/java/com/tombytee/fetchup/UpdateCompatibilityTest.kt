package com.tombytee.fetchup

import com.tombytee.fetchup.domain.UpdateCompatibility
import com.tombytee.fetchup.domain.UpdateCompatibilityChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCompatibilityTest {

    private val v100DebugCert = "051cc2f2acb1c1715dfb01d0c97dc3281051c28f7db2602ac3d248c74f97be95"
    private val v110DebugCert = "368be4d654daeeb706c4548e4ff00fdc9eb8c1f954be7cabcb514b9527210f15"
    private val releaseCert = "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"

    @Test
    fun detectsMismatchedDebugCertsBetweenV100AndV110() {
        val result = UpdateCompatibilityChecker.evaluate(
            installedPackage = "com.tombytee.fetchup",
            installedVersionCode = 10000L,
            installedCertsSha256 = setOf(v100DebugCert),
            apkPackage = "com.tombytee.fetchup",
            apkVersionCode = 10100L,
            apkCertsSha256 = setOf(v110DebugCert)
        )
        assertTrue(result is UpdateCompatibility.SignatureMismatch)
        val mismatch = result as UpdateCompatibility.SignatureMismatch
        assertEquals(v100DebugCert, mismatch.installedCertSha256)
        assertEquals(v110DebugCert, mismatch.apkCertSha256)
    }

    @Test
    fun allowsUpgradeWithMatchingReleaseCert() {
        val result = UpdateCompatibilityChecker.evaluate(
            installedPackage = "com.tombytee.fetchup",
            installedVersionCode = 10100L,
            installedCertsSha256 = setOf(releaseCert.uppercase()),
            apkPackage = "com.tombytee.fetchup",
            apkVersionCode = 10200L,
            apkCertsSha256 = setOf(releaseCert)
        )
        assertEquals(UpdateCompatibility.Compatible, result)
    }

    @Test
    fun supportsV3KeyRotationHistoryOverlap() {
        val result = UpdateCompatibilityChecker.evaluate(
            installedPackage = "com.tombytee.fetchup",
            installedVersionCode = 10100L,
            installedCertsSha256 = setOf(v100DebugCert),
            apkPackage = "com.tombytee.fetchup",
            apkVersionCode = 10200L,
            apkCertsSha256 = setOf(v100DebugCert, releaseCert)
        )
        assertEquals(UpdateCompatibility.Compatible, result)
    }

    @Test
    fun rejectsPackageMismatchAndDowngrade() {
        val pkgMismatch = UpdateCompatibilityChecker.evaluate(
            installedPackage = "com.tombytee.fetchup",
            installedVersionCode = 10100L,
            installedCertsSha256 = setOf(releaseCert),
            apkPackage = "com.other.app",
            apkVersionCode = 10200L,
            apkCertsSha256 = setOf(releaseCert)
        )
        assertTrue(pkgMismatch is UpdateCompatibility.PackageMismatch)

        val downgrade = UpdateCompatibilityChecker.evaluate(
            installedPackage = "com.tombytee.fetchup",
            installedVersionCode = 10200L,
            installedCertsSha256 = setOf(releaseCert),
            apkPackage = "com.tombytee.fetchup",
            apkVersionCode = 10100L,
            apkCertsSha256 = setOf(releaseCert)
        )
        assertTrue(downgrade is UpdateCompatibility.VersionDowngrade)
    }

    @Test
    fun returnsUnknownWhenCertInfoUnavailable() {
        val result = UpdateCompatibilityChecker.evaluate(
            installedPackage = "com.tombytee.fetchup",
            installedVersionCode = 10100L,
            installedCertsSha256 = emptySet(),
            apkPackage = "com.tombytee.fetchup",
            apkVersionCode = 10200L,
            apkCertsSha256 = setOf(releaseCert)
        )
        assertEquals(UpdateCompatibility.Unknown, result)
    }
}
