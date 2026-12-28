package com.tombytee.fetchup.domain

import com.tombytee.fetchup.domain.model.AssetFileType
import com.tombytee.fetchup.domain.model.ClassifiedAsset
import com.tombytee.fetchup.domain.model.ClassifiedRelease
import com.tombytee.fetchup.domain.model.CompatibilityRank
import com.tombytee.fetchup.domain.model.CpuArch
import com.tombytee.fetchup.domain.model.DeviceInfo
import com.tombytee.fetchup.domain.model.GitHubRelease
import com.tombytee.fetchup.domain.model.ReleaseAsset
import java.util.Locale

object AssetClassifier {

    private val arm64Regex = Regex("(^|[^a-z0-9])(arm64[-_]?v8a|arm64|aarch64|v8a)([^a-z0-9]|$)")
    private val arm32Regex = Regex("(^|[^a-z0-9])(armeabi[-_]?v7a|armeabi|armv7l?|arm32|v7a|arm)([^a-z0-9]|$)")
    private val x8664Regex = Regex("(^|[^a-z0-9])(x86[-_]?64|amd64|x64)([^a-z0-9]|$)")
    private val x86Regex = Regex("(^|[^a-z0-9])(x86|i686|i386|ia32)([^a-z0-9]|$)")
    private val universalRegex = Regex("(^|[^a-z0-9])(universal|all[-_]?abi|fat|all)([^a-z0-9]|$)")
    private val debugRegex = Regex("(^|[^a-z0-9])(debug|unsigned|staging|nightly[-_]?debug)([^a-z0-9]|$)")

    fun classifyRelease(release: GitHubRelease, deviceInfo: DeviceInfo): ClassifiedRelease {
        val checksumAssets = release.assets.filter { detectFileType(it.name) == AssetFileType.CHECKSUM }
        val genericSumsAsset = checksumAssets.firstOrNull { asset ->
            val lower = asset.name.lowercase(Locale.US)
            lower.contains("sha256sums") || lower == "checksums.txt" || lower == "sha256.txt"
        }

        val classified = release.assets.map { asset ->
            val matchingChecksum = findMatchingChecksumAsset(asset.name, checksumAssets, genericSumsAsset)
            classifyAsset(
                asset = asset,
                deviceInfo = deviceInfo,
                associatedChecksumUrl = matchingChecksum?.downloadUrl,
                expectedSha256 = asset.apiDigestSha256
            )
        }.sortedWith(
            compareByDescending<ClassifiedAsset> { it.sortScore }
                .thenBy { it.isDebugBuild }
                .thenBy { it.asset.name.lowercase(Locale.US) }
        )

        return ClassifiedRelease(release = release, assets = classified)
    }

    fun classifyAsset(
        asset: ReleaseAsset,
        deviceInfo: DeviceInfo,
        associatedChecksumUrl: String? = null,
        expectedSha256: String? = asset.apiDigestSha256
    ): ClassifiedAsset {
        val lowerName = asset.name.lowercase(Locale.US)
        val fileType = detectFileType(lowerName)
        val isDebug = debugRegex.containsMatchIn(lowerName)

        val arch = when (fileType) {
            AssetFileType.APK, AssetFileType.APKS, AssetFileType.AAB -> detectArchitecture(lowerName)
            else -> CpuArch.NOT_APPLICABLE
        }

        val rank = when (fileType) {
            AssetFileType.APK -> rankApkCompatibility(arch, deviceInfo.supportedAbis)
            AssetFileType.APKS, AssetFileType.AAB -> CompatibilityRank.OTHER_ANDROID
            AssetFileType.CHECKSUM -> CompatibilityRank.CHECKSUM
            else -> CompatibilityRank.OTHER
        }

        val isCompatibleApk = fileType == AssetFileType.APK && (
            rank == CompatibilityRank.BEST_MATCH ||
                rank == CompatibilityRank.UNIVERSAL ||
                rank == CompatibilityRank.SECONDARY_MATCH
            )

        val score = buildSortScore(rank, arch, isDebug)

        return ClassifiedAsset(
            asset = asset,
            fileType = fileType,
            architecture = arch,
            compatibilityRank = rank,
            isDebugBuild = isDebug,
            isCompatibleApk = isCompatibleApk,
            sortScore = score,
            associatedChecksumUrl = associatedChecksumUrl,
            expectedSha256 = expectedSha256
        )
    }

