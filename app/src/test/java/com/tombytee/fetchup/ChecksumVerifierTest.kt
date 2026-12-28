package com.tombytee.fetchup

import com.tombytee.fetchup.domain.ChecksumVerifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ChecksumVerifierTest {

    private val helloWorldSha256 = "b94d27b9934d3e08a52e52d7da7dabfac484efe37a5380ee9088f7ace2efcde9"
    private val otherSha256 = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"

    @Test
    fun computesStreamingSha256AndMatches() {
        val temp = File.createTempFile("fetchup-test-", ".bin")
        try {
            temp.writeText("hello world", Charsets.UTF_8)
            val digest = ChecksumVerifier.computeSha256(temp)
            assertEquals(helloWorldSha256, digest)
            assertTrue(ChecksumVerifier.matches(digest, "sha256:$helloWorldSha256"))
            assertFalse(ChecksumVerifier.matches(digest, otherSha256))
        } finally {
            temp.delete()
        }
    }

    @Test
    fun parsesMultiFileSha256SumsAndBareHashes() {
        val sums = """
            $otherSha256  other-app.apk
            $helloWorldSha256 *FetchUp-v1.0.0-universal.apk
        """.trimIndent()

        assertEquals(
            helloWorldSha256,
            ChecksumVerifier.parseChecksumText(sums, "FetchUp-v1.0.0-universal.apk")
        )
        assertEquals(
            helloWorldSha256,
            ChecksumVerifier.parseChecksumText(helloWorldSha256, "any.apk")
        )
        assertEquals(
            helloWorldSha256,
            ChecksumVerifier.parseChecksumText(
                "SHA256(FetchUp-v1.0.0-universal.apk)= $helloWorldSha256",
                "FetchUp-v1.0.0-universal.apk"
            )
        )
        assertNull(ChecksumVerifier.parseChecksumText("not-a-hash", "any.apk"))
    }
}
