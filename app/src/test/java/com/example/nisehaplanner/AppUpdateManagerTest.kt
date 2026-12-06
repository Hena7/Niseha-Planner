package com.example.nisehaplanner

import com.example.nisehaplanner.data.preferences.AppLanguage
import com.example.nisehaplanner.data.update.AppUpdateInfo
import com.example.nisehaplanner.data.update.AppUpdateManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AppUpdateManagerTest {

    @Test
    fun rootVersionJson_isValidAndMatchesTrustedGithubUrl() {
        val candidates = listOf(
            File("version.json"),
            File("../version.json")
        )
        val versionFile = candidates.first { it.exists() }
        val parsed = AppUpdateManager.parseUpdateInfo(versionFile.readText(Charsets.UTF_8))

        assertNotNull("version.json must parse cleanly", parsed)
        assertTrue(parsed!!.versionCode >= 2)
        assertTrue(parsed.versionName.isNotBlank())
        assertTrue(AppUpdateManager.isValidHttpsUpdateUrl(parsed.apkUrl))
    }

    @Test
    fun parseUpdateInfo_rejectsUntrustedOrCleartextUrls() {
        val httpJson = """
            {
              "versionCode": 3,
              "versionName": "1.2",
              "apkUrl": "http://github.com/Hena7/Niseha-Planner/releases/latest/download/app-release.apk",
              "releaseNotesAm": "test"
            }
        """.trimIndent()
        assertNull(AppUpdateManager.parseUpdateInfo(httpJson))

        val untrustedHostJson = """
            {
              "versionCode": 3,
              "versionName": "1.2",
              "apkUrl": "https://example.com/app-release.apk",
              "releaseNotesAm": "test"
            }
        """.trimIndent()
        assertNull(AppUpdateManager.parseUpdateInfo(untrustedHostJson))

        val trustedJson = """
            {
              "versionCode": 3,
              "versionName": "1.2",
              "apkUrl": "https://github.com/Hena7/Niseha-Planner/releases/download/v1.2/app-release.apk",
              "releaseNotesAm": "አዲስ ማሻሻያ"
            }
        """.trimIndent()
        val parsed = AppUpdateManager.parseUpdateInfo(trustedJson)
        assertNotNull(parsed)
        assertEquals(3, parsed!!.versionCode)
        assertEquals("1.2", parsed.versionName)
        assertTrue(AppUpdateManager.isUpdateAvailable(parsed, currentVersionCode = 2L))
        assertFalse(AppUpdateManager.isUpdateAvailable(parsed, currentVersionCode = 3L))
        assertFalse(AppUpdateManager.isUpdateAvailable(parsed, currentVersionCode = 4L))
    }

    @Test
    fun isValidHttpsUpdateUrl_allowsGithubCdnHostsOnly() {
        assertTrue(
            AppUpdateManager.isValidHttpsUpdateUrl(
                "https://objects.githubusercontent.com/github-production-release-asset/123/app-release.apk"
            )
        )
        assertTrue(
            AppUpdateManager.isValidHttpsUpdateUrl(
                "https://raw.githubusercontent.com/Hena7/Niseha-Planner/master/version.json"
            )
        )
        assertFalse(AppUpdateManager.isValidHttpsUpdateUrl("https://evil-github.com/app.apk"))
        assertFalse(AppUpdateManager.isValidHttpsUpdateUrl("ftp://github.com/app.apk"))
    }

    @Test
    fun releaseNotesFor_prefersTigrinyaAndFallsBackToAmharic() {
        val bilingualInfo = AppUpdateInfo(
            versionCode = 3,
            versionName = "1.2",
            apkUrl = "https://github.com/Hena7/Niseha-Planner/releases/download/v1.2/app-release.apk",
            releaseNotesAm = "የአማርኛ ማብራሪያ",
            releaseNotesTi = "ናይ ትግርኛ መግለጺ"
        )
        assertEquals("የአማርኛ ማብራሪያ", bilingualInfo.releaseNotesFor(AppLanguage.AMHARIC))
        assertEquals("ናይ ትግርኛ መግለጺ", bilingualInfo.releaseNotesFor(AppLanguage.TIGRINYA))

        val amharicOnlyInfo = bilingualInfo.copy(releaseNotesTi = "")
        assertEquals("የአማርኛ ማብራሪያ", amharicOnlyInfo.releaseNotesFor(AppLanguage.TIGRINYA))
    }
}
