package com.tombytee.fetchup.data.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class GitHubRepoDto(
    val id: Long = 0L,
    val name: String = "",
    @SerialName("full_name") val fullName: String = "",
    val description: String? = null,
    val owner: GitHubUserDto = GitHubUserDto(),
    @SerialName("stargazers_count") val stargazersCount: Long = 0L,
    @SerialName("html_url") val htmlUrl: String = ""
)

@Serializable
data class GitHubUserDto(
    val login: String = "",
    @SerialName("avatar_url") val avatarUrl: String? = null
)

@Serializable
data class GitHubReleaseDto(
    val id: Long = 0L,
    @SerialName("tag_name") val tagName: String = "",
    val name: String? = null,
    val body: String? = null,
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    @SerialName("published_at") val publishedAt: String? = null,
    @SerialName("html_url") val htmlUrl: String = "",
    val author: GitHubUserDto? = null,
    val assets: List<GitHubAssetDto> = emptyList()
)

@Serializable
data class GitHubAssetDto(
    val id: Long = 0L,
    val name: String = "",
    @SerialName("browser_download_url") val browserDownloadUrl: String = "",
    val size: Long = 0L,
    @SerialName("content_type") val contentType: String = "application/octet-stream",
    @SerialName("download_count") val downloadCount: Long = 0L,
    val digest: String? = null
)
