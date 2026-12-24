package com.vidhilok.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AppReleasesTest {
    private val repo = "Akasonal/vidhilok"

    private fun release(tag: String, draft: Boolean = false, url: String = "https://github.com/$repo/releases/download/$tag/a.apk", digest: String = "\"sha256:AB12\"") =
        """{"tag_name":"$tag","draft":$draft,"prerelease":true,"assets":[{"name":"a.apk","size":10,"browser_download_url":"$url","digest":$digest}]}"""

    private fun pick(current: String, vararg r: String) = pickNewer(r.joinToString(",", "[", "]"), current, repo)

    @Test fun findsTheHighestNewerVersionWhateverTheOrder() {
        val r = pick("0.9.2", release("v0.10.0"), release("v0.12.0"), release("v0.11.1"))!!
        assertEquals("0.12.0", r.version)
        assertEquals("ab12", r.sha256)
    }

    @Test fun nothingWhenUpToDate() {
        assertNull(pick("0.12.0", release("v0.12.0"), release("v0.9.2")))
        assertNull(pick("0.12.0"))
    }

    @Test fun skipsDraftsOddTagsOtherAddressesAndMissingChecksums() {
        assertNull(
            pick(
                "0.12.0", release("v0.13.0", draft = true), release("nightly"),
                release("v0.13.1", url = "https://example.com/a.apk"), release("v0.13.2", digest = "null"),
                """{"tag_name":"v0.13.3","assets":[]}""",
            ),
        )
    }

    @Test fun checksTheDownloadedFile() {
        val f = File.createTempFile("apk", null).apply { writeText("abc"); deleteOnExit() }
        val sha = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
        assertTrue(AppReleases.matches(f, AppRelease("1.0.0", "", 3, sha)))
        assertFalse(AppReleases.matches(f, AppRelease("1.0.0", "", 3, sha.replace('b', 'c'))))
        assertFalse(AppReleases.matches(f, AppRelease("1.0.0", "", 4, sha)))
    }
}
