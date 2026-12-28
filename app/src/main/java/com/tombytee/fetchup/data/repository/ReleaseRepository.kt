package com.tombytee.fetchup.data.repository

import com.tombytee.fetchup.data.api.GitHubClient
import com.tombytee.fetchup.data.local.RecentRepoDao
import com.tombytee.fetchup.data.local.RecentRepoEntity
import com.tombytee.fetchup.data.local.ReleaseHistoryDao
import com.tombytee.fetchup.data.local.ReleaseHistoryEntity
import com.tombytee.fetchup.domain.AssetClassifier
import com.tombytee.fetchup.domain.DeviceInfoProvider
import com.tombytee.fetchup.domain.model.ClassifiedRelease
import com.tombytee.fetchup.domain.model.GitHubRelease
import com.tombytee.fetchup.domain.model.ReleaseAsset
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.encodeToString

class ReleaseRepository(
    private val gitHubClient: GitHubClient,
    private val recentRepoDao: RecentRepoDao,
    private val releaseHistoryDao: ReleaseHistoryDao
) {
    fun observeRecentRepos(): Flow<List<RecentRepoEntity>> = recentRepoDao.observeRecent()

    fun observeReleaseHistory(): Flow<List<ReleaseHistoryEntity>> = releaseHistoryDao.observeHistory()

    suspend fun fetchLatestRelease(
        owner: String,
        repo: String,
        includePrereleases: Boolean
    ): Result<ClassifiedRelease> {
        val result = gitHubClient.fetchLatestRelease(owner, repo, includePrereleases)
        return result.map { release ->
            saveReleaseToCache(release)
            AssetClassifier.classifyRelease(release, DeviceInfoProvider.getDeviceInfo())
        }
    }

    suspend fun fetchReleaseByTag(
        owner: String,
        repo: String,
        tag: String
    ): Result<ClassifiedRelease> {
        val result = gitHubClient.fetchReleaseByTag(owner, repo, tag)
        return result.map { release ->
            saveReleaseToCache(release)
            AssetClassifier.classifyRelease(release, DeviceInfoProvider.getDeviceInfo())
        }
    }

    suspend fun fetchAllReleases(
        owner: String,
        repo: String
    ): Result<List<GitHubRelease>> = gitHubClient.fetchReleases(owner, repo)

    suspend fun getCachedRelease(repoFullName: String, tagName: String): ClassifiedRelease? {
        val key = historyKey(repoFullName, tagName)
        val cached = releaseHistoryDao.getByKey(key) ?: return null
        val assets = runCatching {
            gitHubClient.json.decodeFromString<List<ReleaseAsset>>(cached.assetsJson)
        }.getOrDefault(emptyList())
        val release = GitHubRelease(
            id = cached.releaseId,
            repoFullName = cached.repoFullName,
            owner = cached.owner,
            repoName = cached.repoName,
            avatarUrl = cached.avatarUrl,
            tagName = cached.tagName,
            name = cached.name,
            body = cached.body,
            publishedAt = cached.publishedAt,
            htmlUrl = cached.htmlUrl,
            isPrerelease = cached.isPrerelease,
            isDraft = false,
            assets = assets
        )
        return AssetClassifier.classifyRelease(release, DeviceInfoProvider.getDeviceInfo())
    }

    suspend fun togglePinRepo(fullName: String) {
        val existing = recentRepoDao.getByFullName(fullName) ?: return
        recentRepoDao.setPinned(fullName, !existing.isPinned)
    }

    suspend fun removeRecentRepo(fullName: String) {
        recentRepoDao.delete(fullName)
    }

    suspend fun removeHistoryItem(historyKey: String) {
        releaseHistoryDao.deleteByKey(historyKey)
    }

    suspend fun clearReleaseCache() {
        releaseHistoryDao.clearAll()
    }

    suspend fun clearUnpinnedRepos() {
        recentRepoDao.clearUnpinned()
    }

    private suspend fun saveReleaseToCache(release: GitHubRelease) {
        val now = System.currentTimeMillis()
        val existingRepo = recentRepoDao.getByFullName(release.repoFullName)
        val description = existingRepo?.description ?: runCatching {
            gitHubClient.fetchRepositoryInfo(release.owner, release.repoName).getOrNull()?.description
        }.getOrNull()

        recentRepoDao.upsert(
            RecentRepoEntity(
                fullName = release.repoFullName,
                owner = release.owner,
                name = release.repoName,
                description = description,
                avatarUrl = release.avatarUrl ?: existingRepo?.avatarUrl,
                latestTag = release.tagName,
                lastFetchedAt = now,
                isPinned = existingRepo?.isPinned ?: false
            )
        )

        releaseHistoryDao.upsert(
            ReleaseHistoryEntity(
                historyKey = historyKey(release.repoFullName, release.tagName),
                releaseId = release.id,
                repoFullName = release.repoFullName,
                owner = release.owner,
                repoName = release.repoName,
                avatarUrl = release.avatarUrl,
                tagName = release.tagName,
                name = release.name,
                body = release.body,
                publishedAt = release.publishedAt,
                htmlUrl = release.htmlUrl,
                isPrerelease = release.isPrerelease,
                assetsJson = gitHubClient.json.encodeToString(release.assets),
                assetCount = release.assets.size,
                fetchedAt = now
            )
        )
    }

    companion object {
        fun historyKey(repoFullName: String, tagName: String): String =
            "${repoFullName.lowercase()}@${tagName}"
    }
}
