package com.tombytee.fetchup.download

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.tombytee.fetchup.domain.UpdateCompatibility
import com.tombytee.fetchup.domain.UpdateCompatibilityChecker
import com.tombytee.fetchup.domain.model.ChecksumStatus
import com.tombytee.fetchup.domain.model.DownloadItem
import java.io.File
import java.security.MessageDigest

sealed interface InstallResult {
    data object Launched : InstallResult
    data object NeedsInstallPermission : InstallResult
    data class SignatureConflict(
        val installedCertSha256: String,
        val apkCertSha256: String
    ) : InstallResult
    data class Error(val message: String) : InstallResult
}

object ApkInstaller {

    fun canInstallPackages(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun openAppDetailsSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun getInstalledSigningCertFingerprint(context: Context): String? =
        getInstalledSigningCerts(context).firstOrNull()

    fun getInstalledSigningCerts(context: Context): Set<String> {
        return runCatching {
            val pm = context.packageManager
            val flags = signingFlags()
            val info = pm.getPackageInfo(context.packageName, flags)
            extractCertSha256Set(info)
        }.getOrDefault(emptySet())
    }

    fun checkSelfUpdateCompatibility(context: Context, apkFile: File): UpdateCompatibility {
        if (!apkFile.exists() || apkFile.length() <= 0L) return UpdateCompatibility.Unknown
        return runCatching {
            val pm = context.packageManager
            val flags = signingFlags()

            val installedInfo = pm.getPackageInfo(context.packageName, flags)
            val archiveInfo = pm.getPackageArchiveInfo(apkFile.absolutePath, flags)
                ?: return UpdateCompatibility.Unknown

            UpdateCompatibilityChecker.evaluate(
                installedPackage = context.packageName,
                installedVersionCode = getVersionCodeCompat(installedInfo),
                installedCertsSha256 = extractCertSha256Set(installedInfo),
                apkPackage = archiveInfo.packageName,
                apkVersionCode = getVersionCodeCompat(archiveInfo),
                apkCertsSha256 = extractCertSha256Set(archiveInfo)
            )
        }.getOrDefault(UpdateCompatibility.Unknown)
    }

    fun installApk(context: Context, item: DownloadItem): InstallResult {
        if (item.checksumStatus == ChecksumStatus.MISMATCH) {
            return InstallResult.Error("Cannot install: SHA-256 checksum mismatch detected.")
        }
        val file = File(item.localPath)
        if (!file.exists() || file.length() <= 0L) {
            return InstallResult.Error("APK file is missing. Please download it again.")
        }
        if (item.isSelfUpdate) {
            when (val compat = checkSelfUpdateCompatibility(context, file)) {
                is UpdateCompatibility.SignatureMismatch -> {
                    return InstallResult.SignatureConflict(
                        installedCertSha256 = compat.installedCertSha256,
                        apkCertSha256 = compat.apkCertSha256
                    )
                }
                is UpdateCompatibility.PackageMismatch -> {
                    return InstallResult.Error(
                        "Package ID mismatch (${compat.apkPackage} vs ${compat.installedPackage})."
                    )
                }
                is UpdateCompatibility.VersionDowngrade -> {
                    return InstallResult.Error(
                        "Cannot downgrade from version code ${compat.installedVersionCode} to ${compat.apkVersionCode}."
                    )
                }
                UpdateCompatibility.Compatible, UpdateCompatibility.Unknown -> Unit
            }
        }
        return installApkFile(context, file)
    }

    fun installApkFile(context: Context, file: File): InstallResult {
        if (!file.exists() || file.length() <= 0L) {
            return InstallResult.Error("APK file is missing. Please download it again.")
        }
        if (!canInstallPackages(context)) {
            return InstallResult.NeedsInstallPermission
        }
        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            InstallResult.Launched
        }.getOrElse { ex ->
            InstallResult.Error(ex.message ?: "Unable to launch package installer.")
        }
    }

    fun openFile(context: Context, file: File): InstallResult {
        if (!file.exists()) {
            return InstallResult.Error("File not found on disk.")
        }
        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val ext = file.extension.lowercase()
            val mimeType = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            InstallResult.Launched
        }.getOrElse { ex ->
            InstallResult.Error(ex.message ?: "No compatible app found to open this file.")
        }
    }

    @Suppress("DEPRECATION")
    private fun signingFlags(): Int = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        PackageManager.GET_SIGNING_CERTIFICATES
    } else {
        PackageManager.GET_SIGNATURES
    }

    @Suppress("DEPRECATION")
    private fun getVersionCodeCompat(info: PackageInfo): Long =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode
        else info.versionCode.toLong()

    @Suppress("DEPRECATION")
    private fun extractCertSha256Set(info: PackageInfo): Set<String> {
        val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = info.signingInfo ?: return emptySet()
            if (signingInfo.hasMultipleSigners()) {
                signingInfo.apkContentsSigners
            } else {
                signingInfo.signingCertificateHistory
            }
        } else {
            info.signatures
        } ?: return emptySet()

        return signatures.mapNotNull { sig ->
            runCatching {
                val digest = MessageDigest.getInstance("SHA-256").digest(sig.toByteArray())
                digest.joinToString("") { "%02x".format(it) }
            }.getOrNull()
        }.toSet()
    }
}