    fun detectFileType(fileName: String): AssetFileType {
        val lower = fileName.lowercase(Locale.US)
        return when {
            lower.endsWith(".apk") -> AssetFileType.APK
            lower.endsWith(".apks") || lower.endsWith(".xapk") || lower.endsWith(".apkm") -> AssetFileType.APKS
            lower.endsWith(".aab") -> AssetFileType.AAB
            lower.endsWith(".sha256") ||
                lower.endsWith(".sha512") ||
                lower.endsWith(".sha1") ||
                lower.endsWith(".md5") ||
                lower.endsWith(".sha256sum") ||
                lower.contains("sha256sums") ||
                lower == "checksums.txt" ||
                lower == "sha256.txt" -> AssetFileType.CHECKSUM
            lower.endsWith(".zip") ||
                lower.endsWith(".tar.gz") ||
                lower.endsWith(".tgz") ||
                lower.endsWith(".tar.xz") ||
                lower.endsWith(".tar.bz2") ||
                lower.endsWith(".7z") ||
                lower.endsWith(".rar") -> AssetFileType.ARCHIVE
            lower.endsWith(".exe") || lower.endsWith(".msi") -> AssetFileType.WINDOWS
            lower.endsWith(".dmg") || lower.endsWith(".pkg") -> AssetFileType.MACOS
            lower.endsWith(".appimage") ||
                lower.endsWith(".deb") ||
                lower.endsWith(".rpm") ||
                lower.endsWith(".flatpak") -> AssetFileType.LINUX
            else -> AssetFileType.OTHER
        }
    }

    fun detectArchitecture(fileName: String): CpuArch {
        val lower = fileName.lowercase(Locale.US)
        // Check 64-bit variants before 32-bit variants to avoid partial matches
        return when {
            universalRegex.containsMatchIn(lower) -> CpuArch.UNIVERSAL
            arm64Regex.containsMatchIn(lower) -> CpuArch.ARM64
            x8664Regex.containsMatchIn(lower) -> CpuArch.X86_64
            arm32Regex.containsMatchIn(lower) -> CpuArch.ARM
            x86Regex.containsMatchIn(lower) -> CpuArch.X86
            else -> CpuArch.UNIVERSAL
        }
    }

    private fun rankApkCompatibility(arch: CpuArch, supportedAbis: List<String>): CompatibilityRank {
        val normalizedAbis = supportedAbis.map { it.lowercase(Locale.US) }
        val primary = normalizedAbis.firstOrNull()

        if (arch == CpuArch.UNIVERSAL) return CompatibilityRank.UNIVERSAL

        val candidateAbiNames = when (arch) {
            CpuArch.ARM64 -> listOf("arm64-v8a")
            CpuArch.ARM -> listOf("armeabi-v7a", "armeabi")
            CpuArch.X86_64 -> listOf("x86_64")
            CpuArch.X86 -> listOf("x86")
            CpuArch.UNIVERSAL, CpuArch.NOT_APPLICABLE -> emptyList()
        }

        if (primary != null && primary in candidateAbiNames) {
            return CompatibilityRank.BEST_MATCH
        }

        if (normalizedAbis.any { it in candidateAbiNames }) {
            return CompatibilityRank.SECONDARY_MATCH
        }

        return CompatibilityRank.INCOMPATIBLE_ABI
    }

    private fun buildSortScore(rank: CompatibilityRank, arch: CpuArch, isDebug: Boolean): Int {
        var score = rank.score * 10
        if (rank == CompatibilityRank.BEST_MATCH && arch == CpuArch.ARM64) score += 15
        if (isDebug) score -= 40
        return score
    }

    private fun findMatchingChecksumAsset(
        assetName: String,
        checksumAssets: List<ReleaseAsset>,
        genericSumsAsset: ReleaseAsset?
    ): ReleaseAsset? {
        val lower = assetName.lowercase(Locale.US)
        if (detectFileType(lower) == AssetFileType.CHECKSUM) return null

        val direct = checksumAssets.firstOrNull { candidate ->
            val candLower = candidate.name.lowercase(Locale.US)
            candLower == "$lower.sha256" ||
                candLower == "$lower.sha256sum" ||
                candLower.startsWith("$lower.")
        }
        return direct ?: genericSumsAsset
    }
}
