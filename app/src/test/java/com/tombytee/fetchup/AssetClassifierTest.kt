package com.tombytee.fetchup

import com.tombytee.fetchup.domain.AssetClassifier
import com.tombytee.fetchup.domain.model.AssetFileType
import com.tombytee.fetchup.domain.model.CompatibilityRank
import com.tombytee.fetchup.domain.model.CpuArch
import com.tombytee.fetchup.domain.model.DeviceInfo
import com.tombytee.fetchup.domain.model.GitHubRelease
import com.tombytee.fetchup.domain.model.ReleaseAsset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AssetClassifierTest {

    private val arm64Device = DeviceInfo(
        model = "Pixel 9",
        manufacturer = "Google",
        androidVersion = "15",
        sdkInt = 35,
        supportedAbis = listOf("arm64-v8a", "armeabi-v7a", "armeabi")
    )

    private val x86Device = DeviceInfo(
        model = "Emulator",
        manufacturer = "Google",
        androidVersion = "14",
        sdkInt = 34,
        supportedAbis = listOf("x86_64", "x86")
    )

    @Test
    fun distinguishesArm64FromArm32AndX86() {
        assertEquals(CpuArch.ARM64, AssetClassifier.detectArchitecture("App-v1.0-arm64-v8a.apk"))
        assertEquals(CpuArch.ARM, AssetClassifier.detectArchitecture("App-v1.0-armeabi-v7a.apk"))
        assertEquals(CpuArch.X86_64, AssetClassifier.detectArchitecture("App-v1.0-x86_64.apk"))
        assertEquals(CpuArch.X86, AssetClassifier.detectArchitecture("App-v1.0-x86.apk"))
        assertEquals(CpuArch.UNIVERSAL, AssetClassifier.detectArchitecture("App-v1.0-universal.apk"))
        assertEquals(CpuArch.UNIVERSAL, AssetClassifier.detectArchitecture("App-v1.0.apk"))
    }

    @Test
    fun prioritizesMatchingArchAndLinksChecksums() {
        val release = GitHubRelease(
            id = 1L,
            repoFullName = "Tombytee/FetchUp-Droid",
            owner = "Tombytee",
            repoName = "FetchUp-Droid",
            avatarUrl = null,
            tagName = "v1.0.0",
            name = "v1.0.0",
            body = "Release",
            publishedAt = null,
            htmlUrl = "https://github.com/Tombytee/FetchUp-Droid/releases/tag/v1.0.0",
            isPrerelease = false,
            isDraft = false,
            assets = listOf(
                ReleaseAsset(1, "app-x86_64.apk", "https://example.com/x86_64.apk", 10_000, "application/vnd.android.package-archive"),
                ReleaseAsset(2, "app-arm64-v8a-debug.apk", "https://example.com/arm64-debug.apk", 11_000, "application/vnd.android.package-archive"),
                ReleaseAsset(3, "app-universal.apk", "https://example.com/universal.apk", 15_000, "application/vnd.android.package-archive"),
                ReleaseAsset(4, "app-arm64-v8a.apk", "https://example.com/arm64.apk", 9_000, "application/vnd.android.package-archive"),
                ReleaseAsset(5, "app-armeabi-v7a.apk", "https://example.com/arm32.apk", 8_500, "application/vnd.android.package-archive"),
                ReleaseAsset(6, "app-arm64-v8a.apk.sha256", "https://example.com/arm64.sha256", 90, "text/plain"),
                ReleaseAsset(7, "notes.zip", "https://example.com/notes.zip", 500, "application/zip")
            )
        )

        val classified = AssetClassifier.classifyRelease(release, arm64Device)
        // All assets are preserved regardless of compatibility ranking
        assertEquals(7, classified.assets.size)

        val best = classified.recommendedApk
        assertNotNull(best)
        assertEquals("app-arm64-v8a.apk", best!!.asset.name)
        assertEquals(CompatibilityRank.BEST_MATCH, best.compatibilityRank)
        assertEquals("https://example.com/arm64.sha256", best.associatedChecksumUrl)

        val x86Asset = classified.assets.first { it.asset.name == "app-x86_64.apk" }
        assertEquals(CompatibilityRank.INCOMPATIBLE_ABI, x86Asset.compatibilityRank)

        val arm32Asset = classified.assets.first { it.asset.name == "app-armeabi-v7a.apk" }
        assertEquals(CompatibilityRank.SECONDARY_MATCH, arm32Asset.compatibilityRank)

        val zipAsset = classified.assets.first { it.asset.name == "notes.zip" }
        assertEquals(AssetFileType.ARCHIVE, zipAsset.fileType)

        // On x86_64 device, x86_64 becomes BEST_MATCH
        val classifiedX86 = AssetClassifier.classifyRelease(release, x86Device)
        assertTrue(classifiedX86.recommendedApk?.asset?.name == "app-x86_64.apk")
    }
}
