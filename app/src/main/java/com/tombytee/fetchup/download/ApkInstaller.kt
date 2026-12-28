package com.tombytee.fetchup.download

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.tombytee.fetchup.domain.model.ChecksumStatus
import com.tombytee.fetchup.domain.model.DownloadItem
import java.io.File

sealed interface InstallResult {
    data object Launched : InstallResult
    data object NeedsInstallPermission : InstallResult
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

    fun installApk(context: Context, item: DownloadItem): InstallResult {
        if (item.checksumStatus == ChecksumStatus.MISMATCH) {
            return InstallResult.Error("Cannot install: SHA-256 checksum mismatch detected.")
        }
        return installApkFile(context, File(item.localPath))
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
}
