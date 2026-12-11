package com.lexinote.mobile

import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlinx.serialization.json.Json

class VersionOrderTest {
    @Test fun `update manifest reads release notes and supports older manifests`() {
        val withNotes = Json.decodeFromString<AndroidUpdateManifest>("""{"version":"0.1.16-beta.1","apkUrl":"https://example.com/app.apk","releaseNotes":"第一行\n第二行"}""")
        val withoutNotes = Json.decodeFromString<AndroidUpdateManifest>("""{"version":"0.1.15","apkUrl":"https://example.com/app.apk"}""")
        assertEquals("第一行\n第二行", withNotes.releaseNotes)
        assertEquals("", withoutNotes.releaseNotes)
    }
    @Test fun `stable and beta updates use separate manifests`() {
        assertTrue(UpdateChannel.STABLE.manifestReleaseTag != UpdateChannel.BETA.manifestReleaseTag)
        assertTrue(UpdateChannel.STABLE.manifestFileName != UpdateChannel.BETA.manifestFileName)
    }

    @Test fun `higher beta version wins`() {
        assertTrue(VersionOrder.compare("0.1.0-beta.10", "0.1.0-beta.9") > 0)
    }

    @Test fun `stable release wins over its beta`() {
        assertTrue(VersionOrder.compare("0.1.0", "0.1.0-beta.99") > 0)
    }

    @Test fun `higher patch version wins`() {
        assertTrue(VersionOrder.compare("0.1.1-beta.1", "0.1.0") > 0)
    }
}
