package com.tombytee.fetchup

import com.tombytee.fetchup.domain.VersionComparator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionComparatorTest {

    @Test
    fun comparesStandardSemverTags() {
        assertTrue(VersionComparator.isNewer("v1.1.0", "1.0.0"))
        assertTrue(VersionComparator.isNewer("v1.10.0", "v1.2.9"))
        assertTrue(VersionComparator.isNewer("2.0", "1.9.9"))
        assertFalse(VersionComparator.isNewer("v1.0.0", "1.0.0"))
        assertFalse(VersionComparator.isNewer("v0.9.5", "1.0.0"))
        assertEquals(0, VersionComparator.compare("v1.0", "1.0.0"))
    }

    @Test
    fun ranksStableHigherThanPrerelease() {
        assertTrue(VersionComparator.isNewer("1.2.0", "1.2.0-beta.1"))
        assertTrue(VersionComparator.isNewer("1.2.0-beta.2", "1.2.0-beta.1"))
        assertTrue(VersionComparator.isNewer("1.2.0-rc.1", "1.2.0-beta.5"))
        assertFalse(VersionComparator.isNewer("1.2.0-alpha.1", "1.2.0"))
    }
}
