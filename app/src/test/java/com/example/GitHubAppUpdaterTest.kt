package com.example

import com.example.util.GitHubAppUpdater
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GitHubAppUpdaterTest {

    @Test
    fun `extractBuildCode and isNewerThanCurrent compare GitHub release tags accurately`() {
        assertEquals("1.0.25", GitHubAppUpdater.normalizeVersionName("v1.0.25"))
        assertEquals(25, GitHubAppUpdater.extractBuildCode("v1.0.25"))

        assertTrue(
            GitHubAppUpdater.isNewerThanCurrent(
                remoteVersionName = "1.0.25",
                remoteBuildCode = 25,
                currentVersionName = "1.0.1",
                currentVersionCode = 1
            )
        )

        assertFalse(
            GitHubAppUpdater.isNewerThanCurrent(
                remoteVersionName = "1.0.25",
                remoteBuildCode = 25,
                currentVersionName = "1.0.25",
                currentVersionCode = 25
            )
        )

        assertTrue(
            GitHubAppUpdater.isNewerThanCurrent(
                remoteVersionName = "2.0.0",
                remoteBuildCode = 0,
                currentVersionName = "1.9.99",
                currentVersionCode = 99
            )
        )
    }
}
