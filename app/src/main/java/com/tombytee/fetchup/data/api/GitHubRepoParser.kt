package com.tombytee.fetchup.data.api

import com.tombytee.fetchup.domain.model.ParsedRepo

object GitHubRepoParser {

    private val validSegment = Regex("^[A-Za-z0-9][A-Za-z0-9._-]*$")
    private val sshRegex = Regex("^git@github\\.com:([^/\\s]+)/([^/\\s]+?)(?:\\.git)?/?$", RegexOption.IGNORE_CASE)

    fun parse(rawInput: String): Result<ParsedRepo> {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter a GitHub repository URL or owner/repo"))
        }

        // Check if user pasted text containing a GitHub URL (e.g. Android Share Sheet)
        val extracted = Regex("https?://(?:www\\.)?github\\.com/[^\\s]+", RegexOption.IGNORE_CASE)
            .find(trimmed)?.value ?: trimmed

        sshRegex.find(extracted)?.let { match ->
            val owner = match.groupValues[1]
            val repo = match.groupValues[2].removeSuffix(".git")
            return validate(owner, repo, null)
        }

        val cleaned = extracted
            .substringBefore('#')
            .substringBefore('?')
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("www.")
            .trim()
            .trimEnd('/')

        val withoutHost = if (cleaned.startsWith("github.com/", ignoreCase = true)) {
            cleaned.substring("github.com/".length)
        } else if (cleaned.contains("://")) {
            return Result.failure(IllegalArgumentException("Only github.com repositories are supported"))
        } else if (cleaned.contains('.') && cleaned.substringBefore('/').contains('.') && !cleaned.startsWith(".")) {
            // Looks like a non-github domain such as gitlab.com/foo/bar
            val firstSegment = cleaned.substringBefore('/')
            if (!firstSegment.equals("github.com", ignoreCase = true) && firstSegment.contains('/' ) == false &&
                Regex("^(gitlab|bitbucket|codeberg|gitea|sr\\.ht)\\b", RegexOption.IGNORE_CASE).containsMatchIn(firstSegment)
            ) {
                return Result.failure(IllegalArgumentException("Only github.com repositories are supported"))
            }
            cleaned
        } else {
            cleaned
        }

        val parts = withoutHost.split('/').filter { it.isNotBlank() }
        if (parts.size < 2) {
            return Result.failure(IllegalArgumentException("Use format owner/repo or https://github.com/owner/repo"))
        }

        val owner = parts[0].trim()
        val repo = parts[1].trim().removeSuffix(".git")

        val requestedTag = if (parts.size >= 5 &&
            parts[2].equals("releases", ignoreCase = true) &&
            parts[3].equals("tag", ignoreCase = true)
        ) {
            parts.drop(4).joinToString("/")
        } else {
            null
        }

        return validate(owner, repo, requestedTag)
    }

    private fun validate(owner: String, repo: String, tag: String?): Result<ParsedRepo> {
        if (!validSegment.matches(owner) || !validSegment.matches(repo)) {
            return Result.failure(IllegalArgumentException("Invalid GitHub repository name: $owner/$repo"))
        }
        return Result.success(ParsedRepo(owner = owner, name = repo, requestedTag = tag))
    }
}
