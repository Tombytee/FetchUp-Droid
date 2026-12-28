package com.tombytee.fetchup.data.api

import com.tombytee.fetchup.BuildConfig
import com.tombytee.fetchup.domain.ChecksumVerifier
import com.tombytee.fetchup.domain.FormattingUtils
import com.tombytee.fetchup.domain.model.GitHubRelease
import com.tombytee.fetchup.domain.model.ReleaseAsset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

class GitHubApiException(
    message: String,
    val httpCode: Int? = null
) : IOException(message)

class GitHubClient(
    val httpClient: OkHttpClient = defaultOkHttpClient(),
    private val apiBaseUrl: String = BuildConfig.GITHUB_API_BASE
) {
    val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    suspend fun fetchRepositoryInfo(owner: String, repo: String): Result<GitHubRepoDto> =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = executeGet("$apiBaseUrl/repos/$owner/$repo")
                json.decodeFromString<GitHubRepoDto>(body)
            }
        }

    suspend fun fetchReleases(
        owner: String,
        repo: String,
        perPage: Int = 20
    ): Result<List<GitHubRelease>> = withContext(Dispatchers.IO) {
        runCatching {
            val repoInfo = runCatching {
                val repoBody = executeGet("$apiBaseUrl/repos/$owner/$repo")
                json.decodeFromString<GitHubRepoDto>(repoBody)
            }.getOrNull()

            val body = executeGet("$apiBaseUrl/repos/$owner/$repo/releases?per_page=$perPage")
            val dtos = json.decodeFromString<List<GitHubReleaseDto>>(body)
            dtos.filter { !it.draft }.map { dto ->
                dto.toDomain(
                    owner = repoInfo?.owner?.login?.ifBlank { owner } ?: owner,
                    repoName = repoInfo?.name?.ifBlank { repo } ?: repo,
                    avatarUrl = repoInfo?.owner?.avatarUrl ?: dto.author?.avatarUrl
                )
            }
        }
    }

    suspend fun fetchLatestRelease(
        owner: String,
        repo: String,
        includePrereleases: Boolean = false
    ): Result<GitHubRelease> = withContext(Dispatchers.IO) {
        runCatching {
            val repoInfo = runCatching {
                val repoBody = executeGet("$apiBaseUrl/repos/$owner/$repo")
                json.decodeFromString<GitHubRepoDto>(repoBody)
            }.getOrNull()

            val resolvedOwner = repoInfo?.owner?.login?.ifBlank { owner } ?: owner
            val resolvedName = repoInfo?.name?.ifBlank { repo } ?: repo
            val avatar = repoInfo?.owner?.avatarUrl

            if (!includePrereleases) {
                val latestResult = runCatching {
                    val body = executeGet("$apiBaseUrl/repos/$owner/$repo/releases/latest")
                    json.decodeFromString<GitHubReleaseDto>(body)
                }
                val dto = latestResult.getOrElse { error ->
                    if (error is GitHubApiException && error.httpCode == 404) {
                        // Fall back to releases list in case the repo only has prereleases
                        val listBody = executeGet("$apiBaseUrl/repos/$owner/$repo/releases?per_page=10")
                        val list = json.decodeFromString<List<GitHubReleaseDto>>(listBody)
                            .filter { !it.draft }
                        list.firstOrNull()
                            ?: throw GitHubApiException("No releases published for $owner/$repo yet.", 404)
                    } else {
                        throw error
                    }
                }
                dto.toDomain(resolvedOwner, resolvedName, avatar ?: dto.author?.avatarUrl)
            } else {
                val listBody = executeGet("$apiBaseUrl/repos/$owner/$repo/releases?per_page=10")
                val list = json.decodeFromString<List<GitHubReleaseDto>>(listBody)
                    .filter { !it.draft }
                val first = list.firstOrNull()
                    ?: throw GitHubApiException("No releases published for $owner/$repo yet.", 404)
                first.toDomain(resolvedOwner, resolvedName, avatar ?: first.author?.avatarUrl)
            }
        }
    }

    suspend fun fetchReleaseByTag(
        owner: String,
        repo: String,
        tag: String
    ): Result<GitHubRelease> = withContext(Dispatchers.IO) {
        runCatching {
            val repoInfo = runCatching {
                val repoBody = executeGet("$apiBaseUrl/repos/$owner/$repo")
                json.decodeFromString<GitHubRepoDto>(repoBody)
            }.getOrNull()

            val body = executeGet("$apiBaseUrl/repos/$owner/$repo/releases/tags/$tag")
            val dto = json.decodeFromString<GitHubReleaseDto>(body)
            dto.toDomain(
                owner = repoInfo?.owner?.login?.ifBlank { owner } ?: owner,
                repoName = repoInfo?.name?.ifBlank { repo } ?: repo,
                avatarUrl = repoInfo?.owner?.avatarUrl ?: dto.author?.avatarUrl
            )
        }
    }

    suspend fun fetchTextContent(url: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", userAgent())
                .header("Accept", "text/plain, */*")
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw GitHubApiException("Failed to download checksum file (HTTP ${response.code})", response.code)
                }
                response.body?.string().orEmpty()
            }
        }
    }

    private fun executeGet(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("User-Agent", userAgent())
            .build()

        httpClient.newCall(request).execute().use { response ->
            val bodyString = response.body?.string().orEmpty()
            if (response.isSuccessful) return bodyString

            when (response.code) {
                404 -> throw GitHubApiException("Repository or release not found (404).", 404)
                403, 429 -> {
                    val remaining = response.header("X-RateLimit-Remaining")
                    val resetHeader = response.header("X-RateLimit-Reset")?.toLongOrNull()
                    if (remaining == "0" && resetHeader != null) {
                        val resetText = FormattingUtils.formatRelativeMillis(resetHeader * 1000L)
                        throw GitHubApiException(
                            "GitHub API rate limit reached. Try again shortly ($resetText).",
                            response.code
                        )
                    }
                    throw GitHubApiException("GitHub API access temporarily limited (HTTP ${response.code}).", response.code)
                }
                else -> throw GitHubApiException("GitHub request failed (HTTP ${response.code}).", response.code)
            }
        }
    }

    private fun GitHubReleaseDto.toDomain(
        owner: String,
        repoName: String,
        avatarUrl: String?
    ): GitHubRelease {
        return GitHubRelease(
            id = id,
            repoFullName = "$owner/$repoName",
            owner = owner,
            repoName = repoName,
            avatarUrl = avatarUrl,
            tagName = tagName,
            name = name?.takeIf { it.isNotBlank() } ?: tagName,
            body = body.orEmpty(),
            publishedAt = publishedAt,
            htmlUrl = htmlUrl.ifBlank { "https://github.com/$owner/$repoName/releases/tag/$tagName" },
            isPrerelease = prerelease,
            isDraft = draft,
            assets = assets.map { asset ->
                ReleaseAsset(
                    id = asset.id,
                    name = asset.name,
                    downloadUrl = asset.browserDownloadUrl,
                    sizeBytes = asset.size,
                    contentType = asset.contentType,
                    downloadCount = asset.downloadCount,
                    apiDigestSha256 = ChecksumVerifier.normalizeHash(asset.digest)
                )
            }
        )
    }

    companion object {
        fun userAgent(): String = "FetchUp-Android/${BuildConfig.VERSION_NAME} (Tombytee/FetchUp-Droid)"

        fun defaultOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .build()
    }
}
