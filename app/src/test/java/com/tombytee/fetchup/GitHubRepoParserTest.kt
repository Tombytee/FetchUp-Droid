package com.tombytee.fetchup

import com.tombytee.fetchup.data.api.GitHubRepoParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GitHubRepoParserTest {

    @Test
    fun parsesOwnerSlashRepo() {
        val result = GitHubRepoParser.parse("Tombytee/FetchUp-Droid").getOrThrow()
        assertEquals("Tombytee", result.owner)
        assertEquals("FetchUp-Droid", result.name)
        assertEquals("Tombytee/FetchUp-Droid", result.fullName)
        assertNull(result.requestedTag)
    }

    @Test
    fun parsesFullHttpsUrlWithReleases() {
        val result = GitHubRepoParser.parse("https://github.com/Tombytee/FetchUp-Droid/releases/latest").getOrThrow()
        assertEquals("Tombytee", result.owner)
        assertEquals("FetchUp-Droid", result.name)
        assertNull(result.requestedTag)
    }

    @Test
    fun parsesSpecificReleaseTagUrl() {
        val result = GitHubRepoParser.parse("https://github.com/Tombytee/FetchUp-Droid/releases/tag/v1.2.0").getOrThrow()
        assertEquals("Tombytee", result.owner)
        assertEquals("FetchUp-Droid", result.name)
        assertEquals("v1.2.0", result.requestedTag)
    }

    @Test
    fun parsesDotGitAndQueryParams() {
        val result = GitHubRepoParser.parse("https://github.com/owner/my-app.git?tab=readme#top").getOrThrow()
        assertEquals("owner", result.owner)
        assertEquals("my-app", result.name)
    }

    @Test
    fun parsesSshUrl() {
        val result = GitHubRepoParser.parse("git@github.com:Tombytee/FetchUp-Droid.git").getOrThrow()
        assertEquals("Tombytee", result.owner)
        assertEquals("FetchUp-Droid", result.name)
    }

    @Test
    fun extractsUrlFromSharedText() {
        val result = GitHubRepoParser.parse("Check out https://github.com/Tombytee/FetchUp-Droid right now!").getOrThrow()
        assertEquals("Tombytee/FetchUp-Droid", result.fullName)
    }

    @Test
    fun rejectsEmptyAndInvalidInputs() {
        assertTrue(GitHubRepoParser.parse("").isFailure)
        assertTrue(GitHubRepoParser.parse("just-one-word").isFailure)
        assertTrue(GitHubRepoParser.parse("https://gitlab.com/foo/bar").isFailure)
    }
}
