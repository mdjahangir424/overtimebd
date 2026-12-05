package com.example.sromiksathi.core.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class UpdateCheckerTest {

    private val packageName = "com.jannasoft.overtimebd"

    @Test
    fun `accepts a newer update for this app`() {
        val update = UpdateChecker.parseUpdate(
            metadata(version = "1.1.3"),
            currentVersion = "1.1.2",
            expectedPackageName = packageName
        )

        assertNotNull(update)
        assertEquals("1.1.3", update?.version)
        assertEquals("Overtime BD 1.1.3", update?.title)
        assertEquals("https://example.com/app.apk", update?.apkUrl)
        assertFalse(update?.mandatory ?: true)
    }

    @Test
    fun `accepts v prefix and preserves mandatory flag`() {
        val update = UpdateChecker.parseUpdate(
            metadata(version = "v1.2.0", mandatory = true),
            currentVersion = "1.1.2",
            expectedPackageName = packageName
        )

        assertEquals("1.2.0", update?.version)
        assertTrue(update?.mandatory == true)
    }

    @Test
    fun `ignores same or older versions`() {
        assertNull(UpdateChecker.parseUpdate(metadata("1.1.2"), "1.1.2", packageName))
        assertNull(UpdateChecker.parseUpdate(metadata("1.1.1"), "1.1.2", packageName))
    }

    @Test
    fun `ignores metadata for a different application package`() {
        assertNull(
            UpdateChecker.parseUpdate(
                metadata("1.1.3", packageName = "com.example.other"),
                "1.1.2",
                packageName
            )
        )
    }

    @Test
    fun `rejects malformed version and non https apk url`() {
        assertNull(UpdateChecker.parseUpdate(metadata("latest"), "1.1.2", packageName))
        assertNull(
            UpdateChecker.parseUpdate(
                metadata("1.1.3", apkUrl = "http://example.com/app.apk"),
                "1.1.2",
                packageName
            )
        )
    }

    @Test
    fun `rejects malformed json`() {
        assertNull(UpdateChecker.parseUpdate("{not-json", "1.1.2", packageName))
    }

    @Test
    fun `compares numeric version segments rather than strings`() {
        assertTrue(UpdateChecker.compareVersions("1.10.0", "1.9.9") > 0)
        assertTrue(UpdateChecker.compareVersions("1.2.1", "1.2") > 0)
        assertEquals(0, UpdateChecker.compareVersions("1.2.0", "1.2"))
    }

    private fun metadata(
        version: String,
        packageName: String = "com.jannasoft.overtimebd",
        apkUrl: String = "https://example.com/app.apk",
        mandatory: Boolean = false
    ): String = """
        {
          "package_name": "$packageName",
          "version": "$version",
          "title": "",
          "notes": "",
          "mandatory": $mandatory,
          "release_url": "https://example.com/release",
          "apk_url": "$apkUrl"
        }
    """.trimIndent()
}
