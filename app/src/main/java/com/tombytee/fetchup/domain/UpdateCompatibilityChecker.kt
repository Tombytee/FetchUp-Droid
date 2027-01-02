package com.tombytee.fetchup.domain

import java.util.Locale

sealed interface UpdateCompatibility {
    data object Compatible : UpdateCompatibility
    data class SignatureMismatch(
        val installedCertSha256: String,
        val apkCertSha256: String
    ) : UpdateCompatibility
    data class PackageMismatch(
        val installedPackage: String,
        val apkPackage: String
    ) : UpdateCompatibility
    data class VersionDowngrade(
        val installedVersionCode: Long,
        val apkVersionCode: Long
    ) : UpdateCompatibility
    data object Unknown : UpdateCompatibility
}

/**
 * Pure JVM compatibility evaluator matching Android's PackageManager upgrade rules:
 * 1. Package name must match identically.
 * 2. Version code must be >= installed version code.
 * 3. Signing certificate sets must share at least one certificate (supports v1/v2 and v3 rotation history).
 */
object UpdateCompatibilityChecker {

    fun evaluate(
        installedPackage: String,
        installedVersionCode: Long,
        installedCertsSha256: Set<String>,
        apkPackage: String?,
        apkVersionCode: Long?,
        apkCertsSha256: Set<String>
    ): UpdateCompatibility {
        if (apkPackage.isNullOrBlank() || apkVersionCode == null) {
            return UpdateCompatibility.Unknown
        }

        if (apkPackage != installedPackage) {
            return UpdateCompatibility.PackageMismatch(
                installedPackage = installedPackage,
                apkPackage = apkPackage
            )
        }

        if (apkVersionCode < installedVersionCode) {
            return UpdateCompatibility.VersionDowngrade(
                installedVersionCode = installedVersionCode,
                apkVersionCode = apkVersionCode
            )
        }

        val normalizedInstalled = installedCertsSha256.map { normalizeCertHex(it) }.filter { it.isNotEmpty() }.toSet()
        val normalizedApk = apkCertsSha256.map { normalizeCertHex(it) }.filter { it.isNotEmpty() }.toSet()

        if (normalizedInstalled.isEmpty() || normalizedApk.isEmpty()) {
            return UpdateCompatibility.Unknown
        }

        if (normalizedInstalled.intersect(normalizedApk).isEmpty()) {
            return UpdateCompatibility.SignatureMismatch(
                installedCertSha256 = normalizedInstalled.first(),
                apkCertSha256 = normalizedApk.first()
            )
        }

        return UpdateCompatibility.Compatible
    }

    fun normalizeCertHex(raw: String): String =
        raw.trim().replace(":", "").lowercase(Locale.US)
}
